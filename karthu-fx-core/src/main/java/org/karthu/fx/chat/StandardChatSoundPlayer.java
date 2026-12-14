package org.karthu.fx.chat;

import javafx.scene.media.AudioClip;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@linkplain ChatSoundPlayer#standard() standard player}, on JavaFX's media. It keeps every clip it has loaded,
 * since a notification sound is played again and again, and it answers a failure with one line in the log and silence
 * from then on: a missing {@code javafx.media}, a source it cannot read or a system without sound are nothing the
 * reader can do anything about, and a line per message would fill the log.
 */
final class StandardChatSoundPlayer implements ChatSoundPlayer {

    private static final Logger log = LoggerFactory.getLogger(StandardChatSoundPlayer.class);

    /** The one standard player, which {@link ChatSoundPlayer#standard()} gives. */
    static final StandardChatSoundPlayer INSTANCE = new StandardChatSoundPlayer();

    private final Map<String, AudioClip> clips = new ConcurrentHashMap<>();

    private volatile boolean silent;

    private StandardChatSoundPlayer() {
    }

    @Override
    public void play(ChatSound sound, double volume) {
        if (silent || sound.source().isEmpty()) {
            return;
        }
        try {
            clips.computeIfAbsent(sound.source(), AudioClip::new).play(Math.clamp(volume, 0.0, 1.0));
        } catch (RuntimeException | LinkageError failure) {
            silent = true;
            log.warn("The chat cannot play its sounds and stays silent: {}", String.valueOf(failure));
        }
    }
}
