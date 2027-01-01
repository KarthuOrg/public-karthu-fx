package org.karthu.fx.markdown;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.ScrollEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.theme.InterfaceScale;
import org.karthu.fx.theme.Pointer;
import org.karthu.fx.theme.ShownWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.karthu.fx.markdown.TestImages.png;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * The picture of the image window under the display's pointer, in a shown window at a scale of the interface: what the
 * user grips of it stays under the pointer.
 */
class ImageViewerDragTest {

    private ShownWindow window;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @AfterEach
    void closeWindow() {
        window.close();
        onFxThread(() -> {
            InterfaceScale.reset();
            return null;
        });
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("the picture follows the pointer at 100 % and zoomed in further by the wheel")
    void pictureFollows(double scale) {
        ImageWindowContent content = onFxThread(() -> {
            InterfaceScale.setScale(scale);
            MarkdownView view = new MarkdownView();
            return new ImageWindowContent(view, MarkdownTestSupport.notes(view), new ImmediateWork(), () -> {
            });
        });
        window = new ShownWindow(() -> content, 300, 200, 800, 600);
        onFxThread(() -> {
            content.show(ImageWindowRequest.of("Big", "big.png", png(3200, 2800, 0xFFCC3333)), () -> {
            });
            return null;
        });
        letLayOut();
        ImageViewer viewer = (ImageViewer) content.lookup(".markdown-image-viewer");

        onFxThread(() -> {
            ((Button) content.lookup(".markdown-image-actual-size")).fire();
            return null;
        });
        letLayOut();
        assertFollows(viewer);

        onFxThread(() -> {
            zoomIn(viewer, 5);
            return null;
        });
        letLayOut();
        assertFollows(viewer);
    }

    /** Turns the wheel over the middle with the shortcut key down, which zooms in by a quarter per notch. */
    private static void zoomIn(ImageViewer viewer, int notches) {
        Point2D scene = viewer.localToScene(viewer.getWidth() / 2, viewer.getHeight() / 2);
        Point2D screen = viewer.localToScreen(viewer.getWidth() / 2, viewer.getHeight() / 2);
        for (int notch = 0; notch < notches; notch++) {
            Event.fireEvent(viewer, new ScrollEvent(ScrollEvent.SCROLL, scene.getX(), scene.getY(),
                    screen.getX(), screen.getY(), false, !MarkdownTestSupport.MAC, false, MarkdownTestSupport.MAC,
                    false, false, 0, 40, 0, 40, 40, 40,
                    ScrollEvent.HorizontalTextScrollUnits.NONE, 0, ScrollEvent.VerticalTextScrollUnits.LINES, 3, 0,
                    null));
        }
    }

    /** Drags the picture and checks that it moves on the screen as far as the pointer, but for a pixel's rounding. */
    private void assertFollows(ImageViewer viewer) {
        Node picture = viewer.lookup(".image-view");
        Pointer pointer = new Pointer(window);
        Bounds before = onFxThread(() -> onScreen(picture));
        Point2D from = pointer.press(viewer);
        pointer.moveTo(from.add(40, -30));
        pointer.moveTo(from.add(90, -60));
        Bounds after = onFxThread(() -> onScreen(picture));
        pointer.release();

        assertEquals(90, after.getMinX() - before.getMinX(), 2);
        assertEquals(-60, after.getMinY() - before.getMinY(), 2);
    }
}
