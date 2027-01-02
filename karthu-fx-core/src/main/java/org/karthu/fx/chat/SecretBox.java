package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import org.karthu.fx.font.MonospaceFont;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * A secret in its card's bubble, under its label: the row of the button <i>Show</i> with the eye and the copy button,
 * which puts the value on the clipboard through the view's {@link SecretClipboard} and shows a check mark and
 * <i>Cleared in 25 s</i> until the clipboard is cleared; under the row exactly eight stars whatever the value.
 * <i>Show</i> puts the value in the stars' place, in a monospaced box that keeps its line breaks and indentation,
 * scrolls beyond {@value #LINES} lines and cannot be selected, and the button says <i>Hide</i>; the view's {@link
 * SecretReveals} hides it again. The value is in the box only while it is revealed.
 *
 * <p>The buttons keep their place on screen, so that a second click lands where the first did: they lie above the
 * stars and the value, which changes the bubble's width and height; <i>Show</i> is as wide as the wider of its texts;
 * the copy button keeps the room of its widest countdown beside it, so that the countdown widens nothing; and the row
 * lies at the side of the bubble that stays where it is, the left in another's card, the right in the reader's own
 * ({@code chat-secret-actions}, aligned by the theme).
 *
 * <p>The stars tell a screen reader the label and that the secret is hidden, never the value.
 */
final class SecretBox extends VBox {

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
    private final Button show = new ShowButton();
    private final Button copy = new Button();
    /** The copy button's place, with the room of its widest countdown, so that the countdown widens nothing. */
    private final StackPane copyPlace = new CopyPlace();
    /** The copy button's icon: the clipboard, or the check mark while the clipboard holds the secret. */
    private final FontIcon copyIcon;
    private final Watch watch = new Watch(this::showState);
    private ChatMessage message;

    SecretBox(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        getStyleClass().add("chat-secret");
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
        // As wide as the value, narrower where the bubble is, then it scrolls sideways.
        valueBox.setMaxWidth(USE_PREF_SIZE);
        valueBox.maxHeightProperty().bind(value.fontProperty().map(SecretBox::boxHeight));
        show.getStyleClass().add("chat-secret-show");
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
        copyPlace.getStyleClass().add("chat-secret-copy-place");
        HBox actions = new HBox(show, copyPlace);
        actions.getStyleClass().add("chat-secret-actions");
        getChildren().addAll(actions, stars, valueBox);
        watch.list(view.secretReveals().revealed());
        watch.values(view.secretClipboard().copiedProperty(), view.secretClipboard().secondsLeftProperty(),
                texts.secretClearedInTextProperty(), view.secretClipboardTimeProperty());
        watch.values(texts.showSecretButtonTextProperty(), texts.hideSecretButtonTextProperty(),
                texts.hiddenSecretTextProperty(), texts.hiddenLabelledSecretTextProperty());
        showState();
    }

    /** Shows another message's secret, or none. */
    void show(ChatMessage message) {
        this.message = message;
        showState();
    }

    /**
     * Shows the stars, or the value while the message's secret is revealed, and the button's text and icon for it; the
     * value leaves the box once it is hidden.
     */
    private void showState() {
        ChatContent.Secret secret = message != null && message.getContent() instanceof ChatContent.Secret s ? s : null;
        boolean revealed = secret != null && view.secretReveals().isRevealed(message);
        value.setText(revealed ? secret.value() : null);
        stars.setVisible(!revealed);
        valueBox.setVisible(revealed);
        show.setText(revealed ? texts.getHideSecretButtonText() : texts.getShowSecretButtonText());
        eye.setIconCode(revealed ? BootstrapIcons.EYE_SLASH : BootstrapIcons.EYE);
        int secondsLeft = view.secretClipboard().secondsLeft(message);
        copyIcon.setIconCode(secondsLeft > 0 ? BootstrapIcons.CHECK2 : BootstrapIcons.CLIPBOARD);
        copy.setText(secondsLeft > 0 ? ChatFormat.fill(texts.getSecretClearedInText(), secondsLeft) : null);
        String label = secret == null ? "" : secret.label().strip();
        stars.setAccessibleText(label.isEmpty() ? texts.getHiddenSecretText()
                : ChatFormat.fill(texts.getHiddenLabelledSecretText(), label));
        // Their widths follow the texts they do not show too: Hide while Show shows, the countdown's widest.
        show.requestLayout();
        copyPlace.requestLayout();
        requestLayout();
    }

    /**
     * The countdown's widest text: the seconds of the view's clear time, or of the countdown that runs when it is
     * longer, each digit the font's widest, so that no second of the countdown is wider.
     */
    private String widestCountdown() {
        int seconds = Math.max(SecretClipboard.seconds(view.effectiveSecretClipboardTime()),
                view.secretClipboard().secondsLeftProperty().get());
        String widest = "0";
        double most = -1;
        for (char digit = '0'; digit <= '9'; digit++) {
            Text probe = new Text(String.valueOf(digit));
            probe.setFont(copy.getFont());
            if (probe.getLayoutBounds().getWidth() > most) {
                most = probe.getLayoutBounds().getWidth();
                widest = String.valueOf(digit);
            }
        }
        return ChatFormat.fill(texts.getSecretClearedInText(), widest.repeat(String.valueOf(seconds).length()));
    }

    /** <i>Show</i>, as wide as the wider of <i>Show</i> and <i>Hide</i>, so that its text changes nothing beside it. */
    private final class ShowButton extends Button {

        private ShowButton() {
            super(null, eye);
        }

        @Override
        protected double computePrefWidth(double height) {
            return super.computePrefWidth(height) - ChatFx.textRoom(this, getText())
                    + Math.max(ChatFx.textRoom(this, texts.getShowSecretButtonText()),
                    ChatFx.textRoom(this, texts.getHideSecretButtonText()));
        }

        @Override
        protected double computeMinWidth(double height) {
            return computePrefWidth(height);
        }

        @Override
        protected double computeMaxWidth(double height) {
            return computePrefWidth(height);
        }
    }

    /**
     * The copy button's place: the button at its start, as wide as it is with its widest countdown, so that the
     * countdown neither widens the bubble nor moves <i>Show</i>.
     */
    private final class CopyPlace extends StackPane {

        private CopyPlace() {
            super(copy);
            setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected double computePrefWidth(double height) {
            double widest = copy.prefWidth(-1) - ChatFx.textRoom(copy, copy.getText())
                    + ChatFx.textRoom(copy, widestCountdown());
            return snappedLeftInset() + snapSizeX(Math.max(widest, copy.prefWidth(-1))) + snappedRightInset();
        }

        @Override
        protected double computeMinWidth(double height) {
            return computePrefWidth(height);
        }

        /** As high as with the countdown's text, which may be higher than the icon. */
        @Override
        protected double computePrefHeight(double width) {
            Text line = new Text("0");
            line.setFont(copy.getFont());
            // As a button measures its text.
            line.setBoundsType(TextBoundsType.LOGICAL_VERTICAL_CENTER);
            double withText = copy.snappedTopInset() + snapSizeY(line.getLayoutBounds().getHeight())
                    + copy.snappedBottomInset();
            return Math.max(super.computePrefHeight(width),
                    snappedTopInset() + withText + snappedBottomInset());
        }
    }

    /** The height of the value's box at most: {@value #LINES} lines of the value's font, and room for a scroll bar. */
    private static double boxHeight(Font font) {
        Text line = new Text("X");
        line.setFont(font);
        return Math.ceil(line.getLayoutBounds().getHeight() * (LINES + 1));
    }
}
