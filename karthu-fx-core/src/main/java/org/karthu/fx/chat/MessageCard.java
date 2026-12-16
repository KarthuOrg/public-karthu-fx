package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.markdown.SearchDirection;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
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
 * block, and the card as high as its column or its avatar; the trash lies beside the bubble.
 */
final class MessageCard extends BubbleCard {

    /** The largest share of the list's width a bubble that holds a code block takes. */
    private static final double CODE_SHARE = 0.94;
    /** How far into the bubble the context menu opens from the keyboard. */
    private static final double MENU_OFFSET = 8;
    /** The space between the trash and the bubble. */
    private static final double TRASH_GAP = 6;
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
    private final Button trash = new Button();
    private final Watch watch = new Watch(this::showContent);
    /** The card of a message's file, made for the first message with a file the card shows. */
    private FileCard fileCard;
    /** The file's card above the text, for a message with a file and a content. */
    private final VBox fileAndText = new VBox();
    /** A secret's stars, or its value, with <i>Show</i>; made for the first secret the card shows. */
    private SecretBox secretBox;
    /** A secret's label over its box, for a secret with a label. */
    private final VBox labelAndSecret = new VBox();
    private ChatMessage message;
    /** Whether the pointer is on the card, which shows the trash. */
    private boolean pointerOn;
    /** Whether the card has the keyboard focus, which shows the trash too. */
    private boolean keyboardFocus;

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
            bubble.getChildren().clear();
            if (secretBox != null) {
                secretBox.show(null);
            }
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
                texts.deletedTextProperty(), texts.unreadableTextProperty(), view.onDeleteProperty());
        watch.values(ChatFormat.formatTexts(texts));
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
     * Shows the message's content, or the placeholder of a deleted message, with the time of the deletion, or of a
     * message the device cannot read.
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
        bubble.getChildren().setAll(shown ? content() : placeholder);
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
     * file's card, with the content under it when there is one, a text only when it is not blank.
     */
    private Region content() {
        Region content = switch (message.getContent()) {
            case ChatContent.Text caption when message.getFile() != null && caption.markdown().isBlank() -> null;
            case ChatContent.Text caption -> text;
            case ChatContent.Secret secret -> secret(secret);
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

    // --- The trash ---------------------------------------------------------------------------------------------------

    /**
     * The trash: the theme's icon button, out of the tab order, with its accessible text and the first line of its
     * tooltip bound to the same text, and below it the hint about the Shift click. It shows while the pointer is on the
     * card or the card has the keyboard focus. A click asks before it deletes; Shift and a click deletes at once. A
     * button does not arm for a press with Shift, so its action never runs for that click, and the click itself
     * deletes.
     */
    private void setUpTrash() {
        ChatFx.iconButton(trash, "chat-delete-button", BootstrapIcons.TRASH, texts.deleteMessageTooltipTextProperty());
        trash.getTooltip().textProperty().bind(Bindings.createStringBinding(() -> {
            String hint = texts.getDeleteAtOnceHintText();
            String text = texts.getDeleteMessageTooltipText();
            return hint == null || hint.isEmpty() ? text : text + "\n" + hint;
        }, texts.deleteMessageTooltipTextProperty(), texts.deleteAtOnceHintTextProperty()));
        trash.setOnAction(event -> view.actions().askDelete(message));
        trash.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (isShiftClick(event)) {
                event.consume();
                view.actions().delete(message);
            }
        });
        addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            pointerOn = true;
            showTrash();
        });
        addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pointerOn = false;
            showTrash();
        });
    }

    /** Whether a click is a single primary click with Shift and no other modifier, still since its press. */
    private static boolean isShiftClick(MouseEvent event) {
        return event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 1 && event.isStillSincePress()
                && event.isShiftDown() && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown();
    }

    /** Tells the card whether it has the keyboard focus: its row is the list's focused one, and the list has it. */
    void setKeyboardFocus(boolean focus) {
        keyboardFocus = focus;
        showTrash();
    }

    /**
     * Puts the trash on the card while the reader may delete its message (see {@link ChatView#canDelete}), and shows
     * it while the pointer is on the card or the card has the keyboard focus.
     */
    private void showTrash() {
        boolean deletable = view.canDelete(message);
        if (deletable != hasTrash()) {
            if (deletable) {
                getChildren().add(trash);
            } else {
                getChildren().remove(trash);
            }
            requestLayout();
        }
        trash.setVisible(pointerOn || keyboardFocus);
    }

    private boolean hasTrash() {
        return getChildren().contains(trash);
    }

    /**
     * Where the card's context menu opens from the keyboard, on the screen: a little into the bubble and a line below
     * its top. Null while the card is in no window.
     */
    Point2D menuPoint() {
        return bubble.localToScreen(MENU_OFFSET, Math.min(bubble.getHeight(), AVATAR_SIZE));
    }

    /** The bubble of a message that holds a code block, whose lines do not wrap, takes a larger share. */
    @Override
    double bubbleShare() {
        return showsText() && message.getContent() instanceof ChatContent.Text shown
                && ChatFormat.holdsCodeBlock(shown.markdown()) ? CODE_SHARE : TEXT_SHARE;
    }

    /** The room the trash takes beside the bubble, with its gap; none while the card has no trash. */
    @Override
    double besideRoom() {
        return hasTrash() ? snapSizeX(trash.prefWidth(-1)) + TRASH_GAP : 0;
    }

    /**
     * The trash beside the bubble towards the middle, which is its left for the reader's own cards, the only ones with
     * a trash; centred on the bubble's first line, so it stays in sight beside a long text.
     */
    @Override
    void layoutBeside(double bubbleX, double bubbleY, double bubbleHeight) {
        if (hasTrash()) {
            double trashWidth = snapSizeX(trash.prefWidth(-1));
            double trashHeight = snapSizeY(trash.prefHeight(-1));
            double trashY = bubbleY + Math.max(0, (Math.min(bubbleHeight, AVATAR_SIZE) - trashHeight) / 2);
            trash.resizeRelocate(bubbleX - TRASH_GAP - trashWidth, trashY, trashWidth, trashHeight);
        }
    }
}
