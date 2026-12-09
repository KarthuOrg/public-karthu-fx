package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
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

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The input under the conversation: a text area in which Enter sends and Shift+Enter makes a new line; under it the
 * line that says <i>Sending ...</i> while the host's stage runs, or why the text was not sent; and a row of the switch
 * <i>Text</i> / <i>Code</i>, the choice of the code's language while the switch is on <i>Code</i>, the hint that tells
 * the keys and the send button.
 *
 * <p>Sending hands the open room and the text to the view's {@code onSend}: a text as it is written, Markdown, code as
 * one fenced block in the chosen language. While the stage runs, the input is disabled and keeps the text; when the
 * stage completes the input clears and the switch goes back to <i>Text</i>, the language staying chosen; when it fails
 * the text stays and the line says why until the reader changes the text. The stage may complete on any thread: the
 * input takes its outcome onto the JavaFX application thread.
 *
 * <p>The text belongs to the open room: every room keeps its draft, the text, the switch, a stage that runs and why a
 * text was not sent, and another room opens with its own. A stage's outcome goes to the draft of the room the text was
 * sent in, so a text never moves to another room. The language is the view's, for every room.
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
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    private final ChatView view;
    private final ChatTexts texts;
    private final TextArea text = new TextArea();
    private final Label status = new Label();
    private final ToggleGroup modes = new ToggleGroup();
    private final ToggleButton textMode = new ToggleButton();
    private final ToggleButton codeMode = new ToggleButton();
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
        this.texts = view.getModel().getTexts();
        off = sending.or(view.getModel().connectedProperty().not());
        getStyleClass().add("chat-input");
        text.getStyleClass().add("chat-input-text");
        text.setWrapText(true);
        text.setPrefRowCount(ROWS);
        text.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        text.disableProperty().bind(off);
        text.textProperty().addListener((observable, before, now) -> failure.set(null));
        getChildren().addAll(text, status(), tools());
        text.promptTextProperty().bind(Bindings.createStringBinding(this::prompt, roomTitle,
                codeMode.selectedProperty(), language.valueProperty(), texts.textPromptTextProperty(),
                texts.codePromptTextProperty()));
        codeMode.selectedProperty().addListener((observable, before, now) -> modeChanged());
    }

    /**
     * Shows the input for another room, or none, which hides it: the prompt names the room, and the input keeps the
     * draft of the room shown before and shows the room's own.
     */
    void show(ChatRoom room) {
        if (shown != null) {
            drafts.put(shown, new Draft(text.getText(), codeMode.isSelected(), sending.get(), failure.get()));
        }
        shown = room;
        Draft draft = room == null ? null : drafts.remove(room);
        restoring = true;
        try {
            Draft restored = draft != null ? draft : Draft.EMPTY;
            text.setText(restored.text());
            (restored.code() ? codeMode : textMode).setSelected(true);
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
     * Gives the text area the keyboard focus, as when the search closes.
     *
     * @return whether it could take it: not while the input is hidden or disabled
     */
    boolean focusText() {
        if (!isVisible() || text.isDisabled()) {
            return false;
        }
        text.requestFocus();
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
        hint.textProperty().bind(texts.sendHintTextProperty());
        hint.setMinWidth(0);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox tools = new HBox(modeSwitch(), language, hint, paperclip(), grow, sendButton());
        tools.getStyleClass().add("chat-input-tools");
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.disableProperty().bind(off);
        return tools;
    }

    /** The switch <i>Text</i> / <i>Code</i>: two joined buttons of which always one is chosen, <i>Text</i> first. */
    private HBox modeSwitch() {
        textMode.getStyleClass().add("chat-mode-text");
        textMode.textProperty().bind(texts.textModeTextProperty());
        textMode.setGraphic(FontIcon.of(BootstrapIcons.FONTS));
        textMode.setToggleGroup(modes);
        codeMode.getStyleClass().add("chat-mode-code");
        codeMode.textProperty().bind(texts.codeModeTextProperty());
        codeMode.setGraphic(FontIcon.of(BootstrapIcons.CODE_SLASH));
        codeMode.setToggleGroup(modes);
        textMode.setSelected(true);
        modes.selectedToggleProperty().addListener((observable, before, now) -> {
            if (now == null) {
                // A switch always has one side chosen: a click on the chosen side keeps it.
                before.setSelected(true);
            }
        });
        HBox modeSwitch = new HBox(textMode, codeMode);
        modeSwitch.getStyleClass().add("chat-mode");
        modeSwitch.setAlignment(Pos.CENTER_LEFT);
        return modeSwitch;
    }

    /** The send button: the paper plane, as an icon button out of the tab order, off without a handler or a text. */
    private Button sendButton() {
        // The paper plane: the filled cursor turned to point ahead, as the prototype's.
        FontIcon plane = FontIcon.of(BootstrapIcons.CURSOR_FILL);
        plane.setRotate(PLANE_ANGLE);
        plane.getStyleClass().add("chat-send-icon");
        sendButton.setGraphic(plane);
        sendButton.getStyleClass().addAll("icon-button", "chat-send");
        sendButton.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.sendTextProperty());
        sendButton.setTooltip(tooltip);
        sendButton.accessibleTextProperty().bind(texts.sendTextProperty());
        sendButton.disableProperty().bind(view.onSendProperty().isNull()
                .or(Bindings.createBooleanBinding(() -> trimmed(text.getText()).isEmpty(), text.textProperty())));
        sendButton.setOnAction(event -> send());
        return sendButton;
    }

    /**
     * The paperclip, which chooses files to send: an icon button out of the tab order, off without the view's
     * {@code onSendFiles}, and with the row while the input is off. The input's text stays as it is.
     */
    private Button paperclip() {
        Button paperclip = new Button();
        FontIcon icon = FontIcon.of(BootstrapIcons.PAPERCLIP);
        icon.getStyleClass().add("chat-attach-icon");
        paperclip.setGraphic(icon);
        paperclip.getStyleClass().addAll("icon-button", "chat-attach");
        paperclip.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.sendFilesTextProperty());
        paperclip.setTooltip(tooltip);
        paperclip.accessibleTextProperty().bind(texts.sendFilesTextProperty());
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
     * Writes code in the font of code, a text in the input's own, and gives the text area the focus again unless the
     * switch follows a room's draft.
     */
    private void modeChanged() {
        boolean code = codeMode.isSelected();
        pseudoClassStateChanged(CODE, code);
        // The family only: the text keeps the size the theme gives it.
        text.setStyle(code ? MonospaceFont.style() : "");
        if (!restoring) {
            text.requestFocus();
        }
    }

    /** Keeps a language chosen: the first of the view's languages when the chosen one is not among them, or none. */
    private void keepALanguage() {
        List<String> languages = view.getCodeLanguages();
        if (!languages.contains(language.getValue())) {
            language.setValue(languages.isEmpty() ? null : languages.getFirst());
        }
    }

    /** Enter sends, Shift+Enter makes a new line in place of the selection; the text area's own Enter never runs. */
    private void keyPressed(KeyEvent event) {
        if (event.getCode() != KeyCode.ENTER) {
            return;
        }
        event.consume();
        if (event.isShiftDown()) {
            text.replaceSelection("\n");
        } else {
            send();
        }
    }

    /**
     * Sends the input's text to the open room through the view's send handler, and shows the newest message, where the
     * reader's will arrive. A blank text, and every text while no handler is set, goes nowhere.
     */
    private void send() {
        BiFunction<ChatRoom, String, CompletionStage<?>> handler = view.getOnSend();
        ChatRoom room = shown;
        String written = trimmed(text.getText());
        if (off.get() || handler == null || room == null || written.isEmpty()) {
            return;
        }
        String markdown = codeMode.isSelected() ? fenced(written, language.getValue()) : written;
        failure.set(null);
        sending.set(true);
        view.followNewestAgain();
        CompletionStage<?> stage;
        try {
            stage = Objects.requireNonNull(handler.apply(room, markdown), "onSend returned no stage");
        } catch (RuntimeException thrown) {
            done(room, thrown);
            return;
        }
        stage.whenComplete((result, thrown) -> onFxThread(() -> done(room, thrown)));
    }

    /**
     * Takes the outcome of the host's stage for the room the text was sent in: an empty input on <i>Text</i> and the
     * newest message in sight after a success, the text and the reason after a failure; in the room's draft while
     * another room is shown.
     */
    private void done(ChatRoom room, Throwable thrown) {
        if (room != shown) {
            Draft draft = drafts.get(room);
            if (draft != null) {
                drafts.put(room, thrown == null ? Draft.EMPTY
                        : new Draft(draft.text(), draft.code(), false, reason(thrown)));
            }
            return;
        }
        sending.set(false);
        if (thrown == null) {
            text.clear();
            textMode.setSelected(true);
            view.followNewestAgain();
        } else {
            failure.set(reason(thrown));
        }
        text.requestFocus();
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

    /** Runs the action on the JavaFX application thread: at once when it is the current one, else later. */
    private static void onFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    /**
     * A room's draft while another room is shown: the text, whether the switch is on <i>Code</i>, whether the stage of
     * the text sent runs, and why the text was not sent, null for no reason.
     */
    private record Draft(String text, boolean code, boolean sending, String failure) {

        /** The draft of a room the reader has not written in. */
        static final Draft EMPTY = new Draft("", false, false, null);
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
