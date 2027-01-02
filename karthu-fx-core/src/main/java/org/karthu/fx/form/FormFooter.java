package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The line below a form's fields: the actions and the legend on the left, and on the right the progress sign, the
 * status, <i>Discard</i> and <i>Save</i>. It decides how the record's standing is worded, when the buttons are grey and
 * what gives way while it is narrow: the legend first, then the end of the status, which its tooltip shows whole. The
 * buttons never do. Where the actions would leave nothing of the status, they take a line of their own above it.
 */
final class FormFooter extends Region {

    private static final PseudoClass CHANGED_PSEUDO_CLASS = PseudoClass.getPseudoClass("changed");
    private static final DateTimeFormatter DEFAULT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    /** So many changed fields the status names, also where they stand on several tabs. */
    private static final int NAMED_FIELDS = 3;
    private static final double GAP = 8;
    private static final double PROGRESS_SIZE = 16;
    /**
     * The room for the status below which the actions go to a line of their own. It does not go by what the status
     * says, or the footer would change its height as the reader types.
     */
    private static final double STATUS_ROOM = 120;

    private final FormTexts texts;
    private final FormMode mode;
    private final FormRecord record;
    private final ApplicationCall call;
    private final FormFocus focus;
    private final FormCheck check;
    private final Label legend = new Label();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label status = new Label();
    /** Takes the changes back, and in a dialog closes that as well, also where there are no changes to take back. */
    private final Button discard = new Button();
    private final Button save = new Button();
    /** The buttons of the actions, in the order they were added. */
    private final List<Button> actions = new ArrayList<>();
    private boolean inDialog;

    /**
     * Creates the footer of a form.
     *
     * @param texts     the texts
     * @param mode      whether the reader saves what they changed
     * @param record    the record the form shows
     * @param call      what the form asks of the application
     * @param focus     the focus, which a button that turns grey gives back
     * @param check     what is required and what there is to warn of
     * @param onDiscard what <i>Discard</i> does
     * @param onSave    what <i>Save</i> does
     */
    FormFooter(FormTexts texts, FormMode mode, FormRecord record, ApplicationCall call, FormFocus focus,
               FormCheck check, Runnable onDiscard, Runnable onSave) {
        this.texts = texts;
        this.mode = mode;
        this.record = record;
        this.call = call;
        this.focus = focus;
        this.check = check;
        getStyleClass().add("form-footer");

        legend.getStyleClass().add("form-legend");
        legend.textProperty().bind(texts.requiredLegendTextProperty());

        progress.getStyleClass().add("form-progress");
        progress.accessibleTextProperty().bind(Bindings.createStringBinding(this::runningText,
                call.runningProperty(), texts.savingTextProperty(), texts.actionRunningTextProperty()));
        progress.visibleProperty().bind(call.runningProperty());

        status.getStyleClass().add("form-status");
        status.textProperty().bind(Bindings.createStringBinding(this::statusText, record.stateProperty(),
                mode.readOnlyProperty(), mode.footerVisibleProperty(),
                call.runningProperty(), texts.noChangesTextProperty(), texts.changedTextProperty(),
                texts.changedInTabsTextProperty(),
                texts.notSavedYetTextProperty(), texts.savingTextProperty(), texts.actionRunningTextProperty(),
                texts.savedTextProperty(),
                texts.timeFormatTextProperty(), texts.savedWithWarningsTextProperty(), texts.oneWarningTextProperty(),
                texts.warningsTextProperty(), check.warningsProperty()));
        Tooltip wholeStatus = new Tooltip();
        wholeStatus.textProperty().bind(status.textProperty());
        status.tooltipProperty().bind(Bindings.when(status.textTruncatedProperty())
                .then(wholeStatus).otherwise((Tooltip) null));

        discard.getStyleClass().add("form-discard");
        discard.textProperty().bind(texts.discardTextProperty());
        discard.setOnAction(event -> onDiscard.run());

        save.getStyleClass().addAll("primary-button", "form-save");
        save.textProperty().bind(texts.saveTextProperty());
        save.setOnAction(event -> onSave.run());

        getChildren().addAll(legend, progress, status, discard, save);
        check.requiredProperty().addListener(observable -> requestLayout());
        record.stateProperty().addListener((observable, before, state) -> stateChanged());
        call.setOnEnd(this::stateChanged);
        stateChanged();
        mode.onChange(this::modeChanged);
        modeChanged();
    }

    /** Adds the button of an action after those that are there, also in the order of the Tab key. */
    void add(Button action) {
        getChildren().add(actions.size(), action);
        actions.add(action);
        modeChanged();
    }

