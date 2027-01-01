package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The exclamation sign beside a title of the chat list ({@code chat-list-important}), on a conversation with an
 * important message that waits for the reader and on a folded folder with such a conversation. It takes no room while it
 * does not show, and gives its meaning, <i>Important messages</i>, as a text: for the row's tooltip, since the cell
 * takes the pointer for the whole row, and for what a screen reader says of the row. Without a text for it the sign
 * shows alone.
 */
final class ListImportantSign extends FontIcon {

    private final ChatTexts texts;
    /** What the sign means while it shows and the chat has a text for it, else null. */
    private final ReadOnlyStringWrapper meaning = new ReadOnlyStringWrapper(this, "meaning");

    ListImportantSign(ChatTexts texts) {
        super(BootstrapIcons.EXCLAMATION_CIRCLE_FILL);
        this.texts = texts;
        getStyleClass().add("chat-list-important");
        setVisible(false);
        managedProperty().bind(visibleProperty());
    }

    /** Shows the sign or takes it away; called again when the texts change. */
    void show(boolean waits) {
        String text = texts.getImportantMessagesText();
        meaning.set(waits && text != null && !text.isBlank() ? text : null);
        setVisible(waits);
    }

    /** What the sign means while it shows and the chat has a text for it, else null. */
    ReadOnlyStringProperty meaningProperty() {
        return meaning.getReadOnlyProperty();
    }

    /** What the sign means while it shows and the chat has a text for it, else null. */
    String getMeaning() {
        return meaning.get();
    }
}
