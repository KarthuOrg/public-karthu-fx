package org.karthu.fx.markdown.emoji;

import javafx.scene.shape.Shape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A drawing as {@link SvgReader} read it from an SVG file, ready to be shown any number of times.
 *
 * @param x      the left edge of the drawing's square grid
 * @param y      the top edge of the grid
 * @param size   the width and the height of the grid
 * @param shapes makes each shape of the drawing in the grid's coordinates, painted, the ones behind first
 */
public record SvgDrawing(double x, double y, double size, List<Supplier<Shape>> shapes) {

    /**
     * Creates a drawing.
     */
    public SvgDrawing {
        shapes = List.copyOf(shapes);
    }

    /**
     * Makes the drawing's shapes for one place in a scene.
     *
     * @return new nodes in the grid's coordinates, the ones behind first
     */
    public List<Shape> newShapes() {
        List<Shape> made = new ArrayList<>(shapes.size());
        for (Supplier<Shape> shape : shapes) {
            made.add(shape.get());
        }
        return made;
    }
}
