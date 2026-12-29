package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The standard player's rules of playing: one sound at a time, for at most five seconds, each file loaded once, and
 * what it does when a sound fails. A loader that records stands in for JavaFX's media and a clock the test advances
 * itself stands in for the end of a sound, so no test makes a sound and none waits.
 */
class StandardChatSoundPlayerTest {

    private static final ChatSound PING = new ChatSound("ping", "Ping", "file:/ping.wav");
    private static final ChatSound SONG = new ChatSound("own", "Own sound", "file:/song.mp3");
    private static final ChatSound RING = new ChatSound("ring", "Ring", "file:/ring.wav");
    /** The pause between two plays of a repeated sound. */
    private static final Duration PAUSE = Duration.ofMillis(1500);

    /** What the clips were asked to do, in order, such as {@code "play ping.wav at 0.5"}. */
    private final List<String> events = new ArrayList<>();
    /** The sources the player loaded, in order. */
    private final List<String> loaded = new ArrayList<>();
    private final TestClock clock = new TestClock();
    private final StandardChatSoundPlayer player = new StandardChatSoundPlayer(this::load, clock);

    /**
     * Loads a clip that records what it is asked to do, under its file's name, and plays on the test's clock as long as
     * its file lasts: the ring a second, the ping a third of one, the song a minute.
     */
    private StandardChatSoundPlayer.Clip load(String source) {
        loaded.add(source);
        String name = source.substring(source.lastIndexOf('/') + 1);
        Duration length = switch (name) {
            case "ring.wav" -> Duration.ofSeconds(1);
            case "song.mp3" -> Duration.ofMinutes(1);
            default -> Duration.ofMillis(300);
        };
        return new StandardChatSoundPlayer.Clip() {
            /** When the clip ends on the test's clock, null while it does not play. */
            private LocalDateTime ends;

            @Override
            public void play(double volume) {
                events.add("play " + name + " at " + volume);
                ends = clock.now().plus(length);
            }

            @Override
            public void stop() {
                events.add("stop " + name);
                ends = null;
            }

            @Override
            public boolean isPlaying() {
                return ends != null && clock.now().isBefore(ends);
            }
        };
    }

    @Test
    @DisplayName("a sound that starts stops the one still playing")
    void nextSoundStopsTheOnePlaying() {
        player.play(SONG, 0.5);
        clock.advanceSeconds(2);
        player.play(PING, 0.8);

        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3", "play ping.wav at 0.8"), events);
    }

    @Test
    @DisplayName("a sound plays five seconds at most")
    void soundStopsAfterFiveSeconds() {
        player.play(SONG, 0.5);

        clock.advanceSeconds(4.9);
        assertEquals(List.of("play song.mp3 at 0.5"), events);

        clock.advanceSeconds(0.1);
        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3"), events);

        clock.advanceSeconds(10);
        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3"), events);
    }

