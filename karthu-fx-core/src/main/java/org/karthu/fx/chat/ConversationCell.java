package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * A row of the chat view's virtual list: it shows the row it is given, a message on a message's card, a ring as a
 * ring's line, a line of the history as a line, a file another device uploads on an arriving file's card, an upload on
 * an upload's card, or a group of files sent together on a group's card, and is given another as the reader scrolls.
 * The cell makes each kind of card once, when it first shows a row of that kind, and keeps it for its whole life, so
 * the list builds only as many cards as rows fit into the visible area. A message's or a group's card has the keyboard
 * focus while the cell is the list's focused row and the list has the focus. Above the card, the list's first row holds
 * the row that tells about older messages (loading, failed, or the start of the conversation), and the row of the first
 * unread message, or group of files, the line <i>New messages</i>. The bubble of the card whose message the view
 * flashes after a jump is {@code :flash}. The row's accessible help says who read an important message, as the sign in
 * its bubble does with its tooltip.
 */
final class ConversationCell extends ListCell<ConversationRow> {

    private final ChatView view;
    private MessageCard messageCard;
    private ArrivingCard arrivingCard;
    private UploadCard uploadCard;
    private GroupCard groupCard;
    private HistoryLine historyLine;
    private RingLine ringLine;
    /** The card, or the line, the cell shows, null while it shows no row. */
    private Region shown;
    /** The cell's content: the row about older messages, the unread line, and the card. */
    private final VBox box = new VBox() {
        /** As wide as the card wants: the rows above it never make the list wider. */
        @Override
        protected double computePrefWidth(double height) {
            return shown == null ? 0 : shown.prefWidth(height);
        }
    };
    private final InvalidationListener lineListener = observable -> showParts();
    private final InvalidationListener focusListener = observable -> showKeyboardFocus();
    private final InvalidationListener flashListener = observable -> showFlash();
    private Node olderRow;
    private Node line;
    /**
     * Watches what decides whether the cell's message shows on its card or as a ring's line: its content, its deletion
     * and whether the device reads it.
     */
    private final Watch kindWatch = new Watch(this::kindChanges);

    ConversationCell(ChatView view) {
        this.view = view;
        getStyleClass().add("chat-message-cell");
        setText(null);
        view.unreadLineProperty().addListener(new WeakInvalidationListener(lineListener));
        focusedProperty().addListener(focusListener);
        // Weakly: the view outlives the cells its list lets go.
        view.listFocused().addListener(new WeakInvalidationListener(focusListener));
        view.flashingProperty().addListener(new WeakInvalidationListener(flashListener));
    }

    /** The message the cell shows, null while it shows a file that is no message yet or no row. */
    ChatMessage message() {
        return !isEmpty() && getItem() instanceof ConversationRow.Message row ? row.message() : null;
    }

    /**
     * The card of the message the cell shows, null while it shows a file that is no message yet, a ring's line, or no
     * row.
     */
    MessageCard card() {
        return message() == null || shown != messageCard ? null : messageCard;
    }

    /** The card of the group of files the cell shows, null while it shows no group. */
    GroupCard groupCard() {
        return !isEmpty() && getItem() instanceof ConversationRow.Group ? groupCard : null;
    }

    /**
     * The card of the message or the group of files the cell shows, whose context menu the cell offers and which the
     * search brings into view; null while it shows neither.
     */
    BubbleCard bubbleCard() {
        MessageCard card = card();
        return card != null ? card : groupCard();
    }

    /**
     * The node of the search's current hit in the cell's card: the mark in a message's card, or the marked tile in a
     * group's; null while the card marks nothing, or the cell shows neither.
     */
    Node searchMark() {
        MessageCard card = card();
        GroupCard group = groupCard();
        return card != null ? card.searchMark() : group != null ? group.searchMark() : null;
    }

