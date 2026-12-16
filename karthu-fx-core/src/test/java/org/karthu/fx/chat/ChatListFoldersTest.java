package org.karthu.fx.chat;

import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.dialog.CustomDialog;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatListTest.marked;
import static org.karthu.fx.chat.ChatListTest.press;
import static org.karthu.fx.chat.ChatListTest.row;
import static org.karthu.fx.chat.ChatListTest.search;
import static org.karthu.fx.chat.ChatListTest.selectedRows;
import static org.karthu.fx.chat.ChatListTest.shownCells;
import static org.karthu.fx.chat.ChatListTest.title;
import static org.karthu.fx.chat.ChatListTest.unread;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;

/**
 * The folders of the chat list through its public interface: the host sets a layout into the model, the list shows
 * it, the reader changes it by dragging rows and through the rows' context menus, and the list writes the new layout
 * into the model. The tests run on the JavaFX thread, where the list's dialogs are made, in a themed scene that is
 * never shown, and fire mouse events at the rows as the platform sends them.
 */
@ExtendWith(OnFxThread.class)
class ChatListFoldersTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Showing the layout ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the list shows the host's layout: folders in folders, on every level the conversations first, then"
            + " the folders, each in the layout's order")
    void showsTheLayout() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        ChatRoom notes = host.personal();
        host.model.setLayout(layout(
                folder("Home", true,
                        folder("Kids", true, room(klasse)),
                        room(family)),
                room(ben),
                room(notes),
                room(anna)));

        ChatList list = laidOut(new ChatList(host.model));

        assertEquals(List.of(
                "Ben",
                "Notes",
                "Anna",
                "Home/",
                "  Family",
                "  Kids/",
                "    Class 4b"), shownTree(list));
    }

    @Test
    @DisplayName("a folder the layout has folded shows its row without its entries")
    void foldedFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(room(anna), folder("School", false, room(klasse)), folder("Hobbies", true)));

        ChatList list = laidOut(new ChatList(host.model));

        assertEquals(List.of("Anna", "School/", "Hobbies/"), shownTree(list));
    }

    @Test
    @DisplayName("rooms the layout does not name show at the top level after the conversations there, in the model's"
            + " order; ids no room has show nothing")
    void roomsTheLayoutDoesNotName() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        host.direct(host.ben);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.group("Family", host.anna, host.ben);
        host.model.setLayout(layout(new ChatLayout.Room("direct-zoe"), room(anna),
                folder("School", true, room(klasse), new ChatLayout.Room("group-Choir"))));

        ChatList list = laidOut(new ChatList(host.model));

        assertEquals(List.of("Anna", "Ben", "Family", "School/", "  Class 4b"), shownTree(list));

        host.direct(host.dora);
        assertEquals(List.of("Anna", "Ben", "Family", "Dora", "School/", "  Class 4b"), shownTree(list));
    }

    @Test
    @DisplayName("a layout the host sets later shows at once, and so do the rooms it names that the host adds")
    void layoutSetLater() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatList list = laidOut(new ChatList(host.model));
        assertEquals(List.of("Anna", "Ben"), shownTree(list));

        host.model.setLayout(
                layout(room(ben), folder("Friends", true, room(anna), new ChatLayout.Room("direct-carl"))));
        assertEquals(List.of("Ben", "Friends/", "  Anna"), shownTree(list));

        host.direct(host.carl);
        assertEquals(List.of("Ben", "Friends/", "  Anna", "  Carl"), shownTree(list));

        host.model.setLayout(ChatLayout.EMPTY);
        assertEquals(List.of("Anna", "Ben", "Carl"), shownTree(list));
    }

    @Test
    @DisplayName("a folder's row shows the unread sum of the rooms in it and in the folders inside it, folded or not,"
            + " and follows it; a screen reader names the folder by its name and the sum")
    void unreadSum() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        anna.setUnreadCount(2);
        klasse.setUnreadCount(3);
        host.model.setLayout(layout(folder("Home", true, room(anna), folder("School", false, room(klasse))),
                folder("Hobbies", true)));
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("5", unread(row(list, "Home")));
        assertEquals("3", unread(row(list, "School")));
        assertNull(unread(row(list, "Hobbies")));
        assertEquals("Home, 5 unread", row(list, "Home").getAccessibleText());
        assertEquals("Hobbies", row(list, "Hobbies").getAccessibleText());

        klasse.setUnreadCount(0);
        assertEquals("2", unread(row(list, "Home")));
        assertNull(unread(row(list, "School")));

        ben.setUnreadCount(4);
        host.model.setLayout(layout(folder("Home", true, room(anna), room(ben), folder("School", false,
                room(klasse)))));
        assertEquals("6", unread(row(list, "Home")));

        host.model.getTexts().setUnreadText("{0} ungelesen");
        assertEquals("Home, 6 ungelesen", row(list, "Home").getAccessibleText());

        host.model.getTexts().setAccessibleSeparatorText(": ");
        assertEquals("Home: 6 ungelesen", row(list, "Home").getAccessibleText());
    }

    @Test
    @DisplayName("a click on a folder's row folds it, another unfolds it, and the list writes the layout each time")
    void clickFolds() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(room(anna), folder("School", true, room(klasse))));
        List<ChatLayout> written = written(host);
        ChatList list = laidOut(new ChatList(host.model));

        press(list, row(list, "School"));
        assertEquals(List.of("Anna", "School/"), shownTree(list));
        assertEquals(List.of(layout(room(anna), folder("School", false, room(klasse)))), written);

        press(list, row(list, "School"));
        assertEquals(List.of("Anna", "School/", "  Class 4b"), shownTree(list));
        assertEquals(layout(room(anna), folder("School", true, room(klasse))), host.model.getLayout());
        assertEquals(2, written.size());
    }

    @Test
    @DisplayName("a change names the rooms the list shows without the layout naming them where they show, and keeps"
            + " the ids no room has where they are")
    void changeKeepsUnknownIdsAndNamesTheShownRooms() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        ChatLayout.Room zoe = new ChatLayout.Room("direct-zoe");
        ChatLayout.Room choir = new ChatLayout.Room("group-Choir");
        host.model.setLayout(layout(zoe, room(anna), folder("School", true, choir, room(klasse))));
        ChatList list = laidOut(new ChatList(host.model));

        press(list, row(list, "School"));

        assertEquals(layout(zoe, room(anna), room(ben), folder("School", false, choir, room(klasse))),
                host.model.getLayout());
    }

    @Test
    @DisplayName("the search matches the folders' names too: a folder whose name matches shows with all it holds")
    void searchMatchesFolderNames() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(room(anna), folder("School", false, room(klasse), room(ben))));
        ChatList list = laidOut(new ChatList(host.model));

        search(list, "scho");

        assertEquals(List.of("School/", "  Class 4b", "  Ben"), shownTree(list));
        assertEquals("[Scho]ol", marked(row(list, "School")));
    }

    // --- Header buttons ----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the header buttons are the folder button, then the tree's Expand all and Collapse all, named by the"
            + " texts, and last New room, hidden while the host offers none; the folder button stays out of the tab"
            + " order")
    void headerButtons() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));

        List<Node> buttons = list.getHeaderButtons();
        assertEquals(4, buttons.size());
        assertEquals(buttons, list.getHeaderButtons(), "the same buttons on every call");
        Button folder = (Button) buttons.get(0);
        Button expand = (Button) buttons.get(1);
        Button collapse = (Button) buttons.get(2);
        assertTrue(folder.getStyleClass().containsAll(List.of("icon-button", "chat-new-folder")));
        assertFalse(folder.isFocusTraversable());
        assertTrue(expand.getStyleClass().contains("navigation-tree-expand-all"));
        assertTrue(collapse.getStyleClass().contains("navigation-tree-collapse-all"));
        assertEquals(List.of("New folder at the top level", "Expand all", "Collapse all", "New room"),
                tooltips(buttons));
        assertFalse(buttons.get(3).isVisible() || buttons.get(3).isManaged(), "New room without the host's handler");
        assertEquals("New folder at the top level", folder.getAccessibleText());

        ChatTexts texts = host.model.getTexts();
        texts.setNewFolderTooltipText("Neuer Ordner");
        texts.setExpandAllText("Alle aufklappen");
        texts.setCollapseAllText("Alle zuklappen");
        assertEquals(List.of("Neuer Ordner", "Alle aufklappen", "Alle zuklappen", "New room"), tooltips(buttons));
        assertEquals("Neuer Ordner", folder.getAccessibleText());
    }

    @Test
    @DisplayName("the folder button asks for a name and makes a folder at the top level after the folders there, also"
            + " while a row in a folder is selected; the list writes the layout")
    void folderButtonMakesATopLevelFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(room(anna), folder("School", true, room(klasse))));
        host.model.setOpenRoom(klasse);
        ChatList list = laidOut(new ChatList(host.model));

        newFolderButton(list).fire();
        Scene dialog = dialogScene(list);
        assertEquals("New folder", list.folderDialog().getStage().getTitle());
        assertEquals("Name of the folder", ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Cancel", "OK"), buttonTexts(dialog));
        answer(list, "Hobbies");

        assertEquals(List.of("Anna", "School/", "  Class 4b", "Hobbies/"), shownTree(list));
        assertEquals(layout(room(anna), folder("School", true, room(klasse)), folder("Hobbies", true)),
                host.model.getLayout());
        assertNull(list.folderDialog(), "answered");
        assertEquals(List.of("Class 4b"), selectedRows(list), "the open room stays selected");
    }

    @Test
    @DisplayName("a folder dialog cancelled, or answered with a name of whitespace only, changes nothing; a name is"
            + " taken without the whitespace around it")
    void folderDialogCancelled() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        List<ChatLayout> written = written(host);
        ChatList list = laidOut(new ChatList(host.model));

        newFolderButton(list).fire();
        button(dialogScene(list), "Cancel").fire();
        newFolderButton(list).fire();
        answer(list, "   ");
        assertEquals(List.of("Anna"), shownTree(list));
        assertEquals(List.of(), written);

        newFolderButton(list).fire();
        answer(list, "  School ");
        assertEquals(List.of("Anna", "School/"), shownTree(list));
    }

    @Test
    @DisplayName("the folder dialog's texts are the model's")
    void folderDialogTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatTexts texts = host.model.getTexts();
        texts.setNewFolderTitleText("Neuer Ordner");
        texts.setFolderNameText("Name des Ordners");
        texts.setFolderOkText("Anlegen");
        texts.setFolderCancelText("Abbrechen");
        ChatList list = laidOut(new ChatList(host.model));

        newFolderButton(list).fire();

        Scene dialog = dialogScene(list);
        assertEquals("Neuer Ordner", list.folderDialog().getStage().getTitle());
        assertEquals("Name des Ordners", ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Abbrechen", "Anlegen"), buttonTexts(dialog));
    }

    @Test
    @DisplayName("Expand all and Collapse all unfold and fold every folder, and the list writes the layout once for"
            + " each")
    void expandAndCollapseAll() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(folder("Home", false, room(anna), folder("School", false, room(klasse)))));
        List<ChatLayout> written = written(host);
        ChatList list = laidOut(new ChatList(host.model));

        ((Button) list.getHeaderButtons().get(1)).fire();
        assertEquals(List.of("Home/", "  Anna", "  School/", "    Class 4b"), shownTree(list));
        assertEquals(List.of(layout(folder("Home", true, room(anna), folder("School", true, room(klasse))))),
                written);

        ((Button) list.getHeaderButtons().get(2)).fire();
        assertEquals(List.of("Home/"), shownTree(list));
        assertEquals(layout(folder("Home", false, room(anna), folder("School", false, room(klasse)))),
                host.model.getLayout());
        assertEquals(2, written.size(), "one layout per button");
    }

    @Test
    @DisplayName("a room the host opens in a folded folder unfolds the folder without a layout written; the reader's"
            + " next change writes the folder as it shows")
    void hostOpensARoomInAFoldedFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom klasse = host.group("Class 4b", host.carl);
        host.model.setLayout(layout(room(anna), folder("School", false, room(klasse))));
        List<ChatLayout> written = written(host);
        ChatList list = laidOut(new ChatList(host.model));

        host.model.setOpenRoom(klasse);
        relayOut(list);
        assertEquals(List.of("Anna", "School/", "  Class 4b"), shownTree(list));
        assertEquals(List.of("Class 4b"), selectedRows(list));
        assertEquals(List.of(), written, "the host's opening is no change of the reader's");

        newFolderButton(list).fire();
        answer(list, "Work");
        assertEquals(List.of(layout(room(anna), folder("School", true, room(klasse)), folder("Work", true))),
                written);
    }

    // --- Dragging ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a room dropped on the lower two thirds of a folder's row goes into the folder after the rooms there,"
            + " and the folder unfolds; the list writes the layout")
    void roomIntoFolder() {
        Sample sample = new Sample();

        drag(sample.list, "Anna", "School", 0.6);
        assertEquals(List.of("Home/", "  Ben", "  School/", "    Class 4b", "    Anna", "  Music/", "Work/"),
                shownTree(sample.list));
        assertEquals(List.of(layout(folder("Home", true, room(sample.ben),
                folder("School", true, room(sample.klasse), room(sample.anna)), folder("Music", false)),
                folder("Work", true))), sample.written);

        drag(sample.list, "Ben", "Music", 0.95);
        assertEquals(List.of("Home/", "  School/", "    Class 4b", "    Anna", "  Music/", "    Ben", "Work/"),
                shownTree(sample.list));
    }

    @Test
    @DisplayName("a room dropped on the upper third of a folder's row goes before it, among the rooms: after the rooms"
            + " of the folder's level")
    void roomBeforeFolder() {
        Sample sample = new Sample();

        drag(sample.list, "Anna", "School", 0.2);

        assertEquals(List.of("Home/", "  Ben", "  Anna", "  School/", "    Class 4b", "  Music/", "Work/"),
                shownTree(sample.list));
        assertEquals(layout(folder("Home", true, room(sample.ben), room(sample.anna),
                folder("School", true, room(sample.klasse)), folder("Music", false)), folder("Work", true)),
                sample.host.model.getLayout());
    }

    @Test
    @DisplayName("a room dropped on a room's row goes before it, on that room's level")
    void roomBeforeRoom() {
        Sample sample = new Sample();

        drag(sample.list, "Class 4b", "Ben", 0.5);
        assertEquals(List.of("Anna", "Home/", "  Class 4b", "  Ben", "  School/", "  Music/", "Work/"),
                shownTree(sample.list));

        drag(sample.list, "Anna", "Ben", 0.9);
        assertEquals(List.of("Home/", "  Class 4b", "  Anna", "  Ben", "  School/", "  Music/", "Work/"),
                shownTree(sample.list));
    }

    @Test
    @DisplayName("a folder dropped on the upper third of a folder's row goes before it, with all it holds")
    void folderBeforeFolder() {
        Sample sample = new Sample();

        drag(sample.list, "Work", "School", 0.2);
        assertEquals(List.of("Anna", "Home/", "  Ben", "  Work/", "  School/", "    Class 4b", "  Music/"),
                shownTree(sample.list));

        drag(sample.list, "School", "Home", 0.1);
        assertEquals(List.of("Anna", "School/", "  Class 4b", "Home/", "  Ben", "  Work/", "  Music/"),
                shownTree(sample.list));
        assertEquals(layout(room(sample.anna), folder("School", true, room(sample.klasse)),
                folder("Home", true, room(sample.ben), folder("Work", true), folder("Music", false))),
                sample.host.model.getLayout());
    }

    @Test
    @DisplayName("a folder dropped on the lower two thirds of a folder's row goes into it, after the folders there, and"
            + " stays folded or unfolded as it was")
    void folderIntoFolder() {
        Sample sample = new Sample();

        drag(sample.list, "Work", "Home", 0.5);
        assertEquals(List.of("Anna", "Home/", "  Ben", "  School/", "    Class 4b", "  Music/", "  Work/"),
                shownTree(sample.list));

        drag(sample.list, "School", "Music", 0.5);
        assertEquals(layout(room(sample.anna), folder("Home", true, room(sample.ben),
                folder("Music", true, folder("School", true, room(sample.klasse))), folder("Work", true))),
                sample.host.model.getLayout());
    }

    @Test
    @DisplayName("a folder dropped on a room's row goes to that room's level, before the first folder there")
    void folderOnRoom() {
        Sample sample = new Sample();

        drag(sample.list, "Work", "Ben", 0.5);
        assertEquals(List.of("Anna", "Home/", "  Ben", "  Work/", "  School/", "    Class 4b", "  Music/"),
                shownTree(sample.list));

        drag(sample.list, "Music", "Anna", 0.5);
        assertEquals(List.of("Anna", "Music/", "Home/", "  Ben", "  Work/", "  School/", "    Class 4b"),
                shownTree(sample.list));
    }

    @Test
    @DisplayName("a folder dropped into itself, into a folder inside it, before a row inside it, or a row dropped on"
            + " itself or outside the rows, changes nothing and writes nothing")
    void dropsThatChangeNothing() {
        Sample sample = new Sample();
        List<String> before = shownTree(sample.list);

        drag(sample.list, "Home", "Home", 0.6);
        drag(sample.list, "Home", "School", 0.6);
        drag(sample.list, "Home", "School", 0.1);
        drag(sample.list, "Home", "Class 4b", 0.5);
        drag(sample.list, "Ben", "Ben", 0.5);
        Bounds search = sceneBounds(sample.list.lookup(".navigation-tree-search"));
        dragTo(sample.list, row(sample.list, "Anna"), search.getCenterX(), search.getCenterY());

        assertEquals(before, shownTree(sample.list));
        assertEquals(List.of(), sample.written);
    }

    @Test
    @DisplayName("a row dropped below the last row goes to the end of the top level: a room after the rooms there, a"
            + " folder after the folders")
    void dropBelowTheRows() {
        Sample sample = new Sample();

        dragBelowTheRows(sample.list, "Ben");
        assertEquals(List.of("Anna", "Ben", "Home/", "  School/", "    Class 4b", "  Music/", "Work/"),
                shownTree(sample.list));

        dragBelowTheRows(sample.list, "School");
        assertEquals(List.of("Anna", "Ben", "Home/", "  Music/", "Work/", "School/", "  Class 4b"),
                shownTree(sample.list));
    }

    @Test
    @DisplayName("while a row is dragged, the row under the pointer shows where a drop goes: before a folder on its"
            + " upper third, into it on the rest, before a room on its row; nothing where a drop would change nothing,"
            + " and nothing once dropped")
    void dropMarks() {
        Sample sample = new Sample();
        TreeCell<?> school = row(sample.list, "School");
        TreeCell<?> ben = row(sample.list, "Ben");
        TreeCell<?> anna = row(sample.list, "Anna");
        TreeView<?> view = (TreeView<?>) sample.list.lookup(".tree-view");

        startDrag(row(sample.list, "Work"));
        dragOver(anna, school, 0.2);
        assertEquals(List.of("chat-drop-before"), dropMarks(school));
        dragOver(anna, school, 0.6);
        assertEquals(List.of("chat-drop-into"), dropMarks(school));
        dragOver(anna, ben, 0.5);
        assertEquals(List.of(), dropMarks(school));
        assertEquals(List.of("chat-drop-before"), dropMarks(ben));
        Bounds rows = sceneBounds(row(sample.list, "Work"));
        mouse(anna, MouseEvent.MOUSE_DRAGGED, MouseButton.PRIMARY, rows.getCenterX(), rows.getMaxY() + 30, false);
        assertEquals(List.of(), dropMarks(ben));
        assertTrue(view.getStyleClass().contains("chat-drop-end"));
        mouse(anna, MouseEvent.MOUSE_RELEASED, MouseButton.PRIMARY, rows.getCenterX(), rows.getMaxY() + 30, false);
        assertFalse(view.getStyleClass().contains("chat-drop-end"));

        startDrag(row(sample.list, "Home"));
        dragOver(anna, school, 0.6);
        assertEquals(List.of(), dropMarks(school), "a folder into a folder inside it");
        dragOver(anna, ben, 0.5);
        assertEquals(List.of(), dropMarks(ben), "before a row inside it");
        dragOver(anna, anna, 0.5);
        assertEquals(List.of("chat-drop-before"), dropMarks(anna));
        Bounds at = sceneBounds(anna);
        mouse(anna, MouseEvent.MOUSE_RELEASED, MouseButton.PRIMARY, at.getMaxX() - 20, at.getCenterY(), false);
        relayOut(sample.list);
        for (TreeCell<?> cell : shownCells(sample.list)) {
            assertEquals(List.of(), dropMarks(cell), title(cell));
        }
    }

    @Test
    @DisplayName("the press that starts dragging a room opens it, and the room stays open and selected where it lands")
    void draggedRoomOpens() {
        Sample sample = new Sample();
        sample.host.model.setOpenRoom(sample.anna);
        List<ChatRoom> opened = new ArrayList<>();
        sample.host.model.openRoomProperty().addListener((observable, before, room) -> opened.add(room));

        drag(sample.list, "Ben", "Work", 0.5);

        assertEquals(List.of(sample.ben), opened);
        assertEquals(List.of("Anna", "Home/", "  School/", "    Class 4b", "  Music/", "Work/", "  Ben"),
                shownTree(sample.list));
        assertEquals(List.of("Ben"), selectedRows(sample.list));
    }

    // --- Context menus -----------------------------------------------------------------------------------------------

    /** The rooms and the layout of the menu tests: Anna at the top, Ben in Home, Class 4b in Home / School. */
    private static final class Sample {

        final ChatTestHost host = new ChatTestHost();
        final ChatRoom anna = host.direct(host.anna);
        final ChatRoom ben = host.direct(host.ben);
        final ChatRoom klasse = host.group("Class 4b", host.carl);
        final List<ChatLayout> written;
        final ChatList list;

        Sample() {
            host.model.setLayout(layout(room(anna),
                    folder("Home", true, room(ben), folder("School", true, room(klasse)), folder("Music", false)),
                    folder("Work", true)));
            written = written(host);
            list = laidOut(new ChatList(host.model));
        }
    }

    @Test
    @DisplayName("a room's context menu: Move to folder with every folder by its path, the one the room lies in"
            + " disabled, New folder..., and Remove from folder while it lies in a folder")
    void roomMenu() {
        Sample sample = new Sample();

        ContextMenu anna = rightClick(sample.list, "Anna");
        assertEquals(List.of("Move to folder", "New folder...", "Remove from folder"), entries(anna.getItems()));
        assertTrue(anna.getStyleClass().contains("chat-list-menu"));
        assertEquals(List.of("Home", "Home / School", "Home / Music", "Work"),
                entries(submenu(anna, "Move to folder")));
        assertTrue(entry(anna.getItems(), "Remove from folder").isDisable());

        assertTrue(submenu(anna, "Move to folder").stream().noneMatch(MenuItem::isDisable));

        ContextMenu ben = rightClick(sample.list, "Ben");
        assertEquals(List.of("Home", "Home / School", "Home / Music", "Work"),
                entries(submenu(ben, "Move to folder")));
        assertTrue(entry(submenu(ben, "Move to folder"), "Home").isDisable(), "the room's own folder");
        assertFalse(entry(submenu(ben, "Move to folder"), "Work").isDisable());
        assertFalse(entry(ben.getItems(), "Remove from folder").isDisable());
    }

    @Test
    @DisplayName("Move to folder moves the room into the folder after the rooms there and unfolds the folder; Remove"
            + " from folder moves it to the top level after the rooms there; the list writes the layout each time")
    void moveToFolderAndRemoveFromFolder() {
        Sample sample = new Sample();

        choose(rightClick(sample.list, "Anna"), "Move to folder", "Home / Music");
        assertEquals(List.of("Home/", "  Ben", "  School/", "    Class 4b", "  Music/", "    Anna", "Work/"),
                shownTree(sample.list));
        assertEquals(layout(folder("Home", true, room(sample.ben), folder("School", true, room(sample.klasse)),
                folder("Music", true, room(sample.anna))), folder("Work", true)), sample.host.model.getLayout());

        choose(rightClick(sample.list, "Class 4b"), "Remove from folder");
        assertEquals(List.of("Class 4b", "Home/", "  Ben", "  School/", "  Music/", "    Anna", "Work/"),
                shownTree(sample.list));
        assertEquals(2, sample.written.size());
    }

    @Test
    @DisplayName("New folder... in a room's menu asks for a name and makes a folder at the top level after the folders"
            + " there, with the room in it")
    void newFolderForARoom() {
        Sample sample = new Sample();

        choose(rightClick(sample.list, "Ben"), "New folder...");
        assertEquals("New folder", sample.list.folderDialog().getStage().getTitle());
        answer(sample.list, "Friends");

        assertEquals(List.of("Anna", "Home/", "  School/", "    Class 4b", "  Music/", "Work/", "Friends/", "  Ben"),
                shownTree(sample.list));
        assertEquals(1, sample.written.size(), "one change, one layout");
    }

    @Test
    @DisplayName("a folder's context menu: Move folder to with Top level while it lies in a folder and every folder by"
            + " its path but itself, those inside it and the one it lies in; Rename..., Delete, New folder inside...,"
            + " New folder at the top level...")
    void folderMenu() {
        Sample sample = new Sample();

        ContextMenu home = rightClick(sample.list, "Home");
        assertEquals(List.of("Move folder to", "", "Rename...", "Delete", "", "New folder inside...",
                "New folder at the top level..."), entries(home.getItems()));
        assertEquals(List.of("Work"), entries(submenu(home, "Move folder to")));

        ContextMenu school = rightClick(sample.list, "School");
        assertEquals(List.of("Top level", "", "Home / Music", "Work"), entries(submenu(school, "Move folder to")));

        ContextMenu work = rightClick(sample.list, "Work");
        assertEquals(List.of("Home", "Home / School", "Home / Music"), entries(submenu(work, "Move folder to")));
    }

    @Test
    @DisplayName("Move folder to moves the folder with all it holds after the folders of the folder it goes into, or"
            + " of the top level, and unfolds the folder it goes into")
    void moveFolderTo() {
        Sample sample = new Sample();

        choose(rightClick(sample.list, "School"), "Move folder to", "Top level");
        assertEquals(List.of("Anna", "Home/", "  Ben", "  Music/", "Work/", "School/", "  Class 4b"),
                shownTree(sample.list));

        choose(rightClick(sample.list, "School"), "Move folder to", "Home / Music");
        assertEquals(List.of("Anna", "Home/", "  Ben", "  Music/", "    School/", "      Class 4b", "Work/"),
                shownTree(sample.list));
        assertEquals(layout(room(sample.anna), folder("Home", true, room(sample.ben), folder("Music", true,
                folder("School", true, room(sample.klasse)))), folder("Work", true)), sample.host.model.getLayout());
    }

    @Test
    @DisplayName("a folder dialog whose window hides before its answer reaches the window, as a showing one's does,"
            + " still makes and renames the folder by OK and by Enter, and Cancel still changes nothing")
    void folderDialogOfAShowingWindow() {
        Sample sample = new Sample();

        newFolderButton(sample.list).fire();
        hidesAsShowing(sample.list);
        answer(sample.list, "Hobbies");
        choose(rightClick(sample.list, "School"), "Rename...");
        hidesAsShowing(sample.list);
        nameField(sample.list).setText("Kids");
        nameField(sample.list).fireEvent(new ActionEvent());
        relayOut(sample.list);
        newFolderButton(sample.list).fire();
        hidesAsShowing(sample.list);
        nameField(sample.list).setText("Never");
        button(dialogScene(sample.list), "Cancel").fire();
        relayOut(sample.list);

        assertEquals(layout(room(sample.anna), folder("Home", true, room(sample.ben),
                folder("Kids", true, room(sample.klasse)), folder("Music", false)), folder("Work", true),
                folder("Hobbies", true)), sample.host.model.getLayout());
        assertNull(sample.list.folderDialog(), "answered");
    }

    /**
     * Has the folder dialog's window hide as a showing window does when the dialog closes it: within the action of the
     * button or the field, so that the hiding reaches the window before the action does. The tests show no window, and
     * a window that never showed does not hide.
     */
    static void hidesAsShowing(ChatList list) {
        Stage stage = list.folderDialog().getStage();
        dialogScene(list).addEventHandler(ActionEvent.ACTION,
                event -> stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_HIDDEN)));
    }

    @Test
    @DisplayName("Rename... asks with the folder's name and renames it; the search follows the new name")
    void renameFolder() {
        Sample sample = new Sample();

        choose(rightClick(sample.list, "School"), "Rename...");
        assertEquals("Rename folder", sample.list.folderDialog().getStage().getTitle());
        assertEquals("School", nameField(sample.list).getText());
        answer(sample.list, "Kids");

        assertEquals(List.of("Anna", "Home/", "  Ben", "  Kids/", "    Class 4b", "  Music/", "Work/"),
                shownTree(sample.list));
        assertEquals(layout(room(sample.anna), folder("Home", true, room(sample.ben),
                folder("Kids", true, room(sample.klasse)), folder("Music", false)), folder("Work", true)),
                sample.host.model.getLayout());
        search(sample.list, "kid");
        assertEquals(List.of("Home/", "  Kids/", "    Class 4b"), shownTree(sample.list));
    }

    @Test
    @DisplayName("Delete hands the folder's rooms and folders to the folder it lay in, at its place: its folders where"
            + " it stood, unfolded or folded as they were, its rooms after the rooms there")
    void deleteFolder() {
        Sample sample = new Sample();

        choose(rightClick(sample.list, "Home"), "Delete");

        assertEquals(List.of("Anna", "Ben", "School/", "  Class 4b", "Music/", "Work/"), shownTree(sample.list));
        assertEquals(layout(room(sample.anna), room(sample.ben), folder("School", true, room(sample.klasse)),
                folder("Music", false), folder("Work", true)), sample.host.model.getLayout());

        choose(rightClick(sample.list, "School"), "Delete");
        assertEquals(List.of("Anna", "Ben", "Class 4b", "Music/", "Work/"), shownTree(sample.list));
    }

    @Test
    @DisplayName("New folder inside... makes a folder after the folders of the folder and unfolds it; New folder at the"
            + " top level... one after the folders of the top level")
    void newFolderInsideAndAtTheTopLevel() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setLayout(layout(room(anna), folder("Home", false, room(ben))));
        ChatList list = laidOut(new ChatList(host.model));

        choose(rightClick(list, "Home"), "New folder inside...");
        assertEquals("New folder", list.folderDialog().getStage().getTitle());
        answer(list, "Sports");
        assertEquals(List.of("Anna", "Home/", "  Ben", "  Sports/"), shownTree(list));

        choose(rightClick(list, "Sports"), "New folder at the top level...");
        answer(list, "Work");
        assertEquals(layout(room(anna), folder("Home", true, room(ben), folder("Sports", true)),
                folder("Work", true)), host.model.getLayout());
    }

    @Test
    @DisplayName("a right click on a room's row neither selects the row nor opens the room")
    void rightClickOpensNothing() {
        Sample sample = new Sample();
        sample.host.model.setOpenRoom(sample.anna);

        TreeCell<?> ben = row(sample.list, "Ben");
        mouse(ben, MouseEvent.MOUSE_PRESSED, MouseButton.SECONDARY, sceneBounds(ben).getMaxX() - 20,
                sceneBounds(ben).getCenterY(), true);
        mouse(ben, MouseEvent.MOUSE_RELEASED, MouseButton.SECONDARY, sceneBounds(ben).getMaxX() - 20,
                sceneBounds(ben).getCenterY(), true);
        rightClick(sample.list, "Ben");

        assertSame(sample.anna, sample.host.model.getOpenRoom());
        assertEquals(List.of("Anna"), selectedRows(sample.list));
    }

    @Test
    @DisplayName("the menu key and Shift+F10 open the context menu of the row with the keyboard focus")
    void menuKey() {
        Sample sample = new Sample();
        sample.host.model.setOpenRoom(sample.ben);
        sample.list.focusContent();
        Node tree = sample.list.getScene().getFocusOwner();
        ContextMenu menu = ((TreeView<?>) sample.list.lookup(".tree-view")).getContextMenu();

        Event.fireEvent(tree, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.CONTEXT_MENU, false, false, false,
                false));
        assertEquals(List.of("Move to folder", "New folder...", "Remove from folder"), entries(menu.getItems()));
        assertFalse(entry(menu.getItems(), "Remove from folder").isDisable(), "Ben's menu");

        Event.fireEvent(tree, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false));
        Event.fireEvent(tree, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F10, true, false, false, false));
        assertEquals(List.of("Move folder to", "", "Rename...", "Delete", "", "New folder inside...",
                "New folder at the top level..."), entries(menu.getItems()), "the menu of School, below Ben");
    }

    @Test
    @DisplayName("the menus say what the model's texts say")
    void menuTexts() {
        Sample sample = new Sample();
        ChatTexts texts = sample.host.model.getTexts();
        texts.setMoveToFolderText("In Ordner verschieben");
        texts.setNewFolderText("Neuer Ordner...");
        texts.setRemoveFromFolderText("Aus dem Ordner nehmen");
        texts.setMoveFolderToText("Ordner verschieben nach");
        texts.setTopLevelText("Oberste Ebene");
        texts.setRenameFolderText("Umbenennen...");
        texts.setDeleteFolderText("Löschen");
        texts.setNewFolderInsideText("Neuer Ordner darin...");
        texts.setNewTopLevelFolderText("Neuer Ordner oben...");
        texts.setRenameFolderTitleText("Ordner umbenennen");

        assertEquals(List.of("In Ordner verschieben", "Neuer Ordner...", "Aus dem Ordner nehmen"),
                entries(rightClick(sample.list, "Ben").getItems()));
        ContextMenu school = rightClick(sample.list, "School");
        assertEquals(List.of("Ordner verschieben nach", "", "Umbenennen...", "Löschen", "", "Neuer Ordner darin...",
                "Neuer Ordner oben..."), entries(school.getItems()));
        assertEquals("Oberste Ebene", entries(submenu(school, "Ordner verschieben nach")).get(0));
        choose(school, "Umbenennen...");
        assertEquals("Ordner umbenennen", sample.list.folderDialog().getStage().getTitle());
    }

    // --- Placing rooms into a folder ----------------------------------------------------------------------------------

    @Test
    @DisplayName("ids the layout does not name go into the top-level folder of the name, after the rooms already in it"
            + " and before its folders, in the order given; the list shows them there")
    void unplacedIntoAnExistingFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatRoom carl = host.direct(host.carl);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatLayout before = layout(room(family),
                folder("Users", true, room(anna), folder("Old friends", true)));

        ChatLayout after = before.withUnplacedRoomsIn("Users", List.of(carl.getId(), ben.getId(), anna.getId()));

        assertEquals(layout(room(family),
                folder("Users", true, room(anna), room(carl), room(ben), folder("Old friends", true))), after);
        host.model.setLayout(after);
        ChatList list = laidOut(new ChatList(host.model));
        assertEquals(List.of("Family", "Users/", "  Anna", "  Carl", "  Ben", "  Old friends/"), shownTree(list));
    }

    @Test
    @DisplayName("without a top-level folder of the name, the operation creates it unfolded after the other entries of"
            + " the top level, holding the ids the layout does not name")
    void missingFolderCreatedUnfolded() {
        ChatLayout before = layout(new ChatLayout.Room("global"), folder("School", false, new ChatLayout.Room("4b")));

        ChatLayout after = before.withUnplacedRoomsIn("Users", List.of("anna", "ben"));

        assertEquals(layout(new ChatLayout.Room("global"), folder("School", false, new ChatLayout.Room("4b")),
                folder("Users", true, new ChatLayout.Room("anna"), new ChatLayout.Room("ben"))), after);
        assertEquals(layout(folder("Users", true, new ChatLayout.Room("anna"))),
                ChatLayout.EMPTY.withUnplacedRoomsIn("Users", List.of("anna")), "from the empty layout");
    }

    @Test
    @DisplayName("ids the layout names stay where they are, at the top level, in another folder or deeper, and only"
            + " the others go into the folder")
    void namedIdsStay() {
        ChatLayout before = layout(new ChatLayout.Room("anna"),
                folder("Family", true, folder("Kids", false, new ChatLayout.Room("ben"))),
                folder("Users", true, new ChatLayout.Room("carl")));

        ChatLayout after = before.withUnplacedRoomsIn("Users", List.of("anna", "ben", "carl", "dora"));

        assertEquals(layout(new ChatLayout.Room("anna"),
                folder("Family", true, folder("Kids", false, new ChatLayout.Room("ben"))),
                folder("Users", true, new ChatLayout.Room("carl"), new ChatLayout.Room("dora"))), after);
    }

    @Test
    @DisplayName("a layout that names every id comes back unchanged, the same layout, and so does one given no ids;"
            + " an id given twice is placed once")
    void everyIdNamedLeavesTheLayout() {
        ChatLayout before = layout(new ChatLayout.Room("anna"), folder("Users", false, new ChatLayout.Room("ben")));

        assertSame(before, before.withUnplacedRoomsIn("Users", List.of("ben", "anna")));
        assertSame(before, before.withUnplacedRoomsIn("Users", List.of()));
        assertSame(ChatLayout.EMPTY, ChatLayout.EMPTY.withUnplacedRoomsIn("Users", List.of()),
                "no folder made for nothing");
        assertEquals(layout(new ChatLayout.Room("anna"),
                        folder("Users", false, new ChatLayout.Room("ben"), new ChatLayout.Room("carl"))),
                before.withUnplacedRoomsIn("Users", List.of("carl", "carl")));
    }

    @Test
    @DisplayName("a folder of the name inside another folder does not count: a new one is made at the top level, and"
            + " the first of two top-level folders of the name takes the ids")
    void onlyTopLevelFoldersCount() {
        ChatLayout nested = layout(folder("Family", true, folder("Users", true, new ChatLayout.Room("anna"))));

        assertEquals(layout(folder("Family", true, folder("Users", true, new ChatLayout.Room("anna"))),
                        folder("Users", true, new ChatLayout.Room("ben"))),
                nested.withUnplacedRoomsIn("Users", List.of("anna", "ben")));

        ChatLayout twice = layout(folder("Users", true), folder("Users", false));
        assertEquals(layout(folder("Users", true, new ChatLayout.Room("ben")), folder("Users", false)),
                twice.withUnplacedRoomsIn("Users", List.of("ben")));
        assertEquals(layout(folder("users", true), folder("Users", true, new ChatLayout.Room("ben"))),
                layout(folder("users", true)).withUnplacedRoomsIn("Users", List.of("ben")),
                "the name as written");
    }

    @Test
    @DisplayName("the operation refuses a null or blank folder name and null ids")
    void placingRefusesBadArguments() {
        List<String> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(NullPointerException.class, () -> ChatLayout.EMPTY.withUnplacedRoomsIn(null, List.of("a")));
        assertThrows(IllegalArgumentException.class, () -> ChatLayout.EMPTY.withUnplacedRoomsIn(" ", List.of("a")));
        assertThrows(NullPointerException.class, () -> ChatLayout.EMPTY.withUnplacedRoomsIn("Users", null));
        assertThrows(NullPointerException.class, () -> ChatLayout.EMPTY.withUnplacedRoomsIn("Users", withNull));
    }

    // --- The layout --------------------------------------------------------------------------------------------------

    /** The layouts the list writes into the host's model from now on, in order. */
    static List<ChatLayout> written(ChatTestHost host) {
        List<ChatLayout> written = new ArrayList<>();
        host.model.layoutProperty().addListener((observable, before, layout) -> written.add(layout));
        return written;
    }

    /** A layout of the given entries. */
    static ChatLayout layout(ChatLayout.Entry... entries) {
        return new ChatLayout(List.of(entries));
    }

    /** A folder's entry. */
    static ChatLayout.Folder folder(String name, boolean unfolded, ChatLayout.Entry... entries) {
        return new ChatLayout.Folder(name, unfolded, List.of(entries));
    }

    /** A room's entry. */
    static ChatLayout.Room room(ChatRoom room) {
        return new ChatLayout.Room(room.getId());
    }

    // --- What the list shows -----------------------------------------------------------------------------------------

    /**
     * The rows the list shows, top to bottom: each indented by two spaces for every folder it lies in, a folder's name
     * followed by a slash.
     */
    static List<String> shownTree(ChatList list) {
        TreeView<?> view = (TreeView<?>) list.lookup(".tree-view");
        List<String> rows = new ArrayList<>();
        for (TreeCell<?> cell : shownCells(list)) {
            int depth = view.getTreeItemLevel(cell.getTreeItem()) - 1;
            rows.add("  ".repeat(depth) + title(cell) + (isFolder(cell) ? "/" : ""));
        }
        return rows;
    }

    /** Whether a row shows a folder. */
    static boolean isFolder(TreeCell<?> cell) {
        Node folder = cell.lookup(".chat-list-folder");
        return folder != null && shown(folder, cell);
    }

    /** The tooltips of buttons, in order. */
    static List<String> tooltips(List<Node> buttons) {
        return buttons.stream().map(button -> ((Button) button).getTooltip().getText()).toList();
    }

    /** The folder button among the list's header buttons. */
    static Button newFolderButton(ChatList list) {
        return (Button) list.getHeaderButtons().get(0);
    }

    // --- Dragging ----------------------------------------------------------------------------------------------------

    /**
     * Drags a row onto another, as the platform sends it: pressed on the row, dragged out of the click's hysteresis,
     * where the drag is detected, dragged to a point of the other row at the given part of its height from its top, and
     * released there. Every event goes to the pressed row, as JavaFX sends them while no drag gesture of its own runs.
     */
    static void drag(ChatList list, String title, String onto, double part) {
        TreeCell<?> target = row(list, onto);
        Bounds bounds = sceneBounds(target);
        dragTo(list, row(list, title), bounds.getMaxX() - 20, bounds.getMinY() + bounds.getHeight() * part);
    }

    /** Drags a row below the last row of the list. */
    static void dragBelowTheRows(ChatList list, String title) {
        List<TreeCell<?>> cells = shownCells(list);
        Bounds last = sceneBounds(cells.getLast());
        dragTo(list, row(list, title), last.getCenterX(), last.getMaxY() + 30);
    }

    /** Drags a row to a point of the scene and releases it there, and lays the list out again. */
    static void dragTo(ChatList list, TreeCell<?> source, double x, double y) {
        startDrag(source);
        mouse(source, MouseEvent.MOUSE_DRAGGED, MouseButton.PRIMARY, x, y, false);
        mouse(source, MouseEvent.MOUSE_RELEASED, MouseButton.PRIMARY, x, y, false);
        relayOut(list);
    }

    /** Presses a row and drags it out of the click's hysteresis, where the drag is detected. */
    static void startDrag(TreeCell<?> source) {
        Bounds bounds = sceneBounds(source);
        double x = bounds.getMaxX() - 20;
        double y = bounds.getCenterY();
        mouse(source, MouseEvent.MOUSE_PRESSED, MouseButton.PRIMARY, x, y, true);
        mouse(source, MouseEvent.MOUSE_DRAGGED, MouseButton.PRIMARY, x, y + 8, false);
        mouse(source, MouseEvent.DRAG_DETECTED, MouseButton.PRIMARY, x, y + 8, false);
    }

    /** Drags on over a point of a row, at the given part of its height; the events go to the pressed row. */
    static void dragOver(TreeCell<?> pressed, TreeCell<?> over, double part) {
        Bounds bounds = sceneBounds(over);
        mouse(pressed, MouseEvent.MOUSE_DRAGGED, MouseButton.PRIMARY, bounds.getMaxX() - 20,
                bounds.getMinY() + bounds.getHeight() * part, false);
    }

    /** The style classes that mark a row as where a drop goes. */
    static List<String> dropMarks(TreeCell<?> cell) {
        return cell.getStyleClass().stream().filter(styleClass -> styleClass.startsWith("chat-drop")).toList();
    }

    // --- Menus and events --------------------------------------------------------------------------------------------

    /**
     * A right click on a row, as the platform reports it, and the context menu it opens: JavaFX shows the menu of the
     * nearest control around the row that has one. The scene is never shown, so the menu is never on screen.
     */
    static ContextMenu rightClick(ChatList list, String title) {
        TreeCell<?> cell = row(list, title);
        Bounds bounds = sceneBounds(cell);
        double x = bounds.getMaxX() - 20;
        double y = bounds.getCenterY();
        Event.fireEvent(cell, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, false,
                new PickResult(cell, x, y)));
        for (Node node = cell; node != null; node = node.getParent()) {
            if (node instanceof Control control && control.getContextMenu() != null) {
                return control.getContextMenu();
            }
        }
        return fail("no context menu around " + title);
    }

    /** The texts of menu entries, an empty one for a separator. */
    static List<String> entries(List<MenuItem> items) {
        return items.stream().map(item -> item instanceof SeparatorMenuItem ? "" : item.getText()).toList();
    }

    /** The entry of the given text. */
    static MenuItem entry(List<MenuItem> items, String text) {
        return items.stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no entry " + text + " in " + entries(items)));
    }

    /** The entries of a menu's submenu. */
    static List<MenuItem> submenu(ContextMenu menu, String text) {
        return ((Menu) entry(menu.getItems(), text)).getItems();
    }

    /** Chooses an enabled entry of a menu, through the submenus named first. */
    static void choose(ContextMenu menu, String... path) {
        List<MenuItem> items = menu.getItems();
        for (int i = 0; i < path.length - 1; i++) {
            items = ((Menu) entry(items, path[i])).getItems();
        }
        MenuItem item = entry(items, path[path.length - 1]);
        assertFalse(item.isDisable(), path[path.length - 1] + " is disabled");
        item.fire();
    }

    /**
     * A mouse event at a node, at a point of the scene, as the platform sends it: with the given button down while it
     * is pressed or dragged, and whether the pointer stayed within the click's hysteresis since the press.
     */
    static void mouse(Node target, EventType<MouseEvent> type, MouseButton button, double x, double y,
                      boolean stillSincePress) {
        boolean down = type == MouseEvent.MOUSE_PRESSED || type == MouseEvent.MOUSE_DRAGGED
                || type == MouseEvent.DRAG_DETECTED;
        Event.fireEvent(target, new MouseEvent(type, x, y, x, y, button, 1, false, false, false, false,
                down && button == MouseButton.PRIMARY, false, down && button == MouseButton.SECONDARY, false, false,
                stillSincePress, new PickResult(target, x, y)));
    }

    // --- The dialogs -------------------------------------------------------------------------------------------------

    /**
     * The scene of the folder dialog the list asks, styled and laid out as it would be when shown, which gives its
     * buttons their skins. The list shows it only in a shown window, so a test answers it here without a window.
     */
    static Scene dialogScene(ChatList list) {
        CustomDialog dialog = list.folderDialog();
        assertNotNull(dialog, "the list asks no name");
        Scene scene = dialog.getStage().getScene();
        Parent root = scene.getRoot();
        root.applyCss();
        root.autosize();
        root.layout();
        return scene;
    }

    /** The name field of the folder dialog the list asks. */
    static TextField nameField(ChatList list) {
        return (TextField) dialogScene(list).getRoot().lookup(".custom-dialog-input");
    }

    /** Answers the folder dialog the list asks with a name, by its OK button, and lays the list out again. */
    static void answer(ChatList list, String name) {
        nameField(list).setText(name);
        button(dialogScene(list), "OK").fire();
        relayOut(list);
    }

    /** The texts of a dialog's buttons, from left to right. */
    static List<String> buttonTexts(Scene dialog) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(node -> ((Button) node).getText())
                .toList();
    }

    static Button button(Scene dialog, String text) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(Button.class::cast)
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button " + text + " in " + buttonTexts(dialog)));
    }
}
