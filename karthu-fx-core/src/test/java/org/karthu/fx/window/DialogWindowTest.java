package org.karthu.fx.window;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.stage.Modality;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The window of a dialog: what it takes from its owner, and where it stands as it opens. The windows are made on the
 * JavaFX Application Thread and never shown; the event of their showing is fired at them.
 */
class DialogWindowTest {

    private static final Rectangle2D SCREEN = new Rectangle2D(0, 0, 1920, 1040);

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @Test
    @DisplayName("it belongs to its owner, holds it back as it is told and has its icons")
    void ofAnOwner() throws InterruptedException {
        onFxThread(() -> {
            Stage owner = new Stage();
            owner.getIcons().add(new WritableImage(16, 16));
            Stage window = DialogWindow.create(owner, Modality.WINDOW_MODAL);
            assertSame(owner, window.getOwner());
            assertEquals(Modality.WINDOW_MODAL, window.getModality());
            assertEquals(StageStyle.DECORATED, window.getStyle());
            assertTrue(window.isResizable());
            assertEquals(owner.getIcons(), window.getIcons());
        });
    }

    @Test
    @DisplayName("without an owner, or with one that has no icons, it goes without")
    void withoutAnOwner() throws InterruptedException {
        onFxThread(() -> {
            Stage window = DialogWindow.create(null, Modality.APPLICATION_MODAL);
            assertNull(window.getOwner());
            assertEquals(List.of(), window.getIcons());

            Window popup = new Popup();
            assertSame(popup, DialogWindow.create(popup, Modality.APPLICATION_MODAL).getOwner());
        });
    }

    @Test
    @DisplayName("it opens over the middle of its owner, also when the application hears of the opening too")
    void opensCentred() throws InterruptedException {
        onFxThread(() -> {
            Stage owner = new Stage();
            owner.setX(100);
            owner.setY(50);
            owner.setWidth(800);
            owner.setHeight(600);
            Stage window = DialogWindow.create(owner, Modality.APPLICATION_MODAL);
            window.setWidth(400);
            window.setHeight(300);
            window.setOnShown(event -> { });
            window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_SHOWN));
            assertEquals(300, window.getX());
            assertEquals(200, window.getY());
            assertEquals(400, window.getWidth());
            assertEquals(300, window.getHeight());
        });
    }

    @Test
    @DisplayName("one that needs more room than the screen has is as high as the screen, with an owner or without")
    void noLargerThanTheScreen() throws InterruptedException {
        onFxThread(() -> {
            Rectangle2D screen = Screen.getPrimary().getVisualBounds();
            Stage owner = new Stage();
            owner.setX(screen.getMinX() + 10);
            owner.setY(screen.getMinY() + 10);
            owner.setWidth(600);
            owner.setHeight(400);
            for (Stage window : List.of(DialogWindow.create(owner, Modality.NONE),
                    DialogWindow.create(null, Modality.NONE))) {
                window.setX(screen.getMinX() + 200);
                window.setY(screen.getMinY() + 100);
                window.setWidth(300);
                window.setHeight(screen.getHeight() * 2);
                window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_SHOWN));
                assertEquals(screen.getMinY(), window.getY());
                assertEquals(screen.getHeight(), window.getHeight());
                assertEquals(300, window.getWidth());
                assertEquals(screen.getMinX() + (window.getOwner() == null ? 200 : 160), window.getX());
            }
        });
    }

    @Test
    @DisplayName("near an edge of the screen it stays whole on it, and it is never larger than the screen")
    void staysOnTheScreen() {
        assertEquals(new Rectangle2D(300, 200, 400, 300),
                DialogWindow.onScreen(new Rectangle2D(300, 200, 400, 300), SCREEN));
        assertEquals(new Rectangle2D(0, 0, 400, 300),
                DialogWindow.onScreen(new Rectangle2D(-150, -100, 400, 300), SCREEN),
                "its title bar could not be reached");
        assertEquals(new Rectangle2D(1520, 740, 400, 300),
                DialogWindow.onScreen(new Rectangle2D(1800, 1000, 400, 300), SCREEN));
        assertEquals(new Rectangle2D(300, 0, 400, 1040),
                DialogWindow.onScreen(new Rectangle2D(300, -200, 400, 1400), SCREEN),
                "its buttons could not be reached");

        Rectangle2D second = new Rectangle2D(-1280, 100, 1280, 1000);
        assertEquals(new Rectangle2D(-1280, 100, 1280, 300),
                DialogWindow.onScreen(new Rectangle2D(-1400, 50, 1500, 300), second));
    }

    // --- Support -------------------------------------------------------------------------------------

    private static void onFxThread(Runnable action) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable thrown) {
                failure.set(thrown);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run the action");
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
