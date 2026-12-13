package org.karthu.fx.config;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Immutable record representing window position and size.
 *
 * <p>A stored state need not fit the screens of the next start: a monitor may be gone, and on Windows a window closed
 * while minimized reports the position -32000, -32000. {@link #applyTo(Stage)} therefore restores a position only where
 * the window's top edge, which holds its title bar, can be grabbed on a screen, and a size only of at least 100 in each
 * direction. Otherwise the window opens centred on the primary screen, with the {@linkplain #DEFAULT default} size for
 * a size it refuses, so that it never opens out of sight.
 *
 * @param x         the window's x position on screen
 * @param y         the window's y position on screen
 * @param width     the window's width
 * @param height    the window's height
 * @param maximized whether the window is maximized
 */
public record WindowState(
        double x,
        double y,
        double width,
        double height,
        boolean maximized
) {

    /**
     * Default window state for new windows.
     */
    public static final WindowState DEFAULT = new WindowState(100, 100, 1024, 768, false);

    /**
     * The least width and height {@link #applyTo(Stage)} restores, below which it takes the default size: a window
     * smaller than this, such as one of size 0, shows nothing to grab.
     */
    static final double MIN_SIZE = 100;

    /**
     * How much of a restored window's top edge must lie on a screen: this wide, and the edge at most this far above the
     * screen's bottom, so that the title bar can be grabbed.
     */
    static final double GRIP = 48;

    /**
     * How far a restored window's top edge may lie above a screen's top: Windows reports a window that touches the
     * screen's edge, or is maximized, a few pixels outside it, the frame's invisible border.
     */
    static final double BORDER = 16;

    /**
     * Creates a WindowState from the current state of a Stage. The state of a minimized stage may lie off every
     * screen; {@link #applyTo(Stage)} places such a window on the primary screen.
     *
     * @param stage the stage to capture state from
     * @return a new WindowState reflecting the stage's current position and size
     */
    public static WindowState fromStage(Stage stage) {
        return new WindowState(
                stage.getX(),
                stage.getY(),
                stage.getWidth(),
                stage.getHeight(),
                stage.isMaximized()
        );
    }

    /**
     * Applies this window state to a Stage, as far as it fits the screens there are now: a position at which the
     * window's title bar cannot be grabbed on any screen, or that is no number, places the window in the middle of the
     * primary screen instead, and a width or height below 100, or that is no number, gives it the default size. The
     * window is never larger than the primary screen once it is placed there.
     *
     * @param stage the stage to apply the state to
     */
    public void applyTo(Stage stage) {
        List<Rectangle2D> screens = new ArrayList<>();
        for (Screen screen : Screen.getScreens()) {
            screens.add(screen.getVisualBounds());
        }
        WindowState placed = placedOn(Screen.getPrimary().getVisualBounds(), screens);
        stage.setX(placed.x);
        stage.setY(placed.y);
        stage.setWidth(placed.width);
        stage.setHeight(placed.height);
        stage.setMaximized(placed.maximized);
    }

    /**
     * This state as it fits the given screens: unchanged if its size is usable and its title bar can be grabbed on one
     * of them, else with the default size for an unusable size and centred on the primary screen, at most as large as
     * it, for a position out of reach.
     *
     * @param primary the visual bounds of the primary screen
     * @param screens the visual bounds of every screen, the primary among them
     * @return the state to restore
     */
    WindowState placedOn(Rectangle2D primary, List<Rectangle2D> screens) {
        boolean usableSize = isUsableSize(width) && isUsableSize(height);
        double w = usableSize ? width : DEFAULT.width;
        double h = usableSize ? height : DEFAULT.height;
        if (Double.isFinite(x) && Double.isFinite(y) && grippable(x, y, w, screens)) {
            return new WindowState(x, y, w, h, maximized);
        }
        w = Math.min(w, primary.getWidth());
        h = Math.min(h, primary.getHeight());
        return new WindowState(primary.getMinX() + (primary.getWidth() - w) / 2,
                primary.getMinY() + (primary.getHeight() - h) / 2, w, h, maximized);
    }

    private static boolean isUsableSize(double size) {
        return Double.isFinite(size) && size >= MIN_SIZE;
    }

    /** Whether a window's top edge lies on one of the screens, far enough in to grab its title bar. */
    private static boolean grippable(double x, double y, double width, List<Rectangle2D> screens) {
        for (Rectangle2D screen : screens) {
            double across = Math.min(x + width, screen.getMaxX()) - Math.max(x, screen.getMinX());
            boolean edgeOnScreen = y >= screen.getMinY() - BORDER && y <= screen.getMaxY() - GRIP;
            if (across >= GRIP && edgeOnScreen) {
                return true;
            }
        }
        return false;
    }
}
