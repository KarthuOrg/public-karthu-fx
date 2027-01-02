package org.karthu.fx.form;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * What the application asks of an entry: that it is filled in, its rules of what is wrong and what is worth a warning,
 * and when it shows at all. It decides which of them are asked about a value, and what they say together.
 *
 * @param <T> the type of the entry's value
 */
final class EntryRules<T> {

    private boolean required;
    private final List<Function<? super T, String>> errors = new ArrayList<>();
    private final List<Function<? super T, String>> warnings = new ArrayList<>();
    /** When the entry shows, null for always. */
    private BooleanSupplier condition;

    void require() {
        required = true;
    }

    boolean isRequired() {
        return required;
    }

    void addError(Function<? super T, String> rule) {
        errors.add(rule);
    }

    void addWarning(Function<? super T, String> rule) {
        warnings.add(rule);
    }

    /** Sets when the entry shows. */
    void setCondition(BooleanSupplier condition) {
        if (this.condition != null) {
            throw new IllegalStateException("the field has a condition already");
        }
        this.condition = condition;
    }

    /** Asks the application whether the entry shows now. */
    boolean wantsToShow() {
        return condition == null || condition.getAsBoolean();
    }

    /**
     * Says what is wrong with what an entry holds. A text that cannot be read and a required field that is empty say
     * only that: the rules know nothing of a value that is not there.
     *
     * @param value  what the entry holds
     * @param report what the input says by itself
     * @param texts  the form's texts
     * @return the errors, or the warnings if there is no error
     */
    List<FieldMessage> judge(EntryValue<?, T> value, InputReport report, FormTexts texts) {
        IllegalArgumentException unreadable = value.problem();
        if (unreadable != null) {
            return List.of(FieldMessage.error(wordsOf(unreadable, texts)));
        }
        T typed = value.typed();
        if (required && EntryValue.isMissing(typed)) {
            return List.of(FieldMessage.error(FormTexts.filled(texts.getRequiredText())));
        }
        Set<String> wrong = new LinkedHashSet<>(report.texts(MessageSeverity.ERROR));
        if (!Contents.isNothing(typed)) {
            ask(errors, typed, wrong);
        }
        if (!wrong.isEmpty()) {
            return wrong.stream().map(FieldMessage::error).toList();
        }
        Set<String> doubtful = new LinkedHashSet<>(report.texts(MessageSeverity.WARNING));
        ask(warnings, typed, doubtful);
        return doubtful.stream().map(FieldMessage::warning).toList();
    }

    /** What the converter said. One without words still says that something is wrong. */
    private static String wordsOf(IllegalArgumentException unreadable, FormTexts texts) {
        String words = UnreadableValueException.wordsOf(unreadable, texts);
        return words == null ? "" : words;
    }

    private static <T> void ask(List<Function<? super T, String>> rules, T value, Set<String> said) {
        for (Function<? super T, String> rule : rules) {
            String message = rule.apply(value);
            if (message != null && !message.isBlank()) {
                said.add(message);
            }
        }
    }
}
