package org.karthu.fx.form;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.controlKeyPressed;
import static org.karthu.fx.form.FormTestSupport.fill;
import static org.karthu.fx.form.FormTestSupport.hasPseudoClass;
import static org.karthu.fx.form.FormTestSupport.keyPressed;
import static org.karthu.fx.form.FormTestSupport.layOut;
import static org.karthu.fx.form.FormTestSupport.onFxThread;
import static org.karthu.fx.form.FormTestSupport.shiftKeyPressed;
import static org.karthu.fx.form.FormTestSupport.tokenSwatch;

/**
 * The help of a form row: its icon at the label, how it opens and closes, what it shows and where it goes. In a scene
 * that is never shown, so the help is open without its popup on the screen; where the popup goes is a rule of its own.
 */
class FormFieldHelpTest {

    private static final String HELP = "Name or IP address of the **server**, without `http://`.";
    private static final String LONG = "One paragraph of many.\n\n".repeat(40);

    private FormField row;
    private TextInput input;
    private TextField other;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createRow() {
        input = new TextInput();
        row = new FormField("Host", input);
        row.setHelp(HELP);
        row.fieldHelp().setRest(Duration.ZERO);
        other = new TextField();
        layOut(other, row);
    }

    @AfterEach
    void backToDark() {
        ThemeManager.setAppearance(Appearance.DARK);
    }

    // --- The icon ------------------------------------------------------------------------------------

    @Test
    @DisplayName("a row has no help by default, and a null, empty or blank one is none: no icon, no room for it")
    void withoutHelpTheRowIsAsBefore() {
        FormField plain = new FormField("Host", new TextInput());
        assertEquals("", plain.getHelp());

        for (String none : new String[] {"", null, "  \n "}) {
            plain.setHelp(HELP);
            assertTrue(icon(plain).isVisible());
            plain.setHelp(none);

            assertFalse(icon(plain).isVisible());
            assertFalse(icon(plain).isManaged());
        }
    }

    @Test
    @DisplayName("with a help an icon stands after the label and after the asterisk; the row is not higher for it")
    void iconStandsAfterTheLabel() {
        FormField plain = new FormField("Host", new TextInput());
        plain.setRequired(true);
        row.setRequired(true);
        layOut(plain, row);

        assertEquals(HELP, row.getHelp());
        Bounds icon = boundsInRow(icon(row));
        assertTrue(icon.getMinX() >= boundsInRow(row.lookup(".form-field-required")).getMaxX());
        assertTrue(icon.getMaxY() <= boundsInRow(input).getMinY());
        assertTrue(icon.getWidth() > 0);
        assertEquals(plain.getHeight(), row.getHeight(), 0.01);
        assertEquals(plain.getInput().getNode().getBoundsInParent().getMinY(),
                input.getBoundsInParent().getMinY(), 0.01);
        // In the middle of the line, as its capitals, not on its base line.
        Bounds label = boundsInRow(row.lookup(".form-field-label"));
        double middle = (icon.getMinY() + icon.getMaxY()) / 2;
        assertEquals((label.getMinY() + label.getMaxY()) / 2, middle, 2);
    }

    @Test
    @DisplayName("a row without a label shows the line of the icon alone, and a narrow one shortens the label first")
    void iconWithoutALabel() {
        row.setLabel("");
        layOut(row);
        assertTrue(icon(row).getWidth() > 0);
        assertTrue(boundsInRow(icon(row)).getMaxY() <= boundsInRow(input).getMinY());

        row.setHelp("");
        layOut(row);
        assertEquals(0, input.getBoundsInParent().getMinY(), 0.01);

        row.setHelp(HELP);
        row.setLabel("The name of the server that takes the mail");
        row.setMaxWidth(120);
        layOut(row);
        assertEquals(icon(row).prefWidth(-1), icon(row).getWidth(), 0.01);
        assertTrue(boundsInRow(icon(row)).getMaxX() <= 120);
    }

    @Test
    @DisplayName("the icon is out of the tab order and says Help, in a text the application can change")
    void iconIsReadAsHelp() {
        assertFalse(icon(row).isFocusTraversable());
        assertEquals("Help", icon(row).getAccessibleText());
        assertEquals("Help", row.getHelpIconText());

        StringProperty text = new SimpleStringProperty("Hilfe");
        row.helpIconTextProperty().bind(text);

        assertEquals("Hilfe", icon(row).getAccessibleText());
    }

