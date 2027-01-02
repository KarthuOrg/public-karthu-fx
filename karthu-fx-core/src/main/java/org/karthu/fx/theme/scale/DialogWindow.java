package org.karthu.fx.theme.scale;

import javafx.geometry.Dimension2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

/**
 * The window of a dialog of the library: what it takes from its owner, and each time it opens its size, which the
 * dialog gives at 100 % or leaves to its content, and its place in the middle of its owner.
 *
 * <p><b>On the screen.</b> The window is never larger than the area for windows of the screen that shows the most of
 * its owner, and lies wholly on it, at every scale: a text too wide for the screen wraps, and the buttons can be
 * reached.
 *
 * <p><b>The window manager's frame does not scale.</b> A size the dialog gives is that of the window with its frame, so
 * at another scale the content is as large as at 100 % times the scale, and the frame is added to that. How wide the
 * frame is shows once the window does; until then it is taken to be the owner's.
 */
public final class DialogWindow {

    private final Stage stage;
    private final double minWidth;
    private final double minHeight;
    private double prefWidth;
    private double prefHeight;
    /** The width and the height the window's frame adds to its scene. */
    private Dimension2D frame;
    /** The scale the window has its sizes for. */
    private double scale;
    /** The size the window got from the dialog before it opened, no number for one left to the content. */
    private double builtWidth;
    private double builtHeight;
    private boolean opened;
    /** Whether the window takes its sizes anew as it opens, and does not keep those it has. */
    private boolean sizing;

    private DialogWindow(Stage stage, double minWidth, double minHeight, double prefWidth, double prefHeight) {
        this.stage = stage;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        frame = frameOf(stage.getOwner());
        scale = SceneScale.of(stage.getScene());
        limit();
        setPrefSize(prefWidth, prefHeight);
    }

    /**
     * Makes the window of a dialog, which is not shown: with the platform's title bar, resizable, and with the icons of
     * the window it belongs to. The dialog gives it the scene and the title, and then its sizes
     * ({@link #manage(Stage, double, double, double, double)}).
     *
     * @param owner    the window the dialog belongs to, null for none
     * @param modality which windows wait until the dialog is closed
     * @return the window, without a scene
     */
    public static Stage create(Window owner, Modality modality) {
        Stage stage = new Stage(StageStyle.DECORATED);
        stage.initModality(modality);
        stage.setResizable(true);
        if (owner != null) {
            stage.initOwner(owner);
            if (owner instanceof Stage ownerStage) {
                stage.getIcons().addAll(ownerStage.getIcons());
            }
        }
        return stage;
    }

    /**
     * Gives the window another size to open with than the one it was managed with.
     *
     * @param prefWidth  the width at 100 %, 0 or less for the content's
     * @param prefHeight the height at 100 %, 0 or less for the content's
     */
    public void setPrefSize(double prefWidth, double prefHeight) {
        this.prefWidth = prefWidth;
        this.prefHeight = prefHeight;
        if (prefWidth > 0) {
            stage.setWidth(scaled(prefWidth, frame.getWidth(), scale, screen().getWidth()));
        }
        if (prefHeight > 0) {
            stage.setHeight(scaled(prefHeight, frame.getHeight(), scale, screen().getHeight()));
        }
        builtWidth = stage.getWidth();
        builtHeight = stage.getHeight();
    }

