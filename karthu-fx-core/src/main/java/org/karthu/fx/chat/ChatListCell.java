package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;

/**
 * A row of the chat list, by the kind of its value: a {@link RoomRow} for a {@link ChatRoom}, a {@link FolderRow} for a
 * {@link ChatFolder}. The cell keeps its row nodes and gives them the next value as the tree reuses the cell; a screen
 * reader names the row by the row node's accessible text. While the row cuts its title, the cell's tooltip shows the
 * whole title.
 */
final class ChatListCell extends TreeCell<Object> {

    private final RoomRow roomRow;
    private final FolderRow folderRow;
    /** The whole title of a row that cuts it. */
    private final Tooltip titleTip = new Tooltip();

    ChatListCell(ChatList list) {
        roomRow = new RoomRow(list);
        folderRow = new FolderRow(list);
        // As wide as the tree, never wider: a long title is cut with an ellipsis instead of scrolling the tree
        // sideways, and the unread badge stays at the row's right end.
        setPrefWidth(0);
        InvalidationListener cut = observable -> showTitleTip();
        roomRow.title().cutTextProperty().addListener(cut);
        folderRow.title().cutTextProperty().addListener(cut);
        // A folder's row shows whether its item is unfolded: during a search the cell gets the copy's item of the same
        // folder.
        treeItemProperty().addListener(observable -> {
            if (!isEmpty() && getItem() instanceof ChatFolder folder) {
                folderRow.show(folder, getTreeItem());
            }
        });
    }

    @Override
    protected void updateItem(Object value, boolean empty) {
        super.updateItem(value, empty);
        setText(null);
        accessibleTextProperty().unbind();
        if (!empty && value instanceof ChatRoom room) {
            folderRow.show(null, null);
            roomRow.show(room);
            setGraphic(roomRow);
            accessibleTextProperty().bind(roomRow.accessibleTextProperty());
        } else if (!empty && value instanceof ChatFolder folder) {
            roomRow.show(null);
            folderRow.show(folder, getTreeItem());
            setGraphic(folderRow);
            accessibleTextProperty().bind(folderRow.accessibleTextProperty());
        } else {
            roomRow.show(null);
            folderRow.show(null, null);
            setGraphic(null);
            setAccessibleText(null);
        }
        showTitleTip();
    }

    /** Shows the whole title in the tooltip while the shown row cuts it, else no tooltip. */
    private void showTitleTip() {
        String whole = getGraphic() == roomRow ? roomRow.title().getCutText()
                : getGraphic() == folderRow ? folderRow.title().getCutText() : null;
        titleTip.setText(whole);
        setTooltip(whole == null ? null : titleTip);
    }
}
