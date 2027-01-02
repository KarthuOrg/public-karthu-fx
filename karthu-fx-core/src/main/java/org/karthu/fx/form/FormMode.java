package org.karthu.fx.form;

import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

/**
 * What a reader can do with the record of a form as a whole. It decides whether there is something like saving at all.
 */
final class FormMode {

    private final BooleanProperty readOnly;
    private final BooleanProperty footerVisible;

    /**
     * Creates the mode of a form whose reader changes the record and saves it.
     *
     * @param form the form, which hands the properties out
     */
    FormMode(Form form) {
        readOnly = new SimpleBooleanProperty(form, "readOnly", false);
        footerVisible = new SimpleBooleanProperty(form, "footerVisible", true);
    }

    /** Whether nobody can change the record. */
    BooleanProperty readOnlyProperty() {
        return readOnly;
    }

    boolean isReadOnly() {
        return readOnly.get();
    }

    /** Whether the form has a footer, with <i>Save</i> in it. */
    BooleanProperty footerVisibleProperty() {
        return footerVisible;
    }

    boolean isFooterVisible() {
        return footerVisible.get();
    }

    /** Returns whether the reader saves what they changed, or takes it back. */
    boolean offersSave() {
        return footerVisible.get() && !readOnly.get();
    }

    /** Returns whether the application takes each change by itself, since there is no <i>Save</i>. */
    boolean appliesAtOnce() {
        return !footerVisible.get() && !readOnly.get();
    }

    /** Returns everything the answers here depend on. */
    Observable[] dependencies() {
        return new Observable[] {readOnly, footerVisible};
    }

    /** Runs a reaction whenever the mode is another one. */
    void onChange(Runnable reaction) {
        // Change listeners: an invalidation of a bound property says nothing of whether it is another value.
        readOnly.addListener((observable, before, now) -> reaction.run());
        footerVisible.addListener((observable, before, now) -> reaction.run());
    }
}
