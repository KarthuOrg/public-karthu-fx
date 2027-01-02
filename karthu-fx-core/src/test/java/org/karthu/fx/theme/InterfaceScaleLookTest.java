package org.karthu.fx.theme;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Border;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.stage.PopupWindow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;

/**
 * What the stylesheets make of a window and its popups is the same at every scale of the interface: the colours, the
 * fonts and the insets a node has in its own pixels.
 */
class InterfaceScaleLookTest {

    private ShownWindow window;
    private StackPane root;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @BeforeEach
    void showWindow() {
        window = new ShownWindow(() -> root = new StackPane(new Button("A button")), 300, 200, 1000, 700);
    }

    @AfterEach
    void closeWindow() {
        run(() -> {
            InterfaceScale.reset();
            ThemeManager.setAppearance(Appearance.DARK);
        });
        window.close();
    }

    @Test
    @DisplayName("a context menu and a tooltip shown on a window, no node, in the dark and the light scheme")
    void popupsOfAWindow() {
        for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
            run(() -> ThemeManager.setAppearance(appearance));
            assertSameAtEveryScale(InterfaceScaleLookTest::menu, appearance + " menu");
            assertSameAtEveryScale(() -> new Tooltip("What it does"), appearance + " tooltip");
        }
    }

    @Test
    @DisplayName("a popup shown on a window also with the rules of a stylesheet of the application's root")
    void popupsWithTheRootsStylesheet() {
        run(() -> root.getStylesheets().add(stylesheet(".context-menu { -fx-background-color: #123456; }"
                + ".root .menu-item > .label { -fx-text-fill: #abcdef; }")));

        List<String> look = assertSameAtEveryScale(InterfaceScaleLookTest::menu, "menu");

        assertTrue(look.toString().contains("0x123456ff"), look.toString());
    }

    @Test
    @DisplayName("an application's rule on the root counts once: its padding, border and relative font size")
    void ruleOnTheRoot() {
        run(() -> root.getScene().getStylesheets().add(stylesheet(
                ".root { -fx-padding: 12; -fx-border-color: red; -fx-border-width: 3; -fx-font-size: 1.5em; }")));
        letLayOut();
        List<String> normal = onFxThread(() -> look(root));

        for (double scale : new double[]{0.5, 1.25, 2, 1}) {
            scaleTo(scale);
            assertEquals(normal, onFxThread(() -> look(root)), "at " + scale);
            Region region = (Region) onFxThread(() -> window.stage().getScene().getRoot());
            if (scale != 1) {
                assertEquals(Border.EMPTY.getInsets(), onFxThread(region::getInsets), "the region's own, at " + scale);
            }
        }
    }

    /** Opens a popup on the window at 1.0 and other scales and compares the look of all it holds. */
    private List<String> assertSameAtEveryScale(Supplier<PopupWindow> popup, String what) {
        scaleTo(1);
        List<String> normal = lookOpened(popup);
        for (double scale : new double[]{0.5, 1.25, 2}) {
            scaleTo(scale);
            assertEquals(normal, lookOpened(popup), what + " at " + scale);
        }
        return normal;
    }

    private List<String> lookOpened(Supplier<PopupWindow> made) {
        PopupWindow popup = onFxThread(made::get);
        run(() -> popup.show(window.stage(), 500, 400));
        letLayOut();
        List<String> look = onFxThread(() -> look(
                popup.getScene().getRoot().getChildrenUnmodifiable().getFirst()));
        run(popup::hide);
        return look;
    }

    private static ContextMenu menu() {
        return new ContextMenu(new MenuItem("Copy"), new SeparatorMenuItem(), new MenuItem("Refresh"));
    }

    /** What the stylesheets set on a node and everything in it. */
    private static List<String> look(Node top) {
        List<String> look = new ArrayList<>();
        addLook(top, look);
        return look;
    }

    private static void addLook(Node node, List<String> look) {
        String line = node.getClass().getSimpleName() + node.getStyleClass();
        if (node instanceof Region region) {
            line += region.getPadding();
            line += region.getBackground() == null ? "" : region.getBackground().getFills().stream()
                    .map(fill -> " " + fill.getFill() + fill.getInsets() + fill.getRadii()).toList();
            line += region.getBorder() == null ? "" : region.getBorder().getStrokes().stream()
                    .map(stroke -> " " + stroke.getTopStroke() + stroke.getWidths()).toList();
        }
        if (node instanceof Text text) {
            line += text.getText() + text.getFill() + text.getFont();
        }
        look.add(line);
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> addLook(child, look));
        }
    }

    private static String stylesheet(String css) {
        return "data:text/css," + URLEncoder.encode(css, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static void scaleTo(double scale) {
        run(() -> InterfaceScale.setScale(scale));
        letLayOut();
    }

    private static void run(Runnable step) {
        onFxThread(() -> {
            step.run();
            return null;
        });
    }
}
