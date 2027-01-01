package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventTarget;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;
import org.karthu.fx.markdown.MarkdownView;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * What the reader does with a message of the chat view: replying to it ({@link ChatView#reply}) and reacting to it
 * ({@link ChatView#react}) through <i>Reply</i> and the reactions at the top of the cards' context menu, and marking
 * their own as important ({@link ChatView#markImportant}) through the entry after them, while the message offers them,
 * copying its text, or a secret through the view's {@link SecretClipboard}, and deleting their own after a confirmation,
 * through the cards' context menu and the trash, or at once by a Shift click on the trash. The view keeps one for its
 * cards.
 *
 * <p>The cards' context menu ({@code chat-message-menu}) is the context menu of the view's list: a right click on a card
 * fills it for that card's message before the list shows it at the pointer; a request from the keyboard fills it for
 * the card with the keyboard focus and shows it at that card. The menu key and Shift+F10 make such a request, since
 * not every platform turns them into one (JavaFX on Linux does not). A right click on a card's text opens the text's own
 * menu instead, with its <i>Copy</i> for the selection, into which the card puts its entries. A group's card fills the
 * menu with what it offers for the whole group ({@link GroupCard#entries(ChatView, ConversationRow.Group)}), from a
 * right click and from the keyboard alike, and a right click on one of its tiles with what the tile offers for its file
 * and the mark of the whole group ({@link FileTile#entries(List)}). A message or a group with the keyboard focus that
 * the list has scrolled out of view still has its menu from the keyboard, shown where the request places it. An
 * upload's card, which is no message, has no menu, nor has a group's card or tile that offers nothing. A ring's line
 * offers <i>Delete</i> alone while the reader may delete the ring, and no menu otherwise.
 *
 * <p><i>Delete all</i> on a group of files, in its menu and on the trash beside its card, asks once for the reader's
 * messages of the group, <i>Delete these 3 files for everyone?</i>, also with Shift held ({@link #askDeleteAll(List)}).
 * The trash on a tile of the reader's sent file deletes as a message's trash does.
 *
 * <p>The confirmation is a {@link CustomDialog} with <i>Delete</i> and <i>Cancel</i>, <i>Cancel</i> the default, which
 * the view opens with {@link CustomDialog#show()}, so nothing waits for the answer, and only while the view lies in a
 * shown window. Elsewhere, as in the tests, it is built and asked without showing, and answered through its buttons.
 */
final class MessageActions {

    private final ChatView view;
    private final ListView<ConversationRow> list;
    private final ContextMenu menu = new ContextMenu();
    /** The confirmation the view asks at the moment; null while it asks none. */
    private CustomDialog confirmation;

    /** Gives the view's list of messages the cards' context menu. */
    MessageActions(ChatView view, ListView<ConversationRow> list) {
        this.view = view;
        this.list = list;
        menu.getStyleClass().add("chat-message-menu");
        list.setContextMenu(menu);
        // A filter: the request comes from a node of a card, which the list's cells hold.
        list.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::menuRequested);
        list.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
    }

    // --- The context menu --------------------------------------------------------------------------------------------

    /**
     * Fills the cards' context menu for a request from a message's card, a group's card or a tile of it, which the
     * list then shows at the pointer, or for a request from the keyboard at the list, for the row with the keyboard
     * focus, and shows it at that row's card, or where the request places it while the row is out of sight. A request
     * from an upload's card or from no card, as from below the last one, opens no menu, nor does a group's card or tile
     * that offers nothing.
     */
    private void menuRequested(ContextMenuEvent event) {
        ConversationCell cell = cellAround(event.getTarget());
        FileTile tile = cell == null ? null : tileAround(event.getTarget());
        List<MenuItem> entries;
        if (tile != null) {
            entries = tile.entries(cell.getItem() instanceof ConversationRow.Group group
                    ? GroupCard.markEntries(view, group) : List.of());
        } else if (cell != null) {
            entries = entries(cell.isEmpty() ? null : cell.getItem());
        } else if (event.isKeyboardTrigger()) {
            cell = focusedCell();
            // The focused row's menu, also while the row is out of sight.
            entries = entries(list.getFocusModel().getFocusedItem());
        } else {
            entries = List.of();
        }
        menu.getItems().setAll(entries);
        if (entries.isEmpty()) {
            event.consume();
        } else if (event.isKeyboardTrigger()) {
            // At the card, not where JavaFX places a request from the keyboard: a quarter into the list, half down.
            event.consume();
            showAt(cell, event);
        }
    }

    /** The entries for a row of the list: a message's or a group's, none for another or none. */
    private List<MenuItem> entries(ConversationRow row) {
        return switch (row) {
            case ConversationRow.Message(ChatMessage message) -> entries(message);
            case ConversationRow.Group group -> GroupCard.entries(view, group);
            case null, default -> List.of();
        };
    }

    /**
     * The menu key, and Shift+F10, request the context menu of the focus owner from the keyboard, as the platform does
     * on Windows: then the menu opens twice at the same place, which shows it once.
     */
    private void keyPressed(KeyEvent event) {
        if (ChatFx.isMenuKey(event) && event.getTarget() instanceof Node focusOwner) {
            event.consume();
            ChatFx.requestMenu(focusOwner);
        }
    }

    /**
     * Shows the menu at a card, below the top of its bubble, or where the request places it without a card; only in a
     * shown window.
     */
    private void showAt(ConversationCell cell, ContextMenuEvent request) {
        if (ChatFx.showingWindow(list) == null) {
            return;
        }
        Point2D point = cell == null || cell.bubbleCard() == null ? null : cell.bubbleCard().menuPoint();
        if (point == null) {
            menu.show(list, request.getScreenX(), request.getScreenY());
        } else {
            menu.show(cell, point.getX(), point.getY());
        }
    }

    /** The cell of the list's focused row while it is in sight, else null. */
    private ConversationCell focusedCell() {
        int index = list.getFocusModel().getFocusedIndex();
        for (Node node : list.lookupAll(".chat-message-cell")) {
            if (node instanceof ConversationCell cell && cell.getIndex() == index && cell.isVisible()
                    && !cell.isEmpty()) {
                return cell;
            }
        }
        return null;
    }

    /**
     * Puts a card's entries into the context menu of its text, which the text's Markdown view has filled with its own:
     * <i>Reply</i>, the reactions and the mark before them while the message offers them, set apart by a separator,
     * then the view's entries, of which the card's <i>Copy text</i> takes the place of <i>Copy Markdown</i>, which copies
     * the same text, and <i>Delete</i> follows.
     */
    void textMenuRequested(MarkdownView text, ChatMessage message, ObservableList<MenuItem> items) {
        if (message == null) {
            return;
        }
        items.removeIf(item -> !(item instanceof SeparatorMenuItem)
                && Objects.equals(item.getText(), text.getCopyMarkdownText()));
        items.addAll(0, replyReactionsAndMark(message));
        items.addAll(copyAndDelete(message));
    }

    /**
     * The entries for a message, never none: <i>Reply</i>, the reactions and the mark while the message offers them,
     * set apart by a separator, then <i>Copy text</i>, for a secret <i>Copy secret</i> in its place, and <i>Delete</i>
     * while the reader may delete it, set apart by a separator. Made anew for every opening, with the texts of the
     * moment.
     */
    private List<MenuItem> entries(ChatMessage message) {
        List<MenuItem> entries = new ArrayList<>(replyReactionsAndMark(message));
        entries.addAll(copyAndDelete(message));
        return entries;
    }

    /**
     * <i>Reply</i> while the message offers replying ({@link ChatView#canReply}), which opens a reply to it, the
     * entries of the reactions while it offers reacting ({@link ChatView#canReact}), and <i>Mark as important</i> or
     * <i>Remove important mark</i> while it offers the mark ({@link ChatView#canMarkImportant}), then a separator; none
     * else. One entry per reaction, named as in the texts, the reader's current one checked: choosing another gives the
     * reader that one, choosing the checked one takes it back.
     */
    private List<MenuItem> replyReactionsAndMark(ChatMessage message) {
        List<MenuItem> entries = new ArrayList<>();
        if (view.canReply(message)) {
            MenuItem reply = new MenuItem(view.texts().getReplyText());
            reply.setOnAction(event -> view.reply(message));
            entries.add(reply);
        }
        if (view.canReact(message)) {
            ChatReaction current = view.readersReaction(message);
            for (ChatReaction reaction : ChatReaction.all()) {
                CheckMenuItem entry = new CheckMenuItem(ReactionChips.nameProperty(view.texts(), reaction).get());
                entry.setSelected(reaction == current);
                entry.setOnAction(event -> view.react(message, reaction));
                entries.add(entry);
            }
        }
        if (view.canMarkImportant(message)) {
            entries.add(markEntry(view, message, message.getImportance() != null));
        }
        if (!entries.isEmpty()) {
            entries.add(new SeparatorMenuItem());
        }
        return entries;
    }

    /**
     * The entry that marks a message as important, or takes the mark off an important one.
     *
     * @param view      the view, whose handler gets the mark
     * @param message   the message the mark goes to, for a group of files the one that stands for it
     * @param important whether the message, or the group, is important now
     */
    static MenuItem markEntry(ChatView view, ChatMessage message, boolean important) {
        MenuItem entry = new MenuItem(important ? view.texts().getRemoveImportantMarkText()
                : view.texts().getMarkImportantText());
        entry.setOnAction(event -> view.markImportant(message, !important));
        return entry;
    }

    /**
     * <i>Copy text</i>, for a secret <i>Copy secret</i> in its place, and <i>Delete</i> while the reader may delete the
     * message, set apart by a separator; for a ring <i>Delete</i> alone, which has nothing to copy.
     */
    private List<MenuItem> copyAndDelete(ChatMessage message) {
        ChatTexts texts = view.texts();
        List<MenuItem> entries = new ArrayList<>();
        if (message.getContent() instanceof ChatContent.Secret) {
            MenuItem copy = new MenuItem(texts.getCopySecretText());
            copy.setDisable(message.getDeletedAt() != null);
            copy.setOnAction(event -> view.secretClipboard().copy(message));
            entries.add(copy);
        } else if (!(message.getContent() instanceof ChatContent.Ring)) {
            MenuItem copy = new MenuItem(texts.getCopyMessageText());
            String text = textToCopy(message);
            copy.setDisable(text == null);
            copy.setOnAction(event -> view.clipboard().setContent(Map.of(DataFormat.PLAIN_TEXT, text)));
            entries.add(copy);
        }
        if (view.canDelete(message)) {
            addDelete(entries, texts.getDeleteMessageText(), () -> askDelete(message));
        }
        return entries;
    }

    /**
     * Makes a button the trash of one message, a card's or a tile's: the theme's icon button, out of the tab order,
     * with its accessible text and the first line of its tooltip bound to <i>Delete for everyone</i>, and below it the
     * hint about the Shift click. A click asks before it deletes; Shift and a click deletes at once. A button does not
     * arm for a press with Shift, so its action never runs for that click, and the click itself deletes.
     *
     * @param trash      the button
     * @param styleClass its style class
     * @param texts      the view's texts
     * @param ask        what a click does: asks, then deletes
     * @param atOnce     what Shift and a click do: deletes without asking
     */
    static void makeTrash(Button trash, String styleClass, ChatTexts texts, Runnable ask, Runnable atOnce) {
        ChatFx.iconButton(trash, styleClass, BootstrapIcons.TRASH, texts.deleteMessageTooltipTextProperty());
        trash.getTooltip().textProperty().bind(Bindings.createStringBinding(() -> {
            String hint = texts.getDeleteAtOnceHintText();
            String text = texts.getDeleteMessageTooltipText();
            return hint == null || hint.isEmpty() ? text : text + "\n" + hint;
        }, texts.deleteMessageTooltipTextProperty(), texts.deleteAtOnceHintTextProperty()));
        trash.setOnAction(event -> ask.run());
        trash.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (isShiftClick(event)) {
                event.consume();
                atOnce.run();
            }
        });
    }

    /** Whether a click is a single primary click with Shift and no other modifier, still since its press. */
    static boolean isShiftClick(MouseEvent event) {
        return event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 1 && event.isStillSincePress()
                && event.isShiftDown() && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown();
    }

    /**
     * Adds an entry that deletes to the end of a context menu's entries, a message's, a tile's or a group's, set apart
     * by a separator from the entries before it, if there are any.
     */
    static void addDelete(List<MenuItem> entries, String text, Runnable delete) {
        MenuItem entry = new MenuItem(text);
        entry.setOnAction(event -> delete.run());
        if (!entries.isEmpty()) {
            entries.add(new SeparatorMenuItem());
        }
        entries.add(entry);
    }

    /**
     * The text <i>Copy text</i> copies: the Markdown of a message that is not deleted, which the device reads, and
     * whose text is not empty; else null.
     */
    private static String textToCopy(ChatMessage message) {
        if (message.getDeletedAt() == null && message.isReadable()
                && message.getContent() instanceof ChatContent.Text text && !text.markdown().isEmpty()) {
            return text.markdown();
        }
        return null;
    }

    /** The cell of the list around a node, null for none. */
    private static ConversationCell cellAround(EventTarget target) {
        for (Node node = target instanceof Node start ? start : null; node != null; node = node.getParent()) {
            if (node instanceof ConversationCell cell) {
                return cell;
            }
        }
        return null;
    }

    /** The tile of a group's card around a node, null for none. */
    private static FileTile tileAround(EventTarget target) {
        for (Node node = target instanceof Node start ? start : null; node != null; node = node.getParent()) {
            if (node instanceof FileTile tile) {
                return tile;
            }
        }
        return null;
    }


    // --- Deleting ----------------------------------------------------------------------------------------------------

    /**
     * Asks the reader whether to delete a message for everyone, and hands the host's message to the view's delete
     * handler of the moment once they confirm. Nothing while the reader may not delete it.
     */
    void askDelete(ChatMessage message) {
        if (!view.canDelete(message)) {
            return;
        }
        ChatTexts texts = view.texts();
        ask(texts.getDeleteMessageTitleText(), texts.getDeleteMessageQuestionText(), List.of(message));
    }

    /**
     * Asks the reader once whether to delete several messages for everyone, as <i>Delete all</i> on a group of files
     * does, and hands each to the view's delete handler of the moment once they confirm; the messages the reader may
     * not delete are left out. For one message it asks as {@link #askDelete(ChatMessage)} does, for none nothing.
     */
    void askDeleteAll(List<ChatMessage> messages) {
        List<ChatMessage> deletable = messages.stream().filter(view::canDelete).toList();
        if (deletable.size() == 1) {
            askDelete(deletable.getFirst());
        } else if (!deletable.isEmpty()) {
            ChatTexts texts = view.texts();
            ask(texts.getFileGroupDeleteAllTitleText(),
                    ChatFormat.fill(texts.getFileGroupDeleteAllQuestionText(), deletable.size()), deletable);
        }
    }

    /** Asks the confirmation with <i>Delete</i> and <i>Cancel</i>, which deletes the messages on <i>Delete</i>. */
    private void ask(String title, String question, List<ChatMessage> messages) {
        ChatTexts texts = view.texts();
        Window window = ChatFx.showingWindow(view);
        CustomDialog dialog = new CustomDialog.Builder(DialogType.CONFIRMATION)
                .owner(window)
                .title(title)
                .headerText(question)
                .yesButtonText(texts.getDeleteMessageText())
                .noButtonText(texts.getKeepMessageText())
                .defaultButton(DefaultButton.CANCEL)
                .build();
        Stage stage = dialog.getStage();
        // A button's action reaches the dialog's window after the button has set the answer: Enter, Escape and the
        // buttons. The window's close button answers nothing, and the window's hiding ends the question.
        stage.addEventHandler(ActionEvent.ACTION, event -> answered(dialog, messages));
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> forget(dialog));
        confirmation = dialog;
        if (window != null) {
            dialog.show();
        }
    }

    /** The reader answered the confirmation: the messages are deleted if they chose <i>Delete</i>. */
    private void answered(CustomDialog dialog, List<ChatMessage> messages) {
        forget(dialog);
        if (dialog.getResult() == DialogResult.YES) {
            messages.forEach(this::delete);
        }
    }

    /**
     * Deletes a message for everyone without asking, as the confirmed question and a Shift click on the trash do: hands
     * the host's message to the view's delete handler of the moment. Nothing while the reader may not delete it, such
     * as a message deleted meanwhile.
     */
    void delete(ChatMessage message) {
        Consumer<ChatMessage> handler = view.getOnDelete();
        if (view.canDelete(message) && handler != null) {
            handler.accept(message);
        }
    }

    private void forget(CustomDialog dialog) {
        if (confirmation == dialog) {
            confirmation = null;
        }
    }

    /** The confirmation asked at the moment, null while none: the tests' seam, since they show no window. */
    CustomDialog confirmation() {
        return confirmation;
    }
}
