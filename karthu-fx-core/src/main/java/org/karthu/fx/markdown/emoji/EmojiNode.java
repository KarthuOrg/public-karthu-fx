package org.karthu.fx.markdown.emoji;

import javafx.css.CssMetaData;
import javafx.css.FontCssMetaData;
import javafx.css.SimpleStyleableObjectProperty;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleableProperty;
import javafx.scene.AccessibleRole;
import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.transform.Scale;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An emoji in a line of text ({@code markdown-emoji}): its drawing as one node of a text flow, which the flow lays into
 * the line as one character.
 *
 * <p><b>Size.</b> The drawing is slightly larger than the letters, 17 pixels in text of 13: it follows the font size of
 * its place, which reaches it as a text's font does, inherited through {@code -fx-font}. Its middle is the middle of
 * the line's capital letters.
 *
 * <p><b>The line keeps its height.</b> For the flow the node is as wide as its drawing but as high as a line of letters
 * at its place, with their baseline, so an emoji stands equally high beside text and alone in its line. What the
 * drawing is larger than that, a pixel or so and mostly the empty edge of its grid, reaches into the space between the
 * lines.
 *
 * <p>The drawing is made of shapes, so it is sharp at every zoom. It is an image for a screen reader, named after the
 * emoji. The pointer meets the node as a whole, never a shape of it.
 */
public final class EmojiNode extends Region {

    /**
     * The style class of every emoji.
     */
    public static final String STYLE_CLASS = "markdown-emoji";

    /**
     * The style class of a copy over a highlight, see {@link #copy()}.
     */
    private static final String COPY_STYLE_CLASS = "markdown-emoji-copy";

    /**
     * How much larger than the font's size a drawing is.
     */
    private static final double SIZE = 17.0 / 13;

    private static final CssMetaData<EmojiNode, Font> FONT = new FontCssMetaData<>("-fx-font", Font.getDefault()) {

        @Override
        public boolean isSettable(EmojiNode emoji) {
            return !emoji.font.isBound();
        }

        @Override
        public StyleableProperty<Font> getStyleableProperty(EmojiNode emoji) {
            return emoji.font;
        }
    };

    private static final List<CssMetaData<? extends Styleable, ?>> CSS_META_DATA = cssMetaData();

    private final String text;
    private final SvgDrawing drawing;
    private final Group shapes = new Group();
    private final Scale scale = new Scale();

    /**
     * The font of the text around the emoji, whose size its own follows.
     */
    private final StyleableObjectProperty<Font> font = new SimpleStyleableObjectProperty<>(FONT, this, "font",
            Font.getDefault()) {

        @Override
        protected void invalidated() {
            fontChanged(get());
        }
    };

    /**
     * The width and the height of the drawing's grid as shown.
     */
    private double size;

    /**
     * Where the drawing's coordinates start, right of the left edge of its grid.
     */
    private double left;

    /**
     * How far the node reaches above the baseline of its line.
     */
    private double ascent;

    /**
     * Creates the node of an emoji.
     *
     * @param emoji   the emoji, which names the node for a screen reader
     * @param text    the text it counts as, for copying and searching
     * @param drawing its drawing
     */
    public EmojiNode(Emoji emoji, String text, SvgDrawing drawing) {
        this(text, drawing);
        getStyleClass().add(STYLE_CLASS);
        setAccessibleRole(AccessibleRole.IMAGE_VIEW);
        setAccessibleText(emoji.accessibleText());
    }

    private EmojiNode(String text, SvgDrawing drawing) {
        this.text = text;
        this.drawing = drawing;
        shapes.getChildren().setAll(drawing.newShapes());
        shapes.getTransforms().add(scale);
        shapes.setManaged(false);
        shapes.setMouseTransparent(true);
        getChildren().add(shapes);
        fontChanged(font.get());
    }

    /**
     * Makes a second node with the same drawing, always as large as this one, to show it again over a highlight. It is
     * a picture of this node only: with a style class of its own ({@code markdown-emoji-copy}), so whoever looks for
     * the emojis of a text finds each once, and nothing to a screen reader.
     *
     * @return the copy
     */
    public EmojiNode copy() {
        EmojiNode copy = new EmojiNode(text, drawing);
        copy.getStyleClass().add(COPY_STYLE_CLASS);
        copy.font.bind(font);
        return copy;
    }

    private static List<CssMetaData<? extends Styleable, ?>> cssMetaData() {
        List<CssMetaData<? extends Styleable, ?>> metaData = new ArrayList<>(Region.getClassCssMetaData());
        metaData.add(FONT);
        return Collections.unmodifiableList(metaData);
    }

    /**
     * How wide an emoji is in a text, for a flow that is measured without its nodes.
     *
     * @param font the font of the text
     * @return the width in pixels, which a flow rounds up to whole ones
     */
    public static double width(Font font) {
        return font.getSize() * SIZE;
    }

    /**
     * Gives the node its size and the drawing its place in it for a font.
     */
    private void fontChanged(Font placeFont) {
        size = width(placeFont);
        Text letter = new Text("H");
        letter.setFont(placeFont);
        ascent = -letter.getLayoutBounds().getMinY();
        // The flow rounds an embedded node's height up to whole pixels, which must not make the line higher.
        double height = Math.floor(letter.getLayoutBounds().getHeight());
        letter.setBoundsType(TextBoundsType.VISUAL);
        double middle = -letter.getLayoutBounds().getMinY() / 2;

        double factor = size / drawing.size();
        scale.setX(factor);
        scale.setY(factor);
        left = -drawing.x() * factor;
        shapes.setLayoutY(ascent - middle - size / 2 - drawing.y() * factor);
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setPrefSize(size, height);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
    }

    /**
     * Keeps the drawing in the middle of the width, which the flow rounds up to whole pixels.
     */
    @Override
    protected void layoutChildren() {
        shapes.setLayoutX(left + (getWidth() - size) / 2);
    }

    /**
     * The text the emoji counts as.
     *
     * @return the text, as it was written or as a name or a typed form stands for it
     */
    public String text() {
        return text;
    }

    /**
     * The font of the text around the emoji, whose size decides the emoji's.
     *
     * @return the font
     */
    public Font font() {
        return font.get();
    }

    /**
     * The baseline of the letters around the emoji, which a text flow reads before it lays the node out.
     */
    @Override
    public double getBaselineOffset() {
        return ascent;
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return CSS_META_DATA;
    }
}
