package org.karthu.fx.chat;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;

import java.util.List;
import java.util.function.Function;

/**
 * The rows of a room for the chat view's list: its {@linkplain ChatRoom#getMessages() messages}, then the files the
 * reader sends into it, its {@linkplain ChatRoom#getUploads() uploads}. It follows both lists of the room change by
 * change through weak listeners, so that the list sees a message that arrives as one row added where it belongs, and
 * the room never holds on to the view. {@link #close()} lets go of the room when the view shows another.
 */
final class ConversationRows {

    private final ObservableList<ConversationRow> rows = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages;
    private final ObservableList<ChatFile> uploads;
    private final ListChangeListener<ChatMessage> messagesListener =
            change -> follow(change, 0, ConversationRow.Message::new);
    private final ListChangeListener<ChatFile> uploadsListener = this::followUploads;
    private final WeakListChangeListener<ChatMessage> weakMessagesListener =
            new WeakListChangeListener<>(messagesListener);
    private final WeakListChangeListener<ChatFile> weakUploadsListener = new WeakListChangeListener<>(uploadsListener);

    /** The rows of the room's messages and uploads as they are now, following them from now on. */
    ConversationRows(ChatRoom room) {
        messages = room.getMessages();
        uploads = room.getUploads();
        rows.addAll(messages.stream().<ConversationRow>map(ConversationRow.Message::new).toList());
        rows.addAll(uploads.stream().<ConversationRow>map(ConversationRow.Upload::new).toList());
        messages.addListener(weakMessagesListener);
        uploads.addListener(weakUploadsListener);
    }

    /** The rows: the messages, then the uploads. */
    ObservableList<ConversationRow> rows() {
        return rows;
    }

    /** No longer follows the room. */
    void close() {
        messages.removeListener(weakMessagesListener);
        uploads.removeListener(weakUploadsListener);
    }

    /** Follows a change of the room's uploads in the rows after the messages. */
    private void followUploads(ListChangeListener.Change<? extends ChatFile> change) {
        follow(change, messages.size(), ConversationRow.Upload::new);
    }

    /**
     * Follows a change of one of the room's lists in the rows, its part starting at the index given: the messages at 0,
     * the uploads after the messages. A change of the messages reaches the rows before one of the uploads can, so the
     * messages' part has their size whenever the uploads change.
     */
    private <T> void follow(ListChangeListener.Change<? extends T> change, int start,
                            Function<T, ConversationRow> row) {
        while (change.next()) {
            int from = start + change.getFrom();
            if (change.wasPermutated()) {
                List<ConversationRow> moved = change.getList().subList(change.getFrom(), change.getTo()).stream()
                        .map(row).toList();
                rows.remove(from, start + change.getTo());
                rows.addAll(from, moved);
            } else if (!change.wasUpdated()) {
                if (change.wasRemoved()) {
                    rows.remove(from, from + change.getRemovedSize());
                }
                if (change.wasAdded()) {
                    rows.addAll(from, change.getAddedSubList().stream().map(row).toList());
                }
            }
        }
    }
}
