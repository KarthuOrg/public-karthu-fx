package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

import java.util.List;
import java.util.function.Function;

/**
 * What the chat view's list shows and where it stands. The list's rows are the open room's messages and among them by
 * time its lines, its arriving files and its uploads, a group of files sent together in one row
 * ({@link ConversationRows}). A room opens where the reader left
 * off: at the line <i>New messages</i> above the first of its unread messages by others, held at the top of the list,
 * or else at the newest row, the list's last, which every layout then shows at the bottom while the reader follows it,
 * also after their own send, a text's or files'. When the room's rows change, the row the reader sees at the top stays
 * in place ({@link MessagePlace}), or the newest stays at the bottom when the reader saw it there; when the list's
 * height changes, as the bubble of who is typing comes or goes, the newest stays at the bottom when the reader saw it
 * there also over a row held, such as the line <i>New messages</i>. When a card's height changes in place, as its
 * message's content or note changes, the newest stays at the bottom when the reader saw it there, and otherwise the
 * first row whose top the reader sees stays in place, so that a card cut off at the list's top grows above it; a row
 * held stays held. The search's current hit is brought into view and held. The reader scrolling, pressing a key or a
 * mouse button in the list lets go of all of this.
 */
final class ConversationScroll {

    /** How often the list is laid out and scrolled at most in one layout to show the newest row at its bottom. */
    private static final int NEWEST_ROUNDS = 4;

    private final ChatView view;
    private final ListView<ConversationRow> messages;
    private final OlderMessages older;
    private final MessagePlace place;
    private final ListChangeListener<ConversationRow> rowsListener = change -> rowsChange();
    /** The rows of the room shown; null while no room is open. */
    private ConversationRows rows;
    /** The messages of the room shown; null while no room is open. */
    private List<ChatMessage> roomMessages;
    /**
     * The row with the line <i>New messages</i> above it, a message's or a group's, from the opening of its room on;
     * null for none.
     */
    private final ReadOnlyObjectWrapper<ConversationRow> unreadLine;
    /**
     * The unread messages the open room had when it opened or the reader returned to it, while its line waits to be
     * placed; 0 once placed.
     */
    private int unreadToPlace;

    /**
     * Whether the line waits to be placed after a return of a reader who had scrolled up: it then goes above what
     * arrived without moving the list.
     */
    private boolean lineWithoutMove;

    /**
     * Whether every layout shows the newest row at the bottom, until the reader scrolls, presses a key or a mouse
     * button in the list: from the opening of a room without unread messages, from a change of the room's rows while
     * the reader saw the newest whole at the bottom, and after the reader's own send.
     */
    private boolean followNewest;

    /**
     * Whether the reader sent a text in the open room since it opened: the line <i>New messages</i> then goes in
     * without pulling the view away from the newest message, also when the room's messages arrive after the send.
     */
    private boolean sentSinceOpen;

