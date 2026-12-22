package org.karthu.fx.chat;

import java.util.Objects;

/**
 * What the reader sends as a reply to a message, which the chat view hands to its {@link ChatView#onReplyProperty()
 * onReply}: the room the reader sends it in, the content, a {@link ChatContent.Text} as {@code onSend} gets it or a
 * {@link ChatContent.Secret} as {@code onSendSecret} gets it, and the message it answers, the host's own message
 * object as the view shows it. The host sends the content with the original's {@linkplain ChatMessage#getNumber()
 * number}, and the reply arrives as the reader's message with its {@linkplain ChatMessage#replyToProperty() replyTo}:
 * <pre>{@code
 * view.setOnReply(reply -> backend.reply(reply.room(), reply.content(), reply.original().getNumber()));
 * }</pre>
 *
 * @param room     the room the reader sends the reply in, the open room
 * @param content  what the reader sends, a text or a secret
 * @param original the message the reply answers, one of the room's messages
 * @since 1.1.0-RC3
 */
public record ChatReply(ChatRoom room, ChatContent content, ChatMessage original) {

    /**
     * Creates what the reader sends as a reply.
     *
     * @param room     the room the reader sends the reply in
     * @param content  what the reader sends, a text or a secret
     * @param original the message the reply answers
     * @throws NullPointerException if the room, the content or the original is null
     * @since 1.1.0-RC3
     */
    public ChatReply {
        Objects.requireNonNull(room, "room");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(original, "original");
    }
}
