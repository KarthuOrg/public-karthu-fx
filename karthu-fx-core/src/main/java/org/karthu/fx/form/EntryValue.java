package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.Property;
import javafx.beans.property.StringProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * What an entry holds: the value of its input and the typed value an application reads and sets, with the converter
 * between the two. It decides what nothing is in each of them.
 *
 * <p><b>Collections.</b> A list, a set or a map counts by what is in it ({@link Contents}). A control may set another
 * collection with each change, or keep an observable one and change what is in it. The entry does as the control: what
 * is in an observable collection of the control's own is changed, and no other collection takes its place, since the
 * control would not know that one.
 *
 * @param <V> the type of the input's value
 * @param <T> the type of the entry's value
 */
final class EntryValue<V, T> {

    /** What an input held at a moment: the object, and what was in it if it is a collection. */
    private record Snapshot(Object value, Object content) {
    }

    private final Property<V> held;
    /** Between the two types, null when they are one. */
    private final FormConverter<V, T> converter;
    /** What the input holds while it holds nothing: the empty text for a text, off for a switch, else null. */
    private final V nothing;

    /** The collection this entry set last, which is therefore none the control keeps a hold of. */
    private Object given;
    /** What runs when what the input holds changed. */
    private final List<Runnable> reactions = new ArrayList<>();
    /** Whether the entry changes the content of a collection, step by step, and whether a step was told. */
    private boolean writing;
    private boolean toldWhileWriting;

    /**
     * Creates the value of an input.
     *
     * @param input     the input
     * @param converter between the input's type and the entry's, null when they are one
     */
    EntryValue(FormInput<V> input, FormConverter<V, T> converter) {
        held = input.valueProperty();
        this.converter = converter;
        nothing = nothingOf(held);
    }

    @SuppressWarnings("unchecked")
    private static <V> V nothingOf(Property<V> held) {
        if (held instanceof StringProperty) {
            return (V) "";
        }
        return held instanceof BooleanProperty ? (V) Boolean.FALSE : null;
    }

    // --- The typed value -----------------------------------------------------------------------------

    /**
     * Returns the typed value of what the input holds. A collection is the application's own: a record that it goes
     * into does not change with the field.
     *
     * @return the value, null for nothing and for what the converter cannot read, the empty text for an empty text
     */
    @SuppressWarnings("unchecked")
    T typed() {
        V value = (V) Contents.own(held.getValue());
        if (converter == null) {
            // Without a converter the entry's type is the input's.
            return (T) (value == null ? nothing : value);
        }
        if (isNothing(value)) {
            return null;
        }
        try {
            return converter.read(value);
        } catch (IllegalArgumentException unreadable) {
            return null;
        }
    }

    /**
     * Has the input hold a typed value.
     *
     * @param value the value, null for nothing
     */
    @SuppressWarnings("unchecked")
    void setTyped(T value) {
        V now = value == null ? nothing : converter == null ? (V) value : converter.write(value);
        if (!isControlsOwn(held.getValue()) || !write(held.getValue(), now)) {
            give(Contents.own(now));
        }
    }

    // --- What the input holds ------------------------------------------------------------------------

    /** Returns what the input holds, as it is at this moment. */
    Object held() {
        V value = held.getValue();
        return new Snapshot(value, Contents.of(value));
    }

    /** Has the input hold what it {@linkplain #held() held} before. */
    void hold(Object before) {
        Snapshot was = (Snapshot) before;
        Object value = was.value();
        if (Contents.same(Contents.of(value), was.content())
                || isControlsOwn(value) && write(value, was.content())) {
            held.setValue(cast(value));
        } else {
            give(Contents.like(value, was.content()));
        }
    }

    private void give(Object value) {
        given = value;
        held.setValue(cast(value));
    }

    @SuppressWarnings("unchecked")
    private V cast(Object value) {
        return (V) value;
    }

    /** Whether a value is an observable collection that the control brought: it shows what is in this one. */
    private boolean isControlsOwn(Object value) {
        return Contents.isObservable(value) && value != given;
    }

    /** Changes the content of an observable collection, which is one change, however many steps it takes. */
    private boolean write(Object collection, Object content) {
        writing = true;
        try {
            return Contents.write(collection, content);
        } finally {
            writing = false;
            if (toldWhileWriting) {
                toldWhileWriting = false;
                changed();
            }
        }
    }

    // --- Changes -------------------------------------------------------------------------------------

    /**
     * Runs a reaction at every change of what the input holds: another value, and another content of an observable
     * collection. A collection that is not observable tells nobody what changes in it.
     *
     * @param reaction the reaction
     */
    void onChange(Runnable reaction) {
        reactions.add(reaction);
        if (reactions.size() > 1) {
            return;
        }
        held.addListener((observable, oldValue, newValue) -> changed());
        // A list, set or map property tells of its content by itself.
        if (!Contents.isObservable(held)) {
            new ContentListener().follow();
        }
    }

    private void changed() {
        if (writing) {
            toldWhileWriting = true;
        } else {
            List.copyOf(reactions).forEach(Runnable::run);
        }
    }

    /**
     * Listens to the content of the observable collection in the property, also after another one took its place. That
     * is heard by an invalidation: a change listener hears nothing of a collection that is equal to the one before.
     */
    private final class ContentListener {

        private final InvalidationListener content = observable -> changed();
        private Observable followed;

        void follow() {
            held.addListener((InvalidationListener) observable -> followHeld());
            followHeld();
        }

        private void followHeld() {
            Object value = held.getValue();
            Observable now = Contents.isObservable(value) ? (Observable) value : null;
            if (now != followed) {
                if (followed != null) {
                    followed.removeListener(content);
                }
                followed = now;
                if (followed != null) {
                    followed.addListener(content);
                }
            }
        }
    }

    // --- Same and nothing ----------------------------------------------------------------------------

    /**
     * Whether an input held the same at two moments: nothing, the empty text and an empty collection are the same.
     *
     * @param one   what it {@linkplain #held() held}
     * @param other what it held at another moment
     */
    static boolean same(Object one, Object other) {
        return Contents.same(((Snapshot) one).content(), ((Snapshot) other).content());
    }

    private static boolean isNothing(Object value) {
        return Contents.isNothing(value);
    }
}
