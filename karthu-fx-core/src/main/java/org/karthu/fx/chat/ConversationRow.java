package org.karthu.fx.chat;

import java.time.Instant;
import java.util.List;

/**
 * A row of the chat view's list: a message of the room, a line of its history between the messages, a file another
 * device uploads into it, an arriving file, a file the reader sends into it, an upload, or the messages and uploads of
 * a group of files dropped together; the list shows the lines, the arriving files and the uploads among the messages
 * by their times. Two rows are equal when they hold the same message, line or file, or the same group.
 */
sealed interface ConversationRow {

    /** The row of a message of the room. */
    record Message(ChatMessage message) implements ConversationRow {
    }

    /** The row of a line of the room's history, among the messages by its time. */
    record Line(ChatLine line) implements ConversationRow {
    }

    /**
     * The row of a file another device uploads into the room, which is no message yet, among the messages by the time
     * its upload was announced.
     */
    record Arriving(ChatArrivingFile file) implements ConversationRow {
    }

    /** The row of a file the reader sends into the room, which is no message yet, among the messages by its time. */
    record Upload(ChatFile file) implements ConversationRow {
    }

    /**
     * The row of a group of files dropped together: every message and upload of the room whose file has a group of
     * this id, in one row where the group's earliest member stands. Two rows of a group are equal when they hold the
     * same group id, whatever members they show, so that the row stays the same row while its members come and go.
     *
     * @param group     the group of the earliest member, whose count the card shows
     * @param sender    who sends the group: the earliest member's author, or the reader for an upload
     * @param time      the earliest member's time: its message's, or for an upload, and a message at its upload's
     *                  place, the time the reader dropped it
     * @param members   the group's messages and uploads, as rows: the messages the view did not see as uploads first,
     *                  in the room's order, then the uploads and the messages at their uploads' places, by those places
     * @param fromHere  whether the reader sends the group from this device, as far as the view saw: it holds an upload,
     *                  or a message at its upload's place
     */
    record Group(ChatFileGroup group, ChatPerson sender, Instant time, List<ConversationRow> members, boolean fromHere)
            implements ConversationRow {

        /** Whether the other row is of the same group and shows the same, its members among it. */
        boolean showsSame(Group other) {
            return group.equals(other.group) && sender == other.sender && time.equals(other.time)
                    && members.equals(other.members) && fromHere == other.fromHere;
        }

        /** Equal to a row of a group of the same id. */
        @Override
        public boolean equals(Object other) {
            return other instanceof Group row && group.id().equals(row.group.id());
        }

        @Override
        public int hashCode() {
            return group.id().hashCode();
        }
    }
}
