package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.TraversalDirection;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.MarkdownView;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A section as the reader sees it: its text beside the fields and, in a narrow place, above them; the help of its
 * fields; and a section that is folded and says in one line what it holds.
 */
class FormSectionTest {

    private static final String TEXT = """
            Where the files lie. You get **host** and `port` from the [provider](https://example.org/hosts).

            | Pattern | Takes |
            |---|---|
            | `*.csv` | all CSV files |
            """;

    private final Form form = new Form();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    // --- The text and the fields ---------------------------------------------------------------------

    @Test
    @DisplayName("the title and the text stand left of the fields, and above them in a section below 600 pixels")
    void textBesideOrAbove() {
        FormSection section = form.addSection("Server", TEXT);
        section.add("Host", 4, new TextInput());
        section.add("Port", 2, new NumberInput());
        assertEquals("Server", section.getTitle());
        assertEquals(TEXT, section.getText());
        FormReader reader = new FormReader(form);

        Bounds title = place(reader.node("form-section-title"));
        Bounds text = place(reader.node("form-section-text"));
        Bounds host = place(reader.row("Host"));
        assertEquals(240, text.getWidth(), 0.5);
        assertEquals(title.getMinX(), text.getMinX(), 0.5);
        assertTrue(text.getMinY() >= title.getMaxY());
        assertTrue(host.getMinX() > text.getMaxX() + 12, "the fields stand beside the text");
        assertEquals(title.getMinY(), host.getMinY(), 2, "both begin at the top");

        for (double width : new double[] {599, 600}) {
            sectionWidth(reader, width);
            assertEquals(width < 600, place(reader.row("Host")).getMinY() >= place(reader.node("form-section-text"))
                    .getMaxY(), "above the fields at " + width);
        }
        sectionWidth(reader, 599);
        Bounds card = place(reader.node("form-section"));
        assertEquals(place(reader.node("form-section-title")).getMinX(), place(reader.row("Host")).getMinX(), 0.5);
        assertTrue(place(reader.row("Port")).getMaxX() > card.getMaxX() - 20, "the fields take the whole width");
        assertEquals(place(reader.row("Host")).getMinY(), place(reader.row("Port")).getMinY(), "still one line");
    }

    @Test
    @DisplayName("where the fields have less than 430 pixels each takes a line of its own, in the same order")
    void oneBelowTheOther() {
        FormSection section = form.addSection("");
        section.add("Host", 4, new TextInput());
        section.add("Port", 2, new NumberInput());
        FormReader reader = new FormReader(form);

        gridWidth(reader, 430);
        assertEquals(place(reader.row("Host")).getMinY(), place(reader.row("Port")).getMinY());
        gridWidth(reader, 429);
        Bounds host = place(reader.row("Host"));
        Bounds port = place(reader.row("Port"));
        assertEquals(10, port.getMinY() - host.getMaxY(), 1);
        assertEquals(429, host.getWidth(), 0.5);
        assertEquals(429, port.getWidth(), 0.5);
    }

    @Test
    @DisplayName("the section's text is a whole Markdown document, as high as it is, without a bar or a margin")
    void markdownText() {
        FormSection section = form.addSection("Selection", TEXT);
        section.add("Names", 3, new TextInput());
        FormReader reader = new FormReader(form);
        MarkdownView text = (MarkdownView) reader.node("form-section-text");

        assertEquals(TEXT, text.getMarkdown());
        assertTrue(text.isFitToContent());
        assertFalse(text.isZoomBarVisible());
        Node document = text.lookup(".markdown-document");
        assertEquals(place(text).getHeight(), place(document).getHeight(), 1, "nothing of it is cut");
        assertEquals(place(text).getMinX(), place(text.lookup(".markdown-paragraph")).getMinX(), 0.5);
        assertTrue(place(text.lookup(".table-view")).getHeight() > 30);
        assertTrue(place(reader.node("form-section")).getMaxY() > place(text).getMaxY(), "the section holds it whole");
        assertTrue(text.getBackground() == null || text.getBackground().getFills().stream()
                .allMatch(fill -> fill.getFill().equals(Color.TRANSPARENT)));
    }

    @Test
    @DisplayName("the links of a section's text and of a field's help go to the form's one handler")
    void linksGoToTheForm() {
        FormSection section = form.addSection("Server", TEXT);
        FormEntry<String> host = section.add("Host", 4, new TextInput());
        assertSame(host, host.help("See [the list](https://example.org/list)."));
        FormReader reader = new FormReader(form);
        MarkdownView text = (MarkdownView) reader.node("form-section-text");
        assertEquals("See [the list](https://example.org/list).", reader.row("Host").getHelp());

        List<String> opened = new ArrayList<>();
        form.setOnLinkAction(opened::add);
        text.getOnLinkAction().accept("https://example.org/hosts");
        reader.row("Host").getOnHelpLinkAction().accept("https://example.org/list");
        assertEquals(List.of("https://example.org/hosts", "https://example.org/list"), opened);
    }