    // --- Opening and closing -------------------------------------------------------------------------

    @Test
    @DisplayName("the help shows while the mouse rests on the icon")
    void opensWhileTheMouseRests() {
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        assertTrue(isOpen(row));
        assertTrue(hasPseudoClass(icon(row), "showing"));

        icon(row).fireEvent(mouse(MouseEvent.MOUSE_EXITED));
        assertFalse(isOpen(row));
        assertFalse(hasPseudoClass(icon(row), "showing"));
    }

    @Test
    @DisplayName("a mouse that only passes over the icon opens nothing")
    void passingMouseOpensNothing() {
        row.fieldHelp().setRest(Duration.hours(1));

        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        assertFalse(isOpen(row));
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_EXITED));
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("by a click on the icon it stays open until a second click on it")
    void clickKeepsItOpen() {
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        click(icon(row));
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_EXITED));
        assertTrue(isOpen(row));

        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_EXITED));
        assertTrue(isOpen(row), "the mouse passes over the icon of an open help");

        click(icon(row));
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("F1 in any input opens the help and keeps it open, wherever the row lies")
    void f1OpensFromEveryInput() {
        List<FieldShell> inputs = List.of(new TextInput(), new PasswordInput(), new NumberInput(),
                new ComboInput<String>(), new EditableComboInput(), new TextAreaInput(), new PathInput(),
                new CronInput());
        for (FieldShell each : inputs) {
            FormField field = new FormField("Label", (FormInput<?>) each);
            field.setHelp(HELP);
            TabPane tabs = new TabPane(new Tab("tab", new ScrollPane(new VBox(field))));
            layOut(tabs);
            List<Event> passed = new ArrayList<>();
            tabs.getScene().addEventHandler(KeyEvent.KEY_PRESSED, passed::add);

            each.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
            assertTrue(isOpen(field), each.getClass().getSimpleName());
            each.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
            assertTrue(isOpen(field), each.getClass().getSimpleName() + ", F1 again");
            assertEquals(List.of(), passed, each.getClass().getSimpleName());
        }
    }

    @Test
    @DisplayName("F1 opens the help the mouse already shows for good")
    void f1KeepsWhatTheMouseOpened() {
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_EXITED));

        assertTrue(isOpen(row));
    }

    @Test
    @DisplayName("F1 passes on in a row without a help, with another key down, and where the input uses it itself")
    void f1PassesOn() {
        List<KeyEvent> passed = new ArrayList<>();
        row.getScene().addEventHandler(KeyEvent.KEY_PRESSED, passed::add);

        input.getFocusTarget().fireEvent(shiftKeyPressed(KeyCode.F1));
        input.getFocusTarget().fireEvent(controlKeyPressed(KeyCode.F1));
        assertEquals(2, passed.size());
        row.setHelp("");
        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
        assertEquals(3, passed.size());

        row.setHelp(HELP);
        input.addEventHandler(KeyEvent.KEY_PRESSED, Event::consume);
        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("Escape closes an open help and ends there, wherever the focus is; the next one passes on")
    void escapeClosesTheHelpFirst() {
        List<KeyEvent> heard = new ArrayList<>();
        // As a dialog around the row hears its Escape: before the field with the focus, or after it.
        row.getScene().getRoot().addEventFilter(KeyEvent.KEY_PRESSED, heard::add);
        row.getScene().addEventHandler(KeyEvent.KEY_PRESSED, heard::add);

        for (Node focus : List.of(input.getFocusTarget(), other)) {
            click(icon(row));
            focus.fireEvent(keyPressed(KeyCode.ESCAPE));
            assertFalse(isOpen(row));
            assertEquals(List.of(), heard);

            focus.fireEvent(keyPressed(KeyCode.ESCAPE));
            assertEquals(2, heard.size());
            heard.clear();
        }
    }

    @Test
    @DisplayName("in a window whose Cancel button Escape presses, the first Escape closes the help, the second cancels")
    void dialogAroundItStaysOpen() throws InterruptedException {
        onFxThread(() -> {
            List<Event> cancelled = new ArrayList<>();
            Button cancel = new Button("Cancel");
            cancel.setCancelButton(true);
            cancel.setOnAction(cancelled::add);
            layOut(row, cancel);
            new Stage().setScene(row.getScene());
            input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
            assertTrue(isOpen(row));

            input.getFocusTarget().fireEvent(keyPressed(KeyCode.ESCAPE));
            assertFalse(isOpen(row));
            assertEquals(List.of(), cancelled);

            input.getFocusTarget().fireEvent(keyPressed(KeyCode.ESCAPE));
            assertEquals(1, cancelled.size());
        });
    }

    @Test
    @DisplayName("any other key types on in the field while the help is open")
    void typingGoesOn() {
        click(icon(row));
        List<KeyEvent> heard = new ArrayList<>();
        row.getScene().addEventHandler(KeyEvent.KEY_PRESSED, heard::add);

        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F5));

        assertTrue(isOpen(row));
        assertEquals(1, heard.size());
    }

    @Test
    @DisplayName("a press elsewhere closes the help and still does its own; one in the row leaves it open")
    void pressElsewhereCloses() {
        click(icon(row));
        input.getFocusTarget().fireEvent(mouse(MouseEvent.MOUSE_PRESSED));
        assertTrue(isOpen(row), "the reader types while they read");

        List<MouseEvent> pressed = new ArrayList<>();
        Label elsewhere = new Label("elsewhere");
        ((VBox) row.getParent()).getChildren().add(elsewhere);
        elsewhere.addEventHandler(MouseEvent.MOUSE_PRESSED, pressed::add);
        elsewhere.fireEvent(mouse(MouseEvent.MOUSE_PRESSED));

        assertFalse(isOpen(row));
        assertEquals(1, pressed.size());
    }

    @Test
    @DisplayName("a help that is kept open closes the one of another row")
    void oneHelpAtATime() {
        FormField second = new FormField("Port", new NumberInput());
        second.setHelp("Usually 587.");
        second.fieldHelp().setRest(Duration.ZERO);
        layOut(row, second);

        click(icon(row));
        icon(second).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        assertTrue(isOpen(row) && isOpen(second), "the mouse alone takes no help away that was to stay");
        icon(second).fireEvent(mouse(MouseEvent.MOUSE_EXITED));

        second.getInput().getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
        assertFalse(isOpen(row));
        assertTrue(isOpen(second));
    }

    @Test
    @DisplayName("the help closes as its input is disabled, by itself or with the row, and F1 and the icon open none")
    void disabledInputHasNoHelp() {
        click(icon(row));
        input.setDisable(true);
        assertFalse(isOpen(row));
        assertTrue(icon(row).isDisabled());
        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));
        icon(row).fire();
        assertFalse(isOpen(row));

        input.setDisable(false);
        click(icon(row));
        assertTrue(isOpen(row));
        row.getParent().setDisable(true);
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("a read-only input keeps its help")
    void readOnlyInputHasHelp() {
        input.setReadOnly(true);

        input.getFocusTarget().fireEvent(keyPressed(KeyCode.F1));

        assertTrue(isOpen(row));
    }

    @Test
    @DisplayName("the help closes as its text turns empty, and follows any other change of it")
    void emptyTextCloses() {
        click(icon(row));
        row.setHelp("Another text");
        assertTrue(isOpen(row));
        assertEquals("Another text", view(row).getMarkdown());

        row.setHelp("");
        assertFalse(isOpen(row));
        row.setHelp(HELP);
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("the help closes as the row leaves its window or is hidden, such as behind another tab")
    void closesWithTheRow() {
        click(icon(row));
        VBox parent = (VBox) row.getParent();
        parent.getChildren().remove(row);
        assertFalse(isOpen(row));
        icon(row).fire();
        assertFalse(isOpen(row), "a row in no scene");

        parent.getChildren().add(row);
        click(icon(row));
        parent.setVisible(false);
        assertFalse(isOpen(row));

        Tab tab = new Tab("first", new VBox(row));
        TabPane tabs = new TabPane(tab, new Tab("second", new Label("second")));
        layOut(tabs);
        click(icon(row));
        assertTrue(isOpen(row));
        tabs.getSelectionModel().select(1);
        assertFalse(isOpen(row));
    }

    @Test
    @DisplayName("a closed help leaves nothing behind in its scene")
    void closedHelpListensToNothing() {
        click(icon(row));
        click(icon(row));
        List<KeyEvent> heard = new ArrayList<>();
        row.getScene().addEventHandler(KeyEvent.KEY_PRESSED, heard::add);

        other.fireEvent(keyPressed(KeyCode.ESCAPE));
        other.fireEvent(mouse(MouseEvent.MOUSE_PRESSED));

        assertEquals(1, heard.size());
        assertFalse(row.getScene().getProperties().containsValue(row.fieldHelp()));
    }

    // --- What it shows -------------------------------------------------------------------------------

    @Test
    @DisplayName("the help is Markdown, as high as its text, without a zoom bar, and no wider than a few words a line")
    void showsMarkdown() {
        click(icon(row));
        MarkdownView view = view(row);
        assertEquals(HELP, view.getMarkdown());
        assertTrue(view.isFitToContent());
        assertFalse(view.isZoomBarVisible());

        Region popup = popup(row);
        layOut(popup);
        double oneLine = popup.getHeight();
        row.setHelp((HELP + " ").repeat(12));
        layOut(popup);
        assertTrue(popup.getHeight() > 4 * oneLine);
        assertTrue(popup.getWidth() > 250 && popup.getWidth() <= 340, "width " + popup.getWidth());

        row.setHelp("Usually 587.");
        layOut(popup);
        assertEquals(oneLine, popup.getHeight(), 30);
        assertTrue(popup.getWidth() < 200, "a short help is a narrow one");
    }

    @Test
    @DisplayName("a link in the help goes to the handler, which something around the row can give")
    void linksGoToTheHandler() {
        List<String> followed = new ArrayList<>();
        SimpleObjectProperty<Consumer<String>> ofTheForm = new SimpleObjectProperty<>(followed::add);
        assertNull(row.getOnHelpLinkAction());
        row.onHelpLinkActionProperty().bind(ofTheForm);
        click(icon(row));

        view(row).getOnLinkAction().accept("https://example.org/");
        assertEquals(List.of("https://example.org/"), followed);

        ofTheForm.set(null);
        assertNull(view(row).getOnLinkAction());
    }

    @Test
    @DisplayName("nothing in the help is a stop of the Tab key or takes the focus, as a table or a code block could")
    void nothingInTheHelpTakesTheFocus() {
        row.setHelp("""
                See [the list](https://example.org).

                ```bash
                curl example.org
                ```

                | Port | For |
                |---|---|
                | 22 | SSH |
                """);
        layOut(other, row, popup(row));
        assertNotNull(popup(row).lookup(".markdown-code-copy"));
        assertNotNull(popup(row).lookup(".table-view"));
        assertEquals(List.of(), stops(popup(row)));
    }

    // --- Higher than the room ------------------------------------------------------------------------

    @Test
    @DisplayName("a help higher than the room gets that much and scrolls by the wheel, one that fits is as its text")
    void scrollsWithoutRoom() {
        layOut(popup(row));
        double oneLine = popup(row).getHeight();
        popup(row).setRoom(200);
        layOut(popup(row));
        assertEquals(oneLine, popup(row).getHeight());
        assertFalse(scrollBar(row).isVisible());

        row.setHelp(LONG);
        layOut(popup(row));
        assertEquals(200, popup(row).getHeight());
        assertTrue(scrollBar(row).isVisible());
        assertTrue(view(row).getHeight() > 400, "height " + view(row).getHeight());
        assertEquals(0, scrolled(row), 1);
        view(row).lookup(".markdown-text").fireEvent(wheelDown());
        assertTrue(scrolled(row) > 10, "scrolled by " + scrolled(row));

        popup(row).setRoom(5000);
        layOut(popup(row));
        assertTrue(popup(row).getHeight() > 400, "the field moved to where there is room");
        assertFalse(scrollBar(row).isVisible());
    }

    @Test
    @DisplayName("opened to stay, it goes on by Page Down and back by Page Up; every other key is the field's")
    void pages() {
        row.setHelp(LONG);
        popup(row).setRoom(200);
        layOut(other, row, popup(row));
        press(KeyCode.F1);
        List<KeyEvent> heard = new ArrayList<>();
        input.getFocusTarget().addEventFilter(KeyEvent.KEY_PRESSED, heard::add);

        press(KeyCode.PAGE_DOWN);
        double page = scrolled(row);
        assertTrue(page > 150 && page < 200, "a line of the page before stays: " + page);
        press(KeyCode.PAGE_DOWN);
        assertEquals(2 * page, scrolled(row), 2);
        press(KeyCode.PAGE_UP);
        assertEquals(page, scrolled(row), 2);
        for (int i = 0; i < 30; i++) {
            press(KeyCode.PAGE_DOWN);
        }
        assertEquals(view(row).getHeight(), scrolled(row) + 198, 2, "the end of the text at the lower edge");
        assertEquals(List.of(), heard);

        double end = scrolled(row);
        for (KeyCode code : List.of(KeyCode.DOWN, KeyCode.UP, KeyCode.SPACE, KeyCode.HOME)) {
            press(code);
        }
        // With another key down it goes to another tab of the form.
        input.getFocusTarget().fireEvent(controlKeyPressed(KeyCode.PAGE_UP));
        assertEquals(5, heard.size());
        assertEquals(end, scrolled(row), 0.1);

        press(KeyCode.ESCAPE);
        press(KeyCode.F1);
        assertEquals(0, scrolled(row), 1, "a help begins at its beginning");
    }

    @Test
    @DisplayName("Page Down is the field's while the help fits, and while it only shows under the mouse")
    void pagesOfTheField() {
        popup(row).setRoom(200);
        layOut(other, row, popup(row));
        press(KeyCode.F1);
        List<KeyEvent> heard = new ArrayList<>();
        input.getFocusTarget().addEventFilter(KeyEvent.KEY_PRESSED, heard::add);
        press(KeyCode.PAGE_DOWN);
        assertEquals(1, heard.size());
        press(KeyCode.ESCAPE);

        row.setHelp(LONG);
        layOut(other, row, popup(row));
        icon(row).fireEvent(mouse(MouseEvent.MOUSE_ENTERED));
        assertTrue(isOpen(row));
        press(KeyCode.PAGE_DOWN);
        assertEquals(2, heard.size());
        assertEquals(0, scrolled(row), 1);
        press(KeyCode.F1);
        press(KeyCode.PAGE_DOWN);
        assertEquals(3, heard.size(), "F1 itself, which keeps it open");
        assertTrue(scrolled(row) > 100);
    }

    private void press(KeyCode code) {
        input.getFocusTarget().fireEvent(keyPressed(code));
        popup(row).layout();
    }

    /** How far the reader scrolled, in pixels. */
    private static double scrolled(FormField field) {
        return popup(field).sceneToLocal(view(field).localToScene(0, 0)).getY() * -1 + 1;
    }

    private static Node scrollBar(FormField field) {
        return popup(field).lookup(".form-help-scroll > .scroll-bar:vertical");
    }

    private static ScrollEvent wheelDown() {
        return new ScrollEvent(ScrollEvent.SCROLL, 5, 5, 5, 5, false, false, false, false, false, false, 0, -40, 0, -40,
                ScrollEvent.HorizontalTextScrollUnits.NONE, 0, ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null);
    }

    private static List<Node> stops(Node node) {
        List<Node> stops = new ArrayList<>();
        if (node.isFocusTraversable() && FormReader.isShown(node)) {
            stops.add(node);
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> stops.addAll(stops(child)));
        }
        return stops;
    }

    @Test
    @DisplayName("no key ends in the help: what the reader types and copies is the field's")
    void keysPassTheHelp() {
        click(icon(row));
        layOut(popup(row));
        List<KeyEvent> heard = new ArrayList<>();
        view(row).addEventFilter(KeyEvent.ANY, heard::add);
        // A popup hands its window's keys to its own content first; what is used up there never reaches the field.
        for (KeyEvent key : List.of(controlKeyPressed(KeyCode.C), controlKeyPressed(KeyCode.A),
                keyPressed(KeyCode.SPACE), keyPressed(KeyCode.DOWN), keyPressed(KeyCode.PAGE_DOWN))) {
            List<Event> passed = new ArrayList<>();
            popup(row).getScene().setOnKeyPressed(passed::add);
            view(row).lookup(".scroll-pane").fireEvent(key);
            assertEquals(1, passed.size(), key.getCode().toString());
        }
        assertEquals(List.of(), heard);
    }

    @Test
    @DisplayName("the input's accessible help is the help as plain text, unless the application gave it one of its own")
    void helpIsReadAloud() {
        Node target = input.getFocusTarget();
        assertEquals("Name or IP address of the server, without http://.", target.getAccessibleHelp());

        row.setHelp("# Port\n\nUsually *587*, see [the list](https://example.org/ports):\n\n- 25\n- 465");
        assertEquals("Port\nUsually 587, see the list:\n25\n465", target.getAccessibleHelp());

        row.setHelp(null);
        assertNull(target.getAccessibleHelp());

        target.setAccessibleHelp("The application's");
        row.setHelp(HELP);
        assertEquals("The application's", target.getAccessibleHelp());
        row.setHelp("");
        assertEquals("The application's", target.getAccessibleHelp());
    }

    @Test
    @DisplayName("another input in the row takes the accessible help over")
    void accessibleHelpFollowsTheInput() {
        PasswordInput password = new PasswordInput();
        row.setInput(password);

        assertNull(input.getFocusTarget().getAccessibleHelp());
        assertNotNull(password.getFocusTarget().getAccessibleHelp());
        // The field that shows the password in the other's place is the same input to a screen reader.
        password.setRevealAllowed(true);
        ((Button) password.lookup(".form-password-reveal")).fire();
        assertNotNull(password.getFocusTarget().getAccessibleHelp());
    }

    // --- The look ------------------------------------------------------------------------------------

    @Test
    @DisplayName("icon and popup take the theme's colours and font, in both themes")
    void looksLikeTheTheme() {
        click(icon(row));
        for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
            ThemeManager.setAppearance(appearance);
            Region muted = tokenSwatch("-fx-text-secondary-color");
            Region accent = tokenSwatch("-fx-accent-color");
            Region border = tokenSwatch("-fx-control-border");
            Region raised = tokenSwatch("-fx-raised-color");
            Region text = tokenSwatch("-fx-text-color");
            FormField closed = new FormField("Port", new NumberInput());
            closed.setHelp("Usually 587.");
            Label plain = new Label("plain");
            FormField open = new FormField("Host", new TextInput());
            open.setHelp("Host");
            layOut(muted, accent, border, raised, text, closed, open, plain);
            click(icon(open));
            open.applyCss();
            Region popup = popup(open);
            ((VBox) plain.getParent()).getChildren().add(popup);
            plain.getParent().applyCss();

            assertEquals(fill(muted), ((FontIcon) icon(closed).getGraphic()).getIconColor(), appearance.toString());
            assertEquals(fill(accent), ((FontIcon) icon(open).getGraphic()).getIconColor(), appearance.toString());
            assertEquals(fill(border), fill(popup, 0), appearance.toString());
            assertEquals(fill(raised), fill(popup, 1), appearance.toString());
            Text shown = (Text) popup.lookup(".markdown-text");
            assertEquals(fill(text), shown.getFill(), appearance.toString());
            assertEquals(plain.getFont().getFamily(), shown.getFont().getFamily());
            assertEquals(plain.getFont().getSize(), shown.getFont().getSize(), 0.01);
        }
    }

    // --- Helpers -------------------------------------------------------------------------------------

    private static Button icon(FormField field) {
        return (Button) field.lookup(".form-field-help");
    }

    private static boolean isOpen(FormField field) {
        return field.fieldHelp().isOpen();
    }

    private static HelpPane popup(FormField field) {
        return field.fieldHelp().popupContent();
    }

    private static MarkdownView view(FormField field) {
        return (MarkdownView) ((ScrollPane) popup(field).getChildren().getFirst()).getContent();
    }

    private Bounds boundsInRow(Node node) {
        return row.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
    }

    /** A click as the mouse makes it: the press reaches the scene's filters before the icon. */
    private static void click(Node node) {
        node.fireEvent(mouse(MouseEvent.MOUSE_PRESSED));
        node.fireEvent(mouse(MouseEvent.MOUSE_RELEASED));
        node.fireEvent(mouse(MouseEvent.MOUSE_CLICKED));
    }

    private static MouseEvent mouse(EventType<MouseEvent> type) {
        boolean down = type == MouseEvent.MOUSE_PRESSED;
        return new MouseEvent(type, 1, 1, 1, 1, down || type == MouseEvent.MOUSE_RELEASED
                || type == MouseEvent.MOUSE_CLICKED ? MouseButton.PRIMARY : MouseButton.NONE, 1, false, false, false,
                false, down, false, false, true, false, true, null);
    }
}
