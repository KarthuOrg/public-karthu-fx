package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.markdown.SearchDirection;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

/**
 * The card of one message: the author's avatar beside a column of the header line (display name, time and, for a
 * message that is not verified, the mark <i>Not verified</i>) and the bubble with the message's text, rendered by a
 * {@link MarkdownView} fitted to its content, or with a placeholder for a deleted or unreadable message
 * ({@code :placeholder} on the bubble). Others' cards sit on the left with the avatar first, the reader's own on the
 * right with the avatar last ({@code :own}), their header line mirrored.
 *
 * <p>A card is reused for another message as the list scrolls: {@link #show(ChatMessage)} takes the new one and lets
 * go of the old one. It follows every change of its message, its author and the texts, through bindings and weak
 * listeners, so the model never holds on to it. It lays itself out: the bubble is as wide as its text, at most a share
 * of the list's width, and the card as high as its column or its avatar.
 */
final class MessageCard extends Region {

    /** The diameter of a card's avatar. */
    static final double AVATAR_SIZE = 32;
    /** The space between the avatar and the column. */
    static final double AVATAR_GAP = 10;
    /** The space between the header line and the bubble. */
    static final double LINE_GAP = 3;
    /** The largest share of the list's width a bubble of text takes. */
    static final double TEXT_SHARE = 0.72;
    /** The largest share of the list's width a bubble that holds a code block takes. */
    private static final double CODE_SHARE = 0.94;
    /** How far into the bubble the context menu opens from the keyboard. */
    private static final double MENU_OFFSET = 8;
    /** The space between the trash and the bubble. */
    private static final double TRASH_GAP = 6;
    /** The widest a tooltip of a sentence or two gets before it wraps. */
    private static final double TOOLTIP_WIDTH = 380;
    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");
    private static final PseudoClass PLACEHOLDER = PseudoClass.getPseudoClass("placeholder");

    private final ChatView view;
    private final ChatTexts texts;
    private final Avatar avatar = new Avatar(AVATAR_SIZE);
    private final Label name = new Label();
    private final Tooltip nameTooltip = new Tooltip();
    private final Label time = new Label();
    private final Label notVerified = new Label();
    private final Tooltip noteTooltip = new Tooltip();
    private final HBox header = new HBox();
    private final StackPane bubble = new StackPane();
    private final MarkdownView text = new MarkdownView();
    private final FontIcon placeholderIcon = new FontIcon();
    private final Label placeholder = new Label(null, placeholderIcon);
    private final Button trash = new Button();
    private final Watch watch = new Watch(this::showContent);
    /** The card of a message's file, made for the first message with a file the card shows. */
    private FileCard fileCard;
    /** The file's card above the text, for a message with a file and a text. */
    private final VBox fileAndText = new VBox();
    private ChatMessage message;
    private boolean own;
    /** Whether the pointer is on the card, which shows the trash. */
    private boolean pointerOn;
    /** Whether the card has the keyboard focus, which shows the trash too. */
    private boolean keyboardFocus;

