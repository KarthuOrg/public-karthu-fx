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

    /** A rule, which says nothing while it throws. */
    private record Rule<T>(Function<? super T, String> function, GuardedCall guard) {

        private String ask(T value) {
            return guard.ask(() -> function.apply(value), null);
        }
    }

    /** The field the rules are about, for the log. */
    private final String field;
    private final FormLog log;
    /** When the entry has to be filled in, null for never. */
    private BooleanSupplier requiredCondition;
    private final GuardedCall requiredGuard;
    /** What that condition said last. */
    private boolean required;
    private final List<Rule<T>> errors = new ArrayList<>();
    private final List<Rule<T>> warnings = new ArrayList<>();
    /** When the entry shows, null for always. */
    private BooleanSupplier condition;
    private final GuardedCall conditionGuard;
    /** What the condition said last. */
    private boolean shows = true;

    /**
     * Creates the rules of an entry, none at first.
     *
     * @param label the label of its field
     * @param log   takes note of those that fail
     */
    EntryRules(String label, FormLog log) {
        field = "the field \"" + label + "\"";
        this.log = log;
        conditionGuard = new GuardedCall("the condition of " + field, log);
        requiredGuard = new GuardedCall("the condition under which one has to fill in " + field, log);
    }

    /** Sets when the entry has to be filled in. */
    void require(BooleanSupplier condition) {
        if (requiredCondition != null) {
            throw new IllegalStateException("it was said already when " + field + " has to be filled in");
        }
        requiredCondition = condition;
    }

    /** Asks the application whether the entry has to be filled in now. A condition that throws keeps to its answer. */
    void decideWhetherRequired() {
        if (requiredCondition != null) {
            required = requiredGuard.ask(requiredCondition::getAsBoolean, required);
        }
    }

    /** Whether the entry has to be filled in, as {@linkplain #decideWhetherRequired() decided} last. */
    boolean isRequired() {
        return required;
    }

    void addError(Function<? super T, String> rule) {
        errors.add(new Rule<>(rule, new GuardedCall("an error rule of " + field, log)));
    }

    void addWarning(Function<? super T, String> rule) {
        warnings.add(new Rule<>(rule, new GuardedCall("a warning rule of " + field, log)));
    }

    /** Sets when the entry shows. */
    void setCondition(BooleanSupplier condition) {
        if (this.condition != null) {
            throw new IllegalStateException("the field has a condition already");
        }
        this.condition = condition;
    }

    /** Asks the application whether the entry shows now. A condition that throws keeps to its last answer. */
    boolean wantsToShow() {
        if (condition != null) {
            shows = conditionGuard.ask(condition::getAsBoolean, shows);
        }
        return shows;
    }

    /**
     * Says what is wrong with what an entry holds. A text that cannot be read and a required field that is empty say
     * only that: the rules know nothing of a value that is not there.
     *
     * @param held   what the entry holds
     * @param needed whether it is an error that the entry holds nothing
     * @param texts  the form's texts
     * @return the errors, or the warnings if there is no error
     */
    List<FieldMessage> judge(ValueToCheck<T> held, boolean needed, FormTexts texts) {
        if (held.unreadable() != null) {
            return List.of(FieldMessage.error(UnreadableValueException.wordsOf(held.unreadable(), texts)));
        }
        if (needed && held.missing()) {
            return List.of(FieldMessage.error(FormTexts.filled(texts.getRequiredText())));
        }
        Set<String> wrong = new LinkedHashSet<>(held.errors());
        if (!CollectionValues.isNothing(held.value())) {
            ask(errors, held.value(), wrong);
        }
        if (!wrong.isEmpty()) {
            return wrong.stream().map(FieldMessage::error).toList();
        }
        Set<String> doubtful = new LinkedHashSet<>(held.warnings());
        ask(warnings, held.value(), doubtful);
        return doubtful.stream().map(FieldMessage::warning).toList();
    }

    private static <T> void ask(List<Rule<T>> rules, T value, Set<String> said) {
        for (Rule<T> rule : rules) {
            String message = rule.ask(value);
            if (message != null && !message.isBlank()) {
                said.add(message);
            }
        }
    }
}
