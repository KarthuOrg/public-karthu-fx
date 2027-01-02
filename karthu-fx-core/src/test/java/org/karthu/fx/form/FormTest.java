package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.ThemeManager;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A form from the record an application opens in it to the one it saves, through its public API and as its reader has
 * it, without a window: what counts as changed, what the footer says, what <i>Save</i> hands over and what
 * <i>Discard</i> brings back.
 */
class FormTest {

    private Form form;
    private FormEntry<String> host;
    private FormEntry<BigDecimal> port;
    private FormReader reader;
    /** What the application got to save, in order. */
    private final List<String> stored = new ArrayList<>();
    /** The answer to the last save, which the test gives. */
    private CompletableFuture<FormAnswer> answer;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        form = new Form();
        FormSection server = form.addSection("Server");
        host = server.add("Host", 4, new TextInput());
        port = server.add("Port", 2, new NumberInput());
        form.setOnSave(() -> {
            stored.add(host.getValue() + ":" + port.getValue());
            answer = new CompletableFuture<>();
            return answer;
        });
        form.setClock(at("2026-12-24T14:02"));
        reader = new FormReader(form);
    }

    @Test
    @DisplayName("a record is opened, changed and saved, and the next change is taken back")
    void openChangeSaveDiscard() {
        form.open(() -> {
            host.setValue("smtp.example.org");
            port.setValue(new BigDecimal(587));
        });
        assertEquals("smtp.example.org", reader.text("Host"));
        assertEquals("587", reader.text("Port"));
        assertEquals("No changes", reader.status());
        assertFalse(form.isChanged());

        reader.type("Port", "465");
        assertEquals("Changed: Port", reader.status());
        assertTrue(form.isChanged());

        reader.saveButton().fire();
        assertEquals(List.of("smtp.example.org:465"), stored);
        answer.complete(FormAnswer.done());
        assertEquals("Saved 14:02", reader.status());
        assertFalse(form.isChanged());

        reader.type("Host", "elsewhere");
        reader.discardButton().fire();
        assertEquals("smtp.example.org", reader.text("Host"));
        assertEquals("465", reader.text("Port"));
        assertFalse(form.isChanged());
    }

    // --- Records -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a record opened after another starts from the fields' initial values, and nothing counts as changed")
    void openStartsFromTheInitialValues() {
        TextInput note = new TextInput();
        note.setValue("as usual");
        SwitchInput active = new SwitchInput();
        active.setValue(true);
        FormSection more = form.addSection("More");
        FormEntry<String> noteEntry = more.add("Note", 6, note);
        FormEntry<Boolean> activeEntry = more.add("Active", 6, active);
        form.open(() -> {
            host.setValue("one");
            noteEntry.setValue("other");
            activeEntry.setValue(false);
        });
        reader.type("Port", "1");

        form.open(() -> port.setValue(BigDecimal.TWO));

        assertEquals("", host.getValue());
        assertEquals("2", reader.text("Port"));
        assertEquals("as usual", noteEntry.getValue());
        assertTrue(activeEntry.getValue());
        assertFalse(form.isChanged());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("the changed fields are named in the form's order, and a value typed back is no change")
    void changedFields() {
        form.open(() -> host.setValue("one"));
        List<Boolean> heard = new ArrayList<>();
        form.changedProperty().addListener((observable, before, changed) -> heard.add(changed));

        reader.type("Port", "1");
        reader.type("Host", "two");
        assertEquals("Changed: Host, Port", reader.status());
        reader.type("Port", "");
        assertEquals("Changed: Host", reader.status());
        reader.type("Host", "one");
        assertEquals("No changes", reader.status());

        assertEquals(List.of(true, false), heard);
    }

    @Test
    @DisplayName("nothing and the empty text are the same")
    void nothingIsTheEmptyText() {
        TextInput note = new TextInput();
        form.addSection("More").add("Note", 6, note);
        note.setValue(null);
        form.open(() -> { });

        note.setValue("");
        assertFalse(form.isChanged());
        note.setValue(null);
        assertFalse(form.isChanged());
        note.setValue(" ");
        assertTrue(form.isChanged(), "a space is a text");
    }

    @Test
    @DisplayName("a new record is not saved yet, changed or not, can be saved as it is, and is a stored one afterwards")
    void newRecord() {
        form.openNew(() -> port.setValue(BigDecimal.TEN));
        assertEquals("Not saved yet", reader.status());
        assertFalse(form.isChanged());
        assertFalse(reader.saveButton().isDisabled());
        assertTrue(reader.discardButton().isDisabled());

        reader.type("Host", "one");
        assertEquals("Not saved yet", reader.status());
        assertFalse(reader.discardButton().isDisabled());
        reader.discardButton().fire();
        assertEquals("", host.getValue());

        form.save();
        answer.complete(FormAnswer.done());
        assertEquals(List.of(":10"), stored);
        assertEquals("Saved 14:02", reader.status());
        assertTrue(reader.saveButton().isDisabled());
    }

    @Test
    @DisplayName("the form tells whether its record is a new one, as its functions ask for it: a password is required "
            + "until the user is stored")
    void isNewRecord() {
        assertFalse(form.isNewRecord(), "there is none yet");
        FormEntry<String> password = form.addSection("Sign-in").add("Password", 3, new TextInput())
                .requiredWhen(form::isNewRecord);
        List<Boolean> heard = new ArrayList<>();
        form.newRecordProperty().addListener((observable, before, isNew) -> heard.add(isNew));
        List<Boolean> whileFilled = new ArrayList<>();

        form.openNew(() -> whileFilled.add(form.isNewRecord()));
        assertTrue(form.isNewRecord());
        assertTrue(reader.row("Password").isRequired());
        form.open(() -> whileFilled.add(form.isNewRecord()));
        assertFalse(form.isNewRecord());
        assertFalse(reader.row("Password").isRequired());
        assertEquals(List.of(true, false), whileFilled);

        form.openNew(() -> password.setValue("sample-1"));
        CompletableFuture<FormAnswer> refused = new CompletableFuture<>();
        form.setOnSave(() -> refused);
        form.save();
        refused.complete(FormAnswer.failed("No server answers."));
        assertTrue(form.isNewRecord(), "nothing was stored");
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        form.save();
        assertFalse(form.isNewRecord());
        assertFalse(reader.row("Password").isRequired(), "asked again without a change of any field");
        assertEquals(List.of(true, false, true, false), heard);
    }

    @Test
    @DisplayName("before a record is opened, the fields stand at their initial values and Discard goes back to them")
    void withoutARecord() {
        assertEquals("No changes", reader.status());
        reader.type("Host", "one");
        reader.discardButton().fire();
        assertEquals("", host.getValue());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("Discard brings back all fields, also where one follows another")
    void discardWithAFieldThatFollows() {
        ComboInput<String> kind = new ComboInput<>();
        kind.getItems().setAll("plain", "secure");
        FormEntry<String> kindEntry = form.addSection("More").add("Kind", 3, kind);
        kind.valueProperty().addListener((observable, before, chosen) ->
                port.setValue(new BigDecimal("secure".equals(chosen) ? 465 : 25)));
        form.open(() -> {
            kindEntry.setValue("plain");
            port.setValue(new BigDecimal(2525));
        });
        assertFalse(form.isChanged());

        kind.setValue("secure");
        assertEquals("Changed: Port, Kind", reader.status());
        reader.discardButton().fire();

        assertEquals("plain", kindEntry.getValue());
        assertEquals("2525", reader.text("Port"));
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("a function that fails half way leaves the form as before any record was opened, and no half of one")
    void openThatFails() {
        form.open(() -> {
            host.setValue("zero");
            port.setValue(BigDecimal.TEN);
        });
        for (boolean stored : List.of(true, false)) {
            Runnable fill = () -> {
                host.setValue("one");
                throw new IllegalStateException("no port");
            };
            assertEquals("no port", assertThrows(IllegalStateException.class, () -> {
                if (stored) {
                    form.open(fill);
                } else {
                    form.openNew(fill);
                }
            }).getMessage());

            assertEquals("", host.getValue());
            assertNull(port.getValue());
            assertFalse(form.isChanged());
            assertFalse(form.isNewRecord());
            assertEquals("No changes", reader.status());
            assertTrue(reader.saveButton().isDisabled());
            form.save();
            assertEquals(List.of(), this.stored);

            reader.type("Host", "two");
            assertEquals("Changed: Host", reader.status());
            reader.discardButton().fire();
            assertEquals("", host.getValue());
        }

        form.open(() -> host.setValue("three"));
        assertEquals("three", host.getValue());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("a record opens with a function")
    void openWithoutAFunction() {
        assertThrows(NullPointerException.class, () -> form.open(null));
        assertThrows(NullPointerException.class, () -> form.openNew(null));
    }

    // --- Saving --------------------------------------------------------------------------------------

    @Test
    @DisplayName("while the application is asked, a progress sign shows and the buttons do nothing but are not grey")
    void whileAsked() {
        form.open(() -> host.setValue("one"));
        assertFalse(reader.node("form-progress").isVisible());
        reader.type("Host", "two");
        reader.saveButton().requestFocus();
        reader.saveButton().fire();

        assertTrue(reader.node("form-progress").isVisible());
        assertEquals("Saving ...", reader.status());
        assertFalse(reader.saveButton().isDisabled());
        assertFalse(reader.discardButton().isDisabled());
        assertSame(reader.saveButton(), reader.scene().getFocusOwner());

        reader.saveButton().fire();
        form.save();
        reader.discardButton().fire();
        assertEquals(1, stored.size(), "asked once");
        assertEquals("two", host.getValue());

        answer.complete(FormAnswer.done());
        assertFalse(reader.node("form-progress").isVisible());
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("what was typed while the application was asked counts as changed afterwards, and Discard goes back "
            + "to what was saved")
    void changedWhileAsked() {
        form.open(() -> host.setValue("one"));
        reader.type("Host", "two");
        form.save();
        reader.type("Host", "three");
        answer.complete(FormAnswer.done());

        assertEquals("Changed: Host", reader.status());
        reader.discardButton().fire();
        assertEquals("two", host.getValue());
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("the answer may come from another thread")
    void answerFromAnotherThread() throws InterruptedException {
        form.open(() -> host.setValue("one"));
        reader.type("Host", "two");
        form.save();

        Thread server = new Thread(() -> answer.complete(FormAnswer.done()));
        server.start();
        server.join();
        FormReader.awaitFxThread();

        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("an answer that is there at once counts too")
    void answerAtOnce() {
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        form.openNew(() -> { });
        form.save();
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("an answer that arrives after another record was opened changes nothing")
    void answerAfterAnotherRecord() {
        form.open(() -> host.setValue("one"));
        reader.type("Host", "two");
        form.save();
        CompletableFuture<FormAnswer> late = answer;
        form.open(() -> host.setValue("other"));
        assertFalse(reader.node("form-progress").isVisible());

        late.complete(FormAnswer.done());
        assertEquals("No changes", reader.status());
        reader.type("Host", "another");
        reader.discardButton().fire();
        assertEquals("other", host.getValue());

        reader.type("Host", "another");
        form.save();
        assertEquals(List.of("two:null", "another:null"), stored);
    }

    @Test
    @DisplayName("a handler that throws, gives nothing or fails leaves the changes as they are, to be saved again")
    void noAnswer() {
        form.open(() -> host.setValue("one"));
        reader.type("Host", "two");
        List<Supplier<CompletionStage<FormAnswer>>> broken = List.of(
                () -> {
                    throw new IllegalStateException("no connection");
                },
                () -> null,
                () -> CompletableFuture.failedFuture(new IllegalStateException("no connection")),
                () -> CompletableFuture.completedFuture(null));
        for (Supplier<CompletionStage<FormAnswer>> handler : broken) {
            form.setOnSave(handler);
            form.save();
            assertEquals("Changed: Host", reader.status());
            assertFalse(reader.node("form-progress").isVisible());
            assertFalse(reader.saveButton().isDisabled());
        }
    }

    @Test
    @DisplayName("nothing is asked while nothing changed in a stored record, nor without a handler")
    void nothingToSave() {
        form.open(() -> host.setValue("one"));
        form.save();
        assertEquals(List.of(), stored);

        form.setOnSave(null);
        reader.type("Host", "two");
        form.save();
        assertEquals("Changed: Host", reader.status());
    }

    @Test
    @DisplayName("the focus of the form is the field the reader was in last, or the first one of another record")
    void focusOfTheForm() {
        Button outside = new Button("New");
        ((Pane) form.getParent()).getChildren().add(outside);
        outside.requestFocus();
        form.requestFocus();
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        reader.field("Port").requestFocus();
        outside.requestFocus();
        form.requestFocus();
        assertSame(reader.field("Port"), reader.scene().getFocusOwner());

        outside.requestFocus();
        form.openNew(() -> { });
        assertSame(outside, reader.scene().getFocusOwner(), "opening alone leaves the focus where it is");
        form.requestFocus();
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        reader.field("Port").requestFocus();
        form.openNew(() -> { });
        form.requestFocus();
        assertSame(reader.field("Host"), reader.scene().getFocusOwner(), "a new record begins at its beginning");
    }

    @Test
    @DisplayName("the focus of the form is there from the start, before the window that gets it is shown")
    void focusBeforeTheFirstLayout() {
        Form fresh = new Form();
        fresh.requestFocus();
        FormEntry<String> first = fresh.addSection("Server").add("Host", 6, new TextInput());
        fresh.requestFocus();
        Scene scene = new Scene(new Pane(fresh));
        ThemeManager.apply(scene);
        fresh.requestFocus();
        assertSame(first.getInput().getFocusTarget(), scene.getFocusOwner());
    }

    @Test
    @DisplayName("the focus of the form goes past fields nobody can reach, and nowhere where there is none")
    void focusOfAFormThatHidesFields() {
        Form empty = new Form();
        FormReader emptyReader = new FormReader(empty);
        Node before = emptyReader.scene().getFocusOwner();
        empty.requestFocus();
        assertSame(before, emptyReader.scene().getFocusOwner());

        Form other = new Form();
        FormSection folded = other.addSection("Folded").foldable(() -> "");
        folded.add("First", 6, new TextInput());
        folded.setFolded(true);
        FormSection open = other.addSection("Open");
        open.add("Second", 6, new TextInput()).showWhen(() -> false);
        open.add("Third", 6, new TextInput());
        FormReader otherReader = new FormReader(other);
        other.requestFocus();
        assertSame(otherReader.field("Third"), otherReader.scene().getFocusOwner());
        folded.setFolded(false);
        otherReader.field("First").requestFocus();
        other.getParent().requestFocus();
        folded.setFolded(true);
        other.requestFocus();
        assertSame(otherReader.field("Third"), otherReader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("the button that turns grey gives the focus back to the field the reader came from")
    void focusAfterTheButton() {
        form.open(() -> host.setValue("one"));
        reader.type("Port", "1");
        reader.saveButton().requestFocus();
        reader.saveButton().fire();
        answer.complete(FormAnswer.done());
        assertSame(reader.field("Port"), reader.scene().getFocusOwner());

        reader.type("Host", "two");
        reader.discardButton().requestFocus();
        reader.discardButton().fire();
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());
    }

    // --- Support -------------------------------------------------------------------------------------

    private static Clock at(String time) {
        ZoneId zone = ZoneId.systemDefault();
        Instant instant = LocalDateTime.parse(time).atZone(zone).toInstant();
        return Clock.fixed(instant, zone);
    }
}
