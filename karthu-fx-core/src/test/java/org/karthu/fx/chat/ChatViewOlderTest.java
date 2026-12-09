package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatTestHost.wheel;

/**
 * Loading older messages through the chat view's public interface, driven by a small test host in a themed scene that
 * is never shown: the call to {@code onLoadOlder} as the reader scrolls up, the row at the top while it loads, after a
 * failure and at the start of the conversation, and the message in view kept in place when older ones arrive. The
 * tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewOlderTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("scrolling up within a screen of the oldest loaded message asks the host once for older messages,"
            + " shows Loading older messages ... at the top, and asks no more while the load runs")
    void scrollingUpAsksOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 100; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);

        assertEquals(List.of(), host.olderAsked, "asked at the newest");

        for (int step = 0; step < 100 && host.olderAsked.isEmpty(); step++) {
            wheel(cards(view).get(0), 100);
            settle(view);
        }

        assertEquals(List.of(room), host.olderAsked);
        assertFalse(inSight(view).contains("Message 0"), () -> "asked only at the top: " + inSight(view));

        for (int step = 0; step < 20; step++) {
            wheel(cards(view).get(0), 300);
            settle(view);
        }

        assertTrue(inSight(view).contains("Message 0"), () -> "not at the top: " + inSight(view));
        assertEquals(List.of(room), host.olderAsked, "asked again while the load runs");
        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"));
    }

    @Test
    @DisplayName("a room without older messages asks nothing and shows This is the start of the conversation above its"
            + " oldest message, and in the list of an empty room")
    void startOfTheConversation() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 40; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        for (int step = 0; step < 10; step++) {
            wheel(cards(view).get(0), 600);
            settle(view);
        }

        assertEquals(List.of(), host.olderAsked);
        assertEquals("This is the start of the conversation", shownText(view, ".chat-older-text"));
        Node row = shownNode(view, ".chat-older");
        assertEquals(top(card(view, "Message 0")), sceneBounds(row).getMaxY(), 0.5, "the row not above the oldest");
        assertEquals(top(view.lookup(".chat-messages")), top(row), 0.5, "the row not at the top");

        host.model.setOpenRoom(host.direct(host.ben));
        settle(view);

        assertEquals(List.of(), host.olderAsked);
        assertEquals("This is the start of the conversation", shownText(view, ".chat-older-text"));
    }

    @Test
    @DisplayName("a room whose messages fill less than a screen asks for older ones as it opens, an empty room too,"
            + " and shows Loading older messages ... in its list")
    void shortRoomAsksAtOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.write(room, host.me, "Hi");
        room.setHasOlder(true);
        ChatRoom empty = host.direct(host.ben);
        empty.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);

        assertEquals(List.of(room), host.olderAsked);
        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"));
        assertEquals(top(card(view, "Hello")), sceneBounds(shownNode(view, ".chat-older")).getMaxY(), 0.5);

        host.model.setOpenRoom(empty);
        settle(view);

        assertEquals(List.of(room, empty), host.olderAsked);
        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"));
    }

    @Test
    @DisplayName("without a handler a room with older messages asks nothing and shows nothing at the top")
    void withoutHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);

        assertNull(shownNode(view, ".chat-older"));
        assertEquals(List.of("Hello"), cardTexts(view));
    }

    @Test
    @DisplayName("older messages of very different heights put in front keep the message the reader looks at in place,"
            + " also while the list measures them, and the reader scrolls on from there")
    void keepsThePlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 60; i++) {
            host.write(room, i % 3 == 0 ? host.me : host.anna, varied(i));
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        for (int step = 0; step < 200 && host.olderAsked.isEmpty(); step++) {
            wheel(cards(view).get(0), 100);
            settle(view);
        }
        assertEquals(List.of(room), host.olderAsked);
        Region looked = cardAt(view, middle(view));
        String text = cardText(looked);
        double y = top(looked);

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me, host.ben),
                variedTexts(100, 50)));
        host.olderLoads.get(0).complete(null);
        settle(view);

        assertEquals(y, top(card(view, text)), 1.0, () -> "moved: " + inSight(view));
        for (int pass = 0; pass < 3; pass++) {
            settle(view);
            assertEquals(y, top(card(view, text)), 1.0, () -> "moved as the list measured: " + inSight(view));
        }

        wheel(card(view, text), -150);
        settle(view);

        assertEquals(y - 150, top(card(view, text)), 1.0, "not scrolled on from the place kept");
        settle(view);
        assertEquals(y - 150, top(card(view, text)), 1.0, "went back after the reader scrolled");
        assertEquals(List.of(room), host.olderAsked, "asked again far from the top");
    }

    @Test
    @DisplayName("a new message keeps the place of a reader who reads further up, and shows whole at the bottom for a"
            + " reader at the newest")
    void newMessageKeepsThePlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 60; i++) {
            host.write(room, i % 3 == 0 ? host.me : host.anna, varied(i));
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        for (int step = 0; step < 5; step++) {
            wheel(cards(view).get(0), 300);
            settle(view);
        }
        Region looked = cardAt(view, middle(view));
        String text = cardText(looked);
        double y = top(looked);

        host.write(room, host.anna, varied(61));
        settle(view);

        assertEquals(y, top(card(view, text)), 1.0, () -> "moved: " + inSight(view));
        assertFalse(inSight(view).contains(varied(61)), "jumped to the new message");

        for (int step = 0; step < 20; step++) {
            wheel(cards(view).get(0), -3000);
            settle(view);
        }
        host.write(room, host.anna, varied(62));
        settle(view);

        Region newest = card(view, varied(62));
        assertEquals(sceneBounds(view.lookup(".chat-messages")).getMaxY(), sceneBounds(newest).getMaxY(), 1.0,
                "the new message not at the bottom");
    }

    @Test
    @DisplayName("at the very top, older messages put in front keep the oldest message where it was, below the row"
            + " Loading older messages ..., and the last page shows the start of the conversation")
    void keepsThePlaceAtTheTop() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, varied(i));
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        for (int step = 0; step < 40; step++) {
            wheel(cards(view).get(0), 600);
            settle(view);
        }
        String oldest = cardText(cards(view).get(0));
        double y = top(card(view, oldest));
        assertEquals(sceneBounds(shownNode(view, ".chat-older")).getMaxY(), y, 0.5, "not below the row");
        assertEquals(1, host.olderAsked.size());

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.ben, host.me),
                variedTexts(200, 12)));
        room.setHasOlder(false);
        host.olderLoads.get(0).complete(null);
        settle(view);
        settle(view);

        assertEquals(y, top(card(view, oldest)), 1.0, () -> "moved: " + inSight(view));
        assertEquals(1, host.olderAsked.size(), "asked without older messages");

        for (int step = 0; step < 40; step++) {
            wheel(cards(view).get(0), 600);
            settle(view);
        }

        assertEquals("This is the start of the conversation", shownText(view, ".chat-older-text"));
    }

    @Test
    @DisplayName("a failed load shows Could not load older messages with Try again, on the JavaFX thread, asks no more"
            + " by itself while the reader scrolls, and Try again asks the host once more")
    void failureAndTryAgain() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.write(room, host.me, "Hi");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);
        assertEquals(1, host.olderAsked.size());

        CompletableFuture.runAsync(() -> host.olderLoads.get(0).completeExceptionally(new IllegalStateException(
                "offline"))).join();
        relayOut(view);

        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"), "handled off the FX thread");

        settle(view);

        assertEquals("Could not load older messages", shownText(view, ".chat-older-text"));
        Button retry = (Button) shownNode(view, ".chat-older-retry");
        assertEquals("Try again", retry.getText());

        wheel(cards(view).get(0), 300);
        settle(view);

        assertEquals(1, host.olderAsked.size(), "asked by itself after a failure");

        retry.fire();
        relayOut(view);

        assertEquals(List.of(room, room), host.olderAsked);
        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"));
        assertNull(shownNode(view, ".chat-older-retry"));

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me), variedTexts(0, 40)));
        host.olderLoads.get(1).complete(null);
        settle(view);

        assertEquals(List.of("Hello", "Hi"), inSight(view).subList(inSight(view).size() - 2, inSight(view).size()));
        assertEquals(2, host.olderAsked.size());
        assertNull(shownNode(view, ".chat-older"), "a row left after the load");
    }

    @Test
    @DisplayName("the row's text reads by its state: in italics while loading, in the error colour after a failure,"
            + " in bold at the start of the conversation")
    void rowLooks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        Region error = new Region();
        error.setStyle("-fx-background-color: -fx-status-error;");
        ((Pane) view.getScene().getRoot()).getChildren().add(error);
        settle(view);

        Label text = (Label) shownNode(view, ".chat-older-text");
        String loading = fontStyle(text);
        assertTrue(loading.contains("italic") || loading.contains("oblique"), loading);
        assertFalse(fontStyle(text).contains("bold"), loading);

        host.olderLoads.get(0).completeExceptionally(new IllegalStateException("offline"));
        settle(view);

        text = (Label) shownNode(view, ".chat-older-text");
        assertEquals(error.getBackground().getFills().get(0).getFill(), text.getTextFill(), "not in the error colour");
        assertFalse(fontStyle(text).contains("italic"), fontStyle(text));

        room.setHasOlder(false);
        host.model.setOpenRoom(host.direct(host.ben));
        settle(view);

        text = (Label) shownNode(view, ".chat-older-text");
        assertEquals("This is the start of the conversation", text.getText());
        assertTrue(fontStyle(text).contains("bold"), fontStyle(text));
        assertNotEquals(error.getBackground().getFills().get(0).getFill(), text.getTextFill());
    }

    /** The style of a label's font, such as <i>bold italic</i>, in lower case. */
    private static String fontStyle(Label label) {
        return label.getFont().getStyle().toLowerCase(Locale.ROOT);
    }

    @Test
    @DisplayName("a handler that throws, or returns no stage, counts as a failed load")
    void brokenHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = host.view();
        view.setOnLoadOlder(asked -> {
            throw new IllegalStateException("broken");
        });
        laidOut(view);
        settle(view);

        assertEquals("Could not load older messages", shownText(view, ".chat-older-text"));

        view.setOnLoadOlder(asked -> null);
        ((Button) shownNode(view, ".chat-older-retry")).fire();
        settle(view);

        assertEquals("Could not load older messages", shownText(view, ".chat-older-text"));
    }

    @Test
    @DisplayName("a load that ends after another room opened changes nothing of the room open now, which loads on its"
            + " own")
    void loadOfARoomNoLongerOpen() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom first = host.direct(host.anna);
        host.write(first, host.anna, "Hello");
        first.setHasOlder(true);
        ChatRoom second = host.direct(host.ben);
        host.write(second, host.ben, "Hey");
        second.setHasOlder(true);
        host.model.setOpenRoom(first);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);

        host.model.setOpenRoom(second);
        settle(view);
        host.olderLoads.get(0).completeExceptionally(new IllegalStateException("offline"));
        settle(view);

        assertEquals(List.of(first, second), host.olderAsked);
        assertEquals("Loading older messages ...", shownText(view, ".chat-older-text"));

        host.olderLoads.get(1).complete(null);
        second.setHasOlder(false);
        settle(view);

        assertEquals("This is the start of the conversation", shownText(view, ".chat-older-text"));
        assertEquals(2, host.olderAsked.size());
    }

    @Test
    @DisplayName("the rows at the top show the texts the host set in ChatTexts, at once")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatTexts texts = host.model.getTexts();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewLoadingOlder());
        settle(view);

        texts.setLoadingOlderText("Ältere Nachrichten werden geladen ...");
        relayOut(view);
        assertEquals("Ältere Nachrichten werden geladen ...", shownText(view, ".chat-older-text"));

        texts.setLoadOlderFailedText("Ältere Nachrichten konnten nicht geladen werden");
        texts.setTryAgainText("Nochmal versuchen");
        host.olderLoads.get(0).completeExceptionally(new IllegalStateException("offline"));
        settle(view);
        assertEquals("Ältere Nachrichten konnten nicht geladen werden", shownText(view, ".chat-older-text"));
        assertEquals("Nochmal versuchen", ((Button) shownNode(view, ".chat-older-retry")).getText());

        room.setHasOlder(false);
        texts.setConversationStartText("Hier beginnt die Unterhaltung");
        ((Button) shownNode(view, ".chat-older-retry")).fire();
        settle(view);
        assertEquals("Ältere Nachrichten konnten nicht geladen werden", shownText(view, ".chat-older-text"),
                "tried again without older messages");

        host.model.setOpenRoom(null);
        host.model.setOpenRoom(room);
        settle(view);
        assertEquals("Hier beginnt die Unterhaltung", shownText(view, ".chat-older-text"));
    }

    /** A message of one of five kinds of very different heights: a line, a long paragraph, code, a table, a list. */
    private static String varied(int i) {
        return switch (i % 5) {
            case 0 -> "Short " + i + ".";
            case 1 -> ("Paragraph " + i + " with many words that wrap. ").repeat(i % 2 == 0 ? 12 : 40);
            case 2 -> "Code " + i + ":\n\n```java\nclass A {\n    void a() {}\n    void b() {}\n}\n```";
            case 3 -> "| Name | Kind |\n|---|---|\n| row " + i + " | first |\n| more | second |\n| last | third |";
            default -> "# Heading " + i + "\n\n- one\n- two\n- three\n\nThe end.";
        };
    }

    /** Texts of very different heights, from the first number on. */
    private static List<String> variedTexts(int first, int count) {
        List<String> texts = new ArrayList<>();
        for (int i = first; i < first + count; i++) {
            texts.add(varied(i));
        }
        return texts;
    }

    /** The middle of the view's list in the scene. */
    private static double middle(ChatView view) {
        return sceneBounds(view.lookup(".chat-messages")).getCenterY();
    }

    /** The shown card that covers a height of the scene. */
    private static Region cardAt(ChatView view, double y) {
        for (Region card : cards(view)) {
            Bounds bounds = sceneBounds(card);
            if (bounds.getMinY() <= y && y < bounds.getMaxY()) {
                return card;
            }
        }
        throw new AssertionError("no card at " + y + ": " + inSight(view));
    }

    /** Runs what the view handed to the JavaFX thread and lays it out, as the turns and pulses after a change would. */
    private static void settle(ChatView view) {
        fxEvents();
        relayOut(view);
        fxEvents();
        relayOut(view);
    }

    /** The texts of the cards that lie at least partly in the view's list, from top to bottom. */
    private static List<String> inSight(ChatView view) {
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        List<String> texts = new ArrayList<>();
        for (Region card : cards(view)) {
            Bounds bounds = sceneBounds(card);
            if (bounds.getMaxY() > list.getMinY() && bounds.getMinY() < list.getMaxY()) {
                texts.add(cardText(card));
            }
        }
        return texts;
    }

    /** The node's top in the scene. */
    private static double top(Node node) {
        return sceneBounds(node).getMinY();
    }
}
