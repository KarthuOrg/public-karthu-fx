package org.karthu.fx.form;

import java.util.function.Function;

/**
 * Says that what an input holds cannot be read as the type of its entry, in words an application can translate: they
 * come from the {@link FormTexts} of the form in which the field stands. The converters of the library throw it; one of
 * an application has its words in the message of any {@link IllegalArgumentException}.
 */
final class UnreadableValueException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;
    /** The words outside a form, where nobody has other texts. */
    private static final FormTexts DEFAULTS = new FormTexts();

    private final transient Function<FormTexts, String> words;

    /**
     * Creates the exception.
     *
     * @param words gives the words from the texts of a form, which follow the label of the field
     */
    UnreadableValueException(Function<FormTexts, String> words) {
        super(words.apply(DEFAULTS));
        this.words = words;
    }

    /** Returns what a converter said, in the words of a form's texts if it left them to the form or has none. */
    static String wordsOf(IllegalArgumentException unreadable, FormTexts texts) {
        String words = unreadable instanceof UnreadableValueException own && own.words != null
                ? own.words.apply(texts) : unreadable.getMessage();
        return words == null || words.isBlank() ? FormTexts.filled(texts.getUnreadableText()) : words;
    }
}
