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
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.font.MonospaceFont;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The input under the conversation: the strip of the files the reader attached ({@link AttachmentStrip}), shown while a
 * file is attached; a text area in which Enter sends and Shift+Enter makes a new line; under it the line that says
 * <i>Sending ...</i> while the host's stage runs, or why the text was not sent; and a row of the switch <i>Text</i> /
 * <i>Code</i> / <i>Secret</i>, the choice of the code's language while the switch is on <i>Code</i>, the trim switch
 * while it is on <i>Secret</i>, the hint that tells the keys, the paperclip and the send button.
 *
 * <p>In <i>Secret</i>, offered while the view's {@code onSendSecret} is set, a {@link SecretInput}, the secret's label,
 * one line, and its value, masked, with the eye beside it, takes the text area's place; Enter sends from both,
 * the label without the spaces at its ends, the value as typed or, with the trim switch on, without the whitespace at
 * its ends. A sent secret leaves the input on <i>Text</i>, the text area's text kept.
 *
 * <p>Sending hands the open room and the text to the view's {@code onSend}: a text as it is written, Markdown, code as
 * one fenced block in the chosen language. While the stage runs, the input is disabled and keeps the text; when the
 * stage completes the input clears and the switch goes back to <i>Text</i>, the language staying chosen; when it fails
 * the text stays and the line says why until the reader changes the text. The stage may complete on any thread: the
 * input takes its outcome onto the JavaFX application thread.
 *
 * <p>The files the reader attaches, by a drop or the paperclip ({@link #attach(Collection)}), wait in the strip and go
 * out when the reader sends: after a text, once its stage completed, all of them in one call of the view's
 * {@code onSendFiles}, the files attached when the reader sent in the order attached, and the strip lets them go; with
 * a blank text at once. While the stage runs the strip is disabled with the text; when it fails, the files stay with
 * the text. The send button is on while files wait, also with a blank text. Escape in the text area takes every
 * attached file back and keeps the text.
 *
 * <p>The text belongs to the open room: every room keeps its draft, the text, the switch, the secret's label, value and
 * trim switch, the attached files, a stage that runs and why a text was not sent, and another room opens with its own,
 * its secret masked. A stage's outcome goes to the draft of the room the text was sent in, so a text never moves to
 * another room, and its files go to that room. The language is the view's, for every room.
 */
final class ChatInput extends VBox {

    /** The empty lines at the start of a text, of spaces and tabs at most. */
    private static final Pattern LEADING_EMPTY_LINES = Pattern.compile("^(?:[ \t]*\r?\n)+");
    /** A run of backticks in a code, which a fence around the code must outnumber. */
    private static final Pattern BACKTICKS = Pattern.compile("`+");
    /** The fewest backticks of a fence. */
    private static final int FENCE_LENGTH = 3;
    /** The rows of text the input shows, also of a secret's value; a longer text scrolls inside it. */
    static final int ROWS = 3;
    /** How far the send button's cursor icon is turned, so that it points ahead as a paper plane. */
    private static final double PLANE_ANGLE = 45;
    private static final PseudoClass CODE = PseudoClass.getPseudoClass("code");
    private static final PseudoClass SECRET = PseudoClass.getPseudoClass("secret");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    /** The switch while it offers <i>Secret</i>, which then is its last button. */
    private static final PseudoClass WITH_SECRET = PseudoClass.getPseudoClass("with-secret");

    private final ChatView view;
    private final ChatTexts texts;
    /** The files attached to the shown room's draft, above the text. */
    private final AttachmentStrip strip;
    private final TextArea text = new TextArea();
    private final Label status = new Label();
    private final ToggleGroup modes = new ToggleGroup();
    private final ToggleButton textMode = new ToggleButton();
    private final ToggleButton codeMode = new ToggleButton();
    private final ToggleButton secretMode = new ToggleButton();
    /** The switch's button of each mode. */
    private final Map<Mode, ToggleButton> modeButtons = new EnumMap<>(Map.of(Mode.TEXT, textMode, Mode.CODE, codeMode,
            Mode.SECRET, secretMode));
    /** The secret's label, value, eye and trim switch, in the text area's place in <i>Secret</i>. */
    private final SecretInput secretInput;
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
        strip = new AttachmentStrip(texts, view.groupTileLimitProperty(), text::requestFocus);
        strip.disableProperty().bind(off);
        text.getStyleClass().add("chat-input-text");
        text.setWrapText(true);
        text.setPrefRowCount(ROWS);
        text.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        text.disableProperty().bind(off);
        text.textProperty().addListener((observable, before, now) -> failure.set(null));
        text.visibleProperty().bind(secretMode.selectedProperty().not());
        text.managedProperty().bind(text.visibleProperty());
        secretInput = new SecretInput(texts, roomTitle, this::keyPressed, () -> failure.set(null));
        secretInput.visibleProperty().bind(secretMode.selectedProperty());
        secretInput.managedProperty().bind(secretInput.visibleProperty());
        secretInput.disableProperty().bind(off);
        getChildren().addAll(strip, text, secretInput, status(), tools());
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
            drafts.put(shown, new Draft(text.getText(), mode(), secretInput.typed(), secretInput.isTrimmed(),
                    List.copyOf(strip.files()), strip.isUnfolded(), sending.get(), failure.get()));
        }
        shown = room;
        Draft draft = room == null ? null : drafts.remove(room);
        restoring = true;
        try {
            Draft restored = draft != null ? draft : Draft.EMPTY;
            text.setText(restored.text());
            secretInput.set(restored.secret(), restored.trim());
            strip.setAll(restored.files(), restored.unfolded());
            boolean offered = restored.mode() != Mode.SECRET || view.getOnSendSecret() != null;
            modeButtons.get(offered ? restored.mode() : Mode.TEXT).setSelected(true);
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
     * Masks the secret's value again if its eye is on, as a room's draft is masked when the room opens: the label, the
     * value and the focus stay.
     */
    void maskSecret() {
        secretInput.mask();
    }

    /**
     * Attaches files to the shown room's draft: they wait in the strip above the text, after those attached already, a
     * file attached already skipped, until the reader sends. The way every source of files attaches.
     */
    void attach(Collection<Path> files) {
        strip.add(files);
    }

    /**
     * Gives the text area the keyboard focus, as when the search closes, or the secret's value in <i>Secret</i>.
     *
     * @return whether it could take it: not while the input is hidden or disabled
     */
    boolean focusText() {
        TextArea field = secretMode.isSelected() ? secretInput.valueField() : text;
        if (!isVisible() || field.isDisabled()) {
            return false;
        }
        field.requestFocus();
        return true;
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
     * The row under the text: the switch <i>Text</i> / <i>Code</i> / <i>Secret</i>, the choice of the language while
     * the switch is on <i>Code</i> or the trim switch while it is on <i>Secret</i>, the hint, the paperclip and the send
     * button at the row's end; in a narrow chat the hint hides, then the switch shows its icons only ({@link
     * InputTools}).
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
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox trimSwitch = secretInput.trimSwitch();
        trimSwitch.visibleProperty().bind(secretMode.selectedProperty());
        trimSwitch.managedProperty().bind(trimSwitch.visibleProperty());
        HBox tools = new InputTools(hint, List.of(textMode, codeMode, secretMode), modeSwitch(), language, trimSwitch,
                hint, paperclip(), grow, sendButton());
        tools.getStyleClass().add("chat-input-tools");
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.disableProperty().bind(off);
        return tools;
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
     * something to send: a text with {@code onSend}, or with a blank text attached files with {@code onSendFiles}.
     */
    private Button sendButton() {
        // The paper plane: the filled cursor turned to point ahead, as the prototype's.
        FontIcon plane = ChatFx.iconButton(sendButton, "chat-send", BootstrapIcons.CURSOR_FILL,
                texts.sendTextProperty());
        plane.setRotate(PLANE_ANGLE);
        plane.getStyleClass().add("chat-send-icon");
        sendButton.disableProperty().bind(Bindings.createBooleanBinding(() -> secretMode.isSelected()
                        ? view.getOnSendSecret() == null || secretInput.emptyProperty().get()
                        : trimmed(text.getText()).isEmpty()
                                ? strip.files().isEmpty() || view.getOnSendFiles() == null
                                : view.getOnSend() == null,
                secretMode.selectedProperty(), view.onSendSecretProperty(), view.onSendProperty(),
                view.onSendFilesProperty(), text.textProperty(), secretInput.emptyProperty(), strip.files()));
        sendButton.setOnAction(event -> send());
        return sendButton;
    }

    /**
     * The paperclip, which chooses files to attach, or opens the menu of the view's further sources of files: an icon
     * button out of the tab order, off without the view's {@code onSendFiles}, and with the row while the input is off.
     * The input's text stays as it is.
     */
    private Button paperclip() {
        Button paperclip = new Button();
        ChatFx.iconButton(paperclip, "chat-attach", BootstrapIcons.PAPERCLIP, texts.sendFilesTextProperty())
                .getStyleClass().add("chat-attach-icon");
        paperclip.disableProperty().bind(view.onSendFilesProperty().isNull());
        paperclip.setOnAction(event -> view.fileSending().paperclip(paperclip));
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
            (secret ? secretInput.labelField() : text).requestFocus();
        }
    }

    /** The mode the switch is on. */
    private Mode mode() {
        for (Map.Entry<Mode, ToggleButton> button : modeButtons.entrySet()) {
            if (button.getValue().isSelected()) {
                return button.getKey();
            }
        }
        return Mode.TEXT;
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
     * and nothing in the secret's label; the fields' own Enter never runs. Escape in the text area takes every attached
     * file back and keeps the text; without attached files it goes on.
     */
    private void keyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE && event.getSource() == text && !strip.files().isEmpty()
                && !event.isShiftDown() && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown()) {
            event.consume();
            strip.files().clear();
            return;
        }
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
     * reader's will arrive; the attached files follow once the text's stage completed. A blank text sends the attached
     * files at once. Nothing goes while a sent text's stage runs or while the reader {@linkplain ChatView#maySend() may
     * not send} into the room, and a text not while no handler is set.
     */
    private void send() {
        if (secretMode.isSelected()) {
            sendSecret();
            return;
        }
        BiFunction<ChatRoom, String, CompletionStage<?>> handler = view.getOnSend();
        ChatRoom room = shown;
        String written = trimmed(text.getText());
        List<Path> files = List.copyOf(strip.files());
        if (sending.get() || !view.maySend().get() || room == null) {
            return;
        }
        if (written.isEmpty()) {
            sendFiles(room, files);
            return;
        }
        if (handler == null) {
            return;
        }
        Mode mode = mode();
        String markdown = mode == Mode.CODE ? fenced(written, language.getValue()) : written;
        hand(room, mode, files,
                () -> Objects.requireNonNull(handler.apply(room, markdown), "onSend returned no stage"));
    }

    /**
     * Hands the files attached when the reader sent to the view's {@code onSendFiles}, in one call, for the room their
     * draft belongs to: the shown room's leave the strip and the list shows its newest row, where their cards stand;
     * another room's leave its draft. Nothing without files or without the handler: the files then stay.
     */
    private void sendFiles(ChatRoom room, List<Path> files) {
        BiConsumer<ChatRoom, List<Path>> handler = view.getOnSendFiles();
        if (files.isEmpty() || handler == null) {
            return;
        }
        if (room == shown) {
            strip.sent(files);
        } else {
            Draft draft = drafts.get(room);
            if (draft != null) {
                drafts.put(room, draft.without(files));
            }
        }
        handler.accept(room, files);
        if (room == shown) {
            view.followNewestAgain();
        }
    }

    /**
     * Sends the secret to the open room through the view's {@code onSendSecret}: the label without the spaces at its
     * ends, the value as it goes. An empty value, after the trim while the switch is on, and every secret while no
     * handler is set, while a stage runs or while the reader may not send, goes nowhere.
     */
    private void sendSecret() {
        BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>> handler = view.getOnSendSecret();
        ChatRoom room = shown;
        ChatContent.Secret secret = secretInput.toSend();
        if (sending.get() || !view.maySend().get() || handler == null || room == null || secret.value().isEmpty()) {
            return;
        }
        hand(room, Mode.SECRET, List.of(),
                () -> Objects.requireNonNull(handler.apply(room, secret), "onSendSecret returned no stage"));
    }

    /**
     * Hands what the input sends in a mode to the host: says <i>Sending ...</i>, shows the newest message, where the
     * reader's will arrive, and takes the stage's outcome; a handler that throws, or returns no stage, fails the send.
     *
     * @param files the files attached when the reader sent, which follow a text once its stage completed
     */
    private void hand(ChatRoom room, Mode sent, List<Path> files, Supplier<CompletionStage<?>> handler) {
        failure.set(null);
        sending.set(true);
        view.followNewestAgain();
        CompletionStage<?> stage;
        try {
            stage = handler.get();
        } catch (RuntimeException thrown) {
            done(room, sent, files, thrown);
            return;
        }
        stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> done(room, sent, files, thrown)));
    }

    /**
     * Takes the outcome of the host's stage for the room the text or the secret was sent in: after a success the input
     * on <i>Text</i>, without the text sent, or without the secret's label and value, its trim switch off, the newest
     * message in sight, and then the files attached when the reader sent handed to {@code onSendFiles}; after a failure
     * what was sent and the reason, the files kept; in the room's draft while another room is shown.
     */
    private void done(ChatRoom room, Mode sent, List<Path> files, Throwable thrown) {
        if (room != shown) {
            Draft draft = drafts.get(room);
            if (draft != null) {
                drafts.put(room, thrown != null ? draft.failed(reason(thrown)) : draft.sent(sent));
                if (thrown == null) {
                    sendFiles(room, files);
                }
            }
            return;
        }
        sending.set(false);
        if (thrown == null) {
            if (sent == Mode.SECRET) {
                secretInput.clear();
            } else {
                text.clear();
            }
            textMode.setSelected(true);
            view.followNewestAgain();
            sendFiles(room, files);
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
     * whether its trim switch is on, the attached files in the order attached and whether their strip is unfolded,
     * whether the stage of what was sent runs, and why it was not sent, null for no reason. The secret keeps its value
     * out of the draft's text.
     */
    private record Draft(String text, Mode mode, ChatContent.Secret secret, boolean trim, List<Path> files,
                         boolean unfolded, boolean sending, String failure) {

        /** The draft of a room the reader has not written in. */
        static final Draft EMPTY = new Draft("", Mode.TEXT, new ChatContent.Secret("", ""), false, List.of(), false,
                false, null);

        /**
         * The draft after what it held in a mode was sent, its text or its secret: without it, on <i>Text</i>; the
         * files stay until they are sent themselves.
         */
        Draft sent(Mode sent) {
            return sent == Mode.SECRET ? new Draft(text, Mode.TEXT, EMPTY.secret(), false, files, unfolded, false, null)
                    : new Draft("", Mode.TEXT, secret, trim, files, unfolded, false, null);
        }

        /** The draft after its send failed for a reason: all of it kept. */
        Draft failed(String reason) {
            return new Draft(text, mode, secret, trim, files, unfolded, false, reason);
        }

        /** The draft after some of its files were sent: without them, its strip folded. */
        Draft without(Collection<Path> sent) {
            List<Path> left = new ArrayList<>(files);
            left.removeAll(sent);
            return new Draft(text, mode, secret, trim, List.copyOf(left), false, sending, failure);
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
