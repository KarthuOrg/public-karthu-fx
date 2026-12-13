package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.noted;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatViewSettingsTest.dialog;
import static org.karthu.fx.chat.ChatViewSettingsTest.settingsButton;

/**
 * The members and the room's actions in a room's settings dialog through the chat view's public interface, driven by a
 * small test host in a themed scene that is never shown: the members and invitations the host gives, with the host's
 * states and the actions it offers for each line and for the room, each calling the host, those that ask first through
 * a dialog the view builds without showing it; the dialog's buttons and its closing with its room. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewMembersTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room whose host gives member lines has the settings button also without saving, and its dialog"
            + " lists the members and the invitations with the host's states and a button per action, each calling"
            + " the host; the dialog follows the host's changes")
    void membersSection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        List<String> calls = new ArrayList<>();
        room.getMemberLines().addAll(
                new ChatMemberLine(host.me, "Creator", List.of()),
                new ChatMemberLine(host.anna, "Member",
                        List.of(new ChatAction.Run("Remove", () -> noted(calls, "remove anna")))),
                new ChatMemberLine(host.carl, "Invited until 17 Dec",
                        List.of(new ChatAction.Run("Withdraw", () -> noted(calls, "withdraw carl")))));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertNotNull(settingsButton(view), "no settings button for the members");
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertEquals("Members", ((Label) dialog.getRoot().lookup(".chat-settings-members-label")).getText());
        assertEquals(List.of("Lena | Creator", "Anna | Member | Remove", "Carl | Invited until 17 Dec | Withdraw"),
                memberRows(dialog));
        assertNull(dialog.getRoot().lookup(".chat-settings-ask"), "the save setting without saving");

        memberAction(dialog, "Carl", "Withdraw").fire();
        assertEquals(List.of("withdraw carl"), calls);

        room.getMemberLines().removeLast();
        room.getMemberLines().set(1, new ChatMemberLine(host.anna, "Admin", List.of()));
        assertEquals(List.of("Lena | Creator", "Anna | Admin"), memberRows(dialog(view)));
    }

    @Test
    @DisplayName("without member lines and room actions the settings button shows only while the view saves files,"
            + " and the dialog then holds the save setting alone; with both, the members come after the save setting")
    void settingsButtonForTheMembers() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertNull(settingsButton(view), "a settings button without members and without saving");
        room.getRoomActions().add(new ChatAction.Run("Leave", () -> null));
        relayOut(view);
        assertNotNull(settingsButton(view), "no settings button for the room's actions");
        room.getRoomActions().clear();
        relayOut(view);
        assertNull(settingsButton(view), "the settings button stays");

        view.setOnSave((file, target) -> { });
        relayOut(view);
        settingsButton(view).fire();
        assertNull(shownIn(dialog(view), ".chat-settings-members"), "a members section without members");
        assertNotNull(dialog(view).getRoot().lookup(".chat-settings-ask"), "no save setting");

        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member", List.of()));
        Scene dialog = dialog(view);
        Node members = shownIn(dialog, ".chat-settings-members");
        assertNotNull(members, "no members section");
        assertTrue(ChatTestHost.sceneBounds(members).getMinY()
                > ChatTestHost.sceneBounds(dialog.getRoot().lookup(".chat-settings-ask")).getMaxY(),
                "the members not after the save setting");
    }

    @Test
    @DisplayName("the room's actions stand in a group of their own after the members, under the heading Room; each"
            + " group shows while it has something, and the headings follow the texts")
    void roomGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        room.getRoomActions().add(new ChatAction.Run("Rename", () -> null));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        Scene dialog = dialog(view);
        assertNull(shownIn(dialog, ".chat-settings-members"), "the members without member lines");
        Node group = shownIn(dialog, ".chat-settings-room");
        assertNotNull(group, "no group of the room's actions");
        assertEquals("Room", ((Label) group.lookup(".chat-settings-room-label")).getText());
        assertTrue(group.lookup(".chat-settings-room-actions").isVisible(), "the room's actions are hidden");
        assertEquals(List.of("Rename"), roomActions(dialog));
        assertNull(group.lookup(".chat-settings-member"), "a member among the room's actions");

        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member", List.of()));
        dialog = dialog(view);
        Node members = shownIn(dialog, ".chat-settings-members");
        assertNotNull(members, "no members");
        assertNull(members.lookup(".chat-settings-room-action"), "a room's action among the members");
        assertTrue(ChatTestHost.sceneBounds(shownIn(dialog, ".chat-settings-room")).getMinY()
                > ChatTestHost.sceneBounds(members).getMaxY(), "the room's actions not after the members");

        host.model.getTexts().setRoomActionsText("Raum");
        host.model.getTexts().setMembersText("Mitglieder");
        dialog = dialog(view);
        assertEquals("Raum", ((Label) dialog.getRoot().lookup(".chat-settings-room-label")).getText());
        assertEquals("Mitglieder", ((Label) dialog.getRoot().lookup(".chat-settings-members-label")).getText());
    }

    @Test
    @DisplayName("without the save setting the dialog has one button, Close, the default and the cancel button,"
            + " which closes it; with the save setting it keeps Cancel and OK")
    void oneClosingButton() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member", List.of()));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        assertEquals(List.of("Close"), buttonTexts(dialog(view)));
        Button close = button(dialog(view), "Close");
        assertTrue(close.isDefaultButton() && close.isCancelButton(), "Enter or Escape does not close");
        assertTrue(close.getStyleClass().contains("chat-settings-close"));
        close.fire();
        assertNull(view.settingsDialog(), "the dialog stays");

        host.model.getTexts().setCloseSettingsText("Schließen");
        settingsButton(view).fire();
        assertEquals(List.of("Schließen"), buttonTexts(dialog(view)));
        button(dialog(view), "Schließen").fire();

        view.setOnSave((file, target) -> { });
        relayOut(view);
        settingsButton(view).fire();
        assertEquals(List.of("Cancel", "OK"), buttonTexts(dialog(view)));
    }

    @Test
    @DisplayName("the dialog closes when its room is no longer the open room, when the room leaves the model, and"
            + " when the room has nothing left to show, as after Leave room")
    void dialogClosesWithItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna);
        ChatRoom work = host.group("Work", host.ben);
        for (ChatRoom room : List.of(family, work)) {
            room.getMemberLines().add(new ChatMemberLine(host.anna, "Member", List.of()));
            room.getRoomActions().add(new ChatAction.Run("Leave room", () -> null));
        }
        host.model.setOpenRoom(family);
        ChatView view = laidOut(host.view());

        settingsButton(view).fire();
        host.model.setOpenRoom(work);
        assertNull(view.settingsDialog(), "the dialog of another room stays open");

        settingsButton(view).fire();
        host.model.getRooms().remove(work);
        assertNull(view.settingsDialog(), "the dialog of a room that left the model stays open");

        host.model.setOpenRoom(family);
        relayOut(view);
        settingsButton(view).fire();
        family.getRoomActions().clear();
        assertNotNull(view.settingsDialog(), "the dialog closes while it has members to show");
        family.getMemberLines().clear();
        assertNull(view.settingsDialog(), "an empty dialog stays open");

        family.getMemberLines().add(new ChatMemberLine(host.anna, "Member", List.of()));
        view.setOnSave((file, target) -> { });
        relayOut(view);
        settingsButton(view).fire();
        family.getMemberLines().clear();
        assertNotNull(view.settingsDialog(), "the dialog closes while it holds the save setting");
    }

    @Test
    @DisplayName("the room's actions are buttons: Run calls the host at once, Confirm asks first"
            + " with the host's question, its text on the confirming button and Cancel the default, and calls the host"
            + " only once confirmed")
    void roomActionsAndConfirm() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        List<String> calls = new ArrayList<>();
        room.getRoomActions().addAll(
                new ChatAction.Run("Mute", () -> noted(calls, "mute")),
                new ChatAction.Confirm("Leave room", "Leave Family? You will no longer read its messages.",
                        () -> noted(calls, "leave")));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        assertEquals(List.of("Mute", "Leave room"), roomActions(dialog(view)));
        roomAction(dialog(view), "Mute").fire();
        assertEquals(List.of("mute"), calls);

        roomAction(dialog(view), "Leave room").fire();
        Scene asked = actionDialog(view);
        assertEquals("Leave Family? You will no longer read its messages.",
                ((Label) asked.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Cancel", "Leave room"), buttonTexts(asked));
        assertTrue(button(asked, "Cancel").isDefaultButton(), "Enter confirms");
        button(asked, "Cancel").fire();
        assertEquals(List.of("mute"), calls, "the host was called without a confirmation");
        assertNull(view.actionDialog(), "the question stays");

        roomAction(dialog(view), "Leave room").fire();
        button(actionDialog(view), "Leave room").fire();
        assertEquals(List.of("mute", "leave"), calls);
        assertNull(view.actionDialog(), "the question stays");
    }

    @Test
    @DisplayName("a destructive Confirm shows its confirming button as a danger button, Cancel still the default; one"
            + " that is not shows it plain")
    void destructiveConfirm() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        room.getRoomActions().addAll(
                new ChatAction.Confirm("Mute", "Mute Family?", () -> null),
                new ChatAction.Confirm("Delete room", "Delete Family for everyone?", true, () -> null));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        roomAction(dialog(view), "Delete room").fire();
        Scene asked = actionDialog(view);
        assertTrue(button(asked, "Delete room").getStyleClass().contains("danger-button"), "not a danger button");
        assertFalse(button(asked, "Delete room").getStyleClass().contains("primary-button"), "in the accent");
        assertTrue(button(asked, "Cancel").isDefaultButton(), "Enter deletes");
        button(asked, "Cancel").fire();

        roomAction(dialog(view), "Mute").fire();
        assertFalse(button(actionDialog(view), "Mute").getStyleClass().contains("danger-button"), "a danger button");
    }

    @Test
    @DisplayName("the host is called once the reader confirmed, named or chose; while the stage of an action runs,"
            + " every action button of the settings waits, the members' and the room's, also when the host changes"
            + " them, and they come back once it completes")
    void buttonsWaitForTheStage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        List<String> calls = new ArrayList<>();
        CompletableFuture<Void> leaving = new CompletableFuture<>();
        CompletableFuture<Void> renaming = new CompletableFuture<>();
        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member",
                List.of(new ChatAction.Run("Remove", () -> noted(calls, "remove anna")))));
        room.getRoomActions().addAll(
                new ChatAction.AskName("Rename", "Family", name -> {
                    calls.add("rename " + name);
                    return renaming;
                }),
                new ChatAction.Confirm("Leave room", "Leave Family?", () -> {
                    calls.add("leave");
                    return leaving;
                }));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        roomAction(dialog(view), "Leave room").fire();
        assertFalse(memberAction(dialog(view), "Anna", "Remove").isDisabled(), "a button waits for a question");
        button(actionDialog(view), "Leave room").fire();
        assertEquals(List.of("leave"), calls);
        assertTrue(memberAction(dialog(view), "Anna", "Remove").isDisabled(), "a member's button is ready");
        assertTrue(roomAction(dialog(view), "Rename").isDisabled(), "a room's button is ready");
        memberAction(dialog(view), "Anna", "Remove").fire();
        assertEquals(List.of("leave"), calls);

        room.getMemberLines().add(new ChatMemberLine(host.ben, "Member",
                List.of(new ChatAction.Run("Remove", () -> noted(calls, "remove ben")))));
        assertTrue(memberAction(dialog(view), "Ben", "Remove").isDisabled(), "a new member's button is ready");

        leaving.complete(null);
        assertFalse(memberAction(dialog(view), "Ben", "Remove").isDisabled(), "a button still waits");
        roomAction(dialog(view), "Rename").fire();
        ((TextField) actionDialog(view).getRoot().lookup(".custom-dialog-input")).setText("Kellers");
        button(actionDialog(view), "Rename").fire();
        assertEquals(List.of("leave", "rename Kellers"), calls);
        assertTrue(roomAction(dialog(view), "Leave room").isDisabled(), "Leave room is ready while Rename runs");
        renaming.completeExceptionally(new IllegalStateException("refused"));
        assertFalse(roomAction(dialog(view), "Leave room").isDisabled(), "Leave room still waits");
    }

    @Test
    @DisplayName("AskName asks a name with the host's start value and hands the host the name without the whitespace"
            + " around it; a blank name and Cancel hand nothing")
    void askName() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        List<String> names = new ArrayList<>();
        room.getRoomActions().add(new ChatAction.AskName("Rename", "Family", name -> noted(names, name)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        roomAction(dialog(view), "Rename").fire();
        Scene asked = actionDialog(view);
        assertEquals("Name", ((Label) asked.getRoot().lookup(".custom-dialog-header-text")).getText());
        TextField field = (TextField) asked.getRoot().lookup(".custom-dialog-input");
        assertEquals("Family", field.getText());
        assertEquals(List.of("Cancel", "Rename"), buttonTexts(asked));

        field.setText("   ");
        button(asked, "Rename").fire();
        assertEquals(List.of(), names, "a blank name");

        roomAction(dialog(view), "Rename").fire();
        ((TextField) actionDialog(view).getRoot().lookup(".custom-dialog-input")).setText("  The Kellers ");
        button(actionDialog(view), "Cancel").fire();
        assertEquals(List.of(), names, "a name the reader cancelled");

        roomAction(dialog(view), "Rename").fire();
        ((TextField) actionDialog(view).getRoot().lookup(".custom-dialog-input")).setText("  The Kellers ");
        button(actionDialog(view), "Rename").fire();
        assertEquals(List.of("The Kellers"), names);
    }

    @Test
    @DisplayName("AskPersons offers the host's persons to choose, its button enabled once one is chosen, and hands"
            + " the host those chosen in the host's order; Cancel hands nothing")
    void askPersons() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        List<List<ChatPerson>> invited = new ArrayList<>();
        room.getRoomActions().add(new ChatAction.AskPersons("Invite", List.of(host.ben, host.carl, host.dora),
                persons -> {
                    invited.add(persons);
                    return null;
                }));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        roomAction(dialog(view), "Invite").fire();
        Scene asked = actionDialog(view);
        assertEquals(List.of("Ben", "Carl", "Dora"), persons(asked));
        assertNull(shownIn(asked, ".chat-persons-name"), "a name field for persons alone");
        assertTrue(button(asked, "Invite").isDisabled(), "Invite without a person");
        person(asked, "Dora").setSelected(true);
        person(asked, "Ben").setSelected(true);
        assertFalse(button(asked, "Invite").isDisabled(), "Invite stays disabled");
        button(asked, "Invite").fire();
        assertEquals(List.of(List.of(host.ben, host.dora)), invited);
        assertNull(view.actionDialog(), "the dialog stays");

        roomAction(dialog(view), "Invite").fire();
        person(actionDialog(view), "Carl").setSelected(true);
        button(actionDialog(view), "Cancel").fire();
        assertEquals(1, invited.size(), "the host got persons the reader cancelled");
    }

    @Test
    @DisplayName("Enter on a person's choice presses the dialog's default button instead of ticking the person, and"
            + " does nothing while that button is disabled; Space still ticks")
    void enterOnAChoicePressesTheDefaultButton() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        List<List<ChatPerson>> invited = new ArrayList<>();
        room.getRoomActions().add(new ChatAction.AskPersons("Invite", List.of(host.ben, host.carl),
                persons -> {
                    invited.add(persons);
                    return null;
                }));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();
        roomAction(dialog(view), "Invite").fire();
        Scene asked = actionDialog(view);
        CheckBox ben = person(asked, "Ben");

        press(ben, KeyCode.ENTER);
        assertFalse(ben.isSelected(), "Enter ticked Ben");
        assertTrue(invited.isEmpty(), "Enter pressed the disabled Invite");
        press(ben, KeyCode.SPACE);
        assertTrue(ben.isSelected(), "Space did not tick Ben");
        press(ben, KeyCode.ENTER);
        assertTrue(ben.isSelected(), "Enter unticked Ben");
        assertEquals(List.of(List.of(host.ben)), invited);
        assertNull(view.actionDialog(), "the dialog stays");
    }

    /** Presses and releases a key on a node, as the keyboard does on the node that has the focus. */
    static void press(Node node, KeyCode key) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", key, false, false, false, false));
    }

    @Test
    @DisplayName("the members' and the room's actions are disabled while the connection is not there")
    void actionsNeedTheConnection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member",
                List.of(new ChatAction.Run("Remove", () -> null))));
        room.getRoomActions().add(new ChatAction.Run("Leave", () -> null));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        host.model.setConnection(ChatConnection.notConnected());
        assertTrue(memberAction(dialog(view), "Anna", "Remove").isDisabled(), "Remove without the connection");
        assertTrue(roomAction(dialog(view), "Leave").isDisabled(), "Leave without the connection");

        host.model.setConnection(ChatConnection.connected());
        assertFalse(memberAction(dialog(view), "Anna", "Remove").isDisabled(), "Remove stays disabled");
        assertFalse(roomAction(dialog(view), "Leave").isDisabled(), "Leave stays disabled");
    }

    @Test
    @DisplayName("the dialog follows the host's changes also after a garbage collection: it holds its groups while it"
            + " shows, which the room and the buttons hold nothing of")
    void dialogFollowsAfterAGarbageCollection() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        room.getMemberLines().add(new ChatMemberLine(host.anna, "Member",
                List.of(new ChatAction.Run("Remove", () -> null))));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settingsButton(view).fire();

        collectGarbage();
        room.getMemberLines().setAll(new ChatMemberLine(host.anna, "Admin", List.of()));
        room.getRoomActions().add(new ChatAction.Run("Leave", () -> null));

        assertEquals(List.of("Anna | Admin"), memberRows(dialog(view)));
        assertEquals(List.of("Leave"), roomActions(dialog(view)));
    }

    /**
     * Runs the garbage collector until an object nothing holds is gone, with some allocation in between, since one
     * request is a hint only.
     */
    static void collectGarbage() {
        WeakReference<Object> nothing = new WeakReference<>(new Object());
        for (int attempt = 0; attempt < 20 && nothing.get() != null; attempt++) {
            System.gc();
            byte[][] garbage = new byte[64][];
            for (int index = 0; index < garbage.length; index++) {
                garbage[index] = new byte[16 * 1024];
            }
        }
        assertNull(nothing.get(), "no garbage collection");
    }

    // --- What the dialogs show ---------------------------------------------------------------------------------------

    /** The node of a style class in a dialog while it shows, else null. */
    static Node shownIn(Scene dialog, String selector) {
        Node node = dialog.getRoot().lookup(selector);
        return node != null && shown(node, dialog.getRoot()) && node.isManaged() ? node : null;
    }

    /** The rows of the members: a person's name, the state and the actions' texts, joined by bars. */
    static List<String> memberRows(Scene dialog) {
        List<String> rows = new ArrayList<>();
        for (Node row : dialog.getRoot().lookupAll(".chat-settings-member")) {
            List<String> parts = new ArrayList<>();
            parts.add(((Label) row.lookup(".chat-settings-member-name")).getText());
            parts.add(((Label) row.lookup(".chat-settings-member-state")).getText());
            for (Node action : row.lookupAll(".chat-settings-member-action")) {
                parts.add(((Button) action).getText());
            }
            rows.add(String.join(" | ", parts));
        }
        return rows;
    }

    /** The button of an action on a person's row of the members section. */
    static Button memberAction(Scene dialog, String name, String text) {
        for (Node row : dialog.getRoot().lookupAll(".chat-settings-member")) {
            if (name.equals(((Label) row.lookup(".chat-settings-member-name")).getText())) {
                for (Node action : row.lookupAll(".chat-settings-member-action")) {
                    if (text.equals(((Button) action).getText())) {
                        return (Button) action;
                    }
                }
            }
        }
        throw new AssertionError("no action " + text + " for " + name + " in " + memberRows(dialog));
    }

    /** The texts of the room's actions under the members. */
    static List<String> roomActions(Scene dialog) {
        return dialog.getRoot().lookupAll(".chat-settings-room-action").stream()
                .map(node -> ((Button) node).getText())
                .toList();
    }

    /** The button of a room's action under the members. */
    static Button roomAction(Scene dialog, String text) {
        return dialog.getRoot().lookupAll(".chat-settings-room-action").stream()
                .map(Button.class::cast)
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no room action " + text + " in " + roomActions(dialog)));
    }

    /**
     * The scene of the dialog an action asks, styled and laid out as it would be when shown. The view shows it only in
     * a shown window, so a test answers it here without a window.
     */
    static Scene actionDialog(ChatView view) {
        Stage stage = view.actionDialog();
        assertNotNull(stage, "the view asks nothing");
        return laidOutScene(stage);
    }

    /** A dialog's scene, styled and laid out as it would be when shown. */
    static Scene laidOutScene(Stage stage) {
        Scene scene = stage.getScene();
        Parent root = scene.getRoot();
        root.applyCss();
        root.autosize();
        root.layout();
        return scene;
    }

    /** The names of the persons a dialog offers to choose. */
    static List<String> persons(Scene dialog) {
        return dialog.getRoot().lookupAll(".chat-persons-choice").stream()
                .map(node -> ((CheckBox) node).getText())
                .toList();
    }

    /** The choice of a person in a dialog. */
    static CheckBox person(Scene dialog, String name) {
        return dialog.getRoot().lookupAll(".chat-persons-choice").stream()
                .map(CheckBox.class::cast)
                .filter(choice -> name.equals(choice.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no person " + name + " in " + persons(dialog)));
    }

    /** The texts of a dialog's buttons, from left to right. */
    static List<String> buttonTexts(Scene dialog) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(node -> ((Button) node).getText())
                .toList();
    }

    static Button button(Scene dialog, String text) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(Button.class::cast)
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button " + text + " in " + buttonTexts(dialog)));
    }
}
