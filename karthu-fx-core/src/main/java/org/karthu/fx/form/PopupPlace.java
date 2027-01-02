package org.karthu.fx.form;

import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.PopupControl;
import javafx.scene.layout.Region;
import javafx.stage.PopupWindow;
import javafx.stage.Screen;
import org.karthu.fx.theme.scale.SceneScale;

import java.util.List;

/**
 * Where the popup of a field goes, for the help of a row as for the popup of an input: under the field; above it where
 * the screen has no room below. Never over the field, since whoever fills in a field wants to see it: a popup that can
 * do with less height than it asks for gets the {@linkplain #room(Bounds) room} of the side with more, and scrolls.
 * JavaFX's own way of keeping a popup on the screen ({@code autoFix}) pushes it over the field at once, so a popup
 * placed here has that turned off. Only one that cannot be lower and fits on neither side, as a calendar in a large
 * interface, covers the field as far as it has to, to stay on the screen: a day that cannot be reached is worse than a
 * field that is covered.
 *
 * <p>The popup starts where its owner says, as far as the screen's width allows, and where it is wider than the screen,
 * its beginning shows.
 *
 * <p>The field, the start and the popup's size are those on the screen, at the scale of the interface they show at. The
 * gap, the inset and the room are lengths of the popup's own, at 100 %. The popup's scale is the field's, except over a
 * window that cannot take the interface's, such as a dialog of JavaFX.
 *
 * @param gap   the room between the field and the popup
 * @param inset how far the popup begins left of its start, such as its border and padding, for its text to begin there
 * @param scale the scale the popup shows at, 1.0 for 100 %
 */
record PopupPlace(double gap, double inset, double scale) {

    /** How high a popup is at least, also at a field that leaves no room on its screen. */
    private static final double LEAST = 40;

    /**
     * Creates the place at 100 %.
     *
     * @param gap   the room between the field and the popup
     * @param inset how far the popup begins left of its start
     */
    PopupPlace(double gap, double inset) {
        this(gap, inset, SceneScale.NORMAL);
    }

    /**
     * Returns this place for the popup of a field, before it opens: at the scale the field shows at.
     *
     * @param field the field, or a node of it
     * @return the place, the gap and the inset scaled with the field
     */
    PopupPlace at(Node field) {
        return at(SceneScale.of(field));
    }

    /**
     * Returns this place for a popup that shows, at the scale it does.
     *
     * @param popup the popup
     * @return the place, the gap and the inset scaled with the popup
     */
    PopupPlace at(PopupWindow popup) {
        return at(SceneScale.of(popup.getScene()));
    }

    /** As {@link #at(Node)}, for a scale. */
    PopupPlace at(double scale) {
        return new PopupPlace(gap, inset, scale);
    }

    /**
     * Moves a showing popup to its place, on the screen the field is on.
     *
     * @param popup the popup, whose size is known, as it is once it shows
     * @param field the field on the screen
     * @param start where the popup's content starts on the screen, from left
     */
    void move(PopupControl popup, Bounds field, double start) {
        Point2D place = of(field, start, sizeOf(popup), screenOf(field));
        popup.setAnchorX(place.getX());
        popup.setAnchorY(place.getY());
    }

    /**
     * Returns the size a popup's content shows at. The window may be a pixel higher, as JavaFX measures the rows of a
     * list before they have a style, and that pixel would stand between the field and a popup above it.
     */
    private Bounds sizeOf(PopupControl popup) {
        return popup.getSkin().getNode() instanceof Region content && content.getHeight() > 0
                ? new BoundingBox(0, 0, content.getWidth() * scale, content.getHeight() * scale)
                : new BoundingBox(0, 0, popup.getWidth(), popup.getHeight());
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
     * @return the height at 100 %, in whole pixels, never less than a line
     */
    double room(Bounds field) {
        return room(field, screenOf(field));
    }

    /** As {@link #room(Bounds)}, on a screen of which a window may cover this part. */
    double room(Bounds field, Rectangle2D screen) {
        double more = Math.max(screen.getMaxY() - field.getMaxY(), field.getMinY() - screen.getMinY());
        return Math.max(LEAST, Math.floor(more / scale - gap));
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
        double below = field.getMaxY() + gap * scale;
        double above = field.getMinY() - gap * scale - popup.getHeight();
        boolean fitsBelow = below + popup.getHeight() <= screen.getMaxY();
        boolean fitsAbove = above >= screen.getMinY();
        boolean moreRoomBelow = screen.getMaxY() - field.getMaxY() >= field.getMinY() - screen.getMinY();
        double y = fitsBelow || (!fitsAbove && moreRoomBelow) ? below : above;
        return new Point2D(onScreen(start - inset * scale, popup.getWidth(), screen.getMinX(), screen.getMaxX()),
                onScreen(y, popup.getHeight(), screen.getMinY(), screen.getMaxY()));
    }

    /** A popup's place along one axis, moved onto the screen. Of one larger than the screen the beginning shows. */
    private static double onScreen(double place, double size, double from, double to) {
        return Math.max(from, Math.min(place, to - size));
    }
}
