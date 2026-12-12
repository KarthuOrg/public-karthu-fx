package org.karthu.fx.chat;

import javafx.scene.input.DataFormat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A clipboard for the chat view that records what the view puts on it, so that no test touches the clipboard of the
 * machine it runs on: every content put, with its formats, what it holds now, and how often the view cleared it. A
 * test copies something of its own with {@link #copyElsewhere(String)}, as another program would.
 */
final class TestClipboard implements ChatClipboard {

    /** Every content the view put, in order, each with its formats. */
    final List<Map<DataFormat, Object>> puts = new ArrayList<>();
    /** How often the view cleared the clipboard. */
    int clears;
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
    public void clear() {
        content = Map.of();
        clears++;
    }

    /** Another program puts a text on the clipboard. */
    void copyElsewhere(String text) {
        content = Map.of(DataFormat.PLAIN_TEXT, text);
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
