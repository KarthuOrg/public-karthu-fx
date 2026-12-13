package org.karthu.fx.chat;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.form.PathInput;
import org.karthu.fx.form.PathMode;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * The settings of a conversation through the chat view's public interface, driven by a small test host in a themed
 * scene that is never shown: the settings button in the header, and its small dialog with the one setting <i>Save
 * files</i>, <i>Ask each time</i> or <i>Into this folder</i> with a folder field, which writes the room's save mode and
 * folder. The view shows the dialog only in a shown window, so the tests answer it in its own scene. They run on the
 * JavaFX thread, where a window has to be made even when it is never shown.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSettingsTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the header ends in the settings button, an icon button out of the tab order with a tooltip and an"
            + " accessible text, while the view saves files")
    void settingsButton() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertNull(settingsButton(view), "a settings button without onSave");

        view.setOnSave((file, target) -> { });
        relayOut(view);
        Button settings = settingsButton(view);
        assertNotNull(settings, "no settings button");
        assertTrue(settings.getStyleClass().contains("icon-button"));
        assertFalse(settings.isFocusTraversable());
        assertEquals("Chat settings", settings.getTooltip().getText());
        assertEquals("Chat settings", settings.getAccessibleText());
        assertEquals(sceneBounds(view.lookup(".chat-header")).getMaxX(), sceneBounds(settings).getMaxX(), 20,
                "not at the header's end");
    }

    @Test
    @DisplayName("the dialog shows the room's setting: Ask each time chosen, the folder field disabled with the room's"
            + " folder, where the save dialog starts")
    void dialogShowsTheSetting() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(temp);
        ChatView view = settingsOf(host, room);

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertEquals("Chat settings: Anna", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Save files", ((Label) dialog.getRoot().lookup(".chat-settings-label")).getText());
        assertEquals("Ask each time", ask(dialog).getText());
        assertEquals("Into this folder", intoFolder(dialog).getText());
        assertTrue(ask(dialog).isSelected());
        assertFalse(intoFolder(dialog).isSelected());
        assertTrue(folder(dialog).isDisabled(), "the folder field is enabled");
        assertEquals(PathMode.DIRECTORY, folder(dialog).getMode());
        assertEquals(temp.toString(), folder(dialog).getValue());
        assertEquals(List.of("Cancel", "OK"), buttonTexts(dialog));
        assertTrue(button(dialog, "OK").isDefaultButton(), "OK is not the default");
        assertTrue(button(dialog, "Cancel").isCancelButton(), "Escape does not cancel");
    }

    @Test
    @DisplayName("Into this folder enables the folder field; OK, enabled once it holds a folder, writes the mode and"
            + " the folder to the room and closes the dialog")
    void chooseAFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = settingsOf(host, room);
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        intoFolder(dialog).fire();
        assertFalse(folder(dialog).isDisabled(), "the folder field is disabled");
        assertTrue(button(dialog, "OK").isDisabled(), "OK without a folder");
        folder(dialog).setValue("school");
        assertTrue(button(dialog, "OK").isDisabled(), "OK with a relative folder");
        folder(dialog).setValue(temp.toString());
        assertFalse(button(dialog, "OK").isDisabled(), "OK is disabled");
        assertEquals(ChatSaveMode.ASK, room.getSaveMode(), "written before OK");

        button(dialog, "OK").fire();

        assertEquals(ChatSaveMode.FOLDER, room.getSaveMode());
        assertEquals(temp, room.getSaveFolder());
        assertNull(view.settingsDialog(), "the dialog stays");
    }

    @Test
    @DisplayName("Ask each time writes the mode and keeps the room's folder, where the save dialog then starts")
    void backToAsking() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatView view = settingsOf(host, room);
        settingsButton(view).fire();
        Scene dialog = dialog(view);
        assertTrue(intoFolder(dialog).isSelected());
        assertFalse(folder(dialog).isDisabled());

        ask(dialog).fire();
        assertTrue(folder(dialog).isDisabled(), "the folder field is enabled");
        folder(dialog).setValue("");
        assertFalse(button(dialog, "OK").isDisabled(), "OK is disabled");
        button(dialog, "OK").fire();

        assertEquals(ChatSaveMode.ASK, room.getSaveMode());
        assertEquals(temp, room.getSaveFolder());
    }

    @Test
    @DisplayName("Enter on a choice of the setting presses OK, which writes the setting as it is, instead of picking"
            + " the choice")
    void enterOnAChoicePressesOk() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = settingsOf(host, room);
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        ChatViewMembersTest.press(intoFolder(dialog), KeyCode.ENTER);

        assertFalse(intoFolder(dialog).isSelected(), "Enter picked Into this folder");
        assertEquals(ChatSaveMode.ASK, room.getSaveMode());
        assertNull(view.settingsDialog(), "the dialog stays");
    }

    @Test
    @DisplayName("Cancel closes the dialog and leaves the room as it was")
    void cancel() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = settingsOf(host, room);
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        intoFolder(dialog).fire();
        folder(dialog).setValue(temp.toString());
        button(dialog, "Cancel").fire();

        assertEquals(ChatSaveMode.ASK, room.getSaveMode());
        assertNull(room.getSaveFolder());
        assertNull(view.settingsDialog(), "the dialog stays");
    }

    @Test
    @DisplayName("the button and the dialog take their texts from the model's texts")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = settingsOf(host, room);
        ChatTexts texts = host.model.getTexts();
        texts.setChatSettingsText("Einstellungen");
        texts.setChatSettingsTitleText("Einstellungen: {0}");
        texts.setSaveFilesText("Dateien speichern");
        texts.setAskEachTimeText("Jedes Mal fragen");
        texts.setIntoFolderText("In diesen Ordner");
        texts.setSaveFolderPromptText("Ordner wählen");
        texts.setApplySettingsText("Übernehmen");
        texts.setCancelSettingsText("Abbrechen");
        relayOut(view);

        assertEquals("Einstellungen", settingsButton(view).getTooltip().getText());
        assertEquals("Einstellungen", settingsButton(view).getAccessibleText());
        settingsButton(view).fire();
        Scene dialog = dialog(view);
        assertEquals("Einstellungen: Anna", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Dateien speichern", ((Label) dialog.getRoot().lookup(".chat-settings-label")).getText());
        assertEquals("Jedes Mal fragen", ask(dialog).getText());
        assertEquals("In diesen Ordner", intoFolder(dialog).getText());
        assertEquals("Ordner wählen", folder(dialog).getPromptText());
        assertEquals(List.of("Abbrechen", "Übernehmen"), buttonTexts(dialog));
    }

    // --- The host ----------------------------------------------------------------------------------------------------

    /** A view that saves files, laid out with the room open. */
    private static ChatView settingsOf(ChatTestHost host, ChatRoom room) {
        host.model.setOpenRoom(room);
        return laidOut(host.viewSavingFiles());
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The settings button in the header while one shows, else null. */
    static Button settingsButton(ChatView view) {
        return shownNode(view, ".chat-settings-button") instanceof Button button ? button : null;
    }

    /**
     * The scene of the settings dialog the view shows, styled and laid out as it would be when shown. The view shows it
     * only in a shown window, so a test answers it here without a window.
     */
    static Scene dialog(ChatView view) {
        Stage stage = view.settingsDialog();
        assertNotNull(stage, "the view shows no settings dialog");
        Scene scene = stage.getScene();
        Parent root = scene.getRoot();
        root.applyCss();
        root.autosize();
        root.layout();
        return scene;
    }

    static RadioButton ask(Scene dialog) {
        return (RadioButton) dialog.getRoot().lookup(".chat-settings-ask");
    }

    static RadioButton intoFolder(Scene dialog) {
        return (RadioButton) dialog.getRoot().lookup(".chat-settings-folder");
    }

    static PathInput folder(Scene dialog) {
        return (PathInput) dialog.getRoot().lookup(".chat-settings-path");
    }

    /** The texts of the dialog's buttons, from left to right. */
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
                .orElseGet(() -> fail("no button " + text + " in " + buttonTexts(dialog)));
    }
}
