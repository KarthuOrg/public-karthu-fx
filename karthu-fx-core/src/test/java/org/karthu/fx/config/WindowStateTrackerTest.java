package org.karthu.fx.config;

import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * What a tracker of a window's state reports and gives: the normal bounds, also while the window is maximized or
 * minimized, once the window has rested, and at once for the close. On a real stage that is never shown: the private
 * display of the tests has no window manager, so each test moves, sizes and maximizes the stage itself, as a window
 * manager would. The rest is shortened to 300 ms, except in the test of the half second itself.
 */
class WindowStateTrackerTest {

    /** The rest these tests give the tracker, shorter than the half second of an application. */
    private static final Duration REST = Duration.millis(300);
    /** How long a test waits for a report that is to come. */
    private static final long COMES_MS = 2000;

    /** The state applied to the stage before the tracker follows it. */
    private static final WindowState APPLIED = new WindowState(100, 80, 800, 600, false);

    private final BlockingQueue<WindowState> reports = new LinkedBlockingQueue<>();
    private Stage stage;
    private WindowStateTracker tracker;

    @BeforeAll
    static void startToolkit() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
    }

    @BeforeEach
    void followAStage() {
        stage = onFxThread(() -> {
            Stage followed = new Stage();
            followed.setX(APPLIED.x());
            followed.setY(APPLIED.y());
            followed.setWidth(APPLIED.width());
            followed.setHeight(APPLIED.height());
            return followed;
        });
        tracker = onFxThread(() -> WindowStateTracker.follow(stage, APPLIED, reports::add, REST));
    }

    @AfterEach
    void stopFollowing() {
        onFxThread(() -> {
            tracker.stop();
            return null;
        });
    }

    @Test
    @DisplayName("a moved window is reported once it has rested, with its new place")
    void movedIsReportedAfterTheRest() throws InterruptedException {
        onFxThread(() -> {
            stage.setX(300);
            stage.setY(200);
            return null;
        });

        assertNull(reports.poll(100, TimeUnit.MILLISECONDS), "reported before the window rested");
        assertEquals(new WindowState(300, 200, 800, 600, false), reports.poll(COMES_MS, TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("a window dragged is reported once, after the drag, not while it moves")
    void notDuringADrag() throws InterruptedException {
        for (int step = 1; step <= 8; step++) {
            double x = 100 + 20 * step;
            onFxThread(() -> {
                stage.setX(x);
                return null;
            });
            assertNull(reports.poll(60, TimeUnit.MILLISECONDS), "reported during the drag, at step " + step);
        }

        assertEquals(new WindowState(260, 80, 800, 600, false), reports.poll(COMES_MS, TimeUnit.MILLISECONDS));
        assertNull(reports.poll(400, TimeUnit.MILLISECONDS), "reported twice");
    }

    @Test
    @DisplayName("a maximized window is reported with the normal bounds it had before, and maximized")
    void maximizedKeepsTheNormalBounds() throws InterruptedException {
        onFxThread(() -> {
            stage.setMaximized(true);
            maximizeAsAWindowManager();
            return null;
        });

        WindowState expected = new WindowState(100, 80, 800, 600, true);
        assertEquals(expected, reports.poll(COMES_MS, TimeUnit.MILLISECONDS));
        assertEquals(expected, onFxThread(tracker::getState));
    }

    @Test
    @DisplayName("a window whose move to the screen's corner comes before it reports maximized, as on Windows, keeps"
            + " the normal bounds it had before")
    void moveBeforeMaximizedKeepsTheNormalBounds() throws InterruptedException {
        onFxThread(() -> {
            maximizeAsAWindowManager();
            stage.setMaximized(true);
            return null;
        });

        assertEquals(new WindowState(100, 80, 800, 600, true), reports.poll(COMES_MS, TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("a minimized window, at -32000 as on Windows, keeps its normal bounds and is not reported, as its"
            + " state is the same")
    void minimizedKeepsTheNormalBounds() throws InterruptedException {
        onFxThread(() -> {
            stage.setIconified(true);
            stage.setX(-32000);
            stage.setY(-32000);
            return null;
        });

        assertEquals(APPLIED, onFxThread(tracker::getState));
        assertNull(reports.poll(600, TimeUnit.MILLISECONDS), "reported an unchanged state");
    }

    @Test
    @DisplayName("a window restored after it was maximized is reported with its normal bounds, not maximized")
    void restoredIsReportedNotMaximized() throws InterruptedException {
        onFxThread(() -> {
            stage.setMaximized(true);
            maximizeAsAWindowManager();
            return null;
        });
        assertEquals(new WindowState(100, 80, 800, 600, true), reports.poll(COMES_MS, TimeUnit.MILLISECONDS));

        onFxThread(() -> {
            stage.setX(100);
            stage.setY(80);
            stage.setMaximized(false);
            stage.setWidth(800);
            stage.setHeight(600);
            return null;
        });

        assertEquals(APPLIED, reports.poll(COMES_MS, TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("the state is there at once, for the close, before the window rested")
    void stateAtOnce() {
        WindowState moved = onFxThread(() -> {
            stage.setX(400);
            stage.setWidth(900);
            return tracker.getState();
        });
        assertEquals(new WindowState(400, 80, 900, 600, false), moved);

        WindowState maximized = onFxThread(() -> {
            stage.setMaximized(true);
            maximizeAsAWindowManager();
            return tracker.getState();
        });
        assertEquals(new WindowState(400, 80, 900, 600, true), maximized, "the move before is the normal bounds");
    }

    @Test
    @DisplayName("a stopped tracker reports nothing, neither a change before it stopped nor one after")
    void stoppedReportsNothing() throws InterruptedException {
        onFxThread(() -> {
            stage.setX(300);
            tracker.stop();
            stage.setY(200);
            return null;
        });

        assertNull(reports.poll(600, TimeUnit.MILLISECONDS), "reported after it stopped");
    }

    @Test
    @DisplayName("an application's tracker reports a window after it has rested for half a second")
    void anApplicationsTrackerRestsHalfASecond() throws InterruptedException {
        BlockingQueue<WindowState> settled = new LinkedBlockingQueue<>();
        WindowStateTracker halfASecond = onFxThread(() -> WindowStateTracker.follow(stage, APPLIED, settled::add));
        try {
            onFxThread(() -> {
                stage.setX(300);
                return null;
            });

            assertNull(settled.poll(400, TimeUnit.MILLISECONDS), "reported before half a second");
            assertEquals(new WindowState(300, 80, 800, 600, false), settled.poll(COMES_MS, TimeUnit.MILLISECONDS));
        } finally {
            onFxThread(() -> {
                halfASecond.stop();
                return null;
            });
        }
    }

    /** Moves and sizes the stage over the whole screen, as a window manager does when it maximizes a window. */
    private void maximizeAsAWindowManager() {
        stage.setX(-8);
        stage.setY(-8);
        stage.setWidth(1616);
        stage.setHeight(1016);
    }

    /** Runs a step on the JavaFX application thread, where stages live, and gives its result. */
    private static <T> T onFxThread(Supplier<T> step) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(step.get());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.orTimeout(10, TimeUnit.SECONDS).join();
    }
}
