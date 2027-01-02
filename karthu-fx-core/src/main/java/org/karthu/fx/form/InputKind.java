package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.property.StringProperty;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What a form has to know of an input that not every input can say of itself: which variables fit it, what it would
 * make of the value of one, a text, and what is wrong with what it holds without a rule of the application. This class
 * is what holds for most of them. An input that differs has its own below, which says all that is different about it.
 */
sealed class InputKind {

    private final FormInput<?> input;
    private final FormVariableType variableType;

    private InputKind(FormInput<?> input, FormVariableType variableType) {
        this.input = input;
        this.variableType = variableType;
    }

    /** Returns the kind of an input. */
    static InputKind of(FormInput<?> input) {
        return switch (input) {
            case NumberInput number -> new InputKind(number, FormVariableType.NUMBER);
            case PasswordInput password -> new InputKind(password, FormVariableType.SECRET);
            case DateInput date -> new OfDate(date);
            case CronInput schedule -> new OfSchedule(schedule);
            case ComboInput<?> choice -> new OfChoice(choice);
            default -> new InputKind(input, FormVariableType.TEXT);
        };
    }

    /** Whether nobody may see what the input holds. */
    final boolean isSecret() {
        return variableType == FormVariableType.SECRET;
    }

    // --- What the input says by itself ---------------------------------------------------------------

    /** Runs a reaction whenever what the input says changes, also other than with its value. */
    final void onChange(Runnable reaction) {
        input.getInputMessages().addListener((InvalidationListener) observable -> reaction.run());
        onReadOtherwise(reaction);
    }

    /**
     * Returns the messages of a severity, each once. A form counts them as its own rules and decides when the reader
     * hears of them.
     */
    final List<String> texts(MessageSeverity severity) {
        List<String> texts = new ArrayList<>();
        for (FieldMessage message : input.getInputMessages()) {
            if (message != null && message.severity() == severity) {
                texts.add(message.text());
            }
        }
        if (severity == MessageSeverity.ERROR && !problem().isEmpty()) {
            texts.add(problem());
        }
        return texts.stream().distinct().toList();
    }

    /** Returns what is wrong with what the input holds and is not among its messages, empty for nothing. */
    String problem() {
        return "";
    }

    // --- The value of a variable ---------------------------------------------------------------------

    /** Returns the type of the variables that fit. */
    final FormVariableType getVariableType() {
        return variableType;
    }

    /** Runs a reaction when the input takes or shows the same value otherwise, as in another format. */
    void onReadOtherwise(Runnable reaction) {
    }

    /** Returns a value as the reader knows those of the field. */
    String written(String value) {
        return value;
    }

    /** Returns what a value means in words, empty where there is nothing to add to it. */
    String inWords(String value) {
        return "";
    }

    /** Returns what would be wrong with a value that is not blank, empty for nothing. */
    String problemOf(String value) {
        return "";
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
    <T> ValueToCheck<T> toCheck(String value, EntryValue<?, T> entry) {
        if (!(input.valueProperty() instanceof StringProperty)) {
            return null;
        }
        String problem = value.isBlank() ? "" : problemOf(value);
        return entry.toCheck(written(value), problem.isEmpty() ? List.of() : List.of(problem), List.of());
    }

    // --- The inputs that differ ----------------------------------------------------------------------

    /** A date, which a variable has in the ISO form and the field in its own format. */
    private static final class OfDate extends InputKind {

        private final DateInput date;

        private OfDate(DateInput date) {
            super(date, FormVariableType.DATE);
            this.date = date;
        }

        @Override
        void onReadOtherwise(Runnable reaction) {
            date.exampleTextProperty().addListener(observable -> reaction.run());
        }

        @Override
        String written(String value) {
            try {
                return date.write(LocalDate.parse(value));
            } catch (DateTimeException | IllegalArgumentException noDate) {
                // No date in the ISO form, or one of a year the field cannot write.
                return value;
            }
        }
    }

    /**
     * A schedule. The input holds its error back by itself, for a reader outside a form. What keeps a form from saving
     * is that there is one.
     */
    private static final class OfSchedule extends InputKind {

        private final CronInput schedule;

        private OfSchedule(CronInput schedule) {
            super(schedule, FormVariableType.SCHEDULE);
            this.schedule = schedule;
        }

        @Override
        void onReadOtherwise(Runnable reaction) {
            schedule.formatProperty().addListener(observable -> reaction.run());
        }

        @Override
        String problem() {
            return schedule.getProblem();
        }

        @Override
        String inWords(String value) {
            return schedule.descriptionOf(value);
        }

        @Override
        String problemOf(String value) {
            return schedule.problemOf(value);
        }
    }

    /** A choice, for which a variable has the name of an item or the text it is shown with. */
    private static final class OfChoice extends InputKind {

        private final ComboInput<?> choice;

        private OfChoice(ComboInput<?> choice) {
            super(choice, FormVariableType.TEXT);
            this.choice = choice;
        }

        @Override
        void onReadOtherwise(Runnable reaction) {
            choice.getItems().addListener((InvalidationListener) observable -> reaction.run());
        }

        @Override
        String written(String value) {
            return choice.textOfItem(value).orElse(value);
        }

        @Override
        <T> ValueToCheck<T> toCheck(String value, EntryValue<?, T> entry) {
            Optional<?> chosen = choice.read(value);
            return chosen.isEmpty() && !value.isBlank()
                    ? ValueToCheck.unreadable(new UnreadableValueException(FormTexts::getUnreadableText))
                    : entry.toCheck(chosen.orElse(null), List.of(), List.of());
        }
    }
}
