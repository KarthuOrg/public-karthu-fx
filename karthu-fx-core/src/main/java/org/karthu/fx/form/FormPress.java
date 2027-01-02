package org.karthu.fx.form;

import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Whether the reader holds a mouse button down in the window of a form. What moves the fields while a button is down
 * takes the thing under the mouse away before the press became a click, so it waits here until the button is up.
 */
final class FormPress {

    private final EventHandler<MouseEvent> listener = this::mouseMoved;
    private final List<Runnable> waiting = new ArrayList<>();
    private boolean down;

    /**
     * Follows the mouse in the form's scene, also when the form moves to another one.
     *
     * @param form the form
     */
    FormPress(Form form) {
        form.sceneProperty().addListener((observable, before, scene) -> sceneChanged(before, scene));
    }

    /** Returns whether a button is down. */
    boolean isDown() {
        return down;
    }

    private void sceneChanged(Scene before, Scene scene) {
        if (before != null) {
            before.removeEventFilter(MouseEvent.ANY, listener);
        }
        setDown(false);
        if (scene != null) {
            scene.addEventFilter(MouseEvent.ANY, listener);
        }
    }

    /** Does something now, or as soon as no button is down. */
    void whenUp(Runnable change) {
        if (down) {
            waiting.add(change);
        } else {
            change.run();
        }
    }

    /** By what each event says of the buttons: a button that goes up outside the window sends no event of its own. */
    private void mouseMoved(MouseEvent event) {
        setDown(event.getEventType() == MouseEvent.MOUSE_PRESSED || event.isPrimaryButtonDown()
                || event.isMiddleButtonDown() || event.isSecondaryButtonDown());
    }

    private void setDown(boolean now) {
        down = now;
        if (!down && !waiting.isEmpty()) {
            List<Runnable> changes = List.copyOf(waiting);
            waiting.clear();
            changes.forEach(Runnable::run);
        }
    }
}
