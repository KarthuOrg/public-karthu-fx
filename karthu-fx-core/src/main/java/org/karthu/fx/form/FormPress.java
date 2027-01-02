package org.karthu.fx.form;

import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;

/**
 * Whether the reader holds a mouse button down in the window of a form. What moves the fields while a button is down
 * takes the thing under the mouse away before the press became a click.
 */
final class FormPress {

    private final EventHandler<MouseEvent> listener = this::mouseMoved;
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
        down = false;
        if (scene != null) {
            scene.addEventFilter(MouseEvent.ANY, listener);
        }
    }

    /** By what each event says of the buttons: a button that goes up outside the window sends no event of its own. */
    private void mouseMoved(MouseEvent event) {
        down = event.getEventType() == MouseEvent.MOUSE_PRESSED || event.isPrimaryButtonDown()
                || event.isMiddleButtonDown() || event.isSecondaryButtonDown();
    }
}
