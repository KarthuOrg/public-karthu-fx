package org.karthu.fx.chat;

import javafx.event.EventType;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.theme.ThemeManager;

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
        ChatView view = withSounds(new ChatTestHost());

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
    @DisplayName("the dialog shows the room's sound and its volume on a plain slider, without a scale and without a percentage,"
            + " while another slider of the theme keeps its scale")
    void theDialogShowsTheRoomsSound() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
        ChatRoom room = host.model.getOpenRoom();
        room.setNotificationSound(BELL);
        room.setVolume(0.8);

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertSame(BELL, sound(dialog).getValue());
        assertEquals(80, volume(dialog).getValue());
        assertFalse(volume(dialog).isShowTickMarks(), "tick marks on the volume");
        assertFalse(volume(dialog).isShowTickLabels(), "labels on the volume");
        for (Node label : dialog.getRoot().lookupAll(".label")) {
            String text = ((Label) label).getText();
            assertFalse(text != null && text.contains("%"), "a percentage in the dialog");
        }

        Slider other = new Slider();
        Scene themed = new Scene(new StackPane(other));
        ThemeManager.apply(themed);
        themed.getRoot().applyCss();
        assertTrue(other.isShowTickMarks(), "tick marks on another slider");
        assertTrue(other.isShowTickLabels(), "labels on another slider");
    }

    @Test
    @DisplayName("a room whose reader chose nothing shows the first sound, the one that plays for it")
    void unchosenRoomShowsTheFirst() {
        ChatView view = withSounds(new ChatTestHost());

        settingsButton(view).fire();

        assertSame(PING, sound(dialog(view)).getValue());
    }

    @Test
    @DisplayName("a room set to silence shows the empty entry, with the volume disabled")
    void silentRoomShowsTheEmptyEntry() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
        host.model.getOpenRoom().setNotificationSound(ChatSound.NONE);

        settingsButton(view).fire();
        Scene dialog = dialog(view);

        assertNull(sound(dialog).getValue());
        assertTrue(volume(dialog).isDisabled(), "the volume of a silent room");
    }

    @Test
    @DisplayName("choosing a sound plays it at the volume shown, and choosing silence plays nothing")
    void choosingPlays() {
        ChatView view = withSounds(new ChatTestHost());
        settingsButton(view).fire();
        Scene dialog = dialog(view);

        volume(dialog).setValue(80);
        sound(dialog).setValue(BELL);
        sound(dialog).setValue(null);

        assertEquals(List.of("bell at 0.8"), played);
    }

    @Test
    @DisplayName("dragging the volume plays the sound once, as the reader lets go of it")
    void aDragPlaysOnce() {
        Slider volume = openedVolume();
        Node thumb = volume.lookup(".thumb");

        mouse(thumb, MouseEvent.MOUSE_PRESSED, 8);
        mouse(thumb, MouseEvent.MOUSE_DRAGGED, 30);
        mouse(thumb, MouseEvent.MOUSE_DRAGGED, 60);
        assertEquals(List.of(), played, "a sound while the drag runs");
        mouse(thumb, MouseEvent.MOUSE_RELEASED, 60);

        assertTrue(volume.getValue() > 50, "the drag left the volume at " + volume.getValue());
        assertEquals(List.of(pingAt(volume)), played);
    }

    @Test
    @DisplayName("a click on the volume's track plays the sound once, at the volume it set")
    void aClickOnTheTrackPlaysOnce() {
        Slider volume = openedVolume();
        Region track = (Region) volume.lookup(".track");

        mouse(track, MouseEvent.MOUSE_PRESSED, track.getWidth() * 0.8);
        mouse(track, MouseEvent.MOUSE_RELEASED, track.getWidth() * 0.8);

        assertTrue(volume.getValue() > 70, "the click left the volume at " + volume.getValue());
        assertEquals(List.of(pingAt(volume)), played);
    }

    @Test
    @DisplayName("a key that changed the volume plays the sound once, as the reader lets go of it")
    void aKeyPlaysOnce() {
        for (KeyCode code : List.of(KeyCode.LEFT, KeyCode.RIGHT, KeyCode.HOME, KeyCode.END)) {
            played.clear();
            Slider volume = openedVolume();

            key(volume, KeyEvent.KEY_PRESSED, code);
            key(volume, KeyEvent.KEY_PRESSED, code);
            assertEquals(List.of(), played, () -> "a sound while " + code + " is down");
            key(volume, KeyEvent.KEY_RELEASED, code);

            assertTrue(volume.getValue() != 50, () -> code + " left the volume as it was");
            assertEquals(List.of(pingAt(volume)), played, () -> "after " + code);
        }
    }

    @Test
    @DisplayName("a release that changed nothing plays nothing: a click on the thumb, a second click at the same place"
            + " of the track, Tab, an arrow key at the end of the volume")
    void aReleaseThatChangedNothingIsSilent() {
        Slider volume = openedVolume();
        Node thumb = volume.lookup(".thumb");
        Region track = (Region) volume.lookup(".track");

        mouse(thumb, MouseEvent.MOUSE_PRESSED, 8);
        mouse(thumb, MouseEvent.MOUSE_RELEASED, 8);
        key(volume, KeyEvent.KEY_RELEASED, KeyCode.TAB);
        assertEquals(List.of(), played);

        for (int click = 0; click < 2; click++) {
            mouse(track, MouseEvent.MOUSE_PRESSED, track.getWidth());
            mouse(track, MouseEvent.MOUSE_RELEASED, track.getWidth());
        }
        key(volume, KeyEvent.KEY_PRESSED, KeyCode.RIGHT);
        key(volume, KeyEvent.KEY_RELEASED, KeyCode.RIGHT);

        assertEquals(List.of("ping at 1.0"), played);
    }

    @Test
    @DisplayName("while every sound is off the block says so, and a preview is still heard")
    void whileSoundsAreOff() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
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
        ChatView view = withSounds(new ChatTestHost());

        settingsButton(view).fire();

        assertFalse(switchedOff(dialog(view)).isVisible(), "the line while the sounds are on");
    }

    @Test
    @DisplayName("OK writes the chosen sound and the volume into the room")
    void okWrites() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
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
        ChatView view = withSounds(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(null);
        button(dialog, "OK").fire();

        assertSame(ChatSound.NONE, room.getNotificationSound());
    }

    @Test
    @DisplayName("OK leaves a room without a chosen sound without one while the dropdown is untouched")
    void okKeepsAnUnchosenRoomUnchosen() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        volume(dialog).setValue(25);
        button(dialog, "OK").fire();

        assertNull(room.getNotificationSound(), "the room plays whatever sound comes first");
        assertEquals(0.25, room.getVolume());
    }

    @Test
    @DisplayName("OK writes the first sound once the reader picked it, also after picking another one before")
    void okWritesTheFirstSoundOncePicked() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
        ChatRoom room = host.model.getOpenRoom();

        settingsButton(view).fire();
        Scene dialog = dialog(view);
        sound(dialog).setValue(BELL);
        sound(dialog).setValue(PING);
        button(dialog, "OK").fire();

        assertSame(PING, room.getNotificationSound());
    }

    @Test
    @DisplayName("Cancel writes neither the sound nor the volume")
    void cancelWritesNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = withSounds(host);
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
    private ChatView withSounds(ChatTestHost host) {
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

    /** The volume of the dialog of a chat that plays {@link #PING} at half its volume. */
    private Slider openedVolume() {
        ChatView view = withSounds(new ChatTestHost());
        settingsButton(view).fire();
        return volume(dialog(view));
    }

    /** What the player is asked for when {@link #PING} plays at the volume a slider shows. */
    private static String pingAt(Slider volume) {
        return "ping at " + volume.getValue() / 100;
    }

    /** A mouse event with the first button on a node, at an x of its own, as a press, a drag and a release arrive. */
    private static void mouse(Node node, EventType<MouseEvent> type, double x) {
        Point2D scene = node.localToScene(x, 2);
        node.fireEvent(new MouseEvent(type, scene.getX(), scene.getY(), scene.getX(), scene.getY(), MouseButton.PRIMARY,
                1, false, false, false, false, type != MouseEvent.MOUSE_RELEASED, false, false, false, false, true,
                new PickResult(node, scene.getX(), scene.getY())));
    }

    private static void key(Node node, EventType<KeyEvent> type, KeyCode code) {
        node.fireEvent(new KeyEvent(type, "", "", code, false, false, false, false));
    }

    private static Label switchedOff(Scene dialog) {
        return (Label) dialog.getRoot().lookup(".chat-settings-sounds-off");
    }

    private static double sceneY(javafx.scene.Node node) {
        return node.localToScene(node.getBoundsInLocal()).getMinY();
    }
}
