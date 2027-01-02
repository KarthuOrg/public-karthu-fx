# Changelog

What changed in karthu-fx, version by version, the newest first. An entry says what changed for
someone who uses the library. The sections follow [Keep a Changelog](https://keepachangelog.com/):
*Added*, *Changed*, *Fixed*, *Removed*.

## [Unreleased]

### Added

- `CustomDialog.confirm` with own button texts and a default button, such as *Delete* and
  *Cancel* with *Cancel* the default, in the accent colour; Escape cancels.
- `CustomDialog.Builder.cancelButton`: a *Cancel* button beside the two of a confirmation, for a
  question such as *Save the changes?* with *Keep editing*, *Discard* and *Save*. It gives `CANCEL`,
  and so do Escape and the window's close button.
- `CustomDialog.getResult`, `getInputValue` and `getStage`, for a dialog opened with `show`.
- `ToggleSwitch` takes the focus with Tab, toggles with Space, shows a focus ring and a disabled
  look, and tells a screen reader its role, text and state.
- `SwitchInput`, the switch as a form input: in a `FormField` its label stands beside it and a click
  on the label turns it, and it has the value, the read-only look and the error and warning looks of
  every input. It cannot be bound to a variable. `FormInput.isLabelBeside()` lets an input of the
  application's own have its label there too; by default the label stays above.
- `DateInput`, a form input for a date without a time of day. Its value is the text as typed;
  `toDate()` reads it and `setDate` writes it in the short form of the system's locale with the year
  in four digits, or in the application's `pattern`, and the ISO form is read too. A calendar icon
  or Alt+Down opens JavaFX's calendar in the theme's look, `min` and `max` grey out its days, and
  `getExampleText()` is a date in the field's format for a message or a help text. Style classes
  `form-date-input` and `form-date-calendar`.
- `FormField.help`: a text in Markdown that says what the field means, behind an icon at the label.
  It shows under the field, or above it where the screen ends, while the mouse rests on the icon,
  and stays open after a click on the icon or F1 in the input until Escape, which an open help uses
  up, or a click elsewhere. Where the screen has no room for all of it, it scrolls. Its links go to
  `onHelpLinkAction`, a screen reader reads it with the input, and the icon's accessible text is
  `helpIconText`. Style classes `form-field-help` (`:showing`), `form-help-popup` and
  `form-help-scroll`.
- `FormField.labelVisible` and `FormEntry.hideLabel()`: no label above a control with headings of
  its own. The label still names it in the form and for a screen reader.
- `Form`, a whole form for one record. An application describes its fields once and opens a record
  in it (`open`, `openNew`). The form lays them out in sections of six columns (`addSection`,
  `FormSection`), each an entry with a typed value (`FormEntry`, other types through a
  `FormConverter`), and says in its footer what was changed. *Discard* brings back what was saved,
  *Save* asks a handler that may answer from any thread (`setOnSave`). Ctrl+S saves from every
  field, or is a command of the window (`registerCommands`), and Enter saves nothing by mistake.
  `isNewRecord()` tells whether the record is new and not saved yet, such as for a password that
  only a new user has to have. `FormTexts` holds the texts for all forms of an application.
- `Form`: a section has a Markdown text beside its fields, a field its help behind an icon
  (`FormEntry.help`), and the links of both go to one handler (`setOnLinkAction`). The fields scroll
  above the footer. In a narrow place the text goes above the fields and the fields go one below the
  other, and the focus and the place the reader scrolled to stay. A section can fold to a line that
  says what it holds (`FormSection.foldable`).
- `Form`: rules stand at the fields (`FormEntry.required`, `requiredWhen`, `error`, `warning`), and
  the form decides when the reader hears of them: once they left a changed field, and of all at once
  by *Save*, which with an error stores nothing and lists the fields to put right above the buttons,
  each a link. A field can show only while a condition holds (`showWhen`), and say what the
  application did to it (`note`). A rule or a converter that throws is logged, in a form with a
  `PasswordInput` without the words of the exception, and costs the reader nothing of what they
  typed.
- `Form`: tabs for more fields than one page takes (`addTab`, `FormTab`), all one record with one
  *Save*. Each shows the most urgent of what is to do on it, and Ctrl+Page Down and Ctrl+Tab go
  round them, back to the field one was in there.
- `Form`: what the server answers (`FormAnswer`) shows above the buttons or at the fields it is
  about. `failed(entry, message)` and `and(entry, message)` name the fields, `and(text)` adds what
  the form has no field for, and `cancelled()` says that the reader thought better of it.
  `FormAnswer.withValues(step)` sets what the application learnt as it stored the record, such as
  the number a server gave it or a password field that is emptied: it is saved already and no change
  of the reader's. `addAction` adds a button of the application's own, such as *Send a test mail*,
  which is asked and answered like *Save* but stores nothing (`FormAction`), and may need the fields
  of some tabs only.
- `Form`: `leave(next)` is the one call before another record or the closing of the window. With
  changes it asks *Save the changes?* (`LeaveQuestion`, which an application can replace) and goes
  on once nothing is lost. `requestFocus()` puts the cursor into the first field of a record just
  opened, and later into the field the reader was in last.
- `Form`: variables of the application in place of typed values. `getVariables()` takes them, each a
  `FormVariable` with a `FormVariableType` and its current value, and a field with
  `FormEntry.bindable()` offers those that fit its input. The record then holds the name
  (`getVariable`, `setVariable`). Under the field stands the variable's current value, a schedule
  also in words, and what the rules say about it is a warning. A variable that is gone is an error
  as the record opens. A secret that comes with a value is refused, so a form never holds one.
- `Form`: `setReadOnly(true)` shows a record to a reader who may not change it, without *Save* and
  *Discard*, and `FormEntry.setReadOnly(true)` keeps a single field from a change.
- `Form`: without its footer (`setFooterVisible(false)`) it is for settings that take effect at
  once. `setOnApplied` hears of each right value as the reader leaves the field or chooses.
- `FormDialog`, a `Form` in a themed window of its own, such as *New user*: *Cancel* in place of
  *Discard*, a main button with a text of its own, and the cursor in the first field. It closes once
  the record is saved, and `showAndWait()` says whether it was. *Cancel* closes at once, Escape and
  the window's close button ask when something was typed. A read-only form has *Close* in place of
  both buttons, and one without its footer has none. `FormTexts` has the texts of *Cancel* and
  *Close*.
- `NodeInput`, which makes a form input of any other control, such as a `TwinColumnSelector`: from
  the control, a property with its value and, where it is not the first, the part that takes the
  focus. An error and a warning draw a frame around the control, read-only disables it unless the
  application has it otherwise (`disabledWhenReadOnly`), and it cannot be bound to a variable. Style
  class `form-node-input`.
- A list, a set or a map as the value of a `FormEntry`: it counts by what is in it, an empty one is
  nothing, the application sets and gets copies, and an observable one that the control keeps is
  changed in place.
- `SideBarTab.badge`, a count on the tab's stripe button, and `SideBar.menuButtonVisible`, which
  leaves out the header's menu button.
- `SideBarAction` in `SideBar.getActions()`: a button at the foot of the stripe, below the tabs,
  that runs an action of the application and never becomes the selected tab, made from a
  `Runnable` or from a `Command`, whose key its tooltip names; a hidden action takes no room.
- `MarkdownView.fitToContent`: the view sizes itself to its text, without scroll bars; a code
  block's copy button covers no code.
- `MarkdownView.keepLineBreaks`: a single line break in a paragraph shows as a line break, as in a
  chat, instead of a space.
- A chat, package `org.karthu.fx.chat`: `ChatList`, the reader's conversations for a side bar tab,
  and `ChatView`, one conversation, both on a `ChatModel` that the application fills; every text,
  unit and time pattern in `ChatTexts`.
- `ChatList`: unread counts, presence, a search, the reader's own folders (`ChatLayout`), the
  switch *Show me online*, and its own key in the window's list of keys (`registerCommands`). A
  title too long for a narrow side bar stays on one line, cut with an ellipsis, the row's tooltip
  showing the whole title, and the unread badge keeps its count.
- `ChatView`: messages as Markdown cards with their line breaks as typed, an input for text and
  code, older messages as the reader scrolls up, and deleting and copying a message.
- `ChatView`: files sent and saved with their progress, and a tab of the room's files. A file the
  reader sends stands among the messages at the time they sent it, and what others write
  meanwhile goes below it; once sent, it keeps that place while the view shows the room, when the
  application gives its message the upload's `ChatFile`.
- `ChatView`: files attached before they are sent. The paperclip, a drop, *Share a file* and a
  paste put them in a strip above the text, *3 files to send*, a tile per file with its type's
  icon, or an image's thumbnail, its short name and an × that takes it back; above
  `groupTileLimit` the strip shows *Show all 22 files*, as a group's entry does. *Remove all* in its
  head and Escape in the text take every file back, Delete or Backspace the file whose tile has
  the focus; the tiles are in the tab order, and the keys are the view's fixed commands
  `<prefix>.remove.all.attached` and `<prefix>.remove.attached`. The files belong to the room's
  draft. Enter or the paper plane sends the text first, then all attached files to `onSendFiles`
  in one call, also with a blank text; when the text fails, both stay. In *Secret* the strip is
  disabled and its files wait, since a secret goes alone, and a drop, the paperclip, its menu's
  entries and *Share a file* attach nothing and call no source, the input saying why
  (`ChatTexts.filesNotInSecretText`). The strip's texts are
  `ChatTexts.attachedFileText`, `attachedFilesText`, `removeAttachedText` and
  `removeAllAttachedText`.
- `ChatView`: files copied in a file manager and images, such as a screenshot, paste into the
  input. Ctrl+V (Cmd+V on the Mac), Shift+Insert and *Paste* in the text's context menu attach
  them, the folders left out and named under the input, and paste a text as before; files win
  over the paths a file manager adds as text, and text over the picture an office program adds to
  it. Ctrl+Shift+V pastes what Ctrl+V passed over, the view's fixed command `<prefix>.paste.other`
  (`ChatTexts.pasteOtherCommandText`). A pasted image becomes a PNG file in a temp folder of the
  view, named after the moment of the paste, *Image 2026-12-21 15.36.38.png*
  (`ChatTexts.pastedImageText`), attached once written, or, when it cannot be written, not
  attached, the input saying so (`ChatTexts.imageNotPastedText`); taken back before sending it is
  deleted, sent it stays until the program ends. The text's context menu is the view's own, so
  that its *Paste* also takes files and images: its entries, JavaFX's *Undo* to *Select all*, are
  `ChatTexts` too (`inputUndoText` to `inputSelectAllText`), translated with the others. Pasted files and images reach `onSendFiles` as dropped files do. In *Secret*
  and in a room with a notice nothing pasted is attached, and the input says why
  (`ChatTexts.filesNotInSecretText`, `nothingToThisRoomText`); a text pastes as before, and the
  secret's label takes plain text only.
- `ChatView`: files another device uploads, each as a card with its progress on the sender's side,
  among the messages at the time the upload was announced (`ChatRoom.arrivingFiles`,
  `ChatArrivingFile`).
- `ChatView`: the files of one send as one entry, for the sender and for every member, where its
  first file stands, which keeps its place as the others join it. The application gives the files
  of one send a shared `ChatFileGroup`, an id and the number of files, and carries it with each
  file's message (`ChatFile.getGroup`); files without a group show one by one, as before. The
  entry's header says *Sending 22 files* with the files sent (*3/22*), *22 files sent* on every
  device of the sender, or *3 of 22 files* for the members, over a bar of all files; a tile per
  file shows its type's icon, its name shortened in the middle, a small bar and a mark for done,
  failed or cancelled.
- `ChatView.groupTileLimit`, 6 by default: a send of more files stays a compact entry, its header,
  for the sender the line of the file that goes now, and *Show all 22 files*, which unfolds the
  tiles in an area of at most three rows that scrolls. A search hit in the name of a group's file
  brings the entry into view, unfolded, with the file's tile marked.
- `ChatView`: a group's actions go through the handlers of single files, once per file, so the
  application adds none. A tile offers what a file's card offers, the first action as a button
  under the pointer and all of them in its context menu, for the sender's own sent file also
  *Delete*. The header offers *Cancel all* and *Retry the files not sent* (`onCancel`,
  `onRetry`), and *Save all...*, which asks for a folder once, or goes straight into the room's
  folder when the room saves into its folder, and calls `onSave` per file under a free name
  (*Photo (2).jpg*). The entry's context menu, from a right click, the menu key or Shift+F10,
  holds these, *Show all files* and *Delete all*, which asks once, *Delete these 3 files for
  everyone?*, and calls `onDelete` per message; the trash beside the sender's entry does the same,
  and a tile of the sender's sent file shows a trash of its own on its top left corner under the
  pointer, which deletes as a message's trash does (`chat-file-tile-delete`). A file not sent stays in the group in red with *Try
  again* and its close button, a group of which nothing was sent closes as a whole, a deleted file
  leaves the tiles and the header's count, and a group whose files are all deleted shows the
  placeholder of a deleted message.
- `ChatView`: the line *New messages* above a room's unread messages, counted as the host counts
  them, the reader's own and deleted messages left out and the files of one send as one message, so
  that the line stands above the send's entry when it is the oldest of them; it stays above a
  message the host replaces at its index.
- `ChatModel.readerReturns`: a window that comes back from the background tells the chat, and the
  view draws *New messages* above what arrived meanwhile, moving the list there only for a reader
  who was at the end.
- `ChatRoom.unreadBesidesMessages`: what a room's unread count holds besides its messages, such as
  an invitation or the reader's removal, which the list counts and the line *New messages* leaves
  out, so that the line never stands above a message the reader read long ago.
- `ChatView`: a notice while the connection is lost, a search in the conversation, and keys for
  the search and the tabs (`registerCommands`), which also lists the view's own keys.
- `ChatView`: a room's lines between the messages by time, a text and a time without an author,
  such as who joined (`ChatRoom.lines`, `ChatLine`).
- `ChatView`: the application's note on a message, verified or not, such as a hint about its
  time, shown by a small icon beside the message's time with the note in its tooltip, and on a
  message that is not verified also in the tooltip of *Not verified*, after the verification
  note; and a line's note, such as the reason behind it, as the line's tooltip
  (`ChatMessage.note`, `ChatLine.note`).
- `ChatView`: a room's notice in the input's place, the application's text with its actions such as
  *Accept* and *Decline*, while the reader sends nothing into the room (`ChatRoom.notice`,
  `ChatNotice`, `ChatAction`).
- `ChatList`: a room's mark after its title, the application's word for its state, such as
  *Invitation* (`ChatRoom.mark`).
- `ChatView`: the members and the room's actions in a room's settings dialog, the application's
  members, invitations, states and actions (`ChatRoom.memberLines`, `ChatRoom.roomActions`,
  `ChatMemberLine`), with actions that confirm first, in the danger colour for a destructive one,
  or ask for a name or persons (`ChatAction.Confirm`, `AskName`, `AskPersons`). Every action
  returns a `CompletionStage`, and the buttons it was chosen from wait until it completes. The
  actions apply at once; a dialog without the save setting has one button, *Close*, and the dialog
  closes when its room is no longer open or has nothing left to show.
- `ChatList`: *New room*, a header button, an entry of the rooms' context menus and of the menu
  below the rows, and a command, registered while `onNewRoom` is set, whose dialog asks the name and
  the persons to invite (`onNewRoom`, `getNewRoomPersons`), and a room's actions in its context
  menu, such as *Remove from list* for a room that ended for the reader (`ChatRoom.listActions`).
- `ChatView`: secrets, such as a password, as a message's content beside a Markdown text
  (`ChatMessage.content`, `ChatContent.Text`, `ChatContent.Secret`): the card shows the label,
  eight stars and *Show*, which reveals the value for the view's `secretShowTime`; *Show* and the
  copy button keep their place through a reveal and the countdown; the search finds the label,
  never the value, and the context menu offers no *Copy text* for it.
- `ChatView`: a secret's copy button and *Copy secret* put its value on the clipboard with the
  marks that keep it out of the clipboard histories of Windows and KDE, count down on the button,
  and clear the clipboard after the view's `secretClipboardTime` and when the window of the copy
  is hidden, also after the view left it, if it still holds the value.
- `ChatView`: the input's mode *Secret*, offered while `onSendSecret` is set: a label, a masked
  value of several lines with an eye that shows it, and a switch that trims the value's ends; the
  value never goes to the clipboard, and each room keeps its secret's draft in memory.
- `ChatView.concealSecrets()`: hides every revealed secret at once, masks the value of a secret
  being written again, and clears the clipboard while it holds a secret the view copied, for an
  application whose window locks.
- `ChatView.onTyping`: the view reports the reader's typing in the open room for the application
  to pass on to its backend, `true` when the reader starts writing, in *Text*, *Code* and *Secret*
  alike, and every 3 seconds while the reader goes on, `false` when the reader makes the input
  blank, opens another room, changes nothing for 5 seconds or switches *Show me online* off; a text
  of spaces only is blank, as it can never become a message, and a send ends the typing without
  `false`. Nothing goes in the personal room, while *Show me online* is off, for a draft the view
  puts back or for attached files. The times are the library's, not settings.
- `ChatView`: the row under the input cuts off no text in a narrow chat: the key hint hides
  first, then the modes show their icons only, their texts as tooltips.
- `ChatView`: further sources of files at the paperclip, such as the files the application's
  backend keeps already (`getFileSources`, `ChatFileSource`): with one, the paperclip opens a
  menu, *From this computer...* first (`ChatTexts.fromThisComputerText`), then the application's
  entries, each of which hands the open room to the application's own dialog; without, the
  paperclip chooses files of the computer at once, as before.
- The showcase: a page for the chat.
- `ChatSound` and `ChatSoundPlayer`: the sounds a chat plays when a message arrives, eight of them
  shipped with the library and named in `ChatTexts` (`ChatSound.standard`), and a player of the
  application's own in place of the standard one. The eight are *Ping*, *Bell*, *Knock* and
  *Drop*, each followed by its long version, which plays it twice in a row, three times a second
  apart, for a reader who would miss one short sound. The standard player plays WAV files in PCM
  and MP3 files, MP3 on Linux only where the system has FFmpeg's libavcodec, and a file the system
  cannot decode stays silent. It plays one sound at a time, so a sound that starts stops the one
  still playing, and for at most five seconds, so a song a reader chose stops after five seconds,
  and it keeps one clip per sound id, so a sound whose file changed is loaded anew. The library
  now requires `javafx.media` statically: an application that leaves it off the module path hears
  nothing and needs nothing of it.
- `ChatModel`: a chat plays its notification sound when something new arrives in it, also while the
  reader is in another tab and no chat view is in a window. `ChatModel.sounds` is the switch of the
  feature, empty by default, so nothing plays until an application fills it; `ChatModel.soundsOff`
  is the reader's one switch over all rooms, and `ChatRoom.notificationSound` and `ChatRoom.volume`
  are the room's own, which the host stores per device as it stores the save setting. A room's
  rising unread count plays its sound, so a chat the reader is looking at stays silent by itself, a
  room brings what it already has into the model in silence, and a burst of messages plays once.
- `ChatView`: the reader chooses a chat's sound and its volume in the dialog behind the gear,
  under *Save files*, while the model has sounds. Choosing plays the sound, and so does a changed
  volume, once, after a drag, a click on the slider's track or a key, so the choice is made by
  ear on a plain slider without a scale, and *OK* writes it into the chat as it writes the save
  setting. A chat whose reader chose no sound keeps none while the dropdown is untouched, so it
  plays on with the first of the model's sounds. The gear appears for the sound setting alone in a
  view that saves no files.
- `ChatList`: the switch *All sounds off* under *Show me online*, bound to `ChatModel.soundsOff`,
  while the model has sounds. It leaves every chat's own sound as it is, so turning the sounds back
  on brings them all back as they were, and the connection does not disable it.
- `MarkdownView`: Pascal code colours (`pascal`, `delphi`, `objectpascal`, `lazarus`, `pas`), in
  the colours of the editor of Lazarus and its reserved words bold, which reach Pascal's blocks
  alone, through their own tokens `-fx-code-pascal-*-color`. `ChatView` offers Pascal for code.
- `MarkdownView`: a coloured code block carries the class `code-language-` and its language's
  first name, such as `code-language-java`, so a stylesheet colours one language apart.
- `ChatPerson`, made as `new ChatPerson(id, displayName)`: the display name shows on cards and in
  headers, and the tooltip over it shows the display name and below it the person name, the id,
  so that two people of the same display name stay apart (`ChatTexts.personTooltipText`, `{0}`
  the display name, `{1}` the id). `ChatPerson.color`: the colour a person chose for her circle,
  which fills every circle of hers in the list, the conversation, the header and the reader's bar,
  the same in both appearances, with near-black initials on a light colour and white ones on a
  dark colour; null keeps the automatic colour of her id.
- `ChatView`: Shift and a click on the trash deletes the reader's message at once, without the
  question, through `onDelete`; a plain click and the context menu's *Delete* still ask. The
  trash's tooltip names the Shift click in a second line (`ChatTexts.deleteAtOnceHintText`).
- `ChatLayout.withUnplacedRoomsIn`: puts every given room the layout does not name into a
  top-level folder of the given name, made unfolded when missing, and leaves the rooms the reader
  placed where they are, so that an application files new rooms of a kind, such as direct
  conversations, into a folder of their own.
- `ChatList.soundsSwitchVisible`: false hides the row of *All sounds off* in the reader's bar, for
  an application that offers the switch in its settings; it shows by default.
- `ColumnFit`: columns of a `TableView` that open as wide as their header and their first rows,
  never narrower than the header, each resizable, with the rest of the width shared across all
  columns so that the table fills it; `refit` fits them afresh for other content, forgetting what
  the reader dragged. A table laid out on a hidden page, such as a tab not chosen, fits when it
  shows, to the rows it has then; until the reader drags a column, a row that arrives or grows
  past its column fits them again.
- `IconButtons.decorate`: makes a button the theme's icon button, the icon only, with the action's
  text as its tooltip and accessible text.
- `ChatView`: a file's card in the conversation and the tab *Files* show a file's actions as the
  same icons, *Save* `download`, *Open* `box-arrow-up-right`, *Show in folder* `folder2-open`,
  *Cancel* `x` and *Try again* `arrow-clockwise`, with their texts as tooltips and for a screen
  reader, and *Share a file* above the table is an icon `upload` alike. The table's columns fit
  their headers and the room's files with every room, and again when a file's state grows, as while
  it is saved, until the reader drags a column; each can be dragged, and the table fills its width.
  `ChatFileAction` gives an application's own table of files the same icon buttons.
- `SystemFiles`: opens a local file with the program the system assigns to it, or a folder in the
  file manager, and shows a file selected in the file manager, Explorer with `/select` on Windows,
  started by its full path in the Windows folder, never from the current folder, the file manager
  over D-Bus with `xdg-open` on the folder as the fallback on Linux, the host services elsewhere;
  off the JavaFX Application Thread, a failure reported through the returned stage. The chat's
  samples use it for *Open* and *Show in folder* in place of `showDocument`, which may open a
  file's path in the browser.
- `ChatRoom.getTyping()`: the people writing in a room right now, which the application fills from
  its backend. `ChatView` shows the open room's, in a group and in a direct conversation alike, as
  a bubble at the end of the conversation, between the last message and the input, where the
  reader looks while writing: the avatars of the first three writers, three pulsing dots and *Anna
  is typing*, *Anna and Ben are typing*, *Anna, Ben and Carl are typing* or *Several people are
  typing* (`ChatTexts.typingOneText` to `typingSeveralText`). The header stays as it is. Never the
  reader, nothing in the personal conversation; the input does not move, and the newest message
  stays in view.
- `ChatReplyTo` and `ChatMessage.replyTo`: the message a reply answers, by its number and, where
  the application's server sends it along, the original itself. `ChatView` shows a quote of the
  original at the top of the reply's bubble: a stripe in the author's avatar colour, the author's
  name and up to two lines of the original, cut off with an ellipsis, a secret by its label, a
  file by its name and an image alone by its alternative text, never a secret's value. The original
  loaded in the room wins over the application's copy, so a deletion shows at once and a page of
  older messages fills a quote in;
  without either it says *Reply to an older message*. Read as *Reply to Anna: ...*, not counted by
  the search. The texts are `ChatTexts.quoteDeletedText`, `quoteOlderText` and
  `quoteAccessibleText`, the style classes `chat-quote` and its parts, the text's colour the theme
  token `-fx-chat-quote-text-color`, a step darker than the secondary text in Nebula Light.
- `ChatView`: a click on a reply's quote jumps to the original, into the middle of the list unless
  it is in view, and its bubble flashes (`:flash`); the next key in the list goes on from the
  original. An original that is not loaded makes the view load older pages one by one through
  `onLoadOlder` until it is there; Escape, scrolling, any key or mouse press in the list, another
  room or a new jump end the loading, and a quote whose original is not there once the room has
  nothing older says *Message not found* (`ChatTexts.quoteNotFoundText`).
- `ChatReaction` and `ChatMessage.getReactions()`: the reaction each person gave a message, a heart,
  a thumbs-up or a thumbs-down with a fixed id (`ChatReaction.byId`), which the application fills
  from its backend. `ChatView` shows them as chips at the bottom of the bubble, one per reaction
  given, always in that order, with the icon in its colour and the count, the reader's own in the
  accent colour, and who reacted in the tooltip, *you* first, at most ten names, then *and 3 more*;
  not in the tab order, read as *Heart, 2: you and Anna*. None on a deleted or unreadable message,
  a group of files or in the personal conversation. The texts are `ChatTexts.heartText` to
  `thumbsDownText` and the `reaction...Text`s, the icons' colours the theme tokens
  `-fx-chat-reaction-heart-color` and `-fx-chat-reaction-thumbs-color`, the thumbs a darker amber
  in Nebula Light.
- `ChatView.onReact`: the reader gives, changes and takes back their reaction to a message, by a
  click on a chip, on another's to give that reaction and on their own to take it back, or by
  *Heart*, *Thumbs up* and *Thumbs down* at the top of the card's context menu and of its text's
  menu, the current one checked. The view hands the application the reader's new reaction, or
  null, and writes no map. Offered on a single message's card that is readable and not deleted,
  outside the personal conversation, while the reader may send into the room; the chips are then
  `:offered`, and their tooltip says *Click to add yours* or *Click to take yours back*
  (`ChatTexts.reactionAddText`, `reactionTakeBackText`).
- `ChatView`: a bar beside a message's bubble holds *Heart*, *Thumbs up* and *Thumbs down* while the
  pointer is on the card or the card has the keyboard focus and the message offers reacting, the
  reader's current one marked, so that a reaction is one click where the pointer is. It stands
  towards the middle of the list, beyond the trash of the reader's own message, and above the
  bubble's corner where there is no room beside it, clear of the name and time above the bubble,
  or at its bottom corner at the list's upper edge and where a narrow view leaves no room beside
  the name and time, over the rows around it without moving them. Style classes
  `chat-message-bar` and `chat-message-bar-button`, `:mine` for the reader's reaction.
- `ChatView.onReply` and `ChatReply`: the reader replies to a message by ↩ in the bar beside the
  bubble or *Reply* at the top of its context menus, offered by the rule of reacting. A bar above
  the input says *Reply to Anna* with the original's first line and ✕; Escape or ✕ cancels it and
  keeps the text, and it waits in the room's draft. A text or a secret sent then goes to `onReply`
  with the room and the original, in place of `onSend` or `onSendSecret`, with the same stage;
  attached files go to `onSendFiles` as before, without the reply. The texts are
  `ChatTexts.replyText`, `replyToText` and `cancelReplyText`, the style classes `chat-reply-bar`
  and its parts, its first line in `-fx-chat-quote-text-color` as a quote's text, and
  `chat-message-bar-reply-icon` for ↩.
- Chat: important messages. `ChatMessage.importance`, a new `ChatImportance` of the people asked to
  read the message and the people who read it, which the application fills from its backend, shows
  as a sign at the bottom of the bubble, also of a group of files: *Important · Read by 2 of 4*,
  with one person asked *Important* and then *Important · Read*, and who read it and who did not yet
  in its tooltip. `ChatView.onMarkImportant` offers *Mark as important*, and *Remove important mark*
  on an important message, at the reader's own messages in the bar beside the bubble and in the
  context menus, a group of files in its menu and in its tiles', while the reader may send; it gets
  the message and whether it is to be important. While a message waits for the reader to read it, a
  bar above the input shows the oldest one, a click on it jumps to it, and *Mark as read* hands it
  to `ChatView.onImportantRead`; the conversation's row in the `ChatList`, or the folded folder it
  lies in, shows an exclamation sign beside its title, with the tooltip *Important messages*, apart
  from the unread number. The view changes nothing by itself, and a mark raises no unread count. The
  texts are the `ChatTexts.important...Text`s, `markImportantText`, `removeImportantMarkText` and
  `markImportantReadText`, the style classes `chat-important` with its `chat-important-icon`,
  `chat-message-bar-important-icon`, `chat-important-bar` and its parts, and `chat-list-important`.
- Chat: ringing a conversation. `ChatView.onRing` puts a bell in the header of every open room,
  before the gear, out of the tab order, read as *Ring*, enabled while the reader may send; a click,
  or the command *Ring* (`<prefix>.ring`, without a key), hands the room to the application, and a
  stage that fails leaves the bell as it was. While `ChatRoom.outgoingRing` holds the reader's ring
  that runs there, the bell shows a crossed bell and reads *End ring*, which goes to
  `ChatView.onEndRing`; after the reader's ring ends it rests for 30 seconds, but not after a ring
  from another device, nor after a ring the application set later than 30 seconds after the stage
  succeeded. A ring is a message whose content is the new `ChatContent.Ring`: the view shows it as a
  narrow line in the middle, a bell, *Anna rang* or *You rang*, its time and the answers of
  `ChatMessage.getRingAnswers()`, a person's `ChatRingAnswer` (`COMING`, `NOT_NOW`, `STOPPED`, with
  fixed ids and `byId`), each after a dot, as *· Ben is coming · Carl: not now · You are coming*;
  `STOPPED` shows nothing. Its context menu offers *Delete* alone, and the search passes over it; a
  reply's quote of a ring shows the bell and *Ring*. The texts are `ChatTexts.ringText`,
  `endRingText`, `ringLineText`, `ringLineYouText`, `ringLineAccessibleText`, the
  `ringAnswer...Text`s and `ringQuoteText`, the style classes `chat-ring-button` (`:ringing`) and
  `chat-ring-line` with their parts.
