package org.karthu.fx.chat;

import javafx.scene.Node;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * The reader's return to the open room through the chat view's public interface, driven by a small test host in a
 * themed scene that is never shown: the host's window was in the background, messages arrived in the open room and
 * stayed unread, and the host tells the model that the reader returns. The line <i>New messages</i> goes above what
 * arrived meanwhile, and the list goes to it only for a reader who was at the end. The tests run on the JavaFX thread,
 * as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewReturnTest {

    /** A text long enough to make a card taller than half the list. */
    private static final String LONG = "Words that wrap over many lines of the card. ".repeat(60);

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a reader at the end who returns sees New messages above the first of what others wrote meanwhile, at"
            + " the top of the list, also when the host marks the room read right after the return")
    void atTheEndTheListGoesToTheLine() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        assertNull(shownNode(view, ".chat-unread-line"), "a line in a room opened without unread messages");

        // The window is in the background: the messages arrive and stay unread.
        host.write(room, host.anna, "First new. " + LONG);
        host.write(room, host.anna, "Second new. " + LONG);
        room.setUnreadCount(2);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        settle(view);

        Node line = shownNode(view, ".chat-unread-line");
        assertEquals(top(card(view, "First new. " + LONG)), sceneBounds(line).getMaxY(), 0.5, "not above the first");
        assertEquals(listTop(view), top(line), 1.0, "not at the top of the list");
        for (int pass = 0; pass < 3; pass++) {
            settle(view);
            assertEquals(listTop(view), top(shownNode(view, ".chat-unread-line")), 1.0, "moved as the list measured");
        }
    }

    @Test
    @DisplayName("a group of files another member sent meanwhile counts as one, where its first file arrived, also"
            + " when another wrote between its files: the reader at the end who returns sees New messages above the"
            + " group's card, at the top of the list")
    void groupCountsAsOne() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        // The window is in the background: the files and a message between them arrive and stay unread.
        ChatFileGroup photos = new ChatFileGroup("anna-1", 3);
        host.share(room, host.anna, "Beach.jpg", today(10, 0), photos);
        host.write(room, host.ben, "Lovely. " + LONG, today(10, 1));
        host.share(room, host.anna, "Dinner.jpg", today(10, 2), photos);
        host.share(room, host.anna, "Sunset.jpg", today(10, 3), photos);
        room.setUnreadCount(2);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        settle(view);

        Node line = shownNode(view, ".chat-unread-line");
        assertNotNull(line, "no line in sight");
        assertEquals(top(card(view, "3 files")), sceneBounds(line).getMaxY(), 0.5, "not above the group");
        assertEquals(listTop(view), top(line), 1.0, "not at the top of the list");
    }

    @Test
    @DisplayName("a reader at the end whose new messages fit sees them below the line with the newest at the bottom,"
            + " and the line of the opening moves above them")
    void lineMovesToWhatIsNew() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "Unread at the opening");
        room.setUnreadCount(1);
        host.model.setOpenRoom(room);
        room.setUnreadCount(0);
        ChatView view = laidOut(host.view());
        settle(view);

        host.write(room, host.anna, "New one");
        host.write(room, host.me, "Mine from another device");
        host.write(room, host.anna, "New two");
        room.setUnreadCount(2);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        settle(view);

        assertEquals(1, view.lookupAll(".chat-unread-line").stream().filter(node -> shown(node, view)).count(),
                "more than one line");
        assertEquals(top(card(view, "New one")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "not above the first new message by others");
        assertEquals(listBottom(view), sceneBounds(card(view, "New two")).getMaxY(), 1.0, "not at the newest");
    }

    @Test
    @DisplayName("a reader who scrolled up keeps the place on the return; the line waits above what arrived meanwhile")
    void scrolledUpKeepsThePlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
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
        String seen = cardTexts(view).get(1);
        double seenTop = top(card(view, seen));

        host.write(room, host.anna, "First new");
        host.write(room, host.anna, "Second new");
        room.setUnreadCount(2);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        settle(view);

        assertEquals(seenTop, top(card(view, seen)), 1.0, "the place moved");
        for (int step = 0; step < 40 && !cardTexts(view).contains("First new"); step++) {
            wheel(cards(view).getFirst(), -300);
            settle(view);
        }
        assertEquals(top(card(view, "First new")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "no line above what arrived meanwhile");
    }

    @Test
    @DisplayName("a return with nothing new leaves the line and the place as they were; without an open room it does"
            + " nothing")
    void nothingNew() {
        ChatTestHost host = new ChatTestHost();
        host.model.readerReturns();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "Unread. " + LONG);
        room.setUnreadCount(1);
        ChatView view = laidOut(host.view());
        host.model.readerReturns();
        settle(view);
        assertEquals("Choose a conversation", ChatTestHost.shownText(view, ".chat-no-room"));

        host.model.setOpenRoom(room);
        room.setUnreadCount(0);
        settle(view);
        double lineTop = top(shownNode(view, ".chat-unread-line"));

        host.model.readerReturns();
        settle(view);

        assertEquals(lineTop, top(shownNode(view, ".chat-unread-line")), 1.0, "the line moved");
        assertEquals(top(card(view, "Unread. " + LONG)), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(),
                0.5, "the line went to another message");
    }

    @Test
    @DisplayName("on a return the line goes above what others wrote meanwhile and leaves out what the host counts"
            + " besides the messages, such as the reader's removal; with only that, the line and the place stay as"
            + " they were")
    void unreadBesidesMessagesOnTheReturn() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.ben, "Read at the opening");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        // In the background the reader is removed: nothing to read in the room, and no line on the return.
        room.setUnreadCount(1);
        room.setUnreadBesidesMessages(1);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        room.setUnreadBesidesMessages(0);
        settle(view);

        assertNull(shownNode(view, ".chat-unread-line"), "a line above a message read at the opening");
        assertEquals(listBottom(view), sceneBounds(card(view, "Read at the opening")).getMaxY(), 1.0,
                "not at the newest");

        // Again in the background, a message arrives and the host counts something besides it.
        host.write(room, host.anna, "New one");
        room.setUnreadCount(2);
        room.setUnreadBesidesMessages(1);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        room.setUnreadBesidesMessages(0);
        settle(view);

        assertEquals(top(card(view, "New one")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "not above the one new message");
    }

    /** The top of the view's list in the scene. */
    private static double listTop(ChatView view) {
        return sceneBounds(view.lookup(".chat-messages")).getMinY();
    }

    /** The bottom of the view's list in the scene. */
    private static double listBottom(ChatView view) {
        return sceneBounds(view.lookup(".chat-messages")).getMaxY();
    }

    /** The node's top in the scene. */
    private static double top(Node node) {
        return sceneBounds(node).getMinY();
    }
}
