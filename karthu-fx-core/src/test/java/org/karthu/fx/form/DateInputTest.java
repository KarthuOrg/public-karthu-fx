package org.karthu.fx.form;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.altKeyPressed;
import static org.karthu.fx.form.FormTestSupport.fill;
import static org.karthu.fx.form.FormTestSupport.firesThrough;
import static org.karthu.fx.form.FormTestSupport.keyPressed;
import static org.karthu.fx.form.FormTestSupport.layOut;
import static org.karthu.fx.form.FormTestSupport.tokenSwatch;

/**
 * The date input through its public API, without a window: the calendar's own window never shows, the calendar in it is
 * there all the same. Which text is a date in which locale is tested with the rules ({@code DateFormatTest}); here the
 * locale is the German one of Switzerland unless a test names another, never the machine's.
 */
class DateInputTest {

    private static final LocalDate THIRD_OF_JANUARY = LocalDate.of(2026, 1, 3);

    private RecordingInput field;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createField() {
        field = new RecordingInput();
    }

    // --- Value ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the value is the text as typed, never corrected, and toDate() reads it")
    void valueIsTheTextAsTyped() {
        for (String text : List.of("3.1.2026", " 03.01.2026 ", "2026-01-03")) {
            field.getTextField().setText(text);

            assertEquals(text, field.getValue());
            assertEquals(Optional.of(THIRD_OF_JANUARY), field.toDate(), text);
        }
        for (String text : List.of("", "3.1.26", "30.02.2026", "tomorrow")) {
            field.getTextField().setText(text);

            assertEquals(text, field.getValue());
            assertEquals(Optional.empty(), field.toDate(), text);
        }
        field.setValue("3.1.2026");
        assertEquals("3.1.2026", field.getTextField().getText());
        field.setValue(null);
        assertEquals(Optional.empty(), field.toDate());
    }

    @Test
    @DisplayName("setDate() writes the date in the field's format, and null empties the field")
    void setDateWritesTheText() {
        field.setDate(THIRD_OF_JANUARY);
        assertEquals("03.01.2026", field.getValue());

        field.setDate(null);
        assertEquals("", field.getValue());

        DateInput american = new DateInput(Locale.US);
        american.setDate(THIRD_OF_JANUARY);
        assertEquals("1/3/2026", american.getValue());
    }

    @Test
    @DisplayName("a date whose year four digits cannot hold is refused, and the text stays")
    void setDateRefusesALongYear() {
        field.setDate(THIRD_OF_JANUARY);

        assertThrows(IllegalArgumentException.class, () -> field.setDate(LocalDate.of(10_000, 1, 1)));

        assertEquals("03.01.2026", field.getValue());
    }

    @Test
    @DisplayName("the input says nothing about a text that is no date: no message, no state of its own")
    void saysNothingAboutAWrongText() {
        field.setValue("30.02.2026");

        assertTrue(field.getInputMessages().isEmpty());
        assertSame(FieldState.NORMAL, field.getState());
    }

