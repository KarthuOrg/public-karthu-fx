package org.karthu.fx.form;

import org.karthu.fx.form.number.NumberRules;

import java.math.BigDecimal;

/**
 * Between the text of a {@link NumberInput} and its number, by the input's own rule of what a number is: while it takes
 * whole numbers only, a text with decimals is none.
 */
final class NumberConverter implements FormConverter<String, BigDecimal> {

    private final NumberInput input;

    /**
     * Creates the converter of an input.
     *
     * @param input the input
     */
    NumberConverter(NumberInput input) {
        this.input = input;
    }

    @Override
    public BigDecimal read(String text) {
        return NumberRules.parse(text, input.isWholeNumbers()).orElseThrow(() ->
                new UnreadableValueException(
                        input.isWholeNumbers() ? FormTexts::getNoWholeNumberText : FormTexts::getNoNumberText));
    }

    @Override
    public String write(BigDecimal number) {
        // A whole number without an exponent, which the input would not take as one; else as the number writes itself,
        // so that it comes back with the decimals it had.
        boolean whole = input.isWholeNumbers() && number.stripTrailingZeros().scale() <= 0;
        return whole ? number.toBigInteger().toString() : number.toString();
    }
}
