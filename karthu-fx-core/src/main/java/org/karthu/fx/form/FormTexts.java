package org.karthu.fx.form;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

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

    private final StringProperty saveText =
            new SimpleStringProperty(this, "saveText", "Save");
    private final StringProperty discardText =
            new SimpleStringProperty(this, "discardText", "Discard");
    private final StringProperty requiredLegendText =
            new SimpleStringProperty(this, "requiredLegendText", "* required");
    private final StringProperty noChangesText =
            new SimpleStringProperty(this, "noChangesText", "No changes");
    private final StringProperty changedText =
            new SimpleStringProperty(this, "changedText", "Changed: {0}");
    private final StringProperty notSavedYetText =
            new SimpleStringProperty(this, "notSavedYetText", "Not saved yet");
    private final StringProperty savingText =
            new SimpleStringProperty(this, "savingText", "Saving ...");
    private final StringProperty savedText =
            new SimpleStringProperty(this, "savedText", "Saved {0}");
    private final StringProperty timeFormatText =
            new SimpleStringProperty(this, "timeFormatText", "HH:mm");
    private final StringProperty helpText =
            new SimpleStringProperty(this, "helpText", "Help");
    private final StringProperty showFieldsText =
            new SimpleStringProperty(this, "showFieldsText", "Show the fields");
    private final StringProperty hideFieldsText =
            new SimpleStringProperty(this, "hideFieldsText", "Hide the fields");
    private final StringProperty foldedText =
            new SimpleStringProperty(this, "foldedText", "{0}, folded");
    private final StringProperty unfoldedText =
            new SimpleStringProperty(this, "unfoldedText", "{0}, unfolded");
    private final StringProperty commandContextText =
            new SimpleStringProperty(this, "commandContextText", "Form");

    /**
     * Creates the texts with their English defaults.
     */
    public FormTexts() {
    }

    /** Puts values into the places {0}, {1} and so on of a text, which an application may have set to null. */
    static String filled(String text, String... values) {
        String filled = text == null ? "" : text;
        for (int i = 0; i < values.length; i++) {
            filled = filled.replace("{" + i + "}", values[i]);
        }
        return filled;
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
