package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.MarkdownView;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.avatarFill;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.click;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;

/**
 * The chat view's cards through its public interface, driven by a small test host in a themed scene that is never
 * shown: which room it shows, the cards' sides, names, times, avatars and widths, the placeholders of deleted and
 * unreadable messages, the mark of messages that are not verified, and links.
 */
class ChatViewCardsTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("while no room is open the view shows Choose a conversation; an open room shows its messages as cards,"
            + " oldest first, and closing it shows the text again")
    void followsTheOpenRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.me, "Hi Anna");
        ChatView view = laidOut(host.view());

        assertEquals("Choose a conversation", shownText(view, ".chat-no-room"));
        assertEquals(List.of(), cards(view));

        host.model.setOpenRoom(room);
        relayOut(view);

        assertEquals(List.of("Hello Lena", "Hi Anna"), cardTexts(view));
        assertNull(shownNode(view, ".chat-no-room"));

        host.model.setOpenRoom(null);
        relayOut(view);

        assertEquals("Choose a conversation", shownText(view, ".chat-no-room"));
        assertEquals(List.of(), cards(view));
    }

    @Test
    @DisplayName("others' cards sit on the left with the avatar before the text, the reader's own on the right with the"
            + " avatar after it, each with the author's initials, display name and the time")
    void sidesNamesAndTimes() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena", ChatTestHost.today(9, 5));
        host.write(room, host.me, "Hi Anna", ChatTestHost.today(9, 7));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region annas = card(view, "Hello Lena");
        Region mine = card(view, "Hi Anna");
        assertFalse(isOwn(annas));
        assertTrue(isOwn(mine));
        assertTrue(sceneBounds(bubble(annas)).getMinX() < 80, () -> "Anna's text at " + sceneBounds(bubble(annas)));
        assertTrue(sceneBounds(avatar(annas)).getMaxX() <= sceneBounds(bubble(annas)).getMinX());
        assertTrue(sceneBounds(bubble(mine)).getMaxX() > ChatTestHost.WIDTH - 80,
                () -> "my text at " + sceneBounds(bubble(mine)));
        assertTrue(sceneBounds(avatar(mine)).getMinX() >= sceneBounds(bubble(mine)).getMaxX());
        assertEquals("Anna", shownText(annas, ".chat-name"));
        assertEquals("09:05", shownText(annas, ".chat-time"));
        assertEquals("A", shownText(avatar(annas), ".chat-initials"));
        assertEquals("Lena", shownText(mine, ".chat-name"));
        assertEquals("09:07", shownText(mine, ".chat-time"));
        assertEquals("L", shownText(avatar(mine), ".chat-initials"));
    }

    @Test
    @DisplayName("the name's tooltip holds the full name and the person name, and name, tooltip and initials follow"
            + " changes of the person")
    void nameTooltipFollowsThePerson() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "Hello Lena");
        Label name = (Label) shownNode(card, ".chat-name");

        assertEquals("Anna Keller\nPerson name: anna", name.getTooltip().getText());

        host.anna.setDisplayName("Anna Maria");
        host.anna.setFullName("Anna Maria Weber");
        relayOut(view);

        assertEquals("Anna Maria", name.getText());
        assertEquals("Anna Maria Weber\nPerson name: anna", name.getTooltip().getText());
        assertEquals("AM", shownText(avatar(card), ".chat-initials"));
    }

    @Test
    @DisplayName("a person without a full name: the name's tooltip on a message's and on an arriving file's card holds"
            + " the person name alone, without an empty line, and the full name once the host sets one")
    void nameTooltipWithoutFullName() {
        ChatTestHost host = new ChatTestHost();
        ChatPerson frida = new ChatPerson("frida", "Frida", null);
        ChatRoom room = host.group("Friends", host.anna, frida);
        host.write(room, frida, "Hello all");
        host.arriving(room, frida, 3_000_000, 500);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Label onMessage = (Label) shownNode(card(view, "Hello all"), ".chat-name");
        Label onArriving = (Label) shownNode(card(view, "Sends a file of 3 MB"), ".chat-name");

        assertEquals("Person name: frida", onMessage.getTooltip().getText());
        assertEquals("Person name: frida", onArriving.getTooltip().getText());

        frida.setFullName("  ");
        relayOut(view);

        assertEquals("Person name: frida", onMessage.getTooltip().getText(), "a blank full name is none");

        frida.setFullName("Frida Lund");
        relayOut(view);

        assertEquals("Frida Lund\nPerson name: frida", onMessage.getTooltip().getText());
        assertEquals("Frida Lund\nPerson name: frida", onArriving.getTooltip().getText());
    }

    @Test
    @DisplayName("a message of another day shows its date with the time")
    void timeOfAnotherDay() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Long ago", ChatTestHost.at(2025, 3, 4, 18, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        String time = shownText(card(view, "Long ago"), ".chat-time");
        assertTrue(time.startsWith("4 ") && time.endsWith(" 2025, 18:30"), time);
    }

    @Test
    @DisplayName("the reader's own messages are told by the reader's id; while the reader is not known every card is"
            + " someone else's, and a reader set later moves their cards to the right at once")
    void ownMessagesByTheReadersId() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello Lena");
        host.write(room, host.me, "Hi Anna");
        host.model.setOpenRoom(room);
        host.model.setMe(null);
        ChatView view = laidOut(host.view());

        assertFalse(isOwn(card(view, "Hi Anna")));

        host.model.setMe(new ChatPerson("lena", "Lena", "Lena Berg"));
        relayOut(view);

        assertTrue(isOwn(card(view, "Hi Anna")), "the same id, another object");
        assertFalse(isOwn(card(view, "Hello Lena")));
        assertTrue(sceneBounds(bubble(card(view, "Hi Anna"))).getMaxX() > ChatTestHost.WIDTH - 80);
    }

    @Test
    @DisplayName("a person's avatar has a colour of the theme that comes from the id: the same for every object of the"
            + " person and after a new name, and not the same for everyone")
    void avatarColourFromTheId() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Friends", host.anna, host.ben, host.carl, host.dora, host.emil);
        ChatPerson annaAgain = new ChatPerson("anna", "Annie", "Anna Keller");
        List<ChatPerson> authors = List.of(host.anna, annaAgain, host.ben, host.carl, host.dora, host.emil, host.me);
        for (ChatPerson author : authors) {
            host.write(room, author, "From " + author.getDisplayName());
        }
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Paint annas = avatarFill(avatar(card(view, "From Anna")));
        assertEquals(annas, avatarFill(avatar(card(view, "From Annie"))), "another object of the same person");
        Set<Paint> fills = new HashSet<>();
        for (ChatPerson author : authors) {
            Paint fill = avatarFill(avatar(card(view, "From " + author.getDisplayName())));
            assertTrue(themeAvatarColours(view).contains(fill), () -> author + ": " + fill);
            fills.add(fill);
        }
        assertTrue(fills.size() > 1, "everyone in one colour");

        host.anna.setDisplayName("Anna K.");
        relayOut(view);

        assertEquals(annas, avatarFill(avatar(card(view, "From Anna"))));
    }

    @Test
    @DisplayName("a card is as wide as its text needs: a short text gives a narrow bubble, a long text wraps at 72 % of"
            + " the view, a message with a code block at 94 %, on both sides and after the view's width changed")
    void widths() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, LONG_TEXT);
        host.write(room, host.me, "Mine: " + LONG_TEXT);
        host.write(room, host.me, CODE);
        host.write(room, host.anna, "Short.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view(), 800, TALL);

        assertTrue(bubbleWidth(view, "Short.") < 120, () -> "short " + bubbleWidth(view, "Short."));
        assertShare(view, LONG_TEXT, 0.6, 0.72);
        assertShare(view, "Mine: " + LONG_TEXT, 0.6, 0.72);
        assertShare(view, CODE, 0.8, 0.94);

        ((Region) view.getScene().getRoot()).resize(500, TALL);
        view.getScene().getRoot().layout();
        relayOut(view);

        assertShare(view, LONG_TEXT, 0.6, 0.72);
        assertShare(view, CODE, 0.8, 0.94);
        assertTrue(bubbleWidth(view, "Short.") < 120);
    }

    @Test
    @DisplayName("a message typed on several lines shows its lines as typed: a single line break breaks the line, a"
            + " blank line starts a paragraph")
    void lineBreaks() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String typed = "Shopping:\nbread\n**milk**\n\nThanks!";
        host.write(room, host.anna, typed);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        List<String> paragraphs = new ArrayList<>();
        for (Node paragraph : ChatTestHost.markdown(card(view, typed)).lookupAll(".markdown-paragraph")) {
            StringBuilder text = new StringBuilder();
            for (Node run : ((TextFlow) paragraph).getChildren()) {
                text.append(run instanceof Text shown ? shown.getText() : "");
            }
            paragraphs.add(text.toString());
        }
        assertEquals(List.of("Shopping:\nbread\nmilk", "Thanks!"), paragraphs);
    }

    @Test
    @DisplayName("a message deleted later shows a placeholder with Deleted at and the time instead of its text, its"
            + " author's name kept")
    void deletedMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage secret = host.write(room, host.anna, "A secret");
        ChatMessage old = host.write(room, host.me, "Long gone");
        old.setDeletedAt(ChatTestHost.at(2025, 3, 4, 18, 30));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of("A secret", "Deleted at 4 Mar 2025, 18:30"), cardTexts(view).stream()
                .map(text -> text.replaceAll("Deleted at 4 \\S+ 2025", "Deleted at 4 Mar 2025")).toList());

        secret.setDeletedAt(ChatTestHost.today(10, 15));
        relayOut(view);

        Region card = card(view, "Deleted at 10:15");
        assertNull(ChatTestHost.markdown(card), "no text");
        assertEquals("Anna", shownText(card, ".chat-name"));
        assertTrue(isPlaceholder(card));
    }

    @Test
    @DisplayName("a message the device cannot read shows so, and its text once the host sets its text")
    void unreadableMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage later = host.write(room, host.anna, null);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region card = card(view, "This device cannot read this message yet.");
        assertTrue(isPlaceholder(card));

        later.setContent(ChatTestHost.text("Now **readable**"));
        relayOut(view);

        assertEquals(List.of("Now **readable**"), cardTexts(view));
        assertFalse(isPlaceholder(card(view, "Now **readable**")));
    }

    @Test
    @DisplayName("a message that is not verified carries Not verified with the note in its tooltip, beside the name on"
            + " either side, and follows changes; a verified one carries no mark")
    void notVerifiedMark() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage annas = host.write(room, host.anna, "Trust me");
        ChatMessage mine = host.write(room, host.me, "Me too");
        annas.setVerified(false);
        annas.setVerificationNote("No confirmed device of Anna's signed exactly this message.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Label mark = (Label) shownNode(card(view, "Trust me"), ".chat-not-verified");
        assertEquals("Not verified", mark.getText());
        assertEquals("No confirmed device of Anna's signed exactly this message.", mark.getTooltip().getText());
        assertNull(shownNode(card(view, "Me too"), ".chat-not-verified"));

        annas.setVerificationNote(null);
        mine.setVerified(false);
        relayOut(view);

        assertNull(mark.getTooltip(), "no note, no tooltip");
        Label myMark = (Label) shownNode(card(view, "Me too"), ".chat-not-verified");
        assertTrue(sceneBounds(myMark).getMaxX() <= sceneBounds(shownNode(card(view, "Me too"), ".chat-name")).getMinX(),
                "before the name on the right side");

        annas.setVerified(true);
        relayOut(view);

        assertNull(shownNode(card(view, "Trust me"), ".chat-not-verified"));
    }

    @Test
    @DisplayName("a message's note shows as an icon beside its time, the note its tooltip and a screen reader's help,"
            + " after the time on others' cards and before it on the reader's own; it makes no mark and follows"
            + " changes; without a note, or with a blank one, the card shows no icon and its line is as wide as"
            + " before, also on a card reused for another room's message")
    void noteIconBesideTheTime() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatRoom other = host.direct(host.ben);
        ChatMessage annas = host.write(room, host.anna, "See you at two");
        ChatMessage mine = host.write(room, host.me, "Fine");
        host.write(other, host.ben, "Hello");
        host.write(other, host.me, "Hi Ben");
        annas.setNote("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region annasCard = card(view, "See you at two");
        Label annasIcon = (Label) shownNode(annasCard, ".chat-note-icon");
        assertEquals("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.",
                annasIcon.getTooltip().getText());
        assertEquals("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.",
                annasIcon.getAccessibleHelp());
        assertTrue(sceneBounds(annasIcon).getMinX() >= sceneBounds(shownNode(annasCard, ".chat-time")).getMaxX(),
                "after the time on the left side");
        assertNull(shownNode(annasCard, ".chat-not-verified"), "a note makes a mark");
        assertNull(shownNode(card(view, "Fine"), ".chat-note-icon"), "no note, no icon");
        double plainWidth = sceneBounds(shownNode(card(view, "Fine"), ".chat-card-header")).getWidth();

        annas.setNote("Sent at 14:03 by Anna's clock, 26 minutes from the server's time.");
        mine.setNote("Written on another device.");
        relayOut(view);

        assertEquals("Sent at 14:03 by Anna's clock, 26 minutes from the server's time.",
                annasIcon.getTooltip().getText());
        Region myCard = card(view, "Fine");
        Label myIcon = (Label) shownNode(myCard, ".chat-note-icon");
        assertEquals("Written on another device.", myIcon.getTooltip().getText(), "the reader's own card");
        assertTrue(sceneBounds(myIcon).getMaxX() <= sceneBounds(shownNode(myCard, ".chat-time")).getMinX(),
                "before the time on the right side");

        annas.setNote("  ");
        mine.setNote(null);
        relayOut(view);

        assertNull(shownNode(annasCard, ".chat-note-icon"), "a blank note is none");
        assertEquals(plainWidth, sceneBounds(shownNode(myCard, ".chat-card-header")).getWidth(),
                "the line without a note as wide as before");

        annas.setNote("Sent at 14:03 by Anna's clock, 26 minutes from the server's time.");
        host.model.setOpenRoom(other);
        relayOut(view);

        assertEquals(List.of("Hello", "Hi Ben"), cardTexts(view));
        for (Region card : cards(view)) {
            assertNull(shownNode(card, ".chat-note-icon"), "a note of the message before");
        }
    }

    @Test
    @DisplayName("a message that is not verified shows its verification note and its note in the tooltip of Not"
            + " verified, a blank line apart, and the note's icon too; each note alone in the mark's tooltip when the"
            + " other is gone")
    void notVerifiedWithNote() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage annas = host.write(room, host.anna, "Trust me");
        annas.setVerified(false);
        annas.setVerificationNote("No confirmed device of Anna's signed exactly this message.");
        annas.setNote("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region card = card(view, "Trust me");
        Label mark = (Label) shownNode(card, ".chat-not-verified");
        assertEquals("No confirmed device of Anna's signed exactly this message.\n\n"
                + "Sent at 14:02 by Anna's clock, 25 minutes from the server's time.", mark.getTooltip().getText());
        Label icon = (Label) shownNode(card, ".chat-note-icon");
        assertEquals("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.", icon.getTooltip().getText());
        assertTrue(sceneBounds(icon).getMaxX() <= sceneBounds(mark).getMinX(), "the icon by the time, the mark after");

        annas.setVerificationNote(null);
        relayOut(view);

        assertEquals("Sent at 14:02 by Anna's clock, 25 minutes from the server's time.", mark.getTooltip().getText(),
                "the note alone");

        annas.setVerificationNote("No confirmed device of Anna's signed exactly this message.");
        annas.setNote(" ");
        relayOut(view);

        assertEquals("No confirmed device of Anna's signed exactly this message.", mark.getTooltip().getText(),
                "the verification note alone, as without a note");
        assertNull(shownNode(card, ".chat-note-icon"), "a blank note shows no icon");

        annas.setVerificationNote(null);
        relayOut(view);

        assertNull(mark.getTooltip(), "no notes, no tooltip");
    }

    @Test
    @DisplayName("a click on a link in a message hands its address to onOpenLink, the handler of the moment; without"
            + " one the click does nothing")
    void links() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "See [the plan](https://example.com/plan) and https://example.com/b.");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "See [the plan](https://example.com/plan) and https://example.com/b.");
        List<Node> links = List.copyOf(card.lookupAll(".markdown-link"));

        click(links.get(0));

        assertEquals(List.of("https://example.com/plan"), host.openedLinks);

        List<String> later = new ArrayList<>();
        view.setOnOpenLink(later::add);
        click(links.get(links.size() - 1));
        view.setOnOpenLink(null);
        click(links.get(0));

        assertEquals(List.of("https://example.com/b"), later);
        assertEquals(List.of("https://example.com/plan"), host.openedLinks);
        assertNull(view.getOnOpenLink());
    }

    @Test
    @DisplayName("the view's and the cards' texts come from the model's texts and follow their changes")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Gone").setDeletedAt(ChatTestHost.today(10, 15));
        host.write(room, host.anna, null);
        host.write(room, host.anna, "Doubtful").setVerified(false);
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();

        texts.setChooseConversationText("Pick a chat");
        relayOut(view);
        assertEquals("Pick a chat", shownText(view, ".chat-no-room"));

        host.model.setOpenRoom(room);
        texts.setDeletedText("Removed {0}");
        texts.setUnreadableText("Locked");
        texts.setNotVerifiedText("Unchecked");
        texts.setPersonTooltipText("{1}: {0}");
        relayOut(view);

        assertEquals(List.of("Removed 10:15", "Locked", "Doubtful"), cardTexts(view));
        assertEquals("Unchecked", shownText(card(view, "Doubtful"), ".chat-not-verified"));
        assertEquals("anna: Anna Keller",
                ((Label) shownNode(card(view, "Doubtful"), ".chat-name")).getTooltip().getText());
    }

    @Test
    @DisplayName("a card's text, a Markdown view, takes its texts from the model's texts and follows their changes:"
            + " the menu entries, a code block's copy button, the tasks and the images")
    void markdownTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, CODE);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();
        MarkdownView text = (MarkdownView) shownNode(card(view, cardTexts(view).getFirst()), ".chat-text");

        assertEquals(List.of("Copy", "Copy with header", "Select column", "Copy code", "Open", "Done",
                "Image not found", "Image format not supported", "Image too large", "Open image", "Fit", "100%",
                "Copy image", "Save as..."), markdownTexts(text));

        texts.setCopyText("Kopieren");
        texts.setCopyWithHeaderText("Mit Kopfzeile kopieren");
        texts.setSelectColumnText("Spalte auswählen");
        texts.setCopyCodeText("Code kopieren");
        texts.setTaskOpenText("Offen");
        texts.setTaskDoneText("Erledigt");
        texts.setImageMissingText("Bild nicht gefunden");
        texts.setImageUnsupportedText("Bildformat nicht unterstützt");
        texts.setImageTooLargeText("Bild zu groß");
        texts.setOpenImageText("Bild öffnen");
        texts.setFitImageText("Einpassen");
        texts.setActualImageSizeText("Originalgröße");
        texts.setCopyImageText("Bild kopieren");
        texts.setSaveImageText("Speichern unter ...");

        assertEquals(List.of("Kopieren", "Mit Kopfzeile kopieren", "Spalte auswählen", "Code kopieren", "Offen",
                "Erledigt", "Bild nicht gefunden", "Bildformat nicht unterstützt", "Bild zu groß", "Bild öffnen",
                "Einpassen", "Originalgröße", "Bild kopieren", "Speichern unter ..."), markdownTexts(text));
    }

    /** The texts a card's Markdown view shows, in the order of ChatTexts' section <i>A message's text</i>. */
    private static List<String> markdownTexts(MarkdownView text) {
        return List.of(text.getCopyText(), text.getCopyWithHeaderText(), text.getSelectColumnText(),
                text.getCopyCodeText(), text.getTaskOpenText(), text.getTaskDoneText(), text.getImageMissingText(),
                text.getImageUnsupportedText(), text.getImageTooLargeText(), text.getOpenImageText(),
                text.getFitImageText(), text.getActualImageSizeText(), text.getCopyImageText(),
                text.getSaveImageText());
    }

    @Test
    @DisplayName("a card's time follows the patterns of the model's texts: a time of today and one of another day")
    void timePatterns() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Long ago", ZonedDateTime.of(2025, 3, 4, 18, 30, 0, 0,
                ZoneId.systemDefault()).toInstant());
        host.write(room, host.anna, "Today", ChatTestHost.today(9, 5));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        ChatTexts texts = host.model.getTexts();

        assertEquals("09:05", shownText(card(view, "Today"), ".chat-time"));

        texts.setTimeFormatText("H.mm 'Uhr'");
        texts.setDateTimeFormatText("dd.MM.yyyy, H.mm");
        relayOut(view);

        assertEquals("9.05 Uhr", shownText(card(view, "Today"), ".chat-time"));
        assertEquals("04.03.2025, 18.30", shownText(card(view, "Long ago"), ".chat-time"));

        texts.setTimeFormatText("not a pattern {");
        relayOut(view);

        assertEquals("09:05", shownText(card(view, "Today"), ".chat-time"), "a pattern the formatter refuses");
    }

    @Test
    @DisplayName("the view keeps the model it was given and rejects none")
    void model() {
        ChatModel model = new ChatModel();

        assertSame(model, new ChatView(model).getModel());
        assertThrows(NullPointerException.class, () -> new ChatView(null));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");
    /** A view's height that shows all cards of a few long messages, also when narrow. */
    private static final double TALL = 1200;
    private static final String LONG_TEXT = "This is a long message that goes on and on. ".repeat(12);
    private static final String CODE = "Look at this:\n\n```java\nint answer = compute(\"" + "x".repeat(150)
            + "\");\n```";

    private static double bubbleWidth(ChatView view, String text) {
        return bubble(card(view, text)).getWidth();
    }

    /** Asserts that the bubble of a text takes a share of the view's width between the bounds. */
    private static void assertShare(ChatView view, String text, double atLeast, double atMost) {
        double share = bubbleWidth(view, text) / view.getWidth();
        assertTrue(share >= atLeast && share <= atMost,
                () -> "a share of " + share + " of " + view.getWidth() + " for " + text.substring(0, 12));
    }

    private static final PseudoClass PLACEHOLDER = PseudoClass.getPseudoClass("placeholder");

    private static boolean isOwn(Region card) {
        return card.getPseudoClassStates().contains(OWN);
    }

    private static boolean isPlaceholder(Region card) {
        return bubble(card).getPseudoClassStates().contains(PLACEHOLDER);
    }

    private static Region bubble(Region card) {
        return (Region) shownNode(card, ".chat-bubble");
    }


    /** The eight avatar colours of the theme, as its tokens resolve in the view's scene. */
    private static Set<Paint> themeAvatarColours(ChatView view) {
        Set<Paint> colours = new HashSet<>();
        StackPane root = (StackPane) view.getScene().getRoot();
        for (int i = 1; i <= 8; i++) {
            Region swatch = new Region();
            swatch.setStyle("-fx-background-color: -fx-chat-avatar-" + i + "-color;");
            root.getChildren().add(swatch);
            swatch.applyCss();
            colours.add(swatch.getBackground().getFills().get(0).getFill());
            root.getChildren().remove(swatch);
        }
        return colours;
    }
}
