package org.karthu.fx.chat;

import javafx.collections.ListChangeListener;
import javafx.collections.ObservableMap;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The chat's model through its public interface: what a host creates, what it may not create, and the values the
 * objects start with.
 */
class ChatModelTest {

    private static final Instant NOON = Instant.parse("2026-12-08T12:00:00Z");
    private static final ChatContent HI = new ChatContent.Text("Hi");

    @Test
    @DisplayName("a model starts without reader, rooms and open room, with English texts of its own")
    void modelDefaults() {
        ChatModel model = new ChatModel();

        assertNull(model.getMe());
        assertTrue(model.getRooms().isEmpty());
        assertNull(model.getOpenRoom());
        assertEquals("Choose a conversation", model.getTexts().getChooseConversationText());
        assertSame(model.getTexts(), model.getTexts());
    }

    @Test
    @DisplayName("a model starts with the reader not shown online, until the host sets it from its backend")
    void modelStartsNotShowingTheReaderOnline() {
        ChatModel model = new ChatModel();

        assertFalse(model.isShowMeOnline());
        model.setShowMeOnline(true);
        assertTrue(model.showMeOnlineProperty().get());
    }

    @Test
    @DisplayName("a model starts connected: no state to tell, no reason and no next try")
    void modelStartsConnected() {
        ChatModel model = new ChatModel();

        ChatConnection connection = model.getConnection();
        assertEquals(ChatConnection.State.CONNECTED, connection.getState());
        assertTrue(connection.isConnected());
        assertNull(connection.getReason());
        assertNull(connection.getNextTry());
        assertSame(connection, model.connectionProperty().get());
        assertEquals(ChatConnection.connected(), connection);
    }

    @Test
    @DisplayName("a connection that is lost tells its next try and its reason; one that stopped its reason; not"
            + " connected and waiting for the confirmation neither")
    void connectionStates() {
        ChatConnection lost = ChatConnection.reconnecting(NOON, "The server does not answer.");
        ChatConnection lostWithoutReason = ChatConnection.reconnecting(NOON, null);
        ChatConnection notConnected = ChatConnection.notConnected();
        ChatConnection waiting = ChatConnection.waitingForConfirmation();
        ChatConnection stopped = ChatConnection.stopped("The server refused the login of this device.");

        assertEquals(ChatConnection.State.RECONNECTING, lost.getState());
        assertEquals(NOON, lost.getNextTry());
        assertEquals("The server does not answer.", lost.getReason());
        assertNull(lostWithoutReason.getReason());
        assertEquals(ChatConnection.State.NOT_CONNECTED, notConnected.getState());
        assertNull(notConnected.getReason());
        assertNull(notConnected.getNextTry());
        assertEquals(ChatConnection.State.WAITING_FOR_CONFIRMATION, waiting.getState());
        assertNull(waiting.getReason());
        assertNull(waiting.getNextTry());
        assertEquals(ChatConnection.State.STOPPED, stopped.getState());
        assertEquals("The server refused the login of this device.", stopped.getReason());
        assertNull(stopped.getNextTry());
        for (ChatConnection connection : List.of(lost, notConnected, waiting, stopped)) {
            assertFalse(connection.isConnected(), connection.toString());
        }
    }

    @Test
    @DisplayName("connections of the same state, reason and next try are equal")
    void connectionsAreValues() {
        assertEquals(ChatConnection.reconnecting(NOON, "Timeout"), ChatConnection.reconnecting(NOON, "Timeout"));
        assertEquals(ChatConnection.reconnecting(NOON, "Timeout").hashCode(),
                ChatConnection.reconnecting(NOON, "Timeout").hashCode());
        assertNotEquals(ChatConnection.reconnecting(NOON, "Timeout"),
                ChatConnection.reconnecting(NOON.plusSeconds(60), "Timeout"));
        assertNotEquals(ChatConnection.stopped("Timeout"), ChatConnection.stopped("Refused"));
        assertNotEquals(ChatConnection.notConnected(), ChatConnection.waitingForConfirmation());
        assertEquals("ChatConnection[RECONNECTING, nextTry=2026-12-08T12:00:00Z, reason=Timeout]",
                ChatConnection.reconnecting(NOON, "Timeout").toString());
    }

    @Test
    @DisplayName("a lost connection without its next try is rejected, and so is a model's connection set to null")
    void connectionRejectsNull() {
        ChatModel model = new ChatModel();

        assertThrows(NullPointerException.class, () -> ChatConnection.reconnecting(null, "Timeout"));
        assertThrows(NullPointerException.class, () -> model.setConnection(null));
        assertThrows(NullPointerException.class, () -> model.connectionProperty().set(null));
        assertTrue(model.getConnection().isConnected());
    }

