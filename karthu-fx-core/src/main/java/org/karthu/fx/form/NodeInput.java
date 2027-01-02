package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.Objects;

/**
 * A control of the application's own as a form input, or any other that is none: a choice in two columns, a table of
 * ticks, a colour picker. It makes a {@link FormInput} of a node, a property with the node's value and the part of the
 * node that takes the focus, so that the control stands in a {@link FormField} and in a {@link Form} as every input
 * does.
 *
 * <pre>{@code
 * ColorPicker picker = new ColorPicker();
 * FormEntry<Color> colour = look.add("Colour", 2, new NodeInput<>(picker, picker.valueProperty()));
 * }</pre>
 *
 * <p><b>Value.</b> {@link #valueProperty()} is the property the application gave: the control shows what is set in it,
 * and sets in it what the user does. The input never looks at the control itself. A control without such a property
 * gets one from the application, with a listener in each direction.
 *
 * <p><b>A list, a set or a map</b> comes in one of two ways, and what the property holds as the input is added to a
 * {@link Form} decides between them for good.
 * <ul>
 *   <li>Any collection that is not observable, such as {@code List.of()}: the value is replaced. The control sets
 *       another collection in the property with each change, such as a {@code List.copyOf} of what is chosen, and the
 *       form does the same, so the control listens to the property.</li>
 *   <li>An {@linkplain javafx.collections.ObservableList observable} one: that is the control's own, which shows every
 *       change in it. The form changes what is in it and sets none in the property, so a control that listens to the
 *       property alone is told of nothing and must not begin with an observable one. It has to be one that can be
 *       changed.</li>
 * </ul>
 * <p>The entries are values. A control whose entries change themselves, such as the rows of a
 * {@link org.karthu.fx.components.KeyValueEditor}, tells of no such change by its list: give it a property with a list
 * of values that do not change, and a listener in each direction.
 *
 * <pre>{@code
 * Property<List<String>> recipients = new SimpleObjectProperty<>(editor.getRecipients());
 * FormEntry<List<String>> to = mail.add("To", 6, new NodeInput<>(editor, recipients));
 * }</pre>
 *
 * <p><b>Focus.</b> A control of several parts is one field: to go to it is to go to its first part that takes the
 * focus, or to the part the application names.
 *
 * <p><b>In a row.</b> The label of a {@link FormField} names the control for a screen reader, one with several parts as
 * a whole, and the part that takes the focus too where that has no text of its own.
 *
 * <p><b>States.</b> Warning and error ({@code :warning}, {@code :error}) draw a frame around the control in their
 * colour, which takes no room from it. Read-only ({@code :readonly}) disables the control, as the input cannot know how
 * to keep the user from changing it: unlike another read-only input it is greyed out and out of the tab order, and the
 * application can still set the value. A node the application disabled itself stays so. A disabled list or table does
 * not scroll either, so a control that has a way of its own to be read-only is better left enabled
 * ({@link #disabledWhenReadOnlyProperty()}), with that way bound to {@link #readOnlyProperty()}.
 *
 * <p><b>No binding.</b> The control shows no variable in its place, so the input has a
 * {@linkplain #getBinding() binding}, as every input does, that is never bindable and never bound, whatever is set on
 * it.
 *
 * <p><b>Size.</b> The control is as wide as the input if its maximum width lets it, and stands at its left edge
 * otherwise.
 *
 * <p><b>Style classes</b>, a public contract: renaming one is a breaking change (they are also listed in
 * <a href="https://github.com/KarthuOrg/public-karthu-fx/blob/main/STYLEGUIDE.md">STYLEGUIDE.md</a>,
 * <i>Form fields</i>).
 * <ul>
 *   <li>{@code form-node-input}: the input, with the pseudo-classes {@code :warning}, {@code :error} and
 *       {@code :readonly}</li>
 * </ul>
 *
 * <p>Like every karthu-fx control, the input is used on the JavaFX Application Thread only.
 *
 * @param <T> the type of the value
 * @since 1.1.0-RC3
 */
public class NodeInput<T> extends StackPane implements FormInput<T> {

    private static final PseudoClass WARNING_PSEUDO_CLASS = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass ERROR_PSEUDO_CLASS = PseudoClass.getPseudoClass("error");
    private static final PseudoClass READ_ONLY_PSEUDO_CLASS = PseudoClass.getPseudoClass("readonly");

    private final Node control;
    private final Property<T> value;
    /** What the application named to take the focus: the control, one of its parts, or a pane around some of them. */
    private final Node focusNode;
    private final BooleanProperty readOnly = new SimpleBooleanProperty(this, "readOnly", false);
    private final BooleanProperty disabledWhenReadOnly =
            new SimpleBooleanProperty(this, "disabledWhenReadOnly", true);
    private final ObjectProperty<FieldState> state = new SimpleObjectProperty<>(this, "state", FieldState.NORMAL);
    private final FieldBinding binding = FieldBinding.neverBindable();

    /**
     * Creates an input around a control, whose focus goes to the control or, where that takes none itself, as a pane
     * does, to the first part in it that does.
     *
     * @param node  the control, which belongs to the input from now on
     * @param value the control's value
     * @throws NullPointerException     when one of them is null
     * @throws IllegalArgumentException when the control has a parent already
     */
    public NodeInput(Node node, Property<T> value) {
        this(node, value, node);
    }

