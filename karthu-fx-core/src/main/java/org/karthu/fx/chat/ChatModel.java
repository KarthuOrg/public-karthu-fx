package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
 * reader chose, which the host listens to, to store them per device. It writes one list of the model too: the
 * {@linkplain #getRecentEmojis() recently used emojis}, which its emoji picker changes with every emoji the reader
 * inserts, and which the host fills at the start and listens to, to store it per device.
 *
 * @since 1.1.0-RC3
 */
public class ChatModel {

    /** The storage use or limit the host does not know. */
    private static final long UNKNOWN = -1;

    private static final Logger log = LoggerFactory.getLogger(ChatModel.class);

    /** How long a model stays silent after a sound, so that a burst of messages plays its notification sound once. */
    private static final Duration QUIET = Duration.ofSeconds(2);

    /** Whether a player that threw has been logged: once a program run is enough. */
    private boolean playerLogged;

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
    private final ObservableList<ChatSound> sounds = FXCollections.observableArrayList();
    private final ObjectProperty<ChatSoundPlayer> soundPlayer =
            new SimpleObjectProperty<>(this, "soundPlayer", ChatSoundPlayer.standard()) {
                @Override
                public void set(ChatSoundPlayer newPlayer) {
                    super.set(Objects.requireNonNull(newPlayer, "soundPlayer"));
                }
            };
    private final BooleanProperty soundsOff = new SimpleBooleanProperty(this, "soundsOff", false);
    private final ObservableList<ChatRinging> ringings = new NonNullList<>("ringings");
    private final ObjectProperty<ChatSound> ringSound =
            new SimpleObjectProperty<>(this, "ringSound", ChatSound.ring(texts)) {
                @Override
                public void set(ChatSound newSound) {
                    super.set(Objects.requireNonNull(newSound, "ringSound"));
                }
            };
    private final DoubleProperty ringVolume = new SimpleDoubleProperty(this, "ringVolume", 0.5) {
        /** Keeps the volume within its range, whatever a host or a slider sets. */
        @Override
        public void set(double newVolume) {
            super.set(Math.clamp(newVolume, 0.0, 1.0));
        }
    };
    private final BooleanProperty ringMuted = new SimpleBooleanProperty(this, "ringMuted", false);
    private final ObservableList<String> recentEmojis = new NonNullList<>("recently used emojis");
    /** The one repetition of the ring sound for all that rings, made once the properties it watches are there. */
    private final RingTone ringTone;
    /** The unread count each room last reported, from its second one on; a room not in it has reported none. */
    private final Map<ChatRoom, Integer> counts = new IdentityHashMap<>();
    /** What watches each room of the model for its unread count and the rings added to it. */
    private final Map<ChatRoom, Watched> watchers = new IdentityHashMap<>();
    /** The clock of the quiet period, which a test replaces with one it advances itself. */
    private ChatClock clock = ChatClock.FX;
    /** Whether the quiet period after a sound is still running. */
    private boolean quiet;

    /**
     * Creates a model without reader, rooms and open room, connected, with the English texts.
     *
     * @since 1.1.0-RC3
     */
    public ChatModel() {
        connected.bind(Bindings.createBooleanBinding(() -> getConnection().isConnected(), connection));
        ringTone = new RingTone(this);
        rooms.addListener((ListChangeListener<ChatRoom>) change -> {
            while (change.next()) {
                change.getRemoved().forEach(this::forget);
                change.getAddedSubList().forEach(this::watch);
            }
        });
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

    // --- The notification sound of an arriving message ---------------------------------------------------------------

    /**
     * The sounds the reader chooses from, empty by default, which the host fills, in the order the reader sees them:
     * the library's eight ({@link ChatSound#standard(ChatTexts)}), sounds of the host's own, or both. The list is the
     * switch of the whole feature: while it is empty nothing plays and the settings of a room offer no sound, so an
     * application that wants none adds none. The {@linkplain #ringSoundProperty() ring tone} needs none of them.
     *
     * <p>The first of the list plays for a room whose reader has chosen no
     * {@linkplain ChatRoom#notificationSoundProperty() sound of its own}.
     *
     * @return the sounds, which the host fills
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatSound> getSounds() {
        return sounds;
    }

    /**
     * What plays the sounds, the {@linkplain ChatSoundPlayer#standard() standard player} by default. A host that has
     * a sound system of its own puts its player here, and a test puts a recorder here.
     *
     * @return the property of the player, which refuses null with a {@link NullPointerException}
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatSoundPlayer> soundPlayerProperty() {
        return soundPlayer;
    }

    /**
     * Returns what plays the sounds.
     *
     * @return the player
     * @since 1.1.0-RC3
     */
    public final ChatSoundPlayer getSoundPlayer() {
        return soundPlayer.get();
    }

    /**
     * Sets what plays the sounds.
     *
     * @param player the player
     * @throws NullPointerException when the player is null
     * @since 1.1.0-RC3
     */
    public final void setSoundPlayer(ChatSoundPlayer player) {
        soundPlayer.set(player);
    }

    /**
     * Whether every sound is off, false by default: the reader's one switch over all rooms, which the chat list shows
     * while the model has sounds. While it is on no notification sound plays, whatever a room has chosen; the
     * {@linkplain #ringSoundProperty() ring tone} has a switch of its own, {@link #ringMutedProperty() ringMuted}. The
     * host stores it per device and sets it again at the start.
     *
     * @return the property of the switch
     * @since 1.1.0-RC3
     */
    public final BooleanProperty soundsOffProperty() {
        return soundsOff;
    }

    /**
     * Returns whether every sound is off.
     *
     * @return whether every sound is off
     * @since 1.1.0-RC3
     */
    public final boolean isSoundsOff() {
        return soundsOff.get();
    }

    /**
     * Sets whether every sound is off.
     *
     * @param off whether every sound is off
     * @since 1.1.0-RC3
     */
    public final void setSoundsOff(boolean off) {
        soundsOff.set(off);
    }

    // --- Ringing -----------------------------------------------------------------------------------------------------

    /**
     * Returns what rings for the reader now, in the order the ringings began, which the host fills from its backend:
     * a ringing of each ring that rings on this device, someone else's ring of the reader or one the reader rang from
     * another device, and the missed ones the reader has not dropped yet. The host adds a ringing when its backend
     * delivers the ring, sets it {@linkplain ChatRinging#missedProperty() missed} once the time it gives a ring is up,
     * and takes it out once the reader answered it, through the view's
     * {@link ChatView#onRingAnswerProperty() onRingAnswer}, once the caller ended or deleted the ring, and once the
     * reader dropped a missed one. A {@link ChatRingBar} shows a row for each. The components never change the list.
     * The list refuses a null ringing with a {@link NullPointerException}.
     *
     * @return the live list of the ringings
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatRinging> getRingings() {
        return ringings;
    }

    /**
     * The ring tone, the {@linkplain ChatSound#ring(ChatTexts) shipped Ring} by default: what the model has the
     * {@linkplain #soundPlayerProperty() player} {@linkplain ChatSoundPlayer#repeat(ChatSound, double, Duration)
     * repeat}, with a pause of 1.5 seconds after each play, while a ringing of {@link #getRingings()} that is not
     * missed is there, the model is connected and ringing is not {@linkplain #ringMutedProperty() muted}. One
     * repetition rings for all ringings; it stops when none is left, the last turns missed, ringing is muted or the
     * connection goes, and while it rings no notification sound plays. A ring that arrives makes no notification sound
     * either: a rise of a room's {@linkplain ChatRoom#unreadCountProperty() unread count} plays none while the room's
     * newest message by others that is not deleted is a ring the host added to its
     * {@linkplain ChatRoom#getMessages() messages} since the count last rose, and the count holds a message besides
     * what the host counts {@linkplain ChatRoom#unreadBesidesMessagesProperty() besides the messages}. So the host adds
     * a ring's message to the room before it raises the room's count for it, as for any message; a ring it counts
     * first plays the notification sound. An older ring keeps no later rise quiet. Neither
     * {@link #soundsOffProperty() soundsOff} nor a room's {@link ChatSound#NONE} touches ringing, and it needs no
     * sounds in {@link #getSounds()}. {@link ChatSound#NONE} here rings nothing, as muted ringing does. A tone set
     * while it rings rings at once. The host stores the reader's choice per device and sets it again at the start.
     *
     * @return the property of the ring tone, which refuses null with a {@link NullPointerException}
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<ChatSound> ringSoundProperty() {
        return ringSound;
    }

    /**
     * Returns the ring tone.
     *
     * @return the ring tone, never null
     * @since 1.1.0-RC3
     */
    public final ChatSound getRingSound() {
        return ringSound.get();
    }

    /**
     * Sets the ring tone.
     *
     * @param sound the ring tone, {@link ChatSound#NONE} for silence
     * @throws NullPointerException when the sound is null
     * @since 1.1.0-RC3
     */
    public final void setRingSound(ChatSound sound) {
        ringSound.set(sound);
    }

    /**
     * How loud the {@linkplain #ringSoundProperty() ring tone} plays, from 0.0 for silent to 1.0 for the sound's own
     * loudness, 0.5 by default. A value outside the range becomes the nearest one inside it, as a room's volume does;
     * a volume set while it rings goes to the player as a repeat of the same tone, which rings at it from the next play
     * on, without starting the tone anew, and goes to a player of one method not at all. The host stores it per
     * device and sets it again at the start.
     *
     * @return the property of the volume
     * @since 1.1.0-RC3
     */
    public final DoubleProperty ringVolumeProperty() {
        return ringVolume;
    }

    /**
     * Returns how loud the ring tone plays.
     *
     * @return the volume, from 0.0 to 1.0
     * @since 1.1.0-RC3
     */
    public final double getRingVolume() {
        return ringVolume.get();
    }

    /**
     * Sets how loud the ring tone plays.
     *
     * @param volume the volume, from 0.0 to 1.0; a value outside the range becomes the nearest one inside it
     * @since 1.1.0-RC3
     */
    public final void setRingVolume(double volume) {
        ringVolume.set(volume);
    }

    /**
     * Whether ringing is muted, false by default: the reader's switch of the {@linkplain #ringSoundProperty() ring
     * tone} alone, apart from {@link #soundsOffProperty() soundsOff}. While it is on the tone stops at once and nothing
     * rings; the {@link ChatRingBar} shows the ringings all the same, and the notification sounds play as without a
     * ringing. The host stores it per device and sets it again at the start.
     *
     * @return the property of the switch
     * @since 1.1.0-RC3
     */
    public final BooleanProperty ringMutedProperty() {
        return ringMuted;
    }

    /**
     * Returns whether ringing is muted.
     *
     * @return whether ringing is muted
     * @since 1.1.0-RC3
     */
    public final boolean isRingMuted() {
        return ringMuted.get();
    }

    /**
     * Sets whether ringing is muted.
     *
     * @param muted whether ringing is muted
     * @since 1.1.0-RC3
     */
    public final void setRingMuted(boolean muted) {
        ringMuted.set(muted);
    }

    // --- The recently used emojis ------------------------------------------------------------------------------------

    /**
     * Returns the emojis the reader used last, the latest first, empty by default: each as the emoji's own character,
     * as a message's text holds it, of one code point or more. The host fills the list at the start with what it
     * stored and watches it to store every change, per device, as it stores {@link #soundsOffProperty() soundsOff};
     * the library never stores it itself. The list holds characters, not names, so that an emoji the library renames
     * keeps its place, and a character the library's emoji set does not hold stays in it. The list refuses a null
     * character with a {@link NullPointerException}.
     *
     * <p>The {@link ChatView}'s emoji picker writes the list: an emoji the reader inserts goes to its front, out of its
     * place further back if it was there, and the list keeps at most 8, the last one dropping out, all in one change
     * of the list. An emoji in front already leaves a list of at most 8 as it is, but cuts a longer one the host filled
     * to its first 8, in one change too. When the picker opens, it shows the emojis of the list that the emoji set
     * holds on top, in the list's order, each once, at most 8, and a character it does not hold shows no row; a change
     * of the list shows the next time the picker opens.
     *
     * @return the live list of the characters, which the host fills
     * @since 1.1.0-RC3
     */
    public final ObservableList<String> getRecentEmojis() {
        return recentEmojis;
    }

    /** The clock of the quiet period, the JavaFX application thread's unless a test replaced it. */
    ChatClock clock() {
        return clock;
    }

    /** Puts a clock in place of the JavaFX application thread's, for a test that advances it itself. */
    void setClock(ChatClock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Watches a room of the model for its unread count, from which the notification sound comes, and for the rings added
     * to its messages, and takes the count the room brings with it: a room that joins the model plays nothing, whatever
     * it has already, and none of the rings it brings is new.
     */
    private void watch(ChatRoom room) {
        if (watchers.containsKey(room)) {
            return;
        }
        counts.put(room, room.getUnreadCount());
        Set<ChatMessage> newRings = Collections.newSetFromMap(new IdentityHashMap<>());
        ChangeListener<Number> count = (observable, was, now) -> countReported(room, now.intValue(), newRings);
        ListChangeListener<ChatMessage> messages = change -> {
            while (change.next()) {
                ringsChanged(newRings, change.getRemoved(), change.getAddedSubList());
            }
        };
        watchers.put(room, new Watched(count, messages));
        room.unreadCountProperty().addListener(count);
        room.getMessages().addListener(messages);
    }

    /**
     * Notes the rings a change of a room's messages added, and forgets those it took away; a message the change took
     * away and put back, as when the host sets the messages anew, is no new ring.
     */
    private static void ringsChanged(Set<ChatMessage> newRings, List<? extends ChatMessage> removed,
                                     List<? extends ChatMessage> added) {
        for (ChatMessage gone : removed) {
            if (!added.contains(gone)) {
                newRings.remove(gone);
            }
        }
        for (ChatMessage come : added) {
            if (come.getContent() instanceof ChatContent.Ring && !removed.contains(come)) {
                newRings.add(come);
            }
        }
    }

    /** Forgets a room that left the model, so that it brings its count anew when it comes back. */
    private void forget(ChatRoom room) {
        Watched watched = watchers.remove(room);
        if (watched != null) {
            room.unreadCountProperty().removeListener(watched.count());
            room.getMessages().removeListener(watched.messages());
        }
        counts.remove(room);
    }

    /**
     * Takes a room's unread count and plays its notification sound for a rise above the count the model last saw,
     * which is the count the room brought when it joined until the host writes another, unless a ring added since
     * explains the rise. A rise starts the rings anew: those added before it explain no later one.
     */
    private void countReported(ChatRoom room, int now, Set<ChatMessage> newRings) {
        Integer earlier = counts.put(room, now);
        if (earlier != null && now > earlier) {
            boolean ring = newRingExplains(room, newRings);
            newRings.clear();
            if (!ring) {
                playNotificationSound(room);
            }
        }
    }

    /**
     * Plays a room's notification sound, unless anything keeps the model silent: the quiet period, the connection, the
     * switch, no sounds, or the ring tone that rings.
     */
    private void playNotificationSound(ChatRoom room) {
        if (quiet || !connected.get() || soundsOff.get() || sounds.isEmpty() || ringTone.isRinging()) {
            return;
        }
        ChatSound chosen = room.getNotificationSound();
        if (ChatSound.NONE.equals(chosen)) {
            return;
        }
        quiet = true;
        clock.after(QUIET, () -> quiet = false);
        try {
            soundPlayer.get().play(chosen == null ? sounds.getFirst() : chosen, room.getVolume());
        } catch (RuntimeException | LinkageError failure) {
            playerFailed(failure);
        }
    }

    /**
     * Whether a ring explains the rise of a room's unread count, so that it makes no notification sound: the room's
     * newest message by others that is not deleted, the first of its unread messages, is a ring added to the room since
     * its count last rose, and the count holds at least one message besides what the host counts besides them. So an
     * older ring keeps no later rise quiet, neither of a text counted before it is added nor of what the host counts
     * besides the messages.
     */
    private boolean newRingExplains(ChatRoom room, Set<ChatMessage> newRings) {
        if (newRings.isEmpty() || unreadMessages(room) < 1) {
            return false;
        }
        for (ChatMessage message : room.getMessages().reversed()) {
            if (!isReader(message.getAuthor()) && message.getDeletedAt() == null) {
                return message.getContent() instanceof ChatContent.Ring && newRings.contains(message);
            }
        }
        return false;
    }

    /** What watches a room of the model: its unread count, and its messages for the rings added. */
    private record Watched(ChangeListener<Number> count, ListChangeListener<ChatMessage> messages) {
    }

    /** Logs the first failure of the sound player in a program run; the chat goes on without the sound. */
    void playerFailed(Throwable failure) {
        if (!playerLogged) {
            playerLogged = true;
            log.warn("The chat's sound player failed; the chat goes on without the sound.", failure);
        }
    }
}
