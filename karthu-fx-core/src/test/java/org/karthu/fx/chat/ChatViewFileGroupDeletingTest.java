package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewDeletingTest.button;
import static org.karthu.fx.chat.ChatViewDeletingTest.buttonTexts;
import static org.karthu.fx.chat.ChatViewDeletingTest.confirmation;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewDeletingTest.shiftPressed;
import static org.karthu.fx.chat.ChatViewFileGroupActionsTest.entry;
import static org.karthu.fx.chat.ChatViewFileGroupActionsTest.headerButton;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tileNames;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;
import static org.karthu.fx.chat.ChatViewLinesTest.rows;

/**
 * Deleting the files of a group dropped together, through the chat view's public interface, driven by a small test host
 * in a themed scene that is never shown: <i>Delete all</i> in the card's menu, <i>Delete</i> in a tile's menu, and what
 * a group shows once members of it are deleted. The view shows its confirmation only in a shown window, so the tests
 * answer it without one. They run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupDeletingTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("Delete all in the menu of the reader's group asks once, Delete these N files for everyone?, also with"
            + " Shift held, and on Delete hands each of the reader's messages of the group not deleted to onDelete")
    void deleteAllAsksOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("me-1", 3);
        ChatMessage a = host.share(room, host.me, "A.pdf", today(9, 0), group);
        ChatMessage b = host.share(room, host.me, "B.pdf", today(9, 1), group);
        ChatMessage c = host.share(room, host.me, "C.pdf", today(9, 2), group);
        b.setDeletedAt(today(9, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        List<ChatMessage> deleted = new ArrayList<>();
        view.setOnDelete(deleted::add);
        Node header = header(group(view, "2 of 3 files sent"));

        shiftPressed(header, MouseButton.SECONDARY);
        ContextMenu menu = rightClick(header);
        assertEquals(List.of("Delete all"), entries(menu));
        entry(menu, "Delete all").fire();

        assertEquals(List.of(), deleted, "not before the confirmation");
        Scene dialog = confirmation(view);
        assertFalse(((Stage) dialog.getWindow()).isShowing(), "a confirmation over a window that does not show");
        assertEquals("Delete files", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Delete these 2 files for everyone?",
                ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Cancel", "Delete"), buttonTexts(dialog));
        assertTrue(button(dialog, "Cancel").isDefaultButton(), "Cancel is the default");
        button(dialog, "Cancel").fire();
        assertEquals(List.of(), deleted, "Cancel cancelled");

        entry(rightClick(header), "Delete all").fire();
        button(confirmation(view), "Delete").fire();

        assertEquals(List.of(a, c), deleted);
        assertNull(view.confirmation(), "answered");
    }

    @Test
    @DisplayName("Delete all only while the group holds a message of the reader not deleted and the view has onDelete;"
            + " it follows the entries the group offers otherwise, set apart by a separator, and for one message asks"
            + " that message's question")
    void deleteAllOnlyForTheReadersMessages() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup received = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "P.pdf", today(9, 0), received);
        host.share(room, host.anna, "Q.pdf", today(9, 1), received);
        ChatFileGroup mine = new ChatFileGroup("drop-1", 2);
        ChatMessage x = host.share(room, host.me, "X.pdf", today(10, 0), mine);
        host.upload(room, "Y.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), mine);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<ChatMessage> deleted = new ArrayList<>();
        view.setOnDelete(deleted::add);

        assertEquals(List.of("Save all..."), entries(rightClick(header(group(view, "2 files")))));
        ContextMenu menu = rightClick(header(group(view, "1 of 2 files sent")));
        assertEquals(List.of("Save all...", "Retry the files not sent", "", "Delete all"), entries(menu));
        entry(menu, "Delete all").fire();
        assertEquals("Delete this message for everyone?",
                ((Label) confirmation(view).getRoot().lookup(".custom-dialog-header-text")).getText(),
                "the question of one message");
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(x), deleted, "the upload is no message");

        view.setOnDelete(null);
        assertEquals(List.of("Save all...", "Retry the files not sent"),
                entries(rightClick(header(group(view, "1 of 2 files sent")))), "without onDelete");
    }

    @Test
    @DisplayName("the menu of a tile of the reader's sent file holds Delete after what it offers, which asks and deletes"
            + " as a message's Delete does; an upload's tile and another member's have none")
    void deleteOneFileOnItsTile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup received = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "P.pdf", today(9, 0), received);
        host.share(room, host.anna, "Q.pdf", today(9, 1), received);
        ChatFileGroup mine = new ChatFileGroup("drop-1", 2);
        ChatMessage x = host.share(room, host.me, "X.pdf", today(10, 0), mine);
        host.upload(room, "Y.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), mine);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<ChatMessage> deleted = new ArrayList<>();
        view.setOnDelete(deleted::add);
        List<Region> tiles = tiles(group(view, "1 of 2 files sent"));

        assertEquals(List.of("Save"), entries(rightClick(tiles(group(view, "2 files")).getFirst())), "another's");
        assertEquals(List.of("Try again", "Close"), entries(rightClick(tiles.get(1))), "an upload's");
        ContextMenu menu = rightClick(tiles.getFirst());
        assertEquals(List.of("Save", "", "Delete"), entries(menu));

        entry(menu, "Delete").fire();
        Scene dialog = confirmation(view);
        assertEquals("Delete this message for everyone?",
                ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        button(dialog, "Delete").fire();

        assertEquals(List.of(x), deleted);
    }

    @Test
    @DisplayName("a deleted member keeps the group's place, shows no tile and no longer counts in the header")
    void deletedMembersLeaveTheTiles() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup received = new ChatFileGroup("anna-1", 3);
        ChatMessage p = host.share(room, host.anna, "P.pdf", today(9, 0), received);
        host.share(room, host.anna, "Q.pdf", today(9, 1), received);
        host.share(room, host.anna, "R.pdf", today(9, 2), received);
        host.write(room, host.anna, "Did you get them?");
        ChatFileGroup mine = new ChatFileGroup("me-1", 2);
        ChatMessage x = host.share(room, host.me, "X.pdf", today(10, 0), mine);
        host.share(room, host.me, "Y.pdf", today(10, 1), mine);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        assertEquals(List.of("3 files", "Did you get them?", "2 files sent"), rows(view));

        p.setDeletedAt(today(11, 0));
        x.setDeletedAt(today(11, 5));
        relayOut(view);

        assertEquals(List.of("2 of 3 files", "Did you get them?", "1 of 2 files sent"), rows(view));
        assertEquals(List.of("Q.pdf", "R.pdf"), tileNames(group(view, "2 of 3 files")));
        assertEquals(List.of("Y.pdf"), tileNames(group(view, "1 of 2 files sent")));
    }

    @Test
    @DisplayName("a group whose members are all deleted, with no upload left, shows the placeholder of a deleted"
            + " message at the last deletion, without header, tiles or menu; an upload left keeps the group")
    void everyMemberDeleted() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup mine = new ChatFileGroup("me-1", 2);
        ChatMessage x = host.share(room, host.me, "X.pdf", today(9, 0), mine);
        ChatMessage y = host.share(room, host.me, "Y.pdf", today(9, 1), mine);
        ChatFileGroup partly = new ChatFileGroup("drop-2", 2);
        ChatMessage z = host.share(room, host.me, "Z.pdf", today(10, 0), partly);
        host.upload(room, "W.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), partly);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        view.setOnDelete(message -> { });

        x.setDeletedAt(today(11, 20));
        y.setDeletedAt(today(11, 5));
        z.setDeletedAt(today(11, 30));
        relayOut(view);

        assertEquals(List.of("Deleted at 11:20", "0 of 2 files sent"), rows(view));
        Region placeholder = card(view, "Deleted at 11:20");
        assertTrue(placeholder.getStyleClass().contains("chat-file-group"), "the group's card");
        assertTrue(shownNode(placeholder, ".chat-bubble").getPseudoClassStates()
                .contains(PseudoClass.getPseudoClass("placeholder")), "the bubble of a placeholder");
        assertNull(shownNode(placeholder, ".chat-file-group-header"), "a header");
        assertEquals(List.of(), tiles(placeholder));
        assertEquals(List.of(), entries(rightClick(shownNode(placeholder, ".chat-bubble"))), "a menu");
        assertEquals(List.of("W.pdf"), tileNames(card(view, "0 of 2 files sent")));
    }

    @Test
    @DisplayName("a deleted file was sent: a group of it and uploads not sent has no close button of its own, while"
            + " the tiles of the uploads keep theirs")
    void deletedFileKeepsTheCloseButtonAway() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("drop-1", 3);
        ChatMessage sent = host.share(room, host.me, "A.pdf", today(10, 0), group);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), group);
        ChatFile cancelled = host.upload(room, "C.pdf", 1_000, new ChatTransfer.Cancelled(), today(10, 0), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        view.setOnDelete(message -> { });

        sent.setDeletedAt(today(11, 0));
        relayOut(view);

        Region card = group(view, "0 of 3 files sent");
        assertNull(headerButton(card, ".chat-file-group-dismiss"), "the card's close button");
        assertEquals(List.of("B.pdf", "C.pdf"), tileNames(card));
        entry(rightClick(tiles(card).get(1)), "Close").fire();
        assertEquals(List.of(cancelled), host.dismissed);
    }

    @Test
    @DisplayName("Delete all and its confirmation take their texts from ChatTexts, following their changes")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup group = new ChatFileGroup("me-1", 2);
        host.share(room, host.me, "A.pdf", today(9, 0), group);
        host.share(room, host.me, "B.pdf", today(9, 1), group);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        view.setOnDelete(message -> { });
        ChatTexts texts = host.model.getTexts();

        texts.setFileGroupDeleteAllText("Alle löschen");
        texts.setFileGroupDeleteAllTitleText("Dateien löschen");
        texts.setFileGroupDeleteAllQuestionText("Diese {0} Dateien für alle löschen?");
        entry(rightClick(header(group(view, "2 files sent"))), "Alle löschen").fire();

        Scene dialog = confirmation(view);
        assertEquals("Dateien löschen", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Diese 2 Dateien für alle löschen?",
                ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The header of a group's card, beside its tiles. */
    private static Node header(Region card) {
        return card.lookup(".chat-file-group-header");
    }
}
