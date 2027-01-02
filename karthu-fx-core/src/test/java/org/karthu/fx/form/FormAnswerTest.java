package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the reader sees of the application's answer to <i>Save</i>: that it is done, what it says about the whole
 * record above the buttons, and what it says about a field at that field. The answers come from a thread of the test's
 * own, as a server's do.
 */
class FormAnswerTest {

    private final Form form = new Form();
    private final List<String> stored = new ArrayList<>();
    private FormEntry<String> host;
    private FormEntry<String> user;
    private FormEntry<String> password;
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
        user = section.add("User", 3, new TextInput());
        password = section.add("Password", 3, new PasswordInput())
                .showWhen(() -> !user.getValue().isEmpty());
        form.setOnSave(() -> {
            stored.add(host.getValue() + " " + user.getValue() + " " + password.getValue());
            server = new CompletableFuture<>();
            return server;
        });
        ZoneId zone = ZoneId.systemDefault();
        form.setClock(Clock.fixed(LocalDateTime.parse("2026-12-24T14:02").atZone(zone).toInstant(), zone));
        reader = new FormReader(form);
        form.open(() -> {
            host.setValue("one");
            user.setValue("anna");
            password.setValue("1234");
        });
    }

    @Test
    @DisplayName("a handler that throws, an error too, gives nothing or fails says so, and can be asked again")
    void unexpected() {
        reader.type("Host", "two");
        List<Supplier<CompletionStage<FormAnswer>>> broken = List.of(
                () -> {
                    throw new IllegalStateException("no connection");
                },
                () -> {
                    throw new NoClassDefFoundError("a driver");
                },
                () -> null,
                () -> CompletableFuture.failedFuture(new IllegalStateException("no connection")),
                () -> CompletableFuture.completedFuture(null));
        for (Supplier<CompletionStage<FormAnswer>> handler : broken) {
            form.setOnSave(handler);
            form.save();
            assertEquals("Not saved: Something went wrong. Please try again.", reader.notice());
            assertEquals("Changed: Host", reader.status());
            assertFalse(reader.node("form-progress").isVisible());
        }
    }

    @Test
    @DisplayName("an answer takes more about the whole, each on a line of its own, beside the messages for fields")
    void moreAboutTheWhole() throws InterruptedException {
        FormAnswer first = FormAnswer.failed(user, "is taken already");
        FormAnswer both = first.and("quota: is used up").and(host, "is unknown").and("The line is slow.");
        save("User", "berta");
        answer(both);
        assertEquals("Not saved: quota: is used up\nThe line is slow. [Host] [User]", reader.notice());
        assertEquals(List.of("is taken already"), reader.messages("User"));
        assertEquals(List.of("is unknown"), reader.messages("Host"));

        form.save();
        answer(FormAnswer.failed("The account was not created.").and("The line is slow."));
        assertEquals("Not saved: The account was not created.\nThe line is slow.", reader.notice());

        form.save();
        answer(first);
        assertEquals("Not saved: [User]", reader.notice(), "an answer stays as it was made");

        assertThrows(IllegalStateException.class, () -> FormAnswer.done().and("The line is slow."));
        assertThrows(IllegalStateException.class, () -> FormAnswer.cancelled().and("The line is slow."));
    }

    @Test
    @DisplayName("a stage with a limit ends the wait for a server that never answers, and who wanted to leave stays")
    void limit() throws InterruptedException {
        CountDownLatch over = new CountDownLatch(1);
        reader.node("form-progress").visibleProperty().addListener((observable, before, asks) -> {
            if (!asks) {
                over.countDown();
            }
        });
        form.setOnSave(() -> new CompletableFuture<FormAnswer>().orTimeout(20, TimeUnit.MILLISECONDS));
        List<String> went = new ArrayList<>();
        form.setLeaveQuestion(request -> LeaveQuestion.Choice.SAVE);
        reader.type("Host", "two");
        form.leave(() -> went.add("next"));
        assertEquals("Saving ...", reader.status());

        assertTrue(over.await(10, TimeUnit.SECONDS));
        FormReader.awaitFxThread();
        assertEquals("Not saved: Something went wrong. Please try again.", reader.notice());
        assertEquals("Changed: Host", reader.status());
        assertEquals(List.of(), went);
    }

    @Test
    @DisplayName("done with a text says it above the buttons, done alone says nothing there")
    void done() throws InterruptedException {
        save("Host", "two");
        answer(FormAnswer.done());
        assertEquals("", reader.notice());
        assertEquals("Saved 14:02", reader.status());

        save("Host", "three");
        answer(FormAnswer.done("Stored as version 3."));
        assertEquals("Stored as version 3.", reader.notice());
        assertTrue(FormTestSupport.hasPseudoClass(reader.node("form-notice-box"), "success"));
        assertEquals("Saved 14:02", reader.status());

        save("Host", "four");
        assertEquals("", reader.notice(), "the next try takes it away");
    }

    @Test
    @DisplayName("failed with a text about the whole says it above the buttons, and the changes stay changes")
    void failedAsAWhole() throws InterruptedException {
        save("Host", "two");
        reader.saveButton().requestFocus();
        answer(FormAnswer.failed("No server answers."));
        assertEquals("Not saved: No server answers.", reader.notice());
        assertTrue(FormTestSupport.hasPseudoClass(reader.node("form-notice-box"), "error"));
        assertEquals("Changed: Host", reader.status());
        assertSame(reader.saveButton(), reader.scene().getFocusOwner());

        reader.type("User", "berta");
        assertEquals("Not saved: No server answers.", reader.notice(), "a change does not make the server answer");
        reader.discardButton().fire();
        assertEquals("", reader.notice());
        assertEquals("one", host.getValue());
    }

    @Test
    @DisplayName("a message for a field stands at it, the list names exactly the answer's fields, in the form's order, "
            + "and the form goes to the first")
    void failedForFields() throws InterruptedException {
        save("Host", "two");
        answer(FormAnswer.failed(password, "was not accepted").and(host, "is unknown"));

        assertEquals("Not saved: [Host] [Password]", reader.notice());
        assertEquals(List.of("is unknown"), reader.messages("Host"));
        assertEquals(List.of("was not accepted"), reader.messages("Password"));
        assertEquals(List.of(), reader.messages("User"));
        assertEquals(List.of("2 errors"), reader.marks());
        assertEquals("Password was not accepted", reader.link("Password").getTooltip().getText());
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());
        assertEquals("two", ((TextInputControl) reader.field("Host")).getSelectedText());
    }

    @Test
    @DisplayName("a message stands at its field too if that hid meanwhile and shows again, with what it held")
    void hiddenMeanwhile() throws InterruptedException {
        save("Host", "two");
        reader.typeAndLeave("User", "");
        assertFalse(password.isShown());
        reader.typeAndLeave("User", "anna");
        answer(FormAnswer.failed(password, "was not accepted"));
        assertEquals("Not saved: [Password]", reader.notice());
        assertEquals(List.of("was not accepted"), reader.messages("Password"));
    }

    @Test
    @DisplayName("the list of an answer names no other field, also one the reader got wrong while the server was asked")
    void onlyTheAnswersFields() throws InterruptedException {
        save("User", "berta");
        reader.typeAndLeave("Host", "");
        assertEquals(List.of("is required"), reader.messages("Host"));
        answer(FormAnswer.failed(user, "is taken already"));
        assertEquals("Not saved: [User]", reader.notice());
        reader.type("Password", "5678");
        assertEquals("Not saved: [User]", reader.notice());
    }

    @Test
    @DisplayName("a message for a field stays until the field changes, whatever it changes to")
    void untilTheNextChange() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed(user, "is taken already").and(password, "was not accepted"));
        reader.type("Host", "two");
        assertEquals(List.of("is taken already"), reader.messages("User"));

        reader.type("User", "carla");
        assertEquals(List.of(), reader.messages("User"));
        assertEquals("Not saved: \u2713User [Password]", reader.notice());
        reader.type("User", "berta");
        assertEquals(List.of(), reader.messages("User"), "only the server knows whether it is taken still");
        password.setValue("5678");
        assertEquals("All of it is right now: \u2713User \u2713Password", reader.notice());
    }

    @Test
    @DisplayName("a message for a field keeps nobody from asking again, and is gone meanwhile")
    void nextTry() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed(user, "is taken already"));
        form.save();
        assertEquals(List.of("one berta 1234", "one berta 1234"), stored);
        assertEquals(List.of(), reader.messages("User"));
        assertEquals("", reader.notice());
        answer(FormAnswer.done());
        assertEquals("Saved 14:02", reader.status());

        save("User", "carla");
        answer(FormAnswer.failed(user, "is taken already"));
        host.setValue("");
        form.save();
        assertEquals(List.of(), reader.messages("User"));
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
    }

    @Test
    @DisplayName("a text about the whole and a message for a field: both show, and the text stays once the field is "
            + "right")
    void both() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("The account was not created.").and(user, "is taken already"));
        assertEquals("Not saved: The account was not created. [User]", reader.notice());
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
        reader.type("User", "carla");
        assertEquals("Not saved: The account was not created. \u2713User", reader.notice());
        assertTrue(FormTestSupport.hasPseudoClass(reader.node("form-notice-box"), "error"));
    }

    @Test
    @DisplayName("a message for a hidden field, or for one that holds something else by now, joins the text about the "
            + "whole")
    void notAtItsField() throws InterruptedException {
        save("User", "");
        answer(FormAnswer.failed("No sign-in.").and(password, "is missing").and(host, "is unknown"));
        assertEquals("Not saved: No sign-in.\nPassword is missing [Host]", reader.notice());
        reader.type("User", "anna");
        assertEquals(List.of(), reader.messages("Password"));

        reader.type("User", "berta");
        form.save();
        reader.type("User", "carla");
        answer(FormAnswer.failed(user, "is taken already"));
        assertEquals("Not saved: User is taken already", reader.notice());
        assertEquals(List.of(), reader.messages("User"), "nobody asked about this name");
    }

    @Test
    @DisplayName("a field that hides after the answer takes the message along for good")
    void hiddenLater() throws InterruptedException {
        save("Host", "two");
        answer(FormAnswer.failed(password, "was not accepted"));
        user.setValue("");
        assertEquals("", reader.notice());
        user.setValue("anna");
        assertEquals(List.of(), reader.messages("Password"));
        form.save();
        assertEquals(2, stored.size());
    }

    @Test
    @DisplayName("an error that comes too late changes nothing in the record shown by then, and the next Save works")
    void afterAnotherRecord() throws InterruptedException {
        save("User", "berta");
        CompletableFuture<FormAnswer> late = server;
        form.open(() -> host.setValue("other"));
        reader.type("Host", "another");
        form.save();
        CompletableFuture<FormAnswer> current = server;
        server = late;
        answer(FormAnswer.failed("No.").and(user, "is taken already"));
        assertEquals("", reader.notice());
        assertEquals(List.of(), reader.messages("User"));
        assertTrue(reader.node("form-progress").isVisible(), "the second call still runs");

        server = current;
        answer(FormAnswer.done());
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("Discard takes away what the server said, also at a field that had no change")
    void discard() throws InterruptedException {
        save("Host", "two");
        answer(FormAnswer.failed(user, "is unknown"));
        reader.discardButton().fire();
        assertEquals(List.of(), reader.messages("User"));
        assertEquals("", reader.notice());
    }

    @Test
    @DisplayName("what the server said is gone with another record")
    void anotherRecord() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("No.").and(user, "is taken already"));
        form.open(() -> user.setValue("berta"));
        assertEquals("", reader.notice());
        assertEquals(List.of(), reader.messages("User"));
    }

    // --- Closing -------------------------------------------------------------------------------------

    @Test
    @DisplayName("the icon closes a message, by the mouse and by the keyboard, and the reader is back in their field")
    void close() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("No server answers."));
        Node close = reader.node("form-notice-close");
        assertEquals("Close", close.getAccessibleText());
        close.requestFocus();
        reader.click(close);
        assertEquals("", reader.notice());
        assertFalse(reader.node("form-notice").isManaged(), "it leaves no gap");
        assertSame(reader.field("User"), reader.scene().getFocusOwner());

        form.save();
        answer(FormAnswer.failed("No server answers."));
        close.requestFocus();
        reader.press(close, FormTestSupport.keyPressed(KeyCode.SPACE));
        reader.press(close, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.SPACE, false, false, false, false));
        assertEquals("", reader.notice());
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
        assertEquals("Changed: User", reader.status());
    }

    @Test
    @DisplayName("a closed list stays closed, its messages stay at the fields, and the next one takes its place")
    void closedList() {
        host.setValue("");
        form.save();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        ((Button) reader.node("form-notice-close")).fire();
        assertEquals("", reader.notice());
        assertEquals(List.of("is required"), reader.messages("Host"));
        reader.type("User", "berta");
        assertEquals("", reader.notice());
        form.save();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
    }

    @Test
    @DisplayName("a try that takes the message away gives the reader at its links back to the field")
    void focusInTheMessage() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("No.").and(user, "is taken already"));
        reader.link("User").requestFocus();
        form.save();
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
    }

    // --- Look ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("a long text wraps, a very long one ends after some lines and has its tooltip")
    void longText() throws InterruptedException {
        save("Host", "two");
        String sentence = "The server did not take the record since the folder is full. ";
        answer(FormAnswer.failed(sentence.repeat(4)));
        Labeled text = (Labeled) reader.node("form-notice-text");
        Node box = reader.node("form-notice-box");
        assertTrue(text.getHeight() > 30, "several lines: " + text.getHeight());
        assertFalse(text.isTextTruncated());
        assertNull(text.getTooltip());
        assertInside(text, box);
        assertInside(reader.node("form-notice-close"), box);

        form.save();
        answer(FormAnswer.failed(sentence.repeat(60)));
        assertTrue(text.isTextTruncated());
        assertEquals("Not saved: " + sentence.repeat(60), text.getTooltip().getText());
        assertInside(text, box);
        assertTrue(reader.scroll().getHeight() > 300, "the fields keep their place: " + reader.scroll().getHeight());
        assertTrue(reader.node("form-footer").getBoundsInParent().getMaxY() <= 700);
    }

    @Test
    @DisplayName("beside a short text the fields follow on its line, below a long one on a line of their own")
    void fieldsAfterTheText() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("No.").and(user, "is taken already"));
        Node text = reader.node("form-notice-text");
        assertTrue(reader.link("User").getBoundsInParent().getMinX() >= text.getBoundsInParent().getMaxX());
        form.save();
        answer(FormAnswer.failed("No.\nReally not.").and(user, "is taken already"));
        assertTrue(reader.link("User").getBoundsInParent().getMinY() >= text.getBoundsInParent().getMaxY());
        assertEquals(text.getBoundsInParent().getMinX(), reader.link("User").getBoundsInParent().getMinX());
    }

    @Test
    @DisplayName("that goes by the lines of the text, whatever the font and the padding make of their height")
    void fieldsAfterTheTextInAnyFont() throws InterruptedException {
        save("User", "berta");
        answer(FormAnswer.failed("No.\nReally not.").and(user, "is taken already"));
        Node text = reader.node("form-notice-text");
        reader.link("User").setStyle("-fx-padding: 12 1;");
        reader.layOut();
        assertTrue(reader.link("User").getBoundsInParent().getMinY() >= text.getBoundsInParent().getMaxY(),
                "two lines are two lines beside a high link too");

        form.save();
        answer(FormAnswer.failed("No.").and(user, "is taken already"));
        text.setStyle("-fx-font-size: 40px;");
        reader.layOut();
        assertTrue(reader.link("User").getBoundsInParent().getMinX() >= text.getBoundsInParent().getMaxX(),
                "one line is one line in a large font too");
    }

    @Test
    @DisplayName("the texts are the application's, and a change of them shows at once")
    void texts() throws InterruptedException {
        FormTexts texts = form.getTexts();
        save("User", "berta");
        answer(FormAnswer.failed("Nein."));
        texts.setSaveFailedText("Nicht gespeichert:");
        texts.setCloseNoticeText("Schließen");
        assertEquals("Nicht gespeichert: Nein.", reader.notice());
        assertEquals("Schließen", ((Button) reader.node("form-notice-close")).getTooltip().getText());
        form.save();
        answer(FormAnswer.failed(""));
        texts.setUnexpectedText("Da ging etwas schief.");
        assertEquals("Nicht gespeichert: Da ging etwas schief.", reader.notice());
    }

    // --- The answer itself ---------------------------------------------------------------------------

    @Test
    @DisplayName("an answer stays as it is, and only one that failed has messages, each for an entry")
    void answerItself() throws InterruptedException {
        FormAnswer failed = FormAnswer.failed(user, "is taken already");
        failed.and(host, "is unknown");
        save("User", "berta");
        answer(failed);
        assertEquals("Not saved: [User]", reader.notice());

        assertThrows(IllegalStateException.class, () -> FormAnswer.done().and(user, "is taken already"));
        assertThrows(NullPointerException.class, () -> FormAnswer.failed((FormEntry<?>) null, "is unknown"));
        assertThrows(NullPointerException.class, () -> failed.and(null, "is unknown"));
    }

    @Test
    @DisplayName("a server that says nothing about a field or the whole loses no message: general words stand there")
    void withoutWords() throws InterruptedException {
        for (String nothing : Arrays.asList("", "  ", null)) {
            save("User", "berta");
            answer(FormAnswer.failed(user, nothing).and(host, "is unknown"));
            assertEquals(List.of("was not accepted"), reader.messages("User"));
            assertEquals(List.of("is unknown"), reader.messages("Host"));
            assertEquals("Not saved: [Host] [User]", reader.notice());

            form.save();
            answer(FormAnswer.failed("The account was not created.").and(nothing).and(user, "is taken already")
                    .and(nothing));
            assertEquals("Not saved: The account was not created.\nSomething went wrong. Please try again. [User]",
                    reader.notice());
            assertEquals(List.of("is taken already"), reader.messages("User"));

            form.save();
            answer(FormAnswer.failed(nothing).and(user, "is taken already"));
            assertEquals("Not saved: [User]", reader.notice(), "the message says it all");

            form.save();
            answer(FormAnswer.failed(nothing));
            assertEquals("Not saved: Something went wrong. Please try again.", reader.notice());

            form.save();
            reader.type("User", "carla" + nothing);
            answer(FormAnswer.failed(user, nothing));
            assertEquals("Not saved: User was not accepted", reader.notice());

            form.save();
            answer(FormAnswer.done(nothing));
            assertEquals("", reader.notice());
            assertEquals("Saved 14:02", reader.status());
        }
        form.getTexts().setNotAcceptedText("wurde nicht angenommen");
        save("User", "berta");
        answer(FormAnswer.failed(user, null));
        assertEquals(List.of("wurde nicht angenommen"), reader.messages("User"));
    }

    /** Changes a field and presses <i>Save</i>. */
    private void save(String label, String text) {
        reader.type(label, text);
        form.save();
    }

    /** Has the server answer, on a thread of its own, and waits until the form heard of it. */
    private void answer(FormAnswer answer) throws InterruptedException {
        CompletableFuture<FormAnswer> asked = server;
        Thread thread = new Thread(() -> asked.complete(answer));
        thread.start();
        thread.join();
        FormReader.awaitFxThread();
        reader.layOut();
    }

    private static void assertInside(Node node, Node around) {
        Bounds inner = node.localToScene(node.getLayoutBounds());
        Bounds outer = around.localToScene(around.getLayoutBounds());
        assertTrue(outer.contains(inner), inner + " in " + outer);
    }
}
