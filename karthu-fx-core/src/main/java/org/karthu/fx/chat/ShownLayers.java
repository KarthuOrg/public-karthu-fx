package org.karthu.fx.chat;

import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

/**
 * Layers of the chat view on top of each other, of which one shows at a time: the open room or the text that asks for
 * one, with the frame of dragged files over them for a moment, which needs no room of its own; or the pages of the tabs
 * <i>Chat</i> and <i>Files</i>. The stack lays out every layer as a stack pane does, a hidden one too, so that a layer
 * that shows again has its size and its place as they were, the conversation where the reader left it. Its least size
 * is that of the layers that show, as a stack pane counts them: a hidden layer does not make the view need more room
 * than what the reader sees.
 */
final class ShownLayers extends StackPane {

    /**
     * Stacks layers, the first at the bottom. A layer that shows or hides lays the stack out again, since a stack pane
     * keeps its least size until its layout is asked for and a layer's visibility does not ask for it.
     *
     * @param layers the layers, each shown or hidden by its own visibility
     */
    ShownLayers(Node... layers) {
        super(layers);
        for (Node layer : layers) {
            layer.visibleProperty().addListener((observable, wasShown, shown) -> requestLayout());
        }
    }

    @Override
    protected double computeMinWidth(double height) {
        double inner = height < 0 ? -1 : Math.max(0, height - snappedTopInset() - snappedBottomInset());
        double least = 0;
        for (Node layer : getManagedChildren()) {
            if (layer.isVisible()) {
                least = Math.max(least, layer.minWidth(layer.getContentBias() == Orientation.VERTICAL ? inner : -1));
            }
        }
        return snappedLeftInset() + least + snappedRightInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        double inner = width < 0 ? -1 : Math.max(0, width - snappedLeftInset() - snappedRightInset());
        double least = 0;
        for (Node layer : getManagedChildren()) {
            if (layer.isVisible()) {
                least = Math.max(least, layer.minHeight(layer.getContentBias() == Orientation.HORIZONTAL ? inner : -1));
            }
        }
        return snappedTopInset() + least + snappedBottomInset();
    }
}