    /**
     * Fills the view's list with the rows of the room the view opens, watches it, whose moves by the reader let go of
     * where it stands, and asks older messages for it.
     */
    ConversationScroll(ChatView view, ListView<ConversationRow> messages, OlderMessages older) {
        this.view = view;
        this.messages = messages;
        this.older = older;
        place = new MessagePlace(messages);
        unreadLine = new ReadOnlyObjectWrapper<>(view, "unreadLine");
        messages.addEventFilter(ScrollEvent.SCROLL, event -> readerMoves());
        messages.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> readerMoves());
        messages.addEventFilter(KeyEvent.KEY_PRESSED, event -> readerMoves());
        messages.heightProperty().addListener((observable, before, now) -> listResized(before.doubleValue()));
    }

    /**
     * The list got another height in the layout of its parent, after the view's own layout placed what it shows, as
     * when the bubble of who is typing comes below it or the window changes its size: while the view follows the newest
     * row it shows it at the bottom of the new height at once. A conversation that fitted the list and no longer does
     * would else stay at its top, with the newest message cut off, since the view lays out again only when something
     * asks it to. The list's first height is none of this.
     */
    private void listResized(double before) {
        if (before > 0 && followNewest && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            showNewest(flow);
        }
    }

    /** The row with the line <i>New messages</i> above it, a message's or a group's; null for none. */
    ReadOnlyObjectProperty<ConversationRow> unreadLineProperty() {
        return unreadLine.getReadOnlyProperty();
    }

    /**
     * Opens a room where the reader left off: with the unread messages the room had when it opened, at the line <i>New
     * messages</i>, which the next layout places once the room has messages; without, at the newest row. Shows the
     * room's rows in the list and watches them, and no longer those of the room shown before.
     */
    void open(ChatRoom room) {
        if (rows != null) {
            rows.close();
        }
        rows = room == null ? null : new ConversationRows(room, this::rowReplaced);
        roomMessages = room == null ? null : room.getMessages();
        if (rows != null) {
            // Before the list's own listener, so that the view reads the cells as the reader saw them.
            rows.rows().addListener(rowsListener);
        }
        messages.setItems(rows == null ? FXCollections.emptyObservableList() : rows.rows());
        place.release();
        unreadLine.set(null);
        unreadToPlace = room == null ? 0 : view.getModel().unreadAtOpen();
        followNewest = room != null && unreadToPlace <= 0;
        sentSinceOpen = false;
        lineWithoutMove = false;
    }

    /**
     * The reader returns to the open room: with the unread messages the model read at the return, the line <i>New
     * messages</i> goes above the first of what others wrote meanwhile in the next layout. When the list showed its
     * newest row, it goes to the line as at the opening; else it holds the row the reader sees at its top. Nothing
     * unread leaves the line and the list as they were.
     */
    void readerReturns() {
        int unread = view.getModel().unreadAtOpen();
        if (rows == null || unread <= 0) {
            return;
        }
        VirtualFlow<?> flow = messages.lookup(".virtual-flow") instanceof VirtualFlow<?> shown ? shown : null;
        boolean atTheEnd = followNewest || flow == null || MessagePlace.showsNewest(flow);
        unreadToPlace = unread;
        sentSinceOpen = false;
        lineWithoutMove = !atTheEnd;
        if (!atTheEnd && !place.holding()) {
            place.holdTop(flow);
        }
        view.requestLayout();
    }

    /**
     * In the view's layout: places the line <i>New messages</i> of a room that opened with unread messages and, once
     * the list has its skin, shows the newest row at the bottom while the view follows it or else the row it holds in
     * place, and asks for older messages when the list shows a part near its top.
     */
    void layout() {
        placeTheLine();
        if (messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            place(flow);
            older.check(flow);
        }
    }

    /**
     * Shows the newest row at the bottom of the list again and keeps it there, as after opening a room, until the
     * reader scrolls, presses a key or a mouse button in the list.
     */
    void followNewestAgain() {
        followNewest = view.getModel().getOpenRoom() != null;
        sentSinceOpen = followNewest;
        view.requestLayout();
    }

    /**
     * Brings the card of the search's current hit into view, a message's or the card of the group its file belongs to,
     * with its mark in the middle of the list unless it is in view already, and holds it there until the reader moves,
     * also while older messages arrive above it.
     */
    void reveal(ChatMessage message) {
        reveal(message, ConversationCell::searchMark);
    }

    /**
     * Brings the card of a message, or of the group its file belongs to, into view, in the middle of the list unless it
     * is wholly in view already, and holds it there until the reader moves, as the jump from a quote to its original
     * does.
     *
     * @return the row of the card, null while the open room shows none of the message
     */
    ConversationRow revealCard(ChatMessage message) {
        return reveal(message, cell -> null);
    }

    /** Brings the card of a message into view with a spot of it, and returns its row, null for none. */
    private ConversationRow reveal(ChatMessage message, Function<ConversationCell, Node> spot) {
        ConversationRow row = rows == null ? null : rows.rowOf(message);
        if (messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            followNewest = false;
            place.release();
            if (row != null) {
                place.reveal(flow, row, spot);
            }
        }
        return row;
    }

    /**
     * Places the line <i>New messages</i> above the first of the open room's last unread messages written by others, a
     * group of files counted as one, once the room has messages, and holds it at the top of the list. It does so in a
     * layout, after the host put all the messages it had at hand into the room. Without a message by others the room
     * opens at the newest, and after the reader's own send it stays there. After the return of a reader who had
     * scrolled up, the line goes in without moving the list; without a message by others there it stays where it
     * was.
     */
    private void placeTheLine() {
        if (unreadToPlace <= 0 || roomMessages == null || roomMessages.isEmpty()) {
            return;
        }
        ConversationRow first = firstUnread(rows.rows(), unreadToPlace);
        unreadToPlace = 0;
        boolean withoutMove = lineWithoutMove;
        lineWithoutMove = false;
        if (first != null) {
            unreadLine.set(first);
        }
        if (withoutMove) {
            return;
        }
        if (first == null || sentSinceOpen) {
            followNewest = true;
        } else {
            followNewest = false;
            place.hold(first, 0);
        }
    }

    /**
     * The row of the first of the last messages written by others that are not deleted, as many as the count; the
     * oldest loaded one of them when fewer are loaded; null when none is. The walk counts the rows as the host counts
     * its unread messages: a group of files as one message where its row stands, at its first file, and a deleted
     * message as no unread one, so it passes over the deleted ones and over a group without a file of others that is
     * not deleted.
     */
    private ConversationRow firstUnread(List<ConversationRow> loaded, int count) {
        ConversationRow first = null;
        int found = 0;
        for (int i = loaded.size() - 1; i >= 0 && found < count; i--) {
            ConversationRow row = loaded.get(i);
            if (countsAsUnread(row)) {
                first = row;
                found++;
            }
        }
        return first;
    }

    /**
     * Whether a row counts as one message the host may count as unread: a message of another that is not deleted, or a
     * group of files that holds one.
     */
    private boolean countsAsUnread(ConversationRow row) {
        return switch (row) {
            case ConversationRow.Message(ChatMessage message) -> byOthers(message);
            case ConversationRow.Group group -> group.holdsMessageBy(author -> !view.getModel().isReader(author));
            default -> false;
        };
    }

    /** Whether a message was written by another than the reader and is not deleted. */
    private boolean byOthers(ChatMessage message) {
        return !view.getModel().isReader(message.getAuthor()) && message.getDeletedAt() == null;
    }

    /**
     * The host replaced a row of the open room by another at its index, as a message it sets anew once something fixed
     * of it changed, such as its author once a key arrives: the line <i>New messages</i> and the place held go with
     * it to the replacement.
     */
    private void rowReplaced(ConversationRow before, ConversationRow after) {
        if (before.equals(unreadLine.get())) {
            unreadLine.set(after);
        }
        place.replace(before, after);
    }

    /** Shows the newest row at the bottom while the view follows it, else the row it holds in place. */
    private void place(VirtualFlow<?> flow) {
        if (followNewest) {
            place.release();
            showNewest(flow);
        } else {
            place.keep(flow);
        }
    }

    /**
     * The reader scrolls, presses a key or a mouse button in the list: the view lets go of the place it held, after it
     * brought the list there once more, so the reader's move starts from what they saw.
     */
    private void readerMoves() {
        if ((followNewest || place.holding()) && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            place(flow);
        }
        followNewest = false;
        place.release();
        older.arm();
    }

    /**
     * The open room's rows change, its messages or its files, before the change reaches the list's cells: unless the
     * view follows the newest row or holds one already, it holds the row the reader sees at the top in place, or
     * follows the newest when the list shows it whole at its bottom.
     */
    private void rowsChange() {
        older.arm();
        if (!followNewest && !place.holding() && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            if (MessagePlace.showsNewest(flow)) {
                followNewest = true;
            } else {
                place.holdTop(flow);
            }
        }
        view.requestLayout();
    }

    /**
     * A card of the open room changes its height in place, as its message's content or note changes, before the change
     * reaches the list's cells: unless the view follows the newest row or holds one already, such as the line <i>New
     * messages</i> or the search's current hit, it follows the newest when the list shows it whole at its bottom, and
     * else holds the first row whose top the reader sees in place, so that a card cut off at the list's top grows
     * above it rather than push down what the reader reads.
     */
    void cardChanges() {
        if (!followNewest && !place.holding() && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            if (MessagePlace.showsNewest(flow)) {
                followNewest = true;
            } else {
                place.holdFirstInView(flow);
            }
        }
        view.requestLayout();
    }

    /**
     * Keeps what the reader sees before the list's height changes, as when the bubble of who is typing comes or goes
     * below it: a reader who sees the newest row whole at the bottom keeps seeing it there, also while the view holds a
     * row, such as the line <i>New messages</i> of a room that opened with all of it in view; a reader further up keeps
     * the row at the top in place, unless the view holds one already.
     */
    void heightChanges() {
        if (!followNewest && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            if (MessagePlace.showsNewest(flow)) {
                followNewest = true;
                place.release();
            } else if (!place.holding()) {
                place.holdTop(flow);
            }
        }
        view.requestLayout();
    }

    /**
     * Shows the newest row whole at the bottom of the list, the list's last row. The list places its cards by an
     * estimate of their heights, which grows better with every card it lays out, and moves them again as it does; so
     * the view lays out the list and scrolls it by the pixels the newest card's bottom lies off the list's, until it
     * lies there or the list cannot scroll further, and does so again in every layout while it follows the newest row.
     */
    private void showNewest(VirtualFlow<?> flow) {
        int newest = messages.getItems().size() - 1;
        if (newest < 0) {
            return;
        }
        if (flow.getVisibleCell(newest) == null) {
            messages.scrollTo(newest);
        }
        for (int round = 0; round < NEWEST_ROUNDS; round++) {
            messages.layout();
            IndexedCell<?> cell = flow.getVisibleCell(newest);
            if (cell == null) {
                // The list jumps by an estimate of its rows' heights, and may stop short of its last row, each time
                // anew, so that a new message would stay out of sight below the list. Its end is where the row lies.
                flow.setPosition(1);
                continue;
            }
            double bottom = flow.sceneToLocal(cell.localToScene(0, cell.getHeight())).getY();
            double off = bottom - flow.getHeight();
            if (Math.abs(off) < 0.5 || flow.scrollPixels(off) == 0) {
                return;
            }
        }
    }
}
