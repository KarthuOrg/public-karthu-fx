package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.Form;

/**
 * A form that shows one record of a kind after the other.
 *
 * @param <R> the kind of the records
 */
interface RecordForm<R extends NamedRecord> {

    /** Returns the form, the same on every call. */
    Form getForm();

    /** Opens a stored record. */
    void open(R stored);

    /** Opens a new record with the values the fields start with. */
    void openNew();

    /** Reads the record as the fields hold it, or with the value of one field alone. */
    R read(FieldValues<R> values);

    /** Returns a record as it can be read again: without a secret that whoever stores it keeps. */
    default R asGivenOut(R record) {
        return record;
    }
}
