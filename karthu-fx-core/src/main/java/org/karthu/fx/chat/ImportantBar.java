package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * The bar between the messages and the input while the open room holds an important message the reader was asked to read
 * and did not ({@code chat-important-bar}), one row for the oldest of them by its place in the conversation: the
 * exclamation sign ({@code chat-important-bar-icon}), the message ({@code chat-important-bar-message}) with its author
 * ({@code chat-important-bar-author}), its time ({@code chat-important-bar-time}) and its beginning on one line
 * ({@code chat-important-bar-text}), <i>1 of 3</i> ({@code chat-important-bar-count}) while there are more, and <i>Mark
 * as read</i> ({@code chat-important-bar-read}) while the host has set
 * {@link ChatView#onImportantReadProperty() onImportantRead}. A file shows its name, a group of files how many they are,
 * a secret its label or <i>Secret</i>.
 *
 * <p>A click on the message, or Enter or Space on it, jumps to it as a click on a quote does; <i>Mark as read</i> jumps
 * too and hands the message to the host, and is off while the reader may not send. Both are in the tab order. The row
 * changes only as the host changes the message's importance, so a press within {@link #HOLD} after another is the second
 * of a double click: it calls nothing, also when the next message has taken the row meanwhile.
 *
 * <p>The bar follows the room's {@linkplain ImportantMessages important messages}, the reader, the message it shows and
 * the texts through weak listeners. The view shows it on the tab <i>Chat</i> alone.
 */
final class ImportantBar extends HBox {

    /** How long after <i>Mark as read</i> a press of it counts as the second of a double click. */
    private static final Duration HOLD = Duration.ofMillis(700);
    /** The room the message's text keeps beside a long name, which is cut first. */
    private static final double TEXT_ROOM = 90;

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    private final Label author = new Label();
    private final Label time = new Label();
    private final EmojiLabel text = new EmojiLabel("chat-important-bar-text", 1);
    private final FontIcon textIcon = new FontIcon();
    private final HBox message = new Jump(author, time, text);
    private final Label count = new Label();
    private final Button read = new Button();
    /** Watches the room's important messages and who the reader is, which decide what the bar shows. */
    private final Watch roomWatch = new Watch(this::showFirst);
    /** Watches what the bar shows of its message, the handler and the texts. */
    private final Watch watch = new Watch(this::fill);
    /** The open room, null for none. */
    private ChatRoom room;
    /** Whether the conversation shows, not the room's files. */
    private boolean conversationShows;
    /** The messages that wait for the reader, the first of which the bar shows. */
    private List<ChatMessage> waiting = List.of();
    /** Ends the time a press of <i>Mark as read</i> counts as the second of a double click; null while none runs. */
    private Runnable holdEnd;

    ImportantBar(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        this.texts = view.texts();
        getStyleClass().add("chat-important-bar");
        setAlignment(Pos.CENTER_LEFT);
        author.getStyleClass().add("chat-important-bar-author");
        author.setMinWidth(0);
        time.getStyleClass().add("chat-important-bar-time");
        time.setMinWidth(USE_PREF_SIZE);
        textIcon.getStyleClass().add("chat-important-bar-text-icon");
        message.getStyleClass().add("chat-important-bar-message");
        HBox.setHgrow(message, Priority.ALWAYS);
        count.getStyleClass().add("chat-important-bar-count");
        count.setMinWidth(USE_PREF_SIZE);
        count.managedProperty().bind(count.visibleProperty());
        read.getStyleClass().add("chat-important-bar-read");
        read.textProperty().bind(texts.markImportantReadTextProperty());
        read.setMinWidth(USE_PREF_SIZE);
        read.managedProperty().bind(read.visibleProperty());
        read.disableProperty().bind(view.maySend().not());
        read.setOnAction(event -> markRead());
        getChildren().addAll(ImportanceSign.icon("chat-important-bar-icon"), message, count, read);
        managedProperty().bind(visibleProperty());
        showFirst();
    }

    /** Shows the important messages of a room, none for null. */
    void show(ChatRoom room) {
        roomWatch.clear();
        this.room = room;
        if (room != null) {
            roomWatch.values(room.importantMessages().allProperty(), model.meProperty());
        }
        showFirst();
    }

    /** Says whether the conversation shows, with which the bar stands. */
    void showConversation(boolean shows) {
        conversationShows = shows;
        setVisible(shows && !waiting.isEmpty());
    }

    /** Shows the first of the messages that wait for the reader now, and is gone while none does. */
    private void showFirst() {
        waiting = room == null ? List.of() : room.importantMessages().waitingForReader(model);
        watch.clear();
        if (!waiting.isEmpty()) {
            ChatMessage first = waiting.getFirst();
            ReplyQuote.watchShown(watch, view, first);
            watch.values(ChatFormat.formatTexts(texts));
            watch.values(first.getAuthor().displayNameProperty(), view.onImportantReadProperty(),
                    texts.fileGroupTextProperty(), texts.importantCountTextProperty(),
                    texts.markImportantReadTextProperty(), texts.importantBarAccessibleTextProperty(),
                    texts.accessibleSeparatorTextProperty());
            fill();
        }
        showConversation(conversationShows);
    }

    /** Shows the first message and how many wait, as they are now. */
    private void fill() {
        ChatMessage first = waiting.getFirst();
        String name = first.getAuthor().getDisplayName();
        String when = ChatFormat.time(texts, first.getSentAt());
        ReplyQuote.Shown shown = shown(first);
        // The lines of a code block on one line.
        String beginning = ChatFormat.replaceLineBreaks(Objects.toString(shown.text(), ""), " ");
        author.setText(name);
        time.setText(when);
        text.show(beginning, shown.drawsEmojis(), shown.iconOn(textIcon));
        count.setText(ChatFormat.fill(texts.getImportantCountText(), 1, waiting.size()));
        count.setVisible(waiting.size() > 1);
        read.setVisible(view.getOnImportantRead() != null);
        String spoken = ChatFormat.fill(texts.getImportantBarAccessibleText(), name, when, beginning);
        message.setAccessibleText(spoken);
        read.setAccessibleText(String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""),
                Objects.toString(texts.getMarkImportantReadText(), ""), spoken));
    }

    /** What the bar shows of a message: what a quote of it shows, and of a group of files how many they are. */
    private ReplyQuote.Shown shown(ChatMessage message) {
        ChatFileGroup group = message.getFile() == null ? null : message.getFile().getGroup();
        return group == null ? ReplyQuote.shown(view, message)
                : ReplyQuote.Shown.line(ChatFormat.fill(texts.getFileGroupText(), group.count()),
                        BootstrapIcons.FILES);
    }

    private void jump() {
        if (!waiting.isEmpty()) {
            view.jumpToMessage(waiting.getFirst());
        }
    }

    /** The reader read the first message: the view jumps to it and hands it to the host, once per double click. */
    private void markRead() {
        if (holdEnd != null || waiting.isEmpty()) {
            return;
        }
        holdEnd = view.clock().after(HOLD, () -> holdEnd = null);
        ChatMessage first = waiting.getFirst();
        view.jumpToMessage(first);
        view.importantRead(first);
    }

    /**
     * The message in the bar, a row that acts as a button: a click, Enter or Space on it jumps to the message. Its text
     * takes the room the author and the time leave, and a little in any case.
     */
    private final class Jump extends HBox {

        Jump(Label author, Label time, EmojiLabel text) {
            super(author, time, text);
            setAlignment(Pos.CENTER_LEFT);
            setMinWidth(0);
            text.setMinWidth(TEXT_ROOM);
            text.setPrefWidth(TEXT_ROOM);
            text.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(text, Priority.ALWAYS);
            setFocusTraversable(true);
            setAccessibleRole(AccessibleRole.BUTTON);
            addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
                if (event.getButton() == MouseButton.PRIMARY) {
                    event.consume();
                    jump();
                }
            });
            addEventHandler(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                    event.consume();
                    jump();
                }
            });
        }

        @Override
        public void executeAccessibleAction(AccessibleAction action, Object... parameters) {
            if (action == AccessibleAction.FIRE) {
                jump();
            } else {
                super.executeAccessibleAction(action, parameters);
            }
        }
    }
}
