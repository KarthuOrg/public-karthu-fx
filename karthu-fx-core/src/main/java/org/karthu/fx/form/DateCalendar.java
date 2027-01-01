package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.skin.DatePickerSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.karthu.fx.form.date.DateFormat;

import java.time.LocalDate;
import java.time.chrono.IsoChronology;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

/**
 * The calendar of a date input: JavaFX's own, the one its {@link DatePicker} opens, with its keys and the theme's look,
 * and here without the picker's field and popup. The input shows it in a popup of its own, so that it opens, closes and
 * uses up Escape as the other inputs' popups do.
 *
 * <p>JavaFX gives its calendar only together with a picker, which the calendar reads its date from, writes the chosen
 * one into and asks to hide. So there is a picker behind it that is in no scene. A calendar is good for one opening:
 * one used again would remember the day that had the focus last and the day that was today then.
 *
 * <p><b>Keys.</b> The day with the focus takes them: the arrows move by days and weeks, Page Up and Page Down by
 * months, with Ctrl by years, Home goes to today, Enter and Space choose, and Escape closes. All of them are used up.
 *
 * <p>Not exported: the date input's implementation.
 */
final class DateCalendar {

    private final StackPane content = new StackPane();
    /** What the input does with the day the user chose. */
    private final Consumer<LocalDate> chosen;

    /**
     * Creates the calendar for one opening: the month of a date with that day selected, or this month with none
     * selected, the days outside the bounds greyed out.
     *
     * @param date   the date selected, or null for none
     * @param min    the first day that can be chosen, or null for none
     * @param max    the last day that can be chosen, or null for none
     * @param chosen what the input does with the day the user chose, also the one that was selected already
     * @param closer what Escape does
     */
    DateCalendar(LocalDate date, LocalDate min, LocalDate max, Consumer<LocalDate> chosen, Runnable closer) {
        this.chosen = chosen;
        Picker picker = new Picker(date);
        // The input's own: the picker would count as the system's locale does, such as in Buddhist years.
        picker.setChronology(IsoChronology.INSTANCE);
        picker.setDayCellFactory(unused -> new DayCell(min, max));
        content.getChildren().add(new DatePickerSkin(picker).getPopupContent());
        // Ahead of JavaFX's calendar, which hides its picker on Escape as it does after a choice.
        content.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                event.consume();
                closer.run();
            }
        });
    }

    /**
     * Returns the node that shows the calendar.
     *
     * @return the calendar's node
     */
    Region getContent() {
        return content;
    }

    /**
     * Gives a day the focus, so that the keys start there; where it cannot be chosen, the nearest day shown that can,
     * and where none can, the arrow to the month before, from which the keys still turn the months. The calendar is in
     * its scene by then.
     *
     * @param date the day, in the month shown
     */
    void focusDay(LocalDate date) {
        Node target = content.lookup(".left-button");
        long distance = Long.MAX_VALUE;
        for (Node node : content.lookupAll(".day-cell")) {
            if (node instanceof DateCell day && !day.isDisable()) {
                long days = Math.abs(ChronoUnit.DAYS.between(date, day.getItem()));
                if (days < distance) {
                    target = day;
                    distance = days;
                }
            }
        }
        target.requestFocus();
    }

    /** The picker behind the calendar, which hides it once the user chose a day. */
    private final class Picker extends DatePicker {

        private Picker(LocalDate date) {
            super(date);
        }

        /**
         * The user chose a day. Not a listener of the value, which would miss the day that was selected already.
         */
        @Override
        public void hide() {
            chosen.accept(getValue());
        }
    }

    /** A day of the calendar, greyed out where it lies outside the bounds or its year has no four digits. */
    private static final class DayCell extends DateCell {

        private final LocalDate min;
        private final LocalDate max;

        private DayCell(LocalDate min, LocalDate max) {
            this.min = min;
            this.max = max;
        }

        @Override
        public void updateItem(LocalDate day, boolean empty) {
            super.updateItem(day, empty);
            setDisable(!empty && ((min != null && day.isBefore(min)) || (max != null && day.isAfter(max))
                    || !DateFormat.canWrite(day)));
        }
    }
}
