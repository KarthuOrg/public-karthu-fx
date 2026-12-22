# Prototype: reply-reactions

**Question:** Can a reader answer one particular message so that the others see which message the answer belongs
to, and jump to it? Can a reader put a heart, a thumbs-up or a thumbs-down on a message in one or two clicks? And
does the conversation stay calm while it gets quotes and reactions?

**Component in focus:** `ChatView` (karthu-fx-core, `org.karthu.fx.chat`): its message card, the input and the
cards' context menu. The window shows two readers at once. Lena is on the left, with the showcase's chat and all her
rooms. Anna is on the right, with three of the same rooms, as her own client shows them. Ben, Carl and Dora act from
the panel.

**My defaults** (from the request; each one is up to the user):

- **Reply:** while the pointer is on a message, a small bar shows beside the bubble with *Reply* and the three
  reactions. *Reply* puts a bar above the input. It shows *Reply to Anna* and the message's first line, with ✕ to
  cancel. The cursor goes into the input. The sent message carries a quote at the top of its bubble: a bar in the
  author's avatar colour, the author's name and up to two lines of the message. A click on the quote scrolls to the
  original message and makes it flash.
- **Reactions:** ❤ 👍 👎 as chips at the bottom of the bubble, each with its count. The reader's own reaction is
  marked. A click on a chip puts the reader's reaction there or takes it back. The tooltip names who reacted.
  Each person has one reaction per message: a new one replaces the old one (a switch in the panel: *several*).
- **Keyboard:** the cards' context menu (right click, menu key) offers *Reply* and the three reactions too. Escape
  in the input cancels the reply.
- A reply waits per room, like the draft: open another room, come back, and it is still there.

**Variants:** F1 is the default: the hover bar holds *Reply* and the three reactions directly. F2: the hover bar holds
*Reply* and a smiley, which opens the three reactions. The panel switches between Bootstrap icons and emoji
characters for the reactions.

**Out of scope:** the real backend and its protocol (the prototype's `Backend` stands in), notifications and unread
counts for a reaction, a quoted message that is not loaded yet (older pages), replying to a file of a group,
translations, screen readers, persistence.

## The flow

Both readers start in the direct conversation Lena – Anna.

1. Lena points at Anna's *Perfect, I'll fix § 7. Can you send me the price list?* → the bar beside the bubble shows
   ↩ ❤ 👍 👎.
2. Lena clicks ↩ → above her input: *Reply to Anna*, the quoted line and ✕; the cursor is in the input.
3. Lena types *Here it is, the 2027 list.* and presses Enter → her message shows the quote at its top; the reply
   bar is gone.
4. On Anna's screen the message arrives with the same quote.
5. Anna clicks the quote → her list scrolls to the original message, which flashes.
6. Lena points at *The signed contract is back :)* and clicks ❤ → a chip *❤ 1*, marked as hers. Anna sees *❤ 1*,
   and its tooltip says *Lena*.
7. Anna clicks the chip → *❤ 2*. She puts 👍 on Lena's reply → Lena sees *👍 1* on her own message.
8. Lena clicks 👎 on the contract message → her ❤ becomes 👎 (one per person): *❤ 1 👎 1*.
9. In *School parents*, Lena replies to Anna's *Does anyone know whether they need a packed lunch?*. Ben, Carl and
   Dora react from the panel → chips with counts, and tooltips with their names.
10. Lena starts a reply and presses Escape → the bar is gone and her text stays. She starts a reply, opens another
    room and comes back → the reply is still there.
11. Keyboard: in Lena's list a message has the focus. The menu key opens *Reply* ❤ 👍 👎 above *Copy text*.
12. Lena deletes her message that Anna replied to → Anna's quote says *Message deleted*.

## How it is built

- Lena's side is the showcase's `ChatShowcaseViewModel`, wired to a real `ChatList` and `ChatView` as
  `ChatShowcaseController` does. Anna's side is a second `ChatModel` with her as the reader and three rooms that
  mirror Lena's. Copies keep the source message's **number**, so both sides use the number as the message's id.
- The product has no replies and no reactions: the prototype keeps them in maps of its own `Backend`
  (`room#number → number`, `room#number → reaction → people`).
- **The card is decorated from outside.** The prototype wraps the list's cell factory (`.chat-messages`). It watches
  each card's `.chat-bubble`. Whenever the card puts its content into the bubble (`setAll`), the prototype moves
  that content into a box of its own: the quote above it and the chips below it. The hover bar is an unmanaged child
  of that box, placed beside the bubble, or above its top corner where there is no room beside it.
- The message behind a cell comes from the row's `toString()` (`Message[message=ChatMessage[12, anna]]`), because
  `ConversationRow` is package-private.
- The context menus: a filter on the list after the view's own adds *Reply* and the reactions to the list's menu.
  The text's own menu (`MarkdownView.contextMenuCallback`) gets them by wrapping the card's callback.
