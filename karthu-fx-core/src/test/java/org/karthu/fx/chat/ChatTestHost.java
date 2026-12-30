package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Shape;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.theme.ThemeManager;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * A small host of the chat for the tests: a model with the reader Lena and the people Anna, Ben, Carl, Dora and Emil,
 * rooms and messages made the way a host makes them, handlers that record their calls, and the scene the view lies in,
 * themed and never shown. The helpers find what the view shows through the style classes its JavaDoc documents.
 */
final class ChatTestHost {

    /** The width and height of the scene a view lies in, unless a test gives its own. */
    static final double WIDTH = 800;
    static final double HEIGHT = 600;

    final ChatModel model = new ChatModel();
    final ChatPerson me = new ChatPerson("lena", "Lena");
    final ChatPerson anna = new ChatPerson("anna", "Anna");
    final ChatPerson ben = new ChatPerson("ben", "Ben");
    final ChatPerson carl = new ChatPerson("carl", "Carl");
    final ChatPerson dora = new ChatPerson("dora", "Dora");
    final ChatPerson emil = new ChatPerson("emil", "Emil");
    /** The links the view handed to its link handler, in order. */
    final List<String> openedLinks = new ArrayList<>();
    private long nextNumber = 1;

    ChatTestHost() {
        model.setMe(me);
        // No test of the chat makes a sound: a ringing would have the standard player ring.
        model.setSoundPlayer((sound, volume) -> { });
    }

    /** Starts the JavaFX toolkit once for the test run, as every class of the chat's tests needs it. */
    static void startToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    // --- The model ---------------------------------------------------------------------------------------------------

    /** A direct conversation of the reader with another person, titled with the other's display name. */
    ChatRoom direct(ChatPerson other) {
        ChatRoom room = new ChatRoom("direct-" + other.getId(), ChatRoomKind.DIRECT, other.getDisplayName());
        room.getMembers().addAll(me, other);
        model.getRooms().add(room);
        return room;
    }

    /** A group of the reader and the others, in this order. */
    ChatRoom group(String title, ChatPerson... others) {
        ChatRoom room = new ChatRoom("group-" + title, ChatRoomKind.GROUP, title);
        room.getMembers().add(me);
        room.getMembers().addAll(others);
        model.getRooms().add(room);
        return room;
    }

    /** The reader's personal conversation. */
    ChatRoom personal() {
        ChatRoom room = new ChatRoom("personal", ChatRoomKind.PERSONAL, "Notes");
        room.getMembers().add(me);
        model.getRooms().add(room);
        return room;
    }

    /** A message the author writes into the room today, a minute after the one before, from 09:00 on. */
    ChatMessage write(ChatRoom room, ChatPerson author, String text) {
        long number = nextNumber;
        return write(room, author, text, today(9, 0).plusSeconds(60 * (number - 1)));
    }

    /** A message the author writes into the room at the given time; a null text makes it one the device cannot read. */
    ChatMessage write(ChatRoom room, ChatPerson author, String text, Instant sentAt) {
        ChatMessage message = new ChatMessage(nextNumber++, author, sentAt, text(text));
        room.getMessages().add(message);
        return message;
    }

    /** A secret the author writes into the room, a minute after the message before, from 09:00 on. */
    ChatMessage secret(ChatRoom room, ChatPerson author, String label, String value) {
        long number = nextNumber;
        ChatMessage message = new ChatMessage(nextNumber++, author, today(9, 0).plusSeconds(60 * (number - 1)),
                new ChatContent.Secret(label, value));
        room.getMessages().add(message);
        return message;
    }

    /** A ring the author rings in the room at the given time, as the host puts it into the history. */
    ChatMessage ring(ChatRoom room, ChatPerson author, Instant sentAt) {
        ChatMessage ring = new ChatMessage(nextNumber++, author, sentAt, new ChatContent.Ring());
        room.getMessages().add(ring);
        return ring;
    }

    /**
     * What rings for the reader as the host hands it to the model: the caller's ring put into the room at 14:03 today,
     * and a ringing of it of the kind, with the device it comes from, put at the end of the model's ringings.
     */
    ChatRinging ringing(ChatRoom room, ChatPerson caller, ChatRinging.Kind kind, String from) {
        ChatMessage ring = ring(room, caller, today(14, 3));
        ChatRinging ringing = new ChatRinging(room, ring, caller, kind, from);
        model.getRingings().add(ringing);
        return ringing;
    }

