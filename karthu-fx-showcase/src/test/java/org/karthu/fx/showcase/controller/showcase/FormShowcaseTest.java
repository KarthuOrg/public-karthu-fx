package org.karthu.fx.showcase.controller.showcase;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.LeaveQuestion;
import org.karthu.fx.showcase.viewmodel.ServerAnswer;
import org.karthu.fx.theme.ThemeManager;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The page of the form in the group <i>Form Inputs</i>, loaded from its FXML and laid out with the theme in a scene
 * that is never shown: the list of records, the form beside it, and what choosing another record does to it.
 */
class FormShowcaseTest {

    /** What the pretended server has yet to do, whose time it is when a test says so. */
    private final List<Runnable> serverWork = new ArrayList<>();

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

    @Test
    @DisplayName("the form shows the record marked in the list, with its sections and its footer whole")
    void listAndForm() throws IOException {
        Parent root = layOut();
        Form form = form(root);

        ListView<?> records = records(root);
        assertEquals(3, records.getItems().size());
        assertEquals(0, records.getSelectionModel().getSelectedIndex());
        assertEquals("Mail dispatch", text(form, "Name"));
        assertEquals(List.of("Server", "Sign-in", "Sender"), form.lookupAll(".form-section-title").stream()
                .map(title -> ((Label) title).getText()).toList());

        Node footer = form.lookup(".form-footer");
        double bottom = footer.localToScene(footer.getBoundsInLocal()).getMaxY();
        assertTrue(bottom <= form.localToScene(form.getBoundsInLocal()).getMaxY() + 0.5, "the footer is cut off");
    }

    @Test
    @DisplayName("the page also loads as the showcase loads it, with a server that has a time of its own")
    void asInTheShowcase() throws IOException {
        Parent root = FXMLLoader.load(page());
        root.applyCss();
        assertEquals(3, ((ComboBox<?>) root.lookup("#example")).getItems().size());
    }

    @Test
    @DisplayName("the switch gives the form a narrow place, where the texts go above the fields, and back")
    void narrowPlace() throws IOException {
        Parent root = layOut();
        Form form = form(root);
        double wide = form.getWidth();
        assertTrue(place(title(form)).getMaxX() < place(row(form, "Host")).getMinX(), "beside the fields");

        ToggleSwitch narrow = (ToggleSwitch) root.lookup("#narrowPlace");
        narrow.setSelected(true);
        root.layout();
        assertTrue(form.getWidth() < 430, "wide as " + form.getWidth());
        assertTrue(place(title(form)).getMaxY() < place(row(form, "Name")).getMinY(), "above the fields");
        assertTrue(place(row(form, "Host")).getMaxY() < place(row(form, "Port")).getMinY(), "one below the other");

        narrow.setSelected(false);
        root.layout();
        assertEquals(wide, form.getWidth());
    }

    @Test
    @DisplayName("the list of the records ends where the form ends")
    void listEndsWithTheForm() throws IOException {
        Parent root = layOut();
        ListView<?> records = records(root);
        // Its own height: in a wide font its scroll bar draws a pixel beyond it.
        assertEquals(place(form(root)).getMaxY(), records.localToScene(records.getLayoutBounds()).getMaxY(), 0.5);
    }

    @Test
    @DisplayName("choosing another record opens it, New mail server opens an empty one, which the list marks")
    void chooseAndNew() throws Exception {
        Parent root = layOut();
        Form form = form(root);

        choose(root, 1);
        assertEquals("Newsletter", text(form, "Name"));
        assertFalse(form.isChanged());

        newButton(root).fire();
        newButton(root).fire();
        awaitFxThread();
        assertEquals("", text(form, "Name"));
        assertEquals("Not saved yet", ((Label) form.lookup(".form-status")).getText());
        assertEquals(4, records(root).getItems().size());
        assertEquals(3, records(root).getSelectionModel().getSelectedIndex());

        choose(root, 2);
        assertEquals("Printers in the office", text(form, "Name"));
        assertEquals(3, records(root).getItems().size());
        assertEquals(2, records(root).getSelectionModel().getSelectedIndex());
    }

    @Test
    @DisplayName("a button beside it opens the same form in a dialog, with its text whole")
    void newInADialog() throws IOException {
        Parent root = layOut();
        Button button = button(root, "New in a dialog");
        assertNotNull(button.getOnAction());
        assertEquals(newButton(root).getWidth(), button.getWidth());
        assertTrue(button.getWidth() >= button.prefWidth(-1), "its text is cut");
    }

