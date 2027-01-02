package org.karthu.fx.showcase.viewmodel;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.FormInput;
import org.karthu.fx.form.NumberInput;
import org.karthu.fx.form.TextInput;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The form's page without its window: its records opened, changed and stored through the form, with a pretended server
 * that answers when the test lets it.
 */
class FormShowcaseViewModelTest {

    /** What the server has not done yet. */
    private final Deque<Runnable> server = new ArrayDeque<>();
    private FormShowcaseViewModel viewModel;
    private Form form;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @BeforeEach
    void createPage() {
        viewModel = new FormShowcaseViewModel(server::add);
        form = viewModel.getForm();
        ThemeManager.apply(new Scene(form));
        form.applyCss();
    }

    @Test
    @DisplayName("the page starts with the first mail server in the form, nothing changed")
    void firstRecord() {
        assertEquals(List.of("Mail dispatch", "Newsletter", "Printers in the office"), names());
        assertSame(viewModel.getEntries().get(0), viewModel.shownProperty().get());
        assertEquals("Mail dispatch", text("Name").getValue());
        assertEquals("smtp.example.org", text("Host").getValue());
        assertEquals("No changes", status());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("each section says what it is about, a field what its label does not, and Sender folds to a line")
    void textsAndHelp() {
        List<String> texts = form.lookupAll(".form-section-text").stream()
                .map(text -> ((MarkdownView) text).getMarkdown()).toList();
        assertEquals(List.of("The server that takes the mails.", "Most servers take mails of known senders only.",
                "What the recipients see."), texts);
        assertEquals("Name or IP address, such as smtp.example.org.", field(form, "Host").getHelp());
        assertEquals("Empty: to the address above.", field(form, "Answers go to").getHelp());

        ((Button) form.lookup(".form-section-fold")).fire();
        assertEquals("Example Ltd, noreply@example.org", ((Label) form.lookupAll(".form-section-summary").stream()
                .filter(Node::isVisible).findFirst().orElseThrow()).getText());
    }

    @Test
    @DisplayName("every record comes out of the form as it went in")
    void recordsPassUnchanged() {
        for (FormShowcaseViewModel.Entry entry : viewModel.getEntries()) {
            MailConnection before = entry.getConnection();
            viewModel.show(entry);
            assertFalse(form.isChanged(), before.name());

            String name = text("Name").getValue();
            text("Name").setValue(name + ", changed");
            form.save();
            server.remove().run();
            text("Name").setValue(name);
            form.save();
            server.remove().run();

            assertEquals(before, entry.getConnection());
        }
    }

    @Test
    @DisplayName("a change is stored once the server took it, and the list names the record anew")
    void save() {
        text("Name").setValue("Mails");
        assertEquals("Changed: Name", status());

        button("form-save").fire();
        assertEquals("Mail dispatch", names().get(0), "not before the server took it");
        server.remove().run();

        assertEquals("Mails", names().get(0));
        assertTrue(status().startsWith("Saved "), status());
        assertSame(viewModel.getEntries().get(0), viewModel.shownProperty().get());
    }

    @Test
    @DisplayName("another encryption brings its usual port, a port of one's own stays; Discard brings both back")
    void portFollowsTheEncryption() {
        ComboInput<String> encryption = encryption();
        NumberInput port = (NumberInput) input("Port");

        encryption.setValue("SSL/TLS");
        assertEquals("465", port.getValue());
        button("form-discard").fire();
        assertEquals("STARTTLS", encryption.getValue());
        assertEquals("587", port.getValue());

        port.setValue("2525");
        encryption.setValue("None");
        assertEquals("2525", port.getValue());
    }

    @Test
    @DisplayName("a new mail server starts with the usual values and joins the list once it is saved")
    void newRecord() {
        viewModel.showNew();
        assertNull(viewModel.shownProperty().get());
        assertEquals("", text("Host").getValue());
        assertEquals("587", ((NumberInput) input("Port")).getValue());
        assertEquals("Not saved yet", status());

        text("Name").setValue("Backup");
        form.save();
        server.remove().run();

        assertEquals("Backup", names().get(3));
        assertSame(viewModel.getEntries().get(3), viewModel.shownProperty().get());
        assertEquals("Backup", text("Name").getValue());
        assertTrue(status().startsWith("Saved "), status());
    }

    @Test
    @DisplayName("a record left while the server stores it is stored all the same, and the form shows the other one")
    void leftWhileSaving() {
        text("Name").setValue("Mails");
        form.save();
        viewModel.show(viewModel.getEntries().get(1));
        server.remove().run();

        assertEquals("Mails", names().get(0));
        assertEquals("Newsletter", text("Name").getValue());
        assertEquals("No changes", status());
    }

    // --- Support -------------------------------------------------------------------------------------

    private List<String> names() {
        return viewModel.getEntries().stream().map(entry -> entry.getConnection().name()).toList();
    }

    private String status() {
        return ((Label) form.lookup(".form-status")).getText();
    }

    private Button button(String styleClass) {
        return (Button) form.lookup("." + styleClass);
    }

    private TextInput text(String label) {
        return (TextInput) input(label);
    }

    @SuppressWarnings("unchecked")
    private ComboInput<String> encryption() {
        return (ComboInput<String>) input("Encryption");
    }

    private FormInput<?> input(String label) {
        return field(form, label).getInput();
    }

    private static FormField field(Parent parent, String label) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child instanceof FormField field) {
                if (field.getLabel().equals(label)) {
                    return field;
                }
            } else if (child instanceof Parent inner) {
                FormField field = field(inner, label);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }
}
