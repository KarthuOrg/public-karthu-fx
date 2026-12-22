package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewInputTest.codeMode;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.pressShifted;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewPasteTest.copiedFiles;
import static org.karthu.fx.chat.ChatViewPasteTest.shortcut;
import static org.karthu.fx.chat.ChatViewSecretInputTest.labelField;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;
import static org.karthu.fx.chat.ChatViewSecretInputTest.valueField;

/**
 * The reader's typing as the chat view reports it to {@code onTyping}, through its public interface, driven by a small
 * test host in a themed scene that is never shown and by the test clock: the start at the reader's first change of the
 * open room's text, the keepalive every 3 seconds while the reader goes on, the stop when the reader makes the text
 * blank, opens another room, pauses for 5 seconds or switches <i>Show me online</i> off, and what never counts. The
 * tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewTypingInputTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the reader's first key in the open room calls onTyping with the room and true; the next keys call"
            + " nothing more")
    void startsAtTheFirstKey() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);

        type(chat.view(), "H");

        assertEquals(List.of(typing(family)), chat.typings().calls());

        type(chat.view(), "i");

        assertEquals(List.of(typing(family)), chat.typings().calls());
    }

    @Test
    @DisplayName("without onTyping the view calls nothing; a handler set while the reader writes hears true at the"
            + " reader's next change")
    void aHandlerSetLaterHearsTheNextChange() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        chat.view().setOnTyping(null);

        type(chat.view(), "Who");
        chat.clock().advanceSeconds(1);
        Typings typings = new Typings(chat.view());
        type(chat.view(), " comes?");

        assertEquals(List.of(typing(family)), typings.calls());
    }

    @Test
    @DisplayName("while the reader goes on writing, onTyping gets true again 3 seconds after the call before; 3 seconds"
            + " without a change call nothing, and the reader's next change then calls true at once")
    void keepaliveEveryThreeSeconds() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);

        type(chat.view(), "Who");
        chat.clock().advanceSeconds(1);
        type(chat.view(), " brings");
        chat.clock().advanceSeconds(1.5);
        type(chat.view(), " the");
        chat.clock().advanceSeconds(0.4);

        assertEquals(List.of(typing(family)), chat.typings().calls(), "a keepalive before 3 seconds");

        chat.clock().advanceSeconds(0.1);

        assertEquals(List.of(typing(family), typing(family)), chat.typings().calls(), "no keepalive after 3 seconds");

        chat.clock().advanceSeconds(3);

        assertEquals(List.of(typing(family), typing(family)), chat.typings().calls(),
                "a keepalive without a change of the text");

        chat.clock().advanceSeconds(1);
        type(chat.view(), " cake");

        assertEquals(List.of(typing(family), typing(family), typing(family)), chat.typings().calls(),
                "the change after a keepalive was due waits");

        chat.clock().advanceSeconds(2.9);

        assertEquals(3, chat.typings().calls().size(), "a keepalive before 3 seconds");
    }

    @Test
    @DisplayName("5 seconds without a change of the text call onTyping with false, once; each change puts it off")
    void stopsAfterFiveSecondsWithoutAChange() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);

        type(chat.view(), "Back");
        chat.clock().advanceSeconds(4);
        type(chat.view(), " soon");
        chat.clock().advanceSeconds(4.9);

        assertEquals(List.of(typing(family), typing(family)), chat.typings().calls(), "a stop before 5 seconds");

        chat.clock().advanceSeconds(0.1);

        assertEquals(List.of(typing(family), typing(family), stopped(family)), chat.typings().calls());

        chat.clock().advanceSeconds(10);

        assertEquals(3, chat.typings().calls().size(), "a call after the stop");
    }

    @Test
    @DisplayName("the reader emptying the text calls onTyping with false at once, and nothing after; the next key"
            + " starts again")
    void stopsWhenTheTextIsEmptied() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);

        type(chat.view(), "Maybe");
        chat.clock().advanceSeconds(1);
        input(chat.view()).selectAll();
        input(chat.view()).replaceSelection("");

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls());

        chat.clock().advanceSeconds(10);

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "a call after the stop");

        type(chat.view(), "No");

        assertEquals(List.of(typing(family), stopped(family), typing(family)), chat.typings().calls());
    }

    @Test
    @DisplayName("a text of spaces only is blank, as it can never become a message: spaces start nothing, in Text,"
            + " Code and Secret alike, and cutting the text down to spaces stops")
    void aBlankTextIsNoTyping() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        ChatView view = chat.view();
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);

        type(view, "  ");
        pressShifted(view, KeyCode.ENTER);
        type(view, " ");

        assertEquals(List.of(), chat.typings().calls(), "in Text");

        type(view, "Maybe");
        input(view).selectRange(3, input(view).getLength());
        input(view).replaceSelection("");

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "cut down to spaces");

        input(view).clear();
        codeMode(view).fire();
        type(view, "    ");

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "in Code");

        secretMode(view).setSelected(true);
        relayOut(view);
        labelField(view).appendText(" ");
        ChatViewSecretInputTest.type(view, "  ");

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "in Secret");

        labelField(view).appendText("W");
        labelField(view).replaceText(1, 2, " ");

        assertEquals(List.of(typing(family), stopped(family), typing(family), stopped(family)),
                chat.typings().calls(), "the label cut down to spaces");
    }

    @Test
    @DisplayName("sending only files from a text of spaces calls nothing and leaves no timer running")
    void filesFromABlankText() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        ChatView view = chat.view();
        List<List<Path>> sentFiles = new ArrayList<>();
        view.setOnSendFiles((room, paths) -> sentFiles.add(paths));
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));

        type(view, "   ");
        view.fileAttaching().drop(List.of(plan));
        relayOut(view);
        press(view, KeyCode.ENTER);

        assertEquals(List.of(List.of(plan)), sentFiles);
        assertEquals(List.of(), chat.typings().calls());
        assertEquals(0, chat.clock().waiting(), "a timer runs on");
    }

    @Test
    @DisplayName("opening another room or none calls onTyping with false for the room before; the draft the view puts"
            + " back when the room opens again starts nothing until the reader changes it")
    void anotherRoomStopsAndADraftStartsNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom work = host.group("Work", host.carl, host.dora);
        Chat chat = open(host, work);

        type(chat.view(), "Agenda: ");
        host.model.setOpenRoom(family);
        type(chat.view(), "Dinner at 7?");
        host.model.setOpenRoom(work);

        assertEquals("Agenda: ", input(chat.view()).getText(), "the draft put back");
        assertEquals(List.of(typing(work), stopped(work), typing(family), stopped(family)), chat.typings().calls());

        chat.clock().advanceSeconds(10);
        host.model.setOpenRoom(family);
        chat.clock().advanceSeconds(10);

        assertEquals("Dinner at 7?", input(chat.view()).getText(), "the draft put back");
        assertEquals(List.of(typing(work), stopped(work), typing(family), stopped(family)), chat.typings().calls(),
                "a draft put back counted as typing");

        type(chat.view(), " Or 8?");
        host.model.setOpenRoom(null);

        assertEquals(List.of(typing(work), stopped(work), typing(family), stopped(family), typing(family),
                stopped(family)), chat.typings().calls());
    }

    @Test
    @DisplayName("sending ends the reader's typing without false, whose message ends the others' hint; the text the"
            + " view clears after the send starts nothing, and the reader's next change starts again, also after a"
            + " send that failed")
    void sendingCallsNoStop() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        ChatViewInputTest.Sends sends = new ChatViewInputTest.Sends(chat.view());

        type(chat.view(), "See you at 7");
        press(chat.view(), KeyCode.ENTER);
        chat.clock().advanceSeconds(10);
        sends.last().stage().complete("on the server");
        settle(chat.view());
        chat.clock().advanceSeconds(10);

        assertEquals("", input(chat.view()).getText(), "the text after the send");
        assertEquals(List.of(typing(family)), chat.typings().calls());

        type(chat.view(), "Bring the cake");

        assertEquals(List.of(typing(family), typing(family)), chat.typings().calls());

        press(chat.view(), KeyCode.ENTER);
        sends.last().stage().completeExceptionally(new IllegalStateException("the server did not answer"));
        settle(chat.view());
        chat.clock().advanceSeconds(10);

        assertEquals(List.of(typing(family), typing(family)), chat.typings().calls(), "a call for a failed send");

        type(chat.view(), "!");

        assertEquals(List.of(typing(family), typing(family), typing(family)), chat.typings().calls());
    }

    @Test
    @DisplayName("code and a secret count as typing as a text does: in Code the first key starts and emptying the text"
            + " stops; in Secret the first key in the label or the value starts, and emptying both stops")
    void codeAndSecretCount() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        ChatView view = chat.view();
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);

        codeMode(view).fire();
        type(view, "int guests = 12;");
        chat.clock().advanceSeconds(1);
        input(view).selectAll();
        input(view).replaceSelection("");

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "in Code");

        secretMode(view).setSelected(true);
        relayOut(view);
        labelField(view).appendText("W");

        assertEquals(List.of(typing(family), stopped(family), typing(family)), chat.typings().calls(), "the label");

        ChatViewSecretInputTest.type(view, "correct horse");
        chat.clock().advanceSeconds(3);

        assertEquals(List.of(typing(family), stopped(family), typing(family), typing(family)), chat.typings().calls(),
                "no keepalive for a change of the value");

        labelField(view).clear();

        assertEquals(4, chat.typings().calls().size(), "a stop while the value holds a secret");

        valueField(view).selectAll();
        valueField(view).replaceSelection("");

        assertEquals(List.of(typing(family), stopped(family), typing(family), typing(family), stopped(family)),
                chat.typings().calls(), "no stop for an empty label and value");
    }

    @Test
    @DisplayName("in the personal room nothing goes, whatever the reader writes")
    void neverInThePersonalRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom notes = host.personal();
        Chat chat = open(host, notes);

        type(chat.view(), "Buy milk");
        chat.clock().advanceSeconds(4);
        type(chat.view(), " and bread");
        chat.clock().advanceSeconds(10);
        input(chat.view()).clear();

        assertEquals(List.of(), chat.typings().calls());
    }

    @Test
    @DisplayName("while Show me online is off nothing goes; switched on, the reader's next change starts; switched off"
            + " while the reader writes, onTyping gets false at once, and nothing after")
    void showMeOnline() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        host.model.setShowMeOnline(false);

        type(chat.view(), "Hi");
        chat.clock().advanceSeconds(10);
        host.model.setShowMeOnline(true);

        assertEquals(List.of(), chat.typings().calls(), "a call while Show me online is off");

        type(chat.view(), " all");
        chat.clock().advanceSeconds(1);
        type(chat.view(), ",");
        host.model.setShowMeOnline(false);

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls());

        chat.clock().advanceSeconds(10);
        type(chat.view(), " who comes?");
        chat.clock().advanceSeconds(10);

        assertEquals(List.of(typing(family), stopped(family)), chat.typings().calls(), "a call after the stop");
    }

    @Test
    @DisplayName("a text the reader pastes starts the typing as a key does")
    void aPastedTextStarts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        TestClipboard.on(chat.view()).copyElsewhere("See the plan");

        shortcut(chat.view(), KeyCode.V);

        assertEquals("See the plan", input(chat.view()).getText());
        assertEquals(List.of(typing(family)), chat.typings().calls());
    }

    @Test
    @DisplayName("attaching files is no typing: a drop and a paste of copied files call nothing, and nor does sending"
            + " them")
    void attachingFilesIsNoTyping() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        Chat chat = open(host, family);
        ChatView view = chat.view();
        List<List<Path>> sentFiles = new ArrayList<>();
        view.setOnSendFiles((room, paths) -> sentFiles.add(paths));
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));

        view.fileAttaching().drop(List.of(plan));
        TestClipboard.on(view).copyElsewhere(copiedFiles(photo));
        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Photo.jpg"), attachedNames(view));

        press(view, KeyCode.ENTER);
        chat.clock().advanceSeconds(10);

        assertEquals(List.of(List.of(plan, photo)), sentFiles);
        assertEquals(List.of(), chat.typings().calls());
    }

    // --- The host's side -------------------------------------------------------------------------------------------

    /** One call of {@code onTyping}: the room and whether the reader writes. */
    record Typing(ChatRoom room, boolean typing) {
    }

    /** The call that says the reader writes in the room, at the start and as a keepalive. */
    static Typing typing(ChatRoom room) {
        return new Typing(room, true);
    }

    /** The call that says the reader stopped writing in the room. */
    static Typing stopped(ChatRoom room) {
        return new Typing(room, false);
    }

    /** The view's typing handler, which records its calls and whether each came on the JavaFX thread. */
    static final class Typings {

        private final List<Typing> calls = new ArrayList<>();
        private int offTheFxThread;

        Typings(ChatView view) {
            view.setOnTyping((room, typing) -> {
                if (!Platform.isFxApplicationThread()) {
                    offTheFxThread++;
                }
                calls.add(new Typing(room, typing));
            });
        }

        /** The calls so far, in order; it fails when one came off the JavaFX thread. */
        List<Typing> calls() {
            assertEquals(0, offTheFxThread, "calls off the JavaFX thread");
            return List.copyOf(calls);
        }
    }

    // --- The view ----------------------------------------------------------------------------------------------------

    /** A view of the host's model, the test clock its timers run on, and its typing handler's calls. */
    record Chat(ChatView view, TestClock clock, Typings typings) {
    }

    /** A view of the host's model with the room open and <i>Show me online</i> on, laid out, on a test clock. */
    private static Chat open(ChatTestHost host, ChatRoom room) {
        host.model.setShowMeOnline(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        return new Chat(view, TestClock.on(view), new Typings(view));
    }
}
