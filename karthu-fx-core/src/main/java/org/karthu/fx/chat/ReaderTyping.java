package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;

import java.time.Duration;
import java.util.function.BiConsumer;

/**
 * The reader's typing as the chat view reports it to its {@code onTyping}, for the room the input shows: {@code true}
 * when the reader's change makes its text not blank while the reader is not writing, so at the first key, and at the
 * first change of a draft the input put back; again {@link #KEEPALIVE} after the call before while the reader has
 * changed the text since, or at the reader's next change once that time has passed; {@code false} when the reader
 * makes the text blank, after {@link #IDLE} without a change, when the reader opens another room or none, and when the
 * reader switches <i>Show me online</i> off. A text of white space only is blank, as it can never become a message. A
 * send ends the typing without a call. Nothing goes without the view's handler, in a personal room, or while <i>Show
 * me online</i> is off. The input tells it only of the reader's own changes, never of the drafts it puts back or the
 * text it clears after a send. The timers run on the view's clock.
 */
final class ReaderTyping {

    /** How long after a call the view says again that the reader writes, while the reader goes on. */
    static final Duration KEEPALIVE = Duration.ofSeconds(3);
    /** How long the reader writes without changing the text before the view tells the host that the reader stopped. */
    static final Duration IDLE = Duration.ofSeconds(5);

    /** What cancels no timer. */
    private static final Runnable NO_TIMER = () -> { };

    private final ChatView view;
    /** The room the reader writes in, as the view last told the host; null while the reader does not write. */
    private ChatRoom room;
    /** Whether the reader changed the text since the last call. */
    private boolean changedSinceCall;
    /** Whether the keepalive's time has passed without a change, so that the next change calls at once. */
    private boolean keepaliveDue;
    /** Cancels the keepalive's timer. */
    private Runnable keepalive = NO_TIMER;
    /** Cancels the timer of the stop after a pause. */
    private Runnable idle = NO_TIMER;

    /** Stops the reader's typing when the reader switches <i>Show me online</i> off; held for the weak listener. */
    private final InvalidationListener showMeOnlineListener;

    ReaderTyping(ChatView view) {
        this.view = view;
        ChatModel model = view.getModel();
        showMeOnlineListener = observable -> {
            if (!model.isShowMeOnline()) {
                stop();
            }
        };
        model.showMeOnlineProperty().addListener(new WeakInvalidationListener(showMeOnlineListener));
    }

    /**
     * The reader changed the text of the room the input shows: it starts the typing, or keeps it going and puts the
     * stop after a pause off, or stops it once the text is blank.
     *
     * @param shown the room the input shows
     * @param blank whether the text is blank after the change, empty or of white space only
     */
    void changed(ChatRoom shown, boolean blank) {
        if (blank) {
            stop();
            return;
        }
        boolean starts = room == null;
        if (starts && !goesOut(shown)) {
            return;
        }
        room = shown;
        idle.run();
        idle = view.clock().after(IDLE, this::stop);
        if (starts || keepaliveDue) {
            writes();
        } else {
            changedSinceCall = true;
        }
    }

    /**
     * Whether the reader's typing in a room goes to the host: while the view has the handler, never in a personal room,
     * nor while the reader's <i>Show me online</i> is off.
     */
    private boolean goesOut(ChatRoom in) {
        return view.getOnTyping() != null && in != null && in.getKind() != ChatRoomKind.PERSONAL
                && view.getModel().isShowMeOnline();
    }

    /**
     * Tells the host that the reader stopped writing, if the reader writes: the reader made the text blank, paused,
     * opened another room or none, or switched <i>Show me online</i> off.
     */
    void stop() {
        ChatRoom was = end();
        if (was != null) {
            call(was, false);
        }
    }

    /** The reader sent what they wrote: their typing ends without a call, since the message ends the others' hint. */
    void sent() {
        end();
    }

    /**
     * Ends the reader's typing and its timers without a call.
     *
     * @return the room the reader wrote in, null for none
     */
    private ChatRoom end() {
        ChatRoom was = room;
        keepalive.run();
        idle.run();
        keepalive = NO_TIMER;
        idle = NO_TIMER;
        room = null;
        return was;
    }

    /** Tells the host that the reader writes in the room, and plans the keepalive. */
    private void writes() {
        changedSinceCall = false;
        keepaliveDue = false;
        keepalive = view.clock().after(KEEPALIVE, this::keepaliveTime);
        call(room, true);
    }

    /** The keepalive's time: the host hears again that the reader writes if the reader changed the text since. */
    private void keepaliveTime() {
        keepalive = NO_TIMER;
        if (changedSinceCall) {
            writes();
        } else {
            keepaliveDue = true;
        }
    }

    /** Hands the room and whether the reader writes to the view's handler, if it has one. */
    private void call(ChatRoom in, boolean typing) {
        BiConsumer<ChatRoom, Boolean> handler = view.getOnTyping();
        if (handler != null) {
            handler.accept(in, typing);
        }
    }
}
