package org.karthu.fx.chat;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * The state of a file's transfer: the {@linkplain ChatFile#transferProperty() transfer} of a {@link ChatFile}, set by
 * the host whenever its backend reports a change. The states mirror a backend that sends and saves files through a
 * queue: a file waits for its turn, moves, waits for the connection, and ends done, cancelled or failed. The host keeps
 * its queue and its rules; the chat view only shows the state, and reports what the reader does with it through
 * {@link ChatView#onCancelProperty() onCancel}, {@link ChatView#onRetryProperty() onRetry} and
 * {@link ChatView#onDismissProperty() onDismiss}.
 *
 * <p>Each state is an immutable record. What the view shows of a file the reader sends, an
 * {@linkplain ChatRoom#getUploads() upload}:
 * <table class="striped">
 *   <caption>The states of a transfer and what an upload's card shows</caption>
 *   <thead><tr><th scope="col">State</th><th scope="col">Shows</th></tr></thead>
 *   <tbody>
 *     <tr><th scope="row">{@link Waiting}</th><td><i>Waiting, place 2</i>, with <i>Cancel</i></td></tr>
 *     <tr><th scope="row">{@link Moving}</th><td>a bar, the size done of the whole, the speed and the time left,
 *         with <i>Cancel</i></td></tr>
 *     <tr><th scope="row">{@link WaitingForConnection}</th><td>the bar kept, <i>Waiting for the connection, next try
 *         at 14:32</i>, the reason in a tooltip, with <i>Cancel</i></td></tr>
 *     <tr><th scope="row">{@link Done}</th><td>the size and the type: the host takes the upload away once its message
 *         arrives</td></tr>
 *     <tr><th scope="row">{@link Cancelled}</th><td><i>Not sent: cancelled. Nobody sees the file.</i>, with a close
 *         button</td></tr>
 *     <tr><th scope="row">{@link Failed}</th><td><i>Not sent:</i> and the reason, with <i>Try again</i> and a close
 *         button</td></tr>
 *   </tbody>
 * </table>
 * A file of a message, whose transfers are the reader's saves, shows the same while its save waits or moves, with
 * <i>Cancel</i>. While nothing moves it offers <i>Save</i> ({@link ChatView#onSaveProperty() onSave}). After
 * {@link Done} it offers <i>Open</i> ({@link ChatView#onOpenFileProperty() onOpenFile}) and <i>Show in folder</i>
 * ({@link ChatView#onShowInFolderProperty() onShowInFolder}), as it does once the file is
 * {@linkplain ChatFile#savedToProperty() saved}, when it also says <i>Saved to</i> and the folder. After
 * {@link Cancelled} it shows as while nothing moves; after {@link Failed} it says <i>Not saved:</i> and the reason,
 * with <i>Try again</i>.
 * <pre>{@code
 * file.setTransfer(new ChatTransfer.Waiting(2));
 * file.setTransfer(new ChatTransfer.Moving(4_200_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
 * file.setTransfer(new ChatTransfer.Failed("Your storage is full."));
 * }</pre>
 * The view formats the sizes, the speed and the times itself, times in the time zone of the reader's computer.
 *
 * @since 1.1.0-RC3
 */
public sealed interface ChatTransfer {

    /**
     * The file waits in the host's queue for its turn.
     *
     * @param place the file's place in the queue, 1 for the next
     * @since 1.1.0-RC3
     */
    record Waiting(int place) implements ChatTransfer {

        /**
         * Creates the state of a file that waits for its turn.
         *
         * @param place the file's place in the queue, 1 for the next
         * @throws IllegalArgumentException if the place is less than 1
         * @since 1.1.0-RC3
         */
        public Waiting {
            if (place < 1) {
                throw new IllegalArgumentException("the place in the queue is less than 1: " + place);
            }
        }
    }

    /**
     * The file's bytes move.
     *
     * @param done           the bytes moved so far
     * @param total          the bytes of the whole file
     * @param bytesPerSecond how fast the bytes move, in bytes per second
     * @param timeLeft       how long the rest takes; null while the host cannot tell
     * @since 1.1.0-RC3
     */
    record Moving(long done, long total, double bytesPerSecond, Duration timeLeft) implements ChatTransfer {

        /**
         * Creates the state of a file whose bytes move.
         *
         * @param done           the bytes moved so far
         * @param total          the bytes of the whole file
         * @param bytesPerSecond how fast the bytes move, in bytes per second
         * @param timeLeft       how long the rest takes; null while the host cannot tell
         * @throws IllegalArgumentException if a count of bytes or the speed is negative, or the speed is not a number
         * @since 1.1.0-RC3
         */
        public Moving {
            requireBytes(done, total);
            if (!(bytesPerSecond >= 0)) {
                throw new IllegalArgumentException("the speed is negative or not a number: " + bytesPerSecond);
            }
        }
    }

    /**
     * The connection is lost: the file keeps what moved so far and waits for the host's next try.
     *
     * @param nextTry when the host tries again
     * @param reason  why the connection was lost, as the host's backend tells it; null for none
     * @param done    the bytes moved before the connection was lost
     * @param total   the bytes of the whole file
     * @since 1.1.0-RC3
     */
    record WaitingForConnection(Instant nextTry, String reason, long done, long total) implements ChatTransfer {

        /**
         * Creates the state of a file that waits for the connection.
         *
         * @param nextTry when the host tries again
         * @param reason  why the connection was lost, as the host's backend tells it; null for none
         * @param done    the bytes moved before the connection was lost
         * @param total   the bytes of the whole file
         * @throws NullPointerException     if the next try is null
         * @throws IllegalArgumentException if a count of bytes is negative
         * @since 1.1.0-RC3
         */
        public WaitingForConnection {
            Objects.requireNonNull(nextTry, "nextTry");
            requireBytes(done, total);
        }
    }

    /**
     * The transfer is done: the file is sent, or saved. The host sets a saved file's
     * {@linkplain ChatFile#savedToProperty() savedTo} with it.
     *
     * @since 1.1.0-RC3
     */
    record Done() implements ChatTransfer {
    }

    /**
     * The reader cancelled the transfer. A file the reader sent is not sent: nobody sees it.
     *
     * @since 1.1.0-RC3
     */
    record Cancelled() implements ChatTransfer {
    }

    /**
     * The transfer failed.
     *
     * @param reason why, the host's text, such as its backend's refusal of a file for the reader's full storage; null
     *               for none
     * @since 1.1.0-RC3
     */
    record Failed(String reason) implements ChatTransfer {
    }

    /** Rejects a negative count of bytes. */
    private static void requireBytes(long done, long total) {
        if (done < 0 || total < 0) {
            throw new IllegalArgumentException("a count of bytes is negative: " + done + " of " + total);
        }
    }
}
