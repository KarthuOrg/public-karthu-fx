package org.karthu.fx.form;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.HBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A control of the application's own in a form: several parts that are one field, and a row without a label above it.
 */
class FormNodeInputTest {

    private final CheckBox read = new CheckBox("Read");
    private final CheckBox write = new CheckBox("Write");
    private final ObjectProperty<String> rights = new SimpleObjectProperty<>();
    private Form form;
    private FormSection section;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        form = new Form();
        section = form.addSection("Permissions");
        section.add("Name", 3, new TextInput());
        reader = new FormReader(form);
    }

    @Test
    @DisplayName("the parts of a control are one field: from any of them the focus comes back to it, and so does the"
            + " control's change")
    void partsAreOneField() {
        section.add("Rights", 3, rightsInput());
        reader.layOut();
        Scene scene = reader.scene();

        reader.field("Name").requestFocus();
        write.requestFocus();
        rights.set("Write");
        assertEquals("Changed: Rights", reader.status());

        reader.discardButton().requestFocus();
        reader.discardButton().fire();

        assertNull(rights.get());
        assertSame(read, scene.getFocusOwner(), "back in the field left last, at its first part");
    }

    @Test
    @DisplayName("a control with headings of its own does without a label above it; the label still names it")
    void withoutALabelAbove() {
        NodeInput<String> input = rightsInput();
        FormEntry<String> entry = section.add("Rights", 6, input).hideLabel();
        reader.layOut();

        Node label = reader.row("Rights").lookup(".form-field-label");
        assertFalse(label.isVisible());
        assertEquals(0, input.getBoundsInParent().getMinY(), 0.5);
        assertEquals("Rights", entry.getLabel());
        assertEquals("Rights", input.getAccessibleText());
        rights.set("Write");
        assertEquals("Changed: Rights", reader.status());
    }

    @Test
    @DisplayName("a control cannot be bound, and a form takes none that is in another place")
    void refused() {
        NodeInput<String> input = rightsInput();
        section.add("Rights", 3, input);
        assertThrows(IllegalArgumentException.class, () -> section.add("Again", 3, input));
        assertTrue(input.getParent() == reader.row("Rights"));
    }

    private NodeInput<String> rightsInput() {
        return new NodeInput<>(new HBox(8, read, write), rights);
    }
}
