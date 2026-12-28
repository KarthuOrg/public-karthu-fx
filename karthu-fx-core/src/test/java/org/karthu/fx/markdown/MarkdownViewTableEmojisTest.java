package org.karthu.fx.markdown;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.MAC;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.onFxThread;
import static org.karthu.fx.markdown.MarkdownTestSupport.recordCopies;
import static org.karthu.fx.markdown.MarkdownTestSupport.relayOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneCharacterBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.viewWithImages;

/**
 * The emojis in the tables of the Markdown view, seen from outside: a header and a cell show an emoji as a drawing in
 * their text, the columns make room for it, and it sorts, copies and is found as the character it was written as.
 *
 * <p>The view sits in a themed scene that is never shown. Widths are compared with a table without the emoji, never
 * with a number of pixels, which depends on the system's fonts.
 */
class MarkdownViewTableEmojisTest {

    private static final String EMOJI = "markdown-emoji";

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

    @Test
    @DisplayName("a header and a cell show an emoji as a drawing between their runs, beside bold text, a link and an"
            + " image too")
    void drawnInHeadersAndCells() {
        MarkdownView view = viewWithImages(Map.of(), 1.0);
        view.setMarkdown("| State " + ROCKET + " | " + SMILE + " |\n|---|---|\n"
                + "| on " + ROCKET + " time | **b " + ROCKET + "** [l " + SMILE + "](https://x.example) ![alt](a.png) "
                + SMILE + " |");
        layOut(view);
        TableView<?> table = table(view);

        assertEquals(List.of("State ", "emoji"), parts(headerFlow(table, 0)));
        assertEquals(List.of("emoji"), parts(headerFlow(table, 1)));
        assertEquals(List.of("on ", "emoji", " time"), parts(cellFlow(table, 0, 0)));
        assertEquals(List.of("b ", "emoji", " ", "l ", "emoji", " ", "icon", "\u00A0alt", " ", "emoji"),
                parts(cellFlow(table, 0, 1)));
    }

    @Test
    @DisplayName("a column at its narrowest keeps a word whole with the emojis that touch it: it is wider by them than"
            + " without, and the cell keeps its line")
    void narrowestColumn() {
        // A word wider than the view leaves every column its narrowest width.
        String table = "| K | Meaning |\n|---|---|\n| %s | " + "unbreakable".repeat(12) + " |";
        TableView<?> plain = table(layOut(new MarkdownView(table.formatted("abcdef")), 420));
        double line = cellFlow(plain, 0, 0).prefHeight(-1);

        for (String word : List.of("abc" + ROCKET + "def", "**abc**" + ROCKET + "def", ROCKET + "abcdef",
                "abcdef" + ROCKET, "x abc" + ROCKET + "def y")) {
            TableView<?> narrow = table(layOut(new MarkdownView(table.formatted(word)), 420));
            TextFlow flow = cellFlow(narrow, 0, 0);
            double emoji = emojiWidth(flow);
            assertTrue(emoji > 0, word);
            double lines = word.startsWith("x") ? 3 : 1;
            assertEquals(lines * line, flow.prefHeight(-1), lines, () -> "lines of " + word);
            // Its width without the emoji, in the same bold letters, which are wider than others in many fonts.
            TableView<?> without = table(layOut(new MarkdownView(table.formatted(word.replace(ROCKET, ""))), 420));
            assertEquals(without.getColumns().get(0).getWidth() + emoji, narrow.getColumns().get(0).getWidth(), 1.5,
                    () -> "the column of " + word);
        }
    }

    @Test
    @DisplayName("a column of emojis alone is as wide as they are and its rows no higher than a line of text, and both"
            + " follow the font when it changes")
    void emojisAlone() {
        String table = "| K | Meaning |\n|---|---|\n| " + ROCKET + SMILE + ROCKET + " | " + "unbreakable".repeat(12)
                + " |\n| i | x |";
        MarkdownView view = layOut(new MarkdownView(table), 420);

        for (double fontSize : List.of(13.0, 26.0, 13.0)) {
            view.getScene().getStylesheets().removeIf(sheet -> sheet.startsWith("data:"));
            view.getScene().getStylesheets().add("data:text/css,.markdown-view .markdown-table .table-cell"
                    + "{-fx-font-size:" + fontSize + "px}");
            relayOut(view);
            TextFlow emojis = cellFlow(table(view), 0, 0);
            assertEquals(fontSize * 17 / 13, emojiWidth(emojis), 1, "the emoji's size");
            double chrome = 2 * (sceneBounds(emojis).getMinX() - sceneBounds(table(view)).getMinX());
            assertEquals(3 * emojiWidth(emojis) + chrome, table(view).getColumns().get(0).getWidth(), 3,
                    () -> "the column at font size " + fontSize);
            double line = cellFlow(table(view), 1, 0).prefHeight(-1);
            assertTrue(emojis.prefHeight(-1) <= line + 1 && emojis.prefHeight(-1) > line / 2,
                    () -> emojis.prefHeight(-1) + " beside a line of " + line + " at font size " + fontSize);
        }
    }

