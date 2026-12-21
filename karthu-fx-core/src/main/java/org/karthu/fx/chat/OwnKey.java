package org.karthu.fx.chat;

import javafx.scene.input.KeyCode;
import org.karthu.fx.command.Shortcut;

/**
 * The keys the chat's components handle themselves, each with the end of the id of its fixed command: the view and the
 * list register them as fixed commands without an action ({@link ChatView#registerCommands},
 * {@link ChatList#registerCommands}), and a text of the view that names one of them takes the key's text from there
 * ({@link ChatView#keyText(OwnKey)}).
 */
enum OwnKey {

    /** Enter in the input, which sends. */
    SEND(".send", Shortcut.of(KeyCode.ENTER)),
    /** Shift+Enter in the input, which makes a new line. */
    NEW_LINE(".new.line", Shortcut.of(KeyCode.ENTER, Shortcut.Modifier.SHIFT)),
    /** Escape in the input's text area, which takes every attached file back. */
    REMOVE_ALL_ATTACHED(".remove.all.attached", Shortcut.of(KeyCode.ESCAPE)),
    /** Delete on the tile of an attached file, which takes the file back; Backspace does the same. */
    REMOVE_ATTACHED(".remove.attached", Shortcut.of(KeyCode.DELETE)),
    /**
     * Ctrl+Shift+V in the input, which pastes what Ctrl+V passes over: the text beside copied files, the image beside a
     * text.
     */
    PASTE_OTHER(".paste.other", Shortcut.of(KeyCode.V, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT)),
    /** Shift+F10 in the view or the list, which opens the context menu of the card or the row with the focus. */
    CONTEXT_MENU(".context.menu", Shortcut.of(KeyCode.F10, Shortcut.Modifier.SHIFT)),
    /** Enter in the search's bar, which goes to the next older hit. */
    SEARCH_OLDER(".search.older", Shortcut.of(KeyCode.ENTER)),
    /** Shift+Enter in the search's bar, which goes to the next newer hit. */
    SEARCH_NEWER(".search.newer", Shortcut.of(KeyCode.ENTER, Shortcut.Modifier.SHIFT)),
    /** Escape in the search's bar, which closes the search. */
    SEARCH_CLOSE(".search.close", Shortcut.of(KeyCode.ESCAPE));

    private final String idEnd;
    private final Shortcut shortcut;

    OwnKey(String idEnd, Shortcut shortcut) {
        this.idEnd = idEnd;
        this.shortcut = shortcut;
    }

    /** The end of the fixed command's id, after the view's prefix. */
    String idEnd() {
        return idEnd;
    }

    /** The key, which never changes. */
    Shortcut shortcut() {
        return shortcut;
    }
}
