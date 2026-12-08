# Changelog

What changed in karthu-fx, version by version, the newest first. An entry says what changed for
someone who uses the library. The sections follow [Keep a Changelog](https://keepachangelog.com/):
*Added*, *Changed*, *Fixed*, *Removed*.

## [Unreleased]

### Added

- `CustomDialog.confirm` with own button texts and a default button, such as *Delete* and
  *Cancel* with *Cancel* the default; Escape cancels.
- `CustomDialog.getResult`, `getInputValue` and `getStage`, for a dialog opened with `show`.
- `ToggleSwitch` takes the focus with Tab, toggles with Space, shows a focus ring and a disabled
  look, and tells a screen reader its role, text and state.
- `SideBarTab.badge`, a count on the tab's stripe button, and `SideBar.menuButtonVisible`, which
  leaves out the header's menu button.
- `MarkdownView.fitToContent`: the view sizes itself to its text, without scroll bars.
- Package `org.karthu.fx.chat`: `ChatView` shows the open room of a `ChatModel` (persons, rooms,
  messages, texts) as message cards in a virtual list, under a header with presence.
- `ChatView`: an input that sends text and code (*Text* / *Code* with a language, `codeLanguages`)
  through `onSend`, showing *Sending ...*, and the reason when it was not sent.
- `ChatView.onDelete`: the reader deletes their own messages after a confirmation, by the trash
  or the cards' context menu, which also copies a message's text.
- `ChatModel.connection` (`ChatConnection`): `ChatView` shows a notice while the connection is
  lost, not there, waiting for confirmation or stopped, and disables the input, keeping its text.
- `ChatView.onLoadOlder`: older messages load as the reader scrolls up, the message in view stays
  in place; a room opens at the line *New messages*.
- `ChatList`: the rooms of a `ChatModel` with avatar, presence, unread count and a search, for a
  side bar tab; a click opens a room. At the bottom the switch *Show me online*
  (`ChatModel.showMeOnline`), disabled while not connected.
- `ChatView.onSendFiles`: the reader sends files by the paperclip or a drop; `ChatRoom.uploads`
  (`ChatFile`, `ChatTransfer`) show with progress, *Cancel*, *Try again* and close
  (`onCancel`, `onRetry`, `onDismiss`); a message shows its `ChatMessage.file`.
- `ChatView.onSave`: *Save* on a file asks where, or saves into the room's folder under a free
  name (`ChatRoom.saveMode`, `saveFolder`, `ChatSaveMode`), set in the header's chat settings; a
  saved file offers *Open* and *Show in folder* (`onOpenFile`, `onShowInFolder`).
- `ChatList` folders: the reader makes, renames, deletes and drags folders at any depth; the list
  writes them as a `ChatLayout` to `ChatModel.layout`, for the host to store.
- `ChatView.registerCommands`: Ctrl+F searches the loaded messages' texts and file names, newest
  first with a counter, the hit marked in its card; *Search older messages* loads older pages
  until a hit, with *Stop*.
- `ChatView` tabs *Chat* and *Files* (Ctrl+Shift+1, Ctrl+Shift+2): `ChatRoom.files` in a table
  sortable by every column and searchable by name, with *Share a file*, *Save* and the reader's
  storage use (`ChatModel.storageUsed`, `storageLimit`).

### Fixed

- `SettingsDialog` shows the given title when no resource bundle holds it, not "Settings".
- The agent guide's settings sample stores only in `onApply`, not again after OK.
- `SettingsDialog`: the first change turns Apply on, and a change back turns it off.
- `SettingsDialog`: closing the window puts the values back, as Cancel does.
- `MarkdownView`: coloured code with a long line leaves no empty room below its lines.
- `NavigationTree` in `SELECTION` mode folds a folder on the click, not on the press: a drag
  leaves it as it was.
- `CustomDialog`: closing a dialog shown again answers Cancel, not the earlier answer.
- A label in a `TreeView` cell keeps its own text colour in the theme.
- `MarkdownView` fitted to its content: a code block's copy button covers no code.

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
