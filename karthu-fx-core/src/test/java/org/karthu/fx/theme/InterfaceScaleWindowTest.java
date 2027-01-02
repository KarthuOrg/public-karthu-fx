package org.karthu.fx.theme;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Tooltip;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * The scale of the interface on a display: the window keeps its size, and what opens over it, every kind of popup,
 * shows at the scale and beside what opened it, as at 100 %.
 */
class InterfaceScaleWindowTest {

    /** What a place or a size on the screen may be off by: whole pixels at both scales. */
    private static final double ROUNDING = 2;

    private final MenuItem entry = new MenuItem("An entry");
    private final Menu submenu = new Menu("More", null, new MenuItem("Inner entry"), new MenuItem("Another"));
    private final Menu file = new Menu("File", null, entry, submenu);
    private ComboBox<String> combo;
    private Button button;
    private ShownWindow window;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @BeforeEach
    void showWindow() {
        window = new ShownWindow(() -> {
            combo = new ComboBox<>();
            combo.getItems().addAll("First of the list", "Second", "Third");
            button = new Button("A button");
            return new VBox(10, new MenuBar(file), combo, button);
        }, 400, 200, 900, 500);
    }

    @AfterEach
    void closeWindow() {
        window.close();
        run(InterfaceScale::reset);
    }

    @Test
    @DisplayName("the window keeps its size at every step, and its content fills it")
    void windowKeepsItsSize() {
        double width = onFxThread(() -> window.stage().getWidth());
        double height = onFxThread(() -> window.stage().getHeight());

        for (double scale : InterfaceScale.getSteps()) {
            scaleTo(scale);

            assertEquals(width, onFxThread(() -> window.stage().getWidth()), "at " + scale);
            assertEquals(height, onFxThread(() -> window.stage().getHeight()), "at " + scale);
            Bounds content = onFxThread(() -> {
                Node root = InterfaceScale.getRoot(window.stage().getScene());
                return root.localToScene(root.getLayoutBounds());
            });
            assertEquals(900, content.getWidth(), 1e-6, "at " + scale);
            assertEquals(500, content.getHeight(), 1e-6, "at " + scale);
        }
    }

    @Test
    @DisplayName("what the application styles anew while a scale is on shows at the next pulse")
    void stylesAnew() {
        run(() -> window.stage().getScene().getStylesheets().add("data:text/css,.wide%7B-fx-min-width:300px%7D"));
        scaleTo(2);

        run(() -> button.getStyleClass().add("wide"));
        letLayOut();

        assertEquals(300, onFxThread(button::getWidth));
    }

    @Test
    @DisplayName("a menu of a menu bar and its submenu show at the scale, under the menu and beside its entry")
    void menuAndSubmenu() {
        assertScaled(() -> {
            file.show();
            return file.getItems().getFirst().getParentPopup();
        }, () -> menuBarButton());
        assertScaled(this::openSubmenu, () -> entry.getParentPopup().getSkin().getNode());
    }

    @Test
    @DisplayName("a context menu shows at the scale, at the point asked for and under a button")
    void contextMenu() {
        ContextMenu atAPoint = onFxThread(() -> new ContextMenu(new MenuItem("Copy"), new MenuItem("Paste as text")));
        assertScaled(() -> {
            atAPoint.show(button, onScreen(button).getCenterX(), onScreen(button).getCenterY());
            return atAPoint;
        }, () -> button);
        ContextMenu underIt = onFxThread(() -> new ContextMenu(new MenuItem("Copy"), new MenuItem("Paste as text")));
        assertScaled(() -> {
            underIt.show(button, Side.BOTTOM, 0, 0);
            return underIt;
        }, () -> button);
    }

    @Test
    @DisplayName("a combo box's list shows at the scale, under the combo box and as wide")
    void comboBoxList() {
        assertScaled(() -> {
            combo.show();
            return (PopupControl) ((ComboBoxListViewSkin<?>) combo.getSkin()).getPopupContent().getScene().getWindow();
        }, () -> combo);
    }

    @Test
    @DisplayName("a tooltip shows at the scale, at the point asked for")
    void tooltip() {
        Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does"));
        assertScaled(() -> {
            tooltip.show(button, onScreen(button).getMinX(), onScreen(button).getMaxY());
            return tooltip;
        }, () -> button);
    }

    @Test
    @DisplayName("the tooltip of a button under the pointer shows at the scale and never covers the pointer, which"
            + " would leave the button and close it, and closes when the scale changes")
    void hoveredTooltip() {
        Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does"));
        run(() -> {
            tooltip.setShowDelay(Duration.ONE);
            tooltip.setHideDelay(Duration.ONE);
            button.setTooltip(tooltip);
        });
        for (double scale : new double[]{1, 1.25, 2, 3, 0.5}) {
            scaleTo(scale);

            Point2D pointer = hover(tooltip);

            Bounds shown = onFxThread(() -> onScreen(tooltip.getSkin().getNode()));
            double away = Math.max(1, scale);
            assertEquals(10 * away, shown.getMinX() - pointer.getX(), ROUNDING, "at " + scale);
            assertEquals(7 * away, shown.getMinY() - pointer.getY(), ROUNDING, "at " + scale);
            assertFalse(onFxThread(() -> new BoundingBox(tooltip.getX(), tooltip.getY(), tooltip.getWidth(),
                    tooltip.getHeight()).contains(pointer)), "its window lies beside the pointer, at " + scale);

            leave();
        }

        scaleTo(2);
        hover(tooltip);
        scaleTo(1);
        assertFalse(onFxThread(tooltip::isShowing), "a change closes it");
        leave();
    }

