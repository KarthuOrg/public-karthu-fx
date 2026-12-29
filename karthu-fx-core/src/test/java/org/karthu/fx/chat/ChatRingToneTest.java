package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The ring tone that repeats while something rings for the reader, through the model alone, as the notification
 * sound's test does: no view and no window, a recorder in place of the player, and no test makes a sound. It holds the
 * model's one loop for all ringings, when it starts and stops, the tone and volume the reader chose, and the
 * notification sounds it keeps quiet.
 */
class ChatRingToneTest {

    private static final ChatSound PING = new ChatSound("ping", "Ping", "file:/ping.wav");
    private static final ChatSound BELL = new ChatSound("bell", "Bell", "file:/bell.wav");
    private static final Instant NOON = Instant.parse("2026-12-29T12:00:00Z");

    /** What the player was asked to do, in order. */
    private static final class Recorder implements ChatSoundPlayer {

        private final List<String> calls = new ArrayList<>();

        @Override
        public void play(ChatSound sound, double volume) {
            calls.add("play " + sound.id() + " at " + volume);
        }

        @Override
        public void repeat(ChatSound sound, double volume, Duration pause) {
            calls.add("repeat " + sound.id() + " at " + volume + " every " + pause.toMillis() + " ms");
        }

        @Override
        public void stopRepeating() {
            calls.add("stop");
        }
    }

    private static final String RINGS = "repeat ring at 0.5 every 1500 ms";

    private final ChatModel model = new ChatModel();
    private final Recorder recorder = new Recorder();
    private final ChatPerson anna = new ChatPerson("anna", "Anna");
    private final ChatPerson ben = new ChatPerson("ben", "Ben");
    private final ChatRoom family = new ChatRoom("family", ChatRoomKind.GROUP, "Family");
    private final TestClock clock = TestClock.on(model);
    private long number = 1;

    ChatRingToneTest() {
        model.setMe(new ChatPerson("lena", "Lena"));
        model.setSoundPlayer(recorder);
        model.getRooms().add(family);
    }

    /** Someone rings the reader in the family's room, the ring in its messages, the ringing at the end of the list. */
    private ChatRinging rings(ChatPerson caller) {
        ChatMessage ring = new ChatMessage(number++, caller, NOON, new ChatContent.Ring());
        family.getMessages().add(ring);
        ChatRinging ringing = new ChatRinging(family, ring, caller, ChatRinging.Kind.INCOMING, null);
        model.getRingings().add(ringing);
        return ringing;
    }

    @Test
    @DisplayName("a model rings with the shipped Ring at half the volume, not muted, and keeps the volume in its range")
    void defaults() {
        ChatModel fresh = new ChatModel();

        assertEquals(ChatSound.ring(fresh.getTexts()), fresh.getRingSound());
        assertEquals(0.5, fresh.getRingVolume());
        assertFalse(fresh.isRingMuted());
        fresh.setRingVolume(1.3);
        assertEquals(1.0, fresh.getRingVolume());
        fresh.setRingVolume(-0.4);
        assertEquals(0.0, fresh.getRingVolume());
        assertThrows(NullPointerException.class, () -> fresh.setRingSound(null));
    }

    @Test
    @DisplayName("the first ringing starts one repetition for all, which stops with the last ringing")
    void oneLoopForAllRingings() {
        ChatRinging first = rings(anna);
        assertEquals(List.of(RINGS), recorder.calls);

        ChatRinging second = rings(ben);
        model.getRingings().remove(first);
        assertEquals(List.of(RINGS), recorder.calls, "a second ringing or the first's end touched the loop");

        model.getRingings().remove(second);
        assertEquals(List.of(RINGS, "stop"), recorder.calls);
    }

    @Test
    @DisplayName("the repetition stops when the last ringing turns missed, and a new ringing starts it again")
    void missedRingingsAreSilent() {
        ChatRinging first = rings(anna);
        ChatRinging second = rings(ben);

        first.setMissed(true);
        assertEquals(List.of(RINGS), recorder.calls);
        second.setMissed(true);
        assertEquals(List.of(RINGS, "stop"), recorder.calls);

        rings(anna);
        assertEquals(List.of(RINGS, "stop", RINGS), recorder.calls);
    }

