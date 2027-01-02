package org.karthu.fx.form;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Which field of a form the reader is in, or was in last. It follows the scene's focus owner and not the nodes' focused
 * state: a window that loses the focus to another program leaves no field.
 */
final class FormFocus {

    private final Map<Node, FormEntry<?>> entriesByRow = new IdentityHashMap<>();
    private final ChangeListener<Node> ownerListener = (observable, before, owner) -> ownerChanged(owner);
    private final Consumer<FormEntry<?>> entered;
    private final Consumer<FormEntry<?>> left;
    /** Finds the next field that takes the focus, after one or from the first on. */
    private final UnaryOperator<FormEntry<?>> nextTo;
    /** The field that had the focus last, null while the reader was in none of the record that shows. */
    private FormEntry<?> last;
    /** The field the reader is in, null while they are in none. */
    private FormEntry<?> current;

    /**
     * Follows the focus of the form's scene, also when the form moves to another one.
     *
     * @param form    the form
     * @param entered hears of each field the focus comes into
     * @param left    hears of each field the focus goes from to another control, before the other field is entered
     * @param nextTo  gives the first field after one that takes the focus, or the first of all after null
     */
    FormFocus(Form form, Consumer<FormEntry<?>> entered, Consumer<FormEntry<?>> left,
              UnaryOperator<FormEntry<?>> nextTo) {
        this.entered = entered;
        this.left = left;
        this.nextTo = nextTo;
        form.sceneProperty().addListener((observable, before, scene) -> sceneChanged(before, scene));
    }

    void add(FormEntry<?> entry) {
        entriesByRow.put(entry.getRow(), entry);
    }

    /** Another record shows, in which the reader was in no field yet. */
    void forget() {
        last = null;
    }

    /** Puts the focus back into the field the reader was in last. In one of the fields it stays where it is. */
    void giveBack() {
        if (current == null) {
            request();
        }
    }

    /**
     * Puts the focus into the field the reader was in last, or into the first one of a record in which they were in
     * none. Where nobody can reach that field, the next one takes it.
     */
    void request() {
        FormEntry<?> target = last != null && last.isReachable() ? last : nextTo.apply(last);
        if (target != null) {
            target.getFocusTarget().requestFocus();
        }
    }

    private void sceneChanged(Scene before, Scene scene) {
        if (before != null) {
            before.focusOwnerProperty().removeListener(ownerListener);
        }
        if (scene != null) {
            scene.focusOwnerProperty().addListener(ownerListener);
            ownerChanged(scene.getFocusOwner());
        }
    }

    /** Returns the field the reader is in, null for none. */
    FormEntry<?> getCurrent() {
        return current;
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
            last = before;
            left.accept(before);
        }
        if (current != null) {
            last = current;
            entered.accept(current);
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
