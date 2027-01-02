package org.karthu.fx.form;

import javafx.event.EventDispatcher;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import org.karthu.fx.markdown.MarkdownView;

/**
 * What the popup of a row's help shows: the Markdown in its frame. It is as high as its text, or else as the room there
 * is, in which the text then scrolls, by the wheel and by the page.
 *
 * <p><b>No key enters it.</b> JavaFX hands the keys of a window to the content of its popups first, and a Markdown view
 * uses some of them (the shortcut key plus C and A, and its scroll pane Space and the arrows), while the reader goes on
 * typing in the field.
 */
final class HelpPane extends VBox {

    /** How much of the page before stays in view, so that the reader finds the line they were at. */
    private static final double KEPT = 20;

    private final MarkdownView text = new MarkdownView();
    private final ScrollPane scroll = new ScrollPane(text);
    /** How high the popup may be. */
    private double room = Double.MAX_VALUE;

    /**
     * Creates the content of a row's popup, which follows the row's help.
     *
     * @param row the row
     */
    HelpPane(FormField row) {
        getStyleClass().add("form-help-popup");
        text.setFitToContent(true);
        text.setZoomBarVisible(false);
        text.markdownProperty().bind(row.helpProperty());
        text.onLinkActionProperty().bind(row.onHelpLinkActionProperty());
        scroll.getStyleClass().add("form-help-scroll");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToWidth(true);
        getChildren().add(scroll);
        EventDispatcher dispatcher = getEventDispatcher();
        setEventDispatcher((event, tail) ->
                event instanceof KeyEvent ? event : dispatcher.dispatchEvent(event, tail));
    }

    /**
     * Sets how high the popup may be.
     *
     * @param room the height
     */
    void setRoom(double room) {
        if (this.room != room) {
            this.room = room;
            requestLayout();
        }
    }

    /** Whether the room is too low for the whole text, a part of which is out of view then. */
    boolean isCut() {
        return hidden() > 1;
    }

    /** Scrolls by what shows of the text. Before its beginning and after its end there is nothing to scroll to. */
    void page(boolean onwards) {
        double page = Math.max(KEPT, scroll.getViewportBounds().getHeight() - KEPT) / hidden();
        scroll.setVvalue(Math.clamp(scroll.getVvalue() + (onwards ? page : -page), 0, 1));
    }

    /** How much of the text's height is out of view, at most a part of a pixel where the whole text fits. */
    private double hidden() {
        return text.getHeight() - scroll.getViewportBounds().getHeight();
    }

    /** Scrolls to the beginning. */
    void toTop() {
        scroll.setVvalue(0);
    }

    @Override
    protected double computePrefHeight(double width) {
        return Math.min(room, super.computePrefHeight(width));
    }
}
