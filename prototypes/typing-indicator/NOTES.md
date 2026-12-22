# Prototype: typing-indicator

**Question:** When someone writes in a room, how should the others who are in that room see it, so that the
conversation feels alive, the hint never stays after the message is there, and nobody's writing goes out where it
should not? Three places to compare:

- **A, a line under the input:** *Anna is typing ···* in small, quiet text in a line that is always reserved, so
  nothing moves when it comes and goes.
- **B, in the header:** the line under the room's title (the members, or *Online* in a direct conversation) turns
  into *Anna is typing ···* while someone writes.
- **C, a bubble at the end of the conversation:** a card like an arriving message, with the writers' avatars and
  three moving dots, between the last message and the input.

**Component in focus:** `ChatView` (karthu-fx-core, `org.karthu.fx.chat`), and `ChatList`'s rows for the receivers'
rule *all online members*. The window shows two readers at once: Lena (left, the showcase's chat with all her rooms)
and Anna (right, three of the same rooms, as her own client shows them). Ben, Carl, Dora and the other parents are
simulated from the panel.

**What goes out (the broadcast):** the reader's input sends *typing* to the room when the text turns non-empty and
then every 3 s while the reader keeps typing; it sends *stopped* when the text is empty again, when the message goes
out, when the reader opens another room, and after 5 s without a key. A receiver drops a writer 6 s after the last
*typing* by itself, so a client that vanishes leaves no hint behind. A message from a writer ends their hint at the
same moment. Nothing goes out in the personal room, and nothing while the reader has *Show me online* off.

**Who receives:** a switch in the panel. *Room open*: only those who have the room open right now ("who are in the
chat"). *Online members*: every member online; those with another room open see it in the list's row.

**Out of scope:** the real backend and its protocol (the prototype's `Backend` stands in), a delay of the network,
translations, the secret mode's own field (it broadcasts like text), accessibility announcements.

## The flow

Variants: F1 = A, F2 = B, F3 = C, F4 = the user's choice, C in groups and B in direct conversations (the default;
also in the panel on the right). Both readers start in *School parents*, a group of twelve.

1. Lena clicks into her input and types *Hi all, does anyone have the list for Friday?* → Anna sees
   *Lena is typing ···* (where the variant puts it); the panel logs *typing → Anna*.
2. Lena waits without a key → after 5 s her client sends *stopped*; Anna's hint goes away.
3. Lena types one more word and presses Enter → the message shows in both views; Anna's hint ends with it, it does
   not linger.
4. Lena types, then takes it all back (Ctrl+A, BackSpace) → *stopped* goes out at once, Anna's hint goes.
5. Anna types in her input → Lena sees *Anna is typing ···*.
6. *Dora types* and *Ben types* in the panel while Anna still writes → *Anna, Dora and Ben are typing*; one more
   (*Carl types*) → *Several people are typing*.
7. Dora's message arrives → the hint loses her and keeps the others.
8. Anna opens *Family* → with *Room open* she no longer gets Lena's typing in *School parents*; with
   *Online members* her client would mark the room in her list. Shown on Lena's side: *Ben types in Release 1.1*
   while Lena has *School parents* open → Lena's row *Release 1.1* shows *typing* (rule *Online members* only).
9. Lena switches *Show me online* off and types → nothing goes out; the panel says why.
10. The direct conversation Lena – Anna: B shows *typing ···* in place of *Online*.

## How it is built

- Lena's side is the showcase's `ChatShowcaseViewModel`, wired to a real `ChatList` and `ChatView` as
  `ChatShowcaseController` does. Anna's side is a second `ChatModel` with her as the reader and three rooms that
  mirror Lena's (same ids, same `ChatPerson` objects); a message added on one side is copied to the other.
- The prototype adds members to *School parents* (twelve in all), so the header and the names run long, as a real
  parents' group does.
- The indicator is not in the product: the prototype finds the view's parts by their style classes and adds to
  them: variant A and C a node in the box above/below `.chat-input`, variant B a label in `.chat-header-names`,
  hiding `.chat-subtitle` and `.chat-members` while someone types; the list's marker is a label added to
  `.chat-list-row`, found by `.chat-list-title`. The real `ChatView` needs a place of its own for it, and the
  `ChatRoom` a list of who is typing that the host fills (`typingProperty`?).
- The reader's typing is read from the text of `.chat-input-text`; the product needs a handler for it on
  `ChatView` (`onTyping(room, boolean)`?) that the view calls with the timing above. The view swaps a room's draft
  into the text area before a listener of the model hears of the new room: the prototype ignores a change of the text
  that comes with a change of the room, or the restored draft would count as typing (`walk-05/03`).
- The bubble's avatars copy the library's `Avatar` (package-private): its style classes and the colour rule of
  `ChatFormat.avatarColour`. Reflection did not reach it: `proto.py` opens the packages of the module the prototype
  builds on (the showcase), not those of its dependency `org.karthu.fx`.
- The panel's log leaves out the keepalives (every 3 s per writer, they buried everything else); *Log every keepalive*
  shows them, the state counts them.

## What the prototype showed

Walked by Claude on a private display, walks 01 to 05 and 08; walk 04 is the whole flow (`shots/walk-04/sheet.png`).

**Decided by the user (2026-12-21): C in groups, B in direct conversations.** In a group the bubble with the writers'
avatars stands between the last message and the input (`walk-08/02`); in a direct conversation *typing ···* takes the
place of *Online* under the other person's name (`walk-08/03`). Back in the group, the server's state brings the
bubble at once (`walk-08/04`).

**Decided by the user (2026-12-21): only who has the room open receives** (*Room open*, the default). A reader in
another room gets nothing of it and the list shows nothing (`walk-04/10`); the rule *Online members* with its list
marks (`walk-04/11`, `14`) is out. So `ChatList` needs nothing; the host tells its backend which room is open (the
model's `openRoom`, which it watches already), and the backend sends who types there when a room opens.

- The broadcast works as described: Lena's first key reaches Anna at once (`walk-04/01`), 5 s without a key take it
  back (`02`), emptying the text takes it back at once (`06`). After Enter no *stopped* goes out: the hint stays the
  half second until the message is there and ends with it, without a gap and without lingering (`04`).
- Several writers: *Dora, Ben and Carl are typing*; from four on *Several people are typing* (`08`). A message ends
  only its author's part (`09`).
- A: quiet and nothing moves, but it lies at the window's lower edge under the input's tool row, where the eye seldom
  is (`01`).
- B: in a direct conversation *typing ···* in place of *Online* reads naturally (`14`). In a group it takes the place
  of the members while someone types, at the top, far from the newest messages.
- C: next to where the message will appear, with the writers' avatars; when it comes, the list stays at the newest
  message (`08`, `09`). It costs one line of the conversation while it shows.
- Opening another room sends *stopped (opened another room)*; coming back to a room with a draft sends nothing until
  the reader types (`walk-05/03`). The server tells a client that opens a room who types there already, so the hint
  does not wait up to 3 s for the next keepalive.
- *Show me online* off: the reader types and nothing goes out (`walk-04/12`).
- A client that vanishes without *stopped*: the others forget its writer after 6 s (`15`, `16`).
- Receivers *Online members*: Lena's list marks *Release 1.1* and *School parents* with *typing ···* while she reads
  another room (`11`, `14`). *Room open*: Anna in *Family* gets nothing of *School parents* (`10`).

## Open for the grilling

- The place is settled (C in groups, B direct). Does a personal room need anything? (Nothing goes out there.)
- *Room open* while nobody looks: the window in the background, minimised, or the chat's tab not the shown one. Does
  the room count as open then (the model's `readerReturns` knows of the background), and does the reader's own
  typing go out only from a focused input?
- Four or more writers: *Several people are typing*, or *Anna, Dora and 2 more are typing*?
- The timing: 3 s keepalive, 5 s idle, 6 s expiry. Who owns it: the view (it calls the host on start, keepalive and
  stop) or the host (the view reports every change of the text)?
- Does typing in *Code* and *Secret* go out like text? Does attaching files count as typing?
- The reader's other devices: the same person is never shown as typing to themself, also not from another device?
- The API: a list of who types on `ChatRoom` that the host fills (`getTyping()`), and a handler on `ChatView`
  (`onTyping`); the texts in `ChatTexts` (*{0} is typing*, *{0} and {1} are typing*, ...).
- A screen reader: announce it (probably too chatty) or only put it into the accessible text of the input or list?
