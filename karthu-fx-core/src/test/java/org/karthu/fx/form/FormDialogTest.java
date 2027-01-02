package org.karthu.fx.form;

import javafx.beans.property.SimpleStringProperty;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.altKeyPressed;
import static org.karthu.fx.form.FormTestSupport.controlKeyPressed;
import static org.karthu.fx.form.FormTestSupport.keyPressed;
import static org.karthu.fx.form.FormTestSupport.shortcutKeyPressed;

/**
 * A form in a window of its own: what the window takes from its owner, what its two buttons and its keys do, and when
 * it closes. The window is made on the JavaFX Application Thread and never shown: its events are fired at it, a
 * stand-in counts how often it was closed, and another answers the question before the reader leaves changes.
 */
class FormDialogTest {

    private final List<LeaveQuestion.Request> questions = new ArrayList<>();
    private final Deque<Choice> choices = new ArrayDeque<>();
    private final List<String> stored = new ArrayList<>();
    private Form form;
    private FormEntry<String> name;
    private FormEntry<String> mail;
    private Stage owner;
    private FormDialog dialog;
    private FormReader reader;
    private CompletableFuture<FormAnswer> server;
    /** How often the dialog closed its window. */
    private int closed;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createDialog() throws InterruptedException {
        onFxThread(() -> {
            form = new Form();
            FormSection section = form.addSection("User");
            name = section.add("Name", 6, new TextInput()).required().help("The name to sign in with.");
            mail = section.add("Mail", 6, new TextInput());
            form.setOnSave(() -> {
                stored.add(name.getValue() + " " + mail.getValue());
                server = new CompletableFuture<>();
                return server;
            });
            form.setLeaveQuestion(request -> {
                questions.add(request);
                return choices.remove();
            });
            form.openNew(() -> { });
            owner = new Stage();
            owner.getIcons().add(new WritableImage(16, 16));
            dialog = new FormDialog(owner, "New user", form);
            dialog.setSaveText("Create user");
            dialog.setCloser(() -> closed++);
            reader = new FormReader(dialog);
            fire(WindowEvent.WINDOW_SHOWING);
        });
    }

    // --- The window ----------------------------------------------------------------------------------

    @Test
    @DisplayName("the window is themed, holds its owner back, takes its icons and can be made larger")
    void window() throws InterruptedException {
        onFxThread(() -> {
            Stage window = dialog.getStage();
            assertSame(owner, window.getOwner());
            assertEquals(Modality.WINDOW_MODAL, window.getModality());
            assertEquals(owner.getIcons(), window.getIcons());
            assertTrue(window.isResizable());
            Scene themed = new Scene(new Label());
            ThemeManager.apply(themed);
            assertEquals(themed.getStylesheets(), window.getScene().getStylesheets());
            assertTrue(window.getScene().getRoot().getStyleClass().contains("form-dialog"));
            assertSame(form, dialog.getForm());

            assertEquals("New user", window.getTitle());
            dialog.setTitle("Neuer Benutzer");
            assertEquals("Neuer Benutzer", window.getTitle());

            assertThrows(NullPointerException.class, () -> new FormDialog(owner, null, form));
            assertThrows(NullPointerException.class, () -> new FormDialog(owner, "New user", null));
            assertNull(new FormDialog(null, "New user", new Form()).getStage().getOwner());
        });
    }

    @Test
    @DisplayName("by itself it is as large as its fields need, or as large as the application says")
    void size() throws InterruptedException {
        onFxThread(() -> {
            Region root = (Region) dialog.getStage().getScene().getRoot();
            double width = root.prefWidth(-1);
            double height = root.prefHeight(width);
            root.resize(width, height);
            reader.layOut();
            ScrollPane fields = reader.scroll();
            assertTrue(fields.getContent().getLayoutBounds().getHeight() <= fields.getViewportBounds().getHeight(),
                    "the fields have to be scrolled");

            Stage window = dialog.getStage();
            assertEquals(Math.max(width, window.getMinWidth()), window.getWidth(), "as wide as its content");
            assertEquals(Math.max(root.prefHeight(window.getWidth()), window.getMinHeight()), window.getHeight(),
                    "as high as its content");
            dialog.setPrefSize(640, 480);
            assertEquals(640, dialog.getStage().getWidth());
            assertEquals(480, dialog.getStage().getHeight());
            assertTrue(dialog.getStage().getMinWidth() <= 640);
            assertTrue(dialog.getStage().getMinHeight() > 0);
        });
    }

