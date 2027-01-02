package org.karthu.fx.theme;

import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.skin.NestedTableColumnHeader;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Popup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.form.TextAreaInput;
import org.karthu.fx.sidebar.SideBar;
import org.karthu.fx.sidebar.SideBarTab;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * What a user drags stays under the pointer at every scale of the interface: the display's pointer grips the middle of
 * it in a shown window, and its middle follows. What converts the pointer's place by itself, such as a slider or a
 * selection of text, is right without a correction and gets none.
 */
class InterfaceScaleDragTest {

    private ShownWindow window;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @AfterEach
    void closeWindow() {
        run(InterfaceScale::reset);
        window.close();
    }

    // --- JavaFX's split panes and tables -----------------------------------------------------------------------------

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("the divider of a split pane with two items, side by side and one below the other")
    void dividerOfTwo(double scale) {
        SplitPane pane = onFxThread(() -> new SplitPane(item(), item()));
        show(scale, () -> pane);
        assertFollows(scale, divider(pane, 0), 90, 0);
        assertFollows(scale, divider(pane, 0), -160, 0);

        run(() -> pane.setOrientation(Orientation.VERTICAL));
        assertFollows(scale, divider(pane, 0), 0, -120);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("each divider of a split pane with three items, in a split pane's item, leaves the other one")
    void dividersOfThree(double scale) {
        SplitPane inner = onFxThread(() -> new SplitPane(item(), item(), item()));
        show(scale, () -> {
            inner.setOrientation(Orientation.VERTICAL);
            inner.setDividerPositions(0.3, 0.7);
            return new SplitPane(item(), new StackPane(inner));
        });
        double first = onFxThread(() -> inner.getDividerPositions()[0]);

        assertFollows(scale, divider(inner, 1), 0, -80);
        assertEquals(first, onFxThread(() -> inner.getDividerPositions()[0]), 0.01, "the first divider");
        assertFollows(scale, divider(inner, 0), 0, 60);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("the edge of a table's column, of a column in a group and of a tree table's column")
    void columnEdge(double scale) {
        TableView<String> table = onFxThread(() -> {
            TableColumn<String, String> group = new TableColumn<>("Group");
            group.getColumns().addAll(List.of(column("B"), column("C")));
            TableView<String> made = new TableView<>();
            made.getColumns().addAll(List.of(column("A"), group, column("D")));
            return made;
        });
        TreeTableView<String> tree = onFxThread(() -> {
            TreeTableColumn<String, String> column = new TreeTableColumn<>("Name");
            column.setPrefWidth(100);
            TreeTableView<String> made = new TreeTableView<>();
            made.getColumns().add(column);
            return made;
        });
        show(scale, () -> new VBox(table, tree));

        assertFollows(scale, edge(table, table.getColumns().getFirst()), 60, 0);
        assertFollows(scale, edge(table, table.getColumns().getFirst()), -40, 0);
        assertFollows(scale, edge(table, table.getColumns().get(1).getColumns().getFirst()), 50, 0);
        assertFollows(scale, edge(tree, tree.getColumns().getFirst()), 70, 0);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("a column dragged by its header drops where the pointer is")
    void columnReordered(double scale) {
        TableView<String> table = onFxThread(() -> {
            TableView<String> made = new TableView<>();
            made.getColumns().addAll(List.of(column("A"), column("B"), column("C"), column("D")));
            return made;
        });
        show(scale, () -> new BorderPane(table));

        Node third = header(table, table.getColumns().get(2));
        // Right of its middle, where the column goes behind it.
        double behind = onFxThread(() -> onScreen(third).getCenterX() + 30 * scale);
        Pointer pointer = new Pointer(window);
        Point2D from = pointer.press(header(table, table.getColumns().getFirst()));
        pointer.moveTo(from.add(20, 0));
        pointer.moveTo(new Point2D(Math.rint(behind), from.getY()));
        pointer.release();

        assertEquals(List.of("B", "C", "A", "D"),
                onFxThread(() -> table.getColumns().stream().map(TableColumnBase::getText).toList()));
    }

    @Test
    @DisplayName("the divider's own handlers alone get a corrected event: every filter hears the pointer's places as"
            + " JavaFX gives them")
    void filtersHearTheSamePlaces() {
        SplitPane pane = onFxThread(() -> new SplitPane(item(), item()));
        show(2, () -> pane);
        Node divider = divider(pane, 0);
        List<MouseEvent> heard = new ArrayList<>();
        List<Point2D> handled = new ArrayList<>();
        run(() -> {
            pane.getScene().addEventFilter(MouseEvent.MOUSE_DRAGGED, heard::add);
            pane.addEventFilter(MouseEvent.MOUSE_DRAGGED, heard::add);
            divider.addEventFilter(MouseEvent.MOUSE_DRAGGED, heard::add);
            divider.addEventHandler(MouseEvent.MOUSE_DRAGGED,
                    event -> handled.add(new Point2D(event.getScreenX(), event.getScreenY())));
        });

        Pointer pointer = new Pointer(window);
        Point2D to = pointer.press(divider).add(40, 0);
        pointer.moveTo(to);
        pointer.release();

        assertEquals(3, heard.size());
        for (MouseEvent event : heard) {
            Point2D scene = onFxThread(() -> new Point2D(
                    event.getScreenX() - window.stage().getX() - pane.getScene().getX(),
                    event.getScreenY() - window.stage().getY() - pane.getScene().getY()));
            assertEquals(scene, new Point2D(event.getSceneX(), event.getSceneY()));
        }
        assertEquals(List.of(to), handled);
    }

    @Test
    @DisplayName("the divider of a split pane in a popup of a scaled window")
    void dividerInPopup() {
        show(2, InterfaceScaleDragTest::item);
        SplitPane pane = onFxThread(() -> new SplitPane(item(), item()));
        Popup popup = onFxThread(() -> {
            Popup made = new Popup();
            pane.setPrefSize(200, 100);
            made.getContent().add(pane);
            made.show(window.stage(), 400, 300);
            return made;
        });

        assertFollows(new Pointer(popup.getScene()), 2, divider(pane, 0), 90, 0);
        run(popup::hide);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("what a finger scrolls on a touch screen stays under it, in a scroll pane and in a list, while the"
            + " wheel goes by the content's lines")
    void fingerScrolls(double scale) {
        VBox tall = onFxThread(VBox::new);
        ListView<String> list = onFxThread(ListView::new);
        show(scale, () -> {
            for (int line = 0; line < 400; line++) {
                tall.getChildren().add(new Label("Line " + line));
                list.getItems().add("Line " + line);
            }
            ScrollPane pane = new ScrollPane(tall);
            HBox.setHgrow(pane, Priority.ALWAYS);
            return new HBox(pane, list);
        });
        Node cell = onFxThread(() -> list.lookupAll(".list-cell").stream()
                .filter(node -> node instanceof ListCell<?> one && "Line 5".equals(one.getItem())).findFirst()
                .orElseThrow());

        assertEquals(-60, scrolled(tall, tall, -60, true), 1, "the scroll pane by a finger");
        assertEquals(-60, scrolled(cell, cell, -60, true), 1, "the list by a finger");
        assertEquals(-60 * scale, scrolled(tall, tall, -60, false), 1, "the scroll pane by the wheel");
    }

    /** How far a node moves on the screen when a finger or the wheel scrolls over a target. */
    private static double scrolled(Node target, Node moved, double distance, boolean finger) {
        double before = onFxThread(() -> onScreen(moved).getMinY());
        run(() -> Event.fireEvent(target, new ScrollEvent(ScrollEvent.SCROLL, 0, 0, 0, 0, false, false, false, false,
                finger, false, 0, distance, 0, distance, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0, finger ? 1 : 0, null)));
        letLayOut();
        return onFxThread(() -> onScreen(moved).getMinY()) - before;
    }

    // --- The library's own -------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("the edge of a side bar, at the left and at the right, in whole pixels of the content")
    void sideBarEdge(double scale) {
        for (Side side : List.of(Side.LEFT, Side.RIGHT)) {
            SideBar bar = onFxThread(() -> {
                SideBar made = new SideBar();
                made.setSide(side);
                made.getTabs().add(new SideBarTab("one", "One", BootstrapIcons.GRID, item()));
                made.setSelectedTab(made.getTabs().getFirst());
                made.setContentWidth(300);
                return made;
            });
            show(scale, () -> side == Side.LEFT ? new BorderPane(item(), null, null, null, bar)
                    : new BorderPane(item(), null, bar, null, null));
            Node edge = bar.lookup(".side-bar-resize-edge");

            assertFollows(scale, edge, side == Side.LEFT ? 61 : -61, 0);
            assertEquals(300 + Math.round(61 / scale), onFxThread(bar::getContentWidth));
            assertFollows(scale, edge, side == Side.LEFT ? -40 : 40, 0);
            window.close();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {0.5, 1, 2})
    @DisplayName("the corner of a text area, between its least height and the room its parent has")
    void textAreaCorner(double scale) {
        TextAreaInput input = onFxThread(TextAreaInput::new);
        show(scale, () -> {
            VBox row = new VBox(input);
            row.setFillWidth(false);
            row.setPadding(new Insets(10));
            return row;
        });
        Node corner = input.lookup(".form-text-area-grip");

        assertFollows(scale, corner, -60, 90);
        assertFollows(scale, corner, 40, -20);

        Pointer pointer = new Pointer(window);
        Point2D from = pointer.press(corner);
        pointer.moveTo(new Point2D(from.getX(), 205));
        double least = onFxThread(input::getHeight);
        pointer.moveTo(new Point2D(1290, from.getY()));
        pointer.release();
        double widest = onFxThread(() -> ((Region) input.getParent()).getWidth()) - 20;
        assertTrue(least > 30, "two rows stay: " + least);
        assertEquals(widest, onFxThread(input::getWidth), 1, "its parent's room");
    }

    // --- Right without a correction ----------------------------------------------------------------------------------

    @Test
    @DisplayName("at 200 % the thumbs of a slider and of a scroll bar follow the pointer")
    void thumbs() {
        Slider slider = onFxThread(() -> new Slider(0, 100, 50));
        ScrollBar bar = onFxThread(ScrollBar::new);
        show(2, () -> new VBox(40, slider, bar));

        assertFollows(2, slider.lookup(".thumb"), 100, 0);
        assertFollows(2, slider.lookup(".thumb"), -170, 0);
        assertFollows(2, bar.lookup(".thumb"), 140, 0);
    }

    @Test
    @DisplayName("at 200 % a spinner's buttons step by one for each press")
    void spinner() {
        Spinner<Integer> spinner = onFxThread(() -> new Spinner<>(0, 10, 5));
        show(2, () -> new StackPane(spinner));

        Pointer pointer = new Pointer(window);
        pointer.press(spinner.lookup(".increment-arrow-button"));
        pointer.release();
        assertEquals(6, onFxThread(spinner::getValue));
        pointer.press(spinner.lookup(".decrement-arrow-button"));
        pointer.release();
        assertEquals(5, onFxThread(spinner::getValue));
    }

    @Test
    @DisplayName("at 200 % a drag over a text area selects the text from the press to the pointer")
    void textSelection() {
        TextArea text = onFxThread(() -> new TextArea("one two three four five six seven eight nine ten"));
        show(2, () -> text);
        Node shown = text.lookup(".text");
        Point2D middle = onFxThread(() -> Pointer.middleOf(shown));

        Pointer pointer = new Pointer(window);
        pointer.press(shown);
        pointer.moveTo(middle.add(120, 0));
        pointer.release();

        double selected = onFxThread(() -> {
            Text measured = new Text(text.getSelectedText());
            measured.setFont(text.getFont());
            return measured.getLayoutBounds().getWidth();
        });
        assertEquals(60, selected, 8, "the 120 pixels dragged, in the text's own");
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2})
    @DisplayName("a tab dragged by its header drops where the pointer is")
    void tabReordered(double scale) {
        TabPane tabs = onFxThread(() -> {
            TabPane made = new TabPane(new Tab("First"), new Tab("Second"), new Tab("Third"));
            made.setTabDragPolicy(TabPane.TabDragPolicy.REORDER);
            return made;
        });
        show(scale, () -> tabs);
        List<Node> headers = onFxThread(() -> List.copyOf(tabs.lookupAll(".tab")));
        Point2D second = onFxThread(() -> Pointer.middleOf(headers.get(1)));

        Pointer pointer = new Pointer(window);
        Point2D from = pointer.press(headers.getFirst());
        pointer.moveTo(from.add(20, 0));
        pointer.moveTo(second.add(10, 0));
        pointer.release();

        // The tab slides into its place first.
        List<String> dropped = List.of("Second", "First", "Third");
        long giveUp = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        List<String> order = List.of();
        while (!order.equals(dropped) && System.nanoTime() < giveUp) {
            letLayOut();
            order = onFxThread(() -> tabs.getTabs().stream().map(Tab::getText).toList());
        }
        assertEquals(dropped, order);
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** Shows a window at a scale. */
    private void show(double scale, Callable<Parent> root) {
        run(() -> InterfaceScale.setScale(scale));
        window = new ShownWindow(root, 300, 200, 1000, 700);
    }

    /**
     * Drags a node by its middle, in two moves and in pixels of the screen, and checks after each that the pointer is
     * still at its middle, but for the whole pixels of the content it moves in.
     */
    private void assertFollows(double scale, Node node, double right, double down) {
        assertFollows(new Pointer(window), scale, node, right, down);
    }

    private static void assertFollows(Pointer pointer, double scale, Node node, double right, double down) {
        Point2D from = pointer.press(node);
        try {
            for (double part : new double[]{0.5, 1}) {
                Point2D to = from.add(Math.rint(right * part), Math.rint(down * part));
                pointer.moveTo(to);
                Point2D middle = onFxThread(() -> Pointer.middleOf(node));
                assertEquals(to.getX(), middle.getX(), 1 + scale, "x of " + node + " after " + part);
                assertEquals(to.getY(), middle.getY(), 1 + scale, "y of " + node + " after " + part);
            }
        } finally {
            pointer.release();
        }
    }

    private static Node divider(SplitPane pane, int index) {
        letLayOut();
        return onFxThread(() -> pane.getChildrenUnmodifiable().stream()
                .filter(child -> child.getStyleClass().contains("split-pane-divider")).toList().get(index));
    }

    /** The header of a column. */
    private static TableColumnHeader header(Node table, TableColumnBase<?, ?> column) {
        return onFxThread(() -> table.lookupAll(".column-header").stream()
                .filter(node -> node instanceof TableColumnHeader header && header.getTableColumn() == column)
                .map(TableColumnHeader.class::cast).findFirst().orElseThrow());
    }

    /** The narrow strip over a column's right edge that resizes it. */
    private static Node edge(Node table, TableColumnBase<?, ?> column) {
        TableColumnHeader header = header(table, column);
        return onFxThread(() -> {
            double right = onScreen(header).getMaxX();
            return ((NestedTableColumnHeader) header.getParent()).getChildrenUnmodifiable().stream()
                    .filter(Rectangle.class::isInstance)
                    .filter(strip -> Math.abs(onScreen(strip).getCenterX() - right) < 8).findFirst().orElseThrow();
        });
    }

    private static TableColumn<String, String> column(String name) {
        TableColumn<String, String> column = new TableColumn<>(name);
        column.setPrefWidth(90);
        return column;
    }

    private static StackPane item() {
        return new StackPane(new Label("An item"));
    }

    private static void run(Runnable step) {
        onFxThread(() -> {
            step.run();
            return null;
        });
    }
}
