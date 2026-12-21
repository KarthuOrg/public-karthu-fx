package org.karthu.fx.chat;

import javafx.scene.control.TextInputControl;
import javafx.scene.image.Image;
import javafx.scene.input.DataFormat;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A clipboard for the chat view that records what the view puts on it and holds what a test copies, so that no test
 * touches the clipboard of the machine it runs on: every content put, with its formats, what it holds now, how often
 * the view cleared it and how often it took the image. A test copies something of its own with
 * {@link #copyElsewhere(String)} or {@link #copyElsewhere(Map)}, as another program would, which the input then
 * pastes.
 */
final class TestClipboard implements ChatClipboard {

    /** Every content the view put, in order, each with its formats. */
    final List<Map<DataFormat, Object>> puts = new ArrayList<>();
    /** How often the view cleared the clipboard. */
    int clears;
    /** How often the view took the clipboard's image, which decodes it on the system clipboard. */
    int imageReads;
    private Map<DataFormat, Object> content = Map.of();

    /** Puts a new clipboard on a view and returns it. */
    static TestClipboard on(ChatView view) {
        TestClipboard clipboard = new TestClipboard();
        view.setClipboard(clipboard);
        return clipboard;
    }

    @Override
    public void setContent(Map<DataFormat, Object> content) {
        this.content = new LinkedHashMap<>(content);
        puts.add(this.content);
    }

    @Override
    public String getString() {
        return content.get(DataFormat.PLAIN_TEXT) instanceof String text ? text : null;
    }

    @Override
    public List<Path> getFiles() {
        if (!(content.get(DataFormat.FILES) instanceof List<?> files)) {
            return List.of();
        }
        return files.stream().map(file -> ((File) file).toPath()).toList();
    }

    @Override
    public boolean hasImage() {
        return content.get(DataFormat.IMAGE) instanceof Image;
    }

    @Override
    public Image getImage() {
        imageReads++;
        return content.get(DataFormat.IMAGE) instanceof Image image ? image : null;
    }

    /** Puts the text it holds in place of the field's selection, as the field's own paste puts the system's. */
    @Override
    public void pasteText(TextInputControl field, Runnable ownPaste) {
        String text = getString();
        if (text != null) {
            field.replaceSelection(text);
        }
    }

    @Override
    public void clear() {
        content = Map.of();
        clears++;
    }

    /** Another program puts a text on the clipboard. */
    void copyElsewhere(String text) {
        content = Map.of(DataFormat.PLAIN_TEXT, text);
    }

    /**
     * Another program puts a content on the clipboard, in each of its formats: files as a list of {@link java.io.File},
     * an image, text, as a file manager or a browser does.
     */
    void copyElsewhere(Map<DataFormat, Object> copied) {
        content = new LinkedHashMap<>(copied);
    }

    /** The plain texts the view put, in order. */
    List<String> texts() {
        return puts.stream().map(put -> (String) put.get(DataFormat.PLAIN_TEXT)).toList();
    }

    /** What the clipboard holds now. */
    Map<DataFormat, Object> content() {
        return content;
    }
}
