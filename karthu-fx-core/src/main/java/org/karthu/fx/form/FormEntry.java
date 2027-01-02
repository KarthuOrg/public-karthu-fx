package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.scene.Node;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A field as a {@link Form} knows it: an input in its {@link FormField}, with its label, its typed value and its place
 * in the section. An application gets it from {@link FormSection#add(String, int, FormInput)}, keeps it, and reads and
 * sets the value through it.
 *
 * <p><b>Value.</b> The type is the input's own: a text for a {@link TextInput}, the items' type for a
 * {@link ComboInput}, {@code Boolean} for a {@link SwitchInput}, {@code BigDecimal} for a {@link NumberInput},
 * {@code LocalDate} for a {@link DateInput}, the property's for a {@link NodeInput}, and any other through a
 * {@link FormConverter}. Nothing is the empty text for a text, off for a switch, an empty collection for an input that
 * began with a collection, and null for every other type; a text that cannot be read as the entry's type gives null
 * too.
 *
 * <p><b>Collections.</b> A list, a set or a map, as a {@link NodeInput} may have, counts by what is in it: a list by
 * its order, a set and a map regardless of one, and an empty one is nothing. It is copied on the way in and out, with
 * the collections in it, so the application's does not change with the field nor the field with the application's. A
 * copy is a usual list, set or map, a sorted or an observable one where the collection was: let {@code T} be an
 * interface such as {@code List<String>}, since a class of the application's own or of another library is not made
 * again and ends in a {@code ClassCastException}. The other entries of a collection are values: one that changes
 * itself is no change of the field.
 *
 * <p><b>Variables.</b> A field that is {@link #bindable()} can take its value from a {@link FormVariable} of the
 * application in place of what is typed. The record then holds the {@linkplain #getVariable() name}: the field counts
 * as filled in, and as changed by another variable alone, and {@link #getValue()} gives nothing. Under it stands the
 * value the variable has now, which the rules are asked about. That may be another one at the time it is used, so
 * whatever they say is a warning.
 *
 * <p><b>Place.</b> A section has six columns. An entry takes as many as it was added with, in the order of the code,
 * and goes on to the next line where its columns have no room left; {@link #startRow()} has it begin a line of its own.
 *
 * <p>An entry stays in its form for good, and is used on the JavaFX Application Thread only. Its rules are best given
 * as the form is built. One that comes while the form shows holds at once.
 *
 * @param <T> the type of the value
 * @since 1.1.0-RC3
 */
public final class FormEntry<T> {

    private final int columns;
    private final EntryValue<?, T> value;
    private final FormField row;
    private final InputKind kind;
    private final EntryRules<T> rules;
    private final EntryMessages messages;
    private final EntryVariable variable;
    private final EntryReadOnly readOnly;
    private final FormSection section;
    private boolean startsRow;
    private boolean shown = true;
    /** Whether the whole form is read-only. */
    private boolean formReadOnly;
    /** Whether the application sets the value: what the reader did not do brings them no message. */
    private boolean setByApplication;
    /** How often the application set the value or the variable. */
    private int timesSet;

    /**
     * Creates an entry with its row.
     *
     * @param section the section it is a part of
     * @param label   the label
     * @param columns the number of columns it takes, from 1 to 6
     * @param input   the input
     * @param kind    its kind
     * @param value   its value
     */
    FormEntry(FormSection section, String label, int columns, FormInput<?> input, InputKind kind,
              EntryValue<?, T> value) {
        this.section = section;
        this.columns = columns;
        this.kind = kind;
        this.value = value;
        rules = new EntryRules<>(label, section.getForm().getLog());
        row = new FormField(label, input);
        messages = new EntryMessages(row, kind);
        variable = new EntryVariable(label, input.getBinding(), kind, section.getForm().getLog());
        readOnly = new EntryReadOnly(this, input.readOnlyProperty());
        value.onChange(() -> messages.changed(!setByApplication));
        variable.onChange(() -> messages.variableChanged(!setByApplication, variable.isBound()));
    }

    /**
     * Has the entry begin a new line, also where the line before it still has room.
     *
     * @return this entry
     */
    public FormEntry<T> startRow() {
        startsRow = true;
        row.requestLayout();
        return this;
    }

    /**
     * Has the row show no label, for a control with headings of its own. The label still names the field wherever the
     * form speaks of it, and for a screen reader.
     *
     * @return this entry
     */
    public FormEntry<T> hideLabel() {
        row.setLabelVisible(false);
        return this;
    }

    /**
     * Gives the field a help, in Markdown, behind an icon at its label: what the field means, with examples of what to
     * type. What holds for several fields belongs into the {@linkplain Form#addSection(String, String) text of the
     * section}. The help's links go to the {@linkplain Form#onLinkActionProperty() form's handler}.
     *
     * @param markdown the help; empty, blank or null for none
     * @return this entry
     * @see FormField#helpProperty()
     */
    public FormEntry<T> help(String markdown) {
        row.setHelp(markdown);
        return this;
    }

    // --- Rules ---------------------------------------------------------------------------------------

    /**
     * Has the reader fill in the field: an asterisk stands after its label, and while it is empty it has the error
     * {@linkplain FormTexts#requiredTextProperty() <i>is required</i>} and no other. A text of blanks is empty here,
     * and a switch has to be on, as has every input whose property is a {@code BooleanProperty}. A false chosen in a
     * {@link ComboInput} is an answer.
     *
     * @return this entry
     * @throws IllegalStateException when it was said already when the field has to be filled in
     */
    public FormEntry<T> required() {
        return requiredWhen(() -> true);
    }

    /**
     * Has the reader fill in the field while a condition holds, which every change of any field asks again. While it
     * does, the field is as with {@link #required()}, and else as without. An {@linkplain #error(Function) error rule}
     * cannot say this, since it is not asked about nothing.
     *
     * <pre>{@code
     * phone.requiredWhen(() -> mail.getValue().isEmpty());
     * mail.requiredWhen(() -> phone.getValue().isEmpty());
     * }</pre>
     *
     * <p>What only a {@linkplain Form#isNewRecord() new record} has to have is {@code requiredWhen(form::isNewRecord)}.
     *
     * @param condition says whether the field has to be filled in, from the values of other entries; while it throws,
     *                  which is logged, its last answer holds, at first that the field has not
     * @return this entry
     * @throws NullPointerException  when the condition is null
     * @throws IllegalStateException when it was said already when the field has to be filled in
     */
    public FormEntry<T> requiredWhen(BooleanSupplier condition) {
        rules.require(Objects.requireNonNull(condition, "condition"));
        return rulesChanged();
    }

    /**
     * Adds a rule of what is wrong with a value. A form with an error is not saved. Every change of any field asks
     * every rule again, so a rule may read other entries, and a rule over two fields shows at the entry it was added
     * to, until either is put right. It is not asked about nothing, which is null, the empty text or an empty
     * collection, nor about a text that cannot be read as the entry's type, which is an error by itself. A switch that
     * is off has a value, false, which the rule is asked about. A rule that throws says nothing, which is logged.
     *
     * <pre>{@code
     * until.error(end -> from.getValue() != null && end.isBefore(from.getValue())
     *         ? "lies before the first day" : null);
     * }</pre>
     *
     * @param rule gives what is wrong with a value, in words that follow the label, or null for nothing; the value it
     *             gets is never null, but that of another entry it reads may be
     * @return this entry
     * @throws NullPointerException when the rule is null
     */
    public FormEntry<T> error(Function<? super T, String> rule) {
        rules.addError(Objects.requireNonNull(rule, "rule"));
        return rulesChanged();
    }

    /**
     * Adds a rule of what is unusual about a value, which keeps nobody from saving. It is asked as the
     * {@linkplain #error(Function) error rules} are, but about nothing too, and shows while there is no error.
     *
     * @param rule gives what is unusual about a value, in words that follow the label, or null for nothing; the value
     *             it gets is that of {@link #getValue()}, for nothing the empty text, an empty collection or null, by
     *             the type
     * @return this entry
     * @throws NullPointerException when the rule is null
     */
    public FormEntry<T> warning(Function<? super T, String> rule) {
        rules.addWarning(Objects.requireNonNull(rule, "rule"));
        return rulesChanged();
    }

    /**
     * Shows the field only while a condition holds, which every change of any field asks again. A hidden field gives
     * the empty value, has no messages and counts neither as changed nor as wrong, but keeps what was typed for when
     * it shows again. A section none of whose fields shows is hidden as a whole. A condition that throws, which is
     * logged, keeps to its last answer, at first that the field shows.
     *
     * @param condition says whether the field shows, from the values of other entries
     * @return this entry
     * @throws NullPointerException  when the condition is null
     * @throws IllegalStateException when the entry has a condition already
     */
    public FormEntry<T> showWhen(BooleanSupplier condition) {
        rules.setCondition(Objects.requireNonNull(condition, "condition"));
        return rulesChanged();
    }

    /**
     * Lets the field take its value from a variable of the application, which the reader chooses in a list at the
     * field. It offers those of the {@linkplain Form#getVariables() form's variables} that have the
     * {@linkplain FormVariableType type} of its input, each with its value of now.
     *
     * <p>A field that decides about others, by their {@link #showWhen(BooleanSupplier)} or
     * {@link #requiredWhen(BooleanSupplier)}, is better not bindable: with a variable its value is the empty one, and
     * the fields that depend on it show as if nothing was chosen.
     *
     * @return this entry
     * @throws IllegalStateException when the input cannot take its value from a variable, as a {@link SwitchInput} and
     *                               a {@link NodeInput}, or when the entry is bindable already
     */
    public FormEntry<T> bindable() {
        return bindable(every -> true);
    }

    /**
     * Lets the field take its value from some of the application's variables only. Like {@link #bindable()}, but of the
     * variables that fit the input it offers those that pass the filter.
     *
     * <pre>{@code
     * proxyHost.bindable(variable -> variable.name().startsWith("proxy."));
     * }</pre>
     *
     * @param filter says whether the field offers a variable, which every change of any field asks again; a variable
     *               the field has already stays where the filter says no. Should it throw, which is logged, the field
     *               offers all that fit the input
     * @return this entry
     * @throws NullPointerException  when the filter is null
     * @throws IllegalStateException when the input cannot take its value from a variable, as a {@link SwitchInput} and
     *                               a {@link NodeInput}, or when the entry is bindable already
     */
    public FormEntry<T> bindable(Predicate<? super FormVariable> filter) {
        variable.offer(Objects.requireNonNull(filter, "filter"));
        return rulesChanged();
    }

    private FormEntry<T> rulesChanged() {
        section.getForm().rulesChanged();
        return this;
    }

    /**
     * Says under the field what the application did to it, such as <i>Set to 465 for SSL/TLS.</i> The note goes with
     * the next change of the field, with another record and with <i>Discard</i>, and gives way to an error, a warning
     * and what there is to say about a variable.
     *
     * @param text the note, a sentence of its own; empty, blank or null for none
     */
    public void note(String text) {
        messages.setNote(text);
    }

    /**
     * Whether the reader cannot change this field, while they can change others (default: as its input was when it was
     * added). The value can still be selected and copied. In a form that is {@linkplain Form#readOnlyProperty()
     * read-only} no field can be changed, and what is set here meanwhile holds once the form can be changed again.
     * To make a field follow a condition, bind this property and not the input's own, which the form sets.
     *
     * @return the read-only property
     */
    public BooleanProperty readOnlyProperty() {
        return readOnly.ownProperty();
    }

    /**
     * Returns whether the reader cannot change this field, whatever holds for the whole form.
     *
     * @return true for a field that is read-only by itself
     */
    public boolean isReadOnly() {
        return readOnly.ownProperty().get();
    }

    /**
     * Sets whether the reader cannot change this field.
     *
     * @param value true to make the field read-only
     */
    public void setReadOnly(boolean value) {
        readOnly.ownProperty().set(value);
    }

    /**
     * Returns the label.
     *
     * @return the label
     */
    public String getLabel() {
        return row.getLabel();
    }

    /**
     * Returns the input, for what is the input's own, such as its prompt text or the items of a choice.
     *
     * @return the input
     */
    public FormInput<?> getInput() {
        return row.getInput();
    }

    // --- Value ---------------------------------------------------------------------------------------

    /**
     * Returns the value that belongs to the record, the one an application stores. Of a field that can take its value
     * from a variable it asks for {@link #getVariable()} first.
     *
     * @return the value; for nothing, for a text that cannot be read as the entry's type, for a field that takes its
     *         value from a variable and for one that is {@linkplain #showWhen(BooleanSupplier) hidden}, the empty
     *         text, false, an empty collection or null, by the type
     */
    public T getValue() {
        return shown && !variable.isBound() ? getTypedValue() : value.empty();
    }

    /**
     * Returns the value of what the input holds, whether it belongs to the record or not.
     *
     * @return the value; for nothing, and for a text that cannot be read as the entry's type, the empty text, false,
     *         an empty collection or null, by the type
     */
    public T getTypedValue() {
        return value.typed();
    }

    /**
     * Has the input hold a value, as an application does when it {@linkplain Form#open(Runnable) opens} a record. Set
     * at any other time, the value counts as a change of the record, as if the reader had made it. What is wrong with
     * it shows only where the reader sees the field's errors already, or once they save.
     *
     * @param value the value, null for nothing
     */
    public void setValue(T value) {
        timesSet++;
        setByApplication = true;
        try {
            this.value.setTyped(value);
        } finally {
            setByApplication = false;
        }
    }

    /**
     * Returns the variable from which the field takes its value, which belongs to the record in place of the value.
     *
     * @return the name of the variable, also of one the application does not have any more; null while the field has
     *         none, and while it is {@linkplain #showWhen(BooleanSupplier) hidden}
     */
    public String getVariable() {
        return shown ? variable.getName() : null;
    }

    /**
     * Has the field take its value from a variable, as an application does when it {@linkplain Form#open(Runnable)
     * opens} a record. What the input holds waits under it. A name that is none of the
     * {@linkplain Form#getVariables() form's variables} is an error the reader sees at once. Set at any other time, the
     * variable counts as a change of the record, as if the reader had chosen it.
     *
     * @param name the name of the variable; null, empty or blank for none
     * @throws IllegalStateException when the entry is not {@linkplain #bindable() bindable} and gets a name, since the
     *                               reader could not choose another then
     */
    public void setVariable(String name) {
        timesSet++;
        setByApplication = true;
        try {
            variable.setName(name);
        } finally {
            setByApplication = false;
        }
    }

    // --- For the form --------------------------------------------------------------------------------

    /**
     * What an entry held at a moment.
     *
     * @param typed    what its input held
     * @param variable the name of the variable over it, null for none
     */
    private record Held(Object typed, String variable) {
    }

    /** Returns the row that shows the entry. */
    FormField getRow() {
        return row;
    }

    /** Returns the number of columns the entry takes. */
    int getColumns() {
        return columns;
    }

    /** Returns whether the entry begins a line of its own. */
    boolean isRowStart() {
        return startsRow;
    }

    /** Returns everything the entry holds, which {@link #restore(Object)} takes back and {@link #isSame} compares. */
    Object snapshot() {
        return new Held(value.snapshot(), variable.getName());
    }

    /** Returns how often the application set the value or the variable, which tells whether it did in between. */
    int getTimesSet() {
        return timesSet;
    }

    /** Has the entry hold again what it held at a {@link #snapshot()}, also what waits under a variable. */
    void restore(Object snapshot) {
        Held held = (Held) snapshot;
        if (!EntryValue.same(value.snapshot(), held.typed())) {
            value.restore(held.typed());
        }
        variable.restoreName(held.variable());
    }

    /**
     * Whether the entry has the value it had at a {@link #snapshot()}: nothing and the empty text are the same, and
     * with the same variable it does not matter what waits under it.
     */
    boolean isSame(Object snapshot) {
        return same(snapshot(), snapshot);
    }

    /** Whether an entry had the same value at two {@linkplain #snapshot() snapshots}, by the same rule. */
    static boolean same(Object one, Object other) {
        Held held = (Held) one;
        Held later = (Held) other;
        return Objects.equals(held.variable(), later.variable())
                && (held.variable() != null || EntryValue.same(held.typed(), later.typed()));
    }

    /**
     * Returns what an application has that took the entry as it was at a {@link #snapshot()}: nothing and no variable
     * while the field is hidden, as {@link #getValue()} and {@link #getVariable()} give it.
     */
    Object givenOf(Object snapshot) {
        return shown ? snapshot : new Held(value.nothing(), null);
    }

    /** Returns whether the value that changes right now was chosen as a whole, in a field that also takes typing. */
    boolean isChoosing() {
        return getInput() instanceof FieldShell shell && shell.isChoosing();
    }

    /** Runs a reaction at every change of what the entry holds, and of what its input says about it. */
    void onChange(Runnable reaction) {
        value.onChange(reaction);
        variable.onChange(reaction);
        kind.onChange(reaction);
    }

    /** Returns whether the field shows. */
    boolean isShown() {
        return shown;
    }

    /** Asks the application whether the field shows, and keeps to that. What the reader sees follows later. */
    boolean decideWhetherShown() {
        boolean before = shown;
        shown = rules.wantsToShow();
        return shown != before;
    }

    /** Has the row show or hide as decided, and the section with it. */
    void updateRow() {
        row.setVisible(shown);
        row.setManaged(shown);
        section.updateShown();
    }

    /** Whether the reader can go to the field as the form stands. */
    boolean isReachable() {
        return shown && !section.isClosed() && !getFocusTarget().isDisabled();
    }

    InputKind getKind() {
        return kind;
    }

    /** Returns the node that takes the focus for the field. */
    Node getFocusTarget() {
        return getInput().getFocusTarget();
    }

    FormSection getSection() {
        return section;
    }

    FormTab getTab() {
        return section.getTab();
    }

    /**
     * Asks the rules what is wrong with what the entry holds, and with its variable. A hidden field has no faults, nor
     * an answer.
     *
     * @param variables the application's variables
     * @param texts     the form's texts
     */
    void judge(List<FormVariable> variables, FormTexts texts) {
        rules.decideWhetherRequired();
        row.setRequired(isRequired());
        variable.follow(variables, texts);
        if (!shown) {
            messages.forgetAnswer();
        }
        messages.setFaults(shown ? faults(texts) : List.of(), variable.isGone(), variable.now(texts));
    }

    private List<FieldMessage> faults(FormTexts texts) {
        return variable.isBound() ? variable.judge(rules, value, isRequired(), texts)
                : rules.judge(value.asked(kind), isRequired(), texts);
    }

    /** Whether the reader has to fill in the field. Nobody has to where nobody can. */
    boolean isRequired() {
        return rules.isRequired() && !formReadOnly;
    }

    /** Takes whether the whole form is read-only. */
    void setFormReadOnly(boolean readOnly) {
        formReadOnly = readOnly;
        this.readOnly.setForm(readOnly);
        row.setRequired(isRequired());
    }

    /** Whether the field shows and is still empty although it has to be filled in. */
    boolean isMissing() {
        return shown && isRequired() && !variable.isBound() && value.isMissing();
    }

    EntryMessages getMessages() {
        return messages;
    }
}
