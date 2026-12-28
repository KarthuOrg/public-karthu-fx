package org.karthu.fx.markdown.emoji;

import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the reader of the drawings understands of SVG, and that it refuses the rest with the file and the element
 * instead of drawing something else than the file shows.
 */
class SvgReaderTest {

    @Test
    @DisplayName("each shape is read with its measures")
    void shapes() throws IOException {
        List<Shape> shapes = shapes("""
                <path d="M1 2L3 4z"/>
                <circle cx="16" cy="15" r="14"/>
                <ellipse cx="1" cy="2" rx="3" ry="4.5"/>
                <rect x="1" y="2" width="10" height="20" rx="3"/>
                <polygon points="1,2 3,4 5 6"/>
                """);

        assertEquals("M1 2L3 4z", assertInstanceOf(SVGPath.class, shapes.get(0)).getContent());
        Circle circle = assertInstanceOf(Circle.class, shapes.get(1));
        assertEquals(List.of(16.0, 15.0, 14.0), List.of(circle.getCenterX(), circle.getCenterY(), circle.getRadius()));
        Ellipse ellipse = assertInstanceOf(Ellipse.class, shapes.get(2));
        assertEquals(List.of(1.0, 2.0, 3.0, 4.5), List.of(ellipse.getCenterX(), ellipse.getCenterY(),
                ellipse.getRadiusX(), ellipse.getRadiusY()));
        Rectangle rectangle = assertInstanceOf(Rectangle.class, shapes.get(3));
        // A corner radius given for one axis counts for both; JavaFX takes the arc's whole width.
        assertEquals(List.of(1.0, 2.0, 10.0, 20.0, 6.0, 6.0), List.of(rectangle.getX(), rectangle.getY(),
                rectangle.getWidth(), rectangle.getHeight(), rectangle.getArcWidth(), rectangle.getArcHeight()));
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 5.0, 6.0),
                assertInstanceOf(Polygon.class, shapes.get(4)).getPoints());
        assertEquals(5, shapes.size());
    }

    @Test
    @DisplayName("a shape without paint is black without a stroke, as SVG has it")
    void defaultPaint() throws IOException {
        Shape shape = shapes("<circle cx=\"1\" cy=\"1\" r=\"1\" stroke=\"red\"/><circle cx=\"1\" cy=\"1\" r=\"1\"/>")
                .getFirst();

        assertEquals(Color.BLACK, shape.getFill());
        assertEquals(Color.RED, shape.getStroke());
        assertEquals(1, shape.getStrokeWidth());
        assertEquals(StrokeLineCap.BUTT, shape.getStrokeLineCap());
        assertEquals(StrokeLineJoin.MITER, shape.getStrokeLineJoin());
        assertEquals(4, shape.getStrokeMiterLimit());
        assertNull(shapes("<circle cx=\"1\" cy=\"1\" r=\"1\"/>").getFirst().getStroke());
    }

    @Test
    @DisplayName("fill and stroke come from attributes or from a style, which wins")
    void paint() throws IOException {
        List<Shape> shapes = shapes("""
                <path d="M0 0" fill="#FFCB3D" stroke="#5A3A1C" stroke-width="2.4" stroke-linecap="round"
                    stroke-linejoin="bevel"/>
                <path d="M0 0" fill="red" style="fill: none; stroke:#fff;stroke-width:3;stroke-linecap:square;
                    stroke-linejoin:round;"/>
                """);

        Shape attributes = shapes.get(0);
        assertEquals(Color.web("#FFCB3D"), attributes.getFill());
        assertEquals(Color.web("#5A3A1C"), attributes.getStroke());
        assertEquals(2.4, attributes.getStrokeWidth());
        assertEquals(StrokeLineCap.ROUND, attributes.getStrokeLineCap());
        assertEquals(StrokeLineJoin.BEVEL, attributes.getStrokeLineJoin());
        Shape style = shapes.get(1);
        assertNull(style.getFill());
        assertEquals(Color.WHITE, style.getStroke());
        assertEquals(3, style.getStrokeWidth());
        assertEquals(StrokeLineCap.SQUARE, style.getStrokeLineCap());
        assertEquals(StrokeLineJoin.ROUND, style.getStrokeLineJoin());
    }

    @Test
    @DisplayName("a group's values, and the root's, pass to its children until one sets its own")
    void groups() throws IOException {
        List<Shape> shapes = shapes("""
                <g fill="red" stroke-width="3">
                  <g style="stroke:blue"><path d="M0 0"/><path d="M0 0" fill="lime"/></g>
                  <path d="M0 0"/>
                </g>
                <path d="M0 0"/>
                """);

        assertEquals(List.of(Color.RED, Color.LIME, Color.RED, Color.BLACK),
                shapes.stream().map(Shape::getFill).toList());
        assertEquals(Color.BLUE, shapes.get(0).getStroke());
        assertEquals(3, shapes.get(1).getStrokeWidth());
        assertNull(shapes.get(2).getStroke());
        assertEquals(Color.RED, SvgReader.read("1f680.svg", stream("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "viewBox=\"0 0 32 32\" fill=\"red\"><path d=\"M0 0\"/></svg>")).newShapes().getFirst().getFill());
    }

    @Test
    @DisplayName("the view box gives the grid, whatever size the file asks for")
    void viewBox() throws IOException {
        SvgDrawing drawing = SvgReader.read("1f680.svg", stream("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "width=\"48mm\" height=\"48mm\" viewBox=\"-1, 2 64 64\"/>"));

        assertEquals(List.of(-1.0, 2.0, 64.0), List.of(drawing.x(), drawing.y(), drawing.size()));
    }

    @Test
    @DisplayName("what an editor leaves in a file is skipped: comments, metadata, definitions, its own elements and properties")
    void skipped() throws IOException {
        SvgDrawing drawing = SvgReader.read("1f680.svg", stream("""
                <?xml version="1.0" encoding="UTF-8"?>
                <!-- Drawn by hand -->
                <!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN" "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd">
                <svg xmlns="http://www.w3.org/2000/svg" xmlns:editor="http://editor.example/ns" version="1.1"
                    id="svg1" viewBox="0 0 32 32" editor:version="1.3" xml:space="preserve">
                  <title>Rocket</title>
                  <metadata><work xmlns="http://license.example/ns"><path/></work></metadata>
                  <defs id="defs1"><linearGradient id="unused"/></defs>
                  <editor:view zoom="4"><path d="M9 9"/></editor:view>
                  <g id="layer1" editor:label="Layer 1" style="display:inline;fill-opacity:1">
                    <path id="path1" d="M1 1" editor:nodetypes="cc"
                        style="opacity:1;fill-rule:nonzero;stroke-dasharray:none;stroke-opacity:1"><desc>Hull</desc></path>
                    <path id="path2" d="M2 2" style="color:#000000;-editor-stroke:none;fill:#e5484d"/>
                  </g>
                </svg>
                """));

        assertEquals(List.of("M1 1", "M2 2"),
                drawing.newShapes().stream().map(shape -> ((SVGPath) shape).getContent()).toList());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("what would change the picture is refused with the file, the element and the reason")
    @CsvSource(delimiter = '|', quoteCharacter = '\u00A7', textBlock = """
            <text x="1">A</text>                                      | <text>     | does not know
            <linearGradient id="g"/>                                  | <linearGradient> | does not know
            <image href="a.png"/>                                     | <image>    | does not know
            <defs><style>path{fill:red}</style></defs>                | <style>    | does not know
            <g transform="scale(2)"/>                                 | <g>        | transform
            <path d="M0 0" transform="scale(2)"/>                     | <path>     | transform
            <path d="M0 0" fill="url(#g)"/>                           | <path>     | fill "url(#g)" is a gradient
            <path d="M0 0" style="stroke:url(#g)"/>                   | <path>     | stroke "url(#g)" is a gradient
            <path d="M0 0" fill="currentColor"/>                      | <path>     | currentColor
            <path d="M0 0" fill-rule="evenodd"/>                      | <path>     | evenodd
            <path d="M0 0" opacity="0.5"/>                            | <path>     | opacity
            <path d="M0 0" style="fill:red;stroke-dasharray:1 2"/>    | <path>     | stroke-dasharray
            <path d="M0 0" style="fill"/>                             | <path>     | style
            <path d="M0 0" stroke-linecap="pointed"/>                 | <path>     | pointed
            <path d="M0 0" stroke-width="wide"/>                      | <path>     | wide
            <path/>                                                   | <path>     | d
            <path d="M0 0L"/>                                         | <path>     | M0 0L
            <path d="L1 1"/>                                          | <path>     | L1 1
            <path d="M0 0a1 1 0 2 0 1 1"/>                            | <path>     | M0 0a1 1 0 2 0 1 1
            <path d="M0 0B1"/>                                        | <path>     | M0 0B1
            <circle cx="1" cy="1"/>                                   | <circle>   | r
            <circle cx="1" cy="1" r="-1"/>                            | <circle>   | -1
            <circle cx="1px" cy="1" r="1"/>                           | <circle>   | 1px
            <polygon points="1,2 3"/>                                 | <polygon>  | 1,2 3
            <rect width="1" height="1" clip-path="url(#c)"/>          | <rect>     | clip-path
            <path d="M0 0"><animate attributeName="d"/></path>        | <animate>  | does not know
            """)
    void refused(String content, String element, String reason) {
        SvgException refusal = assertThrows(SvgException.class, () -> shapes(content));

        assertTrue(refusal.getMessage().startsWith("1f680.svg, line 1, " + element + ": "), refusal.getMessage());
        assertTrue(refusal.getMessage().contains(reason), refusal.getMessage());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("a file that is no SVG drawing on a square grid is refused with its name")
    @CsvSource(delimiter = '|', quoteCharacter = '\u00A7', textBlock = """
            <svg xmlns="http://www.w3.org/2000/svg"/>                          | viewBox
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 24"/>      | 0 0 32 24
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 0 0"/>        | 0 0 0 0
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32"/>         | 0 0 32
            <svg viewBox="0 0 32 32"/>                                         | http://www.w3.org/2000/svg
            <html/>                                                            | http://www.w3.org/2000/svg
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32">       | XML
            nothing                                                            | XML
            """)
    void noDrawing(String svg, String reason) {
        SvgException refusal = assertThrows(SvgException.class, () -> SvgReader.read("1f680.svg", stream(svg)));

        assertTrue(refusal.getMessage().startsWith("1f680.svg"), refusal.getMessage());
        assertTrue(refusal.getMessage().contains(reason), refusal.getMessage());
    }

    @Test
    @DisplayName("an entity of a document type definition is not read, neither from the file nor from outside")
    void noEntities() {
        assertThrows(SvgException.class, () -> SvgReader.read("1f680.svg", stream("""
                <!DOCTYPE svg [<!ENTITY hull "M1 1">]>
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><path d="&hull;"/></svg>
                """)));
        assertThrows(SvgException.class, () -> SvgReader.read("1f680.svg", stream("""
                <!DOCTYPE svg [<!ENTITY hull SYSTEM "file:///hull.txt">]>
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><g>&hull;</g></svg>
                """)));
    }

    private static List<Shape> shapes(String content) throws IOException {
        return SvgReader.read("1f680.svg", stream("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 32 32\">"
                + content + "</svg>")).newShapes();
    }

    private static ByteArrayInputStream stream(String svg) {
        return new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8));
    }
}
