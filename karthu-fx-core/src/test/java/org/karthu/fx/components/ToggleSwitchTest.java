package org.karthu.fx.components;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Insets;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The toggle switch through its public interface, in a themed scene that is never shown: the Tab key's focus, Space
 * and the mouse, the disabled switch, what it tells a screen reader, and its focus ring in both colour schemes.
 */
class ToggleSwitchTest {

    /** The accent colour of Nebula Dark, the colour of its focus borders. */
    private static final Color DARK_ACCENT = Color.web("#7b8cff");

    /** The accent colour of Nebula Light. */
    private static final Color LIGHT_ACCENT = Color.web("#2F6FD6");

    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        // The first control has the toolkit set its default stylesheet on its own thread: wait for it.
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    // --- Focus ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the Tab key stops at the switch between the controls before and after it")
    void tabStopsAtTheSwitch() {
        TextField before = new TextField();
        ToggleSwitch toggle = new ToggleSwitch();
        Button after = new Button("Next");
        Scene scene = themed(new VBox(before, toggle, after));

        before.requestFocus();
        press(before, KeyCode.TAB);
        assertSame(toggle, scene.getFocusOwner(), "Tab from the field before");
        press(toggle, KeyCode.TAB);
        assertSame(after, scene.getFocusOwner(), "Tab from the switch");
    }

    @Test
    @DisplayName("focused, the switch shows a ring in the accent colour, in dark and in light, off and on: outside the"
            + " switch, apart from its track, and the switch keeps its size")
    void focusRing() {
        ToggleSwitch toggle = new ToggleSwitch();
        VBox root = new VBox(toggle);
        themed(root);
        assertNoRing(toggle, "without the focus");

        // A scene that is never shown has no focused window: the switch gets the pseudo-class the scene of a shown
        // window sets on its focus owner.
        toggle.pseudoClassStateChanged(FOCUSED, true);
        restyle(root);
        assertRing(toggle, DARK_ACCENT, "dark, off");
        toggle.setSelected(true);
        restyle(root);
        assertRing(toggle, DARK_ACCENT, "dark, on");

        ThemeManager.setAppearance(Appearance.LIGHT);
        restyle(root);
        assertRing(toggle, LIGHT_ACCENT, "light, on");
        toggle.setSelected(false);
        restyle(root);
        assertRing(toggle, LIGHT_ACCENT, "light, off");

        toggle.pseudoClassStateChanged(FOCUSED, false);
        restyle(root);
        assertNoRing(toggle, "the focus gone");
    }

    // --- Keys and mouse ------------------------------------------------------------------------------

    @Test
    @DisplayName("Space toggles the switch that has the focus, on and off again, and goes no further than the switch")
    void spaceToggles() {
        ToggleSwitch toggle = new ToggleSwitch();
        VBox root = new VBox(toggle);
        themed(root);
        List<KeyEvent> reachedParent = new ArrayList<>();
        root.addEventHandler(KeyEvent.ANY, reachedParent::add);

        toggle.requestFocus();
        typeSpace(toggle);
        assertTrue(toggle.isSelected(), "on");
        typeSpace(toggle);
        assertFalse(toggle.isSelected(), "off again");
        assertEquals(List.of(), reachedParent, "Space is the switch's own");
    }

    @Test
    @DisplayName("a click toggles the switch and puts the focus on it, as on a check box, so Space goes on from there")
    void clickTogglesAndFocuses() {
        TextField field = new TextField();
        ToggleSwitch toggle = new ToggleSwitch();
        Scene scene = themed(new VBox(field, toggle));
        field.requestFocus();

        click(toggle);
        assertTrue(toggle.isSelected(), "on");
        assertSame(toggle, scene.getFocusOwner(), "the focus on the switch");
        typeSpace(toggle);
        assertFalse(toggle.isSelected(), "off by Space");
    }

    @Test
    @DisplayName("a disabled switch ignores Space and clicks and is dimmed by half, like a disabled check box; enabled"
            + " again, a click toggles it")
    void disabledIgnoresKeysAndClicks() {
        ToggleSwitch toggle = new ToggleSwitch();
        VBox root = new VBox(toggle);
        themed(root);
        toggle.requestFocus();

        toggle.setDisable(true);
        restyle(root);
        typeSpace(toggle);
        assertFalse(toggle.isSelected(), "disabled, Space leaves it off");
        click(toggle);
        assertFalse(toggle.isSelected(), "disabled, a click leaves it off");
        assertEquals(0.5, toggle.getOpacity(), "dimmed");

        toggle.setDisable(false);
        restyle(root);
        click(toggle);
        assertTrue(toggle.isSelected(), "enabled, a click turns it on");
        assertEquals(1, toggle.getOpacity(), "not dimmed");
    }

    // --- Screen reader -------------------------------------------------------------------------------

