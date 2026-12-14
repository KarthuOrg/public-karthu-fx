package org.karthu.fx.chat;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.ComboInput;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatViewSettingsTest.button;
import static org.karthu.fx.chat.ChatViewSettingsTest.buttonTexts;
import static org.karthu.fx.chat.ChatViewSettingsTest.dialog;
import static org.karthu.fx.chat.ChatViewSettingsTest.settingsButton;

/**
 * The sound of a conversation in the chat view's settings dialog: the dropdown of the model's sounds and the volume,
 * which the reader hears while choosing and which <i>OK</i> writes into the room. Driven through the view's public
 * interface in a themed scene that is never shown, with a recorder in place of the player, so that no test makes a
 * sound.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSoundSettingTest {

    private static final ChatSound PING = new ChatSound("ping", "Ping", "file:/ping.wav");
    private static final ChatSound BELL = new ChatSound("bell", "Bell", "file:/bell.wav");

    /** What the player was asked to play, in order. */
    private final List<String> played = new ArrayList<>();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("without sounds in the model the dialog holds no sound setting, and nothing opens it")
    void noSoundsNoSetting() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertNull(settingsButton(view), "a settings button without sounds and without onSave");
    }

    @Test
    @DisplayName("sounds in the model open the dialog on their own, with the block under the heading and the buttons"
            + " that write")
    void soundsAloneShowTheBlock() {
        ChatView view = ringing(new ChatTestHost());

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertEquals("Notification sound", heading(dialog).getText());
        assertEquals(List.of("Ping", "Bell"), sound(dialog).getItems().stream().map(ChatSound::name).toList());
        assertEquals("No sound", sound(dialog).getEmptyText());
        assertEquals(0, volume(dialog).getMin());
        assertEquals(100, volume(dialog).getMax());
        assertEquals(List.of("Cancel", "OK"), buttonTexts(dialog));
    }

    @Test
    @DisplayName("the dialog shows the room's sound and its volume as a percentage")
    void theDialogShowsTheRoomsSound() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        ChatRoom room = host.model.getOpenRoom();
        room.setNotificationSound(BELL);
        room.setVolume(0.8);

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertSame(BELL, sound(dialog).getValue());
        assertEquals(80, volume(dialog).getValue());
        assertEquals("80%", percentage(dialog).getText());
    }

    @Test
    @DisplayName("a room whose reader chose nothing shows the first sound, the one that rings for it")
    void unchosenRoomShowsTheFirst() {
        ChatView view = ringing(new ChatTestHost());

        settingsButton(view).fire();

        assertSame(PING, sound(dialog(view)).getValue());
    }

    @Test
    @DisplayName("a room set to silence shows the empty entry, with the volume disabled")
    void silentRoomShowsTheEmptyEntry() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        host.model.getOpenRoom().setNotificationSound(ChatSound.NONE);

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertNull(sound(dialog).getValue());
        assertTrue(volume(dialog).isDisabled(), "the volume of a silent room");
    }

    @Test
    @DisplayName("choosing a sound plays it at the volume shown, and choosing silence plays nothing")
    void choosingPlays() {
        ChatView view = ringing(new ChatTestHost());
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        volume(dialog).setValue(80);
        sound(dialog).setValue(BELL);
        sound(dialog).setValue(null);

        assertEquals(List.of("bell at 0.8"), played);
    }

    @Test
    @DisplayName("letting go of the volume plays the sound, and so does a key released on it")
    void theVolumePlays() {
        ChatView view = ringing(new ChatTestHost());
        settingsButton(view).fire();
        Scene dialog = dialog(view);
        Slider volume = volume(dialog);

        volume.setValueChanging(true);
        volume.setValue(30);
        volume.setValueChanging(false);
        volume.setValue(40);
        volume.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.RIGHT, false, false, false, false));

        assertEquals(List.of("ping at 0.3", "ping at 0.4"), played);
    }

    @Test
    @DisplayName("while every sound is off the block says so, and a preview is still heard")
    void whileSoundsAreOff() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        host.model.setSoundsOff(true);

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(BELL);

        assertEquals("Every sound is off at the moment.", switchedOff(dialog).getText());
        assertTrue(switchedOff(dialog).isVisible());
        assertEquals(List.of("bell at 0.5"), played);
    }

    @Test
    @DisplayName("the line about the switch is away while the sounds are on")
    void whileSoundsAreOn() {
        ChatView view = ringing(new ChatTestHost());

        settingsButton(view).fire();

        assertFalse(switchedOff(dialog(view)).isVisible(), "the line while the sounds are on");
    }

    @Test
    @DisplayName("OK writes the chosen sound and the volume into the room")
    void okWrites() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(BELL);
        volume(dialog).setValue(25);
        button(dialog, "OK").fire();

        assertSame(BELL, room.getNotificationSound());
        assertEquals(0.25, room.getVolume());
    }

    @Test
    @DisplayName("OK writes the empty entry as the sound of silence")
    void okWritesSilence() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(null);
        button(dialog, "OK").fire();

        assertSame(ChatSound.NONE, room.getNotificationSound());
    }

    @Test
    @DisplayName("Cancel writes neither the sound nor the volume")
    void cancelWritesNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = ringing(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(BELL);
        volume(dialog).setValue(25);
        button(dialog, "Cancel").fire();

        assertNull(room.getNotificationSound());
        assertEquals(0.5, room.getVolume());
    }

    @Test
    @DisplayName("the sound setting stands below the save setting when the view saves files too")
    void bothSettings() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.getSounds().setAll(PING, BELL);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertEquals("Save files", ((Label) dialog.getRoot().lookup(".chat-settings-label")).getText());
        assertNotNull(sound(dialog), "no sound setting beside the save setting");
        assertTrue(sceneY(heading(dialog)) > sceneY(dialog.getRoot().lookup(".chat-settings-path")),
                "the sound setting below the save setting");
    }

    /** A view of a model that has sounds and a recorder in place of its player, with a direct room open. */
    private ChatView ringing(ChatTestHost host) {
        ChatRoom room = host.direct(host.anna);
        host.model.getSounds().setAll(PING, BELL);
        host.model.setSoundPlayer((sound, volume) -> played.add(sound.id() + " at " + volume));
        host.model.setOpenRoom(room);
        return laidOut(host.view());
    }

    private static Label heading(Scene dialog) {
        return (Label) dialog.getRoot().lookup(".chat-settings-sound-label");
    }

    @SuppressWarnings("unchecked")
    private static ComboInput<ChatSound> sound(Scene dialog) {
        return (ComboInput<ChatSound>) dialog.getRoot().lookup(".chat-settings-sound");
    }

    private static Slider volume(Scene dialog) {
        return (Slider) dialog.getRoot().lookup(".chat-settings-volume");
    }

    private static Label percentage(Scene dialog) {
        return (Label) dialog.getRoot().lookup(".chat-settings-volume-value");
    }

    private static Label switchedOff(Scene dialog) {
        return (Label) dialog.getRoot().lookup(".chat-settings-sounds-off");
    }

    private static double sceneY(javafx.scene.Node node) {
        return node.localToScene(node.getBoundsInLocal()).getMinY();
    }
}
