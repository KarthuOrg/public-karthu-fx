package org.karthu.fx.chat;

import javafx.scene.control.TreeCell;

/**
 * A row of the chat list, by the kind of its value: a {@link RoomRow} for a {@link ChatRoom}, and nothing for a value
 * of another kind, such as a folder, which gets a row class of its own beside the room's. The cell keeps its row node
 * and gives it the next value as the tree reuses the cell; a screen reader names the row by the row node's accessible
 * text.
 */
final class ChatListCell extends TreeCell<Object> {

    private final RoomRow roomRow;

    ChatListCell(ChatList list) {
        roomRow = new RoomRow(list);
        // As wide as the tree, never wider: a long title wraps instead of scrolling the tree sideways, and the unread
        // badge stays at the row's right end.
        setPrefWidth(0);
    }

    @Override
    protected void updateItem(Object value, boolean empty) {
        super.updateItem(value, empty);
        setText(null);
        accessibleTextProperty().unbind();
        if (!empty && value instanceof ChatRoom room) {
            roomRow.show(room);
            setGraphic(roomRow);
            accessibleTextProperty().bind(roomRow.accessibleTextProperty());
        } else {
            roomRow.show(null);
            setGraphic(null);
            setAccessibleText(null);
        }
    }
}