    @Test
    @DisplayName("it opens with the cursor in the first field, also when it opens again with another record")
    void firstField() throws InterruptedException {
        onFxThread(() -> {
            assertSame(reader.field("Name"), reader.scene().getFocusOwner());
            reader.type("Mail", "anna@example.org");
            form.openNew(() -> { });
            fire(WindowEvent.WINDOW_SHOWING);
            assertSame(reader.field("Name"), reader.scene().getFocusOwner());
        });
    }

    @Test
    @DisplayName("with tabs it opens on the first with the cursor in its first field, and too early a save marks them")
    void tabs() throws InterruptedException {
        onFxThread(() -> {
            Form tabbed = new Form();
            tabbed.addTab("Person").addSection("").add("Mail", 6, new TextInput()).required();
            FormEntry<String> role = tabbed.addTab("Rights").addSection("").add("Role", 6, new TextInput())
                    .error(text -> text.equals("king") ? "is no role" : null);
            tabbed.setOnSave(form.getOnSave());
            tabbed.openNew(() -> role.setValue("king"));
            dialog = new FormDialog(owner, "New user", tabbed);
            dialog.setSaveText("Create user");
            dialog.setCloser(() -> closed++);
            reader = new FormReader(dialog);
            fire(WindowEvent.WINDOW_SHOWING);
            assertEquals(List.of("[Person] *", "Rights"), reader.tabs());
            assertSame(reader.field("Mail"), reader.scene().getFocusOwner());

            reader.saveButton().fire();
            assertEquals(List.of("[Person] 1", "Rights 1"), reader.tabs());
            assertEquals("Not saved yet, please check: Person: [Mail] Rights: [Role]", reader.notice());
            assertEquals(0, closed);

            reader.link("Role").fire();
            assertEquals("Rights", reader.frontTab());
            reader.press("Role", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, closed, "nothing was typed on any tab");

            tabbed.openNew(() -> { });
            fire(WindowEvent.WINDOW_SHOWING);
            assertEquals(List.of("[Person] *", "Rights"), reader.tabs());
            assertSame(reader.field("Mail"), reader.scene().getFocusOwner());
        });
    }

    // --- The buttons ---------------------------------------------------------------------------------

    @Test
    @DisplayName("Cancel stands in place of Discard, beside the button with the application's text")
    void buttons() throws InterruptedException {
        onFxThread(() -> {
            assertEquals(List.of(), reader.nodes("form-discard"));
            assertEquals("Cancel", cancelButton().getText());
            assertEquals("Create user", reader.saveButton().getText());
            assertTrue(cancelButton().getBoundsInParent().getMaxX() < reader.saveButton().getLayoutX());
            assertTrue(cancelButton().getWidth() >= 80, "as wide as any button there");
            assertFalse(cancelButton().isCancelButton() || cancelButton().isDefaultButton());
            assertFalse(reader.saveButton().isDefaultButton());

            form.getTexts().setCancelText("Abbrechen");
            dialog.setSaveText("Benutzer anlegen");
            assertEquals("Abbrechen", cancelButton().getText());
            assertEquals("Benutzer anlegen", reader.saveButton().getText());
            dialog.setSaveText(null);
            assertEquals("Save", reader.saveButton().getText());
            form.getTexts().setSaveText("Speichern");
            assertEquals("Speichern", reader.saveButton().getText());
        });
    }

    @Test
    @DisplayName("both buttons can be pressed from the start: the main one answers with what is missing")
    void neverGrey() throws InterruptedException {
        onFxThread(() -> {
            assertFalse(cancelButton().isDisabled());
            assertFalse(reader.saveButton().isDisabled());
            reader.saveButton().fire();
            assertEquals("Not saved yet, please check: [Name]", reader.notice());
            assertEquals(List.of(), stored);
            assertEquals(0, closed);

            form.open(() -> name.setValue("anna"));
            assertFalse(cancelButton().isDisabled(), "also in a stored record nobody changed");
            assertTrue(reader.saveButton().isDisabled(), "there is nothing to save");
            reader.type("Mail", "anna@example.org");
            reader.type("Mail", "");
            assertFalse(cancelButton().isDisabled());
        });
    }