    @Test
    @DisplayName("a match in a cell and in a header may start at, end at and run across an emoji, and its mark covers"
            + " it; a row never drawn is searched too")
    void found() {
        String filler = "| x | y |\n".repeat(300);
        MarkdownView view = layOut(new MarkdownView("| go " + ROCKET + " now | b |\n|---|---|\n| ![go](a.png) go "
                + ROCKET + " now " + ROCKET + " | c |\n" + filler + "| so far, go " + ROCKET + " now | d |"));
        TableView<?> table = table(view);

        // The header's positions: "go " 0 to 2, the rocket 3, " now" 4 to 7. The cell's: the icon 0, "\u00A0go" 1 to 3,
        // " go " 4 to 7, the rocket 8, " now " 9 to 13, the rocket 14.
        for (String search : List.of("go " + ROCKET + " now", "go " + ROCKET, ROCKET + " now", "now")) {
            view.setSearchText(search);
            relayOut(view);
            assertEquals(3, view.getSearchMatchCount(), () -> "matches of " + search);
            int from = search.startsWith("go") ? 0 : search.startsWith("now") ? 5 : 3;
            int to = search.endsWith("now") ? 8 : 4;
            assertMark(headerFlow(table, 0), from, to, search);
            assertMark(cellFlow(table, 0, 0), from + 5, to + 5, search);
        }
        view.setSearchText("now " + ROCKET);
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount(), "at the cell's end");
        assertMark(cellFlow(table, 0, 0), 10, 15, "now and the rocket");
        view.setSearchText("far, go " + ROCKET + " now");
        assertEquals(1, view.getSearchMatchCount(), "in the last row, which was never drawn");
    }

    @Test
    @DisplayName("a column sorts by its cells' characters, emojis among them, and a copied cell and a copied table hold"
            + " them as written")
    void sortedAndCopied() {
        String thumb = "\uD83D\uDC4D\uD83C\uDFFD";
        MarkdownView view = new MarkdownView("| State " + ROCKET + " | N |\n|---|---|\n| " + ROCKET + " b | 1 |\n| "
                + SMILE + " z | 2 |\n| a " + thumb + " | 3 |\n| " + ROCKET + " a | 4 |");
        List<String> copied = recordCopies(view);
        layOut(view);
        TableView<?> table = table(view);

        sortBy(table, 0);
        relayOut(view);

        List<String> numbers = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            numbers.addAll(parts(cellFlow(table, row, 1)));
        }
        // The letter first, then the face, U+1F642, before the rockets, U+1F680, those by the letter after them.
        assertEquals(List.of("3", "2", "4", "1"), numbers);

        selectCell(table, 0, 0);
        Event.fireEvent(table, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C, false, !MAC, false, MAC));
        assertEquals(List.of("a " + thumb), copied);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("an emoji in a selected cell looks selected as one in selected text does: the selection's colour half"
            + " over its drawing, its marks of the search too")
    @EnumSource(value = Appearance.class, names = {"DARK", "LIGHT"})
    void selectedCell(Appearance appearance) throws Exception {
        ThemeManager.setAppearance(appearance);
        MarkdownView view = layOut(new MarkdownView("| A | B |\n|---|---|\n| go " + SMILE + " | " + SMILE + " |"));
        TableView<?> table = table(view);
        Bounds emoji = sceneBounds(cellFlow(table, 0, 0).lookup("." + EMOJI));
        // Between the eye and the edge of the face.
        Point2D cheek = new Point2D(emoji.getMinX() + emoji.getWidth() * 0.17, emoji.getCenterY());
        Color face = pixel(view, cheek);

        selectCell(table, 0, 0);
        relayOut(view);
        Color selection = pixel(view, new Point2D(emoji.getMinX() - 1, emoji.getMinY() + 1));
        assertClose(face.interpolate(selection, 0.5), pixel(view, cheek), "the drawing under the selection");

        view.setSearchText(SMILE);
        relayOut(view);
        assertClose(face.interpolate(selection, 0.5), pixel(view, cheek), "the drawing of a match under it");

        table.getSelectionModel().clearSelection();
        relayOut(view);
        assertClose(face, pixel(view, cheek), "the drawing on the mark of its match");
    }

    @Test
    @DisplayName("an emoji without a drawing shows in a cell without its variation selector, keycap and skin tone too,"
            + " and sorts, copies and is found as written")
    void outsideTheSet() {
        String sun = "\u2600\uFE0F";
        MarkdownView view = new MarkdownView("");
        // As on every system but macOS, whatever system runs the test.
        view.setSystemEmojisInColour(false);
        String hand = "\uD83D\uDC4B\uD83C\uDFFD";
        String one = "1\uFE0F\u20E3";
        view.setMarkdown("| A " + sun + " b |\n|---|\n| " + sun + " c d " + hand + one + " `" + one + "` e |");
        List<String> copied = recordCopies(view);
        layOut(view);
        TableView<?> table = table(view);

        assertEquals(List.of("A \u2600 b"), parts(headerFlow(table, 0)));
        assertEquals(List.of("\u2600 c d \uD83D\uDC4B1 ", "1", " e"), parts(cellFlow(table, 0, 0)));

        view.setSearchText(sun + " b");
        relayOut(view);
        assertEquals(1, view.getSearchMatchCount());
        assertMark(headerFlow(table, 0), 2, 5, "the header's sun");
        view.setSearchText("c");
        relayOut(view);
        assertMark(cellFlow(table, 0, 0), 2, 3, "what stands after a sun");
        view.setSearchText(hand + one);
        relayOut(view);
        assertMark(cellFlow(table, 0, 0), 6, 9, "a hand and a keycap");
        view.setSearchText("1 e");
        relayOut(view);
        assertMark(cellFlow(table, 0, 0), 10, 13, "a keycap in code and what stands after it");

        selectCell(table, 0, 0);
        Event.fireEvent(table, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C, false, !MAC, false, MAC));
        assertEquals(List.of(sun + " c d " + hand + one + " " + one + " e"), copied);
    }

    // --- The table's parts ------------------------------------------------------------------------------------------

    /**
     * What a flow shows in its order: the text of its runs, an emoji, the icon of an image.
     */
    private static List<String> parts(TextFlow flow) {
        List<String> parts = new ArrayList<>();
        for (Node child : flow.getChildren()) {
            if (child instanceof FontIcon) {
                parts.add("icon");
            } else if (child instanceof Text run) {
                parts.add(run.getText());
            } else if (child.getStyleClass().contains(EMOJI)) {
                parts.add("emoji");
            }
        }
        return parts;
    }

    /**
     * Asserts that a flow shows one mark of the search, from one of its positions to another.
     */
    private static void assertMark(TextFlow flow, int start, int end, String search) {
        List<Node> marks = new ArrayList<>();
        for (String styleClass : List.of("markdown-search-current", "markdown-search-match")) {
            for (Node mark : flow.lookupAll("." + styleClass)) {
                if (mark.getParent().isVisible() && mark.isVisible()) {
                    marks.add(mark);
                }
            }
        }
        assertEquals(1, marks.size(), () -> "marks of " + search);
        Bounds mark = sceneBounds(marks.getFirst());
        assertEquals(sceneCharacterBounds(flow, start).getMinX(), mark.getMinX(), 0.5, () -> "start of " + search);
        assertEquals(sceneCharacterBounds(flow, end - 1).getMaxX(), mark.getMaxX(), 0.5, () -> "end of " + search);
    }

    /**
     * The width of the one emoji of a flow in its line.
     */
    private static double emojiWidth(TextFlow flow) {
        return flow.lookup("." + EMOJI).getLayoutBounds().getWidth();
    }

    /**
     * The colour a view shows at a point of its scene, in a picture taken now.
     */
    private static Color pixel(MarkdownView view, Point2D scenePoint) throws Exception {
        WritableImage picture = onFxThread(() -> view.getScene().getRoot().snapshot(null, null));
        return picture.getPixelReader().getColor((int) scenePoint.getX(), (int) scenePoint.getY());
    }

    private static void assertClose(Color expected, Color actual, String what) {
        double distance = Math.max(Math.abs(expected.getRed() - actual.getRed()),
                Math.max(Math.abs(expected.getGreen() - actual.getGreen()),
                        Math.abs(expected.getBlue() - actual.getBlue())));
        assertTrue(distance < 0.04, () -> what + ": expected " + expected + " but was " + actual);
    }

    /**
     * Sorts a table by one column, as a click on the header does.
     */
    private static <S> void sortBy(TableView<S> table, int column) {
        TableColumn<S, ?> sorted = table.getColumns().get(column);
        sorted.setSortType(TableColumn.SortType.ASCENDING);
        table.getSortOrder().setAll(List.of(sorted));
    }

    /**
     * Selects a cell, as a click on it does, its row by its index in the shown order.
     */
    private static <S> void selectCell(TableView<S> table, int row, int column) {
        table.getSelectionModel().select(row, table.getColumns().get(column));
    }

    /**
     * The view's one table.
     */
    private static TableView<?> table(MarkdownView view) {
        List<Node> tables = new ArrayList<>(view.lookupAll(".markdown-table"));
        assertEquals(1, tables.size(), "tables");
        return (TableView<?>) tables.getFirst();
    }

    /**
     * The text flow of a column's header.
     */
    private static TextFlow headerFlow(TableView<?> table, int column) {
        return (TextFlow) table.getColumns().get(column).getGraphic();
    }

    /**
     * The text flow of a body cell, its row by its index in the shown order.
     */
    private static TextFlow cellFlow(TableView<?> table, int row, int column) {
        TableColumn<?, ?> tableColumn = table.getColumns().get(column);
        for (Node node : table.lookupAll(".table-row-cell")) {
            if (node instanceof TableRow<?> shown && shown.getIndex() == row && !shown.isEmpty()
                    && shown.isVisible()) {
                for (Node cellNode : shown.lookupAll(".table-cell")) {
                    if (cellNode instanceof TableCell<?, ?> cell && cell.getTableColumn() == tableColumn
                            && cell.getGraphic() instanceof TextFlow flow) {
                        return flow;
                    }
                }
            }
        }
        throw new AssertionError("no cell of column " + column + " in row " + row);
    }
}
