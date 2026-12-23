package org.karthu.fx.chat;

import javafx.scene.media.AudioClip;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The {@linkplain ChatSoundPlayer#standard() standard player}, on JavaFX's media. It keeps the clip of each sound it
 * played under the sound's id, since a notification sound is played again and again. A sound whose source changes
 * under its id, such as a reader's own sound replaced by another file, is loaded anew and the clip before it let go,
 * so that the player holds no more clips than the application has sounds.
 *
 * <p>One sound rings at a time, for at most {@link #LONGEST}. A sound that starts stops the one still ringing, so that
 * a long sound and the next one never sound together, nor two sounds the reader tries out one after the other in a
 * room's settings. A sound of the host's own that lasts longer, such as a whole song a reader chose as a notification,
 * stops after that time, since a notification only has to be heard.
 *
 * <p>A missing {@code javafx.media} is the end of its sound: the module cannot arrive while the application runs, so
 * it logs one line and stays silent from then on. Any other failure, a source it cannot read or a system whose sound
 * is busy, it logs once and then swallows, since the next sound may well play.
 */
final class StandardChatSoundPlayer implements ChatSoundPlayer {

    private static final Logger log = LoggerFactory.getLogger(StandardChatSoundPlayer.class);

    /** How long a sound rings at most. */
    static final Duration LONGEST = Duration.ofSeconds(5);

    /**
     * The one standard player, which {@link ChatSoundPlayer#standard()} gives. Its loader is a lambda rather than a
     * reference to the constructor, so that making the player loads nothing of the media module, which may be missing.
     */
    static final StandardChatSoundPlayer INSTANCE =
            new StandardChatSoundPlayer(source -> new MediaClip(source), ChatClock.FX);

    /** A sound loaded and ready to ring: JavaFX's audio clip, or a recorder in a test, which plays nothing. */
    interface Clip {

        /**
         * Starts the sound, without waiting for it to end.
         *
         * @param volume how loud, from 0.0 to 1.0
         */
        void play(double volume);

        /** Stops the sound, wherever it is. */
        void stop();
    }

    /** Loads the clip of a source. */
    private final Function<String, Clip> loader;
    /** The clock that ends a sound after {@link #LONGEST}. */
    private final ChatClock clock;

    /** The clip of each sound played, under the sound's id. */
    private final Map<String, Loaded> clips = new ConcurrentHashMap<>();

    /** The clip that rings at the moment, null while none. */
    private Clip ringing;
    /** Cancels the end of the clip that rings at the moment. */
    private Runnable cancelEnd = () -> { };

    /** Whether the media module is missing, after which no sound of this run can play. */
    private volatile boolean silent;

    /** Whether a failure of a sound was logged, so that one that keeps failing fills no log. */
    private volatile boolean warned;

    /**
     * Creates a player. The application has the one of {@link #INSTANCE}, and a test makes its own with a loader that
     * records and a clock it advances itself.
     *
     * @param loader loads the clip of a source, throwing for one it cannot load
     * @param clock  the clock that ends a sound after {@link #LONGEST}
     */
    StandardChatSoundPlayer(Function<String, Clip> loader, ChatClock clock) {
        this.loader = loader;
        this.clock = clock;
    }

    @Override
    public void play(ChatSound sound, double volume) {
        if (silent || sound.source().isEmpty()) {
            return;
        }
        try {
            Clip clip = clips.compute(sound.id(), (id, was) -> was != null && was.source().equals(sound.source())
                    ? was : new Loaded(sound.source(), loader.apply(sound.source()))).clip();
            stopRinging();
            clip.play(Math.clamp(volume, 0.0, 1.0));
            ringing = clip;
            cancelEnd = clock.after(LONGEST, this::stopRinging);
        } catch (LinkageError missing) {
            silent = true;
            log.warn("The chat has no sound: {}", String.valueOf(missing));
        } catch (RuntimeException failure) {
            if (!warned) {
                warned = true;
                log.warn("The chat could not play a sound.", failure);
            }
        }
    }

    /** Stops the sound that rings at the moment, if any, and forgets its end. */
    private void stopRinging() {
        cancelEnd.run();
        cancelEnd = () -> { };
        Clip was = ringing;
        ringing = null;
        if (was != null) {
            was.stop();
        }
    }

    /** A clip and the source it was loaded from. */
    private record Loaded(String source, Clip clip) {
    }

    /** A clip of JavaFX's media, the only class of the player that touches the media module. */
    private static final class MediaClip implements Clip {

        private final AudioClip clip;

        MediaClip(String source) {
            clip = new AudioClip(source);
        }

        @Override
        public void play(double volume) {
            clip.play(volume);
        }

        @Override
        public void stop() {
            clip.stop();
        }
    }
}
