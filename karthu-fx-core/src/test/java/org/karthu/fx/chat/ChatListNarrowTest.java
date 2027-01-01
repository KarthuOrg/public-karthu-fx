package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.line.HighlightLine;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatListFoldersTest.folder;
import static org.karthu.fx.chat.ChatListFoldersTest.layout;
import static org.karthu.fx.chat.ChatListFoldersTest.room;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatListTest.row;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;

/**
 * The rows of the chat list in a narrow side bar, through the list's public interface, driven by a small test host in a
 * themed scene, shown in a window where the place in the row matters: a title that does not fit stays on one line, cut
 * with an ellipsis, in the middle of its row, the cell's tooltip names the whole title, and the unread badge keeps its
 * count. The tests run on the JavaFX thread.
 */
@ExtendWith(OnFxThread.class)
class ChatListNarrowTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // A test shows a window and hides it: the toolkit stays for the tests after it.
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("in a narrow list a room's title stays on one line cut with an ellipsis, inside a word too, the cell's"
            + " tooltip names the whole title, and the unread badge keeps its whole count; in a wide one nothing is"
            + " cut")
    void aRoomsTitleIsCutAndItsCountStays() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom mine = host.personal();
        mine.setTitle("MyShare");
        mine.setUnreadCount(3);
        ChatRoom family = host.group("Family and friends", host.anna, host.ben);
        family.setUnreadCount(12);
        ChatList list = laidOut(new ChatList(host.model));
        double lineHeight = title(row(list, "MyShare")).getHeight();

        for (String text : new String[] {"MyShare", "Family and friends"}) {
            TreeCell<?> cell = row(list, text);
            assertFalse(title(cell).isCut(), text + ": cut in a wide list");
            assertNull(cell.getTooltip(), text + ": a tooltip in a wide list");
        }

        narrowed(list, 150);
        for (String text : new String[] {"MyShare", "Family and friends"}) {
            TreeCell<?> cell = row(list, text);
            HighlightLine title = title(cell);
            assertTrue(title.isCut(), text + ": not cut at 150 px");
            assertEquals(lineHeight, title.getHeight(), 0.5, text + ": not on one line");
            assertEquals(text, cell.getTooltip().getText(), text + ": the tooltip");
            assertTrue(sceneBounds(title).getMaxX() <= sceneBounds(cell.lookup(".chat-unread")).getMinX(),
                    text + ": the title runs into the badge");
        }
        assertEquals("3", badge(row(list, "MyShare")));
        assertEquals("12", badge(row(list, "Family and friends")));
        assertEquals("MyShare, 3 unread", row(list, "MyShare").getAccessibleText(), "the whole title for a reader");

        narrowed(list, 300);
        assertFalse(title(row(list, "MyShare")).isCut(), "cut again in a wide list");
        assertNull(row(list, "MyShare").getTooltip(), "the tooltip after widening");
    }

    @Test
    @DisplayName("in a narrow list a folder's name stays on one line cut with an ellipsis, bold as the name, the cell's"
            + " tooltip names the whole name, and the unread sum keeps its whole count")
    void aFoldersNameIsCutAndItsSumStays() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        anna.setUnreadCount(4);
        host.model.setLayout(layout(folder("Grandparents", true, room(anna))));
        ChatList list = laidOut(new ChatList(host.model));

        narrowed(list, 120);
        TreeCell<?> cell = row(list, "Grandparents");
        assertTrue(title(cell).isCut(), "not cut at 120 px");
        assertEquals("Grandparents", cell.getTooltip().getText());
        assertEquals("4", badge(cell));
        Text dots = (Text) cell.lookup(".chat-list-title-ellipsis .search-text");
        Text name = (Text) cell.lookup(".chat-list-title .search-text");
        assertEquals(name.getFont().getStyle(), dots.getFont().getStyle(), "the ellipsis not as bold as the name");
    }

    @Test
    @DisplayName("in a window a room's title and a folder's name stand in the middle of their row, whole and cut, beside"
            + " the avatar, the sign of important messages, the mark and the unread count")
    void aTitleStandsInTheMiddleOfItsRow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        family.setMark("Invitation");
        family.setUnreadCount(12);
        host.write(family, host.anna, "Be there early.", Instant.now())
                .setImportance(new ChatImportance(List.of(host.me), List.of()));
        ChatRoom lake = host.group("Friends of the house by the lake in the mountains", host.anna, host.ben);
        ChatRoom anna = host.direct(host.anna);
        anna.setUnreadCount(4);
        host.model.setLayout(layout(room(family), room(lake), folder("Grandparents", true, room(anna))));
        ChatList list = laidOut(new ChatList(host.model));
        Stage window = new Stage();
        window.setScene(list.getScene());
        window.show();
        try {
            fxEvents();
            relayOut(list);

            assertFalse(title(row(list, "Family")).isCut(), "no case of a whole title");
            assertTrue(title(row(list, lake.getTitle())).isCut(), "no case of a cut title");
            for (String part : new String[] {".chat-list-title", ".chat-avatar", ".chat-list-important",
                    ".chat-list-mark", ".chat-unread"}) {
                assertInTheMiddle(list, "Family", part);
            }
            assertInTheMiddle(list, lake.getTitle(), ".chat-list-title");
            assertInTheMiddle(list, lake.getTitle(), ".chat-list-title-ellipsis");
            assertInTheMiddle(list, "Grandparents", ".chat-list-title");
            assertInTheMiddle(list, "Grandparents", ".chat-unread");
        } finally {
            window.hide();
        }
    }

    /** Asserts that a part of a row stands in the middle of the row's height, to a pixel. */
    private static void assertInTheMiddle(ChatList list, String title, String part) {
        TreeCell<?> cell = row(list, title);
        assertEquals(sceneBounds(cell).getCenterY(), sceneBounds(cell.lookup(part)).getCenterY(), 1,
                title + ": not in the middle of its row: " + part);
    }

    /** Lays the list out at a width, in its scene of the full height. */
    static void narrowed(ChatList list, double width) {
        Parent root = list.getScene().getRoot();
        root.resize(width, list.getScene().getHeight());
        relayOut(list);
    }

    /** The line of a row's title. */
    static HighlightLine title(TreeCell<?> cell) {
        return (HighlightLine) cell.lookup(".chat-list-title").getParent();
    }

    /** What a row's unread badge shows of its count. */
    static String badge(TreeCell<?> cell) {
        Label badge = (Label) cell.lookup(".chat-unread");
        return ((Text) badge.lookup(".text")).getText();
    }
}