    /**
     * Makes the footer one of a dialog: <i>Cancel</i>, which can be pressed at any time, stands in place of
     * <i>Discard</i>, and the other button says what the dialog is for. While the form is read-only there is only the
     * first, and it says <i>Close</i>, since there is nothing to cancel.
     *
     * @param saveText the text of the other button; where it holds null, the one of the form's texts stays
     * @param onCancel what <i>Cancel</i> and <i>Close</i> do
     */
    void standInDialog(ObservableValue<String> saveText, Runnable onCancel) {
        inDialog = true;
        discard.getStyleClass().removeAll("form-discard", "form-cancel");
        discard.getStyleClass().add("form-cancel");
        // Not Bindings.when, whose choice the texts would hold, and with it the form, as long as they are there.
        discard.textProperty().bind(Bindings.createStringBinding(
                () -> mode.isReadOnly() ? texts.getCloseText() : texts.getCancelText(),
                mode.readOnlyProperty(), texts.closeTextProperty(), texts.cancelTextProperty()));
        discard.setOnAction(event -> onCancel.run());
        save.textProperty().bind(Bindings.createStringBinding(
                () -> saveText.getValue() == null ? texts.getSaveText() : saveText.getValue(),
                saveText, texts.saveTextProperty()));
        stateChanged();
        modeChanged();
    }

    // --- What it says --------------------------------------------------------------------------------

    /** Returns what the button that saves says. */
    String getSaveText() {
        return save.getText();
    }

    /** What the application is being asked for, empty while it is not. */
    private String runningText() {
        return call.isRunning() ? call.getRequest().running().get() : "";
    }

    /**
     * Says what was changed, for the status and for the question before the reader leaves it: the names of the fields,
     * or for many of them on several tabs, their number and the tabs' titles.
     */
    String changedText() {
        List<FormEntry<?>> changed = record.getState().changed();
        if (changed.size() > NAMED_FIELDS && changed.getFirst().getTab().isOneOfSeveral()) {
            String tabs = changed.stream().sorted(FormTabs.BY_TAB).map(entry -> entry.getTab().getTitle()).distinct()
                    .collect(Collectors.joining(", "));
            return FormTexts.filled(texts.getChangedInTabsText(), Integer.toString(changed.size()), tabs);
        }
        return FormTexts.filled(texts.getChangedText(),
                changed.stream().map(FormEntry::getLabel).collect(Collectors.joining(", ")));
    }

    private String statusText() {
        FormRecord.State state = record.getState();
        if (call.isRunning()) {
            return runningText();
        }
        if (!mode.offersSave()) {
            return "";
        }
        if (!state.stored()) {
            return texts.getNotSavedYetText();
        }
        if (state.isChanged()) {
            return changedText();
        }
        if (state.savedAt() == null) {
            return texts.getNoChangesText();
        }
        int warnings = check.warningsProperty().get();
        return warnings == 0 ? FormTexts.filled(texts.getSavedText(), time(state.savedAt()))
                : FormTexts.filled(texts.getSavedWithWarningsText(), time(state.savedAt()),
                        texts.countOfWarnings(warnings));
    }

    /** The time in the pattern of the texts, or in the default one when the formatter does not take the pattern. */
    private String time(LocalDateTime time) {
        String pattern = texts.getTimeFormatText();
        if (pattern != null) {
            try {
                return DateTimeFormatter.ofPattern(pattern).format(time);
            } catch (IllegalArgumentException | DateTimeException refused) {
                // The application's pattern is none the formatter takes: the default stands in.
            }
        }
        return DEFAULT_TIME.format(time);
    }

    /**
     * Greys a button while it has nothing to do. The reader who pressed it is not left without a place then, nor sent
     * to the first control of the window, where JavaFX would put the focus: it goes back to the field they came from.
     * While the application is asked both stay as they are, whatever changes meanwhile: what there is to do is known
     * once it answered.
     */
    private void stateChanged() {
        FormRecord.State state = record.getState();
        status.pseudoClassStateChanged(CHANGED_PSEUDO_CLASS, state.isChanged());
        if (call.isRunning()) {
            return;
        }
        boolean nothingToSave = !state.isSavable();
        boolean nothingToDiscard = !state.isChanged() && !inDialog;
        if (nothingToSave && hasFocus(save) || nothingToDiscard && hasFocus(discard)) {
            focus.giveBack();
        }
        save.setDisable(nothingToSave);
        discard.setDisable(nothingToDiscard);
    }