- Chat: being rung. The model's `ringings` hold what rings for the reader now, each a
  `ChatRinging` of a room, the ring's message, its caller, its kind (`INCOMING`, or `OWN` for the
  reader's ring from another device, with that device's name) and a `missed` property the
  application sets once the ring's time is up. The new `ChatRingBar`, made for a `ChatView` and
  placed by the application above its window, is hidden while nothing rings and shows a row per
  ringing with the caller's avatar: *Anna is ringing*, *Anna is ringing in Family*, with *Go to
  chat* and *Not now*; *You are ringing from PC* with *Stop*; *Missed: Anna rang at 14:03* with
  *Go to chat* and a close button. `ChatView.onRingAnswer` gets every answer: *Go to chat* opens
  the room and answers `COMING`, *Not now* `NOT_NOW`, *Stop* `STOPPED`, and opening a room in any
  other way answers its ringings, but not those of the room that was open when they came; a missed
  ringing is dropped with null. `ChatRingBar.onGoToChat` hears each *Go to chat* of the bar after
  that, so that an application whose chat is one page among others brings it to the front. The
  texts are the `ChatTexts.ringBar...Text`s, the style classes `chat-ring-bar` and
  `chat-ring-bar-row` (`:own`, `:missed`) with their parts.
- Chat: the ring tone. While something rings for the reader that is not missed, the model is
  connected and `ChatModel.ringMuted` is off, the model has its sound player repeat
  `ChatModel.ringSound`, the shipped *Ring* (`ChatSound.ring(ChatTexts)`, two short rattling
  bursts of a telephone, none of the standard sounds), at `ringVolume` (0.5) with a pause of 1.5
  seconds, one repetition for all ringings; a new tone rings at once, a new volume from the next
  play. Meanwhile no notification sound plays, and an arriving ring, whose message the application
  adds before it raises the room's unread count, plays none, while an older ring keeps no later
  rise quiet. *All sounds off* and a room's *No sound* leave ringing alone. `ChatSoundPlayer`
  gains `repeat(ChatSound, double, Duration)` and `stopRepeating()`, whose defaults play once and
  do nothing; the standard player repeats until stopped, each play at most five seconds, a repeat
  of the same sound keeps it going with the new volume from the next play, and a sound played
  meanwhile plays, the repetition going on after it and its end leaving that sound alone.
