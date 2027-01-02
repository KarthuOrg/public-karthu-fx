package org.karthu.fx.form;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.onFxThread;

/**
 * A record the application opens as it saves another, in the save handler or in the step of its answer: it shows, and
 * the answer still counts for whoever asked. A dialog closes, and a reader on their way elsewhere gets there.
 */
class FormOpenWhileSavingTest {

    private final Form form = new Form();
    private final FormEntry<String> name = form.addSection("User").add("Name", 6, new TextInput());
    private final FormEntry<String> number = form.addSection("Record").add("Number", 6, new TextInput());
    private final List<String> went = new ArrayList<>();
    private CompletableFuture<FormAnswer> server;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    /** Opens the record as the server has it. */
    private void openStored() {
        form.open(() -> {
            name.setValue("berta");
            number.setValue("4711");
        });
    }

    /** Makes a handler that does something first and then asks the server. */
    private Supplier<CompletionStage<FormAnswer>> after(Runnable first) {
        return () -> {
            first.run();
            server = new CompletableFuture<>();
            return server;
        };
    }

    private FormDialog dialog() {
        FormDialog dialog = new FormDialog(null, "New user", form);
        dialog.setCloser(() -> went.add("closed"));
        reader = new FormReader(dialog);
        form.setLeaveQuestion(request -> {
            went.add("asked");
            return Choice.DISCARD;
        });
        return dialog;
    }

    @Test
    @DisplayName("opened in the handler of a dialog the record shows, and the dialog closes once it is saved")
    void handlerInADialog() throws InterruptedException {
        onFxThread(() -> {
            FormDialog dialog = dialog();
            form.setOnSave(after(this::openStored));
            form.openNew(() -> { });
            reader.type("Name", "Berta ");
            form.save();
            assertEquals("berta", reader.text("Name"));
            assertEquals("Saving ...", reader.status());
            assertFalse(dialog.isSaved());
            server.complete(FormAnswer.done());
            assertTrue(dialog.isSaved());
            assertEquals(List.of("closed"), went);
            assertEquals("No changes", reader.status());
            assertFalse(form.isNewRecord());
        });
    }

    @Test
    @DisplayName("opened in the answer's step as well, whatever the reader typed meanwhile")
    void stepInADialog() throws InterruptedException {
        onFxThread(() -> {
            FormDialog dialog = dialog();
            form.setOnSave(after(() -> { }));
            form.openNew(() -> { });
            reader.type("Name", "Berta ");
            form.save();
            reader.type("Name", "Carla");
            server.complete(FormAnswer.done().withValues(this::openStored));
            assertTrue(dialog.isSaved());
            assertEquals(List.of("closed"), went);
            assertEquals("berta 4711", name.getValue() + " " + number.getValue());
            assertFalse(form.isChanged());
        });
    }

    @Test
    @DisplayName("with what the reader typed into the record the handler opened they are asked before it closes")
    void typedIntoTheOpened() throws InterruptedException {
        onFxThread(() -> {
            FormDialog dialog = dialog();
            form.setOnSave(after(this::openStored));
            form.openNew(() -> { });
            form.save();
            reader.type("Name", "Carla");
            server.complete(FormAnswer.done());
            assertTrue(dialog.isSaved());
            assertEquals(List.of("asked", "closed"), went);
            assertEquals("berta", name.getValue(), "discarded");
        });
    }

    @Test
    @DisplayName("the next new record, opened as one is saved, is a new one, by the handler and by the step")
    void nextNewRecord() {
        reader = new FormReader(form);
        Runnable next = () -> form.openNew(() -> number.setValue("2"));
        List<Supplier<FormAnswer>> answers = List.of(
                () -> {
                    next.run();
                    return FormAnswer.done("Berta is there.");
                },
                () -> FormAnswer.done("Berta is there.").withValues(next));
        for (Supplier<FormAnswer> answer : answers) {
            form.setOnSave(() -> CompletableFuture.completedFuture(answer.get()));
            form.openNew(() -> number.setValue("1"));
            reader.type("Name", "berta");
            form.save();
            assertEquals(" 2", name.getValue() + " " + number.getValue());
            assertTrue(form.isNewRecord());
            assertFalse(form.isChanged());
            assertEquals("Not saved yet", reader.status());
            assertEquals("Berta is there.", reader.notice());
            reader.type("Name", "carla");
            reader.discardButton().fire();
            assertEquals(" 2", name.getValue() + " " + number.getValue());
        }
    }

    @Test
    @DisplayName("who wanted to leave goes on, whatever record the application opened while it saved")
    void leaving() {
        reader = new FormReader(form);
        form.setLeaveQuestion(request -> Choice.SAVE);
        List<Supplier<FormAnswer>> answers = List.of(
                () -> {
                    openStored();
                    return FormAnswer.done();
                },
                () -> FormAnswer.done().withValues(this::openStored));
        for (Supplier<FormAnswer> answer : answers) {
            went.clear();
            form.setOnSave(() -> CompletableFuture.completedFuture(answer.get()));
            form.open(() -> { });
            reader.type("Name", "Berta ");
            form.leave(() -> went.add("next"));
            assertEquals(List.of("next"), went);
        }
    }

    @Test
    @DisplayName("what a step sets after the handler opened a record is saved in that one")
    void handlerAndStep() {
        reader = new FormReader(form);
        form.setOnSave(after(() -> form.openNew(() -> name.setValue("carla"))));
        form.openNew(() -> { });
        form.save();
        server.complete(FormAnswer.done().withValues(() -> number.setValue("2")));
        assertEquals("carla 2", name.getValue() + " " + number.getValue());
        assertFalse(form.isChanged());
        assertTrue(form.isNewRecord());
    }

    @Test
    @DisplayName("when the save fails all the same, the reader learns it in the record that shows")
    void failing() {
        reader = new FormReader(form);
        form.setOnSave(after(this::openStored));
        form.openNew(() -> { });
        form.save();
        server.complete(FormAnswer.failed("The server is full.").and(name, "is taken already"));
        assertEquals("Not saved: The server is full. [Name]", reader.notice());
        assertEquals(List.of("is taken already"), reader.messages("Name"));
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("an action may open a record too, such as a copy, and its answer shows")
    void action() {
        reader = new FormReader(form);
        FormAction copy = form.addAction("Copy", () -> {
            String copied = name.getValue();
            form.openNew(() -> name.setValue(copied));
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        openStored();
        copy.run();
        assertEquals("berta ", name.getValue() + " " + number.getValue());
        assertEquals("Copy: done", reader.notice());
        assertEquals("Not saved yet", reader.status());
    }

    @Test
    @DisplayName("a record opened once the handler is through and before its answer leaves that answer behind, as ever")
    void between() {
        reader = new FormReader(form);
        form.setOnSave(after(() -> { }));
        form.openNew(() -> name.setValue("berta"));
        form.save();
        form.openNew(() -> name.setValue("carla"));
        server.complete(FormAnswer.done("Berta is there."));
        assertEquals("", reader.notice());
        assertEquals("Not saved yet", reader.status());
    }
}
