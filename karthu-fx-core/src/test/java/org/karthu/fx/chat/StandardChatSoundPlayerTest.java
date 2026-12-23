package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The standard player's rules of ringing: one sound at a time, for at most five seconds, each file loaded once, and
 * what it does when a sound fails. A loader that records stands in for JavaFX's media and a clock the test advances
 * itself stands in for the end of a sound, so no test makes a sound and none waits.
 */
class StandardChatSoundPlayerTest {

    private static final ChatSound PING = new ChatSound("ping", "Ping", "file:/ping.wav");
    private static final ChatSound SONG = new ChatSound("own", "Own sound", "file:/song.mp3");

    /** What the clips were asked to do, in order, such as {@code "play ping.wav at 0.5"}. */
    private final List<String> events = new ArrayList<>();
    /** The sources the player loaded, in order. */
    private final List<String> loaded = new ArrayList<>();
    private final TestClock clock = new TestClock();
    private final StandardChatSoundPlayer player = new StandardChatSoundPlayer(this::load, clock);

    /** Loads a clip that records what it is asked to do, under its file's name. */
    private StandardChatSoundPlayer.Clip load(String source) {
        loaded.add(source);
        String name = source.substring(source.lastIndexOf('/') + 1);
        return new StandardChatSoundPlayer.Clip() {
            @Override
            public void play(double volume) {
                events.add("play " + name + " at " + volume);
            }

            @Override
            public void stop() {
                events.add("stop " + name);
            }
        };
    }

    @Test
    @DisplayName("a sound that starts stops the one still ringing")
    void nextSoundStopsTheOneRinging() {
        player.play(SONG, 0.5);
        clock.advanceSeconds(2);
        player.play(PING, 0.8);

        assertEquals(List.of("play song.mp3 at 0.5", "stop song.mp3", "play ping.wav at 0.8"), events);
    }

    @Test
    @DisplayName("a sound rings five seconds at most")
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
    @DisplayName("a sound that rings again has five seconds of its own, and the end of the first one stops nothing")
    void soundThatRingsAgainHasItsOwnFiveSeconds() {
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
