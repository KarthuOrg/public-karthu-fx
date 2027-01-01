package org.karthu.fx.theme.scale;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * The window of a dialog of the library at the scale of its scene: the sizes the dialog gives it, which are written
 * at 100 %, and its place in the middle of its owner.
 *
 * <p>At another scale the window is no larger than its screen and opens with its title bar on it: a dialog of a fixed
 * size would otherwise open with its buttons and its frame out of reach. At 1.0 the sizes and the place are the
 * dialog's own.
 */
public final class DialogWindow {

    /** The scale without a region: 100 %. */
    private static final double NORMAL = 1.0;

    private final Stage stage;
    private final double minWidth;
    private final double minHeight;
    private final double prefWidth;
    private final double prefHeight;
    /** The scale the window has its sizes for. */
    private double scale;

    private DialogWindow(Stage stage, double minWidth, double minHeight, double prefWidth, double prefHeight) {
        this.stage = stage;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        this.prefWidth = prefWidth;
        this.prefHeight = prefHeight;
    }

    /**
     * Gives a dialog's window its sizes, at the scale its scene has each time the window opens. The window keeps the
     * size the user gave it when it opens again at the same scale.
     *
     * @param stage      the window, its owner and its themed scene set
     * @param minWidth   the least width at 100 %
     * @param minHeight  the least height at 100 %
     * @param prefWidth  the width at 100 %, 0 or less for the content's
     * @param prefHeight the height at 100 %, 0 or less for the content's
     */
    public static void size(Stage stage, double minWidth, double minHeight, double prefWidth, double prefHeight) {
        DialogWindow window = new DialogWindow(stage, minWidth, minHeight, prefWidth, prefHeight);
        window.size();
        stage.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> {
            if (SceneScale.of(stage.getScene()) != window.scale) {
                window.size();
            }
        });
    }

    private void size() {
        scale = SceneScale.of(stage.getScene());
        Rectangle2D screen = screen(stage.getOwner());
        stage.setMinWidth(scaled(minWidth, screen.getWidth()));
        stage.setMinHeight(scaled(minHeight, screen.getHeight()));
        if (prefWidth > 0) {
            stage.setWidth(scaled(prefWidth, screen.getWidth()));
        }
        if (prefHeight > 0) {
            stage.setHeight(scaled(prefHeight, screen.getHeight()));
        }
    }

    private double scaled(double size, double screen) {
        return scale == NORMAL ? size : Math.min(size * scale, screen);
    }

    /**
     * Puts a dialog's window into the middle of another window, once it shows and knows its size.
     *
     * @param stage the window
     * @param owner the window it belongs to
     */
    public static void centre(Stage stage, Window owner) {
        double x = owner.getX() + (owner.getWidth() - stage.getWidth()) / 2;
        double y = owner.getY() + (owner.getHeight() - stage.getHeight()) / 2;
        if (SceneScale.of(stage.getScene()) != NORMAL) {
            // The platform widens the window to its least size only after it shows.
            double width = Math.max(stage.getWidth(), stage.getMinWidth());
            double height = Math.max(stage.getHeight(), stage.getMinHeight());
            Rectangle2D screen = screen(owner);
            x = onScreen(x, width, screen.getMinX(), screen.getMaxX());
            y = onScreen(y, height, screen.getMinY(), screen.getMaxY());
        }
        stage.setX(x);
        stage.setY(y);
    }

    /** A window's place along one axis, moved onto the screen, to its start where the window is larger. */
    private static double onScreen(double place, double size, double from, double to) {
        return Math.clamp(place, from, Math.max(from, to - size));
    }

    /** The usable area of the screen a window lies on, of the primary screen for none. */
    private static Rectangle2D screen(Window window) {
        List<Screen> screens = window == null || Double.isNaN(window.getX()) ? List.of()
                : Screen.getScreensForRectangle(window.getX(), window.getY(), window.getWidth(), window.getHeight());
        return (screens.isEmpty() ? Screen.getPrimary() : screens.getFirst()).getVisualBounds();
    }
}
