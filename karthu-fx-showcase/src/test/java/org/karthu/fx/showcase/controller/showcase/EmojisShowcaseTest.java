package org.karthu.fx.showcase.controller.showcase;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.theme.ThemeManager;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The <i>Emojis</i> page, loaded from its FXML and laid out with the theme in a scene that is never shown, high enough
 * for the whole text: its first two tables hold every emoji of the library's list with its names and typed forms, so an
 * emoji that joins the list and not the page fails here, and below them the emojis show at work.
 */
class EmojisShowcaseTest {

    /** The list of the library's emojis. No API, so it is read as a file of the module. */
    private static final String LIST = "org/karthu/fx/markdown/emoji/emojis.txt";

    /** The page's text and the guide on the emojis; the tests run in the module's folder. */
    private static final Path PAGE = Path.of("src", "main", "resources", "org", "karthu", "fx", "showcase",
            "showcase", "emojis-sample.md");
    private static final Path GUIDE = Path.of("..", "docs", "emojis.md");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @Test
    @DisplayName("the tables of the faces and of the symbols hold every emoji of the library's list once, as a drawing,"
            + " with all its names and typed forms as text")
    void tablesHoldTheWholeSet() throws IOException {
        MarkdownView view = layOut();
        Map<String, List<String>> page = new LinkedHashMap<>();
        List<String> mistakes = new ArrayList<>();
        for (TableView<?> table : tables(view).subList(0, 2)) {
            for (List<String> row : rows(table)) {
                if (page.put(row.getFirst(), row.subList(1, row.size())) != null) {
                    mistakes.add("two rows show " + row.getFirst());
                }
            }
        }

        for (Listed emoji : listed()) {
            List<String> row = page.remove(emoji.shown());
            if (row == null) {
                mistakes.add(emoji.file() + " has no row: add one with " + texts(emoji.columns()));
            } else if (!row.equals(emoji.columns())) {
                mistakes.add("the row of " + emoji.file() + " has " + texts(row) + ", but emojis.txt has "
                        + texts(emoji.columns()));
            }
        }
        for (String emoji : page.keySet()) {
            mistakes.add("a row shows " + emoji + ", which emojis.txt does not have");
        }
        if (!mistakes.isEmpty()) {
            fail("the tables of emojis-sample.md do not match emojis.txt:\n" + String.join("\n", mistakes));
        }
    }

    @Test
    @DisplayName("docs/emojis.md lists the emojis in the same tables as the page")
    void guideListsTheSet() throws IOException {
        List<String> missing = tableLines(PAGE);
        List<String> surplus = tableLines(GUIDE);
        missing.removeAll(tableLines(GUIDE));
        surplus.removeAll(tableLines(PAGE));

        assertEquals(List.of(), missing, "rows of emojis-sample.md that docs/emojis.md lacks");
        assertEquals(List.of(), surplus, "rows of docs/emojis.md that emojis-sample.md lacks");
    }

    @Test
    @DisplayName("below the tables emojis show in sentences, a heading, a link, a table and code within a sentence; a"
            + " code block and an emoji outside the set keep their text")
    void emojisAtWork() throws IOException {
        MarkdownView view = layOut();

        assertEquals("Version 2.0 is out [tada]", shown(view.lookup(".markdown-heading-3")));
        String text = String.join("\n", view.lookupAll(".markdown-paragraph").stream()
                .map(EmojisShowcaseTest::shown).toList());
        for (String part : List.of("see you later [slightly smiling face]", "ship it [rocket]", "release notes [rocket]",
                "x<3", "echo \"done [rocket]\"", "\uD83E\uDD8A", ":fox_face:")) {
            assertTrue(text.contains(part), () -> part + " in\n" + text);
        }
        assertEquals(3, tables(view).size());
        assertEquals(List.of("[white check mark]", "[warning]", "[x]"),
                rows(tables(view).get(2)).stream().map(List::getFirst).toList());
        assertTrue(shown(view.lookup(".markdown-code-block")).contains(":-) :rocket: \uD83D\uDE80"));
    }

    // --- Helpers -------------------------------------------------------------------------------------

    /**
     * An emoji of the library's list.
     *
     * @param file    the file of its drawing
     * @param shown   what {@link #shown(Node)} gives for its drawing
     * @param columns what the other columns of its row show: its names and its typed forms
     */
    private record Listed(String file, String shown, List<String> columns) {}

    private static List<Listed> listed() throws IOException {
        List<Listed> emojis = new ArrayList<>();
        try (ModuleReader module = MarkdownView.class.getModule().getLayer().configuration()
                .findModule("org.karthu.fx").orElseThrow().reference().open();
                InputStream list = module.open(LIST).orElseThrow()) {
            for (String line : new String(list.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] columns = line.strip().split(" {2,}");
                String[] names = columns[1].split(" ");
                emojis.add(new Listed(columns[0], "[" + names[0].replace('_', ' ') + "]",
                        List.of(":" + String.join(": :", names) + ":", columns.length > 2 ? columns[2] : "")));
            }
        }
        return emojis;
    }

    /** The rows of the tables of the set in a Markdown text: a table's row that has names in its second column. */
    private static List<String> tableLines(Path markdown) throws IOException {
        List<String> lines = new ArrayList<>(Files.readAllLines(markdown));
        lines.removeIf(line -> !line.matches("\\| \\S+ \\| `:.*"));
        return lines;
    }

    /** The texts of a row for a message, without an empty cell. */
    private static String texts(List<String> columns) {
        return String.join(" and ", columns.stream().filter(column -> !column.isEmpty()).toList());
    }

    private static List<TableView<?>> tables(MarkdownView view) {
        List<TableView<?>> tables = new ArrayList<>();
        for (Node table : view.lookupAll(".markdown-table")) {
            tables.add(assertInstanceOf(TableView.class, table));
        }
        return tables;
    }

    /**
     * What a table's cells show, row by row.
     */
    private static List<List<String>> rows(TableView<?> table) {
        Map<Integer, List<String>> rows = new TreeMap<>();
        for (Node node : table.lookupAll(".table-row-cell")) {
            TableRow<?> row = assertInstanceOf(TableRow.class, node);
            if (!row.isEmpty()) {
                rows.put(row.getIndex(), row.getChildrenUnmodifiable().stream().filter(TableCell.class::isInstance)
                        .map(EmojisShowcaseTest::shown).toList());
            }
        }
        assertEquals(table.getItems().size(), rows.size(), "every row is laid out");
        return List.copyOf(rows.values());
    }

    /**
     * What a part of the view shows: its text, a drawing as its accessible text in brackets.
     */
    private static String shown(Node part) {
        StringBuilder shown = new StringBuilder();
        for (Node node : part.lookupAll("*")) {
            if (node instanceof Text run) {
                shown.append(run.getText());
            } else if (node.getStyleClass().contains("markdown-emoji")) {
                shown.append('[').append(node.getAccessibleText()).append(']');
            }
        }
        return shown.toString();
    }

    /** Loads the page and lays it out in the theme, in a scene that is never shown. */
    private static MarkdownView layOut() throws IOException {
        URL url = EmojisShowcaseTest.class.getResource("/org/karthu/fx/showcase/showcase/emojis-showcase.fxml");
        assertNotNull(url);
        Parent root = FXMLLoader.load(url);
        Scene scene = new Scene(root, 1200, 4000);
        ThemeManager.apply(scene);
        root.applyCss();
        root.layout();
        return assertInstanceOf(MarkdownView.class, root.lookup(".markdown-view"));
    }
}
