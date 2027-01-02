package org.karthu.fx.form;

import java.util.Objects;

/**
 * A variable of the application from which a field of a {@link Form} can take its value in place of what the reader
 * types. The application hands its variables to {@link Form#getVariables()}, and the fields that are
 * {@linkplain FormEntry#bindable() bindable} offer those that fit. The record then holds the variable's name: what the
 * value is at the time it is used, the application looks up itself.
 *
 * <pre>{@code
 * form.getVariables().setAll(
 *         new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org"),
 *         new FormVariable("mail.port", FormVariableType.NUMBER, "587"),
 *         new FormVariable("mail.password", FormVariableType.SECRET));
 * }</pre>
 *
 * <p>A form never holds a secret: one that is given a value is refused.
 *
 * @param name  the name, which is how the record knows the variable
 * @param type  what it holds
 * @param value its current value as a text, a date in the ISO form, which the reader sees at the field and the
 *              field's rules are asked about; null when it is not known, as for every secret
 * @since 1.1.0-RC3
 */
public record FormVariable(String name, FormVariableType type, String value) {

    /**
     * Creates a variable with its current value.
     *
     * @param name  the name
     * @param type  what it holds
     * @param value its current value as a text, a date in the ISO form, or null when it is not known
     * @throws NullPointerException     when the name or the type is null
     * @throws IllegalArgumentException when the name is blank, or when a secret comes with a value
     */
    public FormVariable {
        if (Objects.requireNonNull(name, "name").isBlank()) {
            throw new IllegalArgumentException("a variable has a name");
        }
        if (Objects.requireNonNull(type, "type") == FormVariableType.SECRET && value != null) {
            // Without the value: this ends in a log.
            throw new IllegalArgumentException(
                    "the variable \"" + name + "\" is a secret, whose value a form never gets");
        }
    }

    /**
     * Creates a variable whose current value is not known, such as a secret, or one that only a run of a job has.
     *
     * @param name the name
     * @param type what it holds
     * @throws NullPointerException     when the name or the type is null
     * @throws IllegalArgumentException when the name is blank
     */
    public FormVariable(String name, FormVariableType type) {
        this(name, type, null);
    }
}
