package org.karthu.fx.chat;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.karthu.fx.markdown.parser.Block;
import org.karthu.fx.markdown.parser.CodeBlock;
import org.karthu.fx.markdown.parser.DocumentTexts;
import org.karthu.fx.markdown.parser.MarkdownParser;
import org.karthu.fx.markdown.parser.SourceBlock;
import org.karthu.fx.markdown.parser.TypedEmojis;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;

/**
 * The quote at the top of a reply's bubble ({@code chat-quote}): a stripe in the original author's avatar colour
 * ({@code chat-quote-stripe}, with {@code chat-quote-stripe-1} to {@code chat-quote-stripe-8} for the author's automatic
 * colour, a chosen colour through its inline style), the author's display name ({@code chat-quote-name}) and up to two
 * lines of the original ({@code chat-quote-text}), cut off with an ellipsis, with the icon {@code chat-quote-icon} of a
 * secret, a file or an unreadable original. Its accessible text is <i>Reply to Anna: ...</i>.
 *
 * <p>The original is the message with the reply's number among the open room's loaded messages, else the original the
 * host set on the reply, else none, which the quote says without a name or a stripe colour: that the reply answers an
 * older message, or, once the room has nothing older, that the message was not found. A click on the quote jumps to the
 * original. The quote follows the room's messages, the original's content, deletion and readability, its author's name
 * and colour and the texts through weak listeners until it shows another reply; a change of what it shows tells the
 * card, which shows the quote anew.
 */
final class ReplyQuote extends HBox {

    /** How many lines of the original the quote shows at most. */
    private static final int LINES = 2;
    /** The widest the quote gets by its own text: a short reply's bubble does not grow to the share for its quote. */
    private static final double MOST_WIDTH = 340;
    private static final String STRIPE_COLOUR = "chat-quote-stripe-";
    /** The space around the quote in its bubble, but below it, where the content's own padding follows. */
    private static final double QUOTE_INSET = 8;

    private final ChatView view;
    private final ChatTexts texts;
    /** What the card does when the quote changes: it shows the quote anew, which may change its height in place. */
    private final Runnable changes;
    private final Region stripe = new Region();
    private final Label name = new Label();
    private final FontIcon icon = new FontIcon();
    private final EmojiLabel text = new EmojiLabel("chat-quote-text", LINES);
    /** Watches what the quote shows of the original, and the texts. */
    private final Watch watch;
    /** Watches the room's loaded messages, among which the original may come or go. */
    private final Watch roomWatch = new Watch(this::roomChanged);
    /** The reply whose quote shows, null for none. */
    private ChatMessage reply;
    /** The original the quote shows, null for none. */
    private ChatMessage original;

