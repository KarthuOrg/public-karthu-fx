package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.font.MonospaceFont;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The input under the conversation: a text area in which Enter sends and Shift+Enter makes a new line; under it the
 * line that says <i>Sending ...</i> while the host's stage runs, or why the text was not sent; and a row of the switch
 * <i>Text</i> / <i>Code</i> / <i>Secret</i>, the choice of the code's language while the switch is on <i>Code</i>, the
 * trim switch while it is on <i>Secret</i>, the hint that tells the keys and the send button.
 *
 * <p>In <i>Secret</i>, offered while the view's {@code onSendSecret} is set, the secret's label, one line, and its
 * value in a {@link SecretField}, masked, with the eye beside it, take the text area's place; Enter sends from both,
 * the label without the spaces at its ends, the value as typed or, with the trim switch on, without the whitespace at
 * its ends. A sent secret leaves the input on <i>Text</i>, the text area's text kept.
 *
 * <p>Sending hands the open room and the text to the view's {@code onSend}: a text as it is written, Markdown, code as
 * one fenced block in the chosen language. While the stage runs, the input is disabled and keeps the text; when the
 * stage completes the input clears and the switch goes back to <i>Text</i>, the language staying chosen; when it fails
 * the text stays and the line says why until the reader changes the text. The stage may complete on any thread: the
 * input takes its outcome onto the JavaFX application thread.
 *
 * <p>The text belongs to the open room: every room keeps its draft, the text, the switch, the secret's label, value and
 * trim switch, a stage that runs and why a text was not sent, and another room opens with its own, its secret masked. A
 * stage's outcome goes to the draft of the room the text was sent in, so a text never moves to another room. The
 * language is the view's, for every room.
 */
final class ChatInput extends VBox {

    /** The empty lines at the start of a text, of spaces and tabs at most. */
    private static final Pattern LEADING_EMPTY_LINES = Pattern.compile("^(?:[ \t]*\r?\n)+");
    /** A run of backticks in a code, which a fence around the code must outnumber. */
    private static final Pattern BACKTICKS = Pattern.compile("`+");
    /** The fewest backticks of a fence. */
    private static final int FENCE_LENGTH = 3;
    /** The rows of text the input shows; a longer text scrolls inside it. */
    private static final int ROWS = 3;
    /** How far the send button's cursor icon is turned, so that it points ahead as a paper plane. */
    private static final double PLANE_ANGLE = 45;
    private static final PseudoClass CODE = PseudoClass.getPseudoClass("code");
    private static final PseudoClass SECRET = PseudoClass.getPseudoClass("secret");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    /** The switch while it offers <i>Secret</i>, which then is its last button. */
    private static final PseudoClass WITH_SECRET = PseudoClass.getPseudoClass("with-secret");
    /** A line break in a label, which becomes a space: a label has one line. */
    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|[\r\n]");

    private final ChatView view;
    private final ChatTexts texts;
    private final TextArea text = new TextArea();
    private final Label status = new Label();
    private final ToggleGroup modes = new ToggleGroup();
    private final ToggleButton textMode = new ToggleButton();
    private final ToggleButton codeMode = new ToggleButton();
    private final ToggleButton secretMode = new ToggleButton();
    /** The secret's label, one line. */
    private final TextField label = new TextField();
    /** The secret's value, masked. */
    private final SecretField value = new SecretField();
    /** The eye, which shows the value's plain text while it is chosen. */
    private final ToggleButton eye = new ToggleButton();
    /** Whether a secret loses the whitespace at its start and its end on sending. */
    private final ToggleSwitch trim = new ToggleSwitch();
    private final ComboBox<String> language = new ComboBox<>();
    private final Label hint = new Label();
    private final Button sendButton = new Button();
    /** Chooses the first language again when the host takes the chosen one out of the view's languages. */
    private final ListChangeListener<String> languagesListener = change -> keepALanguage();
    /** The title of the open room, for the prompt. */
    private final StringProperty roomTitle = new SimpleStringProperty(this, "roomTitle", "");
    /** Whether the host's stage of a sent text runs. */
    private final BooleanProperty sending = new SimpleBooleanProperty(this, "sending");
    /** Why the last text was not sent, while the line says so; null otherwise. */
    private final StringProperty failure = new SimpleStringProperty(this, "failure");
    /** Whether the input is off, keeping its text: while the stage of a sent text runs, and without the connection. */
    private final BooleanBinding off;
    /** The drafts of the rooms the input showed, but for the shown room's, which the input's controls hold. */
    private final Map<ChatRoom, Draft> drafts = new WeakHashMap<>();
    /** The room whose draft the input shows; null while no room is open. */
    private ChatRoom shown;
    /** Whether the input puts a room's draft into its controls, which then take no focus. */
    private boolean restoring;

