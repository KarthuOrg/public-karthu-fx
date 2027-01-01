package org.karthu.fx.showcase.controller.showcase;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuBar;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.karthu.fx.chat.ChatConnection;
import org.karthu.fx.chat.ChatFileSource;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatRingBar;
import org.karthu.fx.chat.ChatSound;
import org.karthu.fx.chat.ChatView;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.sidebar.SideBar;
import org.karthu.fx.sidebar.SideBarTab;
import org.karthu.fx.theme.ThemeManager;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The page of the chat in the group <i>Components</i>, loaded from its FXML and laid out with the theme in a scene
 * that is never shown, on the JavaFX application thread, as the view hands work to that thread for later: the chat
 * list in a side bar tab whose badge sums the rooms' unread counts, the chat view beside it with every handler of the
 * simulated host, its commands in the window's registry, which the page Shortcuts shares, and the switches that drive
 * the host.
 */
@ExtendWith(ChatShowcaseTest.OnFxThread.class)
class ChatShowcaseTest {

    /** The sample's unread messages: Anna 2, Frida 3, Family 4, Carl 1, School parents 1 (a group), Climbing 12. */
    private static final int SAMPLE_UNREAD = 23;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @Test
    @DisplayName("the example window holds a side bar with the tab Chats at its left, its content the chat list, its "
            + "badge the sum of the rooms' unread counts, without a menu button; the chat view beside it shares the "
            + "list's model and starts on Release 1.1")
    void chatListInASideBarBesideTheView() throws IOException {
        Parent root = layOut(load());
        BorderPane window = assertInstanceOf(BorderPane.class, root.lookup("#exampleWindow"));
        SideBar sideBar = assertInstanceOf(SideBar.class, window.getLeft());
        ChatView view = assertInstanceOf(ChatView.class, window.getCenter());

        assertEquals(1, sideBar.getTabs().size());
        SideBarTab chats = sideBar.getTabs().getFirst();
        assertEquals("chats", chats.getId());
        assertEquals("Chats", chats.getTitle());
        ChatList list = assertInstanceOf(ChatList.class, chats.getContent());
        assertSame(view.getModel(), list.getModel(), "list and view share one model");
        assertSame(chats, sideBar.getSelectedTab());
        assertEquals(SAMPLE_UNREAD, chats.getBadge());
        assertEquals("Chats, " + SAMPLE_UNREAD + " unread", stripeButton(sideBar).getAccessibleText());
        Node menuButton = sideBar.lookup(".side-bar-menu-button");
        assertTrue(menuButton == null || !menuButton.isVisible(), "the side bar's menu button is hidden");
        assertEquals("Release 1.1", view.getModel().getOpenRoom().getTitle());

        view.getModel().getTexts().setUnreadText("{0} ungelesen");
        assertEquals("Chats, " + SAMPLE_UNREAD + " ungelesen", stripeButton(sideBar).getAccessibleText(),
                "the badge's text follows the model's texts");
    }

