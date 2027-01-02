package org.karthu.fx.markdown;

import javafx.beans.InvalidationListener;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.ScrollBar;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

import java.util.List;
import java.util.OptionalInt;

/**
 * The block of a table in the document. It gives its table ({@link MarkdownTable}) the document's width, or the
 * table's minimum width when that is wider: the columns cannot be narrower than their longest words. A wider table
 * scrolls sideways under a horizontal bar below it, as a long line of a code block does, and the block is as tall as
 * the table and the bar, so the bar covers no row. Its preferred width is the table's, every cell on one line.
 *
 * <p>The table never scrolls by itself (see {@link MarkdownTable}), so the block does it: it moves the table, clipped
 * to the block, by the bar's value. The vertical part of every scroll event over the block goes on to the document,
 * the horizontal part (shift plus wheel, a touchpad's sideways swipe) moves the bar.
 *
 * <p>The block is a segment of the view's selection across the document ({@link DocumentSelection}), which takes the
 * table whole: it has two positions, before and after the table. A selection that passes over it shows the table as
 * selected whole ({@link MarkdownTable#showSelectedWhole(boolean)}) and copies all of it
 * ({@link MarkdownTable#wholeText()}). The table keeps its own presses: a press on a cell selects cells.
 *
 * <p>The block is the table's segment of the view's search too ({@link Searchable}): it hands the search the table's
 * texts and matches ({@link MarkdownTable}, <em>Search</em>) and scrolls the table sideways to the match the search
 * goes to ({@link #revealSideways(Match)}).
 */
final class TableBlock extends Region implements Searchable {

    private final MarkdownTable table;
    private final ScrollBar bar = new ScrollBar();
    private final Rectangle clip = new Rectangle();
    /** Keeps the table's lines on whole pixels of the screen as the block moves, in a scaled document. */
    private final InvalidationListener moved = observable -> placeTable();
    private boolean watchesMoves;
    private final List<BlockContainer> containers;

    /**
     * Creates the block of a table.
     *
     * @param table      the table
     * @param containers the quotes and list items around the table, the outermost first
     */
    TableBlock(MarkdownTable table, List<BlockContainer> containers) {
        this.table = table;
        this.containers = List.copyOf(containers);
        bar.setOrientation(Orientation.HORIZONTAL);
        bar.setVisible(false);
        bar.setUnitIncrement(20);
        bar.valueProperty().addListener(observable -> placeTable());
        getChildren().addAll(table, bar);
        setClip(clip);
        addEventFilter(ScrollEvent.SCROLL, event -> WheelPassing.passVerticalPartOn(this, event));
        addEventHandler(ScrollEvent.SCROLL, event -> scrollSideways(event));
    }

