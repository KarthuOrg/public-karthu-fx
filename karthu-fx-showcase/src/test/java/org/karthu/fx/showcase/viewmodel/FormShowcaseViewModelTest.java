package org.karthu.fx.showcase.viewmodel;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.FieldMessage;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormDialog;
import org.karthu.fx.form.LeaveQuestion.Choice;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.FormInput;
import org.karthu.fx.form.NumberInput;
import org.karthu.fx.form.PasswordInput;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.form.TextInput;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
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
    /** The first line of each question before the reader leaves changes. */
    private final List<String> asked = new ArrayList<>();
    /** What the reader answers to it. */
    private Choice choice;
    private FormShowcaseViewModel<MailConnection> viewModel;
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
        viewModel = FormShowcaseViewModel.mailServers(server::add);
        form = viewModel.getForm();
        ThemeManager.apply(new Scene(form));
        form.applyCss();
        form.setLeaveQuestion(request -> {
            asked.add(request.text().lines().findFirst().orElse(""));
            return choice;
        });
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
        for (FormShowcaseViewModel.Entry<MailConnection> entry : viewModel.getEntries()) {
            MailConnection before = entry.getRecord();
            viewModel.show(entry);
            assertFalse(form.isChanged(), before.name());

            String name = text("Name").getValue();
            text("Name").setValue(name + ", changed");
            form.save();
            server.remove().run();
            text("Name").setValue(name);
            form.save();
            server.remove().run();

            assertEquals(before, entry.getRecord());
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
        assertEquals(List.of("Set to 465 for SSL/TLS."), messages("Port"));
        button("form-discard").fire();
        assertEquals("STARTTLS", encryption.getValue());
        assertEquals("587", port.getValue());
        assertEquals(List.of(), messages("Port"));

        port.setValue("2525");
        encryption.setValue("None");
        assertEquals("2525", port.getValue());
        assertEquals(List.of(), messages("Port"));
        port.setValue("");
        assertEquals(List.of(), failuresOf(() -> encryption.setValue("SSL/TLS")));
        assertEquals("", port.getValue(), "nobody knows yet what it is to be");
    }

    @Test
    @DisplayName("a port from a variable stays when the encryption changes, and comes back with Discard")
    void portFromAVariable() {
        NumberInput port = (NumberInput) input("Port");
        port.getBinding().setBoundName("test.port");
        assertEquals("Changed: Port", status());
        assertEquals(List.of("now 2222"), messages("Port"));
        assertEquals(List.of(), failuresOf(() -> encryption().setValue("SSL/TLS")));
        assertEquals("test.port", port.getBinding().getBoundName());
        assertEquals("587", port.getValue(), "under the variable too");
        assertEquals(List.of("now 2222"), messages("Port"));
        form.save();
        server.remove().run();
        MailConnection stored = viewModel.getEntries().get(0).getRecord();
        assertEquals(Map.of("Port", "test.port"), stored.variables());
        assertNull(stored.port());

        port.getBinding().setBoundName(null);
        button("form-discard").fire();
        assertEquals("test.port", port.getBinding().getBoundName());
    }

    @Test
    @DisplayName("a new mail server stands in the list at once, with the usual values and the cursor in its name")
    void newRecord() {
        viewModel.showNew();
        assertEquals("New mail server", names().get(3));
        assertSame(viewModel.getEntries().get(3), viewModel.shownProperty().get());
        assertSame(text("Name").getFocusTarget(), form.getScene().getFocusOwner());
        assertEquals("", text("Host").getValue());
        assertEquals("587", ((NumberInput) input("Port")).getValue());
        assertEquals("Not saved yet", status());

        text("Name").setValue("Backup");
        form.save();
        assertTrue(server.isEmpty(), "asked although there are errors");
        assertEquals(List.of("Host", "User name", "Password", "Address"), listed());

        text("Host").setValue("backup.example.org");
        ((SwitchInput) input("The server asks for a sign-in")).setValue(false);
        text("Address").setValue("backup@example.org");
        assertEquals(List.of(), listed());
        form.save();
        server.remove().run();

        assertEquals("Backup", names().get(3));
        assertSame(viewModel.getEntries().get(3), viewModel.shownProperty().get());
        assertEquals("Backup", text("Name").getValue());
        assertTrue(status().startsWith("Saved "), status());
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals(4, names().size(), "it is stored");
    }

    @Test
    @DisplayName("a new mail server that is given up leaves the list: without a question if nothing was typed")
    void newRecordGivenUp() {
        viewModel.showNew();
        viewModel.showNew();
        assertEquals(List.of("Mail dispatch", "Newsletter", "Printers in the office", "New mail server"), names());
        viewModel.show(viewModel.getEntries().get(1));
        assertEquals(List.of("Mail dispatch", "Newsletter", "Printers in the office"), names());
        assertEquals("Newsletter", text("Name").getValue());
        assertEquals(List.of(), asked);

        viewModel.showNew();
        text("Name").setValue("Backup");
        choice = Choice.KEEP_EDITING;
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals(4, names().size());
        assertEquals("Backup", text("Name").getValue());
        choice = Choice.DISCARD;
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals(List.of("Mail dispatch", "Newsletter", "Printers in the office"), names());
        assertEquals(List.of("Changed: Name", "Changed: Name"), asked);
    }

    @Test
    @DisplayName("another record over a change asks first: Save stores it and goes on, Discard forgets it")
    void leftWithAChange() {
        FormShowcaseViewModel.Entry other = viewModel.getEntries().get(1);
        text("Name").setValue("Mails");
        choice = Choice.KEEP_EDITING;
        viewModel.show(other);
        assertSame(viewModel.getEntries().get(0), viewModel.shownProperty().get());
        assertEquals("Mails", text("Name").getValue());

        choice = Choice.SAVE;
        viewModel.show(other);
        server.remove().run();
        assertEquals("Mails", names().get(0));
        assertSame(other, viewModel.shownProperty().get());

        text("Name").setValue("News");
        choice = Choice.DISCARD;
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals("Newsletter", names().get(1));
        assertEquals("Mails", text("Name").getValue());
    }

    @Test
    @DisplayName("another record chosen while the server stores one shows once that is stored")
    void leftWhileSaving() {
        text("Name").setValue("Mails");
        form.save();
        viewModel.show(viewModel.getEntries().get(1));
        assertEquals("Mails", text("Name").getValue());
        server.remove().run();

        assertEquals("Mails", names().get(0));
        assertEquals("Newsletter", text("Name").getValue());
        assertEquals("No changes", status());
    }

    @Test
    @DisplayName("the server answers as chosen: a wrong password stands at its field, nobody above the buttons")
    void serverAnswers() {
        viewModel.setServerAnswer(ServerAnswer.WRONG_PASSWORD);
        text("Name").setValue("Mails");
        form.save();
        server.remove().run();
        assertEquals(List.of("was not accepted by the server"), messages("Password"));
        assertEquals(List.of("Password"), listed());
        assertEquals("Mail dispatch", names().get(0), "the server did not take it");
        assertEquals("Changed: Name", status());

        viewModel.setServerAnswer(ServerAnswer.NOBODY);
        form.save();
        server.remove().run();
        assertEquals(List.of(), messages("Password"));
        assertEquals("Not saved: No server answers at this host and port.", notice());

        viewModel.setServerAnswer(ServerAnswer.DONE);
        form.save();
        server.remove().run();
        assertEquals("Mails", names().get(0));
        assertEquals("", notice());
    }

    @Test
    @DisplayName("without its footer each right value goes into the record by itself, and the page says which was last")
    void appliedAtOnce() {
        form.setFooterVisible(false);
        assertEquals("Nothing applied yet", viewModel.lastAppliedProperty().get());
        text("Host").setValue("://");
        text("Name").setValue("Mails");
        assertEquals("Mails", names().get(0));
        assertEquals("Applied last: Name, Mails", viewModel.lastAppliedProperty().get());
        encryption().setValue("SSL/TLS");
        assertEquals("Applied last: Port, 465", viewModel.lastAppliedProperty().get());
        ((PasswordInput) input("Password")).setValue("sample-000");
        assertEquals("Applied last: Password", viewModel.lastAppliedProperty().get(), "what it is stays unsaid");
        ((SwitchInput) input("The server asks for a sign-in")).setValue(false);
        assertEquals("Applied last: Password, empty", viewModel.lastAppliedProperty().get());
        ((SwitchInput) input("The server asks for a sign-in")).setValue(true);
        text("Host").setValue("mail.example.org");
        text("Sender's name").setValue("Example");
        text("Address").setValue("mail@example.org");
        text("User name").setValue("mails");
        text("Answers go to").setValue("office@example.org");
        assertEquals(new MailConnection("Mails", "mail.example.org", 465, "SSL/TLS", true, "mails", "sample-000",
                "Example", "mail@example.org", "office@example.org", Map.of()),
                viewModel.getEntries().get(0).getRecord());
        assertTrue(server.isEmpty());

        text("Answers go to").setValue("office");
        ((SwitchInput) input("The server asks for a sign-in")).setValue(false);
        viewModel.show(viewModel.getEntries().get(1));
        assertEquals(List.of(), asked);
        assertEquals(new MailConnection("Mails", "mail.example.org", 465, "SSL/TLS", false, "", "",
                "Example", "mail@example.org", "office@example.org", Map.of()),
                viewModel.getEntries().get(0).getRecord(), "the last right address");
    }

    @Test
    @DisplayName("a new mail server without the footer is stored with its first value, and named once it has a name")
    void newRecordAppliedAtOnce() {
        form.setFooterVisible(false);
        viewModel.showNew();
        text("Host").setValue("backup.example.org");
        assertEquals("New mail server", names().get(3));
        text("Name").setValue("Backup");
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals("Backup", names().get(3));
    }

    @Test
    @DisplayName("a test mail goes to the sender's address with what stands in the fields, and stores nothing")
    void testMail() {
        text("Address").setValue("office@example.org");
        button("form-action").fire();
        assertEquals("Send a test mail ...", status());
        server.remove().run();
        assertEquals("The test mail is on its way to office@example.org.", notice());
        assertEquals("Changed: Address", status());
        assertEquals("noreply@example.org", viewModel.getEntries().get(0).getRecord().senderMail());

        viewModel.setServerAnswer(ServerAnswer.WRONG_PASSWORD);
        button("form-action").fire();
        server.remove().run();
        assertEquals(List.of("was not accepted by the server"), messages("Password"));
        assertEquals("Send a test mail failed:", notice());
    }

    @Test
    @DisplayName("a host, a port and an address that cannot be right say why, and no encryption warns only")
    void rules() {
        Map<String, String> hosts = Map.of(
                "https://smtp.example.org/mail", "takes the name only: smtp.example.org",
                "smtp.example.org/mail", "takes no folder: smtp.example.org",
                "smtp example", "holds a character no host name has");
        text("Host").setValue("");
        form.save();
        assertEquals(List.of("is required"), messages("Host"));
        hosts.forEach((host, problem) -> {
            text("Host").setValue(host);
            assertEquals(List.of(problem), messages("Host"));
        });
        text("Host").setValue("fe80::1");
        assertEquals(List.of(), messages("Host"));

        NumberInput port = (NumberInput) input("Port");
        for (String number : List.of("0", "65536")) {
            port.setValue(number);
            assertEquals(List.of("must be a whole number from 1 to 65535"), messages("Port"));
        }
        port.setValue("65535");
        assertEquals(List.of(), messages("Port"));

        text("Answers go to").setValue("office");
        assertEquals(List.of("is no e-mail address"), messages("Answers go to"));
        text("Answers go to").setValue("");
        assertEquals(List.of(), messages("Answers go to"));

        encryption().setValue("None");
        assertEquals(List.of("sends passwords and mails readable for anyone"), messages("Encryption"));
        form.save();
        server.remove().run();
        assertTrue(status().endsWith(", 1 warning"), status());
    }

    @Test
    @DisplayName("without a sign-in its fields are gone and nothing of them is stored")
    void withoutSignIn() {
        ((SwitchInput) input("The server asks for a sign-in")).setValue(false);
        assertFalse(field(form, "User name").isVisible());
        assertFalse(field(form, "Password").isVisible());
        form.save();
        server.remove().run();
        MailConnection stored = viewModel.getEntries().get(0).getRecord();
        assertEquals("", stored.user());
        assertEquals("", stored.password());
    }

    @Test
    @DisplayName("the same form in a dialog makes a new mail server, which stands in the list once it is stored")
    void newRecordInADialog() throws Exception {
        onFxThread(() -> {
            Form inTheWindow = form;
            text("Name").setValue("Mails");
            FormDialog dialog = viewModel.newDialog(null);
            assertEquals("New mail connection", dialog.getTitle());
            form = dialog.getForm();
            form.applyCss();
            assertEquals("Create connection", button("form-save").getText());
            button("form-save").fire();
            assertEquals(List.of("Name", "Host", "User name", "Password", "Address"), listed());

            text("Name").setValue("Backup");
            text("Host").setValue("backup.example.org");
            ((SwitchInput) input("The server asks for a sign-in")).setValue(false);
            text("Address").setValue("backup@example.org");
            viewModel.setServerAnswer(ServerAnswer.NOBODY);
            button("form-save").fire();
            server.remove().run();
            assertEquals("Not saved: No server answers at this host and port.", notice());
            assertFalse(dialog.isSaved());
            assertEquals(3, names().size());

            viewModel.setServerAnswer(ServerAnswer.DONE);
            button("form-save").fire();
            server.remove().run();
            assertTrue(dialog.isSaved());
            assertEquals("Backup", names().get(3));

            text("Name").setValue("Backup 2");
            form.save();
            server.remove().run();
            assertEquals(List.of("Mail dispatch", "Newsletter", "Printers in the office", "Backup 2"), names(),
                    "the same one, stored again");

            form = inTheWindow;
            assertEquals("Changed: Name", status(), "the form in the window is another");
            assertSame(viewModel.getEntries().get(0), viewModel.shownProperty().get());
        });
    }

    // --- Support -------------------------------------------------------------------------------------

    /** What listeners threw during a change, which JavaFX hands to the thread in place of the caller. */
    private static List<Throwable> failuresOf(Runnable change) {
        List<Throwable> failures = new ArrayList<>();
        Thread thread = Thread.currentThread();
        Thread.UncaughtExceptionHandler before = thread.getUncaughtExceptionHandler();
        thread.setUncaughtExceptionHandler((failing, failure) -> failures.add(failure));
        try {
            change.run();
        } finally {
            thread.setUncaughtExceptionHandler(before);
        }
        return failures;
    }

    /** Runs an action where a window has to be made even when it is never shown, and waits for it. */
    private static void onFxThread(Runnable action) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                action.run();
                done.complete(null);
            } catch (Throwable failure) {
                done.completeExceptionally(failure);
            }
        });
        done.get(10, TimeUnit.SECONDS);
    }

    private List<String> messages(String label) {
        return field(form, label).getMessages().stream().map(FieldMessage::text).toList();
    }

    /** The fields the form lists as wrong above its footer. */
    private List<String> listed() {
        return form.lookupAll(".form-notice-link").stream().map(link -> ((Labeled) link).getText()).toList();
    }

    /** What the form says above its footer, without the fields after it. */
    private String notice() {
        return form.lookup(".form-notice").isVisible()
                ? ((Labeled) form.lookup(".form-notice-text")).getText() : "";
    }

    private List<String> names() {
        return viewModel.getEntries().stream().map(entry -> entry.nameProperty().getValue()).toList();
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
