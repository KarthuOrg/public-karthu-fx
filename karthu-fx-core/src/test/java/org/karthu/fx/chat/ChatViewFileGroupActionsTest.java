package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tileNames;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;

/**
 * What the reader does with a group of files dropped together, through the chat view's public interface, driven by a
 * small test host in a themed scene that is never shown: the header's actions on the whole group, and each tile's on
 * its file, which hand the host's files to the view's handlers. The tests run on the JavaFX thread, as the host drives
 * the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupActionsTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("Cancel all shows in the header while a file of the group waits or moves, and hands each such file"
            + " to onCancel; it goes once nothing waits or moves")
    void cancelAll() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 4);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Done(), today(10, 0), group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                group);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region card = group(view, "Sending 4 files");

        headerButton(card, ".chat-file-group-cancel").fire();

        assertEquals(List.of(b, c), host.cancelled);
        assertEquals(List.of(), host.retried);
        assertEquals(List.of(), host.dismissed);

        b.setTransfer(new ChatTransfer.Cancelled());
        c.setTransfer(new ChatTransfer.Cancelled());
        relayOut(view);

        assertNull(headerButton(group(view, "1 of 4 files sent"), ".chat-file-group-cancel"),
                "Cancel all once nothing waits or moves");
    }

    @Test
    @DisplayName("Retry the files not sent shows while an upload of the group failed or was cancelled, and hands each"
            + " such file to onRetry; the line m not sent shows while nothing waits or moves")
    void retryTheFilesNotSent() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 4);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Done(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        Region card = group(view, "Sending 4 files");
        assertNull(shownNode(card, ".chat-file-group-not-sent"), "the line not sent while a file waits");

        c.setTransfer(new ChatTransfer.Done());
        relayOut(view);
        card = group(view, "2 of 4 files sent");
        assertEquals("2 not sent", ChatViewFileGroupsTest.shownLabel(card, ".chat-file-group-not-sent"));

        headerButton(card, ".chat-file-group-retry").fire();

        assertEquals(List.of(a, b), host.retried);
        assertEquals(List.of(), host.cancelled);

        room.getUploads().removeAll(a, b);
        relayOut(view);
        card = group(view, "2 of 4 files sent");
        assertNull(headerButton(card, ".chat-file-group-retry"), "Retry once every upload was sent");
        assertNull(shownNode(card, ".chat-file-group-not-sent"), "the line not sent once the uploads are gone");
    }

    @Test
    @DisplayName("the card's close button shows only while every file of the group is an upload that was not sent, and"
            + " hands each upload to onDismiss")
    void closeTheCard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 3);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertNull(headerButton(group(view, "Sending 3 files"), ".chat-file-group-dismiss"), "while a file moves");

        c.setTransfer(new ChatTransfer.Done());
        relayOut(view);
        assertNull(headerButton(group(view, "1 of 3 files sent"), ".chat-file-group-dismiss"), "with a file sent");

        c.setTransfer(new ChatTransfer.Cancelled());
        relayOut(view);
        Region card = group(view, "0 of 3 files sent");
        assertEquals("3 not sent", ChatViewFileGroupsTest.shownLabel(card, ".chat-file-group-not-sent"));
        Button close = headerButton(card, ".chat-file-group-dismiss");

        close.fire();

        assertEquals(List.of(a, b, c), host.dismissed);
        assertFalse(close.isFocusTraversable(), "the close button in the tab order");
        assertEquals("Close", close.getAccessibleText());
        assertEquals("Close", close.getTooltip().getText());
    }

    @Test
    @DisplayName("without the connection Cancel all and the close button stay on and Retry the files not sent is off,"
            + " as on an upload's card; a handler that is not set leaves its action out")
    void headerWithoutTheConnectionAndWithoutHandlers() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup moving = new ChatFileGroup("drop-1", 2);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), moving);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), moving);
        ChatFileGroup failed = new ChatFileGroup("drop-2", 2);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 5), failed);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 5), failed);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        relayOut(view);

        Region sending = group(view, "Sending 2 files");
        Region notSent = group(view, "0 of 2 files sent");
        assertFalse(headerButton(sending, ".chat-file-group-cancel").isDisabled(), "Cancel all off");
        assertFalse(headerButton(notSent, ".chat-file-group-dismiss").isDisabled(), "the close button off");
        assertTrue(headerButton(notSent, ".chat-file-group-retry").isDisabled(), "Retry on without the connection");

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);
        assertFalse(headerButton(notSent, ".chat-file-group-retry").isDisabled(), "Retry off once connected");

        view.setOnCancel(null);
        view.setOnRetry(null);
        view.setOnDismiss(null);
        relayOut(view);

        for (String action : List.of(".chat-file-group-cancel", ".chat-file-group-retry", ".chat-file-group-dismiss")) {
            assertNull(headerButton(sending, action), action + " without its handler");
            assertNull(headerButton(notSent, action), action + " without its handler");
        }
    }

    @Test
    @DisplayName("a tile of an upload offers what an upload's card offers for its file, the first as a button while"
            + " the pointer is on the tile, all of them in its context menu, each handing the host's file to its"
            + " handler: Cancel while it waits or moves, Try again and Close after a failure and once cancelled,"
            + " which a lone upload's card does not offer")
    void tilesOfUploads() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 4);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Done(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        List<Region> tiles = tiles(group(view, "Sending 4 files"));

        assertEquals(List.of(List.of(), List.of(), List.of(), List.of()), tiles.stream().map(tile -> buttons(tile))
                .toList(), "buttons while the pointer is elsewhere");
        assertEquals(List.of(List.of("Cancel"), List.of("Try again"), List.of("Try again"), List.of()),
                tiles.stream().map(tile -> hovered(tile)).toList(), "the buttons under the pointer");
        assertEquals(List.of(List.of("Cancel"), List.of("Try again", "Close"), List.of("Try again", "Close"),
                List.of()), tiles.stream().map(tile -> entries(rightClick(tile))).toList(), "the menus");

        pointer(tiles.get(0), MouseEvent.MOUSE_ENTERED);
        tileButton(tiles.get(0)).fire();
        entry(rightClick(tiles.get(1)), "Try again").fire();
        pointer(tiles.get(1), MouseEvent.MOUSE_ENTERED);
        tileButton(tiles.get(1)).fire();
        entry(rightClick(tiles.get(1)), "Close").fire();
        pointer(tiles.get(2), MouseEvent.MOUSE_ENTERED);
        tileButton(tiles.get(2)).fire();
        entry(rightClick(tiles.get(2)), "Close").fire();

        assertEquals(List.of(a), host.cancelled);
        assertEquals(List.of(b, b, c), host.retried);
        assertEquals(List.of(b, c), host.dismissed);
        assertFalse(tileButton(tiles.get(2)).isFocusTraversable(), "a tile's Try again in the tab order");
        pointer(tiles.get(0), MouseEvent.MOUSE_ENTERED);
        assertFalse(tileButton(tiles.get(0)).isFocusTraversable(), "a tile's Cancel in the tab order");

        pointer(tiles.get(2), MouseEvent.MOUSE_EXITED);
        assertEquals(List.of(), buttons(tiles.get(2)), "a button once the pointer left");

        room.getUploads().remove(c);
        relayOut(view);
        assertEquals(List.of("A.pdf", "B.pdf", "D.pdf"), tileNames(group(view, "Sending 4 files")),
                "a closed file still a tile");
    }

    @Test
    @DisplayName("the card lets go of a file the host took out of the group, and of the group it showed before, once"
            + " the messages change")
    void closedFileLetGo() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 3);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(2), today(10, 0), group);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        assertEquals(List.of("A.pdf", "B.pdf", "C.pdf"), tileNames(group(view, "Sending 3 files")));
        WeakReference<ChatFile> closed = new WeakReference<>(room.getUploads().getLast());

        room.getUploads().removeLast();
        relayOut(view);
        host.write(room, host.anna, "Got them?", today(10, 5));
        relayOut(view);
        ChatViewMembersTest.collectGarbage();

        assertNull(closed.get(), "the closed file still held");
        assertEquals(List.of("A.pdf", "B.pdf"), tileNames(group(view, "Sending 3 files")));
    }

    @Test
    @DisplayName("a tile of a member's file offers what a file's card offers for it: Save, Open and Show in folder"
            + " once saved, Cancel while its save waits or moves, Try again and Save after a failed save; Save goes"
            + " through the room's save mode as on a file's card")
    void tilesOfReceivedFiles(@TempDir Path temp) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatFileGroup group = new ChatFileGroup("anna-1", 4);
        ChatFile beach = host.share(room, host.anna, "Beach.jpg", today(9, 0), group).getFile();
        ChatFile dinner = host.share(room, host.anna, "Dinner.jpg", today(9, 1), group).getFile();
        dinner.setSavedTo(temp.resolve("Dinner.jpg"));
        ChatFile sunset = host.share(room, host.anna, "Sunset.jpg", today(9, 2), group).getFile();
        sunset.setTransfer(new ChatTransfer.Waiting(1));
        ChatFile moon = host.share(room, host.anna, "Moon.jpg", today(9, 3), group).getFile();
        moon.setTransfer(new ChatTransfer.Failed("The disk is full."));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<Region> tiles = tiles(group(view, "4 files"));

        assertEquals(List.of(List.of("Save"), List.of("Open"), List.of("Cancel"), List.of("Try again")),
                tiles.stream().map(tile -> hovered(tile)).toList(), "the buttons under the pointer");
        assertEquals(List.of(List.of("Save"), List.of("Open", "Show in folder", "Save"), List.of("Cancel"),
                List.of("Try again", "Save")), tiles.stream().map(tile -> entries(rightClick(tile))).toList());

        pointer(tiles.get(0), MouseEvent.MOUSE_ENTERED);
        tileButton(tiles.get(0)).fire();
        entry(rightClick(tiles.get(1)), "Show in folder").fire();
        pointer(tiles.get(1), MouseEvent.MOUSE_ENTERED);
        tileButton(tiles.get(1)).fire();
        entry(rightClick(tiles.get(2)), "Cancel").fire();
        entry(rightClick(tiles.get(3)), "Try again").fire();

        assertEquals(List.of(new ChatTestHost.Saved(beach, temp.resolve("Beach.jpg"))), host.saved);
        assertEquals(List.of(dinner), host.shownInFolder);
        assertEquals(List.of(dinner), host.opened);
        assertEquals(List.of(sunset), host.cancelled);
        assertEquals(List.of(moon), host.retried);
    }

    @Test
    @DisplayName("without the connection a tile's Try again is off, also a cancelled upload's, and its Cancel and"
            + " Close stay on; a handler that is not set leaves its action out of the tile")
    void tilesWithoutTheConnectionAndWithoutHandlers() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 3);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        relayOut(view);
        List<Region> tiles = tiles(group(view, "Sending 3 files"));

        for (Region tile : tiles) {
            pointer(tile, MouseEvent.MOUSE_ENTERED);
        }
        assertFalse(tileButton(tiles.get(0)).isDisabled(), "Cancel off");
        for (Region notSent : tiles.subList(1, 3)) {
            assertTrue(tileButton(notSent).isDisabled(), "Try again on without the connection");
            assertTrue(entry(rightClick(notSent), "Try again").isDisable(), "the menu's Try again on");
            assertFalse(entry(rightClick(notSent), "Close").isDisable(), "the menu's Close off");
        }

        view.setOnCancel(null);
        view.setOnRetry(null);
        relayOut(view);

        assertEquals(List.of(List.of(), List.of("Close"), List.of("Close")),
                tiles.stream().map(tile -> hovered(tile)).toList());
        assertEquals(List.of(), entries(rightClick(tiles.get(0))));
        pointer(tiles.get(2), MouseEvent.MOUSE_ENTERED);
        assertFalse(tileButton(tiles.get(2)).isFocusTraversable(), "a tile's close button in the tab order");
    }

    @Test
    @DisplayName("the header's actions are icon buttons out of the tab order, their texts from ChatTexts as tooltip"
            + " and accessible text, and the line of the files not sent too; they change at once")
    void headerTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup moving = new ChatFileGroup("drop-1", 2);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), moving);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), moving);
        ChatFileGroup failed = new ChatFileGroup("drop-2", 2);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 5), failed);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 5), failed);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        Button cancelAll = headerButton(group(view, "Sending 2 files"), ".chat-file-group-cancel");
        Button retry = headerButton(group(view, "0 of 2 files sent"), ".chat-file-group-retry");

        assertEquals("Cancel all", cancelAll.getAccessibleText());
        assertEquals("Retry the files not sent", retry.getTooltip().getText());
        assertFalse(cancelAll.isFocusTraversable(), "Cancel all in the tab order");
        assertFalse(retry.isFocusTraversable(), "Retry in the tab order");

        texts.setFileGroupCancelAllText("Alle abbrechen");
        texts.setFileGroupRetryText("Nicht gesendete erneut senden");
        texts.setFileGroupNotSentText("{0} nicht gesendet");
        texts.setDismissUploadText("Schließen");
        relayOut(view);

        Region notSent = group(view, "0 of 2 files sent");
        assertEquals("Alle abbrechen", cancelAll.getTooltip().getText());
        assertEquals("Nicht gesendete erneut senden", retry.getAccessibleText());
        assertEquals("2 nicht gesendet", ChatViewFileGroupsTest.shownLabel(notSent, ".chat-file-group-not-sent"));
        assertEquals("Schließen", headerButton(notSent, ".chat-file-group-dismiss").getAccessibleText());
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The accessible texts of the buttons a tile shows, the close button's among them. */
    static List<String> buttons(Region tile) {
        List<String> buttons = new ArrayList<>();
        for (Node node : tile.lookupAll(".button")) {
            if (node instanceof Button button && shown(button, tile)) {
                buttons.add(button.getAccessibleText());
            }
        }
        return buttons;
    }

    /** The accessible texts of the buttons a tile shows while the pointer is on it, which then leaves it again. */
    static List<String> hovered(Region tile) {
        pointer(tile, MouseEvent.MOUSE_ENTERED);
        List<String> buttons = buttons(tile);
        pointer(tile, MouseEvent.MOUSE_EXITED);
        return buttons;
    }

    /** The one button a tile shows. */
    static Button tileButton(Region tile) {
        List<Button> buttons = new ArrayList<>();
        for (Node node : tile.lookupAll(".button")) {
            if (node instanceof Button button && shown(button, tile)) {
                buttons.add(button);
            }
        }
        assertEquals(1, buttons.size(), "the buttons of the tile");
        return buttons.getFirst();
    }

    /** The pointer entering or leaving a node, as JavaFX delivers it. */
    static void pointer(Node node, EventType<MouseEvent> type) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(type, x, y, x, y, MouseButton.NONE, 0, false, false, false, false,
                false, false, false, false, false, false, null));
    }

    /** The entry of a menu with the text given. */
    static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no entry " + text + " in " + entries(menu)));
    }

    /** The shown button of a style class in a group's header, null while none shows. */
    static Button headerButton(Region card, String selector) {
        return shownNode(card, selector) instanceof Button button ? button : null;
    }
}
