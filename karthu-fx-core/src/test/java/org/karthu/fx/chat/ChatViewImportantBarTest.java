package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.click;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewDeletingTest.mouseClick;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFilesTabTest.tab;
import static org.karthu.fx.chat.ChatViewImportanceTest.asking;
import static org.karthu.fx.chat.ChatViewImportanceTest.contrast;

/**
 * The bar above the input for the important messages the reader was asked to read and did not, through the chat view's
 * public interface, driven by a small test host in a themed scene that is laid out between the steps: which message it
 * shows and how, the jump to it, and <i>Mark as read</i>, which jumps too and hands the message to
 * {@code onImportantRead}. The view never writes an importance: the tests record the handler's calls and set it as an
 * application does. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewImportantBarTest {

    private static final PseudoClass FLASH = PseudoClass.getPseudoClass("flash");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // A test shows a window and hides it: the toolkit stays for the tests after it.
        Platform.setImplicitExit(false);
    }

    // --- What the bar shows ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the bar shows the author, the time and the beginning of a message that asked the reader and that she"
            + " did not read, follows its change at once, and goes when the application gives it as read")
    void showsWhatTheReaderHasToRead() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage train = host.write(room, host.anna, "The train leaves at **nine**.\n\nBe there early.",
                today(14, 3));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        assertNull(bar(view), "a bar without an important message");

        train.setImportance(asking(host.me, host.ben).readBy());
        relayOut(view);
        assertEquals("Anna", label(view, ".chat-important-bar-author"));
        assertEquals("14:03", label(view, ".chat-important-bar-time"));
        assertEquals("The train leaves at nine. Be there early.", label(view, ".chat-important-bar-text"));
        assertNull(shownNode(bar(view), ".chat-important-bar-count"), "a count for one message");
        assertEquals("Mark as read", read(view).getText());

        train.setContent(ChatTestHost.text("The train leaves at ten."));
        host.anna.setDisplayName("Anna Meier");
        relayOut(view);
        assertEquals("Anna Meier", label(view, ".chat-important-bar-author"));
        assertEquals("The train leaves at ten.", label(view, ".chat-important-bar-text"));

        train.setImportance(asking(host.me, host.ben).readBy(host.ben));
        relayOut(view);
        assertEquals("The train leaves at ten.", label(view, ".chat-important-bar-text"), "Ben read it, not the reader");
        train.setImportance(asking(host.me, host.ben).readBy(host.ben, host.me));
        relayOut(view);
        assertNull(bar(view), "the bar stays once the reader read the message");
    }

    @Test
    @DisplayName("no bar shows for the reader's own message, a deleted or an unreadable one, one that asked others"
            + " only, nor in the personal conversation or without an open room; a deletion takes the bar away at once")
    void showsNoOther() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage own = host.write(room, host.me, "Lena's");
        ChatMessage others = host.write(room, host.anna, "For Ben");
        ChatMessage unreadable = host.write(room, host.anna, null);
        ChatMessage deleted = host.write(room, host.anna, "Gone soon");
        ChatRoom notes = host.personal();
        ChatMessage note = host.write(notes, host.anna, "A note");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));

        own.setImportance(asking(host.me, host.anna).readBy());
        others.setImportance(asking(host.ben).readBy());
        unreadable.setReadable(false);
        unreadable.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertNull(bar(view), "a bar for a message that does not wait for the reader");

        deleted.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("Gone soon", label(view, ".chat-important-bar-text"));
        deleted.setDeletedAt(today(15, 0));
        relayOut(view);
        assertNull(bar(view), "a bar for a deleted message");

        note.setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(notes);
        relayOut(view);
        assertNull(bar(view), "a bar in the personal conversation");
        host.model.setOpenRoom(null);
        relayOut(view);
        assertNull(bar(view), "a bar without a room");
    }

    @Test
    @DisplayName("the oldest by its place in the conversation comes first, whenever it was marked, with 1 of 3 while"
            + " there are more; the next follows as the application gives the first as read, and an older one that"
            + " loads later stands before it")
    void oldestFirst() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage first = host.write(room, host.anna, "First");
        ChatMessage second = host.write(room, host.ben, "Second");
        ChatMessage third = host.write(room, host.anna, "Third");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));

        third.setImportance(asking(host.me, host.ben).readBy());
        first.setImportance(asking(host.me, host.ben).readBy());
        second.setImportance(asking(host.me, host.anna).readBy());
        relayOut(view);
        assertEquals("First", label(view, ".chat-important-bar-text"));
        assertEquals("1 of 3", label(view, ".chat-important-bar-count"));

        first.setImportance(asking(host.me, host.ben).readBy(host.me));
        relayOut(view);
        assertEquals("Second", label(view, ".chat-important-bar-text"));
        assertEquals("Ben", label(view, ".chat-important-bar-author"));
        assertEquals("1 of 2", label(view, ".chat-important-bar-count"));

        ChatMessage older = ChatTestHost.olderPage(room, List.of(host.anna), List.of("Older")).getFirst();
        older.setImportance(asking(host.me).readBy());
        room.getMessages().addFirst(older);
        relayOut(view);
        assertEquals("Older", label(view, ".chat-important-bar-text"));
        assertEquals("1 of 3", label(view, ".chat-important-bar-count"));

        room.getMessages().remove(older);
        room.getMessages().remove(second);
        relayOut(view);
        assertEquals("Third", label(view, ".chat-important-bar-text"), "messages that left the room stay in the bar");
        assertNull(shownNode(bar(view), ".chat-important-bar-count"), "a count for the last one");
        older.setImportance(asking(host.me, host.ben).readBy());
        third.setImportance(null);
        relayOut(view);
        assertNull(bar(view), "the bar stays once the last mark is taken back");
    }

    @Test
    @DisplayName("an important message stays in the bar while the application sorts the room's messages and while the"
            + " room holds it twice for a moment; it goes with its last place in the room")
    void staysWhileTheMessagesAreSorted() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage first = host.write(room, host.anna, "First");
        ChatMessage second = host.write(room, host.ben, "Second");
        ChatMessage third = host.write(room, host.anna, "Third");
        first.setImportance(asking(host.me).readBy());
        third.setImportance(asking(host.me).readBy());
        room.getMessages().setAll(third, second, first);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));

        room.getMessages().sort(Comparator.comparingLong(ChatMessage::getNumber));
        relayOut(view);
        assertEquals("First", label(view, ".chat-important-bar-text"), "the sorting lost a message");
        assertEquals("1 of 2", label(view, ".chat-important-bar-count"), "the sorting lost a message");

        room.getMessages().add(first);
        room.getMessages().removeLast();
        relayOut(view);
        assertEquals("First", label(view, ".chat-important-bar-text"), "the message is in the room once more");
        first.setImportance(null);
        first.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("1 of 2", label(view, ".chat-important-bar-count"));

        room.getMessages().remove(first);
        relayOut(view);
        assertEquals("Third", label(view, ".chat-important-bar-text"), "a message that left the room stays");
        first.setImportance(asking(host.me, host.ben).readBy());
        room.getMessages().clear();
        relayOut(view);
        assertNull(bar(view), "the bar of an empty room");
    }

    @Test
    @DisplayName("a group of which files were deleted or are not there yet reads as on its card, 2 of 3 files, and"
            + " stands where its card does, at its earliest message, whichever of its messages is important")
    void readsAsTheGroupsCard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup photos = new ChatFileGroup("photos", 3);
        ChatMessage first = host.share(room, host.anna, "a.jpg", today(10, 0), photos);
        ChatMessage between = host.write(room, host.ben, "Nice!");
        ChatMessage second = host.share(room, host.anna, "b.jpg", today(10, 5), photos);
        second.setImportance(asking(host.me).readBy());
        between.setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        assertNotNull(group(view, "2 of 3 files"));
        assertEquals("2 of 3 files", label(view, ".chat-important-bar-text"));
        assertEquals("1 of 2", label(view, ".chat-important-bar-count"));

        ChatMessage third = host.share(room, host.anna, "c.jpg", today(10, 6), photos);
        relayOut(view);
        assertEquals("3 files", label(view, ".chat-important-bar-text"), "the last file is there");

        first.setDeletedAt(today(11, 0));
        relayOut(view);
        assertNotNull(group(view, "2 of 3 files"));
        assertEquals("2 of 3 files", label(view, ".chat-important-bar-text"), "a deleted file counts");
        room.getMessages().sort(Comparator.comparingLong(ChatMessage::getNumber).reversed());
        room.getMessages().sort(Comparator.comparingLong(ChatMessage::getNumber));
        relayOut(view);
        assertEquals("2 of 3 files", label(view, ".chat-important-bar-text"), "the sorting lost a file");

        room.getMessages().remove(first);
        relayOut(view);
        assertEquals("Nice!", label(view, ".chat-important-bar-text"), "the group's card stands below the text");
        between.setImportance(null);
        third.setDeletedAt(today(11, 0));
        relayOut(view);
        assertNotNull(group(view, "1 of 3 files"));
        assertEquals("1 of 3 files", label(view, ".chat-important-bar-text"));
    }

    @Test
    @DisplayName("a message whose plain text is empty shows the alternative text of its image, without one the first"
            + " line of what was written")
    void withoutAPlainText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage image = host.write(room, host.anna, "![The harbour at **noon**](harbour.png)", today(14, 3));
        image.setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        assertEquals("The harbour at noon", label(view, ".chat-important-bar-text"));
        assertEquals("Important message from Anna at 14:03: The harbour at noon",
                shownNode(bar(view), ".chat-important-bar-message").getAccessibleText());

        image.setContent(ChatTestHost.text("\n![](harbour.png)\n\n![](bridge.png)"));
        relayOut(view);
        assertEquals("![](harbour.png)", label(view, ".chat-important-bar-text"));
        image.setContent(ChatTestHost.text("  "));
        relayOut(view);
        assertEquals("", label(view, ".chat-important-bar-text"));
    }

    @Test
    @DisplayName("once nothing waits for the reader, the bar holds nothing of the message it showed")
    void holdsNothingOnceRead() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "The train leaves at nine.").setImportance(asking(host.me).readBy());
        host.write(room, host.anna, "Be early.").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        assertEquals("Anna", label(view, ".chat-important-bar-author"));

        host.model.setOpenRoom(host.direct(host.ben));
        relayOut(view);
        for (String part : List.of("author", "time", "text", "count")) {
            String text = ((Label) view.lookup(".chat-important-bar-" + part)).getText();
            assertTrue(text == null || text.isEmpty(), () -> part + " still says " + text);
        }
        assertNull(view.lookup(".chat-important-bar-message").getAccessibleText());
        assertNull(view.lookup(".chat-important-bar-read").getAccessibleText());
    }

    @Test
    @DisplayName("a file shows its name, a group of files its summary once however many of its messages are important, a"
            + " secret its label or Secret, never its value")
    void textByKind() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage file = host.share(room, ChatTestHost.file("Plan **A**.pdf", 4_200_000, "application/pdf", host.anna));
        ChatFileGroup photos = new ChatFileGroup("photos", 3);
        List<ChatMessage> grouped = List.of(host.share(room, host.anna, "a.jpg", today(10, 0), photos),
                host.share(room, host.anna, "b.jpg", today(10, 0), photos),
                host.share(room, host.anna, "c.jpg", today(10, 0), photos));
        ChatMessage labelled = host.secret(room, host.anna, "WLAN Zuhause", "correct horse");
        ChatMessage unlabelled = host.secret(room, host.anna, null, "battery staple");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));

        file.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("Plan **A**.pdf", label(view, ".chat-important-bar-text"));
        file.setImportance(null);
        grouped.forEach(message -> message.setImportance(asking(host.me).readBy()));
        relayOut(view);
        assertEquals("3 files", label(view, ".chat-important-bar-text"));
        assertNull(shownNode(bar(view), ".chat-important-bar-count"), "a group counts once per message");
        grouped.getFirst().setDeletedAt(today(11, 0));
        relayOut(view);
        assertEquals("2 of 3 files", label(view, ".chat-important-bar-text"), "the group goes with its first message");
        grouped.forEach(message -> message.setImportance(null));
        labelled.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("WLAN Zuhause", label(view, ".chat-important-bar-text"));
        assertFalse(texts(view).contains("correct horse"), "the bar shows a secret's value: " + texts(view));
        labelled.setImportance(null);
        unlabelled.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("Secret", label(view, ".chat-important-bar-text"));
        assertFalse(texts(view).contains("battery"), "the bar shows a secret's value: " + texts(view));
    }

    // --- The jump and Mark as read -----------------------------------------------------------------------------------

    @Test
    @DisplayName("a click on the text, or Enter on it, brings the message into view and lets its bubble flash, and calls"
            + " nothing")
    void jumps() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage train = writeMany(host, room, 40).get(15);
        train.setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = laidOut(readingView(host, calls));
        TestClock clock = TestClock.on(view);
        settle(view);

        click(shownNode(bar(view), ".chat-important-bar-text"));
        settle(view);
        assertFlashesInTheMiddle(view, "Message 15");
        clock.advanceSeconds(2);
        scrollToTheEnd(view);

        Node message = shownNode(bar(view), ".chat-important-bar-message");
        message.requestFocus();
        press(message, KeyCode.ENTER);
        settle(view);
        assertFlashesInTheMiddle(view, "Message 15");
        assertEquals(List.of(), calls);
        assertEquals("Message 15", label(view, ".chat-important-bar-text"), "the jump took the message off the bar");
    }

    @Test
    @DisplayName("Mark as read jumps to the message and hands it over once, also by a double click while the"
            + " application gives it as read at once and the next message takes its place; the view changes nothing by"
            + " itself")
    void markAsRead() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        List<ChatMessage> written = writeMany(host, room, 40);
        ChatMessage first = written.get(5);
        ChatMessage second = written.get(20);
        first.setImportance(asking(host.me).readBy());
        second.setImportance(asking(host.me).readBy());
        List<String> calls = new ArrayList<>();
        ChatView view = laidOut(readingView(host, calls));
        TestClock clock = TestClock.on(view);
        host.model.setOpenRoom(room);
        settle(view);
        clock.advanceSeconds(0.5);

        mouseClick(read(view), false);
        mouseClick(read(view), false);
        settle(view);
        assertEquals(List.of("read " + first.getNumber()), calls);
        assertFlashesInTheMiddle(view, "Message 5");
        assertEquals(List.of(), first.getImportance().readBy(), "the view wrote the importance");
        assertEquals("Message 5", label(view, ".chat-important-bar-text"), "the row changed before the application");

        view.setOnImportantRead(message -> {
            calls.add("read " + message.getNumber());
            message.setImportance(asking(host.me).readBy(host.me));
        });
        clock.advanceSeconds(0.5);
        mouseClick(read(view), false);
        relayOut(view);
        assertEquals("Message 20", label(view, ".chat-important-bar-text"));
        mouseClick(read(view), false);
        assertEquals(List.of("read " + first.getNumber(), "read " + first.getNumber()), calls,
                "the double click gave the next message as read");

        clock.advanceSeconds(0.5);
        mouseClick(read(view), false);
        settle(view);
        assertEquals("read " + second.getNumber(), calls.getLast());
        assertNull(bar(view), "the bar stays with nothing left to read");
        assertFlashes(view, "Message 20");
    }

    @Test
    @DisplayName("a press of Mark as read counts once the bar showed its message for half a second: not on one that"
            + " slid under the pointer a moment ago, in a room just opened or back from the tab Files")
    void aPressThatComesTooSoon() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatMessage train = host.write(family, host.anna, "The train");
        train.setImportance(asking(host.me).readBy());
        ChatRoom anna = host.direct(host.anna);
        ChatMessage direct = host.write(anna, host.anna, "For Lena");
        direct.setImportance(asking(host.me).readBy());
        List<String> calls = new ArrayList<>();
        ChatView view = laidOut(readingView(host, calls));
        TestClock clock = TestClock.on(view);
        host.model.setOpenRoom(family);
        settle(view);

        mouseClick(read(view), false);
        clock.advanceSeconds(0.4);
        mouseClick(read(view), false);
        assertEquals(List.of(), calls, "a press in a room just opened");
        assertNull(view.flashingProperty().get(), "a press that does not count jumps");

        ChatMessage older = ChatTestHost.olderPage(family, List.of(host.ben), List.of("Older")).getFirst();
        older.setImportance(asking(host.me).readBy());
        family.getMessages().addFirst(older);
        settle(view);
        clock.advanceSeconds(0.4);
        mouseClick(read(view), false);
        assertEquals(List.of(), calls, "a press on a message that came under the pointer a moment ago");
        clock.advanceSeconds(0.1);
        mouseClick(read(view), false);
        assertEquals(List.of("read " + older.getNumber()), calls);

        host.model.setOpenRoom(anna);
        settle(view);
        clock.advanceSeconds(0.4);
        mouseClick(read(view), false);
        assertEquals(1, calls.size(), "a press in a room just switched to");
        clock.advanceSeconds(0.1);
        mouseClick(read(view), false);
        assertEquals("read " + direct.getNumber(), calls.getLast());

        clock.advanceSeconds(3);
        tab(view, "Files").fire();
        settle(view);
        tab(view, "Chat").fire();
        settle(view);
        mouseClick(read(view), false);
        assertEquals(2, calls.size(), "a press on the tab just shown again");
        clock.advanceSeconds(0.5);
        mouseClick(read(view), false);
        assertEquals(3, calls.size());
    }

    @Test
    @DisplayName("without the handler the button is gone and the text still jumps")
    void withoutTheHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        writeMany(host, room, 40).get(15).setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        settle(view);

        assertNull(shownNode(bar(view), ".chat-important-bar-read"), "a button without the handler");
        click(shownNode(bar(view), ".chat-important-bar-text"));
        settle(view);
        assertFlashesInTheMiddle(view, "Message 15");

        view.setOnImportantRead(message -> { });
        relayOut(view);
        assertEquals("Mark as read", read(view).getText());
    }

    // --- Where the bar stands ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("while the reader may not send, without the connection or in a room with a notice in the input's place,"
            + " the bar stands, its button is disabled and the text still jumps")
    void whileTheReaderMayNotSend() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        writeMany(host, room, 40).get(15).setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = laidOut(readingView(host, calls));
        TestClock clock = TestClock.on(view);
        settle(view);
        assertFalse(read(view).isDisabled());

        host.model.setConnection(ChatConnection.notConnected());
        settle(view);
        assertTrue(read(view).isDisabled(), "Mark as read without the connection");
        click(shownNode(bar(view), ".chat-important-bar-text"));
        settle(view);
        assertFlashesInTheMiddle(view, "Message 15");

        host.model.setConnection(ChatConnection.connected());
        clock.advanceSeconds(2);
        room.setNotice(new ChatNotice("You left this room."));
        settle(view);
        assertNull(shownNode(view, ".chat-input"), "the input shows beside the notice");
        assertTrue(read(view).isDisabled(), "Mark as read in a room the reader may not write in");
        scrollToTheEnd(view);
        click(shownNode(bar(view), ".chat-important-bar-text"));
        settle(view);
        assertFlashesInTheMiddle(view, "Message 15");
        assertEquals(List.of(), calls);

        room.setNotice(null);
        settle(view);
        assertFalse(read(view).isDisabled());
    }

    @Test
    @DisplayName("the bar belongs to the open room's conversation: not on the tab Files, and another room shows its own"
            + " or none")
    void belongsToTheConversation() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.write(family, host.anna, "For the family").setImportance(asking(host.me).readBy());
        ChatRoom anna = host.direct(host.anna);
        ChatMessage direct = host.write(anna, host.anna, "For Lena");
        host.model.setOpenRoom(family);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        assertEquals("For the family", label(view, ".chat-important-bar-text"));

        tab(view, "Files").fire();
        relayOut(view);
        assertNull(bar(view), "the bar on the tab Files");
        tab(view, "Chat").fire();
        relayOut(view);
        assertEquals("For the family", label(view, ".chat-important-bar-text"));

        host.model.setOpenRoom(anna);
        relayOut(view);
        assertNull(bar(view), "another room's message");
        direct.setImportance(asking(host.me).readBy());
        relayOut(view);
        assertEquals("For Lena", label(view, ".chat-important-bar-text"));
    }

    @Test
    @DisplayName("in a shown window the bar stands between the messages and the input, above the reply bar, on one row"
            + " across the view, with the button and the count whole also in a narrow one")
    void betweenTheMessagesAndTheInput() {
        ChatTestHost host = new ChatTestHost();
        host.anna.setDisplayName("Anna Katharina von und zu Hohenstein-Waldburg");
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage plan = host.write(room, host.anna, "The plan for the whole week. ".repeat(20));
        plan.setImportance(asking(host.me).readBy());
        host.write(room, host.ben, "And mine").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        view.setOnReply(reply -> null);
        view.reply(plan);
        Stage window = new Stage(StageStyle.UNDECORATED);
        window.setScene(view.getScene());
        window.show();
        try {
            settle(view);
            double height = bar(view).getHeight();
            for (double width : new double[] {900, 420}) {
                resize(window, view, width);
                Bounds bar = sceneBounds(bar(view));
                assertEquals(sceneBounds(view.lookup(".chat-messages")).getMaxY(), bar.getMinY(), 1,
                        width + ": not below the messages");
                assertEquals(sceneBounds(shownNode(view, ".chat-reply-bar")).getMinY(), bar.getMaxY(), 1,
                        width + ": not above the reply bar");
                assertEquals(view.getWidth(), bar.getWidth(), 1, width + ": not across the view");
                assertEquals(height, bar.getHeight(), 0.5, width + ": not on one row");
                Button read = read(view);
                assertEquals("Mark as read", ((Text) read.lookup(".text")).getText(), width + ": the button is cut");
                assertTrue(sceneBounds(read).getMaxX() <= bar.getMaxX(), width + ": the button outside the bar");
                assertEquals("1 of 2", ((Text) shownNode(bar(view), ".chat-important-bar-count").lookup(".text"))
                        .getText(), width + ": the count is cut");
            }
        } finally {
            window.hide();
        }
    }

    @Test
    @DisplayName("in a narrow window the message's text gives way first, down to nothing, then its author to a few"
            + " letters with an ellipsis, then a long button; the time of another day and the count stay whole")
    void narrow() {
        ChatTestHost host = new ChatTestHost();
        host.anna.setDisplayName("Anna Katharina Hohenstein");
        host.model.getTexts().setMarkImportantReadText("Als gelesen markieren");
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "The plan for the whole week. ".repeat(20), ChatTestHost.at(2026, 11, 28, 10, 45))
                .setImportance(asking(host.me).readBy());
        host.write(room, host.ben, "And mine").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        String when = label(view, ".chat-important-bar-time");
        assertTrue(when.length() > "10:45".length(), "the time of another day without its day: " + when);
        Stage window = new Stage(StageStyle.UNDECORATED);
        window.setScene(view.getScene());
        window.show();
        try {
            settle(view);
            double height = bar(view).getHeight();
            for (double width = 900; width >= 420; width -= 20) {
                resize(window, view, width);
                Region bar = bar(view);
                String at = width + ": ";
                assertEquals(height, bar.getHeight(), 0.5, at + "not on one row");
                assertEquals(view.getScene().getWidth(), view.getWidth(), 0.5, at + "the bar makes the view wider");
                Bounds author = sceneBounds(shownNode(bar, ".chat-important-bar-author"));
                Bounds time = sceneBounds(shownNode(bar, ".chat-important-bar-time"));
                Bounds count = sceneBounds(shownNode(bar, ".chat-important-bar-count"));
                Bounds read = sceneBounds(read(view));
                assertEquals(when, drawn(view, ".chat-important-bar-time"), at + "the time is cut");
                assertEquals("1 of 2", drawn(view, ".chat-important-bar-count"), at + "the count is cut");
                assertTrue(author.getWidth() >= 47.5, at + "the author is " + author.getWidth() + " wide");
                Node text = shownNode(bar, ".chat-important-bar-text");
                if (!drawn(view, ".chat-important-bar-author").equals("Anna Katharina Hohenstein")) {
                    assertTrue(drawn(view, ".chat-important-bar-author").matches("A.*(\\.\\.\\.|…)"),
                            at + "the author says " + drawn(view, ".chat-important-bar-author"));
                    assertNull(text, at + "the author is cut before the text");
                }
                if (!drawn(view, ".chat-important-bar-read").equals("Als gelesen markieren")) {
                    assertEquals(48, author.getWidth(), 1, at + "the button is cut before the author");
                }
                assertTrue(author.getMaxX() <= time.getMinX(), at + "the author runs into the time");
                assertTrue(time.getMaxX() <= count.getMinX(), at + "the time runs into the count");
                assertTrue(text == null || sceneBounds(text).getMaxX() <= count.getMinX(),
                        at + "the text runs into the count");
                assertTrue(count.getMaxX() <= read.getMinX(), at + "the count runs into the button");
                assertTrue(read.getMaxX() <= sceneBounds(bar).getMaxX(), at + "the button outside the bar");
                if (width == 900) {
                    assertTrue(sceneBounds(text).getWidth() > 80, at + "no room for the text");
                    assertEquals("Anna Katharina Hohenstein", drawn(view, ".chat-important-bar-author"));
                }
            }
            assertNull(shownNode(bar(view), ".chat-important-bar-text"), "the test is not narrow enough");
            assertTrue(sceneBounds(read(view)).getWidth() > 100, "no room for the button");
        } finally {
            window.hide();
        }
    }

    // --- The keyboard, a screen reader and the theme -----------------------------------------------------------------

    @Test
    @DisplayName("the text and the button take the focus with Tab; a screen reader hears the message's first line at the"
            + " text, and at the button whose message it marks; the texts are the chat's")
    void keyboardAndScreenReader() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "The train leaves at **nine**.\n\nBe there early.", today(14, 3))
                .setImportance(asking(host.me).readBy());
        host.write(room, host.anna, "Be early.").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        Node message = shownNode(bar(view), ".chat-important-bar-message");

        message.requestFocus();
        press(message, KeyCode.TAB);
        assertSame(read(view), view.getScene().getFocusOwner(), "Tab does not go on to the button");
        assertEquals("Important message from Anna at 14:03: The train leaves at nine.", message.getAccessibleText());
        assertEquals("Mark as read, Anna", read(view).getAccessibleText());

        ChatTexts texts = host.model.getTexts();
        texts.setMarkImportantReadText("Gelesen");
        texts.setImportantCountText("{0} von {1}");
        texts.setImportantBarAccessibleText("Wichtig, {0}, {1}: {2}");
        relayOut(view);
        assertEquals("Gelesen", read(view).getText());
        assertEquals("1 von 2", label(view, ".chat-important-bar-count"));
        assertEquals("Wichtig, Anna, 14:03: The train leaves at nine.", message.getAccessibleText());
        assertEquals("Gelesen, Anna", read(view).getAccessibleText());
    }

    @Test
    @DisplayName("every text of the bar stands out from it by at least 4.5 to 1, in Dark and in Light")
    void readsInEveryTheme() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "The train leaves at nine.").setImportance(asking(host.me).readBy());
        host.write(room, host.anna, "Be early.").setImportance(asking(host.me).readBy());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(readingView(host, new ArrayList<>()));
        Appearance before = ThemeManager.getAppearance();
        try {
            for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
                ThemeManager.setAppearance(appearance);
                relayOut(view);
                Bounds bar = sceneBounds(bar(view));
                Color paper = view.getScene().snapshot(null).getPixelReader()
                        .getColor((int) bar.getMinX() + 8, (int) bar.getMinY() + 4);
                for (String part : List.of("author", "time", "text", "count")) {
                    Color ink = (Color) ((Text) shownNode(bar(view), ".chat-important-bar-" + part).lookup(".text"))
                            .getFill();
                    assertTrue(contrast(ink, paper) >= 4.5,
                            () -> appearance + ", " + part + ": " + contrast(ink, paper) + " of " + ink + " on " + paper);
                }
            }
        } finally {
            ThemeManager.setAppearance(before);
        }
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A view whose handler of <i>Mark as read</i> records each call with the message's number. */
    private static ChatView readingView(ChatTestHost host, List<String> calls) {
        ChatView view = host.view();
        view.setOnImportantRead(message -> calls.add("read " + message.getNumber()));
        return view;
    }

    private static List<ChatMessage> writeMany(ChatTestHost host, ChatRoom room, int count) {
        List<ChatMessage> written = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            written.add(host.write(room, i % 2 == 0 ? host.ben : host.anna, "Message " + i));
        }
        return written;
    }

    /** The bar of the important messages while it shows, else null. */
    private static Region bar(ChatView view) {
        return (Region) shownNode(view, ".chat-important-bar");
    }

    /** The button <i>Mark as read</i> of the bar. */
    private static Button read(ChatView view) {
        return (Button) shownNode(bar(view), ".chat-important-bar-read");
    }

    /** The whole text of a label of the bar. */
    private static String label(ChatView view, String selector) {
        return ((Label) shownNode(bar(view), selector)).getText();
    }

    /** Gives a window without a frame a width, and waits for the view to have it: the platform sets it in its time. */
    private static void resize(Stage window, ChatView view, double width) {
        window.setWidth(width);
        for (int turn = 0; turn < 200 && Math.abs(view.getScene().getWidth() - width) > 0.5; turn++) {
            settle(view);
        }
        settle(view);
        assertEquals(width, view.getScene().getWidth(), 0.5, "the window did not get its width");
    }

    /** What a label of the bar draws, cut off with an ellipsis where it has no room. */
    private static String drawn(ChatView view, String selector) {
        return ((Text) shownNode(bar(view), selector).lookup(".text")).getText();
    }

    /** Every text the bar draws, joined. */
    private static String texts(ChatView view) {
        return bar(view).lookupAll(".text").stream().map(text -> ((Text) text).getText())
                .collect(Collectors.joining(" "));
    }

    /** Scrolls the conversation to its newest message, away from one further up. */
    private static void scrollToTheEnd(ChatView view) {
        ChatTestHost.wheel(view.lookup(".chat-messages .virtual-flow"), -5000);
        settle(view);
        assertFalse(ChatTestHost.cardTexts(view).contains("Message 15"), "the message is still in view");
    }

    /** The card of a text stands in the middle of the list and its bubble flashes. */
    private static void assertFlashesInTheMiddle(ChatView view, String text) {
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        assertEquals(list.getCenterY(), sceneBounds(card(view, text)).getCenterY(), 1, text + " not in the middle");
        assertFlashes(view, text);
    }

    /** The card of a text is wholly in view and its bubble flashes. */
    private static void assertFlashes(ChatView view, String text) {
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        Bounds card = sceneBounds(card(view, text));
        assertTrue(list.getMinY() <= card.getMinY() && card.getMaxY() <= list.getMaxY(), text + " not in view");
        assertTrue(card(view, text).lookup(".chat-bubble").getPseudoClassStates().contains(FLASH), text + ": no flash");
    }

    private static void press(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }
}
