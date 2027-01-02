package org.karthu.fx.form;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The keys of a form: Ctrl+S from every field, by the form itself or by the window's registry of commands, and Enter,
 * which does nothing where the field has no use for it.
 */
class FormKeysTest {

    private final Form form = new Form();
    private FormEntry<String> host;
    private FormReader reader;
    /** How often the application was asked to save. */
    private int saves;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = form.addSection("Fields");
        host = section.add("Host", 6, new TextInput());
        section.add("Port", 3, new NumberInput());
        section.add("Password", 3, new PasswordInput());
        section.add("Kind", 3, new ComboInput<String>());
        section.add("Unit", 3, new EditableComboInput());
        section.add("Folder", 3, new PathInput());
        section.add("When", 3, new CronInput());
        section.add("Active", 3, new SwitchInput());
        section.add("Note", 6, new TextAreaInput());
        form.setOnSave(() -> {
            saves++;
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        reader = new FormReader(form);
    }

    @Test
    @DisplayName("Ctrl+S saves from every field")
    void saveFromEveryField() {
        List<String> labels = reader.nodes("form-field").stream().map(row -> ((FormField) row).getLabel()).toList();
        assertEquals(9, labels.size());
        for (int i = 0; i < labels.size(); i++) {
            host.setValue("change " + i);
            reader.press(labels.get(i), FormTestSupport.shortcutKeyPressed(KeyCode.S));
            assertEquals(i + 1, saves, labels.get(i));
        }
    }

    @Test
    @DisplayName("a key that has nothing to save goes on to the window")
    void nothingToSave() {
        List<KeyEvent> passed = keysThatPass();
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, passed.size());
        host.setValue("one");
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, passed.size());
        assertEquals(1, saves);
    }

    @Test
    @DisplayName("the form's own key can be switched off, save() goes on")
    void ownKeyOff() {
        assertTrue(form.isSaveKeyEnabled());
        form.setSaveKeyEnabled(false);
        host.setValue("one");
        List<KeyEvent> passed = keysThatPass();

        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(0, saves);
        assertEquals(1, passed.size());
        form.save();
        assertEquals(1, saves);
    }

    @Test
    @DisplayName("registered, the key is the registry's: the reader's own one saves, and Ctrl+S does no more")
    void registered() {
        CommandRegistry registry = new CommandRegistry(reader.scene());
        CommandGroup group = registry.addGroup("edit", "Edit");
        form.registerCommands(registry, group, "server.form");
        assertEquals(1, registry.getCommands().size(), "without tabs there is nothing but Save");
        Command save = registry.getCommands().get(0);
        assertEquals("server.form.save", save.getId());
        assertEquals("Save", save.getName());
        assertEquals(Shortcut.of(KeyCode.S, Shortcut.Modifier.CTRL), save.getShortcut());
        assertEquals("server.form", save.getContext().getId());
        assertEquals("Form", save.getContext().getName());
        assertSame(form, save.getContext().getNode());
        assertTrue(save.isDisabled());

        host.setValue("one");
        assertFalse(save.isDisabled());
        reader.press("Note", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, saves);

        registry.setChangedShortcuts(Map.of(save.getId(), Shortcut.of(KeyCode.F9).toText()));
        host.setValue("two");
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, saves);
        reader.press("Host", FormTestSupport.keyPressed(KeyCode.F9));
        assertEquals(2, saves);

        form.getTexts().setSaveText("Speichern");
        form.getTexts().setCommandContextText("Formular");
        assertEquals("Speichern", save.getName());
        assertEquals("Formular", save.getContext().getName());
    }

    @Test
    @DisplayName("a refused registration leaves the registry and the form's own key as they were")
    void refusedRegistration() {
        CommandRegistry registry = new CommandRegistry(reader.scene());
        CommandGroup group = registry.addGroup("edit", "Edit");
        registry.addCommand(group, "taken.save", "Other", null, () -> { });
        CommandGroup foreign = new CommandRegistry(new Scene(new Pane())).addGroup("edit", "Edit");
        int contexts = registry.getContexts().size();

        assertThrows(IllegalArgumentException.class, () -> form.registerCommands(registry, group, "taken"));
        assertThrows(IllegalArgumentException.class, () -> form.registerCommands(registry, foreign, "form"));
        assertThrows(IllegalArgumentException.class, () -> form.registerCommands(registry, group, " "));
        assertThrows(NullPointerException.class, () -> form.registerCommands(null, group, "form"));
        assertThrows(NullPointerException.class, () -> form.registerCommands(registry, null, "form"));
        assertThrows(NullPointerException.class, () -> form.registerCommands(registry, group, null));
        assertEquals(1, registry.getCommands().size());
        assertEquals(contexts, registry.getContexts().size());
        host.setValue("one");
        reader.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.S));
        assertEquals(1, saves);

        form.registerCommands(registry, group, "form");
        assertThrows(IllegalStateException.class, () -> form.registerCommands(registry, group, "again"));
    }

    @Test
    @DisplayName("the keys of the tabs stand in the registry, fixed, and the form goes on hearing them itself")
    void tabKeysRegistered() {
        Form tabs = new Form();
        tabs.addTab("Connection").addSection("Server").add("Host", 6, new TextInput());
        tabs.addTab("Files").addSection("Folders").add("Folder", 6, new TextInput());
        FormReader other = new FormReader(tabs);
        CommandRegistry registry = new CommandRegistry(other.scene());
        CommandGroup group = registry.addGroup("edit", "Edit");
        Command taken = registry.addCommand(group, "form.tab.previous", "Other", null, () -> { });
        assertThrows(IllegalArgumentException.class, () -> tabs.registerCommands(registry, group, "form"));
        assertEquals(List.of(taken), registry.getCommands());

        tabs.registerCommands(registry, group, "sftp");
        List<Command> commands = registry.getCommands().stream().skip(2).toList();
        assertEquals(List.of("sftp.tab.next Next tab Ctrl+Page Down", "sftp.tab.previous Previous tab Ctrl+Page Up",
                "sftp.tab.next.2 Next tab Ctrl+Tab", "sftp.tab.previous.2 Previous tab Ctrl+Shift+Tab"),
                commands.stream().map(each -> each.getId() + " " + each.getName() + " "
                        + each.getShortcut().toText()).toList());
        assertTrue(commands.stream().allMatch(Command::isFixed));
        tabs.getTexts().setNextTabText("Nächster Reiter");
        assertEquals("Nächster Reiter", commands.get(0).getName());

        other.press("Host", FormTestSupport.shortcutKeyPressed(KeyCode.PAGE_DOWN));
        assertEquals("Files", other.frontTab());
    }

    @Test
    @DisplayName("Enter in a field saves nothing and presses no default button, neither the form's nor the window's")
    void enter() {
        List<String> pressed = new ArrayList<>();
        // What a default button puts into its window's scene. A button itself would listen in a shown window only.
        reader.scene().getAccelerators().put(new KeyCodeCombination(KeyCode.ENTER), () -> pressed.add("OK"));
        host.setValue("one");
        assertFalse(reader.saveButton().isDefaultButton());
        assertFalse(reader.discardButton().isDefaultButton());

        for (String label : List.of("Host", "Port", "Password", "Folder", "When", "Active")) {
            reader.press(label, FormTestSupport.keyPressed(KeyCode.ENTER));
        }
        assertEquals(List.of(), pressed);
        assertEquals(0, saves);

        reader.scene().getRoot().fireEvent(FormTestSupport.keyPressed(KeyCode.ENTER));
        assertEquals(List.of("OK"), pressed, "outside the form the key is the window's");
    }

    @Test
    @DisplayName("a text area keeps its Enter, and so does every control that has a use for the key")
    void enterStaysWithTheField() {
        reader.type("Note", "first");
        reader.press("Note", FormTestSupport.keyPressed(KeyCode.ENTER));
        assertEquals("first\n", reader.text("Note"));

        List<KeyEvent> heard = new ArrayList<>();
        reader.field("Kind").addEventHandler(KeyEvent.KEY_PRESSED, heard::add);
        reader.press("Kind", FormTestSupport.keyPressed(KeyCode.ENTER));
        assertEquals(1, heard.size(), "the list hears the key before the form");
    }

    /** The key presses that leave the form, as they come to the window. */
    private List<KeyEvent> keysThatPass() {
        List<KeyEvent> passed = new ArrayList<>();
        reader.scene().addEventHandler(KeyEvent.KEY_PRESSED, passed::add);
        return passed;
    }
}
