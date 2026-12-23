package org.karthu.fx.markdown;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.shape.Path;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.document;
import static org.karthu.fx.markdown.MarkdownTestSupport.fitted;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOutFitted;
import static org.karthu.fx.markdown.MarkdownTestSupport.longParagraphs;
import static org.karthu.fx.markdown.MarkdownTestSupport.paragraphs;
import static org.karthu.fx.markdown.MarkdownTestSupport.recordCopies;
import static org.karthu.fx.markdown.MarkdownTestSupport.relayOut;
import static org.karthu.fx.markdown.MarkdownTestSupport.sceneBounds;
import static org.karthu.fx.markdown.MarkdownTestSupport.scrollPane;
import static org.karthu.fx.markdown.MarkdownTestSupport.shortcut;

/**
 * The Markdown view's rendering of a new version of its text: it keeps the nodes of the blocks that did not change,
 * and shows what a new view of the new text shows, its nodes, their style, sizes and source lines, and the text a copy
 * of everything gives.
 *
 * <p>The view sits in a themed scene that is never shown; the tests apply CSS and lay it out themselves.
 */
class MarkdownViewNewVersionTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    // --- What a new version shows ------------------------------------------------------------------------------------

    /**
     * A document of every kind of block: a heading, paragraphs, a list with a nested list and a task list, an ordered
     * list, a quote with a list inside, code, a rule and a table.
     */
    private static final String DOCUMENT = """
            # Title

            First paragraph with *emphasis* and a [link](https://example.org).

            - one
            - two
              - two a
              - two b
            - three

            1. first
            2. second
            3. third

            - [ ] open task
            - [x] done task

            > A quote's first paragraph.
            >
            > A quote's second paragraph.
            >
            > - quoted item one
            > - quoted item two

            ```java
            int answer = 42;
            ```

            ---

            | Key | Value |
            |-----|-------|
            | a   | 1     |

            Last paragraph.
            """;

    /**
     * Versions of {@link #DOCUMENT}, each a change a new text may bring.
     */
    static Stream<Arguments> versions() {
        return Stream.of(
                Arguments.of("a character typed in a paragraph",
                        DOCUMENT.replace("First paragraph", "First paragraphs")),
                Arguments.of("a character typed in a nested item", DOCUMENT.replace("two b", "two bc")),
                Arguments.of("a line added at the top", "Added\n\n" + DOCUMENT),
                Arguments.of("blank lines added between blocks", DOCUMENT.replace("# Title\n", "# Title\n\n\n")),
                Arguments.of("a paragraph removed", DOCUMENT.replace("First paragraph with *emphasis* and a"
                        + " [link](https://example.org).\n\n", "")),
                Arguments.of("an item added at the top of the ordered list",
                        DOCUMENT.replace("1. first\n2. second", "1. zeroth\n2. first\n3. second")),
                Arguments.of("the ordered list counted from another number",
                        DOCUMENT.replace("1. first\n2. second\n3. third", "4. first\n5. second\n6. third")),
                Arguments.of("an item added at the end of a list", DOCUMENT.replace("- three\n", "- three\n- four\n")),
                Arguments.of("the list turned loose", DOCUMENT.replace("- one\n- two\n", "- one\n\n- two\n")),
                Arguments.of("a task done", DOCUMENT.replace("- [ ] open task", "- [x] open task")),
                Arguments.of("no task left", DOCUMENT.replace("- [ ] open task\n- [x] done task", "- open\n- done")),
                Arguments.of("an item's first paragraph changed, its nested list kept",
                        DOCUMENT.replace("- two\n  - two a", "- second\n  - two a")),
                Arguments.of("an item's nested list removed", DOCUMENT.replace("  - two a\n  - two b\n", "")),
                Arguments.of("a quote's second paragraph changed", DOCUMENT.replace("second paragraph.", "2nd one.")),
                Arguments.of("an item of the list in the quote changed",
                        DOCUMENT.replace("quoted item two", "quoted item 2")),
                Arguments.of("a paragraph moved into the quote", DOCUMENT.replace("Last paragraph.\n", "")
                        .replace("> A quote's first paragraph.", "> Last paragraph.\n>\n> A quote's first paragraph.")),
                Arguments.of("the code changed", DOCUMENT.replace("int answer = 42;", "int answer = 43;")),
                Arguments.of("the heading turned into a paragraph", DOCUMENT.replace("# Title", "Title")),
                Arguments.of("the bullet list turned ordered",
                        DOCUMENT.replace("- one\n- two\n  - two a\n  - two b\n- three",
                                "1. one\n2. two\n   - two a\n   - two b\n3. three")),
                Arguments.of("the table's cell changed", DOCUMENT.replace("| a   | 1     |", "| a   | 2     |")),
                Arguments.of("the blocks in another order", DOCUMENT.replace("```java\nint answer = 42;\n```\n\n---",
                        "---\n\n```java\nint answer = 42;\n```")),
                Arguments.of("a list's items in another order", DOCUMENT.replace("- one\n- two\n  - two a\n  - two b\n"
                        + "- three", "- three\n- one\n- two\n  - two a\n  - two b")),
                Arguments.of("everything removed", ""));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("versions")
    @DisplayName("a new text set shows what a new view of it shows")
    void setShowsWhatANewViewShows(String change, String version) {
        assertShowsWhatANewViewShows(MarkdownView::setMarkdown, version);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("versions")
    @DisplayName("a new version of the text shows what a new view of it shows")
    void updateShowsWhatANewViewShows(String change, String version) {
        assertShowsWhatANewViewShows(MarkdownView::updateMarkdown, version);
    }

    @Test
    @DisplayName("versions one after another, back to the first, show what a new view of each shows")
    void versionsOneAfterAnother() {
        MarkdownView view = layOut(new MarkdownView(DOCUMENT));
        List<String> texts = Stream.concat(versions().map(arguments -> (String) arguments.get()[1]),
                Stream.of(DOCUMENT)).toList();
        for (String text : texts) {
            view.setMarkdown(text);
            relayOut(view);
            assertSameAsNew(view, text);
        }
    }

    @Test
    @DisplayName("an empty text followed by a text shows what a new view of it shows")
    void fromEmpty() {
        MarkdownView view = layOut(new MarkdownView(""));

        view.setMarkdown(DOCUMENT);
        relayOut(view);

        assertSameAsNew(view, DOCUMENT);
    }

    private static void assertShowsWhatANewViewShows(BiConsumer<MarkdownView, String> set, String version) {
        MarkdownView view = layOut(new MarkdownView(DOCUMENT));

        set.accept(view, version);
        relayOut(view);

        assertSameAsNew(view, version);
    }

    /**
     * Asserts that a view shows what a new view of the text shows: the same nodes with the same style classes, states,
     * texts, sizes and source lines, and the same text copied of everything.
     */
    private static void assertSameAsNew(MarkdownView view, String text) {
        MarkdownView fresh = layOut(new MarkdownView(text));
        assertEquals(describe(fresh), describe(view), "the nodes");
        assertEquals(copyOfEverything(fresh), copyOfEverything(view), "the copied text");
    }

    private static List<String> copyOfEverything(MarkdownView view) {
        List<String> copied = recordCopies(view);
        // A view that showed nothing, or whose node with the focus went with the old text, has no focus to type in.
        document(view).requestFocus();
        shortcut(view, KeyCode.A);
        shortcut(view, KeyCode.C);
        return copied;
    }

    /**
     * The document's nodes, one line each, indented by depth: the node's class, style classes and states, its text,
     * its size, and the source lines of segments and list items. The layers of the selection and the search are left
     * out: a kept segment may have made its layers, which a new one makes on its first selection or match. So is the
     * inside of a table, which every version renders anew: JavaFX's table skin, whose header labels take another width
     * in a second layout pass than in the first, whatever the text. The layers are children of a segment's flow, so
     * the runs of a flow are described without the structural pseudo-classes, which the layers change.
     */
    private static String describe(MarkdownView view) {
        StringBuilder description = new StringBuilder();
        describe(document(view), 0, description);
        return description.toString();
    }

    private static void describe(Node node, int depth, StringBuilder description) {
        if (node instanceof HighlightLayer || node instanceof HighlightPath) {
            return;
        }
        description.append("  ".repeat(depth)).append(node.getClass().getSimpleName()).append(' ')
                .append(node.getStyleClass()).append(' ').append(states(node));
        if (node instanceof Text text) {
            description.append(" \"").append(text.getText()).append('"');
        }
        if (node instanceof Labeled labeled) {
            description.append(" \"").append(labeled.getText()).append('"');
        }
        description.append(String.format(Locale.ROOT, " %.1fx%.1f", node.getLayoutBounds().getWidth(),
                node.getLayoutBounds().getHeight()));
        if (node instanceof Segment segment) {
            double top = sceneBounds(node).getMinY();
            double bottom = sceneBounds(node).getMaxY();
            description.append(" lines ").append(segment.sourceLineAt(top + 1)).append('-')
                    .append(segment.sourceLineAt(bottom - 1));
        }
        if (node instanceof ListItemBox item) {
            description.append(" line ").append(item.sourceLine());
        }
        description.append('\n');
        if (node instanceof Parent parent && !(node instanceof TableBlock)) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                describe(child, depth + 1, description);
            }
        }
    }

    private static List<String> states(Node node) {
        return node.getPseudoClassStates().stream().map(Object::toString)
                .filter(state -> !(node.getParent() instanceof TextFlow) || !STRUCTURAL.contains(state)).toList();
    }

    private static final Set<String> STRUCTURAL = Set.of("first-child", "last-child", "only-child", "nth-child(even)",
            "nth-child(odd)");

    // --- What a new version keeps ------------------------------------------------------------------------------------

    @Test
    @DisplayName("a new text keeps the nodes of the blocks it did not change; a changed list keeps its box and rows")
    void unchangedBlocksKeepTheirNodes() {
        MarkdownView view = layOut(new MarkdownView(DOCUMENT));
        List<Node> blocks = List.copyOf(document(view).getChildrenUnmodifiable());
        Node list = view.lookup(".markdown-bullet-list");
        List<Node> rows = List.copyOf(((Parent) list).getChildrenUnmodifiable());
        Node nested = rows.get(1).lookup(".markdown-bullet-list");

        view.setMarkdown(DOCUMENT.replace("- one", "- won"));
        relayOut(view);

        List<Node> after = document(view).getChildrenUnmodifiable();
        assertEquals(blocks.size(), after.size());
        for (int i = 0; i < blocks.size(); i++) {
            if (!(blocks.get(i) instanceof TableBlock)) {
                assertSame(blocks.get(i), after.get(i), "block " + i);
            }
        }
        assertSame(list, after.get(2), "the list's box");
        List<Node> rowsAfter = ((Parent) list).getChildrenUnmodifiable();
        assertSame(rows.get(0), rowsAfter.get(0), "the changed item's row");
        assertSame(rows.get(1), rowsAfter.get(1), "the next item");
        assertSame(nested, rowsAfter.get(1).lookup(".markdown-bullet-list"), "its nested list");
        assertSame(rows.get(2), rowsAfter.get(2), "the last item");
        assertEquals("won", textOf(paragraphs(view).get(1)), "the changed item's text");
    }

    @Test
    @DisplayName("text added above keeps every block's nodes, their source lines moved")
    void linesAddedAbove() {
        MarkdownView view = layOut(new MarkdownView(DOCUMENT));
        List<Node> blocks = List.copyOf(document(view).getChildrenUnmodifiable());

        view.updateMarkdown("Added\n\nlines\n\n" + DOCUMENT);
        relayOut(view);

        List<Node> after = document(view).getChildrenUnmodifiable();
        assertEquals(blocks.size() + 2, after.size());
        for (int i = 0; i < blocks.size(); i++) {
            if (!(blocks.get(i) instanceof TableBlock)) {
                assertSame(blocks.get(i), after.get(i + 2), "block " + i);
            }
        }
        assertEquals(9, ((ListItemBox) view.lookup(".markdown-list-item")).sourceLine(), "the first item's line");
    }

    @Test
    @DisplayName("a table and an image are rendered anew though unchanged: a new text starts a table unsorted and"
            + " loads an image again")
    void tablesAndImagesRenderedAnew() {
        String text = "Text\n\n![picture](missing.png)\n\n| Key | Value |\n|---|---|\n| a | 1 |\n";
        MarkdownView view = layOut(new MarkdownView(text));
        Node table = view.lookup(".markdown-table");
        Node image = document(view).getChildrenUnmodifiable().get(1);
        Node paragraph = paragraphs(view).getFirst();

        view.setMarkdown(text.replace("Text", "Other text"));
        relayOut(view);

        assertNotSame(table, view.lookup(".markdown-table"), "the table");
        assertNotSame(image, document(view).getChildrenUnmodifiable().get(1), "the image");
        assertNotSame(paragraph, paragraphs(view).getFirst(), "the changed paragraph");
    }

    @Test
    @DisplayName("another setting renders every block anew")
    void settingRendersAnew() {
        MarkdownView view = layOut(new MarkdownView(DOCUMENT));
        Node paragraph = paragraphs(view).getFirst();

        view.setKeepLineBreaks(true);
        relayOut(view);

        assertNotSame(paragraph, paragraphs(view).getFirst());
    }

    @Test
    @DisplayName("a kept code block shows its lines from their start, as a new one does")
    void keptCodeBlockFromTheStart() {
        String text = "Text\n\n```\n" + "a very long line of code ".repeat(20) + "\n```\n";
        MarkdownView view = layOut(new MarkdownView(text));
        Node block = view.lookup(".markdown-code-block");
        ScrollPane scrollPane = (ScrollPane) block.lookup(".scroll-pane");
        scrollPane.setHvalue(scrollPane.getHmax());

        view.setMarkdown(text.replace("Text", "Other text"));
        relayOut(view);

        assertSame(block, view.lookup(".markdown-code-block"), "kept");
        assertEquals(scrollPane.getHmin(), scrollPane.getHvalue(), "scrolled back");
    }

    @Test
    @DisplayName("a kept paragraph does not keep the old search's marks")
    void keptParagraphWithoutOldMarks() {
        MarkdownView view = layOut(new MarkdownView("alpha one\n\nbeta two"));
        view.setSearchText("alpha");
        relayOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();
        assertTrue(showsMarks(paragraph), "marked before");

        view.setMarkdown("alpha one\n\nbeta three");
        view.setSearchText("");
        relayOut(view);

        assertSame(paragraph, paragraphs(view).getFirst(), "kept");
        assertTrue(!showsMarks(paragraph), "no marks after");
    }

    @Test
    @DisplayName("a new text that keeps every block shows the search's marks again")
    void marksWhenEveryBlockIsKept() {
        MarkdownView view = layOut(new MarkdownView("alpha one\n\nbeta two"));
        view.setSearchText("alpha");
        relayOut(view);
        TextFlow paragraph = paragraphs(view).getFirst();

        view.setMarkdown("alpha one \n\n\nbeta two");
        relayOut(view);

        assertSame(paragraph, paragraphs(view).getFirst(), "kept");
        assertTrue(showsMarks(paragraph), "marked");
    }

    @Test
    @DisplayName("in a view fitted to its content, a new text that keeps every block shows the search's marks again")
    void marksWhenEveryBlockIsKeptFitted() {
        MarkdownView view = layOutFitted(fitted("alpha one\n\nbeta two"));
        view.setSearchText("alpha");
        relayOut(view);

        view.setMarkdown("alpha one\n\n\nbeta two");
        relayOut(view);

        assertTrue(showsMarks(paragraphs(view).getFirst()), "marked");
    }

    @Test
    @DisplayName("after a new text that keeps every block, the next match scrolls into view")
    void nextMatchScrollsWhenEveryBlockIsKept() {
        String text = "alpha one\n\n" + longParagraphs(30) + "\n\nalpha two\n";
        MarkdownView view = layOut(new MarkdownView(text));
        view.setSearchText("alpha");
        relayOut(view);
        view.setMarkdown(text.replace("alpha one\n\n", "alpha one\n\n\n"));
        relayOut(view);

        view.nextSearchMatch();
        relayOut(view);

        assertEquals(1, view.getSearchMatchIndex());
        assertTrue(scrollPane(view).getVvalue() > scrollPane(view).getVmin(), "scrolled down to the second match");
    }

    private static boolean showsMarks(TextFlow flow) {
        for (Node node : flow.lookupAll(".markdown-search-match")) {
            if (node instanceof Path path && !path.getElements().isEmpty()) {
                return true;
            }
        }
        for (Node node : flow.lookupAll(".markdown-search-current")) {
            if (node instanceof Path path && !path.getElements().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static String textOf(TextFlow flow) {
        StringBuilder text = new StringBuilder();
        for (Node child : flow.getChildren()) {
            if (child instanceof Text run) {
                text.append(run.getText());
            }
        }
        return text.toString();
    }
}
