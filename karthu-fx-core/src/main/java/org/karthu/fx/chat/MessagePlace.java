package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.VirtualFlow;

import java.util.function.Function;

/**
 * Holds a message of the chat view's list in place: the top of its part of the row, its line <i>New messages</i> or
 * else its card, at a distance from the list's top, in every layout until the view lets go of it. The list places its
 * cards by an estimate of their heights, which grows better with every card it measures, and moves them as it does;
 * holding the message keeps it where the reader saw it while older messages of very different heights arrive above it.
 *
 * <p>The view holds the message the reader sees at the top of the list when the room's messages change, before the
 * change reaches the list's cards, and the line <i>New messages</i> at the list's top when a room opens with unread
 * messages. It lets go when the reader scrolls, presses a key or a mouse button in the list.
 */
final class MessagePlace {

    /** How often the list is laid out and scrolled at most in one layout to bring the message to its place. */
    private static final int ROUNDS = 4;

    private final ListView<ChatMessage> list;
    private ChatMessage message;
    private double offset;

    MessagePlace(ListView<ChatMessage> list) {
        this.list = list;
    }

    /** Whether a message is held in place. */
    boolean holding() {
        return message != null;
    }

    /** Holds the message with the top of its part of the row at the distance from the list's top. */
    void hold(ChatMessage message, double offset) {
        this.message = message;
        this.offset = offset;
    }

    /** Lets go of the message held, if any. */
    void release() {
        message = null;
    }

    /**
     * Whether the list, as its cells lie now, shows its newest message whole at its bottom, or every message with room
     * to spare. It answers for the list before a change of its messages reaches the cells.
     */
    static boolean showsNewest(VirtualFlow<?> flow) {
        IndexedCell<?> last = flow.getLastVisibleCell();
        return last == null || last.getIndex() == flow.getCellCount() - 1
                && top(flow, last) + last.getHeight() <= flow.getHeight() + 0.5;
    }

    /**
     * Holds the message the reader sees at the top of the list, the first whose row reaches into the list, where its
     * part of the row lies now. It reads the cells as they lie, so the view calls it when the room's messages change,
     * before the change reaches the cells.
     */
    void holdTop(VirtualFlow<?> flow) {
        IndexedCell<?> first = flow.getFirstVisibleCell();
        if (first == null) {
            return;
        }
        for (int index = first.getIndex(); flow.getVisibleCell(index) != null; index++) {
            IndexedCell<?> cell = flow.getVisibleCell(index);
            if (top(flow, cell) + cell.getHeight() > 0.5 && cell.getItem() instanceof ChatMessage shown) {
                hold(shown, messageTop(flow, cell));
                return;
            }
        }
    }

    /**
     * Brings the message held to its place: lays the list out and scrolls it by the pixels the message lies off,
     * until it lies there or the list cannot scroll further. Lets go of a message the list no longer holds.
     */
    void keep(VirtualFlow<?> flow) {
        if (message == null) {
            return;
        }
        int index = list.getItems().indexOf(message);
        if (index < 0) {
            message = null;
            return;
        }
        for (int round = 0; round < ROUNDS; round++) {
            list.layout();
            IndexedCell<?> cell = flow.getVisibleCell(index);
            if (cell == null) {
                flow.scrollToTop(index);
                continue;
            }
            double off = messageTop(flow, cell) - offset;
            if (Math.abs(off) < 0.5 || flow.scrollPixels(off) == 0) {
                return;
            }
        }
    }

    /**
     * Brings a message into view and holds it there, as the search does with a hit: where it lies when the spot in it
     * is in view already, and its part of the row too as far as it fits; else with the spot in the middle of the list,
     * as far as the message's part stays whole in view when it fits, and covers the list when it does not.
     *
     * @param spot the node of the row to show, such as the mark of a hit; null, or a node not in the row, for its card
     */
    void reveal(VirtualFlow<?> flow, ChatMessage message, Function<MessageCell, Node> spot) {
        int index = list.getItems().indexOf(message);
        if (index < 0) {
            return;
        }
        list.layout();
        boolean wasShown = flow.getVisibleCell(index) instanceof MessageCell;
        if (!wasShown) {
            flow.scrollToTop(index);
            list.layout();
        }
        if (!(flow.getVisibleCell(index) instanceof MessageCell cell)) {
            hold(message, 0);
            return;
        }
        double height = flow.getHeight();
        double partTop = messageTop(flow, cell);
        double partHeight = top(flow, cell) + cell.getHeight() - partTop;
        Node shown = spot.apply(cell);
        if (shown == null || shown.getScene() == null) {
            shown = cell.card();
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
        hold(message, offset);
        keep(flow);
    }

    /** The top of a row's part of its message, below the row about older messages, in the flow's coordinates. */
    private static double messageTop(VirtualFlow<?> flow, IndexedCell<?> cell) {
        Node part = cell instanceof MessageCell messageCell ? messageCell.messagePart() : null;
        return part == null ? top(flow, cell) : flow.sceneToLocal(part.localToScene(0, 0)).getY();
    }

    /** A node's top in the flow's coordinates. */
    private static double top(VirtualFlow<?> flow, Node node) {
        return flow.sceneToLocal(node.localToScene(0, 0)).getY();
    }
}
