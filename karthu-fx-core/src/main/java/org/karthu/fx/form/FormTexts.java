package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Every text a {@link Form} shows of its own, each a property with an English default, so that an application
 * translates its forms in one place: {@code texts.setSaveText("Speichern")}. One object can serve every form of an
 * application ({@link Form#Form(FormTexts)}); a change shows at once, in all of them.
 *
 * <p>The labels, titles and messages of a form are the application's, and the texts of an input are the input's. A text
 * with a value holds {@code {0}}, which the form replaces with the value.
 *
 * <p>Like the forms, the texts are used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public final class FormTexts {

    /** The place of a value in a text. */
    private static final Pattern PLACE = Pattern.compile("\\{(\\d)}");

    /** Every text, in the order of the fields below. */
    private final List<StringProperty> all = new ArrayList<>();

    private final StringProperty saveText = text("saveText", "Save");
    private final StringProperty discardText = text("discardText", "Discard");
    private final StringProperty cancelText = text("cancelText", "Cancel");
    private final StringProperty closeText = text("closeText", "Close");
    private final StringProperty requiredLegendText = text("requiredLegendText", "* required");
    private final StringProperty noChangesText = text("noChangesText", "No changes");
    private final StringProperty changedText = text("changedText", "Changed: {0}");
    private final StringProperty changedInTabsText = text("changedInTabsText", "Changed: {0} fields in {1}");
    private final StringProperty notSavedYetText = text("notSavedYetText", "Not saved yet");
    private final StringProperty savingText = text("savingText", "Saving ...");
    private final StringProperty savedText = text("savedText", "Saved {0}");
    private final StringProperty timeFormatText = text("timeFormatText", "HH:mm");
    private final StringProperty helpText = text("helpText", "Help");
    private final StringProperty showFieldsText = text("showFieldsText", "Show the fields");
    private final StringProperty hideFieldsText = text("hideFieldsText", "Hide the fields");
    private final StringProperty foldedText = text("foldedText", "{0}, folded");
    private final StringProperty unfoldedText = text("unfoldedText", "{0}, unfolded");
    private final StringProperty requiredText = text("requiredText", "is required");
    private final StringProperty noNumberText = text("noNumberText", "is no number");
    private final StringProperty noWholeNumberText = text("noWholeNumberText", "is no whole number");
    private final StringProperty tooSmallText = text("tooSmallText", "is too small");
    private final StringProperty tooLargeText = text("tooLargeText", "is too large");
    private final StringProperty noPathText = text("noPathText", "is no path");
    private final StringProperty unreadableText = text("unreadableText", "cannot be read");
    private final StringProperty noDateText = text("noDateText", "is no date such as {0}");
    private final StringProperty variableNowText = text("variableNowText", "now {0}");
    private final StringProperty variableScheduleText = text("variableScheduleText", "now {0} ({1})");
    private final StringProperty variableWarningText = text("variableWarningText", "now {0}, {1}");
    private final StringProperty variableEmptyText = text("variableEmptyText", "empty");
    private final StringProperty variableSecretText =
            text("variableSecretText", "a secret, read when it is used");
    private final StringProperty secretDetailText = text("secretDetailText", "secret");
    private final StringProperty variableMissingText =
            text("variableMissingText", "the variable {0} does not exist");
    private final StringProperty pleaseCheckText = text("pleaseCheckText", "Not saved yet, please check:");
    private final StringProperty allRightText = text("allRightText", "All of it is right now:");
    private final StringProperty oneErrorText = text("oneErrorText", "1 error");
    private final StringProperty errorsText = text("errorsText", "{0} errors");
    private final StringProperty oneWarningText = text("oneWarningText", "1 warning");
    private final StringProperty warningsText = text("warningsText", "{0} warnings");
    private final StringProperty requiredEmptyText = text("requiredEmptyText", "Required fields are empty");
    private final StringProperty tabChangedText = text("tabChangedText", "Changed, not saved yet");
    private final StringProperty emptyTabText = text("emptyTabText", "Nothing to fill in here now.");
    private final StringProperty savedWithWarningsText = text("savedWithWarningsText", "Saved {0}, {1}");
    private final StringProperty saveFailedText = text("saveFailedText", "Not saved:");
    private final StringProperty notAppliedText = text("notAppliedText", "could not be applied");
    private final StringProperty notAcceptedText = text("notAcceptedText", "was not accepted");
    private final StringProperty unexpectedText = text("unexpectedText", "Something went wrong. Please try again.");
    private final StringProperty actionRunningText = text("actionRunningText", "{0} ...");
    private final StringProperty actionCheckText = text("actionCheckText", "Fix this first, then press \"{0}\" again:");
    private final StringProperty actionDoneText = text("actionDoneText", "{0}: done");
    private final StringProperty actionFailedText = text("actionFailedText", "{0} failed:");
    private final StringProperty closeNoticeText = text("closeNoticeText", "Close");
    private final StringProperty leaveTitleText = text("leaveTitleText", "Unsaved changes");
    private final StringProperty leaveQuestionText = text("leaveQuestionText", "Save the changes?");
    private final StringProperty leaveNoteText =
            text("leaveNoteText", "Discarded changes cannot be brought back.");
    private final StringProperty keepEditingText = text("keepEditingText", "Keep editing");
    private final StringProperty nextTabText = text("nextTabText", "Next tab");
    private final StringProperty previousTabText = text("previousTabText", "Previous tab");
    private final StringProperty commandContextText = text("commandContextText", "Form");

    /**
     * Creates the texts with their English defaults.
     */
    public FormTexts() {
    }

    private StringProperty text(String name, String englishDefault) {
        StringProperty text = new SimpleStringProperty(this, name, englishDefault);
        all.add(text);
        return text;
    }

    /** Has a listener hear when any of the texts changed. */
    void addListener(InvalidationListener listener) {
        all.forEach(text -> text.addListener(listener));
    }

    /** Says how many errors there are. */
    String countOfErrors(int number) {
        return number == 1 ? filled(getOneErrorText()) : filled(getErrorsText(), Integer.toString(number));
    }

    /** Says how many warnings there are. */
    String countOfWarnings(int number) {
        return number == 1 ? filled(getOneWarningText()) : filled(getWarningsText(), Integer.toString(number));
    }

    /** Puts values into the places {0}, {1} and so on of a text, which an application may have set to null. */
    static String filled(String text, String... values) {
        // In one go, since a value may look like a place itself, as that of a variable: /out/{1}.
        return PLACE.matcher(text == null ? "" : text).replaceAll(place -> {
            int number = Integer.parseInt(place.group(1));
            return Matcher.quoteReplacement(number < values.length ? values[number] : place.group());
        });
    }

    /**
     * The text of the button that saves, and the name of its command in the window's list of keys (default
     * <i>Save</i>).
     *
     * @return the save text property
     */
    public StringProperty saveTextProperty() {
        return saveText;
    }

    /**
     * Returns the save text.
     *
     * @return the text
     */
    public String getSaveText() {
        return saveText.get();
    }

    /**
     * Sets the save text.
     *
     * @param text the text
     */
    public void setSaveText(String text) {
        saveText.set(text);
    }

    /**
     * The text of the button that takes the changes back (default <i>Discard</i>).
     *
     * @return the discard text property
     */
    public StringProperty discardTextProperty() {
        return discardText;
    }

    /**
     * Returns the discard text.
     *
     * @return the text
     */
    public String getDiscardText() {
        return discardText.get();
    }

    /**
     * Sets the discard text.
     *
     * @param text the text
     */
    public void setDiscardText(String text) {
        discardText.set(text);
    }

    /**
     * The text of the button that closes a {@link FormDialog} without saving (default <i>Cancel</i>).
     *
     * @return the cancel text property
     */
    public StringProperty cancelTextProperty() {
        return cancelText;
    }

    /**
     * Returns the cancel text.
     *
     * @return the text
     */
    public String getCancelText() {
        return cancelText.get();
    }

    /**
     * Sets the cancel text.
     *
     * @param text the text
     */
    public void setCancelText(String text) {
        cancelText.set(text);
    }

    /**
     * The text of the button that closes a {@link FormDialog} whose form is
     * {@linkplain Form#readOnlyProperty() read-only} (default <i>Close</i>).
     *
     * @return the close text property
     */
    public StringProperty closeTextProperty() {
        return closeText;
    }

    /**
     * Returns the close text.
     *
     * @return the text
     */
    public String getCloseText() {
        return closeText.get();
    }

    /**
     * Sets the close text.
     *
     * @param text the text
     */
    public void setCloseText(String text) {
        closeText.set(text);
    }

    /**
     * The legend in the footer, which says what the asterisk at a label means (default <i>* required</i>).
     *
     * @return the legend property
     */
    public StringProperty requiredLegendTextProperty() {
        return requiredLegendText;
    }

    /**
     * Returns the legend.
     *
     * @return the text
     */
    public String getRequiredLegendText() {
        return requiredLegendText.get();
    }

    /**
     * Sets the legend.
     *
     * @param text the text
     */
    public void setRequiredLegendText(String text) {
        requiredLegendText.set(text);
    }

    /**
     * The status while the entries hold what is saved (default <i>No changes</i>).
     *
     * @return the status without changes property
     */
    public StringProperty noChangesTextProperty() {
        return noChangesText;
    }

    /**
     * Returns the status without changes.
     *
     * @return the text
     */
    public String getNoChangesText() {
        return noChangesText.get();
    }

    /**
     * Sets the status without changes.
     *
     * @param text the text
     */
    public void setNoChangesText(String text) {
        noChangesText.set(text);
    }

    /**
     * The status while entries differ from what is saved (default <i>Changed: {0}</i>): {@code {0}} stands for their
     * labels, separated by commas.
     *
     * @return the status with changes property
     */
    public StringProperty changedTextProperty() {
        return changedText;
    }

    /**
     * Returns the status with changes.
     *
     * @return the text
     */
    public String getChangedText() {
        return changedText.get();
    }

    /**
     * Sets the status with changes.
     *
     * @param text the text
     */
    public void setChangedText(String text) {
        changedText.set(text);
    }

    /**
     * The status while more than three fields differ from what is saved and the form has several tabs, with their
     * number in place of {@code {0}} and the titles of their tabs in place of {@code {1}} (default <i>Changed: {0}
     * fields in {1}</i>).
     *
     * @return the changed in tabs text property
     */
    public StringProperty changedInTabsTextProperty() {
        return changedInTabsText;
    }

    /**
     * Returns the changed in tabs text.
     *
     * @return the text
     */
    public String getChangedInTabsText() {
        return changedInTabsText.get();
    }

    /**
     * Sets the changed in tabs text.
     *
     * @param text the text
     */
    public void setChangedInTabsText(String text) {
        changedInTabsText.set(text);
    }

    /**
     * The status of a new record, until it is saved for the first time (default <i>Not saved yet</i>).
     *
     * @return the status of a new record property
     */
    public StringProperty notSavedYetTextProperty() {
        return notSavedYetText;
    }

    /**
     * Returns the status of a new record.
     *
     * @return the text
     */
    public String getNotSavedYetText() {
        return notSavedYetText.get();
    }

    /**
     * Sets the status of a new record.
     *
     * @param text the text
     */
    public void setNotSavedYetText(String text) {
        notSavedYetText.set(text);
    }

    /**
     * The status while the application saves, and the accessible text of the progress sign beside it (default
     * <i>Saving ...</i>).
     *
     * @return the status while saving property
     */
    public StringProperty savingTextProperty() {
        return savingText;
    }

    /**
     * Returns the status while saving.
     *
     * @return the text
     */
    public String getSavingText() {
        return savingText.get();
    }

    /**
     * Sets the status while saving.
     *
     * @param text the text
     */
    public void setSavingText(String text) {
        savingText.set(text);
    }

    /**
     * The status after saving, until the next change (default <i>Saved {0}</i>): {@code {0}} stands for the time,
     * written in the {@linkplain #timeFormatTextProperty() time format}.
     *
     * @return the status after saving property
     */
    public StringProperty savedTextProperty() {
        return savedText;
    }

    /**
     * Returns the status after saving.
     *
     * @return the text
     */
    public String getSavedText() {
        return savedText.get();
    }

    /**
     * Sets the status after saving.
     *
     * @param text the text
     */
    public void setSavedText(String text) {
        savedText.set(text);
    }

    /**
     * The format of the time in the {@linkplain #savedTextProperty() saved text} (default {@code HH:mm}, such as
     * <i>14:02</i>): a pattern of {@link java.time.format.DateTimeFormatter#ofPattern(String)}, in the computer's
     * format locale. A pattern it does not take writes the time in the default one.
     *
     * @return the time format property
     */
    public StringProperty timeFormatTextProperty() {
        return timeFormatText;
    }

    /**
     * Returns the time format.
     *
     * @return the text
     */
    public String getTimeFormatText() {
        return timeFormatText.get();
    }

    /**
     * Sets the time format.
     *
     * @param text the text
     */
    public void setTimeFormatText(String text) {
        timeFormatText.set(text);
    }

    /**
     * What a screen reader says for the icon of a field's help (default <i>Help</i>).
     *
     * @return the help text property
     */
    public StringProperty helpTextProperty() {
        return helpText;
    }

    /**
     * Returns the help text.
     *
     * @return the text
     */
    public String getHelpText() {
        return helpText.get();
    }

    /**
     * Sets the help text.
     *
     * @param text the text
     */
    public void setHelpText(String text) {
        helpText.set(text);
    }

    /**
     * The tooltip of the icon that unfolds a section (default <i>Show the fields</i>).
     *
     * @return the show fields text property
     */
    public StringProperty showFieldsTextProperty() {
        return showFieldsText;
    }

    /**
     * Returns the show fields text.
     *
     * @return the text
     */
    public String getShowFieldsText() {
        return showFieldsText.get();
    }

    /**
     * Sets the show fields text.
     *
     * @param text the text
     */
    public void setShowFieldsText(String text) {
        showFieldsText.set(text);
    }

    /**
     * The tooltip of the icon that folds a section (default <i>Hide the fields</i>).
     *
     * @return the hide fields text property
     */
    public StringProperty hideFieldsTextProperty() {
        return hideFieldsText;
    }

    /**
     * Returns the hide fields text.
     *
     * @return the text
     */
    public String getHideFieldsText() {
        return hideFieldsText.get();
    }

    /**
     * Sets the hide fields text.
     *
     * @param text the text
     */
    public void setHideFieldsText(String text) {
        hideFieldsText.set(text);
    }

    /**
     * What a screen reader says for the icon of a folded section, whose title takes the place of {@code {0}} (default
     * <i>{0}, folded</i>).
     *
     * @return the folded text property
     */
    public StringProperty foldedTextProperty() {
        return foldedText;
    }

    /**
     * Returns the folded text.
     *
     * @return the text
     */
    public String getFoldedText() {
        return foldedText.get();
    }

    /**
     * Sets the folded text.
     *
     * @param text the text
     */
    public void setFoldedText(String text) {
        foldedText.set(text);
    }

    /**
     * What a screen reader says for the icon of an unfolded section, whose title takes the place of {@code {0}}
     * (default <i>{0}, unfolded</i>).
     *
     * @return the unfolded text property
     */
    public StringProperty unfoldedTextProperty() {
        return unfoldedText;
    }

    /**
     * Returns the unfolded text.
     *
     * @return the text
     */
    public String getUnfoldedText() {
        return unfoldedText.get();
    }

    /**
     * Sets the unfolded text.
     *
     * @param text the text
     */
    public void setUnfoldedText(String text) {
        unfoldedText.set(text);
    }

    /**
     * What an empty {@linkplain FormEntry#required() required} field says, after its label (default <i>is
     * required</i>).
     *
     * @return the required text property
     */
    public StringProperty requiredTextProperty() {
        return requiredText;
    }

    /**
     * Returns the required text.
     *
     * @return the text
     */
    public String getRequiredText() {
        return requiredText.get();
    }

    /**
     * Sets the required text.
     *
     * @param text the text
     */
    public void setRequiredText(String text) {
        requiredText.set(text);
    }

    /**
     * What a field for a number says of a text that is none, after its label (default <i>is no number</i>).
     *
     * @return the no number text property
     */
    public StringProperty noNumberTextProperty() {
        return noNumberText;
    }

    /**
     * Returns the no number text.
     *
     * @return the text
     */
    public String getNoNumberText() {
        return noNumberText.get();
    }

    /**
     * Sets the no number text.
     *
     * @param text the text
     */
    public void setNoNumberText(String text) {
        noNumberText.set(text);
    }

    /**
     * What a field for a whole number says of a text that is none, after its label (default <i>is no whole number</i>).
     *
     * @return the no whole number text property
     */
    public StringProperty noWholeNumberTextProperty() {
        return noWholeNumberText;
    }

    /**
     * Returns the no whole number text.
     *
     * @return the text
     */
    public String getNoWholeNumberText() {
        return noWholeNumberText.get();
    }

    /**
     * Sets the no whole number text.
     *
     * @param text the text
     */
    public void setNoWholeNumberText(String text) {
        noWholeNumberText.set(text);
    }

    /**
     * What a field says of a number below those its type can hold, after its label (default <i>is too small</i>).
     *
     * @return the too small text property
     */
    public StringProperty tooSmallTextProperty() {
        return tooSmallText;
    }

    /**
     * Returns the too small text.
     *
     * @return the text
     */
    public String getTooSmallText() {
        return tooSmallText.get();
    }

    /**
     * Sets the too small text.
     *
     * @param text the text
     */
    public void setTooSmallText(String text) {
        tooSmallText.set(text);
    }

    /**
     * What a field says of a number above those its type can hold, after its label (default <i>is too large</i>).
     *
     * @return the too large text property
     */
    public StringProperty tooLargeTextProperty() {
        return tooLargeText;
    }

    /**
     * Returns the too large text.
     *
     * @return the text
     */
    public String getTooLargeText() {
        return tooLargeText.get();
    }

    /**
     * Sets the too large text.
     *
     * @param text the text
     */
    public void setTooLargeText(String text) {
        tooLargeText.set(text);
    }

    /**
     * What a field for a path says of a text that is none, after its label (default <i>is no path</i>).
     *
     * @return the no path text property
     */
    public StringProperty noPathTextProperty() {
        return noPathText;
    }

    /**
     * Returns the no path text.
     *
     * @return the text
     */
    public String getNoPathText() {
        return noPathText.get();
    }

    /**
     * Sets the no path text.
     *
     * @param text the text
     */
    public void setNoPathText(String text) {
        noPathText.set(text);
    }

    /**
     * What a field says of a text that its {@link FormConverter} does not take without saying why, after its label
     * (default <i>cannot be read</i>).
     *
     * @return the unreadable text property
     */
    public StringProperty unreadableTextProperty() {
        return unreadableText;
    }

    /**
     * Returns the unreadable text.
     *
     * @return the text
     */
    public String getUnreadableText() {
        return unreadableText.get();
    }

    /**
     * Sets the unreadable text.
     *
     * @param text the text
     */
    public void setUnreadableText(String text) {
        unreadableText.set(text);
    }

    /**
     * What a field for a date says of a text that is none, after its label, with {@code {0}} as an example in the
     * field's own format (default <i>is no date such as {0}</i>).
     *
     * @return the no date text property
     */
    public StringProperty noDateTextProperty() {
        return noDateText;
    }

    /**
     * Returns the no date text.
     *
     * @return the text
     */
    public String getNoDateText() {
        return noDateText.get();
    }

    /**
     * Sets the no date text.
     *
     * @param text the text
     */
    public void setNoDateText(String text) {
        noDateText.set(text);
    }

    /**
     * The line under a field that takes its value from a variable: its current value in place of {@code {0}} (default
     * <i>now {0}</i>).
     *
     * @return the variable now text property
     */
    public StringProperty variableNowTextProperty() {
        return variableNowText;
    }

    /**
     * Returns the variable now text.
     *
     * @return the text
     */
    public String getVariableNowText() {
        return variableNowText.get();
    }

    /**
     * Sets the variable now text.
     *
     * @param text the text
     */
    public void setVariableNowText(String text) {
        variableNowText.set(text);
    }

    /**
     * The line under a field whose variable holds a schedule the field can read: its current value in place of
     * {@code {0}} and what it means in words in place of {@code {1}} (default <i>now {0} ({1})</i>).
     *
     * @return the variable schedule text property
     */
    public StringProperty variableScheduleTextProperty() {
        return variableScheduleText;
    }

    /**
     * Returns the variable schedule text.
     *
     * @return the text
     */
    public String getVariableScheduleText() {
        return variableScheduleText.get();
    }

    /**
     * Sets the variable schedule text.
     *
     * @param text the text
     */
    public void setVariableScheduleText(String text) {
        variableScheduleText.set(text);
    }

    /**
     * What is wrong or unusual about the value a variable has now, as a warning at its field: the value in place of
     * {@code {0}} and the message of the rule in place of {@code {1}} (default <i>now {0}, {1}</i>).
     *
     * @return the variable warning text property
     */
    public StringProperty variableWarningTextProperty() {
        return variableWarningText;
    }

    /**
     * Returns the variable warning text.
     *
     * @return the text
     */
    public String getVariableWarningText() {
        return variableWarningText.get();
    }

    /**
     * Sets the variable warning text.
     *
     * @param text the text
     */
    public void setVariableWarningText(String text) {
        variableWarningText.set(text);
    }

    /**
     * What stands in the place of a variable's current value that is an empty text, at the field and in the list of
     * the variables (default <i>empty</i>).
     *
     * @return the variable empty text property
     */
    public StringProperty variableEmptyTextProperty() {
        return variableEmptyText;
    }

    /**
     * Returns the variable empty text.
     *
     * @return the text
     */
    public String getVariableEmptyText() {
        return variableEmptyText.get();
    }

    /**
     * Sets the variable empty text.
     *
     * @param text the text
     */
    public void setVariableEmptyText(String text) {
        variableEmptyText.set(text);
    }

    /**
     * The line under a field that takes its value from a secret, which nobody sees (default <i>a secret, read when it
     * is used</i>).
     *
     * @return the variable secret text property
     */
    public StringProperty variableSecretTextProperty() {
        return variableSecretText;
    }

    /**
     * Returns the variable secret text.
     *
     * @return the text
     */
    public String getVariableSecretText() {
        return variableSecretText.get();
    }

    /**
     * Sets the variable secret text.
     *
     * @param text the text
     */
    public void setVariableSecretText(String text) {
        variableSecretText.set(text);
    }

    /**
     * What stands after the name of a secret in the list of the variables, where others have their current value
     * (default <i>secret</i>).
     *
     * @return the secret detail text property
     */
    public StringProperty secretDetailTextProperty() {
        return secretDetailText;
    }

    /**
     * Returns the secret detail text.
     *
     * @return the text
     */
    public String getSecretDetailText() {
        return secretDetailText.get();
    }

    /**
     * Sets the secret detail text.
     *
     * @param text the text
     */
    public void setSecretDetailText(String text) {
        secretDetailText.set(text);
    }

    /**
     * The error of a field whose variable the application does not have any more, with its name in place of {@code {0}}
     * (default <i>the variable {0} does not exist</i>).
     *
     * @return the variable missing text property
     */
    public StringProperty variableMissingTextProperty() {
        return variableMissingText;
    }

    /**
     * Returns the variable missing text.
     *
     * @return the text
     */
    public String getVariableMissingText() {
        return variableMissingText.get();
    }

    /**
     * Sets the variable missing text.
     *
     * @param text the text
     */
    public void setVariableMissingText(String text) {
        variableMissingText.set(text);
    }

    /**
     * What stands before the names of the fields that keep the form from saving (default <i>Not saved yet, please
     * check:</i>).
     *
     * @return the please check text property
     */
    public StringProperty pleaseCheckTextProperty() {
        return pleaseCheckText;
    }

    /**
     * Returns the please check text.
     *
     * @return the text
     */
    public String getPleaseCheckText() {
        return pleaseCheckText.get();
    }

    /**
     * Sets the please check text.
     *
     * @param text the text
     */
    public void setPleaseCheckText(String text) {
        pleaseCheckText.set(text);
    }

    /**
     * What stands before the same names once the reader put all of them right (default <i>All of it is right now:</i>).
     *
     * @return the all right text property
     */
    public StringProperty allRightTextProperty() {
        return allRightText;
    }

    /**
     * Returns the all right text.
     *
     * @return the text
     */
    public String getAllRightText() {
        return allRightText.get();
    }

    /**
     * Sets the all right text.
     *
     * @param text the text
     */
    public void setAllRightText(String text) {
        allRightText.set(text);
    }

    /**
     * What a section says while one of its fields has an error (default <i>1 error</i>).
     *
     * @return the one error text property
     */
    public StringProperty oneErrorTextProperty() {
        return oneErrorText;
    }

    /**
     * Returns the one error text.
     *
     * @return the text
     */
    public String getOneErrorText() {
        return oneErrorText.get();
    }

    /**
     * Sets the one error text.
     *
     * @param text the text
     */
    public void setOneErrorText(String text) {
        oneErrorText.set(text);
    }

    /**
     * What a section says while several of its fields have errors, whose number takes the place of {@code {0}} (default
     * <i>{0} errors</i>).
     *
     * @return the errors text property
     */
    public StringProperty errorsTextProperty() {
        return errorsText;
    }

    /**
     * Returns the errors text.
     *
     * @return the text
     */
    public String getErrorsText() {
        return errorsText.get();
    }

    /**
     * Sets the errors text.
     *
     * @param text the text
     */
    public void setErrorsText(String text) {
        errorsText.set(text);
    }

    /**
     * What a section, and the status after saving, say while one field has a warning (default <i>1 warning</i>).
     *
     * @return the one warning text property
     */
    public StringProperty oneWarningTextProperty() {
        return oneWarningText;
    }

    /**
     * Returns the one warning text.
     *
     * @return the text
     */
    public String getOneWarningText() {
        return oneWarningText.get();
    }

    /**
     * Sets the one warning text.
     *
     * @param text the text
     */
    public void setOneWarningText(String text) {
        oneWarningText.set(text);
    }

    /**
     * What a section, and the status after saving, say while several fields have warnings, whose number takes the place
     * of {@code {0}} (default <i>{0} warnings</i>).
     *
     * @return the warnings text property
     */
    public StringProperty warningsTextProperty() {
        return warningsText;
    }

    /**
     * Returns the warnings text.
     *
     * @return the text
     */
    public String getWarningsText() {
        return warningsText.get();
    }

    /**
     * Sets the warnings text.
     *
     * @param text the text
     */
    public void setWarningsText(String text) {
        warningsText.set(text);
    }

    /**
     * What the star at a tab means: a field there has to be filled in (default <i>Required fields are empty</i>).
     *
     * @return the required empty text property
     */
    public StringProperty requiredEmptyTextProperty() {
        return requiredEmptyText;
    }

    /**
     * Returns the required empty text.
     *
     * @return the text
     */
    public String getRequiredEmptyText() {
        return requiredEmptyText.get();
    }

    /**
     * Sets the required empty text.
     *
     * @param text the text
     */
    public void setRequiredEmptyText(String text) {
        requiredEmptyText.set(text);
    }

    /**
     * What the dot at a tab means: a field there was changed (default <i>Changed, not saved yet</i>).
     *
     * @return the tab changed text property
     */
    public StringProperty tabChangedTextProperty() {
        return tabChangedText;
    }

    /**
     * Returns the tab changed text.
     *
     * @return the text
     */
    public String getTabChangedText() {
        return tabChangedText.get();
    }

    /**
     * Sets the tab changed text.
     *
     * @param text the text
     */
    public void setTabChangedText(String text) {
        tabChangedText.set(text);
    }

    /**
     * What stands on a tab while none of its fields shows (default <i>Nothing to fill in here now.</i>).
     *
     * @return the empty tab text property
     */
    public StringProperty emptyTabTextProperty() {
        return emptyTabText;
    }

    /**
     * Returns the empty tab text.
     *
     * @return the text
     */
    public String getEmptyTabText() {
        return emptyTabText.get();
    }

    /**
     * Sets the empty tab text.
     *
     * @param text the text
     */
    public void setEmptyTabText(String text) {
        emptyTabText.set(text);
    }

    /**
     * The status after saving while there are warnings: the time takes the place of {@code {0}}, and {@code {1}} that
     * of the warnings, by their own text (default <i>Saved {0}, {1}</i>).
     *
     * @return the saved with warnings text property
     */
    public StringProperty savedWithWarningsTextProperty() {
        return savedWithWarningsText;
    }

    /**
     * Returns the saved with warnings text.
     *
     * @return the text
     */
    public String getSavedWithWarningsText() {
        return savedWithWarningsText.get();
    }

    /**
     * Sets the saved with warnings text.
     *
     * @param text the text
     */
    public void setSavedWithWarningsText(String text) {
        savedWithWarningsText.set(text);
    }

    /**
     * What stands above the buttons before the reason why the application did not store the record (default <i>Not
     * saved:</i>).
     *
     * @return the save failed text property
     */
    public StringProperty saveFailedTextProperty() {
        return saveFailedText;
    }

    /**
     * Returns the save failed text.
     *
     * @return the text
     */
    public String getSaveFailedText() {
        return saveFailedText.get();
    }

    /**
     * Sets the save failed text.
     *
     * @param text the text
     */
    public void setSaveFailedText(String text) {
        saveFailedText.set(text);
    }

    /**
     * What stands at a field whose value the application failed to take in a form
     * {@linkplain Form#footerVisibleProperty() without a footer}, in words that follow the label (default <i>could not
     * be applied</i>).
     *
     * @return the not applied text property
     */
    public StringProperty notAppliedTextProperty() {
        return notAppliedText;
    }

    /**
     * Returns the not applied text.
     *
     * @return the text
     */
    public String getNotAppliedText() {
        return notAppliedText.get();
    }

    /**
     * Sets the not applied text.
     *
     * @param text the text
     */
    public void setNotAppliedText(String text) {
        notAppliedText.set(text);
    }

    /**
     * What stands at a field when an {@linkplain FormAnswer#and(FormEntry, String) answer} has a message for it without
     * any words, as of a server that only names the field, in words that follow the label (default <i>was not
     * accepted</i>).
     *
     * @return the not accepted text property
     */
    public StringProperty notAcceptedTextProperty() {
        return notAcceptedText;
    }

    /**
     * Returns the not accepted text.
     *
     * @return the text
     */
    public String getNotAcceptedText() {
        return notAcceptedText.get();
    }

    /**
     * Sets the not accepted text.
     *
     * @param text the text
     */
    public void setNotAcceptedText(String text) {
        notAcceptedText.set(text);
    }

    /**
     * The reason the form gives when the application gives none, since its handler failed or its
     * {@linkplain FormAnswer#and(String) answer} has no words (default <i>Something went wrong. Please try again.</i>).
     *
     * @return the unexpected text property
     */
    public StringProperty unexpectedTextProperty() {
        return unexpectedText;
    }

    /**
     * Returns the unexpected text.
     *
     * @return the text
     */
    public String getUnexpectedText() {
        return unexpectedText.get();
    }

    /**
     * Sets the unexpected text.
     *
     * @param text the text
     */
    public void setUnexpectedText(String text) {
        unexpectedText.set(text);
    }

    /**
     * The status while an {@linkplain FormAction action} runs, whose text takes the place of {@code {0}} (default
     * <i>{0} ...</i>).
     *
     * @return the action running text property
     */
    public StringProperty actionRunningTextProperty() {
        return actionRunningText;
    }

    /**
     * Returns the action running text.
     *
     * @return the text
     */
    public String getActionRunningText() {
        return actionRunningText.get();
    }

    /**
     * Sets the action running text.
     *
     * @param text the text
     */
    public void setActionRunningText(String text) {
        actionRunningText.set(text);
    }

    /**
     * What stands before the list of the fields that have to be right before an {@linkplain FormAction action} runs,
     * whose text takes the place of {@code {0}} (default <i>Fix this first, then press "{0}" again:</i>).
     *
     * @return the action check text property
     */
    public StringProperty actionCheckTextProperty() {
        return actionCheckText;
    }

    /**
     * Returns the action check text.
     *
     * @return the text
     */
    public String getActionCheckText() {
        return actionCheckText.get();
    }

    /**
     * Sets the action check text.
     *
     * @param text the text
     */
    public void setActionCheckText(String text) {
        actionCheckText.set(text);
    }

    /**
     * What stands above the buttons once an {@linkplain FormAction action} is done and the application says nothing
     * itself. The action's text takes the place of {@code {0}} (default <i>{0}: done</i>).
     *
     * @return the action done text property
     */
    public StringProperty actionDoneTextProperty() {
        return actionDoneText;
    }

    /**
     * Returns the action done text.
     *
     * @return the text
     */
    public String getActionDoneText() {
        return actionDoneText.get();
    }

    /**
     * Sets the action done text.
     *
     * @param text the text
     */
    public void setActionDoneText(String text) {
        actionDoneText.set(text);
    }

    /**
     * What stands above the buttons before the reason why an {@linkplain FormAction action} failed, whose text takes
     * the place of {@code {0}} (default <i>{0} failed:</i>).
     *
     * @return the action failed text property
     */
    public StringProperty actionFailedTextProperty() {
        return actionFailedText;
    }

    /**
     * Returns the action failed text.
     *
     * @return the text
     */
    public String getActionFailedText() {
        return actionFailedText.get();
    }

    /**
     * Sets the action failed text.
     *
     * @param text the text
     */
    public void setActionFailedText(String text) {
        actionFailedText.set(text);
    }

    /**
     * What the icon does that closes what stands above the buttons, as its tooltip and for a screen reader (default
     * <i>Close</i>).
     *
     * @return the close notice text property
     */
    public StringProperty closeNoticeTextProperty() {
        return closeNoticeText;
    }

    /**
     * Returns the close notice text.
     *
     * @return the text
     */
    public String getCloseNoticeText() {
        return closeNoticeText.get();
    }

    /**
     * Sets the close notice text.
     *
     * @param text the text
     */
    public void setCloseNoticeText(String text) {
        closeNoticeText.set(text);
    }

    /**
     * The title of the question before the reader leaves changes (default <i>Unsaved changes</i>).
     *
     * @return the leave title text property
     */
    public StringProperty leaveTitleTextProperty() {
        return leaveTitleText;
    }

    /**
     * Returns the leave title text.
     *
     * @return the text
     */
    public String getLeaveTitleText() {
        return leaveTitleText.get();
    }

    /**
     * Sets the leave title text.
     *
     * @param text the text
     */
    public void setLeaveTitleText(String text) {
        leaveTitleText.set(text);
    }

    /**
     * The question before the reader leaves changes (default <i>Save the changes?</i>). The texts of its buttons are
     * the {@linkplain #saveTextProperty() save}, the {@linkplain #discardTextProperty() discard} and the
     * {@linkplain #keepEditingTextProperty() keep editing text}.
     *
     * @return the leave question text property
     */
    public StringProperty leaveQuestionTextProperty() {
        return leaveQuestionText;
    }

    /**
     * Returns the leave question text.
     *
     * @return the text
     */
    public String getLeaveQuestionText() {
        return leaveQuestionText.get();
    }

    /**
     * Sets the leave question text.
     *
     * @param text the text
     */
    public void setLeaveQuestionText(String text) {
        leaveQuestionText.set(text);
    }

    /**
     * What stands in the question before the reader leaves changes, on a line below the {@linkplain
     * #changedTextProperty() changed fields} (default <i>Discarded changes cannot be brought back.</i>); empty for
     * nothing.
     *
     * @return the leave note text property
     */
    public StringProperty leaveNoteTextProperty() {
        return leaveNoteText;
    }

    /**
     * Returns the leave note text.
     *
     * @return the text
     */
    public String getLeaveNoteText() {
        return leaveNoteText.get();
    }

    /**
     * Sets the leave note text.
     *
     * @param text the text
     */
    public void setLeaveNoteText(String text) {
        leaveNoteText.set(text);
    }

    /**
     * The text of the button that stays with the changes, in the question before the reader leaves them (default
     * <i>Keep editing</i>).
     *
     * @return the keep editing text property
     */
    public StringProperty keepEditingTextProperty() {
        return keepEditingText;
    }

    /**
     * Returns the keep editing text.
     *
     * @return the text
     */
    public String getKeepEditingText() {
        return keepEditingText.get();
    }

    /**
     * Sets the keep editing text.
     *
     * @param text the text
     */
    public void setKeepEditingText(String text) {
        keepEditingText.set(text);
    }

    /**
     * The name of the keys of the next tab in the window's list of keys (default <i>Next tab</i>).
     *
     * @return the next tab text property
     */
    public StringProperty nextTabTextProperty() {
        return nextTabText;
    }

    /**
     * Returns the next tab text.
     *
     * @return the text
     */
    public String getNextTabText() {
        return nextTabText.get();
    }

    /**
     * Sets the next tab text.
     *
     * @param text the text
     */
    public void setNextTabText(String text) {
        nextTabText.set(text);
    }

    /**
     * The name of the keys of the previous tab in the window's list of keys (default <i>Previous tab</i>).
     *
     * @return the previous tab text property
     */
    public StringProperty previousTabTextProperty() {
        return previousTabText;
    }

    /**
     * Returns the previous tab text.
     *
     * @return the text
     */
    public String getPreviousTabText() {
        return previousTabText.get();
    }

    /**
     * Sets the previous tab text.
     *
     * @param text the text
     */
    public void setPreviousTabText(String text) {
        previousTabText.set(text);
    }

    /**
     * The name of the form's context in the window's list of keys, once its {@linkplain Form#registerCommands
     * commands are registered} (default <i>Form</i>).
     *
     * @return the name of the form's context property
     */
    public StringProperty commandContextTextProperty() {
        return commandContextText;
    }

    /**
     * Returns the name of the form's context.
     *
     * @return the text
     */
    public String getCommandContextText() {
        return commandContextText.get();
    }

    /**
     * Sets the name of the form's context.
     *
     * @param text the text
     */
    public void setCommandContextText(String text) {
        commandContextText.set(text);
    }
}
