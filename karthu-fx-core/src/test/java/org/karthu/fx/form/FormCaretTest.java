package org.karthu.fx.form;

import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;
import org.karthu.fx.theme.ThemeManager;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * A reader who gets their field back goes on typing where they were: the caret and what they marked are as they left
 * them, and the next key replaces nothing. JavaFX marks the whole text of a field that gets the focus other than by
 * the mouse.
 */
class FormCaretTest {

    private final Form form = new Form();
    private final Button records = new Button("Another record");
    private final Scene scene = new Scene(new VBox(records, form));
    private final TextInput hostInput = new TextInput();
    private FormSection section;
    private FormEntry<String> host;
    private CompletableFuture<FormAnswer> server = CompletableFuture.completedFuture(FormAnswer.done());

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        section = form.addSection("Server");
        host = section.add("Host", 6, hostInput);
        form.setOnSave(() -> server);
        form.setLeaveQuestion(request -> Choice.KEEP_EDITING);
        ThemeManager.apply(scene);
    }

    private void open(Runnable fill) {
        form.open(() -> {
            host.setValue("smtp.example.org");
            fill.run();
        });
        layOut();
    }

    private void layOut() {
        scene.getRoot().applyCss();
        scene.getRoot().resize(860, 700);
        scene.getRoot().layout();
    }

    /** The reader goes into a text and has the caret at a place, with what is between it and the anchor marked. */
    private static void goInto(Node control, TextInputControl text, int anchor, int caret) {
        control.requestFocus();
        text.selectRange(anchor, caret);
    }

    /** What a key does in a text: it takes the place of what is marked. */
    private static void key(TextInputControl text, String typed) {
        text.replaceSelection(typed);
    }

    private TextInputControl hostText() {
        return (TextInputControl) hostInput.getFocusTarget();
    }

    /** The reader goes to the list of the records, chooses another one, and then to stay. */
    private void chooseAnotherAndStay() {
        records.requestFocus();
        form.leave(() -> { });
        layOut();
    }

    private static void assertPlace(TextInputControl text, int anchor, int caret, String where) {
        assertEquals(anchor + " to " + caret, text.getAnchor() + " to " + text.getCaretPosition(), where);
    }

    private Node node(String styleClass) {
        return form.lookup("." + styleClass);
    }

    /** Presses a button, which takes the focus to it first, as the mouse does. */
    private void press(String styleClass) {
        Button button = (Button) node(styleClass);
        button.requestFocus();
        button.fire();
        layOut();
    }

    // --- Ways back -----------------------------------------------------------------------------------

    @Test
    @DisplayName("Keep editing: the next key goes on where the reader was, and replaces nothing")
    void keepEditing() {
        open(() -> { });
        goInto(hostText(), hostText(), 16, 16);
        key(hostText(), "x");
        chooseAnotherAndStay();
        assertSame(hostText(), scene.getFocusOwner());
        key(hostText(), "y");
        assertEquals("smtp.example.orgxy", host.getValue());
    }

    @Test
    @DisplayName("what the reader had marked is marked again, from the side they began at")
    void marked() {
        open(() -> { });
        goInto(hostText(), hostText(), 12, 5);
        key(hostText(), "s");
        hostText().selectRange(6, 0);
        chooseAnotherAndStay();
        assertPlace(hostText(), 6, 0, "marked towards the start");
        chooseAnotherAndStay();
        assertPlace(hostText(), 6, 0, "a second time");
    }

    @Test
    @DisplayName("the icon that closes what the form says, and Save and Discard that turn grey, give the field back so")
    void closedAndGrey() {
        open(() -> { });
        server = CompletableFuture.completedFuture(FormAnswer.failed("The folder is full."));
        goInto(hostText(), hostText(), 4, 4);
        key(hostText(), "1");
        press("form-save");
        assertSame(node("form-save"), scene.getFocusOwner());
        press("form-notice-close");
        assertSame(hostText(), scene.getFocusOwner());
        assertPlace(hostText(), 5, 5, "closed");

        server = new CompletableFuture<>();
        press("form-save");
        server.complete(FormAnswer.done());
        assertSame(hostText(), scene.getFocusOwner());
        assertPlace(hostText(), 5, 5, "saved");

        key(hostText(), "2");
        press("form-discard");
        assertSame(hostText(), scene.getFocusOwner());
        assertEquals("smtp1.example.org", hostText().getText());
        assertEquals("", hostText().getSelectedText());
    }

    @Test
    @DisplayName("the application gives the field back so too, and a record just opened marks its first field as ever")
    void requestFocus() {
        open(() -> { });
        goInto(hostText(), hostText(), 2, 2);
        records.requestFocus();
        form.requestFocus();
        assertPlace(hostText(), 2, 2, "the same record");

        records.requestFocus();
        open(() -> { });
        form.requestFocus();
        assertEquals("smtp.example.org", hostText().getSelectedText());
    }

    @Test
    @DisplayName("a reader who came by Tab had the whole text marked, and has it again")
    void markedByTab() {
        open(() -> { });
        host.setValue("mail");
        records.requestFocus();
        hostText().requestFocus();
        chooseAnotherAndStay();
        assertEquals("mail", hostText().getSelectedText());
    }

    // --- Another text by now -------------------------------------------------------------------------

    @Test
    @DisplayName("in a text that changed meanwhile nothing is marked, and the caret is not past its end")
    void changedMeanwhile() {
        open(() -> { });
        host.setValue("smtp.example.org2");
        goInto(hostText(), hostText(), 3, 8);
        records.requestFocus();
        host.setValue("mail");
        form.leave(() -> { });
        assertPlace(hostText(), 4, 4, "shorter");

        hostText().selectRange(0, 2);
        records.requestFocus();
        host.setValue("smtp.example.com");
        form.leave(() -> { });
        assertPlace(hostText(), 2, 2, "longer");

        hostText().end();
        records.requestFocus();
        host.setValue("smtp.example.com:465");
        form.leave(() -> { });
        assertPlace(hostText(), 20, 20, "the end is still the end");

        goInto(hostText(), hostText(), 19, 19);
        hostText().deleteNextChar();
        records.requestFocus();
        host.setValue("smtp.example.com:4650");
        form.leave(() -> { });
        assertPlace(hostText(), 21, 21, "the end, since the last character went");
    }

    // --- Every kind of field -------------------------------------------------------------------------

    @Test
    @DisplayName("so it is in a password, masked and revealed, a long text and a choice that can be typed")
    void otherInputs() {
        PasswordInput password = new PasswordInput();
        password.setRevealAllowed(true);
        FormEntry<String> secret = section.add("Password", 6, password);
        TextAreaInput area = new TextAreaInput();
        FormEntry<String> text = section.add("Text", 6, area);
        EditableComboInput combo = new EditableComboInput();
        FormEntry<String> kind = section.add("Kind", 6, combo);
        open(() -> {
            secret.setValue("secret");
            text.setValue("one\ntwo");
            kind.setValue("smtp");
        });

        TextInputControl masked = (TextInputControl) password.getFocusTarget();
        goInto(masked, masked, 6, 6);
        key(masked, "1");
        chooseAnotherAndStay();
        assertSame(masked, scene.getFocusOwner());
        assertPlace(masked, 7, 7, "masked");

        Button eye = (Button) password.lookup(".form-password-reveal");
        masked.selectRange(2, 2);
        eye.requestFocus();
        chooseAnotherAndStay();
        assertSame(masked, scene.getFocusOwner(), "an icon of the field is no place to type");
        assertPlace(masked, 2, 2, "by way of the icon");

        eye.fire();
        TextInputControl plain = (TextInputControl) password.getFocusTarget();
        plain.selectRange(1, 3);
        chooseAnotherAndStay();
        assertSame(masked, scene.getFocusOwner(), "it is masked again");
        assertPlace(masked, 1, 3, "revealed before");

        TextInputControl lines = (TextInputControl) area.getFocusTarget();
        goInto(lines, lines, 5, 4);
        chooseAnotherAndStay();
        assertSame(lines, scene.getFocusOwner());
        assertPlace(lines, 5, 4, "a long text");

        ComboBox<?> box = (ComboBox<?>) combo.getFocusTarget();
        goInto(box, box.getEditor(), 4, 4);
        key(box.getEditor(), "s");
        chooseAnotherAndStay();
        assertSame(box, scene.getFocusOwner());
        assertPlace(box.getEditor(), 5, 5, "a choice");
    }

    @Test
    @DisplayName("so it is in a control of the application's, in the very part the reader was in while it is there")
    void otherControls() {
        Property<String> value = new SimpleStringProperty("");
        TextField first = new TextField("first");
        TextField second = new TextField("second");
        HBox both = new HBox(first, second);
        section.add("Both", 6, new NodeInput<>(both, value));
        Spinner<Integer> spinner = new Spinner<>(0, 1000, 100);
        spinner.setEditable(true);
        section.add("Count", 6, new NodeInput<>(spinner, new SimpleObjectProperty<Integer>()));
        DatePicker day = new DatePicker();
        section.add("Day", 6, new NodeInput<>(day, day.valueProperty()));
        open(() -> day.setValue(LocalDate.of(2027, 1, 2)));
        host.setValue("a change");

        goInto(second, second, 2, 2);
        chooseAnotherAndStay();
        assertSame(second, scene.getFocusOwner());
        assertPlace(second, 2, 2, "the second part");

        records.requestFocus();
        both.getChildren().remove(second);
        form.leave(() -> { });
        assertSame(first, scene.getFocusOwner(), "the part is gone");

        goInto(spinner, spinner.getEditor(), 3, 3);
        chooseAnotherAndStay();
        assertSame(spinner, scene.getFocusOwner());
        assertPlace(spinner.getEditor(), 3, 3, "a spinner");

        goInto(day, day.getEditor(), 2, 4);
        chooseAnotherAndStay();
        assertSame(day, scene.getFocusOwner());
        assertPlace(day.getEditor(), 2, 4, "a date picker");
    }

    // --- Tabs ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("each tab keeps its own place, which a reader gets back by the tab and by Keep editing")
    void tabs() {
        Form tabbed = new Form();
        PasswordInput password = new PasswordInput();
        password.setRevealAllowed(true);
        FormEntry<String> secret = tabbed.addTab("Login").addSection("Login").add("Password", 6, password);
        TextInput folderInput = new TextInput();
        FormEntry<String> folder = tabbed.addTab("Files").addSection("Files").add("Folder", 6, folderInput);
        tabbed.setLeaveQuestion(request -> Choice.KEEP_EDITING);
        ((VBox) scene.getRoot()).getChildren().add(tabbed);
        tabbed.open(() -> {
            secret.setValue("secret");
            folder.setValue("/in");
        });
        layOut();
        TextInputControl masked = (TextInputControl) password.getFocusTarget();
        TextInputControl path = (TextInputControl) folderInput.getFocusTarget();

        goInto(masked, masked, 6, 6);
        key(masked, "1");
        ((Button) password.lookup(".form-password-reveal")).fire();
        ((TextInputControl) password.getFocusTarget()).selectRange(4, 2);
        press(tabbed, KeyCode.PAGE_DOWN);
        assertSame(path, scene.getFocusOwner());
        path.selectRange(1, 1);
        press(tabbed, KeyCode.PAGE_DOWN);
        assertSame(masked, scene.getFocusOwner());
        assertPlace(masked, 4, 2, "it was revealed as the reader left it");

        records.requestFocus();
        tabbed.leave(() -> { });
        assertSame(masked, scene.getFocusOwner());
        assertPlace(masked, 4, 2, "the tab in front");

        press(tabbed, KeyCode.PAGE_DOWN);
        assertSame(path, scene.getFocusOwner());
        assertPlace(path, 1, 1, "the other tab");
        press(tabbed, KeyCode.PAGE_DOWN);
        assertSame(masked, scene.getFocusOwner());
        assertPlace(masked, 4, 2, "back again");

        records.requestFocus();
        secret.setValue("another secret");
        press(tabbed, KeyCode.PAGE_DOWN);
        press(tabbed, KeyCode.PAGE_DOWN);
        assertPlace(masked, 2, 2, "another text by now");
    }

    private void press(Form tabbed, KeyCode code) {
        tabbed.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false));
        layOut();
    }
}
