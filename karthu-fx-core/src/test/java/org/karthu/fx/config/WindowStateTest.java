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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where and how large a window opens: a new one at the size of its content in the middle of the primary screen, or
 * maximized where that does not fit, and a kept one wholly on the screen that holds most of it, moved in, maximized
 * where it is larger than the screen, or centred on the primary screen where its screen is gone. Mostly on screens
 * given by hand, as a primary screen of 1920 x 1040 beside a second one to its left; the tests named "applied" apply
 * states to a stage that is never shown, on the screens of the machine the tests run on.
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
    @DisplayName("first start: content and frame that fit the primary screen open at that size in its middle")
    void firstStartFitsInTheMiddle() {
        // 1920 x 1080 and 1280 x 1024, each with a taskbar of 40.
        assertEquals(new WindowState(352, 50, 1216, 940, false),
                WindowState.forContent(1200, 900, new Rectangle2D(0, 0, 1920, 1040)));
        assertEquals(new WindowState(32, 22, 1216, 940, false),
                WindowState.forContent(1200, 900, new Rectangle2D(0, 0, 1280, 984)));
    }

    @Test
    @DisplayName("first start: content too large for the primary screen opens maximized, Restore giving 90 % of the"
            + " screen in its middle, in whole pixels")
    void firstStartTooLargeOpensMaximized() {
        // 1024 x 768 and 1366 x 768, each with a taskbar of 40.
        assertEquals(new WindowState(51, 36, 922, 655, true),
                WindowState.forContent(1200, 900, new Rectangle2D(0, 0, 1024, 728)));
        assertEquals(new WindowState(68, 36, 1229, 655, true),
                WindowState.forContent(1200, 900, new Rectangle2D(0, 0, 1366, 728)));
    }

    @Test
    @DisplayName("first start: the frame's allowance of 16 by 40 counts, and a window that fits only without it opens"
            + " maximized")
    void firstStartCountsTheFrame() {
        Rectangle2D primary = new Rectangle2D(0, 0, 1280, 984);

        assertEquals(new WindowState(0, 0, 1280, 984, false), WindowState.forContent(1264, 944, primary));
        assertTrue(WindowState.forContent(1270, 900, primary).maximized(), "16 wider than the screen");
        assertTrue(WindowState.forContent(1200, 950, primary).maximized(), "6 higher than the screen");
    }

    @Test
    @DisplayName("first start: tiny content gives a window of the least size of 100, which a kept state keeps too")
    void firstStartAtLeastTheLeastSize() {
        Rectangle2D primary = new Rectangle2D(0, 0, 1280, 984);

        WindowState tiny = WindowState.forContent(20, 20, primary);

        assertEquals(new WindowState(590, 442, 100, 100, false), tiny);
        assertEquals(tiny, tiny.placedOn(primary, List.of(primary)));
    }

    @Test
    @DisplayName("first start: decided against the primary screen of the machine, and a content size that is no"
            + " number or not above 0 is refused")
    void firstStartOnTheMachinesPrimary() {
        Rectangle2D primary = onFxThread(() -> Screen.getPrimary().getVisualBounds());

        assertEquals(WindowState.forContent(400, 300, primary), onFxThread(() -> WindowState.forContent(400, 300)));
        assertThrows(IllegalArgumentException.class, () -> WindowState.forContent(0, 300));
        assertThrows(IllegalArgumentException.class, () -> WindowState.forContent(400, -1));
        assertThrows(IllegalArgumentException.class, () -> WindowState.forContent(Double.NaN, 300));
        assertThrows(IllegalArgumentException.class, () -> WindowState.forContent(400, Double.POSITIVE_INFINITY));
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

        // Snapped to the left and to the right half, the border 7 wide on three sides.
        WindowState snappedLeft = new WindowState(-7, 0, 974, 1047, false);
        assertEquals(snappedLeft, snappedLeft.placedOn(PRIMARY, SCREENS));
        WindowState snappedRight = new WindowState(953, 0, 974, 1047, false);
        assertEquals(snappedRight, snappedRight.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window kept as maximized opens maximized, its normal bounds placed as those of any window, for"
            + " Restore")
    void keptAsMaximized() {
        // Past the primary's right and bottom edge.
        assertEquals(new WindowState(920, 340, 1000, 700, true),
                new WindowState(1500, 900, 1000, 700, true).placedOn(PRIMARY, SCREENS));
        // On a monitor that is gone.
        assertEquals(new WindowState(460, 170, 1000, 700, true),
                new WindowState(2500, 100, 1000, 700, true).placedOn(PRIMARY, SCREENS));
        // Larger than the second screen it is mostly on.
        assertEquals(new WindowState(-1216, 251, 1152, 922, true),
                new WindowState(-1250, 250, 1300, 1100, true).placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("of two screens one above the other, a window belongs to the one that holds its larger part")
    void screensOneAboveTheOther() {
        Rectangle2D above = new Rectangle2D(0, -1024, 1280, 1024);
        List<Rectangle2D> screens = List.of(PRIMARY, above);

        // 400 of its 700 rows on the primary.
        assertEquals(new WindowState(100, 0, 1000, 700, false),
                new WindowState(100, -300, 1000, 700, false).placedOn(PRIMARY, screens));
        // 500 of its 700 rows on the screen above.
        assertEquals(new WindowState(100, -700, 1000, 700, false),
                new WindowState(100, -500, 1000, 700, false).placedOn(PRIMARY, screens));
    }

    @Test
    @DisplayName("the default state on a screen of 1024 x 768 opens maximized, as it is larger than the screen")
    void defaultOnASmallScreen() {
        Rectangle2D small = new Rectangle2D(0, 0, 1024, 728);

        assertEquals(new WindowState(51, 36, 922, 655, true), WindowState.DEFAULT.placedOn(small, List.of(small)));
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
    @DisplayName("a window off every screen opens centred on the primary screen, as large as it was")
    void offEveryScreenOpensOnThePrimary() {
        WindowState centred = new WindowState(460, 170, 1000, 700, false);

        // Right of the primary, where a screen no longer is.
        assertEquals(centred, new WindowState(2500, 100, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Left of the second screen, beside the primary.
        assertEquals(centred, new WindowState(-2400, 300, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Below every screen.
        assertEquals(centred, new WindowState(300, 1300, 1000, 700, false).placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window that reaches past the edges of its screen moves just far enough to lie wholly on it, as"
            + " large as it was")
    void pastAnEdgeMovesIn() {
        // Above the primary's top, the title bar out of sight.
        assertEquals(new WindowState(300, 0, 1000, 700, false),
                new WindowState(300, -60, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // The top edge on the taskbar's height, below the screen's visual bounds.
        assertEquals(new WindowState(300, 340, 1000, 700, false),
                new WindowState(300, 1010, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Only 20 pixels on the primary's right edge.
        assertEquals(new WindowState(920, 100, 1000, 700, false),
                new WindowState(1900, 100, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Past the right and the bottom edge at once.
        assertEquals(new WindowState(920, 340, 1000, 700, false),
                new WindowState(1500, 900, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Above the second screen, which starts lower than the primary, and left of the primary.
        assertEquals(new WindowState(-1200, 200, 1000, 700, false),
                new WindowState(-1200, 50, 1000, 700, false).placedOn(PRIMARY, SCREENS));
        // Wider than the screen by less than its border on each side: in its middle.
        assertEquals(new WindowState(-15, 100, 1950, 700, false),
                new WindowState(500, 100, 1950, 700, false).placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window larger than its screen opens maximized there, Restore giving 90 % of that screen in its"
            + " middle")
    void largerThanItsScreenOpensMaximizedThere() {
        // Mostly on the second screen, higher than it.
        assertEquals(new WindowState(-1216, 251, 1152, 922, true),
                new WindowState(-1250, 250, 1300, 1100, false).placedOn(PRIMARY, SCREENS));
        // Wider than the primary.
        assertEquals(new WindowState(96, 52, 1728, 936, true),
                new WindowState(0, 0, 2000, 1000, false).placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("a window off every screen and larger than the primary opens maximized there, Restore giving 90 % of"
            + " it in its middle")
    void offEveryScreenAndLargerThanThePrimary() {
        WindowState fromALargeScreen = new WindowState(3000, 100, 2500, 1400, false);

        assertEquals(new WindowState(96, 52, 1728, 936, true), fromALargeScreen.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("values that are no numbers, as of a damaged store, open the default size centred on the primary")
    void noNumbers() {
        WindowState damaged = new WindowState(Double.NaN, 100, Double.POSITIVE_INFINITY, 700, false);

        assertEquals(new WindowState(448, 136, 1024, 768, false), damaged.placedOn(PRIMARY, SCREENS));
    }

    @Test
    @DisplayName("applied to a stage, a window closed minimized opens on the primary screen of the machine, larger than"
            + " the default size, with the default size and maximized as stored")
    void appliedMinimizedLandsOnThePrimary() {
        Rectangle2D primary = onFxThread(() -> Screen.getPrimary().getVisualBounds());
        Stage stage = onFxThread(() -> {
            Stage applied = new Stage();
            new WindowState(-32000, -32000, 0, 0, true).applyTo(applied);
            return applied;
        });

        assertTrue(primary.contains(stage.getX(), stage.getY()), "the window's corner is off the primary screen");
        assertEquals(1024, stage.getWidth());
        assertEquals(768, stage.getHeight());
        assertTrue(stage.isMaximized(), "the window is not maximized");
    }

    @Test
    @DisplayName("applied to a stage, a maximized window gets the normal bounds the state fitted to the screens gives,"
            + " for Restore, and is maximized")
    void appliedMaximizedKeepsTheFittedNormalBounds() {
        Rectangle2D primary = onFxThread(() -> Screen.getPrimary().getVisualBounds());
        WindowState stored = new WindowState(-32000, -32000, primary.getWidth() / 2, primary.getHeight() / 2, true);

        WindowState fitted = onFxThread(stored::fittedToScreens);
        Stage stage = onFxThread(() -> {
            Stage applied = new Stage();
            stored.applyTo(applied);
            return applied;
        });

        assertEquals(new WindowState(primary.getMinX() + Math.floor(primary.getWidth() / 4),
                primary.getMinY() + Math.floor(primary.getHeight() / 4), primary.getWidth() / 2,
                primary.getHeight() / 2, true), fitted);
        assertEquals(fitted, WindowState.fromStage(stage));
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
