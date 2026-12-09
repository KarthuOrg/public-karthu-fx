package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * The layout the cards of the conversation share, a message's and an upload's: a person's avatar beside a column of
 * the header line ({@code chat-card-header}) over the bubble ({@code chat-bubble}). Others' cards sit on the left with
 * the avatar first, the reader's own on the right with the avatar last ({@code :own}). The bubble is as wide as its
 * content, at most a share of the card's width and the room beside the avatar, and the card as high as its column or
 * its avatar. A card may keep something beside its bubble, towards the middle, such as a message's trash.
 *
 * <p>The card is small: it takes the width the list gives it and never makes the list scroll sideways.
 */
abstract class BubbleCard extends Region {

    /** The diameter of a card's avatar. */
    static final double AVATAR_SIZE = 32;
    /** The space between the avatar and the column. */
    static final double AVATAR_GAP = 10;
    /** The space between the header line and the bubble. */
    static final double LINE_GAP = 3;
    /** The largest share of the card's width a bubble takes, unless the card gives it another. */
    static final double TEXT_SHARE = 0.72;
    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");

    /** The person's avatar. */
    final Avatar avatar = new Avatar(AVATAR_SIZE);
    /** The header line above the bubble, which the card fills. */
    final HBox header = new HBox();
    /** The bubble, which the card fills. */
    final StackPane bubble = new StackPane();
    private boolean own;

    BubbleCard() {
        getStyleClass().add("chat-card");
        header.getStyleClass().add("chat-card-header");
        bubble.getStyleClass().add("chat-bubble");
        getChildren().addAll(avatar, header, bubble);
    }

    /** Puts the card on the reader's side, with the avatar last, or on the others'. */
    final void setOwn(boolean own) {
        this.own = own;
        pseudoClassStateChanged(OWN, own);
        requestLayout();
    }

    /** Whether the card sits on the reader's side. */
    final boolean isOwn() {
        return own;
    }

    /** The largest share of the card's width the bubble takes: a text's, unless the card's content needs more. */
    double bubbleShare() {
        return TEXT_SHARE;
    }

    /** The room what the card keeps beside its bubble takes, with its gap: none, unless the card keeps something. */
    double besideRoom() {
        return 0;
    }

    /** Lays out what the card keeps beside its bubble, which lies where it is given; nothing by default. */
    void layoutBeside(double bubbleX, double bubbleY, double bubbleHeight) {
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** Small: the card takes the width the list gives it and never makes the list scroll sideways. */
    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + AVATAR_SIZE + AVATAR_GAP + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double cardWidth = width < 0 ? computePrefWidth(-1) : width;
        double column = snapSizeY(header.prefHeight(-1)) + LINE_GAP
                + snapSizeY(bubble.prefHeight(bubbleWidth(cardWidth)));
        return snappedTopInset() + Math.max(AVATAR_SIZE, column) + snappedBottomInset();
    }

    @Override
    protected void layoutChildren() {
        double left = snappedLeftInset();
        double top = snappedTopInset();
        double bubbleWidth = bubbleWidth(getWidth());
        double bubbleHeight = snapSizeY(bubble.prefHeight(bubbleWidth));
        double headerWidth = snapSizeX(Math.min(header.prefWidth(-1), room(getWidth())));
        double headerHeight = snapSizeY(header.prefHeight(-1));
        double avatarX = own ? getWidth() - snappedRightInset() - AVATAR_SIZE : left;
        double columnRight = avatarX - AVATAR_GAP;
        double columnLeft = left + AVATAR_SIZE + AVATAR_GAP;
        avatar.resizeRelocate(avatarX, top, AVATAR_SIZE, AVATAR_SIZE);
        header.resizeRelocate(own ? columnRight - headerWidth : columnLeft, top, headerWidth, headerHeight);
        double bubbleX = own ? columnRight - bubbleWidth : columnLeft;
        double bubbleY = top + headerHeight + LINE_GAP;
        bubble.resizeRelocate(bubbleX, bubbleY, bubbleWidth, bubbleHeight);
        layoutBeside(bubbleX, bubbleY, bubbleHeight);
    }

    /** The room beside the avatar at a width of the card. */
    private double room(double width) {
        return Math.max(0, width - snappedLeftInset() - snappedRightInset() - AVATAR_SIZE - AVATAR_GAP);
    }

    /**
     * The bubble's width in a card of the given width, which is the list's: as wide as its content, at most the card's
     * share of the width, and never wider than the room beside the avatar and what the card keeps beside the bubble.
     */
    private double bubbleWidth(double cardWidth) {
        double most = Math.max(0, Math.min(room(cardWidth) - besideRoom(), cardWidth * bubbleShare()));
        return snapSizeX(Math.min(bubble.prefWidth(-1), most));
    }
}
