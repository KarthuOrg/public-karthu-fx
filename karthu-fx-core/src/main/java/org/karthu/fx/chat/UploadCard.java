package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import static org.karthu.fx.chat.MessageCard.AVATAR_GAP;
import static org.karthu.fx.chat.MessageCard.AVATAR_SIZE;
import static org.karthu.fx.chat.MessageCard.LINE_GAP;
import static org.karthu.fx.chat.MessageCard.TEXT_SHARE;

/**
 * The card of a file the reader sends, an {@linkplain ChatRoom#getUploads() upload} that is no message yet: the
 * reader's own card, on the right with the sender's avatar last, the line of the display name and the time the reader
 * started to send it, and the bubble with the file's card in the state of its transfer ({@link FileCard}). While the
 * upload was not sent, cancelled or failed, the card is {@code :not-sent}.
 *
 * <p>A card shows one upload for its whole life; {@link #release()} lets go of it. It lays itself out as a
 * {@link MessageCard} of the reader's does: the bubble as wide as the file's card, at most the same share of the
 * width, and the card as high as its column or its avatar.
 */
final class UploadCard extends Region {

    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");
    private static final PseudoClass NOT_SENT = PseudoClass.getPseudoClass("not-sent");

    private final ChatFile file;
    private final Avatar avatar = new Avatar(AVATAR_SIZE);
    private final Label name = new Label();
    private final Label time = new Label();
    private final HBox header = new HBox();
    private final StackPane bubble = new StackPane();
    private final FileCard fileCard;
    private final Watch watch = new Watch(this::showState);

    UploadCard(ChatView view, ChatFile file) {
        this.file = file;
        getStyleClass().addAll("chat-card", "chat-upload");
        pseudoClassStateChanged(OWN, true);
        avatar.showPerson(file.getSender());
        name.getStyleClass().add("chat-name");
        name.textProperty().bind(file.getSender().displayNameProperty());
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        ChatTexts texts = view.getModel().getTexts();
        time.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.time(texts, file.getSharedAt()),
                ChatFormat.formatTexts(texts)));
        header.getStyleClass().add("chat-card-header");
        header.setAlignment(Pos.BASELINE_RIGHT);
        header.getChildren().addAll(time, name);
        fileCard = new FileCard(view, true);
        fileCard.show(file);
        bubble.getStyleClass().add("chat-bubble");
        bubble.getChildren().add(fileCard);
        getChildren().addAll(avatar, header, bubble);
        watch.values(file.transferProperty());
        showState();
    }

    /** The upload the card shows. */
    ChatFile file() {
        return file;
    }

    /** Lets go of the upload: the card no longer follows it. */
    void release() {
        watch.clear();
        fileCard.show(null);
        name.textProperty().unbind();
        avatar.showPerson(null);
    }

    /** Marks the card of an upload that was not sent. */
    private void showState() {
        pseudoClassStateChanged(NOT_SENT, TransferStates.notSent(file.getTransfer()));
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** Small: the card takes the width it is given. */
    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + AVATAR_SIZE + AVATAR_GAP + snappedRightInset();
    }

    /** As high as its column or its avatar, at the width given, or else at its width of the moment. */
    @Override
    protected double computePrefHeight(double width) {
        double cardWidth = width >= 0 ? width : Math.max(getWidth(), computePrefWidth(-1));
        double column = snapSizeY(header.prefHeight(-1)) + LINE_GAP
                + snapSizeY(bubble.prefHeight(bubbleWidth(cardWidth)));
        return snappedTopInset() + Math.max(AVATAR_SIZE, column) + snappedBottomInset();
    }

    @Override
    protected void layoutChildren() {
        double top = snappedTopInset();
        double avatarX = getWidth() - snappedRightInset() - AVATAR_SIZE;
        double columnRight = avatarX - AVATAR_GAP;
        double headerWidth = snapSizeX(Math.min(header.prefWidth(-1), room(getWidth())));
        double headerHeight = snapSizeY(header.prefHeight(-1));
        double bubbleWidth = bubbleWidth(getWidth());
        avatar.resizeRelocate(avatarX, top, AVATAR_SIZE, AVATAR_SIZE);
        header.resizeRelocate(columnRight - headerWidth, top, headerWidth, headerHeight);
        bubble.resizeRelocate(columnRight - bubbleWidth, top + headerHeight + LINE_GAP, bubbleWidth,
                snapSizeY(bubble.prefHeight(bubbleWidth)));
    }

    /** The room beside the avatar at a width of the card. */
    private double room(double width) {
        return Math.max(0, width - snappedLeftInset() - snappedRightInset() - AVATAR_SIZE - AVATAR_GAP);
    }

    /** The bubble's width: as wide as the file's card, at most the share of a text's bubble and the room. */
    private double bubbleWidth(double cardWidth) {
        double most = Math.min(room(cardWidth), cardWidth * TEXT_SHARE);
        return snapSizeX(Math.min(bubble.prefWidth(-1), most));
    }
}
