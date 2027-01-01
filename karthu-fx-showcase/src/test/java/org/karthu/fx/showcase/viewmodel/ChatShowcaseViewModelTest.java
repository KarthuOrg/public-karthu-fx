package org.karthu.fx.showcase.viewmodel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatAction;
import org.karthu.fx.chat.ChatArrivingFile;
import org.karthu.fx.chat.ChatConnection;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatFileGroup;
import org.karthu.fx.chat.ChatImportance;
import org.karthu.fx.chat.ChatLayout;
import org.karthu.fx.chat.ChatLine;
import org.karthu.fx.chat.ChatMemberLine;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatNotice;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatReaction;
import org.karthu.fx.chat.ChatReply;
import org.karthu.fx.chat.ChatReplyTo;
import org.karthu.fx.chat.ChatRingAnswer;
import org.karthu.fx.chat.ChatRinging;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatSaveMode;
import org.karthu.fx.chat.ChatSound;
import org.karthu.fx.chat.ChatSoundPlayer;
import org.karthu.fx.chat.ChatTransfer;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The chat page's simulated host, without a window: the sample it fills the model with, and how it answers the chat
 * view's handlers and the page's switches as a backend would, its time moved on by the test.
 */
class ChatShowcaseViewModelTest {

    /** The simulated clock's start: Tuesday 8 December 2026, 14:00 UTC. */
    private static final Instant START = Instant.parse("2026-12-08T14:00:00Z");

    @Test
    @DisplayName("the sample: the reader Lena, six others, two of them in a colour they chose, direct conversations,"
            + " groups and the personal one, a long room with older messages, folders inside folders, and code in"
            + " several languages")
    void sample() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();

        assertEquals("lena", model.getMe().getId());
        assertEquals(List.of("anna", "ben", "carl", "dora", "emil", "frida"), ids(host.getOthers()));
        assertTrue(host.getOthers().stream().anyMatch(person -> person.getColor() != null
                && person.getColor().getBrightness() > 0.8), "a person who chose a light colour");
        assertTrue(host.getOthers().stream().anyMatch(person -> person.getColor() != null
                && person.getColor().getBrightness() < 0.5), "a person who chose a dark colour");
        assertTrue(host.getOthers().stream().anyMatch(person -> person.getColor() == null), "an automatic colour");
        assertTrue(count(model, ChatRoomKind.DIRECT) >= 5, "direct conversations");
        assertTrue(count(model, ChatRoomKind.GROUP) >= 3, "groups");
        assertEquals(1, count(model, ChatRoomKind.PERSONAL), "the reader's personal conversation");
        assertTrue(model.getRooms().stream().anyMatch(room -> room.hasOlder() && room.getMessages().size() <= 40),
                "a long room of which only the newest part is loaded");
        assertTrue(model.getRooms().stream().anyMatch(room -> room.getMembers().size() >= 7),
                "a group whose header shortens its members");
        assertTrue(model.getRooms().stream().anyMatch(room -> room.getKind() == ChatRoomKind.DIRECT
                && room.getMessages().isEmpty()), "a conversation nobody wrote in yet");
        assertTrue(hasNestedFolder(model.getLayout().entries()), "a folder inside a folder");
        assertTrue(host.getModel().getStorageUsed() > 0 && host.getModel().getStorageLimit() > 0,
                "the storage line known at the start");

