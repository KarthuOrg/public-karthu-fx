package org.karthu.fx.chat;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An action the host offers the reader for a room, such as <i>Accept</i> and <i>Decline</i> in a room's
 * {@linkplain ChatNotice notice}, <i>Remove</i> and <i>Leave room</i> in its settings
 * ({@link ChatRoom#getMemberLines()}, {@link ChatRoom#getRoomActions()}), or <i>Remove from list</i> in the chat list's
 * context menu ({@link ChatRoom#getListActions()}): a button or a menu entry with the host's text that calls the host.
 * The chat words nothing of it: the text is the host's, in the host's language, and what the action does is the host's
 * too, which the outcome shows in the model, as for every handler of the chat. The host offers only what the reader
 * may do.
 *
 * <p>Each kind is an immutable record: {@link Run} runs at once, {@link Confirm} asks the reader first,
 * {@link AskName} asks for a name and {@link AskPersons} for persons to choose, each in a small dialog over the
 * window of the component that offers it:
 * <pre>{@code
 * new ChatAction.Run("Accept", () -> backend.accept(room));
 * new ChatAction.Confirm("Leave room", "Leave Family? You will no longer read its messages.", true,
 *         () -> backend.leave(room));
 * new ChatAction.AskName("Rename", room.getTitle(), name -> backend.rename(room, name));
 * new ChatAction.AskPersons("Invite", contacts, persons -> backend.invite(room, persons));
 * }</pre>
 *
 * <p><b>The stage.</b> Like {@link ChatView#onSendProperty() onSend}, an action returns a {@link CompletionStage} that
 * completes when the host's backend has done it, or fails; it may complete on any thread, and the component takes its
 * outcome onto the JavaFX application thread. While it runs, the buttons the action was chosen from wait, disabled:
 * every button of the room's notice, every action button of its settings dialog, or the room's actions in the list's
 * context menu. So a second click never calls the host twice. Once the stage completes, normally or failed, they come
 * back. The component shows nothing of the outcome: the host shows it in the model, such as a member line taken out,
 * or a line of the room's history that says why the action was refused. An action that returns null ends at once; one
 * that throws ends at once too, and its exception goes on to the caller of the button's action.
 *
 * <p><b>Nothing missing.</b> A text an action cannot do without refuses null, with a
 * {@link NullPointerException}; a text it can do without takes null or blank for none, which the record keeps as the
 * empty text.
 *
 * @since 1.1.0-RC3
 */
public sealed interface ChatAction {

    /**
     * Returns the action's text, the host's, which its button shows.
     *
     * @return the text, never null
     * @since 1.1.0-RC3
     */
    String text();

    /**
     * An action that runs at once when the reader chooses it.
     *
     * @param text   the action's text, such as <i>Accept</i>
     * @param action what the host does, called on the JavaFX application thread, returning the stage of the doing
     * @since 1.1.0-RC3
     */
    record Run(String text, Supplier<CompletionStage<?>> action) implements ChatAction {

        /**
         * Creates an action that runs at once.
         *
         * @param text   the action's text, such as <i>Accept</i>
         * @param action what the host does, called on the JavaFX application thread, returning the stage of the doing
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
     * what cannot be undone, such as <i>Delete room</i> or <i>Leave room</i>, the host makes it destructive, and the
     * confirming button shows as a dangerous action, in the theme's danger colour ({@code danger-button}).
     *
     * @param text        the action's text, such as <i>Leave room</i>
     * @param question    the host's question, such as <i>Leave Family? You will no longer read its messages.</i>
     * @param destructive whether the action cannot be undone, which the confirming button shows
     * @param action      what the host does once the reader confirms, called on the JavaFX application thread,
     *                    returning the stage of the doing
     * @since 1.1.0-RC3
     */
    record Confirm(String text, String question, boolean destructive, Supplier<CompletionStage<?>> action)
            implements ChatAction {

        /**
         * Creates an action that asks first.
         *
         * @param text        the action's text, such as <i>Leave room</i>
         * @param question    the host's question
         * @param destructive whether the action cannot be undone, such as <i>Delete room</i>
         * @param action      what the host does once the reader confirms, called on the JavaFX application thread,
         *                    returning the stage of the doing
         * @throws NullPointerException if the text, the question or the action is null
         * @since 1.1.0-RC3
         */
        public Confirm {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(question, "question");
            Objects.requireNonNull(action, "action");
        }

        /**
         * Creates an action that asks first and is not destructive.
         *
         * @param text     the action's text, such as <i>Mute</i>
         * @param question the host's question
         * @param action   what the host does once the reader confirms, called on the JavaFX application thread,
         *                 returning the stage of the doing
         * @throws NullPointerException if the text, the question or the action is null
         * @since 1.1.0-RC3
         */
        public Confirm(String text, String question, Supplier<CompletionStage<?>> action) {
            this(text, question, false, action);
        }
    }

    /**
     * An action that asks the reader for a name, such as <i>Rename</i>: the dialog's title and its confirming button
     * show the action's text, its field starts with the host's name, and the host gets the name the reader confirms,
     * without the whitespace around it. A blank name and <i>Cancel</i> end it without the host.
     *
     * @param text   the action's text, such as <i>Rename</i>
     * @param name   the name the field starts with, such as the room's title; empty for none
     * @param action gets the name the reader confirms, on the JavaFX application thread, returning the stage of the
     *               doing
     * @since 1.1.0-RC3
     */
    record AskName(String text, String name, Function<String, CompletionStage<?>> action) implements ChatAction {

        /**
         * Creates an action that asks for a name.
         *
         * @param text   the action's text, such as <i>Rename</i>
         * @param name   the name the field starts with; null or blank for none, kept as the empty text
         * @param action gets the name the reader confirms, on the JavaFX application thread, returning the stage of
         *               the doing
         * @throws NullPointerException if the text or the action is null
         * @since 1.1.0-RC3
         */
        public AskName {
            Objects.requireNonNull(text, "text");
            name = name == null || name.isBlank() ? "" : name;
            Objects.requireNonNull(action, "action");
        }
    }

    /**
     * An action that asks the reader to choose persons from those the host gives, such as <i>Invite</i>: the dialog's
     * title and its confirming button show the action's text, the button enabled once a person is chosen, and the host
     * gets the persons chosen, in the host's order. <i>Cancel</i> ends it without the host. A host with nobody to offer
     * offers no such action.
     *
     * @param text    the action's text, such as <i>Invite</i>
     * @param persons the persons to choose from, in their order, at least one; an immutable copy
     * @param action  gets the persons the reader chose, on the JavaFX application thread, returning the stage of the
     *                doing
     * @since 1.1.0-RC3
     */
    record AskPersons(String text, List<ChatPerson> persons, Function<List<ChatPerson>, CompletionStage<?>> action)
            implements ChatAction {

        /**
         * Creates an action that asks for persons.
         *
         * @param text    the action's text, such as <i>Invite</i>
         * @param persons the persons to choose from, in their order, at least one; copied
         * @param action  gets the persons the reader chose, on the JavaFX application thread, returning the stage of
         *                the doing
         * @throws NullPointerException     if the text, the persons, one of them or the action is null
         * @throws IllegalArgumentException if there is no person to choose from
         * @since 1.1.0-RC3
         */
        public AskPersons {
            Objects.requireNonNull(text, "text");
            persons = List.copyOf(Objects.requireNonNull(persons, "persons"));
            if (persons.isEmpty()) {
                throw new IllegalArgumentException("no person to choose from");
            }
            Objects.requireNonNull(action, "action");
        }
    }
}
