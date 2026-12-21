package org.karthu.fx.chat;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;

/**
 * The scroll area of the tiles of many files, as a group's card ({@link GroupCard}) and the input's strip of attached
 * files ({@link AttachmentStrip}) unfold them, and the rules both share, so that the strip shows the files as their
 * card will: the tiles in a flow that wraps, with one gap across and down ({@link #flow()}); a tile per file up to the
 * view's tile limit and above it a summary ({@link #folds(int, int)}), which unfolds the tiles in this area. The area
 * is as high as its tiles, at most three rows of them, given the width it has, as the tiles wrap in it; it scrolls
 * down, never across, and stays out of the tab order.
 */
final class TileArea extends ScrollPane {

    /** The space between two tiles, across and down. */
    static final double TILE_GAP = 6;
    /** How many rows of tiles the area shows at most. */
    private static final int MOST_ROWS = 3;

    /** The tiles the area shows while unfolded. */
    private final FlowPane tiles;

    /**
     * Makes the scroll area of a flow of tiles, which shows nothing until it is unfolded.
     *
     * @param tiles      the flow of the tiles
     * @param styleClass the area's style class
     */
    TileArea(FlowPane tiles, String styleClass) {
        this.tiles = tiles;
        getStyleClass().add(styleClass);
        setFocusTraversable(false);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
    }

    /** A flow for tiles, with the gap between two tiles across and down. */
    static FlowPane flow() {
        return new FlowPane(TILE_GAP, TILE_GAP);
    }

    /**
     * Whether files show as a summary rather than as a tile each: there are more of them than the tile limit, a limit
     * below 0 counting as 0.
     *
     * @param files the number of files
     * @param limit the view's tile limit
     * @return true for a summary
     */
    static boolean folds(int files, int limit) {
        return files > Math.max(0, limit);
    }

    /** Shows the flow of tiles while unfolded, and none while folded, when the flow may stand elsewhere. */
    void unfold(boolean unfolded) {
        setContent(unfolded ? tiles : null);
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets insets = getInsets();
        double inner = width < 0 ? -1 : Math.max(0, width - insets.getLeft() - insets.getRight());
        double tile = tiles.getChildren().isEmpty() ? 0 : tiles.getChildren().getFirst().prefHeight(-1);
        double most = MOST_ROWS * tile + (MOST_ROWS - 1) * TILE_GAP + tiles.snappedTopInset()
                + tiles.snappedBottomInset();
        return insets.getTop() + Math.min(tiles.prefHeight(inner), most) + insets.getBottom();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected double computeMaxHeight(double width) {
        return computePrefHeight(width);
    }
}
