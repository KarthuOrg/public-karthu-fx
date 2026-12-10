package org.karthu.fx.chat;

import java.util.List;
import java.util.Objects;

/**
 * A line of a room's members section in its settings dialog: a person, a member or one with an open invitation, the
 * host's state of the person in the room, such as <i>Creator</i> or <i>Invited until 17 Dec</i>, and the
 * {@linkplain ChatAction actions} the host offers for the person, such as <i>Remove</i> or <i>Withdraw</i>. The host
 * puts one per person into the room's {@linkplain ChatRoom#getMemberLines() member lines}, and offers only what the
 * reader may do. An immutable value: the host sets another in its place to change it.
 * <pre>{@code
 * room.getMemberLines().setAll(
 *         new ChatMemberLine(lena, "Creator", List.of()),
 *         new ChatMemberLine(ben, "Invited until 17 Dec", List.of(
 *                 new ChatAction.Run("Withdraw", () -> backend.withdraw(room, ben)))));
 * }</pre>
 *
 * @param person  the person, a member of the room or one invited to it
 * @param state   the host's state of the person in the room, such as <i>Creator</i>; empty for none
 * @param actions the actions the host offers for the person, in the order of their buttons, empty for none; an
 *                immutable copy
 * @since 1.1.0-RC3
 */
public record ChatMemberLine(ChatPerson person, String state, List<ChatAction> actions) {

    /**
     * Creates a member line.
     *
     * @param person  the person, a member of the room or one invited to it
     * @param state   the host's state of the person in the room, such as <i>Creator</i>; null or blank for none, kept
     *                as the empty text
     * @param actions the actions the host offers for the person, in the order of their buttons, empty for none; copied
     * @throws NullPointerException if the person, the actions or one of them is null
     * @since 1.1.0-RC3
     */
    public ChatMemberLine {
        Objects.requireNonNull(person, "person");
        state = state == null || state.isBlank() ? "" : state;
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
    }
}
