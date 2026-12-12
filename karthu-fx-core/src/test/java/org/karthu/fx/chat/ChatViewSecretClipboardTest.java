package org.karthu.fx.chat;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.input.DataFormat;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewSecretsTest.secretCards;

/**
 * Copying a secret in the chat view through its public interface, driven by a small test host in a themed scene that is
 * never shown, with a clipboard and a clock the test holds: the value with the marks that keep it out of the clipboard
 * histories, the countdown on the copy button, and the clearing after the view's time, and when the window of the copy
 * is hidden, only while the clipboard still holds the value.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSecretClipboardTest {

    private static final String PASSWORD = "correct horse battery staple";
    private static final byte[] FOUR_ZEROS = {0, 0, 0, 0};

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the copy button puts the value on the clipboard as plain text, with the marks that keep it out of"
            + " the clipboard histories of Windows and KDE, each as the bytes of a heap buffer")
    void copyWithMarks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock.on(view);

        copyButton(secretCards(view).getFirst()).fire();

        assertEquals(1, clipboard.puts.size());
        Map<String, Object> put = byId(clipboard.puts.getFirst());
        assertEquals(PASSWORD, put.get("text/plain"));
        assertEquals(Map.of("text/plain", PASSWORD, "ExcludeClipboardContentFromMonitorProcessing", "bytes",
                "CanIncludeInClipboardHistory", "bytes", "CanUploadToCloudClipboard", "bytes",
                "x-kde-passwordManagerHint", "bytes"), shapes(put));
        assertArrayEquals(FOUR_ZEROS, bytes(put.get("ExcludeClipboardContentFromMonitorProcessing")));
        assertArrayEquals(FOUR_ZEROS, bytes(put.get("CanIncludeInClipboardHistory")));
        assertArrayEquals(FOUR_ZEROS, bytes(put.get("CanUploadToCloudClipboard")));
        assertArrayEquals("secret".getBytes(StandardCharsets.US_ASCII), bytes(put.get("x-kde-passwordManagerHint")));
    }

    @Test
    @DisplayName("the copy button shows a check mark and counts the seconds down until the clipboard is cleared after"
            + " the view's time, 30 s unless set, then its clipboard icon again")
    void countdownAndClearing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Button copy = copyButton(secretCards(view).getFirst());
        assertEquals("CLIPBOARD", icon(copy));
        assertNull(copy.getText());
        assertEquals("Copy secret", copy.getAccessibleText());
        assertEquals("Copy secret", copy.getTooltip().getText());

        copy.fire();

        assertEquals("CHECK2", icon(copy));
        assertEquals("Cleared in 30 s", copy.getText());
        clock.advanceSeconds(5);
        assertEquals("Cleared in 25 s", copy.getText());
        clock.advanceSeconds(24.9);
        assertEquals("Cleared in 1 s", copy.getText());
        assertEquals(PASSWORD, clipboard.getString(), "cleared before the time");
        assertEquals(0, clipboard.clears);

        clock.advanceSeconds(0.1);

        assertEquals(0, clipboard.content().size(), "the clipboard keeps the secret");
        assertEquals(1, clipboard.clears);
        assertEquals("CLIPBOARD", icon(copy));
        assertNull(copy.getText());
        assertEquals(0, clock.waiting(), "a timer stays");

        view.setSecretClipboardTime(Duration.ofSeconds(10));
        copy.fire();
        assertEquals("Cleared in 10 s", copy.getText());
        clock.advanceSeconds(10);
        assertNull(clipboard.getString());
        assertEquals(2, clipboard.clears);
    }

    @Test
    @DisplayName("after the time the clipboard stays as it is when something else was copied meanwhile")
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
        clock.advanceSeconds(12);
        clipboard.copyElsewhere("an address");
        clock.advanceSeconds(18);

        assertEquals("an address", clipboard.getString());
        assertEquals(0, clipboard.clears);
        assertEquals("CLIPBOARD", icon(copy));
    }

    @Test
    @DisplayName("a second copy restarts the countdown with the full time; a copy of another secret ends the first's")
    void secondCopyRestarts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.secret(room, host.anna, "Bank", "4711-0815");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Button wlan = copyButton(secretCards(view).get(0));
        Button bank = copyButton(secretCards(view).get(1));

        wlan.fire();
        clock.advanceSeconds(20);
        wlan.fire();
        assertEquals("Cleared in 30 s", wlan.getText());
        clock.advanceSeconds(29);
        assertEquals("Cleared in 1 s", wlan.getText());
        assertEquals(PASSWORD, clipboard.getString(), "cleared by the first copy's time");

        bank.fire();

        assertNull(wlan.getText(), "the first copy still counts");
        assertEquals("CLIPBOARD", icon(wlan));
        assertEquals("Cleared in 30 s", bank.getText());
        assertEquals("4711-0815", clipboard.getString());
        clock.advanceSeconds(30);
        assertNull(clipboard.getString());
        assertEquals(1, clipboard.clears);
    }

    @Test
    @DisplayName("hiding the view's window clears the clipboard while it holds the secret, and leaves what was copied"
            + " meanwhile")
    void windowHiddenClears() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Stage window = new Stage();
        window.setScene(view.getScene());
        Button copy = copyButton(secretCards(view).getFirst());

        copy.fire();
        window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_HIDDEN));

        assertNull(clipboard.getString());
        assertEquals(1, clipboard.clears);
        assertNull(copy.getText(), "the countdown stays");
        assertEquals(0, clock.waiting(), "a timer stays");

        copy.fire();
        clipboard.copyElsewhere("an address");
        window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_HIDDEN));
        assertEquals("an address", clipboard.getString());
        assertEquals(1, clipboard.clears);
    }

    @Test
    @DisplayName("hiding the window the secret was copied in clears the clipboard also after the view left it, as when"
            + " the window shows another page in the chat's place before it closes")
    void windowOfTheCopyClears() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Stage window = new Stage();
        Scene scene = view.getScene();
        window.setScene(scene);
        copyButton(secretCards(view).getFirst()).fire();

        scene.setRoot(new StackPane());
        assertNull(view.getScene(), "the view is still in the window");
        window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_HIDDEN));

        assertNull(clipboard.getString());
        assertEquals(1, clipboard.clears);
        assertEquals(0, clock.waiting(), "a timer stays");
    }

    @Test
    @DisplayName("a copy in another window moves the clearing there: hiding the first window then leaves the clipboard")
    void copyInAnotherWindow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock.on(view);
        Stage first = new Stage();
        first.setScene(view.getScene());
        copyButton(secretCards(view).getFirst()).fire();
        Stage second = new Stage();
        second.setScene(new Scene(new StackPane(view)));

        copyButton(secretCards(view).getFirst()).fire();
        first.fireEvent(new WindowEvent(first, WindowEvent.WINDOW_HIDDEN));

        assertEquals(PASSWORD, clipboard.getString());
        assertEquals(0, clipboard.clears);
        second.fireEvent(new WindowEvent(second, WindowEvent.WINDOW_HIDDEN));
        assertNull(clipboard.getString());
        assertEquals(1, clipboard.clears);
    }

    @Test
    @DisplayName("the context menu of a secret offers Copy secret, which copies as the button does, with its countdown;"
            + " disabled for a deleted secret")
    void copySecretInTheMenu() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.secret(room, host.me, "Old", "gone").setDeletedAt(ChatTestHost.today(10, 15));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        view.setOnDelete(message -> { });
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);
        Region card = secretCards(view).getFirst();

        ContextMenu menu = ChatViewDeletingTest.rightClick(ChatTestHost.avatar(card));
        assertEquals(List.of("Copy secret"), ChatViewDeletingTest.entries(menu));
        menu.getItems().getFirst().fire();

        assertEquals(PASSWORD, byId(clipboard.puts.getFirst()).get("text/plain"));
        assertTrue(byId(clipboard.puts.getFirst()).containsKey("x-kde-passwordManagerHint"), "without the marks");
        assertEquals("Cleared in 30 s", copyButton(card).getText());
        clock.advanceSeconds(30);
        assertNull(clipboard.getString());

        ContextMenu deleted = ChatViewDeletingTest.rightClick(
                ChatTestHost.avatar(ChatTestHost.card(view, "Deleted at 10:15")));
        assertEquals(List.of("Copy secret"), ChatViewDeletingTest.entries(deleted));
        assertTrue(deleted.getItems().getFirst().isDisable());
    }

    @Test
    @DisplayName("a revealed value's context menu holds no entry that copies text; only the secret's copy reaches the"
            + " clipboard")
    void nothingElseCopies() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock.on(view);
        Region card = secretCards(view).getFirst();
        ChatViewSecretsTest.showButton(card).fire();
        relayOut(view);

        ContextMenu menu = ChatViewDeletingTest.rightClick(ChatViewSecretsTest.value(card));

        assertEquals(List.of("Copy secret"), ChatViewDeletingTest.entries(menu));
        assertEquals(List.of(), clipboard.puts);
    }

    @Test
    @DisplayName("a value of several lines is cleared also when the clipboard gives it back with the line breaks of"
            + " Windows")
    void clearsTheValueWithOtherLineBreaks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "Token", "{\n  \"key\": \"abc\"\n}");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        TestClock clock = TestClock.on(view);

        copyButton(secretCards(view).getFirst()).fire();
        clipboard.copyElsewhere("{\r\n  \"key\": \"abc\"\r\n}");
        clock.advanceSeconds(30);

        assertNull(clipboard.getString());
        assertEquals(1, clipboard.clears);
    }

    @Test
    @DisplayName("every view puts the same formats, and a format JavaFX knows already is looked up, not created again")
    void formatsOncePerRun() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView first = laidOut(host.view());
        ChatView second = laidOut(host.view());
        TestClipboard one = TestClipboard.on(first);
        TestClipboard two = TestClipboard.on(second);
        TestClock.on(first);
        TestClock.on(second);

        copyButton(secretCards(first).getFirst()).fire();
        copyButton(secretCards(second).getFirst()).fire();

        assertEquals(List.copyOf(one.puts.getFirst().keySet()), List.copyOf(two.puts.getFirst().keySet()));
        for (DataFormat format : one.puts.getFirst().keySet()) {
            assertSame(format, DataFormat.lookupMimeType(format.getIdentifiers().iterator().next()), format::toString);
        }
        DataFormat known = new DataFormat("x-karthu-test-known-format");
        assertSame(known, SecretClipboard.format("x-karthu-test-known-format"));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The name of the icon a button shows. */
    static String icon(Button button) {
        return ((FontIcon) button.getGraphic()).getIconCode().toString();
    }

    /** The copy button of a secret's card. */
    static Button copyButton(Region card) {
        return (Button) shownNode(card, ".chat-secret-copy");
    }

    /** A clipboard content by the first identifier of each format. */
    static Map<String, Object> byId(Map<DataFormat, Object> content) {
        Map<String, Object> byId = new TreeMap<>();
        content.forEach((format, value) -> byId.put(format.getIdentifiers().iterator().next(), value));
        return byId;
    }

    /** What each format of a content holds: its text, or "bytes" for a heap buffer. */
    private static Map<String, Object> shapes(Map<String, Object> content) {
        Map<String, Object> shapes = new TreeMap<>();
        content.forEach((id, value) -> shapes.put(id, value instanceof ByteBuffer buffer && buffer.hasArray()
                ? "bytes" : value));
        return shapes;
    }

    /** The bytes a heap buffer holds from its position to its limit. */
    private static byte[] bytes(Object value) {
        assertTrue(value instanceof ByteBuffer buffer && buffer.hasArray(), () -> "no heap buffer: " + value);
        ByteBuffer buffer = ((ByteBuffer) value).duplicate();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }
}