- `WindowState.forContent`: the state of a new window from the size of its content, when nothing
  is kept. Content and a frame allowance of 16 by 40 that fit the primary screen's usable area
  open at that size in its middle; otherwise the window opens maximized there, *Restore* giving
  90 % of the usable area in its middle.
- `WindowState.fittedToScreens`: the state `applyTo` applies, with the normal bounds of a window
  it maximizes.
- `WindowStateTracker`: follows a stage after `WindowState.applyTo` and keeps its state with the
  size and place before maximizing or minimizing, so that *Restore* returns to them after a
  restart too. It hands the state over once the window has rested for half a second after a
  move, a resize or a change of maximized, not during a drag, gives it at any time for the close
  (`getState`), and can be stopped. The agent guide's start of an application and the showcase
  use it.
- `MarkdownView` and the messages of `ChatView`: common emojis show as small coloured drawings, the
  same on every system, and are selected, copied and searched as characters. So do a typed smiley
  such as `:-)` (`convertSmileys`) and a name such as `:rocket:` (`convertEmojiNames`), both on by
  default. The set and how to add to it: `docs/emojis.md`.
- `ChatView`: a reply's quote and the reply bar show the emojis as the messages do, never cut in two.
- `ChatView`: an emoji picker. The smiley right of the paperclip opens a list of every emoji of
  `docs/emojis.md` above it, each with its drawing, its names (in colons while `convertEmojiNames`
  is on) and its smileys (while `convertSmileys` is on); its search keeps the emojis a part of whose
  names or smileys it is, case ignored, `:roc` finding `:rocket:`, and Enter or a double click puts
  the emoji's character into the text at the caret, as typed. The emojis inserted last stand on top,
  at most 8, a thin line under them: `ChatModel.getRecentEmojis()`, their characters, which the
  picker writes and the application fills at start and stores. With `registerCommands`, *Insert
  emoji* (`<prefix>.emoji`, `ChatTexts.insertEmojiCommandText`) on Ctrl+Shift+E opens it from the
  keyboard, its key in the window's list of keys and in the smiley's tooltip. It is off in *Secret*;
  `emojiPicker`, on by default, leaves it out. Its texts are `ChatTexts.emojiText`,
  `emojiSearchPromptText` and `noEmojiFoundText`.
