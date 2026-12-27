package org.karthu.fx.config;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * A window's place and size, kept between runs, and whether it is maximized.
 *
 * <p>The place and size are the window's <em>normal bounds</em>: those it has when it is neither maximized nor
 * minimized, to which <em>Restore</em> returns. A {@link WindowStateTracker} follows a stage and gives them also while
 * the stage is maximized, when JavaFX reports the maximized bounds.
 *
 * <p>A kept state need not fit the screens of the next start: a monitor may be gone or smaller, and on Windows a
 * window closed while minimized reports the position -32000, -32000. {@link #applyTo(Stage)} therefore places every
 * window wholly on a screen, within its usable area, the screen without the taskbar:
 * <ul>
 *   <li>The window belongs to the screen that holds the largest part of it. There it stays where it is if it fits,
 *       its frame's invisible border allowed: Windows reports a window that touches a screen's edge or is snapped up to
 *       16 pixels outside it on each side.</li>
 *   <li>A window that reaches past the edges of its screen moves just far enough to lie wholly on it, as large as it
 *       was.</li>
 *   <li>A window larger than its screen opens maximized there, and its normal bounds take 90 % of the screen's usable
 *       area in its middle.</li>
 *   <li>A window on no screen at all, or whose place is no number, opens as large as it was in the middle of the
 *       primary screen, or maximized there as above where it is larger than the primary screen.</li>
 *   <li>A width or height below 100, or that is no number, takes the {@linkplain #DEFAULT default} size.</li>
 *   <li>A window kept as maximized opens maximized, its normal bounds placed by the same rules.</li>
 * </ul>
 * A new window, for which nothing is kept, takes its state from the size of its content with
 * {@link #forContent(double, double)}, decided against the primary screen.
 *
 * @param x         the x position of the window's normal bounds on screen
 * @param y         the y position of the window's normal bounds on screen
 * @param width     the width of the window's normal bounds
 * @param height    the height of the window's normal bounds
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
     * Default window state for new windows: 1024 x 768 at 100, 100. On a screen too small for it,
     * {@link #applyTo(Stage)} opens it maximized.
     */
    public static final WindowState DEFAULT = new WindowState(100, 100, 1024, 768, false);

    /**
     * The least width and height {@link #applyTo(Stage)} restores, below which it takes the default size: a window
     * smaller than this, such as one of size 0, shows nothing to grab.
     */
    static final double MIN_SIZE = 100;

    /**
     * How far a window may reach past each edge of a screen's usable area and still fit it: Windows reports a window
     * that touches the screen's edge, is snapped or is maximized a few pixels outside it, the frame's invisible border.
     */
    static final double BORDER = 16;

    /** The share of a screen's usable area the normal bounds of a window take that is maximized as too large. */
    static final double RESTORED_SHARE = 0.9;

    /** The width a window's frame adds to its content, before the window shows: a Windows frame at 100 %. */
    static final double FRAME_WIDTH = 16;

    /** The height a window's frame adds to its content, its title bar among it, before the window shows. */
    static final double FRAME_HEIGHT = 40;

    /**
     * The state of a new window that is to hold content of the given size, as at an application's first start, when
     * nothing is kept: before the window shows, its frame is unknown, so the frame of a window on Windows at 100 %, 16
     * in width and 40 in height, is added to the content. Where content and frame fit the usable area of the primary
     * screen, without the taskbar, the window is that large and stands in the middle of the screen. Otherwise it is
     * maximized on the primary screen, and its normal bounds, to which <em>Restore</em> returns, take 90 % of the
     * usable area in its middle.
     *
     * <p>Like a kept state, it is applied with {@link #applyTo(Stage)}, which leaves it as it is on the same screens.
     *
     * @param contentWidth  the width of the window's content, its scene
     * @param contentHeight the height of the window's content
     * @return the state of the new window
     * @throws IllegalArgumentException if the width or the height is no number, infinite or not above 0
     * @since 1.1.0-RC3
     */
    public static WindowState forContent(double contentWidth, double contentHeight) {
        if (!(contentWidth > 0 && contentWidth < Double.POSITIVE_INFINITY)
                || !(contentHeight > 0 && contentHeight < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException(
                    "the content's size must be above 0: " + contentWidth + " x " + contentHeight);
        }
        return forContent(contentWidth, contentHeight, Screen.getPrimary().getVisualBounds());
    }

    /** The state of a new window for content of the given size, decided against the given primary screen. */
    static WindowState forContent(double contentWidth, double contentHeight, Rectangle2D primary) {
        double w = Math.max(contentWidth + FRAME_WIDTH, MIN_SIZE);
        double h = Math.max(contentHeight + FRAME_HEIGHT, MIN_SIZE);
        if (fitsWithFrameAllowance(w, h, primary)) {
            return centredOn(primary, w, h, false);
        }
        return maximizedOn(primary);
    }

    /** Whether a new window fits a screen: no border tolerance, its frame allowance stands for the whole frame. */
    private static boolean fitsWithFrameAllowance(double w, double h, Rectangle2D screen) {
        return w <= screen.getWidth() && h <= screen.getHeight();
    }

    /** A window of the given size in the middle of a screen, on whole pixels. */
    private static WindowState centredOn(Rectangle2D screen, double w, double h, boolean maximized) {
        return new WindowState(screen.getMinX() + Math.floor((screen.getWidth() - w) / 2),
                screen.getMinY() + Math.floor((screen.getHeight() - h) / 2), w, h, maximized);
    }

    /** A window maximized on a screen, its normal bounds a share of the screen in its middle, in whole pixels. */
    private static WindowState maximizedOn(Rectangle2D screen) {
        return centredOn(screen, Math.round(screen.getWidth() * RESTORED_SHARE),
                Math.round(screen.getHeight() * RESTORED_SHARE), true);
    }

    /**
     * Creates a WindowState from the current state of a Stage: the bounds JavaFX reports, which are those of the
     * maximized window while the stage is maximized; a {@link WindowStateTracker} gives the normal bounds then. The
     * state of a minimized stage may lie off every screen; {@link #applyTo(Stage)} places such a window on the primary
     * screen.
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
     * Applies this window state to a Stage, as far as it fits the screens there are now: the window lies wholly on a
     * screen, by the rules of this {@linkplain WindowState class}, and a maximized one has the normal bounds those
     * rules give. {@link #fittedToScreens()} gives the state it applies. A stage that is showing maximized is
     * un-maximized before it takes the bounds, and maximized again where the state says so.
     *
     * <p>On Windows <em>Restore</em> returns to these normal bounds. On Linux the window manager decides where a stage
     * maximized before its first show restores to (xfwm4 places it at the screen's corner, openbox gives it the
     * screen's size), and the {@link WindowStateTracker} then keeps those bounds.
     *
     * @param stage the stage to apply the state to
     */
    public void applyTo(Stage stage) {
        WindowState placed = fittedToScreens();
        stage.setMaximized(false);
        stage.setX(placed.x);
        stage.setY(placed.y);
        stage.setWidth(placed.width);
        stage.setHeight(placed.height);
        stage.setMaximized(placed.maximized);
    }

    /**
     * This state as it fits the screens there are now, by the rules of this {@linkplain WindowState class}: the state
     * {@link #applyTo(Stage)} applies, with the normal bounds of a window it maximizes, for the
     * {@link WindowStateTracker} that follows the stage from there. A state that fits already stays as it is.
     *
     * @return the state to restore
     * @since 1.1.0-RC3
     */
    public WindowState fittedToScreens() {
        List<Rectangle2D> screens = new ArrayList<>();
        for (Screen screen : Screen.getScreens()) {
            screens.add(screen.getVisualBounds());
        }
        return placedOn(Screen.getPrimary().getVisualBounds(), screens);
    }

    /**
     * This state as it fits the given screens, by the rules of this {@linkplain WindowState class}.
     *
     * @param primary the visual bounds of the primary screen
     * @param screens the visual bounds of every screen, the primary among them
     * @return the state to restore
     */
    WindowState placedOn(Rectangle2D primary, List<Rectangle2D> screens) {
        boolean usableSize = isUsableSize(width) && isUsableSize(height);
        double w = usableSize ? width : DEFAULT.width;
        double h = usableSize ? height : DEFAULT.height;
        Rectangle2D screen = Double.isFinite(x) && Double.isFinite(y) ? holdingMostOf(x, y, w, h, screens) : null;
        if (screen == null) {
            return fitsInSize(w, h, primary) ? centredOn(primary, w, h, maximized) : maximizedOn(primary);
        }
        if (!fitsInSize(w, h, screen)) {
            return maximizedOn(screen);
        }
        return new WindowState(within(x, w, screen.getMinX(), screen.getMaxX()),
                within(y, h, screen.getMinY(), screen.getMaxY()), w, h, maximized);
    }

    private static boolean isUsableSize(double size) {
        return Double.isFinite(size) && size >= MIN_SIZE;
    }

    /** Whether a kept window of the given size fits a screen, the frame's invisible border allowed on each side. */
    private static boolean fitsInSize(double w, double h, Rectangle2D screen) {
        return w <= screen.getWidth() + 2 * BORDER && h <= screen.getHeight() + 2 * BORDER;
    }

    /** The screen that holds the largest part of a window, or {@code null} for a window on no screen. */
    private static Rectangle2D holdingMostOf(double x, double y, double w, double h, List<Rectangle2D> screens) {
        Rectangle2D holding = null;
        double most = 0;
        for (Rectangle2D screen : screens) {
            double across = Math.min(x + w, screen.getMaxX()) - Math.max(x, screen.getMinX());
            double down = Math.min(y + h, screen.getMaxY()) - Math.max(y, screen.getMinY());
            if (across > 0 && down > 0 && across * down > most) {
                most = across * down;
                holding = screen;
            }
        }
        return holding;
    }

    /**
     * Where a window's edge goes on one axis of its screen: where it is if the window lies between {@code min} and
     * {@code max}, the frame's invisible border allowed on each side, else just far enough in to lie between them, or
     * in their middle if it is longer than the room between them.
     */
    private static double within(double start, double size, double min, double max) {
        if (start >= min - BORDER && start + size <= max + BORDER) {
            return start;
        }
        if (size > max - min) {
            return min + Math.floor((max - min - size) / 2);
        }
        return Math.max(min, Math.min(start, max - size));
    }
}
