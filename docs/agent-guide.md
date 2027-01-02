# Using karthu-fx in another project: a guide for coding agents

This page is written for an AI coding agent (and reads just as well for a person) that is asked to
build a JavaFX screen with karthu-fx components in **another** project. It says how to set the
library up, which rules to keep, which component to take for what, and shows a working sample for
each. Every sample on this page is compiled and run by the build
(`AgentGuideSamplesTest` in `karthu-fx-showcase`), so the code is what the library accepts.

Status: karthu-fx is under development (see the [README](../README.md)). An API may change from
one version to the next; this page describes the version of the repository it lies in.

## 1. Setup

Requirements: JDK 25, JavaFX 25, Maven.

```xml
<dependency>
    <groupId>org.karthu</groupId>
    <artifactId>karthu-fx-core</artifactId>
    <version>1.1.0-RC2</version>
</dependency>
```

Take the newest published version. The dependency brings JavaFX (`javafx-controls`,
`javafx-graphics`), Ikonli with the Bootstrap Icons pack and `slf4j-api`. It brings no logging
backend: the application adds its own SLF4J binding.

In a modular application, `module-info.java` needs:

```java
requires org.karthu.fx;
requires javafx.controls;
```

An application that names icons itself, such as the icons of a side bar's tabs, also requires
`org.kordamp.ikonli.bootstrapicons` (the icons) and, for an icon node of its own (`FontIcon`),
`org.kordamp.ikonli.javafx`.

An application whose chat is to make a sound adds the dependency `org.openjfx:javafx-media` and
`requires javafx.media;`. karthu-fx requires the module statically, so an application that leaves
it out needs nothing of it, and its chat stays silent. An application that lists the modules of its
runtime by hand, for `jlink` or an app image, names `javafx.media` there too, and one that lists
the resources of a native image names the sounds, which `docs/components.md` gives by path.

Only these packages are API. Anything else in the jar is internal and not exported:

| Package | Holds |
|---|---|
| `org.karthu.fx.theme` | `ThemeManager`, `Appearance` (from 1.1.0-RC2), `InterfaceScale` (from 1.1.0-RC3), `StageIcons` |
| `org.karthu.fx.form` | form inputs, the form row, search fields, a whole form (`Form`, from 1.1.0-RC3), also in a dialog (`FormDialog`, from 1.1.0-RC3) |
| `org.karthu.fx.markdown` | `MarkdownView` and what an application plugs into it |
| `org.karthu.fx.command` | `CommandRegistry`, `Command`, `Shortcut`, the `ShortcutsDialog` and `ShortcutsEditor` (from 1.1.0-RC2) |
| `org.karthu.fx.sidebar` | `SideBar`, `SideBarTab`, `NavigationTree`, `OpenMode`, `SideBarContent` (from 1.1.0-RC2), `SideBarAction` (from 1.1.0-RC3) |
| `org.karthu.fx.chat` | `ChatList`, `ChatView`, `ChatRingBar` and their `ChatModel` of people, rooms, messages and files (from 1.1.0-RC3) |
| `org.karthu.fx.dialog` | `CustomDialog` |
| `org.karthu.fx.settings` | settings dialog and its model |
| `org.karthu.fx.components` | `ToggleSwitch`, `TwinColumnSelector`, `KeyValueEditor` |
| `org.karthu.fx.config` | `ConfigService`, `AppConfig`, `WindowState`, `WindowStateTracker` (from 1.1.0-RC3) |
| `org.karthu.fx.services` | `BaseService` |

## 2. Rules

Keep these; most mistakes come from breaking one of them.

1. **Apply the theme to every `Scene`, before it is shown:** `ThemeManager.apply(scene)`. That
   includes every window and dialog the application builds itself. The library's own dialogs
   (`CustomDialog`, `FormDialog`, `SettingsDialog`) apply it themselves.
2. **Never load or copy the stylesheets yourself.** They are internal to the module; the only way
   in is `ThemeManager`.
3. **Do not hardcode colours or sizes.** Use the theme's tokens (`-fx-accent-color` and the
   others) and style classes, all listed in [`STYLEGUIDE.md`](../STYLEGUIDE.md). The style classes
   and pseudo-classes a component documents are a contract and safe to style against. The tokens
   have a value in both colour schemes; a colour the theme does not have is a token of the
   application's own with a value under `.root:light` and one under `.root:dark`.
4. **Choose the colour scheme through `ThemeManager.setAppearance`:** Light, Dark (the default) or
   System, once at start before the first window is shown and again whenever the user changes it.
   Every themed scene follows by itself: never apply the theme again or swap stylesheets for it.
   A colour set in code follows `ThemeManager.colorSchemeProperty()`, the scheme in effect, never
   the `Appearance`, since System says nothing about the colours.
5. **Use the standard JavaFX controls as they are.** `Button`, `TableView`, `TabPane` and the
   rest are themed. Do not wrap or restyle them to "match"; they already do.
6. **In a form, use the form inputs, each in a `FormField`.** Do not mix raw `TextField`s into a
   form built from `FormField`s: heights, frames and states would differ. For a record that is
   opened, changed and saved, take a `Form` (from 1.1.0-RC3), which makes the rows itself, and
   do not build the changed state, *Discard* and *Save* again around single rows.
7. **Only a `Form` checks values, and only by your rules.** An input and a single row never
   validate: the application checks the value and sets the messages of the row
   (`FormField.getMessages()`), which then colours the input. In a `Form` do neither: give the rules
   to the entries (`required()`, `error(...)`, `warning(...)`), and the form asks them, shows what
   they say and does not save while there is an error. `CronInput` checks its expression by itself,
   in a row and in a `Form`.
8. **A form input's value is what the user typed.** `NumberInput` keeps a text that is no number;
   read the number with `toNumber()`. `PathInput` keeps the text; read the path with `toPath()`.
   `DateInput` keeps the text; read the date with `toDate()`. In a `Form` read the `FormEntry`
   and not the input: its `getValue()` has the type already (a path with `FormConverter.path()`),
   and a text that cannot be read is an error without a rule of yours.
9. **The library stores nothing**, except `ConfigService` (window place and locale, Java
   Preferences) and a `DirectoryMemory` the application sets up. Settings, form values, the
   Markdown text, the colour scheme and the keys the user chose
   (`CommandRegistry.getChangedShortcuts()`) are the application's to keep.
10. **Every text a component shows is a property with an English default.** For another language,
    set the properties (`setPromptText`, `setAddText`, `setCopyText` and so on).
11. **JavaFX Application Thread only**, as with every JavaFX control.
12. **Create the components in code.** The showcase builds them in its controllers; that is the
    tested way.
13. **Search a Markdown view through a `SearchInput`** connected with `search(view)`, in the
    application's own bar beside the view. The field and the view's search text then stay equal,
    and the field counts the matches and goes through them; do not bind the view's search text
    yourself as well. The view takes no keys for its search: Ctrl+F and F3 are the application's
    to add, if it wants them.
14. **A new version of the shown Markdown text goes through `updateMarkdown`.** `setMarkdown`, and
    a binding of `markdownProperty()`, show another document, from the top. `updateMarkdown` keeps
    the reader's place and the pictures, as wanted when a changed file is read again; it throws
    while the text property is bound.
15. **Every key of the application goes through one `CommandRegistry` per window.** Register each
    command once, with an id, a name, a group, a default key and its action, and bind its menu
    items and buttons with `command.bind(...)`. Do not set an accelerator, an `onAction` or a
    disabled binding of a bound control yourself, and do not catch the application's keys in key
    handlers or scene accelerators beside the registry: the user's keys would not reach them.
16. **A key that holds only in a part of the window is a command of a `CommandContext`** on that
    part's node, not a key handler on the node. A key a component handles itself, such as Ctrl+C
    in a `MarkdownView`, is a fixed command without an action (`addFixedCommand`), so that the
    dialog shows it and finds a clash with it.
17. **A text that names a key is built from `shortcutDisplayTextProperty()`**, never written out
    (*Open (Ctrl+O)*), and leaves the key out while the text is empty, since the user may remove
    or change any key. Punctuation is a character, `Shortcut.of('+', Shortcut.Modifier.CTRL)`,
    never `KeyCode.PLUS`: the character runs on whichever key types it on the user's keyboard.
    A key on Ctrl+Alt, such as Ctrl+Alt+S, never runs while a text input has the focus, a default
    or one the user recorded, since AltGr arrives as Ctrl+Alt (function and navigation keys are
    the exception): a command that must run while the user types needs a key without Alt.
18. **Panels at the edge of a window are a `SideBar` with `SideBarTab`s, a tree in them a
    `NavigationTree`.** Do not build a collapsible panel, a tree with a search field of its own, or
    Expand All and Collapse All yourself. Give the tree the application's own `TreeItem`s: its
    open handler and its cells receive the application's values, also during a search, and the
    user's folding comes back after it. A button on the stripe that runs an action and opens no
    panel, such as *Lock*, is a `SideBarAction`: one with a key is made from that key's `Command`,
    and one that applies only at times is hidden meanwhile, its command disabled with it.
19. **The side bar stores nothing, and its keys are commands of the window's registry.** Keep
    `contentWidth`, the selected tab's id and `collapsed` with the application's settings and set
    them again at start. Hand the side bar the window's `CommandRegistry` with `registerCommands`,
    once, before the registry gets the user's keys back with `setChangedShortcuts`; a second side
    bar registers with `false`, so that its tabs' keys do not clash with the first's.
20. **A panel's header holds only buttons more than 5 % of the users need**, its actions before
    the content's view options; everything else is an item of the tab's menu. The side bar adds the
    menu button and the hide button itself; where the menus would hold only *Hide*, leave the menu
    button out (`setMenuButtonVisible(false)`).
21. **A chat is a `ChatList` and a `ChatView` on one `ChatModel`, which the application fills and
    keeps, on the JavaFX Application Thread.** Create each person, room, message and file once and
    change its properties as the backend reports, from the backend's threads through
    `Platform.runLater`. The components store nothing and copy nothing: they show the
    application's objects and hand the same objects to the handlers.
