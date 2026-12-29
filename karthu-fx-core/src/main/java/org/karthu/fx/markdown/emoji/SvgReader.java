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

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Reads the drawing of an emoji from its SVG file: the small part of SVG a flat drawing needs.
 *
 * <p><b>What it reads.</b> A square {@code viewBox}, the groups {@code g}, the shapes {@code path}, {@code circle},
 * {@code ellipse}, {@code rect} and {@code polygon}, and their {@code fill}, {@code stroke}, {@code stroke-width},
 * {@code stroke-linecap} and {@code stroke-linejoin}, as attributes or in a {@code style}, a group's values passing to
 * its children.
 *
 * <p><b>What it skips.</b> What does not show: comments, titles and descriptions, metadata, definitions, names, an
 * editor's own elements and attributes in their own namespaces, its own properties, which start with a {@code -}, and a
 * property at the value it has anyway, such as {@code fill-opacity: 1}, which editors write out.
 *
 * <p><b>What it refuses.</b> Everything else, such as a transform, a gradient, a text or a broken path, with an
 * {@link SvgException} that names the file, the line and the element: a drawing never shows as something else than its
 * file does.
 *
 * <p>It parses with the JDK's own streaming parser, taken directly, so no XML library an application brings along
 * takes its place, and reads neither a document type definition nor an external entity.
 */
final class SvgReader {

    /** A number as SVG writes it, without a unit. */
    static final Pattern NUMBER = Pattern.compile("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?");

    private static final String NAMESPACE = "http://www.w3.org/2000/svg";
    private static final Pattern SEPARATOR = Pattern.compile("\\s*,\\s*|\\s+");
    private static final Pattern HEX_WITHOUT_HASH = Pattern.compile("[0-9a-fA-F]+");

    /** Elements that never show, whatever they hold. */
    private static final Set<String> SKIPPED_ELEMENTS = Set.of("title", "desc", "metadata");

    /** Attributes that change nothing in the picture. */
    private static final Set<String> SKIPPED_ATTRIBUTES = Set.of("id", "class", "role", "version", "baseProfile");

    /** Attributes of the root that only say how large to show the drawing. */
    private static final Set<String> SKIPPED_ROOT_ATTRIBUTES = Set.of("viewBox", "width", "height", "x", "y",
            "preserveAspectRatio");

    /** Properties the reader does not follow, with the value at which they change nothing. */
    private static final Map<String, String> HARMLESS = Map.ofEntries(
            Map.entry("opacity", "1"),
            Map.entry("fill-opacity", "1"),
            Map.entry("fill-rule", "nonzero"),
            Map.entry("stroke-opacity", "1"),
            Map.entry("stroke-miterlimit", "4"),
            Map.entry("stroke-dasharray", "none"),
            Map.entry("stroke-dashoffset", "0"),
            Map.entry("display", "inline"),
            Map.entry("visibility", "visible"),
            Map.entry("paint-order", "normal"));

    private static final Map<String, StrokeLineCap> CAPS = Map.of("butt", StrokeLineCap.BUTT,
            "round", StrokeLineCap.ROUND, "square", StrokeLineCap.SQUARE);
    private static final Map<String, StrokeLineJoin> JOINS = Map.of("miter", StrokeLineJoin.MITER,
            "round", StrokeLineJoin.ROUND, "bevel", StrokeLineJoin.BEVEL);

    /** SVG's own limit of a miter; JavaFX's is 10. */
    private static final double MITER_LIMIT = 4;

    private final String file;
    private final XMLStreamReader xml;
    private final List<Supplier<Shape>> shapes = new ArrayList<>();

    private SvgReader(String file, XMLStreamReader xml) {
        this.file = file;
        this.xml = xml;
    }

