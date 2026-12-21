package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * The line <i>New messages</i> through the chat view's public interface, driven by a small test host in a themed scene
 * that is never shown: where it goes when a room opens with unread messages, that the room opens there, and how long it
 * stays. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewUnreadTest {

    /** A text long enough to make a card taller than half the list. */
    private static final String LONG = "Words that wrap over many lines of the card. ".repeat(60);

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room opened with three unread messages shows New messages above the first of the last three"
            + " written by others, the reader's own left out, and opens with the line at the top of the list")
    void opensAtTheLine() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 60; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "First new. " + LONG);
        host.write(room, host.me, "My answer. " + LONG);
        host.write(room, host.ben, "Second new. " + LONG);
        host.write(room, host.anna, "Third new. " + LONG);
        room.setUnreadCount(3);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertEquals("New messages", shownText(view, ".chat-unread-text"));
        Node line = shownNode(view, ".chat-unread-line");
        assertEquals(top(card(view, "First new. " + LONG)), sceneBounds(line).getMaxY(), 0.5, "not above the first");
        assertEquals(listTop(view), top(line), 1.0, "not at the top of the list");
        assertEquals(1, view.lookupAll(".chat-unread-line").stream().filter(node -> ChatTestHost.shown(node, view))
                .count(), "more than one line");

        for (int pass = 0; pass < 3; pass++) {
            settle(view);
            assertEquals(listTop(view), top(shownNode(view, ".chat-unread-line")), 1.0, "moved as the list measured");
        }
    }

    @Test
    @DisplayName("the files of a group another member sent count as one of the unread messages, as the host counts"
            + " them: New messages stands above the group's card when it is the oldest of them, the reader's own group"
            + " and a group of deleted files left out, and the room opens with the line at the top of the list")
    void groupCountsAsOne() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        ChatFileGroup photos = new ChatFileGroup("anna-1", 3);
        host.share(room, host.anna, "Beach.jpg", today(10, 0), photos);
        host.share(room, host.anna, "Dinner.jpg", today(10, 1), photos);
        host.share(room, host.anna, "Sunset.jpg", today(10, 2), photos);
        ChatFileGroup mine = new ChatFileGroup("lena-1", 2);
        host.share(room, host.me, "Plan.pdf", today(10, 3), mine);
        host.share(room, host.me, "Budget.pdf", today(10, 4), mine);
        ChatFileGroup takenBack = new ChatFileGroup("ben-1", 2);
        host.share(room, host.ben, "Draft.pdf", today(10, 5), takenBack).setDeletedAt(today(10, 7));
        host.share(room, host.ben, "Draft 2.pdf", today(10, 6), takenBack).setDeletedAt(today(10, 7));
        host.write(room, host.ben, "After the photos. " + LONG, today(10, 8));
        host.write(room, host.anna, "And one more. " + LONG, today(10, 9));
        room.setUnreadCount(3);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        Node line = shownNode(view, ".chat-unread-line");
        assertNotNull(line, "no line in sight");
        assertEquals(top(card(view, "3 files")), sceneBounds(line).getMaxY(), 0.5, "not above the group");
        assertEquals(listTop(view), top(line), 1.0, "not at the top of the list");
    }

    @Test
    @DisplayName("when the unread messages fit, the room opens at the newest with the line above them in sight")
    void unreadMessagesThatFit() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 60; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "New one");
        host.write(room, host.anna, "New two");
        room.setUnreadCount(2);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertEquals(top(card(view, "New one")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5);
        assertEquals(listBottom(view), sceneBounds(card(view, "New two")).getMaxY(), 1.0, "not at the newest");
        assertTrue(top(shownNode(view, ".chat-unread-line")) > listTop(view), "the line out of sight");
    }

    @Test
    @DisplayName("a deleted message is not unread: with one among the new messages, which the host leaves out of its"
            + " count, the line goes above the oldest new one all the same")
    void deletedMessageIsNotUnread() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "First new");
        host.write(room, host.anna, "Taken back").setDeletedAt(ChatTestHost.today(10, 15));
        host.write(room, host.anna, "Second new");
        room.setUnreadCount(2);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertEquals(top(card(view, "First new")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "not above the oldest new message");
    }

    @Test
    @DisplayName("a room whose unread count holds only what the host counts besides its messages, such as the reader's"
            + " removal, opens at its newest message without the line, also when the host's listener marks it read"
            + " first")
    void unreadBesidesMessagesDrawsNoLine() {
        ChatTestHost host = new ChatTestHost();
        host.model.openRoomProperty().addListener((property, before, now) -> {
            if (now != null) {
                now.setUnreadCount(0);
                now.setUnreadBesidesMessages(0);
            }
        });
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.ben, "Read long ago. " + LONG);
        room.setUnreadCount(1);
        room.setUnreadBesidesMessages(1);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertNull(view.unreadLineProperty().get(), "a line above a message read long ago");
        assertNull(shownNode(view, ".chat-unread-line"));
        assertEquals(listBottom(view), sceneBounds(card(view, "Read long ago. " + LONG)).getMaxY(), 1.0,
                "not at the newest");
    }

    @Test
    @DisplayName("with unread messages and something the host counts besides them, the line goes above the first of"
            + " the unread messages alone; with more besides them than the whole count, there is no line")
    void unreadBesidesMessagesAreLeftOut() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.ben, "Read before");
        host.write(room, host.anna, "First new");
        host.write(room, host.me, "Mine");
        host.write(room, host.ben, "Second new");
        room.setUnreadCount(3);
        room.setUnreadBesidesMessages(1);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertEquals(top(card(view, "First new")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "not above the first unread message");

        ChatRoom other = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(other, i % 2 == 0 ? host.anna : host.me, "Other " + i);
        }
        other.setUnreadCount(1);
        other.setUnreadBesidesMessages(2);
        host.model.setOpenRoom(other);
        settle(view);

        assertNull(shownNode(view, ".chat-unread-line"));
        assertEquals(listBottom(view), sceneBounds(card(view, "Other 29")).getMaxY(), 1.0, "not at the newest");
    }

    @Test
    @DisplayName("the host replaces the message below the line at its index, as when its author's key arrives: the"
            + " line stands above the replacement, still at the top of the list")
    void lineFollowsAReplacedMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        ChatMessage first = host.write(room, host.anna, "First new. " + LONG);
        host.write(room, host.anna, "Second new. " + LONG);
        room.setUnreadCount(2);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        ChatMessage replacement = new ChatMessage(first.getNumber(), new ChatPerson("anna", "Anna"),
                first.getSentAt(), first.getContent());
        room.getMessages().set(room.getMessages().indexOf(first), replacement);
        // In the same turn, before a layout, older messages arrive in front.
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me),
                List.of("Older 0. " + LONG, "Older 1", "Older 2. " + LONG)));
        settle(view);

        assertEquals(new ConversationRow.Message(replacement), view.unreadLineProperty().get(),
                "the line lost its message");
        Node line = shownNode(view, ".chat-unread-line");
        assertNotNull(line, "the line vanished or went out of sight");
        assertEquals(top(card(view, "First new. " + LONG)), sceneBounds(line).getMaxY(), 0.5, "not above it");
        assertEquals(listTop(view), top(line), 1.0, "not at the top of the list");
    }

    @Test
    @DisplayName("the line stays while the host marks the room read and new messages arrive, until another room"
            + " opens; a room without unread messages opens at the newest, without a line")
    void lineStaysUntilAnotherRoomOpens() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.write(room, host.anna, "Unread. " + LONG);
        room.setUnreadCount(1);
        ChatRoom other = host.direct(host.ben);
        for (int i = 0; i < 30; i++) {
            host.write(other, i % 2 == 0 ? host.ben : host.me, "Other " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        double lineTop = top(shownNode(view, ".chat-unread-line"));

        room.setUnreadCount(0);
        host.write(room, host.anna, "Newer");
        settle(view);

        assertEquals("New messages", shownText(view, ".chat-unread-text"));
        assertEquals(lineTop, top(shownNode(view, ".chat-unread-line")), 1.0, "moved by a new message");
        assertEquals(top(card(view, "Unread. " + LONG)), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(),
                0.5);

        host.model.setOpenRoom(other);
        settle(view);

        assertNull(shownNode(view, ".chat-unread-line"));
        assertEquals(listBottom(view), sceneBounds(card(view, "Other 29")).getMaxY(), 1.0, "not at the newest");

        host.model.setOpenRoom(room);
        settle(view);

        assertNull(shownNode(view, ".chat-unread-line"));
        assertEquals(listBottom(view), sceneBounds(card(view, "Newer")).getMaxY(), 1.0, "not at the newest");
    }

    @Test
    @DisplayName("the view reads the unread count as the room opens, also when the host's listener marks the room read"
            + " before the view's, and when the room's messages arrive after it opened")
    void readsTheCountAsTheRoomOpens() {
        ChatTestHost host = new ChatTestHost();
        host.model.openRoomProperty().addListener((property, before, now) -> {
            if (now != null) {
                now.setUnreadCount(0);
            }
        });
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Read");
        host.write(room, host.anna, "Unread");
        room.setUnreadCount(1);
        ChatRoom later = host.direct(host.ben);
        later.setUnreadCount(2);
        ChatView view = laidOut(host.view());
        host.model.setOpenRoom(room);
        settle(view);

        assertEquals(top(card(view, "Unread")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5);

        host.model.setOpenRoom(later);
        settle(view);
        assertNull(shownNode(view, ".chat-unread-line"));
        host.write(later, host.ben, "Old");
        host.write(later, host.ben, "First unread");
        host.write(later, host.me, "Mine");
        host.write(later, host.ben, "Second unread");
        settle(view);

        assertEquals(top(card(view, "First unread")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(),
                0.5);
    }

    @Test
    @DisplayName("with more unread messages than loaded ones by others, the line goes above the oldest loaded one by"
            + " others, and a page of older messages put in front keeps it where it was")
    void lineAndOlderMessages() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "Mine first");
        for (int i = 0; i < 6; i++) {
            host.write(room, host.anna, "Unread " + i + ". " + LONG);
        }
        room.setUnreadCount(20);
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        assertEquals(List.of(room), host.olderAsked);
        double lineTop = top(shownNode(view, ".chat-unread-line"));
        assertEquals(top(card(view, "Unread 0. " + LONG)), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(),
                0.5);

        List<String> texts = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            texts.add(i % 4 == 0 ? "Older " + i + ". " + LONG : "Older " + i);
        }
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me), texts));
        host.olderLoads.get(0).complete(null);
        settle(view);

        assertEquals(lineTop, top(shownNode(view, ".chat-unread-line")), 1.0, "the line moved");
        assertEquals(top(card(view, "Unread 0. " + LONG)), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(),
                0.5, "the line moved to another message");

        wheel(cards(view).get(0), 200);
        double scrolled = top(shownNode(view, ".chat-unread-line"));
        settle(view);

        // The list scrolls by its own estimate of the rows entering at the top, a few pixels off the wheel's distance.
        assertEquals(lineTop + 200, scrolled, 5.0, "not scrolled from the line");
        assertEquals(scrolled, top(shownNode(view, ".chat-unread-line")), 1.0, "went back after the reader scrolled");
    }

    @Test
    @DisplayName("a send while the room's messages are still on their way: the messages arrive, the line goes above the"
            + " unread ones, and the view stays at the newest, the reader's own message at the bottom")
    void sendBeforeTheMessagesArrive() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setUnreadCount(4);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatViewInputTest.Sends sends = new ChatViewInputTest.Sends(view);
        settle(view);

        ChatViewInputTest.type(view, "Mine");
        ChatViewInputTest.press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        for (int i = 0; i < 3; i++) {
            host.write(room, host.anna, "Unread " + i);
        }
        host.write(room, host.anna, "Unread 3. " + LONG);
        host.write(room, host.me, "Mine");
        settle(view);

        assertEquals(listBottom(view), sceneBounds(card(view, "Mine")).getMaxY(), 1.0, "pulled from the newest");
        for (int step = 0; step < 40 && !ChatTestHost.cardTexts(view).contains("Unread 0"); step++) {
            wheel(cards(view).getFirst(), 300);
            settle(view);
        }
        assertEquals(top(card(view, "Unread 0")), sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5,
                "no line above the unread messages");
    }

    @Test
    @DisplayName("the line shows the text the host set in ChatTexts, at once")
    void text() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Unread");
        room.setUnreadCount(1);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        host.model.getTexts().setNewMessagesText("Neue Nachrichten");
        relayOut(view);

        assertEquals("Neue Nachrichten", shownText(view, ".chat-unread-text"));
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
