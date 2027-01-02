package org.karthu.fx.form;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.EventTarget;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import org.karthu.fx.form.date.DateFormat;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

/**
 * A field for a date, without a time of day: a text field to type it in, and a calendar icon inside its frame that
 * opens a calendar to choose it from.
 *
 * <p><b>Value.</b> {@link #valueProperty()} is the text exactly as it stands in the field: what the user types stays
 * as typed, nothing typed is refused or corrected, and the empty text is no date. {@link #toDate()} reads the text as a
 * date, {@link #setDate(LocalDate)} writes one.
 *
 * <p><b>Format.</b> The field writes a date in the short form of the system's locale, as the JDK's locale data give it
 * ({@link Locale.Category#FORMAT}, as it is when the field is created), but the year always in four digits:
 * {@code 31.12.2026} in Switzerland, {@code 12/31/2026} in the United States. The application can set a
 * {@linkplain #patternProperty() pattern} of its own. A change of the pattern keeps the date, not the text: a text that
 * is a date is written again in the new format, any other text stays.
 *
 * <p><b>What is a date.</b> The field reads its own format and the ISO form ({@code 2026-12-31}), in the ISO calendar.
 * A leading zero of the day and the month may be missing, the spaces of a format may be any spaces or missing beside a
 * separator, and so may what follows the last number, such as the dot of {@code 31. 12. 2026.}. Any other text is no
 * date: a year of two digits, whose century would be a guess, a day that does not exist such as 30 February, another
 * separator.
 *
 * <p><b>A text that is no date</b> is the application's to report: the field shows no message and sets no state by
 * itself. The {@linkplain #exampleTextProperty() example}, a date in the field's format, tells the user what the field
 * reads; it belongs into a help text or a message, never into the prompt text, where it looks like a value.
 *
 * <p><b>Calendar.</b> The calendar icon, or Alt+Down in the field, opens JavaFX's calendar under the field, or above it
 * where the screen has no room below; over it only where neither side has room for a whole calendar, as in an interface
 * shown large. It opens at the month of the field's date with that day selected, or at today while the field has none. A
 * click on a day, or Enter on the day the keys moved to, writes it into the field in the field's format, closes the
 * calendar and leaves the focus in the text, the caret after the date. Escape closes the calendar, keeps the text and goes no further. The icon and
 * Alt+Down again close it too, and so do a press anywhere else in the window and the field losing the focus. Its window
 * shows only in a shown window.
 *
 * <p><b>Bounds.</b> The {@linkplain #minProperty() minimum} and the {@linkplain #maxProperty() maximum} grey out the
 * days of the calendar beyond them and check nothing: a date outside them can be typed and set, and is the
 * application's to report.
 *
 * <p><b>Binding.</b> The field can take its value from a variable through its {@linkplain #getBinding() binding},
 * shown by its shell (see {@link FieldShell}): the {@code {}} icon after the calendar icon, the chip in place of the
 * date while bound. While bound the calendar icon is disabled and no calendar opens; the text is kept, hidden, and
 * shows again after unbinding.
 *
 * <p><b>Read-only.</b> A {@linkplain #readOnlyProperty() read-only} field (see {@link FieldShell}) shows its text to
 * select and copy, without the calendar and {@code {}} icons, and opens no calendar. A calendar that shows closes when
 * the field becomes read-only, bound or disabled.
 *
 * <p><b>Texts</b>, properties with English defaults: the prompt text, empty by default, and the calendar icon's tooltip
 * <i>Choose a date (Alt+Down)</i>. The calendar names months and days in the system's language, as JavaFX does.
 *
 * <p><b>Style classes</b>, a public contract: renaming one is a breaking change (they are also listed in
 * <a href="https://github.com/KarthuOrg/public-karthu-fx/blob/main/STYLEGUIDE.md">STYLEGUIDE.md</a>,
 * <i>Form fields</i>).
 * The field carries {@code form-date-input} beside the frame's {@code form-frame} (see {@link FieldShell} for the
 * shell's classes and {@link FieldFrame} for the text field's). The calendar icon carries {@code form-date-calendar}
 * beside the frame's {@code form-frame-icon}. The calendar is JavaFX's and carries its classes, such as
 * {@code date-picker-popup} and {@code day-cell}.
 *
 * <p>Like every karthu-fx control, the field is used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class DateInput extends FieldFrame implements FormInput<String> {

    /** The shortcut of the calendar icon, pressed in the field. */
    private static final KeyCombination CALENDAR_SHORTCUT =
            new KeyCodeCombination(KeyCode.DOWN, KeyCombination.ALT_DOWN);

    /** The locale whose short form the field writes without a pattern, and whose names a pattern shows. */
    private final Locale locale;
    /** How the field writes and reads a date now: the locale's short form or the pattern's. */
    private DateFormat format;

    private final StringProperty value = new SimpleStringProperty(this, "value", "");
    private final StringProperty pattern = new PatternProperty();
    private final ReadOnlyStringWrapper exampleText = new ReadOnlyStringWrapper(this, "exampleText");
    private final StringProperty promptText = new SimpleStringProperty(this, "promptText", "");
    private final StringProperty calendarTooltipText =
            new SimpleStringProperty(this, "calendarTooltipText", "Choose a date (Alt+Down)");
    private final ObjectProperty<LocalDate> min = new SimpleObjectProperty<>(this, "min");
    private final ObjectProperty<LocalDate> max = new SimpleObjectProperty<>(this, "max");

    private final Button calendarButton = new Button();
    /** The open calendar, a new one for each opening, also where no window can show it; null while it is closed. */
    private DateCalendar calendar;
    /** The window of the open calendar; null while it is closed. */
    private FieldPopup calendarWindow;

    /**
     * Creates an empty field that writes dates in the short form of the system's locale, without bounds.
     */
    public DateInput() {
        this(Locale.getDefault(Locale.Category.FORMAT));
    }

    /**
     * Creates an empty field that writes dates in the short form of a locale. Package-private: the tests' seam, so that
     * no test depends on the machine's locale.
     *
     * @param locale the locale in place of the system's
     */
    DateInput(Locale locale) {
        this.locale = locale;
        getStyleClass().add("form-date-input");

        value.bindBidirectional(getTextField().textProperty());
        getTextField().promptTextProperty().bind(promptText);
        format = formatOf(null);
        exampleText.set(format.example());
        pattern.addListener((observable, oldPattern, newPattern) -> changeFormat(formatOf(newPattern)));

        buildCalendarIcon();
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
        // The focus gone from the text (a click or Tab elsewhere), or the window gone to the background.
        whenFocusLeaves(getTextField(), this::closeCalendar);
        getTextField().focusedProperty().addListener((observable, wasFocused, focused) -> {
            if (!focused) {
                closeCalendar();
            }
        });
        disabledProperty().addListener((observable, wasDisabled, disabled) -> {
            if (disabled) {
                closeCalendar();
            }
        });
        sceneProperty().addListener((observable, oldScene, newScene) -> closeCalendar());
    }

    // --- FormInput -----------------------------------------------------------------------------------

    /**
     * Returns the field itself, to place it in a layout.
     *
     * @return this field
     */
    @Override
    public Node getNode() {
        return this;
    }

    /**
     * The field's value: the text exactly as it stands in the field, the empty text when there is none. Setting it
     * sets the text, a date or not.
     *
     * @return the value property
     */
    @Override
    public StringProperty valueProperty() {
        return value;
    }

    /**
     * Returns the field's text.
     *
     * @return the text in the field
     */
    public String getValue() {
        return value.get();
    }

    /**
     * Sets the field's text, as it is.
     *
     * @param text the new text
     */
    public void setValue(String text) {
        value.set(text);
    }

    /**
     * Returns the date in the field: empty when the text is empty or no date (see the class description). The bounds
     * are not asked: a date before the minimum is a date.
     *
     * @return the text as a date, or empty
     */
    public Optional<LocalDate> toDate() {
        return read(value.get());
    }

    /**
     * Writes a date into the field, in the field's format.
     *
     * @param date the date, or null to empty the field
     * @throws IllegalArgumentException if the year has no four digits: before the year 0 or after 9999
     */
    public void setDate(LocalDate date) {
        value.set(date == null ? "" : write(date));
    }

    /**
     * Reads a text by the field's rule of what a date is, whatever the field holds.
     *
     * @param text the text
     * @return the date, or nothing if the text is none
     */
    Optional<LocalDate> read(String text) {
        return format.read(text);
    }

    /**
     * Writes a date in the field's format, without setting it.
     *
     * @param date the date
     * @return the text
     * @throws IllegalArgumentException if the year has no four digits
     */
    String write(LocalDate date) {
        return format.write(date);
    }

    // --- Format --------------------------------------------------------------------------------------

    /**
     * The pattern the field writes and reads dates with, in place of the short form of the system's locale (default
     * null: that form). Its letters are those of {@link java.time.format.DateTimeFormatter}: {@code d} the day and
     * {@code M} the month, twice for always two digits; {@code MMM} or {@code MMMM} the month's name and {@code EEE} or
     * {@code EEEE} the weekday's, in the language of the system's locale; {@code u} or {@code y}, any number of them,
     * the year in four digits. Text stands in single quotes. Optional parts ({@code [ ]}) there are none.
     *
     * <p>A change keeps the date, not the text: a text that is a date in the format before is written again in the new
     * one, any other text stays, and so does the text of a value the application bound.
     *
     * <p>The pattern has to tell one date from every other, so it holds the day, the month and the year, no time, and a
     * separator wherever a number may have one digit. Setting any other throws an {@link IllegalArgumentException} and
     * leaves the pattern before.
     *
     * @return the pattern property
     */
    public StringProperty patternProperty() {
        return pattern;
    }

    /**
     * Returns the field's pattern.
     *
     * @return the pattern, or null when the field writes the short form of the system's locale
     */
    public String getPattern() {
        return pattern.get();
    }

    /**
     * Sets the field's pattern; the date in the field stays.
     *
     * @param newPattern the pattern, such as {@code dd.MM.uuuu}, or null for the short form of the system's locale
     * @throws IllegalArgumentException if it is no pattern that tells one date from every other
     */
    public void setPattern(String newPattern) {
        pattern.set(newPattern);
    }

    /**
     * An example of what the field reads, for a help text or a message: a date in the field's format, always the same
     * one, 31 December 2026, whose day cannot be taken for a month. It follows the pattern.
     *
     * @return the example text property, read-only
     */
    public ReadOnlyStringProperty exampleTextProperty() {
        return exampleText.getReadOnlyProperty();
    }

    /**
     * Returns an example of what the field reads.
     *
     * @return the example, such as {@code 31.12.2026}
     */
    public String getExampleText() {
        return exampleText.get();
    }

    /** The format of a pattern, or the locale's short form for none. */
    private DateFormat formatOf(String newPattern) {
        return newPattern == null ? DateFormat.ofLocale(locale) : DateFormat.ofPattern(newPattern, locale);
    }

    /**
     * Another format: the date the text was is written again, any other text and a bound value stay. The example comes
     * last, since whoever follows it reads the field again, and would take a date not yet written again for none.
     */
    private void changeFormat(DateFormat newFormat) {
        Optional<LocalDate> date = toDate();
        format = newFormat;
        if (date.isPresent() && !value.isBound()) {
            setDate(date.get());
        }
        exampleText.set(newFormat.example());
    }

    /**
     * The pattern, checked before it is set, so that a wrong one fails where it is set and leaves the pattern and the
     * text before.
     */
    private final class PatternProperty extends SimpleStringProperty {

        private PatternProperty() {
            super(DateInput.this, "pattern");
        }

        @Override
        public void set(String newPattern) {
            formatOf(newPattern);
            super.set(newPattern);
        }
    }

    // --- Properties ----------------------------------------------------------------------------------

    /**
     * The text the empty field shows, in the prompt colour (default empty). An example of a date does not belong here:
     * in an empty field it looks like a value.
     *
     * @return the prompt text property
     */
    public StringProperty promptTextProperty() {
        return promptText;
    }

    /**
     * Returns the prompt text.
     *
     * @return the prompt text
     */
    public String getPromptText() {
        return promptText.get();
    }

    /**
     * Sets the prompt text.
     *
     * @param text the prompt text, empty or null for none
     */
    public void setPromptText(String text) {
        promptText.set(text);
    }

    /**
     * The calendar icon's tooltip and its text for a screen reader (default <i>Choose a date (Alt+Down)</i>).
     *
     * @return the calendar tooltip text property
     */
    public StringProperty calendarTooltipTextProperty() {
        return calendarTooltipText;
    }

    /**
     * Returns the calendar icon's tooltip.
     *
     * @return the tooltip text
     */
    public String getCalendarTooltipText() {
        return calendarTooltipText.get();
    }

    /**
     * Sets the calendar icon's tooltip.
     *
     * @param text the tooltip text
     */
    public void setCalendarTooltipText(String text) {
        calendarTooltipText.set(text);
    }

    // --- Bounds --------------------------------------------------------------------------------------

    /**
     * The first day the calendar offers (default null: no lower bound). The days before it are greyed out there and
     * cannot be chosen. The bound checks nothing else: an earlier date can be typed and set, and {@link #toDate()}
     * gives it; whether it is right is the application's to say.
     *
     * @return the min property
     */
    public ObjectProperty<LocalDate> minProperty() {
        return min;
    }

    /**
     * Returns the first day the calendar offers.
     *
     * @return the minimum, or null for none
     */
    public LocalDate getMin() {
        return min.get();
    }

    /**
     * Sets the first day the calendar offers.
     *
     * @param date the minimum, or null for none
     */
    public void setMin(LocalDate date) {
        min.set(date);
    }

    /**
     * The last day the calendar offers (default null: no upper bound). The days after it are greyed out there and
     * cannot be chosen; as the {@linkplain #minProperty() minimum}, the bound checks nothing else.
     *
     * @return the max property
     */
    public ObjectProperty<LocalDate> maxProperty() {
        return max;
    }

    /**
     * Returns the last day the calendar offers.
     *
     * @return the maximum, or null for none
     */
    public LocalDate getMax() {
        return max.get();
    }

    /**
     * Sets the last day the calendar offers.
     *
     * @param date the maximum, or null for none
     */
    public void setMax(LocalDate date) {
        max.set(date);
    }

    // --- Calendar ------------------------------------------------------------------------------------

    private void buildCalendarIcon() {
        calendarButton.getStyleClass().add("form-date-calendar");
        calendarButton.setGraphic(FontIcon.of(BootstrapIcons.CALENDAR3));
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(calendarTooltipText);
        calendarButton.setTooltip(tooltip);
        calendarButton.accessibleTextProperty().bind(calendarTooltipText);
        calendarButton.setOnAction(event -> toggleCalendar());
        getIcons().add(calendarButton);
        // The date is not used while bound: the icon, which acts on it, is disabled. The frame leaves the disabling of
        // the icons in getIcons() to whoever added them.
        getBinding().boundNameProperty().addListener(
                (observable, oldName, newName) -> calendarButton.setDisable(getBinding().isBound()));
    }

    /**
     * Alt+Down opens and closes the calendar. Escape closes an open one; the calendar has both keys first while its
     * window shows, and hands on what it does not use, as Alt+Down.
     */
    private void handleKey(KeyEvent event) {
        boolean used = switch (event.getCode()) {
            case ESCAPE -> closeCalendar();
            case DOWN -> CALENDAR_SHORTCUT.match(event) && toggleCalendar();
            default -> false;
        };
        if (used) {
            event.consume();
        }
    }

    /**
     * Closes the open calendar or opens the closed one.
     *
     * @return true when it did, false when no calendar may open
     */
    private boolean toggleCalendar() {
        return closeCalendar() || openCalendar();
    }

    /**
     * Opens the calendar while the user may change the value. The text takes the focus first, so that losing it closes
     * the calendar and the focus is there after a choice.
     *
     * @return true when the calendar opened
     */
    private boolean openCalendar() {
        if (!userMayChangeValue()) {
            return false;
        }
        getTextField().requestFocus();
        LocalDate date = toDate().orElse(null);
        calendar = new DateCalendar(date, min.get(), max.get(), this::chooseDay, this::closeCalendar);
        showCalendarWindow();
        calendar.focusDay(date == null ? LocalDate.now() : date);
        return true;
    }

    /**
     * Closes the calendar, if it is open; the text stays.
     *
     * @return true when the calendar was open
     */
    private boolean closeCalendar() {
        if (calendar == null) {
            return false;
        }
        calendar = null;
        hideCalendarWindow();
        return true;
    }

    /** The user chose a day: the calendar closes, and the day goes into the field, where the focus is. */
    private void chooseDay(LocalDate day) {
        closeCalendar();
        if (chooseValueByUser(value, write(day))) {
            getTextField().end();
        }
    }

    /** The calendar's window hid, by the field or by itself (the window around it hiding): the calendar is closed. */
    private void calendarWindowHidden() {
        calendar = null;
        calendarWindow = null;
    }

    /**
     * A press of the mouse in the window around the calendar while the calendar's window shows, before the press
     * reaches its target: it closes the calendar, also in the text, which the user wants to edit then, and still does
     * what it does there. Only a press on the calendar icon leaves the calendar to the click it starts, which closes
     * it: closed by the press, the click would open it again. Package-private: the tests' seam for this decision, as
     * the calendar's window shows only in a shown window.
     *
     * @param event the press
     */
    void pressedInWindow(MouseEvent event) {
        EventTarget target = event.getTarget();
        Node node = target instanceof Node pressed ? pressed : null;
        while (node != null && node != calendarButton) {
            node = node.getParent();
        }
        if (node == null) {
            closeCalendar();
        }
    }

    /**
     * Returns what the calendar's window shows, built whether or not the window ever shows. Package-private: the tests'
     * seam.
     *
     * @return the node of the open calendar
     */
    Region calendarContent() {
        return calendar.getContent();
    }

    /**
     * Shows the calendar's window at the field, in a shown window only, as a popup needs one. Package-private: the
     * tests' seam, which replaces it, so that a test opens no window.
     */
    void showCalendarWindow() {
        calendarWindow = new FieldPopup(this, calendarContent(), false, this::closeCalendar, this::calendarWindowHidden,
                this::pressedInWindow);
        calendarWindow.show();
    }

    /** Hides the calendar's window if it shows. Package-private: a tests' seam as {@link #showCalendarWindow()} is. */
    void hideCalendarWindow() {
        if (calendarWindow != null) {
            calendarWindow.hide();
            calendarWindow = null;
        }
    }

    // --- Read-only and bound -------------------------------------------------------------------------

    /**
     * Follows read-only and the binding as every frame does, and closes the calendar while the user may not choose.
     *
     * @param editable true while the user may edit the text: neither bound nor read-only
     */
    @Override
    protected void updateContentEditable(boolean editable) {
        super.updateContentEditable(editable);
        // The frame's constructor calls this hook before this field's calendar exists; none is open then.
        if (!editable) {
            closeCalendar();
        }
    }
}
