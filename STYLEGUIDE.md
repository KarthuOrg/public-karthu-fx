# Nebula Dark and Nebula Light — JavaFX Desktop Style Guide

A compact, IDE-grade theme (Notepad++ / Eclipse density) in two colour schemes: **Nebula Dark**,
with purple/blue-tinted dark surfaces — deliberately NOT flat black/gray — and **Nebula Light**,
with a cool grey chrome, white fields and dark ink. Both share every shape, size and spacing;
only the colours differ. Fully token-driven: the colours live in `dark.css` and `light.css`
(`.root` variables, the same names in both); structure/density live in `base.css`. To restyle,
change tokens — do not hardcode colors in component rules.

---

## 1. Design principles
- **Two schemes, one set of names.** Every colour token means the same in both schemes, so a rule
  written with tokens works in both. An application chooses Light, Dark or System; without a
  choice the scheme is Dark (§5).
- **Tinted, never flat.** In Nebula Dark every neutral carries a slight blue/indigo hue
  (hue ≈ 260–265); Nebula Light's chrome is a cool grey and its editable surfaces white.
  Never use pure `#000`/`#808080` grays, and no field in pure black; pure white is Nebula Light's
  field colour alone.
- **Ultra-compact.** Table/list/tree rows ~20px, controls ~28px, radius 3px, 1px borders.
- **One accent** (indigo `#7b8cff` in Dark, blue `#2F6FD6` in Light) for focus, primary actions
  and checked controls; selections in a quieter blue.
- **Semantic color only for status** (state column, badges, icons).
- **Type:** "Segoe UI Variable", "Segoe UI", system-ui. Base 13px; tables 11.5px.
  LCD (subpixel) smoothing on every text node.
  Monospace (JetBrains Mono / Cascadia Code) optional for data columns.

---

## 2. Color tokens

`dark.css` (Nebula Dark) and `light.css` (Nebula Light) define the same tokens, in the same order
and grouping, and `ThemeManager` loads the stylesheet of the scheme in effect after `base.css`:
one replaces the other, never both. The tables below hold every token: what it colours, its value
in each scheme, the token of the colour design it follows (the design's `-app-*` names; *The
design's tokens* at the end of this section maps every one of them) and the contrast noted for
Nebula Light.

- **Dark** is Nebula Dark's value; the design tokens' dark values are not used.
- **Light** is the light value of the design token in the *Design* column, with one exception:
  the field family, white where the design's `-app-bg-field` is an ivory (`#F3F1E8`). *Proposed*
  marks a value derived by the library rather than taken from the design tokens, following their
  logic (white fields, the grey chrome, deep hues that read on light, darker under the pointer),
  and a value the design tokens give only as a proposal.
- **A value that names a token** refers to it, and JavaFX resolves the reference at the coloured
  node. Where Nebula Light tells apart places that share one colour in Nebula Dark, they take a
  token of their own: in `dark.css` it refers to the colour the places had, or holds its
  computation (a `derive`), so Nebula Dark keeps its colours. A light value that is a `derive`
  follows the token it names; the colour it resolves to stands beside it.
- **Contrast** in Nebula Light, after WCAG, against the background the colour sits on: text
  4.5:1, borders and focus 3:1, disabled text exempt.

### Backgrounds
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-background-color` | the window, the root of every themed scene | `#1b1d30` | `#E4E5E8` | `-app-bg-window` | background |
| `-fx-background-color-selected` | no place in the theme, for an application's own use: a veil in the window colour | `rgba(18, 19, 32, 0.78)` | `rgba(228, 229, 232, 0.78)` *proposed* | — | a veil, the window colour at 78 percent as in dark; no text of its own |
| `-fx-canvas-color` | the area behind cards (so surface cards stand out), the group rows of the shortcuts editor, the settings dialog, the image window's image area, a file's tile in a chat group's card, a reply's quote in a chat bubble, the chat's reply bar above the input | `#1b1d30` | `#DCDDE1` *proposed* | `-app-bg-canvas` | background, the design's canvas and raised grey, darker than the window as dark's canvas is darker than its surface; text on it 11.6:1, `-fx-text-secondary-color` 4.4:1, below 4.5:1 (the chat's quote text takes `-fx-chat-quote-text-color`, 5.07:1) |
| `-fx-surface-color` | panels, tool and menu bars, the menus of the menu bar and context menus, tab headers, dialogs, the status bar, cards | `#24273c` | `#E4E5E8` | `-app-bg-surface` | background; in light the same grey as the window, so the chrome reads as one surface, an open menu with the bar it hangs from |
| `-fx-readonly-bg` | read-only text fields, text areas and form fields | `#1e202f` | `#DCDDE1` *proposed* | — | background, grey as the design's field that cannot be edited (`-app-bg-raised`); text on it 11.6:1, the warning outline 4.4:1, the error outline 3.8:1, the focus outline 3.5:1 |
| `-fx-field-color` | every editable surface: text fields, password fields, combo and choice boxes, date pickers, spinners, text areas, the form fields, the zoom group, dropdown lists (a combo box's and a choice box's), the date picker's and the suggestion popup, list, tree and table bodies and the rows of tables | `-fx-surface-color` | `#FFFFFF` | `-app-bg-field` | background, white (the design's ivory replaced); text on it 15.8:1, `-fx-control-border` against it 1.7:1, below 3:1 |
| `-fx-raised-color` | a raised surface: the Markdown view's content area, the bar beside a chat bubble | `-fx-surface-color` | `#EEEFF2` (lighter than the design's `#DCDDE1`) | `-app-bg-raised` | background; text on it 13.7:1, `-fx-text-secondary-color` 5.1:1, inline code 5.4:1, links 6.0:1 |

### Text
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-text-color` | primary text: labels, menu items, the text of inputs, icons on neutral buttons | `#d6d9e6` | `#1F2230` | `-app-text` | 12.5:1 on window and surface, 10.5:1 on hover |
| `-fx-text-secondary-color` | secondary and muted text: form field labels, captions, helper text, counters, idle icons inside fields | `#8a90a8` | `#5E6475` | `-app-text-muted` | 4.7:1 on window and surface; 3.9:1 on hover, below 4.5:1 |
| `-fx-text-placeholder-color` | prompt texts, *Not assigned* in the shortcuts editor | `-fx-text-secondary-color` | `#5A5F6E` | `-app-text-placeholder` | 6.4:1 on the field surface |
| `-fx-text-disabled-color` | a disabled menu item's text, a disabled link's | `-fx-text-secondary-color` | `#7C8090` | `-app-text-disabled` | 3.1:1 on window and surface, where a menu lies, and 3.9:1 on the field surface, before the dimming of a disabled control (disabled text exempt) |

