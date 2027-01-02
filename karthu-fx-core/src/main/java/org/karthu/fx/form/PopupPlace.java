package org.karthu.fx.form;

import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.PopupControl;
import javafx.stage.Screen;

import java.util.List;

/**
 * Where the popup of a field goes, for the help of a row as for the popup of an input: under the field; above it where
 * the screen has no room below; and where neither side has enough, on the side with more. Never over the field, even if
 * the popup then reaches beyond the screen: whoever fills in a field wants to see it. JavaFX's own way of keeping a
 * popup on the screen ({@code autoFix}) pushes it over the field, so a popup placed here has that turned off.
 *
 * <p>The popup starts where its owner says, as far as the screen's width allows, and where it is wider than the screen,
 * its beginning shows.
 *
 * @param gap   the room between the field and the popup
 * @param inset how far the popup begins left of its start, such as its border and padding, for its text to begin there
 */
record PopupPlace(double gap, double inset) {

    /** How high a popup is at least, also at a field that leaves no room on its screen. */
    private static final double LEAST = 40;

    /**
     * Moves a showing popup to its place, on the screen the field is on.
     *
     * @param popup the popup, whose size is known, as it is once it shows
     * @param field the field on the screen
     * @param start where the popup's content starts on the screen, from left
     */
    void move(PopupControl popup, Bounds field, double start) {
        Point2D place = of(field, start, new BoundingBox(0, 0, popup.getWidth(), popup.getHeight()), screenOf(field));
        popup.setAnchorX(place.getX());
        popup.setAnchorY(place.getY());
    }

    /** Returns the part a window may cover of the screen a field is on. */
    private static Rectangle2D screenOf(Bounds field) {
        List<Screen> screens = Screen.getScreensForRectangle(field.getMinX(), field.getMinY(), field.getWidth(),
                field.getHeight());
        return (screens.isEmpty() ? Screen.getPrimary() : screens.getFirst()).getVisualBounds();
    }

    /**
     * Returns how high a popup may be that can do with less than it asks for. With that height it goes to the side of
     * the field with more room, and ends with the screen.
     *
     * @param field the field on the screen
     * @return the height, in whole pixels, never less than a line
     */
    double room(Bounds field) {
        return room(field, screenOf(field));
    }

    /** As {@link #room(Bounds)}, on a screen of which a window may cover this part. */
    double room(Bounds field, Rectangle2D screen) {
        double more = Math.max(screen.getMaxY() - field.getMaxY(), field.getMinY() - screen.getMinY());
        return Math.max(LEAST, Math.floor(more - gap));
    }

    /**
     * Decides the place.
     *
     * @param field  the field on the screen
     * @param start  where the popup's content starts on the screen, from left
     * @param popup  the popup's size
     * @param screen the part of the screen a window may cover
     * @return the popup's top left corner on the screen
     */
    Point2D of(Bounds field, double start, Bounds popup, Rectangle2D screen) {
        double below = field.getMaxY() + gap;
        double above = field.getMinY() - gap - popup.getHeight();
        boolean fitsBelow = below + popup.getHeight() <= screen.getMaxY();
        boolean fitsAbove = above >= screen.getMinY();
        boolean moreRoomBelow = screen.getMaxY() - field.getMaxY() >= field.getMinY() - screen.getMinY();
        double y = fitsBelow || (!fitsAbove && moreRoomBelow) ? below : above;
        double x = Math.max(screen.getMinX(), Math.min(start - inset, screen.getMaxX() - popup.getWidth()));
        return new Point2D(x, y);
    }
}
