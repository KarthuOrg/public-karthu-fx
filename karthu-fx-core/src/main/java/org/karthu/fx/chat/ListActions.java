package org.karthu.fx.chat;

import javafx.event.ActionEvent;
import javafx.event.EventTarget;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * What the reader does with the folders of the chat list: making a folder with the folder button, moving rooms and
 * folders by dragging their rows, moving them, renaming and deleting folders through the rows' context menu
 * ({@code chat-list-menu}), and asking a folder's name; and with the rooms: <i>New room</i> by the header button, the
 * context menu and the command while the host offers it, which asks for a name and the persons to invite in a
 * {@link PersonsDialog}, and the actions the host gives for a room in the list, such as <i>Remove from list</i>, in its
 * context menu. The list keeps one. Every change of the folders goes through {@link ChatList#change(Runnable)}, which
 * writes the layout.
 *
 * <p>A name is asked in a {@link CustomDialog} that the list opens with {@link CustomDialog#show()}, so nothing waits
 * for the answer, and only while the list lies in a shown window. Elsewhere, as in the tests, it is built and asked
 * without showing, and answered through its buttons.
 */
final class ListActions {

    private static final String DROP_BEFORE = "chat-drop-before";
    private static final String DROP_INTO = "chat-drop-into";
    private static final String DROP_END = "chat-drop-end";

    private final ChatList list;
    private final ChatModel model;
    private final Button newFolderButton;
    private final Button newRoomButton;
    /** The window of the dialog of a new room the list asks at the moment; null while it asks none. */
    private Stage newRoomDialog;
    /** Runs the rooms' actions in the list, and asks first for those that ask. */
    private final ActionDialogs actionDialogs;
    /** The rows' context menu, filled for a row before it opens. */
    private final ContextMenu menu = new ContextMenu();
    /** The folder dialog the list asks at the moment; null while it asks none. */
    private CustomDialog dialog;
    /** The value of the row being dragged, a room or a folder; null while none is. */
    private Object dragged;
    /** The row that shows where a drop goes, null for none. */
    private TreeCell<?> markedRow;

    ListActions(ChatList list) {
        this.list = list;
        this.model = list.getModel();
        actionDialogs = new ActionDialogs(model);
        ChatTexts texts = model.getTexts();
        newFolderButton = new Button();
        ChatFx.iconButton(newFolderButton, "chat-new-folder", BootstrapIcons.FOLDER_PLUS,
                texts.newFolderTooltipTextProperty());
        newFolderButton.setOnAction(event -> askName(texts.getNewFolderTitleText(), "",
                name -> list.change(() -> list.folders().newFolder(list.folders().top, name))));
        newRoomButton = new Button();
        ChatFx.iconButton(newRoomButton, "chat-new-room", BootstrapIcons.PENCIL_SQUARE,
                texts.newRoomTooltipTextProperty());
        newRoomButton.visibleProperty().bind(list.onNewRoomProperty().isNotNull());
        newRoomButton.managedProperty().bind(newRoomButton.visibleProperty());
        newRoomButton.setOnAction(event -> askNewRoom());
        TreeView<Object> view = list.tree().getTreeView();
        menu.getStyleClass().add("chat-list-menu");
        view.setContextMenu(menu);
        // A filter: the request comes from a node of a row, which the tree view's cells hold.
        view.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::menuRequested);
        view.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
        // On the navigation tree, around the tree view: ahead of the tree view's own filters, which select on a press.
        list.tree().addEventFilter(MouseEvent.MOUSE_PRESSED, this::pressed);
        list.tree().addEventFilter(MouseEvent.DRAG_DETECTED, this::dragDetected);
        list.tree().addEventFilter(MouseEvent.MOUSE_DRAGGED, this::dragged);
        list.tree().addEventFilter(MouseEvent.MOUSE_RELEASED, this::released);
    }

    /** The folder button of the list's header: it makes a folder at the top level. */
    Button newFolderButton() {
        return newFolderButton;
    }

    /** The button New room of the list's header, shown while the host offers it. */
    Button newRoomButton() {
        return newRoomButton;
    }

    // --- Dragging ----------------------------------------------------------------------------------------------------

    /**
     * A press on a row. The secondary button's is consumed before the tree sees it, so that a right click neither
     * selects the row nor opens its room, and only opens the row's menu. Any press ends a drag that lost its release.
     */
    private void pressed(MouseEvent event) {
        endDrag();
        if (event.getButton() == MouseButton.SECONDARY && rowAround(event.getTarget()) != null) {
            event.consume();
        }
    }

    /**
     * A drag detected on a row of a room or a folder with the primary button: the row is dragged. The press has opened
     * the room, or selected the folder, as any press does. No drag gesture of JavaFX's own starts, so every event of
     * the gesture goes on to the pressed row, and the list finds the row under the pointer itself.
     */
    private void dragDetected(MouseEvent event) {
        TreeCell<?> cell = rowAround(event.getTarget());
        if (event.isPrimaryButtonDown() && cell != null
                && (cell.getItem() instanceof ChatRoom || cell.getItem() instanceof ChatFolder)) {
            dragged = cell.getItem();
        }
    }

    /** The pointer moves while a row is dragged: the row under it shows where a drop goes. */
    private void dragged(MouseEvent event) {
        if (dragged != null) {
            mark(dropAt(event));
        }
    }

    /**
     * The release that ends a drag: the dragged room or folder goes where the drop goes, and the release is consumed,
     * since the rows under it may hold other rooms now.
     */
    private void released(MouseEvent event) {
        if (dragged == null || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        Object value = dragged;
        Drop drop = dropAt(event);
        endDrag();
        event.consume();
        if (drop != null) {
            Object entry = entryOf(value);
            list.change(() -> {
                ListLayout layout = list.folders();
                if (drop.into() != null) {
                    if (layout.moveInto(entry, drop.into())) {
                        ListLayout.reveal(drop.into());
                    }
                } else {
                    layout.moveBefore(entry, entryOf(drop.before()));
                }
            });
        }
    }

    /** Ends a drag, if one is under way, and takes the marks of the drop away. */
    private void endDrag() {
        dragged = null;
        mark(null);
    }

    /**
     * Where a drop of the dragged row at the pointer goes, null where it would go nowhere: on the upper third of a
     * folder's row before the folder, on the rest of it into the folder, on a room's row before the room, below the
     * last row into the top level; nowhere outside the tree view, and nowhere a folder would go into itself or a
     * folder inside it, or a row before itself.
     */
    private Drop dropAt(MouseEvent event) {
        TreeView<Object> view = list.tree().getTreeView();
        Point2D point = new Point2D(event.getSceneX(), event.getSceneY());
        if (!view.localToScene(view.getLayoutBounds()).contains(point)) {
            return null;
        }
        ListLayout layout = list.folders();
        Object entry = entryOf(dragged);
        TreeCell<?> cell = rowAt(point);
        if (cell == null) {
            return new Drop(null, null, layout.top);
        }
        Object target = cell.getItem();
        if (target == dragged) {
            return null;
        }
        Point2D local = cell.sceneToLocal(point);
        if (target instanceof ChatFolder folder && local.getY() >= cell.getHeight() / 3) {
            return layout.mayGoInto(entry, folder) ? new Drop(cell, null, folder) : null;
        }
        ChatFolder level = layout.parentOf(entryOf(target));
        if (level == null) {
            // A room the layout does not name lies at the top level.
            level = layout.top;
        }
        return layout.mayGoInto(entry, level) ? new Drop(cell, target, null) : null;
    }

    /** Marks where a drop goes: the row before or into which it goes, or the tree view for the top level's end. */
    private void mark(Drop drop) {
        if (markedRow != null) {
            markedRow.getStyleClass().removeAll(DROP_BEFORE, DROP_INTO);
            markedRow = null;
        }
        TreeView<Object> view = list.tree().getTreeView();
        view.getStyleClass().remove(DROP_END);
        if (drop == null) {
            return;
        }
        if (drop.row() == null) {
            view.getStyleClass().add(DROP_END);
        } else {
            markedRow = drop.row();
            markedRow.getStyleClass().add(drop.into() != null ? DROP_INTO : DROP_BEFORE);
        }
    }

    /** The shown row of the tree at a point of the scene, null for none, as below the last row. */
    private TreeCell<?> rowAt(Point2D point) {
        TreeView<Object> view = list.tree().getTreeView();
        for (Node node : view.lookupAll(".tree-cell")) {
            if (node instanceof TreeCell<?> cell && !cell.isEmpty() && cell.getTreeView() == view && shown(cell, view)
                    && cell.localToScene(cell.getLayoutBounds()).contains(point)) {
                return cell;
            }
        }
        return null;
    }

    /** Whether a node and every parent up to the given one are visible. */
    private static boolean shown(Node node, Node upTo) {
        for (Node at = node; at != null && at != upTo; at = at.getParent()) {
            if (!at.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /** The layout's entry of a row's value: a room's id, or the folder. */
    private static Object entryOf(Object value) {
        return value instanceof ChatRoom room ? room.getId() : value;
    }

    /**
     * Where a drop goes: before the value of a row, a room or a folder, on its level, or into a folder or the top
     * level; the row that shows it, null for the end of the top level.
     */
    private record Drop(TreeCell<?> row, Object before, ChatFolder into) {
    }

    // --- The context menu --------------------------------------------------------------------------------------------

    /**
     * Fills the rows' context menu for a request from a row, and shows it at the pointer, or for a request from the
     * keyboard, for the row with the keyboard focus, and shows it at that row; only in a shown window. A room's menu
     * ends with the room's actions in the list and <i>New room...</i>, a folder's has neither, since a new room would
     * not land in the folder. A request from no row, as from below the last one, opens the list's own menu, which
     * holds <i>New room...</i> alone, while the host offers it, and else no menu.
     */
    private void menuRequested(ContextMenuEvent event) {
        event.consume();
        TreeCell<?> cell = rowAround(event.getTarget());
        if (cell == null && event.isKeyboardTrigger()) {
            cell = focusedRow();
        }
        Object value = cell == null ? null : cell.getItem();
        List<MenuItem> entries = new ArrayList<>();
        if (value instanceof ChatFolder folder) {
            entries.addAll(folderEntries(folder));
        } else if (value instanceof ChatRoom room) {
            entries.addAll(roomEntries(room.getId()));
            if (!room.getListActions().isEmpty()) {
                entries.add(new SeparatorMenuItem());
                entries.addAll(listActionEntries(room));
            }
            if (list.getOnNewRoom() != null) {
                entries.addAll(List.of(new SeparatorMenuItem(), newRoomEntry()));
            }
        } else if (list.getOnNewRoom() != null) {
            entries.add(newRoomEntry());
        } else {
            return;
        }
        menu.getItems().setAll(entries);
        if (ChatFx.showingWindow(list) == null) {
            return;
        }
        Node anchor = value == null ? list.tree().getTreeView() : cell;
        if (event.isKeyboardTrigger()) {
            Bounds bounds = anchor.localToScreen(anchor.getLayoutBounds());
            double y = value == null ? bounds.getMinY() : bounds.getMaxY();
            menu.show(anchor, bounds.getMinX() + bounds.getWidth() / 4, y);
        } else {
            menu.show(anchor, event.getScreenX(), event.getScreenY());
        }
    }

    /** The entry <i>New room...</i>, which asks for a new room. */
    private MenuItem newRoomEntry() {
        MenuItem newRoom = new MenuItem(model.getTexts().getNewRoomText());
        newRoom.setOnAction(chosen -> askNewRoom());
        return newRoom;
    }

    /**
     * The menu key, and Shift+F10, request the context menu of the row with the keyboard focus, as the platform does on
     * Windows; JavaFX on Linux turns neither into a request.
     */
    private void keyPressed(KeyEvent event) {
        if (ChatFx.isMenuKey(event)) {
            event.consume();
            ChatFx.requestMenu(list.tree().getTreeView());
        }
    }

    /**
     * The entries for a room, by its id: <i>Move to folder</i> with every folder by its path, the one the room lies in
     * disabled, <i>New folder...</i> and <i>Remove from folder</i>, disabled where they would change nothing.
     */
    private List<MenuItem> roomEntries(String id) {
        ChatTexts texts = model.getTexts();
        ListLayout layout = list.folders();
        ChatFolder parent = layout.parentOf(id);
        ChatFolder in = parent == null ? layout.top : parent;
        Menu move = new Menu(texts.getMoveToFolderText());
        for (ChatFolder folder : layout.folders()) {
            MenuItem entry = moveEntry(ListLayout.path(folder), id, folder);
            entry.setDisable(folder == in);
            move.getItems().add(entry);
        }
        move.setDisable(move.getItems().stream().allMatch(MenuItem::isDisable));
        MenuItem newFolder = new MenuItem(texts.getNewFolderText());
        newFolder.setOnAction(event -> askName(texts.getNewFolderTitleText(), "", name -> list.change(() -> {
            ListLayout now = list.folders();
            now.moveInto(id, now.newFolder(now.top, name));
        })));
        MenuItem remove = new MenuItem(texts.getRemoveFromFolderText());
        remove.setDisable(in == layout.top);
        remove.setOnAction(event -> list.change(() -> list.folders().moveInto(id, list.folders().top)));
        return List.of(move, newFolder, remove);
    }

    /**
     * The entries for a folder: <i>Move folder to</i> with <i>Top level</i> while it lies in a folder and every folder
     * but itself, those inside it and the one it lies in; <i>Rename...</i>, <i>Delete</i>, <i>New folder inside...</i>
     * and <i>New folder at the top level...</i>.
     */
    private List<MenuItem> folderEntries(ChatFolder folder) {
        ChatTexts texts = model.getTexts();
        ListLayout layout = list.folders();
        Menu move = new Menu(texts.getMoveFolderToText());
        if (folder.parent != layout.top) {
            move.getItems().addAll(moveEntry(texts.getTopLevelText(), folder, layout.top), new SeparatorMenuItem());
        }
        for (ChatFolder other : layout.folders()) {
            if (other != folder.parent && !ListLayout.isWithin(other, folder)) {
                move.getItems().add(moveEntry(ListLayout.path(other), folder, other));
            }
        }
        if (!move.getItems().isEmpty() && move.getItems().getLast() instanceof SeparatorMenuItem) {
            move.getItems().removeLast();
        }
        move.setDisable(move.getItems().isEmpty());
        MenuItem rename = new MenuItem(texts.getRenameFolderText());
        rename.setOnAction(event -> askName(texts.getRenameFolderTitleText(), folder.getName(), name -> {
            if (list.change(() -> folder.nameProperty().set(list.folders().holds(folder) ? name : folder.getName()))) {
                list.searchAgain();
            }
        }));
        MenuItem delete = new MenuItem(texts.getDeleteFolderText());
        delete.setOnAction(event -> list.change(() -> list.folders().delete(folder)));
        MenuItem inside = new MenuItem(texts.getNewFolderInsideText());
        inside.setOnAction(event -> askName(texts.getNewFolderTitleText(), "", name -> list.change(() -> {
            if (list.folders().holds(folder)) {
                list.folders().newFolder(folder, name);
                ListLayout.reveal(folder);
            }
        })));
        MenuItem top = new MenuItem(texts.getNewTopLevelFolderText());
        top.setOnAction(event -> askName(texts.getNewFolderTitleText(), "",
                name -> list.change(() -> list.folders().newFolder(list.folders().top, name))));
        return List.of(move, new SeparatorMenuItem(), rename, delete, new SeparatorMenuItem(), inside, top);
    }

    /** An entry that moves a room's id or a folder into a folder, or the top level, and unfolds it. */
    private MenuItem moveEntry(String text, Object entry, ChatFolder to) {
        MenuItem item = new MenuItem(text);
        item.setOnAction(event -> list.change(() -> {
            if (list.folders().moveInto(entry, to)) {
                ListLayout.reveal(to);
            }
        }));
        return item;
    }

    /** The row of the tree around a node, null for none or an empty one. */
    private TreeCell<?> rowAround(EventTarget target) {
        TreeView<Object> view = list.tree().getTreeView();
        for (Node node = target instanceof Node start ? start : null; node != null && node != view;
             node = node.getParent()) {
            if (node instanceof TreeCell<?> cell) {
                return cell.isEmpty() || cell.getTreeView() != view ? null : cell;
            }
        }
        return null;
    }

    /** The row with the tree's keyboard focus while it shows, else null. */
    private TreeCell<?> focusedRow() {
        TreeView<Object> view = list.tree().getTreeView();
        int index = view.getFocusModel().getFocusedIndex();
        for (Node node : view.lookupAll(".tree-cell")) {
            if (node instanceof TreeCell<?> cell && cell.getIndex() == index && cell.isVisible() && !cell.isEmpty()) {
                return cell;
            }
        }
        return null;
    }

    // --- Asking a name -----------------------------------------------------------------------------------------------

    /**
     * Asks the reader for a folder's name, and hands it, without the whitespace around it, to what follows once they
     * confirm it; a name of whitespace only, and Cancel, end the question without it.
     */
    void askName(String title, String name, Consumer<String> then) {
        ChatTexts texts = model.getTexts();
        Window window = ChatFx.showingWindow(list);
        CustomDialog asked = new CustomDialog.Builder(DialogType.INPUT)
                .owner(window)
                .title(title)
                .headerText(texts.getFolderNameText())
                .inputDefaultValue(name)
                .okButtonText(texts.getFolderOkText())
                .cancelButtonText(texts.getFolderCancelText())
                .build();
        Stage stage = asked.getStage();
        // The dialog sets its answer and then closes its window, by a button and by Enter in the field. A showing
        // window hides at once, before the action reaches it, and a window that never showed only hears the action:
        // whichever comes first answers the question, once. The window's close button answers Cancel.
        stage.addEventHandler(ActionEvent.ACTION, event -> answered(asked, then));
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> answered(asked, then));
        dialog = asked;
        if (window != null) {
            asked.show();
        }
    }

    /**
     * The reader answered a folder dialog: what follows gets the name, if they confirmed one. A dialog answers once,
     * the question it asked ends with it.
     */
    private void answered(CustomDialog asked, Consumer<String> then) {
        if (dialog != asked) {
            return;
        }
        dialog = null;
        String name = asked.getInputValue();
        if (asked.getResult() == DialogResult.OK && name != null && !name.isBlank()) {
            then.accept(name.strip());
        }
    }

    /** The folder dialog asked at the moment, null while none: the tests' seam, since they show no window. */
    CustomDialog dialog() {
        return dialog;
    }

    // --- New room ----------------------------------------------------------------------------------------------------

    /**
     * Asks the reader for a new room's name and the persons to invite, from those the host gives, and hands both to
     * the host's handler of the moment once they create it; nothing while the host offers no new room. A dialog still
     * open gives way to the new one.
     */
    void askNewRoom() {
        if (list.getOnNewRoom() == null) {
            return;
        }
        ChatTexts texts = model.getTexts();
        Window window = ChatFx.showingWindow(list);
        Stage[] stage = new Stage[1];
        PersonsDialog asked = new PersonsDialog(window, "chat-new-room-dialog", texts.getNewRoomTitleText(),
                texts.getNameText(), texts.getInvitePersonsText(), List.copyOf(list.getNewRoomPersons()), texts,
                texts.getCreateRoomText(), (name, persons) -> {
                    BiConsumer<String, List<ChatPerson>> handler = list.getOnNewRoom();
                    if (handler != null) {
                        handler.accept(name, persons);
                    }
                }, () -> {
                    if (newRoomDialog == stage[0]) {
                        newRoomDialog = null;
                    }
                });
        stage[0] = asked.stage();
        Stage before = newRoomDialog;
        newRoomDialog = stage[0];
        if (before != null) {
            before.close();
        }
        if (window != null) {
            stage[0].show();
        }
    }

    /**
     * The entries of the actions the host gives for a room in the list, each with the action's text: they run the
     * action, after a question over the list's window for an action that asks, and are disabled while the stage of one
     * of them runs.
     */
    private List<MenuItem> listActionEntries(ChatRoom room) {
        ActionDialogs.Buttons set = new ActionDialogs.Buttons(room, "list");
        List<MenuItem> entries = new ArrayList<>();
        for (ChatAction action : room.getListActions()) {
            MenuItem entry = new MenuItem(action.text());
            entry.disableProperty().bind(actionDialogs.waiting(set));
            entry.setOnAction(chosen -> actionDialogs.run(action, ChatFx.showingWindow(list), set));
            entries.add(entry);
        }
        return entries;
    }

    /** The window of the dialog a room's action in the list asks at the moment, null while none: the tests' seam. */
    Stage actionDialog() {
        return actionDialogs.dialog();
    }

    /** The window of the dialog of a new room asked at the moment, null while none: the tests' seam. */
    Stage newRoomDialog() {
        return newRoomDialog;
    }
}
