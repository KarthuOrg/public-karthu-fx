package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatListTest.row;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;

/**
 * A room's mark on its row of the chat list, through the list's public interface, driven by a small test host in a
 * themed scene that is never shown: the host's word for the room's state, such as <i>Invitation</i> or <i>Removed</i>,
 * after the title and before the unread count, following the host's changes. The tests run on the JavaFX thread.
 */
@ExtendWith(OnFxThread.class)
class ChatListMarkTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room's mark shows on its row after the title and before the unread count, a screen reader says it"
            + " after the title, and it follows the host's changes; a room without a mark shows none")
    void markOnTheRow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.direct(host.anna);
        family.setMark("Invitation");
        family.setUnreadCount(1);
        ChatList list = laidOut(new ChatList(host.model));

        TreeCell<?> row = row(list, "Family");
        assertEquals("Invitation", mark(row));
        assertTrue(sceneBounds(row.lookup(".chat-list-mark")).getMinX()
                >= sceneBounds(row.lookup(".chat-list-title")).getMaxX() - 0.5, "the mark not after the title");
        assertTrue(sceneBounds(row.lookup(".chat-unread")).getMinX()
                >= sceneBounds(row.lookup(".chat-list-mark")).getMaxX() - 0.5, "the mark not before the count");
        assertEquals("Family, Invitation, 1 unread", row.getAccessibleText());
        assertNull(mark(row(list, "Anna")), "a mark without the host's");

        family.setMark("Removed");
        relayOut(list);
        assertEquals("Removed", mark(row(list, "Family")));
        assertEquals("Family, Removed, 1 unread", row(list, "Family").getAccessibleText());

        family.setMark(null);
        relayOut(list);
        assertNull(mark(row(list, "Family")), "a mark the host took away");
        assertEquals("Family, 1 unread", row(list, "Family").getAccessibleText());

        family.setMark(" ");
        relayOut(list);
        assertNull(mark(row(list, "Family")), "a blank mark");
    }

    /** The text of a row's mark while it shows one, else null. */
    static String mark(TreeCell<?> cell) {
        Node mark = cell.lookup(".chat-list-mark");
        return mark != null && shown(mark, cell) ? ((Label) mark).getText() : null;
    }
}
