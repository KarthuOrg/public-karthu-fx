package org.karthu.fx.theme.scale;

import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;

/**
 * Opens a menu beside a node. JavaFX places it by its size, but styles a menu to measure it only once: entries set
 * after that have no size yet when it opens again, and it would open over the node instead of above it.
 */
public final class Menus {

    private Menus() {
    }

    /**
     * Shows a menu at a side of a node, touching it, also when its entries were set just before.
     *
     * @param menu   the menu, filled
     * @param anchor the node, in a shown window
     * @param side   the side of the node the menu opens at
     */
    public static void showBeside(ContextMenu menu, Node anchor, Side side) {
        menu.getScene().getRoot().applyCss();
        menu.show(anchor, side, 0, 0);
    }
}