22. **The chat components write only what the reader chose, for the application to send or
    store:** the model's `openRoom` (mark the room read in the backend, then set its `unreadCount`
    and `unreadBesidesMessages` to 0; when the window comes back with a room open, call
    `readerReturns()` first),
    `showMeOnline` (send it), `layout` (store it for the account and set it again at start,
    `ChatLayout.EMPTY` the first time; to file new rooms of a kind into a folder of their own, set
    `layout.withUnplacedRoomsIn(name, ids)` when it is not the same layout, and store it as the
    reader's change), the model's `soundsOff` and `getRecentEmojis()` and a room's `saveMode`,
    `saveFolder`, `notificationSound` and `volume` (store them for the device and set them again at
    start).
23. **Each handler of the `ChatView` is an action the application does in its backend, and the
    outcome shows in the model.** The view does none of it itself; a handler not set leaves its
    action off.
    - `onSend`: send the Markdown into the room; the stage it returns fails with the reason the
      reader sees.
    - `onLoadOlder`: put the next page of older messages in front of the room's messages and set
      `hasOlder`, then complete the stage.
    - `onSendFiles`: send each path as a message of its own, its `ChatFile` in the room's `uploads`
      with its transfer while it moves, two or more paths as one group (rule 31). The view calls it
      when the reader sends, not when a file is attached: the paperclip, a drop, *Share a file* and
      a paste of files copied in a file manager or of an image (Ctrl+V in the input) attach files to
      the input, and Enter or the paper plane sends the text through `onSend`, then, once its stage
      completed, every attached file in one call, for the room they were attached in; with a blank
      text the files go at once. Pasted files need nothing of their own: they arrive here as dropped
      ones do, a pasted image as a PNG file in the view's temp folder, which stays until the
      program ends: read it as any other path.
    - `getFileSources()`: a `ChatFileSource` per further source of files, such as the files the
      backend keeps already; its handler gets the open room, opens the application's own dialog and
      sends what the reader chose there. With a source the paperclip opens a menu, *From this
      computer...* first; without, it chooses files of the computer at once.
    - `onCancel` and `onRetry`: stop a file's upload or save, or start it again.
    - `onDismiss`: take a file that was not sent out of the room's `uploads`.
    - `onSave`: save the file to the path, its transfer set while it moves, `savedTo` once saved.
    - `onOpenFile` and `onShowInFolder`: open the saved file with its program, or show it in its
      folder, through `SystemFiles`.
    - `onDelete`: delete the reader's message for everyone and set its `deletedAt`. The view calls
      it once the reader confirms, or at once for Shift and a click on the trash: it never asks.
    - `onOpenLink`: open the address, the application deciding whether and how.
    - `onTyping`: pass the reader's typing on to the backend, which tells the others in the room;
      never call it yourself. The view calls it with `true` when the reader starts writing and
      every 3 seconds while the reader goes on, and with `false` when the reader stops.
    - `onReact`: write the reader's new reaction into the message's `reactions` at once, under
      `model.getMe()`, or take the reader out for null, pass it on to the backend, and undo it if
      the backend refuses. The view keeps the rule *one per person, a second click takes it back*
      and calls it from a chip, from the bar beside the bubble and from *Heart*, *Thumbs up* and
      *Thumbs down* at the top of the context menus, only while the reader may send into the room.
    - `onReply`: send the `ChatReply`'s content, a text or a secret, into its room with the number
      of its `original`, and let the reply arrive as the reader's message with its `replyTo`
      (rule 34); the stage it returns fails with the reason the reader sees, as `onSend`'s. The
      view calls it in place of `onSend` and `onSendSecret` while the reader has a reply open, from
      ↩ beside the bubble or *Reply* at the top of the context menus, on the rule of `onReact`.
    - `onMarkImportant`: mark the reader's message as important in the backend, or take the mark off
      for false, and set the message's `importance` once the backend reports it (rule 37); the view
      changes nothing and asks nothing. It calls it from the last button of the bar beside the bubble
      and from *Mark as important* and *Remove important mark* in the context menus, at the reader's
      own messages, on the rule of `onReact`; for a group of files with its first message that is not
      deleted, which stands for the whole group.
    - `onImportantRead`: tell the backend that the reader read the important message, and set its new
      `importance` with the reader in `readBy` once the backend reports it (rule 37); until then the
      message stays in the bar above the input. The view calls it from *Mark as read* in that bar,
      once for a double click and only once the bar has shown the message for half a second, while
      the reader may send into the room; a message handed over twice is read once. While
      `onImportantRead` is not set the button is gone.
    - `onRing`: ring the room in the backend and let the ring arrive as the reader's ring message
      (rule 35); the stage it returns is the sending's, and a failed one leaves the bell as it was.
      The view calls it from the bell in the header and the command *Ring*, while the reader may
      send into the room; while `onRing` is not set the bell is gone.
    - `onEndRing`: end the reader's ring that runs in the room, the room's `outgoingRing`, in the
      backend. The view calls it from the bell while it reads *End ring*.
    - `onRingAnswer`: take the ringing out of the model's `ringings` and send the reader's answer
      to the backend by its id; null drops a missed ringing and sends nothing (rule 36). The view
      calls it from the `ChatRingBar`'s buttons, and when the reader opens a room in which
      something rings.
24. **A room's `files` holds every file of the room, the same `ChatFile` objects as its loaded
    messages.** Fill it from the backend, also with the files of messages not loaded, add the file
    of a new message and take out a deleted one's; never put a copy there, so that a transfer and
    `savedTo` show alike in the conversation and in the tab *Files*.
    A file another device uploads is no `ChatFile` yet: put a `ChatArrivingFile` of its sender, size
    and announcement into the room's `arrivingFiles`, set its `bytesArrived` as they come in, and
    take it out once the upload ended, whether its message arrived or the upload was dropped.
25. **The application sums the rooms' unread counts for the chat list's tab.** Bind the tab's
    `badge` to the sum and its `badgeTextFormat` to `ChatTexts.unreadTextProperty()`, and leave the
    side bar's menu button out.
26. **The chat's dialogs open only in a window that shows.** The delete confirmation, a folder's
    name, the room's settings, the questions of the `ChatAction`s `Confirm`, `AskName` and
    `AskPersons`, and *New room* open with `show()` over the components' window, and not while the
    components lie in no showing window; the save dialog and the choice of files are the platform's,
    modal to that window, and open only while it shows too, as does the paperclip's menu. A source
    of files opens the application's own dialog: open it over the same window.
27. **A chat room's state is in the application's words.** Set a room's `mark` for its row of the
    list (*Invitation*, *Removed*), its `notice` in the input's place with the `ChatAction`s the
    reader may take, null once the reader writes there again, and its `lines` for what happened
    besides the messages (*Anna joined*), which never count as unread. A state the reader has not
    seen, such as an invitation, may count in the room's `unreadCount`: then state it in its
    `unreadBesidesMessages` too, which the line *New messages* leaves out.
28. **Members, new rooms and ended rooms are the application's too.** Fill a room's `memberLines`
    (`ChatMemberLine`: the person, the state, the actions) and `roomActions` with only what the
    reader may do, and change them as the backend reports. Set the chat list's `onNewRoom`, before
    its `registerCommands`, and its `getNewRoomPersons()` to offer *New room*: create the room in
    the backend and add it to the model's rooms. Give a room that ended for the reader a
    `listActions` entry *Remove from list*, which forgets the room and takes it out of the model's
    rooms.
29. **A chat action returns the stage of its doing.** Every `ChatAction` hands the backend's
    `CompletionStage` back, as `onSend` does: the buttons it was chosen from wait until it
    completes, so a second click never calls the backend twice. Show the outcome, a refusal too,
    in the model. Make `Confirm` destructive for what cannot be undone, such as *Delete room* or
    *Leave room*.
30. **A chat plays a notification sound only if the application gives it sounds.** Fill
    `model.getSounds()` with what the reader may choose: `ChatSound.standard(model.getTexts())`
    gives the library's eight, and a sound of the application's own is a `ChatSound` of an id to
    store it by, a name to show and the URL of its file as text. The list, empty by default, is the
    switch of the whole feature: while it is empty nothing plays, a room's settings offer no sound
    and the list shows no switch. The list takes the names from the texts as they stand, so build it
    again after changing them. The first sound of the list plays for a room whose reader chose none,
    so a sound put first is the default. A room plays the sound it holds, also one the list no
    longer offers: when the application replaces or removes a sound, it sets the rooms that hold it
    anew. The standard player plays WAV files in PCM and MP3 files, MP3 on Linux only where the
    system has FFmpeg's libavcodec, and a file the system cannot decode stays silent without a word;
    it plays one sound at a time and for at most five seconds, so a long file of the reader's own
    stops after five seconds. The chat plays its notification sound when a room's `unreadCount`
    rises above what the room brought into the model, so a room the reader is looking at, whose
    count the application keeps at 0, stays silent by itself, and so do a model that is not
    connected and two seconds after a sound. The list's switch *All sounds off* writes the model's
    `soundsOff`; an application that keeps the switch in its settings instead calls
    `chatList.setSoundsSwitchVisible(false)` and binds its own switch to `soundsOff` both ways,
    never a second value of its own.
31. **The files the reader sends together are one group, which the application gives them and
    carries.** The view hands the files attached to the input, by a drop, the paperclip, *Share a
    file* or a paste, to `onSendFiles` in one call when the reader sends. In `onSendFiles` with two
    or more paths, make one `ChatFileGroup`, a fresh id and the number of paths, and give it to the
    `ChatFile` of every upload; so does a source of files that sends several files at once. Carry
    the group's id and count with each file's message to the other members, and give the `ChatFile`
    of each such message the same group; a message without them shows as a single file. Give the
    message of a sent upload the upload's own `ChatFile` object, so that the file keeps the place
    where the reader sent it. Count a group as one unread message: raise the room's `unreadCount`
    for the first message of a group the reader has not seen, and not for its later messages; the
    sound and the line *New messages* follow the count. Saving, cancelling, retrying, closing and
    deleting need nothing new: the view calls `onSave`, `onCancel`, `onRetry`, `onDismiss` and
    `onDelete` once per file. `ChatView.groupTileLimit`, 6 unless set, says up to how many files a
    group shows a tile each; a larger one shows its summary.
32. **A room's `typing` is who writes in it right now, as the backend reports it.** Fill it from
    the backend on the JavaFX Application Thread: add a person once when the backend reports that
    the person types in the room, take the person out when it reports that they stopped, and take
    the writer out in the same step in which you add the writer's message to the room's
    `messages`, so that the message takes the hint's place without a gap and the hint does not
    linger. The view shows the open room's list by itself: in a group and in a direct
    conversation as a bubble at the end of the conversation, in the personal conversation not at
    all, and never the reader.
33. **A message's `reactions` are what the backend reports, one per person.** Fill
    `ChatMessage.getReactions()` from the backend on the JavaFX Application Thread, one change per
    event: `put` the person's reaction when they react or change it, `remove` the person when they
    take it back. Turn the backend's id into a `ChatReaction` with `ChatReaction.byId`; an id it
    does not know, such as a newer client's, gives null: ignore that report and leave the person's
    reaction as it is, as only a report that they took it back takes the person out. A reaction
    is no new message: raise no unread count and play no sound for it. The view shows the chips by
    itself, and none on a deleted or unreadable message or in the personal conversation.
34. **A message's `replyTo` is set when you make the message, from what the backend delivers.**
    Give a reply `new ChatReplyTo(number, null)` with the number of the message it answers, and
    the original itself, `new ChatReplyTo(original)`, only if the server sends it along, made as
    any message. Do not look the original up among the room's messages: the view does, and shows
    the loaded one rather than the copy, so that a deletion shows at once and a page of older
    messages fills the quote in. Set `replyTo` again when the server sends the original later.
35. **A ring is a message of its room, and a room's `outgoingRing` is the reader's ring that runs
    there.** Put a ring the backend delivers into the room's `messages` as any message, by its
    number, with the content `new ChatContent.Ring()`, before you raise the room's `unreadCount` for
    it: a rise of the count for a ring added since its last rise plays no notification sound, and a
    ring counted before it is added plays one. While a ring of the reader's runs, rung on this
    device or another, set the room's `outgoingRing` to its message, and set it back to null when
    the backend reports that it ended: its time is up, or the reader ended or deleted it. Set it for
    a ring of this device within 30 seconds after the stage `onRing` returned succeeded: the view
    takes a later one for a ring from another device, which holds no bell. Fill the message's
    `ringAnswers` as its reactions: `put` a person's answer by `ChatRingAnswer.byId`, and ignore an
    id it does not know. Keep no rule of your own about ringing again: the view holds the bell for
    30 seconds after a ring the reader rang there.
36. **What rings for the reader is the model's `ringings`, and the application keeps the rules.**
    When the backend delivers a ring of someone else, add a `ChatRinging` of the room, the ring's
    message and its caller, `Kind.INCOMING`, at the end of `model.getRingings()`; a ring of the
    reader's from another device is `Kind.OWN` with that device's name, and one from this device
    rings nothing here. When the time the application gives a ring is up, set the incoming
    ringing `missed`; take a ringing out when the reader answered it (`onRingAnswer`), dropped a
    missed one (null), or its caller ended or deleted the ring. Place a `ChatRingBar` made for the
    view above the whole window, where it stays in view; it shows a row per ringing by itself and
    is hidden while none rings. Where the chat is one page of the window among others, bring it to
    the front in the bar's `onGoToChat`: it hears *Go to chat* alone, also for a room that is open
    already behind another page, which a listener on the open room misses. The model rings the
    ring tone while a ringing is not missed; give the reader the switch `ringMuted` and store it
    per device.
37. **A message's `importance` is what the backend reports: who is asked to read it, and who did.**
    Set a new `ChatImportance` of the people asked and the people who read it, the reader's own
    `ChatPerson` among them, when the backend reports a mark, somebody who read the message or
    somebody who left the room, and null when the mark is taken off. Leave the author out of the
    people asked, and name only people asked among those who read it, else it is refused with an
    `IllegalArgumentException`; both lists are empty with nobody left to ask. Of a group of files one
    message carries it for the whole group: when that message is deleted and others are left, give one
    of them the importance. A mark is silent: raise no unread count for it. The view and the list tell
    by themselves what the reader has to read, the bar above the input and the sign beside a room's
    title, from the loaded messages of the rooms, so set nothing else; load the pages up to a message
    that waits for the reader when the backend knows one further back.
38. **Write every size at 100 % and let `InterfaceScale` scale the interface** (from 1.1.0-RC3).
    It scales every themed window with its menus, lists, tooltips and dialogs; never change font
    sizes or add a transform of your own for it. While the scale is not 1.0, `scene.getRoot()` is a
    region of the library around your root: take your own root with `InterfaceScale.getRoot(scene)`
    to cast it, disable it or set its sizes, and go on taking a window's least size from
    `scene.getRoot()`, which is right at every scale. A size you set on a `Stage` is in pixels of
    the screen: multiply it by `InterfaceScale.getScale()`. In a mouse handler, convert the event's
    place with `sceneToLocal` of the node you lay out in, never use the scene's or the screen's
    coordinates as sizes.

## 3. Which component for what

| Need | Take |
|---|---|
| One line of text | `TextInput` |
| A password or other secret | `PasswordInput` |
| A number, optionally with spinner arrows | `NumberInput` |
| One of a fixed list of values | `ComboInput<T>` |
| Free text with suggestions | `EditableComboInput` |
| Several lines of text | `TextAreaInput` |
| A file or a directory | `PathInput` |
| A date without a time of day | `DateInput` (from 1.1.0-RC3), not JavaFX's `DatePicker` |
| A schedule as a cron expression | `CronInput` |
| On or off, in a form | `SwitchInput` (from 1.1.0-RC3) |
| A control of your own, or another one that is no form input, in a form | `NodeInput<T>` (from 1.1.0-RC3) |
| Label, required mark, description, help and messages around any of the above | `FormField` |
| A record with several fields that is opened, changed, saved or discarded | `Form` (from 1.1.0-RC3) |
| The same in a window of its own, such as *New user* | `FormDialog` around the `Form` (from 1.1.0-RC3) |
| A field that filters a list as the user types | `SearchInput` |
| A field that proposes entries in a popup | `SuggestionInput<T>` |
| A field that searches the text of a `MarkdownView` | `SearchInput`, connected with `search(view)` |
| A value that comes from a variable instead of being typed | in a `Form` `FormEntry.bindable()` (from 1.1.0-RC3), else the input's `FieldBinding` |
| Rendered Markdown (help texts, release notes, documentation) | `MarkdownView` |
| Short Markdown texts one below the other in a list, such as comments, each as large as its text | `MarkdownView` with `setFitToContent(true)` |
| A message, a question, a one-line text prompt | `CustomDialog` |
| A settings window with categories | `SettingsDialog` with a `SettingsModel` |
| On/off outside a form | `ToggleSwitch` |
| Choosing and ordering several items out of many | `TwinColumnSelector<T>` |
| Table columns as wide as their content, the rest of the width shared out | `ColumnFit.apply(table)` |
| An action shown as an icon, its text as tooltip and for a screen reader | `IconButtons.decorate` |
| A list of key-value pairs, such as HTTP headers | `KeyValueEditor` |
| Menu items, buttons and keys of the application's commands, keys the user may change | `CommandRegistry` with `Command`s |
| A dialog in which the user changes the keys | `ShortcutsDialog` |
| The same on a settings page of the application's own | `ShortcutsEditor` |
| Panels at the left or right edge of a window, one open at a time, collapsed to a stripe, as an IDE's tool windows | `SideBar` with `SideBarTab`s |
| A button on the side bar's stripe below the tabs that runs an action and opens no panel, such as *Lock* | `SideBarAction` in the side bar's `getActions()` |
| A tree of the application's entries with a search field, to open one, in a side bar or alone | `NavigationTree<T>` |
| Header buttons, menu items or the focus of a panel's own content | `SideBarContent` |
| A chat's conversations in the reader's folders, with unread counts, in a side bar tab | `ChatList` on a `ChatModel` |
| One conversation of a chat: messages as Markdown, the input with its emoji picker, files and their transfers, the files of one send as one entry, the search, who is typing, important messages and who read them, ringing the conversation | `ChatView` on the same `ChatModel` |
| What rings for the reader, *Anna is ringing* with *Go to chat* and *Not now*, above the whole window | `ChatRingBar` made for the `ChatView` |
| Light, dark or the operating system's colour scheme | `ThemeManager.setAppearance(Appearance)` |
| A larger or smaller interface, by a setting and by Ctrl with plus, minus and 0 | `InterfaceScale.setScale`, `getSteps` and `registerCommands` (from 1.1.0-RC3) |
| A colour of the application's own, in both schemes | a token of its own under `.root:light` and `.root:dark`; in code `ThemeManager.colorSchemeProperty()` |
| Window position and size kept between runs, wholly on a screen, and the size before maximizing for *Restore* | `WindowState.forContent` (from 1.1.0-RC3) for a new window, `fittedToScreens` (from 1.1.0-RC3) and `applyTo`, `WindowStateTracker` (from 1.1.0-RC3); `ConfigService` to store it |
| Opening a local file with its program, showing it in the file manager | `SystemFiles` |
| The window's icon | `StageIcons.setIcon(stage, image)` |

## 4. Samples

Imports are left out; every type comes from one of the packages of section 1, from JavaFX or, for
icons, from Ikonli (`BootstrapIcons`, `FontIcon`).

### Start of an application

```java
Scene scene = new Scene(new VBox());
ThemeManager.apply(scene);
WindowState stored = storedWindowState().orElseGet(() -> WindowState.forContent(1000, 700));
WindowState state = stored.fittedToScreens();
state.applyTo(stage);
WindowStateTracker tracker = WindowStateTracker.follow(stage, state, this::storeWindowState);
stage.setScene(scene);
stage.setOnCloseRequest(event -> {
    tracker.stop();
    storeWindowState(tracker.getState());
});
stage.show();
```

`storedWindowState()` and `storeWindowState` stand for the application's own storage, which holds
nothing at the first start. Then `WindowState.forContent` gives the window its content's size, a
frame allowance added, in the middle of the primary screen, or a maximized window where that does
not fit. A kept state opens wholly on a screen: moved in where it reaches past the edges,
maximized where it is larger than its screen, centred on the primary screen where its screen is
gone. `fittedToScreens()` is the state `applyTo` applies, and the tracker follows the stage from
there: it hands each settled state over half a second after a move, a resize or maximizing, with
the size before maximizing, so that *Restore* returns to it after the next start too, and gives
the state at the close. The application checks no screens. With `ConfigService` the stored state
is `config.getConfig().windowState()`, `WindowState.DEFAULT` before anything was kept, and
`config.setWindowState` stores it. Leave all this out if the window's place need not be kept.

### Colour scheme

```java
ThemeManager.setAppearance(Appearance.valueOf(storedAppearance()));
Scene scene = new Scene(new VBox(), 1000, 700);
ThemeManager.apply(scene);

ComboInput<Appearance> theme = new ComboInput<>();
theme.getItems().setAll(Appearance.values());
theme.setDisplayText(appearance -> switch (appearance) {
    case LIGHT -> "Light";
    case DARK -> "Dark";
    case SYSTEM -> "System";
});
theme.setValue(ThemeManager.getAppearance());
theme.valueProperty().addListener((observable, oldChoice, newChoice) -> {
    ThemeManager.setAppearance(newChoice);
    storeAppearance(newChoice.name());
});
```

- From 1.1.0-RC2 on. The theme has two colour schemes, Nebula Light and Nebula Dark, with the
  same shapes and sizes. `LIGHT` and `DARK` fix the scheme; `SYSTEM` follows the light or dark
  setting of the operating system, also when the user changes it while the application runs, and
  is Dark where the system reports none. Without a choice the scheme is `DARK`.
- Set the stored choice before the first window is shown, so that it never appears in the other
  scheme. `storedAppearance` and `storeAppearance` stand for the application's own settings: the
  library keeps the choice only while the application runs. `setAppearance(null)` throws.
- The choice holds for the whole application. A change restyles at once every scene the theme was
  applied to, shown or not, with its open menus, popups and tooltips and karthu-fx's own dialogs:
  do not apply the theme again, and do not swap stylesheets yourself.
- `ThemeManager.getColorScheme()` and `colorSchemeProperty()` give the scheme in effect,
  `ColorScheme.LIGHT` or `ColorScheme.DARK`, System resolved.

### Colours of the application's own

```css
.root:dark {
    -app-tag-color: #3b3360;
}

.root:light {
    -app-tag-color: #e2dcf5;
}

.tag {
    -fx-background-color: -app-tag-color;
    -fx-background-radius: 3;
    -fx-padding: 0 6 0 6;
}
```

```java
Label draft = new Label("Draft");
draft.getStyleClass().add("tag");
Scene scene = new Scene(new VBox(draft));
ThemeManager.apply(scene);
scene.getStylesheets().add(appStylesheet());

Canvas chart = new Canvas(200, 80);
ChangeListener<ColorScheme> redraw = (observable, oldScheme, newScheme) -> drawChart(chart, newScheme);
ThemeManager.colorSchemeProperty().addListener(redraw);
drawChart(chart, ThemeManager.getColorScheme());
```

```java
private static void drawChart(Canvas chart, ColorScheme scheme) {
    Color bars = scheme == ColorScheme.LIGHT ? Color.web("#1d6a8c") : Color.web("#5fb3d9");
    GraphicsContext pen = chart.getGraphicsContext2D();
    pen.clearRect(0, 0, chart.getWidth(), chart.getHeight());
    pen.setFill(bars);
    pen.fillRect(10, 20, 30, 60);
}
```

- Take the theme's tokens first (`-fx-text-color`, `-fx-surface-color`, `-fx-accent-color` and the
  others): they have a value in each scheme, so a rule that uses only them works in both. The
  label's text above stays the theme's.
