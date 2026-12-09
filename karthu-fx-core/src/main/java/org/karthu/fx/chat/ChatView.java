package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.dialog.CustomDialog;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One conversation of the chat: the {@linkplain ChatModel#openRoomProperty() open room} of a {@link ChatModel}, with a
 * header above its messages, which are cards in a list, and the input below them. While no room is open, the view
 * says <i>Choose a conversation</i>.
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
 * <p><b>Deleting and copying.</b> Every card has a context menu, by a right click or, for the card with the keyboard
 * focus in the list, by the menu key or Shift+F10, with <i>Copy text</i>, which copies the message's Markdown text, and
 * <i>Delete</i> where the reader may delete. A right click on a card's text opens the text's own menu, with its
 * <i>Copy</i> for the selection, and the card's entries in place of <i>Copy Markdown</i>. The reader deletes their own
 * messages for everyone once the host has set {@link #onDeleteProperty() onDelete}: on the reader's card of a message
 * that is not deleted, a trash shows beside the bubble while the pointer is on the card or the card has the keyboard
 * focus, and the context menu has <i>Delete</i>. Both ask <i>Delete this message for everyone?</i> with <i>Delete</i>
 * and <i>Cancel</i>, <i>Cancel</i> the default, so that Enter never deletes, and hand the host's message to
 * {@code onDelete} once the reader confirms. The view deletes nothing by itself: the host deletes the message in its
 * backend and sets its deletion time, which turns the card into its placeholder.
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
 * <p><b>The input</b> below the list sends what the reader writes to the open room through
 * {@link #onSendProperty() onSend}, which the host answers with a stage:
 * <pre>{@code
 * view.setOnSend((room, markdown) -> backend.send(room.getId(), markdown));
 * }</pre>
 * Enter sends, Shift+Enter makes a new line; an empty input, or one of spaces and new lines only, sends nothing, and a
 * text goes without the empty lines before it and the spaces and lines after it. A switch <i>Text</i> / <i>Code</i>
 * chooses what the text is: on <i>Text</i> it goes as written, as Markdown; on <i>Code</i> it is written in the font of
 * code and goes as one fenced block in the language chosen beside the switch, from the view's
 * {@linkplain #getCodeLanguages() code languages}, Java first. While the stage runs the input keeps the text, is
 * disabled and says <i>Sending ...</i> under the text. When the stage completes, the input clears and the switch goes
 * back to <i>Text</i>, the language staying chosen for the next code; when it fails, the text stays and the line says
 * <i>Not sent:</i> and the reason, the message of the stage's exception, until the reader changes the text. The view
 * makes no size check: the host's backend knows its limits and fails the stage with the reason. Sending also brings
 * the list back to the newest message and keeps it there, as in a room opened without unread messages, so that the
 * reader sees their message arrive. Without {@code onSend} the input sends nothing and its send button is off. The
 * text belongs to the open room: every room keeps its draft, with the switch, a stage that runs and a reason, and
 * another room opens with its own; a stage's outcome goes to the room the text was sent in.
 *
 * <p><b>The connection.</b> While the model's {@linkplain ChatModel#connectionProperty() connection} is not
 * {@linkplain ChatConnection#isConnected() there}, a notice lies above the input, also while no room is open, with
 * the state's icon and text: <i>Connection lost. Next try at 14:32.</i> and the reason, <i>Not connected.</i>,
 * <i>This device waits for the admin's confirmation.</i> or <i>The messages stopped coming:</i> and the reason. The
 * input stays, keeps what the reader typed and is disabled; once the connection is back it is enabled again with the
 * text still there. A text sent before keeps its stage: the input waits for both.
 *
 * <p><b>Files.</b> A message with a {@linkplain ChatMessage#getFile() file} shows the file's card in its bubble: the
 * icon of the file's type, its name, and its size and type, with the message's text under it when it has one. The
 * reader sends files with the paperclip beside the input, which chooses several files, or by dragging files onto the
 * view, which shows a frame over the conversation that says what a drop does, names the files, and names the folders
 * a drop leaves out. Both hand the open room and the files to {@link #onSendFilesProperty() onSendFiles} in one call,
 * and the host sends each file as a message of its own; a text in the input stays there:
 * <pre>{@code
 * view.setOnSendFiles((room, paths) -> paths.forEach(path -> room.getUploads().add(backend.send(room, path))));
 * view.setOnCancel(file -> backend.cancel(file));
 * view.setOnRetry(file -> backend.sendAgain(file));
 * view.setOnDismiss(file -> model.getOpenRoom().getUploads().remove(file));
 * }</pre>
 * Every file the reader sends, an {@linkplain ChatRoom#getUploads() upload} of the room, shows as the reader's own
 * card after the messages, with the state of its {@linkplain ChatFile#transferProperty() transfer}: its place in the
 * host's queue, its progress with the size done, the speed and the time left, the next try while it waits for the
 * connection, or why it was not sent; with <i>Cancel</i> ({@link #onCancelProperty() onCancel}) while it waits or
 * moves, <i>Try again</i> ({@link #onRetryProperty() onRetry}) after a failure, and a close button
 * ({@link #onDismissProperty() onDismiss}) on a file that was not sent (see {@link ChatTransfer}). The cards of the
 * uploads take at most half of the conversation's height and scroll beyond it. The view formats the sizes, speeds
 * and times itself. While the connection is not there, the paperclip is disabled, a drop is refused and <i>Try
 * again</i> is disabled; <i>Cancel</i> and the close button stay.
 *
 * <p><b>Saving.</b> Once the host has set {@link #onSaveProperty() onSave}, the file of every message offers
 * <i>Save</i> while nothing moves, the reader's own files too. How it saves is the room's
 * {@linkplain ChatRoom#saveModeProperty() save mode}: {@link ChatSaveMode#ASK} asks with the platform's save dialog,
 * which starts in the room's {@linkplain ChatRoom#saveFolderProperty() save folder}, else in the reader's
 * <i>Downloads</i> folder, and makes the chosen folder the room's; {@link ChatSaveMode#FOLDER} saves at once into the
 * room's folder, under the file's name made free with " (2)" and onward, every character no file name may hold made
 * an underscore. The view hands the host's file and the path to {@code onSave}:
 * <pre>{@code
 * view.setOnSave((file, path) -> backend.save(file, path));
 * view.setOnOpenFile(file -> getHostServices().showDocument(file.getSavedTo().toUri().toString()));
 * view.setOnShowInFolder(file -> files.showInFolder(file.getSavedTo()));
 * }</pre>
 * The card shows the save's state as it shows an upload's, with <i>Cancel</i> while it waits or moves, and <i>Not
 * saved:</i> and the reason with <i>Try again</i> after a failure. Once the save is
 * {@linkplain ChatTransfer.Done done}, or the host has set the file's {@linkplain ChatFile#savedToProperty() savedTo},
 * it offers <i>Open</i> ({@link #onOpenFileProperty() onOpenFile}) and <i>Show in folder</i>
 * ({@link #onShowInFolderProperty() onShowInFolder}), and with {@code savedTo} it says <i>Saved to</i> and the
 * folder, the path in its tooltip. The settings button at the header's end, shown while the view
 * has {@code onSave}, opens a small dialog of the room's settings with the one setting <i>Save files</i>: <i>Ask each
 * time</i> or <i>Into this folder</i> with a folder field, enabled only for the folder. Its <i>OK</i> writes the room's
 * save mode and, for the folder, its save folder; the host stores both per device and sets them again at the start.
 *
 * <p><b>The search.</b> With the view's commands {@linkplain #registerCommands registered}, Ctrl+F opens a search
 * above the messages, and Escape or its close button closes it. It searches the loaded messages' texts as their cards
 * show them, without the Markdown's marks, so {@code report is} finds <code>**report** is</code>, and the names of
 * their files; a deleted message and one the device cannot read have nothing to find. It matches as a Markdown view's
 * search does: the search as one piece, case and accents ignored. The hits come newest first, as a conversation is
 * read from the bottom, and the counter says which one the reader is at, <i>3 of 12</i>: Enter, or the up arrow, goes
 * to the next older hit, Shift+Enter, or the down arrow, to the next newer one, both wrapping around. The card of the
 * hit marks it, in its text with the card's Markdown view's search, and comes into view with the mark in the middle of
 * the list, unless it is in view already; there it stays while older messages arrive above it. The hits follow the
 * room: a new message adds its hits, a deleted one takes its own away. At the oldest loaded hit, and when the loaded
 * messages hold none, while the room {@linkplain ChatRoom#hasOlderProperty() has older messages}, the button
 * <i>Search older messages</i>, and Enter, searches on: it calls {@link #onLoadOlderProperty() onLoadOlder} page by
 * page, as scrolling up does, until a page brings a hit, which becomes the current one, or the room has nothing older,
 * which the bar then says. <i>Stop</i> ends it at any time; a page that fails to load ends it with <i>Could not load
 * older messages</i>, and the button tries again. Another room closes the search.
 *
 * <p><b>The tabs and the files.</b> The header holds the tabs <i>Chat</i>, the conversation and the input, and
 * <i>Files</i>, a table of the room's {@linkplain ChatRoom#getFiles() files}, which the host fills, complete and
 * independent of the loaded messages. The table shows each file's name with its type's icon, who shared it, when, its
 * size and its state or <i>Save</i>, as the file's card in the conversation does, through the same {@code onSave}, so
 * a file saved in one place shows as saved in the other. It follows the list and each file's transfer, sorts by every
 * column, newest first at the start, and the search field above it narrows it by the files' names. <i>Share a file</i>
 * chooses files to send as the paperclip does, through {@link #onSendFilesProperty() onSendFiles}. While the model
 * knows the reader's {@linkplain ChatModel#storageUsedProperty() storage use} and
 * {@linkplain ChatModel#storageLimitProperty() limit}, a line under the table says <i>9.8 GB of 50 GB used</i>. Every
 * room opens on <i>Chat</i> with the files' search empty; the input keeps its text while <i>Files</i> hides it.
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
 *       room, header, list and uploads;</li>
 *   <li>{@code chat-header} the header, holding {@code chat-header-picture} (the avatar and, for a direct
 *       conversation, its presence dot), {@code chat-header-names} with {@code chat-title}, {@code chat-subtitle}
 *       (online or offline, or <i>Only you</i>) and {@code chat-members} (a group's members, whose graphic
 *       {@code chat-member-line} holds a {@code chat-member} per name, a label with its presence dot as graphic, and
 *       {@code chat-more-members}), the tabs {@code chat-tabs}, and the settings button {@code chat-settings-button},
 *       an {@code icon-button} with the icon {@code chat-settings-icon};</li>
 *   <li>{@code chat-tab} a tab, a toggle button, {@code :selected} while it is shown, also {@code chat-tab-chat} or
 *       {@code chat-tab-files};</li>
 *   <li>{@code chat-presence} a presence dot, {@code :online} while its person is online;</li>
 *   <li>{@code chat-messages} the list, {@code chat-message-cell} a row of it, never {@code :selected};
 *       {@code chat-message-menu} the cards' context menu, which is the list's;</li>
 *   <li>{@code chat-older} the row above the oldest loaded message and in an empty room's list, {@code :loading},
 *       {@code :failed} or {@code :start} by what it says, holding the label {@code chat-older-text} and, while it is
 *       {@code :failed}, the button {@code chat-older-retry};</li>
 *   <li>{@code chat-unread-line} the line <i>New messages</i> above the first unread message, holding the label
 *       {@code chat-unread-text} between two {@code chat-unread-rule}s;</li>
 *   <li>{@code chat-search} the search's bar above the list, holding the search field {@code chat-search-field}, a
 *       {@link org.karthu.fx.form.SearchInput} whose counter {@code chat-search-count} (also {@code form-search-count},
 *       {@code :no-match} without hits) and arrows {@code chat-search-older-match} and {@code chat-search-newer-match}
 *       are its own controls, the label {@code chat-search-status}, the buttons {@code chat-search-older} and
 *       {@code chat-search-stop}, and the close button {@code chat-search-close}, an {@code icon-button}; a file's
 *       {@code chat-file-name} is {@code :search-current} while it holds the current hit;</li>
 *   <li>{@code chat-card} a message's card, {@code :own} for the reader's own; in it {@code chat-card-header} the
 *       line of {@code chat-name}, {@code chat-time} and {@code chat-not-verified} (with the icon
 *       {@code chat-not-verified-icon}), {@code chat-bubble}, {@code :placeholder} while it shows a placeholder,
 *       holding the Markdown view {@code chat-text} or the label {@code chat-placeholder} with the icon
 *       {@code chat-placeholder-icon}, and {@code chat-delete-button} the trash, an {@code icon-button};</li>
 *   <li>{@code chat-file} a file's card in a bubble, {@code :waiting} while its file waits for the connection,
 *       {@code :not-sent} for an upload that was not sent, {@code :not-saved} for a file whose save failed, holding
 *       the icon {@code chat-file-icon}, {@code chat-file-lines} with the label {@code chat-file-name}, the progress
 *       bar {@code chat-file-progress} and the label {@code chat-file-info}, and {@code chat-file-actions} with the
 *       buttons {@code chat-file-cancel}, {@code chat-file-retry}, {@code chat-file-open}, {@code chat-file-show} and
 *       {@code chat-file-save}, each a {@code chat-file-action}, and the close button {@code chat-file-dismiss}, an
 *       {@code icon-button};</li>
 *   <li>{@code chat-files} the tab <i>Files</i>, holding {@code chat-files-toolbar} with the search field
 *       {@code chat-files-search}, a {@link org.karthu.fx.form.SearchInput}, and the button {@code chat-files-share}
 *       with the icon {@code chat-files-share-icon}, the table {@code chat-files-table}, whose columns, their headers
 *       and cells are {@code chat-files-name}, {@code chat-files-sender}, {@code chat-files-date},
 *       {@code chat-files-size} and {@code chat-files-state}, its placeholder {@code chat-files-placeholder}, and the
 *       label {@code chat-storage}; a name cell holds {@code chat-files-name-box} with the icon
 *       {@code chat-files-icon}, a state cell a {@code chat-file} that is also {@code chat-file-row}, without icon and
 *       name;</li>
 *   <li>{@code chat-uploads} the scroll pane of the uploads after the list, holding {@code chat-upload-cards}, a
 *       {@code chat-upload} per upload, a {@code chat-card} that is always {@code :own} and {@code :not-sent} while
 *       its file was not sent;</li>
 *   <li>{@code chat-drop-frame} the frame over the conversation while files are dragged onto it, holding
 *       {@code chat-drop-content} with the icon {@code chat-drop-icon} and the labels {@code chat-drop-title},
 *       {@code chat-drop-names} and {@code chat-drop-folders};</li>
 *   <li>{@code chat-settings} the dialog of a room's settings, with the classes of a
 *       {@link org.karthu.fx.dialog.CustomDialog}, holding the label {@code chat-settings-label}, the radio buttons
 *       {@code chat-settings-ask} and {@code chat-settings-folder}, the folder field {@code chat-settings-path}, a
 *       {@link org.karthu.fx.form.PathInput}, and the buttons {@code chat-settings-cancel} and
 *       {@code chat-settings-ok};</li>
 *   <li>{@code chat-avatar} an avatar, with {@code chat-avatar-1} to {@code chat-avatar-8} for a person's colour or
 *       {@code chat-avatar-group} for a group, holding {@code chat-avatar-circle}, {@code chat-initials} and
 *       {@code chat-avatar-icon}, the group symbol;</li>
 *   <li>{@code chat-notice} the notice of the connection, a label with the icon {@code chat-notice-icon};</li>
 *   <li>{@code chat-input} the input, {@code :code} while its switch is on <i>Code</i>, holding the text area
 *       {@code chat-input-text}, the line {@code chat-input-status} (<i>Sending ...</i>, or {@code :failed} why a text
 *       was not sent) and the row {@code chat-input-tools} of the switch {@code chat-mode} with the toggle buttons
 *       {@code chat-mode-text} and {@code chat-mode-code}, the choice of the language {@code chat-language}, the hint
 *       {@code chat-input-hint}, the paperclip {@code chat-attach}, an {@code icon-button} with the icon
 *       {@code chat-attach-icon}, and the send button {@code chat-send}, an {@code icon-button} with the icon
 *       {@code chat-send-icon}.</li>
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
    private final ObjectProperty<Consumer<ChatMessage>> onDelete = new SimpleObjectProperty<>(this, "onDelete");
    private final ObjectProperty<BiFunction<ChatRoom, String, CompletionStage<?>>> onSend =
            new SimpleObjectProperty<>(this, "onSend");
    private final ObjectProperty<BiConsumer<ChatRoom, List<Path>>> onSendFiles =
            new SimpleObjectProperty<>(this, "onSendFiles");
    private final ObjectProperty<Consumer<ChatFile>> onCancel = new SimpleObjectProperty<>(this, "onCancel");
    private final ObjectProperty<Consumer<ChatFile>> onRetry = new SimpleObjectProperty<>(this, "onRetry");
    private final ObjectProperty<Consumer<ChatFile>> onDismiss = new SimpleObjectProperty<>(this, "onDismiss");
    private final ObjectProperty<BiConsumer<ChatFile, Path>> onSave = new SimpleObjectProperty<>(this, "onSave");
    private final ObjectProperty<Consumer<ChatFile>> onOpenFile = new SimpleObjectProperty<>(this, "onOpenFile");
    private final ObjectProperty<Consumer<ChatFile>> onShowInFolder =
            new SimpleObjectProperty<>(this, "onShowInFolder");
    /** <i>Save</i> on a file's card: where the file goes, asked or in the room's folder. */
    private final FileSaving fileSaving = new FileSaving(this);
    /** The dialog of the open room's settings, which the header's settings button opens. */
    private final ChatSettings settings = new ChatSettings(this);
    /** The cards of the files the reader sends, after the messages. */
    private final UploadList uploads = new UploadList(this);
    /** The paperclip's choice of files and the files dropped onto the view. */
    private final FileSending fileSending;
    /** The largest share of the conversation's height the cards of the files the reader sends take. */
    private static final double UPLOADS_SHARE = 0.5;
    private final ObservableList<String> codeLanguages = FXCollections.observableArrayList(CODE_LANGUAGES);
    private final Label noRoom = new Label();
    private final BorderPane roomPane = new BorderPane();
    private final ChatHeader header;
    private final ChatInput input;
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
    private final MessageActions actions = new MessageActions(this, messages);
    /** The search in the conversation, its bar above the list. */
    private final ConversationSearch search;
    /** The view's commands in the window's registry; null until they are registered. */
    private ChatCommands commands;
    /** The tabs <i>Chat</i> and <i>Files</i> in the header. */
    private final ChatTabs tabs;
    /** The page of the tab <i>Files</i>. */
    private final FilesTab files;
    private final ObservableValue<Boolean> listFocused = messages.sceneProperty()
            .flatMap(Scene::focusOwnerProperty)
            .map(owner -> owner == messages)
            .orElse(false);
    /**
     * The languages a {@link org.karthu.fx.markdown.MarkdownView} colours, by the names a reader knows them by, Java
     * first: the input's choice of languages until the host changes it.
     */
    private static final List<String> CODE_LANGUAGES =
            List.of("Java", "JSON", "YAML", "SQL", "XML", "HTML", "Bash", "PowerShell", "Markdown");
    /** How often the list is laid out and scrolled at most in one layout to show the newest message at its bottom. */
    private static final int NEWEST_ROUNDS = 4;

    /**
     * Whether every layout shows the newest message at the bottom, until the reader scrolls, presses a key or a mouse
     * button in the list: from the opening of a room without unread messages, from a change of the room's messages
     * while the reader saw the newest whole at the bottom, and after the reader's own send.
     */
    private boolean followNewest;

    /**
     * Whether the reader sent a text in the open room since it opened: the line <i>New messages</i> then goes in
     * without pulling the view away from the newest message, also when the room's messages arrive after the send.
     */
    private boolean sentSinceOpen;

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
        tabs = new ChatTabs(model.getTexts());
        files = new FilesTab(this);
        header = new ChatHeader(this);
        search = new ConversationSearch(this);
        roomPane.getStyleClass().add("chat-room");
        roomPane.setTop(header);
        roomPane.setCenter(pages());
        input = new ChatInput(this);
        // The connection's notice above the input, shown also while no room is open.
        fileSending = new FileSending(this);
        BorderPane frame = new BorderPane(new StackPane(roomPane, noRoom, fileSending.frame()));
        frame.setBottom(new VBox(new ConnectionNotice(model), input));
        getChildren().add(frame);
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

    /**
     * The handler of a text the reader sends, given the open room and the text as Markdown, code as a fenced block. It
     * returns a stage that completes when the host's backend has the text, or fails with the reason the input shows,
     * the message of its exception; the stage may complete on any thread, the view takes its outcome onto the JavaFX
     * application thread. A handler that throws, or returns no stage, counts as a failed send. Null, the default,
     * leaves the input without sending.
     *
     * @return the property of the send handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiFunction<ChatRoom, String, CompletionStage<?>>> onSendProperty() {
        return onSend;
    }

    /**
     * Returns the handler of a text the reader sends.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiFunction<ChatRoom, String, CompletionStage<?>> getOnSend() {
        return onSend.get();
    }

    /**
     * Sets the handler of a text the reader sends.
     *
     * @param handler the handler, given the open room and the Markdown text, returning the stage of the sending; null
     *                for none
     * @since 1.1.0-RC3
     */
    public final void setOnSend(BiFunction<ChatRoom, String, CompletionStage<?>> handler) {
        onSend.set(handler);
    }

    /**
     * The languages the input offers for code, in the order of its choice, the first chosen at the start: every
     * language the {@link org.karthu.fx.markdown.MarkdownView} colours, by the names a reader knows, <i>Java</i>,
     * <i>JSON</i>, <i>YAML</i>, <i>SQL</i>, <i>XML</i>, <i>HTML</i>, <i>Bash</i>, <i>PowerShell</i> and
     * <i>Markdown</i>. A host shortens the list, orders it or adds a language of its own, such as
     * {@code view.getCodeLanguages().setAll("Java", "SQL")}; the input follows at once, keeps the chosen language
     * while it is in the list and chooses the first when it is taken out. Code goes as a fenced block that names its
     * language in lower case, as a Markdown view looks it up, such as {@code java} for <i>Java</i>; an empty list
     * sends code without a language.
     *
     * @return the view's list of code languages, by the names the reader chooses from
     * @since 1.1.0-RC3
     */
    public final ObservableList<String> getCodeLanguages() {
        return codeLanguages;
    }

    // --- Commands and the search --------------------------------------------------------------------------------------

    /**
     * Registers the view's commands with the application's registry, so that the reader finds them in the window's
     * list of keys and changes their keys there. They hold in a context of the view's own node with the id of the
     * prefix, named <i>Chat</i>: while the focus is in the view, their keys run them, before a command of the whole
     * window on the same key. The ids start with the prefix:
     * <ul>
     *   <li><i>Search in conversation</i>, {@code <prefix>.search}, on Ctrl+F (Cmd+F on macOS): it opens the search
     *       above the messages with the focus in its field, or puts the focus back into the open search's field and
     *       selects its text; on the tab <i>Files</i> it puts the focus into the files' search field and selects its
     *       text. It is disabled while no room is open.</li>
     *   <li><i>Show Chat tab</i>, {@code <prefix>.show.chat}, on Ctrl+Shift+1: it selects the tab <i>Chat</i> with the
     *       focus in the input. It is disabled while no room is open.</li>
     *   <li><i>Show Files tab</i>, {@code <prefix>.show.files}, on Ctrl+Shift+2: it selects the tab <i>Files</i> with
     *       the focus in its search field. It is disabled while no room is open.</li>
     * </ul>
     * The tabs' tooltips name the keys of their commands, <i>Files (Ctrl+Shift+2)</i>. The names follow the model's
     * texts {@linkplain ChatTexts#searchCommandTextProperty() Search in conversation},
     * {@linkplain ChatTexts#showChatCommandTextProperty() Show Chat tab},
     * {@linkplain ChatTexts#showFilesCommandTextProperty() Show Files tab} and
     * {@linkplain ChatTexts#commandContextTextProperty() Chat}. The registry's rules hold as for any command: one
     * registry per window, and the keys the user changed come back through
     * {@link CommandRegistry#setChangedShortcuts(java.util.Map)}, after the view's commands are registered. Without a
     * registry the view has no keys of its own. A view registers its commands once.
     *
     * @param registry the command registry of the view's window
     * @param group    the group the commands are shown in, one of the registry's, such as <i>Chat</i>
     * @param idPrefix the start of the commands' ids and the id of their context, such as {@code chat}
     * @throws NullPointerException     when the registry, the group or the prefix is null
     * @throws IllegalArgumentException when the prefix is blank, the group is not one of the registry's, or the
     *                                  registry has a context or a command with one of the view's ids already, or a
     *                                  context of the view's node; nothing is registered then
     * @throws IllegalStateException    when the view's commands are registered already
     * @since 1.1.0-RC3
     */
    public final void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        if (commands != null) {
            throw new IllegalStateException("the chat view's commands are registered already");
        }
        commands = new ChatCommands(this, registry, group, idPrefix);
    }

    /** The search in the conversation, which the cards ask what to mark. */
    ConversationSearch conversationSearch() {
        return search;
    }

    /** Has every card the list holds mark the search's current hit, or take its mark off. */
    void showSearchMarks() {
        for (Node node : messages.lookupAll(".chat-card")) {
            if (node instanceof MessageCard card) {
                card.showSearch();
            }
        }
    }

    /**
     * Brings the card of the search's current hit into view, with its mark in the middle of the list unless it is in
     * view already, and holds it there until the reader moves, also while older messages arrive above it.
     */
    void reveal(ChatMessage message) {
        if (messages.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            followNewest = false;
            place.release();
            place.reveal(flow, message, cell -> cell.card().searchMark());
        }
    }

    /** Gives the input's text the keyboard focus, or the list when the input cannot take it. */
    void focusInput() {
        if (!input.focusText()) {
            messages.requestFocus();
        }
    }

    // --- Files -------------------------------------------------------------------------------------------------------

    /**
     * The handler of the files the reader sends to the open room, by the paperclip or by dropping them onto the
     * conversation, given the room and the files' paths in the order the reader chose them; folders are left out. The
     * host sends each file as a message of its own, and puts each into the room's
     * {@linkplain ChatRoom#getUploads() uploads} meanwhile. A text in the input stays there. Null, the default, leaves
     * sending files off: the paperclip is disabled and a drop is refused.
     *
     * @return the property of the handler of the files the reader sends
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatRoom, List<Path>>> onSendFilesProperty() {
        return onSendFiles;
    }

    /**
     * Returns the handler of the files the reader sends.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatRoom, List<Path>> getOnSendFiles() {
        return onSendFiles.get();
    }

    /**
     * Sets the handler of the files the reader sends.
     *
     * @param handler the handler, given the open room and the files' paths; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnSendFiles(BiConsumer<ChatRoom, List<Path>> handler) {
        onSendFiles.set(handler);
    }

    /**
     * The handler of <i>Cancel</i> on a file whose transfer waits or moves, given the host's file. The host stops the
     * transfer and sets the file's {@linkplain ChatFile#transferProperty() transfer} to
     * {@link ChatTransfer.Cancelled}. <i>Cancel</i> works also while the connection is not there. Null, the default,
     * shows no <i>Cancel</i>.
     *
     * @return the property of the cancel handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatFile>> onCancelProperty() {
        return onCancel;
    }

    /**
     * Returns the handler of <i>Cancel</i> on a file's transfer.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatFile> getOnCancel() {
        return onCancel.get();
    }

    /**
     * Sets the handler of <i>Cancel</i> on a file's transfer.
     *
     * @param handler the handler, given the host's file; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnCancel(Consumer<ChatFile> handler) {
        onCancel.set(handler);
    }

    /**
     * The handler of <i>Try again</i> on a file whose transfer {@linkplain ChatTransfer.Failed failed}, given the host's
     * file. The host starts the transfer anew and sets the file's state. <i>Try again</i> is disabled while the
     * connection is not there. Null, the default, shows no <i>Try again</i>.
     *
     * @return the property of the retry handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatFile>> onRetryProperty() {
        return onRetry;
    }

    /**
     * Returns the handler of <i>Try again</i> on a failed transfer.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatFile> getOnRetry() {
        return onRetry.get();
    }

    /**
     * Sets the handler of <i>Try again</i> on a failed transfer.
     *
     * @param handler the handler, given the host's file; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnRetry(Consumer<ChatFile> handler) {
        onRetry.set(handler);
    }

    /**
     * The handler of the close button on the card of a file the reader sent that was not sent, its transfer
     * {@linkplain ChatTransfer.Cancelled cancelled} or {@linkplain ChatTransfer.Failed failed}, given the host's file.
     * The host takes the file out of the room's {@linkplain ChatRoom#getUploads() uploads}, which takes its card away.
     * Null, the default, shows no close button.
     *
     * @return the property of the dismiss handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatFile>> onDismissProperty() {
        return onDismiss;
    }

    /**
     * Returns the handler of the close button on the card of a file that was not sent.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatFile> getOnDismiss() {
        return onDismiss.get();
    }

    /**
     * Sets the handler of the close button on the card of a file that was not sent.
     *
     * @param handler the handler, given the host's file; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnDismiss(Consumer<ChatFile> handler) {
        onDismiss.set(handler);
    }

    /**
     * How the reader sends files: the paperclip's choice and the drop onto the view, and the seams of the tests for
     * both.
     */
    FileSending fileSending() {
        return fileSending;
    }

    // --- Saving files ------------------------------------------------------------------------------------------------

    /**
     * The handler of a file the reader saves, given the host's file and the path to save it to: the path the reader
     * chose in the save dialog, or the file's name in the room's {@linkplain ChatRoom#saveFolderProperty() save
     * folder}, made free (see {@link ChatSaveMode}). The host saves the file there in its backend, sets the file's
     * {@linkplain ChatFile#transferProperty() transfer} while it moves, and its {@linkplain ChatFile#savedToProperty()
     * savedTo} once it is saved. Null, the default, leaves saving off: the file cards show no <i>Save</i>.
     *
     * @return the property of the save handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatFile, Path>> onSaveProperty() {
        return onSave;
    }

    /**
     * Returns the handler of a file the reader saves.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatFile, Path> getOnSave() {
        return onSave.get();
    }

    /**
     * Sets the handler of a file the reader saves.
     *
     * @param handler the handler, given the host's file and the path to save it to; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnSave(BiConsumer<ChatFile, Path> handler) {
        onSave.set(handler);
    }

    /**
     * The handler of <i>Open</i> on a saved file, one whose {@linkplain ChatFile#savedToProperty() savedTo} is set or
     * whose save is {@linkplain ChatTransfer.Done done}, given the host's file. The host opens the saved file with the computer's program for it. Null, the default,
     * shows no <i>Open</i>.
     *
     * @return the property of the handler that opens a saved file
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatFile>> onOpenFileProperty() {
        return onOpenFile;
    }

    /**
     * Returns the handler of <i>Open</i> on a saved file.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatFile> getOnOpenFile() {
        return onOpenFile.get();
    }

    /**
     * Sets the handler of <i>Open</i> on a saved file.
     *
     * @param handler the handler, given the host's file; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnOpenFile(Consumer<ChatFile> handler) {
        onOpenFile.set(handler);
    }

    /**
     * The handler of <i>Show in folder</i> on a saved file, one whose {@linkplain ChatFile#savedToProperty() savedTo}
     * is set or whose save is {@linkplain ChatTransfer.Done done}, given the host's file. The host shows the folder of the saved file in the computer's file manager. Null,
     * the default, shows no <i>Show in folder</i>.
     *
     * @return the property of the handler that shows a saved file's folder
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatFile>> onShowInFolderProperty() {
        return onShowInFolder;
    }

    /**
     * Returns the handler of <i>Show in folder</i> on a saved file.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatFile> getOnShowInFolder() {
        return onShowInFolder.get();
    }

    /**
     * Sets the handler of <i>Show in folder</i> on a saved file.
     *
     * @param handler the handler, given the host's file; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnShowInFolder(Consumer<ChatFile> handler) {
        onShowInFolder.set(handler);
    }

    /**
     * How the reader saves a file of the open room: <i>Save</i> on the file cards goes through it, and the seam of the
     * tests for the save dialog.
     */
    FileSaving fileSaving() {
        return fileSaving;
    }

    /** Opens the dialog of the open room's settings: the header's settings button. */
    void openSettings() {
        settings.open(model.getOpenRoom());
    }

    /**
     * The window of the dialog of a room's settings the view shows at the moment, null while none. Package-private: the
     * tests' seam, since the view shows it only in a shown window; it is no part of the API.
     */
    Stage settingsDialog() {
        return settings.stage();
    }

    /**
     * The conversation under the header: the list of the messages, and after them the cards of the files the reader
     * sends, which take at most half of its height.
     */
    private BorderPane conversation() {
        BorderPane conversation = new BorderPane(messages);
        conversation.setTop(search.bar());
        conversation.setBottom(uploads);
        uploads.maxHeightProperty().bind(conversation.heightProperty().multiply(UPLOADS_SHARE));
        return conversation;
    }

    // --- The tabs and the files -------------------------------------------------------------------------------------

    /** The tabs <i>Chat</i> and <i>Files</i>, which the header shows at its end, beside the settings button. */
    ChatTabs tabs() {
        return tabs;
    }

    /**
     * The pages of the tabs: the conversation under the header while <i>Chat</i> is selected, the room's files while
     * <i>Files</i> is, which also hides the input, keeping its text.
     */
    private StackPane pages() {
        BorderPane conversation = conversation();
        conversation.visibleProperty().bind(tabs.filesShownProperty().not());
        files.visibleProperty().bind(tabs.filesShownProperty());
        tabs.filesShownProperty().addListener((observable, before, now) -> showInput());
        return new StackPane(conversation, files);
    }

    /** Shows another room's files, and the tab <i>Chat</i>, the conversation, as every room opens. */
    private void showRoomsFiles(ChatRoom room) {
        files.show(room);
        tabs.showChat();
        showInput();
    }

    /** Shows the input while a room is open on the tab <i>Chat</i>. */
    private void showInput() {
        boolean shown = model.getOpenRoom() != null && !tabs.filesShown();
        input.setVisible(shown);
        input.setManaged(shown);
    }

    /** Whether the tab <i>Files</i> is selected. */
    boolean filesShown() {
        return tabs.filesShown();
    }

    /** Selects the tab <i>Chat</i> and puts the focus into the input: the command of the tab. */
    void showChatTab() {
        tabs.showChat();
        focusInput();
    }

    /** Selects the tab <i>Files</i> and puts the focus into its search field: the command of the tab. */
    void showFilesTab() {
        tabs.showFiles();
        files.focusSearch();
    }

    /** Puts the focus into the search field of the tab <i>Files</i> and selects its text. */
    void focusFilesSearch() {
        files.focusSearch();
    }

    // --- Deleting ----------------------------------------------------------------------------------------------------

    /**
     * The handler of a deletion the reader confirmed, given the host's message. Null, the default, leaves deleting
     * off: the cards show no trash and their context menus no <i>Delete</i>. The view deletes nothing by itself; the
     * host deletes the message in its backend and then sets its {@linkplain ChatMessage#deletedAtProperty() deletion
     * time}, which turns the card into its placeholder.
     *
     * @return the property of the delete handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatMessage>> onDeleteProperty() {
        return onDelete;
    }

    /**
     * Returns the handler of a deletion the reader confirmed.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatMessage> getOnDelete() {
        return onDelete.get();
    }

    /**
     * Sets the handler of a deletion the reader confirmed.
     *
     * @param handler the handler, given the host's message; null for none, which leaves deleting off
     * @since 1.1.0-RC3
     */
    public final void setOnDelete(Consumer<ChatMessage> handler) {
        onDelete.set(handler);
    }

    /** Whether the reader may delete a message: their own, not deleted yet, with a delete handler set. */
    boolean canDelete(ChatMessage message) {
        return message != null && getOnDelete() != null && message.getDeletedAt() == null
                && isMine(message.getAuthor());
    }

    /** What the reader does with a message: the cards' trash and context menu go through it. */
    MessageActions actions() {
        return actions;
    }

    /**
     * Whether the list of messages is its scene's focus owner, so that the card of its focused row has the keyboard
     * focus.
     */
    ObservableValue<Boolean> listFocused() {
        return listFocused;
    }

    /**
     * The confirmation of a deletion the view asks at the moment, null while none. Package-private: the tests' seam,
     * since the view shows it only in a shown window; it is no part of the API.
     */
    CustomDialog confirmation() {
        return actions.confirmation();
    }

    /**
     * Replaces where the cards' <i>Copy text</i> puts the text, the system clipboard by default. Package-private: the
     * tests' seam, so that no test touches the clipboard of the machine it runs on; it is no part of the API.
     */
    void setClipboard(Consumer<String> clipboard) {
        actions.setClipboard(clipboard);
    }

    /** Whether a person is the reader: the model's reader has the person's id. */
    boolean isMine(ChatPerson person) {
        ChatPerson me = model.getMe();
        return me != null && person != null && me.getId().equals(person.getId());
    }

    /**
     * Shows the newest message at the bottom of the list again and keeps it there, as after opening a room, until the
     * reader scrolls, presses a key or a mouse button in the list: when the reader sends a text and when it is sent,
     * so that they see their message arrive.
     */
    void followNewestAgain() {
        followNewest = model.getOpenRoom() != null;
        sentSinceOpen = followNewest;
        requestLayout();
    }

    /** Shows the model's open room, or the text that asks for one. */
    private void showOpenRoom() {
        ChatRoom room = model.getOpenRoom();
        roomPane.setVisible(room != null);
        noRoom.setVisible(room == null);
        header.show(room);
        input.show(room);
        uploads.show(room);
        search.show(room);
        showRoomsFiles(room);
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
        sentSinceOpen = false;
    }

    /**
     * Places the line <i>New messages</i> above the first of the open room's last unread messages written by others,
     * once the room has messages, and holds it at the top of the list. It does so in a layout, after the host put
     * all the messages it had at hand into the room. Without a message by others the room opens at the newest, and
     * after the reader's own send it stays there.
     */
    private void placeTheLine() {
        if (unreadToPlace <= 0 || watched == null || watched.isEmpty()) {
            return;
        }
        ChatMessage first = firstUnread(watched, unreadToPlace);
        unreadToPlace = 0;
        unreadLine.set(first);
        if (first == null || sentSinceOpen) {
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
