package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Paint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.CodeLexer;
import org.karthu.fx.markdown.MarkdownView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * The chat view's input through its public interface, driven by a small test host in a themed scene that is never
 * shown: Enter sends and Shift+Enter makes a new line, the switch <i>Text</i> / <i>Code</i> with its languages sends a
 * fenced code block, and {@code onSend}'s stage decides whether the input clears or keeps the text with the reason.
 */
class ChatViewInputTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("Enter in the input hands the open room and the text to onSend")
    void enterSends() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "Hello **Anna**");
        press(view, KeyCode.ENTER);

        assertEquals(1, sends.size());
        assertSame(room, sends.get(0).room());
        assertEquals("Hello **Anna**", sends.get(0).markdown());
    }

    @Test
    @DisplayName("Shift+Enter makes a new line where the caret is and sends nothing; Enter then sends both lines")
    void shiftEnterMakesANewLine() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "First line");
        pressShifted(view, KeyCode.ENTER);
        type(view, "Second line");

        assertEquals("First line\nSecond line", input(view).getText());
        assertEquals(0, sends.size());

        press(view, KeyCode.ENTER);

        assertEquals("First line\nSecond line", sends.last().markdown());
    }

    @Test
    @DisplayName("an empty input, or one of spaces and new lines only, sends nothing; a text is sent without its empty"
            + " lines before and the spaces and lines after, its first line's indent kept")
    void emptySendsNothing() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        press(view, KeyCode.ENTER);
        type(view, "  \n\t ");
        press(view, KeyCode.ENTER);

        assertEquals(0, sends.size());
        assertEquals("  \n\t ", input(view).getText());

        input(view).setText("\n\n  - one\n  - two  \n\n");
        press(view, KeyCode.ENTER);

        assertEquals("  - one\n  - two", sends.last().markdown());
    }

    @Test
    @DisplayName("while onSend's stage runs the input is disabled and says Sending ...; once it completes, also on the"
            + " host's own thread, the input is empty and enabled again")
    void sendingThenSent() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "Hello");
        press(view, KeyCode.ENTER);
        relayOut(view);

        assertTrue(input(view).isDisabled(), "the input takes text while it sends");
        assertEquals("Hello", input(view).getText());
        assertEquals("Sending ...", status(view));

        press(view, KeyCode.ENTER);
        assertEquals(1, sends.size(), "sent again while sending");

        sends.last().stage().complete("on the server");
        settle(view);

        assertFalse(input(view).isDisabled(), "the input stays disabled after sending");
        assertEquals("", input(view).getText());
        assertNull(status(view), "a line under the input after sending");
    }

    @Test
    @DisplayName("a failed stage keeps the text in the input and says Not sent with the stage's reason, until the"
            + " reader changes the text; the text can then be sent again")
    void failedKeepsTheText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "A long text");
        press(view, KeyCode.ENTER);
        sends.last().stage().completeExceptionally(new IllegalStateException("the text is larger than 64 KiB"));
        settle(view);

        assertFalse(input(view).isDisabled());
        assertEquals("A long text", input(view).getText());
        assertEquals("Not sent: the text is larger than 64 KiB", status(view));

        type(view, ", shortened");

        assertNull(status(view), "the reason outlives a change of the text");

        press(view, KeyCode.ENTER);

        assertEquals(2, sends.size());
        assertSame(room, sends.last().room());
        assertEquals("A long text, shortened", sends.last().markdown());
        assertEquals("Sending ...", status(view));
    }

    @Test
    @DisplayName("each room keeps its own draft, in Text or Code: another room opens with what the reader wrote there,"
            + " and Enter sends a room's draft to that room only")
    void draftPerRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "For Anna");
        host.model.setOpenRoom(ben);
        relayOut(view);

        assertEquals("", input(view).getText(), "Anna's draft in Ben's room");

        codeMode(view).fire();
        type(view, "int ben;");
        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals("For Anna", input(view).getText());
        assertFalse(codeMode(view).isSelected(), "Ben's Code in Anna's room");

        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);
        host.model.setOpenRoom(ben);
        relayOut(view);

        assertEquals("int ben;", input(view).getText());
        assertTrue(codeMode(view).isSelected(), "Ben's draft lost its Code");
        assertEquals(1, sends.size());
        assertSame(anna, sends.get(0).room());
        assertEquals("For Anna", sends.get(0).markdown());
    }

    @Test
    @DisplayName("a text sent in one room stays with it: another room opens while it is sent, with its own input on;"
            + " a failure or a success comes back to the room it was sent in, never to the room open then")
    void sendingStaysInItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "Failing");
        press(view, KeyCode.ENTER);
        host.model.setOpenRoom(ben);
        relayOut(view);

        assertFalse(input(view).isDisabled(), "Ben's input off while Anna's text is sent");
        assertNull(status(view), "Anna's Sending in Ben's room");

        type(view, "Ben's draft");
        sends.last().stage().completeExceptionally(new IllegalStateException("too large"));
        settle(view);

        assertEquals("Ben's draft", input(view).getText());
        assertNull(status(view), "Anna's failure in Ben's room");

        press(view, KeyCode.ENTER);

        assertSame(ben, sends.last().room());
        assertEquals("Ben's draft", sends.last().markdown());

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals("Failing", input(view).getText());
        assertEquals("Not sent: too large", status(view));
        assertFalse(input(view).isDisabled(), "Ben's Sending in Anna's room");

        sends.last().stage().complete(null);
        settle(view);

        assertEquals("Failing", input(view).getText(), "Ben's success cleared Anna's text");
        assertEquals("Not sent: too large", status(view));

        host.model.setOpenRoom(ben);
        relayOut(view);

        assertEquals("", input(view).getText(), "Ben's sent text stayed");
        assertNull(status(view));
    }

    @Test
    @DisplayName("on Code the text lies on the code blocks' background, on Text on the field's")
    void codeBackground() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Region code = new Region();
        code.setStyle("-fx-background-color: -fx-code-background-color;");
        Region field = new Region();
        field.setStyle("-fx-background-color: -fx-field-color;");
        ((Pane) view.getScene().getRoot()).getChildren().addAll(code, field);

        codeMode(view).fire();
        relayOut(view);

        assertEquals(fill(code), fill((Region) input(view).lookup(".content")), "not on the code background");

        textMode(view).fire();
        relayOut(view);

        assertEquals(fill(field), fill((Region) input(view).lookup(".content")), "not on the field's background");
    }

    /** The colour of a region's first background layer. */
    private static Paint fill(Region region) {
        return region.getBackground().getFills().getFirst().getFill();
    }

    @Test
    @DisplayName("the reason of a stage that failed through another stage is the first cause's message, else the name"
            + " of its exception; a handler that throws counts as a failed stage")
    void reasons() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "Hello");
        press(view, KeyCode.ENTER);
        sends.last().stage().completeExceptionally(new CompletionException(new IOException("connection reset")));
        settle(view);

        assertEquals("Not sent: connection reset", status(view));

        press(view, KeyCode.ENTER);
        sends.last().stage().completeExceptionally(new TimeoutException());
        settle(view);

        assertEquals("Not sent: TimeoutException", status(view));

        view.setOnSend((room, markdown) -> {
            throw new IllegalArgumentException("no such room");
        });
        press(view, KeyCode.ENTER);
        relayOut(view);

        assertFalse(input(view).isDisabled());
        assertEquals("Hello", input(view).getText());
        assertEquals("Not sent: no such room", status(view));
    }

    @Test
    @DisplayName("the send button sends as Enter does; it is off while the input is blank and while the view has no"
            + " onSend, and without onSend Enter sends nothing and keeps the text")
    void sendButton() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        type(view, "Hello");
        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals("Hello", input(view).getText());
        assertNull(status(view));
        assertTrue(sendButton(view).isDisabled(), "the send button is on without onSend");

        Sends sends = new Sends(view);

        assertFalse(sendButton(view).isDisabled(), "the send button is off with a text and onSend");

        sendButton(view).fire();

        assertEquals("Hello", sends.last().markdown());

        sends.last().stage().complete(null);
        settle(view);

        assertTrue(sendButton(view).isDisabled(), "the send button is on for an empty input");

        type(view, " \n ");

        assertTrue(sendButton(view).isDisabled(), "the send button is on for a blank input");
    }

    @Test
    @DisplayName("in Code the input sends one fenced block in the chosen language, Java first; once it is sent the"
            + " switch is back on Text, and the language stays chosen")
    void codeIsSentAsAFencedBlock() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        assertTrue(textMode(view).isSelected(), "the input starts in Code");
        assertNull(shownNode(view, ".chat-language"), "a language to choose for a text");
        String textFont = input(view).getFont().getFamily();

        codeMode(view).fire();
        relayOut(view);

        assertTrue(codeMode(view).isSelected());
        assertFalse(textMode(view).isSelected());
        assertEquals("Java", language(view).getValue());
        assertNotEquals(textFont, input(view).getFont().getFamily(), "code is written in the font of text");

        codeMode(view).fire();

        assertTrue(codeMode(view).isSelected(), "a click on the chosen side leaves the switch without a side");

        type(view, "    int x = 1;");
        pressShifted(view, KeyCode.ENTER);
        type(view, "    int y = 2;\n");
        press(view, KeyCode.ENTER);

        assertEquals("```java\n    int x = 1;\n    int y = 2;\n```", sends.last().markdown());
        assertTrue(codeMode(view).isSelected(), "the switch left Code before the text was sent");

        sends.last().stage().complete(null);
        settle(view);

        assertTrue(textMode(view).isSelected(), "the switch stays on Code after sending code");
        assertNull(shownNode(view, ".chat-language"));
        assertEquals(textFont, input(view).getFont().getFamily());

        codeMode(view).fire();
        relayOut(view);
        language(view).setValue("SQL");
        type(view, "SELECT 1");
        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);
        codeMode(view).fire();
        relayOut(view);

        assertEquals("```sql\nSELECT 1\n```", sends.get(1).markdown());
        assertEquals("SQL", language(view).getValue(), "the language chosen last is not kept");
    }

    @Test
    @DisplayName("the view offers every language a MarkdownView colours, Java first, each once")
    void everyLanguageOfTheMarkdownView() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Map<String, CodeLexer> coloured = new MarkdownView().getCodeLanguages();

        List<String> offered = view.getCodeLanguages();

        assertEquals("Java", offered.getFirst());
        Set<CodeLexer> lexers = Collections.newSetFromMap(new IdentityHashMap<>());
        for (String name : offered) {
            CodeLexer lexer = coloured.get(name.toLowerCase(Locale.ROOT));
            assertNotNull(lexer, () -> name + " is not a language of the Markdown view");
            lexers.add(lexer);
        }
        Set<CodeLexer> all = Collections.newSetFromMap(new IdentityHashMap<>());
        all.addAll(coloured.values());
        assertEquals(all, lexers, "a language of the Markdown view is not offered");
        assertEquals(offered.size(), Set.copyOf(offered).size(), "a language is offered twice: " + offered);
        codeMode(view).fire();
        relayOut(view);
        assertEquals(offered, language(view).getItems());
    }

    @Test
    @DisplayName("a host shortens the languages or adds its own: the choice follows at once, the first is chosen when"
            + " the chosen one is gone, and an empty list sends code without a language")
    void hostChangesTheLanguages() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        codeMode(view).fire();
        relayOut(view);
        language(view).setValue("Bash");

        view.getCodeLanguages().setAll("SQL", "Bash");

        assertEquals(List.of("SQL", "Bash"), language(view).getItems());
        assertEquals("Bash", language(view).getValue());

        view.getCodeLanguages().setAll("Kotlin", "SQL");

        assertEquals("Kotlin", language(view).getValue());

        type(view, "val x = 1");
        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);

        assertEquals("```kotlin\nval x = 1\n```", sends.last().markdown());

        view.getCodeLanguages().clear();
        codeMode(view).fire();
        relayOut(view);
        type(view, "x");
        press(view, KeyCode.ENTER);

        assertEquals("```\nx\n```", sends.last().markdown());
    }

    @Test
    @DisplayName("code that holds backticks of its own goes in a fence longer than any run of them, so that it stays"
            + " one block")
    void codeWithFences() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        codeMode(view).fire();
        relayOut(view);
        language(view).setValue("Markdown");

        type(view, "Some `code`:\n```java\nint x;\n```");
        press(view, KeyCode.ENTER);

        assertEquals("````markdown\nSome `code`:\n```java\nint x;\n```\n````", sends.last().markdown());
    }

    @Test
    @DisplayName("a send brings the list back to the newest message, so that the reader sees their own message at"
            + " the bottom when it arrives, also after scrolling up")
    void sendShowsTheNewest() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 200; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        wheel(cards(view).getFirst(), 2000);
        relayOut(view);
        assertFalse(cardTexts(view).contains("Message 199"), () -> "not scrolled up: " + cardTexts(view));

        type(view, "Mine");
        press(view, KeyCode.ENTER);
        host.write(room, host.me, "Mine");
        sends.last().stage().complete(null);
        settle(view);

        Region newest = cards(view).getLast();
        assertEquals("Mine", cardText(newest));
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, sceneBounds(newest).getMaxY(), 1.0);
    }

    @Test
    @DisplayName("the input's texts come from the model's texts, with the room's title and the language, and follow"
            + " every change at once")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        ChatTexts texts = host.model.getTexts();

        assertEquals("Text", textMode(view).getText());
        assertEquals("Code", codeMode(view).getText());
        assertEquals("Write to Anna", input(view).getPromptText());
        assertEquals("\u21B5 sends, Shift+\u21B5 makes a new line", hint(view));
        assertEquals("Send", sendButton(view).getTooltip().getText());
        assertEquals("Send", sendButton(view).getAccessibleText());
        assertFalse(sendButton(view).isFocusTraversable(), "the send button is in the tab order");

        codeMode(view).fire();
        relayOut(view);

        assertEquals("Write Java code for Anna", input(view).getPromptText());
        assertEquals("Language of the code", language(view).getTooltip().getText());
        assertEquals("Language of the code", language(view).getAccessibleText());

        language(view).setValue("SQL");
        room.setTitle("Anna K.");

        assertEquals("Write SQL code for Anna K.", input(view).getPromptText());

        texts.setTextModeText("Texte");
        texts.setCodeModeText("Kode");
        texts.setCodePromptText("{1} für {0}");
        texts.setTextPromptText("An {0}");
        texts.setSendHintText("{0} sendet, {1} macht eine neue Zeile");
        texts.setSendText("Senden");
        texts.setCodeLanguageText("Sprache");

        assertEquals("Texte", textMode(view).getText());
        assertEquals("Kode", codeMode(view).getText());
        assertEquals("SQL für Anna K.", input(view).getPromptText());
        assertEquals("\u21B5 sendet, Shift+\u21B5 macht eine neue Zeile", hint(view), "the keys not filled in");
        assertEquals("Senden", sendButton(view).getTooltip().getText());
        assertEquals("Senden", sendButton(view).getAccessibleText());
        assertEquals("Sprache", language(view).getTooltip().getText());
        assertEquals("Sprache", language(view).getAccessibleText());

        textMode(view).fire();
        type(view, "Hallo");
        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals("An Anna K.", input(view).getPromptText());
        assertEquals("Sending ...", status(view));

        texts.setSendingText("Wird gesendet ...");

        assertEquals("Wird gesendet ...", status(view));

        sends.last().stage().completeExceptionally(new IllegalStateException("zu lang"));
        settle(view);
        texts.setNotSentText("Nicht gesendet: {0}");

        assertEquals("Nicht gesendet: zu lang", status(view));
    }

    @Test
    @DisplayName("in a chat of 580 px the tools row cuts off no text in any mode: the hint gives way first, the switch"
            + " keeps its words, and the send button, the paperclip and the smiley stay whole")
    void toolsRowInANarrowChat() {
        ChatView view = toolsAt(580);

        for (ToggleButton mode : modes(view)) {
            mode.setSelected(true);
            relayOut(view);

            assertNothingCutOff(view, mode.getText());
            for (ToggleButton side : modes(view)) {
                assertNotEquals(ContentDisplay.GRAPHIC_ONLY, side.getContentDisplay(),
                        () -> side.getText() + " lost its word in " + mode.getText());
            }
        }
    }

    @Test
    @DisplayName("in a chat narrower still the switch shows its icons only, each mode's text as its tooltip and its"
            + " accessible text, and nothing in the row is cut off; wider again it shows its words")
    void toolsRowInAVeryNarrowChat() {
        ChatView view = toolsAt(400);
        ToggleButton secret = ChatViewSecretInputTest.secretMode(view);

        for (ToggleButton mode : modes(view)) {
            mode.setSelected(true);
            relayOut(view);

            assertNothingCutOff(view, mode.getText());
            for (ToggleButton side : modes(view)) {
                if (side.getContentDisplay() == ContentDisplay.GRAPHIC_ONLY) {
                    assertEquals(side.getText(), side.getTooltip().getText());
                }
                assertEquals(side.getText(), side.getAccessibleText());
            }
        }
        assertEquals(ContentDisplay.GRAPHIC_ONLY, secret.getContentDisplay(), "Secret, the widest mode, keeps words");

        ((Region) view.getScene().getRoot()).resize(800, 600);
        relayOut(view);

        assertNothingCutOff(view, "Secret at 800 px");
        for (ToggleButton side : modes(view)) {
            assertNotEquals(ContentDisplay.GRAPHIC_ONLY, side.getContentDisplay(), side.getText());
            assertNull(side.getTooltip(), "a tooltip that repeats the word");
        }
        assertEquals("\u21B5 sends, Shift+\u21B5 makes a new line", hint(view));
    }

    // --- The host's side -------------------------------------------------------------------------------------------

    /** One call of {@code onSend}: the room, the Markdown text and the stage the test completes or fails. */
    record Send(ChatRoom room, String markdown, CompletableFuture<Object> stage) {
    }

    /** The view's send handler, which records its calls and answers each with a stage the test completes. */
    static final class Sends {

        private final List<Send> calls = new ArrayList<>();

        Sends(ChatView view) {
            view.setOnSend((room, markdown) -> {
                Send send = new Send(room, markdown, new CompletableFuture<>());
                calls.add(send);
                return send.stage();
            });
        }

        int size() {
            return calls.size();
        }

        Send get(int index) {
            return calls.get(index);
        }

        Send last() {
            return calls.isEmpty() ? fail("nothing sent") : calls.getLast();
        }
    }

    // --- What the view shows and the reader does ---------------------------------------------------------------------

    /**
     * A view of a direct room with every handler of the input set, the paperclip's too, laid out at a width, as the
     * chat beside an open list of conversations.
     */
    private static ChatView toolsAt(double width) {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles(), width, 600);
        new Sends(view);
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);
        return view;
    }

    /** The switch's buttons <i>Text</i>, <i>Code</i> and <i>Secret</i>. */
    private static List<ToggleButton> modes(ChatView view) {
        return List.of(textMode(view), codeMode(view), ChatViewSecretInputTest.secretMode(view));
    }

    /**
     * Asserts that no text of the tools row is cut off, the hint either whole or hidden, and that the send button, the
     * paperclip and the smiley lie whole in the row.
     */
    private static void assertNothingCutOff(ChatView view, String mode) {
        Region tools = (Region) shownNode(view, ".chat-input-tools");
        List<String> cut = new ArrayList<>();
        for (javafx.scene.Node node : tools.lookupAll("*")) {
            if (node instanceof Labeled labeled && ChatTestHost.shown(node, tools) && labeled.isTextTruncated()) {
                cut.add(labeled.getText() + " (" + labeled.getStyleClass() + ")");
            }
        }
        assertEquals(List.of(), cut, () -> "cut off in " + mode + " at " + tools.getWidth() + " px");
        for (String selector : List.of(".chat-send", ".chat-attach", ".chat-emoji")) {
            Region button = (Region) shownNode(tools, selector);
            assertNotNull(button, () -> selector + " in " + mode);
            assertEquals(button.prefWidth(-1), button.getWidth(), 0.5, () -> selector + " shrunk in " + mode);
            assertTrue(sceneBounds(button).getMaxX() <= sceneBounds(tools).getMaxX() + 0.5,
                    () -> selector + " beyond the row in " + mode);
            assertTrue(sceneBounds(button).getMaxX() <= view.getScene().getRoot().getLayoutBounds().getMaxX(),
                    () -> selector + " beyond the chat in " + mode);
        }
    }

    /** The input's text area. */
    static TextArea input(ChatView view) {
        TextArea area = (TextArea) shownNode(view, ".chat-input-text");
        return area != null ? area : fail("no input shown");
    }

    /** The line under the input, <i>Sending ...</i> or why a text was not sent; null while there is none. */
    static String status(ChatView view) {
        Label status = (Label) shownNode(view, ".chat-input-status");
        return status == null ? null : status.getText();
    }

    /** The hint beside the switch that tells the keys. */
    static String hint(ChatView view) {
        Label hint = (Label) shownNode(view, ".chat-input-hint");
        return hint != null ? hint.getText() : fail("no hint shown");
    }

    /** The input's send button. */
    static Button sendButton(ChatView view) {
        Button send = (Button) shownNode(view, ".chat-send");
        return send != null ? send : fail("no send button shown");
    }

    /** The switch's button <i>Text</i>. */
    static ToggleButton textMode(ChatView view) {
        ToggleButton mode = (ToggleButton) shownNode(view, ".chat-mode-text");
        return mode != null ? mode : fail("no Text shown");
    }

    /** The switch's button <i>Code</i>. */
    static ToggleButton codeMode(ChatView view) {
        ToggleButton mode = (ToggleButton) shownNode(view, ".chat-mode-code");
        return mode != null ? mode : fail("no Code shown");
    }

    /** The choice of the code's language, shown while the switch is on <i>Code</i>. */
    @SuppressWarnings("unchecked")
    static ComboBox<String> language(ChatView view) {
        ComboBox<String> language = (ComboBox<String>) shownNode(view, ".chat-language");
        return language != null ? language : fail("no language shown");
    }

    /** Writes the text at the end of the input, the caret after it. */
    static void type(ChatView view, String text) {
        TextArea area = input(view);
        area.appendText(text);
        area.positionCaret(area.getLength());
    }

    /** Presses the key in the input, as the scene hands it to the focus owner. */
    static void press(ChatView view, KeyCode key) {
        Event.fireEvent(input(view), new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }

    /** Presses the key with Shift in the input. */
    static void pressShifted(ChatView view, KeyCode key) {
        Event.fireEvent(input(view), new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, true, false, false, false));
    }
}
