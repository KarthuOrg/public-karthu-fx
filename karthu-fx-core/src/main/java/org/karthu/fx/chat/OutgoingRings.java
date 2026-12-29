package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.beans.value.WeakChangeListener;

import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The reader's rings from a chat view: what the bell in the header and the command <i>Ring</i> show and do for the open
 * room. The view keeps one; it hands every ring to the host's {@link ChatView#onRingProperty() onRing} and the end of
 * a running one to {@link ChatView#onEndRingProperty() onEndRing}.
 */
final class OutgoingRings {

    /** How long a room's bell stays disabled after a ring the reader rang in the view ended. */
    static final Duration HOLD = Duration.ofSeconds(30);

    /**
     * How long after a ring's stage succeeded the view waits for the host to set the room's outgoing ring: a ring it
     * sets later is taken for one from another device of the reader, which holds no bell.
     */
    static final Duration WAIT = Duration.ofSeconds(30);

    private final ChatView view;
    private final ChatModel model;
    /** Whether the open room has a bell: while the host has set {@code onRing} and a room is open. */
    private final ReadOnlyBooleanWrapper shown = new ReadOnlyBooleanWrapper(this, "shown");
    /** Whether the reader's ring runs in the open room, which makes the bell <i>End ring</i>. */
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running");
    /**
     * Whether the open room's bell is enabled: while the reader may send into the room and no ring of the room's
     * waits for its stage; while the reader's ring runs, as <i>End ring</i>, while the host has set {@code onEndRing}.
     */
    private final ReadOnlyBooleanWrapper enabled = new ReadOnlyBooleanWrapper(this, "enabled");
    /** Whether the reader may ring the open room now, which the command <i>Ring</i> does. */
    private final ReadOnlyBooleanWrapper ringable = new ReadOnlyBooleanWrapper(this, "ringable");
    /** The rooms whose ring waits for the stage {@code onRing} returned. */
    private final Set<ChatRoom> sending = Collections.newSetFromMap(new IdentityHashMap<>());
    /**
     * What watches the outgoing ring of each room the reader rang in the view until that ring ends, or until the wait for
     * it is over, weakly, so that a room never holds on to the view; the strong listener lies here.
     */
    private final Map<ChatRoom, Following> rang = new IdentityHashMap<>();
    /** The rooms whose bell is held after the reader's ring ended, each with what cancels the end of the hold. */
    private final Map<ChatRoom, Runnable> held = new IdentityHashMap<>();
    /** Watches what the open room's bell depends on, the open room's outgoing ring among it. */
    private final Watch watch = new Watch(this::show);
    /** Watches the open room, whose outgoing ring the bell follows. */
    private final Watch roomWatch = new Watch(this::rewatch);

    OutgoingRings(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        roomWatch.values(model.openRoomProperty());
        rewatch();
    }

    /** Whether the open room has a bell. */
    ReadOnlyBooleanProperty shownProperty() {
        return shown.getReadOnlyProperty();
    }

    /** Whether the reader's ring runs in the open room. */
    ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    /** Whether the open room's bell is enabled. */
    ReadOnlyBooleanProperty enabledProperty() {
        return enabled.getReadOnlyProperty();
    }

    /** Whether the reader may ring the open room now: the bell rings, it is no <i>End ring</i>. */
    ReadOnlyBooleanProperty ringableProperty() {
        return ringable.getReadOnlyProperty();
    }

    /** The reader pressed the open room's bell: it ends the reader's ring that runs in it, else it rings the room. */
    void press(ChatRoom room) {
        if (room != null && room.getOutgoingRing() != null) {
            endRing(room);
        } else {
            ring(room);
        }
    }

    /**
     * The reader rings a room, by the bell or the command: the view hands it to the host, and the room's bell waits
     * until the stage the host returned completes; nothing while the room's bell does not ring.
     */
    void ring(ChatRoom room) {
        Function<ChatRoom, CompletionStage<?>> handler = view.getOnRing();
        if (handler == null || !mayRing(room)) {
            return;
        }
        sending.add(room);
        follow(room);
        show();
        CompletionStage<?> stage;
        try {
            stage = handler.apply(room);
        } catch (RuntimeException | Error thrown) {
            sent(room, thrown);
            throw thrown;
        }
        if (stage == null) {
            sent(room, null);
        } else {
            stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> sent(room, thrown)));
        }
    }

    /** The reader ends the ring of theirs that runs in a room: the view hands the room to the host. */
    private void endRing(ChatRoom room) {
        Consumer<ChatRoom> handler = view.getOnEndRing();
        if (handler != null && mayEnd(room)) {
            handler.accept(room);
        }
    }

    /**
     * Whether the reader may ring a room now: while it is open with a bell, may be sent to, has no ring of the
     * reader's running, waits for no stage and is not held after a ring.
     */
    private boolean mayRing(ChatRoom room) {
        return bellOf(room) && room.getOutgoingRing() == null && !sending.contains(room) && !held.containsKey(room);
    }

    /** Whether the reader may end the ring of theirs that runs in a room now, by its bell. */
    private boolean mayEnd(ChatRoom room) {
        return bellOf(room) && room.getOutgoingRing() != null && view.getOnEndRing() != null;
    }

    /** Whether a room is the open room, has a bell and may be sent to. */
    private boolean bellOf(ChatRoom room) {
        return room != null && room == model.getOpenRoom() && view.getOnRing() != null && view.maySend().get();
    }

    /**
     * A ring's stage completed, or the host returned none: the room's bell waits no longer. A ring that failed is no
     * ring of the reader's: its room is held by nothing afterwards. One that went out waits {@link #WAIT} by the
     * model's clock for the host to set the room's outgoing ring, unless it is set already.
     */
    private void sent(ChatRoom room, Throwable failure) {
        sending.remove(room);
        Following following = rang.get(room);
        if (failure != null) {
            unfollow(room);
        } else if (following != null && room.getOutgoingRing() == null) {
            following.cancelWait = model.clock().after(WAIT, () -> {
                if (rang.get(room) == following && room.getOutgoingRing() == null) {
                    unfollow(room);
                }
            });
        }
        show();
    }

    /**
     * Follows the outgoing ring of a room the reader rings in the view: once the ring the host set there goes back to
     * null, the room's bell is held. A host that sets none within {@link #WAIT} after the stage succeeded is followed no
     * more.
     */
    private void follow(ChatRoom room) {
        if (!rang.containsKey(room)) {
            Following following = new Following(room);
            rang.put(room, following);
            room.outgoingRingProperty().addListener(following.weak);
        }
    }

    /** No longer follows a room's outgoing ring, nor waits for it. */
    private void unfollow(ChatRoom room) {
        Following following = rang.remove(room);
        if (following != null) {
            following.cancelWait.run();
            room.outgoingRingProperty().removeListener(following.weak);
        }
    }

    /** Holds a room's bell for {@link #HOLD} by the model's clock, after the reader's ring there ended. */
    private void hold(ChatRoom room) {
        Runnable before = held.put(room, model.clock().after(HOLD, () -> {
            held.remove(room);
            show();
        }));
        if (before != null) {
            before.run();
        }
        show();
    }

    /** Watches what the bell of the room that is open now depends on, and shows it. */
    private void rewatch() {
        watch.clear();
        watch.values(view.onRingProperty(), view.onEndRingProperty(), view.maySend());
        ChatRoom room = model.getOpenRoom();
        if (room != null) {
            watch.values(room.outgoingRingProperty());
        }
        show();
    }

    /**
     * What follows a room's outgoing ring: the listener, which the rings hold, its weak wrapper on the room's property,
     * and what cancels the end of the wait for the host to set the ring. The wait ends once the host sets it, and the
     * bell is held once the ring goes back to null.
     */
    private final class Following implements ChangeListener<ChatMessage> {

        private final ChatRoom room;
        private final WeakChangeListener<ChatMessage> weak = new WeakChangeListener<>(this);
        private Runnable cancelWait = () -> { };

        Following(ChatRoom room) {
            this.room = room;
        }

        @Override
        public void changed(ObservableValue<? extends ChatMessage> observable, ChatMessage was, ChatMessage now) {
            if (now != null) {
                cancelWait.run();
                cancelWait = () -> { };
            } else if (was != null) {
                unfollow(room);
                hold(room);
            }
        }
    }

    /** Shows the open room's bell as its state is now. */
    private void show() {
        ChatRoom room = model.getOpenRoom();
        shown.set(view.getOnRing() != null && room != null);
        running.set(room != null && room.getOutgoingRing() != null);
        ringable.set(mayRing(room));
        enabled.set(running.get() ? mayEnd(room) : ringable.get());
    }
}
