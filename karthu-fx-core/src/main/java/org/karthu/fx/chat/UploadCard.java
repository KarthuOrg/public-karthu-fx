package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;

/**
 * The card of a file the reader sends, an {@linkplain ChatRoom#getUploads() upload} that is no message yet, in its row
 * of the list after the messages: the reader's own card ({@link BubbleCard}), on the right with the sender's avatar
 * last, the line of the display name and the time the reader started to send it, and the bubble with the file's card
 * in the state of its transfer ({@link FileCard}). While the upload was not sent, cancelled or failed, the card is
 * {@code :not-sent}.
 *
 * <p>A card is reused for another upload as the list scrolls: {@link #show(ChatFile)} takes the new one and lets go of
 * the old one. It follows the upload's transfer through a weak listener, so the room never holds on to it.
 */
final class UploadCard extends BubbleCard {

    private static final PseudoClass NOT_SENT = PseudoClass.getPseudoClass("not-sent");

    private final ChatTexts texts;
    private final Label name = new Label();
    private final Label time = new Label();
    private final FileCard fileCard;
    private final Watch watch = new Watch(this::showState);
    private ChatFile file;

    UploadCard(ChatView view) {
        this.texts = view.texts();
        getStyleClass().add("chat-upload");
        setOwn(true);
        name.getStyleClass().add("chat-name");
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        header.setAlignment(Pos.BASELINE_RIGHT);
        header.getChildren().addAll(time, name);
        fileCard = new FileCard(view, true);
        bubble.getChildren().add(fileCard);
    }

    /** Shows another upload, or none. */
    void show(ChatFile upload) {
        watch.clear();
        name.textProperty().unbind();
        time.textProperty().unbind();
        file = upload;
        fileCard.show(upload);
        if (upload == null) {
            avatar.showPerson(null);
            name.setText(null);
            time.setText(null);
            pseudoClassStateChanged(NOT_SENT, false);
            return;
        }
        avatar.showPerson(upload.getSender());
        name.textProperty().bind(upload.getSender().displayNameProperty());
        time.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.time(texts, upload.getSharedAt()),
                ChatFormat.formatTexts(texts)));
        watch.values(upload.transferProperty());
        showState();
    }

    /** The upload the card shows, null while none. */
    ChatFile file() {
        return file;
    }

    /** Marks the card of an upload that was not sent. */
    private void showState() {
        pseudoClassStateChanged(NOT_SENT, file != null && TransferStates.notSent(file.getTransfer()));
    }
}
