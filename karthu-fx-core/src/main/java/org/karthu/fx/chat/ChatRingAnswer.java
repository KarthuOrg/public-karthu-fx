package org.karthu.fx.chat;

import java.util.List;

/**
 * A person's answer to a ring: {@link #COMING coming}, {@link #NOT_NOW not now}, or {@link #STOPPED stopped}, one per
 * person and ring, which the ring's message's {@linkplain ChatMessage#getRingAnswers() ring answers} hold. The chat
 * view shows them on the ring's line, after its time, in the order of the map: <i>Ben is coming</i>, <i>Carl: not
 * now</i>, the reader's own as <i>You are coming</i> and <i>You: not now</i>. {@code STOPPED} shows nothing: it is the
 * silent answer of the caller's own other device, which stopped ringing there.
 *
 * <p>Each answer has a fixed {@linkplain #getId() id}, which a host sends to its backend and stores, and which
 * {@link #byId(String)} turns back into the answer; an id the library does not know, as from a newer client, gives
 * none, so that the host passes it over. The texts the line shows for it come from the model's {@link ChatTexts}.
 *
 * <p>It is a class rather than an enum, as {@link ChatReaction} is: more answers may come later without breaking an
 * application that switches over these three. Compare answers by {@code ==} or {@code equals}, as there is one object
 * of each.
 *
 * @since 1.1.0-RC3
 */
public final class ChatRingAnswer {

    /**
     * Coming, id {@code coming}: the person comes to the conversation. The first of the answers.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatRingAnswer COMING = new ChatRingAnswer("coming");

    /**
     * Not now, id {@code not-now}: the person cannot come now. The second of the answers.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatRingAnswer NOT_NOW = new ChatRingAnswer("not-now");

    /**
     * Stopped, id {@code stopped}: the caller's own other device stopped ringing, which the line does not show. The
     * third of the answers.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatRingAnswer STOPPED = new ChatRingAnswer("stopped");

    private static final List<ChatRingAnswer> ALL = List.of(COMING, NOT_NOW, STOPPED);

    private final String id;

    private ChatRingAnswer(String id) {
        this.id = id;
    }

    /**
     * Returns every answer to a ring: coming, not now, stopped.
     *
     * @return the answers, as a list that cannot be changed
     * @since 1.1.0-RC3
     */
    public static List<ChatRingAnswer> all() {
        return ALL;
    }

    /**
     * Returns the answer of an id, as a host reads it back from its backend.
     *
     * @param id the answer's id, such as {@code not-now}
     * @return the answer, or null for an id the library does not know, and for null
     * @since 1.1.0-RC3
     */
    public static ChatRingAnswer byId(String id) {
        for (ChatRingAnswer answer : ALL) {
            if (answer.id.equals(id)) {
                return answer;
            }
        }
        return null;
    }

    /**
     * Returns the answer's fixed id, which a host sends and stores: {@code coming}, {@code not-now} or
     * {@code stopped}. It never changes, whatever the texts the line shows for it.
     *
     * @return the id
     * @since 1.1.0-RC3
     */
    public String getId() {
        return id;
    }

    /**
     * Returns a text that names the answer by its id, for logs and tests.
     *
     * @return the answer's id in the class's name, such as {@code ChatRingAnswer[coming]}
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatRingAnswer[" + id + "]";
    }
}
