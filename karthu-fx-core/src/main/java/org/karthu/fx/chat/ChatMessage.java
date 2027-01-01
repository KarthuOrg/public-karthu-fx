package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;

import java.time.Instant;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A message of a {@link ChatRoom}. The host creates it from what its backend delivers and puts it into the room's
 * {@linkplain ChatRoom#getMessages() messages}; the chat view shows it as a card with the author's avatar, display
 * name and the time, and its {@linkplain ChatContent content}: a text rendered as Markdown, or a secret behind eight
 * stars.
 *
 * <p>The {@linkplain #getNumber() number}, which orders the messages of a room, the {@linkplain #getAuthor() author}
 * and the {@linkplain #getSentAt() time} are fixed. What the host learns later is a property, and the card follows
 * every change at once:
 * <ul>
 *   <li>{@linkplain #contentProperty() content}: the text, the secret or the ring, null while the message cannot be
 *       read; a content makes the message readable;</li>
 *   <li>{@linkplain #readableProperty() readable}: false while the reader's device cannot read the message yet, which
 *       shows a placeholder instead of the content;</li>
 *   <li>{@linkplain #verifiedProperty() verified} and its {@linkplain #verificationNoteProperty() note}: a message the
 *       reader's devices cannot verify carries the mark <i>Not verified</i>, the note in its tooltip;</li>
 *   <li>{@linkplain #noteProperty() note}: the host's note on the message, verified or not, shown by an icon beside
 *       its time, the note in the icon's tooltip;</li>
 *   <li>{@linkplain #deletedAtProperty() deletedAt}: when the author deleted the message, which shows a placeholder
 *       with the author and the time of the deletion instead of the content;</li>
 *   <li>{@linkplain #getReactions() reactions}: the reaction each person gave the message, shown as chips at the
 *       bottom of its bubble;</li>
 *   <li>{@linkplain #getRingAnswers() ring answers}: each person's answer to a ring, shown on the ring's line;</li>
 *   <li>{@linkplain #replyToProperty() replyTo}: the message this one answers, shown as a quote at the top of its
 *       bubble;</li>
 *   <li>{@linkplain #importanceProperty() importance}: who is asked to read a message its author marked as important,
 *       and who read it, shown at the bottom of its bubble.</li>
 * </ul>
 *
 * <p>Like every model object of the chat, a message is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class ChatMessage {

    private final long number;
    private final ChatPerson author;
    private final Instant sentAt;
    private final ObjectProperty<ChatContent> content = new SimpleObjectProperty<>(this, "content");
    private final BooleanProperty readable = new SimpleBooleanProperty(this, "readable");
    private final BooleanProperty verified = new SimpleBooleanProperty(this, "verified", true);
    private final StringProperty verificationNote = new SimpleStringProperty(this, "verificationNote");
    private final StringProperty note = new SimpleStringProperty(this, "note");
    private final ObjectProperty<Instant> deletedAt = new SimpleObjectProperty<>(this, "deletedAt");
    private final ObservableMap<ChatPerson, ChatReaction> reactions =
            FXCollections.observableMap(new PersonMap<>("reaction"));
    private final ObservableMap<ChatPerson, ChatRingAnswer> ringAnswers =
            FXCollections.observableMap(new PersonMap<>("answer"));
    private final ObjectProperty<ChatReplyTo> replyTo = new SimpleObjectProperty<>(this, "replyTo");
    private final ObjectProperty<ChatImportance> importance = new SimpleObjectProperty<>(this, "importance");
    private final ChatFile file;

    /**
     * Creates a verified message that is not deleted, readable when it has a content.
     *
     * @param number  the message's number, which orders the messages of its room, the oldest the smallest
     * @param author  the person who wrote it, the host's object of that person
     * @param sentAt  when it was written
     * @param content the text or the secret; null while the message cannot be read, which makes it unreadable
     * @throws NullPointerException when the author or the time is null
     * @since 1.1.0-RC3
     */
    public ChatMessage(long number, ChatPerson author, Instant sentAt, ChatContent content) {
        this(number, author, sentAt, content, null);
    }

    /**
     * Creates a verified message that is not deleted and may carry a file, readable when it has a content or a file.
     * The card of a message with a file shows the file, and under it the content when the message has one, such as a
     * text that says what the file is.
     *
     * @param number  the message's number, which orders the messages of its room, the oldest the smallest
     * @param author  the person who wrote it, the host's object of that person
     * @param sentAt  when it was written
     * @param content the text or the secret; null for a file without a text, and while a message without a file
     *                cannot be read
     * @param file    the file the message carries, the host's object of that file; null for none
     * @throws NullPointerException when the author or the time is null
     * @since 1.1.0-RC3
     */
    public ChatMessage(long number, ChatPerson author, Instant sentAt, ChatContent content, ChatFile file) {
        this.number = number;
        this.author = Objects.requireNonNull(author, "author");
        this.sentAt = Objects.requireNonNull(sentAt, "sentAt");
        this.file = file;
        setContent(content);
        setReadable(content != null || file != null);
        // The host sets the content once the device can read the message: the content makes it readable.
        this.content.addListener((observable, before, now) -> {
            if (now != null) {
                readable.set(true);
            }
        });
    }

    /**
     * Returns the message's number, which orders the messages of its room, the oldest the smallest.
     *
     * @return the number
     * @since 1.1.0-RC3
     */
    public final long getNumber() {
        return number;
    }

    /**
     * Returns the person who wrote the message. A message whose author has the id of the
     * {@linkplain ChatModel#meProperty() reader} is the reader's own.
     *
     * @return the author
     * @since 1.1.0-RC3
     */
    public final ChatPerson getAuthor() {
        return author;
    }

    /**
     * Returns when the message was written. The card shows it in the time zone of the reader's computer.
     *
     * @return the time
     * @since 1.1.0-RC3
     */
    public final Instant getSentAt() {
        return sentAt;
    }

    /**
     * Returns the file the message carries, which never changes. Its card shows the file's icon, name, size and type,
     * and under it the message's content when it has one. A deleted message shows its placeholder, without the file.
     *
     * @return the file, null for a message without one
     * @since 1.1.0-RC3
     */
    public final ChatFile getFile() {
        return file;
    }

    /**
     * What the message holds, a {@linkplain ChatContent.Text text} rendered as Markdown on its card or a
     * {@linkplain ChatContent.Secret secret} behind eight stars. Null while the message cannot be read. A change
     * shows at once, and a content makes the message {@linkplain #readableProperty() readable}.
     *
     * @return the content property
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatContent> contentProperty() {
        return content;
    }

    /**
     * Returns what the message holds.
     *
     * @return the text or the secret, null while the message cannot be read
     * @since 1.1.0-RC3
     */
    public final ChatContent getContent() {
        return content.get();
    }

    /**
     * Sets what the message holds. A content makes the message {@linkplain #readableProperty() readable}, so that the
     * card shows it.
     *
     * @param content the text or the secret, null while the message cannot be read
     * @since 1.1.0-RC3
     */
    public final void setContent(ChatContent content) {
        this.content.set(content);
    }

    /**
     * Whether the reader's device can read the message, true for a message created with a content. An unreadable
     * message shows a placeholder that says the device cannot read it yet. When the device can read it, the host sets
     * the content, which makes the message readable, and the card shows it.
     *
     * @return the readable property
     * @since 1.1.0-RC3
     */
    public final BooleanProperty readableProperty() {
        return readable;
    }

    /**
     * Returns whether the reader's device can read the message.
     *
     * @return true while the message can be read
     * @since 1.1.0-RC3
     */
    public final boolean isReadable() {
        return readable.get();
    }

    /**
     * Sets whether the reader's device can read the message.
     *
     * @param readable true when the message can be read
     * @since 1.1.0-RC3
     */
    public final void setReadable(boolean readable) {
        this.readable.set(readable);
    }

    /**
     * Whether the reader's devices could verify the message, true by default. A message that is not verified carries
     * the mark <i>Not verified</i> beside its author's name, with the {@linkplain #verificationNoteProperty() note} in
     * its tooltip, and the message's {@linkplain #noteProperty() note} after it. A change shows at once.
     *
     * @return the verified property
     * @since 1.1.0-RC3
     */
    public final BooleanProperty verifiedProperty() {
        return verified;
    }

    /**
     * Returns whether the reader's devices could verify the message.
     *
     * @return true while the message is verified
     * @since 1.1.0-RC3
     */
    public final boolean isVerified() {
        return verified.get();
    }

    /**
     * Sets whether the reader's devices could verify the message.
     *
     * @param verified true when the message is verified
     * @since 1.1.0-RC3
     */
    public final void setVerified(boolean verified) {
        this.verified.set(verified);
    }

    /**
     * Why the message is not verified, the host's text, shown in the tooltip of the mark <i>Not verified</i>, before
     * the message's {@linkplain #noteProperty() note}. Null, the default, or blank shows no tooltip while the message
     * has no note either.
     *
     * @return the property of the verification note
     * @since 1.1.0-RC3
     */
    public final StringProperty verificationNoteProperty() {
        return verificationNote;
    }

    /**
     * Returns why the message is not verified.
     *
     * @return the note, null for none
     * @since 1.1.0-RC3
     */
    public final String getVerificationNote() {
        return verificationNote.get();
    }

    /**
     * Sets why the message is not verified.
     *
     * @param note the note, null for none
     * @since 1.1.0-RC3
     */
    public final void setVerificationNote(String note) {
        verificationNote.set(note);
    }

    /**
     * A note of the host's on the message, its words, shown whether or not the message is verified, such as a hint
     * that the time the author's device gave is far from the time the host's server noted. The card shows a small icon
     * beside the message's time, with the note as its tooltip and its help for a screen reader, and for a message that
     * is not {@linkplain #verifiedProperty() verified} the note also in the tooltip of the mark <i>Not verified</i>, a
     * blank line after the {@linkplain #verificationNoteProperty() verification note}. Null, the default, or blank
     * shows no icon, so that a message without a note looks as before. A change shows at once.
     *
     * @return the property of the note
     * @since 1.1.0-RC3
     */
    public final StringProperty noteProperty() {
        return note;
    }

    /**
     * Returns the host's note on the message.
     *
     * @return the note, null for none
     * @since 1.1.0-RC3
     */
    public final String getNote() {
        return note.get();
    }

    /**
     * Sets the host's note on the message.
     *
     * @param note the note, null for none
     * @since 1.1.0-RC3
     */
    public final void setNote(String note) {
        this.note.set(note);
    }

    /**
     * When the author deleted the message, null while it is not deleted. A deleted message shows a placeholder with
     * its author and <i>Deleted at</i> the time instead of its content; only the author deletes, so the author is who
     * deleted it. A change shows at once, also for a deletion made on another device. The host sets it, also once its
     * backend deleted a message the reader deleted through the view's {@link ChatView#onDeleteProperty() onDelete}.
     *
     * @return the property of the deletion time
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Instant> deletedAtProperty() {
        return deletedAt;
    }

    /**
     * Returns when the author deleted the message.
     *
     * @return the time of the deletion, null while the message is not deleted
     * @since 1.1.0-RC3
     */
    public final Instant getDeletedAt() {
        return deletedAt.get();
    }

    /**
     * Sets when the author deleted the message.
     *
     * @param deletedAt the time of the deletion, null for a message that is not deleted
     * @since 1.1.0-RC3
     */
    public final void setDeletedAt(Instant deletedAt) {
        this.deletedAt.set(deletedAt);
    }

    /**
     * The message this one answers, null for a message that answers none. The host sets it when it makes the message,
     * from what its backend delivers: the original's number and, only if its server sends it along, the original
     * itself. It may set it again later, such as when the server sends the original afterwards. The chat view shows a
     * quote of the original at the top of the message's bubble, the original's author and up to two lines of it, and
     * takes the original from the room's loaded messages first, so that a deletion shows at once (see
     * {@link ChatReplyTo}). A change shows at once.
     *
     * @return the property of the message answered
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatReplyTo> replyToProperty() {
        return replyTo;
    }

    /**
     * Returns the message this one answers.
     *
     * @return the message answered, null for none
     * @since 1.1.0-RC3
     */
    public final ChatReplyTo getReplyTo() {
        return replyTo.get();
    }

    /**
     * Sets the message this one answers.
     *
     * @param replyTo the message answered, null for none
     * @since 1.1.0-RC3
     */
    public final void setReplyTo(ChatReplyTo replyTo) {
        this.replyTo.set(replyTo);
    }

    /**
     * Who is asked to read the message, which its author marked as important, and who of them read it; null, the
     * default, for a message that is not important. The host sets it from what its backend delivers, and the library
     * never writes it: also when the reader marks a message through the view's
     * {@link ChatView#onMarkImportantProperty() onMarkImportant} or checks one off through its
     * {@link ChatView#onImportantReadProperty() onImportantRead}, the host tells its backend and sets the new value. A
     * deleted message is not important, whatever this holds. Of a {@linkplain ChatFile#getGroup() group of files} one
     * message carries it for the whole group, the first of those not deleted that hold one: when the host deletes the
     * message that carries it and others of the group are left, it gives one of them the importance. A change shows at
     * once.
     *
     * <p>A mark is silent: it is no new message, so the host raises no unread count for it.
     *
     * @return the property of the message's importance
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatImportance> importanceProperty() {
        return importance;
    }

    /**
     * Returns who is asked to read the message and who read it.
     *
     * @return the importance, null for a message that is not important
     * @since 1.1.0-RC3
     */
    public final ChatImportance getImportance() {
        return importance.get();
    }

    /**
     * Sets who is asked to read the message and who read it.
     *
     * @param importance the importance, null for a message that is not important
     * @since 1.1.0-RC3
     */
    public final void setImportance(ChatImportance importance) {
        this.importance.set(importance);
    }

    /**
     * Whether the message is one people react and reply to and its author marks as important: not deleted, readable and
     * no ring. The personal conversation has no such messages, which its room decides.
     */
    boolean takesAnswers() {
        return getDeletedAt() == null && isReadable() && !(getContent() instanceof ChatContent.Ring);
    }

    /**
     * Returns the reaction each person gave the message, one per person, in the order the host put the people in: the
     * host fills the map from its backend on the JavaFX Application Thread, as it fills a room's members, and the
     * library never writes it. The host puts a person's reaction when the person reacts or changes their reaction,
     * which keeps the person's place, and removes the person when they take it back, one change per event. The chat
     * view shows a chip per reaction that at least one person gave, in the order of {@link ChatReaction#all()}, with the
     * number of people, the reader's own marked, the people's names in its tooltip in the map's order, the reader first;
     * the reader is the person with the {@linkplain ChatModel#meProperty() reader's} id. A deleted or unreadable message
     * shows no chips, nor does a message of the personal conversation, whatever the map holds. A change of the map
     * shows at once. The map refuses a null person or reaction with a {@link NullPointerException} however it is
     * changed, also through its entries, {@code replaceAll}, {@code merge} or {@code putAll}; a change of several
     * people stops at the first null.
     *
     * <p>A reaction is silent: it is no new message, so the host raises no unread count for it.
     *
     * @return the live map of the people's reactions
     * @since 1.1.0-RC3
     */
    public final ObservableMap<ChatPerson, ChatReaction> getReactions() {
        return reactions;
    }

    /**
     * Returns each person's answer to the message's ring, one per person, in the order the host put the people in:
     * empty for a message whose content is no {@link ChatContent.Ring}. The host fills the map from its backend on the
     * JavaFX Application Thread, as it fills the reactions, and the library never writes it. The host puts a person's
     * answer when the person answers or changes their answer, which keeps the person's place, and removes the person
     * when the backend takes the answer back. The chat view shows the answers on the ring's line in the map's order,
     * <i>Ben is coming</i>, <i>Carl: not now</i>, the reader's own as <i>You are coming</i> and <i>You: not now</i>,
     * and {@link ChatRingAnswer#STOPPED} not at all; a change of the map shows at once. The map refuses a null person
     * or answer with a {@link NullPointerException} however it is changed, as the reactions do.
     *
     * <p>An answer is silent: it is no new message, so the host raises no unread count for it.
     *
     * @return the live map of the people's answers to the ring
     * @since 1.1.0-RC3
     */
    public final ObservableMap<ChatPerson, ChatRingAnswer> getRingAnswers() {
        return ringAnswers;
    }

    /**
     * Returns a text that names the message by number and author, for logs and tests.
     *
     * @return the message's number and author's id
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatMessage[" + number + ", " + author.getId() + "]";
    }

    /**
     * The map behind a message's reactions and its ring answers: the people in the order they were put in, and no null
     * person or value however it is changed, by {@code put} or through an entry's {@code setValue}, which every other
     * change of the observable map around it comes down to, so that a component that shows them never meets a null. A
     * change of several people stops at the first null.
     *
     * @param <V> the reaction or the answer
     */
    private static final class PersonMap<V> extends AbstractMap<ChatPerson, V> {

        /** What the value is called in the exception of a null one: {@code reaction} or {@code answer}. */
        private final String valueName;
        private final Map<ChatPerson, V> people = new LinkedHashMap<>();
        private final Set<Entry<ChatPerson, V>> entries = new AbstractSet<>() {
            @Override
            public Iterator<Entry<ChatPerson, V>> iterator() {
                Iterator<Entry<ChatPerson, V>> iterator = people.entrySet().iterator();
                return new Iterator<>() {
                    @Override
                    public boolean hasNext() {
                        return iterator.hasNext();
                    }

                    @Override
                    public Entry<ChatPerson, V> next() {
                        return new PersonEntry<>(iterator.next(), valueName);
                    }

                    @Override
                    public void remove() {
                        iterator.remove();
                    }
                };
            }

            @Override
            public int size() {
                return people.size();
            }
        };

        PersonMap(String valueName) {
            this.valueName = valueName;
        }

        @Override
        public V put(ChatPerson person, V value) {
            return people.put(Objects.requireNonNull(person, "person"), Objects.requireNonNull(value, valueName));
        }

        @Override
        public V get(Object person) {
            return people.get(person);
        }

        @Override
        public boolean containsKey(Object person) {
            return people.containsKey(person);
        }

        @Override
        public V remove(Object person) {
            return people.remove(person);
        }

        @Override
        public void clear() {
            people.clear();
        }

        @Override
        public Set<Entry<ChatPerson, V>> entrySet() {
            return entries;
        }
    }

    /**
     * A person's value in the map behind a message's reactions or ring answers, which refuses a null value.
     *
     * @param <V> the reaction or the answer
     */
    private record PersonEntry<V>(Map.Entry<ChatPerson, V> entry, String valueName)
            implements Map.Entry<ChatPerson, V> {

        @Override
        public ChatPerson getKey() {
            return entry.getKey();
        }

        @Override
        public V getValue() {
            return entry.getValue();
        }

        @Override
        public V setValue(V value) {
            return entry.setValue(Objects.requireNonNull(value, valueName));
        }

        @Override
        public boolean equals(Object other) {
            return entry.equals(other);
        }

        @Override
        public int hashCode() {
            return entry.hashCode();
        }
    }
}
