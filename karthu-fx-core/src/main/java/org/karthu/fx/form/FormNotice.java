package org.karthu.fx.form;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The place above the buttons where a form speaks about the whole record. It decides how that looks, and takes no room
 * while there is nothing to say.
 */
final class FormNotice extends StackPane {

    /** What a notice is about, which gives it its colour and its icon. */
    enum Kind {
        /** Something keeps the record from being saved. */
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
    private static final double PART_GAP = 10;
    private static final double LINE_GAP = 2;
    /** So wide that it is the place that decides where the parts wrap. */
    private static final double WRAP_LENGTH = 4000;

    private final FontIcon icon = new FontIcon();
    private final Label text = new Label();
    private final FlowPane line = new FlowPane(PART_GAP, LINE_GAP);
    private final HBox box = new HBox(ICON_GAP, icon, line);

    /** Creates the place with nothing to say. */
    FormNotice() {
        getStyleClass().add("form-notice");
        box.getStyleClass().add("form-notice-box");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setAccessibleRole(AccessibleRole.TEXT);
        text.getStyleClass().add("form-notice-text");
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE);
        line.setRowValignment(VPos.BASELINE);
        line.setPrefWrapLength(WRAP_LENGTH);
        HBox.setHgrow(line, Priority.ALWAYS);
        getChildren().add(box);
        hide();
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

    /** Says nothing any more. */
    void hide() {
        setVisible(false);
        setManaged(false);
        box.setAccessibleText(null);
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
                + parts.stream().map(Labeled::getText).collect(Collectors.joining(", "))).strip();
        if (!whole.equals(box.getAccessibleText())) {
            box.setAccessibleText(whole);
            box.notifyAccessibleAttributeChanged(AccessibleAttribute.TEXT);
        }
    }
}