    /** Shows the buttons the reader has a use for, and nothing at all without one. */
    private void modeChanged() {
        boolean offersSave = mode.offersSave();
        boolean offersDiscard = offersDiscard();
        boolean shown = mode.isFooterVisible() && (offersDiscard || !actions.isEmpty());
        if (!offersSave && hasFocus(save) || !offersDiscard && hasFocus(discard)
                || !shown && actions.stream().anyMatch(FormFooter::hasFocus)) {
            focus.giveBack();
        }
        save.setVisible(offersSave);
        discard.setVisible(offersDiscard);
        setVisible(shown);
        setManaged(shown);
        requestLayout();
    }

    /** Whether the button that discards shows. In a dialog it closes that, which the reader wants in any case. */
    private boolean offersDiscard() {
        return mode.offersSave() || inDialog && mode.isFooterVisible();
    }

    private static boolean hasFocus(Button button) {
        return button.getScene() != null && button.getScene().getFocusOwner() == button;
    }

    // --- Layout --------------------------------------------------------------------------------------

    @Override
    protected void layoutChildren() {
        double top = snappedTopInset();
        double height = lineHeight();
        double left = snappedLeftInset();
        for (Button action : actions) {
            left = place(action, left + widthOf(action), widthOf(action), top, height) + widthOf(action) + GAP;
        }
        if (actionsStandAbove(getWidth())) {
            left = snappedLeftInset();
            top += height + GAP;
        } else if (!actions.isEmpty()) {
            left += GAP;
        }
        double right = getWidth() - snappedRightInset();
        if (mode.offersSave()) {
            right = place(save, right, widthOf(save), top, height) - GAP;
        }
        if (offersDiscard()) {
            right = place(discard, right, widthOf(discard), top, height) - 2 * GAP;
        }

        double progressRoom = PROGRESS_SIZE + GAP;
        double statusWidth = snapSizeX(status.prefWidth(-1));
        double legendWidth = snapSizeX(legend.prefWidth(-1));
        boolean legendFits = left + legendWidth + 2 * GAP + progressRoom + statusWidth <= right;
        legend.setVisible(legendFits && check.requiredProperty().get());
        place(legend, left + legendWidth, legendWidth, top, height);

        double statusRoom = Math.max(0, right - left - progressRoom);
        double statusLeft = place(status, right, Math.min(statusWidth, statusRoom), top, height);
        place(progress, statusLeft - GAP, PROGRESS_SIZE, top, height);
    }

    /**
     * Lays a child out with its right edge at a place, in the middle of the line.
     *
     * @return the child's left edge
     */
    private double place(Region child, double right, double width, double top, double height) {
        double childHeight = child == progress ? PROGRESS_SIZE : Math.min(height, snapSizeY(child.prefHeight(width)));
        double x = snapPositionX(right - width);
        child.resizeRelocate(x, snapPositionY(top + (height - childHeight) / 2), snapSizeX(width), childHeight);
        return x;
    }

    /** A button's width: its text's, and no less than the theme gives a button here. */
    private static double widthOf(Button button) {
        return Math.max(button.minWidth(-1), button.prefWidth(-1));
    }

    /** The width of the actions side by side, with the gap to what follows them on the same line. */
    private double actionsWidth() {
        return actions.isEmpty() ? 0 : actions.stream().mapToDouble(action -> widthOf(action) + GAP).sum() + GAP;
    }

    /** What the progress sign and the buttons take at least, with the gaps around a status. */
    private double restWidth() {
        double buttons = (offersDiscard() ? widthOf(discard) + 2 * GAP : 0)
                + (mode.offersSave() ? widthOf(save) + GAP : 0);
        return PROGRESS_SIZE + GAP + buttons;
    }

    /** Whether the actions have no room beside the rest at a width. */
    private boolean actionsStandAbove(double width) {
        return !actions.isEmpty() && width >= 0
                && width - snappedLeftInset() - snappedRightInset() < actionsWidth() + restWidth() + STATUS_ROOM;
    }

    private double lineHeight() {
        return snapSizeY(Math.max(PROGRESS_SIZE, Math.max(save.prefHeight(-1), status.prefHeight(-1))));
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + actionsWidth() + restWidth() + legend.prefWidth(-1) + status.prefWidth(-1)
                + 2 * GAP + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + Math.max(actionsWidth() - 2 * GAP, restWidth()) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double content = actionsStandAbove(width) ? 2 * lineHeight() + GAP : lineHeight();
        return snappedTopInset() + content + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected double computeMaxHeight(double width) {
        return computePrefHeight(width);
    }
}
