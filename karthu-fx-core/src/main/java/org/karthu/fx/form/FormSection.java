package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A part of a {@link Form}: the fields that belong together, in six columns, and beside them a title and a text that
 * says what they are about. An application gets it from {@link Form#addSection(String, String)}, or in a form with tabs
 * from {@link FormTab#addSection(String, String)}, and adds its fields in the order the reader goes through them.
 *
 * <pre>{@code
 * FormSection server = form.addSection("Server", "The server that takes the mails.");
 * FormEntry<String> host = server.add("Host", 4, new TextInput());
 * FormEntry<BigDecimal> port = server.add("Port", 2, new NumberInput());
 * }</pre>
 *
 * <p><b>Order.</b> The order of the code is the order on the screen and of the Tab key. Nobody places a field by line
 * and column: each says how many of the six columns it takes, and goes on to the next line where there is no room left
 * for them. Fields are added as the form is built, before it is shown, and stay. Nothing in the text is a stop of the
 * Tab key, so its links are followed with the mouse alone: whatever a reader cannot do without belongs into a field or
 * an action.
 *
 * <p><b>Narrow places.</b> The title and the text stand beside the fields, and above them where the section has less
 * than 600 pixels. Where the fields have less than 430 pixels, each takes a line of its own.
 *
 * <p><b>Faults.</b> At the end of the title's line the section says how many of its fields have an error the reader
 * sees, or else a warning. A section none of whose fields
 * {@linkplain FormEntry#showWhen(java.util.function.BooleanSupplier) shows} is hidden as a whole.
 *
 * <p><b>Folding.</b> A section of rarely used fields can {@linkplain #foldable(Supplier) fold} and then says in one
 * line what it holds, so that nobody unfolds it only to look.
 *
 * @since 1.1.0-RC3
 */
public final class FormSection {

    private final Form form;
    private final FormTab tab;
    private final String title;
    private final String text;
    private final FormGrid grid = new FormGrid();
    private final FormSectionPane pane;
    private final BooleanProperty folded = new SimpleBooleanProperty(this, "folded", false);
    /** Gives the line of the folded section, null for a section that cannot fold. */
    private Supplier<String> summary;
    private final GuardedCall summaryGuard;

    /**
     * Creates an empty section.
     *
     * @param form  the form it is a part of
     * @param tab   the tab it stands on
     * @param title the title, empty for none
     * @param text  the text in Markdown, empty for none
     */
    FormSection(Form form, FormTab tab, String title, String text) {
        this.form = form;
        this.tab = tab;
        this.title = title;
        this.text = text;
        summaryGuard = new GuardedCall("the line of the folded section \"" + title + "\"", form.getLog());
        pane = new FormSectionPane(this, grid, form.getTexts(), form.onLinkActionProperty());
        folded.addListener((observable, before, now) -> foldedChanged());
    }

    /**
     * Returns the title.
     *
     * @return the title, empty for none
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the text that stands with the title.
     *
     * @return the text in Markdown, empty for none
     */
    public String getText() {
        return text;
    }

    // --- Folding -------------------------------------------------------------------------------------

    /**
     * Lets the reader fold the section, by an icon at the title and by a click on the title. Folded, it shows its title
     * and the line of the function, which the form asks again at every change of a field, such as <i>Timeout 30 s, 3
     * retries</i>. The section starts unfolded, unless the application {@linkplain #setFolded(boolean) folds} it. The
     * line is empty while the function throws, which is logged.
     *
     * @param summary gives the line, from the values of the fields
     * @return this section
     * @throws NullPointerException  when the function is null
     * @throws IllegalStateException when the section has no title, which is all a folded one has to be found by, or can
     *                               be folded already
     */
    public FormSection foldable(Supplier<String> summary) {
        Objects.requireNonNull(summary, "summary");
        if (title.isEmpty()) {
            throw new IllegalStateException("a section without a title cannot be folded");
        }
        if (this.summary != null) {
            throw new IllegalStateException("the section \"" + title + "\" can be folded already");
        }
        this.summary = summary;
        pane.makeFoldable();
        foldedChanged();
        return this;
    }

    /**
     * Whether the section is folded (default false). The reader changes it, and so can the application. It stays as it
     * is when another record is opened. Without a function for {@linkplain #foldable(Supplier) its line} the section
     * shows its fields whatever this says.
     *
     * @return the folded property
     */
    public BooleanProperty foldedProperty() {
        return folded;
    }

    /**
     * Returns whether the section is folded.
     *
     * @return true while it is
     */
    public boolean isFolded() {
        return folded.get();
    }

    /**
     * Folds or unfolds the section.
     *
     * @param value true to fold it
     */
    public void setFolded(boolean value) {
        folded.set(value);
    }

    private void foldedChanged() {
        if (summary != null) {
            pane.showFolded(folded.get());
            form.refresh();
        }
    }

    // --- Fields --------------------------------------------------------------------------------------

    /**
     * Adds a field whose value has the type of its input: a text, the type of a choice's items, {@code Boolean} for a
     * switch. What the input holds now is what {@link Form#open(Runnable)} and {@link Form#openNew(Runnable)} set the
     * field back to first, so an input gets its usual value before.
     *
     * @param label   the label, which names the field everywhere in the form
     * @param columns how many of the six columns it takes, from 1 to 6
     * @param input   the input, which belongs to the form from now on
     * @param <T>     the type of the value
     * @return the entry, through which the application reads and sets the value
     * @throws NullPointerException     when the label or the input is null
     * @throws IllegalArgumentException when the number of columns is not one from 1 to 6, or the input is in a form or
     *                                  another parent already
     */
    public <T> FormEntry<T> add(String label, int columns, FormInput<T> input) {
        return addEntry(label, columns, input, null);
    }

    /**
     * Adds a field for a number. Its value is null while the text in the field is no number. What the input holds now
     * is what every record {@linkplain Form#open(Runnable) opens} with first.
     *
     * @param label   the label, which names the field everywhere in the form
     * @param columns how many of the six columns it takes, from 1 to 6
     * @param input   the input, which belongs to the form from now on
     * @return the entry, through which the application reads and sets the number
     * @throws NullPointerException     when the label or the input is null
     * @throws IllegalArgumentException when the number of columns is not one from 1 to 6, or the input is in a form or
     *                                  another parent already
     */
    public FormEntry<BigDecimal> add(String label, int columns, NumberInput input) {
        Objects.requireNonNull(input, "input");
        return addEntry(label, columns, input, new NumberConverter(input));
    }

    /**
     * Adds a field for a date. Its value is null while the text in the field is no date, which is an error that names
     * an {@linkplain DateInput#exampleTextProperty() example} in the field's own format. A date whose year has no four
     * digits is none the field can show: {@link FormEntry#setValue(Object)} refuses it with an
     * {@link IllegalArgumentException}. What counts as changed is the date, not how it is written, so another
     * {@linkplain DateInput#patternProperty() pattern} changes nothing in the record. What the input holds now is what
     * every record {@linkplain Form#open(Runnable) opens} with first.
     *
     * @param label   the label, which names the field everywhere in the form
     * @param columns how many of the six columns it takes, from 1 to 6
     * @param input   the input, which belongs to the form from now on
     * @return the entry, through which the application reads and sets the date
     * @throws NullPointerException     when the label or the input is null
     * @throws IllegalArgumentException when the number of columns is not one from 1 to 6, or the input is in a form or
     *                                  another parent already
     */
    public FormEntry<LocalDate> add(String label, int columns, DateInput input) {
        Objects.requireNonNull(input, "input");
        return addEntry(label, columns, input, new DateConverter(input));
    }

    /**
     * Adds a field whose value has another type than its input's. What the input holds now is what every record
     * {@linkplain Form#open(Runnable) opens} with first.
     *
     * @param label     the label, which names the field everywhere in the form
     * @param columns   how many of the six columns it takes, from 1 to 6
     * @param input     the input, which belongs to the form from now on
     * @param converter turns what the input holds into the value, and back
     * @param <V>       the type of the input's value
     * @param <T>       the type of the value
     * @return the entry, through which the application reads and sets the value
     * @throws NullPointerException     when the label, the input or the converter is null
     * @throws IllegalArgumentException when the number of columns is not one from 1 to 6, or the input is in a form or
     *                                  another parent already
     */
    public <V, T> FormEntry<T> add(String label, int columns, FormInput<V> input, FormConverter<V, T> converter) {
        return addEntry(label, columns, input, Objects.requireNonNull(converter, "converter"));
    }

    private <V, T> FormEntry<T> addEntry(String label, int columns, FormInput<V> input,
                                         FormConverter<V, T> converter) {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(input, "input");
        if (columns < 1 || columns > FormGrid.COLUMNS) {
            throw new IllegalArgumentException("the field \"" + label + "\" asks for " + columns
                    + " columns, a section has " + FormGrid.COLUMNS);
        }
        if (input.getNode().getParent() != null) {
            // Its new row would take it out of the place it is in, and leave that one without an input.
            throw new IllegalArgumentException("the input of the field \"" + label + "\" has a place already");
        }
        InputKind kind = InputKind.of(input);
        FormEntry<T> entry = new FormEntry<>(this, label, columns, input, kind,
                new EntryValue<>(label, input, kind, converter, form.getLog()));
        form.add(entry);
        grid.add(entry);
        tab.updateShown();
        return entry;
    }

    // --- For the form --------------------------------------------------------------------------------

    Form getForm() {
        return form;
    }

    FormTab getTab() {
        return tab;
    }

    /** Returns the entries, in the order of the screen. */
    List<FormEntry<?>> getEntries() {
        return grid.getEntries();
    }

    /** Returns the card that shows the section. */
    FormSectionPane getPane() {
        return pane;
    }

    /** Whether the section is folded, so that its fields do not show. */
    boolean isClosed() {
        return summary != null && folded.get();
    }

    /** Folds or unfolds the section for the reader, unless the application has bound that to something of its own. */
    void fold(boolean value) {
        if (!folded.isBound()) {
            folded.set(value);
        }
    }

    /** Hides the section while none of its fields shows. */
    void updateShown() {
        boolean shown = grid.getEntries().stream().anyMatch(FormEntry::isShown);
        pane.setVisible(shown);
        pane.setManaged(shown);
        tab.updateShown();
    }

    /** Follows the values of the fields and what is wrong with them. */
    void refresh() {
        int errors = FormCheck.count(grid.getEntries(), MessageSeverity.ERROR);
        int warnings = FormCheck.count(grid.getEntries(), MessageSeverity.WARNING);
        if (errors > 0) {
            pane.setMark(form.getTexts().countOfErrors(errors), MessageSeverity.ERROR);
        } else if (warnings > 0) {
            pane.setMark(form.getTexts().countOfWarnings(warnings), MessageSeverity.WARNING);
        } else {
            pane.setMark("", null);
        }
        if (isClosed()) {
            pane.setSummary(summaryGuard.ask(summary, ""));
        }
    }
}
