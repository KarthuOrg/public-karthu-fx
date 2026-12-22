package org.karthu.fx.chat;

import java.util.List;

/**
 * A reaction a person gives a message instead of writing one: a {@link #HEART heart}, a {@link #THUMBS_UP thumbs-up}
 * or a {@link #THUMBS_DOWN thumbs-down}, one per person and message, which the message's
 * {@linkplain ChatMessage#getReactions() reactions} hold. The chat view shows them as chips at the bottom of the
 * message's bubble, each with its icon and how many people gave it, always in the order of {@link #all()}.
 *
 * <p>Each reaction has a fixed {@linkplain #getId() id}, which a host sends to its backend and stores, and which
 * {@link #byId(String)} turns back into the reaction; an id the library does not know, as from a newer client, gives
 * none, so that the host passes it over. Its name, <i>Heart</i>, <i>Thumbs up</i> or <i>Thumbs down</i>, comes from
 * the model's {@link ChatTexts}.
 *
 * <p>It is a class rather than an enum: a list of an application's own reactions may come later without breaking an
 * application that switches over these three. Compare reactions by {@code ==} or {@code equals}, as there is one
 * object of each.
 *
 * @since 1.1.0-RC3
 */
public final class ChatReaction {

    /**
     * A heart, id {@code heart}: the reader likes the message or thanks for it. The first of the reactions.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatReaction HEART = new ChatReaction("heart");

    /**
     * A thumbs-up, id {@code thumbs-up}: the reader agrees or has seen it. The second of the reactions.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatReaction THUMBS_UP = new ChatReaction("thumbs-up");

    /**
     * A thumbs-down, id {@code thumbs-down}: the reader disagrees. The third of the reactions.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatReaction THUMBS_DOWN = new ChatReaction("thumbs-down");

    private static final List<ChatReaction> ALL = List.of(HEART, THUMBS_UP, THUMBS_DOWN);

    private final String id;

    private ChatReaction(String id) {
        this.id = id;
    }

    /**
     * Returns every reaction, in the order the chips, and the entries of the menus, show them: heart, thumbs up,
     * thumbs down.
     *
     * @return the reactions, as a list that cannot be changed
     * @since 1.1.0-RC3
     */
    public static List<ChatReaction> all() {
        return ALL;
    }

    /**
     * Returns the reaction of an id, as a host reads it back from its backend.
     *
     * @param id the reaction's id, such as {@code thumbs-up}
     * @return the reaction, or null for an id the library does not know, and for null
     * @since 1.1.0-RC3
     */
    public static ChatReaction byId(String id) {
        for (ChatReaction reaction : ALL) {
            if (reaction.id.equals(id)) {
                return reaction;
            }
        }
        return null;
    }

    /**
     * Returns the reaction's fixed id, which a host sends and stores: {@code heart}, {@code thumbs-up} or
     * {@code thumbs-down}. It never changes, whatever the reaction's name in the texts.
     *
     * @return the id
     * @since 1.1.0-RC3
     */
    public String getId() {
        return id;
    }

    /**
     * Returns a text that names the reaction by its id, for logs and tests.
     *
     * @return the reaction's id in the class's name, such as {@code ChatReaction[heart]}
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatReaction[" + id + "]";
    }
}