    @Test
    @DisplayName("every handler of the view and of the list is set, the paperclip offers a source of files of the "
            + "page's own, and what the host does shows in the page's log, newest first; opening a link or a file is "
            + "logged, not run")
    void everyHandlerIsSet() throws IOException {
        Parent root = layOut(load());
        ChatView view = view(root);

        assertNotNull(view.getOnSend(), "onSend");
        assertNotNull(view.getOnSendSecret(), "onSendSecret");
        assertNotNull(view.getOnTyping(), "onTyping");
        assertNotNull(view.getOnLoadOlder(), "onLoadOlder");
        assertNotNull(view.getOnSendFiles(), "onSendFiles");
        assertNotNull(view.getOnCancel(), "onCancel");
        assertNotNull(view.getOnRetry(), "onRetry");
        assertNotNull(view.getOnDismiss(), "onDismiss");
        assertNotNull(view.getOnSave(), "onSave");
        assertNotNull(view.getOnOpenFile(), "onOpenFile");
        assertNotNull(view.getOnShowInFolder(), "onShowInFolder");
        assertNotNull(view.getOnDelete(), "onDelete");
        assertNotNull(view.getOnReact(), "onReact");
        assertNotNull(view.getOnReply(), "onReply");
        assertNotNull(view.getOnMarkImportant(), "onMarkImportant");
        assertNotNull(view.getOnImportantRead(), "onImportantRead");
        assertNotNull(view.getOnRing(), "onRing");
        assertNotNull(view.getOnEndRing(), "onEndRing");
        assertNotNull(view.getOnOpenLink(), "onOpenLink");
        assertEquals(List.of("From my files..."), view.getFileSources().stream().map(ChatFileSource::text).toList(),
                "the page's own source of files at the paperclip");
        BorderPane window = assertInstanceOf(BorderPane.class, root.lookup("#exampleWindow"));
        ChatList list = (ChatList) ((SideBar) window.getLeft()).getTabs().getFirst().getContent();
        assertNotNull(list.getOnNewRoom(), "onNewRoom");
        assertEquals(6, list.getNewRoomPersons().size(), "the others as the persons of a new room");

        view.getOnOpenLink().accept("https://example.org/plan");
        assertTrue(log(root).getItems().getFirst().endsWith("Open the link https://example.org/plan (not run)"),
                () -> "the log: " + log(root).getItems());
    }

    @Test
    @DisplayName("the view's and the list's commands are in the window's registry once the page is in the window:"
            + " Ctrl+Shift+2 shows the tab Files, Ctrl+Shift+1 the conversation")
    void commandsInTheWindowsRegistry() throws IOException {
        Parent root = layOut(load());
        ChatView view = view(root);
        CommandRegistry registry = WindowRegistry.of(root.getScene());

        assertEquals(List.of("chat.search", "chat.show.chat", "chat.show.files", "chat.ring", "chat.emoji",
                "chat.send", "chat.new.line", "chat.remove.all.attached", "chat.remove.attached", "chat.paste.other",
                "chat.context.menu", "chat.search.older", "chat.search.newer", "chat.search.close",
                "chats.context.menu", "chats.new.room"), ids(registry));
        assertEquals("Chat", registry.getCommands().getFirst().getGroup().getName());

        view.lookup(".chat-input-text").requestFocus();
        press(root.getScene(), KeyCode.DIGIT2, true);
        assertTrue(tab(view, "Files").isSelected(), "Ctrl+Shift+2 shows the files");
        press(root.getScene(), KeyCode.DIGIT1, true);
        assertTrue(tab(view, "Chat").isSelected(), "Ctrl+Shift+1 shows the conversation");
    }

    @Test
    @DisplayName("the page Shortcuts and the chat share the window's registry, in either order: each keeps its own "
            + "commands, the chat's stay enabled while Shortcuts is hidden, and Shortcuts' menus are its own")
    void sharesTheWindowsRegistryWithShortcuts() throws IOException {
        for (boolean chatFirst : new boolean[] {true, false}) {
            StackPane frame = new StackPane();
            Scene scene = new Scene(frame, 1400, 900);
            ThemeManager.apply(scene);
            Parent chat = load();
            FXMLLoader shortcutsLoader = new FXMLLoader(
                    ChatShowcaseTest.class.getResource("/org/karthu/fx/showcase/showcase/shortcuts-showcase.fxml"));
            Parent shortcuts = shortcutsLoader.load();
            for (Parent page : chatFirst ? List.of(chat, shortcuts, chat) : List.of(shortcuts, chat)) {
                frame.getChildren().setAll(page);
                layOut(frame);
            }
            String order = chatFirst ? "chat first" : "Shortcuts first";

            CommandRegistry registry = WindowRegistry.of(scene);
            assertSame(registry, ((ShortcutsShowcaseController) shortcutsLoader.getController()).registry(), order);
            assertEquals(46, registry.getCommands().size(), order + ": Shortcuts' 30 and the chat's 16");
            Command search = command(registry, "chat.search");
            assertFalse(search.isDisabled(), order + ": the chat's search holds while a room is open");
            MenuBar menuBar = assertInstanceOf(MenuBar.class, shortcuts.lookup("#exampleMenuBar"));
            assertEquals(List.of("File", "Edit", "Search", "Document", "View", "Help"),
                    menuBar.getMenus().stream().map(menu -> menu.getText()).toList(), order);
            ChatView view = view(chat);
            view.lookup(".chat-input-text").requestFocus();
            press(scene, KeyCode.DIGIT2, true);
            assertTrue(tab(view, "Files").isSelected(), order + ": Ctrl+Shift+2 shows the files");
        }
    }

