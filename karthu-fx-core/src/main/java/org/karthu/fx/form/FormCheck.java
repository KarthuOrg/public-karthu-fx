package org.karthu.fx.form;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import org.karthu.fx.form.FormEntry.Held;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Asks everything the application decides about the fields: first which of them show, then what is wrong with each. It
 * asks about all of them at once, since a condition or a rule may read any other field.
 */
final class FormCheck {

    private final FormTexts texts;
    private final List<FormVariable> variables;
    private final Consumer<FormEntry<?>> hiding;
    private final List<FormEntry<?>> entries = new ArrayList<>();
    private final ReadOnlyIntegerWrapper warnings = new ReadOnlyIntegerWrapper(this, "warnings", 0);
    private final ReadOnlyBooleanWrapper required = new ReadOnlyBooleanWrapper(this, "required", false);

    /**
     * Creates a check without entries.
     *
     * @param texts     the form's texts
     * @param variables the application's variables, as they are at each run
     * @param hiding    hears of each field that is about to hide, once those that are to show do
     */
    FormCheck(FormTexts texts, List<FormVariable> variables, Consumer<FormEntry<?>> hiding) {
        this.texts = texts;
        this.variables = variables;
        this.hiding = hiding;
    }

    void add(FormEntry<?> entry) {
        entries.add(entry);
    }

    /** Asks the conditions and the rules, and has every field show the answer. */
    void run() {
        decideWhatShows();
        entries.forEach(entry -> entry.judge(variables, texts));
        warnings.set(count(entries, MessageSeverity.WARNING));
        required.set(entries.stream().anyMatch(entry -> entry.isShown() && entry.isRequired()));
    }

    private void decideWhatShows() {
        List<FormEntry<?>> changed = new ArrayList<>();
        // A field that hides gives the empty value, which may be what another condition reads. In the order of the
        // form once is mostly enough. Conditions that turn each other around come to no end, so there is one.
        boolean again = true;
        for (int pass = 0; again && pass <= entries.size(); pass++) {
            again = false;
            for (FormEntry<?> entry : entries) {
                if (entry.decideWhetherShown()) {
                    again = true;
                    changed.add(entry);
                }
            }
        }
        // What shows comes before what hides, so that the focus of a field that hides can go to one that shows now.
        List<FormEntry<?>> hidden = changed.stream().filter(entry -> !entry.isShown()).toList();
        changed.stream().filter(FormEntry::isShown).forEach(FormEntry::updateRow);
        hidden.forEach(hiding);
        hidden.forEach(FormEntry::updateRow);
    }

    /**
     * The reader asks for something that needs fields to be right: each of them that shows tells what is wrong, from
     * the next run on, and what the application answered before no longer stands in the way.
     */
    void reveal(Predicate<FormEntry<?>> needed) {
        entries.forEach(entry -> entry.getMessages().forgetAnswer());
        entries.stream().filter(FormEntry::isShown).filter(needed).forEach(entry -> entry.getMessages().ask());
    }

    /**
     * The application stored the record: what is wrong is held back again in every field that still holds what was
     * stored, unless there is something wrong with it already.
     *
     * @param stored what every entry held as the application was asked
     */
    void stored(Map<FormEntry<?>, Held> stored) {
        entries.stream().filter(entry -> entry.isSame(stored.get(entry)))
                .forEach(entry -> entry.getMessages().stored());
    }

    /**
     * The application set fields itself: what may be wrong with them is none of the reader's doing, and held back where
     * they see it in place of their own.
     *
     * @param given what it set, by the entries
     */
    void given(Map<FormEntry<?>, Held> given) {
        given.forEach((entry, held) -> {
            if (entry.isSame(held)) {
                entry.getMessages().given();
            }
        });
    }

    /** Another record shows: what is wrong is held back again, from the next run on. */
    void forget() {
        entries.forEach(entry -> entry.getMessages().forget());
    }

    /** Returns those of the needed fields that have an error, whether the reader sees it or not. */
    List<FormEntry<?>> wrong(Predicate<FormEntry<?>> needed) {
        return entries.stream().<FormEntry<?>>filter(entry -> entry.getMessages().hasError()).filter(needed).toList();
    }

    /** Returns those of some entries that are the form's, in the form's order. */
    List<FormEntry<?>> inOrder(Collection<FormEntry<?>> some) {
        return entries.stream().<FormEntry<?>>filter(some::contains).toList();
    }

    /** Counts the fields of which the reader sees a message of a severity. */
    static int count(Collection<FormEntry<?>> entries, MessageSeverity severity) {
        return (int) entries.stream().filter(entry -> entry.getMessages().shows(severity)).count();
    }

    /** The number of fields of which the reader sees a warning. */
    ReadOnlyIntegerProperty warningsProperty() {
        return warnings.getReadOnlyProperty();
    }

    /** Whether a field shows that has to be filled in. */
    ReadOnlyBooleanProperty requiredProperty() {
        return required.getReadOnlyProperty();
    }
}
