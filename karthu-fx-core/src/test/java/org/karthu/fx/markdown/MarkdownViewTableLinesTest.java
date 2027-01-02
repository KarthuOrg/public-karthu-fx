package org.karthu.fx.markdown;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.theme.InterfaceScale;
import org.karthu.fx.theme.ThemeManager;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.onFxThread;
import static org.karthu.fx.markdown.MarkdownTestSupport.relayOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.scrollPane;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneBounds;

/**
 * Where the lines of a table in the Markdown view lie: on whole pixels of the screen, whatever the document's zoom and
 * the interface's scale make of the table's own. The view sits in a themed scene that is never shown, whose pixels are
 * the screen's.
 */
class MarkdownViewTableLinesTest {

    private static final String DOCUMENT = """
            A line above the table.

            | Name | What it is for | How many |
            |:-----|:---------------|---------:|
            | An entry | a text that is long enough to wrap in its column | 12 |
            | Another | short | 3 |
            | The third | of some length | 4567 |

            > | In | a quote |
            > |----|---------|
            > | one | row |

            """ + "A paragraph below it.\n\n".repeat(30);

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    @AfterEach
    void resetInterfaceScale() {
        InterfaceScale.reset();
    }

    @ParameterizedTest(name = "interface {0}, zoom {1}")
    @CsvSource({"1.25, 1.0", "1.5, 1.0", "1.75, 1.0", "2.0, 1.0", "3.0, 1.0", "0.5, 1.0", "0.75, 1.0", "1.0, 1.25",
            "1.0, 1.1", "1.25, 1.5", "1.75, 0.9", "1.0, 1.0", "0.5, 2.0", "1.25, 0.8"})
    @DisplayName("every line of a table lies on a whole pixel of the screen, wherever the document is scrolled to, and"
            + " the cells stay under their headers")
    void linesLieOnWholePixels(double interfaceScale, double zoom) {
        MarkdownView view = new MarkdownView(DOCUMENT);
        layOut(view, 1000);
        relayOut(view);
        InterfaceScale.setScale(interfaceScale);
        view.setZoom(zoom);
        relayOut(view);

        assertLines(view, "at the top");
        for (double place : new double[]{0.0371, 0.0517, 0.0123}) {
            scrollPane(view).setVvalue(place);
            relayOut(view);
            assertLines(view, "scrolled to " + place);
        }
        assertEquals(0, view.lookupAll(".markdown-table .scroll-bar").stream().filter(Node::isVisible).count(),
                "no table scrolls by itself");
    }

