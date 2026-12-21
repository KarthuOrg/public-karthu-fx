package org.karthu.fx.chat;

/**
 * The groups of a file's transfer states the chat's components ask for, in one place: a transfer under way, one that
 * ended, and an upload that was not sent, and how much of a moving transfer is done. No transfer at all belongs to none
 * of them.
 */
final class TransferStates {

    private TransferStates() {
    }

    /** Whether a transfer waits or moves: in the queue, moving, or waiting for the connection. */
    static boolean underWay(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Waiting || transfer instanceof ChatTransfer.Moving
                || transfer instanceof ChatTransfer.WaitingForConnection;
    }

    /** Whether a transfer ended: done, failed or cancelled. */
    static boolean ended(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Done || notSent(transfer);
    }

    /** Whether a transfer ended without the file: cancelled or failed, which leaves an upload not sent. */
    static boolean notSent(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Cancelled || transfer instanceof ChatTransfer.Failed;
    }

    /**
     * How much of a transfer's bytes moved, 0 to 1, while it moves or waits for the connection; -1 for any other state,
     * which shows no bar.
     */
    static double moved(ChatTransfer transfer) {
        return switch (transfer) {
            case ChatTransfer.Moving moving -> fraction(moving.done(), moving.total());
            case ChatTransfer.WaitingForConnection waiting -> fraction(waiting.done(), waiting.total());
            case null, default -> -1;
        };
    }

    /** How much of the whole is done, 0 to 1; 0 for a whole of nothing. */
    static double fraction(long done, long total) {
        return total <= 0 ? 0 : Math.min(1, (double) done / total);
    }
}
