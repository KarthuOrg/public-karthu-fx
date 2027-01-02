package org.karthu.fx.theme.scale;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.util.List;

/**
 * The screen a window belongs to, the one that shows the most of it: where its dialogs and its popups open.
 */
final class Screens {

    private Screens() {
    }

    /**
     * The area for windows of a window's screen, without the taskbar.
     *
     * @param window the window, null for none
     * @return the area, the primary screen's for no window, one that has no place yet and one no screen shows
     */
    static Rectangle2D areaOf(Window window) {
        if (window == null || Double.isNaN(window.getX())) {
            return Screen.getPrimary().getVisualBounds();
        }
        return showingMost(Screen.getScreens().stream().map(Screen::getVisualBounds).toList(),
                new Rectangle2D(window.getX(), window.getY(), window.getWidth(), window.getHeight()));
    }

    /**
     * The screen that shows the most of a window.
     *
     * @param screens the screens' areas, the primary one first
     * @param window  the window
     * @return one of the areas, the first where none shows any of the window
     */
    static Rectangle2D showingMost(List<Rectangle2D> screens, Rectangle2D window) {
        Rectangle2D most = screens.getFirst();
        for (Rectangle2D screen : screens) {
            if (shared(screen, window) > shared(most, window)) {
                most = screen;
            }
        }
        return most;
    }

    /** The area two rectangles share. */
    private static double shared(Rectangle2D one, Rectangle2D other) {
        double width = Math.min(one.getMaxX(), other.getMaxX()) - Math.max(one.getMinX(), other.getMinX());
        double height = Math.min(one.getMaxY(), other.getMaxY()) - Math.max(one.getMinY(), other.getMinY());
        return Math.max(0, width) * Math.max(0, height);
    }
}