    /** Someone else rings the reader in a room: an incoming ringing at the end of the model's ringings. */
    ChatRinging incoming(ChatRoom room, ChatPerson caller) {
        return ringing(room, caller, ChatRinging.Kind.INCOMING, null);
    }

    /** A message's content of a Markdown text; null for none. */
    static ChatContent text(String markdown) {
        return markdown == null ? null : new ChatContent.Text(markdown);
    }

    /** A message's Markdown text; null for a secret, and for a message without content. */
    static String textOf(ChatMessage message) {
        return message.getContent() instanceof ChatContent.Text text ? text.markdown() : null;
    }

    /** A time of today in the time zone of the computer, which the cards show. */
    static Instant today(int hour, int minute) {
        return LocalDate.now().atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant();
    }

    /** A time of another day in the time zone of the computer. */
    static Instant at(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute).atZone(ZoneId.systemDefault()).toInstant();
    }

    // --- Older messages ----------------------------------------------------------------------------------------------

    /** The rooms the view asked for older messages, in order. */
    final List<ChatRoom> olderAsked = new ArrayList<>();
    /** The stages the host answered them with, in order, which a test completes or fails. */
    final List<CompletableFuture<Void>> olderLoads = new ArrayList<>();

    /** A view of the model that asks this host for older messages, and whose link handler records the links. */
    ChatView viewLoadingOlder() {
        ChatView view = view();
        view.setOnLoadOlder(this::loadOlder);
        return view;
    }

    /** The host's answer to the view's call for older messages: it records the room and starts a load. */
    private CompletionStage<?> loadOlder(ChatRoom room) {
        CompletableFuture<Void> load = new CompletableFuture<>();
        olderAsked.add(room);
        olderLoads.add(load);
        return load;
    }

    /**
     * A page of messages older than the room's oldest, oldest first, as the host's backend gives them: one per text,
     * written by the authors in turn, the newest of them a minute before the room's oldest. They are not in the room
     * yet; the test puts them in front of its messages.
     */
    static List<ChatMessage> olderPage(ChatRoom room, List<ChatPerson> authors, List<String> texts) {
        ChatMessage oldest = room.getMessages().get(0);
        List<ChatMessage> page = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            int before = texts.size() - i;
            page.add(new ChatMessage(oldest.getNumber() - before, authors.get(i % authors.size()),
                    oldest.getSentAt().minusSeconds(60L * before), text(texts.get(i))));
        }
        return page;
    }

    /**
     * Runs what the view handed to the JavaFX thread until now, such as its call of a handler after a layout or its
     * answer to a stage completed on another thread, and waits for it. Called on the JavaFX thread, in a test class
     * that runs its tests there ({@link OnFxThread}), it runs them in a nested event loop.
     */
    static void fxEvents() {
        if (Platform.isFxApplicationThread()) {
            Object loop = new Object();
            Platform.runLater(() -> Platform.exitNestedEventLoop(loop, null));
            Platform.enterNestedEventLoop(loop);
            return;
        }
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(done::countDown);
        try {
            assertTrue(done.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            fail("interrupted");
        }
    }

    /**
     * Notes the call of an action, as a host's action that its backend answers at once: the call goes into the list,
     * and the stage it returns is completed.
     */
    static CompletionStage<?> noted(List<String> calls, String call) {
        calls.add(call);
        return CompletableFuture.completedFuture(null);
    }

    // --- Files -------------------------------------------------------------------------------------------------------

    /** A file the sender shares today at 09:00, as the host makes it from what its backend tells. */
    static ChatFile file(String name, long size, String type, ChatPerson sender) {
        return new ChatFile(name, size, type, sender, today(9, 0));
    }

    /** A message of the file's sender that carries the file, written into the room at the time the file was shared. */
    ChatMessage share(ChatRoom room, ChatFile file) {
        ChatMessage message = new ChatMessage(nextNumber++, file.getSender(), file.getSharedAt(), null, file);
        room.getMessages().add(message);
        return message;
    }

    /** The files the view handed to {@code onSendFiles}, one list per call, with the room as the first entry. */
    final List<List<Object>> sentFiles = new ArrayList<>();
    /** The files the view handed to {@code onCancel}, in order. */
    final List<ChatFile> cancelled = new ArrayList<>();
    /** The files the view handed to {@code onRetry}, in order. */
    final List<ChatFile> retried = new ArrayList<>();
    /** The files the view handed to {@code onDismiss}, in order. */
    final List<ChatFile> dismissed = new ArrayList<>();

    /** A view of the model whose handlers of files record their calls, and whose link handler records the links. */
    ChatView viewSendingFiles() {
        ChatView view = view();
        view.setOnSendFiles((room, paths) -> {
            List<Object> call = new ArrayList<>();
            call.add(room);
            call.addAll(paths);
            sentFiles.add(call);
        });
        view.setOnCancel(cancelled::add);
        view.setOnRetry(retried::add);
        view.setOnDismiss(dismissed::add);
        return view;
    }

    /** A file the reader sends into the room, dropped today at 10:00: an upload of the room, in its transfer. */
    ChatFile upload(ChatRoom room, String name, long size, ChatTransfer transfer) {
        return upload(room, name, size, transfer, today(10, 0));
    }

    /** A file the reader sends into the room, dropped at the time given: an upload of the room, in its transfer. */
    ChatFile upload(ChatRoom room, String name, long size, ChatTransfer transfer, Instant droppedAt) {
        return upload(room, name, size, transfer, droppedAt, null);
    }

    /**
     * A file the reader sends into the room as one of a group of files dropped together, at the time given: an upload
     * of the room, in its transfer.
     */
    ChatFile upload(ChatRoom room, String name, long size, ChatTransfer transfer, Instant droppedAt,
            ChatFileGroup group) {
        ChatFile file = new ChatFile(name, size, "application/pdf", me, droppedAt, group);
        file.setTransfer(transfer);
        room.getUploads().add(file);
        return file;
    }

    /**
     * A message of the sender that carries a file of a group of files dropped together, written into the room at the
     * time given, as the host makes it from what another member's application sent along.
     */
    ChatMessage share(ChatRoom room, ChatPerson sender, String name, Instant at, ChatFileGroup group) {
        return share(room, new ChatFile(name, 1_000, "application/pdf", sender, at, group));
    }

    /**
     * The message of an upload the host's backend sent, at the time given, as a host makes it: the upload taken out of
     * the room's uploads, then a message of the reader that carries the same file put into its messages.
     */
    ChatMessage sent(ChatRoom room, ChatFile upload, Instant sentAt) {
        room.getUploads().remove(upload);
        ChatMessage message = new ChatMessage(nextNumber++, upload.getSender(), sentAt, null, upload);
        room.getMessages().add(message);
        return message;
    }

    /**
     * A file a device of the sender uploads into the room, announced today at 10:05, with the bytes arrived so far: an
     * arriving file of the room.
     */
    ChatArrivingFile arriving(ChatRoom room, ChatPerson sender, long size, long arrived) {
        return arriving(room, sender, size, arrived, today(10, 5));
    }

    /**
     * A file a device of the sender uploads into the room, announced at the time given, with the bytes arrived so far:
     * an arriving file of the room.
     */
    ChatArrivingFile arriving(ChatRoom room, ChatPerson sender, long size, long arrived, Instant announcedAt) {
        ChatArrivingFile file = new ChatArrivingFile(sender, size, announcedAt);
        file.setBytesArrived(arrived);
        room.getArrivingFiles().add(file);
        return file;
    }

    // --- Saving files ------------------------------------------------------------------------------------------------

    /** A file and the path the view handed to {@code onSave}. */
    record Saved(ChatFile file, Path target) {
    }

    /** The saves the view handed to {@code onSave}, in order. */
    final List<Saved> saved = new ArrayList<>();
    /** The files the view handed to {@code onOpenFile}, in order. */
    final List<ChatFile> opened = new ArrayList<>();
    /** The files the view handed to {@code onShowInFolder}, in order. */
    final List<ChatFile> shownInFolder = new ArrayList<>();

    /**
     * A view of the model whose handlers of files, saving among them, record their calls, and whose link handler
     * records the links.
     */
    ChatView viewSavingFiles() {
        ChatView view = viewSendingFiles();
        view.setOnSave((file, target) -> saved.add(new Saved(file, target)));
        view.setOnOpenFile(opened::add);
        view.setOnShowInFolder(shownInFolder::add);
        return view;
    }

    // --- The view and its scene --------------------------------------------------------------------------------------

    /** A view of the model whose link handler records the links. */
    ChatView view() {
        ChatView view = new ChatView(model);
        view.setOnOpenLink(openedLinks::add);
        return view;
    }

    /** What the view handed to {@code onRingAnswer}: a ringing and the reader's answer, null for a dropped one. */
    record Answer(ChatRinging ringing, ChatRingAnswer answer) {
    }

    /** The answers the view handed to {@code onRingAnswer}, in order. */
    final List<Answer> answers = new ArrayList<>();

    /** A view of the model whose {@code onRingAnswer} records the reader's answers. */
    ChatView viewAnswering() {
        ChatView view = view();
        view.setOnRingAnswer((ringing, answer) -> answers.add(new Answer(ringing, answer)));
        return view;
    }

    /** Puts the view into a themed scene of the default size, never shown, and lays it out. */
    static ChatView laidOut(ChatView view) {
        return laidOut(view, WIDTH, HEIGHT);
    }

    /** Puts the view into a themed scene of the given size, never shown, and lays it out. */
    static ChatView laidOut(ChatView view, double width, double height) {
        StackPane root = new StackPane(view);
        Scene scene = new Scene(root, width, height);
        ThemeManager.apply(scene);
        relayOut(view);
        return view;
    }

    /**
     * Puts a ring bar above its view, as a host places it above its window, into a themed scene of the default size,
     * never shown, and lays it out.
     */
    static ChatRingBar laidOut(ChatRingBar bar, ChatView view) {
        VBox root = new VBox(bar, view);
        VBox.setVgrow(view, Priority.ALWAYS);
        Scene scene = new Scene(root, WIDTH, HEIGHT);
        ThemeManager.apply(scene);
        relayOut(bar);
        return bar;
    }

    /**
     * Lays the view's scene out again after a change: a few passes, as the pulses after a change would, since a card
     * that gets a new message measures its text in the pass that lays it out.
     */
    static void relayOut(Node node) {
        Parent root = node.getScene().getRoot();
        for (int pass = 0; pass < 3; pass++) {
            root.applyCss();
            root.layout();
        }
    }

    /**
     * Runs steps of a test on the JavaFX thread, where the test runs, and returns what a listener threw meanwhile, in
     * order: JavaFX hands the exception of a listener to the thread's handler of uncaught exceptions and goes on with
     * the next listener, so that the test would not see it otherwise.
     */
    static List<Throwable> uncaught(Runnable steps) {
        Thread thread = Thread.currentThread();
        Thread.UncaughtExceptionHandler before = thread.getUncaughtExceptionHandler();
        List<Throwable> thrown = new ArrayList<>();
        thread.setUncaughtExceptionHandler((failing, failure) -> thrown.add(failure));
        try {
            steps.run();
        } finally {
            thread.setUncaughtExceptionHandler(before);
        }
        return thrown;
    }

    /**
     * Runs what the view handed to the JavaFX thread and lays it out, as the turns and pulses after a change would: on
     * the JavaFX thread in a nested event loop, from another thread by waiting for the JavaFX thread.
     */
    static void settle(ChatView view) {
        fxEvents();
        relayOut(view);
        fxEvents();
        relayOut(view);
    }

    /**
     * Presses a key where the scene hands it, on its node with the focus, with modifiers, Ctrl being the platform's
     * shortcut key (Cmd on macOS), and runs what the press handed to the JavaFX thread. In a shown window the scene
     * hands it to an open popup's focus owner first.
     */
    static void pressKey(Scene scene, KeyCode code, Shortcut.Modifier... modifiers) {
        Node focusOwner = scene.getFocusOwner();
        assertNotNull(focusOwner, "nothing has the focus");
        Set<Shortcut.Modifier> down = Set.of(modifiers);
        boolean ctrl = down.contains(Shortcut.Modifier.CTRL);
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        Event.fireEvent(focusOwner, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code,
                down.contains(Shortcut.Modifier.SHIFT), ctrl && !mac, down.contains(Shortcut.Modifier.ALT),
                ctrl && mac));
        fxEvents();
    }

    /** Presses a key where the view's scene hands it, as {@code pressKey} with its scene does, and lays it out. */
    static void pressKey(ChatView view, KeyCode code, Shortcut.Modifier... modifiers) {
        pressKey(view.getScene(), code, modifiers);
        relayOut(view);
    }

    /** The registry's command with an id. */
    static Command command(CommandRegistry registry, String id) {
        for (Command command : registry.getCommands()) {
            if (command.getId().equals(id)) {
                return command;
            }
        }
        throw new AssertionError("no command " + id);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The avatar a card, a header or a row shows. */
    static Region avatar(Parent parent) {
        return (Region) shownNode(parent, ".chat-avatar");
    }

    /** The colour of an avatar's circle. */
    static Paint avatarFill(Region avatar) {
        return ((Shape) shownNode(avatar, ".chat-avatar-circle")).getFill();
    }

    /** The cards the view shows, from top to bottom. */
    static List<Region> cards(ChatView view) {
        List<Region> cards = new ArrayList<>();
        for (Node node : view.lookupAll(".chat-card")) {
            if (shown(node, view)) {
                cards.add((Region) node);
            }
        }
        cards.sort(Comparator.comparingDouble(card -> sceneBounds(card).getMinY()));
        return cards;
    }

    /** Every card the view holds, shown or kept for reuse: what the virtual list has built. */
    static int builtCards(ChatView view) {
        return view.lookupAll(".chat-card").size();
    }

    /** The Markdown texts of the cards the view shows, from top to bottom; a placeholder's text for a card without. */
    static List<String> cardTexts(ChatView view) {
        List<String> texts = new ArrayList<>();
        for (Region card : cards(view)) {
            texts.add(cardText(card));
        }
        return texts;
    }

    /**
     * A card's Markdown text, or the text of its placeholder, or for a file without a text the file's name, or for an
     * arriving file what it says the sender sends, or for a group of files its title.
     */
    static String cardText(Region card) {
        MarkdownView text = markdown(card);
        if (text != null) {
            return text.getMarkdown();
        }
        if (shownNode(card, ".chat-file-group-title") instanceof Label title) {
            return title.getText();
        }
        Node placeholder = shownNode(card, ".chat-placeholder");
        if (placeholder == null && shownNode(card, ".chat-file-name") instanceof Label name) {
            return name.getText();
        }
        if (placeholder == null && shownNode(card, ".chat-arriving-text") instanceof Label sends) {
            return sends.getText();
        }
        return ((Label) card.lookup(".chat-placeholder")).getText();
    }

    /** The shown card whose Markdown text, or placeholder text, is the given one. */
    static Region card(ChatView view, String text) {
        for (Region card : cards(view)) {
            if (text.equals(cardText(card))) {
                return card;
            }
        }
        return fail("no card shows " + text + ", the cards: " + cardTexts(view));
    }

    /** The card's Markdown view while it shows a text, else null. */
    static MarkdownView markdown(Region card) {
        Node view = card.lookup(".markdown-view");
        return view != null && shown(view, card) ? (MarkdownView) view : null;
    }

    /** The shown node of a style class inside a parent, or null. */
    static Node shownNode(Parent parent, String selector) {
        for (Node node : parent.lookupAll(selector)) {
            if (shown(node, parent)) {
                return node;
            }
        }
        return null;
    }

    /** The text of the shown label of a style class inside a parent. */
    static String shownText(Parent parent, String selector) {
        Node node = shownNode(parent, selector);
        if (node == null) {
            return fail("nothing shown of " + selector);
        }
        return ((Label) node).getText();
    }

    /** Whether the node and every parent up to the given one are visible. */
    static boolean shown(Node node, Node upTo) {
        for (Node at = node; at != null; at = at.getParent()) {
            if (!at.isVisible()) {
                return false;
            }
            if (at == upTo) {
                return true;
            }
        }
        return true;
    }

    /** The node's bounds in the scene. */
    static Bounds sceneBounds(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    // --- Events ------------------------------------------------------------------------------------------------------

    /** A single primary click on the middle of the node, as JavaFX delivers it. */
    static void click(Node node) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_CLICKED, x, y, x, y, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, true, null));
    }

    /** Turns the mouse wheel over the node by the given vertical distance, negative to scroll down. */
    static void wheel(Node node, double deltaY) {
        Bounds bounds = sceneBounds(node);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        Event.fireEvent(node, new ScrollEvent(ScrollEvent.SCROLL, x, y, x, y, false, false, false, false, false, false,
                0, deltaY, 0, deltaY, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null));
    }
}
