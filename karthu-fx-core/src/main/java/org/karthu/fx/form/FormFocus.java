package org.karthu.fx.form;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Which field of a form the reader is in, or was in last. It follows the scene's focus owner and not the nodes' focused
 * state: a window that loses the focus to another program leaves no field.
 */
final class FormFocus {

    private final Map<Node, FormEntry<?>> entriesByRow = new IdentityHashMap<>();
    private final ChangeListener<Node> ownerListener = (observable, before, owner) -> ownerChanged(owner);
    private final Consumer<FormEntry<?>> entered;
    private final Consumer<FormEntry<?>> left;
    /** The field that had the focus last. */
    private FormEntry<?> last;
    /** The field the reader is in, null while they are in none. */
    private FormEntry<?> current;

    /**
     * Follows the focus of the form's scene, also when the form moves to another one.
     *
     * @param form    the form
     * @param entered hears of each field the focus comes into
     * @param left    hears of each field the focus goes from to another control, before the other field is entered
     */
    FormFocus(Form form, Consumer<FormEntry<?>> entered, Consumer<FormEntry<?>> left) {
        this.entered = entered;
        this.left = left;
        form.sceneProperty().addListener((observable, before, scene) -> sceneChanged(before, scene));
    }

    /** Adds an entry. The first one counts as the last field until the reader was in one. */
    void add(FormEntry<?> entry) {
        entriesByRow.put(entry.getRow(), entry);
        if (last == null) {
            last = entry;
        }
    }

    /** Puts the focus back into the field that had it last. */
    void giveBack() {
        if (last != null) {
            last.getInput().getFocusTarget().requestFocus();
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
