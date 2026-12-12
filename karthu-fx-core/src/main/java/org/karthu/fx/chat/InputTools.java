package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;

import java.util.List;

/**
 * The row under the chat's input, an {@link HBox} that gives way in a narrow chat rather than cut off a text: first
 * the hint hides, which shows only while it fits whole, then the switch's buttons show their icons only, each mode's
 * text then its tooltip; a mode's text is its accessible text either way. Every other control of the row keeps its
 * size, the send button and the paperclip too.
 */
final class InputTools extends HBox {

    private final Label hint;
    /** The switch's buttons, each with the tooltip it shows while it shows its icon only. */
    private final List<ToggleButton> modes;
    /** Whether the switch's buttons show their icons only. */
    private boolean iconsOnly;

    /**
     * Makes the row of the controls in their order.
     *
     * @param hint     the hint, which gives way first
     * @param modes    the switch's buttons, which give way next, each with its text bound
     * @param controls the row's controls in their order, the hint and the switch among them
     */
    InputTools(Label hint, List<ToggleButton> modes, Node... controls) {
        super(controls);
        this.hint = hint;
        this.modes = modes;
        hint.setMinWidth(0);
        for (ToggleButton mode : modes) {
            mode.setMinWidth(USE_PREF_SIZE);
            mode.accessibleTextProperty().bind(mode.textProperty());
        }
        for (Node control : controls) {
            if (control != hint && control instanceof Region region) {
                region.setMinWidth(USE_PREF_SIZE);
            }
        }
    }

    @Override
    protected void layoutChildren() {
        showIconsOnly(widthWithWords() > getWidth());
        super.layoutChildren();
        // The hint gets the room the others leave; cut off it says nothing whole, so it rather hides.
        hint.setVisible(hint.getWidth() >= hint.prefWidth(-1));
    }

    /**
     * As narrow as the row with the switch's icons only and without the hint, so that a chat is never narrower than
     * its row: while the buttons show their words, the row without the room of each word, rounded down per button,
     * which leaves it no narrower than with the icons.
     */
    @Override
    protected double computeMinWidth(double height) {
        double width = computePrefWidth(height) - snapSizeX(hint.prefWidth(-1));
        if (!iconsOnly) {
            for (ToggleButton mode : modes) {
                if (mode.isManaged()) {
                    width -= Math.floor(textRoom(mode, mode.getText()));
                }
            }
        }
        return width;
    }

    /**
     * The width the row needs without the hint, the switch's buttons with their words: as they show, or while they
     * show their icons only, with the room each word takes beside its icon, rounded up per button, so that the words
     * come back only where they fit whole.
     */
    private double widthWithWords() {
        double width = computePrefWidth(-1) - snapSizeX(hint.prefWidth(-1));
        if (iconsOnly) {
            for (ToggleButton mode : modes) {
                if (mode.isManaged()) {
                    width += snapSizeX(textRoom(mode, mode.getText()));
                }
            }
        }
        return width;
    }

    /** Lets the switch's buttons show their icons only, each with its text as its tooltip, or their words. */
    private void showIconsOnly(boolean only) {
        if (only == iconsOnly) {
            return;
        }
        iconsOnly = only;
        for (ToggleButton mode : modes) {
            mode.setContentDisplay(only ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
            if (only) {
                Tooltip tooltip = new Tooltip();
                tooltip.textProperty().bind(mode.textProperty());
                mode.setTooltip(tooltip);
            } else {
                mode.setTooltip(null);
            }
        }
    }

    /**
     * The room a text takes in a labeled beside its graphic: the text in the labeled's font, the gap and the label's
     * padding; none for no text.
     */
    static double textRoom(Labeled labeled, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        Text probe = new Text(text);
        probe.setFont(labeled.getFont());
        return probe.getLayoutBounds().getWidth() + labeled.getGraphicTextGap() + labeled.getLabelPadding().getLeft()
                + labeled.getLabelPadding().getRight();
    }
}