### Accent
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-accent-color` | focus borders, the toggle switch's focus ring, primary buttons, selected toggle buttons, checked boxes and radios, the slider's fill, the selected tab's underline, the quote bar, the shortcuts editor's modified dot, the frame of a chat bubble that flashes after the jump to it (`:flash`), the chat's bell under the pointer and while `:ringing` and the stroke across it, the stripe of a running ringing in the ring bar | `#7b8cff` | `#2F6FD6` | `-app-focus`; `-app-status-modified` *proposed* | 3.8:1 against window and surface; white text on it 4.8:1 |
| `-fx-accent-hover-color` | the accent fill under the pointer (primary button, selected toggle button, checked box and radio, the slider's thumb), a hyperlink and the shortcuts editor's fix link under the pointer | `#8f9dff` | `derive(-fx-accent-color, -12%)` (`#2962BC`) *proposed* | — | darker under the pointer, as the primary green; white text on it 5.9:1; as text 4.7:1 on window and surface |
| `-fx-accent-pressed-color` | the accent fill pressed (primary button, the slider's thumb) | `#6675ff` | `derive(-fx-accent-color, -23%)` (`#2455A5`) *proposed* | — | white text on it 7.2:1 |
| `-fx-accent-text-color` | text on the accent fill (primary button, selected toggle button, the date picker's selected day) | `#ffffff` | `#FFFFFF` *proposed* | — | white, as on the primary fill; 4.8:1 on `-fx-accent-color` |
| `-fx-accent-tint-color` | an accent tint behind accent text: the form fields' binding chip and bound `{}` icon | `rgba(123, 140, 255, 0.16)` | `#D6E2F8` | `-app-accent-bg` | background |
| `-fx-accent-tint-text-color` | the text and icons on the accent tint: the binding chip's name and x, the bound `{}` icon, the count of the reader's reaction chip in the chat; also the exclamation sign of what is important in the chat, on the accent tint (the reader's bubble, the bar above the input), on `-fx-raised-color` (the others' bubbles) and on `-fx-surface-color` (the list) | `-fx-accent-color` | `#1B4C9E` | `-app-accent-text` | 6.3:1 on the accent tint, 7.1:1 on `-fx-raised-color`, 6.5:1 on `-fx-surface-color`; in dark 3.8:1 on the accent tint over the surface, 4.9:1 on the surface, which is also the raised colour there |
| `-fx-link-color` | the Markdown view's links and images in table cells, hyperlinks, the shortcuts editor's fix, the title of the chat's reply bar, the text of a running ringing in the ring bar | `-fx-accent-color` | `#1F56B3` *proposed* | `-app-link` | 5.5:1 on window and surface, 5.1:1 on the Markdown view's raised content, 6.9:1 on the field surface; a hyperlink under the pointer takes `-fx-accent-hover-color`, 4.7:1 on the window |

### Borders
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-control-border` | every border and divider: fields, buttons, popups, separators, the lines between bars | `#42486e` | `#C2C4CC` | `-app-border`, `-app-border-subtle` | 1.4:1 against window and surface, below 3:1 |
| `-fx-row-divider-color` | the lines between table rows and between a table's columns | `-fx-control-border` | `#DADCE1` | `-app-divider-row` | 1.4:1 against the field surface, 1.2:1 against the odd rows, below 3:1 (a hairline, no boundary) |

### Buttons
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-button-color` | neutral buttons and toggle buttons at rest, column headers, titled pane titles, spinner arrows, the date picker's week numbers, the chosen filter of the shortcuts editor | `#2d334d` | `#DCDDE1` *proposed* | — | background, the raised grey, a step darker than the window as dark's button is a step lighter than its surface; text on it 11.6:1, `-fx-text-secondary-color` 4.4:1, below 4.5:1 |
| `-fx-button-hover-color` | a neutral button under the pointer | `#394160` | `#D0D3DA` | `-app-bg-hover` | background |
| `-fx-button-pressed-color` | a pressed neutral button, a pressed icon button | `#475078` | `#C4C7D0` *proposed* | `-app-bg-pressed` | background; text on it 9.4:1 |

### Selection and hover
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-selection-color` | selected rows and cells of lists, tables, trees and popups, selected text | `#33488a` | `#D3DDF2` | `-app-bg-selected` | background |
| `-fx-selection-hover-color` | a selected table row or cell under the pointer | `#3f57a4` | `#C3D2F0` *proposed* | — | background, a step darker than the selection; text on it 10.4:1, a focused cell's accent outline 3.2:1 |
| `-fx-selection-text-color` | text on the selection | `#eef1fb` | `#1F2230` | `-app-text-strong` | 11.6:1 on selection |
| `-fx-selection-neutral-color` | a neutral selection: the cron input's format selector | `-fx-button-color` | `#D3DDF2` | `-app-bg-selected-neutral` | background; text on it 11.6:1 |
| `-fx-table-row-odd` | the odd rows of tables and tree tables (zebra) | `#2a2d41` | `#F2F3F5` *proposed* | — | background, a neutral light grey, 1.1:1 against the white rows; text on it 14.2:1, `-fx-text-secondary-color` 5.3:1 |
| `-fx-hover-color` | rows, menu items, icon buttons and popup entries under the pointer, a reply's quote in a chat bubble under the pointer; in dark a blue tint, NOT white | `rgba(139, 152, 255, 0.09)` | `#D0D3DA` | `-app-bg-hover` | background |

### Shadows and tooltips
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-shadow-color` | the shadow of menus, popups and the slider's thumb, and of the bar beside a chat bubble | `rgba(0, 0, 0, 0.2)` | `rgba(31, 34, 48, 0.18)` | (popup shadow) | a shadow; offsets and radii as in dark |
| `-fx-shadow-strong-color` | the focused slider thumb's shadow | `rgba(0, 0, 0, 0.3)` | `rgba(31, 34, 48, 0.27)` *proposed* | — | a shadow, one and a half times the other, as in dark |
| `-fx-tooltip-color` | a tooltip's background; JavaFX's own shape, padding, font and the shape of its shadow stay in both schemes | `rgba(30, 30, 30, 0.8)` (JavaFX's) | `#FFFFFF` *proposed* | `-app-bg-field` | background, the white of the fields' popups, not the grey of menus (the design's ivory replaced); 1.3:1 against the window, its shadow sets it apart |
| `-fx-tooltip-text-color` | a tooltip's text | `#ffffff` (JavaFX's) | `#1F2230` *proposed* | `-app-text` | 15.8:1 on the tooltip |
| `-fx-tooltip-base-color` | the colour a tooltip's content derives its text colours from, the tooltip's `-fx-background` | `rgba(30, 30, 30)` (JavaFX's) | `-fx-tooltip-color` *proposed* | `-app-bg-field` | the tooltip's own colour, opaque, as in dark; JavaFX derives dark text on it |
| `-fx-tooltip-shadow-color` | a tooltip's shadow, in JavaFX's shape (a three-pass box, radius 10, 3 pixels down) | `rgba(0, 0, 0, 0.5)` (JavaFX's) | `rgba(31, 34, 48, 0.18)` *proposed* | (popup shadow) | a shadow, the popups' ink at 18 percent |

### Scroll bars, check boxes and toggle switches
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-scrollbar-color` | the scroll bar's thumb | `#4a5078` | `#8F94A1` *proposed* | — | 2.2:1 against the track (2.1:1 in dark) |
| `-fx-scrollbar-hover-color` | the thumb under the pointer | `#6871ae` | `#6F7484` *proposed* | — | 3.4:1 against the track |
| `-fx-scrollbar-track-color` | the scroll bar's track, darker than the surface so the channel reads on surface-coloured content | `#1b1d30` | `#DCDDE1` *proposed* | — | background, the raised grey, darker than the surface as in dark |
| `-fx-checkbox-bg` | the box of check boxes, radio buttons and the Markdown view's task boxes | `#1b1d2d` | `#FFFFFF` *proposed* | — | background, the white of fields |
| `-fx-checkbox-border` | the box's outline | `#575f90` | `#767B8E` *proposed* | — | 4.2:1 against the box, 3.3:1 against window and surface |
| `-fx-checkbox-border-hover` | the outline under the pointer | `#6f78b0` | `#5E6475` *proposed* | — | darker under the pointer; 5.9:1 against the box |
| `-fx-checkbox-mark` | the tick and the radio's dot on the accent | `#ffffff` | `#FFFFFF` *proposed* | — | 4.8:1 on the accent, 5.9:1 on its hover |
| `-fx-switch-track-off` | a toggle switch's track, off | `#42486e` | `#C2C4CC` *proposed* | — | the border grey, as dark pairs it; 1.4:1 against window and surface, below 3:1 (its thumb shows the switch, 4.7:1) |
| `-fx-switch-track-on` | the track, on | `#6675ff` | `#2F6FD6` *proposed* | — | the accent; 3.8:1 against window and surface |
| `-fx-switch-thumb-off` | the thumb, off | `#8a90a8` | `#5E6475` *proposed* | — | the secondary text colour, as dark pairs it; 3.4:1 against its track |
| `-fx-switch-thumb-on` | the thumb, on | `#ffffff` | `#FFFFFF` *proposed* | — | 4.8:1 against its track |

### Semantic status
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-status-normal` | NORMAL — healthy, scheduled; the success button's fill | `#4cd38a` | `#1A7F4B` | `-app-primary` | as text 4.0:1 on window, below 4.5:1; white text on it 5.0:1 |
| `-fx-status-running` | RUNNING — executing now: running text and icons, the running button's fill | `#3fd0a0` | `#0A6E6A` *proposed* | — | a deep teal; as text 4.8:1 on window and surface, 6.1:1 on the field surface; white text on it 6.1:1 |
| `-fx-status-paused` | PAUSED — manually held, also warning: paused and warning text and icons, the warning button's fill, a form field's warning outline and message | `#e0a84c` | `#875A10` *proposed* | — | a deep amber; as text 4.8:1 on window and surface, 6.0:1 on the field surface (also as outline); white text on it 6.0:1 |
| `-fx-status-blocked` | BLOCKED — waiting on a dependency: blocked text and icons | `#c88bff` | `#7A3EC0` *proposed* | — | a deep violet; as text 5.1:1 on window and surface, 6.4:1 on the field surface |
| `-fx-status-error` | ERROR — last run failed: error text and messages, the required marker, destructive menu items, the danger button's fill | `#e56a86` | `#B3261E` | `-app-danger-text` | 5.2:1 on window and surface, 6.5:1 on the field surface; white text on it 6.5:1 |
| `-fx-status-info` | INFO: info icons, the info button's fill | `#5d9bff` | `#1F56B3` *proposed* | — | the design's link blue (`-app-link`); as text 5.5:1 on window and surface, 6.9:1 on the field surface; white text on it 6.9:1 |
| `-fx-status-idle` | IDLE — no schedule: idle text and icons | `#6b7192` | `#5C6280` *proposed* | — | a grey indigo; as text 4.7:1 on window and surface, 6.0:1 on the field surface |
| `-fx-status-button-text-color` | text on the status fills (`.success-button` and its siblings) | `#1b1d2d` | `#FFFFFF` | `-app-on-primary` | 5.0:1 on `-fx-status-normal`, 6.5:1 on `-fx-status-error` |
| `-fx-status-normal-hover` | a success button under the pointer | `derive(-fx-status-normal, 15%)` | `#15703F` | `-app-primary-hover` | white text on it 6.1:1 |
| `-fx-status-normal-pressed` | a pressed success button | `derive(-fx-status-normal, -12%)` | `#116236` *proposed* | `-app-primary-pressed` | white text on it 7.4:1 |
| `-fx-status-running-hover` | the running button under the pointer | `derive(-fx-status-running, 15%)` | `derive(-fx-status-running, -12%)` (`#09615C`) *proposed* | — | darker under the pointer, as the primary green; follows the status colour; white text on it 7.3:1 |
| `-fx-status-running-pressed` | the running button pressed | `derive(-fx-status-running, -12%)` | `derive(-fx-status-running, -23%)` (`#085551`) *proposed* | — | follows the status colour; white text on it 8.7:1 |
| `-fx-status-paused-hover` | the warning button under the pointer | `derive(-fx-status-paused, 15%)` | `derive(-fx-status-paused, -12%)` (`#774F0E`) *proposed* | — | darker under the pointer; white text on it 7.2:1 |
| `-fx-status-paused-pressed` | the warning button pressed | `derive(-fx-status-paused, -12%)` | `derive(-fx-status-paused, -23%)` (`#68450C`) *proposed* | — | white text on it 8.6:1 |
| `-fx-status-error-hover` | a danger button's fill under the pointer | `derive(-fx-status-error, 15%)` | `#9C1F18` *proposed* | `-app-danger-text-hover` | the danger text's colour under the pointer, as the fill; white text on it 8.0:1 |
| `-fx-status-error-pressed` | a pressed danger button's fill | `derive(-fx-status-error, -12%)` | `#8A1D17` *proposed* | — | white text on it 9.3:1 |
| `-fx-status-info-hover` | the info button under the pointer | `derive(-fx-status-info, 15%)` | `derive(-fx-status-info, -12%)` (`#1B4D9E`) *proposed* | — | darker under the pointer; white text on it 8.1:1 |
| `-fx-status-info-pressed` | the info button pressed | `derive(-fx-status-info, -12%)` | `derive(-fx-status-info, -23%)` (`#18448A`) *proposed* | — | white text on it 9.4:1 |

### Danger, error and key caps
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-danger-border` | the danger button's outline | `-fx-control-border` | `#E0B4B0` | `-app-danger-border` | 1.5:1 against window and surface, below 3:1 (the fill bounds the button) |
| `-fx-danger-border-hover` | the danger button's outline under the pointer and pressed | `-fx-control-border` | `#D99A95` | `-app-danger-border-hover` | 1.9:1 against window and surface, below 3:1 (the fill bounds the button) |
| `-fx-danger-text-hover-color` | the icon of a destructive icon button under the pointer (a key-value row's delete, a shortcut's remove) | `-fx-status-error` | `#9C1F18` | `-app-danger-text-hover` | 5.3:1 on hover |
| `-fx-error-border` | the outline of a field with an error, of a key-value key marked missing or duplicate, of a missing binding chip and of a conflicting key cap | `-fx-status-error` | `#C9372C` | `-app-error-border` | 5.2:1 against the field surface |
| `-fx-keycap-border` | the outline of the key caps of the shortcuts editor | `-fx-control-border` | `#B4B7C1` | `-app-keycap-border` | 2.0:1 against the field surface and the key cap, below 3:1 |
| `-fx-keycap-color` | the fill of those key caps | `-fx-button-color` | `#FFFFFF` | `-app-bg-field` | background, white (the design's ivory replaced); text on it 15.8:1 |

### Warning
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-warning-bg` | warning banners and badges | `#362f24` | `#F6E6C1` *proposed* | — | background, a pale amber |
| `-fx-warning-text` | text on the warning background | `#e0a84c` | `#875A10` *proposed* | — | the paused amber, as in dark; 4.9:1 on the warning background |
| `.detail-prod-badge` (a rule of the scheme's stylesheet, not a token) | the production badge's background and text | `#362f24`, `#e0a84c` | `#F6E6C1`, `#875A10` *proposed* | — | the warning colours, as in dark; 4.9:1 |

### Markdown view
| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-code-text-color` | inline code in the Markdown view, and in dark the plain code of its blocks: a soft mint in dark, a deep teal in light, apart from the accent | `#8fd6c8` | `#0F6E5C` *proposed* | `-app-code` | 6.2:1 on the code background, 4.5:1 inline on the raised content |
| `-fx-code-background-color` | the background of code and source blocks, of their copy button, of the image placeholders and error boxes and of the image open button | `#1d1f33` | `#FFFFFF` *proposed* | — | background, the white of fields, lighter than the raised content (1.4:1) so blocks stand apart as in dark, where they are darker |
| `-fx-code-block-text-color` | the plain code of a code block, between its coloured pieces, and a block without colours | `-fx-code-text-color` | `#000000` | — | black, as in Eclipse's light editors (the owner's choice); 21:1 on the code background |
| `-fx-markdown-table-row-odd` | the odd rows of a table in the Markdown view, its `-fx-table-row-odd`: the rows' own colour, no zebra stripes | `-fx-surface-color` | `-fx-field-color` | `-app-bg-field` | background, the white of fields; text on it 15.8:1 |
| `-fx-markdown-search-color` | the highlight of every match of the search but the current one: a muted amber in dark, a pale one in light, apart from the selection's blue | `derive(#e0a84c, -55%)` | `#F3D98A` *proposed* | — | background, a pale amber, apart from the selection's light blue by its hue; text on it 11.4:1 |
| `-fx-markdown-search-text-color` | the characters of those matches, shown on their highlight | `-fx-text-color` | `-fx-text-color` | — | 11.4:1 on the match |
| `-fx-markdown-search-current-color` | the highlight of the search's current match: the amber itself | `#e0a84c` | `#F0A93C` *proposed* | — | background, a full amber, 1.4:1 against the other matches' |
| `-fx-markdown-search-current-text-color` | the characters of the current match, dark on the amber in both schemes | `#1b1d2d` | `#1F2230` *proposed* | — | 7.9:1 on the current match |

### Code colours
The 23 `-fx-code-<category>-color` tokens colour the pieces of a code block coloured by its language
(`CodeCategory`). A base token holds a colour, readable on `-fx-code-background-color` (contrast
5.0:1 or more in dark, 4.6:1 or more in light). In dark a fine token refers to the token it falls
back to, which JavaFX resolves at the coloured node, so a base colour set on one view also changes
that view's fine ones that still refer to it. Light follows the default colours of Eclipse's light
editors (the owner's choice, 2026-11-19): keywords a wine red, strings a blue, comments a green,
fields and constants a deep blue, numbers, types, method names and variables black; some fine
tokens hold a colour of their own there or refer to another category's token. Colours only:
Eclipse's bold keywords are left out.

| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-code-comment-color` | comments (base) | `#8a90a8` | `#3F7F5F` | — | Eclipse's comment green; 4.8:1 on the code background |
| `-fx-code-keyword-color` | keywords of a language (base) | `#c88bff` | `#7F0055` | — | Eclipse's keyword wine red; 10.3:1 on the code background |
| `-fx-code-string-color` | text in quotes (base) | `#e0a84c` | `#2A00FF` | — | Eclipse's string blue; 8.3:1 on the code background |
| `-fx-code-number-color` | numbers (base) | `#ff9e64` | `#000000` | — | black, as Eclipse leaves numbers; 21:1 on the code background |
| `-fx-code-type-color` | type names (base) | `#4cd38a` | `#000000` | — | black, as Eclipse leaves type names; 21:1 on the code background |
| `-fx-code-function-color` | a name followed by `(` (base) | `#5d9bff` | `#000000` | — | black, as Eclipse leaves method names; 21:1 on the code background |
| `-fx-code-variable-color` | Bash variables, SQL parameters, YAML anchors (base) | `#ff8fa3` | `#000000` | — | black, as Eclipse leaves local variables; 21:1 on the code background |
| `-fx-code-property-color` | keys in JSON and YAML (base) | `#7b8cff` | `#0000C0` | — | Eclipse's field blue; 11.9:1 on the code background |
| `-fx-code-tag-color` | XML and HTML tags (base) | `#ff8fa3` | `#3F7F7F` | — | Eclipse's XML tag teal grey; 4.6:1 on the code background |
| `-fx-code-doc-color` | documentation comments such as Javadoc (fine) | `-fx-code-comment-color` | `#3F5FBF` | — | Eclipse's Javadoc slate blue; 5.8:1 on the code background |
| `-fx-code-annotation-color` | Java annotations (fine) | `-fx-code-keyword-color` | `#646464` | — | Eclipse's annotation grey; 5.9:1 on the code background |
| `-fx-code-literal-color` | `true`, `false`, `null`, SQL `NULL` (fine) | `-fx-code-number-color` | `-fx-code-keyword-color` | — | a keyword, as in Eclipse |
| `-fx-code-constant-color` | Java names in capitals only, at least two characters (fine) | `-fx-code-literal-color` | `-fx-code-property-color` | — | a field, as in Eclipse |
| `-fx-code-escape-color` | escapes in strings, XML entities (fine) | `-fx-code-string-color` | `-fx-code-string-color` | — | as its fallback |
| `-fx-code-attribute-color` | XML and HTML attribute names (fine) | `-fx-code-number-color` | `#7F007F` | — | Eclipse's XML attribute purple; 9.5:1 on the code background |
| `-fx-code-operator-color` | operators (fine) | `-fx-code-text-color` | `-fx-code-block-text-color` | — | black, as the plain code |
| `-fx-code-punctuation-color` | brackets, separators (fine) | `-fx-code-text-color` | `#008080` | — | Eclipse's XML bracket teal; 4.8:1 on the code background |
| `-fx-code-heading-color` | Markdown headings (fine) | `-fx-code-function-color` | `-fx-code-function-color` | — | as its fallback: black |
| `-fx-code-link-color` | Markdown links and addresses (fine) | `-fx-code-property-color` | `-fx-code-property-color` | — | as its fallback |
| `-fx-code-code-color` | Markdown inline code and fences (fine) | `-fx-code-string-color` | `-fx-code-string-color` | — | as its fallback |
| `-fx-code-list-color` | Markdown list markers (fine) | `-fx-code-keyword-color` | `-fx-code-keyword-color` | — | as its fallback |
| `-fx-code-quote-color` | Markdown quote lines (fine) | `-fx-code-comment-color` | `-fx-code-comment-color` | — | as its fallback |
| `-fx-code-emphasis-color` | Markdown emphasis and strong emphasis (fine) | `-fx-code-text-color` | `-fx-code-block-text-color` | — | black, as the plain code |

A language may have colours of its own, which reach its blocks alone: a coloured block carries the
class `code-language-` and its language's first name, and the language's rules in `base.css`
outweigh the categories' rules with that fourth class. Pascal takes the colours of the editor of
Lazarus, dark those of its colour scheme Twilight and light those of its default scheme, each on the
code background, its reserved words bold as in Lazarus (the rule of `code-keyword`, taken back for
the directives' `code-annotation`). Contrast 5.2:1 or more in dark but for Lazarus' grey of
comments and red of directives (4.1:1), 8.6:1 or more in light but for its red (4.0:1).

| Token | Use | Dark | Light | Contrast | Rationale |
|---|---|---|---|---|---|
| `-fx-code-pascal-text-color` | Pascal's plain code and names | `#FFFFFF` | `#000000` | — | Lazarus' text |
| `-fx-code-pascal-comment-color` | Pascal's comments (`code-comment`) | `#808080` | `#0000FF` | — | Lazarus' comment |
| `-fx-code-pascal-keyword-color` | Pascal's reserved words (`code-keyword`) | `#00FFFF` | `#000000` | — | Lazarus' reserved word |
| `-fx-code-pascal-string-color` | Pascal's strings and character codes (`code-string`) | `#FFFF00` | `#0000FF` | — | Lazarus' string |
| `-fx-code-pascal-number-color` | Pascal's numbers (`code-number`) | `#FF00FF` | `#000080` | — | Lazarus' number |
| `-fx-code-pascal-directive-color` | Pascal's compiler directives (`code-annotation`) | `#FF0000` | `#FF0000` | — | Lazarus' directive |
| `-fx-code-pascal-symbol-color` | Pascal's symbols (`code-operator`, `code-punctuation`) | `#00FFFF` | `#FF0000` | — | Lazarus' symbol |

### Chat
A person's avatar in the chat is a circle in one of eight colours, chosen by the person's id, with
the initials in white. The colours are the same in both schemes, so that a person keeps their colour
when the scheme changes. A person who chose her own colour (`ChatPerson.color`) gets her circle in
that colour, in both schemes, with the initials in a near-black on a light colour and in white on
a dark one, whichever has the higher contrast by the colour's relative luminance. The near-black
carries the scheme's blue hue rather than being pure black (§1), and is dark enough that both keep
4.5:1 or more where they turn, at a luminance of about 0.18. The reactions' icons on their chips
and in the bar beside the bubble are a red heart and yellow thumbs: the heart the same in both
schemes, the thumbs in light a darker amber of the same hue, which reads on light's greys. The text
of a reply's quote and of the reply bar above the input has a token of its own: the secondary text
in dark, a step darker in light, where the secondary text falls below 4.5:1 on the canvas.

| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-chat-avatar-1-color` | the circle of an avatar of colour 1, an indigo | `#4F5BD5` | `#4F5BD5` | — | white initials on it 5.5:1 |
| `-fx-chat-avatar-2-color` | the circle of an avatar of colour 2, a green | `#1F7A4D` | `#1F7A4D` | — | white initials on it 5.3:1 |
| `-fx-chat-avatar-3-color` | the circle of an avatar of colour 3, a rust | `#B4531F` | `#B4531F` | — | white initials on it 5.0:1 |
| `-fx-chat-avatar-4-color` | the circle of an avatar of colour 4, a raspberry | `#A8326E` | `#A8326E` | — | white initials on it 6.3:1 |
| `-fx-chat-avatar-5-color` | the circle of an avatar of colour 5, a blue | `#2563A8` | `#2563A8` | — | white initials on it 6.1:1 |
| `-fx-chat-avatar-6-color` | the circle of an avatar of colour 6, a violet | `#6B44B8` | `#6B44B8` | — | white initials on it 6.7:1 |
| `-fx-chat-avatar-7-color` | the circle of an avatar of colour 7, a teal | `#1F6F72` | `#1F6F72` | — | white initials on it 5.9:1 |
| `-fx-chat-avatar-8-color` | the circle of an avatar of colour 8, a brick red | `#A33A3A` | `#A33A3A` | — | white initials on it 6.5:1 |
| `-fx-chat-avatar-text-color` | the initials on an avatar's circle | `#FFFFFF` | `#FFFFFF` | — | 5.0:1 or more on every avatar colour |
| `-fx-chat-avatar-on-light-text-color` | the initials on a light colour a person chose, a near-black of the blue hue | `#050309` | `#050309` | — | 4.5:1 or more on every light colour |
| `-fx-chat-avatar-on-dark-text-color` | the initials on a dark colour a person chose | `#FFFFFF` | `#FFFFFF` | — | 4.5:1 or more on every dark colour |
| `-fx-chat-reaction-heart-color` | the heart's icon on a reaction's chip and in the bar beside the bubble, a red | `#E5484D` | `#E5484D` | — | 3.1:1 on the chip, 3.4:1 on the bar; about 3.0:1 on the reader's own chip and the bar's marked button, 2.6:1 on a bar's button under the pointer, below 3:1 (the icon's shape and the count tell the reaction); in dark 3.7:1 on the chip and the bar, 2.9:1 on the reader's own chip, below 3:1 |
| `-fx-chat-reaction-thumbs-color` | the thumbs' icons on a reaction's chip and in the bar beside the bubble, an amber | `#E0A43A` | `#9E6A0A` | — | a darker amber of dark's hue, as the theme pairs its ambers: 3.69:1 on the chip, 3.56:1 on the reader's own and on the bar's marked button, 4.04:1 on the bar, 3.10:1 on a bar's button under the pointer; in dark 6.7:1 on the chip, 5.2:1 on the reader's own |
| `-fx-chat-quote-text-color` | the text of a reply's quote in its bubble and of the reply bar above the input, both on `-fx-canvas-color` | `-fx-text-secondary-color` | `#555A69` | — | 5.07:1 on the canvas, 4.59:1 on the quote under the pointer (`-fx-hover-color`), a step darker than `-fx-text-secondary-color` (4.4:1, 3.9:1); in dark 5.25:1 and 4.53:1 |

### JavaFX's own tokens
Tokens of JavaFX's default stylesheet, which its own rules read where the theme does not style a
control itself.

| Token | Use | Dark | Light | Design | Contrast in light |
|---|---|---|---|---|---|
| `-fx-base` | JavaFX's base colour, from which it derives the controls the theme does not style | `#24273c` | `#E4E5E8` | `-app-bg-surface` | background; JavaFX derives dark text on it |
| `-fx-control-inner-background` | the inner background of controls JavaFX styles itself, the shortcuts editor's recording field | `#1b1d30` | `#FFFFFF` *proposed* | `-app-bg-field` | background, white (the design's ivory replaced); text on it 15.8:1 |
| `-fx-focus-color` | JavaFX's focus colour | `#7b8cff` | `#2F6FD6` | `-app-focus` | 3.8:1 against window and surface |
| `-fx-faint-focus-color` | JavaFX's faint focus halo, where the theme keeps it | `rgba(123, 140, 255, 0.22)` | `rgba(47, 111, 214, 0.22)` *proposed* | — | the focus blue at 22 percent, as in dark |
| `-fx-mark-color` | the marks JavaFX draws: arrows, ticks | `#d6d9e6` | `#1F2230` | `-app-text` | 12.5:1 on window and surface |
| `-fx-mark-highlight-color` | the highlight under those marks | `#d6d9e6` | `#1F2230` *proposed* | — | the mark colour itself, as in dark |
| `-fx-selection-bar` | the selection where JavaFX styles it | `#33488a` | `#D3DDF2` | `-app-bg-selected` | background |
| `-fx-selection-bar-non-focused` | the selection of a list or table without focus where JavaFX styles it | `#394160` | `#D3DDF2` *proposed* | `-app-bg-selected-neutral` | background; text on it 11.6:1 |

### The design's tokens
Every token of the colour design and the karthu-fx tokens that take its value. A design token
without a karthu-fx token has no place in the library.

| Design token | karthu-fx |
|---|---|
| `-app-bg-window` | `-fx-background-color` |
| `-app-bg-surface` | `-fx-surface-color`, `-fx-base` |
| `-app-bg-raised` | `-fx-raised-color`. The design's group headers of a list are the shortcuts editor's group rows, on `-fx-canvas-color` |
| `-app-bg-field` | `-fx-field-color`, `-fx-keycap-color`, `-fx-tooltip-color`, `-fx-tooltip-base-color`, `-fx-control-inner-background`, `-fx-markdown-table-row-odd`. White, in place of the design's ivory |
| `-app-bg-canvas` | `-fx-canvas-color` |
| `-app-canvas-dot` | none: karthu-fx draws no canvas with a dot grid |
| `-app-border` | `-fx-control-border` |
| `-app-border-subtle` | `-fx-control-border`: the design's light value is the border, so the lines between bars keep it |
| `-app-divider-row` | `-fx-row-divider-color` |
| `-app-border-disabled` | none: the theme dims a disabled control as a whole (opacity 0.5) and keeps its colours |
| `-app-text` | `-fx-text-color`, `-fx-mark-color`, `-fx-tooltip-text-color` |
| `-app-text-strong` | `-fx-selection-text-color`; a hovered item's text is `-fx-text-color`, the same colour in light |
| `-app-text-secondary` | none: karthu-fx draws menu items in `-fx-text-color` and field labels and secondary lines in `-fx-text-secondary-color`, the design's muted text |
| `-app-text-muted` | `-fx-text-secondary-color` |
| `-app-text-placeholder` | `-fx-text-placeholder-color` |
| `-app-text-disabled` | `-fx-text-disabled-color` |
| `-app-icon-disabled` | none, as `-app-border-disabled` |
| `-app-bg-hover` | `-fx-button-hover-color`, `-fx-hover-color` |
| `-app-bg-pressed` | `-fx-button-pressed-color` |
| `-app-bg-selected` | `-fx-selection-color`, `-fx-selection-bar` |
| `-app-bg-selected-neutral` | `-fx-selection-neutral-color`, `-fx-selection-bar-non-focused` |
| `-app-focus` | `-fx-accent-color`, `-fx-focus-color` |
| `-app-accent-bg` | `-fx-accent-tint-color`. The design also marks a highlighted search match with it; the Markdown view's marks stay amber (`-fx-markdown-search-color`), since the accent tint is the selection's light blue |
| `-app-accent-text` | `-fx-accent-tint-text-color` |
| `-app-link` | `-fx-link-color` |
| `-app-code` | `-fx-code-text-color` |
| `-app-primary` | `-fx-status-normal` |
| `-app-primary-hover` | `-fx-status-normal-hover` |
| `-app-primary-pressed` | `-fx-status-normal-pressed` |
| `-app-on-primary` | `-fx-status-button-text-color` |
| `-app-bg-button-disabled` | none, as `-app-border-disabled` |
| `-app-danger-text` | `-fx-status-error` |
| `-app-danger-border` | `-fx-danger-border` |
| `-app-danger-bg-hover` | none: the fill of an outlined Cancel button, while the theme's danger button stays filled; its fill under the pointer is `-fx-status-error-hover` |
| `-app-danger-bg-pressed` | none, as `-app-danger-bg-hover`; the pressed fill is `-fx-status-error-pressed` |
| `-app-danger-border-hover` | `-fx-danger-border-hover` |
| `-app-danger-text-hover` | `-fx-danger-text-hover-color`; `-fx-status-error-hover` *proposed*, the colour as the danger button's fill under the pointer |
| `-app-error-border` | `-fx-error-border` |
| `-app-status-unsaved` | none: karthu-fx marks no tab with unsaved changes |
| `-app-status-modified` | `-fx-accent-color` *proposed*, the colour of the shortcuts editor's modified dot |
| `-app-keycap-border` | `-fx-keycap-border` |
| popup shadow | `-fx-shadow-color`, `-fx-tooltip-shadow-color` |

---

## 3. Density / metrics
Every size in this guide and in the stylesheets is written at 100 %. `InterfaceScale` scales the
whole interface from there, 50 to 300 %: no rule names a second size for another scale.

| Element | Value |
|---|---|
| Corner radius | `3px` (buttons, fields, cards) |
| Border width | `1px` |
| Table row height | `-fx-cell-size: 20px` |
| Table cell padding | `1 6` |
| Table font | `11.5px` |
| Tree / list cell padding | `2 4` |
| Button / field padding | `4 8` / `4` |
| Control height | ~28px |
| Toolbar padding / spacing | `4` / `4` |
| Tab height | `24px`, tab padding `2 12` |
| Status bar padding | `4 8` |

---

## 4. Component specs

**Buttons** — `.button` default (`-fx-button-color`, 1px border, radius 3, hand cursor);
hover→`-fx-button-hover-color`, pressed→`-fx-button-pressed-color`.
`.primary-button` fills `-fx-accent-color` with `-fx-accent-text-color`.
`.icon-button` transparent, hover→`-fx-hover-color`. Disabled → opacity 0.5, default cursor.
Semantic buttons `.success-button .running-button .warning-button .danger-button .info-button`
fill the matching status token with `-fx-status-button-text-color` text;
hover/pressed fill `-fx-status-<status>-hover` / `-pressed` (in Dark lighter under the pointer
and darker pressed, `derive(token, ±%)`; in Light darker under the pointer and darker still pressed);
the danger button's outline is `-fx-danger-border` (`-fx-danger-border-hover` on hover and pressed).

**Text fields / combo / spinner** — bg `-fx-field-color`, 1px `-fx-control-border`,
radius 3, prompt text `-fx-text-placeholder-color`. Focus swaps border to `-fx-accent-color`.
Read-only → `-fx-readonly-bg`. Disabled text field (and password field) → opacity 0.5, default
cursor, as a disabled button.

**TreeView / ListView** — `-fx-field-color` bg, transparent cells; hover `-fx-hover-color`,
selected `-fx-selection-color` with `-fx-selection-text-color`. Disclosure arrow is
`-fx-text-color`, rotates 90° when expanded. Keep the 2px accent left-marker look for
the active nav item. In a tree these text colours are the cell's own text only: a label in the
cell's graphic keeps the `-fx-text-fill` it sets for itself, on every row, and one that sets none
is `-fx-text-color`, as any label.

A focused list, tree or table (TreeTableView too) draws no ring of its own: its background stays
inside the control (`-fx-background-insets: 0`), so it never covers the border of what lies
beside it.

**TableView** — `-fx-field-color` bg and rows, 1px border, radius 3, the lines between rows and
columns `-fx-row-divider-color`. Column header uses `-fx-button-color`,
bold `-fx-text-color`, the sort arrow `-fx-text-color`; zebra via `-fx-table-row-odd`. Row hover
`-fx-hover-color`, selected `-fx-selection-color` (+ `:selected:hover` = `-fx-selection-hover-color`).
With cell selection (`getSelectionModel().setCellSelectionEnabled(true)`) a selected cell looks
like a selected row, and the focused cell of a focused table has a 1px `-fx-accent-color` frame.
Color the **State** column with the `.state-*` classes below. The header's menu button
(`setTableMenuButtonVisible(true)`, `.show-hide-columns-button` at the header row's right end, as
wide as a vertical scroll bar) is flat like a column header: `-fx-button-color` with a 1px
`-fx-control-border` line on its left and bottom, `-fx-button-hover-color` on hover, its plus sign
(`.show-hide-column-image`) `-fx-text-secondary-color`, `-fx-text-color` on hover, hand cursor; its
menu of columns is the theme's context menu with check items. The line that shows where a
dragged column header will drop (`.column-resize-line`) is `-fx-accent-color`.

**State cell classes** (in `base.css`):
`.state-normal .state-running .state-paused .state-blocked .state-error .state-idle`
— each sets `-fx-text-fill` to the matching status token (all bold except idle).
Add the class to the cell in your `TableCell.updateItem` / cell factory.

**Tabs** — header bg surface, bottom 1px border; tabs are borderless (no box, no
radius). Selected tab: 2px accent underline and bold `-fx-text-color` label; inactive
labels `-fx-text-secondary-color`, brightening to `-fx-text-color` on hover. The tab
content area has no border. Close button tints to `-fx-text-color` on hover.

**Menus / context menu** — `-fx-surface-color` bg, 1px border, radius 3, soft drop shadow
`dropshadow(gaussian, -fx-shadow-color, 8, 0, 0, 2)`. Item hover/focus → `-fx-hover-color`.
Shortcuts in secondary color; destructive items use `-fx-status-error`; a disabled item's text
`-fx-text-disabled-color`. A menu of commands lies on the surface, the colour of the menu bar it
hangs from: in Nebula Light the grey of the window, apart from the white lists of fields. This
holds for the menus of the menu bar and their sub-menus, context menus, the menus of menu buttons
and the binding list of the form fields. A choice box's list is a list of values and keeps
`-fx-field-color` by its own rule, as a combo box's list.

**Scrollbars** — fixed 12px breadth (explicit `-fx-pref-width`/`-fx-pref-height`;
without it the bars collapse to zero because the arrows are shaped away); track
`-fx-scrollbar-track-color` (darker than surface so the channel reads on
surface-colored content); thumb `-fx-scrollbar-color` inset 2px, hover
`-fx-scrollbar-hover-color`; arrows hidden, but the arrow buttons keep
cross-axis-only padding — ScrollBarSkin derives its breadth and the minimum
thumb length (1.5 × breadth, ≈18px) from the buttons' cross-axis pref size,
so zero-padded buttons let the thumb collapse to sub-pixel on huge
virtualized lists.

**Scroll panes** — `.scroll-pane` sets `-fx-background: -fx-base`, its viewport is transparent.
The theme's skin (`-fx-skin` on `.scroll-pane`, `UncachedScrollPaneSkin`) is JavaFX's own without
the bitmap cache of the viewport: JavaFX draws text into that bitmap in gray where nothing opaque
lies behind it, so text inside scroll panes would lose the LCD smoothing. It covers every scroll
pane of a themed scene, those inside JavaFX's controls (a text area's) included. Scrolling draws
what the viewport shows at every step instead of moving a bitmap, as list, table and tree views
always do: they draw their rows in a virtual flow, which caches nothing, and keep JavaFX's skins.
A scroll pane that needs a skin of its own names it in a rule of its own. The theme must reach a
scene before its first CSS pass (`ThemeManager.apply(Scene)` before the scene is shown): JavaFX's
scroll pane skin, once replaced, keeps listening to its content and reports errors.

**Checkbox / radio / toggle switch** — box `-fx-checkbox-bg` w/ `-fx-checkbox-border` border
(`-fx-checkbox-border-hover` under the pointer), radius 3; selected fills `-fx-accent-color` with
a `-fx-checkbox-mark` mark. Switch: track off `-fx-switch-track-off` / on `-fx-switch-track-on`,
thumb off `-fx-switch-thumb-off` / on `-fx-switch-thumb-on`; focused, a 2px `-fx-accent-color` ring
2px apart from the track, outside the switch's bounds (radius 13), so it shows on the accent of a
switch that is on too; disabled, opacity 0.5 and the default cursor, as a disabled check box.

**Dialogs** — pane bg surface, header + button-bar separated by 1px `-fx-control-border`.
Icon colors: info/confirm/input = accent; warning = `-fx-status-paused`;
error = `-fx-status-error`. Primary action = `.primary-button`; in a confirmation with a default
button (`CustomDialog.DefaultButton`) the default button is the primary button and the others are
plain, so *Cancel* shows in the accent where it is the default and the *Delete* beside it does not.
A confirmation's buttons stand at the right, from left to right the *Cancel* button where the dialog
has one (`cancelButton`), the one that says no, the one that confirms.

**Status bar** — surface bg, top 1px border, padding `4 8`, 12px secondary text;
optional colored status dot from the status tokens.

**Markdown view** (`MarkdownView`, package `org.karthu.fx.markdown`) — a scrollable document
framed like a text area. Its style classes are a public contract, also listed in the class
JavaDoc: renaming one is a breaking change. Sizes, spacing and fonts in `base.css`, colours
through tokens: the view's own, `-fx-code-text-color`, `-fx-code-background-color`,
`-fx-markdown-table-row-odd`, the 23 `-fx-code-<category>-color` of coloured code and the four
`-fx-markdown-search-` tokens of the search's marks (§2, *Markdown view* and *Code colours*), and
the theme's `-fx-raised-color` (the view's content), `-fx-field-color` (the zoom group, the rows of
tables), `-fx-surface-color`, `-fx-control-border`, `-fx-text-color`, `-fx-text-secondary-color`,
`-fx-accent-color`, `-fx-link-color` (links, images in table cells), the check box tokens (task
boxes), `-fx-hover-color`, `-fx-button-pressed-color`, `-fx-selection-color`,
`-fx-selection-text-color` and, in the full size window of images, `-fx-canvas-color`. Inside
the view a table's `-fx-table-row-odd` is `-fx-markdown-table-row-odd`, which the theme sets to
the rows' colour (no zebra stripes).
Images add no token. Two pseudo-classes: `:loose` on a list, `:focus-within` on the zoom bar's group.

| Style class | On | Look |
|---|---|---|
| `markdown-view` | the view | `-fx-raised-color` bg, 1px `-fx-control-border`, radius 3; preferred size 480 x 360 plus the frame and the zoom bar while it shows, like a text area's (set by the view, not by its content) |
| `markdown-zoom-bar` | the zoom bar on top of the view, outside its scroll pane (it does not scroll) | the tool bar's density: padding 4, 4px between its parts; transparent on the view's background; a 1px `-fx-control-border` line below it (a border); from the left the zoom group, the slider and *Reset*, one line at every width |
| `markdown-zoom-group` | the zoom group: one frame around minus, the percent field with its chevron, and plus | drawn as a text field's frame (`-fx-control-border`, `-fx-field-color`, radius 3), padding 1, exactly as high as a text field; `:focus-within`, the focus border in `-fx-accent-color`, while the field has the focus or the list of zoom levels is open (the bar sets it for the open list) |
| `markdown-zoom-out`, `markdown-zoom-in` | minus and plus, `Button`s that also carry `icon-button`, with the Bootstrap `DASH` and `PLUS` icons | the theme's icon button as high as the group's inside, padding `0 6`, hover `-fx-hover-color`, pressed `-fx-button-pressed-color`; icons 14px in `-fx-text-color`; the group's 1px dividers are their borders in `-fx-control-border` (right of minus, left of plus); disabled at 50 % and 200 %, only the icon dimmed (opacity 0.5, as a disabled icon button's), so the divider keeps full contrast |
| `markdown-zoom-field` | the percent field, a `TextField` | borderless and transparent inside the group, padding `3 1 3 6`, the text (`125%`) right-aligned in the theme's UI font; exactly as wide as `200%` |
| `markdown-zoom-levels` | the chevron in the field's cell, a `Button` that also carries `icon-button`, with the Bootstrap `CHEVRON_DOWN` icon | no divider before it; padding `0 5 0 3`; icon 10px in `-fx-text-secondary-color`, `-fx-text-color` on hover; opens the list of zoom levels, a popup with the combo box popup's class `combo-box-popup`, so it has the theme's popup list look (`.combo-box-popup .list-view`: the current preset in `-fx-selection-color`) |
| `markdown-zoom-slider` | the slider, a `Slider` from 50 to 200 | no tick marks, no labels, padding 0, preferred width 120px, minimum 60px; the theme's track and thumb, the track filled in `-fx-accent-color` from its left end to the middle of the thumb by a region `track-fill` the slider lays into its track (radius 2) |
| `markdown-zoom-reset` | *Reset*, a flat text `Button` | no frame, transparent, padding `4 8`, hover `-fx-hover-color`, pressed `-fx-button-pressed-color`; disabled at 100 %, dimmed as a disabled button |
| `markdown-document` | the box of all blocks inside the view's scroll pane | padding `6 14 14 14`, 8px between blocks; the view's margins (`leftMarginProperty()`, `rightMarginProperty()`), while set, replace the left and right padding, the top and bottom stay |
| `markdown-heading` + `markdown-heading-1` … `-6` | a heading's `TextFlow` | bold, 20 / 16 / 14 / 13 / 13 / 13px; levels 1 and 2 with a 1px `-fx-control-border` line underneath (a border, not a node) |
| `markdown-paragraph` | a paragraph's `TextFlow` | 2px line spacing, wraps to the view's width |
| `markdown-text` | every `Text` run | `-fx-text-color` |
| `markdown-strong`, `markdown-emphasis` | `Text` runs | bold, italic; combined on one run as needed |
| `markdown-code` | `Text` runs | monospace in `-fx-code-text-color`; no background box (a `Text` has none) |
| `markdown-link` | the `Text` runs of a link (inline link, autolink, bare URL), combined with the classes of the styles inside it | `-fx-link-color` (also around code and inside a quote), underlined on `:hover`; hand cursor and the address as tooltip, set by the view |
| `markdown-bullet-list`, `markdown-ordered-list` | a list: a box of its item rows | items 3px apart; with the pseudo-class `:loose` (blank lines between its items or an item's blocks in the source) 8px, like paragraphs |
| `markdown-list-item` | an item row: a box of the item's blocks | left padding 18px (24px in an ordered list), the indent per level, which holds the marker; blocks 3px apart (8px in a loose list) |
| `markdown-list-marker` | an item's marker, a `Label`: `•`, or the number and its delimiter (`3.`, `3)`); a bullet task item has none | `-fx-text-color`; its 6px right padding is the gap to the item's blocks |
| `markdown-task-list` | beside `markdown-bullet-list` or `markdown-ordered-list`: a list with at least one task item (`- [ ]`, `1. [x]`) | in an ordered list its items' left padding is 42px (24px plus box and gap), so the number keeps a plain ordered item's room left of the box and every item's text stays aligned, and a plain item's number there has a 24px right padding (its 6px, the box and the gap), so all numbers stand in one column; a bullet list keeps 18px |
| `markdown-task-item` | beside `markdown-list-item`: a task item's row; `:checked` while the task is done | no look of its own: a done item's text looks like any other, a stylesheet may strike it through or dim it under `:checked` |
| `markdown-task-box` | a task's check box in place of the bullet, or right of the number in an ordered list (the number's right edge, with its 6px padding, at the box), a `Region` with a region `mark` inside for the tick; `:checked` while the task is done | drawn from the check box tokens like the theme's `CheckBox` box: 14 x 14, radius 3, 1px `-fx-checkbox-border` on `-fx-checkbox-bg`; `:checked` background and border `-fx-accent-color`, the tick (the check box's shape, 10 x 10, lifted 1px like the check box's) in `-fx-checkbox-mark`; no hover rule, the default cursor, never focused, the same colours inside a quote. Right-aligned 4px from the item's blocks, so box and gap fill a bullet item's 18px indent, its middle a quarter of the font size above the first line's baseline (the middle of the lowercase letters) |
| `markdown-quote` | a block quote: a box of the quote's blocks | 3px `-fx-accent-color` bar on the left (a border), blocks 12px beyond it and 8px apart; text and list markers in `-fx-text-secondary-color`, code keeps `-fx-code-text-color`, links `-fx-link-color` |
| `markdown-separator` | a thematic break, a horizontal `Separator` | the theme's separator line (1px `-fx-control-border`), padding `4 0` |
| `markdown-code-block` | a fenced code block: a box with a `ScrollPane` of its own; a coloured one also carries `code-language-` and its language's first name, such as `code-language-pascal` for `delphi` too | `-fx-code-background-color`, radius 4; the scroll pane and its viewport transparent, a horizontal bar (thumb only, no track) at the bottom edge when a line is wider than the block, never a vertical one; a copy button over its top right corner |
| `markdown-code-copy` | a code block's copy button, a `Button` that also carries `icon-button`, with the Bootstrap clipboard icon | the theme's icon button (padding 4, radius 3, hand cursor), 4px from the block's top and right edges; background `-fx-code-background-color` (masks the code under it), hover adds `-fx-hover-color`, pressed `-fx-button-pressed-color`; icon 14px in `-fx-text-secondary-color`, `-fx-text-color` on hover |
| `markdown-table` | a GFM table, a `TableView`: a column per table column, a row per body row; each header and body cell a `TextFlow` of `Text` runs with the classes above | the theme's table rules (`.table-view`: border, header, hover, selection, sort arrow) plus, inside the view: rows and cells in 13px like the body text (the theme's rows are 11.5px), no zebra stripes, cell padding `4 8` with the text at the top, header labels padded `4 8` and showing the header's formatted text (`-fx-content-display: graphic-only`), `-fx-cell-size: 24px` as the floor of a row's height; the theme's sort arrow and menu button in the header (§4, TableView); selected cells in the theme's cell selection rules (`-fx-selection-color`, the focused cell's accent frame), their runs in `-fx-selection-text-color`, code and links too; with the pseudo-class `:selected-whole` while the text selection passes over the table: every body cell and column header in `-fx-selection-color`, all runs in `-fx-selection-text-color` |
| `markdown-source-block` | a source block: a block the view does not render (an HTML block, indented code) shown as its source lines | like `markdown-code-block`: `-fx-code-background-color`, radius 4, the same scroll pane and bar; no copy button |
| `markdown-block-content` | the `TextFlow` inside a code or source block's scroll pane that holds its text as `Text` runs: `markdown-text` and `markdown-code` in a code block, `markdown-text` alone in a source block. One run for the whole text, except in a code block coloured by its language: a run per piece, which also carries its category's `code-` classes (`code-keyword`, an annotation `code-annotation` and `code-keyword`), and a run per plain stretch between pieces | padding `8 12`; monospace, never wrapped, a tab stop every four columns; plain code in `-fx-code-block-text-color`, a piece in its `-fx-code-<category>-color`, source in `-fx-text-color` |
| `code-comment`, `code-keyword`, `code-string`, `code-number`, `code-type`, `code-function`, `code-variable`, `code-property`, `code-tag` (base), `code-doc`, `code-annotation`, `code-literal`, `code-constant`, `code-escape`, `code-attribute`, `code-operator`, `code-punctuation`, `code-heading`, `code-link`, `code-code`, `code-list`, `code-quote`, `code-emphasis` (fine) | the run of a piece in a code block coloured by its language, beside `markdown-text` and `markdown-code`: the class of its category and of every category its fallback chain passes (a doc comment `code-doc` and `code-comment`, a constant `code-constant`, `code-literal` and `code-number`, a heading `code-heading` and `code-function`, while operator, punctuation and emphasis carry only their own) | `-fx-fill` from the category's `-fx-code-<category>-color` (§2, *Code colours*), under `.markdown-view .markdown-code-block`, base classes first and fine ones after them, so the finest class of a run wins; colour only, no bold, no italic |
| `markdown-selection` | the highlight behind selected characters, a `Path`, in a layer over the runs of a heading's, a paragraph's or a code or source block's flow (an unmanaged `TextFlow`, clipped to the selection) that shows the selected characters again on the highlight. Over a selected image, block or inline, a `Path` of its own over the picture, placeholder or error box, and over the selected emojis of a flow a second `Path`, also `markdown-selection-over`, above their drawings, which the layer shows again on the highlight | `-fx-fill: -fx-selection-color`; its own property `-fx-highlight-text-fill: -fx-selection-text-color` colours the selected characters. Over an image and over emojis `-fx-opacity: 0.5` |
| `markdown-search-match` | the highlight behind every match of the search but the current one, a `Path`, in a layer over the runs of a heading's, a paragraph's, a code or source block's or a table's header or body cell's flow (an unmanaged `TextFlow`, clipped to the matches) that shows the matched characters again on it, an emoji in its own colours, below the current match's layer and the selection's | `-fx-fill: -fx-markdown-search-color`; `-fx-highlight-text-fill: -fx-markdown-search-text-color` colours the matched characters. In a selected table cell and a table `:selected-whole` the selection shows above it: `-fx-fill: transparent`, `-fx-highlight-text-fill: -fx-selection-text-color` |
| `markdown-search-current` | the highlight behind the current match of the search, a `Path` in a layer of its own like the other matches', above theirs and below the selection's | `-fx-fill: -fx-markdown-search-current-color`; `-fx-highlight-text-fill: -fx-markdown-search-current-text-color`; in a selected table cell and a table `:selected-whole` as `markdown-search-match` there |
| `markdown-image-block` | a block image (an image alone in its paragraph, or alone in a link alone in its paragraph), a `Region` that shows its picture, its placeholder or its error box at its top left | no look of its own: transparent, no padding, so the pointer is over the block exactly while it is over what the block shows |
| `markdown-image` | the picture of a block or inline image, an `ImageView` the view sizes: a bitmap the view shrank by its area average at the shown size in screen pixels, the decoded image where it shows at its natural size or beyond, or a playing GIF | no look of its own. The alt text is its accessible text, the title its tooltip (a linked image without a title the link's address), with a hand cursor inside a link |
| `markdown-image-inline` | an image in a sentence or a heading, a `Region` that is one node of its line's `TextFlow`, its bottom on the baseline, one character for the selection | shrinks to the width its text wraps at. Its placeholder and error box are smaller than a block's (radius 3, padding `0 3`, 4px between icon and text), so the line keeps its height |
| `markdown-emoji` | an emoji the library has a drawing of, in a sentence, a heading, a link, code within a sentence or a table's cell or header: a `Region` that is one node of its line's `TextFlow`, one character for the selection | as wide as its drawing, 17/13 of the font size of its place, which it inherits (`-fx-font`), its middle the middle of the capital letters, so the line keeps its height. Its colours are its own, the same in Nebula Dark and Nebula Light: no token, no padding, no background. A hand cursor and the address as tooltip inside a link. In a selected cell and a table selected whole `-fx-opacity: 0.5` on the selection colour, which looks as the see-through highlight over a selected one in a paragraph |
| `markdown-emoji-copy` | the emoji shown again on a highlight, in the layer of the selection or of the search's marks | as the emoji under it; hidden in a selected cell and a table selected whole, where the selection shows above the marks |
| `markdown-image-placeholder` | what an image shows until it is decoded: in a block a `Label` with the Bootstrap `IMAGE` icon and the alt text, inline a `Label` with the icon alone | one quiet line as wide as its content: `-fx-code-background-color`, radius 4, padding `4 8`, 6px between icon and text, text and icon (14px) in `-fx-text-secondary-color` |
| `markdown-image-error` | what an image shows when it cannot be shown (missing, a format the view cannot decode, above the pixel limit): in a block an `HBox` with the Bootstrap `FILE_EARMARK_X` icon, a `Label` with the alt text and one with the note, inline a `Label` with the icon and the alt text, the image's address as the tooltip of both | like the placeholder: `-fx-code-background-color`, radius 4, padding `4 8`, 6px apart, labels and icon (14px) in `-fx-text-secondary-color` |
| `markdown-image-cell` | an image in a table cell, header or body: the Bootstrap `IMAGE` icon (a `FontIcon`) and the alt text (a `markdown-text` run), joined by a no-break space, never a picture | `-fx-link-color`, as a link's runs, inside a quote too, icon 13px. Underlined on `:hover`, with a hand cursor, since a click opens the image. In a selected cell or a table selected whole the icon takes `-fx-selection-text-color` |
| `markdown-image-open` | a block image's open button, a `Button` that also carries `icon-button`, with the Bootstrap fullscreen icon, shown while the pointer is over the image, which opens the full size window | like `markdown-code-copy`: the theme's icon button, 4px from the image's top and right edges, background `-fx-code-background-color`, hover adds `-fx-hover-color`, pressed `-fx-button-pressed-color`, icon 14px in `-fx-text-secondary-color` (`-fx-text-color` on hover), above the selection's highlight |
| `markdown-image-window` | the root of the full size window's scene, a `BorderPane`: the bar on top, the image area below | `-fx-canvas-color` |
| `markdown-image-bar` | the window's bar, an `HBox`: `markdown-image-fit` and `markdown-image-actual-size` (the theme's `Button`s *Fit* and *100 %*), `markdown-image-zoom` (a `Label` with the zoom in percent), and at its right end `markdown-image-copy` and `markdown-image-save` (the theme's `Button`s *Copy image* and *Save as*, disabled, dimmed as a disabled button, while there is no image to copy or no file to save) | like the view's zoom bar: padding 4, spacing 4, a 1px line in `-fx-control-border` below it, on `-fx-surface-color`, the zoom in `-fx-text-secondary-color` |
| `markdown-image-viewer` | the window's image area, which shows the image fitted or zoomed and moves it, with an open hand, closed while dragging | `-fx-canvas-color` |
| `markdown-image-note` | a `Label` in the middle of the image area where no image can show: the note of a missing, unsupported or too large image | `-fx-text-secondary-color` |

Lists: the view lays each marker into its row's left padding, right-aligned against the item's
blocks and on the baseline of their first line, as a browser puts a marker outside the item's box.
So the blocks of all items of a list start at the same place even when `9.` and `10.` differ in
width, and a marker wider than the padding reaches further left instead of being cut. A nested
list sits inside its parent's row, so each level indents by one more padding.

Quotes: the secondary text colour comes from rules under `.markdown-quote`, which outweigh the
general run rules. A run style with a colour of its own (code, and links) needs its own rule under
`.markdown-quote` too, or it turns secondary inside a quote.

Links: a link's runs are `Text` nodes of the paragraph's text flow, so a long link wraps with the
paragraph. The link rule comes after the code rule (in the document and in the quote), so code in
a link takes the link colour and keeps its monospace font. A click hands the address to the
application's handler (`onLinkActionProperty()`); the view never opens anything itself.

Monospace: JavaFX CSS reads only the **first** family of an `-fx-font-family` list and falls
back to the system font if it is missing, so a CSS list cannot express "JetBrains Mono NL, else
Cascadia Mono, else Consolas". The view sets the first installed of these (else JavaFX's
`Monospaced`) on its code runs itself, as an inline style that a stylesheet does not override,
inline code, code blocks and source blocks alike, so `base.css` holds no monospace family. All
three draw no ligatures: Cascadia Code and JetBrains Mono would join `|---|`, `->` or `!=` into
one glyph and hide the source the reader is meant to see. The choice is one internal helper of the
module (`org.karthu.fx.font.MonospaceFont`, not exported), which the cron input of the form
collection uses for its expression too, so both pick the same font the same way.

Code blocks: the block is as tall as its code plus the horizontal bar when the bar shows, so the
bar covers no line and the block never scrolls vertically. The code scrolls sideways through the
padding of `markdown-block-content`, so the bar sits at the block's bottom edge. The mouse wheel
over a block scrolls the document (the block passes every vertical scroll on; with the shortcut
key the view zooms, see *Zoom bar*); shift plus wheel,
which JavaFX delivers as a horizontal scroll, a touchpad's sideways swipe or the bar move the
block. Code inside a quote keeps `-fx-code-text-color` through the quote's code rule. A tab moves
to the next multiple of four code columns, set on the block's flow (`-fx-tab-size` in an
application's stylesheet still wins).

Coloured code: a code block whose fence names a language the view knows (`getCodeLanguages()`,
at first `java`, `json`, `yaml`/`yml`, `sql`, `xml`/`html`/`xhtml`, `bash`/`sh`/`shell` and
`markdown`/`md`) shows a run per piece its lexer found, with the piece's `code-` classes, and a
plain run per stretch between pieces. A block without a language, in one the view does not know,
with more lines than `codeHighlightLineLimitProperty()` (500 by default) or whose lexer fails
stays one run in `-fx-code-block-text-color` (the code colour in dark, black in light). The 23
`-fx-code-<category>-color` tokens are defined at the root in `dark.css` and `light.css`, a base
one with a colour of its scheme, a fine one in dark as a reference to its fallback, and JavaFX resolves such a reference from the coloured run upwards: a
base colour set on one view (`setStyle`, or a stylesheet of the view) also changes that view's
fine categories that still refer to it, and a fine token set alone changes only its own runs.
The `code-` rules in `base.css` sit under `.markdown-view .markdown-code-block`, three classes
like the quote's code rule and after it, so a coloured block in a quote keeps its colours, and
they outweigh an application's plain `.code-keyword { -fx-fill: ... }`: colours change through
the tokens. An application's rule on a `code-` class may still set a weight, a posture or an
underline. Bold and italic show only when the code font has those faces (JavaFX finds none of a
variable font such as Cascadia Mono), an underline always shows. Selecting, copying, the copy
button, sideways scrolling, zoom and LCD text work in a coloured block as in any other.

Copying: a code block's copy button is the block's child after its scroll pane, so it lies over
the code and stays put when the code scrolls sideways; its background is the code's, so the end
of a long first line disappears under it instead of showing through the icon. Its tooltip is
`copyCodeTextProperty()`. The view's context menu is the theme's `.context-menu`; its entries
depend on where it is opened: on a table's cell or header *Copy*, *Copy with header* and *Select
column*, anywhere else (a code or source block, text, between blocks) *Copy*, then, after a
separator, *Copy Markdown*, which copies the whole Markdown source. *Copy* copies the view's
current selection where the menu is opened in it: a table's selected cells; the text selected
across the document on a code or source block or a table it reaches, and anywhere in text. Labels, English by default and
applied to the menu at once when changed: `copyTextProperty()`, `copyWithHeaderTextProperty()`,
`selectColumnTextProperty()`, `copyMarkdownTextProperty()`.
Source blocks have no button.

Selecting: all text the view shows is selected as in a browser, across blocks, and copied with
the shortcut key plus C as plain text with markers and quote prefixes: headings, paragraphs, list
items, quotes, the code of code and source blocks (a double click there selects a word as code has
it, a triple click a line) and tables as a whole. A `TextFlow`, a heading's, a paragraph's or a
code or source block's, cannot colour part of a run (JavaFX ignores a run's own selection inside a
flow), so the view lays a layer over the flow's runs: an unmanaged `TextFlow` with copies of the
runs, clipped to the selection, holding a `Path` (`markdown-selection`) in `-fx-selection-color`,
as a selected list row has it, under the copies. A `Text` has no CSS property for the colour of
its selected characters, so the highlight carries it as `-fx-highlight-text-fill` (a text field's
name for it, `-fx-selection-text-color` here) and the view hands it to the copies. The highlight
thus covers the flow's own selected characters, and the copies show them on it in
`-fx-selection-text-color`. The pointer over text is the text
cursor (set by the view; links keep the hand). A table the selection passes over is selected
whole: its `:selected-whole` pseudo-class draws every cell and header as selected while the
table's own selection of cells stays empty; a press on a cell still selects cells. One selection at
a time across the view: the text selection or a table's cells. An inline image is one character of
its line for the selection, a block image is selected whole as a table is, and both copy as their
alt text. A selected image has a `Path` (`markdown-selection`) of its own over its picture,
placeholder or error box, half see-through (`-fx-opacity: 0.5`), so the image shows under the
selection colour. The layer of the characters around an inline image leaves the image out. An
emoji (`markdown-emoji`) is one character of its line too and copies as the character. The layer
takes it along: the highlight runs through behind it, the drawing shows again on it, and a second
highlight (`markdown-selection-over`), half see-through, lies over the drawing. The search's marks
lie behind it alone, so its colours stay.

Tables: a table is as tall as its header and all its rows, each row as tall as its tallest cell,
whose text wraps to the column's width; the view computes that height for every width, so a table
never shows a vertical bar. The mouse wheel over a table scrolls the document, as over a code
block. The columns share the view's width as a web browser lays out a table: none narrower than
its longest word, all growing evenly from there, a short column up to the width of its widest
cell on one line, the long columns taking the rest, so no column jumps while the view's width
changes; when every cell fits on one line, the columns share the width left over in proportion
to their widest cells. A table that cannot fit even at its longest words keeps that width and
scrolls sideways in a box of its own, under the theme's horizontal `ScrollBar`, which covers no
row; shift plus wheel, a touchpad's sideways swipe or the bar move it, as a code block. Each
column is aligned as its delimiter cell says (`:--` left, `:-:` centre, `--:` right), header
included. A row's `-fx-cell-size` must stay 24px or more: below 24px JavaFX gives every row
exactly that height, and wrapped text would be cut. The text in a table inside a quote turns
secondary like the quote's text; code and links keep their colours. The reader sorts by a click
on a header (the theme's sort arrow, and its sort dots when shift plus a click adds a second
column), drags headers to move columns and header edges to resize them, and shows and hides
columns through the header's menu button, which lies over the right end of the last column's
header: that header's text wraps left of it, as a sorted header's text wraps left of its arrow.
The reader selects cells as in a spreadsheet (click, drag, shift or the shortcut key plus a
click, shift plus the arrow keys, shift plus space for whole rows, the shortcut key plus A); a
selected cell looks as the theme's cell selection draws it, and since the runs have no `.text`
class, a rule under `.markdown-table .table-cell:selected` gives them the selection's text
colour, code and links included (their own colours would be hard to read on the selection). A
sort clears the selection. The shortcut key plus C copies the selected cells as tab-separated text
(the bounding rectangle over the shown columns, unselected cells empty).

Source blocks: what the view does not render (HTML blocks and indented code) appears as its
source lines in the same box as a code block, so nothing of a document disappears. Its text is a
plain `markdown-text` run in `-fx-text-color`, so it reads as source, not as code; inside a quote
it turns secondary like the quote's text. Lines keep their own indentation and lose the
container's (a list item's indentation, a quote's `>`).

Zoom bar: shown by default (`zoomBarVisibleProperty()`), hidden it is neither drawn nor laid out.
Only the percent field is in the tab order; a click on minus, plus, the chevron, the slider or
*Reset* leaves the focus where it is. When the bar is narrow, the slider shrinks from 120px to
60px, below that it is hidden, then *Reset*; the zoom group always keeps its width and is cut off
by the bar's edge only when the bar is narrower than the group. While the bar shows, the shortcut
key plus the mouse wheel over the document zooms one preset per notch, keeping the point under the
pointer, and the shortcut key plus `+`, `-` and `0` (by the character the key types on the
reader's layout, or the keypad's) zoom while the focus is in the view; the view consumes both, so
nothing scrolls and no menu accelerator with those keys fires. Hidden, the bar takes them along:
the wheel scrolls and the keys pass on. The texts (the tooltips of minus,
plus and the chevron, the *Reset* label) are properties of the view like the copy texts:
`zoomOutTextProperty()`, `zoomInTextProperty()`, `zoomLevelsTextProperty()`,
`resetZoomTextProperty()`. Its scroll pane and those of its code and source blocks keep the
theme's LCD smoothing through the theme's scroll pane skin (*Scroll panes* above).

Images: an image alone in its paragraph is a block (`markdown-image-block`), any other one sits in
its line (`markdown-image-inline`), one in a table cell is an icon and its alt text in the link's
colour (`markdown-image-cell`). An image is never larger than it was on the screen it was taken on
(one image pixel per screen pixel) and shrinks to the text's width and the visible height. The
picture itself has no frame, no background and no padding: a screenshot carries its own edges. The
placeholder and the error box are one quiet line on `-fx-code-background-color` in
`-fx-text-secondary-color`, so a document still loading or with a missing image reads calmly, and
the inline ones are small enough to keep the line's height. The open button over a block image
(`markdown-image-open`) is the code block's copy button with a fullscreen icon: the code background
masks the image under it, and it shows only while the pointer is over the image, so it never
covers the picture for good. A selected image takes the selection's highlight at half opacity
(*Selecting* above). The full size window (`markdown-image-window`) has a bar with the density and
the line of the view's zoom bar on `-fx-surface-color`, the image on `-fx-canvas-color` below it,
and a quiet note where no image can show. No new token: an image's look comes from the code
block's, the link's and the zoom bar's tokens. The texts (the open button's tooltip and the context
menu entry, the window's buttons, the notes of the boxes) are properties of the view like the copy
texts: `openImageTextProperty()`, `fitImageTextProperty()`, `actualImageSizeTextProperty()`,
`copyImageTextProperty()`, `saveImageTextProperty()`, `imageMissingTextProperty()`,
`imageUnsupportedTextProperty()`, `imageTooLargeTextProperty()`.

**Key-value editor** (`KeyValueEditor`, package `org.karthu.fx.components`) — a title, one row
per pair and an add button below, 6px apart; rows 4px apart, a row's columns 6px apart. Rules in
`base.css` under `.key-value-editor`, colours through the theme's tokens only; the text fields and
the CheckBox keep the theme's own rules.

| Style class | On | Look |
|---|---|---|
| `key-value-editor` | the editor, a `VBox` | spacing 6 |
| `key-value-title` | the title `Label` (hidden when the title is empty) | bold, `-fx-text-color` |
| `key-value-rows` | the box of all rows | spacing 4 |
| `key-value-row` | a row, an `HBox`: CheckBox, key, value, lock, delete (CheckBox and lock columns can be hidden) | spacing 6; key and value grow alike (pref width 160) |
| `key-value-row-inactive` | a row whose pair is switched off | its key and value fields at opacity 0.5, still editable; the CheckBox at full strength |
| `key-value-enabled` | a row's `CheckBox` | the theme's check box |
| `key-value-key`, `key-value-value` | a row's text fields; the value a `PasswordField` while the row is masked | the theme's text field; read-only (`:readonly`) when the editor is not editable |
| `key-value-key-missing`, `key-value-key-duplicate` | a key field: an active row with a value but no key, unless `emptyKeyAllowed`; a key another active row has too, while duplicates are forbidden (the empty key counts with `emptyKeyAllowed`) | 1px `-fx-error-border` border, also while focused; marks only, input is never refused |
| `key-value-lock` | a row's lock, a `ToggleButton` bound to the entry's masked flag, Bootstrap `UNLOCK` / `LOCK` | flat like `icon-button` (transparent, hover `-fx-hover-color`, no accent fill when selected); icon 14px in `-fx-text-secondary-color`, closed in `-fx-accent-color` |
| `key-value-delete` | a row's delete `Button`, also `icon-button`, Bootstrap `X` | icon 16px in `-fx-text-secondary-color`, `-fx-danger-text-hover-color` on hover |
| `key-value-add` | the add `Button`, Bootstrap `PLUS` | the theme's button, icon 14px in `-fx-text-color` |

**Shortcuts editor and dialog** (`ShortcutsEditor`, `ShortcutsDialog`, package `org.karthu.fx.command`) —
the user's view of a window's commands and their keys: a bar (search field, the segmented filters
*All / Modified / Conflicts*, *Reset all*), a header row naming the columns in capitals, the list of
group lines and command rows, and a footer with the counter and, in the dialog, *Cancel* and *Apply*.
Rows are 22px high (`-fx-fixed-cell-size`): the dialog's 760 × 660 shows about 18 commands in four
open groups beside two folded ones, and the list scrolls beyond.
The command column takes 55 % of the list's width in the header and in every row, and both indent
the names by 26px, so the titles stand over the columns. Rules in `base.css` under *Shortcuts
editor*, colours through the theme's tokens only, no token of its own: `-fx-surface-color` (the
editor, the dialog), `-fx-field-color` (through the list, its body), `-fx-canvas-color` (the band
of a group's line), `-fx-control-border` (the header's and footer's lines, the filters' frame, the
context mark's frame), `-fx-keycap-border` and `-fx-keycap-color` (the key caps' frame and fill),
`-fx-button-color` (the chosen filter), `-fx-text-color`, `-fx-text-secondary-color`
(the column titles, the group's count, the context mark, the field's hint, an
override's hint, the counter, the row's icons, and through the list's placeholder the empty list's
text), `-fx-text-placeholder-color` (*Not assigned*), `-fx-accent-color` (the modified dot, the
reset icon, the recording field's frame, a conflict's fix, `-fx-accent-hover-color` under the
pointer), `-fx-control-inner-background` (the recording field), `-fx-status-error` (a refused key's
reason, a conflict's key letters and hint, the counter's conflicts), `-fx-error-border` (a
conflict's key cap frames), `-fx-danger-text-hover-color` (the × under the pointer),
`-fx-hover-color` and, through the list, `-fx-selection-color` and `-fx-selection-text-color`. The key caps and the segmented filters are no public controls; their
style classes, like all the others here, are a public contract, also listed in the classes' JavaDoc:
renaming one is a breaking change.

| Style class | On | Look |
|---|---|---|
| `shortcuts-editor` | the editor, a `VBox`: bar, header, list, footer | `-fx-surface-color` |
| `shortcuts-dialog` | the dialog's content, a `VBox` around the editor | `-fx-surface-color` |
| `shortcuts-bar` | the bar, an `HBox` | padding 8, spacing 8 |
| `shortcuts-search` | the search field, a `SearchInput` (keeps `form-search-input`): filters the rows by the command's name, its group, its context's mark and its key's display text, folded as the search inputs fold | the search input's |
| `shortcuts-filter` | the segmented filters, an `HBox` of three `ToggleButton`s in one toggle group, always one of them chosen | joined: one 1px `-fx-control-border` frame, radius 3 at the ends, `-fx-text-secondary-color` text on `-fx-surface-color`, `-fx-hover-color` under the pointer |
| `shortcuts-filter-all`, `shortcuts-filter-modified`, `shortcuts-filter-conflicts` | the filters, each a `ToggleButton`: every row, the rows whose keys differ from their defaults, the rows in a conflict | the chosen one (`:selected`) bold in `-fx-text-color` on `-fx-button-color` |
| `shortcuts-reset-all` | *Reset all*, a `Button`: every key back to its default in the working copy; disabled while every key is its default | flat: transparent, bold, `-fx-hover-color` under the pointer |
| `shortcuts-header` | the header row, an `HBox` | padding `4 8 4 0`, 1px `-fx-control-border` lines above and below; its labels 11px bold `-fx-text-secondary-color` |
| `shortcuts-header-command`, `shortcuts-header-shortcut` | the column titles, `Label`s, in capitals | the command title indented 26px |
| `shortcuts-list` | the list, a `ListView` (keeps `list-view`) | cells 22px high, padding `0 8 0 0` |
| `shortcuts-no-match` | the list's placeholder, a `Label`: *No matching commands* while the search and the filter leave no row; hidden while the registry has no command | the theme's list placeholder, `-fx-text-secondary-color` |
| `shortcuts-group-row` | a group's line, a list cell | a `-fx-canvas-color` band; the list's hover and selection |
| `shortcuts-group-content` | the group line's content, an `HBox`: arrow, name, count | padding `0 0 0 8`, spacing 6 |
| `shortcuts-group-arrow` | its fold arrow, a Bootstrap `CHEVRON_DOWN` icon, `CHEVRON_RIGHT` while folded | 12px, `-fx-text-secondary-color` |
| `shortcuts-group-name`, `shortcuts-group-count` | its name and the number of its commands that show, `Label`s | the name bold, the count `-fx-text-secondary-color` |
| `shortcuts-row` | a command's row, a list cell | the list's cell, its hover and selection |
| `shortcuts-command-column` | the row's command column, an `HBox`: name, dot, mark | padding `0 8 0 26`, spacing 6 |
| `shortcuts-command-name` | the command's name, a `Label` | `-fx-text-color` |
| `shortcuts-modified-dot` | the dot after the name of a modified command, a `Region` | a 6px circle in `-fx-accent-color` |
| `shortcuts-context-mark` | the context's name after the name of a command whose key holds only in a part of the window, a `Label` | 10px, `-fx-text-secondary-color`, 1px `-fx-control-border` frame, radius 3 |
| `shortcuts-shortcut-column` | the row's shortcut column, a `StackPane` holding the key line, *Not assigned* or the recording field | left aligned, grows |
| `shortcuts-key-line` | the key line, an `HBox`: the key caps, then the hint and the fix | spacing 8 |
| `shortcuts-key-caps` | a key's caps, an `HBox` | spacing 3 |
| `shortcuts-key-cap` | one cap, a `Label`: a modifier, the key's name or the character | 11px, padding `0 5`, `-fx-keycap-color` in a 1px `-fx-keycap-border` frame, radius 3; in a conflict framed in `-fx-error-border` and lettered in `-fx-status-error` |
| `shortcuts-hint` | the hint after the key caps, a `Label`: *Also used by …* naming the other commands of a conflict, else *Overrides …* naming the commands of enclosing contexts the key overrides; shows only then | `-fx-text-secondary-color`; in a conflict `-fx-status-error`, also on the selected row; shrinks with an ellipsis |
| `shortcuts-fix` | the conflict's one-click fix after the hint, a `Hyperlink`, not focus traversable: *Remove there* takes the key from the other commands; shows only while one of them is not fixed | the theme's link, `-fx-link-color`, `-fx-accent-hover-color` under the pointer, no padding |
| `shortcuts-not-assigned` | *Not assigned*, a `Label` | `-fx-text-placeholder-color` |
| `shortcuts-row-content` | the row's content, an `HBox`: the columns and the buttons | — |
| `shortcuts-edit`, `shortcuts-remove`, `shortcuts-reset` | the pencil (Bootstrap `PENCIL`), the × (`X`) and the reset (`ARROW_COUNTERCLOCKWISE`), `Button`s beside `icon-button`, not focus traversable | icons 13px in `-fx-text-secondary-color`, the × in `-fx-danger-text-hover-color` under the pointer, the reset in `-fx-accent-color`; pencil and × on the row under the pointer and the selected row, the reset on a modified row, none on a fixed row |
| `shortcuts-recorder` | the recording field, an `HBox` in the shortcut column: the held modifiers as key caps, the message, the hint | `-fx-control-inner-background` in a 1px `-fx-accent-color` frame, radius 3, spacing 6 |
| `shortcuts-recorder-message` | *Press keys…* or a refused key's reason, a `Label` | `-fx-text-color` |
| `shortcuts-recorder-hint` | *Esc to cancel* at the field's end, a `Label` | `-fx-text-secondary-color` |
| `shortcuts-footer` | the footer, an `HBox`: counter, then the buttons | padding 8, spacing 8, a 1px `-fx-control-border` line above |
| `shortcuts-count` | the counter, an `HBox` of `Label`s | `-fx-text-secondary-color` |
| `shortcuts-count-commands`, `shortcuts-count-modified`, `shortcuts-count-conflicts`, `shortcuts-count-not-assigned` | the counter's parts | the conflicts in `-fx-status-error` while there is one |
| `shortcuts-count-separator` | the ` · ` between the parts | — |
| `shortcuts-footer-buttons` | the footer's buttons, an `HBox` at its right end | spacing 8; buttons at least 80px wide |
| `shortcuts-dialog-cancel` | the dialog's *Cancel*, a `Button`, the cancel button (Esc) | the theme's button |
| `shortcuts-dialog-apply` | the dialog's *Apply*, a `Button` beside `primary-button`, not a default button (Enter records a key) | the theme's primary button |

| Pseudo-class | On | Look |
|---|---|---|
| `:modified` | `shortcuts-row`, while the key differs from the command's default | the modified dot and the reset button show |
| `:not-assigned` | `shortcuts-row`, while the command has no key | *Not assigned* in place of the key caps |
| `:fixed` | `shortcuts-row` of a fixed command | no pencil, × or reset |
| `:recording` | `shortcuts-row`, while it records a new key | the recording field in place of the key caps, no buttons |
| `:conflict` | `shortcuts-row`, while another command of the same context, fixed or not, has its key | the key caps and *Also used by …* in `-fx-status-error`, the fix while one of the others is not fixed |
| `:override` | `shortcuts-row`, while a command of an enclosing context (the window, or a part whose node is an ancestor of this part's) has its key | *Overrides …* muted, unless the row is in a conflict too, whose hint it then shows |
| `:conflict` | `shortcuts-count-conflicts`, while there is a conflict | the number in `-fx-status-error` |
| `:collapsed` | `shortcuts-group-row`, while the group is folded; while a search is on, every group with a match is open unless folded in that search | the arrow points right; the group's rows are not in the list |
| `:refused` | `shortcuts-recorder`, while it shows why the last key was refused | the message in `-fx-status-error` |
| `:selected`, `:hover` | `shortcuts-row`, `shortcuts-group-row` (the list cell's own) | the list's selection and hover; the row's pencil and × show |

**Side bar and navigation tree** (`SideBar`, `SideBarTab`, `SideBarAction`, `NavigationTree`,
package `org.karthu.fx.sidebar`) — a side bar at the window's left or right edge, like the tool
window bar of an IDE: a narrow stripe of icon buttons, one per tab and, at its foot below the tabs,
one per action that runs an action of the application, and, while a tab is open, its panel beside
the application's content, a header row over the tab's content, with a resize edge on the panel's
inner side. The panel lies beside the content and makes it narrower, never over it, and opens and
closes at once, without animation. On the right (`:right`) the stripe, the panel and the edge are
mirrored. A navigation tree is the ready-made content of a tab: a search field over the full width
and a tree without border or background of its own, so it lies on the panel. Rules in `base.css`
under *Side bar* and *Navigation tree*, colours through the theme's tokens only, no token of its
own: `-fx-surface-color` (the stripe, the panel, the resize edge), `-fx-control-border` (the
stripe's line towards the panel, the edge's line towards the content), `-fx-hover-color` (a stripe
button, a tab's or an action's, and a tree row under the pointer), `-fx-button-color` and
`-fx-button-hover-color` (the open tab's stripe button), `-fx-accent-color` (the open tab's icon, a
tab's badge, the selected row's bar, icon and text), `-fx-accent-text-color` (the badge's count),
`-fx-selection-color` (the selected row), `-fx-text-color` (the title, an icon under the pointer,
the entries' text) and `-fx-text-secondary-color` (the icons at rest, an action's too, the
disclosure arrows, the placeholder and *No matches*). The style classes are a public contract, also
listed in the classes' JavaDoc: renaming one is a breaking change.

The header follows the toolbar rule of IntelliJ's tool windows: left to right, actions first (the
tab's own buttons, such as *New*), view options next (the content's buttons, *Expand All* and
*Collapse All* of a navigation tree), settings last (the three-dot menu, which holds the tab's and
the content's further items and, below a separator, *Hide*), then the hide button. Icon buttons
only, no separators between them. A button goes into the header only when more than 5 % of the
users need it; everything else is an item of the menu, which a right click on the header or on a
stripe button opens too. A side bar whose menus hold only *Hide* leaves the menu button out
(`menuButtonVisible`); the menu stays on a right click.

| Style class | On | Look |
|---|---|---|
| `side-bar` | the side bar, an `HBox`: the stripe, the panel and the resize edge, the panel's inner side towards the content | no look of its own; `:left` or `:right`, its side |
| `side-bar-stripe` | the stripe at the window's edge, a `VBox` of the tabs' buttons and, at its foot, the actions' | `-fx-surface-color`, padding 4, 4px between the buttons, a 1px `-fx-control-border` line towards the panel (on its right on the left side, on its left on the right side) |
| `side-bar-tab` | a tab's stripe button, a `ToggleButton` with the tab's icon only, the title as tooltip and accessible text, followed by the text of the badge's whole count while the tab shows one (*Chats, 3 new*), the tooltip with the key of the tab's command once the commands are registered (*Files (Alt+1)*); not focus traversable; `:selected` while its tab is open | flat like the key-value editor's lock: 28 x 28, radius 3, no frame, transparent, `-fx-hover-color` under the pointer, hand cursor; icon 16px in `-fx-text-secondary-color`, `-fx-text-color` under the pointer; `:selected` the icon in `-fx-accent-color` on `-fx-button-color` (`-fx-button-hover-color` under the pointer). Collapsed, no button is selected |
| `side-bar-badge` | a tab's badge, a `Label` inside its stripe button, on the button's top right corner over the icon, placed in code; shown while the tab's count is positive, a count above 99 as *99+*; the button keeps its size | 9px bold `-fx-accent-text-color` on `-fx-accent-color`, at least 14 x 14 and 14 high, radius 7, padding `0 3`, centred: round for one figure, wider for two and *99+*; the same in every state of the button |
| `side-bar-action` | an action's button, a `Button` with the action's icon only, at the stripe's foot below the tabs' buttons, the text as tooltip and accessible text, the tooltip with the key of the action's command (*Lock (Ctrl+L)*); not focus traversable; never selected; disabled while the action's command is; a hidden action has none | as a tab's stripe button at rest: 28 x 28, radius 3, no frame, transparent, `-fx-hover-color` under the pointer, hand cursor; icon 16px in `-fx-text-secondary-color`, `-fx-text-color` under the pointer; disabled at the theme's half opacity of a disabled button |
| `side-bar-panel` | the open tab's panel, a `VBox` of the header and the content, as wide as the content width (260px by default) | `-fx-surface-color` |
| `side-bar-header` | the header row, an `HBox`: the title, the tab's buttons, the content's buttons, the menu button, the hide button | padding `4 4 4 8`, 2px between its parts, centred vertically |
| `side-bar-title` | the tab's title, a `Label` that takes the room left of the buttons | 13px, regular weight, `-fx-text-color` |
| `side-bar-menu-button` | the three-dot menu button, a `Button` beside `icon-button`, Bootstrap `THREE_DOTS_VERTICAL`, tooltip *More*; left out of the header while `menuButtonVisible` is false | the theme's icon button; icon 14px in `-fx-text-secondary-color`, `-fx-text-color` under the pointer, as every `icon-button` of the header, the tab's and the content's included |
| `side-bar-hide-button` | the hide button, a `Button` beside `icon-button`, Bootstrap `DASH`, tooltip *Hide*, with the key of *Hide Side Bar* once the commands are registered (*Hide (Shift+Escape)*) | as the menu button |
| `side-bar-menu` | the menu, a `ContextMenu` (keeps `context-menu`): the tab's items, the content's, a separator and *Hide* | the theme's context menu |
| `side-bar-hide-item` | the menu's *Hide*, a `MenuItem`; disabled in the menu of a tab that is not open | the theme's menu item |
| `side-bar-content` | the holder of the open tab's content, a `StackPane` that fills the panel below the header | no look of its own |
| `side-bar-resize-edge` | the resize edge on the panel's inner side, a `Region` 5px wide (set in code, so it has its grip without the theme), shown with the panel; horizontal resize cursor | `-fx-surface-color`, continuing the panel, with a 1px `-fx-control-border` line towards the content |
| `navigation-tree` | the navigation tree, a `VBox`: the search bar over the tree area | transparent; its `TreeView` without border, background or padding |
| `navigation-tree-search-bar` | the holder of the search field, a `StackPane`, the tree's first child | padding `4 8 6 8` |
| `navigation-tree-search` | the search field, a `SearchInput` (keeps its own classes) | the search input's |
| `navigation-tree-area` | the area of the tree view, the placeholder and *No matches*, a `StackPane` | no look of its own |
| `navigation-tree-entry` | what the default cell shows, an `HBox` of the icon and the text | 8px between icon and text; the row (a `tree-cell`) padding `6 12 6 8`, 13px, transparent, `-fx-hover-color` under the pointer, its disclosure arrow `-fx-text-secondary-color`; the selected row `-fx-selection-color` with a 2px `-fx-accent-color` bar on its left |
| `navigation-tree-icon` | an entry's icon, a `FontIcon`; none where the icon function gives none | 14px, `-fx-text-secondary-color`; on the selected row `-fx-accent-color` |
| `navigation-tree-text` | an entry's text, a highlight node of the search field, a `TextFlow` beside `search-highlight`, whose runs carry `search-text` and, marked, `search-match` | the search highlight's: the text in `-fx-text-color`, a mark bold in `-fx-accent-color`; on the selected row the text bold in `-fx-accent-color` and a mark underlined |
| `navigation-tree-placeholder` | the holder of the application's placeholder for an empty tree, a `StackPane` at the top of the tree area | padding `16 12 0 12`; a `Label` in it 13px in `-fx-text-secondary-color` |
| `navigation-tree-no-matches` | *No matches*, a `Label` at the top of the tree area while the search finds no entry | padding `16 12 0 12`, 13px, `-fx-text-secondary-color` |
| `navigation-tree-expand-all`, `navigation-tree-collapse-all` | *Expand All* and *Collapse All*, the tree's header buttons, `Button`s beside `icon-button`, Bootstrap `ARROWS_EXPAND` and `ARROWS_COLLAPSE`, wherever a side bar or the application places them | icon 14px in `-fx-text-secondary-color`, `-fx-text-color` under the pointer |

| Pseudo-class | On | Look |
|---|---|---|
| `:left`, `:right` | `side-bar`, its side | the stripe's line and the resize edge's line face the panel and the content on that side |
| `:selected` | `side-bar-tab`, while its tab is open | the icon in `-fx-accent-color` on `-fx-button-color` |

A header button of the application's own is an `icon-button` with a Bootstrap icon and a tooltip,
in a tab's `getHeaderButtons()` or a content's `SideBarContent.getHeaderButtons()`: it takes the
header's look without a rule of its own.

**Chat list and chat view** (`ChatList`, `ChatView`, package `org.karthu.fx.chat`) — a chat in two
components on one model. The list is the reader's conversations on a navigation tree, made to lie
in a side bar's tab: a row per room with its avatar, its title and the unread count as a badge,
folders as rows of their own with their icon, the name in bold and the unread sum, the tree's
search field above, and the reader with *Show me online* at the bottom, above a divider. The view
is one conversation on the surface: the header on the raised colour with a divider below, the
messages as cards in a virtual list without frame, selection or hover, and the input below them,
with the connection's notice above it while the connection is not there. A card holds the
author's avatar, a line of the display name (bold) and the time (secondary), and the bubble with
the text rendered as Markdown: others' cards on the left, their bubble on the raised colour in a
1px frame, the reader's own on the right, their bubble on the accent's tint without frame. A
bubble is as wide as its text needs, at most 72 % of the view's width, 94 % for a message with a
code block (set in code); a deleted or unreadable message shows a dashed frame without fill. An
avatar is a circle in one of eight colours, chosen by the person's id, with the initials in white;
a group's is the group symbol on the accent's tint. A presence dot is filled in the status colour
while its person is online and a hollow ring while not. Rules in `base.css` under *Chat list* and
*Chat view*. The avatars' colours are tokens of their own (section 2, *Chat*):
`-fx-chat-avatar-1-color` to `-fx-chat-avatar-8-color` (the circles) and
`-fx-chat-avatar-text-color` (the initials), the same in both schemes; a colour the person chose
fills her circle instead, with the initials in `-fx-chat-avatar-on-light-text-color` or
`-fx-chat-avatar-on-dark-text-color`; the avatars' colours also fill the stripe of a reply's quote
by its original's author; the reactions' icons are `-fx-chat-reaction-heart-color` and
`-fx-chat-reaction-thumbs-color`, the text of a reply's quote and of the reply bar
`-fx-chat-quote-text-color`. Every other colour is a theme token: `-fx-surface-color` (the
view, the input, the tab *Files*, the drop frame, the ring of the list's presence dots, the ring of
the avatars of who is typing), `-fx-raised-color` (the header, the search bar, others' bubbles, the
ring of the header's presence dots, the bubble of the dots of who is typing, the bar beside a
bubble), `-fx-shadow-color` (the bar beside a bubble),
`-fx-row-divider-color` (the lines below the header and the search bar and above the reader in the
list), `-fx-control-border` (a bubble's frame, also of the dots of who is typing, a placeholder's
dashed frame, the frame of the switch *Text* / *Code*, a reaction's chip, the bar beside a bubble,
the line above the reply bar and above the bar of the important messages, the stripe of a quote
without its original), `-fx-accent-tint-color` (the bar of the important messages,
the reader's bubbles, a group's circle, the reader's reaction chip and its button in the bar
beside a bubble), `-fx-accent-color` (the frame of a bubble that flashes after a jump to it, the
stripe of the bar of the important messages and the frame of its message with the keyboard focus, the
reply bar's icon, the reader's reaction chip's frame, the unread badges, a group's symbol, the
rules of *New messages*, the shown tab's bar, the send button, a file's icon, a group's icon, a tile's icon,
the drop frame, where a dragged row would go, the frame of the card with the keyboard focus, the
settings and paperclip icons under the pointer),
`-fx-accent-hover-color` (the send button under the pointer), `-fx-accent-text-color` (a badge's
count, the send icon), `-fx-accent-tint-text-color` (the count of the reader's reaction chip, the
icon of an important message's sign and of its mark in the bar beside a bubble, of the bar of the
important messages and of their sign in the list),
`-fx-link-color` (*New messages*, the reply bar's *Reply to Anna*), `-fx-status-normal` (a
presence dot while online, the mark of a tile that is done), `-fx-status-paused` (a transfer that waits for the
connection), `-fx-status-error` (why a text or a file was not sent, or a file not saved, a group's
files not sent, a tile of a file that failed or was cancelled), `-fx-danger-border` (an upload that
was not sent), `-fx-danger-text-hover-color` (the trash under the pointer), `-fx-warning-bg` and
`-fx-warning-text` (the connection notice; the mark *Not verified* in `-fx-warning-text`),
`-fx-markdown-search-current-color` and `-fx-markdown-search-current-text-color` (a file's name, on
a card or a tile, that holds the search's current hit), `-fx-canvas-color` (a file's tile in a
group's card, a reply's quote, the reply bar), `-fx-code-background-color` (a revealed secret's
box), `-fx-hover-color` (a folder's row a drop would go into, a side of the switch under the
pointer, a quote under the pointer), `-fx-button-color` (the switch's
chosen side), `-fx-selection-text-color` (a selected row of the files' table), `-fx-text-color` and
`-fx-text-secondary-color` (among others, the text and the dots of who is typing in a group, the
icons of a quote and of the reply bar, ↩ in the bar beside a bubble). The
labels in the list's cells set the fill of their `.text`, since the theme's rule for every text of a
list cell would win over their text fill. The style classes and pseudo-classes are a public
contract, also listed in the classes' JavaDoc: renaming one is a breaking change.

The list, beside the navigation tree's own classes:

| Style class | On | Look |
|---|---|---|
| `chat-list` | the list, a `VBox`: the navigation tree, then the reader at the bottom | no look of its own; it lies on the side bar's panel |
| `chat-list-tree` | its navigation tree, a `NavigationTree` (keeps the tree's classes), which grows | the navigation tree's; a row (a `tree-cell`) with padding `4 12 4 8` instead of the tree's `6 12 6 8` |
| `chat-list-row` | what a room's row shows, an `HBox`: the picture, the title, the sign of important messages, the mark, the unread badge at the end | spacing 8 |
| `chat-list-picture` | the avatar with its presence dot at the bottom right, a `StackPane`, in a room's row (the dot for a direct conversation only) and in `chat-me` | no look of its own |
| `chat-list-title` | a room's title or a folder's name, a highlight node of the search field on one line, inside a `navigation-tree-text` region that cuts a title too long for the row after its last whole character, the ellipsis after it, and the cell's tooltip then the whole title | the navigation tree's text; a folder's name bold |
| `chat-list-title-ellipsis` | the ellipsis after a cut title, a `search-highlight` of its own | as the title: the navigation tree's text, a folder's bold |
| `chat-list-important` | the sign of important messages that wait for the reader, beside the title of a room that holds one and of a folded folder with such a room, Bootstrap `EXCLAMATION_CIRCLE_FILL`; *Important messages* is the cell's tooltip, below the whole title of a cut one, and part of the row's accessible text | 13px `-fx-accent-tint-text-color`, `-fx-text-color` on the selected row |
| `chat-list-mark` | a room's mark after its title and the sign, the host's word for the room's state (*Invitation*, *Removed*), a `Label`, shown while the room has one | 10.5px bold `-fx-text-secondary-color`, 1px `-fx-control-border` frame, radius 9, padding `0 6` |
| `chat-unread` | the badge of a room's unread count or a folder's unread sum, a `Label`, shown while positive | 11px bold `-fx-accent-text-color` on `-fx-accent-color`, radius 9, padding `1 6`, never narrower than its count, centred |
| `chat-list-folder` | what a folder's row shows, an `HBox`: the icon, the name, the sign of important messages while it is folded, the unread sum | spacing 8 |
| `chat-list-folder-icon` | a folder's icon, Bootstrap `FOLDER`, `FOLDER2_OPEN` while unfolded, also `navigation-tree-icon` | the navigation tree's icon: 14px `-fx-text-secondary-color`, `-fx-accent-color` on the selected row |
| `chat-drop-before`, `chat-drop-into` | on the row, the `tree-cell`, a dragged row would go before or into | before: a 2px `-fx-accent-color` line along the row's top; into: a 1px `-fx-accent-color` frame around the row on `-fx-hover-color` |
| `chat-drop-end` | on the tree view while a dragged row would go to the end of the top level | a 1px `-fx-accent-color` frame around the rows |
| `chat-new-folder` | the folder button, the first header button, a `Button` beside `icon-button`, Bootstrap `FOLDER_PLUS`, not focus traversable | icon 14px in `-fx-text-secondary-color`, `-fx-text-color` under the pointer, as the tree's *Expand all* and *Collapse all*, also outside a side bar's header |
| `chat-list-menu` | the rows' context menu, a `ContextMenu` | the theme's context menu |
| `chat-new-room` | the button *New room*, the last header button, a `Button` beside `icon-button`, Bootstrap `PENCIL_SQUARE`, not focus traversable; shown while the list has `onNewRoom` | as `chat-new-folder` |
| `chat-new-room-dialog` | the dialog of a new room, a `chat-persons-dialog`: the name field and the persons to invite, *Cancel* and *Create* | the persons dialog's |
| `chat-me` | the reader at the bottom, an `HBox`: the picture, the names, the switch | padding `10 12`, spacing 10, a 1px `-fx-row-divider-color` line above; the initials 12px |
| `chat-me-names` | the reader's name over the switch's label, a `VBox` | spacing 1 |
| `chat-me-name` | the reader's display name, a `Label` | 13px bold `-fx-text-color` |
| `chat-show-me-online` | *Show me online*, the switch's `Label` | 11.5px `-fx-text-secondary-color` |
| `chat-online-switch` | the switch, a `ToggleSwitch`; disabled while the connection is not there or the reader is not known | the theme's toggle switch |

Avatars and presence dots, in both components; their sizes are set in code:

| Style class | On | Look |
|---|---|---|
| `chat-avatar` | an avatar, a `StackPane` of the circle, the initials and the group symbol: 28px in a list's row, 32px in `chat-me` and on a card, 36px in the header, 22px in the bubble of who is typing | no look of its own |
| `chat-avatar-1` … `chat-avatar-8` | on a person's avatar, the colour chosen by the person's id | the circle in `-fx-chat-avatar-1-color` … `-fx-chat-avatar-8-color` |
| `chat-avatar-chosen` | on a person's avatar in a colour the person chose, in place of `chat-avatar-1` … `chat-avatar-8`; `:light` while that colour is light | the circle in the chosen colour, set inline; the initials `-fx-chat-avatar-on-dark-text-color`, `-fx-chat-avatar-on-light-text-color` while `:light` |
| `chat-avatar-group` | on a group's avatar | the circle in `-fx-accent-tint-color`, the symbol 16px in `-fx-accent-color`, 14px in the list |
| `chat-avatar-circle` | the circle, a `Circle` | filled by the avatar's colour class, or inline in a chosen colour |
| `chat-initials` | the initials of the display name, a `Label` | bold `-fx-chat-avatar-text-color`: 11px in the list's rows, 12px in `chat-me` and in the view |
| `chat-avatar-icon` | the group symbol, Bootstrap `PEOPLE_FILL`, shown on a group's avatar only | see `chat-avatar-group` |
| `chat-presence` | a presence dot, a `Region`: 10px on the list's avatars, 12px on the header's, 8px before a member's name in the header | radius 20; on an avatar a hollow `-fx-text-secondary-color` ring inside a 2px ring of what it lies on, `-fx-surface-color` in the list, `-fx-raised-color` in the header; before a member's name a 1.5px hollow ring alone |

The view and its header:

| Style class | On | Look |
|---|---|---|
| `chat-view` | the view, a `StackPane` | `-fx-surface-color` |
| `chat-no-room` | *Choose a conversation*, a `Label` in the middle while no room is open | 14px `-fx-text-secondary-color` |
| `chat-room` | the open room, a `BorderPane`: the header, below it the conversation (the search bar, the list) or the tab *Files* | no look of its own |
| `chat-header` | the header, an `HBox`: the picture, the names, which take the room between, the tabs and the settings button at the end | padding `10 16`, spacing 10, `-fx-raised-color`, a 1px `-fx-row-divider-color` line below |
| `chat-header-picture` | the room's avatar with, for a direct conversation, the presence dot at its bottom right, a `StackPane` | no look of its own |
| `chat-header-names` | the title and the line under it, a `VBox` that takes the room between the picture and the tabs; a title too long for it is cut | spacing 2 |
| `chat-title` | the room's title, a `Label` | 15px bold `-fx-text-color` |
| `chat-subtitle` | the line under the title, a `Label`: *Online* or *Offline* for a direct conversation, *Only you* for the personal one | 11.5px `-fx-text-secondary-color`, 4px between text and dots |
| `chat-members` | a group's members besides the reader, a `Label` whose graphic is the member line, every name in its tooltip | no look of its own |
| `chat-member-line` | the member line, an `HBox`: up to three names, else the first two and `chat-more-members` | spacing 6 |
| `chat-member` | a member's name, a `Label` with the presence dot as its graphic | 11.5px `-fx-text-secondary-color`, 4px between dot and name |
| `chat-more-members` | *and 4 more*, a `Label` | 11.5px `-fx-text-secondary-color` |
| `chat-tabs` | the tabs at a fixed place at the header's end, beside the settings button, an `HBox` | spacing 4, 12px in from the names |
| `chat-tab` | a tab, a `ToggleButton` with its text, the key of its command in the tooltip once the commands are registered (*Files (Ctrl+Shift+2)*); `:selected` while it is shown | plain text in `-fx-text-secondary-color`, `-fx-text-color` under the pointer, no frame, no radius, padding `4 10 3 10`, a transparent 3px bar below; `:selected` bold `-fx-text-color` on a `-fx-accent-color` bar |
| `chat-tab-chat`, `chat-tab-files` | the tabs *Chat* and *Files* | no look of their own |
| `chat-settings-button` | the settings button at the header's end, a `Button` beside `icon-button`, tooltip *Chat settings*, not focus traversable; shown while the view has `onSave` or the open room has member lines or room actions | the theme's icon button |
| `chat-settings-icon` | its icon, Bootstrap `GEAR` | 16px `-fx-text-secondary-color`, `-fx-accent-color` under the pointer |
| `chat-ring-button` | the bell before the settings button, a `Button` beside `icon-button`, tooltip and accessible text *Ring*, not focus traversable; shown while the view has `onRing` and a room is open, enabled while the view may send; `:ringing` while the reader's ring runs in the room, then read *End ring* | the theme's icon button |
| `chat-ring-graphic` | its graphic, a `StackPane` of the icon and the stroke | no look of its own |
| `chat-ring-icon` | its icon, Bootstrap `BELL` | 16px `-fx-text-secondary-color`, `-fx-accent-color` under the pointer and while `:ringing` |
| `chat-ring-cross` | the stroke across the bell while it is `:ringing`, a `Line` from top left to bottom right (the icons have no crossed bell) | 1.6px `-fx-accent-color`, round caps |

The messages and the search:

| Style class | On | Look |
|---|---|---|
| `chat-messages` | the list of the messages, a `ListView` (keeps `list-view`) | `-fx-surface-color`, no frame, no padding, also focused; at least 64 high, a message of one line, which the view keeps in sight at its least height; its cells transparent, without padding, also under the pointer and focused |
| `chat-message-cell` | a row of the list, a `ListCell`, a message's, a ring's or, among the messages by time, a line's, an arriving file's, an upload's or a group's of files sent together: the older row on the first, the unread line where it applies, the card; never `:selected` | no look of its own; in the focused list the card of the focused row in a 1px `-fx-accent-color` frame, radius 6 |
| `chat-message-menu` | the context menu of the cards, of a group's card and of its tiles, the list's `ContextMenu`, also from the menu key at a row out of view: for a message *Reply*, the reactions, *Mark as important* or *Remove important mark*, *Copy text*, for a secret *Copy secret*, *Delete*; for a group *Show all files*, *Save all...*, *Cancel all*, *Retry the files not sent*, *Mark as important* or *Remove important mark*, *Delete all*; for a tile its file's actions, the group's mark and *Delete* | the theme's context menu |
| `chat-older` | the row above the list's first row, whatever it is (the oldest loaded message, a group's card, a line, an arriving file or an upload), and in an empty list, an `HBox`, centred: *Loading older messages ...*, *Could not load older messages* with *Try again*, or *This is the start of the conversation* | padding `10 16 6 16`, spacing 10 |
| `chat-older-text` | the row's text, a `Label` | 11.5px `-fx-text-secondary-color`; italic while `:loading`, `-fx-status-error` while `:failed`, bold at `:start` |
| `chat-older-retry` | *Try again*, a `Button`, shown while the row is `:failed` | the theme's button |
| `chat-line` | a line of the room's history between the messages by its time (who joined, who renamed the room), an `HBox`, centred, without avatar or author, with no context menu | padding `6 16`, spacing 8 |
| `chat-line-text` | the line's text, the host's, a `Label` that wraps, the line's note in its tooltip | 11.5px `-fx-text-secondary-color`, centred |
| `chat-line-time` | the line's time, as a card's time, a `Label`, the line's note in its tooltip | 11px `-fx-text-secondary-color` |
| `chat-ring-line` | a ring between the messages, a message whose content is a `ChatContent.Ring`, an `HBox`, centred, without avatar, author or bubble; its context menu *Delete* alone for the reader's own ring, none for another's | padding `6 16`, spacing 8 |
| `chat-ring-line-icon` | its bell, Bootstrap `BELL` | 12px `-fx-text-secondary-color` |
| `chat-ring-line-text` | who rang, *Anna rang* or *You rang*, a `Label` | 11.5px `-fx-text-color` |
| `chat-ring-line-time` | the ring's time, as a card's time, a `Label` | 11px `-fx-text-secondary-color` |
| `chat-ring-line-answers` | the answers in the order of the message's ring answers, each after a dot, the first too, *· Ben is coming · You: not now*, a `Label` that wraps, shown while there is one to show | 11px `-fx-text-secondary-color` |
| `chat-unread-line` | the line *New messages* above the first unread message, or the card of the group of files that holds it, a group counted as one message, an `HBox` | padding `8 16 2 16`, spacing 10 |
| `chat-unread-text` | *New messages*, a `Label` between the rules | 11px bold `-fx-link-color` |
| `chat-unread-rule` | a rule on either side, a `Region` that grows | 1px high, `-fx-accent-color` |
| `chat-search` | the search's bar above the list, an `HBox`, shown while the search is open | padding `6 16`, spacing 8, `-fx-raised-color`, a 1px `-fx-row-divider-color` line below |
| `chat-search-field` | the search field, a `SearchInput` (keeps its own classes), at most 420 wide (set in code) | the search input's |
| `chat-search-count` | its counter (*3 of 12*), a `Label`, an own control of the field, also `form-search-count`; `:no-match` without hits | the search input's counter |
| `chat-search-older-match`, `chat-search-newer-match` | its arrows, Bootstrap `CHEVRON_UP` and `CHEVRON_DOWN`, own controls of the field with the look of its icons; disabled without hits | the search input's trailing icons |
| `chat-search-status` | the line beside the field, a `Label`: *Searching older messages ...*, why a page failed, or that it searched to the start | 11.5px `-fx-text-secondary-color` |
| `chat-search-older`, `chat-search-stop` | *Search older messages* and *Stop*, `Button`s, each shown while it has something to do | the theme's button |
| `chat-search-close` | the close button, a `Button` beside `icon-button`, Bootstrap `X`, not focus traversable | the theme's icon button |

Who is typing in a group or a direct conversation, below the list (`ChatRoom.getTyping()`):

| Style class | On | Look |
|---|---|---|
| `chat-typing` | the bubble of who is typing, an `HBox` between the list and the input, laid out like an arriving message on the others' side, shown while the open room's list holds a writer besides the reader; its accessible text is what it says | padding `4 16 6 16`, spacing 8 |
| `chat-typing-avatars` | the avatars of the first three writers, an `HBox` | spacing -6: they overlap |
| `chat-typing-avatar` | a writer's avatar, also `chat-avatar`, 22px | its circle with a 1.5px ring of `-fx-surface-color` inside, the initials 10px |
| `chat-typing-bubble` | the bubble of the dots, a `StackPane` | a 1px `-fx-control-border` frame on `-fx-raised-color`, radius 12, padding `8 12` |
| `chat-typing-dots` | the three dots in the bubble, an `HBox` of `Circle`s of radius 2.6 with 3px between them, which pulse one after the other every 180 ms while they show: one lifted by 2px, it and the next at full opacity, the third at 0.35 (set in code) | no look of its own |
| `chat-typing-dot` | a dot, a `Circle` | `-fx-text-secondary-color` |
| `chat-typing-text` | *Anna is typing*, *Anna and Ben are typing*, *Anna, Ben and Carl are typing*, *Several people are typing*, a `Label` | 11.5px italic `-fx-text-secondary-color` |

The cards:

| Style class | On | Look |
|---|---|---|
| `chat-card` | a message's card, a `Region`: the avatar (left, or right while `:own`), and beside it the card's line over the bubble, with the trash beside the reader's bubble | padding `6 16` |
| `chat-card-header` | the card's line, an `HBox`: the name, the time, the note's icon, the mark *Not verified* | spacing 8 |
| `chat-name` | the author's display name, a `Label`, the display name and below it the person name in its tooltip | 12px bold `-fx-text-color` |
| `chat-time` | the time, with the date for a message of another day, a `Label` | 11px `-fx-text-secondary-color` |
| `chat-note-icon` | the sign beside the time that the message has a note of the application's, a `Label` with Bootstrap `INFO_CIRCLE`, the note in its tooltip and its accessible help; shown while the message has a note that is not blank | its icon 12px `-fx-text-secondary-color` |
| `chat-not-verified` | *Not verified*, a `Label` with the icon, the verification note and the message's note in its tooltip; shown while the message is not verified | 11px bold `-fx-warning-text`, 4px between icon and text |
| `chat-not-verified-icon` | its icon, Bootstrap `SHIELD_EXCLAMATION` | 12px `-fx-warning-text` |
| `chat-bubble` | the bubble, a `StackPane` holding the text, a secret under its label, a file's card with the text under it, each under the quote when the message is a reply and over the reactions' chips when the message has any, or the placeholder; `:placeholder` while it shows the placeholder | a 1px `-fx-control-border` frame on `-fx-raised-color`, radius 8; in an `:own` card `-fx-accent-tint-color` without frame, radius 8 |
| `chat-text` | the message's text, or a secret's label as plain text on one line, a `MarkdownView` as high as its text, without zoom bar | transparent, no padding; its document padding `7 10`, spacing 6 |
| `chat-placeholder` | the placeholder of a deleted or unreadable message, a `Label` with the icon | italic `-fx-text-secondary-color`, 6px between icon and text |
| `chat-placeholder-icon` | its icon, Bootstrap `TRASH` for a deleted message, `LOCK` for an unreadable one | 13px `-fx-text-secondary-color` |
| `chat-quote` | the quote of the message a reply answers, at the top of its bubble above the content, an `HBox` of the stripe, the name and the text, at most 340px wide by its own text (set in code); its accessible text *Reply to Anna: ...*; shown while the message is a reply and shows its content; a click on it jumps to the original | `-fx-canvas-color`, radius 5, padding `4 8 5 0`, spacing 7, the hand; under the pointer `-fx-hover-color` over it; 8px from the bubble's edges above and beside it (set in code) |
| `chat-quote-stripe` | the stripe at the quote's left, a `Region`, also `chat-quote-stripe-1` to `chat-quote-stripe-8` for the original author's colour, as the avatar's; a chosen colour in its inline style | 3px wide, radius `5 0 0 5`; `-fx-chat-avatar-1-color` to `-fx-chat-avatar-8-color`; `-fx-control-border` while the view has no original |
| `chat-quote-name` | the original author's display name, a `Label`; not shown without an original | 11.5px bold `-fx-text-color` |
| `chat-quote-text` | up to two lines of the original, a `Label` whose text is a `TextFlow` of runs (`text`) with `markdown-emoji` between them, cut off with an ellipsis, never within an emoji: a text without its marks, the first lines of a code block, a secret's label, a file's name, *Message deleted*, the unreadable placeholder, *Reply to an older message* or *Message not found* | 11.5px `-fx-chat-quote-text-color`, 5px between icon and text |
| `chat-quote-icon` | its icon, Bootstrap `LOCK` for a secret or an unreadable original, a file's type's icon as on a file's card | 12px `-fx-text-secondary-color` |
| `chat-reactions` | the row of a message's reactions in its bubble below the content, at the start of a line of its own, an `HBox`: a chip per reaction at least one person gave, heart, thumbs up, thumbs down; none on a deleted or unreadable message, a group of files or in the personal conversation | spacing 4, padding `0 8 7 8` |
| `chat-reaction` | a reaction's chip, a `Button` of the icon and the count, not focus traversable; its tooltip names the reaction and who gave it, *you* first, at most ten names, then *and 3 more*; its accessible text *Heart, 2: you and Anna*; `:mine` for the reader's reaction; `:offered` while the message offers reacting and the view has `onReact`, when a click gives the reader the reaction or takes back their own and the tooltip says so in a second line, *Click to add yours* or *Click to take yours back* | a 1px `-fx-control-border` frame on `-fx-surface-color`, radius 10, padding `1 7 1 6`, at least 20px high, 4px between icon and count, both centred on the chip's height (set in code), the default pointer; `:mine` a 1px `-fx-accent-color` frame on `-fx-accent-tint-color`; `:offered` the hand, and under the pointer a `-fx-text-secondary-color` frame, the reader's own unchanged |
| `chat-reaction-icon` | its icon, Bootstrap `HEART_FILL` (also `chat-reaction-heart`), `HAND_THUMBS_UP_FILL` (`chat-reaction-thumbs-up`) or `HAND_THUMBS_DOWN_FILL` (`chat-reaction-thumbs-down`) | 12px; `-fx-chat-reaction-heart-color`, the thumbs `-fx-chat-reaction-thumbs-color` |
| `chat-reaction-count` | how many people gave the reaction, a `Label` | 11px `-fx-text-color`; `:mine` bold `-fx-accent-tint-text-color` |
| `chat-important` | the sign of an important message in its bubble below the content and the chips, a `Label` of the exclamation sign and *Important · Read by 2 of 4*, *Important · Read* or *Important*; its tooltip names who read the message and who did not yet, *You* first; also of a group of files, below its tiles; none at a deleted or unreadable message or in the personal conversation | 11px bold `-fx-text-color`, 5px between icon and text, padding `0 10 7 10`, in a group's card 0 |
| `chat-important-icon` | its icon, Bootstrap `EXCLAMATION_CIRCLE_FILL` | 12px `-fx-accent-tint-text-color` |
| `chat-delete-button` | the trash beside the reader's bubble, a `Button` beside `icon-button`, Bootstrap `TRASH`, tooltip *Delete for everyone* over *Shift+click deletes without asking.*, not focus traversable; shown while the pointer is on the card or the card has the keyboard focus, and the view has `onDelete`. Beside a group's card of the reader's with a message not deleted too, tooltip *Delete all*, which always asks | icon 14px `-fx-text-secondary-color`, `-fx-danger-text-hover-color` under the pointer |
| `chat-message-bar` | the bar beside a message's bubble, an `HBox` of a button per action the message offers, shown while the pointer is on the card or the card has the keyboard focus and it holds a button; beside the bubble towards the middle of the list, on the reader's own card beyond the trash, else above the bubble's corner on the middle side, overlapping the bubble by 4px, moved towards the middle until it leaves the header line's name and time free, or at its bottom corner where the list cuts the place above off or the card has no room beside the name and time; it covers the rows around it, its row drawn over theirs while it shows | a 1px `-fx-control-border` frame on `-fx-raised-color`, radius 8, padding 2, spacing 1, the popups' shadow (`-fx-shadow-color`, gaussian 6, 1px down); 6px from the bubble, 4px from the trash, centred on the bubble's first line (set in code) |
| `chat-message-bar-button` | a button of the bar, a `Button` beside `icon-button`, not focus traversable, its tooltip and accessible text the action's name: *Reply* first, with Bootstrap `REPLY` (`chat-message-bar-reply-icon`), while the view has `onReply`, then *Heart*, *Thumbs up*, *Thumbs down* with the reaction's icon (`chat-reaction-icon` and its reaction's class, as on the chips), last, on the reader's own message while the view has `onMarkImportant`, *Mark as important* or *Remove important mark* with Bootstrap `EXCLAMATION_CIRCLE` (`chat-message-bar-important-icon`); `:mine` for the reader's current reaction and for the mark of an important message | the theme's icon button, radius 6, padding `4 5`; the icon 14px in its colour, the reply's and the mark's `-fx-text-secondary-color`, the mark's `-fx-accent-tint-text-color` in `:mine`; `:mine` a 1px `-fx-accent-color` frame on `-fx-accent-tint-color` |
| `chat-secret` | a secret in its bubble, under its label: the row of *Show* and the copy button, then the stars or the revealed value, a `VBox` | padding `7 10`, spacing 6 |
| `chat-secret-actions` | the row of *Show* and the copy button, an `HBox`, above the stars and the value, so that neither the value's width nor its height moves the buttons | spacing 8; at the bubble's left, in an `:own` card at its right: the side that stays put while the value widens the bubble |
| `chat-secret-stars` | exactly eight stars, whatever the value, a `Label` whose accessible text names the label and that the secret is hidden; shown while the secret is hidden | `-fx-text-secondary-color` |
| `chat-secret-value` | the revealed value's box, a `ScrollPane` at most about 15 lines high (set in code); shown while the secret is revealed | a 1px `-fx-control-border` frame on `-fx-code-background-color`, radius 4 |
| `chat-secret-text` | the value, a `Label` in the theme's monospaced font (set in code) that keeps line breaks and indentation and cannot be selected | `-fx-text-color`, padding `4 6` |
| `chat-secret-show` | *Show*, then *Hide*, a `Button` with Bootstrap `EYE`, then `EYE_SLASH`, not focus traversable, as wide as the wider of its two texts (set in code) | padding `3 10`, 12px, 5px between icon and text |
| `chat-secret-copy` | the copy button, a `Button` that also carries `icon-button`, with the Bootstrap `CLIPBOARD` icon and *Copy secret* as tooltip and accessible text; while the clipboard holds the value the `CHECK2` icon and *Cleared in 25 s* as its text | the theme's icon button, 12px, 5px between icon and text; icon 14px and text in `-fx-text-secondary-color`, `-fx-text-color` on hover |
| `chat-secret-copy-place` | the copy button's place, a `StackPane` holding it at its start, as wide and as high as the button with its widest countdown (set in code), so that the countdown moves nothing | none of its own |

Files: a file's card, the arriving files and the uploads in the list, a group's card of files sent together with
its tiles, and the frame of a drop:

| Style class | On | Look |
|---|---|---|
| `chat-file` | a file's card in a bubble, an `HBox`: the icon, the lines, the actions; `:waiting`, `:not-sent`, `:not-saved` by the transfer's state | padding `10 12`, spacing 12 |
| `chat-file-icon` | the icon of the file's type, one of Bootstrap's `FILE_EARMARK` icons | 28px `-fx-accent-color` |
| `chat-file-lines` | the name, the bar and the line of the state, a `VBox` | spacing 4 |
| `chat-file-name` | the file's name, a `Label`; `:search-current` while it holds the search's current hit | bold `-fx-text-color` |
| `chat-file-progress` | the bar of a transfer that moves or waits for the connection, a `ProgressBar` | the theme's progress bar |
| `chat-file-info` | the line of the state, a `Label`: the size and the type, the transfer's state, or *Saved to* and the folder, a reason or the saved file's path in its tooltip | 11.5px `-fx-text-secondary-color` |
| `chat-file-actions` | the actions at the card's end, an `HBox` | spacing 2 |
| `chat-file-cancel`, `chat-file-retry`, `chat-file-open`, `chat-file-show`, `chat-file-save` | *Cancel*, *Try again*, *Open*, *Show in folder* and *Save*, each a `chat-file-icon-action`, shown while the state offers it and the view has its handler | no look of their own |
| `chat-file-icon-action` | an action as an icon (`ChatFileAction`), a `Button` beside `icon-button`, graphic only, its text as tooltip and accessible text: *Save* `DOWNLOAD`, *Open* `BOX_ARROW_UP_RIGHT`, *Show in folder* `FOLDER2_OPEN`, *Cancel* `X`, *Try again* `ARROW_CLOCKWISE`; on a file's card, in a row of the tab *Files* and in an application's own table, so not bound to `chat-view` | the theme's icon button, padding 3; icon 14px `-fx-text-secondary-color`, `-fx-text-color` under the pointer, `-fx-selection-text-color` in a selected row |
| `chat-file-dismiss` | the close button of an upload that was not sent, a `Button` beside `icon-button`, Bootstrap `X`, not focus traversable | icon 16px `-fx-text-secondary-color`, `-fx-text-color` under the pointer |
| `chat-upload` | an upload's card in its row of the list among the messages at the time the reader sent it, a `chat-card` that is always `:own`, the sender's avatar on the right; `:not-sent` while its file was not sent | the card's; `:not-sent` its bubble without fill in a dashed `-fx-danger-border` frame, radius 8 |
| `chat-arriving` | the card of a file another device uploads, in its row of the list among the messages at the time its upload was announced, a `chat-card` on the sender's side, `:own` while the sender is the reader; no action, no context menu | the card's, its bubble a message's |
| `chat-arriving-file` | the bubble's content, an `HBox`: the icon, the lines | padding `10 12`, spacing 12 |
| `chat-arriving-icon` | its icon, Bootstrap `FILE_EARMARK_ARROW_DOWN` | 28px `-fx-accent-color` |
| `chat-arriving-lines` | what the sender sends, the bar and the bytes arrived, a `VBox` | spacing 4 |
| `chat-arriving-text` | *Sends a file of 3 MB*, a `Label` | bold `-fx-text-color` |
| `chat-arriving-bar` | the bar of the bytes arrived, a `ProgressBar` | the theme's progress bar |
| `chat-arriving-info` | *1.2 MB of 3 MB arrived*, a `Label` | 11.5px `-fx-text-secondary-color` |
| `chat-file-group` | a group's card of files sent together, in its row of the list where the group's earliest file stands, a `chat-card` on its sender's side, `:own` while the sender is the reader; a group of deleted members shows the placeholder in a `:placeholder` bubble. The bubble keeps one width, folded or unfolded: 480 while the row has the room, at least 380 where a text's share of the row would be narrower, never wider than the room beside the avatar (set in code) | the card's, its bubble a message's |
| `chat-file-group-content` | the bubble's content, a `VBox`: the header, the line of the current file, the tiles or the scroll area, the link | padding `10 12`, spacing 10 |
| `chat-file-group-header` | the header, an `HBox`: the icon, the lines, the actions | spacing 12 |
| `chat-file-group-icon` | its icon, Bootstrap `FILES` | 28px `-fx-accent-color` |
| `chat-file-group-lines` | the title line, the bar and the line of the files not sent, a `VBox` that takes the room between icon and actions | spacing 4 |
| `chat-file-group-title-line` | the title and the counter at its end, an `HBox` | spacing 8 |
| `chat-file-group-title` | the title, a `Label`: for the reader's group *Sending 22 files*, *22 files sent* or *3 of 8 files sent*, for another's *8 files* or *3 of 8 files* | bold `-fx-text-color` |
| `chat-file-group-counter` | *5/22*, a `Label`, shown while an upload of the reader's group waits or moves | 14px bold `-fx-text-color` |
| `chat-file-group-progress` | the overall bar, a `ProgressBar`, shown while a file of the group waits or moves | the theme's progress bar |
| `chat-file-group-not-sent` | *2 not sent*, a `Label`, shown once nothing waits or moves and an upload of the group was not sent | 11.5px `-fx-status-error` |
| `chat-file-group-actions` | the header's actions at its end, an `HBox` | spacing 2 |
| `chat-file-group-cancel`, `chat-file-group-retry`, `chat-file-group-save` | *Cancel all* `X_CIRCLE`, *Retry the files not sent* `ARROW_CLOCKWISE` (disabled while the connection is not there) and *Save all...* `DOWNLOAD`, each a `chat-file-group-action`, shown while it applies and the view has its handler | no look of their own |
| `chat-file-group-dismiss` | the close button, a `chat-file-group-action` with Bootstrap `X`, shown while every file of the group is an upload that was not sent, a deleted file counting as sent | icon 16px |
| `chat-file-group-action` | an action of the header, a `Button` beside `icon-button`, graphic only, its text as tooltip and accessible text, not focus traversable | the theme's icon button, padding 3; icon 14px `-fx-text-secondary-color`, `-fx-text-color` under the pointer |
| `chat-file-group-tiles` | the tiles, a `FlowPane`, 6 apart across and down, five a row while the bubble has the room (set in code) | no look of its own |
| `chat-file-group-current` | above the tile limit, while an upload of the reader's group waits or moves, the line of the current file under the header, a `Label`: *Now: Plan.pdf (4.2 MB of 18 MB, 2.5 MB/s, 6 s left)* | 11.5px `-fx-text-secondary-color` |
| `chat-file-group-scroll` | the tiles of an unfolded summary, a `ScrollPane` as high as its tiles, at most three rows (set in code) | transparent, no frame, no padding |
| `chat-file-group-toggle` | *Show all 22 files*, then *Show fewer*, a `Hyperlink`, not focus traversable, shown above the tile limit | the theme's hyperlink, padding 0 |
| `chat-file-tile` | a file's tile in a group's card or in the strip of the attached files (`chat-attachments-tiles`), a `VBox`, centred: the icon box, the name, the bar, the actions on its corner, the whole name in its tooltip; `:done`, `:failed` or `:cancelled` by its file's state, `:search-current` while its file's name holds the search's current hit | 84 wide, padding `6 2`, spacing 3, `-fx-canvas-color`, radius 6 |
| `chat-file-tile-icon-box` | the icon with the mark on its bottom right corner, a `StackPane` | 34 × 32 |
| `chat-file-tile-icon` | the icon of the file's type, one of Bootstrap's `FILE_EARMARK` icons | 26px `-fx-accent-color`; `-fx-status-error` while the tile is `:failed` or `:cancelled` |
| `chat-file-tile-mark` | the mark, shown while the tile is `:done` (`CHECK_CIRCLE_FILL`), `:failed` (`EXCLAMATION_CIRCLE_FILL`) or `:cancelled` (`SLASH_CIRCLE_FILL`) | 12px `-fx-status-normal`; `-fx-status-error` while `:failed` or `:cancelled` |
| `chat-file-tile-name` | the file's name, a `Label`, at most 12 characters, else shortened in the middle (*Proj…-v3.pdf*) | 11px `-fx-text-color`, centred; `-fx-status-error` while the tile is `:failed` or `:cancelled` |
| `chat-file-tile-progress` | the bar of a transfer that moves or waits, a `ProgressBar` | 64 wide, a 5px track |
| `chat-file-tile-actions` | the tile's action on its top right corner, an `HBox` with the buttons of a file's card, `chat-file-cancel`, `chat-file-retry`, `chat-file-open`, `chat-file-show`, `chat-file-save` and `chat-file-dismiss`, not focus traversable, of which the first that applies shows while the pointer is on the tile; *Try again* also for a cancelled upload | the buttons padding 2 |
| `chat-file-tile-delete` | the trash on the top left corner of a tile of the reader's sent file, a `Button` beside `icon-button`, Bootstrap `TRASH`, the tooltip of `chat-delete-button`, not focus traversable; shown while the pointer is on the tile and the view has `onDelete` | padding 2, the icon as `chat-delete-button`'s |
| `chat-drop-frame` | the frame over the conversation while files are dragged onto it, a `StackPane`; it needs no room of its own and cuts at its edges what a low view has no room for (set in code) | `-fx-surface-color` at opacity 0.95, a dashed 2px `-fx-accent-color` frame (segments 10, 6), radius 10, 10 in from the edges |
| `chat-drop-content` | its content, a `VBox`, centred | spacing 6, padding 24 |
| `chat-drop-icon` | the icon, Bootstrap `UPLOAD` | 40px `-fx-accent-color` |
| `chat-drop-title` | what a drop does, or why it is refused, *Only files can be sent.* or in *Secret* *Files cannot be sent as a secret.*, a `Label` | 17px bold `-fx-text-color`, centred |
| `chat-drop-names` | the files' names, a `Label` | 12px `-fx-text-color`, padding 8 on top, centred |
| `chat-drop-folders` | the folders a drop leaves out, a `Label` | `-fx-text-secondary-color`, centred |

The tab *Files*:

| Style class | On | Look |
|---|---|---|
| `chat-files` | the tab *Files*, a `VBox`: the toolbar, the table, the storage line | padding `12 16`, spacing 10, `-fx-surface-color` |
| `chat-files-toolbar` | the toolbar, an `HBox`: the search field, *Share a file* | spacing 10 |
| `chat-files-search` | the search field, a `SearchInput` (keeps its own classes) | the search input's, at most 360 wide |
| `chat-files-share` | *Share a file*, a `Button` beside `icon-button`, its text as tooltip and accessible text; disabled without `onSendFiles` or while the connection is not there | the theme's icon button |
| `chat-files-share-icon` | its icon, Bootstrap `UPLOAD` | 16px `-fx-text-secondary-color`, `-fx-text-color` under the pointer |
| `chat-files-table` | the table of the room's files, a `TableView` | the theme's table |
| `chat-files-name`, `chat-files-sender`, `chat-files-date`, `chat-files-size`, `chat-files-state` | the columns *Name*, *Sent by*, *Shared on*, *Size* and *State*, on the column, its header and its cells; every column resizable, as wide as its header and content with every room and, until the reader drags a column, as a file's state grows, at least its header, the rest of the width shared across all (`ColumnFit`) | no look of their own |
| `chat-files-placeholder` | the table's placeholder, a `Label`: *No files in this conversation yet*, or *No file matches the search* | `-fx-text-secondary-color` |
| `chat-storage` | the storage line (*9.8 GB of 50 GB used*), a `Label`, shown while the model knows the use and the limit | 11.5px `-fx-text-secondary-color` |
| `chat-files-name-box` | a name cell's content, an `HBox`: the icon, the name on one line, a highlight node of the search | spacing 8 |
| `chat-files-name-ellipsis` | the ellipsis after a name cut where its column is narrower than the name, a `TextFlow` beside `search-highlight` holding one run (`search-text`), shown only while the name is cut | the look of the name's plain runs, by the rules of `search-highlight` and `search-text`; no rule of its own |
| `chat-files-icon` | the icon of the file's type in a name cell | 16px `-fx-accent-color`; `-fx-selection-text-color` in a selected row |
| `chat-file-row` | on the `chat-file` in a state cell, without icon and name: the bar, the line, the actions in one line | padding 0, spacing 8; the bar 90 wide, at least 60; in a selected row the line in `-fx-selection-text-color` |

The room's settings, the connection's notice and the input:

| Style class | On | Look |
|---|---|---|
| `chat-settings` | the dialog of a room's settings, a `VBox` with the classes of a `CustomDialog` (`custom-dialog` and its parts), 440 wide (set in code), in a window of its own | the custom dialog's |
| `chat-settings-label` | *Save files*, a `Label`, also `custom-dialog-header-text` | the custom dialog's header text |
| `chat-settings-ask`, `chat-settings-folder` | *Ask each time* and *Into this folder*, `RadioButton`s | the theme's radio button |
| `chat-settings-path` | the folder field, a `PathInput` (keeps its own classes), enabled only for *Into this folder* | the path input's |
| `chat-settings-sound-label` | *Notification sound*, a `Label`, also `custom-dialog-header-text` and `chat-settings-label`; like the rows below it while the model has sounds | the custom dialog's header text |
| `chat-settings-sound` | the sounds, a `ComboInput` (keeps its own classes) | the combo input's |
| `chat-settings-volume` | the volume, a `Slider` from 0 to 100 beside its label `chat-settings-volume-label` in the row `chat-settings-volume-row`, disabled for no sound | the theme's slider without tick marks and labels |
| `chat-settings-cancel`, `chat-settings-ok` | *Cancel* and *OK*, `Button`s, also `custom-dialog-button`, while the dialog holds the save setting; *OK* the default button, also `primary-button`; *Cancel* leaves only the save setting as it was | the custom dialog's buttons; *OK* the primary button |
| `chat-settings-close` | *Close*, the one `Button` of a dialog without the save setting, also `custom-dialog-button`; the default and the cancel button | the custom dialog's button |
| `chat-settings-members` | the members, a `VBox` after the save setting; shown while the room has member lines | spacing 8; 10 above it after the save setting |
| `chat-settings-members-label` | *Members*, a `Label`, also `custom-dialog-header-text` | the custom dialog's header text |
| `chat-settings-member-list` | the rows of the members, a `VBox`; shown while there are member lines | spacing 4, padding `2 0` |
| `chat-settings-member` | a person's row, an `HBox`: the name, the state, the actions at its end | padding `3 0`, at least 30 high, spacing 8 |
| `chat-settings-member-name` | the person's display name, a `Label` | 13px bold `-fx-text-color` |
| `chat-settings-member-state` | the host's state of the person, such as *Invited until 17 Dec*, a `Label` | 12px `-fx-text-secondary-color` |
| `chat-settings-member-action` | a button of an action the host offers for the person; disabled while the connection is not there and while the stage of one of the dialog's actions runs | the theme's button, padding `3 10`, 12px |
| `chat-settings-room` | the room's actions, a group of their own, a `VBox` after the members; shown while the room has room actions | spacing 8; 10 above it after the save setting or the members |
| `chat-settings-room-label` | *Room*, a `Label`, also `custom-dialog-header-text` | the custom dialog's header text |
| `chat-settings-room-actions` | the buttons of the room's actions, a `FlowPane` | gaps 8 |
| `chat-settings-room-action` | a button of an action the host offers for the room; disabled while the connection is not there and while the stage of one of the dialog's actions runs | the theme's button, padding `3 10`, 12px |
| `chat-persons-dialog` | a dialog of persons to choose, a `VBox` with the classes of a `CustomDialog`, 400 wide (set in code), in a window of its own: an action's that asks for persons, also `chat-ask-persons`, and the chat list's *New room*, also `chat-new-room-dialog` | the custom dialog's |
| `chat-persons-label` | a label over the name field or the persons, a `Label` | 13px bold `-fx-text-color` |
| `chat-persons-name` | the name field of *New room*, a `TextField` | the theme's text field |
| `chat-persons-scroll`, `chat-persons-list` | the persons, a `VBox` in a `ScrollPane` that scrolls beyond 240 high | transparent; the list spacing 6, padding 2 |
| `chat-persons-choice` | a person to choose, a `CheckBox` with the display name | the theme's check box |
| `chat-persons-cancel`, `chat-persons-ok` | *Cancel* and the confirming button (*Create*, or the action's text), `Button`s, also `custom-dialog-button`; the confirming one the default button, also `primary-button`, enabled once there is a name, or for persons alone a person | the custom dialog's buttons |
| (the question of an action that confirms) | a `ChatAction.Confirm`'s question, a `CustomDialog` confirmation with the action's text on the confirming button and *Cancel* the default; the confirming button also `danger-button` while the action is destructive (*Delete room*, *Leave room*); an `AskName` asks in a `CustomDialog` input | the custom dialog's; a destructive action's confirming button the theme's danger button, *Cancel* still the primary button |
| `chat-notice` | the notice of the connection above the input, a `Label` with the state's icon and text, across the view; shown while the connection is not there | `-fx-warning-text` on `-fx-warning-bg`, padding `6 16`, 8px between icon and text |
| `chat-notice-icon` | its icon: Bootstrap `WIFI_OFF`, `CLOUD_SLASH`, `HOURGLASS_SPLIT` or `SLASH_CIRCLE` by the state | 15px `-fx-warning-text` |
| `chat-room-notice` | the open room's notice in the input's place, a `VBox`; shown on the tab *Chat* while the room has a notice, which hides the input | padding `12 16 14 16`, spacing 10, `-fx-surface-color` under a 1px `-fx-control-border` line |
| `chat-room-notice-text` | the notice's text, the host's, a `Label` that wraps | 13px `-fx-text-color`, centred |
| `chat-room-notice-actions` | the row of the notice's buttons, an `HBox`, centred; shown while the notice has actions | spacing 8 |
| `chat-room-notice-action` | a button of an action the host offers, with the host's text; disabled while the connection is not there and while the stage of one of the notice's actions runs | the theme's button |
| `chat-important-bar` | the bar between the messages and the input while an important message waits for the reader, an `HBox` across the view of the sign, the message, the count and *Mark as read*; shown on the tab *Chat*, also above a notice in the input's place, above the connection's notice and the reply bar | `-fx-accent-tint-color` over `-fx-surface-color` under a 1px `-fx-control-border` line, a 3px `-fx-accent-color` stripe at its left, padding `5 12 4 16`, spacing 10 |
| `chat-important-bar-icon` | its sign, Bootstrap `EXCLAMATION_CIRCLE_FILL` | 16px `-fx-accent-tint-text-color` |
| `chat-important-bar-message` | the message, an `HBox` of the author, the time and the beginning, a button for a screen reader (*Important message from Anna at 09:02: ...*, with the first line of the message alone), in the tab order; a click, Enter or Space jumps to the message | spacing 8, padding `4 6`, radius 4, the hand cursor; `:focused` a 1px `-fx-accent-color` frame |
| `chat-important-bar-author`, `chat-important-bar-time`, `chat-important-bar-text`, `chat-important-bar-count` | the author, the time, the beginning on one line, built as `chat-reply-bar-text` and cut with an ellipsis, and *1 of 3* while there are several, `Label`s; in a narrow view the beginning gives way first and goes below 32px, then the author is cut down to 48px, then *Mark as read*, and the time and the count stay whole | 12px `-fx-text-color`, the author bold; 5px from the text to the icon of a secret or a file (`chat-important-bar-text-icon`), 12px `-fx-text-color` |
| `chat-important-bar-read` | *Mark as read*, a `Button`; shown while the host has set `onImportantRead`, disabled while the reader may not send | the theme's button |
| `chat-reply-bar` | the bar above the input while the reader writes a reply, an `HBox` across the view of the icon, the title over the first line, and ✕; its accessible text *Reply to Anna: ...*; shown while the open room's draft holds a reply and the input shows, `:disabled` while the input is | `-fx-canvas-color` under a 1px `-fx-control-border` line, padding `6 12 6 16`, spacing 10; opacity 0.5 while `:disabled`, as a disabled control |
| `chat-reply-bar-icon` | its icon, Bootstrap `REPLY` | 16px `-fx-accent-color` |
| `chat-reply-bar-title` | *Reply to Anna*, a `Label` | 11.5px bold `-fx-link-color` |
| `chat-reply-bar-text` | the original's first line as its quote shows it, never a secret's value, a `Label` built as `chat-quote-text` on one line, with the icon of a secret or a file (`chat-reply-bar-text-icon`) | 11.5px `-fx-chat-quote-text-color`, 5px to the icon; the icon 12px `-fx-text-secondary-color` |
| `chat-reply-bar-cancel` | ✕, which cancels the reply and keeps the text, a `Button` beside `icon-button`, Bootstrap `X`, tooltip and accessible text *Cancel reply*, not focus traversable | the theme's icon button; the icon 14px `-fx-text-secondary-color` |
| `chat-input` | the input below the list, a `VBox`: the strip of the attached files, the text area or the secret's fields, the status line, the tools; `:code` while its switch is on *Code*, `:secret` while it is on *Secret* | padding `8 16 12 16`, spacing 6, `-fx-surface-color` |
| `chat-attachments` | the strip of the files attached to the input, above the text, a `VBox`: the head, the tiles up to the view's `groupTileLimit`, above it the scroll area while unfolded and the link; shown while a file is attached, `:disabled` while the input is and in *Secret*, where the files wait | padding `6 8 8 8`, spacing 6, a 1px `-fx-control-border` frame, radius 6; opacity 0.5 while `:disabled`, as a disabled control |
| `chat-attachments-head` | its head, an `HBox`: the icon, the title, *Remove all* at its end | spacing 6 |
| `chat-attachments-icon` | the head's icon, Bootstrap `PAPERCLIP` | 14px `-fx-text-secondary-color` |
| `chat-attachments-title` | *3 files to send*, *1 file to send*, a `Label` that takes the head's room | 12px bold `-fx-text-color` |
| `chat-attachments-remove-all` | *Remove all*, which takes every attached file back and keeps the text, a `Hyperlink`, not focus traversable: Escape in the text area does the same | the theme's hyperlink, 12px, padding 0 |
| `chat-attachments-tiles` | the attached files' tiles, a `FlowPane`, 6 apart across and down, in the order attached; each a `chat-file-tile` with the icon box, the icon and the name of a group's tile, without bar, mark and actions, and with the `chat-file-tile-remove` on its top right corner; unlike a group's tile in the tab order, its file's name as its accessible text, Delete or Backspace taking its file back while `:focused` | no look of its own; a tile's icon box 72 × 48 |
| `chat-file-tile-thumbnail` | an attached image's thumbnail in its tile's icon box, by its type or its ending, an `ImageView` scaled from the file at most 72 × 48 with its sides kept, loaded in the background; shown in the icon's place once loaded, never for a file that cannot be read as an image | no look of its own |
| `chat-file-tile-remove` | the × of an attached file's tile, which takes the file back, a `Button` beside `icon-button`, Bootstrap `X`, *Remove* as tooltip and accessible text, not focus traversable, always shown | padding 1 on `-fx-canvas-color`, radius 3, `-fx-hover-color` under the pointer; icon 13px `-fx-text-secondary-color`, `-fx-text-color` under the pointer |
| `chat-attachments-scroll` | the tiles of an unfolded strip above the tile limit, a `ScrollPane` as high as its tiles, at most three rows (set in code) | transparent, no frame, no padding |
| `chat-attachments-toggle` | *Show all 22 files*, then *Show fewer*, the group card's texts, a `Hyperlink` under the tiles, shown above the tile limit; unlike a group card's in the tab order, so that the keyboard reaches the folded tiles | the theme's hyperlink, padding 0 |
| `chat-input-text` | the text area, a `TextArea` that wraps, in the font of code while `:code` (set in code) | 76 high, three lines in either font; on `-fx-code-background-color` while `:code` |
| `chat-input-menu` | the text area's context menu in place of JavaFX's, a `ContextMenu`: *Undo* (`chat-input-undo`), *Redo* (`chat-input-redo`), *Cut* (`chat-input-cut`), *Copy* (`chat-input-copy`), *Paste* (`chat-input-paste`), *Delete* (`chat-input-delete`), a separator, *Select all* (`chat-input-select-all`), each a `MenuItem` enabled as it applies when the menu opens, *Paste* while the clipboard holds something to paste | the theme's context menu |
| `chat-input-status` | the line under the text, a `Label`: *Sending ...*, why a text was not sent while `:failed`, or what a paste left out or why it attached nothing, *Folders are not attached: Photos*, *Files cannot be sent as a secret.*, *The image could not be pasted.* | 12px `-fx-text-secondary-color`, padding `0 4` |
| `chat-input-tools` | the row under it, an `HBox`: the switch, the language or the trim switch, the hint, the paperclip, the smiley, the send button at the end; nothing in it is cut off: in a narrow chat the hint hides first, then the switch shows its icons only, and the other controls keep their size; the row is never narrower than with the icons and without the hint | spacing 8 |
| `chat-mode` | the switch *Text* / *Code* / *Secret*, an `HBox` of joined `ToggleButton`s, always one of them chosen, *Secret* only while the view's `onSendSecret` is set; `:with-secret` while it offers *Secret* | one 1px `-fx-control-border` frame, radius 4 at the ends; a side 12px `-fx-text-secondary-color` on `-fx-surface-color`, padding `3 10`, `-fx-hover-color` under the pointer; the chosen side bold `-fx-text-color` on `-fx-button-color`; icons 13px in the side's text colour |
| `chat-mode-text`, `chat-mode-code`, `chat-mode-secret` | the sides *Text*, Bootstrap `FONTS`, *Code*, Bootstrap `CODE_SLASH`, and *Secret*, Bootstrap `KEY`, each with its text as its accessible text; while the row lacks room for the words, the icon only, the text as its tooltip | radius 4 on their outer corners; the last shown closes the frame on the right: *Code*, or *Secret* while `:with-secret` |
| `chat-language` | the choice of the code's language, a `ComboBox`, shown while the switch is on *Code* | 12px |
| `chat-secret-input` | the secret's fields in the text area's place while the switch is on *Secret*, a `VBox`: the label over the value's row | spacing 6 |
| `chat-secret-label` | the secret's label, a `TextField` of one line, *Label (optional)* as its prompt | the theme's text field |
| `chat-secret-value-row` | the value beside the eye, an `HBox` | spacing 4 |
| `chat-secret-field` | the secret's value, a `TextArea` that wraps and shows a dot (U+2022) per character, its line breaks kept, while masked, in the font of code (set in code), *Write a secret for Anna* as its prompt | 76 high, as the text area |
| `chat-secret-eye` | the eye, a `ToggleButton` that also carries `icon-button`, Bootstrap `EYE`, `EYE_SLASH` while the plain text shows, *Show the secret* / *Hide the secret* as tooltip and accessible text, not focus traversable | icon 14px `-fx-text-secondary-color`, `-fx-text-color` on hover and while chosen |
| `chat-secret-trim` | the trim switch in the tools row while the switch is on *Secret*, an `HBox` of a `ToggleSwitch` and its label *Trim spaces*, the tooltip saying what it does | spacing 6; the label 12px `-fx-text-secondary-color` |
| `chat-input-hint` | the input's keys as the window's list of keys shows them, *↵ sends, Shift+↵ makes a new line*, a `Label`; shown only while it fits whole | 11px `-fx-text-secondary-color` |
| `chat-attach` | the paperclip, a `Button` beside `icon-button`, not focus traversable; disabled without `onSendFiles`; with further sources of files (`getFileSources()`) it opens `chat-attach-menu` | the theme's icon button |
| `chat-attach-icon` | its icon, Bootstrap `PAPERCLIP` | 16px `-fx-text-secondary-color`, `-fx-accent-color` under the pointer |
| `chat-emoji` | the smiley right of the paperclip, a `Button` beside `icon-button`, not focus traversable, *Emoji* as tooltip and accessible text; it opens `chat-emoji-picker` above it and closes it again; disabled in *Secret* and with the row; not shown, and taking no room, while the view's `emojiPicker` is off | the theme's icon button |
| `chat-emoji-icon` | its icon, Bootstrap `EMOJI_SMILE` | 16px `-fx-text-secondary-color`, `-fx-accent-color` under the pointer |
| `chat-emoji-picker` | the list of the emojis above the smiley, a popup that also carries `combo-box-popup`, so the theme's popup list draws its rows; styled in a scene of its own, outside `chat-view` | — |
| `chat-emoji-picker-pane` | its content, a `VBox`: the search field over the list | a 1px `-fx-control-border` frame on `-fx-field-color`, radius 3, padding 6, spacing 6 |
| `chat-emoji-search` | the search field on top, a `TextField` with *Search emojis* as its prompt, the caret in it while the list is open | the theme's text field |
| `chat-emoji-list` | the rows, a `ListView`, not focus traversable, the emojis the search finds; as wide as the widest row of every emoji and as tall as 8 rows, scrolling beyond, also while the search narrows it (set in code) | transparent, no frame of its own; its rows the theme's popup list rows |
| `chat-emoji-none-found` | the list's placeholder while the search finds nothing, *No emoji found*, a `Label` | the theme's list placeholder, `-fx-text-secondary-color` |
| `chat-emoji-row` | a row, a `ListCell`: the drawing (`markdown-emoji`), the names, the smileys at its end; the emoji's name, its first name with spaces, as its accessible text; `:selected` while marked; `:last-recent` on the last of the recently used emojis on top while other rows follow | the theme's popup list row, padding `4 8`, spacing 8 (set in code); a 1px `-fx-control-border` line at the bottom while `:last-recent` |
| `chat-emoji-names` | the emoji's names in colons, *:laughing: :satisfied:*, without colons while the view's `convertEmojiNames` is off, a `Label` | `-fx-text-color`, `-fx-selection-text-color` while the row is marked |
| `chat-emoji-smileys` | the emoji's typed smileys, *:-) :)*, a `Label`, empty for an emoji without any, not in the row while the view's `convertSmileys` is off | `-fx-text-secondary-color`, `-fx-selection-text-color` while the row is marked |
| `chat-attach-menu` | the paperclip's menu above it, a `ContextMenu`: *From this computer...* (`chat-attach-computer`), then an entry per source with the application's text (`chat-attach-source`), each a `MenuItem`, disabled while the reader may not send files | the theme's context menu |
| `chat-send` | the send button, a `Button` beside `icon-button`, not focus traversable; disabled without `onSend` or a text, but on with a blank text while files are attached and `onSendFiles` is set | `-fx-accent-color`, `-fx-accent-hover-color` under the pointer, radius 6, padding `5 12` |
| `chat-send-icon` | its icon, the Bootstrap `CURSOR_FILL` turned to a paper plane | 15px `-fx-accent-text-color` |

The ring bar, outside the view, above the host's window:

| Style class | On | Look |
|---|---|---|
| `chat-ring-bar` | the bar of what rings for the reader, a `VBox` of a row per ringing in the order of the model's `ringings`, made for a `ChatView` and placed by the host; hidden and unmanaged while nothing rings | `-fx-surface-color` |
| `chat-ring-bar-row` | a ringing's row, an `HBox`: the caller's avatar (28px), the text, the buttons; `:own` for the reader's own ringing from another device, `:missed` for a missed one; its accessible text what it says | padding `6 12 7 16`, spacing 10, a 1px `-fx-control-border` line below, a 3px stripe at its start in `-fx-accent-color`, `-fx-text-secondary-color` while `:missed` |
| `chat-ring-bar-text` | what rings, *Anna is ringing*, *Anna is ringing in Family*, *You are ringing from PC*, *Missed: Anna rang at 14:03*, a `Label` that takes the row's room | 13px bold `-fx-link-color`, which keeps 4.5:1 where the accent does not; normal `-fx-text-secondary-color` while `:missed` |
| `chat-ring-bar-go` | *Go to chat*, a `Button`, also `primary-button` while it answers, shown but on an own ringing; its accessible text *Go to chat, Anna is ringing* | the theme's primary button, the plain one on a missed row |
| `chat-ring-bar-not-now` | *Not now*, a `Button`, shown on an incoming ringing that is not missed | the theme's button |
| `chat-ring-bar-stop` | *Stop*, a `Button`, shown on the reader's own ringing | the theme's button |
| `chat-ring-bar-close` | the close button of a missed ringing, a `Button` beside `icon-button`, Bootstrap `X`, tooltip *Close*, not focus traversable | icon 14px `-fx-text-secondary-color` |

| Pseudo-class | On | Look |
|---|---|---|
| `:online` | `chat-presence`, while its person is online | filled in `-fx-status-normal`; on an avatar inside the ring of what it lies on, before a member's name without ring |
| `:selected` | `chat-tab`, while it is shown; never on `chat-message-cell` | bold `-fx-text-color` on a 3px `-fx-accent-color` bar |
| `:own` | `chat-card`, the reader's own, its avatar on the right (set in code); always on `chat-upload`, on `chat-arriving` and `chat-file-group` while its sender is the reader | the bubble `-fx-accent-tint-color` without frame, radius 8 |
| `:placeholder` | `chat-bubble`, while it shows the placeholder of a deleted or unreadable message, also a group's once every member is deleted | transparent, a dashed 1px `-fx-control-border` frame (segments 5, 4), radius 8, padding `6 12` |
| `:flash` | `chat-bubble`, for about 1.5 seconds after a click on a reply's quote jumped to its original, or one on the bar of the important messages or its *Mark as read* to the message there | a 2px `-fx-accent-color` frame inside its edge on `-fx-raised-color`, in an `:own` card on `-fx-accent-tint-color`, radius 8; a placeholder's dashed frame in `-fx-accent-color` |
| `:loading`, `:failed`, `:start` | `chat-older`, by what it says | its text: `:loading` in italics, `:failed` in `-fx-status-error`, `:start` bold |
| `:no-match` | `chat-search-count`, while the search has no hits | the search input's: `-fx-status-paused` |
| `:search-current` | `chat-file-name`, while it holds the search's current hit | `-fx-markdown-search-current-text-color` on `-fx-markdown-search-current-color`, radius 3, padding `0 2` |
| `:search-current` | `chat-file-tile`, while its file's name holds the search's current hit | its name `-fx-markdown-search-current-text-color` on `-fx-markdown-search-current-color`, radius 3, also on a tile in red |
| `:done` | `chat-file-tile`, while its file's transfer is done, or nothing of it waits, moves, failed or was cancelled and it is the reader's sent file or a saved one | its mark `CHECK_CIRCLE_FILL` in `-fx-status-normal` |
| `:failed`, `:cancelled` | `chat-file-tile`, while its file's transfer failed, or the upload was cancelled | its icon, mark and name in `-fx-status-error` |
| `:focused` | `chat-file-tile` in `chat-attachments`, while it has the keyboard focus | a 1px `-fx-accent-color` frame inside its radius |
| `:disabled` | `chat-attachments`, while the input is, as while a text is sent and without the connection, and while the input is on *Secret*, where the files wait | opacity 0.5, as a disabled control |
| `:disabled` | `chat-reply-bar`, while the input is, as while its reply is sent and without the connection | opacity 0.5, as a disabled control |
| `:waiting` | `chat-file`, while its file waits for the connection | the bar and the line in `-fx-status-paused` |
| `:not-sent` | `chat-file`, an upload that was not sent | the line in `-fx-status-error` |
| `:not-sent` | `chat-upload`, while its file was not sent | the bubble without fill in a dashed 1px `-fx-danger-border` frame (segments 5, 4), radius 8 |
| `:not-saved` | `chat-file`, a file whose save failed | the line in `-fx-status-error` |
| `:code` | `chat-input`, while its switch is on *Code* | the text area's content on `-fx-code-background-color`; the text area takes the font of code in code |
| `:secret` | `chat-input`, while its switch is on *Secret* | the secret's fields show in the text area's place, the trim switch in the language's |
| `:with-secret` | `chat-mode`, while it offers *Secret* | *Code* becomes a middle side, *Secret* closes the frame |
| `:failed` | `chat-input-status`, while it says why a text was not sent | `-fx-status-error` |
| `:ringing` | `chat-ring-button`, while the reader's ring runs in the open room, the bell then read *End ring* | the icon in `-fx-accent-color` and the stroke `chat-ring-cross` across it |
| `:own`, `:missed` | `chat-ring-bar-row`, the reader's own ringing from another device and a missed ringing | the stripe and the text in `-fx-text-secondary-color` while `:missed`, the text normal; `:own` no look of its own |

**Form fields** (package `org.karthu.fx.form`) — a collection of standardized form inputs that look
and behave alike: text, password, number (with spinner arrows), combo, editable combo, text area,
path, date and cron, each in the same shell, a switch and any other control without one, and the
form row that holds any of them. Every input implements `FormInput` (its node, its value, its
binding, read-only, its state and the messages it reports itself). The search field (`SearchInput`)
and the search field with suggestions (`SuggestionInput`) sit in the same shell and look like the
inputs next to them, but are no form inputs: they have no value in the form sense, no row and no
binding. Every input type but the switch and `NodeInput` sits in one shell, `FieldShell`: one border
around the JavaFX control it wraps (its content), an optional leading graphic left of it, its small
trailing icons and its own controls, so the input reads as one control, with the state, read-only,
the binding and the drop look shared. Single-line text inputs are built on `FieldFrame`, the shell
around one borderless text field. The look comes from the text field's rules, never from fixed pixel
values: in `base.css` the shell (style class `form-frame`) shares the text field's rules under *Text
fields* (grouped selectors: `.text-field, .form-frame` for the border, background, radius and
padding, `.text-field:focused, .form-frame:focus-within` for the focus border, and the read-only and
disabled rules alike), so a change there carries over to every shell, and a frame's inner text field
keeps the text field's padding. A frame is exactly as high as a plain text field beside it, in this
theme as in any skin that maps its tokens; a skin that overrides `.text-field` itself overrides
`.form-frame` alike. The shell's own rules are in `base.css` under *Form fields*, in sections (the
frame, its trailing icons, the type's own controls, its leading graphic, its states: warning and
error, drop target, read-only; then one section per input: text, password, number and its spinner
arrows, combo, editable combo, text area, path, date, cron, the search input and the suggestion
input; then the binding, the switch input, another control, the row, its help and its selectable
texts); colours through the theme's tokens only, for every input: `-fx-control-border` (borders, the
divider, the line above the popup's footer), `-fx-field-color` (also the suggestion popup),
`-fx-readonly-bg` (read-only), `-fx-accent-color` (focus, drop target, the search's marks),
`-fx-text-color`, `-fx-text-placeholder-color` (prompts), `-fx-text-secondary-color` (muted icons,
details, the search's counter, the popup's *No matches* and footer), `-fx-status-error` (error
messages, the required mark, a missing chip's text), `-fx-error-border` (the borders of errors),
`-fx-status-paused` (warnings, the theme's warning colour, the search's counter with no match),
`-fx-selection-color` and `-fx-selection-text-color` (the popup's preselected row),
`-fx-accent-tint-color` and `-fx-accent-tint-text-color` (the binding) and, through `icon-button`,
`-fx-hover-color` (also the revealed eye and the popup's row under the pointer), and
`-fx-selection-neutral-color`, the button's `-fx-button-hover-color` and `-fx-button-pressed-color`
(the cron input's format selector). No input has a token of its own. The style classes and
pseudo-classes are a public contract, also listed in the classes' JavaDoc: renaming one is a
breaking change. Like every karthu-fx control, the components are used on the JavaFX Application
Thread only.

| Class | What it is |
|---|---|
| `FormInput<T>` | the interface every input implements: `getNode()`, `getFocusTarget()` (the node that takes the focus and that a row's label names; by default the node, a frame's text field), `valueProperty()`, `getBinding()`, `readOnlyProperty()`, `stateProperty()`, `getInputMessages()` (the messages the input reports itself, which a row shows above the application's; by default none, an empty list that never changes), `isLabelBeside()` (whether a row shows its label beside the input instead of above it; by default not); disabled is the node's own `disable` |
| `FieldState` | an input's state: `NORMAL`, `WARNING`, `ERROR` |
| `FieldBinding` | an input's binding to a variable, known by name: bindable, bound name, candidates, missing, and its texts |
| `BindingCandidate` | a variable that fits: a name and an optional detail (such as its type) |
| `FieldShell` | the abstract shell of every input type but the switch and `NodeInput`: its content, trailing icons, the type's own controls, the binding's `{}` icon and chip, state, read-only, the drop look |
| `FieldFrame` | the single-line text frame, a `FieldShell` around one text field |
| `FormField` | the row of a form: label, required asterisk, description tooltip, the help behind its icon, the input, the messages (the input's own, then the application's), dimmed with a disabled input |
| `FieldMessage`, `MessageSeverity` | a message under the input: a text and its severity, `ERROR`, `WARNING`, `INFO` |
| `TextInput` | the text input, a `FieldFrame` and `FormInput<String>`: a single line of text, such as a name or a title |
| `PasswordInput` | the password input, a `FieldShell` and `FormInput<String>`: masked text with an eye that reveals it where the application allows it |
| `NumberInput` | the number input, a `FieldFrame` and `FormInput<String>`: a right-aligned number, its text read as a `BigDecimal` by `toNumber()`; with its arrows on, a spinner |
| `ComboInput<T>` | the combo input, a `FieldShell` and `FormInput<T>`: a choice from a list of values of any type, each shown with its display text, with an optional empty entry |
| `EditableComboInput` | the editable combo input, a `FieldShell` and `FormInput<String>`: free text with a list of suggestions that filters while typing and never overwrites what was typed |
| `TextAreaInput` | the text area input, a `FieldShell` and `FormInput<String>`: several lines, resizable by the user with a grip |
| `PathInput` | the path input, a `FieldFrame` and `FormInput<String>`: a file or directory chooser field |
| `PathMode` | what a path input chooses: `OPEN` (a file to open), `SAVE` (a file to save), `DIRECTORY` |
| `PathChooser` | the dialog a path input opens, replaceable; `PathChooser.Request` is what it is asked, `PathChooser.standard()` JavaFX's file and directory dialogs |
| `PathFilter` | a file filter of the open and save dialogs: a description and its patterns |
| `DirectoryMemory` | where the last used directory is kept: in memory, on a Java Preferences node, or the application's own store; one shared memory per application |
| `DateInput` | the date input, a `FieldFrame` and `FormInput<String>`: a date without a time of day, its text read as a `LocalDate` by `toDate()`, with a calendar to choose it from |
| `CronInput` | the cron input, a `FieldFrame` and `FormInput<String>`: a Unix or Quartz cron expression in monospace with a format selector, reporting what it means or what is wrong as its own message |
| `CronFormat` | the syntax of a cron expression: `UNIX` (the Linux crontab), `QUARTZ` (Quartz's), shown as *Unix* and *Quartz* |
| `SwitchInput` | the switch input, a `ToggleSwitch` as a `FormInput<Boolean>`: on or off, its label beside it, never bound to a variable |
| `NodeInput<T>` | any other control as a `FormInput<T>`: a node, a property with its value and the part that takes the focus, never bound to a variable |
| `SearchInput` | the search field, a `FieldFrame` and no `FormInput`: a magnifier, the text with the placeholder *Search*, and a clear button while there is text; it filters a `FilteredList` with one call, counts the matches in the field and hands out highlight nodes that mark the matches in the application's cells |
| `SuggestionInput<T>` | the search field with a popup of suggestions, a `SearchInput`: the application's own objects as entries, the matching ones in a popup under the field with the typed parts in bold, chosen with the arrows and Enter or a click; the chosen entry as an event and a property |

The showcase's sidebar group *Form Inputs* starts with an *Overview* page: every input type in a row
(*Text Input*, *Password Input*, *Number Input*, *Spinner*, *Combo Input*, *Editable Combo Input*,
*Text Area Input*, *Path Input*, *Date Input*, *Cron Input*, *Switch Input*, *Search Input*), the
states default, focused, disabled, error, error with the focus, bound and read-only in columns,
every field filled and bindable, so that the types can be compared: equal heights, the same icons in
the same places, the same look per state. A switch cannot be bound, so its *Bound* cell stays empty.
The search input's row, the last, is built through the shell, as the search input is no form input:
its states are the shell's, and its *Bound* cell stays empty. The *Focused* and *Error, focused*
columns show the focus without having it, which only one field of a page can; the type names are
never shortened, the fields give way in a narrow window. One page per type follows, in this order
(the spinner is on the number input's, a switch is in the forms of the page *Form*), each with a
*States* card (every state side by side, with the type's own), a card that puts the input beside
other fields (all but the text area's page) and a field to *Try it out* with a switch for each
state:

- *Text Input*: beside a plain text field (at rest, with a prompt text, read-only, disabled); the
  try-out field's value shown in quotes with its length.
- *Password Input*: its own states the eye, revealed, read-only and bound with the eye; beside a
  plain text field and JavaFX's password field; a text field under the try-out field to paste into,
  to see what reached the clipboard.
- *Number Input*: its own states decimal, exponent, whole numbers, prompt text and the spinner's
  (spinner, step 0.25, bound, read-only, disabled, outside the range); beside a text field and a
  path input, and a spinner; the try-out switches *Whole numbers*, *Range 0 to 100*, *Arrows* and
  *Step 0.25*, with the showcase playing the application (a text that is no number an error, a
  number outside the range a warning).
- *Combo Input*: its own states the empty entry, with and without labels, a value not in the list;
  beside a plain text field; the try-out switches *Labels* and *Empty entry*.
- *Editable Combo Input*: its own states a text that is no suggestion and without suggestions;
  beside a plain text field and a combo input; a try-out field with fourteen suggestions and the
  switch *Suggestions*.
- *Text Area Input*: its own states no wrapping, more lines than rows, two rows and resized, each
  in a form row; the try-out switches *Wrap text*, *Prompt text* and the rows, and buttons that
  remember, restore and reset the dragged size.
- *Path Input*: beside a plain text field; the modes, filters, base directory, drop and paste, and
  the row's messages.
- *Date Input*: its own states a text that is no date, a date outside the bounds and a pattern of
  its own; beside a plain text field; the try-out switches *The next 30 days*, which sets the
  bounds, and *Format*, with the showcase playing the application (a text that is no date an error,
  a date outside the bounds a warning).
- *Cron Input*: its own six states first (Unix valid, Quartz valid, focused, an error by a
  Quartz rule, an error by the wrong format, disabled), then bound, variable missing, read-only,
  fixed format and empty with the placeholder; beside a plain text field and a combo input; the
  try-out switch *Format selectable* and a read-out of the field's value, format, problem and
  description.
- *Search Input*, with its own cards instead of the comparison: the states
  empty with the placeholder, focused with text, disabled and read-only; *Filtering a list*, a search
  field over sample workflows whose rows mark the matches; *Suggestions*, simple names (one too long
  for its row, ending in an ellipsis) beside person cards with the footer (*{0} of {1} people*),
  drawn by the page's own cell factory from the public API (the person type, the initials avatar
  and the card are the showcase's, not karthu-fx's); a try-out suggestion input that also filters
  its names, with its chevron, the switches *Disabled*, *Read-only* and *Chevron*, and a read-out of
  its text, its counter, its chosen entry and the last choice its handler heard.

The group ends with the page *Form*, a whole form (see *Form* below) beside a list of records, with
a choice of what the pretended server answers and the switches *Narrow place*, *Read-only* and
*Without footer*.

*Shell* (`FieldShell`): its children, left to right, are the type's leading graphic, if it has one
(the search input's magnifier), the content (the control the type wraps),
the trailing icons (`getIcons()`), the type's own controls (such as a divider and a chevron, or
stacked arrows) and the `{}` icon, always last; while bound the chip lies over the content. By
default it lays them out on one line: the content fills the shell left of the trailing nodes, which
sit at the right end in their order, centred vertically, 1px apart, 3px of padding after the last,
each as high as the content allows up to its own maximum height (an icon keeps its height, the
divider spans the content's height); the shell is as high as its content and grows in width only.
A leading graphic sits at the left end, centred vertically in the same way, and the content starts
right after it; it is no control (out of the tab order, mouse transparent, so a press on it focuses
the field as a press on the shell's empty space does), greys out with a disabled shell and stays
while read-only or bound. Without one, every field lays out exactly as before: the content starts
at the shell's left edge.
The right padding is the room after the last trailing node: a shell without one (a text or number
input that is not bindable, a password input without its eye) leaves it out, so its text reaches
the border as in a read-only shell, and a right-aligned number ends 4px from the border at rest and
read-only alike.
The content is the focus target unless the type names another; the icons and own controls are not
focus traversable, so Tab passes a field in one step. The shell styles the icons of `getIcons()`
but never changes their disabling: an icon is disabled by whoever added it (the path input disables
its browse icon while bound). Read-only takes the icons out of the shell; the own controls stay as
the type sets them, so a type hides those that change the value and keeps the others (a text area's
grip). One guard, `userMayChangeValue()` (protected), decides whether the user may change the value
now: not while disabled, read-only or bound; a frame's paste and cut, the path input's dialog and
drop and a type's arrows and lists ask it.

A field type builds on the shell through protected hooks: `setContent(Node)` (the control it wraps,
replaceable, as a password input swaps its masked and plain fields), `setFocusTarget(Node)` (a focus
target other than the content), `setLeadingGraphic(Node)` (one graphic left of the content, such as
a magnifier; null for none), `getOwnControls()` with `createDivider()` and `styleAsIcon(...)`,
`updateContentEditable(boolean)` (how the content and the own controls follow read-only and the
binding; by default a text input control is made editable or not) and `updateContentHidden(boolean)`
(how the value is hidden while bound; by default an empty clip), and, for a shape of its own (a text
area with the icons at the top), `layoutChildren()` and the size methods with the layout helpers
`trailingNodes()`, `layoutTrailing(...)`, `trailingWidth(...)`, `trailingPrefHeight(...)`,
`layoutChip(...)` and `chipInset()`.

*Alike in every type* (what the overview compares, and `FormInputsAlikeTest` checks across all
types): every single-line input is exactly as high as a plain text field in every state (the text
area keeps its rows); the `{}` icon sits at the same place at the right end, as large, beside the
first line; the chip starts where the text starts (4px in, the text field's padding), also in the
combo input, whose combo box has no padding of its own and whose cell holds the text; each state
draws the same border and background, and the focus in a field with a warning or an error the same
ring around its border; disabled dims every text and icon once, to the opacity of a disabled button,
also the combo input's shown value, which JavaFX's own stylesheet would dim a second time; the room
after the last icon exists only after an icon; the icons, chevrons, arrows, the eye and the grip are
out of the tab order. A type's own shape stays its own: the text area's icons at the top, the
number's right alignment.

*Frame* (`FieldFrame`): the shell's single-line layout around one text field, its content and focus
target. The frame's text field pastes through the protected `pastedText(String)` hook, which the
path input overrides.

| Style class | On | Look |
|---|---|---|
| `form-frame` | the shell (every input type but the switch and `NodeInput`), a `Region` | the text field's, from the rule it shares with `.text-field`: `-fx-field-color` with a 1px `-fx-control-border` (background layers, insets `0, 1`), radius 3; its own padding `0 3 0 0` in every state (the room after the last trailing node, left out by the layout while there is none, as while read-only without icons); on one line it grows in width, never in height |
| `form-shell-content` | the content, the control the type wraps | dimmed once with a disabled shell (opacity 1 inside it); a type removes its control's own frame and background in its own rules |
| `form-frame-text` | a frame's inner `TextField` (keeps `text-field`, also `form-shell-content`) | no border, no background, also while focused; the text field's padding from `.text-field` (`4`), so the text sits where it sits in a plain text field |
| `form-frame-icon` | each trailing icon, a `Button` that also carries `icon-button`, graphic only; also a type's own icon-like control styled with `styleAsIcon(...)` | the theme's icon button (transparent, hover `-fx-hover-color`, hand cursor, radius 3) with padding `3`; icon 14px in `-fx-text-secondary-color`, `-fx-text-color` on hover; its tooltip on hover names its shortcut where it has one (the chevrons and the spinner arrows have no tooltip, as JavaFX's combo box and spinner) |
| `form-shell-divider` | the shell's divider, a `Region` among a type's own controls (`createDivider()`), as before a chevron or the stacked arrows | a 1px line in `-fx-control-border` over the content's height, between the frame's top and bottom borders (background insets `1 0 1 0`) |
| `form-shell-leading` | the shell's leading graphic (`setLeadingGraphic(...)`), a region holding an icon, left of the content, where a type has one | padding `0 3 0 6` (the icon 6px from the outer edge, as a trailing icon ends 6px from the right edge, and with the content's own padding the same gap to the text as from the text to a trailing icon); its icon 14px in `-fx-text-secondary-color`, a trailing icon at rest, no hover; opacity 1 in a disabled frame (dimmed once) |

| Pseudo-class | On | Look |
|---|---|---|
| `:focus-within` | `form-frame` (JavaFX's own) | 1px `-fx-accent-color` border around text and icons together, the focused text field's |
| `:disabled` | `form-frame` | opacity 0.5, as a disabled button; the content (`form-shell-content`, a frame's inner text field), the leading graphic and the icons keep opacity 1, and so do the parts JavaFX's own rules would dim again inside it (a combo box's cell and editor, a text area's grip, the chip), so the shell is dimmed once, not twice (opacity multiplies down the scene graph) |
| `:warning` | `form-frame`, while its state is `WARNING` | 1px `-fx-status-paused` border around text and icons, also while focused (it replaces the focus border) |
| `:error` | `form-frame`, while its state is `ERROR` | 1px `-fx-error-border` border around text and icons, also while focused (it replaces the focus border) |
| `:warning:focus-within`, `:error:focus-within` | `form-frame`, a warning or an error with the focus | the state's border and around it a 2px ring in `-fx-accent-color` (border insets `-2`, radius 5), so both show at once; the ring lies outside the frame's bounds, as the toggle switch's, and the field's size does not change |
| `:drop-target` | `form-frame`, while a drag the input accepts hovers over it (the shell's, set by the input through the shell's protected `setDropTarget`, as the path input does; a refused drag sets nothing) | 1px `-fx-accent-color` border around text and icons, as the focus border; during the drag it replaces the warning and error borders, also while focused, then without the ring |
| `:readonly` | `form-frame`, while the input is read-only | the read-only text field's background, `-fx-readonly-bg`, with its 1px `-fx-control-border`; no padding of its own: without icons the layout leaves out the frame's room after them, and an own control that stays (the eye, the grip) keeps it; the focus border, the warning and error borders and the ring of the focus around them stay, on the read-only background; the icons are not shown |

*State* (`FieldState`: `NORMAL`, `WARNING`, `ERROR`): every input has one, `FormInput.stateProperty()`,
shown as `:warning` or `:error` (none while normal). Inside a form row the row sets it from all
its messages, the input's own and the application's together: `ERROR` if any message is an error,
else `WARNING` if any is a warning, else `NORMAL`; an info message never colours the input. An
input that stands alone gets its state set directly by the application. Replacing a row's input
moves the state to the new input and sets the old one back to normal.

*Read-only* (`FormInput.readOnlyProperty()`, shown as `:readonly`): the user can select and copy the
value but not change it, for example while a workflow runs. In a frame the text is not editable
(typing, cutting, pasting and deleting change nothing), no icon shows (the trailing icons leave the
shell and come back after, their own properties untouched; the `{}` icon hides; a type's own controls
stay as the type sets them), a bound shell shows its chip without the `×`, and no shortcut, drop or
dialog changes the value or the binding. Unlike a
disabled input, a read-only one is not greyed out and stays in the tab order, so the user can focus
it to copy. The application still sets the value, the binding and the state. Next to a plain text
field: a read-only text field shows no focus border (its `:readonly` rule follows `:focused` in
`base.css`), a read-only frame keeps it.

*Disabled* is the node's own `disable`: the shell and everything in it is dimmed once, as a disabled
button, and takes no input, no shortcut and no drop. A binding list that shows closes, and its
entries change nothing while the shell is disabled. Inside a form row the row is dimmed with it
(see *Row*, `:input-disabled`).

*Keyboard*, at the shell's focus target, a frame's text field (the icons are out of the tab order,
so Tab passes a field in one step; an icon's tooltip names its shortcut where it has one):

| Key | Does | Not while |
|---|---|---|
| Alt+Down | opens the path input's dialog (*Browse… (Alt+Down)*) | disabled, read-only, bound |
| Alt+Down | opens the date input's calendar (*Choose a date (Alt+Down)*), and closes the open one | disabled, read-only, bound |
| Arrows, Page Up, Page Down, Home | in the date input's open calendar: move through the days and the months, as in JavaFX's date picker, writing nothing into the field | the calendar closed: the text field's own |
| Enter, Space | in the date input's open calendar: the day the keys are on becomes the date, and the calendar closes | the calendar closed: the text field's own |
| Escape | in the date input's open calendar: closes it, keeps the text and is consumed, so a dialog stays open | the calendar closed: passes on |
| Alt+Down | in a text, password, number or text area input: nothing, as it has no choice to open (the single-line ones pass the key on unconsumed) | |
| Alt+Down, F4, Space | open the combo input's list (Alt+Up too, as in JavaFX's combo box) | disabled, read-only, bound |
| Up, Down | in the combo input's closed field: choose the entry before or after, as JavaFX's combo box does | disabled, read-only, bound |
| Alt+Down, F4 | open the editable combo input's full list (Alt+Up too, as in JavaFX's combo box); typing opens it filtered | disabled, read-only, bound |
| Up, Down, Page Up, Page Down, Home, End | in the editable combo input's open list: move the highlight (JavaFX's list keys), writing nothing into the field | the list closed: the text field's own |
| Enter | in the editable combo input's open list: the highlighted suggestion becomes the text; without one the list only closes | the list closed: the text field's own |
| Escape | in the editable combo input's open list: closes it and keeps the text | |
| Alt+Down | opens the cron input's format list (also while bound: only the expression is bound); in the open list Up and Down choose, Enter and Escape close it, as in JavaFX's combo box | disabled, read-only, the format fixed (then it passes unconsumed) |
| Enter | in the cron input: makes the error of an invalid expression due, and passes on (a dialog's default button still gets it) | |
| Escape | in the search input: empties a field with text and is consumed, so a connected list shows every entry again; in an empty field it passes on, so a dialog still closes | read-only (then it passes on) |
| Down, Alt+Down | in the suggestion input with its popup closed: open the popup, in the empty field with every entry, with text with the matches (typing opens it too) | disabled, read-only (then Down is the text field's) |
| Up, Down, Page Up, Page Down, Home, End | in the suggestion input's open popup: move the preselection one row, by the rows the popup shows (eight at most by default), to the first or the last row, stopping at the ends; the text field keeps the focus and the caret; with a modifier the text field's (Shift+Home selects) | the popup closed: the text field's |
| Enter | in the suggestion input's open popup: applies the preselected entry (its text into the field, the chosen entry, the handler); with nothing matching it only closes the popup | the popup closed: the text field's |
| Escape | in the suggestion input's open popup: closes it and keeps the text; a second Escape empties the field, as in the search input | |
| Tab | in the suggestion input's open popup: closes it without applying, and moves the focus on | |
| Up, Down | step a number input's value while its arrows show (the spinner) | disabled, read-only, bound, the arrows off |
| Ctrl+Space (the Control key on every platform) | opens the binding list (*Bind to a variable (Ctrl+Space)*) | disabled, read-only, the `{}` icon hidden |
| Backspace, Delete | unbind while bound, as the chip's `×` does | disabled, read-only |
| Escape | closes the binding list | |
| Shortcut+A, Shortcut+C, Shortcut+X | the text field's own: select all, copy, cut | bound: select all selects nothing, copy and cut give nothing (the value is hidden); cut also not while disabled or read-only |
| F1 | opens the help of the field's row and keeps it open (see *Row*) | the row has no help, disabled (then it passes on) |
| Page Up, Page Down | with a row's help kept open that is higher than the room: scroll it by what shows of it | open only while the mouse rests on the icon, or all of it in view (then they pass on) |
| Escape | with a row's help open: closes the help and is used up by it, wherever in the window the focus is | no help open (then it passes on) |
| Tab, Shift+Tab in a text area input | move the focus to the next or the previous field, as in every field (never a tab in the text) | |
| Ctrl+Tab in a text area input | inserts a tab in place of the selection | disabled, read-only, bound |

*Row* (`FormField`): a `VBox`, the label line above the input, the messages under it, 4px apart. It
takes any `FormInput` and only displays: the application decides what is required and which messages
(`FieldMessage`, a text and a `MessageSeverity`: `ERROR`, `WARNING`, `INFO`) apply, and words them;
the row shows each exactly as given (no capitalisation), puts no `!` marker beside the label and
never validates. In a `Form` the form does the application's part. An input may also report messages
of its own about its value (`FormInput.getInputMessages()`, by default none: an empty list that
never changes; an input returns the same list every time): the row shows them first, then the
application's (`getMessages()`), in the same look, follows the input's list as it changes, and moves
to the new input's list when the input is replaced. The label stands above the input; without a
label and not required there is no label line, unless there is a help. An input whose
`isLabelBeside()` says so, as the switch's does, has the label line beside itself instead, 8px after
it: that line (`form-field-beside`) has the text field's 4px above and below its text, so it is
as high as a frame and its text stands on the line of a frame's text, and a click on the label gives
the input the focus and presses it (the accessible action `FIRE`), while marking the label with the
mouse does not. The description is the label's tooltip (none while empty), and the label is the
accessible text of the input's focus target (a frame's text field), unless the application gave that
node one of its own. `labelVisible` (default true, from 1.1.0-RC3) takes the label away from above a
control with headings of its own; it stays the accessible text, and the asterisk and the help's icon
keep their line.

The help (`help`, Markdown, from 1.1.0-RC3) says what the field means, where a description of a few
words is not enough. While there is one, an icon stands at the end of the label line, after the
asterisk. The help opens in a popup while the mouse rests on the icon (150 ms, so that a mouse on
its way elsewhere opens none), and stays open after a click on the icon or F1 in the input: while
the user types, until Escape, a click outside the row or a second click on the icon. One help at a
time stays open in a window. It closes as well when the row leaves its window or is hidden, when its
input is disabled and when the text turns empty. It lies 2px under the field and its messages, its
text starting under the icon; where the screen has no room below it lies above the field, where
neither side has enough on the side with more, and it is kept within the screen's width: never over
the field. It is as high as its text, or else as the room on its side, in which the text then
scrolls, and wraps at 320px, without a zoom bar. No key enters it, so that the user types on:
nothing in it is a stop of the Tab key, and Page Up and Page Down scroll it from the field while it
is kept open. A link in it goes to the application's handler (`onHelpLinkAction`), nowhere without
one. The icon is out of the tab order, its accessible text is `helpIconText` (default *Help*), and
the help as plain text is the accessible help of the input's focus target, unless the application
gave that node one of its own.

The messages wrap at the row's width and never widen it: the row is as wide as its label line and
its input. A message is never cut off or shortened with an ellipsis, also in a parent that sizes it
without asking for its width, and its tooltip holds its whole text. The label and the messages are
selectable, read-only text (`form-selectable-text`, a `TextArea` without frame, background, padding
or scroll bars that looks like a label): the user selects them with the mouse and copies them with
Shortcut+C or the context menu, for example an error message into a search. They are not in the
focus traversal, and Tab inside one moves on. While its input is disabled (its own `disable` or
through a parent), the row shows `:input-disabled` and the label, the asterisk and every message are
dimmed as the input is, to the opacity of a disabled button, each once, so the whole row reads as
taking no input; the help's icon is disabled with the input, which dims it alike. The row does not
disable its texts, so they stay selectable and copyable; a row disabled through a parent of its own
has its texts disabled with it, as JavaFX disables every node below.

| Style class | On | Look |
|---|---|---|
| `form-field` | the row, a `VBox` | spacing 4 |
| `form-field-label-line` | the label line, an `HBox`: the label, the asterisk, the help's icon | none of its own above an input; beside one padding `1 0 1 0` |
| `form-field-label` | the label, a selectable text (`form-selectable-text`) | `-fx-text-secondary-color`, the text's size |
| `form-field-required` | the asterisk `*` after the label, a `Label`, shown while required | `-fx-status-error`, 2px after the label |
| `form-field-beside` | the line of an input with its label beside it, an `HBox`: the input, then the label line | spacing 8, padding `3 0 3 0`, to which its label line adds 1px above and below, so the switch, 18px high, makes it no higher than a frame, and as high as one without a label too; its `form-field-label` in `-fx-text-color` with the hand cursor, the default cursor while the input is disabled |
| `form-field-help` | the icon of the help after the label and the asterisk, a `Button` beside `icon-button`, Bootstrap `INFO_CIRCLE`, shown while there is a help | 13px, `-fx-text-secondary-color`, under the pointer `-fx-accent-color`, no background, 5px after the label, its middle at the middle of the label's capitals; the label line stays as high as without it |
| `form-help-popup` | what the help's popup shows, a `VBox` around the `form-help-scroll` | `-fx-raised-color` in a 1px `-fx-control-border`, radius 3; the view without a frame of its own, at most 320 wide, its document's padding 5 and 7; its tables and the copy buttons of its code blocks are no stops of the Tab key |
| `form-help-scroll` | what a help higher than the room scrolls in, a `ScrollPane` around the `markdown-view` | no background, no border and no padding of its own |
| `form-field-messages` | the box of the messages, shown while there is one | spacing 2 |
| `form-field-message` | each message, a wrapping selectable text (`form-selectable-text`) with its whole text as tooltip, in the list's order | 12px |
| `form-selectable-text` | the label and each message, a read-only `TextArea` | transparent, no padding, no scroll bars, also focused or read-only |

| Pseudo-class | On | Look |
|---|---|---|
| `:error` | `form-field-message` of severity `ERROR` | `-fx-status-error` |
| `:warning` | `form-field-message` of severity `WARNING` | `-fx-status-paused` |
| `:info` | `form-field-message` of severity `INFO` | `-fx-text-secondary-color` |
| `:showing` | `form-field-help`, while the help is open | `-fx-accent-color` |
| `:input-disabled` | `form-field`, while its input's node is disabled, by its own `disable` or through a parent | `form-field-label`, `form-field-required` and every `form-field-message` at opacity 0.5, as a disabled button (no colour of their own); the texts stay selectable |

*Text input* (`TextInput`): a single line of text, such as a name or a title, on the frame without
icons of its own, so it is a plain text field with the shell's `{}` icon, chip and state borders.
The value is the text exactly as it stands in the field: typed text stays as typed (never trimmed or
refused), a paste is inserted unchanged, the empty text is no value; checking it is the
application's, through the input's state. The prompt text is a property, empty by default (null
counts as empty): a text input asks for anything, so the application names what it asks for. It has
every state of the shell (warning, error, bound with the value kept, missing variable, read-only,
disabled) and no state of its own. Keyboard: the text field's own keys, Ctrl+Space and
Backspace/Delete for the binding; it has no choice, so Alt+Down passes it unconsumed. No rule of its
own in `base.css` (section *Text input*): the frame's rules draw it, with the frame's tokens.

| Style class | On | Look |
|---|---|---|
| `form-text-input` | the input, beside `form-frame`; its text field carries the frame's `form-frame-text`. The input never carries `text-input`, JavaFX's class of every text control, which only its inner text field has | the frame's |

A text input has no pseudo-class of its own: the shell's `:warning`, `:error`, `:readonly`, `:bound`
and `:disabled` apply.

*Password input* (`PasswordInput`): a shell around two text fields of one text, one shown at a
time: a masked one (a `PasswordField`, shown by default) and a plain one, shown while the text is
revealed; typing, the caret and the selection carry over. The value is the text as entered; the
prompt text is none unless the application sets one. Revealing is off unless the application allows
it per field (`revealAllowedProperty()`, default false): only then does the eye (Bootstrap `EYE`,
tooltip *Show password*) show as the input's own control, before `{}`. It reveals the text and gives
the field the focus; revealed, it shows the slashed eye (Bootstrap `EYE_SLASH`, tooltip *Hide
password*) on the hover background, and masks the text again. Leaving the field (another node takes
the focus, or the window loses it) masks the text again, and so do binding, disabling and revealing
no longer allowed; `revealedProperty()` tells the state, which only the user changes. A masked text
never reaches the clipboard: copy and cut do nothing, by shortcut (Shortcut+C, Shortcut+X,
Ctrl+Insert, Shift+Delete), by the context menu (whose *Copy* and *Cut* call the same methods) and
by code, and JavaFX's text fields start no drag. Revealed, the text behaves like a text field's. A
paste works masked and revealed, not while disabled, read-only or bound. The focus target is the
field shown, so it moves with revealing; a form row's label names either field. Bound: the text is
masked and hidden, the eye disabled. Read-only: the eye stays (revealing changes no value), the
masked text cannot be copied, the revealed one can. The field has no choice: Alt+Down passes it.
Rules in `base.css` under *Password input*; tokens: those of the frame, and `-fx-hover-color` and
`-fx-text-color` for the revealed eye.

| Style class | On | Look |
|---|---|---|
| `form-password-input` | the field, beside `form-frame` | the frame's, also the room after the eye while read-only |
| `form-password-masked` | the masked field, a `PasswordField` (keeps `text-field`, `password-field`), beside `form-frame-text` | a frame's inner text field: no border, no background |
| `form-password-plain` | the plain field, a `TextField`, shown while revealed, beside `form-frame-text` | a frame's inner text field: no border, no background |
| `form-password-reveal` | the eye, a `Button` beside `form-frame-icon` and `icon-button`, not focus traversable, shown while revealing is allowed | a trailing icon; tooltip *Show password* / *Hide password* |

| Pseudo-class | On | Look |
|---|---|---|
| `:reveal-allowed` | `form-password-input`, while revealing is allowed (the eye shows) | no rule of the theme's: a hook for an application's own stylesheet |
| `:revealed` | `form-password-reveal`, while the text is revealed | the slashed eye on `-fx-hover-color`, the icon in `-fx-text-color`, as under the pointer |

*Number input* (`NumberInput`): a frame for a number, without icons of its own, its text
right-aligned (the prompt text too), so numbers read as numbers. The value is the text exactly as
typed: a text that is no number stays in the field, so the user sees the typo and the application
reports it (as an error under the field, through the row); nothing typed is refused, corrected or
reverted. `toNumber()` gives the text as a `BigDecimal`, empty when it is no number: whitespace
around it is ignored, a dot is the decimal separator, there is no grouping, only ASCII digits count,
and an exponent is read as `BigDecimal` reads it (`1.0E21`, as `Double.toString` writes it); the
number keeps the decimals as written (`1.50` has two). While `wholeNumbersProperty()` is on (default
off), only an optional sign and digits are a number: `1.0` and `1e3` are none. `minProperty()` and
`maxProperty()` (`BigDecimal`, null for no bound) and `stepProperty()` (default 1) are the rules for
stepping the value; they never limit typing, so a typed value outside the range stays as typed, for
the application to report (the showcase reports it as a warning). The prompt text is empty unless
the application sets one, such as the range or the unit. Alt+Down passes the field (it has no
choice); Ctrl+Space, Backspace and Delete are the shell's. While bound, the chip lies at the left,
where it lies in every input. Rules in `base.css` under *Number input*; no token of its own. The
showcase's *Number Input* page shows every state, the number beside a text field and a path input,
and a field to try out (whole numbers, a range) on which the showcase plays the application.

*Spinner* (`arrowsVisibleProperty()`, default off): while on, the number input shows, after the
number, the shell's divider and two small stacked chevrons, up (Bootstrap `chevron-up`) above down
(`chevron-down`), each over half the content's height with its own hover background; the field
stays exactly as high as a text field. A press on an arrow focuses the field and steps once; held,
it repeats after 300 ms, then every 60 ms, as JavaFX's spinner does. Up and Down in the field step
(with a modifier they pass). The mouse wheel never steps, so scrolling a form changes no number. A
step adds or subtracts the step with `BigDecimal` arithmetic and stops at a bound; a number outside
the range (typed, never refused) lands on the nearer bound; an empty or invalid text gets the start
value, 0 forced into the range, and the next step goes on from there. The result is written without
exponent, with as many decimals as the number or the step has (`1.50` up by 1 is `2.50`, the start
value with the step `0.25` is `0.00`), the caret after it. A step of zero or below (null counts as
1), a minimum above the maximum and a number of more than 1000 digits written out give no rule to
follow: the step changes nothing. Bound, the arrows are disabled (dimmed as disabled icons);
read-only, the divider and the arrows are gone; disabled, the arrows are dimmed once with the field.
The arrows have no tooltip, as JavaFX's spinner. Rules in `base.css` under *Number input: spinner
arrows*, with the icon button's tokens (`-fx-hover-color`, `-fx-text-secondary-color`,
`-fx-text-color`) and the divider's `-fx-control-border`; no token of its own. The *Number Input*
page shows the spinner's states, a spinner beside the other fields and the try-out switches *Arrows*
and *Step 0.25*; the overview has a *Spinner* row.

| Style class | On | Look |
|---|---|---|
| `form-number-input` | the field, beside `form-frame` | the frame's; its inner text field (`form-frame-text`) right-aligned (`-fx-alignment: center-right`) |
| `form-shell-divider` | the spinner's divider, before the arrows (the shell's) | the shell's divider |
| `form-number-arrows` | the box of the two arrows, a `VBox`, an own control of the shell | spans the content's height; each arrow takes half of it |
| `form-number-up`, `form-number-down` | the up and the down arrow, `Button`s beside `icon-button` and `form-frame-icon`, graphic only, out of the tab order | the trailing icon's look with padding `0 4`, radius 2, the chevron centred at 10px; hover background `-fx-hover-color` over the arrow's half |

| Pseudo-class | On | Meaning |
|---|---|---|
| `:spinner` | `form-number-input`, while its arrows show (arrows on and not read-only) | no rule of the theme depends on it |

Otherwise the shell's `:warning`, `:error`, `:readonly`, `:bound` and `:disabled` apply.

*Combo input* (`ComboInput<T>`): a choice from a list, a shell around a non-editable `ComboBox<T>`
whose own frame, background, padding, arrow and focus look are hidden, so the field looks like a
text field; a chevron (Bootstrap `CHEVRON_DOWN`, styled as a trailing icon, no divider) sits right
before `{}`. The value is of any type (`valueProperty()`, null for none); the list offers
`getItems()` in their order, each shown with its display text (`displayTextProperty()`, a function
from value to text, by default `toString()`), so codes read as labels. The field shows the value's
display text, also for a value that is not in the list; without a value the prompt text (*Select a
value*) in the prompt colour. An optional choice (`emptyAllowedProperty()`) starts its list with the
empty entry (*(none)*, `emptyTextProperty()`), which sets the value to null. A click anywhere on the
field opens the list (a hand pointer over it), on the combo box, the chevron and beside them; a click
whose press closed the open list only closes it. Alt+Down, F4 and Space open it too (see
*Keyboard*). Bound, the chevron is disabled and no list opens, and the chip starts where the value's
text starts, 4px in as in every input; read-only, the display text is shown as text to select and
copy in place of the combo box, without chevron and `{}`. Disabled, the shown value is dimmed once,
as a disabled text field's text: JavaFX's own stylesheet dims a disabled list cell that shows a
chosen entry, so the cell keeps opacity 1 inside the dimmed shell. Rules in `base.css` under *Combo
input*; tokens: `-fx-text-placeholder-color` (the prompt), and the frame's. Every combo box that is a
shell's content (`form-shell-content`) loses its own look there, and its cells keep opacity 1 in a
disabled shell, so the editable combo input shares the rules, as it shares the one rule of the text
in place of the combo box (`form-combo-text`).

| Style class | On | Look |
|---|---|---|
| `form-combo-input` | the field, beside `form-frame` | the frame's; a hand pointer, the default one while bound, read-only or disabled |
| `form-combo-chevron` | the chevron, an own control of the shell, beside `form-frame-icon` and `icon-button` | the frame's trailing icon; disabled while bound, not shown while read-only |
| `form-combo-display` | the cell in the field that shows the value, the combo box's button cell (keeps `list-cell`) | the combo box's cell: padding `4`, so the text sits where a text field's does; `-fx-text-color`; opacity 1 in a disabled field (dimmed once, with the shell) |
| `form-combo-text` | the read-only text in place of the combo box, a `TextField` (keeps `text-field`, also `form-shell-content`) | no border, no background, also focused; the text field's padding |

| Pseudo-class | On | Look |
|---|---|---|
| `:prompt` | `form-combo-display`, while it shows the prompt text (no value) | `-fx-text-placeholder-color`, a text field's prompt colour |

*Editable combo input* (`EditableComboInput`): free text with suggestions, a shell around an editable
`ComboBox<String>` whose own frame, background, padding and arrow are hidden by the combo input's
rules (every combo box in a shell), so the field looks like a text field; the shell's divider and the
combo input's chevron sit right before `{}`. The value is the editor's text exactly as typed (null
counts as empty), as in a text input; it need not be a suggestion. `getSuggestions()` are texts:
typing (also deleting and pasting) opens the list with the suggestions that contain the text,
ignoring case letter by letter (no locale's rules: `ß` matches only `ß`), all of them while the text
is empty; when none contains it the list closes. The chevron and Alt+Down (F4, Alt+Up) open the full
list. In the open list the keys of JavaFX's list move the highlight without writing anything into the
field; Enter or a click chooses a suggestion, which becomes the text with the caret after it; Escape
closes the list and keeps the text; nothing is ever filled in by itself. A click whose press closed
the open list only closes it; leaving the field closes it. The prompt text is empty unless the
application sets one, as in a text input. Bound, the chevron is disabled and no list opens;
read-only, the divider and the chevron are gone and no list opens. While read-only or bound, a plain
text field (`form-combo-text`, as in the combo input) stands in for the combo box, so the hidden text
can be neither selected nor copied while bound and is selectable and copyable while read-only; the
focus moves with it. The filter is a pure rule in the non-exported package
`org.karthu.fx.form.suggestion`. Rules in `base.css` under *Editable combo input*; no token of its own
(the frame's, the divider's `-fx-control-border`, the icon's).

| Style class | On | Look |
|---|---|---|
| `form-editable-combo-input` | the field, beside `form-frame` | the frame's; the editor a text field's text cursor, never the combo box's hand |
| `form-shell-divider` | the divider before the chevron (the shell's) | the shell's divider; not shown while read-only |
| `form-combo-chevron` | the chevron (the combo input's), an own control of the shell, beside `form-frame-icon` and `icon-button` | the frame's trailing icon; disabled while bound, not shown while read-only |
| `form-combo-text` | the text in place of the combo box while read-only or bound, a `TextField` (keeps `text-field`, also `form-shell-content`) | no border, no background, also focused; the text field's padding |

The combo box's editor keeps JavaFX's `text-field` (transparent, padding `4`, from *ComboBox* in
`base.css`), so the text sits where a text field's does; in a disabled field it keeps opacity 1, so
the field is dimmed once. An editable combo input has no pseudo-class of its own: the shell's
`:warning`, `:error`, `:readonly`, `:bound` and `:disabled` apply.

*Text area input* (`TextAreaInput`): several lines in the shell. Its content is a text area whose
own frame, background and padding are gone, also while focused or read-only, so the shell draws the
border, the focus border, the state borders and the read-only background around it; its text sits
4px in, where a text field's sits, and its scroll bars show inside the shell. The value is the text
as typed, line breaks included. Lines wrap (`wrapTextProperty()`, default true), the field is four
rows high (`prefRowCountProperty()`) unless the user resized it, and the prompt text shows while it
is empty. The rows are measured as the area lays its lines out, in its font, so every text area of
one font is equally high wherever it stands (JavaFX's text area keeps a measure from before the
theme's styles came in, which made fields of one form differ by 6px). The `{}` icon (and any trailing icon) sits at the top right, in a band as high as the first
line with its room above and below, so it sits where it sits in a single-line field however tall
the field is; the grip sits at the bottom right, both in a column right of the text; while bound,
the chip lies at the top left in the same band. The grip (Bootstrap `GRIP_HORIZONTAL` turned to the
corner's diagonal, the resize cursor, tooltip *Drag to resize (double-click: default size)*) drags
the width and the height: the width never exceeds the room the parent gives (from the field's left
edge to the end of the parent's content, and a maximum width the application set), the height never
falls below two rows, and a double click goes back to the default size. `userSizeProperty()` holds
the dragged size, null for the default size; the application may store it and set it to restore it,
karthu-fx stores nothing. While set, it is the field's preferred size and its maximum width, so a
parent that fills its width does not stretch the field, and its width is bounded at every layout as a
drag is: a restored size, or a parent that narrows after a drag, never makes the field wider than
the room the parent gives (the property keeps the size as set); while null the field fills such a
parent, as a text area does. A preferred width the application sets on the field itself wins over the user's
size, as for any region. Read-only keeps the grip (resizing changes no value) and the room after it;
disabled dims the grip with the shell and it does nothing. Tab and Shift+Tab move the focus on,
Ctrl+Tab inserts a tab.

| Style class | On | Look |
|---|---|---|
| `form-text-area-input` | the field, beside `form-frame` | the frame's, also the room after the grip while read-only, as the grip stays |
| `form-text-area-text` | the text area (keeps `text-area`, also `form-shell-content`) | no border, background or padding, also while focused or read-only; its scroll pane without background and padding, its content transparent with padding `4` |
| `form-text-area-grip` | the grip at the bottom right, a `StackPane` holding its icon, not focus traversable | padding `3`, cursor `se-resize`; icon 14px in `-fx-text-secondary-color`, turned −45°, `-fx-text-color` on hover; in a disabled field opacity 1 (dimmed once) and the default cursor |

*Path input* (`PathInput`): a frame with the browse icon as its trailing icon, which shows what the
field wants: a file (Bootstrap `FILE_EARMARK`) in the open and save modes, a folder (Bootstrap
`FOLDER`) in the directory mode, changing with the mode. It
opens the file or directory dialog of its `PathMode` (open, save, directory), as Alt+Down in
the field does; its tooltip is *Browse… (Alt+Down)*. The dialog is the field's `PathChooser`,
JavaFX's file and directory dialogs unless the application replaces it. The value is the text as
typed. The prompt text is *Select a file* (open, save) or *Select a folder* (directory) unless the
application sets one.

*File filters* (`PathFilter`, `getFilters()`): the open and save dialogs list the field's filters in
their order with the first selected, then *All files* (pattern `*`) as the last, so that a file with
an unexpected extension can still be chosen; the application never adds *All files* itself. Without
filters the dialog shows every file without a filter list; the directory mode ignores the filters.
Filters change the dialog only, never the field's look.

*Base directory and last directory* (`baseDirectoryProperty()`, `DirectoryMemory`): a choice below
the field's base directory is entered relative to it with `/` (`files/data.csv`, the base itself as
`.`), any other absolute. The dialog starts in the folder of the path in the field, else in the last
used directory, else in the base directory, else in the home folder; saving suggests the file name in
the field. A choice or a drop remembers a directory itself and a file its folder, as the file
system says; a path that does not exist yet (a new file to save) remembers its folder, in the
directory mode the path itself. The last directory lives in a `DirectoryMemory`, one shared by all path inputs of an
application. It starts in memory; an application keeps it across restarts by setting
`DirectoryMemory.preferences(...)` on its own Java Preferences node as the shared memory at start-up
(the showcase does), and a host without Java Preferences (such as a native image) sets a memory on
its own store. Neither changes the field's look. Details in the JavaDoc of `PathInput` and
`DirectoryMemory`.

*Drop, paste and long paths*: a file dragged onto the field (in the directory mode a directory) is
entered like a dialog choice, relative below the base and remembered; while the field accepts the
drag, the frame shows `:drop-target`, the accent border. It accepts exactly one existing entry of its
mode's kind, whatever the filters say, and not while disabled, read-only or bound; a refused drag
looks like no drag and passes the field, so a container around it may still take it. A path pasted in one pair of double quotes (the Windows Explorer's *Copy as path*) loses the quotes,
any other paste stays as it is. When the field loses the focus, its value changes while it has none,
or a choice or drop is entered, the caret goes to the end, so a narrow field shows the file name; the
text's tooltip shows the whole value while there is one.

| Style class | On | Look |
|---|---|---|
| `form-path-input` | the field, beside `form-frame` | the frame's |
| `form-path-browse` | the browse icon (a file, or a folder in the directory mode), beside `form-frame-icon` | the frame's trailing icon |

| Pseudo-class | On | Meaning |
|---|---|---|
| `:open`, `:save`, `:directory` | `form-path-input`, exactly one at a time | the field's mode: open a file (the default), save a file, choose a directory; no rule of the theme depends on it |

*Date input* (`DateInput`): a date without a time of day, a frame with the calendar icon (Bootstrap
`CALENDAR3`) as its trailing icon. The value is the text exactly as typed; `toDate()` reads it,
empty when it is no date, and the application reports that, with the field's `exampleText` in the
message or in the help, never as the prompt text, where a date looks like a value. The field writes
dates in the short form of the system's locale with the year in four digits, or in the application's
`pattern`; it reads that form, with or without leading zeros, and the ISO form, and no other. A
change of the pattern writes the field's date in the new format and leaves any other text.

*Calendar*: the icon, or Alt+Down, opens JavaFX's calendar under the field, above it where the
screen has no room below, and over it only where neither side has room for a whole calendar, as in
an interface shown large, in the look of the date picker's popup (`date-picker-popup`): at the
month of the field's date with that day selected, else at today. A day chosen is written into the
field, the calendar closes and the focus stays in the text. Days outside `min` and `max` are greyed
out, in `-fx-text-disabled-color` at half opacity, and cannot be chosen; the bounds check nothing
that is typed. Details in the JavaDoc of `DateInput`.

| Style class | On | Look |
|---|---|---|
| `form-date-input` | the field, beside `form-frame` | the frame's |
| `form-date-calendar` | the calendar icon, beside `form-frame-icon` | the frame's trailing icon |

*Cron input* (`CronInput`): a schedule as a cron expression, on the frame: the expression in the
text field, then the format selector, then `{}`, no divider. The text is in the module's monospace
family (see *Markdown view*, Monospace), set on the text field inline, the family only, so it keeps
the frame's size; its line is lower than the frame's own font's, so the input keeps the height of a
plain text field, the text centred. The value is the expression exactly as typed (spaces, lower
case); a paste turns tabs and line breaks into spaces, which JavaFX's text field would drop, joining
the fields. `formatProperty()` (`CronFormat`, never null: null counts as `QUARTZ`, the default) is
the syntax the input checks the text against with rules of its own (non-exported package
`org.karthu.fx.form.cron`); `formatSelectableProperty()` (default true) lets the application fix it.
`problemProperty()` and `descriptionProperty()` (read-only) follow the text and the format at once:
the message of the first broken rule, or the plain text of a valid expression, both empty while the
text is empty (whitespace only counts as empty) or the input bound. The placeholder names the
format's fields: `unixPromptTextProperty()` (*min hour day month weekday*) and
`quartzPromptTextProperty()` (*sec min hour day month weekday [year]*). The info line is the input's
own message (`getInputMessages()`, at most one): the description as an info message at once, also
while typing; the problem as an error message once due — when another node takes the focus from the
text field, on Enter, on a change of the format (the user's choice or the application's), and when
the value is set other than by typing (so a broken saved schedule shows when the form opens) — then
live until the text is valid or empty, after which a new error waits for the next due point; nothing
while empty or bound. A row shows it above the application's messages and colours the frame by it.
Only the user's choice of a format converts a valid expression of the old format when nothing is
lost (the same schedule, single spaces, weekdays as names: `0 9 * * 1-5` becomes
`0 0 9 ? * MON-FRI`, and back `0 9 * * MON-FRI`); anything else (an invalid text, Unix's *day 1 or
Monday*, a weekday step, Quartz's seconds, year, `L`, `W`, `#`) stays as it is and is checked
against the new format. Nothing is converted while bound or while the application has bound the
value. A format the application sets (`setFormat`, a binding) never converts: the text stays and is
checked against the new format, its error due at once, as for a value the application sets. So an
application that loads a saved value and its format shows the same in either order and never
rewrites the stored expression, not even through a value bound both ways.

The format selector is a small non-editable combo box of the two formats: JavaFX's frame and arrow
gone, a background of its own, radius 3, the format's name and a small chevron (Bootstrap
`CHEVRON_DOWN`), centred in the frame and lower than it, exactly as wide as its widest entry, so the
field does not change with the format. A click opens its list, Alt+Down in the text field too (see
*Keyboard*); it is not focus traversable and never takes the focus, which stays in the text field. It
stays usable while bound (only the expression binds). While the format is fixed or the input
read-only, the format's name stands in its place as plain muted text, without chevron and hover, and
nothing opens. Read-only: the text selectable and copyable, `{}` hidden, the info line as usual.
Disabled: text, selector and `{}` dimmed once with the whole row (`:input-disabled`), the info line
included. Rules in `base.css` under *Cron input*; tokens: the frame's, and
`-fx-selection-neutral-color`, `-fx-button-hover-color`, `-fx-button-pressed-color` (the selector), `-fx-text-color` (its name),
`-fx-text-secondary-color` (its chevron, the plain format text); no token of its own.

| Style class | On | Look |
|---|---|---|
| `form-cron-input` | the input, beside `form-frame`; its text field carries the frame's `form-frame-text` | the frame's; the text in the monospace family at the frame's size |
| `form-cron-format` | the format selector, a `ComboBox` (keeps `combo-box`), an own control of the shell, shown while the format is selectable and the input not read-only | `-fx-selection-neutral-color`, no border, radius 3, padding 0, `-fx-button-hover-color` under the pointer, `-fx-button-pressed-color` while its list shows; its cell padding `1 5 1 6`, the name in `-fx-text-color`, 4px gap, the chevron 10px in `-fx-text-secondary-color` (`-fx-text-color` under the pointer); JavaFX's arrow gone; opacity 1 in a disabled frame (dimmed once) |
| `form-cron-format-text` | the format's name as plain text, a `Label`, an own control of the shell in the selector's place while the format is fixed or the input read-only | `-fx-text-secondary-color`, padding `0 6`, no background, no hover; opacity 1 in a disabled frame |

A cron input has no pseudo-class of its own: the shell's `:warning`, `:error`, `:readonly`,
`:bound` and `:disabled` apply.

*Switch input* (`SwitchInput`): the `ToggleSwitch` as a form input, without a shell, so it has no
frame, icon or chip and keeps the switch's own look, size, focus ring and disabled look. The value
is whether it is on. In a row its label stands beside it (*Row* above). The warning and the error
draw a 1px ring around the track, 1px apart from it and inside the focus ring, so that both show at
once; the ring takes no room. Read-only it keeps its colours and its place in the tab order, takes
the focus with a click and with Tab, and ignores clicks, Space and a screen reader's press. It
offers no binding: its `FieldBinding` is never bindable and never bound, whatever is set on it.
Rules in `base.css`, section *Switch input*.

| Style class | On | Look |
|---|---|---|
| `form-switch-input` | the input, the region around its `toggle-switch` | aligned center-left, no colour of its own |

| Pseudo-class | On | Look |
|---|---|---|
| `:warning`, `:error` | `form-switch-input` | the ring around `toggle-switch-track` in `-fx-status-paused`, `-fx-error-border` |
| `:readonly` | `form-switch-input` | the switch without the hand cursor |

*Another control* (`NodeInput`): a control of the application's own, or one of the library that is
no form input, without a shell, so it keeps the look it has anywhere. The warning and the error draw
a 1px frame around it, 1px apart from it, beside the control's own border and focus border; the
frame takes no room. Read-only disables the control, which shows its own disabled look, while the
row's label stays as it is: only an input that is disabled itself dims its row. With
`disabledWhenReadOnly` off the control stays enabled and shows its own read-only look. It offers no
binding, as the switch. Rules in `base.css`, section *Another control*.

| Style class | On | Look |
|---|---|---|
| `form-node-input` | the input, the region around the control | no look of its own |

| Pseudo-class | On | Look |
|---|---|---|
| `:warning`, `:error` | `form-node-input` | the frame in `-fx-status-paused`, `-fx-error-border`, radius 5 |
| `:readonly` | `form-node-input` | none; the control is disabled, unless `disabledWhenReadOnly` is off |

*Search input* (`SearchInput`): a search field in the look of the form fields, on the frame: the
magnifier (Bootstrap `SEARCH`) as the shell's leading graphic, the text with the placeholder
*Search*, and the clear button `×` (Bootstrap `X`) at the right end, an own control of the shell
styled as a trailing icon, shown while there is text and the field is neither disabled nor
read-only. It is no `FormInput`: it has no value in the form sense, no label row, no messages of its
own, and its binding stays not bindable, so the `{}` icon never shows. The field does not enforce
it: its binding is the shell's, whose properties an application can still set, so an application
leaves it so (a search field made bindable or bound would show the `{}` icon or the chip like any
field). `textProperty()` is the text
field's own text; `promptTextProperty()` defaults to *Search* (null counts as empty), so an
application can translate it. A click on the `×` empties the field and keeps the focus in the text
field, or gives it to the text field; its tooltip and accessible text are `clearTextProperty()`
(default *Clear*). Escape empties a field with text and is consumed; in an empty
field, and while read-only, it changes nothing and passes on, so a dialog around the field still
closes. The magnifier, the `×` and the arrows are out of the tab order: Tab passes the field in one
step.
Read-only: the text can be selected and copied, not changed, the `×` hides, the magnifier stays.
Disabled, also through a parent: the field is dimmed once with the magnifier, as a disabled button,
and the `×` hides.

The text is a search, matched by one rule (non-exported package `org.karthu.fx.form.search`): it
is split at any run of whitespace into words, and an entry matches when every word occurs as a
contiguous part of its text, case and accents folded on both sides (*zurich* finds *Zürich*,
*zürich* finds *Zurich*; *ß* and *ss*, ligatures and other scripts beyond their accents are not
folded). An empty search, or whitespace only, matches every entry and marks nothing. A connected
`MarkdownView` folds alike but takes the text as one piece, not as words.

The field filters a list or searches a view, one at a time: connecting one ends the other.

- **List filter:** `filter(FilteredList<T> list, Function<? super T, String> text)` connects the
  field to one list, giving the text of each entry (the one its row shows): the field sets the
  list's predicate on every change of the text, the list filtered by the current text at once. A
  second call replaces the connection, `filter(null, null)` ends it; the list connected before gets
  every entry back (its predicate null) and no longer follows the text. The lists hold the field
  only weakly, so a long-lived application list never keeps a dropped field alive.
- **View search:** `search(MarkdownView view)` connects the field to a Markdown view: the view takes
  the field's text as its search text, and from then on the two stay equal both ways, the empty
  field being the view's `null` search. A second call replaces the connection, `search(null)` ends
  it; the view connected before keeps its search and no longer follows the text. A view whose
  search text is bound one way is refused (`IllegalArgumentException`). While there is text, Enter
  goes to the view's next match and Shift+Enter to its previous one, in the view's direction, both
  consumed, also without matches, so a default button does not fire; in a `SuggestionInput` Enter
  applies the preselected entry while the popup shows. Two arrows between the counter and the `×`
  go through the matches with the mouse: the up arrow (Bootstrap `CHEVRON_UP`) to the match above,
  towards the document's start, the down arrow (`CHEVRON_DOWN`) to the match below, whatever the
  direction; each one's tooltip and accessible text name what it does in the current direction,
  `previousMatchTextProperty()` (*Previous match*) or `nextMatchTextProperty()` (*Next match*). The
  arrows are disabled without matches and with the field, and work while it is read-only. Text of
  whitespace only is no search for the view: the field shows neither the arrows nor the counter for
  it, as for an empty field. Control+F and F3 are the application's. The view holds the field only
  weakly.
- **Counter:** while a list is connected and there is text, or a view and there is text other than
  whitespace only, a counter between the text and the `×` shows the state of the search through
  `matchCountFormatProperty()`, default *{0} of {1}*: for a list the matches (the filtered list's
  size) and all entries (its source's size), for a view the current match counted from 1 (0 without
  matches) and the number of matches, *3 of 12*. `{0}` and `{1}` are replaced wherever they occur,
  everything else shows as it is (null shows nothing), so a translation never fails. It follows the
  text, the filtered list and the source list, also a change the filtered list does not show, or the
  view's matches and current match. With no match it carries `:no-match`, in the warning colour. It
  stays while read-only and disabled (it changes nothing), dimmed once with a disabled field.
- **Marks:** `highlight(String text)` returns a new `TextFlow` (`search-highlight`) for the
  application's own cells, whose runs (`Text`, `search-text`) show the text with every occurrence
  of every word of the search in runs of their own (`search-match`), overlapping and touching ones
  merged, in the positions of the original text (a mark on *Zürich* covers *Zü* exactly). It
  follows the search text by itself; the field holds it only through a weak listener, so a cell
  that drops it for a new one leaks nothing. An empty text is one empty run, which keeps a line's
  height. One node per text and cell: it shows the text it was created with. A text the
  application shows bold, such as a name, is a highlight node with the style class `search-strong`
  added: its runs bold, its marks underlined, as a bold mark would not show in a bold text.

Rules in `base.css` under *Search input*: the counter's and the marks'; the frame's, the leading
graphic's and the trailing icon's draw the rest, the arrows included. Tokens: `-fx-text-secondary-color` (the counter),
`-fx-status-paused` (the counter with no match), `-fx-text-color` (the runs), `-fx-accent-color`
(the marks); no token of its own.

| Style class | On | Look |
|---|---|---|
| `form-search-input` | the field, beside `form-frame`; its text field carries the frame's `form-frame-text` | the frame's |
| `form-search-icon` | the magnifier, a `StackPane` holding the icon, the shell's leading graphic beside `form-shell-leading` | the leading graphic's: 6px from the outer edge, 14px in `-fx-text-secondary-color`; dimmed once with a disabled field |
| `form-search-count` | the counter, a `Label`, an own control of the shell before the arrows and the `×`, not focus traversable; shown while a list is connected and there is text, or a view and there is text other than whitespace only | `-fx-text-secondary-color`, the text's size, padding `0 4`; opacity 1 in a disabled frame (dimmed once) |
| `form-search-up` | the up arrow (Bootstrap `CHEVRON_UP`), a `Button` beside `form-frame-icon` and `icon-button`, an own control of the shell after the counter, not focus traversable; tooltip *Previous match* forward, *Next match* backward; shown while a view is connected and there is text other than whitespace only | the frame's trailing icon; disabled without matches (the icon button's opacity 0.5), dimmed once with a disabled field |
| `form-search-down` | the down arrow (Bootstrap `CHEVRON_DOWN`), a `Button` beside `form-frame-icon` and `icon-button`, an own control of the shell after the up arrow, not focus traversable; tooltip *Next match* forward, *Previous match* backward; shown while a view is connected and there is text other than whitespace only | as `form-search-up` |
| `form-search-clear` | the clear button `×`, a `Button` beside `form-frame-icon` and `icon-button`, an own control of the shell, last before `{}` (which never shows), not focus traversable; tooltip *Clear* | the frame's trailing icon (hover `-fx-hover-color`, the icon in `-fx-text-color` under the pointer); shown while there is text and the field is neither disabled nor read-only |
| `search-highlight` | a highlight node, a `TextFlow` from `highlight(...)`, wherever the application puts it | — |
| `search-text` | each run of a highlight node, a `Text` | `-fx-text-color` |
| `search-match` | a marked run, beside `search-text` | in an application's cell (a `search-highlight` outside a suggestion popup): bold in `-fx-accent-color`; in a suggestion popup see *Suggestion input* |
| `search-strong` | set by the application on a highlight node whose text it shows bold, such as the name on a card, beside `search-highlight` | its runs bold, its marks (`search-match`) underlined as well, wherever it stands; no colour of its own |

| Pseudo-class | On | Look |
|---|---|---|
| `:no-match` | `form-search-count`, while nothing matches (*0 of 2*, with a view *0 of 0*) | `-fx-status-paused` |

Besides, the shell's `:readonly` and `:disabled` apply.

*Suggestion input* (`SuggestionInput<T>`): a search input with a popup of suggestions under it,
everything of the search input included (magnifier, placeholder, `×`, Escape, the matching rule; it
can also filter a list and hand out highlight nodes). `getItems()` are the application's own
objects, none null; of each entry `itemTextProperty()` gives the text that goes into the field and
that its row shows (default `String.valueOf`), `searchTextsProperty()` the texts the search is
matched against (default the item text alone; give every text the row shows, so every match shows
its mark).

- **Opening:** typing (also deleting and pasting) opens the popup once the text holds a word: the
  matching entries in the order of the items, the first preselected; it follows the typing, the
  first match preselected again, and closes when no word is left. Down or Alt+Down open it too: in
  the empty field with every entry, with text with its matches, and so does a click on the chevron
  (see *Chevron*). It never opens on the focus alone,
  never for a text the field puts in itself or the application sets while the text field has no
  focus (one set while it has the focus counts as typed), never while disabled or read-only. With no
  match it stays open with one line, `noMatchesTextProperty()` (default *No matches*), in the list's
  place.
- **Popup:** under the field, above it where the screen has no room below, and never over it; as
  wide as the field, up to `visibleRowCountProperty()` rows (default 8; below 1 counts as 1), each
  as high as it is, and never higher than the screen has room on that side, then it scrolls; Page Up
  and Page Down move as many rows. The height is measured
  from the rows' own heights, already before the list has laid out a row, so the popup's window
  opens at its final height. Its content is a `PopupControl`'s, built at once; its window shows only
  in a shown window. The list never takes the focus: the field handles the keys (see *Keyboard*), so
  the text field keeps the focus and the caret. A click on a row applies its entry. It closes when
  the text field loses the focus, the window moves, the field becomes disabled or read-only, or the
  mouse is pressed in the window outside the field and the popup (the press still acts there); a
  press in the field itself, such as one that moves the caret, keeps it open, and the `×` closes it
  as it empties the field.
- **Chevron:** off by default, so the field lays out as a search input; `chevronVisibleProperty()`
  turns it on (since 1.1.0-RC2): the combo input's chevron (Bootstrap `CHEVRON_DOWN`, a trailing
  icon) at the field's right end, after the `×`, so the field works as a filterable combo box for
  the mouse too. A click opens the popup as Down does (every entry in the empty field, the matches
  with text) and gives the text field the focus; a click while the popup is open only closes it, the
  text kept (its press, in the field, kept the popup open). Out of the tab order; greyed out while
  the field is disabled or read-only, when a click does nothing. Its tooltip and accessible text are
  `chevronTextProperty()`, default *Show suggestions*; null or empty, no tooltip.
- **Rows:** by default the item text on one line through `highlight(...)`, its marks bold; a text
  longer than the row is clipped after the last character that fits whole, an ellipsis (`…`,
  `form-suggestion-ellipsis`) after it, the highlight node keeping the whole text and its marks.
  `cellFactoryProperty()`, a plain JavaFX `Callback<ListView<T>, ListCell<T>>` (null for the
  default row), draws the application's own rows, of any height, such as a card of a person, each
  text through `highlight(...)` (a bold name with `search-strong`). The application's cell does
  nothing for clicks or the selection: the field makes a click on any row apply its entry, and the
  theme draws any row (`list-cell`) in the popup's look, the preselected one (`:selected`) in the
  selection colours, the runs of its highlight nodes in `-fx-selection-text-color`, the marks keeping
  their look. A new factory builds the shown rows anew.
- **No row wider than the popup**: every row, the default one and the
  application's, gets the list's width (beside the vertical scroll bar while the list scrolls),
  whatever it asks for: the field sets each row's preferred width to zero, so no row pushes the
  list wider, and the popup never scrolls sideways. The row clips or wraps what does not fit, as it
  chooses (a highlight node, a text flow, wraps by itself); the popup's height is measured with the
  rows at that width.
- **Footer:** off by default; `footerVisibleProperty()` turns it on, under the rows (also under *No
  matches*). On the left the matches and all entries through `footerCountFormatProperty()`, default
  *{0} of {1}* (filled like the search input's counter: *2 of 14*, *2 of 14 people*), following the
  typing and the entries; on the right `footerHintTextProperty()`, default *↑↓ select · Enter apply ·
  Esc close*. Null shows nothing.
- **Applying**, in this order: the popup closes; the text becomes the item text, the caret at its
  end, without the popup opening again and without the chosen entry being cleared;
  `chosenItemProperty()` becomes the entry; `onItemChosenProperty()`, a `Consumer<T>`, receives it.
- **Chosen entry:** read and write. Any other change of the text, the user's or the application's,
  makes it null, so the field and the chosen entry never contradict each other. Set by the
  application, an entry puts its item text into the field without opening the popup (one that shows
  closes); null leaves the text alone. A bound chosen entry is left alone. The handler hears only the
  user's choices.
- **Changing entries** (items, item text, search texts) while the popup is open filter it again; the
  preselection stays on the same entry (`equals`) while it matches, else goes to the first.

Rules in `base.css` under *Suggestion input*, after the search input's: the popup's frame, its list
and rows, the line *No matches*, the marks in the popup and the footer; the chevron is drawn by the
frame's trailing icon rules. Tokens: `-fx-control-border`
(the popup's frame, the line above the footer), `-fx-field-color` (the popup's frame),
`-fx-hover-color` (a row under the pointer), `-fx-selection-color` and `-fx-selection-text-color` (the preselected row),
`-fx-text-color` (a row's marks), `-fx-text-secondary-color` (*No matches*, the footer); no token of
its own.

| Style class | On | Look |
|---|---|---|
| `form-suggestion-input` | the field, beside `form-search-input` and `form-frame` | the search input's |
| `form-suggestion-chevron` | the chevron (Bootstrap `CHEVRON_DOWN`), a `Button` beside `form-frame-icon` and `icon-button`, the shell's last own control, after the `×`, not focus traversable; tooltip *Show suggestions*; shown while turned on | the frame's trailing icon, as the combo input's `form-combo-chevron`; disabled while read-only (the icon button's opacity 0.5), dimmed once with a disabled field |
| `form-suggestion-popup` | the popup's content, a `VBox` holding the list or the line | the popup's frame, as a combo box's list: `-fx-control-border` 1px around `-fx-field-color`, radius 3, padding 1 |
| `form-suggestion-list` | the popup's list, a `ListView` (keeps `list-view`), never focused; its rows list cells (`list-cell`), by default the item text through `highlight(...)`, else the application's cells | no frame, no background of its own; a row padding `4 8`, `-fx-hover-color` under the pointer, the preselected row (`:selected`) `-fx-selection-color` |
| `form-suggestion-ellipsis` | the ellipsis of a default row whose text does not fit, a `TextFlow` beside `search-highlight` holding one run (`search-text`), shown only while the text is clipped | the look of the row's plain runs, by the rules of `search-highlight` and `search-text`; no rule of its own |
| `form-suggestion-empty` | the line *No matches*, a `Label` in the list's place | `-fx-text-secondary-color`, padding `4 8` |
| `form-suggestion-footer` | the footer under the list or the line, an `HBox`, shown while turned on | a 1px `-fx-control-border` line above it, padding `4 8`, spacing 12 |
| `form-suggestion-footer-count` | the footer's count on its left, a `Label`, never shortened | `-fx-text-secondary-color`, 12px |
| `form-suggestion-footer-hint` | the footer's key hints on its right, a `Label`, shortened first where the room is short | `-fx-text-secondary-color`, 12px |
| `search-match` | a marked run in the popup (a `search-highlight` inside `form-suggestion-popup`) | bold in `-fx-text-color`, also underlined in a `search-strong` highlight node; on the preselected row the runs in `-fx-selection-text-color`, the marks keeping their look |

A suggestion input adds no pseudo-class of its own: the search input's and the shell's apply.

*Binding* (`FieldBinding`, one per input through `FormInput.getBinding()`): an input can take its
value from a variable, which karthu-fx knows by name only. The application fills the candidates
(`BindingCandidate`: a name and an optional detail, such as the type), sets the bound name to show a
binding and the missing flag when its variable is gone, and listens to the bound name. Binding never
changes the value: while bound it is kept, hidden, and shows again after unbinding. The texts are
properties of the binding with English defaults: *Bind to a variable (Ctrl+Space)*, *Remove
binding*, *No variable fits*, *This variable does not exist*. In a `Form` the form does the
application's part, from the variables it was given: the candidates, each with its current value as
the detail, and the missing flag.

The binding appears in the shell. An input without one, the switch and `NodeInput`, cannot be bound.
The `{}` icon (Bootstrap `BRACES`) is the shell's last trailing node while the binding is bindable
or bound and the input is not read-only. It and Ctrl+Space in the field open the binding list under
the icon. While bound, a chip with the bound name and a small `×` (Bootstrap `X`) lies over the
hidden content where its text starts, and the `{}` icon takes the bound look. The input disables its
own icons and controls that act on the value (the path input's browse icon); the shell leaves an
application's icons as the application set them. The hidden value cannot be selected, copied or cut.
The focus target stays where it is (a frame's text field): a click on the chip, beside it or on its
`×` focuses it, as does a choice in the binding list. Backspace or Delete unbind, as the `×` and
*Remove binding* do. Read-only, the `{}` icon hides and the chip has no `×`.

The binding list is a context menu: one entry per candidate (its name, then its detail muted, the
bound one checked), or the disabled *No variable fits* without candidates; while bound, a separator
and *Remove binding* follow. Choosing an entry binds or switches, *Remove binding* unbinds; the
user's binding, switching and unbinding clear the missing flag before they set the bound name.
Rules in `base.css` under *Frame: binding*; tokens: `-fx-accent-tint-color` (added for the binding),
`-fx-accent-tint-text-color`, `-fx-status-error`, `-fx-error-border`, `-fx-field-color`,
`-fx-readonly-bg`, `-fx-hover-color`,
`-fx-text-color`, `-fx-text-secondary-color`.

| Style class | On | Look |
|---|---|---|
| `form-frame-bind` | the `{}` icon, beside `form-frame-icon` and `icon-button` | a trailing icon; while bound the icon in `-fx-accent-tint-text-color` on `-fx-accent-tint-color` (the hover tint on top) |
| `form-chip` | the chip, a `Label` with the bound name, over the hidden text, where the text starts | `-fx-accent-tint-text-color` text on `-fx-accent-tint-color`, radius 3, padding `0 1 0 6` (`0 6 0 6` in a read-only frame, without the `×`); as high as the text, centred, never higher than the text field's content; shortened with an ellipsis when the room is short |
| `form-chip-remove` | the chip's `×`, its graphic, a `Button` that also carries `icon-button`, not focus traversable; none in a read-only frame | padding `0 1`, radius 2, icon 12px in `-fx-accent-tint-text-color`; tooltip *Remove binding* |
| `form-binding-menu` | the binding list, a `ContextMenu` (keeps `context-menu`) | the theme's context menu |
| `form-binding-candidate` | a candidate's entry, a `CheckMenuItem` whose graphic holds the texts | the theme's check menu item; its graphic 8px from the check |
| `form-binding-name` | the candidate's name, a `Label` in the entry's graphic | `-fx-text-color` |
| `form-binding-detail` | the candidate's detail, a `Label` after the name (none without a detail) | `-fx-text-secondary-color`, 12px after the name |
| `form-binding-remove` | the entry *Remove binding*, after a separator, while bound | the theme's menu item |
| `form-binding-empty` | the entry *No variable fits*, disabled, without candidates | the theme's disabled menu item |

| Pseudo-class | On | Look |
|---|---|---|
| `:bound` | `form-frame`, while bound | the `{}` icon's bound look; the chip shows, the text is hidden |
| `:missing` | `form-chip`, while the bound variable is missing | outlined: a 1px `-fx-error-border` border on `-fx-field-color` (`-fx-readonly-bg` in a read-only frame), text and `×` in `-fx-status-error`; tooltip *This variable does not exist* |
| `:disabled` | `form-frame` | the chip and its `×` keep opacity 1 inside the dimmed frame, so they are dimmed once |

**Form** (`Form`, package `org.karthu.fx.form`) — a whole form for one record: sections of fields on
the canvas, one card each, and a footer that closes it at the bottom. The cards keep together what
belongs together, and the footer is the one place that says where the record stands. Every field is
a *Row* of the form fields, so nothing of a field's look is the form's.

- The content is no wider than 860px and stands at the left: a longer line of fields is hard to read
  across. 12px between the sections.
- The footer stays at the bottom while the sections scroll. The scroll bar (12px) comes and goes
  over the empty 16px at their right, so that no field moves when it does.
- From 600px of the section on, its title and its text stand in a column of 240px at the left and
  the fields 24px beside them. Below that the text stands 4px under the title and the fields 10px
  under the text. The text is quieter and smaller than the fields, which the reader came for.
- A folded section shows its title and, where the fields stood, one line in the quiet text colour
  that ends with an ellipsis and then has its whole text as tooltip. The chevron stands before the
  title and points right while the section is folded, down while it is not.
- A section's fields lie in six equal columns, 12px apart, the lines 10px apart (the form's own
  measures, in code). Where they have less than 430px, each takes the whole width. A field is
  measured at the width it has, so a message that fits takes one line and nothing below it stays
  empty. The inputs of a line stand at one height: a switch beside a text field stands beside the
  field and not beside its label.
- The footer from left to right: the actions, the legend, then at the right end the progress sign
  (16px), the status, *Discard* and *Save*, 8px apart, 16px before *Discard* and after the actions.
  It is as high as its buttons. Where it is narrow the legend hides first. Where less than 120px are
  left for the status, the actions take a line of their own above, 8px apart, which goes by the
  width alone, so that the footer keeps its height while the status changes. At last the status ends
  with an ellipsis and has its whole text as tooltip. The buttons keep their width, and while the
  application is asked the look they had, so that none turns grey for a moment.
- Only *Save* has the accent colour. Changes that are not saved are no error, so the status names
  them in the warning colour and the quiet text colour comes back once they are saved.
- Under a field that takes its value from a variable stands the variable's current value, in the
  quiet look of a message that is no fault. Its line breaks show as spaces, and after 200
  characters, or after 60 in the list of the variables, it ends with an ellipsis. A variable that is
  gone shows in the error colour at once, at its chip, in the message and at the tab.
- The tabs stand in a strip at the top, 28px high, on the ground of the footer, and the first title
  begins over the edge of the cards. The strip is the theme's tab pane, and no title stands above
  it. One tab alone has no strip.
- After a tab's title, 3px away, is a place of 20px for its mark, also while there is none, and the
  title has the room it takes in bold. So no tab moves when a mark comes or another tab is chosen. A
  number stands on the colour of its message, a star for an empty required field has the error
  colour, and a dot for changes is quiet.
- A section says at the right end of its title's line how many of its fields have an error, or else
  a warning, in the colour of a message of that kind. Only what the reader sees under the fields
  counts.
- Above the footer, on the same ground and with a line of its own above, stands the list of the
  fields to fix while there is one: an icon, a few words and the labels, 8px after the icon and 10px
  apart, in as many lines as they need. The box has the colour of its kind at the edge, 3px wide at
  the left, and no coloured ground, since the links in it have to be read. A field that is right by
  now is no link any more but quiet text after a tick, in the same place and as high as the link, so
  that the box keeps its height. A link that was followed looks like the others. With several tabs
  the quiet title of each stands before its fields.
- An answer of the server about the whole stands in the same box, as a text that wraps, up to 110px
  high and then with its whole text as tooltip. Fields after a text of several lines stand on a line
  below it. At the right end of the box, in the middle of its height, an icon closes it. An error
  and a success differ by the icon too, never by the colour alone.
- In a dialog (`FormDialog`) the form fills the window up to its frame. The title stands in the
  platform's title bar alone, and the footer is the dialog's button bar: *Cancel* stands where
  *Discard* stands in a window, and the main button keeps the accent colour. Over a read-only form
  there is *Close* alone, at the right end and without the accent colour. By itself the window is as
  large as the fields need, at least 400 by 240px and at most the screen.
- Rules in `base.css`, section *Form*. Tokens: `-fx-canvas-color`, `-fx-surface-color`,
  `-fx-control-border`, `-fx-text-color`, `-fx-text-secondary-color`, `-fx-link-color`,
  `-fx-status-paused`, `-fx-status-error`, `-fx-status-normal`.

| Style class | On | Look |
|---|---|---|
| `form` | the form, a `Region` | `-fx-canvas-color` |
| `form-tabs` | the strip of the tabs, a `tab-pane` without content, from the second tab on | the theme's tab pane, 28px high, 4px before the first tab |
| `form-tab-title` | the title of a tab, a `Label` | `-fx-text-secondary-color`; `-fx-text-color` under the mouse, and bold as well in front |
| `form-tab-room` | the title once more behind the title, a `Label` that never shows: it keeps the room the title takes in front | bold |
| `form-tab-mark` | the mark after the title, a `Label` | 11px, bold, 15px high, radius 8, `-fx-text-secondary-color` |
| `form-tab-mark-room` | a number of two digits behind the mark, a `Label` that never shows: it keeps the room of a mark, 20px or as wide as two digits are in the font | as the mark |
| `form-tab-note` | the line of a tab with nothing to fill in, a `Label` | `-fx-text-secondary-color` |
| `form-scroll` | the view on the sections, one for each tab, a `ScrollPane` | transparent, no border, no padding |
| `form-content` | the sections, one below the other | padding `12 16 16 16`, spacing 12, at most 860px wide |
| `form-section` | a section: its title, its text and its fields | `-fx-surface-color`, 1px `-fx-control-border`, radius 3, padding `12 14 14 14` |
| `form-section-head` | the line of the title; none for a section without one | spacing 6 |
| `form-section-fold` | the chevron before the title of a section that folds, a `Button` beside `icon-button`, Bootstrap `CHEVRON_RIGHT` and `CHEVRON_DOWN` | the theme's icon button |
| `form-section-title` | the title, a `Label` | 14px, bold |
| `form-section-text` | the text, a `markdown-view` as high as it is | no background and no padding of its own, 12px, paragraphs `-fx-text-secondary-color`, links `-fx-link-color`; its tables and the copy buttons of its code blocks are no stops of the Tab key |
| `form-section-summary` | the line of a folded section, a `Label` | `-fx-text-secondary-color` |
| `form-section-state` | the number of errors or warnings at the end of the title's line, a `Label`, shown while there are any | 12px, bold |
| `form-grid` | the fields of a section, each a `form-field` | no look of its own |
| `form-notice` | the place between the sections and the footer where the form speaks about the whole record, shown while there is something to say | `-fx-surface-color`, a 1px `-fx-control-border` line above, padding `6 16` |
| `form-notice-box` | what stands there: an icon (Bootstrap `EXCLAMATION_CIRCLE`, `CHECK_CIRCLE`), the words, the fields | `-fx-canvas-color`, border `1 1 1 3`, radius 3, padding `4 8` |
| `form-notice-text` | the words, a `Label` | the theme's label |
| `form-notice-link` | a field of the list that is wrong, a `Hyperlink` | the theme's link |
| `form-notice-solved` | a field of the list that is right by now, a `Label` after Bootstrap `CHECK` | `-fx-text-secondary-color`, the tick `-fx-status-normal` |
| `form-notice-tab` | the title of a tab before its fields in the list, a `Label` | `-fx-text-secondary-color`, 8px more before it |
| `form-notice-close` | the icon that closes what stands there, a `Button` beside `icon-button`, Bootstrap `X` | the theme's icon button, 16px icon, padding 2 |
| `form-footer` | the line below the sections | `-fx-surface-color`, a 1px `-fx-control-border` line above, padding `8 16` |
| `form-action` | the button of an action, a `Button` | the theme's button |
| `form-legend` | the legend *\* required*, a `Label` | 12px, `-fx-text-secondary-color` |
| `form-progress` | the sign that the application is asked, a `ProgressIndicator`, shown meanwhile | the theme's, 16px |
| `form-status` | the status, a `Label` | `-fx-text-secondary-color` |
| `form-discard` | *Discard*, a `Button` | the theme's button, at least 80px wide |
| `form-save` | *Save*, a `Button` that also carries `primary-button` | the theme's primary button, at least 80px wide |
| `form-dialog` | the content of a dialog's window, around its `form` | no look of its own |
| `form-cancel` | *Cancel* in a dialog, *Close* over a read-only form, a `Button` in place of `form-discard` | the theme's button, at least 80px wide |

| Pseudo-class | On | Look |
|---|---|---|
| `:foldable` | `form-section`, while the reader can fold it | the title has the hand as mouse pointer |
| `:changed` | `form-status`, while a field is changed | `-fx-status-paused` |
| `:error` | `form-section-state`, while it counts errors | `-fx-status-error` |
| `:warning` | `form-section-state`, while it counts warnings | `-fx-status-paused` |
| `:error` | `form-tab-mark`, while it counts errors | `-fx-canvas-color` on `-fx-status-error` |
| `:missing` | `form-tab-mark`, while a required field is empty and no error shows | `-fx-status-error` |
| `:warning` | `form-tab-mark`, while it counts warnings | `-fx-canvas-color` on `-fx-status-paused` |
| `:error` | `form-notice-box`, while something keeps the record from being saved or what was asked for failed | border and icon `-fx-status-error` |
| `:success` | `form-notice-box`, once all of it is right or an action is done | border and icon `-fx-status-normal` |

---

## 5. Notes for implementation
- Window chrome: native OS title bar — style content only (no custom title bar). JavaFX does not
  colour the title bar: it stays as the platform draws it, in both schemes.
- Two stylesheets, load order: `base.css` then the scheme in effect (`dark.css` or `light.css`).
- The scheme: an application chooses it for all its windows with
  `ThemeManager.setAppearance(Appearance)`: `LIGHT`, `DARK` (the default, while the application
  chooses nothing) or `SYSTEM`, which follows the light or dark setting the
  platform reports, also when it changes while the application runs (Dark where the platform
  reports none). A change restyles every themed scene at once, shown or not, with its open
  popups, menus and tooltips. `ThemeManager.colorSchemeProperty()` holds the scheme in effect,
  System resolved, for colours an application sets in code.
- The scale: `InterfaceScale` shows every themed scene and its popups at one factor, as a transform
  around the application's root. Style rules, metrics and font sizes stay as they are at 100 %, and
  the application's root keeps the style class `root`, so a rule on `.root` holds once at every
  scale. The region the library puts around that root carries no style class.
- Pseudo-classes `:light` and `:dark`: the root of every themed scene carries the one of the
  scheme in effect, also a root that replaces it, so an application gives a colour of its own a
  value per scheme as a token of its own (never an `-fx-` name), under `.root:light` and
  `.root:dark`, and its rules use the token. Its stylesheets go on the scene after
  `ThemeManager.apply(Scene)`, which replaces the scene's stylesheets; a change of the scheme
  replaces only the scheme's stylesheet and leaves the application's in place.
- The pseudo-class sits on the roots of themed scenes only. A control's popup (a context menu, a
  tooltip, a combo box's list) looks its colours up through the control that owns it, so the
  application's tokens reach it. A plain `javafx.stage.Popup` is a window with a scene of its own:
  its content's styleable parents end at that scene's root, which carries no `:light` or `:dark`,
  so a token the application defines only under `.root:light` and `.root:dark` does not reach it.
  Theme the popup's scene too, `ThemeManager.apply(popup.getScene())` before it first shows: its
  root then carries the pseudo-class and follows every change, and the popup takes its owner's
  stylesheets, the application's included, each time it shows. Or define the tokens on a style
  class the popup's content carries, from the theme's own tokens, which reach it in both schemes.
- A new token goes into `dark.css` and `light.css` alike, at the same place: the two define the
  same tokens in the same order, which a test checks. A rule beyond `.root` in one (the production
  badge's) has its counterpart in the other.
- A native image that names the theme's resources one by one (GraalVM's resource configuration)
  names all three stylesheets of `/org/karthu/fx/theme/css/`: `base.css`, `dark.css` and
  `light.css`. Without `light.css` the theme has no colours to load for Light and logs the missing
  stylesheet.
- Smoothing: `-fx-font-smoothing-type: lcd` belongs to `Text` alone and is not inherited, so
  `base.css` sets it on `.text` (the text inside labels, buttons and inputs) and on the type
  `Text` (plain text nodes, such as a `TextFlow`'s runs), never on `.root` or a control. JavaFX
  falls back to gray by itself where LCD cannot work (a transparent background), and so in a node
  cached as a bitmap, which is why the theme's scroll pane skin caches no viewport (*Scroll panes*).
  Don't cache a node with text (`setCache(true)`) in the theme's scenes.
- No Modena fallback: `ThemeManager.apply(Scene)` loads `base.css` + the stylesheet of the scheme
  in effect, `dark.css` (the default) or `light.css`, and a change of the scheme replaces the one
  with the other in every themed scene.
- Don't introduce new literal hex in component rules — add a token instead.
