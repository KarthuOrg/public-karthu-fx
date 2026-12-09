package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.avatarFill;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;

/**
 * The chat view's header through its public interface, driven by a small test host in a themed scene that is never
 * shown: the open room's avatar and title, and for a direct conversation the other person's presence, for a group its
 * members with presence dots, shortened with all names in a tooltip, for the personal conversation the words "Only
 * you"; each following the model at once.
 */
class ChatViewHeaderTest {

    private static final PseudoClass ONLINE = PseudoClass.getPseudoClass("online");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a direct conversation's header shows the other person's initials, the room's title and whether the"
            + " other person is online, and follows the person and the title")
    void directConversation() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hi");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Parent header = header(view);

        assertEquals("Anna", shownText(header, ".chat-title"));
        assertEquals("A", shownText(header, ".chat-initials"));
        assertEquals(avatarFill(avatar(card(view, "Hi"))), avatarFill((Region) shownNode(header, ".chat-avatar")),
                "not Anna's colour");
        assertEquals("Offline", shownText(header, ".chat-subtitle"));
        assertFalse(isOnline(shownNode(header, ".chat-presence")));

        host.anna.setOnline(true);
        host.anna.setDisplayName("Anna Maria");
        room.setTitle("Anna and me");
        relayOut(view);

        assertEquals("Online", shownText(header, ".chat-subtitle"));
        assertTrue(isOnline(shownNode(header, ".chat-presence")));
        assertEquals("AM", shownText(header, ".chat-initials"));
        assertEquals("Anna and me", shownText(header, ".chat-title"));
    }

    @Test
    @DisplayName("a group's header shows the group symbol and the members besides the reader with presence dots,"
            + " shortened to two names and the number of the others, with all names in a tooltip")
    void groupConversation() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Parent header = header(view);

        assertEquals("Family", shownText(header, ".chat-title"));
        assertTrue(shownNode(header, ".chat-avatar").getStyleClass().contains("chat-avatar-group"));
        assertNull(shownNode(header, ".chat-subtitle"), "no subtitle beside the members");
        assertEquals("Anna, Ben", members(header));
        assertEquals(List.of(false, false), presence(header));

        host.ben.setOnline(true);
        ChatPerson finn = new ChatPerson("finn", "Finn", "Finn Wolf");
        room.getMembers().addAll(host.carl, host.dora, host.emil, finn);
        relayOut(view);

        assertEquals("Anna, Ben and 4 more", members(header));
        assertEquals(List.of(false, true), presence(header));
        assertEquals("Anna\nBen\nCarl\nDora\nEmil\nFinn", membersTooltip(header));

        host.carl.setDisplayName("Carlo");
        room.getMembers().removeAll(host.dora, host.emil, finn);
        relayOut(view);

        assertEquals("Anna, Ben, Carlo", members(header));
        assertEquals("Anna\nBen\nCarlo", membersTooltip(header));
        assertEquals(List.of(false, true, false), presence(header));
    }

    @Test
    @DisplayName("the personal conversation's header shows the reader's initials, the title and Only you, without a"
            + " presence dot")
    void personalConversation() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.personal());
        ChatView view = laidOut(host.view());
        Parent header = header(view);

        assertEquals("Notes", shownText(header, ".chat-title"));
        assertEquals("L", shownText(header, ".chat-initials"));
        assertEquals("Only you", shownText(header, ".chat-subtitle"));
        assertNull(shownNode(header, ".chat-presence"));
        assertNull(shownNode(header, ".chat-members"));
    }

    @Test
    @DisplayName("the header follows the open room and the texts, and is gone while no room is open")
    void followsTheOpenRoomAndTheTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom direct = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben, host.carl, host.dora);
        host.model.setOpenRoom(direct);
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();

        texts.setOfflineText("Away");
        relayOut(view);
        assertEquals("Away", shownText(header(view), ".chat-subtitle"));

        host.model.setOpenRoom(family);
        texts.setMoreMembersText("plus {0}");
        relayOut(view);
        assertEquals("Family", shownText(header(view), ".chat-title"));
        assertEquals("Anna, Ben plus 2", members(header(view)));

        host.model.setOpenRoom(host.personal());
        texts.setOnlyYouText("Just me");
        relayOut(view);
        assertEquals("Just me", shownText(header(view), ".chat-subtitle"));

        host.model.setOpenRoom(direct);
        host.anna.setOnline(true);
        texts.setOnlineText("Here");
        relayOut(view);
        assertEquals("Here", shownText(header(view), ".chat-subtitle"));

        host.model.setOpenRoom(null);
        relayOut(view);
        assertNull(shownNode(view, ".chat-header"));
    }

    @Test
    @DisplayName("the tabs sit at a fixed place at the header's end, beside the settings button: a short title, a long"
            + " one, a group's members or a narrower view's width do not move them from the end, and a title too long"
            + " for the header is cut before them")
    void tabsAtAFixedPlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom direct = host.direct(host.anna);
        ChatRoom longTitle = host.group("The family, the grandparents, the cousins and everyone else who belongs"
                + " to it, with their friends", host.anna, host.ben, host.carl, host.dora);
        host.model.setOpenRoom(direct);
        ChatView view = laidOut(host.viewSavingFiles());
        Bounds settings = sceneBounds(shownNode(view, ".chat-settings-button"));
        Bounds tabs = sceneBounds(shownNode(view, ".chat-tabs"));

        assertTrue(tabs.getMaxX() <= settings.getMinX(), "the tabs not before the settings button");
        assertEquals(settings.getMinX() - tabs.getMaxX(), gap(view), 1.0, "the tabs not beside the settings button");

        host.model.setOpenRoom(longTitle);
        relayOut(view);

        assertEquals(tabs.getMinX(), sceneBounds(shownNode(view, ".chat-tabs")).getMinX(), 0.5, "moved by the title");
        Bounds title = sceneBounds(shownNode(view, ".chat-title"));
        assertTrue(title.getMaxX() <= tabs.getMinX(), "the title runs under the tabs");

        ChatTestHost.laidOut(view, 600, ChatTestHost.HEIGHT);

        assertEquals(settings.getMinX() - 200, sceneBounds(shownNode(view, ".chat-settings-button")).getMinX(), 0.5);
        assertEquals(tabs.getMinX() - 200, sceneBounds(shownNode(view, ".chat-tabs")).getMinX(), 0.5,
                "not at the end of a narrower header");
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The space between the header's parts. */
    private static double gap(ChatView view) {
        return ((HBox) header(view)).getSpacing();
    }

    private static Parent header(ChatView view) {
        Node header = shownNode(view, ".chat-header");
        assertNotNull(header, "no header shown");
        return (Parent) header;
    }

    /** The members line as the reader reads it: the shown names and the number of the others, left to right. */
    private static String members(Parent header) {
        List<String> parts = new ArrayList<>();
        for (Label label : shownLabels(header, ".chat-member, .chat-more-members")) {
            parts.add(label.getText());
        }
        return String.join(" ", parts);
    }

    /** Whether each member shown is online, by the presence dots in the members line, left to right. */
    private static List<Boolean> presence(Parent header) {
        List<Boolean> online = new ArrayList<>();
        for (Label label : shownLabels(header, ".chat-member")) {
            online.add(isOnline(label.getGraphic()));
        }
        return online;
    }

    private static String membersTooltip(Parent header) {
        Label members = (Label) shownNode(header, ".chat-members");
        assertNotNull(members.getTooltip(), "no tooltip on the members");
        return members.getTooltip().getText();
    }

    private static List<Label> shownLabels(Parent parent, String selector) {
        List<Label> labels = new ArrayList<>();
        for (String one : selector.split(",\\s*")) {
            for (Node node : parent.lookupAll(one)) {
                if (node instanceof Label label && shown(node, parent)) {
                    labels.add(label);
                }
            }
        }
        labels.sort(Comparator.comparingDouble(label -> sceneBounds(label).getMinX()));
        return labels;
    }

    private static boolean isOnline(Node presence) {
        assertNotNull(presence, "no presence dot");
        assertTrue(presence.getStyleClass().contains("chat-presence"));
        return presence.getPseudoClassStates().contains(ONLINE);
    }
}
