package org.karthu.fx.chat;

import javafx.scene.input.KeyCode;
import org.karthu.fx.command.Shortcut;

/**
 * The keys the chat view handles itself, each with the end of the id of its fixed command: the view registers them as
 * fixed commands without an action ({@link ChatView#registerCommands}), and a text of the view that names one of them
 * takes the key's text from there ({@link ChatView#keyText(OwnKey)}).
 */
enum OwnKey {

    /** Enter in the input, which sends. */
    SEND(".send", Shortcut.of(KeyCode.ENTER)),
    /** Shift+Enter in the input, which makes a new line. */
    NEW_LINE(".new.line", Shortcut.of(KeyCode.ENTER, Shortcut.Modifier.SHIFT)),
    /** Shift+F10 in the view, which opens the context menu of the card with the keyboard focus. */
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
