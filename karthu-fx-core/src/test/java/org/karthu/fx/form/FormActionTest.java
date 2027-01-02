package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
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
 * The buttons an application adds beside <i>Save</i>, such as <i>Send a test mail</i>: what they ask for before they
 * run, what the reader sees of their answer, and that they leave the record as it is.
 */
class FormActionTest {

    private final Form form = new Form();
    private final List<String> asked = new ArrayList<>();
    private FormEntry<String> host;
    private FormEntry<String> to;
    private FormAction action;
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
        to = section.add("To", 6, new TextInput()).required();
        action = form.addAction("Send a test mail", () -> ask("mail"));
        form.setOnSave(() -> ask("save"));
        ZoneId zone = ZoneId.systemDefault();
        form.setClock(Clock.fixed(LocalDateTime.parse("2026-12-24T14:02").atZone(zone).toInstant(), zone));
        reader = new FormReader(form);
        form.open(() -> {
            host.setValue("one");
            to.setValue("anna");
        });
    }

    private CompletableFuture<FormAnswer> ask(String what) {
        asked.add(what + " " + host.getValue() + " " + to.getValue());
        server = new CompletableFuture<>();
        return server;
    }

    private Button button() {
        return (Button) reader.node("form-action");
    }

    @Test
    @DisplayName("an action runs with what stands in the fields, and its answer leaves the changes as they are")
    void runs() throws InterruptedException {
        reader.type("Host", "two");
        button().fire();
        assertEquals(List.of("mail two anna"), asked);
        answer(FormAnswer.done("The mail is on its way."));
        assertEquals("The mail is on its way.", reader.notice());
        assertTrue(FormTestSupport.hasPseudoClass(reader.node("form-notice-box"), "success"));
        assertEquals("Changed: Host", reader.status());
        reader.discardButton().fire();
        assertEquals("one", host.getValue());
    }

    @Test
    @DisplayName("an action that says nothing itself is done by its name, and runs without a change too")
    void doneWithoutWords() throws InterruptedException {
        button().fire();
        answer(FormAnswer.done());
        assertEquals("Send a test mail: done", reader.notice());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("with an error in a field it asks nobody, lists the fields and goes to the first, as Save does")
    void checksFirst() {
        host.setValue("");
        to.setValue("");
        button().fire();
        assertEquals(List.of(), asked);
        assertEquals("Fix this first, then press \"Send a test mail\" again: [Host] [To]", reader.notice());
        assertEquals(List.of("is required"), reader.messages("To"));
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        reader.type("Host", "two");
        reader.type("To", "berta");
        assertEquals("All of it is right now: \u2713Host \u2713To", reader.notice());
        button().fire();
        assertEquals(List.of("mail two berta"), asked);
        assertEquals("", reader.notice());
    }

    @Test
    @DisplayName("while it runs the status names it, the progress shows, and no button does anything or turns grey")
    void whileItRuns() throws InterruptedException {
        reader.type("Host", "two");
        button().requestFocus();
        button().fire();
        assertEquals("Send a test mail ...", reader.status());
        assertTrue(reader.node("form-progress").isVisible());
        assertEquals("Send a test mail ...", reader.node("form-progress").getAccessibleText());
        for (Button each : List.of(button(), reader.saveButton(), reader.discardButton())) {
            assertFalse(each.isDisabled());
            each.fire();
        }
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        action.run();
        assertEquals(List.of("mail two anna"), asked);
        assertEquals("two", host.getValue());

        button().requestFocus();
        reader.type("To", "berta");
        button().requestFocus();
        answer(FormAnswer.done());
        assertSame(button(), reader.scene().getFocusOwner());
        assertEquals("Changed: Host, To", reader.status());
        assertFalse(reader.node("form-progress").isVisible());
    }

    @Test
    @DisplayName("an action does nothing while the form is being saved")
    void whileSaving() {
        reader.type("Host", "two");
        form.save();
        button().fire();
        assertEquals(List.of("save two anna"), asked);
        assertEquals("Saving ...", reader.status());
    }

    @Test
    @DisplayName("a failed action says so by its name, as a whole, at a field, or without a reason")
    void fails() throws InterruptedException {
        button().fire();
        answer(FormAnswer.failed("No server answers."));
        assertEquals("Send a test mail failed: No server answers.", reader.notice());
        button().fire();
        answer(FormAnswer.failed(host, "is unknown"));
        assertEquals("Send a test mail failed: [Host]", reader.notice());
        assertEquals(List.of("is unknown"), reader.messages("Host"));
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());

        button().fire();
        answer(null);
        assertEquals("Send a test mail failed: Something went wrong. Please try again.", reader.notice());
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("an answer that comes after another record was opened says nothing")
    void afterAnotherRecord() throws InterruptedException {
        button().fire();
        form.open(() -> host.setValue("other"));
        answer(FormAnswer.done("The mail is on its way."));
        assertEquals("", reader.notice());
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("run() does what the button does, and a new text shows at the button and in what the form says")
    void byTheApplication() throws InterruptedException {
        assertEquals("Send a test mail", action.getText());
        action.setText("Testmail senden");
        assertEquals("Testmail senden", button().getText());
        action.run();
        answer(FormAnswer.done());
        assertEquals("Testmail senden: done", reader.notice());

        FormTexts texts = form.getTexts();
        texts.setActionDoneText("{0}: erledigt");
        assertEquals("Testmail senden: erledigt", reader.notice());
        texts.setActionFailedText("{0} ging schief:");
        texts.setActionCheckText("Erst das hier:");
        action.run();
        assertEquals("Testmail senden ...", reader.node("form-progress").getAccessibleText());
        texts.setActionRunningText("{0} läuft ...");
        assertEquals("Testmail senden läuft ...", reader.status());
        assertEquals("Testmail senden läuft ...", reader.node("form-progress").getAccessibleText());
        answer(FormAnswer.failed("Nein."));
        assertEquals("Testmail senden ging schief: Nein.", reader.notice());
        host.setValue("");
        action.run();
        assertEquals("Erst das hier: [Host]", reader.notice());
    }

    @Test
    @DisplayName("an action needs a text and a handler")
    void refused() {
        assertThrows(NullPointerException.class, () -> form.addAction(null, () -> ask("mail")));
        assertThrows(NullPointerException.class, () -> form.addAction("Test", null));
        assertEquals(1, reader.nodes("form-action").size());
    }

    // --- Places --------------------------------------------------------------------------------------

    @Test
    @DisplayName("the actions stand at the left of the footer in their order, and come before Discard and Save by Tab")
    void places() {
        reader.type("Host", "two");
        form.addAction("Show the log", () -> ask("log"));
        reader.layOut();
        List<Node> line = new ArrayList<>(reader.nodes("form-action"));
        assertEquals(List.of("Send a test mail", "Show the log"),
                line.stream().map(node -> ((Button) node).getText()).toList());
        line.addAll(List.of(reader.node("form-legend"), reader.node("form-progress"), reader.node("form-status"),
                reader.discardButton(), reader.saveButton()));
        for (int i = 1; i < line.size(); i++) {
            assertTrue(line.get(i - 1).getBoundsInParent().getMaxX() < line.get(i).getBoundsInParent().getMinX(),
                    "number " + i);
        }
        assertEquals(16, line.getFirst().getBoundsInParent().getMinX());
        line.getFirst().requestFocus();
        for (Node next : List.of(line.get(1), reader.discardButton(), reader.saveButton())) {
            reader.tab();
            assertSame(next, reader.scene().getFocusOwner());
        }
    }

    @Test
    @DisplayName("where it is narrow the legend goes first, then the actions take a line of their own above the rest")
    void narrow() {
        double oneLine = footerHeight();
        Node status = reader.node("form-status");
        reader.type("Host", "two");
        reader.type("To", "berta");
        assertTrue(reader.node("form-legend").isVisible());
        reader.resize(520);
        assertFalse(reader.node("form-legend").isVisible());
        assertEquals(oneLine, footerHeight());

        reader.resize(400);
        assertTrue(button().getBoundsInParent().getMaxY() <= reader.saveButton().getBoundsInParent().getMinY());
        assertTrue(footerHeight() > oneLine + 20);
        assertTrue(status.getBoundsInParent().getWidth() > 60, "the status can be read");
        assertEquals(400 - 16, reader.saveButton().getBoundsInParent().getMaxX());
        assertTrue(reader.node("form-footer").getBoundsInParent().getMaxY() <= 700);

        reader.resize(860);
        assertEquals(oneLine, footerHeight());
    }

    @Test
    @DisplayName("at no width does the footer get higher or lower by what the status says")
    void heightByTheWidthAlone() {
        for (int width = 420; width <= 560; width += 10) {
            reader.resize(width);
            reader.discardButton().fire();
            reader.layOut();
            double unchanged = footerHeight();
            reader.type("Host", "two");
            reader.type("To", "berta");
            reader.layOut();
            assertEquals(unchanged, footerHeight(), "at " + width);
        }
    }

    private double footerHeight() {
        return reader.node("form-footer").getBoundsInParent().getHeight();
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