- `InterfaceScale`: one scale for the whole interface, from 50 to 300 %. Every window the theme was
  applied to shows at it, with its menus, lists, tooltips and dialogs, and takes a change at once.
  `setScale` sets it, `getSteps`, `larger`, `smaller` and `reset` go by steps, and
  `registerCommands` adds *Larger*, *Smaller* and *100 %* to an application's commands on Ctrl with
  plus, minus and 0. While the scale is not 1.0, `scene.getRoot()` is a region of the library, and
  `InterfaceScale.getRoot(scene)` gives the application's own root. Without a scale nothing changes.
  At a scale a menu or a list longer than the screen scrolls to its last entry, one that fits shows
  them all, popups stay on the screen, a `ChoiceBox` opens with its selected entry at the box, and
  the images and table lines of `MarkdownView` lie on whole pixels of the screen. Its image window
  scales its bar and keeps 100 % at one image pixel on one screen pixel.

### Changed

- `MarkdownView` renders only what a new text changed: a block, a list item or a quoted block
  that `setMarkdown`, `updateMarkdown` or the text property bring unchanged keeps its nodes, also
  below lines that were added or removed, so a character typed into a long document, or a file
  read again after a small change, no longer builds and styles the whole document again. A table
  and an image are rendered anew, as before.
- `WindowState.applyTo` places every window wholly on a screen's usable area, the screen that
  holds most of it: a window that reaches past its edges moves just far enough in, one larger than
  the screen opens maximized there with 90 % of it as the size *Restore* returns to, and one on no
  screen opens as large as it was in the middle of the primary screen, maximized where it is
  larger. A kept window whose title bar could be grabbed used to stay where it was, past the
  edges, and `DEFAULT` reached past a screen of 1024 x 768, where it now opens maximized. A window
  kept as maximized opens maximized with its normal bounds placed by the same rules. The few
  pixels Windows reports outside the screen around a window at its edge, snapped or maximized
  move nothing. On a stage that is showing maximized, `applyTo` un-maximizes it before it sets
  the bounds, and maximizes it again where the state says so.