- A colour the theme does not have is a token of the application's own, with a name the theme
  does not use (never `-fx-`), defined under `.root:dark` and under `.root:light`; the rules use
  the token. The theme sets the pseudo-class `dark` or `light` on the root of every scene it
  themes, also on a root that replaces it.
- A control's popup (a context menu, a tooltip, a combo box's list) looks its colours up through
  the control that owns it and finds these tokens. A plain `javafx.stage.Popup` does not: it is a
  window with a scene of its own, whose root carries no `dark` or `light`, so a token defined only
  under `.root:dark` and `.root:light` does not reach its content. Apply the theme to its scene as
  well, `ThemeManager.apply(popup.getScene())` before it first shows: its root then carries the
  pseudo-class and follows every change, and the popup takes its owner's stylesheets, the
  application's included, each time it shows. Or define the tokens on a style class its content
  carries, from the theme's own tokens, which reach it in both schemes.
- Add the application's stylesheets after `ThemeManager.apply`, which replaces the scene's
  stylesheets. A change of the scheme replaces only the theme's colour stylesheet and leaves the
  application's in place. `appStylesheet()` stands for the address of the application's
  stylesheet, such as `getClass().getResource("app.css").toExternalForm()`.
- A colour set in code, such as one drawn on a `Canvas`, follows `colorSchemeProperty()`; its
  listener runs once every themed scene has the new scheme. Decide by the scheme in effect, never
  by the `Appearance`: `SYSTEM` says nothing about the colours. The property lives as long as the
  application, so remove the listener when its window closes
  (`ThemeManager.colorSchemeProperty().removeListener(redraw)`), or it keeps the window's nodes.

### Scale of the interface

```java
InterfaceScale.setScale(storedScale());
VBox root = new VBox();
Scene scene = new Scene(root, 1000, 700);
ThemeManager.apply(scene);

CommandRegistry registry = new CommandRegistry(scene);
InterfaceScale.registerCommands(registry, registry.addGroup("view", "View"), "scale");

ComboInput<Double> scale = new ComboInput<>();
scale.getItems().setAll(InterfaceScale.getSteps());
scale.setDisplayText(step -> Math.round(step * 100) + " %");
scale.setValue(InterfaceScale.getScale());
scale.valueProperty().addListener((observable, oldStep, newStep) -> InterfaceScale.setScale(newStep));
ChangeListener<Number> follow = (observable, oldScale, newScale) -> {
    scale.setValue(newScale.doubleValue());
    storeScale(newScale.doubleValue());
};
InterfaceScale.scaleProperty().addListener(follow);
```

- From 1.1.0-RC3 on. One factor for the whole application, 1.0 for 100 %, limited to 0.5 to 3.0.
  Every themed scene takes a change at once, open or not, and a scene themed later has it from the
  start; a window keeps its size, and its content is laid out anew in it. An open menu, list or
  tooltip closes at a change.
- Set the stored scale before the first window is shown. `storedScale` and `storeScale` stand for
  the application's own settings: the library keeps the scale only while the application runs.
- `registerCommands` adds *Larger*, *Smaller* and *100 %*, ids `scale.larger`, `scale.smaller` and
  `scale.reset`, to the window's registry; register them with the registry of every window. A
  Markdown view with its zoom bar keeps the three keys for its document while it has the focus.
  `larger()`, `smaller()` and `reset()` do the same from code.
- `InterfaceScale.getRoot(scene)` is the root the application gave the scene, at every scale. A root
  set at run time, as for a lock screen, is scaled too, and the one before can be set again.
- The property lives as long as the application: remove the listener when its window closes
  (`InterfaceScale.scaleProperty().removeListener(follow)`), or it keeps the window's nodes.

### A form row with validation

```java
TextInput name = new TextInput();
name.setPromptText("First and last name");

FormField nameRow = new FormField("Name", name);
nameRow.setRequired(true);
nameRow.setDescription("The name printed on the invoice");
nameRow.setHelp("First and last name, as the customer **signs**. See [the rules](rules.md).");
nameRow.setOnHelpLinkAction(address -> openManual(address));

name.valueProperty().addListener((observable, oldText, newText) -> {
    if (newText == null || newText.isBlank()) {
        nameRow.getMessages().setAll(FieldMessage.error("is required"));
    } else {
        nameRow.getMessages().clear();
    }
});
```

- `setRequired(true)` only shows the asterisk. The check is the listener's.
- A message is `FieldMessage.error`, `.warning` or `.info`. The row sets the input's state from
  its messages (`FieldState.ERROR`, `WARNING`, `NORMAL`); do not set the state yourself inside a
  row.
- `setDescription` is a few words, shown as the label's tooltip. `setHelp` (from 1.1.0-RC3) is for
  what needs more: Markdown behind an icon at the label, opened by the mouse on the icon, a click on
  it or F1 in the input, closed by Escape. Build no popup or dialog of your own for it. A link in it
  calls the handler of `setOnHelpLinkAction` with the link's address; without one it does nothing.
- Put the row (`nameRow`), not the input, into the layout.
- Every input has `setReadOnly(boolean)` (the value can be copied, not changed) and the node's
  own `setDisable(boolean)`.

### The other inputs

```java
PasswordInput password = new PasswordInput();
password.setRevealAllowed(true);

NumberInput quantity = new NumberInput();
quantity.setWholeNumbers(true);
quantity.setMin(BigDecimal.ONE);
quantity.setMax(BigDecimal.valueOf(99));
quantity.setStep(BigDecimal.ONE);
quantity.setArrowsVisible(true);
quantity.setValue("12");
Optional<BigDecimal> number = quantity.toNumber();

ComboInput<CronFormat> format = new ComboInput<>();
format.getItems().addAll(CronFormat.UNIX, CronFormat.QUARTZ);
format.setDisplayText(CronFormat::displayName);
format.setValue(CronFormat.UNIX);

EditableComboInput encoding = new EditableComboInput();
encoding.getSuggestions().addAll("UTF-8", "UTF-16", "ISO-8859-1");
encoding.setValue("UTF-8");

TextAreaInput notes = new TextAreaInput();
notes.setPrefRowCount(6);

SwitchInput active = new SwitchInput();
active.setValue(true);

VBox form = new VBox(8,
        new FormField("Password", password),
        new FormField("Quantity", quantity),
        new FormField("Format", format),
        new FormField("Encoding", encoding),
        new FormField("Notes", notes),
        new FormField("May sign in", active));
```

- `NumberInput`: minimum, maximum and step never stop the user from typing. `toNumber()` is empty
  when the text is no number; report that with a message.
- `ComboInput<T>` takes values of any type; `setDisplayText` turns a value into its label.
  `setEmptyAllowed(true)` adds an entry for "no value".
- `PasswordInput`: the eye shows only when `setRevealAllowed(true)`.
- `SwitchInput`: the row shows its label beside the switch, and a click on the label turns it. Do
  not add a label of your own. It cannot be bound to a variable.

### A form for a record

```java
Form form = new Form();
FormSection server = form.addSection("Server", "The server that takes the mails.");
FormEntry<String> host = server.add("Host", 4, new TextInput()).required()
        .error(name -> name.contains("/") ? "takes the name only, without a folder" : null)
        .help("Name or IP address, such as `smtp.example.org`.");
FormEntry<Integer> port = server.add("Port", 2, new NumberInput(), FormConverter.wholeNumber())
        .required()
        .error(number -> number < 1 || number > 65535 ? "must be a whole number from 1 to 65535" : null)
        .warning(number -> number != null && number == 25 ? "is open to everybody on most servers" : null);
FormSection signIn = form.addSection("Sign-in");
FormEntry<Boolean> needed = signIn.add("The server asks for a sign-in", 6, new SwitchInput());
FormEntry<String> user = signIn.add("User name", 3, new TextInput()).required()
        .showWhen(needed::getValue);
signIn.foldable(() -> needed.getValue() ? user.getValue() : "without a sign-in");

form.setOnSave(() -> {
    MailServer changed = new MailServer(host.getValue(), port.getValue(), needed.getValue(),
            user.getValue());
    return CompletableFuture.runAsync(() -> servers.store(changed))
            .thenApply(stored -> FormAnswer.done())
            .orTimeout(30, TimeUnit.SECONDS);
});

form.open(() -> {
    host.setValue(shown.host());
    port.setValue(shown.port());
    needed.setValue(shown.signInNeeded());
    user.setValue(shown.user());
});
```

Records and values:

- Describe the form once, keep it, and call `open` for every record, `openNew` for one that is not
  stored yet. `open` sets every field back to what its input held when it was added, so give an
  input its usual value before `add`, and set in the function what the record holds.
- Keep the `FormEntry` of each field and read and set values through it, not through the input: it
  has the type, such as `LocalDate` for a `DateInput`. `null` is nothing, and also a text that
  cannot be read as the type.
- Read the entries in the save handler itself, on its thread, and only then hand the record to
  another thread. The stage may complete on any thread. Do not open the record again after saving:
  what was saved is the saved state already, and the reader may have typed on meanwhile. What the
  server gave back goes into the answer, see *What the server answers* below.
- `changedProperty()` tells whether there are changes, such as for a mark in the window's title. Do
  not ask the reader yourself before you open another record over them: see *Leaving a record*
  below.

Rules and messages:

- Put every rule at its entry and write no listener, no message and no check in the save handler for
  it: the form asks all rules at every change, decides when the reader hears of them, and calls the
  handler only while there is no error. A rule gives the message or null, in words that follow the
  label without repeating it, and says what to type instead: *must be a whole number from 1 to
  65535*, not *is invalid*.
- `required()` already says that a field is empty. Say with `requiredWhen` that one of two fields
  has to be filled in, `phone.requiredWhen(() -> mail.getValue().isEmpty())` and the other way
  round, or a password only for a new user, `password.requiredWhen(form::isNewRecord)`: an `error`
  rule cannot, since it is never asked about nothing. Keep no note of your own of whether the record
  is new.
- A `warning` rule is asked about nothing too. It gets the empty text from a field for a text, an
  empty collection from one for a collection, and else null. A switch that is off is a value, and
  rules of both kinds are asked about its false.
- A rule over two fields stands at one of them and reads the other through its entry, whose value
  may be null. Rules and conditions only read: they are asked often and must not change a field, ask
  a server or take long. One that throws is only logged, and then the form saves what the rule would
  have refused, so look for *A form goes on without* in the log.
- A text that is no number, no date or no path needs no rule: the converter says so, for a date with
  an example in the field's own format. A converter of your own throws an `IllegalArgumentException`
  with such words as its message, which the reader sees as it is. Catch what else it may run into:
  for the `DateTimeException` of `LocalTime.parse`, and for a subclass such as the
  `NumberFormatException` of `Integer.valueOf`, the form only says *cannot be read*, and
  `UUID.fromString` throws the plain class with the typed text in its message. In a `PasswordInput`
  the form says *cannot be read* whatever you throw.
- Use `warning` for what is unusual and still allowed. Use `showWhen` for fields that mean nothing
  without another one, and let the condition read the other entry. A hidden field gives the empty
  value, so store what `getValue()` gives and do not look at the condition again.
- When a listener of yours sets another field, say so with `note` right after `setValue`:
  `port.note("Set to 465 for SSL/TLS.")`. Not at a field above the one the reader is clicking in:
  the note takes a line, and what they aim at moves. In the function of `open`, set the field the
  listener is on first and the one it sets after it, or the listener replaces what the record holds.
- Do not disable a button or a field because something is wrong, and do not show a dialog with the
  errors: *Save* says what to fix and leads there.

Fields and sections:

- A field takes 1 to 6 of six columns and follows the one before. Do not put fields into layouts of
  your own. `startRow()` begins a new line. Every label is different from the others of the form,
  since the footer names the changed fields by it.
- What holds for a whole section, or what the reader has to know before the first field, belongs
  into the section's text, as Markdown: a list, a small table, an example. What a single field means
  goes behind its icon with `help`. Neither repeats the label, and a field that is plain by its
  label has no help. Give the form `setOnLinkAction` once a text holds a link. No key reaches a
  link, so what a reader cannot do without is a field or an action.
- Fold a section that most readers leave as it is (`foldable`, then `setFolded(true)`), and let its
  line name the values that matter, not the number of fields. Do not start one folded that has to be
  filled in.
- A reader who may not change the record gets the same form with `form.setReadOnly(true)`, one field
  that cannot be changed `entry.setReadOnly(true)`. Do not disable the form or its inputs: nobody
  could select and copy a value then. Never touch an input's own read-only flag, which the form
  sets.

The form in its window:

- Do not put the form into a `ScrollPane`: its fields scroll by themselves, above a footer that
  stays. Give it the room the window has.
- No `setDefaultButton`, no listener on Enter and none on Ctrl+S: the form has its keys. In a window
  with a `CommandRegistry`, call `form.registerCommands(registry, group, "server.form")`, so that
  the window's list of keys shows *Save*.
- Texts in another language: one `FormTexts` for all forms, `new Form(texts)`.

### A form with tabs

```java
Form form = new Form();

FormTab connection = form.addTab("Connection");
FormSection server = connection.addSection("Server", "Where the files are.");
FormEntry<String> host = server.add("Host", 4, new TextInput()).required();

FormTab files = form.addTab("Files");
FormSection folders = files.addSection("Folders");
FormEntry<String> folder = folders.add("Remote folder", 6, new TextInput()).required()
        .error(path -> path.startsWith("/") ? null : "must start with /");

form.addAction("Test connection", () -> {
    String address = host.getValue();
    return CompletableFuture.supplyAsync(() -> reachable.test(address)
            ? FormAnswer.done("Connected to " + address + ".")
            : FormAnswer.failed(host, "does not answer"))
            .orTimeout(30, TimeUnit.SECONDS);
}, connection);
```

- Take tabs when the fields do not fit on one page and fall into parts a reader looks for by name.
  Up to a dozen fields, one page with sections, a rarely used one folded, is easier to take in.
- All tabs are one record: one `open`, one `setOnSave`, one *Save*. Do not build a form for each tab
  and do not put a `Form` into a `TabPane`. The form knows what is wrong on a tab behind, and leads
  there.
- A form has tabs or sections of its own, not both. Add all tabs before the form shows. The first
  one holds what a new record needs first, since every record opens with it.
- Name with an action the tabs it needs, when it does not need them all. What is wrong on another
  tab then neither stops it nor shows because of it, so its handler reads the fields of its own tabs
  only.
- A tab is never taken out of the strip. Give the fields that mean nothing now their `showWhen`; the
  tab says by itself when none is left.
- Keep titles short, a word or two: the footer, the list of what to fix and the strip all show them.
- The form has the keys that change the tab (Ctrl+Page Up, Ctrl+Page Down, Ctrl+Tab,
  Ctrl+Shift+Tab). Give them to no command of the window while such a form is in it.

### What the server answers, and a button beside *Save*

```java
form.setOnSave(() -> {
    Account changed = new Account(address.getValue(), password.getValue());
    return CompletableFuture.supplyAsync(() -> switch (accounts.store(changed)) {
        case STORED -> FormAnswer.done();
        case ADDRESS_TAKEN -> FormAnswer.failed(address, "belongs to another account");
        case NO_CONNECTION -> FormAnswer.failed("The server cannot be reached. Please try again later.");
    }).orTimeout(30, TimeUnit.SECONDS);
});

form.addAction("Send a test mail", () -> {
    String recipient = address.getValue();
    return CompletableFuture.supplyAsync(() -> accounts.sendMail(recipient)
            ? FormAnswer.done("The mail is on its way to " + recipient + ".")
            : FormAnswer.failed("The server did not take the mail."))
            .orTimeout(30, TimeUnit.SECONDS);
});
```

