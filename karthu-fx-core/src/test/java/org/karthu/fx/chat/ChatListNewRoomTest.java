package org.karthu.fx.chat;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatListFoldersTest.entries;
import static org.karthu.fx.chat.ChatListFoldersTest.rightClick;
import static org.karthu.fx.chat.ChatListTest.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatViewMembersTest.button;
import static org.karthu.fx.chat.ChatViewMembersTest.buttonTexts;
import static org.karthu.fx.chat.ChatViewMembersTest.laidOutScene;
import static org.karthu.fx.chat.ChatViewMembersTest.person;
import static org.karthu.fx.chat.ChatViewMembersTest.persons;

/**
 * <i>New room</i> and <i>Remove from list</i> of the chat list, through its public interface, driven by a small test
 * host in a themed scene that is never shown: the button, the context menu's entry and the command that open the
 * dialog for a new room's name and the persons to invite, which the list builds without showing it, and the entry for
 * a room the host marks as ended. The tests run on the JavaFX thread, as the host drives the list there.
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
    @DisplayName("the context menu of a room and of a folder ends in New room... while the host offers it, which opens"
            + " the same dialog")
    void newRoomInTheContextMenu() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));

        assertFalse(entries(rightClick(list, "Anna").getItems()).contains("New room..."), "without the handler");

        List<String> created = new ArrayList<>();
        list.setOnNewRoom((name, persons) -> created.add(name));
        ContextMenu menu = rightClick(list, "Anna");
        List<String> entries = entries(menu.getItems());
        assertEquals(List.of("", "New room..."), entries.subList(entries.size() - 2, entries.size()));
        MenuItem entry = menu.getItems().getLast();
        entry.fire();
        Scene dialog = newRoomDialog(list);
        assertNull(dialog.getRoot().lookup(".chat-persons-choice"), "persons the host did not give");
        ((TextField) dialog.getRoot().lookup(".chat-persons-name")).setText("Book club");
        button(dialog, "Create").fire();
        assertEquals(List.of("Book club"), created);
    }

    @Test
    @DisplayName("Remove from list shows in the context menu of a room the host marks as ended, while the host offers"
            + " it, and hands the host the room")
    void removeFromList() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));
        List<ChatRoom> removed = new ArrayList<>();

        family.setEnded(true);
        assertFalse(entries(rightClick(list, "Family").getItems()).contains("Remove from list"),
                "Remove from list without the handler");

        list.setOnRemoveFromList(removed::add);
        assertFalse(entries(rightClick(list, "Anna").getItems()).contains("Remove from list"),
                "Remove from list for a room that has not ended");
        ContextMenu menu = rightClick(list, "Family");
        MenuItem remove = menu.getItems().stream()
                .filter(item -> "Remove from list".equals(item.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no Remove from list in " + entries(menu.getItems())));
        remove.fire();
        assertEquals(List.of(family), removed);
        assertFalse(removed.contains(anna));
    }

    @Test
    @DisplayName("registerCommands adds New room, without a key, in the list's context, named by the texts and"
            + " disabled while the host does not offer it; it opens the dialog")
    void newRoomCommand() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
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
        assertTrue(command.isDisabled(), "enabled without the handler");

        list.setOnNewRoom((name, persons) -> { });
        assertFalse(command.isDisabled(), "disabled with the handler");
        MenuItem item = new MenuItem();
        command.bind(item);
        item.fire();
        assertNotNull(list.newRoomDialog(), "the command opens no dialog");

        host.model.getTexts().setNewRoomTooltipText("Neuer Raum");
        assertEquals("Neuer Raum", command.getName());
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

    /** The scene of the dialog of a new room the list asks, styled and laid out as it would be when shown. */
    static Scene newRoomDialog(ChatList list) {
        Stage stage = list.newRoomDialog();
        assertNotNull(stage, "the list asks no new room");
        return laidOutScene(stage);
    }
}
