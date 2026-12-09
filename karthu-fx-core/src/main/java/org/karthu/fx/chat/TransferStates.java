package org.karthu.fx.chat;

/**
 * The groups of a file's transfer states the chat's components ask for, in one place: a transfer under way, one that
 * ended, and an upload that was not sent. No transfer at all belongs to none of them.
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
}
