package org.karthu.fx.showcase.viewmodel;

import javafx.application.Platform;
import javafx.event.EventType;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.FieldMessage;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel.Entry;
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
 * The form of an SFTP connection as somebody fills it in, from a new connection to a stored one: three tabs, one
 * record. What is missing, where the focus goes and what the tabs say is read off the form as it stands there.
 */
class SftpFormTest {

    /** What the server has not done yet. */
    private final Deque<Runnable> server = new ArrayDeque<>();
    private FormShowcaseViewModel<SftpConnection> viewModel;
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
        viewModel = FormShowcaseViewModel.sftpConnections(server::add);
        form = viewModel.getForm();
        ThemeManager.apply(new Scene(form));
        form.resize(1000, 700);
        layOut();
    }

    @Test
    @DisplayName("from a new connection to a stored one")
    void newConnection() {
        viewModel.showNew();
        layOut();
        assertEquals("Not saved yet", status());
        assertEquals(List.of("Connection, Required fields are empty", "Files, Required fields are empty",
                "Schedule, Required fields are empty"), tabs());

        // Save at once says what is missing, tab by tab, and begins with the first.
        form.save();
        assertEquals("Not saved yet, please check: Connection: Name, Host, User name, Password, "
                + "Files: Remote folder, Local folder, Schedule: Times", notice());
        assertEquals(List.of("Connection, 4 errors", "Files, 2 errors", "Schedule, 1 error"), tabs());
        assertFocus("Name");

        type("Name", "Carrier West");
        type("Host", "sftp://files.example.org/out");
        assertEquals(List.of("takes the name only: files.example.org"), messages("Host"));
        type("Host", "files.example.org");
        type("User name", "carrier");

        // With a key there is no password to be asked for, and what belongs to the key shows in its place.
        choice("Sign in with").setValue(SftpForm.PRIVATE_KEY);
        layOut();
        assertFalse(row("Password").isVisible());
        type("Private key", "keys/id_ed25519.pub");
        assertEquals(List.of(), messages("Private key"), "still being filled in");
        type("Passphrase", "sample-321");
        assertEquals(List.of("is the public key, choose the file without .pub"), messages("Private key"));
        type("Private key", "keys/id_ed25519");
        assertEquals("Connection, 1 warning", tabs().getFirst(), "nobody checks the server's fingerprint");

        // The link leads to the field on its tab, and the keys back to where the cursor was.
        link("Times").fire();
        assertFocus("Times");
        type("Times", "0 5 * * *");
        press(KeyCode.PAGE_UP);
        assertFocus("Remote folder");
        type("Remote folder", "out");
        assertEquals(List.of("must start with /"), messages("Remote folder"));
        type("Remote folder", "/out");
        type("Local folder", "data/in/west");
        choice("Files fetched already").setValue(SftpForm.DELETE);
        assertEquals(List.of("cannot be fetched again after a failed import"), messages("Files fetched already"));
        press(KeyCode.PAGE_UP);
        assertFocus("Private key");
        assertTrue(notice().startsWith("All of it is right now: Connection: Name, "), notice());
        assertEquals(List.of("Connection, 1 warning", "Files, 1 warning", "Schedule"), tabs());

        click(tab("Files"));
        form.save();
        assertEquals("Saving ...", status());
        server.remove().run();

        assertTrue(status().endsWith(", 2 warnings"), status());
        assertEquals("", notice());
        assertFalse(form.isChanged());
        assertEquals("Files", front(), "the tab stays");
        Entry<SftpConnection> added = viewModel.getEntries().getLast();
        assertSame(added, viewModel.shownProperty().get());
        assertEquals(new SftpConnection("Carrier West", new SftpConnection.Server("files.example.org", 22),
                new SftpConnection.SignIn("carrier", SftpForm.PRIVATE_KEY, "", "keys/id_ed25519", "sample-321", ""),
                new SftpConnection.Advanced(30, 3, "UTF-8", false, "", null),
                new SftpConnection.Files("/out", "data/in/west", SftpForm.DELETE, "", "*", 0, false),
                new SftpConnection.Schedule(true, "0 5 * * *", 10, false, "")), added.getConnection());
    }

    @Test
    @DisplayName("a new connection has the cursor in its first field, also from another tab")
    void cursorInANewConnection() {
        click(tab("Files"));
        viewModel.showNew();
        layOut();
        assertEquals("Connection", front());
        assertFocus("Name");
        assertEquals("New connection", viewModel.getEntries().getLast().nameProperty().getValue());
    }

    @Test
    @DisplayName("Test connection asks for the tab Connection alone, and its answer leads to the field it is about")
    void testConnection() {
        click(tab("Files"));
        type("Remote folder", "out");
        type("Older than (minutes)", "");
        Button test = (Button) form.lookup(".form-action");
        assertEquals("Test connection", test.getText());
        test.fire();
        assertEquals("Test connection ...", status());
        server.remove().run();
        assertEquals("Connected to sftp.supplier-north.example.", notice());
        assertEquals("Files", front());
        assertEquals("Changed: Remote folder, Older than (minutes)", status(), "nothing is stored");

        viewModel.setServerAnswer(ServerAnswer.WRONG_PASSWORD);
        test.fire();
        server.remove().run();
        assertEquals("Test connection failed: Connection: Password", notice());
        assertEquals(List.of("Connection, 1 error", "Files, 2 errors", "Schedule"), tabs());
        assertFocus("Password");
        assertEquals(List.of("was not accepted by the server"), messages("Password"));

        choice("Sign in with").setValue(SftpForm.PRIVATE_KEY);
        type("Private key", "keys/id_ed25519");
        test.fire();
        server.remove().run();
        assertEquals(List.of("was not accepted by the server"), messages("Private key"));

        viewModel.setServerAnswer(ServerAnswer.NOBODY);
        test.fire();
        server.remove().run();
        assertEquals("Test connection failed: No server answers at this host and port.", notice());

        type("Host", "");
        test.fire();
        assertNull(server.poll());
        assertEquals("Fix this first, then press \"Test connection\" again: Connection: Host", notice());
    }

    @Test
    @DisplayName("every record comes out of the form as it went in")
    void recordsPassUnchanged() {
        for (Entry<SftpConnection> entry : viewModel.getEntries()) {
            SftpConnection before = entry.getConnection();
            viewModel.show(entry);
            assertEquals("No changes", status(), before.name());
            form.save();
            assertNull(server.poll(), "nothing to save");

            type("Name", before.name() + ", changed");
            form.save();
            server.remove().run();
            type("Name", before.name());
            form.save();
            server.remove().run();
            assertEquals(before, entry.getConnection());
        }
    }

    @Test
    @DisplayName("changes on several tabs are one change, which the tabs mark and Discard takes back")
    void oneRecord() {
        type("Host", "other.example.org");
        type("User name", "other");
        click(tab("Files"));
        type("File names", "*");
        click(tab("Schedule"));
        ((SwitchInput) row("Fetch by itself").getInput()).setValue(false);
        assertEquals("Changed: 4 fields in Connection, Files, Schedule", status());
        assertEquals(List.of("Connection, Changed, not saved yet", "Files, Changed, not saved yet",
                "Schedule, Changed, not saved yet"), tabs());

        ((Button) form.lookup(".form-discard")).fire();
        assertEquals("No changes", status());
        assertEquals(List.of("Connection", "Files", "Schedule"), tabs());
        assertEquals("Schedule", front());
        assertTrue(row("Times").isVisible());
    }

    @Test
    @DisplayName("the section of what is right for most servers is folded and says in a line what it holds")
    void advanced() {
        viewModel.show(viewModel.getEntries().get(1));
        assertEquals("Timeout 120 s, 3 retries, ISO-8859-1, through a proxy",
                form.lookupAll(".form-section-summary").stream().filter(Node::isVisible)
                        .map(summary -> ((Label) summary).getText()).findFirst().orElseThrow());
    }

    // --- Support -------------------------------------------------------------------------------------

    private void layOut() {
        form.applyCss();
        form.layout();
    }

    /** Goes into a field and types a text in place of the one that is there. */
    private void type(String label, String text) {
        TextInputControl field = (TextInputControl) row(label).getInput().getFocusTarget();
        field.requestFocus();
        assertSame(field, form.getScene().getFocusOwner(), label + " takes the focus");
        field.selectAll();
        field.replaceSelection(text);
        layOut();
    }

    private void press(KeyCode key) {
        form.getScene().getFocusOwner().fireEvent(
                new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, true, false, false));
        layOut();
    }

    private void click(Node node) {
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED)) {
            node.fireEvent(new MouseEvent(type, 2, 2, 2, 2, MouseButton.PRIMARY, 1, false, false, false, false,
                    type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null));
        }
        layOut();
    }

    private void assertFocus(String label) {
        assertSame(row(label).getInput().getFocusTarget(), form.getScene().getFocusOwner(), label);
    }

    /** What a screen reader says of each tab. */
    private List<String> tabs() {
        return form.lookupAll(".form-tabs .tab").stream()
                .map(tab -> (String) tab.queryAccessibleAttribute(AccessibleAttribute.TEXT)).toList();
    }

    private Node tab(String title) {
        return form.lookupAll(".form-tabs .tab").stream()
                .filter(tab -> ((Labeled) tab.lookup(".form-tab-title")).getText().equals(title))
                .findFirst().orElseThrow();
    }

    /** The title of the tab in front. */
    private String front() {
        return ((Labeled) form.lookup(".form-tabs .tab:selected .form-tab-title")).getText();
    }

    private String notice() {
        String said = form.lookup(".form-notice-box").getAccessibleText();
        return form.lookup(".form-notice").isVisible() ? said : "";
    }

    private Hyperlink link(String label) {
        return form.lookupAll(".form-notice-link").stream().map(Hyperlink.class::cast)
                .filter(link -> link.getText().equals(label)).findFirst().orElseThrow();
    }

    private String status() {
        return ((Label) form.lookup(".form-status")).getText();
    }

    private List<String> messages(String label) {
        return row(label).getMessages().stream().map(FieldMessage::text).toList();
    }

    @SuppressWarnings("unchecked")
    private ComboInput<String> choice(String label) {
        return (ComboInput<String>) row(label).getInput();
    }

    private FormField row(String label) {
        return form.lookupAll(".form-field").stream().map(FormField.class::cast)
                .filter(row -> row.getLabel().equals(label)).findFirst().orElseThrow();
    }
}
