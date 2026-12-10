package org.karthu.fx.chat;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The rows of a room for the chat view's list: its {@linkplain ChatRoom#getMessages() messages}, then the files another
 * device uploads into it, its {@linkplain ChatRoom#getArrivingFiles() arriving files}, then the files the reader sends
 * into it, its {@linkplain ChatRoom#getUploads() uploads}. It follows the three lists of the room change by change
 * through weak listeners, so that the list sees a message that arrives as one row added where it belongs, and the room
 * never holds on to the view. An item the host replaces in one of the lists, such as a message it sets anew at its
 * index once its author is known, it reports as a row replaced by another. {@link #close()} lets go of the room when
 * the view shows another.
 */
final class ConversationRows {

    private final ObservableList<ConversationRow> rows = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages;
    private final ObservableList<ChatArrivingFile> arriving;
    private final ObservableList<ChatFile> uploads;
    /** Learns of a row the rows replaced by another at its index, once the rows hold the new one. */
    private final BiConsumer<ConversationRow, ConversationRow> replaced;
    /**
     * How many rows the messages and the arriving files have, as the rows have followed them: where the next part
     * starts, also while a host's listener of one list changes another before the rows have followed the first.
     */
    private int messageRows;
    private int arrivingRows;
    private final ListChangeListener<ChatMessage> messagesListener =
            change -> messageRows = follow(change, 0, ConversationRow.Message::new);
    private final ListChangeListener<ChatArrivingFile> arrivingListener =
            change -> arrivingRows = follow(change, messageRows, ConversationRow.Arriving::new);
    private final ListChangeListener<ChatFile> uploadsListener =
            change -> follow(change, messageRows + arrivingRows, ConversationRow.Upload::new);
    private final WeakListChangeListener<ChatMessage> weakMessagesListener =
            new WeakListChangeListener<>(messagesListener);
    private final WeakListChangeListener<ChatArrivingFile> weakArrivingListener =
            new WeakListChangeListener<>(arrivingListener);
    private final WeakListChangeListener<ChatFile> weakUploadsListener = new WeakListChangeListener<>(uploadsListener);

    /**
     * The rows of the room's messages, arriving files and uploads as they are now, following them from now on, and
     * telling the consumer of each row replaced by another at its index: the row before, then the row after.
     */
    ConversationRows(ChatRoom room, BiConsumer<ConversationRow, ConversationRow> replaced) {
        this.replaced = replaced;
        messages = room.getMessages();
        arriving = room.getArrivingFiles();
        uploads = room.getUploads();
        rows.addAll(messages.stream().<ConversationRow>map(ConversationRow.Message::new).toList());
        rows.addAll(arriving.stream().<ConversationRow>map(ConversationRow.Arriving::new).toList());
        rows.addAll(uploads.stream().<ConversationRow>map(ConversationRow.Upload::new).toList());
        messageRows = messages.size();
        arrivingRows = arriving.size();
        messages.addListener(weakMessagesListener);
        arriving.addListener(weakArrivingListener);
        uploads.addListener(weakUploadsListener);
    }

    /** The rows: the messages, then the arriving files, then the uploads. */
    ObservableList<ConversationRow> rows() {
        return rows;
    }

    /** No longer follows the room. */
    void close() {
        messages.removeListener(weakMessagesListener);
        arriving.removeListener(weakArrivingListener);
        uploads.removeListener(weakUploadsListener);
    }

    /**
     * Follows a change of one of the room's lists in the rows, its part starting at the index given, and returns the
     * size of the part afterwards. Each item replaced by another at its index it reports once the rows hold the new
     * one.
     */
    private <T> int follow(ListChangeListener.Change<? extends T> change, int start, Function<T, ConversationRow> row) {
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
                if (change.wasReplaced()) {
                    List<? extends T> before = change.getRemoved();
                    List<? extends T> after = change.getAddedSubList();
                    for (int i = 0; i < Math.min(before.size(), after.size()); i++) {
                        replaced.accept(row.apply(before.get(i)), row.apply(after.get(i)));
                    }
                }
            }
        }
        return change.getList().size();
    }
}
