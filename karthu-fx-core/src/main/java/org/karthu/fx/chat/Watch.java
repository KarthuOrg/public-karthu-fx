package org.karthu.fx.chat;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs an action whenever one of the model's values or lists it watches changes, through weak listeners: the model,
 * which lives as long as the host keeps it, never holds on to a card or a header that the view let go. The owner keeps
 * the watch, and {@link #clear()} stops watching, as when a card is given another message.
 */
final class Watch {

    private final ChangeListener<Object> valueListener;
    private final ListChangeListener<Object> listListener;
    private final WeakChangeListener<Object> weakValueListener;
    private final WeakListChangeListener<Object> weakListListener;
    private final List<ObservableValue<?>> values = new ArrayList<>();
    private final List<ObservableList<?>> lists = new ArrayList<>();

    Watch(Runnable action) {
        valueListener = (observable, before, now) -> action.run();
        listListener = change -> action.run();
        weakValueListener = new WeakChangeListener<>(valueListener);
        weakListListener = new WeakListChangeListener<>(listListener);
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

    /** Stops watching everything. */
    @SuppressWarnings("unchecked")
    void clear() {
        for (ObservableValue<?> observable : values) {
            ((ObservableValue<Object>) observable).removeListener(weakValueListener);
        }
        for (ObservableList<?> list : lists) {
            ((ObservableList<Object>) list).removeListener(weakListListener);
        }
        values.clear();
        lists.clear();
    }
}
