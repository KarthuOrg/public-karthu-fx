package org.karthu.fx.form;

import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Where a popup goes at its field, the help of a row as the calendar and the suggestions of an input, decided without a
 * screen and without a window.
 */
class PopupPlaceTest {

    private static final Rectangle2D SCREEN = new Rectangle2D(0, 0, 1920, 1000);

    @Test
    @DisplayName("the help goes under the field and its messages, its text under the icon")
    void helpGoesUnderTheField() {
        Bounds field = new BoundingBox(100, 200, 300, 60);

        assertEquals(new Point2D(132, 262), FieldHelp.PLACE.of(field, 140, size(320, 80), SCREEN));
    }

    @Test
    @DisplayName("an input's own popup goes right under the input, from its left edge")
    void popupGoesUnderTheInput() {
        Bounds field = new BoundingBox(100, 200, 300, 28);

        assertEquals(new Point2D(100, 228), FieldPopup.PLACE.of(field, 100, size(260, 240), SCREEN));
    }

    @Test
    @DisplayName("above the whole field where the screen ends, never over it")
    void goesAboveWhereTheScreenEnds() {
        Bounds field = new BoundingBox(100, 900, 300, 60);

        assertEquals(new Point2D(132, 818), FieldHelp.PLACE.of(field, 140, size(320, 80), SCREEN));
        assertEquals(new Point2D(100, 820), FieldPopup.PLACE.of(field, 100, size(320, 80), SCREEN));
        // To the last pixel that fits.
        assertEquals(962, FieldHelp.PLACE.of(field, 140, size(320, 38), SCREEN).getY());
        assertEquals(859, FieldHelp.PLACE.of(field, 140, size(320, 39), SCREEN).getY());
        assertEquals(960, FieldPopup.PLACE.of(field, 100, size(320, 40), SCREEN).getY());
        assertEquals(859, FieldPopup.PLACE.of(field, 100, size(320, 41), SCREEN).getY());
    }

    @Test
    @DisplayName("one that cannot be lower and fits on neither side ends with the screen on the side with more room, and"
            + " covers no more of the field than it has to")
    void staysOnTheScreenWhereNeitherSideHasRoom() {
        Bounds high = new BoundingBox(100, 300, 300, 60);
        assertEquals(1000 - 700, FieldPopup.PLACE.of(high, 100, size(320, 700), SCREEN).getY());

        Bounds low = new BoundingBox(100, 600, 300, 60);
        assertEquals(0, FieldPopup.PLACE.of(low, 100, size(320, 700), SCREEN).getY());

        // Higher than the screen: its beginning shows.
        assertEquals(0, FieldPopup.PLACE.of(high, 100, size(320, 1200), SCREEN).getY());
    }

    @Test
    @DisplayName("at a scale the gap and the inset grow with the field, and the room is in the popup's own pixels")
    void atAScale() {
        Bounds field = new BoundingBox(200, 400, 600, 120);
        PopupPlace twice = FieldHelp.PLACE.at(2);

        assertEquals(new Point2D(280 - 16, 520 + 4), twice.of(field, 280, size(640, 160), SCREEN));
        assertEquals((1000 - 520) / 2 - 2, twice.room(field, SCREEN));
        // A popup of that height shows twice as high, and ends with the screen.
        assertEquals(524, twice.of(field, 280, size(640, 476), SCREEN).getY());
        assertEquals(40, twice.room(new BoundingBox(200, 20, 600, 960), SCREEN), "a line, as at 100 %");
        assertEquals((1000 - 520) * 2 - 2, FieldHelp.PLACE.at(0.5).room(field, SCREEN));
    }

    @Test
    @DisplayName("the room for a popup is that of the side with more of it, where it then goes")
    void room() {
        Bounds high = new BoundingBox(100, 300, 300, 60);
        assertEquals(1000 - 360 - 2, FieldHelp.PLACE.room(high, SCREEN));
        assertEquals(362, FieldHelp.PLACE.of(high, 140, size(320, 638), SCREEN).getY());

        Bounds low = new BoundingBox(100, 600, 300, 60);
        assertEquals(600 - 2, FieldHelp.PLACE.room(low, SCREEN));
        assertEquals(0, FieldHelp.PLACE.of(low, 140, size(320, 598), SCREEN).getY());

        // A bar of the system at the top of the screen, and a part of a pixel on a screen that is enlarged.
        assertEquals(600 - 2 - 31, FieldHelp.PLACE.room(low, new Rectangle2D(0, 30.4, 1920, 969.6)));
        // A field as high as the screen leaves none. A line shows all the same.
        assertEquals(40, FieldHelp.PLACE.room(new BoundingBox(100, 10, 300, 980), SCREEN));
    }

    @Test
    @DisplayName("kept within the width of the screen the field is on")
    void staysWithinTheWidth() {
        Bounds help = size(320, 80);

        Bounds right = new BoundingBox(1800, 200, 110, 60);
        assertEquals(1920 - 320, FieldHelp.PLACE.of(right, 1850, help, SCREEN).getX());
        assertEquals(1920 - 320, FieldPopup.PLACE.of(right, 1800, help, SCREEN).getX());
        Bounds left = new BoundingBox(0, 200, 110, 60);
        assertEquals(0, FieldHelp.PLACE.of(left, 3, help, SCREEN).getX());
        // A screen left of the first one, its coordinates below zero.
        Rectangle2D second = new Rectangle2D(-1920, 0, 1920, 1000);
        assertEquals(-320, FieldHelp.PLACE.of(new BoundingBox(-100, 200, 90, 60), -60, help, second).getX());
        // Wider than the screen: its beginning shows.
        assertEquals(0, FieldHelp.PLACE.of(left, 3, size(2000, 80), SCREEN).getX());
    }

    private static Bounds size(double width, double height) {
        return new BoundingBox(0, 0, width, height);
    }
}
