package org.karthu.fx.theme;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A themed window on the tests' display, for a test of what only a shown window has: popups, dialogs and places on the
 * screen. The test runs its steps on the JavaFX Application Thread and lets JavaFX lay out between them.
 */
public final class ShownWindow implements AutoCloseable {

    private final Stage stage;

    /**
     * Shows a themed window.
     *
     * @param root   the root, made on the JavaFX Application Thread
     * @param x      the window's place from the screen's left edge
     * @param y      the window's place from the screen's top edge
     * @param width  the scene's width
     * @param height the scene's height
     */
    public ShownWindow(Callable<Parent> root, double x, double y, double width, double height) {
        stage = onFxThread(() -> {
            Scene scene = new Scene(root.call(), width, height);
            ThemeManager.apply(scene);
            Stage shown = new Stage();
            shown.setScene(scene);
            shown.setX(x);
            shown.setY(y);
            shown.show();
            return shown;
        });
        letLayOut();
    }

    /**
     * The window.
     *
     * @return the stage
     */
    public Stage stage() {
        return stage;
    }

    /** Starts the toolkit, once for all test classes. */
    public static void startToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        onFxThread(() -> {
            Platform.setImplicitExit(false);
            return null;
        });
    }

    /**
     * Runs a step on the JavaFX Application Thread and waits for it, at most 10 s.
     *
     * @param step the step
     * @param <T>  the type of its result
     * @return its result
     */
    public static <T> T onFxThread(Callable<T> step) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(step.call());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        try {
            return result.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException failure) {
            throw new AssertionError(failure.getCause());
        } catch (InterruptedException | TimeoutException failure) {
            throw new AssertionError(failure);
        }
    }

    /** Waits for three pulses, in which JavaFX lays out what changed and the display answers a window's size. */
    public static void letLayOut() {
        CountDownLatch pulses = new CountDownLatch(3);
        AnimationTimer timer = onFxThread(() -> {
            AnimationTimer counting = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    pulses.countDown();
                }
            };
            counting.start();
            return counting;
        });
        try {
            if (!pulses.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("no pulse came");
            }
        } catch (InterruptedException interrupted) {
            throw new AssertionError(interrupted);
        } finally {
            onFxThread(() -> {
                timer.stop();
                return null;
            });
        }
    }

    /**
     * Where a node shows on the screen, by its layout.
     *
     * @param node the node, in a shown window
     * @return its bounds on the screen
     */
    public static Bounds onScreen(Node node) {
        return node.localToScreen(node.getLayoutBounds());
    }

    @Override
    public void close() {
        onFxThread(() -> {
            stage.close();
            return null;
        });
    }
}
