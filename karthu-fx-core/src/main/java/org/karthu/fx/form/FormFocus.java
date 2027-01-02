package org.karthu.fx.form;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Which field of a form the reader is in, and which they were in last on each tab. It follows the scene's focus owner
 * and not the nodes' focused state: a window that loses the focus to another program leaves no field.
 */
final class FormFocus {

    private final Map<Node, FormEntry<?>> entriesByRow = new IdentityHashMap<>();
    private final ChangeListener<Node> ownerListener = (observable, before, owner) -> ownerChanged(owner);
    private final Supplier<FormTab> front;
    private final Consumer<FormEntry<?>> entered;
    private final Consumer<FormEntry<?>> left;
    /** Where the reader is or was last on each tab, whichever record shows. */
    private final Map<FormTab, FormCaret> places = new IdentityHashMap<>();
    /** The tabs they were on in a field of the record that shows. */
    private final Set<FormTab> visited = new HashSet<>();
    /** The field the reader is in, null while they are in none. */
    private FormEntry<?> current;
    /**
     * The field the reader was in as another record opened, on a tab that made room for the first one: they leave it
     * with the record before, and have no place on that tab in this one. Null otherwise.
     */
    private FormEntry<?> passed;
    /** Whether the reader comes back to a place, which then stays as they left it. */
    private boolean comingBack;
    /** The control that has the focus, in a field or not. */
    private Node control;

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
        visited.clear();
        passed = current != null && current.getTab() != front.get() ? current : null;
    }

    /** Puts the focus back into the field the reader was in last. In one of the fields it stays where it is. */
    void giveBack() {
        if (current == null) {
            request();
        }
    }

    /**
     * Puts the focus into the field the reader was in last on the tab in front, with the caret where it was, or into
     * the first one there of a record in which they were in none.
     */
    void request() {
        FormTab tab = front.get();
        if (tab != null) {
            enter(tab, false);
        }
    }

    /**
     * Puts the focus into a tab: into the field the reader was in there, with the caret where it was. Where nobody can
     * reach that field the next one takes it, and where they were in none the first one. Without a field the page
     * itself has it, so that the keys of the form go on.
     *
     * @return the field that stands in for the reader's own, which may lie outside the view; null otherwise
     */
    FormEntry<?> enter(FormTab tab) {
        boolean gone = visited.contains(tab) && !places.get(tab).getEntry().isReachable();
        enter(tab, true);
        return gone ? current : null;
    }

    private void enter(FormTab tab, boolean asItWas) {
        FormCaret place = visited.contains(tab) ? places.get(tab) : null;
        comingBack = asItWas;
        try {
            if (place != null && place.getEntry().isReachable()) {
                place.giveBack();
                return;
            }
            FormEntry<?> entry = tab.reachableAfter(place == null ? null : place.getEntry());
            Node target = entry == null ? tab.getPage() : entry.getFocusTarget();
            target.requestFocus();
        } finally {
            comingBack = false;
        }
    }

    // --- The scene's focus ---------------------------------------------------------------------------

    private void sceneChanged(Scene before, Scene scene) {
        if (before != null) {
            before.focusOwnerProperty().removeListener(ownerListener);
        }
        if (scene != null) {
            scene.focusOwnerProperty().addListener(ownerListener);
            // A form that comes back with the reader where they were, as at a change of the scale, was not left.
            if (scene.getFocusOwner() != control) {
                ownerChanged(scene.getFocusOwner());
            }
        }
    }

    /** Returns the control that has the focus, in a field or not, null while none had it yet. */
    Node getControl() {
        return control;
    }

    /** Returns the tab in front, null before there is one. */
    FormTab getTab() {
        return front.get();
    }

    /** Returns whether the reader is in a control they type a text into. */
    boolean isInText() {
        return FormCaret.textOf(control) != null;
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
        control = owner;
        if (before != null && before != current) {
            if (before != passed) {
                // Known already, unless another record opened around the reader.
                visited.add(before.getTab());
            }
            passed = null;
            left.accept(before);
            if (control != owner) {
                // What applied as the reader left took them elsewhere, which is known already.
                return;
            }
        }
        if (current != null) {
            places.computeIfAbsent(current.getTab(), tab -> new FormCaret()).follow(current, owner);
            visited.add(current.getTab());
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
