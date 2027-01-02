package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.sidebar.NavigationTree;
import org.karthu.fx.sidebar.OpenMode;
import org.karthu.fx.sidebar.SideBarContent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The reader's conversations: the {@linkplain ChatModel#getRooms() rooms} of a {@link ChatModel} as rows of a
 * {@link NavigationTree}, in folders of the reader's own, under a search field, with the reader and the switch
 * <i>Show me online</i> at the bottom. A click on a room's row opens its room in the model, which the {@link ChatView}
 * of the same model shows.
 *
 * <p>It is made to lie in a {@link org.karthu.fx.sidebar.SideBarTab side bar's tab}, which collapses it to the
 * side bar's stripe and opens it again by its key. The host binds the tab's badge to the sum of the rooms'
 * {@linkplain ChatRoom#unreadCountProperty() unread counts}, so that the stripe tells that something is new while the
 * list is collapsed, and leaves out the side bar's menu button. It sets the reader's saved
 * {@linkplain ChatModel#layoutProperty() layout} of the folders and stores the layout the list writes:
 * <pre>{@code
 * ChatModel model = new ChatModel();
 * model.setLayout(saved);   // the host's stored layout, ChatLayout.EMPTY the first time
 * ChatList list = new ChatList(model);
 * SideBarTab chats = new SideBarTab("chats", "Chats", BootstrapIcons.CHAT, list);
 * chats.badgeProperty().bind(unreadSum);   // the host's sum of the rooms' unread counts
 * chats.badgeTextFormatProperty().bind(model.getTexts().unreadTextProperty());
 * sideBar.getTabs().add(chats);
 * sideBar.setMenuButtonVisible(false);
 * model.openRoomProperty().addListener((observable, before, room) -> backend.markRead(room));
 * model.showMeOnlineProperty().addListener((observable, before, show) -> backend.showMeOnline(show));
 * model.soundsOffProperty().addListener((observable, before, off) -> settings.storeSoundsOff(off));
 * model.layoutProperty().addListener((observable, before, layout) -> backend.storeLayout(layout));
 * }</pre>
 *
 * <p><b>The rows</b> show the rooms as the layout places them, each with its avatar, its title and, while the reader
 * has not read everything, its {@linkplain ChatRoom#unreadCountProperty() unread count} as a badge on the right. The
 * avatar tells the room's {@linkplain ChatRoomKind kind}:
 * <ul>
 *   <li>a {@link ChatRoomKind#DIRECT direct conversation} the other person's initials, in the person's colour, with a
 *       presence dot that is filled while the person is {@linkplain ChatPerson#onlineProperty() online};</li>
 *   <li>a {@link ChatRoomKind#GROUP group} the group symbol;</li>
 *   <li>the {@link ChatRoomKind#PERSONAL personal conversation} the reader's initials.</li>
 * </ul>
 * While the room holds a message with an {@linkplain ChatMessage#importanceProperty() importance} the reader was asked
 * to read and did not, an exclamation sign stands beside its title, apart from the unread count, with the tooltip
 * <i>Important messages</i>; the list derives it from the room's messages, so the host sets nothing for it. A room's
 * {@linkplain ChatRoom#markProperty() mark}, the host's word for its state such as <i>Invitation</i> or <i>Removed</i>,
 * shows after them. A screen reader names a row by its title, <i>Important messages</i> while it has the sign, its
 * mark, a direct conversation's presence and the unread count, such as <i>Anna, Online, 3 unread</i>. A title too long
 * for its row stays on one line, cut with an ellipsis, and the row's tooltip shows the whole title; the unread count
 * stays whole, and the list never scrolls sideways. The rows follow the model at once: the rooms the host adds, removes
 * and reorders, their titles, important messages, marks, members and unread counts, the people's names and presence,
 * the reader, the layout and the texts.
 *
 * <p><b>Folders.</b> The reader orders the rooms into folders of their own, folders in folders at any depth, which the
 * model's {@linkplain ChatModel#layoutProperty() layout} holds: the host sets the saved {@link ChatLayout}, at the
 * start or later, and the list writes a new one into the model on every change the reader makes, once per change, which
 * the host stores; a folder that unfolds as the host opens a room in it is no change of the reader's, and the layout
 * keeps it unfolded with the reader's next change. On every level the conversations come first, then the folders; a
 * room the layout does not name shows at the top level after the conversations there, in the order of the model's
 * rooms, and an id no room of the model has stays in the layout untouched (see {@link ChatLayout}). A folder's row
 * shows its name and, while the rooms in it and in the folders inside it have unread counts, their sum as a badge;
 * while it is folded and one of these rooms has the sign of important messages, it has the sign too. A screen reader
 * names it by its name, the sign and that sum, such as <i>School, 5 unread</i>. A click on a folder's row, its
 * arrow, Enter and the tree's keys fold and unfold it, and the layout keeps whether it is unfolded.
 * <ul>
 *   <li><b>The folder button</b>, the first of the {@linkplain #getHeaderButtons() header buttons}, makes a folder at
 *       the top level, whatever row is selected.</li>
 *   <li><b>Dragging</b> a room's or a folder's row moves it: dropped on the upper third of a folder's row before the
 *       folder, on the rest of it into the folder, on a room's row before the room, and below the last row to the end
 *       of the top level. A room lands among the rooms of its new level, a folder among the folders, as near to the
 *       drop as that allows: a room dropped before a folder goes after the rooms there, a folder dropped before a room
 *       before the first folder there. A folder never goes into itself or a folder inside it: there a drop changes
 *       nothing. While the pointer is over a place a drop may go, the row shows where the drop goes. The press
 *       that starts the drag of a room opens the room, as any press does.</li>
 *   <li><b>The context menu</b> of a row, by a right click, which neither selects the row nor opens its room, or by the
 *       menu key and Shift+F10 on the row with the keyboard focus; {@link #registerCommands} shows Shift+F10 in the
 *       window's list of keys. A room's: <i>Move to folder</i> with every folder by
 *       its path, such as <i>Family / School</i>, the one the room lies in disabled; <i>New folder...</i>, which makes a
 *       folder at the top level and moves the room into it; <i>Remove from folder</i>, to the top level, while the room
 *       lies in a folder. A folder's: <i>Move folder to</i> with <i>Top level</i> while the folder lies in another, and
 *       every folder by its path but itself, those inside it and the one it lies in; <i>Rename...</i>;
 *       <i>Delete</i>; <i>New folder inside...</i>; <i>New folder at the top level...</i>.</li>
 *   <li><b>Deleting</b> a folder hands its rooms and folders to the folder it lay in, or the top level, at its place:
 *       its folders where it stood, keeping their entries and whether they are unfolded, its rooms after the rooms
 *       there. No room is lost.</li>
 * </ul>
 * A room or a folder moved into a folder lands after the rooms there, or after the folders, and the folder unfolds, so
 * that it shows. A new folder is unfolded and lands after the folders of its level. A new folder and a rename ask for
 * the name in a {@link org.karthu.fx.dialog.CustomDialog} over the list's window; a name of whitespace only changes
 * nothing.
 *
 * <p><b>New room and the rooms' actions.</b> While the host offers {@linkplain #onNewRoomProperty() onNewRoom}, the
 * last header button <i>New room</i>, the entry <i>New room...</i> at the end of every room's context menu and in the
 * menu below the rows, and the command <i>New room</i> open a small dialog that asks for the new room's name, required,
 * and the persons to invite, from the {@linkplain #getNewRoomPersons() persons the host gives}; <i>Create</i> hands
 * both to the host, which makes the room and puts it into the model. A folder's context menu has no <i>New room...</i>,
 * since the room would not land in the folder. A room's context menu offers the
 * {@linkplain ChatRoom#getListActions() actions the host gives for it in the list} after the list's own entries, such
 * as <i>Remove from list</i> for a room that has ended for the reader, each calling the host, after a question for an
 * action that asks; they wait while the stage of one of them runs. The order of the rooms and their unread counts stay
 * the host's.
 *
 * <p><b>The search</b> above the rows narrows them by the rooms' titles and the folders' names, by karthu-fx's search
 * rule (see {@link NavigationTree}), and marks the match in each; a folder whose name matches keeps its whole content.
 * Emptied, it shows every row again. Ctrl+F in the rows and {@link #focusSearch()} put the focus into the field. There
 * Arrow down and Enter open the first room the search found, Arrow down moving the focus to the rows.
 *
 * <p><b>Opening.</b> A press on a room's row, or a key that moves the selection, such as Arrow down, opens the row's
 * room: the list sets the model's {@linkplain ChatModel#openRoomProperty() open room} to the host's room. The row of
 * the open room is selected, also when the host opens a room, which unfolds the folders above it; no row while none is
 * open. A change of the rooms or of the layout opens no other room: the selected row stays selected while it shows,
 * otherwise the open room's row, or the folded folder that hides it. The host closes a room it removes.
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
 * <p>Under it stands the switch <i>All sounds off</i>, bound to the model's
 * {@linkplain ChatModel#soundsOffProperty() soundsOff} both ways in the same way, while the model has
 * {@linkplain ChatModel#getSounds() sounds}: the reader's one switch over every chat, which leaves each chat's own
 * {@linkplain ChatRoom#notificationSoundProperty() sound} as it is, so that turning the sounds back on brings every
 * chat back as it was. It belongs to the reader's own computer, so the connection does not disable it. An application
 * that offers the switch elsewhere, such as in its settings, hides it here with
 * {@link #soundsSwitchVisibleProperty() soundsSwitchVisible}.
 *
 * <p><b>Side bar content.</b> The {@linkplain #getHeaderButtons() header buttons} are the folder button, then the
 * tree's <i>Expand all</i> and <i>Collapse all</i>, which unfold and fold every folder, the layout keeping it: one
 * layout written for each; and last <i>New room</i>, while the host offers it.
 * {@link #focusContent()} puts the focus into the rows, on the open room's row, as when the side bar opens the list;
 * {@link #focusSearch()} into the search field. The list has no menu items of its own.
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
 *       {@code navigation-tree-text}), {@code chat-list-important}, the exclamation sign while an important message
 *       waits for the reader, {@code chat-list-mark}, the room's mark while it has one, and {@code chat-unread}, the
 *       badge of the unread count;</li>
 *   <li>{@code chat-list-folder} what a folder's row shows, holding {@code chat-list-folder-icon} (the folder's icon,
 *       open while it is unfolded, also {@code navigation-tree-icon}), {@code chat-list-title} (the name),
 *       {@code chat-list-important} (the sign of the rooms in it, while it is folded) and {@code chat-unread} (the
 *       unread sum);</li>
 *   <li>{@code chat-drop-before} and {@code chat-drop-into} on the row, the tree cell, a drop would go before or into,
 *       and {@code chat-drop-end} on the tree view while a drop would go to the end of the top level;</li>
 *   <li>{@code chat-new-folder} the folder button, beside {@code icon-button}; {@code chat-list-menu} the rows'
 *       context menu;</li>
 *   <li>{@code chat-new-room} the button <i>New room</i>, beside {@code icon-button}; {@code chat-new-room-dialog} the
 *       dialog of a new room, with the classes of a {@link org.karthu.fx.dialog.CustomDialog} and also
 *       {@code chat-persons-dialog}, holding the labels {@code chat-persons-label}, the name field
 *       {@code chat-persons-name}, the persons {@code chat-persons-list} in {@code chat-persons-scroll}, each a check
 *       box {@code chat-persons-choice}, and the buttons {@code chat-persons-cancel} and {@code chat-persons-ok};</li>
 *   <li>{@code chat-avatar} an avatar, with {@code chat-avatar-1} to {@code chat-avatar-8} for a person's automatic
 *       colour, {@code chat-avatar-chosen} for a colour the person chose, with {@code :light} while it is light, or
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

    /** The end of the id of the command New room, after the prefix. */
    private static final String NEW_ROOM_ID_END = ".new.room";

    private final ChatModel model;
    /** The hidden root of the tree; its children are the rows of the top level. */
    private final TreeItem<Object> root = new TreeItem<>();
    private final NavigationTree<Object> tree = new NavigationTree<>(root);
    /** The tree item of each room, kept while the room is in the model, so that a row keeps its item. */
    private final Map<ChatRoom, TreeItem<Object>> items = new IdentityHashMap<>();
    /** The tree item of each folder, kept while the folder is in the layout. */
    private final Map<ChatFolder, TreeItem<Object>> folderItems = new IdentityHashMap<>();
    /** The room the list shows for each id: the first room of the model with it. */
    private final Map<String, ChatRoom> roomsById = new HashMap<>();
    /** The reader's layout as the list edits it, made anew from the model's layout whenever the host sets one. */
    private ListLayout layout;
    /** The layout the list wrote into the model last. */
    private ChatLayout written;
    /** Whether the list arranges the tree: the folds it sets then are the layout's, no change of the reader's. */
    private boolean arranging;
    /**
     * Whether a change of the reader's is under way, or the tree unfolds the folders above the room the host opened:
     * a folder's fold then goes into the layout the list edits, which writes it once at the change's end or with the
     * reader's next change.
     */
    private boolean folding;
    /** Counts the arrangements, so that a folder's row follows what lies in its folder. */
    private final IntegerProperty arrangements = new SimpleIntegerProperty(this, "arrangements");
    /** Watches the model's rooms: a room added, removed or moved changes the rows. */
    private final Watch roomsWatch = new Watch(this::arrange);
    /** Watches the model's layout: one the host sets shows at once. */
    private final Watch layoutWatch = new Watch(this::layoutChanged);
    /** Watches the rooms' titles, which a search under way matches. */
    private final Watch titlesWatch = new Watch(this::searchAgain);
    private final InvalidationListener openRoomListener = observable -> selectOpenRoom();
    /** The folder button, the rows' context menu, dragging and the folder dialogs. */
    private final ListActions actions;
    /** The header buttons: the folder button, then the tree's Expand all and Collapse all, then New room. */
    private final List<Node> headerButtons;
    private final ObjectProperty<BiConsumer<String, List<ChatPerson>>> onNewRoom =
            new SimpleObjectProperty<>(this, "onNewRoom");
    private final ObservableList<ChatPerson> newRoomPersons = new NonNullList<>("persons of a new room");
    private final BooleanProperty soundsSwitchVisible = new SimpleBooleanProperty(this, "soundsSwitchVisible", true);
    /** Whether the list's command is in the window's registry. */
    private boolean commandsRegistered;

    /**
     * Creates a list of the model's rooms, in the model's layout.
     *
     * @param model the chat's model, shared with the chat's other components
     * @throws NullPointerException when the model is null
     * @since 1.1.0-RC3
     */
    public ChatList(ChatModel model) {
        this.model = Objects.requireNonNull(model, "model");
        layout = new ListLayout(model.getLayout());
        getStyleClass().add("chat-list");
        tree.getStyleClass().add("chat-list-tree");
        tree.setOpenMode(OpenMode.SELECTION);
        tree.setTextFunction(ChatList::textOf);
        tree.setOnOpen(this::open);
        tree.getSearchInput().promptTextProperty().bind(model.getTexts().searchConversationsTextProperty());
        tree.getSearchInput().clearTextProperty().bind(model.getTexts().clearSearchTextProperty());
        tree.getSearchInput().matchCountFormatProperty().bind(model.getTexts().searchCountTextProperty());
        tree.noMatchesTextProperty().bind(model.getTexts().noConversationsFoundTextProperty());
        tree.expandAllTextProperty().bind(model.getTexts().expandAllTextProperty());
        tree.collapseAllTextProperty().bind(model.getTexts().collapseAllTextProperty());
        tree.getTreeView().setCellFactory(view -> new ChatListCell(this));
        actions = new ListActions(this);
        List<Node> buttons = new ArrayList<>();
        buttons.add(actions.newFolderButton());
        buttons.addAll(tree.getHeaderButtons());
        // Expand all and Collapse all fold every folder in one change of the reader's: one layout written.
        ((Button) buttons.get(1)).setOnAction(event -> change(tree::expandAll));
        ((Button) buttons.get(2)).setOnAction(event -> change(tree::collapseAll));
        // New room comes last, so that the buttons before it keep their places.
        buttons.add(actions.newRoomButton());
        headerButtons = List.copyOf(buttons);
        VBox.setVgrow(tree, Priority.ALWAYS);
        getChildren().addAll(tree, new MeBar(model, soundsSwitchVisible));
        roomsWatch.list(model.getRooms());
        layoutWatch.values(model.layoutProperty());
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

    /**
     * Returns the buttons for the header of the side bar's panel: the folder button, which asks for a name and makes a
     * folder at the top level, then the tree's <i>Expand all</i> and <i>Collapse all</i>, which unfold and fold every
     * folder, and last <i>New room</i>, which shows only while the host offers it ({@link #onNewRoomProperty()
     * onNewRoom}). Their tooltips and accessible texts are the model's texts.
     *
     * @return the folder button, Expand all, Collapse all and New room, the same buttons on every call
     * @since 1.1.0-RC3
     */
    @Override
    public List<Node> getHeaderButtons() {
        return headerButtons;
    }

    /**
     * Registers the list's commands with the application's registry, so that the window's list of keys shows them and
     * finds a clash with them, in a context of the list's own node with the id of the prefix, named <i>Conversation
     * list</i>: the key the list handles itself, <i>Open context menu</i>, {@code <prefix>.context.menu}, on
     * Shift+F10, which opens the context menu of the row with the keyboard focus, as a fixed command without an action
     * ({@link CommandRegistry#addFixedCommand}); and, while the list has {@link #onNewRoomProperty() onNewRoom} at this
     * moment, <i>New room</i>, {@code <prefix>.new.room}, without a key, which opens the dialog of a new room and is
     * disabled once the host sets {@code onNewRoom} to null. So a host that offers <i>New room</i> sets
     * {@code onNewRoom} before it registers the commands; a host that offers none gets no command for it, and the id
     * stays free. The names follow the model's texts {@linkplain ChatTexts#contextMenuCommandTextProperty() Open
     * context menu}, {@linkplain ChatTexts#newRoomTooltipTextProperty() New room} and
     * {@linkplain ChatTexts#listContextTextProperty() Conversation list}. The list handles its keys also without a
     * registry. One registry per window, as for any command; a list registers its commands once.
     *
     * @param registry the command registry of the list's window
     * @param group    the group the commands are shown in, one of the registry's, such as <i>Chat</i>
     * @param idPrefix the start of the commands' ids and the id of their context, such as {@code chats}; another than
     *                 the {@link ChatView}'s
     * @throws NullPointerException     when the registry, the group or the prefix is null
     * @throws IllegalArgumentException when the prefix is blank, the group is not one of the registry's, or the
     *                                  registry has a context or a command with one of the ids the list registers
     *                                  already, or a context of the list's node; nothing is registered then
     * @throws IllegalStateException    when the list's commands are registered already
     * @since 1.1.0-RC3
     */
    public final void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        if (commandsRegistered) {
            throw new IllegalStateException("the chat list's commands are registered already");
        }
        ChatCommands.checkArguments(registry, group, idPrefix);
        OwnKey key = OwnKey.CONTEXT_MENU;
        boolean newRoomOffered = getOnNewRoom() != null;
        List<String> ids = newRoomOffered ? List.of(idPrefix + key.idEnd(), idPrefix + NEW_ROOM_ID_END)
                : List.of(idPrefix + key.idEnd());
        ChatCommands.checkFree(registry, group, List.of(idPrefix), List.of(this), ids);
        ChatTexts texts = model.getTexts();
        CommandContext context = registry.addContext(idPrefix, texts.getListContextText(), this);
        context.nameProperty().bind(texts.listContextTextProperty());
        Command menu = registry.addFixedCommand(group, context, idPrefix + key.idEnd(),
                texts.getContextMenuCommandText(), key.shortcut(), null);
        menu.nameProperty().bind(texts.contextMenuCommandTextProperty());
        if (newRoomOffered) {
            Command newRoom = registry.addCommand(group, context, idPrefix + NEW_ROOM_ID_END,
                    texts.getNewRoomTooltipText(), null, actions::askNewRoom);
            newRoom.nameProperty().bind(texts.newRoomTooltipTextProperty());
            newRoom.disabledProperty().bind(onNewRoom.isNull());
        }
        commandsRegistered = true;
    }

    /** The folder dialog the list asks at the moment, null while none: the tests' seam, since they show no window. */
    CustomDialog folderDialog() {
        return actions.dialog();
    }

    /**
     * The window of the dialog of a new room the list asks at the moment, null while none: the tests' seam, since they
     * show no window.
     */
    Stage newRoomDialog() {
        return actions.newRoomDialog();
    }

    /**
     * The window of the dialog a room's action in the list asks at the moment, null while none: the tests' seam, since
     * they show no window.
     */
    Stage actionDialog() {
        return actions.actionDialog();
    }

    // --- New room ----------------------------------------------------------------------------------------------------

    /**
     * The handler of <i>New room</i>, null, the default, while the host offers none: it gets the name the reader gave,
     * without the whitespace around it, and the persons they chose to invite, from the
     * {@linkplain #getNewRoomPersons() persons the host gives}, in that order. While it is set, the list shows the
     * header button <i>New room</i>, ends the rooms' context menus with <i>New room...</i>, opens a menu of <i>New
     * room...</i> on a right click below the rows, and enables the command <i>New room</i> that
     * {@link #registerCommands} adds when the handler is set before it; each opens a small dialog that asks for the
     * name, required, and the persons. A folder's menu has no <i>New room...</i>, since the room would not land in the
     * folder. The host creates the room in its backend and puts it into the model's rooms, where the list shows it like
     * any other.
     * <pre>{@code
     * list.getNewRoomPersons().setAll(contacts);
     * list.setOnNewRoom((name, persons) -> backend.createRoom(name, persons));
     * }</pre>
     *
     * @return the property of the handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<String, List<ChatPerson>>> onNewRoomProperty() {
        return onNewRoom;
    }

    /**
     * Whether the reader's bar shows the row of the switch <i>All sounds off</i> while the model has
     * {@linkplain ChatModel#getSounds() sounds}, true by default. An application that offers the switch elsewhere, such
     * as in its settings, bound to the model's {@linkplain ChatModel#soundsOffProperty() soundsOff} as the list's is,
     * sets it to false: the row then takes no room, and the model's switch works as before, the application's to show.
     *
     * @return the property of whether the row shows
     * @since 1.1.0-RC3
     */
    public final BooleanProperty soundsSwitchVisibleProperty() {
        return soundsSwitchVisible;
    }

    /**
     * Returns whether the reader's bar shows the row of the switch <i>All sounds off</i>.
     *
     * @return true while the row shows, given the model has sounds
     * @since 1.1.0-RC3
     */
    public final boolean isSoundsSwitchVisible() {
        return soundsSwitchVisible.get();
    }

    /**
     * Sets whether the reader's bar shows the row of the switch <i>All sounds off</i>.
     *
     * @param visible false to hide the row, for an application that offers the switch elsewhere
     * @since 1.1.0-RC3
     */
    public final void setSoundsSwitchVisible(boolean visible) {
        soundsSwitchVisible.set(visible);
    }

    /**
     * Returns the handler of <i>New room</i>.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<String, List<ChatPerson>> getOnNewRoom() {
        return onNewRoom.get();
    }

    /**
     * Sets the handler of <i>New room</i>, null for none.
     *
     * @param handler gets the name and the persons to invite
     * @since 1.1.0-RC3
     */
    public final void setOnNewRoom(BiConsumer<String, List<ChatPerson>> handler) {
        onNewRoom.set(handler);
    }

    /**
     * Returns the persons the dialog of <i>New room</i> offers to invite, in the host's order, such as the reader's
     * contacts; empty, the default, for a dialog that asks for the name alone. The dialog takes them as they are when
     * it opens. The list refuses a null person with a {@link NullPointerException}.
     *
     * @return the live list of the persons to invite
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatPerson> getNewRoomPersons() {
        return newRoomPersons;
    }

    /** The tree inside, whose search field's highlight marks in a row's title what matches the search. */
    NavigationTree<Object> tree() {
        return tree;
    }

    /** The reader's layout as the list edits it now. */
    ListLayout folders() {
        return layout;
    }

    /** Counts the arrangements of the tree: a folder's row watches it to follow what lies in its folder. */
    IntegerProperty arrangementsProperty() {
        return arrangements;
    }

    /** The rooms the list shows in a folder and in the folders inside it. */
    List<ChatRoom> roomsIn(ChatFolder folder) {
        List<ChatRoom> rooms = new ArrayList<>();
        for (String id : ListLayout.roomIds(folder)) {
            ChatRoom room = roomsById.get(id);
            if (room != null) {
                rooms.add(room);
            }
        }
        return rooms;
    }

    /**
     * Makes a change of the reader's: the rooms the list shows without the layout naming them are named at their
     * places, the change is made, and when the layout is another now, the list writes it into the model and shows it. A
     * change that changes nothing writes nothing and names nothing.
     *
     * @param edit the change of the {@linkplain #folders() layout}
     * @return whether the layout changed
     */
    boolean change(Runnable edit) {
        List<String> placed = layout.place(unnamedIds());
        ChatLayout before = layout.toLayout();
        boolean nested = folding;
        folding = true;
        try {
            edit.run();
        } finally {
            folding = nested;
        }
        ChatLayout after = layout.toLayout();
        if (after.equals(before)) {
            layout.unplace(placed);
            return false;
        }
        written = after;
        model.setLayout(after);
        arrange();
        return true;
    }

    /** The model's layout changed: one the host set replaces the layout the list edits. */
    private void layoutChanged() {
        if (model.getLayout() == written) {
            return;
        }
        layout = new ListLayout(model.getLayout());
        arrange();
    }

    /**
     * Puts the model's rooms into the tree as the layout places them, each in its own item, kept as long as the room is
     * in the model, and each folder in its own, kept as long as the folder is in the layout; after a change of the tree
     * it selects the row that was selected again, or the open room's. The one place that builds the tree from the
     * model: the rows carry the host's rooms and the list's folders as their values, which the cells and the open
     * handler tell apart.
     */
    private void arrange() {
        roomsById.clear();
        for (ChatRoom room : model.getRooms()) {
            roomsById.putIfAbsent(room.getId(), room);
        }
        Map<TreeItem<Object>, List<TreeItem<Object>>> wanted = new LinkedHashMap<>();
        Map<ChatRoom, TreeItem<Object>> keptRooms = new IdentityHashMap<>();
        Map<ChatFolder, TreeItem<Object>> keptFolders = new IdentityHashMap<>();
        collect(layout.top, root, wanted, keptRooms, keptFolders);
        List<TreeItem<Object>> top = wanted.get(root);
        List<TreeItem<Object>> unnamed = new ArrayList<>();
        for (String id : unnamedIds()) {
            unnamed.add(roomItem(roomsById.get(id), keptRooms));
        }
        top.addAll(roomRows(top), unnamed);

        Object selected = tree.getSelectedValue();
        boolean changed = false;
        arranging = true;
        try {
            // Every item first leaves the parent that no longer wants it, so that no item has two parents at a time.
            for (Map.Entry<ChatFolder, TreeItem<Object>> gone : folderItems.entrySet()) {
                if (!keptFolders.containsKey(gone.getKey()) && !gone.getValue().getChildren().isEmpty()) {
                    gone.getValue().getChildren().clear();
                    changed = true;
                }
            }
            for (Map.Entry<TreeItem<Object>, List<TreeItem<Object>>> parent : wanted.entrySet()) {
                Set<TreeItem<Object>> stay = Collections.newSetFromMap(new IdentityHashMap<>());
                stay.addAll(parent.getValue());
                changed |= parent.getKey().getChildren().removeIf(child -> !stay.contains(child));
            }
            for (Map.Entry<TreeItem<Object>, List<TreeItem<Object>>> parent : wanted.entrySet()) {
                if (!parent.getKey().getChildren().equals(parent.getValue())) {
                    parent.getKey().getChildren().setAll(parent.getValue());
                    changed = true;
                }
            }
            for (Map.Entry<ChatFolder, TreeItem<Object>> folder : keptFolders.entrySet()) {
                folder.getValue().setExpanded(folder.getKey().unfolded);
            }
        } finally {
            arranging = false;
        }
        items.clear();
        items.putAll(keptRooms);
        folderItems.clear();
        folderItems.putAll(keptFolders);
        titlesWatch.clear();
        for (ChatRoom room : model.getRooms()) {
            titlesWatch.values(room.titleProperty());
        }
        arrangements.set(arrangements.get() + 1);
        if (changed || tree.getSelectedValue() != selected) {
            selectAgain(selected);
        }
    }

    /** How many of a level's items are rooms' items: they stand first. */
    private static int roomRows(List<TreeItem<Object>> items) {
        int rows = 0;
        while (rows < items.size() && items.get(rows).getValue() instanceof ChatRoom) {
            rows++;
        }
        return rows;
    }

    /**
     * Collects the items a folder of the layout wants as its children, its shown rooms first, then its folders, and
     * those of the folders inside it.
     */
    private void collect(ChatFolder folder, TreeItem<Object> item, Map<TreeItem<Object>, List<TreeItem<Object>>> wanted,
                         Map<ChatRoom, TreeItem<Object>> keptRooms, Map<ChatFolder, TreeItem<Object>> keptFolders) {
        List<TreeItem<Object>> children = new ArrayList<>();
        wanted.put(item, children);
        for (Object entry : folder.entries) {
            if (entry instanceof ChatFolder child) {
                TreeItem<Object> childItem = folderItems.get(child);
                if (childItem == null) {
                    childItem = folderItem(child);
                }
                keptFolders.put(child, childItem);
                children.add(childItem);
                collect(child, childItem, wanted, keptRooms, keptFolders);
            } else {
                ChatRoom room = roomsById.get(entry);
                if (room != null && !keptRooms.containsKey(room)) {
                    children.add(roomItem(room, keptRooms));
                }
            }
        }
    }

    /** The item of a room, kept from the arrangement before, or new. */
    private TreeItem<Object> roomItem(ChatRoom room, Map<ChatRoom, TreeItem<Object>> keptRooms) {
        TreeItem<Object> item = items.get(room);
        if (item == null) {
            item = new TreeItem<>(room);
        }
        keptRooms.put(room, item);
        return item;
    }

    /** A new item of a folder, whose folding by the reader is a change the list writes into the layout. */
    private TreeItem<Object> folderItem(ChatFolder folder) {
        TreeItem<Object> item = new TreeItem<>(folder);
        item.setExpanded(folder.unfolded);
        item.expandedProperty().addListener((observable, before, unfolded) -> {
            if (arranging || !layout.holds(folder)) {
                return;
            }
            if (folding) {
                folder.unfolded = unfolded;
            } else {
                change(() -> folder.unfolded = unfolded);
            }
        });
        return item;
    }

    /** The ids of the model's rooms the layout does not name, in the model's order: shown at the top level. */
    private List<String> unnamedIds() {
        Set<String> named = new HashSet<>(layout.roomIds());
        List<String> ids = new ArrayList<>();
        for (ChatRoom room : model.getRooms()) {
            if (roomsById.get(room.getId()) == room && named.add(room.getId())) {
                ids.add(room.getId());
            }
        }
        return ids;
    }

    /** The reader opened a row: a room's row opens the room in the model. */
    private void open(Object value) {
        if (value instanceof ChatRoom room) {
            model.setOpenRoom(room);
        }
    }

    /**
     * The open room changed: its row is selected, the folders above it unfolding, or none while no room is open; a
     * selection that opens nothing.
     */
    private void selectOpenRoom() {
        // The folders that unfold are no change of the reader's: the layout keeps them, and writes nothing now.
        boolean nested = folding;
        folding = true;
        try {
            tree.select(model.getOpenRoom());
        } finally {
            folding = nested;
        }
    }

    /**
     * Selects again, after the tree changed, the row that was selected while it shows as it is, otherwise the open
     * room's row, or the folded folder that hides it, or none: a selection that opens nothing and unfolds no folder.
     */
    private void selectAgain(Object selected) {
        if (selected != null && showsAsItIs(selected)) {
            tree.select(selected);
            return;
        }
        Object shown = model.getOpenRoom();
        TreeItem<Object> item = shown == null ? null : items.get(shown);
        if (item != null && !searching()) {
            for (TreeItem<Object> up = item.getParent(); up != null && up != root; up = up.getParent()) {
                if (!up.isExpanded()) {
                    shown = up.getValue();
                }
            }
        }
        tree.select(shown);
    }

    /**
     * Whether the row of a value shows without a folder unfolding; during a search, whether the tree holds the value.
     */
    private boolean showsAsItIs(Object value) {
        TreeItem<Object> item = value instanceof ChatFolder folder ? folderItems.get(folder) : items.get(value);
        if (item == null || item.getParent() == null) {
            return false;
        }
        if (searching()) {
            return true;
        }
        for (TreeItem<Object> up = item.getParent(); up != null && up != root; up = up.getParent()) {
            if (!up.isExpanded()) {
                return false;
            }
        }
        return true;
    }

    /** Whether the tree shows a search, a copy of the tree. */
    private boolean searching() {
        String text = tree.getSearchInput().getText();
        return text != null && !text.isBlank();
    }

    /**
     * A room's title or a folder's name changed: a search under way matches them again. The tree searches anew when it
     * gets another search text function, one that matches the titles and names as before.
     */
    void searchAgain() {
        tree.setSearchTextFunction(new TitleOf());
    }

    /** The text of a row: a room's title, a folder's name, the empty text for none. */
    private static String textOf(Object value) {
        String text = null;
        if (value instanceof ChatRoom room) {
            text = room.getTitle();
        } else if (value instanceof ChatFolder folder) {
            text = folder.getName();
        }
        return text == null ? "" : text;
    }

    /** What the search matches of a row, its title or name: a new object for every new search. */
    private static final class TitleOf implements Function<Object, String> {

        @Override
        public String apply(Object value) {
            return textOf(value);
        }
    }
}
