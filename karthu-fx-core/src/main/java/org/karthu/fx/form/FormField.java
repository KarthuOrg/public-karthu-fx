package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAction;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The row of a form: the label above the input (beside it for a switch), an asterisk after the label while the field is
 * required, the description as a tooltip on the label, a help behind an icon at the label, and the messages under the
 * input. It takes any {@link FormInput}, so every field of a form looks the same.
 *
 * <p><b>Display only.</b> The row does not validate. The application decides whether the field is
 * {@linkplain #requiredProperty() required} and which {@linkplain #getMessages() messages} apply, and words them: the
 * row shows each message exactly as given (no capitalisation, nothing added) and puts no marker beside the label.
 *
 * <p><b>Label line.</b> The {@linkplain #labelProperty() label}, then, while the field is required, an asterisk, then,
 * while there is a {@linkplain #helpProperty() help}, its icon. While the label is empty, the field is not required and
 * there is no help, there is no label line and the input stands at the top.
 * The {@linkplain #descriptionProperty() description} is the label's tooltip, and there is none while the description
 * is empty. The label names the input: it is the {@linkplain Node#accessibleTextProperty() accessible text} of the
 * input's {@linkplain FormInput#getFocusTarget() focus target}, for an input built on a {@link FieldFrame} its text
 * field, unless the application gave that node an accessible text of its own. A {@link NodeInput} of several parts is
 * named as a whole besides. A control with headings of its own needs no label above it: one that is
 * {@linkplain #labelVisibleProperty() not visible} still names it.
 *
 * <p>The label line stands above the input. An input that asks for it ({@link FormInput#isLabelBeside()}), such as a
 * {@link SwitchInput}, has it beside itself instead, after it on the same line, which is as high as a
 * {@link FieldFrame}. A click on such a label gives the input the focus and presses it, as the text of a check box
 * does; marking the label with the mouse does not.
 *
 * <p><b>Help.</b> The {@linkplain #helpProperty() help} says in Markdown what the field means, as long as it needs to
 * be; the description stays a few words at the label. It shows in a popup under the field and its messages, or above
 * the field where the screen has no room below, never over the field: while the mouse rests on the icon, and kept open
 * by a click on the icon or F1 while the focus is in the input. Kept open, it stays while the user types and until
 * Escape, a click outside the row or a second click on the icon; one help at a time stays open in a window. Escape is
 * used up by an open help, so a dialog around the row stays open, and without one it passes on; so does F1 in a row
 * without a help. A help that is higher than the room on the screen takes the side of the field with more of it and
 * scrolls there, with the wheel, and with Page Up and Page Down while it is kept open. The icon is not in the focus
 * traversal. A link in the help goes to {@linkplain #onHelpLinkActionProperty() the application's handler}; it is
 * followed with the mouse alone, since the keys stay with the field. A screen reader gets the help, as plain text, as
 * the input's {@linkplain Node#accessibleHelpProperty() accessible help}.
 *
 * <p><b>Messages.</b> Under the input, first the messages the input reports itself
 * ({@link FormInput#getInputMessages()}, such as what a text it checks means), then the application's
 * ({@link #getMessages()}), each list in its order: one line each, wrapped at the row's width, coloured by severity,
 * never cut off or shortened, the input's own in the same look as the application's. Each message's tooltip holds its
 * whole text. The messages never make the row wider: it is as wide as its label line and its input. While both lists
 * are empty, nothing is shown under the input.
 *
 * <p><b>Selecting and copying.</b> The label and every message are text the user can select with the mouse and copy
 * (the shortcut key plus C, or the context menu's <i>Copy</i>), but not change: an error message can be copied into a
 * search or a report. They are not in the focus traversal, so Tab passes from input to input.
 *
 * <p><b>State.</b> The row sets its input's {@linkplain FormInput#stateProperty() state} from all messages, the
 * input's own and the application's together: {@link FieldState#ERROR} if any message is an error, else
 * {@link FieldState#WARNING} if any is a warning, else {@link FieldState#NORMAL}; info does not colour the input. It
 * sets the state whenever a message or the input changes, so a state set directly on an input inside a row lasts until
 * the next change. Replacing the input moves the row to the new input's own messages and the state to the new input,
 * and sets the old one back to normal.
 *
 * <p><b>Disabled.</b> While its input's node is {@linkplain Node#disabledProperty() disabled}, by its own
 * {@code disable} or through a parent, the row shows the pseudo-class {@code :input-disabled}, and the theme dims the
 * label, the asterisk and every message as it dims the input, so the whole row reads as taking no input now. The row
 * does not disable its texts: while only the input is disabled they stay selectable and copyable. The help's icon is
 * disabled with the input, and an open help closes. A row disabled through a parent of its own has its texts disabled
 * with it, as JavaFX disables every node below.
 *
 * <p><b>Style classes</b>, a public contract: renaming one is a breaking change (they are also listed in
 * <a href="https://github.com/KarthuOrg/public-karthu-fx/blob/main/STYLEGUIDE.md">STYLEGUIDE.md</a>,
 * <i>Form fields</i>).
 * <ul>
 *   <li>{@code form-field}: the row, with the pseudo-class {@code :input-disabled} while its input is disabled</li>
 *   <li>{@code form-field-label-line}: the label line, an {@link HBox} of the label, the asterisk and the help's
 *       icon</li>
 *   <li>{@code form-field-label}: the label, a selectable, read-only text (a {@link TextArea} that looks like a label,
 *       also with the class {@code form-selectable-text})</li>
 *   <li>{@code form-field-required}: the asterisk, a {@link Label}, shown while the field is required</li>
 *   <li>{@code form-field-beside}: the line that holds the input and the label line after it, for an input with its
 *       label beside it</li>
 *   <li>{@code form-field-help}: the icon of the help, a {@link Button} (also with the class {@code icon-button}),
 *       shown while there is a help, with the pseudo-class {@code :showing} while the help is open</li>
 *   <li>{@code form-help-popup}: what the help's popup shows, a {@link VBox} around the scroll pane</li>
 *   <li>{@code form-help-scroll}: what a help higher than the room scrolls in, a
 *       {@link javafx.scene.control.ScrollPane} around the Markdown view</li>
 *   <li>{@code form-field-messages}: the box of the messages, shown while there is one</li>
 *   <li>{@code form-field-message}: each message, a selectable, read-only, wrapping text (a {@link TextArea}, also
 *       with the class {@code form-selectable-text}) with its whole text as tooltip and the pseudo-class of its
 *       severity: {@code :error}, {@code :warning} or {@code :info}</li>
 * </ul>
 *
 * <p>Like every karthu-fx control, the row is used on the JavaFX Application Thread only.
 */
public class FormField extends VBox {

    private static final PseudoClass ERROR_PSEUDO_CLASS = PseudoClass.getPseudoClass("error");
    private static final PseudoClass WARNING_PSEUDO_CLASS = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass INFO_PSEUDO_CLASS = PseudoClass.getPseudoClass("info");
    private static final PseudoClass INPUT_DISABLED_PSEUDO_CLASS = PseudoClass.getPseudoClass("input-disabled");

    private final StringProperty label = new SimpleStringProperty(this, "label", "");
    private final BooleanProperty labelVisible = new SimpleBooleanProperty(this, "labelVisible", true);
    private final BooleanProperty required = new SimpleBooleanProperty(this, "required", false);
    private final StringProperty description = new SimpleStringProperty(this, "description", "");
    private final StringProperty help = new SimpleStringProperty(this, "help", "");
    private final StringProperty helpIconText = new SimpleStringProperty(this, "helpIconText", "Help");
    private final ObjectProperty<Consumer<String>> onHelpLinkAction =
            new SimpleObjectProperty<>(this, "onHelpLinkAction");
    private final ObjectProperty<FormInput<?>> input = new SimpleObjectProperty<>(this, "input");
    private final ObservableList<FieldMessage> messages = FXCollections.observableArrayList();

    /** The widest a message's tooltip grows before it wraps. */
    private static final double MESSAGE_TOOLTIP_WIDTH = 480;

    private final SelectableText labelNode = new SelectableText();
    private final Label asterisk = new Label("*");
    /** The icon at the label and the popup of the help, which reads the help's properties above. */
    private final FieldHelp fieldHelp = new FieldHelp(this);
    private final HBox labelRow = new HBox(labelNode, asterisk, fieldHelp.getIcon());
    /** The line of an input that has its label beside it: the input, then the label line. */
    private final HBox besideLine = new HBox() {
        /** As high as a frame also while no label shows: a line of the label's text counts all the same. */
        @Override
        protected double computePrefHeight(double width) {
            double line = labelRow.snappedTopInset() + snapSizeY(labelNode.prefHeight(-1))
                    + labelRow.snappedBottomInset();
            return Math.max(super.computePrefHeight(width), snappedTopInset() + line + snappedBottomInset());
        }
    };
    private final Tooltip descriptionTooltip = new Tooltip();
    private final VBox messagesBox = new VBox();

    /** The nodes the label names, with the accessible text the row gave each. */
    private final Map<Node, String> labelledNodes = new IdentityHashMap<>();

    /**
     * The input's own messages as the row follows them: the list it listens to, kept so that the row stops listening
     * to exactly that list when the input leaves (empty while there is no input).
     */
    private ObservableList<FieldMessage> inputMessages = FXCollections.emptyObservableList();
    /** Whether a form shows the input's own messages in place of the row. */
    private boolean inputMessagesLeft;
    private final ListChangeListener<FieldMessage> inputMessagesListener = change -> {
        updateMessages();
        updateInputState();
    };

    /** The input's node whose disabled state the row follows (null while there is no input). */
    private Node disabledSource;
    private final ChangeListener<Boolean> disabledListener =
            (observable, wasDisabled, disabled) -> updateInputDisabled();

    /**
     * Creates a row without a label and without an input, not required, without a description, a help and messages.
     */
    public FormField() {
        getStyleClass().add("form-field");

        labelNode.getStyleClass().add("form-field-label");
        labelNode.textProperty().bind(label);
        labelNode.visibleProperty().bind(labelVisible);
        labelNode.managedProperty().bind(labelVisible);
        label.addListener((observable, oldLabel, newLabel) -> updateLabelTarget());
        asterisk.getStyleClass().add("form-field-required");
        asterisk.visibleProperty().bind(required);
        asterisk.managedProperty().bind(required);
        labelRow.getStyleClass().add("form-field-label-line");
        labelRow.setAlignment(Pos.BASELINE_LEFT);
        // No label line at all for a row that has nothing to show in it, rather than an empty line.
        labelRow.visibleProperty().bind(label.isNotEmpty().and(labelVisible).or(required)
                .or(fieldHelp.getIcon().visibleProperty()));
        labelRow.managedProperty().bind(labelRow.visibleProperty());
        descriptionTooltip.textProperty().bind(description);
        description.addListener((observable, oldText, newText) -> updateTooltip());
        updateTooltip();
        besideLine.getStyleClass().add("form-field-beside");
        // A filter: the text area inside the label consumes the mouse's events before the label would hear them.
        labelNode.addEventFilter(MouseEvent.MOUSE_CLICKED, this::labelClicked);

        messagesBox.getStyleClass().add("form-field-messages");
        messages.addListener((ListChangeListener<FieldMessage>) change -> {
            updateMessages();
            updateInputState();
        });
        updateMessages();

        input.addListener((observable, oldInput, newInput) -> {
            // The messages are the row's: an input that leaves the row leaves their state behind.
            if (oldInput != null) {
                oldInput.stateProperty().set(FieldState.NORMAL);
            }
            followInputMessages(newInput);
            followInputDisabled(newInput);
            updateChildren();
            updateLabelTarget();
            fieldHelp.setTarget(newInput == null ? null : newInput.getFocusTarget());
            updateMessages();
            updateInputState();
            updateInputDisabled();
        });
        updateChildren();
    }

    /**
     * Creates a row with a label and an input, not required, without a description and messages.
     *
     * @param label the label
     * @param input the input, or null
     */
    public FormField(String label, FormInput<?> input) {
        this();
        setLabel(label);
        setInput(input);
    }

    // --- Properties ----------------------------------------------------------------------------------

    /**
     * The label above the input, or beside it for an input that {@linkplain FormInput#isLabelBeside() asks for it}
     * (default empty). While it is empty, the field is not required and there is no help, the row shows no label line.
     *
     * @return the label property
     */
    public StringProperty labelProperty() {
        return label;
    }

    /**
     * Returns the label.
     *
     * @return the label
     */
    public String getLabel() {
        return label.get();
    }

    /**
     * Sets the label.
     *
     * @param value the label
     */
    public void setLabel(String value) {
        label.set(value);
    }

    /**
     * Whether the row shows its label (default true). A control with headings of its own needs none above it; the
     * label then still names the control for a screen reader, as its accessible text. The asterisk and the icon of the
     * help keep their line; the description, the label's tooltip, does not show.
     *
     * @return the labelVisible property
     * @since 1.1.0-RC3
     */
    public BooleanProperty labelVisibleProperty() {
        return labelVisible;
    }

    /**
     * Returns whether the row shows its label.
     *
     * @return true while it does
     * @since 1.1.0-RC3
     */
    public boolean isLabelVisible() {
        return labelVisible.get();
    }

    /**
     * Sets whether the row shows its label.
     *
     * @param value false to hide the label
     * @since 1.1.0-RC3
     */
    public void setLabelVisible(boolean value) {
        labelVisible.set(value);
    }

    /**
     * Whether the field is required (default false), shown as an asterisk after the label. The row only shows it;
     * checking that a required field has a value is the application's.
     *
     * @return the required property
     */
    public BooleanProperty requiredProperty() {
        return required;
    }

    /**
     * Returns whether the field is required.
     *
     * @return true when required
     */
    public boolean isRequired() {
        return required.get();
    }

    /**
     * Sets whether the field is required.
     *
     * @param value true when required
     */
    public void setRequired(boolean value) {
        required.set(value);
    }

    /**
     * The description, shown as the label's tooltip (default empty: no tooltip).
     *
     * @return the description property
     */
    public StringProperty descriptionProperty() {
        return description;
    }

    /**
     * Returns the description.
     *
     * @return the description
     */
    public String getDescription() {
        return description.get();
    }

    /**
     * Sets the description.
     *
     * @param value the description; empty or null for no tooltip
     */
    public void setDescription(String value) {
        description.set(value);
    }

    /**
     * The help, a text in Markdown that says what the field means (default empty: none). While there is one, an icon
     * stands at the end of the label line. The help shows under the field and its messages, or above the field where
     * the screen ends, never over it, and scrolls where neither side has room for all of it. It is open while the mouse
     * rests on the icon, and after a click on the icon or F1 in the input until Escape, a click outside the row or a
     * second click on the icon. It closes as well when the row leaves its window or is hidden, when its input is
     * disabled and when this text turns empty. As plain text it is the
     * {@linkplain Node#accessibleHelpProperty() accessible help} of the input's
     * {@linkplain FormInput#getFocusTarget() focus target}, unless the application gave that node one of its own.
     *
     * @return the help property
     * @since 1.1.0-RC3
     */
    public StringProperty helpProperty() {
        return help;
    }

    /**
     * Returns the help.
     *
     * @return the help, in Markdown
     * @since 1.1.0-RC3
     */
    public String getHelp() {
        return help.get();
    }

    /**
     * Sets the help.
     *
     * @param value the help, in Markdown; empty, blank or null for none
     * @since 1.1.0-RC3
     */
    public void setHelp(String value) {
        help.set(value);
    }

    /**
     * What a screen reader says for the icon of the help (default <i>Help</i>).
     *
     * @return the help icon's text property
     * @since 1.1.0-RC3
     */
    public StringProperty helpIconTextProperty() {
        return helpIconText;
    }

    /**
     * Returns what a screen reader says for the icon of the help.
     *
     * @return the help icon's text
     * @since 1.1.0-RC3
     */
    public String getHelpIconText() {
        return helpIconText.get();
    }

    /**
     * Sets what a screen reader says for the icon of the help.
     *
     * @param value the help icon's text
     * @since 1.1.0-RC3
     */
    public void setHelpIconText(String value) {
        helpIconText.set(value);
    }

    /**
     * What a click on a link in the help does: a handler that gets the link's address (default null: nothing). The
     * row opens no browser by itself. What holds many rows binds this property of each to a handler of its own.
     *
     * @return the help's link handler property
     * @since 1.1.0-RC3
     */
    public ObjectProperty<Consumer<String>> onHelpLinkActionProperty() {
        return onHelpLinkAction;
    }

    /**
     * Returns the handler of the links in the help.
     *
     * @return the handler, or null
     * @since 1.1.0-RC3
     */
    public Consumer<String> getOnHelpLinkAction() {
        return onHelpLinkAction.get();
    }

    /**
     * Sets the handler of the links in the help.
     *
     * @param handler the handler, which gets the link's address, or null
     * @since 1.1.0-RC3
     */
    public void setOnHelpLinkAction(Consumer<String> handler) {
        onHelpLinkAction.set(handler);
    }

    /**
     * The row's input (default null: none), any {@link FormInput}, shown between the label line and the messages.
     * The row shows the input's own messages above the application's, sets the input's state from all of them and shows
     * {@code :input-disabled} while the input is disabled; replacing the input moves all of this to the new one and
     * sets the old input's state back to normal.
     *
     * @return the input property
     */
    public ObjectProperty<FormInput<?>> inputProperty() {
        return input;
    }

    /**
     * Returns the input.
     *
     * @return the input, or null
     */
    public FormInput<?> getInput() {
        return input.get();
    }

    /**
     * Sets the input.
     *
     * @param value the input, or null
     */
    public void setInput(FormInput<?> value) {
        input.set(value);
    }

    /**
     * The application's messages under the input, in display order, after the messages the input reports itself
     * ({@link FormInput#getInputMessages()}): one wrapped line each, coloured by severity, shown exactly as given,
     * selectable and copyable, with the whole text as tooltip. While this list and the input's own are empty, nothing
     * is shown under the input. Every change sets the input's state anew, from both lists. Null elements are ignored,
     * in both lists.
     *
     * @return the live list of messages
     */
    public ObservableList<FieldMessage> getMessages() {
        return messages;
    }

    /** The icon and the popup of the help: what the package's tests open and read. */
    FieldHelp fieldHelp() {
        return fieldHelp;
    }

    // --- Children ------------------------------------------------------------------------------------

    /**
     * Puts the children in their order: the label line, the input, the messages. An input with its label beside it
     * shares one line with the label line.
     */
    private void updateChildren() {
        List<Node> children = new ArrayList<>();
        FormInput<?> current = input.get();
        boolean beside = isLabelBeside();
        besideLine.getChildren().clear();
        if (beside) {
            besideLine.getChildren().setAll(current.getNode(), labelRow);
            children.add(besideLine);
        } else {
            children.add(labelRow);
            if (current != null) {
                children.add(current.getNode());
            }
        }
        children.add(messagesBox);
        getChildren().setAll(children);
    }

    /** Whether the row's input has its label beside it. */
    private boolean isLabelBeside() {
        return input.get() != null && input.get().isLabelBeside();
    }

    /**
     * A click on a label beside its input presses the input, as a click on a check box's text does. Marking the label
     * with the mouse is no click, so its text can still be copied.
     */
    private void labelClicked(MouseEvent event) {
        if (!isLabelBeside() || event.getButton() != MouseButton.PRIMARY || !event.isStillSincePress()) {
            return;
        }
        Node target = input.get().getFocusTarget();
        labelNode.deselect();
        target.requestFocus();
        target.executeAccessibleAction(AccessibleAction.FIRE);
    }

    /**
     * The label names the input's focus target as its accessible text, and a control of several parts as a whole. The
     * row only ever replaces or removes an accessible text it set itself, so an application's own stays.
     */
    private void updateLabelTarget() {
        labelledNodes.forEach((node, given) -> {
            if (given.equals(node.getAccessibleText()) && !node.accessibleTextProperty().isBound()) {
                node.setAccessibleText(null);
            }
        });
        labelledNodes.clear();
        FormInput<?> current = input.get();
        String text = label.get();
        if (current == null || text == null || text.isEmpty()) {
            return;
        }
        List<Node> targets = current instanceof NodeInput<?> control ? control.getLabelledNodes()
                : List.of(current.getFocusTarget());
        for (Node target : targets) {
            String existing = target.getAccessibleText();
            if ((existing == null || existing.isEmpty()) && !target.accessibleTextProperty().isBound()) {
                target.setAccessibleText(text);
                labelledNodes.put(target, text);
            }
        }
    }

    // --- Layout --------------------------------------------------------------------------------------

    /**
     * The row is as wide as its label line and its input: the messages wrap at that width and never widen it, so a
     * long message does not stretch the form.
     */
    @Override
    protected double computePrefWidth(double height) {
        double width = 0;
        for (Node child : getManagedChildren()) {
            if (child != messagesBox) {
                width = Math.max(width, child.prefWidth(-1));
            }
        }
        return snappedLeftInset() + snapSizeX(width) + snappedRightInset();
    }

    /**
     * Returns how far below the row's top its input begins: below the label line, or at the top for an input without
     * one above it. A form puts the inputs of one line at one height by it.
     *
     * @param width the width of the row
     * @return the distance
     */
    double inputTop(double width) {
        double top = snappedTopInset();
        if (isLabelBeside() || !labelRow.isManaged()) {
            return top;
        }
        double inner = Math.max(0, width - snappedLeftInset() - snappedRightInset());
        return top + snapSizeY(labelRow.prefHeight(inner)) + snapSpaceY(getSpacing());
    }

    // --- Messages and state --------------------------------------------------------------------------

    /** Listens to the new input's own messages instead of the old input's. */
    private void followInputMessages(FormInput<?> newInput) {
        inputMessages.removeListener(inputMessagesListener);
        inputMessages = newInput == null ? FXCollections.emptyObservableList() : newInput.getInputMessages();
        inputMessages.addListener(inputMessagesListener);
    }

    /**
     * Listens to the new input's node for its disabled state instead of the old one's. The node's {@code disabled}
     * (not {@code disable}) also turns true through a parent, the row or a form around it.
     */
    private void followInputDisabled(FormInput<?> newInput) {
        if (disabledSource != null) {
            disabledSource.disabledProperty().removeListener(disabledListener);
        }
        disabledSource = newInput == null ? null : newInput.getNode();
        if (disabledSource != null) {
            disabledSource.disabledProperty().addListener(disabledListener);
        }
    }

    /**
     * Shows {@code :input-disabled} while the input's node is disabled, so the theme dims the row's texts, and
     * disables the help with it.
     */
    private void updateInputDisabled() {
        boolean disabled = disabledSource != null && disabledSource.isDisabled();
        pseudoClassStateChanged(INPUT_DISABLED_PSEUDO_CLASS, disabled);
        fieldHelp.getIcon().setDisable(disabled);
    }

    /**
     * Leaves what the input reports itself to a form, which decides when a reader hears of it and shows it among
     * {@link #getMessages()}.
     */
    void leaveInputMessagesToForm() {
        inputMessagesLeft = true;
        updateMessages();
        updateInputState();
    }

    /** All messages in display order: the input's own first, then the application's. */
    private List<FieldMessage> allMessages() {
        List<FieldMessage> all = inputMessagesLeft ? new ArrayList<>() : new ArrayList<>(inputMessages);
        all.addAll(messages);
        return all;
    }

    /** Shows one selectable text per message, in display order; hides the box while there is none. */
    private void updateMessages() {
        List<Node> texts = new ArrayList<>();
        for (FieldMessage message : allMessages()) {
            if (message != null) {
                texts.add(messageText(message));
            }
        }
        messagesBox.getChildren().setAll(texts);
        messagesBox.setVisible(!texts.isEmpty());
        messagesBox.setManaged(!texts.isEmpty());
    }

    /**
     * Sets the input's state from all messages, its own and the application's: error before warning; info does not
     * colour the input.
     */
    private void updateInputState() {
        FormInput<?> current = input.get();
        if (current != null) {
            current.stateProperty().set(stateOf(allMessages()));
        }
    }

    private static FieldState stateOf(List<FieldMessage> messages) {
        FieldState state = FieldState.NORMAL;
        for (FieldMessage message : messages) {
            if (message == null) {
                continue;
            }
            if (message.severity() == MessageSeverity.ERROR) {
                return FieldState.ERROR;
            }
            if (message.severity() == MessageSeverity.WARNING) {
                state = FieldState.WARNING;
            }
        }
        return state;
    }

    private static SelectableText messageText(FieldMessage message) {
        SelectableText text = new SelectableText();
        text.setText(message.text());
        text.getStyleClass().add("form-field-message");
        text.setMaxWidth(Double.MAX_VALUE);
        Tooltip tooltip = new Tooltip(message.text());
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(MESSAGE_TOOLTIP_WIDTH);
        text.setTooltip(tooltip);
        text.pseudoClassStateChanged(ERROR_PSEUDO_CLASS, message.severity() == MessageSeverity.ERROR);
        text.pseudoClassStateChanged(WARNING_PSEUDO_CLASS, message.severity() == MessageSeverity.WARNING);
        text.pseudoClassStateChanged(INFO_PSEUDO_CLASS, message.severity() == MessageSeverity.INFO);
        return text;
    }

    private void updateTooltip() {
        String text = description.get();
        labelNode.setTooltip(text == null || text.isEmpty() ? null : descriptionTooltip);
    }
}