    @Test
    @DisplayName("a popup of the application's shows its content at the scale, with the places it gave it, also what"
            + " it adds while the popup is open")
    void popupOfTheApplication() {
        run(() -> InterfaceScale.setScale(2));
        Popup popup = onFxThread(Popup::new);
        List<String> rootClasses = onFxThread(() -> List.copyOf(popup.getScene().getRoot().getStyleClass()));
        Label first = onFxThread(() -> new Label("first"));
        Label second = onFxThread(() -> new Label("second"));
        run(() -> {
            second.relocate(100, 40);
            popup.getContent().add(first);
            popup.show(window.stage(), 500, 300);
            popup.getContent().add(second);
        });
        letLayOut();

        assertEquals(List.of(first, second), onFxThread(() -> List.copyOf(popup.getContent())));
        assertEquals(rootClasses, onFxThread(() -> List.copyOf(popup.getScene().getRoot().getStyleClass())));
        Bounds firstShown = onFxThread(() -> onScreen(first));
        Bounds secondShown = onFxThread(() -> onScreen(second));
        assertEquals(500, firstShown.getMinX(), ROUNDING);
        assertEquals(700, secondShown.getMinX(), ROUNDING);
        assertEquals(380, secondShown.getMinY(), ROUNDING);
        assertEquals(onFxThread(second::getWidth) * 2, secondShown.getWidth(), ROUNDING);
        assertTrue(onFxThread(() -> popup.getX() + popup.getWidth()) >= secondShown.getMaxX() - ROUNDING);
        run(popup::hide);
    }

    @Test
    @DisplayName("what an application does to a popup's content, a translation, a rotation or a scale, means the same"
            + " as at 100 %, also while the popup is open")
    void movedContentOfAPopup() {
        List<Point2D> normal = placesOfMovedContent();
        for (double scale : new double[]{0.5, 2}) {
            scaleTo(scale);
            List<Point2D> scaled = placesOfMovedContent();
            for (int step = 0; step < normal.size(); step++) {
                Point2D expected = normal.get(step).multiply(scale);
                assertEquals(expected.getX(), scaled.get(step).getX(), 1e-6, "x of step " + step + " at " + scale);
                assertEquals(expected.getY(), scaled.get(step).getY(), 1e-6, "y of step " + step + " at " + scale);
            }
        }
    }

    /** Where a point of a popup's content lies in the popup's root while the application moves the content. */
    private List<Point2D> placesOfMovedContent() {
        Region content = onFxThread(Region::new);
        Popup popup = onFxThread(Popup::new);
        run(() -> {
            content.setPrefSize(120, 40);
            content.relocate(10, 6);
            popup.getContent().add(content);
            popup.show(window.stage(), 500, 300);
        });
        List<Point2D> places = new ArrayList<>();
        for (Runnable move : List.<Runnable>of(() -> content.setTranslateX(25), () -> content.setRotate(30),
                () -> content.setScaleX(0.5), () -> content.setScaleY(-1), () -> content.setPrefWidth(80),
                () -> {
                    content.setScaleX(0);
                    content.setScaleX(1);
                })) {
            run(move);
            letLayOut();
            places.add(onFxThread(() -> content.localToParent(4, 9)));
        }
        run(popup::hide);
        return places;
    }

    @Test
    @DisplayName("an open menu, list or other popup placed by what opened it closes when the scale changes")
    void openPopupsClose() {
        List<Window> before = openWindows();
        for (double scale : new double[]{2, 2.5, 1}) {
            Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does"));
            run(() -> {
                combo.show();
                openSubmenu();
                tooltip.show(button, 600, 600);
            });
            letLayOut();
            assertEquals(before.size() + 4, openWindows().size(), "four popups");

            scaleTo(scale);

            assertFalse(onFxThread(combo::isShowing), "the list, at " + scale);
            assertFalse(onFxThread(file::isShowing), "the menu, at " + scale);
            assertFalse(onFxThread(submenu::isShowing), "the submenu, at " + scale);
            assertFalse(onFxThread(tooltip::isShowing), "the tooltip, at " + scale);
            assertEquals(before, openWindows());
        }
    }

