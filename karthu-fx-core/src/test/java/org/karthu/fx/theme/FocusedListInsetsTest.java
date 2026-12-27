package org.karthu.fx.theme;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The theme's lists, trees and tables paint their background inside their bounds, also while they have the focus.
 * The theme sets one background layer, so modena's insets for its focus ring (-1.4 around the control) would let the
 * field colour show as a ring outside the border and cover the border of what lies beside the control. A list that
 * draws its own layers keeps them.
 */
class FocusedListInsetsTest {

    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        // The first control created off the toolkit's thread has the toolkit set its default stylesheet on its own
        // thread: wait for it, so the theme's CSS is not applied before it.
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @Test
    @DisplayName("a list, a tree, a table and a tree table keep their background inside their bounds, at rest and"
            + " focused")
    void plainControls() {
        for (Control control : List.of(new ListView<String>(), new TreeView<String>(), new TableView<String>(),
                new TreeTableView<String>())) {
            String name = control.getClass().getSimpleName();
            VBox root = new VBox(control);
            Scene scene = new Scene(root, 300, 200);
            ThemeManager.apply(scene);

            assertInsets(control, root, name + " at rest", Insets.EMPTY);
            control.pseudoClassStateChanged(FOCUSED, true);
            assertInsets(control, root, name + " focused", Insets.EMPTY);
        }
    }

    @Test
    @DisplayName("the list of a combo box's popup and a twin column selector's list keep their own frame of two layers,"
            + " also focused")
    void listsWithTheirOwnLayers() {
        assertOwnLayersKept("combo-box-popup", null);
        assertOwnLayersKept("twin-column", "twin-list");
    }

    private static void assertOwnLayersKept(String parentClass, String listClass) {
        ListView<String> list = new ListView<>();
        if (listClass != null) {
            list.getStyleClass().add(listClass);
        }
        Pane parent = new StackPane(list);
        parent.getStyleClass().add(parentClass);
        VBox root = new VBox(parent);
        Scene scene = new Scene(root, 300, 200);
        ThemeManager.apply(scene);
        String name = "the list in ." + parentClass;

        assertInsets(list, root, name + " at rest", Insets.EMPTY, new Insets(1));
        list.pseudoClassStateChanged(FOCUSED, true);
        assertInsets(list, root, name + " focused", Insets.EMPTY, new Insets(1));
    }

    private static void assertInsets(Control control, VBox root, String state, Insets... expected) {
        root.applyCss();
        root.layout();
        assertNotNull(control.getBackground(), state + ": a background");
        List<BackgroundFill> fills = control.getBackground().getFills();
        assertFalse(fills.isEmpty(), state + ": a background fill");
        assertEquals(List.of(expected), fills.stream().map(BackgroundFill::getInsets).toList(),
                state + ": the fills' insets");
    }
}
