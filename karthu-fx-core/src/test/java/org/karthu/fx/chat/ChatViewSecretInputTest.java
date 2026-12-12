package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.components.ToggleSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * Writing a secret in the chat view's input through its public interface, driven by a small test host in a themed
 * scene that is never shown: the mode <i>Secret</i> while the view's {@code onSendSecret} is set, the label and the
 * masked value, the trim switch, the keys, and the drafts per room.
 */
class ChatViewSecretInputTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("Secret shows in the mode switch only while onSendSecret is set; taking the handler away goes back to"
            + " Text")
    void secretOnlyWithTheHandler() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        assertNull(shownNode(view, ".chat-mode-secret"), "Secret without a handler");

        SecretSends sends = new SecretSends(view);
        relayOut(view);
        ToggleButton secret = secretMode(view);
        assertEquals("Secret", secret.getText());
        secret.setSelected(true);
        relayOut(view);
        assertTrue(ChatViewInputTest.textMode(view).getParent().isVisible());
        assertNull(shownNode(view, ".chat-input-text"), "the text area beside the secret's fields");
        valueField(view);

        view.setOnSendSecret(null);
        relayOut(view);

        assertNull(shownNode(view, ".chat-mode-secret"));
        assertTrue(ChatViewInputTest.textMode(view).isSelected(), "the input stays on Secret");
        ChatViewInputTest.input(view);
        assertEquals(0, sends.size());
    }

    @Test
    @DisplayName("Enter in the value hands the open room, the label and the value to onSendSecret; the label keeps no"
            + " line break, a pasted one of any kind becomes a space, and loses the spaces at its ends")
    void sendsLabelAndValue() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        SecretSends sends = new SecretSends(view);
        relayOut(view);
        secretMode(view).setSelected(true);
        relayOut(view);

        labelField(view).setText(" WLAN\nZuhause\r\n2\u2028Gast\u2029Netz\u0085a\u000Bb\fc\rd ");
        type(view, "correct horse");
        press(valueField(view), KeyCode.ENTER, false);

        assertEquals(1, sends.size());
        assertSame(room, sends.last().room());
        assertEquals("WLAN Zuhause 2 Gast Netz a b c d", sends.last().secret().label());
        assertEquals("correct horse", sends.last().secret().value());
        assertEquals(" WLAN Zuhause 2 Gast Netz a b c d ", labelField(view).getText(),
                "the label as typed until it is sent");
    }

    @Test
    @DisplayName("the value shows a dot for each character and keeps its lines; the caret and the selection change the"
            + " value where they are, and a character of two UTF-16 units goes whole")
    void dotsForTheValue() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        TextArea field = valueField(view);

        type(view, "ab\ncd");
        assertEquals("\u2022\u2022\n\u2022\u2022", field.getText());

        field.selectRange(1, 4);
        field.replaceSelection("X");
        assertEquals("\u2022\u2022\u2022", field.getText());
        field.positionCaret(1);
        field.deletePreviousChar();
        type(view, "\uD83D\uDE00");
        assertEquals("\u2022\u2022\u2022\u2022", field.getText(), "a dot for each of the emoji's two units");
        field.deletePreviousChar();
        assertEquals("\u2022\u2022", field.getText(), "half of the emoji deleted");

        press(field, KeyCode.ENTER, false);

        assertEquals("Xd", sends.last().secret().value());
    }

    @Test
    @DisplayName("a value goes as pasted, masked or shown alike: CR and CR LF become a line break, NEL, LS and PS stay"
            + " characters, VT and FF go, as a text area keeps them")
    void valueAsPastedMaskedOrShown() {
        String pasted = "a\rb\r\nc\u0085d\u2028e\u2029f\u000Bg\fh";
        String kept = "a\nb\nc\u0085d\u2028e\u2029fgh";
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        TextArea field = valueField(view);

        type(view, pasted);
        assertEquals("\u2022\n\u2022\n" + "\u2022".repeat(9), field.getText(), "masked");
        eye(view).fire();
        assertEquals(kept, field.getText(), "the masked value, shown");
        type(view, pasted);
        assertEquals(kept + kept, field.getText(), "shown");

        press(field, KeyCode.ENTER, false);
        assertEquals(kept + kept, sends.last().secret().value());
    }

    @Test
    @DisplayName("the eye shows the value's plain text for editing and hides it again, the caret kept; the value"
            + " follows what is typed in either")
    void eyeShowsThePlainText() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        TextArea field = valueField(view);
        ToggleButton eye = eye(view);
        type(view, "pass");
        assertEquals("Show the secret", eye.getAccessibleText());

        eye.fire();

        assertEquals("pass", field.getText());
        assertEquals("Hide the secret", eye.getAccessibleText());
        assertEquals(4, field.getCaretPosition());
        field.insertText(4, "word");
        field.positionCaret(8);

        eye.fire();

        assertEquals("\u2022".repeat(8), field.getText());
        assertEquals(8, field.getCaretPosition());
        press(field, KeyCode.ENTER, false);
        assertEquals("password", sends.last().secret().value());
    }

    @Test
    @DisplayName("cut and copy, by their keys and by their calls, masked and shown, end in the field's own, which put"
            + " nothing on a clipboard and keep the value")
    void cutAndCopyDoNothing() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        SecretField field = (SecretField) valueField(view);
        type(view, "secret");

        for (String shown : List.of("\u2022".repeat(6), "secret")) {
            field.selectAll();
            int refused = field.refusals();

            shortcut(field, KeyCode.C);
            shortcut(field, KeyCode.INSERT);
            press(field, KeyCode.COPY, false);
            field.copy();
            shortcut(field, KeyCode.X);
            press(field, KeyCode.CUT, false);
            field.cut();

            assertEquals(refused + 7, field.refusals(), () -> "a cut or a copy went past the field's own: " + shown);
            assertEquals(shown, field.getText());
            assertEquals(shown, field.getSelectedText(), "the selection lost");
            eye(view).fire();
        }

        press(field, KeyCode.ENTER, false);
        assertEquals("secret", sends.last().secret().value());
    }

    @Test
    @DisplayName("undo and redo do nothing while the value is masked, and the field has no context menu")
    void noUndoAndNoMenu() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        TextArea field = valueField(view);
        type(view, "secret");

        type(view, "!");
        shortcut(field, KeyCode.Z);
        assertEquals("\u2022".repeat(7), field.getText(), "undone while masked");
        shortcut(field, KeyCode.Y);
        assertEquals("\u2022".repeat(7), field.getText(), "redone while masked");
        boolean[] menu = {false};
        field.addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED, event -> menu[0] = true);
        Event.fireEvent(field, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 1, 1, 1, 1, false,
                null));
        assertFalse(menu[0], "a context menu requested");

        press(field, KeyCode.ENTER, false);
        assertEquals("secret!", sends.last().secret().value());
    }

    @Test
    @DisplayName("the trim switch is off for each new secret: off the value goes as typed, on it loses the whitespace"
            + " and line breaks at its start and its end")
    void trimSwitch() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        ToggleSwitch trim = trim(view);
        assertFalse(trim.isSelected());
        assertEquals("Trim spaces", trim.getAccessibleText());

        type(view, " \tpass word \n");
        press(valueField(view), KeyCode.ENTER, false);
        assertEquals(" \tpass word \n", sends.last().secret().value());
        sends.last().stage().complete(null);
        settle(view);

        secretMode(view).setSelected(true);
        assertFalse(trim(view).isSelected(), "on for the next secret");
        trim(view).setSelected(true);
        type(view, "\n  pass word\t\n");
        press(valueField(view), KeyCode.ENTER, false);

        assertEquals("pass word", sends.last().secret().value());
    }

    @Test
    @DisplayName("an empty value sends nothing, also with a label, or of whitespace only with the trim switch on; the"
            + " send button is off meanwhile")
    void emptyValueSendsNothing() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);

        press(valueField(view), KeyCode.ENTER, false);
        labelField(view).setText("WLAN");
        press(labelField(view), KeyCode.ENTER, false);
        assertTrue(ChatViewInputTest.sendButton(view).isDisabled());
        type(view, " \n ");
        assertFalse(ChatViewInputTest.sendButton(view).isDisabled(), "whitespace not sent as typed");
        trim(view).setSelected(true);
        assertTrue(ChatViewInputTest.sendButton(view).isDisabled());
        press(valueField(view), KeyCode.ENTER, false);
        ChatViewInputTest.sendButton(view).fire();

        assertEquals(0, sends.size());
    }

    @Test
    @DisplayName("Enter sends from the label and from the value, Shift+Enter makes a new line in the value and nothing"
            + " in the label")
    void keys() {
        ChatView view = secretInput();
        SecretSends sends = new SecretSends(view);
        TextArea field = valueField(view);

        type(view, "first");
        press(field, KeyCode.ENTER, true);
        type(view, "second");
        press(labelField(view), KeyCode.ENTER, true);

        assertEquals("\u2022".repeat(5) + "\n" + "\u2022".repeat(6), field.getText());
        assertEquals("", labelField(view).getText());
        assertEquals(0, sends.size());

        press(labelField(view), KeyCode.ENTER, false);

        assertEquals("first\nsecond", sends.last().secret().value());
    }

    @Test
    @DisplayName("each room keeps its secret's draft in memory, mode, label, value and switch, and shows it masked"
            + " again; a failed send keeps it with the reason, a sent secret clears it and the input goes back to Text,"
            + " the text kept")
    void drafts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.view());
        SecretSends sends = new SecretSends(view);
        relayOut(view);
        ChatViewInputTest.type(view, "a text");
        secretMode(view).setSelected(true);
        relayOut(view);
        labelField(view).setText("WLAN");
        type(view, "pw");
        trim(view).setSelected(true);
        eye(view).fire();

        host.model.setOpenRoom(ben);
        relayOut(view);

        assertTrue(ChatViewInputTest.textMode(view).isSelected(), "Ben's input not on Text");
        assertEquals("", ChatViewInputTest.input(view).getText());

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertTrue(secretMode(view).isSelected());
        assertEquals("WLAN", labelField(view).getText());
        assertEquals("\u2022\u2022", valueField(view).getText(), "shown again");
        assertFalse(eye(view).isSelected());
        assertTrue(trim(view).isSelected());

        press(valueField(view), KeyCode.ENTER, false);
        sends.last().stage().completeExceptionally(new IllegalStateException("no connection"));
        settle(view);

        assertEquals("Not sent: no connection", ChatViewInputTest.status(view));
        assertEquals("WLAN", labelField(view).getText());
        assertEquals("\u2022\u2022", valueField(view).getText());
        assertTrue(trim(view).isSelected());

        press(valueField(view), KeyCode.ENTER, false);
        host.model.setOpenRoom(ben);
        sends.last().stage().complete(null);
        settle(view);
        host.model.setOpenRoom(anna);
        relayOut(view);

        assertTrue(ChatViewInputTest.textMode(view).isSelected(), "not back on Text");
        assertEquals("a text", ChatViewInputTest.input(view).getText());
        secretMode(view).setSelected(true);
        assertEquals("", labelField(view).getText());
        assertEquals("", valueField(view).getText());
        assertFalse(trim(view).isSelected());
        assertEquals(new ChatContent.Secret("WLAN", "pw"), sends.last().secret());
    }

    // --- The host's side -------------------------------------------------------------------------------------------

    /** One call of {@code onSendSecret}: the room, the secret and the stage the test completes or fails. */
    record SecretSend(ChatRoom room, ChatContent.Secret secret, CompletableFuture<Object> stage) {
    }

    /** The view's handler of secrets, which records its calls and answers each with a stage the test completes. */
    static final class SecretSends {

        private final List<SecretSend> calls = new ArrayList<>();

        SecretSends(ChatView view) {
            view.setOnSendSecret((room, secret) -> {
                SecretSend send = new SecretSend(room, secret, new CompletableFuture<>());
                calls.add(send);
                return send.stage();
            });
        }

        int size() {
            return calls.size();
        }

        SecretSend last() {
            return calls.isEmpty() ? fail("nothing sent") : calls.getLast();
        }
    }

    // --- What the view shows and the reader does ---------------------------------------------------------------------

    /** The switch's button <i>Secret</i>. */
    static ToggleButton secretMode(ChatView view) {
        ToggleButton mode = (ToggleButton) shownNode(view, ".chat-mode-secret");
        return mode != null ? mode : fail("no Secret shown");
    }

    /** The field of the secret's label. */
    static TextField labelField(ChatView view) {
        TextField field = (TextField) shownNode(view, ".chat-secret-label");
        return field != null ? field : fail("no label field shown");
    }

    /** The masked field of the secret's value. */
    static TextArea valueField(ChatView view) {
        TextArea field = (TextArea) shownNode(view, ".chat-secret-field");
        return field != null ? field : fail("no value field shown");
    }

    /** A view of a direct room with onSendSecret set elsewhere, its input on <i>Secret</i>. */
    private static ChatView secretInput() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);
        secretMode(view).setSelected(true);
        relayOut(view);
        return view;
    }

    /** The eye beside the value. */
    static ToggleButton eye(ChatView view) {
        ToggleButton eye = (ToggleButton) shownNode(view, ".chat-secret-eye");
        return eye != null ? eye : fail("no eye shown");
    }

    /** The trim switch. */
    static ToggleSwitch trim(ChatView view) {
        ToggleSwitch trim = (ToggleSwitch) shownNode(view, ".chat-secret-trim .toggle-switch");
        return trim != null ? trim : fail("no trim switch shown");
    }

    /** Writes the text at the end of the secret's value, the caret after it. */
    static void type(ChatView view, String text) {
        TextArea field = valueField(view);
        field.end();
        field.replaceSelection(text);
    }

    /** Presses the key, with Shift or without, in a field, as the scene hands it to the focus owner. */
    static void press(javafx.scene.Node field, KeyCode key, boolean shift) {
        Event.fireEvent(field, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, shift, false, false, false));
    }

    /** Presses the key with the shortcut key, Ctrl where the tests run, in a field. */
    private static void shortcut(javafx.scene.Node field, KeyCode key) {
        Event.fireEvent(field, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, true, false, false));
    }
}
