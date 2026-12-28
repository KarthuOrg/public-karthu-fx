package org.karthu.fx.markdown;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Path;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.drag;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.onFxThread;
import static org.karthu.fx.markdown.MarkdownTestSupport.paragraphs;
import static org.karthu.fx.markdown.MarkdownTestSupport.recordCopies;
import static org.karthu.fx.markdown.MarkdownTestSupport.relayOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneCharacterBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.shortcut;
import static org.karthu.fx.markdown.MarkdownTestSupport.textPoint;

/**
 * Selecting and searching over emojis, seen from outside: an emoji is one character of its line, which a selection
 * takes whole and highlights, and which the search reads as the character it was written as.
 *
 * <p>The view sits in a themed scene that is never shown, and its copies go to a recorder. What lies over what is read
 * from a picture of the scene.
 */
class MarkdownViewEmojiSelectionTest {

    private static final String EMOJI = ".markdown-emoji";

    private static final String ROCKET = "\uD83D\uDE80";
    private static final String SMILE = "\uD83D\uDE42";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    @AfterEach
    void darkAgain() {
        ThemeManager.setAppearance(Appearance.DARK);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("a selected emoji lies on the selection's highlight, which runs through without a gap, and shows it"
            + " over its drawing, see-through; a plain click takes both away")
    @EnumSource(value = Appearance.class, names = {"DARK", "LIGHT"})
    void highlighted(Appearance appearance) throws Exception {
        ThemeManager.setAppearance(appearance);
        MarkdownView view = layOut(new MarkdownView("Go " + SMILE + " now"));
        TextFlow paragraph = paragraphs(view).getFirst();
        Bounds emoji = sceneBounds(view.lookup(EMOJI));
        Color face = pixel(view, cheek(emoji));

        drag(paragraph, textPoint(paragraph, 1), textPoint(paragraph, 6));
        relayOut(view);

        List<Path> highlights = highlights(paragraph, "markdown-selection");
        Color selection = (Color) highlights.getFirst().getFill();
        assertClose(selection, pixel(view, corner(emoji)), "the highlight behind the emoji");
        assertClose(selection, pixel(view, new Point2D(emoji.getMinX() - 1, emoji.getMinY() + 1)), "just before it");
        assertClose(selection, pixel(view, new Point2D(emoji.getMaxX() + 1, emoji.getMinY() + 1)), "just after it");
        assertClose(face.interpolate(selection, 0.5), pixel(view, cheek(emoji)), "the highlight over the drawing");

        clicks(paragraph, textPoint(paragraph, 0), 1);
        relayOut(view);
        assertEquals(List.of(), highlights(paragraph, "markdown-selection"), "no highlight");
        assertClose(face, pixel(view, cheek(emoji)), "the drawing as before");
    }

    @Test
    @DisplayName("a drag that ends on an emoji takes it whole or leaves it out, never half of it")
    void takenWhole() {
        String thumb = "\uD83D\uDC4D\uD83C\uDFFD";
        MarkdownView view = new MarkdownView("Go " + thumb + " now");
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();
        Bounds emoji = sceneBounds(view.lookup(EMOJI));

        for (double share : List.of(0.1, 0.4, 0.6, 0.9)) {
            drag(paragraph, textPoint(paragraph, 0),
                    new Point2D(emoji.getMinX() + share * emoji.getWidth(), emoji.getCenterY()));
            shortcut(view, KeyCode.C);
        }

        assertEquals(List.of("Go ", "Go ", "Go " + thumb, "Go " + thumb), copied);
    }

    @Test
    @DisplayName("a double click on an emoji selects it alone, also beside a word or another emoji; one on the word"
            + " beside it selects the word, and a triple click the paragraph")
    void doubleClick() {
        MarkdownView view = new MarkdownView("Go" + ROCKET + SMILE + "now " + ROCKET + " (ok).");
        List<String> copied = recordCopies(view);
        layOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        // The flow's positions: "Go" 0 and 1, the rocket 2, the face 3, "now " 4 to 7, the rocket 8, " (ok)." from 9.
        for (int position : List.of(2, 3, 8, 1, 4, 11)) {
            clicks(paragraph, textPoint(paragraph, position), 2);
            shortcut(view, KeyCode.C);
        }
        clicks(paragraph, textPoint(paragraph, 2), 3);
        shortcut(view, KeyCode.C);

        assertEquals(List.of(ROCKET, SMILE, ROCKET, "Go", "now", "ok",
                "Go" + ROCKET + SMILE + "now " + ROCKET + " (ok)."), copied);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("the marks of the search lie behind the emojis of a match, the current one and the others, and leave"
            + " the drawings as they are")
    @EnumSource(value = Appearance.class, names = {"DARK", "LIGHT"})
    void marked(Appearance appearance) throws Exception {
        ThemeManager.setAppearance(appearance);
        MarkdownView view = layOut(new MarkdownView("Go " + SMILE + " now, go " + SMILE + " now, " + SMILE));
        TextFlow paragraph = paragraphs(view).getFirst();
        List<Bounds> emojis = view.lookupAll(EMOJI).stream().map(MarkdownTestSupport::sceneBounds).toList();
        Color empty = pixel(view, corner(emojis.getFirst()));
        Color face = pixel(view, cheek(emojis.getFirst()));

        view.setSearchText("go " + SMILE + " now");
        relayOut(view);

        assertEquals(2, view.getSearchMatchCount());
        Color current = (Color) highlights(paragraph, "markdown-search-current").getFirst().getFill();
        Color other = (Color) highlights(paragraph, "markdown-search-match").getFirst().getFill();
        List<Color> behind = List.of(current, other, empty);
        for (int i = 0; i < behind.size(); i++) {
            String which = "emoji " + i;
            assertClose(behind.get(i), pixel(view, corner(emojis.get(i))), which + ", what lies behind it");
            assertClose(face, pixel(view, cheek(emojis.get(i))), which + ", its drawing");
        }
    }

    @Test
    @DisplayName("a match may start at, end at and run across an emoji, and its mark reaches from its first to its last"
            + " character")
    void matchesBesideAnEmoji() {
        MarkdownView view = layOut(new MarkdownView("all done " + ROCKET + " now, ![x](x.png) " + ROCKET + "**bold**"));
        TextFlow paragraph = paragraphs(view).getFirst();

        // The flow's positions: "all done " 0 to 8, the rocket 9, " now, " 10 to 15, the image 16, " " 17, the rocket
        // 18, "bold" 19 to 22.
        assertMarks(view, paragraph, "done " + ROCKET, 4, 10);
        assertMarks(view, paragraph, "done " + ROCKET + " now", 4, 14);
        assertMarks(view, paragraph, ROCKET + " now", 9, 14);
        assertMarks(view, paragraph, "now", 11, 14);
        assertMarks(view, paragraph, ROCKET + "bold", 18, 23);
        assertMarks(view, paragraph, "bold", 19, 23);
        view.setSearchText("now, " + ROCKET);
        assertEquals(0, view.getSearchMatchCount(), "an image ends the text");
    }

    @Test
    @DisplayName("the plain character finds an emoji with its variation selector and its skin tone too, also in the"
            + " middle of a search, and the mark covers it whole; neither of them in the search changes anything")
    void plainCharacter() {
        MarkdownView view = layOut(new MarkdownView("a \u2764 b \u2764\uFE0F c \uD83D\uDC4D d "
                + "\uD83D\uDC4D\uD83C\uDFFD e"));
        TextFlow paragraph = paragraphs(view).getFirst();

        for (String heart : List.of("\u2764", "\u2764\uFE0F")) {
            assertMarks(view, paragraph, heart, 2, 3, 6, 7);
        }
        for (String thumb : List.of("\uD83D\uDC4D", "\uD83D\uDC4D\uD83C\uDFFD", "\uD83D\uDC4D\uD83C\uDFFB")) {
            assertMarks(view, paragraph, thumb, 10, 11, 14, 15);
            assertMarks(view, paragraph, "d " + thumb + " e", 12, 17);
            assertMarks(view, paragraph, thumb + " e", 14, 17);
        }
        assertMarks(view, paragraph, "b \u2764 c", 4, 9);
        assertMarks(view, paragraph, "\uD83C\uDFFD");
    }

    @Test
    @DisplayName("the highlight of a selection and the marks stay on their emojis when the text wraps anew and at"
            + " another zoom, with the layout alone")
    void followWrapAndZoom() throws Exception {
        String words = "some words before it ".repeat(4);
        MarkdownView view = layOut(new MarkdownView(words + SMILE + " and after " + SMILE + "."), 700);
        TextFlow paragraph = paragraphs(view).getFirst();
        view.setSearchText(SMILE);
        relayOut(view);
        Bounds before = sceneBounds(view.lookup(EMOJI));
        drag(paragraph, textPoint(paragraph, words.length() + 5), textPoint(paragraph, words.length() + 13));
        view.getScene().getRoot().layout();

        view.setMaxWidth(420);
        view.setZoom(1.5);
        view.getScene().getRoot().layout();

        List<Bounds> emojis = view.lookupAll(EMOJI).stream().map(MarkdownTestSupport::sceneBounds).toList();
        assertTrue(emojis.getFirst().getMinY() > before.getMinY() + before.getHeight(), "the text wrapped anew");
        Color mark = (Color) highlights(paragraph, "markdown-search-current").getFirst().getFill();
        assertClose(mark, pixel(view, corner(emojis.getFirst())), "the mark behind the first");
        Color selection = (Color) highlights(paragraph, "markdown-selection").getFirst().getFill();
        assertClose(selection, pixel(view, corner(emojis.getLast())), "the selection behind the last");
    }

    // --- Helpers ---------------------------------------------------------------------------------------------------

    /**
     * Where a face is empty: the disc leaves the corners of its square free.
     */
    private static Point2D corner(Bounds emoji) {
        return new Point2D(emoji.getMinX() + 1, emoji.getMinY() + 2);
    }

    /**
     * Where a face shows its yellow alone, between its eye and its edge.
     */
    private static Point2D cheek(Bounds emoji) {
        return new Point2D(emoji.getMinX() + emoji.getWidth() * 0.17, emoji.getCenterY());
    }

    /**
     * Searches for a text and asserts which positions of a flow are marked, the matches as pairs of a start and an end,
     * by the place of the marks.
     */
    private static void assertMarks(MarkdownView view, TextFlow flow, String search, int... positions) {
        // A new search goes on from the place of the one before.
        view.setSearchText(null);
        view.setSearchText(search);
        relayOut(view);
        assertEquals(positions.length / 2, view.getSearchMatchCount(), () -> "matches of " + search);
        for (int match = 0; match < positions.length / 2; match++) {
            Bounds first = sceneCharacterBounds(flow, positions[2 * match]);
            Bounds last = sceneCharacterBounds(flow, positions[2 * match + 1] - 1);
            Bounds mark = sceneBounds(highlights(flow, "markdown-search-current").getFirst());
            assertEquals(first.getMinX(), mark.getMinX(), 0.5, () -> "the mark's start for " + search);
            assertEquals(last.getMaxX(), mark.getMaxX(), 0.5, () -> "the mark's end for " + search);
            view.nextSearchMatch();
            relayOut(view);
        }
    }

    // --- Pictures and events -----------------------------------------------------------------------------------------

    /**
     * The shown highlights of a style class in a flow.
     */
    private static List<Path> highlights(TextFlow flow, String styleClass) {
        List<Path> shown = new ArrayList<>();
        for (Node node : flow.lookupAll("." + styleClass)) {
            if (isShown(node)) {
                shown.add((Path) node);
            }
        }
        return shown;
    }

    private static boolean isShown(Node node) {
        for (Node current = node; current != null; current = current.getParent()) {
            if (!current.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /**
     * The colour a view shows at a point of its scene, in a picture taken now.
     */
    private static Color pixel(MarkdownView view, Point2D scenePoint) throws Exception {
        WritableImage picture = onFxThread(() -> view.getScene().getRoot().snapshot(null, null));
        PixelReader pixels = picture.getPixelReader();
        return pixels.getColor((int) scenePoint.getX(), (int) scenePoint.getY());
    }

    private static void assertClose(Color expected, Color actual, String what) {
        double distance = Math.max(Math.abs(expected.getRed() - actual.getRed()),
                Math.max(Math.abs(expected.getGreen() - actual.getGreen()),
                        Math.abs(expected.getBlue() - actual.getBlue())));
        assertTrue(distance < 0.04, () -> what + ": expected " + expected + " but was " + actual);
    }

    private static void clicks(Node node, Point2D at, int count) {
        for (int click = 1; click <= count; click++) {
            Event.fireEvent(node, mouse(MouseEvent.MOUSE_PRESSED, at, click));
            Event.fireEvent(node, mouse(MouseEvent.MOUSE_RELEASED, at, click));
            Event.fireEvent(node, mouse(MouseEvent.MOUSE_CLICKED, at, click));
        }
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, Point2D at, int clickCount) {
        return new MouseEvent(type, at.getX(), at.getY(), at.getX(), at.getY(), MouseButton.PRIMARY, clickCount, false,
                false, false, false, true, false, false, false, false, true, null);
    }
}
