package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.nio.file.Path;
import java.util.Objects;

/**
 * A conversation: the reader with one other person ({@link ChatRoomKind#DIRECT}), with several
 * ({@link ChatRoomKind#GROUP}) or alone ({@link ChatRoomKind#PERSONAL}). The host creates a room per conversation, puts
 * it into {@link ChatModel#getRooms()}, and keeps its properties and lists up to date as its backend reports changes;
 * the components show every change at once.
 *
 * <p>A room has a fixed {@linkplain #getId() id} and {@linkplain #getKind() kind}, a {@linkplain #titleProperty()
 * title}, its {@linkplain #getMembers() members} and those of them {@linkplain #getTyping() typing} right now, the
 * {@linkplain #getMessages() messages} the host has loaded, oldest first, whether {@linkplain #hasOlderProperty() older
 * messages} exist that are not loaded, every {@linkplain #getFiles() file} of the room, the files the reader
 * {@linkplain #getUploads() sends} and those another device is {@linkplain #getArrivingFiles() uploading}, and how much
 * the reader has
 * {@linkplain #unreadCountProperty() not read}: messages, and what the host counts
 * {@linkplain #unreadBesidesMessagesProperty() besides them}.
 *
 * <p>Two properties the chat view writes: the room's {@linkplain #saveModeProperty() save mode} and
 * {@linkplain #saveFolderProperty() save folder}, which the reader sets in the view's settings of the room and a save
 * into a folder the reader chose updates. The host stores both per device and sets them again at the start.
 *
 * <p>Like every model object of the chat, a room is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class ChatRoom {

    private final String id;
    private final ChatRoomKind kind;
    private final StringProperty title = new SimpleStringProperty(this, "title");
    private final ObservableList<ChatPerson> members = FXCollections.observableArrayList();
    private final ObservableList<ChatPerson> typing = new NonNullList<>("people typing");
    private final ObservableList<ChatMessage> messages = FXCollections.observableArrayList();
    private final ObservableList<ChatFile> uploads = FXCollections.observableArrayList();
    private final ObservableList<ChatArrivingFile> arrivingFiles = FXCollections.observableArrayList();
    private final ObservableList<ChatFile> files = FXCollections.observableArrayList();
    private final ObservableList<ChatLine> lines = new NonNullList<>("lines");
    private final BooleanProperty hasOlder = new SimpleBooleanProperty(this, "hasOlder", false);
    private final IntegerProperty unreadCount = new SimpleIntegerProperty(this, "unreadCount", 0);
    private final IntegerProperty unreadBesidesMessages =
            new SimpleIntegerProperty(this, "unreadBesidesMessages", 0);
    private final ObjectProperty<ChatSaveMode> saveMode =
            new SimpleObjectProperty<>(this, "saveMode", ChatSaveMode.ASK) {
                @Override
                public void set(ChatSaveMode newMode) {
                    super.set(Objects.requireNonNull(newMode, "saveMode"));
                }
            };
    private final ObjectProperty<Path> saveFolder = new SimpleObjectProperty<>(this, "saveFolder");
    private final ObjectProperty<ChatSound> notificationSound = new SimpleObjectProperty<>(this, "notificationSound");
    private final DoubleProperty volume = new SimpleDoubleProperty(this, "volume", 0.5) {
        /** Keeps the volume within its range, whatever a host or a slider sets. */
        @Override
        public void set(double newVolume) {
            super.set(Math.clamp(newVolume, 0.0, 1.0));
        }
    };
    private final StringProperty mark = new SimpleStringProperty(this, "mark");
    private final ObjectProperty<ChatMessage> outgoingRing = new SimpleObjectProperty<>(this, "outgoingRing");
    private final ObjectProperty<ChatNotice> notice = new SimpleObjectProperty<>(this, "notice");
    private final ObservableList<ChatMemberLine> memberLines = new NonNullList<>("member lines");
    private final ObservableList<ChatAction> roomActions = new NonNullList<>("room actions");
    private final ObservableList<ChatAction> listActions = new NonNullList<>("list actions");
    private final ImportantMessages importantMessages;

    /**
     * Creates a room without members and messages, with nothing older and nothing unread.
     *
     * @param id    the room's id, fixed, such as the room name of the host's backend
     * @param kind  the kind of the conversation, fixed
     * @param title the room's title, such as <i>Family</i> or, for a direct conversation, the other person's display
     *              name; null for none
     * @throws NullPointerException     when the id or the kind is null
     * @throws IllegalArgumentException when the id is blank
     * @since 1.1.0-RC3
     */
    public ChatRoom(String id, ChatRoomKind kind, String title) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        if (id.isBlank()) {
            throw new IllegalArgumentException("the id of a chat room is blank");
        }
        this.id = id;
        this.kind = kind;
        importantMessages = new ImportantMessages(kind, messages);
        setTitle(title);
    }

    /**
     * Returns the room's id, which never changes.
     *
     * @return the id
     * @since 1.1.0-RC3
     */
    public final String getId() {
        return id;
    }

    /**
     * Returns the kind of the conversation, which never changes.
     *
     * @return the kind
     * @since 1.1.0-RC3
     */
    public final ChatRoomKind getKind() {
        return kind;
    }

    /**
     * The room's title, set by the host, such as <i>Family</i>, or for a direct conversation the other person's
     * display name. The header shows it; a change shows at once.
     *
     * @return the title property
     * @since 1.1.0-RC3
     */
    public final StringProperty titleProperty() {
        return title;
    }

    /**
     * Returns the room's title.
     *
     * @return the title, null for none
     * @since 1.1.0-RC3
     */
    public final String getTitle() {
        return title.get();
    }

    /**
     * Sets the room's title.
     *
     * @param title the title, null for none
     * @since 1.1.0-RC3
     */
    public final void setTitle(String title) {
        this.title.set(title);
    }

    /**
     * Returns the room's members, the reader among them: for a direct conversation the reader and the other person,
     * for a group everyone in it, for the personal conversation the reader alone. A change of the list shows at once.
     *
     * @return the live list of the members
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatPerson> getMembers() {
        return members;
    }

    /**
     * Returns the people writing in the room right now, in the order the host gives them: the host fills the list from
     * its backend and the library never writes it. The chat view shows the list of the open room, in a group and in a
     * direct conversation alike, as a bubble at the end of the conversation, with the avatars of the first three and
     * <i>Anna is typing</i>, <i>Anna and Ben are typing</i>, <i>Anna, Ben and Carl are typing</i> or, from four on,
     * <i>Several people are typing</i>; in the personal conversation nothing. It leaves the reader out, should the host put the reader in, and shows a person
     * the host put in twice once. The host takes a writer out in the same step in which it adds the writer's message to
     * the {@linkplain #getMessages() messages}, so that the message takes the hint's place without a gap, and when its
     * backend reports that the writer stopped. A change of the list shows at once. The list refuses a null person with
     * a {@link NullPointerException}.
     *
     * @return the live list of the people writing in the room
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatPerson> getTyping() {
        return typing;
    }

    /**
     * Returns the messages the host has loaded, ordered by {@linkplain ChatMessage#getNumber() number}, oldest first:
     * the newest part of the conversation, not necessarily the whole history (see {@link #hasOlderProperty()}). The
     * host adds a new message at the end; a change of the list shows at once. When something fixed of a message changes
     * later, such as its author once a key arrives, or its file, the host replaces it at its index
     * ({@code set(index, replacement)}): the chat view shows the replacement in its place, and the line <i>New
     * messages</i> that stood above the message stands above the replacement.
     *
     * @return the live list of the loaded messages
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatMessage> getMessages() {
        return messages;
    }

    /** The important ones among the room's messages, kept as they come, change and go. */
    ImportantMessages importantMessages() {
        return importantMessages;
    }

    /**
     * Returns the files the reader sends into the room, in the order the reader sent them. They are not messages yet:
     * the chat view shows each as the reader's own card among the messages at the time the reader sent it, its
     * {@linkplain ChatFile#getSharedAt() time shared}, with the state of its
     * {@linkplain ChatFile#transferProperty() transfer}. The host puts a file in when the reader sends it through the
     * view's {@link ChatView#onSendFilesProperty() onSendFiles}, takes it out once its message arrives in
     * {@link #getMessages()}, and when the reader closes the card of a file that was not sent
     * ({@link ChatView#onDismissProperty() onDismiss}). A change of the list shows at once. The host gives the message
     * of a sent file the upload's {@link ChatFile} object, not a copy: the view then shows the message where the upload
     * stood while it shows the room. Uploads whose files have a {@linkplain ChatFile#getGroup() group} show with the
     * group's messages on one card (see {@link ChatFileGroup}).
     *
     * @return the live list of the files the reader sends
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatFile> getUploads() {
        return uploads;
    }

    /**
     * Returns the files another device is uploading into the room, in the order their uploads were announced. They are
     * not messages yet, and their name and type are not known before their message arrives: the chat view shows each
     * as a card on its {@linkplain ChatArrivingFile#getSender() sender's} side among the messages at the time its
     * upload was announced, as the reader's {@linkplain #getUploads() uploads} at theirs, with the file's size, that
     * time and the bytes arrived, without an action. The host puts a file in when its backend announces the upload,
     * sets its {@linkplain ChatArrivingFile#bytesArrivedProperty() bytes arrived} as they come in, and takes it out
     * when the upload ended, whether its message arrived in {@link #getMessages()} or the upload was dropped. A change
     * of the list shows at once.
     *
     * @return the live list of the files another device is uploading
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatArrivingFile> getArrivingFiles() {
        return arrivingFiles;
    }

    /**
     * Returns every file of the room, for the chat view's tab <i>Files</i>: the files of all its messages, also of
     * those not {@linkplain #getMessages() loaded}, complete and independent of the loaded messages, in any order, as
     * the tab sorts them itself. The host fills it from its backend, adds the file of a new message and takes out the
     * file of a deleted one. A file that is also a loaded message's {@linkplain ChatMessage#getFile() file} is the same
     * object in both places, so that its {@linkplain ChatFile#transferProperty() transfer} and
     * {@linkplain ChatFile#savedToProperty() savedTo} show alike in the conversation and in the tab. A change of the
     * list shows at once.
     *
     * @return the live list of the room's files
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatFile> getFiles() {
        return files;
    }

    /**
     * Returns the lines of the room's history between its messages, each a text and a time without an author, such as
     * <i>Anna invited Ben</i>, in any order: the chat view places each by its {@linkplain ChatLine#getTime() time},
     * after the loaded messages sent at or before it and before the first sent after it, centred, with its time. While
     * the room {@linkplain #hasOlderProperty() has older messages}, a line older than the oldest loaded message waits
     * until the messages around it are loaded. A line never counts as unread by itself: the host leaves it out of the
     * {@linkplain #unreadCountProperty() unread count}, and the line <i>New messages</i> stands above a message. The
     * host adds a line as its backend reports what happened, and may hold every line of the room at once. A change of
     * the list shows at once. The list refuses a null line with a {@link NullPointerException}.
     *
     * @return the live list of the room's lines
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatLine> getLines() {
        return lines;
    }

    /**
     * Whether older messages exist than the oldest of {@link #getMessages()}, false by default. While true, the chat
     * view asks the host for them through {@link ChatView#onLoadOlderProperty() onLoadOlder} as the reader scrolls near
     * the oldest loaded message; while false, it says <i>This is the start of the conversation</i> above it.
     *
     * @return the property of older messages
     * @since 1.1.0-RC3
     */
    public final BooleanProperty hasOlderProperty() {
        return hasOlder;
    }

    /**
     * Returns whether older messages exist than the loaded ones.
     *
     * @return true while older messages exist
     * @since 1.1.0-RC3
     */
    public final boolean hasOlder() {
        return hasOlder.get();
    }

    /**
     * Sets whether older messages exist than the loaded ones.
     *
     * @param hasOlder true while older messages exist
     * @since 1.1.0-RC3
     */
    public final void setHasOlder(boolean hasOlder) {
        this.hasOlder.set(hasOlder);
    }

    /**
     * How much of the room the reader has not read, 0 by default, as the host's backend counts it: the messages by
     * others that were not deleted, the files of a {@linkplain ChatFile#getGroup() group} as one message, which the
     * host counts for the first of its messages the reader has not seen and not for the later ones, and what the host
     * counts besides them, such as an invitation the reader has not seen, which it states in
     * {@link #unreadBesidesMessagesProperty()}. It rises while the room is closed and goes back to 0 when the host
     * marks the room read. A rise plays the room's {@linkplain #notificationSoundProperty() notification sound}, but
     * not for a ring, which rings instead ({@link ChatModel#ringSoundProperty()}): so the host adds a message to the
     * room's {@linkplain #getMessages() messages} before it raises the count for it. The chat list shows it in the
     * room's row and in the sums of its folders. The chat view
     * reads it as the room opens, before the host marks it read, and draws the line <i>New messages</i> above the
     * first of the unread messages, the count less what the host counts besides them, counting back from the newest,
     * a group of files as one where its card stands, and passing over the reader's own and the deleted ones; it reads
     * it again when the host tells the model that the reader returns to the open room
     * ({@link ChatModel#readerReturns()}), for a window that was in the background while messages arrived.
     *
     * @return the property of the unread count
     * @since 1.1.0-RC3
     */
    public final IntegerProperty unreadCountProperty() {
        return unreadCount;
    }

    /**
     * Returns how much of the room the reader has not read.
     *
     * @return the unread count
     * @since 1.1.0-RC3
     */
    public final int getUnreadCount() {
        return unreadCount.get();
    }

    /**
     * Sets how much of the room the reader has not read.
     *
     * @param count the unread count
     * @since 1.1.0-RC3
     */
    public final void setUnreadCount(int count) {
        unreadCount.set(count);
    }

    /**
     * How much of the room's {@linkplain #unreadCountProperty() unread count} the host counts besides its messages, 0
     * by default: what the reader has not seen that is no message, such as an invitation into the room, the reader's
     * removal from it or its deletion, which the room's {@linkplain #noticeProperty() notice} tells. The chat list
     * shows the whole unread count, in the room's row and in the sums of its folders, as the host's sum of the rooms'
     * counts does, while the chat view draws the line <i>New messages</i> above the unread messages alone, the unread
     * count less this, so that the line never stands above a message the reader read long ago. A count below 0 counts
     * as 0.
     *
     * <p>The model reads it with the unread count, as a room opens and when the reader returns
     * ({@link ChatModel#readerReturns()}), before any listener of the host runs. So the host sets both together as its
     * backend counts them, when they change and not in its listener of the open room, and both back to 0 when it marks
     * the room read:
     * <pre>{@code
     * int besides = invitationSeen ? 0 : 1;
     * room.setUnreadCount(unreadMessages + besides);
     * room.setUnreadBesidesMessages(besides);
     * }</pre>
     * A host that counts nothing besides messages leaves it at 0.
     *
     * @return the property of what the unread count holds besides messages
     * @since 1.1.0-RC3
     */
    public final IntegerProperty unreadBesidesMessagesProperty() {
        return unreadBesidesMessages;
    }

    /**
     * Returns how much of the unread count the host counts besides the room's messages.
     *
     * @return what the unread count holds besides messages
     * @since 1.1.0-RC3
     */
    public final int getUnreadBesidesMessages() {
        return unreadBesidesMessages.get();
    }

    /**
     * Sets how much of the unread count the host counts besides the room's messages.
     *
     * @param count what the unread count holds besides messages, 0 for nothing
     * @since 1.1.0-RC3
     */
    public final void setUnreadBesidesMessages(int count) {
        unreadBesidesMessages.set(count);
    }

    // --- The room's state --------------------------------------------------------------------------------------------

    /**
     * The room's mark, the host's word for its state, such as <i>Invitation</i>, <i>Removed</i> or <i>Deleted</i>;
     * null, the default, or blank for none. The chat list shows it on the room's row, after the title and before the
     * unread count, and a screen reader says it after the title. A change shows at once.
     *
     * @return the property of the mark
     * @since 1.1.0-RC3
     */
    public final StringProperty markProperty() {
        return mark;
    }

    /**
     * Returns the room's mark.
     *
     * @return the mark, null for none
     * @since 1.1.0-RC3
     */
    public final String getMark() {
        return mark.get();
    }

    /**
     * Sets the room's mark.
     *
     * @param mark the mark, null or blank for none
     * @since 1.1.0-RC3
     */
    public final void setMark(String mark) {
        this.mark.set(mark);
    }

    /**
     * The room's notice, which takes the place of the chat view's input while it is set: the host's text and the
     * actions it offers, such as an invitation with <i>Accept</i> and <i>Decline</i>, or why the reader no longer
     * writes here; null, the default, for none, which shows the input. While the open room has a notice, the reader
     * sends nothing into it, neither a text nor files: the input with its paperclip is gone, a drop of files is refused
     * and <i>Share a file</i> is disabled. The reader still reads, saves and deletes as before. The notice shows on the
     * tab <i>Chat</i>, where the input would be, and its buttons are disabled while the connection is not there. A
     * change shows at once, also for the open room; null gives the input back with its draft.
     *
     * @return the property of the notice
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatNotice> noticeProperty() {
        return notice;
    }

    /**
     * Returns the room's notice.
     *
     * @return the notice, null for none
     * @since 1.1.0-RC3
     */
    public final ChatNotice getNotice() {
        return notice.get();
    }

    /**
     * Sets the room's notice, which takes the place of the input.
     *
     * @param notice the notice, null for none
     * @since 1.1.0-RC3
     */
    public final void setNotice(ChatNotice notice) {
        this.notice.set(notice);
    }

    /**
     * Returns the member lines, which the room's settings dialog shows under <i>Members</i>: the members and the
     * persons with an open invitation, each with the host's state, such as <i>Creator</i> or <i>Invited until 17
     * Dec</i>, and the actions the host offers for the person, such as <i>Remove</i> or <i>Withdraw</i>, in the host's
     * order. Empty, the default, for no members. While the room has member lines or {@linkplain #getRoomActions() room
     * actions}, the chat view's header shows the settings button, also without saving files. The host offers only what
     * the reader may do, and changes the lines as its backend reports; a change shows at once, also in an open dialog.
     * The list refuses a null line with a {@link NullPointerException}.
     *
     * @return the live list of the member lines
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatMemberLine> getMemberLines() {
        return memberLines;
    }

    /**
     * Returns the actions the host offers for the room as a whole, such as <i>Invite</i>, <i>Rename</i>, <i>Delete
     * room</i> or <i>Leave room</i>, which the room's settings dialog shows as buttons in a group of their own after
     * the members, in the host's order. Empty, the default, for none. The host offers only what the reader may do; a
     * change shows at once, also in an open dialog. The list refuses a null action with a
     * {@link NullPointerException}.
     *
     * @return the live list of the room's actions
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatAction> getRoomActions() {
        return roomActions;
    }

    /**
     * Returns the actions the host offers for the room in the {@link ChatList}'s context menu, after the list's own
     * entries of the room's row, in the host's order, such as <i>Remove from list</i> for a room that has ended for the
     * reader, deleted or left: the host forgets the room and takes it out of the model's rooms. Empty, the default,
     * for none. Each is a menu entry with the action's text, which asks first in a dialog over the list's window for
     * an action that asks; unlike the room's other actions, an entry stays enabled while the connection is not there,
     * since the list's actions may be the reader's own. The host offers only what the reader may do; the menu shows
     * the list as it is when it opens. The list refuses a null action with a {@link NullPointerException}.
     * <pre>{@code
     * room.getListActions().setAll(new ChatAction.Run("Remove from list", () -> {
     *     model.getRooms().remove(room);
     *     return backend.forget(room);
     * }));
     * }</pre>
     *
     * @return the live list of the room's actions in the chat list
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatAction> getListActions() {
        return listActions;
    }

    // --- Saving files ------------------------------------------------------------------------------------------------

    /**
     * How the room saves its files when the reader clicks <i>Save</i> on a file's card, {@link ChatSaveMode#ASK} by
     * default: asking where, or at once into the {@linkplain #saveFolderProperty() save folder}. The reader chooses it
     * in the chat view's settings of the room, which write it; the host stores it per device and sets it again at the
     * start. A room in {@link ChatSaveMode#FOLDER} mode without a save folder asks, as in {@code ASK} mode.
     *
     * @return the property of the save mode, which refuses null with a {@link NullPointerException}
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatSaveMode> saveModeProperty() {
        return saveMode;
    }

    /**
     * Returns how the room saves its files.
     *
     * @return the save mode
     * @since 1.1.0-RC3
     */
    public final ChatSaveMode getSaveMode() {
        return saveMode.get();
    }

    /**
     * Sets how the room saves its files.
     *
     * @param mode the save mode
     * @throws NullPointerException when the mode is null
     * @since 1.1.0-RC3
     */
    public final void setSaveMode(ChatSaveMode mode) {
        saveMode.set(mode);
    }

    /**
     * The room's folder for its files, null, the default, for none. In {@link ChatSaveMode#FOLDER} mode the files go
     * into it; in {@link ChatSaveMode#ASK} mode the save dialog starts in it, and the chat view sets it to the folder
     * the reader chose in the dialog. Without a folder, or while it is no folder on the computer, the dialog starts in
     * the reader's <i>Downloads</i> folder. The view's settings of the room write it too; the host stores it per
     * device and sets it again at the start.
     *
     * @return the property of the save folder
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Path> saveFolderProperty() {
        return saveFolder;
    }

    /**
     * Returns the room's folder for its files.
     *
     * @return the folder, null for none
     * @since 1.1.0-RC3
     */
    public final Path getSaveFolder() {
        return saveFolder.get();
    }

    /**
     * Sets the room's folder for its files.
     *
     * @param folder the folder, null for none
     * @since 1.1.0-RC3
     */
    public final void setSaveFolder(Path folder) {
        saveFolder.set(folder);
    }

    // --- The notification sound of an arriving message ---------------------------------------------------------------

    /**
     * The sound the chat plays when something new arrives in this room, null, the default, while the reader has not
     * chosen one: then the first of the model's {@linkplain ChatModel#getSounds() sounds} plays.
     * {@link ChatSound#NONE} is the reader's choice that the room stays silent. The reader chooses it in the chat
     * view's settings of the room, which write it; the host stores it per device and sets it again at the start, as
     * it does with the {@linkplain #saveModeProperty() save mode}.
     *
     * @return the property of the sound
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatSound> notificationSoundProperty() {
        return notificationSound;
    }

    /**
     * Returns the notification sound of an arriving message.
     *
     * @return the sound, null while the reader has not chosen one
     * @since 1.1.0-RC3
     */
    public final ChatSound getNotificationSound() {
        return notificationSound.get();
    }

    /**
     * Sets the notification sound of an arriving message.
     *
     * @param sound the sound, null while the reader has not chosen one
     * @since 1.1.0-RC3
     */
    public final void setNotificationSound(ChatSound sound) {
        notificationSound.set(sound);
    }

    /**
     * How loud the room's notification sound plays, from 0.0 for silent to 1.0 for the sound's own loudness, 0.5 by
     * default. A value outside the range becomes the nearest one inside it. The reader sets it in the chat view's
     * settings of the room, and the host stores it per device beside the {@linkplain #notificationSoundProperty()
     * sound}.
     *
     * @return the property of the volume
     * @since 1.1.0-RC3
     */
    public final DoubleProperty volumeProperty() {
        return volume;
    }

    /**
     * Returns how loud the room's notification sound plays.
     *
     * @return the volume, from 0.0 to 1.0
     * @since 1.1.0-RC3
     */
    public final double getVolume() {
        return volume.get();
    }

    /**
     * Sets how loud the room's notification sound plays.
     *
     * @param volume the volume, from 0.0 to 1.0; a value outside the range becomes the nearest one inside it
     * @since 1.1.0-RC3
     */
    public final void setVolume(double volume) {
        this.volume.set(volume);
    }

    // --- Ringing -----------------------------------------------------------------------------------------------------

    /**
     * The reader's ring that runs in this room, null, the default, while none does: the ring's message, whose content
     * is a {@link ChatContent.Ring}, which the host puts into the room's {@linkplain #getMessages() messages} and sets
     * here once its backend took the ring, and sets back to null once the ring ends, when the time the application
     * gives a ring is up, when the reader ends it or deletes it, here or on another device. While it is set, the bell
     * in the chat view's header shows a crossed bell and reads <i>End ring</i>, which hands the room to the view's
     * {@link ChatView#onEndRingProperty() onEndRing}; once it goes back to null after a ring the reader rang in the
     * view, the bell stays disabled for 30 seconds, so that a burst of clicks does not ring ten times. The view takes a
     * ring set within 30 seconds after the stage of its {@link ChatView#onRingProperty() onRing} succeeded for that
     * ring, and one set later for a ring from another device of the reader, which holds no bell.
     *
     * @return the property of the reader's running ring
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatMessage> outgoingRingProperty() {
        return outgoingRing;
    }

    /**
     * Returns the reader's ring that runs in this room.
     *
     * @return the ring's message, null while no ring of the reader's runs
     * @since 1.1.0-RC3
     */
    public final ChatMessage getOutgoingRing() {
        return outgoingRing.get();
    }

    /**
     * Sets the reader's ring that runs in this room.
     *
     * @param ring the ring's message, null once no ring of the reader's runs
     * @since 1.1.0-RC3
     */
    public final void setOutgoingRing(ChatMessage ring) {
        outgoingRing.set(ring);
    }

    /**
     * Returns a text that names the room by id, kind and title, for logs and tests.
     *
     * @return the room's id, kind and title
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatRoom[" + id + ", " + kind + ", " + getTitle() + "]";
    }
}
