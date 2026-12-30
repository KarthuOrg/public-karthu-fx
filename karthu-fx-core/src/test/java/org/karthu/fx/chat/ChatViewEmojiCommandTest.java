package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.command;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatViewEmojiPickerTest.emojiButton;
import static org.karthu.fx.chat.ChatViewEmojiPickerTest.marked;
import static org.karthu.fx.chat.ChatViewEmojiPickerTest.picker;
import static org.karthu.fx.chat.ChatViewEmojiPickerTest.search;
import static org.karthu.fx.chat.ChatViewEmojiPickerTest.waitUntil;
import static org.karthu.fx.chat.ChatViewInputTest.codeMode;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.textMode;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;
import static org.karthu.fx.chat.ChatViewSecretInputTest.valueField;

/**
 * The command <i>Insert emoji</i> of the chat view, through its public interface with a command registry, driven by a
 * small test host in a themed scene that is never shown, but where a test shows a window: Ctrl+Shift+E opens the list
 * of the emojis and closes an open one, where and while it may, and the smiley's tooltip names the key. The keys go
 * where the scene hands them, to the node with the focus; the list's state is read through the picker's seam for tests.
 */
@ExtendWith(OnFxThread.class)
class ChatViewEmojiCommandTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // A test shows a window and closes it again: the toolkit must not end with it, as the tests after need it.
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("registering adds Insert emoji, <prefix>.emoji, on Ctrl+Shift+E in the view's context; the key in the"
            + " input opens the list with the search empty and the first row marked, and again closes it without"
            + " inserting")
    void ctrlShiftEOpensAndCloses() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        new Sends(view);
        CommandRegistry registry = new CommandRegistry(view.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");

        view.registerCommands(registry, group, "chat");

        Command emoji = command(registry, "chat.emoji");
        assertEquals("Insert emoji", emoji.getName());
        assertEquals(Shortcut.of(KeyCode.E, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT),
                emoji.getDefaultShortcut());
        assertFalse(emoji.isFixed(), "the reader cannot change a fixed key");
        assertSame(group, emoji.getGroup());
        CommandContext context = emoji.getContext();
        assertSame(view, context.getNode(), "the key holds while the focus is in the view");
        assertEquals("chat", context.getId());

        input(view).requestFocus();
        input(view).setText("Hi ");
        input(view).positionCaret(3);
        pressEmojiKey(view);

        assertTrue(picker(view).isOpen(), "Ctrl+Shift+E did not open the list");
        assertEquals("", search(view).getText());
        assertEquals(0, marked(view), "the first row not marked");

        pressEmojiKey(view);

        assertFalse(picker(view).isOpen(), "Ctrl+Shift+E did not close the open list");
        assertEquals("Hi ", input(view).getText(), "closing inserted");
    }

    @Test
    @DisplayName("registering refuses a prefix whose .emoji the registry has already, before it adds anything")
    void registeringChecksTheEmojiId() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = laidOut(host.view());
        CommandRegistry registry = new CommandRegistry(view.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");
        registry.addCommand(group, "used.emoji", "Emoji", null, () -> { });

        assertThrows(IllegalArgumentException.class, () -> view.registerCommands(registry, group, "used"));

        assertEquals(List.of("used.emoji"), registry.getCommands().stream().map(Command::getId).toList(),
                "a refused registration added a command");
        assertEquals(List.of(registry.getWindowContext()), registry.getContexts(),
                "a refused registration added a context");
    }

    @Test
    @DisplayName("the command is disabled while no room is open, on Secret, where the key leaves the list closed, while"
            + " the input is off, without the connection and while a text is sent, and while the view's switch is off")
    void disabledWhereTheSmileyIs() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        view.setOnSendSecret((to, secret) -> new CompletableFuture<>());
        Command emoji = registered(view);

        assertTrue(emoji.isDisabled(), "enabled without an open room");

        host.model.setOpenRoom(room);
        relayOut(view);
        assertFalse(emoji.isDisabled(), "disabled with a room open");

        secretMode(view).setSelected(true);
        relayOut(view);
        assertTrue(emoji.isDisabled(), "enabled on Secret");
        valueField(view).requestFocus();
        pressEmojiKey(view);
        assertFalse(picker(view).isOpen(), "the key opened the list on Secret");
        codeMode(view).setSelected(true);
        assertFalse(emoji.isDisabled(), "disabled on Code");
        textMode(view).setSelected(true);
        assertFalse(emoji.isDisabled(), "disabled on Text again");

        host.model.setConnection(ChatConnection.notConnected());
        assertTrue(emoji.isDisabled(), "enabled without the connection");
        host.model.setConnection(ChatConnection.connected());
        assertFalse(emoji.isDisabled(), "disabled with the connection back");

        type(view, "Hello");
        ChatViewInputTest.press(view, KeyCode.ENTER);
        assertTrue(emoji.isDisabled(), "enabled while the text is sent");
        sends.last().stage().complete(null);
        settle(view);
        assertFalse(emoji.isDisabled(), "disabled once the text is sent");

        view.setEmojiPicker(false);
        assertTrue(emoji.isDisabled(), "enabled with the switch off");
        view.setEmojiPicker(true);
        assertFalse(emoji.isDisabled(), "disabled with the switch on again");
    }

    @Test
    @DisplayName("the command is disabled while the smiley does not show: while the room's notice takes the input's"
            + " place and on the tab Files, where the key leaves the list closed")
    void disabledWhileTheInputDoesNotShow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        new Sends(view);
        Command emoji = registered(view);

        room.setNotice(new ChatNotice("You left this conversation."));
        relayOut(view);
        assertTrue(emoji.isDisabled(), "enabled beside the notice");
        room.setNotice(null);
        relayOut(view);
        assertFalse(emoji.isDisabled(), "disabled with the input back");

        input(view).requestFocus();
        press(view, KeyCode.DIGIT2, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT);
        assertTrue(emoji.isDisabled(), "enabled on the tab Files");
        pressEmojiKey(view);
        assertFalse(picker(view).isOpen(), "the key opened the list on the tab Files");

        press(view, KeyCode.DIGIT1, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT);
        assertFalse(emoji.isDisabled(), "disabled on the tab Chat again");
        pressEmojiKey(view);
        assertTrue(picker(view).isOpen(), "the key did not open the list on the tab Chat");
    }

    @Test
    @DisplayName("the smiley's tooltip is Emoji without the commands, and names the command's key once they are"
            + " registered, Emoji (Ctrl+Shift+E), following a changed and a removed key; the accessible text stays"
            + " Emoji, and the command's name and the tooltip follow the texts")
    void tooltipNamesTheKey() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        new Sends(view);
        relayOut(view);
        assertEquals("Emoji", emojiButton(view).getTooltip().getText(), "without registered commands");
        CommandRegistry registry = new CommandRegistry(view.getScene());

        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");

        assertEquals("Emoji (Ctrl+Shift+E)", emojiButton(view).getTooltip().getText());
        assertEquals("Emoji", emojiButton(view).getAccessibleText(), "a screen reader hears the key");

        registry.setChangedShortcuts(Map.of("chat.emoji", "Ctrl+Alt+J"));
        assertEquals("Emoji (Ctrl+Alt+J)", emojiButton(view).getTooltip().getText(), "the changed key");
        registry.setChangedShortcuts(Map.of("chat.emoji", ""));
        assertEquals("Emoji", emojiButton(view).getTooltip().getText(), "the removed key");
        registry.resetShortcuts();

        ChatTexts texts = host.model.getTexts();
        texts.setEmojiText("Emoji einfügen");
        texts.setInsertEmojiCommandText("Emoji auswählen");
        assertEquals("Emoji einfügen (Ctrl+Shift+E)", emojiButton(view).getTooltip().getText());
        assertEquals("Emoji einfügen", emojiButton(view).getAccessibleText());
        assertEquals("Emoji auswählen", command(registry, "chat.emoji").getName());
    }

    @Test
    @DisplayName("in a shown window Ctrl+Shift+E opens the list as a popup above the smiley with the caret in its"
            + " search field, and the key again, which the window hands to that field first, closes it")
    void inAShownWindow() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        new Sends(view);
        registered(view);
        Stage window = new Stage();
        window.setScene(view.getScene());
        window.show();
        try {
            // The window placed: its first moves would close the list again.
            waitUntil(window::isFocused, "the window never had the focus");
            fxEvents();
            input(view).requestFocus();
            pressEmojiKey(view);
            Window popup = search(view).getScene().getWindow();

            assertTrue(popup.isShowing(), "no popup");
            Bounds smiley = emojiButton(view).localToScreen(emojiButton(view).getLayoutBounds());
            assertEquals(smiley.getMinY(), popup.getY() + popup.getHeight(), 1, "not above the smiley");
            assertSame(search(view), search(view).getScene().getFocusOwner(), "the caret not in the search field");
            press(view, KeyCode.DOWN);
            assertEquals(1, marked(view), "Down did not reach the search field");

            pressEmojiKey(view);

            assertFalse(picker(view).isOpen(), "Ctrl+Shift+E did not close the list");
            assertFalse(popup.isShowing(), "the popup stayed");
            assertEquals("", input(view).getText());
        } finally {
            window.hide();
        }
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** Registers the view's commands in a registry of its scene and returns <i>Insert emoji</i>. */
    private static Command registered(ChatView view) {
        CommandRegistry registry = new CommandRegistry(view.getScene());
        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");
        return command(registry, "chat.emoji");
    }

    /** Presses Ctrl+Shift+E, the command's default key. */
    private static void pressEmojiKey(ChatView view) {
        press(view, KeyCode.E, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT);
    }

    /**
     * Presses a key where the scene hands it, on the node of the view's scene with the focus; Ctrl is the platform's
     * shortcut key. In a shown window the scene hands it to an open popup's focus owner first.
     */
    private static void press(ChatView view, KeyCode code, Shortcut.Modifier... modifiers) {
        Node focusOwner = view.getScene().getFocusOwner();
        assertNotNull(focusOwner, "nothing has the focus");
        Set<Shortcut.Modifier> down = Set.of(modifiers);
        boolean ctrl = down.contains(Shortcut.Modifier.CTRL);
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        Event.fireEvent(focusOwner, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code,
                down.contains(Shortcut.Modifier.SHIFT), ctrl && !mac, down.contains(Shortcut.Modifier.ALT),
                ctrl && mac));
        fxEvents();
        relayOut(view);
    }
}
