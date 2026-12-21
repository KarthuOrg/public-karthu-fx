# Prototype: grouped-upload

**Question:** When the reader drops or pastes several files into a chat room at once, does **one grouped chat
entry** (instead of one entry per file) show clearly what is being sent, how far it is and what went wrong - for 3
files as well as for 22?

**Component in focus:** a new card in `ChatView`'s conversation (karthu-fx-core, `org.karthu.fx.chat`): the reader's
own bubble on the right, **in the conversation where the files were dropped**, not pinned after the messages as
today's `UploadCard`s are. Host: the real `ChatList` and `ChatView` on a `ChatModel` with a group room and messages.

**Out of scope:** the backend. The upload stays sequential, one file after the other (faked by a timer); only the
view groups. No translations (the chat's texts are English by default).

## The flow

1. The reader has the room *Projekt Atlas* open and pastes **3-6 files** (panel *Paste 3/6 files*, or real files with
   Ctrl+V / drag & drop onto the chat) → one entry at the end of the conversation, the view follows it: header
   *Sending 6 files*, overall bar, bold counter *0/6*; a tile per file: type icon, shortened name (full name in the
   tooltip), own small bar.
2. The files go one after the other → the current tile's bar moves, the others wait; the counter goes *1/6, 2/6*.
3. The others write on → their messages come **below** the entry; the view follows the newest message, so the entry
   scrolls up and out of sight. To see the state, the reader scrolls up; while they are up there the view stays put.
3b. As soon as the entry is out of view, a **hint** shows: *Sending 6 files 5/6*, a small bar, *Show ↑* (and *1 not
   sent* / *waiting for the connection* when so). A click puts the entry at the top of the list and the hint goes.
   After the last file it says *✓ 6 files sent* (or *4 of 6 files sent · 2 not sent*) for 8 s, unless the reader sees
   the entry. Two places to compare: a **strip right above the input** (default) or a **pill over the conversation**.
4. A file fails (panel *Fail current file*) → its tile turns red with a retry button; the header says *1 failed* and
   offers *Retry failed*; the queue goes on with the next file.
5. All done → the entry stays where it is as *6 files sent*; the files are in the tab *Files*.
6. The reader pastes **22 files** (more than 6) → no tiles: header *Sending 22 files*, the overall bar, *3/22*, the
   line of the current file; *Show all 22 files* unfolds the tiles. A second group waits behind the first
   (*waiting, place 3*).
7. The reader cancels the rest (*Cancel all*) → done files stay sent, the rest are cancelled; an entry of which
   nothing was sent can be closed.

Panel: fake drops, *Fail current file*, *Lose connection 5 s*, *Others write every 4 s while files go*, *Anna writes
now*, the hint's place (off / strip above the input / pill over the conversation), the tile threshold (6), the speed
of the fake transfer (slow 0.25 MB/s at start).

## How it is built

- The group's entry is a `ChatMessage` of the reader in the room's `messages`, carrying a marker `ChatFile`; its
  files are `ChatFile`s of the prototype's own. The prototype wraps the conversation list's cell factory
  (`ChatView.messages`, a private field, by reflection) and swaps the cell's graphic for a real `UploadCard`
  (package-private, by reflection) whose bubble holds the group pane instead of the `FileCard`.
- **Finding:** the chat has no public way to show a group of files, and uploads always stand after all messages
  (`ConversationRows`), so they never scroll away. The product needs (a) a model for a group (e.g. a message with
  several files, or a `ChatUploadGroup`), and (b) an upload's entry placed among the messages by its time.
- The view follows the newest row on its own (`ConversationScroll`): placed among the messages, the entry scrolls
  away by itself as the chat runs on; scrolled up, the view holds its place. A fake drop calls
  `ChatView.followNewestAgain()` (package-private, reflection), as `FileSending` does for a real one.
- The hint (`UploadHint`) sits in the `VBox` of `ConnectionNotice`, room notice and `ChatInput` (strip), or in the
  `StackPane` around the room's pane (pill): both private fields of `ChatView`, by reflection. It shows only once the
  entry was in view: right after the drop the card is not laid out yet, and the hint flickered.
- The jump: `ChatView.reveal()` (package-private) is the search's and aims at a search mark that a swapped card lacks:
  it landed at the start of the conversation. The prototype lets go of following the newest
  (`ConversationScroll.readerMoves()`, private) and calls `ListView.scrollTo(row)`. **Finding:** the product needs a
  jump to a message without a search, and a place above the input for such a hint.
- The file type icons copy the mapping of `FileCard.icon` (package-private); sizes and speed are formatted by the
  prototype (`ChatFormat` is package-private). Tile colours in `prototype.css`.
- A sequential fake queue over all uploads (`Uploader`), ticked by a Timeline; `Others` writes every 4 s.

## What the prototype showed

- **Decided: variant B** - the group is the entry; finished files stay in it, no message per file. Variant A (a
  message per finished file) pushed the group below the new messages and said little they did not
  (`shots/walk-04/07-varianta-end.png`).
- **Decided: tiles up to 6 files**, from 7 on the summary with *n/N*.
- **Decided: the entry stays where it was dropped**; the chat runs on below it and the reader scrolls up for the
  state (`shots/walk-05/03-step2-chat-runs-on.png`, `shots/walk-05/04-step3-scroll-up.png`).
- The hint while the entry is out of view: strip above the input `shots/walk-08/04-step3-hint-strip.png`, the jump
  `shots/walk-09/03-step4-jump.png`, the pill `shots/walk-09/05-step5-pill.png`, the end *6 files sent*
  `shots/walk-09/06-step6-end-pill.png`. The strip takes a line of the conversation's height; the pill takes none but
  covers the newest message's bottom.
- 6 files: tiles with icon, shortened name (middle ellipsis, extension kept) and bar; done ✓, failed red with a retry
  button, cancelled red (`shots/walk-05/02-step1-paste6.png`, `shots/walk-04/03-step6-cancel-all.png`).
- 22 files: summary only (`shots/walk-05/05-step5-paste22.png`); unfolded, the bubble gets tall
  (`shots/walk-03/04-step5-expand.png`).

## Open for the grilling

- The backend in the end: one message with N files (what B shows), or N messages the view folds into one entry?
- The hint: strip above the input or pill over the conversation? How long does the end stay (8 s in the prototype),
  and does a failure stay until the reader looked?
- Several groups at once: the hint tells of the group whose file moves; enough, or *2 uploads*?
- Cancel / retry per file inside a group, or only for the whole group?
- Who sees what while it runs: the others see the entry only once files are sent?
- A group of which some files failed: can the reader take the failed ones out, and does the entry stay?
