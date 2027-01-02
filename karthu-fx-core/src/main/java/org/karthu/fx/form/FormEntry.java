package org.karthu.fx.form;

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
 * <p><b>Place.</b> A section has six columns. An entry takes as many as it was added with, in the order of the code,
 * and goes on to the next line where its columns have no room left; {@link #startRow()} has it begin a line of its own.
 *
 * <p>An entry stays in its form for good, and is used on the JavaFX Application Thread only.
 *
 * @param <T> the type of the value
 * @since 1.1.0-RC3
 */
public final class FormEntry<T> {

    private final int columns;
    private final EntryValue<?, T> value;
    private final FormField row;
    private boolean startsRow;

    /**
     * Creates an entry with its row.
     *
     * @param label   the label
     * @param columns the number of columns it takes, from 1 to 6
     * @param input   the input
     * @param value   the value of the input
     */
    FormEntry(String label, int columns, FormInput<?> input, EntryValue<?, T> value) {
        this.columns = columns;
        this.value = value;
        row = new FormField(label, input);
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
     * Returns the value that belongs to the record, the one an application stores.
     *
     * @return the value; for nothing, and for a text that cannot be read as the entry's type, the empty text, false,
     *         an empty collection or null, by the type
     */
    public T getValue() {
        return getTypedValue();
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
     * at any other time, the value counts as a change, as if the reader had made it.
     *
     * @param value the value, null for nothing
     */
    public void setValue(T value) {
        this.value.setTyped(value);
    }

    // --- For the form --------------------------------------------------------------------------------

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
        return value.held();
    }

    /** Has the entry hold again what it held at a {@link #snapshot()}. */
    void restore(Object snapshot) {
        value.hold(snapshot);
    }

    /** Whether the entry holds what it held at a {@link #snapshot()}: nothing and the empty text are the same. */
    boolean isSame(Object snapshot) {
        return EntryValue.same(value.held(), snapshot);
    }

    /** Runs a reaction at every change of what the entry holds. */
    void onChange(Runnable reaction) {
        value.onChange(reaction);
    }
}
