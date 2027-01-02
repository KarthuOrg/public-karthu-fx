package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.TextInputControl;
import org.karthu.fx.form.FormEntry.Held;

import java.util.Map;

/**
 * How a form was as the application was asked: where the reader was and what the fields held. The answer may take a
 * while, and the reader can go on meanwhile. Only whoever still waits is taken to what the answer is about: the next
 * key of a reader who types on would otherwise replace the text of another field.
 */
final class RequestSnapshot {

    private final FormFocus focus;
    /** The tab in front. */
    private final FormTab tab;
    /** The control that had the focus, in a field, on a button or somewhere else in the window. */
    private final Node place;
    /** What was typed there, which may be no field of the form; null where nobody types. */
    private final String typed;
    private final int record;
    private final Map<FormEntry<?>, Held> held;

    /**
     * Notes where the reader is now.
     *
     * @param focus  knows which control has the focus
     * @param record the {@linkplain FormRecord#getNumber() number} of the record the reader asked about, which is
     *               another than the one that shows if the handler opened one
     * @param held   what every entry holds
     */
    RequestSnapshot(FormFocus focus, int record, Map<FormEntry<?>, Held> held) {
        this.focus = focus;
        this.record = record;
        this.tab = focus.getTab();
        this.place = focus.getControl();
        this.typed = typedInto(place);
        this.held = held;
    }

    /** Returns the number of the record the reader asked about. */
    int getRecord() {
        return record;
    }

    /** Returns what every entry held as the application was asked. */
    Map<FormEntry<?>, Held> getHeld() {
        return held;
    }

    /** Returns whether the reader is where they were, and nothing was typed or chosen since. */
    boolean isReaderWaiting() {
        return focus.getTab() == tab && focus.getControl() == place
                && (typed == null || typed.equals(typedInto(place)))
                && held.entrySet().stream().allMatch(entry -> entry.getKey().isSame(entry.getValue()));
    }

    private static String typedInto(Node control) {
        TextInputControl text = FormCaret.textOf(control);
        return text == null ? null : text.getText();
    }
}
