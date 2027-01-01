package org.karthu.fx.showcase.controller.showcase;

import javafx.beans.InvalidationListener;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.karthu.fx.form.BindingCandidate;
import org.karthu.fx.form.DateInput;
import org.karthu.fx.form.FieldMessage;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.FormInput;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.bindingLabel;
import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.bindingSwitches;
import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.focusWhenShown;
import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.offerVariables;
import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.sectionLabel;
import static org.karthu.fx.showcase.controller.showcase.FormInputShowcaseSupport.stateSwitches;

/**
 * Showcase page for the date input, in the group <i>Form inputs</i>: its states side by side, each in a form row with its
 * label, a date input beside a plain text field, and a field to try out in its row, which the page checks as an
 * application would.
 *
 * <p>Each card is built by its own method: a later state is one more {@link #addState(String, Node)} call, a later
 * switch one more node in {@code tryOutSwitches}.
 */
public class DateInputShowcaseController {

    /** The width of every field on the page, so that the states line up. */
    private static final double FIELD_WIDTH = 240;

    /** How many days from today the try-out field's range switch allows. */
    private static final int RANGE_DAYS = 30;

    /** The try-out field's first format, which stands for no pattern. */
    private static final String SYSTEM_FORMAT = "The system's";

    /** The patterns the try-out field can be given in place of the system's format. */
    private static final List<String> SAMPLE_PATTERNS = List.of("dd/MM/yyyy", "d MMM yyyy", "yyyy-MM-dd");

    /** The variables the binding list offers on this page: a name and its type. */
    private static final List<BindingCandidate> SAMPLE_VARIABLES = List.of(
            new BindingCandidate("dueDate", "Date"),
            new BindingCandidate("startDate", "Date"),
            new BindingCandidate("runDate", "Date"));

    /** The date the filled fields show. */
    private static final LocalDate SAMPLE_DATE = LocalDate.of(2026, 3, 9);

    @FXML private GridPane statesGrid;
    @FXML private GridPane comparisonGrid;
    @FXML private FlowPane tryOutSwitches;
    @FXML private VBox tryOutContainer;

    @FXML
    private void initialize() {
        buildStates();
        buildComparison();
        buildTryOut();
    }

    // --- States --------------------------------------------------------------------------------------

    /** Every state, in its order: plain, then the application's findings, then disabled, read-only and binding. */
    private void buildStates() {
        addState("Default (empty)", dateInput());
        addState("Filled", filledDateInput());

        DateInput focused = filledDateInput();
        addState("Focused (on page open)", focused);
        focusWhenShown(focused);

        buildMessageStates();

        DateInput disabled = filledDateInput();
        disabled.setDisable(true);
        addState("Disabled", disabled);

        DateInput readOnly = filledDateInput();
        readOnly.setReadOnly(true);
        addState("Read-only", readOnly);

        buildBindingStates();

        DateInput pattern = filledDateInput();
        pattern.setPattern("d MMMM yyyy");
        addState("With a pattern of its own", pattern);
    }

    /** What an application reports: a missing date, a text that is no date, and a date outside the bounds. */
    private void buildMessageStates() {
        FormField required = formRow(dateInput());
        required.setRequired(true);
        required.getMessages().add(FieldMessage.error("Enter the day the order is due."));
        addState("Required, with an error", required);

        DateInput notADate = dateInput();
        notADate.setValue("30.2.2026");
        FormField notADateRow = formRow(notADate);
        notADateRow.getMessages().setAll(findings(notADate, false));
        addState("Not a date (as typed)", notADateRow);

        DateInput outside = filledDateInput();
        outside.setMin(SAMPLE_DATE.plusDays(1));
        FormField outsideRow = formRow(outside);
        outsideRow.getMessages().setAll(findings(outside, false));
        addState("Outside the bounds (warning)", outsideRow);
    }

    /**
     * The binding's states: bound, bound to a variable that does not exist any more, and bound while read-only (the
     * chip without its remove button). Each field is bindable, as an application's bindable setting is, so it keeps
     * its {@code {}} icon to bind again after the user removes the binding.
     */
    private void buildBindingStates() {
        DateInput bound = boundDateInput(SAMPLE_VARIABLES.getFirst().name());
        addState("Bound to a variable", bound);

        DateInput missing = boundDateInput("deletedVariable");
        missing.getBinding().setMissing(true);
        addState("Bound, variable missing", missing);

        DateInput readOnlyBound = boundDateInput(SAMPLE_VARIABLES.getFirst().name());
        readOnlyBound.setReadOnly(true);
        addState("Read-only, bound", readOnlyBound);
    }

    /**
     * Adds a row to the states card: its name, then the field in a form row with a label (a field given as a form
     * row already stays as it is). The name sits on the baseline of the row's label.
     */
    private void addState(String name, Node field) {
        FormInputShowcaseSupport.addState(statesGrid, name, field, DateInputShowcaseController::formRow);
    }

    /** A form row around the input, labelled like an order's due date. */
    private static FormField formRow(FormInput<?> input) {
        FormField row = new FormField("Due date", input);
        row.setDescription("The day the order has to leave the warehouse.");
        row.setMaxWidth(FIELD_WIDTH);
        return row;
    }

    // --- Beside a text field -------------------------------------------------------------------------

    /** A plain text field beside a date input: as they rest, read-only and disabled. */
    private void buildComparison() {
        addComparison("Normal", new TextField("A plain text field"), filledDateInput());

        TextField readOnlyText = new TextField("A read-only text field");
        readOnlyText.setEditable(false);
        DateInput readOnlyDate = filledDateInput();
        readOnlyDate.setReadOnly(true);
        addComparison("Read-only", readOnlyText, readOnlyDate);

        TextField disabledText = new TextField("A disabled text field");
        disabledText.setDisable(true);
        DateInput disabledDate = filledDateInput();
        disabledDate.setDisable(true);
        addComparison("Disabled", disabledText, disabledDate);
    }

