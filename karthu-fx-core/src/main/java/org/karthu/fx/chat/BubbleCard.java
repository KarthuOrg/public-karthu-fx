package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.time.Instant;

/**
 * The layout the cards of the conversation share, a message's, an arriving file's and an upload's: a person's avatar
 * beside a column of the header line ({@code chat-card-header}) over the bubble ({@code chat-bubble}). Others' cards
 * sit on the left with the avatar first, the reader's own on the right with the avatar last ({@code :own}). The bubble
 * is as wide as its content, at most a share of the card's width, or a least width the card may give it where that
 * share is narrower, and never wider than the room beside the avatar; the card is as high as its column or its avatar.
 * A card may keep something beside its bubble, towards the middle, such as a message's trash. The header line's name
 * and time, which each card puts into the line in its order, the card shares too, and shows the person and the time of
 * its row by {@link #showPerson(ChatPerson, Instant)}.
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
    /** How far into the bubble the context menu opens from the keyboard. */
    private static final double MENU_OFFSET = 8;
    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");

    /** The person's avatar. */
    final Avatar avatar = new Avatar(AVATAR_SIZE);
    /** The header line above the bubble, which the card fills. */
    final HBox header = new HBox();
    /** The bubble, which the card fills. */
    final StackPane bubble = new StackPane();
    /** The display name of the row's person, for the header line. */
    final Label name = new Label();
    /** The time of the row, for the header line. */
    final Label time = new Label();
    private final Tooltip nameTooltip = new Tooltip();
    private final ChatTexts texts;
    private boolean own;

    BubbleCard(ChatTexts texts) {
        this.texts = texts;
        getStyleClass().add("chat-card");
        header.getStyleClass().add("chat-card-header");
        bubble.getStyleClass().add("chat-bubble");
        name.getStyleClass().add("chat-name");
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        getChildren().addAll(avatar, header, bubble);
    }

    /**
     * Shows who the row is from and when: the person's avatar, their display name, with the display name and the person
     * name (the id) in its tooltip, and the time, with the date for another day; nothing for no person. It follows the
     * person's names and the texts until it shows another.
     */
    final void showPerson(ChatPerson person, Instant at) {
        name.textProperty().unbind();
        nameTooltip.textProperty().unbind();
        time.textProperty().unbind();
        avatar.showPerson(person);
        if (person == null) {
            name.setText(null);
            time.setText(null);
            return;
        }
        name.textProperty().bind(person.displayNameProperty());
        name.setTooltip(nameTooltip);
        nameTooltip.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.personTooltip(texts, person),
                texts.personTooltipTextProperty(), person.displayNameProperty()));
        time.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.time(texts, at),
                ChatFormat.formatTexts(texts)));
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

    /**
     * The width up to which the bubble may take more than its share of the card's width, while its content wants it
     * and the room beside the avatar allows: none, unless the card's content needs it.
     */
    double leastBubbleWidth() {
        return 0;
    }

    /** The room what the card keeps beside its bubble takes, with its gap: none, unless the card keeps something. */
    double besideRoom() {
        return 0;
    }

    /** Lays out what the card keeps beside its bubble, which lies where it is given; nothing by default. */
    void layoutBeside(double bubbleX, double bubbleY, double bubbleHeight) {
    }

    /**
     * Where the card's context menu opens from the keyboard, on the screen: a little into the bubble and a line below
     * its top. Null while the card is in no window.
     */
    Point2D menuPoint() {
        return bubble.localToScreen(MENU_OFFSET, Math.min(bubble.getHeight(), AVATAR_SIZE));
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
     * share of the width or the card's least width for a bubble, whichever is wider, and never wider than the room
     * beside the avatar and what the card keeps beside the bubble.
     */
    private double bubbleWidth(double cardWidth) {
        double share = Math.max(cardWidth * bubbleShare(), leastBubbleWidth());
        double most = Math.max(0, Math.min(room(cardWidth) - besideRoom(), share));
        return snapSizeX(Math.min(bubble.prefWidth(-1), most));
    }
}
