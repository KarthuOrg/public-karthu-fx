package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewFilesTest.text;
import static org.karthu.fx.chat.ChatViewUploadsTest.decimalPoint;
import static org.karthu.fx.chat.ChatViewUploadsTest.upload;

/**
 * The files another device uploads into the room, its arriving files, through the chat view's public interface, driven
 * by a small test host in a themed scene that is never shown: each as a card on its sender's side between the messages
 * and the reader's uploads, with the size, the time and the bytes arrived, following the host's changes, and without an
 * action. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewArrivingFilesTest {

    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a file another device uploads shows as a card on its sender's side, after the messages and before"
            + " the reader's uploads: the sender's avatar and name, the time, Sends a file of 3 MB, the bar and the"
            + " bytes arrived, without Cancel or any other action")
    void cardOnTheSendersSide() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "I send you the plan");
        host.write(room, host.me, "Thanks");
        host.arriving(room, host.anna, 3_000_000, 1_200_000);
        host.upload(room, "Budget.pdf", 1_000, new ChatTransfer.Waiting(1));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        List<Region> cards = arriving(view);
        assertEquals(1, cards.size(), "one card per arriving file");
        Region card = cards.getFirst();
        assertTrue(card.getStyleClass().contains("chat-card"), "not a card of the conversation");
        assertEquals("Anna", text(card, ".chat-name"));
        assertEquals("10:05", text(card, ".chat-time"));
        assertEquals("Sends a file of 3 MB", text(card, ".chat-arriving-text"));
        assertEquals("1.2 MB of 3 MB arrived", decimalPoint(text(card, ".chat-arriving-info")));
        assertEquals(0.4, bar(card).getProgress(), 1e-9);
        assertEquals(List.of(), buttons(card), "an action on a file the reader does not send");

        assertFalse(card.getPseudoClassStates().contains(OWN), "on the reader's side");
        Node avatar = shownNode(card, ".chat-avatar");
        Node bubble = shownNode(card, ".chat-bubble");
        assertEquals(sceneBounds(view).getMinX() + 16, sceneBounds(avatar).getMinX(), 1, "the avatar not on the left");
        assertEquals(sceneBounds(avatar).getMaxX() + 10, sceneBounds(bubble).getMinX(), 1, "not beside the avatar");
        assertTrue(inList(card), "the card not in the list");
        assertTrue(sceneBounds(card).getMinY() >= sceneBounds(card(view, "Thanks")).getMaxY() - 0.5,
                "not after the messages");
        assertTrue(sceneBounds(upload(view, "Budget.pdf")).getMinY() >= sceneBounds(card).getMaxY() - 0.5,
                "not before the reader's uploads");
    }

    @Test
    @DisplayName("a file a device of the reader's own uploads shows on the reader's side")
    void readersOwnDeviceOnTheRight() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.personal();
        host.arriving(room, host.me, 2_000, 500);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region card = arriving(view).getFirst();
        assertTrue(card.getPseudoClassStates().contains(OWN), "not on the reader's side");
        assertEquals(sceneBounds(view).getMaxX() - 16, sceneBounds(shownNode(card, ".chat-avatar")).getMaxX(), 1,
                "the avatar not on the right");
        assertEquals("Lena", text(card, ".chat-name"));
    }

    @Test
    @DisplayName("the card follows the bytes the host sets, at most the whole file, and goes when the host removes the"
            + " file; several show in the room's order, a message that arrives goes before them, and another room"
            + " shows its own")
    void cardsFollowTheHost() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.write(room, host.anna, "Hello");
        ChatArrivingFile first = host.arriving(room, host.anna, 3_000_000, 0);
        host.arriving(other, host.ben, 500, 100);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = arriving(view).getFirst();

        assertEquals("0 B of 3 MB arrived", text(card, ".chat-arriving-info"));
        assertEquals(0, bar(card).getProgress(), 1e-9);

        first.setBytesArrived(2_400_000);
        relayOut(view);
        assertEquals("2.4 MB of 3 MB arrived", decimalPoint(text(card, ".chat-arriving-info")));
        assertEquals(0.8, bar(card).getProgress(), 1e-9);
        first.setBytesArrived(3_100_000);
        relayOut(view);
        assertEquals("3 MB of 3 MB arrived", text(card, ".chat-arriving-info"));
        assertEquals(1, bar(card).getProgress(), 1e-9);

        host.arriving(room, host.anna, 18_000_000, 0);
        host.write(room, host.anna, "Two files for you");
        relayOut(view);
        assertEquals(List.of("Sends a file of 3 MB", "Sends a file of 18 MB"), texts(view));
        assertTrue(sceneBounds(arriving(view).getFirst()).getMinY()
                >= sceneBounds(card(view, "Two files for you")).getMaxY() - 0.5, "the message after the cards");

        room.getArrivingFiles().remove(first);
        relayOut(view);
        assertEquals(List.of("Sends a file of 18 MB"), texts(view));

        host.model.setOpenRoom(other);
        relayOut(view);
        assertEquals(List.of("Sends a file of 500 B"), texts(view));

        host.model.setOpenRoom(room);
        room.getArrivingFiles().clear();
        relayOut(view);
        assertEquals(List.of(), texts(view));
    }

    @Test
    @DisplayName("the card's texts and units come from ChatTexts and change at once, and so does the sender's name")
    void textsReplaced() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.arriving(room, host.anna, 3_000_000, 1_200_000);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();
        Region card = arriving(view).getFirst();

        texts.setArrivingFileText("Sendet eine Datei von {0}");
        texts.setArrivingProgressText("{0} von {1} angekommen");
        texts.setMegabytesText("{0} Mo");
        texts.setTimeFormatText("H.mm");
        host.anna.setDisplayName("Anni");

        assertEquals("Sendet eine Datei von 3 Mo", text(card, ".chat-arriving-text"));
        assertEquals("1.2 Mo von 3 Mo angekommen", decimalPoint(text(card, ".chat-arriving-info")));
        assertEquals("10.05", text(card, ".chat-time"));
        assertEquals("Anni", text(card, ".chat-name"));
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The cards of the arriving files the view shows, from top to bottom. */
    static List<Region> arriving(ChatView view) {
        List<Region> cards = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-arriving")) {
            if (shown(node, view)) {
                cards.add((Region) node);
            }
        }
        cards.sort((a, b) -> Double.compare(sceneBounds(a).getMinY(), sceneBounds(b).getMinY()));
        return cards;
    }

    /** What the cards of the arriving files say the senders send, from top to bottom. */
    private static List<String> texts(ChatView view) {
        return arriving(view).stream().map(card -> text(card, ".chat-arriving-text")).toList();
    }

    /** The bar of an arriving file's card. */
    private static ProgressBar bar(Region card) {
        return shownNode(card, ".chat-arriving-bar") instanceof ProgressBar bar ? bar : fail("no bar shown");
    }

    /** The texts, or style classes, of the buttons a card shows. */
    private static List<String> buttons(Region card) {
        List<String> buttons = new ArrayList<>();
        for (Node node : card.lookupAll(".button")) {
            if (node instanceof Button button && shown(button, card)) {
                buttons.add(button.getText() == null ? button.getStyleClass().toString() : button.getText());
            }
        }
        return buttons;
    }

    /** Whether a node lies in the conversation's list. */
    private static boolean inList(Node node) {
        for (Node parent = node; parent != null; parent = parent.getParent()) {
            if (parent.getStyleClass().contains("chat-messages")) {
                return true;
            }
        }
        return false;
    }
}
