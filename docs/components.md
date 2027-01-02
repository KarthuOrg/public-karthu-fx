# What karthu-fx provides

Everything in `karthu-fx-core` (JPMS module `org.karthu.fx`), package by package. The API itself is
documented in the JavaDoc; the style classes, pseudo-classes and colour tokens are listed in
[`STYLEGUIDE.md`](../STYLEGUIDE.md). How to get, build and run it: [`getting-started.md`](getting-started.md).

- [Theming](#theming)
- [Configuration](#configuration)
- [Files on the desktop](#files-on-the-desktop)
- [Dialogs](#dialogs)
- [Settings](#settings)
- [Controls](#controls)
- [Markdown view](#markdown-view)
- [Form fields](#form-fields)
- [Commands and keyboard shortcuts](#commands-and-keyboard-shortcuts)
- [Side bar and navigation tree](#side-bar-and-navigation-tree)
- [Chat](#chat)
- [Icons](#icons)

## Theming

The library ships one theme in two colour schemes, **Nebula Light** and **Nebula Dark** (see
[`STYLEGUIDE.md`](../STYLEGUIDE.md)), which share every shape, size and spacing; only the colours
differ. It is three stylesheets: `base.css` (structure/density) and one colour stylesheet per
scheme, `light.css` and `dark.css`, which define the same colour tokens. A themed scene holds
`base.css` and the stylesheet of the scheme in effect, never both.

Apply it with the static `ThemeManager.apply(scene)`. Call it for every `Scene`, including dialogs
and secondary windows, before the scene is shown (the theme gives scroll panes a skin of its own,
which must be their first). The CSS lives module-internal at `/org/karthu/fx/theme/css/`; always
apply it through `ThemeManager`, never by resolving the path yourself. A native image that names the
resources it includes one by one names all three stylesheets, and, for a chat, the sounds at
`/org/karthu/fx/chat/sounds/`: `ring.wav`, the ring tone, which every `ChatModel` loads as it is
made, and, for a chat that plays notification sounds, the eight `ping.wav`, `bell.wav`, `knock.wav`
and `drop.wav`, and their long versions `ping-long.wav`, `bell-long.wav`, `knock-long.wav` and
`drop-long.wav`.

- **Choosing the scheme** (from 1.1.0-RC2). An application chooses the scheme of all its windows
  with `ThemeManager.setAppearance(Appearance)`: `LIGHT`, `DARK` or `SYSTEM`. System follows the
  light or dark setting the operating system reports, also when it changes while the application
  runs, and is Dark where the system reports none. Without a choice the scheme is Dark.
  `appearanceProperty()` holds the choice and refuses null. The library stores the choice nowhere:
  the application keeps it with its settings and sets it again at start, before its first window
  shows, so that the window never appears in the other scheme.
- **Switching while the application runs.** A change of the choice restyles at once every scene
  the theme was applied to, shown or not yet shown, with the open popups, menus and tooltips of its
  windows and karthu-fx's own dialogs: nothing needs to be applied again. Only the scheme's
  stylesheet is replaced, in its place, so the application's own stylesheets keep their places and
  order. The theme holds the scenes weakly: a scene nobody else holds is not kept alive.
- **The scheme in effect.** `colorSchemeProperty()`, read-only, is JavaFX's `ColorScheme`, `LIGHT`
  or `DARK`, System resolved: the property to follow for colours an application sets in code, such
  as those it draws on a canvas.
- **An application's own colours.** The theme's tokens (`-fx-text-color`, `-fx-accent-color` and
  the others) keep their meaning in both schemes, so a stylesheet that uses them needs nothing
  more. The root of every themed scene carries the pseudo-class `light` or `dark`, the scheme in
  effect, also a root that replaces it, so an application gives a colour of its own a value per
  scheme as a token of its own under `.root:light` and `.root:dark`, and its rules use the token.
  Its stylesheets go on the scene after `ThemeManager.apply`, which replaces the scene's
  stylesheets.
- **The title bar** stays as the operating system draws it, in both schemes: JavaFX does not colour
  it.
- **The scale of the interface** (from 1.1.0-RC3). `InterfaceScale.setScale(double)` shows every
  window the theme was applied to larger or smaller, with its menus, lists and tooltips, and the
  library's dialogs: texts, icons, lines and spacing together, as a page in a web browser. 1.0 is
  100 %, the range is 0.5 to 3.0, and `getSteps()` are the steps to offer: 50, 75, 100, 125, 150,
  175, 200, 250 and 300 %. `larger()`, `smaller()` and `reset()` go from step to step, and
  `registerCommands(registry, group, idPrefix)` adds them to an application's commands as *Larger*,
  *Smaller* and *100 %* on Ctrl with plus, minus and 0, on the numeric keypad too. In a Markdown
  view that shows its zoom bar these keys zoom the document. As with the scheme, the application
  keeps the value and sets it before its first window shows.
- **Popups and pictures at a scale.** A menu or a list with more entries than the screen has room for
  ends inside the screen and scrolls to its last entry, by pointer and by keyboard. A menu, submenu,
  list or tooltip without room on its side of what opened it opens on the other side or moves onto
  the screen, and a tooltip wider than the screen wraps. A `ChoiceBox` opens with its selected entry
  at the box. A `Popup` of the application's own is moved onto the screen and keeps its size, and a
  menu an application placed beside or over a node by the size it shows at stays there. In a
  Markdown view images and table lines are made for the pixels they show at, zoom times scale, and
  lie on whole ones, so both stay sharp. The image window scales its bar: its 100 % stays one image
  pixel on one screen pixel, and *Fit* fills the room there is.
- **Dialogs at a scale.** The library's dialogs scale their content, not the window's frame. At every
  scale, 100 % included, they open at most as large as the screen's area for windows and wholly on
  it, on the screen that shows the most of their owner. JavaFX's own dialogs stay at 100 %, an
  `Alert` as well as the one a `ColorPicker` opens for a colour of the user's own, and an
  application does not scale an `Alert` itself: it shows a `CustomDialog`.
- **Lines between whole pixels.** At 125, 150 and 175 % a line of one pixel is one and a quarter, one
  and a half or one and three quarters of a pixel wide and looks a little softer. Text stays sharp.
- **What a change of the scale does.** Every themed scene takes it at once and keeps its focus and
  its selection; a window keeps its size and lays its content out in the room there is, and an open
  menu, list or tooltip closes. Sizes in code and stylesheets stay written at 100 %. At 1.0 nothing
  is added to a scene. At any other scale `scene.getRoot()` is a region of the library around the
  application's root, whose least and preferred sizes are that root's times the scale;
  `InterfaceScale.getRoot(scene)` is the application's own root at every scale.
- **What the user drags at a scale** stays under the pointer: the side bar's edge, the text area's
  grip and the picture of the image window, and in every themed window and its popups also JavaFX's
  own dividers of a `SplitPane` and edges of a table's columns. JavaFX moves these two by the
  scene's pixels, so while the scale is not 1.0 they, and nothing else, get the press and the drag
  with their places in the scene divided by it. A filter, and every other handler, gets JavaFX's
  event.
- **Scrolling at a scale.** The wheel scrolls by lines of the content, as at 100 %, and so by more
  pixels of the screen at a larger scale. What a finger scrolls on a touch screen stays under the
  finger: the handlers of a direct `ScrollEvent` get its distances divided by the scale, its filters
  get JavaFX's. Two drags of a finger are not corrected, the handles of a text field's selection and
  the swipe of a `Pagination`.
- **In the showcase.** A *Light* / *Dark* / *System* switch at the right end of the toolbar, bound to
  the theme's choice, which starts in Dark, and beside it the list *Scale* of the steps, bound to the
  interface's scale.

## Configuration

`ConfigService` persists window state and locale via the Java Preferences API; `AppConfig` and
`WindowState` are the immutable config records.
A `WindowState` holds the window's normal bounds, the place and size *Restore* returns to, and
whether it is maximized. `WindowState.applyTo` opens a kept window wholly on a screen's usable
area, the screen without the taskbar, as far as it fits the screens there are now:

- the window belongs to the screen that holds most of it, and stays where it is if it fits there;
  the few pixels Windows reports outside the screen around a window at its edge, snapped or
  maximized, count as fitting;
- a window that reaches past the screen's edges moves just far enough in, as large as it was;
- a window larger than the screen opens maximized there, *Restore* giving 90 % of the usable area
  in its middle;
- a window on no screen, as after a monitor was removed or a window was closed while minimized on
  Windows, opens as large as it was in the middle of the primary screen, or maximized there where
  it is larger;
- a width or height below 100 takes the default size, and a window kept as maximized opens
  maximized with its normal bounds placed by the same rules.

A new window, for which nothing is kept, takes its state from `WindowState.forContent(width,
height)` (from 1.1.0-RC3), the size of its content: with a frame allowance of 16 by 40 it opens at
that size in the middle of the primary screen where it fits, else maximized there with 90 % of the
usable area behind it. `fittedToScreens()` (from 1.1.0-RC3) gives the state `applyTo` applies.

`WindowStateTracker.follow(stage, state, onSettled)` (from 1.1.0-RC3) follows the stage from
there, started with the state `fittedToScreens()` gave. It keeps the normal bounds while the
stage is maximized or minimized, when JavaFX reports the maximized bounds or, on Windows, the
place -32000, and hands the state to `onSettled` once the window has rested for half a second
after a move, a resize or a change of maximized: not during a drag, and only a state that changed.
`getState()` gives the state at any time, for the close, and `stop()` ends the following. So a
window kept as maximized opens maximized, and on Windows *Restore* returns to these normal bounds,
the size it had before, also after a restart. On Linux the window manager decides where a stage
maximized before its first show restores to (xfwm4 places it at the screen's corner, openbox
gives it the screen's size), and the tracker then keeps those bounds.

## Files on the desktop

`SystemFiles` (package `org.karthu.fx.services`, from 1.1.0-RC3) hands a local file or folder to
the system's programs: `open(path)` starts the program the system assigns to the file's type, or
shows a folder in the file manager, and `showInFolder(path)` shows the file selected in the file
manager. JavaFX's host services hand a path on as a web address, which may open the browser;
`SystemFiles` asks the system's own programs instead (on Linux with one exception, below).

| System | *Open* | *Show in folder* |
|---|---|---|
| Windows | `<SystemRoot>\explorer.exe "<file>"`, the file's association, as a double click, or the folder | `<SystemRoot>\explorer.exe /select, "<file>"` |
| Linux | `xdg-open <file>`, a folder in the file manager | the file manager over the session's D-Bus (`org.freedesktop.FileManager1.ShowItems` through `dbus-send`), else `xdg-open <folder>` |
| any other | the file's URI to the host services | the folder's URI to the host services |

Every argument goes to the program as one, without a shell, every path absolute, so a space, a
comma or an umlaut in a name stays part of it. Explorer starts by its full path in the Windows
folder that the variable `SystemRoot` names, `C:\Windows` when it names no absolute path, never
through the program search, which looks into the current folder first, so that an `explorer.exe`
lying there never runs. Explorer's exit code is no failure, as it is not 0 also when it worked;
`xdg-open`'s is, and a missing file or folder fails before anything starts. Both methods return a
`CompletionStage` at once and start the programs on a background thread, where the stage
completes, so a failure goes back to the JavaFX Application Thread to be shown. A
`SystemFiles.Starter` of a test's own sees the commands without starting them.

On Linux, *Open* and the fallback of *Show in folder* go through `xdg-open`, which hands the file
or folder to the opener of the desktop it recognises by `XDG_CURRENT_DESKTOP`, such as GNOME's,
KDE's or Xfce's. On a desktop it does not recognise, such as a bare window manager, it tries the
programs the MIME database and mailcap name and hands a file or folder that none of them opens to
a web browser (`x-www-browser`, Firefox, Chromium or another it finds). There *Open* on a type no
program is assigned to, and *Show in folder* without a file manager that answers over D-Bus or
opens folders, may open the browser.

The chat view sets no handler for its *Open* and *Show in folder* by itself: the application sets
`onOpenFile` and `onShowInFolder`, as a rule to `SystemFiles`, and reports a failure its own way.

## Dialogs

`CustomDialog`: themed replacements for `Alert`/`TextInputDialog` with stage-icon inheritance
(info, warning, error, confirm, input + builder API).

- **Confirmation with own buttons** (from 1.1.0-RC3). `confirm` also takes the texts of the
  confirm and the cancel button and a `DefaultButton`, the button Enter fires, that has the
  focus when the dialog opens and that shows in the accent colour: *Delete* and *Cancel* with
  `DefaultButton.CANCEL`, *Cancel* in the accent and *Delete* plain, and Enter never deletes by
  mistake. Escape and the window's close button cancel. The builder's
  `defaultButton` does the same for a `CONFIRMATION` built with it; without it a confirmation
  keeps its Yes and No and has no default button.
- **A question with three answers** (from 1.1.0-RC3). The builder's `cancelButton(true)` adds a
  *Cancel* button, its text `cancelButtonText`, left of the two of a `CONFIRMATION`: *Keep editing*,
  *Discard* and *Save*. It gives `CANCEL`, the two others `NO` and `YES` as ever, and Escape and the
  window's close button give `CANCEL` too, so that no key discards by mistake. With
  `DefaultButton.CANCEL` Enter presses it, with `DefaultButton.CONFIRM` the one that confirms.
- **Result and window** (from 1.1.0-RC3). `getResult()` tells which button the user chose,
  `CANCEL` when they closed the window; `getStage()` is the window, for a dialog opened with
  `show()` whose closing the application waits for.

## Settings

`SettingsDialog` with a hierarchical model (`SettingCategory`, `SettingGroup`, `SettingEntry`). It
stores nothing: an application reads the values from the entries, or all at once with
`SettingsModel.snapshot()`, and keeps them wherever it keeps its data. It does so in the dialog's
`onApply`, which *Apply* calls, and *OK* when a value changed since the dialog opened or since the
last *Apply*; *Cancel* and the window's close button put back the values of that moment. Without
a `ResourceBundle` the title and the labels are shown as they are given.

An entry's `SettingType` decides its control: `STRING` a text field, `BOOLEAN` a check box,
`INTEGER` a spinner, `CHOICE` a combo box, `SECRET` a password field, `DATETIME` a date picker and
`PATH` a `PathInput` with its *Browse* icon, in the mode and with the file filters the entry names
(`SettingEntry.ofPath`).

## Controls

`ToggleSwitch`, `TwinColumnSelector`, `KeyValueEditor` (with `KeyValueEntry`) and the
`BaseComponent` base class, and two helpers for an application's own controls: `ColumnFit` and
`IconButtons`.

`ToggleSwitch` is a stop of the Tab key and toggles with Space as well as with a click, with a
focus ring from the theme. A screen reader announces it as a toggle button with its accessible
text, which the application sets, and whether it is on.

`ColumnFit.apply(table)` (from 1.1.0-RC3) gives a `TableView` columns that fit their content: each
opens as wide as its header and the first 30 rows need, measured with the column's own cells, never
narrower than its header with room for the sort arrow, and the rest of the width, or the lack of it,
is shared across all columns (`CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS`), so the table fills its width
without a horizontal scroll bar. Every column stays resizable, up to JavaFX's default maximum. The
columns fit when the table first shows, which for a table on a hidden page, such as a tab not
chosen, is when the page shows, when its first rows arrive, and on `refit`, such as for another
folder's files. Until the reader drags a column, by its border in the header, a row that arrives
or changes and needs more room than its column has fits them again too: give the table's list an
extractor of what a row shows, so that it reports such a change. A fit depends on the headers, the
rows and the table's width alone and forgets what the reader dragged; widths are not stored. The
chat's tab *Files* uses it.

`IconButtons.decorate(button, icon, text)` (from 1.1.0-RC3) makes a `Button` the theme's
`icon-button`: the icon alone, the action's text as its tooltip and accessible text, both bound to
the text. It is how the chat and an application's own table show an action where its words would
crowd the row.

## Markdown view

`MarkdownView` (package `org.karthu.fx.markdown`, from 1.1.0) shows a Markdown text as a
scrollable, themed document of standard JavaFX nodes, without `WebView`: the module does not
require `javafx.web`, so no browser engine ships with the application.

<img src="images/markdown-code.png" alt="Markdown code blocks with coloured Java code" width="75%">

<img src="images/markdown-tables.png" alt="Markdown tables, the second one sorted by its first column" width="75%">

- **What it renders.** Headings, paragraphs, bold, italic, inline code, nested lists, block quotes,
  fenced code blocks with a copy button, links and bare URLs (a click goes to the application's
  handler), thematic breaks, GFM tables and GFM task lists, whose items show check boxes, open or
  ticked, that the reader cannot tick. HTML blocks and indented code show as their source lines.
- **Selecting and copying.** The reader selects text with the mouse across blocks as in a browser
  and copies it with Ctrl+C as plain text, code blocks and whole tables included.
- **Tables.** GFM tables show as `TableView`s that share the view's width, show all their rows and
  sort in natural order, with columns the reader moves, resizes, shows and hides, and cells the
  reader selects as in a spreadsheet and copies as tab-separated text (Ctrl+C, or the context menu
  with or without the column titles). A table too wide for the view scrolls sideways.
- **Coloured code.** A code block whose fence names its language is coloured by a lexer: Java,
  Pascal, JSON, YAML, SQL, XML and HTML, Bash, PowerShell and Markdown are built in, and an application
  adds, replaces or switches off languages per view through `getCodeLanguages()` and its own
  `CodeLexer`.
  Keywords, strings, comments, types and the other pieces each take the colour of one of 23
  categories (`CodeCategory`), nine base ones and fourteen fine ones that fall back to them, every
  colour a theme token (`-fx-code-keyword-color` and so on) with a value in each scheme, which an
  application changes with CSS at runtime, and every piece a `code-` style class. A block longer than
  `codeHighlightLineLimitProperty()` (500 lines by default) stays in one colour, so a very long
  block cannot make the view slow.
- **Zoom.** The whole document zooms from 50 to 200 % as a browser zooms a page, the text wrapping
  to the view's width at every zoom and the place the reader is reading kept in view: a zoom bar on
  top of the view (minus and plus to the next of the presets 50, 75, 100, 125, 150 and 200 %, a
  percent field that takes a typed value and opens a list of the presets, a slider, *Reset*), Ctrl
  and the mouse wheel, and Ctrl+Plus, Ctrl+Minus and Ctrl+0. At 100 % the view looks exactly as
  without a zoom, and a table's lines are sharp at each. The application sets and reads the zoom as
  a factor, 1.0 being 100 % (`zoomProperty()`, limited to 0.5 to 2.0 in whole percent, kept when the
  text changes); the bar shows by default, and `zoomBarVisibleProperty()` hides it, which also takes
  zooming from the reader.
- **Margins** (from 1.1.0-RC2). The space left and right of the text is the theme's padding of
  `markdown-document`, 14 pixels, until the application sets its own with `leftMarginProperty()`
  and `rightMarginProperty()`, in pixels at 100 % that the zoom scales with the document; top and
  bottom stay the theme's. A view narrower than both margins and 300 pixels of text shrinks them in
  their proportion, so the text keeps its 300 pixels, down to 0, and the margins never scroll the
  view sideways. Wrapping, tables, images, the search's marks, the selection and the reading
  position kept by a zoom or an update follow the margins, and a new margin keeps the line at the
  top in place.
- **Fitted to its content** (from 1.1.0-RC3). `fitToContentProperty()`, off by default, turns the
  scrolling view into one sized to its text, for short texts one below the other in a list, such
  as chat messages: its preferred height is the whole document's at the width it gets, its
  preferred width the widest line (a paragraph on one line, a code block's longest line with its
  copy button beside it, a table with every cell on one line, the margins included), at most the
  view's maximum width, so a short text gives a narrow view and a long one wraps at the maximum.
  It follows a new text, width, zoom or margin by itself, shows no scroll bars and hands the mouse
  wheel on to its parent; a code block or a table wider than the view still scrolls sideways
  inside it, the copy button beside the code, and images shrink to its width only.
- **Line breaks** (from 1.1.0-RC3). A single line break in a paragraph is a space, as CommonMark
  has it, until `keepLineBreaksProperty()` keeps it: then it breaks the line, as a chat shows a
  note typed on several lines, also in copied text. A blank line still starts a paragraph, and code
  blocks keep their lines either way.
- **Images.** Images show as pictures (PNG, JPEG, GIF, also animated, and BMP), never larger than
  they were on the screen they were taken on and shrunk to the text's width and the visible height
  by the view's own area average, so a 4K screenshot keeps its letters clean. The view loads them
  in the background through an `ImageLoader` the application may keep, wrap or replace. The view's
  own loader reads files, archive entries and `data:` addresses, relative ones against
  `imageBaseProperty()`, and images from the internet only while `remoteImagesProperty()` is on. A
  missing image or one in another format shows a box with its alt text, and a button, a click or
  the context menu opens any image in a window at full size that zooms, copies the image and saves
  its file.
- **Emojis** (from 1.1.0-RC3). Common emojis in the text show as small coloured drawings, the same
  on every system, where JavaFX alone shows outlines or empty boxes: slightly larger than the
  letters, in headings larger with them, and sharp at every zoom. The reader selects, copies and
  finds them as characters: `done 🚀 now` finds text that runs across the drawing. Tables and code
  within a sentence show them too, code blocks keep their text. An emoji without a drawing shows as
  the system's fonts have it, outside macOS as an outline without its skin tone, a keycap as its
  digit. A typed smiley such as `:-)`, `;-)` or `<3`, standing on its own, and an emoji's name such
  as `:rocket:` or `:+1:` show as the emoji too and are copied and searched as its character;
  `convertSmileysProperty()` and `convertEmojiNamesProperty()`, both on by default, leave them as
  typed. So does a backslash before one (`\:-)`), and code, addresses, titles and alt texts always
  keep them. The emojis with their names and smileys, and how to change or add a drawing:
  [`emojis.md`](emojis.md).
- **Search** (from 1.1.0-RC2). The view searches its text for controls of the application's own:
  it takes a search text (`searchTextProperty()`), tells the number of matches and the current
  one, counted from 0 from the top of the document (`searchMatchCountProperty()`,
  `searchMatchIndexProperty()`), goes to the next and the previous match in a `SearchDirection`,
  forward from the first match down or backward from the last one up, and clears the search. It
  finds what the reader sees: the text of headings, paragraphs, lists, quotes, code and source
  blocks and of a table's header and cells, also in rows never drawn, in the order the table
  shows them, following the reader's sort and moved, hidden or shown columns. Case and accents
  are ignored as in the search fields' list filter, but the search is one piece, its words next
  to each other, a space matching any run of whitespace. Every match is marked in a quiet amber
  (muted in Nebula Dark, pale in Nebula Light), the current one in a full amber behind dark text,
  both below the selection, and the view scrolls to
  the current match when it is not fully visible, sideways too in a wide code block or table, at
  every zoom. The view brings no search field and takes no keys for it: a `SearchInput` connected
  with `search(view)` (see [Search fields](#search-fields-in-the-same-look)) goes into the
  application's own bar, and Ctrl+F or F3 are the application's to add.
- **Text updates** (from 1.1.0-RC2). `updateMarkdown` sets a new version of the shown text, such
  as a file read again after it changed, and keeps the reader's place: the paragraph at the top
  edge stays there, also when text above it was added or removed, images keep showing their
  pictures until their files have been read again, so nothing flashes or jumps, and a search goes
  on from its current match. `setMarkdown` and the text property show another document, from the
  top. Either way the view renders only what changed: blocks, list items and quoted blocks that
  the new text holds unchanged keep their nodes, so an editor's preview can hand the view its text
  on every key, with `updateMarkdown` to keep the reader's place.
- **Source lines** (from 1.1.0-RC2). `topSourceLine()` tells the line of the Markdown text the
  reader is looking at, the first block whose top is in the visible area, and
  `searchMatchSourceLine()` the line of the current search match, both as an `OptionalInt`
  counted from 1, so an application can open the file in an editor there. A list item, a table
  row (the header too, and the row as the source has it in a sorted table) and a line of a code
  block have their own line; any other block its first. Both follow the zoom, the margins and
  `updateMarkdown`.
- **Context menu entries of the application** (from 1.1.0-RC2). `setContextMenuCallback` takes a
  `ContextMenuCallback`, called on every opening of the context menu after the view's own entries
  are in place, with the menu's entries (to add to, remove from or reorder) and a
  `ContextMenuPlace`: the source line under the right click, with the same granularity as above,
  empty in the margins. Without a callback the menu is unchanged.
- **Texts.** The labels of the copy button and the context menu (*Copy*, *Copy with header*,
  *Select column*, *Copy Markdown*), the zoom bar's texts (*Zoom out*, *Zoom in*, *Zoom levels*,
  *Reset*) and the texts of images (*Open image*, the window's buttons, the boxes' notes) are
  properties with English defaults.
- **Styling.** Its style classes (a table is `markdown-table`, the zoom bar `markdown-zoom-bar`,
  coloured code `code-keyword` and its siblings, a block image `markdown-image-block`, the
  search's marks `markdown-search-match` and `markdown-search-current`) and tokens (the marks'
  colours are `-fx-markdown-search-color` and its siblings) are listed in
  [`STYLEGUIDE.md`](../STYLEGUIDE.md).
- **In the showcase.** The *Markdown* page is a live editor with a *Zoom bar* switch, a read-out of
  the zoom, a block of every built-in language, tables, images of every kind with the switches
  *Play animations* and *Images from the internet*, a search field connected to the view with the
  choice of its direction above it, an *Insert a line at the top* button that gives the view a new
  version of its text through `updateMarkdown`, a *Margins* switch with a slider for each margin
  that sets them live, and a *Code colours* card whose CSS, the colours of the scheme in effect,
  recolours the view as it is typed.

## Form fields

Package `org.karthu.fx.form` (from 1.1.0), a collection of standardized form inputs that look and
behave alike: text, password, number (with spinner arrows), combo, editable combo, text area, path,
date and cron, each in the same shell (same height, same frame, the same icons in the same places,
the same error, bound, read-only and disabled looks), a switch and any other control without that
shell, the form row that holds any of them, and a whole form for a record. No new dependency.

<img src="images/form-inputs.png" alt="The form inputs, one row per type and one column per state" width="75%">

### The contract and the shell

- `FormInput`, the interface every form input implements: its node (and the node in it that takes
  the focus, which a row's label names), its value, its `FieldBinding`, read-only (the value can be
  selected and copied, not changed), its `FieldState` (`NORMAL`, `WARNING`, `ERROR`) and the
  messages it reports itself (`getInputMessages()`, by default none). Disabled is the node's own
  `disable`.
- `FieldBinding`, an input's binding to a variable, which karthu-fx knows by name only: bindable,
  the bound name (the application listens to it), the `BindingCandidate`s (a name and a detail,
  such as the type), missing, and its texts. An input in a shell shows a `{}` icon (or Ctrl+Space)
  that opens the list of candidates, and the bound variable as a chip with `×` in place of its
  value, which it keeps and shows again after unbinding. Once the user chose or removed a variable,
  the focus is in the input. A `SwitchInput` and a `NodeInput` cannot be bound: their binding is
  never bindable and never bound, whatever is set on it.
- `FieldShell`, the abstract shell of every input but `SwitchInput` and `NodeInput`: one border
  around the JavaFX control the type wraps, its trailing icons and the type's own controls (a
  divider, a chevron, arrows), with the focus, warning, error, drop target, read-only and disabled
  looks and the binding's `{}` icon and chip. A field type sets its content and hooks into
  read-only, binding and layout, and writes the value the user gives through one guarded path, which
  leaves a value property the application bound alone.
- `FieldFrame`, the single-line text frame: the shell around one borderless text field, exactly as
  high as a text field.
- `FormField`, the row of a form: the label above the input with a required asterisk and the
  description as its tooltip, the messages under it as `FieldMessage`s of a `MessageSeverity`
  (error, warning, info), the input's own first, then the application's, which together set the
  input's state. Label and messages can be selected and copied, and each message has its whole text
  as tooltip. While the input is disabled, the row dims its label, asterisk and messages with it
  (`:input-disabled`). It only displays; the application validates, or the `Form` the row is in. An
  input can have its label beside it instead of above (`FormInput.isLabelBeside()`), as a switch
  has; a click on that label presses the input. For a control with headings of its own
  `setLabelVisible(false)` (from 1.1.0-RC3) takes the label away, which still names the input for a
  screen reader. A help (from 1.1.0-RC3), a text in Markdown that says what the field means, stands
  behind an icon at the label: it shows under the field, or above it where the screen ends, while
  the mouse rests on the icon, and stays open after a click on the icon or F1 in the input until
  Escape or a click elsewhere. One that is higher than the room on the screen takes the side with
  more of it and scrolls, with the wheel, and with Page Up and Page Down while it is kept open. A
  screen reader reads it with the input.

### The inputs

- `TextInput`, a single line of text, such as a name or a title, in the shell: a text field with
  the `{}` icon, the chip and the error look; its value is the text exactly as typed, its prompt
  text a property.
- `PasswordInput`, a field for a secret: the text stays masked, and where the application allows
  it, an eye inside the field reveals it to check it; leaving the field masks it again. A masked
  text never reaches the clipboard (copy and cut do nothing, by shortcut and context menu);
  revealed, it behaves like a text field.
- `NumberInput`, a field for a number, right-aligned: what the user types stays as typed, also
  when it is no number, so the application can report it; `toNumber()` reads the text as a
  `BigDecimal` (a dot, no grouping, an exponent as in `1.0E21`), empty for no number, and while
  whole numbers are on only a sign and digits count. Minimum, maximum and step are properties that
  never limit typing. With its arrows on it is a spinner: stacked up and down arrows behind a
  divider and the Up and Down keys step the value within the range, a held arrow repeats, the
  mouse wheel never steps.
- `ComboInput`, a choice from a list: values of any type, each shown with its display text (a
  function, by default `toString()`), so codes read as labels. A click anywhere on the field, or
  Alt+Down, F4 or Space, opens the list; a chevron shows it is a choice. An optional choice starts
  its list with an empty entry, *(none)*, which sets no value, and a value that is not in the list
  is still shown.
- `EditableComboInput`, free text with suggestions: the user types freely, and typing opens the
  list with the suggestions that contain the text, ignoring case; a click or Enter on one makes it
  the text, Escape closes the list and keeps what was typed, and no suggestion is ever filled in
  by itself. A divider and a chevron, or Alt+Down, open the full list.
- `TextAreaInput`, several lines whose text wraps, four rows high by default, with the `{}` icon
  at the top right. The user drags a grip at the bottom right to make it taller or wider (never
  wider than its parent gives, also when restored or when the parent narrows, never lower than two
  rows) and double-clicks it to go back to the default size; the dragged size is a property the
  application may store and restore. Tab moves on to the next field, Ctrl+Tab inserts a tab.
- `PathInput`, a field for choosing a file or a directory: a browse icon inside the field (a file
  icon, in the directory mode a folder icon), or Alt+Down, opens the dialog in the field's
  `PathMode` (open, save, directory), starting in the folder of the path in the field or the last
  used one (a `DirectoryMemory`, which an application keeps across restarts on its own Preferences
  node, or in its own store), and enters the choice, relative with `/` when it lies below the
  field's base directory. The dialog is a replaceable `PathChooser`, its file types `PathFilter`s
  with *All files* added. A file dragged onto the field is entered like a choice, a path pasted
  with the quotes of the Windows Explorer's *Copy as path* loses them, and a long path shows its
  file name.
- `DateInput` (from 1.1.0-RC3), a date without a time of day: what the user types stays as typed,
  `toDate()` reads it as a `LocalDate`, empty for no date, and `setDate(...)` writes one. The field
  writes the short form of the system's locale with the year in four digits (`31.12.2026`,
  `12/31/2026`), or a pattern the application sets, and reads that form, with or without leading
  zeros, and the ISO form (`2026-12-31`). A year of two digits is no date, as its century would be a
  guess. `getExampleText()` is a date in the field's format, for the application's message or help.
  A calendar icon inside the field, or Alt+Down, opens JavaFX's calendar in the theme's look, under
  the field or above it where the screen ends, and over it only where neither side has room for the
  whole calendar; a click or Enter on a day writes it into the field, Escape closes the calendar.
  Minimum and maximum grey out days of the calendar and never limit typing.
- `CronInput`, a schedule as a Unix or Quartz cron expression (`CronFormat`), checked by rules of
  its own, without a library: the expression in a monospace font (the same font choice as the
  Markdown view's code), a small format selector inside the field (or the format as plain text
  where the application fixes it), and under the field, as the input's own message, what the
  expression means in plain English (*At 09:00, Monday to Friday*) or, once the user leaves the
  field or presses Enter, the one message of the first broken rule (*Hour must be 0 to 23, found
  24*). The value is the text as typed; the problem and the description are read-only properties
  an application reads at any time. The placeholder names the format's fields. The user's switch
  of the format converts a valid expression when nothing is lost, its weekdays written as names
  (`0 9 * * 1-5` becomes `0 0 9 ? * MON-FRI`); anything else stays as typed and is checked against
  the new format. A format the application sets never converts: it checks the text again and shows
  an error at once, so a saved expression loads the same whether the value or the format comes
  first.
- `SwitchInput` (from 1.1.0-RC3), an option that is on or off: the `ToggleSwitch` as a form input,
  its value a boolean. In a row its label stands beside it, with the required asterisk, on a line as
  high as a field's, and a click on the label turns it, as the text of a check box does. An error
  and a warning draw a ring around the switch; read-only it keeps its colours and takes the focus,
  but neither mouse nor keyboard turn it.
- `NodeInput<T>` (from 1.1.0-RC3), any other control as a form input, one of the application's own
  or one of the library that is none, such as a `TwinColumnSelector`. It is made of the control and
  a property with its value. To go to it is to go to the first of its parts that takes the focus, or
  to the one the application names, and a screen reader hears the label for the control as a whole.
  An error and a warning draw a frame around it. Read-only disables it, since the input cannot know
  how to keep the user from changing it; a control that can be read-only by itself, as a
  `KeyValueEditor`, can stay enabled, so that the user still scrolls in it
  (`setDisabledWhenReadOnly(false)`). It cannot be bound to a variable.

### Search fields in the same look

- `SearchInput`, a search field in the look of the form fields, on the frame but no form input
  (no value in the form sense, no label row, no binding): a magnifier on the left, the placeholder
  *Search*, a clear button (×) on the right while there is text, Escape to empty it. An entry
  matches when every word typed occurs in one of its texts, ignoring case and accents (*zurich*
  finds *Zürich*). One call, `filter(FilteredList, Function)`, filters an application's list as
  the user types and keeps a counter such as *1 of 2* in the field, in the warning colour when
  nothing matches; `highlight(String)` hands out a text building block for the application's own
  rows that marks every match and follows the search by itself. Another call, `search(view)` (from
  1.1.0-RC2), connects the field to a `MarkdownView` instead: the field's text and the view's
  search stay equal both ways, the counter shows the current match and the number of matches
  (*3 of 12*), Enter and Shift+Enter go to the next and the previous match, and two arrows in the
  field go to the match above and the one below, their tooltips (*Previous match*, *Next match*)
  following the view's direction. A field filters a list or searches a view, one at a time.
- `SuggestionInput<T>`, the search field with a popup of suggestions: the application's own objects
  as entries, with the text that goes into the field and the texts that are searched. Typing opens
  the popup under the field, or above it where the screen ends, as wide as the field, each
  suggestion one line with the typed parts bold (a line too long for the popup ends in an ellipsis),
  the first preselected; the arrows, Page Up and Down, Home and End move, Enter or a click applies,
  Escape closes and keeps the text, Down in the empty field shows every entry, and *No matches*
  keeps the popup open. The chosen entry is an event and a property, null again as soon as the text
  is edited. An application draws richer rows with its own cell factory, such as cards of people
  with the marks in every line, and turns on a footer with the count (*2 of 14 people*) and the key
  hints; no row is ever wider than the popup. Turned on (from 1.1.0-RC2), a chevron at the field's
  right end, the combo input's, makes it a filterable combo box for the mouse too: a click opens the
  popup as Down does, a click on the open popup's chevron closes it; greyed out while disabled or
  read-only, its tooltip (*Show suggestions*) a property. Off by default.

### A whole form

`Form` (from 1.1.0-RC3) is a form for one record: sections of fields, what of them was changed and
what is wrong, and a footer with *Discard* and *Save*. An application describes the fields with
their rules, opens a record and stores what it gets back. It writes no code for what counts as
changed, for when a message shows, for the way back or for the state of the buttons.

The fields and their place:

- **Sections and fields.** `Form.addSection(title, text)` gives a `FormSection`, a card with a title
  and a text, both of which may be empty, and its `add(label, columns, input)` a field: a
  `FormField` with any of the inputs above. A section has six columns. Each field says how many it
  takes, follows the one before in the order of the code, which is the order of the Tab key too, and
  goes on to the next line where there is no room left; `startRow()` begins a line earlier. Nobody
  places a field by line and column. A message wraps at the width of its field, and a switch stands
  on the line of the inputs beside it. A form is built once, before it shows, and nothing is taken
  out of it.
- **Tabs.** For more fields than one page takes, `Form.addTab(title)` gives a `FormTab`, which takes
  the sections; sections of the form itself beside tabs are refused. All tabs are one record with
  one *Save*. The strip shows from the second tab on, and every tab stays in it: one without a field
  that shows says so in a short line. A record opens with the first tab, and after *Save* and
  *Discard* the tab stays. At its title stands one mark, the most urgent: the number of errors, a
  star while a required field is empty, the number of warnings, a dot while a stored record is
  changed there. Errors and warnings count once the reader has seen them at their fields. The mark
  has a place of its own, so no tab moves, and the tooltip and a screen reader say it in words. Who
  changes the tab, by a click or by Ctrl+Page Down, Ctrl+Page Up, Ctrl+Tab and Ctrl+Shift+Tab, comes
  back to the field they were in there, with the cursor and the scrolled place as they were, or else
  into the first field.
- **Text and help.** The text of a section stands beside its fields, in Markdown with lists, tables,
  code and links: what holds for all of them. `FormEntry.help(markdown)` puts what a single field
  means behind an icon at its label. The links of both go to one handler of the form,
  `setOnLinkAction`. They are followed with the mouse alone, since nothing in a text or a help is a
  stop of the Tab key, neither a table nor the copy button of a code block: what a reader cannot do
  without belongs into a field or an action.
- **Places.** The fields scroll and the footer stays in view. Title and text stand beside the
  fields, and above them in a section below 600 pixels. Where the fields have less than 430 pixels,
  each takes a line of its own. While the form gets narrow and wide again, the focus, the typed text
  and the field at the top edge stay as they are, and the scroll bar comes and goes without moving a
  field. A field that gets the focus by Tab comes into view with its label and its messages. A press
  on an empty place of the form leaves the focus in the field.
- **Folding.** `FormSection.foldable(summary)` lets the reader fold a section of rarely used fields
  by an icon at its title or by the title itself, and `setFolded(true)` starts it folded. Folded it
  shows one line, such as *Timeout 30 s, 3 retries*, from a function that the form asks again at
  every change. The icon is a stop of the Tab key, works with Space and Enter and tells a screen
  reader its state. The fields of a folded section are no stops.
- **No label above.** A control with headings of its own needs no label above it:
  `FormEntry.hideLabel()` takes it away, and it still names the field in the footer and for a screen
  reader.

Their values, and what is wrong with them:

- **Typed values.** `add` gives a `FormEntry<T>`, through which the application reads and sets the
  value: a text, the item of a choice, a `Boolean` for a switch, a `BigDecimal` for a number input,
  a `LocalDate` for a date input, and any other type through a `FormConverter`, of which a whole
  number and a `Path` are ready. Nothing is the empty text, false, an empty collection or null, by
  the type, and a text that cannot be read gives null. A date counts as the date and not as its
  text, so another format of the field changes nothing in the record.
- **Lists, sets and maps.** The value of a `NodeInput` may be a collection. It counts by what is in
  it, a list by its order, a set and a map regardless of one, and an empty one is nothing. What the
  control's property holds when the field is added decides how the form sets it: an observable
  collection is the control's own, and the form changes what is in it; any other is replaced with
  each value. The application sets and gets copies, which include the collections in a collection.
- **Rules.** `FormEntry.required()` has a field filled in, which an asterisk shows. A switch has to
  be on then, while a *No* chosen in a list is an answer. `requiredWhen(condition)` asks for it only
  while a condition holds, such as a phone number while there is no address to write to; asterisk,
  legend and message follow it at every change. `error(rule)` and `warning(rule)` take a function of
  the typed value that gives what is wrong, in words that follow the label, or null. An empty
  required field says *is required* and nothing else, a text that cannot be read as the type is an
  error in the converter's words, such as *is no date such as 31.12.2026* in the field's own format,
  and what an input reports itself, such as the schedule input, counts as a rule. The converter's
  words are the message of an `IllegalArgumentException`, shown as it is. That of a subclass, such
  as the `NumberFormatException` of `Integer.valueOf`, is meant for a programmer and repeats the
  text, so the field only says *cannot be read*, as a `PasswordInput` always does. Every change of
  any field asks all rules again, so a rule may compare two fields and goes as either is put right.
  A warning shows while there is no error and keeps nobody from saving.
- **Functions that throw.** A rule, a condition, a converter or the line of a folded section may
  fail on a value nobody thought of. The form logs that once and goes on: the rule says nothing, a
  condition keeps to its last answer, the text *cannot be read*, the line is empty. What the reader
  typed stays a change that they can save and are asked about before they leave. In a form with a
  `PasswordInput` the log names only what failed and where, for every function, the save handler and
  the actions too: each of them may read the password, and the message of an exception may repeat
  it.
- **When messages show.** Nothing shows in a field the reader only comes through, nor while they
  type in it for the first time. What is wrong shows once they changed the field and went on to
  another control, and from then on with every change. Going to another program leaves no field, and
  a message that comes of a press with the mouse waits until the button is up, so the press hits
  what it aimed at. Another record and *Discard* hold everything back again. So does a *Save* that
  the application took, but for a field whose warning shows and for one that was changed since the
  press: a reader who then empties a field to type it again hears nothing until they leave it.
- **Fields that come and go.** `showWhen(condition)` shows a field only while the condition holds.
  Hidden it gives the empty value, has no messages and does not count as changed, but keeps what was
  typed for when it shows again. A section none of whose fields shows is hidden too, and the focus
  of a field that hides goes to the next one.
- **Notes.** `note(text)` says under a field what the application did to it, such as *Set to 465 for
  SSL/TLS.*, until the field's next change. It gives way to an error, a warning and the value of a
  variable.
- **The list of what to fix.** *Save* with an error asks nobody. It shows every message, lists the
  fields with an error above the footer and goes to the first one. Each field of the list is a link
  with its error as tooltip: it unfolds the section, scrolls to the field and marks its text. A
  field that is right by now keeps its place with a tick, one that gets an error meanwhile joins at
  the end, and with the last one put right the list says so. A screen reader is told of the list as
  it appears. In a form with tabs the fields stand after the title of their tab, and *Save* goes to
  the first one on the tab in front, or else to the first tab with one. Each section says at its
  title how many of its fields have an error that shows, or else a warning.

Records and saving:

- **Records.** `open(fill)` shows a record the application has, `openNew(fill)` one it does not have
  yet. Every field first goes back to the value its input had when it was added, then the function
  sets the record's values, and nothing counts as changed. A field is changed while it differs from
  that, nothing and the empty text being the same, and `changedProperty()` tells whether one is.
  *Discard* brings everything back. `newRecordProperty()` tells whether the record is a new one that
  is not saved yet, for a field that only such a one needs. Where the function throws, the caller
  gets the exception and the form is as before any record was opened, so no half of one shows.
- **Saving.** The button, Ctrl+S and `save()` ask the application's handler (`setOnSave`), which
  gives a `CompletionStage<FormAnswer>` and may complete it on any thread. The form sets it no
  limit, so the stage needs one (`orTimeout`). Meanwhile a progress sign shows, the buttons do
  nothing but stay as they are, also when a change is taken back, so the focus stays too, and the
  reader can go on typing. What the fields held as the handler gave its stage becomes the saved
  state, also what it set itself, such as the name of a host without the blanks around it, and what
  was typed since is the next change. An answer that comes after the reader went on to another
  record changes nothing. A record that the handler itself opens, or the step of `withValues`, such
  as the next new one, is part of the save: it shows as it was opened, and all the same a dialog
  closes and who was leaving leaves. A handler that fails leaves the changes as they are and is
  logged.
- **Answers.** `FormAnswer.done()` and `done(text)` say that it is done, `failed(text)` that the
  whole failed, and `failed(entry, message)` what the server did not take of a field;
  `and(entry, message)` adds another field and `and(text)` another line about the whole, such as
  what a server says about something the form has no field for. `withValues(step)` adds to an answer
  that it is done what the application learnt as it stored the record, such as the number the server
  gave it or a password field that is emptied: the step sets values that are saved already, and a
  field the reader changed meanwhile keeps what they typed. `cancelled()` is for a handler that
  asked the reader something more, such as which file to import, and they closed the dialog: the
  form says nothing, changes stay changes, and a reader who was about to leave stays. A text about
  the whole stands above the buttons, in as many lines as it needs. A message stands at its field
  until the field changes or the form asks again, and above the buttons the form lists exactly those
  fields. It goes to the first one only if the reader waited, with tabs as after *Save*: to one on
  the tab in front, or else the first one's tab comes to the front. Who typed on or went elsewhere
  meanwhile, to another tab too, keeps their place. A message for a field that does not show, or
  that was changed meanwhile, joins the text. A message without words is not lost: a field says *was
  not accepted* then, and about the whole the form says that something went wrong, as it does
  without any answer. What stands above the buttons has an icon that closes it, and the next message
  takes its place.
- **Actions.** `addAction(text, handler)` adds a button at the left of the footer, such as *Send a
  test mail*. Like *Save* it first has every field that shows be right, works with what stands in
  the fields, is answered with a `FormAnswer` and names itself in the status meanwhile. It stores
  nothing, so what was changed stays a change; only what its answer sets by `withValues`, such as a
  key the server just renewed, is saved. One thing is asked for at a time. In a form with tabs
  `addAction(text, handler, tab)` names the tabs it needs, such as *Connection* for *Test
  connection*: then only their fields have to be right, and what is wrong on another tab neither
  stops the action nor shows because of it. The `FormAction` it gives can change the button's text
  and run the action from another place.
- **Leaving.** `leave(next)` is the one call before the application shows another record or closes
  the window. Without changes, also in a new record nobody typed in, `next` runs at once. With
  changes a dialog names the changed fields and asks *Save the changes?*. *Save*, which Enter
  presses, runs `next` once the record is stored, and not when a field is wrong or the server
  refuses. *Discard* takes the changes back and runs it. *Keep editing*, which Escape and the
  window's close button press, takes the reader back into their field. While the form is being saved
  the answer is awaited first. `setLeaveQuestion` replaces the dialog by a `LeaveQuestion` of the
  application's own, which gets the words and the labels of the changed fields (`changedFields()`).
- **Footer.** The actions, the legend of the asterisk, the progress sign, the status, *Discard* and
  *Save*. The status says *No changes*, names the changed fields, or says *Not saved yet* for a new
  record and *Saved 14:02* after saving, with the number of warnings if there are any. More than
  three changed fields of a form with tabs are told by their number and the titles of their tabs.
  The legend shows while a field shows that has to be filled in. The buttons are grey only while
  there is nothing to do. Where it is narrow the legend goes first, then the actions take a line of
  their own, then the end of the status goes, which a tooltip shows whole.

More ways to use it:

- **Variables.** `form.getVariables()` takes the application's variables, each a `FormVariable` with
  a name, a type (text, number, date, schedule or secret) and, where it is known, its current value.
  A field with `bindable()` offers those of its input's type, `bindable(filter)` some of them, and
  the reader chooses one in place of a typed value, which waits under it. The record then holds the
  name (`getVariable()`, `setVariable(name)`), and the value is the empty one. Such a field counts
  as filled in, and is changed by another variable alone. Under it stands the variable's current
  value, a date as the field writes it, a schedule also in words, of a secret only that it is one: a
  secret that comes with a value is refused, so a form never holds one. What the rules say about the
  current value is a warning that names it. A variable that is gone is an error, at the field and at
  its tab as the record opens, until the list has it again. Taken away from a field that has to be
  filled in, it leaves an empty one, which says so once the reader leaves it, or at once where
  *Save* or an action asked for it before, as the list above the buttons does. The list may change
  at any time. A switch and a `NodeInput` take no variable.
- **Read-only.** `setReadOnly(true)` is for a reader who may look at a record and not change it.
  Every input is read-only, its value can be selected and copied, and *Save*, *Discard*, the status
  and the legend go; without an action the whole footer does. Actions stay, since they change no
  record, and run whatever is wrong with the fields, which the reader could not put right. No field
  is asked to be filled in, so a tab says only what is wrong on it. A variable shows with its
  current value, and one that is gone still says so. `FormEntry.setReadOnly(true)` does it for one
  field, and what the application says of a field while the whole form is read-only holds
  afterwards. Leaving asks nothing.
- **Without Save.** `setFooterVisible(false)` is for settings that take effect at once: there is no
  *Save*, no *Discard* and no action. `setOnApplied(handler)` gets each entry whose value the
  application should take: a text once the reader left the field, a switch, a choice, a day of the
  calendar, a chosen file or a variable at once. It hears of no value twice and of none that did not
  change. A wrong value stays in the field with its message, the application keeps the last right
  one, and it applies once it is right, also by a change elsewhere, as a variable that was gone does
  once the application has it. While the reader types nothing applies, in the other fields neither.
  A field that hides applies as empty, and with its own value as it shows again. An applied value is
  the saved one. Leaving, and opening another record, apply the field the reader is in and ask
  nothing. Where the handler throws, the field says that the value could not be applied.
- **In a dialog.** `new FormDialog(owner, title, form)` puts a form into a themed window of its own,
  such as *New user*. It belongs to its owner, which waits meanwhile, takes its icons, opens over
  its middle with the cursor in the first field, as large as the fields need or as `setPrefSize`
  says and never larger than the screen, and can be made larger. `setSaveText` gives the main button
  a text such as *Create user*, which the question uses too, and *Cancel* stands in place of
  *Discard*, never grey. The dialog closes once the record is saved, and `showAndWait()`, or
  `isSaved()` after `show()`, says whether it was. An error in a field or a refusal of the server
  keeps it open. Nobody sees the text of `done(text)` there, so the window behind it says what there
  is to tell. A form stands in one dialog, which is shown again after another record was opened; a
  second one around the form is refused. *Cancel* closes at once; Escape and the window's close
  button ask first when something was typed. Escape closes an open help, list or calendar before the
  dialog. While the record is being saved each of them waits for the answer. A read-only form has
  one button there, *Close*. One without its footer has none: Escape and the window's close button
  apply the field the reader is in and close, and `isSaved()` says whether a value applied.

Focus, keys and texts:

- **Focus.** `requestFocus()` of the form puts the cursor into the first field of a record just
  opened, such as a new one, and later into the field the reader was in last, with tabs the one on
  the tab in front. Whenever the reader gets their field back, also as a button turns grey, a
  message is closed or its tab comes to the front again, the caret and what they marked are as they
  left them. Opening a record alone moves no focus, so the arrow keys go on through a list beside
  the form.
- **Keys.** Ctrl+S saves from every field. `registerCommands(registry, group, idPrefix)` makes it a
  command of the window instead, and `setSaveKeyEnabled(false)` leaves it to the application, as in
  a window with several forms. Enter does nothing, so nobody saves half a form by mistake, and it
  does not reach the default button of a window around the form. A text area and an open list keep
  it. The keys that change the tab are the form's in every field, a text area too, and
  `registerCommands` shows them in the window's list of keys.
- **Texts.** `FormTexts` holds every text of the form's own, and one object can serve every form of
  an application: `new Form(texts)`.

### Texts, styling and the showcase

Every text the components show is a property with an English default, except the cron input's:
its plain text and its messages are fixed English (the rules are internal, so a language can come
later without an API change), and its format names come from `CronFormat`. Its placeholders are
properties like the other texts.

The style classes, pseudo-classes and tokens are listed in [`STYLEGUIDE.md`](../STYLEGUIDE.md)
(*Form fields*, and *Form* for a whole form).

The showcase's group *Form Inputs* starts with an *Overview* of every input type by state, then one
page per type (*Text Input*, *Password Input*, *Number Input*, *Combo Input*, *Editable Combo
Input*, *Text Area Input*, *Path Input*, *Date Input*, *Cron Input*, *Search Input*) with every
state and a field to try out; the switch is on the *Overview* and in the forms. The *Search Input*
page also filters a list and shows person cards built from the public API. A search field connected
to a Markdown view is on the *Markdown* page. The *Form* page shows a whole form beside a list of
records, with a pretended server that stores them and tries them out; what it answers can be chosen.
There are three examples: a mail server on one page and an SFTP connection on three tabs, whose
fields can take their values from variables, and a user, whose permissions are a table of ticks that
a role sets and whose groups are chosen in two columns, both controls that are no form inputs
(`NodeInput`). Switches put the form into a narrow place, make it read-only and take its footer
away. Another record over a change asks first. The same form makes a new record in a dialog; a new
user is made only there, and a user name that somebody has comes back from the server to its field.

## Commands and keyboard shortcuts

Package `org.karthu.fx.command` (from 1.1.0-RC2): the commands of a window and their keys, which
the user changes in a dialog. No new dependency.

- **Commands.** An application creates a `CommandRegistry` for its window's scene, one per window,
  and adds its groups (`addGroup`: an id and a translatable name, shown in the order they are
  added) and its commands: each `Command` with an id, stable and unique in the registry, a
  translatable name, a group, a default key or none, and its action. A command runs when its key
  is pressed anywhere in the window, once, and never while it is disabled (`disabledProperty()`):
  a disabled command leaves its key to the next command outward. A control that consumes a key
  keeps it, so a focused text field keeps its editing keys (Ctrl+C, X, V, A, Z), and while a text
  input has the focus no command runs on Ctrl+Alt with a key that may type a character (any key
  but a function or navigation key), so typing `@` or `{` with AltGr never runs one. That holds
  for a default and for a key the user recorded alike: a command on *Ctrl+Alt+S* runs everywhere
  but in a text input, so a command that must run while the user types needs a key without Alt.
- **Bound controls.** `bind(menuItem)` gives a menu item the command's action, its disabled state
  and its current key as the accelerator, following every change of the key; `bind(button)` gives
  a button, a toggle button or a hyperlink the action and the disabled state. The display text of
  the current key is a property, `shortcutDisplayTextProperty()` (*Ctrl+S*, empty without a key),
  from which an application builds the tooltips and prompts that name a key, so they never name
  one that no longer works.
- **Keys.** A `Shortcut` is one key combination: a key, such as a letter, a digit, a function key
  or a named key (the arrows, Home, Delete, the keys of the numeric keypad), with Ctrl, Alt and
  Shift (`Shortcut.of(KeyCode.S, CTRL)`), or a punctuation character with Ctrl and Alt
  (`Shortcut.of('+', CTRL)`). A character runs on whichever key types it on the user's keyboard,
  with Shift or without, and on the numeric keypad's key for it: *Ctrl++* runs on every plus key
  of a Swiss, German or US keyboard, so an application catches no variants of its own. The key
  that types the character with Shift runs it without Shift too, as a fallback: Ctrl and `=` on
  a US keyboard run *Ctrl++*, as they zoom in a web browser. The fallback gives way to the key's
  own meaning: never a letter or a digit key (Ctrl and `1` on a Swiss keyboard, where `+` is
  Shift and `1`, stay *Ctrl+1*), and a command on the character the key types without Shift,
  such as *Ctrl+=*, runs before it. A digit runs on the keypad's digit too. Ctrl is the
  platform's shortcut key. `isRecordable()` says whether a user may choose a key: F1 to F12
  alone or with any modifiers, every other key only with Ctrl or Alt. The application's own
  defaults may be any key, such as Delete or Esc on a canvas.
- **Parts of the window.** A `CommandContext` (`addContext`) names a part of the window, such as a
  document area or a canvas, by its node: its commands run while the focus is on that node or
  inside it, and win there over the commands of the window, and of parts around it, on the same
  key. Parts nest as their nodes do, the innermost asked first. A menu item of such a command
  shows its key, which runs the command only inside its part. A fixed command
  (`addFixedCommand`) shows a key a component owns, such as *Copy* on Ctrl+C in a document: its
  key never changes, it counts in the dialog's clashes, and without an action it leaves the key to
  the component.
- **Keeping the keys.** The registry stores nothing. `getChangedShortcuts()` gives out the keys
  that differ from their defaults as a map from command id to a text (`file.save=Ctrl+Shift+S`,
  an empty text for a removed key), `changedShortcutsProperty()` reports every change, and
  `setChangedShortcuts` takes such a map back on the next start, to each window's registry when
  the application has several. Taking it back is tolerant: an entry the registry cannot use (an
  unknown command, an unreadable text, a key the user may not choose, a fixed command) is skipped
  and logged, and the command keeps its default. A key the user chose stays when a later version
  gives another command of the same part that key as its default; the other command is then left
  without one. Only changes are kept, so a new default reaches every user who left that key
  alone, and `resetShortcuts()` puts every key back. The text form, `Shortcut.toText()` and
  `Shortcut.parse`, is the same in every language: the modifiers in the order Ctrl, Alt, Shift,
  then JavaFX's name of the key or the character (`Ctrl+Shift+S`, `F5`, `Ctrl+Page Up`, `Ctrl++`).
- **The dialog.** `ShortcutsDialog` (`new ShortcutsDialog(owner, registry).showAndWait()`) is a
  modal window with the normal title bar, the theme and the owner's icons, centred on its owner,
  room for about 18 commands in four open groups beside two folded ones; with more, the list
  scrolls, and folding a group makes room. On top a search field, the filters *All*,
  *Modified* and *Conflicts* and *Reset all*; then the columns *Command* and *Shortcut*; then
  every command in its group, the groups with their counts and folding with a click, each command
  with its key as key caps or *Not assigned*, and a small mark with the part's name where its key
  holds only in a part of the window; at the bottom a counter (*30 commands · 1 modified · 1
  conflict · 1 not assigned*), *Cancel* and *Apply*. The search finds a command by its name, its
  group, its part or its key (`ctrl+0` finds both commands of a clash on Ctrl+0), ignoring case
  and accents as the search fields do, and shows the groups with matches open and hides the
  others, each group counting the commands that show; *Modified* shows the keys that differ from
  their defaults, also those set in an earlier session, *Conflicts* the clashes, and an empty
  result says *No matching commands*. *Reset all* puts every key back to its default, for the
  dialog until *Apply*. Enter, a double-click or the pencil records a new key:
  the field shows the modifiers held, *Press keys…* and *Esc to cancel*, and the first key the
  user may choose becomes the command's key, punctuation by its character. A refused key says why
  while recording goes on; Esc, a click elsewhere or leaving the field cancel. The ×, Delete or
  Backspace remove a key, and a key that differs from its default carries a dot and a reset
  button. A key on two commands of one part, fixed ones included, marks both rows in red with
  *Also used by …* and a one-click fix, *Remove there*, and *Apply* waits until no conflict is
  left. A key of a part that a command around it holds too is no conflict: the row names the
  command it overrides there. *Apply* hands the changes to the registry, which reports them once;
  *Cancel* and closing the window drop them.
- **The editor.** `ShortcutsEditor` is the dialog's content as a node, for a settings page in the
  application's own window. It works on a copy of the keys: `apply()` hands the copy to the
  registry, `discard()` drops it and shows every command again, the search cleared and *All*
  chosen, and `hasChangesProperty()` and `hasConflictsProperty()` enable the page's own buttons.
- **Texts and styling.** Every text of the dialog and the editor is a property with an English
  default, the counter's parts as formats with a form for a count of one (*{0} conflict*, *{0}
  conflicts*). Colours come from the theme's tokens; the style classes and
  pseudo-classes (`shortcuts-row` with `:modified`, `:conflict`, `:override` and the others) are
  listed in [`STYLEGUIDE.md`](../STYLEGUIDE.md) (*Shortcuts editor and dialog*).
- **In the showcase.** The *Shortcuts* page, directly under the *karthu-fx* section, is a small
  example application of 30 commands in six groups, some without a key and one fixed, with a menu bar, a
  toolbar whose tooltips name the keys, a note field and a document as parts of the window with
  keys of their own, and two switches that disable a command. It reads out the last command that
  ran and the text list the application would keep, hands a stored list with entries it cannot use
  back to the registry, opens the dialog, and holds the editor in a card with buttons of its own.
  The showcase's window has one registry, which the *Chat* page shares: once that page was open, the
  dialog and the editor list the chat view's commands too.

## Side bar and navigation tree

Package `org.karthu.fx.sidebar` (from 1.1.0-RC2): navigation for the edge of a window, like the
tool window bar of an IDE. A side bar opens one panel at a time beside the application's content,
and a navigation tree is the ready-made content of a panel, or a navigation on its own. No new
dependency.

- **The side bar.** `SideBar` is one node the application places beside its content like any
  other, for example in the left or the right region of a `BorderPane`. At the window's edge it
  shows a narrow stripe with one icon button per tab, the tab's title as its tooltip and as the
  text a screen reader names. A click on a button opens its tab's panel between the stripe and the
  content, which becomes narrower, never covered, and puts the focus into the tab's content. A
  click on another tab switches, a click on the open tab collapses the side bar to its stripe, and
  a click while collapsed expands it again; the hide button in the panel's header and *Hide* in its
  menu collapse it too. One tab is open at a time, its button marked in the accent colour, and
  everything happens at once, without animation. `side` is `LEFT` (the default) or `RIGHT`,
  mirrored, and the side bar carries the pseudo-class `:left` or `:right` of its side for rules
  of the application's own; two side bars, one on each side, are two instances.
- **Tabs.** A `SideBarTab` has an id, stable for its life, a title, an Ikonli icon, any node as
  its content, a visible flag, and its own header buttons and menu items. `getTabs()` holds them in
  the order of their stripe buttons. The application adds, removes and hides tabs at any time; a
  hidden tab has no button, and removing or hiding the open tab collapses the side bar and selects
  no tab. The user does not reorder them.
- **Badge.** A tab's `badge` (from 1.1.0-RC3), a count such as unread messages, shows as a small
  round badge on the top right corner of its stripe button while it is positive, also while the
  side bar is collapsed; zero or less shows none, and a count above 99 shows as *99+*. The
  application sets the count or binds it to its own. The tab's `badgeTextFormat` (*{0} new*) says
  what the count counts: the stripe button's tooltip and accessible text add it with the whole
  count, *Chats, 3 new (Alt+1)*, so that a screen reader names it too.
- **Actions.** A `SideBarAction` (from 1.1.0-RC3) is a button at the foot of the stripe, below
  the tabs, that runs an action of the application, such as *Lock*, and never becomes the selected
  tab: a click runs it and leaves the open tab, the collapsed flag and the focus as they were.
  `getActions()` holds them in the order of their buttons. An action has a text, its button's
  tooltip and accessible text, and an Ikonli icon, drawn as a tab's button at rest in both schemes;
  its button keeps its place while the side bar is collapsed. An action runs a `Runnable`, or a
  `Command` of the application's `CommandRegistry`: then a click runs the command as a bound
  button does, the button is disabled while the command is, and its tooltip names the command's
  key, *Lock (Ctrl+L)*, following every change. As the tabs' buttons, the actions' are no stop of
  the Tab key; the command's key is how the keyboard reaches the action. A hidden action
  (`visible` false) has no button and takes no room, so an application shows an action only while
  it applies, and disables its command too when the key should not run either.
- **Header and menu.** The panel's header is one row: the tab's title, the tab's own buttons, the
  content's buttons, the three-dot menu button and the hide button. The menu, which the menu button
  opens and a right click on the header or on a stripe button too, lists the tab's items, the
  content's items and, below a separator, *Hide*. A side bar whose menus hold only *Hide* leaves the
  menu button out with `menuButtonVisible` false (from 1.1.0-RC3); a right click still opens the
  menu. Buttons follow the toolbar rule in
  [`STYLEGUIDE.md`](../STYLEGUIDE.md): actions first, view options next, settings last in the
  menu, and only what more than 5 % of the users need as a button.
- **What the content tells the side bar.** A content node that implements `SideBarContent` adds
  its own header buttons and menu items, says where the focus goes when its tab opens, and how to
  focus its search; every method has a default, so a node implements only what it offers. Any
  other node is shown as it is, with the tab's own buttons and items.
- **Width.** The panel has one width for every tab, `contentWidth`, 260 pixels by default, so that
  switching tabs never moves the content. The user drags the resize edge on the panel's inner side,
  within `minContentWidth` (160 pixels) and `maxContentWidth` (600 pixels); a drag below the
  smallest width stops there and never collapses the side bar. A width the application sets is
  kept within the limits too, so it reads back the width the panel shows.
- **Keeping the layout.** The side bar stores nothing. An application that brings the layout back
  after a restart keeps `contentWidth`, the selected tab's id and `collapsed`, and sets them again
  on the next start, the limits before the width.
- **Commands and keys.** `registerCommands(registry, group, idPrefix)` adds the side bar's commands
  to the application's `CommandRegistry`, where the user finds them in the list of shortcuts and
  changes their keys: per tab *Show* and its title, on Alt+1 to Alt+9 for the first nine, which
  opens the tab with the focus in its content, or collapses the side bar when the tab is open;
  *Hide Side Bar* on Shift+Escape while the focus is in the side bar, in its search field too; and
  *Search in Side Bar*, without a key, which expands the side bar and puts the focus into the
  selected tab's search. A tab added later gets its command, a removed or hidden tab's is disabled.
  A second side bar registers with `registerCommands(registry, group, idPrefix, false)`: its tabs'
  commands come without keys, for the user to record, while its *Hide Side Bar* keeps Shift+Escape,
  which holds in its own side bar only. The stripe's tooltips name the tabs' keys (*Files
  (Alt+1)*), the hide button's the key of *Hide Side Bar* (*Hide (Shift+Escape)*), following every
  change. Without a registry there are no commands, and the side bar works by mouse.
- **Focus.** Opening a tab by a click or by its command puts the focus into its content: a
  navigation tree's tree, on its selected entry. When the panel hides with the focus in it, the
  focus goes back to where it last was outside the side bar.
- **The navigation tree.** `NavigationTree<T>` shows the application's own tree of JavaFX
  `TreeItem`s under a hidden root and follows every change of it. An entry's text comes from the
  text function (by default the value's string form), its Ikonli icon, or none, from the icon
  function. The `OpenMode` decides how the user opens an entry: `DOUBLE_CLICK`, the default, by a
  double click or Enter, as in a file manager; `SELECTION` as soon as the user selects it, by a
  click or an arrow key, as in a list of pages. The open handler (`onOpen`) receives the entry's
  value, the application's own; a folder's too, which the application ignores when it has no use
  for it. A double click or Enter (a single click in `SELECTION` mode, on the click, not on the
  press, so a drag that starts on a folder leaves it as it was) also folds or unfolds a folder,
  and the disclosure arrow always does. `selectedValue` is read-only, `select(value)`
  selects the entry that holds a value, unfolds the folders above it and scrolls to it, and
  `expandAll()` and `collapseAll()` unfold and fold the whole tree. A placeholder shows while the
  tree has no entry. The inner `TreeView` is exposed, for a context menu or the application's own
  cells.
- **Search.** A `SearchInput` over the full width above the tree (`getSearchInput()`) narrows it as
  the user types to the entries that match by karthu-fx's search rule (several words narrow, case
  and accents ignored) and the folders above them, all unfolded; a folder whose own name matches
  keeps all its entries. The default cell marks the matching characters, the field counts the hits
  out of all entries (*3 of 43*), and *No matches* shows when nothing matches. A search text
  function (`searchTextFunction`) lets the search find an entry by a text it does not show, such as
  a summary or keywords. Emptying the field gives back the tree folded exactly as the user left it,
  the selected entry unfolded to and scrolled to; a field of whitespace only is no search either,
  and the field shows no counter for it. The search text stays while the side bar is
  collapsed. Cells of the application's own receive the application's values during a search too
  and mark the hits with the field's `highlight(text)`. Keys of its own, without a registry: Ctrl+F
  inside the tree focuses the field, Arrow down moves to the first hit without children, past a
  folder whose name matches too (a folder only when every hit has children), Enter opens it,
  Escape clears the search. In a field without a search Arrow down moves the focus to the tree's
  selected entry.
- **On its own.** A navigation tree stands in any layout without a side bar. As a `SideBarContent`
  it offers *Expand All* and *Collapse All* as its `getHeaderButtons()`, which the application then
  places itself.
- **Texts and styling.** Every text is a property with an English default: *More*, *Hide*, the
  names of the commands and of their context (*Show {0}*, *Hide Side Bar*, *Search in Side Bar*,
  *Side Bar*), a tab's badge text (*{0} new*), *Expand All*, *Collapse All* and *No matches*; an
  action's text is the application's. Colours come from the theme's tokens, in both schemes; the
  style classes (`side-bar`, `side-bar-tab`, `side-bar-action`, `navigation-tree` and their parts) are listed in
  [`STYLEGUIDE.md`](../STYLEGUIDE.md) (*Side bar and navigation tree*).
- **In the showcase.** The *Side Bar* page in the *Components* group: an example window with a
  side bar of three tabs, a project's files in a navigation tree that opens a file on a double
  click or Enter and finds a file by its kind too, a guide in a navigation tree that opens a page
  as soon as it is selected, its stripe button's badge counting the pages not opened yet, and
  notes, a list of the application's own with a *New Note* button in its header and *Clear Notes*
  in its menu, and below the tabs the action *Settings*, which a check box hides and shows again;
  a switch puts the side bar on the left or the right, and read-outs name what was opened or run
  and the state an application would keep. The page's side bar registers no commands: their
  keys would hold in the whole showcase window, on every page. The
  window's own navigation is a side bar as well: its one tab, *Components*, is a navigation tree
  of the showcase's sections, groups and pages that opens a page as soon as it is selected. When a
  search hides the open page's row, which clears the tree's selection, the showcase selects the
  row again as soon as the tree shows it, during the search or after it, without opening anything.

## Chat

Package `org.karthu.fx.chat` (from 1.1.0-RC3): a chat in which people talk to each other, in two
components on one model. `ChatList` shows the reader's conversations and is made to lie in a side
bar's tab; `ChatView` shows one conversation as cards, others' messages on the left and the
reader's own on the right, each rendered as Markdown. Beside them, `ChatRingBar`, made for a view,
shows what rings for the reader above the whole window. The backend stays the host's: the components
show what the host puts into the model and report what the reader does through handlers. No new
dependency.

- **The model.** One `ChatModel` per window, given to the constructor of each component: the reader
  (`me`, a `ChatPerson`), the rooms (`ChatRoom`, of a `ChatRoomKind`: `DIRECT`, `GROUP` or
  `PERSONAL`), the open room, the connection (`ChatConnection`), the reader's switch `showMeOnline`,
  the layout of the list's folders (`ChatLayout`), the reader's storage use and limit, what rings for
  the reader now (`ringings`, a `ChatRinging` each) with the ring tone (`ringSound`, `ringVolume`,
  `ringMuted`), the emojis the reader inserted last (`recentEmojis`), and the texts (`ChatTexts`).
  A room holds its members, those writing in it right now (`typing`), the messages
  the host has loaded (`ChatMessage`, oldest first, and `hasOlder` while there are more), each with
  its content (`ChatContent`: a `Text` of Markdown, a `Secret` or a `Ring`, none while the device
  cannot read it), the message it answers (`replyTo`, a `ChatReplyTo`), the reactions people gave it
  (`reactions`, a `ChatReaction` per person), who is asked to read it and who did, when its author
  marked it as important (`importance`, a `ChatImportance`), and the answers to a ring (`ringAnswers`, a
  `ChatRingAnswer` per person), the reader's ring that runs in it (`outgoingRing`), the files the
  reader sends (`uploads`), the files another device uploads (`arrivingFiles`),
  every file of the room (`files`), the lines of its history (`lines`), its notice (`notice`) and
  mark (`mark`), its member lines and actions for its settings (`memberLines`, `roomActions`), its
  actions in the list's context menu (`listActions`), and the unread count, which counts the
  messages by others that were not deleted and what the host counts besides them, such as an
  invitation, which it states in `unreadBesidesMessages`. What the components offer of their own
  reaches the application through their `onX` handlers; what the application offers room by room it
  puts into the model as `ChatAction`s, in the notice, the member lines and the room's actions. A
  file (`ChatFile`) carries the state of its transfer (`ChatTransfer`: waiting, moving, waiting for
  the connection, done, cancelled or failed), where this device saved it (`savedTo`) and the files
  it was sent with (`group`, a `ChatFileGroup`); an arriving file (`ChatArrivingFile`) its sender,
  its size, when its upload was announced and the bytes arrived so far (`bytesArrived`), but no name
  and no type.
- **Who writes what.** The host creates the model objects, one per person, room, message and file,
  and sets their properties from its backend, on the JavaFX Application Thread only. The components
  write three properties of the model, one list of it and two properties of a room: the list the
  open room (`openRoom`), which the host listens to, to mark the room read in its backend,
  `showMeOnline`, which it sends to its backend, and `layout`, which it stores; the view a room's
  `saveMode` and `saveFolder`, and the model's `getRecentEmojis()`, which the host stores per
  device and sets again at the start. The components store nothing and never copy a
  model object: they show the host's objects and hand the same objects back to the handlers. They
  follow every change of the model at once and hold on to it only weakly, so the model never keeps a
  component the host let go.
- **A room's files.** `ChatRoom.files` is complete and independent of the loaded messages: the host
  fills it from its backend, adds the file of a new message and takes out the file of a deleted one.
  A file that also belongs to a loaded message is the same `ChatFile` object in both places, so its
  transfer and `savedTo` show alike in the conversation and in the tab *Files*.
- **The chat list.** `ChatList` shows the rooms as rows of a navigation tree: the avatar (for a
  direct conversation the other person's initials in the person's colour with a presence dot, filled
  while they are online; for a group the group symbol; for the personal conversation the reader's
  initials), the title, and the unread count as a badge while there is one. A title too long for a
  narrow side bar stays on one line, cut with an ellipsis, the row's tooltip showing the whole
  title, and the badge keeps its count. A screen reader names a row by its whole title, the sign of
  important messages, the room's mark, the presence and the count (*Anna, Important messages,
  Online, 3 unread*), each while the row shows it. A press on a row, or a key that moves the
  selection, opens its room: the list sets the model's open room, which the `ChatView` of the same
  model shows. When the host opens a room, its row is selected and the folders above it unfold.
- **Folders.** The reader orders the rooms into folders of their own, folders in folders at any
  depth: by the folder button among the header buttons, by dragging a row before another row, into a
  folder or below the last row, and by the rows' context menus (*Move to folder*, *New folder...*,
  *Remove from folder*; for a folder *Move folder to*, *Rename...*, *Delete* and new folders inside
  it or at the top level). On every level the conversations come first, then the folders; a folder's
  row shows the unread sum of what lies in it. Deleting a folder hands its content to the folder it
  lay in, so no room is lost. The model's `ChatLayout`, an immutable value of rooms by id and named
  folders, holds it all: the host sets the stored layout (`ChatLayout.EMPTY` the first time), and
  the list writes a new one on every change the reader makes, once per change (*Expand all* too),
  for the host to store; a folder that unfolds because the host opened a room in it is no such
  change. A room the
  layout does not name shows at the top level; an id no room of the model has stays in the layout
  untouched. A host that keeps a kind of rooms together, such as every direct conversation in a
  folder *Users*, calls `layout.withUnplacedRoomsIn("Users", ids)` (from 1.1.0-RC3) when it has read
  the layout and when its rooms change: the rooms the layout does not name go into the top-level
  folder of that name, after the rooms already in it, a missing folder made unfolded, and the rooms
  the reader placed stay where they are; a layout that names every id comes back as the same
  object, so the host stores only a changed one.
- **Search and the reader.** The search field above the rows narrows them by the rooms' titles and
  the folders' names, by karthu-fx's search rule, and marks the matches; Ctrl+F in the rows puts the
  focus into it, and Arrow down and Enter there open the first room found. At the bottom sit the
  reader's avatar with their presence dot, their name and the switch *Show me online*, bound to the
  model's `showMeOnline` both ways and disabled while the connection is not there or the reader is
  not known, and under it the switch *All sounds off*, bound to the model's `soundsOff` both ways,
  while the model has sounds. An application that offers that switch in its settings instead hides
  the row with `setSoundsSwitchVisible(false)` (from 1.1.0-RC3) and binds its own switch to the
  model's `soundsOff`.
- **The notification sound of an arriving message** (from 1.1.0-RC3). A chat plays its notification
  sound when a room's `unreadCount` rises, whether a `ChatView` is in a window or not, so that a
  reader in another tab hears it; a room the reader is looking at, whose count the host keeps at 0,
  stays silent by itself. It plays the room's own `notificationSound` at its `volume`, which the
  reader chooses in the room's settings behind the gear, hearing the sound chosen and each change of
  the volume once the slider or the key is let go, and the host stores per device as it stores the
  way of saving files, or with the first of the model's sounds while the reader has chosen none,
  which *OK* in the settings keeps so while the reader leaves the dropdown untouched;
  `ChatSound.NONE` keeps one room silent. The model's `sounds`, empty by default, are the switch of
  the whole feature: an application fills them with `ChatSound.standard(ChatTexts)`, the library's
  eight, with sounds of its own, or with neither, and while they are empty nothing plays, the
  settings offer no sound and the list shows no switch. The library's eight are *Ping*, *Bell*,
  *Knock* and *Drop*, each followed by its long version, *Ping (long)* and so on, which plays the
  short sound twice in a row, three times a second apart, for about two and a half seconds, for a
  reader who would miss one short sound. A room brings whatever it has unread into the model in
  silence, and a model that is not connected, the switch *All sounds off* and two seconds after a
  sound keep it silent too, so a burst of messages plays once.
  `ChatSoundPlayer.standard()` plays through `javafx.media`, WAV files in PCM and MP3 files among
  others, MP3 on Linux only where the system has FFmpeg's libavcodec, and a file the system cannot
  decode stays silent, which JavaFX does not report. The library requires the module statically: an application that leaves the module out hears nothing and needs
  nothing of it, and one that has a sound system of its own puts its own player into the model.
  The standard player plays one sound at a time, for at most five seconds: a sound that starts
  stops the one still playing, and a longer file, such as a song a reader chose, stops after five
  seconds. It keeps one clip per sound id, so a sound whose file changed under its id is loaded
  anew and the clip before it let go. While the model rings, the standard player repeats the ring
  tone, each play still at most five seconds, then the pause; a sound that plays meanwhile, such as
  one tried out in the settings, plays in its place, and the repetition goes on after it and the
  pause, and the end of the ringing leaves it playing.
- **In a side bar.** `ChatList` is a `SideBarContent`: its header buttons are the folder button and
  the tree's *Expand all* and *Collapse all*; `focusContent()` puts the focus on the open room's
  row, `focusSearch()` into the search field; it has no menu items. The host puts it in a
  `SideBarTab`, binds the tab's `badge` to the sum of the rooms' unread counts, binds the tab's
  `badgeTextFormat` to `ChatTexts.unreadText`, so that the stripe button's tooltip and a screen
  reader say *Chats, 3 unread*, and hides the side bar's menu button (`menuButtonVisible` false),
  since its menu would hold only *Hide*. `registerCommands(registry, group, idPrefix)` adds the key
  the list handles itself to the application's `CommandRegistry` as a fixed command, which the
  keys dialog shows: *Open context menu* on Shift+F10, in a context of the list's own; and *New
  room*, `<prefix>.new.room`, when `onNewRoom` is set before it.
- **The chat view.** `ChatView` shows the model's open room, or *Choose a conversation* while none
  is open. The header shows the room's avatar, its title and what the room's kind tells: the other
  person and whether they are online, a group's members with a presence dot each, or *Only you*; the
  tabs *Chat* and *Files* sit at a fixed place at its end, beside the settings button. The messages
  are cards in a virtual list, so a room of thousands of messages opens and scrolls as fast as a
  short one. A card shows the author's avatar, the display name (with the id below it in its
  tooltip), the time and the text, rendered as Markdown with its line breaks
  as typed (a single line break breaks the line) and never collapsed, typed smileys and emojis'
  names shown as emojis unless `convertSmileys` and `convertEmojiNames` say otherwise, which the
  search follows; a deleted or unreadable
  message shows a placeholder, one that is not verified the mark *Not verified*, with the host's
  `verificationNote` in its tooltip. A message's `note`, the host's words on it, verified or not,
  such as a hint about its time, shows as a small icon beside its time with the note in its
  tooltip, and on a message that is not verified also in the mark's tooltip, a blank line after
  the verification note; without a note the card shows no icon and looks as before. A link the
  reader clicks goes to `onOpenLink`; the view opens nothing by itself. The view needs the room of
  what it shows and no more: the header, the page of the selected tab and the input, with room
  for a message of one line in the conversation, or only *Choose a conversation*. A window around
  it can become that low; the frame of dragged files takes the place it gets.
- **Where a room opens.** The view reads the room's unread count as it was when the room opened,
  before the host marked it read, less what the host counts besides the messages
  (`unreadBesidesMessages`), such as an invitation or the reader's removal, which the list counts
  and the line leaves out. With unread messages it draws the line *New messages* above the
  first of them, counting back from the newest and passing over the reader's own and deleted
  messages; the files of one send count as one message where their entry stands, as the host
  counts them once, so the line stands above the entry when it is the oldest of them. It opens
  the room with the line at the top, or at the newest message when the unread ones fit below the
  line; without, at the newest message. A message the host replaces at its index
  in the room's `messages` (`set`), as when its author or its file is known only later, keeps the
  line above it. After the reader's own send the view stays at the newest, also when the room's
  messages arrive later. Older messages the host puts in front and new ones after never move the
  message the reader looks at, and while the reader sees the newest message, a new one shows at the
  bottom. Older messages load as the reader scrolls up: within a screen of the oldest loaded
  message, while the room `hasOlder`, the view calls `onLoadOlder` once and shows *Loading older
  messages ...* until the host's stage completes; a failed stage shows *Try again*.
- **When the reader returns.** A window in the background leaves the open room's new messages
  unread. When it comes back, the host calls `ChatModel.readerReturns()` and then marks the room
  read: the model reads the room's unread count anew, as at the opening, and the view moves the
  line *New messages* above that many messages by others. It brings the list to the line only when
  the list showed its newest row, so a reader who scrolled up keeps the place; a return without
  unread messages changes nothing. Without an open room the call does nothing.
- **The input.** Enter sends, Shift+Enter makes a new line. The switch *Text* / *Code* chooses what
  the text is: Markdown as written, or one fenced block in the language chosen beside the switch,
  from `getCodeLanguages()` (every language the Markdown view colours, Java first; the host may
  shorten, reorder or extend the list). `onSend` receives the room and the Markdown and returns a
  stage: while it runs, the input keeps the text, is disabled and says *Sending ...*; when it
  completes, the input clears; when it fails, the text stays and the input says *Not sent:* and the
  message of the stage's exception. The view makes no size check: the host's backend fails the stage
  with the reason. Sending brings the list back to the newest message. Every room keeps its own
  draft: another room opens with what the reader wrote there, and a stage's outcome goes to the
  room the text was sent in. The text's context menu holds JavaFX's entries in the chat's texts
  (`ChatTexts.inputUndoText` to `inputSelectAllText`), its *Paste* pasting as Ctrl+V does (see
  *Files*). The row under the input cuts off none of its texts: in a narrow chat the hint of the
  keys hides first, then the switch shows its icons only, each mode's text in its tooltip; the
  paperclip, the smiley and the send button always stay whole.
- **The emoji picker** (from 1.1.0-RC3). The smiley right of the paperclip (*Emoji*,
  `ChatTexts.emojiText`) opens a list of every emoji the chat draws above it: a search field on top
  (*Search emojis*, `emojiSearchPromptText`) with the caret in it, and a row per emoji with its
  drawing, its names in colons and its smileys in the muted text colour, the first row marked. The
  rows show what typed turns into the emoji: while `convertSmileys` is off a row leaves out its
  smileys, and while `convertEmojiNames` is off it shows the names without colons; a change shows at
  once, also in the open list, which takes the width of its rows as they show. The emojis the reader
  inserted last stand first, the latest on top, at most 8, a thin line under them, then the others
  in the order of [`emojis.md`](emojis.md), each emoji once. They come from the model's
  `getRecentEmojis()`, the emojis' characters, which the picker writes and the application keeps: an
  inserted emoji goes to its front, out of its place further back, and the list keeps at most 8. A
  character the emoji list does not hold stays in it but shows no row, and a change of the list
  shows the next time the picker opens. The list is as wide as its widest row and as tall as 8 rows,
  scrolling beyond, in the theme's look of a combo box's list, and keeps that size while the search
  narrows it. The search keeps the emojis one of whose names or smileys contains the field's trimmed
  text, case ignored, whatever the rows show, in the list's order, the recently used first with the
  line while other hits follow: `sm` finds *smile* and *smiley*, `:-)` the slightly smiling face. A
  name counts with its colons, so `:roc` and `rocket:` find *rocket*, as typed in a message. An
  empty search shows every emoji; after every change of the search the first hit is marked, so Enter
  takes the best hit at once. Without a hit the list says *No emoji found* (`noEmojiFoundText`) and
  Enter does nothing; the list opens again with an empty search. Up and Down move the mark, over the
  line as from one row to the next, and leave the caret in the field; Enter inserts the marked
  emoji, a double click the clicked one; a single click only marks. A screen reader hears the marked
  emoji's name: the search field's accessible help follows the mark. Inserting puts the emoji's own
  character, not its name, into the text in place of the selection or at the caret, the caret behind
  it, as a key would: the room's draft, `onTyping` and the send button follow, the list closes and
  the text has the focus. The text area shows the character as the system's font draws it; the sent
  message shows the drawing. Escape, a click outside the list, the window moving and the window
  losing the focus close it without inserting, and so does a second click on the smiley. The smiley
  is on in *Text* and *Code*, also with a reply open, off in *Secret* and with the rest of the row
  while the input is off. On by default; `setEmojiPicker(false)` leaves the smiley out, without
  taking room in the row. With the view's commands registered, *Insert emoji* on Ctrl+Shift+E opens
  the list from the keyboard and closes an open one; it is disabled while the smiley could not open
  the list (no room open, a notice in the input's place, the tab *Files*, *Secret*, the input off,
  the switch off), the reader changes its key in the window's list of keys, and the smiley's tooltip
  names it, *Emoji (Ctrl+Shift+E)*. Its name is `ChatTexts.insertEmojiCommandText`. Without the
  commands the smiley alone opens the list.
- **Writing a secret.** While the host sets `onSendSecret`, the switch offers a third mode,
  *Secret*; without it the mode is not there, and taking the handler away turns the input back to
  *Text*. In *Secret* the input holds a field for the label, one line, in which a pasted line break
  of any kind, also U+2028 or a form feed, becomes a space, and a masked field of several lines for
  the value: one dot per character, its line breaks kept, a CR LF or a CR as one, the other
  characters as a text area keeps them, alike while the value is shown, the caret and the selection
  of a text area; a character of two UTF-16 units, such as an emoji, shows two dots. The eye beside
  it shows the plain text for editing and hides it again. The value never goes to the clipboard: cut
  and copy do nothing, the field has no context menu, and undo and redo do nothing while it is
  masked. Where *Code* shows the language, the tools row shows the switch *Trim spaces*, off for
  each new secret: on, the value loses the whitespace and line breaks at its start and its end on
  sending; off, it goes as typed. An empty value, after the trim while it is on, sends nothing, also
  with a label. Enter sends from either field, Shift+Enter makes a new line in the value.
  `onSendSecret` receives the room and a `ChatContent.Secret`, the label without the spaces at its
  ends, and returns a stage as `onSend` does: while it runs the input is disabled and says *Sending
  ...*; once it completes the input goes back to *Text* without the secret, its trim switch off;
  when it fails the secret stays and the input says why. Each room keeps its secret's draft, mode,
  label, value and switch, in memory only, and shows it masked again. Nothing of the view logs the
  value, and `ChatContent.Secret.toString()` leaves it and the label out, since a label says what
  the secret is for; the stage's reason, which the input shows, must not hold the value either.
  Nothing attached goes beside a secret: files attached before stay in sight, their strip disabled,
  and go with the next send on *Text* or *Code*; files or an image pasted into the secret's value
  are not attached, and the input says *Files cannot be sent as a secret.*
  (`ChatTexts.filesNotInSecretText`), while a text pastes into it as before. The label, a field of
  one line, pastes plain text only, the paths of copied files too. Nor does a drop or a choice
  attach in *Secret*: dragged files show the frame with that line and are refused, and the
  paperclip, the entries of its menu and *Share a file* open no dialog and call none of the host's
  sources of files (`getFileSources()`); the view shows the tab *Chat*, where the input says why.
  The paperclip and its menu stay as they are.
- **The reader's typing.** While the host sets `onTyping`, the view reports when the reader writes
  in the open room, for the backend to tell the others there: `true` when the reader's own change of
  the text, such as a key or a paste, makes it not blank, in *Text*, *Code* and *Secret* alike (in
  *Secret* its label and value together), and again every 3 seconds while the reader goes on
  writing; `false` when the reader makes the text blank, opens another room or none (for the room
  before), changes nothing for 5 seconds, or switches *Show me online* off. A text of spaces only is
  blank, since it can never become a message. A send ends the typing without `false`, since the
  message ends the others' hint. A draft the view puts back when a room opens counts once the reader
  changes it, the input the view empties after a send not at all, and nor do attached files; nothing
  goes in the personal room or while *Show me online* is off. The times are the library's constants,
  not settings, so that every application on one backend behaves alike; the host passes each call on
  and makes none itself.
- **Lines.** A room's `lines` (`ChatLine`, a time, a text and a note) are what happened in it
  besides the messages, in the host's words, such as *Anna invited Ben*: the view shows each
  between the messages by its time, after those sent at or before it, centred, with its time and
  without an avatar or an author. The line's `note`, such as the reason behind it, is its tooltip;
  a line without a note has none. A line has no context menu, the search finds nothing in it, and
  it is never unread by itself. While the room `hasOlder`, a line older than the oldest loaded
  message waits until the page that holds its time is loaded.
- **The room's notice and mark.** A room's `notice` (`ChatNotice`: the host's text and actions, each
  a `ChatAction` with the host's text, such as *Accept* and *Decline*) takes the input's place while
  the room is open on *Chat*: the reader sends nothing into the room meanwhile, neither a text nor
  files, and the buttons are disabled while the connection is not there. Files or an image pasted
  meanwhile are not attached, and the input says *Nothing can be sent to this room.*
  (`ChatTexts.nothingToThisRoomText`). Null gives the input back with its draft, the files attached
  before among it. A room's `mark`, the host's word for its state such as *Invitation* or *Removed*,
  shows after the title on its row of the list, and a screen reader says it after the title.
- **Members, New room and the rooms' actions in the list.** A room's `memberLines`
  (`ChatMemberLine`: a person, the host's state such as *Creator* or *Invited until 17 Dec*, and the
  actions for the person) and its `roomActions` show in the room's settings dialog, which the
  settings button then opens also without `onSave`. Each action is a `ChatAction`: `Run` calls the
  host at once, `Confirm` asks the host's question first, its confirming button a danger button when
  the host makes it destructive (*Delete room*, *Leave room*), `AskName` asks a name (*Rename*) and
  `AskPersons` persons to choose from those the host gives, at least one (*Invite*); the members
  stand under the heading *Members*, the room's actions in a group of their own under *Room*. Every
  button is disabled while the connection is not there, and the host offers only what the reader
  may do. The actions apply at once: the dialog's *Cancel* leaves only the save setting as it was,
  and without the save setting the dialog has one button, *Close*. It closes when its room is no
  longer the open room or leaves the model's rooms, and once it has nothing left to show. An
  action returns a `CompletionStage`, as `onSend` does: while it runs, the buttons it was chosen
  from wait, every button of the notice or every action button of the settings, so a second click
  never calls the host twice; they come back once it completes, normally or failed. A room's
  `listActions`, such as *Remove from list* for a room that ended for the reader, follow the list's
  own entries in the room's context menu, and wait alike, but not for the connection. The chat list
  offers *New room* while the host sets `onNewRoom`: the last header button, *New room...* at the
  end of every room's context menu and in the menu a right click below the rows opens, and the
  command `<prefix>.new.room`, without a key, registered when `onNewRoom` is set before
  `registerCommands`, open a dialog that asks the name, required, and the persons to invite from
  `getNewRoomPersons()`; *Create* hands both to the host. A folder's menu has no *New room...*,
  since the room would not land in the folder. In these dialogs and the room's settings Enter
  presses the default button also while a person's check box or a save choice has the focus, which
  JavaFX would tick or pick on Windows and Linux; Space ticks and picks. The rooms' order and unread
  counts stay the host's. A text the chat's new types cannot do without (a line's, a notice's, an
  action's) refuses null; one they can do without (a member line's state, an `AskName`'s start, a
  room's mark) takes null or blank for none. The lists of lines, member lines and actions and the
  persons of a new room refuse a null element.
- **Who is typing** (from 1.1.0-RC3). A room's `typing` is the people writing in it right now, in
  the host's order: the host fills it from its backend, on the JavaFX Application Thread, and takes
  a writer out when the backend reports that the writer stopped, and in the same step in which it
  adds the writer's message, so that the message takes the hint's place without a gap. The library
  never writes it. The view shows the open room's list only. In a group and in a direct
  conversation alike a bubble stands at the end of the conversation, between the last message and
  the input, where the reader looks while writing, laid out like an arriving message: the avatars
  of the first three writers in their colours, three dots that pulse while it shows, and *Anna is
  typing*, *Anna and Ben are typing*, *Anna, Ben and Carl are typing* or, from four on, *Several
  people are typing*, where the avatars show who (`typingOneText` to `typingSeveralText`, the
  display names in the list's order). The header stays as it is. The personal conversation shows
  nothing, whatever its list holds, and the reader never
  shows, should the host put the reader in; a person the host put in twice shows once. The input
  does not move: a reader at the end of the conversation keeps the newest message in view, one
  further up the place. The accessible text of the bubble is what it says;
  nothing is announced. The list refuses a null person.
- **Replies** (from 1.1.0-RC3). A message that answers another carries a `ChatReplyTo` in its
  `replyTo`: the original's number and, where the host's server sends it along, the original
  message itself (`new ChatReplyTo(41, null)`, `new ChatReplyTo(original)`, which refuses an
  original of another number). The host sets it when it makes the message, and may set it again,
  such as when its server sends the original afterwards. The view shows a quote at the top of the
  reply's bubble, above the content: a stripe in the original author's avatar colour, the author's
  display name and up to two lines of the original, cut off with an ellipsis, with a hover look. The
  original is the message of the number among the room's loaded messages, else the one in
  `ChatReplyTo`, so that a deletion shows at once and a page of older messages that brings the
  original fills the quote in; a reader at the end of the conversation keeps the newest message
  whole in view meanwhile. The quote shows a text without its Markdown's marks, as the search reads
  it, its lines joined, and its emojis as the card shows them, typed ones included unless
  `convertSmileys` and `convertEmojiNames` are off, an emoji never cut in two; of a text that is
  empty then, such as an image alone, the alternative texts of its images, without one the first
  line of the Markdown; of a code block its first lines as typed; of a secret the lock and its label
  as the card shows it, or *Secret* without one, never its value; of a file its type's icon and its
  name; of a ring the bell and *Ring* (`ringQuoteText`); of a deleted original
  *Message deleted* (`quoteDeletedText`), of an unreadable one the card's placeholder; and without
  any original *Reply to an older message* (`quoteOlderText`), without a name or a stripe colour, or
  *Message not found* (`quoteNotFoundText`) once the room has nothing older. The room's state
  decides which: a room loaded to its start says *Message not found* at once, and a quote turns to
  it when the room's first page arrives, by a jump to the original or by the reader's own scrolling.
  A reply to a reply quotes only its own original. A screen reader hears *Reply to Anna: ...*
  (`quoteAccessibleText`); the search does not count the quote's text.
- **Replying** (from 1.1.0-RC3). The reader replies once the host sets `onReply`, to a message that
  offers it by the rule of reacting (see *Reacting* below): ↩ in the bar beside the bubble, in
  front of the reactions, or *Reply* at the top of the card's context menu and of its text's menu
  (`replyText`) opens a reply in the open room, in place of one open already. A bar above the input
  shows the reply icon, *Reply to Anna* (`replyToText`), the original's first line as its quote
  shows it, emojis included, never a secret's value, and ✕ (*Cancel reply*, `cancelReplyText`),
  and the text area takes the focus; a screen reader hears *Reply to Anna: ...*
  (`quoteAccessibleText`). Escape in the input, or ✕, cancels the reply and keeps the text, and that
  Escape does nothing else. The reply belongs to the room's draft: another room shows its own reply
  or none, and back in the room it is there again. While the stage of a sent text or secret runs, ↩
  and *Reply* do nothing: the draft, with its reply, waits for the stage's outcome. A text, code or
  a secret sent while it is open goes to `onReply` as a `ChatReply` of the room, the content and the
  original, in place of `onSend` or `onSendSecret`, with the same stage: *Sending ...* while it
  runs, the text and the reply bar cleared when it completes, both kept with the reason when it
  fails. The host sends the content with the original's number and lets the reply arrive as the
  reader's message with its `replyTo`. Files attached with the text go to `onSendFiles` after the
  stage, without the reply; files sent alone go at once, and the reply stays open. When the original
  is deleted, or the host takes `onReply` away, the reply goes and the text stays.
- **The jump to the original** (from 1.1.0-RC3). A click on a quote brings the original's card into
  the middle of the list, unless it is wholly in view, and makes its bubble flash for about 1.5
  seconds (`:flash`). The list takes the focus with the original's row as the row the keyboard goes
  on from, but shows it only at the reader's next key in the list. An original that is not loaded,
  while the room has older messages and the view has `onLoadOlder`, makes the view load older pages
  one by one, as the search does, until it is there, and then jump; Escape, the reader's scrolling,
  any key or mouse press in the list, another room or a new jump end the loading, and a page that
  fails ends it with *Could not load older messages* and *Try again* at the top. Without `onLoadOlder`, or
  with nothing older, a click on the quote of an original that is not there does nothing.
- **Reactions** (from 1.1.0-RC3). A `ChatReaction` is a heart, a thumbs-up or a thumbs-down, in this
  order, each with a fixed id (`heart`, `thumbs-up`, `thumbs-down`) that the host sends and stores;
  `ChatReaction.byId` gives null for an id the library does not know, such as a newer client's, and
  `ChatReaction.all()` the three in order. It is a class rather than an enum, so that a list of an
  application's own reactions can come later without breaking a `switch`. A message's `reactions`
  map each person to their one reaction, in the order the host put them in: the host fills it from
  its backend on the JavaFX Application Thread, as it fills the members, a `put` when a person
  reacts or changes their reaction and a `remove` when they take it back; the library never writes
  it. A reaction is no new message and raises no unread count. The view shows them as chips inside
  the bubble, below the content at the start of a line of their own: a chip per reaction at least
  one person gave, heart, thumbs up, thumbs down, with the reaction's icon in its colour (theme
  tokens, a red heart and yellow thumbs, not emoji characters) and the count; the bubble is at least
  as wide as its chips, and the reader's own chip is drawn in the accent colour. A chip's tooltip
  names the reaction and who gave it, *you* first, then the others in the map's order by their
  display names, at most ten names, then *and 3 more* (`heartText` to `thumbsDownText`,
  `reactionTooltipText`, `reactionYouText`, `reactionNamesText`, `reactionMoreText`); a screen
  reader hears *Heart, 2: you and Anna* (`reactionAccessibleText`). The chips are not in the tab
  order. A deleted or unreadable message shows no chips, nor does a group of files or any message
  of the personal conversation, whatever the map holds. A change of the map shows at once, and a
  reader at the end of the conversation keeps the newest message whole in view as a chip comes or
  goes. The map refuses a null person or reaction.
- **Reacting** (from 1.1.0-RC3). The reader reacts once the host sets `onReact`, while a message
  offers it: a single message's card, readable and not deleted, outside the personal conversation,
  while the reader may send into the room (the connection is there and the room has no notice), the
  reader's own messages and others' alike. A click on another's chip gives the reader that reaction,
  in place of their own, a click on the reader's own chip takes it back, and the tooltip says so
  under the names (*Click to add yours*, *Click to take yours back*: `reactionAddText`,
  `reactionTakeBackText`). The card's context menu and the menu of its text start with *Heart*,
  *Thumbs up* and *Thumbs down*, after *Reply* while the view has `onReply`, the reader's current
  one checked, which choosing again takes back, then a separator and the entries of before, so the
  keyboard reacts through the menu key. While the pointer is on the card, or the card has the
  keyboard focus, a bar beside the bubble holds the three reactions as icon buttons out of the tab
  order, after ↩ while the view has `onReply`, named in their tooltips, the reader's current one
  marked, and a click on one reacts as on a chip. It stands towards the middle of the
  list, beyond the trash of the reader's own message, so that the trash stays next to the bubble;
  where there is no room beside the bubble, above its corner on the middle side, clear of the name
  and time above the bubble, or at its bottom corner at the list's upper edge and where a narrow
  view leaves no room beside the name and time. It covers the rows around it rather than moving
  them. The view hands `onReact` the new reaction, or null, and writes no map: the host writes it at
  once, under the reader, tells its backend, and undoes it if the backend refuses. Without the
  handler, or while the message does not offer it, the chips stay, a click on them does nothing, and
  the menus and the bar hold no reactions; a bar with nothing to hold does not show.
- **Important messages** (from 1.1.0-RC3). The author of a message marks it as important and sees who
  read it. A message's `importance`, null for one that is not important, is a `ChatImportance` of two
  lists: the people asked to read the message, without its author, and of these the people who read
  it; somebody who read it and was not asked is refused, and a person named twice, known by the id.
  The host sets it from its backend, a new one for every change, and the library never writes it. A
  mark is silent: it raises no unread count. Everybody in the room sees it as a sign at the bottom of
  the bubble, below the chips of the reactions: an exclamation sign and *Important · Read by 2 of 4*
  (`importantReadByText`), before anybody read it *Important · Read by 0 of 4*; with one person asked
  *Important* (`importantText`), then *Important · Read* (`importantReadText`); and with nobody left
  to ask *Important* alone. Its tooltip lists *Read by* and *Not yet* with the names, the reader
  first as *You* (`importantReadByNamesText`, `importantNotYetNamesText`, `importantYouText`), and a
  screen reader hears the sign's text and the names, at the sign and at the message's row, so that no
  mouse is needed. A group of files shows one sign below its tiles, for the first of its messages
  not deleted that holds an importance. A deleted or unreadable message, a ring and the personal
  conversation show none, whatever the message holds.
- **Marking a message as important** (from 1.1.0-RC3). The reader marks their own messages once the
  host sets `onMarkImportant`, by the rule of reacting: *Mark as important* (`markImportantText`) is
  the last button of the bar beside the bubble, and an entry of the card's context menu and of its
  text's menu after *Reply* and the reactions. On an important message it reads *Remove important
  mark* (`removeImportantMarkText`). A group of files offers both in its context menu, and in that
  of each of its tiles for the whole group, and hands on its first message that is not deleted,
  which stands for the group. The view hands `onMarkImportant` the message and whether it is to be
  important, asks nothing and changes nothing: the host tells its backend and sets the importance.
- **The bar of the important messages** (from 1.1.0-RC3). While the open room holds an important
  message the reader was asked to read and did not, a bar in the accent of the theme stands between
  the messages and the input, above the reply bar; also where a room's notice takes the input's
  place, and not on the tab *Files*. It is one row for one message, the oldest by its place in the
  conversation: the exclamation sign, the author, the time, the message's beginning on one line, *1
  of 3* (`importantCountText`) while more wait, and *Mark as read* (`markImportantReadText`). A file
  shows its name, a group what its card says, *3 files* or *2 of 3 files* while fewer are there, a
  secret its label or *Secret*, never its value, and a text what its quote shows. A group stands
  where its card does, at its earliest message. In a narrow view the beginning gives way first, down
  to nothing, then the author to a few letters, then the button; the time and the count stay whole.
  A click on the message, or Enter or Space on it, jumps to it as a click on a quote does. *Mark as
  read* jumps too and hands the message to `onImportantRead`, once for a double click: a press
  counts once the bar has shown its message for half a second, and for the same message again half a
  second after the last, so no press reads a message that took the place a moment ago. Without the
  handler the button is gone. While the reader may not send, the button is disabled and the jump
  still works. The bar changes only when the host gives the message as read, a new importance with
  the reader in `readBy`, and then shows the next one. Both parts are in the tab order, and a screen
  reader hears *Important message from Anna at 09:02: ...* (`importantBarAccessibleText`) with the
  message's first line, and at the button *Mark as read, Anna*. The view
  derives all of it from the room's loaded messages and knows no others, so a host whose backend
  knows of an important message further back loads the pages up to it.
- **Important messages in the list** (from 1.1.0-RC3). A conversation's row in the `ChatList` shows
  the exclamation sign beside its title while the room holds a message the reader has to read, and a
  folded folder while one of its conversations does, at any depth. Its tooltip and a screen reader
  say *Important messages* (`importantMessagesText`), as in *Family, Important messages, 2 unread*;
  without that text the sign shows alone.
  The unread number is apart from it and stays as the host sets it. The list derives the sign from
  the rooms' loaded messages, so the host sets nothing.
- **Ringing** (from 1.1.0-RC3). The reader rings a conversation to call its people to it. While the
  host sets `onRing`, the header of every open room, direct, group or personal, holds a bell before
  the gear, out of the tab order like the gear, read as *Ring* (`ringText`). It is enabled while the
  reader may send into the room, and a click, or the command *Ring* (`<prefix>.ring`, without a key,
  enabled as the bell is), hands the room to `onRing`, a `Function<ChatRoom, CompletionStage<?>>`.
  The bell waits while the stage runs; a stage that fails leaves it as it was. While the room's
  `outgoingRing`, which the host sets, holds the reader's ring that runs there, the bell shows a
  crossed bell, reads *End ring* (`endRingText`) and hands the room to `onEndRing`. Once the host
  sets it back to null, the bell of a room the reader rang in the view stays disabled for 30 seconds
  by the model's clock; a ring from another device of the reader holds no bell. The view takes an
  `outgoingRing` set within 30 seconds after the stage succeeded for the ring of its bell, and one
  set later for a ring from another device.
- **A ring in the history** (from 1.1.0-RC3). The host puts a ring into the room's messages as a
  `ChatMessage` whose content is a `ChatContent.Ring`: it takes a number, sorts by it and counts as
  unread as the host counts it. The view shows it as a narrow line in the middle, as a line of the
  history looks: a bell, *Anna rang* or *You rang* (`ringLineText`, `ringLineYouText`), its time,
  and the answers of its message's `ringAnswers`, a person's `ChatRingAnswer` (`COMING`, `NOT_NOW`
  or `STOPPED`, each with a fixed id for the backend and `byId` to turn it back), each after a dot,
  in the map's order: *· Ben is coming · Carl: not now*, the reader's own as *You are coming* and
  *You: not now* (the `ringAnswer...Text`s). `STOPPED`, the silent answer of the caller's other
  device, shows nothing. A screen reader hears *Anna rang at 14:03, Ben is coming*
  (`ringLineAccessibleText`). Its context menu offers *Delete* alone while the reader may delete the
  ring, and none otherwise: no reply, no reaction, no copy. The search passes over it, and a deleted
  ring shows as a deleted message.
- **Being rung** (from 1.1.0-RC3). What rings for the reader now is the model's `ringings`, which
  the host fills in the order the ringings began: a `ChatRinging` of the room, the ring's message,
  its caller, its kind, `INCOMING` when someone rings the reader or `OWN` when the reader rang from
  another device, where it comes from, that device's name, and `missed`, which the host sets once
  the time it gives a ring is up. A `ChatRingBar` made for the view, which the host places above its
  whole window, is hidden and takes no room while the list is empty, and shows a row per ringing,
  one under the other, with the caller's avatar: *Anna is ringing*, in a group *Anna is ringing in
  Family* (`ringBarText`, `ringBarGroupText`), with *Go to chat* and *Not now*; *You are ringing
  from PC* (`ringBarOwnText`, `ringBarOwnUnnamedText` without a device's name) with *Stop* alone; a
  missed one as *Missed: Anna rang at 14:03* (`ringBarMissedText`) with *Go to chat* and a close
  button. A running ringing shows a stripe in the accent colour and its text in the link colour, a
  missed one both in the secondary text colour, and a screen reader hears each button with its row,
  *Not now, Anna is ringing* (`ringBarAccessibleText`). Every answer goes to `onRingAnswer`, a
  `BiConsumer<ChatRinging, ChatRingAnswer>`: *Go to chat* opens the room in the view and hands on
  `COMING`, *Not now* `NOT_NOW`, *Stop* `STOPPED`. Opening a room in any other way, in the list or
  by the host, answers `COMING` for each incoming ringing of it and `STOPPED` for each own one, as
  the reader comes to it; a ringing of the room that was open when it came stays until the reader
  answers it or opens the room again. For a missed ringing, *Go to chat*, opening its room and the
  close button hand on null, which drops it. The view changes no list: the host takes a ringing out
  once it is answered, dropped, ended or deleted. The bar's own `onGoToChat`, a
  `Consumer<ChatRinging>`, null by default, hears each *Go to chat* of a running or a missed row
  after the room opened and the answer went, also when the room was open already, and nothing of
  *Not now*, *Stop*, the close button or a room opened another way: a host whose chat is one page
  of its window among others, settings for example, brings it to the front there.
- **The ring tone** (from 1.1.0-RC3). While a ringing that is not missed is in `ringings`, the model
  is connected and `ringMuted` is off, the model has its sound player repeat `ringSound` at
  `ringVolume`, with a pause of 1.5 seconds after each play: one repetition for all ringings, which
  stops when none is left, the last turns missed, ringing is muted or the connection goes, and takes
  a new tone or player at once and a new volume from the next play, so that a slider moved while it
  rings does not start the tone again and again. The tone is the shipped *Ring* unless the host sets
  another (`ChatSound.ring(ChatTexts)`, named by `ringSoundText`), a classic telephone's two short
  rattling bursts in about a second, which is none of the standard sounds; `ChatSound.NONE` rings
  nothing. While it rings no notification sound plays, and a rise of a room's unread count plays
  none while the room's newest message by others is a ring added since the count last rose, so a
  ring is never also a notification: the host adds a ring's message before it raises the count for
  it, and an older ring keeps no later rise quiet. Neither *All sounds off* nor a room's *No sound*
  touches ringing, and it needs no sounds in `sounds`. `ringMuted`, the reader's switch for ringing
  alone, stops the tone at once and leaves the bar and the notification sounds as they are; the host
  stores it, the tone and the volume per device. `ChatSoundPlayer` repeats through two methods with
  defaults, `repeat(sound, volume, pause)` and `stopRepeating()`: a player of the host's own that
  overrides neither rings once. A `repeat` of the sound that repeats keeps the repetition and takes
  the new volume from the next play, and `stopRepeating` stops the repetition's own play, never a
  sound played meanwhile.
- **The connection.** While the model's `connection` is not `CONNECTED` (reconnecting with the next
  try, not connected, waiting for the admin's confirmation, or stopped), a notice above the input
  says so with the reason, and the input is disabled, keeping what the reader typed. Sending files
  and *Try again* are off meanwhile; *Cancel* and the close button of an upload stay.
- **Files.** A message's file shows as a card in its bubble: the icon of its type, its name, its
  size and type. The reader attaches files with the paperclip beside the input, by dropping them
  onto the conversation, which shows a frame that says what a drop does, with *Share a file* in
  the tab *Files*, or by pasting them into the input's text: Ctrl+V (Cmd+V on the Mac),
  Shift+Insert and the *Paste* of the text's context menu attach the files a file manager copied,
  or an image such as a screenshot, and paste a text as before. Files win over the paths a file
  manager adds as text, and text over the picture an office program adds to it; Ctrl+Shift+V
  pastes what Ctrl+V passed over. Without `onSendFiles` a paste takes only text. Folders are left
  out every way, a paste names them under the input. A pasted image becomes a PNG file in a temp
  folder of the view, *Image 2026-12-21 15.36.38.png* (`ChatTexts.pastedImageText`), attached once
  written, or, when it cannot be written, as into a full temp folder, or JavaFX could not decode it,
  not attached, the input saying *The image could not be pasted.*
  (`ChatTexts.imageNotPastedText`); taken back before sending it is deleted, sent it stays until the program ends, and the
  host reads its path as any other. The files wait in a strip inside the input, above the text,
  *3 files to send*, as part of the room's draft: a tile per file with an × that takes it back, an
  image's thumbnail in place of its icon, and above `groupTileLimit` *Show all 22 files*, as a
  group's entry. *Remove all* and Escape in the text take every file back, Delete or Backspace the
  file whose tile has the focus; the tiles are in the tab order. Enter or the paper plane sends
  the text first, then hands the room and every attached file to `onSendFiles` in one call; with
  a blank text the files go at once. A host with further sources of files, such as the files its
  backend keeps already, adds a `ChatFileSource` for each to `getFileSources()`, its text and a
  handler that gets the open room: the paperclip then opens a menu above it, *From this
  computer...* first, which attaches as before, then the sources' entries in the host's order.
  The host opens its own dialog there and sends what the reader chose itself. Without sources the
  paperclip chooses at once, as before; the menu is off whenever the paperclip is, and a drop and
  *Share a file* stay with the computer's files. The host sends each file as a message of its own
  and puts it into the room's `uploads` meanwhile, which show as the reader's own cards in rows of
  the list among the messages at the time the reader sent them (the file's `sharedAt`),
  scrolling with them, with the state of the transfer: the place in the host's queue, the
  progress with the speed and the time left, the next try while it waits for the connection, or
  why it was not sent, with *Cancel*, *Try again* and a close button. Sending files brings the
  list back to its newest row, where the new cards stand; what is written afterwards goes below
  them. A sent file whose message carries the upload's `ChatFile` object keeps the upload's place
  while the view shows the room. The view formats the sizes, speeds and times itself.
- **Arriving files.** A file another device uploads into the room, before its message exists, is a
  `ChatArrivingFile` in the room's `arrivingFiles`: the host puts it in when its backend announces
  the upload, sets `bytesArrived` as the bytes come in, and takes it out when the upload ended,
  whether its message arrived or the upload was dropped. The view shows each as a card on its
  sender's side, among the messages at the time the upload was announced: the sender's avatar and
  name, that time, *Sends a file of 3 MB*, and a bar with *1.2 MB of 3 MB arrived*. The card has no
  action: the reader neither cancels nor saves a file before its message is there. It has no name
  and no type, since a sender's device tells them only with the message.
- **Files of one send.** Files the reader attaches and sends together, dropped, pasted or chosen,
  still travel as a message each, but the host gives their `ChatFile`s one `ChatFileGroup`, an id
  and the number of files, and carries it with each file's message, so that every member's view
  folds them into one entry on the sender's side, where the first of them stands; it keeps that
  place as the files join it. Its header says *Sending 22 files* with the files sent (*3/22*), *22
  files sent* on every device of the sender, or *3 of 22 files* for the others, over a bar of all
  files; a tile per file shows its type's icon, its name shortened in the middle with the full name
  in its tooltip, a small bar while it moves and a mark for done, failed or cancelled. Above the
  view's `groupTileLimit`, 6 unless set, the entry shows its summary instead, for the sender with
  the line of the file that goes now, and *Show all 22 files*, which unfolds the tiles in an area of
  at most three rows that scrolls. A tile offers what a file's card offers, and *Try again* also for
  a cancelled upload; the header *Cancel all*, *Retry the files not sent* and *Save all...*, which
  asks for a folder once; the entry's context menu these, *Mark as important* for the whole group,
  which a tile's menu offers too, and *Delete all*, which asks once, as does the trash beside the
  sender's entry; a tile of the sender's sent file has a trash of its own on its top left corner,
  which deletes as a message's trash does. Each but the mark, which the view hands on once, calls
  the view's handler of a single file once per file, so the host adds no handler. The host
  counts a send as one unread message, the search marks a file's tile, and the tab *Files* keeps one
  row per file. Files without a group show one by one, as before.
- **Saving.** With `onSave` set, every message's file offers *Save* while nothing moves. The room's
  `saveMode` says how: `ASK` asks with the platform's save dialog, which starts in the room's
  `saveFolder` or the reader's *Downloads* folder, and makes the chosen folder the room's; `FOLDER`
  saves at once into the room's folder, under the file's name made free with " (2)" and onward,
  every character no file name may hold made an underscore. The view hands the file and the path to
  `onSave`; the host saves it, sets the file's transfer while it moves and `savedTo` once it is
  saved. A save that is `Done` offers *Open* and *Show in folder*, and with `savedTo` the card says
  *Saved to* and the folder. The
  settings button at the header's end, shown while the view has `onSave` or the room has member
  lines or room actions, opens the room's settings, which hold the setting *Save files* while the
  view has `onSave`: *Ask each time*, or *Into this folder* with a folder field. Its *OK* writes the
  room's `saveMode` and `saveFolder`, its *Cancel* leaves them as they were.
- **Secrets.** A message whose content is a `ChatContent.Secret`, such as a password or a token,
  shows its label as plain text on one line, selectable as a text is, then *Show* with the eye and a
  copy button, and under them exactly eight stars, whatever the value's length and lines. *Show*
  puts the value in the stars' place, in a monospaced box that keeps its line breaks and
  indentation, scrolls beyond about 15 lines and cannot be selected, and says *Hide*. The buttons
  keep their place on screen through a reveal, a hide and the copy button's countdown, also in the
  reader's own card on the right, so that a second click lands on the button the first did. The value hides again after the
  view's `secretShowTime` (10 seconds unless set), at a second click and when another room opens;
  the times run on the view's clock, on the JavaFX Application Thread. A screen reader hears the
  label and that the secret is hidden (*Secret WLAN Zuhause, hidden*), never the value. The search
  finds a secret by its label, never by its value, and the context menu offers *Copy secret* in
  place of *Copy text*. The view takes any `secretShowTime` and `secretClipboardTime` above zero and
  refuses the others; the host bounds them, such as by settings of its own. The reader's own secret
  looks the same, and deleting goes as for any message.
- **The clipboard of secrets.** The copy button and *Copy secret* put the value on the clipboard as
  plain text, beside the marks password managers set to keep it out of the clipboard histories: for
  Windows `ExcludeClipboardContentFromMonitorProcessing`, `CanIncludeInClipboardHistory` and
  `CanUploadToCloudClipboard` (four zero bytes each), which keep it out of the history of Win+V and
  the cloud clipboard; for KDE `x-kde-passwordManagerHint` with `secret`, which keeps it out of
  Klipper's history. macOS gets no mark: JavaFX cannot write the marks its clipboard managers read,
  so they may keep a copy of the value. Until the clipboard is cleared, the copy button shows a
  check mark and counts down (*Cleared in 25 s*). After the view's `secretClipboardTime` (30 seconds
  unless set), and when the window the value was copied in is hidden, also after the view left it
  for another page in its place, the view clears the clipboard, only while it still holds the value:
  what the reader copied meanwhile stays. A second copy starts the time anew. Nothing else of the
  chat puts the value on the clipboard. A clearing the view does not live to do, when the
  application ends otherwise than by closing the window, leaves the value there.
- **Concealing the secrets at once.** `concealSecrets()` (from 1.1.0-RC3) is for an application
  whose window locks or otherwise leaves the reader's sight: every revealed value hides behind its
  stars, as after its show time; the value of a secret being written masks again if its eye showed
  it, its label and value staying in the input; and the clipboard is cleared if it still holds a
  secret the view copied, as at the end of the clipboard time, the copy button's countdown ending
  with it, while what the reader copied since stays. Nothing else changes, the drafts and the open
  room stay, and a call with nothing revealed or copied does nothing.
- **Deleting and copying.** Every card has a context menu with *Copy text*, which copies the
  message's Markdown, but for a secret, after *Reply*, the reactions and *Mark as important* while
  the message offers them. With `onDelete` set, the reader's own messages that are not deleted offer
  *Delete* there and a trash beside the bubble; both ask *Delete this message for everyone?*, with
  *Cancel* the default so that Enter never deletes, and hand the message to
  `onDelete` once the reader confirms. Shift and a click on the trash hands it to `onDelete` at
  once, without the question, for a reader who clears several messages; the trash's tooltip says
  so in its second line (`ChatTexts.deleteAtOnceHintText`), and the context menu's *Delete* always
  asks. The host deletes it in its backend and sets its `deletedAt`, which turns the card into its
  placeholder.
- **Search and the tabs.** `registerCommands(registry, group, idPrefix)` adds the view's commands to
  the application's `CommandRegistry`, in a context of the view's own: *Search in conversation* on
  Ctrl+F, *Show Chat tab* on Ctrl+Shift+1, *Show Files tab* on Ctrl+Shift+2 and *Insert emoji*
  (`<prefix>.emoji`) on Ctrl+Shift+E, which opens the emoji picker (see the input). The keys the
  view handles itself follow as fixed commands, which the keys dialog shows: *Send* on Enter, *New
  line* on Shift+Enter, *Remove all* on Escape, *Remove* on Delete and *Paste the other content* on
  Ctrl+Shift+V in a context of the input, *Open context menu* on Shift+F10, and *Older match*,
  *Newer match* and *Close the search* on Enter, Shift+Enter and Escape in a context of the
  search's bar. Ctrl+F opens a search above the messages that finds the loaded messages' texts as
  their cards show them, a secret's label but never its value, and their files' names, as a Markdown
  view's search does: the search as one piece, case and accents ignored. The hits come newest first,
  with a counter (*3 of 12*): Enter goes to the next older hit, Shift+Enter to the next newer one.
  A hit in the name of a file of a group brings the group's entry into view with the file's tile
  marked, and unfolds a folded entry, which stays unfolded afterwards. At the oldest loaded hit,
  or without a hit, while the room `hasOlder`, *Search older messages* loads older pages through
  `onLoadOlder` until one brings a hit. Escape closes the search, and so
  does another room. On the tab *Files* Ctrl+F puts the focus into the files' search field. Without
  a registry the view has no keys of its own.
- **The tab Files.** The tabs *Chat* and *Files* in the header switch between the conversation with
  the input and a table of the room's `files`: the name with the type's icon, on one line that ends
  in an ellipsis where the column is narrower, who shared it, when, the size, and the state or
  *Save*, as the file's card in the conversation shows it and through the same handlers, so a file
  saved in one place shows as saved in the other. In both places the actions
  are icons (`ChatFileAction`): *Save* `download`, *Open* `box-arrow-up-right`, *Show in folder*
  `folder2-open`, *Cancel* `x` and *Try again* `arrow-clockwise`, their texts as tooltips and
  accessible texts, and *Share a file* above the table is one too, `upload`. The columns fit their headers and
  the room's files afresh with every room as the tab shows (`ColumnFit`), and again when a file's
  state grows, as while it is saved, until the reader drags a column; each can be dragged, and the
  table fills its width. The table sorts by every column, newest first at the start, and its search
  field narrows it by the files' names. While the model knows the reader's `storageUsed` and
  `storageLimit`, a line under the table says *9.8 GB of 50 GB used*. Every room opens on *Chat*;
  the input keeps its text while *Files* hides it.
- **Handlers.** A handler not set leaves its action off: its button does not show, or is disabled.
  The stages of `onSend`, `onSendSecret`, `onReply` and `onLoadOlder` may complete on any thread; the view
  takes their outcome onto the JavaFX Application Thread, and a handler that throws or returns no
  stage counts as failed.

  | Handler | Type | Called when |
  |---|---|---|
  | `onSend` | `BiFunction<ChatRoom, String, CompletionStage<?>>` | the reader sends a text, given the open room and the Markdown |
  | `onSendSecret` | `BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>>` | the reader sends a secret, given the open room and the secret; while it is set the input offers *Secret* |
  | `onLoadOlder` | `Function<ChatRoom, CompletionStage<?>>` | the reader comes within a screen of the oldest loaded message while the room `hasOlder`, also when the loaded messages fill less than a screen, *Try again* after a failure and the search through older messages; not again while its stage runs |
  | `onSendFiles` | `BiConsumer<ChatRoom, List<Path>>` | the reader sends the files attached by the paperclip, its entry *From this computer...*, a drop, *Share a file* or a paste, a pasted image as a PNG file in the view's temp folder, after the text, in one call |
  | `onSave` | `BiConsumer<ChatFile, Path>` | *Save* on a file, given the path the reader chose or the free name in the room's folder |
  | `onCancel` | `Consumer<ChatFile>` | *Cancel* on a file whose transfer waits or moves |
  | `onRetry` | `Consumer<ChatFile>` | *Try again* after a failed upload or save |
  | `onDismiss` | `Consumer<ChatFile>` | the close button of an upload that was not sent; the host takes it out of `uploads` |
  | `onOpenFile` | `Consumer<ChatFile>` | *Open* on a saved file; as a rule `SystemFiles.open` |
  | `onShowInFolder` | `Consumer<ChatFile>` | *Show in folder* on a saved file; as a rule `SystemFiles.showInFolder` |
  | `onDelete` | `Consumer<ChatMessage>` | the reader confirmed the deletion of their own message, or deleted it by Shift and a click on the trash |
  | `onOpenLink` | `Consumer<String>` | the reader clicks a link in a message, given the address as written |
  | `onTyping` | `BiConsumer<ChatRoom, Boolean>` | the reader starts writing in the open room (`true`), every 3 seconds while writing on (`true`), and stops (`false`), given the room; not for a send, in the personal room or while *Show me online* is off |
  | `onReact` | `BiConsumer<ChatMessage, ChatReaction>` | the reader gives, changes or takes back their reaction by a chip, the bar beside the bubble or the context menu, given the message and the new reaction, null when taken back; the host writes the map |
  | `onReply` | `Function<ChatReply, CompletionStage<?>>` | the reader sends a text or a secret while a reply is open, in place of `onSend` or `onSendSecret`, given the room, the content and the original; while it is set the bar beside the bubble offers ↩ and the context menus *Reply* |
  | `onMarkImportant` | `BiConsumer<ChatMessage, Boolean>` | the reader marks their own message as important (`true`) or takes the mark off (`false`), by the bar beside the bubble or the context menu, given the message, of a group of files its first not deleted; the host sets the `importance` |
  | `onImportantRead` | `Consumer<ChatMessage>` | the reader presses *Mark as read* in the bar of the important messages, given the message, of a group of files the one with the `importance`; while it is set the bar has the button; the host sets a new `importance` with the reader in `readBy` |
  | `onRing` | `Function<ChatRoom, CompletionStage<?>>` | the reader rings the open room by the bell in the header or the command *Ring*; while it is set the bell shows |
  | `onEndRing` | `Consumer<ChatRoom>` | the reader ends their ring that runs in the open room, by the bell while it reads *End ring* |
  | `onRingAnswer` | `BiConsumer<ChatRinging, ChatRingAnswer>` | the reader answers what rings in the `ChatRingBar`, or opens a room in which something rings, given the ringing and `COMING`, `NOT_NOW` or `STOPPED`, null for a missed one the reader drops |

- **Dialogs.** The delete confirmation, the list's dialog for a folder's name and the questions of
  `Confirm` and `AskName` are `CustomDialog`s; the room's settings, the dialog of `AskPersons` and
  the list's *New room* are dialogs in their look. Every one opens with `show()`, so nothing waits
  for the answer, and only while the component lies in a window that is showing. The
  save dialog and the choice of files to attach are the platform's dialogs, modal to the view's
  window, and open only while it shows too, as does the paperclip's menu of further sources.
- **Texts and styling.** Every text the components show is a property of the model's `ChatTexts`
  with an English default, so a host translates the chat in one place
  (`model.getTexts().setChooseConversationText(...)`). A text with a value holds `{0}`, and `{1}`
  where there is a second, which the component fills; it formats the values itself, in the units
  and patterns `ChatTexts` holds (`megabytesText`, `speedText`, `minutesSecondsText`,
  `timeFormatText` and the others), times in the time zone of the reader's computer. The texts of
  the Markdown view in a card (its menu, a code block's copy button, tasks and images) and the
  search fields' *Clear* and counter are there too. Colours come from the theme's tokens, in both schemes; the
  avatars' eight colours and the initials' white are tokens of their own (`-fx-chat-avatar-1-color`
  to `-fx-chat-avatar-8-color`, `-fx-chat-avatar-text-color`), the same in both schemes, so that a
  person keeps their colour. A person's `color`, the colour she chose, fills every circle of hers in
  its place, in both schemes, with near-black initials on a light colour and white ones on a dark
  colour (`-fx-chat-avatar-on-light-text-color`, `-fx-chat-avatar-on-dark-text-color`); null keeps
  the automatic colour. The reactions' icons and the text of a reply's quote and of the reply bar
  have tokens of their own too (`-fx-chat-reaction-heart-color`, `-fx-chat-reaction-thumbs-color`,
  `-fx-chat-quote-text-color`). The style classes (`chat-list`, `chat-view`, `chat-ring-bar` and
  their parts) are listed in [`STYLEGUIDE.md`](../STYLEGUIDE.md) (*Chat list and chat view*).
- **In the showcase.** The *Chat* page in the *Components* group: an example window with the chat
  list in a side bar tab, whose badge sums the unread counts, and the chat view beside it, open on
  *Release 1.1*, a long conversation with code and files whose older messages load as the reader
  scrolls up; Carl's conversation holds a secret with a label and one of several lines without. Anna
  and Dora chose the colours of their circles, a light yellow with black initials and a dark blue
  with white ones; the others keep the automatic colours. A simulated host stands for the
  application and its backend: it sets every handler, `onSendSecret` included, so the input offers
  *Secret* and a sent secret arrives as the reader's, answers after simulated delays, moves files on
  a simulated clock without reading or writing a byte, and logs what an application would do,
  opening a file or a link included, which it does not run. Its paperclip offers a source of files
  of the host's own, *From my files...*, which asks in a dialog of its own and shares a file the
  backend keeps already, without an upload. Switches set the connection's state, who of the others
  is online, the transfers' speed, uploads the backend refuses, transfers that break off, sending
  that fails, how long older messages take and whether they fail, whether the storage use is known,
  and whether the window is in the background, which leaves what others write in the open
  conversation unread until it comes back; buttons send sample files, have others write in the open
  conversation or in another, and have another device send a file into the open conversation, which
  arrives on the simulated clock. A message in the open conversation comes after its writer typed
  for 2 seconds of the simulated clock, in the room's `typing`, which shows the bubble of who is
  typing; the files that come every fourth time instead
  come at once, without typing. A message the reader marks as important is read by the others of its
  conversation one after the other, each 3 seconds after the one before. The button *Anna marks a
  message* marks her newest message as important, and with each further press an older one, in the
  open conversation if she is in it, else in hers, which the reader checks off in the bar above the
  input. The bell rings a conversation, and its first other member answers a few seconds later that
  they are coming. Above the example window lies the ring bar: the button
  *Anna rings* has Anna ring the open conversation if she is in it, else hers, the bar's answers
  reach the log, and after 30 seconds of the simulated clock her ring is missed. While she rings,
  the shipped ring tone repeats, and the switch *Ringing muted* silences it. The view's
  commands are in the window's command registry, which the *Shortcuts* page shares.

## Icons

Ikonli (`ikonli-javafx` + Bootstrap Icons pack) is used throughout.
