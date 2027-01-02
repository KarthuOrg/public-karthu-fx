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
import org.karthu.fx.chat.ImportantMessages.Important;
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
 * {@link ChatView#onImportantReadProperty() onImportantRead}. A file shows its name, a group of files the title of its
 * card, a secret its label or <i>Secret</i>. In a narrow bar the beginning gives way first, down to nothing, then the
 * author to a few letters, then the button; the time and the count stay whole.
 *
 * <p>A click on the message, or Enter or Space on it, jumps to it as a click on a quote does; <i>Mark as read</i> jumps
 * too and hands the message to the host, and is off while the reader may not send. Both are in the tab order. A screen
 * reader hears the message with its first line at the message, and at the button whose message it marks.
 *
 * <p>The row changes only as the host changes the message's importance. A press of <i>Mark as read</i> counts once the
 * bar has shown its message for {@link #SETTLING}, and the same message again as long after the last time: neither the
 * second press of a double click nor one on a message that took the row a moment ago does anything.
 *
 * <p>The bar follows the room's {@linkplain ImportantMessages important messages}, the reader, the message it shows and
 * the texts through weak listeners. The view shows it on the tab <i>Chat</i> alone.
 */
final class ImportantBar extends HBox {

    /** How long the bar shows a message, or showed it since it was handed over, before <i>Mark as read</i> counts. */
    private static final Duration SETTLING = Duration.ofMillis(500);
    /** The room a longer author's name keeps in a narrow bar: a few letters and the ellipsis. */
    private static final double LEAST_AUTHOR = 48;
    /** The least room the message's text shows in, its icon, a letter and the ellipsis: with less it does not show. */
    private static final double LEAST_TEXT = 32;

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    private final Label author = new Label() {
        @Override
        protected double computeMinWidth(double height) {
            return Math.min(LEAST_AUTHOR, prefWidth(height));
        }
    };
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
    private List<Important> waiting = List.of();
    /** The message the reader sees in the bar, null while the bar does not show. */
    private ChatMessage showing;
    /** Ends the wait until a press of <i>Mark as read</i> counts for the message showing; null while none runs. */
    private Runnable settling;

    ImportantBar(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        this.texts = view.texts();
        getStyleClass().add("chat-important-bar");
        setAlignment(Pos.CENTER_LEFT);
        author.getStyleClass().add("chat-important-bar-author");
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
        ChatMessage now = shows && !waiting.isEmpty() ? waiting.getFirst().message() : null;
        setVisible(now != null);
        if (now != showing) {
            showing = now;
            settle();
        }
    }

    /** From now on a press of <i>Mark as read</i> does not count for a while. */
    private void settle() {
        if (settling != null) {
            settling.run();
        }
        settling = showing == null ? null : view.clock().after(SETTLING, () -> settling = null);
    }

    /** Shows the first of the messages that wait for the reader now, and is gone while none does. */
    private void showFirst() {
        waiting = room == null ? List.of() : room.importantMessages().waitingForReader(model);
        watch.clear();
        if (waiting.isEmpty()) {
            clear();
        } else {
            ChatMessage first = waiting.getFirst().message();
            ReplyQuote.watchShown(watch, view, first);
            watch.values(ChatFormat.formatTexts(texts));
            watch.values(first.getAuthor().displayNameProperty(), view.onImportantReadProperty(),
                    texts.fileGroupTextProperty(), texts.fileGroupPartlyThereTextProperty(),
                    texts.importantCountTextProperty(), texts.markImportantReadTextProperty(),
                    texts.importantBarAccessibleTextProperty(), texts.accessibleSeparatorTextProperty());
            fill();
        }
        showConversation(conversationShows);
    }

    /** Shows the first message and how many wait, as they are now. */
    private void fill() {
        Important important = waiting.getFirst();
        ChatMessage first = important.message();
        String name = first.getAuthor().getDisplayName();
        String when = ChatFormat.time(texts, first.getSentAt());
        ReplyQuote.Shown shown = shown(important);
        author.setText(name);
        time.setText(when);
        // The lines of a code block on one line.
        text.show(ChatFormat.replaceLineBreaks(Objects.toString(shown.text(), ""), " "), shown.drawsEmojis(),
                shown.iconOn(textIcon));
        count.setText(ChatFormat.fill(texts.getImportantCountText(), 1, waiting.size()));
        count.setVisible(waiting.size() > 1);
        read.setVisible(view.getOnImportantRead() != null);
        message.setAccessibleText(ChatFormat.fill(texts.getImportantBarAccessibleText(), name, when,
                Objects.toString(shown.firstLine(), "")));
        read.setAccessibleText(String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""),
                Objects.toString(texts.getMarkImportantReadText(), ""), name));
    }

    /** Lets go of all the bar showed of a message, once none waits. */
    private void clear() {
        author.setText(null);
        time.setText(null);
        text.show(null, false, null);
        count.setText(null);
        message.setAccessibleText(null);
        read.setAccessibleText(null);
    }

    /** What the bar shows of a message: what a quote of it shows, and of a group of files the title of its card. */
    private ReplyQuote.Shown shown(Important important) {
        ChatMessage message = important.message();
        ChatFileGroup group = message.getFile() == null ? null : message.getFile().getGroup();
        return group == null ? ReplyQuote.shown(view, message)
                : ReplyQuote.Shown.line(GroupCard.filesText(texts, important.files(), group.count()),
                        BootstrapIcons.FILES);
    }

    private void jump() {
        if (!waiting.isEmpty()) {
            view.jumpToMessage(waiting.getFirst().message());
        }
    }

    /** The reader read the message showing: the view jumps to it and hands it to the host, once the press counts. */
    private void markRead() {
        if (showing == null || settling != null) {
            return;
        }
        ChatMessage read = showing;
        settle();
        view.jumpToMessage(read);
        view.importantRead(read);
    }

    /**
     * The message in the bar, a row that acts as a button: a click, Enter or Space on it jumps to the message. Its text
     * takes the room the author and the time leave, and does not show where that is too little. It wants no more than
     * its least width and takes all the bar has over, so the button beside it is cut only once the author is.
     */
    private final class Jump extends HBox {

        private final EmojiLabel text;

        Jump(Label author, Label time, EmojiLabel text) {
            super(author, time, text);
            this.text = text;
            setAlignment(Pos.CENTER_LEFT);
            text.setMinWidth(0);
            text.setPrefWidth(0);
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
        protected double computePrefWidth(double height) {
            return minWidth(height);
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            text.setVisible(text.getWidth() >= LEAST_TEXT);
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