    /**
     * Creates an input around a control, whose focus goes to one of its parts.
     *
     * @param node        the control, which belongs to the input from now on
     * @param value       the control's value
     * @param focusTarget the part that takes the focus; where it takes none itself, the first part in it that does
     * @throws NullPointerException     when one of them is null
     * @throws IllegalArgumentException when the control has a parent already
     */
    public NodeInput(Node node, Property<T> value, Node focusTarget) {
        control = Objects.requireNonNull(node, "node");
        this.value = Objects.requireNonNull(value, "value");
        focusNode = Objects.requireNonNull(focusTarget, "focusTarget");
        if (node.getParent() != null) {
            throw new IllegalArgumentException("the node has a parent already");
        }
        getStyleClass().add("form-node-input");
        setAlignment(Pos.CENTER_LEFT);
        // Read-only disables what is around the control: the control's own disable stays the application's.
        StackPane place = new StackPane(node);
        place.setAlignment(Pos.CENTER_LEFT);
        place.disableProperty().bind(readOnly.and(disabledWhenReadOnly));
        getChildren().add(place);
        // As every JavaFX control does, here also between the control's parts: a scroll pane around the form would take
        // the focus from the field with a press that reached it.
        addEventHandler(MouseEvent.MOUSE_PRESSED, Event::consume);
        state.addListener((observable, oldState, newState) -> {
            pseudoClassStateChanged(WARNING_PSEUDO_CLASS, newState == FieldState.WARNING);
            pseudoClassStateChanged(ERROR_PSEUDO_CLASS, newState == FieldState.ERROR);
        });
        readOnly.addListener((observable, wasReadOnly, isReadOnly) ->
                pseudoClassStateChanged(READ_ONLY_PSEUDO_CLASS, isReadOnly));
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
     * Returns the part that takes the focus now: what the application named, or the first part in it that takes the
     * focus, shows and is not disabled.
     *
     * @return the part; what the application named where no part takes the focus
     */
    @Override
    public Node getFocusTarget() {
        Node part = firstPart(focusNode, true);
        if (part == null) {
            // Read-only or disabled: the part that would take it otherwise.
            part = firstPart(focusNode, false);
        }
        return part == null ? focusNode : part;
    }

    /** The first node from a node downwards that takes the focus, in the order of the Tab key. */
    private static Node firstPart(Node node, boolean enabled) {
        if (!node.isVisible() || enabled && node.isDisabled()) {
            return null;
        }
        if (node.isFocusTraversable()) {
            return node;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Node part = firstPart(child, enabled);
                if (part != null) {
                    return part;
                }
            }
        }
        return null;
    }

    /**
     * Puts the focus into the control, on its {@linkplain #getFocusTarget() focus target}.
     */
    @Override
    public void requestFocus() {
        getFocusTarget().requestFocus();
    }

    /**
     * Returns the nodes a row's label names: the control, or for one of several parts the input as their group, and the
     * part that gets the focus unless a text of its own says what it is.
     */
    List<Node> getLabelledNodes() {
        Node target = getFocusTarget();
        if (target == control) {
            return List.of(control);
        }
        boolean saysItself = target instanceof Labeled labeled && labeled.getText() != null
                && !labeled.getText().isBlank();
        return saysItself ? List.of(this) : List.of(this, target);
    }

    /**
     * The control's value: the property the application gave.
     *
     * @return the value property
     */
    @Override
    public Property<T> valueProperty() {
        return value;
    }

    /**
     * Returns the input's binding, which it has only because every input does: it is never bindable and never bound,
     * and setting either on it changes nothing.
     *
     * @return the binding
     */
    @Override
    public FieldBinding getBinding() {
        return binding;
    }

    /**
     * Whether the input is read-only (default false), shown as the pseudo-class {@code :readonly}: the control is
     * disabled, unless the application has it {@linkplain #disabledWhenReadOnlyProperty() otherwise}.
     *
     * @return the read-only property
     */
    @Override
    public BooleanProperty readOnlyProperty() {
        return readOnly;
    }

    /**
     * Returns whether the input is read-only.
     *
     * @return true while read-only
     */
    public boolean isReadOnly() {
        return readOnly.get();
    }

    /**
     * Sets whether the input is read-only.
     *
     * @param value true to make the input read-only
     */
    public void setReadOnly(boolean value) {
        readOnly.set(value);
    }

    /**
     * Whether read-only disables the control (default true). Off, the control stays as it is, so that the reader can
     * scroll in it, and the application has it be read-only in its own way:
     *
     * <pre>{@code
     * input.setDisabledWhenReadOnly(false);
     * editor.editableProperty().bind(input.readOnlyProperty().not());
     * }</pre>
     *
     * @return the disabledWhenReadOnly property
     */
    public BooleanProperty disabledWhenReadOnlyProperty() {
        return disabledWhenReadOnly;
    }

    /**
     * Returns whether read-only disables the control.
     *
     * @return true while it does
     */
    public boolean isDisabledWhenReadOnly() {
        return disabledWhenReadOnly.get();
    }

    /**
     * Sets whether read-only disables the control.
     *
     * @param value false for a control that the application has be read-only in its own way
     */
    public void setDisabledWhenReadOnly(boolean value) {
        disabledWhenReadOnly.set(value);
    }

    /**
     * The input's state (default {@link FieldState#NORMAL}), shown as a frame around the control and as the
     * pseudo-class {@code :warning} or {@code :error}; null counts as normal.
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
