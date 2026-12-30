package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.form.SearchInput;
import org.karthu.fx.markdown.MarkdownView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardText;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.command;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.groups;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tileName;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.tiles;

/**
 * The search in the conversation through the chat view's public interface, driven by a small test host in a themed
 * scene that is never shown: Ctrl+F on the window's command registry, the hits in the loaded messages' texts and file
 * names, newest first, with the counter, the hit marked in its card, and searching older messages page by page. The
 * tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSearchTest {

    /** The key under which a view opened by the test keeps the registry of its commands. */
    private static final Object REGISTRY = new Object();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Opening and closing -----------------------------------------------------------------------------------------

    @Test
    @DisplayName("registering adds Search in conversation on Ctrl+F in a context of the view's own node; Ctrl+F opens"
            + " the search with the focus in its field, Escape closes it and gives the focus to the input")
    void ctrlFOpensEscapeCloses() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        CommandRegistry registry = new CommandRegistry(view.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");

        view.registerCommands(registry, group, "chat");

        Command search = command(registry, "chat.search");
        assertEquals("Search in conversation", search.getName());
        assertEquals(Shortcut.of(KeyCode.F, Shortcut.Modifier.CTRL), search.getDefaultShortcut());
        assertSame(group, search.getGroup());
        CommandContext context = search.getContext();
        assertSame(view, context.getNode(), "the key holds while the focus is in the view");
        assertEquals("chat", context.getId());
        assertEquals("Chat", context.getName());
        assertFalse(searchShown(view), "the search shows before Ctrl+F");

        input(view).requestFocus();
        press(view.getScene(), KeyCode.F, Shortcut.Modifier.CTRL);

        assertTrue(searchShown(view), "Ctrl+F did not open the search");
        assertSame(field(view).getFocusTarget(), view.getScene().getFocusOwner(), "the focus not in the field");

        press(view.getScene(), KeyCode.ESCAPE);

        assertFalse(searchShown(view), "Escape did not close the search");
        assertSame(input(view), view.getScene().getFocusOwner(), "the focus not back in the input");
    }

    @Test
    @DisplayName("registering refuses a missing registry, group or prefix, a blank prefix, a group of another registry,"
            + " ids the registry has, a view that is a context's node already, and a second registration")
    void registeringRefuses() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = laidOut(host.view());
        CommandRegistry registry = new CommandRegistry(view.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");
        CommandGroup foreign = new CommandRegistry(new Scene(new Label())).addGroup("chat", "Chat");
        registry.addContext("taken", "Taken", new Label());
        registry.addCommand(group, "used.search", "Search", null, () -> { });
        ChatView claimed = new ChatView(host.model);
        registry.addContext("claimed", "Claimed", claimed);

        assertThrows(NullPointerException.class, () -> view.registerCommands(null, group, "chat"));
        assertThrows(NullPointerException.class, () -> view.registerCommands(registry, null, "chat"));
        assertThrows(NullPointerException.class, () -> view.registerCommands(registry, group, null));
        assertThrows(IllegalArgumentException.class, () -> view.registerCommands(registry, group, " "));
        assertThrows(IllegalArgumentException.class, () -> view.registerCommands(registry, foreign, "chat"));
        assertThrows(IllegalArgumentException.class, () -> view.registerCommands(registry, group, "taken"));
        assertThrows(IllegalArgumentException.class, () -> view.registerCommands(registry, group, "used"));
        assertThrows(IllegalArgumentException.class, () -> claimed.registerCommands(registry, group, "chat"));
        assertEquals(List.of("used.search"), registry.getCommands().stream().map(Command::getId).toList(),
                "a refused registration added a command");

        view.registerCommands(registry, group, "chat");

        assertThrows(IllegalStateException.class, () -> view.registerCommands(registry, group, "again"));
    }

    @Test
    @DisplayName("registering adds the keys the view handles itself as fixed commands, which the keys dialog shows:"
            + " Enter, Shift+Enter, Escape and Delete in a context of the input, Enter, Shift+Enter and Escape in one"
            + " of the search bar, Shift+F10 in the view's; their names follow the texts, and the view still handles"
            + " the keys")
    void ownKeysAsFixedCommands() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        List<String> sent = new ArrayList<>();
        view.setOnSend((to, text) -> {
            sent.add(text);
            return new CompletableFuture<>();
        });
        CommandRegistry registry = new CommandRegistry(view.getScene());

        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");

        assertEquals(List.of("chat.search", "chat.show.chat", "chat.show.files", "chat.ring", "chat.emoji",
                "chat.send", "chat.new.line", "chat.remove.all.attached", "chat.remove.attached", "chat.paste.other",
                "chat.context.menu", "chat.search.older", "chat.search.newer", "chat.search.close"),
                registry.getCommands().stream().map(Command::getId).toList());
        Node inputRow = view.lookup(".chat-input");
        Node bar = view.lookup(".chat-search");
        assertFixed(command(registry, "chat.send"), "Send", Shortcut.of(KeyCode.ENTER), inputRow);
        assertFixed(command(registry, "chat.new.line"), "New line",
                Shortcut.of(KeyCode.ENTER, Shortcut.Modifier.SHIFT), inputRow);
        assertFixed(command(registry, "chat.context.menu"), "Open context menu",
                Shortcut.of(KeyCode.F10, Shortcut.Modifier.SHIFT), view);
        assertFixed(command(registry, "chat.search.older"), "Older match", Shortcut.of(KeyCode.ENTER), bar);
        assertFixed(command(registry, "chat.search.newer"), "Newer match",
                Shortcut.of(KeyCode.ENTER, Shortcut.Modifier.SHIFT), bar);
        assertFixed(command(registry, "chat.search.close"), "Close the search", Shortcut.of(KeyCode.ESCAPE), bar);
        CommandContext inputContext = command(registry, "chat.send").getContext();
        CommandContext barContext = command(registry, "chat.search.close").getContext();
        assertEquals("chat.input", inputContext.getId());
        assertEquals("Message input", inputContext.getName());
        assertEquals("chat.searchbar", barContext.getId());
        assertEquals("Conversation search", barContext.getName());

        ChatTexts texts = host.model.getTexts();
        texts.setNewLineCommandText("Neue Zeile");
        texts.setContextMenuCommandText("Kontextmenü öffnen");
        texts.setOlderMatchText("Älterer Treffer");
        texts.setNewerMatchText("Neuerer Treffer");
        texts.setSendText("Senden");
        texts.setCloseSearchText("Suche schließen");
        texts.setInputContextText("Eingabe");
        texts.setSearchBarContextText("Suche im Gespräch");
        assertEquals(List.of("Senden", "Neue Zeile", "Remove all", "Remove", "Paste the other content",
                "Kontextmenü öffnen", "Älterer Treffer", "Neuerer Treffer", "Suche schließen"),
                registry.getCommands().stream().skip(5)
                .map(Command::getName).toList());
        assertEquals("Eingabe", inputContext.getName());
        assertEquals("Suche im Gespräch", barContext.getName());

        // The texts that name these keys take them from the commands.
        assertEquals("Älterer Treffer (" + command(registry, "chat.search.older").getShortcutDisplayText() + ")",
                ((Button) view.lookup(".chat-search-older-match")).getTooltip().getText());
        assertEquals(command(registry, "chat.send").getShortcutDisplayText() + " sends, "
                + command(registry, "chat.new.line").getShortcutDisplayText() + " makes a new line",
                ((Label) view.lookup(".chat-input-hint")).getText());

        input(view).requestFocus();
        ((TextArea) input(view)).setText("Hi");
        press(view.getScene(), KeyCode.ENTER);
        assertEquals(List.of("Hi"), sent, "Enter did not send");
    }

    @Test
    @DisplayName("the command is disabled while no room is open; Ctrl+F in the open search selects its text; another"
            + " room closes the search")
    void commandAndRooms() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        ChatRoom other = host.direct(host.ben);
        host.write(other, host.ben, "Hello too");
        ChatView view = opened(host);
        Command search = searchCommand(view);

        assertTrue(search.isDisabled(), "enabled without an open room");

        host.model.setOpenRoom(room);
        settle(view);

        assertFalse(search.isDisabled());
        search(view, "hello");
        field(view).getTextField().deselect();
        field(view).getTextField().positionCaret(2);

        press(view.getScene(), KeyCode.F, Shortcut.Modifier.CTRL);

        assertEquals("hello", field(view).getTextField().getSelectedText(), "the text not selected again");
        assertEquals("1 of 1", counter(view));

        host.model.setOpenRoom(other);
        settle(view);

        assertFalse(searchShown(view), "the search stayed open for another room");
        assertNoMarks(view);
        search(view, "hello");
        assertEquals("1 of 1", counter(view));
        assertMarked(view, "Hello too", 0);
    }

    // --- Hits, order and counter -------------------------------------------------------------------------------------

    @Test
    @DisplayName("the search finds a typed smiley and an emoji's name as the emoji the card shows, and as typed once the"
            + " view leaves them so; the count follows the switches while the search is open")
    void typedEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Go :rocket: now :-)");
        host.write(room, host.me, "\uD83D\uDE80 and `:rocket:`");
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        search(view, "\uD83D\uDE80");
        assertEquals("1 of 2", counter(view));
        assertMarked(view, "\uD83D\uDE80 and `:rocket:`", 0);

        view.setConvertEmojiNames(false);
        settle(view);
        assertEquals("1 of 1", counter(view));
        assertMarked(view, "\uD83D\uDE80 and `:rocket:`", 0);
        search(view, ":rocket:");
        assertEquals("1 of 2", counter(view));

        view.setConvertEmojiNames(true);
        settle(view);
        assertEquals("1 of 1", counter(view));
        search(view, ":-)");
        assertEquals("No matches", counter(view));

        view.setConvertSmileys(false);
        settle(view);
        assertEquals("1 of 1", counter(view));
        search(view, "now :-)");
        assertMarked(view, "Go :rocket: now :-)", 0);
    }

    @Test
    @DisplayName("a search finds the loaded messages' texts with the Markdown marks left out and the file names,"
            + " newest first with the counter 1 of 5; Enter goes to the next older hit, Shift+Enter to the next newer,"
            + " both wrapping, and the hit is marked in its card")
    void hitsNewestFirst() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "The **report is** due on Friday");
        host.write(room, host.me, "Which report?");
        host.share(room, ChatTestHost.file("Report-2026.pdf", 120_000, "application/pdf", host.anna));
        host.write(room, host.anna, "The `report` and the [report](https://example.org/report)");
        host.write(room, host.me, "Nothing to find here");
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        search(view, "report");

        assertEquals("1 of 5", counter(view));
        assertMarked(view, "The `report` and the [report](https://example.org/report)", 1);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("2 of 5", counter(view));
        assertMarked(view, "The `report` and the [report](https://example.org/report)", 0);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("3 of 5", counter(view));
        assertFileNameMarked(view, "Report-2026.pdf");

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("4 of 5", counter(view));
        assertMarked(view, "Which report?", 0);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("5 of 5", counter(view));
        assertMarked(view, "The **report is** due on Friday", 0);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("1 of 5", counter(view), "Enter at the oldest hit of a room without older messages wraps");

        press(view.getScene(), KeyCode.ENTER, Shortcut.Modifier.SHIFT);
        assertEquals("5 of 5", counter(view), "Shift+Enter at the newest hit wraps");

        search(view, "report is due");
        assertEquals("1 of 1", counter(view), "the bold marks not left out");
        assertMarked(view, "The **report is** due on Friday", 0);

        search(view, "**");
        assertEquals("No matches", counter(view));
        assertNoMarks(view);
        assertTrue(counterNode(view).getPseudoClassStates().stream()
                .anyMatch(state -> state.getPseudoClassName().equals("no-match")), "the counter not :no-match");

        search(view, "example.org");
        assertEquals("No matches", counter(view), "a link's address found");
    }

    @Test
    @DisplayName("a message shows its emojis as drawings, and a search counts the matches its card holds, before,"
            + " across and after an emoji")
    void besideEmojis() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String text = "done \uD83D\uDE80 now, all done \uD83D\uDE80\n\n- done \uD83D\uDE80 now, \u2764\uFE0F or \u2764";
        host.write(room, host.anna, text);
        host.model.setOpenRoom(room);
        ChatView view = opened(host);
        MarkdownView markdown = ChatTestHost.markdown(card(view, text));
        assertEquals(5, markdown.lookupAll(".markdown-emoji").size(), "drawings in the card");

        for (String searched : List.of("done", "now", "done \uD83D\uDE80", "done \uD83D\uDE80 now", "\uD83D\uDE80 now",
                "\uD83D\uDE80", "\u2764")) {
            search(view, searched);
            int marked = markdown.getSearchMatchCount();
            assertTrue(marked > 1, () -> searched + " not found in the card");
            assertEquals("1 of " + marked, counter(view), searched);
            assertMarked(view, text, marked - 1);
        }
    }

    @Test
    @DisplayName("a search counts and marks a thumb of any skin tone as the plain one, alone and between words, whatever"
            + " tone it has itself; a tone alone finds nothing")
    void skinTones() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String text = "done \uD83D\uDC4D\uD83C\uDFFD now\n\ndone \uD83D\uDC4D now, \uD83D\uDC4B\uD83C\uDFFB now";
        host.write(room, host.anna, text);
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        for (String thumb : List.of("\uD83D\uDC4D", "\uD83D\uDC4D\uD83C\uDFFD", "\uD83D\uDC4D\uD83C\uDFFF")) {
            for (String searched : List.of(thumb, "done " + thumb, thumb + " now", "done " + thumb + " now")) {
                search(view, searched);
                assertEquals("1 of 2", counter(view), searched);
                assertMarked(view, text, 1);
            }
        }
        search(view, "\uD83D\uDC4B now");
        assertEquals("1 of 1", counter(view));
        assertMarked(view, text, 0);
        search(view, "\uD83C\uDFFD");
        relayOut(view);
        assertNull(ChatTestHost.shownNode(view, ".chat-search-count"), "a count for a tone alone");
        assertNoMarks(view);
    }

    @Test
    @DisplayName("a search finds a secret by its label, marked in its card, and never by its value")
    void secretsByTheirLabel() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "The router is in the hall");
        host.secret(room, host.anna, "Router admin", "router-pass-4711\nsecond line");
        host.secret(room, host.me, "", "router-token-0815");
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        search(view, "router");

        assertEquals("1 of 2", counter(view));
        assertMarked(view, "Router admin", 0);
        press(view.getScene(), KeyCode.ENTER);
        assertEquals("2 of 2", counter(view));
        assertMarked(view, "The router is in the hall", 0);

        for (String value : List.of("pass", "4711", "second line", "token", "0815")) {
            search(view, value);
            assertEquals("No matches", counter(view), value);
        }
    }

    @Test
    @DisplayName("the hits follow the room: a new message adds its hit, keeping the current one, a deleted message and"
            + " one the device cannot read have none")
    void hitsFollowTheRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage first = host.write(room, host.anna, "A needle first");
        ChatMessage second = host.write(room, host.me, "A needle second");
        ChatMessage locked = host.write(room, host.anna, "A needle locked");
        locked.setReadable(false);
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        search(view, "needle");

        assertEquals("1 of 2", counter(view), "an unreadable message found");
        press(view.getScene(), KeyCode.ENTER);
        assertMarked(view, "A needle first", 0);

        host.write(room, host.anna, "A needle third");
        settle(view);

        assertEquals("3 of 3", counter(view), "the current hit not kept");
        assertMarked(view, "A needle first", 0);

        second.setDeletedAt(ChatTestHost.today(10, 0));
        settle(view);

        assertEquals("2 of 2", counter(view));

        first.setDeletedAt(ChatTestHost.today(10, 1));
        settle(view);

        assertEquals("1 of 1", counter(view), "the current hit's deletion");
        assertMarked(view, "A needle third", 0);

        locked.setReadable(true);
        settle(view);

        assertEquals("1 of 2", counter(view), "a message that became readable not found");
    }

    @Test
    @DisplayName("the search's texts come from the model's texts and follow their changes")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = opened(host.viewLoadingOlder());
        ChatTexts texts = host.model.getTexts();
        Command search = searchCommand(view);

        texts.setSearchCommandText("Im Gespräch suchen");
        texts.setCommandContextText("Gespräch");
        texts.setSearchPromptText("In diesem Gespräch suchen");
        texts.setNoMatchesText("Keine Treffer");
        texts.setSearchCountText("{0} von {1}");
        texts.setSearchOlderText("Ältere Nachrichten durchsuchen");
        texts.setStopSearchText("Anhalten");
        texts.setSearchingOlderText("Ältere Nachrichten werden durchsucht ...");
        texts.setCloseSearchText("Suche schließen");
        texts.setOlderMatchText("Älterer Treffer");
        texts.setNewerMatchText("Neuerer Treffer");
        texts.setClearSearchText("Leeren");

        assertEquals("Im Gespräch suchen", search.getName());
        assertEquals("Gespräch", search.getContext().getName());
        search(view, "nothing");
        assertEquals("In diesem Gespräch suchen", field(view).getPromptText());
        assertEquals("Leeren", field(view).getClearText());
        assertEquals("Keine Treffer", counter(view));
        assertEquals("Ältere Nachrichten durchsuchen", searchOlderButton(view).getText());
        assertEquals("Suche schließen", button(view, ".chat-search-close").getAccessibleText());
        assertEquals("Älterer Treffer (\u21B5)", button(view, ".chat-search-older-match").getAccessibleText());
        assertEquals("Neuerer Treffer (Shift+\u21B5)", button(view, ".chat-search-newer-match").getTooltip().getText());

        searchOlderButton(view).fire();
        settle(view);

        assertEquals("Ältere Nachrichten werden durchsucht ...", status(view));
        assertEquals("Anhalten", button(view, ".chat-search-stop").getText());

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), List.of("Hello again")));
        room.setHasOlder(false);
        texts.setSearchedToStartText("Bis zum Anfang durchsucht");
        host.olderLoads.getFirst().complete(null);
        settle(view);

        assertEquals("Bis zum Anfang durchsucht", status(view));
        search(view, "hello");
        texts.setSearchCountText("Treffer {0} von {1}");
        assertEquals("Treffer 1 von 2", counter(view));
    }

    // --- Jumping -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("jumping to a hit far up scrolls its card into view and holds it there, a hit in view moves nothing,"
            + " and the mark in a card higher than the list comes into view")
    void jumpingScrollsIntoView() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String tall = ("A long paragraph of many words that wrap again and again. ").repeat(80) + "The needle at its end.";
        for (int i = 0; i < 80; i++) {
            String text = switch (i) {
                case 3 -> tall;
                case 40 -> "Message 40 with a needle";
                case 42 -> "Message 42 with a needle";
                default -> "Message " + i;
            };
            host.write(room, i % 2 == 0 ? host.anna : host.me, text);
        }
        host.model.setOpenRoom(room);
        ChatView view = opened(host);

        search(view, "needle");

        assertEquals("1 of 3", counter(view));
        assertMarked(view, "Message 42 with a needle", 0);
        double top = sceneBounds(card(view, "Message 42 with a needle")).getMinY();
        settle(view);
        assertEquals(top, sceneBounds(card(view, "Message 42 with a needle")).getMinY(), 0.5, "not held in place");

        press(view.getScene(), KeyCode.ENTER);

        assertEquals("2 of 3", counter(view));
        assertMarked(view, "Message 40 with a needle", 0);
        assertEquals(top, sceneBounds(card(view, "Message 42 with a needle")).getMinY(), 0.5,
                "a hit in view scrolled the list");

        press(view.getScene(), KeyCode.ENTER);

        assertEquals("3 of 3", counter(view));
        Region card = card(view, tall);
        MarkdownView markdown = ChatTestHost.markdown(card);
        assertEquals(0, markdown.getSearchMatchIndex());
        Node mark = markdown.lookup(".markdown-search-current");
        assertNotNull(mark, "no current mark in the tall card");
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        Bounds markBounds = sceneBounds(mark);
        assertTrue(markBounds.getMinY() >= list.getMinY() && markBounds.getMaxY() <= list.getMaxY(),
                () -> "the mark not in view: " + markBounds + " in " + list);
    }

    // --- Groups of files ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a hit in the file name of a member of a group far up brings the group's card into view, unfolds its"
            + " folded summary and marks the file's tile, and no other")
    void hitInAFoldedGroupFarUp() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatView view = opened(roomWithPhotos(host, room));

        search(view, "budget");

        assertEquals("1 of 1", counter(view));
        assertTileMarked(view, "Budget-plan.xlsx");
        assertEquals(10, tiles(group(view, "10 files")).size(), "the summary not unfolded");
    }

    @Test
    @DisplayName("the hits in a group's file names stay per message, in the room's order; the mark moves from tile to"
            + " tile and to the next card, and leaving the group's hits or closing the search leaves it unfolded")
    void hitsInAGroupMoveTheMark() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.share(room, ChatTestHost.file("Plan.pdf", 1_000, "application/pdf", host.ben));
        roomWithPhotos(host, room);
        host.write(room, host.ben, "Plans for the weekend?", ChatTestHost.today(10, 0));
        ChatView view = opened(host);

        search(view, "plan");

        assertEquals("1 of 5", counter(view));
        assertMarked(view, "Plans for the weekend?", 0);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("2 of 5", counter(view));
        assertMarked(view, "The plan for Friday", 0);

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("3 of 5", counter(view));
        assertTileMarked(view, "Floor plan.pdf");

        press(view.getScene(), KeyCode.ENTER);
        assertEquals("4 of 5", counter(view));
        assertTileMarked(view, "Budget-plan.xlsx");

        press(view.getScene(), KeyCode.ENTER, Shortcut.Modifier.SHIFT);
        press(view.getScene(), KeyCode.ENTER, Shortcut.Modifier.SHIFT);
        assertEquals("2 of 5", counter(view));
        assertMarked(view, "The plan for Friday", 0);
        assertEquals(10, tiles(group(view, "10 files")).size(), "folded again when the search moved on");

        press(view.getScene(), KeyCode.ENTER);
        press(view.getScene(), KeyCode.ENTER);
        press(view.getScene(), KeyCode.ENTER);
        assertEquals("5 of 5", counter(view));
        assertFileNameMarked(view, "Plan.pdf");

        press(view.getScene(), KeyCode.ENTER, Shortcut.Modifier.SHIFT);
        assertEquals("4 of 5", counter(view));
        assertTileMarked(view, "Budget-plan.xlsx");

        press(view.getScene(), KeyCode.ESCAPE);
        settle(view);

        assertNoMarks(view);
        assertEquals(10, tiles(group(view, "10 files")).size(), "folded again when the search closed");
    }

    // --- Searching older messages ------------------------------------------------------------------------------------

    @Test
    @DisplayName("at the oldest loaded hit Search older messages asks the host for older messages page by page until a"
            + " new hit appears, which becomes the current one, and shows Searching older messages ... meanwhile")
    void searchOlderUntilAHit() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, i == 25 ? "Message 25 with a needle" : "Message " + i);
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = opened(host.viewLoadingOlder());

        search(view, "needle");

        assertEquals("1 of 1", counter(view));
        assertEquals(List.of(), host.olderAsked, "asked before the reader searched older messages");
        assertFalse(shownButton(view, ".chat-search-stop"));
        assertNull(status(view));

        searchOlderButton(view).fire();
        settle(view);

        assertEquals(List.of(room), host.olderAsked);
        assertEquals("Searching older messages ...", status(view));
        assertTrue(shownButton(view, ".chat-search-stop"), "no Stop while it searches");
        assertFalse(shownButton(view, ".chat-search-older"), "Search older messages while it searches");

        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me), texts("Older", 30)));
        host.olderLoads.get(0).complete(null);
        settle(view);

        assertEquals(List.of(room, room), host.olderAsked, "not asked for the next page");
        assertEquals("1 of 1", counter(view));

        List<String> page = texts("Oldest", 30);
        page.set(29, "Oldest with a needle");
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna, host.me), page));
        host.olderLoads.get(1).complete(null);
        settle(view);

        assertEquals(2, host.olderAsked.size(), "asked on after a new hit");
        assertEquals("2 of 2", counter(view));
        assertMarked(view, "Oldest with a needle", 0);
        assertNull(status(view));
        assertFalse(shownButton(view, ".chat-search-stop"));
        assertTrue(shownButton(view, ".chat-search-older"), "no Search older messages at the oldest hit");

        press(view.getScene(), KeyCode.ENTER, Shortcut.Modifier.SHIFT);

        assertEquals("1 of 2", counter(view));
        assertFalse(shownButton(view, ".chat-search-older"), "Search older messages at a newer hit");
    }

    @Test
    @DisplayName("a search that finds nothing offers to search older messages, Enter does it too; Stop ends it, a"
            + " failed page says so, and at the start of the conversation it says it searched to the start")
    void searchOlderStopFailStart() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 30; i++) {
            host.write(room, i % 2 == 0 ? host.anna : host.me, "Message " + i);
        }
        room.setHasOlder(true);
        host.model.setOpenRoom(room);
        ChatView view = opened(host.viewLoadingOlder());

        search(view, "needle");

        assertEquals("No matches", counter(view));
        assertTrue(shownButton(view, ".chat-search-older"), "nothing found offers no search in older messages");

        press(view.getScene(), KeyCode.ENTER);
        settle(view);

        assertEquals(1, host.olderAsked.size(), "Enter without a hit did not search older messages");
        assertEquals("Searching older messages ...", status(view));
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Older", 30)));
        host.olderLoads.get(0).complete(null);
        settle(view);
        assertEquals(2, host.olderAsked.size());

        button(view, ".chat-search-stop").fire();
        settle(view);

        assertNull(status(view), "a line after Stop");
        assertFalse(shownButton(view, ".chat-search-stop"));
        assertTrue(shownButton(view, ".chat-search-older"));
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("Elder", 30)));
        host.olderLoads.get(1).complete(null);
        settle(view);
        assertEquals(2, host.olderAsked.size(), "asked on after Stop");

        searchOlderButton(view).fire();
        settle(view);
        assertEquals(3, host.olderAsked.size());
        host.olderLoads.get(2).completeExceptionally(new IllegalStateException("offline"));
        settle(view);

        assertEquals("Could not load older messages", status(view));
        assertTrue(shownButton(view, ".chat-search-older"), "no way to try again");
        assertEquals(3, host.olderAsked.size());

        searchOlderButton(view).fire();
        settle(view);
        assertEquals(4, host.olderAsked.size());
        room.getMessages().addAll(0, ChatTestHost.olderPage(room, List.of(host.anna), texts("First", 30)));
        room.setHasOlder(false);
        host.olderLoads.get(3).complete(null);
        settle(view);

        assertEquals(4, host.olderAsked.size());
        assertEquals("Searched to the start of the conversation", status(view));
        assertEquals("No matches", counter(view));
        assertFalse(shownButton(view, ".chat-search-older"), "Search older messages at the start");
        assertFalse(shownButton(view, ".chat-search-stop"));

        search(view, "First 3");
        assertNull(status(view), "the line stayed for a new search");
        assertEquals("1 of 1", counter(view));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The view, laid out in its scene, with its commands in a registry, and the room settled. */
    private static ChatView opened(ChatView view) {
        laidOut(view);
        CommandRegistry registry = new CommandRegistry(view.getScene());
        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");
        view.getProperties().put(REGISTRY, registry);
        settle(view);
        return view;
    }

    /** Asserts that a command is a fixed one on its key in a context of the node, under its name. */
    private static void assertFixed(Command command, String name, Shortcut key, Node node) {
        assertTrue(command.isFixed(), () -> command.getId() + " is not fixed");
        assertEquals(name, command.getName());
        assertEquals(key, command.getShortcut(), command.getId());
        assertSame(node, command.getContext().getNode(), command.getId());
    }

    /** The command <i>Search in conversation</i> of a view {@linkplain #opened(ChatView) opened} by the test. */
    private static Command searchCommand(ChatView view) {
        return command((CommandRegistry) view.getProperties().get(REGISTRY), "chat.search");
    }

    /** Texts with a start and their numbers, as many as the count. */
    private static List<String> texts(String start, int count) {
        List<String> texts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            texts.add(start + " " + i);
        }
        return texts;
    }

    /** The button of a style class in the search's bar. */
    private static Button button(ChatView view, String selector) {
        Node button = view.lookup(".chat-search").lookup(selector);
        assertNotNull(button, "no button " + selector);
        return (Button) button;
    }

    /** Whether the search's bar shows the button of a style class. */
    private static boolean shownButton(ChatView view, String selector) {
        relayOut(view);
        Button button = button(view, selector);
        return shown(button, view) && button.isManaged();
    }

    /** The button <i>Search older messages</i>, which the bar shows. */
    private static Button searchOlderButton(ChatView view) {
        assertTrue(shownButton(view, ".chat-search-older"), "no Search older messages");
        return button(view, ".chat-search-older");
    }

    /** The line of the search's bar, null while it shows none. */
    private static String status(ChatView view) {
        relayOut(view);
        Node status = ChatTestHost.shownNode((Parent) view.lookup(".chat-search"), ".chat-search-status");
        return status == null || !status.isManaged() ? null : ((Label) status).getText();
    }

    /**
     * Fills the room with 29 messages of Ben's, Anna's drop of ten files, among them <i>Floor plan.pdf</i> and before
     * it <i>Budget-plan.xlsx</i>, then Ben's <i>The plan for Friday</i> and 28 messages more, and opens it.
     */
    private static ChatTestHost roomWithPhotos(ChatTestHost host, ChatRoom room) {
        for (int minute = 1; minute < 30; minute++) {
            host.write(room, host.ben, "Message " + minute, ChatTestHost.today(9, minute));
        }
        ChatFileGroup photos = new ChatFileGroup("anna-1", 10);
        for (int number = 1; number <= 10; number++) {
            String name = switch (number) {
                case 3 -> "Budget-plan.xlsx";
                case 8 -> "Floor plan.pdf";
                default -> "Photo " + number + ".jpg";
            };
            host.share(room, host.anna, name, ChatTestHost.today(9, 30), photos);
        }
        host.write(room, host.ben, "The plan for Friday", ChatTestHost.today(9, 31));
        for (int minute = 32; minute < 60; minute++) {
            host.write(room, host.ben, "Message " + minute, ChatTestHost.today(9, minute));
        }
        host.model.setOpenRoom(room);
        return host;
    }

    /** A view of the host's model, laid out in its scene, with its commands in a registry, and the room settled. */
    private static ChatView opened(ChatTestHost host) {
        return opened(host.view());
    }

    /**
     * Opens the search with Ctrl+F, unless it is open, and types the text into its field, after the pulse that shows
     * the opened bar, as for a reader.
     */
    private static void search(ChatView view, String text) {
        if (!searchShown(view)) {
            input(view).requestFocus();
            press(view.getScene(), KeyCode.F, Shortcut.Modifier.CTRL);
            settle(view);
        }
        field(view).setText(text);
        settle(view);
    }

    /** The shown counter of the search. */
    private static Label counterNode(ChatView view) {
        relayOut(view);
        Node counter = ChatTestHost.shownNode(view, ".chat-search-count");
        assertNotNull(counter, "no counter shown");
        return (Label) counter;
    }

    /** The text of the search's counter. */
    private static String counter(ChatView view) {
        return counterNode(view).getText();
    }

    /**
     * Asserts that the card of the message with the text is in sight and marks the match of the given number, from 0
     * in the text's order, with its Markdown view's search, and that no other card marks anything.
     */
    private static void assertMarked(ChatView view, String text, int match) {
        Region card = card(view, text);
        assertInSight(view, card);
        MarkdownView markdown = ChatTestHost.markdown(card);
        assertNotNull(markdown, "the card shows no text");
        assertEquals(field(view).getText(), markdown.getSearchText(), "the card's view does not search");
        assertEquals(match, markdown.getSearchMatchIndex(), "another match marked");
        for (Region other : cards(view)) {
            MarkdownView otherText = ChatTestHost.markdown(other);
            if (other != card && otherText != null) {
                assertNull(otherText.getSearchText(), () -> "another card marks: " + cardText(other));
            }
            assertFalse(fileNameMarked(other), () -> "a file name marked: " + cardText(other));
        }
        assertEquals(List.of(), markedTiles(view), "a tile marked");
    }

    /**
     * Asserts that the file card of the given name is in sight and marks its name, and no card marks its text and no
     * tile is marked.
     */
    private static void assertFileNameMarked(ChatView view, String name) {
        Region card = card(view, name);
        assertInSight(view, card);
        assertTrue(fileNameMarked(card), "the file's name not marked");
        for (Region other : cards(view)) {
            MarkdownView otherText = ChatTestHost.markdown(other);
            if (otherText != null) {
                assertNull(otherText.getSearchText(), () -> "a card marks: " + cardText(other));
            }
        }
        assertEquals(List.of(), markedTiles(view), "a tile marked");
    }

    /**
     * Asserts that the tile of the file of the given name, in a group's card in sight, is the one tile marked, and no
     * card marks its text or a file's name.
     */
    private static void assertTileMarked(ChatView view, String name) {
        assertEquals(List.of(name), markedTiles(view), "the tiles marked");
        for (Region card : groups(view)) {
            for (Region tile : tiles(card)) {
                if (name.equals(tileName(tile).getTooltip().getText())) {
                    assertInSight(view, card);
                    assertInSight(view, tile);
                }
            }
        }
        for (Region card : cards(view)) {
            MarkdownView text = ChatTestHost.markdown(card);
            if (text != null) {
                assertNull(text.getSearchText(), () -> "a card marks: " + cardText(card));
            }
            assertFalse(fileNameMarked(card), () -> "a file name marked: " + cardText(card));
        }
    }

    /** Asserts that no card marks anything and no tile is marked. */
    private static void assertNoMarks(ChatView view) {
        for (Region card : cards(view)) {
            MarkdownView text = ChatTestHost.markdown(card);
            if (text != null) {
                assertNull(text.getSearchText(), () -> "a card marks: " + cardText(card));
            }
            assertFalse(fileNameMarked(card), () -> "a file name marked: " + cardText(card));
        }
        assertEquals(List.of(), markedTiles(view), "a tile marked");
    }

    /** The full names of the files whose tiles the shown groups' cards mark as the current hit. */
    private static List<String> markedTiles(ChatView view) {
        List<String> names = new ArrayList<>();
        for (Region card : groups(view)) {
            for (Region tile : tiles(card)) {
                if (tile.getPseudoClassStates().stream()
                        .anyMatch(state -> state.getPseudoClassName().equals("search-current"))) {
                    names.add(tileName(tile).getTooltip().getText());
                }
            }
        }
        return names;
    }

    /** Whether a card's file name carries the mark of the current hit. */
    private static boolean fileNameMarked(Region card) {
        Node name = ChatTestHost.shownNode(card, ".chat-file-name");
        return name != null && name.getPseudoClassStates().stream()
                .anyMatch(state -> state.getPseudoClassName().equals("search-current"));
    }

    /** Asserts that the card lies whole in the view's list. */
    private static void assertInSight(ChatView view, Region card) {
        Bounds list = sceneBounds(view.lookup(".chat-messages"));
        Bounds bounds = sceneBounds(card);
        assertTrue(bounds.getMinY() >= list.getMinY() - 0.5 && bounds.getMaxY() <= list.getMaxY() + 0.5,
                () -> "the card " + cardText(card) + " not in sight: " + bounds + " in " + list);
    }

    /** Whether the view shows its search bar. */
    private static boolean searchShown(ChatView view) {
        relayOut(view);
        Node bar = view.lookup(".chat-search");
        return bar != null && shown(bar, view) && bar.isManaged();
    }

    /** The search field of the view's search bar. */
    private static SearchInput field(ChatView view) {
        Node field = view.lookup(".chat-search-field");
        assertNotNull(field, "no search field");
        return (SearchInput) field;
    }

    /** The text area of the view's input. */
    private static Node input(ChatView view) {
        return view.lookup(".chat-input-text");
    }

    /** Presses a key where the platform sends it: on the node with the focus, and runs what it handed on. */
    private static void press(Scene scene, KeyCode code, Shortcut.Modifier... modifiers) {
        Node focusOwner = scene.getFocusOwner();
        assertNotNull(focusOwner, "nothing has the focus");
        Set<Shortcut.Modifier> down = Set.of(modifiers);
        boolean ctrl = down.contains(Shortcut.Modifier.CTRL);
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        focusOwner.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, down.contains(Shortcut.Modifier.SHIFT),
                ctrl && !mac, down.contains(Shortcut.Modifier.ALT), ctrl && mac));
        fxEvents();
    }
}
