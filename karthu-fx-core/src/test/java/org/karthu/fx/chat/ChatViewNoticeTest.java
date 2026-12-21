package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.noted;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;

/**
 * A room's notice through the chat view's public interface, driven by a small test host in a themed scene that is
 * never shown: the host's text and actions in the place of the input, each action a button that calls the host, and
 * nothing sent into the room while it shows. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewNoticeTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room's notice takes the input's place with its text and a button per action, each calling the"
            + " host; when the host clears it, the input comes back with the room's draft")
    void noticeInPlaceOfTheInput() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna, host.ben);
        host.write(room, host.anna, "Welcome!");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ((TextArea) view.lookup(".chat-input-text")).setText("A draft");
        List<String> calls = new ArrayList<>();

        room.setNotice(new ChatNotice("Anna invites you to this room.", List.of(
                new ChatAction.Run("Accept", () -> noted(calls, "accept")),
                new ChatAction.Run("Decline", () -> noted(calls, "decline")))));
        relayOut(view);

        assertFalse(inputShown(view), "the input beside the notice");
        Region notice = notice(view);
        assertEquals("Anna invites you to this room.", ((Label) notice.lookup(".chat-room-notice-text")).getText());
        assertEquals(List.of("Accept", "Decline"), actions(view));
        assertTrue(sceneBounds(notice).getMinY() >= sceneBounds(view.lookup(".chat-messages")).getMaxY() - 0.5,
                "the notice not below the messages");
        assertEquals(sceneBounds(view).getMaxY(), sceneBounds(notice).getMaxY(), 0.5, "not at the input's place");

        action(view, "Decline").fire();
        action(view, "Accept").fire();
        assertEquals(List.of("decline", "accept"), calls);

        room.setNotice(new ChatNotice("You left this room."));
        relayOut(view);
        assertEquals("You left this room.", ((Label) notice(view).lookup(".chat-room-notice-text")).getText());
        assertEquals(List.of(), actions(view));

        room.setNotice(null);
        relayOut(view);
        assertNull(shownNode(view, ".chat-room-notice"), "the notice stays");
        assertTrue(inputShown(view), "the input does not come back");
        assertEquals("A draft", ((TextArea) view.lookup(".chat-input-text")).getText());
    }

    @Test
    @DisplayName("the notice belongs to its room: another room shows its input or its own notice, a notice set while"
            + " the room is closed shows when it opens, and the tab Files hides it as it hides the input")
    void noticeOfItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom invited = host.group("Birthday", host.anna);
        ChatRoom left = host.group("Climbing", host.ben);
        ChatRoom anna = host.direct(host.anna);
        invited.setNotice(new ChatNotice("Anna invites you.", List.of(new ChatAction.Run("Accept", () -> null))));
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.view());

        assertTrue(inputShown(view), "no input in a room without a notice");
        assertNull(shownNode(view, ".chat-room-notice"), "a notice in a room without one");

        left.setNotice(new ChatNotice("You left this room."));
        host.model.setOpenRoom(left);
        relayOut(view);
        assertEquals("You left this room.", ((Label) notice(view).lookup(".chat-room-notice-text")).getText());
        assertFalse(inputShown(view), "the input beside the notice");

        host.model.setOpenRoom(invited);
        relayOut(view);
        assertEquals(List.of("Accept"), actions(view));

        ((ToggleButton) view.lookup(".chat-tab-files")).fire();
        relayOut(view);
        assertNull(shownNode(view, ".chat-room-notice"), "the notice on the tab Files");
        assertFalse(inputShown(view), "the input on the tab Files");
        ((ToggleButton) view.lookup(".chat-tab-chat")).fire();
        relayOut(view);
        assertEquals(List.of("Accept"), actions(view));

        host.model.setOpenRoom(anna);
        relayOut(view);
        assertTrue(inputShown(view), "no input in a room without a notice");
        assertNull(shownNode(view, ".chat-room-notice"), "another room's notice");
    }

    @Test
    @DisplayName("while the open room shows a notice nothing is sent into it: a drop of files is refused and Share a"
            + " file is disabled, and both work again once the notice is gone")
    void nothingSentBesideANotice() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna);
        room.setNotice(new ChatNotice("You were removed from this room."));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.writeString(temp.resolve("plan.txt"), "plan");

        assertFalse(view.fileAttaching().dragOver(List.of(plan)), "a drag is accepted");
        assertFalse(view.fileAttaching().drop(List.of(plan)), "a drop is taken");
        assertTrue(view.lookup(".chat-files-share").isDisabled(), "Share a file is enabled");
        assertEquals(List.of(), host.sentFiles);

        room.setNotice(null);
        relayOut(view);
        assertFalse(view.lookup(".chat-files-share").isDisabled(), "Share a file stays disabled");
        assertTrue(view.fileAttaching().drop(List.of(plan)), "the drop is not taken");
        relayOut(view);
        assertEquals(List.of("plan.txt"), attachedNames(view));
    }

    @Test
    @DisplayName("the notice's buttons are disabled while the connection is not there")
    void actionsNeedTheConnection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna);
        room.setNotice(new ChatNotice("Anna invites you.", List.of(new ChatAction.Run("Accept", () -> null))));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        host.model.setConnection(ChatConnection.notConnected());
        assertTrue(action(view, "Accept").isDisabled(), "Accept without the connection");

        host.model.setConnection(ChatConnection.connected());
        assertFalse(action(view, "Accept").isDisabled(), "Accept stays disabled");
    }

    @Test
    @DisplayName("while the stage of a notice's action runs, every button of the notice waits, also when the host"
            + " changes the notice, so a second click calls the host no more; they come back once the stage completes,"
            + " on any thread, normally or failed")
    void buttonsWaitForTheStage() throws InterruptedException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna);
        List<String> calls = new ArrayList<>();
        List<CompletableFuture<Void>> stages = new ArrayList<>();
        Supplier<CompletionStage<?>> accept = () -> {
            calls.add("accept");
            CompletableFuture<Void> stage = new CompletableFuture<>();
            stages.add(stage);
            return stage;
        };
        Supplier<CompletionStage<?>> decline = () -> {
            calls.add("decline");
            return null;
        };
        room.setNotice(new ChatNotice("Anna invites you.", List.of(new ChatAction.Run("Accept", accept),
                new ChatAction.Run("Decline", decline))));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        action(view, "Accept").fire();
        action(view, "Accept").fire();
        action(view, "Decline").fire();
        assertEquals(List.of("accept"), calls);
        assertTrue(action(view, "Accept").isDisabled() && action(view, "Decline").isDisabled(), "a button is ready");

        room.setNotice(new ChatNotice("Anna invites you. The invitation expires today.", List.of(
                new ChatAction.Run("Accept", accept), new ChatAction.Run("Decline", decline))));
        relayOut(view);
        assertTrue(action(view, "Accept").isDisabled() && action(view, "Decline").isDisabled(),
                "a button of the changed notice is ready");

        Thread backend = new Thread(() -> stages.getFirst().completeExceptionally(new IllegalStateException("No")));
        backend.start();
        backend.join();
        fxEvents();
        assertFalse(action(view, "Accept").isDisabled() || action(view, "Decline").isDisabled(),
                "a button still waits after the stage failed");

        action(view, "Decline").fire();
        assertEquals(List.of("accept", "decline"), calls);
        assertFalse(action(view, "Accept").isDisabled(), "a stage that is none still runs");
        action(view, "Accept").fire();
        stages.getLast().complete(null);
        assertFalse(action(view, "Decline").isDisabled(), "a button still waits after the stage completed");
    }

    @Test
    @DisplayName("an action that throws hands its exception on, and the notice's buttons do not wait for it")
    void throwingAction() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna);
        room.setNotice(new ChatNotice("Anna invites you.", List.of(new ChatAction.Run("Accept", () -> {
            throw new IllegalStateException("the backend is gone");
        }))));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> action(view, "Accept").fire());
        assertEquals("the backend is gone", thrown.getMessage());
        assertFalse(action(view, "Accept").isDisabled(), "the button waits for an action that threw");
    }

    @Test
    @DisplayName("Enter and the send button send nothing while the open room shows a notice")
    void noSendBesideANotice() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Birthday", host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        List<String> sent = new ArrayList<>();
        view.setOnSend((into, markdown) -> {
            sent.add(markdown);
            return CompletableFuture.completedFuture(null);
        });
        TextArea input = (TextArea) view.lookup(".chat-input-text");
        input.setText("Thanks for the invitation");

        room.setNotice(new ChatNotice("Anna invites you."));
        Event.fireEvent(input, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
        ((Button) view.lookup(".chat-send")).fire();
        assertEquals(List.of(), sent);
        assertEquals("Thanks for the invitation", input.getText());

        room.setNotice(null);
        ((Button) view.lookup(".chat-send")).fire();
        assertEquals(List.of("Thanks for the invitation"), sent);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** Whether the view shows its input. */
    static boolean inputShown(ChatView view) {
        Node input = view.lookup(".chat-input");
        return shown(input, view) && input.isManaged();
    }

    /** The notice the view shows. */
    static Region notice(ChatView view) {
        Node notice = shownNode(view, ".chat-room-notice");
        assertTrue(notice != null && notice.isManaged(), "no notice shown");
        return (Region) notice;
    }

    /** The texts of the notice's buttons, from left to right. */
    static List<String> actions(ChatView view) {
        return notice(view).lookupAll(".chat-room-notice-action").stream()
                .filter(node -> shown(node, view))
                .map(node -> ((Button) node).getText())
                .toList();
    }

    /** The notice's button of the given text. */
    static Button action(ChatView view, String text) {
        return notice(view).lookupAll(".chat-room-notice-action").stream()
                .map(Button.class::cast)
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no action " + text + " in " + actions(view)));
    }
}
