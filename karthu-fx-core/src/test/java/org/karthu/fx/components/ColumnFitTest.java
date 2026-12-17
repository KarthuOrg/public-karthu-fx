package org.karthu.fx.components;

import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.ThemeManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * When {@link ColumnFit} fits a table's columns and what a fit gives: a fit depends on the content and the table's
 * width alone, also after the reader dragged a column; a table laid out unseen fits when it shows; and a row that needs
 * more room fits the columns again until the reader drags one. A table of lines in a themed scene that is never shown,
 * driven on the JavaFX thread; a drag goes through the mouse on the border in the column's header, as the reader's.
 */
class ColumnFitTest {

    /** A short line and a long one, far wider than the short. */
    private static final String SHORT = "a.txt";
    private static final String LONG = "The minutes of the parents' evening in the autumn of 2026.pdf";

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

    // --- A fit forgets a drag -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a refit with the same rows forgets a drag: the columns get the widths of the fit before it")
    void refitForgetsADrag() throws Exception {
        onFx(() -> {
            Lines lines = new Lines(SHORT, "Plan.pdf");
            lines.layOut();
            List<Double> fitted = lines.widths();

            lines.drag(lines.name, 150);
            assertTrue(lines.name.getWidth() > fitted.getFirst() + 100, () -> "not dragged: " + lines.widths());
            ColumnFit.refit(lines.table);
            lines.layOut();

            assertWidths(fitted, lines.widths());
        });
    }

    @Test
    @DisplayName("a fit after a drag gives the widths of a fit of the same rows in a table never dragged")
    void fitAfterADragEqualsOneWithout() throws Exception {
        onFx(() -> {
            Lines dragged = new Lines(SHORT, "Plan.pdf");
            dragged.layOut();
            dragged.drag(dragged.name, 200);
            dragged.rows.setAll(new Line(LONG), new Line("Plan.pdf"));
            ColumnFit.refit(dragged.table);
            dragged.layOut();

            Lines fresh = new Lines(LONG, "Plan.pdf");
            fresh.layOut();

            assertWidths(fresh.widths(), dragged.widths());
        });
    }

    // --- A table laid out unseen ----------------------------------------------------------------------------------

    @Test
    @DisplayName("a table laid out on a hidden page fits when the page shows, to the rows it has then")
    void fitsWhenTheTableShows() throws Exception {
        onFx(() -> {
            Lines hidden = new Lines(LONG);
            hidden.page.setVisible(false);
            hidden.layOut();
            hidden.rows.getFirst().text.set(SHORT);
            hidden.layOut();

            hidden.page.setVisible(true);
            hidden.layOut();

            Lines shown = new Lines(SHORT);
            shown.layOut();
            assertWidths(shown.widths(), hidden.widths());
        });
    }

    // --- Rows that need more room ---------------------------------------------------------------------------------

    @Test
    @DisplayName("a row that grows past its column fits the columns again, a row that arrives too, until the reader"
            + " drags a column: then the dragged widths stay")
    void growingRowsFitUntilADrag() throws Exception {
        onFx(() -> {
            Lines lines = new Lines(SHORT, "Plan.pdf");
            lines.layOut();
            double before = lines.name.getWidth();

            lines.rows.getFirst().text.set(LONG);
            lines.layOut();
            lines.assertWhole(LONG);
            assertTrue(lines.name.getWidth() > before + 100, () -> before + " then " + lines.name.getWidth());

            lines.rows.getFirst().text.set(SHORT);
            lines.layOut();
            lines.rows.add(new Line(LONG + " and its copy"));
            lines.layOut();
            lines.assertWhole(LONG + " and its copy");

            lines.drag(lines.name, -150);
            List<Double> dragged = lines.widths();
            lines.rows.getFirst().text.set(LONG + ", the second copy of it");
            lines.layOut();
            lines.rows.add(new Line(LONG + ", the third copy of it"));
            lines.layOut();

            assertWidths(dragged, lines.widths());
        });
    }

    @Test
    @DisplayName("a click on a header sorts and leaves the columns fitting: a row that grows afterwards fits them again")
    void sortingIsNoDrag() throws Exception {
        onFx(() -> {
            Lines lines = new Lines(SHORT, "Plan.pdf");
            lines.layOut();

            lines.click(lines.size);
            lines.rows.getFirst().text.set(LONG);
            lines.layOut();

            lines.assertWhole(LONG);
        });
    }

    // --- The table ------------------------------------------------------------------------------------------------

    /** A line of the table: its text, which can change. */
    private static final class Line {

        final StringProperty text = new SimpleStringProperty();

        Line(String text) {
            this.text.set(text);
        }
    }

    /**
     * A table of lines with the columns <i>Name</i>, the line, <i>Size</i>, its length, and <i>Kind</i>, fitted by
     * {@link ColumnFit}, in a page of its own in a themed scene 700 pixels wide.
     */
    private static final class Lines {

