package org.karthu.fx.chat;

import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.chat.ChatViewSecretInputTest.SecretSends;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatViewSecretClipboardTest.copyButton;
import static org.karthu.fx.chat.ChatViewSecretClipboardTest.icon;
import static org.karthu.fx.chat.ChatViewSecretInputTest.eye;
import static org.karthu.fx.chat.ChatViewSecretInputTest.labelField;
import static org.karthu.fx.chat.ChatViewSecretInputTest.press;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;
import static org.karthu.fx.chat.ChatViewSecretInputTest.type;
import static org.karthu.fx.chat.ChatViewSecretInputTest.valueField;
import static org.karthu.fx.chat.ChatViewSecretsTest.assertHidden;
import static org.karthu.fx.chat.ChatViewSecretsTest.assertShows;
import static org.karthu.fx.chat.ChatViewSecretsTest.secretCards;
import static org.karthu.fx.chat.ChatViewSecretsTest.showButton;
import static org.karthu.fx.chat.ChatViewSecretsTest.stars;

/**
 * Concealing every secret of the chat view at once through its public call, as a host does when its window locks,
 * driven by a small test host in a themed scene that is never shown, with a clipboard and a clock the test holds: the
 * revealed values hide, the value being written masks again, and a copied secret leaves the clipboard.
 */
@ExtendWith(OnFxThread.class)
class ChatViewConcealSecretsTest {

    private static final String PASSWORD = "correct horse battery staple";
    private static final String PIN = "4711-0815";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("every revealed value of the history hides at once, as after its show time: each secret shows its "
            + "stars and Show again, and no timer of a reveal stays")
    void revealedValuesHide() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.secret(room, host.me, "Bank", PIN);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);
        for (Region card : secretCards(view)) {
            showButton(card).fire();
        }
        relayOut(view);
        assertShows(view, PASSWORD);
        assertShows(view, PIN);

        view.concealSecrets();
        relayOut(view);

        assertHidden(view, PASSWORD);
        assertHidden(view, PIN);
        for (Region card : secretCards(view)) {
            assertEquals("********", stars(card).getText());
            assertEquals("Show", showButton(card).getText());
        }
        assertEquals(0, clock.waiting(), "a timer of a reveal stays");
    }

    @Test
    @DisplayName("a secret being written whose eye is on masks again, its label and value staying in the input and the "
            + "focus where it was")
    void inputMasksAgain() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        SecretSends sends = new SecretSends(view);
        relayOut(view);
        secretMode(view).setSelected(true);
        relayOut(view);
        labelField(view).setText("WLAN");
        type(view, "pw");
        eye(view).fire();
        assertEquals("pw", valueField(view).getText(), "the eye shows the value");
        labelField(view).requestFocus();

        view.concealSecrets();

        assertEquals("\u2022\u2022", valueField(view).getText(), "masked again");
        assertFalse(eye(view).isSelected(), "the eye is off");
        assertEquals("Show the secret", eye(view).getAccessibleText());
        assertTrue(secretMode(view).isSelected(), "the input stays on Secret");
        assertEquals("WLAN", labelField(view).getText(), "the label stays");
        assertSame(labelField(view), view.getScene().getFocusOwner(), "the focus stays where it was");
        press(valueField(view), KeyCode.ENTER, false);
        assertEquals(new ChatContent.Secret("WLAN", "pw"), sends.last().secret(), "and so does the value");
    }

    @Test
    @DisplayName("a copied secret leaves the clipboard while it still holds it, as at the end of the clipboard time, "
            + "and the copy button's countdown ends with it")
    void copiedSecretLeavesTheClipboard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Button copy = copyButton(secretCards(view).getFirst());
        copy.fire();
        clock.advanceSeconds(5);
        assertEquals("Cleared in 25 s", copy.getText());

        view.concealSecrets();

        assertNull(clipboard.getString(), "the clipboard keeps the secret");
        assertEquals(1, clipboard.clears);
        assertEquals("CLIPBOARD", icon(copy), "the countdown ends");
        assertNull(copy.getText());
        assertEquals(0, clock.waiting(), "a timer of the copy stays");
        clock.advanceSeconds(30);
        assertEquals(1, clipboard.clears, "nothing is cleared later");
    }

    @Test
    @DisplayName("what was copied since stays on the clipboard, and the copy button's countdown ends all the same")
    void somethingElseCopiedStays() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Button copy = copyButton(secretCards(view).getFirst());
        copy.fire();
        clipboard.copyElsewhere("an address");

        view.concealSecrets();

        assertEquals("an address", clipboard.getString());
        assertEquals(0, clipboard.clears);
        assertEquals("CLIPBOARD", icon(copy), "the countdown ends");
        assertNull(copy.getText());
        assertEquals(0, clock.waiting());
    }

    @Test
    @DisplayName("the call is harmless when nothing is revealed or copied, also without an open room: the clipboard is "
            + "left alone, and the text being written stays")
    void harmlessWhenNothingShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        clipboard.copyElsewhere("an address");

        view.concealSecrets();

        host.model.setOpenRoom(room);
        relayOut(view);
        ChatViewInputTest.type(view, "a text");
        view.concealSecrets();
        view.concealSecrets();
        relayOut(view);

        assertEquals("a text", ChatViewInputTest.input(view).getText(), "the text being written stays");
        assertTrue(ChatViewInputTest.textMode(view).isSelected());
        assertEquals("********", stars(secretCards(view).getFirst()).getText());
        assertEquals("an address", clipboard.getString(), "the clipboard is left alone");
        assertEquals(0, clipboard.clears);
        assertEquals(List.of(), clipboard.puts);
        assertEquals(0, clock.waiting());
    }
}
