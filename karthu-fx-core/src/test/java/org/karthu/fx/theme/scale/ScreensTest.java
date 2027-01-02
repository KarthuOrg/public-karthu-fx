package org.karthu.fx.theme.scale;

import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Which of several screens a window belongs to: the display the tests run on may have one only.
 */
class ScreensTest {

    private static final Rectangle2D LEFT = new Rectangle2D(0, 0, 1920, 1080);
    private static final Rectangle2D RIGHT = new Rectangle2D(1920, 0, 2560, 1440);

    @Test
    @DisplayName("a window belongs to the screen that shows the most of it, to the first where none shows any")
    void screenOfAWindow() {
        List<Rectangle2D> screens = List.of(LEFT, RIGHT);

        assertEquals(RIGHT, Screens.showingMost(screens, new Rectangle2D(1820, 100, 1000, 600)));
        assertEquals(LEFT, Screens.showingMost(screens, new Rectangle2D(1000, 100, 1000, 600)));
        assertEquals(RIGHT, Screens.showingMost(screens, new Rectangle2D(1500, 900, 900, 500)));
        assertEquals(LEFT, Screens.showingMost(screens, new Rectangle2D(-900, -700, 100, 100)));
    }
}
