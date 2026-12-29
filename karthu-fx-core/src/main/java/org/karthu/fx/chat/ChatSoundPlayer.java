package org.karthu.fx.chat;

/**
 * Plays the notification sound of an arriving message. The {@linkplain #standard() standard player} plays the WAV
 * files of {@link ChatSound#standard(ChatTexts)} and whatever else JavaFX's media can play, and a host that has a sound
 * system of its own writes a player of its own:
 * <pre>{@code
 * ChatSoundPlayer player = (sound, volume) -> mixer.play(sound.id(), volume);
 * }</pre>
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
     * The player the chat uses while the host sets none: it plays a sound's source as a URL through JavaFX's media,
     * WAV in PCM and MP3 among others, and keeps the clip of each sound under the sound's id, loading it anew once its
     * source changes. MP3 plays on Linux only where the system has FFmpeg's libavcodec, and a sound the system cannot
     * decode stays silent, which JavaFX does not report. One sound plays at a time, for at most five seconds: a sound
     * that starts stops the one still playing, and a longer sound, such as a song a reader chose, stops after five
     * seconds. It goes silent for good once the media module turns out to be missing, and logs a sound that fails to
     * load once and goes on, both with one line in the log.
     *
     * @return the standard player, the same one every time
     * @since 1.1.0-RC3
     */
    static ChatSoundPlayer standard() {
        return StandardChatSoundPlayer.INSTANCE;
    }
}
