package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * When a reader hears of what is wrong: not in a field they only came through or are still typing in, but once they
 * left it after a change, and from then on with every change. And what the application says it did to a field.
 */
class FormMessagesTest {

    private final Form form = new Form();
    private FormEntry<String> host;
    private FormEntry<BigDecimal> port;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = form.addSection("Server");
        host = section.add("Host", 4, new TextInput()).required()
                .error(name -> name.contains("/") ? "takes no folder" : null);
        port = section.add("Port", 2, new NumberInput()).required()
                .warning(number -> BigDecimal.TEN.equals(number) ? "is unusual" : null);
        form.setOnSave(CompletableFuture::new);
        reader = new FormReader(form);
        form.open(() -> { });
    }

    @Test
    @DisplayName("nothing shows in fields the reader only comes through by Tab")
    void tabThrough() {
        reader.field("Host").requestFocus();
        reader.tab();
        assertSame(reader.field("Port"), reader.scene().getFocusOwner());
        reader.tab();
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals(List.of(), reader.messages("Port"));
        assertEquals(List.of(""), reader.marks());
    }

    @Test
    @DisplayName("an error shows once the reader went on to another control, and then goes and comes with every change")
    void afterLeaving() {
        reader.type("Host", "a/b");
        assertEquals(List.of(), reader.messages("Host"));
        reader.tab();
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
        assertEquals(List.of(), reader.messages("Port"), "the next field was not touched");

        reader.type("Host", "ab");
        assertEquals(List.of(), reader.messages("Host"));
        reader.type("Host", "");
        assertEquals(List.of("is required"), reader.messages("Host"));
    }

    @Test
    @DisplayName("a warning waits as an error does")
    void warningWaits() {
        reader.type("Port", "10");
        assertEquals(List.of(), reader.messages("Port"));
        reader.field("Host").requestFocus();
        assertEquals(List.of("is unusual"), reader.messages("Port"));
    }

    @Test
    @DisplayName("a reader who goes from the input to the help of the same field has not left it")
    void notLeft() {
        ComboInput<String> kind = new ComboInput<>();
        kind.getItems().addAll("one", "two");
        form.addSection("More").add("Kind", 3, kind).error(value -> "is wrong").help("What it is.");
        reader.layOut();
        kind.setValue("two");
        reader.field("Kind").requestFocus();
        reader.row("Kind").lookup(".form-field-help").requestFocus();
        assertEquals(List.of(), reader.messages("Kind"));
        reader.field("Host").requestFocus();
        assertEquals(List.of("is wrong"), reader.messages("Kind"));
    }

    @Test
    @DisplayName("what the application sets shows no error in a field the reader did not change")
    void setByApplication() {
        host.setValue("a/b");
        reader.field("Host").requestFocus();
        reader.tab();
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals("Changed: Host", reader.status());
        reader.type("Host", "a/c");
        reader.tab();
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
        host.setValue("ac");
        assertEquals(List.of(), reader.messages("Host"));
        host.setValue("a/c");
        assertEquals(List.of("takes no folder"), reader.messages("Host"), "the reader sees its errors already");
    }

    @Test
    @DisplayName("a message that comes of a press with the mouse waits until the button is up")
    void waitsForTheButton() {
        reader.type("Host", "a/b");
        reader.pressMouse(reader.row("Port").getInput().getNode());
        assertSame(reader.field("Port"), reader.scene().getFocusOwner());
        assertEquals(List.of(), reader.messages("Host"));
        reader.releaseMouse(reader.row("Port").getInput().getNode());
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
    }

    @Test
    @DisplayName("a press on an empty place of the form leaves the reader in the field, with its message held back")
    void pressBeside() {
        FormSection signIn = form.addSection("Sign-in", "Who the reader is *there*.");
        signIn.add("User name", 3, new TextInput());
        reader.layOut();
        reader.type("Host", "a/b");
        List<Object> heard = new ArrayList<>();
        form.getParent().addEventHandler(MouseEvent.MOUSE_PRESSED, heard::add);

        for (Node beside : List.of(reader.node("form-section"), reader.node("form-section-title"),
                reader.node("form-grid"), reader.node("form-content"), reader.scroll(), reader.node("form-footer"),
                reader.node("form-status"), form)) {
            reader.click(beside);
            assertSame(reader.field("Host"), reader.scene().getFocusOwner(), beside.toString());
            assertEquals(List.of(), reader.messages("Host"));
        }
        assertEquals(List.of(), heard, "a tab pane around the form would take the focus of a press that reaches it");

        Node text = reader.node("form-section-text");
        reader.pressMouse(text.lookup(".markdown-paragraph"));
        assertTrue(isInside(text, reader.scene().getFocusOwner()), "the text can be marked, and copied by the key");
        assertEquals(List.of(), reader.messages("Host"));
        reader.releaseMouse(text.lookup(".markdown-paragraph"));
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
    }

    private static boolean isInside(Node outer, Node inner) {
        for (Node node = inner; node != null; node = node.getParent()) {
            if (node == outer) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("another record and Discard hold everything back again")
    void heldBackAgain() {
        reader.typeAndLeave("Host", "a/b");
        reader.discardButton().fire();
        assertEquals(List.of(), reader.messages("Host"));
        reader.type("Host", "a/b");
        assertEquals(List.of(), reader.messages("Host"));

        reader.tab();
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
        form.open(() -> host.setValue("c/d"));
        assertEquals(List.of(), reader.messages("Host"));
        reader.field("Host").requestFocus();
        reader.tab();
        assertEquals(List.of(), reader.messages("Host"), "the reader has not changed this record");
    }

    @Test
    @DisplayName("after Save the form begins anew: a field that is emptied to be typed again is quiet until it is left")
    void afterSaving() {
        CompletableFuture<FormAnswer> answer = new CompletableFuture<>();
        form.setOnSave(() -> answer);
        reader.typeAndLeave("Host", "one");
        reader.type("Port", "10");
        form.save();
        assertEquals(List.of("is unusual"), reader.messages("Port"));
        answer.complete(FormAnswer.done());

        reader.type("Host", "");
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals("Changed: Host", reader.status());
        reader.field("Port").requestFocus();
        assertEquals(List.of("is required"), reader.messages("Host"));

        assertEquals(List.of("is unusual"), reader.messages("Port"), "a warning that shows stays");
        reader.type("Port", "");
        assertEquals(List.of("is required"), reader.messages("Port"), "and the field with it goes on saying");
    }

    @Test
    @DisplayName("after Save a reader only comes through a field again, also one they changed before")
    void throughAfterSaving() {
        port.error(number -> host.getValue().equals("two") ? "does not fit" : null);
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        reader.type("Host", "one");
        reader.type("Port", "25");
        form.save();

        reader.type("Host", "two");
        reader.field("Port").requestFocus();
        reader.field("Host").requestFocus();
        assertEquals(List.of(), reader.messages("Port"));
        form.save();
        assertEquals(List.of("does not fit"), reader.messages("Port"));
    }

    @Test
    @DisplayName("a field changed since the press goes on, and so does every one after a failed Save or an action")
    void notAnew() {
        CompletableFuture<FormAnswer> first = new CompletableFuture<>();
        form.setOnSave(() -> first);
        reader.type("Port", "25");
        reader.type("Host", "one");
        form.save();
        reader.type("Host", "two");
        first.complete(FormAnswer.done());
        reader.type("Host", "");
        assertEquals(List.of("is required"), reader.messages("Host"));

        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.failed("The server is full.")));
        reader.type("Host", "three");
        form.save();
        reader.type("Port", "");
        assertEquals(List.of("is required"), reader.messages("Port"));

        reader.type("Port", "26");
        form.addAction("Test", () -> CompletableFuture.completedFuture(FormAnswer.done())).run();
        reader.type("Port", "");
        assertEquals(List.of("is required"), reader.messages("Port"));
    }

    @Test
    @DisplayName("a field the reader comes to by Tab is in view also when the one before gets its message then")
    void inViewBelowANewMessage() {
        FormSection many = form.addSection("Many");
        for (int i = 1; i <= 30; i++) {
            many.add("Field " + i, 6, new TextInput()).error(text -> "is wrong\nand that takes\nthree lines");
        }
        reader.layOut();
        reader.field("Field 1").requestFocus();
        for (int i = 1; i < 30; i++) {
            reader.typeAndLeave("Field " + i, "x");
            assertEquals(1, reader.messages("Field " + i).size());
            Node next = reader.row("Field " + (i + 1));
            double bottom = next.localToScene(next.getLayoutBounds()).getMaxY();
            double end = reader.node("form-footer").localToScene(0, 0).getY();
            assertTrue(bottom <= end, "Field " + (i + 1) + " ends at " + bottom + " of " + end);
        }
    }

    // --- Notes ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("a note says what the application did to a field, until the field's next change")
    void note() {
        port.setValue(new BigDecimal(465));
        port.note("Set to 465 for SSL/TLS.");
        assertEquals(List.of("Set to 465 for SSL/TLS."), reader.messages("Port"));
        reader.type("Host", "a");
        assertEquals(List.of("Set to 465 for SSL/TLS."), reader.messages("Port"), "another field changed");
        reader.type("Port", "466");
        assertEquals(List.of(), reader.messages("Port"));

        port.note("Once more.");
        port.note(" ");
        assertEquals(List.of(), reader.messages("Port"));
        port.note("Once more.");
        reader.discardButton().fire();
        assertEquals(List.of(), reader.messages("Port"));
        port.note("Once more.");
        form.open(() -> { });
        assertEquals(List.of(), reader.messages("Port"));
    }

    @Test
    @DisplayName("a note gives way to an error, and is back once the error is gone without a change of its field")
    void noteBelowAnError() {
        FormEntry<String> user = form.addSection("More").add("User", 6, new TextInput());
        user.error(name -> name.equals(host.getValue()) ? "is the host" : null);
        reader.layOut();
        reader.typeAndLeave("User", "anna");
        user.note("Taken from the address.");
        assertEquals(List.of("Taken from the address."), reader.messages("User"));
        host.setValue("anna");
        assertEquals(List.of("is the host"), reader.messages("User"));
        host.setValue("other");
        assertEquals(List.of("Taken from the address."), reader.messages("User"));
    }
}
