package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.components.KeyValueEditor;
import org.karthu.fx.components.KeyValueEntry;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.components.TwinColumnSelector;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.fill;
import static org.karthu.fx.form.FormTestSupport.hasPseudoClass;
import static org.karthu.fx.form.FormTestSupport.layOut;
import static org.karthu.fx.form.FormTestSupport.tokenSwatch;

/**
 * A control of the application's own as a form input, through its public API and without a window: a control with one
 * part and one with several, read-only, its state, the binding it never offers, where the focus goes and what a screen
 * reader hears.
 */
class NodeInputTest {

    /** A control of several parts: a box for each right, and the rights that are ticked. */
    private final CheckBox read = new CheckBox("Read");
    private final CheckBox write = new CheckBox("Write");
    private final HBox ticks = new HBox(8, new Label("Rights"), read, write);
    private final ObjectProperty<List<String>> rights = new SimpleObjectProperty<>(List.of());

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    // --- The control and its value -------------------------------------------------------------------

    @Test
    @DisplayName("the value is the control's own property, and the control stands in the input, as wide as it")
    void nodeAndValue() {
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        input.setPrefWidth(300);
        layOut(input);

        assertSame(rights, input.valueProperty());
        assertSame(input, input.getNode());
        assertEquals(300, ticks.getWidth());
        assertEquals(ticks.prefHeight(-1), input.getHeight(), 1);

        ToggleSwitch small = new ToggleSwitch(false);
        NodeInput<Boolean> active = new NodeInput<>(small, small.selectedProperty());
        active.setPrefWidth(300);
        layOut(active);
        assertTrue(small.getBoundsInParent().getMaxX() < 60, "a control of a fixed size keeps it, at the left edge");
    }

    @Test
    @DisplayName("nothing is made of a missing control, value or focus, nor of a control that has a place already")
    void refused() {
        assertThrows(NullPointerException.class, () -> new NodeInput<>(null, rights));
        assertThrows(NullPointerException.class, () -> new NodeInput<>(ticks, null));
        assertThrows(NullPointerException.class, () -> new NodeInput<>(ticks, rights, null));
        assertNull(ticks.getParent(), "refused before anything was changed");

        VBox place = new VBox(ticks);
        assertThrows(IllegalArgumentException.class, () -> new NodeInput<>(ticks, rights));
        assertSame(place, ticks.getParent());
    }

    // --- Read-only and disabled ----------------------------------------------------------------------

    @Test
    @DisplayName("read-only disables the control and not the row; the application still sets the value, and a control"
            + " the application disabled stays so")
    void readOnly() {
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        FormField row = new FormField("Rights", input);
        write.setDisable(true);
        layOut(row);

        input.setReadOnly(true);
        assertTrue(hasPseudoClass(input, "readonly"));
        assertTrue(ticks.isDisabled());
        assertTrue(read.isDisabled());
        assertFalse(ticks.isDisable(), "the control's own property is the application's");
        assertFalse(hasPseudoClass(row, "input-disabled"), "its label can still be read");
        rights.set(List.of("Read"));
        assertEquals(List.of("Read"), input.valueProperty().getValue());

        input.setReadOnly(false);
        assertFalse(hasPseudoClass(input, "readonly"));
        assertFalse(read.isDisabled());
        assertTrue(write.isDisabled());

        input.setDisable(true);
        assertTrue(hasPseudoClass(row, "input-disabled"));
    }

    @Test
    @DisplayName("a control that can be read-only by itself does not have to be disabled: its rows stay within reach")
    void readOnlyByItself() {
        KeyValueEditor editor = new KeyValueEditor();
        editor.getEntries().add(new KeyValueEntry("Accept", "text/csv"));
        NodeInput<List<String>> input = new NodeInput<>(editor, rights);
        assertTrue(input.isDisabledWhenReadOnly());
        input.setDisabledWhenReadOnly(false);
        editor.editableProperty().bind(input.readOnlyProperty().not());
        layOut(new FormField("Headers", input));

        input.setReadOnly(true);
        assertTrue(hasPseudoClass(input, "readonly"));
        assertFalse(editor.isDisabled());
        TextField key = (TextField) editor.lookup(".key-value-key");
        assertFalse(key.isDisabled());
        assertFalse(key.isEditable());
        assertSame(key, input.getFocusTarget(), "past the box that is disabled");

        input.setDisabledWhenReadOnly(true);
        assertTrue(editor.isDisabled());
    }

