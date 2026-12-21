package org.karthu.fx.chat;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;

/**
 * A file of the chat: the {@linkplain ChatMessage#getFile() file of a message}, or a file the reader sends, which is
 * an {@linkplain ChatRoom#getUploads() upload} of its room until its message arrives. The host creates it from what
 * its backend tells; the chat view shows it as a file card with the icon of its type, its name, its size and its type,
 * and while it moves, the state of its {@linkplain #transferProperty() transfer}.
 *
 * <p>A file the reader dropped together with others carries their {@linkplain #getGroup() group}, and the chat view
 * folds the files of a group into one card (see {@link ChatFileGroup}); a file without a group shows on a card of its
 * own.
 *
 * <p>The {@linkplain #getName() name}, {@linkplain #getSize() size}, {@linkplain #getType() type},
 * {@linkplain #getSender() sender}, the {@linkplain #getSharedAt() time it was shared} and the
 * {@linkplain #getGroup() group} are fixed. What changes is a property, and the card follows every change at once:
 * <ul>
 *   <li>{@linkplain #transferProperty() transfer}: the state of the file's transfer, null while nothing moves;</li>
 *   <li>{@linkplain #savedToProperty() savedTo}: where this device last saved the file, null while it did not.</li>
 * </ul>
 *
 * <p>Like every model object of the chat, a file is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class ChatFile {

    private final String name;
    private final long size;
    private final String type;
    private final ChatPerson sender;
    private final Instant sharedAt;
    private final ChatFileGroup group;
    private final ObjectProperty<ChatTransfer> transfer = new SimpleObjectProperty<>(this, "transfer");
    private final ObjectProperty<Path> savedTo = new SimpleObjectProperty<>(this, "savedTo");

    /**
     * Creates a file without a group that does not move and was not saved.
     *
     * @param name     the file's name, such as <i>Projektplan-v3.pdf</i>, without a folder
     * @param size     the file's size in bytes
     * @param type     the file's MIME type, such as <i>application/pdf</i>; null while the host does not know it
     * @param sender   the person who shares the file, the host's object of that person; for an upload the reader
     * @param sharedAt when the file was shared; for an upload when the reader started to send it
     * @throws NullPointerException     when the name, the sender or the time is null
     * @throws IllegalArgumentException when the name is blank or the size is negative
     * @since 1.1.0-RC3
     */
    public ChatFile(String name, long size, String type, ChatPerson sender, Instant sharedAt) {
        this(name, size, type, sender, sharedAt, null);
    }

    /**
     * Creates a file of a group of files dropped together that does not move and was not saved. Every file of the
     * group gets the same group, the uploads of one drop as the messages the other members receive.
     *
     * @param name     the file's name, such as <i>Projektplan-v3.pdf</i>, without a folder
     * @param size     the file's size in bytes
     * @param type     the file's MIME type, such as <i>application/pdf</i>; null while the host does not know it
     * @param sender   the person who shares the file, the host's object of that person; for an upload the reader
     * @param sharedAt when the file was shared; for an upload when the reader started to send it
     * @param group    the group of the files dropped together with this one; null for a file without a group
     * @throws NullPointerException     when the name, the sender or the time is null
     * @throws IllegalArgumentException when the name is blank or the size is negative
     * @since 1.1.0-RC3
     */
    public ChatFile(String name, long size, String type, ChatPerson sender, Instant sharedAt, ChatFileGroup group) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("the name of a chat file is blank");
        }
        if (size < 0) {
            throw new IllegalArgumentException("the size of a chat file is negative: " + size);
        }
        this.name = name;
        this.size = size;
        this.type = type;
        this.sender = Objects.requireNonNull(sender, "sender");
        this.sharedAt = Objects.requireNonNull(sharedAt, "sharedAt");
        this.group = group;
    }

    /**
     * Returns the file's name, which never changes.
     *
     * @return the name, without a folder
     * @since 1.1.0-RC3
     */
    public final String getName() {
        return name;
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
     * Returns the file's MIME type, which never changes. The card shows it beside the size and chooses the file's icon
     * by it.
     *
     * @return the type, such as <i>application/pdf</i>; null while the host does not know it
     * @since 1.1.0-RC3
     */
    public final String getType() {
        return type;
    }

    /**
     * Returns the person who shares the file: the author of its message, or for an upload the reader.
     *
     * @return the sender
     * @since 1.1.0-RC3
     */
    public final ChatPerson getSender() {
        return sender;
    }

    /**
     * Returns when the file was shared: for an upload when the reader started to send it. The upload's card shows it
     * in the time zone of the reader's computer.
     *
     * @return the time
     * @since 1.1.0-RC3
     */
    public final Instant getSharedAt() {
        return sharedAt;
    }

    /**
     * Returns the group of files the reader dropped together with this one, which never changes. The chat view folds
     * the messages and uploads of a room whose files have a group of the same id into one card.
     *
     * @return the group, null for a file without a group
     * @since 1.1.0-RC3
     */
    public final ChatFileGroup getGroup() {
        return group;
    }

    /**
     * The state of the file's transfer, null, the default, while nothing moves. The host sets a new state whenever its
     * backend reports a change, and the card shows it at once (see {@link ChatTransfer}).
     *
     * @return the property of the transfer
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatTransfer> transferProperty() {
        return transfer;
    }

    /**
     * Returns the state of the file's transfer.
     *
     * @return the state, null while nothing moves
     * @since 1.1.0-RC3
     */
    public final ChatTransfer getTransfer() {
        return transfer.get();
    }

    /**
     * Sets the state of the file's transfer.
     *
     * @param transfer the state, null while nothing moves
     * @since 1.1.0-RC3
     */
    public final void setTransfer(ChatTransfer transfer) {
        this.transfer.set(transfer);
    }

    /**
     * Where this device last saved the file, null, the default, while it did not. The host sets it once its backend
     * saved the file, and at the start for a file saved before. While nothing moves, the card of the message's file
     * then says <i>Saved to</i> and the folder, the path in its tooltip, with <i>Open</i> and <i>Show in folder</i>
     * (see {@link ChatView#onOpenFileProperty()} and {@link ChatView#onShowInFolderProperty()}).
     *
     * @return the property of the saved file's path
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Path> savedToProperty() {
        return savedTo;
    }

    /**
     * Returns where this device last saved the file.
     *
     * @return the path of the saved file, null while it was not saved
     * @since 1.1.0-RC3
     */
    public final Path getSavedTo() {
        return savedTo.get();
    }

    /**
     * Sets where this device last saved the file.
     *
     * @param path the path of the saved file, null while it was not saved
     * @since 1.1.0-RC3
     */
    public final void setSavedTo(Path path) {
        savedTo.set(path);
    }

    /**
     * Returns a text that names the file by name, size and sender, and its group, for logs and tests.
     *
     * @return the file's name, size and sender's id, and its group's id and count for a file with a group
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        String inGroup = group == null ? "" : ", group " + group.id() + " of " + group.count();
        return "ChatFile[" + name + ", " + size + " bytes, " + sender.getId() + inGroup + "]";
    }
}