    @Test
    @DisplayName("the page offers the library's eight sounds, with the switch in the list, and a message in a room"
            + " that is not open plays its notification sound")
    void theSoundsOfThePage() throws IOException {
        Parent root = layOut(load());
        ChatModel model = view(root).getModel();
        List<String> played = new ArrayList<>();
        model.setSoundPlayer((sound, volume) -> played.add(sound.id() + " at " + volume));

        assertEquals(List.of("ping", "ping-long", "bell", "bell-long", "knock", "knock-long", "drop", "drop-long"),
                model.getSounds().stream().map(ChatSound::id).toList());
        assertNotNull(root.lookup(".chat-sounds-switch"), "no switch for the sounds in the list");

        button(root, "#messageElsewhereButton").fire();

        assertEquals(List.of("ping at 0.5"), played);
    }

    @Test
    @DisplayName("the switches drive the host: the connection's state, who of the others is online, a message in "
            + "another room raising the badge, the storage line known or not, the window in the background")
    void switchesDriveTheHost() throws IOException {
        Parent root = layOut(load());
        ChatModel model = view(root).getModel();
        SideBar sideBar = assertInstanceOf(SideBar.class, root.lookup(".side-bar"));

        ComboBox<ChatConnection.State> connection = comboBox(root, "#connectionChoice");
        assertEquals(ChatConnection.State.CONNECTED, connection.getValue());
        connection.setValue(ChatConnection.State.RECONNECTING);
        assertEquals(ChatConnection.State.RECONNECTING, model.getConnection().getState());
        connection.setValue(ChatConnection.State.STOPPED);
        assertEquals(ChatConnection.State.STOPPED, model.getConnection().getState());

        ChatPerson carl = person(model, "carl");
        CheckBox carlOnline = checkBox(root, "Carl");
        assertFalse(carlOnline.isSelected());
        carlOnline.setSelected(true);
        assertTrue(carl.isOnline(), "Carl is online");
        carl.setOnline(false);
        assertFalse(carlOnline.isSelected(), "the switch follows the person");

        button(root, "#messageElsewhereButton").fire();
        assertEquals(SAMPLE_UNREAD + 1, sideBar.getTabs().getFirst().getBadge());
        assertTrue(log(root).getItems().getFirst().contains("unread"), () -> "the log: " + log(root).getItems());

        checkBox(root, "Storage use known").setSelected(false);
        assertEquals(-1, model.getStorageUsed());
        assertEquals(-1, model.getStorageLimit());

        CheckBox background = checkBox(root, "In the background");
        assertFalse(background.isSelected(), "the window starts in the front");
        background.setSelected(true);
        assertTrue(log(root).getItems().getFirst().endsWith("The window went to the background"),
                () -> "the log: " + log(root).getItems());

        for (String id : List.of("#speedChoice", "#olderDelayChoice")) {
            assertNotNull(comboBox(root, id).getValue(), id);
        }
        for (String text : List.of("Uploads refused", "Transfers break off", "Sending fails", "Loading older fails")) {
            assertFalse(checkBox(root, text).isSelected(), text);
        }
        for (String id : List.of("#messageHereButton", "#sampleFilesButton", "#fileFromAnotherDeviceButton")) {
            button(root, id);
        }
    }

