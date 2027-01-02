package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A form on several tabs, which is one record all the same: how the reader goes from one tab to another and back to
 * where they were, and how <i>Save</i> leads them to what has to be fixed on a tab behind.
 */
class FormTabsTest {

    private final Form form = new Form();
    private final FormTab connection = form.addTab("Connection");
    private final FormTab files = form.addTab("Files");
    private final FormTab schedule = form.addTab("Schedule");
    private FormEntry<String> host;
    private FormEntry<String> folder;
    private FormEntry<String> times;
    private boolean automatic = true;
    private boolean moved = true;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection server = connection.addSection("Server", "Where the files are.");
        host = server.add("Host", 6, new TextInput()).required()
                .error(text -> text.contains("/") ? "takes no folder" : null);
        server.add("User", 6, new TextInput());
        server.add("Note", 6, new TextAreaInput());
        FormSection folders = files.addSection("Folders");
        folder = folders.add("Folder", 6, new TextInput()).required();
        folders.add("Move to", 6, new TextInput()).showWhen(() -> moved);
        times = schedule.addSection("When").add("Times", 6, new TextInput()).required().showWhen(() -> automatic);
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        reader = new FormReader(form);
        open();
    }

    /** Opens a record in which nothing is wrong. */
    private void open() {
        form.open(() -> {
            host.setValue("files.example.org");
            folder.setValue("/out");
            times.setValue("0 6 * * *");
        });
        reader.layOut();
    }

    // --- The strip -----------------------------------------------------------------------------------

    @Test
    @DisplayName("every tab stands in the strip, and the page of the one in front below it")
    void strip() {
        assertEquals(List.of("[Connection]", "Files", "Schedule"), reader.tabs());
        assertEquals(List.of("Host", "User", "Note"), reader.shownLabels());

        reader.clickTab("Files");
        assertEquals(List.of("Connection", "[Files]", "Schedule"), reader.tabs());
        assertEquals(List.of("Folder", "Move to"), reader.shownLabels());
        assertEquals("Files", files.getTitle());
    }

    @Test
    @DisplayName("a form with one tab, or with sections alone, has no strip")
    void noStrip() {
        Form one = new Form();
        one.addTab("Connection").addSection("Server").add("Host", 6, new TextInput());
        assertEquals(List.of(), new FormReader(one).tabs());
        assertEquals(List.of("Host"), new FormReader(one).shownLabels());

        Form sections = new Form();
        sections.addSection("Server").add("Host", 6, new TextInput()).showWhen(() -> false);
        assertEquals(List.of(), new FormReader(sections).tabs());
        assertFalse(FormReader.isShown(new FormReader(sections).node("form-tab-note")), "no tab to speak of");
    }

    @Test
    @DisplayName("sections of the form itself beside tabs are refused, whichever came first")
    void mixed() {
        assertThrows(IllegalStateException.class, () -> form.addSection("More"));
        Form sections = new Form();
        sections.addSection("Server");
        assertThrows(IllegalStateException.class, () -> sections.addTab("Files"));
        sections.addSection("Sign-in");
        assertEquals(2, new FormReader(sections).nodes("form-section").size());
    }

    @Test
    @DisplayName("a tab has a title")
    void titles() {
        assertThrows(NullPointerException.class, () -> form.addTab(null));
        assertThrows(IllegalArgumentException.class, () -> form.addTab(" "));
        assertThrows(NullPointerException.class, () -> files.addSection(null));
        assertThrows(NullPointerException.class, () -> files.addSection("Selection", null));
        assertEquals(List.of("[Connection]", "Files", "Schedule"), reader.tabs());
    }

    @Test
    @DisplayName("a tab without a field to fill in says so, and stays where it is")
    void emptyTab() {
        reader.clickTab("Schedule");
        assertFalse(FormReader.isShown(note()));
        Node section = reader.nodes("form-section").getLast();
        assertEquals(12, section.localToScene(0, 0).getY() - reader.scroll().localToScene(0, 0).getY(), 0.5,
                "the note leaves no gap above the sections");

        automatic = false;
        times.setValue("");
        assertEquals(List.of("Connection", "Files", "[Schedule]"), reader.tabs());
        assertTrue(FormReader.isShown(note()));
        assertEquals("Nothing to fill in here now.", ((Labeled) note()).getText());
        form.getTexts().setEmptyTabText("Hier ist nichts auszufüllen.");
        assertEquals("Hier ist nichts auszufüllen.", ((Labeled) note()).getText());

        automatic = true;
        host.setValue("other");
        assertFalse(FormReader.isShown(note()));
    }

    @Test
    @DisplayName("a tab no field was added to says so too")
    void tabWithoutFields() {
        Form empty = new Form();
        empty.addTab("Connection").addSection("Server").add("Host", 6, new TextInput());
        empty.addTab("Later").addSection("Nothing yet");
        FormReader other = new FormReader(empty);
        other.clickTab("Later");
        assertTrue(other.nodes("form-tab-note").stream().anyMatch(FormReader::isShown));
    }

    /** The note of the last tab. */
    private Node note() {
        return reader.nodes("form-tab-note").getLast();
    }

    @Test
    @DisplayName("the form asks for the room of its largest tab, so that a window around it fits all of them")
    void largestTab() {
        double one = form.prefHeight(800);
        FormSection more = schedule.addSection("More");
        for (int i = 0; i < 12; i++) {
            more.add("Field " + i, 6, new TextInput());
        }
        reader.layOut();
        double high = form.prefHeight(800);
        assertTrue(high > one + 200, high + " after " + one);
        reader.clickTab("Schedule");
        reader.layOut();
        assertEquals(high, form.prefHeight(800), 0.5);
    }

    @Test
    @DisplayName("in a narrow place the strip is as wide as the form, whatever number of tabs it has")
    void narrowStrip() {
        double least = form.minWidth(-1);
        for (int i = 0; i < 12; i++) {
            form.addTab("One more tab " + i);
        }
        reader.resize(420);
        reader.layOut();
        assertEquals(least, form.minWidth(-1), 0.5);
        assertEquals(420, reader.node("form-tabs").getLayoutBounds().getWidth(), 0.5);
        assertEquals(List.of(), reader.nodes("tab-close-button").stream().filter(FormReader::isShown).toList());
    }

    // --- From tab to tab -----------------------------------------------------------------------------

    @Test
    @DisplayName("a tab the reader comes to for the first time has the focus in its first field")
    void firstField() {
        reader.type("User", "anna");
        reader.clickTab("Files");
        assertSame(reader.field("Folder"), focusOwner());
    }

    @Test
    @DisplayName("back on a tab, the cursor is where it was")
    void cursor() {
        reader.type("User", "anna-keller");
        ((TextInputControl) reader.field("User")).selectRange(2, 5);
        reader.clickTab("Files");
        reader.clickTab("Connection");
        assertSame(reader.field("User"), focusOwner());
        assertEquals("na-", ((TextInputControl) reader.field("User")).getSelectedText());

        ((TextInputControl) reader.field("User")).positionCaret(4);
        press(KeyCode.PAGE_DOWN, false);
        press(KeyCode.PAGE_UP, false);
        assertSame(reader.field("User"), focusOwner());
        assertEquals("", ((TextInputControl) reader.field("User")).getSelectedText());
        assertEquals(4, ((TextInputControl) reader.field("User")).getCaretPosition());
    }

    @Test
    @DisplayName("the keys change the tab from every field, round at the ends")
    void keys() {
        reader.field("Note").requestFocus();
        press(KeyCode.PAGE_DOWN, false);
        assertEquals("Files", reader.frontTab());
        press(KeyCode.TAB, false);
        assertEquals("Schedule", reader.frontTab());
        press(KeyCode.PAGE_DOWN, false);
        assertEquals("Connection", reader.frontTab());
        assertSame(reader.field("Note"), focusOwner());

        press(KeyCode.PAGE_UP, false);
        assertEquals("Schedule", reader.frontTab());
        press(KeyCode.TAB, true);
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Folder"), focusOwner());
    }

    @Test
    @DisplayName("a text area does not keep the keys of the tabs, and nothing around the form hears them")
    void keysEndHere() {
        List<KeyEvent> heard = new ArrayList<>();
        reader.scene().addEventHandler(KeyEvent.KEY_PRESSED, heard::add);
        reader.type("Note", "a note");
        press(KeyCode.TAB, false);
        assertEquals("a note", reader.text("Note"));
        assertEquals("Files", reader.frontTab());
        assertEquals(List.of(), heard);
    }

    @Test
    @DisplayName("without a strip the keys are the window's")
    void keysWithoutTabs() {
        Form one = new Form();
        one.addTab("Connection").addSection("Server").add("Host", 6, new TextInput());
        FormReader other = new FormReader(one);
        List<KeyEvent> heard = new ArrayList<>();
        other.scene().addEventHandler(KeyEvent.KEY_PRESSED, heard::add);
        other.press("Host", FormTestSupport.controlKeyPressed(KeyCode.PAGE_DOWN));
        assertEquals(1, heard.size());
    }

    @Test
    @DisplayName("the strip takes no focus: a press on the tab in front changes nothing, and Tab passes it")
    void stripTakesNoFocus() {
        reader.type("Host", "a/b");
        reader.clickTab("Connection");
        reader.click(reader.node("form-tabs"));
        assertSame(reader.field("Host"), focusOwner());
        assertEquals(List.of(), reader.messages("Host"));
        assertFalse(reader.node("form-tabs").isFocusTraversable());
    }

    @Test
    @DisplayName("the focus goes from field to field and to nothing between them")
    void oneStep() {
        reader.field("User").requestFocus();
        List<Node> owners = new ArrayList<>();
        reader.scene().focusOwnerProperty().addListener((observable, before, owner) -> {
            owners.add(owner);
            assertTrue(FormReader.isShown(before), "a field that hides with the focus in it hands it on");
        });
        reader.clickTab("Files");
        press(KeyCode.PAGE_DOWN, false);
        assertEquals(List.of(reader.field("Folder"), reader.field("Times")), owners);
    }

    @Test
    @DisplayName("who changes the tab leaves the field, whose message waits until the button is up")
    void leavesTheField() {
        reader.type("Host", "a/b");
        reader.pressMouse(reader.tabNode("Files"));
        assertEquals("Files", reader.frontTab());
        assertEquals(List.of(), reader.messages("Host"));
        reader.releaseMouse(reader.tabNode("Files"));
        assertEquals(List.of("takes no folder"), reader.messages("Host"));

        reader.clickTab("Schedule");
        reader.clickTab("Files");
        assertEquals(List.of(), reader.messages("Folder"), "a field the reader only came through");
    }

    @Test
    @DisplayName("where the field is gone, the reader comes to the one that is nearest, the next before the one before")
    void fieldGone() {
        reader.clickTab("Files");
        reader.field("Move to").requestFocus();
        reader.clickTab("Connection");
        moved = false;
        host.setValue("other");
        reader.clickTab("Files");
        assertSame(reader.field("Folder"), focusOwner());
        assertEquals("/out", ((TextInputControl) reader.field("Folder")).getSelectedText(), "entered like any field");

        moved = true;
        files.addSection("More").add("Pattern", 6, new TextInput());
        host.setValue("files.example.org");
        reader.layOut();
        reader.field("Move to").requestFocus();
        reader.clickTab("Connection");
        moved = false;
        host.setValue("other");
        reader.clickTab("Files");
        assertSame(reader.field("Pattern"), focusOwner());
    }

    @Test
    @DisplayName("the field that stands in for the reader's own comes into view, and no tab opens below its text")
    void standInComesIntoView() {
        FormSection more = files.addSection("More");
        for (int i = 0; i < 20; i++) {
            more.add("Field " + i, 6, new TextInput());
        }
        reader.layOut();
        reader.clickTab("Files");
        reader.field("Move to").requestFocus();
        reader.scrollTo("Field 12", 40);
        reader.clickTab("Connection");
        moved = false;
        host.setValue("other");
        reader.clickTab("Files");
        assertSame(reader.field("Field 0"), focusOwner());
        assertTrue(placeOf("Field 0") >= 0, "the field stands at " + placeOf("Field 0"));

        FormSection explained = form.addTab("Explained").addSection("Long", "A line of the text.\n\n".repeat(60));
        explained.add("Below", 6, new TextInput());
        reader.resize(400);
        reader.clickTab("Explained");
        reader.layOut();
        assertSame(reader.field("Below"), focusOwner());
        assertEquals(0, reader.scroll().getVvalue(), "the reader begins with the text");
    }

    @Test
    @DisplayName("on a tab without a field the reader is on its page, and the keys go on")
    void nothingToEnter() {
        automatic = false;
        host.setValue("other");
        reader.field("Host").requestFocus();
        press(KeyCode.PAGE_UP, false);
        assertEquals("Schedule", reader.frontTab());
        assertSame(reader.scroll(), focusOwner());
        press(KeyCode.PAGE_DOWN, false);
        assertSame(reader.field("Host"), focusOwner());
    }

    @Test
    @DisplayName("the last field of a tab that hides leaves the reader on its page")
    void lastFieldHides() {
        reader.clickTab("Schedule");
        assertSame(reader.field("Times"), focusOwner());
        automatic = false;
        host.setValue("other");
        assertSame(reader.scroll(), focusOwner());
    }

    @Test
    @DisplayName("each tab keeps the place the reader scrolled to, also with the field scrolled away")
    void places() {
        FormSection more = files.addSection("More");
        for (int i = 0; i < 20; i++) {
            more.add("Field " + i, 6, new TextInput());
        }
        reader.layOut();
        reader.clickTab("Files");
        reader.scrollTo("Field 12", 40);
        double place = placeOf("Field 12");
        press(KeyCode.PAGE_UP, false);
        reader.layOut();
        press(KeyCode.PAGE_DOWN, false);
        reader.layOut();
        assertSame(reader.field("Folder"), focusOwner());
        assertEquals(place, placeOf("Field 12"), 1);

        reader.clickTab("Connection");
        reader.resize(500);
        reader.clickTab("Files");
        reader.layOut();
        assertEquals(place, placeOf("Field 12"), 1, "also after the form got another width meanwhile");

        reader.clickTab("Connection");
        open();
        reader.clickTab("Files");
        reader.layOut();
        assertEquals(0, reader.scroll().getVvalue(), "another record begins at the top");
    }

    /** How far below the top edge of the view a field stands. */
    private double placeOf(String label) {
        ScrollPane scroll = reader.scroll();
        Node row = reader.row(label);
        return row.localToScene(row.getLayoutBounds()).getMinY()
                - scroll.localToScene(scroll.getLayoutBounds()).getMinY();
    }

    // --- Records -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a record opens with the first tab, each tab at its top and none remembering a field")
    void openShowsTheFirst() {
        reader.clickTab("Files");
        reader.field("Move to").requestFocus();
        reader.scene().focusOwnerProperty().addListener((observable, before, owner) ->
                assertTrue(FormReader.isShown(before), "the field hides only once the focus is in the other tab"));
        open();
        assertEquals("Connection", reader.frontTab());
        assertSame(reader.field("Host"), focusOwner());
        reader.clickTab("Files");
        assertSame(reader.field("Folder"), focusOwner());
    }

    @Test
    @DisplayName("opening a record takes the focus from nobody outside the form")
    void openLeavesTheFocus() {
        Button outside = new Button();
        ((Pane) form.getParent()).getChildren().add(outside);
        reader.clickTab("Files");
        outside.requestFocus();
        open();
        assertEquals("Connection", reader.frontTab());
        assertSame(outside, focusOwner());
    }

    @Test
    @DisplayName("a reader in a field of the first tab stays in it as another record opens")
    void openKeepsTheField() {
        reader.field("User").requestFocus();
        open();
        assertSame(reader.field("User"), focusOwner());
        host.setValue("other");
        reader.clickTab("Files");
        reader.clickTab("Connection");
        assertSame(reader.field("User"), focusOwner());

        open();
        host.setValue("other");
        reader.discardButton().requestFocus();
        reader.discardButton().fire();
        assertSame(reader.field("User"), focusOwner());
    }

    @Test
    @DisplayName("Save and Discard leave the reader on their tab, and bring them back to their field there")
    void saveAndDiscardStay() {
        reader.field("User").requestFocus();
        reader.clickTab("Files");
        reader.type("Move to", "/done");
        reader.saveButton().requestFocus();
        reader.saveButton().fire();
        assertFalse(form.isChanged());
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Move to"), focusOwner());

        reader.type("Move to", "/other");
        reader.discardButton().requestFocus();
        reader.discardButton().fire();
        assertEquals("/done", reader.text("Move to"));
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Move to"), focusOwner());
    }

    @Test
    @DisplayName("more than three changed fields are named by their tabs")
    void status() {
        reader.type("User", "anna");
        reader.type("Note", "a note");
        times.setValue("1");
        assertEquals("Changed: User, Note, Times", reader.status());
        folder.setValue("/in");
        assertEquals("Changed: 4 fields in Connection, Files, Schedule", reader.status());
        form.getTexts().setChangedInTabsText("Geändert: {0} Felder in {1}");
        assertEquals("Geändert: 4 Felder in Connection, Files, Schedule", reader.status());
    }

    @Test
    @DisplayName("without a strip the status goes on naming the fields")
    void statusWithoutTabs() {
        Form one = new Form();
        FormSection section = one.addTab("Connection").addSection("Server");
        for (int i = 0; i < 5; i++) {
            section.add("Field " + i, 6, new TextInput()).setValue("changed");
        }
        assertEquals("Changed: Field 0, Field 1, Field 2, Field 3, Field 4", new FormReader(one).status());
    }

    // --- What has to be fixed ------------------------------------------------------------------------

    @Test
    @DisplayName("Save lists the fields under their tabs and goes to the first one on the tab in front")
    void saveOnAFrontTab() {
        form.openNew(() -> { });
        reader.clickTab("Schedule");
        form.save();
        assertEquals("Not saved yet, please check: Connection: [Host] Files: [Folder] Schedule: [Times]",
                reader.notice());
        assertEquals(List.of("Connection 1", "Files 1", "[Schedule] 1"), reader.tabs());
        assertSame(reader.field("Times"), focusOwner());
        assertEquals(List.of("1 error", "1 error", "1 error"), reader.nodes("form-section-state").stream()
                .map(state -> ((Labeled) state).getText()).toList(), "the sections behind say it too");
    }

    @Test
    @DisplayName("with nothing wrong in front, Save goes to the first tab with an error")
    void saveOnATabBehind() {
        folder.setValue("");
        times.setValue("");
        form.save();
        assertEquals("Not saved yet, please check: Files: [Folder] Schedule: [Times]", reader.notice());
        assertEquals(List.of("Connection", "[Files] 1", "Schedule 1"), reader.tabs());
        assertSame(reader.field("Folder"), focusOwner());
    }

    @Test
    @DisplayName("the first tab is the first in the strip, whatever was added to first")
    void tabsInTheirOrder() {
        Form mixed = new Form();
        FormTab first = mixed.addTab("First");
        FormTab second = mixed.addTab("Second");
        FormTab third = mixed.addTab("Third");
        third.addSection("").add("C", 6, new TextInput()).required();
        second.addSection("").add("B", 6, new TextInput()).required();
        first.addSection("").add("A", 6, new TextInput());
        mixed.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        FormReader other = new FormReader(mixed);
        mixed.openNew(() -> { });
        mixed.save();
        assertEquals("Not saved yet, please check: Second: [B] Third: [C]", other.notice());
        assertEquals(List.of("First", "[Second] 1", "Third 1"), other.tabs());

        first.addSection("").add("D", 6, new TextInput());
        mixed.open(() -> { });
        for (String label : List.of("A", "B", "C", "D")) {
            ((TextInputControl) other.field(label)).setText("changed");
        }
        assertEquals("Changed: 4 fields in First, Second, Third", other.status());
    }

    @Test
    @DisplayName("a link leads to its field on its tab, with the text marked")
    void links() {
        folder.setValue("");
        times.setValue("");
        host.setValue("a/b");
        form.save();
        assertSame(reader.field("Host"), focusOwner());
        reader.link("Times").requestFocus();
        reader.link("Times").fire();
        assertEquals(List.of("Connection 1", "Files 1", "[Schedule] 1"), reader.tabs());
        assertSame(reader.field("Times"), focusOwner());
        reader.link("Host").fire();
        assertEquals(List.of("[Connection] 1", "Files 1", "Schedule 1"), reader.tabs());
        assertEquals("a/b", ((TextInputControl) reader.field("Host")).getSelectedText());
    }

    @Test
    @DisplayName("a field that is right keeps its place under its tab, and one that joins stands under its own")
    void listFollows() {
        folder.setValue("");
        times.setValue("");
        form.save();
        reader.type("Folder", "/out");
        assertEquals("Not saved yet, please check: Files: \u2713Folder Schedule: [Times]", reader.notice());
        reader.clickTab("Connection");
        reader.typeAndLeave("Host", "a/b");
        assertEquals("Not saved yet, please check: Connection: [Host] Files: \u2713Folder Schedule: [Times]",
                reader.notice());
        assertEquals("Not saved yet, please check: Connection: Host, Files: Folder, Schedule: Times",
                reader.node("form-notice-box").getAccessibleText());
    }

    @Test
    @DisplayName("a link keeps the focus while the list with its tabs follows what the application changes")
    void linkKeepsTheFocus() {
        folder.setValue("");
        times.setValue("");
        form.save();
        reader.link("Times").requestFocus();
        host.setValue("archive.example.org");
        assertSame(reader.link("Times"), focusOwner());
    }

    @Test
    @DisplayName("without a strip the list names no tab")
    void listWithoutTabs() {
        Form one = new Form();
        one.addTab("Connection").addSection("Server").add("Host", 6, new TextInput()).required();
        one.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        FormReader other = new FormReader(one);
        one.openNew(() -> { });
        one.save();
        assertEquals("Not saved yet, please check: [Host]", other.notice());
    }

    // --- Helpers -------------------------------------------------------------------------------------

    private Node focusOwner() {
        return reader.scene().getFocusOwner();
    }

    /** Presses a key with Ctrl where the focus is. */
    private void press(KeyCode key, boolean shift) {
        focusOwner().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, shift, true, false, false));
    }
}
