package org.karthu.fx.markdown;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.Window;
import org.karthu.fx.theme.scale.SceneScale;

/**
 * The pixels of the screen under a node of the document, by all that scales it: the document's zoom ({@link ZoomBox}),
 * the interface's scale and the render scale of the window. JavaFX rounds sizes and places by the window's alone, so in
 * a scaled document what it rounds lies between two pixels of the screen.
 *
 * @param zoom           the document's zoom
 * @param interfaceScale the interface's scale
 * @param rendered       how many pixels of the screen one of the scene's takes
 */
record ScreenPixels(double zoom, double interfaceScale, double rendered) {

    /**
     * How much a sum of sizes that are no whole numbers may miss another or a whole number by and still count as it,
     * far less than a pixel.
     */
    static final double INEXACT = 1e-6;

    /**
     * The pixels under a node.
     *
     * @param node the node
     * @return the pixels; those of the scene while it has no window
     */
    static ScreenPixels under(Node node) {
        ZoomBox zoomBox = Ancestors.nearest(node, ZoomBox.class, null);
        Scene scene = node.getScene();
        Window window = scene == null ? null : scene.getWindow();
        double rendered = window == null || window.getRenderScaleX() <= 0 ? 1 : window.getRenderScaleX();
        return new ScreenPixels(zoomBox == null ? 1 : zoomBox.zoom(), SceneScale.of(node), rendered);
    }

    /**
     * The width and height of a pixel of the screen.
     *
     * @return the size in the node's own pixels
     */
    double pixel() {
        return 1 / (rendered * zoom * interfaceScale);
    }

    /**
     * Whether JavaFX's own rounding meets the screen's pixels: nothing but the window scales the node. A zoom and a
     * scale that undo each other do not: what lies between the two is rounded to pixels that are none of the screen's.
     *
     * @return {@code true} at a zoom of 1.0 and a scale of 1.0
     */
    boolean areUnscaled() {
        return zoom == 1 && interfaceScale == 1;
    }

    /**
     * A size rounded up to whole pixels of the screen.
     *
     * @param size the size in the node's own pixels
     * @return the size, as it is where JavaFX rounds
     */
    double up(double size) {
        return areUnscaled() ? size : Math.ceil(size / pixel() - INEXACT) * pixel();
    }

    /**
     * A size rounded down to whole pixels of the screen.
     *
     * @param size the size in the node's own pixels
     * @return the size, as it is where JavaFX rounds
     */
    double down(double size) {
        return areUnscaled() ? size : Math.floor(size / pixel() + INEXACT) * pixel();
    }

    /**
     * How far a place must move to lie on a whole pixel of the screen, the nearest.
     *
     * @param inScene the place in the scene
     * @return the way in the node's own pixels, 0 where JavaFX rounds
     */
    double toWhole(double inScene) {
        if (areUnscaled()) {
            return 0;
        }
        double onScreen = inScene * rendered;
        return (Math.round(onScreen) - onScreen) * pixel();
    }
}
