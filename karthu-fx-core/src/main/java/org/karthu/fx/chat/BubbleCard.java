package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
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
 * Beside the bubble, towards the middle, a card keeps its trash ({@code chat-delete-button}) while the reader may delete
 * what it shows, a message of their own or a group of files with such messages, and shows it while the pointer is on
 * the card or the card has the keyboard focus; the card gives the trash its tooltip and action. A message's card keeps
 * a bar there too ({@link MessageBar}), shown by the same rule while it holds a button, beyond the trash so that the
 * trash stays next to the bubble; where there is no room for it beside the bubble, it stands above the bubble's corner
 * on the middle side, moved towards the middle where it would cover the header line's name and time, or at the bubble's
 * bottom corner where the list cuts the place above off or the card has no room beside the name and time. The bar may
 * reach beyond the card into the rows around it, and changes neither the card's height nor the bubble's width. The
 * header line's name and time, which each card puts into the line in its order, the card shares too, and shows the
 * person and the time of its row by {@link #showPerson(ChatPerson, Instant)}.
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
    private static final PseudoClass FLASH = PseudoClass.getPseudoClass("flash");
    /** The space between the trash and the bubble. */
    private static final double TRASH_GAP = 6;
    /** The space between the bar and the trash; the bar keeps the trash's space from the bubble. */
    private static final double BAR_GAP = 4;
    /** How far the bar reaches into the bubble when it stands above or below the bubble's corner. */
    private static final double CORNER_OVERLAP = 4;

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
    /** The trash beside the bubble, which the card gives its tooltip and action. */
    final Button trash = new Button();
    /** The bar beside the bubble with what the reader does with the card's message, null for a card without. */
    private MessageBar bar;
    private final Tooltip nameTooltip = new Tooltip();
    private final ChatTexts texts;
    private boolean own;
    /** Whether the pointer is on the card, which shows the trash. */
    private boolean pointerOn;
    /** Whether the card has the keyboard focus, which shows the trash too. */
    private boolean keyboardFocus;

    BubbleCard(ChatTexts texts) {
        this.texts = texts;
        getStyleClass().add("chat-card");
        header.getStyleClass().add("chat-card-header");
        bubble.getStyleClass().add("chat-bubble");
        name.getStyleClass().add("chat-name");
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        getChildren().addAll(avatar, header, bubble);
        addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            pointerOn = true;
            showTrash();
            showBar();
        });
        addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pointerOn = false;
            showTrash();
            showBar();
        });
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

    /** Whether the reader may delete what the card shows, which puts the trash beside the bubble: not by default. */
    boolean deletable() {
        return false;
    }

    /** The sign of an important message at the end of the bubble, null for a card that never shows one. */
    ImportanceSign importanceSign() {
        return null;
    }

    /** Tells the card whether it has the keyboard focus: its row is the list's focused one, and the list has it. */
    final void setKeyboardFocus(boolean focus) {
        keyboardFocus = focus;
        showTrash();
        showBar();
    }

    /** Lets the bubble flash ({@code :flash}) while the view flashes the card's message, after a jump to it. */
    final void setFlash(boolean flash) {
        bubble.pseudoClassStateChanged(FLASH, flash);
    }

    /**
     * Puts the trash beside the bubble while the reader may delete what the card shows ({@link #deletable()}), and
     * shows it while the pointer is on the card or the card has the keyboard focus.
     */
    final void showTrash() {
        boolean deletable = deletable();
        if (deletable != hasTrash()) {
            if (deletable) {
                getChildren().add(trash);
            } else {
                getChildren().remove(trash);
            }
            requestLayout();
        }
        trash.setVisible(pointerOn || keyboardFocus);
    }

    /**
     * Gives the card the bar beside its bubble, which shows by the trash's rule while it holds a button: while the
     * pointer is on the card or the card has the keyboard focus.
     */
    final void setBar(MessageBar bar) {
        this.bar = bar;
        bar.setVisible(false);
        bar.getChildren().addListener((ListChangeListener<Node>) change -> showBar());
        getChildren().add(bar);
    }

    /**
     * Shows the bar while it holds a button and the pointer is on the card or the card has the keyboard focus. A bar
     * that comes is laid out at the bubble's place of the moment, since the card does not lay out a hidden bar.
     */
    private void showBar() {
        if (bar != null) {
            boolean shown = (pointerOn || keyboardFocus) && !bar.getChildren().isEmpty();
            if (shown && !bar.isVisible()) {
                requestLayout();
            }
            bar.setVisible(shown);
        }
    }

    private boolean hasTrash() {
        return getChildren().contains(trash);
    }

    /** The room the trash takes beside the bubble, with its gap; none while the card has no trash. */
    private double besideRoom() {
        return hasTrash() ? snapSizeX(trash.prefWidth(-1)) + TRASH_GAP : 0;
    }

    /**
     * The trash beside the bubble towards the middle, which is its left for the reader's own cards, the only ones with
     * a trash; centred on the bubble's first line, so it stays in sight beside a long text.
     */
    private void layoutTrash(double bubbleX, double bubbleY, double bubbleHeight) {
        if (hasTrash()) {
            double trashWidth = snapSizeX(trash.prefWidth(-1));
            double trashHeight = snapSizeY(trash.prefHeight(-1));
            double trashY = bubbleY + Math.max(0, (Math.min(bubbleHeight, AVATAR_SIZE) - trashHeight) / 2);
            trash.resizeRelocate(bubbleX - TRASH_GAP - trashWidth, trashY, trashWidth, trashHeight);
        }
    }

    /**
     * The bar beside the bubble towards the middle, beyond the trash, centred on the bubble's first line as the trash
     * is; where there is no room for it there inside the card, above the bubble's corner on the middle side, moved
     * towards the middle as far as it takes to leave the header line's name and time free, since it reaches up into
     * that line. At the bubble's bottom corner instead while the place above lies outside the list's view, or the card
     * has no room for it beside the name and time.
     */
    private void layoutBar(double bubbleX, double bubbleY, double bubbleWidth, double bubbleHeight) {
        if (bar == null || !bar.isVisible()) {
            return;
        }
        double barWidth = snapSizeX(bar.prefWidth(-1));
        double barHeight = snapSizeY(bar.prefHeight(-1));
        double barY = bubbleY + Math.max(0, (Math.min(bubbleHeight, AVATAR_SIZE) - barHeight) / 2);
        double barX = own ? bubbleX - (hasTrash() ? besideRoom() + BAR_GAP : TRASH_GAP) - barWidth
                : bubbleX + bubbleWidth + TRASH_GAP;
        if (!fits(barX, barWidth)) {
            double corner = own ? bubbleX + TRASH_GAP : bubbleX + bubbleWidth - TRASH_GAP - barWidth;
            barX = own ? Math.min(corner, header.getLayoutX() - TRASH_GAP - barWidth)
                    : Math.max(corner, header.getLayoutX() + header.getWidth() + TRASH_GAP);
            barY = bubbleY - barHeight + CORNER_OVERLAP;
            if (!fits(barX, barWidth) || aboveTheView(barY)) {
                barX = corner;
                barY = bubbleY + bubbleHeight - CORNER_OVERLAP;
            }
        }
        bar.resizeRelocate(barX, barY, barWidth, barHeight);
    }

    /** Whether the bar fits the card at a place across, on the middle side, where it may run out of the card. */
    private boolean fits(double barX, double barWidth) {
        return own ? barX >= snappedLeftInset() : barX + barWidth <= getWidth() - snappedRightInset();
    }

    /** Whether a height of the card lies above the view of the list the card lies in, where the list cuts it off. */
    private boolean aboveTheView(double y) {
        for (Parent parent = getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof ListView<?> list) {
                return localToScene(0, y).getY() < list.localToScene(0, list.getInsets().getTop()).getY();
            }
        }
        return false;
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
        layoutTrash(bubbleX, bubbleY, bubbleHeight);
        layoutBar(bubbleX, bubbleY, bubbleWidth, bubbleHeight);
    }

    /** The room beside the avatar at a width of the card. */
    private double room(double width) {
        return Math.max(0, width - snappedLeftInset() - snappedRightInset() - AVATAR_SIZE - AVATAR_GAP);
    }

    /**
     * The bubble's width in a card of the given width, which is the list's: as wide as its content, at most the card's
     * share of the width or the card's least width for a bubble, whichever is wider, and never wider than the room
     * beside the avatar and the trash beside the bubble.
     */
    private double bubbleWidth(double cardWidth) {
        double share = Math.max(cardWidth * bubbleShare(), leastBubbleWidth());
        double most = Math.max(0, Math.min(room(cardWidth) - besideRoom(), share));
        return snapSizeX(Math.min(bubble.prefWidth(-1), most));
    }
}