    MessageCard(ChatView view) {
        this.view = view;
        this.texts = view.getModel().getTexts();
        getStyleClass().add("chat-card");
        name.getStyleClass().add("chat-name");
        name.setTooltip(nameTooltip);
        time.getStyleClass().add("chat-time");
        time.setMinWidth(USE_PREF_SIZE);
        FontIcon shield = FontIcon.of(BootstrapIcons.SHIELD_EXCLAMATION);
        shield.getStyleClass().add("chat-not-verified-icon");
        notVerified.setGraphic(shield);
        notVerified.getStyleClass().add("chat-not-verified");
        notVerified.setMinWidth(USE_PREF_SIZE);
        notVerified.textProperty().bind(texts.notVerifiedTextProperty());
        notVerified.managedProperty().bind(notVerified.visibleProperty());
        noteTooltip.setWrapText(true);
        noteTooltip.setMaxWidth(TOOLTIP_WIDTH);
        header.getStyleClass().add("chat-card-header");
        header.setAlignment(Pos.BASELINE_LEFT);
        text.setFitToContent(true);
        text.setZoomBarVisible(false);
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
        bubble.getStyleClass().add("chat-bubble");
        getChildren().addAll(avatar, header, bubble);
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
            name.textProperty().unbind();
            nameTooltip.textProperty().unbind();
            notVerified.visibleProperty().unbind();
            notVerified.tooltipProperty().unbind();
            noteTooltip.textProperty().unbind();
        }
        this.message = message;
        showFile(message == null ? null : message.getFile());
        if (message == null) {
            avatar.showPerson(null);
            bubble.getChildren().clear();
            showTrash();
            showSearch();
            return;
        }
        ChatPerson author = message.getAuthor();
        own = view.isMine(author);
        pseudoClassStateChanged(OWN, own);
        avatar.showPerson(author);
        name.textProperty().bind(author.displayNameProperty());
        nameTooltip.textProperty().bind(Bindings.createStringBinding(
                () -> ChatFormat.fill(texts.getPersonTooltipText(), author.getFullName(), author.getId()),
                texts.personTooltipTextProperty(), author.fullNameProperty()));
        Instant sentAt = message.getSentAt();
        time.textProperty().bind(Bindings.createStringBinding(() -> ChatFormat.time(texts, sentAt),
                ChatFormat.formatTexts(texts)));
        notVerified.visibleProperty().bind(message.verifiedProperty().not());
        noteTooltip.textProperty().bind(message.verificationNoteProperty());
        notVerified.tooltipProperty().bind(Bindings.createObjectBinding(() -> {
            String note = message.getVerificationNote();
            return note == null || note.isBlank() ? null : noteTooltip;
        }, message.verificationNoteProperty()));
        header.getChildren().setAll(own ? List.of(notVerified, time, name) : List.of(name, time, notVerified));
        text.markdownProperty().bind(message.textProperty());
        watch.values(message.deletedAtProperty(), message.readableProperty(), texts.deletedTextProperty(),
                texts.unreadableTextProperty(), view.onDeleteProperty());
        watch.values(ChatFormat.formatTexts(texts));
        if (message.getFile() != null) {
            // Whether the file has a text under it.
            watch.values(message.textProperty());
        }
        showContent();
        showSearch();
    }

    /**
     * Shows the message's text, or the placeholder of a deleted message, with the time of the deletion, or of a message
     * the device cannot read.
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
     * What the bubble of a message that can be read shows: its text; for a message with a file the file's card, with
     * the text under it when there is one.
     */
    private Region content() {
        if (message.getFile() == null) {
            return text;
        }
        String caption = message.getText();
        if (caption == null || caption.isBlank()) {
            return fileCard;
        }
        fileAndText.getChildren().setAll(fileCard, text);
        return fileAndText;
    }

    /** Whether the bubble shows the message's text, alone or under its file. */
    private boolean showsText() {
        return bubble.getChildren().contains(text) || bubble.getChildren().contains(fileAndText);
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
     * The trash: the theme's icon button, out of the tab order, with its tooltip and accessible text bound to the same
     * text. It shows while the pointer is on the card or the card has the keyboard focus.
     */
    private void setUpTrash() {
        trash.getStyleClass().addAll("icon-button", "chat-delete-button");
        trash.setGraphic(FontIcon.of(BootstrapIcons.TRASH));
        trash.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(texts.deleteMessageTooltipTextProperty());
        trash.setTooltip(tooltip);
        trash.accessibleTextProperty().bind(texts.deleteMessageTooltipTextProperty());
        trash.setOnAction(event -> view.actions().askDelete(message));
        addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            pointerOn = true;
            showTrash();
        });
        addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pointerOn = false;
            showTrash();
        });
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

    /** The room the trash takes beside the bubble, with its gap; none while the card has no trash. */
    private double trashRoom() {
        return hasTrash() ? snapSizeX(trash.prefWidth(-1)) + TRASH_GAP : 0;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** Small: the card takes the width the list gives it and never makes the list scroll sideways. */
    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + AVATAR_SIZE + AVATAR_GAP + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double cardWidth = width < 0 ? computePrefWidth(-1) : width;
        double bubbleWidth = bubbleWidth(cardWidth);
        double column = snapSizeY(header.prefHeight(-1)) + LINE_GAP + snapSizeY(bubble.prefHeight(bubbleWidth));
        return snappedTopInset() + Math.max(AVATAR_SIZE, column) + snappedBottomInset();
    }

    @Override
    protected void layoutChildren() {
        double left = snappedLeftInset();
        double top = snappedTopInset();
        double room = room(getWidth());
        double bubbleWidth = bubbleWidth(getWidth());
        double bubbleHeight = snapSizeY(bubble.prefHeight(bubbleWidth));
        double headerWidth = snapSizeX(Math.min(header.prefWidth(-1), room));
        double headerHeight = snapSizeY(header.prefHeight(-1));
        double avatarX = own ? getWidth() - snappedRightInset() - AVATAR_SIZE : left;
        double columnRight = avatarX - AVATAR_GAP;
        double columnLeft = left + AVATAR_SIZE + AVATAR_GAP;
        avatar.resizeRelocate(avatarX, top, AVATAR_SIZE, AVATAR_SIZE);
        header.resizeRelocate(own ? columnRight - headerWidth : columnLeft, top, headerWidth, headerHeight);
        double bubbleX = own ? columnRight - bubbleWidth : columnLeft;
        double bubbleY = top + headerHeight + LINE_GAP;
        bubble.resizeRelocate(bubbleX, bubbleY, bubbleWidth, bubbleHeight);
        if (hasTrash()) {
            // Beside the bubble towards the middle, which is its left for the reader's own cards, the only ones with a
            // trash; centred on the bubble's first line, so it stays in sight beside a long text.
            double trashWidth = snapSizeX(trash.prefWidth(-1));
            double trashHeight = snapSizeY(trash.prefHeight(-1));
            double trashY = bubbleY + Math.max(0, (Math.min(bubbleHeight, AVATAR_SIZE) - trashHeight) / 2);
            trash.resizeRelocate(bubbleX - TRASH_GAP - trashWidth, trashY, trashWidth, trashHeight);
        }
    }

    /** The room beside the avatar at a width of the card. */
    private double room(double width) {
        return Math.max(0, width - snappedLeftInset() - snappedRightInset() - AVATAR_SIZE - AVATAR_GAP);
    }

    /**
     * The bubble's width in a card of the given width, which is the list's: as wide as its text, at most its share of
     * the card's width, larger for a message that holds a code block, whose lines do not wrap, and never wider than
     * the room beside the avatar and the trash.
     */
    private double bubbleWidth(double cardWidth) {
        boolean code = showsText() && ChatFormat.holdsCodeBlock(message.getText());
        double share = cardWidth * (code ? CODE_SHARE : TEXT_SHARE);
        double most = Math.max(0, Math.min(room(cardWidth) - trashRoom(), share));
        return snapSizeX(Math.min(bubble.prefWidth(-1), most));
    }
}
