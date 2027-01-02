package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A form for a reader who may look at a record and not change it: no input takes a change, nothing offers to save one,
 * and nobody is told to fill something in. What the application offers beside that stays.
 */
class FormReadOnlyTest {

    private final Form form = new Form();
    private final List<String> asked = new ArrayList<>();
    private FormSection section;
    private FormEntry<String> host;
    private FormEntry<String> user;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        section = form.addSection("Server");
        host = section.add("Host", 6, new TextInput()).required();
        user = section.add("User", 6, new TextInput());
        form.setOnSave(() -> {
            asked.add("save");
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        form.setLeaveQuestion(request -> {
            asked.add("leave");
            return Choice.KEEP_EDITING;
        });
        reader = new FormReader(form);
    }

    private void open(String hostName) {
        form.open(() -> host.setValue(hostName));
        reader.layOut();
    }

    private void readOnly(boolean readOnly) {
        form.setReadOnly(readOnly);
        reader.layOut();
    }

    private boolean shows(String styleClass) {
        return FormReader.isShown(reader.node(styleClass));
    }

    // --- The inputs ----------------------------------------------------------------------------------

    @Test
    @DisplayName("every input is read-only, whatever it is, and back again all but the one that is so by itself")
    void everyInput() {
        List<FormInput<?>> inputs = new ArrayList<>(List.of(host.getInput(), user.getInput()));
        PasswordInput password = new PasswordInput();
        section.add("Password", 6, password);
        TextAreaInput notes = new TextAreaInput();
        section.add("Notes", 6, notes);
        NumberInput port = new NumberInput();
        FormEntry<BigDecimal> portEntry = section.add("Port", 6, port);
        DateInput until = new DateInput();
        FormEntry<LocalDate> untilEntry = section.add("Until", 6, until);
        ComboInput<String> encryption = new ComboInput<>();
        encryption.getItems().addAll("None", "TLS");
        section.add("Encryption", 6, encryption);
        EditableComboInput folder = new EditableComboInput();
        section.add("Folder", 6, folder);
        SwitchInput active = new SwitchInput();
        section.add("Active", 6, active);
        CronInput schedule = new CronInput();
        section.add("Schedule", 6, schedule);
        PathInput log = new PathInput();
        section.add("Log", 6, log);
        Slider slider = new Slider();
        NodeInput<Number> level = new NodeInput<>(slider, slider.valueProperty());
        section.add("Level", 6, level);
        inputs.addAll(List.of(password, notes, port, until, encryption, folder, active, schedule, log, level));
        until.setReadOnly(true);

        readOnly(true);
        assertTrue(form.isReadOnly());
        inputs.forEach(input -> assertTrue(input.readOnlyProperty().get(), input.getClass().getSimpleName()));
        assertFalse(portEntry.isReadOnly(), "the port by itself is not");
        assertTrue(untilEntry.isReadOnly());

        readOnly(false);
        inputs.forEach(input -> assertEquals(input == until, input.readOnlyProperty().get(),
                input.getClass().getSimpleName()));
    }

    @Test
    @DisplayName("what the application says of one entry meanwhile holds once the form can be changed again")
    void saidMeanwhile() {
        readOnly(true);
        host.setReadOnly(true);
        assertTrue(host.isReadOnly());
        readOnly(false);
        assertTrue(host.getInput().readOnlyProperty().get(), "said of the entry while its input was read-only already");

        readOnly(true);
        host.setReadOnly(false);
        assertTrue(host.getInput().readOnlyProperty().get(), "the form is read-only whatever one entry says");
        readOnly(false);
        assertFalse(host.getInput().readOnlyProperty().get());

        host.setReadOnly(true);
        assertTrue(host.getInput().readOnlyProperty().get(), "without the form");
        readOnly(true);
        host.getInput().readOnlyProperty().set(false);
        assertTrue(host.getInput().readOnlyProperty().get(), "nobody opens one input of a form that is read-only");
        user.getInput().readOnlyProperty().set(false);
        assertTrue(user.getInput().readOnlyProperty().get(), "nor one that could be changed before");
        readOnly(false);
        assertFalse(host.isReadOnly());
        assertFalse(host.getInput().readOnlyProperty().get(), "said of the input");
    }

    @Test
    @DisplayName("an application can bind the form and a single entry to what the reader may do")
    void bound() {
        BooleanProperty guest = new SimpleBooleanProperty(true);
        BooleanProperty managed = new SimpleBooleanProperty(false);
        form.readOnlyProperty().bind(guest);
        host.readOnlyProperty().bind(managed);
        assertTrue(host.getInput().readOnlyProperty().get());
        managed.set(true);
        guest.set(false);
        assertTrue(host.getInput().readOnlyProperty().get());
        assertFalse(user.getInput().readOnlyProperty().get());
        managed.set(false);
        assertFalse(host.getInput().readOnlyProperty().get());
    }

    @Test
    @DisplayName("an input whose own flag is bound keeps to the application's binding, and nothing fails")
    void boundInput() {
        BooleanProperty managed = new SimpleBooleanProperty(true);
        TextInput owner = new TextInput();
        owner.readOnlyProperty().bind(managed);
        FormEntry<String> entry = section.add("Owner", 6, owner);
        assertTrue(entry.isReadOnly());
        readOnly(true);
        readOnly(false);
        assertTrue(owner.isReadOnly());
        managed.set(false);
        assertFalse(entry.isReadOnly());
    }

    @Test
    @DisplayName("a variable shows with its value of now and nobody can take it away, and one that is gone still says so")
    void variables() {
        form.getVariables().setAll(new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org"),
                new FormVariable("mail.user", FormVariableType.TEXT, ""));
        host.bindable();
        user.required().bindable();
        FormEntry<String> folder = section.add("Folder", 6, new TextInput()).bindable();
        form.addAction("Test", () -> CompletableFuture.completedFuture(FormAnswer.done()));
        form.open(() -> {
            host.setVariable("mail.host");
            user.setVariable("mail.user");
            folder.setVariable("mail.folder");
        });
        readOnly(true);
        assertEquals("mail.host", reader.variable("Host"));
        assertEquals(List.of("now smtp.example.org"), reader.messages("Host"));
        assertEquals(List.of("the variable mail.folder does not exist"), reader.messages("Folder"));
        for (String label : List.of("Host", "Folder")) {
            assertFalse(FormReader.isShown(reader.row(label).lookup(".form-frame-bind")), label);
            assertNull(reader.row(label).lookup(".form-chip-remove"), label);
            reader.press(label, FormTestSupport.keyPressed(KeyCode.DELETE));
            reader.press(label, FormTestSupport.keyPressed(KeyCode.BACK_SPACE));
        }
        assertEquals("mail.host", host.getVariable());
        assertEquals("mail.folder", folder.getVariable());

        ((Button) reader.node("form-action")).fire();
        assertEquals("Test: done", reader.notice(), "nobody here can choose another variable");
        assertEquals(List.of("now empty"), reader.messages("User"), "nor fill in what is missing");
        assertEquals(List.of("the variable mail.folder does not exist"), reader.messages("Folder"));

        readOnly(false);
        assertTrue(FormReader.isShown(reader.row("Host").lookup(".form-frame-bind")));
        reader.removeVariable("Host");
        assertNull(host.getVariable());
    }

    @Test
    @DisplayName("a field added to a form that is read-only is so too, and is as it came afterwards")
    void addedLater() {
        readOnly(true);
        FormEntry<String> mail = section.add("Mail", 6, new TextInput()).required();
        assertTrue(mail.getInput().readOnlyProperty().get());
        assertFalse(mail.getRow().isRequired());
        readOnly(false);
        assertFalse(mail.getInput().readOnlyProperty().get());
        assertTrue(mail.getRow().isRequired());
    }

    // --- The footer ----------------------------------------------------------------------------------

    @Test
    @DisplayName("Save, Discard, the legend and the status go, the actions stay and work")
    void footer() {
        CompletableFuture<FormAnswer> answer = new CompletableFuture<>();
        form.addAction("Test", () -> {
            asked.add("test " + host.getValue());
            return answer;
        });
        open("one");
        assertTrue(shows("form-save") && shows("form-discard") && shows("form-legend"));

        readOnly(true);
        assertFalse(shows("form-save"));
        assertFalse(shows("form-discard"));
        assertFalse(shows("form-legend"));
        assertEquals("", reader.status(), "nothing can change here, so nobody needs to hear that nothing did");
        assertTrue(shows("form-action"));
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("test one"), asked);
        assertEquals("Test ...", reader.status());
        reader.layOut();
        assertEquals(form.getWidth() - 16, reader.node("form-status").getBoundsInParent().getMaxX(), 1,
                "where the buttons were, at the right end");
        answer.complete(FormAnswer.done("The server answered."));
        assertEquals("The server answered.", reader.notice());

        readOnly(false);
        assertTrue(shows("form-save") && shows("form-discard") && shows("form-legend"));
        assertEquals("No changes", reader.status());
    }