    /**
     * Reads a drawing.
     *
     * @param file the file's name, for the messages
     * @param svg  the file's content, which stays open
     * @return the drawing
     * @throws SvgException if the file is no well-formed SVG drawing or holds something the reader does not draw
     * @throws IOException  if the content cannot be read
     */
    static SvgDrawing read(String file, InputStream svg) throws IOException {
        XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try {
            XMLStreamReader xml = factory.createXMLStreamReader(svg);
            try {
                return new SvgReader(file, xml).drawing();
            } finally {
                xml.close();
            }
        } catch (XMLStreamException failure) {
            if (failure.getNestedException() instanceof IOException unreadable) {
                throw unreadable;
            }
            throw new SvgException(file + ": not well-formed XML: " + failure.getMessage(), failure);
        }
    }

    private SvgDrawing drawing() throws XMLStreamException, SvgException {
        while (xml.next() != XMLStreamConstants.START_ELEMENT) {
            // The declaration, comments and the type before the root.
            if (!xml.hasNext()) {
                throw new SvgException(file + ": not well-formed XML: no element");
            }
        }
        if (!NAMESPACE.equals(xml.getNamespaceURI()) || !xml.getLocalName().equals("svg")) {
            throw refusal("the root is no svg element of the namespace " + NAMESPACE);
        }
        String viewBox = xml.getAttributeValue(null, "viewBox");
        if (viewBox == null) {
            throw refusal("it has no viewBox");
        }
        List<Double> box = numbers(viewBox);
        if (box == null || box.size() != 4 || box.get(2) <= 0 || !box.get(2).equals(box.get(3))) {
            throw refusal("its viewBox \"" + viewBox + "\" is no square");
        }
        children(style(Style.INITIAL, SKIPPED_ROOT_ATTRIBUTES));
        while (xml.hasNext()) {
            // Reads on to the end of the file, so that a broken end is refused too.
            xml.next();
        }
        return new SvgDrawing(box.get(0), box.get(1), box.get(2), shapes);
    }

    /**
     * Reads what the current element holds, up to its end.
     *
     * @param inherited the values the children start from
     */
    private void children(Style inherited) throws XMLStreamException, SvgException {
        while (true) {
            switch (xml.next()) {
                case XMLStreamConstants.START_ELEMENT -> element(inherited);
                case XMLStreamConstants.END_ELEMENT -> {
                    return;
                }
                case XMLStreamConstants.ENTITY_REFERENCE -> throw new SvgException(file + ", line " + line()
                        + ": the entity " + xml.getLocalName() + " is not read");
                default -> {
                    // Text between the elements and comments do not show.
                }
            }
        }
    }

    private void element(Style inherited) throws XMLStreamException, SvgException {
        if (!NAMESPACE.equals(xml.getNamespaceURI())) {
            skip(false);
            return;
        }
        String name = xml.getLocalName();
        if (SKIPPED_ELEMENTS.contains(name)) {
            skip(false);
            return;
        }
        switch (name) {
            // A definition shows only where something refers to it, and every reference is refused there.
            case "defs" -> skip(true);
            case "g" -> children(style(inherited, Set.of()));
            case "path" -> {
                String data = xml.getAttributeValue(null, "d");
                if (data == null) {
                    throw refusal("it has no d");
                }
                if (!SvgPathData.isValid(data)) {
                    throw refusal("its d \"" + data + "\" is no path");
                }
                shape(inherited, Set.of("d"), () -> {
                    SVGPath path = new SVGPath();
                    path.setContent(data);
                    return path;
                });
            }
            case "circle" -> {
                double x = number("cx", 0.0);
                double y = number("cy", 0.0);
                double radius = size("r");
                shape(inherited, Set.of("cx", "cy", "r"), () -> new Circle(x, y, radius));
            }
            case "ellipse" -> {
                double x = number("cx", 0.0);
                double y = number("cy", 0.0);
                double radiusX = size("rx");
                double radiusY = size("ry");
                shape(inherited, Set.of("cx", "cy", "rx", "ry"), () -> new Ellipse(x, y, radiusX, radiusY));
            }
            case "rect" -> rectangle(inherited);
            case "polygon" -> {
                String points = xml.getAttributeValue(null, "points");
                List<Double> coordinates = points == null ? null : numbers(points);
                if (coordinates == null || coordinates.size() % 2 != 0) {
                    throw refusal("its points \"" + points + "\" are no pairs of numbers");
                }
                shape(inherited, Set.of("points"), () -> {
                    Polygon polygon = new Polygon();
                    polygon.getPoints().setAll(coordinates);
                    return polygon;
                });
            }
            default -> throw refusal("the reader does not know this element");
        }
    }

