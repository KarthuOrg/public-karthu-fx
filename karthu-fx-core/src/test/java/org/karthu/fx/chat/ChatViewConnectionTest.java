package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.karthu.fx.chat.ChatViewInputTest.Sends;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.sendButton;
import static org.karthu.fx.chat.ChatViewInputTest.settle;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.type;

/**
 * The chat view's connection notices through its public interface, driven by a small test host in a themed scene that
 * is never shown: the host sets the model's connection, and the view shows a notice above the input for every state
 * but connected, with the next try and the reason, while the input keeps what was typed and waits disabled.
 */
class ChatViewConnectionTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a lost connection shows Connection lost with the next try and the reason")
    void reconnecting() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "The server does not answer."));
        relayOut(view);

        assertEquals("Connection lost. Next try at 14:32. The server does not answer.", notice(view));
    }

    @Test
    @DisplayName("a lost connection without a reason says only when it tries again")
    void reconnectingWithoutReason() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        host.model.setConnection(ChatConnection.reconnecting(today(9, 5), null));
        relayOut(view);

        assertEquals("Connection lost. Next try at 09:05.", notice(view));
    }

    @Test
    @DisplayName("connected shows no notice; the notice follows every change of the connection and goes when it is back")
    void noticeFollowsTheConnection() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        double listHeight = list(view).getHeight();

        assertNull(notice(view));

        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        relayOut(view);
        assertEquals("Connection lost. Next try at 14:32. Timeout", notice(view));
        assertTrue(list(view).getHeight() < listHeight, "the notice takes no room of its own");

        host.model.setConnection(ChatConnection.reconnecting(today(14, 40), "Timeout"));
        relayOut(view);
        assertEquals("Connection lost. Next try at 14:40. Timeout", notice(view));

        host.model.setConnection(ChatConnection.stopped("Refused"));
        relayOut(view);
        assertEquals("The messages stopped coming: Refused", notice(view));

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);
        assertNull(notice(view));
        assertEquals(listHeight, list(view).getHeight(), 0.5, "the notice keeps its room once connected");
    }

    @Test
    @DisplayName("the notice lies across the view's width between the list and the input")
    void noticeAboveTheInput() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);

        Bounds notice = sceneBounds(shownNode(view, ".chat-notice"));
        Bounds list = sceneBounds(list(view));
        Bounds input = sceneBounds(shownNode(view, ".chat-input"));
        assertEquals(list.getMaxY(), notice.getMinY(), 0.5, "the notice does not start at the list's bottom");
        assertEquals(input.getMinY(), notice.getMaxY(), 0.5, "the notice does not end at the input's top");
        assertEquals(sceneBounds(view).getWidth(), notice.getWidth(), 0.5);
    }

    @Test
    @DisplayName("while no room is open the notice shows under Choose a conversation, without an input")
    void noticeWithoutAnOpenRoom() {
        ChatTestHost host = new ChatTestHost();
        host.model.setMe(null);
        ChatView view = laidOut(host.view());

        host.model.setConnection(ChatConnection.waitingForConfirmation());
        relayOut(view);

        assertEquals("This device waits for the admin's confirmation.", notice(view));
        assertEquals("Choose a conversation", shownText(view, ".chat-no-room"));
        assertNull(shownNode(view, ".chat-input"));
    }

    @Test
    @DisplayName("the notices' texts come from ChatTexts, with the time and the reason filled in, and change at once")
    void textsReplaced() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();

        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Zeitüberschreitung"));
        texts.setReconnectingText("Verbindung verloren ({1}), nächster Versuch um {0}.");
        relayOut(view);
        assertEquals("Verbindung verloren (Zeitüberschreitung), nächster Versuch um 14:32.", notice(view));

        texts.setNotConnectedText("Nicht verbunden.");
        host.model.setConnection(ChatConnection.notConnected());
        assertEquals("Nicht verbunden.", notice(view));

        host.model.setConnection(ChatConnection.waitingForConfirmation());
        texts.setWaitingForConfirmationText("Dieses Gerät wartet auf die Bestätigung des Admins.");
        assertEquals("Dieses Gerät wartet auf die Bestätigung des Admins.", notice(view));

        host.model.setConnection(ChatConnection.stopped("Anmeldung abgelehnt"));
        texts.setStoppedText("Es kommen keine Nachrichten mehr: {0}");
        assertEquals("Es kommen keine Nachrichten mehr: Anmeldung abgelehnt", notice(view));
    }

    @Test
    @DisplayName("a connection back while a text is sent leaves the input off until the stage completes; one lost"
            + " meanwhile keeps it off after a failed stage, with the text and the reason")
    void sendingMeetsTheConnection() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        type(view, "First");
        press(view, KeyCode.ENTER);
        host.model.setConnection(ChatConnection.notConnected());
        host.model.setConnection(ChatConnection.connected());
        assertTrue(input(view).isDisabled(), "the input takes text while it sends");
        sends.last().stage().complete(null);
        settle(view);
        assertFalse(input(view).isDisabled(), "the input stays off after the send");
        assertEquals("", input(view).getText());

        type(view, "Second");
        press(view, KeyCode.ENTER);
        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        sends.last().stage().completeExceptionally(new IllegalStateException("no connection"));
        settle(view);
        assertTrue(input(view).isDisabled(), "the input takes text without a connection");
        assertEquals("Second", input(view).getText());
        assertEquals("Not sent: no connection", status(view));

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);
        assertFalse(input(view).isDisabled(), "the input stays off once connected");
        assertEquals("Second", input(view).getText());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notices")
    @DisplayName("not connected, waiting for the confirmation and stopped show their notices, stopped with the reason")
    void otherStates(ChatConnection connection, String expected) {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());

        host.model.setConnection(connection);
        relayOut(view);

        assertEquals(expected, notice(view));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notConnected")
    @DisplayName("in every state but connected the input stays with its text and is disabled, Enter sends nothing;"
            + " once connected again it is enabled with the text still there, and Enter sends it")
    void inputWaitsForTheConnection(ChatConnection connection) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        type(view, "See you at **eight**");

        host.model.setConnection(connection);
        relayOut(view);

        assertTrue(input(view).isDisabled(), "the input takes text without a connection");
        assertEquals("See you at **eight**", input(view).getText());
        assertTrue(sendButton(view).isDisabled(), "the send button is on without a connection");
        press(view, KeyCode.ENTER);
        assertEquals(0, sends.size(), "sent without a connection");

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);

        assertFalse(input(view).isDisabled(), "the input stays off once connected");
        assertFalse(sendButton(view).isDisabled(), "the send button stays off once connected");
        assertEquals("See you at **eight**", input(view).getText());
        press(view, KeyCode.ENTER);
        assertEquals(1, sends.size());
        assertSame(room, sends.last().room());
        assertEquals("See you at **eight**", sends.last().markdown());
    }

    static Stream<ChatConnection> notConnected() {
        return Stream.of(ChatConnection.reconnecting(today(14, 32), "Timeout"), ChatConnection.notConnected(),
                ChatConnection.waitingForConfirmation(), ChatConnection.stopped("Refused"));
    }

    static Stream<Arguments> notices() {
        return Stream.of(
                Arguments.of(ChatConnection.notConnected(), "Not connected."),
                Arguments.of(ChatConnection.waitingForConfirmation(),
                        "This device waits for the admin's confirmation."),
                Arguments.of(ChatConnection.stopped("The server refused the login of this device."),
                        "The messages stopped coming: The server refused the login of this device."));
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The text of the connection notice the view shows, null while it shows none. */
    static String notice(ChatView view) {
        Label notice = (Label) shownNode(view, ".chat-notice");
        return notice == null ? null : notice.getText();
    }

    /** The list of the messages. */
    static Region list(ChatView view) {
        Region list = (Region) shownNode(view, ".chat-messages");
        return list != null ? list : fail("no list shown");
    }
}
