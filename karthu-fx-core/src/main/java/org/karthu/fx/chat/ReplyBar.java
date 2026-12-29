package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The bar above the input while the reader writes a reply ({@code chat-reply-bar}): the reply icon
 * ({@code chat-reply-bar-icon}), <i>Reply to Anna</i> ({@code chat-reply-bar-title}), the original's first line as its
 * quote shows it ({@code chat-reply-bar-text}), with the icon of a secret or a file ({@code chat-reply-bar-text-icon}),
 * cut off with an ellipsis, and ✕ ({@code chat-reply-bar-cancel}, an {@code icon-button} out of the tab order), which
 * cancels the reply. Its accessible text is <i>Reply to Anna: ...</i>. The input shows it while the open room's draft
 * holds a reply, and gives it the reply's original; the bar follows the original's content, deletion and readability,
 * its author's name and the texts through weak listeners until it shows another.
 */
final class ReplyBar extends HBox {

    private final ChatView view;
    private final ChatTexts texts;
    private final Label title = new Label();
    private final EmojiLabel text = new EmojiLabel("chat-reply-bar-text", 1);
    private final FontIcon textIcon = new FontIcon();
    /** Watches what the bar shows of the original, and the texts. */
    private final Watch watch = new Watch(this::fill);
    /** The message the reply answers, null for none. */
    private ChatMessage original;

    /**
     * Makes the bar, empty until it shows a reply.
     *
     * @param view   the view, for its texts and the emojis it converts
     * @param cancel what ✕ does: it cancels the reply
     */
    ReplyBar(ChatView view, Runnable cancel) {
        this.view = view;
        this.texts = view.texts();
        getStyleClass().add("chat-reply-bar");
        setAlignment(Pos.CENTER_LEFT);
        FontIcon icon = FontIcon.of(BootstrapIcons.REPLY);
        icon.getStyleClass().add("chat-reply-bar-icon");
        title.getStyleClass().add("chat-reply-bar-title");
        textIcon.getStyleClass().add("chat-reply-bar-text-icon");
        VBox lines = new VBox(title, text);
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        Button close = new Button();
        ChatFx.iconButton(close, "chat-reply-bar-cancel", BootstrapIcons.X, texts.cancelReplyTextProperty());
        close.setOnAction(event -> cancel.run());
        getChildren().addAll(icon, lines, close);
        managedProperty().bind(visibleProperty());
    }

    /** Shows the reply to an original, or nothing for null. */
    void show(ChatMessage original) {
        watch.clear();
        this.original = original;
        if (original != null) {
            ReplyQuote.watchShown(watch, view, original);
            watch.values(original.getAuthor().displayNameProperty(), texts.replyToTextProperty(),
                    texts.quoteAccessibleTextProperty());
        }
        fill();
    }

    /** Shows the original's author and first line, as they are now. */
    private void fill() {
        if (original == null) {
            title.setText(null);
            text.show(null, false, null);
            setAccessibleText(null);
            return;
        }
        String name = original.getAuthor().getDisplayName();
        ReplyQuote.Shown shown = ReplyQuote.shown(view, original);
        title.setText(ChatFormat.fill(texts.getReplyToText(), name));
        text.show(shown.firstLine(), shown.drawsEmojis(), shown.iconOn(textIcon));
        setAccessibleText(ChatFormat.fill(texts.getQuoteAccessibleText(), name, shown.firstLine()));
    }
}
