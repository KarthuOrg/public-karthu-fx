#!/usr/bin/env python3
"""Generates the chat's sounds: four short ones, a long version of each, and the ring tone.

The sounds karthu-fx ships are made here and not taken from anywhere, so that the library carries
no foreign licence. Run this script with any Python 3 of the last years, it needs the standard
library alone, and it writes the same bytes every time:

    python3 karthu-fx-core/tools/make-chat-sounds.py

It writes ping.wav, bell.wav, knock.wav and drop.wav, their long versions ping-long.wav,
bell-long.wav, knock-long.wav and drop-long.wav, and the ring tone ring.wav, into

    karthu-fx-core/src/main/resources/org/karthu/fx/chat/sounds

beside the Java classes of the chat, as the theme keeps its stylesheets beside its own. Each file
is mono, 16 bit, 22050 frames a second, which is plenty for a notification and keeps every short
file under 30 KB, every long one under 150 KB and the ring under 50 KB. A long version plays its
short sound twice in a row, three times a second apart, like a telephone, for a reader who would
miss one short sound. The ring is a classic telephone's: two bells struck in turn by a hammer,
in two short rattling bursts, about a second in all, which the chat repeats with a pause while
something rings for the reader. Changing a sound here changes the file in the repository: commit
both.
"""

import math
import os
import random
import struct
import wave

RATE = 22050
"""Frames a second. A notification needs no more, and it halves the files."""

PEAK = 0.7
"""What the loudest frame of a finished sound reaches, of full scale, so nothing clips."""

FADE_SECONDS = 0.005
"""The fade at both ends, so that no sound starts or stops with a click."""

REPEAT_PERIOD = 1.0
"""The seconds from one pair of a long version to the next."""

REPEATS = 3
"""How often a long version plays its sound twice."""

RING_STRIKES = 20
"""How often a second the telephone's hammer strikes its two bells, in turn."""

RING_BURST = 0.4
"""The seconds one burst of the ring rattles."""

RING_GAP = 0.2
"""The seconds between the ring's two bursts."""

OUTPUT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                      "..", "src", "main", "resources", "org", "karthu", "fx", "chat", "sounds")


def sine(frequency, seconds, decay):
    """A sine of one frequency that fades away, decay being the seconds to a tenth of its start."""
    frames = int(RATE * seconds)
    return [math.sin(2 * math.pi * frequency * frame / RATE) * 10 ** (-frame / (RATE * decay))
            for frame in range(frames)]


def sweep(frequency_from, frequency_to, seconds, decay):
    """A sine whose pitch falls from one frequency to another while it fades away."""
    frames = int(RATE * seconds)
    sound = []
    phase = 0.0
    for frame in range(frames):
        part = frame / frames
        frequency = frequency_from + (frequency_to - frequency_from) * part
        phase += 2 * math.pi * frequency / RATE
        sound.append(math.sin(phase) * 10 ** (-frame / (RATE * decay)))
    return sound


def noise(seconds, decay, smoothing, seed):
    """Noise that fades away, smoothed by a one pole filter so that it knocks instead of hissing."""
    frames = int(RATE * seconds)
    numbers = random.Random(seed)
    sound = []
    held = 0.0
    for frame in range(frames):
        held = held * smoothing + numbers.uniform(-1.0, 1.0) * (1 - smoothing)
        sound.append(held * 10 ** (-frame / (RATE * decay)))
    return sound


def mixed(*parts):
    """Adds sounds of different lengths frame by frame, the result as long as the longest."""
    frames = max(len(part) for part in parts)
    sound = [0.0] * frames
    for part in parts:
        for frame, value in enumerate(part):
            sound[frame] += value
    return sound


def long_version(sound, gap):
    """The long version of a sound: twice, gap seconds apart, and that three times, REPEAT_PERIOD apart."""
    frames = int(RATE * ((REPEATS - 1) * REPEAT_PERIOD + gap)) + len(sound)
    long_sound = [0.0] * frames
    for repeat in range(REPEATS):
        for strike in (0.0, gap):
            start = int(RATE * (repeat * REPEAT_PERIOD + strike))
            for frame, value in enumerate(sound):
                long_sound[start + frame] += value
    return long_sound


def at(seconds, sound):
    """The sound, starting the given seconds late."""
    return [0.0] * int(RATE * seconds) + sound


def rattle(bells, start):
    """One burst of the ring: the hammer strikes the bells in turn, RING_STRIKES a second for RING_BURST seconds."""
    strikes = int(RING_BURST * RING_STRIKES)
    return mixed(*(at(start + strike / RING_STRIKES, bells[strike % len(bells)]) for strike in range(strikes)))


def faded(sound):
    """Fades both ends, so that the sound neither starts nor stops with a click."""
    fade = max(1, int(RATE * FADE_SECONDS))
    faded_sound = list(sound)
    for frame in range(min(fade, len(faded_sound))):
        part = frame / fade
        faded_sound[frame] *= part
        faded_sound[-1 - frame] *= part
    return faded_sound


def written(name, sound):
    """Writes one sound as a mono 16 bit WAV file, its loudest frame at PEAK."""
    loudest = max(abs(value) for value in sound) or 1.0
    scale = PEAK * 32767 / loudest
    frames = b"".join(struct.pack("<h", int(round(value * scale))) for value in faded(sound))
    path = os.path.normpath(os.path.join(OUTPUT, name))
    with wave.open(path, "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(frames)
    print("%s: %d bytes" % (path, os.path.getsize(path)))


def main():
    # A short, friendly blip, two notes a fifth apart that sound together.
    ping = mixed(sine(880, 0.18, 0.09), sine(1320, 0.18, 0.06))
    # A bell: a low note with the partials that make metal sound like metal.
    bell = mixed(sine(660, 0.60, 0.40), sine(1480, 0.60, 0.22), sine(2600, 0.45, 0.10))
    # A knock on a door: a dull thump with a short rap of filtered noise on top.
    knock = mixed(sine(150, 0.14, 0.04), noise(0.10, 0.03, 0.72, 20261214))
    # A drop of water: a pitch that falls away.
    drop = sweep(1500, 420, 0.22, 0.12)
    written("ping.wav", ping)
    written("bell.wav", bell)
    written("knock.wav", knock)
    written("drop.wav", drop)
    # The long versions, each pair as close as its sound allows: the bell's needs room to fade.
    written("ping-long.wav", long_version(ping, 0.20))
    written("bell-long.wav", long_version(bell, 0.30))
    written("knock-long.wav", long_version(knock, 0.20))
    written("drop-long.wav", long_version(drop, 0.25))
    # The ring: two small bells a third apart, each with a bright partial, that ring on into the next strike.
    bells = (mixed(sine(1180, 0.12, 0.06), sine(2950, 0.08, 0.02)),
             mixed(sine(1420, 0.12, 0.06), sine(3550, 0.08, 0.02)))
    written("ring.wav", mixed(rattle(bells, 0.0), rattle(bells, RING_BURST + RING_GAP)))


if __name__ == "__main__":
    main()
