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
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * The important messages among a room's loaded messages, kept as the messages come, change and go: what the view's bar
 * and the list's rows show without walking the room's messages, of which there may be thousands. The room keeps one; it
 * listens to the importance of each message, and to the rest of a message only while the message has an importance, so
 * a change costs the work of the important ones, and of the messages added or removed.
 *
 * <p>A message counts as its card shows the sign: not while it is deleted, cannot be read or is a ring, and never in the
 * personal conversation. Of a {@linkplain ChatFile#getGroup() group of files} the first message that counts stands for
 * the group.
 */
final class ImportantMessages {

    /**
     * An important message, a value that changes as its importance does.
     *
     * @param message    the message, of a group of files the one that carries the importance
     * @param importance who is asked to read it and who did
     */
    record Important(ChatMessage message, ChatImportance importance) {
    }

    /** The messages of the room that have an importance, whether they count or not. */
    private final Set<ChatMessage> carriers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final ReadOnlyObjectWrapper<List<Important>> all = new ReadOnlyObjectWrapper<>(this, "all", List.of());
    private final ChangeListener<ChatImportance> importanceListener = (observable, before, now) -> {
        ChatMessage message = (ChatMessage) ((ReadOnlyProperty<?>) observable).getBean();
        if (before == null) {
            carry(message);
        } else if (now == null) {
            drop(message);
        }
        fill();
    };
    /** Follows what decides whether an important message counts. */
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
    List<ChatMessage> waitingForReader(ChatModel model) {
        return all.get().stream()
                .filter(each -> waitsForReader(each, model))
                .map(Important::message)
                .toList();
    }

    /** Whether the reader was asked to read a message of the room and did not. */
    boolean waitForReader(ChatModel model) {
        return all.get().stream().anyMatch(each -> waitsForReader(each, model));
    }

    private static boolean waitsForReader(Important important, ChatModel model) {
        return important.importance().waitsFor(model.getMe()) && !model.isReader(important.message().getAuthor());
    }

    private void messagesChange(ListChangeListener.Change<? extends ChatMessage> change) {
        boolean important = false;
        while (change.next()) {
            if (change.wasPermutated() || change.wasUpdated()) {
                continue;
            }
            for (ChatMessage message : change.getRemoved()) {
                message.importanceProperty().removeListener(importanceListener);
                important |= drop(message);
            }
            for (ChatMessage message : change.getAddedSubList()) {
                important |= add(message);
            }
        }
        if (important) {
            fill();
        }
    }

    /** Follows a message that came, and returns whether it is important. */
    private boolean add(ChatMessage message) {
        message.importanceProperty().addListener(importanceListener);
        if (message.getImportance() == null) {
            return false;
        }
        carry(message);
        return true;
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

    /** Sets the important messages that count now, in the order of their numbers, a group of files once. */
    private void fill() {
        List<ChatMessage> counting = new ArrayList<>(carriers);
        counting.removeIf(message -> !message.takesAnswers());
        counting.sort(Comparator.comparingLong(ChatMessage::getNumber));
        List<Important> important = new ArrayList<>();
        Set<String> groups = new HashSet<>();
        for (ChatMessage message : counting) {
            ChatFileGroup group = message.getFile() == null ? null : message.getFile().getGroup();
            if (group == null || groups.add(group.id())) {
                important.add(new Important(message, message.getImportance()));
            }
        }
        all.set(List.copyOf(important));
    }
}
