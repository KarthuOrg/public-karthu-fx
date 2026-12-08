package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The card of a file inside a bubble: the icon of the file's type, beside it the file's name, under the name the bar
 * of a transfer that moves or waits for the connection, and the line of the file's state: its size and type while
 * nothing moves, else what its {@linkplain ChatFile#transferProperty() transfer} says (see {@link ChatTransfer}); at
 * its end the state's actions, <i>Cancel</i>, <i>Try again</i> and, for an upload that was not sent, the close button.
 *
 * <p>A card shows a file of a message or an upload. Waiting, moving and waiting for the connection look the same for
 * both; an upload that is cancelled or failed says <i>Not sent</i>, and a file of a message, whose transfers are
 * saves, shows its size and type in the other states. An action shows while the view has its handler: <i>Cancel</i>
 * goes to {@link ChatView#getOnCancel()}, <i>Try again</i> to {@link ChatView#getOnRetry()} and is disabled while
 * the connection is not there, the close button to {@link ChatView#getOnDismiss()}.
 *
 * <p>A card is reused for another file as the list scrolls: {@link #show(ChatFile)} takes the new one and lets go of
 * the old one. It follows the file's transfer, the texts and the handlers through weak listeners, so the model never
 * holds on to it.
 */
final class FileCard extends HBox {

    /** The widest a tooltip of a sentence or two gets before it wraps. */
    private static final double TOOLTIP_WIDTH = 380;
    /** On the card while its file waits for the connection. */
    private static final PseudoClass WAITING = PseudoClass.getPseudoClass("waiting");
    /** On the card of an upload that was not sent. */
    private static final PseudoClass NOT_SENT = PseudoClass.getPseudoClass("not-sent");

    private final ChatView view;
    private final ChatTexts texts;
    private final boolean upload;
    private final FontIcon icon = new FontIcon();
    private final Label name = new Label();
    private final ProgressBar bar = new ProgressBar();
    private final Label info = new Label();
    private final Tooltip reason = new Tooltip();
    private final Button cancel = new Button();
    private final Button retry = new Button();
    private final Button dismiss = new Button();
    private final Watch watch = new Watch(this::showState);
    private ChatFile file;

    /**
     * Makes the card of a file of a message, or of an upload.
     *
     * @param upload true for the card of a file the reader sends, which says <i>Not sent</i> when it was not
     */
    FileCard(ChatView view, boolean upload) {
        this.view = view;
        this.texts = view.getModel().getTexts();
        this.upload = upload;
        getStyleClass().add("chat-file");
        setAlignment(Pos.CENTER_LEFT);
        icon.getStyleClass().add("chat-file-icon");
        name.getStyleClass().add("chat-file-name");
        name.setMinWidth(0);
        bar.getStyleClass().add("chat-file-progress");
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.managedProperty().bind(bar.visibleProperty());
        info.getStyleClass().add("chat-file-info");
        info.setMinWidth(0);
        info.setWrapText(true);
        reason.setWrapText(true);
        reason.setMaxWidth(TOOLTIP_WIDTH);
        VBox lines = new VBox(name, bar, info);
        lines.getStyleClass().add("chat-file-lines");
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        getChildren().addAll(icon, lines, actions());
    }

    /**
     * The actions at the card's end: <i>Cancel</i> and <i>Try again</i>, buttons with their text, and the close button,
     * an icon button out of the tab order, its tooltip and accessible text bound to the same text.
     */
    private HBox actions() {
        action(cancel, "chat-file-cancel", texts.cancelTransferTextProperty(), ChatView::getOnCancel);
        action(retry, "chat-file-retry", texts.retryTransferTextProperty(), ChatView::getOnRetry);
        retry.disableProperty().bind(view.getModel().connectedProperty().not());
        dismiss.getStyleClass().addAll("icon-button", "chat-file-dismiss");
        dismiss.setGraphic(FontIcon.of(BootstrapIcons.X));
        dismiss.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.dismissUploadTextProperty());
        dismiss.setTooltip(tooltip);
        dismiss.accessibleTextProperty().bind(texts.dismissUploadTextProperty());
        dismiss.setOnAction(event -> hand(view.getOnDismiss()));
        dismiss.managedProperty().bind(dismiss.visibleProperty());
        HBox actions = new HBox(cancel, retry, dismiss);
        actions.getStyleClass().add("chat-file-actions");
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setMinWidth(Region.USE_PREF_SIZE);
        return actions;
    }

    /** A button of an action with its text, which hands the file to the view's handler of the moment. */
    private void action(Button button, String styleClass, ObservableValue<String> text,
                        Function<ChatView, Consumer<ChatFile>> handler) {
        button.getStyleClass().addAll("chat-file-action", styleClass);
        button.textProperty().bind(text);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.managedProperty().bind(button.visibleProperty());
        button.setOnAction(event -> hand(handler.apply(view)));
    }

    /** Hands the file to a handler, if there is one. */
    private void hand(Consumer<ChatFile> handler) {
        if (handler != null && file != null) {
            handler.accept(file);
        }
    }

    /** Shows another file, or none. */
    void show(ChatFile file) {
        watch.clear();
        this.file = file;
        if (file == null) {
            return;
        }
        icon.setIconCode(icon(file));
        name.setText(file.getName());
        watch.values(file.transferProperty(), view.onCancelProperty(), view.onRetryProperty(),
                view.onDismissProperty(), texts.fileDetailsTextProperty(), texts.transferWaitingTextProperty(),
                texts.transferMovingTextProperty(), texts.transferMovingWithoutTimeTextProperty(),
                texts.transferWaitingForConnectionTextProperty(), texts.uploadCancelledTextProperty(),
                texts.uploadFailedTextProperty());
        showState();
    }

    /** Shows the line, the bar and the actions of the file's state. */
    private void showState() {
        ChatTransfer transfer = file.getTransfer();
        String line = details(file, texts);
        String why = null;
        double progress = -1;
        boolean canCancel = false;
        boolean canRetry = false;
        boolean canDismiss = false;
        switch (transfer) {
            case ChatTransfer.Waiting waiting -> {
                line = ChatFormat.fill(texts.getTransferWaitingText(), waiting.place());
                canCancel = true;
            }
            case ChatTransfer.Moving moving -> {
                progress = fraction(moving.done(), moving.total());
                line = moving.timeLeft() == null
                        ? ChatFormat.fill(texts.getTransferMovingWithoutTimeText(), ChatFormat.size(moving.done()),
                        ChatFormat.size(moving.total()), ChatFormat.speed(moving.bytesPerSecond()))
                        : ChatFormat.fill(texts.getTransferMovingText(), ChatFormat.size(moving.done()),
                        ChatFormat.size(moving.total()), ChatFormat.speed(moving.bytesPerSecond()),
                        ChatFormat.duration(moving.timeLeft()));
                canCancel = true;
            }
            case ChatTransfer.WaitingForConnection waiting -> {
                progress = fraction(waiting.done(), waiting.total());
                line = ChatFormat.fill(texts.getTransferWaitingForConnectionText(),
                        ChatFormat.time(waiting.nextTry()));
                why = waiting.reason();
                canCancel = true;
            }
            case ChatTransfer.Cancelled cancelled when upload -> {
                line = texts.getUploadCancelledText();
                canDismiss = true;
            }
            case ChatTransfer.Failed failed when upload -> {
                line = ChatFormat.fill(texts.getUploadFailedText(), failed.reason()).strip();
                canRetry = true;
                canDismiss = true;
            }
            case null, default -> {
                // Nothing moves, or a transfer ended that leaves the file as it was: its size and type.
            }
        }
        info.setText(line);
        reason.setText(why);
        info.setTooltip(why == null || why.isBlank() ? null : reason);
        pseudoClassStateChanged(WAITING, transfer instanceof ChatTransfer.WaitingForConnection);
        pseudoClassStateChanged(NOT_SENT, upload && notSent(transfer));
        bar.setVisible(progress >= 0);
        bar.setProgress(Math.max(0, progress));
        cancel.setVisible(canCancel && view.getOnCancel() != null);
        retry.setVisible(canRetry && view.getOnRetry() != null);
        dismiss.setVisible(canDismiss && view.getOnDismiss() != null);
    }

    /** Marks the file's name as the search's current hit ({@code :search-current}), or takes the mark off. */
    void markName(boolean marked) {
        name.pseudoClassStateChanged(ConversationSearch.SEARCH_CURRENT, marked);
    }

    /** Whether the file's name is marked as the search's current hit. */
    boolean nameMarked() {
        return name.getPseudoClassStates().contains(ConversationSearch.SEARCH_CURRENT);
    }

    /** The label of the file's name. */
    Label nameNode() {
        return name;
    }

    /** Whether a transfer leaves an upload not sent: cancelled or failed. */
    static boolean notSent(ChatTransfer transfer) {
        return transfer instanceof ChatTransfer.Cancelled || transfer instanceof ChatTransfer.Failed;
    }

    /** How much of the whole is done, 0 to 1; 0 for a whole of nothing. */
    private static double fraction(long done, long total) {
        return total <= 0 ? 0 : Math.min(1, (double) done / total);
    }

    /** The file's size and type, or its size alone for a file without a type. */
    static String details(ChatFile file, ChatTexts texts) {
        String size = ChatFormat.size(file.getSize());
        String type = file.getType();
        return type == null || type.isBlank() ? size : ChatFormat.fill(texts.getFileDetailsText(), size, type);
    }

    /** The icon of a file's type: by its MIME type, else by the ending of its name. */
    static Ikon icon(ChatFile file) {
        String type = file.getType() == null ? "" : file.getType().toLowerCase(Locale.ROOT);
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (type.startsWith("image/")) {
            return BootstrapIcons.FILE_EARMARK_IMAGE;
        } else if (type.startsWith("audio/")) {
            return BootstrapIcons.FILE_EARMARK_MUSIC;
        } else if (type.startsWith("video/")) {
            return BootstrapIcons.FILE_EARMARK_PLAY;
        } else if (type.equals("application/pdf") || name.endsWith(".pdf")) {
            return BootstrapIcons.FILE_EARMARK_RICHTEXT;
        } else if (type.contains("zip") || type.contains("compressed") || type.contains("tar")
                || name.endsWith(".zip") || name.endsWith(".7z") || name.endsWith(".gz")) {
            return BootstrapIcons.FILE_EARMARK_ZIP;
        } else if (type.contains("spreadsheet") || type.contains("excel") || type.equals("text/csv")) {
            return BootstrapIcons.FILE_EARMARK_SPREADSHEET;
        } else if (type.contains("presentation") || type.contains("powerpoint")) {
            return BootstrapIcons.FILE_EARMARK_SLIDES;
        } else if (type.contains("word")) {
            return BootstrapIcons.FILE_EARMARK_WORD;
        } else if (type.contains("json") || type.contains("xml") || type.contains("javascript")
                || type.contains("java") || type.contains("x-sh")) {
            return BootstrapIcons.FILE_EARMARK_CODE;
        } else if (type.startsWith("text/")) {
            return BootstrapIcons.FILE_EARMARK_TEXT;
        }
        return BootstrapIcons.FILE_EARMARK;
    }
}
