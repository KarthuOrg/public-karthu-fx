package org.karthu.fx.chat;

import java.time.Instant;
import java.util.Objects;

/**
 * The state of the chat's connection to the host's backend, with the reason and the next try where the state has
 * them: the {@linkplain ChatModel#connectionProperty() connection} of a {@link ChatModel}. The host sets a new value
 * whenever its backend reports a change; the chat view shows a notice above the input for every state but
 * {@link State#CONNECTED CONNECTED}, and keeps the input disabled, with what the reader typed, until the connection is
 * back.
 *
 * <p>An immutable value, made by the factory of its state:
 * <pre>{@code
 * model.setConnection(ChatConnection.reconnecting(nextTry, "The server does not answer."));
 * model.setConnection(ChatConnection.connected());
 * }</pre>
 * Two connections are equal when their state, reason and next try are.
 *
 * @since 1.1.0-RC3
 */
public final class ChatConnection {

    /**
     * The states of a connection, each with the notice the chat view shows above the input.
     *
     * @since 1.1.0-RC3
     */
    public enum State {

        /**
         * Connected: messages come and go. No notice.
         *
         * @since 1.1.0-RC3
         */
        CONNECTED,

        /**
         * The connection is lost and the host's backend tries again: <i>Connection lost. Next try at 14:32.</i> and the
         * reason. It has a next try, and a reason where the backend tells one.
         *
         * @since 1.1.0-RC3
         */
        RECONNECTING,

        /**
         * The device is not connected at all, as before the reader connects it: <i>Not connected.</i>
         *
         * @since 1.1.0-RC3
         */
        NOT_CONNECTED,

        /**
         * The device is connected but waits for the admin to confirm it, so it can neither read nor send yet: <i>This
         * device waits for the admin's confirmation.</i>
         *
         * @since 1.1.0-RC3
         */
        WAITING_FOR_CONFIRMATION,

        /**
         * The messages stopped coming and the host's backend does not try again by itself: <i>The messages stopped
         * coming:</i> and the reason, which the reader can tell the admin.
         *
         * @since 1.1.0-RC3
         */
        STOPPED
    }

    private static final ChatConnection CONNECTED = new ChatConnection(State.CONNECTED, null, null);
    private static final ChatConnection NOT_CONNECTED = new ChatConnection(State.NOT_CONNECTED, null, null);
    private static final ChatConnection WAITING_FOR_CONFIRMATION =
            new ChatConnection(State.WAITING_FOR_CONFIRMATION, null, null);

    private final State state;
    private final String reason;
    private final Instant nextTry;

    private ChatConnection(State state, String reason, Instant nextTry) {
        this.state = state;
        this.reason = reason;
        this.nextTry = nextTry;
    }

    /**
     * Returns the connection that is there: messages come and go, and the view shows no notice. A model starts with it.
     *
     * @return the connection in the state {@link State#CONNECTED}, without reason and next try
     * @since 1.1.0-RC3
     */
    public static ChatConnection connected() {
        return CONNECTED;
    }

    /**
     * Returns a lost connection that the host's backend tries again at the next try.
     *
     * @param nextTry when the backend tries to connect again
     * @param reason  why the connection was lost, as the backend tells it; null for none
     * @return the connection in the state {@link State#RECONNECTING}
     * @throws NullPointerException if the next try is null
     * @since 1.1.0-RC3
     */
    public static ChatConnection reconnecting(Instant nextTry, String reason) {
        return new ChatConnection(State.RECONNECTING, reason, Objects.requireNonNull(nextTry, "nextTry"));
    }

    /**
     * Returns the connection of a device that is not connected at all.
     *
     * @return the connection in the state {@link State#NOT_CONNECTED}, without reason and next try
     * @since 1.1.0-RC3
     */
    public static ChatConnection notConnected() {
        return NOT_CONNECTED;
    }

    /**
     * Returns the connection of a device that waits for the admin's confirmation.
     *
     * @return the connection in the state {@link State#WAITING_FOR_CONFIRMATION}, without reason and next try
     * @since 1.1.0-RC3
     */
    public static ChatConnection waitingForConfirmation() {
        return WAITING_FOR_CONFIRMATION;
    }

    /**
     * Returns a connection whose messages stopped coming, which the host's backend does not try again by itself.
     *
     * @param reason why the messages stopped, as the backend tells it; null for none
     * @return the connection in the state {@link State#STOPPED}, without next try
     * @since 1.1.0-RC3
     */
    public static ChatConnection stopped(String reason) {
        return new ChatConnection(State.STOPPED, reason, null);
    }

    /**
     * Returns the state of the connection.
     *
     * @return the state
     * @since 1.1.0-RC3
     */
    public State getState() {
        return state;
    }

    /**
     * Returns whether the connection is there, in the state {@link State#CONNECTED}.
     *
     * @return true while connected
     * @since 1.1.0-RC3
     */
    public boolean isConnected() {
        return state == State.CONNECTED;
    }

    /**
     * Returns why the connection is lost or stopped, as the host's backend tells it.
     *
     * @return the reason, null for none
     * @since 1.1.0-RC3
     */
    public String getReason() {
        return reason;
    }

    /**
     * Returns when the host's backend tries to connect again.
     *
     * @return the next try, null for none
     * @since 1.1.0-RC3
     */
    public Instant getNextTry() {
        return nextTry;
    }

    /**
     * Returns whether the other object is a connection of the same state, reason and next try.
     *
     * @param other the object to compare with
     * @return true when the other is an equal connection
     * @since 1.1.0-RC3
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof ChatConnection that && state == that.state && Objects.equals(reason, that.reason)
                && Objects.equals(nextTry, that.nextTry);
    }

    /**
     * Returns a hash code of the state, the reason and the next try.
     *
     * @return the hash code
     * @since 1.1.0-RC3
     */
    @Override
    public int hashCode() {
        return Objects.hash(state, reason, nextTry);
    }

    /**
     * Returns the state, and the next try and the reason where there are, for logs and tests.
     *
     * @return a text such as {@code ChatConnection[RECONNECTING, nextTry=2026-12-08T14:32:00Z, reason=Timeout]}
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatConnection[" + state + (nextTry == null ? "" : ", nextTry=" + nextTry)
                + (reason == null ? "" : ", reason=" + reason) + "]";
    }
}
