package org.karthu.fx.form;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.ObservableSet;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

/**
 * What is in a value that is a collection, a list, a set or a map: a form compares by that, and shares no collection
 * with the application or a control that gets another with each value. It goes for the collections in a collection too;
 * every other entry is taken as it is, as a value that does not change.
 */
final class CollectionValues {

    private CollectionValues() {
    }

    /** Whether a value is nothing a reader filled in: null, the empty text or an empty collection. */
    static boolean isNothing(Object value) {
        return switch (value) {
            case null -> true;
            case String text -> text.isEmpty();
            case Collection<?> collection -> collection.isEmpty();
            case Map<?, ?> map -> map.isEmpty();
            default -> false;
        };
    }

    /** Whether a value is a collection that tells of every change in it. */
    static boolean isObservable(Object value) {
        return value instanceof ObservableList<?> || value instanceof ObservableSet<?>
                || value instanceof ObservableMap<?, ?>;
    }

    /**
     * Whether two values are the same: a list by its order, a set and a map regardless of one, their entries by
     * {@code equals}, whatever a sorted one goes by. Nothing, the empty text and an empty collection are the same.
     */
    static boolean same(Object one, Object other) {
        return isNothing(one) ? isNothing(other) : Objects.equals(plain(one), plain(other));
    }

    /** Returns a value with classes of collections that compare by what is in them, as a queue does not. */
    private static Object plain(Object value) {
        return switch (value) {
            case Set<?> set -> filled(new HashSet<>(), set, CollectionValues::plain);
            case Collection<?> others -> filled(new ArrayList<>(), others, CollectionValues::plain);
            case Map<?, ?> map -> filled(new HashMap<>(), map, CollectionValues::plain);
            case null, default -> value;
        };
    }

    /**
     * Returns a collection of a collection's kind with nothing in it: an observable one for an observable one, a sorted
     * one with the same order, and else a usual list, set or map.
     *
     * @param value the collection
     * @return the empty collection, or null for a value that is no collection
     */
    @SuppressWarnings("unchecked")
    static Object emptyLike(Object value) {
        return switch (value) {
            case ObservableList<?> list -> FXCollections.observableArrayList();
            case ObservableSet<?> set -> FXCollections.observableSet(new LinkedHashSet<>());
            case ObservableMap<?, ?> map -> FXCollections.observableMap(new LinkedHashMap<>());
            case EnumSet<?> set -> {
                EnumSet<?> empty = set.clone();
                empty.clear();
                yield empty;
            }
            case SortedSet<?> set -> new TreeSet<>(((SortedSet<Object>) set).comparator());
            case Set<?> set -> new LinkedHashSet<>();
            case LinkedList<?> list -> new LinkedList<>();
            case Deque<?> deque -> new ArrayDeque<>();
            case Collection<?> others -> new ArrayList<>();
            case EnumMap<?, ?> map -> {
                EnumMap<?, ?> empty = map.clone();
                empty.clear();
                yield empty;
            }
            case SortedMap<?, ?> map -> new TreeMap<>(((SortedMap<Object, Object>) map).comparator());
            case Map<?, ?> map -> new LinkedHashMap<>();
            case null, default -> null;
        };
    }

    /**
     * Returns a copy of a collection, of its {@linkplain #emptyLike(Object) kind}, that nobody else has. Any other
     * value is returned as it is.
     */
    static Object copy(Object value) {
        Object copy = emptyLike(value);
        return copy == null ? value : filled(copy, value, CollectionValues::copy);
    }

    @SuppressWarnings("unchecked")
    private static Object filled(Object collection, Object source, UnaryOperator<Object> each) {
        if (source instanceof Map<?, ?> map) {
            map.forEach((key, value) ->
                    ((Map<Object, Object>) collection).put(each.apply(key), each.apply(value)));
        } else {
            ((Collection<?>) source).forEach(entry -> ((Collection<Object>) collection).add(each.apply(entry)));
        }
        return collection;
    }

    /**
     * Changes what is in an observable collection, and touches nothing if that is the same already.
     *
     * @param target  the observable collection
     * @param content what is in it afterwards, a collection of its kind that does not change with the target
     * @throws UnsupportedOperationException when the target is for reading only
     */
    @SuppressWarnings("unchecked")
    static void change(Object target, Object content) {
        if (same(target, content)) {
            return;
        }
        // What goes is asked of a hash set or map: a sorted one takes entries for the same that are not equal.
        if (target instanceof Map<?, ?> map) {
            Map<Object, Object> wanted = new LinkedHashMap<>((Map<?, ?>) content);
            map.keySet().retainAll(wanted.keySet());
            ((Map<Object, Object>) map).putAll(wanted);
        } else if (target instanceof Set<?> set) {
            Set<Object> wanted = new LinkedHashSet<>((Collection<?>) content);
            set.retainAll(wanted);
            ((Set<Object>) set).addAll(wanted);
        } else {
            ((ObservableList<Object>) target).setAll((Collection<?>) content);
        }
    }
}