    @Test
    @DisplayName("a sound that plays again has five seconds of its own, and the end of the first one stops nothing")
    void soundThatPlaysAgainHasItsOwnFiveSeconds() {
        player.play(SONG, 0.5);
        clock.advanceSeconds(3);
        player.play(SONG, 0.5);

        clock.advanceSeconds(4.9);
        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3", "play song.mp3 at 0.5"), events);

        clock.advanceSeconds(0.1);
        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3", "play song.mp3 at 0.5", "stop song.mp3"),
                events);
    }

    @Test
    @DisplayName("each file is loaded once and played again from what was loaded")
    void eachFileIsLoadedOnce() {
        player.play(PING, 0.5);
        player.play(SONG, 0.5);
        player.play(PING, 0.5);

        assertEquals(List.of("file:/ping.wav", "file:/song.mp3"), loaded);
    }

    @Test
    @DisplayName("a sound whose source changes under its id is loaded anew, and so is the source before once it returns")
    void newSourceUnderTheSameIdLoadsAnew() {
        ChatSound otherSong = new ChatSound(SONG.id(), SONG.name(), "file:/other.wav");

        player.play(SONG, 0.5);
        player.play(otherSong, 0.5);
        player.play(otherSong, 0.5);
        player.play(SONG, 0.5);

        assertEquals(List.of("file:/song.mp3", "file:/other.wav", "file:/song.mp3"), loaded);
        assertEquals("play song.mp3 at 0.5", events.getLast());
    }

    @Test
    @DisplayName("the volume stays within 0 and 1, and a sound without a source plays nothing")
    void volumeAndEmptySource() {
        player.play(PING, 1.7);
        player.play(PING, -0.3);
        player.play(new ChatSound("quiet", "Quiet", ""), 0.5);

        assertEquals(List.of("play ping.wav at 1.0", "stop ping.wav", "play ping.wav at 0.0"), events);
    }

    @Test
    @DisplayName("a sound that cannot be loaded is skipped, and the next one plays")
    void brokenSoundIsSkipped() {
        StandardChatSoundPlayer failing = new StandardChatSoundPlayer(source -> {
            if (source.endsWith("broken.wav")) {
                throw new IllegalArgumentException("no such file");
            }
            return load(source);
        }, clock);

        failing.play(new ChatSound("broken", "Broken", "file:/broken.wav"), 0.5);
        failing.play(PING, 0.5);

        assertEquals(List.of("play ping.wav at 0.5"), events);
    }

    @Test
    @DisplayName("a repeated sound plays to its end, pauses, and plays again, until the repetition stops, which stops"
            + " the sound at once")
    void repeatPlaysWithItsPause() {
        player.repeat(RING, 0.5, PAUSE);
        assertEquals(List.of("play ring.wav at 0.5"), events);

        clock.advanceSeconds(2.4);
        assertEquals(List.of("play ring.wav at 0.5"), events, "the pause after the ring's second is short");
        clock.advanceSeconds(0.3);
        assertEquals(List.of("play ring.wav at 0.5", "play ring.wav at 0.5"), events);

        player.stopRepeating();
        assertEquals(List.of("play ring.wav at 0.5", "play ring.wav at 0.5", "stop ring.wav"), events);
        clock.advanceSeconds(20);
        assertEquals(3, events.size(), "the sound repeats after the repetition stopped: " + events);
    }

    @Test
    @DisplayName("within the repetition each play stops after five seconds, and the pause follows")
    void repeatCapsEachPlay() {
        player.repeat(SONG, 0.8, PAUSE);

        clock.advanceSeconds(5);
        assertEquals(List.of("play song.mp3 at 0.8", "stop song.mp3"), events);
        clock.advanceSeconds(1.4);
        assertEquals(2, events.size(), "the song plays again before its pause: " + events);
        clock.advanceSeconds(0.2);
        assertEquals(List.of("play song.mp3 at 0.8", "stop song.mp3", "play song.mp3 at 0.8"), events);
    }

    @Test
    @DisplayName("a sound played during the repetition plays, and the repetition goes on after it and the pause")
    void playDuringTheRepetition() {
        player.repeat(RING, 0.5, PAUSE);
        clock.advanceSeconds(0.5);

        player.play(PING, 0.9);
        assertEquals(List.of("play ring.wav at 0.5", "stop ring.wav", "play ping.wav at 0.9"), events);

        clock.advanceSeconds(1.6);
        assertEquals(3, events.size(), "the ring came back before the ping and the pause: " + events);
        clock.advanceSeconds(0.3);
        assertEquals("play ring.wav at 0.5", events.getLast());
        assertEquals(4, events.size(), events.toString());
    }

    @Test
    @DisplayName("stopping the repetition stops no sound played meanwhile, also not the same sound tried out")
    void stopRepeatingLeavesAPlayAlone() {
        player.repeat(RING, 0.5, PAUSE);
        clock.advanceSeconds(0.3);
        player.play(RING, 0.9);

        player.stopRepeating();
        assertEquals(List.of("play ring.wav at 0.5", "stop ring.wav", "play ring.wav at 0.9"), events,
                "the end of the repetition stopped the sound tried out");

        clock.advanceSeconds(4);
        assertEquals(3, events.size(), "the ring repeats after the repetition stopped: " + events);
    }

    @Test
    @DisplayName("a second repetition takes the first one's place, and stopping it in its pause plays nothing more")
    void aSecondRepetitionReplacesTheFirst() {
        player.repeat(RING, 0.5, PAUSE);
        player.repeat(PING, 0.3, PAUSE);
        assertEquals(List.of("play ring.wav at 0.5", "stop ring.wav", "play ping.wav at 0.3"), events);

        clock.advanceSeconds(1);
        player.stopRepeating();
        clock.advanceSeconds(20);
        assertEquals(3, events.size(), "a sound after the repetition stopped in its pause: " + events);
    }

    @Test
    @DisplayName("a repeat of the sound that repeats keeps its play and its pause and plays at the new volume from the"
            + " next play on")
    void aNewVolumeWaitsForTheNextPlay() {
        player.repeat(RING, 0.5, PAUSE);
        clock.advanceSeconds(0.5);

        player.repeat(RING, 0.9, PAUSE);
        player.repeat(new ChatSound(RING.id(), "Klingeln", RING.source()), 0.8, PAUSE);
        assertEquals(List.of("play ring.wav at 0.5"), events, "the new volume started the ring anew");

        clock.advanceSeconds(1.9);
        assertEquals(List.of("play ring.wav at 0.5"), events, "the ring came back before its pause");
        clock.advanceSeconds(0.2);
        assertEquals(List.of("play ring.wav at 0.5", "play ring.wav at 0.8"), events);
    }

    @Test
    @DisplayName("a missing media module silences the player for good")
    void missingMediaModuleSilences() {
        List<String> tried = new ArrayList<>();
        StandardChatSoundPlayer withoutMedia = new StandardChatSoundPlayer(source -> {
            tried.add(source);
            throw new NoClassDefFoundError("javafx/scene/media/AudioClip");
        }, clock);

        withoutMedia.play(PING, 0.5);
        withoutMedia.play(SONG, 0.5);

        assertEquals(List.of("file:/ping.wav"), tried);
    }
}
