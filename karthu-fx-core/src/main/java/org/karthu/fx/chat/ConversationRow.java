package org.karthu.fx.chat;

/**
 * A row of the chat view's list: a message of the room, or a file the reader sends into it, an upload, which the list
 * shows after the messages. Two rows are equal when they hold the same message or the same upload.
 */
sealed interface ConversationRow {

    /** The row of a message of the room. */
    record Message(ChatMessage message) implements ConversationRow {
    }

    /** The row of a file the reader sends into the room, which is no message yet. */
    record Upload(ChatFile file) implements ConversationRow {
    }
}
