package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatTransfer;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The simulated backend's transfers: the files the reader sends and saves, moved by the simulated time, nothing read
 * or written. They follow a backend with queues, as secureshare's: files are sent one at a time in the order they were
 * sent, saves run two at once, the others wait with their place. Without a connection a moving file keeps its
 * progress and waits for the next try, after pauses that double from 2 up to 30 seconds; once the connection is back
 * it goes on at once. Each change of a transfer goes into its file's {@link ChatFile#transferProperty() transfer}.
 */
final class SimulatedTransfers {

    /** How many saves run at once. */
    static final int PARALLEL_SAVES = 2;

    /** The first pause before the next try without a connection, and the longest. */
    private static final long FIRST_PAUSE = 2;
    private static final long LONGEST_PAUSE = 30;

    /** What the transfers ask of the host and tell it. */
    interface Backend {

        /** The simulated time. */
        Instant now();

        /** Whether the backend has its connection. */
        boolean connected();

        /** Why the connection is lost. */
        String connectionLost();

        /** How fast the bytes move. */
        double bytesPerSecond();

        /** Why the backend refuses to take a file the reader sends, null when it takes it. */
        String refusal(ChatFile file);

        /** Whether a transfer breaks off halfway. */
        boolean breaksOff();

        /** A file the reader sent is there. */
        void sent(ChatFile file, ChatRoom room);

        /** A file the reader saved is there. */
        void saved(ChatFile file, Path target);

        /** Says what happened. */
        void log(String line);
    }

    /** A file's transfer: a send into a room, or a save to a target. */
    private static final class Transfer {

        final ChatFile file;
        final ChatRoom room;
        final Path target;
        double done;
        Instant nextTry;
        long pause;

        Transfer(ChatFile file, ChatRoom room, Path target) {
            this.file = file;
            this.room = room;
            this.target = target;
        }

        boolean upload() {
            return target == null;
        }
    }

    private final Backend backend;
    private final List<Transfer> sendQueue = new ArrayList<>();
    private final List<Transfer> saveQueue = new ArrayList<>();
    private final List<Transfer> running = new ArrayList<>();
    /** Every file's last transfer, for Cancel and Try again. */
    private final Map<ChatFile, Transfer> transfers = new IdentityHashMap<>();

    SimulatedTransfers(Backend backend) {
        this.backend = backend;
    }

    /** Sends a file of the reader's into a room: it waits for its turn, then moves. */
    void send(ChatFile file, ChatRoom room) {
        enqueue(new Transfer(file, room, null));
    }

    /** Saves a file to a target: it waits while two saves run, then moves. */
    void save(ChatFile file, Path target) {
        enqueue(new Transfer(file, null, target));
    }

    /** Ends a file's transfer that waits or moves: cancelled, nothing sent or saved. */
    void cancel(ChatFile file) {
        Transfer transfer = transfers.get(file);
        if (transfer == null || !(sendQueue.remove(transfer) | saveQueue.remove(transfer) | running.remove(transfer))) {
            return;
        }
        file.setTransfer(new ChatTransfer.Cancelled());
        backend.log("Cancelled " + (transfer.upload() ? "sending " : "saving ") + file.getName());
        pump();
    }

    /** Starts a file's last transfer again from the start. */
    void retry(ChatFile file) {
        Transfer transfer = transfers.get(file);
        if (transfer != null && !sendQueue.contains(transfer) && !saveQueue.contains(transfer)
                && !running.contains(transfer)) {
            backend.log("Trying again: " + file.getName());
            enqueue(transfer);
        }
    }

    /** Forgets a file: its transfer ends without a word, as when its message is deleted or its card closed. */
    void forget(ChatFile file) {
        Transfer transfer = transfers.remove(file);
        if (transfer != null) {
            sendQueue.remove(transfer);
            saveQueue.remove(transfer);
            running.remove(transfer);
            pump();
        }
    }

    /** Moves the running transfers on by the time that passed, and starts what may start. */
    void tick(Duration elapsed) {
        Instant now = backend.now();
        for (Transfer transfer : List.copyOf(running)) {
            if (!backend.connected()) {
                if (transfer.nextTry == null) {
                    transfer.pause = FIRST_PAUSE;
                    transfer.nextTry = now.plusSeconds(transfer.pause);
                } else if (!now.isBefore(transfer.nextTry)) {
                    transfer.pause = Math.min(transfer.pause * 2, LONGEST_PAUSE);
                    transfer.nextTry = now.plusSeconds(transfer.pause);
                }
                show(transfer);
                continue;
            }
            transfer.nextTry = null;
            long total = transfer.file.getSize();
            transfer.done = Math.min(total, transfer.done + backend.bytesPerSecond() * elapsed.toMillis() / 1000.0);
            if (backend.breaksOff() && transfer.done * 2 >= total) {
                fail(transfer, "the connection broke off.");
            } else if (transfer.done >= total) {
                running.remove(transfer);
                if (transfer.upload()) {
                    backend.sent(transfer.file, transfer.room);
                } else {
                    backend.saved(transfer.file, transfer.target);
                }
            } else {
                show(transfer);
            }
        }
        pump();
    }

    private void enqueue(Transfer transfer) {
        transfers.put(transfer.file, transfer);
        transfer.done = 0;
        transfer.nextTry = null;
        (transfer.upload() ? sendQueue : saveQueue).add(transfer);
        pump();
    }

    /**
     * Starts what may start while the connection is there, one send and two saves at a time, and numbers the places of
     * the others.
     */
    private void pump() {
        if (backend.connected()) {
            while (running.stream().noneMatch(Transfer::upload) && !sendQueue.isEmpty()) {
                start(sendQueue.remove(0));
            }
            while (running.stream().filter(transfer -> !transfer.upload()).count() < PARALLEL_SAVES
                    && !saveQueue.isEmpty()) {
                start(saveQueue.remove(0));
            }
        }
        for (List<Transfer> queue : List.of(sendQueue, saveQueue)) {
            for (int place = 1; place <= queue.size(); place++) {
                queue.get(place - 1).file.setTransfer(new ChatTransfer.Waiting(place));
            }
        }
    }

    /** Starts a transfer, unless the backend refuses the file. */
    private void start(Transfer transfer) {
        String refusal = transfer.upload() ? backend.refusal(transfer.file) : null;
        if (refusal != null) {
            fail(transfer, refusal);
            return;
        }
        running.add(transfer);
        show(transfer);
    }

    private void fail(Transfer transfer, String reason) {
        running.remove(transfer);
        transfer.file.setTransfer(new ChatTransfer.Failed(reason));
        backend.log("Could not " + (transfer.upload() ? "send " : "save ") + transfer.file.getName() + ": " + reason);
    }

    /** Sets the state of a running transfer: moving, or waiting for the connection. */
    private void show(Transfer transfer) {
        long total = transfer.file.getSize();
        if (transfer.nextTry != null) {
            transfer.file.setTransfer(new ChatTransfer.WaitingForConnection(transfer.nextTry,
                    backend.connectionLost(), (long) transfer.done, total));
            return;
        }
        double speed = backend.bytesPerSecond();
        Duration left = Duration.ofMillis(Math.round((total - transfer.done) * 1000 / speed));
        transfer.file.setTransfer(new ChatTransfer.Moving((long) transfer.done, total, speed, left));
    }
}
