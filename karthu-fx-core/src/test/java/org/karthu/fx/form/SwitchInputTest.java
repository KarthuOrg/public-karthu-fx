package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.scene.AccessibleAction;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.event.EventType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.components.ToggleSwitch;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.fill;
import static org.karthu.fx.form.FormTestSupport.hasPseudoClass;
import static org.karthu.fx.form.FormTestSupport.layOut;
import static org.karthu.fx.form.FormTestSupport.tokenSwatch;

/**
 * The switch as a form input through its public API, without a window: its value, read-only, disabled and its state,
 * the binding it never offers, and the row that shows its label beside it.
 */
class SwitchInputTest {

    private SwitchInput input;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createInput() {
        input = new SwitchInput();
    }

    // --- Value ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("a switch starts off; its value is whether it is on, set by the application and by the reader")
    void value() {
        layOut(input);
        assertFalse(input.getValue());
        assertEquals(Boolean.FALSE, input.valueProperty().getValue());

        input.setValue(true);
        assertTrue(toggle().isSelected(), "the switch follows the application");

        click(toggle());
        assertFalse(input.getValue(), "a click turns it off");
        space();
        assertTrue(input.getValue(), "Space turns it on again");
    }

    // --- Read-only and disabled ----------------------------------------------------------------------

    @Test
    @DisplayName("read-only, the switch takes the focus and ignores mouse, keyboard and screen reader; the application"
            + " still sets it")
    void readOnly() {
        input.setValue(true);
        input.setReadOnly(true);
        layOut(input);
        Scene scene = input.getScene();

        assertTrue(hasPseudoClass(input, "readonly"));
        click(toggle());
        assertTrue(input.getValue(), "the mouse");
        assertSame(toggle(), scene.getFocusOwner(), "a click gives it the focus, as on every read-only input");
        assertTrue(toggle().isFocusTraversable(), "it stays in the tab order");
        space();
        assertTrue(input.getValue(), "the keyboard");
        toggle().executeAccessibleAction(AccessibleAction.FIRE);
        assertTrue(input.getValue(), "a screen reader");

        input.setValue(false);
        assertFalse(toggle().isSelected(), "the application still sets it");

        input.setReadOnly(false);
        assertFalse(hasPseudoClass(input, "readonly"));
        space();
        assertTrue(input.getValue(), "editable again");
        toggle().executeAccessibleAction(AccessibleAction.FIRE);
        assertFalse(input.getValue(), "the screen reader too");
    }

    @Test
    @DisplayName("read-only keeps the full colours; disabled, the switch is dimmed once and ignores the reader")
    void readOnlyIsNotDimmedDisabledIs() {
        input.setReadOnly(true);
        layOut(input);
        assertEquals(1, input.getOpacity() * toggle().getOpacity(), 0.001);

        input.setReadOnly(false);
        input.setDisable(true);
        layOut(input);
        assertEquals(0.5, input.getOpacity() * toggle().getOpacity(), 0.001);
        click(toggle());
        space();
        toggle().executeAccessibleAction(AccessibleAction.FIRE);
        assertFalse(input.getValue());
    }

    @Test
    @DisplayName("in a scrolled view too a click puts the focus on the switch and leaves it there, read-only as well")
    void keepsTheFocusInAScrolledView() {
        ScrollPane scrolled = new ScrollPane(new FormField("Sign in", input));
        layOut(scrolled);

        click(toggle());
        assertSame(toggle(), input.getScene().getFocusOwner());
        scrolled.requestFocus();
        input.setReadOnly(true);
        click(toggle());
        assertSame(toggle(), input.getScene().getFocusOwner(), "read-only");
    }

    // --- State ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("an error and a warning show as a ring around the switch in their colour; no state shows none")
    void state() {
        Region error = tokenSwatch("-fx-error-border");
        Region warning = tokenSwatch("-fx-status-paused");
        layOut(input, error, warning);
        assertEquals(FieldState.NORMAL, input.getState());
        assertNull(track().getBorder());
        double width = input.getWidth();

        input.setState(FieldState.ERROR);
        layOut(input, error, warning);
        assertTrue(hasPseudoClass(input, "error"));
        assertEquals(fill(error), ring().getTopStroke());
        assertEquals(width, input.getWidth(), "the ring takes no room");

        input.setState(FieldState.WARNING);
        layOut(input, error, warning);
        assertFalse(hasPseudoClass(input, "error"));
        assertTrue(hasPseudoClass(input, "warning"));
        assertEquals(fill(warning), ring().getTopStroke());

        input.setState(null);
        layOut(input, error, warning);
        assertFalse(hasPseudoClass(input, "warning"));
        assertNull(track().getBorder());
    }