    @Test
    @DisplayName("without a locale of its own the field takes the one the system formats with, not the one it speaks")
    void takesTheSystemsFormat() {
        Locale format = Locale.getDefault(Locale.Category.FORMAT);
        Locale display = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("sv-SE"));
            Locale.setDefault(Locale.Category.DISPLAY, Locale.US);
            DateInput system = new DateInput();
            system.setDate(THIRD_OF_JANUARY);
            assertEquals("2026-01-03", system.getValue());

            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("th-TH-u-ca-buddhist-nu-thai"));
            field.setDate(THIRD_OF_JANUARY);
            assertEquals("03.01.2026", field.getValue());
            assertEquals(Optional.of(THIRD_OF_JANUARY), field.toDate());
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, format);
            Locale.setDefault(Locale.Category.DISPLAY, display);
        }
    }

    // --- Pattern and example -------------------------------------------------------------------------

    @Test
    @DisplayName("another pattern keeps the date, not the text; null goes back to the locale's form")
    void patternKeepsTheDate() {
        assertNull(field.getPattern());
        field.setValue("3.1.2026");

        field.setPattern("dd/MM/yyyy");
        assertEquals("03/01/2026", field.getValue());
        assertEquals(Optional.of(THIRD_OF_JANUARY), field.toDate());

        field.setPattern("uuuu/MM/dd");
        assertEquals("2026/01/03", field.getValue());

        field.setPattern(null);
        assertEquals("03.01.2026", field.getValue());
    }

    @Test
    @DisplayName("another pattern leaves a text that was no date as it is, also where it is one now")
    void patternKeepsATextThatIsNoDate() {
        for (String text : List.of("", "tomorrow", "3/1/2026")) {
            field.setPattern(null);
            field.setValue(text);

            field.setPattern("dd/MM/yyyy");

            assertEquals(text, field.getValue());
        }
        assertEquals(Optional.of(THIRD_OF_JANUARY), field.toDate());
    }

    @Test
    @DisplayName("another pattern leaves the text alone where the application bound the value, and nothing fails")
    void patternLeavesABoundValue() {
        StringProperty model = new SimpleStringProperty("3.1.2026");
        field.valueProperty().bind(model);

        assertEquals(List.of(), failuresOf(() -> field.setPattern("dd/MM/yyyy")));

        assertEquals("3.1.2026", field.getValue());
        assertEquals(Optional.empty(), field.toDate());
    }

    @Test
    @DisplayName("a pattern that is none of a date is refused, and the one before stays")
    void refusesAWrongPattern() {
        field.setPattern("dd/MM/yyyy");
        field.setDate(THIRD_OF_JANUARY);

        for (String pattern : List.of("", "MM.uuuu", "dd.MM.uuuu HH:mm", "dd.MM.YYYY")) {
            assertThrows(IllegalArgumentException.class, () -> field.setPattern(pattern), pattern);
            assertThrows(IllegalArgumentException.class, () -> field.patternProperty().set(pattern), pattern);
        }

        assertEquals("dd/MM/yyyy", field.getPattern());
        assertEquals("03/01/2026", field.getValue());
        assertEquals(Optional.of(THIRD_OF_JANUARY), field.toDate());
    }

    @Test
    @DisplayName("the example is a date in the field's format, and follows the pattern")
    void exampleFollowsTheFormat() {
        assertEquals("31.12.2026", field.getExampleText());
        assertEquals("12/31/2026", new DateInput(Locale.US).getExampleText());

        StringProperty help = new SimpleStringProperty();
        help.bind(field.exampleTextProperty());
        field.setPattern("uuuu/MM/dd");

        assertEquals("2026/12/31", help.get());
    }

    // --- Texts ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the prompt is empty unless the application sets one, so that no example looks like a value")
    void promptText() {
        assertEquals("", field.getPromptText());
        assertEquals("", field.getTextField().getPromptText());

        field.setPromptText("Date of birth");

        assertEquals("Date of birth", field.getTextField().getPromptText());
    }

    // --- The calendar: opening and choosing ----------------------------------------------------------

    @Test
    @DisplayName("the calendar icon opens the calendar at the field's date, its day selected and ready for the keys")
    void iconOpensTheCalendarAtTheDate() {
        field.setValue("3.2.2024");
        layOut(field);

        calendarIcon().fire();

        assertTrue(field.windowShowing);
        assertEquals(LocalDate.of(2024, 2, 3), selectedDay());
        assertEquals(LocalDate.of(2024, 2, 3), focusedDay());
        assertTrue(day(LocalDate.of(2024, 2, 29)).isVisible());
        assertSame(field.getTextField(), field.getScene().getFocusOwner());
    }

    @Test
    @DisplayName("without a date, also with a text that is none, the calendar opens at today, nothing selected")
    void opensAtToday() {
        for (String text : List.of("", "30.02.2024")) {
            field.setValue(text);
            layOut(field);

            calendarIcon().fire();

            assertEquals(LocalDate.now(), focusedDay());
            assertNull(selectedDay());
            assertEquals(text, field.getValue());
            calendarIcon().fire();
        }
    }

    @Test
    @DisplayName("Alt+Down in the field opens the calendar and is used up; Down alone passes")
    void altDownOpensTheCalendar() {
        assertEquals(1, firesThrough(field, keyPressed(KeyCode.DOWN)).size());
        assertFalse(field.windowShowing);

        assertTrue(firesThrough(field, altKeyPressed(KeyCode.DOWN)).isEmpty());

        assertTrue(field.windowShowing);
    }

    @Test
    @DisplayName("a day clicked is written in the field's format, the calendar closes, the caret stands after the date")
    void clickChoosesADay() {
        field.setValue("3.2.2024");
        layOut(field);
        calendarIcon().fire();

        click(day(LocalDate.of(2024, 2, 29)), MouseButton.PRIMARY);

        assertEquals("29.02.2024", field.getValue());
        assertFalse(field.windowShowing);
        assertSame(field.getTextField(), field.getScene().getFocusOwner());
        assertEquals(10, field.getTextField().getCaretPosition());
        assertEquals("", field.getTextField().getSelectedText());
    }

    @Test
    @DisplayName("the day already in the field can be chosen too: it is written in the field's format")
    void choosesTheSelectedDay() {
        field.setValue("2024-02-03");
        layOut(field);
        calendarIcon().fire();

        click(day(LocalDate.of(2024, 2, 3)), MouseButton.PRIMARY);

        assertEquals("03.02.2024", field.getValue());
        assertFalse(field.windowShowing);
    }

    @Test
    @DisplayName("the keys move through the days and the months, and Enter chooses the day; none reaches the field")
    void keysChooseADay() {
        field.setValue("3.2.2024");
        layOut(field);
        calendarIcon().fire();

        assertTrue(calendarUsesUp(keyPressed(KeyCode.RIGHT)));
        assertEquals(LocalDate.of(2024, 2, 4), focusedDay());
        assertTrue(calendarUsesUp(keyPressed(KeyCode.DOWN)));
        assertEquals(LocalDate.of(2024, 2, 11), focusedDay());
        assertTrue(calendarUsesUp(keyPressed(KeyCode.PAGE_DOWN)));
        assertEquals(LocalDate.of(2024, 3, 11), focusedDay());
        assertEquals("3.2.2024", field.getValue());

        assertTrue(calendarUsesUp(keyPressed(KeyCode.ENTER)));
        assertTrue(calendarUsesUp(keyReleased(KeyCode.ENTER)));

        assertEquals("11.03.2024", field.getValue());
        assertFalse(field.windowShowing);
    }

    @Test
    @DisplayName("the calendar follows the field: opened again it starts at the date the field has then")
    void opensAgainAtTheNewDate() {
        field.setValue("3.2.2024");
        layOut(field);
        calendarIcon().fire();
        calendarUsesUp(keyPressed(KeyCode.PAGE_DOWN));
        calendarUsesUp(keyPressed(KeyCode.ESCAPE));

        calendarIcon().fire();
        assertEquals(LocalDate.of(2024, 2, 3), focusedDay());
        calendarIcon().fire();

        field.setValue("5.6.2025");
        calendarIcon().fire();
        assertEquals(LocalDate.of(2025, 6, 5), focusedDay());
        assertEquals(LocalDate.of(2025, 6, 5), selectedDay());
    }

    @Test
    @DisplayName("the calendar counts in the ISO calendar, whatever the system counts in")
    void calendarCountsAsTheField() {
        Locale before = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("th-TH-u-ca-buddhist"));
            field.setValue("3.2.2024");
            calendarIcon().fire();

            assertEquals(LocalDate.of(2024, 2, 3), selectedDay());
            assertTrue(calendarTexts().contains("2024"), calendarTexts().toString());
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, before);
        }
    }

    // --- The calendar: closing -----------------------------------------------------------------------

    @Test
    @DisplayName("Escape closes the calendar, keeps the text and is used up, in the calendar and in the field")
    void escapeClosesTheCalendar() {
        field.setValue("tomorrow");
        layOut(field);

        calendarIcon().fire();
        assertTrue(calendarUsesUp(keyPressed(KeyCode.ESCAPE)));
        assertFalse(field.windowShowing);
        assertEquals("tomorrow", field.getValue());
        assertSame(field.getTextField(), field.getScene().getFocusOwner());

        createField();
        field.setValue("tomorrow");
        calendarIcon().fire();
        assertTrue(firesThrough(field, keyPressed(KeyCode.ESCAPE)).isEmpty());
        assertFalse(field.windowShowing);

        assertEquals("tomorrow", field.getValue());
        assertEquals(1, firesThrough(field, keyPressed(KeyCode.ESCAPE)).size(), "closed, Escape is the window's");
    }

    @Test
    @DisplayName("the icon and Alt+Down close an open calendar and keep the text")
    void iconAndShortcutCloseTheCalendar() {
        field.setValue("3.2.2024");
        calendarIcon().fire();
        calendarIcon().fire();
        assertFalse(field.windowShowing);

        calendarIcon().fire();
        assertTrue(firesThrough(field, altKeyPressed(KeyCode.DOWN)).isEmpty());
        assertFalse(field.windowShowing);

        assertEquals("3.2.2024", field.getValue());
    }

    @Test
    @DisplayName("a press in the window closes the calendar, in the text too; one on the icon leaves it to the click")
    void pressClosesTheCalendar() {
        Label elsewhere = new Label("elsewhere");
        layOut(field, elsewhere);
        for (Node target : List.of(elsewhere, field.getTextField())) {
            calendarIcon().fire();

            field.pressedInWindow(pressOn(target));

            assertFalse(field.windowShowing, target.toString());
        }

        calendarIcon().fire();
        field.pressedInWindow(pressOn(calendarIcon().getGraphic()));
        assertTrue(field.windowShowing);
        calendarIcon().fire();
        assertFalse(field.windowShowing);
    }

    @Test
    @DisplayName("the focus moving to another field closes the calendar and leaves the text")
    void focusElsewhereClosesTheCalendar() {
        TextInput other = new TextInput();
        layOut(field, other);
        field.setValue("3.2.2024");
        calendarIcon().fire();

        other.requestFocus();

        assertFalse(field.windowShowing);
        assertEquals("3.2.2024", field.getValue());
        assertSame(other.getTextField(), field.getScene().getFocusOwner());
    }

    @Test
    @DisplayName("the calendar closes when the field is disabled, read-only, bound or taken out of its window")
    void closesWhenNothingCanBeChosen() {
        List<Runnable> ends = List.of(
                () -> field.setDisable(true),
                () -> field.getParent().setDisable(true),
                () -> field.setReadOnly(true),
                () -> field.getBinding().setBoundName("variable"),
                () -> ((Pane) field.getParent()).getChildren().clear());
        for (int i = 0; i < ends.size(); i++) {
            createField();
            layOut(field);
            calendarIcon().fire();
            assertTrue(field.windowShowing);

            ends.get(i).run();

            assertFalse(field.windowShowing, "end " + i);
        }
    }

    // --- The calendar: bounds ------------------------------------------------------------------------

    @Test
    @DisplayName("minimum and maximum grey out the days beyond them, which cannot be chosen; the bounds themselves can")
    void boundsGreyOutDays() {
        field.setValue("15.2.2024");
        field.setMin(LocalDate.of(2024, 2, 10));
        field.setMax(LocalDate.of(2024, 2, 20));
        calendarIcon().fire();

        assertTrue(day(LocalDate.of(2024, 2, 9)).isDisable());
        assertFalse(day(LocalDate.of(2024, 2, 10)).isDisable());
        assertFalse(day(LocalDate.of(2024, 2, 20)).isDisable());
        assertTrue(day(LocalDate.of(2024, 2, 21)).isDisable());

        calendarUsesUp(keyPressed(KeyCode.PAGE_DOWN));
        assertTrue(day(LocalDate.of(2024, 3, 15)).isDisable());

        click(day(LocalDate.of(2024, 3, 15)), MouseButton.PRIMARY);
        assertTrue(field.windowShowing);
        assertEquals("15.2.2024", field.getValue());
    }

    @Test
    @DisplayName("the bounds check nothing: a date beyond them is read and written, and the calendar opens at it")
    void boundsCheckNothing() {
        field.setMin(LocalDate.of(2024, 2, 10));
        field.setValue("3.2.2024");
        assertEquals(Optional.of(LocalDate.of(2024, 2, 3)), field.toDate());
        assertSame(FieldState.NORMAL, field.getState());

        calendarIcon().fire();
        assertEquals(LocalDate.of(2024, 2, 3), selectedDay());
        assertEquals(LocalDate.of(2024, 2, 10), focusedDay(), "the keys start at the nearest day that can be chosen");
        calendarIcon().fire();

        field.setDate(LocalDate.of(2024, 2, 4));
        assertEquals("04.02.2024", field.getValue());
    }

    @Test
    @DisplayName("where no day of the month can be chosen, the keys still turn to the month that has one")
    void keysLeaveAMonthWithoutDays() {
        field.setMax(LocalDate.of(2023, 12, 31));
        field.setValue("15.2.2024");
        calendarIcon().fire();
        assertNull(focusedDay());

        assertTrue(calendarUsesUp(keyPressed(KeyCode.PAGE_UP)));
        assertTrue(calendarUsesUp(keyPressed(KeyCode.PAGE_UP)));

        assertFalse(day(LocalDate.of(2023, 12, 31)).isDisable());
    }

    @Test
    @DisplayName("a day whose year the field cannot write is greyed out too")
    void daysBeyondTheLastYear() {
        field.setValue("31.12.9999");
        calendarIcon().fire();

        assertFalse(day(LocalDate.of(9999, 12, 31)).isDisable());
        assertTrue(day(LocalDate.of(10_000, 1, 1)).isDisable());
    }

    // --- Bound, read-only, disabled ------------------------------------------------------------------

    @Test
    @DisplayName("bound, read-only or disabled no calendar opens, by the icon or by Alt+Down, which passes")
    void noCalendarWhileNothingCanBeChosen() {
        List<Runnable> states = List.of(
                () -> field.getBinding().setBoundName("variable"),
                () -> field.setReadOnly(true),
                () -> field.setDisable(true));
        for (int i = 0; i < states.size(); i++) {
            createField();
            Button icon = calendarIcon();
            states.get(i).run();

            icon.fire();
            assertFalse(field.windowShowing, "state " + i);
            assertEquals(1, firesThrough(field, altKeyPressed(KeyCode.DOWN)).size(), "state " + i);
            assertFalse(field.windowShowing, "state " + i);
        }
    }

    @Test
    @DisplayName("the icon is disabled while bound, gone while read-only, and back afterwards; the text stays")
    void iconFollowsTheState() {
        field.setValue("3.1.2026");

        field.getBinding().setBoundName("variable");
        assertTrue(calendarIcon().isDisabled());
        field.getBinding().setBoundName(null);
        assertFalse(calendarIcon().isDisabled());

        field.setReadOnly(true);
        assertNull(calendarIcon());
        field.setReadOnly(false);
        assertNotNull(calendarIcon());

        assertEquals("3.1.2026", field.getValue());
    }

    @Test
    @DisplayName("a value the application bound is not written by the calendar, and nothing fails")
    void calendarLeavesABoundValue() {
        field.valueProperty().bind(new SimpleStringProperty("3.2.2024"));
        calendarIcon().fire();

        click(day(LocalDate.of(2024, 2, 29)), MouseButton.PRIMARY);

        assertEquals("3.2.2024", field.getValue());
        assertFalse(field.windowShowing);
    }

    // --- The icon ------------------------------------------------------------------------------------

    @Test
    @DisplayName("the icon is a calendar whose tooltip and accessible text are a property")
    void iconAndItsText() {
        assertEquals(BootstrapIcons.CALENDAR3, ((FontIcon) calendarIcon().getGraphic()).getIconCode());
        assertEquals("Choose a date (Alt+Down)", field.getCalendarTooltipText());
        assertEquals("Choose a date (Alt+Down)", calendarIcon().getTooltip().getText());
        assertEquals("Choose a date (Alt+Down)", calendarIcon().getAccessibleText());

        field.setCalendarTooltipText("Datum w\u00E4hlen");

        assertEquals("Datum w\u00E4hlen", calendarIcon().getTooltip().getText());
        assertEquals("Datum w\u00E4hlen", calendarIcon().getAccessibleText());
    }

    // --- Look ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("the field carries its style class beside the frame's, and its icon a trailing icon's")
    void styleClasses() {
        assertTrue(field.getStyleClass().containsAll(List.of("form-frame", "form-date-input")));
        assertTrue(calendarIcon().getStyleClass().containsAll(List.of("icon-button", "form-frame-icon")));
        assertFalse(calendarIcon().isFocusTraversable());
    }

    @Test
    @DisplayName("in both themes the calendar has the theme's colours: its frame, the selected day, a day greyed out")
    void calendarInBothThemes() {
        Appearance before = ThemeManager.getAppearance();
        try {
            for (Appearance appearance : List.of(Appearance.LIGHT, Appearance.DARK)) {
                ThemeManager.setAppearance(appearance);
                createField();
                field.setValue("15.2.2024");
                field.setMax(LocalDate.of(2024, 2, 20));
                calendarIcon().fire();
                Region border = tokenSwatch("-fx-control-border");
                Region background = tokenSwatch("-fx-field-color");
                Region accent = tokenSwatch("-fx-accent-color");
                Region text = tokenSwatch("-fx-text-color");
                Region disabled = tokenSwatch("-fx-text-disabled-color");
                layOut(border, background, accent, text, disabled, field.calendarContent());

                Region popup = (Region) field.calendarContent().lookup(".date-picker-popup");
                assertEquals(fill(border), fill(popup, 0), appearance.name());
                assertEquals(fill(background), fill(popup, 1), appearance.name());
                assertEquals(fill(accent), fill(day(LocalDate.of(2024, 2, 15))), appearance.name());
                assertEquals(fill(text), day(LocalDate.of(2024, 2, 16)).getTextFill(), appearance.name());
                assertEquals(1, glyphs(LocalDate.of(2024, 2, 16)).getOpacity(), appearance.name());
                // Dimmed too: in the dark theme the days of the months around have the disabled text colour.
                for (LocalDate day : List.of(LocalDate.of(2024, 2, 21), LocalDate.of(2024, 3, 1))) {
                    assertEquals(fill(disabled), day(day).getTextFill(), appearance.name());
                    assertEquals(0.5, glyphs(day).getOpacity(), appearance.name());
                }
            }
        } finally {
            ThemeManager.setAppearance(before);
        }
    }

    // --- Helpers -------------------------------------------------------------------------------------

    /** The text a day shows, which carries the day's opacity. */
    private Node glyphs(LocalDate date) {
        return day(date).lookup(".text");
    }

    /** Runs an action and returns what failed in its listeners, which JavaFX hands to the thread's handler. */
    private static List<Throwable> failuresOf(Runnable action) {
        List<Throwable> failures = new ArrayList<>();
        Thread thread = Thread.currentThread();
        Thread.UncaughtExceptionHandler before = thread.getUncaughtExceptionHandler();
        thread.setUncaughtExceptionHandler((failed, failure) -> failures.add(failure));
        try {
            action.run();
        } finally {
            thread.setUncaughtExceptionHandler(before);
        }
        return failures;
    }

    private Button calendarIcon() {
        return (Button) field.lookup(".form-date-calendar");
    }

    /** The calendar's cells of days: those of the month it shows and of the weeks around it. */
    private List<DateCell> days() {
        List<DateCell> days = new ArrayList<>();
        for (Node node : field.calendarContent().lookupAll(".day-cell")) {
            days.add((DateCell) node);
        }
        return days;
    }

    private DateCell day(LocalDate date) {
        return days().stream().filter(cell -> date.equals(cell.getItem())).findFirst().orElseThrow();
    }

    private LocalDate selectedDay() {
        return days().stream().filter(cell -> cell.getStyleClass().contains("selected")).map(DateCell::getItem)
                .findFirst().orElse(null);
    }

    /** The day the keys act on: the focus owner of the calendar's own scene, null when it is no day. */
    private LocalDate focusedDay() {
        return field.calendarContent().getScene().getFocusOwner() instanceof DateCell cell ? cell.getItem() : null;
    }

    /** What the calendar's labels say, such as the month and the year. */
    private List<String> calendarTexts() {
        List<String> texts = new ArrayList<>();
        for (Node node : field.calendarContent().lookupAll(".label")) {
            texts.add(((Label) node).getText());
        }
        return texts;
    }

    /**
     * Fires a key where the calendar's window hands it, at the focus owner of the calendar's scene, and returns whether
     * the calendar used it up, so that the field never sees it.
     */
    private boolean calendarUsesUp(KeyEvent event) {
        List<Event> passed = new ArrayList<>();
        EventHandler<Event> recorder = passed::add;
        Parent root = field.calendarContent().getScene().getRoot();
        root.addEventHandler(event.getEventType(), recorder);
        field.calendarContent().getScene().getFocusOwner().fireEvent(event);
        root.removeEventHandler(event.getEventType(), recorder);
        return passed.isEmpty();
    }

    private static KeyEvent keyReleased(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false);
    }

    /** A click on a node; a disabled one takes none, as the mouse never reaches it. */
    private static void click(Node node, MouseButton button) {
        if (!node.isDisabled()) {
            node.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, button));
        }
    }

    /** A press whose target is the node, as the window around the calendar sees it. */
    private static MouseEvent pressOn(Node node) {
        return mouse(MouseEvent.MOUSE_PRESSED, MouseButton.PRIMARY).copyFor(node, node);
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, MouseButton button) {
        return new MouseEvent(type, 2, 2, 2, 2, button, 1, false, false, false, false,
                button == MouseButton.PRIMARY, false, button == MouseButton.SECONDARY, false, false, true, null);
    }

    /**
     * A date input whose calendar window neither opens nor closes, as a popup needs a shown window: it records whether
     * the window would show and puts the calendar into a scene, as the window does, the tests' seam. Everything else is
     * the field's own.
     */
    private static final class RecordingInput extends DateInput {

        private boolean windowShowing;

        private RecordingInput() {
            super(Locale.forLanguageTag("de-CH"));
        }

        @Override
        void showCalendarWindow() {
            windowShowing = true;
            StackPane window = new StackPane(calendarContent());
            ThemeManager.apply(new Scene(window));
            // Gives the days the skin that handles their keys.
            window.applyCss();
        }

        @Override
        void hideCalendarWindow() {
            windowShowing = false;
        }
    }
}
