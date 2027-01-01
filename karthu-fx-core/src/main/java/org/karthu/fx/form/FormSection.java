package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A part of a {@link Form}: a title over the fields that belong together, in six columns. An application gets it from
 * {@link Form#addSection(String)} and adds its fields in the order the reader goes through them.
 *
 * <pre>{@code
 * FormSection server = form.addSection("Server");
 * FormEntry<String> host = server.add("Host", 4, new TextInput());
 * FormEntry<BigDecimal> port = server.add("Port", 2, new NumberInput());
 * }</pre>
 *
 * <p>The order of the code is the order on the screen and of the Tab key. Nobody places a field by line and column:
 * each says how many of the six columns it takes, and goes on to the next line where there is no room left for them.
 * Fields are added as the form is built, before it is shown, and stay.
 *
 * @since 1.1.0-RC3
 */
public final class FormSection {

    private final String title;
    private final Consumer<FormEntry<?>> form;
    private final FormGrid grid = new FormGrid();
    private final VBox pane = new VBox();

    /**
     * Creates an empty section.
     *
     * @param title the title, empty for none
     * @param form  takes each entry into the form
     */
    FormSection(String title, Consumer<FormEntry<?>> form) {
        this.title = title;
        this.form = form;
        pane.getStyleClass().add("form-section");
        if (!title.isEmpty()) {
            Label titleNode = new Label(title);
            titleNode.getStyleClass().add("form-section-title");
            pane.getChildren().add(titleNode);
        }
        pane.getChildren().add(grid);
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
     * Adds a field whose value has the type of its input: a text, the type of a choice's items, {@code Boolean} for a
     * switch.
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
     * Adds a field for a number. Its value is null while the text in the field is no number.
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
     * Adds a field for a date. Its value is null while the text in the field is no date, and a date whose year has no
     * four digits is none the field can show: {@link FormEntry#setValue(Object)} refuses it with an
     * {@link IllegalArgumentException}. The form keeps the text of the field as it is written, so another
     * {@linkplain DateInput#patternProperty() pattern} is set before a record is opened.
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
     * Adds a field whose value has another type than its input's.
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
        FormEntry<T> entry = new FormEntry<>(label, columns, input, new EntryValue<>(input, converter));
        form.accept(entry);
        grid.add(entry);
        return entry;
    }

    /** Returns the node that shows the section. */
    Node getNode() {
        return pane;
    }
}
