package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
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
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.command.Command;
import org.karthu.fx.font.MonospaceFont;
import org.karthu.fx.markdown.emoji.Emoji;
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
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The input under the conversation: the strip of the files the reader attached ({@link AttachmentStrip}), shown while a
 * file is attached; a text area in which Enter sends and Shift+Enter makes a new line; under it the line that says
 * <i>Sending ...</i> while the host's stage runs, why the text was not sent, or what a paste left out or why it
 * attached nothing, which goes as the reader changes the text; and a row of the switch <i>Text</i> /
 * <i>Code</i> / <i>Secret</i>, the choice of the code's language while the switch is on <i>Code</i>, the trim switch
 * while it is on <i>Secret</i>, the hint that tells the keys, the paperclip, the smiley that opens the list of the
 * emojis ({@link EmojiPicker}) and the send button.
 *
 * <p>In <i>Secret</i>, offered while the view's {@code onSendSecret} is set, a {@link SecretInput}, the secret's label,
 * one line, and its value, masked, with the eye beside it, takes the text area's place; Enter sends from both,
 * the label without the spaces at its ends, the value as typed or, with the trim switch on, without the whitespace at
 * its ends. A sent secret leaves the input on <i>Text</i>, the text area's text kept. The attached files stay in
 * sight, their strip disabled, and wait: a secret goes alone, and the files go with the next send on <i>Text</i> or
 * <i>Code</i>.
 *
 * <p>Sending hands the open room and the text to the view's {@code onSend}: a text as it is written, Markdown, code as
 * one fenced block in the chosen language. While the stage runs, the input is disabled and keeps the text; when the
 * stage completes the input clears and the switch goes back to <i>Text</i>, the language staying chosen; when it fails
 * the text stays and the line says why until the reader changes the text. The stage may complete on any thread: the
 * input takes its outcome onto the JavaFX application thread.
 *
 * <p>The files the reader attaches, by a drop, the paperclip or a paste ({@link #attach(Collection)}), wait in the strip
 * and go out when the reader sends: after a text, once its stage completed, all of them in one call of the view's
 * {@code onSendFiles}, the files attached when the reader sent in the order attached, and the strip lets them go; with
 * a blank text at once. While the stage runs the strip is disabled with the text; when it fails, the files stay with
 * the text. The send button is on while files wait, also with a blank text. Escape in the text area takes every
 * attached file back and keeps the text.
 *
 * <p>The text area pastes from the view's clipboard by one rule, for Ctrl+V (Cmd+V on the Mac), Shift+Insert and the
 * <i>Paste</i> of its context menu, which takes the place of JavaFX's so that its <i>Paste</i> follows the rule too:
 * files win over text, since a file manager adds the paths of copied files as text, and are attached, the folders
 * among them left out and named in the line under the text, or with only folders the line says that only files can be
 * sent; text wins over an image, since an office program adds a picture of copied text, and replaces the selection;
 * an image alone is written as a PNG file ({@link PastedImages}) and attached once written, to the room it was pasted
 * in, or, when it cannot be written, that room's line says so. Ctrl+Shift+V pastes what the plain paste passed over,
 * the paths as text beside copied files, the image beside a text, and with one kind only what the plain paste takes.
 * Without the view's {@code onSendFiles} the clipboard counts as text only. A pasted image the reader takes back
 * before sending is deleted. The secret's value pastes by the same rule, a text as it always did, but files and an
 * image are not attached in <i>Secret</i>, and the line says so; nor are they while the reader may not send into the
 * room, as while it has a notice. The secret's label pastes plain text only, as a field of one line does, the paths
 * of copied files too.
 *
 * <p>The text belongs to the open room: every room keeps its draft, the text, the switch, the secret's label, value and
 * trim switch, the attached files, a stage that runs and what the line under the text says, and another room opens
 * with its own, its secret masked. A stage's outcome goes to the draft of the room the text was sent in, so a text
 * never moves to another room, and its files go to that room. The language is the view's, for every room.
 *
 * <p>A reply ({@link #reply(ChatMessage)}) shows in the {@link ReplyBar} above the input, which the view places there,
 * and the text area takes the focus. While it is open, a text, code or a secret goes to the view's {@code onReply}
 * with the original in place of {@code onSend} or {@code onSendSecret}, with the same stage; the reply goes with the
 * sent text once the stage completes and stays with it when it fails. Escape in the text area or the secret's fields,
 * or the bar's &times;, cancels it and keeps the text; that Escape does nothing else. The reply belongs to the room's
 * draft, as its text does, and goes when its original is deleted or the view's {@code onReply} is taken away, the
 * text staying.
 *
 * <p>The input tells the reader's typing ({@link ReaderTyping}) of every change the reader makes to the text, in the
 * text area or in the secret's label or value: a room's draft it puts back and the text it clears after a send are no
 * change of the reader's, another room stops the typing in the room before, and a send ends it.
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
    /** The text area, whose paste follows the input's rule ({@link #paste(TextInputControl, Runnable)}). */
    private final TextArea text = new TextArea() {

        @Override
        public void paste() {
            ChatInput.this.paste(this, super::paste);
        }
    };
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
    /** The smiley right of the paperclip, above which the list of the emojis opens. */
    private final Button emojiButton = new Button();
    /** Chooses the first language again when the host takes the chosen one out of the view's languages. */
    private final ListChangeListener<String> languagesListener = change -> keepALanguage();
    /** The title of the open room, for the prompt. */
    private final StringProperty roomTitle = new SimpleStringProperty(this, "roomTitle", "");
    /** Whether the host's stage of a sent text runs. */
    private final BooleanProperty sending = new SimpleBooleanProperty(this, "sending");
    /**
     * What the line under the text says while no stage runs: why the last text was not sent, or what a paste left out;
     * null for nothing.
     */
    private final ObjectProperty<Line> line = new SimpleObjectProperty<>(this, "line");
    /** Whether the input is off, keeping its text: while the stage of a sent text runs, and without the connection. */
    private final BooleanBinding off;
    /** The drafts of the rooms the input showed, but for the shown room's, which the input's controls hold. */
    private final Map<ChatRoom, Draft> drafts = new WeakHashMap<>();
    /** The room whose draft the input shows; null while no room is open. */
    private ChatRoom shown;
    /**
     * Whether the input changes its controls itself, as when it puts a room's draft into them or clears what was sent:
     * they then take no focus, and a change of the text is no typing of the reader's.
     */
    private boolean ownChange;
    /** Whether a field pastes for Ctrl+Shift+V, which takes what Ctrl+V passes over. */
    private boolean pastingOther;
    /** The reader's typing, which the input tells of every change of the text the reader makes. */
    private final ReaderTyping typing;
    /** The message the shown room's reply answers; null while no reply is open. */
    private final ObjectProperty<ChatMessage> reply = new SimpleObjectProperty<>(this, "reply");
    /** The bar above the input while a reply is open, which the view places. */
    private final ReplyBar replyBar;
    /** Watches whether the open reply's original is deleted, which closes the reply. */
    private final Watch replyWatch = new Watch(this::replyChanged);
    /** The list of the emojis above the smiley. */
    private final EmojiPicker emojiPicker;
    /** Whether the smiley could open the list: it shows and is on, in an input that shows. */
    private final BooleanBinding emojiPickerOffered;

    ChatInput(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        typing = new ReaderTyping(view);
        emojiPicker = new EmojiPicker(view, this::insertEmoji);
        off = sending.or(view.getModel().connectedProperty().not());
        getStyleClass().add("chat-input");
        strip = new AttachmentStrip(texts, view.groupTileLimitProperty(), text::requestFocus,
                view.pastedImages()::takenBack);
        strip.disableProperty().bind(off.or(secretMode.selectedProperty()));
        text.getStyleClass().add("chat-input-text");
        text.setWrapText(true);
        text.setPrefRowCount(ROWS);
        text.setContextMenu(textMenu());
        text.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        text.disableProperty().bind(off);
        text.textProperty().addListener((observable, before, now) -> edited());
        text.visibleProperty().bind(secretMode.selectedProperty().not());
        text.managedProperty().bind(text.visibleProperty());
        secretInput = new SecretInput(texts, roomTitle, this::keyPressed, this::edited, this::paste,
                (field, ownPaste) -> view.clipboard().pasteText(field, ownPaste));
        secretInput.visibleProperty().bind(secretMode.selectedProperty());
        secretInput.managedProperty().bind(secretInput.visibleProperty());
        secretInput.disableProperty().bind(off);
        getChildren().addAll(strip, text, secretInput, status(), tools());
        emojiPickerOffered = visibleProperty().and(emojiButton.visibleProperty())
                .and(emojiButton.disabledProperty().not());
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
        replyBar = new ReplyBar(view, this::cancelReply);
        replyBar.visibleProperty().bind(reply.isNotNull().and(visibleProperty()));
        replyBar.disableProperty().bind(off);
        reply.addListener((observable, before, now) -> {
            replyWatch.clear();
            if (now != null) {
                replyWatch.values(now.deletedAtProperty());
            }
            replyBar.show(now);
        });
        view.onReplyProperty().addListener((observable, before, now) -> {
            if (now == null) {
                reply.set(null);
                drafts.replaceAll((room, draft) -> draft.replying(null));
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
                    List.copyOf(strip.files()), strip.isUnfolded(), sending.get(), line.get(), reply.get()));
        }
        typing.stop();
        shown = room;
        Draft draft = room == null ? null : drafts.remove(room);
        ownChange = true;
        try {
            Draft restored = draft != null ? draft : Draft.EMPTY;
            text.setText(restored.text());
            secretInput.set(restored.secret(), restored.trim());
            strip.setAll(restored.files(), restored.unfolded());
            boolean offered = restored.mode() != Mode.SECRET || view.getOnSendSecret() != null;
            modeButtons.get(offered ? restored.mode() : Mode.TEXT).setSelected(true);
            sending.set(restored.sending());
            line.set(restored.line());
            ChatMessage original = restored.reply();
            reply.set(original == null || original.getDeletedAt() != null || view.getOnReply() == null ? null
                    : original);
        } finally {
            ownChange = false;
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
     * The list of the emojis the smiley opens. Package-private: the tests' seam, since the list shows as a popup only
     * in a shown window; it is no part of the API.
     */
    EmojiPicker emojiPicker() {
        return emojiPicker;
    }

    /**
     * Opens the list of the emojis above the smiley, or closes the open list, as a click on the smiley does: the view's
     * command <i>Insert emoji</i>.
     */
    void toggleEmojiPicker() {
        emojiPicker.toggle(emojiButton);
    }

    /**
     * Whether the smiley could open the list of the emojis now, which the view's command <i>Insert emoji</i> is enabled
     * by: while the input shows, so with a room open, on the tab <i>Chat</i> and without a notice in its place, and the
     * smiley shows, with the view's switch on, and is on, not on <i>Secret</i> nor while the input is off.
     */
    BooleanBinding emojiPickerOffered() {
        return emojiPickerOffered;
    }

    /**
     * Names the key of the view's command <i>Insert emoji</i> in the smiley's tooltip, <i>Emoji (Ctrl+Shift+E)</i>, as
     * the tabs' tooltips name theirs, following a change of the key and of the text; the text alone while the command
     * has no key. The accessible text stays the text.
     */
    void nameEmojiKey(Command command) {
        emojiButton.getTooltip().textProperty()
                .bind(ChatFx.withKey(texts.emojiTextProperty(), command.shortcutDisplayTextProperty()));
    }

    /** The bar above the input while a reply is open in the shown room, which the view places above the input. */
    ReplyBar replyBar() {
        return replyBar;
    }

    /**
     * Opens a reply to a message of the shown room, in place of a reply open already, and gives the text area the
     * focus. Nothing while the stage of what was sent runs: the draft waits for its outcome as it is.
     */
    void reply(ChatMessage original) {
        if (shown == null || sending.get()) {
            return;
        }
        reply.set(original);
        focusText();
    }

    /** Cancels the shown room's reply, as Escape and ✕ do: the text stays, and the text area keeps the focus. */
    private void cancelReply() {
        reply.set(null);
        focusText();
    }

    /** The open reply's original changed: once it is deleted, the reply goes and the text stays. */
    private void replyChanged() {
        ChatMessage original = reply.get();
        if (original != null && original.getDeletedAt() != null) {
            reply.set(null);
        }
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

    /**
     * Follows a change of the text, of the text area or of the secret's label or value: the line under the text goes,
     * and the reader's typing hears of it unless the input changed the text itself. Whether the text is blank, empty or
     * of white space only, is the mode's: in <i>Secret</i>, the label's and the value's together.
     */
    private void edited() {
        line.set(null);
        if (!ownChange) {
            typing.changed(shown, secretMode.isSelected() ? secretInput.nothingTyped() : text.getText().isBlank());
        }
    }

    /** Takes a note away from the line under the text, which keeps why a text was not sent. */
    private void clearNote() {
        if (line.get() != null && !line.get().failed()) {
            line.set(null);
        }
    }

    /**
     * The line under the text: <i>Sending ...</i> while the stage runs, why the text was not sent after a failure, in
     * the colour of a failure, or what a paste left out.
     */
    private Label status() {
        status.getStyleClass().add("chat-input-status");
        status.setWrapText(true);
        ObservableValue<String> said = line.flatMap(
                shown -> shown.text().apply(texts).map(text -> ChatFormat.fill(text, shown.value())));
        status.textProperty().bind(Bindings.createStringBinding(
                () -> sending.get() ? texts.getSendingText() : said.getValue(), sending, said,
                texts.sendingTextProperty()));
        status.visibleProperty().bind(sending.or(line.isNotNull()));
        status.managedProperty().bind(status.visibleProperty());
        line.addListener((observable, before, now) -> status.pseudoClassStateChanged(FAILED, now != null
                && now.failed()));
        return status;
    }

    /**
     * The text area's context menu in place of JavaFX's, whose <i>Paste</i> is off while the clipboard holds no text,
     * so that its <i>Paste</i> follows the input's rule as Ctrl+V does: <i>Undo</i>, <i>Redo</i>, <i>Cut</i>,
     * <i>Copy</i>, <i>Paste</i>, <i>Delete</i> and <i>Select all</i>, as JavaFX's has them, each enabled as it applies
     * when the menu opens, <i>Paste</i> while the clipboard holds something a paste takes.
     */
    private ContextMenu textMenu() {
        MenuItem undo = menuEntry("chat-input-undo", texts.inputUndoTextProperty(), text::undo);
        MenuItem redo = menuEntry("chat-input-redo", texts.inputRedoTextProperty(), text::redo);
        MenuItem cut = menuEntry("chat-input-cut", texts.inputCutTextProperty(), text::cut);
        MenuItem copy = menuEntry("chat-input-copy", texts.inputCopyTextProperty(), text::copy);
        MenuItem paste = menuEntry("chat-input-paste", texts.inputPasteTextProperty(), text::paste);
        MenuItem delete = menuEntry("chat-input-delete", texts.inputDeleteTextProperty(),
                () -> text.deleteText(text.getSelection()));
        MenuItem selectAll = menuEntry("chat-input-select-all", texts.inputSelectAllTextProperty(), text::selectAll);
        ContextMenu menu = new ContextMenu(undo, redo, cut, copy, paste, delete, new SeparatorMenuItem(), selectAll);
        menu.getStyleClass().add("chat-input-menu");
        menu.setOnShowing(event -> {
            boolean selected = text.getSelection().getLength() > 0;
            undo.setDisable(!text.isUndoable());
            redo.setDisable(!text.isRedoable());
            cut.setDisable(!selected);
            copy.setDisable(!selected);
            paste.setDisable(held().isEmpty());
            delete.setDisable(!selected);
        });
        return menu;
    }

    /** An entry of the text area's context menu, its text following one of the view's texts. */
    private static MenuItem menuEntry(String styleClass, StringProperty name, Runnable action) {
        MenuItem entry = new MenuItem();
        entry.getStyleClass().add(styleClass);
        entry.textProperty().bind(name);
        entry.setOnAction(event -> action.run());
        return entry;
    }

    /**
     * Says a note in the line under the text, in place of what it said, until the reader changes the text: a text of
     * the view's filled with a value, as what a paste left out, or why nothing was attached.
     *
     * @param text  the text's property among the view's texts
     * @param value what fills the text's {@code {0}}, null for nothing
     */
    void note(Function<ChatTexts, StringProperty> text, String value) {
        line.set(new Line(text, value, false));
    }

    /** Whether the input is on <i>Secret</i>, beside which nothing attached goes. */
    boolean inSecret() {
        return secretMode.isSelected();
    }

    /**
     * The row under the text: the switch <i>Text</i> / <i>Code</i> / <i>Secret</i>, the choice of the language while
     * the switch is on <i>Code</i> or the trim switch while it is on <i>Secret</i>, the hint, the paperclip, the smiley
     * and the send button at the row's end; in a narrow chat the hint hides, then the switch shows its icons only
     * ({@link InputTools}).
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
                hint, paperclip(), emojiButton(), grow, sendButton());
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
                        ? handler(shown, true) == null || secretInput.emptyProperty().get()
                        : trimmed(text.getText()).isEmpty()
                                ? strip.files().isEmpty() || view.getOnSendFiles() == null
                                : handler(shown, false) == null,
                secretMode.selectedProperty(), view.onSendSecretProperty(), view.onSendProperty(),
                view.onReplyProperty(), reply, view.onSendFilesProperty(), text.textProperty(),
                secretInput.emptyProperty(), strip.files()));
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
        ChatFx.iconButton(paperclip, "chat-attach", BootstrapIcons.PAPERCLIP, texts.attachFilesTextProperty())
                .getStyleClass().add("chat-attach-icon");
        paperclip.disableProperty().bind(view.onSendFilesProperty().isNull());
        paperclip.setOnAction(event -> view.fileAttaching().paperclip(paperclip));
        return paperclip;
    }

    /**
     * The smiley right of the paperclip, which opens the list of the emojis above it and closes it again: an icon
     * button out of the tab order, as the paperclip, shown while the view's switch is on, and off on <i>Secret</i>
     * and with the row while the input is off. The open list closes once the smiley is hidden or off.
     */
    private Button emojiButton() {
        Button smiley = emojiButton;
        ChatFx.iconButton(smiley, "chat-emoji", BootstrapIcons.EMOJI_SMILE, texts.emojiTextProperty())
                .getStyleClass().add("chat-emoji-icon");
        // No emoji goes into a secret, nor into a password by mistake.
        smiley.disableProperty().bind(secretMode.selectedProperty());
        smiley.visibleProperty().bind(view.emojiPickerProperty());
        smiley.managedProperty().bind(smiley.visibleProperty());
        smiley.setOnAction(event -> emojiPicker.toggle(smiley));
        // The list goes with the smiley: with the view's switch off, on Secret and while the row is off.
        InvalidationListener closeWithTheSmiley = observable -> {
            if (!smiley.isVisible() || smiley.isDisabled()) {
                emojiPicker.close();
            }
        };
        smiley.visibleProperty().addListener(closeWithTheSmiley);
        smiley.disabledProperty().addListener(closeWithTheSmiley);
        return smiley;
    }

    /**
     * Inserts an emoji chosen in the list as typed: its character in place of the text area's selection, or at its
     * caret, the caret behind it, and the text area takes the focus. The text changes as by a key, so the room's
     * draft, the reader's typing and the send button follow.
     */
    private void insertEmoji(Emoji emoji) {
        text.replaceSelection(emoji.character());
        text.requestFocus();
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
        if (!ownChange) {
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
     * and nothing in the secret's label; the fields' own Enter never runs. Escape, in the text area and the secret's
     * fields, cancels an open reply and keeps the text; else in the text area it takes every attached file back and
     * keeps the text; without either it goes on. Ctrl+Shift+V (Cmd+Shift+V on the Mac) pastes
     * what Ctrl+V passes over, in the text area and in the secret's value, the two text areas that paste by the
     * input's rule; the secret's label, a text field, pastes plain text only.
     */
    private void keyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.V && event.isShortcutDown() && event.isShiftDown() && !event.isAltDown()
                && event.getSource() instanceof TextArea field) {
            event.consume();
            pastingOther = true;
            try {
                field.paste();
            } finally {
                pastingOther = false;
            }
            return;
        }
        boolean plainEscape = event.getCode() == KeyCode.ESCAPE && !event.isShiftDown() && !event.isControlDown()
                && !event.isAltDown() && !event.isMetaDown();
        if (plainEscape && reply.get() != null) {
            event.consume();
            cancelReply();
            return;
        }
        if (plainEscape && event.getSource() == text && !strip.files().isEmpty()) {
            event.consume();
            strip.takeBackAll();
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
     * Sends the input's text to the open room through the view's send handler, or its reply handler while a reply is
     * open, and shows the newest message, where the reader's will arrive; the attached files follow once the text's
     * stage completed. A blank text sends the attached files at once, and the reply stays open. Nothing goes while a
     * sent text's stage runs or while the reader {@linkplain ChatView#maySend() may not send} into the room, and a
     * text not while no handler is set.
     */
    private void send() {
        if (secretMode.isSelected()) {
            sendSecret();
            return;
        }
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
        Function<ChatContent, CompletionStage<?>> handler = handler(room, false);
        if (handler != null) {
            Mode mode = mode();
            String markdown = mode == Mode.CODE ? fenced(written, language.getValue()) : written;
            hand(room, mode, files, reply.get(), () -> handler.apply(new ChatContent.Text(markdown)));
        }
    }

    /**
     * The host's handler of what the reader sends into a room now, as one call from the content to its stage: the
     * view's {@code onReply} while a reply is open, with the room and the original, in place of {@code onSendSecret}
     * for a secret and {@code onSend} for a text; null while that handler is not set. A handler that returns no stage
     * throws, which fails the send.
     *
     * @param secret whether the reader sends a secret, else a text
     */
    private Function<ChatContent, CompletionStage<?>> handler(ChatRoom room, boolean secret) {
        ChatMessage original = reply.get();
        if (original != null) {
            Function<ChatReply, CompletionStage<?>> onReply = view.getOnReply();
            return onReply == null ? null : content -> Objects.requireNonNull(
                    onReply.apply(new ChatReply(room, content, original)), "onReply returned no stage");
        }
        if (secret) {
            BiFunction<ChatRoom, ChatContent.Secret, CompletionStage<?>> onSendSecret = view.getOnSendSecret();
            return onSendSecret == null ? null : content -> Objects.requireNonNull(
                    onSendSecret.apply(room, (ChatContent.Secret) content), "onSendSecret returned no stage");
        }
        BiFunction<ChatRoom, String, CompletionStage<?>> onSend = view.getOnSend();
        return onSend == null ? null : content -> Objects.requireNonNull(
                onSend.apply(room, ((ChatContent.Text) content).markdown()), "onSend returned no stage");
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
        view.pastedImages().sent(files);
        handler.accept(room, files);
        if (room == shown) {
            view.followNewestAgain();
        }
    }

    /**
     * Sends the secret to the open room through the view's {@code onSendSecret}, or its {@code onReply} while a reply
     * is open: the label without the spaces at its ends, the value as it goes. An empty value, after the trim while the
     * switch is on, and every secret while no handler is set, while a stage runs or while the reader may not send,
     * goes nowhere.
     */
    private void sendSecret() {
        ChatRoom room = shown;
        ChatContent.Secret secret = secretInput.toSend();
        if (sending.get() || !view.maySend().get() || room == null || secret.value().isEmpty()) {
            return;
        }
        Function<ChatContent, CompletionStage<?>> handler = handler(room, true);
        if (handler != null) {
            hand(room, Mode.SECRET, List.of(), reply.get(), () -> handler.apply(secret));
        }
    }

    /**
     * Hands what the input sends in a mode to the host: ends the reader's typing without telling the host, since the
     * message ends the others' hint, says <i>Sending ...</i>, shows the newest message, where the reader's will arrive,
     * and takes the stage's outcome; a handler that throws, or returns no stage, fails the send.
     *
     * @param files    the files attached when the reader sent, which follow a text once its stage completed
     * @param original the message the reply sent answers, which the reply bar shows until the stage completed; null
     *                 for what is no reply
     */
    private void hand(ChatRoom room, Mode sent, List<Path> files, ChatMessage original,
                      Supplier<CompletionStage<?>> handler) {
        typing.sent();
        line.set(null);
        sending.set(true);
        view.followNewestAgain();
        CompletionStage<?> stage;
        try {
            stage = handler.get();
        } catch (RuntimeException thrown) {
            done(room, sent, files, original, thrown);
            return;
        }
        stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> done(room, sent, files, original, thrown)));
    }

    /**
     * Takes the outcome of the host's stage for the room the text or the secret was sent in: after a success the input
     * on <i>Text</i>, without the text sent, or without the secret's label and value, its trim switch off, the newest
     * message in sight, the reply sent closed, and then the files attached when the reader sent handed to
     * {@code onSendFiles}; after a failure what was sent, its reply, and the reason, the files kept; in the room's
     * draft while another room is shown.
     */
    private void done(ChatRoom room, Mode sent, List<Path> files, ChatMessage original, Throwable thrown) {
        if (room != shown) {
            Draft draft = drafts.get(room);
            if (draft != null) {
                drafts.put(room, thrown != null ? draft.failed(reason(thrown)) : draft.sent(sent, original));
                if (thrown == null) {
                    sendFiles(room, files);
                }
            }
            return;
        }
        sending.set(false);
        if (thrown == null) {
            ownChange = true;
            try {
                if (sent == Mode.SECRET) {
                    secretInput.clear();
                } else {
                    text.clear();
                }
            } finally {
                ownChange = false;
            }
            textMode.setSelected(true);
            if (original != null && reply.get() == original) {
                reply.set(null);
            }
            view.followNewestAgain();
            sendFiles(room, files);
        } else {
            line.set(Line.failure(reason(thrown)));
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

    /**
     * Pastes the clipboard into a field of the input by the input's rule: files win over text, as a file manager adds
     * the paths of copied files as text, and are attached; text wins over an image, as an office program adds a
     * picture of copied text, and replaces the field's selection; an image alone is attached once written. The other
     * paste, Ctrl+Shift+V, takes what the plain one passed over, the text beside files, the image beside a text, and
     * with one kind only does what the plain one does. Without the view's {@code onSendFiles} the clipboard counts as
     * text only. A text goes in by the field's own paste, JavaFX's, so that it is a step of its own to undo, as it
     * always was.
     *
     * @param field    the field pasted into
     * @param ownPaste the field's own paste
     */
    private void paste(TextInputControl field, Runnable ownPaste) {
        boolean other = pastingOther;
        List<Clip> held = held();
        if (held.isEmpty()) {
            return;
        }
        ChatClipboard clipboard = view.clipboard();
        Clip taken = held.get(other && held.size() > 1 ? 1 : 0);
        if (taken == Clip.TEXT) {
            clipboard.pasteText(field, ownPaste);
        } else if (!view.maySend().get()) {
            note(ChatTexts::nothingToThisRoomTextProperty, null);
        } else if (secretMode.isSelected()) {
            note(ChatTexts::filesNotInSecretTextProperty, null);
        } else if (taken == Clip.FILES) {
            attachPasted(clipboard.getFiles());
        } else {
            attachImage(clipboard.getImage());
        }
    }

    /**
     * What the clipboard holds that a paste takes, in the order the plain paste prefers them: files, then text that is
     * not empty, then an image; files and an image count only while the view has {@code onSendFiles}. The image is
     * not decoded here, only when a paste takes it, since an office program puts a picture beside every copied text.
     */
    private List<Clip> held() {
        ChatClipboard clipboard = view.clipboard();
        boolean takesFiles = view.getOnSendFiles() != null;
        List<Clip> held = new ArrayList<>(Clip.values().length);
        if (takesFiles && !clipboard.getFiles().isEmpty()) {
            held.add(Clip.FILES);
        }
        String string = clipboard.getString();
        if (string != null && !string.isEmpty()) {
            held.add(Clip.TEXT);
        }
        if (takesFiles && clipboard.hasImage()) {
            held.add(Clip.IMAGE);
        }
        return held;
    }

    /**
     * Attaches the pasted files to the shown room's draft and leaves out the folders among them, which the line under
     * the text names; with only folders the line says that only files can be sent.
     */
    private void attachPasted(List<Path> entries) {
        FileAttaching.Entries pasted = FileAttaching.Entries.of(entries);
        if (pasted.files().isEmpty()) {
            note(ChatTexts::onlyFilesTextProperty, null);
            return;
        }
        attach(pasted.files());
        if (!pasted.folders().isEmpty()) {
            note(ChatTexts::foldersNotAttachedTextProperty, String.join(", ", pasted.folders()));
        } else {
            clearNote();
        }
    }

    /**
     * Writes a pasted image as a PNG file in the background and attaches the file once written, to the draft of the
     * room it was pasted in, also when the reader opened another room meanwhile. An image that cannot be written, or
     * that the clipboard could not decode, attaches nothing, and the line under the text of that room says so, since
     * a paste without a visible effect looks like a fault.
     *
     * @param image the image, null for one the clipboard could not decode
     */
    private void attachImage(Image image) {
        clearNote();
        ChatRoom room = shown;
        Line notPasted = new Line(ChatTexts::imageNotPastedTextProperty, null, false);
        if (image == null) {
            line.set(notPasted);
            return;
        }
        view.pastedImages().write(image, file -> {
            if (room == shown) {
                attach(List.of(file));
            } else {
                drafts.put(room, drafts.getOrDefault(room, Draft.EMPTY).with(file));
            }
        }, () -> {
            if (room == shown) {
                line.set(notPasted);
            } else {
                drafts.put(room, drafts.getOrDefault(room, Draft.EMPTY).saying(notPasted));
            }
        });
    }

    /** The kinds of content a paste takes from the clipboard, in the order the plain paste prefers them. */
    private enum Clip { FILES, TEXT, IMAGE }

    /** The modes of the switch. */
    private enum Mode { TEXT, CODE, SECRET }

    /**
     * What the line under the text says while no stage runs: a text of the view's, filled with a value, and whether it
     * says why a text was not sent, which shows in the colour of a failure.
     *
     * @param text   the text's property among the view's texts
     * @param value  what fills the text's {@code {0}}, null for nothing
     * @param failed whether the line says why a text was not sent
     */
    private record Line(Function<ChatTexts, StringProperty> text, String value, boolean failed) {

        /** The line that says why a text was not sent, <i>Not sent:</i> and the reason. */
        static Line failure(String reason) {
            return new Line(ChatTexts::notSentTextProperty, reason, true);
        }
    }

    /**
     * A room's draft while another room is shown, in memory only: the text, the mode, the secret's label and value,
     * whether its trim switch is on, the attached files in the order attached and whether their strip is unfolded,
     * whether the stage of what was sent runs, what the line under the text says, null for nothing, and the message
     * the open reply answers, null for none. The secret keeps its value out of the draft's text.
     */
    private record Draft(String text, Mode mode, ChatContent.Secret secret, boolean trim, List<Path> files,
                         boolean unfolded, boolean sending, Line line, ChatMessage reply) {

        /** The draft of a room the reader has not written in. */
        static final Draft EMPTY = new Draft("", Mode.TEXT, new ChatContent.Secret("", ""), false, List.of(), false,
                false, null, null);

        /**
         * The draft after what it held in a mode was sent, its text or its secret, as a reply to an original or not:
         * without it and without that reply, on <i>Text</i>; the files stay until they are sent themselves.
         */
        Draft sent(Mode sent, ChatMessage original) {
            ChatMessage left = original != null && reply == original ? null : reply;
            return sent == Mode.SECRET
                    ? new Draft(text, Mode.TEXT, EMPTY.secret(), false, files, unfolded, false, null, left)
                    : new Draft("", Mode.TEXT, secret, trim, files, unfolded, false, null, left);
        }

        /** The draft after its send failed for a reason: all of it kept, its reply too, the line saying why. */
        Draft failed(String reason) {
            return new Draft(text, mode, secret, trim, files, unfolded, false, Line.failure(reason), reply);
        }

        /** The draft with a file attached after its files, unless it holds the file already. */
        Draft with(Path file) {
            if (files.contains(file)) {
                return this;
            }
            List<Path> more = new ArrayList<>(files);
            more.add(file);
            return new Draft(text, mode, secret, trim, List.copyOf(more), unfolded, sending, line, reply);
        }

        /** The draft with what the line under the text says in place of what it said. */
        Draft saying(Line said) {
            return new Draft(text, mode, secret, trim, files, unfolded, sending, said, reply);
        }

        /** The draft after some of its files were sent: without them, its strip folded. */
        Draft without(Collection<Path> sent) {
            List<Path> left = new ArrayList<>(files);
            left.removeAll(sent);
            return new Draft(text, mode, secret, trim, List.copyOf(left), false, sending, line, reply);
        }

        /** The draft with a reply to an original in place of its reply, or none for null. */
        Draft replying(ChatMessage original) {
            return new Draft(text, mode, secret, trim, files, unfolded, sending, line, original);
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