    @Test
    @DisplayName("a person keeps its id, has a display name that changes, the automatic colour until one is chosen,"
            + " and is offline until the host says otherwise")
    void person() {
        ChatPerson anna = new ChatPerson("anna", "Anna");

        assertEquals("anna", anna.getId());
        assertEquals("Anna", anna.getDisplayName());
        assertNull(anna.getColor());
        assertFalse(anna.isOnline());
        anna.setDisplayName("Annie");
        anna.setColor(Color.web("#F2C94C"));
        anna.setOnline(true);
        assertEquals("Annie", anna.displayNameProperty().get());
        assertEquals(Color.web("#F2C94C"), anna.colorProperty().get());
        assertTrue(anna.onlineProperty().get());
    }

    @Test
    @DisplayName("a person without an id, or with a blank one, is rejected")
    void personNeedsAnId() {
        assertThrows(NullPointerException.class, () -> new ChatPerson(null, "Anna"));
        assertThrows(IllegalArgumentException.class, () -> new ChatPerson(" ", "Anna"));
    }

    @Test
    @DisplayName("a room keeps its id and kind, and starts with its title, no members, no messages, nothing older and"
            + " nothing unread, neither messages nor anything besides them")
    void room() {
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");

        assertEquals("family", room.getId());
        assertEquals(ChatRoomKind.GROUP, room.getKind());
        assertEquals("Family", room.getTitle());
        assertTrue(room.getMembers().isEmpty());
        assertTrue(room.getMessages().isEmpty());
        assertFalse(room.hasOlder());
        assertEquals(0, room.getUnreadCount());
        assertEquals(0, room.getUnreadBesidesMessages());
        room.setTitle("The family");
        room.setHasOlder(true);
        room.setUnreadCount(3);
        room.setUnreadBesidesMessages(1);
        assertEquals("The family", room.titleProperty().get());
        assertTrue(room.hasOlderProperty().get());
        assertEquals(3, room.unreadCountProperty().get());
        assertEquals(1, room.unreadBesidesMessagesProperty().get());
    }

    @Test
    @DisplayName("a room without an id, with a blank one or without a kind is rejected")
    void roomNeedsIdAndKind() {
        assertThrows(NullPointerException.class, () -> new ChatRoom(null, ChatRoomKind.DIRECT, "Anna"));
        assertThrows(IllegalArgumentException.class, () -> new ChatRoom("", ChatRoomKind.DIRECT, "Anna"));
        assertThrows(NullPointerException.class, () -> new ChatRoom("anna", null, "Anna"));
    }

    @Test
    @DisplayName("a room starts asking where to save, without a folder; it takes a mode and a folder, and refuses a"
            + " mode of null")
    void roomSaveSetting() {
        ChatRoom room = new ChatRoom("school", ChatRoomKind.GROUP, "School");

        assertEquals(ChatSaveMode.ASK, room.getSaveMode());
        assertNull(room.getSaveFolder());

        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(Path.of("/home/lena/School"));
        assertEquals(ChatSaveMode.FOLDER, room.saveModeProperty().get());
        assertEquals(Path.of("/home/lena/School"), room.saveFolderProperty().get());
        assertThrows(NullPointerException.class, () -> room.setSaveMode(null));
        assertThrows(NullPointerException.class, () -> room.saveModeProperty().set(null));
        assertEquals(ChatSaveMode.FOLDER, room.getSaveMode());
    }

    @Test
    @DisplayName("a message keeps number, author and time; with a content it is readable, verified and not deleted")
    void message() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatMessage message = new ChatMessage(7, anna, NOON, new ChatContent.Text("Hello **there**"));

