package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatTestHost.wheel;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tileNames;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;
import static org.karthu.fx.chat.ChatViewUploadsTest.decimalPoint;

/**
 * A large group of files as a compact entry, through the chat view's public interface, driven by a small test host in
 * a themed scene that is never shown: above the view's tile limit a group's card shows its header, the line of the
 * current file and the link <i>Show all N files</i>, which unfolds the tiles in a scroll area of at most three rows.
 * The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupSummaryTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the tile limit is 6 by default and goes by a group's count, not by the files there: a member sees"
            + " the summary of a drop of 22 from its first file on; below 0 it counts as 0, and a change shows at once")
    void tileLimit() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFileGroup photos = new ChatFileGroup("anna-1", 22);
        host.share(room, host.anna, "Beach.jpg", today(9, 0), photos);
        ChatFileGroup plans = new ChatFileGroup("ben-1", 6);
        for (String name : List.of("A.pdf", "B.pdf", "C.pdf", "D.pdf", "E.pdf", "F.pdf")) {
            host.share(room, host.ben, name, today(9, 5), plans);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        assertEquals(6, view.getGroupTileLimit());
        Region summary = group(view, "1 of 22 files");
        assertEquals(List.of(), tiles(summary));
        assertEquals("Show all 22 files", link(summary).getText());
        assertNull(currentLine(summary), "the line of the current file of a member's group");
        Region sixFiles = group(view, "6 files");
        assertEquals(6, tiles(sixFiles).size());
        assertNull(link(sixFiles), "a link at the limit");

        view.setGroupTileLimit(-3);
        relayOut(view);

        assertEquals(List.of(), tiles(group(view, "6 files")));
        assertEquals("Show all 6 files", link(group(view, "6 files")).getText());

        view.setGroupTileLimit(30);
        relayOut(view);

        assertEquals(List.of("Beach.jpg"), tileNames(group(view, "1 of 22 files")));
        assertNull(link(group(view, "1 of 22 files")));
        assertEquals(6, tiles(group(view, "6 files")).size());
    }

    @Test
    @DisplayName("above the limit the reader's group shows its header, while a file waits or moves the line of the"
            + " current file with its name and its transfer's state as the upload card states it, and Show all N"
            + " files, but no tiles")
    void summaryOfTheReadersGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 8);
        ChatFile first = host.upload(room, "Projektplan-v3.pdf", 18_000_000,
                new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)), today(10, 0), group);
        for (int place = 1; place < 8; place++) {
            host.upload(room, "File " + place + ".pdf", 1_000, new ChatTransfer.Waiting(place), today(10, 0), group);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        Region card = group(view, "Sending 8 files");
        assertEquals("0/8", ChatViewFileGroupsTest.shownLabel(card, ".chat-file-group-counter"));
        assertEquals("Now: Projektplan-v3.pdf (4.2 MB of 18 MB, 2.5 MB/s, 6 s left)",
                decimalPoint(currentLine(card).getText()));
        assertEquals("Show all 8 files", link(card).getText());
        assertEquals(List.of(), tiles(card));

        first.setTransfer(null);
        host.sent(room, first, today(10, 1));
        settle(view);

        card = group(view, "Sending 8 files");
        assertEquals("Now: File 1.pdf (Waiting, place 1)", currentLine(card).getText(),
                "the next file in the queue while none moves");

        room.getUploads().forEach(file -> file.setTransfer(new ChatTransfer.Done()));
        settle(view);

        card = group(view, "8 files sent");
        assertNull(currentLine(card), "the line of the current file once nothing waits or moves");
        assertEquals("Show all 8 files", link(card).getText());
    }

    @Test
    @DisplayName("Show all unfolds the tiles in a scroll area of at most three rows of tiles and hides the line of the"
            + " current file; Show fewer folds them again")
    void showAllAndShowFewer() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup large = new ChatFileGroup("drop-1", 22);
        host.upload(room, "Photo 1.jpg", 1_000, new ChatTransfer.Moving(500, 1_000, 100, null), today(10, 0), large);
        for (int number = 2; number <= 22; number++) {
            host.upload(room, "Photo " + number + ".jpg", 1_000, new ChatTransfer.Waiting(number - 1), today(10, 0),
                    large);
        }
        ChatFileGroup small = new ChatFileGroup("drop-2", 8);
        for (int number = 1; number <= 8; number++) {
            host.upload(room, "Scan " + number + ".pdf", 1_000, new ChatTransfer.Waiting(21 + number), today(10, 5),
                    small);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Region card = group(view, "Sending 22 files");
        double folded = sceneBounds(card).getHeight();

        link(card).fire();
        relayOut(view);

        card = group(view, "Sending 22 files");
        assertEquals(22, tiles(card).size());
        assertEquals("Show fewer", link(card).getText());
        assertNull(currentLine(card), "the line of the current file beside the tiles");
        double tile = sceneBounds(tiles(card).getFirst()).getHeight();
        Region area = (Region) shownNode(card, ".chat-file-group-scroll");
        assertEquals(3 * tile + 2 * 6, area.getHeight(), 1, "the scroll area's height");
        assertTrue(sceneBounds(card).getHeight() < folded + 3 * tile + 2 * 6 + 40, "the card grew past three rows");

        Region scans = group(view, "Sending 8 files");
        link(scans).fire();
        relayOut(view);

        scans = group(view, "Sending 8 files");
        assertEquals(2 * sceneBounds(tiles(scans).getFirst()).getHeight() + 6,
                ((Region) shownNode(scans, ".chat-file-group-scroll")).getHeight(), 1, "two rows take more room");

        link(group(view, "Sending 22 files")).fire();
        relayOut(view);

        card = group(view, "Sending 22 files");
        assertEquals(List.of(), tiles(card));
        assertEquals("Show all 22 files", link(card).getText());
        assertEquals(folded, sceneBounds(card).getHeight(), 0.5);
        assertEquals(8, tiles(group(view, "Sending 8 files")).size(), "the other group folded with it");
    }

    @Test
    @DisplayName("a group's card keeps its width when it unfolds and folds, at least 380 wide while the row beside the"
            + " avatar has the room, also where a text's bubble would be narrower")
    void widthKeptWhenUnfolding() {
        for (double viewWidth : List.of(800.0, 520.0)) {
            ChatTestHost host = new ChatTestHost();
            ChatRoom room = host.group("Family", host.anna, host.ben);
            ChatFileGroup photos = new ChatFileGroup("anna-1", 8);
            for (int number = 1; number <= 3; number++) {
                host.share(room, host.anna, "Photo " + number + ".jpg", today(9, number), photos);
            }
            host.model.setOpenRoom(room);
            ChatView view = laidOut(host.viewSendingFiles(), viewWidth, 600);
            double folded = bubbleWidth(group(view, "3 of 8 files"));

            link(group(view, "3 of 8 files")).fire();
            relayOut(view);
            double unfolded = bubbleWidth(group(view, "3 of 8 files"));
            link(group(view, "3 of 8 files")).fire();
            relayOut(view);

            assertTrue(folded >= 380, "the folded card " + folded + " wide in a view " + viewWidth + " wide");
            assertEquals(folded, unfolded, 0.5, "the unfolded card in a view " + viewWidth + " wide");
            assertEquals(folded, bubbleWidth(group(view, "3 of 8 files")), 0.5, "the folded card again");
        }
    }

    @Test
    @DisplayName("the view remembers per group whether it is unfolded while it shows the room, also when the list"
            + " reuses the cell as the reader scrolls away and back, and forgets it with another room")
    void unfoldedWhileTheRoomShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatRoom other = host.direct(host.ben);
        host.write(room, host.ben, "Who has the photos?", today(9, 0));
        ChatFileGroup photos = new ChatFileGroup("anna-1", 10);
        for (int number = 1; number <= 10; number++) {
            host.share(room, host.anna, "Photo " + number + ".jpg", today(9, 1), photos);
        }
        for (int minute = 2; minute < 40; minute++) {
            host.write(room, host.ben, "Message " + minute, today(9, minute));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        scrollUntil(view, "10 files", 200);
        link(group(view, "10 files")).fire();
        relayOut(view);

        scrollUntil(view, "Message 39", -200);
        assertTrue(ChatViewFileGroupsTest.groups(view).isEmpty(), "the group still in view");
        scrollUntil(view, "10 files", 200);

        assertEquals(10, tiles(group(view, "10 files")).size(), "folded after scrolling away and back");

        host.model.setOpenRoom(other);
        settle(view);
        host.model.setOpenRoom(room);
        settle(view);
        scrollUntil(view, "10 files", 200);

        assertEquals(List.of(), tiles(group(view, "10 files")), "unfolded after another room");
        assertEquals("Show all 10 files", link(group(view, "10 files")).getText());
    }

    @Test
    @DisplayName("the summary's texts come from ChatTexts and change at once")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 8);
        host.upload(room, "Plan.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();

        texts.setFileGroupCurrentFileText("Jetzt: {0} – {1}");
        texts.setTransferWaitingText("Wartet, Platz {0}");
        texts.setFileGroupShowAllText("Alle {0} Dateien zeigen");
        texts.setFileGroupShowFewerText("Weniger zeigen");

        Region card = group(view, "Sending 8 files");
        assertEquals("Jetzt: Plan.pdf – Wartet, Platz 1", currentLine(card).getText());
        assertEquals("Alle 8 Dateien zeigen", link(card).getText());
        link(card).fire();
        relayOut(view);
        assertEquals("Weniger zeigen", link(group(view, "Sending 8 files")).getText());
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The link of a group's card that unfolds or folds its tiles, null while none shows. */
    static Hyperlink link(Region card) {
        return shownNode(card, ".chat-file-group-toggle") instanceof Hyperlink link ? link : null;
    }

    /** The width of the bubble of a group's card, which holds its header and its tiles. */
    private static double bubbleWidth(Region card) {
        return sceneBounds(shownNode(card, ".chat-bubble")).getWidth();
    }

    /** The line of a group's current file, null while none shows. */
    private static Label currentLine(Region card) {
        return shownNode(card, ".chat-file-group-current") instanceof Label line ? line : null;
    }

    /** Turns the mouse wheel over the list's first card until a card shows the text, at most 30 times. */
    private static void scrollUntil(ChatView view, String text, double delta) {
        for (int step = 0; step < 30 && !cardTexts(view).contains(text); step++) {
            Node first = cards(view).getFirst();
            wheel(first, delta);
            settle(view);
        }
        assertTrue(cardTexts(view).contains(text), "no card shows " + text + ", the cards: " + cardTexts(view));
    }
}