    @Test
    @DisplayName("Cancel closes at once and asks nothing, whatever was typed, and the record is as it was")
    void cancel() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            cancelButton().fire();
            assertEquals(1, closed);
            assertEquals(List.of(), questions);
            assertEquals(List.of(), stored);
            assertFalse(dialog.isSaved());
            assertEquals("", name.getValue());

            fire(WindowEvent.WINDOW_SHOWING);
            cancelButton().fire();
            assertEquals(2, closed, "nothing typed");
        });
    }

    // --- Without Save --------------------------------------------------------------------------------

    @Test
    @DisplayName("a record nobody may change has Close in place of both buttons, at the end of the footer")
    void readOnly() throws InterruptedException {
        onFxThread(() -> {
            form.setReadOnly(true);
            form.open(() -> name.setValue("anna"));
            fire(WindowEvent.WINDOW_SHOWING);
            reader.layOut();
            Region footer = (Region) reader.node("form-footer");
            assertTrue(footer.isVisible() && footer.isManaged(), "also without an action");
            assertFalse(reader.saveButton().isVisible());
            assertTrue(cancelButton().isVisible());
            assertEquals("Close", cancelButton().getText());
            assertFalse(cancelButton().isDisabled());
            assertTrue(cancelButton().getWidth() >= 80, "as wide as any button there");
            assertEquals(footer.getWidth() - footer.getInsets().getRight(),
                    cancelButton().getBoundsInParent().getMaxX(), 1);
            assertEquals("", reader.status());
            assertSame(reader.field("Name"), reader.scene().getFocusOwner(), "whose text can be marked and copied");
            form.getTexts().setCloseText("Schliessen");
            assertEquals("Schliessen", cancelButton().getText());

            cancelButton().fire();
            assertEquals(1, closed);
            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            assertEquals(2, closed);
            fire(WindowEvent.WINDOW_CLOSE_REQUEST);
            assertEquals(3, closed);
            assertEquals(List.of(), questions);
            assertFalse(dialog.isSaved());

            form.setReadOnly(false);
            reader.layOut();
            assertEquals("Cancel", cancelButton().getText());
            assertTrue(reader.saveButton().isVisible());
            assertTrue(cancelButton().getBoundsInParent().getMaxX() < reader.saveButton().getLayoutX());

            reader.type("Name", "berta");
            form.setReadOnly(true);
            cancelButton().fire();
            assertEquals(4, closed);
            assertEquals("berta", name.getValue(), "closing takes nothing back, as Escape does not");
        });
    }

    @Test
    @DisplayName("Close stands beside an action, and waits for no answer to it")
    void readOnlyWithAction() throws InterruptedException {
        onFxThread(() -> {
            form.setReadOnly(true);
            form.addAction("Send an invitation", CompletableFuture::new).getButton().fire();
            reader.layOut();
            Button action = (Button) reader.node("form-action");
            assertTrue(cancelButton().isVisible());
            assertTrue(action.getBoundsInParent().getMaxX() < cancelButton().getLayoutX());
            cancelButton().fire();
            assertEquals(1, closed);
        });
    }

    @Test
    @DisplayName("a form whose changes apply at once has no buttons: closing applies the field and asks nothing")
    void appliedAtOnce() throws InterruptedException {
        onFxThread(() -> {
            List<String> applied = new ArrayList<>();
            form.setOnApplied(entry -> applied.add(entry.getLabel() + "=" + entry.getValue()));
            cancelButton().requestFocus();
            form.setFooterVisible(false);
            assertSame(reader.field("Name"), reader.scene().getFocusOwner(), "the button that had it is gone");
            form.open(() -> name.setValue("anna"));
            fire(WindowEvent.WINDOW_SHOWING);
            assertFalse(reader.node("form-footer").isVisible());
            assertFalse(reader.node("form-footer").isManaged());

            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, closed);
            assertFalse(dialog.isSaved(), "nothing was changed");

            reader.type("Name", "berta");
            reader.field("Mail").requestFocus();
            assertEquals(List.of("Name=berta"), applied);
            assertTrue(dialog.isSaved());
            assertEquals(1, closed, "the reader goes on");

            fire(WindowEvent.WINDOW_SHOWING);
            assertFalse(dialog.isSaved());
            reader.type("Mail", "berta@example.org");
            reader.press("Mail", keyPressed(KeyCode.ESCAPE));
            assertEquals(List.of("Name=berta", "Mail=berta@example.org"), applied);
            assertEquals(2, closed);
            assertTrue(dialog.isSaved());

            fire(WindowEvent.WINDOW_SHOWING);
            reader.type("Name", "");
            fire(WindowEvent.WINDOW_CLOSE_REQUEST);
            assertEquals(3, closed);
            assertEquals(2, applied.size(), "a name is required");
            assertFalse(dialog.isSaved());
            assertEquals(List.of(), questions);
            assertEquals(List.of(), stored);
        });
    }

    @Test
    @DisplayName("a value the application failed to take is not saved, and one without a handler is")
    void notApplied() throws InterruptedException {
        onFxThread(() -> {
            form.setFooterVisible(false);
            form.open(() -> name.setValue("anna"));
            fire(WindowEvent.WINDOW_SHOWING);
            form.setOnApplied(entry -> {
                throw new IllegalStateException("no room on the disk");
            });
            mail.setValue("anna@example.org");
            assertEquals(List.of("could not be applied"), reader.messages("Mail"));
            assertFalse(dialog.isSaved());
            form.setOnApplied(null);
            mail.setValue("anna@example.com");
            assertEquals(List.of(), reader.messages("Mail"));
            assertTrue(dialog.isSaved());
        });
    }

    // --- Saving --------------------------------------------------------------------------------------

    @Test
    @DisplayName("it closes once the record is saved, by the button or by Ctrl+S in a field, and says that it is")
    void saved() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.saveButton().fire();
            assertEquals(List.of("anna "), stored);
            assertEquals(0, closed);
            assertFalse(dialog.isSaved());
            server.complete(FormAnswer.done());
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());

            form.openNew(() -> { });
            fire(WindowEvent.WINDOW_SHOWING);
            assertFalse(dialog.isSaved(), "the next record is not");
            reader.type("Name", "berta");
            reader.press("Mail", shortcutKeyPressed(KeyCode.S));
            server.complete(FormAnswer.done("Created."));
            assertEquals(List.of("anna ", "berta "), stored);
            assertEquals(2, closed);
            assertTrue(dialog.isSaved());
            assertEquals(List.of(), questions);
        });
    }

    @Test
    @DisplayName("an answer that is there at once closes it at once")
    void savedAtOnce() throws InterruptedException {
        onFxThread(() -> {
            form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
            reader.type("Name", "anna");
            form.save();
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());
        });
    }

    @Test
    @DisplayName("what the server refuses keeps it open, with the message at its field and the cursor there")
    void refused() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.type("Mail", "anna@example.org");
            reader.saveButton().fire();
            server.complete(FormAnswer.failed(name, "is taken already"));
            assertEquals(0, closed);
            assertFalse(dialog.isSaved());
            assertEquals(List.of("is taken already"), reader.messages("Name"));
            assertSame(reader.field("Name"), reader.scene().getFocusOwner());

            reader.type("Name", "anna2");
            reader.saveButton().fire();
            server.complete(FormAnswer.done());
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());
        });
    }

    @Test
    @DisplayName("a save the reader cancels keeps it open with what was typed, unless they gave that up already")
    void cancelledSave() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.saveButton().fire();
            server.complete(FormAnswer.cancelled());
            assertEquals(0, closed);
            assertFalse(dialog.isSaved());
            assertEquals("anna", name.getValue());

            reader.saveButton().fire();
            cancelButton().fire();
            server.complete(FormAnswer.cancelled());
            assertEquals(1, closed);
            assertFalse(dialog.isSaved());
            assertEquals("", name.getValue());
            assertEquals(List.of(), questions);
        });
    }

    @Test
    @DisplayName("an action of the application closes nothing")
    void action() throws InterruptedException {
        onFxThread(() -> {
            CompletableFuture<FormAnswer> invitation = new CompletableFuture<>();
            FormAction invite = form.addAction("Send an invitation", () -> invitation);
            reader.type("Name", "anna");
            invite.getButton().fire();
            invitation.complete(FormAnswer.done());
            assertEquals(0, closed);
            assertFalse(dialog.isSaved());
        });
    }

    @Test
    @DisplayName("what was typed while the server saved is not lost: the reader is asked about it")
    void typedMeanwhile() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.saveButton().fire();
            reader.type("Mail", "anna@example.org");
            choices.add(Choice.KEEP_EDITING);
            server.complete(FormAnswer.done());
            assertEquals(1, questions.size());
            assertEquals(0, closed);
            assertTrue(dialog.isSaved());

            reader.saveButton().fire();
            server.complete(FormAnswer.done());
            assertEquals(List.of("anna ", "anna anna@example.org"), stored);
            assertEquals(1, closed);
        });
    }

    // --- Closing -------------------------------------------------------------------------------------

    @Test
    @DisplayName("Escape and the window's close button close at once as long as nothing was typed")
    void closeUnchanged() throws InterruptedException {
        onFxThread(() -> {
            reader.press("Mail", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, closed);
            assertTrue(fire(WindowEvent.WINDOW_CLOSE_REQUEST).isConsumed(), "the dialog closes the window, not JavaFX");
            assertEquals(2, closed);
            assertEquals(List.of(), questions);
            assertFalse(dialog.isSaved());

            reader.press("Mail", controlKeyPressed(KeyCode.ESCAPE));
            assertEquals(2, closed, "another key");
        });
    }

    @Test
    @DisplayName("with something typed both ask first, and Save has the text of the main button")
    void closeChanged() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            choices.addAll(Arrays.asList(Choice.KEEP_EDITING, Choice.DISCARD));
            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, questions.size());
            assertEquals("Create user", questions.getFirst().saveText());
            assertEquals("Discard", questions.getFirst().discardText());
            assertSame(dialog.getStage(), questions.getFirst().owner());
            assertEquals(0, closed);
            assertEquals("anna", reader.text("Name"));

            fire(WindowEvent.WINDOW_CLOSE_REQUEST);
            assertEquals(2, questions.size());
            assertEquals(1, closed);
            assertEquals(List.of(), stored);
            assertFalse(dialog.isSaved());
        });
    }

    @Test
    @DisplayName("Save in the question saves and closes; with a field that is wrong the dialog stays")
    void saveInTheQuestion() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Mail", "anna@example.org");
            choices.addAll(Arrays.asList(Choice.SAVE, Choice.SAVE));
            fire(WindowEvent.WINDOW_CLOSE_REQUEST);
            assertEquals("Not saved yet, please check: [Name]", reader.notice());
            assertEquals(0, closed);

            reader.type("Name", "anna");
            fire(WindowEvent.WINDOW_CLOSE_REQUEST);
            server.complete(FormAnswer.done());
            assertEquals(List.of("anna anna@example.org"), stored);
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());
        });
    }

    @Test
    @DisplayName("while the server is asked every way to close waits for the answer, which says what was stored")
    void closeWhileSaving() throws InterruptedException {
        onFxThread(() -> {
            List<Runnable> ways = List.of(() -> cancelButton().fire(), () -> fire(WindowEvent.WINDOW_CLOSE_REQUEST),
                    () -> reader.press("Name", keyPressed(KeyCode.ESCAPE)));
            for (int i = 0; i < ways.size(); i++) {
                form.openNew(() -> { });
                fire(WindowEvent.WINDOW_SHOWING);
                reader.type("Name", "anna");
                reader.saveButton().fire();
                ways.get(i).run();
                assertEquals(i, closed);
                server.complete(FormAnswer.done());
                assertEquals(i + 1, closed);
                assertTrue(dialog.isSaved());
            }
            assertEquals(List.of(), questions);
        });
    }

    @Test
    @DisplayName("Cancel while the server is asked gives up what was typed since as well")
    void cancelWhileSaving() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.saveButton().fire();
            cancelButton().fire();
            reader.type("Mail", "anna@example.org");
            server.complete(FormAnswer.done());
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());
            assertEquals(List.of(), questions);
            assertEquals("", mail.getValue());
        });
    }

    @Test
    @DisplayName("Cancel while the server is asked closes also when it refuses; Escape asks then")
    void refusedWhileClosing() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.saveButton().fire();
            cancelButton().fire();
            reader.type("Mail", "anna@example.org");
            server.complete(FormAnswer.failed(name, "is taken already"));
            assertEquals(1, closed);
            assertFalse(dialog.isSaved());
            assertEquals(List.of(), questions);

            form.openNew(() -> { });
            reader.type("Name", "anna");
            reader.saveButton().fire();
            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            choices.add(Choice.KEEP_EDITING);
            server.complete(FormAnswer.failed(name, "is taken already"));
            assertEquals(1, questions.size());
            assertEquals(1, closed);
            assertEquals(List.of("is taken already"), reader.messages("Name"));
        });
    }

    @Test
    @DisplayName("a second dialog around the same form is refused, and the first one keeps it")
    void anotherDialog() throws InterruptedException {
        onFxThread(() -> {
            form.openNew(() -> { });
            IllegalStateException refused = assertThrows(IllegalStateException.class,
                    () -> new FormDialog(owner, "Another user", form));
            assertEquals("the form stands in a dialog already, which can be shown again after another record was "
                    + "opened", refused.getMessage());
            assertSame(reader.scene(), form.getScene());
            assertEquals("New user", dialog.getTitle());

            reader.type("Name", "anna");
            reader.saveButton().fire();
            server.complete(FormAnswer.done());
            assertEquals(1, closed);
            assertTrue(dialog.isSaved());
        });
    }

    // --- Keys ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("Enter in a field does nothing")
    void enter() throws InterruptedException {
        onFxThread(() -> {
            reader.type("Name", "anna");
            reader.press("Name", keyPressed(KeyCode.ENTER));
            assertEquals(List.of(), stored);
            assertEquals(0, closed);
        });
    }

    @Test
    @DisplayName("Escape first closes the help that is open, and the next one the dialog")
    void escapeInAHelp() throws InterruptedException {
        onFxThread(() -> {
            reader.press("Name", keyPressed(KeyCode.F1));
            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            assertEquals(0, closed);
            reader.press("Name", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, closed);
        });
    }

    @Test
    @DisplayName("Escape first closes the calendar that is open, and the next one the dialog")
    void escapeInACalendar() throws InterruptedException {
        onFxThread(() -> {
            Form dated = new Form();
            CalendarWithoutWindow input = new CalendarWithoutWindow();
            dated.addSection("User").add("Until", 6, input);
            FormDialog around = new FormDialog(owner, "New user", dated);
            around.setCloser(() -> closed++);
            FormReader until = new FormReader(around);
            until.press("Until", altKeyPressed(KeyCode.DOWN));
            assertTrue(input.open);
            until.press("Until", keyPressed(KeyCode.ESCAPE));
            assertFalse(input.open);
            assertEquals(0, closed);
            until.press("Until", keyPressed(KeyCode.ESCAPE));
            assertEquals(1, closed);
        });
    }

    @Test
    @DisplayName("Escape closes the dialog from every kind of field")
    void escapeInEveryField() throws InterruptedException {
        onFxThread(() -> {
            Form every = new Form();
            every.setLeaveQuestion(request -> Choice.KEEP_EDITING);
            FormSection section = every.addSection("Every kind");
            ComboInput<String> combo = new ComboInput<>();
            combo.getItems().setAll("one", "two");
            Map<String, FormInput<?>> inputs = Map.of("Password", new PasswordInput(), "Number", new NumberInput(),
                    "Choice", combo, "Suggestion", new EditableComboInput(), "Text", new TextAreaInput(),
                    "Folder", new PathInput(), "Date", new DateInput(), "Schedule", new CronInput(),
                    "Switch", new SwitchInput(),
                    "Own", new NodeInput<>(new Button("Choose ..."), new SimpleStringProperty("")));
            inputs.forEach((label, input) -> section.add(label, 6, input));
            FormDialog around = new FormDialog(owner, "Every kind", every);
            around.setCloser(() -> closed++);
            FormReader all = new FormReader(around);
            inputs.keySet().forEach(label -> {
                closed = 0;
                all.press(label, keyPressed(KeyCode.ESCAPE));
                assertEquals(1, closed, label);
            });
        });
    }

    // --- Support -------------------------------------------------------------------------------------

    /** A date input that opens no window for its calendar, as that needs a shown one. */
    private static final class CalendarWithoutWindow extends DateInput {

        private boolean open;

        @Override
        void showCalendarWindow() {
            open = true;
        }

        @Override
        void hideCalendarWindow() {
            open = false;
        }
    }

    private Button cancelButton() {
        Node found = form.lookup(".form-cancel");
        assertNotNull(found);
        return (Button) found;
    }

    /** Has the window hear what JavaFX tells it while it opens and closes. */
    private WindowEvent fire(EventType<WindowEvent> type) {
        WindowEvent[] heard = new WindowEvent[1];
        Stage window = dialog.getStage();
        WindowEvent event = new WindowEvent(window, type);
        window.addEventHandler(type, last -> heard[0] = last);
        window.fireEvent(event);
        return heard[0];
    }

    private static void onFxThread(Runnable action) throws InterruptedException {
        FormTestSupport.onFxThread(action);
    }
}
