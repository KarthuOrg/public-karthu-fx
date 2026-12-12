package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import org.karthu.fx.font.MonospaceFont;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The row of a secret in its card's bubble, under its label: exactly eight stars whatever the value, the button
 * <i>Show</i> with the eye, and the copy button, which puts the value on the clipboard through the view's {@link
 * SecretClipboard} and shows a check mark and <i>Cleared in 25 s</i> until the clipboard is cleared. <i>Show</i> puts
 * the value in the stars' place, in a monospaced box that keeps its line breaks and indentation, scrolls beyond {@value
 * #LINES} lines and cannot be selected, and the button says <i>Hide</i>; the view's {@link SecretReveals} hides it
 * again. The value is in the row only while it is revealed.
 *
 * <p>The stars tell a screen reader the label and that the secret is hidden, never the value.
 */
final class SecretBox extends HBox {

    /** What a hidden secret shows, whatever its value's length and lines. */
    static final String STARS = "********";
    /** The lines the revealed value shows before it scrolls. */
    static final int LINES = 15;

    private final ChatView view;
    private final ChatTexts texts;
    private final Label stars = new Label(STARS);
    private final Label value = new Label();
    private final ScrollPane valueBox = new ScrollPane(value);
    private final FontIcon eye = new FontIcon(BootstrapIcons.EYE);
    private final Button show = new Button(null, eye);
    private final Button copy = new Button();
    /** The copy button's icon: the clipboard, or the check mark while the clipboard holds the secret. */
    private final FontIcon copyIcon;
    private final Watch watch = new Watch(this::showState);
    private ChatMessage message;

    SecretBox(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        getStyleClass().add("chat-secret");
        setAlignment(Pos.TOP_LEFT);
        stars.getStyleClass().add("chat-secret-stars");
        stars.managedProperty().bind(stars.visibleProperty());
        value.getStyleClass().add("chat-secret-text");
        // The font of code, its family only: the value keeps the size the theme gives it.
        value.setStyle(MonospaceFont.style());
        value.setTextOverrun(OverrunStyle.CLIP);
        value.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        valueBox.getStyleClass().add("chat-secret-value");
        valueBox.setFocusTraversable(false);
        valueBox.managedProperty().bind(valueBox.visibleProperty());
        valueBox.setMinWidth(0);
        valueBox.maxHeightProperty().bind(value.fontProperty().map(SecretBox::boxHeight));
        HBox.setHgrow(valueBox, Priority.SOMETIMES);
        show.getStyleClass().add("chat-secret-show");
        show.setMinWidth(USE_PREF_SIZE);
        show.setFocusTraversable(false);
        show.setOnAction(event -> {
            if (message != null) {
                view.secretReveals().toggle(message);
            }
        });
        copyIcon = ChatFx.iconButton(copy, "chat-secret-copy", BootstrapIcons.CLIPBOARD,
                texts.copySecretTextProperty());
        copy.setMinWidth(USE_PREF_SIZE);
        copy.setOnAction(event -> {
            if (message != null) {
                view.secretClipboard().copy(message);
            }
        });
        getChildren().addAll(stars, valueBox, show, copy);
        watch.list(view.secretReveals().revealed());
        watch.values(view.secretClipboard().copiedProperty(), view.secretClipboard().secondsLeftProperty(),
                texts.secretClearedInTextProperty());
        watch.values(texts.showSecretTextProperty(), texts.hideSecretTextProperty(), texts.hiddenSecretTextProperty(),
                texts.hiddenLabelledSecretTextProperty());
        showState();
    }

    /** Shows another message's secret, or none. */
    void show(ChatMessage message) {
        this.message = message;
        showState();
    }

    /**
     * Shows the stars, or the value while the message's secret is revealed, and the button's text and icon for it; the
     * value leaves the row once it is hidden.
     */
    private void showState() {
        ChatContent.Secret secret = message != null && message.getContent() instanceof ChatContent.Secret s ? s : null;
        boolean revealed = secret != null && view.secretReveals().isRevealed(message);
        value.setText(revealed ? secret.value() : null);
        stars.setVisible(!revealed);
        valueBox.setVisible(revealed);
        show.setText(revealed ? texts.getHideSecretText() : texts.getShowSecretText());
        eye.setIconCode(revealed ? BootstrapIcons.EYE_SLASH : BootstrapIcons.EYE);
        boolean counting = message != null && view.secretClipboard().copiedProperty().get() == message;
        copyIcon.setIconCode(counting ? BootstrapIcons.CHECK2 : BootstrapIcons.CLIPBOARD);
        copy.setText(counting ? ChatFormat.fill(texts.getSecretClearedInText(),
                view.secretClipboard().secondsLeftProperty().get()) : null);
        String label = secret == null ? "" : secret.label().strip();
        stars.setAccessibleText(label.isEmpty() ? texts.getHiddenSecretText()
                : ChatFormat.fill(texts.getHiddenLabelledSecretText(), label));
        requestLayout();
    }

    /** The height of the value's box at most: {@value #LINES} lines of the value's font, and room for a scroll bar. */
    private static double boxHeight(Font font) {
        Text line = new Text("X");
        line.setFont(font);
        return Math.ceil(line.getLayoutBounds().getHeight() * (LINES + 1));
    }
}
