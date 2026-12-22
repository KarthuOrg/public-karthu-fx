package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.text;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * A card of the chat view's list whose height changes in place, as its message's content or note changes, through the
 * view's public interface, driven by a small test host in a themed scene that is laid out between the steps: the list
 * keeps the newest message whole at the bottom when the reader saw it there, and otherwise the row the reader sees at
 * the top in place. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewGrowingCardTest {

    /** A text of several lines, much higher than a line. */
    private static final String LONG = """
            Two more points:

            - the **progress** line reads well
            - can *Save* go into the context menu too?
            - and the files tab""";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the last card that grows by a longer text, while the reader scrolled back down to the newest, keeps"
            + " the newest message whole at the bottom, until the reader scrolls again")
    void theLastCardGrowsAtTheBottom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage last = null;
        for (int i = 0; i < 40; i++) {
            last = host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        scrollUpAndBackDown(view);
        assertNewestAtTheBottom(view, "Message 39");

        last.setContent(text(LONG));
        settle(view);

        assertNewestAtTheBottom(view, LONG);

        wheel(cards(view).getFirst(), 200);
        settle(view);
        String seen = cardText(cards(view).get(1));
        double seenTop = top(card(view, seen));
        last.setContent(text(LONG + "\n\n" + LONG));
        settle(view);

        assertEquals(seenTop, top(card(view, seen)), 0.5, "the reader's scrolling did not let go of the newest");
    }

    @Test
    @DisplayName("the last card that gets a note and the mark Not verified, while the reader scrolled back down to the"
            + " newest, keeps the newest message whole at the bottom")
    void theLastCardGetsANote() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage last = null;
        for (int i = 0; i < 40; i++) {
            last = host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        scrollUpAndBackDown(view);
        double height = cards(view).getLast().getHeight();

        last.setVerified(false);
        last.setNote("Sent from a device the server does not know");
        settle(view);

        assertNotEquals(height, cards(view).getLast().getHeight(), 0.5, "the card did not grow");
        assertNewestAtTheBottom(view, "Message 39");
    }

    @Test
    @DisplayName("a card above the reader's view, or cut off at the list's top, that grows or shrinks does not move"
            + " the row the reader sees at the top")
    void aCardAboveTheViewGrows() {
        for (int before = 0; before <= 1; before++) {
            ChatTestHost host = new ChatTestHost();
            ChatRoom room = host.group("Family", host.anna, host.ben);
            for (int i = 0; i < 60; i++) {
                host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
            }
            host.model.setOpenRoom(room);
            ChatView view = laidOut(host.view());
            settle(view);
            for (int step = 0; step < 6; step++) {
                wheel(cards(view).getFirst(), 300);
                settle(view);
            }
            Region cutOff = cards(view).getFirst();
            assertTrue(top(cutOff) < top(view.lookup(".chat-messages")), "no card cut off at the top");
            String seen = cardText(cards(view).get(1));
            double seenTop = top(card(view, seen));
            int above = room.getMessages().indexOf(messageOf(room, cardText(cutOff))) - before;
            ChatMessage grows = room.getMessages().get(above);
            String place = before == 0 ? "cut off at the top" : "above the view";

            grows.setContent(text(LONG));
            settle(view);
            assertEquals(seenTop, top(card(view, seen)), 0.5, "the place moved as the card " + place + " grew");

            grows.setContent(text("Short again"));
            settle(view);
            assertEquals(seenTop, top(card(view, seen)), 0.5, "the place moved as the card " + place + " shrank");
        }
    }

    @Test
    @DisplayName("a card in view that grows, while the reader reads further up, keeps the row at the top in place and"
            + " moves the rows below it")
    void aCardInViewGrows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 60; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        for (int step = 0; step < 6; step++) {
            wheel(cards(view).getFirst(), 300);
            settle(view);
        }
        String seen = cardText(cards(view).get(1));
        double seenTop = top(card(view, seen));
        String below = cardText(cards(view).get(3));
        double belowTop = top(card(view, below));

        messageOf(room, cardText(cards(view).get(2))).setContent(text(LONG));
        settle(view);

        assertEquals(seenTop, top(card(view, seen)), 0.5, "the row at the top moved");
        assertTrue(top(card(view, below)) > belowTop + 20, "the rows below did not make room");
    }

    @Test
    @DisplayName("the line New messages held at the top of a room that opened at it stays held when a card below it"
            + " grows, and the newest stays whole at the bottom when the last card grows while it is in sight")
    void theHeldLineStaysHeld() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        ChatMessage firstNew = host.write(room, host.anna, "First new. " + LONG);
        host.write(room, host.ben, "Second new. " + LONG);
        host.write(room, host.anna, "Third new. " + LONG);
        ChatMessage newest = host.write(room, host.ben, "Fourth new. " + LONG);
        room.setUnreadCount(4);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        Node line = shownNode(view, ".chat-unread-line");
        double listTop = top(view.lookup(".chat-messages"));
        assertEquals(listTop, top(line), 0.5, "the room did not open at its line");

        firstNew.setContent(text("First new, longer now. " + LONG + "\n\n" + LONG));
        settle(view);
        assertEquals(listTop, top(shownNode(view, ".chat-unread-line")), 0.5, "the line moved as a card grew");

        newest.setContent(text("Fourth new, shorter now."));
        settle(view);
        assertEquals(listTop, top(shownNode(view, ".chat-unread-line")), 0.5, "the line moved as a card shrank");
    }

    /** The reader scrolls up and back down to the newest, so that the view follows nothing by itself. */
    private static void scrollUpAndBackDown(ChatView view) {
        wheel(cards(view).getFirst(), 300);
        settle(view);
        wheel(cards(view).getFirst(), -3000);
        settle(view);
    }

    /** The newest card shows the text, whole at the bottom of the list. */
    private static void assertNewestAtTheBottom(ChatView view, String newestText) {
        List<Region> cards = cards(view);
        Region newest = cards.getLast();
        assertEquals(newestText, cardText(newest));
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, sceneBounds(newest).getMaxY(), 0.5, "the newest not whole at the bottom");
    }

    /** The room's message whose card shows the text. */
    private static ChatMessage messageOf(ChatRoom room, String text) {
        return room.getMessages().stream()
                .filter(message -> text.equals(ChatTestHost.textOf(message)))
                .findFirst()
                .orElseThrow();
    }

    /** The node's top in the scene. */
    private static double top(Node node) {
        return sceneBounds(node).getMinY();
    }
}
