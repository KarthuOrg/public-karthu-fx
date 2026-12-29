package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;
import org.karthu.fx.chat.ChatTestHost.Answer;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownText;

/**
 * The ring bar through its public interface, driven by a small test host that places it above its chat view in a
 * themed scene that is never shown: when it shows, a row per ringing with the caller's avatar and the row's text for a
 * direct conversation, a group, an own ringing and a missed one, in the order of the model's ringings, and what each
 * button hands the view's {@code onRingAnswer}.
 */
@ExtendWith(OnFxThread.class)
class ChatRingBarTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("the bar takes no room while nothing rings; a ringing shows a row with the caller's avatar, Anna is"
            + " ringing, Go to chat and Not now")
    void aRowPerRinging() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = host.view();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        assertFalse(bar.isVisible(), "a bar without a ringing");
        assertFalse(bar.isManaged(), "a bar without a ringing takes room");

        host.incoming(room, host.anna);
        relayOut(bar);

        assertTrue(bar.isVisible() && bar.isManaged(), "no bar while Anna rings");
        List<Region> rows = rows(bar);
        assertEquals(1, rows.size());
        assertEquals("Anna is ringing", shownText(rows.getFirst(), ".chat-ring-bar-text"));
        assertEquals("A", shownText(avatar(rows.getFirst()), ".chat-initials"));
        assertEquals(List.of("Go to chat", "Not now"), buttons(rows.getFirst()));
    }

    @Test
    @DisplayName("with ringing muted the bar shows what rings all the same, silently")
    void mutedRingingShowsTheBar() {
        ChatTestHost host = new ChatTestHost();
        List<String> played = new ArrayList<>();
        host.model.setSoundPlayer(new ChatSoundPlayer() {
            @Override
            public void play(ChatSound sound, double volume) {
                played.add("play " + sound.id());
            }

            @Override
            public void repeat(ChatSound sound, double volume, Duration pause) {
                played.add("repeat " + sound.id());
            }
        });
        host.model.setRingMuted(true);
        ChatRoom room = host.direct(host.anna);
        ChatView view = host.view();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);

        host.incoming(room, host.anna);
        relayOut(bar);

        assertTrue(bar.isVisible(), "no bar while ringing is muted");
        assertEquals(List.of("Go to chat", "Not now"), buttons(rows(bar).getFirst()));
        assertEquals(List.of(), played);
        host.model.setRingMuted(false);
        assertEquals(List.of("repeat ring"), played);
    }

    @Test
    @DisplayName("the rows stand in the order of the model's ringings: a group's names the group, an own one the"
            + " device with Stop alone, a missed one the time with Go to chat and a close button, each marked")
    void theRowsOfEveryKind() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom notes = host.personal();
        ChatRoom carl = host.direct(host.carl);
        ChatView view = host.view();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);

        host.incoming(family, host.anna);
        host.ringing(notes, host.me, ChatRinging.Kind.OWN, "PC");
        host.incoming(carl, host.carl).setMissed(true);
        host.ringing(family, host.me, ChatRinging.Kind.OWN, null);
        relayOut(bar);

        List<Region> rows = rows(bar);
        assertEquals(List.of("Anna is ringing in Family", "You are ringing from PC", "Missed: Carl rang at 14:03",
                "You are ringing from another device"), rows.stream().map(row -> text(row).getText()).toList());
        assertEquals(List.of("Go to chat", "Not now"), buttons(rows.get(0)));
        assertEquals(List.of("Stop"), buttons(rows.get(1)));
        assertEquals(List.of("Go to chat", "Close"), buttons(rows.get(2)));
        assertEquals(List.of("Stop"), buttons(rows.get(3)));
        assertEquals(List.of(false, true, false, true), rows.stream().map(row -> has(row, "own")).toList());
        assertEquals(List.of(false, false, true, false), rows.stream().map(row -> has(row, "missed")).toList());
        assertEquals("L", shownText(avatar(rows.get(1)), ".chat-initials"), "the reader's own avatar");
    }

    @Test
    @DisplayName("a row follows its ringing turning missed, the caller's name, the group's title and the texts, and"
            + " goes when the host takes the ringing out")
    void rowsFollowTheModel() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatView view = host.view();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        ChatRinging anna = host.incoming(family, host.anna);
        ChatRinging ben = host.incoming(family, host.ben);
        relayOut(bar);
        Region benRow = rows(bar).get(1);

        anna.setMissed(true);
        host.anna.setDisplayName("Anna K.");
        family.setTitle("The family");
        host.model.getTexts().setRingBarGroupText("{0} klingelt in {1}");
        host.model.getTexts().setRingBarGoToChatText("Zum Chat");
        relayOut(bar);

        assertEquals(List.of("Missed: Anna K. rang at 14:03", "Ben klingelt in The family"),
                rows(bar).stream().map(row -> text(row).getText()).toList());
        assertEquals(List.of("Zum Chat", "Close"), buttons(rows(bar).get(0)));
        assertTrue(has(rows(bar).get(0), "missed"));

        host.model.getRingings().remove(anna);
        relayOut(bar);
        assertEquals(List.of(benRow), rows(bar), "Ben's row is not the one it was");
        host.model.getRingings().clear();
        relayOut(bar);
        assertFalse(bar.isVisible(), "a bar after the last ringing");
    }

    @Test
    @DisplayName("Go to chat opens the room and answers coming, Not now answers not now, Stop answers stopped, and the"
            + " view takes no ringing out of the list")
    void theButtonsAnswer() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom notes = host.personal();
        ChatView view = host.viewAnswering();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        ChatRinging annaRings = host.incoming(anna, host.anna);
        ChatRinging benRings = host.incoming(family, host.ben);
        ChatRinging own = host.ringing(notes, host.me, ChatRinging.Kind.OWN, "PC");
        relayOut(bar);

        button(rows(bar).get(1), ".chat-ring-bar-not-now").fire();
        button(rows(bar).get(2), ".chat-ring-bar-stop").fire();
        button(rows(bar).get(0), ".chat-ring-bar-go").fire();

        assertEquals(List.of(new Answer(benRings, ChatRingAnswer.NOT_NOW), new Answer(own, ChatRingAnswer.STOPPED),
                new Answer(annaRings, ChatRingAnswer.COMING)), host.answers);
        assertSame(anna, host.model.getOpenRoom());
        assertEquals(List.of(annaRings, benRings, own), host.model.getRingings(), "the view changed the list");
    }

    @Test
    @DisplayName("Go to chat in the room that is open already answers coming once; for a missed ringing Go to chat"
            + " opens its room and the close button drops it, both with null")
    void goToChatHereAndMissedOnes() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom carl = host.direct(host.carl);
        host.model.setOpenRoom(anna);
        ChatView view = host.viewAnswering();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        ChatRinging annaRings = host.incoming(anna, host.anna);
        ChatRinging carlMissed = host.incoming(carl, host.carl);
        carlMissed.setMissed(true);
        ChatRinging annaMissed = host.incoming(anna, host.anna);
        annaMissed.setMissed(true);
        relayOut(bar);

        button(rows(bar).get(0), ".chat-ring-bar-go").fire();
        button(rows(bar).get(2), ".chat-ring-bar-close").fire();
        button(rows(bar).get(1), ".chat-ring-bar-go").fire();

        assertEquals(List.of(new Answer(annaRings, ChatRingAnswer.COMING), new Answer(annaMissed, null),
                new Answer(carlMissed, null)), host.answers);
        assertSame(carl, host.model.getOpenRoom());
    }

    @Test
    @DisplayName("onGoToChat hears Go to chat of a running and of a missed row once each, also in the room open"
            + " already, after the room opened and the answer went, and nothing of Not now, Stop, the close button or"
            + " a room opened another way")
    void onGoToChatHearsGoToChatAlone() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatRoom notes = host.personal();
        ChatRoom carl = host.direct(host.carl);
        ChatRoom ben = host.direct(host.ben);
        ChatView view = host.viewAnswering();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        List<String> heard = new ArrayList<>();
        assertNull(bar.getOnGoToChat(), "a bar has a handler of its own");
        bar.setOnGoToChat(ringing -> heard.add(ringing.getCaller().getDisplayName() + " in "
                + host.model.getOpenRoom().getTitle() + " after " + host.answers.size() + " answers"));
        ChatRinging annaRings = host.incoming(anna, host.anna);
        ChatRinging benRings = host.incoming(family, host.ben);
        host.ringing(notes, host.me, ChatRinging.Kind.OWN, "PC");
        ChatRinging carlMissed = host.incoming(carl, host.carl);
        carlMissed.setMissed(true);
        host.incoming(ben, host.ben).setMissed(true);
        relayOut(bar);

        button(rows(bar).get(1), ".chat-ring-bar-not-now").fire();
        button(rows(bar).get(2), ".chat-ring-bar-stop").fire();
        button(rows(bar).get(4), ".chat-ring-bar-close").fire();
        host.model.setOpenRoom(family);
        assertEquals(new Answer(benRings, ChatRingAnswer.COMING), host.answers.get(3), "opening the group");
        assertEquals(List.of(), heard, "the handler heard what was no Go to chat");

        button(rows(bar).get(0), ".chat-ring-bar-go").fire();
        button(rows(bar).get(3), ".chat-ring-bar-go").fire();
        ChatRinging carlAgain = host.incoming(carl, host.carl);
        relayOut(bar);
        button(rows(bar).get(5), ".chat-ring-bar-go").fire();

        assertEquals(List.of("Anna in Anna after 5 answers", "Carl in Carl after 6 answers",
                "Carl in Carl after 7 answers"), heard);
        assertEquals(List.of(new Answer(annaRings, ChatRingAnswer.COMING), new Answer(carlMissed, null),
                new Answer(carlAgain, ChatRingAnswer.COMING)), host.answers.subList(4, 7));
    }

    @Test
    @DisplayName("each button tells a screen reader its row, the row says what rings, and without onRingAnswer Go to"
            + " chat still opens the room")
    void accessibleTextsAndNoHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatView view = host.view();
        ChatRingBar bar = laidOut(new ChatRingBar(view), view);
        host.incoming(anna, host.anna);
        host.incoming(anna, host.anna).setMissed(true);
        relayOut(bar);

        Region row = rows(bar).getFirst();
        assertEquals("Anna is ringing", row.getAccessibleText());
        assertEquals("Go to chat, Anna is ringing", button(row, ".chat-ring-bar-go").getAccessibleText());
        assertEquals("Not now, Anna is ringing", button(row, ".chat-ring-bar-not-now").getAccessibleText());
        assertEquals("Close, Missed: Anna rang at 14:03",
                button(rows(bar).get(1), ".chat-ring-bar-close").getAccessibleText());

        button(row, ".chat-ring-bar-go").fire();
        assertSame(anna, host.model.getOpenRoom());
    }

    @Test
    @DisplayName("a running ringing says so in the link colour, which keeps 4.5:1 in Light where the accent does not, with"
            + " Go to chat as the primary button, a missed one in the secondary text colour")
    void colours() {
        ThemeManager.setAppearance(Appearance.LIGHT);
        try {
            ChatTestHost host = new ChatTestHost();
            ChatRoom anna = host.direct(host.anna);
            ChatView view = host.view();
            ChatRingBar bar = laidOut(new ChatRingBar(view), view);
            Region link = token("-fx-link-color");
            Region accent = token("-fx-accent-color");
            Region secondary = token("-fx-text-secondary-color");
            ((VBox) bar.getScene().getRoot()).getChildren().addAll(link, accent, secondary);
            host.incoming(anna, host.anna);
            host.incoming(anna, host.anna).setMissed(true);
            relayOut(bar);

            assertNotEquals(fill(accent), fill(link), "Light's link colour is its accent");
            assertEquals(fill(link), text(rows(bar).get(0)).getTextFill());
            assertTrue(button(rows(bar).get(0), ".chat-ring-bar-go").getStyleClass().contains("primary-button"));
            assertEquals(fill(secondary), text(rows(bar).get(1)).getTextFill());
            assertFalse(button(rows(bar).get(1), ".chat-ring-bar-go").getStyleClass().contains("primary-button"));
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    /** A region filled with a colour of the theme, from which a test reads the colour. */
    private static Region token(String colour) {
        Region region = new Region();
        region.setStyle("-fx-background-color: " + colour + ";");
        return region;
    }

    /** The colour a token's region is filled with. */
    private static Paint fill(Region token) {
        return token.getBackground().getFills().getFirst().getFill();
    }

    /** A row's button of a style class. */
    private static Button button(Region row, String selector) {
        return (Button) row.lookup(selector);
    }

    /** Whether a node has a pseudo-class. */
    private static boolean has(Node node, String pseudoClass) {
        return node.getPseudoClassStates().stream().anyMatch(state -> state.getPseudoClassName().equals(pseudoClass));
    }

    /** The bar's rows that show, from top to bottom. */
    static List<Region> rows(ChatRingBar bar) {
        List<Region> rows = new ArrayList<>();
        for (Node node : bar.lookupAll(".chat-ring-bar-row")) {
            if (shown(node, bar)) {
                rows.add((Region) node);
            }
        }
        rows.sort(Comparator.comparingDouble(row -> sceneBounds(row).getMinY()));
        return rows;
    }

    /** The texts of a row's buttons that show, from left to right; an icon button's by its tooltip. */
    static List<String> buttons(Region row) {
        List<Button> buttons = new ArrayList<>();
        for (Node node : row.lookupAll(".button")) {
            if (node instanceof Button button && shown(button, row)) {
                buttons.add(button);
            }
        }
        buttons.sort(Comparator.comparingDouble(button -> sceneBounds(button).getMinX()));
        return buttons.stream()
                .map(button -> button.getText() == null || button.getText().isEmpty()
                        ? button.getTooltip().getText() : button.getText())
                .toList();
    }

    /** The row's label that says who rings. */
    static Label text(Region row) {
        return (Label) row.lookup(".chat-ring-bar-text");
    }
}
