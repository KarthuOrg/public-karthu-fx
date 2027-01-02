package org.karthu.fx.form.line;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.geometry.Point2D;
import javafx.scene.layout.Region;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.PathElement;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.text.BreakIterator;

/**
 * A highlight node of a search on one line, for a row or a cell of one line: as wide as its text, and where its room
 * is narrower, clipped after the last character that fits whole, an ellipsis after it, where a text flow by itself
 * would wrap into a second line that the row cuts. The highlight node keeps the whole text, so its marks stay those of
 * the whole text and follow the search; the ellipsis is a run of its own in a {@code search-highlight} of its own, with
 * the style class the caller names, so that the theme gives it the look of the line's plain runs, also on a selected
 * row. It is one line high, whatever its width and however high its row is, so that the row places it beside the row's
 * other parts, and can be as narrow as its room. Whether it cuts its text shows in {@link #cutProperty()}, for a tooltip
 * of the whole text.
 *
 * <p>Internal: the package is not exported. The suggestion input's default row, the chat's table of files and the rows
 * of the chat list show their texts through it.
 */
public final class HighlightLine extends Region {

    /** The highlight node of the whole text, laid out on one line and clipped to the room before the ellipsis. */
    private final TextFlow line;
    /** The text the line shows, to place the cut between whole characters. */
    private final String text;
    /** What the line shows of its text: all of it, or the part before the cut. */
    private final Rectangle shown = new Rectangle();
    /** The ellipsis after the cut, shown only while the text does not fit. */
    private final TextFlow ellipsis = new TextFlow();
    /** Whether the last layout cut the text. */
    private final ReadOnlyBooleanWrapper cut = new ReadOnlyBooleanWrapper(this, "cut");

    /**
     * Creates the line of a highlight node.
     *
     * @param line               the highlight node of the text, from {@code SearchInput.highlight}
     * @param text               the text the highlight node shows
     * @param ellipsisStyleClass the style class of the ellipsis, beside {@code search-highlight}
     */
    public HighlightLine(TextFlow line, String text, String ellipsisStyleClass) {
        this.line = line;
        this.text = text;
        // A box that stretches what it holds to its height would leave the text at the top, above its neighbours.
        setMaxHeight(USE_PREF_SIZE);
        line.setClip(shown);
        // The ellipsis as an escape: the build does not depend on the source encoding.
        Text dots = new Text("\u2026");
        dots.getStyleClass().add("search-text");
        ellipsis.getChildren().add(dots);
        ellipsis.getStyleClass().addAll("search-highlight", ellipsisStyleClass);
        ellipsis.setVisible(false);
        getChildren().addAll(line, ellipsis);
    }

    /**
     * Whether the line cuts its text, as its last layout found: true while its room is narrower than the text and the
     * ellipsis shows.
     *
     * @return the property of whether the text is cut
     */
    public ReadOnlyBooleanProperty cutProperty() {
        return cut.getReadOnlyProperty();
    }

    /**
     * Whether the line cuts its text.
     *
     * @return true while the ellipsis shows
     */
    public boolean isCut() {
        return cut.get();
    }

    @Override
    protected double computeMinWidth(double height) {
        // As narrow as its room makes it: what does not fit is clipped.
        return snappedLeftInset() + snappedRightInset();
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + line.prefWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + line.prefHeight(-1) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        double left = snappedLeftInset();
        double top = snappedTopInset();
        double room = getWidth() - left - snappedRightInset();
        double lineWidth = line.prefWidth(-1);
        double lineHeight = line.prefHeight(-1);
        // At its own width the text flows on one line; the clip shows what fits.
        line.resizeRelocate(left, top, lineWidth, lineHeight);
        shown.setHeight(lineHeight);
        if (lineWidth <= room) {
            shown.setWidth(lineWidth);
            ellipsis.setVisible(false);
            cut.set(false);
            return;
        }
        double ellipsisWidth = ellipsis.prefWidth(-1);
        double cutAt = cutBefore(Math.max(0, room - ellipsisWidth), lineHeight);
        shown.setWidth(cutAt);
        ellipsis.setVisible(true);
        ellipsis.resizeRelocate(left + cutAt, top, ellipsisWidth, ellipsis.prefHeight(-1));
        cut.set(true);
    }

    /**
     * Where the line is cut so that its shown part ends before a position: the leading edge of the first character
     * that does not fit whole, never inside a character of several code units or before a combining mark, and before
     * the spaces in front of it, so no space stands before the ellipsis.
     *
     * @param room       the position the shown part may reach, in the line's coordinates
     * @param lineHeight the height of the line, whose middle the position is looked up in
     * @return the width of the shown part
     */
    private double cutBefore(double room, double lineHeight) {
        line.layout();
        int index = Math.clamp(line.hitTest(new Point2D(room, lineHeight / 2)).getCharIndex(), 0, text.length());
        BreakIterator characters = BreakIterator.getCharacterInstance();
        characters.setText(text);
        if (index < text.length() && !characters.isBoundary(index)) {
            index = characters.preceding(index);
        }
        while (index > 0 && Character.isWhitespace(text.charAt(index - 1))) {
            index--;
        }
        if (index <= 0) {
            return 0;
        }
        PathElement[] caret = line.caretShape(index, true);
        if (caret.length > 0 && caret[0] instanceof MoveTo start) {
            return Math.min(start.getX(), room);
        }
        return room;
    }
}
