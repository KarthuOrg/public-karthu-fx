package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Shape;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.ref.WeakReference;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.avatarFill;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatTestHost.wheel;
import static org.karthu.fx.chat.ChatViewFilesTabTest.tab;

/**
 * Who is typing in the open room, as the chat view shows it, through its public interface, driven by a small test host
 * in a themed scene, shown in a window only where the window matters, the view's timers on a test clock: in a group a
 * bubble at the end of the conversation with the writers' avatars, the text and three pulsing dots; in a direct
 * conversation <i>typing</i> and the dots in place of the presence in the header; nothing in the personal room; never
 * the reader; each following the room's list of writers at once. The tests run on the JavaFX thread, as the host
 * drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewTypingHintTest {

    private static final PseudoClass TYPING = PseudoClass.getPseudoClass("typing");
    /** A message of several lines and a list. */
    private static final String LONG = """
            Two more points:

            - the **progress** line reads well
            - can *Save* go into the context menu too?""";

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // Some tests show a window and close it again: the toolkit must not end with it, as the tests after need it.
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("in a group one writer shows as a bubble between the last message and the input: the writer's avatar"
            + " in the writer's colour, three dots and Anna is typing")
    void oneWriterInAGroup() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.write(family, host.anna, "Who brings the cake?");
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);
        assertNull(bubble(view), "a bubble while nobody writes");

        family.getTyping().add(host.anna);
        relayOut(view);

        Parent bubble = bubble(view);
        assertEquals("Anna is typing", shownText(bubble, ".chat-typing-text"));
        assertEquals(List.of("A"), initials(bubble));
        assertEquals(avatarFill(avatar(card(view, "Who brings the cake?"))), avatarFill(avatar(bubble)),
                "not Anna's colour");
        assertEquals(3, bubble.lookupAll(".chat-typing-dot").size());
        Bounds at = sceneBounds(bubble);
        assertTrue(at.getMinY() >= sceneBounds(card(view, "Who brings the cake?")).getMaxY() - 0.5,
                () -> "not below the last message: " + at);
        assertTrue(at.getMaxY() <= sceneBounds(shownNode(view, ".chat-input")).getMinY() + 0.5,
                () -> "not above the input: " + at);
    }

    @Test
    @DisplayName("two and three writers are named in the list's order, four and more are several people, with the"
            + " avatars of the first three; a writer who leaves the list leaves the bubble")
    void severalWriters() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben, host.carl, host.dora, host.emil);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);

        family.getTyping().addAll(host.ben, host.anna);
        relayOut(view);
        assertEquals("Ben and Anna are typing", typingText(view));
        assertEquals(List.of("B", "A"), initials(bubble(view)));

        family.getTyping().add(host.carl);
        relayOut(view);
        assertEquals("Ben, Anna and Carl are typing", typingText(view));
        assertEquals(List.of("B", "A", "C"), initials(bubble(view)));

        family.getTyping().addAll(host.dora, host.emil);
        relayOut(view);
        assertEquals("Several people are typing", typingText(view));
        assertEquals(List.of("B", "A", "C"), initials(bubble(view)), "not the avatars of the first three");

        family.getTyping().removeAll(host.ben, host.carl, host.emil);
        relayOut(view);
        assertEquals("Anna and Dora are typing", typingText(view));
        assertEquals(List.of("A", "D"), initials(bubble(view)));
    }

    @Test
    @DisplayName("a new text or a writer's new name shows at once")
    void followsTheTextsAndTheNames() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben, host.carl, host.dora);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);
        ChatTexts texts = host.model.getTexts();

        family.getTyping().add(host.anna);
        texts.setTypingOneText("{0} schreibt");
        relayOut(view);
        assertEquals("Anna schreibt", typingText(view));

        host.anna.setDisplayName("Anna Maria");
        relayOut(view);
        assertEquals("Anna Maria schreibt", typingText(view));
        assertEquals(List.of("AM"), initials(bubble(view)));

        family.getTyping().add(host.ben);
        texts.setTypingTwoText("{0} und {1} schreiben");
        relayOut(view);
        assertEquals("Anna Maria und Ben schreiben", typingText(view));

        family.getTyping().add(host.carl);
        texts.setTypingThreeText("{0}, {1} und {2} schreiben");
        host.carl.setDisplayName("Carlo");
        relayOut(view);
        assertEquals("Anna Maria, Ben und Carlo schreiben", typingText(view));

        family.getTyping().add(host.dora);
        texts.setTypingSeveralText("Mehrere schreiben");
        relayOut(view);
        assertEquals("Mehrere schreiben", typingText(view));
    }

    @Test
    @DisplayName("a writer in the list twice, also as another object of the same person, shows once, in the text and"
            + " the avatars")
    void aWriterTwiceShowsOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);

        family.getTyping().addAll(host.anna, host.ben, host.anna, new ChatPerson("anna", "Anna"));
        relayOut(view);

        assertEquals("Anna and Ben are typing", typingText(view));
        assertEquals(List.of("A", "B"), initials(bubble(view)));
    }

    @Test
    @DisplayName("the reader is left out of the bubble, and a list that holds only the reader shows none")
    void theReaderLeftOut() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);

        family.getTyping().add(new ChatPerson("lena", "Lena on her phone"));
        relayOut(view);
        assertNull(bubble(view), "the reader's own typing shown");

        family.getTyping().add(host.anna);
        relayOut(view);
        assertEquals("Anna is typing", typingText(view));
        assertEquals(List.of("A"), initials(bubble(view)));
    }

    @Test
    @DisplayName("only the open room's writers show, in the personal room none whatever its list holds, and when the"
            + " list empties the bubble goes")
    void onlyTheOpenRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom school = host.group("School", host.carl, host.dora);
        ChatRoom notes = host.personal();
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);

        school.getTyping().add(host.carl);
        relayOut(view);
        assertNull(bubble(view), "another room's writer shown");

        host.model.setOpenRoom(school);
        relayOut(view);
        assertEquals("Carl is typing", typingText(view));

        notes.getTyping().add(host.anna);
        host.model.setOpenRoom(notes);
        relayOut(view);
        assertNull(bubble(view), "a writer in the personal room");

        host.model.setOpenRoom(school);
        relayOut(view);
        assertEquals("Carl is typing", typingText(view));

        school.getTyping().clear();
        relayOut(view);
        assertNull(bubble(view), "the bubble stays without writers");
    }

    @Test
    @DisplayName("the dots pulse while the bubble shows and rest once it goes; a screen reader hears the bubble's"
            + " text")
    void dotsPulseWhileTheBubbleShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock clock = TestClock.on(view);
        laidOut(view);

        family.getTyping().addAll(host.anna, host.ben);
        relayOut(view);
        Parent bubble = bubble(view);
        List<Double> first = opacities(bubble);
        clock.advance(Duration.ofMillis(180));
        List<Double> second = opacities(bubble);
        clock.advance(Duration.ofMillis(180));

        assertNotEquals(first, second, "the dots stand still");
        assertNotEquals(second, opacities(bubble), "the dots stand still");
        assertEquals("Anna and Ben are typing", bubble.getAccessibleText());
        assertEquals(AccessibleRole.TEXT, bubble.getAccessibleRole());

        family.getTyping().clear();
        relayOut(view);

        assertEquals(0, clock.waiting(), "the dots pulse on without the bubble");
    }

    @Test
    @DisplayName("the input does not move when the bubble comes or goes, and a reader at the end of the conversation,"
            + " also one who scrolled back down to it, keeps the newest message whole in view")
    void theNewestStaysInView() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(family, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);
        settle(view);
        wheel(cards(view).getFirst(), 300);
        settle(view);
        wheel(cards(view).getFirst(), -3000);
        settle(view);
        double inputTop = top(shownNode(view, ".chat-input"));
        assertNewestAtTheBottom(view, "Message 39");

        family.getTyping().add(host.anna);
        settle(view);

        assertEquals(inputTop, top(shownNode(view, ".chat-input")), 0.5, "the input moved");
        assertNewestAtTheBottom(view, "Message 39");
        assertEquals(sceneBounds(view.lookup(".chat-messages")).getMaxY(), top(bubble(view)), 0.5,
                "the bubble not right below the conversation");

        family.getTyping().remove(host.anna);
        host.write(family, host.anna, "Message 40");
        settle(view);

        assertEquals(inputTop, top(shownNode(view, ".chat-input")), 0.5, "the input moved");
        assertNull(bubble(view));
        assertNewestAtTheBottom(view, "Message 40");
    }

    @Test
    @DisplayName("a reader at the end of a room that opened at its line New messages keeps the newest message whole"
            + " in view in the very layout in which the writer's message arrives and the bubble goes")
    void theNewestStaysInViewInTheLayoutOfTheMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 40; i++) {
            host.write(family, i % 2 == 0 ? host.anna : host.me, i % 5 == 0 ? LONG : "Message " + i);
        }
        family.setUnreadCount(2);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);
        settle(view);
        assertNotNull(shownNode(view, ".chat-unread-line"), "the room did not open at its line");
        assertNewestAtTheBottom(view, "Message 39");
        family.getTyping().add(host.anna);
        settle(view);
        assertNewestAtTheBottom(view, "Message 39");

        family.getTyping().remove(host.anna);
        host.write(family, host.anna, LONG);
        pulse(view);

        assertNull(bubble(view));
        assertNewestAtTheBottom(view, LONG);
    }

    @Test
    @DisplayName("a reader who scrolled up keeps the place when the bubble comes and goes")
    void aReaderFurtherUpKeepsThePlace() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        for (int i = 0; i < 60; i++) {
            host.write(family, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);
        settle(view);
        for (int step = 0; step < 6; step++) {
            wheel(cards(view).getFirst(), 300);
            settle(view);
        }
        String seen = cardTexts(view).get(1);
        double seenTop = top(card(view, seen));

        family.getTyping().add(host.anna);
        settle(view);
        assertEquals(seenTop, top(card(view, seen)), 1.0, "the place moved as the bubble came");

        family.getTyping().clear();
        settle(view);
        assertEquals(seenTop, top(card(view, seen)), 1.0, "the place moved as the bubble went");
    }

    @Test
    @DisplayName("the dots rest while the hint does not show to the reader: outside a scene, behind the tab Files, in a"
            + " window that does not show; they pulse again when it shows, and the header's behind the tab Files too")
    void dotsRestWhileTheHintDoesNotShow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom withAnna = host.direct(host.anna);
        family.getTyping().add(host.anna);
        withAnna.getTyping().add(host.anna);
        host.model.setOpenRoom(family);
        ChatView view = host.view();
        TestClock clock = TestClock.on(view);
        assertEquals(0, clock.waiting(), "the dots pulse outside a scene");

        laidOut(view);
        assertEquals(1, clock.waiting(), "the dots rest in a scene");
        tab(view, "Files").fire();
        assertEquals(0, clock.waiting(), "the dots pulse behind the tab Files");
        tab(view, "Chat").fire();
        assertEquals(1, clock.waiting(), "the dots rest on the tab Chat");

        Stage window = new Stage();
        window.setScene(view.getScene());
        assertEquals(0, clock.waiting(), "the dots pulse in a window that does not show");
        window.show();
        assertEquals(1, clock.waiting(), "the dots rest in a window that shows");
        window.hide();
        assertEquals(0, clock.waiting(), "the dots pulse in a closed window");
        window.show();
        host.model.setOpenRoom(withAnna);
        tab(view, "Files").fire();
        assertEquals(1, clock.waiting(), "the header's dots rest behind the tab Files");
        window.getScene().setRoot(new StackPane());
        assertEquals(0, clock.waiting(), "the dots pulse once the view left its scene");
        window.hide();
    }

    @Test
    @DisplayName("a view whose open room keeps a writer is collected once the host takes it out of its scene, or"
            + " closes its window, and lets go of it: no timer of the toolkit holds on to it")
    void aViewLetGoIsCollected() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        family.getTyping().add(host.anna);
        host.model.setOpenRoom(family);

        WeakReference<ChatView> takenOut = viewTakenOutOfItsScene(host.model);
        WeakReference<ChatView> closed = viewOfAClosedWindow(host.model);

        assertTrue(collected(takenOut), "the view taken out of its scene stays");
        assertTrue(collected(closed), "the view of the closed window stays");
    }

    /** A view of the model on the toolkit's clock, laid out in a scene, which the host then takes out of it. */
    private static WeakReference<ChatView> viewTakenOutOfItsScene(ChatModel model) {
        ChatView view = laidOut(new ChatView(model));
        view.getScene().setRoot(new StackPane());
        return new WeakReference<>(view);
    }

    /** A view of the model on the toolkit's clock, shown in a window, which the host then closes. */
    private static WeakReference<ChatView> viewOfAClosedWindow(ChatModel model) {
        ChatView view = laidOut(new ChatView(model));
        Stage window = new Stage();
        window.setScene(view.getScene());
        window.show();
        window.hide();
        return new WeakReference<>(view);
    }

    /**
     * Whether the referenced object is collected: the garbage collector is asked a few times, with some allocation in
     * between, since one request is a hint only.
     */
    private static boolean collected(WeakReference<?> reference) {
        for (int attempt = 0; attempt < 20 && reference.get() != null; attempt++) {
            ChatTestHost.fxEvents();
            System.gc();
            byte[][] garbage = new byte[64][];
            for (int index = 0; index < garbage.length; index++) {
                garbage[index] = new byte[16 * 1024];
            }
        }
        return reference.get() == null;
    }

    // --- The header of a direct conversation -------------------------------------------------------------------------

    @Test
    @DisplayName("in a direct conversation typing and three pulsing dots take the place of Online under the other"
            + " person's name, in the accent colour, without a bubble; the presence comes back when the list empties")
    void directConversationsHeader() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom withAnna = host.direct(host.anna);
        host.anna.setOnline(true);
        host.model.setOpenRoom(withAnna);
        ChatView view = host.view();
        TestClock clock = TestClock.on(view);
        laidOut(view);
        Label subtitle = subtitle(view);
        Paint presenceFill = subtitle.getTextFill();
        assertEquals("Online", subtitle.getText());

        withAnna.getTyping().add(host.anna);
        relayOut(view);

        assertEquals("typing", subtitle(view).getText());
        assertTrue(subtitle.getPseudoClassStates().contains(TYPING), "the subtitle not :typing");
        assertEquals("typing", subtitle.queryAccessibleAttribute(AccessibleAttribute.TEXT));
        List<Node> dots = shownDots(subtitle);
        assertEquals(3, dots.size(), "no dots beside typing");
        assertNotEquals(presenceFill, subtitle.getTextFill(), "typing in the presence's colour");
        assertEquals(subtitle.getTextFill(), ((Shape) dots.getFirst()).getFill(), "the dots not in typing's colour");
        assertNull(bubble(view), "a bubble in a direct conversation");
        List<Double> first = dots.stream().map(Node::getOpacity).toList();
        clock.advance(Duration.ofMillis(180));
        assertNotEquals(first, dots.stream().map(Node::getOpacity).toList(), "the dots stand still");

        host.anna.setOnline(false);
        relayOut(view);
        assertEquals("typing", subtitle(view).getText(), "the presence took typing's place");

        withAnna.getTyping().clear();
        relayOut(view);

        assertEquals("Offline", subtitle(view).getText());
        assertFalse(subtitle.getPseudoClassStates().contains(TYPING), "the subtitle still :typing");
        assertEquals(presenceFill, subtitle.getTextFill());
        assertEquals(List.of(), shownDots(subtitle), "the dots stay");
        assertEquals(0, clock.waiting(), "the dots pulse on");
    }

    @Test
    @DisplayName("the header's typing follows its text, leaves the reader out, and a group's and the personal"
            + " conversation's headers stay as they are while someone types")
    void headerTextReaderAndOtherKinds() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom withAnna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom notes = host.personal();
        host.model.setOpenRoom(withAnna);
        ChatView view = host.view();
        TestClock.on(view);
        laidOut(view);

        withAnna.getTyping().add(host.me);
        relayOut(view);
        assertEquals("Offline", subtitle(view).getText(), "the reader's own typing shown");

        withAnna.getTyping().add(host.anna);
        host.model.getTexts().setTypingText("schreibt");
        relayOut(view);
        assertEquals("schreibt", subtitle(view).getText());

        family.getTyping().add(host.anna);
        host.model.setOpenRoom(family);
        relayOut(view);
        assertNull(shownNode(header(view), ".chat-subtitle"), "a subtitle beside a group's members");
        assertNotNull(shownNode(header(view), ".chat-members"), "the group's members gone");
        assertEquals("Anna is typing", typingText(view));

        notes.getTyping().add(host.anna);
        host.model.setOpenRoom(notes);
        relayOut(view);
        assertEquals("Only you", subtitle(view).getText());
        assertEquals(List.of(), shownDots(subtitle(view)));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The header of the open room. */
    private static Parent header(ChatView view) {
        Parent header = (Parent) shownNode(view, ".chat-header");
        assertNotNull(header, "no header shown");
        return header;
    }

    /** The line under the header's title. */
    private static Label subtitle(ChatView view) {
        Label subtitle = (Label) shownNode(header(view), ".chat-subtitle");
        assertNotNull(subtitle, "no subtitle shown");
        return subtitle;
    }

    /** The dots shown in the subtitle, from left to right. */
    private static List<Node> shownDots(Label subtitle) {
        List<Node> dots = new ArrayList<>();
        for (Node dot : subtitle.lookupAll(".chat-typing-dot")) {
            if (shown(dot, subtitle)) {
                dots.add(dot);
            }
        }
        dots.sort(Comparator.comparingDouble(dot -> sceneBounds(dot).getMinX()));
        return dots;
    }

    /** The opacities of the bubble's dots, from left to right. */
    private static List<Double> opacities(Parent bubble) {
        List<Node> dots = new ArrayList<>(bubble.lookupAll(".chat-typing-dot"));
        dots.sort(Comparator.comparingDouble(dot -> sceneBounds(dot).getMinX()));
        return dots.stream().map(Node::getOpacity).toList();
    }

    /** The newest card shows the text, whole at the bottom of the list. */
    private static void assertNewestAtTheBottom(ChatView view, String newestText) {
        List<Region> cards = cards(view);
        Region newest = cards.getLast();
        assertEquals(newestText, cardText(newest));
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, sceneBounds(newest).getMaxY(), 1.0, "the newest not whole at the bottom");
    }

    /** One pass of CSS and layout over the view's scene, as a pulse of the toolkit runs it. */
    private static void pulse(ChatView view) {
        Parent root = view.getScene().getRoot();
        root.applyCss();
        root.layout();
    }

    /** The node's top in the scene. */
    private static double top(Node node) {
        return sceneBounds(node).getMinY();
    }

    /** What the bubble of who is typing says. */
    private static String typingText(ChatView view) {
        Parent bubble = bubble(view);
        assertNotNull(bubble, "no bubble of who is typing");
        return shownText(bubble, ".chat-typing-text");
    }

    /** The bubble of who is typing while the view shows it, else null. */
    private static Parent bubble(ChatView view) {
        return (Parent) shownNode(view, ".chat-typing");
    }

    /** The initials of the avatars the bubble shows, from left to right. */
    private static List<String> initials(Parent bubble) {
        List<Node> avatars = new ArrayList<>();
        for (Node node : bubble.lookupAll(".chat-avatar")) {
            if (shown(node, bubble)) {
                avatars.add(node);
            }
        }
        avatars.sort(Comparator.comparingDouble(node -> sceneBounds(node).getMinX()));
        List<String> initials = new ArrayList<>();
        for (Node avatar : avatars) {
            initials.add(((Label) avatar.lookup(".chat-initials")).getText());
        }
        return initials;
    }
}
