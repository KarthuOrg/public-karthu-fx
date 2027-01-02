package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormEntry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The fields of a form that can take their value from a variable, and what a record keeps of that: the name of the
 * variable for each of them that has one, by the label of the field.
 */
final class VariableFields {

    private final List<FormEntry<?>> fields;

    /**
     * Gives a form the variables of the page, and lets some of its fields take one.
     *
     * @param form   the form
     * @param fields the fields
     */
    VariableFields(Form form, FormEntry<?>... fields) {
        this.fields = List.of(fields);
        form.getVariables().setAll(SampleVariables.ALL);
        this.fields.forEach(FormEntry::bindable);
    }

    /** Has the fields show what a record keeps. */
    void open(Map<String, String> variables) {
        fields.forEach(field -> field.setVariable(variables.get(field.getLabel())));
    }

    /**
     * Returns what a record keeps of the fields as they stand, or as one of them does.
     *
     * @param values where the record takes its values from
     * @param stored what a record keeps
     * @param <R>    the kind of the record
     */
    <R> Map<String, String> read(FieldValues<R> values, Function<? super R, Map<String, String>> stored) {
        Map<String, String> variables = new HashMap<>();
        for (FormEntry<?> field : fields) {
            String variable = values.variableOf(field, record -> stored.apply(record).get(field.getLabel()));
            if (variable != null) {
                variables.put(field.getLabel(), variable);
            }
        }
        return Map.copyOf(variables);
    }
}