        assertEquals(7, message.getNumber());
        assertSame(anna, message.getAuthor());
        assertEquals(NOON, message.getSentAt());
        assertEquals(new ChatContent.Text("Hello **there**"), message.getContent());
        assertTrue(message.isReadable());
        assertTrue(message.isVerified());
        assertNull(message.getVerificationNote());
        assertNull(message.getDeletedAt());
    }

    @Test
    @DisplayName("a secret's text form names neither its label, which says what it is for, nor its value, so that a"
            + " host's log gives away neither")
    void secretTextForm() {
        ChatContent.Secret secret = new ChatContent.Secret("Sparkasse online banking", "correct horse battery staple");

        assertEquals("Secret[hidden]", secret.toString());
        assertEquals("Secret[hidden]", new ChatContent.Secret("", "x").toString());
        assertEquals("Sparkasse online banking", secret.label());
    }

    @Test
    @DisplayName("a message created without a content is not readable until the host sets its content")
    void unreadableMessage() {
        ChatMessage message = new ChatMessage(8, new ChatPerson("ben", "Ben"), NOON, null);

        assertFalse(message.isReadable());
        message.setContent(new ChatContent.Text("Now it can be read."));
        assertTrue(message.isReadable(), "the message's content does not make it readable");
        message.setVerified(false);
        message.setVerificationNote("Signed by no device of Ben's.");
        message.setDeletedAt(NOON.plusSeconds(60));
        assertEquals(new ChatContent.Text("Now it can be read."), message.contentProperty().get());
        assertTrue(message.readableProperty().get());
        assertFalse(message.verifiedProperty().get());
        assertEquals("Signed by no device of Ben's.", message.verificationNoteProperty().get());
        assertEquals(NOON.plusSeconds(60), message.deletedAtProperty().get());
    }

    @Test
    @DisplayName("a message and a line carry the host's note, none by default, and take null back for none")
    void notes() {
        ChatMessage message = new ChatMessage(9, new ChatPerson("anna", "Anna"), NOON,
                new ChatContent.Text("Hello"));
        ChatLine line = new ChatLine(NOON, "Anna joined");

        assertNull(message.getNote());
        assertNull(line.getNote());
        message.setNote("Sent at 12:00 by Anna's clock, 25 minutes from the server's time.");
        line.setNote("Invited by Ben on 7 Dec.");
        assertEquals("Sent at 12:00 by Anna's clock, 25 minutes from the server's time.",
                message.noteProperty().get());
        assertEquals("Invited by Ben on 7 Dec.", line.noteProperty().get());
        assertTrue(message.isVerified(), "a note leaves the message verified");

        message.setNote(null);
        line.setNote(null);
        assertNull(message.noteProperty().get());
        assertNull(line.noteProperty().get());
    }

    @Test
    @DisplayName("the reactions are heart, thumbs up and thumbs down, in this order, each with its fixed id; a lookup"
            + " by id gives the reaction, and null for an id the library does not know")
    void reactions() {
        assertEquals(List.of(ChatReaction.HEART, ChatReaction.THUMBS_UP, ChatReaction.THUMBS_DOWN),
                ChatReaction.all());
        assertEquals(List.of("heart", "thumbs-up", "thumbs-down"),
                ChatReaction.all().stream().map(ChatReaction::getId).toList());
        assertSame(ChatReaction.THUMBS_UP, ChatReaction.byId("thumbs-up"));
        assertSame(ChatReaction.HEART, ChatReaction.byId("heart"));
        assertNull(ChatReaction.byId("party-popper"), "a newer client's reaction");
        assertNull(ChatReaction.byId(null));
        assertThrows(UnsupportedOperationException.class, () -> ChatReaction.all().add(ChatReaction.HEART));
        assertEquals("ChatReaction[thumbs-down]", ChatReaction.THUMBS_DOWN.toString());
    }

    @Test
    @DisplayName("the answers to a ring are coming, not now and stopped, in this order, each with its fixed id; a"
            + " lookup by id gives the answer, and null for an id the library does not know")
    void ringAnswers() {
        assertEquals(List.of(ChatRingAnswer.COMING, ChatRingAnswer.NOT_NOW, ChatRingAnswer.STOPPED),
                ChatRingAnswer.all());
        assertEquals(List.of("coming", "not-now", "stopped"),
                ChatRingAnswer.all().stream().map(ChatRingAnswer::getId).toList());
        assertSame(ChatRingAnswer.NOT_NOW, ChatRingAnswer.byId("not-now"));
        assertSame(ChatRingAnswer.STOPPED, ChatRingAnswer.byId("stopped"));
        assertNull(ChatRingAnswer.byId("on-my-way"), "a newer client's answer");
        assertNull(ChatRingAnswer.byId(null));
        assertThrows(UnsupportedOperationException.class, () -> ChatRingAnswer.all().add(ChatRingAnswer.COMING));
        assertEquals("ChatRingAnswer[coming]", ChatRingAnswer.COMING.toString());
    }

    @Test
    @DisplayName("a message starts without ring answers; its map keeps the order the host put the people in, one"
            + " answer each, and refuses a null person or answer however it is changed")
    void messageRingAnswers() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatPerson ben = new ChatPerson("ben", "Ben");
        ChatPerson carl = new ChatPerson("carl", "Carl");
        ChatMessage ring = new ChatMessage(10, anna, NOON, new ChatContent.Ring());
        ObservableMap<ChatPerson, ChatRingAnswer> answers = ring.getRingAnswers();
        Map<ChatPerson, ChatRingAnswer> withNullAnswer = new HashMap<>();
        withNullAnswer.put(ben, null);

        assertTrue(answers.isEmpty());
        assertTrue(new ChatMessage(11, anna, NOON, HI).getRingAnswers().isEmpty());
        answers.put(carl, ChatRingAnswer.NOT_NOW);
        answers.put(ben, ChatRingAnswer.COMING);
        answers.put(carl, ChatRingAnswer.COMING);

        assertEquals(List.of(carl, ben), new ArrayList<>(answers.keySet()));
        assertEquals(ChatRingAnswer.COMING, answers.get(carl), "a new answer replaces the old");
        assertThrows(NullPointerException.class, () -> answers.put(null, ChatRingAnswer.COMING));
        assertThrows(NullPointerException.class, () -> answers.put(anna, null));
        assertThrows(NullPointerException.class, () -> answers.entrySet().iterator().next().setValue(null));
        assertThrows(NullPointerException.class, () -> answers.replaceAll((person, answer) -> null));
        assertThrows(NullPointerException.class, () -> answers.putAll(withNullAnswer));
        assertEquals(List.of(ChatRingAnswer.COMING, ChatRingAnswer.COMING), new ArrayList<>(answers.values()));
    }

    @Test
    @DisplayName("a message starts without reactions; its map keeps the order the host put the people in, one"
            + " reaction each, and refuses a null person or reaction")
    void messageReactions() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatPerson ben = new ChatPerson("ben", "Ben");
        ChatPerson carl = new ChatPerson("carl", "Carl");
        ChatMessage message = new ChatMessage(10, anna, NOON, HI);

        assertTrue(message.getReactions().isEmpty());
        message.getReactions().put(carl, ChatReaction.THUMBS_UP);
        message.getReactions().put(anna, ChatReaction.HEART);
        message.getReactions().put(ben, ChatReaction.HEART);
        message.getReactions().put(carl, ChatReaction.THUMBS_DOWN);
        message.getReactions().remove(anna);

        assertEquals(List.of(carl, ben), new ArrayList<>(message.getReactions().keySet()));
        assertEquals(ChatReaction.THUMBS_DOWN, message.getReactions().get(carl), "a new reaction replaces the old");
        assertThrows(NullPointerException.class, () -> message.getReactions().put(null, ChatReaction.HEART));
        assertThrows(NullPointerException.class, () -> message.getReactions().put(anna, null));
        assertEquals(2, message.getReactions().size());
    }

    @Test
    @DisplayName("a message's reactions refuse a null person or reaction however the map is changed, through its"
            + " entries, replaceAll, compute, merge, putIfAbsent, replace or putAll, and keep their order")
    void messageReactionsRefuseNullEverywhere() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatPerson ben = new ChatPerson("ben", "Ben");
        ChatMessage message = new ChatMessage(10, anna, NOON, HI);
        ObservableMap<ChatPerson, ChatReaction> reactions = message.getReactions();
        reactions.put(anna, ChatReaction.HEART);
        reactions.put(ben, ChatReaction.THUMBS_UP);
        Map<ChatPerson, ChatReaction> withNullPerson = new HashMap<>();
        withNullPerson.put(null, ChatReaction.HEART);
        Map<ChatPerson, ChatReaction> withNullReaction = new HashMap<>();
        withNullReaction.put(ben, null);

        assertThrows(NullPointerException.class, () -> reactions.entrySet().iterator().next().setValue(null));
        assertThrows(NullPointerException.class, () -> reactions.replaceAll((person, reaction) -> null));
        assertThrows(NullPointerException.class,
                () -> reactions.compute(null, (person, reaction) -> ChatReaction.HEART));
        assertThrows(NullPointerException.class,
                () -> reactions.computeIfAbsent(null, person -> ChatReaction.HEART));
        assertThrows(NullPointerException.class, () -> reactions.merge(null, ChatReaction.HEART, (a, b) -> b));
        assertThrows(NullPointerException.class, () -> reactions.merge(anna, null, (a, b) -> b));
        assertThrows(NullPointerException.class, () -> reactions.putIfAbsent(null, ChatReaction.HEART));
        assertThrows(NullPointerException.class, () -> reactions.replace(anna, null));
        assertThrows(NullPointerException.class, () -> reactions.replace(anna, ChatReaction.HEART, null));
        assertThrows(NullPointerException.class, () -> reactions.putAll(withNullPerson));
        assertThrows(NullPointerException.class, () -> reactions.putAll(withNullReaction));

        assertEquals(List.of(anna, ben), new ArrayList<>(reactions.keySet()));
        assertEquals(List.of(ChatReaction.HEART, ChatReaction.THUMBS_UP), new ArrayList<>(reactions.values()));
        reactions.entrySet().iterator().next().setValue(ChatReaction.THUMBS_DOWN);
        reactions.compute(ben, (person, reaction) -> null);
        reactions.merge(ben, ChatReaction.HEART, (a, b) -> b);
        assertEquals(List.of(anna, ben), new ArrayList<>(reactions.keySet()));
        assertEquals(List.of(ChatReaction.THUMBS_DOWN, ChatReaction.HEART), new ArrayList<>(reactions.values()));
    }

    @Test
    @DisplayName("a message is not important until the host gives it the people asked and, of these, those who read"
            + " it, which is a value that the host's lists no longer change")
    void importance() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatPerson ben = new ChatPerson("ben", "Ben");
        ChatPerson carl = new ChatPerson("carl", "Carl");
        ChatMessage message = new ChatMessage(10, anna, NOON, HI);
        List<ChatPerson> asked = new ArrayList<>(List.of(ben, carl));

        assertNull(message.getImportance());
        message.setImportance(new ChatImportance(asked, List.of(carl)));
        asked.clear();

        assertEquals(List.of(ben, carl), message.getImportance().asked());
        assertEquals(List.of(carl), message.importanceProperty().get().readBy());
        assertEquals(new ChatImportance(List.of(ben, carl), List.of(carl)), message.getImportance());
        assertThrows(UnsupportedOperationException.class, () -> message.getImportance().readBy().add(ben));
        message.setImportance(null);
        assertNull(message.getImportance());
    }

    @Test
    @DisplayName("an importance refuses a person who read the message and was not asked, a person named twice, and"
            + " null; nobody asked is fine, and a person is known by the id")
    void importanceRefusesWhatDoesNotFit() {
        ChatPerson ben = new ChatPerson("ben", "Ben");
        ChatPerson carl = new ChatPerson("carl", "Carl");
        ChatPerson sameBen = new ChatPerson("ben", "Benjamin");

        assertThrows(IllegalArgumentException.class, () -> new ChatImportance(List.of(ben), List.of(carl)));
        assertThrows(IllegalArgumentException.class, () -> new ChatImportance(List.of(), List.of(ben)));
        assertThrows(IllegalArgumentException.class, () -> new ChatImportance(List.of(ben, sameBen), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ChatImportance(List.of(ben), List.of(ben, sameBen)));
        assertThrows(NullPointerException.class, () -> new ChatImportance(null, List.of()));
        assertThrows(NullPointerException.class, () -> new ChatImportance(List.of(), null));
        assertThrows(NullPointerException.class, () -> new ChatImportance(Arrays.asList(ben, null), List.of()));

        assertTrue(new ChatImportance(List.of(), List.of()).asked().isEmpty());
        assertEquals(List.of(sameBen), new ChatImportance(List.of(ben), List.of(sameBen)).readBy());
    }

    @Test
    @DisplayName("a message answers none until the host sets what it replies to: a number with the original or without,"
            + " or the original alone, which gives its number; an original of another number is refused")
    void replyTo() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatMessage question = new ChatMessage(10, anna, NOON, HI);
        ChatMessage answer = new ChatMessage(12, anna, NOON, HI);

        assertNull(answer.getReplyTo());
        answer.setReplyTo(new ChatReplyTo(question));
        assertEquals(new ChatReplyTo(10, question), answer.getReplyTo());
        assertSame(question, answer.replyToProperty().get().original());
        assertEquals(new ChatReplyTo(7, null), new ChatReplyTo(7, null));
        assertNull(new ChatReplyTo(7, null).original());
        answer.setReplyTo(null);
        assertNull(answer.getReplyTo());

        assertThrows(IllegalArgumentException.class, () -> new ChatReplyTo(11, question));
        assertThrows(NullPointerException.class, () -> new ChatReplyTo(null));
    }

    @Test
    @DisplayName("a file keeps name, size, type, sender and time; it starts without a transfer and not saved")
    void file() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatFile file = new ChatFile("Projektplan-v3.pdf", 18_000_000, "application/pdf", anna, NOON);

        assertEquals("Projektplan-v3.pdf", file.getName());
        assertEquals(18_000_000, file.getSize());
        assertEquals("application/pdf", file.getType());
        assertSame(anna, file.getSender());
        assertEquals(NOON, file.getSharedAt());
        assertNull(file.getTransfer());
        assertNull(file.getSavedTo());

        file.setTransfer(new ChatTransfer.Waiting(2));
        file.setSavedTo(Path.of("/home/lena/Downloads/Projektplan-v3.pdf"));
        assertEquals(new ChatTransfer.Waiting(2), file.transferProperty().get());
        assertEquals(Path.of("/home/lena/Downloads/Projektplan-v3.pdf"), file.savedToProperty().get());
        assertNull(new ChatFile("data.bin", 0, null, anna, NOON).getType(), "a file without a type");
    }

    @Test
    @DisplayName("a file without name, sender or time, with a blank name or a negative size is rejected")
    void fileNeedsNameSenderAndTime() {
        ChatPerson anna = new ChatPerson("anna", "Anna");

        assertThrows(NullPointerException.class, () -> new ChatFile(null, 1, "text/plain", anna, NOON));
        assertThrows(IllegalArgumentException.class, () -> new ChatFile(" ", 1, "text/plain", anna, NOON));
        assertThrows(IllegalArgumentException.class, () -> new ChatFile("a.txt", -1, "text/plain", anna, NOON));
        assertThrows(NullPointerException.class, () -> new ChatFile("a.txt", 1, "text/plain", null, NOON));
        assertThrows(NullPointerException.class, () -> new ChatFile("a.txt", 1, "text/plain", anna, null));
    }

    @Test
    @DisplayName("the transfer's states keep their values and are equal by them")
    void transferStates() {
        ChatTransfer.Moving moving = new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(6));
        ChatTransfer.WaitingForConnection waiting =
                new ChatTransfer.WaitingForConnection(NOON, "Timeout", 4_200_000, 18_000_000);

        assertEquals(2, new ChatTransfer.Waiting(2).place());
        assertEquals(4_200_000, moving.done());
        assertEquals(18_000_000, moving.total());
        assertEquals(2_500_000, moving.bytesPerSecond());
        assertEquals(Duration.ofSeconds(6), moving.timeLeft());
        assertNull(new ChatTransfer.Moving(0, 1, 0, null).timeLeft());
        assertEquals(NOON, waiting.nextTry());
        assertEquals("Timeout", waiting.reason());
        assertEquals(4_200_000, waiting.done());
        assertEquals(18_000_000, waiting.total());
        assertEquals("Your storage is full.", new ChatTransfer.Failed("Your storage is full.").reason());
        assertEquals(new ChatTransfer.Done(), new ChatTransfer.Done());
        assertEquals(new ChatTransfer.Cancelled(), new ChatTransfer.Cancelled());
        assertNotEquals(new ChatTransfer.Waiting(1), new ChatTransfer.Waiting(2));
    }

    @Test
    @DisplayName("a transfer state with a place below 1, negative bytes or speed, or waiting without a next try is"
            + " rejected")
    void transferStatesRejectWrongValues() {
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.Waiting(0));
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.Moving(-1, 10, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.Moving(1, -10, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.Moving(1, 10, -1, null));
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.Moving(1, 10, Double.NaN, null));
        assertThrows(NullPointerException.class, () -> new ChatTransfer.WaitingForConnection(null, null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ChatTransfer.WaitingForConnection(NOON, null, -1, 0));
    }

    @Test
    @DisplayName("a file another device uploads keeps its sender, size and time, starts with nothing arrived and takes"
            + " the bytes the host sets; a room starts without such files")
    void arrivingFile() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatArrivingFile file = new ChatArrivingFile(anna, 3_000_000, NOON);

        assertSame(anna, file.getSender());
        assertEquals(3_000_000, file.getSize());
        assertEquals(NOON, file.getAnnouncedAt());
        assertEquals(0, file.getBytesArrived());
        file.setBytesArrived(1_200_000);
        assertEquals(1_200_000, file.bytesArrivedProperty().get());
        assertEquals("ChatArrivingFile[3000000 bytes, anna]", file.toString());
        assertTrue(new ChatRoom("anna", ChatRoomKind.DIRECT, "Anna").getArrivingFiles().isEmpty());
    }

    @Test
    @DisplayName("a file another device uploads without sender or time, or with a negative size, is rejected")
    void arrivingFileNeedsSenderAndTime() {
        ChatPerson anna = new ChatPerson("anna", "Anna");

        assertThrows(NullPointerException.class, () -> new ChatArrivingFile(null, 1, NOON));
        assertThrows(NullPointerException.class, () -> new ChatArrivingFile(anna, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new ChatArrivingFile(anna, -1, NOON));
    }

    @Test
    @DisplayName("a message with a file keeps it and is readable without a content; a room starts without uploads")
    void messageWithAFile() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        ChatFile file = new ChatFile("Projektplan-v3.pdf", 18_000_000, "application/pdf", anna, NOON);
        ChatMessage message = new ChatMessage(9, anna, NOON, null, file);

        assertSame(file, message.getFile());
        assertNull(message.getContent());
        assertTrue(message.isReadable());
        assertNull(new ChatMessage(10, anna, NOON, new ChatContent.Text("Hi")).getFile());
        assertTrue(new ChatRoom("anna", ChatRoomKind.DIRECT, "Anna").getUploads().isEmpty());
    }

    @Test
    @DisplayName("a message without author or time is rejected")
    void messageNeedsAuthorAndTime() {
        ChatPerson anna = new ChatPerson("anna", "Anna");

        assertThrows(NullPointerException.class, () -> new ChatMessage(1, null, NOON, HI));
        assertThrows(NullPointerException.class, () -> new ChatMessage(1, anna, null, HI));
    }

    @Test
    @DisplayName("a model starts with the empty layout, which the host replaces with the saved one; null is rejected")
    void modelStartsWithTheEmptyLayout() {
        ChatModel model = new ChatModel();

        assertSame(ChatLayout.EMPTY, model.getLayout());
        assertEquals(List.of(), model.getLayout().entries());

        ChatLayout saved = new ChatLayout(List.of(new ChatLayout.Room("direct-anna"),
                new ChatLayout.Folder("School", false, List.of(new ChatLayout.Room("group-Class")))));
        model.setLayout(saved);
        assertSame(saved, model.layoutProperty().get());
        assertThrows(NullPointerException.class, () -> model.setLayout(null));
        assertSame(saved, model.getLayout());
    }

    @Test
    @DisplayName("a layout is an immutable value: it copies the entries it is given, and equal entries make equal"
            + " layouts")
    void layoutIsAnImmutableValue() {
        List<ChatLayout.Entry> inside = new ArrayList<>(List.of(new ChatLayout.Room("group-Class")));
        List<ChatLayout.Entry> top = new ArrayList<>(List.of(new ChatLayout.Room("direct-anna"),
                new ChatLayout.Folder("School", true, inside)));
        ChatLayout layout = new ChatLayout(top);

        top.clear();
        inside.clear();
        ChatLayout.Folder school = (ChatLayout.Folder) layout.entries().get(1);
        assertEquals(2, layout.entries().size());
        assertEquals(List.of(new ChatLayout.Room("group-Class")), school.entries());
        assertEquals("School", school.name());
        assertTrue(school.unfolded());
        assertThrows(UnsupportedOperationException.class, () -> layout.entries().add(new ChatLayout.Room("x")));
        assertThrows(UnsupportedOperationException.class, () -> school.entries().clear());

        assertEquals(new ChatLayout(List.of(new ChatLayout.Room("direct-anna"),
                new ChatLayout.Folder("School", true, List.of(new ChatLayout.Room("group-Class"))))), layout);
        assertNotEquals(new ChatLayout(List.of(new ChatLayout.Room("direct-anna"),
                new ChatLayout.Folder("School", false, List.of(new ChatLayout.Room("group-Class"))))), layout);
    }

    @Test
    @DisplayName("a layout, a folder or a room entry without its parts is rejected")
    void layoutWithoutItsPartsIsRejected() {
        assertThrows(NullPointerException.class, () -> new ChatLayout(null));
        assertThrows(NullPointerException.class, () -> new ChatLayout(Arrays.asList((ChatLayout.Entry) null)));
        assertThrows(NullPointerException.class, () -> new ChatLayout.Room(null));
        assertThrows(NullPointerException.class, () -> new ChatLayout.Folder(null, true, List.of()));
        assertThrows(NullPointerException.class, () -> new ChatLayout.Folder("School", true, null));
    }

    @Test
    @DisplayName("an action, a notice, a member line and a line refuse what they cannot do without; a text they can do"
            + " without takes null or blank for none, kept as empty; Confirm is not destructive unless the host says so")
    void roomStateValues() {
        ChatPerson anna = new ChatPerson("anna", "Anna");
        Supplier<CompletionStage<?>> nothing = () -> CompletableFuture.completedFuture(null);

        assertThrows(NullPointerException.class, () -> new ChatAction.Run(null, nothing));
        assertThrows(NullPointerException.class, () -> new ChatAction.Run("Accept", null));
        assertThrows(NullPointerException.class, () -> new ChatAction.Confirm("Leave room", null, nothing));
        assertThrows(NullPointerException.class, () -> new ChatAction.AskName("Rename", "Family", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ChatAction.AskPersons("Invite", List.of(), persons -> null));
        assertThrows(NullPointerException.class,
                () -> new ChatAction.AskPersons("Invite", Arrays.asList(anna, null), persons -> null));
        assertThrows(NullPointerException.class, () -> new ChatNotice(null));
        assertThrows(NullPointerException.class, () -> new ChatNotice("Invited", Arrays.asList((ChatAction) null)));
        assertThrows(NullPointerException.class, () -> new ChatMemberLine(null, "Member", List.of()));
        assertThrows(NullPointerException.class, () -> new ChatLine(NOON, null));

        assertFalse(new ChatAction.Confirm("Leave room", "Leave?", nothing).destructive());
        assertTrue(new ChatAction.Confirm("Delete room", "Delete?", true, nothing).destructive());
        assertEquals("", new ChatAction.AskName("Rename", null, name -> null).name());
        assertEquals("", new ChatAction.AskName("Rename", "  ", name -> null).name());
        assertEquals("Family", new ChatAction.AskName("Rename", "Family", name -> null).name());
        assertEquals("", new ChatMemberLine(anna, null, List.of()).state());
        assertEquals("", new ChatMemberLine(anna, " ", List.of()).state());

        ChatLine line = new ChatLine(NOON, "Anna joined");
        assertThrows(NullPointerException.class, () -> line.setText(null));
        assertEquals("Anna joined", line.getText());
    }

    @Test
    @DisplayName("a room's lines, member lines and actions refuse a null element and stay as they were")
    void roomStateListsRefuseNull() {
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");
        ChatLine joined = new ChatLine(NOON, "Anna joined");
        room.getLines().add(joined);

        assertThrows(NullPointerException.class, () -> room.getLines().add(null));
        assertThrows(NullPointerException.class, () -> room.getLines().setAll(new ChatLine(NOON, "Ben joined"), null));
        assertThrows(NullPointerException.class, () -> room.getLines().addAll(0, Arrays.asList(joined, null)));
        assertThrows(NullPointerException.class, () -> room.getLines().set(0, null));
        assertEquals(List.of(joined), room.getLines());
        assertThrows(NullPointerException.class, () -> room.getMemberLines().add(null));
        assertThrows(NullPointerException.class, () -> room.getRoomActions().add(null));
        assertEquals(List.of(), room.getMemberLines());
        assertEquals(List.of(), room.getRoomActions());
    }

    @Test
    @DisplayName("a model starts without recently used emojis, in a list that stays the same for the host to fill")
    void modelStartsWithoutRecentEmojis() {
        ChatModel model = new ChatModel();

        assertEquals(List.of(), model.getRecentEmojis());
        assertSame(model.getRecentEmojis(), model.getRecentEmojis());
    }

    @Test
    @DisplayName("the recently used emojis keep the characters the host sets, in its order, also ones of several code"
            + " points and ones the emoji set does not hold, and tell the host of every change")
    void recentEmojisKeepWhatTheHostSets() {
        String rocket = "\uD83D\uDE80";
        String heart = "\u2764\uFE0F";
        String fox = "\uD83E\uDD8A";
        String thumbsUp = "\uD83D\uDC4D";
        String grinning = "\uD83D\uDE00";
        ChatModel model = new ChatModel();
        List<List<String>> told = new ArrayList<>();
        model.getRecentEmojis().addListener(
                (ListChangeListener<String>) change -> told.add(List.copyOf(change.getList())));

        model.getRecentEmojis().setAll(rocket, heart, fox, thumbsUp);
        model.getRecentEmojis().add(0, grinning);

        assertEquals(List.of(grinning, rocket, heart, fox, thumbsUp), model.getRecentEmojis());
        assertEquals(List.of(List.of(rocket, heart, fox, thumbsUp), List.of(grinning, rocket, heart, fox, thumbsUp)),
                told);
    }

    @Test
    @DisplayName("the recently used emojis refuse a null character and stay as they were")
    void recentEmojisRefuseNull() {
        String rocket = "\uD83D\uDE80";
        ChatModel model = new ChatModel();
        model.getRecentEmojis().add(rocket);

        assertThrows(NullPointerException.class, () -> model.getRecentEmojis().add(null));
        assertThrows(NullPointerException.class, () -> model.getRecentEmojis().setAll("\u2764\uFE0F", null));
        assertThrows(NullPointerException.class, () -> model.getRecentEmojis().set(0, null));
        assertEquals(List.of(rocket), model.getRecentEmojis());
    }
}
