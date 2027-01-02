package org.karthu.fx.form;

import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Pane;

import java.util.ArrayList;
import java.util.List;

/**
 * The words of a notice and the fields after them, one behind the other on their common baseline, in as many lines as
 * they need. It decides where a line ends: a text that is wider than the place wraps in itself, which a
 * {@link javafx.scene.layout.FlowPane} would let run over the edge, and nothing stands beside a text of several lines.
 */
final class FormNoticeLine extends Pane {

    private static final double GAP = 10;
    private static final double LINE_GAP = 2;
    /** A text is one of several lines once it is so many times as high as what would stand beside it. */
    private static final double SEVERAL_LINES = 1.5;

    /** A child with the size it gets. */
    private record Part(Node node, double x, double width, double height) {
    }

    /** One line, which grows as parts join it. */
    private static final class Row {

        private final List<Part> parts = new ArrayList<>();
        private double width;
        private double above;
        private double below;

        private void add(Node node, double width, double height) {
            double x = parts.isEmpty() ? 0 : this.width + GAP;
            parts.add(new Part(node, x, width, height));
            this.width = x + width;
            above = Math.max(above, node.getBaselineOffset());
            below = Math.max(below, height - node.getBaselineOffset());
        }

        private boolean takes(double width, double height, double room) {
            return parts.isEmpty() || this.width + GAP + width <= room && height() <= SEVERAL_LINES * height;
        }

        private double height() {
            return above + below;
        }
    }

    private List<Row> rows(double room) {
        List<Row> rows = new ArrayList<>();
        Row row = new Row();
        rows.add(row);
        for (Node child : getManagedChildren()) {
            double width = Math.min(snapSizeX(child.prefWidth(-1)), room);
            double height = snapSizeY(Math.min(child.prefHeight(width), child.maxHeight(width)));
            if (!row.takes(width, height, room)) {
                row = new Row();
                rows.add(row);
            }
            row.add(child, width, height);
        }
        return rows;
    }

    // --- Region --------------------------------------------------------------------------------------

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected void layoutChildren() {
        double top = 0;
        for (Row row : rows(getWidth())) {
            for (Part part : row.parts) {
                double y = top + row.above - part.node().getBaselineOffset();
                part.node().resizeRelocate(snapPositionX(part.x()), snapPositionY(y), part.width(), part.height());
            }
            top += row.height() + LINE_GAP;
        }
    }

    /** Every child can be narrower than it would like to be: it wraps, or ends with an ellipsis. */
    @Override
    protected double computeMinWidth(double height) {
        return getManagedChildren().stream().mapToDouble(child -> child.minWidth(-1)).max().orElse(0);
    }

    @Override
    protected double computePrefWidth(double height) {
        return rows(Double.MAX_VALUE).stream().mapToDouble(row -> row.width).max().orElse(0);
    }

    @Override
    protected double computePrefHeight(double width) {
        List<Row> rows = rows(width < 0 ? Double.MAX_VALUE : width);
        return rows.stream().mapToDouble(Row::height).sum() + LINE_GAP * (rows.size() - 1);
    }

    /** What is said is not cut off below. */
    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }
}
