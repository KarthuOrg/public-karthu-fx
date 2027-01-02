package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.Form;

/**
 * A form that shows one record of a kind after the other.
 *
 * @param <C> the kind of the records
 */
interface ConnectionForm<C extends Connection> {

    /** Returns the form, the same on every call. */
    Form getForm();

    /** Opens a stored record. */
    void open(C connection);

    /** Opens a new record with the values the fields start with. */
    void openNew();
}
