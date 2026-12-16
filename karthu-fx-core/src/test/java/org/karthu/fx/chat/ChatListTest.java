package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.form.SearchInput;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.click;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;

/**
 * The chat list through its public interface, driven by a small test host in a themed scene that is never shown: the
 * host fills the model, the list shows its rooms as rows, and the test reads the rows through the style classes the
 * list's JavaDoc documents and fires mouse and key events at them.
 */
class ChatListTest {

    /** The width and height of the scene a list lies in, those of a side bar's panel. */
    private static final double WIDTH = 300;
    private static final double HEIGHT = 600;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Commands ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("registering adds Shift+F10, which opens a row's context menu, as a fixed command in a context of the"
            + " list, both named by the model's texts, and refuses what a view's registration refuses")
    void contextMenuKeyAsFixedCommand() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));
        CommandRegistry registry = new CommandRegistry(list.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");
        CommandGroup foreign = new CommandRegistry(new Scene(new Label())).addGroup("chat", "Chat");
        registry.addContext("taken", "Taken", new Label());
        registry.addCommand(group, "used.context.menu", "Menu", null, () -> { });
        ChatList claimed = new ChatList(host.model);
        registry.addContext("claimed", "Claimed", claimed);

        assertThrows(NullPointerException.class, () -> list.registerCommands(null, group, "chats"));
        assertThrows(NullPointerException.class, () -> list.registerCommands(registry, null, "chats"));
        assertThrows(NullPointerException.class, () -> list.registerCommands(registry, group, null));
        assertThrows(IllegalArgumentException.class, () -> list.registerCommands(registry, group, " "));
        assertThrows(IllegalArgumentException.class, () -> list.registerCommands(registry, foreign, "chats"));
        assertThrows(IllegalArgumentException.class, () -> list.registerCommands(registry, group, "taken"));
        assertThrows(IllegalArgumentException.class, () -> list.registerCommands(registry, group, "used"));
        assertThrows(IllegalArgumentException.class, () -> claimed.registerCommands(registry, group, "chats"));
        assertEquals(List.of("used.context.menu"), registry.getCommands().stream().map(Command::getId).toList(),
                "a refused registration added a command");

        list.registerCommands(registry, group, "chats");

        Command menu = registry.getCommands().get(1);
        assertEquals("chats.context.menu", menu.getId());
        assertTrue(menu.isFixed(), "the command is not fixed");
        assertEquals("Open context menu", menu.getName());
        assertEquals(Shortcut.of(KeyCode.F10, Shortcut.Modifier.SHIFT), menu.getShortcut());
        assertEquals("chats", menu.getContext().getId());
        assertEquals("Conversation list", menu.getContext().getName());
        assertSame(list, menu.getContext().getNode());

        host.model.getTexts().setContextMenuCommandText("Kontextmenü öffnen");
        host.model.getTexts().setListContextText("Gesprächsliste");

        assertEquals("Kontextmenü öffnen", menu.getName());
        assertEquals("Gesprächsliste", menu.getContext().getName());
        assertThrows(IllegalStateException.class, () -> list.registerCommands(registry, group, "again"));
    }

    // --- Rows --------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the list shows the model's rooms as rows in the model's order, each with its title")
    void rowsShowTheRooms() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        host.group("Family", host.anna, host.ben);
        host.personal();

        ChatList list = laidOut(new ChatList(host.model));

        assertEquals(List.of("Anna", "Family", "Notes"), rows(list));
    }

    @Test
    @DisplayName("a direct room shows the other person's initials, a group the group symbol, the personal room the"
            + " reader's initials")
    void avatarsByKind() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        host.anna.setDisplayName("Anna Keller");
        host.group("Family", host.anna, host.ben);
        host.personal();

        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("AK", initials(row(list, "Anna")));
        assertFalse(groupSymbolShown(row(list, "Anna")));
        assertEquals("", initials(row(list, "Family")));
        assertTrue(groupSymbolShown(row(list, "Family")));
        assertEquals("L", initials(row(list, "Notes")));
        assertFalse(groupSymbolShown(row(list, "Notes")));
    }

    @Test
    @DisplayName("a direct room shows the other person's presence as a dot that follows it; a group and the personal"
            + " room show none")
    void presenceDotOnDirectRooms() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        host.group("Family", host.anna, host.ben);
        host.personal();
        host.anna.setOnline(true);
        host.ben.setOnline(true);
        host.me.setOnline(true);
        ChatList list = laidOut(new ChatList(host.model));

        assertTrue(online(presence(row(list, "Anna"))));
        assertNull(presence(row(list, "Family")));
        assertNull(presence(row(list, "Notes")));

        host.anna.setOnline(false);
        assertFalse(online(presence(row(list, "Anna"))));
    }

    @Test
    @DisplayName("a row shows its room's unread count as a badge while there is one, and follows the count")
    void unreadBadge() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna).setUnreadCount(3);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("3", unread(row(list, "Anna")));
        assertNull(unread(row(list, "Family")));

        family.setUnreadCount(12);
        assertEquals("12", unread(row(list, "Family")));

        family.setUnreadCount(0);
        assertNull(unread(row(list, "Family")));
    }

    @Test
    @DisplayName("the rows follow the rooms the host adds, removes and reorders, and their titles")
    void rowsFollowTheRooms() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));

        ChatRoom ben = host.direct(host.ben);
        assertEquals(List.of("Anna", "Family", "Ben"), rows(list));

        host.model.getRooms().remove(anna);
        assertEquals(List.of("Family", "Ben"), rows(list));

        host.model.getRooms().setAll(ben, family);
        assertEquals(List.of("Ben", "Family"), rows(list));

        family.setTitle("Family Berg");
        assertEquals(List.of("Ben", "Family Berg"), rows(list));
    }

    @Test
    @DisplayName("a direct row follows the other person's name and the room's members; the personal row the reader")
    void rowsFollowThePeople() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom direct = host.direct(host.anna);
        host.personal();
        ChatList list = laidOut(new ChatList(host.model));

        host.anna.setDisplayName("Anna Keller");
        assertEquals("AK", initials(row(list, "Anna")));

        direct.getMembers().setAll(host.me, host.carl);
        host.carl.setOnline(true);
        assertEquals("C", initials(row(list, "Anna")));
        assertTrue(online(presence(row(list, "Anna"))));

        host.model.setMe(host.dora);
        assertEquals("D", initials(row(list, "Notes")));
    }

    @Test
    @DisplayName("a screen reader names a row by its title, a direct room's presence and the unread count")
    void accessibleText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        anna.setUnreadCount(3);
        host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("Anna, Offline, 3 unread", row(list, "Anna").getAccessibleText());
        assertEquals("Family", row(list, "Family").getAccessibleText());

        host.anna.setOnline(true);
        anna.setUnreadCount(0);
        assertEquals("Anna, Online", row(list, "Anna").getAccessibleText());

        anna.setUnreadCount(1);
        host.model.getTexts().setUnreadText("{0} ungelesen");
        assertEquals("Anna, Online, 1 ungelesen", row(list, "Anna").getAccessibleText());

        host.model.getTexts().setAccessibleSeparatorText(" - ");
        assertEquals("Anna - Online - 1 ungelesen", row(list, "Anna").getAccessibleText());
    }

    @Test
    @DisplayName("the initials and the unread count stay white on a normal and on the selected row, in Dark")
    void whiteTextDark() {
        assertWhiteText(Appearance.DARK);
    }

    @Test
    @DisplayName("the initials and the unread count stay white on a normal and on the selected row, in Light")
    void whiteTextLight() {
        assertWhiteText(Appearance.LIGHT);
    }

    /**
     * Checks in one appearance that a row's initials and unread count are white, the colours of the style guide's
     * tokens {@code -fx-chat-avatar-text-color} and {@code -fx-accent-text-color}, also on the selected row.
     */
    private static void assertWhiteText(Appearance appearance) {
        ThemeManager.setAppearance(appearance);
        try {
            ChatTestHost host = new ChatTestHost();
            host.direct(host.anna).setUnreadCount(2);
            ChatRoom ben = host.direct(host.ben);
            ben.setUnreadCount(5);
            host.model.setOpenRoom(ben);
            ChatList list = laidOut(new ChatList(host.model));

            assertFalse(row(list, "Anna").isSelected());
            assertTrue(row(list, "Ben").isSelected());
            for (String title : List.of("Anna", "Ben")) {
                TreeCell<?> cell = row(list, title);
                assertEquals(Color.WHITE, ((Text) cell.lookup(".chat-initials .text")).getFill(), title + " initials");
                assertEquals(Color.WHITE, ((Text) cell.lookup(".chat-unread .text")).getFill(), title + " unread");
            }
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    // --- Opening -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a press on a row opens its room: the model's open room is the host's room")
    void pressOpensTheRoom() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        List<ChatRoom> opened = new ArrayList<>();
        host.model.openRoomProperty().addListener((observable, before, now) -> opened.add(now));
        ChatList list = laidOut(new ChatList(host.model));

        press(list, row(list, "Family"));

        assertSame(family, host.model.getOpenRoom());
        assertEquals(List.of(family), opened);
        assertTrue(row(list, "Family").isSelected());
    }

    @Test
    @DisplayName("Arrow down in the tree opens the next room")
    void arrowDownOpensTheNextRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(anna);
        ChatList list = laidOut(new ChatList(host.model));

        list.focusContent();
        Node tree = list.getScene().getFocusOwner();
        Event.fireEvent(tree, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false));

        assertSame(family, host.model.getOpenRoom());
    }

    @Test
    @DisplayName("the row of the room the host opens is selected, and none while no room is open")
    void hostOpensARoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(anna);
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals(List.of("Anna"), selectedRows(list));

        host.model.setOpenRoom(family);
        assertEquals(List.of("Family"), selectedRows(list));

        host.model.setOpenRoom(null);
        assertEquals(List.of(), selectedRows(list));
    }

    @Test
    @DisplayName("rooms added, removed and reordered keep the open room's row selected and open no other room")
    void changesOfTheRoomsOpenNothing() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));
        press(list, row(list, "Family"));
        List<ChatRoom> opened = new ArrayList<>();
        host.model.openRoomProperty().addListener((observable, before, now) -> opened.add(now));

        ChatRoom ben = host.direct(host.ben);
        host.model.getRooms().setAll(family, ben, anna);
        host.model.getRooms().remove(anna);
        assertEquals(List.of("Family"), selectedRows(list));

        host.model.getRooms().remove(family);
        assertEquals(List.of(), selectedRows(list));
        assertEquals(List.of(), opened, "a change of the rooms opened a room");
        assertSame(family, host.model.getOpenRoom(), "the host closes a room it removes");
    }

    // --- Search ------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the search narrows the rows by the rooms' titles and marks the match; emptied, it shows every row")
    void searchByTitle() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        host.direct(host.ben);
        host.group("Family", host.anna, host.ben);
        host.group("Benefits", host.carl);
        ChatList list = laidOut(new ChatList(host.model));

        search(list, "ben");
        assertEquals(List.of("Ben", "Benefits"), rows(list));
        assertEquals("[Ben]efits", marked(row(list, "Benefits")));

        search(list, "");
        assertEquals(List.of("Anna", "Ben", "Family", "Benefits"), rows(list));
    }

    @Test
    @DisplayName("during a search the rows follow the rooms' titles and the rooms the host adds")
    void searchFollowsTheRooms() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));
        search(list, "fam");

        anna.setTitle("Anna Family");
        assertEquals(List.of("Anna Family", "Family"), rows(list));

        family.setTitle("Berg");
        assertEquals(List.of("Anna Family"), rows(list));

        host.group("Family Ott", host.carl);
        assertEquals(List.of("Anna Family", "Family Ott"), rows(list));
    }

    @Test
    @DisplayName("a press on a row the search found opens its room")
    void searchAndOpen() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        ChatList list = laidOut(new ChatList(host.model));

        search(list, "fam");
        press(list, row(list, "Family"));

        assertSame(family, host.model.getOpenRoom());
    }

    @Test
    @DisplayName("Enter in the search field opens the first room the search found")
    void enterInTheSearchOpens() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.group("Benefits", host.carl);
        ChatList list = laidOut(new ChatList(host.model));
        search(list, "ben");

        list.focusSearch();
        Node field = list.getScene().getFocusOwner();
        Event.fireEvent(field, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));

        assertSame(ben, host.model.getOpenRoom());
    }

    @Test
    @DisplayName("the search field and a search without match say what the model's texts say")
    void searchTexts() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("Search conversations", searchInput(list).getPromptText());
        search(list, "xyz");
        assertEquals(List.of(), rows(list));
        assertEquals("No conversations found", shownText(list, ".navigation-tree-no-matches"));
        assertEquals("Clear", searchInput(list).getClearText());
        assertEquals("{0} of {1}", searchInput(list).getMatchCountFormat());

        host.model.getTexts().setSearchConversationsText("Unterhaltungen suchen");
        host.model.getTexts().setNoConversationsFoundText("Keine Unterhaltung gefunden");
        host.model.getTexts().setClearSearchText("Leeren");
        host.model.getTexts().setSearchCountText("{0} von {1}");
        relayOut(list);
        assertEquals("Unterhaltungen suchen", searchInput(list).getPromptText());
        assertEquals("Keine Unterhaltung gefunden", shownText(list, ".navigation-tree-no-matches"));
        assertEquals("Leeren", searchInput(list).getClearText());
        assertEquals("{0} von {1}", searchInput(list).getMatchCountFormat());
    }

    // --- The reader and the online switch -----------------------------------------------------------------------------

    @Test
    @DisplayName("the switch shows the model's showMeOnline, and a click on it writes the opposite into the model")
    void switchWritesShowMeOnline() {
        ChatTestHost host = new ChatTestHost();
        host.model.setShowMeOnline(true);
        ChatList list = laidOut(new ChatList(host.model));

        assertTrue(onlineSwitch(list).isSelected());

        click(onlineSwitch(list));
        assertFalse(host.model.isShowMeOnline());
        assertFalse(onlineSwitch(list).isSelected());

        host.model.setShowMeOnline(true);
        assertTrue(onlineSwitch(list).isSelected());
    }

    @Test
    @DisplayName("Space on the focused switch toggles showMeOnline")
    void spaceTogglesTheSwitch() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
        ToggleSwitch online = onlineSwitch(list);

        online.requestFocus();
        assertSame(online, list.getScene().getFocusOwner());
        Event.fireEvent(online, new KeyEvent(KeyEvent.KEY_PRESSED, " ", " ", KeyCode.SPACE, false, false, false,
                false));
        Event.fireEvent(online, new KeyEvent(KeyEvent.KEY_RELEASED, " ", " ", KeyCode.SPACE, false, false, false,
                false));

        assertTrue(host.model.isShowMeOnline());
    }

    @Test
    @DisplayName("the switch All sounds off stands with Show me online while the model has sounds, and the model and"
            + " the switch follow each other")
    void soundsSwitch() {
        ChatTestHost host = new ChatTestHost();
        host.model.getSounds().setAll(new ChatSound("ping", "Ping", "file:/ping.wav"));
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("All sounds off", shownText(list, ".chat-sounds-off"));
        assertEquals("All sounds off", soundsSwitch(list).getAccessibleText());
        assertFalse(soundsSwitch(list).isSelected());
        assertTrue(sceneBounds(soundsSwitch(list)).getMinY() >= sceneBounds(onlineSwitch(list)).getMaxY() - 0.5,
                "the sounds switch under the online switch");

        click(soundsSwitch(list));
        assertTrue(host.model.isSoundsOff());

        host.model.setSoundsOff(false);
        assertFalse(soundsSwitch(list).isSelected());
    }

    @Test
    @DisplayName("without sounds in the model the list has no switch for them, and it comes when the sounds do")
    void noSoundsNoSwitch() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));

        assertNull(soundsSwitch(list), "a switch for sounds the model has none of");
        assertNull(shownNode(list, ".chat-sounds-off"));

        host.model.getSounds().setAll(new ChatSound("ping", "Ping", "file:/ping.wav"));
        relayOut(list);
        assertNotNull(soundsSwitch(list), "no switch once the model has sounds");
    }

    @Test
    @DisplayName("soundsSwitchVisible, true by default, hides the row of All sounds off while false and brings it back;"
            + " the reader's row stays, and the model's switch keeps working without the row")
    void soundsSwitchHidden() {
        ChatTestHost host = new ChatTestHost();
        host.model.getSounds().setAll(new ChatSound("ping", "Ping", "file:/ping.wav"));
        ChatList list = laidOut(new ChatList(host.model));
        Node reader = list.lookup(".chat-me-reader");
        double withRow = sceneBounds(list.lookup(".chat-me")).getHeight();

        assertTrue(list.isSoundsSwitchVisible(), "shown by default");
        assertNotNull(soundsSwitch(list));

        list.setSoundsSwitchVisible(false);
        relayOut(list);

        assertNull(soundsSwitch(list), "the row hidden");
        assertNull(shownNode(list, ".chat-sounds-off"));
        assertFalse(list.lookup(".chat-me-sounds").isManaged(), "the row takes no room");
        assertTrue(sceneBounds(list.lookup(".chat-me")).getHeight() < withRow, "the bar is lower");
        assertTrue(shown(reader, list), "the reader's row stays");
        host.model.setSoundsOff(true);
        assertTrue(host.model.isSoundsOff(), "the model's switch is the application's to show");

        list.soundsSwitchVisibleProperty().set(true);
        relayOut(list);

        assertNotNull(soundsSwitch(list), "back again");
        assertTrue(soundsSwitch(list).isSelected(), "showing the model's value");
    }

    @Test
    @DisplayName("a list whose sound switch is hidden shows none when the model gets sounds")
    void hiddenSoundsSwitchStaysHidden() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
        list.setSoundsSwitchVisible(false);

        host.model.getSounds().setAll(new ChatSound("ping", "Ping", "file:/ping.wav"));
        relayOut(list);

        assertNull(soundsSwitch(list));
    }

    @Test
    @DisplayName("the switch for the sounds leaves every chat's own sound as it was")
    void soundsSwitchLeavesTheRooms() {
        ChatTestHost host = new ChatTestHost();
        ChatSound ping = new ChatSound("ping", "Ping", "file:/ping.wav");
        ChatRoom room = host.direct(host.anna);
        room.setNotificationSound(ping);
        room.setVolume(0.3);
        host.model.getSounds().setAll(ping);
        ChatList list = laidOut(new ChatList(host.model));

        click(soundsSwitch(list));
        click(soundsSwitch(list));

        assertFalse(host.model.isSoundsOff());
        assertSame(ping, room.getNotificationSound());
        assertEquals(0.3, room.getVolume());
    }

    @Test
    @DisplayName("the switch is named Show me online by its label and for a screen reader, as the texts say")
    void switchTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));

        assertEquals("Show me online", shownText(list, ".chat-show-me-online"));
        assertEquals("Show me online", onlineSwitch(list).getAccessibleText());

        host.model.getTexts().setShowMeOnlineText("Mich online zeigen");
        assertEquals("Mich online zeigen", shownText(list, ".chat-show-me-online"));
        assertEquals("Mich online zeigen", onlineSwitch(list).getAccessibleText());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notConnected")
    @DisplayName("the switch is disabled in every connection state but connected, and a click changes nothing")
    void switchDisabledWithoutConnection(ChatConnection connection) {
        ChatTestHost host = new ChatTestHost();
        ChatList list = laidOut(new ChatList(host.model));
        assertFalse(onlineSwitch(list).isDisabled());

        host.model.setConnection(connection);
        assertTrue(onlineSwitch(list).isDisabled());
        click(onlineSwitch(list));
        assertFalse(host.model.isShowMeOnline());

        host.model.setConnection(ChatConnection.connected());
        assertFalse(onlineSwitch(list).isDisabled());
    }

    static Stream<ChatConnection> notConnected() {
        return Stream.of(ChatConnection.reconnecting(ChatTestHost.today(14, 32), "Timeout"),
                ChatConnection.notConnected(), ChatConnection.waitingForConfirmation(),
                ChatConnection.stopped("Refused"));
    }

    @Test
    @DisplayName("the switch is disabled while the reader is not known, also when connected")
    void switchDisabledWithoutReader() {
        ChatTestHost host = new ChatTestHost();
        host.model.setMe(null);
        ChatList list = laidOut(new ChatList(host.model));

        assertTrue(onlineSwitch(list).isDisabled());
        click(onlineSwitch(list));
        assertFalse(host.model.isShowMeOnline());

        host.model.setMe(host.me);
        assertFalse(onlineSwitch(list).isDisabled());
    }

    @Test
    @DisplayName("beside the switch the reader's avatar with presence and display name, which follow the reader")
    void readerBesideTheSwitch() {
        ChatTestHost host = new ChatTestHost();
        host.me.setOnline(true);
        ChatList list = laidOut(new ChatList(host.model));
        Parent reader = (Parent) list.lookup(".chat-me");

        assertEquals("Lena", shownText(reader, ".chat-me-name"));
        assertEquals("L", ((Label) reader.lookup(".chat-initials")).getText());
        assertTrue(online(shownNode(reader, ".chat-presence")));

        host.me.setOnline(false);
        host.me.setDisplayName("Lena Berg");
        assertFalse(online(shownNode(reader, ".chat-presence")));
        assertEquals("Lena Berg", shownText(reader, ".chat-me-name"));
        assertEquals("LB", ((Label) reader.lookup(".chat-initials")).getText());

        host.model.setMe(host.dora);
        assertEquals("Dora", shownText(reader, ".chat-me-name"));

        host.model.setMe(null);
        relayOut(list);
        assertNull(shownNode(reader, ".chat-avatar"));
        assertNull(shownNode(reader, ".chat-me-name"));
        assertNull(shownNode(reader, ".chat-presence"));
        assertEquals("Show me online", shownText(list, ".chat-show-me-online"));
    }

    @Test
    @DisplayName("the reader and the switch lie at the bottom of the list, below the rooms")
    void switchAtTheBottom() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));

        Bounds reader = sceneBounds(list.lookup(".chat-me"));
        assertEquals(sceneBounds(list).getMaxY(), reader.getMaxY(), 0.5);
        assertEquals(sceneBounds(list).getWidth(), reader.getWidth(), 0.5);
        assertTrue(sceneBounds(list.lookup(".tree-view")).getMaxY() <= reader.getMinY() + 0.5);
        assertTrue(sceneBounds(onlineSwitch(list)).getMaxX() > reader.getCenterX(), "the switch lies on the right");
    }

    // --- Side bar content --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("focusing the content puts the focus into the tree, on the open room's row")
    void focusContent() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatRoom family = host.group("Family", host.anna, host.ben);
        host.model.setOpenRoom(family);
        ChatList list = laidOut(new ChatList(host.model));

        list.focusContent();

        TreeView<?> tree = (TreeView<?>) list.lookup(".tree-view");
        assertSame(tree, list.getScene().getFocusOwner());
        assertSame(family, tree.getFocusModel().getFocusedItem().getValue());
    }

    @Test
    @DisplayName("focusing the search puts the focus into the search field, its text selected")
    void focusSearch() {
        ChatTestHost host = new ChatTestHost();
        host.direct(host.anna);
        ChatList list = laidOut(new ChatList(host.model));
        search(list, "an");

        assertTrue(list.focusSearch());

        TextField field = searchInput(list).getTextField();
        assertSame(field, list.getScene().getFocusOwner());
        assertEquals("an", field.getSelectedText());
    }

    // --- The list and its scene --------------------------------------------------------------------------------------

    /** Puts the list into a themed scene the size of a side bar's panel, never shown, and lays it out. */
    static ChatList laidOut(ChatList list) {
        VBox root = new VBox(list);
        VBox.setVgrow(list, Priority.ALWAYS);
        Scene scene = new Scene(root, WIDTH, HEIGHT);
        ThemeManager.apply(scene);
        relayOut(list);
        return list;
    }

    /** The titles of the rows the list shows, top to bottom. */
    static List<String> rows(ChatList list) {
        List<String> titles = new ArrayList<>();
        for (TreeCell<?> cell : shownCells(list)) {
            titles.add(title(cell));
        }
        return titles;
    }

    /** The title a row shows: the runs of its highlight node. */
    static String title(TreeCell<?> cell) {
        TextFlow flow = (TextFlow) cell.lookup(".chat-list-title");
        StringBuilder title = new StringBuilder();
        for (Node run : flow.getChildren()) {
            title.append(((Text) run).getText());
        }
        return title.toString();
    }

    /** The initials a row's avatar shows, the empty text for none. */
    static String initials(TreeCell<?> cell) {
        Label initials = (Label) cell.lookup(".chat-initials");
        return initials.getText();
    }

    /** Whether a row's avatar shows the group symbol. */
    static boolean groupSymbolShown(TreeCell<?> cell) {
        Node symbol = cell.lookup(".chat-avatar-icon");
        return symbol != null && shown(symbol, cell);
    }

    /** A row's presence dot while it shows one, else null. */
    static Node presence(TreeCell<?> cell) {
        Node dot = cell.lookup(".chat-presence");
        return dot != null && shown(dot, cell) ? dot : null;
    }

    /** Whether a presence dot says its person is online. */
    static boolean online(Node dot) {
        return dot.getPseudoClassStates().contains(PseudoClass.getPseudoClass("online"));
    }

    /** The text of a row's unread badge while it shows one, else null. */
    static String unread(TreeCell<?> cell) {
        Node badge = cell.lookup(".chat-unread");
        return badge != null && shown(badge, cell) ? ((Label) badge).getText() : null;
    }

    /** The titles of the selected rows the list shows. */
    static List<String> selectedRows(ChatList list) {
        List<String> titles = new ArrayList<>();
        for (TreeCell<?> cell : shownCells(list)) {
            if (cell.isSelected()) {
                titles.add(title(cell));
            }
        }
        return titles;
    }

    /** The switch Show me online at the bottom of the list. */
    static ToggleSwitch onlineSwitch(ChatList list) {
        return (ToggleSwitch) list.lookup(".chat-online-switch");
    }

    /** The switch All sounds off at the bottom of the list while one shows, else null. */
    static ToggleSwitch soundsSwitch(ChatList list) {
        return shownNode(list, ".chat-sounds-switch") instanceof ToggleSwitch found ? found : null;
    }

    /** The list's search field. */
    static SearchInput searchInput(ChatList list) {
        return (SearchInput) list.lookup(".navigation-tree-search");
    }

    /** Puts a text into the list's search field, as the reader types it, and lays the list out again. */
    static void search(ChatList list, String text) {
        searchInput(list).setText(text);
        relayOut(list);
    }

    /** A row's title with the marks of the search in brackets. */
    static String marked(TreeCell<?> cell) {
        TextFlow flow = (TextFlow) cell.lookup(".chat-list-title");
        StringBuilder marked = new StringBuilder();
        for (Node child : flow.getChildren()) {
            Text run = (Text) child;
            if (run.getStyleClass().contains("search-match")) {
                marked.append('[').append(run.getText()).append(']');
            } else {
                marked.append(run.getText());
            }
        }
        return marked.toString();
    }

    /** The shown row whose title is the given one. */
    static TreeCell<?> row(ChatList list, String title) {
        for (TreeCell<?> cell : shownCells(list)) {
            if (title.equals(title(cell))) {
                return cell;
            }
        }
        return fail("no row shows " + title + ", the rows: " + rows(list));
    }

    /** The filled rows the list shows, top to bottom. */
    static List<TreeCell<?>> shownCells(ChatList list) {
        relayOut(list);
        TreeView<?> view = (TreeView<?>) list.lookup(".tree-view");
        List<TreeCell<?>> cells = new ArrayList<>();
        for (Node node : view.lookupAll(".tree-cell")) {
            if (node instanceof TreeCell<?> cell && !cell.isEmpty() && cell.getTreeItem() != null
                    && shown(cell, view)) {
                cells.add(cell);
            }
        }
        cells.sort(Comparator.comparingDouble(cell -> sceneBounds(cell).getMinY()));
        return cells;
    }

    /** A press, release and click of the primary button on a row, at its right end, as the platform sends them. */
    static void press(ChatList list, TreeCell<?> cell) {
        Bounds bounds = sceneBounds(cell);
        double x = bounds.getMaxX() - 4;
        double y = bounds.getCenterY();
        for (var type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED)) {
            Event.fireEvent(cell, new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false, false,
                    type == MouseEvent.MOUSE_PRESSED, false, false, false, false, true, null));
        }
        relayOut(list);
    }
}
