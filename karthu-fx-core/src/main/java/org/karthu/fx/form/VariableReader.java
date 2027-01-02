package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.property.StringProperty;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Reads the value of a variable, a text, the way the input of a field would take it. It decides which variables fit the
 * input and what the input would hold with one.
 */
final class VariableReader {

    private final FormInput<?> input;

    /**
     * Creates the reader of an input.
     *
     * @param input the input
     */
    VariableReader(FormInput<?> input) {
        this.input = input;
    }

    /** Returns the type of the variables that fit. */
    FormVariableType getType() {
        return switch (input) {
            case NumberInput number -> FormVariableType.NUMBER;
            case DateInput date -> FormVariableType.DATE;
            case CronInput schedule -> FormVariableType.SCHEDULE;
            case PasswordInput password -> FormVariableType.SECRET;
            default -> FormVariableType.TEXT;
        };
    }

    /**
     * Runs a reaction when the input takes or shows the same value otherwise: a date or a schedule in another format, a
     * choice from other items.
     */
    void onChange(Runnable reaction) {
        InvalidationListener listener = observable -> reaction.run();
        switch (input) {
            case DateInput date -> date.exampleTextProperty().addListener(listener);
            case CronInput schedule -> schedule.formatProperty().addListener(listener);
            case ComboInput<?> choice -> choice.getItems().addListener(listener);
            default -> { }
        }
    }

    /**
     * Returns a value as the reader knows those of the field: a date in the field's format, an item of a choice as it
     * is shown in the list, and else as it is.
     */
    String written(String value) {
        return switch (input) {
            case DateInput date -> written(value, date);
            case ComboInput<?> choice -> choice.textOfItem(value).orElse(value);
            default -> value;
        };
    }

    private static String written(String value, DateInput date) {
        try {
            return date.write(LocalDate.parse(value));
        } catch (DateTimeException | IllegalArgumentException noDate) {
            // No date in the ISO form, or one of a year the field cannot write.
            return value;
        }
    }

    /** Returns what a schedule means in words, empty for a value that is none for the field. */
    String inWords(String value) {
        return input instanceof CronInput schedule ? schedule.descriptionOf(value) : "";
    }

    /**
     * Returns what the rules of an entry are asked about when its input takes a value.
     *
     * @param value the value
     * @param entry what the entry holds, in the types of its input and its own
     * @param <T>   the type of the entry's value
     * @return what they are asked about, null for an input of the application's own that holds no text: nobody knows
     *         what it would make of one
     */
    <T> Asked<T> asked(String value, EntryValue<?, T> entry) {
        if (input instanceof ComboInput<?> choice) {
            Optional<?> chosen = choice.read(value);
            return chosen.isEmpty() && !value.isBlank()
                    ? Asked.unreadable(new UnreadableValueException(FormTexts::getUnreadableText))
                    : entry.asked(chosen.orElse(null), List.of(), List.of());
        }
        if (!(input.valueProperty() instanceof StringProperty)) {
            return null;
        }
        String problem = input instanceof CronInput schedule && !value.isBlank() ? schedule.problemOf(value) : "";
        return entry.asked(written(value), problem.isEmpty() ? List.of() : List.of(problem), List.of());
    }
}
