package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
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
import static org.karthu.fx.chat.ChatTestHost.click;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * The jump from a reply's quote to the original, as the chat view does it, through its public interface, driven by a
 * small test host in a themed scene that is laid out between the steps, with a test clock for the flash: the original
 * in view and flashing, the list's focus on it without its look until a key, and the pages of older messages the view
 * loads until the original is there. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewJumpTest {

    private static final PseudoClass FLASH = PseudoClass.getPseudoClass("flash");
    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a click on the quote brings the original into the middle of the list and its bubble flashes for about"
            + " 1.5 seconds")
    void jumpsToTheOriginal() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        List<ChatMessage> written = writeMany(host, room, 40);
        ChatMessage original = written.get(15);
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);
        settle(view);

        click(quote(card(view, "About that one.")));
        settle(view);

        Region bubble = bubble(card(view, "Message 15"));
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        Bounds shown = sceneBounds(card(view, "Message 15"));
        assertEquals(list.getCenterY(), shown.getCenterY(), 1, "the original not in the middle");
        assertTrue(bubble.getPseudoClassStates().contains(FLASH), "no flash");

        clock.advanceSeconds(1.4);
        relayOut(view);
        assertTrue(bubble(card(view, "Message 15")).getPseudoClassStates().contains(FLASH), "the flash ended early");
        clock.advanceSeconds(0.2);
        relayOut(view);
        assertFalse(bubble(card(view, "Message 15")).getPseudoClassStates().contains(FLASH), "the flash stays");
    }

    @Test
    @DisplayName("an original wholly in view stays where it is and flashes")
    void anOriginalInViewStays() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        List<ChatMessage> written = writeMany(host, room, 40);
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(written.get(38)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        settle(view);
        double before = sceneBounds(card(view, "Message 38")).getMinY();

        click(quote(card(view, "About that one.")));
        settle(view);

        assertEquals(before, sceneBounds(card(view, "Message 38")).getMinY(), 0.5, "the list moved");
        assertTrue(bubble(card(view, "Message 38")).getPseudoClassStates().contains(FLASH), "no flash");
    }

    @Test
    @DisplayName("the list's focus moves to the original's row, but no row shows it until the reader's next key in the"
            + " list, which goes on from the original")
    void theFocusWaitsForAKey() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        List<ChatMessage> written = writeMany(host, room, 40);
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(written.get(15)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        Node list = view.lookup(".chat-messages");
        view.lookup(".chat-input-text").requestFocus();
        settle(view);

        click(quote(card(view, "About that one.")));
        settle(view);

        assertEquals(list, view.getScene().getFocusOwner(), "the list has no focus");
        for (Region card : ChatTestHost.cards(view)) {
            assertFalse(framed(card), () -> "framed before a key: " + ChatTestHost.cardText(card));
        }

        press(list, KeyCode.DOWN);
        settle(view);

        assertTrue(framed(card(view, "Message 16")), "the key did not go on from the original");
        assertFalse(framed(card(view, "Message 15")));
    }

    @Test
    @DisplayName("a click on the quote of an original that is not loaded loads older pages one by one, with the top"
            + " row's Loading older messages, until the original is there, and then jumps to it")
    void loadsOlderPagesUntilTheOriginal() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        writeMany(host, room, 40);
        long original = room.getMessages().getFirst().getNumber() - 31;
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original, null));
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        TestClock.on(view);
        settle(view);
        assertEquals(0, host.olderAsked.size(), "asked before the click");

        click(quote(card(view, "About that one.")));
        settle(view);

        assertEquals(1, host.olderAsked.size(), "no page asked");
        assertEquals("Loading older messages ...", ((Label) view.olderMessages().row()
                .lookup(".chat-older-text")).getText());

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Older", 30)));
        host.olderLoads.get(0).complete(null);
        settle(view);

        assertEquals(2, host.olderAsked.size(), "the next page not asked");

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Elder", 30)));
        host.olderLoads.get(1).complete(null);
        settle(view);

        assertEquals(2, host.olderAsked.size(), "a page asked after the original");
        Region card = card(view, "Elder 29");
        assertEquals(original, numberOf(room, "Elder 29"));
        assertEquals(sceneBounds(view.lookup(".chat-messages")).getCenterY(), sceneBounds(card).getCenterY(), 1,
                "the original not in the middle");
        assertTrue(bubble(card).getPseudoClassStates().contains(FLASH), "no flash");
    }

    @Test
    @DisplayName("Escape, the reader's scrolling, another room and a new jump end the loading of older pages")
    void theLoadingEnds() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.write(other, host.ben, "Hi");
        writeMany(host, room, 40);
        long original = room.getMessages().getFirst().getNumber() - 200;
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original, null));
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        TestClock.on(view);
        settle(view);

        click(quote(card(view, "About that one.")));
        settle(view);
        Node input = view.lookup(".chat-input-text");
        press(input, KeyCode.ESCAPE);
        nextPage(host, room, 0);
        settle(view);
        assertEquals(1, host.olderAsked.size(), "Escape did not end the loading");

        click(quote(card(view, "About that one.")));
        settle(view);
        assertEquals(2, host.olderAsked.size());
        ChatTestHost.wheel(card(view, "About that one."), 40);
        nextPage(host, room, 1);
        settle(view);
        assertEquals(2, host.olderAsked.size(), "the reader's scrolling did not end the loading");

        click(quote(card(view, "About that one.")));
        settle(view);
        assertEquals(3, host.olderAsked.size());
        host.model.setOpenRoom(other);
        host.model.setOpenRoom(room);
        nextPage(host, room, 2);
        settle(view);
        assertEquals(3, host.olderAsked.size(), "another room did not end the loading");
    }

    @Test
    @DisplayName("once the room has nothing older and the original is not there, the quote says Message not found and"
            + " a click on it does nothing")
    void messageNotFound() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        writeMany(host, room, 40);
        long original = room.getMessages().getFirst().getNumber() - 50;
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original, null));
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        TestClock.on(view);
        settle(view);
        assertEquals("Reply to an older message", quoteText(card(view, "About that one.")));

        click(quote(card(view, "About that one.")));
        settle(view);
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Older", 30)));
        room.setHasOlder(false);
        host.olderLoads.get(0).complete(null);
        settle(view);

        assertEquals(1, host.olderAsked.size());
        assertEquals("Message not found", quoteText(card(view, "About that one.")));
        assertEquals("Message not found", quote(card(view, "About that one.")).getAccessibleText());

        click(quote(card(view, "About that one.")));
        settle(view);
        assertEquals(1, host.olderAsked.size(), "a click asked again");
        host.model.getTexts().setQuoteNotFoundText("Nachricht nicht gefunden");
        settle(view);
        assertEquals("Nachricht nicht gefunden", quoteText(card(view, "About that one.")));
    }

    @Test
    @DisplayName("a page that fails ends the jump, and the top row says so with Try again")
    void aFailedPageEndsTheJump() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        writeMany(host, room, 40);
        long original = room.getMessages().getFirst().getNumber() - 50;
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original, null));
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        TestClock.on(view);
        settle(view);

        click(quote(card(view, "About that one.")));
        settle(view);
        host.olderLoads.get(0).completeExceptionally(new IllegalStateException("offline"));
        settle(view);

        assertEquals(1, host.olderAsked.size(), "the jump went on after a failure");
        Node row = view.olderMessages().row();
        assertEquals("Could not load older messages", ((Label) row.lookup(".chat-older-text")).getText());
        assertEquals("Try again", ((Button) row.lookup(".chat-older-retry")).getText());
    }

    @Test
    @DisplayName("without onLoadOlder a click on the quote of an original that is not loaded does nothing")
    void withoutTheHandlerNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        writeMany(host, room, 40);
        long original = room.getMessages().getFirst().getNumber() - 5;
        host.write(room, host.me, "About that one.").setReplyTo(new ChatReplyTo(original, null));
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        settle(view);
        double before = sceneBounds(card(view, "About that one.")).getMinY();

        click(quote(card(view, "About that one.")));
        settle(view);

        assertEquals(before, sceneBounds(card(view, "About that one.")).getMinY(), 0.5, "the list moved");
        assertEquals("Reply to an older message", quoteText(card(view, "About that one.")));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** Writes messages <i>Message 0</i> and on into a room, by Anna and the reader in turn, and returns them. */
    private static List<ChatMessage> writeMany(ChatTestHost host, ChatRoom room, int count) {
        List<ChatMessage> written = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            written.add(host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i));
        }
        return written;
    }

    /** Texts <i>prefix 0</i> and on, as many as the count. */
    private static List<String> texts(String prefix, int count) {
        List<String> texts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            texts.add(prefix + " " + i);
        }
        return texts;
    }

    /** Puts the next page of older messages in front of the room's and completes the host's load of that number. */
    private static void nextPage(ChatTestHost host, ChatRoom room, int load) {
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Page " + load, 30)));
        host.olderLoads.get(load).complete(null);
    }

    /** The number of the room's message with a text. */
    private static long numberOf(ChatRoom room, String text) {
        for (ChatMessage message : room.getMessages()) {
            if (message.getContent() instanceof ChatContent.Text shown && shown.markdown().equals(text)) {
                return message.getNumber();
            }
        }
        return fail("no message " + text);
    }

    /** The text of the quote a card shows. */
    private static String quoteText(Region card) {
        return ((Label) quote(card).lookup(".chat-quote-text")).getText();
    }

    /** The quote a card shows. */
    private static Region quote(Region card) {
        Node quote = shownNode(card, ".chat-quote");
        if (quote == null) {
            fail("the card shows no quote: " + ChatTestHost.cardText(card));
        }
        return (Region) quote;
    }

    /** The bubble of a card. */
    private static Region bubble(Region card) {
        return (Region) card.lookup(".chat-bubble");
    }

    /** Lays the view out once more, as a pulse does. */
    private static void relayOut(ChatView view) {
        ChatTestHost.relayOut(view);
    }

    /** Whether the row of a card is the list's focused row, which shows its frame. */
    private static boolean framed(Region card) {
        for (Node node = card; node != null; node = node.getParent()) {
            if (node.getStyleClass().contains("chat-message-cell")) {
                return node.getPseudoClassStates().contains(FOCUSED);
            }
        }
        return fail("the card is in no row");
    }

    /** A key pressed and released at a node that has the focus. */
    private static void press(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }
}
