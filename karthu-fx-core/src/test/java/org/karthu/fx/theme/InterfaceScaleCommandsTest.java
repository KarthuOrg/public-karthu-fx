package org.karthu.fx.theme;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.markdown.MarkdownView;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The commands of the interface's scale in an application's command registry: their names, their keys by the typed
 * character and on the numeric keypad, and whose keys they are in a Markdown view.
 */
@ExtendWith(OnFxThread.class)
class InterfaceScaleCommandsTest {

    private final TextArea text = new TextArea();
    private final MarkdownView document = new MarkdownView();
    private final Scene scene = new Scene(new VBox(text, document), 600, 400);

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @AfterEach
    void backToNormal() {
        InterfaceScale.reset();
    }

    @Test
    @DisplayName("Larger, Smaller and 100 % join the application's commands, on Ctrl with plus, minus and 0")
    void namesAndKeys() {
        CommandRegistry registry = new CommandRegistry(scene);
        CommandGroup view = registry.addGroup("view", "View");

        InterfaceScale.registerCommands(registry, view, "scale");

        List<Command> commands = registry.getCommands();
        assertEquals(List.of("scale.larger", "scale.smaller", "scale.reset"),
                commands.stream().map(Command::getId).toList());
        assertEquals(List.of("Larger", "Smaller", "100 %"), commands.stream().map(Command::getName).toList());
        assertEquals(List.of("Ctrl++", "Ctrl+-", "Ctrl+0"),
                commands.stream().map(command -> command.getShortcut().toText()).toList());
        assertTrue(commands.stream().allMatch(command -> command.getGroup() == view
                && command.getContext() == registry.getWindowContext()));
    }

    @Test
    @DisplayName("the keys scale the interface from a text field, by the character typed and on the keypad")
    void keysScale() {
        CommandRegistry registry = new CommandRegistry(scene);
        InterfaceScale.registerCommands(registry, registry.addGroup("view", "View"), "scale");
        ThemeManager.apply(scene);

        press(text, KeyCode.PLUS, "+");
        assertEquals(1.25, InterfaceScale.getScale());
        press(text, KeyCode.ADD, "+");
        assertEquals(1.5, InterfaceScale.getScale());
        press(text, KeyCode.MINUS, "-");
        assertEquals(1.25, InterfaceScale.getScale());
        press(text, KeyCode.DIGIT0, "0");
        assertEquals(1.0, InterfaceScale.getScale());
        press(text, KeyCode.SUBTRACT, "-");
        assertEquals(0.75, InterfaceScale.getScale());
        press(text, KeyCode.NUMPAD0, "0");
        assertEquals(1.0, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("in a Markdown view with its zoom bar the keys zoom the document and leave the interface alone,"
            + " without the bar they scale the interface")
    void markdownViewKeepsItsKeys() {
        CommandRegistry registry = new CommandRegistry(scene);
        InterfaceScale.registerCommands(registry, registry.addGroup("view", "View"), "scale");

        document.setZoomBarVisible(true);
        press(document, KeyCode.PLUS, "+");
        assertEquals(1.25, document.getZoom());
        assertEquals(1.0, InterfaceScale.getScale());
        press(document, KeyCode.NUMPAD0, "0");
        press(document, KeyCode.SUBTRACT, "-");
        assertEquals(0.75, document.getZoom());
        assertEquals(1.0, InterfaceScale.getScale());

        document.setZoomBarVisible(false);
        press(document, KeyCode.PLUS, "+");
        assertEquals(0.75, document.getZoom());
        assertEquals(1.25, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("a blank prefix, a foreign group or an id taken is refused, and nothing is registered then")
    void refused() {
        CommandRegistry registry = new CommandRegistry(scene);
        CommandGroup view = registry.addGroup("view", "View");
        CommandGroup foreign = new CommandRegistry(new Scene(new VBox())).addGroup("view", "View");
        registry.addCommand(view, "scale.reset", "Reset", null, () -> { });

        assertThrows(NullPointerException.class, () -> InterfaceScale.registerCommands(null, view, "scale"));
        assertThrows(NullPointerException.class, () -> InterfaceScale.registerCommands(registry, null, "scale"));
        assertThrows(NullPointerException.class, () -> InterfaceScale.registerCommands(registry, view, null));
        assertThrows(IllegalArgumentException.class, () -> InterfaceScale.registerCommands(registry, view, " "));
        assertThrows(IllegalArgumentException.class, () -> InterfaceScale.registerCommands(registry, foreign, "own"));
        assertThrows(IllegalArgumentException.class, () -> InterfaceScale.registerCommands(registry, view, "scale"));

        assertEquals(1, registry.getCommands().size());
    }

    /** Presses a key with Ctrl, the platform's shortcut key, on a node, as the platform sends it. */
    private static void press(Node target, KeyCode code, String character) {
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", character, code, false, !mac, false, mac));
    }
}
