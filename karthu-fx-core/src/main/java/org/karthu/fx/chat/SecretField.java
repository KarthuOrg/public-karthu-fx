package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * The field of a secret's value in the chat's input: a text area of several lines that shows one dot per character
 * while it is {@linkplain #maskedProperty() masked}, its line breaks kept, with the caret and the selection of a text
 * area, and the plain text while it is not.
 *
 * <p>The value lives in the field alone; the text area holds the dots. Every change the text area gets, typed, pasted
 * or deleted, passes its filter, which applies it to the value and hands the text area its dots, a dot for each
 * character and a line break for each line break. So the dots and the value have the same length, and the caret, the
 * selection and every change mean the same place in both. A change that would split a character of two UTF-16 units,
 * such as an emoji, takes the whole character; such a character shows two dots.
 *
 * <p>The field never puts its value on the clipboard: cut and copy do nothing, masked or not, and it has no context
 * menu. While it is masked, undo and redo do nothing either, since the text area would undo its dots past the filter.
 * Showing and masking set the text area's text anew, which also forgets what it could undo.
 */
final class SecretField extends TextArea {

    /** What a character of the value shows while it is masked. */
    static final char DOT = '•';

    private final BooleanProperty masked = new SimpleBooleanProperty(this, "masked", true);
    /** Counts the value's changes, so that the input follows the value without a property that holds it. */
    private final ReadOnlyIntegerWrapper revision = new ReadOnlyIntegerWrapper(this, "revision");
    /** The value: the text area's text while it is shown, else what the filter made of the changes. */
    private String value = "";
    /** Whether the field sets the text area's text itself, which the filter lets pass. */
    private boolean setting;

    SecretField() {
        getStyleClass().add("chat-secret-field");
        setTextFormatter(new TextFormatter<>(this::filter));
        textProperty().addListener((observable, before, now) -> {
            if (!isMasked() && !setting) {
                changeValue(now);
            }
        });
        masked.addListener((observable, before, now) -> showValue());
        addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, ContextMenuEvent::consume);
    }

    /** Whether the field shows dots in place of the value; true for a new field. */
    BooleanProperty maskedProperty() {
        return masked;
    }

    boolean isMasked() {
        return masked.get();
    }

    void setMasked(boolean masked) {
        this.masked.set(masked);
    }

    /** The value, as typed. */
    String getValue() {
        return value;
    }

    /** Puts another value into the field, the caret after it. */
    void setValue(String value) {
        changeValue(value == null ? "" : value);
        showValue();
        positionCaret(getLength());
    }

    /** Changes with every change of the value; it holds no part of the value. */
    ReadOnlyIntegerProperty revisionProperty() {
        return revision.getReadOnlyProperty();
    }

    /** Does nothing: the field never puts its value on the clipboard. */
    @Override
    public void cut() {
        // Nothing: the value never goes to the clipboard.
    }

    /** Does nothing: the field never puts its value on the clipboard. */
    @Override
    public void copy() {
        // Nothing: the value never goes to the clipboard.
    }

    /** Shows the value, as dots or as plain text, keeping the caret and the selection where they were. */
    private void showValue() {
        int anchor = getAnchor();
        int caret = getCaretPosition();
        setting = true;
        try {
            setText(isMasked() ? dots(value) : value);
        } finally {
            setting = false;
        }
        selectRange(Math.min(anchor, getLength()), Math.min(caret, getLength()));
    }

    /**
     * Applies a change of the text area to the value while the field is masked and hands the text area the change's
     * dots: the range widened so that it splits no character of two UTF-16 units, the inserted text with the line
     * breaks and the characters a text area keeps, the caret after it.
     */
    private TextFormatter.Change filter(TextFormatter.Change change) {
        if (setting || !isMasked() || !change.isContentChange()) {
            return change;
        }
        int start = change.getRangeStart();
        int end = change.getRangeEnd();
        if (splits(value, start)) {
            start--;
        }
        if (splits(value, end)) {
            end++;
        }
        String inserted = kept(change.getText());
        changeValue(value.substring(0, start) + inserted + value.substring(end));
        int after = start + inserted.length();
        change.setRange(start, end);
        change.setText(dots(inserted));
        change.selectRange(after, after);
        return change;
    }

    /** Undo and redo do nothing while the field is masked: the text area would undo its dots past the filter. */
    private void keyPressed(KeyEvent event) {
        if (isMasked() && event.isShortcutDown() && (event.getCode() == KeyCode.Z || event.getCode() == KeyCode.Y)) {
            event.consume();
        }
    }

    private void changeValue(String changed) {
        if (!changed.equals(value)) {
            value = changed;
            revision.set(revision.get() + 1);
        }
    }

    /** Whether a place in a text lies between the two UTF-16 units of one character. */
    private static boolean splits(String text, int place) {
        return place > 0 && place < text.length() && Character.isHighSurrogate(text.charAt(place - 1))
                && Character.isLowSurrogate(text.charAt(place));
    }

    /**
     * What a text area keeps of an inserted text: its line breaks as {@code \n}, tabs, and no other control
     * character.
     */
    static String kept(String text) {
        String lines = text.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder kept = new StringBuilder(lines.length());
        for (int i = 0; i < lines.length(); i++) {
            char c = lines.charAt(i);
            if (c == '\n' || c == '\t' || (c >= ' ' && c != '\u007f')) {
                kept.append(c);
            }
        }
        return kept.toString();
    }

    /** A dot for every character of a text, its line breaks kept. */
    static String dots(String text) {
        StringBuilder dots = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            dots.append(text.charAt(i) == '\n' ? '\n' : DOT);
        }
        return dots.toString();
    }
}
