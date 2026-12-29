package org.karthu.fx.chat;

import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;

import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * The model's ring tone: one repetition of the {@linkplain ChatModel#ringSoundProperty() ring sound} for all that
 * rings for the reader, through the model's {@linkplain ChatModel#soundPlayerProperty() player}. It rings while a
 * ringing that is not missed is in the model's list, the model is connected, ringing is not muted and the tone is not
 * {@link ChatSound#NONE}, and stops once one of them no longer holds. A change of the tone, its volume or the player
 * while it rings takes the repetition's place. The model keeps one and listens to nothing else: the notification
 * sounds and their switches are none of its business.
 */
final class RingTone {

    /** The pause after each play of the ring sound. */
    static final Duration PAUSE = Duration.ofMillis(1500);

    private final ChatModel model;
    /** Looks again at everything on any change. */
    private final ChangeListener<Object> change = (observable, was, now) -> update();
    /** The ringings whose {@code missed} the tone listens to. */
    private final Set<ChatRinging> watched = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The player that repeats the tone, null while nothing rings. */
    private ChatSoundPlayer player;
    /** The tone it repeats. */
    private ChatSound sound;
    /** The volume it repeats it at. */
    private double volume;

    RingTone(ChatModel model) {
        this.model = model;
        model.getRingings().addListener((ListChangeListener<ChatRinging>) list -> {
            follow();
            update();
        });
        model.connectedProperty().addListener(change);
        model.ringMutedProperty().addListener(change);
        model.ringSoundProperty().addListener(change);
        model.ringVolumeProperty().addListener(change);
        model.soundPlayerProperty().addListener(change);
        follow();
        update();
    }

    /** Whether the tone rings at the moment, which keeps the notification sounds quiet. */
    boolean isRinging() {
        return player != null;
    }

    /** Listens to the {@code missed} of each ringing in the list, and of none that left it. */
    private void follow() {
        Set<ChatRinging> now = Collections.newSetFromMap(new IdentityHashMap<>());
        now.addAll(model.getRingings());
        for (ChatRinging gone : Set.copyOf(watched)) {
            if (!now.contains(gone)) {
                gone.missedProperty().removeListener(change);
                watched.remove(gone);
            }
        }
        for (ChatRinging added : now) {
            if (watched.add(added)) {
                added.missedProperty().addListener(change);
            }
        }
    }

    /** Starts, changes or stops the repetition as the model stands now. */
    private void update() {
        ChatSoundPlayer current = model.getSoundPlayer();
        ChatSound tone = model.getRingSound();
        double loudness = model.getRingVolume();
        boolean rings = model.isConnected() && !model.isRingMuted() && !ChatSound.NONE.equals(tone)
                && model.getRingings().stream().anyMatch(ringing -> !ringing.isMissed());
        if (player != null && (!rings || player != current)) {
            ChatSoundPlayer stopping = player;
            player = null;
            call(stopping::stopRepeating);
        }
        if (rings && (player == null || !tone.equals(sound) || loudness != volume)) {
            player = current;
            sound = tone;
            volume = loudness;
            call(() -> current.repeat(tone, loudness, PAUSE));
        }
    }

    /** Calls the player, whose failure the model logs once and the chat goes on without. */
    private void call(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException | LinkageError failure) {
            model.playerFailed(failure);
        }
    }
}
