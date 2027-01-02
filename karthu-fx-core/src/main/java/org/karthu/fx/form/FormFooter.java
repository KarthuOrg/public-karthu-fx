package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * The line below a form's fields: the legend on the left, and on the right the progress sign, the status,
 * <i>Discard</i> and <i>Save</i>. It decides how the record's standing is worded, when the buttons are grey and what
 * gives way while it is narrow: the legend first, then the end of the status, which its tooltip shows whole. The
 * buttons never do.
 */
final class FormFooter extends Region {

    private static final PseudoClass CHANGED_PSEUDO_CLASS = PseudoClass.getPseudoClass("changed");
    private static final DateTimeFormatter DEFAULT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final double GAP = 8;
    private static final double PROGRESS_SIZE = 16;

    private final FormTexts texts;
    private final FormRecord record;
    private final FormCall call;
    private final FormFocus focus;
    private final FormCheck check;
    private final Label legend = new Label();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label status = new Label();
    private final Button discard = new Button();
    private final Button save = new Button();

    /**
     * Creates the footer of a form.
     *
     * @param texts     the texts
     * @param record    the record the form shows
     * @param call      what the form asks of the application
     * @param focus     the focus, which a button that turns grey gives back
     * @param check     what is required and what there is to warn of
     * @param onDiscard what <i>Discard</i> does
     * @param onSave    what <i>Save</i> does
     */
    FormFooter(FormTexts texts, FormRecord record, FormCall call, FormFocus focus, FormCheck check,
               Runnable onDiscard, Runnable onSave) {
        this.texts = texts;
        this.record = record;
        this.call = call;
        this.focus = focus;
        this.check = check;
        getStyleClass().add("form-footer");

        legend.getStyleClass().add("form-legend");
        legend.textProperty().bind(texts.requiredLegendTextProperty());

        progress.getStyleClass().add("form-progress");
        progress.accessibleTextProperty().bind(texts.savingTextProperty());
        progress.visibleProperty().bind(call.runningProperty());

        status.getStyleClass().add("form-status");
        status.textProperty().bind(Bindings.createStringBinding(this::statusText, record.stateProperty(),
                call.runningProperty(), texts.noChangesTextProperty(), texts.changedTextProperty(),
                texts.notSavedYetTextProperty(), texts.savingTextProperty(), texts.savedTextProperty(),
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
        stateChanged();
    }

    // --- What it says --------------------------------------------------------------------------------

    private String statusText() {
        FormRecord.State state = record.getState();
        if (call.isRunning()) {
            return texts.getSavingText();
        }
        if (!state.stored()) {
            return texts.getNotSavedYetText();
        }
        if (state.isChanged()) {
            String labels = state.changed().stream().map(FormEntry::getLabel).collect(Collectors.joining(", "));
            return FormTexts.filled(texts.getChangedText(), labels);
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
     */
    private void stateChanged() {
        FormRecord.State state = record.getState();
        boolean nothingToSave = !state.isSavable();
        boolean nothingToDiscard = !state.isChanged();
        if (nothingToSave && hasFocus(save) || nothingToDiscard && hasFocus(discard)) {
            focus.giveBack();
        }
        save.setDisable(nothingToSave);
        discard.setDisable(nothingToDiscard);
        status.pseudoClassStateChanged(CHANGED_PSEUDO_CLASS, state.isChanged());
    }

    private static boolean hasFocus(Button button) {
        return button.getScene() != null && button.getScene().getFocusOwner() == button;
    }

    // --- Layout --------------------------------------------------------------------------------------

    @Override
    protected void layoutChildren() {
        double left = snappedLeftInset();
        double top = snappedTopInset();
        double height = getHeight() - top - snappedBottomInset();
        double right = place(save, getWidth() - snappedRightInset(), widthOf(save), top, height);
        right = place(discard, right - GAP, widthOf(discard), top, height);
        right -= 2 * GAP;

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

    @Override
    protected double computePrefWidth(double height) {
        return computeMinWidth(height) + legend.prefWidth(-1) + status.prefWidth(-1) + 2 * GAP;
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + PROGRESS_SIZE + widthOf(discard) + widthOf(save) + 4 * GAP
                + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double content = Math.max(PROGRESS_SIZE, Math.max(save.prefHeight(-1), status.prefHeight(-1)));
        return snappedTopInset() + snapSizeY(content) + snappedBottomInset();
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
