package org.karthu.fx.form;

import javafx.beans.value.ObservableValue;
import org.karthu.fx.form.FormEntry.Held;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Hands the values of a form without <i>Save</i> to the application, one entry at a time. It decides when the
 * application hears of an entry: once what the entry gives is another value than the one the application has, the value
 * is right, and the reader is not in the middle of typing.
 */
final class FormApply {

    private final FormTexts texts;
    private final FormMode mode;
    private final FormRecord record;
    private final FormFocus focus;
    private final FormCheck check;
    private final Runnable refresh;
    private final ObservableValue<Consumer<FormEntry<?>>> handler;
    private final Runnable onTaken;
    private final FormLog log;
    private final List<FormEntry<?>> entries = new ArrayList<>();
    /** What the application has of each entry. Of a field that was hidden that is nothing, whatever stood in it. */
    private final Map<FormEntry<?>, Held> taken = new IdentityHashMap<>();
    /** The handler as it is asked for each entry: one that fails for one of them may work for another. */
    private final Map<FormEntry<?>, GuardedCall> guards = new IdentityHashMap<>();
    /** The entries that had an error when it was looked at last. */
    private List<FormEntry<?>> wrong = List.of();
    /** Whether the reader typed in the field they are in. */
    private boolean typing;
    /** Whether the form is built, or a record open: before that nothing applies. */
    private boolean begun;

    /**
     * Creates what hands the values over.
     *
     * @param texts   the form's texts
     * @param mode    whether changes apply at once
     * @param record  the record the form shows
     * @param focus   knows the field the reader is in
     * @param check   what is wrong with the fields
     * @param refresh has the fields show what is wrong with them now
     * @param handler the application's handler, null for none
     * @param onTaken runs after each value the application has taken
     * @param log     takes note of a handler that fails
     */
    FormApply(FormTexts texts, FormMode mode, FormRecord record, FormFocus focus, FormCheck check, Runnable refresh,
              ObservableValue<Consumer<FormEntry<?>>> handler, Runnable onTaken, FormLog log) {
        this.texts = texts;
        this.mode = mode;
        this.record = record;
        this.focus = focus;
        this.check = check;
        this.refresh = refresh;
        this.handler = handler;
        this.onTaken = onTaken;
        this.log = log;
    }

    /** Follows an entry. Added after the record, which knows of a change by the time it is looked at here. */
    void add(FormEntry<?> entry) {
        entries.add(entry);
        taken.put(entry, entry.givenOf(entry.snapshot()));
        guards.put(entry, new GuardedCall(
                "the handler of what was applied, for the field \"" + entry.getLabel() + "\"", log));
        entry.onChange(() -> changed(entry));
    }

    /** Another record shows: what it holds the application has. */
    void opened() {
        begun = true;
        saved(record.snapshot());
        wrong = check.wrong(entry -> true);
    }

    /** The application has what some entries, or all of them, held at a {@linkplain FormRecord#snapshot() snapshot}. */
    void saved(Map<FormEntry<?>, Held> stored) {
        stored.forEach((entry, held) -> taken.put(entry, entry.givenOf(held)));
    }

    /** The reader left the field they were in, or is about to leave the record: what they typed is their last word. */
    void left() {
        typing = false;
        run();
    }

    private void changed(FormEntry<?> entry) {
        if (record.isFilling()) {
            return;
        }
        if (focus.getCurrent() == entry) {
            // Nobody types while a variable stands in the field, and who just took it away is about to.
            typing = focus.isInText() && !entry.isChoosing() && entry.getVariable() == null;
        }
        run();
    }

    /**
     * Hands over every value that is ready. While the reader types nothing is, in the other fields neither: their
     * values may be right or wrong by what the reader has typed so far. Nor is it while a record is filled.
     */
    void run() {
        if (!begun || typing || record.isFilling() || !mode.appliesAtOnce()) {
            return;
        }
        reveal();
        for (FormEntry<?> next = nextReady(); next != null; next = nextReady()) {
            apply(next);
        }
    }

    /**
     * There is no <i>Save</i> that would tell the reader what is wrong, so they see it as soon as it is so: a value
     * that does not apply, and a field that became wrong by a change of another one.
     */
    private void reveal() {
        List<FormEntry<?>> now = check.wrong(entry -> true);
        boolean more = false;
        for (FormEntry<?> entry : now) {
            if (isNew(entry) || !wrong.contains(entry)) {
                more |= entry.getMessages().reveal();
            }
        }
        wrong = now;
        if (more) {
            refresh.run();
        }
    }

    private FormEntry<?> nextReady() {
        for (FormEntry<?> entry : entries) {
            if (isNew(entry) && !entry.getMessages().hasError()) {
                return entry;
            }
        }
        return null;
    }

    /** Whether an entry gives another value than the one the application has. */
    private boolean isNew(FormEntry<?> entry) {
        return !taken.get(entry).isSame(entry.givenOf(entry.snapshot()));
    }

    /**
     * The value is the saved one before the handler runs, which may change the entry, or others, and so come here
     * again. A handler that throws did not take it: the field says so, and the next change of it is the next try.
     */
    private void apply(FormEntry<?> entry) {
        int shown = record.getNumber();
        Held takenBefore = taken.put(entry, entry.givenOf(entry.snapshot()));
        Held savedBefore = record.setSaved(entry, entry.snapshot());
        Consumer<FormEntry<?>> application = handler.getValue();
        boolean took = application == null || guards.get(entry).ask(() -> {
            application.accept(entry);
            return true;
        }, false);
        if (took) {
            onTaken.run();
        } else if (shown == record.getNumber() && entry.isShown()) {
            // A hidden field could not say so, and would be tried for ever.
            taken.put(entry, takenBefore);
            record.setSaved(entry, savedBefore);
            entry.getMessages().setAnswer(FormTexts.filled(texts.getNotAppliedText()));
            refresh.run();
        }
        // Last, since whoever hears that nothing is changed any more may open another record.
        record.updateState();
    }
}
