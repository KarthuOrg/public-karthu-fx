package org.karthu.fx.chat;

import javafx.scene.control.Button;
import org.karthu.fx.chat.ChatTestHost.Answer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.karthu.fx.chat.ChatRingBarTest.rows;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;

/**
 * What opening a room answers of what rings there, through the chat view's public interface, driven by a small test
 * host that opens rooms as the chat list does, by the model's open room: the incoming ringings of the room the reader
 * is coming to, the reader's own ones stopped, the missed ones dropped, and nothing for a ringing of the room that was
 * open when it came.
 */
@ExtendWith(OnFxThread.class)
class ChatViewRingAnswersTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("opening a room answers coming to each of its incoming ringings, stopped to the reader's own ones and"
            + " drops the missed ones with null, and leaves the other rooms' ringings alone")
    void openingARoomAnswersItsRingings() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom carl = host.direct(host.carl);
        laidOut(host.viewAnswering());
        ChatRinging anna = host.incoming(family, host.anna);
        ChatRinging fromCarl = host.incoming(carl, host.carl);
        ChatRinging own = host.ringing(family, host.me, ChatRinging.Kind.OWN, "PC");
        ChatRinging ben = host.incoming(family, host.ben);
        ben.setMissed(true);

        host.model.setOpenRoom(family);

        assertEquals(List.of(new Answer(anna, ChatRingAnswer.COMING), new Answer(own, ChatRingAnswer.STOPPED),
                new Answer(ben, null)), host.answers);
        assertEquals(List.of(anna, fromCarl, own, ben), host.model.getRingings(), "the view changed the list");
    }

    @Test
    @DisplayName("a ringing of the room open when it comes stays unanswered until the reader opens its room again")
    void theRoomOpenWhenItComes() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewAnswering());

        ChatRinging rings = host.incoming(anna, host.anna);
        relayOut(view);
        assertEquals(List.of(), host.answers, "the open room answered a ringing as it came");

        host.model.setOpenRoom(ben);
        assertEquals(List.of(), host.answers, "leaving the room answered");
        host.model.setOpenRoom(anna);
        assertEquals(List.of(new Answer(rings, ChatRingAnswer.COMING)), host.answers);
    }

    @Test
    @DisplayName("Go to chat answers coming once for its ringing, and the opening answers the room's other ringings")
    void goToChatAndTheOtherRingingsOfItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatView view = host.viewAnswering();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        ChatRinging anna = host.incoming(family, host.anna);
        ChatRinging ben = host.incoming(family, host.ben);
        relayOut(bar);

        ((Button) rows(bar).get(1).lookup(".chat-ring-bar-go")).fire();

        assertEquals(List.of(new Answer(anna, ChatRingAnswer.COMING), new Answer(ben, ChatRingAnswer.COMING)),
                host.answers);
    }

    @Test
    @DisplayName("a ringing the host takes out while the view answers the room's ringings gets no answer")
    void aRingingTakenOutMeanwhile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatView view = laidOut(host.view());
        ChatRinging anna = host.incoming(family, host.anna);
        host.incoming(family, host.ben);
        view.setOnRingAnswer((ringing, answer) -> {
            host.answers.add(new Answer(ringing, answer));
            host.model.getRingings().removeIf(each -> each.getRoom() == ringing.getRoom());
        });

        host.model.setOpenRoom(family);

        assertEquals(List.of(new Answer(anna, ChatRingAnswer.COMING)), host.answers);
    }
}
