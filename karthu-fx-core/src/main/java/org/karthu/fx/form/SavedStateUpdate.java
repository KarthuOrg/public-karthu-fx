package org.karthu.fx.form;

import org.karthu.fx.form.FormEntry.Held;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Brings the saved state up to date once the application answered that it is done: with what the record held as the
 * application was asked to store it, and with whatever the answer sets itself.
 */
final class SavedStateUpdate {

    private final FormRecord record;
    private final FormCheck check;
    private final FormApply apply;
    private final FormFocus focus;
    private final FormLog log;
    private final Supplier<Clock> clock;

    /**
     * Creates the update for the answers of a form.
     *
     * @param record the record the form shows
     * @param check  what is wrong with the fields
     * @param apply  knows what the application has
     * @param focus  knows the control the reader is in
     * @param log    takes note of values that fail
     * @param clock  gives the time of the status
     */
    SavedStateUpdate(FormRecord record, FormCheck check, FormApply apply, FormFocus focus, FormLog log,
                     Supplier<Clock> clock) {
        this.record = record;
        this.check = check;
        this.apply = apply;
        this.focus = focus;
        this.log = log;
        this.clock = clock;
    }

    /**
     * The application stored the record. Did it open another one meanwhile, in its handler or with its answer, that one
     * shows as it was opened.
     *
     * @param asked  how the form was as it was asked
     * @param answer what it answered
     */
    void afterSave(RequestSnapshot asked, FormAnswer answer) {
        Map<FormEntry<?>, Held> given = take(asked, answer);
        int shown = record.getNumber();
        if (shown == asked.getRecord()) {
            Map<FormEntry<?>, Held> stored = new IdentityHashMap<>(asked.getHeld());
            stored.putAll(given);
            apply.saved(stored);
            check.stored(stored);
            record.saved(stored, LocalDateTime.now(clock.get()));
        } else {
            apply.saved(given);
            record.setSaved(given);
        }
        follow(shown, given);
    }

    /**
     * The application did something else with the record than to store it.
     *
     * @param asked  how the form was as it was asked
     * @param answer what it answered
     */
    void afterAction(RequestSnapshot asked, FormAnswer answer) {
        Map<FormEntry<?>, Held> given = take(asked, answer);
        if (!given.isEmpty()) {
            int shown = record.getNumber();
            apply.saved(given);
            record.setSaved(given);
            follow(shown, given);
            // A field that hides or shows by what was set applies, as by any other change.
            apply.run();
        }
    }

    /**
     * Has the answer set its values, and returns them. The reader keeps what they typed since the application was
     * asked, and in any case their place in the text they are in. A step that throws is logged and takes nothing from
     * what the application said: it is done.
     */
    private Map<FormEntry<?>, Held> take(RequestSnapshot asked, FormAnswer answer) {
        Runnable values = answer.getValues();
        if (values == null) {
            return Map.of();
        }
        GuardedCall guard = new GuardedCall("the values of an answer", log);
        Runnable guarded = () -> guard.ask(() -> {
            values.run();
            return null;
        }, null);
        Runnable back = FormCaret.note(focus.getControl());
        Map<FormEntry<?>, Held> given = record.take(asked.getHeld(), guarded);
        back.run();
        check.given(given);
        return given;
    }

    /** No field changed for the reader, but what the application says of them may go by what is saved now. */
    private void follow(int shown, Map<FormEntry<?>, Held> given) {
        record.refresh();
        if (shown == record.getNumber()) {
            // Again, now that it is known which fields show: of one that does not the application has nothing.
            apply.saved(given);
        }
    }
}
