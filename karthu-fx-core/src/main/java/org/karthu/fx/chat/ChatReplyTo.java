package org.karthu.fx.chat;

import java.util.Objects;

/**
 * The message a reply answers, which the host sets on the reply as its {@linkplain ChatMessage#replyToProperty()
 * replyTo}: the original's number and, if the host's server sends it along, the original message itself. The host
 * makes it when it makes the reply, from what its backend delivers:
 * <pre>{@code
 * reply.setReplyTo(new ChatReplyTo(41, null));       // the server names the original by its number only
 * reply.setReplyTo(new ChatReplyTo(original));       // the server sends the original along
 * }</pre>
 *
 * <p>The chat view shows a quote of the original at the top of the reply's bubble. It takes the original from the
 * room's loaded messages, the message with the number, and only while that is not loaded the original given here, so
 * that a deletion shows at once; without either, the quote says that the reply answers an older message. A reply
 * quotes only its own original, also when the original is a reply itself. A reply-to is a value, two of the same number
 * and original are equal.
 *
 * @param number   the number of the message the reply answers, among the messages of the reply's room
 * @param original the message the reply answers, as the host's server sent it along; null where the host does not have
 *                 it
 * @since 1.1.0-RC3
 */
public record ChatReplyTo(long number, ChatMessage original) {

    /**
     * Creates the reference of a reply to the message of a number, with the original or without.
     *
     * @param number   the number of the message the reply answers
     * @param original the message the reply answers, null where the host does not have it
     * @throws IllegalArgumentException if the original's number is not the number given
     * @since 1.1.0-RC3
     */
    public ChatReplyTo {
        if (original != null && original.getNumber() != number) {
            throw new IllegalArgumentException("the original of a reply to message " + number + " is message "
                    + original.getNumber());
        }
    }

    /**
     * Creates the reference of a reply to the original, by the original's number.
     *
     * @param original the message the reply answers
     * @throws NullPointerException if the original is null
     * @since 1.1.0-RC3
     */
    public ChatReplyTo(ChatMessage original) {
        this(Objects.requireNonNull(original, "original").getNumber(), original);
    }
}
