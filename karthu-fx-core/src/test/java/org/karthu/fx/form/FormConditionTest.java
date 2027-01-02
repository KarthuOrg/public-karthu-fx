package org.karthu.fx.form;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fields that show only while a condition holds: what they give, say and count for while they are hidden, what becomes
 * of their section and of the focus, and that they come back as they were.
 */
class FormConditionTest {

    private final Form form = new Form();
    private final List<String> stored = new ArrayList<>();
    private FormEntry<Boolean> signIn;
    private FormEntry<String> user;
    private FormEntry<BigDecimal> tries;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection server = form.addSection("Server");
        signIn = server.add("Sign in", 2, new SwitchInput());
        user = server.add("User", 2, new TextInput()).required().showWhen(() -> signIn.getValue());
        server.add("Host", 2, new TextInput());
        FormSection limits = form.addSection("Limits");
        tries = limits.add("Tries", 3, new NumberInput()).showWhen(() -> !user.getValue().isEmpty());
        form.setOnSave(() -> {
            stored.add(user.getValue() + ":" + tries.getValue());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        reader = new FormReader(form);
    }

    private boolean shows(String label) {
        return FormReader.isShown(reader.row(label));
    }

    @Test
    @DisplayName("a hidden field gives the empty value and comes back with what was typed")
    void hiddenValue() {
        assertFalse(shows("User"), "before any record is opened");
        form.open(() -> {
            signIn.setValue(true);
            user.setValue("anna");
            tries.setValue(BigDecimal.TEN);
        });
        assertTrue(shows("User"));
        assertEquals("anna", user.getValue());

        signIn.setValue(false);
        assertFalse(shows("User"));
        assertEquals("", user.getValue());
        assertEquals("anna", user.getTypedValue());
        assertFalse(shows("Tries"), "its condition reads the field that is hidden now");
        assertNull(tries.getValue());

        signIn.setValue(true);
        assertTrue(shows("User"));
        assertEquals("anna", user.getValue());
        assertEquals(BigDecimal.TEN, tries.getValue());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("a hidden field leaves no gap, and the legend shows only while a required field does")
    void layout() {
        // The status says the same before and after, so that it is not its text that has the footer laid out.
        form.openNew(() -> { });
        double withoutUser = reader.row("Host").getBoundsInParent().getMinX();
        reader.layOut();
        assertFalse(reader.node("form-legend").isVisible());
        signIn.setValue(true);
        reader.layOut();
        assertTrue(reader.node("form-legend").isVisible());
        assertEquals(withoutUser, reader.row("User").getBoundsInParent().getMinX(), 0.5);
        assertTrue(reader.row("Host").getBoundsInParent().getMinX() > withoutUser);
        signIn.setValue(false);
        reader.layOut();
        assertEquals(withoutUser, reader.row("Host").getBoundsInParent().getMinX(), 0.5);
        assertFalse(reader.node("form-legend").isVisible());
    }

    @Test
    @DisplayName("a section hides while none of its fields shows, and one that never had any stays")
    void section() {
        form.addSection("Empty");
        reader.layOut();
        List<Boolean> shown = new ArrayList<>();
        reader.nodes("form-section").forEach(section -> shown.add(section.isVisible() && section.isManaged()));
        assertEquals(List.of(true, false, true), shown);
        assertFalse(reader.nodes("form-section").get(1).isManaged(), "it leaves no gap");
        signIn.setValue(true);
        user.setValue("anna");
        assertTrue(reader.nodes("form-section").get(1).isVisible());
        assertTrue(reader.nodes("form-section").get(1).isManaged());
    }

    @Test
    @DisplayName("a hidden field is neither wrong nor changed: it keeps nobody from saving and the footer not names it")
    void hiddenDoesNotCount() {
        form.open(() -> signIn.setValue(true));
        reader.typeAndLeave("User", "x");
        reader.typeAndLeave("User", "");
        assertEquals(List.of("is required"), reader.messages("User"));
        assertEquals(List.of("1 error", ""), reader.marks());
        reader.type("User", "bert");
        assertEquals("Changed: User", reader.status());
        reader.type("User", "");

        signIn.setValue(false);
        assertEquals(List.of(), reader.messages("User"));
        assertEquals(List.of("", ""), reader.marks());
        reader.type("User", "bert");
        assertEquals("Changed: Sign in", reader.status());
        form.save();
        assertEquals(List.of(":null"), stored);

        reader.discardButton().fire();
        signIn.setValue(true);
        assertEquals("bert", user.getValue(), "what it held was saved with the rest");
    }

    @Test
    @DisplayName("Discard takes back what a hidden field holds too")
    void discardHidden() {
        form.open(() -> {
            signIn.setValue(true);
            user.setValue("anna");
        });
        reader.type("User", "bert");
        signIn.setValue(false);
        reader.discardButton().fire();
        assertTrue(shows("User"));
        assertEquals("anna", user.getValue());
    }

    @Test
    @DisplayName("when the field with the focus hides, the next one that shows gets the focus, else the one before")
    void focus() {
        form.open(() -> signIn.setValue(true));
        reader.field("User").requestFocus();
        signIn.setValue(false);
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        signIn.setValue(true);
        reader.type("User", "anna");
        reader.field("Tries").requestFocus();
        user.setValue("");
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        reader.field("Sign in").requestFocus();
        signIn.setValue(false);
        assertSame(reader.field("Sign in"), reader.scene().getFocusOwner(), "the focus of a field that stays, stays");
    }

    @Test
    @DisplayName("the focus passes over a folded section, and goes into a field that shows from now on")
    void focusPassesOver() {
        Form two = new Form();
        FormSection section = two.addSection("One");
        FormEntry<String> first = section.add("First", 6, new TextInput());
        FormEntry<String> here = section.add("Here", 6, new TextInput());
        here.showWhen(() -> !first.getValue().equals("other"));
        FormSection folded = two.addSection("Folded");
        folded.add("Inside", 6, new TextInput());
        folded.foldable(() -> "");
        folded.setFolded(true);
        two.addSection("Three").add("Instead", 6, new TextInput()).showWhen(() -> first.getValue().equals("other"));
        FormReader other = new FormReader(two);

        other.field("Here").requestFocus();
        first.setValue("other");
        assertSame(other.field("Instead"), other.scene().getFocusOwner());
    }

    @Test
    @DisplayName("a condition may read a field further down that hides itself")
    void readsFurtherDown() {
        Form two = new Form();
        FormSection section = two.addSection("One");
        FormEntry<String> first = section.add("First", 2, new TextInput());
        FormEntry<String> second = section.add("Second", 2, new TextInput());
        FormEntry<Boolean> third = section.add("Third", 2, new SwitchInput());
        first.showWhen(() -> !second.getValue().isEmpty());
        second.showWhen(third::getValue);
        FormReader other = new FormReader(two);
        two.open(() -> {
            first.setValue("a");
            second.setValue("b");
            third.setValue(true);
        });
        assertEquals("a", first.getValue());
        third.setValue(false);
        assertEquals("", first.getValue());
        assertFalse(FormReader.isShown(other.row("First")));
        third.setValue(true);
        assertTrue(FormReader.isShown(other.row("First")));
    }

    @Test
    @DisplayName("conditions that turn each other around come to an end")
    void endless() {
        Form two = new Form();
        FormSection section = two.addSection("One");
        List<FormEntry<String>> entries = new ArrayList<>();
        entries.add(section.add("One", 3, new TextInput()));
        entries.add(section.add("Two", 3, new TextInput()));
        entries.get(0).showWhen(() -> entries.get(1).getValue().isEmpty());
        entries.get(1).showWhen(() -> !entries.get(0).getValue().isEmpty());
        FormReader other = new FormReader(two);
        entries.get(1).setValue("b");
        entries.get(0).setValue("a");
        assertEquals("a", other.text("One"));
    }
}