- Every stage ends with an answer, so give each a limit, as `orTimeout` does. The form waits as long
  as the stage does, and so does a reader who wants to leave or to close a dialog. After the limit
  it says that something went wrong; with
  `completeOnTimeout(FormAnswer.failed(...), 30, TimeUnit.SECONDS)` you say what.
- What the server says about a field goes to its entry, in words that follow the label like those of
  a rule, and only what is about the whole into a sentence. Show no dialog and no label of your own
  for it: the form shows the answer, lists the fields and goes to the first one, unless the reader
  went on meanwhile. So move no focus yourself when an answer comes.
- Give a reader words they can act on, never the message of an exception. A handler that throws or a
  stage that fails is logged, and the form only says that something went wrong.
- What only the server knows, such as a name that is taken, is its answer. What the form can know
  without asking, such as a text that is too long, is a rule.
- `addAction` is for what works with the record but does not store it: test a connection, send a
  sample, calculate something. Put no button of your own beside the form for it. An action gets the
  fields right first, as *Save* does, and reads the entries in its handler on the form's thread. In
  a read-only form it runs also when a field is empty or wrong, since the reader could not put it
  right: its handler has to expect that.
- A handler that asks for something first, such as a file to import, answers
  `FormAnswer.cancelled()` when the reader closes that dialog. `done()` would say that it was done.
- Name an action by what it does, as its button says it: the form names it in the status and above
  the buttons. Say with `done(text)` what came out of it. After *Save* the status says enough, so
  `done()` is the usual answer.

A server that answers with names of its own, such as the fields of its JSON, and a message for each:

```java
Map<String, FormEntry<?>> fields = Map.of("mail_address", address, "password", password);

form.setOnSave(() -> {
    Account changed = new Account(address.getValue(), password.getValue());
    return CompletableFuture.supplyAsync(() -> {
        Map<String, String> problems = accounts.check(changed);
        if (problems.isEmpty()) {
            return FormAnswer.done();
        }
        FormAnswer answer = FormAnswer.failed("");
        for (Map.Entry<String, String> problem : problems.entrySet()) {
            FormEntry<?> field = fields.get(problem.getKey());
            answer = field == null ? answer.and(problem.getKey() + ": " + problem.getValue())
                    : answer.and(field, problem.getValue());
        }
        return answer;
    }).orTimeout(30, TimeUnit.SECONDS);
});
```

- Keep the names in one map beside the form, and ask it about each name. A name without a field goes
  to the whole with `and(text)`: a server learns new names before the form does.
  `and(null, message)` throws, and with the stage every other message would be lost.
- The messages are the server's words. Where they are no words for a reader, or in another language
  than the form's, turn them into yours by the code the server gives beside them.

A server that gives something back, such as the number of a new user:

```java
form.setOnSave(() -> users.store(name.getValue(), password.getValue())
        .orTimeout(30, TimeUnit.SECONDS)
        .thenApply(stored -> FormAnswer.done().withValues(() -> {
            number.setValue(stored.number());
            password.setValue("");
        })));
```

- Set what the server gave back in the step of `withValues`, never with `setValue` after the answer:
  that would be a change of the reader's. Take the values from what was stored, not from the fields,
  in which the reader may have typed on.
- What comes next belongs into that step too: `form.openNew(...)` for another new record, or
  `form.setReadOnly(true)` where nobody changes a record once it is stored. In the handler itself
  that would come before the record is stored, and hold also when it is not.

### Leaving a record

```java
records.getSelectionModel().selectedItemProperty().addListener((observable, before, chosen) -> {
    if (chosen != null && chosen != shown.get()) {
        Platform.runLater(() -> {
            records.getSelectionModel().select(shown.get());
            form.leave(() -> {
                form.open(() -> name.setValue(chosen));
                shown.set(chosen);
                records.getSelectionModel().select(chosen);
            });
        });
    }
});

newButton.setOnAction(event -> form.leave(() -> {
    form.openNew(() -> { });
    form.requestFocus();
}));

stage.setOnCloseRequest(event -> {
    event.consume();
    form.leave(stage::close);
});
```

- Every way out of a record goes through `form.leave(next)`: another record, a new one, closing the
  window, another page in its place. Put everything that belongs to the next record into `next`, and
  write no question, no check of `isChanged()` and no dialog of your own. Without changes `next`
  runs at once.
- The form tells nobody that the reader stays. So a list beside the form marks the shown record
  until `next` runs: set its selection back first, in a `Platform.runLater`, since a listener must
  not change the selection that is changing.
- `next` may run later, once the server took the record, and may never run. Do nothing after the
  call that counts on it.
- After `openNew` call `form.requestFocus()`, so that the reader can type at once. After `open` from
  a list do not: the reader may go on through the list with the arrow keys.
- In a test replace the question, or a dialog opens and waits:
  `form.setLeaveQuestion(request -> LeaveQuestion.Choice.DISCARD)`.

### Settings that apply at once

```java
Form form = new Form();
form.setFooterVisible(false);
FormSection general = form.addSection("General");
FormEntry<Boolean> updates = general.add("Look for updates", 6, new SwitchInput());
FormEntry<Integer> days = general.add("Days to keep the log", 3, new NumberInput(),
                FormConverter.wholeNumber()).required()
        .error(number -> number < 1 ? "must be 1 or more" : null);

Map<FormEntry<?>, String> keys = Map.of(updates, "updates", days, "log.days");
form.setOnApplied(entry -> settings.setProperty(keys.get(entry), String.valueOf(entry.getValue())));
form.open(() -> {
    updates.setValue(Boolean.valueOf(settings.getProperty("updates", "true")));
    days.setValue(Integer.valueOf(settings.getProperty("log.days", "30")));
});
```

- Take this only where each setting holds by itself and a wrong step is easily taken back. A record
  whose fields belong together, or that goes to a server, gets the footer with *Save*.
- The handler gets the entry to take, one at a time: only right values, each once, and a text once
  the reader left the field. Take `entry.getValue()` of that entry alone: another one may hold
  something wrong or half typed. Write no listener on an input for it. Of a bindable field ask
  `entry.getVariable()` first.
- Values you set yourself after `open`, such as a port that follows the encryption, come to the
  handler too. So it is the only place that stores.
- A field that hides comes with the empty value, and with its own again once it shows.
- The handler is quick, as it runs while the reader goes on to the next field. One that throws did
  not take the value, and the field says so.
- Close the window and change the page through `form.leave(next)` here too: it applies the field the
  reader is still in, and asks nothing. Opening another record does so as well, so turn to that
  record inside the function given to `open`.

### A form in a dialog

```java
FormDialog dialog = new FormDialog(owner, "New user", form);
dialog.setSaveText("Create user");

newUser.setOnAction(event -> {
    form.openNew(() -> { });
    if (dialog.showAndWait()) {
        users.getItems().add(name.getValue());
    }
});
```

- The dialog takes an ordinary `Form` and does the rest: *Cancel* in place of *Discard*, the cursor
  in the first field, closing once the record is saved, and the question when the reader closes the
  window over something typed. Add no buttons, no close handler and no `form.leave` of your own.
- Keep the `FormDialog` with its form and show it again: a second one around the same form throws.
  Describe the form in a method when the window shows it too, and call it twice, since a form that
  was given to a dialog stays a dialog's.
- Open a record in the form before each showing, `openNew` for a new one. Over a new record the main
  button is never grey; pressed too early it says what is missing.
- `showAndWait()` says whether the record was saved, by the save handler of the form. Store nothing
  after it, only show what is there now. The handler answers `done()`: a text in it nobody would
  see, as the dialog closes, so what there is to tell, the window behind it says.
- The dialog stays open until the save handler's stage ends, so the limit of *What the server
  answers* above counts here too. The handler may be asked again for the same record, when the
  reader typed on while it was being saved: store that one again, and do not create a second.
- A form for reading only (`form.setReadOnly(true)`) gets *Close* by itself. One whose changes apply
  at once has no button: the reader closes the window, which applies the field they are in, and
  `showAndWait()` says whether any value applied.
- In a test the dialog is not shown: `dialog.getStage().getScene()` holds the form and its buttons,
  by the style classes `form-save` and `form-cancel`, and `dialog.isSaved()` says what came of it.

### Values from variables in a form

```java
Form form = new Form();
form.getVariables().setAll(
        new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org"),
        new FormVariable("mail.port", FormVariableType.NUMBER, "587"),
        new FormVariable("mail.password", FormVariableType.SECRET));

FormSection server = form.addSection("Server");
FormEntry<String> host = server.add("Host", 6, new TextInput()).required().bindable()
        .error(name -> name.contains("/") ? "takes the name only, without a folder" : null);
FormEntry<String> password = server.add("Password", 3, new PasswordInput()).required().bindable();

Function<FormEntry<String>, Setting> settingOf = entry -> entry.getVariable() != null
        ? new Setting(null, entry.getVariable()) : new Setting(entry.getValue(), null);
form.setOnSave(() -> {
    Login changed = new Login(settingOf.apply(host), settingOf.apply(password));
    return CompletableFuture.runAsync(() -> logins.store(changed))
            .thenApply(stored -> FormAnswer.done())
            .orTimeout(30, TimeUnit.SECONDS);
});

form.open(() -> {
    host.setValue(shown.host().typed());
    host.setVariable(shown.host().variable());
    password.setValue(shown.password().typed());
    password.setVariable(shown.password().variable());
});
```

- For an application that has variables, such as settings kept for each environment. The form gets
  them in `getVariables()`, with a type and, where it is known, the current value: a date in ISO
  form, a number with a point. Change the list whenever they change; what the fields offer and say
  follows.
- Each field that may take one gets `bindable()`, and then offers those of its input's type: numbers
  in a `NumberInput`, dates in a `DateInput`, schedules in a `CronInput`, secrets in a
  `PasswordInput`, texts in every other. `bindable(filter)` offers fewer. A switch and a `NodeInput`
  take none.
- Ask `getVariable()` before `getValue()`, wherever you read such a field: with a variable it gives
  the name, and the value is the empty one. Store the name and look its value up when you use the
  record, never store its current value. In `open` set both, as above: a name that is null is none.
- Do not make a field bindable that decides about others in a `showWhen` or a `requiredWhen`, such
  as the way to sign in: with a variable its value is the empty one, and the other fields show as if
  nothing was chosen. A rule that reads another field that is bindable finds nothing there, as in an
  empty one.
- A listener of yours that sets another field asks for its variable first, and leaves it alone if it
  has one.
- Write the rules as for a typed value. The form asks them about the variable's current value too,
  and says what they say as a warning, since it may be another one when it is used. A variable that
  is gone is an error by itself: write no rule for it.
- A secret is a `FormVariableType.SECRET` and has no value: one that comes with a value is refused.
  Do not hand it in as a text to have it shown or checked. What only the server can say about it
  goes to the field with `FormAnswer.failed(password, "was not accepted")`.
- Leave the inputs' `getBinding()` alone in a form, but for its texts: the form keeps the candidates
  and says what is missing.

### Any other control in a form

```java
TwinColumnSelector<String> selector = new TwinColumnSelector<>();
selector.setAvailableHeader("Groups");
selector.setSelectedHeader("Member of");
selector.setItems(allGroups, List.of());
ObjectProperty<List<String>> memberOf = new SimpleObjectProperty<>(List.of());
selector.getSelectedItems().addListener((ListChangeListener<String>) change ->
        memberOf.set(List.copyOf(selector.getSelectedItems())));
memberOf.addListener((observable, before, chosen) -> {
    if (!selector.getSelectedItems().equals(chosen)) {
        selector.setItems(allGroups, chosen);
    }
});

FormSection permissions = form.addSection("Permissions");
FormEntry<List<String>> groups = permissions
        .add("Groups", 6, new NodeInput<>(selector, memberOf)).hideLabel();
```

- `NodeInput` takes the control and a property with its value. Where the control has such a
  property, that is all: `new NodeInput<>(picker, picker.valueProperty())` for a `ColorPicker`.
  Where it has none, write the two listeners: what the user does goes into the property, and what is
  set in the property is shown.
- A list, a set or a map counts by what is in it. What the property holds when the entry is added
  decides for good how the form sets it. Begin with `List.of()`, as above, and the form sets another
  list with each value: set a new one with each change of the user too, as `List.copyOf` above.
- Begin with an `ObservableList` only where the control keeps that very list and shows every change
  in it, such as the items of a `ListView`:
  `new NodeInput<>(list, new SimpleObjectProperty<List<String>>(list.getItems()))`. The form then
  changes what is in that list and never sets the property, so a control that listens to the
  property alone is told of nothing.
- **Do not begin with `TwinColumnSelector.getSelectedItems()` or `KeyValueEditor.getEntries()`.**
  The selector would show a chosen item in both columns, and the editor's list does not tell of an
  edit in a row, so *Save* would stay disabled. Write the listeners, as above and below.
- An empty collection counts as nothing. Where the property began with a collection, `getValue()`
  never gives `null`, and `setValue(null)` sets an empty one.
- The form copies every collection in and out, as a usual list, set or map. Let the type of the
  entry be an interface, such as `List<String>`, not a class of your own.
- `hideLabel()` is for a control with headings of its own. Give the label all the same: it names the
  field in the footer and for a screen reader.
- The focus goes to the first part that takes it. Name another one as the third argument.
- Read-only disables the control, and it cannot be bound to a variable. An input of the library is a
  `FormInput` already: do not wrap it.
- A disabled list or table does not scroll. Where the control can be read-only by itself, switch
  that off with `setDisabledWhenReadOnly(false)` and bind the control's own property, as below.

A control whose entries change themselves, here the rows of a `KeyValueEditor`:

```java
KeyValueEditor editor = new KeyValueEditor();
editor.setTitle("Headers");
ObjectProperty<List<KeyValueEntry.Snapshot>> pairs = new SimpleObjectProperty<>(List.of());
ObservableList<KeyValueEntry> rows = FXCollections.observableArrayList(row -> new Observable[] {
        row.enabledProperty(), row.keyProperty(), row.valueProperty(), row.maskedProperty()});
editor.getEntries().addListener((ListChangeListener<KeyValueEntry>) change ->
        rows.setAll(editor.getEntries()));
rows.addListener((ListChangeListener<KeyValueEntry>) change -> pairs.set(editor.snapshot()));
pairs.addListener((observable, before, shown) -> {
    if (!editor.snapshot().equals(shown)) {
        editor.getEntries().setAll(shown.stream().map(pair -> new KeyValueEntry(
                pair.enabled(), pair.key(), pair.value(), pair.masked())).toList());
    }
});

NodeInput<List<KeyValueEntry.Snapshot>> input = new NodeInput<>(editor, pairs);
input.setDisabledWhenReadOnly(false);
editor.editableProperty().bind(input.readOnlyProperty().not());
FormEntry<List<KeyValueEntry.Snapshot>> headers = request.add("Headers", 6, input).hideLabel();
```

- The value is a list of `Snapshot`s, which do not change. `rows` tells of every edit in a row,
  which `getEntries()` does not.

### File or directory

```java
PathInput file = new PathInput();
file.setMode(PathMode.OPEN);
file.getFilters().add(new PathFilter("CSV files", List.of("*.csv")));
file.setBaseDirectory(Path.of("data"));
file.setValue("orders/2026.csv");
Optional<Path> path = file.toPath();
```

`PathMode` is `OPEN`, `SAVE` or `DIRECTORY`. With a base directory, a chosen path below it is
entered relative. `DirectoryMemory.setShared(DirectoryMemory.preferences(node))` makes every path
input start in the directory used last, also after a restart.

### Date

```java
DateInput due = new DateInput();
due.setMin(LocalDate.of(2026, 1, 1));
due.setDate(LocalDate.of(2026, 12, 31));
Optional<LocalDate> date = due.toDate();
String example = due.getExampleText();
```

The field writes and reads dates as the system's locale does, with the year in four digits, and
reads the ISO form too; `setPattern("dd/MM/yyyy")` sets another format. `toDate()` is empty when the
text is no date; report that with a message that shows `getExampleText()`, such as *Write it as in
31.12.2026*. Minimum and maximum grey out days of the calendar and check nothing: a date outside
them is the application's to report.

### Cron expression

```java
CronInput schedule = new CronInput();
schedule.setFormat(CronFormat.UNIX);
schedule.setValue("0 9 * * 1-5");
String meaning = schedule.getDescription();
String problem = schedule.getProblem();
```

