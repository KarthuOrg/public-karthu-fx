package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.mouseClick;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;
import static org.karthu.fx.chat.ChatViewReactionBarTest.barButtons;
import static org.karthu.fx.chat.ChatViewReactionBarTest.barTexts;
import static org.karthu.fx.chat.ChatViewReactionBarTest.pointer;

/**
 * The sign of an important message at its bubble and the reader's mark on her own messages, through the chat view's
 * public interface, driven by a small test host in a themed scene that is laid out between the steps: the sign says how
 * many of the people asked read the message and names them in its tooltip, and <i>Mark as important</i> and <i>Remove
 * important mark</i> hand the message to {@code onMarkImportant}, in the bar beside the bubble and in the menus. The
 * view never writes an importance: the tests record the handler's calls and set it as an application does. The tests
 * run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewImportanceTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- The sign ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the sign says how many of several people asked read the message, with one person asked only whether"
            + " she did, and with nobody asked that it is important; it follows each change at once and goes with the"
            + " importance")
    void signTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.me, "The plan is ready.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "The plan is ready.");
        assertNull(sign(card), "a message that is not important");

        plan.setImportance(asking(host.anna, host.ben, host.carl).readBy());
        assertEquals("Important · Read by 0 of 3", signText(view, card));
        plan.setImportance(asking(host.anna, host.ben, host.carl).readBy(host.ben));
        assertEquals("Important · Read by 1 of 3", signText(view, card));
        plan.setImportance(asking(host.anna, host.ben, host.carl).readBy(host.carl, host.ben, host.anna));
        assertEquals("Important · Read by 3 of 3", signText(view, card));

        plan.setImportance(asking(host.anna).readBy());
        assertEquals("Important", signText(view, card));
        plan.setImportance(asking(host.anna).readBy(host.anna));
        assertEquals("Important · Read", signText(view, card));
        plan.setImportance(asking().readBy());
        assertEquals("Important", signText(view, card));

        plan.setImportance(null);
        laidOut(view);
        assertNull(sign(card), "the mark was taken back");
    }

    @Test
    @DisplayName("the sign's tooltip lists who read the message and who did not yet, the reader first as You, a line"
            + " without a name left out; a screen reader hears the sign's text and the names; names and texts are"
            + " followed at once")
    void tooltipNames() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.setImportance(asking(host.ben, host.me, host.carl).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Label sign = sign(card(view, "The plan is ready."));

        assertEquals("Not yet: You, Ben, Carl", sign.getTooltip().getText());
        plan.setImportance(asking(host.ben, host.me, host.carl).readBy(host.carl));
        assertEquals("Read by: Carl\nNot yet: You, Ben", sign.getTooltip().getText());
        assertEquals("Important · Read by 1 of 3", sign.getAccessibleText());
        assertEquals("Read by: Carl\nNot yet: You, Ben", sign.getAccessibleHelp());
        plan.setImportance(asking(host.ben, host.me, host.carl).readBy(host.carl, host.me, host.ben));
        assertEquals("Read by: You, Carl, Ben", sign.getTooltip().getText());

        host.carl.setDisplayName("Carlo");
        assertEquals("Read by: You, Carlo, Ben", sign.getTooltip().getText());
        host.model.getTexts().setImportantReadByNamesText("Gelesen von: {0}");
        host.model.getTexts().setImportantYouText("Du");
        host.model.getTexts().setImportantReadByText("Wichtig · Gelesen von {0} von {1}");
        assertEquals("Gelesen von: Du, Carlo, Ben", sign.getTooltip().getText());
        assertEquals("Wichtig · Gelesen von 3 von 3", sign.getText());

        plan.setImportance(asking().readBy());
        assertNull(sign.getTooltip(), "a tooltip that names nobody");
        assertNull(sign.getAccessibleHelp());
    }

    @Test
    @DisplayName("the sign stands at a text, a file, a secret and a group of files, the reader's own and another's, in"
            + " the bubble below the content and the chips, its exclamation sign first")
    void signByKind() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage text = host.write(room, host.anna, "The plan is ready.");
        text.getReactions().put(host.ben, ChatReaction.HEART);
        ChatMessage file = host.share(room, ChatTestHost.file("Plan.pdf", 1_000, "application/pdf", host.me));
        ChatMessage secret = host.secret(room, host.me, "Bank", "swordfish");
        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "Beach.jpg", today(11, 0), photos);
        ChatMessage dunes = host.share(room, host.anna, "Dunes.jpg", today(11, 0), photos);
        for (ChatMessage message : List.of(text, file, secret, dunes)) {
            message.setImportance(asking(host.me, host.ben).readBy());
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), ChatTestHost.WIDTH, 1000);

        for (Region card : List.of(card(view, "The plan is ready."), card(view, "Plan.pdf"),
                group(view, "2 files"), card(view, "Bank"))) {
            Label sign = sign(card);
            assertNotNull(sign, () -> "no sign at " + ChatTestHost.cardText(card));
            assertEquals("Important · Read by 0 of 2", sign.getText());
            Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
            Bounds bounds = sceneBounds(sign);
            assertTrue(bubble.contains(bounds), () -> bounds + " not in the bubble " + bubble);
            assertTrue(bubble.getMaxY() - bounds.getMaxY() <= 10.5, () -> bounds + " not at the bottom of " + bubble);
            assertTrue(sign.getGraphic() instanceof FontIcon icon && icon.getStyleClass().contains(
                    "chat-important-icon"), "without the exclamation sign");
            assertEquals(Math.ceil(sign.prefWidth(-1)), sign.getWidth(), 0.5, "the sign is cut off");
        }
        Region card = card(view, "The plan is ready.");
        assertTrue(sceneBounds(sign(card)).getMinY() >= sceneBounds(shownNode(card, ".chat-reactions")).getMaxY(),
                "not below the chips");
        assertTrue(sceneBounds(sign(card)).getMinY() >= sceneBounds(markdown(card)).getMaxY());
    }

    @Test
    @DisplayName("a deleted and an unreadable message show no sign, nor does a ring or a message of the personal room;"
            + " a group of files shows it while a message of it that is left is important")
    void noSign() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage gone = host.write(room, host.me, "Gone");
        ChatMessage locked = host.write(room, host.anna, null);
        ChatMessage ring = host.ring(room, host.anna, today(10, 0));
        ChatFileGroup photos = new ChatFileGroup("anna-1", 3);
        ChatMessage beach = host.share(room, host.anna, "Beach.jpg", today(11, 0), photos);
        host.share(room, host.anna, "Dunes.jpg", today(11, 0), photos);
        ChatMessage sea = host.share(room, host.anna, "Sea.jpg", today(11, 0), photos);
        for (ChatMessage message : List.of(gone, locked, ring, beach, sea)) {
            message.setImportance(asking(host.ben).readBy());
        }
        ChatRoom notes = host.personal();
        host.write(notes, host.me, "Buy milk").setImportance(asking().readBy());
        ChatFileGroup receipts = new ChatFileGroup("me-1", 2);
        host.share(notes, host.me, "Bakery.pdf", today(12, 0), receipts).setImportance(asking().readBy());
        host.share(notes, host.me, "Market.pdf", today(12, 0), receipts);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertNotNull(sign(card(view, "Gone")));
        gone.setDeletedAt(today(10, 15));
        laidOut(view);

        assertNull(sign(card(view, "Deleted at 10:15")), "a deleted message");
        assertNull(sign(card(view, "This device cannot read this message yet.")), "an unreadable message");
        assertEquals(1, view.lookupAll(".chat-important").stream().filter(node -> shownIn(node, view)).count(),
                "only the group's");

        beach.setDeletedAt(today(11, 30));
        laidOut(view);
        assertNotNull(sign(group(view, "2 of 3 files")), "another message of the group is important");
        sea.setImportance(null);
        laidOut(view);
        assertNull(sign(group(view, "2 of 3 files")), "the important one was deleted");

        host.model.setOpenRoom(notes);
        laidOut(view);
        assertNull(sign(card(view, "Buy milk")), "the personal room");
        assertNull(sign(group(view, "2 files sent")), "a group in the personal room");
    }

    @Test
    @DisplayName("the sign of a group of files goes and comes back at once as its important message cannot be read any"
            + " more, or can again")
    void groupFollowsWhatCanBeRead() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        ChatMessage beach = host.share(room, host.anna, "Beach.jpg", today(11, 0), photos);
        host.share(room, host.anna, "Dunes.jpg", today(11, 0), photos);
        beach.setImportance(asking(host.ben).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertNotNull(sign(group(view, "2 files")));

        beach.setReadable(false);
        ChatTestHost.relayOut(view);
        assertNull(sign(group(view, "2 files")), "an unreadable message");
        beach.setReadable(true);
        ChatTestHost.relayOut(view);
        assertNotNull(sign(group(view, "2 files")), "a message that can be read again");

        beach.setContent(new ChatContent.Ring());
        ChatTestHost.relayOut(view);
        assertNull(sign(group(view, "2 files")), "a ring");
        beach.setContent(null);
        ChatTestHost.relayOut(view);
        assertNotNull(sign(group(view, "2 files")));
    }

    @Test
    @DisplayName("a screen reader hears the sign's text and the names of its tooltip at the message's row, a group's"
            + " alike, as they are now, and nothing of it at a row without the sign")
    void spokenAtTheRow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        host.write(room, host.anna, "Fine.");
        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        ChatMessage beach = host.share(room, host.anna, "Beach.jpg", today(11, 0), photos);
        host.share(room, host.anna, "Dunes.jpg", today(11, 0), photos);
        plan.setImportance(asking(host.ben, host.me, host.carl).readBy(host.carl));
        beach.setImportance(asking(host.ben, host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals("Important · Read by 1 of 3, Read by: Carl, Not yet: You, Ben",
                spoken(card(view, "The plan is ready.")));
        assertNull(spoken(card(view, "Fine.")));
        assertEquals("Important · Read by 0 of 2, Not yet: You, Ben", spoken(group(view, "2 files")));

        plan.setImportance(asking(host.ben, host.me, host.carl).readBy(host.carl, host.me));
        host.carl.setDisplayName("Carlo");
        assertEquals("Important · Read by 2 of 3, Read by: You, Carlo, Not yet: Ben",
                spoken(card(view, "The plan is ready.")));
        plan.setImportance(asking().readBy());
        assertEquals("Important", spoken(card(view, "The plan is ready.")));
        plan.setDeletedAt(today(12, 0));
        beach.setImportance(null);
        ChatTestHost.relayOut(view);
        assertNull(spoken(card(view, "Deleted at 12:00")), "a deleted message");
        assertNull(spoken(group(view, "2 files")), "the mark was taken back");
    }

    @Test
    @DisplayName("the newest card that gets its sign while the reader saw it at the bottom stays whole at the bottom, a"
            + " message's and a group's alike")
    void theLastCardGetsItsSign() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        ChatMessage ok = host.write(room, host.me, "Ok");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatTestHost.settle(view);
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, sceneBounds(card(view, "Ok")).getMaxY(), 0.5);

        ok.setImportance(asking(host.anna, host.ben).readBy());
        ChatTestHost.settle(view);
        assertNotNull(sign(card(view, "Ok")));
        assertEquals(listBottom, sceneBounds(card(view, "Ok")).getMaxY(), 0.5, "the message not whole at the bottom");

        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        ChatMessage beach = host.share(room, host.anna, "Beach.jpg", today(11, 0), photos);
        host.share(room, host.anna, "Dunes.jpg", today(11, 0), photos);
        ChatTestHost.settle(view);
        beach.setImportance(asking(host.me, host.ben).readBy());
        ChatTestHost.settle(view);
        assertNotNull(sign(group(view, "2 files")));
        // The reader is asked too: the bar of the important messages takes its height from the list.
        double shorterBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertTrue(shorterBottom < listBottom, "no bar below the list");
        assertEquals(shorterBottom, sceneBounds(group(view, "2 files")).getMaxY(), 0.5,
                "the group not whole at the bottom");
    }

    @Test
    @DisplayName("the sign reads in every theme, its text with a contrast of 4.5 to 1 on the reader's bubble and on"
            + " another's")
    void signReadsInEveryTheme() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Anna's").setImportance(asking(host.me, host.ben).readBy());
        host.write(room, host.me, "Lena's").setImportance(asking(host.anna, host.ben).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Appearance before = ThemeManager.getAppearance();
        try {
            for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
                ThemeManager.setAppearance(appearance);
                ChatTestHost.relayOut(view);
                for (String text : List.of("Anna's", "Lena's")) {
                    Region card = card(view, text);
                    Color ink = (Color) ((Text) sign(card).lookup(".text")).getFill();
                    Color paper = background(view, card);
                    assertTrue(contrast(ink, paper) >= 4.5,
                            () -> appearance + ", " + text + ": " + contrast(ink, paper) + " of " + ink + " on " + paper);
                }
            }
        } finally {
            ThemeManager.setAppearance(before);
        }
    }

    // --- Marking -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the bar beside the reader's own bubble and the menus offer Mark as important and, once marked, Remove"
            + " important mark; each hands the message and what it is to be to the handler and changes nothing")
    void markAndTakeBack() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage plan = host.write(room, host.me, "The plan is ready.");
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = markingView(host, calls);
        Region card = card(view, "The plan is ready.");
        pointer(card, MouseEvent.MOUSE_ENTERED);

        assertEquals(List.of("Mark as important"), barTexts(card));
        mouseClick(barButtons(card).getFirst(), false);
        ContextMenu menu = rightClick(avatar(card));
        assertEquals(List.of("Mark as important", "", "Copy text"), entries(menu));
        entry(menu, "Mark as important").fire();
        assertEquals(List.of(plan.getNumber() + " true", plan.getNumber() + " true"), calls);
        assertNull(plan.getImportance(), "the view wrote the importance");

        plan.setImportance(asking(host.anna).readBy());
        laidOut(view);
        assertEquals(List.of("Remove important mark"), barTexts(card));
        mouseClick(barButtons(card).getFirst(), false);
        menu = rightClick(markdown(card).lookup(".markdown-paragraph"));
        assertEquals(List.of("Remove important mark", "", "Copy", "", "Copy text"), entries(menu));
        entry(menu, "Remove important mark").fire();
        assertEquals(List.of(plan.getNumber() + " false", plan.getNumber() + " false"), calls.subList(2, 4));
        assertNotNull(plan.getImportance(), "the view wrote the importance");
    }

    @Test
    @DisplayName("the mark stands after the reply and the reactions, in the bar and in the menu")
    void markAfterTheReactions() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "The plan is ready.");
        host.model.setOpenRoom(room);
        ChatView view = markingView(host, new ArrayList<>());
        view.setOnReact((message, reaction) -> { });
        view.setOnReply(reply -> null);
        view.setOnDelete(message -> { });
        laidOut(view);
        Region card = card(view, "The plan is ready.");
        pointer(card, MouseEvent.MOUSE_ENTERED);

        assertEquals(List.of("Reply", "Heart", "Thumbs up", "Thumbs down", "Mark as important"), barTexts(card));
        assertEquals(List.of("Reply", "Heart", "Thumbs up", "Thumbs down", "Mark as important", "", "Copy text", "",
                "Delete"), entries(rightClick(avatar(card))));
    }

    @Test
    @DisplayName("nothing offers the mark at another's message, a ring, a deleted or an unreadable message and in the"
            + " personal room, nor without the handler, the connection or while the room has a notice")
    void noMark() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Anna's").setImportance(asking(host.me).readBy());
        host.write(room, host.me, "Gone").setDeletedAt(today(10, 15));
        host.write(room, host.me, null);
        ChatMessage ring = host.ring(room, host.me, today(10, 0));
        host.write(room, host.me, "Lena's");
        ChatRoom notes = host.personal();
        host.write(notes, host.me, "Buy milk");
        host.model.setOpenRoom(room);
        ChatView view = markingView(host, new ArrayList<>());

        assertTrue(offersMark(card(view, "Lena's")), "the reader's own message");
        assertFalse(offersMark(card(view, "Anna's")), "another's message");
        assertFalse(offersMark(card(view, "Deleted at 10:15")), "a deleted message");
        assertFalse(offersMark(card(view, "This device cannot read this message yet.")), "an unreadable message");
        assertFalse(view.canMarkImportant(ring), "a ring");

        host.model.setConnection(ChatConnection.notConnected());
        assertFalse(offersMark(card(view, "Lena's")), "no connection");
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("You left this room."));
        assertFalse(offersMark(card(view, "Lena's")), "a notice");
        room.setNotice(null);
        assertTrue(offersMark(card(view, "Lena's")), "the reader may send again");
        view.setOnMarkImportant(null);
        assertFalse(offersMark(card(view, "Lena's")), "no handler");

        view.setOnMarkImportant((message, important) -> { });
        host.model.setOpenRoom(notes);
        laidOut(view);
        assertFalse(offersMark(card(view, "Buy milk")), "the personal room");
    }

    @Test
    @DisplayName("a group of files of the reader's offers the mark in its menu for the whole group, and hands on its"
            + " first message that is not deleted; another's group offers none")
    void markAGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup own = new ChatFileGroup("lena-1", 3);
        ChatMessage first = host.share(room, host.me, "Beach.jpg", today(11, 0), own);
        ChatMessage second = host.share(room, host.me, "Dunes.jpg", today(11, 0), own);
        ChatMessage third = host.share(room, host.me, "Sea.jpg", today(11, 0), own);
        ChatFileGroup others = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "Cat.jpg", today(11, 5), others);
        host.share(room, host.anna, "Dog.jpg", today(11, 5), others);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = markingView(host, calls);

        assertFalse(entries(rightClick(avatar(group(view, "2 files")))).contains("Mark as important"), "Anna's group");
        entry(rightClick(avatar(group(view, "3 files sent"))), "Mark as important").fire();
        first.setDeletedAt(today(11, 30));
        laidOut(view);
        entry(rightClick(avatar(group(view, "2 of 3 files sent"))), "Mark as important").fire();
        third.setImportance(asking(host.anna, host.ben).readBy());
        laidOut(view);
        ContextMenu menu = rightClick(avatar(group(view, "2 of 3 files sent")));
        assertFalse(entries(menu).contains("Mark as important"));
        entry(menu, "Remove important mark").fire();

        assertEquals(List.of(first.getNumber() + " true", second.getNumber() + " true", second.getNumber() + " false"),
                calls);
        host.model.setConnection(ChatConnection.notConnected());
        assertFalse(entries(rightClick(avatar(group(view, "2 of 3 files sent")))).contains("Remove important mark"),
                "no connection");
    }

    @Test
    @DisplayName("a right click on any tile of the reader's group offers the mark for the whole group too, between what"
            + " the tile offers for its file and Delete; a tile of another's group offers none")
    void markAGroupFromATile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup own = new ChatFileGroup("lena-1", 3);
        ChatMessage first = host.share(room, host.me, "Beach.jpg", today(11, 0), own);
        ChatMessage second = host.share(room, host.me, "Dunes.jpg", today(11, 0), own);
        host.upload(room, "Sea.jpg", 1_000, new ChatTransfer.Failed("Refused"), today(11, 0), own);
        ChatFileGroup others = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "Cat.jpg", today(11, 5), others);
        host.share(room, host.anna, "Dog.jpg", today(11, 5), others);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = markingView(host, calls);
        view.setOnDelete(message -> { });
        view.setOnRetry(file -> { });
        laidOut(view);

        List<Region> tiles = tiles(group(view, "2 of 3 files sent"));
        assertEquals(3, tiles.size());
        ContextMenu menu = rightClick(tiles.get(1));
        assertEquals(List.of("Mark as important", "", "Delete"), entries(menu));
        entry(menu, "Mark as important").fire();
        assertEquals(List.of("Try again", "Mark as important"), entries(rightClick(tiles.get(2))));
        assertFalse(entries(rightClick(tiles(group(view, "2 files")).getFirst())).contains("Mark as important"),
                "Anna's group");

        second.setImportance(asking(host.anna, host.ben).readBy());
        laidOut(view);
        menu = rightClick(tiles(group(view, "2 of 3 files sent")).getFirst());
        assertEquals(List.of("Remove important mark", "", "Delete"), entries(menu));
        entry(menu, "Remove important mark").fire();
        assertEquals(List.of(first.getNumber() + " true", first.getNumber() + " false"), calls);
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The people asked to read a message, to whom {@link Asking#readBy} adds who read it. */
    static Asking asking(ChatPerson... asked) {
        return new Asking(List.of(asked));
    }

    /** The people asked to read a message, as the start of its importance. */
    record Asking(List<ChatPerson> asked) {

        /** The importance of a message the people asked were asked to read, and these of them read. */
        ChatImportance readBy(ChatPerson... readBy) {
            return new ChatImportance(asked, Arrays.asList(readBy));
        }
    }

    /** What a screen reader says in addition at the row of a card, null for nothing. */
    private static String spoken(Region card) {
        Node node = card;
        while (!(node instanceof ListCell<?> row)) {
            node = node.getParent();
        }
        return row.getAccessibleHelp();
    }

    /** The sign of an important message a card shows, null for none. */
    static Label sign(Region card) {
        return (Label) shownNode(card, ".chat-important");
    }

    /** What the sign of a card says once the view was laid out. */
    private static String signText(ChatView view, Region card) {
        laidOut(view);
        Label sign = sign(card);
        assertNotNull(sign, "no sign");
        return sign.getText();
    }

    private static boolean shownIn(Node node, ChatView view) {
        return ChatTestHost.shown(node, view);
    }

    /** A view whose handler of the reader's mark records each call as the message's number and what it is to be. */
    private static ChatView markingView(ChatTestHost host, List<String> calls) {
        ChatView view = host.view();
        view.setOnMarkImportant((message, important) -> calls.add(message.getNumber() + " " + important));
        return laidOut(view);
    }

    /** Whether a card offers the mark, in the bar beside its bubble under the pointer and in its menu alike. */
    private static boolean offersMark(Region card) {
        pointer(card, MouseEvent.MOUSE_ENTERED);
        boolean bar = barTexts(card).contains("Mark as important") || barTexts(card).contains("Remove important mark");
        pointer(card, MouseEvent.MOUSE_EXITED);
        List<String> entries = entries(rightClick(avatar(card)));
        boolean menu = entries.contains("Mark as important") || entries.contains("Remove important mark");
        assertEquals(bar, menu, "the bar and the menu do not offer the same");
        return menu;
    }

    /** A menu's entry of the text. */
    private static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseGet(() -> fail("no entry " + text + " in " + entries(menu)));
    }

    /** The colour of a card's bubble as it is drawn, a little inside its left edge. */
    private static Color background(ChatView view, Region card) {
        Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
        return view.getScene().snapshot(null).getPixelReader()
                .getColor((int) bubble.getMinX() + 4, (int) bubble.getCenterY());
    }

    /** The contrast of two opaque colours as the WCAG define it, from 1 to 21. */
    static double contrast(Color one, Color other) {
        double a = luminance(one);
        double b = luminance(other);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(Color color) {
        return 0.2126 * linear(color.getRed()) + 0.7152 * linear(color.getGreen()) + 0.0722 * linear(color.getBlue());
    }

    private static double linear(double channel) {
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }
}