    // --- State ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("an error and a warning show as a frame around the control in their colour, which takes no room; no"
            + " state shows none")
    void state() {
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        Region error = tokenSwatch("-fx-error-border");
        Region warning = tokenSwatch("-fx-status-paused");
        layOut(input, error, warning);
        assertEquals(FieldState.NORMAL, input.getState());
        assertNull(input.getBorder());
        double width = ticks.getWidth();
        double height = input.getHeight();

        input.setState(FieldState.ERROR);
        layOut(input, error, warning);
        assertTrue(hasPseudoClass(input, "error"));
        assertEquals(fill(error), frame(input).getTopStroke());
        assertEquals(width, ticks.getWidth());
        assertEquals(height, input.getHeight());

        input.setState(FieldState.WARNING);
        layOut(input, error, warning);
        assertFalse(hasPseudoClass(input, "error"));
        assertTrue(hasPseudoClass(input, "warning"));
        assertEquals(fill(warning), frame(input).getTopStroke());

        input.setState(null);
        layOut(input, error, warning);
        assertFalse(hasPseudoClass(input, "warning"));
        assertNull(input.getBorder());
    }

    // --- Binding -------------------------------------------------------------------------------------

    @Test
    @DisplayName("it has a binding as the contract asks, which is never bindable nor bound, whatever is set on it")
    void neverBindable() {
        FieldBinding binding = new NodeInput<>(ticks, rights).getBinding();

        binding.setBindable(true);
        binding.setBoundName("rights");

        assertFalse(binding.isBindable());
        assertFalse(binding.isBound());
    }

    // --- Focus ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the focus goes into the control, or into its first part that takes it")
    void focusIntoTheFirstPart() {
        DatePicker picker = new DatePicker();
        NodeInput<LocalDate> date = new NodeInput<>(picker, picker.valueProperty());
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        layOut(date, input);

        date.requestFocus();
        assertSame(picker, date.getScene().getFocusOwner());
        assertSame(picker, date.getFocusTarget());

        input.requestFocus();
        assertSame(read, input.getScene().getFocusOwner());
        assertSame(read, input.getFocusTarget());

        read.setDisable(true);
        input.requestFocus();
        assertSame(write, input.getScene().getFocusOwner(), "past a part that is disabled");
        read.setDisable(false);
        read.setVisible(false);
        assertSame(write, input.getFocusTarget(), "and past one that does not show");
    }

    @Test
    @DisplayName("a press between the parts leaves the focus in the control, also in a scrolled view, which would take"
            + " it")
    void pressBetweenTheParts() {
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        ScrollPane scrolled = new ScrollPane(input);
        layOut(scrolled);
        write.requestFocus();

        Node between = ticks.getChildren().getFirst();
        between.fireEvent(new MouseEvent(MouseEvent.MOUSE_PRESSED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, true, new PickResult(between, 1, 1)));

        assertSame(write, input.getScene().getFocusOwner());
    }

    @Test
    @DisplayName("the application can name the part that takes the focus, as one in the middle")
    void focusIntoANamedPart() {
        NodeInput<List<String>> input = new NodeInput<>(ticks, rights, write);
        layOut(input);

        input.getFocusTarget().requestFocus();

        assertSame(write, input.getScene().getFocusOwner());
    }

    @Test
    @DisplayName("the selector with two columns gets the focus in the filter of its first column")
    void focusIntoTheSelector() {
        TwinColumnSelector<String> selector = new TwinColumnSelector<>();
        NodeInput<List<String>> input = new NodeInput<>(selector, rights);
        layOut(input);

        input.requestFocus();

        Node owner = input.getScene().getFocusOwner();
        assertTrue(owner instanceof TextField && owner.getStyleClass().contains("twin-filter"), "" + owner);
    }

    // --- What a screen reader hears ------------------------------------------------------------------

    @Test
    @DisplayName("the label names a control of one part; of several it names the whole, and the first part only where"
            + " that has no text of its own")
    void label() {
        ToggleSwitch active = new ToggleSwitch(false);
        BooleanProperty on = active.selectedProperty();
        FormField one = new FormField("Active", new NodeInput<>(active, on));
        assertEquals("Active", active.getAccessibleText());

        NodeInput<List<String>> input = new NodeInput<>(ticks, rights);
        FormField several = new FormField("Rights", input);
        assertEquals("Rights", input.getAccessibleText());
        assertNull(read.getAccessibleText(), "the box still says Read");

        TwinColumnSelector<String> selector = new TwinColumnSelector<>();
        NodeInput<List<String>> groups = new NodeInput<>(selector, rights);
        FormField chosen = new FormField("Groups", groups);
        assertEquals("Groups", groups.getAccessibleText());
        assertEquals("Groups", groups.getFocusTarget().getAccessibleText());

        several.setLabel("Permissions");
        assertEquals("Permissions", input.getAccessibleText());
        several.setInput(null);
        chosen.setInput(null);
        one.setInput(null);
        assertNull(input.getAccessibleText());
        assertNull(groups.getAccessibleText());
        assertNull(groups.getFocusTarget().getAccessibleText());
        assertNull(active.getAccessibleText());
    }

    // --- Support -------------------------------------------------------------------------------------

    private static BorderStroke frame(NodeInput<?> input) {
        return input.getBorder().getStrokes().getFirst();
    }
}
