package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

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
    @DisplayName("a person keeps its id, has names that change, and is offline until the host says otherwise")
    void person() {
        ChatPerson anna = new ChatPerson("anna", "Anna", "Anna Keller");

        assertEquals("anna", anna.getId());
        assertEquals("Anna", anna.getDisplayName());
        assertEquals("Anna Keller", anna.getFullName());
        assertFalse(anna.isOnline());
        anna.setDisplayName("Annie");
        anna.setFullName("Anna Weber");
        anna.setOnline(true);
        assertEquals("Annie", anna.displayNameProperty().get());
        assertEquals("Anna Weber", anna.fullNameProperty().get());
        assertTrue(anna.onlineProperty().get());
    }

    @Test
    @DisplayName("a person without an id, or with a blank one, is rejected")
    void personNeedsAnId() {
        assertThrows(NullPointerException.class, () -> new ChatPerson(null, "Anna", "Anna Keller"));
        assertThrows(IllegalArgumentException.class, () -> new ChatPerson(" ", "Anna", "Anna Keller"));
    }

    @Test
    @DisplayName("a room keeps its id and kind, and starts with its title, no members, no messages, nothing older and"
            + " nothing unread")
    void room() {
        ChatRoom room = new ChatRoom("family", ChatRoomKind.GROUP, "Family");

        assertEquals("family", room.getId());
        assertEquals(ChatRoomKind.GROUP, room.getKind());
        assertEquals("Family", room.getTitle());
        assertTrue(room.getMembers().isEmpty());
        assertTrue(room.getMessages().isEmpty());
        assertFalse(room.hasOlder());
        assertEquals(0, room.getUnreadCount());
        room.setTitle("The family");
        room.setHasOlder(true);
        room.setUnreadCount(3);
        assertEquals("The family", room.titleProperty().get());
        assertTrue(room.hasOlderProperty().get());
        assertEquals(3, room.unreadCountProperty().get());
    }

    @Test
    @DisplayName("a room without an id, with a blank one or without a kind is rejected")
    void roomNeedsIdAndKind() {
        assertThrows(NullPointerException.class, () -> new ChatRoom(null, ChatRoomKind.DIRECT, "Anna"));
        assertThrows(IllegalArgumentException.class, () -> new ChatRoom("", ChatRoomKind.DIRECT, "Anna"));
        assertThrows(NullPointerException.class, () -> new ChatRoom("anna", null, "Anna"));
    }

    @Test
    @DisplayName("a message keeps number, author and time; with a text it is readable, verified and not deleted")
    void message() {
        ChatPerson anna = new ChatPerson("anna", "Anna", "Anna Keller");
        ChatMessage message = new ChatMessage(7, anna, NOON, "Hello **there**");

        assertEquals(7, message.getNumber());
        assertSame(anna, message.getAuthor());
        assertEquals(NOON, message.getSentAt());
        assertEquals("Hello **there**", message.getText());
        assertTrue(message.isReadable());
        assertTrue(message.isVerified());
        assertNull(message.getVerificationNote());
        assertNull(message.getDeletedAt());
    }

    @Test
    @DisplayName("a message created without a text is not readable until the host sets text and readable")
    void unreadableMessage() {
        ChatMessage message = new ChatMessage(8, new ChatPerson("ben", "Ben", "Ben Ott"), NOON, null);

        assertFalse(message.isReadable());
        message.setText("Now it can be read.");
        message.setReadable(true);
        message.setVerified(false);
        message.setVerificationNote("Signed by no device of Ben's.");
        message.setDeletedAt(NOON.plusSeconds(60));
        assertEquals("Now it can be read.", message.textProperty().get());
        assertTrue(message.readableProperty().get());
        assertFalse(message.verifiedProperty().get());
        assertEquals("Signed by no device of Ben's.", message.verificationNoteProperty().get());
        assertEquals(NOON.plusSeconds(60), message.deletedAtProperty().get());
    }

    @Test
    @DisplayName("a message without author or time is rejected")
    void messageNeedsAuthorAndTime() {
        ChatPerson anna = new ChatPerson("anna", "Anna", "Anna Keller");

        assertThrows(NullPointerException.class, () -> new ChatMessage(1, null, NOON, "Hi"));
        assertThrows(NullPointerException.class, () -> new ChatMessage(1, anna, null, "Hi"));
    }
}
