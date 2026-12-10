package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.Objects;

/**
 * The chat's shared model, one per window, given to the constructor of each of the chat's components: the reader, the
 * rooms, the room that is open, the connection, the reader's switch <i>Show me online</i>, the layout of the list's
 * folders, the reader's storage use, and the texts. The host creates it, fills it from its backend, and keeps it up to
 * date as its backend reports changes; the components show every change at once.
 *
 * <p><b>Who writes what.</b> The host creates the model objects ({@link ChatPerson}, {@link ChatRoom},
 * {@link ChatMessage}, {@link ChatFile}, {@link ChatArrivingFile}) and sets their properties, on the JavaFX Application
 * Thread only. The components read the model and never copy a model object: they show the host's objects and hand the
 * same objects back. Three properties a component writes: the {@linkplain #openRoomProperty() open room}, when the
 * reader opens a room in the {@link ChatList}, which the host may set too and listens to, to mark the room read in its
 * backend; the {@linkplain #showMeOnlineProperty() reader's switch}, when the reader flips it in the list, which the
 * host listens to, to send it to its backend; and the {@linkplain #layoutProperty() layout} of the list's folders,
 * which the host sets at the start and the list writes on every change the reader makes, for the host to store.
 *
 * <p><b>Two ways back to the host.</b> What the components offer of their own, such as sending a message, deleting one
 * or making a new room, reaches the host through their handlers, the {@code onX} properties of the
 * {@link ChatView} and the {@link ChatList}, which the host sets once. What the host offers room by room, as its
 * backend allows, it puts into the model as {@link ChatAction}s that carry their own call: a room's
 * {@linkplain ChatRoom#noticeProperty() notice} ({@link ChatNotice}), its {@linkplain ChatRoom#getMemberLines() member
 * lines} ({@link ChatMemberLine}) and {@linkplain ChatRoom#getRoomActions() room actions}, and its
 * {@linkplain ChatRoom#getListActions() actions in the list}. The host changes those with the room's state, and a
 * component shows only what is there; an action returns the stage of its doing, while which its buttons wait.
 *
 * <p><b>Nothing is stored.</b> The components store nothing; what the host's backend keeps, it keeps itself.
 *
 * <p>The {@link ChatView} writes two properties of a room: its {@linkplain ChatRoom#saveModeProperty() save mode} and
 * {@linkplain ChatRoom#saveFolderProperty() save folder}, from the room's settings and after a save into a folder the
 * reader chose, which the host listens to, to store them per device.
 *
 * @since 1.1.0-RC3
 */
public class ChatModel {

    /** The storage use or limit the host does not know. */
    private static final long UNKNOWN = -1;

    private final ObjectProperty<ChatPerson> me = new SimpleObjectProperty<>(this, "me");
    private final ObservableList<ChatRoom> rooms = FXCollections.observableArrayList();
    private final ObjectProperty<ChatRoom> openRoom = new SimpleObjectProperty<>(this, "openRoom") {
        /**
         * Reads the room's unread messages before any listener, such as the host's that marks the room read, runs.
         */
        @Override
        protected void invalidated() {
            ChatRoom room = get();
            unreadAtOpen = room == null ? 0 : unreadMessages(room);
        }
    };
    /** The open room's unread messages at the moment it opened, or the reader last returned to it. */
    private int unreadAtOpen;
    /** How often the reader returned to the open room, which the chat view follows. */
    private final ReadOnlyIntegerWrapper returns = new ReadOnlyIntegerWrapper(this, "returns");
    private final ObjectProperty<ChatConnection> connection =
            new SimpleObjectProperty<>(this, "connection", ChatConnection.connected()) {
                @Override
                public void set(ChatConnection newConnection) {
                    super.set(Objects.requireNonNull(newConnection, "connection"));
                }
            };
    /** Whether the connection is there, for the parts of the components that are off without it. */
    private final ReadOnlyBooleanWrapper connected = new ReadOnlyBooleanWrapper(this, "connected");
    private final BooleanProperty showMeOnline = new SimpleBooleanProperty(this, "showMeOnline", false);
    private final ObjectProperty<ChatLayout> layout =
            new SimpleObjectProperty<>(this, "layout", ChatLayout.EMPTY) {
                @Override
                public void set(ChatLayout newLayout) {
                    super.set(Objects.requireNonNull(newLayout, "layout"));
                }
            };
    private final LongProperty storageUsed = new SimpleLongProperty(this, "storageUsed", UNKNOWN);
    private final LongProperty storageLimit = new SimpleLongProperty(this, "storageLimit", UNKNOWN);
    private final ChatTexts texts = new ChatTexts();

