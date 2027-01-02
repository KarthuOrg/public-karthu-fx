package org.karthu.fx.form;

import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Going on to another record, or closing the window, while something is changed: when the reader is asked, what each of
 * their answers does, and that nothing they typed is lost without them saying so. A stand-in for the question answers
 * in the reader's place.
 */
class FormLeaveTest {

    private final Form form = new Form();
    private final List<LeaveQuestion.Request> questions = new ArrayList<>();
    private final Deque<Choice> choices = new ArrayDeque<>();
    private final List<String> stored = new ArrayList<>();
    private final List<String> went = new ArrayList<>();
    private FormEntry<String> host;
    private FormEntry<String> user;
    private FormReader reader;
    private CompletableFuture<FormAnswer> server;
    private CompletableFuture<FormAnswer> tested;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = form.addSection("Server");
        host = section.add("Host", 6, new TextInput()).required();
        user = section.add("User", 6, new TextInput());
        form.addAction("Test", () -> {
            tested = new CompletableFuture<>();
            return tested;
        });
        form.setOnSave(() -> {
            stored.add(host.getValue() + " " + user.getValue());
            server = new CompletableFuture<>();
            return server;
        });
        form.setLeaveQuestion(request -> {
            questions.add(request);
            return choices.remove();
        });
        reader = new FormReader(form);
        form.open(() -> {
            host.setValue("one");
            user.setValue("anna");
        });
    }

    private void leave(Choice... chosen) {
        choices.addAll(Arrays.asList(chosen));
        form.leave(() -> went.add(host.getValue()));
    }

    // --- Whether to ask ------------------------------------------------------------------------------

    @Test
    @DisplayName("without a change the reader goes on at once, from a record, a new one and a form without any")
    void unchanged() {
        leave();
        assertEquals(List.of("one"), went);

        form.openNew(() -> host.setValue("usual"));
        leave();
        assertEquals(List.of("one", "usual"), went);

        Form empty = new Form();
        empty.leave(() -> went.add("empty"));
        assertEquals(List.of("one", "usual", "empty"), went);
        assertEquals(List.of(), questions);
        assertThrows(NullPointerException.class, () -> form.leave(null));
    }

    @Test
    @DisplayName("the question names the changed fields as the footer does, with the words of the footer's buttons")
    void question() {
        reader.type("User", "berta");
        reader.type("Host", "two");
        leave(Choice.KEEP_EDITING);
        LeaveQuestion.Request asked = questions.getFirst();
        assertEquals("Unsaved changes", asked.title());
        assertEquals("Save the changes?", asked.question());
        assertEquals(reader.status() + "\nDiscarded changes cannot be brought back.", asked.text());
        assertTrue(asked.text().startsWith("Changed: Host, User\n"), asked.text());
        assertEquals(List.of("Host", "User"), asked.changedFields(), "in the order of the form, not of the changes");
        assertEquals(List.of("Save", "Discard", "Keep editing"),
                List.of(asked.saveText(), asked.discardText(), asked.keepEditingText()));
        assertNull(asked.owner(), "the form is in no window");

        FormTexts texts = form.getTexts();
        texts.setLeaveTitleText("Nicht gespeichert");
        texts.setLeaveQuestionText("Änderungen speichern?");
        texts.setLeaveNoteText("");
        texts.setKeepEditingText("Weiter bearbeiten");
        texts.setSaveText("Anlegen");
        texts.setChangedText("Geändert: {0}");
        form.openNew(() -> { });
        reader.type("Host", "three");
        leave(Choice.KEEP_EDITING);
        asked = questions.getLast();
        assertEquals("Nicht gespeichert", asked.title());
        assertEquals("Änderungen speichern?", asked.question());
        assertEquals("Geändert: Host", asked.text());
        assertEquals(List.of("Host"), asked.changedFields());
        assertEquals("Weiter bearbeiten", asked.keepEditingText());
        assertEquals("Anlegen", asked.saveText());
    }

    // --- What the answers do -------------------------------------------------------------------------

    @Test
    @DisplayName("Keep editing does nothing, and the cursor is back in the field the reader came from")
    void keepEditing() {
        Button outside = new Button("Another record");
        ((StackPane) form.getParent()).getChildren().add(outside);
        reader.type("User", "berta");
        outside.requestFocus();
        leave(Choice.KEEP_EDITING);
        assertEquals(List.of(), went);
        assertEquals(List.of(), stored);
        assertEquals("berta", reader.text("User"));
        assertSame(reader.field("User"), reader.scene().getFocusOwner());

        outside.requestFocus();
        form.setLeaveQuestion(request -> null);
        leave();
        assertEquals(List.of(), went, "no answer is none to lose something by");
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("Keep editing leaves the cursor in the field the reader is in, as when they close the window")
    void keepEditingInTheField() {
        reader.field("User").requestFocus();
        form.open(() -> host.setValue("other"));
        reader.type("User", "berta");
        leave(Choice.KEEP_EDITING);
        assertSame(reader.field("User"), reader.scene().getFocusOwner());

        reader.saveButton().requestFocus();
        leave(Choice.KEEP_EDITING);
        assertSame(reader.field("User"), reader.scene().getFocusOwner(), "they came into it with the record before");
    }

    @Test
    @DisplayName("Discard brings the saved state back before the reader goes on")
    void discard() {
        reader.type("Host", "two");
        leave(Choice.DISCARD);
        assertEquals(List.of("one"), went);
        assertEquals(List.of(), stored);
        assertFalse(form.isChanged());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("Save saves, and the reader goes on once the server took the record")
    void save() throws InterruptedException {
        reader.type("Host", "two");
        leave(Choice.SAVE);
        assertEquals(List.of("two anna"), stored);
        assertEquals("Saving ...", reader.status());
        assertEquals(List.of(), went);
        answer(FormAnswer.done());
        assertEquals(List.of("two"), went);
        assertFalse(form.isChanged());
        assertEquals(1, questions.size());
    }

    @Test
    @DisplayName("Save with a field that is wrong stays and lists it, and a later Save leads nowhere else")
    void saveWithAnError() throws InterruptedException {
        reader.type("User", "berta");
        reader.type("Host", "");
        reader.field("User").requestFocus();
        leave(Choice.SAVE);
        assertEquals(List.of(), stored);
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        reader.type("Host", "two");
        form.save();
        answer(FormAnswer.done());
        assertEquals(List.of("two berta"), stored);
        assertEquals(List.of(), went);
    }

    @Test
    @DisplayName("Save that the server refuses stays and says why, with the cursor in the form")
    void saveRefused() throws InterruptedException {
        Button outside = new Button("Another record");
        ((StackPane) form.getParent()).getChildren().add(outside);
        reader.type("User", "berta");
        outside.requestFocus();
        leave(Choice.SAVE);
        answer(FormAnswer.failed("No server answers."));
        assertEquals(List.of(), went);
        assertEquals("Not saved: No server answers.", reader.notice());
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
        assertEquals(1, questions.size(), "the reader said what they want");

        form.save();
        answer(FormAnswer.done());
        assertEquals(List.of(), went, "they stayed");
    }

    @Test
    @DisplayName("what the reader types while Save runs is not lost either: they are asked about it")
    void typedMeanwhile() throws InterruptedException {
        reader.type("Host", "two");
        leave(Choice.SAVE);
        reader.type("User", "berta");
        choices.add(Choice.DISCARD);
        answer(FormAnswer.done());
        assertEquals(2, questions.size());
        assertTrue(questions.getLast().text().startsWith("Changed: User\n"));
        assertEquals(List.of("two"), went);
        assertEquals("anna", user.getValue());
    }

    @Test
    @DisplayName("an answer that is there at once takes the reader on at once")
    void answeredAtOnce() {
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        reader.type("Host", "two");
        leave(Choice.SAVE);
        assertEquals(List.of("two"), went);
    }

    @Test
    @DisplayName("a form that cannot save stays")
    void withoutHandler() {
        form.setOnSave(null);
        reader.type("Host", "two");
        leave(Choice.SAVE);
        assertEquals(List.of(), went);
        assertTrue(form.isChanged());
    }

    // --- While something else goes on ----------------------------------------------------------------

    @Test
    @DisplayName("while the form is being saved nobody is asked: the answer decides")
    void whileSaving() throws InterruptedException {
        reader.type("Host", "two");
        form.save();
        leave();
        assertEquals(List.of(), went);
        answer(FormAnswer.done());
        assertEquals(List.of("two"), went);
        assertEquals(List.of(), questions);

        reader.type("Host", "three");
        form.save();
        leave(Choice.KEEP_EDITING);
        assertEquals(List.of(), questions);
        answer(FormAnswer.failed("No server answers."));
        assertEquals(1, questions.size());
        assertEquals(List.of("two"), went);
        assertEquals("Not saved: No server answers.", reader.notice());
    }

    @Test
    @DisplayName("of several ways on while the form is being saved the last one counts")
    void changedTheirMind() throws InterruptedException {
        reader.type("Host", "two");
        form.save();
        form.leave(() -> went.add("first"));
        form.leave(() -> went.add("second"));
        answer(FormAnswer.done());
        assertEquals(List.of("second"), went);
    }

    @Test
    @DisplayName("while the question shows, another way on replaces nothing and asks nothing")
    void askedAlready() {
        reader.type("Host", "two");
        form.setLeaveQuestion(request -> {
            questions.add(request);
            form.leave(() -> went.add("another"));
            return Choice.DISCARD;
        });
        leave();
        assertEquals(1, questions.size());
        assertEquals(List.of("one"), went);
        reader.type("Host", "three");
        leave();
        assertEquals(2, questions.size(), "the next time it asks again");
    }

    @Test
    @DisplayName("another record opened meanwhile takes the way on with it, and its changes are not the question's")
    void anotherRecord() throws InterruptedException {
        reader.type("Host", "two");
        form.save();
        leave();
        form.open(() -> host.setValue("other"));
        answer(FormAnswer.done());
        assertEquals(List.of(), went);

        reader.type("Host", "two");
        form.setLeaveQuestion(request -> {
            form.open(() -> host.setValue("third"));
            reader.type("User", "berta");
            return Choice.DISCARD;
        });
        leave();
        assertEquals(List.of(), went);
        assertEquals("berta", user.getValue());
    }

    @Test
    @DisplayName("an action that runs holds nobody: the reader goes on, discards or saves")
    void whileAnActionRuns() throws InterruptedException {
        Button action = (Button) reader.node("form-action");
        action.fire();
        leave();
        assertEquals(List.of("one"), went);

        reader.type("Host", "two");
        leave(Choice.DISCARD);
        assertEquals(List.of("one", "one"), went);
        assertFalse(form.isChanged());

        action.fire();
        assertEquals("Test ...", reader.status());
        reader.type("Host", "two");
        leave(Choice.SAVE);
        assertEquals("Saving ...", reader.status());
        answer(FormAnswer.done());
        assertEquals(List.of("one", "one", "two"), went);
    }

    @Test
    @DisplayName("an action that answers while the question shows brings no second one, and the choice counts")
    void actionAnswersMeanwhile() {
        List<FormAnswer> answers = List.of(FormAnswer.done(), FormAnswer.failed("No server answers."));
        for (FormAnswer answer : answers) {
            ((Button) reader.node("form-action")).fire();
            reader.type("Host", "changed " + answers.indexOf(answer));
            questions.clear();
            form.setLeaveQuestion(request -> {
                questions.add(request);
                tested.complete(answer);
                return questions.size() == 1 ? Choice.SAVE : Choice.KEEP_EDITING;
            });
            leave();
            assertEquals(1, questions.size());
            assertEquals("Saving ...", reader.status());
            server.complete(FormAnswer.done());
        }
        assertEquals(List.of("changed 0", "changed 1"), went);
    }

    // --- Faults of the application -------------------------------------------------------------------

    @Test
    @DisplayName("a question that throws leaves the reader where they are, and the next one asks again")
    void questionThrows() throws InterruptedException {
        reader.type("Host", "two");
        form.setLeaveQuestion(request -> {
            throw new IllegalStateException("no dialog now");
        });
        assertThrows(IllegalStateException.class, this::leave);
        form.save();
        answer(FormAnswer.done());
        assertEquals(List.of(), went);

        reader.type("Host", "three");
        form.setLeaveQuestion(request -> {
            questions.add(request);
            return Choice.DISCARD;
        });
        leave();
        assertEquals(1, questions.size());
        assertEquals(List.of("two"), went);
    }

    @Test
    @DisplayName("what fails after an answer is not lost in the application's stage")
    void failsAfterTheAnswer() {
        List<Throwable> caught = new ArrayList<>();
        Thread thread = Thread.currentThread();
        Thread.UncaughtExceptionHandler before = thread.getUncaughtExceptionHandler();
        thread.setUncaughtExceptionHandler((where, failure) -> caught.add(failure));
        try {
            form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
            reader.type("Host", "two");
            choices.add(Choice.SAVE);
            form.leave(() -> {
                throw new IllegalStateException("the next record cannot be read");
            });
        } finally {
            thread.setUncaughtExceptionHandler(before);
        }
        assertEquals(List.of("the next record cannot be read"), caught.stream().map(Throwable::getMessage).toList());
    }

    @Test
    @DisplayName("the question is the standard one until the application has its own")
    void standard() {
        assertSame(LeaveQuestion.standard(), new Form().getLeaveQuestion());
    }

    /** Has the server answer, on a thread of its own, and waits until the form heard of it. */
    private void answer(FormAnswer answer) throws InterruptedException {
        CompletableFuture<FormAnswer> current = server;
        Thread thread = new Thread(() -> current.complete(answer));
        thread.start();
        thread.join();
        FormReader.awaitFxThread();
        reader.layOut();
    }
}