        final ObservableList<Line> rows = FXCollections.observableArrayList(line -> new Observable[]{line.text});
        final TableView<Line> table = new TableView<>(rows);
        final TableColumn<Line, String> name = new TableColumn<>("Name");
        final TableColumn<Line, String> size = new TableColumn<>("Size");
        final TableColumn<Line, String> kind = new TableColumn<>("Kind");
        final VBox page = new VBox(table);
        final StackPane root = new StackPane(page);

        Lines(String... texts) {
            for (String text : texts) {
                rows.add(new Line(text));
            }
            name.setCellValueFactory(features -> features.getValue().text);
            size.setCellValueFactory(features -> Bindings.length(features.getValue().text).asString());
            kind.setCellValueFactory(features -> new SimpleStringProperty("document"));
            table.getColumns().setAll(List.of(name, size, kind));
            ColumnFit.apply(table);
            ThemeManager.apply(new Scene(root, 700, 400));
        }

        /** Lays the scene out a few times, as the pulses after a change would. */
        void layOut() {
            for (int pass = 0; pass < 3; pass++) {
                root.applyCss();
                root.layout();
            }
        }

        /** The columns' widths, from left to right. */
        List<Double> widths() {
            return table.getColumns().stream().map(TableColumn::getWidth).toList();
        }

        /** Checks that the name's column shows a line whole, not cut to an ellipsis. */
        void assertWhole(String text) {
            for (Node node : table.lookupAll(".table-cell")) {
                if (node instanceof TableCell<?, ?> cell && cell.getTableColumn() == name && text.equals(cell.getItem())
                        && cell.lookup(".text") instanceof Text shown) {
                    assertEquals(text, shown.getText(), () -> "cut at a width of " + name.getWidth());
                    return;
                }
            }
            fail("no cell shows " + text);
        }

        /**
         * Drags the border at the right of a column's header by a distance, as the reader does with the mouse: a
         * press on the border, a move and a release.
         */
        void drag(TableColumn<Line, ?> column, double distance) {
            Rectangle border = border(column);
            Bounds bounds = border.localToScene(border.getLayoutBounds());
            double x = bounds.getCenterX();
            double y = bounds.getCenterY();
            Event.fireEvent(border, mouse(MouseEvent.MOUSE_PRESSED, x, y, 1, true));
            Event.fireEvent(border, mouse(MouseEvent.MOUSE_DRAGGED, x + distance, y, 1, true));
            Event.fireEvent(border, mouse(MouseEvent.MOUSE_RELEASED, x + distance, y, 1, false));
            layOut();
        }

        /** Clicks a column's header, as the reader does to sort by it. */
        void click(TableColumn<Line, ?> column) {
            for (Node node : table.lookupAll(".column-header")) {
                if (node instanceof Parent header && header.lookup(".label") instanceof Label label
                        && column.getText().equals(label.getText())) {
                    Bounds bounds = header.localToScene(header.getLayoutBounds());
                    double x = bounds.getCenterX();
                    double y = bounds.getCenterY();
                    Event.fireEvent(header, mouse(MouseEvent.MOUSE_PRESSED, x, y, 1, true));
                    Event.fireEvent(header, mouse(MouseEvent.MOUSE_RELEASED, x, y, 1, false));
                    layOut();
                    return;
                }
            }
            fail("no header " + column.getText());
        }

        /** The border at the right of a column's header, which the reader drags to resize the column. */
        private Rectangle border(TableColumn<Line, ?> column) {
            for (Node node : table.lookupAll(".nested-column-header")) {
                for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                    if (child instanceof Rectangle rectangle && rectangle.getProperties().containsValue(column)) {
                        return rectangle;
                    }
                }
            }
            return fail("no border of " + column.getText());
        }

        private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, double x, double y, int clicks,
                                        boolean down) {
            return new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, clicks, false, false, false, false, down,
                    false, false, false, false, type != MouseEvent.MOUSE_DRAGGED, null);
        }
    }

    private static void assertWidths(List<Double> expected, List<Double> actual) {
        assertEquals(expected.size(), actual.size());
        for (int index = 0; index < expected.size(); index++) {
            assertEquals(expected.get(index), actual.get(index), 0.5, "column " + index + ": " + expected + " expected, "
                    + actual + " found");
        }
    }

    /** Runs a step on the JavaFX thread and waits for it, its failure thrown here. */
    private static void onFx(Runnable step) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                step.run();
                done.complete(null);
            } catch (Throwable failure) {
                done.completeExceptionally(failure);
            }
        });
        try {
            done.get(1, TimeUnit.MINUTES);
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof Error error) {
                throw error;
            }
            throw failed;
        }
    }
}
