package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.image.PixelReader;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.wheel;
import static org.karthu.fx.chat.ChatViewDeletingTest.press;

/**
 * The bar beside a message's bubble, through the chat view's public interface, driven by a small test host in a themed
 * scene that is laid out between the steps: it shows the reactions a message offers while the pointer is on the card
 * or the card has the keyboard focus, the reader's own marked, a click reacts through {@code onReact}, and it stands
 * beside the bubble towards the middle of the list, beyond the trash, or above or below the bubble's corner where
 * there is no room beside it, over its neighbours without moving them. The tests run on the JavaFX thread, as the host
 * drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewReactionBarTest {

    private static final PseudoClass MINE = PseudoClass.getPseudoClass("mine");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the bar shows heart, thumbs up and thumbs down while the pointer is on a card, each an icon button out"
            + " of the tab order with the reaction's name as its tooltip and accessible text, which follow the texts,"
            + " and goes with the pointer")
    void showsUnderThePointer() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        Region card = card(view, "Hello Lena");
        assertFalse(barShown(card), "at rest");

        pointer(card, MouseEvent.MOUSE_ENTERED);

        assertTrue(barShown(card), "under the pointer");
        assertEquals(List.of("Heart", "Thumbs up", "Thumbs down"), barTexts(card));
        for (Button button : barButtons(card)) {
            assertEquals(button.getAccessibleText(), button.getTooltip().getText());
            assertFalse(button.isFocusTraversable(), "out of the tab order");
            assertTrue(button.getStyleClass().contains("icon-button"));
        }
        host.model.getTexts().setHeartText("Herz");
        assertEquals("Herz", barButtons(card).getFirst().getTooltip().getText());

        pointer(card, MouseEvent.MOUSE_EXITED);
        assertFalse(barShown(card), "the pointer left");
    }

    @Test
    @DisplayName("the bar shows on the card with the keyboard focus in the list and goes with the focus, as the trash"
            + " does")
    void showsOnTheKeyboardFocus() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        Node list = view.lookup(".chat-messages");
        list.requestFocus();

        press(list, KeyCode.END);
        assertTrue(barShown(card(view, "Hi Anna")), "the focus on the reader's message");
        assertFalse(barShown(card(view, "Hello Lena")));

        press(list, KeyCode.UP);
        assertTrue(barShown(card(view, "Hello Lena")), "the focus on Anna's message");
        assertFalse(barShown(card(view, "Hi Anna")), "the focus moved on");

        view.getScene().getRoot().requestFocus();
        relayOut(view);
        assertFalse(barShown(card(view, "Hello Lena")), "the list lost the focus");
    }

    @Test
    @DisplayName("the bar holds only what the message offers and does not show when nothing is left: not without the"
            + " handler, the connection, or with a notice, nor on a deleted or unreadable message, a group of files or"
            + " in the personal room; it follows the handler and the connection while it shows")
    void noBarWhenNothingIsOffered() {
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
        Region hello = card(view, "Hello Lena");
        pointer(hello, MouseEvent.MOUSE_ENTERED);
        assertFalse(barShown(hello), "no handler");

        view.setOnReact((message, reaction) -> { });
        relayOut(view);
        assertEquals(List.of("Heart", "Thumbs up", "Thumbs down"), barTexts(hello), "the handler came");
        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);
        assertFalse(barShown(hello), "no connection");
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("You left this room."));
        relayOut(view);
        assertFalse(barShown(hello), "a notice");
        room.setNotice(null);
        relayOut(view);
        assertTrue(barShown(hello), "the notice went");

        for (Region card : List.of(card(view, "Deleted at 10:15"),
                card(view, "This device cannot read this message yet."),
                ChatViewFileGroupsTest.group(view, "2 files"))) {
            pointer(card, MouseEvent.MOUSE_ENTERED);
            assertFalse(barShown(card), () -> ChatTestHost.cardText(card));
        }
        host.model.setOpenRoom(notes);
        laidOut(view);
        Region milk = card(view, "Buy milk");
        pointer(milk, MouseEvent.MOUSE_ENTERED);
        assertFalse(barShown(milk), "the personal room");
    }

    @Test
    @DisplayName("the bar marks the reader's current reaction; a click on another gives the reader that one, a click on"
            + " the marked one takes it back, and the view hands the new reaction, or null, and writes no map")
    void clicksReact() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage hello = host.write(room, host.anna, "Hello Lena");
        hello.getReactions().put(host.anna, ChatReaction.THUMBS_UP);
        host.model.setOpenRoom(room);
        List<String> calls = new ArrayList<>();
        ChatView view = reactingView(host, calls);
        Region card = card(view, "Hello Lena");
        pointer(card, MouseEvent.MOUSE_ENTERED);
        assertEquals(List.of(false, false, false), marked(card), "Anna's reaction is not the reader's");

        ChatViewDeletingTest.mouseClick(barButtons(card).getFirst(), false);
        assertEquals(List.of(hello.getNumber() + " heart"), calls);
        assertEquals(1, hello.getReactions().size(), "the view wrote the map");

        hello.getReactions().put(host.me, ChatReaction.HEART);
        relayOut(view);
        assertEquals(List.of(true, false, false), marked(card));
        ChatViewDeletingTest.mouseClick(barButtons(card).get(2), false);
        hello.getReactions().put(host.me, ChatReaction.THUMBS_DOWN);
        relayOut(view);
        assertEquals(List.of(false, false, true), marked(card));
        ChatViewDeletingTest.mouseClick(barButtons(card).get(2), false);

        assertEquals(List.of(hello.getNumber() + " heart", hello.getNumber() + " thumbs-down",
                hello.getNumber() + " null"), calls);
        assertTrue(barShown(card), "the bar stays under the pointer");
    }

    @Test
    @DisplayName("the bar stands beside another's bubble towards the middle of the list, at its first line, and beside"
            + " the reader's own bubble beyond the trash, so that the trash stays next to the bubble")
    void besideTheBubble() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena,\n\nthe plan is ready.\n\nAnna");
        host.write(room, host.me, "Hi Anna");
        host.write(room, host.me, "Thanks");
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());

        Region annas = card(view, "Hello Lena,\n\nthe plan is ready.\n\nAnna");
        pointer(annas, MouseEvent.MOUSE_ENTERED);
        Bounds bar = sceneBounds(bar(annas));
        Bounds bubble = sceneBounds(bubble(annas));
        assertTrue(bar.getMinX() > bubble.getMaxX(), () -> "not right of the bubble: " + bar + ", " + bubble);
        assertTrue(bar.getMaxX() <= sceneBounds(annas).getMaxX(), () -> "not in the card: " + bar);
        assertTrue(bar.getMinY() >= bubble.getMinY() && bar.getMaxY() <= bubble.getMinY() + 40,
                () -> "not at the first line: " + bar + ", " + bubble);
        pointer(annas, MouseEvent.MOUSE_EXITED);

        Region hi = card(view, "Hi Anna");
        pointer(hi, MouseEvent.MOUSE_ENTERED);
        Bounds ownBar = sceneBounds(bar(hi));
        Bounds ownBubble = sceneBounds(bubble(hi));
        assertTrue(ownBar.getMaxX() < ownBubble.getMinX(), () -> "not left of the bubble: " + ownBar);
        assertTrue(ownBar.getMinY() >= ownBubble.getMinY() - 0.5 && ownBar.getMaxY() <= ownBubble.getMaxY() + 0.5,
                () -> "not beside the bubble: " + ownBar + ", " + ownBubble);
        pointer(hi, MouseEvent.MOUSE_EXITED);

        view.setOnDelete(message -> { });
        relayOut(view);
        Region thanks = card(view, "Thanks");
        pointer(thanks, MouseEvent.MOUSE_ENTERED);
        Bounds trash = sceneBounds(ChatViewDeletingTest.trash(thanks));
        Bounds beyond = sceneBounds(bar(thanks));
        assertTrue(trash.getMaxX() <= sceneBounds(bubble(thanks)).getMinX(), "the trash next to the bubble");
        assertTrue(beyond.getMaxX() <= trash.getMinX(), () -> "not beyond the trash: " + beyond + ", " + trash);
        assertTrue(beyond.getMinX() >= sceneBounds(thanks).getMinX(), () -> "not in the card: " + beyond);
    }

    @Test
    @DisplayName("where there is no room beside a wide bubble, the bar stands above the bubble's corner on the middle"
            + " side: the top right corner of another's, the top left corner of the reader's own, inside the view")
    void aboveTheCornerOfAWideBubble() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String code = "Look:\n\n```java\nint answer = compute(\"" + "x".repeat(150) + "\");\n```";
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.anna, code);
        host.write(room, host.me, "Mine: " + code);
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        view.setOnDelete(message -> { });
        relayOut(view);

        Region annas = card(view, code);
        pointer(annas, MouseEvent.MOUSE_ENTERED);
        Bounds bar = sceneBounds(bar(annas));
        Bounds bubble = sceneBounds(bubble(annas));
        assertTrue(bar.getCenterY() < bubble.getMinY() && bar.getMaxY() > bubble.getMinY() - 8,
                () -> "not above the bubble's top: " + bar + ", " + bubble);
        assertTrue(bar.getMaxX() <= bubble.getMaxX() && bar.getMinX() > bubble.getCenterX(),
                () -> "not at the right corner: " + bar + ", " + bubble);
        pointer(annas, MouseEvent.MOUSE_EXITED);

        Region mine = card(view, "Mine: " + code);
        pointer(mine, MouseEvent.MOUSE_ENTERED);
        Bounds ownBar = sceneBounds(bar(mine));
        Bounds ownBubble = sceneBounds(bubble(mine));
        assertTrue(ownBar.getCenterY() < ownBubble.getMinY() && ownBar.getMaxY() > ownBubble.getMinY() - 8,
                () -> "not above the bubble's top: " + ownBar + ", " + ownBubble);
        assertTrue(ownBar.getMinX() >= ownBubble.getMinX() && ownBar.getMaxX() < ownBubble.getCenterX(),
                () -> "not at the left corner: " + ownBar + ", " + ownBubble);
        assertTrue(ChatViewDeletingTest.trashShown(mine), "the trash stays beside the bubble");
    }

    @Test
    @DisplayName("where a narrow view leaves no room beside a short bubble, the bar stands above it clear of the header"
            + " line's name and time: right of them on another's card, left of them on the reader's own, inside the"
            + " card")
    void clearOfTheNameAndTimeInANarrowView() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        host.write(room, host.anna, "Who takes the photos?");
        host.write(room, host.me, "I can take them");
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        view.setOnDelete(message -> { });
        view.setOnReply(reply -> CompletableFuture.completedFuture(null));

        for (String text : List.of("Who takes the photos?", "I can take them")) {
            Region card = narrowedUntilAbove(view, text);
            Bounds bar = sceneBounds(bar(card));
            Bounds header = sceneBounds(card.lookup(".chat-card-header"));
            Bounds bounds = sceneBounds(card);
            assertFalse(bar.intersects(header), () -> text + ": over the name and time " + header + ": " + bar);
            assertTrue(bar.getMinX() >= bounds.getMinX() && bar.getMaxX() <= bounds.getMaxX(),
                    () -> text + ": outside the card " + bounds + ": " + bar);
            pointer(card, MouseEvent.MOUSE_EXITED);
        }
    }

    @Test
    @DisplayName("the bar stands at the bubble's place of the moment it shows, also after the bubble changed while it"
            + " was hidden and the pointer comes with nothing else to lay out, as when the page scrolls the card under"
            + " a resting pointer")
    void atTheBubblesPlaceWhenItShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String code = "Look:\n\n```java\nint answer = compute(\"" + "x".repeat(150) + "\");\n```";
        host.write(room, host.anna, code);
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        Region annas = card(view, code);
        pointer(annas, MouseEvent.MOUSE_ENTERED);
        pointer(annas, MouseEvent.MOUSE_EXITED);

        view.setMaxWidth(view.getWidth() - 160);
        relayOut(view);
        enteredAlone(annas);
        Bounds bar = sceneBounds(bar(annas));
        Bounds bubble = sceneBounds(bubble(annas));
        assertTrue(bar.getMaxX() <= bubble.getMaxX() && bar.getMinX() > bubble.getCenterX(),
                () -> "not at the narrower bubble's right corner: " + bar + ", " + bubble);
    }

    @Test
    @DisplayName("at the list's upper edge, where the place above a wide bubble's corner lies outside the list's view,"
            + " the bar stands at the bubble's bottom corner")
    void atTheBottomCornerAtTheUpperEdge() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 12; i++) {
            host.write(room, host.anna, "Look:\n\n```java\nint answer" + i + " = compute(\"" + "x".repeat(150)
                    + "\");\n```");
        }
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        settle(view);
        wheel(cards(view).getFirst(), 3000);
        settle(view);
        Region card = cards(view).get(2);
        double listTop = sceneBounds(view.lookup(".chat-messages")).getMinY();
        wheel(card, -(sceneBounds(bubble(card)).getMinY() - listTop - 10));
        settle(view);
        assertEquals(listTop + 10, sceneBounds(bubble(card)).getMinY(), 0.5, "the bubble's top near the upper edge");

        pointer(card, MouseEvent.MOUSE_ENTERED);

        Bounds bar = sceneBounds(bar(card));
        Bounds bubble = sceneBounds(bubble(card));
        assertTrue(bar.getCenterY() > bubble.getMaxY() && bar.getMinY() < bubble.getMaxY() + 0.5,
                () -> "not below the bubble's bottom: " + bar + ", " + bubble);
        assertTrue(bar.getMaxX() <= bubble.getMaxX() && bar.getMinX() > bubble.getCenterX(),
                () -> "not at the right corner: " + bar + ", " + bubble);
    }

    @Test
    @DisplayName("the bar covers the row below rather than moving it, and stays on top of it while it shows: the"
            + " reader's avatar below lies under it; no card moves or changes its height, and the list does not scroll")
    void coversTheRowBelow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 12; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Look:\n\n```java\nint answer" + i + " = compute(\""
                    + "x".repeat(150) + "\");\n```");
        }
        host.model.setOpenRoom(room);
        ChatView view = reactingView(host, new ArrayList<>());
        settle(view);
        wheel(cards(view).getFirst(), 3000);
        settle(view);
        Region card = cards(view).get(2);
        Region below = cards(view).get(3);
        double listTop = sceneBounds(view.lookup(".chat-messages")).getMinY();
        wheel(card, -(sceneBounds(bubble(card)).getMinY() - listTop - 10));
        settle(view);
        List<Bounds> before = cards(view).stream().map(ChatTestHost::sceneBounds).toList();

        pointer(card, MouseEvent.MOUSE_ENTERED);
        settle(view);

        assertEquals(before, cards(view).stream().map(ChatTestHost::sceneBounds).toList(), "the rows moved");
        Region avatar = ChatTestHost.avatar(below);
        Bounds bar = sceneBounds(bar(card));
        Bounds under = sceneBounds(avatar);
        assertTrue(bar.intersects(under), () -> "the bar does not reach the avatar below: " + bar + ", " + under);
        // Inside the bar's rounded ends, whose corners show what lies beneath.
        Bounds inside = new BoundingBox(bar.getMinX() + 8, bar.getMinY(), bar.getWidth() - 16, bar.getHeight());
        assertEquals(0, pixelsOf(view, inside, under, (Color) ChatTestHost.avatarFill(avatar)),
                "the row below covers the bar");
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A view whose react handler records each call as the message's number and the reaction's id, or null. */
    /**
     * The card of a text with its bar shown, in a view narrowed step by step until the bar finds no room beside the
     * bubble and stands above it.
     */
    private static Region narrowedUntilAbove(ChatView view, String text) {
        for (double width = view.getWidth(); width > 200; width -= 10) {
            view.setMaxWidth(width);
            relayOut(view);
            Region card = card(view, text);
            pointer(card, MouseEvent.MOUSE_ENTERED);
            if (sceneBounds(bar(card)).getCenterY() < sceneBounds(bubble(card)).getMinY()) {
                return card;
            }
            pointer(card, MouseEvent.MOUSE_EXITED);
        }
        throw new AssertionError("the bar of " + text + " found room beside its bubble down to 200 pixels");
    }

    private static ChatView reactingView(ChatTestHost host, List<String> calls) {
        ChatView view = host.view();
        view.setOnReact((message, reaction) -> calls.add(message.getNumber() + " "
                + (reaction == null ? null : reaction.getId())));
        return laidOut(view);
    }

    /** The bar beside the card's bubble while the card shows it, else null. */
    static Region bar(Region card) {
        return (Region) shownNode(card, ".chat-message-bar");
    }

    /** The card's bubble. */
    static Region bubble(Region card) {
        return (Region) shownNode(card, ".chat-bubble");
    }

    /** Whether the card shows its bar. */
    static boolean barShown(Region card) {
        return bar(card) != null;
    }

    /** The buttons of the bar the card shows, from left to right; none while it shows none. */
    static List<Button> barButtons(Region card) {
        Region bar = bar(card);
        List<Button> buttons = new ArrayList<>();
        if (bar != null) {
            for (Node node : bar.lookupAll(".chat-message-bar-button")) {
                if (shown(node, bar)) {
                    buttons.add((Button) node);
                }
            }
        }
        buttons.sort(Comparator.comparingDouble(button -> sceneBounds(button).getMinX()));
        return buttons;
    }

    /** The accessible texts of the bar's buttons, from left to right. */
    static List<String> barTexts(Region card) {
        return barButtons(card).stream().map(Button::getAccessibleText).toList();
    }

    /** Which of the bar's buttons are marked as the reader's current reaction, from left to right. */
    static List<Boolean> marked(Region card) {
        return barButtons(card).stream().map(button -> button.getPseudoClassStates().contains(MINE)).toList();
    }

    /** How many pixels of a colour the view shows where two areas of the scene overlap. */
    static int pixelsOf(ChatView view, Bounds area, Bounds other, Color color) {
        PixelReader pixels = view.getScene().getRoot().snapshot(null, null).getPixelReader();
        int count = 0;
        for (int y = (int) Math.max(area.getMinY(), other.getMinY()); y < Math.min(area.getMaxY(), other.getMaxY());
                y++) {
            for (int x = (int) Math.max(area.getMinX(), other.getMinX());
                    x < Math.min(area.getMaxX(), other.getMaxX()); x++) {
                Color shown = pixels.getColor(x, y);
                if (Math.abs(shown.getRed() - color.getRed()) < 0.03 && Math.abs(shown.getGreen() - color.getGreen())
                        < 0.03 && Math.abs(shown.getBlue() - color.getBlue()) < 0.03) {
                    count++;
                }
            }
        }
        return count;
    }

    /** The pointer entering or leaving a node, as JavaFX delivers it, and a layout pass after it. */
    static void pointer(Node node, EventType<MouseEvent> type) {
        fire(node, type);
        relayOut(node);
    }

    /**
     * The pointer entering a node and then one layout pass with no style to apply anew, as the pulse after a scroll
     * that brought the node under a resting pointer.
     */
    private static void enteredAlone(Node node) {
        fire(node, MouseEvent.MOUSE_ENTERED);
        node.getScene().getRoot().layout();
    }

    /** A mouse event of a type at the node's centre, as JavaFX delivers it. */
    private static void fire(Node node, EventType<MouseEvent> type) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(type, x, y, x, y, MouseButton.NONE, 0, false, false, false, false,
                false, false, false, false, false, false, null));
    }
}
