package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.karthu.fx.sidebar.NavigationTree;
import org.karthu.fx.sidebar.OpenMode;
import org.karthu.fx.sidebar.SideBarContent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * The reader's conversations: the {@linkplain ChatModel#getRooms() rooms} of a {@link ChatModel} as rows of a
 * {@link NavigationTree}, under a search field, with the reader and the switch <i>Show me online</i> at the bottom. A
 * click on a row opens its room in the model, which the {@link ChatView} of the same model shows.
 *
 * <p>It is made to lie in a {@link org.karthu.fx.sidebar.SideBarTab side bar's tab}, which collapses it to the
 * side bar's stripe and opens it again by its key. The host binds the tab's badge to the sum of the rooms'
 * {@linkplain ChatRoom#unreadCountProperty() unread counts}, so that the stripe tells that something is new while the
 * list is collapsed, and leaves out the side bar's menu button:
 * <pre>{@code
 * ChatModel model = new ChatModel();
 * ChatList list = new ChatList(model);
 * SideBarTab chats = new SideBarTab("chats", "Chats", BootstrapIcons.CHAT, list);
 * chats.badgeProperty().bind(unreadSum);   // the host's sum of the rooms' unread counts
 * chats.badgeTextFormatProperty().bind(model.getTexts().unreadTextProperty());
 * sideBar.getTabs().add(chats);
 * sideBar.setMenuButtonVisible(false);
 * model.openRoomProperty().addListener((observable, before, room) -> backend.markRead(room));
 * model.showMeOnlineProperty().addListener((observable, before, show) -> backend.showMeOnline(show));
 * }</pre>
 *
 * <p><b>The rows</b> show the rooms in the order of the model's list, each with its avatar, its title and, while the
 * reader has not read everything, its {@linkplain ChatRoom#unreadCountProperty() unread count} as a badge on the
 * right. The avatar tells the room's {@linkplain ChatRoomKind kind}:
 * <ul>
 *   <li>a {@link ChatRoomKind#DIRECT direct conversation} the other person's initials, in the person's colour, with a
 *       presence dot that is filled while the person is {@linkplain ChatPerson#onlineProperty() online};</li>
 *   <li>a {@link ChatRoomKind#GROUP group} the group symbol;</li>
 *   <li>the {@link ChatRoomKind#PERSONAL personal conversation} the reader's initials.</li>
 * </ul>
 * A screen reader names a row by its title, a direct conversation's presence and the unread count, such as <i>Anna,
 * Online, 3 unread</i>. A long title wraps, and the list never scrolls sideways. The rows follow the model at once:
 * the rooms the host adds, removes and reorders, their titles, members and unread counts, the people's names and
 * presence, the reader and the texts.
 *
 * <p><b>The search</b> above the rows narrows them by the rooms' titles, by karthu-fx's search rule (see
 * {@link NavigationTree}), and marks the match in each title; emptied, it shows every row again. Ctrl+F in the rows
 * and {@link #focusSearch()} put the focus into the field. There Arrow down and Enter open the first room the search
 * found, Arrow down moving the focus to the rows.
 *
 * <p><b>Opening.</b> A press on a row, or a key that moves the selection, such as Arrow down, opens the row's room: the
 * list sets the model's {@linkplain ChatModel#openRoomProperty() open room} to the host's room. The row of the open room
 * is selected, also when the host opens a room, and no row while none is open. A change of the rooms, such as a room
 * the host removes, opens no other room: the host closes a room it removes.
 *
 * <p><b>The reader</b> sits at the bottom, below the rows: the reader's avatar with the presence dot of the reader's
 * own {@linkplain ChatPerson#onlineProperty() online} property, the display name, and the switch <i>Show me online</i>,
 * a {@link org.karthu.fx.components.ToggleSwitch} bound to the model's
 * {@linkplain ChatModel#showMeOnlineProperty() showMeOnline} both ways: a click or Space writes the model, and the
 * host's value shows. A screen reader names the switch by its label. The switch is disabled while the model's
 * {@linkplain ChatModel#connectionProperty() connection} is not {@linkplain ChatConnection#isConnected() there}, in
 * every state but {@link ChatConnection.State#CONNECTED CONNECTED}, and while the {@linkplain ChatModel#meProperty()
 * reader} is not known, when the avatar and the name do not show either.
 *
 * <p><b>Side bar content.</b> {@link #focusContent()} puts the focus into the rows, on the open room's row, as when the
 * side bar opens the list; {@link #focusSearch()} into the search field. The list has no header buttons or menu items
 * of its own.
 *
 * <p>Every text the list shows is one of the model's {@linkplain ChatModel#getTexts() texts}. The list stores nothing
 * and holds on to the model only through bindings and weak listeners, so the model, which the host keeps, never holds
 * on to a list it let go. Like every node it belongs to the JavaFX application thread, and so do the model's changes.
 *
 * <p>The theme styles it, and an application may restyle it, through these style classes and pseudo-classes, beside
 * the {@link NavigationTree}'s own:
 * <ul>
 *   <li>{@code chat-list} the list; {@code chat-list-tree} its navigation tree;</li>
 *   <li>{@code chat-list-row} what a room's row shows, holding {@code chat-list-picture} (the avatar and, for a direct
 *       conversation, its presence dot), {@code chat-list-title} (the title, a highlight node of the search field, also
 *       {@code navigation-tree-text}) and {@code chat-unread}, the badge of the unread count;</li>
 *   <li>{@code chat-avatar} an avatar, with {@code chat-avatar-1} to {@code chat-avatar-8} for a person's colour or
 *       {@code chat-avatar-group} for a group, holding {@code chat-avatar-circle}, {@code chat-initials} and
 *       {@code chat-avatar-icon}, as in the {@link ChatView};</li>
 *   <li>{@code chat-presence} a presence dot, {@code :online} while its person is online;</li>
 *   <li>{@code chat-me} the reader at the bottom, holding {@code chat-list-picture}, {@code chat-me-names} with
 *       {@code chat-me-name} and the switch's label {@code chat-show-me-online}, and the switch
 *       {@code chat-online-switch}.</li>
 * </ul>
 *
 * @since 1.1.0-RC3
 */
public class ChatList extends VBox implements SideBarContent {

    private final ChatModel model;
    /** The hidden root of the tree; its children are the rows of the top level. */
    private final TreeItem<Object> root = new TreeItem<>();
    private final NavigationTree<Object> tree = new NavigationTree<>(root);
    /** The tree item of each room, kept while the room is in the model, so that a row keeps its item. */
    private final Map<ChatRoom, TreeItem<Object>> items = new IdentityHashMap<>();
    /** Watches the model's rooms: a room added, removed or moved changes the rows. */
    private final Watch roomsWatch = new Watch(this::arrange);
    /** Watches the rooms' titles, which a search under way matches. */
    private final Watch titlesWatch = new Watch(this::searchAgain);
    private final InvalidationListener openRoomListener = observable -> selectOpenRoom();

    /**
     * Creates a list of the model's rooms.
     *
     * @param model the chat's model, shared with the chat's other components
     * @throws NullPointerException when the model is null
     * @since 1.1.0-RC3
     */
    public ChatList(ChatModel model) {
        this.model = Objects.requireNonNull(model, "model");
        getStyleClass().add("chat-list");
        tree.getStyleClass().add("chat-list-tree");
        tree.setOpenMode(OpenMode.SELECTION);
        tree.setTextFunction(ChatList::textOf);
        tree.setOnOpen(this::open);
        tree.getSearchInput().promptTextProperty().bind(model.getTexts().searchConversationsTextProperty());
        tree.noMatchesTextProperty().bind(model.getTexts().noConversationsFoundTextProperty());
        tree.getTreeView().setCellFactory(view -> new ChatListCell(this));
        VBox.setVgrow(tree, Priority.ALWAYS);
        getChildren().addAll(tree, new MeBar(model));
        roomsWatch.list(model.getRooms());
        model.openRoomProperty().addListener(new WeakInvalidationListener(openRoomListener));
        arrange();
    }

    /**
     * Returns the model the list shows.
     *
     * @return the model given to the constructor
     * @since 1.1.0-RC3
     */
    public final ChatModel getModel() {
        return model;
    }

    /**
     * Puts the keyboard focus into the tree, on the open room's row, and scrolls it into view.
     *
     * @since 1.1.0-RC3
     */
    @Override
    public void focusContent() {
        tree.focusContent();
    }

    /**
     * Puts the keyboard focus into the search field and selects its text, so that what the reader types replaces the
     * search.
     *
     * @return true, as the list has a search
     * @since 1.1.0-RC3
     */
    @Override
    public boolean focusSearch() {
        return tree.focusSearch();
    }

    /** The tree inside, whose search field's highlight marks in a row's title what matches the search. */
    NavigationTree<Object> tree() {
        return tree;
    }

    /**
     * Puts the model's rooms into the tree, in the model's order, each in its own item, kept as long as the room is in
     * the model, and selects the open room's row again. The one place that builds the tree from the model: the rows
     * carry the host's rooms as their values, and a value of another kind is a row the cells and the open handler know
     * apart from a room's.
     */
    private void arrange() {
        List<TreeItem<Object>> rows = new ArrayList<>();
        Map<ChatRoom, TreeItem<Object>> kept = new IdentityHashMap<>();
        for (ChatRoom room : model.getRooms()) {
            TreeItem<Object> item = items.get(room);
            if (item == null) {
                item = new TreeItem<>(room);
            }
            kept.put(room, item);
            rows.add(item);
        }
        items.clear();
        items.putAll(kept);
        titlesWatch.clear();
        for (ChatRoom room : model.getRooms()) {
            titlesWatch.values(room.titleProperty());
        }
        if (!rows.equals(root.getChildren())) {
            root.getChildren().setAll(rows);
        }
        selectOpenRoom();
    }

    /** The reader opened a row: a room's row opens the room in the model. */
    private void open(Object value) {
        if (value instanceof ChatRoom room) {
            model.setOpenRoom(room);
        }
    }

    /**
     * Selects the row of the model's open room, or none: a selection that opens nothing, also when the tree moved the
     * selection because the rooms changed.
     */
    private void selectOpenRoom() {
        tree.select(model.getOpenRoom());
    }

    /**
     * A room's title changed: a search under way matches the titles again. The tree searches anew when it gets another
     * search text function, one that matches the titles as before.
     */
    private void searchAgain() {
        tree.setSearchTextFunction(new TitleOf());
    }

    /** The text of a row: a room's title, the empty text for none. */
    private static String textOf(Object value) {
        return value instanceof ChatRoom room && room.getTitle() != null ? room.getTitle() : "";
    }

    /** What the search matches of a row, its title: a new object for every new search. */
    private static final class TitleOf implements Function<Object, String> {

        @Override
        public String apply(Object value) {
            return textOf(value);
        }
    }
}
