package org.karthu.fx.chat;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * What makes a message important: the people its author asks to read it and, of these, the people who read it. The host
 * sets it on the message as its {@linkplain ChatMessage#importanceProperty() importance}, from what its backend
 * delivers, and sets a new one when somebody read the message or is asked no more:
 * <pre>{@code
 * message.setImportance(new ChatImportance(List.of(ben, carl), List.of()));     // Anna marked her message
 * message.setImportance(new ChatImportance(List.of(ben, carl), List.of(ben)));  // Ben read it
 * message.setImportance(null);                                                  // Anna took the mark back
 * }</pre>
 *
 * <p>The author is not among the people asked. With nobody left to ask, as when everybody else left the room, both
 * lists are empty and the message stays important. The components know the {@linkplain ChatModel#meProperty() reader}
 * among the people by the id, so they tell by themselves whether the reader still has to read the message: the host
 * sets nothing for it.
 *
 * <p>An importance is a value that cannot be changed, two of the same lists are equal.
 *
 * @param asked  the people asked to read the message, in the order the chat names them, without its author
 * @param readBy the people among them who read it, in the order the chat names them
 * @since 1.1.0-RC3
 */
public record ChatImportance(List<ChatPerson> asked, List<ChatPerson> readBy) {

    /**
     * Creates the importance of a message, with copies of the two lists.
     *
     * @param asked  the people asked to read the message, empty for nobody
     * @param readBy the people among them who read it, empty for nobody
     * @throws NullPointerException     if a list or a person in it is null
     * @throws IllegalArgumentException if a person who read the message is not among the people asked, or a list names
     *                                  a person twice; a person is known by the {@linkplain ChatPerson#getId() id}
     * @since 1.1.0-RC3
     */
    public ChatImportance {
        asked = List.copyOf(Objects.requireNonNull(asked, "asked"));
        readBy = List.copyOf(Objects.requireNonNull(readBy, "readBy"));
        Set<String> askedIds = ids(asked, "asked to read a message");
        for (String id : ids(readBy, "who read a message")) {
            if (!askedIds.contains(id)) {
                throw new IllegalArgumentException("the person " + id + " read a message without being asked to");
            }
        }
    }

    /** Whether a person read the message. */
    boolean isReadBy(ChatPerson person) {
        return holds(readBy, person);
    }

    /** Whether a person was asked to read the message and did not yet. */
    boolean waitsFor(ChatPerson person) {
        return holds(asked, person) && !isReadBy(person);
    }

    private static boolean holds(List<ChatPerson> people, ChatPerson person) {
        return person != null && people.stream().anyMatch(each -> each.getId().equals(person.getId()));
    }

    /** The ids of people, each of whom the list names once. */
    private static Set<String> ids(List<ChatPerson> people, String role) {
        Set<String> ids = new HashSet<>();
        for (ChatPerson person : people) {
            if (!ids.add(person.getId())) {
                throw new IllegalArgumentException("the person " + person.getId() + " is named twice among those "
                        + role);
            }
        }
        return ids;
    }
}
