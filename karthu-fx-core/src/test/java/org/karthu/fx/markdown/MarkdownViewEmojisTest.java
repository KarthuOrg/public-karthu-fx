package org.karthu.fx.markdown;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Shape;
import javafx.scene.text.FontSmoothingType;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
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
import static org.karthu.fx.markdown.MarkdownTestSupport.scrollPane;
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

    /** Emojis outside the set: a hand in a skin tone, a key cap, one joined of two, a flag. */
    private static final String HAND = "\uD83D\uDC4B\uD83C\uDFFD";
    private static final String ONE = "1\uFE0F\u20E3";
    private static final String BURNING = "\u2764\uFE0F\u200D\uD83D\uDD25";
    private static final String FLAG = "\uD83C\uDDE8\uD83C\uDDED";
    private static final String IN_COLOUR = "The \u2600\uFE0F " + HAND + " " + ONE + " " + BURNING + " " + FLAG + FLAG
            + " \u2764\uFE0E ";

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
    @DisplayName("an emoji alone in its line stands as high in it as one beside text")
    void aloneInItsLine() {
        MarkdownView view = layOut(new MarkdownView("Text " + SMILE + "\n\n" + SMILE + "\n\n# Text " + SMILE + "\n\n# "
                + SMILE));
        List<TextFlow> flows = new ArrayList<>(paragraphs(view));
        flows.addAll(textFlows(view, ".markdown-heading"));

        for (int i = 0; i < flows.size(); i += 2) {
            TextFlow beside = flows.get(i);
            TextFlow alone = flows.get(i + 1);
            assertEquals(drawn(emoji(beside)).getMinY() - sceneBounds(beside).getMinY(),
                    drawn(emoji(alone)).getMinY() - sceneBounds(alone).getMinY(), 0.01);
        }
    }

    @Test
    @DisplayName("a line with an emoji is at most a pixel higher than one without, a wrapped one too")
    void lineKeepsItsHeight() {
        String words = "some words that wrap ".repeat(8);
        MarkdownView view = layOut(new MarkdownView("Plain\n\nWith " + ROCKET + "\n\n" + ROCKET + "\n\n" + words
                + "\n\n" + words + ROCKET));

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

    @Test
    @DisplayName("an emoji in code within a sentence is drawn at its place's size, right between the code around it,"
            + " and copies and is found as part of the code; a cell's code draws it too")
    void inlineCode() {
        MarkdownView view = new MarkdownView("Run `go " + ROCKET + "now` here\n\n| `a" + SMILE + "` |\n|---|");
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        List<Node> children = managedChildren(paragraph);
        assertEquals(List.of("Run ", "go ", "now", " here"), texts(paragraph));
        Node emoji = children.get(2);
        assertTrue(emoji.getStyleClass().contains(EMOJI), () -> "the emoji: " + children);
        assertTrue(children.get(1).getStyleClass().contains("markdown-code"), "code before it");
        assertTrue(children.get(3).getStyleClass().contains("markdown-code"), "code after it");
        double size = ((Text) children.get(1)).getFont().getSize() * 17 / 13;
        assertEquals(size, sceneBounds(emoji).getWidth(), 1, "its size");
        assertEquals(sceneBounds(children.get(1)).getMaxX(), sceneBounds(emoji).getMinX(), 0.5, "no gap before it");
        assertEquals(sceneBounds(emoji).getMaxX(), sceneBounds(children.get(3)).getMinX(), 0.5, "no gap after it");
        assertEquals(1, view.lookup(".markdown-table").lookupAll("." + EMOJI).size(), "the cell's code");

        drag(paragraph, textPoint(paragraph, 4), textPoint(paragraph, 11));
        shortcut(view, KeyCode.C);
        assertEquals(List.of("go " + ROCKET + "now"), copied);
        view.setSearchText("go " + ROCKET + "now here");
        assertEquals(1, view.getSearchMatchCount());
    }

    @Test
    @DisplayName("a typed smiley or a name in code stays text, and so does a joined emoji and one that asks for its"
            + " text form")
    void inlineCodeKeepsText() {
        String code = ":-) :rocket: \u2764\uFE0F\u200D\uD83D\uDD25 \u2764\uFE0E";
        MarkdownView view = layOut(new MarkdownView("`" + code + "`"));

        assertNull(view.lookup("." + EMOJI));
    }

    @Test
    @DisplayName("a code block draws no emoji: its code stays one text, coloured or not, and so does a source block's")
    void codeBlocks() {
        String code = "go " + ROCKET + " \u26A0\uFE0F";
        MarkdownView view = layOut(new MarkdownView("```\n" + code + "\n```\n\n```java\n// " + code + "\n```\n\n<p>"
                + code + "</p>"));

        assertNull(view.lookup("." + EMOJI));
        List<String> texts = new ArrayList<>();
        for (TextFlow flow : textFlows(view, ".markdown-block-content")) {
            texts.add(String.join("", texts(flow)));
        }
        assertEquals(List.of(code, "// " + code, "<p>" + code + "</p>"), texts);
    }

    @Test
    @DisplayName("an emoji without a drawing shows as the font has it, without the variation selector, which fonts draw"
            + " as a box; copied, selected and found it is the character as written")
    void outsideTheSet() {
        String sun = "\u2600\uFE0F";
        String fox = "\uD83E\uDD8A";
        MarkdownView view = viewWithOutlines("The " + sun + " and " + sun + sun + " and a " + fox + ", `" + sun
                + "` too");
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        assertNull(view.lookup("." + EMOJI), "no drawing");
        Text run = (Text) managedChildren(paragraph).getFirst();
        assertEquals(FontSmoothingType.LCD, run.getFontSmoothingType(), "as smooth as any run");
        assertEquals("The \u2600 and \u2600\u2600 and a " + fox + ", \u2600 too", String.join("", texts(paragraph)));

        // Drawn: "The " 0 to 3, the sun 4, " and " 5 to 9, the suns 10 and 11, " and a " 12 to 18, the fox 19 and 20.
        int[][] selections = {{0, 4}, {0, 5}, {4, 5}, {5, 10}, {10, 11}, {4, 12}, {10, 21}};
        for (int[] selection : selections) {
            drag(paragraph, textPoint(paragraph, selection[0]), textPoint(paragraph, selection[1]));
            shortcut(view, KeyCode.C);
        }
        assertEquals(List.of("The ", "The " + sun, sun, " and ", sun, sun + " and " + sun + sun,
                sun + sun + " and a " + fox), copied);
        clicks(paragraph, textPoint(paragraph, 4), 2);
        shortcut(view, KeyCode.C);
        assertEquals(sun, copied.getLast(), "a double click");

        for (String search : List.of(sun, "\u2600")) {
            view.setSearchText(search);
            assertEquals(4, view.getSearchMatchCount(), "the suns");
        }
        view.setSearchText("the " + sun + " and " + sun);
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount());
        Bounds mark = sceneBounds(paragraph.lookup(".markdown-search-current"));
        assertEquals(sceneCharacterBounds(paragraph, 0).getMinX(), mark.getMinX(), 0.5);
        assertEquals(sceneCharacterBounds(paragraph, 10).getMaxX(), mark.getMaxX(), 0.5);
        view.setSearchText("and a " + fox);
        relayOut(view);
        assertEquals(sceneCharacterBounds(paragraph, 13).getMinX(),
                sceneBounds(paragraph.lookup(".markdown-search-current")).getMinX(), 0.5, "after the selectors");
    }

    @Test
    @DisplayName("the skin tone, the keycap's frame and the selector for the text form after an emoji without a drawing"
            + " are not drawn either, in a sentence and in code; copied, selected and found it is as written")
    void marksOutsideTheSet() {
        String hand = "\uD83D\uDC4B\uD83C\uDFFD";
        String one = "1\uFE0F\u20E3";
        String heart = "\u2764\uFE0E";
        MarkdownView view = viewWithOutlines(one + " Hi " + hand + hand + " or " + heart + ", `" + hand + one + "` ok");
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        assertNull(view.lookup("." + EMOJI), "no drawing");
        assertEquals("1 Hi \uD83D\uDC4B\uD83D\uDC4B or \u2764, \uD83D\uDC4B1 ok", String.join("", texts(paragraph)));

        // Drawn: the one 0, " Hi " 1 to 4, the hands 5 and 7, " or " 9 to 12, the heart 13, ", " 14 and 15, in code the
        // hand 16 and the one 18, " ok" from 19.
        int[][] selections = {{0, 1}, {1, 5}, {5, 7}, {7, 9}, {0, 9}, {9, 14}, {16, 18}, {18, 19}, {7, 19}};
        for (int[] selection : selections) {
            drag(paragraph, textPoint(paragraph, selection[0]), textPoint(paragraph, selection[1]));
            shortcut(view, KeyCode.C);
        }
        assertEquals(List.of(one, " Hi ", hand, hand, one + " Hi " + hand + hand, " or " + heart, hand, one,
                hand + " or " + heart + ", " + hand + one), copied);
        copied.clear();
        for (int[] character : new int[][]{{0, 1}, {5, 7}, {7, 9}, {13, 14}, {16, 18}, {18, 19}, {2, 3}}) {
            clicks(paragraph, within(paragraph, character[0], character[1], 0.5), 2);
            shortcut(view, KeyCode.C);
        }
        clicks(paragraph, textPoint(paragraph, 5), 3);
        shortcut(view, KeyCode.C);
        assertEquals(List.of(one, hand, hand, heart, hand, one, "Hi",
                one + " Hi " + hand + hand + " or " + heart + ", " + hand + one + " ok"), copied);

        assertMark(view, "1 hi " + hand, 0, 7);
        assertMark(view, hand + " or \u2764,", 7, 15);
        assertMark(view, "or " + heart, 10, 14);
        assertMark(view, one + " ok", 18, 22);
    }

    @Test
    @DisplayName("a skin tone and a keycap's frame that belong to no character before them show as written")
    void marksOnTheirOwn() {
        String tones = "\uD83C\uDFFB \uD83C\uDFFC\uD83C\uDFFD, (\uD83C\uDFFE) a\uD83C\uDFFF, \u20E3 or \uFE0F\u20E3";
        MarkdownView view = layOut(viewWithOutlines(tones));

        assertEquals(List.of(tones.replace("\uFE0F", "")), texts(paragraphs(view).getFirst()));
    }

    @Test
    @DisplayName("where the system draws emojis in colour, on macOS, a text keeps all that belongs to its emojis")
    void outsideTheSetInColour() {
        TextFlow paragraph = paragraphs(layOut(viewInColour())).getFirst();

        assertEquals(List.of(IN_COLOUR), texts(paragraph));
        assertTrue(emoji(paragraph).isVisible(), "the drawings of the set are the same everywhere");
    }

    @Test
    @DisabledOnOs(value = OS.LINUX, disabledReason = "JavaFX counts an emoji as one character there where it has two, so"
            + " it finds another character than the one under the pointer after it")
    @DisplayName("where the system draws emojis in colour, on macOS, a double click takes an emoji whole")
    void outsideTheSetInColourTakenWhole() {
        MarkdownView view = viewInColour();
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        for (String character : List.of(HAND, ONE, BURNING, FLAG)) {
            int start = IN_COLOUR.indexOf(character);
            for (double share : List.of(0.2, 0.8)) {
                clicks(paragraph, within(paragraph, start, start + character.length(), share), 2);
                shortcut(view, KeyCode.C);
                assertEquals(character, copied.getLast(), "a double click at " + share);
            }
        }
    }

    /** A view on a system that draws emojis in colour, with a text of several outside the set and one of it. */
    private static MarkdownView viewInColour() {
        MarkdownView view = new MarkdownView("");
        view.setSystemEmojisInColour(true);
        view.setMarkdown(IN_COLOUR + ROCKET);
        return view;
    }

    @Test
    @DisplayName("an emoji joined from several never shows in halves: it stays one text without a drawing, in a"
            + " sentence, in code and in a cell")
    void joined() {
        String joined = "\u2764\uFE0F\u200D\uD83D\uDD25";
        MarkdownView view = viewWithOutlines("A " + joined + " and `" + joined + "`\n\n| " + joined + " |\n|---|");
        List<String> copied = recordCopies(view);
        layOut(view);

        assertNull(view.lookup("." + EMOJI));
        TextFlow paragraph = paragraphs(view).getFirst();
        assertEquals("A \u2764\u200D\uD83D\uDD25 and \u2764\u200D\uD83D\uDD25", String.join("", texts(paragraph)));
        clicks(paragraph, textPoint(paragraph, 0), 3);
        shortcut(view, KeyCode.C);
        assertEquals(List.of("A " + joined + " and " + joined), copied);

        // Drawn: "A " 0 and 1, the heart 2, the joiner 3, the fire 4 and 5.
        for (double share : List.of(0.2, 0.8)) {
            clicks(paragraph, within(paragraph, 2, 6, share), 2);
            shortcut(view, KeyCode.C);
            assertEquals(joined, copied.getLast(), "a double click at " + share);
        }
    }

    @Test
    @DisplayName("a mark right after an emoji stays in its line at every width: no line begins with it")
    void noLineBeginsWithAMark() {
        for (String mark : List.of(".", ",", "!", ")", "]", "\"", "\u201D", "\u00BB")) {
            String words = "Some words and one " + ROCKET;
            MarkdownView view = layOut(new MarkdownView(words + mark + " Then more of them."));
            TextFlow paragraph = paragraphs(view).getFirst();
            int emoji = words.length() - ROCKET.length();
            int wrapped = 0;
            // From where the emoji and the mark fit in one line, in every font.
            for (double width = 72; width <= MarkdownTestSupport.SCENE_WIDTH; width += 3) {
                view.setMaxWidth(width);
                relayOut(view);
                Bounds drawing = sceneCharacterBounds(paragraph, emoji);
                Bounds after = sceneCharacterBounds(paragraph, emoji + 1);
                String at = mark + " at " + width;
                assertTrue(after.getMinX() >= drawing.getMaxX() - 0.5 && after.getMinY() < drawing.getMaxY(),
                        () -> at + " in the next line");
                if (sceneCharacterBounds(paragraph, emoji - 2).getMaxY() <= drawing.getMinY() + 0.5) {
                    wrapped++;
                }
            }
            assertTrue(wrapped > 0, () -> "the emoji never began a line before " + mark);
        }
    }

    @Test
    @DisplayName("a typed smiley and a name show as their emojis and count as the character, copied and searched")
    void typed() {
        MarkdownView view = new MarkdownView("Hello :-)\n\nGo :rocket: now");
        List<String> copied = recordCopies(view);
        layOut(view);

        assertEquals("slightly smiling face", emoji(paragraphs(view).get(0)).getAccessibleText());
        assertEquals("rocket", emoji(paragraphs(view).get(1)).getAccessibleText());
        TextFlow first = paragraphs(view).getFirst();
        drag(first, textPoint(first, 0), textPoint(first, 1));
        shortcut(view, KeyCode.A);
        shortcut(view, KeyCode.C);
        // The menu shows in a window only, so its entries are built for the paragraph and the one is fired.
        view.prepareContextMenu(paragraphs(view).getFirst());
        scrollPane(view).getContextMenu().getItems().stream()
                .filter(entry -> view.getCopyMarkdownText().equals(entry.getText())).forEach(MenuItem::fire);
        assertEquals(List.of("Hello " + SMILE + "\n\nGo " + ROCKET + " now", "Hello :-)\n\nGo :rocket: now"), copied);
        view.setSearchText(ROCKET + " now");
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount());
        view.setSearchText(":-)");
        relayOut(view);
        assertEquals(0, view.getSearchMatchCount());
    }

    @Test
    @DisplayName("each kind of typed emoji can be switched off and on while the text shows; a character always shows")
    void switches() {
        MarkdownView view = layOut(new MarkdownView(":-) :rocket: " + ROCKET));
        assertTrue(view.isConvertSmileys(), "smileys by default");
        assertTrue(view.isConvertEmojiNames(), "names by default");
        assertEquals(List.of("slightly smiling face", "rocket", "rocket"), emojiNames(view));

        view.setConvertSmileys(false);
        relayOut(view);
        assertEquals(List.of("rocket", "rocket"), emojiNames(view));
        view.setConvertEmojiNames(false);
        relayOut(view);
        assertEquals(List.of("rocket"), emojiNames(view));
        view.setSearchText(":-) :rocket:");
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount(), "found as typed");
        view.convertSmileysProperty().set(true);
        view.convertEmojiNamesProperty().set(true);
        relayOut(view);
        assertEquals(List.of("slightly smiling face", "rocket", "rocket"), emojiNames(view));
        assertEquals(0, view.getSearchMatchCount(), "the search follows");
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
     * A view that treats the emojis without a drawing as on every system but macOS, whatever system runs the test.
     */
    private static MarkdownView viewWithOutlines(String markdown) {
        MarkdownView view = new MarkdownView("");
        view.setSystemEmojisInColour(false);
        view.setMarkdown(markdown);
        return view;
    }

    /**
     * Searches for a text and asserts that it is found once, marked from one position of the first paragraph to another.
     */
    private static void assertMark(MarkdownView view, String search, int start, int end) {
        view.setSearchText(search);
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount(), () -> "matches of " + search);
        TextFlow paragraph = paragraphs(view).getFirst();
        Bounds mark = sceneBounds(paragraph.lookup(".markdown-search-current"));
        assertEquals(sceneCharacterBounds(paragraph, start).getMinX(), mark.getMinX(), 0.5,
                () -> "the mark's start for " + search);
        assertEquals(sceneCharacterBounds(paragraph, end - 1).getMaxX(), mark.getMaxX(), 0.5,
                () -> "the mark's end for " + search);
    }

    /**
     * A point in what a flow shows from one of its positions to another: the fonts of one system draw an emoji joined
     * from several as one, those of another side by side.
     *
     * @param share how far from its left edge, 1 for the right one
     */
    private static Point2D within(TextFlow flow, int start, int end, double share) {
        double left = sceneCharacterBounds(flow, start).getMinX();
        Bounds last = sceneCharacterBounds(flow, end - 1);
        return new Point2D(left + share * (last.getMaxX() - left), last.getCenterY());
    }

    /**
     * Presses and releases the mouse at a scene point as often as a double or a triple click does.
     */
    private static void clicks(Node node, Point2D at, int count) {
        for (int click = 1; click <= count; click++) {
            for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED,
                    MouseEvent.MOUSE_CLICKED)) {
                Event.fireEvent(node, new MouseEvent(type, at.getX(), at.getY(), at.getX(), at.getY(),
                        MouseButton.PRIMARY, click, false, false, false, false, true, false, false, false, false, true,
                        null));
            }
        }
    }

    /**
     * The texts of a flow's runs, as they are drawn.
     */
    private static List<String> texts(TextFlow flow) {
        List<String> texts = new ArrayList<>();
        for (Node child : managedChildren(flow)) {
            if (child instanceof Text run) {
                texts.add(run.getText());
            }
        }
        return texts;
    }

    /**
     * The names of the emojis a view shows, from left to right, as a screen reader hears them.
     */
    private static List<String> emojiNames(MarkdownView view) {
        return managedChildren(paragraphs(view).getFirst()).stream()
                .filter(node -> node.getStyleClass().contains(EMOJI)).map(Node::getAccessibleText).toList();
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
