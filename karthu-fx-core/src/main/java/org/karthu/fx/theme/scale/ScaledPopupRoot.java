package org.karthu.fx.theme.scale;

import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.control.PopupControl;
import javafx.scene.layout.Pane;
import javafx.scene.transform.Scale;
import javafx.stage.PopupWindow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The root of a popup's scene while the popup shows at a scale other than 1.0, in the place of the pane JavaFX gives
 * every popup. It holds that pane's children and scales each of them from its own top left corner, their places with
 * them, and its size is theirs scaled, so that JavaFX gives the popup's window that size and places it by it.
 *
 * <p><b>A pane that holds the children itself.</b> JavaFX and an application reach a popup's content through its root
 * when that is a pane ({@link javafx.stage.Popup#getContent()}), also while the popup is open: what they add is
 * scaled, and what they remove is as it was before.
 */
final class ScaledPopupRoot extends Pane {

    private final Pane original;
    /** The scale of each child. */
    private final Map<Node, Scale> transforms = new HashMap<>();
    /** How the popup fits its screen, null for a popup that is no control. */
    private final PopupFit fit;
    private double scale;

    /**
     * Creates the root, empty yet.
     *
     * @param popup    the popup
     * @param original the pane JavaFX gave it
     * @param scale    the scale
     */
    ScaledPopupRoot(PopupWindow popup, Pane original, double scale) {
        this.original = original;
        this.fit = popup instanceof PopupControl control ? new PopupFit(control) : null;
        this.scale = scale;
        // JavaFX gives a popup's pane an empty background, so that the theme's colour of a root fills none.
        setBackground(original.getBackground());
        getChildren().addListener(this::childrenChanged);
        SkinDrags.correctIn(this, this::scale);
    }

    /**
     * The pane JavaFX gave the popup.
     *
     * @return the pane, without children while this root holds them
     */
    Pane original() {
        return original;
    }

    /**
     * The scale the popup shows at.
     *
     * @return the factor, 1.0 for 100 %
     */
    double scale() {
        return scale;
    }

    /**
     * Sets the scale.
     *
     * @param scale the factor
     */
    void setScale(double scale) {
        this.scale = scale;
        for (Scale transform : transforms.values()) {
            transform.setX(scale);
            transform.setY(scale);
        }
        requestLayout();
    }

    /** Takes the popup's content from its own pane. */
    void hold() {
        move(original, this);
    }

    /** Fits the popup to its screen, once this is the root of its scene. */
    void fitToScreen() {
        if (fit != null) {
            fit.fit(scale);
        }
    }

    /** Gives the popup's content back to its own pane. */
    void letGo() {
        if (fit != null) {
            fit.letGo();
        }
        move(this, original);
    }

    private static void move(Pane from, Pane to) {
        List<Node> content = new ArrayList<>(from.getChildren());
        from.getChildren().clear();
        to.getChildren().addAll(content);
    }

    @Override
    protected double computePrefWidth(double height) {
        return snapSizeX(super.computePrefWidth(height < 0 ? height : height / scale) * scale);
    }

    @Override
    protected double computePrefHeight(double width) {
        return snapSizeY(super.computePrefHeight(width < 0 ? width : width / scale) * scale);
    }

    private void childrenChanged(ListChangeListener.Change<? extends Node> change) {
        while (change.next()) {
            for (Node child : change.getRemoved()) {
                Scale transform = transforms.remove(child);
                transform.pivotXProperty().unbind();
                transform.pivotYProperty().unbind();
                child.getTransforms().remove(transform);
            }
            for (Node child : change.getAddedSubList()) {
                Scale transform = new Scale(scale, scale);
                // A node scales from its own corner. With this pivot its place in the pane scales too.
                transform.pivotXProperty().bind(
                        Bindings.add(child.layoutXProperty(), child.translateXProperty()).negate());
                transform.pivotYProperty().bind(
                        Bindings.add(child.layoutYProperty(), child.translateYProperty()).negate());
                transforms.put(child, transform);
                // The first transform is the outermost: one of the application's own scales with the child.
                child.getTransforms().addFirst(transform);
            }
        }
    }
}