    @Test
    @DisplayName("a screen reader hears a toggle button, the text the application gives the switch, and whether it is on")
    void accessibleRoleTextAndState() {
        ToggleSwitch toggle = new ToggleSwitch();
        themed(new VBox(toggle));

        assertEquals(AccessibleRole.TOGGLE_BUTTON, toggle.getAccessibleRole());
        assertEquals(AccessibleRole.TOGGLE_BUTTON, toggle.queryAccessibleAttribute(AccessibleAttribute.ROLE));
        assertEquals(Boolean.FALSE, toggle.queryAccessibleAttribute(AccessibleAttribute.SELECTED), "off");

        toggle.setAccessibleText("Show me online");
        assertEquals("Show me online", toggle.queryAccessibleAttribute(AccessibleAttribute.TEXT));

        toggle.setSelected(true);
        assertEquals(Boolean.TRUE, toggle.queryAccessibleAttribute(AccessibleAttribute.SELECTED), "on");
        typeSpace(toggle);
        assertEquals(Boolean.FALSE, toggle.queryAccessibleAttribute(AccessibleAttribute.SELECTED), "off by Space");
    }

    @Test
    @DisplayName("the screen reader's command to press a toggle button toggles the switch, but not a disabled one")
    void screenReaderToggles() {
        ToggleSwitch toggle = new ToggleSwitch();
        themed(new VBox(toggle));

        toggle.executeAccessibleAction(AccessibleAction.FIRE);
        assertTrue(toggle.isSelected(), "on");
        toggle.executeAccessibleAction(AccessibleAction.FIRE);
        assertFalse(toggle.isSelected(), "off again");

        toggle.setDisable(true);
        toggle.executeAccessibleAction(AccessibleAction.FIRE);
        assertFalse(toggle.isSelected(), "disabled, still off");
    }

    @AfterEach
    void backToDark() {
        ThemeManager.setAppearance(Appearance.DARK);
    }

    // --- Helpers -------------------------------------------------------------------------------------

    /** A scene with the theme, laid out and never shown. */
    private static Scene themed(Parent root) {
        Scene scene = new Scene(root, 300, 200);
        ThemeManager.apply(scene);
        root.applyCss();
        root.layout();
        return scene;
    }

    /** Applies the styles again after a change of state or scheme, and lays the root out. */
    private static void restyle(Parent root) {
        root.applyCss();
        root.layout();
    }

    /**
     * A ring in the colour all round the switch, drawn outside its bounds with a gap to the track (36 x 18), so it
     * shows on a track in the accent colour too, and the switch keeps its size.
     */
    private static void assertRing(ToggleSwitch toggle, Color color, String state) {
        Border border = toggle.getBorder();
        assertNotNull(border, state + ": a ring");
        assertEquals(1, border.getStrokes().size(), state + ": one ring");
        BorderStroke ring = border.getStrokes().get(0);
        for (Paint side : List.of(ring.getTopStroke(), ring.getRightStroke(), ring.getBottomStroke(),
                ring.getLeftStroke())) {
            assertEquals(color, side, state + ": the ring's colour on every side");
        }
        double gap = -(ring.getInsets().getTop() + ring.getWidths().getTop());
        assertTrue(ring.getWidths().getTop() >= 1, state + ": a visible ring");
        assertTrue(gap >= 1, state + ": a gap between ring and track, but was " + gap);
        assertEquals(Insets.EMPTY, toggle.getInsets(), state + ": the ring takes no room inside the switch");
        assertEquals(36, toggle.getWidth(), state + ": the switch's width");
        assertEquals(18, toggle.getHeight(), state + ": the switch's height");
    }

    /** No ring: no border, or only strokes without width or colour. */
    private static void assertNoRing(ToggleSwitch toggle, String state) {
        Border border = toggle.getBorder();
        if (border == null) {
            return;
        }
        for (BorderStroke stroke : border.getStrokes()) {
            boolean transparent = Color.TRANSPARENT.equals(stroke.getTopStroke());
            boolean noWidth = stroke.getWidths().getTop() == 0;
            assertTrue(transparent || noWidth, state + ": no ring");
        }
    }

    /** Presses, releases and clicks the primary mouse button on the node's middle. */
    private static void click(Node target) {
        double x = target.getLayoutBounds().getWidth() / 2;
        double y = target.getLayoutBounds().getHeight() / 2;
        fireMouse(target, MouseEvent.MOUSE_PRESSED, x, y);
        fireMouse(target, MouseEvent.MOUSE_RELEASED, x, y);
        fireMouse(target, MouseEvent.MOUSE_CLICKED, x, y);
    }

    private static void fireMouse(Node target, EventType<MouseEvent> type, double x, double y) {
        boolean down = type == MouseEvent.MOUSE_PRESSED;
        Event.fireEvent(target, new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false, false,
                down, false, false, false, false, true, null));
    }

    /** Presses and releases Space on the node, as the scene hands them to the focus owner. */
    private static void typeSpace(Node target) {
        press(target, KeyCode.SPACE);
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.SPACE, false, false, false, false));
    }

    /** Presses the key on the node, as the scene hands it to the focus owner. */
    private static void press(Node target, KeyCode key) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }
}