    ChatInput(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        off = sending.or(view.getModel().connectedProperty().not());
        getStyleClass().add("chat-input");
        text.getStyleClass().add("chat-input-text");
        text.setWrapText(true);
        text.setPrefRowCount(ROWS);
        text.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        text.disableProperty().bind(off);
        text.textProperty().addListener((observable, before, now) -> failure.set(null));
        text.visibleProperty().bind(secretMode.selectedProperty().not());
        text.managedProperty().bind(text.visibleProperty());
        getChildren().addAll(text, secretFields(), status(), tools());
        text.promptTextProperty().bind(Bindings.createStringBinding(this::prompt, roomTitle,
                codeMode.selectedProperty(), language.valueProperty(), texts.textPromptTextProperty(),
                texts.codePromptTextProperty()));
        codeMode.selectedProperty().addListener((observable, before, now) -> modeChanged());
        secretMode.selectedProperty().addListener((observable, before, now) -> modeChanged());
        view.onSendSecretProperty().addListener((observable, before, now) -> {
            if (now == null && secretMode.isSelected()) {
                textMode.setSelected(true);
            }
        });
    }

    /**
     * Shows the input for another room, or none, which hides it: the prompt names the room, and the input keeps the
     * draft of the room shown before and shows the room's own.
     */
    void show(ChatRoom room) {
        if (shown != null) {
            drafts.put(shown, new Draft(text.getText(), mode(), new ChatContent.Secret(label.getText(),
                    value.getValue()), trim.isSelected(), sending.get(), failure.get()));
        }
        shown = room;
        Draft draft = room == null ? null : drafts.remove(room);
        restoring = true;
        try {
            Draft restored = draft != null ? draft : Draft.EMPTY;
            text.setText(restored.text());
            label.setText(restored.secret().label());
            value.setValue(restored.secret().value());
            trim.setSelected(restored.trim());
            eye.setSelected(false);
            boolean secret = restored.mode() == Mode.SECRET && view.getOnSendSecret() != null;
            (secret ? secretMode : restored.mode() == Mode.CODE ? codeMode : textMode).setSelected(true);
            sending.set(restored.sending());
            failure.set(restored.failure());
        } finally {
            restoring = false;
        }
        setVisible(room != null);
        setManaged(room != null);
        roomTitle.unbind();
        if (room == null) {
            roomTitle.set("");
        } else {
            roomTitle.bind(room.titleProperty());
        }
    }

    /**
     * Gives the text area the keyboard focus, as when the search closes, or the secret's value in <i>Secret</i>.
     *
     * @return whether it could take it: not while the input is hidden or disabled
     */
    boolean focusText() {
        TextArea field = secretMode.isSelected() ? value : text;
        if (!isVisible() || field.isDisabled()) {
            return false;
        }
        field.requestFocus();
        return true;
    }