    /**
     * Creates a model without reader, rooms and open room, connected, with the English texts.
     *
     * @since 1.1.0-RC3
     */
    public ChatModel() {
        connected.bind(Bindings.createBooleanBinding(() -> getConnection().isConnected(), connection));
    }

    /**
     * The reader, the person the window belongs to. A message whose author has the reader's
     * {@linkplain ChatPerson#getId() id} is the reader's own and sits on the right. Null, the default, while the
     * host's backend does not know the reader yet, as while a device waits for its confirmation: then every message is
     * someone else's. A change shows at once.
     *
     * @return the property of the reader
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatPerson> meProperty() {
        return me;
    }

    /**
     * Returns the reader.
     *
     * @return the reader, null while it is not known
     * @since 1.1.0-RC3
     */
    public final ChatPerson getMe() {
        return me.get();
    }

    /**
     * Sets the reader.
     *
     * @param me the reader, null while it is not known
     * @since 1.1.0-RC3
     */
    public final void setMe(ChatPerson me) {
        this.me.set(me);
    }

    /**
     * Whether a person is the reader: the reader has the person's id. A person is never the reader while the reader is
     * not known, so that every member of a room is another then.
     */
    boolean isReader(ChatPerson person) {
        ChatPerson reader = me.get();
        return reader != null && person != null && reader.getId().equals(person.getId());
    }

    /**
     * Returns the reader's rooms, which the host adds and removes as its backend reports them.
     *
     * @return the live list of the rooms
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatRoom> getRooms() {
        return rooms;
    }

    /**
     * The room the chat view shows, null, the default, while none is open. A list sets it when the reader opens a
     * room, and the host may set it too. The host listens to it to mark the room read in its backend; the room's
     * {@linkplain ChatRoom#unreadCountProperty() unread count} less what the host counts
     * {@linkplain ChatRoom#unreadBesidesMessagesProperty() besides the messages}, as both were when the room opened,
     * before any listener ran, tells the chat view where to draw the line <i>New messages</i>. A change shows at once.
     *
     * @return the property of the open room
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatRoom> openRoomProperty() {
        return openRoom;
    }

    /**
     * Returns the room the chat view shows.
     *
     * @return the open room, null while none is open
     * @since 1.1.0-RC3
     */
    public final ChatRoom getOpenRoom() {
        return openRoom.get();
    }

    /**
     * Sets the room the chat view shows.
     *
     * @param room the room to open, null to close the open one
     * @since 1.1.0-RC3
     */
    public final void setOpenRoom(ChatRoom room) {
        openRoom.set(room);
    }

