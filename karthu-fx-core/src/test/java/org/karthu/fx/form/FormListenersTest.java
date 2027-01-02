package org.karthu.fx.form;

import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.onFxThread;

/**
 * An application that does the next thing right where it hears of the last one, as in a listener of the form or in its
 * handler: what the form still had to do for the last one leaves the next one alone.
 */
class FormListenersTest {

    private final Form form = new Form();
    private FormEntry<String> name;
    private FormEntry<String> mail;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    private void createForm() {
        FormSection section = form.addSection("User");
        name = section.add("Name", 6, new TextInput());
        mail = section.add("Mail", 6, new TextInput());
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        reader = new FormReader(form);
    }

    /** Opens the next new record as soon as the one that shows has no change any more, once. */
    private void openNextOnceUnchanged() {
        boolean[] opened = new boolean[1];
        form.changedProperty().addListener((observable, before, changed) -> {
            if (!changed && !opened[0]) {
                opened[0] = true;
                form.openNew(() -> name.setValue("next"));
            }
        });
    }

    private void assertNextIsOpen() {
        assertEquals("next ", name.getValue() + " " + mail.getValue());
        assertTrue(form.isNewRecord());
        assertFalse(form.isChanged());
        assertEquals("Not saved yet", reader.status());
        assertFalse(reader.saveButton().isDisabled());
        reader.type("Name", "other");
        reader.discardButton().fire();
        assertEquals("next", name.getValue());
    }

    @Test
    @DisplayName("a new record opened as the one before is saved is a new one")
    void openAfterSaving() {
        createForm();
        form.open(() -> name.setValue("anna"));
        openNextOnceUnchanged();
        reader.type("Mail", "anna@example.org");
        form.save();
        assertNextIsOpen();
    }

    @Test
    @DisplayName("a new record opened as the changes of the one before are discarded is a new one")
    void openAfterDiscarding() {
        createForm();
        form.open(() -> name.setValue("anna"));
        openNextOnceUnchanged();
        reader.type("Mail", "anna@example.org");
        reader.discardButton().fire();
        assertNextIsOpen();
    }

    @Test
    @DisplayName("a record opened as another one is about to open is the one that shows")
    void openWhileOpening() {
        createForm();
        form.open(() -> name.setValue("anna"));
        openNextOnceUnchanged();
        reader.type("Mail", "anna@example.org");
        form.open(() -> {
            name.setValue("berta");
            mail.setValue("berta@example.org");
        });
        assertNextIsOpen();
    }

    @Test
    @DisplayName("what an application asks for as soon as it hears that the record is saved is asked for")
    void actionAfterSaving() {
        createForm();
        CompletableFuture<FormAnswer> sent = new CompletableFuture<>();
        FormAction send = form.addAction("Send the invitation", () -> sent);
        form.open(() -> name.setValue("anna"));
        form.changedProperty().addListener((observable, before, changed) -> {
            if (!changed) {
                send.run();
            }
        });
        reader.type("Mail", "anna@example.org");
        form.save();
        assertEquals("Send the invitation ...", reader.status());
        sent.complete(FormAnswer.done("The invitation is on its way."));
        assertEquals("The invitation is on its way.", reader.notice());
        assertTrue(reader.status().startsWith("Saved "), reader.status());
        assertTrue(reader.saveButton().isDisabled());
        assertTrue(reader.discardButton().isDisabled());
    }

    @Test
    @DisplayName("a dialog whose record is saved closes, also if the next one is opened as soon as that is heard")
    void dialog() throws InterruptedException {
        onFxThread(() -> {
            createForm();
            List<String> went = new ArrayList<>();
            FormDialog dialog = new FormDialog(null, "User", form);
            dialog.setCloser(() -> went.add("closed"));
            reader = new FormReader(dialog);
            form.open(() -> name.setValue("anna"));
            openNextOnceUnchanged();
            reader.type("Mail", "anna@example.org");
            form.save();
            assertTrue(dialog.isSaved());
            assertEquals(List.of("closed"), went);
            assertEquals("next", name.getValue());
        });
    }