    @Test
    @DisplayName("muting ringing stops the repetition at once and nothing rings while muted, unmuting rings again")
    void muted() {
        rings(anna);

        model.setRingMuted(true);
        rings(ben);
        assertEquals(List.of(RINGS, "stop"), recorder.calls);

        model.setRingMuted(false);
        assertEquals(List.of(RINGS, "stop", RINGS), recorder.calls);
    }

    @Test
    @DisplayName("the repetition stops when the connection goes, and rings again when it is back")
    void connection() {
        rings(anna);

        model.setConnection(ChatConnection.notConnected());
        assertEquals(List.of(RINGS, "stop"), recorder.calls);

        model.setConnection(ChatConnection.connected());
        assertEquals(List.of(RINGS, "stop", RINGS), recorder.calls);
    }

    @Test
    @DisplayName("it rings with the chosen tone and volume, and a choice while it rings takes the repetition's place")
    void theChosenToneAndVolume() {
        model.setRingSound(BELL);
        model.setRingVolume(0.8);
        rings(anna);
        assertEquals(List.of("repeat bell at 0.8 every 1500 ms"), recorder.calls);

        model.setRingSound(PING);
        model.setRingVolume(0.3);
        assertEquals(List.of("repeat bell at 0.8 every 1500 ms", "repeat ping at 0.8 every 1500 ms",
                "repeat ping at 0.3 every 1500 ms"), recorder.calls);
    }

    @Test
    @DisplayName("a new volume while it rings keeps the standard player's tone running and rings at it from the next"
            + " play, while a new tone rings at once")
    void aNewVolumeRingsFromTheNextPlay() {
        List<String> events = new ArrayList<>();
        model.setSoundPlayer(new StandardChatSoundPlayer(source -> new StandardChatSoundPlayer.Clip() {
            private final String name = source.substring(source.lastIndexOf('/') + 1);
            private boolean playing;

            @Override
            public void play(double volume) {
                events.add("play " + name + " at " + volume);
                playing = true;
                clock.after(Duration.ofSeconds(1), () -> playing = false);
            }

            @Override
            public void stop() {
                events.add("stop " + name);
                playing = false;
            }

            @Override
            public boolean isPlaying() {
                return playing;
            }
        }, clock));
        model.setRingSound(BELL);
        rings(anna);
        clock.advanceSeconds(0.5);

        model.setRingVolume(0.6);
        model.setRingVolume(0.7);
        assertEquals(List.of("play bell.wav at 0.5"), events, "a new volume started the tone anew");
        clock.advanceSeconds(2.1);
        assertEquals(List.of("play bell.wav at 0.5", "play bell.wav at 0.7"), events);

        model.setRingSound(PING);
        assertEquals(List.of("play bell.wav at 0.5", "play bell.wav at 0.7", "stop bell.wav", "play ping.wav at 0.7"),
                events, "a new tone waited");
    }

    @Test
    @DisplayName("a player of one method rings once: a new volume while it rings plays nothing more, a new tone once")
    void aPlayerOfOneMethodRingsOnce() {
        List<String> plays = new ArrayList<>();
        model.setSoundPlayer((sound, volume) -> plays.add(sound.id() + " at " + volume));
        rings(anna);

        model.setRingVolume(0.6);
        model.setRingVolume(0.7);
        assertEquals(List.of("ring at 0.5"), plays);

        model.setRingSound(BELL);
        assertEquals(List.of("ring at 0.5", "bell at 0.7"), plays);
    }

    @Test
    @DisplayName("the tone None rings nothing, as muted ringing does")
    void theToneNone() {
        model.setRingSound(ChatSound.NONE);
        rings(anna);
        assertEquals(List.of(), recorder.calls);

        model.setRingSound(BELL);
        assertEquals(List.of("repeat bell at 0.5 every 1500 ms"), recorder.calls);
    }

    @Test
    @DisplayName("All sounds off, a room's No sound and a model without sounds leave ringing alone")
    void theNotificationSwitchesLeaveRingingAlone() {
        model.setSoundsOff(true);
        family.setNotificationSound(ChatSound.NONE);

        rings(anna);

        assertEquals(List.of(RINGS), recorder.calls);
    }