    @Test
    @DisplayName("Tab goes from field to field, past the table of a section's text")
    void textIsNoStop() {
        form.addSection("First", TEXT).add("One", 6, new TextInput());
        form.addSection("Second", TEXT).add("Two", 6, new TextInput());
        FormReader reader = new FormReader(form);
        assertTrue(reader.node("form-section-text").lookup(".table-view") instanceof TableView<?>);

        reader.field("One").requestFocus();
        reader.field("One").requestFocusTraversal(TraversalDirection.NEXT);
        assertSame(reader.field("Two"), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("nor is the copy button of a code block in the text a stop, nor does a press on it take the focus")
    void codeBlockIsNoStop() {
        form.addSection("First", TEXT).add("One", 6, new TextInput());
        form.addSection("Second", "```bash\ncurl example.org\n```").add("Two", 6, new TextInput());
        FormReader reader = new FormReader(form);
        reader.field("One").requestFocus();
        reader.tab();
        assertSame(reader.field("Two"), reader.scene().getFocusOwner());

        // A press on it leaves the reader where they are.
        Node copy = reader.node("markdown-code-copy");
        reader.pressMouse(copy);
        assertSame(reader.field("Two"), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("the help icon of a switch stands on the line of its label and makes it no higher")
    void helpOfASwitch() {
        FormSection section = form.addSection("Sign-in");
        section.add("Plain", 3, new SwitchInput());
        section.add("With help", 3, new SwitchInput()).help("What it does.");
        FormReader reader = new FormReader(form);

        FormField row = reader.row("With help");
        Bounds label = place(row.lookup(".form-field-label"));
        Bounds icon = place(row.lookup(".form-field-help"));
        assertTrue(icon.getMinX() >= label.getMaxX() - 0.5, "after the label");
        assertTrue(icon.getMinY() >= label.getMinY() - 0.5 && icon.getMaxY() <= label.getMaxY() + 0.5, "on its line");
        assertEquals(reader.row("Plain").getHeight(), row.getHeight());
        assertEquals(place(reader.row("Plain").lookup(".form-field-label")).getMinY(), label.getMinY());
    }

    @Test
    @DisplayName("what a screen reader says for a field's help follows the form's texts")
    void helpText() {
        form.addSection("Server").add("Host", 4, new TextInput()).help("Name or address.");
        form.getTexts().setHelpText("Hilfe");
        assertEquals("Hilfe", new FormReader(form).row("Host").lookup(".form-field-help").getAccessibleText());
    }

    // --- Folding -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a folded section shows its title and a line that follows the values; unfolded it has its fields back")
    void folded() {
        FormSection advanced = advanced();
        FormReader reader = new FormReader(form);
        double foldedHeight = reader.node("form-section").getBoundsInLocal().getHeight();

        assertTrue(advanced.isFolded());
        assertEquals("Timeout 30 s, UTF-8", ((Label) reader.node("form-section-summary")).getText());
        assertTrue(shows(reader.node("form-section-title")));
        assertTrue(shows(reader.node("form-section-summary")));
        assertFalse(shows(reader.node("form-section-text")));
        assertFalse(shows(reader.row("Timeout")));

        timeout.setValue("60");
        assertEquals("Timeout 60 s, UTF-8", ((Label) reader.node("form-section-summary")).getText());
        form.open(() -> timeout.setValue("5"));
        assertEquals("Timeout 5 s, UTF-8", ((Label) reader.node("form-section-summary")).getText());

        advanced.setFolded(false);
        reader.layOut();
        assertFalse(shows(reader.node("form-section-summary")));
        assertTrue(shows(reader.node("form-section-text")));
        assertTrue(shows(reader.row("Timeout")));
        assertTrue(reader.node("form-section").getBoundsInLocal().getHeight() > foldedHeight + 20);
    }

    @Test
    @DisplayName("a click on the title and the icon fold and unfold, and so do Space and Enter on the icon")
    void foldAndUnfold() {
        FormSection advanced = advanced();
        FormReader reader = new FormReader(form);
        Button icon = (Button) reader.node("form-section-fold");

        reader.click(reader.node("form-section-title"));
        assertFalse(advanced.isFolded());
        assertSame(icon, reader.scene().getFocusOwner(), "the keys go on where the mouse was");
        icon.fire();
        assertTrue(advanced.isFolded());
        icon.fireEvent(FormTestSupport.keyPressed(KeyCode.ENTER));
        assertFalse(advanced.isFolded());
        icon.fireEvent(FormTestSupport.keyPressed(KeyCode.SPACE));
        icon.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.SPACE, false, false, false, false));
        assertTrue(advanced.isFolded());
    }

    @Test
    @DisplayName("the icon is a stop of the Tab key and says title and state; the fields of a folded section are none")
    void foldedIsOneStop() {
        form.addSection("Server").add("Host", 6, new TextInput());
        FormSection advanced = advanced();
        form.addSection("Notes").add("Note", 6, new TextInput());
        FormReader reader = new FormReader(form);
        Node icon = reader.node("form-section-fold");

        assertEquals("Advanced, folded", icon.getAccessibleText());
        assertEquals("Show the fields", ((Button) icon).getTooltip().getText());
        assertEquals(List.of(reader.field("Host"), icon, reader.field("Note")), stops(reader, "Host", 3));

        advanced.setFolded(false);
        reader.layOut();
        assertEquals("Advanced, unfolded", icon.getAccessibleText());
        assertEquals("Hide the fields", ((Button) icon).getTooltip().getText());
        assertEquals(List.of(reader.field("Host"), icon, reader.field("Timeout"), reader.field("Encoding"),
                reader.field("Note")), stops(reader, "Host", 5));
    }

    @Test
    @DisplayName("folding a section with the focus in it puts the focus on the icon")
    void foldWithTheFocusInside() {
        FormSection advanced = advanced();
        advanced.setFolded(false);
        FormReader reader = new FormReader(form);

        reader.field("Encoding").requestFocus();
        advanced.setFolded(true);
        assertSame(reader.node("form-section-fold"), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("a section that cannot fold has no icon and keeps its fields; one without a title cannot fold")
    void notFoldable() {
        FormSection server = form.addSection("Server");
        server.add("Host", 4, new TextInput());
        server.setFolded(true);
        FormReader reader = new FormReader(form);

        assertTrue(shows(reader.row("Host")));
        assertEquals(0, reader.nodes("form-section-fold").size());
        reader.click(reader.node("form-section-title"));
        assertTrue(shows(reader.row("Host")));

        assertThrows(IllegalStateException.class, () -> form.addSection("").foldable(() -> "nothing"));
        assertThrows(NullPointerException.class, () -> server.foldable(null));
        assertThrows(NullPointerException.class, () -> form.addSection("Server", null));
    }

    // --- Narrow and wide again -----------------------------------------------------------------------

    @Test
    @DisplayName("narrow and wide again: the focus, the typed text and the place the reader scrolled to are the same")
    void narrowAndWideAgain() {
        for (int i = 1; i <= 14; i++) {
            FormSection section = form.addSection("Section " + i, TEXT);
            for (int j = 1; j <= 4; j++) {
                section.add("Field " + i + "." + j, 3, new TextInput());
            }
        }
        FormReader reader = new FormReader(form);
        reader.type("Field 5.2", "typed");
        TextInputControl field = (TextInputControl) reader.field("Field 5.2");
        field.selectRange(1, 3);
        reader.scrollTo("Field 5.1", 20);
        double before = place(reader.row("Field 5.1")).getMinY();
        assertEquals(20, before - place(reader.node("form-scroll")).getMinY(), 1);

        reader.resize(400);
        assertEquals(before, place(reader.row("Field 5.1")).getMinY(), 1, "the same field stands at the top");
        reader.resize(860);
        assertEquals(before, place(reader.row("Field 5.1")).getMinY(), 1);
        assertSame(field, reader.scene().getFocusOwner());
        assertEquals("typed", field.getText());
        assertEquals("yp", field.getSelectedText());
    }

    // --- Support -------------------------------------------------------------------------------------

    private FormEntry<String> timeout;

    /** A folded section of two fields with a text and a line of its own. */
    private FormSection advanced() {
        FormSection advanced = form.addSection("Advanced", "Rarely needed.");
        NumberInput seconds = new NumberInput();
        seconds.setValue("30");
        timeout = advanced.add("Timeout", 2, seconds, new FormConverter<String, String>() {
            @Override
            public String read(String text) {
                return text;
            }

            @Override
            public String write(String text) {
                return text;
            }
        });
        ComboInput<String> encodings = new ComboInput<>();
        encodings.getItems().setAll("UTF-8", "ISO-8859-1");
        encodings.setValue("UTF-8");
        FormEntry<String> encoding = advanced.add("Encoding", 2, encodings);
        assertSame(advanced, advanced.foldable(() ->
                "Timeout " + timeout.getValue() + " s, " + encoding.getValue()));
        advanced.setFolded(true);
        return advanced;
    }

    private static List<Node> stops(FormReader reader, String first, int count) {
        reader.field(first).requestFocus();
        List<Node> stops = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Node owner = reader.scene().getFocusOwner();
            stops.add(owner instanceof ComboBox<?> ? reader.field("Encoding") : owner);
            owner.requestFocusTraversal(TraversalDirection.NEXT);
        }
        return stops;
    }

    /** Whether a node shows: neither it nor anything around it is hidden. */
    private static boolean shows(Node node) {
        for (Node each = node; each != null; each = each.getParent()) {
            if (!each.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static void sectionWidth(FormReader reader, double width) {
        width(reader, reader.node("form-section"), width);
    }

    private static void gridWidth(FormReader reader, double width) {
        width(reader, reader.node("form-grid"), width);
    }

    /** Gives the place the width at which a node of the form has one. */
    private static void width(FormReader reader, Node node, double width) {
        reader.resize(width + 40);
        double around = width + 40 - node.getBoundsInLocal().getWidth();
        reader.resize(width + around);
        assertEquals(width, node.getBoundsInLocal().getWidth(), 0.01);
    }

    private static Bounds place(Node node) {
        return node.localToScene(node.getBoundsInLocal());
    }
}
