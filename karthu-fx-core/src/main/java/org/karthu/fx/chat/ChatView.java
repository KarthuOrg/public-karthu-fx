package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One conversation of the chat: the {@linkplain ChatModel#openRoomProperty() open room} of a {@link ChatModel}, with a
 * header above its messages, which are cards in a list. While no room is open, the view says <i>Choose a
 * conversation</i>.
 *
 * <pre>{@code
 * ChatModel model = new ChatModel();
 * model.setMe(lena);
 * model.getRooms().add(room);
 * ChatView view = new ChatView(model);
 * view.setOnOpenLink(address -> getHostServices().showDocument(address));
 * model.setOpenRoom(room);
 * }</pre>
 *
 * <p><b>The header</b> shows the room's avatar and title, and under the title what the room's
 * {@linkplain ChatRoomKind kind} tells about its people:
 * <ul>
 *   <li>a {@link ChatRoomKind#DIRECT direct conversation} the other person's initials with a presence dot, and whether
 *       they are online;</li>
 *   <li>a {@link ChatRoomKind#GROUP group} the group symbol and its members besides the reader, each with a presence
 *       dot: up to three names, else the first two and the number of the others (<i>Anna, Ben and 4 more</i>), with
 *       all names in the line's tooltip;</li>
 *   <li>the {@link ChatRoomKind#PERSONAL personal conversation} the reader's initials and <i>Only you</i>.</li>
 * </ul>
 *
 * <p><b>The cards</b> lie in a virtual list: only the cards in sight exist, and they are reused for other messages as
 * the reader scrolls, so a room of thousands of messages opens and scrolls as fast as a short one. Others' cards sit
 * on the left, the reader's own on the right: a message is the reader's when its author has the
 * {@linkplain ChatModel#meProperty() reader's} id. A card shows the author's avatar, the initials in a circle of one
 * of eight colours chosen by the person's id; the display name, with the full name and the person name (the id) in
 * its tooltip; the time, with the date for a message of another day; and the text, rendered as Markdown and as high as
 * the whole text, never collapsed. Its bubble is as wide as the text needs, at most 72&nbsp;% of the view's width, and
 * 94&nbsp;% for a message that holds a code block, whose lines do not wrap. A
 * {@linkplain ChatMessage#deletedAtProperty() deleted} message shows a placeholder with the time of the deletion, an
 * {@linkplain ChatMessage#readableProperty() unreadable} one a placeholder that says so, and a message that is not
 * {@linkplain ChatMessage#verifiedProperty() verified} the mark <i>Not verified</i> beside the name, with the
 * {@linkplain ChatMessage#verificationNoteProperty() note} in its tooltip. A link the reader clicks goes to
 * {@link #onOpenLinkProperty() onOpenLink}; the view opens nothing by itself.
 *
 * <p><b>Where a room opens.</b> The view reads the room's {@linkplain ChatRoom#unreadCountProperty() unread count} as
 * it was when the room became the {@linkplain ChatModel#openRoomProperty() open room}, before the host marked it
 * read. With <i>N</i> unread messages it draws the line <i>New messages</i> above the first of the last <i>N</i>
 * messages written by others, the reader's own left out, or above the oldest loaded one by others when fewer are
 * loaded; it waits for the room's messages when the room opens without. The room opens with the line at the top of the
 * list, or with the newest message at the bottom when the unread messages fit below the line. The line stays, also
 * when the host marks the room read and new messages arrive, until another room opens. A room without unread messages
 * opens at its newest message, whole at the bottom of the list.
 *
 * <p><b>The place in the list.</b> The view keeps where the room opened, also as the list measures its cards and while
 * the view's size changes, until the reader scrolls, presses a key or a mouse button in the list. When the room's
 * messages change, it keeps the message the reader sees at the top of the list in place, so older messages the host
 * puts in front, whatever their heights, and new ones after it never move what the reader reads; while the reader
 * sees the newest message whole at the bottom, a new message shows whole at the bottom.
 *
 * <p><b>Older messages</b> load as the reader scrolls up. When the reader comes within a screen of the oldest loaded
 * message and the room {@linkplain ChatRoom#hasOlderProperty() has older ones}, the view calls
 * {@link #onLoadOlderProperty() onLoadOlder} once, as also when a room's loaded messages fill less than a screen, and
 * not again while the host's stage runs; a row at the top says <i>Loading older messages ...</i> meanwhile:
 * <pre>{@code
 * view.setOnLoadOlder(room -> backend.loadOlder(room.getId())
 *         .thenAccept(page -> Platform.runLater(() -> {
 *             room.getMessages().addAll(0, page.messages());
 *             room.setHasOlder(page.hasOlder());
 *         })));
 * }</pre>
 * When the stage fails, the row says <i>Could not load older messages</i> with <i>Try again</i>, which asks again;
 * the view does not ask again by itself. Without older messages the row says <i>This is the start of the
 * conversation</i>, in an empty room in the middle of the list.
 *
 * <p>The view follows the model at once: the open room, the room's title, members and messages, every message's and
 * person's properties, the reader and the {@linkplain ChatModel#getTexts() texts}, through bindings and weak
 * listeners, so the model, which the host keeps, never holds on to a view it let go. The view stores nothing and
 * changes nothing of the model. Like every node it belongs to the JavaFX application thread, and so do the model's
 * changes.
 *
 * <p>The theme styles it, and an application may restyle it, through these style classes and pseudo-classes:
 * <ul>
 *   <li>{@code chat-view} the view; {@code chat-no-room} the text while no room is open; {@code chat-room} the open
 *       room, header and list;</li>
 *   <li>{@code chat-header} the header, holding {@code chat-header-picture} (the avatar and, for a direct
 *       conversation, its presence dot) and {@code chat-header-names} with {@code chat-title}, {@code chat-subtitle}
 *       (online or offline, or <i>Only you</i>) and {@code chat-members} (a group's members, whose graphic
 *       {@code chat-member-line} holds a {@code chat-member} per name, a label with its presence dot as graphic, and
 *       {@code chat-more-members});</li>
 *   <li>{@code chat-presence} a presence dot, {@code :online} while its person is online;</li>
 *   <li>{@code chat-messages} the list, {@code chat-message-cell} a row of it, never {@code :selected};</li>
 *   <li>{@code chat-older} the row above the oldest loaded message and in an empty room's list, {@code :loading},
 *       {@code :failed} or {@code :start} by what it says, holding the label {@code chat-older-text} and, while it is
 *       {@code :failed}, the button {@code chat-older-retry};</li>
 *   <li>{@code chat-unread-line} the line <i>New messages</i> above the first unread message, holding the label
 *       {@code chat-unread-text} between two {@code chat-unread-rule}s;</li>
 *   <li>{@code chat-card} a message's card, {@code :own} for the reader's own; in it {@code chat-card-header} the
 *       line of {@code chat-name}, {@code chat-time} and {@code chat-not-verified} (with the icon
 *       {@code chat-not-verified-icon}), and {@code chat-bubble}, {@code :placeholder} while it shows a placeholder,
 *       holding the Markdown view {@code chat-text} or the label {@code chat-placeholder} with the icon
 *       {@code chat-placeholder-icon};</li>
 *   <li>{@code chat-avatar} an avatar, with {@code chat-avatar-1} to {@code chat-avatar-8} for a person's colour or
 *       {@code chat-avatar-group} for a group, holding {@code chat-avatar-circle}, {@code chat-initials} and
 *       {@code chat-avatar-icon}, the group symbol.</li>
 * </ul>
 * The avatars' colours are the theme's tokens {@code -fx-chat-avatar-1-color} to {@code -fx-chat-avatar-8-color} and
 * {@code -fx-chat-avatar-text-color} for the initials.
 *
 * @since 1.1.0-RC3
 */
public class ChatView extends StackPane {

    private final ChatModel model;
    private final ObjectProperty<Consumer<String>> onOpenLink = new SimpleObjectProperty<>(this, "onOpenLink");
    private final ObjectProperty<Function<ChatRoom, CompletionStage<?>>> onLoadOlder =
            new SimpleObjectProperty<>(this, "onLoadOlder");
    private final Label noRoom = new Label();
    private final BorderPane roomPane = new BorderPane();
    private final ChatHeader header;
    private final ListView<ChatMessage> messages = new ListView<>();
    private final InvalidationListener openRoomListener = observable -> showOpenRoom();
    private final InvalidationListener meListener = observable -> messages.refresh();
    private final OlderMessages older;
    private final MessagePlace place = new MessagePlace(messages);
    private final ListChangeListener<ChatMessage> messagesListener = change -> messagesChange();
    private final WeakListChangeListener<ChatMessage> weakMessagesListener =
            new WeakListChangeListener<>(messagesListener);
    /** The messages of the room shown, which the view watches; null while no room is open. */
    private ObservableList<ChatMessage> watched;
    /** The message with the line <i>New messages</i> above it, from the opening of its room on; null for none. */
    private final ReadOnlyObjectWrapper<ChatMessage> unreadLine = new ReadOnlyObjectWrapper<>(this, "unreadLine");
    /** The unread count the open room had when it opened, while its line waits to be placed; 0 once placed. */
    private int unreadToPlace;
    /** How often the list is laid out and scrolled at most in one layout to show the newest message at its bottom. */
    private static final int NEWEST_ROUNDS = 4;

    /**
     * Whether every layout shows the newest message at the bottom, until the reader scrolls, presses a key or a mouse
     * button in the list: from the opening of a room without unread messages, from a change of the room's messages
     * while the reader saw the newest whole at the bottom, and after the reader's own send.
     */
    private boolean followNewest;

    /**
     * Creates a view of the model's open room.
     *
     * @param model the chat's model, shared with the chat's other components
     * @throws NullPointerException when the model is null
     * @since 1.1.0-RC3
     */
    public ChatView(ChatModel model) {
        this.model = Objects.requireNonNull(model, "model");
        older = new OlderMessages(this);
        getStyleClass().add("chat-view");
        noRoom.getStyleClass().add("chat-no-room");
        noRoom.textProperty().bind(model.getTexts().chooseConversationTextProperty());
        messages.getStyleClass().add("chat-messages");
        messages.setCellFactory(list -> new MessageCell(this));
        messages.setPlaceholder(older.row());
        messages.addEventFilter(ScrollEvent.SCROLL, event -> readerMoves());
        messages.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> readerMoves());
        messages.addEventFilter(KeyEvent.KEY_PRESSED, event -> readerMoves());
        header = new ChatHeader(this);
        roomPane.getStyleClass().add("chat-room");
        roomPane.setTop(header);
        roomPane.setCenter(messages);
        getChildren().addAll(roomPane, noRoom);
        model.openRoomProperty().addListener(new WeakInvalidationListener(openRoomListener));
        model.meProperty().addListener(new WeakInvalidationListener(meListener));
        showOpenRoom();
    }

    /**
     * Returns the model the view shows.
     *
     * @return the model given to the constructor
     * @since 1.1.0-RC3
     */
    public final ChatModel getModel() {
        return model;
    }

    /**
     * The handler of a link the reader clicks in a message, given the address as written. Null, the default, leaves
     * links without action: the view opens nothing by itself.
     *
     * @return the property of the link handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<String>> onOpenLinkProperty() {
        return onOpenLink;
    }

    /**
     * Returns the handler of a link the reader clicks in a message.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<String> getOnOpenLink() {
        return onOpenLink.get();
    }

    /**
     * Sets the handler of a link the reader clicks in a message.
     *
     * @param handler the handler, given the address as written; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnOpenLink(Consumer<String> handler) {
        onOpenLink.set(handler);
    }

    /**
     * The handler that loads older messages of a room, called on the JavaFX application thread when the reader scrolls
     * within a screen of the oldest loaded message while the room {@linkplain ChatRoom#hasOlderProperty() has older
     * ones}. The host puts the older messages it loads in front of the room's
     * {@linkplain ChatRoom#getMessages() messages}, sets {@linkplain ChatRoom#setHasOlder(boolean) hasOlder}, and
     * completes the stage it returned; the view keeps the message the reader looks at in place. The view calls the
     * handler once and not again while its stage runs; it shows <i>Loading older messages ...</i> at the top meanwhile,
     * and <i>Could not load older messages</i> with <i>Try again</i> when the stage fails. The stage may complete on
     * any thread, the view takes its outcome onto the JavaFX application thread. A handler that throws, or returns no
     * stage, counts as a failed load. Null, the default, loads nothing.
     *
     * @return the property of the handler, given the open room and returning the stage of the load
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Function<ChatRoom, CompletionStage<?>>> onLoadOlderProperty() {
        return onLoadOlder;
    }

    /**
     * Returns the handler that loads older messages of a room.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Function<ChatRoom, CompletionStage<?>> getOnLoadOlder() {
        return onLoadOlder.get();
    }

    /**
     * Sets the handler that loads older messages of a room.
     *
     * @param handler the handler, given the open room and returning the stage of the load; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnLoadOlder(Function<ChatRoom, CompletionStage<?>> handler) {
        onLoadOlder.set(handler);
    }

    /** What loads the open room's older messages; the search loads them page by page through it too. */
    OlderMessages olderMessages() {
        return older;
    }

    /** Whether a person is the reader: the model's reader has the person's id. */
    boolean isMine(ChatPerson person) {
        ChatPerson me = model.getMe();
        return me != null && person != null && me.getId().equals(person.getId());
    }

    /** Shows the model's open room, or the text that asks for one. */
    private void showOpenRoom() {
        ChatRoom room = model.getOpenRoom();
        roomPane.setVisible(room != null);
        noRoom.setVisible(room == null);
        header.show(room);
        messages.setItems(room == null ? FXCollections.emptyObservableList() : room.getMessages());
        watchMessages(room);
        older.open(room);
        openWhereTheReaderLeftOff(room);
        requestLayout();
    }

    /**
     * Lays out the view and, once the list has its skin, places the line <i>New messages</i> of a room that opened with
     * unread messages, shows the newest message at the bottom while the view follows it or else the message it holds
     * in place, and asks for older messages when the list shows a part near its top.
     */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        placeTheLine();
        if (messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            place(flow);
            older.check(flow);
        }
    }

    /** The message with the line <i>New messages</i> above it; null for none. */
    ReadOnlyObjectProperty<ChatMessage> unreadLineProperty() {
        return unreadLine.getReadOnlyProperty();
    }

    /**
     * Opens a room where the reader left off: with the unread count the room had when it opened, at the line <i>New
     * messages</i>, which the next layout places once the room has messages; without, at the newest message.
     */
    private void openWhereTheReaderLeftOff(ChatRoom room) {
        place.release();
        unreadLine.set(null);
        unreadToPlace = room == null ? 0 : model.unreadAtOpen();
        followNewest = room != null && unreadToPlace <= 0;
    }

    /**
     * Places the line <i>New messages</i> above the first of the open room's last unread messages written by others,
     * once the room has messages, and holds it at the top of the list. It does so in a layout, after the host put
     * all the messages it had at hand into the room. Without a message by others the room opens at the newest.
     */
    private void placeTheLine() {
        if (unreadToPlace <= 0 || watched == null || watched.isEmpty()) {
            return;
        }
        ChatMessage first = firstUnread(watched, unreadToPlace);
        unreadToPlace = 0;
        unreadLine.set(first);
        if (first == null) {
            followNewest = true;
        } else {
            followNewest = false;
            place.hold(first, 0);
        }
    }

    /**
     * The first of the last messages written by others, as many as the count; the oldest loaded one by others when
     * fewer are loaded; null when none is.
     */
    private ChatMessage firstUnread(List<ChatMessage> loaded, int count) {
        ChatMessage first = null;
        int found = 0;
        for (int i = loaded.size() - 1; i >= 0 && found < count; i--) {
            if (!isMine(loaded.get(i).getAuthor())) {
                first = loaded.get(i);
                found++;
            }
        }
        return first;
    }

    /** Shows the newest message at the bottom while the view follows it, else the message it holds in place. */
    private void place(VirtualFlow<?> flow) {
        if (followNewest) {
            place.release();
            showNewest(flow);
        } else {
            place.keep(flow);
        }
    }

    /**
     * The reader scrolls, presses a key or a mouse button in the list: the view lets go of the place it held, after it
     * brought the list there once more, so the reader's move starts from what they saw.
     */
    private void readerMoves() {
        if ((followNewest || place.holding()) && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            place(flow);
        }
        followNewest = false;
        place.release();
        older.arm();
    }

    /** Watches the messages of the room shown, and no longer those of the room shown before. */
    private void watchMessages(ChatRoom room) {
        if (watched != null) {
            watched.removeListener(weakMessagesListener);
        }
        watched = room == null ? null : room.getMessages();
        if (watched != null) {
            watched.addListener(weakMessagesListener);
        }
    }

    /**
     * The open room's messages change, before the change reaches the list's cells: unless the view follows the newest
     * message or holds one already, it holds the message the reader sees at the top in place, or follows the newest
     * when the list shows it whole at its bottom.
     */
    private void messagesChange() {
        older.arm();
        if (!followNewest && !place.holding() && messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            if (MessagePlace.showsNewest(flow)) {
                followNewest = true;
            } else {
                place.holdTop(flow);
            }
        }
        requestLayout();
    }

    /**
     * Shows the newest message whole at the bottom of the list. The list places its cards by an estimate of their
     * heights, which grows better with every card it lays out, and moves them again as it does; so the view lays out
     * the list and scrolls it by the pixels the newest card's bottom lies off the list's, until it lies there or the
     * list cannot scroll further, and does so again in every layout while it follows the newest message.
     */
    private void showNewest(VirtualFlow<?> flow) {
        int newest = messages.getItems().size() - 1;
        if (newest < 0) {
            return;
        }
        if (flow.getVisibleCell(newest) == null) {
            messages.scrollTo(newest);
        }
        for (int round = 0; round < NEWEST_ROUNDS; round++) {
            messages.layout();
            IndexedCell<?> cell = flow.getVisibleCell(newest);
            if (cell == null) {
                messages.scrollTo(newest);
                continue;
            }
            double bottom = flow.sceneToLocal(cell.localToScene(0, cell.getHeight())).getY();
            double off = bottom - flow.getHeight();
            if (Math.abs(off) < 0.5 || flow.scrollPixels(off) == 0) {
                return;
            }
        }
    }
}
