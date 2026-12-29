package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The notification sound a chat plays when something arrives, through the model alone: no view, no scene and no
 * window, since a reader in another tab hears it too. A recorder stands in for the player and a clock the test
 * advances itself stands in for the quiet period, so no test waits and no test makes a sound.
 */
class ChatNotificationSoundTest {

    private static final ChatSound PING = new ChatSound("ping", "Ping", "file:/ping.wav");
    private static final ChatSound BELL = new ChatSound("bell", "Bell", "file:/bell.wav");

    /** What the player was asked to play, in order. */
    private static final class Recorder implements ChatSoundPlayer {

        private final List<String> played = new ArrayList<>();

        @Override
        public void play(ChatSound sound, double volume) {
            played.add(sound.id() + " at " + volume);
        }
    }

    private final ChatModel model = new ChatModel();
    private final Recorder recorder = new Recorder();
    private final TestClock clock = TestClock.on(model);

    /** A model that plays its notification sounds: the two sounds, the recorder in place of the player. */
    private void withSounds() {
        model.getSounds().setAll(PING, BELL);
        model.setSoundPlayer(recorder);
    }

    /** A room of the model that has reported a count once, so that the next one is no longer its first. */
    private ChatRoom settled(String id) {
        ChatRoom room = new ChatRoom(id, ChatRoomKind.GROUP, id);
        room.setUnreadCount(1);
        model.getRooms().add(room);
        return room;
    }

    @Test
    @DisplayName("a model plays nothing of its own: no sounds, the standard player, the switch off")
    void modelDefaults() {
        assertTrue(model.getSounds().isEmpty());
        assertSame(ChatSoundPlayer.standard(), model.getSoundPlayer());
        assertFalse(model.isSoundsOff());
    }

    @Test
    @DisplayName("a room starts without a chosen sound, at half the volume, and keeps the volume within its range")
    void roomDefaults() {
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");

        assertNull(room.getNotificationSound());
        assertEquals(0.5, room.getVolume());

        room.setVolume(1.4);
        assertEquals(1.0, room.getVolume());
        room.setVolume(-0.2);
        assertEquals(0.0, room.getVolume());
    }

    @Test
    @DisplayName("a count that rises plays once, with the room's sound and volume")
    void risingCountPlays() {
        withSounds();
        ChatRoom room = settled("family");
        room.setNotificationSound(BELL);
        room.setVolume(0.8);

        room.setUnreadCount(2);

        assertEquals(List.of("bell at 0.8"), recorder.played);
    }

    @Test
    @DisplayName("a room whose reader chose no sound plays the first of the model's sounds")
    void unchosenRoomPlaysTheFirst() {
        withSounds();
        ChatRoom room = settled("family");

        room.setUnreadCount(2);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("a room brings its unread count into the model in silence, and its next message plays")
    void aRoomBringsItsCount() {
        withSounds();
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");
        room.setUnreadCount(7);
        model.getRooms().add(room);
        assertEquals(List.of(), recorder.played, "the room played as it joined the model");

        room.setUnreadCount(8);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("the first message in a room that had nothing unread plays")
    void theFirstMessageOfAQuietRoomPlays() {
        withSounds();
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");
        model.getRooms().add(room);

        room.setUnreadCount(1);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("a count that falls or stays is silent")
    void onlyARisePlays() {
        withSounds();
        ChatRoom room = settled("family");
        room.setUnreadCount(5);
        recorder.played.clear();

        room.setUnreadCount(2);
        room.setUnreadCount(0);

        assertEquals(List.of(), recorder.played);
    }

    @Test
    @DisplayName("nothing plays while the model is not connected")
    void silentWhileNotConnected() {
        withSounds();
        ChatRoom room = settled("family");
        model.setConnection(ChatConnection.notConnected());

        room.setUnreadCount(2);

        assertEquals(List.of(), recorder.played);
    }

    @Test
    @DisplayName("nothing plays while every sound is off")
    void silentWhileSoundsAreOff() {
        withSounds();
        ChatRoom room = settled("family");
        model.setSoundsOff(true);

        room.setUnreadCount(2);

        assertEquals(List.of(), recorder.played);
    }

    @Test
    @DisplayName("a room the reader set to silence plays nothing while the others play")
    void silentRoom() {
        withSounds();
        ChatRoom silent = settled("family");
        ChatRoom loud = settled("work");
        silent.setNotificationSound(ChatSound.NONE);

        silent.setUnreadCount(2);
        clock.advanceSeconds(3);
        loud.setUnreadCount(2);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("nothing plays in an application that put no sounds into the model")
    void silentWithoutSounds() {
        model.setSoundPlayer(recorder);
        ChatRoom room = settled("family");

        room.setUnreadCount(2);

        assertEquals(List.of(), recorder.played);
    }

    @Test
    @DisplayName("a second count within the quiet period is silent, and one after it plays again")
    void quietPeriod() {
        withSounds();
        ChatRoom room = settled("family");

        room.setUnreadCount(2);
        clock.advanceSeconds(1.9);
        room.setUnreadCount(3);
        clock.advanceSeconds(0.2);
        room.setUnreadCount(4);

        assertEquals(List.of("ping at 0.5", "ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("several rooms that report at once play once, with the sound of the first of them")
    void severalRoomsPlayOnce() {
        withSounds();
        ChatRoom first = settled("family");
        ChatRoom second = settled("work");
        second.setNotificationSound(BELL);

        first.setUnreadCount(2);
        second.setUnreadCount(2);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("a room that leaves the model and comes back is judged by the count it brings back")
    void aRoomThatComesBackStartsAgain() {
        withSounds();
        ChatRoom room = settled("family");
        model.getRooms().remove(room);
        room.setUnreadCount(9);
        model.getRooms().add(room);
        assertEquals(List.of(), recorder.played, "the room played for what arrived while it was away");

        room.setUnreadCount(10);

        assertEquals(List.of("ping at 0.5"), recorder.played);
    }

    @Test
    @DisplayName("a player that throws keeps the chat running, and the next count calls it again")
    void aPlayerThatThrows() {
        List<String> tried = new ArrayList<>();
        model.getSounds().setAll(PING);
        model.setSoundPlayer((sound, volume) -> {
            tried.add(sound.id());
            throw new IllegalStateException("no sound card");
        });
        ChatRoom room = settled("family");

        room.setUnreadCount(2);
        clock.advanceSeconds(3);
        room.setUnreadCount(3);

        assertEquals(List.of("ping", "ping"), tried);
    }
}