    // --- Binding -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a switch has a binding as the contract asks, which is never bindable nor bound, whatever is set: no"
            + " {} icon, no chip, and the switch keeps showing its value")
    void neverBindable() {
        FieldBinding binding = input.getBinding();
        assertNotNull(binding);
        assertSame(binding, input.getBinding());
        input.setValue(true);

        binding.getCandidates().setAll(new BindingCandidate("active"));
        binding.setBindable(true);
        binding.setBoundName("active");
        layOut(input);

        assertFalse(binding.isBindable());
        assertFalse(binding.isBound());
        assertNull(input.lookup(".form-frame-bind"));
        assertNull(input.lookup(".form-chip"));
        assertTrue(toggle().isVisible());
        space();
        assertFalse(input.getValue(), "the reader still turns it");
    }

    // --- In a row ------------------------------------------------------------------------------------

    @Test
    @DisplayName("in a row the label stands beside the switch on its line, the asterisk after it, the messages below")
    void labelBesideTheSwitch() {
        FormField row = new FormField("Sign in", input);
        row.setRequired(true);
        row.getMessages().add(FieldMessage.error("The server asks for it."));
        layOut(row);

        Bounds toggle = boundsIn(row, toggle());
        Bounds label = boundsIn(row, label(row));
        Bounds asterisk = boundsIn(row, row.lookup(".form-field-required"));
        Bounds message = boundsIn(row, row.lookup(".form-field-message"));
        assertTrue(toggle.getMaxX() < label.getMinX(), "the label after the switch");
        assertTrue(label.getMaxX() <= asterisk.getMinX(), "the asterisk after the label");
        assertEquals(toggle.getCenterY(), label.getCenterY(), 1, "one line");
        assertTrue(message.getMinY() >= Math.max(toggle.getMaxY(), label.getMaxY()), "the message below");
        assertEquals(FieldState.ERROR, input.getState());
        assertEquals("Sign in", toggle().getAccessibleText());
    }

    @Test
    @DisplayName("every other input keeps its label above it, also after a switch left the row")
    void otherInputsKeepTheLabelAbove() {
        FormField row = new FormField("Sign in", input);
        layOut(row);

        TextInput text = new TextInput();
        row.setInput(text);
        layOut(row);

        assertTrue(boundsIn(row, label(row)).getMaxY() <= boundsIn(row, text).getMinY());
        assertNull(row.lookup(".toggle-switch"));

        row.setInput(input);
        layOut(row);
        assertEquals(boundsIn(row, toggle()).getCenterY(), boundsIn(row, label(row)).getCenterY(), 1);
        assertTrue(input.isLabelBeside());
        assertFalse(text.isLabelBeside());
    }

    @Test
    @DisplayName("a click on the label turns the switch and puts the focus on it, as on a check box's text")
    void clickOnTheLabel() {
        FormField row = new FormField("Sign in", input);
        layOut(row);

        click(label(row).lookup(".content"));
        assertTrue(input.getValue());
        assertSame(toggle(), row.getScene().getFocusOwner());
        click(label(row).lookup(".content"));
        assertFalse(input.getValue());

        input.setReadOnly(true);
        click(label(row).lookup(".content"));
        assertFalse(input.getValue(), "read-only");
        input.setReadOnly(false);
        input.setDisable(true);
        click(label(row).lookup(".content"));
        assertFalse(input.getValue(), "disabled");
    }

    @Test
    @DisplayName("marking the label with the mouse and another button's click leave the switch as it is")
    void markingTheLabelDoesNotTurnTheSwitch() {
        FormField row = new FormField("Sign in", input);
        layOut(row);
        Node text = label(row).lookup(".content");

        text.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, MouseButton.PRIMARY, false));
        text.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, MouseButton.SECONDARY, true));

        assertFalse(input.getValue());
    }

    @Test
    @DisplayName("a click on the label above another input changes nothing")
    void clickOnAnotherInputsLabel() {
        ComboInput<String> combo = new ComboInput<>();
        combo.getItems().addAll("one", "two");
        FormField row = new FormField("Choice", combo);
        layOut(row);

        click(label(row).lookup(".content"));

        assertNull(combo.getValue());
        assertNull(row.getScene().getFocusOwner() == combo.getFocusTarget() ? combo : null, "the focus");
    }

    @Test
    @DisplayName("the switch's row is as high as a text input, its label on the line of the input's text")
    void asHighAsAFrame() {
        FormField row = new FormField("Sign in", input);
        TextInput text = new TextInput();
        text.setValue("Ada");
        layOut(row, text);

        assertEquals(text.getHeight(), row.getHeight(), 0.5);
        assertEquals(baseline(text, text.getTextField()), baseline(row, label(row)), 1);
    }

    @Test
    @DisplayName("without a label the switch's row is as high as a text input too")
    void asHighAsAFrameWithoutALabel() {
        FormField row = new FormField("", input);
        FormField hidden = new FormField("Sign in", new SwitchInput());
        hidden.setLabelVisible(false);
        TextInput text = new TextInput();
        layOut(row, hidden, text);

        assertEquals(text.getHeight(), row.getHeight(), 0.5);
        assertEquals(text.getHeight(), hidden.getHeight(), 0.5);
    }

    @Test
    @DisplayName("a label too long for the row wraps beside the switch, and the messages stand below all of its lines")
    void longLabelWraps() {
        FormField row = new FormField("The server asks for a sign-in before it takes a mail", input);
        row.getMessages().add(FieldMessage.error("Not now."));
        row.setMaxWidth(180);
        layOut(row);

        Bounds label = boundsIn(row, label(row));
        assertTrue(label.getHeight() > 30, "wrapped");
        assertTrue(label.getMaxX() <= 180);
        assertTrue(label.getMaxY() <= boundsIn(row, row.lookup(".form-field-message")).getMinY());
    }

    @Test
    @DisplayName("the label beside the switch is in the text colour with the switch's hand, as a check box's text; the"
            + " label above an input keeps its look")
    void lookOfTheLabel() {
        Region text = tokenSwatch("-fx-text-color");
        Region secondary = tokenSwatch("-fx-text-secondary-color");
        FormField row = new FormField("Sign in", input);
        FormField other = new FormField("Name", new TextInput());
        layOut(row, other, text, secondary);

        assertEquals(fill(text), ((Text) label(row).lookup(".text")).getFill());
        assertEquals(Cursor.HAND, label(row).lookup(".content").getCursor());
        assertEquals(fill(secondary), ((Text) label(other).lookup(".text")).getFill());
        assertEquals(Cursor.TEXT, label(other).lookup(".content").getCursor());

        input.setDisable(true);
        layOut(row, text);
        assertEquals(Cursor.DEFAULT, label(row).lookup(".content").getCursor());
    }

    // --- Support -------------------------------------------------------------------------------------

    private ToggleSwitch toggle() {
        return (ToggleSwitch) input.getFocusTarget();
    }

    private Region track() {
        return (Region) toggle().lookup(".toggle-switch-track");
    }

    private BorderStroke ring() {
        assertNotNull(track().getBorder(), "no ring");
        return track().getBorder().getStrokes().get(0);
    }

    private static TextArea label(FormField row) {
        return (TextArea) row.lookup(".form-field-label");
    }

    private static Bounds boundsIn(Region row, Node node) {
        return row.sceneToLocal(node.localToScene(node.getLayoutBounds()));
    }

    /** The y of the first line's baseline of a text control inside a region. */
    private static double baseline(Region region, Node textControl) {
        Node text = textControl.lookup(".text");
        Bounds bounds = region.sceneToLocal(text.localToScene(text.getLayoutBounds()));
        return bounds.getCenterY();
    }

    private void space() {
        toggle().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false, false, false, false));
        toggle().fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.SPACE, false, false, false, false));
    }

    /** A press, a release and a click with the primary button, as the toolkit sends them. */
    private static void click(Node node) {
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED,
                MouseEvent.MOUSE_CLICKED)) {
            node.fireEvent(mouse(type, MouseButton.PRIMARY, true));
        }
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, MouseButton button, boolean still) {
        boolean down = type == MouseEvent.MOUSE_PRESSED;
        return new MouseEvent(type, 2, 2, 2, 2, button, 1, false, false, false, false,
                down && button == MouseButton.PRIMARY, false, down && button == MouseButton.SECONDARY, true,
                button == MouseButton.SECONDARY, still, new PickResult(null, 2, 2));
    }
}