The input checks the expression itself and shows the meaning or the problem under the field.
`getDescription()` is empty for an invalid text, `getProblem()` is empty for a valid one.
`setFormatSelectable(false)` fixes the format.

### Binding an input to a variable

```java
TextInput customer = new TextInput();
customer.getBinding().setBindable(true);
customer.getBinding().getCandidates().setAll(
        new BindingCandidate("customer.name", "Text"),
        new BindingCandidate("customer.city", "Text"));
List<String> boundNames = new ArrayList<>();
customer.getBinding().boundNameProperty().addListener(
        (observable, oldName, newName) -> boundNames.add(newName));
```

A bindable input shows a `{}` icon that lets the user pick one of the candidates in place of a typed
value. karthu-fx knows a variable by its name only: what the name means, and its value at run time,
are the application's. Use this only when the application has such variables. In a `Form` give the
variables to the form instead: see *Values from variables in a form*.

### Search

```java
ObservableList<String> cities = FXCollections.observableArrayList("Basel", "Bern", "Zürich");
FilteredList<String> shown = new FilteredList<>(cities);
ListView<String> list = new ListView<>(shown);
SearchInput search = new SearchInput();
search.filter(shown, city -> city);

SuggestionInput<String> city = new SuggestionInput<>();
city.getItems().setAll(cities);
city.setItemText(item -> item);
city.setSearchTexts(item -> List.of(item));
List<String> chosen = new ArrayList<>();
city.setOnItemChosen(chosen::add);
city.setChevronVisible(true);
city.setChevronText("Show all cities");
```

- `SearchInput.filter` sets the list's predicate from then on: do not set a predicate of your own
  on the same `FilteredList`. Matching ignores case, accents and the skin tone of an emoji.
- `SearchInput` and `SuggestionInput` are no form inputs: they have a text, not a value, and do
  not go into a `FormField`.
- `SuggestionInput<T>`: `setItemText` is what goes into the field, `setSearchTexts` what is
  searched, `setOnItemChosen` what happens on Enter or a click.
- `setChevronVisible(true)` adds a chevron that opens and closes the list with the mouse, for a
  field that serves as a filterable combo box; off by default. `setChevronText` is its tooltip.
- A `SearchInput` searches a Markdown view instead of a list with `search(view)`, see
  *Search in a Markdown view* below. A field filters a list or searches a view, one at a time.

### Markdown

```java
MarkdownView view = new MarkdownView("# Release notes\n\nSee [the guide](https://example.com/guide).");
List<String> opened = new ArrayList<>();
view.setOnLinkAction(opened::add);
view.setImageBase(Path.of("docs").toUri().toString());
view.setRemoteImages(false);
view.getCodeLanguages().put("todo", code -> {
    List<CodePiece> pieces = new ArrayList<>();
    int at = code.indexOf("TODO");
    while (at >= 0) {
        pieces.add(new CodePiece(at, at + 4, CodeCategory.KEYWORD));
        at = code.indexOf("TODO", at + 4);
    }
    return pieces;
});
view.setZoom(1.25);
view.setLeftMargin(48);
view.setRightMargin(48);
view.updateMarkdown("# Release notes\n\nNow with search.\n\nSee [the guide](https://example.com/guide).");
int editorLine = view.searchMatchSourceLine().orElse(view.topSourceLine().orElse(1));
List<Integer> editorLines = new ArrayList<>();
view.setContextMenuCallback((items, place) -> {
    MenuItem openInEditor = new MenuItem("Open in Editor");
    openInEditor.setOnAction(event -> editorLines.add(place.sourceLine().orElse(editorLine)));
    items.addAll(new SeparatorMenuItem(), openInEditor);
});
```

- The view opens no link by itself: without `setOnLinkAction` a click does nothing. The handler
  gets the address as written.
- Relative image addresses resolve against `setImageBase`. Images from the internet load only
  after `setRemoteImages(true)`.
- Java, Pascal, JSON, YAML, SQL, XML/HTML, Bash, PowerShell and Markdown are coloured without any
  setup.
  An own language is a `CodeLexer` in `getCodeLanguages()` under the name used after the fence.
- `setMarkdown` shows another document, from the top. `updateMarkdown` sets a new version of the
  shown one, such as a file read again after it changed, and keeps the reader's place and the
  pictures of images whose address stays. It throws while `markdownProperty()` is bound.
- Both render only the blocks that changed, so a live preview can hand the view the editor's text
  on every key: with `updateMarkdown`, which keeps the reader's place. `setMarkdown` and a binding
  show each text from the top.
- From 1.1.0-RC2 on, `topSourceLine()` and `searchMatchSourceLine()` tell which line of the
  Markdown text the reader is looking at, as an `OptionalInt` counted from 1: the first block whose
  top is in the visible area (a list item, a table row or a code line where the edge cuts a list,
  table or code block), and the block, row or code line of the current search match. Use them to
  open the file in an editor at that line; both are empty without a document or a match.
- From 1.1.0-RC2 on, `setContextMenuCallback` adds the application's entries to the view's context
  menu: the callback runs on every opening, after the built-in entries are in place, so add yours
  to the list it gets (do not replace the menu). Its `ContextMenuPlace` holds the source line under
  the right click, empty in the margins; fall back to the lines above.
- The space left and right of the text is `setLeftMargin` and `setRightMargin`, in pixels at 100 %:
  the zoom scales them, and a narrow view shrinks them so the text keeps 300 pixels, so they need
  no computing against the view's width. Not a number, the default, keeps the theme's 14 pixels.
  Do not pad the view or a box around it for this.
- The view scrolls by itself: do not put it into a `ScrollPane`. Give it the room it may grow into
  (`VBox.setVgrow(view, Priority.ALWAYS)`). A view fitted to its content (below) does not scroll.
- It renders a subset of CommonMark with GFM tables and GFM task lists; raw HTML shows as source.
- Task list items (`- [ ] open`, `- [x] done`) show as check boxes the reader cannot tick: the
  view never changes its text and has no event for a click on them. Their tooltip, also the
  screen reader's text, is `setTaskOpenText` and `setTaskDoneText`.

From 1.1.0-RC3 on, common emojis show as small drawings, the same on every system, and so do a typed
smiley (`:-)`, `;-)`, `<3`) and an emoji's name as on GitHub (`:rocket:`, `:+1:`):

```java
MarkdownView grammar = new MarkdownView("Released :rocket:\n\nA list ends with :) and a map with :|");
grammar.setConvertSmileys(false);
```

- Convert nothing yourself before you set the text: the view finds smileys and names, leaves code,
  addresses and what only looks like one (`x<3`, `**Attention :**`) alone, and copies and searches
  each as the emoji's character.
- `setConvertSmileys(false)` leaves smileys as typed, for texts that mean the marks themselves, and
  `setConvertEmojiNames(false)` the names; both are on by default. For a single one the user puts a
  backslash before it. The emojis' own characters always show as drawings.
- Which emojis have a drawing, with all their names and smileys: [`emojis.md`](emojis.md). Any other
  shows as the system's fonts have it, and its name in colons stays text.
- A `ChatView` has the same two switches for its messages, their quotes and the reply bar.

From 1.1.0-RC3 on, a Markdown text among others in a list, such as a chat message, is sized to its
text instead of scrolling:

```java
MarkdownView message = new MarkdownView("A short **message** with `code`.\nTyped on two lines.");
message.setFitToContent(true);
message.setKeepLineBreaks(true);
message.setZoomBarVisible(false);
message.setMaxWidth(480);
VBox card = new VBox(message);
card.setFillWidth(false);
```

- Fitted, the view is as high as its whole document at the width it gets, and as wide as its
  widest line up to `setMaxWidth`: a short text gives a narrow view, a long one wraps at the
  maximum. It follows a new text, width or zoom by itself; set no sizes of your own.
- It shows no scroll bars and hands the mouse wheel on, so the list around it scrolls. A code block
  or a table wider than the view still scrolls sideways inside it.
- `setKeepLineBreaks(true)` shows a single line break as a line break, as a chat shows what the
  user typed on several lines; without it, Markdown makes it a space. A blank line still starts a
  paragraph.
- A parent that stretches its children makes the view as wide as the parent allows: put it into a
  box that gives it its preferred width, such as a `VBox` with `setFillWidth(false)`.
- The list that holds such views, a `ListView` or a `VBox` in a `ScrollPane`, scrolls them.

### Search in a Markdown view

```java
MarkdownView document = new MarkdownView("# Offices\n\nZürich and Bern.\n\nThe office in Zurich opens at nine.");
SearchInput searchField = new SearchInput();
searchField.search(document);
HBox.setHgrow(searchField, Priority.ALWAYS);
VBox reader = new VBox(8, new HBox(8, searchField), document);
VBox.setVgrow(document, Priority.ALWAYS);

MenuItem findNext = new MenuItem("Find next");
findNext.setAccelerator(new KeyCodeCombination(KeyCode.F3));
findNext.setOnAction(event -> document.nextSearchMatch());
CheckMenuItem upwards = new CheckMenuItem("Search upwards");
upwards.selectedProperty().addListener((observable, wasOn, isOn) ->
        document.setSearchDirection(isOn ? SearchDirection.BACKWARD : SearchDirection.FORWARD));
```

- From 1.1.0-RC2 on. `search(view)` is the one call: the field's text becomes the view's search,
  the view marks every match and scrolls to the current one, and the field counts them (*zurich*
  typed, it shows *1 of 2*), goes to the next and the previous match with Enter and Shift+Enter
  and has arrows for the mouse. `search(null)` disconnects; the view keeps its search.
- The search ignores case, accents and the skin tone of an emoji, and takes the text as one piece:
  *the office* finds the two words together, not every *the*. It finds the text of headings,
  paragraphs, lists, quotes, code blocks and tables, never link addresses, list markers or the alt
  text of pictures.
- For the application's own controls the view has `getSearchMatchCount()`,
  `getSearchMatchIndex()` (from 0, -1 without a match), `nextSearchMatch()`,
  `previousSearchMatch()`, `clearSearch()` and the direction, `FORWARD` by default. The field
  follows a search set or cleared on the view.
- Translate the arrows' tooltips with `setPreviousMatchText` and `setNextMatchText`, the counter
  with `setMatchCountFormat` (*{0} of {1}*, as for a list).

### Commands and their keys

```java
MarkdownView documentView = new MarkdownView("# Notes");
Button saveButton = new Button("Save");
MenuItem saveItem = new MenuItem("Save");
Scene scene = new Scene(new VBox(saveButton, documentView));
List<String> saved = new ArrayList<>();

CommandRegistry registry = new CommandRegistry(scene);
CommandGroup file = registry.addGroup("file", "File");
CommandGroup view = registry.addGroup("view", "View");
CommandContext inDocument = registry.addContext("document", "Document", documentView);

Command save = registry.addCommand(file, "file.save", "Save",
        Shortcut.of(KeyCode.S, Shortcut.Modifier.CTRL), () -> saved.add(documentView.getMarkdown()));
registry.addCommand(view, "view.zoom-in", "Zoom in", Shortcut.of('+', Shortcut.Modifier.CTRL),
        () -> documentView.setZoom(documentView.getZoom() + 0.25));
registry.addFixedCommand(view, inDocument, "document.copy", "Copy",
        Shortcut.of(KeyCode.C, Shortcut.Modifier.CTRL), null);
save.bind(saveItem);
save.bind(saveButton);
Tooltip saveTip = new Tooltip();
saveTip.textProperty().bind(Bindings.when(save.shortcutDisplayTextProperty().isEmpty())
        .then("Save")
        .otherwise(Bindings.concat("Save (", save.shortcutDisplayTextProperty(), ")")));
saveButton.setTooltip(saveTip);

registry.setChangedShortcuts(storedKeys());
registry.changedShortcutsProperty().addListener(
        (observable, oldKeys, newKeys) -> storeKeys(newKeys));
```

- From 1.1.0-RC2 on. One registry per window, for its scene; a second one for the same scene is
  refused. Groups and commands show in the dialog in the order they are added; an id is stable,
  since it names the command in the kept keys.
- A command runs when its key is pressed anywhere in the window, never while it is disabled
  (`setDisabled`, or bind `disabledProperty()`): a disabled command leaves its key to the next
  command outward. A focused text field keeps its own editing keys (Ctrl+C, X, V, A, Z).
- `addContext` names a part of the window by its node. Its commands, added with the
  `addCommand` that takes a context, run while the focus is inside that node and win over the
  window's commands on the same key there; contexts nest as their nodes do.
- `bind(menuItem)` gives the item the command's action, disabled state and current key as its
  accelerator; `bind(button)` the action and the disabled state. A fixed command without an
  action cannot be bound.
- `Shortcut.of(KeyCode, ...)` for letters, digits, function and named keys; `Shortcut.of(char,
  ...)` for punctuation, which runs with Shift or without and on the numeric keypad's key, and
  without Shift also on the key that types it with Shift unless that is a letter or digit key
  (Ctrl and `=` on a US keyboard run *Ctrl++*; a command on *Ctrl+=* wins there). A digit also
  runs on the keypad's digit.
- `saved` stands for what the application's *Save* does, `storedKeys` and `storeKeys` for its
  own settings. The kept map holds only the keys that differ from their defaults
  (`file.save=Ctrl+Shift+S`, an empty text for a removed key). Hand it back once, after every
  command is added; an entry the registry cannot use is skipped and logged, so do not check it
  yourself. `resetShortcuts()` puts every key back.

### The keys dialog and the editor

```java
MenuItem keyboardShortcuts = new MenuItem("Keyboard shortcuts");
keyboardShortcuts.setOnAction(event -> new ShortcutsDialog(owner, registry).showAndWait());

ShortcutsEditor editor = new ShortcutsEditor(registry);
Button applyKeys = new Button("Apply");
applyKeys.disableProperty().bind(editor.hasChangesProperty().not().or(editor.hasConflictsProperty()));
applyKeys.setOnAction(event -> editor.apply());
Button discardKeys = new Button("Discard");
discardKeys.disableProperty().bind(editor.hasChangesProperty().not());
discardKeys.setOnAction(event -> editor.discard());
```

- `ShortcutsDialog` is the dialog: its *Apply* hands the user's changes to the registry, which
  reports them through `changedShortcutsProperty()`, so the keys are kept by the listener above.
  `showAndWait()` says whether the user applied. Give it the owner window, as every karthu-fx
  dialog.
- `ShortcutsEditor` is the dialog's content as a node, for a settings page of the application's
  own: it works on a copy of the keys until `apply()`, and `discard()` drops the copy. Keep
  *Apply* disabled while `hasConflicts()` is true, as the dialog does.
- Every text of the dialog and the editor is a property with an English default
  (`setTitle`, `setSearchPromptText`, `setNotAssignedText` and so on).

### Navigation tree

```java
TreeItem<String> pages = new TreeItem<>("Guide");
TreeItem<String> start = new TreeItem<>("Getting Started");
start.getChildren().addAll(new TreeItem<>("Installation"), new TreeItem<>("First Window"));
pages.getChildren().addAll(start, new TreeItem<>("Release Notes"));

NavigationTree<String> guide = new NavigationTree<>(pages);
guide.setIconFunction(page -> page.equals("Getting Started") ? null : BootstrapIcons.FILE_TEXT);
guide.setSearchTextFunction(page -> page + "\n" + summaryOf(page));
guide.setOpenMode(OpenMode.SELECTION);
List<String> openedPages = new ArrayList<>();
guide.setOnOpen(page -> {
    if (!page.equals("Getting Started")) {
        openedPages.add(page);
    }
});
guide.setPlaceholder(new Label("No pages yet"));
guide.select("Installation");
```

- From 1.1.0-RC2 on. The tree shows the application's own tree items under the hidden root and
  follows every change of them. The text of an entry is the value's string form; for values of
  another type set `setTextFunction`. The icon function gives an Ikonli icon or null for none.
- `OpenMode.DOUBLE_CLICK`, the default, opens an entry on a double click or Enter, as a file
  manager does; `OpenMode.SELECTION` as soon as the user selects it, as a list of pages does. The
  handler gets the application's value, also a folder's: ignore what you have no use for. A
  selection from code (`select`) opens nothing.
- The search field above the tree (`getSearchInput()`) narrows it by karthu-fx's search rule; a
  folder whose own name matches keeps all its entries, and emptying the field gives the tree back
  folded as the user left it. `setSearchTextFunction` lets the search find an entry by a text the
  tree does not show, such as a summary; `summaryOf` stands for the application's own text. Do not
  filter the tree items yourself and put no search field of your own above the tree.
