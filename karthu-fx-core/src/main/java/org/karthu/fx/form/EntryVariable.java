package org.karthu.fx.form;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The variable from which an entry takes its value in place of what is typed, if it takes one. It keeps the input's
 * binding, which knows names only, in step with the application's list: it decides which variables the field offers,
 * whether the one it has is gone, and what the reader is told about its value.
 */
final class EntryVariable {

    /** How much of a value stands beside its name in the list, which is as wide as its longest line. */
    private static final int LENGTH_IN_LIST = 60;
    /** How much of a value stands under the field, where it wraps. */
    private static final int LENGTH_AT_FIELD = 200;

    /** What would end a line or tear it apart. */
    private static final Pattern BREAK = Pattern.compile("\\s*\\R\\s*|\\t+");

    /** The field the variable is for, for the log and in a refusal. */
    private final String field;
    private final FieldBinding binding;
    private final VariableReader reader;
    private final GuardedCall filterGuard;
    /** Which of the variables that fit the field offers, null while it offers none. */
    private Predicate<? super FormVariable> filter;
    /** What the list of the field was last made of, null when it has to be made anew. */
    private List<Object> offered;
    /** The variable the field has, null for none and for one that is gone. */
    private FormVariable current;

    /**
     * Creates the variable of a field, which offers and has none at first.
     *
     * @param label the label of the field
     * @param input its input
     * @param log   takes note of a filter that fails
     */
    EntryVariable(String label, FormInput<?> input, FormLog log) {
        field = "the field \"" + label + "\"";
        binding = input.getBinding();
        reader = new VariableReader(input);
        filterGuard = new GuardedCall("the filter of the variables of " + field, log);
        reader.onChange(() -> offered = null);
    }

    // --- Which one -----------------------------------------------------------------------------------

    /** Has the field offer the variables that fit it and pass a filter. */
    void offer(Predicate<? super FormVariable> filter) {
        if (!binding.isEverBindable()) {
            throw new IllegalStateException(field + " has an input that cannot take its value from a variable");
        }
        if (this.filter != null) {
            throw new IllegalStateException(field + " is bindable already");
        }
        this.filter = filter;
        binding.setBindable(true);
    }

    /** Returns the name of the variable the field has, be it there or gone, null for none. */
    String getName() {
        return binding.getBoundName();
    }

    boolean isBound() {
        return binding.isBound();
    }

    /** Has the field take its value from the variable of a name, or from none for null and a blank name. */
    void setName(String name) {
        boolean none = name == null || name.isBlank();
        if (!none && filter == null) {
            throw new IllegalStateException(field + " is not bindable: it cannot have the variable \"" + name + "\"");
        }
        binding.setBoundName(none ? null : name);
    }

    /** Has the field have again what it {@linkplain #getName() had}. */
    void restoreName(String name) {
        binding.setBoundName(name);
    }

    /** Runs a reaction when the field gets another variable, or none any more. */
    void onChange(Runnable reaction) {
        binding.boundNameProperty().addListener(observable -> reaction.run());
    }

    /** Runs a reaction when the same variable may mean something else to the field. */
    void onReadOtherwise(Runnable reaction) {
        reader.onChange(reaction);
    }

    /**
     * Follows the application's list: what the field offers, and the variable it has.
     *
     * @param variables the list
     * @param texts     the form's texts
     */
    void follow(List<FormVariable> variables, FormTexts texts) {
        List<FormVariable> all = variables.stream().filter(Objects::nonNull).toList();
        current = all.stream().filter(variable -> variable.name().equals(getName())).findFirst().orElse(null);
        binding.setMissing(isGone());
        if (filter != null) {
            List<FormVariable> fitting =
                    all.stream().filter(variable -> variable.type() == reader.getType()).toList();
            offer(filterGuard.ask(() -> fitting.stream().filter(filter).toList(), fitting), texts);
        }
    }

    /** Has the list of the field show these variables. Every key the reader presses asks it, mostly for the same. */
    private void offer(List<FormVariable> variables, FormTexts texts) {
        List<Object> now = Arrays.asList(variables, texts.getSecretDetailText(), texts.getVariableEmptyText());
        if (!now.equals(offered)) {
            offered = now;
            binding.getCandidates().setAll(variables.stream()
                    .map(variable -> new BindingCandidate(variable.name(), detailOf(variable, texts))).toList());
        }
    }

    /** Whether the application no longer has the variable the field takes its value from. */
    boolean isGone() {
        return isBound() && current == null;
    }

    // --- What the reader is told ---------------------------------------------------------------------

    /** Returns what stands after the name of a variable in the list, null for nothing. */
    private String detailOf(FormVariable variable, FormTexts texts) {
        if (variable.type() == FormVariableType.SECRET) {
            return FormTexts.filled(texts.getSecretDetailText());
        }
        return variable.value() == null ? null : inOneLine(variable.value(), LENGTH_IN_LIST, texts);
    }

    /** Returns what the field says of the value its variable has now, null where there is nothing to say. */
    String now(FormTexts texts) {
        if (current == null) {
            return null;
        }
        if (isSecret()) {
            return FormTexts.filled(texts.getVariableSecretText());
        }
        if (current.value() == null) {
            return null;
        }
        String shown = inOneLine(current.value(), LENGTH_AT_FIELD, texts);
        String words = reader.inWords(current.value());
        return words.isEmpty() ? FormTexts.filled(texts.getVariableNowText(), shown)
                : FormTexts.filled(texts.getVariableScheduleText(), shown, words);
    }

    /**
     * Says what is wrong while the field has a variable. One that is gone is an error. The value of one that is there
     * may be another at the next run or on another computer, so whatever the rules say about it is a warning.
     *
     * @param rules  the rules of the entry
     * @param value  what the entry holds, in the types of its input and its own
     * @param needed whether the value may not be empty
     * @param texts  the form's texts
     * @param <T>    the type of the entry's value
     */
    <T> List<FieldMessage> judge(EntryRules<T> rules, EntryValue<?, T> value, boolean needed, FormTexts texts) {
        if (isGone()) {
            return List.of(FieldMessage.error(FormTexts.filled(texts.getVariableMissingText(), getName())));
        }
        Asked<T> asked = isSecret() || current.value() == null ? null : reader.asked(current.value(), value);
        if (asked == null) {
            return List.of();
        }
        String shown = inOneLine(current.value(), LENGTH_AT_FIELD, texts);
        return rules.judge(asked, needed, texts).stream().map(fault -> FieldMessage.warning(
                FormTexts.filled(texts.getVariableWarningText(), shown, fault.text()))).toList();
    }

    /** Whether nobody may see the value: that of a secret, and every one in the field of a password. */
    private boolean isSecret() {
        return current.type() == FormVariableType.SECRET || reader.getType() == FormVariableType.SECRET;
    }

    private String inOneLine(String value, int length, FormTexts texts) {
        String line = BREAK.matcher(reader.written(value).strip()).replaceAll(" ");
        if (line.isEmpty()) {
            return FormTexts.filled(texts.getVariableEmptyText());
        }
        if (line.length() <= length) {
            return line;
        }
        // Not through the middle of a character of two parts, such as an emoji.
        int end = Character.isHighSurrogate(line.charAt(length - 1)) ? length - 1 : length;
        return line.substring(0, end).strip() + "\u2026";
    }
}
