package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.karthu.fx.chat.ChatViewSecretInputTest.SecretSends;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewDeletingTest.rightClick;
import static org.karthu.fx.chat.ChatViewInputTest.codeMode;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.textMode;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewReactionBarTest.barButtons;
import static org.karthu.fx.chat.ChatViewReactionBarTest.barTexts;
import static org.karthu.fx.chat.ChatViewReactionBarTest.pointer;
import static org.karthu.fx.chat.ChatViewSecretInputTest.labelField;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;
import static org.karthu.fx.chat.ChatViewSecretInputTest.valueField;

/**
 * The reader replying to a message through the chat view's public interface, driven by a small test host in a themed
 * scene that is laid out between the steps: ↩ beside the bubble or <i>Reply</i> in the context menus opens a reply bar
 * above the input, which waits in the room's draft, Escape and ✕ cancel it and keep the text, and a text or a secret
 * sent while it is open goes to {@code onReply} with the room, the content and the original, in place of
 * {@code onSend} and {@code onSendSecret}, with the same stage. The tests record the handlers' calls and answer their
 * stages as an application does. They run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewReplyingTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("↩, first in the bar beside the bubble, opens a reply bar above the input with the reply icon, Reply"
            + " to and the author's name, the original's first line and ✕ Cancel reply, and the text area gets the"
            + " focus")
    void barOpensAReply() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Can you send me the **price list**?\nThe one of 2027.");
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        view.setOnReact((message, reaction) -> { });
        Region card = card(view, "Can you send me the **price list**?\nThe one of 2027.");
        assertNull(replyBar(view), "a reply bar at rest");

        pointer(card, MouseEvent.MOUSE_ENTERED);
        assertEquals(List.of("Reply", "Heart", "Thumbs up", "Thumbs down"), barTexts(card));
        barButtons(card).getFirst().fire();
        relayOut(view);

        Region bar = replyBar(view);
        assertTrue(bar != null, "no reply bar");
        assertTrue(shownNode(bar, ".chat-reply-bar-icon") != null, "no reply icon");
        assertEquals("Reply to Anna", shownText(bar, ".chat-reply-bar-title"));
        assertEquals("Can you send me the price list?", shownText(bar, ".chat-reply-bar-text"),
                "not the first line without its marks");
        assertEquals("Reply to Anna: Can you send me the price list?", bar.getAccessibleText());
        Button cancel = cancelButton(view);
        assertEquals("Cancel reply", cancel.getTooltip().getText());
        assertEquals("Cancel reply", cancel.getAccessibleText());
        assertFalse(cancel.isFocusTraversable(), "✕ in the tab order");
        assertTrue(sceneBounds(bar).getMaxY() <= sceneBounds(input(view)).getMinY(), "the bar not above the input");
        assertSame(input(view), view.getScene().getFocusOwner(), "the focus not in the text area");
    }

    @Test
    @DisplayName("the reply bar shows the emojis of the original's first line as drawings, on one line cut off with an"
            + " ellipsis, never within an emoji; it follows the view's width and convertSmileys and convertEmojiNames")
    void theBarShowsEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String original = "\u2764\uFE0F :-) :rocket:\nSecond line";
        host.write(room, host.anna, original);
        host.write(room, host.anna, ":rocket:".repeat(100));
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        replyButton(view, original).fire();
        relayOut(view);

        assertEquals("\u2764\uFE0F \uD83D\uDE42 \uD83D\uDE80", ChatViewQuoteTest.shown(replyLabel(view)));
        assertEquals(List.of("\u2764\uFE0F", "\uD83D\uDE42", "\uD83D\uDE80"),
                ChatViewQuoteTest.emojis(replyLabel(view)));
        assertEquals("Reply to Anna: \u2764\uFE0F \uD83D\uDE42 \uD83D\uDE80", replyBar(view).getAccessibleText());
        double height = replyBar(view).getHeight();

        view.setConvertSmileys(false);
        relayOut(view);
        assertEquals("\u2764\uFE0F :-) \uD83D\uDE80", ChatViewQuoteTest.shown(replyLabel(view)));
        view.setConvertEmojiNames(false);
        relayOut(view);
        assertEquals("\u2764\uFE0F :-) :rocket:", ChatViewQuoteTest.shown(replyLabel(view)));
        assertEquals("Reply to Anna: \u2764\uFE0F :-) :rocket:", replyBar(view).getAccessibleText());

        view.setConvertEmojiNames(true);
        relayOut(view);
        replyButton(view, ":rocket:".repeat(100)).fire();
        relayOut(view);
        int wide = assertCutRockets(view);
        assertEquals(height, replyBar(view).getHeight(), "another height for a line that is cut off");
        ((Region) view.getScene().getRoot()).resize(400, 600);
        relayOut(view);
        int narrow = assertCutRockets(view);
        assertTrue(narrow < wide, () -> narrow + " rockets in the narrow view, " + wide + " in the wide one");
    }

    /** Asserts that the reply bar shows whole rockets and an ellipsis on one line inside it, and gives how many. */
    private static int assertCutRockets(ChatView view) {
        Label text = replyLabel(view);
        int rockets = ChatViewQuoteTest.emojis(text).size();
        assertEquals("\uD83D\uDE80".repeat(rockets) + text.getEllipsisString(), ChatViewQuoteTest.shown(text));
        assertTrue(rockets > 5, () -> "only " + rockets + " rockets");
        assertTrue(sceneBounds(text.lookup(".text")).getMaxX() <= sceneBounds(cancelButton(view)).getMinX(),
                "the ellipsis under the cancel button");
        assertEquals(1, text.lookupAll(".markdown-emoji").stream()
                .map(emoji -> sceneBounds(emoji).getMinY()).distinct().count(), "more than one line");
        return rockets;
    }

    @Test
    @DisplayName("Reply stands first in the list's context menu and in the menu of a card's text, before the reactions;"
            + " it opens a reply, and another one replaces the reply open, the text staying")
    void menusOpenAReplyAndAnotherReplacesIt() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Does anyone know whether they need a packed lunch?");
        host.write(room, host.ben, "The trip is on *Friday*.");
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        view.setOnReact((message, reaction) -> { });

        ContextMenu menu = rightClick(avatar(card(view, "Does anyone know whether they need a packed lunch?")));
        assertEquals(List.of("Reply", "Heart", "Thumbs up", "Thumbs down", "", "Copy text"), entries(menu));
        entry(menu, "Reply").fire();
        relayOut(view);
        assertEquals("Reply to Anna", replyTitle(view));
        assertSame(input(view), view.getScene().getFocusOwner(), "the focus not in the text area");
        type(view, "Yes, and a drink.");

        menu = rightClick(ChatTestHost.markdown(card(view, "The trip is on *Friday*."))
                .lookup(".markdown-paragraph"));
        assertEquals(List.of("Reply", "Heart", "Thumbs up", "Thumbs down", "", "Copy", "", "Copy text"),
                entries(menu));
        entry(menu, "Reply").fire();
        relayOut(view);

        assertEquals("Reply to Ben", replyTitle(view));
        assertEquals("The trip is on Friday.", replyText(view));
        assertEquals("Reply to Ben: The trip is on Friday.", replyBar(view).getAccessibleText());
        assertEquals("Yes, and a drink.", input(view).getText(), "the text went with the reply replaced");
    }

    @Test
    @DisplayName("Escape in the input cancels an open reply and keeps the text, and does nothing else then: the attached"
            + " files stay until the next Escape; ✕ cancels it too, the focus in the text area")
    void escapeAndCancelKeepTheText() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Can you send me the price list?");
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        view.setOnSendFiles((to, paths) -> { });
        replyButton(view, "Can you send me the price list?").fire();
        relayOut(view);
        type(view, "Here it is");
        view.fileAttaching().drop(List.of(Files.createFile(folder.resolve("Prices.pdf"))));
        relayOut(view);

        press(view, KeyCode.ESCAPE);
        relayOut(view);

        assertNull(replyBar(view), "the reply stayed");
        assertEquals("Here it is", input(view).getText());
        assertEquals(List.of("Prices.pdf"), attachedNames(view), "the Escape took the files back too");
        press(view, KeyCode.ESCAPE);
        relayOut(view);
        assertEquals(List.of(), attachedNames(view), "the next Escape kept the files");

        replyButton(view, "Can you send me the price list?").fire();
        relayOut(view);
        view.getScene().getRoot().requestFocus();
        cancelButton(view).fire();
        relayOut(view);

        assertNull(replyBar(view), "✕ kept the reply");
        assertEquals("Here it is", input(view).getText());
        assertSame(input(view), view.getScene().getFocusOwner(), "the focus not in the text area");
    }

    @Test
    @DisplayName("a text sent while a reply is open goes to onReply in place of onSend, with the room, the text and"
            + " the original: Sending ... while the stage runs, the reply bar still there, and once it completes the"
            + " input and the reply bar clear; the next text goes to onSend")
    void aTextGoesToOnReply() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage question = host.write(room, host.anna, "Can you send me the price list?");
        host.model.setOpenRoom(room);
        List<Reply> replies = new ArrayList<>();
        ChatView view = replyingView(host, replies);
        Sends sends = new Sends(view);
        replyButton(view, "Can you send me the price list?").fire();
        relayOut(view);

        type(view, "Here it is, the **2027** list.");
        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals(0, sends.size(), "the reply went to onSend");
        assertEquals(1, replies.size());
        ChatReply reply = replies.getFirst().reply();
        assertSame(room, reply.room());
        assertEquals(new ChatContent.Text("Here it is, the **2027** list."), reply.content());
        assertSame(question, reply.original());
        assertEquals("Sending ...", status(view));
        assertTrue(input(view).isDisabled(), "the input takes text while it sends");
        assertEquals("Reply to Anna", replyTitle(view), "the reply bar went before the stage completed");
        assertTrue(cancelButton(view).isDisabled(), "✕ cancels the reply while it is sent");

        replies.getFirst().stage().complete(null);
        settle(view);

        assertNull(replyBar(view), "the reply bar stayed");
        assertEquals("", input(view).getText());
        assertNull(status(view));
        type(view, "And the old one.");
        press(view, KeyCode.ENTER);
        assertEquals(1, replies.size(), "a text after the reply went to onReply");
        assertEquals("And the old one.", sends.last().markdown());
    }

    @Test
    @DisplayName("code sent while a reply is open goes to onReply as its fenced block, and a secret in place of"
            + " onSendSecret, with its label and value; once it completes the input is on Text without the reply")
    void codeAndASecretGoToOnReply() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage question = host.write(room, host.anna, "Which is the WLAN password?");
        host.model.setOpenRoom(room);
        List<Reply> replies = new ArrayList<>();
        ChatView view = replyingView(host, replies);
        new Sends(view);
        SecretSends secrets = new SecretSends(view);
        relayOut(view);
        replyButton(view, "Which is the WLAN password?").fire();
        codeMode(view).fire();
        relayOut(view);
        type(view, "int x;");
        press(view, KeyCode.ENTER);
        replies.getLast().stage().complete(null);
        settle(view);
        assertEquals(new ChatContent.Text("```java\nint x;\n```"), replies.getLast().reply().content());

        replyButton(view, "Which is the WLAN password?").fire();
        secretMode(view).fire();
        relayOut(view);
        assertEquals("Reply to Anna", replyTitle(view), "no reply bar in Secret");
        labelField(view).setText("WLAN Zuhause");
        ChatViewSecretInputTest.type(view, "correct horse");
        ChatViewSecretInputTest.press(valueField(view), KeyCode.ENTER, false);

        assertEquals(0, secrets.size(), "the reply went to onSendSecret");
        assertEquals(2, replies.size());
        ChatReply reply = replies.getLast().reply();
        assertSame(room, reply.room());
        assertEquals(new ChatContent.Secret("WLAN Zuhause", "correct horse"), reply.content());
        assertSame(question, reply.original());

        replies.getLast().stage().complete(null);
        settle(view);
        assertNull(replyBar(view), "the reply bar stayed");
        assertTrue(textMode(view).isSelected(), "the input stayed on Secret");
    }

    @Test
    @DisplayName("a failed stage gives the text and the reply back: the reply bar stays, the line says why, and the"
            + " next Enter sends the reply again")
    void aFailedReplyKeepsTextAndReply() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage question = host.write(room, host.anna, "Can you send me the price list?");
        host.model.setOpenRoom(room);
        List<Reply> replies = new ArrayList<>();
        ChatView view = replyingView(host, replies);
        replyButton(view, "Can you send me the price list?").fire();
        type(view, "Here it is.");
        press(view, KeyCode.ENTER);

        replies.getFirst().stage().completeExceptionally(new IllegalStateException("the server did not answer"));
        settle(view);

        assertEquals("Here it is.", input(view).getText());
        assertEquals("Reply to Anna", replyTitle(view));
        assertEquals("Not sent: the server did not answer", status(view));
        assertFalse(cancelButton(view).isDisabled(), "✕ off after the failure");
        press(view, KeyCode.ENTER);
        assertEquals(2, replies.size());
        assertSame(question, replies.getLast().reply().original());
    }

    @Test
    @DisplayName("a reply belongs to the room's draft: another room shows its own reply or none, and back in the room"
            + " the reply is there again with the text")
    void aReplyWaitsInItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.write(anna, host.anna, "Can you send me the price list?");
        host.write(ben, host.ben, "Are you coming on Friday?");
        host.model.setOpenRoom(anna);
        ChatView view = replyingView(host, new ArrayList<>());
        replyButton(view, "Can you send me the price list?").fire();
        type(view, "Here it is.");

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(replyBar(view), "Anna's reply in Ben's room");
        assertEquals("", input(view).getText());
        replyButton(view, "Are you coming on Friday?").fire();
        relayOut(view);
        assertEquals("Reply to Ben", replyTitle(view));

        host.model.setOpenRoom(anna);
        relayOut(view);
        assertEquals("Reply to Anna", replyTitle(view));
        assertEquals("Can you send me the price list?", replyText(view));
        assertEquals("Here it is.", input(view).getText());
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertEquals("Reply to Ben", replyTitle(view));
    }

    @Test
    @DisplayName("a reply sent in one room stays with it: its outcome comes back to that room's draft, a failure with"
            + " the text and the reply, a success without them")
    void aReplySentStaysInItsRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.write(anna, host.anna, "Can you send me the price list?");
        host.model.setOpenRoom(anna);
        List<Reply> replies = new ArrayList<>();
        ChatView view = replyingView(host, replies);
        replyButton(view, "Can you send me the price list?").fire();
        type(view, "Here it is.");
        press(view, KeyCode.ENTER);
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(replyBar(view), "Anna's reply in Ben's room while it is sent");

        replies.getFirst().stage().completeExceptionally(new IllegalStateException("too late"));
        settle(view);
        assertNull(replyBar(view), "Anna's failed reply in Ben's room");
        host.model.setOpenRoom(anna);
        relayOut(view);
        assertEquals("Reply to Anna", replyTitle(view), "the failed reply went");
        assertEquals("Here it is.", input(view).getText());

        press(view, KeyCode.ENTER);
        host.model.setOpenRoom(ben);
        relayOut(view);
        replies.getLast().stage().complete(null);
        settle(view);
        host.model.setOpenRoom(anna);
        relayOut(view);
        assertNull(replyBar(view), "the reply sent stayed in its draft");
        assertEquals("", input(view).getText());
    }

    @Test
    @DisplayName("files attached with the text go to onSendFiles after the reply's stage, without the reply; files sent"
            + " alone go at once and the reply stays open")
    void filesGoWithoutTheReply() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Can you send me the price list?");
        host.model.setOpenRoom(room);
        List<Reply> replies = new ArrayList<>();
        ChatView view = replyingView(host, replies);
        List<List<Object>> sentFiles = new ArrayList<>();
        view.setOnSendFiles((to, paths) -> {
            List<Object> call = new ArrayList<>(List.of(to));
            call.addAll(paths);
            sentFiles.add(call);
        });
        Path prices = Files.createFile(folder.resolve("Prices.pdf"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));

        replyButton(view, "Can you send me the price list?").fire();
        view.fileAttaching().drop(List.of(prices));
        relayOut(view);
        press(view, KeyCode.ENTER);
        relayOut(view);
        assertEquals(List.of(List.of(room, prices)), sentFiles, "the files alone did not go at once");
        assertEquals(List.of(), replies, "the files alone went as a reply");
        assertEquals("Reply to Anna", replyTitle(view), "the files alone took the reply");

        view.fileAttaching().drop(List.of(photo));
        type(view, "And a photo.");
        press(view, KeyCode.ENTER);
        relayOut(view);
        assertEquals(1, sentFiles.size(), "the files went before the reply's stage completed");
        assertEquals(new ChatContent.Text("And a photo."), replies.getFirst().reply().content());
        replies.getFirst().stage().complete(null);
        settle(view);

        assertEquals(List.of(List.of(room, prices), List.of(room, photo)), sentFiles);
        assertNull(replyBar(view));
    }

    @Test
    @DisplayName("when the original is deleted while its reply is open, the bar goes and the text stays, also in a"
            + " room the reader comes back to; when the application takes onReply away, every reply goes and the"
            + " texts stay")
    void theReplyGoesWithItsOriginalOrTheHandler() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ChatMessage question = host.write(anna, host.anna, "Can you send me the price list?");
        host.write(anna, host.anna, "And the old one?");
        ChatMessage friday = host.write(ben, host.ben, "Are you coming on Friday?");
        host.write(ben, host.ben, "Or on Saturday?");
        host.model.setOpenRoom(anna);
        ChatView view = replyingView(host, new ArrayList<>());
        replyButton(view, "Can you send me the price list?").fire();
        type(view, "Here it is.");

        question.setDeletedAt(ChatTestHost.today(10, 15));
        relayOut(view);
        assertNull(replyBar(view), "a reply to a deleted message");
        assertEquals("Here it is.", input(view).getText());

        host.model.setOpenRoom(ben);
        relayOut(view);
        replyButton(view, "Are you coming on Friday?").fire();
        host.model.setOpenRoom(anna);
        friday.setDeletedAt(ChatTestHost.today(10, 16));
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(replyBar(view), "a reply to a message deleted while its room was not open");

        replyButton(view, "Or on Saturday?").fire();
        type(view, "Saturday.");
        host.model.setOpenRoom(anna);
        relayOut(view);
        replyButton(view, "And the old one?").fire();
        view.setOnReply(null);
        relayOut(view);
        assertNull(replyBar(view), "a reply without the handler");
        assertEquals("Here it is.", input(view).getText());
        view.setOnReply(reply -> new CompletableFuture<>());
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(replyBar(view), "the reply of another room came back with the handler");
        assertEquals("Saturday.", input(view).getText());
    }

    @Test
    @DisplayName("↩ and Reply only while the message offers replying: not without the handler, the connection, or with"
            + " a notice, nor on a deleted or unreadable message, a group of files or in the personal room; with"
            + " onReply alone the bar holds ↩ only")
    void replyingOnlyWhileOffered() {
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
        assertEquals(List.of(), barTexts(hello), "no handler");
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(hello))), "no handler");

        view.setOnReply(reply -> new CompletableFuture<>());
        relayOut(view);
        assertEquals(List.of("Reply"), barTexts(hello), "the handler came");
        assertEquals(List.of("Reply", "", "Copy text"), entries(rightClick(avatar(hello))));
        for (String text : List.of("Deleted at 10:15", "This device cannot read this message yet.")) {
            Region card = card(view, text);
            pointer(card, MouseEvent.MOUSE_ENTERED);
            assertEquals(List.of(), barTexts(card), text);
            assertEquals(List.of("Copy text"), entries(rightClick(avatar(card))), text);
        }
        assertFalse(entries(rightClick(avatar(ChatViewFileGroupsTest.group(view, "2 files")))).contains("Reply"),
                "a group of files");
        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);
        assertEquals(List.of(), barTexts(hello), "no connection");
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(hello))), "no connection");
        host.model.setConnection(ChatConnection.connected());
        room.setNotice(new ChatNotice("You left this room."));
        relayOut(view);
        assertEquals(List.of(), barTexts(hello), "a notice");
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(hello))), "a notice");

        host.model.setOpenRoom(notes);
        relayOut(view);
        Region milk = card(view, "Buy milk");
        pointer(milk, MouseEvent.MOUSE_ENTERED);
        assertEquals(List.of(), barTexts(milk), "the personal room");
        assertEquals(List.of("Copy text"), entries(rightClick(avatar(milk))), "the personal room");
    }

    @Test
    @DisplayName("the reply bar's texts come from the model's texts and follow them, and the original's first line"
            + " reads like its quote: a secret's label with its emojis and never its value, a file's name, the first"
            + " line of code, an image's alternative text")
    void textsAndFirstLines() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String label = "WLAN :-) \uD83D\uDE80";
        host.secret(room, host.anna, label, "correct horse battery staple");
        host.share(room, ChatTestHost.file("Prices.pdf", 2048, "application/pdf", host.anna));
        host.write(room, host.anna, "```java\nint a;\nint b;\n```");
        host.write(room, host.anna, "Off \uD83D\uDE80 now\n\nBye");
        host.write(room, host.anna, "![The harbour](harbour.png)\n\n![The ships](ships.png)");
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        ChatTexts texts = host.model.getTexts();

        replyButton(view, ChatFormat.plainMarkdown(label)).fire();
        relayOut(view);
        assertEquals(label, replyText(view));
        assertEquals(label, ChatViewQuoteTest.shown(replyLabel(view)));
        assertEquals(List.of("\uD83D\uDE80"), ChatViewQuoteTest.emojis(replyLabel(view)), "the label's emoji");
        assertFalse(replyBar(view).getAccessibleText().contains("correct horse"), "the value in the bar");
        replyButton(view, "Prices.pdf").fire();
        relayOut(view);
        assertEquals("Prices.pdf", replyText(view));
        replyButton(view, "Off \uD83D\uDE80 now\n\nBye").fire();
        relayOut(view);
        assertEquals("Off \uD83D\uDE80 now", replyText(view), "an emoji as its character");
        replyButton(view, "![The harbour](harbour.png)\n\n![The ships](ships.png)").fire();
        relayOut(view);
        assertEquals("The harbour", replyText(view), "the alternative text of an image alone");
        replyButton(view, "```java\nint a;\nint b;\n```").fire();
        relayOut(view);
        assertEquals("int a;", replyText(view));

        texts.setReplyToText("Antwort an {0}");
        texts.setCancelReplyText("Antwort verwerfen");
        texts.setQuoteAccessibleText("Antwort an {0}: {1}");
        texts.setReplyText("Antworten");
        relayOut(view);
        assertEquals("Antwort an Anna", replyTitle(view));
        assertEquals("Antwort verwerfen", cancelButton(view).getTooltip().getText());
        assertEquals("Antwort an Anna: int a;", replyBar(view).getAccessibleText());
        host.anna.setDisplayName("Anna B.");
        assertEquals("Antwort an Anna B.", replyTitle(view));
        Region card = card(view, "Prices.pdf");
        pointer(card, MouseEvent.MOUSE_ENTERED);
        assertEquals(List.of("Antworten"), barTexts(card));
        assertEquals("Antworten", barButtons(card).getFirst().getTooltip().getText());
    }

    @Test
    @DisplayName("the reply bar follows whether its original can be read, and the text it shows for an unreadable one")
    void barFollowsReadability() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage original = host.write(room, host.anna, "Cake at five.");
        host.model.setOpenRoom(room);
        ChatView view = replyingView(host, new ArrayList<>());
        replyButton(view, "Cake at five.").fire();
        relayOut(view);

        original.setReadable(false);
        assertEquals("This device cannot read this message yet.", replyText(view),
                "the bar did not follow its original's readability");
        host.model.getTexts().setUnreadableText("Not readable here");
        assertEquals("Not readable here", replyText(view), "the bar did not follow the text");
        assertEquals("Reply to Anna: Not readable here", replyBar(view).getAccessibleText());
        original.setReadable(true);
        assertEquals("Cake at five.", replyText(view));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A reply the view handed to {@code onReply} and the stage the test answers it with. */
    record Reply(ChatReply reply, CompletableFuture<Object> stage) {
    }

    /** A view whose reply handler records each call and answers it with a stage the test completes or fails. */
    private static ChatView replyingView(ChatTestHost host, List<Reply> replies) {
        ChatView view = host.view();
        view.setOnReply(reply -> {
            Reply call = new Reply(reply, new CompletableFuture<>());
            replies.add(call);
            return call.stage();
        });
        return laidOut(view);
    }

    /** Points at a message's card and gives the ↩ of the bar beside its bubble. */
    static Button replyButton(ChatView view, String text) {
        Region card = card(view, text);
        pointer(card, MouseEvent.MOUSE_ENTERED);
        List<Button> buttons = barButtons(card);
        return !buttons.isEmpty() && "Reply".equals(buttons.getFirst().getAccessibleText()) ? buttons.getFirst()
                : fail("no ↩ beside " + text + ": " + barTexts(card));
    }

    /** The reply bar above the input while it shows, else null. */
    static Region replyBar(ChatView view) {
        return (Region) shownNode(view, ".chat-reply-bar");
    }

    /** The reply bar's title, <i>Reply to Anna</i>. */
    static String replyTitle(ChatView view) {
        Region bar = replyBar(view);
        return bar != null ? shownText(bar, ".chat-reply-bar-title") : fail("no reply bar shown");
    }

    /** The reply bar's first line of the original. */
    static String replyText(ChatView view) {
        Region bar = replyBar(view);
        return bar != null ? shownText(bar, ".chat-reply-bar-text") : fail("no reply bar shown");
    }

    /** The label of the reply bar's first line. */
    private static Label replyLabel(ChatView view) {
        return (Label) shownNode(replyBar(view), ".chat-reply-bar-text");
    }

    /** A menu's entry of the text. */
    private static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseGet(() -> fail("no entry " + text + " in " + entries(menu)));
    }

    /** The reply bar's ✕. */
    static Button cancelButton(ChatView view) {
        Region bar = replyBar(view);
        Node cancel = bar == null ? null : shownNode(bar, ".chat-reply-bar-cancel");
        return cancel != null ? (Button) cancel : fail("no ✕ shown");
    }
}
