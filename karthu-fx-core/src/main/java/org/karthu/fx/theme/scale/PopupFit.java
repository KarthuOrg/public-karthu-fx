package org.karthu.fx.theme.scale;

import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Skin;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.PopupWindow;
import javafx.stage.Screen;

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
    /** Lets go as the popup closes: JavaFX measures it before it opens again, at whatever scale there is then. */
    private final InvalidationListener closed = observable -> letGoIfClosed();
    private double scale;
    /** What the popup shows, null before its style sheets gave it its skin. */
    private Region content;
    private Largest width;
    private Largest height;
    /** The box of a menu's entries below 100 %, null for none. */
    private Region entries;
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
            hold(shown);
        }
        double foundWidth = popup.prefWidth(-1);
        double foundHeight = popup.prefHeight(-1);
        Rectangle2D screen = screen();
        width.limit(screen.getWidth() / scale);
        height.limit(screen.getHeight() / scale);
        showEntries();
        if (popup instanceof Tooltip tooltip) {
            wrap(tooltip);
        }
        if (popup instanceof Tooltip tooltip && tooltip.getOwnerNode() == null) {
            placeTooltip(tooltip);
        } else if (comboBox() != null) {
            placeList();
        } else {
            placeBesideOwner(foundWidth, foundHeight);
        }
    }

    /** Takes hold of what the popup shows until it closes. */
    private void hold(Region shown) {
        content = shown;
        width = new Largest(content.maxWidthProperty(), popup.maxWidthProperty());
        height = new Largest(content.maxHeightProperty(), popup.maxHeightProperty());
        popup.showingProperty().addListener(closed);
        if (comboBox() != null) {
            content.widthProperty().addListener(listChanged);
            content.heightProperty().addListener(listChanged);
            popup.anchorXProperty().addListener(listChanged);
            popup.anchorYProperty().addListener(listChanged);
        }
        if (scale < 1 && popup instanceof ContextMenu && content.getPrefHeight() == Region.USE_COMPUTED_SIZE) {
            for (Node part : content.getChildrenUnmodifiable()) {
                if (part instanceof VBox box) {
                    entries = box;
                }
            }
        }
    }

    private void letGoIfClosed() {
        if (!popup.isShowing()) {
            letGo();
        }
    }

    /**
     * Makes a menu below 100 % as high as its entries, as far as the screen has room. JavaFX ends a menu at as many of
     * its own pixels as the screen is high, which at 50 % is half the screen. Called whenever the popup's size is asked
     * for, since its entries may change while it is open.
     */
    void showEntries() {
        if (entries != null) {
            content.setPrefHeight(Math.min(height.screen,
                    content.snappedTopInset() + entries.prefHeight(-1) + content.snappedBottomInset()));
        }
    }

    /** Lets the popup's content be as large as it was before. */
    void letGo() {
        if (content != null) {
            popup.showingProperty().removeListener(closed);
            width.letGo();
            height.letGo();
            if (entries != null) {
                entries = null;
                content.setPrefHeight(Region.USE_COMPUTED_SIZE);
            }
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

    /** Breaks the text of a tooltip into lines that is wider than the screen, not one the application made narrow. */
    private void wrap(Tooltip tooltip) {
        if (width.isTheScreens() && !tooltip.isWrapText() && !tooltip.wrapTextProperty().isBound()
                && tooltip.prefWidth(-1) > tooltip.getMaxWidth()) {
            tooltip.setWrapText(true);
            wrapped = true;
        }
    }

    /**
     * Keeps a popup beside its owner that JavaFX put there: what faces the owner stays where it is, and where the
     * screen has no room on that side, the popup goes to the other one. A popup that ends at its owner by the size it
     * shows at was put there by the application, which knew that size, and stays.
     *
     * @param foundWidth  the width JavaFX placed the popup by
     * @param foundHeight the height JavaFX placed it by
     */
    private void placeBesideOwner(double foundWidth, double foundHeight) {
        Node owner = popup.getOwnerNode();
        Bounds beside = owner == null ? null : owner.localToScreen(owner.getLayoutBounds());
        if (beside == null || popup.getAnchorLocation() != PopupWindow.AnchorLocation.CONTENT_TOP_LEFT) {
            return;
        }
        Rectangle2D screen = screen();
        double shownWidth = Math.min(popup.prefWidth(-1) * scale, screen.getWidth());
        double shownHeight = Math.min(popup.prefHeight(-1) * scale, screen.getHeight());
        Side across = new Side(beside.getMinX(), beside.getMaxX(), screen.getMinX(), screen.getMaxX());
        Side down = new Side(beside.getMinY(), beside.getMaxY(), screen.getMinY(), screen.getMaxY());
        if (across.endsAtOwner(popup.getAnchorX(), shownWidth) || down.endsAtOwner(popup.getAnchorY(), shownHeight)) {
            return;
        }
        // One left or right of its owner starts with it on the way down, any other lies above or below it.
        boolean leftOrRight = across.isBeside(popup.getAnchorX(), foundWidth);
        boolean aboveOrBelow = down.isBeside(popup.getAnchorY(), foundHeight);
        if (!across.isAlignedWithOwner(popup.getAnchorX(), foundWidth, shownWidth, aboveOrBelow)) {
            popup.setAnchorX(across.place(popup.getAnchorX(), foundWidth, shownWidth, true));
        }
        double selectedEnd = owner instanceof ChoiceBox<?> box ? endOfSelected(box) : 0;
        if (selectedEnd > 0) {
            popup.setAnchorY(beside.getMaxY() - selectedEnd * scale);
        } else if (!down.isAlignedWithOwner(popup.getAnchorY(), foundHeight, shownHeight, leftOrRight)) {
            popup.setAnchorY(down.place(popup.getAnchorY(), foundHeight, shownHeight, leftOrRight));
        }
    }

    /**
     * Where the selected entry of a choice box ends in its menu, in the menu's own pixels: JavaFX opens the menu with
     * that at the box's lower edge, except for the first time, when it does not know the place yet.
     *
     * @return the place, 0 for the first time and without a selected entry
     */
    private double endOfSelected(ChoiceBox<?> box) {
        int selected = box.getSelectionModel() == null ? -1 : box.getSelectionModel().getSelectedIndex();
        if (selected < 0 || content.getHeight() == 0 || !(popup instanceof ContextMenu menu)
                || selected >= menu.getItems().size()) {
            return 0;
        }
        Node entry = menu.getItems().get(selected).getStyleableNode();
        return entry == null ? 0
                : content.snappedTopInset() + entry.getLayoutY() + entry.getLayoutBounds().getHeight();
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
                .place(beside.getMaxY(), shownHeight, shownHeight, false);
        popup.setAnchorX(Math.max(screen.getMinX(), Math.min(x, screen.getMaxX() - shownWidth)));
        popup.setAnchorY(Math.max(screen.getMinY(), Math.min(y, screen.getMaxY() - shownHeight)));
    }

    /**
     * Keeps a control's tooltip that opens under the pointer away from it by the scale. JavaFX opens it at a fixed
     * distance that leaves room for the shadow at 1.0 alone: at a larger scale the shadow would lie under the pointer,
     * which would leave the control by that, and the tooltip would close as it opens. Such a tooltip has no owner node.
     * Neither has one the application shows over a window at a place of its own, which moves by as much: nothing tells
     * the two apart. One it shows over a node stands at its place.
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

    /** The usable area of the screen the popup opens on, of its window's where no screen has its place. */
    private Rectangle2D screen() {
        List<Screen> screens = Screen.getScreensForRectangle(popup.getAnchorX(), popup.getAnchorY(), 1, 1);
        return screens.isEmpty() ? Screens.areaOf(popup.getOwnerWindow()) : screens.getFirst().getVisualBounds();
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
         * Whether a popup ends where the owner starts by the size it really has. JavaFX puts none there, which goes by
         * another size.
         */
        private boolean endsAtOwner(double found, double shown) {
            return Math.abs(found + shown - ownerStart) <= TOUCHING;
        }

        /**
         * Whether a popup ends with its owner, or lies in the middle of it, by the size it really has: the application
         * put it there. One that touches the owner by the size JavaFX found, and would cover it by its real size, was
         * put there by JavaFX, and its sizes only happen to fit.
         *
         * @param found           where it would start by JavaFX
         * @param size            the size JavaFX found that by
         * @param shown           the size it really has
         * @param besideOtherwise whether it lies beside the owner along the other axis, and so covers none of it
         */
        private boolean isAlignedWithOwner(double found, double size, double shown, boolean besideOtherwise) {
            if (!besideOtherwise && Math.abs(found + size - ownerStart) <= TOUCHING) {
                return false;
            }
            return Math.abs(found + shown - ownerEnd) <= TOUCHING
                    || Math.abs(found + shown / 2 - (ownerStart + ownerEnd) / 2) <= TOUCHING;
        }

        /** Whether a popup lies before or after the owner. */
        private boolean isBeside(double found, double size) {
            return found - ownerEnd >= -TOUCHING || ownerStart - found - size >= -TOUCHING;
        }

        /**
         * Where a popup starts.
         *
         * @param found           where it would start by JavaFX
         * @param size            the size JavaFX found that by
         * @param shown           the size it really has
         * @param startsWithOwner whether it is to start with the owner, not to lie before or after it
         * @return its start
         */
        private double place(double found, double size, double shown, boolean startsWithOwner) {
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
            if (found >= ownerStart || Math.abs(found + size - screenEnd) > TOUCHING) {
                return found;
            }
            // JavaFX found no room and moved it to end with the screen.
            if (!startsWithOwner && ownerEnd + shown <= screenEnd) {
                return ownerEnd;
            }
            if (!startsWithOwner && ownerStart - shown >= screenStart) {
                return ownerStart - shown;
            }
            return Math.min(ownerStart, screenEnd - shown);
        }
    }

    /**
     * The largest size of a popup's content along one axis: the screen's, or what the application or its style sheets
     * gave it where that is less, also when they give it while the popup is open. One the application bound stays.
     */
    private static final class Largest {

        private final DoubleProperty size;
        private final InvalidationListener changed = observable -> sizeChanged();
        private double screen;
        /** The size without a limit, below 0 when the content computes it, and the limit it has now. */
        private double own;
        private double limited = Double.NaN;

        /** A skin that follows the popup's largest size, as a tooltip's does, gets it there. */
        private Largest(DoubleProperty ofContent, DoubleProperty ofPopup) {
            this.size = ofContent.isBound() ? ofPopup : ofContent;
            this.own = size.get();
            size.addListener(changed);
        }

        private void limit(double screen) {
            this.screen = screen;
            limited = own < 0 ? screen : Math.min(own, screen);
            if (!size.isBound()) {
                size.set(limited);
            }
        }

        /** A style sheet is applied once more as the popup shows, and its size would win over the limit. */
        private void sizeChanged() {
            if (size.get() != limited) {
                own = size.get();
                limit(screen);
            }
        }

        private boolean isTheScreens() {
            return !size.isBound() && limited == screen;
        }

        private void letGo() {
            size.removeListener(changed);
            if (!size.isBound() && size.get() == limited) {
                size.set(own);
            }
        }
    }
}