- `getTreeView()` takes a context menu or cells of the application's own; such a cell marks the
  hits with `getSearchInput().highlight(text)`. Used alone, without a side bar, the tree's
  `getHeaderButtons()` (Expand All and Collapse All) are the application's to place.

### Side bar

```java
ListView<String> notes = new ListView<>(FXCollections.observableArrayList("Call the printer service"));
Button newNote = new Button();
newNote.getStyleClass().add("icon-button");
newNote.setGraphic(new FontIcon(BootstrapIcons.PLUS));
newNote.setTooltip(new Tooltip("New Note"));
newNote.setOnAction(event -> notes.getItems().add("A new note"));
MenuItem clearNotes = new MenuItem("Clear Notes");
clearNotes.setOnAction(event -> notes.getItems().clear());
IntegerProperty unreadNotes = new SimpleIntegerProperty(2);

SideBarTab guideTab = new SideBarTab("guide", "Guide", BootstrapIcons.BOOK, guide);
SideBarTab notesTab = new SideBarTab("notes", "Notes", BootstrapIcons.STICKY, notes);
notesTab.getHeaderButtons().add(newNote);
notesTab.getMenuItems().add(clearNotes);
notesTab.badgeProperty().bind(unreadNotes);
notesTab.setBadgeTextFormat("{0} unread");
SideBar sideBar = new SideBar();
sideBar.getTabs().addAll(guideTab, notesTab);

BorderPane window = new BorderPane(new TextArea());
window.setLeft(sideBar);
Scene scene = new Scene(window, 1000, 700);
ThemeManager.apply(scene);
CommandRegistry registry = new CommandRegistry(scene);
sideBar.registerCommands(registry, registry.addGroup("view", "View"), "sidebar");

BooleanProperty canLock = new SimpleBooleanProperty(true);
Command lockCommand = registry.addCommand(registry.addGroup("window", "Window"), "window.lock", "Lock Window",
        Shortcut.of(KeyCode.L, Shortcut.Modifier.CTRL), this::lockWindow);
lockCommand.disabledProperty().bind(canLock.not());
SideBarAction lockAction = new SideBarAction("Lock", BootstrapIcons.LOCK, lockCommand);
lockAction.visibleProperty().bind(canLock);
sideBar.getActions().add(lockAction);

sideBar.setContentWidth(storedWidth());
for (SideBarTab tab : sideBar.getTabs()) {
    if (tab.getId().equals(storedTabId())) {
        sideBar.setSelectedTab(tab);
    }
}
sideBar.setCollapsed(storedCollapsed());
InvalidationListener keepLayout = observable -> storeLayout(sideBar.getContentWidth(),
        sideBar.getSelectedTab() == null ? "" : sideBar.getSelectedTab().getId(), sideBar.isCollapsed());
sideBar.contentWidthProperty().addListener(keepLayout);
sideBar.selectedTabProperty().addListener(keepLayout);
sideBar.collapsedProperty().addListener(keepLayout);
```

- From 1.1.0-RC2 on. `guide` is the navigation tree of the sample above. Place the side bar beside
  the content like any node; on the right, `window.setRight(sideBar)` with
  `sideBar.setSide(Side.RIGHT)`. A click on a stripe button opens its tab beside the content, a
  click on the open tab, the hide button or *Hide* in the menu collapse the side bar to its stripe.
- A tab's id is stable: the application keeps it, and the id of the tab's command is made from it
  (`sidebar.show.guide`). Every tab has a content node of its own, since a node sits in one
  place only.
- A tab's own header buttons stand before the content's (a navigation tree's Expand All and
  Collapse All): `icon-button`s with an icon and a tooltip, only for what more than 5 % of the
  users need; the rest goes into `getMenuItems()`. A content of the application's own adds its
  buttons and items, and says where the focus goes, by implementing `SideBarContent`.
- From 1.1.0-RC3 on, a tab's badge shows a count on its stripe button, also while the side bar is
  collapsed: bind `badgeProperty()` to the application's own count, here `unreadNotes`; zero or
  less shows no badge, a count above 99 shows as *99+*. `setBadgeTextFormat` says what it counts
  (*{0} new* by default): the stripe button's tooltip and accessible text name the whole count,
  *Notes, 2 unread (Alt+2)*. Do not draw a badge of your own over the stripe.
- A side bar whose menus hold only *Hide* leaves the menu button out with
  `sideBar.setMenuButtonVisible(false)` (from 1.1.0-RC3): the hide button does the same, and a right
  click on the header still opens the menu.
- From 1.1.0-RC3 on, `getActions()` takes buttons at the foot of the stripe, below the tabs, that
  run an action and open no tab: a `SideBarAction` has a text, its button's tooltip and accessible
  text, an icon, and a `Runnable` or, for an action with a key, that key's `Command`, which a click
  runs and whose key the tooltip names, *Lock (Ctrl+L)*. A click leaves the open tab, the collapsed
  flag and the focus as they were. As the tabs' buttons, an action's is no stop of the Tab key: the
  command's key reaches it. Hide an action while it does not apply, here while `canLock` is false,
  and disable its command with it, so that neither the button nor the key runs; a hidden action
  takes no room. `lockWindow` stands for the application's own action; a window that also shows a
  chat conceals its secrets in this command first, see *Chat* below. Put no button of your own
  beside the stripe.
- `registerCommands` adds *Show Guide* and *Show Notes* on Alt+1 and Alt+2, *Hide Side Bar* on
  Shift+Escape while the focus is in the side bar, and *Search in Side Bar* without a key; the
  stripe's tooltips name the keys. Register once, before `registry.setChangedShortcuts(...)`
  hands back the user's keys. A second side bar passes `false` as a fourth argument: its tabs'
  commands come without keys, and its *Hide Side Bar* keeps Shift+Escape, which holds in its own
  side bar only. Without a registry there are no keys.
- The side bar stores nothing: `storedWidth`, `storedTabId`, `storedCollapsed` and `storeLayout`
  stand for the application's own settings. Set the limits (`setMinContentWidth`,
  `setMaxContentWidth`, 160 and 600 pixels by default) before the width, which is kept within
  them.
- Translate with `setMoreText`, `setHideText`, `setShowTabCommandFormat("{0} anzeigen")`,
  `setHideCommandName`, `setSearchCommandName` and `setCommandContextName`, a tab's
  `setBadgeTextFormat("{0} ungelesen")`, and the tree's `setExpandAllText`, `setCollapseAllText`
  and `setNoMatchesText`.

### Chat

```java
ChatModel model = new ChatModel();
ChatPerson lena = new ChatPerson("lena", "Lena");
ChatPerson anna = new ChatPerson("anna", "Anna");
anna.setOnline(true);
anna.setColor(Color.web("#F2C94C"));
ChatRoom withAnna = new ChatRoom("room-17", ChatRoomKind.DIRECT, "Anna");
withAnna.getMembers().addAll(lena, anna);
ChatMessage plan = new ChatMessage(41, anna, Instant.parse("2026-12-08T09:15:00Z"),
        new ChatContent.Text("The **plan** is ready."));
plan.setNote("Sent at 09:40 by Anna's clock, 25 minutes from the server's time.");
withAnna.getMessages().add(plan);
withAnna.getMessages().add(new ChatMessage(42, anna, Instant.parse("2026-12-08T09:16:00Z"),
        new ChatContent.Secret("WLAN Zuhause", "correct horse battery staple")));
withAnna.setHasOlder(true);
withAnna.setUnreadCount(1);
model.setMe(lena);
model.getRooms().add(withAnna);
model.setLayout(storedChatLayout());
model.getSounds().setAll(ChatSound.standard(model.getTexts()));
model.setSoundsOff(storedSoundsOff());
withAnna.setNotificationSound(model.getSounds().getFirst());
withAnna.setVolume(0.7);

IntegerProperty unread = new SimpleIntegerProperty();
InvalidationListener sumUnread = observable -> unread.set(
        model.getRooms().stream().mapToInt(ChatRoom::getUnreadCount).sum());
for (ChatRoom room : model.getRooms()) {
    room.unreadCountProperty().addListener(sumUnread);
}
sumUnread.invalidated(null);
ChatList list = new ChatList(model);
SideBarTab chats = new SideBarTab("chats", "Chats", BootstrapIcons.CHAT_DOTS, list);
chats.badgeProperty().bind(unread);
chats.badgeTextFormatProperty().bind(model.getTexts().unreadTextProperty());
SideBar sideBar = new SideBar();
sideBar.setMenuButtonVisible(false);
sideBar.getTabs().add(chats);

SystemFiles systemFiles = new SystemFiles(getHostServices()::showDocument);
ChatView view = new ChatView(model);
view.setOnSend((room, markdown) -> backend.send(room, markdown));
view.setOnSendSecret((room, secret) -> backend.sendSecret(room, secret));
view.setOnLoadOlder(room -> backend.loadOlder(room));
view.setOnSendFiles((room, paths) -> paths.forEach(path -> backend.upload(room, path)));
view.getFileSources().add(new ChatFileSource("From my files...", room -> openOwnFilesDialog(room)));
view.setOnCancel(file -> backend.cancel(file));
view.setOnRetry(file -> backend.retry(file));
view.setOnDismiss(file -> model.getOpenRoom().getUploads().remove(file));
view.setOnSave((file, path) -> backend.download(file, path));
view.setOnOpenFile(file -> systemFiles.open(file.getSavedTo())
        .whenComplete((done, failure) -> reportFailure(failure)));
view.setOnShowInFolder(file -> systemFiles.showInFolder(file.getSavedTo())
        .whenComplete((done, failure) -> reportFailure(failure)));
view.setOnDelete(message -> backend.delete(message));
view.setOnOpenLink(address -> openLink(address));
view.setOnTyping((room, typing) -> backend.typing(room, typing));
view.setSecretShowTime(Duration.ofSeconds(15));
view.setSecretClipboardTime(Duration.ofSeconds(45));

model.openRoomProperty().addListener((observable, before, room) -> {
    if (room != null && room.getUnreadCount() > 0) {
        backend.markRead(room);
        room.setUnreadCount(0);
    }
});
model.showMeOnlineProperty().addListener((observable, before, show) -> backend.showMeOnline(show));
model.layoutProperty().addListener((observable, before, layout) -> storeChatLayout(layout));
model.soundsOffProperty().addListener((observable, before, off) -> storeSoundsOff(off));
withAnna.notificationSoundProperty().addListener(observable -> storeSound(withAnna));
withAnna.volumeProperty().addListener(observable -> storeSound(withAnna));

BorderPane window = new BorderPane(view);
window.setLeft(sideBar);
Scene scene = new Scene(window, 1100, 700);
ThemeManager.apply(scene);
CommandRegistry registry = new CommandRegistry(scene);
CommandGroup chat = registry.addGroup("chat", "Chat");
view.registerCommands(registry, chat, "chat");
list.registerCommands(registry, chat, "chats");
scene.windowProperty().flatMap(Window::focusedProperty).addListener((observable, was, focused) -> {
    ChatRoom room = model.getOpenRoom();
    if (Boolean.TRUE.equals(focused) && room != null && room.getUnreadCount() > 0) {
        model.readerReturns();
        backend.markRead(room);
        room.setUnreadCount(0);
    }
});
Command lockCommand = registry.addCommand(registry.addGroup("window", "Window"), "window.lock", "Lock Window",
        Shortcut.of(KeyCode.L, Shortcut.Modifier.CTRL), () -> {
            view.concealSecrets();
            lockWindow();
        });
```

- From 1.1.0-RC3 on. `backend` stands for the application's connection to its chat server. It
  answers `send`, `sendSecret` and `loadOlder` with a stage that it completes on its own thread, and
  it changes the model on the JavaFX Application Thread (`Platform.runLater`): a new message into
  the room's `messages` and its file into `files`, a message whose author or file it learns only
  later replaced at its index (`set`), which keeps *New messages* above it, a room's `unreadCount`
  (the messages by others that were not deleted) while the room is not open, a file's transfer and
  `savedTo`, a message's `deletedAt`, a person's `online` and `color`, the model's `connection`,
  and a file another device uploads into the room's `arrivingFiles`. `storedChatLayout`,
  `storeChatLayout` and `openLink` stand for the application's own settings and the browser,
  `reportFailure` for its usual way of reporting a failed action, and `openOwnFilesDialog` for a
  dialog of the application's own, such as of the files its backend keeps already.
- `onTyping` (from 1.1.0-RC3) reports the reader's typing for `backend.typing` to send to the
  others in the room: `true` at the reader's first change of a blank input, in *Text*, *Code* and
  *Secret* alike, and again every 3 seconds while the reader goes on; `false` when the reader
  makes the input blank, opens another room or none, changes nothing for 5 seconds, or switches
  *Show me online* off. A send ends the typing without `false`: the message ends the others' hint.
  The view owns this timing and sends nothing in the personal room, while *Show me online* is off,
  for a draft it puts back when a room opens, or for attached files. Pass every call on as it
  comes, and never call the handler yourself, so that every application on one backend behaves
  alike.
- This `onSendFiles` sends each file alone, so that several files the reader sends at once show
  as a card each. Take the `onSendFiles` of *Files of one send* below instead, which gives them
  one group and so one entry. The view calls it when the reader sends: the paperclip, a drop and
  a paste attach the files to the input, and Enter sends the text first, then the files.
- `SystemFiles` (from 1.1.0-RC3) opens a saved file with the program the system assigns to it and
  shows it selected in Explorer or the Linux file manager; on other systems it hands the URI to
  the host services. Use it for *Open* and *Show in folder*, not `showDocument`, which hands a path
  on as a web address and may open the browser. Its stages complete on a background thread and
  `failure` is null when it worked: `reportFailure` hands a failure to the JavaFX Application
  Thread before it shows it. Links in messages stay with `openLink`.
- A person's `color` is the colour she chose for her circle, as the backend reports it, such as
  Anna's light yellow; leave it null for the automatic colour, which the chat derives from her id.
  The chat draws her initials black or white on it, whichever reads better, the same in both
  appearances, so do not pick the initials' colour or a colour per appearance yourself.
- While the window is in the background, the backend leaves what arrives in the open room unread.
  When the window comes back, the last listener calls `model.readerReturns()` and only then marks
  the room read: the model reads the count first, and the view draws *New messages* above what
  arrived meanwhile.
- A message the reader's devices cannot verify gets `setVerified(false)` and the reason in
  `setVerificationNote`, which the mark *Not verified* shows in its tooltip. A message's `note` is
  the application's words on it, verified or not, such as the hint on Anna's message that its time
  is far from the server's: the card shows a small icon beside the message's time with the note in
  its tooltip, and on a message that is not verified the note also in the mark's tooltip, after the
  verification note. Leave it null for a message without a hint, which then shows no icon.
- A message's content is a `ChatContent.Text`, its Markdown, or a `ChatContent.Secret`, a label and
  a value such as a password: the card shows the label, exactly eight stars and *Show*, which
  reveals the value for the view's `secretShowTime`; the search finds the label, never the value.
  Its copy button and *Copy secret* put the value on the clipboard and clear it after
  `secretClipboardTime`: copy a secret no other way. Set `onSendSecret` to offer the input's mode
  *Secret*, a label and a masked value; the handler gets a `ChatContent.Secret`, whose `toString`
  leaves the label and the value out: log neither, nor put them into the stage's reason. A message
  without content is one the device cannot read yet: set its content once it can. Set
  `secretShowTime` and `secretClipboardTime` from the application's settings, any time above zero
  (10 and 30 seconds unless set), and bound them there.
- When the application locks its window or otherwise takes the chat out of the reader's sight,
  call `view.concealSecrets()` first (from 1.1.0-RC3), as the command *Lock Window* does here:
  every revealed value hides, the value of a secret being written masks again, and the clipboard
  is cleared while it still holds a secret the view copied, its countdown ending; the drafts and the
  open room stay. `lockWindow` stands for the application's own lock, which covers the window.
  `lockCommand` is the side bar sample's, with the concealment in its action. A registry refuses a
  second group `window` and a second command `window.lock` with an `IllegalArgumentException`, so
  a window with both samples adds this one in place of the side bar sample's and hands it to the
  lock action there.
