package org.karthu.fx.chat;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * A further source of files the reader sends from, beside the files of the computer, such as the files the host's
 * backend keeps already: an entry of the paperclip's menu with the host's text that hands the open room to the host.
 * The host opens its own dialog, in which the reader chooses, and sends what they chose itself, such as each file as a
 * message of its own. The chat words nothing of it: the text is the host's, in the host's language, and the outcome
 * shows in the model, as for every handler of the chat:
 * <pre>{@code
 * view.getFileSources().add(new ChatFileSource("From my files...", room -> ownFilesDialog.open(room)));
 * }</pre>
 *
 * <p>While the {@link ChatView}'s {@linkplain ChatView#getFileSources() file sources} are empty, the paperclip chooses
 * files of the computer at once. With a source, it opens a menu whose first entry, <i>From this computer...</i>
 * ({@link ChatTexts#fromThisComputerTextProperty()}), chooses them as the paperclip did, followed by an entry per
 * source.
 *
 * <p>Unlike a {@link ChatAction} the handler returns no stage: the host's dialog is the host's, and the paperclip waits
 * for nothing, as for {@link ChatView#onSendFilesProperty() onSendFiles}.
 *
 * @param text   the entry's text, such as <i>From my files...</i>
 * @param action gets the open room when the reader chooses the entry, on the JavaFX application thread
 * @since 1.1.0-RC3
 */
public record ChatFileSource(String text, Consumer<ChatRoom> action) {

    /**
     * Creates a source of files.
     *
     * @param text   the entry's text, such as <i>From my files...</i>
     * @param action gets the open room when the reader chooses the entry, on the JavaFX application thread
     * @throws NullPointerException if the text or the action is null
     * @since 1.1.0-RC3
     */
    public ChatFileSource {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(action, "action");
    }
}
