package org.karthu.fx.form;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Which field of a form the reader is in, and which they were in last on each tab. It follows the scene's focus owner
 * and not the nodes' focused state: a window that loses the focus to another program leaves no field.
 */
final class FormFocus {

    /**
     * Where the reader was on a tab.
     *
     * @param entry  the field
     * @param cursor the cursor in its text and what was marked, null where nobody knows or the field has no text
     */
    private record Place(FormEntry<?> entry, Cursor cursor) {
    }

    /**
     * The cursor in a text.
     *
     * @param anchor where the marked text begins, the cursor's place for none
     * @param caret  where the cursor stands
     */
    private record Cursor(int anchor, int caret) {
    }

    private final Map<Node, FormEntry<?>> entriesByRow = new IdentityHashMap<>();
    private final ChangeListener<Node> ownerListener = (observable, before, owner) -> ownerChanged(owner);
    private final Supplier<FormTab> front;
    private final Consumer<FormEntry<?>> entered;
    private final Consumer<FormEntry<?>> left;
    /** Where the reader was last on each tab they were on. */
    private final Map<FormTab, Place> places = new IdentityHashMap<>();
    /** The field the reader is in, null while they are in none. */
    private FormEntry<?> current;
    /** Whether the reader comes back to a place, which then stays as they left it. */
    private boolean comingBack;

    /**
     * Follows the focus of the form's scene, also when the form moves to another one.
     *
     * @param form    the form
     * @param front   gives the tab in front
     * @param entered hears of each field the focus comes into, but for one the reader comes back to with its tab
     * @param left    hears of each field the focus goes from to another control, before the other field is entered
     */
    FormFocus(Form form, Supplier<FormTab> front, Consumer<FormEntry<?>> entered, Consumer<FormEntry<?>> left) {
        this.front = front;
        this.entered = entered;
        this.left = left;
        form.sceneProperty().addListener((observable, before, scene) -> sceneChanged(before, scene));
    }

    void add(FormEntry<?> entry) {
        entriesByRow.put(entry.getRow(), entry);
    }

    /** Returns the field the reader is in, null for none. */
    FormEntry<?> getCurrent() {
        return current;
    }

    // --- The places ----------------------------------------------------------------------------------

    /** Another record shows, in which the reader was in no field yet, on any tab. */
    void forget() {
        places.clear();
    }

    /** Puts the focus back into the field the reader was in last. In one of the fields it stays where it is. */
    void giveBack() {
        if (current == null) {
            request();
        }
    }

    /**
     * Puts the focus into the field the reader was in last on the tab in front, or into the first one there of a record
     * in which they were in none.
     */
    void request() {
        FormTab tab = front.get();
        if (tab != null) {
            enter(tab, false);
        }
    }

    /** Keeps the cursor of the field the reader is in: JavaFX forgets it as the focus goes. */
    void keepCursor() {
        if (current != null) {
            TextInputControl text = current.getTextControl();
            places.put(current.getTab(), new Place(current,
                    text == null ? null : new Cursor(text.getAnchor(), text.getCaretPosition())));
        }
    }

    /**
     * Puts the focus into a tab: into the field the reader was in there, with the cursor where it was. Where nobody can
     * reach that field the next one takes it, and where they were in none the first one. Without a field the page
     * itself has it, so that the keys of the form go on.
     *
     * @return the field that stands in for the reader's own, which may lie outside the view; null otherwise
     */
    FormEntry<?> enter(FormTab tab) {
        Place place = places.get(tab);
        boolean gone = place != null && !place.entry().isReachable();
        enter(tab, true);
        return gone ? current : null;
    }

    private void enter(FormTab tab, boolean asItWas) {
        Place place = places.get(tab);
        boolean there = place != null && place.entry().isReachable();
        FormEntry<?> entry = there ? place.entry() : tab.reachableAfter(place == null ? null : place.entry());
        if (entry == null) {
            tab.getPage().requestFocus();
            return;
        }
        comingBack = asItWas;
        try {
            entry.getFocusTarget().requestFocus();
        } finally {
            comingBack = false;
        }
        if (there && place.cursor() != null) {
            entry.getTextControl().selectRange(place.cursor().anchor(), place.cursor().caret());
        }
    }

    // --- The scene's focus ---------------------------------------------------------------------------

    private void sceneChanged(Scene before, Scene scene) {
        if (before != null) {
            before.focusOwnerProperty().removeListener(ownerListener);
        }
        if (scene != null) {
            scene.focusOwnerProperty().addListener(ownerListener);
            ownerChanged(scene.getFocusOwner());
        }
    }

    /**
     * Another control got the focus of the scene. A window that loses the focus leaves its scene's as it is, so a
     * reader who looks something up in another program has left no field.
     */
    private void ownerChanged(Node owner) {
        if (owner == null) {
            return;
        }
        FormEntry<?> before = current;
        current = entryOf(owner);
        if (before != null && before != current) {
            if (before.getTab() == front.get()) {
                // Known already, unless another record opened around the reader. A tab that hides has kept its own.
                places.putIfAbsent(before.getTab(), new Place(before, null));
            }
            left.accept(before);
        }
        if (current != null) {
            places.put(current.getTab(), new Place(current, null));
            if (!comingBack) {
                entered.accept(current);
            }
        }
    }

    private FormEntry<?> entryOf(Node owner) {
        for (Node node = owner; node != null; node = node.getParent()) {
            FormEntry<?> entry = entriesByRow.get(node);
            if (entry != null) {
                return entry;
            }
        }
        return null;
    }
}
