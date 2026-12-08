package org.karthu.fx.components;

import javafx.animation.TranslateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * A switch that turns one option on or off: a track with a thumb, which moves to the right when the switch is on.
 *
 * <p>A click toggles it, and so does Space while it has the focus. It is a stop of the Tab key, and a click puts the
 * focus on it, as on a check box. The theme draws a ring around it while it has the focus and dims it while it is
 * disabled; a disabled switch ignores keys, clicks and screen readers.
 *
 * <p>A screen reader announces it as a toggle button, with its accessible text and whether it is on, and can toggle
 * it. The switch shows no text of its own: give it the accessible text that names the option, as a rule the text of
 * the label beside it.
 *
 * <pre>{@code
 * Label label = new Label("Show me online");
 * ToggleSwitch online = new ToggleSwitch(true);
 * online.accessibleTextProperty().bind(label.textProperty());
 * }</pre>
 */
public class ToggleSwitch extends StackPane {

    private static final PseudoClass SELECTED_PSEUDO_CLASS = PseudoClass.getPseudoClass("selected");
    private static final double THUMB_MARGIN = 3.0;  // Equal margin on left (off) and right (on)
    private static final double THUMB_TRAVEL = 18.0; // 36 (track) - 12 (thumb) - 2*3 (margins)

    private final Region track;
    private final Region thumb;
    private final BooleanProperty selected = new SimpleBooleanProperty(false);

    /** Whether Space was pressed on the switch: it toggles on the release, as it does a check box. */
    private boolean spaceArmed;

    /**
     * Creates a switch that is off.
     */
    public ToggleSwitch() {
        this(false);
    }

    /**
     * Creates a switch in the given state, shown without animation.
     *
     * @param initialState true for on, false for off
     */
    public ToggleSwitch(boolean initialState) {
        getStyleClass().add("toggle-switch");
        setFocusTraversable(true);
        setAccessibleRole(AccessibleRole.TOGGLE_BUTTON);

        track = new Region();
        track.getStyleClass().add("toggle-switch-track");

        thumb = new Region();
        thumb.getStyleClass().add("toggle-switch-thumb");

        getChildren().addAll(track, thumb);

        // Set initial state without animation
        selected.set(initialState);
        updateState(false);

        selected.addListener((obs, wasSelected, isSelected) -> {
            updateState(true);
            notifyAccessibleAttributeChanged(AccessibleAttribute.SELECTED);
        });

        addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (isFocusTraversable()) {
                requestFocus();
            }
        });
        addEventHandler(MouseEvent.MOUSE_CLICKED, event -> toggle());
        addEventHandler(KeyEvent.KEY_PRESSED, this::spacePressed);
        addEventHandler(KeyEvent.KEY_RELEASED, this::spaceReleased);
    }

    private void spacePressed(KeyEvent event) {
        if (event.getCode() == KeyCode.SPACE) {
            spaceArmed = true;
            event.consume();
        }
    }

    private void spaceReleased(KeyEvent event) {
        if (event.getCode() == KeyCode.SPACE) {
            if (spaceArmed) {
                spaceArmed = false;
                toggle();
            }
            event.consume();
        }
    }

    /** Turns the switch over, unless it is disabled. */
    private void toggle() {
        if (!isDisabled()) {
            setSelected(!isSelected());
        }
    }

    private void updateState(boolean animate) {
        boolean isOn = selected.get();
        pseudoClassStateChanged(SELECTED_PSEUDO_CLASS, isOn);
        track.pseudoClassStateChanged(SELECTED_PSEUDO_CLASS, isOn);
        thumb.pseudoClassStateChanged(SELECTED_PSEUDO_CLASS, isOn);

        double targetX = isOn ? (THUMB_MARGIN + THUMB_TRAVEL) : THUMB_MARGIN;

        if (animate) {
            TranslateTransition transition = new TranslateTransition(Duration.millis(150), thumb);
            transition.setToX(targetX);
            transition.play();
        } else {
            thumb.setTranslateX(targetX);
        }
    }

    public boolean isSelected() {
        return selected.get();
    }

    public void setSelected(boolean value) {
        selected.set(value);
    }

    /**
     * Whether the switch is on. A click, Space and a screen reader toggle it, unless it is disabled; a change moves
     * the thumb with a short animation.
     *
     * @return the selected property
     */
    public BooleanProperty selectedProperty() {
        return selected;
    }

    /**
     * Answers a screen reader as a toggle button does: {@link AccessibleAttribute#SELECTED} is whether the switch is
     * on. Every other attribute is the node's, the role ({@link AccessibleRole#TOGGLE_BUTTON}) and the accessible
     * text among them.
     *
     * @param attribute the attribute the screen reader asks for
     * @param parameters the attribute's parameters, if it has any
     * @return the attribute's value, or {@code null} if the switch has none
     * @since 1.1.0-RC3
     */
    @Override
    public Object queryAccessibleAttribute(AccessibleAttribute attribute, Object... parameters) {
        if (attribute == AccessibleAttribute.SELECTED) {
            return isSelected();
        }
        return super.queryAccessibleAttribute(attribute, parameters);
    }

    /**
     * Carries out a screen reader's command: {@link AccessibleAction#FIRE}, its command to press or toggle a toggle
     * button, toggles the switch unless it is disabled. Every other command is the node's.
     *
     * @param action the command
     * @param parameters the command's parameters, if it has any
     * @since 1.1.0-RC3
     */
    @Override
    public void executeAccessibleAction(AccessibleAction action, Object... parameters) {
        if (action == AccessibleAction.FIRE) {
            toggle();
        } else {
            super.executeAccessibleAction(action, parameters);
        }
    }
}
