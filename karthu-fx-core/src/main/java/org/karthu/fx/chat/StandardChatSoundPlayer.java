package org.karthu.fx.chat;

import javafx.scene.media.AudioClip;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@linkplain ChatSoundPlayer#standard() standard player}, on JavaFX's media. It keeps every clip it has loaded,
 * since a notification sound is played again and again.
 *
 * <p>A missing {@code javafx.media} is the end of its sound: the module cannot arrive while the application runs, so
 * it logs one line and stays silent from then on. Any other failure, a source it cannot read or a system whose sound
 * is busy, it logs once and then swallows, since the next sound may well play.
 */
final class StandardChatSoundPlayer implements ChatSoundPlayer {

    private static final Logger log = LoggerFactory.getLogger(StandardChatSoundPlayer.class);

    /** The one standard player, which {@link ChatSoundPlayer#standard()} gives. */
    static final StandardChatSoundPlayer INSTANCE = new StandardChatSoundPlayer();

    private final Map<String, AudioClip> clips = new ConcurrentHashMap<>();

    /** Whether the media module is missing, after which no sound of this run can play. */
    private volatile boolean silent;

    /** Whether a failure of a sound was logged, so that one that keeps failing fills no log. */
    private volatile boolean warned;

    private StandardChatSoundPlayer() {
    }

    @Override
    public void play(ChatSound sound, double volume) {
        if (silent || sound.source().isEmpty()) {
            return;
        }
        try {
            clips.computeIfAbsent(sound.source(), AudioClip::new).play(Math.clamp(volume, 0.0, 1.0));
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
}
