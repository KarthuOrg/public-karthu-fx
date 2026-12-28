package org.karthu.fx.markdown;

import javafx.event.Event;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Shape;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.markdown.emoji.EmojiDrawings;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.slf4j.event.Level;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.drag;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.paragraphs;
import static org.karthu.fx.markdown.MarkdownTestSupport.pickAt;
import static org.karthu.fx.markdown.MarkdownTestSupport.recordCopies;
import static org.karthu.fx.markdown.MarkdownTestSupport.relayOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneCharacterBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.shortcut;
import static org.karthu.fx.markdown.MarkdownTestSupport.textFlows;
import static org.karthu.fx.markdown.MarkdownTestSupport.textPoint;

/**
 * The Markdown view's emojis seen from outside: an emoji of the set shows as a small drawing in its line, one node of
 * the text flow, and counts as the character it was written as.
 *
 * <p>The view sits in a themed {@link Scene} that is never shown. Sizes are compared with the text around an emoji and
 * with a line without one, never with a number of pixels, which depends on the system's fonts.
 */
class MarkdownViewEmojisTest {

    private static final String EMOJI = "markdown-emoji";

    private static final String ROCKET = "\uD83D\uDE80";
    private static final String SMILE = "\uD83D\uDE42";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    @Test
    @DisplayName("an emoji in a sentence is one node of the paragraph's text flow, between its runs")
    void emojiInASentence() {
        MarkdownView view = layOut(new MarkdownView("Go " + ROCKET + " now"));

        List<Node> children = managedChildren(paragraphs(view).getFirst());
        assertEquals(3, children.size(), () -> "a run, the emoji, a run: " + children);
        assertEquals("Go ", ((Text) children.get(0)).getText());
        assertTrue(children.get(1).getStyleClass().contains("markdown-emoji"), () -> "the emoji: " + children.get(1));
        assertEquals(" now", ((Text) children.get(2)).getText());
    }

