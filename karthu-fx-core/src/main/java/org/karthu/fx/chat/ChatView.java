package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.markdown.parser.TypedEmojis;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
 * the reader scrolls, so a room of thousands of messages opens and scrolls as fast as a short one. Others' cards sit on
 * the left, the reader's own on the right: a message is the reader's when its author has the
 * {@linkplain ChatModel#meProperty() reader's} id. A card shows the author's avatar, the initials in a circle of the
 * person's {@linkplain ChatPerson#colorProperty() chosen colour} or else of one of eight colours chosen by the person's
 * id; the display name, with the display name and below it the person name (the id) in its tooltip, so that two people
 * of the same display name stay apart; the time, with the date for a message of another day; and the text, rendered as
 * Markdown and as high as the whole text, never collapsed, a single line break shown as a line break, as the reader
 * typed it. Its emojis show as drawings, also a smiley such as {@code :-)} and an emoji's name such as
 * {@code :rocket:}, unless the host leaves them as typed ({@link #convertSmileysProperty() convertSmileys},
 * {@link #convertEmojiNamesProperty() convertEmojiNames}). Its bubble is as wide as the text needs, at most 72&nbsp;%
 * of the view's width, and 94&nbsp;% for a message that holds a code block, whose lines do not wrap. A
 * {@linkplain ChatMessage#deletedAtProperty() deleted} message shows a placeholder with the time of the deletion, an
 * {@linkplain ChatMessage#readableProperty() unreadable} one a placeholder that says so, and a message that is not
 * {@linkplain ChatMessage#verifiedProperty() verified} the mark <i>Not verified</i> beside the name, with the
 * {@linkplain ChatMessage#verificationNoteProperty() note} in its tooltip. The host's
 * {@linkplain ChatMessage#noteProperty() note} on a message, verified or not, shows as a small icon beside its time
 * with the note in its tooltip, and on a message that is not verified also in the mark's tooltip, a blank line after
 * the verification note. A link the reader clicks goes to {@link #onOpenLinkProperty() onOpenLink}; the view opens
 * nothing by itself.
 *
 * <p><b>Replies.</b> A message that answers another, whose {@linkplain ChatMessage#replyToProperty() replyTo} the host
 * set, shows a quote of the original at the top of its bubble, above the content: a stripe in the colour of the
 * original author's avatar, the author's display name and up to two lines of the original, cut off with an ellipsis.
 * The original is the message of the {@linkplain ChatReplyTo#number() number} among the room's loaded messages, else
 * the {@linkplain ChatReplyTo#original() original} the host's server sent along, so that a deletion shows at once and a
 * page of older messages that brings the original fills the quote in. The quote shows a text without its Markdown's
 * marks, as the search reads it, its lines joined and its emojis as the card shows them, never cut in two; of a text
 * that is empty then, such as an image alone, the alternative texts of its images, without one the first line of the
 * Markdown; of a code block its first lines as typed; of a secret the lock and its label as the card shows it, never
 * its value; of a file its type's icon and its name; of a deleted original <i>Message deleted</i>, of an unreadable one
 * the card's placeholder, and without any original, neither loaded nor from the host, <i>Reply to an older message</i>,
 * without a name or a stripe colour, or <i>Message not found</i> once the room has nothing older. The room's state
 * decides which: a room loaded to its start says <i>Message not found</i> at once, and a quote turns to it when the
 * room's first page arrives, by a jump to the original or by the reader's own scrolling. A reply to a reply quotes only
 * its own original. A screen reader hears <i>Reply to Anna: ...</i>; the search does not count the quote's text.
 *
 * <p>A click on the quote jumps to the original: its card comes into the middle of the list unless it is wholly in
 * view, and its bubble flashes for about 1.5 seconds. The list takes the focus with the original's row as the row the
 * keyboard goes on from, without showing it until the reader's next key in the list. An original that is not loaded,
 * while the room has older messages and the view has {@link #onLoadOlderProperty() onLoadOlder}, makes the view load
 * older pages one by one, as the search does, until the original is there, and then jump. Escape, the reader's
 * scrolling, any key or mouse press in the list, another room or a new jump end the loading, as they end the search's,
 * and a page that fails ends it with <i>Could not load older messages</i> and <i>Try again</i> at the top. Without
 * the handler, or with nothing older, a click on the quote of an original that is not there does nothing.
 *
 * <p>The reader replies once the host has set {@link #onReplyProperty() onReply}, to a message that offers it by the
 * rule of reacting (see <i>Reactions</i> below): ↩ in the bar beside the bubble, in front of the reactions, or
 * <i>Reply</i> at the top of the card's context menu and of the menu of its text opens a reply in the open room, in
 * place of one open already. A bar above the input shows the reply icon, <i>Reply to Anna</i>, the original's first
 * line as its quote shows it, never a secret's value, and &times; (<i>Cancel reply</i>), and the text area takes the
 * focus; a screen reader hears <i>Reply to Anna: ...</i>. Escape in the input, or &times;, cancels the reply and
 * keeps the text, and that Escape does nothing else. The reply belongs to the room's draft: another room shows its own
 * reply or none, and back in the room the reply is there again. While the stage of a sent text or secret runs, ↩ and
 * <i>Reply</i> do nothing: the draft, with its reply, waits for the stage's outcome as it is. A text, code or a
 * secret the reader sends while the reply is open goes to {@code onReply} with the room and the original, in place of
 * {@code onSend} or {@code onSendSecret}, with the same stage: the reply bar stays while it runs, goes with the text
 * when it completes, and stays with the text when it fails. Files attached with the text go to {@code onSendFiles}
 * after the stage, without the reply; files sent alone go at once, and the reply stays open. When the original is
 * deleted, or the host takes the handler away, the reply goes and the text stays.
 *
 * <p><b>Reactions.</b> The {@linkplain ChatMessage#getReactions() reactions} people gave a message show as chips inside
 * its bubble, below the content at the start of a line of their own: a chip per {@link ChatReaction} at least one
 * person gave, always in the order heart, thumbs up, thumbs down, each with the reaction's icon in its colour and the
 * number of people, and the bubble at least as wide as its chips. The chip of the reader's reaction is drawn in the
 * accent colour. Its tooltip names the reaction and who gave it, <i>you</i> first, then the others in the map's order
 * by their display names, at most ten names in all, then <i>and 3 more</i>; a screen reader hears the name, the count
 * and the names, as in <i>Heart, 2: you and Anna</i>. The chips are not in the tab order. A deleted or unreadable
 * message shows no chips, nor does a group of files or any message of the personal conversation, whatever the map
 * holds. A change of the map shows at once.
 *
 * <p>The reader reacts once the host has set {@link #onReactProperty() onReact}, while the message offers it: a single
 * message's card, readable and not deleted, outside the personal conversation, while the reader may send into the
 * room. A click on another's chip gives the reader that reaction, in place of their own, and a click on the reader's
 * own chip takes it back; the tooltip says so under the names, <i>Click to add yours</i> or <i>Click to take yours
 * back</i>. The card's context menu and the menu of its text start with <i>Heart</i>, <i>Thumbs up</i> and <i>Thumbs
 * down</i>, after <i>Reply</i> while the message offers replying, the reader's current reaction checked, which
 * choosing again takes back, so the keyboard reaches every reaction through the menu key. While the pointer is on the
 * card, or the card has the keyboard focus, a small bar beside the bubble holds <i>Heart</i>, <i>Thumbs up</i> and
 * <i>Thumbs down</i>, after ↩ while the message offers replying, as icon buttons out of the tab order,
 * each named in its tooltip, the reader's current reaction marked, and a click on one reacts as on a chip. The bar
 * stands beside the bubble towards the middle of the list, on the reader's own card beyond the trash, so that the trash
 * stays next to the bubble; where there is no room beside the bubble, above the bubble's corner on the middle side, or
 * at its bottom corner while that place lies outside the list's view. It covers the rows around it rather than moving
 * them. The view hands the new reaction, or null, to {@code onReact} and writes no map: the host writes it. Without
 * the handler, or while the message does not offer it, the chips stay, a click on them does nothing, and the menus and
 * the bar hold no reactions; a bar without anything to hold does not show.
 *
 * <p><b>Important messages.</b> A message with an {@linkplain ChatMessage#importanceProperty() importance} shows a sign
 * at the bottom of its bubble, below the chips of its reactions, for everybody in the room: an exclamation sign and how
 * many of the people asked to read it did, <i>Important · Read by 2 of 4</i>; with one person asked <i>Important</i>,
 * then <i>Important · Read</i>, and with nobody left to ask <i>Important</i> alone. Its tooltip names them, <i>Read
 * by</i> and <i>Not yet</i>, each on a line, the reader first as <i>You</i>; a screen reader hears the sign's text and
 * the names at the sign and at the message's row. A group of files shows the sign for the whole group below its tiles,
 * while one of its messages is important. A deleted or unreadable message, a ring and the personal conversation show
 * none. A change shows at once.
 *
 * <p>The reader marks their own messages once the host has set {@link #onMarkImportantProperty() onMarkImportant}: a
 * message that is readable, not deleted and no ring, outside the personal conversation, while the reader may send into
 * the room. <i>Mark as important</i>, and for an important message <i>Remove important mark</i>, is the last button of
 * the bar beside the bubble and an entry of the context menus, after <i>Reply</i> and the reactions. A group of files
 * offers both in its context menu and in that of each of its tiles, and hands on its first message that is not deleted,
 * which stands for the group. The view hands the message and whether it is to be important to {@code onMarkImportant}
 * and changes nothing: the host sets the message's importance.
 *
 * <p>While the open room holds an important message the reader was asked to read and did not, a bar stands between the
 * messages and the input, above the reply bar, also where a notice takes the input's place, and not on the tab
 * <i>Files</i>. It shows one message, the oldest by its place in the conversation: its author, its time, its beginning
 * on one line, a file's name, how many files of a group are there as on the group's card, <i>2 of 3 files</i>, a
 * secret's label or <i>Secret</i>, never its value, and <i>1 of 3</i> while more wait. In a narrow view the beginning
 * gives way first, then the author to a few letters. A click on it, or Enter or Space while it has the focus, jumps to
 * the message as a click on a quote does. Once the host has set {@link #onImportantReadProperty() onImportantRead},
 * <i>Mark as read</i> beside it jumps too and hands the message to the handler, once for a double click: a press counts
 * once the bar has shown its message for half a second, so none reads a message that took the place a moment ago. While
 * the reader may not send, it is disabled and the jump still works. A screen reader hears the message with its first
 * line, and at <i>Mark as read</i> whose message it is. The bar changes only as the host sets the message's importance,
 * and then shows the next one. It knows the {@linkplain ChatRoom#getMessages() loaded messages} of the room and no
 * others: an important message further back shows once the host has loaded it.
 *
 * <p><b>Secrets.</b> A message whose {@linkplain ChatMessage#contentProperty() content} is a
 * {@link ChatContent.Secret}, such as a password, shows its label as plain text on one line, then <i>Show</i> and the
 * copy button, and under them exactly eight stars, whatever the value's length and lines. <i>Show</i> puts the value
 * in the stars' place, in a monospaced box that keeps its line breaks and indentation, scrolls beyond about 15 lines
 * and cannot be selected, and says <i>Hide</i>. The buttons keep their place on screen through a reveal, a hide and the
 * copy button's countdown, so that a second click lands on the button the first did. The value hides again after the
 * view's {@linkplain #secretShowTimeProperty() show time}, at a second click and when another room opens. A screen reader hears the label and that the secret is hidden, never the
 * value. The search finds a secret by its label, never by its value.
 *
 * <p>The secret's copy button and the context menu's <i>Copy secret</i> put the value on the clipboard as plain text,
 * with the marks that keep it out of the clipboard histories of Windows and KDE; macOS gets none. Until the clipboard
 * is cleared, the button shows a check mark and counts down, <i>Cleared in 25 s</i>. After the view's
 * {@linkplain #secretClipboardTimeProperty() clipboard time}, and when the window the value was copied in is hidden,
 * also after the view left it for another page in its place, the view clears the clipboard, only while it still holds
 * the value; a second copy starts the time anew. Nothing else of the view puts the value on the clipboard.
 *
 * <p>A host whose window locks calls {@link #concealSecrets()}: every revealed value hides at once, the value of a
 * secret being written masks again, and the clipboard is cleared while it holds a secret the view copied.
 *
 * <p><b>Deleting and copying.</b> Every card has a context menu, by a right click or, for the card with the keyboard
 * focus in the list, by the menu key or Shift+F10, with <i>Reply</i>, the reactions and <i>Mark as important</i> first
 * while the message offers them, then
 * <i>Copy text</i>, which copies the message's Markdown text, for
 * a secret <i>Copy secret</i> in its place, and <i>Delete</i> where the reader may delete. A right click on a card's
 * text opens the text's own menu, with its <i>Copy</i> for the selection, and the card's entries in place of <i>Copy
 * Markdown</i>. The reader deletes their own messages for everyone once the host has set {@link #onDeleteProperty()
 * onDelete}: on the reader's card of a message that is not deleted, a trash shows beside the bubble while the pointer
 * is on the card or the card has the keyboard focus, and the context menu has <i>Delete</i>. Both ask <i>Delete this
 * message for everyone?</i> with <i>Delete</i> and <i>Cancel</i>, <i>Cancel</i> the default, so that Enter never
 * deletes, and hand the host's message to {@code onDelete} once the reader confirms. Shift and a click on the trash
 * hands it to {@code onDelete} at once, without the question, for a reader who clears several messages; the trash's
 * tooltip names the Shift click, and the context menu's <i>Delete</i> always asks. The view deletes nothing by
 * itself: the host deletes the message in its backend and sets its deletion time, which turns the card into its
 * placeholder.
 *
 * <p><b>Where a room opens.</b> The view reads the room's {@linkplain ChatRoom#unreadCountProperty() unread count}
 * less what the host counts {@linkplain ChatRoom#unreadBesidesMessagesProperty() besides the messages}, such as an
 * invitation, as both were when the room became the {@linkplain ChatModel#openRoomProperty() open room}, before the
 * host marked it read. With <i>N</i> unread messages it draws the line <i>New messages</i> above the first of the last
 * <i>N</i> messages written by others, the reader's own and the deleted ones left out, as the host counts them, or
 * above the oldest loaded one of these when fewer are loaded; it waits for the room's messages when the room opens
 * without. A {@linkplain ChatFile#getGroup() group of files} counts as one of these messages where its card stands, as
 * the host counts it once, for its first file: the line stands above the group's card when the group is the oldest of
 * them.
 * The room opens with the line at the top of the list, or with the newest message at the bottom when the unread
 * messages fit below the line. The line stays, also when the host marks the room read and new messages arrive, until
 * another room opens; when the host replaces the message below it at its index in the room's
 * {@linkplain ChatRoom#getMessages() messages}, the line stands above the replacement. A room without unread messages
 * opens at its newest message, whole at the bottom of the list.
 *
 * <p><b>When the reader returns.</b> A host whose window was in the background, while the room stayed open and its
 * messages arrived unread, tells the model that the reader returns ({@link ChatModel#readerReturns()}), and the view
 * reads the room's unread count anew, as at the opening. With <i>N</i> unread messages the line <i>New messages</i>
 * moves above the first of the last <i>N</i> messages written by others, a group of files counted as one. When the
 * list showed its newest row, the view brings it to the line as at the opening: the line at the top, or the newest
 * message at the bottom when the new messages fit below the line. When the reader had scrolled up, the list stays where
 * it was, and the line waits above what arrived. A return without unread messages leaves the line and the list as they
 * were.
 *
 * <p><b>The place in the list.</b> The view keeps where the room opened, also as the list measures its cards and while
 * the view's size changes, until the reader scrolls, presses a key or a mouse button in the list. When the room's
 * messages change, it keeps the message the reader sees at the top of the list in place, so older messages the host
 * puts in front, whatever their heights, and new ones after it never move what the reader reads; while the reader
 * sees the newest message whole at the bottom, a new message shows whole at the bottom. So it does when a card grows
 * or shrinks in place, as when a message's content or note changes: the newest message stays whole at the bottom for a
 * reader who saw it there, and a card above the reader's view never moves what the reader reads.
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
 * reader sees their message arrive. Without {@code onSend} the input sends no text, and its send button is off but
 * for attached files (see <i>Files</i> below). The text area's context menu holds <i>Undo</i>, <i>Redo</i>,
 * <i>Cut</i>, <i>Copy</i>, <i>Paste</i>, <i>Delete</i> and <i>Select all</i>, as JavaFX's own does, in the view's
 * texts, and its <i>Paste</i> pastes as Ctrl+V does. The text belongs to the open room: every room keeps its draft,
 * with the switch, the attached files, a stage that runs and the line under the input, and another room opens with its
 * own; a stage's outcome goes to the room the text was sent in.
 *
 * <p><b>The emoji picker.</b> The smiley right of the paperclip, <i>Emoji</i>, opens a list of every emoji the view
 * draws above it: a search field on top, <i>Search emojis</i>, with the caret in it, and a row per emoji with its
 * drawing, its names in colons and its smileys, the first row marked. The rows show what typed turns into the emoji:
 * while {@link #convertSmileysProperty() convertSmileys} is false a row leaves out its smileys, and while
 * {@link #convertEmojiNamesProperty() convertEmojiNames} is false it shows the names without colons; a change shows
 * at once, also in the open list, which takes the width of its rows as they show. The emojis of the model's
 * {@linkplain ChatModel#getRecentEmojis() recently used} stand first, in its order, at most 8, a thin line under them,
 * then the others in the order of the library's list. The search keeps the emojis one of whose names, or one of whose
 * smileys, contains the field's trimmed text, case ignored, in that order, whatever the rows show; a name counts with
 * its colons, so that {@code :roc} finds <i>rocket</i>. After every change of the search the first hit is marked;
 * without a hit the list says <i>No emoji found</i>. Up and Down move the mark, Enter inserts the marked emoji, a
 * double click the clicked one, and a single click only marks; a screen reader hears the marked emoji's name, which
 * the search field tells while the caret stays in it. Inserting puts the emoji's own character into the text area in
 * place of the selection, or at the caret, the caret behind it, as typing would, so the draft, {@code onTyping} and
 * the send button follow; the list closes and the text area has the focus. The emoji then goes to the front of the
 * model's recently used, which the host stores. Escape, a click outside the list, the window moving and the window
 * losing the focus close it without inserting, and so does a second click on the smiley. The smiley is on in
 * <i>Text</i> and <i>Code</i>, off in <i>Secret</i> and with the rest of the input's row while the input is off. The
 * host leaves the picker out with {@link #emojiPickerProperty() emojiPicker}: the smiley then is not shown. With the
 * view's commands {@linkplain #registerCommands registered}, <i>Insert emoji</i> on Ctrl+Shift+E opens the list from
 * the keyboard and closes it again, and the smiley's tooltip names the key, <i>Emoji (Ctrl+Shift+E)</i>.
 *
 * <p>While the host sets {@link #onSendSecretProperty() onSendSecret}, the switch offers <i>Secret</i>: the input then
 * holds a field for the secret's label, one line, and a masked field of several lines for its value, one dot per
 * character, its line breaks kept, with an eye that shows the plain text for editing. The value never goes to the
 * clipboard: cut and copy do nothing, the field has no context menu, and undo and redo do nothing while it is masked.
 * Where <i>Code</i> shows the language, the tools row shows the switch <i>Trim spaces</i>, off for each new secret,
 * which takes the whitespace at the value's start and end away on sending. An empty value sends nothing. Enter sends
 * from either field, Shift+Enter makes a new line in the value. The stage goes as for a text; a sent secret leaves the
 * input on <i>Text</i>, and every room keeps its secret's draft, in memory only, masked again when the room opens.
 * Nothing attached goes out in the open beside a secret: files attached before stay in sight, their strip disabled,
 * and wait for the next send on <i>Text</i> or <i>Code</i>; pasting files or an image into the secret's value
 * attaches nothing, and the line under the input says <i>Files cannot be sent as a secret.</i>, while a text pastes
 * into it as before. The label, a field of one line, pastes plain text only, the paths of copied files too. Nor does
 * any other way attach in <i>Secret</i>: files dragged onto the view show the frame with that line and are refused,
 * and the paperclip, the entries of its menu and <i>Share a file</i> open no dialog and call none of the
 * {@linkplain #getFileSources() sources of files}; the view shows the tab <i>Chat</i>, where the line under the input
 * says why. The paperclip and its menu stay as they are.
 *
 * <p><b>The reader's typing.</b> While the host sets {@link #onTypingProperty() onTyping}, the view tells it when the
 * reader writes in the open room, for its backend to tell the others there:
 * <pre>{@code
 * view.setOnTyping((room, typing) -> backend.typing(room.getId(), typing));
 * }</pre>
 * It calls the handler with {@code true} when the reader's own change of the text, such as a key or a paste, makes it
 * not blank, in <i>Text</i>, <i>Code</i> and <i>Secret</i> alike, in <i>Secret</i> its label and value together, and
 * again every 3 seconds while the reader goes on writing; with {@code false} when the reader makes the text blank,
 * opens another room or none, for the room before, changes nothing for 5 seconds, or switches <i>Show me online</i>
 * off. A text of spaces only is blank, since it can never become a message. A send ends the typing without
 * {@code false}, since the message ends the others' hint. A draft the view puts back when its room opens counts once
 * the reader changes it, the input the view empties after a send counts not at all, and nor does attaching files;
 * nothing goes in a personal room or while <i>Show me online</i> is off. The view owns this timing, so that every
 * application on one backend behaves alike: the host passes the calls on and never makes one itself.
 *
 * <p><b>The connection.</b> While the model's {@linkplain ChatModel#connectionProperty() connection} is not
 * {@linkplain ChatConnection#isConnected() there}, a notice lies above the input, also while no room is open, with
 * the state's icon and text: <i>Connection lost. Next try at 14:32.</i> and the reason, <i>Not connected.</i>,
 * <i>This device waits for the admin's confirmation.</i> or <i>The messages stopped coming:</i> and the reason. The
 * input stays, keeps what the reader typed and attached and is disabled; once the connection is back it is enabled
 * again with the text and the files still there. A text sent before keeps its stage: the input waits for both.
 *
 * <p><b>Files.</b> A message with a {@linkplain ChatMessage#getFile() file} shows the file's card in its bubble: the
 * icon of the file's type, its name, and its size and type, with the message's text under it when it has one. The
 * reader attaches files with the paperclip beside the input, which chooses several files, by dragging files onto
 * the view, which shows a frame over the conversation that says what a drop does, names the files, and names the
 * folders a drop leaves out, or by pasting into the input's text area files a file manager copied, or an image, such
 * as a screenshot: Ctrl+V (Cmd+V on the Mac), Shift+Insert and the <i>Paste</i> of the text area's context menu attach
 * them, the folders among them left out and named in the line under the input, and paste a text as before. Files win
 * over text, since a file manager adds the paths of copied files as text, and text wins over an image, since an
 * office program adds a picture of copied text; Ctrl+Shift+V pastes what Ctrl+V passed over, the paths as text, or
 * the image beside a text. Without {@code onSendFiles} the clipboard counts as text only. None of these sends: the
 * files wait in a strip inside the input, above the text, under the head <i>3 files to send</i>, a tile per file as a
 * group's card shows it, each with an &times; that takes the file back, and the view shows the tab <i>Chat</i>, where
 * the reader sees them. An image, by its type or its ending, shows a thumbnail scaled from its file in place of the
 * type's icon, loaded in the background; a file that cannot be read as an image keeps the icon. More files than the
 * {@linkplain #groupTileLimitProperty() tile limit} show as a group's card does, the head and <i>Show all 22
 * files</i>, which unfolds the tiles in a scroll area of at most three rows. A file attached already is skipped.
 * <i>Remove all</i> in the strip's head and Escape in the text area take every attached file back and keep the text;
 * Escape without attached files goes on as before. The tiles are in the tab order, unlike a group's, and Delete or
 * Backspace takes back the file whose tile has the focus, the focus going to the next tile, else to the one before,
 * else to the text area. The attached files belong to the room's draft, as its text does, and so does whether their
 * strip is unfolded; it folds again once its files went or were taken back.
 *
 * <p>A pasted image becomes a PNG file in a temp folder the view creates on first use, named after the moment of the
 * paste in local time, <i>Image 2026-12-21 15.36.38.png</i> by the {@linkplain ChatTexts#pastedImageTextProperty()
 * text} of its name; a name that is taken gets a number, as a save into a folder does, <i>Image 2026-12-21 15.36.38
 * (2).png</i>. The view writes it in the background, so that a large screenshot does not hold up the reader's
 * typing, and attaches it once written, to the room it was pasted in. An image that cannot be written, as when the
 * temp folder is full, or that JavaFX could not decode, attaches nothing, and the line under that room's input says
 * <i>The image could not be pasted.</i> ({@linkplain ChatTexts#imageNotPastedTextProperty() its text}), without the
 * system's reason, which is in no language of the application's. Taken back before sending, its file is deleted
 * at once; sent, it stays, so that its upload, a late one or a retry too, finds it. The folder and every file in it go
 * when the program ends. The host gets a pasted image's path in {@code onSendFiles} and reads it as any other.
 *
 * <p>Enter or the paper plane sends the text first, through {@code onSend}, and once its stage completed the input
 * clears and hands the room and every attached file, in the order attached, to
 * {@link #onSendFilesProperty() onSendFiles} in one call, also when the reader opened another room meanwhile; with a
 * blank text the files go at once, and the paper plane is on while files wait. When the text's stage fails, the text
 * and the files stay. The host sends each file as a message of its own, two or more as a group (see <i>Groups of
 * files</i> below):
 * <pre>{@code
 * view.setOnSendFiles((room, paths) -> paths.forEach(path -> room.getUploads().add(backend.send(room, path))));
 * view.setOnCancel(file -> backend.cancel(file));
 * view.setOnRetry(file -> backend.sendAgain(file));
 * view.setOnDismiss(file -> model.getOpenRoom().getUploads().remove(file));
 * }</pre>
 * A host that offers further {@linkplain #getFileSources() sources of files}, such as the files its backend keeps
 * already, adds a {@link ChatFileSource} for each. The paperclip then opens a menu above it: <i>From this
 * computer...</i>, which chooses files of the computer to attach as the paperclip does without, then an entry per
 * source with the host's text, which hands the open room to the source's handler; the host opens its own dialog and
 * sends what the reader chose itself:
 * <pre>{@code
 * view.getFileSources().add(new ChatFileSource("From my files...", room -> ownFilesDialog.open(room)));
 * }</pre>
 * Every file the reader sends, an {@linkplain ChatRoom#getUploads() upload} of the room, shows as the reader's own
 * card in a row of the list, with the state of its {@linkplain ChatFile#transferProperty() transfer}: its place in the
 * host's queue, its progress with the size done, the speed and the time left, the next try while it waits for the
 * connection, or why it was not sent; with <i>Cancel</i> ({@link #onCancelProperty() onCancel}) while it waits or
 * moves, <i>Try again</i> ({@link #onRetryProperty() onRetry}) after a failure, and a close button
 * ({@link #onDismissProperty() onDismiss}) on a file that was not sent (see {@link ChatTransfer}). The upload stands
 * among the messages at the time the reader sent it, its file's {@linkplain ChatFile#getSharedAt() time shared}:
 * after the messages sent at or before that time and before the first message sent after it, so that it reads in
 * order with what was said around it, also while it goes out for an hour. Sending files brings the list back to its
 * newest row, where the cards of the new files stand, so that the reader sees them; what is written afterwards goes
 * below them, and the list follows it while the reader stays at the end. An upload older than the oldest loaded
 * message stands first: it does not wait for older messages, as a line does. Once a file is sent, the host takes its
 * upload out of the room and puts its message in, with the upload's {@link ChatFile} object as the message's file, not
 * a copy: while the view shows the room, that message stands where the upload stood, also when others wrote
 * meanwhile, so that the card of a file that took an hour does not jump to the end, and the list does not move as the
 * one card turns into the other. The view matches the object, never the name, and forgets these places when it shows
 * another room; afterwards the message stands at its own place among the messages. It also forgets the place of a file
 * that is neither an upload of the room nor the file of one of its messages, such as a closed upload, when the
 * messages change next, so that it holds on to no file the room let go: the host puts the message of a sent file in
 * right after it takes the upload out. An upload's card has no context menu. The view formats the sizes, speeds and
 * times itself. While the connection is not there, the paperclip and its menu are disabled, a drop is refused, the
 * strip of the attached files is disabled with the input and keeps them, and <i>Try again</i> is disabled;
 * <i>Cancel</i> and the close button stay.
 *
 * <p><b>Arriving files.</b> A file another device uploads into the open room, an
 * {@linkplain ChatRoom#getArrivingFiles() arriving file} of the room, shows as a card in a row of the list on its
 * {@linkplain ChatArrivingFile#getSender() sender's} side, the reader's when another device of the reader's own
 * uploads it: the sender's avatar and display name, the time the upload was announced, and in the bubble <i>Sends a
 * file of 3 MB</i> over the bar of the {@linkplain ChatArrivingFile#bytesArrivedProperty() bytes arrived} and <i>1.2 MB
 * of 3 MB arrived</i>. The card has no action and no context menu: the reader can neither cancel nor save a file
 * before its message is there. Like an upload, it stands among the messages at its time, the time its
 * {@linkplain ChatArrivingFile#getAnnouncedAt() upload was announced}, and what is written after it goes below it.
 * Lines, arriving files and uploads of the same time stand in this order, each in its list's order. The host takes the
 * file out of the room once the upload ended, which takes its card away.
 *
 * <p><b>Groups of files.</b> Files the reader sends together, which reach the host in one call of
 * {@code onSendFiles}, travel as a message each, and the host gives the {@link ChatFile} of each the same
 * {@link ChatFileGroup}, an id and the number of files, the uploads as the messages the other members receive:
 * <pre>{@code
 * view.setOnSendFiles((room, paths) -> {
 *     ChatFileGroup group = paths.size() < 2 ? null
 *             : new ChatFileGroup(UUID.randomUUID().toString(), paths.size());
 *     paths.forEach(path -> room.getUploads().add(backend.send(room, path, group)));
 * });
 * }</pre>
 * The view folds every message and upload of the room whose file has a group of one id into one card, in the row
 * where the group's earliest member would stand alone, on its sender's side, the reader's on the right; files of one
 * id with different counts take the earliest's count. A file without a group shows on a card of its own, also an
 * application's that sends no groups. The row keeps its place while the view shows the room, as a sent file does:
 * files that come later join it without moving it, and a group whose first upload turns into a message sent later
 * stays where it was sent; after the view showed another room it stands at its earliest member. A change inside a
 * group, a file that joins it or a bar that moves, never scrolls the list. The card's header holds the files icon, the
 * title, the counter and the overall bar. The title goes by the group's author, so that a group reads the same before
 * and after the view showed another room. For a group the reader sent, from this device or another, it says
 * <i>Sending 22 files</i> while one of its uploads waits or moves, with the counter of the files sent, its messages
 * and its uploads that are done, <i>3/22</i>; then <i>22 files sent</i>, or <i>20 of 22 files sent</i> when fewer
 * were sent, and under it, while uploads of the group that failed or were cancelled are still in the room and nothing
 * waits or moves, <i>2 not sent</i>. For a group of another member it says <i>3 of 22 files</i> while fewer of its
 * files are there, else <i>22 files</i>. The overall bar shows while files of the group move, uploads or saves: the
 * files done among those that move, wait or are done, the current file counting with the part it has done. Below the
 * header stands a tile per file, in a flow of tiles of one width that wraps in the bubble: the icon of the file's type,
 * as a file's card chooses it, its name shortened in the middle to 12 characters with its extension kept,
 * <i>Proj…-v3.pdf</i>, the full name in its tooltip, a small bar while the file moves, and a mark on the icon's corner
 * once the file is done (sent by the reader, or saved), failed, or cancelled. A group's card takes the keyboard focus
 * in the list like a message's card.
 *
 * <p>The reader acts on a whole group in its header, and on one file on its tile, through the handlers of single files,
 * called once per file. At the header's end stand, while the view has their handlers, <i>Cancel all</i> while a file of
 * the group waits or moves, which hands each such file to {@code onCancel}; <i>Retry the files not sent</i> while an
 * upload of the group failed or was cancelled, which hands each such upload to {@code onRetry} and is off while the
 * connection is not there; <i>Save all...</i> while a file of the group offers <i>Save</i>; and the close button while
 * every file of the group is an upload that was not sent, a deleted file counting as sent, which hands each upload to
 * {@code onDismiss}. <i>Save all...</i> saves every file of the group that offers <i>Save</i> into one folder: in a
 * room that saves into its folder into that folder without a question, else into a folder the reader chooses once in
 * the platform's folder dialog, which starts where the save dialog starts and becomes the room's folder as the folder
 * of a chosen path does; closing the dialog saves nothing. It hands each file to {@code onSave} with its name made free
 * in the folder, as in a room that saves into its folder, the names the same <i>Save all...</i> gave before it taken
 * too (<i>Photo (2).jpg</i>). The list's context menu at a group's card, from a right click or from the menu key and
 * Shift+F10 at the card with the keyboard focus, also while the list has scrolled it out of view, holds <i>Show all
 * files</i> for a folded summary, then <i>Save all...</i>, <i>Cancel all</i> and <i>Retry the files not sent</i> as the
 * header shows them, <i>Mark as important</i> or <i>Remove important mark</i> while the group offers it, and, while the
 * reader may delete a message of the group, <i>Delete all</i>: it asks once in the
 * chat's confirmation, <i>Delete these 3 files for everyone?</i>, also with Shift held, and on <i>Delete</i> hands each
 * of the reader's messages of the group that is not deleted to {@code onDelete}. The trash beside the bubble of such a
 * group does the same, <i>Delete all</i> its tooltip, and shows as a message's trash does, while the pointer is on the
 * card or the card has the keyboard focus; a Shift click on it asks too, as a whole group never goes without the
 * question. A tile offers what a file's card
 * offers for its file: <i>Cancel</i>, <i>Try again</i>, <i>Open</i>, <i>Show in folder</i>, <i>Save</i> and the close
 * button, each while it applies and the view has its handler, and <i>Try again</i> also for a cancelled upload, which
 * an upload's own card does not offer; the first of them as a button on the tile's corner while the pointer is on the
 * tile, all of them in the list's context menu at the tile, where the group's <i>Mark as important</i> or <i>Remove
 * important mark</i> follows while the group offers it, and the reader's own sent file also offers <i>Delete</i>, which
 * asks and deletes as a message's does. That file's tile also shows a trash on its top left corner while the
 * pointer is on it, which deletes as a message's trash does, Shift and a click at once. A file not sent, failed or cancelled, stays in the group in red with
 * <i>Try again</i> and its close button until the host takes it out of the room's uploads. The buttons of the card and
 * its tiles stay out of the tab order: the tab <i>Files</i> holds every file for the keyboard. A deleted member stays
 * in the group's place but shows no tile and counts for nothing in the header; a group whose members are all deleted,
 * no upload left, shows the placeholder of a deleted message, with the time of the last deletion.
 *
 * <p>A group of more files than the view's {@linkplain #groupTileLimitProperty() tile limit}, 6 by default, stays a
 * compact entry: its card shows its summary, the header, for the reader's group while one of its uploads waits or moves
 * the line of the current file, <i>Now: Plan.pdf (4.2 MB of 18 MB, 2.5 MB/s, 6 s left)</i>, with its transfer's state
 * as an upload's card states it, and the link <i>Show all 22 files</i>, but no tiles. The link unfolds the tiles in a
 * scroll area of at most three rows of tiles, and <i>Show fewer</i> folds them again. The view remembers which groups
 * the reader unfolded while it shows the room, also as the list reuses its rows, and forgets it with another room. A
 * group's card keeps one width, folded or unfolded: room for a row of five tiles while the list has it, and at least
 * 380 pixels wide while the row beside the avatar has those, where a text's bubble would be narrower.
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
 * SystemFiles files = new SystemFiles(getHostServices()::showDocument);
 * view.setOnOpenFile(file -> files.open(file.getSavedTo()));
 * view.setOnShowInFolder(file -> files.showInFolder(file.getSavedTo()));
 * }</pre>
 * The card shows the save's state as it shows an upload's, with <i>Cancel</i> while it waits or moves, and <i>Not
 * saved:</i> and the reason with <i>Try again</i> after a failure. Once the save is
 * {@linkplain ChatTransfer.Done done}, or the host has set the file's {@linkplain ChatFile#savedToProperty() savedTo},
 * it offers <i>Open</i> ({@link #onOpenFileProperty() onOpenFile}) and <i>Show in folder</i>
 * ({@link #onShowInFolderProperty() onShowInFolder}), and with {@code savedTo} it says <i>Saved to</i> and the
 * folder, the path in its tooltip. {@link org.karthu.fx.services.SystemFiles} opens the file with its program and shows
 * it selected in the file manager, where the host services would hand its path on as a web address; the view sets
 * no handler of its own, so an application that sets none offers neither action. The settings button at the header's
 * end, shown while the view has {@code onSave} or the room has member lines or room actions (see <i>Members</i>
 * below), opens a small dialog of the room's settings,
 * which holds the setting <i>Save files</i> while the view has {@code onSave}: <i>Ask each time</i> or <i>Into this
 * folder</i> with a folder field, enabled only for the folder. Its <i>OK</i> writes the room's save mode and, for the
 * folder, its save folder; the host stores both per device and sets them again at the start. Its <i>Cancel</i> leaves
 * the save setting as it was.
 *
 * <p><b>The search.</b> With the view's commands {@linkplain #registerCommands registered}, Ctrl+F opens a search above
 * the messages, and Escape or its close button closes it. It searches the loaded messages' texts as their cards show
 * them, without the Markdown's marks, so {@code report is} finds <code>**report** is</code>, a secret's label but never
 * its value, and the names of their files; a deleted message and one the device cannot read have nothing to find. It
 * matches as a Markdown view's search does: the search as one piece, case and accents ignored. The hits come newest
 * first, as a conversation is read from the bottom, and the counter says which one the reader is at, <i>3 of 12</i>:
 * Enter, or the up arrow, goes to the next older hit, Shift+Enter, or the down arrow, to the next newer one, both
 * wrapping around. The card of the hit marks it, in its text with the card's Markdown view's search, and comes into
 * view with the mark in the middle of the list, unless it is in view already; there it stays while older messages
 * arrive above it. A file of a group of files has its hits as its message, in the room's order: for a hit in its name
 * the group's card comes into view with the file's tile marked, a folded summary unfolded for it, which stays unfolded
 * when the search moves on or closes. The hits follow the room: a new message adds its hits, a deleted one takes its
 * own away. At the oldest loaded hit, and when the loaded messages hold none, while the room {@linkplain
 * ChatRoom#hasOlderProperty() has older messages}, the button <i>Search older messages</i>, and Enter, searches on: it
 * calls {@link #onLoadOlderProperty() onLoadOlder} page by page, as scrolling up does, until a page brings a hit, which
 * becomes the current one, or the room has nothing older, which the bar then says. <i>Stop</i> ends it at any time; a
 * page that fails to load ends it with <i>Could not load older messages</i>, and the button tries again. Another room
 * closes the search.
 *
 * <p><b>The tabs and the files.</b> The header holds the tabs <i>Chat</i>, the conversation and the input, and
 * <i>Files</i>, a table of the room's {@linkplain ChatRoom#getFiles() files}, which the host fills, complete and
 * independent of the loaded messages. The table shows each file's name with its type's icon, who shared it, when, its
 * size and its state or <i>Save</i>, as the file's card in the conversation does, through the same {@code onSave}, so
 * a file saved in one place shows as saved in the other. It follows the list and each file's transfer, sorts by every
 * column, newest first at the start, and the search field above it narrows it by the files' names. <i>Share a file</i>
 * chooses files and attaches them as the paperclip does, showing the tab <i>Chat</i> with the strip, from where they
 * go to {@link #onSendFilesProperty() onSendFiles} when the reader sends. While the model
 * knows the reader's {@linkplain ChatModel#storageUsedProperty() storage use} and
 * {@linkplain ChatModel#storageLimitProperty() limit}, a line under the table says <i>9.8 GB of 50 GB used</i>. Every
 * room opens on <i>Chat</i> with the files' search empty; the input keeps its text while <i>Files</i> hides it.
 *
 * <p><b>Lines.</b> A room's {@linkplain ChatRoom#getLines() lines} are what happened in it besides the messages, such
 * as who joined or who renamed it, in the host's words: each shows between the messages by its time, centred, with
 * its text and its time, without an avatar or an author, and with its {@linkplain ChatLine#noteProperty() note}, such
 * as the reason behind it, as its tooltip. A line has no context menu, the search finds nothing in it, and it is never
 * unread by itself:
 * <pre>{@code
 * room.getLines().add(new ChatLine(event.time(), "Anna invited Ben"));
 * }</pre>
 *
 * <p><b>Ringing.</b> The reader rings a conversation to call its people to it. While the host has set
 * {@link #onRingProperty() onRing}, the header of every open room has a bell before the gear, out of the tab order like
 * the gear, read as <i>Ring</i>; it is enabled while the view may send into the room, and a click, or the command
 * <i>Ring</i>, hands the room to {@code onRing}. The bell waits while the stage the host returned runs; a stage that
 * fails leaves it as it was. The host puts the ring into the room's messages as a message whose content is a
 * {@link ChatContent.Ring}, and sets the room's {@linkplain ChatRoom#outgoingRingProperty() outgoing ring} to it while
 * it runs: the bell then shows a crossed bell and reads <i>End ring</i>, which hands the room to
 * {@link #onEndRingProperty() onEndRing}. Once the host sets the outgoing ring back to null, the bell of a room the
 * reader rang in this view stays disabled for 30 seconds by the model's clock; a ring the reader rang on another device
 * holds no bell. The view takes the outgoing ring the host sets within 30 seconds after the stage succeeded for the
 * ring of its bell, and once that time passed without one, a later ring for one from another device. A ring shows in the history as a narrow line in the middle, a bell, <i>Anna rang</i> or <i>You
 * rang</i>, its time and the answers the host puts into the message's
 * {@linkplain ChatMessage#getRingAnswers() ring answers}, <i>Ben is coming</i>, <i>Carl: not now</i>, in the map's
 * order. Its context menu offers <i>Delete</i> alone, while the reader may delete it; it takes no reply and no
 * reaction, and the search passes over it. A deleted ring shows as a deleted message:
 * <pre>{@code
 * view.setOnRing(room -> backend.ring(room.getId()));
 * view.setOnEndRing(room -> backend.endRing(room.getId()));
 * // when the backend took the ring
 * ChatMessage ring = new ChatMessage(event.number(), me, event.time(), new ChatContent.Ring());
 * room.getMessages().add(ring);
 * room.setOutgoingRing(ring);
 * // when Ben answers
 * ring.getRingAnswers().put(ben, ChatRingAnswer.COMING);
 * }</pre>
 *
 * <p><b>Being rung.</b> What rings for the reader, someone else's ring or the reader's own from another device, the
 * host puts into the model's {@linkplain ChatModel#getRingings() ringings}, and a {@link ChatRingBar} made for the
 * view, which the host places above its window, shows a row for each, with <i>Go to chat</i> and <i>Not now</i>,
 * <i>Stop</i> for the reader's own, and <i>Go to chat</i> and a close button for a missed one. The view hands every
 * answer to {@link #onRingAnswerProperty() onRingAnswer}: <i>Go to chat</i> opens the room and hands on
 * {@link ChatRingAnswer#COMING}, <i>Not now</i> {@link ChatRingAnswer#NOT_NOW}, <i>Stop</i>
 * {@link ChatRingAnswer#STOPPED}. Opening a room in any other way, from the {@link ChatList} or by the host, answers
 * each of its incoming ringings with {@code COMING} and each of the reader's own with {@code STOPPED}, as the reader
 * comes to it; a ringing of the room that was open when it came stays until the reader answers it in the bar or opens
 * the room again. For a missed ringing, <i>Go to chat</i>, opening its room and the close button hand on null, which
 * drops it. The view changes no list: the host takes a ringing out once it is answered or dropped:
 * <pre>{@code
 * view.setOnRingAnswer((ringing, answer) -> {
 *     model.getRingings().remove(ringing);
 *     if (answer != null) {
 *         backend.answer(ringing.getRing(), answer.getId());
 *     }
 * });
 * }</pre>
 *
 * <p><b>The room's notice.</b> While the open room has a {@linkplain ChatRoom#noticeProperty() notice}, it takes the
 * input's place: the host's text, centred, over a button per {@linkplain ChatAction action} the host offers, such as
 * an invitation's <i>Accept</i> and <i>Decline</i>, or only a text, such as why the reader no longer writes there.
 * Meanwhile the reader sends nothing into the room: the input with its paperclip is gone, a drop of files is refused
 * and <i>Share a file</i> is disabled, Enter sends nothing, and files or an image pasted into the input, should it
 * keep the focus, are not attached, its line saying <i>Nothing can be sent to this room.</i>; the reader still reads,
 * saves and deletes. The buttons are disabled while the connection is not there, and all of them while the stage an
 * action returned runs. The host sets the notice to null to give the input back, with the room's draft, the files
 * attached before the notice among it:
 * <pre>{@code
 * room.setNotice(new ChatNotice("Anna invites you to this room.", List.of(
 *         new ChatAction.Run("Accept", () -> backend.accept(room)),
 *         new ChatAction.Run("Decline", () -> backend.decline(room)))));
 * }</pre>
 *
 * <p><b>Members.</b> While the open room has {@linkplain ChatRoom#getMemberLines() member lines} or
 * {@linkplain ChatRoom#getRoomActions() room actions}, the settings button shows also without {@code onSave}, and the
 * dialog of the room's settings holds them after the save setting, while the view saves files: under the heading
 * <i>Members</i> a row per member line, the person's name, the host's state, such as <i>Invited until 17 Dec</i>, and
 * a button per action the host offers for the person; under the heading <i>Room</i> a button per room action. Each
 * button calls the host, after the reader confirmed, gave a name or chose persons for an action that asks
 * ({@link ChatAction}), and is disabled while the connection is not there, and every action button of the dialog
 * while the stage an action returned runs. These actions apply at once: the dialog's <i>Cancel</i> only leaves the
 * save setting as it was, and without the save setting the dialog has one button, <i>Close</i>. The dialog follows
 * the room's lists while it is open, and closes when the room is no longer the open room, when it leaves the model's
 * rooms, and when the dialog has nothing left to show, as after the host took the lines and actions of a room the
 * reader left:
 * <pre>{@code
 * room.getMemberLines().setAll(
 *         new ChatMemberLine(lena, "Creator", List.of()),
 *         new ChatMemberLine(ben, "Invited until 17 Dec", List.of(
 *                 new ChatAction.Run("Withdraw", () -> backend.withdraw(room, ben)))));
 * room.getRoomActions().setAll(
 *         new ChatAction.AskPersons("Invite", contacts, persons -> backend.invite(room, persons)),
 *         new ChatAction.Confirm("Leave room", "Leave Family?", true, () -> backend.leave(room)));
 * }</pre>
 *
 * <p><b>Who is typing.</b> The host fills a room's {@linkplain ChatRoom#getTyping() list of the people typing} from its
 * backend, and the view shows the open room's. In a {@link ChatRoomKind#GROUP group} and in a
 * {@link ChatRoomKind#DIRECT direct conversation} alike a bubble stands at the end of the conversation, between the
 * last message and the input, where the reader looks while writing, laid out like an arriving message: the avatars of
 * the first three writers in their colours, three dots that pulse while it shows, and <i>Anna is typing</i>, <i>Anna
 * and Ben are typing</i>, <i>Anna, Ben and Carl are typing</i> or, from four writers on, <i>Several people are
 * typing</i>, where the avatars show who, by the model's {@linkplain ChatTexts#typingOneTextProperty() texts}. The
 * header stays as it is. In the personal conversation nothing shows, whatever its list holds, and the reader never
 * shows, should the host put the reader in; a person the host put in twice shows once. The hint comes when the list
 * has a writer besides the reader and goes when it has none: a host that takes a writer out in the same step in which
 * it adds the writer's message has the message take the hint's place without a gap. The input does not move; while
 * the reader sees the newest message whole at the bottom it stays there, and a reader further up keeps the place. The
 * accessible text of the bubble is what it says; the view announces nothing.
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
 *       conversation, its presence dot), {@code chat-header-names} with {@code chat-title}, {@code chat-subtitle}
 *       (online or offline, or <i>Only you</i>) and {@code chat-members}
 *       (a group's members, whose graphic {@code chat-member-line} holds a {@code chat-member} per name, a label with
 *       its presence dot as graphic, and {@code chat-more-members}), the tabs {@code chat-tabs}, the bell
 *       {@code chat-ring-button}, an {@code icon-button}, {@code :ringing} while the reader's ring runs in the room,
 *       whose graphic {@code chat-ring-graphic} holds the icon {@code chat-ring-icon} and the stroke
 *       {@code chat-ring-cross} across it while it is {@code :ringing}, and the settings button
 *       {@code chat-settings-button}, an {@code icon-button} with the icon {@code chat-settings-icon};</li>
 *   <li>{@code chat-tab} a tab, a toggle button, {@code :selected} while it is shown, also {@code chat-tab-chat} or
 *       {@code chat-tab-files};</li>
 *   <li>{@code chat-presence} a presence dot, {@code :online} while its person is online;</li>
 *   <li>{@code chat-messages} the list, {@code chat-message-cell} a row of it, a message's, a ring's, a line's, an
 *       arriving file's, an upload's or a group's of files, never {@code :selected};
 *       {@code chat-message-menu} the context menu of the cards and of a group's tiles, which is the list's;</li>
 *   <li>{@code chat-older} the row above the list's first row and in an empty list, {@code :loading},
 *       {@code :failed} or {@code :start} by what it says, holding the label {@code chat-older-text} and, while it is
 *       {@code :failed}, the button {@code chat-older-retry};</li>
 *   <li>{@code chat-line} a line of the room's history between the messages, holding the labels
 *       {@code chat-line-text} and {@code chat-line-time};</li>
 *   <li>{@code chat-ring-line} a ring's line between the messages, holding the bell {@code chat-ring-line-icon}, the
 *       labels {@code chat-ring-line-text} and {@code chat-ring-line-time}, and {@code chat-ring-line-answers}, the
 *       answers, while there is one to show;</li>
 *   <li>{@code chat-unread-line} the line <i>New messages</i> above the first unread message, holding the label
 *       {@code chat-unread-text} between two {@code chat-unread-rule}s;</li>
 *   <li>{@code chat-search} the search's bar above the list, holding the search field {@code chat-search-field}, a
 *       {@link org.karthu.fx.form.SearchInput} whose counter {@code chat-search-count} (also {@code form-search-count},
 *       {@code :no-match} without hits) and arrows {@code chat-search-older-match} and {@code chat-search-newer-match}
 *       are its own controls, the label {@code chat-search-status}, the buttons {@code chat-search-older} and
 *       {@code chat-search-stop}, and the close button {@code chat-search-close}, an {@code icon-button}; a file's
 *       {@code chat-file-name}, or in a group's card a file's tile {@code chat-file-tile}, is
 *       {@code :search-current} while it holds the current hit;</li>
 *   <li>{@code chat-card} a message's card, {@code :own} for the reader's own; in it {@code chat-card-header} the
 *       line of {@code chat-name}, {@code chat-time}, the note's icon {@code chat-note-icon} and
 *       {@code chat-not-verified} (with the icon {@code chat-not-verified-icon}), {@code chat-bubble},
 *       {@code :placeholder} while it shows a placeholder, holding the Markdown view {@code chat-text} or the label
 *       {@code chat-placeholder} with the icon {@code chat-placeholder-icon}, and {@code chat-delete-button} the
 *       trash beside the bubble, an {@code icon-button}, also beside a group's;</li>
 *   <li>{@code chat-quote} the quote of the message a reply answers, at the top of its bubble, holding the stripe
 *       {@code chat-quote-stripe}, also {@code chat-quote-stripe-1} to {@code chat-quote-stripe-8} for the original
 *       author's colour, which a chosen colour sets in its inline style, the author's name {@code chat-quote-name} and
 *       the label {@code chat-quote-text}, whose emojis are {@code markdown-emoji} as in a Markdown view, with the
 *       icon {@code chat-quote-icon} of a secret, a file or an unreadable original; after a click on it, the original's
 *       {@code chat-bubble} is {@code :flash} for a moment;</li>
 *   <li>{@code chat-reactions} the row of a message's reactions in its bubble below the content, holding a chip
 *       {@code chat-reaction} per reaction given, {@code :mine} for the reader's own, {@code :offered} while a click
 *       on it reacts, with the icon
 *       {@code chat-reaction-icon}, also {@code chat-reaction-heart}, {@code chat-reaction-thumbs-up} or
 *       {@code chat-reaction-thumbs-down}, and the count {@code chat-reaction-count};</li>
 *   <li>{@code chat-important} the sign of an important message, or group of files, at the bottom of its bubble, with
 *       its icon {@code chat-important-icon};</li>
 *   <li>{@code chat-message-bar} the bar beside a message's bubble, holding a button {@code chat-message-bar-button},
 *       an {@code icon-button}, per action the message offers, ↩ with its icon {@code chat-message-bar-reply-icon}, a
 *       reaction's with its icon {@code chat-reaction-icon} and the reaction's class as on the chips, the mark's with
 *       its icon {@code chat-message-bar-important-icon}, {@code :mine} for the reader's current reaction and for the
 *       mark of an important message;</li>
 *   <li>{@code chat-secret} a secret in its bubble, under its label in {@code chat-text}, holding the row
 *       {@code chat-secret-actions} of the button {@code chat-secret-show} and the copy button {@code chat-secret-copy},
 *       an {@code icon-button} in its place {@code chat-secret-copy-place}, and under the row the stars
 *       {@code chat-secret-stars} or, while it is revealed, the box {@code chat-secret-value} with the value's label
 *       {@code chat-secret-text};</li>
 *   <li>{@code chat-file} a file's card in a bubble, {@code :waiting} while its file waits for the connection,
 *       {@code :not-sent} for an upload that was not sent, {@code :not-saved} for a file whose save failed, holding
 *       the icon {@code chat-file-icon}, {@code chat-file-lines} with the label {@code chat-file-name}, the progress
 *       bar {@code chat-file-progress} and the label {@code chat-file-info}, and {@code chat-file-actions} with the
 *       buttons {@code chat-file-cancel}, {@code chat-file-retry}, {@code chat-file-open}, {@code chat-file-show} and
 *       {@code chat-file-save}, each an {@code icon-button} that is a {@code chat-file-icon-action}
 *       ({@link ChatFileAction}), and the close button {@code chat-file-dismiss}, an {@code icon-button};</li>
 *   <li>{@code chat-files} the tab <i>Files</i>, holding {@code chat-files-toolbar} with the search field
 *       {@code chat-files-search}, a {@link org.karthu.fx.form.SearchInput}, and the {@code icon-button}
 *       {@code chat-files-share} with the icon {@code chat-files-share-icon}, the table {@code chat-files-table}, whose
 *       columns, their headers and cells are {@code chat-files-name}, {@code chat-files-sender}, {@code chat-files-date},
 *       {@code chat-files-size} and {@code chat-files-state}, its placeholder {@code chat-files-placeholder}, and the
 *       label {@code chat-storage}; a name cell holds {@code chat-files-name-box} with the icon
 *       {@code chat-files-icon} and the name on one line, which ends in the ellipsis {@code chat-files-name-ellipsis}, a
 *       {@code search-highlight} of its own, where the column is narrower than the name, a state
 *       cell a {@code chat-file} that is also {@code chat-file-row}, without icon and name;</li>
 *   <li>{@code chat-upload} an upload's card in its row of the list among the messages at its time, a
 *       {@code chat-card} that is always {@code :own} and {@code :not-sent} while its file was not sent;</li>
 *   <li>{@code chat-arriving} an arriving file's card in its row of the list among the messages at its time, a
 *       {@code chat-card}, {@code :own} while its sender is the reader, holding in its bubble
 *       {@code chat-arriving-file} with the icon {@code chat-arriving-icon} and {@code chat-arriving-lines} with the
 *       label {@code chat-arriving-text}, the progress bar {@code chat-arriving-bar} and the label
 *       {@code chat-arriving-info};</li>
 *   <li>{@code chat-file-group} a group's card of files sent together in its row of the list where the group's
 *       earliest file stands, a {@code chat-card}, {@code :own} while its sender is the reader, holding in its bubble,
 *       or in its place the placeholder {@code chat-placeholder} in a bubble that is {@code :placeholder} once every
 *       member is deleted, {@code chat-file-group-content} with the header {@code chat-file-group-header}, of the icon
 *       {@code chat-file-group-icon}, {@code chat-file-group-lines} with the line {@code chat-file-group-title-line}
 *       of the label {@code chat-file-group-title} and the label {@code chat-file-group-counter}, under it the
 *       progress bar {@code chat-file-group-progress} and the label of the files not sent
 *       {@code chat-file-group-not-sent}, and the actions {@code chat-file-group-actions} with the buttons
 *       {@code chat-file-group-cancel}, {@code chat-file-group-retry}, {@code chat-file-group-save} and the close
 *       button {@code chat-file-group-dismiss}, each an {@code icon-button} that is a {@code chat-file-group-action},
 *       and below the header the tiles {@code chat-file-group-tiles}, a flow pane; above the tile limit, below the
 *       header, the label of the current file {@code chat-file-group-current}, the tiles once unfolded in the scroll
 *       pane {@code chat-file-group-scroll}, and the hyperlink {@code chat-file-group-toggle} that unfolds and folds
 *       them;</li>
 *   <li>{@code chat-file-tile} a file's tile in a group's card, {@code :done}, {@code :failed} or {@code :cancelled} by
 *       its file's state and {@code :search-current} while its file's name holds the search's current hit, holding
 *       {@code chat-file-tile-icon-box} with the icon {@code chat-file-tile-icon} and the mark
 *       {@code chat-file-tile-mark} on its corner, the label {@code chat-file-tile-name}, the progress bar
 *       {@code chat-file-tile-progress}, and on its top right corner {@code chat-file-tile-actions} with the buttons of
 *       a file's card, {@code chat-file-cancel}, {@code chat-file-retry}, {@code chat-file-open},
 *       {@code chat-file-show}, {@code chat-file-save} and {@code chat-file-dismiss}, of which the first that applies
 *       shows while the pointer is on the tile, and on its top left corner the trash {@code chat-file-tile-delete}, an
 *       {@code icon-button}, while the pointer is on a tile of the reader's sent file;</li>
 *   <li>{@code chat-drop-frame} the frame over the conversation while files are dragged onto it, holding
 *       {@code chat-drop-content} with the icon {@code chat-drop-icon} and the labels {@code chat-drop-title},
 *       {@code chat-drop-names} and {@code chat-drop-folders};</li>
 *   <li>{@code chat-settings} the dialog of a room's settings, with the classes of a
 *       {@link org.karthu.fx.dialog.CustomDialog}, holding the label {@code chat-settings-label}, the radio buttons
 *       {@code chat-settings-ask} and {@code chat-settings-folder}, the folder field {@code chat-settings-path}, a
 *       {@link org.karthu.fx.form.PathInput}, the members {@code chat-settings-members} with the heading
 *       {@code chat-settings-members-label} and the rows {@code chat-settings-member-list}, each a
 *       {@code chat-settings-member} of the labels {@code chat-settings-member-name} and
 *       {@code chat-settings-member-state} and the buttons {@code chat-settings-member-action}, the room's actions
 *       {@code chat-settings-room} with the heading {@code chat-settings-room-label} and the buttons
 *       {@code chat-settings-room-actions}, each a {@code chat-settings-room-action}, and the buttons
 *       {@code chat-settings-cancel} and {@code chat-settings-ok} with the save setting, else
 *       {@code chat-settings-close};</li>
 *   <li>{@code chat-persons-dialog} the dialog of an action that asks for persons, also {@code chat-ask-persons}, with
 *       the classes of a {@link org.karthu.fx.dialog.CustomDialog}, holding the label {@code chat-persons-label}, the
 *       persons {@code chat-persons-list} in {@code chat-persons-scroll}, each a check box {@code chat-persons-choice},
 *       and the buttons {@code chat-persons-cancel} and {@code chat-persons-ok}; the dialogs of the other actions that
 *       ask are {@link org.karthu.fx.dialog.CustomDialog}s, the confirming button of a destructive
 *       {@link ChatAction.Confirm} also {@code danger-button};</li>
 *   <li>{@code chat-avatar} an avatar, with {@code chat-avatar-1} to {@code chat-avatar-8} for a person's automatic
 *       colour, {@code chat-avatar-chosen} for a colour the person chose, which fills the circle through its inline
 *       style, with {@code :light} while that colour is light, or {@code chat-avatar-group} for a group, holding
 *       {@code chat-avatar-circle}, {@code chat-initials} and {@code chat-avatar-icon}, the group symbol;</li>
 *   <li>{@code chat-typing} the bubble of who is typing in a group or a direct conversation, below the list, holding
 *       {@code chat-typing-avatars} with the avatars of the first three writers, each a {@code chat-avatar} that is
 *       also {@code chat-typing-avatar}, the bubble {@code chat-typing-bubble} of the dots {@code chat-typing-dots},
 *       each a {@code chat-typing-dot}, and the label {@code chat-typing-text};</li>
 *   <li>{@code chat-notice} the notice of the connection, a label with the icon {@code chat-notice-icon};</li>
 *   <li>{@code chat-important-bar} the bar of the important message the reader has to read, holding the exclamation
 *       sign {@code chat-important-bar-icon}, the message {@code chat-important-bar-message}, which jumps, of the
 *       labels {@code chat-important-bar-author}, {@code chat-important-bar-time} and {@code chat-important-bar-text},
 *       its emojis {@code markdown-emoji}, with the icon {@code chat-important-bar-text-icon} of a secret or a file,
 *       the label {@code chat-important-bar-count} and the button {@code chat-important-bar-read}, <i>Mark as
 *       read</i>;</li>
 *   <li>{@code chat-reply-bar} the bar above the input while a reply is open, holding the icon
 *       {@code chat-reply-bar-icon}, the label {@code chat-reply-bar-title}, <i>Reply to Anna</i>, the label
 *       {@code chat-reply-bar-text} of the original's first line, its emojis {@code markdown-emoji}, with the icon
 *       {@code chat-reply-bar-text-icon} of a secret or a file, and &times; {@code chat-reply-bar-cancel}, an
 *       {@code icon-button};</li>
 *   <li>{@code chat-room-notice} the open room's notice in the input's place, holding the label
 *       {@code chat-room-notice-text} and the row {@code chat-room-notice-actions} of the buttons, each a
 *       {@code chat-room-notice-action};</li>
 *   <li>{@code chat-input} the input, {@code :code} while its switch is on <i>Code</i>, {@code :secret} while it is on
 *       <i>Secret</i>, holding the strip of the attached files {@code chat-attachments}, the text area
 *       {@code chat-input-text}, or the secret's fields {@code chat-secret-input} with the label
 *       {@code chat-secret-label} and the row {@code chat-secret-value-row} of the masked value
 *       {@code chat-secret-field} and the eye {@code chat-secret-eye}, the line {@code chat-input-status}
 *       (<i>Sending ...</i>, {@code :failed} why a text was not sent, or what a paste left out or why it attached
 *       nothing) and the row {@code chat-input-tools} of the switch {@code chat-mode}, {@code :with-secret} while it
 *       offers <i>Secret</i>, with the toggle buttons {@code chat-mode-text}, {@code chat-mode-code} and
 *       {@code chat-mode-secret}, the choice of the language {@code chat-language}, the trim switch
 *       {@code chat-secret-trim}, the hint {@code chat-input-hint}, the paperclip {@code chat-attach}, an
 *       {@code icon-button} with the icon {@code chat-attach-icon}, the smiley {@code chat-emoji}, an
 *       {@code icon-button} with the icon {@code chat-emoji-icon}, and the send button {@code chat-send}, an
 *       {@code icon-button} with the icon {@code chat-send-icon};</li>
 *   <li>{@code chat-emoji-picker} the list of the emojis above the smiley, a popup that is also
 *       {@code combo-box-popup}, so it takes the theme's look of a combo box's list, holding the pane
 *       {@code chat-emoji-picker-pane} of the search field {@code chat-emoji-search} over the list
 *       {@code chat-emoji-list}, whose rows {@code chat-emoji-row} each hold the emoji's drawing
 *       {@code markdown-emoji}, the label {@code chat-emoji-names} and, while {@code convertSmileys} is true, the
 *       label {@code chat-emoji-smileys}, the last of the recently used on top {@code :last-recent} while other rows
 *       follow, and which shows the label {@code chat-emoji-none-found} while the search finds nothing;</li>
 *   <li>{@code chat-attachments} the strip of the files attached to the input, above its text, shown while a file is
 *       attached, {@code :disabled} while the input is and on <i>Secret</i>, holding the head
 *       {@code chat-attachments-head} of the icon {@code chat-attachments-icon}, the label
 *       {@code chat-attachments-title} and the link <i>Remove all</i> {@code chat-attachments-remove-all}, a
 *       {@code Hyperlink}, and the tiles {@code chat-attachments-tiles}, a flow pane, each a {@code chat-file-tile},
 *       {@code :focused} while it has the keyboard focus, with the {@code chat-file-tile-icon-box},
 *       {@code chat-file-tile-icon} and {@code chat-file-tile-name} of a group's tile, an image's thumbnail
 *       {@code chat-file-tile-thumbnail}, an {@code ImageView} in the icon's place once loaded, and on its top right
 *       corner the &times; {@code chat-file-tile-remove}, an {@code icon-button}; above the tile limit the link
 *       {@code chat-attachments-toggle}, <i>Show all 22 files</i> or <i>Show fewer</i>, a {@code Hyperlink}, under the
 *       tiles in the scroll area {@code chat-attachments-scroll} while unfolded;</li>
 *   <li>{@code chat-input-menu} the context menu of the input's text area, a {@code ContextMenu} of the entries
 *       {@code chat-input-undo}, {@code chat-input-redo}, {@code chat-input-cut}, {@code chat-input-copy},
 *       {@code chat-input-paste}, {@code chat-input-delete} and {@code chat-input-select-all};</li>
 *   <li>{@code chat-attach-menu} the paperclip's menu while the view has further sources of files, a
 *       {@code ContextMenu} of the entry {@code chat-attach-computer}, <i>From this computer...</i>, and the
 *       sources' entries, each a {@code chat-attach-source}.</li>
 * </ul>
 * The avatars' colours are the theme's tokens {@code -fx-chat-avatar-1-color} to {@code -fx-chat-avatar-8-color} and
 * {@code -fx-chat-avatar-text-color} for the initials; on a chosen colour the initials are
 * {@code -fx-chat-avatar-on-light-text-color}, a near-black, while it is light, and
 * {@code -fx-chat-avatar-on-dark-text-color}, white, while it is dark; the avatar colours also fill a quote's stripe.
 * The reactions' icons are {@code -fx-chat-reaction-heart-color} and {@code -fx-chat-reaction-thumbs-color}, and the
 * text of a reply's quote and of the reply bar above the input is {@code -fx-chat-quote-text-color}.
 *
 * @since 1.1.0-RC3
 */
public class ChatView extends StackPane {

    /**
     * The languages a {@link org.karthu.fx.markdown.MarkdownView} colours, by the names a reader knows them by, Java
     * first: the input's choice of languages until the host changes it.
     */
    private static final List<String> CODE_LANGUAGES =
            List.of("Java", "Pascal", "JSON", "YAML", "SQL", "XML", "HTML", "Bash", "PowerShell", "Markdown");

    /** Up to how many files a group shows a tile per file unless the host sets another number. */
    private static final int GROUP_TILE_LIMIT = 6;
    /** How long <i>Show</i> keeps a secret revealed unless the host sets another time. */
    private static final Duration SECRET_SHOW_TIME = Duration.ofSeconds(10);
    /** After how long a copied secret leaves the clipboard unless the host sets another time. */
    private static final Duration SECRET_CLIPBOARD_TIME = Duration.ofSeconds(30);

    private final ChatModel model;

    // --- The host's handlers and choices -----------------------------------------------------------------------------

    private final ObjectProperty<Consumer<String>> onOpenLink = new SimpleObjectProperty<>(this, "onOpenLink");
    private final ObjectProperty<Function<ChatRoom, CompletionStage<?>>> onLoadOlder =
            new SimpleObjectProperty<>(this, "onLoadOlder");
    private final ObjectProperty<Consumer<ChatMessage>> onDelete = new SimpleObjectProperty<>(this, "onDelete");
    private final ObjectProperty<BiConsumer<ChatMessage, ChatReaction>> onReact =
            new SimpleObjectProperty<>(this, "onReact");
    private final ObjectProperty<Function<ChatReply, CompletionStage<?>>> onReply =
            new SimpleObjectProperty<>(this, "onReply");
    private final ObjectProperty<BiConsumer<ChatMessage, Boolean>> onMarkImportant =
            new SimpleObjectProperty<>(this, "onMarkImportant");
    private final ObjectProperty<Consumer<ChatMessage>> onImportantRead =
            new SimpleObjectProperty<>(this, "onImportantRead");
    private final ObjectProperty<Function<ChatRoom, CompletionStage<?>>> onRing =
            new SimpleObjectProperty<>(this, "onRing");
    private final ObjectProperty<Consumer<ChatRoom>> onEndRing = new SimpleObjectProperty<>(this, "onEndRing");
    private final ObjectProperty<BiConsumer<ChatRinging, ChatRingAnswer>> onRingAnswer =
            new SimpleObjectProperty<>(this, "onRingAnswer");
    private final ObjectProperty<BiFunction<ChatRoom, String, CompletionStage<?>>> onSend =
            new SimpleObjectProperty<>(this, "onSend");
    private final ObjectProperty<BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>>> onSendSecret =
            new SimpleObjectProperty<>(this, "onSendSecret");
    private final ObjectProperty<BiConsumer<ChatRoom, Boolean>> onTyping = new SimpleObjectProperty<>(this, "onTyping");
    private final ObjectProperty<BiConsumer<ChatRoom, List<Path>>> onSendFiles =
            new SimpleObjectProperty<>(this, "onSendFiles");
    private final ObservableList<ChatFileSource> fileSources = new NonNullList<>("file sources");
    private final ObjectProperty<Consumer<ChatFile>> onCancel = new SimpleObjectProperty<>(this, "onCancel");
    private final ObjectProperty<Consumer<ChatFile>> onRetry = new SimpleObjectProperty<>(this, "onRetry");
    private final ObjectProperty<Consumer<ChatFile>> onDismiss = new SimpleObjectProperty<>(this, "onDismiss");
    private final ObjectProperty<BiConsumer<ChatFile, Path>> onSave = new SimpleObjectProperty<>(this, "onSave");
    private final ObjectProperty<Consumer<ChatFile>> onOpenFile = new SimpleObjectProperty<>(this, "onOpenFile");
    private final ObjectProperty<Consumer<ChatFile>> onShowInFolder =
            new SimpleObjectProperty<>(this, "onShowInFolder");
    private final IntegerProperty groupTileLimit =
            new SimpleIntegerProperty(this, "groupTileLimit", GROUP_TILE_LIMIT);
    private final ObservableList<String> codeLanguages = FXCollections.observableArrayList(CODE_LANGUAGES);
    private final BooleanProperty convertSmileys = new SimpleBooleanProperty(this, "convertSmileys", true);
    private final BooleanProperty convertEmojiNames = new SimpleBooleanProperty(this, "convertEmojiNames", true);
    private final BooleanProperty emojiPicker = new SimpleBooleanProperty(this, "emojiPicker", true);
    // How long Show keeps a secret revealed and after how long a copied secret leaves the clipboard: set refuses a time
    // that is not above zero. Line comments, as the properties' documentation is their methods'.
    private final ObjectProperty<Duration> secretShowTime = new SecretTime("secretShowTime", SECRET_SHOW_TIME);
    private final ObjectProperty<Duration> secretClipboardTime =
            new SecretTime("secretClipboardTime", SECRET_CLIPBOARD_TIME);

    // --- The view's parts --------------------------------------------------------------------------------------------

    /** The text that asks for a room while none is open. */
    private final Label noRoom = new Label();
    /** The open room: the header above, the page of the selected tab below. */
    private final BorderPane roomPane = new BorderPane();
    /** The tabs <i>Chat</i> and <i>Files</i> in the header. */
    private final ChatTabs tabs;
    private final ChatHeader header;
    /** Who is typing in the open room: the bubble between the conversation and the input. */
    private final TypingHint typing;
    private final ListView<ConversationRow> messages = new ListView<>();
    /** The row above the oldest loaded message, which asks the host for older ones. */
    private final OlderMessages older;
    /** Where the list stands: the line <i>New messages</i>, the newest message, the message held in place. */
    private final ConversationScroll scroll;
    /** The cards' trash, their context menu and the confirmation of a deletion. */
    private final MessageActions actions = new MessageActions(this, messages);
    /** The search in the conversation, its bar above the list. */
    private final ConversationSearch search;
    /** The jump from a reply's quote to the original. */
    private final ReplyJump jump;
    private final ChatInput input;
    /** The page of the tab <i>Files</i>. */
    private final FilesTab files;
    /** The paperclip's choice of files and the files dropped onto the view. */
    private final FileAttaching fileAttaching;
    /** <i>Save</i> on a file's card: where the file goes, asked or in the room's folder. */
    private final FileSaving fileSaving = new FileSaving(this);
    /** The dialog of the open room's settings, which the header's settings button opens. */
    private final ChatSettings settings = new ChatSettings(this);
    /** The open room's notice in the place of the input. */
    private final RoomNotice roomNotice = new RoomNotice(this);
    /** The bar below the messages for the important one the reader has to read next. */
    private final ImportantBar importantBar;
    /** The secrets of the open room the reader revealed. */
    private final SecretReveals secretReveals = new SecretReveals(this);
    /** The ids of the groups of files whose tiles the reader unfolded in the open room. */
    private final Set<String> unfoldedGroups = new HashSet<>();
    /** Puts a secret on the clipboard and clears it again. */
    private final SecretClipboard secretClipboard = new SecretClipboard(this);
    /** The files of the images pasted into the input. */
    private final PastedImages pastedImages = new PastedImages(this);
    /** The clock the view's timers run on: a secret's reveal, the clipboard's clearing, the typing timers. */
    private ChatClock clock = ChatClock.FX;
    /** The clipboard the view copies to. */
    private ChatClipboard clipboard = ChatClipboard.SYSTEM;
    /** Runs the host's actions, and asks first for those that ask. */
    private final ActionDialogs actionDialogs;
    /** Whether the open room has a notice, which takes the place of the input. */
    private final BooleanProperty noticed = new SimpleBooleanProperty(this, "noticed");
    /** Whether the reader may send into the open room: while the connection is there and the room has no notice. */
    private final BooleanBinding maySend;
    /** The reader's rings from the view; made in the constructor, before the header that shows them. */
    private final OutgoingRings rings;
    /** What the reader does with what rings for them, from the view and its ring bar. */
    private final RingAnswers ringAnswers;
    /** The view's commands in the window's registry; null until they are registered. */
    private final ObjectProperty<ChatCommands> commands = new SimpleObjectProperty<>(this, "commands");

    // --- What the view watches ---------------------------------------------------------------------------------------

    private final InvalidationListener openRoomListener = observable -> showOpenRoom();
    private final InvalidationListener returnListener = observable -> readerReturns();
    private final InvalidationListener meListener = observable -> messages.refresh();
    /** Watches the open room's notice. */
    private final Watch noticeWatch = new Watch(this::noticeChanged);
    private final ObservableValue<Boolean> listFocused = messages.sceneProperty()
            .flatMap(Scene::focusOwnerProperty)
            .map(owner -> owner == messages)
            .orElse(false);

    /**
     * Creates a view of the model's open room.
     *
     * @param model the chat's model, shared with the chat's other components
     * @throws NullPointerException when the model is null
     * @since 1.1.0-RC3
     */
    public ChatView(ChatModel model) {
        this.model = Objects.requireNonNull(model, "model");
        maySend = model.connectedProperty().and(noticed.not());
        actionDialogs = new ActionDialogs(model);
        older = new OlderMessages(this);
        getStyleClass().add("chat-view");
        noRoom.getStyleClass().add("chat-no-room");
        noRoom.textProperty().bind(model.getTexts().chooseConversationTextProperty());
        messages.getStyleClass().add("chat-messages");
        messages.setCellFactory(list -> new ConversationCell(this));
        messages.setPlaceholder(older.row());
        scroll = new ConversationScroll(this, messages, older);
        jump = new ReplyJump(this, messages, scroll);
        tabs = new ChatTabs(model.getTexts());
        files = new FilesTab(this);
        typing = new TypingHint(this, scroll);
        rings = new OutgoingRings(this);
        ringAnswers = new RingAnswers(this);
        header = new ChatHeader(this);
        search = new ConversationSearch(this);
        roomPane.getStyleClass().add("chat-room");
        roomPane.setTop(header);
        roomPane.setCenter(pages());
        input = new ChatInput(this);
        fileAttaching = new FileAttaching(this);
        BorderPane frame = new BorderPane(new ShownLayers(roomPane, noRoom, fileAttaching.frame()));
        importantBar = new ImportantBar(this);
        // The connection's notice above the input, shown also while no room is open.
        frame.setBottom(new VBox(importantBar, new ConnectionNotice(model), roomNotice, input.replyBar(), input));
        getChildren().add(frame);
        model.openRoomProperty().addListener(new WeakInvalidationListener(openRoomListener));
        model.returnsProperty().addListener(new WeakInvalidationListener(returnListener));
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

    /** The model's texts, which every part of the view shows: the one way for the parts to reach them. */
    ChatTexts texts() {
        return model.getTexts();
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
     * The handler of a secret the reader sends, given the open room and the secret: its label, without the spaces at
     * its ends, and its value, as typed, or without the whitespace at its start and its end while the input's trim
     * switch is on. While it is set the input offers the mode <i>Secret</i> beside <i>Text</i> and <i>Code</i>; null,
     * the default, leaves the mode out, and taking the handler away turns the input back to <i>Text</i>. It returns a
     * stage as {@link #onSendProperty() onSend} does, with the same outcome: once it completes the input is on
     * <i>Text</i> without the secret, when it fails the secret stays and the input says why. The stage's reason must
     * not hold the value.
     *
     * @return the property of the secret's send handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>>> onSendSecretProperty() {
        return onSendSecret;
    }

    /**
     * Returns the handler of a secret the reader sends.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>> getOnSendSecret() {
        return onSendSecret.get();
    }

    /**
     * Sets the handler of a secret the reader sends.
     *
     * @param handler the handler, given the open room and the secret and returning the stage of the send; null for
     *                none, which leaves the mode <i>Secret</i> out
     * @since 1.1.0-RC3
     */
    public final void setOnSendSecret(BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>> handler) {
        onSendSecret.set(handler);
    }

    /**
     * The handler of the reader's typing, given the room the reader writes in and whether the reader writes, which the
     * host passes on to its backend, so that the others see who writes. The view calls it with {@code true} when the
     * reader's own change of the text, such as a key or a paste, turns the open room's text from blank to not blank, in
     * <i>Text</i>, <i>Code</i> and <i>Secret</i> alike, in <i>Secret</i> its label and value together, and again every
     * 3 seconds while the reader has changed the text since the call before; with {@code false} when the reader makes
     * the text blank, opens another room or none, for the room before, changes nothing for 5 seconds, or switches the
     * model's {@linkplain ChatModel#showMeOnlineProperty() Show me online} off while writing. A text of spaces only is
     * blank, since it can never become a message. Sending ends the reader's typing without a call: the message ends the
     * others' hint. A send that fails calls nothing either: the backend forgets the writer when its time runs out, and
     * the reader's next change starts the typing again. Nothing counts as typing in a personal room or while <i>Show me
     * online</i> is off, nor do a room's draft the view puts back when the room opens, until the reader changes it, the
     * input the view empties after a send, and attaching files. The times are the library's own, for every application
     * alike. The view calls the handler on the JavaFX application thread and decides every call itself: the host never
     * calls it. Null, the default, calls nothing.
     *
     * @return the property of the typing handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatRoom, Boolean>> onTypingProperty() {
        return onTyping;
    }

    /**
     * Returns the handler of the reader's typing.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatRoom, Boolean> getOnTyping() {
        return onTyping.get();
    }

    /**
     * Sets the handler of the reader's typing.
     *
     * @param handler the handler, given the room the reader writes in and whether the reader writes; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnTyping(BiConsumer<ChatRoom, Boolean> handler) {
        onTyping.set(handler);
    }

    /**
     * The languages the input offers for code, in the order of its choice, the first chosen at the start: every
     * language the {@link org.karthu.fx.markdown.MarkdownView} colours, by the names a reader knows, <i>Java</i>,
     * <i>Pascal</i>, <i>JSON</i>, <i>YAML</i>, <i>SQL</i>, <i>XML</i>, <i>HTML</i>, <i>Bash</i>, <i>PowerShell</i> and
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
     *   <li><i>Ring</i>, {@code <prefix>.ring}, without a key: it rings the open room as the bell in the header does.
     *       It is enabled while the bell would ring: not while no room is open or the bell is gone, nor while the
     *       reader's ring runs there and the bell reads <i>End ring</i>, nor in the 30 seconds after it.</li>
     *   <li><i>Insert emoji</i>, {@code <prefix>.emoji}, on Ctrl+Shift+E: it opens the list of the emojis above the
     *       input's smiley, as a click on the smiley does, and closes an open one. It is disabled while the smiley
     *       could not open it: while no room is open, while the room's notice takes the input's place, on the tab
     *       <i>Files</i>, on <i>Secret</i>, while the input is off and while
     *       {@link #emojiPickerProperty() emojiPicker} is false.</li>
     * </ul>
     * The keys the view handles itself follow as fixed commands without an action
     * ({@link CommandRegistry#addFixedCommand}), so that the window's list of keys shows them and finds a clash with
     * them: <i>Send</i>, {@code <prefix>.send}, on Enter, <i>New line</i>, {@code <prefix>.new.line}, on
     * Shift+Enter, <i>Remove all</i>, {@code <prefix>.remove.all.attached}, on Escape, which takes every attached
     * file back, <i>Remove</i>, {@code <prefix>.remove.attached}, on Delete, which takes back the file whose tile has
     * the focus, and <i>Paste the other content</i>, {@code <prefix>.paste.other}, on Ctrl+Shift+V, which pastes what
     * Ctrl+V passes over, in a context of the input, {@code <prefix>.input}; <i>Open context menu</i>,
     * {@code <prefix>.context.menu}, on Shift+F10 in the view's context; and <i>Older match</i>,
     * {@code <prefix>.search.older}, on Enter, <i>Newer match</i>, {@code <prefix>.search.newer}, on Shift+Enter and
     * <i>Close the search</i>, {@code <prefix>.search.close}, on Escape, in a context of the search's bar,
     * {@code <prefix>.searchbar}. The tabs' tooltips name the keys of their commands, <i>Files (Ctrl+Shift+2)</i>, and
     * so does the smiley's, <i>Emoji (Ctrl+Shift+E)</i>, and the search's arrows and the input's hint the keys of the
     * fixed commands, <i>Older match (&crarr;)</i>. The names follow the model's texts, such as
     * {@linkplain ChatTexts#searchCommandTextProperty() Search in conversation},
     * {@linkplain ChatTexts#insertEmojiCommandTextProperty() Insert emoji},
     * {@linkplain ChatTexts#newLineCommandTextProperty() New line} and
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
     *                                  context of the view's node, its input's or its search bar's; nothing is
     *                                  registered then
     * @throws IllegalStateException    when the view's commands are registered already
     * @since 1.1.0-RC3
     */
    public final void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        if (commands.get() != null) {
            throw new IllegalStateException("the chat view's commands are registered already");
        }
        commands.set(new ChatCommands(this, registry, group, idPrefix));
    }

    /**
     * The text of a key the view handles itself, for a text that names it: as the window's list of keys shows it, its
     * fixed command's, once the view's commands are registered, else the key's own.
     */
    ObservableValue<String> keyText(OwnKey key) {
        return commands.flatMap(registered -> registered.command(key).shortcutDisplayTextProperty())
                .orElse(key.shortcut().getDisplayText());
    }

    /** The search in the conversation, which the cards ask what to mark. */
    ConversationSearch conversationSearch() {
        return search;
    }

    /** The input below the conversation. */
    ChatInput input() {
        return input;
    }

    /**
     * Has every card the list holds mark the search's current hit, or take its mark off, a group's card on the tile of
     * the hit's file.
     */
    void showSearchMarks() {
        for (Node node : messages.lookupAll(".chat-card")) {
            if (node instanceof MessageCard card) {
                card.showSearch();
            } else if (node instanceof GroupCard card) {
                card.showSearch();
            }
        }
    }

    /**
     * Brings the card of the search's current hit into view, a message's or the card of the group its file belongs to,
     * with its mark in the middle of the list unless it is in view already, and holds it there until the reader moves,
     * also while older messages arrive above it.
     */
    void reveal(ChatMessage message) {
        scroll.reveal(message);
    }

    /**
     * Jumps from a reply's quote to the original: brings its card into view and lets its bubble flash, after loading
     * the older pages that bring it where needed.
     */
    void jumpToOriginal(ChatMessage reply) {
        if (reply.getReplyTo() != null) {
            jump.jump(reply.getReplyTo().number());
        }
    }

    /** Jumps to a message of the open room from the bar of the important messages, as from a quote to its original. */
    void jumpToMessage(ChatMessage message) {
        jump.jump(message.getNumber());
    }

    /** The message whose bubble flashes after a jump to it, null while none does. */
    ReadOnlyObjectProperty<ChatMessage> flashingProperty() {
        return jump.flashingProperty();
    }

    /** Gives the input's text the keyboard focus, or the list when the input cannot take it. */
    void focusInput() {
        if (!input.focusText()) {
            messages.requestFocus();
        }
    }

    // --- Files -------------------------------------------------------------------------------------------------------

    /**
     * The handler of the files the reader sends, given the room and the files' paths in the order the reader attached
     * them; folders are left out. The view calls it when the reader sends, not when a file is attached: the files
     * attached by the paperclip, by dropping them onto the conversation or by pasting them or an image into the input
     * wait in the input until the reader presses Enter or the paper plane, and then go after the text, once its stage
     * completed, all in one call, for the room they were attached in, also when the reader opened another room
     * meanwhile; with a blank text they go at once. A pasted image comes as the path of a PNG file in a temp folder of
     * the view, which stays until the program ends. The host sends each file as a message of its own, two or more of
     * one call as a group, and puts each into the room's {@linkplain ChatRoom#getUploads() uploads} meanwhile. Null,
     * the default, leaves attaching files off: the paperclip is disabled, also with further
     * {@linkplain #getFileSources() sources of files}, a drop is refused, and a paste takes only text.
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
     * Returns the further sources of files the reader sends from, beside the files of the computer, in the host's order,
     * such as <i>From my files...</i> for the files the host's backend keeps already; empty, the default, for none.
     * While the list is empty the paperclip chooses files of the computer at once. With sources it opens a menu above
     * it: first <i>From this computer...</i> ({@link ChatTexts#fromThisComputerTextProperty()}), which chooses files
     * of the computer and attaches them as the paperclip does without, for {@link #onSendFilesProperty() onSendFiles}
     * when the reader sends, then an entry per source with its text, which hands the open room to the source's handler.
     * The host opens its own dialog there and sends what the reader chose itself; the view sends nothing for it. The
     * menu is off while the paperclip is: without an open room, without {@code onSendFiles}, while the connection is
     * not there and while the room has a {@linkplain ChatRoom#noticeProperty() notice}. It shows the list as it is when
     * it opens. A drop and <i>Share a file</i> of the tab <i>Files</i> choose from the computer alone. The list refuses
     * a null source with a {@link NullPointerException}.
     * <pre>{@code
     * view.getFileSources().add(new ChatFileSource("From my files...", room -> ownFilesDialog.open(room)));
     * }</pre>
     *
     * @return the live list of the further sources of files
     * @since 1.1.0-RC3
     */
    public final ObservableList<ChatFileSource> getFileSources() {
        return fileSources;
    }

    /**
     * The handler of <i>Cancel</i> on a file whose transfer waits or moves, given the host's file; <i>Cancel all</i> on
     * a group of files hands it each such file of the group, one after the other. The host stops the transfer and sets
     * the file's {@linkplain ChatFile#transferProperty() transfer} to {@link ChatTransfer.Cancelled}. <i>Cancel</i>
     * works also while the connection is not there. Null, the default, shows no <i>Cancel</i> and no <i>Cancel
     * all</i>.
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
     * file; <i>Retry the files not sent</i> on a group of files hands it each upload of the group that failed or was
     * {@linkplain ChatTransfer.Cancelled cancelled}, one after the other. The host starts the transfer anew and sets
     * the file's state. Both are disabled while the connection is not there. Null, the default, shows neither.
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
     * {@linkplain ChatTransfer.Cancelled cancelled} or {@linkplain ChatTransfer.Failed failed}, given the host's file;
     * the close button of a group of files of which nothing was sent hands it each upload of the group, one after the
     * other. The host takes the file out of the room's {@linkplain ChatRoom#getUploads() uploads}, which takes its card
     * or its tile away. Null, the default, shows no close button.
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
     * How the reader attaches files: the paperclip's choice and the drop onto the view, and the seams of the tests for
     * both.
     */
    FileAttaching fileAttaching() {
        return fileAttaching;
    }

    // --- Groups of files ---------------------------------------------------------------------------------------------

    /**
     * Up to how many files a group of files sent together shows a tile per file, 6 unless the host sets another
     * number: a larger group shows its summary, the header and the link <i>Show all N files</i>, which unfolds its
     * tiles. It goes by the number of files of the {@linkplain ChatFileGroup#count() group}, not by the files present,
     * so a member sees the summary of a send of 22 from its first file on. The strip of the files attached to the input
     * follows the same limit. A number below 0 counts as 0, which shows every group as its summary. A change shows at
     * once.
     *
     * @return the property of the tile limit
     * @since 1.1.0-RC3
     */
    public final IntegerProperty groupTileLimitProperty() {
        return groupTileLimit;
    }

    /**
     * Returns up to how many files a group of files shows a tile per file.
     *
     * @return the tile limit, as set
     * @since 1.1.0-RC3
     */
    public final int getGroupTileLimit() {
        return groupTileLimit.get();
    }

    /**
     * Sets up to how many files a group of files shows a tile per file.
     *
     * @param limit the tile limit; below 0 it counts as 0
     * @since 1.1.0-RC3
     */
    public final void setGroupTileLimit(int limit) {
        groupTileLimit.set(limit);
    }

    /** Whether the reader unfolded the tiles of the group of an id in the open room. */
    boolean isUnfolded(String group) {
        return unfoldedGroups.contains(group);
    }

    /**
     * Unfolds or folds the tiles of the group of an id, which the view remembers while it shows the open room, and
     * shows it so on the group's card if the list holds it; a card that comes into view later reads it when it shows.
     */
    void setUnfolded(String group, boolean unfolded) {
        boolean changed = unfolded ? unfoldedGroups.add(group) : unfoldedGroups.remove(group);
        if (changed) {
            for (Node node : messages.lookupAll(".chat-file-group")) {
                if (node instanceof GroupCard card) {
                    card.showUnfolded(group);
                }
            }
        }
    }

    // --- Saving files ------------------------------------------------------------------------------------------------

    /**
     * The handler of a file the reader saves, given the host's file and the path to save it to: the path the reader
     * chose in the save dialog, or the file's name in the room's {@linkplain ChatRoom#saveFolderProperty() save
     * folder}, made free (see {@link ChatSaveMode}). <i>Save all...</i> on a group of files hands it each file of the
     * group that offers <i>Save</i>, one after the other, with its name made free in the one folder they go to. The
     * host saves the file there in its backend, sets the file's {@linkplain ChatFile#transferProperty() transfer}
     * while it moves, and its {@linkplain ChatFile#savedToProperty() savedTo} once it is saved. Null, the default,
     * leaves saving off: the file cards show no <i>Save</i>, and groups no <i>Save all...</i>.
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
     * whose save is {@linkplain ChatTransfer.Done done}, given the host's file. The host opens the saved file with the
     * computer's program for it. Null, the default, shows no <i>Open</i>.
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
     * is set or whose save is {@linkplain ChatTransfer.Done done}, given the host's file. The host shows the folder of
     * the saved file in the computer's file manager. Null, the default, shows no <i>Show in folder</i>.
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
     * The conversation under the header: the search's bar above the list of the messages with, among them, the cards
     * of the files another device uploads and of those the reader sends, and below the list the bubble of who is
     * typing.
     */
    private BorderPane conversation() {
        BorderPane conversation = new BorderPane(messages);
        conversation.setTop(search.bar());
        conversation.setBottom(typing.bubble());
        return conversation;
    }

    // --- The tabs and the files -------------------------------------------------------------------------------------

    /** The tabs <i>Chat</i> and <i>Files</i>, which the header shows at its end, beside the settings button. */
    ChatTabs tabs() {
        return tabs;
    }

    /**
     * The pages of the tabs: the conversation under the header while <i>Chat</i> is selected, the room's files while
     * <i>Files</i> is, which also hides the input, keeping its text. The view needs the room of the page that shows.
     */
    private StackPane pages() {
        BorderPane conversation = conversation();
        conversation.visibleProperty().bind(tabs.filesShownProperty().not());
        files.visibleProperty().bind(tabs.filesShownProperty());
        tabs.filesShownProperty().addListener((observable, before, now) -> showInput());
        return new ShownLayers(conversation, files);
    }

    /** Shows another room's files, and the tab <i>Chat</i>, the conversation, as every room opens. */
    private void showRoomsFiles(ChatRoom room) {
        files.show(room);
        tabs.showChat();
        showInput();
    }

    /**
     * Shows the input while a room is open on the tab <i>Chat</i>, or in its place the room's notice while the room has
     * one, and above either the bar of the important messages while one waits for the reader.
     */
    private void showInput() {
        boolean chat = model.getOpenRoom() != null && !tabs.filesShown();
        boolean notice = roomNotice.hasNotice();
        input.setVisible(chat && !notice);
        input.setManaged(chat && !notice);
        roomNotice.setVisible(chat && notice);
        importantBar.showConversation(chat);
        noticed.set(notice);
    }

    /** The open room's notice changed: it shows in the place of the input, or the input comes back. */
    private void noticeChanged() {
        roomNotice.fill();
        showInput();
    }

    /**
     * Whether the reader may send into the open room, a text or files: while the connection is there, and not while
     * the room has a notice, which takes the place of the input. The input's sending, the files the reader chooses or
     * drops and the button <i>Share</i> of the tab <i>Files</i> all ask it.
     */
    BooleanBinding maySend() {
        return maySend;
    }

    /**
     * A button of an action of the host's offered in the view, in the room's notice or among its settings' actions,
     * with the action's text: it runs the action, or asks first, over the settings dialog while it shows, else over the
     * view's window; disabled while the connection is not there and while the place waits for an action's stage.
     */
    Button actionButton(ChatAction action, ActionDialogs.ActionPlace place) {
        return actionDialogs.button(action, place, () -> {
            Stage dialog = settings.stage();
            return dialog != null && dialog.isShowing() ? dialog : ChatFx.showingWindow(this);
        });
    }

    /**
     * The window of the dialog an action asks at the moment, null while none. Package-private: the tests' seam, since
     * the view shows it only in a shown window; it is no part of the API.
     */
    Stage actionDialog() {
        return actionDialogs.dialog();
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

    // --- Emojis ------------------------------------------------------------------------------------------------------

    /**
     * Whether a typed smiley such as {@code :-)} or {@code <3} shows as its emoji, true by default: in the messages'
     * texts, in the quote of a reply and the reply bar above the input, and in what the search in the conversation
     * finds, each as in a {@linkplain org.karthu.fx.markdown.MarkdownView#convertSmileysProperty() Markdown view}. While
     * false it stays as typed, and the rows of the input's emoji picker leave out the emojis' smileys, which the
     * picker's search still finds. An emoji's own character shows as an emoji either way. A change shows at once.
     *
     * @return the property of the converted smileys
     * @since 1.1.0-RC3
     */
    public final BooleanProperty convertSmileysProperty() {
        return convertSmileys;
    }

    /**
     * Returns whether a typed smiley shows as its emoji.
     *
     * @return true, the default, while it does; false while it stays as typed
     * @since 1.1.0-RC3
     */
    public final boolean isConvertSmileys() {
        return convertSmileys.get();
    }

    /**
     * Shows typed smileys as their emojis or leaves them as typed, see {@link #convertSmileysProperty()}.
     *
     * @param convert true to show a typed smiley as its emoji
     * @since 1.1.0-RC3
     */
    public final void setConvertSmileys(boolean convert) {
        convertSmileys.set(convert);
    }

    /**
     * Whether an emoji's name in colons such as {@code :rocket:} shows as the emoji, true by default: in the messages'
     * texts, in the quote of a reply and the reply bar above the input, and in what the search in the conversation
     * finds, each as in a {@linkplain org.karthu.fx.markdown.MarkdownView#convertEmojiNamesProperty() Markdown view}.
     * While false it stays as typed, and the rows of the input's emoji picker show the emojis' names without colons;
     * the picker's search still finds a name with its colons. An emoji's own character shows as an emoji either way. A
     * change shows at once.
     *
     * @return the property of the converted names
     * @since 1.1.0-RC3
     */
    public final BooleanProperty convertEmojiNamesProperty() {
        return convertEmojiNames;
    }

    /**
     * Returns whether an emoji's name in colons shows as the emoji.
     *
     * @return true, the default, while it does; false while it stays as typed
     * @since 1.1.0-RC3
     */
    public final boolean isConvertEmojiNames() {
        return convertEmojiNames.get();
    }

    /**
     * Shows emojis' names in colons as the emojis or leaves them as typed, see {@link #convertEmojiNamesProperty()}.
     *
     * @param convert true to show a name in colons as its emoji
     * @since 1.1.0-RC3
     */
    public final void setConvertEmojiNames(boolean convert) {
        convertEmojiNames.set(convert);
    }

    /**
     * Whether the input offers the emoji picker, true by default: the smiley right of the paperclip, which opens the
     * list of every emoji the view draws above it, and puts the chosen emoji's character into the text at the caret.
     * While false the smiley is not shown and takes no room in the input's row, and an open list closes. A change
     * shows at once.
     *
     * @return the property of the emoji picker
     * @since 1.1.0-RC3
     */
    public final BooleanProperty emojiPickerProperty() {
        return emojiPicker;
    }

    /**
     * Returns whether the input offers the emoji picker.
     *
     * @return true, the default, while it does; false while the smiley is not shown
     * @since 1.1.0-RC3
     */
    public final boolean isEmojiPicker() {
        return emojiPicker.get();
    }

    /**
     * Offers the emoji picker in the input or leaves it out, see {@link #emojiPickerProperty()}.
     *
     * @param offered true to show the smiley right of the paperclip
     * @since 1.1.0-RC3
     */
    public final void setEmojiPicker(boolean offered) {
        emojiPicker.set(offered);
    }

    /** Which typed emojis the messages' texts have now, for the parts of the view that read a text by themselves. */
    TypedEmojis typedEmojis() {
        return new TypedEmojis(isConvertSmileys(), isConvertEmojiNames());
    }

    // --- Secrets -----------------------------------------------------------------------------------------------------

    /**
     * How long <i>Show</i> keeps a secret's value in sight, 10 seconds unless the host sets another time: then the
     * value hides again by itself, behind its eight stars. The view takes any time above zero, and the host bounds it,
     * such as by a setting of its own; setting null, zero or a negative time is refused. A change holds for the next
     * <i>Show</i>. A binding to a value that is no time above zero counts as the 10 seconds.
     *
     * @return the property of the show time
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Duration> secretShowTimeProperty() {
        return secretShowTime;
    }

    /**
     * Returns how long <i>Show</i> keeps a secret's value in sight.
     *
     * @return the show time
     * @since 1.1.0-RC3
     */
    public final Duration getSecretShowTime() {
        return secretShowTime.get();
    }

    /**
     * Sets how long <i>Show</i> keeps a secret's value in sight.
     *
     * @param time the show time, above zero
     * @throws NullPointerException     when the time is null
     * @throws IllegalArgumentException when the time is zero or negative
     * @since 1.1.0-RC3
     */
    public final void setSecretShowTime(Duration time) {
        secretShowTime.set(time);
    }

    /**
     * After how long a secret the reader copied leaves the clipboard, 30 seconds unless the host sets another time.
     * The view takes any time above zero, and the host bounds it, such as by a setting of its own; setting null, zero
     * or a negative time is refused. A change holds for the next copy. A binding to a value that is no time above
     * zero counts as the 30 seconds.
     *
     * @return the property of the clipboard time
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Duration> secretClipboardTimeProperty() {
        return secretClipboardTime;
    }

    /**
     * Returns after how long a copied secret leaves the clipboard.
     *
     * @return the clipboard time
     * @since 1.1.0-RC3
     */
    public final Duration getSecretClipboardTime() {
        return secretClipboardTime.get();
    }

    /**
     * Sets after how long a copied secret leaves the clipboard.
     *
     * @param time the clipboard time, above zero
     * @throws NullPointerException     when the time is null
     * @throws IllegalArgumentException when the time is zero or negative
     * @since 1.1.0-RC3
     */
    public final void setSecretClipboardTime(Duration time) {
        secretClipboardTime.set(time);
    }

    /**
     * Conceals every secret of the view at once, for a host whose window locks or otherwise leaves the reader's sight:
     * each revealed value hides again behind its stars, as after the {@linkplain #secretShowTimeProperty() show time};
     * the value of a secret being written masks again where its eye shows it, its label and value staying in the
     * input; and the clipboard is cleared if it still holds a secret the view copied, as at the end of the
     * {@linkplain #secretClipboardTimeProperty() clipboard time}, the copy button's countdown ending with it, while
     * what the reader copied since stays. Nothing else changes: the open room, the drafts, the input's text and the
     * focus stay as they are, and a call with nothing revealed or copied does nothing.
     *
     * @since 1.1.0-RC3
     */
    public final void concealSecrets() {
        secretReveals.hideAll();
        input.maskSecret();
        secretClipboard.clearIfHeld();
    }

    /** The show time the view keeps to: the property's, or its default where a binding gives no time above zero. */
    Duration effectiveSecretShowTime() {
        return SecretTime.orDefault(secretShowTime.get(), SECRET_SHOW_TIME);
    }

    /**
     * The clipboard time the view keeps to: the property's, or its default where a binding gives no time above zero.
     */
    Duration effectiveSecretClipboardTime() {
        return SecretTime.orDefault(secretClipboardTime.get(), SECRET_CLIPBOARD_TIME);
    }

    /** The secrets of the open room the reader revealed, which the cards show. */
    SecretReveals secretReveals() {
        return secretReveals;
    }

    /** The one place that puts a secret on the clipboard and clears it again. */
    SecretClipboard secretClipboard() {
        return secretClipboard;
    }

    /** The clock the view's timers run on. */
    ChatClock clock() {
        return clock;
    }

    /**
     * Replaces the clock the view's timers run on, the JavaFX application thread's animations by default.
     * Package-private: the tests' seam, so that a test advances the time instead of waiting; it is no part of the API.
     */
    void setClock(ChatClock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** A time of the secrets, whose set refuses what is no time above zero. */
    private final class SecretTime extends SimpleObjectProperty<Duration> {

        SecretTime(String name, Duration initial) {
            super(ChatView.this, name, initial);
        }

        @Override
        public void set(Duration time) {
            Objects.requireNonNull(time, getName());
            if (time.isZero() || time.isNegative()) {
                throw new IllegalArgumentException("a time of the secrets is above zero, not " + time);
            }
            super.set(time);
        }

        /** The time where it is above zero, else the default. */
        static Duration orDefault(Duration time, Duration fallback) {
            return time == null || time.isZero() || time.isNegative() ? fallback : time;
        }
    }

    // --- Deleting ----------------------------------------------------------------------------------------------------

    /**
     * The handler of a deletion the reader confirmed, or chose by Shift and a click on the trash, given the host's
     * message; <i>Delete all</i> on a group of files hands it each of the reader's messages of the group, one after
     * the other, once the reader confirmed. Null, the default, leaves deleting off: the cards show no trash and their
     * context menus no <i>Delete</i> and no <i>Delete all</i>. The view deletes nothing by itself; the host deletes the message in its backend and then sets its
     * {@linkplain ChatMessage#deletedAtProperty() deletion time}, which turns the card into its placeholder.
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
                && model.isReader(message.getAuthor());
    }

    // --- Reacting ----------------------------------------------------------------------------------------------------

    /**
     * The handler of the reader's reaction to a message, given the host's message and the reader's new reaction, or
     * null when the reader took theirs back; called on the JavaFX Application Thread. The view keeps the rule <i>one
     * per person, a second click takes it back</i>: it reads the reader's current reaction from the message's
     * {@linkplain ChatMessage#getReactions() reactions}, under the {@linkplain ChatModel#meProperty() reader}, and
     * hands a click on the reader's own reaction as null. The view never writes the map itself: the host writes the
     * new reaction into it at once, or takes the reader out for null, and tells its backend, and undoes the change
     * itself if the backend refuses it. Null, the default, leaves reacting off: the chips show, but a click on them
     * does nothing, and the context menus and the bar beside the bubble hold no reactions.
     *
     * <p>A message offers reacting while its card is a single message's, not a group of files', the message is
     * readable and not deleted, the room is not the personal conversation, and the reader may send into it: the
     * connection is there and the room has no notice. The reader's own messages and others' alike.
     *
     * @return the property of the react handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatMessage, ChatReaction>> onReactProperty() {
        return onReact;
    }

    /**
     * Returns the handler of the reader's reaction to a message.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatMessage, ChatReaction> getOnReact() {
        return onReact.get();
    }

    /**
     * Sets the handler of the reader's reaction to a message.
     *
     * @param handler the handler, given the host's message and the reader's new reaction, null when the reader took
     *                theirs back; null for none, which leaves reacting off
     * @since 1.1.0-RC3
     */
    public final void setOnReact(BiConsumer<ChatMessage, ChatReaction> handler) {
        onReact.set(handler);
    }

    /**
     * Whether a message takes reactions, replies and a mark as important, the one rule of all three: a message that is
     * not deleted, can be read and is no ring, outside the personal room. Its card shows the chips of its reactions and
     * the sign of its importance then, whatever the message holds otherwise, and offers reacting, replying and marking
     * while the reader may send and the host's handler is set ({@link #canReact}, {@link #canReply},
     * {@link #canMarkImportant}).
     */
    boolean takesAnswers(ChatMessage message) {
        ChatRoom room = model.getOpenRoom();
        return message != null && message.takesAnswers() && room != null && room.getKind() != ChatRoomKind.PERSONAL;
    }

    /**
     * Whether a message's card offers an act by a handler of the host's, a reaction, a reply or a mark: while the
     * message takes answers, the reader may send into the room and the handler is set.
     */
    private boolean offers(ChatMessage message, Object handler) {
        return handler != null && takesAnswers(message) && maySend.get();
    }

    /**
     * Whether a single message's card offers reacting to its message: by the rule of answers ({@link #takesAnswers})
     * while the host has set {@link #onReactProperty() onReact}.
     */
    boolean canReact(ChatMessage message) {
        return offers(message, getOnReact());
    }

    /** The reader's current reaction to a message, null for none. */
    ChatReaction readersReaction(ChatMessage message) {
        for (Map.Entry<ChatPerson, ChatReaction> entry : message.getReactions().entrySet()) {
            if (model.isReader(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * The reader chose a reaction to a message, by its chip, the bar or a menu entry, while the message offers
     * reacting: the reader's current one takes it back, another one replaces it. Hands the new reaction, or null, to
     * the host.
     */
    void react(ChatMessage message, ChatReaction reaction) {
        BiConsumer<ChatMessage, ChatReaction> handler = getOnReact();
        if (handler != null && canReact(message)) {
            handler.accept(message, readersReaction(message) == reaction ? null : reaction);
        }
    }

    // --- Replying ----------------------------------------------------------------------------------------------------

    /**
     * The handler of a reply the reader sends, given the room, the content, a text as {@link #onSendProperty() onSend}
     * gets it or a secret as {@link #onSendSecretProperty() onSendSecret} gets it, and the message it answers;
     * called on the JavaFX Application Thread. A text or a secret the reader sends while a reply is open in the room
     * goes here in place of {@code onSend} or {@code onSendSecret}, and the handler returns a stage as they do, with
     * the same outcome: the input says <i>Sending ...</i> while it runs, clears with the reply bar when it completes,
     * and keeps the text and the reply when it fails, saying why. The host sends the content with the original's
     * {@linkplain ChatMessage#getNumber() number}, and the reply arrives as the reader's message with its
     * {@linkplain ChatMessage#replyToProperty() replyTo}. Files attached with the text go to
     * {@link #onSendFilesProperty() onSendFiles} after the stage, without the reply; files sent alone go there at once,
     * and the reply stays open. Null, the default, leaves replying off: no ↩ beside the bubble and no <i>Reply</i> in
     * the context menus; taking the handler away closes every open reply and keeps the text.
     *
     * <p>A message offers replying by the rule of reacting (see {@link #onReactProperty() onReact}), with this handler
     * in its place: a single message's card, readable and not deleted, outside the personal conversation, while the
     * reader may send into the room.
     *
     * @return the property of the reply handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Function<ChatReply, CompletionStage<?>>> onReplyProperty() {
        return onReply;
    }

    /**
     * Returns the handler of a reply the reader sends.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Function<ChatReply, CompletionStage<?>> getOnReply() {
        return onReply.get();
    }

    /**
     * Sets the handler of a reply the reader sends.
     *
     * @param handler the handler, given the reply and returning the stage of the sending; null for none, which leaves
     *                replying off
     * @since 1.1.0-RC3
     */
    public final void setOnReply(Function<ChatReply, CompletionStage<?>> handler) {
        onReply.set(handler);
    }

    /**
     * Whether a single message's card offers replying to its message: by the rule of answers ({@link #takesAnswers}),
     * the rule of reacting, while the host has set {@link #onReplyProperty() onReply}.
     */
    boolean canReply(ChatMessage message) {
        return offers(message, getOnReply());
    }

    /**
     * The reader chose to reply to a message, by ↩ beside its bubble or <i>Reply</i> in a menu, while the message
     * offers replying: the input opens the reply, in place of one open already.
     */
    void reply(ChatMessage message) {
        if (canReply(message)) {
            input.reply(message);
        }
    }

    // --- Important messages ------------------------------------------------------------------------------------------

    /**
     * The handler of the reader's mark on a message of their own, given the host's message and whether it is to be
     * important: true for <i>Mark as important</i>, false for <i>Remove important mark</i>; called on the JavaFX
     * Application Thread. The view changes nothing by itself: the host tells its backend and sets the message's
     * {@linkplain ChatMessage#importanceProperty() importance} once the mark counts, or to null once it is taken back.
     * For a group of files the handler gets the group's first message that is not deleted, for the whole group. Null,
     * the default, leaves marking off: what the host gives as important still shows, and the context menus and the bar
     * beside the bubble offer neither.
     *
     * <p>A message offers the mark while it is the reader's own, readable and not deleted, no ring, the room is not the
     * personal conversation, and the reader may send into it: the connection is there and the room has no notice.
     *
     * @return the property of the handler of the reader's mark
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatMessage, Boolean>> onMarkImportantProperty() {
        return onMarkImportant;
    }

    /**
     * Returns the handler of the reader's mark on a message of their own.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatMessage, Boolean> getOnMarkImportant() {
        return onMarkImportant.get();
    }

    /**
     * Sets the handler of the reader's mark on a message of their own.
     *
     * @param handler the handler, given the host's message and whether it is to be important; null for none, which
     *                leaves marking off
     * @since 1.1.0-RC3
     */
    public final void setOnMarkImportant(BiConsumer<ChatMessage, Boolean> handler) {
        onMarkImportant.set(handler);
    }

    /**
     * The handler of <i>Mark as read</i> in the bar of an important message the reader was asked to read, given the
     * host's message that carries the {@linkplain ChatMessage#importanceProperty() importance}; called on the JavaFX
     * Application Thread, once for a double click, and only while the reader may send into the room and the bar has
     * shown the message for half a second. The view changes
     * nothing by itself: the host tells its backend and sets a new importance with the reader among those who read it.
     * Until then the message stays in the bar, and another press hands it over again. Null, the default, leaves <i>Mark
     * as read</i> out; the bar stands without it.
     *
     * @return the property of the handler of an important message the reader read
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatMessage>> onImportantReadProperty() {
        return onImportantRead;
    }

    /**
     * Returns the handler of an important message the reader read.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatMessage> getOnImportantRead() {
        return onImportantRead.get();
    }

    /**
     * Sets the handler of an important message the reader read.
     *
     * @param handler the handler, given the host's message; null for none, which leaves <i>Mark as read</i> out
     * @since 1.1.0-RC3
     */
    public final void setOnImportantRead(Consumer<ChatMessage> handler) {
        onImportantRead.set(handler);
    }

    /**
     * Whether a message offers the reader's mark, <i>Mark as important</i> or <i>Remove important mark</i>: the
     * reader's own, by the rule of answers ({@link #takesAnswers}), while the host has set
     * {@link #onMarkImportantProperty() onMarkImportant}. A group of files asks it for the message that stands for it.
     */
    boolean canMarkImportant(ChatMessage message) {
        return offers(message, getOnMarkImportant()) && model.isReader(message.getAuthor());
    }

    /**
     * The reader chose to mark a message as important or to take the mark off, by the bar or a menu entry, while the
     * message offers it: hands it to the host.
     */
    void markImportant(ChatMessage message, boolean important) {
        BiConsumer<ChatMessage, Boolean> handler = getOnMarkImportant();
        if (handler != null && canMarkImportant(message)) {
            handler.accept(message, important);
        }
    }

    /** The reader gave an important message as read, by the bar above the input: hands it to the host. */
    void importantRead(ChatMessage message) {
        Consumer<ChatMessage> handler = getOnImportantRead();
        if (handler != null && maySend.get()) {
            handler.accept(message);
        }
    }

    // --- Ringing -----------------------------------------------------------------------------------------------------

    /**
     * The handler of the reader's ring, given the open room when the reader presses the bell in the header or chooses
     * the command <i>Ring</i>; called on the JavaFX Application Thread. It returns the stage of the ring's sending.
     *
     * @return the property of the ring handler
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Function<ChatRoom, CompletionStage<?>>> onRingProperty() {
        return onRing;
    }

    /**
     * Returns the handler of the reader's ring.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Function<ChatRoom, CompletionStage<?>> getOnRing() {
        return onRing.get();
    }

    /**
     * Sets the handler of the reader's ring.
     *
     * @param handler the handler, given the room the reader rings, returning the stage of the ring's sending; null for
     *                none, which takes the bell away
     * @since 1.1.0-RC3
     */
    public final void setOnRing(Function<ChatRoom, CompletionStage<?>> handler) {
        onRing.set(handler);
    }

    /**
     * The handler of the end of the reader's ring, given the room when the reader presses <i>End ring</i>, the bell
     * while the room's {@linkplain ChatRoom#outgoingRingProperty() outgoing ring} is set; called on the JavaFX
     * Application Thread. The host tells its backend and sets the room's outgoing ring back to null once the ring
     * ended. Null, the default, leaves <i>End ring</i> disabled.
     *
     * @return the property of the handler of the ring's end
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatRoom>> onEndRingProperty() {
        return onEndRing;
    }

    /**
     * Returns the handler of the end of the reader's ring.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatRoom> getOnEndRing() {
        return onEndRing.get();
    }

    /**
     * Sets the handler of the end of the reader's ring.
     *
     * @param handler the handler, given the room whose ring the reader ends; null for none, which leaves <i>End
     *                ring</i> disabled
     * @since 1.1.0-RC3
     */
    public final void setOnEndRing(Consumer<ChatRoom> handler) {
        onEndRing.set(handler);
    }

    /**
     * The handler of the reader's answers to what rings for them, given a ringing of the model's
     * {@linkplain ChatModel#getRingings() ringings} and the answer; called on the JavaFX Application Thread. A
     * {@link ChatRingBar}'s <i>Go to chat</i> opens the ringing's room in the view and hands on
     * {@link ChatRingAnswer#COMING}, its <i>Not now</i> {@link ChatRingAnswer#NOT_NOW}, and its <i>Stop</i> of the
     * reader's own ringing from another device {@link ChatRingAnswer#STOPPED}. For a
     * {@linkplain ChatRinging#missedProperty() missed} ringing, <i>Go to chat</i> and the close button hand on null:
     * the reader drops it. The host tells its backend, writes the answer into the ring's
     * {@linkplain ChatMessage#getRingAnswers() ring answers} where the backend reports it, and takes the ringing out
     * of the model's list. Null, the default, leaves the bar's buttons without an answer; <i>Go to chat</i> still
     * opens the room.
     *
     * @return the property of the handler of the reader's answers
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<BiConsumer<ChatRinging, ChatRingAnswer>> onRingAnswerProperty() {
        return onRingAnswer;
    }

    /**
     * Returns the handler of the reader's answers to what rings for them.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final BiConsumer<ChatRinging, ChatRingAnswer> getOnRingAnswer() {
        return onRingAnswer.get();
    }

    /**
     * Sets the handler of the reader's answers to what rings for them.
     *
     * @param handler the handler, given the ringing and the reader's answer, null for a missed ringing the reader
     *                drops; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnRingAnswer(BiConsumer<ChatRinging, ChatRingAnswer> handler) {
        onRingAnswer.set(handler);
    }

    /** The reader's rings from the view, which the bell in the header and the command <i>Ring</i> show and do. */
    OutgoingRings rings() {
        return rings;
    }

    /** What the reader does with what rings for them, from the view and its ring bar. */
    RingAnswers ringAnswers() {
        return ringAnswers;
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

    /** The clipboard the view copies to and pastes from: the cards' <i>Copy text</i>, a secret's copy, the input. */
    ChatClipboard clipboard() {
        return clipboard;
    }

    /**
     * Replaces the clipboard the view copies to and pastes from, the system clipboard by default. Package-private: the
     * tests' seam, so that no test touches the clipboard of the machine it runs on; it is no part of the API.
     */
    void setClipboard(ChatClipboard clipboard) {
        this.clipboard = Objects.requireNonNull(clipboard, "clipboard");
    }

    /** The files of the images pasted into the input. */
    PastedImages pastedImages() {
        return pastedImages;
    }

    /**
     * Puts the files of the images pasted into the input into a folder, in place of the temp folder the view creates
     * on first use. Package-private: the tests' seam, so that a test finds the files in a folder of its own; it is no
     * part of the API.
     */
    void setPastedImagesFolder(Path folder) {
        pastedImages.setFolder(folder);
    }

    /**
     * Shows the newest row at the bottom of the list again and keeps it there, as after opening a room, until the
     * reader scrolls, presses a key or a mouse button in the list: when the reader sends a text and when it is sent,
     * and when they send files, so that they see their message or their files arrive.
     */
    void followNewestAgain() {
        scroll.followNewestAgain();
    }

    /**
     * A card of the open room changes its height in place, as its message's content or note changes, before the change
     * reaches the list: the list keeps the newest message whole at the bottom when the reader saw it there, and
     * otherwise the row the reader sees at the top in place.
     */
    void cardChanges() {
        scroll.cardChanges();
    }

    /** The reader returns to the open room: the line <i>New messages</i> goes above what arrived meanwhile. */
    private void readerReturns() {
        scroll.readerReturns();
    }

    /** Shows the model's open room, or the text that asks for one. */
    private void showOpenRoom() {
        ChatRoom room = model.getOpenRoom();
        unfoldedGroups.clear();
        roomPane.setVisible(room != null);
        noRoom.setVisible(room == null);
        header.show(room);
        typing.show(room);
        secretReveals.hideAll();
        input.show(room);
        noticeWatch.clear();
        if (room != null) {
            noticeWatch.values(room.noticeProperty());
        }
        roomNotice.show(room);
        importantBar.show(room);
        search.show(room);
        showRoomsFiles(room);
        older.open(room);
        scroll.open(room);
        jump.open();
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
        scroll.layout();
    }

    /** The rows of the list, as the open room's rows give them: empty while no room is open. */
    List<ConversationRow> rows() {
        return messages.getItems();
    }

    /** The row with the line <i>New messages</i> above it, a message's or a group's; null for none. */
    ReadOnlyObjectProperty<ConversationRow> unreadLineProperty() {
        return scroll.unreadLineProperty();
    }
}