    @Override
    protected void updateItem(ConversationRow row, boolean empty) {
        super.updateItem(row, empty);
        ChatMessage message = null;
        ChatMessage ring = null;
        ChatLine history = null;
        ChatArrivingFile arriving = null;
        ChatFile upload = null;
        ConversationRow.Group group = null;
        switch (empty ? null : row) {
            case ConversationRow.Message(ChatMessage shownMessage) when showsAsRing(shownMessage) -> {
                ring = shownMessage;
                ringLine = ringLine != null ? ringLine : new RingLine(view.getModel());
                shown = ringLine;
            }
            case ConversationRow.Message(ChatMessage shownMessage) -> {
                message = shownMessage;
                messageCard = messageCard != null ? messageCard : messageCard();
                shown = messageCard;
            }
            case ConversationRow.Line(ChatLine shownLine) -> {
                history = shownLine;
                historyLine = historyLine != null ? historyLine : new HistoryLine(view.texts());
                shown = historyLine;
            }
            case ConversationRow.Arriving(ChatArrivingFile shownFile) -> {
                arriving = shownFile;
                arrivingCard = arrivingCard != null ? arrivingCard : new ArrivingCard(view);
                shown = arrivingCard;
            }
            case ConversationRow.Upload(ChatFile shownFile) -> {
                upload = shownFile;
                uploadCard = uploadCard != null ? uploadCard : new UploadCard(view);
                shown = uploadCard;
            }
            case ConversationRow.Group shownGroup -> {
                group = shownGroup;
                groupCard = groupCard != null ? groupCard : new GroupCard(view);
                shown = groupCard;
            }
            case null -> shown = null;
        }
        // Each card the cell made shows its kind's row or nothing, so the cards not shown let go of their old rows.
        if (messageCard != null) {
            messageCard.show(message);
        }
        if (historyLine != null) {
            historyLine.show(history);
        }
        if (ringLine != null) {
            ringLine.show(ring);
        }
        kindWatch.clear();
        ChatMessage watched = message != null ? message : ring;
        if (watched != null) {
            kindWatch.values(watched.contentProperty(), watched.deletedAtProperty(), watched.readableProperty());
        }
        if (arrivingCard != null) {
            arrivingCard.show(arriving);
        }
        if (uploadCard != null) {
            uploadCard.show(upload);
        }
        if (groupCard != null) {
            groupCard.show(group);
        }
        BubbleCard card = bubbleCard();
        accessibleHelpProperty().unbind();
        setAccessibleHelp(null);
        if (card != null) {
            accessibleHelpProperty().bind(card.importanceSign().spokenProperty());
        }
        showKeyboardFocus();
        showFlash();
        showParts();
        setGraphic(shown == null ? null : box);
    }

    /**
     * Whether a message shows as a ring's line rather than on a card: a ring the device reads that is not deleted. A
     * deleted ring shows on its card, as a deleted message does.
     */
    private static boolean showsAsRing(ChatMessage message) {
        return message.getContent() instanceof ChatContent.Ring && message.isReadable()
                && message.getDeletedAt() == null;
    }

    /**
     * The cell's message turns into a ring the device reads, or out of one, as by its deletion: the cell shows it the
     * other way, which changes its height in place.
     */
    private void kindChanges() {
        ChatMessage shownMessage = message();
        if (shownMessage != null && showsAsRing(shownMessage) != (shown == ringLine)) {
            view.cardChanges();
            updateItem(getItem(), false);
        }
    }

    /**
     * Lets the bubble of the row's card flash while the view flashes its message, after a jump to it: a message's
     * card, or the card of the group its file belongs to.
     */
    private void showFlash() {
        ChatMessage flashing = view.flashingProperty().get();
        boolean flash = flashing != null && switch (isEmpty() ? null : getItem()) {
            case ConversationRow.Message(ChatMessage message) -> message == flashing;
            case ConversationRow.Group group -> group.members().contains(new ConversationRow.Message(flashing));
            case null, default -> false;
        };
        if (messageCard != null) {
            messageCard.setFlash(shown == messageCard && flash);
        }
        if (groupCard != null) {
            groupCard.setFlash(shown == groupCard && flash);
        }
    }

    /**
     * Puts the parts of the row into it: the row about older messages above the list's first row, the line <i>New
     * messages</i> above the first unread message or group of files, and the card.
     */
    private void showParts() {
        if (shown == null) {
            box.getChildren().clear();
            return;
        }
        List<Node> parts = new ArrayList<>(3);
        if (getIndex() == 0) {
            if (olderRow == null) {
                olderRow = view.olderMessages().row();
            }
            parts.add(olderRow);
        }
        if (getItem().equals(view.unreadLineProperty().get())) {
            if (line == null) {
                line = new UnreadLine(view.texts());
            }
            parts.add(line);
        }
        parts.add(shown);
        if (!box.getChildren().equals(parts)) {
            box.getChildren().setAll(parts);
        }
    }

    /**
     * Gives the card of a message or of a group the keyboard focus while the cell is the focused row of the focused
     * list, which shows its trash.
     */
    private void showKeyboardFocus() {
        boolean focus = isFocused() && view.listFocused().getValue();
        if (messageCard != null) {
            messageCard.setKeyboardFocus(shown == messageCard && focus);
        }
        if (groupCard != null) {
            groupCard.setKeyboardFocus(shown == groupCard && focus);
        }
    }

    /**
     * The top node of the row's own part, below the row about older messages: the unread line, else the card; null
     * while the cell shows no row.
     */
    Node rowPart() {
        if (shown == null) {
            return null;
        }
        return line != null && box.getChildren().contains(line) ? line : shown;
    }

    /**
     * The card of the messages the cell shows. While the bar beside its bubble shows, the row lies on top of the rows
     * around it, which the bar may reach into: the list draws a later row over an earlier one otherwise.
     */
    private MessageCard messageCard() {
        MessageCard card = new MessageCard(view);
        card.barShown().addListener((observable, was, shown) -> setViewOrder(shown ? -1 : 0));
        return card;
    }

    /** Never shows as selected: the list shows a conversation, not rows to choose. */
    @Override
    public void updateSelected(boolean selected) {
        super.updateSelected(false);
    }
}