- `CustomDialog` still opens over its owner's middle when the application sets `setOnShown` on its
  stage, which used to replace that.
- Chat: the docs and the JavaDoc call the sound of an arriving message its *notification sound*
  and say a chat *plays* it, where they said a chat *rings*: *ring* is kept for ringing a
  conversation. No name of the API changes, and the sounds play as before.
- `MarkdownView` and `ChatView`: `:-)`, `<3` and `:rocket:` in an existing text show as emojis now,
  except in code; `setConvertSmileys(false)` and `setConvertEmojiNames(false)` turn it off.
- After the user chose a variable for a form input in the binding list, or removed it there, the
  focus is in the input, as after the chip's `×`. Before, it stayed on the `{}` icon or wherever it
  was.
- The days a JavaFX `DatePicker` disables in its calendar, such as by its `dayCellFactory`, are
  dimmed now. The theme had no look for them.

### Fixed

- The library's dialogs, also at 100 %: each opens at most as large as its screen's area for windows
  and wholly on it, so a long text wraps and the buttons can be reached. Its screen is the one that
  shows the most of its owner. One sized by its content takes its size from it each time it opens,
  and one wider than its content by its least size opens in the middle of its owner too.
- `MarkdownView`: no empty box behind an emoji without a drawing, such as ✏️, 👋🏽 or 1️⃣, and a
  double click takes one whole.