    @Test
    @DisplayName("a value is handed over as it applied, also if another record is opened as soon as that is heard")
    void openAfterApplying() {
        createForm();
        List<String> applied = new ArrayList<>();
        form.setFooterVisible(false);
        form.setOnApplied(entry -> applied.add(entry.getLabel() + " " + entry.getValue()));
        form.open(() -> name.setValue("anna"));
        openNextOnceUnchanged();
        reader.typeAndLeave("Name", "berta");
        assertEquals(List.of("Name berta"), applied);
        assertEquals("next", name.getValue());
        assertTrue(form.isNewRecord());

        reader.typeAndLeave("Name", "carla");
        assertEquals(List.of("Name berta", "Name carla"), applied);
    }

    @Test
    @DisplayName("values an action gives are saved in the record it gave them for, and apply in none")
    void openAfterAnAction() {
        createForm();
        List<String> applied = new ArrayList<>();
        FormAction fetch = form.addAction("Fetch the name", () -> CompletableFuture.completedFuture(
                FormAnswer.done().withValues(() -> name.setValue("berta"))));
        form.setFooterVisible(false);
        form.setOnApplied(entry -> applied.add(entry.getLabel() + " " + entry.getValue()));
        form.open(() -> name.setValue("anna"));
        openNextOnceUnchanged();
        reader.type("Name", "berta");
        fetch.run();
        assertEquals("next", name.getValue());
        reader.typeAndLeave("Mail", "next@example.org");
        assertEquals(List.of("Mail next@example.org"), applied);
    }

    @Test
    @DisplayName("the reader the handler of a value takes to another field is there, with their caret")
    void focusWhileApplying() {
        createForm();
        FormEntry<String> phone = form.addSection("More").add("Phone", 6, new TextInput());
        form.setFooterVisible(false);
        form.open(() -> phone.setValue("0123"));
        form.setOnApplied(entry -> {
            if (entry == name) {
                phone.getInput().getFocusTarget().requestFocus();
            }
        });
        reader.typeAndLeave("Name", "berta");
        TextInputControl text = (TextInputControl) reader.field("Phone");
        assertSame(text, reader.scene().getFocusOwner());
        text.selectRange(1, 3);
        reader.scene().getRoot().setFocusTraversable(true);
        reader.scene().getRoot().requestFocus();
        form.requestFocus();
        assertSame(text, reader.scene().getFocusOwner());
        assertEquals("12", text.getSelectedText());
    }

    @Test
    @DisplayName("a record opened as the reader goes to another tab shows on the first one, and only that")
    void openOnTheWayToAnotherTab() {
        name = form.addTab("User").addSection("User").add("Name", 6, new TextInput());
        mail = form.addTab("Mail").addSection("Mail").add("Mail", 6, new TextInput());
        form.addTab("More").addSection("More").add("Phone", 6, new TextInput());
        reader = new FormReader(form);
        form.setFooterVisible(false);
        form.open(() -> name.setValue("anna"));
        form.setOnApplied(entry -> form.open(() -> name.setValue("next")));
        KeyEvent nextTab = FormTestSupport.controlKeyPressed(KeyCode.PAGE_DOWN);
        reader.type("Name", "berta");
        reader.press("Name", nextTab);
        reader.layOut();
        assertEquals("next", name.getValue());
        assertEquals("User", reader.frontTab());
        assertEquals(List.of("Name"), reader.shownLabels());
        assertSame(reader.field("Name"), reader.scene().getFocusOwner());

        reader.clickTab("Mail");
        reader.type("Mail", "berta@example.org");
        reader.press("Mail", nextTab);
        reader.layOut();
        assertEquals("User", reader.frontTab());
        assertEquals(List.of("Name"), reader.shownLabels());
    }
}