    /**
     * Gives a dialog's window its sizes and its place from now on, as it opens. A window with a width and a height of
     * its own keeps the size the user gave it when it opens again at the same scale, and one the application sized
     * before it opened first keeps that; a size left to the content is the content's each time.
     *
     * @param stage      the window, its owner and its themed scene set
     * @param minWidth   the least width at 100 %, 0 for none
     * @param minHeight  the least height at 100 %, 0 for none
     * @param prefWidth  the width at 100 %, 0 or less for the content's
     * @param prefHeight the height at 100 %, 0 or less for the content's
     * @return the window's sizes, for a dialog that gets another size before it opens
     */
    public static DialogWindow manage(Stage stage, double minWidth, double minHeight, double prefWidth,
                                      double prefHeight) {
        DialogWindow window = new DialogWindow(stage, minWidth, minHeight, prefWidth, prefHeight);
        stage.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> window.showing());
        stage.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> window.shown());
        return window;
    }

    private void showing() {
        double now = SceneScale.of(stage.getScene());
        // Opened first, the window has the size it was built with, or one the application gave it since.
        sizing = opened ? now != scale || prefWidth <= 0 || prefHeight <= 0
                : Double.compare(stage.getWidth(), builtWidth) == 0
                        && Double.compare(stage.getHeight(), builtHeight) == 0;
        if (opened && sizing) {
            // A window manager maximizes a window as large as the screen, which the window would open as again.
            stage.setMaximized(false);
        }
        opened = true;
        scale = now;
        size();
    }

    private void shown() {
        frame = frameOf(stage);
        size();
        Rectangle2D screen = screen();
        Window owner = stage.getOwner();
        double x = owner == null ? stage.getX() : owner.getX() + (owner.getWidth() - stage.getWidth()) / 2;
        double y = owner == null ? stage.getY() : owner.getY() + (owner.getHeight() - stage.getHeight()) / 2;
        stage.setX(onScreen(x, stage.getWidth(), screen.getMinX(), screen.getMaxX()));
        stage.setY(onScreen(y, stage.getHeight(), screen.getMinY(), screen.getMaxY()));
    }

    private void limit() {
        stage.setMinWidth(scaled(minWidth, frame.getWidth(), scale, screen().getWidth()));
        stage.setMinHeight(scaled(minHeight, frame.getHeight(), scale, screen().getHeight()));
    }

    private void size() {
        limit();
        Rectangle2D screen = screen();
        if (!sizing) {
            // Its own size, unless it was made larger on another screen, or by the application.
            if (stage.getWidth() > screen.getWidth() && !stage.isMaximized()) {
                stage.setWidth(screen.getWidth());
            }
            if (stage.getHeight() > screen.getHeight() && !stage.isMaximized()) {
                stage.setHeight(screen.getHeight());
            }
            return;
        }
        Parent root = stage.getScene().getRoot();
        root.applyCss();
        double width = prefWidth > 0 ? scaled(prefWidth, frame.getWidth(), scale, screen.getWidth())
                : Math.min(root.prefWidth(-1) + frame.getWidth(), screen.getWidth());
        width = Math.max(width, stage.getMinWidth());
        double height = prefHeight > 0 ? scaled(prefHeight, frame.getHeight(), scale, screen.getHeight())
                : Math.min(root.prefHeight(width - frame.getWidth()) + frame.getHeight(), screen.getHeight());
        stage.setWidth(width);
        stage.setHeight(Math.max(height, stage.getMinHeight()));
    }

    /**
     * A size of the window at a scale.
     *
     * @param size   the size at 100 %, with the frame; 0 or less for none
     * @param frame  what the frame takes of it
     * @param scale  the scale
     * @param screen the most the screen has
     * @return the size with the frame, 0 for none
     */
    static double scaled(double size, double frame, double scale, double screen) {
        return size <= 0 ? 0 : Math.min((size - frame) * scale + frame, screen);
    }

    /** What a window's frame adds to its scene, nothing for no window and for one that does not show. */
    private static Dimension2D frameOf(Window window) {
        if (window == null || !window.isShowing()) {
            return new Dimension2D(0, 0);
        }
        Scene scene = window.getScene();
        return new Dimension2D(window.getWidth() - scene.getWidth(), window.getHeight() - scene.getHeight());
    }

    /** A window's place along one axis, moved onto the screen. */
    private static double onScreen(double place, double size, double from, double to) {
        return Math.clamp(place, from, Math.max(from, to - size));
    }

    /** The area for windows of the screen the dialog belongs to. */
    private Rectangle2D screen() {
        return Screens.areaOf(stage.getOwner() == null ? stage : stage.getOwner());
    }
}