- The reply bar sits in the input's parent `VBox`, before `.chat-input`. Escape is a filter on `.chat-input-text`.
- **A card that grows must keep the list at the newest message.** Without that, the chip on the last message was cut
  off at the list's lower edge (`walk-02/11`). The prototype scrolls back to the end after a refresh if the last row
  was fully visible before it (`VirtualFlow.scrollTo`). The real card needs this from `ConversationScroll`.
- The picker of F2 is anchored to the hover bar, and the bar disappears when the pointer leaves the card. So the
  picker closed as soon as the pointer moved onto it (`walk-03/33`). The bar now stays while the picker is open
  (`walk-04/02`).
- What the product would need (API questions for the grilling): a reference on `ChatMessage` to the message it
  answers; reactions per message that the host fills (`ChatMessage.getReactions()`: reaction → people?); an
  `onSend` that carries the reply target, or an `onReply`; an `onReact(message, reaction, on)`; a way to bring a
  quoted message that is not loaded into the list; texts in `ChatTexts` (*Reply*, *Reply to {0}*, *Message deleted*,
  the reactions' names, the chip's tooltip).

## What the prototype showed

Walked by Claude on the Desktop display. Walks 01 to 03 are the flow; `walk-03` is the whole flow, steps 1 to 12,
after the fixes. `walk-04` holds the variants. `highlights.png` shows the key screens on one image.

- **The flow works end to end, with few actions.** A reply takes four: point at the message, ↩, type, Enter
  (`walk-03/01` to `03`). A reaction takes two: point at the message, click the reaction (`06`).
- **The quote inside the bubble** reads as part of the message and looks the same on both sides (`walk-03/03`). In
  a group, a reply to a reply quotes only the message it answers, with no nesting (`18`).
- **Jumping:** a click on the quote scrolls Anna's list to the original message and makes it flash for 1.6 s
  (`walk-03/04`). The list then keeps its keyboard-focus frame on that message, the product's own focus look. It
  stays visible after the flash and looks like a selection.
- **Hover bar:** it sits beside the bubble, towards the middle (`walk-03/05`). For the reader's own messages it sits
  left of the trash. Where there is no room beside the bubble, it sits above the bubble's top corner: for a wide
  bubble on the right (`15`), and for an own message on the left (`26`). At the list's upper edge that corner place
  is cut off (`26`).
- **Chips:** each shows its count, the reader's own chip is marked, and the tooltip names who reacted (*Heart: Lena
  / Click to add yours*, `walk-03/07`). One reaction per person: 👎 replaced Lena's ❤ (`12`). With the switch
  *several*, ❤ and 👍 stand side by side (`walk-04/06`). Three people's reactions read well as *❤ 2 👍 1* (`17`).
- **The reply waits per room, like the draft.** Another room shows no bar. Back in the room, the bar and the text
  are there again (`walk-03/22` to `24`). Escape cancels the reply and keeps the text (`21`).
- **Keyboard:** the menu key on a focused message offers *Reply*, ❤, 👍 and 👎 above *Copy text* (`walk-03/25`).
  The chips cannot be reached from the keyboard; the menu reaches every reaction.
- **A deleted message:** a quote of it says *Message deleted* on both sides (`walk-03/28`). The deleted message
  loses its own quote and chips with its content.
**Decided by the user (2026-12-22): F1.** The hover bar holds *Reply* and the three reactions directly (`walk-03/05`, `06`); the smiley with a picker (F2) is out.

**Decided by the user (2026-12-22): one reaction per person and message.** A new reaction replaces the reader's old one: 👎 in place of ❤ (`walk-03/12`). A click on the reader's own chip takes it back. The switch *several* (`walk-04/06`) is out.

- **F1 or F2:** F2 costs one more click and a popup on top of the list (`walk-04/02`). With three reactions, F1 puts
  them right where the pointer is.
- **Emoji characters render monochrome:** JavaFX on Linux does not draw the colour font Noto Color Emoji
  (`walk-04/04`). The theme's icons in colour look clearly better and look the same on every platform.
- Not walked: a reply to a file message or to a secret. The quote shows 📎 and the file name, or 🔒 *Secret* and
  its label, never the value. A quote of a message that is not loaded says *not loaded*; a click does nothing.

## Open for the grilling

- The hover bar is settled (F1). Does the set of reactions stay at three? A list of the host's own would need
  room in the bar, or a picker after all.
- Icons or emoji characters? Emoji characters render monochrome on Linux.
- Does a reaction, or a reply to my message, notify me, count as unread or ring? Does the list show it?
- A quoted message that is not loaded: should the view load older pages until it finds it, or ask the host?
- After the jump: only the flash, or also the keyboard focus on the message (its frame stays)?
- The reactions of a deleted message: gone (as in the prototype) or kept?
- Can the reader take back a reply's reference, or edit the message? The chat has no editing yet.
- Who may reply and react: also in the personal room (*Notes*), and in a room the reader was removed from (no
  input, so no reply; and reactions)?
- The search: does a quote's text count as a hit in the reply?
- Screen readers: the accessible text of a quote and of the chips. Should the chips be in the tab order?
- The order of the chips: fixed (❤ 👍 👎, as in the prototype) or in the order of the first reaction?
