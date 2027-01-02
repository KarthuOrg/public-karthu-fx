package org.karthu.fx.form;

import javafx.application.Platform;
import javafx.scene.control.IndexRange;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the application sets while a record is being saved: it is what was stored, and no change of the reader's.
 */
class FormValuesWhileSavingTest {

    private final Form form = new Form();
    private final List<String> stored = new ArrayList<>();
    private FormEntry<String> host;
    private FormEntry<String> user;
    private FormReader reader;
    private CompletableFuture<FormAnswer> server;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = form.addSection("Server");
        host = section.add("Host", 6, new TextInput()).required();
        user = section.add("User", 6, new TextInput());
        form.setOnSave(() -> {
            host.setValue(host.getValue().strip());
            return ask();
        });
        ZoneId zone = ZoneId.systemDefault();
        form.setClock(Clock.fixed(LocalDateTime.parse("2026-12-24T14:02").atZone(zone).toInstant(), zone));
        reader = new FormReader(form);
        form.open(() -> {
            host.setValue("one");
            user.setValue("anna");
        });
    }

    private CompletableFuture<FormAnswer> ask() {
        stored.add(host.getValue() + " " + user.getValue());
        server = new CompletableFuture<>();
        return server;
    }

    /** Has the server answer on a thread of its own, and waits until the form has heard it. */
    private void answer(FormAnswer answer) throws InterruptedException {
        Thread thread = new Thread(() -> server.complete(answer));
        thread.start();
        thread.join();
        FormReader.awaitFxThread();
    }

    private TextInputControl text(FormEntry<String> entry) {
        return (TextInputControl) entry.getInput().getFocusTarget();
    }

    // --- What the handler sets -----------------------------------------------------------------------

    @Test
    @DisplayName("what the save handler sets is what it hands over, and is the saved state")
    void handler() throws InterruptedException {
        reader.type("Host", " two ");
        form.save();
        assertEquals(List.of("two anna"), stored);
        answer(FormAnswer.done());
        assertEquals("Saved 14:02", reader.status());
        assertFalse(form.isChanged());

        host.setValue("three");
        reader.discardButton().fire();
        assertEquals("two", host.getValue(), "what Discard brings back was stored");
    }

    @Test
    @DisplayName("so it is with an answer that is there at once")
    void handlerAtOnce() {
        form.setOnSave(() -> {
            host.setValue(host.getValue().strip());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        reader.type("Host", " two ");
        form.save();
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("what the reader types once the handler is through is a change as ever")
    void typedAfterTheHandler() throws InterruptedException {
        reader.type("Host", " two ");
        form.save();
        reader.type("Host", " two ");
        answer(FormAnswer.done());
        assertEquals("Changed: Host", reader.status());
    }

    @Test
    @DisplayName("a message stands at the field the handler set, and who waits for it is taken there")
    void handlerAndMessage() throws InterruptedException {
        reader.type("Host", " two ");
        form.save();
        answer(FormAnswer.failed(host, "is unknown"));
        assertEquals(List.of("is unknown"), reader.messages("Host"));
        assertEquals("Not saved: [Host]", reader.notice());
        assertSame(text(host), reader.scene().getFocusOwner());
        assertEquals("two", text(host).getSelectedText());
    }

    // --- What the answer brings along ----------------------------------------------------------------

    /** Saves what the reader typed into <i>User</i>, and has the server answer with values. */
    private void saveUser(String typed, Runnable values) throws InterruptedException {
        reader.type("User", typed);
        form.save();
        assertEquals("Saving ...", reader.status());
        answer(FormAnswer.done().withValues(values));
    }

    @Test
    @DisplayName("what an answer sets is the saved value: a number the server gave, a name in its spelling")
    void values() throws InterruptedException {
        FormEntry<String> number = form.addSection("Record").add("Number", 3, new TextInput());
        List<Boolean> onTheFormsThread = new ArrayList<>();
        form.openNew(() -> host.setValue("one"));
        saveUser("Anna ", () -> {
            onTheFormsThread.add(Platform.isFxApplicationThread());
            number.setValue("4711");
            user.setValue("anna");
            user.note("In the server's spelling.");
        });
        assertEquals(List.of(true), onTheFormsThread);
        assertEquals(List.of("In the server's spelling."), reader.messages("User"));
        assertEquals("4711", reader.text("Number"));
        assertEquals("Saved 14:02", reader.status());
        assertFalse(form.isChanged());
        assertFalse(form.isNewRecord());

        reader.type("Number", "0");
        reader.discardButton().fire();
        assertEquals("4711", number.getValue());
        assertEquals("anna", user.getValue());
    }

    @Test
    @DisplayName("a password emptied once it is stored is no change, and nobody is told that it is missing")
    void password() throws InterruptedException {
        PasswordInput input = new PasswordInput();
        FormEntry<String> password = form.addSection("Account").add("Password", 6, input).required()
                .warning(text -> text.length() < 8 ? "is short" : null);
        form.openNew(() -> host.setValue("one"));
        reader.typeAndLeave("Password", "1234");
        assertEquals(List.of("is short"), reader.messages("Password"));
        saveUser("berta", () -> password.setValue(""));
        assertEquals(List.of(), reader.messages("Password"));
        assertEquals("Saved 14:02", reader.status());

        reader.type("User", "carla");
        reader.tab();
        assertEquals(List.of(), reader.messages("Password"), "somebody else's field");
        form.save();
        assertEquals(List.of("is required"), reader.messages("Password"));
    }

    @Test
    @DisplayName("a field set at its input, in the answer's step, counts as typed no more than one set at its entry")
    void setAtTheInput() throws InterruptedException {
        TextInput input = new TextInput();
        FormEntry<String> mail = form.addSection("Account").add("Mail", 6, input)
                .error(text -> text.contains("@") ? null : "is no address");
        form.open(() -> {
            host.setValue("one");
            mail.setValue("anna@example.org");
        });
        saveUser("berta", () -> input.valueProperty().setValue("anna"));
        text(mail).requestFocus();
        reader.tab();
        assertEquals(List.of(), reader.messages("Mail"));
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("what the reader did wrong meanwhile still shows at a field the answer sets")
    void wrongMeanwhile() throws InterruptedException {
        FormEntry<String> mail = form.addSection("Account").add("Mail", 6, new TextInput())
                .error(text -> text.contains("@") ? null : "is no address");
        reader.type("Mail", "anna@example.org");
        form.save();
        reader.typeAndLeave("Mail", "anna");
        answer(FormAnswer.done().withValues(() -> mail.setValue("anna@example.com")));
        assertEquals(List.of("is no address"), reader.messages("Mail"));
        assertEquals("Changed: Mail", reader.status());
    }

    @Test
    @DisplayName("the reader who typed on keeps what they typed and their place in it, and it is a change of the "
            + "value the answer set")
    void typedMeanwhile() throws InterruptedException {
        reader.type("Host", "Two.Example.ORG");
        form.save();
        text(host).selectRange(0, 3);
        text(host).replaceSelection("Three");
        text(host).selectRange(2, 4);
        answer(FormAnswer.done().withValues(() -> host.setValue("two.example.org")));

        assertEquals("Three.Example.ORG", host.getValue());
        assertEquals("Changed: Host", reader.status());
        assertEquals(new IndexRange(2, 4), text(host).getSelection());
        reader.discardButton().fire();
        assertEquals("two.example.org", host.getValue());
    }

    @Test
    @DisplayName("the reader who typed just what the answer sets changed nothing")
    void typedTheSame() throws InterruptedException {
        reader.type("Host", "Two");
        form.save();
        reader.type("Host", "two");
        answer(FormAnswer.done().withValues(() -> host.setValue("two")));
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("the reader who waits in a field the answer sets stays where they were in its text")
    void caret() throws InterruptedException {
        reader.type("Host", "Two.Example.ORG");
        text(host).positionCaret(4);
        form.save();
        answer(FormAnswer.done().withValues(() -> host.setValue("two.example.org")));
        assertEquals(4, text(host).getCaretPosition());

        reader.type("Host", "Three");
        text(host).end();
        form.save();
        answer(FormAnswer.done().withValues(() -> host.setValue("three.example.org")));
        assertEquals("three.example.org".length(), text(host).getCaretPosition());
    }

    @Test
    @DisplayName("one field may follow another in the answer's step, and the reader's choice brings its own along")
    void followers() throws InterruptedException {
        ComboInput<String> choice = new ComboInput<>();
        choice.getItems().setAll("none", "TLS", "SSL");
        FormSection section = form.addSection("Security");
        FormEntry<String> security = section.add("Security", 3, choice);
        FormEntry<String> port = section.add("Port", 3, new TextInput());
        choice.valueProperty().addListener((observable, before, now) ->
                port.setValue("SSL".equals(now) ? "465" : "TLS".equals(now) ? "587" : "25"));
        form.open(() -> {
            host.setValue("one");
            security.setValue("none");
        });
        saveUser("berta", () -> security.setValue("TLS"));
        assertFalse(form.isChanged());
        assertEquals("587", port.getValue());

        reader.type("User", "carla");
        form.save();
        security.setValue("SSL");
        answer(FormAnswer.done().withValues(() -> security.setValue("none")));
        assertEquals("SSL 465", security.getValue() + " " + port.getValue());
        assertEquals("Changed: Security, Port", reader.status());
        reader.discardButton().fire();
        assertEquals("none 25", security.getValue() + " " + port.getValue());
    }

    @Test
    @DisplayName("a step may set a field that only then shows, and one that hides")
    void hidden() throws InterruptedException {
        FormEntry<String> number = form.addSection("Record").add("Number", 3, new TextInput())
                .showWhen(() -> !form.isNewRecord());
        FormEntry<String> secret = form.addSection("Once").add("Secret", 3, new TextInput())
                .showWhen(form::isNewRecord);
        form.openNew(() -> host.setValue("one"));
        secret.setValue("1234");
        saveUser("berta", () -> {
            number.setValue("4711");
            secret.setValue("");
        });
        assertEquals("Saved 14:02", reader.status());
        assertEquals(List.of("Host", "User", "Number"), reader.shownLabels());
        reader.type("Number", "0");
        reader.discardButton().fire();
        assertEquals("4711", number.getValue());
    }

    @Test
    @DisplayName("a step that throws takes nothing from the answer: the record is saved, with what it set so far")
    void throwing() throws InterruptedException {
        saveUser("berta", () -> {
            host.setValue("ONE");
            throw new IllegalStateException("no number");
        });
        assertEquals("Saved 14:02", reader.status());
        assertEquals("ONE", host.getValue());
        reader.type("User", "carla");
        form.save();
        assertEquals("ONE carla", stored.getLast(), "the form goes on");
    }

    @Test
    @DisplayName("an answer that comes too late sets nothing in the record shown by then")
    void tooLate() throws InterruptedException {
        reader.type("User", "berta");
        form.save();
        form.open(() -> host.setValue("other"));
        answer(FormAnswer.done().withValues(() -> host.setValue("one")));
        assertEquals("other", host.getValue());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("what an action's answer sets is saved too, and what else the reader changed stays a change")
    void action() throws InterruptedException {
        FormEntry<String> key = form.addSection("Access").add("Key", 6, new TextInput())
                .error(text -> text.length() < 4 ? "is short" : null);
        FormAction renew = form.addAction("Renew the key", this::ask);
        form.openNew(() -> host.setValue("one"));
        reader.type("User", "berta");
        renew.run();
        answer(FormAnswer.done().withValues(() -> key.setValue("ab")));
        assertEquals("Renew the key: done", reader.notice());
        assertEquals("ab", reader.text("Key"));
        assertEquals(List.of(), reader.messages("Key"));
        assertEquals("Not saved yet", reader.status(), "an action stores no record");
        assertTrue(form.isChanged());

        reader.discardButton().fire();
        assertEquals("ab", key.getValue());
        assertEquals("", user.getValue());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("the reader asked about what a field held before, not about what an action's answer set in it")
    void notAskedFor() throws InterruptedException {
        form.getVariables().add(new FormVariable("new.user", FormVariableType.TEXT, "berta"));
        user.required().bindable();
        FormAction fetch = form.addAction("Fetch the user", this::ask);
        fetch.run();
        answer(FormAnswer.done().withValues(() -> {
            user.setValue("");
            user.setVariable("new.user");
        }));
        reader.removeVariable("User");
        assertEquals(List.of(), reader.messages("User"));
        reader.saveButton().requestFocus();
        assertEquals(List.of("is required"), reader.messages("User"));
    }

    @Test
    @DisplayName("what an action's answer sets in a form without a footer applies neither then nor later")
    void actionWithoutFooter() throws InterruptedException {
        List<String> applied = new ArrayList<>();
        FormSection section = form.addSection("Access");
        FormEntry<String> kind = section.add("Kind", 3, new TextInput());
        FormEntry<String> key = section.add("Key", 3, new TextInput()).showWhen(() -> kind.getValue().equals("key"));
        FormAction renew = form.addAction("Renew the key", this::ask);
        form.setFooterVisible(false);
        form.setOnApplied(entry -> applied.add(entry.getLabel() + " " + entry.getValue()));
        form.open(() -> host.setValue("one"));
        renew.run();
        answer(FormAnswer.done().withValues(() -> {
            kind.setValue("key");
            key.setValue("4711");
        }));
        assertEquals("4711", reader.text("Key"));
        reader.typeAndLeave("User", "berta");
        assertEquals(List.of("User berta"), applied);

        applied.clear();
        renew.run();
        answer(FormAnswer.done().withValues(() -> kind.setValue("none")));
        assertEquals(List.of("Key "), applied, "a field that hides by it does, as by any change");
    }

    @Test
    @DisplayName("the steps of an answer run in their order, and only an answer that it is done has any")
    void answers() throws InterruptedException {
        FormAnswer one = FormAnswer.done("The record has a number.").withValues(() -> user.setValue("anna"));
        reader.type("User", "berta");
        form.save();
        answer(one.withValues(() -> host.setValue(host.getValue() + " of " + user.getValue())));
        assertEquals("one of anna", host.getValue());
        assertEquals("The record has a number.", reader.notice());

        reader.type("User", "berta");
        form.save();
        answer(one);
        assertEquals("one of anna", host.getValue(), "an answer stays as it was made");

        assertThrows(IllegalStateException.class, () -> FormAnswer.cancelled().withValues(() -> { }));
        assertThrows(IllegalStateException.class, () -> FormAnswer.failed("No.").withValues(() -> { }));
        assertThrows(NullPointerException.class, () -> FormAnswer.done().withValues(null));
    }
}
