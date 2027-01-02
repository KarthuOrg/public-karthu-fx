package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import org.karthu.fx.components.IconButtons;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The place above the buttons where a form speaks about the whole record. It decides how that looks, and takes no room
 * while there is nothing to say. The reader can close what it says, and is back in their field then.
 */
final class FormNotice extends StackPane {

    /** What a notice is about, which gives it its colour and its icon. */
    enum Kind {
        /** Something keeps the record from being saved, or went wrong. */
        ERROR("error", BootstrapIcons.EXCLAMATION_CIRCLE),
        /** Something went well. */
        SUCCESS("success", BootstrapIcons.CHECK_CIRCLE);

        private final PseudoClass pseudoClass;
        private final Ikon icon;

        Kind(String name, Ikon icon) {
            pseudoClass = PseudoClass.getPseudoClass(name);
            this.icon = icon;
        }
    }

    private static final double ICON_GAP = 8;
    /** About six lines. More of a text would take the place of the fields; the tooltip has the rest. */
    private static final double MAX_TEXT_HEIGHT = 110;
    private static final double TOOLTIP_WIDTH = 600;

    private final FontIcon icon = new FontIcon();
    private final Label text = new Label();
    private final FormNoticeLine line = new FormNoticeLine();
    private final Button close = new Button();
    private final HBox box = new HBox(ICON_GAP, icon, line, close);
    private final Runnable giveFocusBack;

    /**
     * Creates the place with nothing to say.
     *
     * @param closeText     what the button that closes it does, for its tooltip and a screen reader
     * @param giveFocusBack puts the focus back into the field the reader was in last
     */
    FormNotice(ObservableValue<String> closeText, Runnable giveFocusBack) {
        this.giveFocusBack = giveFocusBack;
        getStyleClass().add("form-notice");
        box.getStyleClass().add("form-notice-box");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setAccessibleRole(AccessibleRole.TEXT);
        text.getStyleClass().add("form-notice-text");
        text.setWrapText(true);
        text.setMaxHeight(MAX_TEXT_HEIGHT);
        Tooltip whole = new Tooltip();
        whole.textProperty().bind(text.textProperty());
        whole.setWrapText(true);
        whole.setMaxWidth(TOOLTIP_WIDTH);
        text.tooltipProperty().bind(Bindings.when(text.textTruncatedProperty())
                .then(whole).otherwise((Tooltip) null));
        IconButtons.decorate(close, BootstrapIcons.X, closeText);
        close.getStyleClass().add("form-notice-close");
        HBox.setHgrow(line, Priority.ALWAYS);
        getChildren().add(box);
        hide();
    }

    /** Sets what the button does that closes the notice: whoever says something has to know that it is gone. */
    void setOnClose(Runnable closed) {
        close.setOnAction(event -> closed.run());
    }

    /**
     * Says something.
     *
     * @param kind  what it is about
     * @param words what there is to say
     * @param parts what follows the words on the same lines
     */
    void show(Kind kind, String words, List<? extends Labeled> parts) {
        for (Kind each : Kind.values()) {
            box.pseudoClassStateChanged(each.pseudoClass, each == kind);
        }
        icon.setIconCode(kind.icon);
        text.setText(words);
        List<Node> shown = new ArrayList<>();
        shown.add(text);
        shown.addAll(parts);
        // A link that stays keeps the focus.
        if (!line.getChildren().equals(shown)) {
            line.getChildren().setAll(shown);
        }
        setVisible(true);
        setManaged(true);
        tellScreenReader(parts);
    }

    /** Says nothing any more. The reader who is here, at a link or the button, goes back to their field. */
    void hide() {
        if (isVisible() && holdsFocus()) {
            giveFocusBack.run();
        }
        setVisible(false);
        setManaged(false);
        box.setAccessibleText(null);
    }

    private boolean holdsFocus() {
        Node owner = getScene() == null ? null : getScene().getFocusOwner();
        while (owner != null && owner != this) {
            owner = owner.getParent();
        }
        return owner != null;
    }

    /**
     * As narrow as it can be: a list that appears must not widen the form in a place that goes by what the form asks
     * for.
     */
    @Override
    protected double computePrefWidth(double height) {
        return computeMinWidth(height);
    }

    /** Nothing here has the focus as it appears, so a screen reader is told of the whole text. */
    private void tellScreenReader(List<? extends Labeled> parts) {
        String whole = (text.getText() + " "
                + parts.stream().map(Labeled::getText).collect(Collectors.joining(", "))).strip()
                // No comma after the title of a tab, whose fields follow.
                .replace(":, ", ": ");
        if (!whole.equals(box.getAccessibleText())) {
            box.setAccessibleText(whole);
            box.notifyAccessibleAttributeChanged(AccessibleAttribute.TEXT);
        }
    }
}
