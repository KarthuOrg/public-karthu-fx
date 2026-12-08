package org.karthu.fx.chat;

import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.event.EventTarget;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.PickResult;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;
import org.karthu.fx.markdown.MarkdownView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * What the reader does with a message of the chat view: copying its text, and deleting their own after a confirmation,
 * through the cards' context menu and the trash. The view keeps one for its cards.
 *
 * <p>The cards' context menu ({@code chat-message-menu}) is the context menu of the view's list: a right click on a card
 * fills it for that card's message before the list shows it at the pointer; a request from the keyboard fills it for
 * the card with the keyboard focus and shows it at that card. The menu key and Shift+F10 make such a request, since
 * not every platform turns them into one (JavaFX on Linux does not). A right click on a card's text opens the text's own
 * menu instead, with its <i>Copy</i> for the selection, into which the card puts its entries.
 *
 * <p>The confirmation is a {@link CustomDialog} with <i>Delete</i> and <i>Cancel</i>, <i>Cancel</i> the default, which
 * the view opens with {@link CustomDialog#show()}, so nothing waits for the answer, and only while the view lies in a
 * shown window. Elsewhere, as in the tests, it is built and asked without showing, and answered through its buttons.
 */
final class MessageActions {

    private final ChatView view;
    private final ListView<ChatMessage> list;
    private final ContextMenu menu = new ContextMenu();
    /** Where a copied text goes: the system clipboard, a recorder in the tests. */
    private Consumer<String> clipboard = MessageActions::putOnSystemClipboard;
    /** The confirmation the view asks at the moment; null while it asks none. */
    private CustomDialog confirmation;

    /** Gives the view's list of messages the cards' context menu. */
    MessageActions(ChatView view, ListView<ChatMessage> list) {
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
     * Fills the cards' context menu for a request from a card, which the list then shows at the pointer, or for a
     * request from the keyboard at the list, for the card with the keyboard focus, and shows it at that card. A request
     * from no card, as from below the last one, opens no menu.
     */
    private void menuRequested(ContextMenuEvent event) {
        MessageCell cell = cellAround(event.getTarget());
        ChatMessage message;
        if (cell != null) {
            message = cell.isEmpty() ? null : cell.getItem();
        } else {
            message = event.isKeyboardTrigger() ? list.getFocusModel().getFocusedItem() : null;
            cell = focusedCell();
        }
        if (message == null) {
            event.consume();
            return;
        }
        menu.getItems().setAll(entries(message));
        if (event.isKeyboardTrigger()) {
            // At the card, not where JavaFX places a request from the keyboard: a quarter into the list, half down.
            event.consume();
            showAt(cell, event);
        }
    }

    /**
     * The menu key, and Shift+F10, request the context menu of the focus owner from the keyboard, as the platform does
     * on Windows: then the menu opens twice at the same place, which shows it once.
     */
    private void keyPressed(KeyEvent event) {
        boolean menuKey = event.getCode() == KeyCode.CONTEXT_MENU
                || (event.getCode() == KeyCode.F10 && event.isShiftDown() && !event.isShortcutDown()
                && !event.isAltDown());
        if (!menuKey || !(event.getTarget() instanceof Node focusOwner)) {
            return;
        }
        event.consume();
        Bounds bounds = focusOwner.localToScene(focusOwner.getLayoutBounds());
        double x = bounds.getMinX() + bounds.getWidth() / 4;
        double y = bounds.getCenterY();
        Point2D screen = focusOwner.localToScreen(focusOwner.sceneToLocal(x, y));
        Event.fireEvent(focusOwner, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y,
                screen == null ? x : screen.getX(), screen == null ? y : screen.getY(), true,
                new PickResult(focusOwner, x, y)));
    }

    /**
     * Shows the menu at a card, below the top of its bubble, or where the request places it without a card; only in a
     * shown window.
     */
    private void showAt(MessageCell cell, ContextMenuEvent request) {
        Scene scene = list.getScene();
        Window window = scene == null ? null : scene.getWindow();
        if (window == null || !window.isShowing()) {
            return;
        }
        Point2D point = cell == null ? null : cell.card().menuPoint();
        if (point == null) {
            menu.show(list, request.getScreenX(), request.getScreenY());
        } else {
            menu.show(cell, point.getX(), point.getY());
        }
    }

    /** The cell of the list's focused row while it is in sight, else null. */
    private MessageCell focusedCell() {
        int index = list.getFocusModel().getFocusedIndex();
        for (Node node : list.lookupAll(".chat-message-cell")) {
            if (node instanceof MessageCell cell && cell.getIndex() == index && cell.isVisible() && !cell.isEmpty()) {
                return cell;
            }
        }
        return null;
    }

    /**
     * Puts a card's entries into the context menu of its text, which the text's Markdown view has filled with its own:
     * the card's <i>Copy text</i> takes the place of the view's <i>Copy Markdown</i>, which copies the same text, and
     * <i>Delete</i> follows.
     */
    void textMenuRequested(MarkdownView text, ChatMessage message, ObservableList<MenuItem> items) {
        if (message == null) {
            return;
        }
        items.removeIf(item -> !(item instanceof SeparatorMenuItem)
                && Objects.equals(item.getText(), text.getCopyMarkdownText()));
        items.addAll(entries(message));
    }

    /**
     * The entries for a message: <i>Copy text</i>, and <i>Delete</i> while the reader may delete it, set apart by a
     * separator. Made anew for every opening, with the texts of the moment.
     */
    private List<MenuItem> entries(ChatMessage message) {
        ChatTexts texts = view.getModel().getTexts();
        List<MenuItem> entries = new ArrayList<>();
        MenuItem copy = new MenuItem(texts.getCopyMessageText());
        copy.setDisable(!hasText(message));
        copy.setOnAction(event -> clipboard.accept(message.getText()));
        entries.add(copy);
        if (view.canDelete(message)) {
            MenuItem delete = new MenuItem(texts.getDeleteMessageText());
            delete.setOnAction(event -> askDelete(message));
            entries.add(new SeparatorMenuItem());
            entries.add(delete);
        }
        return entries;
    }

    /** Whether a message has a text to copy: it is not deleted, the device reads it, and its text is not empty. */
    private static boolean hasText(ChatMessage message) {
        String text = message.getText();
        return message.getDeletedAt() == null && message.isReadable() && text != null && !text.isEmpty();
    }

    /** Puts a text on the system clipboard, as plain text. */
    private static void putOnSystemClipboard(String text) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
    }

    /** Replaces where copied text goes: the tests' seam, so that no test touches the clipboard of its machine. */
    void setClipboard(Consumer<String> replacement) {
        clipboard = replacement;
    }

    /** The cell of the list around a node, null for none. */
    private static MessageCell cellAround(EventTarget target) {
        for (Node node = target instanceof Node start ? start : null; node != null; node = node.getParent()) {
            if (node instanceof MessageCell cell) {
                return cell;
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
        ChatTexts texts = view.getModel().getTexts();
        Scene scene = view.getScene();
        Window window = scene == null ? null : scene.getWindow();
        CustomDialog dialog = new CustomDialog.Builder(DialogType.CONFIRMATION)
                .owner(window)
                .title(texts.getDeleteMessageTitleText())
                .headerText(texts.getDeleteMessageQuestionText())
                .yesButtonText(texts.getDeleteMessageText())
                .noButtonText(texts.getKeepMessageText())
                .defaultButton(DefaultButton.CANCEL)
                .build();
        Stage stage = dialog.getStage();
        // A button's action reaches the dialog's window after the button has set the answer: Enter, Escape and the
        // buttons. The window's close button answers nothing, and the window's hiding ends the question.
        stage.addEventHandler(ActionEvent.ACTION, event -> answered(dialog, message));
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> forget(dialog));
        confirmation = dialog;
        if (window != null && window.isShowing()) {
            dialog.show();
        }
    }

    /** The reader answered the confirmation: the delete handler gets the message if they chose <i>Delete</i>. */
    private void answered(CustomDialog dialog, ChatMessage message) {
        forget(dialog);
        Consumer<ChatMessage> handler = view.getOnDelete();
        if (dialog.getResult() == DialogResult.YES && handler != null) {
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
