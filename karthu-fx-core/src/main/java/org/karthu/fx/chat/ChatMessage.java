package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.Instant;
import java.util.Objects;

/**
 * A message of a {@link ChatRoom}. The host creates it from what its backend delivers and puts it into the room's
 * {@linkplain ChatRoom#getMessages() messages}; the chat view shows it as a card with the author's avatar, display
 * name and the time, and its text rendered as Markdown.
 *
 * <p>The {@linkplain #getNumber() number}, which orders the messages of a room, the {@linkplain #getAuthor() author}
 * and the {@linkplain #getSentAt() time} are fixed. What the host learns later is a property, and the card follows
 * every change at once:
 * <ul>
 *   <li>{@linkplain #textProperty() text}: the Markdown text, null while the message cannot be read; a text makes
 *       the message readable;</li>
 *   <li>{@linkplain #readableProperty() readable}: false while the reader's device cannot read the message yet, which
 *       shows a placeholder instead of the text;</li>
 *   <li>{@linkplain #verifiedProperty() verified} and its {@linkplain #verificationNoteProperty() note}: a message the
 *       reader's devices cannot verify carries the mark <i>Not verified</i>, the note in its tooltip;</li>
 *   <li>{@linkplain #noteProperty() note}: the host's note on the message, verified or not, shown by an icon beside
 *       its time, the note in the icon's tooltip;</li>
 *   <li>{@linkplain #deletedAtProperty() deletedAt}: when the author deleted the message, which shows a placeholder
 *       with the author and the time of the deletion instead of the text.</li>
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
    private final StringProperty text = new SimpleStringProperty(this, "text");
    private final BooleanProperty readable = new SimpleBooleanProperty(this, "readable");
    private final BooleanProperty verified = new SimpleBooleanProperty(this, "verified", true);
    private final StringProperty verificationNote = new SimpleStringProperty(this, "verificationNote");
    private final StringProperty note = new SimpleStringProperty(this, "note");
    private final ObjectProperty<Instant> deletedAt = new SimpleObjectProperty<>(this, "deletedAt");
    private final ChatFile file;

    /**
     * Creates a verified message that is not deleted, readable when it has a text.
     *
     * @param number the message's number, which orders the messages of its room, the oldest the smallest
     * @param author the person who wrote it, the host's object of that person
     * @param sentAt when it was written
     * @param text   the Markdown text; null while the message cannot be read, which makes it unreadable
     * @throws NullPointerException when the author or the time is null
     * @since 1.1.0-RC3
     */
    public ChatMessage(long number, ChatPerson author, Instant sentAt, String text) {
        this(number, author, sentAt, text, null);
    }

    /**
     * Creates a verified message that is not deleted and may carry a file, readable when it has a text or a file. The
     * card of a message with a file shows the file, and under it the text when the message has one.
     *
     * @param number the message's number, which orders the messages of its room, the oldest the smallest
     * @param author the person who wrote it, the host's object of that person
     * @param sentAt when it was written
     * @param text   the Markdown text; null for a file without a text, and while a message without a file cannot be
     *               read
     * @param file   the file the message carries, the host's object of that file; null for none
     * @throws NullPointerException when the author or the time is null
     * @since 1.1.0-RC3
     */
    public ChatMessage(long number, ChatPerson author, Instant sentAt, String text, ChatFile file) {
        this.number = number;
        this.author = Objects.requireNonNull(author, "author");
        this.sentAt = Objects.requireNonNull(sentAt, "sentAt");
        this.file = file;
        setText(text);
        setReadable(text != null || file != null);
        // The host sets the text once the device can read the message: the text makes it readable.
        this.text.addListener((observable, before, now) -> {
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
     * and under it the message's text when it has one. A deleted message shows its placeholder, without the file.
     *
     * @return the file, null for a message without one
     * @since 1.1.0-RC3
     */
    public final ChatFile getFile() {
        return file;
    }

    /**
     * The message's text, Markdown, rendered on its card. Null while the message cannot be read. A change shows at
     * once, and a text makes the message {@linkplain #readableProperty() readable}.
     *
     * @return the text property
     * @since 1.1.0-RC3
     */
    public final StringProperty textProperty() {
        return text;
    }

    /**
     * Returns the message's Markdown text.
     *
     * @return the text, null while the message cannot be read
     * @since 1.1.0-RC3
     */
    public final String getText() {
        return text.get();
    }

    /**
     * Sets the message's Markdown text. A text makes the message {@linkplain #readableProperty() readable}, so that
     * the card shows it.
     *
     * @param text the text, null while the message cannot be read
     * @since 1.1.0-RC3
     */
    public final void setText(String text) {
        this.text.set(text);
    }

    /**
     * Whether the reader's device can read the message, true for a message created with a text. An unreadable
     * message shows a placeholder that says the device cannot read it yet. When the device can read it, the host sets
     * the text, which makes the message readable, and the card shows the text.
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
     * its author and <i>Deleted at</i> the time instead of its text; only the author deletes, so the author is who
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
     * Returns a text that names the message by number and author, for logs and tests.
     *
     * @return the message's number and author's id
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatMessage[" + number + ", " + author.getId() + "]";
    }
}
