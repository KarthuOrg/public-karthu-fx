package org.karthu.fx.chat;

import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.SearchInput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewFilesTest.text;

/**
 * The lines of a room's history through the chat view's public interface, driven by a small test host in a themed
 * scene that is never shown: a text and a time between the messages, in their place by time, centred and without an
 * author, which the host adds, changes and takes out, and which no message action, no search and no unread count
 * touches. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewLinesTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a line shows between the messages by its time: after the messages sent at or before it, before the"
            + " first sent after it, with its text and its time, centred and without an author")
    void lineInItsPlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Shall we ask Ben?", today(9, 0));
        host.write(room, host.me, "Yes", today(9, 5));
        host.write(room, host.ben, "Hello everyone", today(9, 20));
        room.getLines().add(new ChatLine(today(9, 10), "Anna invited Ben"));
        room.getLines().add(new ChatLine(today(9, 5), "Ben joined"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of("Shall we ask Ben?", "Yes", "— Ben joined —", "— Anna invited Ben —", "Hello everyone"),
                rows(view));
        Region line = lines(view).getFirst();
        assertEquals("Ben joined", text(line, ".chat-line-text"));
        assertEquals("09:05", text(line, ".chat-line-time"));
        assertEquals(List.of(), line.lookupAll(".chat-avatar").stream().filter(node -> shown(node, line)).toList(),
                "a line with an avatar");
        assertEquals(List.of(), line.lookupAll(".chat-name").stream().filter(node -> shown(node, line)).toList(),
                "a line with an author");
        double middle = sceneBounds(view.lookup(".chat-messages")).getCenterX();
        assertEquals(middle, sceneBounds(line.lookup(".chat-line-text")).getMaxX() / 2
                + sceneBounds(line.lookup(".chat-line-time")).getMinX() / 2, 30, "not centred");
    }

    @Test
    @DisplayName("a line's note is its tooltip, on its text and its time, and a screen reader's help; it follows the"
            + " host; a line without a note, or with a blank one, has no tooltip, also in a row reused for another line")
    void noteAsTooltip() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatRoom other = host.group("Work", host.carl);
        host.write(room, host.anna, "Morning", today(9, 0));
        ChatLine conflict = new ChatLine(today(9, 5), "The server showed conflicting data");
        conflict.setNote("Message 12 came in two versions.");
        room.getLines().addAll(conflict, new ChatLine(today(9, 10), "Ben joined"));
        other.getLines().add(new ChatLine(today(8, 0), "Carl made the room"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region shown = lines(view).getFirst();
        assertEquals("Message 12 came in two versions.", tooltip(shown, ".chat-line-text"));
        assertEquals("Message 12 came in two versions.", tooltip(shown, ".chat-line-time"));
        assertEquals("Message 12 came in two versions.", shown.getAccessibleHelp());
        Region joined = lines(view).get(1);
        assertNull(tooltip(joined, ".chat-line-text"), "no note, no tooltip");
        assertNull(tooltip(joined, ".chat-line-time"), "no note, no tooltip");
        assertNull(joined.getAccessibleHelp());

        conflict.setNote("Message 12 came in three versions.");
        relayOut(view);
        assertEquals("Message 12 came in three versions.", tooltip(shown, ".chat-line-text"));

        conflict.setNote(" ");
        relayOut(view);
        assertNull(tooltip(shown, ".chat-line-text"), "a blank note is none");
        assertNull(tooltip(shown, ".chat-line-time"), "a blank note is none");
        assertNull(shown.getAccessibleHelp());

        conflict.setNote("Message 12 came in two versions.");
        host.model.setOpenRoom(other);
        relayOut(view);
        assertEquals(List.of("— Carl made the room —"), rows(view));
        assertNull(tooltip(lines(view).getFirst(), ".chat-line-text"), "the note of the line before");
        assertNull(lines(view).getFirst().getAccessibleHelp(), "the note of the line before");
    }

    @Test
    @DisplayName("the lines follow the host: a line added, its text changed and taken out; a line newer than every"
            + " message stands after them, before the arriving files and the uploads, and a message that arrives after"
            + " it goes after it; another room shows its own")
    void linesFollowTheHost() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatRoom other = host.group("Work", host.carl);
        host.write(room, host.anna, "Morning", today(9, 0));
        host.arriving(room, host.anna, 3_000_000, 0);
        host.upload(room, "Budget.pdf", 1_000, new ChatTransfer.Waiting(1));
        other.getLines().add(new ChatLine(today(8, 0), "Carl made the room"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        ChatLine renamed = new ChatLine(today(9, 30), "Anna renamed the room");
        room.getLines().add(renamed);
        relayOut(view);
        assertEquals(List.of("Morning", "— Anna renamed the room —", "Sends a file of 3 MB", "Budget.pdf"), rows(view));

        renamed.setText("Anna named the room Family");
        host.write(room, host.ben, "Nice name", today(9, 40));
        relayOut(view);
        assertEquals(List.of("Morning", "— Anna named the room Family —", "Nice name", "Sends a file of 3 MB",
                "Budget.pdf"), rows(view));

        room.getLines().remove(renamed);
        relayOut(view);
        assertEquals(List.of("Morning", "Nice name", "Sends a file of 3 MB", "Budget.pdf"), rows(view));

        host.model.setOpenRoom(other);
        relayOut(view);
        assertEquals(List.of("— Carl made the room —"), rows(view));
    }

    @Test
    @DisplayName("without lines the list follows the messages change by change, two messages taken out far apart two"
            + " rows taken out and the rows between kept; lines coming and going take their place, and once they are"
            + " gone the list follows change by change again")
    void rowsFollowChangeByChange() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        for (int minute = 0; minute < 5; minute++) {
            host.write(room, host.anna, "Message " + minute, today(9, minute));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ListView<?> list = (ListView<?>) view.lookup(".chat-messages");
        List<String> changes = new ArrayList<>();
        list.getItems().addListener((ListChangeListener<Object>) change -> {
            while (change.next()) {
                changes.add("-" + change.getRemovedSize() + "+" + change.getAddedSize());
            }
        });

        ObservableList<ChatMessage> messages = room.getMessages();
        messages.removeAll(messages.getFirst(), messages.getLast());
        relayOut(view);
        assertEquals(List.of("-1+0", "-1+0"), changes, "the rows between taken out and put in again");
        assertEquals(List.of("Message 1", "Message 2", "Message 3"), rows(view));

        changes.clear();
        ChatLine joined = new ChatLine(today(9, 1), "Ben joined");
        room.getLines().add(joined);
        relayOut(view);
        assertEquals(List.of("-0+1"), changes, "the line as one row put in");
        assertEquals(List.of("Message 1", "— Ben joined —", "Message 2", "Message 3"), rows(view));

        room.getLines().remove(joined);
        changes.clear();
        messages.removeAll(messages.getFirst(), messages.getLast());
        relayOut(view);
        assertEquals(List.of("-1+0", "-1+0"), changes, "not change by change once the line is gone");
        assertEquals(List.of("Message 2"), rows(view));
    }

    @Test
    @DisplayName("while the room has older messages, a line older than the oldest loaded one waits: it shows among"
            + " the page of older messages that holds its time, and at the top once the room has nothing older")
    void olderLinesWait() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        host.write(room, host.anna, "Today's news", today(10, 0));
        room.setHasOlder(true);
        room.getLines().addAll(new ChatLine(today(8, 0), "Lena made the room"),
                new ChatLine(today(9, 0), "Anna joined"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of("Today's news"), rows(view));

        room.getMessages().addAll(0, List.of(new ChatMessage(-1, host.me, today(8, 30), ChatTestHost.text("Welcome")),
                new ChatMessage(0, host.anna, today(9, 30),
                ChatTestHost.text("Hello all"))));
        relayOut(view);
        assertEquals(List.of("Welcome", "— Anna joined —", "Hello all", "Today's news"), rows(view));

        room.setHasOlder(false);
        relayOut(view);
        assertEquals(List.of("— Lena made the room —", "Welcome", "— Anna joined —", "Hello all", "Today's news"),
                rows(view));
    }

    @Test
    @DisplayName("a line offers no message action, the search finds nothing in it, and the line New messages counts"
            + " no line")
    void noMessageOfItsOwn() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "First", today(9, 0));
        host.write(room, host.ben, "Second", today(9, 20));
        room.getLines().add(new ChatLine(today(9, 10), "Ben joined the family"));
        room.setUnreadCount(1);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        view.setOnDelete(message -> { });
        view.setClipboard(copied -> { });
        relayOut(view);

        Region line = lines(view).getFirst();
        ContextMenu menu = rightClick(line.lookup(".chat-line-text"));
        assertEquals(List.of(), menu.getItems(), "a line with a message's actions");
        assertTrue(sceneBounds(view.lookup(".chat-unread-line")).getMinY() >= sceneBounds(line).getMaxY() - 0.5,
                "New messages not above the unread message after the line");
        assertTrue(sceneBounds(view.lookup(".chat-unread-line")).getMaxY()
                <= sceneBounds(ChatTestHost.card(view, "Second")).getMinY() + 0.5, "New messages not above Second");

        view.conversationSearch().open();
        ((SearchInput) view.lookup(".chat-search-field")).setText("family");
        ChatTestHost.settle(view);
        assertEquals("No matches", ((Label) ChatTestHost.shownNode(view, ".chat-search-count")).getText());
    }

    /**
     * A right click on a node, as the platform reports it, and the context menu it opens: JavaFX shows the menu of the
     * nearest control around the node that has one.
     */
    private static ContextMenu rightClick(Node target) {
        Bounds bounds = sceneBounds(target);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(target, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, false,
                new PickResult(target, x, y)));
        for (Node node = target; node != null; node = node.getParent()) {
            if (node instanceof Control control && control.getContextMenu() != null) {
                return control.getContextMenu();
            }
        }
        return fail("no context menu around " + target);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The lines the view shows, from top to bottom. */
    static List<Region> lines(ChatView view) {
        List<Region> lines = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-line")) {
            if (shown(node, view)) {
                lines.add((Region) node);
            }
        }
        lines.sort(Comparator.comparingDouble(line -> sceneBounds(line).getMinY()));
        return lines;
    }

    /** The text of the tooltip of a line's label, null while it has none. */
    private static String tooltip(Region line, String selector) {
        Node node = shownNode(line, selector);
        if (!(node instanceof Label label)) {
            return fail("no label shown of " + selector);
        }
        return label.getTooltip() == null ? null : label.getTooltip().getText();
    }

    /**
     * The rows the view shows, from top to bottom: a card by its text, as {@link ChatTestHost#cardText} gives it, a
     * line by its text between dashes.
     */
    static List<String> rows(ChatView view) {
        List<Region> shownRows = new ArrayList<>(ChatTestHost.cards(view));
        shownRows.addAll(lines(view));
        shownRows.sort(Comparator.comparingDouble(row -> sceneBounds(row).getMinY()));
        return shownRows.stream()
                .map(row -> row.getStyleClass().contains("chat-line")
                        ? "— " + text(row, ".chat-line-text") + " —" : cardText(row))
                .toList();
    }
}
