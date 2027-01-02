package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.karthu.fx.components.IconButtons;
import org.karthu.fx.markdown.MarkdownView;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.function.Consumer;

/**
 * The card of a section: its title and its text, and the fields beside them, or below them where the card is narrow. It
 * decides where each of them stands and what of them shows while the section is folded: the title and one line in place
 * of the fields.
 *
 * <p>All of it are children of this one region, which only gives them other places. A node that moved to another parent
 * as the card got narrow would lose the focus and with it the reader's place.
 */
final class FormSectionPane extends Region {

    private static final PseudoClass FOLDABLE_PSEUDO_CLASS = PseudoClass.getPseudoClass("foldable");
    private static final PseudoClass ERROR_PSEUDO_CLASS = PseudoClass.getPseudoClass("error");
    private static final PseudoClass WARNING_PSEUDO_CLASS = PseudoClass.getPseudoClass("warning");
    private static final KeyCombination ENTER = new KeyCodeCombination(KeyCode.ENTER);

    /** From this width of the card on, the title and the text stand beside the fields. */
    private static final double BESIDE_FROM = 600;
    private static final double HEAD_WIDTH = 240;
    private static final double BESIDE_GAP = 24;
    private static final double ABOVE_GAP = 10;
    private static final double TEXT_GAP = 4;

    private final FormSection section;
    private final FormTexts texts;
    private final FormGrid grid;
    private final Label title = new Label();
    /** How many errors or warnings the section has, at the right end of the title's line. */
    private final Label mark = new Label();
    private final HBox titleLine = new HBox(title, mark);
    /** The text, null for a section without one. */
    private final MarkdownView text;
    private final Button fold = new Button();
    private final Label summary = new Label();

    /**
     * Creates the card of a section.
     *
     * @param section the section, which has its title and its text
     * @param grid    the fields
     * @param texts   the form's texts
     * @param onLink  the form's handler of the links in the text
     */
    FormSectionPane(FormSection section, FormGrid grid, FormTexts texts, ObjectProperty<Consumer<String>> onLink) {
        this.section = section;
        this.grid = grid;
        this.texts = texts;
        getStyleClass().add("form-section");

        title.setText(section.getTitle());
        title.getStyleClass().add("form-section-title");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        mark.getStyleClass().add("form-section-state");
        mark.setMinWidth(USE_PREF_SIZE);
        setMark("", null);
        titleLine.getStyleClass().add("form-section-head");
        if (!section.getTitle().isEmpty()) {
            getChildren().add(titleLine);
        }
        text = section.getText().isBlank() ? null : markdown(section.getText());
        if (text != null) {
            text.onLinkActionProperty().bind(onLink);
            getChildren().add(text);
        }
        summary.getStyleClass().add("form-section-summary");
        summary.setVisible(false);
        getChildren().addAll(summary, grid);
    }

    private static MarkdownView markdown(String text) {
        MarkdownView view = new MarkdownView(text);
        view.getStyleClass().add("form-section-text");
        view.setFitToContent(true);
        view.setZoomBarVisible(false);
        return view;
    }

    /**
     * Says at the title how much is wrong in the section.
     *
     * @param text     what to say, empty for nothing
     * @param severity how bad it is, null for nothing
     */
    void setMark(String text, MessageSeverity severity) {
        mark.setText(text);
        mark.setVisible(!text.isEmpty());
        mark.setManaged(!text.isEmpty());
        mark.pseudoClassStateChanged(ERROR_PSEUDO_CLASS, severity == MessageSeverity.ERROR);
        mark.pseudoClassStateChanged(WARNING_PSEUDO_CLASS, severity == MessageSeverity.WARNING);
    }

    // --- Folding -------------------------------------------------------------------------------------

