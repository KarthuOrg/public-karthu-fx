package org.karthu.fx.chat;

import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;

import java.util.Map;

/**
 * The clipboard the chat view copies to: the system clipboard, which only {@link #SYSTEM} writes, or a recorder in the
 * tests, so that no test touches the clipboard of the machine it runs on. Used on the JavaFX application thread.
 */
interface ChatClipboard {

    /** The system clipboard. */
    ChatClipboard SYSTEM = new ChatClipboard() {

        @Override
        public void setContent(Map<DataFormat, Object> content) {
            Clipboard.getSystemClipboard().setContent(content);
        }

        @Override
        public String getString() {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            return clipboard.hasString() ? clipboard.getString() : null;
        }

        @Override
        public void clear() {
            Clipboard.getSystemClipboard().clear();
        }
    };

    /**
     * Puts a content on the clipboard in place of what it held, in each of its formats.
     *
     * @param content the content by its formats
     */
    void setContent(Map<DataFormat, Object> content);

    /**
     * Returns the plain text the clipboard holds.
     *
     * @return the text, null for none
     */
    String getString();

    /** Empties the clipboard. */
    void clear();
}
