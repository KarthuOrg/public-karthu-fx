package org.karthu.fx.form;

import javafx.beans.property.ListProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleListProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.ThemeManager;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.keyPressed;

/**
 * A form without its footer, such as an application's settings: when the application hears of an entry, that it hears
 * of every right value once and of no wrong one, and what becomes of a value on the way out.
 */
class FormApplyTest {

    private final Form form = new Form();
    /** What the application was told, as the label and the value it read then, or the variable in curly brackets. */
    private final List<String> applied = new ArrayList<>();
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
        form.setFooterVisible(false);
        form.setOnApplied(this::hear);
        form.setLeaveQuestion(request -> {
            throw new AssertionError("nobody is asked");
        });
        reader = new FormReader(form);
    }

    private void hear(FormEntry<?> entry) {
        applied.add(entry.getLabel() + "="
                + (entry.getVariable() == null ? entry.getValue() : "{" + entry.getVariable() + "}"));
    }

    private void open() {
        open(() -> { });
    }

    private void open(Runnable fill) {
        form.open(() -> {
            host.setValue("one");
            user.setValue("anna");
            fill.run();
        });
        reader.layOut();
    }

    /** What the application heard since it was asked last. */
    private List<String> heard() {
        List<String> heard = List.copyOf(applied);
        applied.clear();
        return heard;
    }

    // --- The footer ----------------------------------------------------------------------------------

    @Test
    @DisplayName("the footer goes with its actions and takes no room, and comes back")
    void footer() {
        form.addAction("Test", CompletableFuture::new);
        open();
        assertFalse(form.isFooterVisible());
        assertFalse(FormReader.isShown(reader.node("form-footer")));
        assertFalse(reader.node("form-footer").isManaged());
        form.setFooterVisible(true);
        reader.layOut();
        assertTrue(FormReader.isShown(reader.node("form-footer")));
        assertTrue(reader.node("form-footer").isManaged());
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of(), heard(), "with Save nothing applies before it");
        assertEquals("Changed: Host", reader.status());
    }

    @Test
    @DisplayName("save() and Ctrl+S save nothing, and the key is left to the window")
    void save() {
        form.setOnSave(() -> {
            throw new AssertionError("nobody saves");
        });
        open();
        List<KeyEvent> passed = new ArrayList<>();
        reader.scene().getRoot().addEventHandler(KeyEvent.KEY_PRESSED, passed::add);
        reader.type("Host", "two");
        form.save();
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, passed.size());
        assertEquals(List.of(), heard());
    }

    // --- When ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("a text applies once the reader left the field, once, and only if it changed")
    void text() {
        open();
        assertEquals(List.of(), heard(), "what the application opened it knows");
        reader.type("Host", "two");
        assertEquals(List.of(), heard());
        assertTrue(form.isChanged());
        reader.tab();
        assertEquals(List.of("Host=two"), heard());
        assertFalse(form.isChanged(), "the applied value is the saved state");

        reader.press("Host", keyPressed(KeyCode.ENTER));
        reader.tab();
        reader.typeAndLeave("User", "anna");
        reader.type("Host", "three");
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of(), heard(), "came through, typed the same, typed it back");
    }

    @Test
    @DisplayName("a switch and a choice apply at once, while the reader is still in them")
    void atOnce() {
        SwitchInput active = new SwitchInput();
        section.add("Active", 6, active);
        ComboInput<String> encryption = new ComboInput<>();
        encryption.getItems().addAll("None", "TLS");
        section.add("Encryption", 6, encryption);
        Slider slider = new Slider(0, 10, 0);
        section.add("Level", 6, new NodeInput<>(slider, slider.valueProperty()));
        open();
        reader.field("Active").requestFocus();
        reader.click(reader.field("Active"));
        assertEquals(List.of("Active=true"), heard());
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of("Encryption=None"), heard());
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of("Encryption=TLS"), heard());
        slider.requestFocus();
        slider.increment();
        assertEquals(List.of("Level=" + slider.getValue()), heard());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("a date chosen in the calendar applies at once, one that is typed or begun again once it is left")
    void date() {
        Calendar until = new Calendar();
        section.add("Until", 6, until);
        open();
        reader.type("Until", "3.2.2024");
        assertEquals(List.of(), heard());
        until.choose(LocalDate.of(2024, 2, 29));
        assertSame(reader.field("Until"), reader.scene().getFocusOwner());
        assertEquals(List.of("Until=2024-02-29"), heard());
        reader.type("Until", "1.3.2024");
        assertEquals(List.of(), heard());
        reader.field("Host").requestFocus();
        assertEquals(List.of("Until=2024-03-01"), heard());
    }

    @Test
    @DisplayName("a suggestion and a path that was chosen apply at once, typed ones and the arrows of a "
            + "number when left")
    void chosenAndTyped() {
        Suggestions folder = new Suggestions();
        folder.getSuggestions().addAll("inbox", "index");
        section.add("Folder", 6, folder);
        PathInput log = new PathInput();
        log.setChooser(request -> Optional.of(Path.of("chosen.log").toAbsolutePath()));
        log.setBaseDirectory(Path.of("").toAbsolutePath());
        section.add("Log", 6, log);
        NumberInput retries = new NumberInput();
        retries.setArrowsVisible(true);
        section.add("Retries", 6, retries);
        open();

        reader.field("Folder").requestFocus();
        folder.editor().replaceSelection("in");
        assertEquals(List.of(), heard());
        folder.choose(1);
        assertEquals(List.of("Folder=index"), heard());
        folder.editor().replaceSelection("es");
        reader.field("Log").requestFocus();
        assertEquals(List.of("Folder=indexes"), heard());

        reader.press("Log", FormTestSupport.altKeyPressed(KeyCode.DOWN));
        assertEquals(List.of("Log=chosen.log"), heard());
        reader.type("Log", "typed.log");
        assertEquals(List.of(), heard());

        reader.type("Retries", "3");
        assertEquals(List.of("Log=typed.log"), heard());
        reader.press("Retries", keyPressed(KeyCode.UP));
        assertEquals("4", reader.text("Retries"));
        assertEquals(List.of(), heard(), "the reader may hold the key down");
        reader.field("Host").requestFocus();
        assertEquals(List.of("Retries=4"), heard());
    }

    @Test
    @DisplayName("any control with a text in a field counts as typed in")
    void controlOfTheApplication() {
        TextField text = new TextField();
        section.add("Tag", 6, new NodeInput<>(new StackPane(text), text.textProperty(), text));
        open();
        text.requestFocus();
        text.replaceSelection("a");
        assertEquals(List.of(), heard());
        reader.field("Host").requestFocus();
        assertEquals(List.of("Tag=a"), heard());
    }

    @Test
    @DisplayName("a click that takes the reader out of a text applies the text first, and not while the button is down")
    void click() {
        section.add("Active", 6, new SwitchInput());
        open();
        reader.type("Host", "two");
        reader.pressMouse(reader.field("Active"));
        reader.field("Active").requestFocus();
        assertEquals(List.of(), heard(), "what the application does then may move what the reader presses");
        reader.releaseMouse(reader.field("Active"));
        assertEquals(List.of("Host=two", "Active=true"), heard());
    }

    @Test
    @DisplayName("who changes the tab leaves the field, and comes back to one that applied")
    void tabs() {
        Form tabbed = new Form();
        tabbed.setFooterVisible(false);
        tabbed.setOnApplied(this::hear);
        FormEntry<String> name = tabbed.addTab("Login").addSection("Login").add("Name", 6, new TextInput()).required();
        FormSection files = tabbed.addTab("Files").addSection("Files");
        FormEntry<String> folder = files.add("Folder", 6, new TextInput())
                .error(path -> path.startsWith("/") ? null : "must start with /");
        FormReader tabReader = new FormReader(tabbed);
        tabbed.open(() -> {
            name.setValue("anna");
            folder.setValue("/in");
        });
        tabReader.type("Name", "berta");
        assertEquals(List.of("[Login]", "Files"), tabReader.tabs(), "a change nobody saves is nothing to do");
        tabReader.press("Name", controlPressed(KeyCode.PAGE_DOWN));
        assertEquals(List.of("Name=berta"), heard());

        tabReader.type("Folder", "out");
        tabReader.clickTab("Login");
        assertEquals(List.of(), heard());
        assertEquals(List.of("[Login]", "Files 1"), tabReader.tabs());
        assertEquals("", ((TextField) tabReader.field("Name")).getSelectedText(), "where the reader was");
        tabReader.press("Name", controlPressed(KeyCode.PAGE_DOWN));
        tabReader.type("Folder", "/out");
        tabReader.clickTab("Login");
        assertEquals(List.of("Folder=/out"), heard());
        assertEquals(List.of("[Login]", "Files"), tabReader.tabs());

        tabReader.clickTab("Files");
        tabReader.type("Folder", "/new");
        tabbed.open(() -> name.setValue("carla"));
        assertEquals(List.of("Folder=/new"), heard(), "of the record before, and nothing of the one that shows");
        assertEquals("Login", tabReader.frontTab());
    }

    private static KeyEvent controlPressed(KeyCode key) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, true, false, false);
    }

    // --- Wrong values --------------------------------------------------------------------------------

    @Test
    @DisplayName("a wrong value stays in the field with its message, and applies once it is put right")
    void wrong() {
        open();
        reader.typeAndLeave("Host", "");
        assertEquals(List.of(), heard());
        assertEquals(List.of("is required"), reader.messages("Host"));
        assertEquals("", reader.text("Host"));
        assertTrue(form.isChanged(), "the application has another one");
        reader.typeAndLeave("User", "bert");
        assertEquals(List.of("User=bert"), heard(), "one that is wrong holds no other back");
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of("Host=two"), heard());
        assertEquals(List.of(), reader.messages("Host"));

        reader.typeAndLeave("Host", "");
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of(), heard(), "the application never had another");
    }

    @Test
    @DisplayName("a choice that is wrong says so at once, since nothing else would tell that it did not apply")
    void wrongChoice() {
        ComboInput<String> encryption = new ComboInput<>();
        encryption.getItems().addAll("None", "SSL", "TLS");
        FormEntry<String> entry = section.add("Encryption", 6, encryption)
                .error(chosen -> chosen.equals("TLS") ? null : "is not allowed");
        open();
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of(), heard());
        assertEquals(List.of("is not allowed"), reader.messages("Encryption"));

        open(() -> entry.setValue("None"));
        assertEquals(List.of(), reader.messages("Encryption"));
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of("is not allowed"), reader.messages("Encryption"), "another one that is wrong as well");
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of("Encryption=TLS"), heard());
    }

    @Test
    @DisplayName("a correction elsewhere applies both, once the reader left the field they put right")
    void correctedElsewhere() {
        FormEntry<BigDecimal> from = section.add("From", 3, new NumberInput());
        FormEntry<BigDecimal> to = section.add("To", 3, new NumberInput());
        to.error(end -> from.getValue() != null && end.compareTo(from.getValue()) < 0 ? "lies before the start" : null);
        open(() -> {
            from.setValue(BigDecimal.TEN);
            to.setValue(new BigDecimal(20));
        });
        reader.typeAndLeave("To", "5");
        assertEquals(List.of(), heard());
        reader.type("From", "1");
        assertEquals(List.of(), reader.messages("To"));
        assertEquals(List.of(), heard(), "the reader may be about to type 12");
        reader.field("Host").requestFocus();
        assertEquals(List.of("From=1", "To=5"), heard());
        assertFalse(form.isChanged());

    }

    @Test
    @DisplayName("a field that gets wrong by a change of another one says so: there is no Save that would")
    void wrongByAnother() {
        FormEntry<BigDecimal> from = section.add("From", 3, new NumberInput());
        FormEntry<BigDecimal> to = section.add("To", 3, new NumberInput());
        to.error(end -> from.getValue() != null && end.compareTo(from.getValue()) < 0 ? "lies before the start" : null);
        open(() -> {
            from.setValue(BigDecimal.ONE);
            to.setValue(BigDecimal.TEN);
        });
        reader.type("From", "30");
        assertEquals(List.of(), reader.messages("To"), "the reader may be about to go on typing");
        reader.field("Host").requestFocus();
        assertEquals(List.of("From=30"), heard());
        assertEquals(List.of("lies before the start"), reader.messages("To"));
    }

    @Test
    @DisplayName("what was wrong or missing before the reader came stays unsaid until they are in it")
    void wrongBefore() {
        user.error(name -> name.equals("root") ? "is not allowed" : null);
        section.add("Tag", 6, new TextInput());
        form.openNew(() -> user.setValue("root"));
        reader.layOut();
        reader.typeAndLeave("Tag", "a");
        assertEquals(List.of("Tag=a"), heard());
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals(List.of(), reader.messages("User"));
    }

    // --- Fields that come and go ---------------------------------------------------------------------

    @Test
    @DisplayName("a field that hides or shows by a change applies with it: its value to the application is another one")
    void hiding() {
        FormEntry<Boolean> proxy = section.add("Proxy", 6, new SwitchInput());
        FormEntry<String> address = section.add("Address", 6, new TextInput()).showWhen(proxy::getValue);
        FormEntry<String> note = section.add("Note", 6, new TextInput()).showWhen(proxy::getValue);
        FormEntry<Boolean> shared = section.add("Shared", 6, new SwitchInput()).showWhen(proxy::getValue);
        section.add("Logged", 6, new SwitchInput()).showWhen(proxy::getValue);
        open(() -> {
            proxy.setValue(true);
            address.setValue("proxy.example.org");
            shared.setValue(true);
        });
        reader.click(reader.field("Proxy"));
        assertEquals(List.of("Proxy=false", "Address=", "Shared=false"), heard(),
                "the note was empty, the log off, and they are so still");
        reader.click(reader.field("Proxy"));
        assertEquals(List.of("Proxy=true", "Address=proxy.example.org", "Shared=true"), heard());
        assertEquals("", note.getValue());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("a field hidden from the start applies nothing before it shows, also in a form without a record")
    void hiddenFromTheStart() {
        Form settings = new Form();
        settings.setFooterVisible(false);
        settings.setOnApplied(this::hear);
        FormSection network = settings.addSection("Network");
        network.add("User", 6, new TextInput()).setValue("anna");
        assertEquals(List.of(), heard(), "set while the form is built");
        FormEntry<Boolean> proxy = network.add("Proxy", 6, new SwitchInput());
        TextInput input = new TextInput();
        input.setValue("usual");
        network.add("Address", 6, input).showWhen(proxy::getValue);
        FormReader reader = new FormReader(settings);
        reader.typeAndLeave("User", "bert");
        assertEquals(List.of("User=bert"), heard());
        reader.click(reader.field("Proxy"));
        assertEquals(List.of("Proxy=true", "Address=usual"), heard());
    }

    // --- Variables -----------------------------------------------------------------------------------

    private void offerVariables(String... names) {
        form.getVariables().setAll(Stream.of(names)
                .map(name -> new FormVariable(name, FormVariableType.TEXT, "value of " + name)).toList());
    }

    @Test
    @DisplayName("a variable applies as it is chosen, also over a text half typed, and one taken away once the field "
            + "is left")
    void variableChosen() {
        offerVariables("mail.host", "test.host");
        host.bindable();
        open(() -> user.setValue(""));
        reader.type("Host", "tw");
        reader.choose("Host", "mail.host");
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());
        assertEquals(List.of("Host={mail.host}"), heard());
        reader.choose("Host", "test.host");
        assertEquals(List.of("Host={test.host}"), heard());
        assertFalse(form.isChanged());

        reader.removeVariable("Host");
        assertEquals(List.of(), heard(), "the reader is about to type");
        reader.type("Host", "two");
        assertEquals(List.of(), heard());
        reader.field("User").requestFocus();
        assertEquals(List.of("Host=two"), heard());
        reader.field("Host").requestFocus();
        reader.field("User").requestFocus();
        assertEquals(List.of(), heard());
    }

    @Test
    @DisplayName("what waits under a variable is nothing the application hears of")
    void underVariable() {
        offerVariables("mail.host");
        host.bindable();
        open(() -> host.setVariable("mail.host"));
        host.setValue("three");
        user.setValue("berta");
        assertEquals(List.of("User=berta"), heard());
        form.leave(() -> applied.add("left"));
        assertEquals(List.of("left"), heard());

        host.setVariable(null);
        assertEquals(List.of("Host=three"), heard());
    }

    @Test
    @DisplayName("a variable that is gone does not apply, and does as soon as the application has it")
    void variableGone() {
        offerVariables("mail.host");
        host.bindable();
        open();
        host.setVariable("old.host");
        assertEquals(List.of(), heard());
        assertEquals(List.of("the variable old.host does not exist"), reader.messages("Host"));
        assertTrue(form.isChanged());
        offerVariables("mail.host", "old.host");
        assertEquals(List.of("Host={old.host}"), heard());
        assertFalse(form.isChanged());

        offerVariables("mail.host");
        assertEquals(List.of("the variable old.host does not exist"), reader.messages("Host"));
        offerVariables("mail.host", "old.host");
        assertEquals(List.of(), heard(), "the application has it still");

        open(() -> {
            host.setVariable("mail.host");
            offerVariables("mail.host");
        });
        assertEquals(List.of(), heard(), "what a record holds the application has");
    }

    @Test
    @DisplayName("a field with a variable that hides applies without it, and with it as it shows again")
    void variableHidden() {
        offerVariables("mail.host");
        FormEntry<Boolean> proxy = section.add("Proxy", 6, new SwitchInput());
        FormEntry<String> address = section.add("Address", 6, new TextInput()).bindable()
                .showWhen(proxy::getValue);
        open(() -> {
            proxy.setValue(true);
            address.setVariable("mail.host");
        });
        proxy.setValue(false);
        assertEquals(List.of("Proxy=false", "Address="), heard());
        proxy.setValue(true);
        assertEquals(List.of("Proxy=true", "Address={mail.host}"), heard());
        assertFalse(form.isChanged());
    }

    // --- Values of the application -------------------------------------------------------------------

    @Test
    @DisplayName("what the application sets after a change of the reader applies too, its handler being the one place")
    void consequence() {
        ComboInput<String> encryption = new ComboInput<>();
        encryption.getItems().addAll("None", "TLS");
        section.add("Encryption", 6, encryption);
        FormEntry<BigDecimal> port = section.add("Port", 6, new NumberInput());
        encryption.valueProperty().addListener((observable, before, now) ->
                port.setValue(new BigDecimal(now == null || now.equals("None") ? 25 : 465)));
        open(() -> port.setValue(new BigDecimal(25)));
        assertEquals(List.of(), heard());
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        reader.press("Encryption", keyPressed(KeyCode.DOWN));
        assertEquals(List.of("Encryption=None", "Encryption=TLS", "Port=465"), heard());
    }

    @Test
    @DisplayName("collections apply as a whole with each change, also those of two fields that follow each other")
    void collections() {
        ComboInput<String> role = new ComboInput<>();
        role.getItems().addAll("viewer", "editor", "custom");
        FormEntry<String> roleEntry = section.add("Role", 6, role);
        ObjectProperty<Set<String>> ticks = new SimpleObjectProperty<>(Set.of());
        FormEntry<Set<String>> rights = section.add("Rights", 6, new NodeInput<>(new StackPane(), ticks))
                .error(ticked -> ticked.contains("write") && !ticked.contains("read") ? "needs read, too" : null);
        role.valueProperty().addListener((observable, before, chosen) -> {
            if (!"custom".equals(chosen)) {
                rights.setValue("editor".equals(chosen) ? new TreeSet<>(Set.of("read", "write")) : Set.of("read"));
            }
        });
        ticks.addListener((observable, before, ticked) -> roleEntry.setValue(switch (ticked.size()) {
            case 2 -> "editor";
            case 1 -> ticked.contains("read") ? "viewer" : "custom";
            default -> "custom";
        }));
        ListProperty<String> groups = new SimpleListProperty<>(FXCollections.observableArrayList());
        section.add("Groups", 6, new NodeInput<>(new StackPane(), groups));
        open(() -> {
            rights.setValue(Set.of("read"));
            roleEntry.setValue("viewer");
        });
        assertEquals(List.of(), heard());

        role.setValue("editor");
        assertEquals(List.of("Role=editor", "Rights=[read, write]"), heard());
        ticks.set(Set.of());
        assertEquals(List.of("Rights=[]", "Role=custom"), heard());
        ticks.set(Set.of("write"));
        assertEquals(List.of(), heard(), "not with what is wrong in it");
        assertEquals(List.of("needs read, too"), reader.messages("Rights"));
        role.setValue("viewer");
        assertEquals(List.of("Role=viewer", "Rights=[read]"), heard());

        groups.add("sales");
        groups.add("support");
        assertEquals(List.of("Groups=[sales]", "Groups=[sales, support]"), heard());
        groups.setAll("sales", "support");
        assertEquals(List.of(), heard(), "the same as before");
        groups.clear();
        assertEquals(List.of("Groups=[]"), heard());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("a value of the application applies at once while the reader only stands in a text, and "
            + "waits for typing")
    void setMeanwhile() {
        open();
        reader.field("Host").requestFocus();
        user.setValue("bert");
        assertEquals(List.of("User=bert"), heard());
        reader.type("Host", "two");
        user.setValue("carla");
        assertEquals(List.of(), heard(), "it may have come of what the reader types");
        reader.tab();
        assertEquals(List.of("Host=two", "User=carla"), heard());
    }

    @Test
    @DisplayName("the handler can change the value it gets, and hears of what it made of it")
    void handlerChanges() {
        form.setOnApplied(entry -> {
            hear(entry);
            if (entry == host) {
                host.setValue(host.getValue().trim());
            }
        });
        open();
        reader.typeAndLeave("Host", " two ");
        assertEquals(List.of("Host= two ", "Host=two"), heard());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("without a handler, as with an application that binds the inputs, a value counts as saved "
            + "all the same")
    void noHandler() {
        form.setOnApplied(null);
        open();
        reader.typeAndLeave("Host", "two");
        assertFalse(form.isChanged());
        form.setOnApplied(this::hear);
        reader.typeAndLeave("User", "bert");
        assertEquals(List.of("User=bert"), heard());
    }

    // --- A handler that fails ------------------------------------------------------------------------

    @Test
    @DisplayName("a handler that throws: the field says that the value did not apply, and the others go on")
    void handlerThrows() {
        boolean[] broken = {true};
        form.setOnApplied(entry -> {
            hear(entry);
            if (broken[0] && entry == host) {
                throw new IllegalStateException("the disk is full, as this test wants it");
            }
        });
        open();
        reader.type("Host", "two");
        user.setValue("bert");
        reader.tab();
        assertEquals(List.of("Host=two", "User=bert"), heard());
        assertEquals(List.of("could not be applied"), reader.messages("Host"));
        assertEquals("two", reader.text("Host"));
        assertTrue(form.isChanged(), "the application has the value before");

        reader.typeAndLeave("User", "carla");
        assertEquals(List.of("User=carla"), heard(), "not again with every change of another field");
        broken[0] = false;
        reader.typeAndLeave("Host", "one");
        assertEquals(List.of(), heard(), "the application never lost it");
        assertEquals(List.of(), reader.messages("Host"));
        assertFalse(form.isChanged());
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of("Host=two"), heard(), "the next try");
        assertEquals(List.of(), reader.messages("Host"));
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("an error thrown for a field that hides ends too, and the other record of a handler that "
            + "fails is clean")
    void handlerThrowsElsewhere() {
        FormEntry<Boolean> proxy = section.add("Proxy", 6, new SwitchInput());
        FormEntry<String> address = section.add("Address", 6, new TextInput()).showWhen(proxy::getValue);
        form.setOnApplied(entry -> {
            hear(entry);
            if (entry == address) {
                throw new NoClassDefFoundError("missing, as this test wants it");
            }
            if (entry == host) {
                form.open(() -> host.setValue("other"));
                throw new IllegalStateException("after it opened another record");
            }
        });
        open(() -> {
            proxy.setValue(true);
            address.setValue("proxy.example.org");
        });
        reader.click(reader.field("Proxy"));
        assertEquals(List.of("Proxy=false", "Address="), heard());

        reader.typeAndLeave("Host", "two");
        assertEquals(List.of("Host=two"), heard());
        assertEquals("other", reader.text("Host"));
        assertEquals(List.of(), reader.messages("Host"));
        assertFalse(form.isChanged());
    }

    // --- The way out ---------------------------------------------------------------------------------

    @Test
    @DisplayName("leaving applies the field the reader is in, asks nothing and goes on, also over a wrong value")
    void leave() {
        open();
        reader.type("Host", "two");
        form.leave(() -> applied.add("next"));
        assertEquals(List.of("Host=two", "next"), heard());
        reader.type("Host", "");
        form.leave(() -> applied.add("next"));
        assertEquals(List.of("next"), heard());
    }

    @Test
    @DisplayName("another record applies it first too, while the application still has the one before in hand")
    void anotherRecord() {
        String[] record = {"first"};
        form.setOnApplied(entry -> applied.add(record[0] + " " + entry.getLabel() + "=" + entry.getValue()));
        open();
        reader.type("Host", "two");
        open(() -> record[0] = "second");
        assertEquals(List.of("first Host=two"), heard());
        assertEquals("one", reader.text("Host"));
        reader.tab();
        assertEquals(List.of(), heard());
        reader.typeAndLeave("Host", "three");
        assertEquals(List.of("second Host=three"), heard());
    }

    @Test
    @DisplayName("a form that is taken out of its window applies the field the reader was in")
    void takenAway() {
        open();
        reader.type("Host", "two");
        ((StackPane) form.getParent()).getChildren().clear();
        assertEquals(List.of("Host=two"), heard());
    }

    // --- Changing the kind of form -------------------------------------------------------------------

    @Test
    @DisplayName("a footer that goes leaves nothing unsaved that is right, and one that comes finds nothing changed")
    void switched() {
        form.setFooterVisible(true);
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        open();
        reader.typeAndLeave("Host", "");
        reader.typeAndLeave("User", "bert");
        form.save();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        form.setFooterVisible(false);
        assertEquals(List.of("User=bert"), heard());
        assertEquals("", reader.notice(), "what stood in the way of saving");
        assertEquals(List.of("is required"), reader.messages("Host"));
        reader.typeAndLeave("Host", "two");
        assertEquals(List.of("Host=two"), heard());

        form.setFooterVisible(true);
        reader.layOut();
        assertEquals("No changes", reader.status());
        reader.typeAndLeave("Host", "three");
        reader.discardButton().fire();
        assertEquals("two", reader.text("Host"), "what was applied last");
        reader.typeAndLeave("Host", "four");
        form.save();
        form.setFooterVisible(false);
        assertEquals(List.of(), heard(), "what was saved the application has");
    }

    @Test
    @DisplayName("while the form is read-only nothing applies")
    void readOnly() {
        open();
        form.setReadOnly(true);
        user.setValue("bert");
        assertEquals(List.of(), heard());
        form.setReadOnly(false);
        assertEquals(List.of("User=bert"), heard());
    }

    // --- Inputs whose windows never show -------------------------------------------------------------

    /** A date input whose calendar opens without a window. */
    private static final class Calendar extends DateInput {

        private Calendar() {
            super(Locale.forLanguageTag("de-CH"));
        }

        @Override
        void showCalendarWindow() {
            StackPane window = new StackPane(calendarContent());
            ThemeManager.apply(new Scene(window));
            window.applyCss();
        }

        @Override
        void hideCalendarWindow() {
            // It never showed.
        }

        private void choose(LocalDate date) {
            ((TextField) getFocusTarget()).fireEvent(FormTestSupport.altKeyPressed(KeyCode.DOWN));
            calendarContent().lookupAll(".day-cell").stream().map(DateCell.class::cast)
                    .filter(cell -> date.equals(cell.getItem())).findFirst().orElseThrow()
                    .fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 2, 2, 2, 2, MouseButton.PRIMARY, 1, false,
                            false, false, false, true, false, false, true, false, true, null));
        }
    }

    /** A text with suggestions whose list opens without a window. */
    private static final class Suggestions extends EditableComboInput {

        private boolean showing;

        @Override
        void showList() {
            showing = true;
        }

        @Override
        void hideList() {
            if (showing) {
                showing = false;
                listClosed();
            }
        }

        @Override
        boolean isListShowing() {
            return showing;
        }

        private TextField editor() {
            return combo().getEditor();
        }

        @SuppressWarnings("unchecked")
        private ComboBox<String> combo() {
            return (ComboBox<String>) getContent();
        }

        /** Chooses a suggestion of the open list by the keys. */
        private void choose(int index) {
            ListView<?> list = (ListView<?>) ((ComboBoxListViewSkin<?>) combo().getSkin()).getPopupContent();
            list.getSelectionModel().select(index);
            list.fireEvent(keyPressed(KeyCode.ENTER));
        }
    }
}
