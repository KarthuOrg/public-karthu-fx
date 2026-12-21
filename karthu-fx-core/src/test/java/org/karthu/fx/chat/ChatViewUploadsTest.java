package org.karthu.fx.chat;

import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.SearchInput;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewFilesTabTest.assertIcon;
import static org.karthu.fx.chat.ChatViewLinesTest.rows;
import static org.karthu.fx.chat.ChatTestHost.wheel;
import static org.karthu.fx.chat.ChatViewFilesTest.text;

/**
 * The files the reader sends, the room's uploads, through the chat view's public interface, driven by a small test
 * host in a themed scene that is never shown: each upload as the reader's own card among the messages at the time it
 * was dropped, with the line and the actions of its transfer's state, and the handlers they call, and a sent file at
 * its upload's place. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewUploadsTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a file the reader sends shows as their own card among the messages at the time they dropped it,"
            + " after the messages sent at or before it and before the first sent after it, with its name and its"
            + " place in the queue")
    void uploadAtItsTime() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Send me the plan", today(9, 0));
        host.write(room, host.me, "Here it comes", today(10, 0));
        host.write(room, host.anna, "Thanks", today(10, 1));
        host.upload(room, "Projektplan-v3.pdf", 18_000_000, new ChatTransfer.Waiting(2), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals(List.of("Send me the plan", "Here it comes", "Projektplan-v3.pdf", "Thanks"), rows(view));
        assertEquals("Waiting, place 2", text(upload, ".chat-file-info"));
        assertTrue(upload.getPseudoClassStates().contains(PseudoClass.getPseudoClass("own")), "not the reader's own");
        Node bubble = shownNode(upload, ".chat-bubble");
        Node avatar = shownNode(upload, ".chat-avatar");
        assertEquals(sceneBounds(view).getMaxX() - 16, sceneBounds(avatar).getMaxX(), 1, "the avatar not on the right");
        assertEquals(sceneBounds(avatar).getMinX() - 10, sceneBounds(bubble).getMaxX(), 1, "not beside the avatar");
    }

    @Test
    @DisplayName("waiting in the queue: Waiting, place 2, no bar, Cancel hands the host's file to onCancel")
    void waiting() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Projektplan-v3.pdf", 18_000_000, new ChatTransfer.Waiting(2));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals("Waiting, place 2", text(upload, ".chat-file-info"));
        assertNull(bar(upload), "a bar while waiting");
        assertEquals(List.of("Cancel"), actions(upload));

        button(upload, ".chat-file-cancel").fire();

        assertEquals(List.of(file), host.cancelled);
        assertSame(file, host.cancelled.getFirst());
    }

    @Test
    @DisplayName("moving: a bar, the size done of the whole, the speed and the time left, with Cancel")
    void moving() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Projektplan-v3.pdf", 18_000_000,
                new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals("4.2 MB of 18 MB, 2.5 MB/s, 6 s left", decimalPoint(text(upload, ".chat-file-info")));
        assertEquals(4.2 / 18, bar(upload).getProgress(), 1e-9);
        assertEquals(List.of("Cancel"), actions(upload));

        file.setTransfer(new ChatTransfer.Moving(9_000_000, 18_000_000, 2_400_000, null));
        relayOut(view);

        assertEquals("9 MB of 18 MB, 2.4 MB/s", decimalPoint(text(upload, ".chat-file-info")));
        assertEquals(0.5, bar(upload).getProgress(), 1e-9);
        button(upload, ".chat-file-cancel").fire();
        assertEquals(List.of(file), host.cancelled);
    }

    @Test
    @DisplayName("waiting for the connection: the bar kept, the next try, the reason in the tooltip, with Cancel")
    void waitingForConnection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Projektplan-v3.pdf", 18_000_000, new ChatTransfer.WaitingForConnection(
                today(14, 32), "The server does not answer.", 4_500_000, 18_000_000));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals("Waiting for the connection, next try at 14:32", text(upload, ".chat-file-info"));
        assertEquals("The server does not answer.", info(upload).getTooltip().getText());
        assertEquals(0.25, bar(upload).getProgress(), 1e-9);
        assertEquals(List.of("Cancel"), actions(upload));
        button(upload, ".chat-file-cancel").fire();
        assertEquals(List.of(file), host.cancelled);

        file.setTransfer(new ChatTransfer.WaitingForConnection(today(14, 40), null, 4_500_000, 18_000_000));
        relayOut(view);
        assertEquals("Waiting for the connection, next try at 14:40", text(upload, ".chat-file-info"));
        assertNull(info(upload).getTooltip(), "a tooltip without a reason");
    }

    @Test
    @DisplayName("done: the size and the type, no bar and no action, until the host takes the upload away")
    void done() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Projektplan-v3.pdf", 18_000_000, new ChatTransfer.Done());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals("18 MB, application/pdf", text(upload, ".chat-file-info"));
        assertNull(bar(upload));
        assertEquals(List.of(), actions(upload));

        room.getUploads().remove(file);
        relayOut(view);

        assertEquals(List.of(), uploads(view));
    }

    @Test
    @DisplayName("cancelled: Not sent: cancelled. Nobody sees the file., with the close button, which hands the host's"
            + " file to onDismiss")
    void cancelled() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Projektplan-v3.pdf", 18_000_000, new ChatTransfer.Cancelled());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Projektplan-v3.pdf");

        assertEquals("Not sent: cancelled. Nobody sees the file.", text(upload, ".chat-file-info"));
        assertNull(bar(upload));
        assertEquals(List.of(), actions(upload));
        assertTrue(upload.getPseudoClassStates().contains(PseudoClass.getPseudoClass("not-sent")));

        button(upload, ".chat-file-dismiss").fire();

        assertEquals(List.of(file), host.dismissed);
        assertEquals(List.of(), host.cancelled);
    }

    @Test
    @DisplayName("failed: Not sent: and the host's reason, with Try again for onRetry and the close button for"
            + " onDismiss")
    void failed() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Backup-2026.zip", 1_400_000_000L,
                new ChatTransfer.Failed("Your storage is full: 49.9 GB of 50 GB used."));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region upload = upload(view, "Backup-2026.zip");

        assertEquals("Not sent: Your storage is full: 49.9 GB of 50 GB used.", text(upload, ".chat-file-info"));
        assertEquals(List.of("Try again"), actions(upload));
        assertTrue(upload.getPseudoClassStates().contains(PseudoClass.getPseudoClass("not-sent")));

        button(upload, ".chat-file-retry").fire();
        assertEquals(List.of(file), host.retried);

        button(upload, ".chat-file-dismiss").fire();
        assertEquals(List.of(file), host.dismissed);

        file.setTransfer(new ChatTransfer.Waiting(1));
        relayOut(view);
        assertEquals("Waiting, place 1", text(upload, ".chat-file-info"));
        assertFalse(upload.getPseudoClassStates().contains(PseudoClass.getPseudoClass("not-sent")));
        assertNull(button(upload, ".chat-file-dismiss"), "a close button on a file that waits");
    }

    @Test
    @DisplayName("without its handler an action does not show; it shows once the host sets the handler")
    void actionsNeedTheirHandlers() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.upload(room, "Waits.pdf", 1_000, new ChatTransfer.Waiting(1));
        host.upload(room, "Failed.pdf", 1_000, new ChatTransfer.Failed("Refused"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of(), actions(upload(view, "Waits.pdf")));
        assertEquals(List.of(), actions(upload(view, "Failed.pdf")));
        assertNull(button(upload(view, "Failed.pdf"), ".chat-file-dismiss"));

        view.setOnCancel(host.cancelled::add);
        view.setOnRetry(host.retried::add);
        view.setOnDismiss(host.dismissed::add);
        relayOut(view);

        assertEquals(List.of("Cancel"), actions(upload(view, "Waits.pdf")));
        assertEquals(List.of("Try again"), actions(upload(view, "Failed.pdf")));
        assertNotNull(button(upload(view, "Failed.pdf"), ".chat-file-dismiss"));
    }

    @Test
    @DisplayName("without the connection Cancel and the close button stay on, Try again is off until it is back")
    void actionsWithoutTheConnection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile waiting = host.upload(room, "Waits.pdf", 1_000, new ChatTransfer.WaitingForConnection(
                today(14, 32), "Timeout", 0, 1_000));
        ChatFile failed = host.upload(room, "Failed.pdf", 1_000, new ChatTransfer.Failed("Refused"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        relayOut(view);

        Button cancel = button(upload(view, "Waits.pdf"), ".chat-file-cancel");
        Button retry = button(upload(view, "Failed.pdf"), ".chat-file-retry");
        Button dismiss = button(upload(view, "Failed.pdf"), ".chat-file-dismiss");
        assertFalse(cancel.isDisabled(), "Cancel is off without the connection");
        assertFalse(dismiss.isDisabled(), "the close button is off without the connection");
        assertTrue(retry.isDisabled(), "Try again is on without the connection");
        cancel.fire();
        dismiss.fire();
        assertEquals(List.of(waiting), host.cancelled);
        assertEquals(List.of(failed), host.dismissed);

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);

        assertFalse(retry.isDisabled(), "Try again stays off once connected");
        retry.fire();
        assertEquals(List.of(failed), host.retried);
    }

    @Test
    @DisplayName("the cards follow the room's uploads: a new one shows last, one taken away goes, the order is the"
            + " room's, and another room shows its own")
    void cardsFollowTheUploads() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.write(room, host.anna, "Hello");
        ChatFile first = host.upload(room, "First.pdf", 1_000, new ChatTransfer.Moving(10, 1_000, 100, null));
        host.upload(other, "For Ben.pdf", 1_000, new ChatTransfer.Waiting(1));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        ChatFile second = host.upload(room, "Second.pdf", 2_000, new ChatTransfer.Waiting(1));
        host.upload(room, "Third.pdf", 3_000, new ChatTransfer.Waiting(2));
        relayOut(view);
        assertEquals(List.of("First.pdf", "Second.pdf", "Third.pdf"), names(view));

        room.getUploads().remove(first);
        second.setTransfer(new ChatTransfer.Moving(500, 2_000, 1_000, Duration.ofSeconds(2)));
        relayOut(view);
        assertEquals(List.of("Second.pdf", "Third.pdf"), names(view));
        assertEquals("500 B of 2 KB, 1 KB/s, 2 s left", text(upload(view, "Second.pdf"), ".chat-file-info"));

        host.model.setOpenRoom(other);
        relayOut(view);
        assertEquals(List.of("For Ben.pdf"), names(view));

        host.model.setOpenRoom(null);
        relayOut(view);
        assertEquals(List.of(), names(view));
    }

    @Test
    @DisplayName("the uploads are rows of the conversation's list and scroll with the messages: the room opens with"
            + " the last upload at the bottom, and scrolled up the first one follows the last message sent before it")
    void uploadsScrollWithTheMessages() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.write(room, host.anna, "Send me all the photos");
        for (int i = 1; i <= 20; i++) {
            host.upload(room, "Photo-" + i + ".jpg", 4_800_000, new ChatTransfer.Waiting(i));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region list = (Region) shownNode(view, ".chat-messages");

        assertNull(view.lookup(".chat-uploads"), "the uploads have a box of their own");
        Region last = upload(view, "Photo-20.jpg");
        assertTrue(inList(last), "the last upload not in the list");
        assertEquals(sceneBounds(list).getMaxY(), sceneBounds(last).getMaxY(), 16, "the last upload not at the bottom");
        assertFalse(cardTexts(view).contains("Send me all the photos"), "the messages in sight below the uploads");

        for (int step = 0; step < 40 && !cardTexts(view).contains("Send me all the photos"); step++) {
            wheel(cards(view).getFirst(), 400);
            settle(view);
        }

        Region message = card(view, "Send me all the photos");
        Region first = upload(view, "Photo-1.jpg");
        assertTrue(inList(first), "the first upload not in the list");
        double gap = sceneBounds(first).getMinY() - sceneBounds(message).getMaxY();
        assertTrue(gap >= -0.5 && gap < 24, "the first upload does not follow the last message: " + gap);
    }

    @Test
    @DisplayName("a room without messages shows its uploads in the list, below the row that tells it is the start of"
            + " the conversation")
    void uploadsOfAnEmptyRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.upload(room, "Plan.pdf", 1_000, new ChatTransfer.Waiting(1));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        Region upload = upload(view, "Plan.pdf");
        assertTrue(inList(upload), "the upload not in the list");
        Node start = shownNode(view, ".chat-older");
        assertNotNull(start, "no row about the start");
        assertEquals("This is the start of the conversation", text((Region) start, ".chat-older-text"));
        assertTrue(sceneBounds(upload).getMinY() >= sceneBounds(start).getMaxY() - 0.5, "the upload above the row");
    }

    @Test
    @DisplayName("an upload has no context menu: a right click on it and the menu key on its row offer no entry of a"
            + " message, neither Copy text nor Delete")
    void noMessageMenuOnAnUpload() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "Hi Anna");
        host.upload(room, "Plan.pdf", 1_000, new ChatTransfer.Failed("Refused"));
        host.model.setOpenRoom(room);
        ChatView view = host.viewSendingFiles();
        view.setOnDelete(message -> { });
        laidOut(view);
        Region upload = upload(view, "Plan.pdf");
        assertTrue(inList(upload), "the upload not in the list");
        ContextMenu menu = rightClick(card(view, "Hi Anna"));
        assertEquals(List.of("Copy text", "", "Delete"), entries(menu), "the message's menu");

        assertEquals(List.of(), entries(rightClick(upload)), "a message's entries on the upload");

        rightClick(card(view, "Hi Anna"));
        Node list = view.lookup(".chat-messages");
        list.requestFocus();
        press(list, KeyCode.END);
        press(list, KeyCode.CONTEXT_MENU);
        assertEquals(List.of(), entries(menu), "a message's entries on the upload's row");
    }

    @Test
    @DisplayName("a message sent after the drop goes below the uploads, as one row added, at the bottom while the"
            + " reader saw the newest row there")
    void messageAfterTheDropGoesBelowTheUploads() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 1; i <= 12; i++) {
            host.write(room, host.anna, "Message " + i);
        }
        host.upload(room, "Plan.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0));
        host.upload(room, "Budget.pdf", 1_000, new ChatTransfer.Waiting(2), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region list = (Region) shownNode(view, ".chat-messages");
        List<String> changes = changes(view);

        host.write(room, host.anna, "Got it?", today(10, 1));
        settle(view);

        assertEquals(List.of("-0+1 at 14"), changes, "not one row added after the uploads");
        assertEquals(List.of("Plan.pdf", "Budget.pdf"), names(view));
        Region arrived = card(view, "Got it?");
        assertTrue(sceneBounds(arrived).getMinY() >= sceneBounds(upload(view, "Budget.pdf")).getMaxY() - 0.5,
                "the message above the uploads");
        assertEquals(sceneBounds(list).getMaxY(), sceneBounds(arrived).getMaxY(), 16,
                "the newest message not at the bottom");
    }

    @Test
    @DisplayName("rows of the same time stand after the messages sent at that time: the lines first, then the arriving"
            + " files, then the uploads, each in its list's order")
    void rowsOfTheSameTime() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        Instant time = today(9, 0);
        host.write(room, host.anna, "Morning", time);
        host.write(room, host.ben, "Later", today(9, 30));
        host.upload(room, "First.pdf", 1_000, new ChatTransfer.Waiting(1), time);
        host.upload(room, "Second.pdf", 1_000, new ChatTransfer.Waiting(2), time);
        host.arriving(room, host.anna, 3_000_000, 0, time);
        host.arriving(room, host.ben, 18_000_000, 0, time);
        room.getLines().addAll(new ChatLine(time, "Ben joined"), new ChatLine(time, "Carl joined"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles(), ChatTestHost.WIDTH, 1_200);

        assertEquals(List.of("Morning", "— Ben joined —", "— Carl joined —", "Sends a file of 3 MB",
                "Sends a file of 18 MB", "First.pdf", "Second.pdf", "Later"), rows(view));
    }

    @Test
    @DisplayName("unlike a line, an upload or an arriving file older than the oldest loaded message does not wait for"
            + " older messages: it stands first, and among the older messages at its time once they are put in front")
    void olderThanTheLoadedMessages() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        host.write(room, host.anna, "Today's news", today(10, 0));
        room.setHasOlder(true);
        room.getLines().add(new ChatLine(today(8, 0), "Anna joined"));
        host.upload(room, "Plan.pdf", 1_000, new ChatTransfer.Waiting(1), today(8, 20));
        host.arriving(room, host.anna, 3_000_000, 0, today(8, 40));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(List.of("Plan.pdf", "Sends a file of 3 MB", "Today's news"), rows(view));

        room.getMessages().addAll(0, List.of(
                new ChatMessage(-1, host.me, today(8, 10), ChatTestHost.text("Welcome")),
                new ChatMessage(0, host.anna, today(8, 30), ChatTestHost.text("Hello all"))));
        relayOut(view);

        assertEquals(List.of("Welcome", "Plan.pdf", "Hello all", "Sends a file of 3 MB", "Today's news"), rows(view));
    }

    @Test
    @DisplayName("after the reader sends attached files the list shows the newest row again, the new uploads at its"
            + " bottom, also when the reader had scrolled up; a message sent afterwards goes below them, and the list"
            + " follows")
    void sendingFilesShowsTheUploads() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 1; i <= 30; i++) {
            host.write(room, host.anna, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = host.view();
        view.setOnSendFiles((to, paths) -> paths.forEach(path -> host.upload(to, path.getFileName().toString(),
                1_000, new ChatTransfer.Waiting(1))));
        view.fileAttaching().setChooser((title, owner) -> List.of(Path.of("Plan.pdf")));
        laidOut(view);
        Region list = (Region) shownNode(view, ".chat-messages");
        for (int step = 0; step < 10; step++) {
            wheel(cards(view).getFirst(), 400);
            settle(view);
        }
        assertFalse(cardTexts(view).contains("Message 30"), "the newest message still in sight");

        ((Button) view.lookup(".chat-attach")).fire();
        settle(view);
        ChatViewInputTest.press(view, KeyCode.ENTER);
        settle(view);

        Region upload = upload(view, "Plan.pdf");
        assertEquals(sceneBounds(list).getMaxY(), sceneBounds(upload).getMaxY(), 16, "the upload not at the bottom");

        host.write(room, host.anna, "Thanks", today(10, 1));
        settle(view);

        Region thanks = card(view, "Thanks");
        assertEquals(sceneBounds(list).getMaxY(), sceneBounds(thanks).getMaxY(), 16, "the list does not follow");
        assertTrue(sceneBounds(upload(view, "Plan.pdf")).getMaxY() <= sceneBounds(thanks).getMinY() + 0.5,
                "the upload not above the message sent after it");
    }

    // --- A sent file keeps its place ---------------------------------------------------------------------------------

    @Test
    @DisplayName("once its message arrives with the upload's file, a file the reader sent stands where its upload"
            + " stood, also when others wrote meanwhile")
    void sentFileKeepsItsPlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Send me the plan", today(9, 0));
        ChatFile plan = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(1), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.write(room, host.anna, "Take your time", today(10, 5));
        host.write(room, host.anna, "Still there?", today(10, 40));
        settle(view);

        host.sent(room, plan, today(11, 0));
        settle(view);

        assertEquals(List.of(), names(view), "still an upload");
        assertEquals(List.of("Send me the plan", "Plan.pdf", "Take your time", "Still there?"), rows(view));
    }

    @Test
    @DisplayName("the upload's card turning into its message's card at its place does not move the list, also while"
            + " the card reaches over the list's top and older messages come in front in the same turn")
    void turningIntoTheMessageMovesNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int minute = 0; minute < 30; minute++) {
            host.write(room, host.anna, "Message " + minute, today(9, minute));
        }
        ChatFile plan = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(1),
                today(9, 14).plusSeconds(30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region list = (Region) shownNode(view, ".chat-messages");
        for (int step = 0; step < 20 && uploads(view).isEmpty(); step++) {
            wheel(cards(view).getFirst(), 200);
            settle(view);
        }
        double listTop = sceneBounds(list).getMinY();
        wheel(cards(view).getFirst(), listTop - sceneBounds(upload(view, "Plan.pdf")).getMinY() - 20);
        settle(view);
        double top = sceneBounds(upload(view, "Plan.pdf")).getMinY();
        assertTrue(top < listTop - 0.5 && sceneBounds(upload(view, "Plan.pdf")).getMaxY() > listTop + 0.5,
                "the upload does not reach over the list's top");
        double below = sceneBounds(card(view, "Message 15")).getMinY();

        host.sent(room, plan, today(10, 0));
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me),
                List.of("Older 1", "Older 2", "Older 3", "Older 4", "Older 5", "Older 6", "Older 7", "Older 8")));
        settle(view);

        assertEquals(List.of(), names(view), "still an upload");
        assertEquals(top, sceneBounds(card(view, "Plan.pdf")).getMinY(), 0.5, "the sent file moved");
        assertEquals(below, sceneBounds(card(view, "Message 15")).getMinY(), 16, "the message below it moved");
    }

    @Test
    @DisplayName("with a sent file at its upload's place, the line New messages stands above what others wrote after"
            + " it, the search finds the file's name and brings it into view, and older messages put in front leave it"
            + " at its place")
    void keptPlaceWithTheLineTheSearchAndOlderMessages() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int minute = 0; minute < 20; minute++) {
            host.write(room, host.anna, "Message " + minute, today(9, minute));
        }
        ChatFile plan = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(1),
                today(9, 4).plusSeconds(30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.write(room, host.anna, "Got your file?", today(10, 0));
        host.write(room, host.anna, "Hello?", today(10, 1));
        host.sent(room, plan, today(10, 30));
        settle(view);

        room.setUnreadCount(2);
        settle(view);
        host.model.readerReturns();
        room.setUnreadCount(0);
        settle(view);
        assertEquals(sceneBounds(card(view, "Got your file?")).getMinY(),
                sceneBounds(shownNode(view, ".chat-unread-line")).getMaxY(), 0.5, "the line not above Got your file?");

        view.conversationSearch().open();
        ((SearchInput) view.lookup(".chat-search-field")).setText("plan");
        settle(view);
        assertEquals("1 of 1", ((Label) shownNode(view, ".chat-search-count")).getText());
        Region sent = card(view, "Plan.pdf");
        Bounds list = sceneBounds(shownNode(view, ".chat-messages"));
        assertTrue(sceneBounds(sent).getMinY() >= list.getMinY() - 0.5
                && sceneBounds(sent).getMaxY() <= list.getMaxY() + 0.5, "the hit not in sight");
        assertTrue(shownNode(sent, ".chat-file-name").getPseudoClassStates()
                .contains(PseudoClass.getPseudoClass("search-current")), "the file's name not marked");

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me),
                List.of("Older 1", "Older 2", "Older 3", "Older 4", "Older 5", "Older 6", "Older 7", "Older 8")));
        settle(view);
        sent = card(view, "Plan.pdf");
        assertTrue(sceneBounds(card(view, "Message 4")).getMaxY() <= sceneBounds(sent).getMinY() + 0.5,
                "the sent file not after Message 4");
        assertTrue(sceneBounds(card(view, "Message 5")).getMinY() >= sceneBounds(sent).getMaxY() - 0.5,
                "the sent file not before Message 5");
    }

    @Test
    @DisplayName("the view forgets the places of sent files when it shows another room: back in the room, a sent file"
            + " stands at its message")
    void placesForgottenInAnotherRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.write(room, host.anna, "Send me the plan", today(9, 0));
        ChatFile plan = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(1), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.write(room, host.anna, "Take your time", today(10, 5));
        host.sent(room, plan, today(11, 0));
        settle(view);
        assertEquals(List.of("Send me the plan", "Plan.pdf", "Take your time"), rows(view));

        host.model.setOpenRoom(other);
        settle(view);
        host.model.setOpenRoom(room);
        settle(view);

        assertEquals(List.of("Send me the plan", "Take your time", "Plan.pdf"), rows(view));
    }

    @Test
    @DisplayName("the view lets go of an upload the host took out once the messages change, while the room shows: a"
            + " file sent keeps its place while its message is there")
    void closedUploadLetGo() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Send me the plan", today(9, 0));
        host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Cancelled(), today(10, 0));
        ChatFile sent = host.upload(room, "Sent.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 1));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        WeakReference<ChatFile> closed = new WeakReference<>(room.getUploads().getFirst());

        room.getUploads().removeFirst();
        settle(view);
        host.write(room, host.anna, "Take your time", today(10, 5));
        host.sent(room, sent, today(11, 0));
        settle(view);
        ChatViewMembersTest.collectGarbage();

        assertNull(closed.get(), "the closed upload still held");
        assertEquals(List.of("Send me the plan", "Sent.pdf", "Take your time"), rows(view));
    }

    @Test
    @DisplayName("a message whose file is another object stands at its own place, also with the upload's name: the"
            + " view matches the file, never its name")
    void anotherFileStandsAtItsMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Send me the plan", today(9, 0));
        ChatFile plan = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(1), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.write(room, host.anna, "Take your time", today(10, 5));
        settle(view);

        room.getUploads().remove(plan);
        host.share(room, new ChatFile("Plan.pdf", 18_000_000, "application/pdf", host.me, today(11, 0)));
        settle(view);

        assertEquals(List.of("Send me the plan", "Take your time", "Plan.pdf"), rows(view));
    }

    @Test
    @DisplayName("the close button stays out of the tab order, with its tooltip and accessible text the same text;"
            + " Cancel and Try again are in it, as icon buttons with their texts as tooltip and accessible text")
    void buttonsForEveryone() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.upload(room, "Failed.pdf", 1_000, new ChatTransfer.Failed("Refused"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Button dismiss = button(upload(view, "Failed.pdf"), ".chat-file-dismiss");
        Button retry = button(upload(view, "Failed.pdf"), ".chat-file-retry");

        assertFalse(dismiss.isFocusTraversable());
        assertEquals("Close", dismiss.getTooltip().getText());
        assertEquals("Close", dismiss.getAccessibleText());
        assertTrue(retry.isFocusTraversable(), "Try again is not in the tab order");
        assertIcon(upload(view, "Failed.pdf"), ".chat-file-retry", BootstrapIcons.ARROW_CLOCKWISE, "Try again");
    }

    @Test
    @DisplayName("the transfers' texts come from ChatTexts, filled with sizes, speed, times and reasons, and change at"
            + " once")
    void textsReplaced() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Plan.pdf", 18_000_000, new ChatTransfer.Waiting(3));
        host.upload(room, "Failed.pdf", 1_000, new ChatTransfer.Failed("Speicher voll"));
        host.upload(room, "Cancelled.pdf", 1_000, new ChatTransfer.Cancelled());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        Region upload = upload(view, "Plan.pdf");

        texts.setTransferWaitingText("Wartet, Platz {0}");
        texts.setUploadFailedText("Nicht gesendet: {0}");
        texts.setUploadCancelledText("Nicht gesendet: abgebrochen.");
        texts.setCancelTransferText("Abbrechen");
        texts.setRetryTransferText("Erneut versuchen");
        texts.setDismissUploadText("Schließen");
        assertEquals("Wartet, Platz 3", text(upload, ".chat-file-info"));
        assertEquals(List.of("Abbrechen"), actions(upload));
        assertEquals("Nicht gesendet: Speicher voll", text(upload(view, "Failed.pdf"), ".chat-file-info"));
        assertEquals(List.of("Erneut versuchen"), actions(upload(view, "Failed.pdf")));
        assertEquals("Schließen", button(upload(view, "Failed.pdf"), ".chat-file-dismiss").getAccessibleText());
        assertEquals("Nicht gesendet: abgebrochen.", text(upload(view, "Cancelled.pdf"), ".chat-file-info"));

        texts.setTransferMovingText("{0} von {1}, {2}, noch {3}");
        file.setTransfer(new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(125)));
        assertEquals("4.2 MB von 18 MB, 2.5 MB/s, noch 2 min 5 s", decimalPoint(text(upload, ".chat-file-info")));
        texts.setTransferMovingWithoutTimeText("{0} von {1} ({2})");
        file.setTransfer(new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, null));
        assertEquals("4.2 MB von 18 MB (2.5 MB/s)", decimalPoint(text(upload, ".chat-file-info")));
        texts.setTransferWaitingForConnectionText("Wartet auf die Verbindung bis {0}");
        file.setTransfer(new ChatTransfer.WaitingForConnection(today(9, 5), null, 0, 18_000_000));
        assertEquals("Wartet auf die Verbindung bis 09:05", text(upload, ".chat-file-info"));
        texts.setFileDetailsText("{0} ({1})");
        file.setTransfer(null);
        assertEquals("18 MB (application/pdf)", text(upload, ".chat-file-info"));
    }

    @Test
    @DisplayName("sizes, speeds and durations are written in the units of the model's texts and follow their changes"
            + " at once")
    void units() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile file = host.upload(room, "Plan.pdf", 18_000_000,
                new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(125)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        Region upload = upload(view, "Plan.pdf");

        texts.setMegabytesText("{0} Mo");
        texts.setSpeedText("{0} par seconde");
        texts.setMinutesSecondsText("{0} min et {1} s");

        assertEquals("4.2 Mo of 18 Mo, 2.5 Mo par seconde, 2 min et 5 s left",
                decimalPoint(text(upload, ".chat-file-info")));

        texts.setBytesText("{0} octets");
        texts.setKilobytesText("{0} Ko");
        texts.setGigabytesText("{0} Go");
        texts.setSecondsText("{0} sec");
        file.setTransfer(new ChatTransfer.Moving(512, 18_000, 1_200_000_000, Duration.ofSeconds(6)));

        assertEquals("512 octets of 18 Ko, 1.2 Go par seconde, 6 sec left",
                decimalPoint(text(upload, ".chat-file-info")));

        texts.setTerabytesText("{0} To");
        texts.setPetabytesText("{0} Po");
        texts.setMinutesText("{0} mn");
        file.setTransfer(new ChatTransfer.Moving(0, 2_000_000_000_000L, 3e15, Duration.ofMinutes(2)));

        assertEquals("0 octets of 2 To, 3 Po par seconde, 2 mn left", text(upload, ".chat-file-info"));

        texts.setHoursText("{0} hr");
        file.setTransfer(new ChatTransfer.Moving(0, 1_000, 1, Duration.ofHours(1)));
        assertEquals("0 octets of 1 Ko, 1 octets par seconde, 1 hr left", text(upload, ".chat-file-info"));
        texts.setHoursMinutesText("{0} hr {1} mn");
        file.setTransfer(new ChatTransfer.Moving(0, 1_000, 1, Duration.ofMinutes(64)));
        assertEquals("0 octets of 1 Ko, 1 octets par seconde, 1 hr 4 mn left", text(upload, ".chat-file-info"));
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The names of the uploads the view shows, from top to bottom. */
    static List<String> names(ChatView view) {
        return uploads(view).stream().map(upload -> text(upload, ".chat-file-name")).toList();
    }

    /**
     * Records the changes of the conversation's list from now on, each as the rows taken out and put in and the index
     * where, such as {@code -0+1 at 15}.
     */
    static List<String> changes(ChatView view) {
        ListView<?> list = (ListView<?>) view.lookup(".chat-messages");
        List<String> changes = new ArrayList<>();
        list.getItems().addListener((ListChangeListener<Object>) change -> {
            while (change.next()) {
                changes.add("-" + change.getRemovedSize() + "+" + change.getAddedSize() + " at " + change.getFrom());
            }
        });
        return changes;
    }

    /** A text with the decimal sign of the computer's locale, a comma between two digits, as a point. */
    static String decimalPoint(String text) {
        return text.replaceAll("(\\d),(\\d)", "$1.$2");
    }

    /**
     * The accessible texts of the icon buttons of a file's actions, as a card or a row of the tab Files shows them from
     * left to right, the close button left out.
     */
    static List<String> actions(Region file) {
        List<String> actions = new ArrayList<>();
        for (Node node : file.lookupAll(".chat-file-icon-action")) {
            if (node instanceof Button button && shown(button, file)) {
                actions.add(button.getAccessibleText());
            }
        }
        return actions;
    }

    /** The bar of an upload's card, null while none shows. */
    static ProgressBar bar(Region upload) {
        return shownNode(upload, ".chat-file-progress") instanceof ProgressBar bar ? bar : null;
    }

    /** The line under the file's name on an upload's card. */
    static Label info(Region upload) {
        return shownNode(upload, ".chat-file-info") instanceof Label label ? label : fail("no line shown");
    }

    /** The cards of the uploads the view shows, from top to bottom. */
    static List<Region> uploads(ChatView view) {
        List<Region> uploads = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-upload")) {
            if (shown(node, view)) {
                uploads.add((Region) node);
            }
        }
        uploads.sort((a, b) -> Double.compare(sceneBounds(a).getMinY(), sceneBounds(b).getMinY()));
        return uploads;
    }

    /** The shown card of the upload of the file name. */
    static Region upload(ChatView view, String name) {
        for (Region upload : uploads(view)) {
            if (name.equals(text(upload, ".chat-file-name"))) {
                return upload;
            }
        }
        return fail("no upload shows " + name);
    }

    /** A key pressed and released at a node that has the focus, and the scene laid out after it. */
    private static void press(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
        relayOut(node);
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

    /** The context menu JavaFX shows for a right click on a node: the nearest control's around it that has one. */
    private static ContextMenu rightClick(Node target) {
        Bounds bounds = sceneBounds(target);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(target, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, false,
                new PickResult(target, x, y)));
        for (Node node = target; node != null; node = node.getParent()) {
            if (node instanceof Control control && control.getContextMenu() != null) {
                return control.getContextMenu();
            }
        }
        return fail("no context menu around " + target);
    }

    /** The texts of a menu's entries, an empty one for a separator. */
    private static List<String> entries(ContextMenu menu) {
        return menu.getItems().stream().map(item -> item instanceof SeparatorMenuItem ? "" : item.getText()).toList();
    }

    /** The shown button of a style class on an upload's card, null while none shows. */
    static Button button(Region upload, String selector) {
        return shownNode(upload, selector) instanceof Button button ? button : null;
    }
}