    @Test
    @DisplayName("an open popup that stands at a point of the screen follows the scale")
    void openPopupFollows() {
        Popup popup = onFxThread(Popup::new);
        Label content = onFxThread(() -> new Label("Saved"));
        run(() -> {
            popup.getContent().add(content);
            popup.show(window.stage(), 500, 300);
        });
        letLayOut();
        Bounds atNormal = onFxThread(() -> onScreen(content));

        for (double scale : new double[]{2, 0.5, 1}) {
            scaleTo(scale);

            assertTrue(onFxThread(popup::isShowing));
            Bounds shown = onFxThread(() -> onScreen(content));
            assertEquals(atNormal.getWidth() * scale, shown.getWidth(), ROUNDING, "at " + scale);
            assertEquals(500, shown.getMinX(), ROUNDING, "at " + scale);
            assertEquals(onFxThread(popup::getWidth), shown.getWidth(), ROUNDING, "its window, at " + scale);
        }
        run(popup::hide);
    }

    @Test
    @DisplayName("a popup of a window without the theme stays as JavaFX shows it")
    void popupWithoutTheTheme() {
        run(() -> {
            window.stage().setScene(new Scene(new VBox(new Label("plain")), 900, 500));
            InterfaceScale.setScale(2);
        });
        letLayOut();
        Popup popup = onFxThread(Popup::new);
        Label content = onFxThread(() -> new Label("Saved"));
        run(() -> {
            popup.getContent().add(content);
            popup.show(window.stage(), 500, 300);
        });
        letLayOut();

        assertEquals(onFxThread(content::getWidth), onFxThread(() -> onScreen(content)).getWidth());
        run(popup::hide);
    }

    /**
     * Opens a popup at 100 % and then at 200, 50 and again 100 %, and checks that its content has the size of 100 %
     * times the scale and stands to what opened it as at 100 %, its distances scaled.
     */
    private void assertScaled(Callable<PopupControl> open, Callable<Node> opener) {
        Placed normal = place(1, open, opener);
        assertTrue(normal.width() > 20, "the popup shows");
        for (double scale : new double[]{2, 0.5, 1}) {
            Placed scaled = place(scale, open, opener);
            String at = "at " + scale + ": " + scaled + ", at 1: " + normal;
            assertEquals(normal.width() * scale, scaled.width(), ROUNDING, at);
            assertEquals(normal.height() * scale, scaled.height(), ROUNDING, at);
            assertEquals(normal.fromLeft() * scale, scaled.fromLeft(), ROUNDING, at);
            assertEquals(normal.fromTop() * scale, scaled.fromTop(), ROUNDING, at);
        }
    }

    private Placed place(double scale, Callable<PopupControl> open, Callable<Node> opener) {
        scaleTo(scale);
        PopupControl popup = onFxThread(open);
        letLayOut();
        Placed placed = onFxThread(() -> {
            Bounds shown = onScreen(popup.getSkin().getNode());
            Bounds from = onScreen(opener.call());
            return new Placed(shown.getWidth(), shown.getHeight(), shown.getMinX() - from.getMinX(),
                    shown.getMinY() - from.getMinY());
        });
        run(() -> {
            file.hide();
            combo.hide();
            popup.hide();
        });
        return placed;
    }

    /** A popup's size on the screen and its distance from the top left corner of what opened it. */
    private record Placed(double width, double height, double fromLeft, double fromTop) {
    }

    /** Opens the menu and its submenu with the keyboard, which is the only way to open a submenu without a pointer. */
    private PopupControl openSubmenu() {
        file.show();
        Node menu = entry.getParentPopup().getSkin().getNode();
        for (KeyCode key : List.of(KeyCode.DOWN, KeyCode.DOWN, KeyCode.RIGHT)) {
            Event.fireEvent(menu, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
        }
        return submenu.getItems().getFirst().getParentPopup();
    }

    /** Moves the pointer over the button, and gives its place on the screen once the button's tooltip shows. */
    private Point2D hover(Tooltip tooltip) {
        Point2D pointer = onFxThread(() -> {
            Bounds over = onScreen(button);
            Point2D place = new Point2D(Math.rint(over.getCenterX()), Math.rint(over.getCenterY()));
            Event.fireEvent(button, mouse(MouseEvent.MOUSE_MOVED, place));
            return place;
        });
        for (int i = 0; i < 20 && !onFxThread(tooltip::isShowing); i++) {
            letLayOut();
        }
        letLayOut();
        return pointer;
    }

    /** Moves the pointer off the button. */
    private void leave() {
        run(() -> Event.fireEvent(button, mouse(MouseEvent.MOUSE_EXITED, Point2D.ZERO)));
        letLayOut();
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, Point2D screen) {
        return new MouseEvent(type, 0, 0, screen.getX(), screen.getY(), MouseButton.NONE, 0,
                false, false, false, false, false, false, false, true, false, false, null);
    }

    private Node menuBarButton() {
        return window.stage().getScene().getRoot().lookup(".menu-bar .menu");
    }

    /** The open windows and popups, those other test classes left open among them. */
    private static List<Window> openWindows() {
        return onFxThread(() -> List.copyOf(Window.getWindows()));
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