    @Test
    @DisplayName("the list marks the record the form shows, also while the reader is asked and once they stay")
    void keepEditing() throws Exception {
        Parent root = layOut();
        Form form = form(root);
        List<Integer> marked = new ArrayList<>();
        form.setLeaveQuestion(request -> {
            marked.add(records(root).getSelectionModel().getSelectedIndex());
            return LeaveQuestion.Choice.KEEP_EDITING;
        });
        ((TextInputControl) row(form, "Name").getInput().getFocusTarget()).setText("Mails");
        choose(root, 1);
        assertEquals(List.of(0), marked);
        assertEquals(0, records(root).getSelectionModel().getSelectedIndex());
        assertEquals("Mails", text(form, "Name"));

        form.setLeaveQuestion(request -> LeaveQuestion.Choice.DISCARD);
        choose(root, 1);
        assertEquals(1, records(root).getSelectionModel().getSelectedIndex());
        assertEquals("Newsletter", text(form, "Name"));
    }

    @Test
    @DisplayName("what the pretended server answers is chosen above the example for all, at first that it is done")
    void serverAnswer() throws IOException {
        Parent root = layOut();
        ComboBox<?> answers = (ComboBox<?>) root.lookup("#serverAnswer");
        assertEquals(ServerAnswer.DONE, answers.getValue());
        assertEquals(List.of("Done", "Wrong password", "Nobody answers"),
                answers.getItems().stream().map(Object::toString).toList());
        assertEquals("Send a test mail", ((Button) form(root).lookup(".form-action")).getText());

        answers.getSelectionModel().select(2);
        ((ComboBox<?>) root.lookup("#example")).getSelectionModel().select(1);
        root.applyCss();
        assertEquals(ServerAnswer.NOBODY, answers.getValue());
        Button test = (Button) form(root).lookup(".form-action");
        assertEquals("Test connection", test.getText());
        test.fire();
        Node notice = form(root).lookup(".form-notice");
        assertFalse(notice.isVisible(), "the server has not answered yet");
        serverWork.removeFirst().run();
        assertTrue(notice.isVisible());
        assertEquals("Test connection failed: No server answers at this host and port.",
                ((Label) notice.lookup(".form-notice-text")).getText());
    }

    @Test
    @DisplayName("the choice brings the form with tabs, its records and its button, and keeps the other's state")
    void otherExample() throws Exception {
        Parent root = layOut();
        Form mail = form(root);
        choose(root, 1);
        ComboBox<?> example = (ComboBox<?>) root.lookup("#example");
        assertEquals(List.of("Mail server", "SFTP connection", "User"),
                example.getItems().stream().map(Object::toString).toList());

        example.getSelectionModel().select(1);
        root.applyCss();
        root.layout();
        Form sftp = form(root);
        assertNotSame(mail, sftp);
        assertEquals("Supplier North", text(sftp, "Name"));
        assertEquals(3, records(root).getItems().size());
        assertEquals(List.of("Connection", "Files", "Schedule"), sftp.lookupAll(".form-tab-title").stream()
                .map(title -> ((Label) title).getText()).toList());
        assertEquals("New connection", ((Button) root.lookup("#newRecord")).getText());
        assertNotNull(button(root, "New in a dialog").getOnAction());
        assertEquals(place(sftp).getMaxY(), place(records(root)).getMaxY(), 0.5);

        example.getSelectionModel().select(0);
        root.applyCss();
        root.layout();
        assertSame(mail, form(root));
        assertEquals("Newsletter", text(mail, "Name"));
        assertEquals(1, records(root).getSelectionModel().getSelectedIndex());
    }

    @Test
    @DisplayName("the users are shown beside their list, and the one button for a new one opens a dialog")
    void users() throws Exception {
        Parent root = layOut();
        ((ComboBox<?>) root.lookup("#example")).getSelectionModel().select(2);
        root.applyCss();
        root.layout();
        Form form = form(root);
        assertEquals("Anna", text(form, "First name"));
        choose(root, 1);
        assertEquals("Ben", text(form, "First name"));
        assertEquals("New user", ((Button) root.lookup("#newRecord")).getText());
        assertFalse(root.lookup("#newRecordInDialog").isVisible(), "there is only the dialog");
        assertFalse(root.lookup("#newRecordInDialog").isManaged());

        ((ComboBox<?>) root.lookup("#example")).getSelectionModel().select(0);
        assertTrue(root.lookup("#newRecordInDialog").isVisible());
    }

