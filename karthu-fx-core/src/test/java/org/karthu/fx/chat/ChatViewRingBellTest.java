package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.command;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * The bell in the chat view's header through its public interface, driven by a small test host in a themed scene that
 * is never shown: where it shows, when it is enabled, what it hands the host's {@code onRing} and {@code onEndRing},
 * the 30 seconds after the reader's ring on the model's clock, and the command <i>Ring</i>.
 */
@ExtendWith(OnFxThread.class)
class ChatViewRingBellTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    /** The rooms handed to {@code onRing}, in order. */
    private final List<ChatRoom> rung = new ArrayList<>();
    /** The stages the host answered them with, in order, which a test completes or fails. */
    private final List<CompletableFuture<Void>> rings = new ArrayList<>();

    @Test
    @DisplayName("a direct conversation's header has a bell before the gear, out of the tab order, read as Ring, and a"
            + " click hands the room to onRing")
    void bellInADirectConversation() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = ringing(host);

        Button bell = bell(view);
        assertEquals("Ring", bell.getTooltip().getText());
        assertEquals("Ring", bell.getAccessibleText());
        assertFalse(bell.isFocusTraversable(), "the bell takes the focus");
        assertFalse(bell.isDisabled());
        List<?> parts = bell.getParent().getChildrenUnmodifiable();
        assertEquals(parts.indexOf(bell) + 1, parts.indexOf(view.lookup(".chat-settings-button")),
                "the bell does not stand right before the gear");

        bell.fire();

        assertEquals(List.of(room), rung);
    }

    @Test
    @DisplayName("the bell shows in a group and in the personal conversation too, and is gone without onRing and while"
            + " no room is open")
    void whereTheBellShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom notes = host.personal();
        host.model.setOpenRoom(family);
        ChatView view = ringing(host);
        bell(view).fire();
        host.model.setOpenRoom(notes);
        relayOut(view);
        bell(view).fire();
        assertEquals(List.of(family, notes), rung);

        view.setOnRing(null);
        relayOut(view);
        assertFalse(bellShown(view), "a bell without onRing");

        view.setOnRing(this::ring);
        host.model.setOpenRoom(null);
        relayOut(view);
        assertFalse(bellShown(view), "a bell without a room");
        host.model.setOpenRoom(family);
        relayOut(view);
        assertTrue(bellShown(view), "no bell in the room opened again");
    }

    @Test
    @DisplayName("the bell is disabled while the view may not send: without the connection and while the room has a"
            + " notice")
    void disabledWhereNothingCanBeSent() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = ringing(host);

        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "a bell without the connection");
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("Anna left the conversation."));
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "a bell in a room with a notice");
        room.setNotice(null);
        relayOut(view);
        assertFalse(bell(view).isDisabled());
    }

    @Test
    @DisplayName("while the ring's stage runs the room's bell waits, another room's does not, and a stage that fails"
            + " leaves the bell as it was")
    void theBellWaitsForItsStage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = ringing(host);

        bell(view).fire();
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "the bell rings again while the stage runs");
        bell(view).fire();
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertFalse(bell(view).isDisabled(), "another room's bell waits");
        host.model.setOpenRoom(anna);
        rings.getFirst().completeExceptionally(new IllegalStateException("the server did not answer"));
        settle(view);

        assertFalse(bell(view).isDisabled(), "the bell waits after the stage failed");
        assertEquals("Ring", bell(view).getAccessibleText());
        assertEquals(List.of(anna), rung);
    }

    @Test
    @DisplayName("while the reader's ring runs in the room the bell shows a crossed bell, reads End ring and hands the"
            + " room to onEndRing; without onEndRing it is disabled")
    void endRing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = ringing(host);
        List<ChatRoom> ended = new ArrayList<>();
        view.setOnEndRing(ended::add);
        assertFalse(crossed(view), "a crossed bell before the ring");

        room.setOutgoingRing(ring(host, room, host.me));
        relayOut(view);
        assertTrue(crossed(view), "no crossed bell while the ring runs");
        assertEquals("End ring", bell(view).getAccessibleText());
        assertEquals("End ring", bell(view).getTooltip().getText());
        bell(view).fire();
        assertEquals(List.of(room), ended);
        assertEquals(List.of(), rung, "End ring rang");

        view.setOnEndRing(null);
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "End ring without onEndRing");
    }

    @Test
    @DisplayName("once the reader's ring ends the room's bell stays disabled for 30 seconds by the model's clock, while"
            + " another room's does not, and a ring the reader rang on another device holds no bell")
    void thirtySecondsAfterARing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        TestClock clock = TestClock.on(host.model);
        host.model.setOpenRoom(anna);
        ChatView view = ringing(host);

        bell(view).fire();
        ChatMessage ring = ring(host, anna, host.me);
        anna.setOutgoingRing(ring);
        rings.getFirst().complete(null);
        settle(view);
        anna.setOutgoingRing(null);
        relayOut(view);
        assertEquals("Ring", bell(view).getAccessibleText());
        assertTrue(bell(view).isDisabled(), "the bell rings again at once");
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertFalse(bell(view).isDisabled(), "another room's bell waits");
        clock.advanceSeconds(29.9);
        host.model.setOpenRoom(anna);
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "the bell rings again before 30 seconds");
        clock.advanceSeconds(0.1);
        relayOut(view);
        assertFalse(bell(view).isDisabled(), "the bell waits after 30 seconds");

        anna.setOutgoingRing(ring(host, anna, host.me));
        anna.setOutgoingRing(null);
        relayOut(view);
        assertFalse(bell(view).isDisabled(), "a ring of another device held the bell");
    }

    @Test
    @DisplayName("a ring the host sets after its stage succeeded holds the bell, but once it set none within 30 seconds"
            + " a later ring from another device holds no bell")
    void theBellFollowsOnlyItsOwnRing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        TestClock clock = TestClock.on(host.model);
        host.model.setOpenRoom(room);
        ChatView view = ringing(host);

        bell(view).fire();
        rings.getFirst().complete(null);
        settle(view);
        clock.advanceSeconds(29);
        room.setOutgoingRing(ring(host, room, host.me));
        room.setOutgoingRing(null);
        relayOut(view);
        assertTrue(bell(view).isDisabled(), "the ring set after its stage held no bell");
        clock.advanceSeconds(30);
        relayOut(view);
        assertFalse(bell(view).isDisabled());

        bell(view).fire();
        rings.get(1).complete(null);
        settle(view);
        clock.advanceSeconds(30);
        room.setOutgoingRing(ring(host, room, host.me));
        room.setOutgoingRing(null);
        relayOut(view);
        assertFalse(bell(view).isDisabled(), "a ring from another device held the bell after a ring the host never set");
    }

    @Test
    @DisplayName("the command Ring, without a key, rings the open room and is enabled as the bell rings: not while no"
            + " room is open, nor while the reader's ring runs or the bell is held after it")
    void ringCommand() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        TestClock.on(host.model);
        ChatView view = ringing(host);
        CommandRegistry registry = new CommandRegistry(view.getScene());
        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");
        Command ring = command(registry, "chat.ring");
        Button menuEntry = new Button();
        ring.bind(menuEntry);

        assertEquals("Ring", ring.getName());
        assertNull(ring.getDefaultShortcut(), "the command has a key");
        assertFalse(ring.isFixed());
        assertTrue(ring.isDisabled(), "Ring without a room");
        host.model.setOpenRoom(room);
        assertFalse(ring.isDisabled(), "no Ring in an open room");
        menuEntry.fire();
        assertEquals(List.of(room), rung);
        assertTrue(ring.isDisabled(), "Ring while the stage runs");

        room.setOutgoingRing(ring(host, room, host.me));
        rings.getFirst().complete(null);
        settle(view);
        assertTrue(ring.isDisabled(), "Ring while the reader's ring runs");
        room.setOutgoingRing(null);
        assertTrue(ring.isDisabled(), "Ring right after the reader's ring");
        host.model.getTexts().setRingText("Klingeln");
        assertEquals("Klingeln", ring.getName());
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A view of the host's model whose {@code onRing} records the rooms and answers with a stage of the test's. */
    private ChatView ringing(ChatTestHost host) {
        ChatView view = host.view();
        view.setOnRing(this::ring);
        return laidOut(view);
    }

    private CompletionStage<?> ring(ChatRoom room) {
        CompletableFuture<Void> ring = new CompletableFuture<>();
        rung.add(room);
        rings.add(ring);
        return ring;
    }

    /** The reader's ring in the room, as the host puts it into the history. */
    private static ChatMessage ring(ChatTestHost host, ChatRoom room, ChatPerson author) {
        return host.ring(room, author, ChatTestHost.today(9, 30));
    }

    /** Whether the bell shows the crossed bell of a ring that runs. */
    static boolean crossed(ChatView view) {
        Node cross = bell(view).lookup(".chat-ring-cross");
        return cross != null && shown(cross, view);
    }

    /** Whether the header shows a bell that takes room in it. */
    static boolean bellShown(ChatView view) {
        Node bell = view.lookup(".chat-ring-button");
        return bell != null && shown(bell, view) && bell.isManaged();
    }

    /** The bell the header shows. */
    static Button bell(ChatView view) {
        Button bell = (Button) shownNode((Parent) view.lookup(".chat-header"), ".chat-ring-button");
        assertNotNull(bell, "the header shows no bell");
        return bell;
    }
}
