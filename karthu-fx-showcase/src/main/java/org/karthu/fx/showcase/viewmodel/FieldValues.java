package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.FormEntry;

import java.util.Objects;
import java.util.function.Function;

/**
 * Where a form takes the values of a record from: each from its field, as <i>Save</i> does, or from one field alone,
 * as in a form without its footer, whose other fields may hold what is wrong or half typed.
 *
 * @param <R> the kind of the record
 */
final class FieldValues<R> {

    /** The one field that counts, null for all of them. */
    private final FormEntry<?> applied;
    /** The record the other values come from. */
    private final R before;

    private FieldValues(FormEntry<?> applied, R before) {
        this.applied = applied;
        this.before = before;
    }

    /** Takes every value from its field. */
    static <R> FieldValues<R> ofAll() {
        return new FieldValues<>(null, null);
    }

    /**
     * Takes one value from its field.
     *
     * @param applied the entry of that field
     * @param before  the record as it is, which has the others
     */
    static <R> FieldValues<R> ofOne(FormEntry<?> applied, R before) {
        return new FieldValues<>(Objects.requireNonNull(applied, "applied"), Objects.requireNonNull(before, "before"));
    }

    /**
     * Returns a value of the record.
     *
     * @param entry  the entry that holds it
     * @param stored where it stands in a record
     * @param <T>    the type of the value
     */
    <T> T of(FormEntry<T> entry, Function<? super R, ? extends T> stored) {
        return takes(entry) ? entry.getValue() : stored.apply(before);
    }

    /**
     * Returns the variable a value comes from, null for none.
     *
     * @param entry  the entry that holds its name
     * @param stored where it stands in a record
     */
    String variableOf(FormEntry<?> entry, Function<? super R, String> stored) {
        return takes(entry) ? entry.getVariable() : stored.apply(before);
    }

    private boolean takes(FormEntry<?> entry) {
        return applied == null || applied == entry;
    }
}
