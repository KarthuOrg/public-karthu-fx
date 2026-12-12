package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.font.MonospaceFont;
import org.karthu.fx.markdown.MarkdownView;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * A secret in the chat view's history through its public interface, driven by a small test host in a themed scene that
 * is never shown, with a clock the test advances: the card's label, its eight stars and <i>Show</i>, the value
 * revealed for the view's time and hidden again, the search, the context menu and what a screen reader hears.
 */
class ChatViewSecretsTest {

    private static final String PASSWORD = "correct horse battery staple";
    private static final String JSON = "{\n  \"token\": \"eyJhbGciOiJIUzI1NiJ9\",\n  \"user\": \"lena\"\n}";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a secret's card shows its label as plain text, exactly eight stars whatever its value, and Show;"
            + " never its value")
    void hiddenSecret() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN *Zuhause* #1", PASSWORD);
        host.secret(room, host.anna, "", JSON);
        host.secret(room, host.me, null, "Qz7!kp");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        List<Region> cards = secretCards(view);
        assertEquals(3, cards.size());
        assertEquals("WLAN *Zuhause* #1", label(cards.get(0)));
        assertNull(label(cards.get(1)), "no label");
        assertNull(label(cards.get(2)), "no label");
        for (Region card : cards) {
            assertEquals("********", stars(card).getText());
            assertEquals("Show", showButton(card).getText());
        }
        for (String value : List.of(PASSWORD, JSON, "token", "Qz7!kp")) {
            assertFalse(shownTexts(view).stream().anyMatch(text -> text.contains(value)),
                    () -> "the view shows " + value + ": " + shownTexts(view));
        }
    }

    @Test
    @DisplayName("Show puts the value in the stars' place, in a monospaced box that keeps its lines and indentation and"
            + " cannot be selected, and says Hide")
    void showRevealsTheValue() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "API", JSON);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        Region card = secretCards(view).getFirst();

        showButton(card).fire();
        relayOut(view);

        assertNull(stars(card), "the stars stay");
        Label value = value(card);
        assertEquals(JSON, value.getText(), "lines and indentation as written");
        assertEquals(MonospaceFont.family(), value.getFont().getFamily());
        assertTrue(value.getParent().getParent().getParent() instanceof ScrollPane, "the value scrolls in a box");
        assertTrue(selectables(card).isEmpty(), () -> "the card selects: " + selectables(card));
        assertEquals("Hide", showButton(card).getText());
        assertEquals("API", label(card));
    }

    @Test
    @DisplayName("a revealed value of many lines scrolls in its box beyond about 15 lines, and a short one fits")
    void longValueScrolls() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String lines = String.join("\n", Collections.nCopies(40, "  \"line\": 1234567890,"));
        host.secret(room, host.anna, "Long", lines);
        host.secret(room, host.anna, "Short", JSON);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), ChatTestHost.WIDTH, 1600);
        TestClock.on(view);

        for (Region card : secretCards(view)) {
            showButton(card).fire();
        }
        relayOut(view);

        Region longBox = valueBox(secretCards(view).get(0));
        double lineHeight = value(secretCards(view).get(0)).getHeight() / 40;
        assertTrue(longBox.getHeight() >= 14 * lineHeight && longBox.getHeight() <= 18 * lineHeight,
                () -> "a box of " + longBox.getHeight() / lineHeight + " lines");
        Region shortBox = valueBox(secretCards(view).get(1));
        assertTrue(shortBox.getHeight() >= 4 * lineHeight && shortBox.getHeight() < 6 * lineHeight,
                () -> "a short box of " + shortBox.getHeight() / lineHeight + " lines");
    }

    @Test
    @DisplayName("the value hides again after the view's show time, 10 s unless set, on the view's clock")
    void hidesAfterTheShowTime() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);

        showButton(secretCards(view).getFirst()).fire();
        clock.advanceSeconds(9.9);
        relayOut(view);
        assertShows(view, PASSWORD);

        clock.advanceSeconds(0.1);
        relayOut(view);
        assertHidden(view, PASSWORD);
        assertEquals("********", stars(secretCards(view).getFirst()).getText());
        assertEquals("Show", showButton(secretCards(view).getFirst()).getText());

        view.setSecretShowTime(Duration.ofSeconds(3));
        showButton(secretCards(view).getFirst()).fire();
        clock.advanceSeconds(2.9);
        relayOut(view);
        assertShows(view, PASSWORD);
        clock.advanceSeconds(0.1);
        relayOut(view);
        assertHidden(view, PASSWORD);
    }

    @Test
    @DisplayName("a second click on Show, which says Hide, hides the value at once, and its timer with it")
    void secondClickHides() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);

        showButton(secretCards(view).getFirst()).fire();
        relayOut(view);
        showButton(secretCards(view).getFirst()).fire();
        relayOut(view);

        assertHidden(view, PASSWORD);
        assertEquals(0, clock.waiting(), "the timer stays");
    }

    @Test
    @DisplayName("another room hides every revealed secret: back in the room, it shows its stars")
    void anotherRoomHides() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        host.secret(room, host.anna, "WLAN", PASSWORD);
        host.secret(room, host.me, "Bank", JSON);
        host.write(other, host.ben, "Hi");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);
        for (Region card : secretCards(view)) {
            showButton(card).fire();
        }

        host.model.setOpenRoom(other);
        relayOut(view);
        host.model.setOpenRoom(room);
        relayOut(view);

        assertHidden(view, PASSWORD);
        assertHidden(view, "token");
        assertEquals(0, clock.waiting(), "the timers stay");
    }

    @Test
    @DisplayName("the view's show time is 10 s and its clipboard time 30 s unless set; it takes any time above zero"
            + " and refuses zero, a negative time and null")
    void times() {
        ChatView view = new ChatTestHost().view();

        assertEquals(Duration.ofSeconds(10), view.getSecretShowTime());
        assertEquals(Duration.ofSeconds(30), view.getSecretClipboardTime());
        view.setSecretShowTime(Duration.ofMillis(1500));
        view.setSecretClipboardTime(Duration.ofMinutes(10));
        assertEquals(Duration.ofMillis(1500), view.secretShowTimeProperty().get());
        assertEquals(Duration.ofMinutes(10), view.secretClipboardTimeProperty().get());

        assertThrows(IllegalArgumentException.class, () -> view.setSecretShowTime(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> view.setSecretClipboardTime(Duration.ofSeconds(-1)));
        assertThrows(NullPointerException.class, () -> view.setSecretShowTime(null));
        assertThrows(NullPointerException.class, () -> view.secretClipboardTimeProperty().set(null));
        assertEquals(Duration.ofMillis(1500), view.getSecretShowTime(), "a refused time changes nothing");
    }

    @Test
    @DisplayName("a hidden secret tells a screen reader its label and that it is hidden, never its value; the buttons"
            + " have texts of their own")
    void screenReader() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "WLAN Zuhause", PASSWORD);
        host.secret(room, host.anna, "", JSON);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals("Secret WLAN Zuhause, hidden", stars(secretCards(view).get(0)).getAccessibleText());
        assertEquals("Secret, hidden", stars(secretCards(view).get(1)).getAccessibleText());

        ChatTexts texts = host.model.getTexts();
        texts.setHiddenLabelledSecretText("Geheimnis {0}, verdeckt");
        texts.setHiddenSecretText("Geheimnis, verdeckt");
        texts.setShowSecretButtonText("Zeigen");
        relayOut(view);
        assertEquals("Geheimnis WLAN Zuhause, verdeckt", stars(secretCards(view).get(0)).getAccessibleText());
        assertEquals("Geheimnis, verdeckt", stars(secretCards(view).get(1)).getAccessibleText());
        assertEquals("Zeigen", showButton(secretCards(view).get(0)).getText());
    }

    @Test
    @DisplayName("a secret's label shows as written, also with Markdown's marks, on one line, whatever its line breaks")
    void plainLabel() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, host.anna, "# 1. **WLAN** _Gast_ <b> [x](y) `a` \\ & > - |", PASSWORD);
        host.secret(room, host.anna, "    two\nlines ", PASSWORD);
        host.secret(room, host.anna, "a\u2028b\u2029c\u0085d\u000Be\ff\r\ng", PASSWORD);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals("# 1. **WLAN** _Gast_ <b> [x](y) `a` \\ & > - |", label(secretCards(view).get(0)));
        assertEquals("two lines", label(secretCards(view).get(1)));
        assertEquals("a b c d e f g", label(secretCards(view).get(2)), "a line break of another kind");
    }

    @Test
    @DisplayName("in another's card Show and Hide keep their place through a reveal, a hide and the countdown; the copy"
            + " button never lies where they were, and the countdown moves nothing else")
    void othersCardKeepsItsButtons() {
        assertButtonsStay(false);
    }

    @Test
    @DisplayName("in the reader's own card, which lies on the right, Show and Hide keep their place through a reveal, a"
            + " hide and the countdown; the copy button never lies where they were, and the countdown moves nothing"
            + " else")
    void ownCardKeepsItsButtons() {
        assertButtonsStay(true);
    }

    /**
     * Reveals, hides, copies and reveals again a secret whose value is wider than its buttons, in a card of the
     * reader's or of another's, and asserts after each step that Show, or Hide, lies where it lay at the start and the
     * copy button not there, and that the countdown moves neither the label nor the stars nor the button and is not cut
     * off.
     */
    private static void assertButtonsStay(boolean own) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.secret(room, own ? host.me : host.anna, "API", JSON);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        TestClock clock = TestClock.on(view);
        TestClipboard.on(view);
        Region card = secretCards(view).getFirst();
        Bounds show = ChatTestHost.sceneBounds(showButton(card));
        List<Double> showPlace = place(card, showButton(card));
        List<Double> labelPlace = place(card, ChatTestHost.markdown(card));
        List<Double> starsPlace = place(card, stars(card));

        showButton(card).fire();
        relayOut(view);
        assertPlace(showPlace, card, showButton(card), "Hide after the reveal");
        assertApart(show, card);

        showButton(card).fire();
        relayOut(view);
        assertPlace(showPlace, card, showButton(card), "Show after the hide");
        assertApart(show, card);

        for (int seconds : List.of(30, 9)) {
            if (seconds == 30) {
                ChatViewSecretClipboardTest.copyButton(card).fire();
            } else {
                clock.advanceSeconds(21);
            }
            relayOut(view);
            Button copy = ChatViewSecretClipboardTest.copyButton(card);
            assertEquals("Cleared in " + seconds + " s", copy.getText());
            assertFalse(copy.isTextTruncated(), "the countdown is cut off");
            assertPlace(showPlace, card, showButton(card), "Show at " + seconds + " s");
            assertPlace(labelPlace, card, ChatTestHost.markdown(card), "the label at " + seconds + " s");
            assertPlace(starsPlace, card, stars(card), "the stars at " + seconds + " s");
            assertApart(show, card);
        }

        showButton(card).fire();
        relayOut(view);
        assertPlace(showPlace, card, showButton(card), "Hide in the countdown");
        assertApart(show, card);
    }

    /** Where a node of a card lies: its left and its right edge in the scene, and its top below the card's top. */
    private static List<Double> place(Region card, Node node) {
        Bounds bounds = ChatTestHost.sceneBounds(node);
        return List.of(bounds.getMinX(), bounds.getMaxX(),
                bounds.getMinY() - ChatTestHost.sceneBounds(card).getMinY());
    }

    /** Asserts that a node of a card lies where it lay, to half a pixel. */
    private static void assertPlace(List<Double> before, Region card, Node node, String what) {
        List<Double> now = place(card, node);
        for (int i = 0; i < before.size(); i++) {
            assertEquals(before.get(i), now.get(i), 0.5, () -> what + " moved from " + before + " to " + now);
        }
    }

    /** Asserts that the card's copy button lies clear of where Show lay. */
    private static void assertApart(Bounds show, Region card) {
        Bounds copy = ChatTestHost.sceneBounds(ChatViewSecretClipboardTest.copyButton(card));
        assertFalse(copy.intersects(show), () -> "the copy button " + copy + " lies where Show lay, " + show);
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The label of a revealed value in a secret's card. */
    static Label value(Region card) {
        return (Label) shownNode(card, ".chat-secret-text");
    }

    /** The box of a revealed value in a secret's card. */
    static Region valueBox(Region card) {
        return (Region) shownNode(card, ".chat-secret-value");
    }

    /** The nodes of a card that select text: text inputs and Markdown views outside the label. */
    static List<Node> selectables(Region card) {
        List<Node> found = new ArrayList<>();
        for (Node node : card.lookupAll("*")) {
            if (node instanceof TextInputControl && ChatTestHost.shown(node, card)) {
                found.add(node);
            }
        }
        for (Node node : shownNode(card, ".chat-secret").lookupAll(".markdown-view")) {
            found.add(node);
        }
        return found;
    }

    /** The shown cards of secrets, from top to bottom. */
    static List<Region> secretCards(ChatView view) {
        return cards(view).stream().filter(card -> shownNode(card, ".chat-secret") != null).toList();
    }

    /** The label a secret's card shows as plain text, null for none. */
    static String label(Region card) {
        MarkdownView text = ChatTestHost.markdown(card);
        if (text == null) {
            return null;
        }
        StringBuilder shown = new StringBuilder();
        for (Node paragraph : text.lookupAll(".markdown-paragraph")) {
            for (Node run : ((TextFlow) paragraph).getChildren()) {
                shown.append(run instanceof Text part ? part.getText() : "");
            }
        }
        return shown.toString();
    }

    /** The stars of a secret's card while they show. */
    static Label stars(Region card) {
        return (Label) shownNode(card, ".chat-secret-stars");
    }

    /** The button <i>Show</i> of a secret's card. */
    static Button showButton(Region card) {
        return (Button) shownNode(card, ".chat-secret-show");
    }

    /**
     * Every text the node shows or tells a screen reader: the texts of its shown text nodes and labelled controls, and
     * every accessible text and help.
     */
    static List<String> shownTexts(Parent parent) {
        List<String> texts = new ArrayList<>();
        addTexts(parent, texts);
        return texts;
    }

    private static void addTexts(Node node, List<String> texts) {
        if (!node.isVisible()) {
            return;
        }
        if (node instanceof Text text && text.getText() != null) {
            texts.add(text.getText());
        }
        if (node instanceof Labeled labeled && labeled.getText() != null) {
            texts.add(labeled.getText());
        }
        if (node.getAccessibleText() != null) {
            texts.add(node.getAccessibleText());
        }
        if (node.getAccessibleHelp() != null) {
            texts.add(node.getAccessibleHelp());
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                addTexts(child, texts);
            }
        }
    }

    static boolean anyShows(ChatView view, String value) {
        return shownTexts(view).stream().anyMatch(text -> text.contains(value));
    }

    static void assertHidden(ChatView view, String value) {
        assertFalse(anyShows(view, value), () -> "the view shows " + value);
    }

    static void assertShows(ChatView view, String value) {
        assertTrue(anyShows(view, value), () -> "the view does not show " + value);
    }
}
