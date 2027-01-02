package org.karthu.fx.theme.scale;

import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Skin;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.stage.PopupWindow;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.util.List;

/**
 * How a popup control at a scale other than 1.0 fits its screen and stands beside what opened it. JavaFX does both by
 * the popup's size at 100 %: a menu longer than the screen would end below it instead of scrolling, a submenu left of
 * its menu and a menu above its button would cover them, and a list near the screen's edge would end beyond it. Here
 * they are done by the size the popup really has.
 *
 * <p>JavaFX moves every popup onto the screen after that, at any scale, as far as it fits, except a combo box's list.
 */
final class PopupFit {

    /** How far apart a popup and what opened it may be and still touch: JavaFX rounds places to whole pixels. */
    private static final double TOUCHING = 1;

    /** How far from the pointer JavaFX opens the tooltip of a control, in pixels of the screen. */
    private static final double TOOLTIP_RIGHT_OF_POINTER = 10;
    private static final double TOOLTIP_BELOW_POINTER = 7;

    private final PopupControl popup;
    /** Puts an open list of a combo box back when JavaFX has sized or placed it anew, as when its entries change. */
    private final InvalidationListener listChanged = observable -> placeList();
    private double scale;
    /** What the popup shows, null before its style sheets gave it its skin. */
    private Region content;
    private Largest width;
    private Largest height;
    /** Whether a tooltip breaks its text into lines because of its largest width. */
    private boolean wrapped;
    /** Whether a control's tooltip opens next for the second time, above the pointer. */
    private boolean opensAbovePointer;

    /**
     * Creates the fit of a popup.
     *
     * @param popup the popup
     */
    PopupFit(PopupControl popup) {
        this.popup = popup;
    }

    /**
     * Fits the popup as it opens: its content gets a largest size, at which a menu and a list scroll, and the popup its
     * place.
     *
     * @param scale the scale the popup shows at
     */
    void fit(double scale) {
        this.scale = scale;
        // A popup that opens for the first time gets its skin from its style sheets.
        popup.getScene().getRoot().applyCss();
        Skin<?> skin = popup.getSkin();
        if (skin == null || !(skin.getNode() instanceof Region shown)) {
            return;
        }
        if (shown != content) {
            letGo();
            content = shown;
            width = new Largest(content.maxWidthProperty(), popup.maxWidthProperty());
            height = new Largest(content.maxHeightProperty(), popup.maxHeightProperty());
            if (comboBox() != null) {
                content.widthProperty().addListener(listChanged);
                content.heightProperty().addListener(listChanged);
                popup.anchorXProperty().addListener(listChanged);
                popup.anchorYProperty().addListener(listChanged);
            }
        }
        Rectangle2D screen = screen();
        width.limit(screen.getWidth() / scale);
        height.limit(screen.getHeight() / scale);
        if (popup instanceof Tooltip tooltip) {
            wrap(tooltip);
        }
        if (popup instanceof Tooltip tooltip && tooltip.getOwnerNode() == null) {
            placeTooltip(tooltip);
        } else if (comboBox() != null) {
            placeList();
        } else {
            placeBesideOwner();
        }
    }

    /** Lets the popup's content be as large as it was before. */
    void letGo() {
        if (content != null) {
            width.letGo();
            height.letGo();
            if (wrapped) {
                ((Tooltip) popup).setWrapText(false);
                wrapped = false;
            }
            content.widthProperty().removeListener(listChanged);
            content.heightProperty().removeListener(listChanged);
            popup.anchorXProperty().removeListener(listChanged);
            popup.anchorYProperty().removeListener(listChanged);
            content = null;
        }
    }

    /** Breaks the text of a tooltip into lines that would leave something out at its largest width otherwise. */
    private void wrap(Tooltip tooltip) {
        if (!tooltip.isWrapText() && !tooltip.wrapTextProperty().isBound()
                && tooltip.prefWidth(-1) > tooltip.getMaxWidth()) {
            tooltip.setWrapText(true);
            wrapped = true;
        }
    }

    /**
     * Keeps a popup beside its owner that JavaFX put there: what faces the owner stays where it is, and where the
     * screen has no room on that side, the popup goes to the other one.
     */
    private void placeBesideOwner() {
        Node owner = popup.getOwnerNode();
        Bounds beside = owner == null ? null : owner.localToScreen(owner.getLayoutBounds());
        if (beside == null || popup.getAnchorLocation() != PopupWindow.AnchorLocation.CONTENT_TOP_LEFT) {
            return;
        }
        Rectangle2D screen = screen();
        double foundWidth = popup.prefWidth(-1);
        double foundHeight = popup.prefHeight(-1);
        popup.setAnchorX(new Side(beside.getMinX(), beside.getMaxX(), screen.getMinX(), screen.getMaxX())
                .place(popup.getAnchorX(), foundWidth, Math.min(foundWidth * scale, screen.getWidth())));
        popup.setAnchorY(new Side(beside.getMinY(), beside.getMaxY(), screen.getMinY(), screen.getMaxY())
                .place(popup.getAnchorY(), foundHeight, Math.min(foundHeight * scale, screen.getHeight())));
    }

