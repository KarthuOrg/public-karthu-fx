package org.karthu.fx.chat;

/**
 * A row of the chat view's list: a message of the room, a line of its history between the messages, a file another
 * device uploads into it, an arriving file, or a file the reader sends into it, an upload; the list shows the lines
 * among the messages, the arriving files after them and the uploads last. Two rows are equal when they hold the same
 * message, line or file.
 */
sealed interface ConversationRow {

    /** The row of a message of the room. */
    record Message(ChatMessage message) implements ConversationRow {
    }

    /** The row of a line of the room's history, among the messages by its time. */
    record Line(ChatLine line) implements ConversationRow {
    }

    /** The row of a file another device uploads into the room, which is no message yet. */
    record Arriving(ChatArrivingFile file) implements ConversationRow {
    }

    /** The row of a file the reader sends into the room, which is no message yet. */
    record Upload(ChatFile file) implements ConversationRow {
    }
}