    @ParameterizedTest(name = "fitted to its content {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("they stay there when only the scale changes and the view keeps its own width")
    void linesStayOnWholePixels(boolean fitted) {
        // Among four widths is one whose columns have the same room at every one of the scales.
        for (double width = 437; width < 441; width++) {
            InterfaceScale.reset();
            MarkdownView view = fitted ? MarkdownTestSupport.fitted(DOCUMENT) : new MarkdownView(DOCUMENT);
            view.setMaxWidth(width);
            if (!fitted) {
                view.setMinWidth(width);
            }
            // In a box that gives it its preferred height, in a scene with room for it at every scale.
            VBox box = new VBox(view);
            box.setFillWidth(false);
            ThemeManager.apply(new Scene(box, 1000, 4000));
            relayOut(view);
            for (double scale : new double[]{1.25, 1.5, 1.75, 1.5, 1.25, 1.0, 1.75}) {
                InterfaceScale.setScale(scale);
                relayOut(view);

                assertLines(view, "at " + scale + " and " + width);
            }
        }
    }

    @ParameterizedTest(name = "interface {0}, zoom {1}")
    @CsvSource({"1.25, 1.0", "1.5, 1.0", "1.75, 1.0", "2.0, 1.0", "1.0, 1.25", "1.5, 1.25"})
    @DisplayName("every line of a table and its frame show in the lines' full colour, as they do at 100 %")
    void linesShowInTheirColour(double interfaceScale, double zoom) throws Exception {
        MarkdownView view = new MarkdownView("| A | B |\n|---|---|\n| a | b |\n| c | d |\n");
        layOut(view, 1000);
        relayOut(view);
        Color line = onFxThread(() -> linesOf(view).getFirst());
        InterfaceScale.setScale(interfaceScale);
        view.setZoom(zoom);
        relayOut(view);
        relayOut(view);

        assertEquals(Collections.nCopies(8, line), onFxThread(() -> linesOf(view)),
                "the frame's left, right, upper and lower line, the header's, the two rows' and the first column's");
    }

    /**
     * The colours of the pixels the lines of a view's table lie on: the frame's left, right, upper and lower line, the
     * header's and the rows' lower ones, the first column's right one.
     */
    private static List<Color> linesOf(MarkdownView view) {
        Node table = view.lookup(".markdown-table");
        List<Bounds> headers = table.lookupAll(".column-header").stream()
                .filter(header -> ((TableColumnHeader) header).getTableColumn() != null)
                .map(MarkdownTestSupport::sceneBounds).sorted(Comparator.comparing(Bounds::getMinX)).toList();
        List<Bounds> rows = table.lookupAll(".table-row-cell").stream()
                .filter(row -> row.isVisible() && !((TableRow<?>) row).isEmpty())
                .map(MarkdownTestSupport::sceneBounds).sorted(Comparator.comparing(Bounds::getMinY)).toList();
        PixelReader shown = view.getScene().snapshot(null).getPixelReader();
        int left = (int) Math.round(headers.getFirst().getMinX());
        int right = (int) Math.round(headers.getLast().getMaxX());
        int top = (int) Math.round(headers.getFirst().getMinY());
        int bottom = (int) Math.round(rows.getLast().getMaxY());
        int middle = (int) Math.round(rows.getFirst().getMinY()) + 3;
        return List.of(shown.getColor(left - 1, middle), shown.getColor(right, middle),
                shown.getColor(left + 4, top - 1), shown.getColor(left + 4, bottom),
                shown.getColor(left + 4, (int) Math.round(headers.getFirst().getMaxY()) - 1),
                shown.getColor(left + 4, (int) Math.round(rows.getFirst().getMaxY()) - 1),
                shown.getColor(left + 4, bottom - 1),
                shown.getColor((int) Math.round(headers.getFirst().getMaxX()) - 1, middle));
    }

    private static void assertLines(MarkdownView view, String where) {
        List<Node> tables = view.lookupAll(".markdown-table").stream().toList();
        assertEquals(2, tables.size());
        for (Node node : tables) {
            TableView<?> table = (TableView<?>) node;
            List<Node> headers = table.lookupAll(".column-header").stream()
                    .filter(header -> ((TableColumnHeader) header).getTableColumn() != null)
                    .sorted(Comparator.comparing(header -> sceneBounds(header).getMinX())).toList();
            assertEquals(table.getColumns().size(), headers.size());
            Bounds inside = null;
            for (Node header : headers) {
                Bounds shown = sceneBounds(header);
                assertWhole(shown.getMinX(), where + ", a column's left edge");
                assertWhole(shown.getMaxX(), where + ", a column's right edge");
                assertWhole(shown.getMaxY(), where + ", the header's lower edge");
                inside = shown;
            }
            double bottom = inside.getMaxY();
            List<Node> rows = table.lookupAll(".table-row-cell").stream()
                    .filter(row -> row.isVisible() && !((TableRow<?>) row).isEmpty())
                    .sorted(Comparator.comparing(row -> sceneBounds(row).getMinY())).toList();
            assertEquals(table.getItems().size(), rows.size(), "every row shows");
            for (Node row : rows) {
                Bounds shown = sceneBounds(row);
                assertEquals(bottom, shown.getMinY(), 1e-3, where + ", a row below what is above it");
                assertWhole(shown.getMaxY(), where + ", a row's lower edge");
                bottom = shown.getMaxY();
                for (Node cell : row.lookupAll(".table-cell")) {
                    int column = table.getVisibleLeafColumns().indexOf(((TableCell<?, ?>) cell).getTableColumn());
                    Bounds header = sceneBounds(headers.get(column));
                    assertEquals(header.getMinX(), sceneBounds(cell).getMinX(), 1e-3, "a cell under its header");
                    assertEquals(header.getMaxX(), sceneBounds(cell).getMaxX(), 1e-3, "a cell under its header");
                }
            }
            Bounds frame = sceneBounds(table);
            double line = 1 * InterfaceScale.getScale() * view.getZoom();
            assertEquals(frame.getMaxX() - line, inside.getMaxX(), 1e-3, where + ", the columns end at the frame");
            assertEquals(frame.getMaxY() - line, bottom, 1e-3, where + ", the rows end at the frame");
            Bounds block = sceneBounds(table.getParent());
            assertTrue(frame.getMinX() >= block.getMinX() - 0.51 && frame.getMaxX() <= block.getMaxX() + 0.51
                    && frame.getMinY() >= block.getMinY() - 0.51 && frame.getMaxY() <= block.getMaxY() + 0.51,
                    () -> where + ", the table in its block: " + frame + " in " + block);
        }
    }

    private static void assertWhole(double pixels, String what) {
        // Bounds are floats in JavaFX: a whole pixel within their precision.
        assertEquals(Math.round(pixels), pixels, 1e-3, what);
    }
}
