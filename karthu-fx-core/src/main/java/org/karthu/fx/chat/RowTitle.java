package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.layout.HBox;
import javafx.scene.text.TextFlow;
import org.karthu.fx.form.line.HighlightLine;

/**
 * The title of a row of the chat list, a room's title or a folder's name: a highlight node of the list's search field
 * on one line, which a row too narrow for it cuts after the last whole character with an ellipsis, and the whole text
 * while it is cut, for the cell's tooltip. A row keeps one and gives it the next text as the tree reuses the row; each
 * new text is a new highlight node, which follows the search by itself.
 */
final class RowTitle {

    private final ChatList list;
    /** The row the title stands in. */
    private final HBox row;
    /** The title's place among the row's children. */
    private final int index;
    /** The whole text while the line cuts it, else null. */
    private final ReadOnlyStringWrapper cutText = new ReadOnlyStringWrapper(this, "cutText");
    /** The line of the title, null while the row shows none. */
    private HighlightLine line;
    /** The text the line shows. */
    private String text;

    RowTitle(ChatList list, HBox row, int index) {
        this.list = list;
        this.row = row;
        this.index = index;
    }

    /** Shows a text, or none for null. */
    void show(String text) {
        if (text != null && text.equals(this.text)) {
            return;
        }
        cutText.unbind();
        cutText.set(null);
        row.getChildren().remove(line);
        line = null;
        this.text = text;
        if (text != null) {
            TextFlow flow = list.tree().getSearchInput().highlight(text);
            flow.getStyleClass().add("chat-list-title");
            line = new HighlightLine(flow, text, "chat-list-title-ellipsis");
            // The navigation tree's look of a selected row reaches the line's runs and its ellipsis alike.
            line.getStyleClass().add("navigation-tree-text");
            cutText.bind(Bindings.when(line.cutProperty()).then(text).otherwise((String) null));
            row.getChildren().add(index, line);
        }
    }

    /** The whole text while the line cuts it, else null. */
    ReadOnlyStringProperty cutTextProperty() {
        return cutText.getReadOnlyProperty();
    }

    /** The whole text while the line cuts it, else null. */
    String getCutText() {
        return cutText.get();
    }
}
