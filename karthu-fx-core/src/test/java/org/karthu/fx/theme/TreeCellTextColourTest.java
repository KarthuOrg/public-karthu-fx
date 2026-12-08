package org.karthu.fx.theme;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The text colours in the rows of a tree, seen from outside: the resolved fills of a themed tree in a scene that is
 * never shown. A cell's own text takes the theme's text colour, the selection's text colour on the selected row; a
 * label in the cell's graphic that sets its own text colour keeps it on every row, as an avatar's white initials and
 * an unread count in the accent colour do. The expected colours are the tokens' values in the style guide.
 */
class TreeCellTextColourTest {

    private static final Color DARK_TEXT = Color.web("#d6d9e6");
    private static final Color DARK_SELECTION_TEXT = Color.web("#eef1fb");
    private static final Color DARK_ACCENT = Color.web("#7b8cff");

    private static final Color LIGHT_TEXT = Color.web("#1F2230");
    private static final Color LIGHT_SELECTION_TEXT = Color.web("#1F2230");
    private static final Color LIGHT_ACCENT = Color.web("#2F6FD6");

    private static final PseudoClass HOVER = PseudoClass.getPseudoClass("hover");

    /** The application's own rules for the labels in its cells: initials in white, a count in the accent colour. */
    private static final String OWN_COLOURS = """
            .initials { -fx-text-fill: white; }
            .count { -fx-text-fill: -fx-accent-color; }
            """;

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

    @AfterEach
    void backToTheDefault() {
        ThemeManager.setAppearance(Appearance.DARK);
    }

    @Test
    @DisplayName("a cell's own text is in the text colour on a normal and a hovered row, in the selection's text colour"
            + " on the selected row, in Dark")
    void cellTextDark() {
        Rows rows = new Rows(Appearance.DARK);

        assertEquals(DARK_TEXT, rows.cellText(rows.normal()), "a normal row");
        assertEquals(DARK_TEXT, rows.cellText(rows.hovered()), "a hovered row");
        assertEquals(DARK_SELECTION_TEXT, rows.cellText(rows.selected()), "the selected row");
    }

    @Test
    @DisplayName("a cell's own text is in the text colour on a normal and a hovered row, in the selection's text colour"
            + " on the selected row, in Light")
    void cellTextLight() {
        Rows rows = new Rows(Appearance.LIGHT);

        assertEquals(LIGHT_TEXT, rows.cellText(rows.normal()), "a normal row");
        assertEquals(LIGHT_TEXT, rows.cellText(rows.hovered()), "a hovered row");
        assertEquals(LIGHT_SELECTION_TEXT, rows.cellText(rows.selected()), "the selected row");
    }

    @Test
    @DisplayName("a label in a cell keeps its own text colour on a normal, a hovered and the selected row, in Dark")
    void ownColourDark() {
        Rows rows = new Rows(Appearance.DARK);

        for (TreeCell<String> row : rows.all()) {
            assertEquals(Color.WHITE, rows.labelText(row, ".initials"), "the initials on " + row.getItem());
            assertEquals(DARK_ACCENT, rows.labelText(row, ".count"), "the count on " + row.getItem());
        }
    }

    @Test
    @DisplayName("a label in a cell keeps its own text colour on a normal, a hovered and the selected row, in Light")
    void ownColourLight() {
        Rows rows = new Rows(Appearance.LIGHT);

        for (TreeCell<String> row : rows.all()) {
            assertEquals(Color.WHITE, rows.labelText(row, ".initials"), "the initials on " + row.getItem());
            assertEquals(LIGHT_ACCENT, rows.labelText(row, ".count"), "the count on " + row.getItem());
        }
    }

