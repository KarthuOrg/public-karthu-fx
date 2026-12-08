package org.karthu.fx.chat;

/**
 * What kind of conversation a {@link ChatRoom} is. The kind decides the room's avatar and what its header says.
 *
 * @since 1.1.0-RC3
 */
public enum ChatRoomKind {

    /**
     * A conversation of the reader with one other person: the avatar and the presence are the other person's, the
     * first member who is not the reader.
     *
     * @since 1.1.0-RC3
     */
    DIRECT,

    /**
     * A conversation of several people: a group symbol as avatar, the members with their presence in the header.
     *
     * @since 1.1.0-RC3
     */
    GROUP,

    /**
     * The reader's own conversation, which only the reader sees, for notes: the reader's avatar, and a header that
     * says so.
     *
     * @since 1.1.0-RC3
     */
    PERSONAL
}