    @Test
    @DisplayName("a record nobody changes once it is stored becomes read-only with the answer, if it is stored")
    void onceStored() {
        List<FormAnswer> answers = new ArrayList<>(List.of(FormAnswer.failed("The server is full."),
                FormAnswer.done("The order is on its way.").withValues(() -> form.setReadOnly(true))));
        form.setOnSave(() -> CompletableFuture.completedFuture(answers.removeFirst()));
        open("one");
        reader.type("Host", "two");
        form.save();
        assertFalse(form.isReadOnly());
        assertTrue(form.isChanged());

        form.save();
        assertTrue(form.isReadOnly());
        assertFalse(form.isChanged());
        assertEquals("The order is on its way.", reader.notice());
        assertFalse(shows("form-save"));
    }

    @Test
    @DisplayName("without an action the whole footer goes, and with the first one it is there")
    void emptyFooter() {
        open("one");
        readOnly(true);
        assertFalse(shows("form-footer"));
        assertFalse(reader.node("form-footer").isManaged(), "it takes no room");
        form.addAction("Test", CompletableFuture::new);
        assertTrue(shows("form-footer"));
        assertTrue(reader.node("form-footer").isManaged());
    }

    @Test
    @DisplayName("save(), Ctrl+S and the command of the window save nothing, and leave the key to others")
    void save() {
        open("one");
        reader.type("Host", "two");
        readOnly(true);
        List<KeyEvent> passed = new ArrayList<>();
        reader.scene().getRoot().addEventHandler(KeyEvent.KEY_PRESSED, passed::add);
        form.save();
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, passed.size());

