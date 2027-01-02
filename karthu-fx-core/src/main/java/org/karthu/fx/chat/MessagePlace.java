package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.VirtualFlow;

import java.util.function.Function;

/**
 * Holds a row of the chat view's list in place, a message or a file: the top of its part of the row, a message's
 * line <i>New messages</i> or else its card, at a distance from the list's top, in every layout until the view lets go
 * of it. The list places its cards by an estimate of their heights, which grows better with every card it measures,
 * and moves them as it does; holding the row keeps it where the reader saw it while older messages of very different
 * heights arrive above it.
 *
 * <p>The view holds the row the reader sees at the top of the list when the room's rows change, before the change
 * reaches the list's cards, the first row whose top the reader sees when a card's height changes in place, and the
 * line <i>New messages</i> at the list's top when a room opens with unread messages.
 * It lets go when the reader scrolls, presses a key or a mouse button in the list.
 */
final class MessagePlace {

    /** How often the list is laid out and scrolled at most in one layout to bring the row to its place. */
    private static final int ROUNDS = 4;

    private final ListView<ConversationRow> list;
    private ConversationRow row;
    private double offset;

    MessagePlace(ListView<ConversationRow> list) {
        this.list = list;
    }

    /** Whether a row is held in place. */
    boolean holding() {
        return row != null;
    }

    /** Holds the row with the top of its part at the distance from the list's top. */
    void hold(ConversationRow row, double offset) {
        this.row = row;
        this.offset = offset;
    }

    /** Holds the row that replaced the row held, at its index and at the same distance, if the row held is replaced. */
    void replace(ConversationRow before, ConversationRow after) {
        if (before.equals(row)) {
            row = after;
        }
    }

    /** Lets go of the row held, if any. */
    void release() {
        row = null;
    }

    /**
     * Whether the list, as its cells lie now, shows its last row whole at its bottom, or every row with room to spare.
     * It answers for the list before a change of its rows reaches the cells.
     */
    static boolean showsNewest(VirtualFlow<?> flow) {
        IndexedCell<?> last = flow.getLastVisibleCell();
        return last == null || last.getIndex() == flow.getCellCount() - 1
                && top(flow, last) + last.getHeight() <= flow.getHeight() + 0.5;
    }

    /**
     * Holds the row the reader sees at the top of the list, the first that reaches into the list, where its part lies
     * now. It reads the cells as they lie, so the view calls it when the room's rows change, before the change reaches
     * the cells.
     */
    void holdTop(VirtualFlow<?> flow) {
        IndexedCell<?> first = flow.getFirstVisibleCell();
        if (first == null) {
            return;
        }
        for (int index = first.getIndex(); flow.getVisibleCell(index) != null; index++) {
            IndexedCell<?> cell = flow.getVisibleCell(index);
            if (top(flow, cell) + cell.getHeight() > 0.5 && cell.getItem() instanceof ConversationRow shown) {
                hold(shown, partTop(flow, cell));
                return;
            }
        }
    }

    /**
     * Holds the first row whose part's top the reader sees, at or below the list's top, where it lies now; the row
     * reaching into the list at the top when none starts in it, as {@link #holdTop(VirtualFlow)} does. A card cut off
     * at the list's top that grows then grows above it, and what the reader reads stays. It reads the cells as they
     * lie, so the view calls it when a card's height changes, before the change reaches the cells.
     */
    void holdFirstInView(VirtualFlow<?> flow) {
        IndexedCell<?> first = flow.getFirstVisibleCell();
        if (first == null) {
            return;
        }
        for (int index = first.getIndex(); flow.getVisibleCell(index) != null; index++) {
            IndexedCell<?> cell = flow.getVisibleCell(index);
            double partTop = partTop(flow, cell);
            if (partTop > flow.getHeight()) {
                break;
            }
            if (partTop >= -0.5 && cell.getItem() instanceof ConversationRow shown) {
                hold(shown, partTop);
                return;
            }
        }
        holdTop(flow);
    }

