package org.karthu.fx.form;

import org.karthu.fx.form.number.NumberRules;
import org.karthu.fx.form.path.PathRules;

import java.math.BigDecimal;
import java.nio.file.Path;

/**
 * Turns what an input holds into the type an application works with, and back, for an entry of a {@link Form} whose
 * value has another type than its input's: a whole number from a {@link NumberInput}, a {@code Path} from a
 * {@link PathInput}, an address or an amount from a {@link TextInput}.
 *
 * <pre>{@code
 * FormEntry<Integer> port = server.add("Port", 2, new NumberInput(), FormConverter.wholeNumber());
 * }</pre>
 *
 * <p>A converter is asked about values only: nothing, which is null and the empty text, is no value in either
 * direction, and the form handles it. An empty collection is a value.
 *
 * @param <V> the type of the input's value
 * @param <T> the type of the entry's value
 * @since 1.1.0-RC3
 */
public interface FormConverter<V, T> {

    /**
     * Reads what the input holds.
     *
     * @param value the input's value, neither null nor the empty text
     * @return the value of the entry
     * @throws IllegalArgumentException when it cannot be read; the message of an {@code IllegalArgumentException}
     *                                  itself is shown to the form's reader as it is, in words that follow the label,
     *                                  such as <i>is no whole number</i>. Some methods of the JDK throw one that
     *                                  repeats the text, such as {@code UUID.fromString}: catch that and throw one in
     *                                  words of your own. Without a message, for a subclass, such as the
     *                                  {@code NumberFormatException} of {@code Integer.valueOf}, and for whatever
     *                                  else a converter throws, which is logged, the form says that it
     *                                  {@linkplain FormTexts#unreadableTextProperty() <i>cannot be read</i>}, and so
     *                                  it always does in a {@link PasswordInput}
     */
    T read(V value);

    /**
     * Writes a value the way the input holds it.
     *
     * @param value the value of the entry, never null
     * @return the input's value
     */
    V write(T value);

    /**
     * Returns a converter between a text and a whole number, for a {@link NumberInput} or a {@link TextInput}. It reads
     * what a number input with {@linkplain NumberInput#wholeNumbersProperty() whole numbers} takes as a number, an
     * optional sign and digits, as far as an {@code int} reaches.
     *
     * @return the converter
     */
    static FormConverter<String, Integer> wholeNumber() {
        return new FormConverter<>() {
            @Override
            public Integer read(String text) {
                BigDecimal number = NumberRules.parse(text, true)
                        .orElseThrow(() -> new UnreadableValueException(FormTexts::getNoWholeNumberText));
                try {
                    return number.intValueExact();
                } catch (ArithmeticException beyondInt) {
                    throw new UnreadableValueException(
                            number.signum() < 0 ? FormTexts::getTooSmallText : FormTexts::getTooLargeText);
                }
            }

            @Override
            public String write(Integer number) {
                return number.toString();
            }
        };
    }

    /**
     * Returns a converter between a text and a path, for a {@link PathInput}. It reads the text as it is, as
     * {@link PathInput#toPath()} does, so a relative path stays relative, and writes a path as it writes itself.
     *
     * @return the converter
     */
    static FormConverter<String, Path> path() {
        return new FormConverter<>() {
            @Override
            public Path read(String text) {
                return PathRules.parse(text)
                        .orElseThrow(() -> new UnreadableValueException(FormTexts::getNoPathText));
            }

            @Override
            public String write(Path path) {
                return path.toString();
            }
        };
    }
}
