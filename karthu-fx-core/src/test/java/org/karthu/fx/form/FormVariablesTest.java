package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fields that take their value from a variable of the application: which variables a field offers, what the application
 * reads of such a field, what counts as changed, and what becomes of one whose variable is gone.
 */
class FormVariablesTest {

    private static final FormVariable NORTH =
            new FormVariable("north.host", FormVariableType.TEXT, "files.example.org");
    private static final FormVariable SOUTH =
            new FormVariable("south.host", FormVariableType.TEXT, "south.example.org");
    private static final FormVariable PORT = new FormVariable("sftp.port", FormVariableType.NUMBER, "22");

    private final Form form = new Form();
    private FormSection section;
    private FormEntry<String> name;
    private FormEntry<String> host;
    private FormEntry<BigDecimal> port;
    private FormReader reader;
    /** What the application was handed by each Save. */
    private final List<String> stored = new ArrayList<>();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        form.getVariables().setAll(NORTH, SOUTH, PORT);
        section = form.addSection("Server");
        name = section.add("Name", 6, new TextInput());
        host = section.add("Host", 4, new TextInput()).required().bindable();
        port = section.add("Port", 2, new NumberInput()).required().bindable();
        form.setOnSave(() -> {
            stored.add(host.getVariable() + " " + host.getValue() + " " + port.getVariable() + " " + port.getValue());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        reader = new FormReader(form);
    }

    // --- What is offered -----------------------------------------------------------------------------

    @Test
    @DisplayName("a field offers the variables of its input's type, each with its current value")
    void fitting() {
        section.add("Until", 3, germanDate()).bindable();
        section.add("Times", 3, new CronInput()).bindable();
        section.add("Password", 3, new PasswordInput()).bindable();
        section.add("Folder", 3, new PathInput(), FormConverter.path()).bindable();
        form.getVariables().addAll(
                new FormVariable("contract.end", FormVariableType.DATE, "2026-12-31"),
                new FormVariable("every.night", FormVariableType.SCHEDULE, "0 0 2 * * ?"),
                new FormVariable("north.password", FormVariableType.SECRET),
                new FormVariable("run.folder", FormVariableType.TEXT),
                new FormVariable("mail.footer", FormVariableType.TEXT, " "));
        form.open(() -> { });

        List<String> texts = List.of("north.host (files.example.org)", "south.host (south.example.org)", "run.folder",
                "mail.footer (empty)");
        assertEquals(texts, reader.offered("Host"));
        assertEquals(texts, reader.offered("Folder"));
        assertEquals(List.of("sftp.port (22)"), reader.offered("Port"));
        assertEquals(List.of("contract.end (31.12.2026)"), reader.offered("Until"), "as the field writes a date");
        assertEquals(List.of("every.night (0 0 2 * * ?)"), reader.offered("Times"));
        assertEquals(List.of("north.password (secret)"), reader.offered("Password"));
        assertFalse(FormReader.isShown(reader.row("Name").lookup(".form-frame-bind")), "nobody made it bindable");
    }

    private static DateInput germanDate() {
        DateInput date = new DateInput();
        date.setPattern("dd.MM.yyyy");
        return date;
    }

    @Test
    @DisplayName("a long value, or one of several lines, stays on one line of the list")
    void longValue() {
        form.getVariables().setAll(new FormVariable("mail.footer", FormVariableType.TEXT,
                "Kind regards\n\tthe team " + "x".repeat(500)));
        form.open(() -> { });
        String offered = reader.offered("Host").getFirst();
        assertTrue(offered.startsWith("mail.footer (Kind regards the team xxx"), offered);
        assertTrue(offered.endsWith("x\u2026)"), offered);
        assertTrue(offered.length() < 90, offered);
    }

    @Test
    @DisplayName("a filter narrows them for one field, and may read other fields")
    void filter() {
        FormEntry<String> area = section.add("Area", 3, new TextInput());
        section.add("Proxy", 3, new TextInput())
                .bindable(variable -> variable.name().startsWith(area.getValue()));
        form.open(() -> area.setValue("north"));
        assertEquals(List.of("north.host (files.example.org)"), reader.offered("Proxy"));
        reader.type("Area", "south");
        assertEquals(List.of("south.host (south.example.org)"), reader.offered("Proxy"));
        assertEquals(2, reader.offered("Host").size());
    }

    @Test
    @DisplayName("a filter that throws offers what there is without it")
    void failingFilter() {
        form.getVariables().add(new FormVariable("run.host", FormVariableType.TEXT));
        section.add("Proxy", 3, new TextInput()).bindable(variable -> variable.value().endsWith(".org"));
        form.open(() -> { });
        assertEquals(List.of("north.host (files.example.org)", "south.host (south.example.org)", "run.host"),
                reader.offered("Proxy"));
    }

    @Test
    @DisplayName("the application's list may change while the form shows: what is offered follows, and its values")
    void changingList() {
        form.open(() -> host.setVariable("north.host"));
        form.getVariables().remove(SOUTH);
        assertEquals(List.of("north.host (files.example.org)"), reader.offered("Host"));
        form.getVariables().set(0, new FormVariable("north.host", FormVariableType.TEXT, "new.example.org"));
        assertEquals(List.of("north.host (new.example.org)"), reader.offered("Host"));
        assertEquals(List.of("now new.example.org"), reader.messages("Host"));
        assertFalse(form.isChanged(), "the record holds the name");
    }

    @Test
    @DisplayName("nothing in the list is no variable, and of two with one name the first counts")
    void oddList() {
        form.getVariables().addFirst(null);
        form.getVariables().add(new FormVariable("north.host", FormVariableType.TEXT, "second.example.org"));
        form.open(() -> host.setVariable("north.host"));
        assertEquals(List.of("now files.example.org"), reader.messages("Host"));
    }

    @Test
    @DisplayName("a switch and another control take no variable, and no field is made bindable twice")
    void refused() {
        FormEntry<Boolean> proxy = section.add("Proxy", 6, new SwitchInput());
        CheckBox box = new CheckBox();
        FormEntry<Boolean> active = section.add("Active", 6, new NodeInput<>(box, box.selectedProperty()));
        for (FormEntry<Boolean> entry : List.of(proxy, active)) {
            IllegalStateException refused = assertThrows(IllegalStateException.class, entry::bindable);
            assertTrue(refused.getMessage().contains(entry.getLabel()), refused.getMessage());
            assertThrows(IllegalStateException.class, () -> entry.bindable(variable -> true));
        }
        assertThrows(IllegalStateException.class, host::bindable);
        assertThrows(NullPointerException.class, () -> name.bindable(null));
    }

    @Test
    @DisplayName("a variable set on a field that is not bindable is refused, so that no record loses one in silence")
    void setWhereNoneFits() {
        IllegalStateException refused =
                assertThrows(IllegalStateException.class, () -> name.setVariable("north.host"));
        assertTrue(refused.getMessage().contains("Name"), refused.getMessage());
        name.setVariable(null);
        assertNull(name.getVariable());
    }

    // --- What the application reads ------------------------------------------------------------------

    @Test
    @DisplayName("a bound field gives the name of its variable and the empty value, and keeps what was typed")
    void values() {
        FormEntry<LocalDate> until = section.add("Until", 3, new DateInput()).bindable();
        ComboInput<Integer> choice = new ComboInput<>();
        choice.getItems().setAll(1, 2, 3);
        FormEntry<Integer> tries = section.add("Tries", 3, choice).bindable();
        form.getVariables().addAll(new FormVariable("contract.end", FormVariableType.DATE, "2026-12-31"),
                new FormVariable("job.tries", FormVariableType.TEXT, "2"));
        form.open(() -> {
            host.setValue("typed.example.org");
            port.setValue(new BigDecimal("2222"));
            until.setValue(LocalDate.of(2026, 1, 31));
            tries.setValue(3);
        });
        assertNull(host.getVariable());

        reader.choose("Host", "north.host");
        reader.choose("Port", "sftp.port");
        reader.choose("Until", "contract.end");
        reader.choose("Tries", "job.tries");
        assertEquals(List.of("north.host", "sftp.port", "contract.end", "job.tries"),
                List.of(host.getVariable(), port.getVariable(), until.getVariable(), tries.getVariable()));
        assertEquals("", host.getValue());
        assertNull(port.getValue());
        assertNull(until.getValue());
        assertNull(tries.getValue());
        assertEquals("typed.example.org", host.getTypedValue());
        assertEquals(new BigDecimal("2222"), port.getTypedValue());
        assertEquals(LocalDate.of(2026, 1, 31), until.getTypedValue());
        assertEquals(3, tries.getTypedValue());

        reader.removeVariable("Host");
        assertEquals("typed.example.org", host.getValue());
        assertNull(host.getVariable());
    }

    @Test
    @DisplayName("Save gets the names, and a value set on a bound field waits under its variable")
    void saved() {
        form.open(() -> port.setValue(new BigDecimal("22")));
        reader.choose("Host", "north.host");
        host.setValue("set.example.org");
        assertEquals("north.host", reader.variable("Host"));
        form.save();
        assertEquals(List.of("north.host  null 22"), stored);
        assertFalse(form.isChanged());
        reader.removeVariable("Host");
        assertEquals("set.example.org", reader.text("Host"));
    }

    @Test
    @DisplayName("a hidden field gives no variable either, and has it again when it shows")
    void hidden() {
        boolean[] shown = {true};
        FormEntry<String> proxy = section.add("Proxy", 3, new TextInput()).bindable().showWhen(() -> shown[0]);
        form.open(() -> {
            host.setVariable("north.host");
            port.setVariable("sftp.port");
            proxy.setVariable("gone");
        });
        assertEquals("gone", proxy.getVariable());
        shown[0] = false;
        name.setValue("other");
        assertNull(proxy.getVariable());
        assertEquals("Changed: Name", reader.status());
        form.save();
        assertEquals("", reader.notice(), "a hidden field keeps nobody from saving");
        shown[0] = true;
        name.setValue("another");
        assertEquals("gone", proxy.getVariable());
    }

    @Test
    @DisplayName("a field that decides about others shows them as it does while it is empty, unless they ask for it")
    void decidesAboutOthers() {
        FormEntry<String> method = section.add("Sign-in with", 3, new TextInput()).bindable();
        section.add("Key", 3, new TextInput()).showWhen(() -> method.getValue().equals("key"));
        section.add("Password", 3, new PasswordInput()).showWhen(() -> method.getValue().isEmpty());
        section.add("Both", 3, new TextInput()).showWhen(() -> method.getVariable() != null);
        form.getVariables().add(new FormVariable("north.method", FormVariableType.TEXT, "key"));
        form.open(() -> method.setValue("key"));
        assertEquals(List.of("Name", "Host", "Port", "Sign-in with", "Key"), reader.shownLabels());
        reader.choose("Sign-in with", "north.method");
        assertEquals(List.of("Name", "Host", "Port", "Sign-in with", "Password", "Both"), reader.shownLabels());
    }

    @Test
    @DisplayName("no name is no variable: an application may hand on an empty text of its record")
    void emptyName() {
        form.open(() -> host.setVariable("north.host"));
        host.setVariable("");
        assertNull(host.getVariable());
        assertNull(reader.variable("Host"));
        host.setVariable("north.host");
        host.setVariable(null);
        assertNull(reader.variable("Host"));
    }

    // --- Filled in -----------------------------------------------------------------------------------

    @Test
    @DisplayName("a required field with a variable is filled in")
    void required() {
        FormEntry<String> phone = section.add("Phone", 3, new TextInput()).bindable();
        phone.requiredWhen(() -> name.getValue().isEmpty());
        form.openNew(() -> { });
        reader.choose("Host", "north.host");
        reader.choose("Phone", "south.host");
        form.save();
        assertEquals("Not saved yet, please check: [Port]", reader.notice());
        assertTrue(reader.row("Host").isRequired(), "the asterisk stays");
        assertEquals(List.of("now files.example.org"), reader.messages("Host"));
        reader.choose("Port", "sftp.port");
        form.save();
        assertEquals(List.of("north.host  sftp.port null"), stored);
    }

    // --- What counts as changed ----------------------------------------------------------------------

    @Test
    @DisplayName("a variable is a change, another one too, and the same again or what was typed before is none")
    void changed() {
        form.open(() -> host.setValue("typed.example.org"));
        reader.choose("Host", "north.host");
        assertEquals("Changed: Host", reader.status());
        reader.removeVariable("Host");
        assertEquals("No changes", reader.status());

        form.open(() -> {
            host.setValue("typed.example.org");
            host.setVariable("north.host");
        });
        assertEquals("No changes", reader.status());
        reader.choose("Host", "south.host");
        assertEquals("Changed: Host", reader.status());
        reader.choose("Host", "north.host");
        assertEquals("No changes", reader.status());
        reader.removeVariable("Host");
        assertEquals("Changed: Host", reader.status(), "the typed value now belongs to the record");
    }

    @Test
    @DisplayName("what lies under the same variable is no change, and Discard brings it back all the same")
    void under() {
        form.open(() -> {
            host.setValue("typed.example.org");
            host.setVariable("north.host");
        });
        reader.removeVariable("Host");
        reader.type("Host", "other.example.org");
        reader.choose("Host", "north.host");
        assertFalse(form.isChanged());
        reader.type("Name", "North");
        reader.discardButton().fire();
        assertEquals("typed.example.org", host.getTypedValue());
        assertEquals("north.host", host.getVariable());
    }

    @Test
    @DisplayName("Discard brings back the variable that was saved, or takes one away that was not")
    void discard() {
        form.open(() -> {
            host.setValue("typed.example.org");
            host.setVariable("north.host");
            port.setValue(new BigDecimal("2222"));
        });
        reader.choose("Host", "south.host");
        reader.choose("Port", "sftp.port");
        reader.discardButton().fire();
        assertEquals("north.host", reader.variable("Host"));
        assertNull(reader.variable("Port"));
        assertEquals(new BigDecimal("2222"), port.getValue());

        reader.removeVariable("Host");
        reader.type("Host", "");
        reader.discardButton().fire();
        assertEquals("north.host", reader.variable("Host"));
        assertEquals("typed.example.org", host.getTypedValue());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("another record takes the variables of the one before away")
    void anotherRecord() {
        form.open(() -> host.setVariable("north.host"));
        form.open(() -> host.setValue("typed.example.org"));
        assertNull(host.getVariable());
        assertEquals("typed.example.org", host.getValue());
        assertEquals("No changes", reader.status());
    }

    // --- The reader's way ----------------------------------------------------------------------------

    @Test
    @DisplayName("after choosing and after removing a variable the focus is in the field, and what was typed shows")
    void focus() {
        form.open(() -> host.setValue("typed.example.org"));
        reader.field("Name").requestFocus();
        reader.choose("Host", "north.host");
        Node field = reader.field("Host");
        assertSame(field, reader.scene().getFocusOwner());
        reader.field("Name").requestFocus();
        reader.removeVariable("Host");
        assertSame(field, reader.scene().getFocusOwner());
        assertEquals("typed.example.org", reader.text("Host"));
    }

    @Test
    @DisplayName("who removes a variable from a field that is empty then hears of it only when they leave it")
    void removedIsNotLeft() {
        form.open(() -> port.setValue(new BigDecimal("22")));
        reader.choose("Host", "north.host");
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"));
        reader.tab();
        assertEquals(List.of("is required"), reader.messages("Host"));

        reader.choose("Host", "north.host");
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"), "the same once it was told");
        name.setValue("North");
        form.save();
        assertEquals(List.of("is required"), reader.messages("Host"));
    }

    // --- A variable that is gone ---------------------------------------------------------------------

    @Test
    @DisplayName("a variable that is gone shows as the record opens, and keeps it from being saved until it is there")
    void gone() {
        form.open(() -> {
            host.setVariable("west.host");
            port.setVariable("sftp.port");
        });
        assertEquals(List.of("the variable west.host does not exist"), reader.messages("Host"));
        assertEquals("west.host", reader.variable("Host"));
        assertTrue(FormTestSupport.hasPseudoClass(reader.row("Host").lookup(".form-chip"), "missing"));
        assertEquals(List.of("1 error"), reader.marks());
        assertEquals("No changes", reader.status());
        assertEquals("", reader.notice(), "the reader asked for nothing yet");

        reader.type("Name", "West");
        form.save();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        assertEquals(List.of(), stored);

        form.getVariables().add(new FormVariable("west.host", FormVariableType.TEXT, "west.example.org"));
        assertEquals(List.of("now west.example.org"), reader.messages("Host"));
        assertFalse(FormTestSupport.hasPseudoClass(reader.row("Host").lookup(".form-chip"), "missing"));
        assertEquals("All of it is right now: \u2713Host", reader.notice());
        form.save();
        assertEquals(List.of("west.host  sftp.port null"), stored);
    }

    @Test
    @DisplayName("a variable that goes while the form shows is told at once, and again after Discard")
    void goes() {
        form.open(() -> {
            host.setVariable("north.host");
            port.setVariable("sftp.port");
        });
        assertEquals(List.of(""), reader.marks());
        form.getVariables().remove(NORTH);
        assertEquals(List.of("the variable north.host does not exist"), reader.messages("Host"));
        reader.choose("Host", "south.host");
        assertEquals(List.of("now south.example.org"), reader.messages("Host"));
        reader.discardButton().fire();
        assertEquals(List.of("the variable north.host does not exist"), reader.messages("Host"));
        assertEquals(List.of("1 error"), reader.marks());
    }

    @Test
    @DisplayName("a tab behind shows it as the record opens; an action that does not need the tab runs all the same")
    void goneOnAnotherTab() {
        Form tabs = new Form();
        tabs.getVariables().setAll(NORTH);
        FormTab connection = tabs.addTab("Connection");
        FormTab files = tabs.addTab("Files");
        connection.addSection("Server").add("Host", 6, new TextInput()).bindable();
        FormEntry<String> folder = files.addSection("Folders").add("Folder", 6, new TextInput()).required().bindable();
        List<String> asked = new ArrayList<>();
        FormAction test = tabs.addAction("Test connection", () -> {
            asked.add("test");
            return CompletableFuture.completedFuture(FormAnswer.done());
        }, connection);
        FormReader tabReader = new FormReader(tabs);
        tabs.open(() -> folder.setVariable("north.folder"));
        assertEquals(List.of("[Connection]", "Files 1"), tabReader.tabs());

        test.run();
        assertEquals(List.of("test"), asked);

        tabs.open(() -> folder.setVariable("north.host"));
        assertEquals(List.of("[Connection]", "Files"), tabReader.tabs(), "no star: it is filled in");
    }
}