- The searches of `MarkdownView` and the search fields find an emoji in every skin tone.
- Chat: a new message no longer stays out of sight below the list for a reader at the end, nor the
  first unread one for a reader who returns, as happened at some heights of the window.
- Chat: a secret's card keeps its height while the countdown shows, in every font.
- Chat: Enter in *New room*, *Invite* and a room's settings presses the default button also while a
  person's check box or a save choice has the focus, instead of ticking or picking it.
- `SettingsDialog` shows the given title when no resource bundle holds it, not "Settings".
- The agent guide's settings sample stores only in `onApply`, not again after OK.
- `SettingsDialog`: the first change turns Apply on, and a change back turns it off.
- `SettingsDialog`: closing the window puts the values back, as Cancel does.
- `MarkdownView`: coloured code with a long line leaves no empty room below its lines.
- `MarkdownView`: the lines of a table and the pictures lie on whole pixels of the screen at every
  zoom, where they were blurred or uneven at some. Columns and rows differ by less than a pixel
  for it.
- `NavigationTree` in `SELECTION` mode folds a folder on the click, not on the press: a drag
  leaves it as it was.
- `CustomDialog`: closing a dialog shown again answers Cancel, not the earlier answer.
- A label in a `TreeView` cell keeps its own text colour in the theme.
- `WindowState.applyTo` opens a window whose stored place no screen shows, such as one closed
  while minimized on Windows at -32000, -32000, centred on the primary screen, and one of size 0
  with the default size, instead of out of sight with only its taskbar button.