    /**
     * Tells the chat that the reader returns to the open room, as when the host's window comes back to the front after
     * the reader had it in the background while the room stayed open. Meanwhile the host left what arrived in the room
     * unread, as its backend counts it. The model reads the open room's {@linkplain ChatRoom#unreadCountProperty()
     * unread count} and what the host counts {@linkplain ChatRoom#unreadBesidesMessagesProperty() besides the messages}
     * anew at once, as when the room opens, so the host calls this method before it marks the room read. The chat view
     * then draws the line <i>New messages</i> above that many messages by others, the count less what it holds besides
     * them, and brings the list to the line only when it showed the newest row, so that a reader who scrolled up keeps
     * the place; with no unread message it stays as it was:
     * <pre>{@code
     * stage.focusedProperty().addListener((observable, was, focused) -> {
     *     ChatRoom room = model.getOpenRoom();
     *     if (focused && room != null && room.getUnreadCount() > 0) {
     *         model.readerReturns();
     *         backend.markRead(room);
     *         room.setUnreadCount(0);
     *     }
     * });
     * }</pre>
     * It does nothing while no room is open.
     *
     * @since 1.1.0-RC3
     */
    public final void readerReturns() {
        ChatRoom room = getOpenRoom();
        if (room == null) {
            return;
        }
        unreadAtOpen = unreadMessages(room);
        returns.set(returns.get() + 1);
    }

    /**
     * The open room's unread messages at the moment it opened or the reader last returned to it, read before any
     * listener ran, such as the host's that marks the room read; 0 while no room is open.
     */
    int unreadAtOpen() {
        return unreadAtOpen;
    }

    /**
     * How many of a room's unread are messages: its unread count without what the host counts besides them, never
     * below 0.
     */
    private static int unreadMessages(ChatRoom room) {
        return Math.max(0, room.getUnreadCount() - Math.max(0, room.getUnreadBesidesMessages()));
    }

    /**
     * Counts the reader's returns to the open room: a listener of it learns of each return, after the model read the
     * room's unread count anew. The model holds a chat view's listener weakly.
     */
    ReadOnlyIntegerProperty returnsProperty() {
        return returns.getReadOnlyProperty();
    }

    /**
     * The state of the connection to the host's backend, {@linkplain ChatConnection#connected() connected} by
     * default. The host sets a new value whenever its backend reports a change. In every state but
     * {@link ChatConnection.State#CONNECTED CONNECTED} the chat view shows a notice above the input, which keeps what
     * the reader typed and is disabled until the connection is back. Setting null throws a
     * {@link NullPointerException}.
     *
     * @return the property of the connection
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatConnection> connectionProperty() {
        return connection;
    }

    /**
     * Returns the state of the connection to the host's backend.
     *
     * @return the connection, {@linkplain ChatConnection#connected() connected} until the host sets another
     * @since 1.1.0-RC3
     */
    public final ChatConnection getConnection() {
        return connection.get();
    }

    /**
     * Sets the state of the connection to the host's backend.
     *
     * @param connection the connection, not null
     * @throws NullPointerException if the connection is null
     * @since 1.1.0-RC3
     */
    public final void setConnection(ChatConnection connection) {
        this.connection.set(connection);
    }

    /**
     * Whether the connection is there, in the state {@link ChatConnection.State#CONNECTED CONNECTED}: what a part of a
     * component that is off without the connection binds to, as the input does, such as
     * {@code button.disableProperty().bind(model.connectedProperty().not())}. The model holds such a binding weakly.
     */
    ReadOnlyBooleanProperty connectedProperty() {
        return connected.getReadOnlyProperty();
    }

    /** Whether the connection is there, in the state {@link ChatConnection.State#CONNECTED CONNECTED}. */
    boolean isConnected() {
        return connected.get();
    }

    /**
     * The reader's switch <i>Show me online</i>: whether the others may see the reader online, false by default. The
     * host sets it from its backend at the start; a {@link ChatList} writes it when the reader flips its switch, and
     * the host listens to it and sends it to its backend. The switch is disabled while the connection is not there or
     * the {@linkplain #meProperty() reader} is not known. Whether the reader shows as online is the reader's own
     * {@linkplain ChatPerson#onlineProperty() online} property, which the host sets as its backend reports it.
     *
     * @return the property of the reader's switch
     * @since 1.1.0-RC3
     */
    public final BooleanProperty showMeOnlineProperty() {
        return showMeOnline;
    }

    /**
     * Returns whether the others may see the reader online.
     *
     * @return the state of the reader's switch
     * @since 1.1.0-RC3
     */
    public final boolean isShowMeOnline() {
        return showMeOnline.get();
    }

