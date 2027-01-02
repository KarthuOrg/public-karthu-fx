package org.karthu.fx.form;

import javafx.beans.InvalidationListener;

import java.util.ArrayList;
import java.util.List;

/**
 * What an input says about what it holds by itself, without a rule of the application. A form counts that as its own
 * rules and decides when the reader hears of it.
 */
final class InputReport {

    private final FormInput<?> input;

    /**
     * Creates the report of an input.
     *
     * @param input the input
     */
    InputReport(FormInput<?> input) {
        this.input = input;
    }

    /** Runs a reaction whenever the report changes other than with the value, as after another format. */
    void onChange(Runnable reaction) {
        input.getInputMessages().addListener((InvalidationListener) observable -> reaction.run());
        if (input instanceof DateInput date) {
            // Another format, in which the same text may be a date, or none.
            date.exampleTextProperty().addListener(observable -> reaction.run());
        }
    }

    /** Returns the messages of a severity, each once. */
    List<String> texts(MessageSeverity severity) {
        List<String> texts = new ArrayList<>();
        for (FieldMessage message : input.getInputMessages()) {
            if (message != null && message.severity() == severity) {
                texts.add(message.text());
            }
        }
        // This one holds its error back by itself, for a reader outside a form. What keeps a form from saving is that
        // there is one.
        if (severity == MessageSeverity.ERROR && input instanceof CronInput cron && !cron.getProblem().isEmpty()) {
            texts.add(cron.getProblem());
        }
        return texts.stream().distinct().toList();
    }
}