- The list and the view share the model: a click on a row opens its room in the view. The view's
  commands hold while the focus is in it: Ctrl+F searches the conversation, Ctrl+Shift+1 and
  Ctrl+Shift+2 show the tabs *Chat* and *Files*, Ctrl+Shift+E (*Insert emoji*, `chat.emoji`) opens
  the emoji picker. The keys it handles itself (Enter, Shift+Enter, Escape, Delete, Ctrl+Shift+V,
  Shift+F10) it adds as fixed commands, so do not add them again;
  the list adds its Shift+F10 the same way, with a prefix of its own. Register them once, before the registry gets
  the user's keys back with `setChangedShortcuts`.
- A room's `saveMode` and `saveFolder` are the reader's per device: store them when they change, as
  the layout, and set them again at start. Tell the model the reader's storage with
  `setStorageUsed` and `setStorageLimit` to show *9.8 GB of 50 GB used* under the files.
- A table of files of the application's own beside the chat, such as the reader's files on the
  server, shows a file's actions as the chat does, on a file's card and in the tab *Files* (from
  1.1.0-RC3):
  `ChatFileAction.SAVE.iconButton(model.getTexts())` and its siblings `OPEN`, `SHOW_IN_FOLDER`,
  `CANCEL` and `RETRY` give the same icons with the chat's texts as tooltips, and
  `ColumnFit.apply(table)` the same column widths.
- Translate through the model's texts, such as `model.getTexts().setUnreadText("{0} ungelesen")`,
  which the tab's badge follows here, and `setChooseConversationText`. The input's context menu is
  the view's own, so its entries *Undo* to *Select all* are texts of the model too
  (`setInputUndoText` to `setInputSelectAllText`): translate them with the others.

### Files of one send

```java
view.setGroupTileLimit(8);
view.setOnSendFiles((room, paths) -> {
    ChatFileGroup group = paths.size() < 2 ? null
            : new ChatFileGroup(UUID.randomUUID().toString(), paths.size());
    for (Path path : paths) {
        String name = path.getFileName().toString();
        ChatFile upload = new ChatFile(name, path.toFile().length(),
                URLConnection.guessContentTypeFromName(name), model.getMe(), Instant.now(), group);
        room.getUploads().add(upload);
        backend.upload(room, path, upload);
    }
});
backend.setOnSent((room, upload, sent) -> {
    room.getUploads().remove(upload);
    room.getMessages().add(new ChatMessage(sent.number(), model.getMe(), sent.sentAt(), null, upload));
    room.getFiles().add(upload);
});
Set<String> countedGroups = new HashSet<>();
backend.setOnFileMessage((room, received) -> {
    ChatFileGroup group = received.groupId() == null ? null
            : new ChatFileGroup(received.groupId(), received.groupCount());
    ChatFile file = new ChatFile(received.name(), received.size(), received.type(), received.sender(),
            received.sentAt(), group);
    room.getMessages().add(
            new ChatMessage(received.number(), received.sender(), received.sentAt(), null, file));
    room.getFiles().add(file);
    boolean firstOfItsGroup = group == null || countedGroups.add(group.id());
    if (firstOfItsGroup && received.sender() != model.getMe() && room != model.getOpenRoom()) {
        room.setUnreadCount(room.getUnreadCount() + 1);
    }
});
```

- From 1.1.0-RC3 on. This `onSendFiles` takes the place of the *Chat* sample's. The files of one
  call with two or more paths, the files the reader attached and sent together, get one
  `ChatFileGroup`, a fresh id and the number of paths, in the `ChatFile` of every upload; one path
  goes without a group, as before. A `ChatFileSource` whose dialog sends several files at once
  gives them a group the same way.
- `backend.upload` sends the file as a message of its own, one after the other as before, carries
  the id and count of its group (`upload.getGroup()`) along with the message, and sets the upload's
  transfer while it moves. Once the server took the file, the backend calls the handler of
  `setOnSent` on the JavaFX Application Thread with the message's number and time: the message
  gets the upload's own `ChatFile` object, never a copy, so that the sent file keeps the place
  where the reader sent it.
- `received` stands for what the server delivers of a file's message, another member's or one the
  reader sent from another device, with the group's id and count when the sender's application
  sent them along. The `ChatFile` of each such message gets a group of that id and count, and the
  view folds the messages of one id into one entry where the first of them stands, which grows as
  the files arrive. A message without them shows as a single file, as one from an application
  that sends no groups.
- A group counts as one unread message: `countedGroups` keeps the groups the application counted
  or the reader saw in the open room, so a room's `unreadCount` rises for the first file of a send
  and not for its later ones. The chat plays its notification sound once, and *New messages*
  stands above the entry.
- The view does the rest. The entry's header goes by its author, *Sending 22 files* or *22 files
  sent* on every device of the sender and *3 of 22 files* for the others. *Cancel all*, *Retry
  the files not sent*, the entry's close button, *Save all...* and *Delete all* call `onCancel`,
  `onRetry`, `onDismiss`, `onSave` and `onDelete` once per file, and a tile calls its file's
  handlers, so there is no handler to add. The tab *Files* keeps one row per file.
- `groupTileLimit`, 6 unless set: a group of at most this many files shows a tile per file, a
  larger one its summary with *Show all 22 files*, from its first file on. Translate the entry's
  texts through the model's texts, such as `setFileGroupText("{0} Dateien")`.

### A chat room's state

```java
ChatRoom birthday = new ChatRoom("room-23", ChatRoomKind.GROUP, "Birthday");
birthday.getMembers().addAll(lena, anna);
birthday.setMark("Invitation");
birthday.setNotice(new ChatNotice("Anna invites you to this room.", List.of(
        new ChatAction.Run("Accept", () -> backend.accept(birthday)),
        new ChatAction.Run("Decline", () -> backend.decline(birthday)))));
ChatLine made = new ChatLine(Instant.parse("2026-12-08T09:00:00Z"), "Anna made the room");
made.setNote("For Ben's birthday on 20 December.");
birthday.getLines().add(made);
birthday.setUnreadCount(1);
birthday.setUnreadBesidesMessages(1);
model.getRooms().add(birthday);

ChatPerson ben = new ChatPerson("ben", "Ben");
ChatRoom family = new ChatRoom("room-31", ChatRoomKind.GROUP, "Family");
family.getMembers().addAll(lena, anna);
family.getMemberLines().setAll(
        new ChatMemberLine(lena, "Creator", List.of()),
        new ChatMemberLine(anna, "Member", List.of(
                new ChatAction.Confirm("Remove", "Remove Anna?", () -> backend.remove(family, anna)))));
family.getRoomActions().setAll(
        new ChatAction.AskPersons("Invite", List.of(ben), persons -> backend.invite(family, persons)),
        new ChatAction.AskName("Rename", family.getTitle(), name -> backend.rename(family, name)),
        new ChatAction.Confirm("Delete room", "Delete Family for everyone?", true,
                () -> backend.deleteRoom(family)));
model.getRooms().add(family);
list.getNewRoomPersons().setAll(anna, ben);
list.setOnNewRoom((name, persons) -> backend.createRoom(name, persons));

ChatRoom climbing = new ChatRoom("room-40", ChatRoomKind.GROUP, "Climbing");
climbing.setMark("Left");
climbing.setNotice(new ChatNotice("You left this room."));
climbing.getListActions().setAll(new ChatAction.Run("Remove from list", () -> {
    model.getRooms().remove(climbing);
    return backend.forget(climbing);
}));
model.getRooms().add(climbing);
```

- From 1.1.0-RC3 on. The texts are the application's, in its language: the chat words nothing of a
  room's state. The mark shows after the room's title in the list, the notice in the input's place
  while the room is open, with a button per action; offer only the actions the reader may take.
- Every action returns the backend's `CompletionStage`, which may complete on any thread: the
  notice's buttons, the settings' action buttons or the room's entries in the list wait until it
  completes, normally or failed. The chat shows nothing of the outcome.
- The backend answers an action through the model: once the reader accepted, it sets the room's
  `mark` and `notice` to null, which gives the input back; for a room the reader no longer writes
  in, it sets a notice without actions, such as *Anna removed you on 12 Dec.*, and a mark such as
  *Removed*. A refusal shows in the model too, such as a line of the room.
- Put what happened in the room besides the messages into its `lines`, such as *Anna joined*: the
  view shows each between the messages by its time. A line is never unread, so leave lines out of
  the room's `unreadCount`. A line's `note`, such as the reason behind what it says, is its
  tooltip, as on the line of the birthday room; a line without a note has none.
- The invitation counts as unread here: the list shows the room's `unreadCount`, and the view draws
  *New messages* above that many messages by others less `unreadBesidesMessages`, so that the line
  never stands above a message the reader read long ago. Set both as the backend counts them, when
  they change and not in the listener of `openRoom`, which runs after the model read them, and
  both to 0 once the room is read. An application that counts nothing besides messages leaves
  `unreadBesidesMessages` at 0.
- The member lines and the room's actions show in the room's settings dialog, under *Members* and
  *Room*, whose button the header then shows also without `onSave`. `Confirm` asks first, its
  confirming button in the danger colour when it is destructive, `AskName` asks a name and
  `AskPersons` persons, at least one to offer, each in a small dialog of the view's; the backend
  answers through the model, such as a member line taken out after *Remove*. The actions apply at
  once, *Cancel* leaves only the save setting; the dialog closes once its room is no longer open or
  has nothing left to show, so empty a room's lines and actions the reader left.
- *New room* shows in the chat list while `onNewRoom` is set: a header button, an entry of every
  room's context menu and of the menu below the rows, and the command `chats.new.room`, without a
  key, which `registerCommands` adds only when `onNewRoom` is set before it. A room's `listActions`,
  such as *Remove from list* for a room that ended for the reader, follow the list's own entries in
  its context menu.
- Texts the chat cannot do without, such as a line's or a notice's, refuse null; those it can do
  without, such as a member line's state or a room's mark, take null or blank for none. The rooms'
  lists of lines, member lines and actions and the persons of a new room refuse a null element.

### Who is typing

```java
backend.setOnPersonTyping((room, person, typing) -> {
    if (!typing) {
        room.getTyping().remove(person);
    } else if (!room.getTyping().contains(person)) {
        room.getTyping().add(person);
    }
});
backend.setOnMessage((room, message) -> {
    room.getTyping().remove(message.getAuthor());
    room.getMessages().add(message);
});
```

- From 1.1.0-RC3 on. `backend` reports on the JavaFX Application Thread that a person types in a
  room, again every few seconds while the person writes, and that the person stopped; when it
  hears nothing of a writer for a while, such as 6 seconds, it forgets the writer and reports the
  stop too. Which readers the server tells, and when it forgets a writer, is the application's.
- A report that comes again while the person is in the list changes nothing: the list holds each
  writer once, in the order they began.
- The message takes its writer out in the same step in which it goes into the room's
  `messages`: the view's hint goes as the message arrives, without a gap and without lingering.
- The view does the rest. In a group and in a direct conversation the bubble stands between the
  last message and the input, with the avatars of the first three writers and *Anna is typing*,
  up to *Several people are typing*; the input does not move, and the newest message stays in
  view. The header stays as it is. The texts are `ChatTexts.typingOneText` to
  `typingSeveralText`.

### Reactions

```java
backend.setOnReaction((message, person, id) -> {
    ChatReaction reaction = ChatReaction.byId(id);
    if (id == null || reaction != null) {
        showReaction(message, person, reaction);
    }
});
view.setOnReact((message, reaction) -> {
    ChatPerson me = model.getMe();
    ChatReaction before = message.getReactions().get(me);
    showReaction(message, me, reaction);
    backend.react(message, reaction == null ? null : reaction.getId())
            .whenComplete((done, failure) -> {
                if (failure != null) {
                    Platform.runLater(() -> showReaction(message, me, before));
                }
            });
});

private static void showReaction(ChatMessage message, ChatPerson person, ChatReaction reaction) {
    if (reaction == null) {
        message.getReactions().remove(person);
    } else {
        message.getReactions().put(person, reaction);
    }
}
```

- From 1.1.0-RC3 on. `backend` reports on the JavaFX Application Thread that a person gave a
  message a reaction, by its id (`heart`, `thumbs-up` or `thumbs-down`), or took it back (null).
- One `put` per report: a new reaction of the same person replaces the old one and keeps the
  person's place. An id `ChatReaction.byId` does not know, such as a newer client's, changes
  nothing: the person's reaction stays. Only a report that the person took it back (null) takes
  the person out.
- The message's unread count stays: a reaction is no message.
- The reader reacts by a click on a chip or in the bar beside the bubble, or through the context
  menu; the view hands `onReact` the reader's new reaction, or null when the reader took it back,
  and writes no map. The handler shows it at once and sends the id; when the backend refuses, it
  puts the reader's reaction before back, on the JavaFX Application Thread.
- The view does the rest: a chip per reaction at the bottom of the bubble, heart, thumbs up,
  thumbs down, with the count, the reader's own in the accent colour, and who reacted in its
  tooltip, *you* first. The texts are `ChatTexts.heartText` to `thumbsDownText` and the
  `reaction...Text`s.

### Replies

```java
backend.setOnTextMessage((room, delivered) -> room.getMessages().add(chatMessage(delivered)));
view.setOnReply(reply -> backend.reply(reply.room(), reply.content(), reply.original().getNumber()));

private static ChatMessage chatMessage(TextMessage delivered) {
    ChatMessage message = new ChatMessage(delivered.number(), delivered.author(), delivered.sentAt(),
            new ChatContent.Text(delivered.markdown()));
    if (delivered.original() != null) {
        message.setReplyTo(new ChatReplyTo(chatMessage(delivered.original())));
    } else if (delivered.replyTo() != null) {
        message.setReplyTo(new ChatReplyTo(delivered.replyTo(), null));
    }
    return message;
}
```

- From 1.1.0-RC3 on. `backend` delivers a text message with the number of the message it
  answers, null for none, and the original as a message of its own where the server sends it
  along.
- The reply gets its `replyTo` when it is made: the number alone, or the original made as any
  message. The view looks the original up among the room's loaded messages and prefers that one,
  so the sample does not.
- The view does the rest: a quote at the top of the reply's bubble with the original author's
  colour and name and up to two lines of the original, *Reply to an older message* while it has
  neither, read as *Reply to Anna: ...*. The texts are `ChatTexts.quoteDeletedText`,
  `quoteOlderText` and `quoteAccessibleText`.
- A click on the quote jumps to the original, and loads older pages through `onLoadOlder` until
  it is there; once the room has nothing older, a quote whose original is not there says *Message
  not found* (`ChatTexts.quoteNotFoundText`).
- The reader replies by ↩ beside the bubble or *Reply* in the context menu: a bar above the input
  says *Reply to Anna* with the original's first line, and a text or a secret sent then goes to
  `onReply` with the room and the original, in place of `onSend` or `onSendSecret`. The sample
  sends it with the original's number; the server delivers the reply back as any message, with
  its `replyTo`, and the view quotes it. Files attached with the text go to `onSendFiles` as
  always, without the reply. The texts are `ChatTexts.replyText`, `replyToText` and
  `cancelReplyText`.

### Important messages

```java
backend.setOnImportance((message, asked, readBy) ->
        message.setImportance(asked == null ? null : new ChatImportance(asked, readBy)));
view.setOnMarkImportant((message, important) -> backend.markImportant(message, important));
view.setOnImportantRead(message -> backend.importantRead(message));
```

- From 1.1.0-RC3 on. `backend` reports on the JavaFX Application Thread who is asked to read an
  important message, as the room's own `ChatPerson`s without the author, and who of them read it,
  each time one of the two changes, and null for both once the mark is off.
- The author marks a message by the exclamation sign in the bar beside the bubble or by *Mark as
  important* in the context menu, and takes the mark off there. The view changes nothing: the mark
  shows once the backend reports it, and a mark the backend refuses leaves nothing to undo.
- The view does the rest: everybody in the room sees the exclamation sign and *Important · Read by 2
  of 4* at the bottom of the bubble, with one person asked *Important* and then *Important · Read*,
  and the names in its tooltip. Whoever is asked and did not read it has a bar above the input with
  the oldest such message and *Mark as read*, and the exclamation sign beside the room's title in the
  `ChatList`, also of a folded folder. The bar shows the next message once the backend reports the
  reader in `readBy`.
- The texts are the `ChatTexts.important...Text`s, `markImportantText`, `removeImportantMarkText` and
  `markImportantReadText`.
- No unread count changes: a mark is no message.

### Ringing

