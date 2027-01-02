package org.karthu.fx.theme.scale;

import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

import java.util.List;

/**
 * The region between a scene and the root its application gave it, while the interface's scale is not 1.0: it lays
 * that root out at its own size divided by the scale and scales it from the top left corner, so the root fills the
 * scene at every scale and its texts wrap to the width there is. Its sizes are the root's times the scale, rounded up
 * to whole pixels, so a stage sized to its scene and a least size taken from the scene's root are right.
 *
 * <p>Every event of the scene passes this region on its way to the content, so a filter on it hears what happens in a
 * scaled scene, and nothing at 1.0, where there is no region. {@link SkinDrags} corrects the drags of JavaFX's own
 * skins here.
 *
 * <p><b>A part between the region and the content carries the scale</b>, not the content: what an application does to
 * its root, a translation or a rotation, stays in the root's own pixels and scales with it, as without a scale.
 *
 * <p><b>The content stays the root to its stylesheets.</b> JavaFX gives a scene's root the style class {@code root}.
 * The region hands it on to the content and takes no style itself, so a rule on {@code .root}, such as a padding or a
 * background, holds once and where it held without a scale. JavaFX styles a popup that belongs to a window, not to a
 * node, as a child of the scene's root. So that it finds the theme's colours there, the region passes the content for
 * its own parent in the order of styles, and has the content's stylesheets. The content has no parent in that order.
 *
 * <p><b>Replaced roots.</b> JavaFX refuses a node that has a parent as a scene's root, so the region lets go of its
 * content once it is no scene's root any more, and the application may set its own root again. It remembers the
 * content: an application that noted {@code scene.getRoot()} before it replaced the root, as for a lock screen, noted
 * this region, and gets the content back with it. An application that puts this region into another pane, as one that
 * lays something over its whole window, gets the content there, unscaled, since the scale is its new root's.
 */
final class ScaledRoot extends Region {

    private final Parent content;
    private final Holder holder = new Holder();
    private final Scale transform = new Scale(1, 1, 0, 0);
    /** The style classes JavaFX gave this region as a root, which the content carries while the region holds it. */
    private List<String> handedOn = List.of();
    private double scale;

    /**
     * Creates the region, holding nothing yet: the content is the scene's root until the region takes its place.
     *
     * @param content the root of the application
     * @param scale   the factor
     */
    ScaledRoot(Parent content, double scale) {
        this.content = content;
        holder.getTransforms().add(transform);
        holder.getChildren().addListener(this::childrenChanged);
        getChildren().add(holder);
        SkinDrags.correctIn(this, this::scale);
        setScale(scale);
        parentProperty().addListener(observable -> {
            if (getParent() != null) {
                setScale(1.0);
                hold();
            }
        });
    }

    /**
     * The root the application gave the scene.
     *
     * @return the content, also while the region let go of it
     */
    Parent content() {
        return content;
    }

    /**
     * The scale the region shows its content at.
     *
     * @return the factor, 1.0 for 100 %
     */
    double scale() {
        return scale;
    }

    /**
     * Sets the scale; the next layout gives the content its size for it.
     *
     * @param scale the factor
     */
    void setScale(double scale) {
        if (this.scale != scale) {
            this.scale = scale;
            transform.setX(scale);
            transform.setY(scale);
            requestLayout();
        }
    }

    /**
     * Takes the content in and hands the style classes of a root on to it. A content the application has put somewhere
     * else by now stays there.
     */
    void hold() {
        boolean root = content.getScene() != null && content.getScene().getRoot() == content;
        if (content.getParent() == null && !root) {
            holder.getChildren().add(content);
        }
        if (isHeld() && !getStyleClass().isEmpty()) {
            handedOn = List.copyOf(getStyleClass());
            getStyleClass().clear();
            content.getStyleClass().addAll(0, handedOn);
        }
    }

    /**
     * Lets go of the content, which is as it was before the region held it.
     */
    void letGo() {
        holder.getChildren().clear();
    }

    private boolean isHeld() {
        return content.getParent() == holder;
    }

    @Override
    public Styleable getStyleableParent() {
        return getParent() == null && isHeld() ? content : getParent();
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return List.of();
    }

    @Override
    public Orientation getContentBias() {
        return content.getContentBias();
    }

    @Override
    protected double computeMinWidth(double height) {
        return snapSizeX(content.minWidth(unscaled(height)) * scale);
    }

    @Override
    protected double computePrefWidth(double height) {
        return snapSizeX(content.prefWidth(unscaled(height)) * scale);
    }

    @Override
    protected double computeMaxWidth(double height) {
        return content.maxWidth(unscaled(height)) * scale;
    }

    @Override
    protected double computeMinHeight(double width) {
        return snapSizeY(content.minHeight(unscaled(width)) * scale);
    }

    @Override
    protected double computePrefHeight(double width) {
        return snapSizeY(content.prefHeight(unscaled(width)) * scale);
    }

    @Override
    protected double computeMaxHeight(double width) {
        return content.maxHeight(unscaled(width)) * scale;
    }

    @Override
    protected void layoutChildren() {
        holder.resize(getWidth() / scale, getHeight() / scale);
    }

    /** A size of this region in the content's own pixels; -1, no size given, stays -1. */
    private double unscaled(double size) {
        return size < 0 ? size : size / scale;
    }

    /**
     * Leaves no trace on the content after the region held it, also when the application put it somewhere else, which
     * takes it away from here.
     */
    private void childrenChanged(ListChangeListener.Change<? extends Node> change) {
        while (change.next()) {
            if (change.getRemoved().contains(content)) {
                Bindings.unbindContent(getStylesheets(), content.getStylesheets());
                content.getStyleClass().removeAll(handedOn);
                handedOn = List.of();
            }
            if (change.getAddedSubList().contains(content)) {
                Bindings.bindContent(getStylesheets(), content.getStylesheets());
                holder.sizeContent();
            }
        }
    }

    /** The part that carries the scale and holds the content. */
    private final class Holder extends Pane {

        @Override
        public Styleable getStyleableParent() {
            return ScaledRoot.this.getParent();
        }

        @Override
        public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
            return List.of();
        }

        @Override
        public void resize(double width, double height) {
            boolean other = width != getWidth() || height != getHeight();
            super.resize(width, height);
            if (other && isHeld()) {
                sizeContent();
            }
        }

        /**
         * Sizes the content, and does not place it, as a scene does with its root: when the scene's size changes, to
         * what is left of it at the root's place.
         */
        private void sizeContent() {
            content.resize(getWidth() - content.getLayoutX() - content.getTranslateX(),
                    getHeight() - content.getLayoutY() - content.getTranslateY());
        }

        @Override
        protected void layoutChildren() {
            // The content has its size from this part's own.
        }
    }
}
