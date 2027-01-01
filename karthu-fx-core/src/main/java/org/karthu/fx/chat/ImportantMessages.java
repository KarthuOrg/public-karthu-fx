package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The important messages among a room's loaded messages, kept as the messages come, change and go: what the view's bar
 * and the list's rows show without walking the room's messages, of which there may be thousands. The room keeps one; it
 * listens to the importance of each message, to the deletion of each message of a group of files, and to the rest of a
 * message only while the message has an importance, so a change costs the work of the important ones, and of the
 * messages added or removed.
 *
 * <p>A message counts as its card shows the sign: not while it is deleted, cannot be read or is a ring, and never in the
 * personal conversation. Of a {@linkplain ChatFile#getGroup() group of files} the first message that counts stands for
 * the group, in the place of its card, which is that of its earliest message, deleted or not.
 */
final class ImportantMessages {

    /**
     * An important message, a value that changes as its importance does.
     *
     * @param message    the message, of a group of files the one that carries the importance
     * @param importance who is asked to read it and who did
     * @param place      where its card stands: its number, of a group of files that of the group's earliest message
     * @param files      how many files of its group are there, the deleted ones left out; 0 without a group
     */
    record Important(ChatMessage message, ChatImportance importance, long place, int files) {
    }

    /**
     * How often each message stands in the room: twice for a moment while the host moves it, such as by putting it in
     * before it takes it out. A message is followed from its first place on until it leaves its last.
     */
    private final Map<ChatMessage, Integer> places = new IdentityHashMap<>();
    /** The messages of the room that have an importance, whether they count or not. */
    private final Set<ChatMessage> carriers = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The room's messages of each group of files, by the group's id. */
    private final Map<String, Set<ChatMessage>> groups = new HashMap<>();
    private final ReadOnlyObjectWrapper<List<Important>> all = new ReadOnlyObjectWrapper<>(this, "all", List.of());
    private final ChangeListener<ChatImportance> importanceListener = (observable, before, now) -> {
        ChatMessage message = (ChatMessage) ((ReadOnlyProperty<?>) observable).getBean();
        if (places.containsKey(message)) {
            if (message.getImportance() == null) {
                drop(message);
            } else {
                carry(message);
            }
            fill();
        }
    };
    /** Follows what decides whether an important message counts, and how many files of a group are there. */
    private final ChangeListener<Object> stateListener = (observable, before, now) -> fill();

    /**
     * Follows a room's messages from now on.
     *
     * @param kind     the room's kind: the personal conversation has no important messages
     * @param messages the room's live list of its loaded messages
     */
    ImportantMessages(ChatRoomKind kind, ObservableList<ChatMessage> messages) {
        if (kind != ChatRoomKind.PERSONAL) {
            messages.addListener(this::messagesChange);
            messages.forEach(this::add);
            fill();
        }
    }

    /**
     * The room's important messages, the oldest by its place in the conversation first, each anew when its importance
     * changes.
     */
    ReadOnlyObjectProperty<List<Important>> allProperty() {
        return all.getReadOnlyProperty();
    }

    /**
     * The messages the reader was asked to read and did not, the oldest first; never the reader's own.
     *
     * @param model the model, which knows the reader
     */
    List<Important> waitingForReader(ChatModel model) {
        return all.get().stream().filter(each -> waitsForReader(each, model)).toList();
    }

    /** Whether the reader was asked to read a message of the room and did not. */
    boolean anyWaitsForReader(ChatModel model) {
        return all.get().stream().anyMatch(each -> waitsForReader(each, model));
    }

    private static boolean waitsForReader(Important important, ChatModel model) {
        return important.importance().waitsFor(model.getMe()) && !model.isReader(important.message().getAuthor());
    }

    private void messagesChange(ListChangeListener.Change<? extends ChatMessage> change) {
        boolean touched = false;
        while (change.next()) {
            if (change.wasPermutated() || change.wasUpdated()) {
                continue;
            }
            for (ChatMessage message : change.getRemoved()) {
                touched |= remove(message);
            }
            for (ChatMessage message : change.getAddedSubList()) {
                touched |= add(message);
            }
        }
        if (touched) {
            fill();
        }
    }

    /** A message takes a place in the room; returns whether that may change what is important there. */
    private boolean add(ChatMessage message) {
        if (places.merge(message, 1, Integer::sum) > 1) {
            return false;
        }
        message.importanceProperty().addListener(importanceListener);
        if (message.getImportance() != null) {
            carry(message);
        }
        String group = groupOf(message);
        if (group != null) {
            groups.computeIfAbsent(group, id -> Collections.newSetFromMap(new IdentityHashMap<>())).add(message);
            message.deletedAtProperty().addListener(stateListener);
        }
        return group != null || message.getImportance() != null;
    }

    /** A message leaves a place in the room; returns whether that may change what is important there. */
    private boolean remove(ChatMessage message) {
        if (places.computeIfPresent(message, (each, count) -> count == 1 ? null : count - 1) != null) {
            return false;
        }
        message.importanceProperty().removeListener(importanceListener);
        boolean important = drop(message);
        String group = groupOf(message);
        if (group != null) {
            Set<ChatMessage> members = groups.get(group);
            members.remove(message);
            if (members.isEmpty()) {
                groups.remove(group);
            }
            message.deletedAtProperty().removeListener(stateListener);
        }
        return group != null || important;
    }

    /** A message has an importance: what else decides whether it counts is followed from now on. */
    private void carry(ChatMessage message) {
        if (carriers.add(message)) {
            message.deletedAtProperty().addListener(stateListener);
            message.readableProperty().addListener(stateListener);
            message.contentProperty().addListener(stateListener);
        }
    }

    /** A message lost its importance, or left the room; returns whether it had one. */
    private boolean drop(ChatMessage message) {
        if (!carriers.remove(message)) {
            return false;
        }
        message.deletedAtProperty().removeListener(stateListener);
        message.readableProperty().removeListener(stateListener);
        message.contentProperty().removeListener(stateListener);
        return true;
    }

    /** The id of the group of files a message belongs to, null for none. */
    private static String groupOf(ChatMessage message) {
        ChatFileGroup group = message.getFile() == null ? null : message.getFile().getGroup();
        return group == null ? null : group.id();
    }

    /** Sets the important messages that count now, in the order of their places, a group of files once. */
    private void fill() {
        List<ChatMessage> counting = new ArrayList<>(carriers);
        counting.removeIf(message -> !message.takesAnswers());
        counting.sort(Comparator.comparingLong(ChatMessage::getNumber));
        List<Important> important = new ArrayList<>();
        Set<String> groupsMet = new HashSet<>();
        for (ChatMessage message : counting) {
            String group = groupOf(message);
            if (group == null) {
                important.add(new Important(message, message.getImportance(), message.getNumber(), 0));
            } else if (groupsMet.add(group)) {
                long place = Long.MAX_VALUE;
                int files = 0;
                for (ChatMessage member : groups.get(group)) {
                    place = Math.min(place, member.getNumber());
                    files += member.getDeletedAt() == null ? 1 : 0;
                }
                important.add(new Important(message, message.getImportance(), place, files));
            }
        }
        important.sort(Comparator.comparingLong(Important::place));
        all.set(List.copyOf(important));
    }
}
