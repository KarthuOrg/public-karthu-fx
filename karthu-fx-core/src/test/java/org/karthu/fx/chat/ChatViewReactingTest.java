package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.mouseClick;
import static org.karthu.fx.chat.ChatViewDeletingTest.press;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewReactionsTest.chips;

/**
 * The reader reacting to a message through the chat view's public interface, driven by a small test host in a themed
 * scene that is laid out between the steps: a click on a chip and the reactions at the top of the context menus give,
 * change and take back the reader's reaction through {@code onReact}, while the message offers reacting. The view
 * never writes the message's map: the tests record the handler's calls and write the map as an application does. The
 * tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewReactingTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a click on another's chip gives the reader that reaction, replacing their own, and a click on the"
            + " reader's own chip takes it back; the view hands the new reaction, or null, and writes no map")
    void chipClicks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        plan.getReactions().put(host.ben, ChatReaction.THUMBS_UP);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = reactingView(host, calls);
        Region card = card(view, "The plan is ready.");

        mouseClick(chips(card).getFirst(), false);
        assertEquals(List.of(plan.getNumber() + " heart"), calls);
        assertEquals(2, plan.getReactions().size(), "the view wrote the map");

        plan.getReactions().put(host.me, ChatReaction.HEART);
        laidOut(view);
        mouseClick(chips(card).get(1), false);
        plan.getReactions().put(host.me, ChatReaction.THUMBS_UP);
        laidOut(view);
        mouseClick(chips(card).get(1), false);

        assertEquals(List.of(plan.getNumber() + " heart", plan.getNumber() + " thumbs-up", plan.getNumber() + " null"),
                calls);
    }

    @Test
    @DisplayName("while a message offers reacting, a chip's tooltip says under the names what a click does: add the"
            + " reader's, or take it back")
    void tooltipSaysWhatAClickDoes() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        plan.getReactions().put(host.me, ChatReaction.THUMBS_UP);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "The plan is ready.");
        assertEquals("Heart: Anna", chips(card).getFirst().getTooltip().getText(), "a click that does nothing");

        view.setOnReact((message, reaction) -> { });
        laidOut(view);

        assertEquals("Heart: Anna\nClick to add yours", chips(card).getFirst().getTooltip().getText());
        assertEquals("Thumbs up: you\nClick to take yours back", chips(card).get(1).getTooltip().getText());
        host.model.getTexts().setReactionAddText("Klicken zum Hinzufügen");
        assertEquals("Heart: Anna\nKlicken zum Hinzufügen", chips(card).getFirst().getTooltip().getText());
    }

    @Test
    @DisplayName("a chip does nothing without the handler, without the connection, while the room has a notice and in"
            + " the personal room, and its tooltip only names")
    void chipsThatDoNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = laidOut(host.view());
        Button chip = chips(card(view, "The plan is ready.")).getFirst();

        mouseClick(chip, false);
        assertEquals(List.of(), calls, "without the handler");

        view.setOnReact((message, reaction) -> calls.add(message.getNumber() + " " + reaction.getId()));
        host.model.setConnection(ChatConnection.reconnecting(ChatTestHost.today(14, 32), "Timeout"));
        laidOut(view);
        chip = chips(card(view, "The plan is ready.")).getFirst();
        mouseClick(chip, false);
        assertEquals("Heart: Anna", chip.getTooltip().getText());
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("You left this room."));
        laidOut(view);
        chip = chips(card(view, "The plan is ready.")).getFirst();
        mouseClick(chip, false);
        assertEquals("Heart: Anna", chip.getTooltip().getText());

        assertEquals(List.of(), calls);
        room.setNotice(null);
        laidOut(view);
        mouseClick(chips(card(view, "The plan is ready.")).getFirst(), false);
        assertEquals(List.of(plan.getNumber() + " heart"), calls, "once the reader may send again");
    }

    @Test
    @DisplayName("the context menu of a message card starts with Heart, Thumbs up and Thumbs down, the reader's"
            + " current reaction checked, then a separator and Copy text; choosing the checked one takes it back")
    void contextMenu() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage hello = host.write(room, host.anna, "Hello Lena");
        ChatMessage hi = host.write(room, host.me, "Hi Anna");
        hi.getReactions().put(host.me, ChatReaction.THUMBS_DOWN);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = reactingView(host, calls);

        ContextMenu menu = rightClick(avatar(card(view, "Hello Lena")));
        assertEquals(List.of("Heart", "Thumbs up", "Thumbs down", "", "Copy text"), entries(menu));
        assertEquals(List.of(), checked(menu));
        entry(menu, "Thumbs up").fire();

        menu = rightClick(avatar(card(view, "Hi Anna")));
        assertEquals(List.of("Thumbs down"), checked(menu));
        entry(menu, "Heart").fire();
        menu = rightClick(avatar(card(view, "Hi Anna")));
        entry(menu, "Thumbs down").fire();

        assertEquals(List.of(hello.getNumber() + " thumbs-up", hi.getNumber() + " heart",
                hi.getNumber() + " null"), calls);
    }

    @Test
    @DisplayName("the menu of a card's text starts with the reactions too, then its Copy and the card's entries")
    void textMenu() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage hello = host.write(room, host.anna, "Hello **Lena**");
        hello.getReactions().put(host.me, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = reactingView(host, calls);

        ContextMenu menu = rightClick(ChatTestHost.markdown(card(view, "Hello **Lena**"))
                .lookup(".markdown-paragraph"));

        assertEquals(List.of("Heart", "Thumbs up", "Thumbs down", "", "Copy", "", "Copy text"), entries(menu));
        assertEquals(List.of("Heart"), checked(menu));
        entry(menu, "Heart").fire();
        assertEquals(List.of(hello.getNumber() + " null"), calls);
    }

    @Test
    @DisplayName("the menu key opens the menu with the reactions at the card with the keyboard focus, so the keyboard"
            + " reacts")
    void menuKey() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        ChatMessage bye = host.write(room, host.anna, "Bye");
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = reactingView(host, calls);
        Node list = view.lookup(".chat-messages");
        list.requestFocus();
        press(list, KeyCode.END);

        press(list, KeyCode.CONTEXT_MENU);

        ContextMenu menu = menuOf(list);
        assertEquals(List.of("Heart", "Thumbs up", "Thumbs down", "", "Copy text"), entries(menu));
        entry(menu, "Heart").fire();
        assertEquals(List.of(bye.getNumber() + " heart"), calls);
    }

    @Test
    @DisplayName("the menus hold no reactions without the handler, without the connection, with a notice, on a"
            + " deleted or an unreadable message, on a group of files and in the personal room")
    void menusWithoutReactions() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.anna, "Gone").setDeletedAt(ChatTestHost.today(10, 15));
        host.write(room, host.ben, null);
        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        host.share(room, host.anna, "Beach.jpg", ChatTestHost.today(11, 0), photos);
        host.share(room, host.anna, "Dunes.jpg", ChatTestHost.today(11, 0), photos);
        ChatRoom notes = host.personal();
        host.write(notes, host.me, "Buy milk");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Hello Lena")))), "no handler");

        view.setOnReact((message, reaction) -> { });
        assertTrue(entries(rightClick(avatar(card(view, "Hello Lena")))).contains("Heart"));
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Deleted at 10:15")))));
        assertEquals(List.of("Copy text"),
                entries(rightClick(avatar(card(view, "This device cannot read this message yet.")))));
        assertTrue(!entries(rightClick(avatar(ChatViewFileGroupsTest.group(view, "2 files")))).contains("Heart"),
                "a group of files");
        host.model.setConnection(ChatConnection.notConnected());
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Hello Lena")))), "no connection");
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("You left this room."));
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Hello Lena")))), "a notice");

        host.model.setOpenRoom(notes);
        laidOut(view);
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(card(view, "Buy milk")))), "the personal room");
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A view whose react handler records each call as the message's number and the reaction's id, or null. */
    private static ChatView reactingView(ChatTestHost host, List<String> calls) {
        ChatView view = host.view();
        view.setOnReact((message, reaction) -> calls.add(message.getNumber() + " "
                + (reaction == null ? null : reaction.getId())));
        return laidOut(view);
    }

    /** The texts of a menu's checked entries. */
    private static List<String> checked(ContextMenu menu) {
        return menu.getItems().stream()
                .filter(item -> item instanceof CheckMenuItem check && check.isSelected())
                .map(MenuItem::getText)
                .toList();
    }

    /** A menu's entry of the text. */
    private static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseGet(() -> fail("no entry " + text + " in " + entries(menu)));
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
}
