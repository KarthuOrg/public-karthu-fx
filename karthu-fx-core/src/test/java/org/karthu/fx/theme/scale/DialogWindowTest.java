package org.karthu.fx.theme.scale;

import javafx.scene.Scene;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.stage.Modality;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.ShownWindow;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The window of a dialog before it shows: what it takes from its owner, and its size with the window manager's frame,
 * which the display the tests run on may not have. No window of these tests is shown.
 */
class DialogWindowTest {

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @Test
    @DisplayName("it belongs to its owner, holds it back as it is told and has its icons")
    void ofAnOwner() {
        ShownWindow.onFxThread(() -> {
            Stage owner = new Stage();
            owner.getIcons().add(new WritableImage(16, 16));
            Stage window = DialogWindow.create(owner, Modality.WINDOW_MODAL);
            assertSame(owner, window.getOwner());
            assertEquals(Modality.WINDOW_MODAL, window.getModality());
            assertEquals(StageStyle.DECORATED, window.getStyle());
            assertTrue(window.isResizable());
            assertEquals(owner.getIcons(), window.getIcons());
            return null;
        });
    }

    @Test
    @DisplayName("without an owner, or with one that has no icons, it goes without")
    void withoutAnOwner() {
        ShownWindow.onFxThread(() -> {
            Stage window = DialogWindow.create(null, Modality.APPLICATION_MODAL);
            assertNull(window.getOwner());
            assertEquals(List.of(), window.getIcons());

            Window popup = new Popup();
            assertSame(popup, DialogWindow.create(popup, Modality.APPLICATION_MODAL).getOwner());
            return null;
        });
    }

    @Test
    @DisplayName("a size left to the content is none yet, and one given later is that of the window")
    void sizeGivenLater() {
        ShownWindow.onFxThread(() -> {
            Stage window = DialogWindow.create(null, Modality.APPLICATION_MODAL);
            window.setScene(new Scene(new Pane()));
            DialogWindow sizes = DialogWindow.manage(window, 400, 240, 0, 0);
            assertTrue(Double.isNaN(window.getWidth()) && Double.isNaN(window.getHeight()));
            assertEquals(400, window.getMinWidth());
            assertEquals(240, window.getMinHeight());

            sizes.setPrefSize(640, 480);
            assertEquals(640, window.getWidth());
            assertEquals(480, window.getHeight());
            return null;
        });
    }

    @Test
    @DisplayName("a size at 100 % is scaled without the frame, which stays as it is")
    void frameStays() {
        assertEquals(270, DialogWindow.scaled(270, 34, 1, 1080));
        assertEquals(236 * 0.5 + 34, DialogWindow.scaled(270, 34, 0.5, 1080));
        assertEquals(236 * 2 + 34, DialogWindow.scaled(270, 34, 2, 1080));
        assertEquals(1080, DialogWindow.scaled(600, 34, 3, 1080), "at most the screen's");
        assertEquals(1080, DialogWindow.scaled(1200, 34, 1, 1080), "also at 100 %");
        assertEquals(0, DialogWindow.scaled(0, 34, 2, 1080), "no size stays none");
    }
}
