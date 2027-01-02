package org.karthu.fx.form;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.ObservableSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * What is in a value that is a collection, a list, a set or a map, apart from the collection itself: a form compares
 * and brings back what was in it, while the object may change under it or be the control's own. The entries themselves
 * are taken as they are, as values that do not change. Every other value is its own content.
 */
final class Contents {

    private Contents() {
    }

    /** Returns what is in a value now, which no later change of the value reaches: a copy, or the value itself. */
    static Object of(Object value) {
        return switch (value) {
            case Map<?, ?> map -> new LinkedHashMap<>(map);
            case Set<?> set -> new LinkedHashSet<>(set);
            case Collection<?> others -> new ArrayList<>(others);
            case null, default -> value;
        };
    }

    /**
     * Whether two contents are the same: a list by its order, a set and a map regardless of one. Nothing, the empty
     * text and an empty collection are the same.
     */
    static boolean same(Object one, Object other) {
        return isNothing(one) ? isNothing(other) : Objects.equals(one, other);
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
     * Changes what is in an observable collection. Only what differs is touched, and nothing if it is the same already.
     *
     * @param target  the observable collection
     * @param content what is in it afterwards, a collection of its kind, or null for nothing
     * @return whether the collection could be changed; one that is for reading only, or of another kind, stays as it is
     */
    @SuppressWarnings("unchecked")
    static boolean write(Object target, Object content) {
        if (same(of(target), of(content))) {
            return true;
        }
        try {
            if (target instanceof ObservableMap<?, ?> map) {
                if (content != null && !(content instanceof Map<?, ?>)) {
                    return false;
                }
                Map<?, ?> wanted = content == null ? Map.of() : (Map<?, ?>) content;
                map.keySet().retainAll(wanted.keySet());
                ((Map<Object, Object>) map).putAll(wanted);
                return true;
            }
            if (content != null && !(content instanceof Collection<?>)) {
                return false;
            }
            Collection<?> wanted = content == null ? List.of() : (Collection<?>) content;
            if (target instanceof ObservableList<?> list) {
                ((ObservableList<Object>) list).setAll(wanted);
            } else {
                ((Set<Object>) target).retainAll(wanted);
                ((Set<Object>) target).addAll(wanted);
            }
            return true;
        } catch (UnsupportedOperationException forReadingOnly) {
            return false;
        }
    }

    /**
     * Returns a collection of the same class with the same content, so that whoever has the one does not change the
     * other: of the observable ones and of the JDK's that can be changed. Any other value is returned as it is, an
     * immutable collection among them: a class this does not know cannot be made again.
     */
    static Object own(Object value) {
        return switch (value) {
            case ObservableList<?> list -> FXCollections.observableArrayList(list);
            case ObservableSet<?> set -> FXCollections.observableSet(new LinkedHashSet<>(set));
            case ObservableMap<?, ?> map -> FXCollections.observableMap(new LinkedHashMap<>(map));
            case ArrayList<?> list -> list.clone();
            case LinkedList<?> list -> list.clone();
            case HashSet<?> set -> set.clone();
            case TreeSet<?> set -> set.clone();
            case EnumSet<?> set -> set.clone();
            case HashMap<?, ?> map -> map.clone();
            case TreeMap<?, ?> map -> map.clone();
            case EnumMap<?, ?> map -> map.clone();
            case null, default -> value;
        };
    }

    /**
     * Returns another collection of a collection's kind with a content, for one that was changed in place: of its class
     * where {@link #own(Object)} knows it, else a plain list, set or map.
     */
    @SuppressWarnings("unchecked")
    static Object like(Object kind, Object content) {
        Object made = own(kind);
        if (made == kind) {
            return switch (kind) {
                case SortedSet<?> set -> filled(new TreeSet<>(((SortedSet<Object>) set).comparator()), content);
                case SortedMap<?, ?> map -> filled(new TreeMap<>(((SortedMap<Object, Object>) map).comparator()),
                        content);
                default -> of(content);
            };
        }
        return filled(made, content);
    }

    @SuppressWarnings("unchecked")
    private static Object filled(Object collection, Object content) {
        if (collection instanceof Map<?, ?> map) {
            map.clear();
            ((Map<Object, Object>) map).putAll((Map<?, ?>) content);
        } else {
            ((Collection<Object>) collection).clear();
            ((Collection<Object>) collection).addAll((Collection<?>) content);
        }
        return collection;
    }
}
