package org.karthu.fx.form;

import java.time.LocalDate;

/**
 * Between the text of a {@link DateInput} and its date, by the input's own rule of what a date is and in the format the
 * input has at the time.
 */
final class DateConverter implements FormConverter<String, LocalDate> {

    private final DateInput input;

    /**
     * Creates the converter of an input.
     *
     * @param input the input
     */
    DateConverter(DateInput input) {
        this.input = input;
    }

    @Override
    public LocalDate read(String text) {
        return input.read(text).orElseThrow(() -> new UnreadableValueException(texts ->
                FormTexts.filled(texts.getNoDateText(), input.getExampleText())));
    }

    @Override
    public String write(LocalDate date) {
        return input.write(date);
    }
}