    /**
     * The secret's fields, shown in <i>Secret</i> in the text area's place: the label, a line that keeps no line break,
     * and the masked value beside the eye. Enter sends from both, Shift+Enter makes a new line in the value.
     */
    private VBox secretFields() {
        label.getStyleClass().add("chat-secret-label");
        label.setTextFormatter(new TextFormatter<String>(change -> {
            change.setText(LINE_BREAK.matcher(change.getText()).replaceAll(" "));
            return change;
        }));
        label.promptTextProperty().bind(texts.secretLabelPromptTextProperty());
        label.accessibleTextProperty().bind(texts.secretLabelPromptTextProperty());
        label.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        label.textProperty().addListener((observable, before, now) -> failure.set(null));
        // The font of code, as the card shows the value: the family only, the size the theme's.
        value.setStyle(MonospaceFont.style());
        value.setWrapText(true);
        value.setPrefRowCount(ROWS);
        value.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        value.revisionProperty().addListener((observable, before, now) -> failure.set(null));
        ObservableValue<String> valuePrompt = Bindings.createStringBinding(
                () -> ChatFormat.fill(texts.getSecretPromptText(), roomTitle.get()), roomTitle,
                texts.secretPromptTextProperty());
        value.promptTextProperty().bind(valuePrompt);
        value.accessibleTextProperty().bind(valuePrompt);
        value.maskedProperty().bind(eye.selectedProperty().not());
        HBox.setHgrow(value, Priority.ALWAYS);
        FontIcon eyeIcon = FontIcon.of(BootstrapIcons.EYE);
        eye.setGraphic(eyeIcon);
        eye.getStyleClass().addAll("icon-button", "chat-secret-eye");
        eye.setFocusTraversable(false);
        ObservableValue<String> eyeText = Bindings.createStringBinding(() -> eye.isSelected()
                        ? texts.getHideSecretValueText() : texts.getShowSecretValueText(), eye.selectedProperty(),
                texts.showSecretValueTextProperty(), texts.hideSecretValueTextProperty());
        Tooltip eyeTooltip = new Tooltip();
        eyeTooltip.textProperty().bind(eyeText);
        eye.setTooltip(eyeTooltip);
        eye.accessibleTextProperty().bind(eyeText);
        eye.selectedProperty().addListener((observable, before, now) -> {
            eyeIcon.setIconCode(now ? BootstrapIcons.EYE_SLASH : BootstrapIcons.EYE);
            if (!restoring) {
                value.requestFocus();
            }
        });
        HBox valueRow = new HBox(value, eye);
        valueRow.getStyleClass().add("chat-secret-value-row");
        valueRow.setAlignment(Pos.TOP_LEFT);
        VBox fields = new VBox(label, valueRow);
        fields.getStyleClass().add("chat-secret-input");
        fields.visibleProperty().bind(secretMode.selectedProperty());
        fields.managedProperty().bind(fields.visibleProperty());
        fields.disableProperty().bind(off);
        return fields;
    }

    /** The line under the text: <i>Sending ...</i> while the stage runs, why the text was not sent after a failure. */
    private Label status() {
        status.getStyleClass().add("chat-input-status");
        status.setWrapText(true);
        status.textProperty().bind(Bindings.createStringBinding(
                () -> sending.get() ? texts.getSendingText() : ChatFormat.fill(texts.getNotSentText(), failure.get()),
                sending, failure, texts.sendingTextProperty(), texts.notSentTextProperty()));
        status.visibleProperty().bind(sending.or(failure.isNotNull()));
        status.managedProperty().bind(status.visibleProperty());
        failure.addListener((observable, before, now) -> status.pseudoClassStateChanged(FAILED, now != null));
        return status;
    }

    /**
     * The row under the text: the switch <i>Text</i> / <i>Code</i>, the choice of the language while the switch is on
     * <i>Code</i>, the hint and the send button at the row's end.
     */
    private HBox tools() {
        language.getStyleClass().add("chat-language");
        ObservableList<String> languages = view.getCodeLanguages();
        language.setItems(languages);
        languages.addListener(new WeakListChangeListener<>(languagesListener));
        keepALanguage();
        language.visibleProperty().bind(codeMode.selectedProperty());
        language.managedProperty().bind(language.visibleProperty());
        Tooltip languageTooltip = new Tooltip();
        languageTooltip.textProperty().bind(texts.codeLanguageTextProperty());
        language.setTooltip(languageTooltip);
        language.accessibleTextProperty().bind(texts.codeLanguageTextProperty());
        language.valueProperty().addListener((observable, before, now) -> text.requestFocus());
        hint.getStyleClass().add("chat-input-hint");
        ObservableValue<String> sendKey = view.keyText(OwnKey.SEND);
        ObservableValue<String> newLineKey = view.keyText(OwnKey.NEW_LINE);
        // The keys put in; no hint while one of them has no text.
        hint.textProperty().bind(Bindings.createStringBinding(() -> sendKey.getValue().isEmpty()
                        || newLineKey.getValue().isEmpty() ? ""
                        : ChatFormat.fill(texts.getSendHintText(), sendKey.getValue(), newLineKey.getValue()),
                texts.sendHintTextProperty(), sendKey, newLineKey));
        hint.setMinWidth(0);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox tools = new HBox(modeSwitch(), language, trimSwitch(), hint, paperclip(), grow, sendButton());
        tools.getStyleClass().add("chat-input-tools");
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.disableProperty().bind(off);
        return tools;
    }