    private void addComparison(String name, TextField textField, DateInput dateInput) {
        Label label = sectionLabel(name);
        textField.setPrefWidth(FIELD_WIDTH);
        comparisonGrid.addRow(comparisonGrid.getRowCount(), label, textField, dateInput);
    }

    // --- Try it out ----------------------------------------------------------------------------------

    /**
     * The try-out field in its row, with its switches in this order: required, disabled, read-only, bindable, bound,
     * the range and the format. The showcase checks the field as an application would, on every change of the text, of
     * the bounds, of the format and of required.
     */
    private void buildTryOut() {
        DateInput field = dateInput();
        FormField tryOutRow = formRow(field);

        CheckBox required = new CheckBox("Required");
        required.selectedProperty().bindBidirectional(tryOutRow.requiredProperty());
        tryOutSwitches.getChildren().add(required);
        tryOutSwitches.getChildren().addAll(stateSwitches(field));
        tryOutSwitches.getChildren().addAll(
                bindingSwitches(field.getBinding(), SAMPLE_VARIABLES, SAMPLE_VARIABLES.getFirst()));
        tryOutSwitches.getChildren().addAll(rangeSwitch(field), formatSwitch(field));

        Label valueLabel = new Label();
        valueLabel.getStyleClass().add("showcase-page-description");
        valueLabel.setWrapText(true);

        Label bindingLabel = bindingLabel(field.getBinding());

        InvalidationListener check = observable -> checkTryOut(field, tryOutRow, valueLabel);
        field.valueProperty().addListener(check);
        field.minProperty().addListener(check);
        field.maxProperty().addListener(check);
        field.exampleTextProperty().addListener(check);
        tryOutRow.requiredProperty().addListener(check);
        checkTryOut(field, tryOutRow, valueLabel);

        tryOutContainer.getChildren().addAll(tryOutRow, valueLabel, bindingLabel);
    }

    /** Checks the try-out field as an application would: its row shows the findings, the label what was read. */
    private static void checkTryOut(DateInput field, FormField row, Label valueLabel) {
        row.getMessages().setAll(findings(field, row.isRequired()));
        valueLabel.setText(describe(field));
    }

    /**
     * What an application would report for the field: a missing required date, a text that is no date as an error with
     * an example in the field's format, a date outside the bounds as a warning.
     */
    private static List<FieldMessage> findings(DateInput field, boolean required) {
        List<FieldMessage> messages = new ArrayList<>();
        String text = field.getValue();
        if (text == null || text.isBlank()) {
            if (required) {
                messages.add(FieldMessage.error("Enter the day the order is due."));
            }
            return messages;
        }
        Optional<LocalDate> date = field.toDate();
        if (date.isEmpty()) {
            messages.add(FieldMessage.error("Not a date. Write it as in " + field.getExampleText() + "."));
            return messages;
        }
        LocalDate min = field.getMin();
        LocalDate max = field.getMax();
        if (min != null && date.get().isBefore(min)) {
            messages.add(FieldMessage.warning("Before the first day allowed, " + min + "."));
        } else if (max != null && date.get().isAfter(max)) {
            messages.add(FieldMessage.warning("After the last day allowed, " + max + "."));
        }
        return messages;
    }

    /** A switch that allows today and the days after it, and clears the bounds again. */
    private static CheckBox rangeSwitch(DateInput field) {
        CheckBox range = new CheckBox("The next " + RANGE_DAYS + " days");
        range.selectedProperty().addListener((observable, wasSelected, selected) -> {
            LocalDate today = LocalDate.now();
            field.setMin(selected ? today : null);
            field.setMax(selected ? today.plusDays(RANGE_DAYS) : null);
        });
        return range;
    }

    /** The try-out field's format: the system's or a pattern of the application. */
    private static Node formatSwitch(DateInput field) {
        ChoiceBox<String> format = new ChoiceBox<>(FXCollections.observableArrayList(SYSTEM_FORMAT));
        format.getItems().addAll(SAMPLE_PATTERNS);
        format.setValue(SYSTEM_FORMAT);
        format.valueProperty().addListener((observable, oldFormat, newFormat) ->
                field.setPattern(SYSTEM_FORMAT.equals(newFormat) ? null : newFormat));
        HBox formatSwitch = new HBox(6, new Label("Format"), format);
        formatSwitch.setAlignment(Pos.CENTER_LEFT);
        return formatSwitch;
    }

    private static String describe(DateInput field) {
        Optional<LocalDate> date = field.toDate();
        String dateText = date.isPresent() ? date.get().toString() : "(empty)";
        return "value: \"" + field.getValue() + "\"   toDate(): " + dateText;
    }

    // --- Helpers -------------------------------------------------------------------------------------

    private static DateInput dateInput() {
        DateInput field = new DateInput();
        field.setPrefWidth(FIELD_WIDTH);
        field.setMaxWidth(FIELD_WIDTH);
        return field;
    }

    /** A date input with the sample date, written as the system writes dates. */
    private static DateInput filledDateInput() {
        DateInput field = dateInput();
        field.setDate(SAMPLE_DATE);
        return field;
    }

    /** A date input with the sample date, bindable and bound to a variable. */
    private static DateInput boundDateInput(String variable) {
        DateInput field = filledDateInput();
        offerVariables(field.getBinding(), SAMPLE_VARIABLES);
        field.getBinding().setBindable(true);
        field.getBinding().setBoundName(variable);
        return field;
    }
}
