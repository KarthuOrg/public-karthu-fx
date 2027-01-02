package org.karthu.fx.form;

import javafx.scene.control.Button;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The application asked the reader something more before it did anything, such as which file to import, and they
 * thought better of it. They know that nothing happened, so the form says nothing, and their changes stay changes.
 */
class FormCancelledTest {

    private final Form form = new Form();
    private final List<String> asked = new ArrayList<>();
    private final List<String> went = new ArrayList<>();
    private Choice choice = Choice.SAVE;
    private FormEntry<String> host;
    private FormReader reader;
    private CompletableFuture<FormAnswer> application;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        host = form.addSection("Server").add("Host", 6, new TextInput());
        form.setOnSave(() -> ask("save"));
        form.addAction("Import", () -> ask("import"));
        form.setLeaveQuestion(request -> {
            asked.add("question");
            return choice;
        });
        reader = new FormReader(form);
        form.open(() -> host.setValue("one"));
        reader.type("Host", "two");
    }

    private CompletableFuture<FormAnswer> ask(String what) {
        asked.add(what);
        application = new CompletableFuture<>();
        return application;
    }

    private void assertAsBefore() {
        assertEquals("", reader.notice());
        assertEquals("Changed: Host", reader.status());
        assertTrue(form.isChanged());
        assertEquals("two", host.getValue());
        assertFalse(reader.node("form-progress").isVisible());
    }

    @Test
    @DisplayName("an action the reader cancels says nothing and changes nothing, and can be pressed again")
    void action() {
        Button button = (Button) reader.node("form-action");
        button.requestFocus();
        button.fire();
        application.complete(FormAnswer.cancelled());
        assertAsBefore();
        assertSame(button, reader.scene().getFocusOwner());

        button.fire();
        application.complete(FormAnswer.done());
        assertEquals("Import: done", reader.notice());
        assertEquals(List.of("import", "import"), asked);
    }

    @Test
    @DisplayName("a save the reader cancels leaves the changes changes")
    void save() {
        form.save();
        application.complete(FormAnswer.cancelled());
        assertAsBefore();
        form.save();
        application.complete(FormAnswer.done());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("the reader who wanted to save and leave stays with the record, in the field they were in")
    void leaving() {
        ((Button) reader.node("form-action")).requestFocus();
        form.leave(() -> went.add("next"));
        application.complete(FormAnswer.cancelled());
        assertAsBefore();
        assertEquals(List.of(), went);
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        form.leave(() -> went.add("next"));
        application.complete(FormAnswer.done());
        assertEquals(List.of("next"), went);
        assertEquals(List.of("question", "save", "question", "save"), asked);
    }

    @Test
    @DisplayName("who wants to leave while their save is under way, and cancels that, stays too, without a question")
    void leavingWhileSaving() {
        form.save();
        form.leave(() -> went.add("next"));
        application.complete(FormAnswer.cancelled());
        assertAsBefore();
        assertEquals(List.of("save"), asked);

        choice = Choice.DISCARD;
        form.save();
        application.complete(FormAnswer.done());
        assertEquals(List.of(), went, "the wish to leave was given up with the save");
    }

    @Test
    @DisplayName("what was cancelled has nothing wrong with a field")
    void noMessages() {
        assertThrows(IllegalStateException.class, () -> FormAnswer.cancelled().and(host, "is unknown"));
    }
}
