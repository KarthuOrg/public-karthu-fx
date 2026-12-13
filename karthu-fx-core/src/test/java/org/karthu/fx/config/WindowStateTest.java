package org.karthu.fx.config;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which stored window states the next start restores: a window opens where its title bar can be grabbed, with a size
 * that shows something, and otherwise centred on the primary screen. Mostly on screens given by hand, as a primary
 * screen of 1920 x 1040 beside a second one to its left; the last tests apply states to a stage that is never shown,
 * on the screens of the machine the tests run on.
 */
class WindowStateTest {

    /** A primary screen of 1920 x 1080 with a taskbar of 40 at the bottom. */
    private static final Rectangle2D PRIMARY = new Rectangle2D(0, 0, 1920, 1040);
    /** A second screen of 1280 x 1024 to the left of the primary, lower by 200. */
    private static final Rectangle2D LEFT = new Rectangle2D(-1280, 200, 1280, 1024);
    private static final List<Rectangle2D> SCREENS = List.of(PRIMARY, LEFT);

    @BeforeAll
    static void startToolkit() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
    }

    @Test
    @DisplayName("a window on a screen opens where it was, as large as it was, maximized or not")
    void onAScreenAsItWas() {
        WindowState onPrimary = new WindowState(100.5, 143.25, 1200, 800, false);
        assertEquals(onPrimary, onPrimary.placedOn(PRIMARY, SCREENS));

        WindowState onLeft = new WindowState(-1200, 300, 1000, 700, true);
        assertEquals(onLeft, onLeft.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window at the screen's edge or maximized, a few pixels outside it as Windows reports, stays there")
    void theFramesBorderOutsideTheScreen() {
        WindowState maximized = new WindowState(-8, -8, 1936, 1056, true);
        assertEquals(maximized, maximized.placedOn(PRIMARY, SCREENS));

        WindowState atTheTop = new WindowState(300, -7, 1000, 700, false);
        assertEquals(atTheTop, atTheTop.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window closed while minimized on Windows, at -32000, -32000, opens centred on the primary screen,"
            + " as large as it was")
    void minimizedOpensOnThePrimary() {
        WindowState minimized = new WindowState(-32000, -32000, 1200, 800, false);

        assertEquals(new WindowState(360, 120, 1200, 800, false), minimized.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a size of 0, or below 100 in one direction as a minimized window's, takes the default size where the"
            + " window was")
    void noUsableSizeTakesTheDefault() {
        WindowState zero = new WindowState(200, 150, 0, 0, false);
        assertEquals(new WindowState(200, 150, 1024, 768, false), zero.placedOn(PRIMARY, SCREENS));

        WindowState flat = new WindowState(200, 150, 160, 28, false);
        assertEquals(new WindowState(200, 150, 1024, 768, false), flat.placedOn(PRIMARY, SCREENS));

        WindowState least = new WindowState(200, 150, 100, 100, false);
        assertEquals(least, least.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window off every screen, or whose title bar cannot be grabbed, opens centred on the primary screen")
    void outOfReachOpensOnThePrimary() {
        WindowState centred = new WindowState(460, 170, 1000, 700, false);

        // Right of the primary, where a screen no longer is.
        assertEquals(centred, new WindowState(2500, 100, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Above the primary's top, the title bar out of sight.
        assertEquals(centred, new WindowState(300, -60, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // The top edge on the taskbar's height, below the screen's visual bounds.
        assertEquals(centred, new WindowState(300, 1010, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Only 20 pixels of the title bar on the primary's right edge.
        assertEquals(centred, new WindowState(1900, 100, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Left of the second screen, beside the primary.
        assertEquals(centred, new WindowState(-2400, 300, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Above the second screen, which starts lower than the primary, and left of the primary.
        assertEquals(centred, new WindowState(-1200, 50, 1000, 700, false).placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window placed on the primary screen is no larger than it, and a maximized one stays maximized")
    void placedNoLargerThanThePrimary() {
        WindowState fromALargeScreen = new WindowState(3000, 100, 2500, 1400, true);

        assertEquals(new WindowState(0, 0, 1920, 1040, true), fromALargeScreen.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("values that are no numbers, as of a damaged store, open the default size centred on the primary")
    void noNumbers() {
        WindowState damaged = new WindowState(Double.NaN, 100, Double.POSITIVE_INFINITY, 700, false);

        assertEquals(new WindowState(448, 136, 1024, 768, false), damaged.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("applied to a stage, a window closed minimized opens on the primary screen of the machine, maximized"
            + " as stored")
    void appliedMinimizedLandsOnThePrimary() {
        Rectangle2D primary = onFxThread(() -> Screen.getPrimary().getVisualBounds());
        Stage stage = onFxThread(() -> {
            Stage applied = new Stage();
            new WindowState(-32000, -32000, 0, 0, true).applyTo(applied);
            return applied;
        });

        assertTrue(primary.contains(stage.getX(), stage.getY()), "the window's corner is off the primary screen");
        assertEquals(Math.min(1024, primary.getWidth()), stage.getWidth());
        assertEquals(Math.min(768, primary.getHeight()), stage.getHeight());
        assertTrue(stage.isMaximized(), "the window is not maximized");
    }

    @Test
    @DisplayName("applied to a stage, a window on the primary screen opens where it was, as large as it was")
    void appliedOnThePrimaryAsItWas() {
        Rectangle2D primary = onFxThread(() -> Screen.getPrimary().getVisualBounds());
        WindowState stored = new WindowState(primary.getMinX() + 10, primary.getMinY() + 10,
                Math.min(400, primary.getWidth() - 10), Math.min(300, primary.getHeight() - 10), false);

        Stage stage = onFxThread(() -> {
            Stage applied = new Stage();
            stored.applyTo(applied);
            return applied;
        });

        assertEquals(stored, WindowState.fromStage(stage));
    }

    /** Runs a step on the JavaFX application thread, where stages are made, and gives its result. */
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
