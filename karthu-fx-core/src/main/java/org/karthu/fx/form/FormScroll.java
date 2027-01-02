package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Supplier;

/**
 * The view on the sections of a tab, which scroll while the strip and the footer stay. It decides what stands at its
 * top edge: the field the reader scrolled to stays there while the form gets another width or something above it grows,
 * and a field the reader goes to comes into view with its label and its messages.
 */
final class FormScroll extends ScrollPane {

    /** What is left free above or below a field that came into view. */
    private static final double AROUND = 12;

    private final Column content = new Column();
    private final Supplier<List<? extends Node>> landmarks;

    /**
     * What the reader scrolled to.
     *
     * @param node  the first field that stands below the top edge, or reaches over it
     * @param below how far its top lies below the edge, negative when it lies above
     */
    private record Place(Node node, double below) {
    }

    /** What the reader scrolled to, null while they are at the very top. */
    private Place place;
    private boolean layingOut;

    /**
     * Creates the view, without a section.
     *
     * @param landmarks gives the nodes by which a place is found again, from top to bottom
     */
    FormScroll(Supplier<List<? extends Node>> landmarks) {
        this.landmarks = landmarks;
        getStyleClass().add("form-scroll");
        setContent(content);
        // The sections are wider than the viewport by the scroll bar. That is no way to go.
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setHmax(0);
        // A scroll pane takes the focus by every press that reaches it, and the reader's next keys would go nowhere.
        // Its own handler comes after this one and leaves a press alone that ended here.
        addEventHandler(MouseEvent.MOUSE_PRESSED, MouseEvent::consume);
        widthProperty().addListener(observable -> content.requestLayout());
        vvalueProperty().addListener(observable -> {
            // A layout moves the content too, but not the reader.
            if (!layingOut) {
                place = currentPlace();
            }
        });
    }

    /** Adds a section below the others. */
    void add(Node section) {
        content.getChildren().add(section);
    }

    /** Scrolls to the top. */
    void toTop() {
        place = null;
        setVvalue(0);
    }

    /** Scrolls no further than needed to show a node whole, or its beginning if it is higher than the view. */
    void show(Node node) {
        Bounds bounds = inContent(node);
        double top = top();
        double height = getViewportBounds().getHeight();
        double wanted = top;
        if (bounds.getMaxY() > top + height) {
            wanted = bounds.getMaxY() + AROUND - height;
        }
        if (bounds.getMinY() < wanted) {
            wanted = bounds.getMinY() - AROUND;
        }
        scrollTo(wanted);
    }

    // --- The place -----------------------------------------------------------------------------------

    private Place currentPlace() {
        double top = top();
        if (top <= 0) {
            return null;
        }
        for (Node landmark : landmarks.get()) {
            Bounds bounds = inContent(landmark);
            if (bounds.getMaxY() > top) {
                return new Place(landmark, bounds.getMinY() - top);
            }
        }
        return null;
    }

    private Bounds inContent(Node node) {
        return content.sceneToLocal(node.localToScene(node.getLayoutBounds()));
    }

    /** How much of the content can lie outside the view. */
    private double room() {
        return content.getHeight() - getViewportBounds().getHeight();
    }

    /** How much of the content lies above the view. */
    private double top() {
        return getVvalue() * Math.max(0, room());
    }

    private void scrollTo(double top) {
        double room = room();
        // By less than a pixel nothing moves, and each move asks for another layout.
        if (room > 0 && Math.abs(top - top()) > 0.5) {
            setVvalue(Math.clamp(top / room, 0, 1));
        }
    }

    // --- Layout --------------------------------------------------------------------------------------

    @Override
    protected void layoutChildren() {
        layingOut = true;
        try {
            super.layoutChildren();
            // The viewport gives the fields their new places, which JavaFX would have it do only after this.
            for (Node part : getChildren()) {
                if (part instanceof Parent parent) {
                    parent.layout();
                }
            }
            if (place == null) {
                scrollTo(0);
            } else if (landmarks.get().contains(place.node())) {
                scrollTo(inContent(place.node()).getMinY() - place.below());
            }
        } finally {
            layingOut = false;
        }
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** As large as the fields, so that a form in a dialog shows all of them where the screen has the room. */
    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + content.wantedWidth() + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double inner = width < 0 ? -1 : width - snappedLeftInset() - snappedRightInset();
        return snappedTopInset() + content.prefHeight(inner) + snappedBottomInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + content.minWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return 0;
    }

    /**
     * The sections, one below the other, as wide as the whole view. The scroll bar comes and goes over the empty edge
     * at their right, so that the fields stand as they stood when it does: near the width at which each field takes a
     * line of its own, a message would otherwise move all of them.
     */
    private final class Column extends VBox {

        private Column() {
            getStyleClass().add("form-content");
        }

        /** The width at which every field has the width it asks for. */
        private double wantedWidth() {
            return super.computePrefWidth(-1);
        }

        @Override
        protected double computePrefWidth(double height) {
            return FormScroll.this.getWidth() - FormScroll.this.snappedLeftInset()
                    - FormScroll.this.snappedRightInset();
        }
    }
}
