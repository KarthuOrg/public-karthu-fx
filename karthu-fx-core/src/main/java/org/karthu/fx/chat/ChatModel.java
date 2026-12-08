package org.karthu.fx.chat;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * The chat's shared model, one per window, given to the constructor of each of the chat's components: the reader,
 * the rooms, the room that is open, and the texts. The host creates it, fills it from its backend, and keeps it up to
 * date as its backend reports changes; the components show every change at once.
 *
 * <p><b>Who writes what.</b> The host creates the model objects ({@link ChatPerson}, {@link ChatRoom},
 * {@link ChatMessage}) and sets their properties, on the JavaFX Application Thread only. The components read the
 * model and never copy a model object: they show the host's objects and hand the same objects back. The one property a
 * component writes is the {@linkplain #openRoomProperty() open room}, when the reader opens a room in a list; the host
 * may set it too, and listens to it to mark the room read in its backend.
 *
 * <p><b>Nothing is stored.</b> The components store nothing; what the host's backend keeps, it keeps itself.
 *
 * @since 1.1.0-RC3
 */
public class ChatModel {

    private final ObjectProperty<ChatPerson> me = new SimpleObjectProperty<>(this, "me");
    private final ObservableList<ChatRoom> rooms = FXCollections.observableArrayList();
    private final ObjectProperty<ChatRoom> openRoom = new SimpleObjectProperty<>(this, "openRoom") {
        /** Reads the room's unread count before any listener, such as the host's that marks the room read, runs. */
        @Override
        protected void invalidated() {
            ChatRoom room = get();
            unreadAtOpen = room == null ? 0 : room.getUnreadCount();
        }
    };
    /** The open room's unread count at the moment it opened. */
    private int unreadAtOpen;
    private final ChatTexts texts = new ChatTexts();

    /**
     * Creates a model without reader, rooms and open room, with the English texts.
     *
     * @since 1.1.0-RC3
     */
    public ChatModel() {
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
     * {@linkplain ChatRoom#unreadCountProperty() unread count} as it was when the room opened, before any listener ran,
     * tells the chat view where to draw the line <i>New messages</i>. A change shows at once.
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
     * The open room's unread count at the moment it opened, read before any listener of the open room ran, such as the
     * host's that marks the room read; 0 while no room is open.
     */
    int unreadAtOpen() {
        return unreadAtOpen;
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
