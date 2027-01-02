package org.karthu.fx.form;

/**
 * What a {@link FormVariable} holds, and so which fields of a {@link Form} it fits. A field takes the variables of its
 * input's type: numbers in a {@link NumberInput}, dates in a {@link DateInput}, schedules in a {@link CronInput},
 * secrets in a {@link PasswordInput} and texts in every other.
 *
 * @since 1.1.0-RC3
 */
public enum FormVariableType {

    /** A text, for every input without a type of its own: a text, a path, a choice. */
    TEXT,

    /** A number, as a {@link NumberInput} takes it: digits, with a point before decimals. */
    NUMBER,

    /** A date, whose value is given in the ISO form, such as {@code 2026-12-31}. */
    DATE,

    /** A cron expression, in the format the fields it is for have. */
    SCHEDULE,

    /** A secret such as a password, whose value a form never gets. */
    SECRET
}
