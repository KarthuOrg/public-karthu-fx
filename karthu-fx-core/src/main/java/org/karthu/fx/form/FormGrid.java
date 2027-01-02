package org.karthu.fx.form;

import javafx.geometry.Orientation;
import javafx.scene.layout.Region;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The fields of a section in lines of six columns, and one below the other where there is no room for six. It decides
 * which entries share a line and where each stands.
 *
 * <p>The entries follow each other in the order of the code, and a line ends where the next entry's columns have no
 * room or where that entry begins a line of its own. The inputs of one line stand at one height, whatever stands above
 * them: a switch, whose label is beside it, stands beside the other inputs and not beside their labels.
 *
 * <p>Not JavaFX's {@code GridPane}, which asks a child that spans columns for its height at the width of one of them: a
 * message that wraps there and not in the field would leave an empty line below it.
 */
final class FormGrid extends Region {

    /** The number of columns. */
    static final int COLUMNS = 6;
    private static final double COLUMN_GAP = 12;
    private static final double LINE_GAP = 10;
    /** From this width on the columns are wide enough to hold something. */
    private static final double COLUMNS_FROM = 430;

    private final List<FormEntry<?>> entries = new ArrayList<>();

    FormGrid() {
        getStyleClass().add("form-grid");
    }

    /** Adds an entry after the others, on the screen and for the Tab key. */
    void add(FormEntry<?> entry) {
        entries.add(entry);
        getChildren().add(entry.getRow());
    }

    /** Returns the entries, whether they show or not. */
    List<FormEntry<?>> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** Returns the rows of the fields that show, from top to bottom. */
    List<FormField> getShownRows() {
        List<FormField> rows = new ArrayList<>();
        for (FormEntry<?> entry : entries) {
            if (entry.isShown()) {
                rows.add(entry.getRow());
            }
        }
        return rows;
    }

    /** An entry in its line: the first column it takes, and how many. */
    private record Cell(FormEntry<?> entry, int column, int columns) {

        /** The cell's width when a column is as wide as given. */
        double width(double columnWidth) {
            return columns * columnWidth + (columns - 1) * COLUMN_GAP;
        }
    }

    /** The lines of a grid of a width, each with its entries from left to right. */
    private List<List<Cell>> lines(double width) {
        boolean narrow = width < COLUMNS_FROM;
        List<List<Cell>> lines = new ArrayList<>();
        List<Cell> line = new ArrayList<>();
        int taken = 0;
        for (FormEntry<?> entry : entries) {
            if (!entry.isShown()) {
                continue;
            }
            int columns = narrow ? COLUMNS : entry.getColumns();
            if (!line.isEmpty() && (entry.isRowStart() || taken + columns > COLUMNS)) {
                lines.add(line);
                line = new ArrayList<>();
                taken = 0;
            }
            line.add(new Cell(entry, taken, columns));
            taken += columns;
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    /**
     * Goes through the lines at a width, and lays the entries out if asked to.
     *
     * @return the height of all lines
     */
    private double walk(double width, boolean layOut) {
        double left = snappedLeftInset();
        double columnWidth = (width - left - snappedRightInset() - (COLUMNS - 1) * COLUMN_GAP) / COLUMNS;
        double y = snappedTopInset();
        boolean first = true;
        for (List<Cell> line : lines(width)) {
            if (!first) {
                y += LINE_GAP;
            }
            first = false;
            double inputTop = 0;
            for (Cell cell : line) {
                inputTop = Math.max(inputTop, cell.entry().getRow().inputTop(widthOf(cell, left, columnWidth)));
            }
            double height = 0;
            for (Cell cell : line) {
                FormField row = cell.entry().getRow();
                double rowWidth = widthOf(cell, left, columnWidth);
                double down = inputTop - row.inputTop(rowWidth);
                double rowHeight = snapSizeY(row.prefHeight(rowWidth));
                if (layOut) {
                    row.resizeRelocate(leftOf(cell, left, columnWidth), snapPositionY(y + down), rowWidth, rowHeight);
                }
                height = Math.max(height, down + rowHeight);
            }
            y = snapPositionY(y + height);
        }
        return y + snappedBottomInset();
    }

    /** Where a cell begins, on a whole pixel, so that the fields of every line begin at the same places. */
    private double leftOf(Cell cell, double left, double columnWidth) {
        return snapPositionX(left + cell.column() * (columnWidth + COLUMN_GAP));
    }

    /** A cell's width up to the pixel its last column ends at. */
    private double widthOf(Cell cell, double left, double columnWidth) {
        double right = snapPositionX(left + cell.column() * (columnWidth + COLUMN_GAP) + cell.width(columnWidth));
        return Math.max(0, right - leftOf(cell, left, columnWidth));
    }

    // --- Region --------------------------------------------------------------------------------------

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** The width at which every entry has the width it asks for in its columns. */
    @Override
    protected double computePrefWidth(double height) {
        double columnWidth = 0;
        for (FormEntry<?> entry : entries) {
            double own = entry.getRow().prefWidth(-1) - (entry.getColumns() - 1) * COLUMN_GAP;
            columnWidth = Math.max(columnWidth, own / entry.getColumns());
        }
        return snappedLeftInset() + snapSizeX(COLUMNS * columnWidth + (COLUMNS - 1) * COLUMN_GAP)
                + snappedRightInset();
    }

    /** As narrow as the widest field alone: one below the other they need no more. */
    @Override
    protected double computeMinWidth(double height) {
        double width = 0;
        for (FormEntry<?> entry : entries) {
            width = Math.max(width, entry.getRow().minWidth(-1));
        }
        return snappedLeftInset() + snapSizeX(width) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        return walk(width < 0 ? prefWidth(-1) : width, false);
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        walk(getWidth(), true);
    }
}
