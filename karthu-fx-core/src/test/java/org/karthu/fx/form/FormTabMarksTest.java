package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mark at the title of a tab, which tells the reader on another one what is to do there: the most urgent thing and
 * only that, in a place of its own, for the eye and in words.
 */
class FormTabMarksTest {

    private final Form form = new Form();
    private final FormTab connection = form.addTab("Connection");
    private final FormTab files = form.addTab("Files");
    private FormEntry<String> host;
    private FormEntry<String> folder;
    private FormEntry<String> after;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        host = connection.addSection("Server").add("Host", 6, new TextInput());
        FormSection folders = files.addSection("Folders");
        folder = folders.add("Folder", 6, new TextInput()).required()
                .error(text -> text.startsWith("/") ? null : "must start with /");
        after = folders.add("After", 6, new TextInput())
                .error(text -> text.length() > 10 ? "is too long" : null)
                .warning(text -> text.equals("delete") ? "cannot be fetched again" : null);
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        reader = new FormReader(form);
    }

    @Test
    @DisplayName("the most urgent mark alone: errors, an empty required field, warnings, changes")
    void mostUrgent() {
        form.open(() -> folder.setValue("/out"));
        assertEquals("Files", files());
        assertNull(reader.tabOf("Files").getTooltip(), "nothing to say");

        after.setValue("move");
        assertEquals("Files \u2022", files());
        assertEquals("Files, Changed, not saved yet", words());

        reader.clickTab("Files");
        reader.typeAndLeave("After", "delete");
        assertEquals("Files 1", files());
        assertEquals("Files, 1 warning", words());
        assertEquals(List.of("warning"), kinds());

        folder.setValue("");
        assertEquals("Files *", files());
        assertEquals("Files, Required fields are empty", words());
        assertEquals(List.of("missing"), kinds());

        reader.typeAndLeave("After", "far too long");
        reader.typeAndLeave("Folder", "out");
        assertEquals("Files 2", files());
        assertEquals("Files, 2 errors", words());
        assertEquals(List.of("error"), kinds());
        assertEquals("Connection", reader.tabs().getFirst());
    }

    @Test
    @DisplayName("what is held back at the field is not told at the tab either, but for an empty required field")
    void heldBack() {
        form.openNew(() -> after.setValue("far too long"));
        assertEquals("Files *", files());
        folder.setValue("out");
        assertEquals("Files", files(), "two errors nobody was told of, in a new record");
        form.save();
        assertEquals("Files 2", files());
    }

    @Test
    @DisplayName("a dot tells of changes to what is stored, and goes with them")
    void changes() {
        form.openNew(() -> folder.setValue("/out"));
        host.setValue("files.example.org");
        assertEquals("[Connection]", reader.tabs().getFirst(), "all of a new record is not saved yet");
        form.save();
        assertEquals("[Connection]", reader.tabs().getFirst());
        host.setValue("other.example.org");
        assertEquals("[Connection] \u2022", reader.tabs().getFirst());
        host.setValue("files.example.org");
        assertEquals("[Connection]", reader.tabs().getFirst());
        host.setValue("other.example.org");
        reader.discardButton().fire();
        assertEquals("[Connection]", reader.tabs().getFirst());
    }

    @Test
    @DisplayName("a field that does not show has no mark")
    void hidden() {
        boolean[] shown = {true};
        files.addSection("More").add("More", 6, new TextInput()).required().showWhen(() -> shown[0]);
        form.open(() -> folder.setValue("/out"));
        assertEquals("Files *", files());
        shown[0] = false;
        host.setValue("other");
        assertEquals("Files", files());
    }

    @Test
    @DisplayName("no tab moves as a mark comes, grows or goes, nor as another tab is in front")
    void place() {
        form.open(() -> folder.setValue("/out"));
        reader.layOut();
        List<Bounds> before = places();
        for (String value : List.of("move", "delete", "far too long")) {
            after.setValue(value);
            folder.setValue(value.equals("move") ? "" : "out");
            form.save();
            reader.layOut();
            assertEquals(before, places(), value);
        }
        FormSection many = files.addSection("Many");
        for (int i = 0; i < 20; i++) {
            many.add("Field " + i, 6, new TextInput()).required();
        }
        form.save();
        reader.layOut();
        assertEquals("Files 22", files());
        assertEquals(before, places());
        reader.clickTab("Connection");
        assertEquals(before, places());
        Labeled mark = (Labeled) reader.nodes("form-tab-mark").get(1);
        assertTrue(mark.prefWidth(-1) <= mark.getWidth(), "two digits stand there whole");
    }

    @Test
    @DisplayName("the words follow the texts")
    void texts() {
        form.openNew(() -> { });
        form.getTexts().setRequiredEmptyText("Pflichtfelder sind leer");
        assertEquals("Files, Pflichtfelder sind leer", words());
        form.open(() -> folder.setValue("/out"));
        after.setValue("move");
        form.getTexts().setTabChangedText("Geändert");
        assertEquals("Files, Geändert", words());
    }

    private List<Bounds> places() {
        return reader.nodes("tab").stream().map(tab -> tab.localToScene(tab.getLayoutBounds())).toList();
    }

    /** The tab of the files with its mark, without the brackets of the one in front. */
    private String files() {
        return reader.tabs().get(1).replaceAll("[\\[\\]]", "");
    }

    /** What a screen reader says of the tab of the files, whose end the tooltip says as well. */
    private String words() {
        Node tab = reader.tabNode("Files");
        String words = (String) tab.queryAccessibleAttribute(AccessibleAttribute.TEXT);
        Tooltip tooltip = reader.tabOf("Files").getTooltip();
        assertEquals(words, "Files, " + tooltip.getText());
        return words;
    }

    private List<String> kinds() {
        Node mark = reader.nodes("form-tab-mark").get(1);
        return List.of("error", "missing", "warning").stream()
                .filter(kind -> FormTestSupport.hasPseudoClass(mark, kind)).toList();
    }
}
