package org.karthu.fx.chat;

import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;

import java.time.Instant;
import java.util.Objects;

/**
 * A file another device uploads into a room, before its message exists: an {@linkplain ChatRoom#getArrivingFiles()
 * arriving file} of the room. The host creates it once its backend announces the upload, puts it into the room, sets
 * the {@linkplain #bytesArrivedProperty() bytes arrived} as they come in, and takes it out when the upload ended,
 * whether its message arrived or the upload was dropped. The chat view shows it as a card on its sender's side with the
 * file's size, the time it was announced and its progress, <i>Sends a file of 3 MB</i> and <i>1.2 MB of 3 MB
 * arrived</i>, without an action: the reader can neither cancel nor save it.
 *
 * <p>It has no name and no type: a sender's device tells them only with the message, so that nobody learns what the
 * file is before it is there. The {@linkplain #getSender() sender}, the {@linkplain #getSize() size} and the
 * {@linkplain #getAnnouncedAt() time it was announced} are fixed; the bytes arrived are a property, and the card follows
 * every change at once.
 *
 * <p>Like every model object of the chat, an arriving file is changed by the host on the JavaFX Application Thread
 * only.
 *
 * @since 1.1.0-RC3
 */
public class ChatArrivingFile {

    private final ChatPerson sender;
    private final long size;
    private final Instant announcedAt;
    private final LongProperty bytesArrived = new SimpleLongProperty(this, "bytesArrived", 0);

    /**
     * Creates a file another device uploads, of which nothing has arrived yet.
     *
     * @param sender      the person whose device uploads the file, the host's object of that person; the reader when
     *                    another device of the reader's own uploads it
     * @param size        the file's size in bytes
     * @param announcedAt when the host's backend announced the upload
     * @throws NullPointerException     when the sender or the time is null
     * @throws IllegalArgumentException when the size is negative
     * @since 1.1.0-RC3
     */
    public ChatArrivingFile(ChatPerson sender, long size, Instant announcedAt) {
        if (size < 0) {
            throw new IllegalArgumentException("the size of an arriving file is negative: " + size);
        }
        this.sender = Objects.requireNonNull(sender, "sender");
        this.size = size;
        this.announcedAt = Objects.requireNonNull(announcedAt, "announcedAt");
    }

    /**
     * Returns the person whose device uploads the file, which never changes. The card sits on this person's side and
     * shows their avatar and display name.
     *
     * @return the sender
     * @since 1.1.0-RC3
     */
    public final ChatPerson getSender() {
        return sender;
    }

    /**
     * Returns the file's size, which never changes.
     *
     * @return the size in bytes
     * @since 1.1.0-RC3
     */
    public final long getSize() {
        return size;
    }

    /**
     * Returns when the host's backend announced the upload, which never changes. The card shows it in the time zone of
     * the reader's computer.
     *
     * @return the time
     * @since 1.1.0-RC3
     */
    public final Instant getAnnouncedAt() {
        return announcedAt;
    }

    /**
     * How many bytes of the file have arrived so far, 0 by default. The host sets it whenever its backend reports more,
     * and the card's bar and line show it at once; a value below 0 shows as 0, one above the size as the whole file.
     *
     * @return the property of the bytes arrived
     * @since 1.1.0-RC3
     */
    public final LongProperty bytesArrivedProperty() {
        return bytesArrived;
    }

    /**
     * Returns how many bytes of the file have arrived so far.
     *
     * @return the bytes arrived
     * @since 1.1.0-RC3
     */
    public final long getBytesArrived() {
        return bytesArrived.get();
    }

    /**
     * Sets how many bytes of the file have arrived so far.
     *
     * @param bytes the bytes arrived
     * @since 1.1.0-RC3
     */
    public final void setBytesArrived(long bytes) {
        bytesArrived.set(bytes);
    }

    /**
     * Returns a text that names the file by size and sender, for logs and tests.
     *
     * @return the file's size and sender's id
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatArrivingFile[" + size + " bytes, " + sender.getId() + "]";
    }
}