    ReplyQuote(ChatView view, Runnable changes) {
        this.view = view;
        this.texts = view.texts();
        this.changes = changes;
        watch = new Watch(changes);
        getStyleClass().add("chat-quote");
        stripe.getStyleClass().add("chat-quote-stripe");
        name.getStyleClass().add("chat-quote-name");
        name.managedProperty().bind(name.visibleProperty());
        icon.getStyleClass().add("chat-quote-icon");
        VBox lines = new VBox(name, text);
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        getChildren().addAll(stripe, lines);
        VBox.setMargin(this, new Insets(QUOTE_INSET, QUOTE_INSET, 0, QUOTE_INSET));
        addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY && reply != null) {
                event.consume();
                view.jumpToOriginal(reply);
            }
        });
    }

    /** Shows the quote of a reply's original, or nothing for null and for a message that answers none. */
    void show(ChatMessage reply) {
        watch.clear();
        roomWatch.clear();
        this.reply = reply;
        ChatRoom room = view.getModel().getOpenRoom();
        original = originalOf(room, reply);
        if (reply == null || reply.getReplyTo() == null) {
            return;
        }
        if (room != null) {
            roomWatch.list(room.getMessages());
        }
        watch.values(texts.quoteOlderTextProperty(), texts.quoteNotFoundTextProperty(),
                texts.quoteAccessibleTextProperty());
        if (original == null && room != null) {
            watch.values(room.hasOlderProperty());
        } else if (original != null) {
            watchShown(watch, view, original);
            watch.values(original.getAuthor().displayNameProperty(), original.getAuthor().colorProperty());
        }
        showOriginal();
    }

    /** Whether the quote shows nothing: its reply answers no message. */
    boolean isEmpty() {
        return reply == null || reply.getReplyTo() == null;
    }

    /**
     * The original of a reply: the message with its number among the room's loaded messages, else the original the host
     * set, else null.
     */
    private static ChatMessage originalOf(ChatRoom room, ChatMessage reply) {
        ChatReplyTo replyTo = reply == null ? null : reply.getReplyTo();
        if (replyTo == null) {
            return null;
        }
        ChatMessage loaded = room == null ? null : loaded(room, replyTo.number());
        return loaded != null ? loaded : replyTo.original();
    }

    /**
     * The message of a number among a room's loaded messages, null for none; searched from the newest, where a reply's
     * original mostly lies.
     */
    static ChatMessage loaded(ChatRoom room, long number) {
        List<ChatMessage> messages = room.getMessages();
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getNumber() == number) {
                return messages.get(i);
            }
        }
        return null;
    }

    /** The room's messages changed: the quote shows anew when they bring its original, or take it away. */
    private void roomChanged() {
        if (originalOf(view.getModel().getOpenRoom(), reply) != original) {
            changes.run();
        }
    }

    /** Shows the original, or that there is none. */
    private void showOriginal() {
        stripe.getStyleClass().removeIf(styleClass -> styleClass.startsWith(STRIPE_COLOUR));
        stripe.setStyle("");
        if (original == null) {
            ChatRoom room = view.getModel().getOpenRoom();
            String none = room == null || room.hasOlder() ? texts.getQuoteOlderText() : texts.getQuoteNotFoundText();
            name.setVisible(false);
            name.setText(null);
            text.show(none, false, null);
            setAccessibleText(none);
            return;
        }
        ChatPerson author = original.getAuthor();
        Color chosen = author.getColor();
        if (chosen == null) {
            stripe.getStyleClass().add(STRIPE_COLOUR + ChatFormat.avatarColour(author.getId()));
        } else {
            stripe.setStyle("-fx-background-color: " + ChatFormat.webColour(chosen) + ";");
        }
        name.setVisible(true);
        name.setText(author.getDisplayName());
        Shown shown = shown(view, original);
        text.show(shown.text(), shown.drawsEmojis(), shown.iconOn(icon));
        setAccessibleText(ChatFormat.fill(texts.getQuoteAccessibleText(), author.getDisplayName(), shown.text()));
    }

    /**
     * What a quote shows of an original, and the reply bar and the bar of the important messages, both above the input,
     * of their message: <i>Message deleted</i> for a deleted one, the card's placeholder with the lock for one that
     * cannot be read, a file's name with its type's icon, a secret's label, or the secret's default text, with the
     * lock, never its value, a ring as <i>Ring</i> ({@link ChatTexts#ringQuoteTextProperty()}) with the bell, and a
     * text as the search reads it, without its marks.
     * Emojis are drawn as the card draws them: in a text those typed with letters and marks too, as the view converts
     * them, in a label their own characters only. Everything else shows exactly as typed.
     */
    static Shown shown(ChatView view, ChatMessage original) {
        ChatTexts texts = view.texts();
        if (original.getDeletedAt() != null) {
            return Shown.line(texts.getQuoteDeletedText(), null);
        }
        if (!original.isReadable()) {
            return Shown.line(texts.getUnreadableText(), BootstrapIcons.LOCK);
        }
        ChatFile file = original.getFile();
        if (file != null) {
            return Shown.line(file.getName(), FileCard.icon(file));
        }
        return switch (original.getContent()) {
            case ChatContent.Secret secret -> secret.label().isBlank()
                    ? Shown.line(texts.getSecretModeText(), BootstrapIcons.LOCK)
                    : Shown.label(ChatFormat.replaceLineBreaks(secret.label(), " ").strip());
            case ChatContent.Text shownText -> plain(shownText.markdown(), view.typedEmojis());
            case ChatContent.Ring ring -> Shown.line(texts.getRingQuoteText(), BootstrapIcons.BELL);
            case null -> Shown.line("", null);
        };
    }

    /**
     * Has a watch follow what {@link #shown(ChatView, ChatMessage)} reads of a message and of the view: its content,
     * deletion and readability, the texts of a deleted, an unreadable original, a secret without a label and a ring,
     * and whether typed emojis are converted.
     */
    static void watchShown(Watch watch, ChatView view, ChatMessage original) {
        ChatTexts texts = view.texts();
        watch.values(original.contentProperty(), original.deletedAtProperty(), original.readableProperty(),
                texts.quoteDeletedTextProperty(), texts.unreadableTextProperty(), texts.secretModeTextProperty(),
                texts.ringQuoteTextProperty(), view.convertSmileysProperty(), view.convertEmojiNamesProperty());
    }

    /**
     * What a quote shows of an original and the bar of the important messages of its message, and the first line of it,
     * which the reply bar shows and a screen reader hears at the bar of the important messages.
     *
     * @param text        the text, a code block's lines joined by line breaks
     * @param firstLine   the first line of the text, the whole of a text of one line
     * @param drawsEmojis whether its emojis show as drawings, as a message's text shows them
     * @param icon        the icon of a secret, a file or an unreadable original, null for none
     */
    record Shown(String text, String firstLine, boolean drawsEmojis, Ikon icon) {

        /** What shows of a message in one line exactly as it is, everywhere the same. */
        static Shown line(String text, Ikon icon) {
            return new Shown(text, text, false, icon);
        }

        /** A secret's label, with the lock and its emojis drawn. */
        static Shown label(String label) {
            return new Shown(label, label, true, BootstrapIcons.LOCK);
        }

        /** A node that shows the icon, set to it, null for no icon. */
        FontIcon iconOn(FontIcon node) {
            if (icon == null) {
                return null;
            }
            node.setIconCode(icon);
            return node;
        }
    }

    /**
     * A text as the quote shows it, without the Markdown's marks as the search reads it: its lines joined by spaces,
     * which wrap to two lines; a text that starts with code its first lines as they are. The first line is the text's
     * first line that is not blank, as the reply bar shows it. A text that is empty without its marks, such as an image
     * alone, shows the alternative texts of its images, and without one the first line of the Markdown as it is.
     *
     * @param markdown the text
     * @param typed    which emojis typed with letters and marks become emojis, none of them in code
     */
    static Shown plain(String markdown, TypedEmojis typed) {
        List<Block> blocks = MarkdownParser.parse(markdown, typed).blocks();
        List<String> lines = linesOf(DocumentTexts.of(blocks));
        if (lines.isEmpty()) {
            lines = linesOf(DocumentTexts.withImages(blocks));
        }
        if (lines.isEmpty()) {
            List<String> written = linesOf(List.of(markdown));
            return Shown.line(written.isEmpty() ? "" : written.getFirst(), null);
        }
        boolean code = !blocks.isEmpty() && (blocks.getFirst() instanceof CodeBlock
                || blocks.getFirst() instanceof SourceBlock);
        String text = code ? String.join("\n", lines.subList(0, Math.min(LINES, lines.size())))
                : String.join(" ", lines);
        return new Shown(text, lines.getFirst(), true, null);
    }

    /** The lines of texts that are not blank, without the white space around them. */
    private static List<String> linesOf(List<String> texts) {
        return texts.stream().flatMap(String::lines).filter(line -> !line.isBlank()).map(String::strip).toList();
    }

    /** No wider than its most by its own text; the bubble's content may give it more. */
    @Override
    protected double computePrefWidth(double height) {
        return Math.min(super.computePrefWidth(height), MOST_WIDTH);
    }
}