    private void rectangle(Style inherited) throws XMLStreamException, SvgException {
        double x = number("x", 0.0);
        double y = number("y", 0.0);
        double width = size("width");
        double height = size("height");
        // A corner's radius given for one axis counts for the other too.
        double radiusX = number("rx", number("ry", 0.0));
        double radiusY = number("ry", radiusX);
        shape(inherited, Set.of("x", "y", "width", "height", "rx", "ry"), () -> {
            Rectangle rectangle = new Rectangle(x, y, width, height);
            rectangle.setArcWidth(2 * radiusX);
            rectangle.setArcHeight(2 * radiusY);
            return rectangle;
        });
    }

    /**
     * Adds the current element as a shape in its own paint, and reads on to its end.
     *
     * @param inherited the values of the groups around it
     * @param geometry  the attributes that give its form, read already
     * @param form      makes the shape without its paint
     */
    private void shape(Style inherited, Set<String> geometry, Supplier<Shape> form)
            throws XMLStreamException, SvgException {
        Style style = style(inherited, geometry);
        shapes.add(() -> style.paint(form.get()));
        while (xml.next() != XMLStreamConstants.END_ELEMENT) {
            if (xml.getEventType() == XMLStreamConstants.START_ELEMENT) {
                if (NAMESPACE.equals(xml.getNamespaceURI()) && !SKIPPED_ELEMENTS.contains(xml.getLocalName())) {
                    throw refusal("the reader does not know this element inside a shape");
                }
                skip(false);
            }
        }
    }

