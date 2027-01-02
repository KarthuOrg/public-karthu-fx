package org.karthu.fx.form;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;

import java.util.Objects;

/**
 * Where in a field the reader was: the control that had the focus, and in a text the caret and what was marked. A
 * reader who gets their field back goes on from there. JavaFX marks the whole text instead, which the next key would
 * replace, and forgets the caret the moment the focus goes, so the place is noted as long as the reader is there.
 */
final class FormCaret {

    /**
     * A place in a text.
     *
     * @param text   what stood there
     * @param anchor where the mark begins
     * @param caret  where it ends, at the same place for no mark
     * @param atEnd  whether the caret stood behind the last character
     */
    private record Place(String text, int anchor, int caret, boolean atEnd) {
    }

    private final ChangeListener<Object> listener = (observable, before, now) -> note();
    /** The entry the reader is in, or was in last. */
    private FormEntry<?> entry;
    /** The control of the entry that had the focus. */
    private Node control;
    /** The text the reader types into there, null where there is none. */
    private TextInputControl text;
    private Place place;

    /** Returns the entry the reader is in, or was in last. */
    FormEntry<?> getEntry() {
        return entry;
    }

    /**
     * The focus came to a control of an entry. An icon beside the text of the same entry changes nothing: the reader
     * comes back to the text.
     */
    void follow(FormEntry<?> entry, Node control) {
        TextInputControl typedInto = textOf(control);
        if (entry == this.entry && typedInto == null) {
            return;
        }
        if (text != null) {
            text.textProperty().removeListener(listener);
            text.anchorProperty().removeListener(listener);
            text.caretPositionProperty().removeListener(listener);
        }
        this.entry = entry;
        this.control = control;
        text = typedInto;
        place = null;
        if (text != null) {
            text.textProperty().addListener(listener);
            text.anchorProperty().addListener(listener);
            text.caretPositionProperty().addListener(listener);
            note();
        }
    }

    /** Notes the place while the focus is there. What becomes of the caret afterwards is none of the reader's doing. */
    private void note() {
        Scene scene = control.getScene();
        if (scene != null && scene.getFocusOwner() == control) {
            place = placeIn(text);
        }
    }

    private static Place placeIn(TextInputControl text) {
        int caret = text.getCaretPosition();
        return new Place(text.getText(), text.getAnchor(), caret, caret == text.getLength());
    }

    /**
     * Notes where the reader is in a text, before the application changes it.
     *
     * @param control the control that has the focus, null while none has
     * @return brings them back there
     */
    static Runnable note(Node control) {
        TextInputControl text = textOf(control);
        if (text == null) {
            return () -> { };
        }
        Place before = placeIn(text);
        return () -> {
            if (!before.equals(placeIn(text))) {
                select(text, before);
            }
        };
    }

    /**
     * Puts the focus back into the entry the reader was in last, where they were in it. The control may be gone, as a
     * revealed password is, which is masked as the reader leaves it: then the entry's own takes the focus.
     */
    void giveBack() {
        Place before = place;
        Node target = entry.getFocusTarget();
        if (before != null) {
            control.requestFocus();
            if (hasFocus(control)) {
                target = control;
            }
        }
        target.requestFocus();
        TextInputControl now = textOf(target);
        if (before != null && now != null) {
            select(now, before);
        }
    }

    private boolean hasFocus(Node node) {
        Scene scene = entry.getRow().getScene();
        return scene != null && scene.getFocusOwner() == node;
    }

    /** In another text than before the marks would be around something the reader never marked. */
    private static void select(TextInputControl text, Place before) {
        if (Objects.equals(before.text(), text.getText())) {
            text.selectRange(before.anchor(), before.caret());
        } else {
            int end = text.getLength();
            text.positionCaret(before.atEnd() ? end : Math.min(before.caret(), end));
        }
    }

    /**
     * Returns the text a reader types into while a control has the focus.
     *
     * @param control the control, null while none has the focus
     * @return the control itself, or the editor of one that has one; null where nothing is typed
     */
    static TextInputControl textOf(Node control) {
        return switch (control) {
            case TextInputControl text -> text;
            case ComboBox<?> box when box.isEditable() -> box.getEditor();
            case DatePicker picker when picker.isEditable() -> picker.getEditor();
            case Spinner<?> spinner when spinner.isEditable() -> spinner.getEditor();
            case null, default -> null;
        };
    }
}
