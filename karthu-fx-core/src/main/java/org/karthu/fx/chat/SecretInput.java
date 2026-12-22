package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.value.ObservableValue;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.font.MonospaceFont;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.BiConsumer;

/**
 * The secret's part of the chat's input, which takes the text area's place in <i>Secret</i>: the label, one line in
 * which a line break of any kind becomes a space, and the value in a {@link SecretField}, masked, beside the eye, which
 * shows its plain text for editing; and the trim switch, which the input puts into its tools row where <i>Code</i>
 * shows the language. The four are set and cleared together, for a room's draft and after a sent secret, the value
 * masked again each time, so that no part of one secret stays beside another's. The value pastes by the input's rule,
 * which pastes a text into it as its own paste does and attaches no files; the label pastes plain text only, as a
 * field of one line does, the paths of copied files too.
 */
final class SecretInput extends VBox {

    private final ChatTexts texts;
    /** The secret's label, one line, which pastes plain text from the view's clipboard. */
    private final TextField label = new TextField() {

        @Override
        public void paste() {
            textPasting.accept(this, super::paste);
        }
    };
    /** The secret's value, masked. */
    private final SecretField value = new SecretField();
    /** The eye, which shows the value's plain text while it is chosen. */
    private final ToggleButton eye = new ToggleButton();
    /** Whether a secret loses the whitespace at its start and its end on sending. */
    private final ToggleSwitch trim = new ToggleSwitch();
    /** The trim switch with its label, in the input's tools row. */
    private final HBox trimSwitch = new HBox();
    /** Whether the value as it goes is empty, which sends nothing. */
    private final BooleanBinding empty;
    /** Whether the input turns the eye off, not the reader: the value then takes no focus. */
    private boolean masking;
    /** The input's paste of plain text, given the field pasted into and the field's own paste. */
    private final BiConsumer<TextInputControl, Runnable> textPasting;

    /**
     * Makes the fields.
     *
     * @param texts       the chat's texts
     * @param roomTitle   the title of the open room, which the value's prompt names
     * @param keys        the input's keys, Enter and Shift+Enter, which both fields hand on before their own
     * @param edited      what follows an edit of the label or of the value, as the input forgetting why the last
     *                    one was not sent and telling the reader's typing
     * @param pasting     the input's rule of pasting into the value, given the field and the field's own paste,
     *                    which pastes a text into the field as before and refuses files and images
     * @param textPasting the input's paste of plain text into the label, given the field and the field's own paste
     */
    SecretInput(ChatTexts texts, ObservableValue<String> roomTitle, EventHandler<KeyEvent> keys, Runnable edited,
                BiConsumer<TextInputControl, Runnable> pasting, BiConsumer<TextInputControl, Runnable> textPasting) {
        this.texts = texts;
        this.textPasting = textPasting;
        getStyleClass().add("chat-secret-input");
        label.getStyleClass().add("chat-secret-label");
        label.setTextFormatter(new TextFormatter<String>(change -> {
            // A label has one line: a line break of any kind becomes a space.
            change.setText(ChatFormat.replaceLineBreaks(change.getText(), " "));
            return change;
        }));
        label.promptTextProperty().bind(texts.secretLabelPromptTextProperty());
        label.accessibleTextProperty().bind(texts.secretLabelPromptTextProperty());
        label.addEventFilter(KeyEvent.KEY_PRESSED, keys);
        label.textProperty().addListener((observable, before, now) -> edited.run());
        // The font of code, as the card shows the value: the family only, the size the theme's.
        value.setStyle(MonospaceFont.style());
        value.setWrapText(true);
        value.setPrefRowCount(ChatInput.ROWS);
        value.addEventFilter(KeyEvent.KEY_PRESSED, keys);
        value.setPasting(ownPaste -> pasting.accept(value, ownPaste));
        value.revisionProperty().addListener((observable, before, now) -> edited.run());
        ObservableValue<String> valuePrompt = Bindings.createStringBinding(
                () -> ChatFormat.fill(texts.getSecretPromptText(), roomTitle.getValue()), roomTitle,
                texts.secretPromptTextProperty());
        value.promptTextProperty().bind(valuePrompt);
        value.accessibleTextProperty().bind(valuePrompt);
        value.maskedProperty().bind(eye.selectedProperty().not());
        HBox.setHgrow(value, Priority.ALWAYS);
        HBox valueRow = new HBox(value, makeEye());
        valueRow.getStyleClass().add("chat-secret-value-row");
        valueRow.setAlignment(Pos.TOP_LEFT);
        getChildren().addAll(label, valueRow);
        makeTrimSwitch();
        empty = Bindings.createBooleanBinding(() -> valueToSend().isEmpty(), value.revisionProperty(),
                trim.selectedProperty());
    }

