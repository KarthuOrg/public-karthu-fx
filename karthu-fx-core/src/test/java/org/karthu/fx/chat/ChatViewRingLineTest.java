package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.form.SearchInput;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatTestHost.uncaught;
import static org.karthu.fx.chat.ChatViewDeletingTest.button;
import static org.karthu.fx.chat.ChatViewDeletingTest.confirmation;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewFilesTest.text;

/**
 * A ring in a room's history through the chat view's public interface, driven by a small test host in a themed scene
 * that is never shown: a narrow centred line with a bell, who rang, its time and the answers the host puts into the
 * ring's message, which offers <i>Delete</i> alone and which the search passes over.
 */
@ExtendWith(OnFxThread.class)
class ChatViewRingLineTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a ring shows as a centred line between the messages: a bell, Anna rang or You rang and its time,"
            + " without an avatar, an author or a bubble")
    void lineOfARing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.ben, "Dinner at seven?", today(9, 0));
        host.ring(room, host.anna, today(9, 30));
        host.ring(room, host.me, today(9, 45));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        List<Region> lines = ringLines(view);
        assertEquals(2, lines.size(), "the ring lines");
        assertEquals(List.of("Dinner at seven?"), ChatTestHost.cardTexts(view), "a ring on a card");
        Region anna = lines.getFirst();
        assertEquals("Anna rang", text(anna, ".chat-ring-line-text"));
        assertEquals("09:30", text(anna, ".chat-ring-line-time"));
        assertEquals("You rang", text(lines.get(1), ".chat-ring-line-text"));
        assertEquals("09:45", text(lines.get(1), ".chat-ring-line-time"));
        assertEquals(BootstrapIcons.BELL, ((FontIcon) shownNode(anna, ".chat-ring-line-icon")).getIconCode());
        for (String part : List.of(".chat-avatar", ".chat-name", ".chat-bubble")) {
            assertEquals(List.of(), anna.lookupAll(part).stream().filter(node -> shown(node, anna)).toList(),
                    "a ring line with " + part);
        }
        double middle = sceneBounds(view.lookup(".chat-messages")).getCenterX();
        assertEquals(middle, sceneBounds(anna.lookup(".chat-ring-line-icon")).getMinX() / 2
                + sceneBounds(anna.lookup(".chat-ring-line-time")).getMaxX() / 2, 30, "not centred");
    }

    @Test
    @DisplayName("the line shows the answers after a dot, in the map's order, the reader's own as You, and no stopped"
            + " one, follows the map and the names, and says it all to a screen reader")
    void answersInTheMapsOrder() {
        ChatTestHost host = new ChatTestHost();
        ChatPerson dora = host.dora;
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl, dora);
        ChatMessage ring = host.ring(room, host.anna, today(9, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region line = ringLines(view).getFirst();
        assertNull(shownNode(line, ".chat-ring-line-answers"), "answers before anyone answered");
        assertEquals("Anna rang at 09:30", line.getAccessibleText());

        ring.getRingAnswers().put(host.ben, ChatRingAnswer.COMING);
        ring.getRingAnswers().put(host.carl, ChatRingAnswer.NOT_NOW);
        ring.getRingAnswers().put(dora, ChatRingAnswer.STOPPED);
        ring.getRingAnswers().put(host.me, ChatRingAnswer.NOT_NOW);
        relayOut(view);
        assertEquals("· Ben is coming · Carl: not now · You: not now", text(line, ".chat-ring-line-answers"));
        assertEquals("Anna rang at 09:30, Ben is coming, Carl: not now, You: not now", line.getAccessibleText());

        ring.getRingAnswers().put(host.me, ChatRingAnswer.COMING);
        ring.getRingAnswers().remove(host.carl);
        host.ben.setDisplayName("Benjamin");
        relayOut(view);
        assertEquals("· Benjamin is coming · You are coming", text(line, ".chat-ring-line-answers"));

        ring.getRingAnswers().clear();
        ring.getRingAnswers().put(dora, ChatRingAnswer.STOPPED);
        relayOut(view);
        assertNull(shownNode(line, ".chat-ring-line-answers"), "a stopped answer shows");
    }

    @Test
    @DisplayName("a ring's menu offers Delete alone for the reader's own ring, which asks before it hands the ring to"
            + " onDelete, and nothing for another's: no reply, no reaction, no copy, and no chips")
    void menuWithDeleteAlone() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage annas = host.ring(room, host.anna, today(9, 30));
        ChatMessage own = host.ring(room, host.me, today(9, 45));
        annas.getReactions().put(host.ben, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        List<ChatMessage> deleted = new ArrayList<>();
        view.setOnDelete(deleted::add);
        view.setOnReply(reply -> new CompletableFuture<>());
        view.setOnReact((message, reaction) -> { });
        relayOut(view);
        List<Region> lines = ringLines(view);

        assertEquals(List.of(), entries(rightClick(lines.getFirst().lookup(".chat-ring-line-text"))),
                "the menu of Anna's ring");
        ContextMenu menu = rightClick(lines.get(1).lookup(".chat-ring-line-text"));
        assertEquals(List.of("Delete"), entries(menu));
        assertNull(shownNode(view, ".chat-reaction"), "a ring with chips");
        menu.getItems().getFirst().fire();
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(own), deleted);
    }

    @Test
    @DisplayName("the search passes over a ring: who rang is no hit")
    void searchPassesOver() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Are you there?", today(9, 0));
        host.ring(room, host.anna, today(9, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        view.conversationSearch().open();
        ((SearchInput) view.lookup(".chat-search-field")).setText("rang");
        ChatTestHost.settle(view);

        assertEquals("No matches", ((Label) shownNode(view, ".chat-search-count")).getText());
    }

    @Test
    @DisplayName("a message the device could not read shows as a ring's line once the host gives it a ring, and a"
            + " deleted ring shows as a deleted message, and neither change fails in the view")
    void unreadableAndDeletedRings() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage ring = host.write(room, host.anna, null, today(9, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        assertEquals(List.of("This device cannot read this message yet."), ChatTestHost.cardTexts(view));

        assertEquals(List.of(), uncaught(() -> {
            ring.setContent(new ChatContent.Ring());
            relayOut(view);
        }), "the view failed as the message turned into a ring");
        assertEquals(List.of(), ChatTestHost.cardTexts(view), "a ring on a card");
        assertEquals("Anna rang", text(ringLines(view).getFirst(), ".chat-ring-line-text"));

        assertEquals(List.of(), uncaught(() -> {
            ring.setDeletedAt(today(9, 40));
            relayOut(view);
        }), "the view failed as the ring was deleted");
        assertEquals(List.of(), ringLines(view), "a deleted ring's line");
        assertEquals(List.of("Deleted at 09:40"), ChatTestHost.cardTexts(view));
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The ring lines the view shows, from top to bottom. */
    static List<Region> ringLines(ChatView view) {
        List<Region> lines = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-ring-line")) {
            if (shown(node, view)) {
                lines.add((Region) node);
            }
        }
        lines.sort(Comparator.comparingDouble(line -> sceneBounds(line).getMinY()));
        return lines;
    }
}
