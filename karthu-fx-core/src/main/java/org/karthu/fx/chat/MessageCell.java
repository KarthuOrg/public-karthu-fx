package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.layout.VBox;

/**
 * A row of the chat view's virtual list: it shows the message it is given on its card, and is given another as the
 * reader scrolls. The cell keeps one card for its whole life, so the list builds only as many cards as rows fit into
 * the visible area. Its card has the keyboard focus while the cell is the list's focused row and the list has the
 * focus. Above the card, the row of the oldest loaded message holds the row that tells about older messages
 * (loading, failed, or the start of the conversation), and the row of the first unread message the line <i>New
 * messages</i>.
 */
final class MessageCell extends ListCell<ChatMessage> {

    private final ChatView view;
    private final MessageCard card;
    /** The cell's content: the row about older messages, the unread line, and the card. */
    private final VBox box = new VBox() {
        /** As wide as the card wants: the rows above it never make the list wider. */
        @Override
        protected double computePrefWidth(double height) {
            return card.prefWidth(height);
        }
    };
    private final InvalidationListener lineListener = observable -> showLine();
    private Node olderRow;
    private Node line;
    private final InvalidationListener focusListener;

    MessageCell(ChatView view) {
        this.view = view;
        card = new MessageCard(view);
        box.getChildren().add(card);
        getStyleClass().add("chat-message-cell");
        setText(null);
        view.unreadLineProperty().addListener(new WeakInvalidationListener(lineListener));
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
        if (empty || message == null) {
            setGraphic(null);
            return;
        }
        showOlderRow(getIndex() == 0);
        showLine();
        setGraphic(box);
    }

    /** Puts the row about older messages above the card, or takes it away. */
    private void showOlderRow(boolean shown) {
        if (shown && olderRow == null) {
            olderRow = view.olderMessages().row();
        }
        if (olderRow != null) {
            if (shown && !box.getChildren().contains(olderRow)) {
                box.getChildren().add(0, olderRow);
            } else if (!shown) {
                box.getChildren().remove(olderRow);
            }
        }
    }

    /** Puts the line <i>New messages</i> right above the card of the first unread message, or takes it away. */
    private void showLine() {
        boolean shown = !isEmpty() && getItem() != null && getItem() == view.unreadLineProperty().get();
        if (shown && line == null) {
            line = new UnreadLine(view.getModel().getTexts());
        }
        if (line != null) {
            if (shown && !box.getChildren().contains(line)) {
                box.getChildren().add(box.getChildren().indexOf(card), line);
            } else if (!shown) {
                box.getChildren().remove(line);
            }
        }
    }

    /**
     * The top node of the row's part of its message, below the row about older messages: the unread line, else the
     * card; null while the row shows no message.
     */
    Node messagePart() {
        if (getGraphic() == null) {
            return null;
        }
        return line != null && box.getChildren().contains(line) ? line : card;
    }

    /** Never shows as selected: the list shows messages, not rows to choose. */
    @Override
    public void updateSelected(boolean selected) {
        super.updateSelected(false);
    }
}