    /** The eye beside the value, which shows its plain text while it is chosen and gives the value the focus. */
    private ToggleButton makeEye() {
        FontIcon eyeIcon = FontIcon.of(BootstrapIcons.EYE);
        eye.setGraphic(eyeIcon);
        eye.getStyleClass().addAll("icon-button", "chat-secret-eye");
        eye.setFocusTraversable(false);
        ObservableValue<String> eyeText = Bindings.createStringBinding(() -> eye.isSelected()
                        ? texts.getHideSecretEyeText() : texts.getShowSecretEyeText(), eye.selectedProperty(),
                texts.showSecretEyeTextProperty(), texts.hideSecretEyeTextProperty());
        Tooltip eyeTooltip = new Tooltip();
        eyeTooltip.textProperty().bind(eyeText);
        eye.setTooltip(eyeTooltip);
        eye.accessibleTextProperty().bind(eyeText);
        eye.selectedProperty().addListener((observable, before, now) -> {
            eyeIcon.setIconCode(now ? BootstrapIcons.EYE_SLASH : BootstrapIcons.EYE);
            if (!masking) {
                value.requestFocus();
            }
        });
        return eye;
    }

    /**
     * The trim switch with its label: whether the secret's value loses the spaces and line breaks at its start and its
     * end on sending, off for every new secret.
     */
    private void makeTrimSwitch() {
        Label trimLabel = new Label();
        trimLabel.textProperty().bind(texts.trimSecretTextProperty());
        trimLabel.setLabelFor(trim);
        trimLabel.setOnMouseClicked(event -> trim.setSelected(!trim.isSelected()));
        trim.accessibleTextProperty().bind(texts.trimSecretTextProperty());
        trimSwitch.getChildren().addAll(trim, trimLabel);
        trimSwitch.getStyleClass().add("chat-secret-trim");
        trimSwitch.setAlignment(Pos.CENTER_LEFT);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.trimSecretHintTextProperty());
        Tooltip.install(trimSwitch, tooltip);
    }

    /** The trim switch with its label, for the input's tools row, where <i>Code</i> shows the language. */
    HBox trimSwitch() {
        return trimSwitch;
    }

    /** The label's field, which takes the focus when the input turns to <i>Secret</i>. */
    TextField labelField() {
        return label;
    }

    /** The value's field, which takes the focus where the input's text area would. */
    SecretField valueField() {
        return value;
    }

    /** The label and the value as typed, for a room's draft. */
    ChatContent.Secret typed() {
        return new ChatContent.Secret(label.getText(), value.getValue());
    }

    /** Whether nothing is typed: the label and the value are both blank, empty or of white space only. */
    boolean nothingTyped() {
        return label.getText().isBlank() && value.getValue().isBlank();
    }

    /** Whether the trim switch is on. */
    boolean isTrimmed() {
        return trim.isSelected();
    }

    /**
     * The secret as it goes: the label without the spaces at its ends, the value without the whitespace at its start
     * and its end while the trim switch is on, else as typed.
     */
    ChatContent.Secret toSend() {
        return new ChatContent.Secret(label.getText().strip(), valueToSend());
    }

    /** Whether the value as it goes is empty, after the trim while the switch is on: then nothing is sent. */
    BooleanBinding emptyProperty() {
        return empty;
    }

    /** Puts a secret as typed and the trim switch into the fields, the value masked; nothing takes the focus. */
    void set(ChatContent.Secret secret, boolean trimmed) {
        label.setText(secret.label());
        value.setValue(secret.value());
        trim.setSelected(trimmed);
        mask();
    }

    /** Masks the value again, as the eye turned off does, but nothing takes the focus; the label and the value stay. */
    void mask() {
        masking = true;
        try {
            eye.setSelected(false);
        } finally {
            masking = false;
        }
    }

    /** Empties the fields for the next secret, its trim switch off, its value masked. */
    void clear() {
        set(new ChatContent.Secret("", ""), false);
    }

    private String valueToSend() {
        return trim.isSelected() ? value.getValue().strip() : value.getValue();
    }
}