        CommandRegistry registry = new CommandRegistry(reader.scene());
        CommandGroup group = registry.addGroup("record", "Record");
        form.registerCommands(registry, group, "server");
        Command save = registry.getCommands().getFirst();
        assertTrue(save.isDisabled());
        assertEquals(List.of(), asked);
        readOnly(false);
        assertFalse(save.isDisabled());
        form.save();
        assertEquals(List.of("save"), asked);
    }

    @Test
    @DisplayName("a reader whose focus is on a button that goes is back in their field")
    void focus() {
        open("one");
        reader.type("User", "anna");
        reader.saveButton().requestFocus();
        readOnly(true);
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
    }

    // --- What is missing -----------------------------------------------------------------------------

    @Test
    @DisplayName("nobody is asked to fill in what they cannot: no mark, no message, and no action waits for it")
    void missing() {
        form.addAction("Test", () -> {
            asked.add("test");
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        user.error(name -> name.equals("root") ? "is not allowed" : null);
        open("one");
        user.setValue("root");
        reader.typeAndLeave("Host", "");
        form.save();
        assertEquals(List.of("is required"), reader.messages("Host"));
        assertEquals("Not saved yet, please check: [Host] [User]", reader.notice());

        readOnly(true);
        assertFalse(reader.row("Host").isRequired());
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals("", reader.notice(), "what stood in the way of saving");
        assertEquals(List.of("is not allowed"), reader.messages("User"), "what is wrong with a value is so");
        user.setValue("");
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("test"), asked);

        readOnly(false);
        assertTrue(reader.row("Host").isRequired());
        assertEquals("* required", ((Labeled) reader.node("form-legend")).getText());
        assertTrue(shows("form-legend"));
        form.save();
        assertEquals(List.of("is required"), reader.messages("Host"));
    }

    @Test
    @DisplayName("an action runs whatever is wrong with a field, which its reader cannot put right")
    void wrong() {
        List<String> answers = new ArrayList<>(List.of("The server answered."));
        form.addAction("Test", () -> {
            asked.add("test " + user.getValue());
            return CompletableFuture.completedFuture(answers.isEmpty()
                    ? FormAnswer.failed(user, "is unknown") : FormAnswer.done(answers.removeFirst()));
        });
        user.error(name -> name.equals("root") ? "is not allowed" : null);
        open("one");
        user.setValue("root");
        readOnly(true);
        assertEquals(List.of(), reader.messages("User"));
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("test root"), asked);
        assertEquals("The server answered.", reader.notice());
        assertEquals(List.of(), reader.messages("User"), "nobody asked for it to be right");

        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("is not allowed", "is unknown"), reader.messages("User"),
                "what the application says shows");
        assertEquals("Test failed: [User]", reader.notice());

        readOnly(false);
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("test root", "test root"), asked);
        assertEquals("Fix this first, then press \"Test\" again: [User]", reader.notice());
        assertEquals(List.of("is not allowed"), reader.messages("User"));
    }

    @Test
    @DisplayName("nor where a condition says that it has to be filled in, which holds again afterwards")
    void missingWhile() {
        user.requiredWhen(() -> host.getValue().equals("two"));
        open("one");
        readOnly(true);
        host.setValue("two");
        assertFalse(reader.row("User").isRequired());
        readOnly(false);
        assertTrue(reader.row("User").isRequired());
    }

    @Test
    @DisplayName("no tab says what there is to do on it, but what is wrong, and the reader goes round them as ever")
    void tabs() {
        Form tabbed = new Form();
        FormEntry<String> name = tabbed.addTab("Login").addSection("Login").add("User", 6, new TextInput()).required();
        FormSection files = tabbed.addTab("Files").addSection("Files");
        FormEntry<String> folder = files.add("Folder", 6, new TextInput());
        FormEntry<String> mode = files.add("Mode", 6, new TextInput())
                .error(text -> text.equals("x") ? "is no mode" : null);
        FormReader tabReader = new FormReader(tabbed);
        tabbed.open(() -> folder.setValue("/in"));
        folder.setValue("/out");
        assertEquals(List.of("[Login] *", "Files \u2022"), tabReader.tabs());

        tabbed.setReadOnly(true);
        tabReader.layOut();
        assertEquals(List.of("[Login]", "Files"), tabReader.tabs());
        tabReader.press("User", new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.PAGE_DOWN, false, true, false,
                false));
        assertEquals("Files", tabReader.frontTab());
        assertSame(tabReader.field("Folder"), tabReader.scene().getFocusOwner());

        tabbed.setReadOnly(false);
        assertEquals(List.of("Login *", "[Files] \u2022"), tabReader.tabs());
        name.setValue("anna");
        tabReader.typeAndLeave("Mode", "x");
        tabbed.setReadOnly(true);
        assertEquals(List.of("Login", "[Files] 1"), tabReader.tabs());
        assertEquals("x", mode.getValue());
    }

    // --- Leaving -------------------------------------------------------------------------------------

    @Test
    @DisplayName("leaving asks nothing: there is nothing the reader could save, nor take back")
    void leave() {
        open("one");
        reader.type("Host", "two");
        readOnly(true);
        form.leave(() -> asked.add("left"));
        assertEquals(List.of("left"), asked);
        assertEquals("two", host.getValue(), "what was typed before is the application's to decide about");
        readOnly(false);
        assertEquals("Changed: Host", reader.status());
    }

    @Test
    @DisplayName("what the application sets shows, also in another record")
    void values() {
        SimpleDoubleProperty level = new SimpleDoubleProperty();
        FormEntry<Number> entry = section.add("Level", 6, new NodeInput<>(new StackPane(), level));
        open("one");
        readOnly(true);
        form.open(() -> {
            host.setValue("two");
            entry.setValue(3);
        });
        assertEquals("two", reader.text("Host"));
        assertEquals(3, level.get());
        assertFalse(form.isChanged());
    }
}
