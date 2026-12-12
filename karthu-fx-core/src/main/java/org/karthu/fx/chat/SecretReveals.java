package org.karthu.fx.chat;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Which secrets of the open room the chat view shows revealed: a secret's <i>Show</i> reveals it for the view's
 * {@linkplain ChatView#secretShowTimeProperty() show time}, on the view's clock, and a second click hides it at once,
 * as does another room. The view keeps one; it holds the messages, not the cards, since the list reuses a card for
 * another message as the reader scrolls.
 */
final class SecretReveals {

    private final ChatView view;
    /** The messages whose secrets are revealed, which the cards watch. */
    private final ObservableList<ChatMessage> revealed = FXCollections.observableArrayList();
    /** What cancels the hiding of each revealed secret. */
    private final Map<ChatMessage, Runnable> hidings = new IdentityHashMap<>();

    SecretReveals(ChatView view) {
        this.view = view;
    }

    /** The messages whose secrets are revealed, for the cards to watch. */
    ObservableList<ChatMessage> revealed() {
        return revealed;
    }

    /** Whether a message's secret is revealed. */
    boolean isRevealed(ChatMessage message) {
        return hidings.containsKey(message);
    }

    /** <i>Show</i>: reveals a hidden secret for the view's show time, hides a revealed one at once. */
    void toggle(ChatMessage message) {
        if (isRevealed(message)) {
            hide(message);
            return;
        }
        hidings.put(message, view.clock().after(view.effectiveSecretShowTime(), () -> hide(message)));
        revealed.add(message);
    }

    /** Hides every revealed secret, as when another room opens. */
    void hideAll() {
        for (ChatMessage message : revealed.toArray(ChatMessage[]::new)) {
            hide(message);
        }
    }

    private void hide(ChatMessage message) {
        Runnable cancel = hidings.remove(message);
        if (cancel != null) {
            cancel.run();
            revealed.remove(message);
        }
    }
}