    @Test
    @DisplayName("the ring bar stands above the example window, hidden while nothing rings; Anna rings shows her row,"
            + " and its Not now reaches the host, which takes the ringing out")
    void theRingBarAboveTheWindow() throws IOException {
        Parent root = layOut(load());
        BorderPane window = assertInstanceOf(BorderPane.class, root.lookup("#exampleWindow"));
        ChatRingBar bar = assertInstanceOf(ChatRingBar.class, window.getTop());
        assertFalse(bar.isVisible(), "a bar while nothing rings");
        assertNotNull(view(root).getOnRingAnswer(), "onRingAnswer");

        button(root, "#annaRingsButton").fire();
        layOut(root);
        assertTrue(bar.isVisible(), "no bar while Anna rings");
        assertEquals("Anna is ringing", ((Label) bar.lookup(".chat-ring-bar-text")).getText());

        ((Button) bar.lookup(".chat-ring-bar-not-now")).fire();
        layOut(root);
        assertTrue(log(root).getItems().getFirst().endsWith("Lena: not now to Anna's ring in Anna"),
                () -> "the log: " + log(root).getItems());
        assertFalse(bar.isVisible(), "a bar after the answer");
    }

    @Test
    @DisplayName("Anna marks a message shows the bar of the important messages in her conversation, and its Mark as read"
            + " reaches the host once the bar has shown the message for half a second")
    void annaMarksAMessage() throws IOException {
        Parent root = layOut(load());
        ChatView view = view(root);
        ChatModel model = view.getModel();
        model.setOpenRoom(model.getRooms().stream().filter(room -> room.getId().equals("anna")).findFirst()
                .orElseThrow());
        layOut(root);
        Node bar = view.lookup(".chat-important-bar");
        assertFalse(bar.isVisible(), "a bar before Anna marked a message");

        button(root, "#annaMarksButton").fire();
        layOut(root);
        assertTrue(bar.isVisible(), "no bar");
        assertTrue(log(root).getItems().getFirst().endsWith("Anna marked a message in Anna as important"),
                () -> "the log: " + log(root).getItems());
        Consumer<ChatMessage> host = view.getOnImportantRead();
        List<ChatMessage> read = new ArrayList<>();
        view.setOnImportantRead(message -> {
            read.add(message);
            host.accept(message);
        });
        letRun(700);
        ((Button) bar.lookup(".chat-important-bar-read")).fire();
        assertEquals(1, read.size(), "the press did not reach the host");
        assertTrue(bar.isVisible(), "the bar goes before the host gives the message as read");
    }

    @Test
    @DisplayName("the switch Ringing muted mutes the model's ring tone and follows it")
    void theSwitchThatMutesRinging() throws IOException {
        Parent root = layOut(load());
        ChatModel model = view(root).getModel();
        CheckBox muted = assertInstanceOf(CheckBox.class, root.lookup("#ringMutedSwitch"));
        assertFalse(muted.isSelected());

        muted.fire();
        assertTrue(model.isRingMuted());
        model.setRingMuted(false);
        assertFalse(muted.isSelected());
    }

    // --- The page --------------------------------------------------------------------------------------------------

    /** Loads the page. */
    private static Parent load() throws IOException {
        URL url = ChatShowcaseTest.class.getResource("/org/karthu/fx/showcase/showcase/chat-showcase.fxml");
        assertNotNull(url, "the page's FXML");
        return FXMLLoader.load(url);
    }

    /**
     * Puts the page into a scene that is never shown, with the theme, and lays it out. The page's sounds go to a
     * player that plays nothing: no test of the showcase makes a sound.
     */
    private static Parent layOut(Parent root) {
        if (root.lookup(".chat-view") instanceof ChatView chat) {
            chat.getModel().setSoundPlayer((sound, volume) -> { });
        }
        if (root.getScene() == null) {
            Scene scene = new Scene(root, 1400, 900);
            ThemeManager.apply(scene);
        }
        for (int pass = 0; pass < 2; pass++) {
            root.applyCss();
            root.autosize();
            root.layout();
        }
        return root;
    }

