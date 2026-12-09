package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
import java.util.List;

/**
 * The card of a file another device uploads into the room, an {@linkplain ChatRoom#getArrivingFiles() arriving file}
 * that is no message yet, in its row of the list after the messages and before the reader's uploads: a card on its
 * sender's side ({@link BubbleCard}), on the left with the sender's avatar first, or on the right for a device of the
 * reader's own; the line of the display name, the full name and the id in its tooltip, and the time the upload was
 * announced; and in the bubble an icon beside the line <i>Sends a file of 3 MB</i>, the bar of the bytes arrived and
 * the line <i>1.2 MB of 3 MB arrived</i>. It has no action: the reader neither cancels nor saves a file before its
 * message is there.
 *
 * <p>A card is reused for another arriving file as the list scrolls: {@link #show(ChatArrivingFile)} takes the new one
 * and lets go of the old one. It follows the bytes arrived, the sender and the texts through bindings and a weak
 * listener, so the room never holds on to it.
 */
final class ArrivingCard extends BubbleCard {

    private final ChatView view;
    private final ChatTexts texts;
    private final Label name = new Label();
    private final Tooltip nameTooltip = new Tooltip();
    private final Label time = new Label();
    private final Label sends = new Label();
    private final ProgressBar bar = new ProgressBar(0);
    private final Label info = new Label();
    private final Watch watch = new Watch(this::showProgress);
    private ChatArrivingFile file;

    ArrivingCard(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        getStyleClass().add("chat-arriving");
        name.getStyleClass().add("chat-name");
        name.setTooltip(nameTooltip);
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        header.setAlignment(Pos.BASELINE_LEFT);
        FontIcon icon = FontIcon.of(BootstrapIcons.FILE_EARMARK_ARROW_DOWN);
        icon.getStyleClass().add("chat-arriving-icon");
        sends.getStyleClass().add("chat-arriving-text");
        sends.setMinWidth(0);
        bar.getStyleClass().add("chat-arriving-bar");
        bar.setMaxWidth(Double.MAX_VALUE);
        info.getStyleClass().add("chat-arriving-info");
        info.setMinWidth(0);
        info.setWrapText(true);
        VBox lines = new VBox(sends, bar, info);
        lines.getStyleClass().add("chat-arriving-lines");
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        HBox content = new HBox(icon, lines);
        content.getStyleClass().add("chat-arriving-file");
        content.setAlignment(Pos.CENTER_LEFT);
        bubble.getChildren().add(content);
    }

    /** Shows another arriving file, or none. */
    void show(ChatArrivingFile arriving) {
        watch.clear();
        name.textProperty().unbind();
        nameTooltip.textProperty().unbind();
        time.textProperty().unbind();
        file = arriving;
        if (arriving == null) {
            avatar.showPerson(null);
            name.setText(null);
            time.setText(null);
            return;
        }
        ChatPerson sender = arriving.getSender();
        setOwn(view.getModel().isReader(sender));
        avatar.showPerson(sender);
        name.textProperty().bind(sender.displayNameProperty());
        nameTooltip.textProperty().bind(Bindings.createStringBinding(
                () -> ChatFormat.fill(texts.getPersonTooltipText(), sender.getFullName(), sender.getId()),
                texts.personTooltipTextProperty(), sender.fullNameProperty()));
        Instant announcedAt = arriving.getAnnouncedAt();
        time.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.time(texts, announcedAt),
                ChatFormat.formatTexts(texts)));
        header.getChildren().setAll(isOwn() ? List.of(time, name) : List.of(name, time));
        watch.values(arriving.bytesArrivedProperty(), texts.arrivingFileTextProperty(),
                texts.arrivingProgressTextProperty());
        watch.values(ChatFormat.formatTexts(texts));
        showProgress();
    }

    /**
     * Shows the file's size and the bytes arrived, on the bar and in the line under it, at least none and at most the
     * whole file.
     */
    private void showProgress() {
        long size = file.getSize();
        long arrived = Math.clamp(file.getBytesArrived(), 0, size);
        sends.setText(ChatFormat.fill(texts.getArrivingFileText(), ChatFormat.size(texts, size)));
        info.setText(ChatFormat.fill(texts.getArrivingProgressText(), ChatFormat.size(texts, arrived),
                ChatFormat.size(texts, size)));
        bar.setProgress(size <= 0 ? 0 : (double) arrived / size);
    }
}
