package org.karthu.fx.form;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import org.karthu.fx.form.FormEntry.Held;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The record a form shows: what its entries hold against what is saved. It decides which entries count as changed,
 * keeps the way back, and knows whether the record was stored at all and when it was saved last.
 */
final class FormRecord {

    /**
     * Where the record stands.
     *
     * @param stored  whether the application has it, false for a new one
     * @param changed the entries that show and differ from the saved state, in the form's order
     * @param savedAt when it was last saved since it was opened, null if it was not
     */
    record State(boolean stored, List<FormEntry<?>> changed, LocalDateTime savedAt) {

        /** Whether there is something to take back. */
        boolean isChanged() {
            return !changed.isEmpty();
        }

        /** Whether there is something to save: a change, or a new record as it is. */
        boolean isSavable() {
            return !stored || isChanged();
        }
    }

    /** Where the form stands as long as no record is opened. */
    private static final State NONE = new State(true, List.of(), null);

    private final List<FormEntry<?>> entries = new ArrayList<>();
    /** What each entry held as it joined the form: what it goes back to before a record is opened. */
    private final Map<FormEntry<?>, Held> initial = new IdentityHashMap<>();
    /** What counts as saved. */
    private Map<FormEntry<?>, Held> saved = new IdentityHashMap<>();
    private final ReadOnlyObjectWrapper<State> state =
            new ReadOnlyObjectWrapper<>(this, "state", NONE);
    /** What follows the values of the entries. */
    private final Runnable changed;
    /** Whether the entries are being filled: what counts is how they stand afterwards. */
    private boolean filling;
    /** How many records were opened. */
    private int number;

    /**
     * Creates a record without entries.
     *
     * @param changed runs whenever the entries may hold something else than before, once they all hold it
     */
    FormRecord(Runnable changed) {
        this.changed = changed;
    }

    /** Adds an entry. What it holds now is its initial value and counts as saved. */
    void add(FormEntry<?> entry) {
        entries.add(entry);
        initial.put(entry, entry.snapshot());
        saved.put(entry, entry.snapshot());
        entry.onChange(this::refresh);
    }

    /** Does something with every entry, in the order of the form. */
    void forEach(Consumer<FormEntry<?>> action) {
        entries.forEach(action);
    }

    /** Returns the number of the record that shows, which tells it from those shown before. */
    int getNumber() {
        return number;
    }

    /** Returns where the record stands. */
    State getState() {
        return state.get();
    }

    ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Shows another record: every entry goes back to its initial value, the application fills them, and that is the
     * saved state. When the function fails no record shows, as before the first one was opened.
     *
     * @param stored whether the application has the record already, false for a new one
     * @param fill   sets the record's values
     */
    void open(boolean stored, Runnable fill) {
        int opening = ++number;
        // First of all: what the application is asked while its record comes in may depend on which one it is.
        state.set(new State(stored, List.of(), null));
        if (opening != number) {
            // Whoever heard of it opened another one, which shows by now.
            return;
        }
        try {
            fill(() -> {
                restore(initial);
                fill.run();
            });
        } catch (RuntimeException | Error failure) {
            // Half a record could be saved over the whole one.
            fill(() -> restore(initial));
            state.set(NONE);
            throw failure;
        } finally {
            saved = snapshot();
            changed.run();
        }
    }

    /** Returns what every entry holds now. */
    Map<FormEntry<?>, Held> snapshot() {
        Map<FormEntry<?>, Held> held = new IdentityHashMap<>();
        for (FormEntry<?> entry : entries) {
            held.put(entry, entry.snapshot());
        }
        return held;
    }

    /**
     * The application stored what the entries held at a {@linkplain #snapshot() snapshot}: that is the saved state, and
     * what an entry was changed to since counts as changed.
     */
    void saved(Map<FormEntry<?>, Held> stored, LocalDateTime time) {
        saved = stored;
        state.set(new State(true, changed(), time));
    }

    /**
     * The application sets values that are saved already, such as a number it gave the record. That is no change of the
     * reader's, who keeps what they changed since the application was asked.
     *
     * @param asked  what every entry held as the application was asked
     * @param values sets the values
     * @return what it set, by the entries; what each of them is saved with, whatever it holds for the reader. Nothing
     *         when it opened another record, which is as it should be
     */
    Map<FormEntry<?>, Held> take(Map<FormEntry<?>, Held> asked, Runnable values) {
        Map<FormEntry<?>, Held> given = new IdentityHashMap<>();
        fill(() -> {
            Map<FormEntry<?>, Held> before = snapshot();
            Map<FormEntry<?>, Integer> timesSet = new IdentityHashMap<>();
            entries.forEach(entry -> timesSet.put(entry, entry.getTimesSet()));
            int shown = number;
            values.run();
            if (number != shown) {
                return;
            }
            Map<FormEntry<?>, Held> kept = snapshot();
            for (FormEntry<?> entry : entries) {
                // Counted too, since the reader may have typed just what the application sets.
                if (entry.getTimesSet() != timesSet.get(entry) || !entry.isSame(before.get(entry))) {
                    given.put(entry, kept.get(entry));
                }
                if (!before.get(entry).isSame(asked.get(entry))) {
                    kept.put(entry, before.get(entry));
                }
            }
            restore(kept);
        });
        return given;
    }

    /** Some entries are saved with other values than before, which the {@linkplain #updateState() state} follows. */
    void setSaved(Map<FormEntry<?>, Held> given) {
        saved.putAll(given);
    }

    /**
     * The application takes one entry by itself, whatever becomes of the others. The {@linkplain #updateState() state}
     * follows once it has: whoever hears of that may open another record.
     *
     * @param entry the entry
     * @param held  what it holds, which counts as saved from now on
     * @return what counted as saved before
     */
    Held setSaved(FormEntry<?> entry, Held held) {
        return saved.put(entry, held);
    }

    /** Brings back the saved state. */
    void discard() {
        fill(() -> restore(saved));
        refresh();
    }

    /**
     * Has every entry hold again what it held. Twice, since an application may have one field follow another: as the
     * one goes back, the other, back already, would follow it away.
     */
    private void restore(Map<FormEntry<?>, Held> held) {
        for (int pass = 0; pass < 2; pass++) {
            for (FormEntry<?> entry : entries) {
                entry.restore(held.get(entry));
            }
        }
    }

    /** Changes the entries without a look at each change. */
    private void fill(Runnable change) {
        filling = true;
        try {
            change.run();
        } finally {
            filling = false;
        }
    }

    /** Returns whether the entries are being filled, which is no change of any of them. */
    boolean isFilling() {
        return filling;
    }

    /** An entry holds something else, or other rules go for it: looks again at what follows, and at what is changed. */
    void refresh() {
        if (!filling) {
            try {
                changed.run();
            } finally {
                // Whatever failed there: a change nobody knows of is one the reader loses.
                updateState();
            }
        }
    }

    /** Looks again at which entries differ from what is saved. */
    void updateState() {
        State before = state.get();
        state.set(new State(before.stored(), changed(), before.savedAt()));
    }

    private List<FormEntry<?>> changed() {
        List<FormEntry<?>> changed = new ArrayList<>();
        for (FormEntry<?> entry : entries) {
            if (entry.isShown() && !entry.isSame(saved.get(entry))) {
                changed.add(entry);
            }
        }
        return List.copyOf(changed);
    }
}
