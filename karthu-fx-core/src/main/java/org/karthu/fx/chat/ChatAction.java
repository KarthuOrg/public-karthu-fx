package org.karthu.fx.chat;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * An action the host offers the reader for a room, such as <i>Accept</i> and <i>Decline</i> in a room's
 * {@linkplain ChatNotice notice}, or <i>Invite</i>, <i>Remove</i> and <i>Leave room</i> in the members section of its
 * settings ({@link ChatRoom#getMemberLines()}, {@link ChatRoom#getRoomActions()}): a button with the host's text that
 * calls the host. The chat words nothing of it: the text is the host's, in the host's language, and what the action
 * does is the host's too, which the outcome shows in the model, as for every handler of the chat. The host offers only
 * what the reader may do.
 *
 * <p>Each kind is an immutable record: {@link Run} runs at once, {@link Confirm} asks the reader first,
 * {@link AskName} asks for a name and {@link AskPersons} for persons to choose, each in a small dialog of the chat
 * view's own over its window:
 * <pre>{@code
 * new ChatAction.Run("Accept", () -> backend.accept(room));
 * new ChatAction.Confirm("Leave room", "Leave Family? You will no longer read its messages.",
 *         () -> backend.leave(room));
 * new ChatAction.AskName("Rename", room.getTitle(), name -> backend.rename(room, name));
 * new ChatAction.AskPersons("Invite", contacts, persons -> backend.invite(room, persons));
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

    /**
     * An action that asks the reader first, with the host's question, and runs once they confirm: the dialog's title
     * and its confirming button show the action's text, and <i>Cancel</i>, the default, ends it without the host. For
     * what cannot be undone, such as <i>Delete room</i> or <i>Leave room</i>.
     *
     * @param text     the action's text, such as <i>Leave room</i>
     * @param question the host's question, such as <i>Leave Family? You will no longer read its messages.</i>
     * @param action   what the host does once the reader confirms, run on the JavaFX application thread
     * @since 1.1.0-RC3
     */
    record Confirm(String text, String question, Runnable action) implements ChatAction {

        /**
         * Creates an action that asks first.
         *
         * @param text     the action's text, such as <i>Leave room</i>
         * @param question the host's question
         * @param action   what the host does once the reader confirms, run on the JavaFX application thread
         * @throws NullPointerException if the text, the question or the action is null
         * @since 1.1.0-RC3
         */
        public Confirm {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(question, "question");
            Objects.requireNonNull(action, "action");
        }
    }

    /**
     * An action that asks the reader for a name, such as <i>Rename</i>: the dialog's title and its confirming button
     * show the action's text, its field starts with the host's name, and the host gets the name the reader confirms,
     * without the whitespace around it. A blank name and <i>Cancel</i> end it without the host.
     *
     * @param text   the action's text, such as <i>Rename</i>
     * @param name   the name the field starts with, such as the room's title; empty for none
     * @param action gets the name the reader confirms, on the JavaFX application thread
     * @since 1.1.0-RC3
     */
    record AskName(String text, String name, Consumer<String> action) implements ChatAction {

        /**
         * Creates an action that asks for a name.
         *
         * @param text   the action's text, such as <i>Rename</i>
         * @param name   the name the field starts with; empty for none
         * @param action gets the name the reader confirms, on the JavaFX application thread
         * @throws NullPointerException if the text, the name or the action is null
         * @since 1.1.0-RC3
         */
        public AskName {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(action, "action");
        }
    }

    /**
     * An action that asks the reader to choose persons from those the host gives, such as <i>Invite</i>: the dialog's
     * title and its confirming button show the action's text, the button enabled once a person is chosen, and the host
     * gets the persons chosen, in the host's order. <i>Cancel</i> ends it without the host.
     *
     * @param text    the action's text, such as <i>Invite</i>
     * @param persons the persons to choose from, in their order; an immutable copy
     * @param action  gets the persons the reader chose, on the JavaFX application thread
     * @since 1.1.0-RC3
     */
    record AskPersons(String text, List<ChatPerson> persons, Consumer<List<ChatPerson>> action) implements ChatAction {

        /**
         * Creates an action that asks for persons.
         *
         * @param text    the action's text, such as <i>Invite</i>
         * @param persons the persons to choose from, in their order; copied
         * @param action  gets the persons the reader chose, on the JavaFX application thread
         * @throws NullPointerException if the text, the persons, one of them or the action is null
         * @since 1.1.0-RC3
         */
        public AskPersons {
            Objects.requireNonNull(text, "text");
            persons = List.copyOf(Objects.requireNonNull(persons, "persons"));
            Objects.requireNonNull(action, "action");
        }
    }
}
