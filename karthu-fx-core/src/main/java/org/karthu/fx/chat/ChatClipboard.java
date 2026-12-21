package org.karthu.fx.chat;

import javafx.scene.control.TextInputControl;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;

import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The clipboard the chat view copies to and the input pastes from: the system clipboard, which only {@link #SYSTEM}
 * reads and writes, or a recorder in the tests, so that no test touches the clipboard of the machine it runs on. Used
 * on the JavaFX application thread.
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
        public List<Path> getFiles() {
            return files(Clipboard.getSystemClipboard());
        }

        @Override
        public boolean hasImage() {
            return Clipboard.getSystemClipboard().hasImage();
        }

        @Override
        public Image getImage() {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            return clipboard.hasImage() ? clipboard.getImage() : null;
        }

        @Override
        public void pasteText(TextInputControl field, Runnable ownPaste) {
            ownPaste.run();
        }

        @Override
        public void clear() {
            Clipboard.getSystemClipboard().clear();
        }
    };

    /**
     * The files a clipboard or a drag holds as paths, in their order, folders among them; none when it holds no files
     * or a file that is no path on this platform.
     *
     * @param clipboard the clipboard, or the dragboard of a drag; null for none
     * @return the paths
     */
    static List<Path> files(Clipboard clipboard) {
        if (clipboard == null || !clipboard.hasFiles()) {
            return List.of();
        }
        List<Path> paths = new ArrayList<>();
        try {
            for (File file : clipboard.getFiles()) {
                paths.add(file.toPath());
            }
        } catch (InvalidPathException invalid) {
            return List.of();
        }
        return List.copyOf(paths);
    }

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

    /**
     * Returns the files the clipboard holds, as a file manager puts copied files there, folders among them.
     *
     * @return the paths in their order, none for none
     */
    List<Path> getFiles();

    /**
     * Tells whether the clipboard holds an image, without decoding it: an office program puts a picture beside every
     * copied text, which a paste of the text must not decode.
     *
     * @return true when it holds an image
     */
    boolean hasImage();

    /**
     * Returns the image the clipboard holds, as a screenshot tool or a copied picture puts it there, decoded, which
     * takes a while for a large one.
     *
     * @return the image, null for none, or for one that cannot be decoded
     */
    Image getImage();

    /**
     * Pastes the clipboard's text into a field in place of its selection: the system clipboard by the field's own
     * paste, JavaFX's, which reads the system clipboard and makes the paste a step of its own to undo.
     *
     * @param field    the field
     * @param ownPaste the field's own paste
     */
    void pasteText(TextInputControl field, Runnable ownPaste);

    /** Empties the clipboard. */
    void clear();
}
