package org.karthu.fx.chat;

import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.form.SearchInput;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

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
import static org.karthu.fx.chat.ChatTestHost.pressKey;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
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
        assertTrue(shown(cut).endsWith(cut.getEllipsisString()), () -> "not cut off: " + shown(cut));
        assertEquals(2, Math.round(cut.lookup(".text").getLayoutBounds().getHeight() / lineHeight(cut)),
                "not two lines shown");
    }

    @Test
    @DisplayName("a quote shows the emojis of a text as the message does, as drawings between the words: an emoji's"
            + " character, a typed smiley and a name; of code only the characters, never a typed one; its accessible"
            + " text holds their characters")
    void quoteOfEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage original = host.write(room, host.anna,
                "We **start** \uD83D\uDE80 at 8 :-) with :+1:, \u2764\uFE0F");
        ChatMessage code = host.write(room, host.anna, "```\nsay(\uD83D\uDE80 :-))\n```");
        host.write(room, host.me, "Great.").setReplyTo(new ChatReplyTo(original.getNumber(), null));
        host.write(room, host.me, "Say what?").setReplyTo(new ChatReplyTo(code.getNumber(), null));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 900);

        Region quote = quote(card(view, "Great."));
        assertEquals("We start \uD83D\uDE80 at 8 \uD83D\uDE42 with \uD83D\uDC4D, \u2764\uFE0F",
                shown(quoteText(quote)));
        assertEquals(List.of("\uD83D\uDE80", "\uD83D\uDE42", "\uD83D\uDC4D", "\u2764\uFE0F"), emojis(quoteText(quote)));
        assertEquals("Reply to Anna: We start \uD83D\uDE80 at 8 \uD83D\uDE42 with \uD83D\uDC4D, \u2764\uFE0F",
                quote.getAccessibleText());

        Label ofCode = quoteText(quote(card(view, "Say what?")));
        assertEquals("say(\uD83D\uDE80 :-))", shown(ofCode), "a smiley in code");
        assertEquals(List.of("\uD83D\uDE80"), emojis(ofCode), "an emoji's character in code");
    }

    @Test
    @DisplayName("an emoji without a drawing shows in a quote as the font has it, without the variation selector, the"
            + " skin tone and the keycap's frame that would draw boxes, but on macOS, which draws it in colour; the"
            + " accessible text keeps them")
    void quoteOfAnEmojiWithoutADrawing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String written = "1\uFE0F\u20E3 Cut \u2702\uFE0F here \u2764\uFE0F \uD83D\uDC4B\uD83C\uDFFD";
        ChatMessage original = host.write(room, host.anna, written);
        host.write(room, host.me, "Done.").setReplyTo(new ChatReplyTo(original));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region quote = quote(card(view, "Done."));
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        assertEquals(mac ? written : "1 Cut \u2702 here \u2764\uFE0F \uD83D\uDC4B", shown(quoteText(quote)));
        assertEquals("Reply to Anna: " + written, quote.getAccessibleText());
    }

    @Test
    @DisplayName("a quote too narrow for a text with emojis is cut off with an ellipsis after its second line, never"
            + " within an emoji and at the last place that fits; it shows more in a wider view, and all of it without an"
            + " ellipsis once it fits")
    void cutBesideEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String rockets = "Off we go \uD83D\uDE80\uD83D\uDE80 now \u2764\uFE0F ".repeat(9).strip();
        ChatMessage original = host.write(room, host.anna, rockets);
        // The reply's own text widens its bubble, and the quote with it.
        String reply = "Words of a reply that is as long as it takes to fill a wide view. ".repeat(6).strip();
        host.write(room, host.me, reply).setReplyTo(new ChatReplyTo(original));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 300, 900);

        int before = 0;
        int cuts = 0;
        for (double width = 300; width <= 1600; width += 9) {
            // The layout alone, as in the pulse of a window that is dragged wider: no style is applied after it.
            Region root = (Region) view.getScene().getRoot();
            root.resize(width, 900);
            root.layout();
            Region quote = quote(card(view, reply));
            Label text = quoteText(quote);
            String shown = shown(text);
            String at = " at " + width + ": " + shown;
            assertEquals(rockets, text.getText());
            if (!shown.equals(rockets)) {
                cuts++;
                assertTrue(shown.endsWith(text.getEllipsisString()), () -> "no ellipsis" + at);
                shown = shown.substring(0, shown.length() - text.getEllipsisString().length());
                assertTrue(rockets.startsWith(shown), () -> "not the start of the text" + at);
                String rest = rockets.substring(shown.length());
                assertFalse(Character.isLowSurrogate(rest.charAt(0)) || rest.charAt(0) == '\uFE0F',
                        () -> "cut within an emoji" + at);
                assertEquals(2 * lineHeight(text), text.getHeight(), 0.5, () -> "not two lines" + at);
            }
            assertTrue(shown.length() >= before, () -> "less in a wider view" + at);
            before = shown.length();
            assertEquals(shown.codePoints().filter(c -> c == 0x1F680 || c == 0x2764).count(), emojis(text).size(),
                    () -> "not every emoji a drawing" + at);
            text.lookupAll(".text").forEach(run -> assertEquals(text.getTextFill(), ((Text) run).getFill(),
                    () -> run + " without its colour" + at));
            for (Node part : text.lookupAll("*")) {
                if (part instanceof Text run && run.getText().endsWith(" ")) {
                    // The space at the end of a line may hang over its edge.
                    continue;
                }
                assertTrue(sceneBounds(part).getMaxX() <= sceneBounds(text).getMaxX() + 0.5
                        && sceneBounds(part).getMaxY() <= sceneBounds(text).getMaxY() + 0.5,
                        () -> part + " outside the quote's text" + at);
            }
        }
        assertTrue(cuts > 10, "hardly ever cut: " + cuts);
        assertEquals(rockets.length(), before, "still cut in the widest view");

        ((Region) view.getScene().getRoot()).resize(300, 900);
        relayOut(view);
        assertTrue(shown(quoteText(quote(card(view, reply)))).endsWith("..."), "not cut again in a narrow view");
    }

    @Test
    @DisplayName("a quote of emojis alone is as high as one of words, and so is one of words with emojis")
    void asHighAsWords() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        List<String> texts = List.of("Words", "\uD83D\uDE80", ":rocket: and words",
                ":rocket:".repeat(40), "Words ".repeat(40));
        for (int i = 0; i < texts.size(); i++) {
            ChatMessage original = host.write(room, host.anna, texts.get(i));
            host.write(room, host.me, "Re " + i).setReplyTo(new ChatReplyTo(original));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 1800);

        double one = quote(card(view, "Re 0")).getHeight();
        double two = quote(card(view, "Re 4")).getHeight();
        assertTrue(two > one, "two lines no higher than one");
        assertEquals(one, quote(card(view, "Re 1")).getHeight(), "an emoji alone");
        assertEquals(one, quote(card(view, "Re 2")).getHeight(), "words with an emoji");
        assertEquals(two, quote(card(view, "Re 3")).getHeight(), "two lines of emojis");
    }

    @Test
    @DisplayName("a quote follows convertSmileys and convertEmojiNames while it shows; an emoji's own character shows as"
            + " a drawing either way")
    void followsTheSwitches() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage original = host.write(room, host.anna, "\u2764\uFE0F :-) :rocket:");
        host.write(room, host.me, "Yes.").setReplyTo(new ChatReplyTo(original));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertEquals("\u2764\uFE0F \uD83D\uDE42 \uD83D\uDE80", shown(quoteText(quote(card(view, "Yes.")))));

        view.setConvertSmileys(false);
        relayOut(view);
        Region quote = quote(card(view, "Yes."));
        assertEquals("\u2764\uFE0F :-) \uD83D\uDE80", shown(quoteText(quote)));
        assertEquals("Reply to Anna: \u2764\uFE0F :-) \uD83D\uDE80", quote.getAccessibleText());

        view.setConvertEmojiNames(false);
        relayOut(view);
        assertEquals("\u2764\uFE0F :-) :rocket:", shown(quoteText(quote(card(view, "Yes.")))));
        assertEquals(List.of("\u2764\uFE0F"), emojis(quoteText(quote(card(view, "Yes.")))));

        view.setConvertSmileys(true);
        view.setConvertEmojiNames(true);
        relayOut(view);
        assertEquals("\u2764\uFE0F \uD83D\uDE42 \uD83D\uDE80", shown(quoteText(quote(card(view, "Yes.")))));
    }

    @Test
    @DisplayName("a quote shows the emojis in a secret's label as the secret's card does: their characters as drawings,"
            + " a typed smiley and a name as typed")
    void quoteOfASecretWithEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String label = "WLAN \uD83D\uDE80 :-) :rocket: 8-) \u26A0\uFE0F";
        ChatMessage secret = host.secret(room, host.anna, label, "correct horse battery staple");
        host.write(room, host.me, "Thanks.").setReplyTo(new ChatReplyTo(secret));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        List<String> drawn = List.of("\uD83D\uDE80", "\u26A0\uFE0F");
        assertEquals(drawn, emojis(markdown(ChatTestHost.cards(view).getFirst())), "on the card");
        Region quote = quote(card(view, "Thanks."));
        assertEquals(drawn, emojis(quoteText(quote)), "in the quote");
        assertEquals(label, shown(quoteText(quote)));
        assertEquals("Reply to Anna: " + label, quote.getAccessibleText());
    }

    @Test
    @DisplayName("a click on an emoji or a word of a quote's text is a click on the quote")
    void clickOnTheText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage original = host.write(room, host.anna, "Lift off :rocket:");
        host.write(room, host.me, "Yes.").setReplyTo(new ChatReplyTo(original));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Label text = quoteText(quote(card(view, "Yes.")));
        for (Node part : List.of(text.lookup(".markdown-emoji"), text.lookup(".text"))) {
            AtomicInteger clicks = new AtomicInteger();
            EventHandler<MouseEvent> count = event -> clicks.incrementAndGet();
            text.getParent().addEventHandler(MouseEvent.MOUSE_CLICKED, count);
            ChatTestHost.click(part);
            text.getParent().removeEventHandler(MouseEvent.MOUSE_CLICKED, count);
            assertEquals(1, clicks.get(), () -> "the click on " + part + " did not reach the quote");
        }
    }

    @Test
    @DisplayName("a quote shows of a code block its first lines, of a secret the lock and its label, Secret without one,"
            + " never its value, of a file its type's icon and its name, all exactly as typed but for an emoji's"
            + " character in a label, of a deleted original Message deleted and of an unreadable one the card's"
            + " placeholder with the lock; a reply to a reply quotes only its original")
    void quoteOfEachKind() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage code = host.write(room, host.anna,
                "```java\nint a = 1; // :-)\nint b = 2; // :rocket:\nint c = 3;\n```");
        ChatMessage wlan = host.secret(room, host.anna, "WLAN Zuhause :-) :rocket: \uD83D\uDE80",
                "correct horse battery staple");
        // Sent along by the host's server, not loaded: a card of a secret without a label shows no text to find it by.
        ChatMessage token = new ChatMessage(-7, host.anna, ChatTestHost.today(8, 0),
                new ChatContent.Secret("", "eyJhbGciOiJIUzI1NiJ9"));
        ChatMessage plan = host.share(room, ChatTestHost.file("Plan :-) \uD83D\uDE80.pdf", 18_000,
                "application/pdf", host.anna));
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

        assertQuote(view, "Re 0", "int a = 1; // :-)\nint b = 2; // :rocket:", null);
        assertQuote(view, "Re 1", "WLAN Zuhause :-) :rocket: \uD83D\uDE80", BootstrapIcons.LOCK);
        assertQuote(view, "Re 2", "Secret", BootstrapIcons.LOCK);
        assertQuote(view, "Re 3", "Plan :-) \uD83D\uDE80.pdf", BootstrapIcons.FILE_EARMARK_RICHTEXT);
        assertQuote(view, "Re 4", "Message deleted", null);
        assertQuote(view, "Re 5", "This device cannot read this message yet.", BootstrapIcons.LOCK);
        assertQuote(view, "Re 6", "A reply myself", null);
        assertEquals(1, quotes(card(view, "Re 6")), "a quote in the quote");
        for (int i = 0; i < originals.size(); i++) {
            Region quote = quote(card(view, "Re " + i));
            assertEquals("Anna", quoteName(quote));
            assertEquals(originals.get(i) == wlan ? List.of("\uD83D\uDE80") : List.of(), emojis(quoteText(quote)),
                    "the drawings in the quote of Re " + i);
            assertFalse(quote.getAccessibleText().contains("correct horse")
                    || quote.getAccessibleText().contains("eyJhbG"), "a secret's value in a quote");
        }
    }

    @Test
    @DisplayName("a quote of a text whose plain text is empty shows the alternative text of its images, without one the"
            + " first line of what was written as it is")
    void quoteOfAnImage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage harbour = host.write(room, host.anna, "![The harbour](harbour.png)\n\n> ![and *ships*](ships.png)");
        ChatMessage nameless = host.write(room, host.anna, "\n![](a_b_c.png) \n\n![](bridge.png)");
        host.write(room, host.me, "Lovely.").setReplyTo(new ChatReplyTo(harbour));
        host.write(room, host.me, "Which one?").setReplyTo(new ChatReplyTo(nameless));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, 900);

        assertQuote(view, "Lovely.", "The harbour and ships", null);
        assertEquals("Reply to Anna: The harbour and ships",
                quote(card(view, "Lovely.")).getAccessibleText());
        assertQuote(view, "Which one?", "![](a_b_c.png)", null);
    }

    @Test
    @DisplayName("a quote of a ring shows the bell and Ring, a text of its own, not the bell's verb in the header")
    void quoteOfARing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage ring = host.ring(room, host.anna, ChatTestHost.today(9, 30));
        host.write(room, host.me, "On my way").setReplyTo(new ChatReplyTo(ring));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertQuote(view, "On my way", "Ring", BootstrapIcons.BELL);

        host.model.getTexts().setRingText("Klingeln");
        host.model.getTexts().setRingQuoteText("Anruf");
        relayOut(view);

        assertQuote(view, "On my way", "Anruf", BootstrapIcons.BELL);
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
        pressKey(view, KeyCode.F, Shortcut.Modifier.CTRL);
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
        assertEquals(text, shown(label), () -> "what shows in the quote of " + reply);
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

    /** What a label of the chat shows of a text with emojis, each emoji as the text it counts as. */
    static String shown(Label label) {
        StringBuilder shown = new StringBuilder();
        for (Node part : label.lookupAll("*")) {
            if (part instanceof EmojiNode emoji) {
                shown.append(emoji.text());
            } else if (part instanceof Text run && !(part instanceof FontIcon)) {
                shown.append(run.getText());
            }
        }
        return shown.toString();
    }

    /** The emojis a label or a card's text shows as drawings, as the texts they count as. */
    static List<String> emojis(Node text) {
        return text.lookupAll(".markdown-emoji").stream().map(emoji -> ((EmojiNode) emoji).text()).toList();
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