```java
ChatRingBar bar = new ChatRingBar(view);
window.setTop(bar);
bar.setOnGoToChat(ringing -> window.setCenter(view));
model.setRingVolume(storedRingVolume());
model.setRingMuted(storedRingMuted());
model.ringMutedProperty().addListener((observable, before, muted) -> storeRingMuted(muted));
view.setOnRing(room -> backend.ring(room));
view.setOnEndRing(room -> backend.endRing(room));
view.setOnRingAnswer((ringing, answer) -> {
    model.getRingings().remove(ringing);
    if (answer != null) {
        backend.answerRing(ringing.getRing(), answer.getId());
    }
});
backend.setOnRing((room, delivered) -> {
    ChatMessage ring = new ChatMessage(delivered.number(), delivered.caller(), delivered.sentAt(),
            new ChatContent.Ring());
    room.getMessages().add(ring);
    if (!delivered.caller().getId().equals(model.getMe().getId())) {
        model.getRingings().add(new ChatRinging(room, ring, delivered.caller(),
                ChatRinging.Kind.INCOMING, null));
        return;
    }
    room.setOutgoingRing(ring);
    if (delivered.device() != null) {
        model.getRingings().add(new ChatRinging(room, ring, delivered.caller(), ChatRinging.Kind.OWN,
                delivered.device()));
    }
});
backend.setOnRingAnswer((ring, person, id) -> {
    ChatRingAnswer answer = ChatRingAnswer.byId(id);
    if (answer != null) {
        ring.getRingAnswers().put(person, answer);
    }
});
backend.setOnRingEnded((room, ring, timeUp) -> {
    if (room.getOutgoingRing() == ring) {
        room.setOutgoingRing(null);
    }
    for (ChatRinging ringing : List.copyOf(model.getRingings())) {
        if (ringing.getRing() == ring && timeUp && ringing.getKind() == ChatRinging.Kind.INCOMING) {
            ringing.setMissed(true);
        } else if (ringing.getRing() == ring) {
            model.getRingings().remove(ringing);
        }
    }
});
```

- From 1.1.0-RC3 on. `window` is the application's `BorderPane` around everything, which shows the
  chat, or settings in its place, in its centre. `backend` delivers a ring as any message, with its number, its caller, its time and,
  for a ring of the reader's from another device, that device's name; a person's answer to a ring
  by its id (`coming`, `not-now` or `stopped`); and the end of a ring, with whether its time is up,
  on the JavaFX Application Thread. How long a ring rings is the backend's rule.
- The reader rings by the bell in the header, before the gear, or the command *Ring*: the view
  hands `onRing` the room and waits for the stage. The ring arrives back as the reader's ring
  message; it is the reader's when its caller has the reader's id, also when the reader rang on
  another device, which then rings here too.
- While `outgoingRing` is set the bell shows a crossed bell and reads *End ring*, which goes to
  `onEndRing`; the backend reports the end, and the sample sets `outgoingRing` back to null.
  After a ring the reader rang there the bell rests for 30 seconds.
- The view does the rest: a narrow line in the middle of the conversation with a bell, *Anna rang*
  or *You rang*, its time and the answers in the order they came, each after a dot, *· Ben is coming
  · Carl: not now · You are coming*; `stopped` shows nothing. Its context menu offers *Delete*
  alone, for the reader's own ring, through `onDelete`; it takes no reply and no reaction, and the
  search passes over it. A reply's quote of a ring shows the bell and *Ring*. The texts are
  `ChatTexts.ringText`, `endRingText`, `ringLineText`, `ringLineYouText`, `ringLineAccessibleText`,
  the `ringAnswer...Text`s and `ringQuoteText`.
- The bar shows a row per ringing, in the order of `ringings`, with the caller's avatar: *Anna is
  ringing*, in a group *Anna is ringing in Family*, with *Go to chat* and *Not now*; *You are
  ringing from PC* with *Stop*; a missed one as *Missed: Anna rang at 14:03* with *Go to chat* and a
  close button. *Go to chat* opens the room and answers `COMING`, *Not now* `NOT_NOW`, *Stop*
  `STOPPED`, and a missed one's buttons hand on null. Opening a room in the list answers its
  ringings too, `COMING` or `STOPPED`, null for a missed one, but not one of the room that was open
  when it came. The view changes no list: `onRingAnswer` takes the ringing out. The bar's
  `onGoToChat` hears each *Go to chat* after that, and the sample brings the chat back in place of
  settings there, also when the room was open behind them. The texts are the
  `ChatTexts.ringBar...Text`s.
- The model rings by itself while a ringing that is not missed is there, connected and not muted: it
  has the sound player repeat `ringSound`, the shipped *Ring* (`ChatSound.ring(texts)`) unless set,
  at `ringVolume` with a pause of 1.5 seconds, one repetition for all ringings, and no notification
  sound plays meanwhile, nor for an arriving ring added before its count. A new `ringVolume` rings
  from the next play on. `soundsOff`, a room's `ChatSound.NONE` and empty `getSounds()` leave
  ringing alone; `ringMuted` is its own switch, which stops the tone and leaves the bar. Store
  `ringMuted`, `ringVolume` and `ringSound` (by its id) per device as the other sound settings. A
  player of the application's own overrides `repeat` and `stopRepeating`, or it rings once: its
  `repeat` of the sound that repeats keeps the repetition and takes the new volume from the next
  play, and its `stopRepeating` stops the repetition's own play, not a sound played meanwhile.

### Emoji picker

```java
ObservableList<String> recentEmojis = model.getRecentEmojis();
recentEmojis.setAll(storedRecentEmojis());
InvalidationListener keepRecentEmojis = observable -> storeRecentEmojis(List.copyOf(recentEmojis));
recentEmojis.addListener(keepRecentEmojis);
ChatView view = new ChatView(model);
```

An application without emojis leaves the picker out:

```java
ChatView view = new ChatView(model);
view.setEmojiPicker(false);
```

- From 1.1.0-RC3 on. Every `ChatView` has the picker from the start: the smiley right of the
  paperclip opens a list of every emoji of [`emojis.md`](emojis.md) above it, with a search field,
  and the reader's choice goes into the text at the caret as the emoji's own character, as typed.
  The search keeps the emojis one of whose names or smileys contains it, case ignored, a name
  with its colons (`:roc` finds `:rocket:`, `:-)` the slightly smiling face); a new emoji in the
  list is found by its names and smileys without a line of code. The inserted emoji reaches
  `onSend` in the text, and `onTyping` and the room's draft follow as for a key.
- The emojis the reader inserted last stand on top of the list, the latest first, at most 8, a
  thin line under them. They are the model's `getRecentEmojis()`, the emojis' own characters
  (`"\uD83D\uDE80"`, not `rocket`), which the picker writes: an inserted emoji goes to the front,
  out of its place further back, and the list keeps at most 8, in one change per emoji. The
  library never stores the list: fill it at start with what the application stored (per device,
  as `soundsOff`) and store every change, as above. A character the emoji list does not hold
  stays in the list but shows no row; a change shows the next time the picker opens.
- `setEmojiPicker(false)` leaves it out, for an application without emojis: the smiley is not
  shown and takes no room in the row, and an open list closes. A change shows at once.
- With the view's commands registered (see *Chat* above), *Insert emoji* on Ctrl+Shift+E opens the
  list from the keyboard, and the smiley's tooltip names the key, *Emoji (Ctrl+Shift+E)*; the reader
  changes the key in the window's list of keys. Its name is `ChatTexts.insertEmojiCommandText`.
- The smiley is off in *Secret*: no emoji goes into a secret.
- The texts are `ChatTexts.emojiText`, the smiley's tooltip and accessible text,
  `emojiSearchPromptText`, the search field's prompt, and `noEmojiFoundText`, what the list says
  while the search finds nothing.

### Controls

```java
ToggleSwitch darkMode = new ToggleSwitch(true);
darkMode.setAccessibleText("Dark mode");
List<Boolean> switched = new ArrayList<>();
darkMode.selectedProperty().addListener((observable, wasOn, isOn) -> switched.add(isOn));

TwinColumnSelector<String> columns = new TwinColumnSelector<>();
columns.setAvailableHeader("Available");
columns.setSelectedHeader("Shown");
columns.setItems(List.of("Name", "City", "Phone"), List.of("Name"));
List<String> shownColumns = columns.getSelectedItems();

KeyValueEditor headers = new KeyValueEditor();
headers.setTitle("Headers");
headers.getEntries().add(new KeyValueEntry("Accept", "text/csv"));
List<KeyValueEntry.Snapshot> pairs = headers.snapshot();

TableColumn<String, String> fileName = new TableColumn<>("Name");
TableColumn<String, String> fileSize = new TableColumn<>("Size");
TableView<String> files = new TableView<>(FXCollections.observableArrayList("Plan.pdf"));
files.getColumns().setAll(List.of(fileName, fileSize));
ColumnFit.apply(files);

SimpleStringProperty openText = new SimpleStringProperty("Open");
Button open = IconButtons.decorate(new Button(), BootstrapIcons.BOX_ARROW_UP_RIGHT, openText);
List<String> opened = new ArrayList<>();
open.setOnAction(event -> opened.add(files.getSelectionModel().getSelectedItem()));
```

- `ToggleSwitch`: Tab reaches it and Space toggles it. It shows no text, so give it the
  accessible text a screen reader says, as a rule the text of the label beside it.
- `TwinColumnSelector<T>`: for other types than `String`, set a `StringConverter` or a cell
  factory. `getSelectedItems()` is live and in the user's order.
- `KeyValueEditor`: `getEntries()` is the live list, `snapshot()` an immutable copy without empty
  rows. It marks duplicate and missing keys but never refuses input.
- `ColumnFit.apply` (from 1.1.0-RC3): every column resizable, each as wide as its header and the
  first 30 rows need, never narrower than its header, and the rest of the width shared across all
  columns, so the table fills it. Call it after the columns are set; call `ColumnFit.refit(table)`
  when the table shows other content, such as another folder's files. Give the list an extractor of
  what a row shows: a row that then grows past its column, such as a file's state while it is
  saved, fits the columns again until the reader drags one. Set no widths or resize policy of your
  own on such a table, and store none: it fits afresh each time.
- `IconButtons.decorate` (from 1.1.0-RC3): the theme's icon button for an action in a narrow
  place, such as a table's row: the icon only, the action's text as tooltip and accessible text,
  both following the text. Give it a style class of your own for the icon's size and colour.

### Dialogs

```java
CustomDialog.info(owner, "Export", "The export is finished.");
CustomDialog.error(owner, "Export", "The export failed", "The file is in use by another program.");
boolean delete = CustomDialog.confirm(owner, "Delete", "Delete the job \"Nightly export\"?");
boolean deleteMessage = CustomDialog.confirm(owner, "Delete message", "Delete this message for everyone?",
        "Delete", "Cancel", CustomDialog.DefaultButton.CANCEL);
Optional<String> name = CustomDialog.input(owner, "Rename", "New name", "Nightly export");

CustomDialog.DialogResult answer = new CustomDialog.Builder(CustomDialog.DialogType.CONFIRMATION)
        .owner(owner)
        .title("Unsaved changes")
        .headerText("Save the changes before closing?")
        .contentText("Your changes are lost if you do not save them.")
        .yesButtonText("Save")
        .noButtonText("Discard")
        .cancelButtonText("Keep editing")
        .cancelButton(true)
        .defaultButton(CustomDialog.DefaultButton.CONFIRM)
        .build()
        .showAndWait();
```

Use these in place of JavaFX's `Alert` and `TextInputDialog`, which do not carry the theme. Pass
the owner window, so the dialog is centred on it and takes its icon. They block until closed.

- A destructive action is confirmed with its own button texts and `DefaultButton.CANCEL` (from
  1.1.0-RC3): Enter fires the default button, which has the focus and the accent colour, so Enter
  never deletes by mistake. Escape and the window's close button cancel.
- A question with two ways on and one back takes `cancelButton(true)` (from 1.1.0-RC3): the answer
  is `YES`, `NO` or `CANCEL`, and Escape and the window's close button give `CANCEL`. Read it from
  `showAndWait()`; `showAndWaitForConfirmation()` does not tell *Discard* from *Keep editing*. For
  the changes in a `Form` this question is there already: `form.leave(next)`.

### Settings dialog

```java
SettingEntry<Integer> fontSize = SettingEntry.ofInteger("editor.font-size", "Font size", 13, 8, 32, 1);
SettingEntry<Boolean> lineNumbers = SettingEntry.ofBoolean("editor.line-numbers", "Line numbers", true);
SettingEntry<String> density = SettingEntry.ofChoice("editor.density", "Density", "Compact",
        List.of("Compact", "Comfortable"));
SettingGroup editorGroup = new SettingGroup("Editor", List.of(fontSize, lineNumbers, density));
SettingCategory editor = new SettingCategory("editor", "Editor", List.of(editorGroup), List.of());
// No resource bundle: the title and the label keys are shown as they are.
SettingsModel model = new SettingsModel(List.of(editor), null);

new SettingsDialog.Builder()
        .owner(owner)
        .title("Editor settings")
        .model(model)
        .onApply(() -> store(model.snapshot()))
        .build()
        .showAndWait();
```

- `store` stands for the application's own storage: the dialog saves nothing.
  `model.snapshot()` gives every value by its key, `model.restore(map)` puts stored values back
  before the dialog opens.
- `onApply` is the one place to store. It runs on *Apply*, and on *OK* when a value changed
  since the dialog opened or since the last *Apply*; *Cancel* and the window's close button
  put back the values of that moment. Do not store again when `showAndWait()` returns
  `SettingsDialogResult.OK`.
- Entry kinds: `ofString`, `ofBoolean`, `ofInteger`, `ofChoice`, `ofSecret`, `ofDateTime`,
  `ofPath`. Each has a variant with a description. `ofPath` takes a `PathMode` and a list of
  `PathFilter`s and shows a `PathInput`; its value is the path's text, empty for no path.
- A category's last argument is its child categories, for a tree.
- With a `ResourceBundle` as the model's second argument, the title and the labels are looked
  up as keys; a text the bundle does not hold is shown as it is.

## 5. Where to look further

- **The JavaDoc** of each type says everything it does, including its style classes and
  keyboard handling. It ships as the `-javadoc` jar beside the library; the `-sources` jar holds
  the same text.
- **[`components.md`](components.md)** describes every component in prose.
- **[`STYLEGUIDE.md`](../STYLEGUIDE.md)** lists tokens, sizes and style classes.
- **The showcase** (`karthu-fx-showcase`, package
  `org.karthu.fx.showcase.controller.showcase`) has one controller per component with every
  state: read the controller of the component you are about to use.

## 6. Before you call it done

- Every `Scene` the application creates goes through `ThemeManager.apply`, and the application's
  own stylesheets are added after it.
- A colour of the application's own has a value in both schemes, under `.root:light` and
  `.root:dark`, and a colour set in code follows `ThemeManager.colorSchemeProperty()`.
- No colour, font size or border is hardcoded where a token or a style class exists.
- Nothing casts or resizes `scene.getRoot()`: the application's own root is
  `InterfaceScale.getRoot(scene)`.
- Form inputs sit in `FormField`s; required fields and wrong values produce a `FieldMessage`, in a
  `Form` by `required()` and the rules of the entries.
- A record that is opened, changed and saved has a `Form`. The stages of its handlers have a limit,
  and its *Save* is registered where the window has a `CommandRegistry`. Every way out of the
  record, closing the window too, goes through `form.leave(next)`.
- Numbers, dates and paths are read from the entries of the `Form`, or outside one with
  `toNumber()`, `toDate()` and `toPath()`, and the empty case is handled.
- Nothing from a package outside section 1 is imported.
- Dialogs are `CustomDialog`s with an owner, not `Alert`s, and one with fields is a `FormDialog`.
- Every key of the application is a command of the window's `CommandRegistry`, menu items and
  buttons are bound to their commands, and no text names a key that it does not take from
  `shortcutDisplayTextProperty()`.
- Panels at the window's edge are tabs of a `SideBar`, whose commands are registered with the
  window's registry, and the application keeps its width, its open tab and whether it is
  collapsed.
- A chat's `ChatModel` is filled and changed by the application on the JavaFX Application Thread,
  every handler of the `ChatView` is set, the room the reader opens is marked read in the backend,
  `readerReturns()` is called when the window comes back with a room open, before marking it read,
  the layout and the rooms' save settings are stored and set again at start, the chat list's
  tab shows the sum of the rooms' unread counts, a room's notice, member lines and room actions
  offer only the actions the reader may take, each returning the backend's stage, and a room that
  ended for the reader offers *Remove from list* among its `listActions`.
