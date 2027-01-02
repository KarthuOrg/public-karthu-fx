package org.karthu.fx.form;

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
}
