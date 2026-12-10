package org.karthu.fx.chat;

import java.util.List;
import java.util.Objects;

/**
 * A room's notice, which takes the place of the chat view's input while the host sets it as the room's
 * {@linkplain ChatRoom#noticeProperty() notice}: the host's text and the {@linkplain ChatAction actions} the host
 * offers, such as an invitation with <i>Accept</i> and <i>Decline</i>, or <i>Anna removed you on 12 Dec</i> without
 * an action. While a room shows its notice, the reader writes and sends nothing there. An immutable value: the host
 * sets another to change it, and null to give the input back.
 * <pre>{@code
 * room.setNotice(new ChatNotice("Anna invites you to this room. The invitation expires on 17 Dec.", List.of(
 *         new ChatAction.Run("Accept", () -> backend.accept(room)),
 *         new ChatAction.Run("Decline", () -> backend.decline(room)))));
 * }</pre>
 *
 * @param text    the notice's text, the host's words; may hold line breaks
 * @param actions the actions the host offers, in the order of their buttons, empty for none; an immutable copy
 * @since 1.1.0-RC3
 */
public record ChatNotice(String text, List<ChatAction> actions) {

    /**
     * Creates a notice of a text and actions.
     *
     * @param text    the notice's text, the host's words; may hold line breaks
     * @param actions the actions the host offers, in the order of their buttons, empty for none; copied
     * @throws NullPointerException if the text, the actions or one of them is null
     * @since 1.1.0-RC3
     */
    public ChatNotice {
        Objects.requireNonNull(text, "text");
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
    }

    /**
     * Creates a notice of a text without an action.
     *
     * @param text the notice's text, the host's words; may hold line breaks
     * @throws NullPointerException if the text is null
     * @since 1.1.0-RC3
     */
    public ChatNotice(String text) {
        this(text, List.of());
    }
}
