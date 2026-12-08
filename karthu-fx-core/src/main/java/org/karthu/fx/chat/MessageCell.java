package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.scene.control.ListCell;

/**
 * A row of the chat view's virtual list: it shows the message it is given on its card, and is given another as the
 * reader scrolls. The cell keeps one card for its whole life, so the list builds only as many cards as rows fit into
 * the visible area. Its card has the keyboard focus while the cell is the list's focused row and the list has the
 * focus.
 */
final class MessageCell extends ListCell<ChatMessage> {

    private final MessageCard card;
    private final InvalidationListener focusListener;

    MessageCell(ChatView view) {
        card = new MessageCard(view);
        getStyleClass().add("chat-message-cell");
        setText(null);
        focusListener = observable -> card.setKeyboardFocus(isFocused() && view.listFocused().getValue());
        focusedProperty().addListener(focusListener);
        // Weakly: the view outlives the cells its list lets go.
        view.listFocused().addListener(new WeakInvalidationListener(focusListener));
    }

    /** The card of the cell. */
    MessageCard card() {
        return card;
    }

    @Override
    protected void updateItem(ChatMessage message, boolean empty) {
        super.updateItem(message, empty);
        card.show(empty ? null : message);
        setGraphic(empty || message == null ? null : card);
    }

    /** Never shows as selected: the list shows messages, not rows to choose. */
    @Override
    public void updateSelected(boolean selected) {
        super.updateSelected(false);
    }
}