    @Test
    @DisplayName("an emoji is 17/13 of the font size of its place: in a paragraph and in every heading")
    void sizeFollowsTheFont() {
        MarkdownView view = layOut(new MarkdownView("Text " + SMILE + "\n\n# One " + SMILE + "\n\n## Two " + SMILE
                + "\n\n### Three " + SMILE + "\n\n#### Four " + SMILE + "\n\n##### Five " + SMILE
                + "\n\n###### Six " + SMILE));

        List<TextFlow> flows = new ArrayList<>(paragraphs(view));
        flows.addAll(textFlows(view, ".markdown-heading"));
        assertEquals(7, flows.size());
        List<Double> fontSizes = new ArrayList<>();
        for (TextFlow flow : flows) {
            double fontSize = ((Text) flow.getChildren().get(0)).getFont().getSize();
            fontSizes.add(fontSize);
            double size = fontSize * 17 / 13;
            // A face is a disc of 28 on a grid of 32.
            assertEquals(size * 28 / 32, drawn(emoji(flow)).getWidth(), 0.01, () -> "drawn at font size " + fontSize);
            assertEquals(size, sceneBounds(emoji(flow)).getWidth(), 1, () -> "its place at font size " + fontSize);
        }
        assertEquals(List.of(13.0, 20.0, 16.0, 14.0), fontSizes.subList(0, 4), "the theme's sizes");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("an emoji's middle is the middle of the capital letters of its line, whatever the font size")
    @ValueSource(strings = {"Hi ", "# Hi ", "### Hi "})
    void centredOnTheLetters(String before) {
        // A face, whose drawing reaches equally far up and down.
        MarkdownView view = layOut(new MarkdownView(before + SMILE));

        TextFlow flow = (TextFlow) view.lookup("." + EMOJI).getParent();
        Text run = (Text) flow.getChildren().get(0);
        Text capital = new Text("H");
        capital.setFont(run.getFont());
        capital.setBoundsType(TextBoundsType.VISUAL);
        double baseline = sceneBounds(run).getMinY() + run.getBaselineOffset();
        double middle = baseline - capital.getLayoutBounds().getHeight() / 2;
        // The flow lays an embedded node out on whole pixels.
        assertEquals(middle, drawn(emoji(flow)).getCenterY(), 1.0);
    }

    @Test
    @DisplayName("a line with an emoji is at most a pixel higher than one without, a wrapped one too")
    void lineKeepsItsHeight() {
        String words = "some words that wrap ".repeat(8);
        MarkdownView view = layOut(new MarkdownView("Plain\n\nWith " + ROCKET + "\n\n" + ROCKET + "\n\n" + words + "\n\n"
                + words + ROCKET));

        List<TextFlow> flows = paragraphs(view);
        double plain = flows.get(0).getHeight();
        assertTrue(flows.get(1).getHeight() <= plain + 1, () -> flows.get(1).getHeight() + " beside " + plain);
        assertTrue(flows.get(2).getHeight() <= plain + 1, () -> flows.get(2).getHeight() + " beside " + plain);
        double wrapped = flows.get(3).getHeight();
        assertTrue(wrapped > 2 * plain, "several lines");
        assertTrue(flows.get(4).getHeight() <= wrapped + 1, () -> flows.get(4).getHeight() + " beside " + wrapped);
    }

    @Test
    @DisplayName("an emoji looks the same in bold, italic and plain text")
    void sameInEveryStyle() {
        MarkdownView view = layOut(new MarkdownView("a " + ROCKET + "\n\n**a " + ROCKET + "**\n\n*a " + ROCKET + "*"));

        List<TextFlow> flows = paragraphs(view);
        Bounds plain = drawn(emoji(flows.get(0)));
        for (TextFlow flow : flows) {
            assertEquals(plain.getWidth(), drawn(emoji(flow)).getWidth(), 1e-3, "width");
            assertEquals(plain.getHeight(), drawn(emoji(flow)).getHeight(), 1e-3, "height");
            assertEquals(colors(emoji(flows.get(0))), colors(emoji(flow)), "colours");
        }
    }

    @Test
    @DisplayName("an emoji keeps its colours in both schemes")
    void sameInBothSchemes() {
        MarkdownView view = layOut(new MarkdownView("Go " + ROCKET));
        TextFlow paragraph = paragraphs(view).getFirst();
        List<Paint> dark = colors(emoji(paragraph));
        Paint darkText = ((Text) paragraph.getChildren().getFirst()).getFill();

        ThemeManager.setAppearance(Appearance.LIGHT);
        try {
            relayOut(view);

            assertNotEquals(darkText, ((Text) paragraph.getChildren().getFirst()).getFill(), "the text's colour");
            assertEquals(dark, colors(emoji(paragraph)));
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    @Test
    @DisplayName("the zoom enlarges an emoji with its text, as shapes, with the layout alone")
    void zoomScalesShapes() {
        MarkdownView view = layOut(new MarkdownView("Go " + ROCKET + " now"));
        Bounds before = drawn(emoji(paragraphs(view).getFirst()));

        view.setZoom(2);
        view.getScene().getRoot().layout();

        Bounds after = drawn(emoji(paragraphs(view).getFirst()));
        assertEquals(2 * before.getWidth(), after.getWidth(), 1e-3);
        assertEquals(2 * before.getHeight(), after.getHeight(), 1e-3);
        assertTrue(emoji(paragraphs(view).getFirst()).lookupAll("*").stream()
                .noneMatch(node -> node instanceof ImageView), "no bitmap");
    }

    @Test
    @DisplayName("a screen reader hears an image with the emoji's name; the emoji takes no focus and has no tooltip")
    void accessible() {
        MarkdownView view = layOut(new MarkdownView("Hi " + SMILE));

        Node emoji = emoji(paragraphs(view).getFirst());
        assertEquals(AccessibleRole.IMAGE_VIEW, emoji.getAccessibleRole());
        assertEquals("slightly smiling face", emoji.getAccessibleText());
        assertFalse(emoji.isFocusTraversable(), "no focus");
        assertNull(tooltip(emoji), "no tooltip");
        assertNull(emoji.getCursor(), "no cursor of its own");
    }

    @Test
    @DisplayName("an emoji in a link follows it: a hand cursor, the address as the tooltip, a still click")
    void inALink() {
        List<String> followed = new ArrayList<>();
        MarkdownView view = new MarkdownView("See [the " + ROCKET + " start](https://example.com/start), " + ROCKET);
        view.setOnLinkAction(address -> followed.add(address));
        layOut(view);
        List<Node> emojis = List.copyOf(view.lookupAll("." + EMOJI));
        Node linked = emojis.get(0);

        assertEquals(Cursor.HAND, linked.getCursor());
        assertEquals("https://example.com/start", tooltip(linked).getText());
        Bounds bounds = sceneBounds(linked);
        Point2D corner = new Point2D(bounds.getMinX() + 1, bounds.getMinY() + 1);
        assertSame(linked, pickAt(view, corner), "the pointer meets the emoji, not a shape of it, also at its corner");
        click(linked, false);
        click(emojis.get(1), true);
        assertEquals(List.of(), followed, "a drag and an emoji outside the link follow nothing");
        click(linked, true);
        assertEquals(List.of("https://example.com/start"), followed);
    }

    @Test
    @DisplayName("a copied text holds each emoji as it was written, with its variation selector and skin tone")
    void copiedAsWritten() {
        String written = "Love \u2764 and \u2764\uFE0F, \uD83D\uDC4D\uD83C\uDFFD!";
        MarkdownView view = new MarkdownView(written);
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();
        assertEquals(3, paragraph.lookupAll("." + EMOJI).size());

        // The flow's positions: "Love " 0 to 4, the heart 5, " and " 6 to 10, the heart 11, ", " 12 and 13, the thumb
        // 14, "!" 15.
        Bounds first = sceneCharacterBounds(paragraph, 0);
        Bounds last = sceneCharacterBounds(paragraph, 15);
        drag(paragraph, new Point2D(first.getMinX(), first.getCenterY()),
                new Point2D(last.getMaxX() + 5, last.getCenterY()));
        shortcut(view, KeyCode.C);
        drag(paragraph, textPoint(paragraph, 6), textPoint(paragraph, 15));
        shortcut(view, KeyCode.C);

        assertEquals(List.of(written, " and \u2764\uFE0F, \uD83D\uDC4D\uD83C\uDFFD"), copied);
    }

    @Test
    @DisplayName("a new version of the text keeps an unchanged paragraph with emojis")
    void keptInANewVersion() {
        MarkdownView view = layOut(new MarkdownView("Go " + ROCKET + "\n\nOne"));
        TextFlow paragraph = paragraphs(view).getFirst();

        view.updateMarkdown("Go " + ROCKET + "\n\nTwo");
        relayOut(view);

        assertSame(paragraph, paragraphs(view).getFirst());
        view.updateMarkdown("Go " + SMILE + "\n\nTwo");
        relayOut(view);
        assertEquals("slightly smiling face", emoji(paragraphs(view).getFirst()).getAccessibleText());
    }

    @Test
    @DisplayName("a drawing that cannot be read leaves the character in the text, is read once and warned about once")
    void brokenDrawing() {
        List<String> read = new ArrayList<>();
        RecordingLogger logger = new RecordingLogger();
        MarkdownView view = new MarkdownView();
        view.setEmojiDrawings(new EmojiDrawings(file -> {
            read.add(file);
            return new ByteArrayInputStream("<svg".getBytes(StandardCharsets.UTF_8));
        }, logger));
        List<String> copied = recordCopies(view);
        view.setMarkdown("Go " + ROCKET + " now\n\n[" + ROCKET + "](https://example.com)");
        layOut(view);

        TextFlow paragraph = paragraphs(view).getFirst();
        assertNull(view.lookup("." + EMOJI), "no drawing");
        assertEquals("Go " + ROCKET + " now", runs(paragraph));
        assertEquals(List.of("1f680.svg"), read, "read once");
        assertEquals(1, logger.records.size(), "warned once");
        assertEquals(Level.WARN, logger.records.getFirst().level());
        assertTrue(logger.records.getFirst().message().contains("1f680.svg"), logger.records.getFirst().message());
        drag(paragraph, textPoint(paragraph, 0), textPoint(paragraph, 6));
        shortcut(view, KeyCode.C);
        assertEquals(List.of("Go " + ROCKET + " "), copied);
    }

    // --- Helpers ---------------------------------------------------------------------------------------------------

    /**
     * The children a text flow lays out as its text: runs and embedded nodes, not the layers of the selection and the
     * search.
     */
    private static List<Node> managedChildren(TextFlow flow) {
        return flow.getChildren().stream().filter(Node::isManaged).toList();
    }

    /**
     * The one emoji of a flow.
     */
    private static Node emoji(TextFlow flow) {
        List<Node> emojis = managedChildren(flow).stream().filter(node -> node.getStyleClass().contains(EMOJI))
                .toList();
        assertEquals(1, emojis.size(), () -> "one emoji: " + flow.getChildren());
        return emojis.getFirst();
    }

    /**
     * Where an emoji's drawing shows in the scene: the box around its shapes, which may reach over the node.
     */
    private static Bounds drawn(Node emoji) {
        BoundingBox drawn = null;
        for (Shape shape : shapes(emoji)) {
            Bounds bounds = shape.localToScene(shape.getBoundsInLocal());
            drawn = drawn == null ? new BoundingBox(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(),
                    bounds.getHeight()) : union(drawn, bounds);
        }
        return drawn;
    }

    private static BoundingBox union(Bounds one, Bounds other) {
        double left = Math.min(one.getMinX(), other.getMinX());
        double top = Math.min(one.getMinY(), other.getMinY());
        return new BoundingBox(left, top, Math.max(one.getMaxX(), other.getMaxX()) - left,
                Math.max(one.getMaxY(), other.getMaxY()) - top);
    }

    private static List<Shape> shapes(Node emoji) {
        List<Shape> shapes = new ArrayList<>();
        for (Node node : emoji.lookupAll("*")) {
            if (node instanceof Shape shape) {
                shapes.add(shape);
            }
        }
        assertFalse(shapes.isEmpty(), "the emoji has a drawing");
        return shapes;
    }

    private static List<Paint> colors(Node emoji) {
        return shapes(emoji).stream().map(Shape::getFill).toList();
    }

    /**
     * The text of a flow's runs.
     */
    private static String runs(TextFlow flow) {
        StringBuilder text = new StringBuilder();
        for (Node child : managedChildren(flow)) {
            text.append(((Text) child).getText());
        }
        return text.toString();
    }

    /**
     * Fires a click of the primary button at a node's middle.
     *
     * @param still whether the pointer stayed where it was pressed
     */
    private static void click(Node node, boolean still) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_CLICKED, x, y, x, y, MouseButton.PRIMARY, 1, false,
                false, false, false, true, false, false, false, false, still, null));
    }

    /**
     * The tooltip installed on a node: {@code Tooltip.install} keeps it in the node's properties under this key, the
     * one place JavaFX keeps it.
     */
    private static Tooltip tooltip(Node node) {
        return (Tooltip) node.getProperties().get("javafx.scene.control.Tooltip");
    }
}
