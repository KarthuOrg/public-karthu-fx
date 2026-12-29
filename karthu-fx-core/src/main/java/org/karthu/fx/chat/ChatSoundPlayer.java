package org.karthu.fx.chat;

import java.time.Duration;

/**
 * Plays the notification sound of an arriving message. The {@linkplain #standard() standard player} plays the WAV
 * files of {@link ChatSound#standard(ChatTexts)} and whatever else JavaFX's media can play, and a host that has a sound
 * system of its own writes a player of its own:
 * <pre>{@code
 * ChatSoundPlayer player = (sound, volume) -> mixer.play(sound.id(), volume);
 * }</pre>
 *
 * <p>While something rings for the reader, the chat {@linkplain #repeat(ChatSound, double, Duration) repeats} the
 * model's {@linkplain ChatModel#ringSoundProperty() ring sound} until it {@linkplain #stopRepeating() stops}. A player
 * of one method, as above, rings once instead, since the two methods have defaults; a player of the host's own that
 * should ring on overrides both.
 *
 * <p>The standard player needs the module {@code javafx.media}, which the library requires with
 * {@code requires static}: an application that puts it on the module path hears the sounds, and one that leaves it
 * out hears nothing and pays nothing for it.
 *
 * @since 1.1.0-RC3
 */
@FunctionalInterface
public interface ChatSoundPlayer {

    /**
     * Plays a sound, at once and without waiting for it to end. It is called on the JavaFX application thread, never
     * for {@link ChatSound#NONE}, and a player that cannot play the sound stays silent rather than throwing.
     *
     * @param sound  the sound to play
     * @param volume how loud, from 0.0 for silent to 1.0 for the sound's own loudness
     * @since 1.1.0-RC3
     */
    void play(ChatSound sound, double volume);

    /**
     * Plays a sound again and again, with a pause between the end of one play and the start of the next, until
     * {@link #stopRepeating()}: the chat calls it with the model's {@linkplain ChatModel#ringSoundProperty() ring
     * sound} and a pause of 1.5 seconds while something rings for the reader. A call with the sound that repeats, of
     * the same {@linkplain ChatSound#id() id} and {@linkplain ChatSound#source() source}, keeps the repetition and the
     * play that runs, and the next play takes the new volume: the chat calls it so when the reader changes the
     * {@linkplain ChatModel#ringVolumeProperty() ring volume} while it rings, so that a slider does not start the
     * sound again and again. A call with another sound takes the repetition's place at once. Like
     * {@link #play(ChatSound, double)}, it is called on the JavaFX application thread, never for
     * {@link ChatSound#NONE}, and stays silent rather than throwing. The default plays the sound once, so that a
     * player of one method keeps working; the chat calls it once for each tone then, not again for a new volume.
     *
     * @param sound  the sound to repeat
     * @param volume how loud, from 0.0 for silent to 1.0 for the sound's own loudness
     * @param pause  how long to wait after each play before the next one
     * @since 1.1.0-RC3
     */
    default void repeat(ChatSound sound, double volume, Duration pause) {
        play(sound, volume);
    }

    /**
     * Stops the repetition {@link #repeat(ChatSound, double, Duration)} started, its own play at once, when nothing
     * rings for the reader any more; nothing while none runs. A sound {@link #play(ChatSound, double)} plays meanwhile
     * plays on, also one of the same sound, as the reader tries out the ring tone in the settings. It is called on the
     * JavaFX application thread. The default does nothing.
     *
     * @since 1.1.0-RC3
     */
    default void stopRepeating() {
    }

    /**
     * The player the chat uses while the host sets none: it plays a sound's source as a URL through JavaFX's media,
     * WAV in PCM and MP3 among others, and keeps the clip of each sound under the sound's id, loading it anew once its
     * source changes. MP3 plays on Linux only where the system has FFmpeg's libavcodec, and a sound the system cannot
     * decode stays silent, which JavaFX does not report. One sound plays at a time, for at most five seconds: a sound
     * that starts stops the one still playing, and a longer sound, such as a song a reader chose, stops after five
     * seconds. It repeats a sound with its pause after the end of each play, each play still at most five seconds,
     * so that a long sound of the reader's plays five seconds and pauses; a sound played meanwhile, such as one the
     * reader tries out in the settings, plays in its place, and the repetition goes on after it and the pause, and
     * stopping the repetition leaves it playing. A repeat of the sound that repeats keeps it going and plays at the
     * new volume from the next play on. It goes silent for good once the media module turns out to be missing, and
     * logs a sound that fails to load once and goes on, both with one line in the log.
     *
     * @return the standard player, the same one every time
     * @since 1.1.0-RC3
     */
    static ChatSoundPlayer standard() {
        return StandardChatSoundPlayer.INSTANCE;
    }
}