    /**
     * Puts the open list of a combo box, or the popup of a date or colour picker, under its box, above it where the
     * screen has no room below, and wholly on the screen. JavaFX sizes such a popup itself and may do so while it is
     * open, so this holds its largest size as well.
     */
    private void placeList() {
        Node box = comboBox();
        Bounds beside = box == null || !popup.isShowing() ? null : box.localToScreen(box.getLayoutBounds());
        if (beside == null) {
            return;
        }
        Rectangle2D screen = screen();
        double shownWidth = Math.min(content.getWidth() * scale, screen.getWidth());
        double shownHeight = Math.min(content.getHeight() * scale, screen.getHeight());
        content.resize(shownWidth / scale, shownHeight / scale);
        double x = beside.getMinX();
        double y = new Side(beside.getMinY(), beside.getMaxY(), screen.getMinY(), screen.getMaxY())
                .place(beside.getMaxY(), shownHeight, shownHeight);
        popup.setAnchorX(Math.max(screen.getMinX(), Math.min(x, screen.getMaxX() - shownWidth)));
        popup.setAnchorY(Math.max(screen.getMinY(), Math.min(y, screen.getMaxY() - shownHeight)));
    }

    /**
     * Keeps a control's tooltip that opens under the pointer away from it by the scale. JavaFX opens it at a fixed
     * distance that leaves room for the shadow at 1.0 alone: at a larger scale the shadow would lie under the pointer,
     * which would leave the control by that, and the tooltip would close as it opens. JavaFX gives such a tooltip no
     * owner node; one the application shows at a place of its own stands there.
     *
     * <p>Where the screen has no room below the pointer for that distance, JavaFX is to open the tooltip above it. It
     * does when it finds the tooltip higher than it asked for: it closes it and opens it a second time.
     */
    private void placeTooltip(Tooltip tooltip) {
        if (scale <= 1) {
            return;
        }
        tooltip.setAnchorX(tooltip.getAnchorX() + TOOLTIP_RIGHT_OF_POINTER * (scale - 1));
        double below = tooltip.getAnchorY() + TOOLTIP_BELOW_POINTER * (scale - 1);
        if (opensAbovePointer) {
            opensAbovePointer = false;
        } else if (below + tooltip.prefHeight(-1) * scale <= screen().getMaxY()) {
            tooltip.setAnchorY(below);
        } else {
            opensAbovePointer = true;
            tooltip.setAnchorY(tooltip.getAnchorY() - 1);
        }
    }

    /** The combo box, date picker or colour picker the popup belongs to, null for none: it opens over their window. */
    private ComboBoxBase<?> comboBox() {
        return popup.getOwnerNode() == null && popup.getStyleableParent() instanceof ComboBoxBase<?> box ? box : null;
    }

    /** The usable area of the screen the popup opens on. */
    private Rectangle2D screen() {
        List<Screen> screens = Screen.getScreensForRectangle(popup.getAnchorX(), popup.getAnchorY(), 1, 1);
        Window owner = popup.getOwnerWindow();
        if (screens.isEmpty() && owner != null) {
            screens = Screen.getScreensForRectangle(owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight());
        }
        return (screens.isEmpty() ? Screen.getPrimary() : screens.getFirst()).getVisualBounds();
    }

    /**
     * The owner of a popup and the screen along one axis.
     *
     * @param ownerStart  where the owner starts
     * @param ownerEnd    where it ends
     * @param screenStart where the screen starts
     * @param screenEnd   where it ends
     */
    private record Side(double ownerStart, double ownerEnd, double screenStart, double screenEnd) {

        /**
         * Where a popup starts.
         *
         * @param found where it would start by JavaFX
         * @param size  the size JavaFX found that by
         * @param shown the size it really has
         * @return its start
         */
        private double place(double found, double size, double shown) {
            double afterOwner = found - ownerEnd;
            double beforeOwner = ownerStart - found - size;
            if (afterOwner >= -TOUCHING) {
                double other = ownerStart - afterOwner - shown;
                return found + shown > screenEnd && other >= screenStart ? other : found;
            }
            if (beforeOwner >= -TOUCHING) {
                double same = ownerStart - beforeOwner - shown;
                double other = ownerEnd + beforeOwner;
                return same < screenStart && other + shown <= screenEnd ? other : same;
            }
            if (found < ownerStart && Math.abs(found + size - screenEnd) <= TOUCHING) {
                // It was to start with its owner and moved to end with the screen.
                return Math.min(ownerStart, screenEnd - shown);
            }
            return found;
        }
    }

    /** The largest size of a popup's content along one axis. */
    private static final class Largest {

        private final DoubleProperty size;
        /** The size without a limit, below 0 when the content computes it, and the limit it has now. */
        private double own;
        private double limited = Double.NaN;

        /** A skin that follows the popup's largest size, as a tooltip's does, gets it there. */
        private Largest(DoubleProperty ofContent, DoubleProperty ofPopup) {
            this.size = ofContent.isBound() ? ofPopup : ofContent;
        }

        private void limit(double screen) {
            if (size.get() != limited) {
                own = size.get();
            }
            limited = own < 0 ? screen : Math.min(own, screen);
            size.set(limited);
        }

        private void letGo() {
            if (size.get() == limited) {
                size.set(own);
            }
        }
    }
}