- `ChatView` needs only the room of what it shows: the hidden page of the tabs, the room's header
  while no room is open and the frame of dragged files no longer make it higher than that, so a
  window around it can become lower. At its least height it keeps a message of one line in sight,
  and the frame of dragged files cuts at its edges what a low view has no room for.
- `ChatView`: a card that grows or shrinks in place, as when a message's text or note changes,
  keeps the newest message whole at the bottom for a reader who saw it there, instead of cutting
  it off, and never moves what a reader further up reads.
- A focused `ListView`, `TreeView`, `TableView` or `TreeTableView` in the theme paints its
  background only inside its bounds: no ring of the field colour outside its border, and no
  longer over the border of what lies beside it, such as a side panel's divider next to the
  list of a `ChatView` while one of its messages has the keyboard focus.
- The menu of a `SideBar` tab, the binding list of an input and the menu of `ChatView`'s paperclip
  open at their button every time. From the second time on they covered it where they open above
  it, as the first two do near the screen's lower edge, and those two stood beside it in an
  interface from right to left.
- `ChatList`: a room's title and a folder's name stand in the middle of their row, level with the
  avatar and the unread count, no longer about 5px above it.
- `ChatView` no longer throws a `NullPointerException` on the JavaFX Application Thread when the
  application takes a message out of its room from a listener of its own on the message, such as
  on its deletion.
