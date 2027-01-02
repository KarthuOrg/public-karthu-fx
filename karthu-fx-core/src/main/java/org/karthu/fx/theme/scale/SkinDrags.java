package org.karthu.fx.theme.scale;

import javafx.event.Event;
import javafx.event.EventDispatchChain;
import javafx.event.EventDispatcher;
import javafx.event.EventTarget;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.control.SplitPane;
import javafx.scene.control.skin.NestedTableColumnHeader;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.shape.Rectangle;

import java.util.function.DoubleSupplier;

/**
 * Keeps what a user drags in JavaFX's own skins under the pointer or the finger while a scene is scaled. Two of the
 * skins move a part by as many of their own pixels as the pointer moved in the scene's: the divider of a split pane and
 * the edge of a table column. At 2.0 the part would run away from the pointer by twice the distance. So do the scroll
 * panes, the lists and the tables that a finger scrolls on a touch screen.
 *
 * <p>The two parts get a press and a drag whose places in the scene are divided by the scale, and a scroll by a finger
 * ({@link ScrollEvent#isDirect()}) has its distances divided by it. What the mouse does in JavaFX's other skins they
 * convert with {@link Node#sceneToLocal(double, double)} or take from the event's place in their own node, which is
 * right at every scale: they get JavaFX's event. So does a scroll by the wheel, which goes by lines of the content. Two
 * drags of a touch screen go by the scene's pixels and are not corrected, the handles of a text field's selection and
 * the swipe of a pagination.
 *
 * <p><b>Only for the handlers.</b> An event passes the filters of the scene and of every node down to its target as
 * JavaFX sent it. It is exchanged at the end of its way down, so that the handlers of the target are the first to get
 * it. The two parts consume theirs, a column's edge except in the moment a column just moved slides into its place. An
 * event's place in a node, its place on the screen and what it was picked on stay.
 */
final class SkinDrags implements EventDispatcher {

    private final EventDispatcher dispatcher;
    private final DoubleSupplier scale;

    private SkinDrags(EventDispatcher dispatcher, DoubleSupplier scale) {
        this.dispatcher = dispatcher;
        this.scale = scale;
    }

    /**
     * Corrects the drags of JavaFX's skins in everything a region holds.
     *
     * @param region the region that scales it
     * @param scale  the region's scale
     */
    static void correctIn(Node region, DoubleSupplier scale) {
        region.setEventDispatcher(new SkinDrags(region.getEventDispatcher(), scale));
    }

    @Override
    public Event dispatchEvent(Event event, EventDispatchChain tail) {
        EventDispatchChain chain = tail;
        if (event instanceof MouseEvent mouse && isDrag(mouse.getEventType())
                && movesByScenePixels(mouse.getTarget())) {
            chain = tail.append((last, none) -> none.dispatchEvent(unscaled((MouseEvent) last, scale.getAsDouble())));
        } else if (event instanceof ScrollEvent scroll && scroll.isDirect()) {
            chain = tail.append((last, none) -> none.dispatchEvent(unscaled((ScrollEvent) last, scale.getAsDouble())));
        }
        return dispatcher.dispatchEvent(event, chain);
    }

    private static boolean isDrag(EventType<?> type) {
        return type == MouseEvent.MOUSE_PRESSED || type == MouseEvent.MOUSE_DRAGGED;
    }

    /** Whether a node is the divider of a split pane, or the grabber in it, or the edge of a table column. */
    private static boolean movesByScenePixels(EventTarget target) {
        if (target instanceof Rectangle edge && edge.getParent() instanceof NestedTableColumnHeader) {
            return true;
        }
        for (Node node = target instanceof Node pressed ? pressed : null; node != null; node = node.getParent()) {
            if (node.getParent() instanceof SplitPane) {
                return node.getStyleClass().contains("split-pane-divider");
            }
        }
        return false;
    }

    /** The same event with its place in the scene divided by the scale. */
    private static MouseEvent unscaled(MouseEvent event, double scale) {
        return new MouseEvent(event.getSource(), event.getTarget(), event.getEventType(),
                event.getSceneX() / scale, event.getSceneY() / scale, event.getScreenX(), event.getScreenY(),
                event.getButton(), event.getClickCount(),
                event.isShiftDown(), event.isControlDown(), event.isAltDown(), event.isMetaDown(),
                event.isPrimaryButtonDown(), event.isMiddleButtonDown(), event.isSecondaryButtonDown(),
                event.isBackButtonDown(), event.isForwardButtonDown(),
                event.isSynthesized(), event.isPopupTrigger(), event.isStillSincePress(), event.getPickResult());
    }

    /** The same event of a finger with its distances divided by the scale. */
    private static ScrollEvent unscaled(ScrollEvent event, double scale) {
        return new ScrollEvent(event.getEventType(), event.getSceneX(), event.getSceneY(),
                event.getScreenX(), event.getScreenY(),
                event.isShiftDown(), event.isControlDown(), event.isAltDown(), event.isMetaDown(),
                event.isDirect(), event.isInertia(), event.getDeltaX() / scale, event.getDeltaY() / scale,
                event.getTotalDeltaX() / scale, event.getTotalDeltaY() / scale,
                event.getMultiplierX(), event.getMultiplierY(), event.getTextDeltaXUnits(), event.getTextDeltaX(),
                event.getTextDeltaYUnits(), event.getTextDeltaY(), event.getTouchCount(), event.getPickResult())
                .copyFor(event.getSource(), event.getTarget());
    }
}
