package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.AccessibleAction;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import org.karthu.fx.components.ToggleSwitch;

/**
 * An option that is on or off, as an input of the form collection: a {@link ToggleSwitch} with the value, the
 * read-only look, the states and the row of every other input.
 *
 * <p><b>Value.</b> {@link #valueProperty()} is whether the switch is on, off by default. A click turns the switch over,
 * and so does Space while it has the focus.
 *
 * <p><b>In a row.</b> A {@link FormField} shows its label beside the switch ({@link #isLabelBeside()}), with the
 * asterisk and whatever else stands after a label, and a click on the label turns the switch, as the text of a check
 * box does. That line is as high as a {@link FieldFrame}, its text on the line of the text in a frame. The messages
 * stand below, as under every input, and the label is the switch's accessible text. An application that uses the input
 * without a row gives the switch, its {@linkplain #getFocusTarget() focus target}, an accessible text itself.
 *
 * <p><b>States.</b> Warning and error ({@code :warning}, {@code :error}) draw a ring around the switch in their colour,
 * which takes no room from it. Read-only ({@code :readonly}) keeps the full colours and the switch's place in the tab
 * order: it takes the focus and ignores mouse, keyboard and screen reader, while the application can still set the
 * value. Disabled, the switch is dimmed as a disabled button.
 *
 * <p><b>No binding.</b> A switch offers no variable: it has a {@linkplain #getBinding() binding}, as every input does,
 * that is never bindable and never bound, whatever is set on it, so neither a {@code {}} icon nor a chip ever shows.
 *
 * <p><b>Style classes</b>, a public contract: renaming one is a breaking change (they are also listed in
 * <a href="https://github.com/KarthuOrg/public-karthu-fx/blob/main/STYLEGUIDE.md">STYLEGUIDE.md</a>,
 * <i>Form fields</i>).
 * <ul>
 *   <li>{@code form-switch-input}: the input, with the pseudo-classes {@code :warning}, {@code :error} and
 *       {@code :readonly}</li>
 *   <li>{@code toggle-switch}: the switch inside it, with the classes of the {@link ToggleSwitch}</li>
 * </ul>
 *
 * <p>Like every karthu-fx control, the input is used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class SwitchInput extends StackPane implements FormInput<Boolean> {

    private static final PseudoClass WARNING_PSEUDO_CLASS = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass ERROR_PSEUDO_CLASS = PseudoClass.getPseudoClass("error");
    private static final PseudoClass READ_ONLY_PSEUDO_CLASS = PseudoClass.getPseudoClass("readonly");

    private final BooleanProperty value = new SimpleBooleanProperty(this, "value", false);
    private final BooleanProperty readOnly = new SimpleBooleanProperty(this, "readOnly", false);
    private final ObjectProperty<FieldState> state = new SimpleObjectProperty<>(this, "state", FieldState.NORMAL);
    private final FieldBinding binding = FieldBinding.neverBindable();

    /** The switch itself, which a screen reader presses past every event filter: it asks for read-only here. */
    private final ToggleSwitch toggle = new ToggleSwitch() {
        @Override
        public void executeAccessibleAction(AccessibleAction action, Object... parameters) {
            if (action != AccessibleAction.FIRE || !readOnly.get()) {
                super.executeAccessibleAction(action, parameters);
            }
        }
    };

    /**
     * Creates a switch that is off.
     */
    public SwitchInput() {
        getStyleClass().add("form-switch-input");
        getChildren().add(toggle);
        toggle.selectedProperty().bindBidirectional(value);
        state.addListener((observable, oldState, newState) -> {
            pseudoClassStateChanged(WARNING_PSEUDO_CLASS, newState == FieldState.WARNING);
            pseudoClassStateChanged(ERROR_PSEUDO_CLASS, newState == FieldState.ERROR);
        });
        readOnly.addListener((observable, wasReadOnly, isReadOnly) ->
                pseudoClassStateChanged(READ_ONLY_PSEUDO_CLASS, isReadOnly));
        // The switch turns on the click and on Space, never on the press: the press still gives it the focus.
        addEventFilter(MouseEvent.MOUSE_CLICKED, this::keepWhileReadOnly);
        // As every JavaFX control does: a scroll pane around the form would take the focus from the switch with a press
        // that reached it.
        toggle.addEventHandler(MouseEvent.MOUSE_PRESSED, Event::consume);
        addEventFilter(KeyEvent.ANY, event -> {
            if (event.getCode() == KeyCode.SPACE) {
                keepWhileReadOnly(event);
            }
        });
    }

    /** Keeps what would turn the switch from it while it is read-only. */
    private void keepWhileReadOnly(Event event) {
        if (readOnly.get()) {
            event.consume();
        }
    }

    // --- FormInput -----------------------------------------------------------------------------------

    /**
     * Returns the input itself, to place it in a layout.
     *
     * @return this input
     */
    @Override
    public Node getNode() {
        return this;
    }

    /**
     * Returns the switch, which takes the focus and which a row's label names.
     *
     * @return the switch
     */
    @Override
    public Node getFocusTarget() {
        return toggle;
    }

    /**
     * Puts the focus on the switch.
     */
    @Override
    public void requestFocus() {
        toggle.requestFocus();
    }

    /**
     * Returns that a row shows its label beside the switch, on its line.
     *
     * @return true
     */
    @Override
    public boolean isLabelBeside() {
        return true;
    }

    /**
     * The input's value (default false): whether the switch is on. The application can set it also while the input is
     * read-only or disabled; null counts as off.
     *
     * @return the value property
     */
    @Override
    public BooleanProperty valueProperty() {
        return value;
    }

    /**
     * Returns the value.
     *
     * @return true while the switch is on
     */
    public boolean getValue() {
        return value.get();
    }

    /**
     * Sets the value.
     *
     * @param on true to turn the switch on
     */
    public void setValue(boolean on) {
        value.set(on);
    }

    /**
     * Returns the input's binding, which a switch has only because every input does: it is never bindable and never
     * bound, and setting either on it changes nothing.
     *
     * @return the binding
     */
    @Override
    public FieldBinding getBinding() {
        return binding;
    }

    /**
     * Whether the switch is read-only (default false), shown as the pseudo-class {@code :readonly}: it takes the focus
     * in its full colours, and neither mouse nor keyboard nor screen reader turn it.
     *
     * @return the read-only property
     */
    @Override
    public BooleanProperty readOnlyProperty() {
        return readOnly;
    }

    /**
     * Returns whether the switch is read-only.
     *
     * @return true while read-only
     */
    public boolean isReadOnly() {
        return readOnly.get();
    }

    /**
     * Sets whether the switch is read-only.
     *
     * @param value true to make the switch read-only
     */
    public void setReadOnly(boolean value) {
        readOnly.set(value);
    }

    /**
     * The input's state (default {@link FieldState#NORMAL}), shown as a ring around the switch and as the pseudo-class
     * {@code :warning} or {@code :error}; null counts as normal.
     *
     * @return the state property
     */
    @Override
    public ObjectProperty<FieldState> stateProperty() {
        return state;
    }

    /**
     * Returns the input's state.
     *
     * @return the state, or null when it was set to null (which counts as normal)
     */
    public FieldState getState() {
        return state.get();
    }

    /**
     * Sets the input's state.
     *
     * @param value the new state; null counts as normal
     */
    public void setState(FieldState value) {
        state.set(value);
    }
}
