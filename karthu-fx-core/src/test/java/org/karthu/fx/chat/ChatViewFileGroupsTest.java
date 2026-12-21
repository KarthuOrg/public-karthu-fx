package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatTestHost.wheel;
import static org.karthu.fx.chat.ChatViewLinesTest.rows;

/**
 * The files of one drop, a group, through the chat view's public interface, driven by a small test host in a themed
 * scene that is never shown: the messages and uploads of a group folded into one card at the group's first file, its
 * header and its tiles, on the sender's side and on the members'. The tests run on the JavaFX thread, as the host
 * drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupsTest {

    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the uploads of one group show as one card of the reader's with a tile per file, a file without a"
            + " group as today's card")
    void uploadsOfOneGroupShowAsOneCard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Send me the plans", today(9, 0));
        ChatFileGroup group = new ChatFileGroup("drop-1", 2);
        host.upload(room, "Plan.pdf", 18_000_000,
                new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)), today(10, 0), group);
        host.upload(room, "Budget.xlsx", 2_000_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.upload(room, "Notes.txt", 1_000, new ChatTransfer.Waiting(2), today(10, 0));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(List.of("Send me the plans", "Sending 2 files", "Notes.txt"), rows(view));
        Region card = group(view, "Sending 2 files");
        assertTrue(card.getPseudoClassStates().contains(OWN), "not the reader's own");
        assertEquals(List.of("Plan.pdf", "Budget.xlsx"), tileNames(card));
        assertEquals(List.of("Notes.txt"), ChatViewUploadsTest.names(view));
    }

    @Test
    @DisplayName("the messages of a group another member sent show as one card on her side where its first file"
            + " stands, also while only one is there: k of N files while fewer are there, N files once all are; a file"
            + " that arrives later joins the card without moving it")
    void messagesOfAnotherMembersGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup group = new ChatFileGroup("anna-1", 3);
        host.write(room, host.ben, "Who has the photos?", today(9, 0));
        host.share(room, host.anna, "Beach.jpg", today(9, 5), group);
        host.write(room, host.ben, "Thanks!", today(9, 6));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(List.of("Who has the photos?", "1 of 3 files", "Thanks!"), rows(view));
        Region card = group(view, "1 of 3 files");
        assertFalse(card.getPseudoClassStates().contains(OWN), "on the reader's side");
        assertEquals(sceneBounds(view).getMinX() + 16, sceneBounds(shownNode(card, ".chat-avatar")).getMinX(), 1,
                "the avatar not on the left");
        assertEquals(List.of("Beach.jpg"), tileNames(card));
        double top = sceneBounds(card).getMinY();

        host.share(room, host.anna, "Dinner.jpg", today(9, 7), group);
        host.share(room, host.anna, "Sunset.jpg", today(9, 10), group);
        settle(view);

        assertEquals(List.of("Who has the photos?", "3 files", "Thanks!"), rows(view));
        assertEquals(List.of("Beach.jpg", "Dinner.jpg", "Sunset.jpg"), tileNames(group(view, "3 files")));
        assertEquals(top, sceneBounds(group(view, "3 files")).getMinY(), 0.5, "the card moved");
    }

    @Test
    @DisplayName("the header of the reader's group: Sending N files with the files sent of N and the overall bar"
            + " while files wait or move, the bar counting the files done among those that move, wait or are done and"
            + " the current one with its part; then N files sent, or k of N files sent, without counter and bar")
    void headerOfTheReadersGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 4);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Waiting(2), today(10, 0), group);
        ChatFile d = host.upload(room, "D.pdf", 1_000, new ChatTransfer.Waiting(3), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        Region card = group(view, "Sending 4 files");
        assertEquals("0/4", shownLabel(card, ".chat-file-group-counter"));
        assertEquals(0.5 / 4, bar(card).getProgress(), 1e-9);

        a.setTransfer(null);
        host.sent(room, a, today(10, 1));
        b.setTransfer(new ChatTransfer.Moving(250, 1_000, 100, null));
        c.setTransfer(new ChatTransfer.Failed("Refused"));
        d.setTransfer(new ChatTransfer.Waiting(1));
        settle(view);

        card = group(view, "Sending 4 files");
        assertEquals("1/4", shownLabel(card, ".chat-file-group-counter"));
        assertEquals(1.25 / 3, bar(card).getProgress(), 1e-9, "the failed file counts");

        b.setTransfer(new ChatTransfer.Done());
        d.setTransfer(new ChatTransfer.Cancelled());
        settle(view);

        card = group(view, "2 of 4 files sent");
        assertNull(shownNode(card, ".chat-file-group-counter"), "a counter once nothing moves");
        assertNull(bar(card), "a bar once nothing moves");

        b.setTransfer(null);
        host.sent(room, b, today(10, 2));
        c.setTransfer(null);
        host.sent(room, c, today(10, 3));
        d.setTransfer(null);
        host.sent(room, d, today(10, 4));
        settle(view);

        assertEquals(List.of("4 files sent"), rows(view));
    }

    @Test
    @DisplayName("a tile shows the icon of its file's type as the file card chooses it, the name shortened in the"
            + " middle with its extension kept and the full name in its tooltip, a small bar while the file moves, and"
            + " a mark for done, failed or cancelled")
    void tiles() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 5);
        upload(room, "Projektplan-v3.pdf", "application/pdf", group,
                new ChatTransfer.Moving(250, 1_000, 100, null));
        upload(room, "Beach.jpg", "image/jpeg", group, new ChatTransfer.Done());
        upload(room, "Backup-2026.zip", "application/zip", group, new ChatTransfer.Failed("Refused"));
        upload(room, "Notes.txt", "text/plain", group, new ChatTransfer.Cancelled());
        upload(room, "Agenda.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                group, new ChatTransfer.Waiting(1));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region card = group(view, "Sending 5 files");

        assertEquals(List.of("Proj…-v3.pdf", "Beach.jpg", "Back…026.zip", "Notes.txt", "Agenda.docx"),
                tileNames(card));
        List<Region> tiles = tiles(card);
        assertEquals("Projektplan-v3.pdf", tileName(tiles.get(0)).getTooltip().getText());
        assertEquals("Backup-2026.zip", tileName(tiles.get(2)).getTooltip().getText());
        assertEquals(List.of(BootstrapIcons.FILE_EARMARK_RICHTEXT, BootstrapIcons.FILE_EARMARK_IMAGE,
                        BootstrapIcons.FILE_EARMARK_ZIP, BootstrapIcons.FILE_EARMARK_TEXT,
                        BootstrapIcons.FILE_EARMARK_WORD),
                tiles.stream().map(tile -> ((FontIcon) shownNode(tile, ".chat-file-tile-icon")).getIconCode())
                        .toList());
        assertEquals(0.25, ((ProgressBar) shownNode(tiles.get(0), ".chat-file-tile-progress")).getProgress(), 1e-9);
        assertEquals(List.of(true, false, false, false, false),
                tiles.stream().map(tile -> shownNode(tile, ".chat-file-tile-progress") != null).toList(),
                "the small bars");
        assertEquals(List.of("", "done", "failed", "cancelled", ""), tiles.stream().map(tile -> mark(tile)).toList());
        assertEquals(List.of(false, true, true, true, false),
                tiles.stream().map(tile -> shownNode(tile, ".chat-file-tile-mark") != null).toList(), "the marks");
        assertEquals(tiles.get(0).getWidth(), tiles.get(4).getWidth(), 0.5, "tiles of different widths");
        assertEquals(84, tiles.get(0).getWidth(), 0.5);

        room.getUploads().getFirst().setTransfer(new ChatTransfer.Done());
        assertEquals("done", mark(tiles.get(0)));
        assertNull(shownNode(tiles.get(0), ".chat-file-tile-progress"), "a bar once done");
    }

    @Test
    @DisplayName("a group keeps its place while the view shows the room, also when its first upload turns into a"
            + " message sent later; after the view showed another room it stands at its earliest member")
    void groupKeepsItsPlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.write(room, host.anna, "Send me the plans", today(9, 0));
        ChatFileGroup group = new ChatFileGroup("drop-1", 2);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                group);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        host.write(room, host.anna, "Take your time", today(10, 5));
        a.setTransfer(null);
        host.sent(room, a, today(10, 30));
        host.write(room, host.anna, "Still there?", today(10, 40));
        settle(view);

        assertEquals(List.of("Send me the plans", "Sending 2 files", "Take your time", "Still there?"), rows(view));

        b.setTransfer(null);
        host.sent(room, b, today(10, 50));
        settle(view);

        assertEquals(List.of("Send me the plans", "2 files sent", "Take your time", "Still there?"), rows(view));
        assertEquals(List.of("A.pdf", "B.pdf"), tileNames(group(view, "2 files sent")));

        host.model.setOpenRoom(other);
        settle(view);
        host.model.setOpenRoom(room);
        settle(view);

        assertEquals(List.of("Send me the plans", "Take your time", "2 files sent", "Still there?"), rows(view));
    }

    @Test
    @DisplayName("the header goes by the group's author: the reader's group reads N files sent or k of N files sent"
            + " the same before and after the view showed another room, and so does a group of the reader's that"
            + " another device sent")
    void headerGoesByTheAuthor() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        ChatFileGroup whole = new ChatFileGroup("drop-1", 2);
        ChatFile a = host.upload(room, "A.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0),
                whole);
        ChatFile b = host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), whole);
        ChatFileGroup partly = new ChatFileGroup("drop-2", 3);
        ChatFile c = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Waiting(2), today(10, 5), partly);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Waiting(3), today(10, 5), partly);
        host.upload(room, "E.pdf", 1_000, new ChatTransfer.Waiting(4), today(10, 5), partly);
        ChatFileGroup otherDevice = new ChatFileGroup("laptop-1", 3);
        host.share(room, host.me, "F.pdf", today(9, 0), otherDevice);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(List.of("1 of 3 files sent", "Sending 2 files", "Sending 3 files"), rows(view));

        for (ChatFile file : List.of(a, b, c)) {
            file.setTransfer(null);
            host.sent(room, file, today(10, 30));
        }
        room.getUploads().clear();
        host.share(room, host.me, "G.pdf", today(9, 1), otherDevice);
        host.share(room, host.me, "H.pdf", today(9, 2), otherDevice);
        settle(view);

        List<String> sent = List.of("3 files sent", "2 files sent", "1 of 3 files sent");
        assertEquals(sent, rows(view));
        assertTrue(group(view, "3 files sent").getPseudoClassStates().contains(OWN), "not the reader's own");

        host.model.setOpenRoom(other);
        settle(view);
        host.model.setOpenRoom(room);
        settle(view);

        assertEquals(sent, rows(view));
    }

    @Test
    @DisplayName("the messages and the uploads of one group id form one row, the files sent first; files of one id"
            + " with different counts take the count of the earliest")
    void messagesAndUploadsOfOneId() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello", today(9, 0));
        host.share(room, new ChatFile("A.pdf", 1_000, "application/pdf", host.me, today(10, 1),
                new ChatFileGroup("drop-1", 3)));
        host.write(room, host.anna, "Got the first", today(10, 2));
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 5),
                new ChatFileGroup("drop-1", 5));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(List.of("Hello", "Sending 3 files", "Got the first"), rows(view));
        Region card = group(view, "Sending 3 files");
        assertEquals(List.of("A.pdf", "B.pdf"), tileNames(card));
        assertEquals("1/3", shownLabel(card, ".chat-file-group-counter"));
    }

    @Test
    @DisplayName("a change inside a group never scrolls the list: a reader at the newest message stays there when a"
            + " file joins a group above, and a file that joins and a bar that moves leave the group and the cards"
            + " above it where they were")
    void changesInsideAGroupScrollNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup group = new ChatFileGroup("anna-1", 6);
        List<ChatMessage> shared = new ArrayList<>();
        for (int minute = 0; minute < 30; minute++) {
            host.write(room, host.anna, "Message " + minute, today(9, minute));
            for (String name : minute == 14 ? List.of("A.jpg", "B.jpg", "C.jpg", "D.jpg") : List.<String>of()) {
                shared.add(host.share(room, host.anna, name, today(9, 14).plusSeconds(30), group));
            }
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        double newest = sceneBounds(card(view, "Message 29")).getMaxY();

        host.share(room, host.anna, "E.jpg", today(9, 40), group);
        settle(view);

        assertEquals(newest, sceneBounds(card(view, "Message 29")).getMaxY(), 0.5, "the newest message moved");

        for (int step = 0; step < 20 && !ChatTestHost.cardTexts(view).contains("Message 14"); step++) {
            wheel(cards(view).getFirst(), 200);
            settle(view);
        }
        Region card = group(view, "5 of 6 files");
        double top = sceneBounds(card).getMinY();
        double above = sceneBounds(card(view, "Message 14")).getMinY();

        host.share(room, host.anna, "F.jpg", today(9, 41), group);
        shared.getFirst().getFile().setTransfer(new ChatTransfer.Moving(500, 1_000, 100, null));
        settle(view);

        card = group(view, "6 files");
        assertEquals(6, tiles(card).size());
        assertEquals(top, sceneBounds(card).getMinY(), 0.5, "the group moved");
        assertEquals(above, sceneBounds(card(view, "Message 14")).getMinY(), 0.5, "the card above it moved");
    }

    @Test
    @DisplayName("a group's card takes the keyboard focus in the list as a file message's card does: its row is the"
            + " focused row the theme frames while the list has the focus")
    void keyboardFocus() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("anna-1", 2);
        host.write(room, host.anna, "Hello", today(9, 0));
        host.share(room, host.anna, "A.jpg", today(9, 1), group);
        host.share(room, host.anna, "B.jpg", today(9, 2), group);
        host.write(room, host.anna, "Bye", today(9, 3));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Node list = view.lookup(".chat-messages");
        list.requestFocus();

        press(list, KeyCode.END);
        assertFalse(framed(group(view, "2 files")), "framed while Bye has the focus");
        assertTrue(framed(card(view, "Bye")));

        press(list, KeyCode.UP);
        assertTrue(framed(group(view, "2 files")), "not framed with the focus");

        press(list, KeyCode.UP);
        assertFalse(framed(group(view, "2 files")), "framed after the focus moved on");
    }

    @Test
    @DisplayName("a group's texts come from ChatTexts, filled with the numbers of files, and change at once")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatFileGroup drop = new ChatFileGroup("drop-1", 3);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0), drop);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), drop);
        host.upload(room, "C.pdf", 1_000, new ChatTransfer.Done(), today(10, 0), drop);
        ChatFileGroup partly = new ChatFileGroup("drop-2", 2);
        host.upload(room, "D.pdf", 1_000, new ChatTransfer.Done(), today(10, 5), partly);
        host.upload(room, "E.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 5), partly);
        ChatFileGroup anna = new ChatFileGroup("anna-1", 3);
        host.share(room, host.anna, "F.pdf", today(10, 6), anna);
        ChatFileGroup whole = new ChatFileGroup("ben-1", 2);
        host.share(ben, host.ben, "G.pdf", today(10, 0), whole);
        host.share(ben, host.ben, "H.pdf", today(10, 1), whole);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();

        texts.setFileGroupSendingText("{0} Dateien werden gesendet");
        texts.setFileGroupCounterText("{0} von {1}");
        texts.setFileGroupPartlySentText("{0} von {1} Dateien gesendet");
        texts.setFileGroupPartlyThereText("{0} von {1} Dateien");
        texts.setFileGroupSentText("{0} Dateien gesendet");
        texts.setFileGroupText("{0} Dateien");

        assertEquals(List.of("3 Dateien werden gesendet", "1 von 2 Dateien gesendet", "1 von 3 Dateien"), rows(view));
        assertEquals("1 von 3", shownLabel(group(view, "3 Dateien werden gesendet"), ".chat-file-group-counter"));
        host.model.setOpenRoom(ben);
        settle(view);
        assertEquals(List.of("2 Dateien"), rows(view));
        room.getUploads().subList(0, 3).forEach(file -> file.setTransfer(new ChatTransfer.Done()));
        host.model.setOpenRoom(room);
        settle(view);
        assertEquals("3 Dateien gesendet", rows(view).getFirst());
    }

    /** Whether a card's row is the list's focused row, which the theme frames while the list has the focus. */
    private static boolean framed(Region card) {
        for (Node node = card; node != null; node = node.getParent()) {
            if (node.getStyleClass().contains("chat-message-cell")) {
                return node.getPseudoClassStates().contains(PseudoClass.getPseudoClass("focused"));
            }
        }
        return fail("the card is in no row");
    }

    /** A key pressed and released at a node that has the focus, and the scene laid out after it. */
    private static void press(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
        relayOut(node);
    }

    /** An upload of the reader's of a type, dropped today at 10:00, in a group and its transfer. */
    private static void upload(ChatRoom room, String name, String type, ChatFileGroup group, ChatTransfer transfer) {
        ChatFile file = new ChatFile(name, 1_000, type, room.getMembers().getFirst(), today(10, 0), group);
        file.setTransfer(transfer);
        room.getUploads().add(file);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The label of a tile's name. */
    static Label tileName(Region tile) {
        return (Label) shownNode(tile, ".chat-file-tile-name");
    }

    /** The pseudo-class of a tile's mark, done, failed or cancelled; empty for none. */
    static String mark(Region tile) {
        for (String state : List.of("done", "failed", "cancelled")) {
            if (tile.getPseudoClassStates().contains(PseudoClass.getPseudoClass(state))) {
                return state;
            }
        }
        return "";
    }

    /** The text of the shown label of a style class inside a card. */
    static String shownLabel(Region card, String selector) {
        return shownNode(card, selector) instanceof Label label ? label.getText() : fail("no label " + selector);
    }

    /** The overall bar of a group's card, null while none shows. */
    static ProgressBar bar(Region card) {
        return shownNode(card, ".chat-file-group-progress") instanceof ProgressBar bar ? bar : null;
    }

    /** The cards of groups the view shows, from top to bottom. */
    static List<Region> groups(ChatView view) {
        List<Region> groups = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-file-group")) {
            if (shown(node, view)) {
                groups.add((Region) node);
            }
        }
        groups.sort(Comparator.comparingDouble(card -> sceneBounds(card).getMinY()));
        return groups;
    }

    /** The shown card of a group with the title given. */
    static Region group(ChatView view, String title) {
        for (Region card : groups(view)) {
            if (title.equals(title(card))) {
                return card;
            }
        }
        return fail("no group shows " + title + ", the groups: " + groups(view).stream().map(card -> title(card))
                .toList());
    }

    /** The title in a group's header. */
    static String title(Region card) {
        return shownNode(card, ".chat-file-group-title") instanceof Label title ? title.getText()
                : fail("no title shown");
    }

    /** The tiles a group's card shows, row by row, each from left to right. */
    static List<Region> tiles(Region card) {
        List<Region> tiles = new ArrayList<>();
        for (Node node : card.lookupAll(".chat-file-tile")) {
            if (shown(node, card)) {
                tiles.add((Region) node);
            }
        }
        tiles.sort(Comparator.comparingDouble((Region tile) -> Math.round(sceneBounds(tile).getMinY()))
                .thenComparingDouble(tile -> sceneBounds(tile).getMinX()));
        return tiles;
    }

    /** The names the tiles of a group's card show, row by row, each from left to right. */
    static List<String> tileNames(Region card) {
        return tiles(card).stream().map(tile -> ((Label) shownNode(tile, ".chat-file-tile-name")).getText()).toList();
    }
}