    /**
     * The theme's text colours are the cell's own text only: a label in the cell that sets no colour of its own is in
     * the text colour as any label, on the selected row too, where Dark's selection text colour is a lighter one.
     */
    @Test
    @DisplayName("a label in a cell that sets no colour of its own is in the text colour on every row, in Dark and"
            + " Light")
    void plainLabelInTextColour() {
        Rows dark = new Rows(Appearance.DARK);
        for (TreeCell<String> row : dark.all()) {
            assertEquals(DARK_TEXT, dark.labelText(row, ".plain"), "the plain label on " + row.getItem());
        }

        Rows light = new Rows(Appearance.LIGHT);
        for (TreeCell<String> row : light.all()) {
            assertEquals(LIGHT_TEXT, light.labelText(row, ".plain"), "the plain label on " + row.getItem());
        }
    }

    /**
     * A themed tree of three rows, each a cell with its own text and, as its graphic, a label with initials and one
     * with a count, both coloured by the application's own rules, and a plain label without a colour of its own. The
     * first row is selected, the second under the pointer, the third neither.
     */
    private static final class Rows {

        private final TreeView<String> tree;

        Rows(Appearance appearance) {
            TreeItem<String> root = new TreeItem<>("Rooms");
            root.getChildren().add(new TreeItem<>("General"));
            root.getChildren().add(new TreeItem<>("Design"));
            root.getChildren().add(new TreeItem<>("Release"));
            root.setExpanded(true);
            tree = new TreeView<>(root);
            tree.setShowRoot(false);
            tree.setCellFactory(view -> new RoomCell());

            ThemeManager.setAppearance(appearance);
            VBox box = new VBox(tree);
            Scene scene = new Scene(box, 320, 200);
            ThemeManager.apply(scene);
            scene.getStylesheets().add(css(OWN_COLOURS));
            tree.getSelectionModel().select(0);
            relayOut();
            hovered().pseudoClassStateChanged(HOVER, true);
            relayOut();
        }

        TreeCell<String> selected() {
            return row("General");
        }

        TreeCell<String> hovered() {
            return row("Design");
        }

        TreeCell<String> normal() {
            return row("Release");
        }

        Iterable<TreeCell<String>> all() {
            return List.of(selected(), hovered(), normal());
        }

        /** The fill of the cell's own text, the text node the cell shows beside its graphic. */
        Paint cellText(TreeCell<String> row) {
            for (Node child : row.getChildrenUnmodifiable()) {
                if (child instanceof Text text && row.getItem().equals(text.getText())) {
                    return text.getFill();
                }
            }
            throw new AssertionError("no text of its own on " + row.getItem());
        }

        /** The fill a label in the cell's graphic draws its text in. */
        Paint labelText(TreeCell<String> row, String selector) {
            Label label = (Label) row.getGraphic().lookup(selector);
            assertNotNull(label, selector + " on " + row.getItem());
            Text text = (Text) label.lookup(".text");
            assertEquals(label.getTextFill(), text.getFill(), "the label draws its text in its text fill");
            return text.getFill();
        }

        @SuppressWarnings("unchecked")
        private TreeCell<String> row(String item) {
            for (Node node : tree.lookupAll(".tree-cell")) {
                if (node instanceof TreeCell<?> cell && !cell.isEmpty() && item.equals(cell.getItem())) {
                    return (TreeCell<String>) cell;
                }
            }
            throw new AssertionError("no row shows " + item);
        }

        private void relayOut() {
            tree.getScene().getRoot().applyCss();
            tree.getScene().getRoot().layout();
        }
    }

    /**
     * A row of the tree: its item as its own text, a label with initials, one with a count and a plain one as its
     * graphic. The plain label's class only finds it: no rule names it.
     */
    private static final class RoomCell extends TreeCell<String> {

        private final HBox graphic;

        RoomCell() {
            Label initials = new Label("AB");
            initials.getStyleClass().add("initials");
            Label count = new Label("3");
            count.getStyleClass().add("count");
            Label plain = new Label("12:30");
            plain.getStyleClass().add("plain");
            graphic = new HBox(4, initials, count, plain);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty ? null : item);
            setGraphic(empty ? null : graphic);
        }
    }

    private static String css(String rules) {
        return "data:text/css;base64," + Base64.getEncoder().encodeToString(rules.getBytes(StandardCharsets.UTF_8));
    }
}