    /** Gives the title the icon that folds and unfolds the section. */
    void makeFoldable() {
        pseudoClassStateChanged(FOLDABLE_PSEUDO_CLASS, true);
        IconButtons.decorate(fold, BootstrapIcons.CHEVRON_DOWN, Bindings.createStringBinding(
                () -> FormTexts.filled(section.isFolded() ? texts.getFoldedText() : texts.getUnfoldedText(),
                        section.getTitle()),
                section.foldedProperty(), texts.foldedTextProperty(), texts.unfoldedTextProperty()));
        Tooltip action = new Tooltip();
        // Not Bindings.when, whose choice the texts would hold, and with it the form, as long as they are there.
        action.textProperty().bind(Bindings.createStringBinding(
                () -> section.isFolded() ? texts.getShowFieldsText() : texts.getHideFieldsText(),
                section.foldedProperty(), texts.showFieldsTextProperty(), texts.hideFieldsTextProperty()));
        fold.setTooltip(action);
        fold.getStyleClass().add("form-section-fold");
        fold.setOnAction(event -> toggle());
        // JavaFX's buttons know Space alone. Enter is the other key a reader presses a thing with that opens.
        fold.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (ENTER.match(event)) {
                event.consume();
                toggle();
            }
        });
        title.setOnMouseClicked(this::titleClicked);
        titleLine.getChildren().addFirst(fold);

        summary.setTextOverrun(OverrunStyle.ELLIPSIS);
        Tooltip whole = new Tooltip();
        whole.textProperty().bind(summary.textProperty());
        summary.tooltipProperty().bind(Bindings.when(summary.textTruncatedProperty())
                .then(whole).otherwise((Tooltip) null));
    }

    private void titleClicked(MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY && event.isStillSincePress()) {
            fold.requestFocus();
            toggle();
        }
    }

    private void toggle() {
        section.fold(!section.isFolded());
    }

    /** Shows the section folded or with its fields. */
    void showFolded(boolean folded) {
        if (folded && hasFocusInside()) {
            // Else JavaFX gives it to some field after the section, and the reader loses their place.
            fold.requestFocus();
        }
        ((FontIcon) fold.getGraphic()).setIconCode(
                folded ? BootstrapIcons.CHEVRON_RIGHT : BootstrapIcons.CHEVRON_DOWN);
        grid.setVisible(!folded);
        if (text != null) {
            text.setVisible(!folded);
        }
        summary.setVisible(folded);
        requestLayout();
    }

    /** Whether the focus is in a part that goes when the section folds. */
    private boolean hasFocusInside() {
        Scene scene = getScene();
        for (Node node = scene == null ? null : scene.getFocusOwner(); node != null; node = node.getParent()) {
            if (node == grid || node == text) {
                return true;
            }
        }
        return false;
    }

    /** Sets the line a folded section shows. */
    void setSummary(String line) {
        summary.setText(line);
    }

    /** Returns the nodes by which the place a reader scrolled to is found again, from top to bottom. */
    List<? extends Node> landmarks() {
        return grid.isVisible() ? grid.getShownRows() : List.of(this);
    }

    // --- Layout --------------------------------------------------------------------------------------

    private boolean hasHead() {
        return !section.getTitle().isEmpty() || text != null;
    }

    /**
     * Goes through the parts at a width, and lays them out if asked to.
     *
     * @return the height of the card
     */
    private double walk(double width, boolean layOut) {
        double left = snappedLeftInset();
        double top = snappedTopInset();
        double inner = Math.max(0, width - left - snappedRightInset());
        boolean beside = hasHead() && width >= BESIDE_FROM;
        double headWidth = beside ? HEAD_WIDTH : inner;

        double y = top;
        double titleHeight = 0;
        if (!section.getTitle().isEmpty()) {
            titleHeight = snapSizeY(titleLine.prefHeight(headWidth));
            place(titleLine, left, y, headWidth, titleHeight, layOut);
            y += titleHeight;
        }
        if (text != null && text.isVisible()) {
            y += titleHeight > 0 ? TEXT_GAP : 0;
            double textHeight = snapSizeY(text.prefHeight(headWidth));
            place(text, left, y, headWidth, textHeight, layOut);
            y += textHeight;
        }

        double bodyLeft = beside ? left + HEAD_WIDTH + BESIDE_GAP : left;
        double bodyTop = beside || !hasHead() ? top : y + ABOVE_GAP;
        double bodyWidth = Math.max(0, left + inner - bodyLeft);
        double bodyHeight;
        if (grid.isVisible()) {
            bodyHeight = snapSizeY(grid.prefHeight(bodyWidth));
            place(grid, bodyLeft, bodyTop, bodyWidth, bodyHeight, layOut);
        } else {
            // Beside the title, in the middle of its line.
            bodyHeight = Math.max(beside ? titleHeight : 0, snapSizeY(summary.prefHeight(-1)));
            place(summary, bodyLeft, bodyTop, bodyWidth, bodyHeight, layOut);
        }
        return Math.max(y, bodyTop + bodyHeight) + snappedBottomInset();
    }

    private void place(Region part, double x, double y, double width, double height, boolean layOut) {
        if (layOut) {
            part.resizeRelocate(snapPositionX(x), snapPositionY(y), width, height);
        }
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** Wide enough for the title and the text beside the fields. */
    @Override
    protected double computePrefWidth(double height) {
        double head = hasHead() ? HEAD_WIDTH + BESIDE_GAP : 0;
        return snappedLeftInset() + head + grid.prefWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + grid.minWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        return walk(width < 0 ? prefWidth(-1) : width, false);
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        walk(getWidth(), true);
    }
}
