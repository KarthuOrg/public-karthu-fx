package org.karthu.fx.chat;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * What the reader does with what rings for them, from a chat view and its {@link ChatRingBar}: the answers it hands to
 * the host's {@link ChatView#onRingAnswerProperty() onRingAnswer}. The view keeps one. Opening a room answers what
 * rings there, as the reader comes to it: coming to an incoming ringing, stopped to the reader's own one, and null to
 * a missed one, which drops it; a ringing of the room that was open when it came is answered only once the reader
 * opens its room again. It changes no list of the model: the host takes a ringing out once it is answered.
 */
final class RingAnswers {

    private final ChatView view;
    private final ChatModel model;
    /** Answers the ringings of the room that opens; the model holds it weakly, the strong reference lies here. */
    private final ChangeListener<ChatRoom> opening = (observable, was, room) -> opened(room);
    /** The ringing whose <i>Go to chat</i> opens its room at the moment, which answers it itself; null while none. */
    private ChatRinging going;

    RingAnswers(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        model.openRoomProperty().addListener(new WeakChangeListener<>(opening));
    }

    /**
     * The reader chose <i>Go to chat</i> on a ringing: the view opens its room on the tab <i>Chat</i>, which answers
     * the room's other ringings, and the reader is coming, or for a missed ringing drops it.
     */
    void goToChat(ChatRinging ringing) {
        ChatRoom room = ringing.getRoom();
        if (model.getOpenRoom() != room) {
            going = ringing;
            try {
                model.setOpenRoom(room);
            } finally {
                going = null;
            }
        }
        view.showChatTab();
        answer(ringing, ringing.isMissed() ? null : ChatRingAnswer.COMING);
    }

    /** Hands the reader's answer to a ringing to the host, null for a missed one the reader drops. */
    void answer(ChatRinging ringing, ChatRingAnswer answer) {
        BiConsumer<ChatRinging, ChatRingAnswer> handler = view.getOnRingAnswer();
        if (handler != null) {
            handler.accept(ringing, answer);
        }
    }

    /**
     * A room opened: each of its ringings is answered as the reader comes to it, but the one whose <i>Go to chat</i>
     * opened it, and one the host took out meanwhile, as in its answer to one before.
     */
    private void opened(ChatRoom room) {
        if (room == null) {
            return;
        }
        List<ChatRinging> ringings = model.getRingings().stream()
                .filter(ringing -> ringing.getRoom() == room && ringing != going)
                .toList();
        for (ChatRinging ringing : ringings) {
            if (model.getRingings().contains(ringing)) {
                answer(ringing, openingAnswer(ringing));
            }
        }
    }

    /**
     * The answer opening a ringing's room gives it, as the reader comes to it: coming to an incoming one, stopped to the
     * reader's own one, null, which drops it, to a missed one.
     */
    private static ChatRingAnswer openingAnswer(ChatRinging ringing) {
        if (ringing.isMissed()) {
            return null;
        }
        return ringing.getKind() == ChatRinging.Kind.OWN ? ChatRingAnswer.STOPPED : ChatRingAnswer.COMING;
    }
}
