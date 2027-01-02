package org.karthu.fx.window;

import javafx.geometry.Rectangle2D;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * Makes the window of a dialog: with the platform's title bar, resizable, with the icons of the window it belongs to,
 * and over the middle of that one as it opens, whole on the screen. The dialog gives it the scene and the title.
 */
public final class DialogWindow {

    private DialogWindow() {
    }

    /**
     * Makes a window, which is not shown.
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
        // Its size is known once it shows. Beside the handler an application may set, not in its place.
        stage.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> place(stage, owner == null ? stage : owner));
        return stage;
    }

    /** Puts a window over the middle of another one, or leaves it where JavaFX put it, over its own. */
    private static void place(Stage stage, Window over) {
        double middleX = over.getX() + over.getWidth() / 2;
        double middleY = over.getY() + over.getHeight() / 2;
        Rectangle2D centred = new Rectangle2D(middleX - stage.getWidth() / 2, middleY - stage.getHeight() / 2,
                stage.getWidth(), stage.getHeight());
        List<Screen> screens = Screen.getScreensForRectangle(middleX, middleY, 1, 1);
        Screen screen = screens.isEmpty() ? Screen.getPrimary() : screens.getFirst();
        Rectangle2D place = onScreen(centred, screen.getVisualBounds());
        stage.setX(place.getMinX());
        stage.setY(place.getMinY());
        if (place.getWidth() < stage.getWidth()) {
            stage.setWidth(place.getWidth());
        }
        if (place.getHeight() < stage.getHeight()) {
            stage.setHeight(place.getHeight());
        }
    }

    /**
     * Keeps a window where the reader reaches its title bar at the top and its buttons at the bottom.
     *
     * @param wanted where the window would stand
     * @param screen what the screen has room for
     * @return the same size at the nearest place on the screen, and no larger than it
     */
    static Rectangle2D onScreen(Rectangle2D wanted, Rectangle2D screen) {
        double width = Math.min(wanted.getWidth(), screen.getWidth());
        double height = Math.min(wanted.getHeight(), screen.getHeight());
        return new Rectangle2D(between(wanted.getMinX(), screen.getMinX(), screen.getMaxX() - width),
                between(wanted.getMinY(), screen.getMinY(), screen.getMaxY() - height), width, height);
    }

    private static double between(double wanted, double first, double last) {
        // Rounding can put the last place of a window as large as the screen a hair before the first.
        return Math.max(first, Math.min(wanted, last));
    }
}
