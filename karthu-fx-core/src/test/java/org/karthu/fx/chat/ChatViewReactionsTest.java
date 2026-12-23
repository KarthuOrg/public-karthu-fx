package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;

/**
 * The reactions people gave a message, as the chat view shows them, through its public interface, driven by a small
 * test host in a themed scene that is laid out between the steps: a chip per reaction given at the bottom of the
 * bubble, in a fixed order, with its count, the reader's own marked, a tooltip and an accessible text that name who
 * reacted, none where a message shows no content or in the personal room. The tests run on the JavaFX thread, as the
 * host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewReactionsTest {

    private static final PseudoClass MINE = PseudoClass.getPseudoClass("mine");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a message shows a chip per reaction given, heart, thumbs up, thumbs down, each with its count, inside"
            + " the bubble below the content at the start of a line of its own, the reader's own chip marked")
    void chipsInOrder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.ben, ChatReaction.THUMBS_DOWN);
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        plan.getReactions().put(host.me, ChatReaction.THUMBS_UP);
        plan.getReactions().put(host.carl, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "The plan is ready.");

        assertEquals(List.of("heart 2", "thumbs-up 1", "thumbs-down 1"), chipTexts(card));
        assertEquals(List.of(false, true, false), chips(card).stream().map(ChatViewReactionsTest::mine).toList());
        Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
        Bounds text = sceneBounds(markdown(card));
        for (Button chip : chips(card)) {
            Bounds bounds = sceneBounds(chip);
            assertTrue(bounds.getMinY() >= text.getMaxY() - 0.5, () -> "not below the text: " + bounds);
            assertTrue(bounds.getMaxY() <= bubble.getMaxY() + 0.5 && bounds.getMaxX() <= bubble.getMaxX() + 0.5,
                    () -> "not inside the bubble: " + bounds + " in " + bubble);
        }
        assertTrue(sceneBounds(chips(card).getFirst()).getMinX() - bubble.getMinX() <= 12,
                "not at the start of the line");
    }

    @Test
    @DisplayName("a chip's tooltip names the reaction and who gave it, you first, then the others in the map's order by"
            + " their display names; its accessible text adds the count; neither is in the tab order")
    void tooltipAndAccessibleText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.ben, ChatReaction.HEART);
        plan.getReactions().put(host.carl, ChatReaction.THUMBS_UP);
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        plan.getReactions().put(host.me, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        List<Button> chips = chips(card(view, "The plan is ready."));

        assertEquals("Heart: you, Ben and Anna", chips.get(0).getTooltip().getText());
        assertEquals("Thumbs up: Carl", chips.get(1).getTooltip().getText());
        assertEquals("Heart, 3: you, Ben and Anna", chips.get(0).getAccessibleText());
        assertEquals("Thumbs up, 1: Carl", chips.get(1).getAccessibleText());
        assertTrue(chips.stream().noneMatch(Node::isFocusTraversable), "a chip in the tab order");
    }

    @Test
    @DisplayName("a chip's tooltip names at most ten people, you among them, then how many more gave the reaction")
    void tenNamesAndMore() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Club", host.anna);
        ChatMessage party = host.write(room, host.anna, "Party on Friday!");
        for (int i = 1; i <= 12; i++) {
            party.getReactions().put(new ChatPerson("guest-" + i, "Guest " + i), ChatReaction.HEART);
        }
        party.getReactions().put(host.me, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Button chip = chips(card(view, "Party on Friday!")).getFirst();

        assertEquals("heart 13", reactionOf(chip) + " " + count(chip));
        assertEquals("Heart: you, Guest 1, Guest 2, Guest 3, Guest 4, Guest 5, Guest 6, Guest 7, Guest 8, Guest 9"
                + " and 3 more", chip.getTooltip().getText());
        assertEquals("Heart, 13: you, Guest 1, Guest 2, Guest 3, Guest 4, Guest 5, Guest 6, Guest 7, Guest 8, Guest 9"
                + " and 3 more", chip.getAccessibleText());
    }

    @Test
    @DisplayName("a deleted, an unreadable message and a group of files show no chips, nor does any message of the"
            + " personal room, whatever their maps hold")
    void noChips() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Shown with its chip").getReactions().put(host.ben, ChatReaction.HEART);
        ChatMessage gone = host.write(room, host.anna, "Gone");
        gone.setDeletedAt(ChatTestHost.today(10, 15));
        ChatMessage locked = host.write(room, host.ben, null);
        ChatFileGroup photos = new ChatFileGroup("anna-1", 2);
        ChatMessage beach = host.share(room, host.anna, "Beach.jpg", ChatTestHost.today(11, 0), photos);
        ChatMessage dunes = host.share(room, host.anna, "Dunes.jpg", ChatTestHost.today(11, 0), photos);
        for (ChatMessage message : List.of(gone, locked, beach, dunes)) {
            message.getReactions().put(host.ben, ChatReaction.THUMBS_UP);
        }
        ChatRoom notes = host.personal();
        host.write(notes, host.me, "Buy milk").getReactions().put(host.me, ChatReaction.HEART);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatViewFileGroupsTest.group(view, "2 files");

        assertEquals(List.of("heart 1"), shownChips(view), "chips on a card that shows none");

        host.model.setOpenRoom(notes);
        laidOut(view);
        card(view, "Buy milk");
        assertEquals(List.of(), shownChips(view), "chips in the personal room");
    }

    @Test
    @DisplayName("a change of the map, a person's name or a text shows at once: a reaction put, replaced and removed")
    void changesShowAtOnce() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "The plan is ready.");
        assertEquals(List.of(), chipTexts(card));

        plan.getReactions().put(host.anna, ChatReaction.THUMBS_UP);
        laidOut(view);
        assertEquals(List.of("thumbs-up 1"), chipTexts(card));

        plan.getReactions().put(host.me, ChatReaction.THUMBS_UP);
        laidOut(view);
        assertEquals(List.of("thumbs-up 2"), chipTexts(card));
        assertTrue(mine(chips(card).getFirst()));

        plan.getReactions().put(host.me, ChatReaction.HEART);
        laidOut(view);
        assertEquals(List.of("heart 1", "thumbs-up 1"), chipTexts(card));
        assertEquals(List.of(true, false), chips(card).stream().map(ChatViewReactionsTest::mine).toList());

        host.anna.setDisplayName("Anna B.");
        host.model.getTexts().setThumbsUpText("Daumen hoch");
        assertEquals("Daumen hoch: Anna B.", chips(card).get(1).getTooltip().getText());
        host.model.getTexts().setReactionYouText("du");
        host.model.getTexts().setReactionAccessibleText("{0} ({1}): {2}");
        assertEquals("Heart (1): du", chips(card).getFirst().getAccessibleText());

        plan.getReactions().remove(host.me);
        plan.getReactions().remove(host.anna);
        laidOut(view);
        assertEquals(List.of(), chipTexts(card));
    }

    @Test
    @DisplayName("the last card that gets its first chip while the reader saw it at the bottom keeps the newest message"
            + " whole at the bottom, and the bubble is at least as wide as its chips")
    void theLastCardGetsItsFirstChip() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage last = null;
        for (int i = 0; i < 40; i++) {
            last = host.write(room, i % 2 == 0 ? host.anna : host.me, i == 39 ? "Ok" : "Message " + i);
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatTestHost.settle(view);
        double listBottom = sceneBounds(view.lookup(".chat-messages")).getMaxY();
        assertEquals(listBottom, sceneBounds(card(view, "Ok")).getMaxY(), 0.5);

        last.getReactions().put(host.anna, ChatReaction.HEART);
        last.getReactions().put(host.ben, ChatReaction.THUMBS_UP);
        last.getReactions().put(host.carl, ChatReaction.THUMBS_DOWN);
        ChatTestHost.settle(view);

        Region card = card(view, "Ok");
        assertEquals(3, chips(card).size());
        assertEquals(listBottom, sceneBounds(card).getMaxY(), 0.5, "the newest not whole at the bottom");
        Bounds bubble = sceneBounds(shownNode(card, ".chat-bubble"));
        assertTrue(sceneBounds(chips(card).getLast()).getMaxX() <= bubble.getMaxX() - 4,
                () -> "the chips do not fit the bubble " + bubble);
    }

    @Test
    @DisplayName("a chip's icon and its count stand in the middle of the chip's height, the icon's drawn shape too, so"
            + " that a heart neither sits high nor touches the chip's frame")
    void iconAndCountInTheMiddle() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben, host.carl);
        ChatMessage plan = host.write(room, host.anna, "The plan is ready.");
        plan.getReactions().put(host.anna, ChatReaction.HEART);
        plan.getReactions().put(host.me, ChatReaction.THUMBS_UP);
        plan.getReactions().put(host.ben, ChatReaction.THUMBS_DOWN);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        for (Button chip : chips(card(view, "The plan is ready."))) {
            Bounds bounds = sceneBounds(chip);
            double middle = (bounds.getMinY() + bounds.getMaxY()) / 2;
            Bounds icon = drawn((Text) chip.lookup(".chat-reaction-icon"));
            Bounds count = sceneBounds(chip.lookup(".chat-reaction-count"));
            String reaction = reactionOf(chip);
            assertEquals(middle, (icon.getMinY() + icon.getMaxY()) / 2, 1,
                    () -> reaction + ": the icon " + icon + " not in the middle of " + bounds);
            assertEquals(middle, (count.getMinY() + count.getMaxY()) / 2, 1,
                    () -> reaction + ": the count " + count + " not in the middle of " + bounds);
        }
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** What the chips the view shows show, by their reactions' ids and counts, from top to bottom, left to right. */
    static List<String> shownChips(ChatView view) {
        List<String> shown = new ArrayList<>();
        for (Region card : ChatTestHost.cards(view)) {
            shown.addAll(chipTexts(card));
        }
        return shown;
    }

    /** The chips a card shows, from left to right. */
    static List<Button> chips(Region card) {
        List<Button> chips = new ArrayList<>();
        for (Node node : card.lookupAll(".chat-reaction")) {
            if (shown(node, card)) {
                chips.add((Button) node);
            }
        }
        chips.sort(Comparator.comparingDouble(chip -> sceneBounds(chip).getMinX()));
        return chips;
    }

    /** What each chip of a card shows, from left to right: its reaction's id, by its icon's class, and its count. */
    static List<String> chipTexts(Region card) {
        return chips(card).stream().map(chip -> reactionOf(chip) + " " + count(chip)).toList();
    }

    /** The id of the reaction a chip shows, by the style class of its icon. */
    static String reactionOf(Button chip) {
        Node icon = chip.lookup(".chat-reaction-icon");
        for (ChatReaction reaction : ChatReaction.all()) {
            if (icon.getStyleClass().contains("chat-reaction-" + reaction.getId())) {
                return reaction.getId();
            }
        }
        return fail("a chip's icon of no reaction: " + icon.getStyleClass());
    }

    /** The count a chip shows. */
    static String count(Button chip) {
        return ((Label) chip.lookup(".chat-reaction-count")).getText();
    }

    /** The bounds of what a text draws, its glyphs' shapes, in the scene, as against the line it takes. */
    static Bounds drawn(Text text) {
        text.setBoundsType(TextBoundsType.VISUAL);
        try {
            return text.localToScene(text.getBoundsInLocal());
        } finally {
            text.setBoundsType(TextBoundsType.LOGICAL);
        }
    }

    /** Whether a chip is marked as the reader's own reaction. */
    static boolean mine(Button chip) {
        return chip.getPseudoClassStates().contains(MINE);
    }
}
