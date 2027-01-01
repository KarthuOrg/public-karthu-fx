package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.Property;
import javafx.beans.property.StringProperty;

import java.util.Objects;

/**
 * What an entry holds: the value of its input and the typed value an application reads and sets, with the converter
 * between the two. It decides what nothing is in each of them.
 *
 * @param <V> the type of the input's value
 * @param <T> the type of the entry's value
 */
final class EntryValue<V, T> {

    private final Property<V> held;
    /** Between the two types, null when they are one. */
    private final FormConverter<V, T> converter;
    /** What the input holds while it holds nothing: the empty text for a text, off for a switch, else null. */
    private final V nothing;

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

    /**
     * Returns the typed value of what the input holds.
     *
     * @return the value, null for nothing and for what the converter cannot read, the empty text for an empty text
     */
    @SuppressWarnings("unchecked")
    T typed() {
        V value = held.getValue();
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
        if (value == null) {
            held.setValue(nothing);
        } else {
            held.setValue(converter == null ? (V) value : converter.write(value));
        }
    }

    /** Returns what the input holds. */
    V held() {
        return held.getValue();
    }

    /** Has the input hold what it {@linkplain #held() held} before. */
    @SuppressWarnings("unchecked")
    void hold(Object before) {
        held.setValue((V) before);
    }

    /** Runs a reaction at every change of what the input holds. */
    void onChange(Runnable reaction) {
        held.addListener((observable, oldValue, newValue) -> reaction.run());
    }

    /** Whether two values an input held are the same: nothing and the empty text are. */
    static boolean same(Object one, Object other) {
        return isNothing(one) ? isNothing(other) : Objects.equals(one, other);
    }

    private static boolean isNothing(Object value) {
        return value == null || "".equals(value);
    }
}
