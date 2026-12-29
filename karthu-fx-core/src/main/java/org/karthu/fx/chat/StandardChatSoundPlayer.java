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
 * <p>One sound plays at a time, for at most {@link #LONGEST}. A sound that starts stops the one still playing, so that
 * a long sound and the next one never sound together, nor two sounds the reader tries out one after the other in a
 * room's settings. A sound of the host's own that lasts longer, such as a whole song a reader chose as a notification,
 * stops after that time, since a notification only has to be heard.
 *
 * <p>It repeats a sound, while something rings for the reader, by watching its clip: every {@link #POLL} it looks
 * whether the clip still plays, and once it ended, by itself or after {@link #LONGEST}, it waits for the pause and
 * plays the sound again. A sound played meanwhile takes the clip's place, and the repetition waits for its end
 * instead; the end of the repetition stops its own play alone, never a sound played meanwhile, also not one of the
 * same clip. A repeat of the sound that repeats keeps the repetition, and its next play takes the new volume.
 *
 * <p>A missing {@code javafx.media} is the end of its sound: the module cannot arrive while the application runs, so
 * it logs one line and stays silent from then on. Any other failure, a source it cannot read or a system whose sound
 * is busy, it logs once and then swallows, since the next sound may well play.
 */
final class StandardChatSoundPlayer implements ChatSoundPlayer {

    private static final Logger log = LoggerFactory.getLogger(StandardChatSoundPlayer.class);

    /** How long a sound plays at most. */
    static final Duration LONGEST = Duration.ofSeconds(5);

    /** How often the player looks whether the sound of a repetition still plays. */
    static final Duration POLL = Duration.ofMillis(100);

    /**
     * The one standard player, which {@link ChatSoundPlayer#standard()} gives. Its loader is a lambda rather than a
     * reference to the constructor, so that making the player loads nothing of the media module, which may be missing.
     */
    static final StandardChatSoundPlayer INSTANCE =
            new StandardChatSoundPlayer(source -> new MediaClip(source), ChatClock.FX);

    /** A sound loaded and ready to play: JavaFX's audio clip, or a recorder in a test, which plays nothing. */
    interface Clip {

        /**
         * Starts the sound, without waiting for it to end.
         *
         * @param volume how loud, from 0.0 to 1.0
         */
        void play(double volume);

        /** Stops the sound, wherever it is. */
        void stop();

        /**
         * Whether the sound plays at the moment: from its start until its end or its stop.
         *
         * @return true while the sound plays
         */
        boolean isPlaying();
    }

    /** Loads the clip of a source. */
    private final Function<String, Clip> loader;
    /** The clock that ends a sound after {@link #LONGEST}. */
    private final ChatClock clock;

    /** The clip of each sound played, under the sound's id. */
    private final Map<String, Loaded> clips = new ConcurrentHashMap<>();

    /** The clip that plays at the moment, null while none. */
    private Clip playing;
    /** Cancels the end of the clip that plays at the moment. */
    private Runnable cancelEnd = () -> { };

    /** The repetition that runs, null while none. */
    private Repetition repetition;
    /**
     * The clip of the repetition's own play while it plays, which the repetition's end stops; null once a sound played
     * meanwhile took its place, even one of the same clip, which the end of the repetition leaves alone.
     */
    private Clip repeated;
    /** Cancels the next look at the clip, or the next play of the repetition, whichever waits. */
    private Runnable cancelNext = () -> { };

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
        if (start(sound, volume)) {
            repeated = null;
        }
    }

    /**
     * Starts a sound in place of the one that plays, for at most {@link #LONGEST}, and has a repetition that runs look
     * for its end.
     *
     * @return whether the sound started
     */
    private boolean start(ChatSound sound, double volume) {
        if (silent || sound.source().isEmpty()) {
            return false;
        }
        boolean started = false;
        try {
            Clip clip = clips.compute(sound.id(), (id, was) -> was != null && was.source().equals(sound.source())
                    ? was : new Loaded(sound.source(), loader.apply(sound.source()))).clip();
            stopPlaying();
            clip.play(Math.clamp(volume, 0.0, 1.0));
            playing = clip;
            cancelEnd = clock.after(LONGEST, this::stopPlaying);
            started = true;
        } catch (LinkageError missing) {
            silent = true;
            log.warn("The chat has no sound: {}", String.valueOf(missing));
        } catch (RuntimeException failure) {
            if (!warned) {
                warned = true;
                log.warn("The chat could not play a sound.", failure);
            }
        }
        if (repetition != null) {
            follow();
        }
        return started;
    }

    /**
     * {@inheritDoc} A repeat of the sound that repeats, by its id and source, keeps the play that runs or the pause it
     * waits in, and the next play takes the new volume and the pause after it the new pause.
     */
    @Override
    public void repeat(ChatSound sound, double volume, Duration pause) {
        Repetition next = new Repetition(sound, volume, pause.isNegative() ? Duration.ZERO : pause);
        if (repetition != null && repetition.sound().id().equals(sound.id())
                && repetition.sound().source().equals(sound.source())) {
            repetition = next;
            return;
        }
        stopRepeating();
        repetition = next;
        playRepetition();
    }

    @Override
    public void stopRepeating() {
        if (repetition == null) {
            return;
        }
        repetition = null;
        cancelNext.run();
        cancelNext = () -> { };
        if (playing != null && playing == repeated) {
            stopPlaying();
        }
        repeated = null;
    }

    /** Plays the repetition's sound once more, unless the repetition stopped or no sound can play. */
    private void playRepetition() {
        Repetition now = repetition;
        if (now == null || silent) {
            return;
        }
        if (start(now.sound(), now.volume())) {
            repeated = playing;
        }
    }

    /** Looks at the clip that plays in a moment, for the end after which the repetition pauses. */
    private void follow() {
        cancelNext.run();
        cancelNext = clock.after(POLL, this::look);
    }

    /**
     * Looks whether the clip still plays: while it does, again in a moment; once it ended, the player forgets it and
     * plays the repetition's sound again after the pause.
     */
    private void look() {
        Repetition now = repetition;
        if (now == null) {
            return;
        }
        if (playing != null && playing.isPlaying()) {
            cancelNext = clock.after(POLL, this::look);
            return;
        }
        cancelEnd.run();
        cancelEnd = () -> { };
        playing = null;
        cancelNext = clock.after(now.pause(), this::playRepetition);
    }

    /** Stops the sound that plays at the moment, if any, and forgets its end. */
    private void stopPlaying() {
        cancelEnd.run();
        cancelEnd = () -> { };
        Clip was = playing;
        playing = null;
        if (was != null) {
            was.stop();
        }
    }

    /** A clip and the source it was loaded from. */
    private record Loaded(String source, Clip clip) {
    }

    /** A sound repeated with its volume and the pause after each play. */
    private record Repetition(ChatSound sound, double volume, Duration pause) {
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

        @Override
        public boolean isPlaying() {
            return clip.isPlaying();
        }
    }
}
