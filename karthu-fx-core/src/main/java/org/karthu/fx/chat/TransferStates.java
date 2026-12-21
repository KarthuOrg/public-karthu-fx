package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;

import java.util.ArrayList;
import java.util.List;

/**
 * The checks of a file's transfer state the chat's components ask for, in one place: a transfer under way, one that
 * started, one that ended, done, failed or cancelled, an upload that was not sent and a file that is saved; how much of
 * a moving transfer is done, and the line a file's card states a transfer under way with. No transfer at all passes
 * none of the checks.
 */
final class TransferStates {

    private TransferStates() {
    }

    /** Whether a transfer waits or moves: in the queue, moving, or waiting for the connection. */
    static boolean underWay(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Waiting || started(transfer);
    }

    /** Whether a transfer left the queue and has not ended: it moves, or it waits for the connection. */
    static boolean started(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Moving || transfer instanceof ChatTransfer.WaitingForConnection;
    }

    /** Whether a transfer ended: done, failed or cancelled. */
    static boolean ended(ChatTransfer transfer) {
        return done(transfer) || notSent(transfer);
    }

    /** Whether a transfer is done. */
    static boolean done(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Done;
    }

    /** Whether a transfer failed. */
    static boolean failed(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Failed;
    }

    /** Whether the reader cancelled a transfer. */
    static boolean cancelled(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Cancelled;
    }

    /** Whether a transfer ended without the file: cancelled or failed, which leaves an upload not sent. */
    static boolean notSent(ChatTransfer transfer) {
        return cancelled(transfer) || failed(transfer);
    }

    /** Whether this device has a file: it is saved, or its transfer, its save, is done. */
    static boolean saved(ChatFile file) {
        return file.getSavedTo() != null || done(file.getTransfer());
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

    /**
     * The line of a transfer under way as a file's card states it, from the texts: the place in the queue, the bytes
     * moved with the speed and the time left, or the next try while it waits for the connection; null for any other
     * state.
     */
    static String line(ChatTransfer transfer, ChatTexts texts) {
        return switch (transfer) {
            case ChatTransfer.Waiting waiting -> ChatFormat.fill(texts.getTransferWaitingText(), waiting.place());
            case ChatTransfer.Moving moving -> moving.timeLeft() == null
                    ? ChatFormat.fill(texts.getTransferMovingWithoutTimeText(), ChatFormat.size(texts, moving.done()),
                    ChatFormat.size(texts, moving.total()), ChatFormat.speed(texts, moving.bytesPerSecond()))
                    : ChatFormat.fill(texts.getTransferMovingText(), ChatFormat.size(texts, moving.done()),
                    ChatFormat.size(texts, moving.total()), ChatFormat.speed(texts, moving.bytesPerSecond()),
                    ChatFormat.duration(texts, moving.timeLeft()));
            case ChatTransfer.WaitingForConnection waiting -> ChatFormat.fill(
                    texts.getTransferWaitingForConnectionText(), ChatFormat.time(texts, waiting.nextTry()));
            case null, default -> null;
        };
    }

    /** The texts the line of a transfer under way is made of, which a card that shows it follows. */
    static ObservableValue<?>[] lineTexts(ChatTexts texts) {
        List<ObservableValue<?>> lineTexts = new ArrayList<>(List.of(texts.transferWaitingTextProperty(),
                texts.transferMovingTextProperty(), texts.transferMovingWithoutTimeTextProperty(),
                texts.transferWaitingForConnectionTextProperty()));
        lineTexts.addAll(List.of(ChatFormat.formatTexts(texts)));
        return lineTexts.toArray(ObservableValue<?>[]::new);
    }

    /** How much of the whole is done, 0 to 1; 0 for a whole of nothing. */
    static double fraction(long done, long total) {
        return total <= 0 ? 0 : Math.min(1, (double) done / total);
    }
}
