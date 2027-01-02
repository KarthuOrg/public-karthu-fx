package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

/**
 * Whether the reader can change one entry. Its input knows one answer only, which comes of two: what the application
 * says of the entry, kept here, and what it says of the whole form. So the entry is as the application wants it again
 * once the form no longer stands in the way.
 */
final class EntryReadOnly {

    /** What the application says of the entry by itself. */
    private final BooleanProperty own;
    private final BooleanProperty input;
    /** Whether the whole form is read-only. */
    private boolean form;
    /** Whether the input is being told, which is not the application saying something of it. */
    private boolean telling;

    /**
     * Creates the answer for an entry, which is what its input says now.
     *
     * @param entry the entry, which hands the property out
     * @param input the property of its input
     */
    EntryReadOnly(FormEntry<?> entry, BooleanProperty input) {
        this.input = input;
        own = new SimpleBooleanProperty(entry, "readOnly", input.get());
        own.addListener((observable, before, now) -> tell());
        input.addListener((observable, before, now) -> inputChanged(now));
    }

    BooleanProperty ownProperty() {
        return own;
    }

    /** Returns whether the whole form is read-only. */
    boolean isFormReadOnly() {
        return form;
    }

    void setFormReadOnly(boolean readOnly) {
        form = readOnly;
        tell();
    }

    /** The application may also speak to the input itself, before it made the entry or later. */
    private void inputChanged(boolean now) {
        if (telling) {
            return;
        }
        if (!own.isBound()) {
            own.set(now);
        }
        tell();
    }

    private void tell() {
        if (input.isBound()) {
            return;
        }
        telling = true;
        try {
            input.set(own.get() || form);
        } finally {
            telling = false;
        }
    }
}