- A bound form input takes the focus on a click on its chip, beside it or on the chip's `×` also in
  a `ScrollPane`, a `TabPane` or a `TitledPane`, which took it away, so Delete, Backspace and
  Ctrl+Space work right after the click. The press and its drag now end at the input, as a text
  field's do.
- A form input with an error or a warning shows the focus, in a ring in the accent colour around the
  state's border, instead of looking as without it.
- The suggestions of a `SuggestionInput` open above the field where the screen has no room below it,
  instead of over it, so the user keeps the field in sight. Where neither side has room for all its
  rows, the list ends with the screen and scrolls, and Page Up and Page Down move by the rows that
  show.

## [1.1.0-RC2] - 2026-12-08

The second release candidate of 1.1.0. Details of each component: `docs/components.md`.

### Added

- The light colour scheme Nebula Light beside Nebula Dark. `ThemeManager.setAppearance` chooses
  Light, Dark or System and switches every window while the application runs; Dark by default.
- The pseudo-classes `:light` and `:dark` on every themed root, and new colour tokens, listed in
  STYLEGUIDE.md with their values in both schemes.
- Commands and their keys, package `org.karthu.fx.command`: `CommandRegistry`, `Command`,
  `Shortcut`, `CommandContext`, and `ShortcutsDialog` and `ShortcutsEditor`, in which the user
  changes the keys.
- A side bar with a searchable navigation tree, package `org.karthu.fx.sidebar`: `SideBar`,
  `SideBarTab`, `NavigationTree`, `OpenMode` and `SideBarContent`.
- `MarkdownView` searches its text and tables, and `SearchInput.search(view)` connects a search
  field to it.
- `MarkdownView.updateMarkdown`, which shows a new version of the text and keeps the reading
  position.
- `MarkdownView`: task lists as check boxes, a left and a right margin, PowerShell code colours,
  the source line at the top and of the current match, and the application's own context menu
  entries.
- `SuggestionInput`: an optional chevron that opens and closes the list.
- `SettingsDialog`: a path setting, `SettingEntry.ofPath`.
- The showcase: a Light / Dark / System switch, and pages for the commands and the side bar.

### Changed

- The theme has a third stylesheet, `light.css`; a native image that lists its resources one by
  one names it too.
- The module requires `org.kordamp.ikonli.core` transitively.
- The showcase's navigation is a side bar with a searchable navigation tree.

### Fixed

- `SettingsDialog` no longer makes JavaFX log "Loop detected" warnings for its CSS.
- `MarkdownView` with many tables no longer keeps the application busy with endless layout passes.
- A selected `ToggleButton` no longer shows a strip of its colour below its border.

### Removed

- The theme's styles for the showcase's former list sidebar (`showcase-sidebar` and its siblings).

## [1.1.0-RC1] - 2026-11-14

The first version published to Maven Central.

### Added

- The theme Nebula Dark for the standard JavaFX controls, applied with `ThemeManager.apply(scene)`.
- Form inputs that look and behave alike: `TextInput`, `PasswordInput`, `NumberInput`,
  `ComboInput`, `EditableComboInput`, `TextAreaInput`, `PathInput` and `CronInput`, the form row
  `FormField` with its messages, and the binding of an input to a variable.
- `SearchInput`, which filters a list as the user types, and `SuggestionInput`, which proposes
  entries in a popup.
- `MarkdownView`: Markdown as themed JavaFX nodes, with GFM tables, coloured code blocks, images,
  text selection and zoom.
- `CustomDialog` for messages, questions and text prompts, and `SettingsDialog` with its model.
- The controls `ToggleSwitch`, `TwinColumnSelector` and `KeyValueEditor`.
- `ConfigService`, which keeps the window's place and the locale between runs.
- The showcase application, with a page for every component.
- A guide for coding agents that build with the library in another project
  (`docs/agent-guide.md`).
