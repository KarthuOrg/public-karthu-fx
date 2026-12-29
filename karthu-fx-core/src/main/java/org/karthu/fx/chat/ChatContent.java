package org.karthu.fx.chat;

import java.util.Objects;

/**
 * What a {@link ChatMessage} holds besides its file: a {@link Text}, Markdown as the reader wrote it, a
 * {@link Secret}, such as a password, whose value the chat never shows unless the reader asks for it, or a
 * {@link Ring}, a ring of its author's that calls the others to the conversation. A message without content is one
 * the reader's device cannot read yet. Each kind is an immutable record; the chat's card, its search, its context menu
 * and its copy of text each decide by the kind:
 * <pre>{@code
 * new ChatMessage(41, anna, sentAt, new ChatContent.Text("The **plan** is ready."));
 * new ChatMessage(42, anna, sentAt, new ChatContent.Secret("WLAN Zuhause", "correct horse battery staple"));
 * new ChatMessage(43, anna, sentAt, new ChatContent.Ring());
 * }</pre>
 *
 * @since 1.1.0-RC3
 */
public sealed interface ChatContent {

    /**
     * A text, Markdown as the reader wrote it, which the card renders: a text the reader sent from the input, code as a
     * fenced block. The chat's search finds it as the card shows it, and the context menu's <i>Copy text</i> copies the
     * Markdown.
     *
     * @param markdown the Markdown text
     * @since 1.1.0-RC3
     */
    record Text(String markdown) implements ChatContent {

        /**
         * Creates a text.
         *
         * @param markdown the Markdown text
         * @throws NullPointerException if the text is null
         * @since 1.1.0-RC3
         */
        public Text {
            Objects.requireNonNull(markdown, "markdown");
        }
    }

    /**
     * A secret, such as a password, an access token or a formatted JSON: an optional label that says what it is for,
     * shown as plain text on one line, and a value of one or more lines, which the card hides behind eight stars
     * whatever its length, and shows only for a while when the reader asks. The chat's search finds a secret by its
     * label, never by its value, and no selection and no <i>Copy text</i> holds the value. Its {@link #toString()}
     * names neither the label nor the value: a label says what the secret is for, such as a bank's name, so a content
     * printed into a log or an exception's message gives away neither what the secret is for nor the secret.
     *
     * @param label what the secret is for, such as <i>WLAN Zuhause</i>; empty for none
     * @param value the secret's value, as written, of one or more lines
     * @since 1.1.0-RC3
     */
    record Secret(String label, String value) implements ChatContent {

        /**
         * Creates a secret.
         *
         * @param label what the secret is for; null or empty for none, which the record keeps as the empty text
         * @param value the secret's value, as written
         * @throws NullPointerException if the value is null
         * @since 1.1.0-RC3
         */
        public Secret {
            label = label == null ? "" : label;
            Objects.requireNonNull(value, "value");
        }

        /**
         * Returns a text that tells a secret and nothing of it, without its label and its value, for logs and tests.
         *
         * @return {@code Secret[hidden]}
         * @since 1.1.0-RC3
         */
        @Override
        public String toString() {
            return "Secret[hidden]";
        }
    }

    /**
     * A ring: its message's author called the others of the room to the conversation, at the message's time. The chat
     * view shows it as a narrow line in the middle of the conversation, a bell, <i>Anna rang</i> or <i>You rang</i>,
     * its time and the answers the host put into the message's {@linkplain ChatMessage#getRingAnswers() ring answers},
     * without an avatar or a bubble. It takes a number and counts as unread as the host counts it, as any message does,
     * and its author deletes it as a message, through its context menu, which offers <i>Delete</i> alone: no reply, no
     * reaction and no copy. The search passes over it.
     *
     * @since 1.1.0-RC3
     */
    record Ring() implements ChatContent {

        /**
         * Creates a ring.
         *
         * @since 1.1.0-RC3
         */
        public Ring {
        }
    }
}
