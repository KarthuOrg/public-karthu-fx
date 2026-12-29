package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.dialog.CustomDialog;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.uncaught;

/**
 * Deleting a message in the chat view through its public interface, driven by a small test host in a themed scene that
 * is never shown: the trash on the reader's own cards, under the pointer and on the keyboard focus, the confirmation
 * with <i>Cancel</i> the default, Shift and a click on the trash deleting without it, the cards' context menu with
 * <i>Delete</i>, which always asks, and <i>Copy text</i>, and a deletion the host sets later. The tests run on the
 * JavaFX Application Thread, where the confirmation's window has to be made even though it is never shown.
 */
@ExtendWith(OnFxThread.class)
class ChatViewDeletingTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @BeforeEach
    void forgetDeleted() {
        DELETED.clear();
    }

    @Test
    @DisplayName("the trash shows on the reader's own card while the pointer is on it, never on another's card")
    void trashOnOwnCardsUnderThePointer() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region mine = card(view, "Hi Anna");
        Region annas = card(view, "Hello Lena");

        assertFalse(trashShown(mine), "at rest");
        pointer(mine, MouseEvent.MOUSE_ENTERED);
        assertTrue(trashShown(mine), "under the pointer");
        assertTrue(sceneBounds(trash(mine)).getMaxX() <= sceneBounds(shownBubble(mine)).getMinX(),
                "beside the bubble, towards the middle");
        pointer(mine, MouseEvent.MOUSE_EXITED);
        assertFalse(trashShown(mine), "the pointer left");

        pointer(annas, MouseEvent.MOUSE_ENTERED);
        assertNull(trash(annas), "no trash on another's card");
    }

    @Test
    @DisplayName("a wide code message of the reader's own leaves room for the trash beside it, inside the view")
    void trashBesideWideCode() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String code = "Look:\n\n```java\nint answer = compute(\"" + "x".repeat(150) + "\");\n```";
        host.write(room, host.me, code);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region mine = card(view, code);
        pointer(mine, MouseEvent.MOUSE_ENTERED);

        Bounds trash = sceneBounds(trash(mine));
        Bounds bubble = sceneBounds(shownBubble(mine));
        assertTrue(trash.getMaxX() <= bubble.getMinX(), () -> "trash " + trash + ", bubble " + bubble);
        assertTrue(trash.getMinX() >= sceneBounds(view).getMinX(), () -> "trash " + trash);
        assertTrue(bubble.getWidth() / view.getWidth() > 0.8, () -> "bubble " + bubble);
    }

    @Test
    @DisplayName("the trash shows on the reader's own card while it has the keyboard focus in the list, and goes with"
            + " the focus")
    void trashOnKeyboardFocus() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.me, "Hi Anna");
        host.write(room, host.anna, "Bye");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Node list = view.lookup(".chat-messages");
        list.requestFocus();

        press(list, KeyCode.END);
        assertFalse(trashShown(card(view, "Hi Anna")), "the focus on Anna's last message");

        press(list, KeyCode.UP);
        assertTrue(trashShown(card(view, "Hi Anna")), "the focus on the reader's message");

        press(list, KeyCode.UP);
        assertFalse(trashShown(card(view, "Hi Anna")), "the focus moved on");

        press(list, KeyCode.DOWN);
        assertTrue(trashShown(card(view, "Hi Anna")));

        view.getScene().getRoot().requestFocus();
        relayOut(view);
        assertFalse(trashShown(card(view, "Hi Anna")), "the list lost the focus");
    }

    @Test
    @DisplayName("the trash asks Delete this message for everyone? with Cancel and Delete, Cancel the default and"
            + " focused: Enter and Cancel keep the message, Delete hands the host's message to onDelete")
    void trashAsksBeforeDeleting() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region mine = card(view, "Hi Anna");
        pointer(mine, MouseEvent.MOUSE_ENTERED);

        trash(mine).fire();

        Scene dialog = confirmation(view);
        assertEquals("Delete message", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Delete this message for everyone?",
                ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Cancel", "Delete"), buttonTexts(dialog));
        Button cancel = button(dialog, "Cancel");
        assertTrue(cancel.isDefaultButton(), "Cancel is the default");
        assertSame(cancel, dialog.getFocusOwner(), "Cancel has the focus");

        press(dialog.getFocusOwner(), KeyCode.ENTER);

        assertEquals(List.of(), DELETED, "Enter cancelled");
        assertNull(view.confirmation(), "answered");

        trash(mine).fire();
        button(confirmation(view), "Cancel").fire();

        assertEquals(List.of(), DELETED, "Cancel cancelled");

        trash(mine).fire();
        button(confirmation(view), "Delete").fire();

        assertEquals(1, DELETED.size());
        assertSame(hi, DELETED.get(0), "the host's own message");
        assertNull(view.confirmation());
    }

    @Test
    @DisplayName("Shift and a click on the trash deletes the reader's message for everyone at once: the host's message"
            + " goes to onDelete once, and no question opens")
    void shiftClickDeletesAtOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region mine = card(view, "Hi Anna");
        pointer(mine, MouseEvent.MOUSE_ENTERED);

        mouseClick(trash(mine), true);

        assertEquals(List.of(hi), DELETED);
        assertNull(view.confirmation(), "no question");
    }

    @Test
    @DisplayName("a click on the trash without Shift asks as before, and Cancel deletes nothing")
    void plainClickAsks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region mine = card(view, "Hi Anna");
        pointer(mine, MouseEvent.MOUSE_ENTERED);

        mouseClick(trash(mine), false);

        button(confirmation(view), "Cancel").fire();
        assertEquals(List.of(), DELETED);
        assertNull(view.confirmation());
    }

    @Test
    @DisplayName("the context menu's Delete asks also with Shift held, and also right after a Shift click on the trash")
    void menuDeleteAlwaysAsks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage first = host.write(room, host.me, "First");
        ChatMessage second = host.write(room, host.me, "Second");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        Region firstCard = card(view, "First");
        pointer(firstCard, MouseEvent.MOUSE_ENTERED);
        mouseClick(trash(firstCard), true);
        assertEquals(List.of(first), DELETED);

        Region secondCard = card(view, "Second");
        shiftPressed(avatar(secondCard), MouseButton.SECONDARY);
        entry(rightClick(avatar(secondCard)), "Delete").fire();

        assertEquals(List.of(first), DELETED, "not before the confirmation");
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(first, second), DELETED);
    }

    @Test
    @DisplayName("a right click on a card opens its context menu: Copy text, and Delete on the reader's own message,"
            + " which asks before it deletes")
    void contextMenuByRightClick() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));

        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Hello Lena")))));
        ContextMenu menu = rightClick(avatar(card(view, "Hi Anna")));
        assertEquals(List.of("Copy text", "", "Delete"), entries(menu));
        assertTrue(menu.getStyleClass().contains("chat-message-menu"));

        entry(menu, "Delete").fire();
        assertEquals(List.of(), DELETED, "not before the confirmation");
        button(confirmation(view), "Delete").fire();

        assertEquals(List.of(hi), DELETED);
    }

    @Test
    @DisplayName("Copy text copies the message's Markdown text as written; a deleted or unreadable message has none to"
            + " copy, and the reader's deleted message no Delete")
    void copyText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello **Lena**,\n\n- one\n- two");
        host.write(room, host.me, "Gone").setDeletedAt(ChatTestHost.today(10, 15));
        host.write(room, host.anna, null);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        TestClipboard clipboard = TestClipboard.on(view);

        entry(rightClick(avatar(card(view, "Hello **Lena**,\n\n- one\n- two"))), "Copy text").fire();

        assertEquals(List.of("Hello **Lena**,\n\n- one\n- two"), clipboard.texts());

        ContextMenu deleted = rightClick(avatar(card(view, "Deleted at 10:15")));
        assertEquals(List.of("Copy text"), entries(deleted), "no Delete for a deleted message");
        assertTrue(entry(deleted, "Copy text").isDisable());
        ContextMenu unreadable = rightClick(avatar(card(view, "This device cannot read this message yet.")));
        assertTrue(entry(unreadable, "Copy text").isDisable());
    }

    @Test
    @DisplayName("a secret's context menu offers Copy secret in place of Copy text, on the card and on its label, and"
            + " Delete on the reader's own secret")
    void secretsMenu() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", "correct horse");
        ChatMessage mine = host.secret(room, host.me, "Bank", "battery staple");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        List<Region> secrets = ChatViewSecretsTest.secretCards(view);

        assertEquals(List.of("Copy secret"), entries(rightClick(avatar(secrets.get(0)))));
        assertEquals(List.of("Copy", "", "Copy secret"), entries(rightClick(paragraph(secrets.get(0)))),
                "the label's own Copy");
        assertEquals(List.of("Copy", "", "Copy secret", "", "Delete"), entries(rightClick(paragraph(secrets.get(1)))));
        ContextMenu menu = rightClick(avatar(secrets.get(1)));
        assertEquals(List.of("Copy secret", "", "Delete"), entries(menu));

        entry(menu, "Delete").fire();
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(mine), DELETED);
    }

    @Test
    @DisplayName("the menu key and Shift+F10 open the context menu of the card with the keyboard focus, as does the"
            + " platform's own request from the keyboard, so the keyboard deletes and copies")
    void contextMenuByKeyboard() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        host.write(room, host.anna, "Bye");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        TestClipboard clipboard = TestClipboard.on(view);
        Node list = view.lookup(".chat-messages");
        list.requestFocus();
        press(list, KeyCode.END);
        press(list, KeyCode.UP);

        press(list, KeyCode.CONTEXT_MENU);

        ContextMenu menu = menuOf(list);
        assertEquals(List.of("Copy text", "", "Delete"), entries(menu));
        entry(menu, "Delete").fire();
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(hi), DELETED);

        press(list, KeyCode.DOWN);
        shiftPress(list, KeyCode.F10);

        assertEquals(List.of("Copy text"), entries(menu));
        entry(menu, "Copy text").fire();
        assertEquals(List.of("Bye"), clipboard.texts());

        press(list, KeyCode.UP);
        keyboardRequest(list);

        assertEquals(List.of("Copy text", "", "Delete"), entries(menu), "the platform's request");
    }

    @Test
    @DisplayName("a right click on a card's text opens the text's menu: its Copy for the selection, then the card's"
            + " Copy text in place of Copy Markdown, and Delete on the reader's own message")
    void contextMenuOnTheText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello **Lena**");
        ChatMessage hi = host.write(room, host.me, "Hi **Anna**");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        TestClipboard clipboard = TestClipboard.on(view);

        assertEquals(List.of("Copy", "", "Copy text"), entries(rightClick(paragraph(view, "Hello **Lena**"))));
        ContextMenu menu = rightClick(paragraph(view, "Hi **Anna**"));
        assertEquals(List.of("Copy", "", "Copy text", "", "Delete"), entries(menu));

        entry(menu, "Copy text").fire();
        assertEquals(List.of("Hi **Anna**"), clipboard.texts());
        entry(menu, "Delete").fire();
        button(confirmation(view), "Delete").fire();
        assertEquals(List.of(hi), DELETED);
    }

    @Test
    @DisplayName("the deletion the host sets once its backend deleted the message turns the card into its placeholder,"
            + " without trash and without Delete")
    void deletionSetLater() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        view.setOnDelete(message -> message.setDeletedAt(ChatTestHost.today(10, 15)));
        pointer(card(view, "Hi Anna"), MouseEvent.MOUSE_ENTERED);

        trash(card(view, "Hi Anna")).fire();
        button(confirmation(view), "Delete").fire();
        relayOut(view);

        Region card = card(view, "Deleted at 10:15");
        assertEquals(ChatTestHost.today(10, 15), hi.getDeletedAt());
        assertNull(trash(card), "no trash on a deleted message");
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card))));
    }

    @Test
    @DisplayName("a host that takes a message out of the room as its deletion is set, from a listener of its own, leaves"
            + " the view without a failure and without the card")
    void hostTakesTheDeletedMessageAway() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Lunch?");
        ChatMessage hi = host.write(room, host.anna, "Hi Lena");
        hi.deletedAtProperty().addListener((observable, before, deleted) -> room.getMessages().remove(hi));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of(), uncaught(() -> {
            hi.setDeletedAt(ChatTestHost.today(10, 15));
            relayOut(view);
        }), "the view failed as the host took the message away");
        assertEquals(List.of("Lunch?"), ChatTestHost.cardTexts(view));
    }

    @Test
    @DisplayName("without a delete handler the reader's cards have no trash and no Delete; a handler set later brings"
            + " both, and taking it away again removes them")
    void deletingNeedsAHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region mine = card(view, "Hi Anna");
        pointer(mine, MouseEvent.MOUSE_ENTERED);

        assertNull(view.getOnDelete());
        assertNull(trash(mine));
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(mine))));

        view.setOnDelete(DELETED::add);
        relayOut(view);

        assertTrue(trashShown(card(view, "Hi Anna")));
        assertEquals(List.of("Copy text", "", "Delete"), entries(rightClick(avatar(card(view, "Hi Anna")))));

        view.onDeleteProperty().set(null);
        relayOut(view);

        assertNull(trash(card(view, "Hi Anna")));
    }

    @Test
    @DisplayName("the trash, out of the tab order, has its tooltip, which names the Shift click, and its accessible"
            + " text, the menu its entries and the confirmation its texts from the model's texts, following their"
            + " changes")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(deletingView(host));
        ChatTexts texts = host.model.getTexts();
        Button trash = trash(card(view, "Hi Anna"));

        assertFalse(trash.isFocusTraversable(), "out of the tab order");
        assertEquals("Delete for everyone\nShift+click deletes without asking.", trash.getTooltip().getText());
        assertEquals("Delete for everyone", trash.getAccessibleText());

        texts.setDeleteMessageTooltipText("Für alle löschen");
        texts.setDeleteAtOnceHintText("Shift+Klick löscht ohne Rückfrage.");
        texts.setCopyMessageText("Text kopieren");
        texts.setDeleteMessageText("Löschen");
        texts.setKeepMessageText("Abbrechen");
        texts.setDeleteMessageTitleText("Nachricht löschen");
        texts.setDeleteMessageQuestionText("Diese Nachricht für alle löschen?");

        assertEquals("Für alle löschen\nShift+Klick löscht ohne Rückfrage.", trash.getTooltip().getText());
        assertEquals("Für alle löschen", trash.getAccessibleText());
        texts.setDeleteAtOnceHintText("");
        assertEquals("Für alle löschen", trash.getTooltip().getText(), "no hint, no second line");
        assertEquals(List.of("Text kopieren", "", "Löschen"), entries(rightClick(avatar(card(view, "Hi Anna")))));
        trash.fire();
        Scene dialog = confirmation(view);
        assertEquals("Nachricht löschen", ((Stage) dialog.getWindow()).getTitle());
        assertEquals("Diese Nachricht für alle löschen?",
                ((Label) dialog.getRoot().lookup(".custom-dialog-header-text")).getText());
        assertEquals(List.of("Abbrechen", "Löschen"), buttonTexts(dialog));
        assertTrue(button(dialog, "Abbrechen").isDefaultButton());
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The first paragraph of the text of the card that shows the given Markdown text. */
    private static Node paragraph(ChatView view, String text) {
        return ChatTestHost.markdown(card(view, text)).lookup(".markdown-paragraph");
    }

    /** The first paragraph of the text a card shows. */
    private static Node paragraph(Region card) {
        return ChatTestHost.markdown(card).lookup(".markdown-paragraph");
    }

    /** A key pressed and released with Shift at a node that has the focus, and the scene laid out after it. */
    private static void shiftPress(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, true, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, true, false, false, false));
        relayOut(node);
    }

    /**
     * A request for a context menu from the keyboard, as some platforms report the menu key and Shift+F10: at the
     * focus owner, a quarter into it and half down, as JavaFX places it.
     */
    private static void keyboardRequest(Node focusOwner) {
        Bounds bounds = sceneBounds(focusOwner);
        double x = bounds.getMinX() + bounds.getWidth() / 4;
        double y = bounds.getCenterY();
        Event.fireEvent(focusOwner, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, true,
                new PickResult(focusOwner, x, y)));
    }

    /**
     * A right click on a node, as the platform reports it, and the context menu it opens: JavaFX shows the menu of the
     * nearest control around the node that has one. The scene is never shown, so the menu is never on screen.
     */
    static ContextMenu rightClick(Node target) {
        Bounds bounds = sceneBounds(target);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(target, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x, y, false,
                new PickResult(target, x, y)));
        return menuOf(target);
    }

    /** The context menu JavaFX shows for a request at a node: the nearest control's around it that has one. */
    private static ContextMenu menuOf(Node target) {
        for (Node node = target; node != null; node = node.getParent()) {
            if (node instanceof Control control && control.getContextMenu() != null) {
                return control.getContextMenu();
            }
        }
        return fail("no context menu around " + target);
    }

    /** The texts of a menu's entries, an empty one for a separator. */
    static List<String> entries(ContextMenu menu) {
        return menu.getItems().stream()
                .map(item -> item instanceof SeparatorMenuItem ? "" : item.getText())
                .toList();
    }

    private static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no entry " + text + " in " + entries(menu)));
    }

    /**
     * The scene of the confirmation the view asks, styled and laid out as it would be when shown, which gives its
     * buttons their skins. The view shows it only in a shown window, so a test answers it here without a window.
     */
    static Scene confirmation(ChatView view) {
        CustomDialog dialog = view.confirmation();
        assertNotNull(dialog, "the view asks no confirmation");
        Scene scene = dialog.getStage().getScene();
        Parent root = scene.getRoot();
        root.applyCss();
        root.autosize();
        root.layout();
        return scene;
    }

    /** The texts of a dialog's buttons, from left to right. */
    static List<String> buttonTexts(Scene dialog) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(node -> ((Button) node).getText())
                .toList();
    }

    static Button button(Scene dialog, String text) {
        return dialog.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(Button.class::cast)
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button " + text));
    }

    /** A key pressed and released at a node that has the focus, and the scene laid out after it. */
    static void press(Node node, KeyCode code) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
        relayOut(node);
    }

    /** A view whose delete handler records the messages it is given. */
    private static ChatView deletingView(ChatTestHost host) {
        ChatView view = host.view();
        view.setOnDelete(DELETED::add);
        return view;
    }

    /** The messages handed to the delete handler of {@link #deletingView}, cleared before each test. */
    private static final List<ChatMessage> DELETED = new ArrayList<>();

    /** The card's trash while the card has one, shown or not, else null. */
    static Button trash(Region card) {
        return (Button) card.lookup(".chat-delete-button");
    }

    /** Whether the card shows its trash. */
    static boolean trashShown(Region card) {
        Button trash = trash(card);
        return trash != null && shown(trash, card);
    }

    static Region shownBubble(Region card) {
        return (Region) ChatTestHost.shownNode(card, ".chat-bubble");
    }

    /**
     * A primary click on the middle of a node, with Shift held or not, as JavaFX delivers it: the press, the release
     * and the click.
     */
    static void mouseClick(Node node, boolean shift) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED,
                MouseEvent.MOUSE_CLICKED)) {
            Event.fireEvent(node, new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, shift, false, false, false,
                    type == MouseEvent.MOUSE_PRESSED, false, false, false, false, true, null));
        }
    }

    /** A press and release of a mouse button with Shift held on the middle of a node, as before a right click. */
    static void shiftPressed(Node node, MouseButton button) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED)) {
            Event.fireEvent(node, new MouseEvent(type, x, y, x, y, button, 1, true, false, false, false,
                    false, false, type == MouseEvent.MOUSE_PRESSED, false, false, true, null));
        }
    }

    /** The pointer entering or leaving a node, as JavaFX delivers it. */
    private static void pointer(Node node, EventType<MouseEvent> type) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(type, x, y, x, y, MouseButton.NONE, 0, false, false, false, false,
                false, false, false, false, false, false, null));
    }
}
