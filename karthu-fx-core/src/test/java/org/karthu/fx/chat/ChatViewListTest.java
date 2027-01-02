package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.karthu.fx.markdown.MarkdownView;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.builtCards;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * The chat view's list of messages through its public interface, driven by a small test host in a themed scene that
 * is never shown: a virtual list that builds only the cards in sight however long the room, keeps cards of very
 * different heights apart while it scrolls and reuses them, and shows every change of the room's list at once.
 */
class ChatViewListTest {

    /** The most cards a view of 800 by 600 pixels may build: the rows in sight and a few the list keeps at hand. */
    private static final int MOST_CARDS = 40;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a room of five thousand messages builds only as many cards as fit, also while the reader scrolls"
            + " through it")
    void thousandsOfMessagesBuildFewCards() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        List<ChatPerson> authors = List.of(host.anna, host.me, host.ben);
        for (int i = 0; i < 5000; i++) {
            host.write(room, authors.get(i % 3), "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertTrue(cards(view).size() > 3, () -> "cards shown: " + cards(view).size());
        assertTrue(builtCards(view) <= MOST_CARDS, () -> "cards built: " + builtCards(view));
        for (int step = 0; step < 25; step++) {
            wheel(cards(view).get(0), 4000);
            relayOut(view);
            assertTrue(builtCards(view) <= MOST_CARDS, () -> "cards built: " + builtCards(view));
        }
        assertTrue(cards(view).size() > 3);
    }

    @Test
    @DisplayName("an opened room shows its newest message whole at the bottom, also among cards of very different"
            + " heights and when another room opens later")
    void opensAtTheNewest() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom short_ = host.direct(host.anna);
        for (int i = 0; i < 200; i++) {
            host.write(short_, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        ChatRoom mixed = host.direct(host.ben);
        for (int i = 0; i < 200; i++) {
            host.write(mixed, i % 2 == 0 ? host.ben : host.me, i % 3 == 0 ? ("Words " + i + " to wrap. ").repeat(40)
                    : i % 3 == 1 ? "```java\nint " + i + ";\nint b;\nint c;\n```" : "Message " + i);
        }
        host.write(mixed, host.ben, ("The newest, long. ").repeat(60));
        host.model.setOpenRoom(short_);
        ChatView view = laidOut(host.view());

        assertNewestAtTheBottom(view, "Message 199");

        host.model.setOpenRoom(mixed);
        relayOut(view);

        assertNewestAtTheBottom(view, ("The newest, long. ").repeat(60));

        wheel(cards(view).get(0), 1500);
        relayOut(view);
        relayOut(view);

        assertTrue(cardTexts(view).stream().noneMatch(text -> text.startsWith("The newest")),
                () -> "scrolled back to the newest: " + cardTexts(view));
    }

    @ParameterizedTest(name = "returning: {0}, after a tall one: {1}")
    @CsvSource({"false, false", "true, false", "false, true", "true, true"})
    @DisplayName("a new message shows whole at the bottom at every height of the window, for a reader at the end and"
            + " for one who returns to it as the only unread one, also below a message taller than the list")
    void newMessageAtEveryHeight(boolean returning, boolean tall) {
        for (int height = 420; height < 620; height += 10) {
            ChatTestHost host = new ChatTestHost();
            ChatRoom room = host.direct(host.anna);
            for (int i = 1; i <= 30; i++) {
                host.write(room, host.anna, i % 7 == 0 ? "Long " + i + "\n\nof two\n\nor three" : "Message " + i);
            }
            if (tall) {
                host.write(room, host.anna, "A line of many\n\n".repeat(40));
            }
            host.model.setOpenRoom(room);
            ChatView view = laidOut(host.view(), ChatTestHost.WIDTH, height);
            settle(view);

            host.write(room, host.anna, "The last one");
            if (returning) {
                room.setUnreadCount(1);
                host.model.readerReturns();
            }
            settle(view);

            assertTrue(cardTexts(view).contains("The last one"), "not in sight at a height of " + height);
            assertNewestAtTheBottom(view, "The last one");
        }
    }

    @Test
    @DisplayName("a press on a card selects nothing: the list shows messages, not rows to choose")
    void selectsNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "First");
        host.write(room, host.me, "Second");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        press(card(view, "First"));
        relayOut(view);

        for (Node cell : view.lookupAll(".chat-message-cell")) {
            assertFalse(cell.getPseudoClassStates().contains(SELECTED), "a cell shows as selected");
        }
    }

    @Test
    @DisplayName("the list paints its background inside its bounds, also while it has the focus: it leaves the border"
            + " of what lies beside it free")
    void backgroundStaysInside() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "First");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region list = (Region) view.lookup(".chat-messages");

        assertBackgroundInside(list, "at rest");
        list.pseudoClassStateChanged(FOCUSED, true);
        relayOut(view);
        assertBackgroundInside(list, "focused");
    }

    private static void assertBackgroundInside(Region region, String state) {
        assertFalse(region.getBackground().getFills().isEmpty(), state + ": a background");
        for (BackgroundFill fill : region.getBackground().getFills()) {
            assertEquals(Insets.EMPTY, fill.getInsets(), state + ": the fill exactly inside the list's bounds");
        }
    }

    @Test
    @DisplayName("messages added to, removed from and replaced in the open room show at once")
    void followsTheRoomsList() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "First");
        ChatMessage second = host.write(room, host.me, "Second");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        host.write(room, host.anna, "Third");
        relayOut(view);
        assertEquals(List.of("First", "Second", "Third"), cardTexts(view));

        room.getMessages().remove(second);
        relayOut(view);
        assertEquals(List.of("First", "Third"), cardTexts(view));

        room.getMessages().set(0, new ChatMessage(9, host.ben, ChatTestHost.today(8, 0),
                ChatTestHost.text("Replaced")));
        relayOut(view);
        assertEquals(List.of("Replaced", "Third"), cardTexts(view));
        assertEquals("Ben", ChatTestHost.shownText(cards(view).get(0), ".chat-name"));

        room.getMessages().clear();
        relayOut(view);
        assertEquals(List.of(), cardTexts(view));
    }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    /** A press of the primary button on the middle of the node, as JavaFX delivers it. */
    private static void press(Node node) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_PRESSED, x, y, x, y, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, true, null));
    }

    private static void assertNewestAtTheBottom(ChatView view, String newestText) {
        List<Region> cards = cards(view);
        Region newest = cards.get(cards.size() - 1);
        assertEquals(newestText, cardText(newest));
        Bounds bounds = sceneBounds(newest);
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, bounds.getMaxY(), 1.0, () -> "the newest at " + bounds);
    }

    @Test
    @DisplayName("cards of very different heights each show their whole text and never overlap, also after scrolling"
            + " made the list reuse them for other messages")
    void cardsOfDifferentHeights() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 300; i++) {
            host.write(room, i % 3 == 0 ? host.me : host.anna, switch (i % 5) {
                case 0 -> "Short " + i + ".";
                case 1 -> ("Paragraph " + i + " with many words that wrap. ").repeat(30);
                case 2 -> "Code " + i + ":\n\n```java\nclass A {\n    void a() {}\n    void b() {}\n}\n```";
                case 3 -> "| Name | Kind |\n|---|---|\n| row " + i + " | first |\n| more | second |\n| last | third |";
                default -> "# Heading " + i + "\n\n- one\n- two\n- three\n\nThe end.";
            });
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertCardsLaidOut(view);
        for (int step = 0; step < 12; step++) {
            wheel(cards(view).get(0), 900);
            relayOut(view);
            assertCardsLaidOut(view);
        }
        for (int step = 0; step < 6; step++) {
            wheel(cards(view).get(0), -1300);
            relayOut(view);
            assertCardsLaidOut(view);
        }
    }

    /**
     * Asserts that the cards shown lie one below the other without overlapping, each as high as its column, with its
     * Markdown view as high as its whole text at its width.
     */
    private static void assertCardsLaidOut(ChatView view) {
        List<Region> cards = cards(view);
        assertTrue(cards.size() >= 2, () -> "cards shown: " + cards.size());
        for (int i = 0; i < cards.size(); i++) {
            Region card = cards.get(i);
            String text = cardText(card);
            Bounds bounds = sceneBounds(card);
            Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
            assertTrue(bubble.getMaxY() <= bounds.getMaxY() + 0.5, () -> "bubble below its card: " + text);
            MarkdownView markdown = markdown(card);
            assertEquals(markdown.prefHeight(markdown.getWidth()), markdown.getHeight(), 0.5,
                    () -> "text cut or stretched: " + text);
            if (i > 0) {
                Bounds above = sceneBounds(cards.get(i - 1));
                assertTrue(bounds.getMinY() >= above.getMaxY() - 0.5,
                        () -> "overlaps the card above: " + text + " at " + bounds + " under " + above);
            }
        }
    }
}
