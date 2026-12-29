package org.karthu.fx.chat;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.MapChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.WeakListChangeListener;
import javafx.collections.WeakMapChangeListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs an action whenever one of the model's values, lists or maps it watches changes, through weak listeners: the
 * model, which lives as long as the host keeps it, never holds on to a card or a header that the view let go. The owner
 * keeps the watch, and {@link #clear()} stops watching, as when a card is given another message. A change of what it no
 * longer watches runs nothing, also the one JavaFX still hands it when the watch stopped during that change, as when
 * another listener of the same value gives the card another message or none: the action never meets the owner's state
 * of after the change with the change of before.
 */
final class Watch {

    private final ChangeListener<Object> valueListener;
    private final ListChangeListener<Object> listListener;
    private final MapChangeListener<Object, Object> mapListener;
    private final WeakChangeListener<Object> weakValueListener;
    private final WeakListChangeListener<Object> weakListListener;
    private final WeakMapChangeListener<Object, Object> weakMapListener;
    private final List<ObservableValue<?>> values = new ArrayList<>();
    private final List<ObservableList<?>> lists = new ArrayList<>();
    private final List<ObservableMap<?, ?>> maps = new ArrayList<>();

    Watch(Runnable action) {
        valueListener = (observable, before, now) -> {
            if (watches(values, observable)) {
                action.run();
            }
        };
        listListener = change -> {
            if (watches(lists, change.getList())) {
                action.run();
            }
        };
        mapListener = change -> {
            if (watches(maps, change.getMap())) {
                action.run();
            }
        };
        weakValueListener = new WeakChangeListener<>(valueListener);
        weakListListener = new WeakListChangeListener<>(listListener);
        weakMapListener = new WeakMapChangeListener<>(mapListener);
    }

    /** Watches values in addition to those watched already. */
    @SuppressWarnings("unchecked")
    void values(ObservableValue<?>... observables) {
        for (ObservableValue<?> observable : observables) {
            ((ObservableValue<Object>) observable).addListener(weakValueListener);
            values.add(observable);
        }
    }

    /** Watches a list in addition to what is watched already. */
    @SuppressWarnings("unchecked")
    void list(ObservableList<?> list) {
        ((ObservableList<Object>) list).addListener(weakListListener);
        lists.add(list);
    }

    /** Watches a map in addition to what is watched already: every key put, replaced or removed runs the action. */
    @SuppressWarnings("unchecked")
    void map(ObservableMap<?, ?> map) {
        ((ObservableMap<Object, Object>) map).addListener(weakMapListener);
        maps.add(map);
    }

    /** Whether the watch watches an observable, by identity: one it watched before {@link #clear()} is no more. */
    private static boolean watches(List<?> watched, Object observable) {
        for (Object each : watched) {
            if (each == observable) {
                return true;
            }
        }
        return false;
    }

    /** Stops watching everything. */
    @SuppressWarnings("unchecked")
    void clear() {
        for (ObservableValue<?> observable : values) {
            ((ObservableValue<Object>) observable).removeListener(weakValueListener);
        }
        for (ObservableList<?> list : lists) {
            ((ObservableList<Object>) list).removeListener(weakListListener);
        }
        for (ObservableMap<?, ?> map : maps) {
            ((ObservableMap<Object, Object>) map).removeListener(weakMapListener);
        }
        values.clear();
        lists.clear();
        maps.clear();
    }
}
