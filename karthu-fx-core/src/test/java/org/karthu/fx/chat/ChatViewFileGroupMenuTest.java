package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.Saved;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewFileGroupActionsTest.entry;
import static org.karthu.fx.chat.ChatViewFileGroupSummaryTest.link;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;

/**
 * The context menu of a group of files dropped together, through the chat view's public interface, driven by a small
 * test host in a themed scene that is never shown: the list's menu, from a right click on the card and from the
 * keyboard at the card with the focus, with what the reader does with the whole group. The scene never shows, so the
 * menu is never on screen: the tests read its entries. They run on the JavaFX thread, as the host drives the view
 * there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupMenuTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a right click on a group's card opens the list's menu: Show all files for a folded summary,"
            + " Save all... while a file offers Save, Cancel all while a file waits or moves; each does what the"
            + " header does")
    void menuOfAReceivedGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatFileGroup group = new ChatFileGroup("anna-1", 8);
        ChatFile saving = host.share(room, host.anna, "Photo 1.jpg", today(9, 0), group).getFile();
        saving.setTransfer(new ChatTransfer.Moving(500, 1_000, 100, null));
        for (int number = 2; number <= 8; number++) {
            host.share(room, host.anna, "Photo " + number + ".jpg", today(9, number), group);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());

        ContextMenu menu = rightClick(header(group(view, "8 files")));
        assertEquals(List.of("Show all files", "Save all...", "Cancel all"), entries(menu));

        entry(menu, "Show all files").fire();
        relayOut(view);
        Region card = group(view, "8 files");
        assertEquals(8, tiles(card).size());
        assertEquals("Show fewer", link(card).getText());

        menu = rightClick(header(card));
        assertEquals(List.of("Save all...", "Cancel all"), entries(menu), "Show all files once unfolded");
        entry(menu, "Cancel all").fire();
        assertEquals(List.of(saving), host.cancelled);
        entry(menu, "Save all...").fire();
        assertEquals(7, host.saved.size());
        assertEquals(new Saved(room.getMessages().get(1).getFile(), temp.resolve("Photo 2.jpg")),
                host.saved.getFirst());
    }

    @Test
    @DisplayName("the menu of the reader's group holds Cancel all and Retry the files not sent as the header shows"
            + " them, Retry off while the connection is not there; a group that offers nothing opens no menu")
    void menuOfTheReadersGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 3);
        ChatFile failed = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        ChatFile waiting = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Done(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());

        ContextMenu menu = rightClick(header(group(view, "Sending 3 files")));
        assertEquals(List.of("Cancel all", "Retry the files not sent"), entries(menu));
        entry(menu, "Cancel all").fire();
        entry(menu, "Retry the files not sent").fire();
        assertEquals(List.of(waiting), host.cancelled);
        assertEquals(List.of(failed), host.retried);

        host.model.setConnection(ChatConnection.reconnecting(today(14, 32), "Timeout"));
        menu = rightClick(header(group(view, "Sending 3 files")));
        assertTrue(entry(menu, "Retry the files not sent").isDisable(), "Retry without the connection");
        assertFalse(entry(menu, "Cancel all").isDisable(), "Cancel all without the connection");

        waiting.setTransfer(new ChatTransfer.Done());
        failed.setTransfer(new ChatTransfer.Done());
        relayOut(view);
        assertEquals(List.of(), entries(rightClick(header(group(view, "3 files sent")))), "a group offering nothing");
    }

    @Test
    @DisplayName("the menu key and Shift+F10 open the menu of the group's card with the keyboard focus")
    void menuByKeyboard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatFileGroup group = new ChatFileGroup("drop-1", 2);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        ListView<?> list = (ListView<?>) view.lookup(".chat-messages");
        list.requestFocus();
        press(list, KeyCode.END, false);

        press(list, KeyCode.CONTEXT_MENU, false);

        ContextMenu menu = list.getContextMenu();
        assertEquals(List.of("Cancel all", "Retry the files not sent"), entries(menu));

        press(list, KeyCode.UP, false);
        press(list, KeyCode.F10, true);
        assertEquals(List.of("Copy text"), entries(menu), "the message's menu");

        press(list, KeyCode.DOWN, false);
        press(list, KeyCode.F10, true);
        assertEquals(List.of("Cancel all", "Retry the files not sent"), entries(menu));
    }

    @Test
    @DisplayName("the menu key opens the menu of the group with the keyboard focus also while the list has scrolled it"
            + " out of view, as a message's, and its entries do what the header does")
    void menuByKeyboardOutOfView() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 8);
        ChatFile failed = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(8, 0), group);
        ChatFile waiting = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(8, 0), group);
        for (int number = 1; number <= 30; number++) {
            host.write(room, host.anna, "Message " + number);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        ListView<?> list = (ListView<?>) view.lookup(".chat-messages");
        list.requestFocus();
        press(list, KeyCode.HOME, false);
        assertEquals(1, ChatViewFileGroupsTest.groups(view).size(), "the group in view");
        for (int step = 0; step < 10 && !ChatViewFileGroupsTest.groups(view).isEmpty(); step++) {
            ChatTestHost.wheel(ChatTestHost.cards(view).getLast(), -300);
            relayOut(view);
        }
        assertEquals(List.of(), ChatViewFileGroupsTest.groups(view), "the group in view");

        press(list, KeyCode.CONTEXT_MENU, false);

        ContextMenu menu = list.getContextMenu();
        assertEquals(List.of("Show all files", "Cancel all", "Retry the files not sent"), entries(menu));
        entry(menu, "Cancel all").fire();
        entry(menu, "Retry the files not sent").fire();
        assertEquals(List.of(waiting), host.cancelled);
        assertEquals(List.of(failed), host.retried);
        entry(menu, "Show all files").fire();
        press(list, KeyCode.HOME, false);
        assertEquals(2, tiles(group(view, "Sending 8 files")).size(), "the group unfolded");
    }

    @Test
    @DisplayName("Save all..., its folder dialog's title and the menu's entries take their texts from ChatTexts,"
            + " following their changes; Save all... is an icon button out of the tab order")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("anna-1", 8);
        for (int number = 1; number <= 8; number++) {
            host.share(room, host.anna, "Photo " + number + ".jpg", today(9, number), group);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<String> titles = new ArrayList<>();
        view.fileSaving().setChooser(request -> {
            titles.add(request.title());
            return Optional.empty();
        });
        ChatTexts texts = host.model.getTexts();
        Button saveAll = ChatViewFileGroupSavingTest.saveAll(group(view, "8 files"));
        assertEquals("Save all...", saveAll.getAccessibleText());
        assertFalse(saveAll.isFocusTraversable(), "Save all in the tab order");

        texts.setFileGroupSaveAllText("Alle speichern...");
        texts.setFileGroupSaveAllTitleText("{0} Dateien speichern");
        texts.setFileGroupShowAllFilesText("Alle Dateien zeigen");
        relayOut(view);

        assertEquals("Alle speichern...", saveAll.getTooltip().getText());
        ContextMenu menu = rightClick(header(group(view, "8 files")));
        assertEquals(List.of("Alle Dateien zeigen", "Alle speichern..."), entries(menu));
        entry(menu, "Alle speichern...").fire();
        assertEquals(List.of("8 Dateien speichern"), titles);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The header of a group's card, beside its tiles. */
    private static Node header(Region card) {
        return card.lookup(".chat-file-group-header");
    }

    /** A key pressed and released at a node that has the focus, with Shift or without, and the scene laid out. */
    private static void press(Node node, KeyCode code, boolean shift) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, shift, false, false, false));
        relayOut(node);
    }
}
