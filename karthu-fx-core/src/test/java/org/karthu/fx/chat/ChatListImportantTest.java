package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.TreeCell;
import javafx.scene.paint.Color;
import javafx.geometry.Bounds;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatListFoldersTest.folder;
import static org.karthu.fx.chat.ChatListFoldersTest.layout;
import static org.karthu.fx.chat.ChatListFoldersTest.room;
import static org.karthu.fx.chat.ChatListNarrowTest.badge;
import static org.karthu.fx.chat.ChatListNarrowTest.narrowed;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatListTest.row;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewImportanceTest.asking;
import static org.karthu.fx.chat.ChatViewImportanceTest.contrast;

/**
 * The exclamation sign on the rows of the chat list, through the list's public interface, driven by a small test host in
 * a themed scene that is never shown: a conversation with an important message that waits for the reader has it beside
 * its title, and so has a folded folder that holds one. The list derives it from the rooms' messages; the tests change
 * only these. The tests run on the JavaFX thread.
 */
@ExtendWith(OnFxThread.class)
class ChatListImportantTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room's row shows the sign beside its title while a message of it waits for the reader, with a"
            + " tooltip and for a screen reader, and the unread number stays its own; it goes when the reader read the"
            + " last one, the mark is taken back or the message is deleted")
    void signOnTheRow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.direct(host.anna);
        ChatMessage train = host.write(family, host.anna, "The train leaves at nine.");
        ChatMessage tickets = host.write(family, host.ben, "Who has the tickets?");
        family.setUnreadCount(2);
        family.setMark("Invitation");
        ChatList list = laidOut(new ChatList(host.model));
        assertFalse(hasSign(row(list, "Family")), "a sign without an important message");

        train.setImportance(asking(host.me, host.ben).readBy());
        relayOut(list);
        TreeCell<?> row = row(list, "Family");
        assertTrue(hasSign(row), "no sign");
        Bounds sign = sceneBounds(sign(row));
        assertTrue(sign.getMinX() >= sceneBounds(row.lookup(".chat-list-title")).getMaxX() - 0.5
                && sign.getMaxX() <= sceneBounds(row.lookup(".chat-list-mark")).getMinX() + 0.5,
                "the sign not beside the title");
        assertEquals("Important messages", row.getTooltip().getText());
        assertEquals("Family, Important messages, Invitation, 2 unread", row.getAccessibleText());
        assertEquals("2", badge(row));
        assertFalse(hasSign(row(list, "Anna")), "a sign on another room");

        tickets.setImportance(asking(host.me, host.anna).readBy());
        train.setImportance(asking(host.me, host.ben).readBy(host.me));
        relayOut(list);
        assertTrue(hasSign(row(list, "Family")), "the sign went with the first of two");
        tickets.setImportance(asking(host.me, host.anna).readBy(host.me));
        relayOut(list);
        assertFalse(hasSign(row(list, "Family")), "the sign stays with nothing left to read");
        assertNull(row(list, "Family").getTooltip());
        assertEquals("Family, Invitation, 2 unread", row(list, "Family").getAccessibleText());

        train.setImportance(asking(host.me, host.ben).readBy());
        relayOut(list);
        assertTrue(hasSign(row(list, "Family")));
        train.setDeletedAt(today(15, 0));
        relayOut(list);
        assertFalse(hasSign(row(list, "Family")), "a sign for a deleted message");
        host.write(family, host.anna, "New").setImportance(asking(host.me).readBy());
        relayOut(list);
        assertTrue(hasSign(row(list, "Family")), "no sign for a message that arrived");
        family.getMessages().removeLast();
        relayOut(list);
        assertFalse(hasSign(row(list, "Family")), "a sign for a message that left the room");
    }

    @Test
    @DisplayName("the reader's own important message, one that asked others only and the personal conversation bring no"
            + " sign; another reader has others")
    void noSign() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.write(family, host.me, "Lena's").setImportance(asking(host.anna, host.ben).readBy());
        host.write(family, host.anna, "For Ben").setImportance(asking(host.ben).readBy());
        ChatRoom notes = host.personal();
        host.write(notes, host.me, "A note").setImportance(asking(host.me).readBy());
        ChatList list = laidOut(new ChatList(host.model));

        assertFalse(hasSign(row(list, "Family")), "a sign for a message that waits for others");
        assertFalse(hasSign(row(list, "Notes")), "a sign on the personal conversation");

        host.model.setMe(host.ben);
        relayOut(list);
        assertTrue(hasSign(row(list, "Family")), "no sign for the new reader");
    }

    @Test
    @DisplayName("a folded folder shows the sign while a conversation in it, or in a folder inside it, has one, with the"
            + " tooltip and for a screen reader; unfolded its rooms show it instead")
    void signOnAFoldedFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom school = host.group("Parents", host.anna, host.carl);
        ChatMessage trip = host.write(school, host.carl, "Sign the form.");
        host.model.setLayout(layout(folder("Home", false, room(family), folder("School", false, room(school)))));
        ChatList list = laidOut(new ChatList(host.model));
        assertFalse(hasSign(row(list, "Home")), "a sign without an important message");

        trip.setImportance(asking(host.me, host.anna).readBy());
        relayOut(list);
        TreeCell<?> home = row(list, "Home");
        assertTrue(hasSign(home), "no sign on the folded folder");
        assertEquals("Important messages", home.getTooltip().getText());
        assertEquals("Home, Important messages", home.getAccessibleText());

        host.model.setLayout(layout(folder("Home", true, room(family), folder("School", false, room(school)))));
        relayOut(list);
        assertFalse(hasSign(row(list, "Home")), "a sign on an unfolded folder");
        assertTrue(hasSign(row(list, "School")), "no sign on the folded folder inside");
        host.model.setLayout(layout(folder("Home", true, room(family), folder("School", true, room(school)))));
        relayOut(list);
        assertFalse(hasSign(row(list, "School")), "a sign on an unfolded folder");
        assertTrue(hasSign(row(list, "Parents")));

        host.model.setLayout(layout(folder("Home", false, room(family), folder("School", true, room(school)))));
        trip.setImportance(asking(host.me, host.anna).readBy(host.me));
        relayOut(list);
        assertFalse(hasSign(row(list, "Home")), "the sign stays on the folder");
        assertEquals("Home", row(list, "Home").getAccessibleText());
    }

    @Test
    @DisplayName("in a narrow list the title is cut before the sign, and the tooltip names the whole title and the sign"
            + " below each other")
    void signInANarrowList() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family and friends", host.anna, host.ben);
        host.write(family, host.anna, "Hi").setImportance(asking(host.me).readBy());
        family.setUnreadCount(12);
        ChatList list = laidOut(new ChatList(host.model));
        double width = sceneBounds(sign(row(list, "Family and friends"))).getWidth();

        narrowed(list, 160);
        TreeCell<?> row = row(list, "Family and friends");
        assertTrue(ChatListNarrowTest.title(row).isCut(), "not cut at 160 px");
        assertEquals(width, sceneBounds(sign(row)).getWidth(), 0.5, "the sign is cut");
        assertTrue(sceneBounds(sign(row)).getMaxX() <= sceneBounds(row.lookup(".chat-unread")).getMinX(),
                "the sign runs into the badge");
        assertEquals("Family and friends\nImportant messages", row.getTooltip().getText());

        host.model.getTexts().setImportantMessagesText("Wichtige Nachrichten");
        narrowed(list, 400);
        assertEquals("Wichtige Nachrichten", row(list, "Family and friends").getTooltip().getText());
        assertEquals("Family and friends, Wichtige Nachrichten, 12 unread",
                row(list, "Family and friends").getAccessibleText());
    }

    @Test
    @DisplayName("without a text for the important messages the sign shows alone, without an empty line in the tooltip or"
            + " an empty part for a screen reader, on a room and on a folder")
    void signWithoutAText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family and friends", host.anna, host.ben);
        host.write(family, host.anna, "Hi").setImportance(asking(host.me).readBy());
        family.setUnreadCount(12);
        ChatRoom school = host.group("Parents", host.anna, host.carl);
        host.write(school, host.carl, "Sign the form.").setImportance(asking(host.me).readBy());
        host.model.setLayout(layout(room(family), folder("School", false, room(school))));
        ChatList list = laidOut(new ChatList(host.model));

        for (String none : Arrays.asList(null, "", "  ")) {
            host.model.getTexts().setImportantMessagesText(none);
            narrowed(list, 400);
            TreeCell<?> row = row(list, "Family and friends");
            assertTrue(hasSign(row), "no sign for the text " + none);
            assertNull(row.getTooltip(), "a tooltip that says nothing for " + none);
            assertEquals("Family and friends, 12 unread", row.getAccessibleText());
            assertTrue(hasSign(row(list, "School")), "no sign for the text " + none);
            assertNull(row(list, "School").getTooltip());
            assertEquals("School", row(list, "School").getAccessibleText());

            narrowed(list, 160);
            assertEquals("Family and friends", row(list, "Family and friends").getTooltip().getText());
        }
    }

    @Test
    @DisplayName("a room keeps the sign while the application sorts its messages")
    void signWhileTheMessagesAreSorted() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatMessage train = host.write(family, host.anna, "The train leaves at nine.");
        ChatMessage early = host.write(family, host.ben, "Be early.");
        train.setImportance(asking(host.me, host.ben).readBy());
        family.getMessages().setAll(early, train);
        ChatList list = laidOut(new ChatList(host.model));
        assertTrue(hasSign(row(list, "Family")));

        family.getMessages().sort(Comparator.comparingLong(ChatMessage::getNumber));
        relayOut(list);
        assertTrue(hasSign(row(list, "Family")), "the sorting lost the message");
    }

    @Test
    @DisplayName("the sign stands out from its row by at least 3 to 1, in Dark and in Light, selected or not")
    void signShowsInEveryTheme() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.write(family, host.anna, "Hi").setImportance(asking(host.me).readBy());
        ChatRoom anna = host.direct(host.anna);
        host.write(anna, host.anna, "Hi").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(anna);
        ChatList list = laidOut(new ChatList(host.model));
        Appearance before = ThemeManager.getAppearance();
        try {
            for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
                ThemeManager.setAppearance(appearance);
                relayOut(list);
                for (String title : List.of("Family", "Anna")) {
                    TreeCell<?> row = row(list, title);
                    Color ink = (Color) ((FontIcon) sign(row)).getIconColor();
                    Bounds place = sceneBounds(sign(row));
                    Color paper = list.getScene().snapshot(null).getPixelReader()
                            .getColor((int) place.getMaxX() + 3, (int) place.getCenterY());
                    assertTrue(contrast(ink, paper) >= 3, () -> appearance + ", " + title + ": "
                            + contrast(ink, paper) + " of " + ink + " on " + paper);
                }
            }
        } finally {
            ThemeManager.setAppearance(before);
        }
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The exclamation sign of a row, shown or not. */
    private static Node sign(TreeCell<?> row) {
        return row.lookup(".chat-list-important");
    }

    private static boolean hasSign(TreeCell<?> row) {
        return sign(row) != null && shown(sign(row), row);
    }
}
