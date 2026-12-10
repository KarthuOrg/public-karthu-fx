package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The rows of a room for the chat view's list: its {@linkplain ChatRoom#getMessages() messages} with its
 * {@linkplain ChatRoom#getLines() lines} among them by time, then the files another device uploads into it, its
 * {@linkplain ChatRoom#getArrivingFiles() arriving files}, then the files the reader sends into it, its
 * {@linkplain ChatRoom#getUploads() uploads}. It follows the room's lists change by change through weak listeners, so
 * that the list sees a message that arrives as one row added where it belongs, and the room never holds on to the
 * view. An item the host replaces in one of the lists, such as a message it sets anew at its index once its author is
 * known, it reports as a row replaced by another. {@link #close()} lets go of the room when the view shows another.
 *
 * <p>A line stands after the messages sent at or before its time and before the first message sent after it, in the
 * messages' order; lines of the same time in the room's order. While the room has older messages, a line older than
 * the oldest loaded message waits, since older messages would come between.
 */
final class ConversationRows {

    private final ObservableList<ConversationRow> rows = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages;
    private final ObservableList<ChatLine> lines;
    private final BooleanProperty hasOlder;
    private final ObservableList<ChatArrivingFile> arriving;
    private final ObservableList<ChatFile> uploads;
    /** Learns of a row the rows replaced by another at its index, once the rows hold the new one. */
    private final BiConsumer<ConversationRow, ConversationRow> replaced;
    /**
     * How many rows the messages with their lines and the arriving files have, as the rows have followed them: where
     * the next part starts, also while a host's listener of one list changes another before the rows have followed the
     * first.
     */
    private int messageRows;
    private int arrivingRows;
    /** How many of the message part's rows are lines, as the rows have followed them. */
    private int lineRows;
    private final ListChangeListener<ChatMessage> messagesListener = this::messagesChanged;
    private final ListChangeListener<ChatLine> linesListener = change -> followMessages();
    private final InvalidationListener hasOlderListener = observable -> followMessages();
    private final ListChangeListener<ChatArrivingFile> arrivingListener =
            change -> arrivingRows = follow(change, messageRows, ConversationRow.Arriving::new);
    private final ListChangeListener<ChatFile> uploadsListener =
            change -> follow(change, messageRows + arrivingRows, ConversationRow.Upload::new);
    private final WeakListChangeListener<ChatMessage> weakMessagesListener =
            new WeakListChangeListener<>(messagesListener);
    private final WeakListChangeListener<ChatLine> weakLinesListener = new WeakListChangeListener<>(linesListener);
    private final WeakInvalidationListener weakHasOlderListener = new WeakInvalidationListener(hasOlderListener);
    private final WeakListChangeListener<ChatArrivingFile> weakArrivingListener =
            new WeakListChangeListener<>(arrivingListener);
    private final WeakListChangeListener<ChatFile> weakUploadsListener = new WeakListChangeListener<>(uploadsListener);

    /**
     * The rows of the room's messages and lines, arriving files and uploads as they are now, following them from now
     * on, and telling the consumer of each row replaced by another at its index: the row before, then the row after.
     */
    ConversationRows(ChatRoom room, BiConsumer<ConversationRow, ConversationRow> replaced) {
        this.replaced = replaced;
        messages = room.getMessages();
        lines = room.getLines();
        hasOlder = room.hasOlderProperty();
        arriving = room.getArrivingFiles();
        uploads = room.getUploads();
        List<ConversationRow> messagePart = messagePart();
        rows.addAll(messagePart);
        rows.addAll(arriving.stream().<ConversationRow>map(ConversationRow.Arriving::new).toList());
        rows.addAll(uploads.stream().<ConversationRow>map(ConversationRow.Upload::new).toList());
        messageRows = messagePart.size();
        lineRows = messagePart.size() - messages.size();
        arrivingRows = arriving.size();
        messages.addListener(weakMessagesListener);
        lines.addListener(weakLinesListener);
        hasOlder.addListener(weakHasOlderListener);
        arriving.addListener(weakArrivingListener);
        uploads.addListener(weakUploadsListener);
    }

    /** The rows: the messages with the lines among them, then the arriving files, then the uploads. */
    ObservableList<ConversationRow> rows() {
        return rows;
    }

    /** No longer follows the room. */
    void close() {
        messages.removeListener(weakMessagesListener);
        lines.removeListener(weakLinesListener);
        hasOlder.removeListener(weakHasOlderListener);
        arriving.removeListener(weakArrivingListener);
        uploads.removeListener(weakUploadsListener);
    }

    /**
     * The room's messages changed: the rows follow, and each message replaced by another at its index the rows report
     * once they hold the new one. While the room has no lines and the rows show none, the message part is the messages
     * row for row, and the rows follow the change step by step, as cheap for a room of thousands as for a short one;
     * otherwise they compare the whole part. So do they when the rows followed the messages already, as when a host's
     * listener of the messages took the last line out before the rows heard of the change.
     */
    private void messagesChanged(ListChangeListener.Change<? extends ChatMessage> change) {
        if (lines.isEmpty() && lineRows == 0 && messageRows == sizeBefore(change)) {
            messageRows = follow(change, 0, ConversationRow.Message::new);
            return;
        }
        followMessages();
        while (change.next()) {
            if (change.wasReplaced() && !change.wasPermutated() && !change.wasUpdated()) {
                List<? extends ChatMessage> before = change.getRemoved();
                List<? extends ChatMessage> after = change.getAddedSubList();
                for (int i = 0; i < Math.min(before.size(), after.size()); i++) {
                    replaced.accept(new ConversationRow.Message(before.get(i)),
                            new ConversationRow.Message(after.get(i)));
                }
            }
        }
    }

    /**
     * Brings the rows of the messages and their lines to what the room holds now, in one change of the rows where the
     * room changed in one place: the rows the part keeps at its start and at its end stay, the rows between are taken
     * out and the new ones put in. A message that arrives is one row added, a page of older ones a block in front.
     */
    private void followMessages() {
        List<ConversationRow> wanted = messagePart();
        List<ConversationRow> now = new ArrayList<>(rows.subList(0, messageRows));
        int same = Math.min(now.size(), wanted.size());
        int start = 0;
        while (start < same && now.get(start).equals(wanted.get(start))) {
            start++;
        }
        int end = 0;
        while (end < same - start && now.get(now.size() - 1 - end).equals(wanted.get(wanted.size() - 1 - end))) {
            end++;
        }
        if (now.size() - end > start) {
            rows.remove(start, now.size() - end);
        }
        if (wanted.size() - end > start) {
            rows.addAll(start, wanted.subList(start, wanted.size() - end));
        }
        messageRows = wanted.size();
        lineRows = wanted.size() - messages.size();
    }

    /** The size the room's messages had before a change. */
    private static int sizeBefore(ListChangeListener.Change<?> change) {
        int size = change.getList().size();
        while (change.next()) {
            size += change.getRemovedSize() - change.getAddedSize();
        }
        change.reset();
        return size;
    }

    /**
     * The rows of the messages, in the room's order, with the lines among them: each line before the first message
     * sent after its time, the rest after the last message. While the room has older messages, the lines older than
     * the oldest loaded message wait.
     */
    private List<ConversationRow> messagePart() {
        List<ConversationRow> part = new ArrayList<>(messages.size() + lines.size());
        if (lines.isEmpty()) {
            for (ChatMessage message : messages) {
                part.add(new ConversationRow.Message(message));
            }
            return part;
        }
        List<ChatLine> byTime = new ArrayList<>(lines);
        byTime.sort(Comparator.comparing(ChatLine::getTime));
        int next = 0;
        if (hasOlder.get()) {
            Instant oldest = messages.isEmpty() ? null : messages.getFirst().getSentAt();
            while (next < byTime.size() && (oldest == null || byTime.get(next).getTime().isBefore(oldest))) {
                next++;
            }
        }
        for (ChatMessage message : messages) {
            while (next < byTime.size() && byTime.get(next).getTime().isBefore(message.getSentAt())) {
                part.add(new ConversationRow.Line(byTime.get(next++)));
            }
            part.add(new ConversationRow.Message(message));
        }
        while (next < byTime.size()) {
            part.add(new ConversationRow.Line(byTime.get(next++)));
        }
        return part;
    }

    /**
     * Follows a change of one of the room's lists of files in the rows, its part starting at the index given, and
     * returns the size of the part afterwards.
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
