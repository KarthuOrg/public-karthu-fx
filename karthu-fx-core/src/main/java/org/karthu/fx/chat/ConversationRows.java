package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import org.karthu.fx.chat.ConversationRow.Member;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The rows of a room for the chat view's list: its {@linkplain ChatRoom#getMessages() messages} in the room's order,
 * and among them by time its {@linkplain ChatRoom#getLines() lines}, the files another device uploads into it, its
 * {@linkplain ChatRoom#getArrivingFiles() arriving files}, and the files the reader sends into it, its
 * {@linkplain ChatRoom#getUploads() uploads}; the messages and uploads of a group of files dropped together folded into
 * one row. It follows the room's lists change by change through weak listeners, so
 * that the list sees a message that arrives as one row added where it belongs, and the room never holds on to the
 * view. An item the host replaces in one of the lists, such as a message it sets anew at its index once its author is
 * known, it reports as a row replaced by another. {@link #close()} lets go of the room when the view shows another.
 *
 * <p>A line, an arriving file and an upload stand after the messages sent at or before their time and before the first
 * message sent after it, in the messages' order: a line by its time, an arriving file by the time its upload was
 * announced, an upload by the time the reader dropped it, its file's {@linkplain ChatFile#getSharedAt() time shared}.
 * Rows of the same time stand lines first, then arriving files, then uploads, each in its list's order; the uploads in
 * the order the rows first showed them, which is the list's while the host adds them at its end. While the room has
 * older messages, a line older than the oldest loaded message waits, since older messages would come between; a file
 * is no part of the room's history and never waits, so one older than the oldest loaded message stands first.
 *
 * <p>The rows remember the place of every upload they showed, its {@link Place}, while they follow the room. A message
 * that carries the same {@link ChatFile} object, the upload sent, stands at that place instead of its own, so that a
 * file sent while others wrote does not jump to the end once its message arrives; the rows report the upload's row
 * replaced by the message's. They forget the place of a file that is neither an upload of the room nor the file of one
 * of its messages, such as an upload the host closed, when the messages change next: not when the uploads change, since
 * a host takes a sent upload out before it puts its message in. Rows made anew for the room, when the view shows it
 * again, know no such place, and the message stands at its own.
 *
 * <p>The messages and uploads whose files have a {@linkplain ChatFile#getGroup() group} of one id are one row, the
 * group's ({@link ConversationRow.Group}), where the earliest of them would stand alone: each is placed as above, at
 * its message or its upload's place, and the first of them in the rows' order holds the group's row. So the group
 * keeps the place of its first upload when that turns into a message sent later, and files that come later join the
 * row without moving it. A change of the group's members replaces its row at its index by one equal to it, which
 * shows the new members.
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
     * The place of every upload the rows showed that is still an upload or the file of a message, by its file, which a
     * message that carries the file takes over: the time the reader dropped it and its order among the uploads, in the
     * order the rows first showed them.
     */
    private final Map<ChatFile, Place> uploadPlaces = new IdentityHashMap<>();
    /** How many uploads the rows placed so far, which gives the next its order. */
    private int uploadsPlaced;
    /**
     * Whether the rows are the room's messages row for row, as the rows have followed them: no line, no file that is
     * no message yet and no message at a place kept for it among them.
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

    /**
     * The row that shows a message: its own, or for a file of a group of files dropped together the group's; null while
     * the rows hold neither.
     */
    ConversationRow rowOf(ChatMessage message) {
        ConversationRow own = new ConversationRow.Message(message);
        for (ConversationRow row : rows) {
            if (row.equals(own) || row instanceof ConversationRow.Group group && group.members().contains(own)) {
                return row;
            }
        }
        return null;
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
     * The room's messages changed: the rows follow, and each message replaced by another at its index, and the upload
     * of each sent file that comes in at the upload's place, the rows report once they hold the new one. While the rows
     * are the messages row for row and the room has nothing to place among them, the rows follow the change step by
     * step, as cheap for a room of thousands as for a short one; otherwise they compare the whole list. So do they when
     * the rows followed the messages already, as when a host's listener of the messages took the last line out before
     * the rows heard of the change.
     */
    private void messagesChanged(ListChangeListener.Change<? extends ChatMessage> change) {
        forgetPlaces();
        if (onlyMessages && rows.size() == sizeBefore(change) && lines.isEmpty() && arriving.isEmpty()
                && uploads.isEmpty() && !bringsPlacedFile(change)) {
            followStepByStep(change);
            return;
        }
        follow();
        reportReplaced(change, ConversationRow.Message::new);
        while (change.next()) {
            for (ChatMessage message : change.getAddedSubList()) {
                if (keptPlace(message) != null && message.getFile().getGroup() == null) {
                    replaced.accept(new ConversationRow.Upload(message.getFile()),
                            new ConversationRow.Message(message));
                }
            }
        }
    }

    /**
     * Whether a change of the room's messages adds a message that does not stand at its own place alone: one that
     * carries a file the rows showed as an upload, or a file of a group.
     */
    private boolean bringsPlacedFile(ListChangeListener.Change<? extends ChatMessage> change) {
        boolean brings = false;
        while (change.next() && !brings) {
            brings = change.getAddedSubList().stream().anyMatch(message -> keptPlace(message) != null
                    || message.getFile() != null && message.getFile().getGroup() != null);
        }
        change.reset();
        return brings;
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
     * message that arrives is one row added, a page of older ones a block in front, and a group whose members changed
     * its row replaced by the new one at its index.
     */
    private void follow() {
        List<Placed> placed = placed();
        List<ConversationRow> wanted = merged(placed);
        boolean grouping = wanted.stream().anyMatch(row -> grouped(row) != null);
        if (grouping) {
            wanted = folded(wanted);
        }
        int same = Math.min(rows.size(), wanted.size());
        int start = 0;
        while (start < same && showsSame(rows.get(start), wanted.get(start))) {
            start++;
        }
        int end = 0;
        while (end < same - start
                && showsSame(rows.get(rows.size() - 1 - end), wanted.get(wanted.size() - 1 - end))) {
            end++;
        }
        int removed = rows.size() - end - start;
        int added = wanted.size() - end - start;
        if (removed == 1 && added == 1 && rows.get(start).equals(wanted.get(start))) {
            rows.set(start, wanted.get(start));
        } else {
            if (removed > 0) {
                rows.remove(start, rows.size() - end);
            }
            if (added > 0) {
                rows.addAll(start, wanted.subList(start, wanted.size() - end));
            }
        }
        onlyMessages = placed.isEmpty() && !grouping;
    }

    /** Whether two rows show the same: the same message, line or file, or the same group with the same members. */
    private static boolean showsSame(ConversationRow shown, ConversationRow wanted) {
        if (shown instanceof ConversationRow.Group group && wanted instanceof ConversationRow.Group other) {
            return group.showsSame(other);
        }
        return shown.equals(wanted);
    }

    /**
     * The rows placed among the messages by time, in their order: the lines that do not wait, the arriving files, the
     * messages at the places of their uploads and the uploads, each upload at the place the rows remember for it from
     * the first time they showed it. While the room has older messages, the lines older than the oldest loaded message
     * wait. A message at its upload's place stands before the upload while the host has not taken the upload out yet.
     */
    private List<Placed> placed() {
        List<Placed> placed = new ArrayList<>(lines.size() + arriving.size() + uploads.size());
        Instant oldest = messages.isEmpty() ? null : messages.getFirst().getSentAt();
        for (int i = 0; i < lines.size(); i++) {
            ChatLine line = lines.get(i);
            if (!hasOlder.get() || oldest != null && !line.getTime().isBefore(oldest)) {
                placed.add(new Placed(new Place(line.getTime(), Kind.LINE, i), new ConversationRow.Line(line)));
            }
        }
        for (int i = 0; i < arriving.size(); i++) {
            ChatArrivingFile file = arriving.get(i);
            placed.add(new Placed(new Place(file.getAnnouncedAt(), Kind.ARRIVING, i), new ConversationRow.Arriving(file)));
        }
        if (!uploadPlaces.isEmpty()) {
            for (ChatMessage message : messages) {
                Place kept = keptPlace(message);
                if (kept != null) {
                    placed.add(new Placed(kept, new ConversationRow.Message(message)));
                }
            }
        }
        for (ChatFile file : uploads) {
            Place place = uploadPlaces.computeIfAbsent(file,
                    upload -> new Place(upload.getSharedAt(), Kind.UPLOAD, uploadsPlaced++));
            placed.add(new Placed(place, new ConversationRow.Upload(file)));
        }
        placed.sort(Comparator.comparing(Placed::place));
        return placed;
    }

    /**
     * Forgets the places of the files that are neither among the room's uploads nor the file of one of its messages, so
     * that the rows hold on to no file the room let go; a file sent keeps its place while its message is there.
     */
    private void forgetPlaces() {
        if (uploadPlaces.isEmpty()) {
            return;
        }
        Set<ChatFile> gone = Collections.newSetFromMap(new IdentityHashMap<>());
        gone.addAll(uploadPlaces.keySet());
        uploads.forEach(gone::remove);
        if (gone.isEmpty()) {
            return;
        }
        for (ChatMessage message : messages) {
            if (message.getFile() != null) {
                gone.remove(message.getFile());
            }
        }
        uploadPlaces.keySet().removeAll(gone);
    }

    /** The place of the upload whose file the message carries, if the rows showed it as an upload; else null. */
    private Place keptPlace(ChatMessage message) {
        ChatFile file = message.getFile();
        return file == null ? null : uploadPlaces.get(file);
    }

    /**
     * The rows of the messages, in the room's order, with the rows placed by time among them: each before the first
     * message sent after its time, the rest after the last message. A message at its upload's place is one of these.
     */
    private List<ConversationRow> merged(List<Placed> placed) {
        List<ConversationRow> merged = new ArrayList<>(messages.size() + placed.size());
        int next = 0;
        for (ChatMessage message : messages) {
            if (keptPlace(message) != null) {
                continue;
            }
            while (next < placed.size() && placed.get(next).place().time().isBefore(message.getSentAt())) {
                merged.add(placed.get(next++).row());
            }
            merged.add(new ConversationRow.Message(message));
        }
        while (next < placed.size()) {
            merged.add(placed.get(next++).row());
        }
        return merged;
    }

    /**
     * The rows with the members of each group folded into one row, the group's, where its earliest member stands: the
     * first in the rows' order, where it would stand alone.
     */
    private List<ConversationRow> folded(List<ConversationRow> merged) {
        Map<String, Members> groups = new HashMap<>();
        for (ConversationRow row : merged) {
            if (grouped(row) instanceof Member member) {
                ChatFileGroup group = member.file().getGroup();
                groups.computeIfAbsent(group.id(), id -> new Members(member, group)).add(member);
            }
        }
        List<ConversationRow> folded = new ArrayList<>(merged.size());
        for (ConversationRow row : merged) {
            if (grouped(row) instanceof Member member) {
                Members members = groups.get(member.file().getGroup().id());
                if (members.first == member) {
                    folded.add(members.row());
                }
            } else {
                folded.add(row);
            }
        }
        return folded;
    }

    /** The row as a member of a group, a message or an upload whose file belongs to one; null for any other row. */
    private static Member grouped(ConversationRow row) {
        return row instanceof Member member && member.file() != null && member.file().getGroup() != null ? member
                : null;
    }

    /**
     * The members of a group as the rows meet them: the first, the earliest, gives the group its count, its sender and
     * its time; the messages the rows did not see as uploads stand first, in the room's order, then the uploads and the
     * messages at their uploads' places, by those places.
     */
    private final class Members {

        private final Member first;
        private final ChatFileGroup group;
        private final List<Member> received = new ArrayList<>();
        private final List<Member> fromHere = new ArrayList<>();

        Members(Member first, ChatFileGroup group) {
            this.first = first;
            this.group = group;
        }

        void add(Member member) {
            boolean here = member instanceof ConversationRow.Upload
                    || member instanceof ConversationRow.Message(ChatMessage message) && keptPlace(message) != null;
            (here ? fromHere : received).add(member);
        }

        ConversationRow.Group row() {
            List<Member> members = new ArrayList<>(received.size() + fromHere.size());
            members.addAll(received);
            members.addAll(fromHere);
            return new ConversationRow.Group(group, first.sender(), time(first), List.copyOf(members));
        }
    }

    /**
     * The time of a member of a group: its own, or for a message at its upload's place the time the reader dropped
     * the upload.
     */
    private Instant time(Member member) {
        Place kept = member instanceof ConversationRow.Message(ChatMessage message) ? keptPlace(message) : null;
        return kept == null ? member.time() : kept.time();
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

    /**
     * Reports each item a change of one of the room's lists replaced by another at its index, as rows, and leaves the
     * change at its start again.
     */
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
        change.reset();
    }

    /**
     * Where a row stands among the messages: after the messages sent at or before its time and before the first sent
     * after it; among the rows of the same time by its kind, lines first, then arriving files, then uploads, and among
     * those of one kind by its order. A place the rows remember for a row keeps it there while its content changes,
     * such as an upload that becomes a message sent later.
     *
     * @param time  the time the row stands at
     * @param kind  the kind of the row, which orders rows of the same time
     * @param order the row's order among those of its time and kind
     */
    record Place(Instant time, Kind kind, int order) implements Comparable<Place> {

        private static final Comparator<Place> ORDER = Comparator.comparing(Place::time)
                .thenComparing(Place::kind).thenComparingInt(Place::order);

        @Override
        public int compareTo(Place other) {
            return ORDER.compare(this, other);
        }
    }

    /** The kinds of the rows placed by time, in the order rows of the same time stand. */
    enum Kind {
        /** A line of the room, such as a member who joined. */
        LINE,
        /** A file another device uploads into the room. */
        ARRIVING,
        /** A file the reader sends, or the message it became. */
        UPLOAD
    }

    /** A row placed among the messages and its place. */
    private record Placed(Place place, ConversationRow row) {
    }
}
