package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.Property;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * What an entry holds: the value of its input and the typed value an application reads and sets, with the converter
 * between the two. It decides what nothing is in each of them.
 *
 * <p><b>Collections.</b> What the input holds as the entry is made decides once how a list, a set or a map is set. An
 * observable one is the control's own, which looks at what is in it: the entry changes that and puts no other in its
 * place. In every other input the value is replaced, always by a copy ({@link CollectionValues#copy(Object)}).
 *
 * @param <V> the type of the input's value
 * @param <T> the type of the entry's value
 */
final class EntryValue<V, T> {

    /** What a converter made of a value: the typed value, or why there is none. */
    private record Reading<T>(T value, IllegalArgumentException problem) {
    }

    private final Property<V> held;
    /** Between the two types, null when they are one. */
    private final FormConverter<V, T> converter;
    private final GuardedCall converterGuard;
    /** Whether the input holds a password, which may stand in what the converter says about it. */
    private final boolean secret;
    /** What counts when the converter has no words for the reader, as when it throws a {@code DateTimeException}. */
    private final Reading<T> failed =
            new Reading<>(null, new UnreadableValueException(FormTexts::getUnreadableText));
    /**
     * What the input holds while it holds nothing: the empty text for a text, off for a switch, an empty collection
     * for an input that began with one, else null.
     */
    private final Object nothing;
    /** Whether the input keeps an observable collection of the control's own. */
    private final boolean keeps;

    private final List<Runnable> reactions = new ArrayList<>();
    private final InvalidationListener listener = observable -> heldChanged();
    /** Weak, since an application's property may outlive the form. The entry, and so its form, holds the listener. */
    private final InvalidationListener weakListener = new WeakInvalidationListener(listener);
    /** The observable collection in the property that is listened to, null for none. */
    private Observable followed;
    /** Whether the entry is changing a collection, which is one change, however many steps it takes. */
    private boolean changing;

    /**
     * Creates the value of an input.
     *
     * @param label     the label of the field, for the log
     * @param input     the input
     * @param kind      its kind
     * @param converter between the input's type and the entry's, null when they are one
     * @param log       takes note of a converter that fails
     */
    EntryValue(String label, FormInput<V> input, InputKind kind, FormConverter<V, T> converter, FormLog log) {
        held = input.valueProperty();
        this.converter = converter;
        converterGuard = new GuardedCall("the converter of the field \"" + label + "\"", log);
        secret = kind.isSecret();
        nothing = nothingOf(held);
        keeps = CollectionValues.isObservable(held.getValue());
        // Not a change listener: that one compares with the value before, and a list that was changed in place and
        // then replaced by another with the same content is equal to it.
        held.addListener(weakListener);
        follow();
    }

    private static Object nothingOf(Property<?> held) {
        if (held instanceof StringProperty) {
            return "";
        }
        return held instanceof BooleanProperty ? Boolean.FALSE : CollectionValues.emptyLike(held.getValue());
    }

    // --- The typed value -----------------------------------------------------------------------------

    /**
     * Returns the typed value of what the input holds. A collection is the application's own.
     *
     * @return the value; for nothing, and for what the converter cannot read, null, or nothing as the input has it
     *         where there is no converter
     */
    T typed() {
        return typed(held());
    }

    @SuppressWarnings("unchecked")
    private T typed(Object value) {
        if (converter == null) {
            // Without a converter the entry's type is the input's.
            return (T) value;
        }
        return value == null || value.equals("") ? null : read((V) value).value();
    }

    /**
     * Returns what the rules are asked about: what the input holds.
     *
     * @param kind the kind of the input, for what it says about it by itself
     */
    ValueToCheck<T> toCheck(InputKind kind) {
        return toCheck(held(), kind.texts(MessageSeverity.ERROR), kind.texts(MessageSeverity.WARNING));
    }

    /**
     * Returns what the rules are asked about for something the input does not hold but could.
     *
     * @param value    what it would hold
     * @param errors   what the input would find wrong with it
     * @param warnings what the input would find unusual about it
     */
    ValueToCheck<T> toCheck(Object value, List<String> errors, List<String> warnings) {
        return new ValueToCheck<>(typed(value), problem(value), isMissing(value), errors, warnings);
    }

    /** Returns what the converter says; null for what it can read, and for nothing, as a text of blanks. */
    @SuppressWarnings("unchecked")
    private IllegalArgumentException problem(Object value) {
        return converter == null || CollectionValues.isNothing(value) || isBlank(value)
                ? null : read((V) value).problem();
    }

    private Reading<T> read(V value) {
        return converterGuard.ask(() -> {
            try {
                return new Reading<>(converter.read(value), null);
            } catch (IllegalArgumentException unreadable) {
                return hasWords(unreadable) ? new Reading<>(null, unreadable) : failed;
            }
        }, failed);
    }

    /**
     * Whether what a converter threw says something to the reader. The message of a subclass, such as a
     * {@code NumberFormatException}, is for a programmer and repeats the text.
     */
    private boolean hasWords(IllegalArgumentException unreadable) {
        return !secret && (unreadable.getClass() == IllegalArgumentException.class
                || unreadable instanceof UnreadableValueException);
    }

    /** Returns the typed value of an input that holds nothing. */
    @SuppressWarnings("unchecked")
    T empty() {
        return converter == null ? (T) CollectionValues.copy(nothing) : null;
    }

    /** Returns what the input holds while it holds nothing. */
    Object nothing() {
        return CollectionValues.copy(nothing);
    }

    /**
     * Whether the input still has to be filled in where that is asked for: it holds nothing or a text of blanks, or is
     * a switch that is off. Off is what a switch holds as nothing, while a No that was chosen in a list is an answer.
     */
    boolean isMissing() {
        return isMissing(held());
    }

    private boolean isMissing(Object value) {
        if (Boolean.FALSE.equals(nothing) && nothing.equals(value)) {
            return true;
        }
        T typed = typed(value);
        return CollectionValues.isNothing(typed) || isBlank(typed);
    }

    private static boolean isBlank(Object value) {
        return value instanceof String text && text.isBlank();
    }

    /**
     * Has the input hold a typed value.
     *
     * @param value the value, null for nothing
     */
    void setTyped(T value) {
        hold(value == null || converter == null ? value : converter.write(value));
    }

    // --- What the input holds ------------------------------------------------------------------------

    /** Returns what the input holds, as it is at this moment: no later change reaches it. */
    private Object held() {
        V value = held.getValue();
        return CollectionValues.copy(value == null ? nothing : value);
    }

    /**
     * Returns what the input holds, to be {@linkplain #same compared} and {@linkplain #restore held} again later. For a
     * date that is the date and not its text, which is another one once the input has another format.
     */
    Object snapshot() {
        T date = converter instanceof DateConverter ? typed() : null;
        return date == null ? held() : date;
    }

    /** Has the input hold again what it held at a {@link #snapshot()}. */
    @SuppressWarnings("unchecked")
    void restore(Object snapshot) {
        if (converter instanceof DateConverter && snapshot instanceof LocalDate) {
            setTyped((T) snapshot);
        } else {
            hold(snapshot);
        }
    }

    /**
     * Has the input hold a value.
     *
     * @param value the value, null for nothing
     */
    @SuppressWarnings("unchecked")
    private void hold(Object value) {
        // Copied first: it may be a view of the very collection that is changed.
        Object next = CollectionValues.copy(value == null ? nothing : value);
        V now = held.getValue();
        if (keeps && CollectionValues.isObservable(now)) {
            change(now, next);
            return;
        }
        if (keeps) {
            // The control put none, or one that tells of no change, in the place of its own.
            Object own = CollectionValues.emptyLike(nothing);
            CollectionValues.change(own, next);
            next = own;
        }
        held.setValue((V) next);
    }

    private void change(Object collection, Object content) {
        changing = true;
        try {
            CollectionValues.change(collection, content);
        } finally {
            changing = false;
            heldChanged();
        }
    }

    // --- Changes -------------------------------------------------------------------------------------

    /**
     * Runs a reaction at every change of what the input holds: another value, and another content of an observable
     * collection. A collection that is not observable tells nobody what changes in it, and an observable one nothing
     * of the collections in it.
     *
     * @param reaction the reaction
     */
    void onChange(Runnable reaction) {
        reactions.add(reaction);
    }

    private void heldChanged() {
        follow();
        if (!changing) {
            List.copyOf(reactions).forEach(Runnable::run);
        }
    }

    /** Listens to the observable collection in the property, and no more to the one before. */
    private void follow() {
        V value = held.getValue();
        Observable now = CollectionValues.isObservable(value) ? (Observable) value : null;
        if (now != followed) {
            if (followed != null) {
                followed.removeListener(weakListener);
            }
            followed = now;
            if (followed != null) {
                followed.addListener(weakListener);
            }
        }
    }

    // --- Same ----------------------------------------------------------------------------------------

    /**
     * Whether an input held the same at two moments: nothing, the empty text and an empty collection are the same.
     *
     * @param one   its {@linkplain #snapshot() snapshot}
     * @param other the snapshot of another moment
     */
    static boolean same(Object one, Object other) {
        return CollectionValues.same(one, other);
    }
}