    @Test
    @DisplayName("a switch shows the form read-only, another one without its footer, with what was applied last")
    void withoutSave() throws IOException {
        Parent root = layOut();
        Form form = form(root);
        ToggleSwitch readOnly = (ToggleSwitch) root.lookup("#readOnly");
        Label hint = (Label) root.lookup("#hint");
        assertTrue(hint.getText().startsWith("Change a field and save with Ctrl+S"));
        readOnly.setSelected(true);
        assertTrue(form.isReadOnly());
        assertTrue(hint.getText().startsWith("Every value can be read and copied"), "there is nothing to save");
        readOnly.setSelected(false);
        assertFalse(form.isReadOnly());
        assertTrue(hint.getText().startsWith("Change a field and save with Ctrl+S"));

        Label lastApplied = (Label) root.lookup("#lastApplied");
        assertFalse(lastApplied.isVisible());
        ((ToggleSwitch) root.lookup("#withoutFooter")).setSelected(true);
        assertFalse(form.isFooterVisible());
        assertTrue(lastApplied.isVisible());
        assertTrue(hint.getText().startsWith("Each right value applies by itself"));
        ((TextInputControl) row(form, "Name").getInput().getFocusTarget()).setText("Mails");
        assertEquals("Applied last: Name, Mails", lastApplied.getText());
    }

    @Test
    @DisplayName("the two switches are about the example that shows, and nobody makes a new record while read-only")
    void switchesOfTheExample() throws IOException {
        Parent root = layOut();
        Form mail = form(root);
        ToggleSwitch readOnly = (ToggleSwitch) root.lookup("#readOnly");
        ToggleSwitch withoutFooter = (ToggleSwitch) root.lookup("#withoutFooter");
        ComboBox<?> example = (ComboBox<?>) root.lookup("#example");
        readOnly.setSelected(true);
        withoutFooter.setSelected(true);
        assertTrue(root.lookup("#newRecord").isDisabled());
        assertTrue(root.lookup("#newRecordInDialog").isDisabled());

        example.getSelectionModel().select(2);
        root.applyCss();
        Form users = form(root);
        assertFalse(readOnly.isSelected());
        assertFalse(withoutFooter.isSelected());
        assertFalse(users.isReadOnly());
        assertTrue(users.isFooterVisible());
        assertFalse(root.lookup("#newRecord").isDisabled());
        withoutFooter.setSelected(true);
        assertFalse(users.isFooterVisible());
        assertEquals("Nothing applied yet", ((Label) root.lookup("#lastApplied")).getText());
        withoutFooter.setSelected(false);

        example.getSelectionModel().select(0);
        assertTrue(readOnly.isSelected());
        assertTrue(withoutFooter.isSelected());
        assertTrue(mail.isReadOnly());
        assertFalse(mail.isFooterVisible());
    }

    // --- Support -------------------------------------------------------------------------------------

    private static URL page() {
        URL page = FormShowcaseTest.class.getResource("/org/karthu/fx/showcase/showcase/form-showcase.fxml");
        assertNotNull(page);
        return page;
    }

    private Parent layOut() throws IOException {
        FXMLLoader loader = new FXMLLoader(page());
        loader.setControllerFactory(type -> new FormShowcaseController(serverWork::add));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        root.applyCss();
        root.resize(1100, 900);
        root.layout();
        return root;
    }

    private static Form form(Parent root) {
        return (Form) root.lookup(".form");
    }

    private static ListView<?> records(Parent root) {
        return (ListView<?>) root.lookup("#recordList");
    }

    /** Chooses a record as a click on it does, and waits until the page followed. */
    private static void choose(Parent root, int index) throws InterruptedException {
        records(root).getSelectionModel().select(index);
        awaitFxThread();
    }

    private static void awaitFxThread() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(done::countDown);
        assertTrue(done.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    private static Button newButton(Parent root) {
        return button(root, "New mail server");
    }

    private static Button button(Parent root, String text) {
        for (Node button : root.lookupAll(".button")) {
            if (button instanceof Button found && text.equals(found.getText())) {
                return found;
            }
        }
        throw new AssertionError("no button " + text);
    }

    private static String text(Form form, String label) {
        return ((TextInputControl) row(form, label).getInput().getFocusTarget()).getText();
    }

    private static FormField row(Form form, String label) {
        for (Node row : form.lookupAll(".form-field")) {
            if (((FormField) row).getLabel().equals(label)) {
                return (FormField) row;
            }
        }
        throw new AssertionError("no field " + label);
    }

    /** The title of the form's first section. */
    private static Node title(Form form) {
        return form.lookup(".form-section-title");
    }

    private static Bounds place(Node node) {
        return node.localToScene(node.getBoundsInLocal());
    }
}
