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
 * The rows of a room for the chat view's list: its {@linkplain ChatRoom#getMessages() messages} in the room's order,
 * and among them by time its {@linkplain ChatRoom#getLines() lines}, the files another device uploads into it, its
 * {@linkplain ChatRoom#getArrivingFiles() arriving files}, and the files the reader sends into it, its
 * {@linkplain ChatRoom#getUploads() uploads}. It follows the room's lists change by change through weak listeners, so
 * that the list sees a message that arrives as one row added where it belongs, and the room never holds on to the
 * view. An item the host replaces in one of the lists, such as a message it sets anew at its index once its author is
 * known, it reports as a row replaced by another. {@link #close()} lets go of the room when the view shows another.
 *
 * <p>A line, an arriving file and an upload stand after the messages sent at or before their time and before the first
 * message sent after it, in the messages' order: a line by its time, an arriving file by the time its upload was
 * announced, an upload by the time the reader dropped it, its file's {@linkplain ChatFile#getSharedAt() time shared}.
 * Rows of the same time stand lines first, then arriving files, then uploads, each in its list's order. While the room
 * has older messages, a line older than the oldest loaded message waits, since older messages would come between; a
 * file is no part of the room's history and never waits, so one older than the oldest loaded message stands first.
 */
final class ConversationRows {

    /** The kinds of the rows placed by time, in the order rows of the same time stand. */
    private static final int LINE = 0;
    private static final int ARRIVING = 1;
    private static final int UPLOAD = 2;

    /** The order of the rows placed by time: by time, then lines, arriving files and uploads, then in their list. */
    private static final Comparator<Placed> BY_PLACE = Comparator.comparing(Placed::time)
            .thenComparingInt(Placed::kind).thenComparingInt(Placed::order);

    private final ObservableList<ConversationRow> rows = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages;
    private final ObservableList<ChatLine> lines;
    private final BooleanProperty hasOlder;
    private final ObservableList<ChatArrivingFile> arriving;
    private final ObservableList<ChatFile> uploads;
    /** Learns of a row the rows replaced by another at its index, once the rows hold the new one. */
    private final BiConsumer<ConversationRow, ConversationRow> replaced;
    /**
     * Whether the rows are the room's messages row for row, as the rows have followed them: no line and no file that
     * is no message yet among them.
     */
    private boolean onlyMessages;
    private final ListChangeListener<ChatMessage> messagesListener = this::messagesChanged;
    private final ListChangeListener<ChatLine> linesListener = change -> follow();
    private final InvalidationListener hasOlderListener = observable -> follow();
    private final ListChangeListener<ChatArrivingFile> arrivingListener =
            change -> filesChanged(change, ConversationRow.Arriving::new);
    private final ListChangeListener<ChatFile> uploadsListener =
            change -> filesChanged(change, ConversationRow.Upload::new);
    private final WeakListChangeListener<ChatMessage> weakMessagesListener =
            new WeakListChangeListener<>(messagesListener);
    private final WeakListChangeListener<ChatLine> weakLinesListener = new WeakListChangeListener<>(linesListener);
    private final WeakInvalidationListener weakHasOlderListener = new WeakInvalidationListener(hasOlderListener);
    private final WeakListChangeListener<ChatArrivingFile> weakArrivingListener =
            new WeakListChangeListener<>(arrivingListener);
    private final WeakListChangeListener<ChatFile> weakUploadsListener = new WeakListChangeListener<>(uploadsListener);

    /**
     * The rows of the room's messages, lines, arriving files and uploads as they are now, following them from now on,
     * and telling the consumer of each row replaced by another at its index: the row before, then the row after.
     */
    ConversationRows(ChatRoom room, BiConsumer<ConversationRow, ConversationRow> replaced) {
        this.replaced = replaced;
        messages = room.getMessages();
        lines = room.getLines();
        hasOlder = room.hasOlderProperty();
        arriving = room.getArrivingFiles();
        uploads = room.getUploads();
        follow();
        messages.addListener(weakMessagesListener);
        lines.addListener(weakLinesListener);
        hasOlder.addListener(weakHasOlderListener);
        arriving.addListener(weakArrivingListener);
        uploads.addListener(weakUploadsListener);
    }

    /** The rows: the messages with the lines, the arriving files and the uploads among them. */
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
     * once they hold the new one. While the rows are the messages row for row and the room has nothing to place among
     * them, the rows follow the change step by step, as cheap for a room of thousands as for a short one; otherwise
     * they compare the whole list. So do they when the rows followed the messages already, as when a host's listener
     * of the messages took the last line out before the rows heard of the change.
     */
    private void messagesChanged(ListChangeListener.Change<? extends ChatMessage> change) {
        if (onlyMessages && rows.size() == sizeBefore(change) && lines.isEmpty() && arriving.isEmpty()
                && uploads.isEmpty()) {
            followStepByStep(change);
            return;
        }
        follow();
        reportReplaced(change, ConversationRow.Message::new);
    }

    /**
     * One of the room's lists of files changed: the rows follow, and each file replaced by another at its index the
     * rows report once they hold the new one.
     */
    private <T> void filesChanged(ListChangeListener.Change<? extends T> change, Function<T, ConversationRow> row) {
        follow();
        reportReplaced(change, row);
    }

    /**
     * Brings the rows to what the room holds now, in one change of the rows where the room changed in one place: the
     * rows the list keeps at its start and at its end stay, the rows between are taken out and the new ones put in. A
     * message that arrives is one row added, a page of older ones a block in front.
     */
    private void follow() {
        List<Placed> placed = placed();
        List<ConversationRow> wanted = merged(placed);
        int same = Math.min(rows.size(), wanted.size());
        int start = 0;
        while (start < same && rows.get(start).equals(wanted.get(start))) {
            start++;
        }
        int end = 0;
        while (end < same - start
                && rows.get(rows.size() - 1 - end).equals(wanted.get(wanted.size() - 1 - end))) {
            end++;
        }
        if (rows.size() - end > start) {
            rows.remove(start, rows.size() - end);
        }
        if (wanted.size() - end > start) {
            rows.addAll(start, wanted.subList(start, wanted.size() - end));
        }
        onlyMessages = placed.isEmpty();
    }

    /**
     * The rows placed among the messages by time, in their order: the lines that do not wait, the arriving files and
     * the uploads. While the room has older messages, the lines older than the oldest loaded message wait.
     */
    private List<Placed> placed() {
        List<Placed> placed = new ArrayList<>(lines.size() + arriving.size() + uploads.size());
        Instant oldest = messages.isEmpty() ? null : messages.getFirst().getSentAt();
        for (int i = 0; i < lines.size(); i++) {
            ChatLine line = lines.get(i);
            if (!hasOlder.get() || oldest != null && !line.getTime().isBefore(oldest)) {
                placed.add(new Placed(line.getTime(), LINE, i, new ConversationRow.Line(line)));
            }
        }
        for (int i = 0; i < arriving.size(); i++) {
            ChatArrivingFile file = arriving.get(i);
            placed.add(new Placed(file.getAnnouncedAt(), ARRIVING, i, new ConversationRow.Arriving(file)));
        }
        for (int i = 0; i < uploads.size(); i++) {
            ChatFile file = uploads.get(i);
            placed.add(new Placed(file.getSharedAt(), UPLOAD, i, new ConversationRow.Upload(file)));
        }
        placed.sort(BY_PLACE);
        return placed;
    }

    /**
     * The rows of the messages, in the room's order, with the rows placed by time among them: each before the first
     * message sent after its time, the rest after the last message.
     */
    private List<ConversationRow> merged(List<Placed> placed) {
        List<ConversationRow> merged = new ArrayList<>(messages.size() + placed.size());
        int next = 0;
        for (ChatMessage message : messages) {
            while (next < placed.size() && placed.get(next).time().isBefore(message.getSentAt())) {
                merged.add(placed.get(next++).row());
            }
            merged.add(new ConversationRow.Message(message));
        }
        while (next < placed.size()) {
            merged.add(placed.get(next++).row());
        }
        return merged;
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
     * Follows a change of the room's messages step by step in rows that are the messages row for row, and reports each
     * message replaced by another at its index.
     */
    private void followStepByStep(ListChangeListener.Change<? extends ChatMessage> change) {
        while (change.next()) {
            int from = change.getFrom();
            if (change.wasPermutated()) {
                List<ConversationRow> moved = change.getList().subList(from, change.getTo()).stream()
                        .<ConversationRow>map(ConversationRow.Message::new).toList();
                rows.remove(from, change.getTo());
                rows.addAll(from, moved);
            } else if (!change.wasUpdated()) {
                if (change.wasRemoved()) {
                    rows.remove(from, from + change.getRemovedSize());
                }
                if (change.wasAdded()) {
                    rows.addAll(from, change.getAddedSubList().stream()
                            .<ConversationRow>map(ConversationRow.Message::new).toList());
                }
            }
        }
        change.reset();
        reportReplaced(change, ConversationRow.Message::new);
    }

    /** Reports each item a change of one of the room's lists replaced by another at its index, as rows. */
    private <T> void reportReplaced(ListChangeListener.Change<? extends T> change, Function<T, ConversationRow> row) {
        while (change.next()) {
            if (change.wasReplaced() && !change.wasPermutated() && !change.wasUpdated()) {
                List<? extends T> before = change.getRemoved();
                List<? extends T> after = change.getAddedSubList();
                for (int i = 0; i < Math.min(before.size(), after.size()); i++) {
                    replaced.accept(row.apply(before.get(i)), row.apply(after.get(i)));
                }
            }
        }
    }

    /**
     * A row placed among the messages by time: its time, its kind, which orders rows of the same time, and its index in
     * its list, which orders those of one kind.
     */
    private record Placed(Instant time, int kind, int order, ConversationRow row) {
    }
}
