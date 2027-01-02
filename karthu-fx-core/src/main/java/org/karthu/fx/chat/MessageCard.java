package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.markdown.SearchDirection;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The card of one message: the author's avatar beside a column of the header line (display name, time, for a message
 * with a note of the host's an icon with the note in its tooltip and, for a message that is not verified, the mark
 * <i>Not verified</i> with the verification note and the note in its tooltip) and the bubble with the message's text,
 * rendered by a {@link MarkdownView} fitted to its content that keeps the text's line breaks, or a secret's label in
 * that view as plain text over its {@link SecretBox}, or with a placeholder for a deleted or unreadable message
 * ({@code :placeholder} on the bubble). Others' cards sit on the left with the avatar
 * first, the reader's own on the right with the avatar last ({@code :own}), their header line mirrored.
 *
 * <p>A card is reused for another message as the list scrolls: {@link #show(ChatMessage)} takes the new one and lets
 * go of the old one. It follows every change of its message, its author and the texts, through bindings and weak
 * listeners, so the model never holds on to it. It lays itself out as every card of the conversation does
 * ({@link BubbleCard}): the bubble is as wide as its text, at most a share of the list's width, larger for a code
 * block, and the card as high as its column or its avatar; the trash and the bar of what the reader does with the
 * message ({@link MessageBar}) lie beside the bubble.
 */
final class MessageCard extends BubbleCard {

    /** The largest share of the list's width a bubble that holds a code block takes. */
    private static final double CODE_SHARE = 0.94;
    private static final PseudoClass PLACEHOLDER = PseudoClass.getPseudoClass("placeholder");

    private final ChatView view;
    private final ChatTexts texts;
    private final Label notVerified = new Label();
    /** The tooltip of the mark <i>Not verified</i>: the verification note and the message's note. */
    private final Tooltip markTooltip = ChatFx.wrappingTooltip();
    /** The icon beside the time that shows the message has a note, the note in its tooltip. */
    private final Label noteIcon = new Label();
    private final Tooltip noteTooltip = ChatFx.wrappingTooltip();
    private final MarkdownView text = new MarkdownView();
    private final FontIcon placeholderIcon = new FontIcon();
    private final Label placeholder = new Label(null, placeholderIcon);
    /** Watches what the bubble shows of the message, which changes the card's height in place. */
    private final Watch watch = new Watch(this::contentChanges);
    /**
     * Watches the message's reactions and its importance, which change the chips, the sign and the bar and may change
     * the card's height.
     */
    private final Watch footWatch = new Watch(this::footChanges);
    /** Watches what the header line shows of the message, which may change the card's height in place. */
    private final Watch headerWatch = new Watch(this::heightChanges);
    /** The card of a message's file, made for the first message with a file the card shows. */
    private FileCard fileCard;
    /** The file's card above the text, for a message with a file and a content. */
    private final VBox fileAndText = new VBox();
    /** A secret's stars, or its value, with <i>Show</i>; made for the first secret the card shows. */
    private SecretBox secretBox;
    /** A secret's label over its box, for a secret with a label. */
    private final VBox labelAndSecret = new VBox();
    /** The chips of the reactions people gave the message, below its content. */
    private final ReactionChips chips;
    /** The sign of an important message with who read it, below its content and the chips. */
    private final ImportanceSign sign;
    /** The quote of the message a reply answers, above its content. */
    private final ReplyQuote quote;
    /**
     * What the bubble of a message that can be read holds: the quote of the message it answers, its content, the chips
     * of its reactions and the sign of an important one, each while there is one, so that a quote, a chip or the sign
     * that comes or goes leaves the content in its place.
     */
    private final VBox parts = new VBox();
    /** The content the bubble shows, null while it shows none or a placeholder. */
    private Region content;
    /** The bar beside the bubble with what the reader does with the message. */
    private final MessageBar bar;
    private ChatMessage message;

    MessageCard(ChatView view) {
        super(view.texts());
        this.view = view;
        this.texts = view.texts();
        FontIcon shield = FontIcon.of(BootstrapIcons.SHIELD_EXCLAMATION);
        shield.getStyleClass().add("chat-not-verified-icon");
        notVerified.setGraphic(shield);
        notVerified.getStyleClass().add("chat-not-verified");
        notVerified.setMinWidth(USE_PREF_SIZE);
        notVerified.textProperty().bind(texts.notVerifiedTextProperty());
        notVerified.managedProperty().bind(notVerified.visibleProperty());
        noteIcon.setGraphic(FontIcon.of(BootstrapIcons.INFO_CIRCLE));
        noteIcon.getStyleClass().add("chat-note-icon");
        noteIcon.setMinWidth(USE_PREF_SIZE);
        noteIcon.setTooltip(noteTooltip);
        noteIcon.managedProperty().bind(noteIcon.visibleProperty());
        header.setAlignment(Pos.BASELINE_LEFT);
        text.setFitToContent(true);
        text.setZoomBarVisible(false);
        // A note typed on several lines shows as typed, as in every chat.
        text.setKeepLineBreaks(true);
        text.convertSmileysProperty().bind(view.convertSmileysProperty());
        text.convertEmojiNamesProperty().bind(view.convertEmojiNamesProperty());
        text.getStyleClass().add("chat-text");
        bindTexts();
        text.setContextMenuCallback((items, place) -> view.actions().textMenuRequested(text, message, items));
        text.setOnLinkAction(address -> {
            Consumer<String> handler = view.getOnOpenLink();
            if (handler != null) {
                handler.accept(address);
            }
        });
        placeholderIcon.getStyleClass().add("chat-placeholder-icon");
        placeholder.getStyleClass().add("chat-placeholder");
        placeholder.setWrapText(true);
        chips = new ReactionChips(view);
        sign = new ImportanceSign(view);
        bar = new MessageBar(view);
        setBar(bar);
        quote = new ReplyQuote(view, this::contentChanges);
        setUpTrash();
    }

    /**
     * Binds the texts the text's Markdown view shows to the model's: its menu entries, a code block's copy button, the
     * tasks and the images.
     */
    private void bindTexts() {
        text.copyTextProperty().bind(texts.copyTextProperty());
        text.copyWithHeaderTextProperty().bind(texts.copyWithHeaderTextProperty());
        text.selectColumnTextProperty().bind(texts.selectColumnTextProperty());
        text.copyCodeTextProperty().bind(texts.copyCodeTextProperty());
        text.taskOpenTextProperty().bind(texts.taskOpenTextProperty());
        text.taskDoneTextProperty().bind(texts.taskDoneTextProperty());
        text.imageMissingTextProperty().bind(texts.imageMissingTextProperty());
        text.imageUnsupportedTextProperty().bind(texts.imageUnsupportedTextProperty());
        text.imageTooLargeTextProperty().bind(texts.imageTooLargeTextProperty());
        text.openImageTextProperty().bind(texts.openImageTextProperty());
        text.fitImageTextProperty().bind(texts.fitImageTextProperty());
        text.actualImageSizeTextProperty().bind(texts.actualImageSizeTextProperty());
        text.copyImageTextProperty().bind(texts.copyImageTextProperty());
        text.saveImageTextProperty().bind(texts.saveImageTextProperty());
    }

    /** Shows another message, or none. */
    void show(ChatMessage message) {
        if (this.message != null) {
            watch.clear();
            footWatch.clear();
            headerWatch.clear();
            text.markdownProperty().unbind();
            notVerified.visibleProperty().unbind();
            notVerified.tooltipProperty().unbind();
            markTooltip.textProperty().unbind();
            noteIcon.visibleProperty().unbind();
            noteIcon.accessibleHelpProperty().unbind();
            noteTooltip.textProperty().unbind();
        }
        this.message = message;
        showFile(message == null ? null : message.getFile());
        if (message == null) {
            showPerson(null, null);
            content = null;
            bubble.getChildren().clear();
            if (secretBox != null) {
                secretBox.show(null);
            }
            chips.show(null);
            sign.show(null);
            bar.show(null);
            quote.show(null);
            showTrash();
            showSearch();
            return;
        }
        setOwn(view.getModel().isReader(message.getAuthor()));
        showPerson(message.getAuthor(), message.getSentAt());
        notVerified.visibleProperty().bind(message.verifiedProperty().not());
        markTooltip.textProperty().bind(Bindings.createStringBinding(() -> markNotes(message),
                message.verificationNoteProperty(), message.noteProperty()));
        // The notes are null for none: the mark has no tooltip then.
        notVerified.tooltipProperty().bind(markTooltip.textProperty().map(notes -> markTooltip));
        noteIcon.visibleProperty().bind(Bindings.createBooleanBinding(() -> !ChatFx.isBlank(message.getNote()),
                message.noteProperty()));
        noteTooltip.textProperty().bind(message.noteProperty());
        noteIcon.accessibleHelpProperty().bind(message.noteProperty());
        header.getChildren().setAll(isOwn()
                ? List.of(notVerified, noteIcon, time, name)
                : List.of(name, time, noteIcon, notVerified));
        text.markdownProperty().bind(message.contentProperty().map(ChatFormat::shownMarkdown));
        // The content's kind decides what the bubble holds.
        watch.values(message.contentProperty(), message.deletedAtProperty(), message.readableProperty(),
                texts.deletedTextProperty(), texts.unreadableTextProperty(), view.onDeleteProperty(),
                message.replyToProperty(), view.convertSmileysProperty(), view.convertEmojiNamesProperty());
        watch.values(ChatFormat.formatTexts(texts));
        footWatch.map(message.getReactions());
        footWatch.values(message.importanceProperty());
        headerWatch.values(message.verifiedProperty(), message.verificationNoteProperty(), message.noteProperty());
        showContent();
        showSearch();
    }

    /**
     * What the tooltip of the mark <i>Not verified</i> holds: the message's verification note and its note, each that
     * is not blank, a blank line apart, so that a message without a note shows its verification note as before; null
     * for neither.
     */
    private static String markNotes(ChatMessage message) {
        String notes = Stream.of(message.getVerificationNote(), message.getNote())
                .filter(note -> !ChatFx.isBlank(note))
                .collect(Collectors.joining("\n\n"));
        return notes.isEmpty() ? null : notes;
    }

    /**
     * The card's height changes in place, as the list does not see by itself: the view keeps what the reader sees,
     * before the change reaches the list.
     */
    private void heightChanges() {
        view.cardChanges();
    }

    /**
     * The message's content changes, or its deletion, whether it can be read, which emojis it has, or the quote of the
     * message it answers: the bubble shows it in place.
     */
    private void contentChanges() {
        heightChanges();
        showContent();
    }

    /**
     * The message's reactions or its importance change: the chips, the sign and the bar beside the bubble show them in
     * place, and the rest of the bubble stays as it is.
     */
    private void footChanges() {
        heightChanges();
        showFoot();
        if (content != null) {
            showParts();
        }
        requestLayout();
    }

    @Override
    ImportanceSign importanceSign() {
        return sign;
    }

    /** Gives the chips, the sign and the bar beside the bubble the message as it is now. */
    private void showFoot() {
        boolean takesAnswers = view.takesAnswers(message);
        chips.show(takesAnswers ? message : null);
        sign.show(takesAnswers ? message.getImportance() : null);
        bar.show(message);
    }

    /**
     * Shows the message's content with the quote of the message it answers above it, and the chips of its reactions and
     * the sign of an important one below it, or the placeholder of a deleted message, with the time of the deletion, or
     * of a message the device cannot read.
     */
    private void showContent() {
        Instant deletedAt = message.getDeletedAt();
        boolean shown = deletedAt == null && message.isReadable();
        if (deletedAt != null) {
            placeholder.setText(ChatFormat.fill(texts.getDeletedText(), ChatFormat.time(texts, deletedAt)));
            placeholderIcon.setIconCode(BootstrapIcons.TRASH);
        } else if (!shown) {
            placeholder.setText(texts.getUnreadableText());
            placeholderIcon.setIconCode(BootstrapIcons.LOCK);
        }
        if (secretBox != null) {
            // A secret's value leaves the card with its message; content() gives it the message's secret again.
            secretBox.show(null);
        }
        showFoot();
        quote.show(shown ? message : null);
        content = shown ? content() : null;
        if (content != null) {
            showParts();
        }
        Region inBubble = shown ? parts : placeholder;
        if (bubble.getChildren().size() != 1 || bubble.getChildren().getFirst() != inBubble) {
            bubble.getChildren().setAll(inBubble);
        }
        bubble.pseudoClassStateChanged(PLACEHOLDER, !shown);
        showTrash();
        requestLayout();
    }

    // --- The file ----------------------------------------------------------------------------------------------------

    /** Shows a message's file on the file card, made at the first file, or lets go of the file before. */
    private void showFile(ChatFile file) {
        if (file != null && fileCard == null) {
            fileCard = new FileCard(view, false);
        }
        if (fileCard != null) {
            fileCard.show(file);
        }
    }

    /**
     * What the bubble of a message that can be read shows: its text, or its secret; for a message with a file the
     * file's card, with the content under it when there is one, a text only when it is not blank. A ring shows on a
     * line of its own, not on a card: for one the empty text, for the moment before its cell turns to the line.
     */
    private Region content() {
        Region content = switch (message.getContent()) {
            case ChatContent.Text caption when message.getFile() != null && caption.markdown().isBlank() -> null;
            case ChatContent.Text caption -> text;
            case ChatContent.Secret secret -> secret(secret);
            case ChatContent.Ring ring -> text;
            case null -> message.getFile() == null ? text : null;
        };
        if (message.getFile() == null) {
            return content;
        }
        if (content == null) {
            return fileCard;
        }
        fileAndText.getChildren().setAll(fileCard, content);
        return fileAndText;
    }

    /**
     * Puts the content into the bubble's parts, under the quote when the message is a reply, and over the chips when
     * it shows reactions and the sign when it is important, which make the bubble at least as wide; the parts that
     * stay keep their place.
     */
    private void showParts() {
        List<Node> shown = new ArrayList<>(4);
        if (!quote.isEmpty()) {
            shown.add(quote);
        }
        shown.add(content);
        if (!chips.isEmpty()) {
            shown.add(chips);
        }
        if (!sign.isEmpty()) {
            shown.add(sign);
        }
        if (!parts.getChildren().equals(shown)) {
            parts.getChildren().setAll(shown);
        }
    }

    /** A secret's box with the message's secret, under its label when it has one, which the text view shows. */
    private Region secret(ChatContent.Secret secret) {
        if (secretBox == null) {
            secretBox = new SecretBox(view);
        }
        secretBox.show(message);
        if (ChatFormat.shownMarkdown(secret) == null) {
            return secretBox;
        }
        labelAndSecret.getChildren().setAll(text, secretBox);
        return labelAndSecret;
    }

    /** Whether the bubble shows the text view: a text or a secret's label, alone or with a file or a secret. */
    private boolean showsText() {
        for (Parent parent = text.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == bubble) {
                return true;
            }
        }
        return false;
    }

    // --- The search --------------------------------------------------------------------------------------------------

    /**
     * Marks the search's current hit when it lies in the card's message: in its text with the text's own search, made
     * current by its number, or in its file's name; else takes the card's marks off, also those of the message the
     * card showed before.
     */
    void showSearch() {
        ConversationSearch search = view.conversationSearch();
        int match = message == null ? -1 : search.textMatch(message);
        if (match < 0) {
            if (text.getSearchText() != null) {
                text.clearSearch();
            }
        } else {
            text.setSearchDirection(SearchDirection.FORWARD);
            text.setSearchText(search.searchText());
            for (int step = 0; step < text.getSearchMatchCount() && text.getSearchMatchIndex() != match; step++) {
                text.nextSearchMatch();
            }
        }
        if (fileCard != null) {
            fileCard.markName(message != null && search.marksName(message));
        }
    }

    /**
     * The node of the search's current hit in the card: the mark of its text's current match, or its file's name; null
     * while the card marks nothing, or its text has not laid out its marks yet.
     */
    Node searchMark() {
        if (fileCard != null && fileCard.nameMarked()) {
            return fileCard.nameNode();
        }
        if (text.getSearchText() == null || !showsText()) {
            return null;
        }
        text.applyCss();
        text.layout();
        return text.lookup(".markdown-search-current");
    }

    /** Whether the bar beside the bubble shows. */
    ObservableBooleanValue barShown() {
        return bar.visibleProperty();
    }

    // --- The trash ---------------------------------------------------------------------------------------------------

    /**
     * The trash: the theme's icon button, out of the tab order, with its accessible text and the first line of its
     * tooltip bound to the same text, and below it the hint about the Shift click. A click asks before it deletes;
     * Shift and a click deletes at once.
     */
    private void setUpTrash() {
        MessageActions.makeTrash(trash, "chat-delete-button", texts, () -> view.actions().askDelete(message),
                () -> view.actions().delete(message));
    }

    /** The reader may delete the card's message (see {@link ChatView#canDelete}). */
    @Override
    boolean deletable() {
        return view.canDelete(message);
    }

    /** The bubble of a message that holds a code block, whose lines do not wrap, takes a larger share. */
    @Override
    double bubbleShare() {
        return showsText() && message.getContent() instanceof ChatContent.Text shown
                && ChatFormat.holdsCodeBlock(shown.markdown()) ? CODE_SHARE : TEXT_SHARE;
    }
}
