package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeView;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.PickResult;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatListFoldersTest.entries;
import static org.karthu.fx.chat.ChatListFoldersTest.entry;
import static org.karthu.fx.chat.ChatListFoldersTest.rightClick;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatTestHost.noted;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatViewMembersTest.button;
import static org.karthu.fx.chat.ChatViewMembersTest.buttonTexts;
import static org.karthu.fx.chat.ChatViewMembersTest.laidOutScene;
import static org.karthu.fx.chat.ChatViewMembersTest.person;
import static org.karthu.fx.chat.ChatViewMembersTest.persons;

/**
 * <i>New room</i> and the rooms' actions of the chat list, through its public interface, driven by a small test host
 * in a themed scene that is never shown: the button, the context menus' entry and the command that open the dialog for
 * a new room's name and the persons to invite, which the list builds without showing it, and the host's actions for a
 * room in its context menu, such as <i>Remove from list</i>. The tests run on the JavaFX thread, as the host drives
 * the list there.
 */
@ExtendWith(OnFxThread.class)
class ChatListNewRoomTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the button New room shows while the host offers it, and its dialog asks a name, refusing a blank"
            + " one, and the persons to invite from those the host gives; Create hands the host both")
    void newRoomButtonAndDialog() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));
        list.getNewRoomPersons().setAll(host.anna, host.ben, host.dora);
        List<String> created = new ArrayList<>();

        Button newRoom = newRoomButton(list);
        assertFalse(newRoom.isVisible() || newRoom.isManaged(), "New room without the host's handler");

        list.setOnNewRoom((name, persons) -> created.add(name + " " + persons.stream()
                .map(ChatPerson::getId).toList()));
        relayOut(list);
        assertTrue(newRoom.isVisible() && newRoom.isManaged(), "no New room with the host's handler");
        assertEquals("New room", newRoom.getTooltip().getText());
        assertEquals("New room", newRoom.getAccessibleText());
        assertFalse(newRoom.isFocusTraversable());

        newRoom.fire();
        Scene dialog = newRoomDialog(list);
        assertEquals("New room", ((Label) dialog.getRoot().lookup(".custom-dialog-title")).getText());
        assertEquals(List.of("Anna", "Ben", "Dora"), persons(dialog));
        assertEquals(List.of("Cancel", "Create"), buttonTexts(dialog));
        TextField name = (TextField) dialog.getRoot().lookup(".chat-persons-name");
        assertTrue(button(dialog, "Create").isDisabled(), "Create without a name");
        name.setText("   ");
        assertTrue(button(dialog, "Create").isDisabled(), "Create with a blank name");
        name.setText("  Ski trip ");
        person(dialog, "Dora").setSelected(true);
        person(dialog, "Anna").setSelected(true);
        button(dialog, "Create").fire();

        assertEquals(List.of("Ski trip [anna, dora]"), created);
        assertNull(list.newRoomDialog(), "the dialog stays");

        newRoom.fire();
        ((TextField) newRoomDialog(list).getRoot().lookup(".chat-persons-name")).setText("Nothing");
        button(newRoomDialog(list), "Cancel").fire();
        assertEquals(1, created.size(), "the host got a room the reader cancelled");
        assertNull(list.newRoomDialog(), "the dialog stays");

        list.setOnNewRoom(null);
        relayOut(list);
        assertFalse(newRoom.isVisible(), "New room stays without the handler");
    }

    @Test
    @DisplayName("while the host offers it, a room's context menu ends in New room..., and a right click below the"
            + " rows opens a menu of New room... alone, each opening the same dialog; a folder's menu has none, since"
            + " a new room would not land in the folder")
    void newRoomInTheContextMenus() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        host.model.setLayout(ChatListFoldersTest.layout(ChatListFoldersTest.room(anna),
                ChatListFoldersTest.folder("School", true)));
        ChatList list = laidOut(new ChatList(host.model));

        assertFalse(entries(rightClick(list, "Anna").getItems()).contains("New room..."), "without the handler");
        assertNull(rightClickBelowTheRows(list), "a menu below the rows without the handler");

        List<String> created = new ArrayList<>();
        list.setOnNewRoom((name, persons) -> created.add(name));
        ContextMenu menu = rightClick(list, "Anna");
        List<String> entries = entries(menu.getItems());
        assertEquals(List.of("", "New room..."), entries.subList(entries.size() - 2, entries.size()));
        menu.getItems().getLast().fire();
        Scene dialog = newRoomDialog(list);
        assertNull(dialog.getRoot().lookup(".chat-persons-choice"), "persons the host did not give");
        ((TextField) dialog.getRoot().lookup(".chat-persons-name")).setText("Book club");
        button(dialog, "Create").fire();
        assertEquals(List.of("Book club"), created);
        assertFalse(entries(rightClick(list, "School").getItems()).contains("New room..."), "New room in a folder");

        ContextMenu below = rightClickBelowTheRows(list);
        assertNotNull(below, "no menu below the rows");
        assertEquals(List.of("New room..."), entries(below.getItems()));
        below.getItems().getFirst().fire();
        ((TextField) newRoomDialog(list).getRoot().lookup(".chat-persons-name")).setText("Choir");
        button(newRoomDialog(list), "Create").fire();
        assertEquals(List.of("Book club", "Choir"), created);
    }

    @Test
    @DisplayName("a room's context menu offers the host's actions for it in the list after the list's own entries,"
            + " such as Remove from list, each calling the host, after a question for one that asks; they wait while"
            + " the stage of one runs, and not for the connection")
    void listActions() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));
        List<String> calls = new ArrayList<>();
        CompletableFuture<Void> removing = new CompletableFuture<>();

        List<String> before = entries(rightClick(list, "Family").getItems());
        family.getListActions().setAll(
                new ChatAction.Run("Remove from list", () -> {
                    calls.add("remove family");
                    return removing;
                }),
                new ChatAction.Confirm("Forget", "Forget Family on this device?", true,
                        () -> noted(calls, "forget family")));
        List<String> entries = entries(rightClick(list, "Family").getItems());
        assertEquals(before, entries.subList(0, before.size()), "the list's own entries changed");
        assertEquals(List.of("", "Remove from list", "Forget"), entries.subList(before.size(), entries.size()));
        assertFalse(entries(rightClick(list, "Anna").getItems()).contains("Remove from list"),
                "the actions of another room");

        host.model.setConnection(ChatConnection.notConnected());
        MenuItem remove = entry(rightClick(list, "Family").getItems(), "Remove from list");
        assertFalse(remove.isDisable(), "Remove from list waits for the connection");
        remove.fire();
        assertEquals(List.of("remove family"), calls);
        ContextMenu waiting = rightClick(list, "Family");
        assertTrue(entry(waiting.getItems(), "Remove from list").isDisable(), "an entry is ready while one runs");
        assertTrue(entry(waiting.getItems(), "Forget").isDisable(), "an entry is ready while one runs");
        entry(waiting.getItems(), "Remove from list").fire();
        assertEquals(List.of("remove family"), calls);

        removing.complete(null);
        entry(rightClick(list, "Family").getItems(), "Forget").fire();
        Scene asked = laidOutScene(list.actionDialog());
        assertEquals(List.of("Cancel", "Forget"), buttonTexts(asked));
        assertTrue(button(asked, "Forget").getStyleClass().contains("danger-button"), "not a danger button");
        button(asked, "Forget").fire();
        assertEquals(List.of("remove family", "forget family"), calls);
        assertNull(list.actionDialog(), "the question stays");
    }

    @Test
    @DisplayName("the persons of a new room refuse a null and stay as they were")
    void newRoomPersonsRefuseNull() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = new ChatList(host.model);
        list.getNewRoomPersons().setAll(host.anna);

        assertThrows(NullPointerException.class, () -> list.getNewRoomPersons().add(null));
        assertThrows(NullPointerException.class, () -> list.getNewRoomPersons().setAll(host.ben, null));
        assertEquals(List.of(host.anna), list.getNewRoomPersons());
    }

    @Test
    @DisplayName("registerCommands adds New room while the host offers it at that moment: without a key, in the list's"
            + " context, named by the texts, disabled once the host takes it back; it opens the dialog")
    void newRoomCommand() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
        list.setOnNewRoom((name, persons) -> { });
        CommandRegistry registry = new CommandRegistry(list.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");
        list.registerCommands(registry, group, "chats");

        Command command = registry.getCommands().stream()
                .filter(candidate -> candidate.getId().equals("chats.new.room"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no command New room"));
        assertEquals("New room", command.getName());
        assertNull(command.getShortcut());
        assertEquals("chats", command.getContext().getId());
        assertFalse(command.isDisabled(), "disabled with the handler");
        MenuItem item = new MenuItem();
        command.bind(item);
        item.fire();
        assertNotNull(list.newRoomDialog(), "the command opens no dialog");

        host.model.getTexts().setNewRoomTooltipText("Neuer Raum");
        assertEquals("Neuer Raum", command.getName());
        list.setOnNewRoom(null);
        assertTrue(command.isDisabled(), "enabled without the handler");
    }

    @Test
    @DisplayName("a list whose host offers no New room when it registers adds no command for it, and leaves its id"
            + " to others")
    void noNewRoomCommandWithoutTheHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
        CommandRegistry registry = new CommandRegistry(list.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");
        registry.addCommand(group, "chats.new.room", "Another New room", null, () -> { });

        list.registerCommands(registry, group, "chats");

        assertEquals(List.of("chats.new.room", "chats.context.menu"),
                registry.getCommands().stream().map(Command::getId).toList());
        assertEquals("Another New room", registry.getCommands().getFirst().getName());
    }

    // --- What the list shows -----------------------------------------------------------------------------------------

    /** The list's button New room, among its header buttons. */
    static Button newRoomButton(ChatList list) {
        return list.getHeaderButtons().stream()
                .filter(node -> node.getStyleClass().contains("chat-new-room"))
                .map(Button.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button New room"));
    }

    /**
     * The menu a right click below the rows opens, at the tree view's lower left corner, where no row is; null for
     * none.
     */
    static ContextMenu rightClickBelowTheRows(ChatList list) {
        TreeView<?> view = (TreeView<?>) list.lookup(".tree-view");
        ContextMenu menu = view.getContextMenu();
        menu.getItems().clear();
        Bounds bounds = ChatTestHost.sceneBounds(view);
        double x = bounds.getMinX() + 20;
        double y = bounds.getMaxY() - 5;
        Event.fireEvent(view, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, false,
                new PickResult(view, x, y)));
        return menu.getItems().isEmpty() ? null : menu;
    }

    /** The scene of the dialog of a new room the list asks, styled and laid out as it would be when shown. */
    static Scene newRoomDialog(ChatList list) {
        Stage stage = list.newRoomDialog();
        assertNotNull(stage, "the list asks no new room");
        return laidOutScene(stage);
    }
}