    @Test
    @DisplayName("a new player while it rings: the old one stops and the new one repeats")
    void aNewPlayer() {
        rings(anna);
        Recorder next = new Recorder();

        model.setSoundPlayer(next);

        assertEquals(List.of(RINGS, "stop"), recorder.calls);
        assertEquals(List.of(RINGS), next.calls);
    }

    @Test
    @DisplayName("a player that throws keeps the chat running, and the next ringing calls it again")
    void aPlayerThatThrows() {
        List<String> calls = new ArrayList<>();
        model.setSoundPlayer(new ChatSoundPlayer() {
            @Override
            public void play(ChatSound sound, double volume) {
            }

            @Override
            public void repeat(ChatSound sound, double volume, Duration pause) {
                calls.add("repeat");
                throw new IllegalStateException("no sound card");
            }

            @Override
            public void stopRepeating() {
                calls.add("stop");
                throw new IllegalStateException("no sound card");
            }
        });

        ChatRinging ringing = rings(anna);
        model.getRingings().remove(ringing);
        rings(ben);

        assertEquals(List.of("repeat", "stop", "repeat"), calls);
    }

    @Test
    @DisplayName("while it rings no notification sound plays, and a message after the last ringing plays again")
    void noNotificationWhileItRings() {
        model.getSounds().setAll(PING);
        ChatRoom work = new ChatRoom("work", ChatRoomKind.GROUP, "Work");
        model.getRooms().add(work);
        ChatRinging ringing = rings(anna);

        work.getMessages().add(new ChatMessage(number++, ben, NOON, new ChatContent.Text("Lunch?")));
        work.setUnreadCount(1);
        assertEquals(List.of(RINGS), recorder.calls);

        model.getRingings().remove(ringing);
        work.getMessages().add(new ChatMessage(number++, ben, NOON, new ChatContent.Text("Now?")));
        work.setUnreadCount(2);
        assertEquals(List.of(RINGS, "stop", "play ping at 0.5"), recorder.calls);
    }

    @Test
    @DisplayName("a ring's own unread count plays no notification sound, also while ringing is muted, and the next"
            + " message does")
    void aRingIsNoNotification() {
        model.getSounds().setAll(PING);
        model.setRingMuted(true);
        ChatMessage ring = new ChatMessage(number++, anna, NOON, new ChatContent.Ring());
        family.getMessages().add(ring);

        family.setUnreadCount(1);
        assertEquals(List.of(), recorder.calls);

        family.getMessages().add(new ChatMessage(number++, anna, NOON.plusSeconds(5), new ChatContent.Text("Hi")));
        family.setUnreadCount(2);
        assertEquals(List.of("play ping at 0.5"), recorder.calls);
    }

    @Test
    @DisplayName("a ring the reader read explains no later rise: a text the host counts before it adds it plays its"
            + " notification sound")
    void anOldRingKeepsNoLaterRiseQuiet() {
        model.getSounds().setAll(PING);
        family.getMessages().add(new ChatMessage(number++, anna, NOON, new ChatContent.Ring()));
        family.setUnreadCount(1);
        family.setUnreadCount(0);

        family.setUnreadCount(1);
        family.getMessages().add(new ChatMessage(number++, ben, NOON.plusSeconds(60), new ChatContent.Text("Hi")));

        assertEquals(List.of("play ping at 0.5"), recorder.calls);
    }

    @Test
    @DisplayName("a ring the reader saw as it came explains not the rise of what the host counts besides the messages")
    void aSeenRingKeepsNoNoticeQuiet() {
        model.getSounds().setAll(PING);
        family.getMessages().add(new ChatMessage(number++, anna, NOON, new ChatContent.Ring()));

        family.setUnreadBesidesMessages(1);
        family.setUnreadCount(1);

        assertEquals(List.of("play ping at 0.5"), recorder.calls);
    }

    @Test
    @DisplayName("while ringing is muted a message in another room plays its notification sound")
    void mutedRingingLeavesNotificationsAlone() {
        model.getSounds().setAll(PING);
        model.setRingMuted(true);
        rings(anna);
        ChatRoom work = new ChatRoom("work", ChatRoomKind.GROUP, "Work");
        model.getRooms().add(work);

        work.getMessages().add(new ChatMessage(number++, ben, NOON, new ChatContent.Text("Lunch?")));
        work.setUnreadCount(1);

        assertEquals(List.of("play ping at 0.5"), recorder.calls);
    }
}
