package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.form.SearchInput;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.avatarFill;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * The quote at the top of a reply's bubble, as the chat view shows it, through its public interface, driven by a small
 * test host in a themed scene that is laid out between the steps: the original's author in its avatar's colour and up
 * to two lines of the original, what it shows of each kind of original, the original the view takes and keeps current,
 * and its accessible text. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewQuoteTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a reply shows a quote at the top of its bubble, above its text: a stripe in the original author's"
            + " avatar colour, the author's name and the original's text without its marks, its lines joined, cut off"
            + " with an ellipsis after two lines")
    void quoteOfAText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("School", host.anna, host.ben);
        ChatMessage question = host.write(room, host.anna,
                "Does **anyone** know whether they need a *packed lunch*?\nAnd a drink?");
        ChatMessage story = host.write(room, host.ben, "A long story of many words that go on. ".repeat(12));
        host.write(room, host.me, "Yes, and a drink.").setReplyTo(new ChatReplyTo(question.getNumber(), null));
        host.write(room, host.anna, "Too long to read.").setReplyTo(new ChatReplyTo(story));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 900);

        Region card = card(view, "Yes, and a drink.");
        Region quote = quote(card);
        assertEquals("Anna", quoteName(quote));
        assertEquals("Does anyone know whether they need a packed lunch? And a drink?", quoteText(quote).getText());
        Paint annas = avatarFill(avatar(card(view, textOf(question))));
        assertEquals(annas, stripeFill(quote), "the stripe not in Anna's colour");
        assertNotEquals(stripeFill(quote(card(view, "Too long to read."))), annas, "Ben's stripe in Anna's colour");
        Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
        Bounds quoteBounds = sceneBounds(quote);
        assertTrue(quoteBounds.getMinY() >= bubble.getMinY() && quoteBounds.getMaxX() <= bubble.getMaxX() + 0.5,
                () -> "the quote not inside the bubble: " + quoteBounds + " in " + bubble);
        assertTrue(quoteBounds.getMaxY() <= sceneBounds(markdown(card)).getMinY() + 0.5, "the quote not above the text");

        Label cut = quoteText(quote(card(view, "Too long to read.")));
        Text shown = (Text) cut.lookup(".text");
        assertTrue(shown.getText().endsWith(cut.getEllipsisString()), () -> "not cut off: " + shown.getText());
        assertEquals(2, Math.round(shown.getLayoutBounds().getHeight() / lineHeight(cut)), "not two lines shown");
    }

    @Test
    @DisplayName("a quote shows an emoji of the original as the character it was written as")
    void quoteOfAnEmoji() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage original = host.write(room, host.anna, "We **start** \uD83D\uDE80 at 8, \u2764\uFE0F");
        host.write(room, host.me, "Great.").setReplyTo(new ChatReplyTo(original.getNumber(), null));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 900);

        assertQuote(view, "Great.", "We start \uD83D\uDE80 at 8, \u2764\uFE0F", null);
    }

    @Test
    @DisplayName("a quote shows of a code block its first lines, of a secret the lock and its label, Secret without one,"
            + " never its value, of a file its type's icon and its name, of a deleted original Message deleted and of"
            + " an unreadable one the card's placeholder with the lock; a reply to a reply quotes only its original")
    void quoteOfEachKind() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage code = host.write(room, host.anna, "```java\nint a = 1;\nint b = 2;\nint c = 3;\n```");
        ChatMessage wlan = host.secret(room, host.anna, "WLAN Zuhause", "correct horse battery staple");
        // Sent along by the host's server, not loaded: a card of a secret without a label shows no text to find it by.
        ChatMessage token = new ChatMessage(-7, host.anna, ChatTestHost.today(8, 0),
                new ChatContent.Secret("", "eyJhbGciOiJIUzI1NiJ9"));
        ChatMessage plan = host.share(room, ChatTestHost.file("Plan.pdf", 18_000, "application/pdf", host.anna));
        ChatMessage gone = host.write(room, host.anna, "Gone soon");
        gone.setDeletedAt(ChatTestHost.today(10, 15));
        ChatMessage locked = host.write(room, host.anna, null);
        ChatMessage replied = host.write(room, host.anna, "A reply myself");
        replied.setReplyTo(new ChatReplyTo(code));
        List<ChatMessage> originals = List.of(code, wlan, token, plan, gone, locked, replied);
        for (int i = 0; i < originals.size(); i++) {
            host.write(room, host.me, "Re " + i).setReplyTo(new ChatReplyTo(originals.get(i)));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 2400);

        assertQuote(view, "Re 0", "int a = 1;\nint b = 2;", null);
        assertQuote(view, "Re 1", "WLAN Zuhause", BootstrapIcons.LOCK);
        assertQuote(view, "Re 2", "Secret", BootstrapIcons.LOCK);
        assertQuote(view, "Re 3", "Plan.pdf", BootstrapIcons.FILE_EARMARK_RICHTEXT);
        assertQuote(view, "Re 4", "Message deleted", null);
        assertQuote(view, "Re 5", "This device cannot read this message yet.", BootstrapIcons.LOCK);
        assertQuote(view, "Re 6", "A reply myself", null);
        assertEquals(1, quotes(card(view, "Re 6")), "a quote in the quote");
        for (int i = 0; i < originals.size(); i++) {
            Region quote = quote(card(view, "Re " + i));
            assertEquals("Anna", quoteName(quote));
            assertFalse(quote.getAccessibleText().contains("correct horse")
                    || quote.getAccessibleText().contains("eyJhbG"), "a secret's value in a quote");
        }
    }

    @Test
    @DisplayName("without an original, neither loaded nor from the host, in a room with older messages, the quote says"
            + " Reply to an older message, without a name or a stripe colour; with one its accessible text is Reply"
            + " to Anna and what it shows")
    void noOriginalAndTheAccessibleText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("School", host.anna, host.ben);
        ChatMessage question = host.write(room, host.anna, "Do they need a **packed lunch**?");
        host.write(room, host.ben, "Yes.").setReplyTo(new ChatReplyTo(question));
        host.write(room, host.me, "Which trip?").setReplyTo(new ChatReplyTo(-40, null));
        host.write(room, host.anna, "Plain.");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region older = quote(card(view, "Which trip?"));
        assertEquals("Reply to an older message", quoteText(older).getText());
        assertNull(shownNode(older, ".chat-quote-name"), "a name without an original");
        Region frame = (Region) shownNode(card(view, "Plain."), ".chat-bubble");
        assertEquals(frame.getBackground().getFills().getFirst().getFill(), stripeFill(older),
                "the stripe not in the colour of a bubble's frame");
        assertNotEquals(avatarFill(avatar(card(view, "Plain."))), stripeFill(older), "a stripe in Anna's colour");
        assertNotEquals(avatarFill(avatar(card(view, "Yes."))), stripeFill(older), "a stripe in Ben's colour");
        assertEquals("Reply to an older message", older.getAccessibleText());
        assertEquals("Reply to Anna: Do they need a packed lunch?", quote(card(view, "Yes.")).getAccessibleText());
        assertNull(shownNode(card(view, "Plain."), ".chat-quote"), "a quote on a message that answers none");
    }

    @Test
    @DisplayName("the original loaded in the room wins over the host's copy, so that its deletion shows at once; the"
            + " author's name and the texts show at once too")
    void theLoadedOriginalWins() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage question = host.write(room, host.anna, "Lunch at noon?");
        ChatMessage copy = new ChatMessage(question.getNumber(), host.anna, question.getSentAt(),
                ChatTestHost.text("Lunch at noon? (as the server sent it)"));
        host.write(room, host.me, "Yes.").setReplyTo(new ChatReplyTo(copy));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertEquals("Lunch at noon?", quoteText(quote(card(view, "Yes."))).getText(), "the copy won");

        question.setDeletedAt(ChatTestHost.today(10, 15));
        laidOut(view);
        assertEquals("Message deleted", quoteText(quote(card(view, "Yes."))).getText());

        host.anna.setDisplayName("Anna B.");
        ChatTexts texts = host.model.getTexts();
        texts.setQuoteDeletedText("Nachricht gelöscht");
        texts.setQuoteAccessibleText("Antwort an {0}: {1}");
        laidOut(view);
        Region quote = quote(card(view, "Yes."));
        assertEquals("Anna B.", quoteName(quote));
        assertEquals("Antwort an Anna B.: Nachricht gelöscht", quote.getAccessibleText());
    }

    @Test
    @DisplayName("a quote set on the last card, and filled in when a page of older messages brings its original, keeps"
            + " the newest message whole at the bottom for a reader who saw it there")
    void fillsInOnTheLastCard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage last = null;
        for (int i = 0; i < 30; i++) {
            last = host.write(room, i % 2 == 0 ? host.anna : host.me, i == 29 ? "Ok" : "Message " + i);
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        long older = room.getMessages().getFirst().getNumber() - 2;

        last.setReplyTo(new ChatReplyTo(older, null));
        settle(view);
        assertEquals("Reply to an older message", quoteText(quote(card(view, "Ok"))).getText());
        assertEquals(listBottom, sceneBounds(card(view, "Ok")).getMaxY(), 0.5, "the newest not whole at the bottom");

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna),
                List.of("Older 1", "The question we meant, which is long enough to take two lines in the quote of"
                        + " the answer, and more", "Older 3")));
        settle(view);
        Region quote = quote(card(view, "Ok"));
        assertEquals("Anna", quoteName(quote));
        assertTrue(quoteText(quote).getText().startsWith("The question we meant"), "the quote did not fill in");
        assertEquals(listBottom, sceneBounds(card(view, "Ok")).getMaxY(), 0.5, "the newest not whole at the bottom");
    }

    @Test
    @DisplayName("the search finds a reply's own text, never its quote's")
    void theSearchSkipsTheQuote() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage question = host.write(room, host.anna, "Do they need a packed lunch?");
        host.write(room, host.me, "Yes, and a drink.").setReplyTo(new ChatReplyTo(question));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        CommandRegistry registry = new CommandRegistry(view.getScene());
        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");
        settle(view);
        view.lookup(".chat-input-text").requestFocus();
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        view.getScene().getFocusOwner().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F, false,
                !mac, false, mac));
        settle(view);

        ((SearchInput) view.lookup(".chat-search-field")).setText("packed");
        settle(view);

        assertEquals("1 of 1", ((Label) shownNode(view, ".chat-search-count")).getText());
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The text of a message the host wrote. */
    private static String textOf(ChatMessage message) {
        return ChatTestHost.textOf(message);
    }

    /** Asserts what the quote of the reply with a text shows of its original, and its icon, null for none. */
    private static void assertQuote(ChatView view, String reply, String text, Ikon icon) {
        Label label = quoteText(quote(card(view, reply)));
        assertEquals(text, label.getText(), () -> "the quote of " + reply);
        Node graphic = label.getGraphic();
        if (icon == null) {
            assertNull(graphic, () -> "an icon in the quote of " + reply);
        } else {
            assertEquals(icon, ((FontIcon) graphic).getIconCode(), () -> "the icon in the quote of " + reply);
            assertTrue(graphic.getStyleClass().contains("chat-quote-icon"));
        }
    }

    /** How many quotes a card shows. */
    private static long quotes(Region card) {
        return card.lookupAll(".chat-quote").stream().filter(node -> ChatTestHost.shown(node, card)).count();
    }

    /** The quote a card shows. */
    static Region quote(Region card) {
        Node quote = shownNode(card, ".chat-quote");
        assertNotNull(quote, "the card shows no quote");
        return (Region) quote;
    }

    /** The name a quote shows, the original's author's. */
    static String quoteName(Region quote) {
        return ((Label) shownNode(quote, ".chat-quote-name")).getText();
    }

    /** The label of what a quote shows of the original. */
    static Label quoteText(Region quote) {
        return (Label) shownNode(quote, ".chat-quote-text");
    }

    /** The colour of a quote's stripe. */
    static Paint stripeFill(Region quote) {
        Region stripe = (Region) shownNode(quote, ".chat-quote-stripe");
        return stripe.getBackground().getFills().getFirst().getFill();
    }

    /** The height of a line of a label's text, as high as the label gets at least. */
    private static double lineHeight(Label label) {
        return label.minHeight(label.getWidth());
    }
}
