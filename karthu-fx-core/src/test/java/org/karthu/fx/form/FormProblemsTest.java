package org.karthu.fx.form;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Labeled;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.paint.Paint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What <i>Save</i> answers while something is wrong: every message, the list of the fields above the buttons and the
 * reader in the first of them. And how the list and the marks of the sections follow as the reader puts them right.
 */
class FormProblemsTest {

    private final Form form = new Form();
    private final List<String> stored = new ArrayList<>();
    private FormEntry<String> host;
    private FormEntry<String> user;
    private FormSection account;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection server = form.addSection("Server");
        host = server.add("Host", 3, new TextInput()).required()
                .error(name -> name.contains("/") ? "takes no folder" : null);
        server.add("Remark", 3, new TextInput()).warning(text -> text.isEmpty() ? "helps the next reader" : null);
        account = form.addSection("Account");
        user = account.add("User", 3, new TextInput()).required();
        account.add("Level", 3, new TextInput()).error(level -> level.equals("low") ? null : "is no level")
                .showWhen(() -> !user.getValue().equals("root"));
        form.setOnSave(() -> {
            stored.add(host.getValue());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        ZoneId zone = ZoneId.systemDefault();
        form.setClock(Clock.fixed(LocalDateTime.parse("2026-12-24T14:02").atZone(zone).toInstant(), zone));
        reader = new FormReader(form);
        form.openNew(() -> { });
    }

    private void save() {
        form.save();
        reader.layOut();
    }

    @Test
    @DisplayName("Save with an error asks nobody, shows every message and the list, and goes to the first field")
    void saveWithErrors() {
        assertEquals("", reader.notice());
        reader.type("Host", "a/b");
        save();
        assertEquals(List.of(), stored);
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
        assertEquals(List.of("is required"), reader.messages("User"));
        assertEquals(List.of("helps the next reader"), reader.messages("Remark"));
        assertEquals("Not saved yet, please check: [Host] [User]", reader.notice());
        assertSame(reader.field("Host"), reader.scene().getFocusOwner());
        assertEquals("a/b", ((TextInputControl) reader.field("Host")).getSelectedText(), "they were there already");
        assertKind("error");
        Node notice = reader.node("form-notice");
        assertTrue(notice.getBoundsInParent().getMaxY() <= reader.node("form-footer").getBoundsInParent().getMinY());
        assertTrue(notice.getBoundsInParent().getHeight() > 20);
    }

    @Test
    @DisplayName("a link unfolds the section, sets the focus and marks the text; its tooltip holds the error")
    void link() {
        account.foldable(() -> "");
        account.setFolded(true);
        host.setValue("one");
        user.setValue("anna");
        reader.type("Level", "high");
        save();
        assertEquals("Not saved yet, please check: [Level]", reader.notice());
        assertFalse(account.isFolded(), "Save goes there too");
        assertEquals("high", ((TextInputControl) reader.field("Level")).getSelectedText());

        account.setFolded(true);
        reader.field("Host").requestFocus();
        Hyperlink link = reader.link("Level");
        assertEquals("Level is no level", link.getTooltip().getText());
        link.fire();
        reader.layOut();
        assertFalse(account.isFolded());
        assertSame(reader.field("Level"), reader.scene().getFocusOwner());
        assertEquals("high", ((TextInputControl) reader.field("Level")).getSelectedText());
        assertFalse(link.isVisited());
    }

    @Test
    @DisplayName("a section that an application folds by a binding stays folded, and its wrong field is listed")
    void boundFold() {
        SimpleBooleanProperty away = new SimpleBooleanProperty(true);
        account.foldable(() -> "");
        account.foldedProperty().bind(away);
        host.setValue("one");
        save();
        assertEquals("Not saved yet, please check: [User]", reader.notice());
        assertTrue(account.isFolded());
        ((Button) reader.node("form-section-fold")).fire();
        assertTrue(account.isFolded());
        away.set(false);
        reader.link("User").fire();
        assertSame(reader.field("User"), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("the text of a choice that can be typed is marked too")
    void linkToAChoice() {
        EditableComboInput zone = new EditableComboInput();
        zone.getSuggestions().addAll("one", "two");
        account.add("Zone", 3, zone)
                .error(name -> zone.getSuggestions().contains(name) ? null : "is none of the zones");
        zone.setValue("three");
        host.setValue("one");
        user.setValue("root");
        save();
        assertEquals("Not saved yet, please check: [Zone]", reader.notice());
        ComboBox<?> box = (ComboBox<?>) reader.field("Zone");
        assertSame(box, reader.scene().getFocusOwner());
        assertEquals("three", box.getEditor().getSelectedText());
    }

    @Test
    @DisplayName("so is the text of a control of the application's that has an editor")
    void linkToAControlWithAnEditor() {
        Spinner<Integer> spinner = new Spinner<>(0, 1000, 100);
        spinner.setEditable(true);
        account.add("Count", 3, new NodeInput<>(spinner, spinner.getValueFactory().valueProperty()))
                .error(count -> "is too much");
        DatePicker picker = new DatePicker(LocalDate.of(2027, 1, 2));
        account.add("Day", 3, new NodeInput<>(picker, picker.valueProperty())).error(day -> "is a holiday");
        host.setValue("one");
        user.setValue("root");
        save();
        assertSame(spinner, reader.scene().getFocusOwner());
        assertEquals("100", spinner.getEditor().getSelectedText());
        reader.link("Day").fire();
        assertSame(picker, reader.scene().getFocusOwner());
        assertEquals(picker.getEditor().getText(), picker.getEditor().getSelectedText());
        assertFalse(picker.getEditor().getText().isEmpty());
    }

    @Test
    @DisplayName("a link scrolls its field into view, also out of a folded section")
    void linkScrolls() {
        FormSection many = form.addSection("Many");
        for (int i = 1; i <= 30; i++) {
            many.add("Field " + i, 6, new TextInput());
        }
        many.foldable(() -> "");
        many.setFolded(true);
        many.add("Last", 6, new TextInput()).required();
        reader.layOut();
        save();
        reader.link("Last").fire();
        reader.layOut();
        Node last = reader.row("Last");
        double top = last.localToScene(0, 0).getY();
        double bottom = last.localToScene(last.getLayoutBounds()).getMaxY();
        assertTrue(top > 0 && bottom <= reader.node("form-notice").localToScene(0, 0).getY(), top + " to " + bottom);
    }

    @Test
    @DisplayName("the links and the icon that closes the list are stops of the Tab key before the buttons")
    void linksByTab() {
        save();
        reader.field("Level").requestFocus();
        reader.tab();
        assertSame(reader.link("Host"), reader.scene().getFocusOwner());
        reader.tab();
        assertSame(reader.link("User"), reader.scene().getFocusOwner());
        reader.tab();
        assertSame(reader.node("form-notice-close"), reader.scene().getFocusOwner());
        reader.tab();
        assertSame(reader.saveButton(), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("a field that is right keeps its place with a tick, can be wrong again, the last makes it a success")
    void solved() {
        save();
        reader.type("Host", "one");
        assertEquals("Not saved yet, please check: \u2713Host [User]", reader.notice());
        reader.type("Host", "a/b");
        assertEquals("Not saved yet, please check: [Host] [User]", reader.notice());
        assertEquals("Host takes no folder", reader.link("Host").getTooltip().getText());
        Hyperlink stays = reader.link("User");
        reader.type("Host", "one");
        assertSame(stays, reader.link("User"));

        reader.type("User", "anna");
        assertEquals("All of it is right now: \u2713Host \u2713User", reader.notice());
        assertKind("success");
        assertEquals(List.of(), stored, "the reader saves, not the form");
        form.save();
        assertEquals(List.of("one"), stored);
        assertEquals("", reader.notice());
    }

    @Test
    @DisplayName("a field that gets an error meanwhile joins the list at its end, once the reader left it")
    void joins() {
        reader.type("Host", "one");
        save();
        assertEquals("Not saved yet, please check: [User]", reader.notice());
        reader.type("Host", "");
        assertEquals("Not saved yet, please check: [User] [Host]", reader.notice());
        save();
        assertEquals("Not saved yet, please check: [Host] [User]", reader.notice());
    }

    @Test
    @DisplayName("a wrong field that shows only after Save joins once the reader changed and left it, as any other")
    void joinsLater() {
        user.setValue("root");
        save();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        user.setValue("anna");
        reader.type("Level", "high");
        assertEquals("Not saved yet, please check: [Host]", reader.notice());
        reader.field("Remark").requestFocus();
        assertEquals("Not saved yet, please check: [Host] [Level]", reader.notice());
    }

    @Test
    @DisplayName("the list does not widen the form")
    void width() {
        for (int i = 1; i <= 20; i++) {
            account.add("One of many fields, number " + i, 3, new TextInput()).required();
        }
        reader.layOut();
        double before = form.prefWidth(-1);
        save();
        assertEquals(before, form.prefWidth(-1));
        Region box = (Region) reader.node("form-notice-box");
        assertTrue(box.getHeight() > 60, "the links take several lines: " + box.getHeight());
        for (Node link : reader.nodes("form-notice-link")) {
            assertTrue(link.localToScene(link.getLayoutBounds()).getMaxX() <= 860);
        }
    }

    @Test
    @DisplayName("a field that hides leaves the list, and the list goes with its last field")
    void hiddenLeaves() {
        host.setValue("one");
        reader.type("Level", "high");
        user.setValue("anna");
        save();
        assertEquals("Not saved yet, please check: [Level]", reader.notice());
        user.setValue("root");
        assertEquals("", reader.notice());
        user.setValue("anna");
        assertEquals(List.of("is no level"), reader.messages("Level"));
        assertEquals("", reader.notice());
    }

    @Test
    @DisplayName("Discard and another record take the list away")
    void goesAway() {
        reader.type("Host", "a/b");
        save();
        reader.discardButton().fire();
        assertEquals("", reader.notice());
        assertEquals(List.of(), reader.messages("User"));
        assertFalse(reader.node("form-notice").isManaged(), "it leaves no gap");

        save();
        assertEquals("Not saved yet, please check: [Host] [User]", reader.notice());
        form.openNew(() -> { });
        assertEquals("", reader.notice());
    }

    @Test
    @DisplayName("a screen reader has the whole list as one text, which follows it")
    void accessible() {
        save();
        Node box = reader.node("form-notice-box");
        assertEquals(AccessibleRole.TEXT, box.getAccessibleRole());
        assertEquals("Not saved yet, please check: Host, User", box.getAccessibleText());
        reader.type("Host", "one");
        reader.type("User", "anna");
        assertEquals("All of it is right now: Host, User", box.getAccessibleText());
    }

    @Test
    @DisplayName("a section says at its title how many of its fields have an error that shows, or else a warning")
    void marks() {
        assertEquals(List.of("", ""), reader.marks());
        reader.type("Level", "high");
        save();
        assertEquals(List.of("1 error", "2 errors"), reader.marks());
        assertMark(0, "error");
        reader.type("Host", "one");
        assertEquals(List.of("1 warning", "2 errors"), reader.marks());
        assertMark(0, "warning");
        Node mark = reader.nodes("form-section-state").getFirst();
        reader.layOut();
        Node line = reader.nodes("form-section-head").getFirst();
        assertEquals(line.getLayoutBounds().getWidth(), mark.getBoundsInParent().getMaxX(), 1);
        reader.type("Remark", "x");
        reader.type("User", "root");
        assertEquals(List.of("", ""), reader.marks());
    }

    @Test
    @DisplayName("a warning keeps nobody from saving, and the status says afterwards how many there are")
    void statusWithWarnings() {
        host.setValue("one");
        user.setValue("anna");
        save();
        assertEquals(List.of("one"), stored);
        assertEquals("Saved 14:02, 1 warning", reader.status());
        assertEquals(List.of("helps the next reader"), reader.messages("Remark"));
        assertEquals("", reader.notice());

        reader.type("Remark", "x");
        save();
        assertEquals("Saved 14:02", reader.status());
    }

    @Test
    @DisplayName("nothing is checked while there is nothing to save")
    void nothingToSave() {
        form.open(() -> { });
        save();
        assertEquals("", reader.notice());
        assertEquals(List.of(), reader.messages("Host"));
    }

    @Test
    @DisplayName("the texts are the application's, and a change of them shows at once")
    void texts() {
        FormTexts texts = form.getTexts();
        reader.type("Level", "high");
        save();
        texts.setPleaseCheckText("Noch nicht gespeichert, bitte prüfen:");
        texts.setRequiredText("fehlt");
        texts.setOneErrorText("1 Fehler");
        texts.setErrorsText("{0} Fehler");
        assertEquals("Noch nicht gespeichert, bitte prüfen: [Host] [User] [Level]", reader.notice());
        assertEquals(List.of("fehlt"), reader.messages("Host"));
        assertEquals(List.of("1 Fehler", "2 Fehler"), reader.marks());

        reader.type("Host", "one");
        reader.type("User", "anna");
        reader.type("Level", "low");
        texts.setAllRightText("Alles richtig:");
        texts.setOneWarningText("1 Warnung");
        texts.setSavedWithWarningsText("Um {0} gespeichert, {1}");
        assertEquals("Alles richtig: \u2713Host \u2713User \u2713Level", reader.notice());
        assertEquals(List.of("1 Warnung", ""), reader.marks());
        save();
        assertEquals("Um 14:02 gespeichert, 1 Warnung", reader.status());
    }

    @Test
    @DisplayName("the box has its kind's colour at the edge and keeps its height, a mark has the colour of its fault")
    void look() {
        Region error = FormTestSupport.tokenSwatch("-fx-status-error");
        Region normal = FormTestSupport.tokenSwatch("-fx-status-normal");
        Region paused = FormTestSupport.tokenSwatch("-fx-status-paused");
        FormTestSupport.layOut(error, normal, paused);
        host.setValue("one");
        save();
        Region box = (Region) reader.node("form-notice-box");
        assertEquals(FormTestSupport.fill(error), box.getBorder().getStrokes().getFirst().getLeftStroke());
        assertEquals(FormTestSupport.fill(paused), markColour(0));
        assertEquals(FormTestSupport.fill(error), markColour(1));
        double height = box.getHeight();

        user.setValue("anna");
        reader.layOut();
        assertEquals(FormTestSupport.fill(normal), box.getBorder().getStrokes().getFirst().getLeftStroke());
        assertEquals(height, box.getHeight());
    }

    private Paint markColour(int section) {
        return ((Labeled) reader.nodes("form-section-state").get(section)).getTextFill();
    }

    private void assertKind(String expected) {
        for (String kind : List.of("error", "success")) {
            assertEquals(kind.equals(expected), reader.node("form-notice-box").getPseudoClassStates()
                    .contains(PseudoClass.getPseudoClass(kind)), kind);
        }
    }

    private void assertMark(int section, String expected) {
        for (String severity : List.of("error", "warning")) {
            assertEquals(severity.equals(expected), reader.nodes("form-section-state").get(section)
                    .getPseudoClassStates().contains(PseudoClass.getPseudoClass(severity)), severity);
        }
    }
}
