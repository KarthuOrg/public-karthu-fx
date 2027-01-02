package org.karthu.fx.markdown;

import javafx.beans.InvalidationListener;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.layout.Region;

/**
 * Keeps a part of a region on whole pixels of the screen in a scaled document, such as a table's lines and a picture,
 * which would show soft between two of them. Where JavaFX's layout puts the part, this moves it on by the part of a
 * pixel that is missing. That is a translation and no place of the layout: it changes as the document scrolls, with
 * every move of the region in the scene, which this follows while something scales the document.
 */
final class PixelPlace {

    private final Region region;
    private final InvalidationListener moved = observable -> follow();
    private Node part;
    private double x;
    private double y;
    private boolean follows;

    /**
     * Creates the place of a part, which has none yet.
     *
     * @param region the region that lays the part out
     */
    PixelPlace(Region region) {
        this.region = region;
    }

    /**
     * Moves a part on so that a point of it lies on a whole pixel, now and as the region moves. Called with every
     * layout of the region, after the part has its place in it.
     *
     * @param laidOut the part
     * @param pointX  the point's place in the region, without the part's translation
     * @param pointY  the point's place down the region
     */
    void put(Node laidOut, double pointX, double pointY) {
        part = laidOut;
        x = pointX;
        y = pointY;
        boolean scaled = !ScreenPixels.under(region).areUnscaled();
        if (scaled != follows) {
            follows = scaled;
            if (scaled) {
                region.localToSceneTransformProperty().addListener(moved);
            } else {
                region.localToSceneTransformProperty().removeListener(moved);
            }
        }
        move();
    }

    /** Lets go of the part, which the region no longer shows. */
    void letGo() {
        part = null;
        if (follows) {
            follows = false;
            region.localToSceneTransformProperty().removeListener(moved);
        }
    }

    private void follow() {
        // JavaFX tells of the next move only after it was asked for this one.
        region.getLocalToSceneTransform();
        move();
    }

    private void move() {
        ScreenPixels pixels = ScreenPixels.under(region);
        Point2D inScene = region.localToScene(x, y);
        part.setTranslateX(pixels.toWhole(inScene.getX()));
        part.setTranslateY(pixels.toWhole(inScene.getY()));
    }
}