    private static ChatView view(Parent root) {
        return assertInstanceOf(ChatView.class, root.lookup(".chat-view"));
    }

    @SuppressWarnings("unchecked")
    private static ListView<String> log(Parent root) {
        return assertInstanceOf(ListView.class, root.lookup("#logList"));
    }

    @SuppressWarnings("unchecked")
    private static <T> ComboBox<T> comboBox(Parent root, String id) {
        return assertInstanceOf(ComboBox.class, root.lookup(id), id);
    }

    private static Button button(Parent root, String id) {
        return assertInstanceOf(Button.class, root.lookup(id), id);
    }

    /** The page's check box with a text. */
    private static CheckBox checkBox(Parent root, String text) {
        for (Node node : root.lookupAll(".check-box")) {
            if (node instanceof CheckBox box && text.equals(box.getText())) {
                return box;
            }
        }
        return fail("no check box " + text);
    }

    private static ChatPerson person(ChatModel model, String id) {
        return model.getRooms().stream().flatMap(room -> room.getMembers().stream())
                .filter(person -> person.getId().equals(id)).findFirst().orElseThrow();
    }

    /** The stripe button of the side bar's one tab, laid out. */
    private static ToggleButton stripeButton(SideBar sideBar) {
        layOut(sideBar.getScene().getRoot());
        for (Node node : sideBar.lookupAll(".side-bar-tab")) {
            if (node instanceof ToggleButton button && button.getParent() != null) {
                return button;
            }
        }
        return fail("no stripe button");
    }

    /** The view's tab with a text. */
    private static ToggleButton tab(ChatView view, String text) {
        for (Node node : view.lookupAll(".chat-tab")) {
            if (node instanceof ToggleButton button && text.equals(button.getText())) {
                return button;
            }
        }
        return fail("no tab " + text);
    }

    private static List<String> ids(CommandRegistry registry) {
        return registry.getCommands().stream().map(Command::getId).toList();
    }

    private static Command command(CommandRegistry registry, String id) {
        return registry.getCommands().stream().filter(command -> command.getId().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("no command " + id));
    }

    /** Presses a key with Ctrl (Cmd on macOS) on the node with the focus, with Shift or without. */
    private static void press(Scene scene, KeyCode code, boolean shift) {
        Node focusOwner = scene.getFocusOwner();
        assertNotNull(focusOwner, "nothing has the focus");
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        Event.fireEvent(focusOwner, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, !mac, false, mac));
        layOut(scene.getRoot());
    }

    /** Lets the JavaFX application thread run for a time in milliseconds, from a test on it, as the view's times do. */
    private static void letRun(double millis) {
        Object loop = new Object();
        PauseTransition pause = new PauseTransition(Duration.millis(millis));
        pause.setOnFinished(event -> Platform.exitNestedEventLoop(loop, null));
        pause.play();
        Platform.enterNestedEventLoop(loop);
    }

    /** Runs each test on the JavaFX application thread, so that what the view hands to it for later waits. */
    static final class OnFxThread implements InvocationInterceptor {

        @Override
        public void interceptTestMethod(Invocation<Void> invocation, ReflectiveInvocationContext<Method> context,
                                        ExtensionContext extensionContext) throws Throwable {
            CompletableFuture<Void> done = new CompletableFuture<>();
            Platform.runLater(() -> {
                try {
                    invocation.proceed();
                    done.complete(null);
                } catch (Throwable failure) {
                    done.completeExceptionally(failure);
                }
            });
            try {
                done.get(2, TimeUnit.MINUTES);
            } catch (ExecutionException failed) {
                throw failed.getCause();
            }
        }
    }
}
