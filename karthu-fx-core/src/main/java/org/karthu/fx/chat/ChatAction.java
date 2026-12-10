package org.karthu.fx.chat;

import java.util.Objects;

/**
 * An action the host offers the reader for a room, such as <i>Accept</i> and <i>Decline</i> in a room's
 * {@linkplain ChatNotice notice}: a button with the host's text that calls the host. The chat words nothing of it: the
 * text is the host's, in the host's language, and what the action does is the host's too, which the outcome shows in
 * the model, as for every handler of the chat. The host offers only what the reader may do.
 *
 * <p>Each kind is an immutable record:
 * <pre>{@code
 * new ChatAction.Run("Accept", () -> backend.accept(room));
 * }</pre>
 *
 * @since 1.1.0-RC3
 */
public sealed interface ChatAction {

    /**
     * Returns the action's text, the host's, which its button shows.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    String text();

    /**
     * An action that runs at once when the reader chooses it.
     *
     * @param text   the action's text, such as <i>Accept</i>
     * @param action what the host does, run on the JavaFX application thread
     * @since 1.1.0-RC3
     */
    record Run(String text, Runnable action) implements ChatAction {

        /**
         * Creates an action that runs at once.
         *
         * @param text   the action's text, such as <i>Accept</i>
         * @param action what the host does, run on the JavaFX application thread
         * @throws NullPointerException if the text or the action is null
         * @since 1.1.0-RC3
         */
        public Run {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(action, "action");
        }
    }
}