    /**
     * Reads over the current element to its end.
     *
     * @param definitions whether it holds definitions, among which a style sheet would paint shapes elsewhere
     */
    private void skip(boolean definitions) throws XMLStreamException, SvgException {
        int depth = 1;
        while (depth > 0) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                if (definitions && NAMESPACE.equals(xml.getNamespaceURI()) && xml.getLocalName().equals("style")) {
                    throw refusal("the reader does not know this element");
                }
                depth++;
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                depth--;
            }
        }
    }

    /**
     * The values of the current element: its attributes over the inherited ones, its style over both.
     *
     * @param inherited the values of the groups around it
     * @param read      attributes of the element that are read elsewhere
     */
    private Style style(Style inherited, Set<String> read) throws SvgException {
        Map<String, String> properties = new LinkedHashMap<>();
        String declarations = "";
        for (int i = 0; i < xml.getAttributeCount(); i++) {
            String namespace = xml.getAttributeNamespace(i);
            String name = xml.getAttributeLocalName(i);
            if (namespace != null && !namespace.isEmpty() || read.contains(name) || SKIPPED_ATTRIBUTES.contains(name)
                    || name.startsWith("data-") || name.startsWith("aria-")) {
                continue;
            }
            if (name.equals("style")) {
                declarations = xml.getAttributeValue(i);
            } else {
                properties.put(name, xml.getAttributeValue(i).strip());
            }
        }
        for (String declaration : declarations.split(";")) {
            int colon = declaration.indexOf(':');
            if (colon >= 0) {
                properties.put(declaration.substring(0, colon).strip(), declaration.substring(colon + 1).strip());
            } else if (!declaration.isBlank()) {
                throw refusal("its style holds \"" + declaration.strip() + "\"");
            }
        }
        Style style = inherited;
        for (Map.Entry<String, String> property : properties.entrySet()) {
            style = with(style, property.getKey(), property.getValue());
        }
        return style;
    }

    private Style with(Style style, String property, String value) throws SvgException {
        return switch (property) {
            case "fill" -> new Style(color(property, value), style.stroke(), style.width(), style.cap(), style.join());
            case "stroke" -> new Style(style.fill(), color(property, value), style.width(), style.cap(), style.join());
            case "stroke-width" -> new Style(style.fill(), style.stroke(), size(property, value), style.cap(),
                    style.join());
            case "stroke-linecap" -> new Style(style.fill(), style.stroke(), style.width(),
                    oneOf(CAPS, property, value), style.join());
            case "stroke-linejoin" -> new Style(style.fill(), style.stroke(), style.width(), style.cap(),
                    oneOf(JOINS, property, value));
            // Only currentColor refers to it, and that is refused.
            case "color" -> style;
            default -> {
                // A property that starts with a - is an editor's own.
                if (!property.startsWith("-") && !value.equals(HARMLESS.get(property))) {
                    throw refusal("the reader does not follow its " + property + " \"" + value + "\"");
                }
                yield style;
            }
        };
    }

    /**
     * A colour, {@code null} for none.
     */
    private Color color(String property, String value) throws SvgException {
        if (value.equals("none")) {
            return null;
        }
        if (value.startsWith("url(")) {
            throw refusal("its " + property + " \"" + value + "\" is a gradient or a pattern, and the reader paints a"
                    + " shape in one plain colour only");
        }
        try {
            // Color.web takes a hex number without its # too, so a word of those letters would pass as a colour.
            if (!HEX_WITHOUT_HASH.matcher(value).matches()) {
                return Color.web(value);
            }
        } catch (IllegalArgumentException noColor) {
            // Refused below, as a word of hex digits is.
        }
        throw refusal("its " + property + " \"" + value + "\" is no colour");
    }

    private <T> T oneOf(Map<String, T> values, String property, String value) throws SvgException {
        T found = values.get(value);
        if (found == null) {
            throw refusal("the reader does not know its " + property + " \"" + value + "\"");
        }
        return found;
    }

    /**
     * A measure of the current element that must be there and not below zero.
     */
    private double size(String attribute) throws SvgException {
        String value = xml.getAttributeValue(null, attribute);
        if (value == null) {
            throw refusal("it has no " + attribute);
        }
        return size(attribute, value);
    }

    private double size(String property, String value) throws SvgException {
        double size = number(property, value);
        if (size < 0) {
            throw refusal("its " + property + " \"" + value + "\" is below zero");
        }
        return size;
    }

    private double number(String attribute, double absent) throws SvgException {
        String value = xml.getAttributeValue(null, attribute);
        return value == null ? absent : number(attribute, value);
    }

    private double number(String property, String value) throws SvgException {
        String number = value.strip();
        if (!NUMBER.matcher(number).matches()) {
            throw refusal("its " + property + " \"" + value + "\" is no plain number");
        }
        return Double.parseDouble(number);
    }

    /**
     * The numbers of a list, {@code null} if it holds anything else.
     */
    private static List<Double> numbers(String list) {
        List<Double> numbers = new ArrayList<>();
        for (String number : SEPARATOR.split(list.strip())) {
            if (!NUMBER.matcher(number).matches()) {
                return null;
            }
            numbers.add(Double.parseDouble(number));
        }
        return numbers;
    }

    /**
     * The refusal of the current element.
     */
    private SvgException refusal(String reason) {
        return new SvgException(file + ", line " + line() + ", <" + xml.getLocalName() + ">: " + reason);
    }

    private int line() {
        return xml.getLocation().getLineNumber();
    }

    /**
     * How a shape is painted.
     *
     * @param fill   the fill, {@code null} for none
     * @param stroke the stroke, {@code null} for none
     * @param width  the stroke's width
     * @param cap    how a line ends
     * @param join   how two lines meet
     */
    private record Style(Color fill, Color stroke, double width, StrokeLineCap cap, StrokeLineJoin join) {

        /** SVG's own values, before anything sets one. */
        private static final Style INITIAL = new Style(Color.BLACK, null, 1, StrokeLineCap.BUTT, StrokeLineJoin.MITER);

        private Shape paint(Shape shape) {
            shape.setFill(fill);
            // JavaFX draws a stroke of no width as a hairline, SVG none.
            shape.setStroke(width == 0 ? null : stroke);
            shape.setStrokeWidth(width);
            shape.setStrokeLineCap(cap);
            shape.setStrokeLineJoin(join);
            shape.setStrokeMiterLimit(MITER_LIMIT);
            return shape;
        }
    }
}
