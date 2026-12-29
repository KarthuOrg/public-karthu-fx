package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.Objects;

/**
 * What rings for the reader now: a ring in one of the reader's rooms, which the host puts into the model's
 * {@linkplain ChatModel#getRingings() ringings} while it rings on this device. It has its room, the ring's message, whose
 * content is a {@link ChatContent.Ring}, its caller, its {@linkplain Kind kind}, and where it comes from, the name of the
 * reader's other device for an {@linkplain Kind#OWN own} ringing. The {@link ChatRingBar} shows a row for each, and the
 * view hands what the reader does with one to its {@link ChatView#onRingAnswerProperty() onRingAnswer}.
 *
 * <p>The host keeps the rules: how long a ring rings, and what ends it. Once its time is up, it sets the ringing
 * {@linkplain #missedProperty() missed}: the ringing then rings no longer, and the bar keeps it as <i>Missed: Anna
 * rang at 14:03</i> until the reader drops it. The host takes a ringing out of the list once the reader answered it,
 * the caller ended or deleted the ring, or the reader dropped a missed one.
 *
 * <p>Like every model object of the chat, a ringing is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public final class ChatRinging {

    /**
     * Who rings: someone else rings the reader, or the reader rang from another device.
     *
     * @since 1.1.0-RC3
     */
    public enum Kind {

        /**
         * Someone else rings the reader, as the room's other member or one of a group's: the bar offers <i>Go to
         * chat</i> and <i>Not now</i>.
         *
         * @since 1.1.0-RC3
         */
        INCOMING,

        /**
         * The reader rang from another device, whose name the ringing's {@linkplain ChatRinging#getFrom() from}
         * holds, and this device rings with the reader's others, as it helps to find a device: the bar offers
         * <i>Stop</i> alone, which tells the others nothing.
         *
         * @since 1.1.0-RC3
         */
        OWN
    }

    private final ChatRoom room;
    private final ChatMessage ring;
    private final ChatPerson caller;
    private final Kind kind;
    private final String from;
    private final BooleanProperty missed = new SimpleBooleanProperty(this, "missed", false);

    /**
     * Creates a ringing that is not missed.
     *
     * @param room   the room that is rung
     * @param ring   the ring's message, whose content is a {@link ChatContent.Ring}, among the room's messages
     * @param caller who rings, the reader for an {@linkplain Kind#OWN own} ringing
     * @param kind   whether someone else rings the reader, or the reader rang from another device
     * @param from   where the ring comes from, the name of the reader's other device for an own ringing, such as
     *               <i>PC</i>; null for none
     * @throws NullPointerException when the room, the ring, the caller or the kind is null
     * @since 1.1.0-RC3
     */
    public ChatRinging(ChatRoom room, ChatMessage ring, ChatPerson caller, Kind kind, String from) {
        this.room = Objects.requireNonNull(room, "room");
        this.ring = Objects.requireNonNull(ring, "ring");
        this.caller = Objects.requireNonNull(caller, "caller");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.from = from;
    }

    /**
     * Returns the room that is rung, which <i>Go to chat</i> opens.
     *
     * @return the room
     * @since 1.1.0-RC3
     */
    public ChatRoom getRoom() {
        return room;
    }

    /**
     * Returns the ring's message, the one the room's history shows as a ring's line.
     *
     * @return the ring's message
     * @since 1.1.0-RC3
     */
    public ChatMessage getRing() {
        return ring;
    }

    /**
     * Returns who rings, whose avatar and name the bar shows.
     *
     * @return the caller
     * @since 1.1.0-RC3
     */
    public ChatPerson getCaller() {
        return caller;
    }

    /**
     * Returns whether someone else rings the reader, or the reader rang from another device.
     *
     * @return the kind
     * @since 1.1.0-RC3
     */
    public Kind getKind() {
        return kind;
    }

    /**
     * Returns where the ring comes from: the name of the reader's other device for an own ringing, which the bar shows
     * as <i>You are ringing from PC</i>.
     *
     * @return where the ring comes from, null for none
     * @since 1.1.0-RC3
     */
    public String getFrom() {
        return from;
    }

    /**
     * Whether the ringing was missed, false by default: the host sets it once the time it gives a ring is up and
     * nobody answered here. A missed ringing rings no longer, and the bar shows it as <i>Missed: Anna rang at
     * 14:03</i> with <i>Go to chat</i> and a close button, which offer no answer: the view hands null to
     * {@link ChatView#onRingAnswerProperty() onRingAnswer} for it, and the host drops it. A change shows at once.
     *
     * @return the property of whether the ringing was missed
     * @since 1.1.0-RC3
     */
    public BooleanProperty missedProperty() {
        return missed;
    }

    /**
     * Returns whether the ringing was missed.
     *
     * @return true once the ringing was missed
     * @since 1.1.0-RC3
     */
    public boolean isMissed() {
        return missed.get();
    }

    /**
     * Sets whether the ringing was missed.
     *
     * @param missed true once the time of the ring is up
     * @since 1.1.0-RC3
     */
    public void setMissed(boolean missed) {
        this.missed.set(missed);
    }

    /**
     * Returns a text that names the ringing by its kind, its room and its caller, for logs and tests.
     *
     * @return the ringing's kind, room, caller and whether it was missed
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatRinging[" + kind + ", " + room.getId() + ", " + caller.getId() + (isMissed() ? ", missed]" : "]");
    }
}