    /**
     * Sets whether the others may see the reader online.
     *
     * @param show true to let the others see the reader online
     * @since 1.1.0-RC3
     */
    public final void setShowMeOnline(boolean show) {
        showMeOnline.set(show);
    }

    /**
     * The layout of the {@link ChatList}'s folders: which rooms lie in which of the reader's folders, in which order,
     * and which folders are unfolded; {@link ChatLayout#EMPTY} by default, every room at the top level. The host sets
     * the saved layout at the start, and may set a newer one at any time, such as one another device of the reader
     * stored. A list writes a new layout on every change the reader makes, a folder made, renamed, deleted, folded or
     * unfolded, a room or a folder moved, and the host listens to it and stores it. Setting null throws a
     * {@link NullPointerException}.
     *
     * @return the property of the layout
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatLayout> layoutProperty() {
        return layout;
    }

    /**
     * Returns the layout of the list's folders.
     *
     * @return the layout, {@link ChatLayout#EMPTY} until the host or a list sets another
     * @since 1.1.0-RC3
     */
    public final ChatLayout getLayout() {
        return layout.get();
    }

    /**
     * Sets the layout of the list's folders, such as the one the host stored.
     *
     * @param layout the layout, not null
     * @throws NullPointerException if the layout is null
     * @since 1.1.0-RC3
     */
    public final void setLayout(ChatLayout layout) {
        this.layout.set(layout);
    }

    // --- The reader's storage ----------------------------------------------------------------------------------------

    /**
     * How many bytes of the host's storage the reader's files take, -1, the default, while the host does not know it;
     * every negative value means unknown. The host sets it from its backend and again whenever it changes, such as
     * after a file was sent or deleted. While both this and the {@linkplain #storageLimitProperty() limit} are known,
     * the chat view's tab <i>Files</i> shows the line <i>9.8 GB of 50 GB used</i> (see
     * {@link ChatTexts#storageTextProperty()}). A change shows at once.
     *
     * @return the property of the reader's storage use in bytes
     * @since 1.1.0-RC3
     */
    public final LongProperty storageUsedProperty() {
        return storageUsed;
    }

    /**
     * Returns how many bytes of the host's storage the reader's files take.
     *
     * @return the bytes, negative while not known
     * @since 1.1.0-RC3
     */
    public final long getStorageUsed() {
        return storageUsed.get();
    }

    /**
     * Sets how many bytes of the host's storage the reader's files take.
     *
     * @param bytes the bytes, negative for unknown
     * @since 1.1.0-RC3
     */
    public final void setStorageUsed(long bytes) {
        storageUsed.set(bytes);
    }

    /**
     * How many bytes of the host's storage the reader's files may take at most, -1, the default, while the host does
     * not know it or has no limit; every negative value means unknown. The host sets it from its backend. While both
     * this and the {@linkplain #storageUsedProperty() use} are known, the chat view's tab <i>Files</i> shows the line
     * of the reader's storage use. A change shows at once.
     *
     * @return the property of the reader's storage limit in bytes
     * @since 1.1.0-RC3
     */
    public final LongProperty storageLimitProperty() {
        return storageLimit;
    }

    /**
     * Returns how many bytes of the host's storage the reader's files may take at most.
     *
     * @return the bytes, negative while not known
     * @since 1.1.0-RC3
     */
    public final long getStorageLimit() {
        return storageLimit.get();
    }

    /**
     * Sets how many bytes of the host's storage the reader's files may take at most.
     *
     * @param bytes the bytes, negative for unknown
     * @since 1.1.0-RC3
     */
    public final void setStorageLimit(long bytes) {
        storageLimit.set(bytes);
    }

    /**
     * Returns the texts of the model's components, each a property with an English default that the host sets to
     * translate them.
     *
     * @return the texts, always the same object
     * @since 1.1.0-RC3
     */
    public final ChatTexts getTexts() {
        return texts;
    }
}