        List<String> texts = new ArrayList<>();
        for (ChatRoom room : model.getRooms()) {
            for (ChatMessage message : room.getMessages()) {
                if (message.getContent() instanceof ChatContent.Text text) {
                    texts.add(text.markdown());
                }
            }
        }
        for (String fence : List.of("```java", "```json", "```yaml", "```sql", "```bash", "```xml", "```powershell")) {
            assertTrue(texts.stream().anyMatch(text -> text.contains(fence)), "code in " + fence);
        }
        List<ChatMessage> all = allLoadedMessages(model);
        assertTrue(all.stream().anyMatch(message -> message.getDeletedAt() != null), "a deleted message");
        assertTrue(all.stream().anyMatch(message -> !message.isVerified() && message.getVerificationNote() != null),
                "a message not verified, with its note");
        assertTrue(all.stream().anyMatch(message -> message.isVerified() && message.getNote() != null),
                "a verified message with a note");
        assertTrue(all.stream().anyMatch(message -> !message.isReadable()), "a message the device cannot read");
        assertTrue(all.stream().anyMatch(message -> message.getContent() instanceof ChatContent.Secret secret
                && !secret.label().isEmpty() && !secret.value().contains("\n")), "a secret with a label");
        assertTrue(all.stream().anyMatch(message -> message.getContent() instanceof ChatContent.Secret secret
                && secret.label().isEmpty() && secret.value().lines().count() > 3), "a secret of lines, no label");
        assertTrue(all.stream().anyMatch(message -> message.getFile() != null
                && message.getFile().getSize() > 1_000_000_000L), "a file of more than a gigabyte");
        assertTrue(all.stream().anyMatch(message -> message.getFile() != null
                && message.getFile().getSize() < 100_000L), "a small file");
    }

    @Test
    @DisplayName("the sample's reactions: messages with several reactions in the direct conversation with Anna and in"
            + " the family group, the reader's among them, of every kind")
    void sampleReactions() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatPerson me = host.getModel().getMe();
        Set<ChatReaction> given = new HashSet<>();

        for (String id : List.of("anna", "family")) {
            List<ChatMessage> reacted = room(host, id).getMessages().stream()
                    .filter(message -> message.getReactions().size() >= 2)
                    .toList();
            assertFalse(reacted.isEmpty(), id + ": no message with several reactions");
            assertTrue(reacted.stream().anyMatch(message -> message.getReactions().containsKey(me)),
                    id + ": none of the reader's");
            reacted.forEach(message -> given.addAll(message.getReactions().values()));
        }
        assertEquals(Set.copyOf(ChatReaction.all()), given);
    }

    @Test
    @DisplayName("the sample's replies: in the direct conversation with Anna and in the family group one quoting an"
            + " earlier message, in the release group one quoting a message on an older page by its number only")
    void sampleReplies() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);

        for (String id : List.of("anna", "family")) {
            List<ChatMessage> messages = room(host, id).getMessages();
            assertTrue(messages.stream().anyMatch(message -> message.getReplyTo() != null
                    && message.getReplyTo().original() == null
                    && messages.stream().anyMatch(original -> original.getNumber() == message.getReplyTo().number()
                            && original.getSentAt().isBefore(message.getSentAt()))),
                    id + ": no reply quoting an earlier message");
        }
        ChatRoom release = longRoom(host);
        long oldest = release.getMessages().getFirst().getNumber();
        ChatMessage reply = release.getMessages().stream()
                .filter(message -> message.getReplyTo() != null && message.getReplyTo().number() < oldest)
                .findFirst().orElseThrow(() -> new AssertionError("no reply quoting a message on an older page"));
        assertNull(reply.getReplyTo().original(), "the original sent along");
        assertTrue(oldest - reply.getReplyTo().number() <= ChatShowcaseViewModel.OLDER_PAGE,
                "the original not on the first older page");
    }

    @Test
    @DisplayName("a room's files are complete, also of messages not loaded, and the same objects as the loaded "
            + "messages' files")
    void roomFilesAreTheMessagesFiles() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);

        for (ChatRoom room : host.getModel().getRooms()) {
            Set<ChatFile> files = Collections.newSetFromMap(new IdentityHashMap<>());
            files.addAll(room.getFiles());
            for (ChatMessage message : room.getMessages()) {
                if (message.getFile() != null && message.getDeletedAt() == null) {
                    assertTrue(files.contains(message.getFile()), room.getTitle() + ": " + message.getFile());
                }
            }
        }
        ChatRoom longRoom = longRoom(host);
        long loadedFiles = longRoom.getMessages().stream().filter(message -> message.getFile() != null).count();
        assertTrue(longRoom.getFiles().size() > loadedFiles, "the long room lists the files of older messages too");
    }

    @Test
    @DisplayName("a text sent arrives as the reader's message after a moment, and its stage completes; with the "
            + "switch Sending fails the stage fails with the reason and nothing arrives")
    void sending() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        int before = dora.getMessages().size();

        CompletableFuture<?> sent = host.send(dora, "On my way.").toCompletableFuture();
        assertFalse(sent.isDone(), "the backend takes a moment");
        host.advance(Duration.ofMillis(300));
        assertFalse(sent.isDone());
        host.advance(Duration.ofMillis(300));
        assertTrue(sent.isDone() && !sent.isCompletedExceptionally());
        assertEquals(before + 1, dora.getMessages().size());
        assertSent(dora, "On my way.");
        ChatMessage last = dora.getMessages().get(dora.getMessages().size() - 1);
        assertSame(host.getModel().getMe(), last.getAuthor());
        assertEquals(START.plusMillis(600), last.getSentAt());
        assertEquals(dora.getMessages().get(before - 1).getNumber() + 1, last.getNumber());
        assertTrue(host.getLog().get(0).endsWith("Sent a message to Dora"), host.getLog().get(0));

        host.failSendingProperty().set(true);
        CompletableFuture<?> refused = host.send(dora, "Again?").toCompletableFuture();
        host.advance(Duration.ofSeconds(1));
        assertTrue(refused.isCompletedExceptionally());
        ExecutionException failure = assertThrows(ExecutionException.class, refused::get);
        assertEquals("the server did not answer in time.", failure.getCause().getMessage());
        assertEquals(before + 1, dora.getMessages().size(), "nothing arrives");
    }

    @Test
    @DisplayName("a secret sent arrives as the reader's secret after a moment, and the log names the room but not the"
            + " value; with the switch Sending fails the stage fails and nothing arrives")
    void sendingASecret() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        int before = dora.getMessages().size();
        ChatContent.Secret secret = new ChatContent.Secret("WLAN Zuhause", "correct horse battery staple");

        CompletableFuture<?> sent = host.sendSecret(dora, secret).toCompletableFuture();
        assertFalse(sent.isDone(), "the backend takes a moment");
        host.advance(Duration.ofMillis(600));

        assertTrue(sent.isDone() && !sent.isCompletedExceptionally());
        ChatMessage last = dora.getMessages().get(dora.getMessages().size() - 1);
        assertEquals(secret, last.getContent());
        assertSame(host.getModel().getMe(), last.getAuthor());
        assertEquals(before + 1, dora.getMessages().size());
        assertTrue(host.getLog().get(0).endsWith("Sent a secret to Dora"), host.getLog().get(0));
        assertFalse(String.join("\n", host.getLog()).contains("correct horse"), "the value in the log");

        host.failSendingProperty().set(true);
        CompletableFuture<?> refused = host.sendSecret(dora, secret).toCompletableFuture();
        host.advance(Duration.ofSeconds(1));
        assertTrue(refused.isCompletedExceptionally());
        assertEquals(before + 1, dora.getMessages().size(), "nothing arrives");
    }

    @Test
    @DisplayName("a reply, the chat view's onReply, arrives after a moment as the reader's message with its replyTo, the"
            + " original's number, a text or a secret, and the log names the room and the original but not a secret's"
            + " value; with the switch Sending fails the stage fails and nothing arrives")
    void replying() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom anna = room(host, "anna");
        ChatMessage signed = anna.getMessages().stream()
                .filter(message -> new ChatContent.Text("The signed contract is back :)").equals(message.getContent()))
                .findFirst().orElseThrow();
        int before = anna.getMessages().size();

        CompletableFuture<?> sent = host.reply(new ChatReply(anna, new ChatContent.Text("Great, thanks!"), signed))
                .toCompletableFuture();
        assertFalse(sent.isDone(), "the backend takes a moment");
        host.advance(Duration.ofMillis(600));

        assertTrue(sent.isDone() && !sent.isCompletedExceptionally());
        ChatMessage reply = anna.getMessages().getLast();
        assertEquals(before + 1, anna.getMessages().size());
        assertSame(host.getModel().getMe(), reply.getAuthor());
        assertEquals(new ChatContent.Text("Great, thanks!"), reply.getContent());
        assertEquals(new ChatReplyTo(signed.getNumber(), null), reply.getReplyTo());
        assertTrue(host.getLog().get(0).endsWith("Replied to message " + signed.getNumber() + " in Anna"),
                host.getLog().get(0));

        ChatContent.Secret secret = new ChatContent.Secret("Contract PIN", "4711");
        host.reply(new ChatReply(anna, secret, signed));
        host.advance(Duration.ofMillis(600));
        assertEquals(secret, anna.getMessages().getLast().getContent());
        assertEquals(new ChatReplyTo(signed.getNumber(), null), anna.getMessages().getLast().getReplyTo());
        assertFalse(String.join("\n", host.getLog()).contains("4711"), "the value in the log");

        host.failSendingProperty().set(true);
        CompletableFuture<?> refused = host.reply(new ChatReply(anna, new ChatContent.Text("Again?"), signed))
                .toCompletableFuture();
        host.advance(Duration.ofSeconds(1));
        assertTrue(refused.isCompletedExceptionally());
        assertEquals(before + 2, anna.getMessages().size(), "nothing arrives");
    }

    @Test
    @DisplayName("the reader's typing, the chat view's onTyping: the log says when the reader starts writing in a room"
            + " and when the reader stops, not every keepalive; a send ends the typing, so the next start is logged"
            + " again")
    void readersTyping() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        int before = host.getLog().size();

        host.typing(dora, true);
        host.typing(dora, true);
        host.typing(dora, true);

        assertEquals(before + 1, host.getLog().size(), "a keepalive in the log");
        assertTrue(host.getLog().get(0).endsWith("Lena is typing in Dora"), host.getLog().get(0));

        host.typing(dora, false);

        assertEquals(before + 2, host.getLog().size());
        assertTrue(host.getLog().get(0).endsWith("Lena stopped typing in Dora"), host.getLog().get(0));

        host.typing(dora, true);
        host.send(dora, "On my way.");
        host.typing(dora, true);

        assertEquals(before + 4, host.getLog().size(), "the start after a send not in the log");
        assertTrue(host.getLog().get(0).endsWith("Lena is typing in Dora"), host.getLog().get(0));
    }

    @Test
    @DisplayName("the unread sum counts every room's unread messages; opening a room marks it read, a message in "
            + "another room raises that room's count and the sum, one in the open room does not")
    void unread() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        int sum = model.getRooms().stream().mapToInt(ChatRoom::getUnreadCount).sum();
        assertTrue(sum > 0, "something is unread at the start");
        assertEquals(sum, host.unreadSumProperty().get());

        ChatRoom family = room(host, "family");
        int familyUnread = family.getUnreadCount();
        assertTrue(familyUnread > 0);
        model.setOpenRoom(family);
        assertEquals(0, family.getUnreadCount(), "the host marks the open room read");
        assertEquals(sum - familyUnread, host.unreadSumProperty().get());
        assertTrue(host.getLog().get(0).endsWith("Marked Family read"), host.getLog().get(0));

        int familyMessages = family.getMessages().size();
        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        assertEquals(familyMessages + 1, family.getMessages().size());
        ChatMessage answer = family.getMessages().get(familyMessages);
        assertNotEquals("lena", answer.getAuthor().getId(), "someone else writes");
        assertTrue(family.getMembers().contains(answer.getAuthor()), "a member of the room");
        assertEquals(0, family.getUnreadCount(), "the reader reads it in the open room");

        int sumBefore = host.unreadSumProperty().get();
        ChatRoom arrived = host.messageInAnotherRoom();
        assertNotSame(family, arrived, "never the open room");
        assertNotEquals(ChatRoomKind.PERSONAL, arrived.getKind(), "nobody else writes in the personal room");
        assertEquals(sumBefore + 1, host.unreadSumProperty().get());
        ChatRoom next = host.messageInAnotherRoom();
        assertNotSame(arrived, next, "the next message arrives in the next room");
        assertEquals(sumBefore + 2, host.unreadSumProperty().get());
    }

    @Test
    @DisplayName("a message in the open room comes after its writer typed for 2 seconds: the writer in the room's list"
            + " of people typing, then the message there and the writer gone in the same step; the files of every"
            + " fourth time come at once without a writer; nothing in the personal room")
    void othersTypeBeforeTheirMessage() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom family = room(host, "family");
        model.setOpenRoom(family);
        int messages = family.getMessages().size();

        host.messageInOpenRoom();
        assertEquals(1, family.getTyping().size(), "nobody typing");
        ChatPerson writer = family.getTyping().getFirst();
        assertNotEquals("lena", writer.getId());
        assertTrue(family.getMembers().contains(writer), "not a member of the room");
        assertEquals(messages, family.getMessages().size(), "the message before its writer typed");
        host.advance(Duration.ofMillis(1900));
        assertEquals(List.of(writer), family.getTyping());
        assertEquals(messages, family.getMessages().size(), "the message before the 2 seconds");

        host.advance(Duration.ofMillis(100));

        assertEquals(List.of(), family.getTyping(), "the writer stays in the list");
        assertEquals(messages + 1, family.getMessages().size(), "the message did not arrive");
        assertSame(writer, family.getMessages().getLast().getAuthor());
        assertEquals(0, family.getUnreadCount(), "the reader reads it in the open room");

        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        int arriving = family.getArrivingFiles().size();
        host.messageInOpenRoom();
        assertEquals(List.of(), family.getTyping(), "a writer of the files");
        assertEquals(arriving + 1, family.getArrivingFiles().size(), "the files not at once");

        ChatRoom notes = room(host, "notes");
        model.setOpenRoom(notes);
        int notesMessages = notes.getMessages().size();
        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        assertEquals(List.of(), notes.getTyping(), "someone typing in the personal room");
        assertEquals(notesMessages, notes.getMessages().size(), "a message in the personal room");
    }

    @Test
    @DisplayName("in a direct conversation the other person types for 2 seconds before the message arrives, for the"
            + " bubble of who is typing")
    void theOtherPersonTypesInADirectConversation() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom withAnna = room(host, "anna");
        host.getModel().setOpenRoom(withAnna);
        int messages = withAnna.getMessages().size();

        host.messageInOpenRoom();
        assertEquals(List.of("anna"), ids(withAnna.getTyping()), "Anna not typing");
        host.advance(Duration.ofMillis(1900));
        assertEquals(List.of("anna"), ids(withAnna.getTyping()));
        assertEquals(messages, withAnna.getMessages().size(), "the message before the 2 seconds");

        host.advance(Duration.ofMillis(100));

        assertEquals(List.of(), withAnna.getTyping(), "Anna stays typing");
        assertEquals(messages + 1, withAnna.getMessages().size(), "the message did not arrive");
        assertEquals("anna", withAnna.getMessages().getLast().getAuthor().getId());
    }

    @Test
    @DisplayName("a message whose writer typed in the open room stays unread when the reader opened another room before"
            + " it arrived")
    void typedMessageInARoomLeft() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom family = room(host, "family");
        model.setOpenRoom(family);
        int sum = host.unreadSumProperty().get();

        host.messageInOpenRoom();
        model.setOpenRoom(room(host, "notes"));
        host.advance(Duration.ofSeconds(2));

        assertEquals(1, family.getUnreadCount(), "the message in the room left not unread");
        assertEquals(sum + 1, host.unreadSumProperty().get());
        assertEquals(List.of(), family.getTyping());
    }

    @Test
    @DisplayName("with the window in the background, what others write in the open room stays unread; when it comes "
            + "back, the host tells the model that the reader returns and then marks the room read")
    void windowInTheBackground() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom family = room(host, "family");
        model.setOpenRoom(family);
        int sum = host.unreadSumProperty().get();

        host.inBackgroundProperty().set(true);
        assertTrue(host.getLog().get(0).endsWith("The window went to the background"), host.getLog().get(0));
        host.messageInOpenRoom();
        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        assertEquals(2, family.getUnreadCount(), "nobody reads the open room in the background");
        assertEquals(sum + 2, host.unreadSumProperty().get());
        host.fileFromAnotherDevice();
        host.advance(Duration.ofSeconds(2));
        assertEquals(3, family.getUnreadCount(), "a file another device sent stays unread too");

        host.inBackgroundProperty().set(false);
        assertEquals(0, family.getUnreadCount(), "the host marks the room read after the return");
        assertEquals(sum, host.unreadSumProperty().get());
        assertTrue(host.getLog().get(0).endsWith("Marked Family read"), host.getLog().get(0));
        assertTrue(host.getLog().get(1).endsWith("returns to Family: 3 new"), host.getLog().get(1));

        host.inBackgroundProperty().set(true);
        host.inBackgroundProperty().set(false);
        assertTrue(host.getLog().get(0).endsWith("returns to Family: 0 new"), host.getLog().get(0));
        host.messageInOpenRoom();
        host.advance(Duration.ofSeconds(2));
        assertEquals(0, family.getUnreadCount(), "the reader reads the open room again");

        model.setOpenRoom(null);
        host.inBackgroundProperty().set(true);
        host.inBackgroundProperty().set(false);
        assertTrue(host.getLog().get(0).endsWith("The window came back"), host.getLog().get(0));
    }

    @Test
    @DisplayName("older messages arrive a page at a time after the chosen delay, in front of the loaded ones; with the "
            + "switch on the load fails with the reason; at the start of the conversation nothing older is left")
    void loadingOlder() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom release = longRoom(host);
        assertEquals(ChatShowcaseViewModel.LoadDelay.SHORT, host.olderDelayProperty().get());
        host.olderDelayProperty().set(ChatShowcaseViewModel.LoadDelay.LONG);
        long oldest = release.getMessages().get(0).getNumber();

        CompletableFuture<?> page = host.loadOlder(release).toCompletableFuture();
        host.advance(Duration.ofMillis(2900));
        assertFalse(page.isDone(), "three seconds");
        assertEquals(40, release.getMessages().size());
        host.advance(Duration.ofMillis(100));
        assertTrue(page.isDone() && !page.isCompletedExceptionally());
        assertEquals(40 + ChatShowcaseViewModel.OLDER_PAGE, release.getMessages().size());
        assertEquals(oldest - ChatShowcaseViewModel.OLDER_PAGE, release.getMessages().get(0).getNumber());
        assertTrue(release.hasOlder());

        host.failOlderProperty().set(true);
        CompletableFuture<?> failed = host.loadOlder(release).toCompletableFuture();
        host.advance(Duration.ofSeconds(3));
        ExecutionException failure = assertThrows(ExecutionException.class, failed::get);
        assertEquals("The server does not answer.", failure.getCause().getMessage());
        assertEquals(40 + ChatShowcaseViewModel.OLDER_PAGE, release.getMessages().size(), "nothing arrives");

        host.failOlderProperty().set(false);
        host.olderDelayProperty().set(ChatShowcaseViewModel.LoadDelay.SHORT);
        while (release.hasOlder()) {
            host.loadOlder(release);
            host.advance(Duration.ofMillis(300));
        }
        for (int index = 0; index < release.getMessages().size(); index++) {
            assertEquals(index + 1, release.getMessages().get(index).getNumber(), "the whole history, in order");
        }
        assertTrue(host.getLog().get(0).contains("older messages of Release 1.1"), host.getLog().get(0));
    }

    @Test
    @DisplayName("a room's state: Ben's birthday room marked Invitation with Accept and Decline, which the backend"
            + " answers by changing the room, the book club marked Removed with a notice without actions, lines among"
            + " the messages, and no new message in a room with a notice")
    void roomState() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom birthday = room(host, "birthday");
        ChatRoom books = room(host, "books");

        assertEquals("Invitation", birthday.getMark());
        assertEquals(List.of("Accept", "Decline"), birthday.getNotice().actions().stream()
                .map(ChatAction::text).toList());
        assertEquals("Removed", books.getMark());
        assertEquals(List.of(), books.getNotice().actions(), "a removed reader is offered nothing");
        assertFalse(books.getMessages().isEmpty(), "the removed reader still reads what was written");
        assertFalse(room(host, "family").getLines().isEmpty(), "lines among the family's messages");
        assertTrue(room(host, "family").getLines().stream().anyMatch(line -> line.getNote() != null),
                "a line with a note");
        for (int message = 0; message < 2 * model.getRooms().size(); message++) {
            ChatRoom arrived = host.messageInAnotherRoom();
            assertNotSame(birthday, arrived, "a message in a room the reader is invited to");
            assertNotSame(books, arrived, "a message in a room the reader was removed from");
        }

        int lines = birthday.getLines().size();
        CompletionStage<?> accepting = run(birthday.getNotice(), "Accept");
        assertFalse(accepting.toCompletableFuture().isDone(), "the backend answers at once");
        assertEquals("Invitation", birthday.getMark(), "the room changed before the backend answered");
        host.advance(Duration.ofSeconds(1));
        assertTrue(accepting.toCompletableFuture().isDone(), "the stage of Accept runs on");
        assertNull(birthday.getMark());
        assertNull(birthday.getNotice(), "the input comes back");
        assertEquals(lines + 1, birthday.getLines().size(), "a line says that the reader joined");
        assertEquals("Lena joined", birthday.getLines().getLast().getText());
        assertTrue(host.getLog().get(0).endsWith("Accepted the invitation to Ben's birthday"), host.getLog().get(0));

        ChatShowcaseViewModel declining = new ChatShowcaseViewModel(START);
        ChatRoom declined = room(declining, "birthday");
        run(declined.getNotice(), "Decline");
        declining.advance(Duration.ofSeconds(1));
        assertEquals("Declined", declined.getMark());
        assertEquals(List.of(), declined.getNotice().actions());
        assertEquals(List.of("Remove from list"), texts(declined.getListActions()));
    }

    @Test
    @DisplayName("members, new rooms and ended rooms: a group the reader made shows its members and invitations with"
            + " Remove, Withdraw, Invite, Rename and Delete room, which the backend answers; another group offers Leave"
            + " room; New room makes a room with its invitations and opens it; Remove from list takes an ended room"
            + " out")
    void membersNewRoomAndRemoveFromList() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom family = room(host, "family");
        ChatRoom climbing = room(host, "climbing");

        assertEquals("lena Creator []", line(family.getMemberLines().getFirst()));
        assertEquals("anna Member [Remove]", line(family.getMemberLines().get(1)));
        assertTrue(line(family.getMemberLines().getLast()).matches("dora Invited until \\d+ \\w+ \\[Withdraw]"),
                line(family.getMemberLines().getLast()));
        assertEquals(List.of("Invite", "Rename", "Delete room"), texts(family.getRoomActions()));
        assertEquals(List.of("ben"), ((ChatAction.AskPersons) family.getRoomActions().getFirst()).persons().stream()
                .map(ChatPerson::getId).toList(), "Invite offers who is neither a member nor invited");
        assertEquals("lena Member []", line(climbing.getMemberLines().getFirst()));
        assertTrue(climbing.getMemberLines().stream().anyMatch(line -> line(line).equals("ben Creator []")),
                "Ben made the climbing club");
        assertEquals(List.of("Leave room"), texts(climbing.getRoomActions()));
        assertTrue(((ChatAction.Confirm) climbing.getRoomActions().getFirst()).destructive(), "Leave room is not"
                + " destructive");
        assertTrue(((ChatAction.Confirm) family.getRoomActions().getLast()).destructive(), "Delete room is not"
                + " destructive");
        assertFalse(((ChatAction.Confirm) family.getMemberLines().get(1).actions().getFirst()).destructive(),
                "Remove is destructive");

        ((ChatAction.Confirm) family.getMemberLines().get(1).actions().getFirst()).action().get();
        host.advance(Duration.ofSeconds(1));
        assertFalse(family.getMembers().contains(host.getOthers().getFirst()), "Anna is still a member");
        assertEquals("Lena removed Anna", family.getLines().getLast().getText());
        ((ChatAction.AskPersons) family.getRoomActions().getFirst()).action().apply(List.of(host.getOthers().get(1)));
        host.advance(Duration.ofSeconds(1));
        assertTrue(family.getMemberLines().stream().anyMatch(line -> line(line).startsWith("ben Invited until")),
                "Ben is not invited");
        ((ChatAction.AskName) family.getRoomActions().stream().filter(action -> action.text().equals("Rename"))
                .findFirst().orElseThrow()).action().apply("The Kellers");
        host.advance(Duration.ofSeconds(1));
        assertEquals("The Kellers", family.getTitle());

        assertEquals(List.of(), climbing.getListActions(), "Remove from list for a room the reader is in");
        ((ChatAction.Confirm) climbing.getRoomActions().getFirst()).action().get();
        host.advance(Duration.ofSeconds(1));
        assertEquals(List.of("Remove from list"), texts(climbing.getListActions()));
        assertEquals("Left", climbing.getMark());
        assertNotNull(climbing.getNotice());
        assertEquals(List.of(), climbing.getMemberLines());
        model.setOpenRoom(climbing);
        ((ChatAction.Run) climbing.getListActions().getFirst()).action().get();
        assertFalse(model.getRooms().contains(climbing));
        assertNull(model.getOpenRoom(), "the host closes the room it removes");
        assertTrue(host.getLog().get(0).endsWith("Removed Climbing club from the list"), host.getLog().get(0));

        host.createRoom("Ski trip", List.of(host.getOthers().get(0), host.getOthers().get(3)));
        ChatRoom ski = model.getOpenRoom();
        assertEquals("Ski trip", ski.getTitle());
        assertTrue(model.getRooms().contains(ski));
        assertEquals(List.of("lena Creator []", "anna Invited until 17 Dec [Withdraw]",
                "dora Invited until 17 Dec [Withdraw]"), ski.getMemberLines().stream()
                .map(ChatShowcaseViewModelTest::line).map(line -> line.replaceAll("until \\d+ \\w+", "until 17 Dec"))
                .toList());
        assertEquals(List.of("Lena made the room", "Lena invited Anna, Dora"),
                ski.getLines().stream().map(ChatLine::getText).toList());
        assertEquals(List.of("Remove from list"), texts(room(host, "books").getListActions()),
                "the room the reader was removed from offers no Remove from list");
    }

    /** A member line as text: the person's id, the state and the actions' texts. */
    private static String line(ChatMemberLine line) {
        return line.person().getId() + " " + line.state() + " " + texts(line.actions());
    }

    private static List<String> texts(List<ChatAction> actions) {
        return actions.stream().map(ChatAction::text).toList();
    }

    /** Chooses an action of a notice, as its button does, and returns the stage of the backend's answer. */
    private static CompletionStage<?> run(ChatNotice notice, String text) {
        return notice.actions().stream()
                .filter(action -> action.text().equals(text))
                .map(ChatAction.Run.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no action " + text))
                .action().get();
    }

    @Test
    @DisplayName("the connection's switch sets each state with its reason and next try, which moves on while it "
            + "reconnects; the reader shows online only while connected and the switch Show me online is on")
    void connection() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        assertEquals(ChatConnection.State.CONNECTED, host.connectionStateProperty().get());
        assertTrue(model.isShowMeOnline());
        assertTrue(model.getMe().isOnline());

        host.connectionStateProperty().set(ChatConnection.State.RECONNECTING);
        assertEquals(ChatConnection.reconnecting(START.plusSeconds(30), "The server does not answer."),
                model.getConnection());
        assertFalse(model.getMe().isOnline(), "nobody sees the reader without a connection");
        host.advance(Duration.ofSeconds(30));
        assertEquals(START.plusSeconds(60), model.getConnection().getNextTry(), "the next try after the last");

        host.connectionStateProperty().set(ChatConnection.State.NOT_CONNECTED);
        assertEquals(ChatConnection.notConnected(), model.getConnection());
        host.connectionStateProperty().set(ChatConnection.State.WAITING_FOR_CONFIRMATION);
        assertEquals(ChatConnection.waitingForConfirmation(), model.getConnection());
        host.connectionStateProperty().set(ChatConnection.State.STOPPED);
        assertEquals(ChatConnection.stopped("the server refused this device's key."), model.getConnection());

        host.connectionStateProperty().set(ChatConnection.State.CONNECTED);
        assertEquals(ChatConnection.connected(), model.getConnection());
        assertTrue(model.getMe().isOnline());
        model.setShowMeOnline(false);
        assertFalse(model.getMe().isOnline(), "the backend hides the reader");
        assertTrue(host.getLog().get(0).endsWith("Show me online: off"), host.getLog().get(0));
    }

    @Test
    @DisplayName("files sent go one at a time, the others waiting with their place; a file sent arrives as the "
            + "reader's message with the same file, in the room's files and the storage; folders are not sent")
    void sendingFiles(@TempDir Path folder) throws IOException {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        Path minutes = sized(folder.resolve("minutes.pdf"), 5_000_000);
        Path photo = sized(folder.resolve("photo.jpg"), 2_500_000);
        long storage = host.getModel().getStorageUsed();
        assertEquals(ChatShowcaseViewModel.TransferSpeed.NORMAL, host.transferSpeedProperty().get());

        host.sendFiles(dora, List.of(minutes, folder, photo));
        assertEquals(2, dora.getUploads().size(), "the folder is left out");
        ChatFile first = dora.getUploads().get(0);
        ChatFile second = dora.getUploads().get(1);
        assertEquals("minutes.pdf", first.getName());
        assertEquals(5_000_000, first.getSize());
        assertEquals("application/pdf", first.getType());
        assertSame(host.getModel().getMe(), first.getSender());
        assertEquals(new ChatTransfer.Moving(0, 5_000_000, 2_500_000, Duration.ofSeconds(2)), first.getTransfer());
        assertEquals(new ChatTransfer.Waiting(1), second.getTransfer());

        host.advance(Duration.ofSeconds(1));
        assertEquals(new ChatTransfer.Moving(2_500_000, 5_000_000, 2_500_000, Duration.ofSeconds(1)),
                first.getTransfer());
        int messages = dora.getMessages().size();
        host.advance(Duration.ofSeconds(1));
        assertEquals(List.of(second), dora.getUploads(), "the host takes the upload away once its message is there");
        assertEquals(messages + 1, dora.getMessages().size());
        ChatMessage sent = dora.getMessages().get(messages);
        assertSame(first, sent.getFile(), "the message carries the file that was sent");
        assertSame(host.getModel().getMe(), sent.getAuthor());
        assertNull(first.getTransfer(), "nothing moves any more");
        assertTrue(dora.getFiles().contains(first));
        assertEquals(storage + 5_000_000, host.getModel().getStorageUsed());
        assertEquals(new ChatTransfer.Moving(0, 2_500_000, 2_500_000, Duration.ofSeconds(1)), second.getTransfer());
        assertTrue(host.getLog().stream().anyMatch(line -> line.endsWith("Sent minutes.pdf to Dora")), host.getLog()::toString);
    }

    @Test
    @DisplayName("the files of one send, two or more, get one group with a fresh id and their number, folders left"
            + " out; a single file gets none; the message of a file sent carries its group")
    void sendingSeveralFilesAsAGroup(@TempDir Path folder) throws IOException {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        Path minutes = sized(folder.resolve("minutes.pdf"), 1_000);
        Path photo = sized(folder.resolve("photo.jpg"), 1_000);
        Path notes = sized(folder.resolve("notes.txt"), 1_000);

        host.sendFiles(dora, List.of(minutes, photo));
        host.sendFiles(dora, List.of(notes));
        host.sendFiles(dora, List.of(minutes, folder, photo, notes));

        List<ChatFile> uploads = dora.getUploads();
        assertEquals(6, uploads.size());
        ChatFileGroup first = uploads.get(0).getGroup();
        assertNotNull(first, "files sent together without a group");
        assertEquals(2, first.count());
        assertSame(first, uploads.get(1).getGroup());
        assertNull(uploads.get(2).getGroup(), "a single file in a group");
        ChatFileGroup third = uploads.get(3).getGroup();
        assertEquals(3, third.count(), "the folder counts");
        assertSame(third, uploads.get(4).getGroup());
        assertSame(third, uploads.get(5).getGroup());
        assertNotEquals(first.id(), third.id());

        int messages = dora.getMessages().size();
        host.advance(Duration.ofSeconds(1));
        assertSame(first, dora.getMessages().get(messages).getFile().getGroup());
    }

    @Test
    @DisplayName("the page's own source of files shares the reader's file the backend keeps already: after a moment it"
            + " arrives as the reader's message with the file, without an upload and without counting for the storage"
            + " again, and the next file is offered; while failSending is on it is not shared")
    void sharingAnOwnFile() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom dora = room(host, "dora");
        long storage = host.getModel().getStorageUsed();
        int messages = dora.getMessages().size();
        String offered = host.getOwnFile();

        host.shareOwnFile(dora);
        assertEquals(messages, dora.getMessages().size(), "shared before the backend took it");
        assertEquals(List.of(), dora.getUploads(), "a file the backend keeps is uploaded");
        assertNotEquals(offered, host.getOwnFile(), "the same file is offered again");

        host.advance(Duration.ofSeconds(1));
        assertEquals(messages + 1, dora.getMessages().size());
        ChatMessage shared = dora.getMessages().get(messages);
        assertEquals(offered, shared.getFile().getName());
        assertSame(host.getModel().getMe(), shared.getAuthor());
        assertSame(host.getModel().getMe(), shared.getFile().getSender());
        assertTrue(dora.getFiles().contains(shared.getFile()));
        assertEquals(storage, host.getModel().getStorageUsed(), "a shared file counts again");
        assertTrue(host.getLog().getFirst().endsWith("Shared " + offered + " from the reader's files to Dora"),
                host.getLog()::toString);

        host.failSendingProperty().set(true);
        host.shareOwnFile(dora);
        host.advance(Duration.ofSeconds(1));
        assertEquals(messages + 1, dora.getMessages().size(), "shared while sending fails");
        assertTrue(host.getLog().getFirst().endsWith("Could not share a file to Dora"), host.getLog()::toString);
    }

    @Test
    @DisplayName("another device sends a file into the open room: one of the room's others announces it, its bytes "
            + "arrive on the simulated clock while connected, and once all are there it turns into the sender's "
            + "message with the file; in the personal room it comes from the reader's own device; with Transfers "
            + "break off it is dropped halfway")
    void fileFromAnotherDevice() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatRoom anna = room(host, "anna");
        model.setOpenRoom(anna);

        ChatArrivingFile file = host.fileFromAnotherDevice();
        assertEquals(List.of(file), anna.getArrivingFiles());
        assertEquals("anna", file.getSender().getId());
        assertEquals(3_000_000, file.getSize());
        assertEquals(START, file.getAnnouncedAt());
        assertEquals(0, file.getBytesArrived());
        host.advance(Duration.ofMillis(400));
        assertEquals(1_000_000, file.getBytesArrived(), "2.5 MB/s");
        host.connectionStateProperty().set(ChatConnection.State.NOT_CONNECTED);
        host.advance(Duration.ofSeconds(1));
        assertEquals(1_000_000, file.getBytesArrived(), "nothing arrives without the connection");
        host.connectionStateProperty().set(ChatConnection.State.CONNECTED);

        int messages = anna.getMessages().size();
        host.advance(Duration.ofMillis(800));
        assertEquals(List.of(), anna.getArrivingFiles(), "the host takes it away once its message is there");
        assertEquals(messages + 1, anna.getMessages().size());
        ChatMessage sent = anna.getMessages().get(messages);
        assertSame(file.getSender(), sent.getAuthor());
        assertEquals("scan-2026-12-09.pdf", sent.getFile().getName());
        assertEquals(3_000_000, sent.getFile().getSize());
        assertTrue(anna.getFiles().contains(sent.getFile()));
        assertEquals(0, anna.getUnreadCount(), "read in the open room");
        assertTrue(host.getLog().get(0).endsWith("Anna sent scan-2026-12-09.pdf to Anna"), host.getLog().get(0));

        model.setOpenRoom(room(host, "notes"));
        assertSame(model.getMe(), host.fileFromAnotherDevice().getSender(), "another device of the reader's own");

        model.setOpenRoom(anna);
        host.breakOffProperty().set(true);
        ChatArrivingFile dropped = host.fileFromAnotherDevice();
        host.advance(Duration.ofSeconds(2));
        assertFalse(anna.getArrivingFiles().contains(dropped), "the host takes a dropped upload away");
        assertEquals(messages + 1, anna.getMessages().size(), "no message for a dropped upload");
        assertTrue(host.getLog().stream().anyMatch(line -> line.endsWith("broke off")), host.getLog()::toString);
        model.setOpenRoom(null);
        assertNull(host.fileFromAnotherDevice(), "no file while no room is open");
    }

    @Test
    @DisplayName("the sample holds a group of files another member sent, 3 of 8 there and counted once as unread;"
            + " the rest arrive file after file, an arriving file at a time, then its message with the group, and"
            + " count no more")
    void sampleGroupArrivesFileAfterFile() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.FAST);
        ChatRoom school = room(host, "school");

        List<ChatMessage> grouped = grouped(school);
        assertEquals(3, grouped.size(), "3 of the group's files there");
        ChatFileGroup group = grouped.getFirst().getFile().getGroup();
        assertEquals(8, group.count());
        ChatPerson sender = grouped.getFirst().getAuthor();
        assertNotEquals("lena", sender.getId(), "another member sends it");
        for (ChatMessage message : grouped) {
            assertEquals(group, message.getFile().getGroup());
            assertSame(sender, message.getAuthor());
        }
        assertEquals(1, school.getUnreadCount(), "the group counts once");
        assertEquals(1, school.getArrivingFiles().size(), "the next file on its way");
        assertSame(sender, school.getArrivingFiles().getFirst().getSender());

        for (int step = 0; step < 400 && grouped(school).size() < 8; step++) {
            host.advance(Duration.ofMillis(250));
            assertTrue(school.getArrivingFiles().size() <= 1, "more than one file arriving at a time");
        }

        assertEquals(8, grouped(school).size(), "the rest did not arrive");
        for (ChatMessage message : grouped(school)) {
            assertEquals(group, message.getFile().getGroup());
            assertSame(sender, message.getAuthor());
            assertTrue(school.getFiles().contains(message.getFile()), "a file not in the room's files");
        }
        assertEquals(List.of(), school.getArrivingFiles());
        assertEquals(1, school.getUnreadCount(), "a later file of the group counted");
    }

    @Test
    @DisplayName("now and then the others drop files instead of writing, every fourth time: a group sent file after"
            + " file, an arriving file at a time, then its message with the group; in a room that is not open the"
            + " group counts once, for its first message")
    void othersDropAGroupNowAndThen() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.FAST);
        for (int written = 0; written < 3; written++) {
            host.messageInAnotherRoom();
        }
        int sum = host.unreadSumProperty().get();

        ChatRoom room = host.messageInAnotherRoom();
        assertEquals(List.of(), grouped(room), "a room that holds a group already");
        assertEquals(1, room.getArrivingFiles().size(), "no file on its way");
        ChatPerson sender = room.getArrivingFiles().getFirst().getSender();
        assertNotEquals("lena", sender.getId());
        assertEquals(sum, host.unreadSumProperty().get(), "counted before a file is there");
        assertTrue(host.getLog().getFirst().endsWith("A device of " + sender.getDisplayName() + " sends 4 files to "
                + room.getTitle()), host.getLog()::toString);

        for (int step = 0; step < 100 && grouped(room).size() < 4; step++) {
            host.advance(Duration.ofMillis(100));
            assertTrue(room.getArrivingFiles().size() <= 1, "more than one file arriving at a time");
            if (!grouped(room).isEmpty()) {
                assertEquals(sum + 1, host.unreadSumProperty().get(), "the group not counted once");
            }
        }

        List<ChatMessage> group = grouped(room);
        assertEquals(4, group.size(), "the group did not arrive");
        assertEquals(4, group.getFirst().getFile().getGroup().count());
        for (ChatMessage message : group) {
            assertEquals(group.getFirst().getFile().getGroup(), message.getFile().getGroup());
            assertSame(sender, message.getAuthor());
        }
        assertEquals(List.of(), room.getArrivingFiles());
        assertEquals(sum + 1, host.unreadSumProperty().get(), "a later file of the group counted");
    }

    @Test
    @DisplayName("with the window in the background a group dropped into the open room counts once, for its first"
            + " message; once the reader returned and saw it, its later files count no more, also in the background")
    void groupInTheOpenRoomInTheBackground() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.FAST);
        ChatRoom family = room(host, "family");
        host.getModel().setOpenRoom(family);
        host.inBackgroundProperty().set(true);
        for (int written = 0; written < 3; written++) {
            host.messageInOpenRoom();
        }
        host.advance(Duration.ofSeconds(2));
        assertEquals(3, family.getUnreadCount());

        host.messageInOpenRoom();
        for (int step = 0; step < 100 && grouped(family).isEmpty(); step++) {
            host.advance(Duration.ofMillis(100));
        }
        assertEquals(1, grouped(family).size(), "the group's first file not there");
        assertEquals(4, family.getUnreadCount(), "the group not counted once");

        host.inBackgroundProperty().set(false);
        assertTrue(host.getLog().get(1).endsWith("returns to Family: 4 new"), host.getLog()::toString);
        host.inBackgroundProperty().set(true);
        for (int step = 0; step < 100 && grouped(family).size() < 4; step++) {
            host.advance(Duration.ofMillis(100));
        }

        assertEquals(4, grouped(family).size(), "the group did not arrive");
        assertEquals(0, family.getUnreadCount(), "a later file of a group the reader saw counted");
    }

    @Test
    @DisplayName("an upload the reader cancels is not sent and frees its place; one that failed goes again on Try "
            + "again; a refused one says why; Close takes its card away")
    void cancellingAndRetrying() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom anna = room(host, "anna");
        host.getModel().setOpenRoom(anna);

        host.sendSampleFiles();
        List<ChatFile> uploads = List.copyOf(anna.getUploads());
        assertEquals(3, uploads.size());
        ChatFile video = uploads.get(0);
        ChatFile pdf = uploads.get(1);
        ChatFile zip = uploads.get(2);
        assertTrue(video.getSize() > 1_000_000_000L);
        assertEquals(new ChatTransfer.Failed("the file has 1.4 GB, more than the 1 GB the server takes."),
                video.getTransfer(), "refused at once, the next one moves");
        assertInstanceOf(ChatTransfer.Moving.class, pdf.getTransfer());
        assertEquals(new ChatTransfer.Waiting(1), zip.getTransfer());

        host.cancel(pdf);
        assertEquals(new ChatTransfer.Cancelled(), pdf.getTransfer());
        assertInstanceOf(ChatTransfer.Moving.class, zip.getTransfer(), "the next file goes");
        host.dismiss(pdf);
        host.dismiss(video);
        assertEquals(List.of(zip), anna.getUploads());

        host.refuseUploadsProperty().set(true);
        host.cancel(zip);
        host.retry(zip);
        assertEquals(new ChatTransfer.Failed("your storage is full."), zip.getTransfer(),
                "the backend refuses it when it starts");
        host.refuseUploadsProperty().set(false);
        host.retry(zip);
        assertEquals(new ChatTransfer.Moving(0, zip.getSize(), 2_500_000,
                Duration.ofMillis(zip.getSize() * 1000 / 2_500_000)), zip.getTransfer());
    }

    @Test
    @DisplayName("without a connection a moving file keeps its progress and waits with its next try, which moves "
            + "back further each time; back online it goes on; with Transfers break off it fails halfway")
    void transfersWithoutConnection() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom anna = room(host, "anna");
        host.getModel().setOpenRoom(anna);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.SLOW);
        host.sendSampleFiles();
        ChatFile pdf = anna.getUploads().get(1);
        host.advance(Duration.ofSeconds(2));
        ChatTransfer.Moving moving = assertInstanceOf(ChatTransfer.Moving.class, pdf.getTransfer());
        assertEquals(600_000, moving.done());

        host.connectionStateProperty().set(ChatConnection.State.RECONNECTING);
        host.advance(Duration.ofMillis(100));
        ChatTransfer.WaitingForConnection waiting =
                assertInstanceOf(ChatTransfer.WaitingForConnection.class, pdf.getTransfer());
        assertEquals(600_000, waiting.done(), "the progress stays");
        assertEquals(host.now().plusSeconds(2), waiting.nextTry());
        assertEquals("The server does not answer.", waiting.reason());
        host.advance(Duration.ofSeconds(2));
        waiting = assertInstanceOf(ChatTransfer.WaitingForConnection.class, pdf.getTransfer());
        assertEquals(host.now().plusSeconds(4), waiting.nextTry(), "the pause doubles");

        host.connectionStateProperty().set(ChatConnection.State.CONNECTED);
        host.advance(Duration.ofSeconds(1));
        moving = assertInstanceOf(ChatTransfer.Moving.class, pdf.getTransfer());
        assertEquals(900_000, moving.done(), "back online it goes on");

        host.breakOffProperty().set(true);
        host.advance(Duration.ofSeconds(10));
        assertEquals(new ChatTransfer.Failed("the connection broke off."), pdf.getTransfer());
    }

    @Test
    @DisplayName("saves run two at once, the third waits; a saved file is saved to its path, nothing written; Open, "
            + "Show in folder and a link are only logged")
    void saving(@TempDir Path folder) {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        List<ChatFile> files = longRoom(host).getFiles().subList(0, 3);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.FAST);

        for (ChatFile file : files) {
            host.save(file, folder.resolve(file.getName()));
        }
        assertInstanceOf(ChatTransfer.Moving.class, files.get(0).getTransfer());
        assertInstanceOf(ChatTransfer.Moving.class, files.get(1).getTransfer());
        assertEquals(new ChatTransfer.Waiting(1), files.get(2).getTransfer());

        for (int second = 0; second < 30; second++) {
            host.advance(Duration.ofSeconds(1));
        }
        for (ChatFile file : files) {
            assertEquals(new ChatTransfer.Done(), file.getTransfer(), file.getName());
            assertEquals(folder.resolve(file.getName()), file.getSavedTo());
        }
        assertTrue(Files.notExists(folder.resolve(files.get(0).getName())), "nothing is written");

        host.openFile(files.get(0));
        assertTrue(host.getLog().get(0).endsWith("Open " + folder.resolve(files.get(0).getName())
                + " (not run: nothing was written)"), host.getLog().get(0));
        host.showInFolder(files.get(0));
        assertTrue(host.getLog().get(0).endsWith("Show " + folder + " (not run)"), host.getLog().get(0));
        host.openLink("https://example.org/plan");
        assertTrue(host.getLog().get(0).endsWith("Open the link https://example.org/plan (not run)"),
                host.getLog().get(0));
    }

    @Test
    @DisplayName("a deleted message stays as a placeholder with the time of its deletion; its file leaves the room's "
            + "files, its save stops, and the reader's own file frees its storage")
    void deleting() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom anna = room(host, "anna");
        ChatMessage priceList = anna.getMessages().stream()
                .filter(message -> message.getFile() != null && message.getFile().getName().equals("price-list-2027.pdf"))
                .findFirst().orElseThrow();
        ChatFile file = priceList.getFile();
        host.save(file, Path.of("price-list-2027.pdf"));
        long storage = host.getModel().getStorageUsed();
        host.advance(Duration.ofSeconds(5));

        host.delete(priceList);
        assertEquals(host.now(), priceList.getDeletedAt());
        assertFalse(anna.getFiles().contains(file));
        assertTrue(anna.getMessages().contains(priceList), "the placeholder stays");
        assertEquals(storage - file.getSize(), host.getModel().getStorageUsed(), "the reader's file freed its room");
        assertTrue(host.getLog().get(0).endsWith("Deleted a message in Anna"), host.getLog().get(0));
    }

    @Test
    @DisplayName("the reader's reaction goes into the message's map at once, replaces the reader's one before, and"
            + " leaves it for none; the log says each")
    void reacting() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatPerson me = host.getModel().getMe();
        ChatMessage signed = room(host, "anna").getMessages().stream()
                .filter(message -> new ChatContent.Text("The signed contract is back :)").equals(message.getContent()))
                .findFirst().orElseThrow();

        host.react(signed, ChatReaction.THUMBS_UP);
        assertEquals(ChatReaction.THUMBS_UP, signed.getReactions().get(me));
        assertTrue(host.getLog().get(0).endsWith("Reacted with thumbs-up in Anna"), host.getLog().get(0));

        host.react(signed, null);
        assertFalse(signed.getReactions().containsKey(me));
        assertTrue(host.getLog().get(0).endsWith("Took a reaction back in Anna"), host.getLog().get(0));
    }

    @Test
    @DisplayName("a few seconds after the reader's message arrives in a group, another member reacts to it; not in a"
            + " direct conversation")
    void aMemberReactsToTheReadersMessage() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom family = room(host, "family");
        ChatRoom dora = room(host, "dora");

        host.send(family, "Bringing dessert.");
        host.send(dora, "On my way.");
        host.advance(Duration.ofMillis(600));
        ChatMessage dessert = family.getMessages().getLast();
        assertEquals(Map.of(), dessert.getReactions(), "a reaction at once");
        host.advance(Duration.ofSeconds(2));
        assertEquals(Map.of(), dessert.getReactions(), "a reaction before a few seconds");
        host.advance(Duration.ofSeconds(1));

        assertEquals(Map.of(host.getOthers().getFirst(), ChatReaction.HEART), dessert.getReactions());
        assertTrue(host.getLog().get(0).endsWith("Anna reacted with heart in Family"), host.getLog().get(0));
        assertEquals(Map.of(), dora.getMessages().getLast().getReactions(), "a reaction in a direct conversation");
    }

    @Test
    @DisplayName("the reader's mark asks the room's others to read the message at once, who read it one after the"
            + " other, each a few seconds after the one before; a mark taken back is gone at once and nobody reads on,"
            + " and a new one starts from nobody")
    void markingAMessageAsImportant() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom family = room(host, "family");
        ChatMessage plan = family.getMessages().stream()
                .filter(message -> message.getAuthor() == host.getModel().getMe())
                .findFirst().orElseThrow();

        host.markImportant(plan, true);
        assertEquals(List.of("anna", "carl", "emil", "frida"), ids(plan.getImportance().asked()));
        assertEquals(List.of(), plan.getImportance().readBy(), "read at once");
        assertTrue(host.getLog().get(0).endsWith("Marked a message in Family as important"), host.getLog().get(0));

        host.advance(Duration.ofMillis(2900));
        assertEquals(List.of(), plan.getImportance().readBy(), "read before a few seconds");
        host.advance(Duration.ofMillis(100));
        assertEquals(List.of("anna"), ids(plan.getImportance().readBy()));
        assertTrue(host.getLog().get(0).endsWith("Anna read the important message in Family"), host.getLog().get(0));
        host.advance(Duration.ofSeconds(3));
        assertEquals(List.of("anna", "carl"), ids(plan.getImportance().readBy()));
        assertEquals(List.of("anna", "carl", "emil", "frida"), ids(plan.getImportance().asked()));

        host.markImportant(plan, false);
        assertNull(plan.getImportance());
        assertTrue(host.getLog().get(0).endsWith("Took the important mark off a message in Family"),
                host.getLog().get(0));
        host.advance(Duration.ofSeconds(1));
        host.markImportant(plan, true);
        host.advance(Duration.ofSeconds(2));
        assertEquals(List.of(), plan.getImportance().readBy(), "the mark before goes on");
        for (int second = 0; second < 12; second++) {
            host.advance(Duration.ofSeconds(1));
        }
        assertEquals(List.of("anna", "carl", "emil", "frida"), ids(plan.getImportance().readBy()));
    }

    @Test
    @DisplayName("deleting the message that carries the importance of a group of files gives it to the group's first"
            + " message that is left, with who read it, and the others read on; the last one takes it along")
    void deletingTheImportantMessageOfAGroup(@TempDir Path folder) throws IOException {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        host.transferSpeedProperty().set(ChatShowcaseViewModel.TransferSpeed.FAST);
        ChatRoom family = room(host, "family");
        host.sendFiles(family, List.of(sized(folder.resolve("a.txt"), 1_000), sized(folder.resolve("b.txt"), 1_000),
                sized(folder.resolve("c.txt"), 1_000)));
        ChatFileGroup sent = family.getUploads().getFirst().getGroup();
        for (int step = 0; step < 100 && !family.getUploads().isEmpty(); step++) {
            host.advance(Duration.ofMillis(250));
        }
        List<ChatMessage> group = family.getMessages().stream()
                .filter(message -> message.getFile() != null && sent.equals(message.getFile().getGroup())).toList();
        ChatMessage first = group.get(0);
        ChatMessage second = group.get(1);
        ChatMessage third = group.get(2);

        host.markImportant(first, true);
        host.advance(Duration.ofSeconds(3));
        assertEquals(List.of("anna"), ids(first.getImportance().readBy()));
        host.delete(third);
        assertEquals(List.of("anna"), ids(first.getImportance().readBy()), "another message of the group was deleted");

        host.delete(first);
        assertNull(first.getImportance(), "two messages carry the group's importance");
        assertEquals(List.of("anna"), ids(second.getImportance().readBy()));
        assertEquals(List.of("anna", "carl", "emil", "frida"), ids(second.getImportance().asked()));
        host.advance(Duration.ofSeconds(3));
        assertEquals(List.of("anna", "carl"), ids(second.getImportance().readBy()), "the others do not read on");

        host.delete(second);
        host.advance(Duration.ofSeconds(3));
        assertNull(third.getImportance(), "a deleted message got the importance");
    }

    @Test
    @DisplayName("Anna marks her newest message in the open room she is in, else in her direct conversation, and with"
            + " the next press an older one; the others are asked to read it, and the host gives it as read a moment"
            + " after the reader does")
    void annaMarksMessages() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        ChatPerson me = model.getMe();
        ChatRoom anna = room(host, "anna");
        ChatRoom family = room(host, "family");
        model.setOpenRoom(room(host, "release"));
        int unread = anna.getUnreadCount();

        ChatMessage newest = host.annaMarksAMessage();
        assertEquals("contract-signed.pdf", newest.getFile().getName());
        assertTrue(anna.getMessages().contains(newest));
        assertEquals(new ChatImportance(List.of(me), List.of()), newest.getImportance());
        assertTrue(host.getLog().get(0).endsWith("Anna marked a message in Anna as important"),
                host.getLog().get(0));
        ChatMessage older = host.annaMarksAMessage();
        assertTrue(older.getNumber() < newest.getNumber(), "the second is not an older one");
        assertEquals(new ChatImportance(List.of(me), List.of()), older.getImportance());
        assertEquals(unread, anna.getUnreadCount(), "a mark counts as unread");

        host.importantRead(older);
        assertEquals(List.of(), older.getImportance().readBy(), "read at once");
        host.advance(Duration.ofMillis(500));
        assertEquals(List.of(me), older.getImportance().readBy());
        assertEquals(List.of(), newest.getImportance().readBy());
        assertTrue(host.getLog().get(0).endsWith("Lena read the important message in Anna"), host.getLog().get(0));

        model.setOpenRoom(family);
        ChatMessage group = host.annaMarksAMessage();
        assertTrue(family.getMessages().contains(group));
        assertEquals(List.of("lena", "carl", "emil", "frida"), ids(group.getImportance().asked()));
        host.importantRead(group);
        host.importantRead(group);
        host.advance(Duration.ofMillis(500));
        assertEquals(List.of(me), group.getImportance().readBy());
    }

    @Test
    @DisplayName("once all of Anna's loaded messages are important, the next press marks none and says so; a files'"
            + " group is marked once")
    void annaHasNothingLeftToMark() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom school = room(host, "school");
        host.getModel().setOpenRoom(school);
        host.advance(Duration.ofSeconds(1));

        Set<String> groups = new HashSet<>();
        ChatMessage marked = host.annaMarksAMessage();
        while (marked != null) {
            ChatFileGroup group = marked.getFile() == null ? null : marked.getFile().getGroup();
            assertTrue(group == null || groups.add(group.id()), "a group marked twice");
            marked = host.annaMarksAMessage();
        }
        assertEquals(1, groups.size(), "the concert's photos");
        assertTrue(host.getLog().get(0).endsWith("Anna has no other message to mark in School parents"),
                host.getLog().get(0));
    }

    @Test
    @DisplayName("the reader's ring arrives as the reader's ring message and runs; a few seconds later the other"
            + " member answers coming, and the ring runs until the reader ends it")
    void theReadersRingIsAnswered() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom ben = room(host, "ben");
        ChatPerson me = host.getModel().getMe();

        CompletionStage<Void> rang = host.ring(ben);
        assertFalse(rang.toCompletableFuture().isDone(), "the ring is taken at once");
        host.advance(Duration.ofMillis(600));
        assertTrue(rang.toCompletableFuture().isDone());
        ChatMessage ring = ben.getMessages().getLast();
        assertSame(me, ring.getAuthor());
        assertInstanceOf(ChatContent.Ring.class, ring.getContent());
        assertSame(ring, ben.getOutgoingRing());
        assertTrue(host.getLog().get(0).endsWith("Rang Ben"), host.getLog().get(0));
        host.advance(Duration.ofSeconds(2));
        assertEquals(Map.of(), ring.getRingAnswers(), "an answer before a few seconds");
        host.advance(Duration.ofSeconds(1));
        assertEquals(Map.of(ben.getMembers().get(1), ChatRingAnswer.COMING), ring.getRingAnswers());
        assertTrue(host.getLog().get(0).endsWith("Ben is coming to Ben"), host.getLog().get(0));
        host.advance(Duration.ofMinutes(5));
        assertSame(ring, ben.getOutgoingRing(), "the ring ended by itself");

        host.endRing(ben);
        assertNull(ben.getOutgoingRing());
        assertTrue(host.getLog().get(0).endsWith("Ended the ring in Ben"), host.getLog().get(0));
    }

    @Test
    @DisplayName("a ring fails while sending fails, nobody answers in the personal conversation, and deleting the"
            + " running ring ends it")
    void ringsThatFailEndOrStayUnanswered() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatRoom ben = room(host, "ben");
        ChatRoom notes = room(host, "notes");

        host.failSendingProperty().set(true);
        CompletionStage<Void> failed = host.ring(ben);
        host.advance(Duration.ofMillis(600));
        assertTrue(failed.toCompletableFuture().isCompletedExceptionally());
        assertNull(ben.getOutgoingRing());
        host.failSendingProperty().set(false);

        host.ring(notes);
        host.advance(Duration.ofSeconds(10));
        ChatMessage ring = notes.getMessages().getLast();
        assertEquals(Map.of(), ring.getRingAnswers(), "an answer in the personal conversation");
        host.delete(ring);
        assertNull(notes.getOutgoingRing(), "a deleted ring runs");
    }

    @Test
    @DisplayName("Anna rings the open room she is in, else her direct conversation: her ring arrives, rings for the"
            + " reader, counts as unread in a room not open, and the simulated time makes it missed after 30 seconds")
    void annaRings() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        model.setSoundPlayer((sound, volume) -> { });
        ChatRoom anna = room(host, "anna");
        ChatRoom family = room(host, "family");
        model.setOpenRoom(room(host, "release"));
        int unread = anna.getUnreadCount();

        ChatRinging direct = host.annaRings();

        assertSame(anna, direct.getRoom());
        assertEquals(ChatRinging.Kind.INCOMING, direct.getKind());
        assertSame(anna.getMembers().get(1), direct.getCaller());
        assertSame(anna.getMessages().getLast(), direct.getRing());
        assertInstanceOf(ChatContent.Ring.class, direct.getRing().getContent());
        assertEquals(unread + 1, anna.getUnreadCount());
        assertEquals(List.of(direct), model.getRingings());
        assertTrue(host.getLog().get(0).endsWith("Anna rings Anna"), host.getLog().get(0));

        model.setOpenRoom(family);
        ChatRinging group = host.annaRings();
        assertSame(family, group.getRoom());
        assertEquals(0, family.getUnreadCount(), "the open room's ring is unread");
        assertEquals(List.of(direct, group), model.getRingings());

        host.advance(Duration.ofSeconds(29));
        assertFalse(direct.isMissed(), "missed before 30 seconds");
        host.advance(Duration.ofSeconds(1));
        assertTrue(direct.isMissed());
        assertTrue(group.isMissed());
        assertTrue(host.getLog().get(0).endsWith("Nobody answered Anna's ring in Family"), host.getLog().get(0));
    }

    @Test
    @DisplayName("the reader's answers reach the ring and take the ringing out: coming and not now under the reader,"
            + " a missed one dropped; an answered ring does not turn missed")
    void theReaderAnswers() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        model.setSoundPlayer((sound, volume) -> { });
        ChatPerson me = model.getMe();
        model.setOpenRoom(room(host, "release"));
        ChatRinging first = host.annaRings();
        ChatRinging second = host.annaRings();
        ChatRinging third = host.annaRings();

        host.answerRing(first, ChatRingAnswer.COMING);
        assertEquals(Map.of(me, ChatRingAnswer.COMING), first.getRing().getRingAnswers());
        assertTrue(host.getLog().get(0).endsWith("Lena is coming to Anna's ring in Anna"), host.getLog().get(0));
        host.answerRing(second, ChatRingAnswer.NOT_NOW);
        assertEquals(Map.of(me, ChatRingAnswer.NOT_NOW), second.getRing().getRingAnswers());
        assertTrue(host.getLog().get(0).endsWith("Lena: not now to Anna's ring in Anna"), host.getLog().get(0));
        assertEquals(List.of(third), model.getRingings());

        host.advance(Duration.ofSeconds(30));
        assertFalse(first.isMissed(), "an answered ring turned missed");
        assertTrue(third.isMissed());
        host.answerRing(third, null);
        assertEquals(List.of(), model.getRingings());
        assertEquals(Map.of(), third.getRing().getRingAnswers());
        assertTrue(host.getLog().get(0).endsWith("Dropped Anna's missed ring in Anna"), host.getLog().get(0));
    }

    @Test
    @DisplayName("Anna's ring rings the shipped ring tone until it is missed, and the switch that mutes ringing"
            + " silences it, which the host stores")
    void theRingTone() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        List<String> calls = new ArrayList<>();
        model.setSoundPlayer(new ChatSoundPlayer() {
            @Override
            public void play(ChatSound sound, double volume) {
                calls.add("play " + sound.id());
            }

            @Override
            public void repeat(ChatSound sound, double volume, Duration pause) {
                calls.add("repeat " + sound.id() + " at " + volume);
            }

            @Override
            public void stopRepeating() {
                calls.add("stop");
            }
        });
        model.setOpenRoom(room(host, "release"));

        host.annaRings();
        assertEquals(List.of("repeat ring at 0.5"), calls);

        model.setRingMuted(true);
        assertEquals(List.of("repeat ring at 0.5", "stop"), calls);
        assertTrue(host.getLog().get(0).endsWith("Stored the switch of ringing: muted"), host.getLog().get(0));
        model.setRingMuted(false);
        assertTrue(host.getLog().get(0).endsWith("Stored the switch of ringing: on"), host.getLog().get(0));

        host.advance(Duration.ofSeconds(30));
        assertEquals(List.of("repeat ring at 0.5", "stop", "repeat ring at 0.5", "stop"), calls);
    }

    @Test
    @DisplayName("the switch of the storage makes it unknown and known again; the host logs what it stores: the "
            + "layout, a room's save setting")
    void storageAndWhatTheHostStores() {
        ChatShowcaseViewModel host = new ChatShowcaseViewModel(START);
        ChatModel model = host.getModel();
        assertTrue(host.storageKnownProperty().get());

        host.storageKnownProperty().set(false);
        assertTrue(model.getStorageUsed() < 0 && model.getStorageLimit() < 0, "unknown");
        host.storageKnownProperty().set(true);
        assertEquals(9_800_000_000L, model.getStorageUsed());
        assertEquals(50_000_000_000L, model.getStorageLimit());

        model.setLayout(ChatLayout.EMPTY);
        assertTrue(host.getLog().get(0).endsWith("Stored the layout of the folders"), host.getLog().get(0));
        ChatRoom family = room(host, "family");
        family.setSaveMode(ChatSaveMode.FOLDER);
        assertTrue(host.getLog().get(0).endsWith("Stored the save setting of Family: into a folder"),
                host.getLog().get(0));
        family.setSaveFolder(Path.of("/home/lena/Family"));
        assertTrue(host.getLog().get(0).endsWith("Stored the save folder of Family: /home/lena/Family"),
                host.getLog().get(0));
    }

    // --- Helpers -------------------------------------------------------------------------------------

    /** A file of a size on disk, without writing its bytes. */
    private static Path sized(Path file, long size) throws IOException {
        try (RandomAccessFile bytes = new RandomAccessFile(file.toFile(), "rw")) {
            bytes.setLength(size);
        }
        return file;
    }

    private static List<String> ids(List<ChatPerson> persons) {
        List<String> ids = new ArrayList<>();
        for (ChatPerson person : persons) {
            ids.add(person.getId());
        }
        return ids;
    }

    private static long count(ChatModel model, ChatRoomKind kind) {
        return model.getRooms().stream().filter(room -> room.getKind() == kind).count();
    }

    private static boolean hasNestedFolder(List<ChatLayout.Entry> entries) {
        for (ChatLayout.Entry entry : entries) {
            if (entry instanceof ChatLayout.Folder folder
                    && folder.entries().stream().anyMatch(inner -> inner instanceof ChatLayout.Folder)) {
                return true;
            }
        }
        return false;
    }

    private static List<ChatMessage> allLoadedMessages(ChatModel model) {
        List<ChatMessage> all = new ArrayList<>();
        for (ChatRoom room : model.getRooms()) {
            all.addAll(room.getMessages());
        }
        return all;
    }

    /** The room with older messages than it has loaded. */
    private static ChatRoom longRoom(ChatShowcaseViewModel host) {
        for (ChatRoom room : host.getModel().getRooms()) {
            if (room.hasOlder()) {
                return room;
            }
        }
        throw new AssertionError("no room with older messages");
    }

    /** The room's loaded messages whose files belong to a group, in the room's order. */
    private static List<ChatMessage> grouped(ChatRoom room) {
        return room.getMessages().stream()
                .filter(message -> message.getFile() != null && message.getFile().getGroup() != null)
                .toList();
    }

    /** The room of an id. */
    private static ChatRoom room(ChatShowcaseViewModel host, String id) {
        for (ChatRoom room : host.getModel().getRooms()) {
            if (room.getId().equals(id)) {
                return room;
            }
        }
        throw new AssertionError("no room " + id);
    }

    private static void assertSent(ChatRoom room, String text) {
        ChatMessage last = room.getMessages().get(room.getMessages().size() - 1);
        assertEquals(new ChatContent.Text(text), last.getContent());
        assertFalse(last.getDeletedAt() != null);
    }
}
