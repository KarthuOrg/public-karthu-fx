package org.karthu.fx.chat;

import javafx.collections.ModifiableObservableListBase;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * An observable list of the model that refuses a null element: every change that would put one in throws a
 * {@link NullPointerException} and leaves the list as it was, also a change of several elements with a null among
 * them. So a component that shows the list never meets a null in it.
 *
 * @param <E> the type of the elements
 */
final class NonNullList<E> extends ModifiableObservableListBase<E> {

    private final List<E> elements = new ArrayList<>();
    /** What the list holds, for the null's message. */
    private final String what;

    /**
     * Creates an empty list.
     *
     * @param what what the list holds, such as {@code lines}, for the message of a refused null
     */
    NonNullList(String what) {
        this.what = what;
    }

    @Override
    public E get(int index) {
        return elements.get(index);
    }

    @Override
    public int size() {
        return elements.size();
    }

    @Override
    public boolean addAll(Collection<? extends E> added) {
        return super.addAll(allChecked(added));
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> added) {
        return super.addAll(index, allChecked(added));
    }

    @Override
    public boolean setAll(Collection<? extends E> replacing) {
        return super.setAll(allChecked(replacing));
    }

    @Override
    protected void doAdd(int index, E element) {
        elements.add(index, checked(element));
    }

    @Override
    protected E doSet(int index, E element) {
        return elements.set(index, checked(element));
    }

    @Override
    protected E doRemove(int index) {
        return elements.remove(index);
    }

    private E checked(E element) {
        return Objects.requireNonNull(element, () -> "a null in the " + what);
    }

    /** The elements, once none of them is null; the list is not changed until then. */
    private Collection<? extends E> allChecked(Collection<? extends E> added) {
        for (E element : added) {
            checked(element);
        }
        return added;
    }
}
