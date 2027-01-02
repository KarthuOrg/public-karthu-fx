package org.karthu.fx.theme.scale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The size of a dialog's window with the window manager's frame, which the display the tests run on may not have.
 */
class DialogWindowTest {

    @Test
    @DisplayName("a size at 100 % is scaled without the frame, which stays as it is")
    void frameStays() {
        assertEquals(270, DialogWindow.scaled(270, 34, 1, 1080));
        assertEquals(236 * 0.5 + 34, DialogWindow.scaled(270, 34, 0.5, 1080));
        assertEquals(236 * 2 + 34, DialogWindow.scaled(270, 34, 2, 1080));
        assertEquals(1080, DialogWindow.scaled(600, 34, 3, 1080), "at most the screen's");
        assertEquals(1080, DialogWindow.scaled(1200, 34, 1, 1080), "also at 100 %");
        assertEquals(0, DialogWindow.scaled(0, 34, 2, 1080), "no size stays none");
    }
}