    /**
     * Brings the row held to its place: lays the list out and scrolls it by the pixels the row lies off, until it lies
     * there or the list cannot scroll further. Lets go of a row the list no longer holds.
     */
    void keep(VirtualFlow<?> flow) {
        if (row == null) {
            return;
        }
        int index = list.getItems().indexOf(row);
        if (index < 0) {
            row = null;
            return;
        }
        for (int round = 0; round < ROUNDS; round++) {
            list.layout();
            IndexedCell<?> cell = flow.getVisibleCell(index);
            if (cell == null) {
                if (round == 0) {
                    flow.scrollToTop(index);
                } else {
                    scrollTowards(flow, index);
                }
                continue;
            }
            double off = partTop(flow, cell) - offset;
            if (Math.abs(off) < 0.5 || flow.scrollPixels(off) == 0) {
                return;
            }
        }
    }

    /**
     * Scrolls by a page towards a row the list does not show though it jumped there. The list jumps by an estimate of
     * its rows' heights, and for a row near its end it may stop just short of it, each time anew. From where the jump
     * ended the pixels of a page reach it. Where the list scrolls by no pixels, as on a touch screen while its bar is
     * hidden, it goes to its end for a row below, and jumps again for one above.
     *
     * @param flow  the list's flow, laid out after the jump
     * @param index the row's index
     */
    private static void scrollTowards(VirtualFlow<?> flow, int index) {
        IndexedCell<?> last = flow.getLastVisibleCell();
        boolean below = last != null && last.getIndex() < index;
        if (last != null && flow.scrollPixels(below ? flow.getHeight() : -flow.getHeight()) != 0) {
            return;
        }
        if (below) {
            flow.setPosition(1);
        } else {
            flow.scrollToTop(index);
        }
    }

    /**
     * Brings a row of a message, or of a group of files, into view and holds it there, as the search does with a hit:
     * where it lies when the spot in it is in view already, and its part of the row too as far as it fits; else with
     * the spot in the middle of the list, as far as the row's part stays whole in view when it fits, and covers the
     * list when it does not.
     *
     * @param spot the node of the row to show, such as the mark of a hit; null, or a node not in the row, for its card
     */
    void reveal(VirtualFlow<?> flow, ConversationRow shownRow, Function<ConversationCell, Node> spot) {
        int index = list.getItems().indexOf(shownRow);
        if (index < 0) {
            return;
        }
        list.layout();
        boolean wasShown = flow.getVisibleCell(index) instanceof ConversationCell;
        if (!wasShown) {
            flow.scrollToTop(index);
            list.layout();
        }
        if (!(flow.getVisibleCell(index) instanceof ConversationCell cell) || cell.bubbleCard() == null) {
            hold(shownRow, 0);
            return;
        }
        double height = flow.getHeight();
        double partTop = partTop(flow, cell);
        double partHeight = top(flow, cell) + cell.getHeight() - partTop;
        Node shown = spot.apply(cell);
        if (shown == null || shown.getScene() == null) {
            shown = cell.bubbleCard();
        }
        Bounds spotBounds = flow.sceneToLocal(shown.localToScene(shown.getLayoutBounds()));
        double spotTop = spotBounds.getMinY();
        double spotBottom = spotBounds.getMaxY();
        boolean partInView = partHeight > height || partTop >= -0.5 && partTop + partHeight <= height + 0.5;
        double offset = partTop;
        if (!wasShown || !partInView || spotTop < -0.5 || spotBottom > height + 0.5) {
            offset = partTop + height / 2 - (spotTop + spotBottom) / 2;
            offset = partHeight <= height ? Math.clamp(offset, 0, height - partHeight)
                    : Math.clamp(offset, height - partHeight, 0);
        }
        hold(shownRow, offset);
        keep(flow);
    }

    /** The top of a row's own part, below the row about older messages, in the flow's coordinates. */
    private static double partTop(VirtualFlow<?> flow, IndexedCell<?> cell) {
        Node part = cell instanceof ConversationCell conversationCell ? conversationCell.rowPart() : null;
        return part == null ? top(flow, cell) : flow.sceneToLocal(part.localToScene(0, 0)).getY();
    }

    /** A node's top in the flow's coordinates. */
    private static double top(VirtualFlow<?> flow, Node node) {
        return flow.sceneToLocal(node.localToScene(0, 0)).getY();
    }
}
