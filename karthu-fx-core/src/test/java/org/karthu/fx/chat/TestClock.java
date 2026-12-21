package org.karthu.fx.chat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A clock for the chat view's timers that a test advances itself, so that no test waits: an action runs when the test
 * advances the clock to its time, in the order of the times, and a cancelled one never runs. Its local time starts at
 * 21 December 2026, 15:36:38, and moves as the test advances it.
 */
final class TestClock implements ChatClock {

    /** The local time the clock starts at. */
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 21, 15, 36, 38);

    /** An action waiting for its time, in the order it was planned. */
    private record Planned(Duration at, long order, Runnable action) {
    }

    private final List<Planned> planned = new ArrayList<>();
    private Duration now = Duration.ZERO;
    private long order;

    /** Puts the clock on a view and returns the clock. */
    static TestClock on(ChatView view) {
        TestClock clock = new TestClock();
        view.setClock(clock);
        return clock;
    }

    /** Puts the clock on a model and returns the clock. */
    static TestClock on(ChatModel model) {
        TestClock clock = new TestClock();
        model.setClock(clock);
        return clock;
    }

    @Override
    public Runnable after(Duration delay, Runnable action) {
        Planned plan = new Planned(now.plus(delay), order++, action);
        planned.add(plan);
        return () -> planned.remove(plan);
    }

    @Override
    public LocalDateTime now() {
        return START.plus(now);
    }

    /** Advances the clock by a number of seconds, running every action whose time comes, in order. */
    void advanceSeconds(double seconds) {
        advance(Duration.ofMillis(Math.round(seconds * 1000)));
    }

    /** Advances the clock, running every action whose time comes, in order, also those they plan meanwhile. */
    void advance(Duration by) {
        Duration until = now.plus(by);
        while (true) {
            Planned next = planned.stream()
                    .filter(plan -> plan.at().compareTo(until) <= 0)
                    .min(Comparator.comparing(Planned::at).thenComparingLong(Planned::order))
                    .orElse(null);
            if (next == null) {
                break;
            }
            planned.remove(next);
            now = next.at();
            next.action().run();
        }
        now = until;
    }

    /** The number of actions waiting for their time. */
    int waiting() {
        return planned.size();
    }
}