    /**
     * Horizontal: the table's height depends on the width it gets.
     */
    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /**
     * Small: a wide table scrolls inside the block instead of making the document wider.
     */
    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + snappedRightInset();
    }

    /**
     * The table's preferred width, every cell on one line: what a view fitted to its content asks for.
     */
    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + table.prefWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double inside = width < 0 ? table.minWidth(-1) : width - snappedLeftInset() - snappedRightInset();
        double tableWidth = tableWidth(inside);
        double barHeight = tableWidth > inside ? snapSizeY(bar.prefHeight(-1)) : 0;
        return snappedTopInset() + tableHeight(tableWidth) + barHeight + snappedBottomInset();
    }

    @Override
    protected void layoutChildren() {
        ScreenPixels pixels = ScreenPixels.under(this);
        // A table moved to a whole pixel of the screen may end a part of one beyond the block.
        double beyond = pixels.areJavaFx() ? 0 : pixels.pixel();
        clip.setX(-beyond);
        clip.setY(-beyond);
        clip.setWidth(getWidth() + 2 * beyond);
        clip.setHeight(getHeight() + 2 * beyond);
        watchMoves(!pixels.areJavaFx());
        double inside = getWidth() - snappedLeftInset() - snappedRightInset();
        double tableWidth = tableWidth(inside);
        double overflow = tableWidth - inside;
        double tableHeight = tableHeight(tableWidth);
        table.resize(tableWidth, tableHeight);
        bar.setVisible(overflow > 0);
        if (overflow > 0) {
            bar.setMax(overflow);
            bar.setVisibleAmount(overflow * inside / tableWidth);
            bar.setBlockIncrement(inside);
            bar.setValue(Math.clamp(bar.getValue(), 0, overflow));
            bar.resizeRelocate(snappedLeftInset(), snappedTopInset() + tableHeight, inside,
                    snapSizeY(bar.prefHeight(-1)));
        } else {
            bar.setValue(0);
        }
        placeTable();
    }

    /**
     * The table's width for the width inside the block: that width, or the table's minimum when it is wider.
     */
    private double tableWidth(double inside) {
        double minimum = table.minWidth(-1);
        return Math.max(table.wholeWidth(inside), ScreenPixels.under(this).areJavaFx() ? snapSizeX(minimum) : minimum);
    }

    /**
     * The table's height at a width, which a table in a scaled document makes of whole pixels of the screen itself.
     */
    private double tableHeight(double tableWidth) {
        double height = table.prefHeight(tableWidth);
        return ScreenPixels.under(this).areJavaFx() ? snapSizeY(height) : height;
    }

    /**
     * Moves the table left by the bar's value and, in a scaled document, on by the part of a pixel that puts what its
     * frame encloses, and every line with it, on whole pixels of the screen. That part is no place of the layout: it
     * changes as the document scrolls.
     */
    private void placeTable() {
        table.relocate(snappedLeftInset() - bar.getValue(), snappedTopInset());
        ScreenPixels pixels = ScreenPixels.under(this);
        Point2D inScene = localToScene(table.getLayoutX() + table.snappedLeftInset(),
                table.getLayoutY() + table.snappedTopInset());
        table.setTranslateX(pixels.toWhole(inScene.getX()));
        table.setTranslateY(pixels.toWhole(inScene.getY()));
    }

    /**
     * Follows every move of the block in the scene, or stops following.
     */
    private void watchMoves(boolean watch) {
        if (watch == watchesMoves) {
            return;
        }
        watchesMoves = watch;
        if (watch) {
            localToSceneTransformProperty().addListener(moved);
        } else {
            localToSceneTransformProperty().removeListener(moved);
        }
    }

    @Override
    public Node node() {
        return this;
    }

    /**
     * One: the table is one piece of the selection.
     */
    @Override
    public int length() {
        return 1;
    }

    /**
     * Before the table for a point above its vertical middle, after it for any other: a drag that ends in the
     * table's upper half leaves it out, one that ends in its lower half takes it, whichever way it goes.
     */
    @Override
    public int positionAt(double sceneX, double sceneY) {
        Bounds bounds = localToScene(getLayoutBounds());
        return sceneY < bounds.getCenterY() ? 0 : 1;
    }

    /**
     * The whole table. A press on the table selects its cells, so no double click selects a word here.
     */
    @Override
    public Range wordAt(double sceneX, double sceneY) {
        return new Range(0, 1);
    }

    /**
     * The whole table, as {@link #wordAt(double, double)}.
     */
    @Override
    public Range paragraphAt(double sceneX, double sceneY) {
        return new Range(0, 1);
    }

    @Override
    public void select(int start, int end) {
        table.showSelectedWhole(start < end);
    }

    /**
     * The table as text for the range {@code 0} to {@code 1}, see {@link MarkdownTable#wholeText()}; nothing for an
     * empty range.
     */
    @Override
    public String text(int start, int end) {
        return start < end ? table.wholeText() : "";
    }

    /**
     * The table's text in the source's order with every column, see {@link MarkdownTable#sourceText()}: a copy gives
     * the rows and columns as the reader sorted, moved and hid them, which a new document's table does not keep.
     */
    @Override
    public String contentKey() {
        return table.sourceText();
    }

    /**
     * The table's texts in the order it shows them, numbered anew by the table for the search's matches, see
     * {@link MarkdownTable#numberSearchTexts()}.
     */
    @Override
    public List<String> searchTexts() {
        return table.numberSearchTexts();
    }

    /**
     * The cell and stretch of a text, see {@link MarkdownTable#searchTextKey(int)}.
     */
    @Override
    public Object searchTextKey(int text) {
        return table.searchTextKey(text);
    }

    /**
     * The text of a cell and stretch, see {@link MarkdownTable#searchTextNumber(Object)}.
     */
    @Override
    public int searchTextNumber(Object key) {
        return table.searchTextNumber(key);
    }

    /**
     * Runs the code whenever the reader sorts the table, moves its columns, hides or shows one.
     */
    @Override
    public void onSearchTextsChanged(Runnable changed) {
        table.onSearchTextsChanged(changed);
    }

    /**
     * Shows the matches in the table's cells, see {@link MarkdownTable#showSearchMatches(List, int)}.
     */
    @Override
    public void showSearchMatches(List<Match> matches, int current) {
        table.showSearchMatches(matches, current);
    }

    /**
     * Marks the rows near the area, see {@link MarkdownTable#showSearchMatchesNear(NearArea)}.
     */
    @Override
    public void showSearchMatchesNear(NearArea area) {
        table.showSearchMatchesNear(area);
    }

    /**
     * The box around the match's characters in its cell, see {@link MarkdownTable#searchMatchBounds(Match)}.
     */
    @Override
    public Bounds searchMatchBounds(Match match) {
        return table.searchMatchBounds(match);
    }

    /**
     * Moves the bar, if the table is wider than the block and the match does not show whole, as
     * {@link SidewaysReveal} has it. The block shows the table from the bar's value on, so the table's coordinates are
     * the bar's.
     */
    @Override
    public void revealSideways(Match match) {
        if (!bar.isVisible()) {
            return;
        }
        double visibleWidth = getWidth() - snappedLeftInset() - snappedRightInset();
        Bounds bounds = table.sceneToLocal(table.searchMatchBounds(match));
        double offset = bar.getValue();
        double wanted = SidewaysReveal.offset(bounds, offset, visibleWidth);
        if (wanted == offset) {
            return;
        }
        bar.setValue(Math.clamp(wanted, 0, bar.getMax()));
    }

    @Override
    public List<BlockContainer> containers() {
        return containers;
    }

    /**
     * Not spaced: a line feed sets the table apart from its neighbours, a blank line from a heading or a paragraph.
     */
    @Override
    public boolean spaced() {
        return false;
    }

    /**
     * The row at the height, see {@link MarkdownTable#sourceLineAt(double)}.
     */
    @Override
    public int sourceLineAt(double sceneY) {
        return table.sourceLineAt(sceneY);
    }

    /**
     * The header's line if the whole block lies below the height, else the first row below it, see
     * {@link MarkdownTable#sourceLineFrom(double)}.
     */
    @Override
    public OptionalInt sourceLineFrom(double sceneY) {
        if (SourceLines.startsFrom(this, sceneY)) {
            return OptionalInt.of(table.headerLine());
        }
        return table.sourceLineFrom(sceneY);
    }

    /**
     * The row of the match's cell, see {@link MarkdownTable#sourceLine(Match)}.
     */
    @Override
    public int sourceLine(Match match) {
        return table.sourceLine(match);
    }

    /**
     * Moves the bar by the horizontal part of a scroll event, if the table is wider than the block.
     */
    private void scrollSideways(ScrollEvent event) {
        if (!bar.isVisible() || event.getDeltaX() == 0) {
            return;
        }
        bar.setValue(Math.clamp(bar.getValue() - event.getDeltaX(), 0, bar.getMax()));
        event.consume();
    }
}
