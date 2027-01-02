package org.karthu.fx.theme;

import javafx.event.Event;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Tooltip;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.scene.text.Text;
import javafx.stage.Screen;
import javafx.stage.Window;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.form.SuggestionInput;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * Menus, lists and other popups of a scaled interface at the edges of the screen, on a display: each stays on the
 * screen and beside what opened it, as at 100 % on a screen of so many pixels less, and one longer than the screen
 * scrolls to its last entry, by the pointer and by the keyboard.
 */
class InterfaceScalePopupTest {

    /** What a place on the screen may be off by: whole pixels at both scales. */
    private static final double ROUNDING = 1.5;

    private ShownWindow window;
    private Region opener;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
        // The display's own pointer, in the middle of the screen at first, would enter a popup that opens there.
        run(() -> new Robot().mouseMove(1, 1));
    }

    @AfterEach
    void closeWindow() {
        if (window != null) {
            window.close();
        }
        run(InterfaceScale::reset);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("a context menu longer than the screen ends inside it, and its arrows and the keyboard scroll it to"
            + " its last entry")
    void longContextMenu(double scale) {
        open(scale, new Region(), 400, 200);
        List<MenuItem> entries = moreThanTheScreenHolds(scale);
        ContextMenu menu = onFxThread(() -> new ContextMenu(entries.toArray(MenuItem[]::new)));

        run(() -> menu.show(opener, 700, 500));
        letLayOut();

        assertScrollsToItsLastEntry(menu, entries);
        run(menu::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("so does a menu of a menu bar")
    void longMenuOfAMenuBar(double scale) {
        List<MenuItem> entries = moreThanTheScreenHolds(scale);
        Menu file = new Menu("File", null, entries.toArray(MenuItem[]::new));
        open(scale, new VBox(new MenuBar(file)), 400, 200);

        run(file::show);
        letLayOut();

        assertScrollsToItsLastEntry(entries.getFirst().getParentPopup(), entries);
        run(file::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("a submenu opens beside its menu, left of it where the screen ends on the right, and moves up where"
            + " it ends below; a long one scrolls")
    void submenu(double scale) {
        for (boolean nearTheEdge : new boolean[]{false, true}) {
            List<MenuItem> entries = nearTheEdge ? moreThanTheScreenHolds(scale) : items(8);
            Menu more = new Menu("More", null, entries.toArray(MenuItem[]::new));
            MenuItem first = new MenuItem("An entry of some width");
            Menu file = new Menu("File", null, first, more);
            open(scale, new VBox(new MenuBar(file)), nearTheEdge ? 1920 - 250 * scale : 400, 200);

            run(file::show);
            letLayOut();
            Node menu = onFxThread(() -> first.getParentPopup().getSkin().getNode());
            press(menu, KeyCode.DOWN);
            press(menu, KeyCode.DOWN);
            press(menu, KeyCode.RIGHT);

            PopupControl submenu = entries.getFirst().getParentPopup();
            Bounds shown = shown(submenu);
            Bounds beside = onFxThread(() -> onScreen(menu));
            assertOnScreen(shown);
            if (nearTheEdge) {
                assertEquals(beside.getMinX(), shown.getMaxX(), 2 * Math.max(1, scale), "left of its menu");
                assertScrollsToItsLastEntry(submenu, entries);
            } else {
                assertEquals(beside.getMaxX(), shown.getMinX(), 2 * Math.max(1, scale), "right of its menu");
            }
            run(file::hide);
            window.close();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("a menu opened above a button ends at the button's top, and below it where the screen ends above")
    void menuAboveAButton(double scale) {
        for (double y : new double[]{700, 0}) {
            Button button = onFxThread(() -> new Button("Attach"));
            open(scale, button, 400, y);
            List<MenuItem> entries = items(5);
            ContextMenu menu = onFxThread(() -> new ContextMenu(entries.toArray(MenuItem[]::new)));

            run(() -> menu.show(button, Side.TOP, 0, 0));

            Bounds shown = shown(menu);
            Bounds from = onFxThread(() -> onScreen(button));
            assertEquals(from.getMinX(), shown.getMinX(), ROUNDING);
            if (y == 0) {
                assertEquals(from.getMaxY(), shown.getMinY(), ROUNDING);
            } else {
                assertEquals(from.getMinY(), shown.getMaxY(), ROUNDING);
            }
            run(menu::hide);
            window.close();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 0.5})
    @DisplayName("a menu opened left of a button ends at its left side, and a menu button's own menu above it at its"
            + " top")
    void menuLeftOfAButtonAndAboveAMenuButton(double scale) {
        Button button = onFxThread(() -> new Button("Attach"));
        MenuItem[] entries = items(5).toArray(MenuItem[]::new);
        MenuButton menuButton = onFxThread(() -> new MenuButton("More", null, entries));
        run(() -> menuButton.setPopupSide(Side.TOP));
        open(scale, onFxThread(() -> new VBox(button, menuButton)), 900, 600);
        MenuItem[] others = items(5).toArray(MenuItem[]::new);
        ContextMenu menu = onFxThread(() -> new ContextMenu(others));

        run(() -> menu.show(button, Side.LEFT, 0, 0));
        Bounds shown = shown(menu);
        Bounds from = onFxThread(() -> onScreen(button));
        assertEquals(from.getMinX(), shown.getMaxX(), ROUNDING);
        assertEquals(from.getMinY(), shown.getMinY(), ROUNDING);
        run(menu::hide);

        run(menuButton::show);
        letLayOut();
        shown = shown(onFxThread(() -> menuButton.getItems().getFirst().getParentPopup()));
        from = onFxThread(() -> onScreen(menuButton));
        assertEquals(from.getMinY(), shown.getMaxY(), ROUNDING);
        assertEquals(from.getMinX(), shown.getMinX(), ROUNDING);
        run(menuButton::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("a combo box's list near the right and the bottom edge of the screen opens above the box, ends at the"
            + " edge and shows its last entry, also when its entries change while it is open")
    void comboBoxList(double scale) {
        ComboBox<String> combo = onFxThread(ComboBox::new);
        run(() -> {
            combo.getItems().setAll(IntStream.rangeClosed(1, 12).mapToObj(i -> i + " of the list").toList());
            combo.getItems().add("An entry wider than the box it is chosen in, and the last");
            combo.setPrefWidth(90);
            combo.setMaxWidth(90);
        });
        open(scale, new VBox(combo), 1920 - 100 * scale, 1080 - 60 * scale);

        if (scale == 1) {
            // JavaFX places a list it opens for the first time by sizes it guesses.
            run(combo::show);
            letLayOut();
            run(combo::hide);
        }
        run(combo::show);
        letLayOut();
        PopupControl popup = onFxThread(() -> (PopupControl) ((ComboBoxListViewSkin<?>) combo.getSkin())
                .getPopupContent().getScene().getWindow());

        Bounds box = onFxThread(() -> onScreen(combo));
        assertAboveTheBox(box, popup);

        // As an editable combo box does while the user types.
        run(() -> combo.getItems().remove(0, 9));
        letLayOut();

        assertAboveTheBox(box, popup);
        run(combo::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {2, 3, 0.5})
    @DisplayName("a combo box's list of more entries than the screen holds ends inside the screen and scrolls to its"
            + " last entry, also after its entries changed while it was open")
    void longComboBoxList(double scale) {
        ComboBox<String> combo = onFxThread(ComboBox::new);
        int rows = (int) (1080 / Math.max(1, scale) / 20);
        run(() -> {
            combo.setVisibleRowCount(rows);
            combo.getItems().setAll(IntStream.rangeClosed(1, 2 * rows).mapToObj(i -> i + " of the list").toList());
        });
        open(scale, new VBox(combo), 400, 200);

        run(combo::show);
        letLayOut();
        run(() -> combo.getItems().removeFirst());
        letLayOut();

        ListView<?> list = onFxThread(() -> (ListView<?>) ((ComboBoxListViewSkin<?>) combo.getSkin())
                .getPopupContent());
        assertOnScreen(onFxThread(() -> onScreen(list)));
        press(list, KeyCode.END);
        Bounds last = onFxThread(() -> list.lookupAll(".list-cell").stream().map(cell -> (ListCell<?>) cell)
                .filter(cell -> cell.getIndex() == list.getItems().size() - 1).map(ShownWindow::onScreen).findFirst()
                .orElseThrow());
        assertOnScreen(last);
        assertTrue(last.getMaxY() <= onFxThread(() -> onScreen(list)).getMaxY() + ROUNDING);
        run(combo::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 1.25, 2, 3, 0.5})
    @DisplayName("the tooltip of a button in a corner of the screen shows wholly on the screen and beside the pointer,"
            + " which a tooltip over it would close")
    void tooltipInACorner(double scale) {
        Button button = onFxThread(() -> new Button("A button"));
        open(scale, new StackPane(button), 400, 200);
        double below = 1;
        for (int place = 0; place < 2; place++) {
            Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does\nin two lines"));
            run(() -> {
                tooltip.setShowDelay(Duration.ONE);
                tooltip.setHideDelay(Duration.ONE);
                button.setTooltip(tooltip);
            });
            Point2D pointer = new Point2D(1915, 1080 - below);

            run(() -> Event.fireEvent(button, mouse(MouseEvent.MOUSE_MOVED, pointer)));
            for (int i = 0; i < 20 && !onFxThread(tooltip::isShowing); i++) {
                letLayOut();
            }
            letLayOut();

            assertTrue(onFxThread(tooltip::isShowing), "it shows at " + pointer);
            assertOnScreen(shown(tooltip));
            Bounds itsWindow = onFxThread(() -> new BoundingBox(tooltip.getX(), tooltip.getY(), tooltip.getWidth(),
                    tooltip.getHeight()));
            assertFalse(itsWindow.contains(pointer), itsWindow + " covers " + pointer);
            // Then the pointer as low as JavaFX's distance of 100 % leaves room for the tooltip below it.
            below = Math.ceil(shown(tooltip).getHeight()) + 8;
            run(() -> Event.fireEvent(button, mouse(MouseEvent.MOUSE_EXITED, Point2D.ZERO)));
            letLayOut();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {2, 3})
    @DisplayName("a tooltip of a text wider than the screen shows the whole text in several lines")
    void wideTooltip(double scale) {
        Region content = new Region();
        open(scale, content, 400, 200);
        String text = "What the button does, told at length. ".repeat(7).strip();
        Tooltip tooltip = onFxThread(() -> new Tooltip(text));

        run(() -> tooltip.show(content, 500, 300));
        letLayOut();

        assertOnScreen(shown(tooltip));
        Text shownText = onFxThread(() -> (Text) tooltip.getSkin().getNode().lookup(".text"));
        assertEquals(text, onFxThread(shownText::getText), "nothing is left out");
        Bounds textShown = onFxThread(() -> onScreen(shownText));
        assertTrue(shown(tooltip).contains(textShown), textShown + " in " + shown(tooltip));
        run(tooltip::hide);

        run(InterfaceScale::reset);
        run(() -> tooltip.show(content, 500, 300));
        letLayOut();
        assertFalse(onFxThread(tooltip::isWrapText), "as the application set it, without a scale");
        run(tooltip::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {2, 3, 0.5})
    @DisplayName("the suggestions of an input near the right and the bottom edge of the screen open above it and end at"
            + " the edge; more than the screen holds end inside it and scroll to the last one")
    void suggestions(double scale) {
        for (boolean moreThanTheScreenHolds : new boolean[]{false, true}) {
            SuggestionInput<String> input = onFxThread(SuggestionInput::new);
            run(() -> {
                input.getItems().setAll(IntStream.rangeClosed(1, 100).mapToObj(i -> i + " of the list, and"
                        + " a text that is wider than the input").toList());
                input.setVisibleRowCount(moreThanTheScreenHolds ? 60 : 5);
                input.setMaxWidth(120);
            });
            open(scale, new VBox(input), 1920 - 130 * scale, 1080 - 60 * scale);

            run(input.getTextField()::requestFocus);
            press(input.getTextField(), KeyCode.DOWN);
            letLayOut();

            PopupControl popup = onFxThread(() -> (PopupControl) Window.getWindows().stream()
                    .filter(PopupControl.class::isInstance).findFirst().orElseThrow());
            Bounds shown = shown(popup);
            assertOnScreen(shown);
            if (!moreThanTheScreenHolds) {
                assertEquals(onFxThread(() -> onScreen(input)).getMinY(), shown.getMaxY(), ROUNDING);
            }
            run(() -> IntStream.rangeClosed(1, 100).forEach(i -> Event.fireEvent(input.getTextField(),
                    new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false))));
            letLayOut();
            Bounds last = onFxThread(() -> popup.getSkin().getNode().lookupAll(".list-cell").stream()
                    .map(cell -> (ListCell<?>) cell).filter(cell -> cell.getIndex() == 99).map(ShownWindow::onScreen)
                    .findFirst().orElseThrow());
            assertTrue(last.getMinY() >= shown.getMinY() && last.getMaxY() <= shown.getMaxY(), last + " in " + shown);
            press(input.getTextField(), KeyCode.ESCAPE);
            window.close();
        }
    }

    private static void assertAboveTheBox(Bounds box, PopupControl popup) {
        Bounds list = shown(popup);
        assertOnScreen(list);
        assertEquals(box.getMinY(), list.getMaxY(), ROUNDING);
        assertEquals(Math.min(box.getMinX(), screen().getMaxX() - list.getWidth()), list.getMinX(), ROUNDING);
    }

    // --- The steps of the tests --------------------------------------------------------------------------------------

    /** Shows a themed window at a scale, with what opens the popups as its content. */
    private void open(double scale, Region content, double x, double y) {
        opener = content;
        run(() -> InterfaceScale.setScale(scale));
        window = new ShownWindow(() -> content, x, y, 400, 300);
    }

    /** Entries of a menu longer than the screen, each at least 20 pixels high at 100 %. */
    private static List<MenuItem> moreThanTheScreenHolds(double scale) {
        int count = (int) (screen().getHeight() / Math.max(1, scale) / 20);
        return items(count);
    }

    private static List<MenuItem> items(int count) {
        return onFxThread(() -> IntStream.rangeClosed(1, count).mapToObj(i -> new MenuItem("Entry " + i)).toList());
    }

    /**
     * Checks that an open menu lies on the screen and that its last entry, hidden at first, comes into view when the
     * pointer rests on the arrow at its end, and again with the keyboard.
     */
    private static void assertScrollsToItsLastEntry(PopupControl menu, List<MenuItem> entries) {
        Node content = onFxThread(() -> menu.getSkin().getNode());
        assertOnScreen(onFxThread(() -> onScreen(content)));
        MenuItem last = entries.getLast();
        assertTrue(!shows(content, last), "the last entry is not in view at first");

        Node down = onFxThread(() -> arrows(content).getLast());
        assertTrue(onFxThread(down::isVisible), "the arrow down");
        assertOnScreen(onFxThread(() -> onScreen(down)));
        run(() -> Event.fireEvent(down, mouse(MouseEvent.MOUSE_ENTERED, centre(down))));
        for (int i = 0; i < 300 && !shows(content, last); i++) {
            letLayOut();
        }
        run(() -> Event.fireEvent(down, mouse(MouseEvent.MOUSE_EXITED, Point2D.ZERO)));
        letLayOut();
        assertTrue(shows(content, last), "the pointer on the arrow scrolled to the last entry");

        press(content, KeyCode.DOWN);
        if (!onFxThread(() -> entries.getFirst().getStyleableNode().isFocused())) {
            // A context menu opens with the focus on its first entry, a menu bar's menu with none.
            press(content, KeyCode.UP);
        }
        assertTrue(shows(content, entries.getFirst()), "the keys scrolled back to the first entry");
        press(content, KeyCode.UP);
        assertTrue(shows(content, last), "the keys scrolled to the last entry");
    }

    /** Whether a menu's entry lies in the part of the menu that shows, between its arrows, and on the screen. */
    private static boolean shows(Node content, MenuItem entry) {
        return onFxThread(() -> {
            Bounds shown = onScreen(entry.getStyleableNode());
            double top = onScreen(content).getMinY();
            double bottom = onScreen(content).getMaxY();
            for (Node arrow : arrows(content)) {
                if (arrow.isVisible() && onScreen(arrow).getMinY() < (top + bottom) / 2) {
                    top = onScreen(arrow).getMaxY();
                } else if (arrow.isVisible()) {
                    bottom = onScreen(arrow).getMinY();
                }
            }
            return shown.getMinY() >= top - ROUNDING && shown.getMaxY() <= bottom + ROUNDING
                    && shown.getMaxY() <= screen().getMaxY() + ROUNDING;
        });
    }

    /** The arrows at the ends of a menu, the one up first. */
    private static List<Node> arrows(Node content) {
        return content.lookupAll(".scroll-arrow").stream().toList();
    }

    private static Bounds shown(PopupControl popup) {
        return onFxThread(() -> onScreen(popup.getSkin().getNode()));
    }

    private static void press(Node node, KeyCode key) {
        run(() -> Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false)));
        letLayOut();
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, Point2D screen) {
        return new MouseEvent(type, 0, 0, screen.getX(), screen.getY(), MouseButton.NONE, 0,
                false, false, false, false, false, false, false, true, false, false, null);
    }

    private static Point2D centre(Node node) {
        Bounds bounds = onScreen(node);
        return new Point2D(bounds.getCenterX(), bounds.getCenterY());
    }

    private static void assertOnScreen(Bounds shown) {
        Rectangle2D screen = screen();
        String at = shown + " on " + screen;
        assertTrue(shown.getMinX() >= screen.getMinX() - ROUNDING, at);
        assertTrue(shown.getMinY() >= screen.getMinY() - ROUNDING, at);
        assertTrue(shown.getMaxX() <= screen.getMaxX() + ROUNDING, at);
        assertTrue(shown.getMaxY() <= screen.getMaxY() + ROUNDING, at);
    }

    private static Rectangle2D screen() {
        return Screen.getPrimary().getVisualBounds();
    }

    private static void run(Runnable step) {
        onFxThread(() -> {
            step.run();
            return null;
        });
    }
}