    /**
     * The trim switch, shown in <i>Secret</i> where <i>Code</i> shows the language: whether the secret's value loses
     * the spaces and line breaks at its start and its end on sending, off for every new secret.
     */
    private HBox trimSwitch() {
        Label trimLabel = new Label();
        trimLabel.textProperty().bind(texts.trimSecretTextProperty());
        trimLabel.setLabelFor(trim);
        trimLabel.setOnMouseClicked(event -> trim.setSelected(!trim.isSelected()));
        trim.accessibleTextProperty().bind(texts.trimSecretTextProperty());
        HBox trimSwitch = new HBox(trim, trimLabel);
        trimSwitch.getStyleClass().add("chat-secret-trim");
        trimSwitch.setAlignment(Pos.CENTER_LEFT);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.trimSecretHintTextProperty());
        Tooltip.install(trimSwitch, tooltip);
        trimSwitch.visibleProperty().bind(secretMode.selectedProperty());
        trimSwitch.managedProperty().bind(trimSwitch.visibleProperty());
        return trimSwitch;
    }

    /**
     * The switch <i>Text</i> / <i>Code</i> / <i>Secret</i>: joined buttons of which always one is chosen, <i>Text</i>
     * first; <i>Secret</i> only while the view's {@code onSendSecret} is set.
     */
    private HBox modeSwitch() {
        textMode.getStyleClass().add("chat-mode-text");
        textMode.textProperty().bind(texts.textModeTextProperty());
        textMode.setGraphic(FontIcon.of(BootstrapIcons.FONTS));
        textMode.setToggleGroup(modes);
        codeMode.getStyleClass().add("chat-mode-code");
        codeMode.textProperty().bind(texts.codeModeTextProperty());
        codeMode.setGraphic(FontIcon.of(BootstrapIcons.CODE_SLASH));
        codeMode.setToggleGroup(modes);
        secretMode.getStyleClass().add("chat-mode-secret");
        secretMode.textProperty().bind(texts.secretModeTextProperty());
        secretMode.setGraphic(FontIcon.of(BootstrapIcons.KEY));
        secretMode.setToggleGroup(modes);
        secretMode.visibleProperty().bind(view.onSendSecretProperty().isNotNull());
        secretMode.managedProperty().bind(secretMode.visibleProperty());
        textMode.setSelected(true);
        modes.selectedToggleProperty().addListener((observable, before, now) -> {
            if (now == null) {
                // A switch always has one side chosen: a click on the chosen side keeps it.
                before.setSelected(true);
            }
        });
        HBox modeSwitch = new HBox(textMode, codeMode, secretMode);
        modeSwitch.getStyleClass().add("chat-mode");
        modeSwitch.pseudoClassStateChanged(WITH_SECRET, secretMode.isVisible());
        secretMode.visibleProperty().addListener(
                (observable, before, now) -> modeSwitch.pseudoClassStateChanged(WITH_SECRET, now));
        modeSwitch.setAlignment(Pos.CENTER_LEFT);
        return modeSwitch;
    }

    /**
     * The send button: the paper plane, as an icon button out of the tab order, off without the mode's handler or
     * something to send.
     */
    private Button sendButton() {
        // The paper plane: the filled cursor turned to point ahead, as the prototype's.
        FontIcon plane = ChatFx.iconButton(sendButton, "chat-send", BootstrapIcons.CURSOR_FILL,
                texts.sendTextProperty());
        plane.setRotate(PLANE_ANGLE);
        plane.getStyleClass().add("chat-send-icon");
        sendButton.disableProperty().bind(Bindings.createBooleanBinding(() -> secretMode.isSelected()
                        ? view.getOnSendSecret() == null || secretValue().isEmpty()
                        : view.getOnSend() == null || trimmed(text.getText()).isEmpty(),
                secretMode.selectedProperty(), view.onSendSecretProperty(), view.onSendProperty(),
                text.textProperty(), value.revisionProperty(), trim.selectedProperty()));
        sendButton.setOnAction(event -> send());
        return sendButton;
    }

    /**
     * The paperclip, which chooses files to send: an icon button out of the tab order, off without the view's
     * {@code onSendFiles}, and with the row while the input is off. The input's text stays as it is.
     */
    private Button paperclip() {
        Button paperclip = new Button();
        ChatFx.iconButton(paperclip, "chat-attach", BootstrapIcons.PAPERCLIP, texts.sendFilesTextProperty())
                .getStyleClass().add("chat-attach-icon");
        paperclip.disableProperty().bind(view.onSendFilesProperty().isNull());
        paperclip.setOnAction(event -> view.fileSending().choose());
        return paperclip;
    }

    /** What the empty input says: to whom the reader writes, and in Code in which language. */
    private String prompt() {
        return codeMode.isSelected()
                ? ChatFormat.fill(texts.getCodePromptText(), roomTitle.get(), language.getValue())
                : ChatFormat.fill(texts.getTextPromptText(), roomTitle.get());
    }

    /**
     * Writes code in the font of code, a text in the input's own, shows the secret's fields in <i>Secret</i>, and gives
     * the text area, or the secret's label, the focus again unless the switch follows a room's draft.
     */
    private void modeChanged() {
        boolean code = codeMode.isSelected();
        boolean secret = secretMode.isSelected();
        pseudoClassStateChanged(CODE, code);
        pseudoClassStateChanged(SECRET, secret);
        // The family only: the text keeps the size the theme gives it.
        text.setStyle(code ? MonospaceFont.style() : "");
        if (!restoring) {
            (secret ? label : text).requestFocus();
        }
    }

    /** The mode the switch is on. */
    private Mode mode() {
        return secretMode.isSelected() ? Mode.SECRET : codeMode.isSelected() ? Mode.CODE : Mode.TEXT;
    }

    /** The secret's value as it goes: without the whitespace at its start and its end while the trim switch is on. */
    private String secretValue() {
        return trim.isSelected() ? value.getValue().strip() : value.getValue();
    }

    /** Keeps a language chosen: the first of the view's languages when the chosen one is not among them, or none. */
    private void keepALanguage() {
        List<String> languages = view.getCodeLanguages();
        if (!languages.contains(language.getValue())) {
            language.setValue(languages.isEmpty() ? null : languages.getFirst());
        }
    }

    /**
     * Enter sends, Shift+Enter makes a new line in place of the selection, in the text area and in the secret's value,
     * and nothing in the secret's label; the fields' own Enter never runs.
     */
    private void keyPressed(KeyEvent event) {
        if (event.getCode() != KeyCode.ENTER) {
            return;
        }
        event.consume();
        if (!event.isShiftDown()) {
            send();
        } else if (event.getSource() instanceof TextArea area) {
            area.replaceSelection("\n");
        }
    }

    /**
     * Sends the input's text to the open room through the view's send handler, and shows the newest message, where the
     * reader's will arrive. A blank text, and every text while no handler is set, while a sent text's stage runs or
     * while the reader {@linkplain ChatView#maySend() may not send} into the room, goes nowhere.
     */
    private void send() {
        if (secretMode.isSelected()) {
            sendSecret();
            return;
        }
        BiFunction<ChatRoom, String, CompletionStage<?>> handler = view.getOnSend();
        ChatRoom room = shown;
        String written = trimmed(text.getText());
        if (sending.get() || !view.maySend().get() || handler == null || room == null || written.isEmpty()) {
            return;
        }
        String markdown = codeMode.isSelected() ? fenced(written, language.getValue()) : written;
        hand(room, false, () -> Objects.requireNonNull(handler.apply(room, markdown), "onSend returned no stage"));
    }

    /**
     * Sends the secret to the open room through the view's {@code onSendSecret}: the label without the spaces at its
     * ends, the value as it goes. An empty value, after the trim while the switch is on, and every secret while no
     * handler is set, while a stage runs or while the reader may not send, goes nowhere.
     */
    private void sendSecret() {
        BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>> handler = view.getOnSendSecret();
        ChatRoom room = shown;
        String written = secretValue();
        if (sending.get() || !view.maySend().get() || handler == null || room == null || written.isEmpty()) {
            return;
        }
        ChatContent.Secret secret = new ChatContent.Secret(label.getText().strip(), written);
        hand(room, true,
                () -> Objects.requireNonNull(handler.apply(room, secret), "onSendSecret returned no stage"));
    }

    /**
     * Hands what the input sends to the host: says <i>Sending ...</i>, shows the newest message, where the reader's
     * will arrive, and takes the stage's outcome; a handler that throws, or returns no stage, fails the send.
     */
    private void hand(ChatRoom room, boolean secret, Supplier<CompletionStage<?>> handler) {
        failure.set(null);
        sending.set(true);
        view.followNewestAgain();
        CompletionStage<?> stage;
        try {
            stage = handler.get();
        } catch (RuntimeException thrown) {
            done(room, secret, thrown);
            return;
        }
        stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> done(room, secret, thrown)));
    }

    /**
     * Takes the outcome of the host's stage for the room the text or the secret was sent in: after a success the input
     * on <i>Text</i>, without the text sent, or without the secret's label and value, its trim switch off, and the
     * newest message in sight; after a failure what was sent and the reason; in the room's draft while another room is
     * shown.
     */
    private void done(ChatRoom room, boolean secret, Throwable thrown) {
        if (room != shown) {
            Draft draft = drafts.get(room);
            if (draft != null) {
                drafts.put(room, thrown != null ? draft.failed(reason(thrown)) : draft.sent(secret));
            }
            return;
        }
        sending.set(false);
        if (thrown == null) {
            if (secret) {
                label.clear();
                value.setValue("");
                trim.setSelected(false);
                eye.setSelected(false);
            } else {
                text.clear();
            }
            textMode.setSelected(true);
            view.followNewestAgain();
        } else {
            failure.set(reason(thrown));
        }
        focusText();
    }

    /**
     * The reason a stage failed: the message of its exception, of the cause for the wrapper a stage hands on, else the
     * exception's simple class name.
     */
    private static String reason(Throwable thrown) {
        Throwable reason = thrown;
        while ((reason instanceof CompletionException || reason instanceof ExecutionException)
                && reason.getCause() != null) {
            reason = reason.getCause();
        }
        String message = reason.getMessage();
        return message == null || message.isBlank() ? reason.getClass().getSimpleName() : message;
    }

    /** The modes of the switch. */
    private enum Mode { TEXT, CODE, SECRET }

    /**
     * A room's draft while another room is shown, in memory only: the text, the mode, the secret's label and value,
     * whether its trim switch is on, whether the stage of what was sent runs, and why it was not sent, null for no
     * reason. The secret keeps its value out of the draft's text.
     */
    private record Draft(String text, Mode mode, ChatContent.Secret secret, boolean trim, boolean sending,
                         String failure) {

        /** The draft of a room the reader has not written in. */
        static final Draft EMPTY = new Draft("", Mode.TEXT, new ChatContent.Secret("", ""), false, false, null);

        /** The draft after its text, or its secret, was sent: without it, on <i>Text</i>. */
        Draft sent(boolean secretSent) {
            return secretSent ? new Draft(text, Mode.TEXT, EMPTY.secret(), false, false, null)
                    : new Draft("", Mode.TEXT, secret, trim, false, null);
        }

        /** The draft after its send failed for a reason: all of it kept. */
        Draft failed(String reason) {
            return new Draft(text, mode, secret, trim, false, reason);
        }
    }

    /**
     * The code as one fenced block in the language, named in lower case as a Markdown view looks it up; without a
     * language the fence names none. The fence has three backticks, or one more than the longest run of backticks in
     * the code, so that the code cannot end it.
     */
    static String fenced(String code, String language) {
        int longest = 0;
        Matcher backticks = BACKTICKS.matcher(code);
        while (backticks.find()) {
            longest = Math.max(longest, backticks.end() - backticks.start());
        }
        String fence = "`".repeat(Math.max(FENCE_LENGTH, longest + 1));
        String name = language == null ? "" : language.strip().toLowerCase(Locale.ROOT);
        return fence + name + "\n" + code + "\n" + fence;
    }

    /**
     * The text without its empty lines before and its spaces and lines after; the first line keeps its indent, which
     * means something in Markdown and in code.
     */
    static String trimmed(String text) {
        return LEADING_EMPTY_LINES.matcher(text.stripTrailing()).replaceFirst("");
    }
}
