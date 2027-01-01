package org.karthu.fx.theme;

import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.robot.Robot;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * The display's own pointer over a {@link ShownWindow}: what it does reaches the scene as a user's mouse does, with the
 * node under it, its places in the scene and on the screen, and a drag that goes on to the node pressed. Every step
 * waits until the scene has the event and is laid out.
 */
public final class Pointer {

    private final Scene scene;
    private final Robot robot;

    /**
     * The pointer over a window.
     *
     * @param window the window
     */
    public Pointer(ShownWindow window) {
        this(window.stage().getScene());
        onFxThread(() -> {
            window.stage().toFront();
            return null;
        });
    }

    /**
     * The pointer over what a scene shows, also that of a popup.
     *
     * @param scene the scene, in a shown window
     */
    public Pointer(Scene scene) {
        this.scene = scene;
        robot = onFxThread(Robot::new);
    }

    /**
     * Presses the primary button on the middle of a node.
     *
     * @param node the node, in the window
     * @return the pointer's place on the screen
     */
    public Point2D press(Node node) {
        Point2D middle = onFxThread(() -> middleOf(node));
        // From beside it, so that the scene hears of a move also when the pointer stands there already.
        onFxThread(() -> {
            robot.mouseMove(middle.subtract(1, 1));
            return null;
        });
        moveTo(middle);
        step(event -> event.getEventType() == MouseEvent.MOUSE_PRESSED, () -> robot.mousePress(MouseButton.PRIMARY));
        return middle;
    }

    /**
     * Moves the pointer, with the button down as a drag.
     *
     * @param screen where to, on the screen, in whole pixels
     */
    public void moveTo(Point2D screen) {
        step(event -> event.getScreenX() == screen.getX() && event.getScreenY() == screen.getY(),
                () -> robot.mouseMove(screen));
    }

    /** Lets the primary button go. */
    public void release() {
        step(event -> event.getEventType() == MouseEvent.MOUSE_RELEASED,
                () -> robot.mouseRelease(MouseButton.PRIMARY));
    }

    /**
     * The middle of a node on the screen, in whole pixels.
     *
     * @param node the node, in a shown window
     * @return the place
     */
    public static Point2D middleOf(Node node) {
        Bounds shown = onScreen(node);
        return new Point2D(Math.floor(shown.getCenterX()), Math.floor(shown.getCenterY()));
    }

    /** Does something with the pointer and waits until the scene has an event of it. */
    private void step(Predicate<MouseEvent> awaited, Runnable action) {
        CountDownLatch arrived = new CountDownLatch(1);
        EventHandler<MouseEvent> listener = event -> {
            if (awaited.test(event)) {
                arrived.countDown();
            }
        };
        onFxThread(() -> {
            scene.addEventFilter(MouseEvent.ANY, listener);
            action.run();
            return null;
        });
        try {
            if (!arrived.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("the pointer's event did not reach the window");
            }
        } catch (InterruptedException interrupted) {
            throw new AssertionError(interrupted);
        } finally {
            onFxThread(() -> {
                scene.removeEventFilter(MouseEvent.ANY, listener);
                return null;
            });
        }
        letLayOut();
    }
}
