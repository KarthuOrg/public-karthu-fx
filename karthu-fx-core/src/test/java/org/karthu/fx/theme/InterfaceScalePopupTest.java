package org.karthu.fx.theme;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.Event;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.form.SuggestionInput;
import org.karthu.fx.theme.scale.Menus;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.OnFxThread.run;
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

    @ParameterizedTest(name = "{0} of a button as large as the menu at 100 %: {1}")
    @CsvSource({"TOP, false", "TOP, true", "LEFT, false", "LEFT, true"})
    @DisplayName("a menu filled anew opens at the same side of its button each time, at a scale and back at normal,"
            + " however large the button is")
    void menuOpenedAgain(Side side, boolean asLargeAsTheMenu) {
        Button button = onFxThread(() -> new Button("Attach"));
        StackPane root = onFxThread(() -> new StackPane(button));
        root.setAlignment(Pos.TOP_LEFT);
        open(2, root, 600, 900);
        ContextMenu menu = onFxThread(ContextMenu::new);
        Bounds atNormal = null;
        for (double scale : new double[]{2, 2, 3, 1, 1}) {
            Bounds size = asLargeAsTheMenu ? atNormal : null;
            run(() -> {
                InterfaceScale.setScale(scale);
                if (size != null) {
                    button.setMinSize(size.getWidth() / scale, size.getHeight() / scale);
                    button.setMaxSize(size.getWidth() / scale, size.getHeight() / scale);
                }
            });
            letLayOut();
            List<MenuItem> entries = items(2);
            run(() -> {
                menu.getItems().setAll(entries);
                Menus.showBeside(menu, button, side);
            });

            Bounds shown = shown(menu);
            Bounds from = onFxThread(() -> onScreen(button));
            if (side == Side.TOP) {
                assertEquals(from.getMinX(), shown.getMinX(), ROUNDING, "at " + scale);
                assertEquals(from.getMinY(), shown.getMaxY(), ROUNDING, "at " + scale);
            } else {
                assertEquals(from.getMinX(), shown.getMaxX(), ROUNDING, "at " + scale);
                assertEquals(from.getMinY(), shown.getMinY(), ROUNDING, "at " + scale);
            }
            run(menu::hide);
            atNormal = new BoundingBox(0, 0, shown.getWidth() / scale, shown.getHeight() / scale);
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
        int rows = (int) (1080 / scale / 20);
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
        for (int place = 0; place < 3; place++) {
            // The last one is wider than the screen at a larger scale.
            String text = place < 2 ? "What the button does\nin two lines"
                    : "What the button does, told at length. ".repeat(scale > 1 ? 7 : 3);
            Tooltip tooltip = onFxThread(() -> new Tooltip(text));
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
            below = place == 0 ? Math.ceil(shown(tooltip).getHeight()) + 8 : 1;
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

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 2, 3})
    @DisplayName("a button's tooltip whose largest width the application bound opens beside the pointer and keeps to"
            + " it")
    void tooltipOfABoundLargestWidth(double scale) {
        Button button = onFxThread(() -> new Button("A button"));
        open(scale, new StackPane(button), 400, 200);
        SimpleDoubleProperty largest = new SimpleDoubleProperty(150);
        Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does, told at length. ".repeat(3)));
        run(() -> {
            tooltip.maxWidthProperty().bind(largest);
            tooltip.setShowDelay(Duration.ONE);
            tooltip.setHideDelay(Duration.ONE);
            button.setTooltip(tooltip);
        });
        Point2D pointer = new Point2D(900, 500);

        run(() -> Event.fireEvent(button, mouse(MouseEvent.MOUSE_MOVED, pointer)));
        for (int i = 0; i < 20 && !onFxThread(tooltip::isShowing); i++) {
            letLayOut();
        }
        letLayOut();
        boolean shows = onFxThread(tooltip::isShowing);
        Bounds shown = shown(tooltip);
        run(() -> Event.fireEvent(button, mouse(MouseEvent.MOUSE_EXITED, Point2D.ZERO)));
        letLayOut();

        assertTrue(shows, "it stays open");
        assertEquals(150 * scale, shown.getWidth(), ROUNDING, "as wide as it may be");
        assertEquals(pointer.getX() + 10 * Math.max(1, scale), shown.getMinX(), ROUNDING, "beside the pointer");
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 0.75, 1.25, 2})
    @DisplayName("a tooltip longer than the largest width the application gave it ends in an ellipsis on its one line")
    void tooltipOfALargestWidth(double scale) {
        Region content = new Region();
        open(scale, content, 400, 200);
        Tooltip tooltip = onFxThread(() -> new Tooltip("What the button does, told at length. ".repeat(3)));
        run(() -> tooltip.setMaxWidth(200));

        run(() -> tooltip.show(content, 500, 300));
        letLayOut();

        assertEquals(200 * scale, shown(tooltip).getWidth(), ROUNDING);
        Text text = onFxThread(() -> (Text) tooltip.getSkin().getNode().lookup(".text"));
        assertTrue(onFxThread(text::getText).endsWith("..."), onFxThread(text::getText));
        assertFalse(onFxThread(text::getText).contains("\n"));
        run(tooltip::hide);
    }

    @Test
    @DisplayName("back at 100 % a long combo box list opens as if there had been no scale, the first time too")
    void comboBoxListBackAtNormal() {
        List<Bounds> opened = new ArrayList<>();
        for (double before : new double[]{1, 3}) {
            ComboBox<String> combo = onFxThread(ComboBox::new);
            run(() -> {
                combo.setVisibleRowCount(30);
                combo.getItems().setAll(IntStream.rangeClosed(1, 30).mapToObj(i -> i + " of the list").toList());
            });
            open(before, new VBox(combo), 400, 500);
            run(combo::show);
            letLayOut();
            run(combo::hide);
            run(InterfaceScale::reset);
            letLayOut();

            run(combo::show);
            letLayOut();

            opened.add(onFxThread(() -> onScreen(((ComboBoxListViewSkin<?>) combo.getSkin()).getPopupContent())));
            run(combo::hide);
            window.close();
        }
        assertOnScreen(opened.getFirst());
        assertEquals(opened.getFirst(), opened.getLast());
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3, 0.5})
    @DisplayName("a menu the application placed by the size it shows at stays there: above or left of its button, or"
            + " ending or centred with it")
    void menuPlacedByItsRealSize(double scale) {
        Button button = onFxThread(() -> new Button("A"));
        open(scale, new StackPane(button), 900, 500);
        MenuItem[] entries = items(4).toArray(MenuItem[]::new);
        ContextMenu menu = onFxThread(() -> new ContextMenu(entries));
        run(() -> menu.show(button, 100, 100));
        Bounds size = shown(menu);
        run(menu::hide);
        Bounds from = onFxThread(() -> onScreen(button));

        for (Point2D place : List.of(
                new Point2D(from.getMinX(), from.getMinY() - size.getHeight()),
                new Point2D(from.getMinX() - size.getWidth(), from.getMinY()),
                new Point2D(from.getMaxX() - size.getWidth(), from.getMaxY()),
                new Point2D(from.getCenterX() - size.getWidth() / 2, from.getMaxY()))) {
            run(() -> menu.show(button, place.getX(), place.getY()));
            letLayOut();

            Bounds shown = shown(menu);
            assertEquals(place.getX(), shown.getMinX(), ROUNDING);
            assertEquals(place.getY(), shown.getMinY(), ROUNDING);
            run(menu::hide);
        }
    }

    @Test
    @DisplayName("below 100 % a menu that fits the screen shows all its entries, also above its button, and follows"
            + " entries added while it is open")
    void menuThatFitsBelowNormal() {
        Button button = onFxThread(() -> new Button("Attach"));
        open(0.5, button, 400, 900);
        List<MenuItem> entries = items(50);
        ContextMenu menu = onFxThread(() -> new ContextMenu(entries.toArray(MenuItem[]::new)));
        for (int opened = 0; opened < 2; opened++) {
            run(() -> menu.show(button, Side.TOP, 0, 0));
            letLayOut();

            Node content = onFxThread(() -> menu.getSkin().getNode());
            assertTrue(shows(content, entries.getFirst()) && shows(content, entries.getLast()), "all entries");
            assertTrue(onFxThread(() -> arrows(content).stream().noneMatch(Node::isVisible)), "no arrows");
            assertEquals(onFxThread(() -> onScreen(button)).getMinY(), shown(menu).getMaxY(), ROUNDING);
            run(menu::hide);
        }
        run(() -> menu.show(button, 700, 100));
        MenuItem added = onFxThread(() -> new MenuItem("One more"));
        run(() -> menu.getItems().add(added));
        letLayOut();

        assertTrue(shows(onFxThread(() -> menu.getSkin().getNode()), added), "the entry added");
        run(menu::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1.5, 2, 3})
    @DisplayName("a menu whose style sheet gives it a largest height ends inside the screen, the first time too")
    void largestHeightFromAStyleSheet(double scale) {
        open(scale, new Region(), 400, 200);
        run(() -> window.stage().getScene().getStylesheets()
                .add("data:text/css,.context-menu%7B-fx-max-height:900px%7D"));
        List<MenuItem> entries = moreThanTheScreenHolds(scale);
        ContextMenu menu = onFxThread(() -> new ContextMenu(entries.toArray(MenuItem[]::new)));

        run(() -> menu.show(opener, 700, 500));
        letLayOut();

        assertScrollsToItsLastEntry(menu, entries);
        run(menu::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 1.5, 2, 3, 0.5})
    @DisplayName("a choice box opens with its selected entry at the box")
    void choiceBox(double scale) {
        ChoiceBox<String> choice = onFxThread(ChoiceBox::new);
        run(() -> {
            choice.getItems().setAll(IntStream.rangeClosed(1, 8).mapToObj(i -> "Entry " + i).toList());
            choice.getSelectionModel().select(5);
        });
        open(scale, new VBox(choice), 400, 600);
        // JavaFX opens a choice box below itself the first time, at any scale.
        run(choice::show);
        letLayOut();
        run(choice::hide);

        run(choice::show);
        letLayOut();

        ContextMenu menu = onFxThread(() -> (ContextMenu) Window.getWindows().stream()
                .filter(ContextMenu.class::isInstance).findFirst().orElseThrow());
        Bounds entry = onFxThread(() -> onScreen(menu.getItems().get(5).getStyleableNode()));
        Bounds box = onFxThread(() -> onScreen(choice));
        assertEquals(box.getMaxY(), entry.getMaxY(), ROUNDING);
        assertEquals(box.getMinX() + 2, shown(menu).getMinX(), ROUNDING);
        run(choice::hide);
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
        int count = (int) (screen().getHeight() / scale / 20);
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
}
