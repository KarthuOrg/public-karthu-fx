package org.karthu.fx.components;

import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.SkinBase;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.control.skin.TableHeaderRow;
import javafx.scene.input.MouseEvent;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Columns of a {@link TableView} that open as wide as their content and share the rest of the table's width: every
 * column can be dragged wider and narrower, none has a maximum short of JavaFX's default of 5000 pixels, each starts
 * as wide as its header and the first {@value #MEASURED_ROWS} rows need, never narrower than its header, and the
 * table always fills its width, with the width left over, or missing, shared across all columns. A table of a few
 * columns of very different content, such as a file's name beside its size, gets room where its content is long and
 * none to waste where it is short.
 * <pre>{@code
 * TableView<FileRow> table = new TableView<>(rows);
 * table.getColumns().setAll(name, size, status);
 * ColumnFit.apply(table);
 * }</pre>
 *
 * <p>The columns fit when the table first shows: in a scene, laid out, and visible with every parent, so that a table
 * laid out on a hidden page, such as a tab not chosen, fits when the page shows, to the rows it has then. They fit
 * again when the first rows arrive after a fit without rows, and whenever the application calls
 * {@link #refit(TableView)}, such as when the table shows other content. Until the reader drags a column, by its border
 * in the header or with a double click there, a row among the measured ones that arrives or changes and needs more
 * room than its column has, such as a file's state that grows as the file is saved, fits them again too; the table's
 * list reports a change of a row when its extractor names what the row shows. After a drag the columns keep what the
 * reader dragged until the next fit and share a change of the table's width; a click that sorts is no drag.
 *
 * <p>A fit depends on nothing but the headers, the rows and the table's width: it forgets what the reader dragged, so
 * the same rows in a table of the same width always fit the same. Widths are never stored: a table fits afresh each
 * time, so that it never stays in a layout that no longer fits.
 *
 * <p>The table takes the resize policy {@link TableView#CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS}. A column measures its
 * content with a cell of its own cell factory, as JavaFX does on a double click on a column's border, so a cell whose
 * graphic shows the content, a progress bar or buttons, counts with its whole graphic. Used on the JavaFX
 * Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public final class ColumnFit {

    /**
     * How many rows, from the top, a column measures; JavaFX's own first sizing of a column measures as many.
     *
     * @since 1.1.0-RC3
     */
    public static final int MEASURED_ROWS = 30;

    /**
     * The widest a column may be dragged: JavaFX's own default, far beyond any screen. The resize policy shares the
     * width by the room each column has up to its maximum, so an unbounded maximum would leave every column at its
     * minimum.
     */
    private static final double MAX_WIDTH = 5000;
    /** The key of the table's properties that holds its fit. */
    private static final Object KEY = new Object();
    /**
     * The key of a cell's properties that tells its skin to give the content's preferred width rather than its
     * column's width, as JavaFX's own sizing to the content sets it.
     */
    private static final String DEFER_TO_PARENT_PREF_WIDTH = "deferToParentPrefWidth";
    /** The room a header keeps for its sort arrow, so that sorting by the column never cuts its text. */
    private static final double SORT_ARROW_ROOM = 16;
    /** Room for rounding, so that a content as wide as its column is never cut by a fraction of a pixel. */
    private static final double SLACK = 2;

    private ColumnFit() {
    }

    /**
     * Gives the table's columns, those it has and those it gets later, the fitting widths: every column resizable
     * without a maximum short of JavaFX's default, the resize policy that shares the width across all columns, and
     * the columns fitted to their header and content when the table first shows, when its first rows arrive and,
     * until the reader drags a column, when a row needs more room. Applying it to a table a second time fits the
     * columns afresh, as {@link #refit(TableView)} does.
     *
     * @param table the table
     * @throws NullPointerException if the table is null
     * @since 1.1.0-RC3
     */
    public static void apply(TableView<?> table) {
        Objects.requireNonNull(table, "table");
        if (table.getProperties().get(KEY) instanceof Fit<?> fit) {
            fit.refit();
            return;
        }
        Fit<?> fit = new Fit<>(table);
        table.getProperties().put(KEY, fit);
        fit.refit();
    }

    /**
     * Fits the columns afresh to their headers and the content the table shows now, forgetting what the reader
     * dragged, and shares the rest of the width: at once while the table shows, else when it shows. For a table that
     * shows other content, such as the files of another folder.
     *
     * @param table the table, given to {@link #apply(TableView)} before
     * @throws NullPointerException  if the table is null
     * @throws IllegalStateException if {@link #apply(TableView)} was not given the table
     * @since 1.1.0-RC3
     */
    public static void refit(TableView<?> table) {
        Objects.requireNonNull(table, "table");
        if (!(table.getProperties().get(KEY) instanceof Fit<?> fit)) {
            throw new IllegalStateException("ColumnFit.apply was not given the table");
        }
        fit.refit();
    }

    /**
     * The fit of one table: its listeners, whether it waits to fit, and whether the reader dragged a column since the
     * last fit.
     */
    private static final class Fit<S> {

        private final TableView<S> table;
        /** Whether a fit waits for the table to show. */
        private boolean pending;
        /** Whether the last fit had rows to measure; until then the first rows to arrive fit the columns. */
        private boolean fittedWithRows;
        /** Whether the reader dragged a column since the last fit; until then a row that needs more room fits anew. */
        private boolean dragged;
        /** The columns' widths when the mouse went down in the header, null while it is not down there. */
        private List<Double> widthsAtPress;
        /** Whether a row needed checking while the mouse was down in the header, which may be a drag. */
        private boolean checkAfterPress;
        /** The table and its parents, whose visibility the fit follows: the table shows while all are visible. */
        private final List<Node> line = new ArrayList<>();
        private final ListChangeListener<TableColumn<S, ?>> columnsListener = this::columnsChanged;
        private final ListChangeListener<S> itemsListener = this::rowsChanged;
        private final ChangeListener<ObservableList<S>> itemsReplaced = (observable, before, items) -> {
            if (before != null) {
                before.removeListener(itemsListener);
            }
            if (items != null) {
                items.addListener(itemsListener);
            }
            refit();
        };
        private final InvalidationListener shown = observable -> {
            if (pending) {
                tryFit();
            }
        };
        private final InvalidationListener lineChanged = observable -> {
            followLine();
            shown.invalidated(observable);
        };

        Fit(TableView<S> table) {
            this.table = table;
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
            prepare(table.getColumns());
            table.getColumns().addListener(columnsListener);
            if (table.getItems() != null) {
                table.getItems().addListener(itemsListener);
            }
            table.itemsProperty().addListener(itemsReplaced);
            table.widthProperty().addListener(shown);
            table.skinProperty().addListener(shown);
            table.addEventFilter(MouseEvent.MOUSE_PRESSED, this::pressed);
            table.addEventFilter(MouseEvent.MOUSE_RELEASED, this::released);
            followLine();
        }

        /**
         * Follows the visibility of the table and of every parent up to the scene's root, and every change of a parent
         * on the way, letting go of those no longer on it.
         */
        private void followLine() {
            for (Node node : line) {
                node.visibleProperty().removeListener(shown);
                node.parentProperty().removeListener(lineChanged);
            }
            line.clear();
            for (Node node = table; node != null; node = node.getParent()) {
                node.visibleProperty().addListener(shown);
                node.parentProperty().addListener(lineChanged);
                line.add(node);
            }
        }

        /** Makes columns resizable up to JavaFX's default maximum, nested ones too. */
        private void prepare(List<? extends TableColumn<S, ?>> columns) {
            for (TableColumn<S, ?> column : columns) {
                column.setResizable(true);
                column.setMaxWidth(MAX_WIDTH);
                prepare(column.getColumns());
            }
        }

        private void columnsChanged(ListChangeListener.Change<? extends TableColumn<S, ?>> change) {
            while (change.next()) {
                if (change.wasAdded()) {
                    prepare(change.getAddedSubList());
                }
            }
            refit();
        }

        /**
         * The first rows after a fit without rows fit the columns; after that, while the reader dragged no column, a
         * row that arrives or changes among those measured and needs more room than its column has.
         */
        private void rowsChanged(ListChangeListener.Change<? extends S> change) {
            List<S> items = table.getItems();
            if (items == null || items.isEmpty()) {
                return;
            }
            if (!fittedWithRows) {
                refit();
                return;
            }
            int from = Integer.MAX_VALUE;
            int to = 0;
            while (change.next()) {
                if (change.wasAdded() || change.wasUpdated()) {
                    from = Math.min(from, change.getFrom());
                    to = Math.max(to, change.getTo());
                }
            }
            if (from < to) {
                checkRoom(from, to);
            }
        }

        /**
         * Fits the columns anew when a row between two indices, among those measured, needs more room than its column
         * has: not while a fit waits anyway, nor once the reader dragged a column, and while the mouse is down in the
         * header only after its release.
         */
        private void checkRoom(int from, int to) {
            int end = Math.min(to, MEASURED_ROWS);
            if (pending || dragged || from >= end || !(table.getSkin() instanceof SkinBase<?> skin)) {
                return;
            }
            if (widthsAtPress != null) {
                checkAfterPress = true;
                return;
            }
            for (TableColumn<S, ?> column : table.getVisibleLeafColumns()) {
                if (Math.ceil(contentWidth(skin, column, from, end) + SLACK) > column.getPrefWidth()) {
                    refit();
                    return;
                }
            }
        }

        /** Notes the columns' widths when the mouse goes down in the header, where the reader drags a column. */
        private void pressed(MouseEvent event) {
            widthsAtPress = inHeader(event) ? widths() : null;
        }

        /**
         * A column whose width changed while the mouse was down in the header was dragged; a row that needed checking
         * meanwhile is checked once the columns are left as they are.
         */
        private void released(MouseEvent event) {
            if (widthsAtPress == null) {
                return;
            }
            if (!widthsAtPress.equals(widths())) {
                dragged = true;
            }
            widthsAtPress = null;
            if (checkAfterPress) {
                checkAfterPress = false;
                List<S> items = table.getItems();
                checkRoom(0, items == null ? 0 : items.size());
            }
        }

        /** Whether a mouse event goes to the table's header. */
        private boolean inHeader(MouseEvent event) {
            Node node = event.getTarget() instanceof Node target ? target : null;
            for (; node != null && node != table; node = node.getParent()) {
                if (node instanceof TableHeaderRow) {
                    return true;
                }
            }
            return false;
        }

        /** The widths of the visible columns, from left to right. */
        private List<Double> widths() {
            return table.getVisibleLeafColumns().stream().map(TableColumn::getWidth).toList();
        }

        void refit() {
            pending = true;
            tryFit();
        }

        /** Fits now while the table shows, with its skin, in a scene, laid out and visible; else waits for it. */
        private void tryFit() {
            if (table.getScene() == null || !(table.getSkin() instanceof SkinBase<?> skin) || table.getWidth() <= 0
                    || !visible()) {
                return;
            }
            pending = false;
            fit(skin);
        }

        /** Whether the table and every parent of it are visible. */
        private boolean visible() {
            for (Node node = table; node != null; node = node.getParent()) {
                if (!node.isVisible()) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Sets every visible column's minimum to its header's width and its preferred width to the wider of the header
         * and the content, gives each that width, then lets the policy share the rest of the table's width. Starting
         * from the preferred widths rather than those before, the fit forgets what the reader dragged: the policy shares
         * only the difference between the columns' widths and the table's.
         */
        private void fit(SkinBase<?> skin) {
            dragged = false;
            checkAfterPress = false;
            List<S> items = table.getItems();
            int rows = items == null ? 0 : Math.min(items.size(), MEASURED_ROWS);
            TableView.ResizeFeatures<S> features = new TableView.ResizeFeatures<>(table, null, 0.0);
            for (TableColumn<S, ?> column : table.getVisibleLeafColumns()) {
                double header = Math.ceil(headerWidth(column));
                double content = contentWidth(skin, column, 0, rows);
                column.setMinWidth(header);
                column.setPrefWidth(Math.max(header, Math.ceil(content + SLACK)));
                features.setColumnWidth(column, column.getPrefWidth());
            }
            fittedWithRows = rows > 0;
            if (features.getContentWidth() > 0) {
                table.getColumnResizePolicy().call(features);
            }
            if (widthsAtPress != null) {
                // A fit while the mouse is down in the header is no drag of the reader's.
                widthsAtPress = widths();
            }
            table.requestLayout();
        }

        /** The width of a column's header: its label, its padding and room for the sort arrow. */
        private double headerWidth(TableColumn<S, ?> column) {
            for (Node node : table.lookupAll(".column-header")) {
                if (node instanceof TableColumnHeader header && header.getTableColumn() == column) {
                    header.applyCss();
                    double label = header.lookup(".label") instanceof Label text ? text.prefWidth(-1) : 0;
                    return label + header.snappedLeftInset() + header.snappedRightInset() + SORT_ARROW_ROOM;
                }
            }
            return column.getMinWidth();
        }

        /**
         * The widest the content of a column's rows between two indices needs, measured with a cell of the column's own
         * factory in the table, as JavaFX sizes a column to its content; 0 for a column without such rows or a factory.
         */
        private <T> double contentWidth(SkinBase<?> skin, TableColumn<S, T> column, int from, int to) {
            Callback<TableColumn<S, T>, TableCell<S, T>> factory = column.getCellFactory();
            if (from >= to || factory == null) {
                return 0;
            }
            TableCell<S, T> cell = factory.call(column);
            if (cell == null) {
                return 0;
            }
            cell.getProperties().put(DEFER_TO_PARENT_PREF_WIDTH, Boolean.TRUE);
            TableRow<S> row = new TableRow<>();
            row.updateTableView(table);
            double widest = 0;
            for (int index = from; index < to; index++) {
                row.updateIndex(index);
                cell.updateTableColumn(column);
                cell.updateTableView(table);
                cell.updateTableRow(row);
                cell.updateIndex(index);
                if (cell.getText() != null && !cell.getText().isEmpty() || cell.getGraphic() != null) {
                    skin.getChildren().add(cell);
                    cell.applyCss();
                    widest = Math.max(widest, cell.prefWidth(-1));
                    skin.getChildren().remove(cell);
                }
            }
            cell.updateIndex(-1);
            row.updateIndex(-1);
            return widest;
        }
    }
}
