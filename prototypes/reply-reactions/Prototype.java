// PROTOTYPE reply-reactions - throwaway code that answers one question about a user flow: see NOTES.md.
// Not part of the product: no tests, no JavaDoc, no polish. Started with `proto.py run reply-reactions`.

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.EventTarget;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.RadioButton;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Callback;
import javafx.util.StringConverter;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatView;
import org.karthu.fx.markdown.ContextMenuCallback;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.showcase.viewmodel.ChatShowcaseViewModel;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

public class Prototype extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    /** What happened, newest first: every action of the flow records itself here. */
    static final ObservableList<String> EVENTS = FXCollections.observableArrayList();

    /** The state the flow changes, in words, shown beside the component after every action. */
    static final StringProperty STATE = new SimpleStringProperty("nothing yet");

    static void record(String event) {
        EVENTS.add(0, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "  " + event);
        if (EVENTS.size() > 300) {
            EVENTS.remove(300, EVENTS.size());
        }
    }

    /** F1: the hover bar holds Reply and the three reactions; F2: Reply and a smiley that opens them. */
    static final ObjectProperty<HoverBar> HOVER_BAR = new SimpleObjectProperty<>(HoverBar.DIRECT);
    /** Several reactions per person and message, or one that a new one replaces. */
    static final BooleanProperty SEVERAL = new SimpleBooleanProperty(false);
    /** The reactions as emoji characters instead of the theme's icons. */
    static final BooleanProperty EMOJI = new SimpleBooleanProperty(false);

    static ChatShowcaseViewModel host;
    static Backend backend;
    static final List<Client> CLIENTS = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        host = new ChatShowcaseViewModel(Instant.now());
        ChatModel lenaModel = host.getModel();
        People.make(lenaModel, host.getOthers());
        // Before the views: the backend's listeners on Lena's rooms hear of a new message before the views do, so a
        // reply's quote is known when the view shows the message.
        backend = new Backend(lenaModel);

        // --- Lena's side: the showcase's chat with all her rooms, wired as ChatShowcaseController does. ---------
        ChatView lenaView = new ChatView(lenaModel);
        ChatList lenaList = new ChatList(lenaModel);
        lenaView.setOnSendSecret(host::sendSecret);
        lenaView.setOnLoadOlder(host::loadOlder);
        lenaView.setOnSendFiles(host::sendFiles);
        lenaView.setOnCancel(host::cancel);
        lenaView.setOnRetry(host::retry);
        lenaView.setOnDismiss(host::dismiss);
        lenaView.setOnSave(host::save);
        lenaView.setOnOpenFile(host::openFile);
        lenaView.setOnShowInFolder(host::showInFolder);
        lenaView.setOnDelete(message -> {
            host.delete(message);
            record("Lena deleted her message #" + message.getNumber());
        });
        lenaView.setOnOpenLink(host::openLink);
        lenaList.getNewRoomPersons().setAll(host.getOthers());
        lenaList.setOnNewRoom(host::createRoom);
        Timeline clock = new Timeline(new KeyFrame(javafx.util.Duration.millis(100),
                event -> host.advance(Duration.ofMillis(100))));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();

        // --- Anna's side: her own client with three of the same rooms. -----------------------------------------
        ChatModel annaModel = backend.annaModel();
        ChatView annaView = new ChatView(annaModel);
        annaView.setOnOpenLink(address -> record("Anna clicked a link: " + address));

        Client lena = new Client("Lena", lenaModel, lenaView);
        Client anna = new Client("Anna", annaModel, annaView);
        CLIENTS.add(lena);
        CLIENTS.add(anna);
        lenaView.setOnSend((room, markdown) -> {
            Long reply = lena.takeReply(room);
            backend.lenaWillSend(room.getId(), reply);
            record("Lena sends in " + room.getTitle() + (reply == null ? "" : ", as a reply to #" + reply));
            return host.send(room, markdown);
        });
        annaView.setOnSend((room, markdown) -> {
            Long reply = anna.takeReply(room);
            record("Anna sends in " + room.getTitle() + (reply == null ? "" : ", as a reply to #" + reply));
            CompletableFuture<Void> done = new CompletableFuture<>();
            PauseTransition sending = new PauseTransition(javafx.util.Duration.millis(500));
            sending.setOnFinished(event -> {
                backend.post(People.anna, room.getId(), new ChatContent.Text(markdown), reply);
                done.complete(null);
            });
            sending.play();
            return (CompletionStage<Void>) done;
        });
        lenaModel.setOpenRoom(backend.lenaRoom("anna"));
        annaModel.setOpenRoom(backend.annaRoom("anna"));

        BorderPane lenaScreen = new BorderPane();
        SplitPane lenaSplit = new SplitPane(lenaList, lenaView);
        lenaSplit.setDividerPositions(0.34);
        lenaScreen.setTop(screenTitle("Lena's screen", null));
        lenaScreen.setCenter(lenaSplit);

        ComboBox<ChatRoom> annaRooms = new ComboBox<>(annaModel.getRooms());
        annaRooms.setConverter(new StringConverter<>() {
            @Override
            public String toString(ChatRoom room) {
                return room == null ? "" : room.getTitle()
                        + (room.getUnreadCount() > 0 ? "  (" + room.getUnreadCount() + ")" : "");
            }

            @Override
            public ChatRoom fromString(String string) {
                return null;
            }
        });
        annaRooms.setFocusTraversable(false);
        annaRooms.setValue(annaModel.getOpenRoom());
        annaRooms.valueProperty().addListener((observable, before, now) -> {
            if (now != null && now != annaModel.getOpenRoom()) {
                now.setUnreadCount(0);
                annaModel.setOpenRoom(now);
                record("Anna opened " + now.getTitle());
            }
        });
        annaModel.openRoomProperty().addListener((observable, before, now) -> annaRooms.setValue(now));
        BorderPane annaScreen = new BorderPane(annaView);
        annaScreen.setTop(screenTitle("Anna's screen", annaRooms));

        SplitPane screens = new SplitPane(lenaScreen, annaScreen);
        screens.setDividerPositions(0.6);

        BorderPane window = new BorderPane(screens);
        VBox statePanel = Panel.make();
        window.setRight(statePanel);
        javafx.geometry.Rectangle2D free = javafx.stage.Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(window, Math.min(1600, free.getWidth()), Math.min(820, free.getHeight() - 40));
        ThemeManager.apply(scene);
        scene.getStylesheets().add(Path.of("prototype.css").toUri().toString());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case F12 -> window.setRight(window.getRight() == null ? statePanel : null);
                case F1 -> HOVER_BAR.set(HoverBar.DIRECT);
                case F2 -> HOVER_BAR.set(HoverBar.PICKER);
                default -> {
                }
            }
        });
        stage.setTitle("PROTOTYPE - reply-reactions");
        stage.setScene(scene);
        stage.setX(free.getMinX());
        stage.setY(free.getMinY());
        stage.show();

        lena.install();
        anna.install();
        HOVER_BAR.addListener((observable, before, now) -> {
            record("Hover bar: " + now.title);
            refreshAll();
        });
        SEVERAL.addListener((observable, before, now) -> record(now ? "Several reactions per person"
                : "One reaction per person: a new one replaces the old one"));
        EMOJI.addListener((observable, before, now) -> {
            record(now ? "Reactions as emoji characters" : "Reactions as the theme's icons");
            refreshAll();
        });
        Timeline tick = new Timeline(new KeyFrame(javafx.util.Duration.millis(300), event -> updateState()));
        tick.setCycleCount(Timeline.INDEFINITE);
        tick.play();
        record("Started: both in the direct conversation Lena - Anna");
    }

    private static HBox screenTitle(String text, Node extra) {
        Label title = new Label(text);
        title.getStyleClass().add("screen-title-text");
        HBox bar = new HBox(10, title);
        if (extra != null) {
            Region space = new Region();
            HBox.setHgrow(space, Priority.ALWAYS);
            bar.getChildren().addAll(space, new Label("Room:"), extra);
        }
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("screen-title");
        return bar;
    }

    /** Every client shows the backend's state anew: quotes, chips, hover bars, the reply bar. */
    static void refreshAll() {
        CLIENTS.forEach(Client::refresh);
        updateState();
    }

    static void updateState() {
        StringBuilder state = new StringBuilder();
        for (Client client : CLIENTS) {
            ChatRoom room = client.model.getOpenRoom();
            state.append(client.name).append(" in ").append(room == null ? "-" : room.getTitle()).append('\n');
            Long reply = room == null ? null : client.replyTo.get(room.getId());
            state.append("   reply waiting: ").append(reply == null ? "none"
                    : "#" + reply + " " + Backend.quoteOf(backend.find(client.model, room.getId(), reply)))
                    .append('\n');
        }
        ChatRoom room = CLIENTS.isEmpty() ? null : CLIENTS.get(0).model.getOpenRoom();
        if (room != null && !room.getMessages().isEmpty()) {
            ChatMessage last = room.getMessages().get(room.getMessages().size() - 1);
            Long reply = backend.replyOf(room.getId(), last.getNumber());
            state.append("Lena's room, last message #").append(last.getNumber()).append(" by ")
                    .append(last.getAuthor().getDisplayName()).append('\n');
            state.append("   replies to: ").append(reply == null ? "-" : "#" + reply).append('\n');
            state.append("   reactions: ").append(backend.describeReactions(room.getId(), last.getNumber()))
                    .append('\n');
        }
        state.append("Replies kept: ").append(backend.replyCount())
                .append(", messages with reactions: ").append(backend.reactedCount()).append('\n');
        state.append("Hover bar ").append(HOVER_BAR.get().key).append(", ")
                .append(SEVERAL.get() ? "several reactions per person" : "one reaction per person").append(", ")
                .append(EMOJI.get() ? "emoji" : "icons");
        STATE.set(state.toString());
    }
}

enum HoverBar {
    DIRECT("F1", "F1: Reply and the three reactions"),
    PICKER("F2", "F2: Reply and a smiley that opens the reactions");

    final String key;
    final String title;

    HoverBar(String key, String title) {
        this.key = key;
        this.title = title;
    }
}

enum Reaction {
    HEART("Heart", "❤️", BootstrapIcons.HEART_FILL, "proto-heart"),
    UP("Thumbs up", "👍", BootstrapIcons.HAND_THUMBS_UP_FILL, "proto-up"),
    DOWN("Thumbs down", "👎", BootstrapIcons.HAND_THUMBS_DOWN_FILL, "proto-down");

    final String title;
    final String emoji;
    final BootstrapIcons icon;
    final String styleClass;

    Reaction(String title, String emoji, BootstrapIcons icon, String styleClass) {
        this.title = title;
        this.emoji = emoji;
        this.icon = icon;
        this.styleClass = styleClass;
    }

    /** The reaction's sign, as an icon or an emoji as the panel says. */
    Node graphic() {
        if (Prototype.EMOJI.get()) {
            Label label = new Label(emoji);
            label.getStyleClass().addAll("proto-emoji", styleClass);
            return label;
        }
        FontIcon icon = FontIcon.of(this.icon);
        icon.getStyleClass().addAll("proto-reaction-icon", styleClass);
        return icon;
    }
}

/** The people of the sample, found by id, and two more members for the school's group. */
final class People {

    static ChatPerson lena;
    static ChatPerson anna;
    static ChatPerson ben;
    static ChatPerson carl;
    static ChatPerson dora;
    static ChatPerson frida;

    private People() {
    }

    static void make(ChatModel model, List<ChatPerson> others) {
        lena = model.getMe();
        anna = find(others, "anna");
        ben = find(others, "ben");
        carl = find(others, "carl");
        dora = find(others, "dora");
        frida = find(others, "frida");
        ChatRoom school = model.getRooms().stream().filter(room -> room.getId().equals("school")).findFirst()
                .orElseThrow();
        for (ChatPerson person : List.of(ben, carl)) {
            if (!school.getMembers().contains(person)) {
                school.getMembers().add(person);
            }
        }
    }

    private static ChatPerson find(List<ChatPerson> people, String id) {
        return people.stream().filter(person -> person.getId().equals(id)).findFirst().orElseThrow();
    }

    /** The theme's avatar colour of a person, as the library's ChatFormat.avatarColour picks it. */
    static int avatarColour(ChatPerson person) {
        return Math.floorMod(person.getId().hashCode(), 8) + 1;
    }
}

/**
 * The fake backend: Anna's copies of three of Lena's rooms, the messages that go from one to the other, and what the
 * product lacks: which message answers which, and who reacted how. Messages are known by room and number, the same
 * on both sides.
 */
final class Backend {

    private final ChatModel lenaModel;
    private final ChatModel annaModel = new ChatModel();
    private final Map<String, ChatRoom> annaRooms = new LinkedHashMap<>();
    /** room#number of a reply → number of the message it answers. */
    private final Map<String, Long> replies = new HashMap<>();
    /** room#number → reaction → who, in the order they reacted. */
    private final Map<String, EnumMap<Reaction, LinkedHashSet<ChatPerson>>> reactions = new HashMap<>();
    /** The reply Lena's next message in a room carries: her sends go through the showcase's host. */
    private final Map<String, Long> lenaPending = new HashMap<>();
    private boolean posting;

    Backend(ChatModel lenaModel) {
        this.lenaModel = lenaModel;
        annaModel.setMe(People.anna);
        annaModel.setShowMeOnline(true);
        mirror("anna", "Lena");
        mirror("school", "School parents");
        mirror("family", "Family");
        annaModel.getRooms().setAll(annaRooms.values());
    }

    static String key(String roomId, long number) {
        return roomId + "#" + number;
    }

    ChatModel annaModel() {
        return annaModel;
    }

    ChatRoom lenaRoom(String id) {
        return lenaModel.getRooms().stream().filter(room -> room.getId().equals(id)).findFirst().orElse(null);
    }

    ChatRoom annaRoom(String id) {
        return annaRooms.get(id);
    }

    ChatRoom roomOf(ChatModel model, String id) {
        return model == lenaModel ? lenaRoom(id) : annaRoom(id);
    }

    ChatMessage find(ChatModel model, String roomId, Long number) {
        ChatRoom room = roomOf(model, roomId);
        if (room == null || number == null) {
            return null;
        }
        for (ChatMessage message : room.getMessages()) {
            if (message.getNumber() == number) {
                return message;
            }
        }
        return null;
    }

    /** Anna's copy of one of Lena's rooms: same id, members and numbers, the texts of its messages; files left out. */
    private void mirror(String id, String title) {
        ChatRoom source = lenaRoom(id);
        ChatRoom copy = new ChatRoom(id, source.getKind(), title);
        copy.getMembers().setAll(source.getMembers());
        for (ChatMessage message : source.getMessages()) {
            copyInto(copy, message);
        }
        annaRooms.put(id, copy);
        // What arrives in Lena's room (her own sends through the showcase's host) arrives in Anna's copy too.
        source.getMessages().addListener((ListChangeListener<ChatMessage>) change -> {
            boolean any = false;
            while (change.next()) {
                if (posting || !change.wasAdded() || change.getTo() != change.getList().size()) {
                    continue;
                }
                for (ChatMessage message : change.getAddedSubList()) {
                    if (message.getAuthor() == People.lena) {
                        Long reply = lenaPending.remove(id);
                        if (reply != null) {
                            replies.put(key(id, message.getNumber()), reply);
                            Prototype.record("Server: #" + message.getNumber() + " by Lena in " + source.getTitle()
                                    + " answers #" + reply);
                        }
                    }
                    if (copyInto(copy, message) && annaModel.getOpenRoom() != copy) {
                        copy.setUnreadCount(copy.getUnreadCount() + 1);
                    }
                    any = true;
                }
            }
            if (any) {
                Platform.runLater(Prototype::refreshAll);
            }
        });
    }

    private boolean copyInto(ChatRoom copy, ChatMessage message) {
        if (message.getContent() == null) {
            return false;
        }
        ChatMessage mirrored = new ChatMessage(message.getNumber(), message.getAuthor(), message.getSentAt(),
                message.getContent());
        mirrored.deletedAtProperty().bind(message.deletedAtProperty());
        mirrored.deletedAtProperty().addListener(observable -> Platform.runLater(Prototype::refreshAll));
        copy.getMessages().add(mirrored);
        return true;
    }

    void lenaWillSend(String roomId, Long reply) {
        if (reply == null) {
            lenaPending.remove(roomId);
        } else {
            lenaPending.put(roomId, reply);
        }
    }

    /** A message from someone else than Lena's host: Anna's, or a simulated member's, maybe as a reply. */
    void post(ChatPerson author, String roomId, ChatContent content, Long reply) {
        ChatRoom lenaRoom = lenaRoom(roomId);
        List<ChatMessage> messages = lenaRoom.getMessages();
        long number = messages.isEmpty() ? 1 : messages.get(messages.size() - 1).getNumber() + 1;
        if (reply != null) {
            replies.put(key(roomId, number), reply);
            Prototype.record("Server: #" + number + " by " + author.getDisplayName() + " in " + lenaRoom.getTitle()
                    + " answers #" + reply);
        }
        posting = true;
        try {
            add(lenaRoom, lenaModel, author, content, number);
            ChatRoom annaRoom = annaRoom(roomId);
            if (annaRoom != null) {
                add(annaRoom, annaModel, author, content, number);
            }
        } finally {
            posting = false;
        }
        Prototype.refreshAll();
    }

    private void add(ChatRoom room, ChatModel model, ChatPerson author, ChatContent content, long number) {
        room.getMessages().add(new ChatMessage(number, author, Prototype.host.now(), content));
        if (model.getOpenRoom() != room && author != model.getMe()) {
            room.setUnreadCount(room.getUnreadCount() + 1);
        }
    }

    /** A person puts a reaction on a message, or takes it back when it is already theirs. */
    void react(ChatPerson who, String roomId, long number, Reaction reaction) {
        EnumMap<Reaction, LinkedHashSet<ChatPerson>> here = reactions.computeIfAbsent(key(roomId, number),
                each -> new EnumMap<>(Reaction.class));
        LinkedHashSet<ChatPerson> people = here.computeIfAbsent(reaction, each -> new LinkedHashSet<>());
        String where = "#" + number + " in " + title(roomId);
        if (people.remove(who)) {
            Prototype.record(who.getDisplayName() + " took back " + reaction.title + " on " + where);
        } else {
            List<String> replaced = new ArrayList<>();
            if (!Prototype.SEVERAL.get()) {
                here.forEach((other, set) -> {
                    if (other != reaction && set.remove(who)) {
                        replaced.add(other.title);
                    }
                });
            }
            people.add(who);
            Prototype.record(who.getDisplayName() + " put " + reaction.title + " on " + where
                    + (replaced.isEmpty() ? "" : " (in place of " + String.join(", ", replaced) + ")"));
        }
        here.values().removeIf(Set::isEmpty);
        if (here.isEmpty()) {
            reactions.remove(key(roomId, number));
        }
        Prototype.refreshAll();
    }

    Long replyOf(String roomId, long number) {
        return replies.get(key(roomId, number));
    }

    Map<Reaction, LinkedHashSet<ChatPerson>> reactionsOf(String roomId, long number) {
        EnumMap<Reaction, LinkedHashSet<ChatPerson>> here = reactions.get(key(roomId, number));
        return here == null ? Map.of() : here;
    }

    int replyCount() {
        return replies.size();
    }

    int reactedCount() {
        return reactions.size();
    }

    String describeReactions(String roomId, long number) {
        Map<Reaction, LinkedHashSet<ChatPerson>> here = reactionsOf(roomId, number);
        if (here.isEmpty()) {
            return "none";
        }
        return here.entrySet().stream().map(entry -> entry.getKey().title + " " + entry.getValue().stream()
                .map(ChatPerson::getDisplayName).collect(Collectors.joining(", ")))
                .collect(Collectors.joining("; "));
    }

    String title(String roomId) {
        ChatRoom room = lenaRoom(roomId);
        return room == null ? roomId : room.getTitle();
    }

    /** What a quote shows of a message: its first lines without Markdown; never a secret's value. */
    static String quoteOf(ChatMessage message) {
        if (message == null) {
            return "Message not loaded";
        }
        if (message.getDeletedAt() != null) {
            return "Message deleted";
        }
        if (!message.isReadable()) {
            return "Message not readable on this device";
        }
        String file = message.getFile() == null ? null : "📎 " + message.getFile().getName();
        return switch (message.getContent()) {
            case ChatContent.Secret secret -> "🔒 Secret" + (secret.label() == null || secret.label().isEmpty()
                    ? "" : ": " + plain(secret.label()));
            case ChatContent.Text text when !text.markdown().isBlank() -> (file == null ? "" : file + " · ")
                    + plain(text.markdown());
            case null, default -> file == null ? "" : file;
        };
    }

    /** Markdown as one plain line: no marks, links as their text, code fences out. */
    static String plain(String markdown) {
        String text = markdown.replaceAll("```[a-zA-Z]*", " ")
                .replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1")
                .replaceAll("(?m)^\\s*(#+|>|[-*+]|\\d+\\.)\\s+", "")
                .replaceAll("[*_`~]", "")
                .replaceAll("\\s+", " ")
                .trim();
        return text.length() > 160 ? text.substring(0, 160) + "…" : text;
    }
}

/** One reader's client: the reply that waits per room, the reply bar, and the decorated message cards. */
final class Client {

    private static final Pattern MESSAGE_ROW = Pattern.compile("^Message\\[message=ChatMessage\\[(-?\\d+), ");

    final String name;
    final ChatModel model;
    final ChatView view;
    final ChatPerson me;
    /** The reply that waits per room, as a draft does: the number of the message it answers. */
    final Map<String, Long> replyTo = new HashMap<>();
    ListView<?> list;
    TextArea inputText;
    ReplyBar bar;
    private final Map<StackPane, Deco> decos = new WeakHashMap<>();
    private final Set<Pane> boxes = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<MarkdownView> hookedTexts = Collections.newSetFromMap(new WeakHashMap<>());
    /** The message that flashes after a jump, room#number; null for none. */
    String flashing;
    private final PauseTransition flashEnd = new PauseTransition(javafx.util.Duration.millis(1600));

    Client(String name, ChatModel model, ChatView view) {
        this.name = name;
        this.model = model;
        this.view = view;
        this.me = model.getMe();
        flashEnd.setOnFinished(event -> {
            flashing = null;
            refresh();
        });
    }

    String roomId() {
        ChatRoom room = model.getOpenRoom();
        return room == null ? null : room.getId();
    }

    /** Hooks into the shown view: its list's cells, its context menu, its input. */
    void install() {
        list = (ListView<?>) view.lookup(".chat-messages");
        Node input = view.lookup(".chat-input");
        inputText = (TextArea) view.lookup(".chat-input-text");
        bar = new ReplyBar(this);
        VBox bottom = (VBox) input.getParent();
        bottom.getChildren().add(bottom.getChildren().indexOf(input), bar);
        inputText.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && !event.isConsumed() && replyTo.containsKey(roomId())) {
                event.consume();
                cancelReply("Escape");
            }
        });
        model.openRoomProperty().addListener(observable -> Platform.runLater(this::refresh));
        wrapCells();
        // After the view's own filter, which fills the menu for the message.
        list.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::menuRequested);
        refresh();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void wrapCells() {
        ListView raw = list;
        Callback original = raw.getCellFactory();
        raw.setCellFactory(new Callback() {
            @Override
            public Object call(Object listView) {
                ListCell<?> cell = (ListCell<?>) original.call(listView);
                hook(cell);
                return cell;
            }
        });
    }

    /** Watches a cell's box (older row, unread line, card) for the message card's bubble. */
    private void hook(ListCell<?> cell) {
        cell.graphicProperty().addListener((observable, before, now) -> {
            if (now instanceof Pane box) {
                if (boxes.add(box)) {
                    box.getChildren().addListener((ListChangeListener<Node>) change -> scan(cell, box));
                }
                scan(cell, box);
            }
        });
    }

    private void scan(ListCell<?> cell, Pane box) {
        for (Node child : box.getChildren()) {
            if (child instanceof Region card && card.getStyleClass().contains("chat-card")
                    && card.getClass().getSimpleName().equals("MessageCard")) {
                for (Node part : card.getChildrenUnmodifiable()) {
                    if (part instanceof StackPane bubble && bubble.getStyleClass().contains("chat-bubble")) {
                        Deco deco = decos.get(bubble);
                        if (deco == null) {
                            deco = new Deco(this, cell, card, bubble);
                            decos.put(bubble, deco);
                        }
                        deco.refresh();
                    }
                }
            }
        }
    }

    /** The number of the message a row of the list shows, null for another row. */
    static Long numberOf(Object row) {
        if (row == null) {
            return null;
        }
        Matcher matcher = MESSAGE_ROW.matcher(row.toString());
        return matcher.find() ? Long.parseLong(matcher.group(1)) : null;
    }

    void hookText(MarkdownView text, Deco deco) {
        if (!hookedTexts.add(text)) {
            return;
        }
        ContextMenuCallback original = text.getContextMenuCallback();
        text.setContextMenuCallback((items, place) -> {
            if (original != null) {
                original.contextMenuRequested(items, place);
            }
            Long number = deco.number;
            if (number != null && deco.replyable()) {
                items.addAll(0, entries(number, "text menu"));
            }
        });
    }

    /** Puts Reply and the reactions on top of the list's menu for a message. */
    private void menuRequested(ContextMenuEvent event) {
        ListCell<?> cell = cellAround(event.getTarget());
        Object row = cell != null ? cell.getItem()
                : event.isKeyboardTrigger() ? list.getFocusModel().getFocusedItem() : null;
        Long number = numberOf(row);
        ChatMessage message = Prototype.backend.find(model, roomId(), number);
        if (number == null || message == null || message.getDeletedAt() != null || !message.isReadable()) {
            return;
        }
        ContextMenu menu = list.getContextMenu();
        if (menu != null && !menu.getItems().isEmpty()) {
            menu.getItems().addAll(0, entries(number, event.isKeyboardTrigger() ? "menu key" : "context menu"));
        }
    }

    List<MenuItem> entries(long number, String from) {
        List<MenuItem> entries = new ArrayList<>();
        MenuItem reply = new MenuItem("Reply", FontIcon.of(BootstrapIcons.REPLY));
        reply.setOnAction(event -> startReply(number, from));
        entries.add(reply);
        Map<Reaction, LinkedHashSet<ChatPerson>> here = Prototype.backend.reactionsOf(roomId(), number);
        for (Reaction reaction : Reaction.values()) {
            boolean mine = here.getOrDefault(reaction, new LinkedHashSet<>()).contains(me);
            MenuItem item = new MenuItem(reaction.title + (mine ? "  ✓" : ""), reaction.graphic());
            item.setOnAction(event -> react(number, reaction, from));
            entries.add(item);
        }
        entries.add(new SeparatorMenuItem());
        return entries;
    }

    private static ListCell<?> cellAround(EventTarget target) {
        for (Node node = target instanceof Node start ? start : null; node != null; node = node.getParent()) {
            if (node instanceof ListCell<?> cell) {
                return cell;
            }
        }
        return null;
    }

    void startReply(long number, String from) {
        replyTo.put(roomId(), number);
        record(name + " starts a reply to #" + number + " (" + from + ")");
        bar.show();
        inputText.requestFocus();
        inputText.positionCaret(inputText.getLength());
        Prototype.updateState();
    }

    void cancelReply(String how) {
        Long number = replyTo.remove(roomId());
        record(name + " cancelled the reply to #" + number + " (" + how + "); the text stays");
        bar.show();
        Prototype.updateState();
    }

    /** The reply of the room the reader sends in, which goes with the message: the bar closes. */
    Long takeReply(ChatRoom room) {
        Long reply = replyTo.remove(room.getId());
        if (bar != null) {
            bar.show();
        }
        return reply;
    }

    void react(long number, Reaction reaction, String from) {
        record(name + " clicks " + reaction.title + " on #" + number + " (" + from + ")");
        Prototype.backend.react(me, roomId(), number, reaction);
    }

    /** Scrolls the list to a quoted message and lets it flash. */
    void jumpTo(long number) {
        ObservableList<?> items = list.getItems();
        for (int index = 0; index < items.size(); index++) {
            if (Long.valueOf(number).equals(numberOf(items.get(index)))) {
                list.scrollTo(Math.max(0, index - 1));
                list.getFocusModel().focus(index);
                flashing = Backend.key(roomId(), number);
                flashEnd.playFromStart();
                record(name + " clicked the quote: the list shows #" + number + " and lets it flash");
                refresh();
                return;
            }
        }
        record(name + " clicked the quote of #" + number + ": not loaded (older page), nothing happens");
    }

    void refresh() {
        boolean atEnd = atEnd();
        for (Deco deco : new ArrayList<>(decos.values())) {
            deco.box.update();
        }
        if (bar != null) {
            bar.show();
        }
        if (atEnd) {
            // A quote or a chip made a card higher: the list stays at the newest message, as it does for a new one.
            Platform.runLater(this::toEnd);
        }
    }

    private javafx.scene.control.skin.VirtualFlow<?> flow() {
        return list == null ? null : (javafx.scene.control.skin.VirtualFlow<?>) list.lookup(".virtual-flow");
    }

    /** Whether the list shows its last row, also in part. */
    private boolean atEnd() {
        javafx.scene.control.skin.VirtualFlow<?> flow = flow();
        if (flow == null || list.getItems().isEmpty()) {
            return false;
        }
        javafx.scene.control.IndexedCell<?> last = flow.getLastVisibleCell();
        return last != null && last.getIndex() == list.getItems().size() - 1
                && last.getLayoutY() + last.getHeight() <= flow.getHeight() + 2;
    }

    private void toEnd() {
        javafx.scene.control.skin.VirtualFlow<?> flow = flow();
        if (flow != null && !list.getItems().isEmpty()) {
            list.layout();
            flow.scrollTo(list.getItems().size() - 1);
        }
    }

    private static void record(String text) {
        Prototype.record(text);
    }
}

/** A message card's decoration: its bubble's content moved into a box with the quote, the chips and the hover bar. */
final class Deco {

    final Client client;
    final ListCell<?> cell;
    final Region card;
    final StackPane bubble;
    final BubbleBox box;
    Long number;
    boolean hovered;
    boolean pickerOpen;
    private boolean wrapping;

    Deco(Client client, ListCell<?> cell, Region card, StackPane bubble) {
        this.client = client;
        this.cell = cell;
        this.card = card;
        this.bubble = bubble;
        this.box = new BubbleBox(this);
        bubble.getChildren().addListener((ListChangeListener<Node>) change -> {
            if (!wrapping) {
                refresh();
            }
        });
        card.addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            hovered = true;
            box.showToolbar();
        });
        card.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            hovered = false;
            box.showToolbar();
        });
    }

    ChatMessage message() {
        return number == null ? null : Prototype.backend.find(client.model, client.roomId(), number);
    }

    boolean replyable() {
        ChatMessage message = message();
        return message != null && message.getDeletedAt() == null && message.isReadable();
    }

    /** The card shows a message, maybe another one: its content goes into the box, the box shows the state. */
    void refresh() {
        number = cell.isEmpty() ? null : Client.numberOf(cell.getItem());
        if (number != null && bubble.getChildren().size() == 1 && bubble.getChildren().get(0) != box) {
            wrapping = true;
            try {
                Node content = bubble.getChildren().get(0);
                box.setContent(content);
                bubble.getChildren().setAll(box);
            } finally {
                wrapping = false;
            }
        }
        if (box.lookup(".chat-text") instanceof MarkdownView text) {
            client.hookText(text, this);
        }
        box.update();
    }
}

/** The bubble's content between the quote above it and the chips below it, and the hover bar beside the bubble. */
final class BubbleBox extends VBox {

    private static final double GAP = 6;

    final Deco deco;
    final Quote quote = new Quote();
    final HBox chips = new HBox(4);
    final HBox toolbar = new HBox(1);
    private Node content;

    BubbleBox(Deco deco) {
        this.deco = deco;
        getStyleClass().add("proto-bubble-box");
        setFillWidth(true);
        quote.managedProperty().bind(quote.visibleProperty());
        quote.setVisible(false);
        quote.setOnMouseClicked(event -> {
            Long target = quote.target;
            if (target != null) {
                deco.client.jumpTo(target);
            }
        });
        VBox.setMargin(quote, new Insets(8, 8, 0, 8));
        chips.getStyleClass().add("proto-chips");
        chips.managedProperty().bind(chips.visibleProperty());
        chips.setVisible(false);
        VBox.setMargin(chips, new Insets(0, 8, 7, 8));
        toolbar.getStyleClass().add("proto-toolbar");
        toolbar.setManaged(false);
        toolbar.setVisible(false);
        getChildren().setAll(quote, chips, toolbar);
    }

    void setContent(Node node) {
        if (content != null && content.getParent() == this) {
            getChildren().remove(content);
        }
        content = node;
        getChildren().add(1, node);
    }

    /** Shows the backend's state of the card's message: the quote, the chips, the bar. */
    void update() {
        Client client = deco.client;
        String roomId = client.roomId();
        Long number = deco.number;
        boolean shown = number != null && deco.replyable();
        Long target = shown ? Prototype.backend.replyOf(roomId, number) : null;
        if (target != null) {
            quote.show(Prototype.backend.find(client.model, roomId, target), target);
        }
        quote.setVisible(target != null);
        Map<Reaction, LinkedHashSet<ChatPerson>> here = shown ? Prototype.backend.reactionsOf(roomId, number)
                : Map.of();
        chips.getChildren().clear();
        here.forEach((reaction, people) -> chips.getChildren().add(chip(reaction, people)));
        chips.setVisible(!here.isEmpty());
        buildToolbar();
        showToolbar();
        boolean flash = number != null && Backend.key(roomId, number).equals(client.flashing);
        if (flash && !deco.bubble.getStyleClass().contains("proto-flash")) {
            deco.bubble.getStyleClass().add("proto-flash");
        } else if (!flash) {
            deco.bubble.getStyleClass().remove("proto-flash");
        }
        requestLayout();
    }

    private Node chip(Reaction reaction, Set<ChatPerson> people) {
        Client client = deco.client;
        boolean mine = people.contains(client.me);
        Button chip = new Button(String.valueOf(people.size()), reaction.graphic());
        chip.getStyleClass().add("proto-chip");
        if (mine) {
            chip.getStyleClass().add("proto-chip-mine");
        }
        chip.setFocusTraversable(false);
        String names = people.stream().map(person -> person == client.me ? "You" : person.getDisplayName())
                .collect(Collectors.joining(", "));
        chip.setTooltip(new Tooltip(reaction.title + ": " + names
                + (mine ? "\nClick to take yours back" : "\nClick to add yours")));
        long number = deco.number;
        chip.setOnAction(event -> client.react(number, reaction, "chip"));
        return chip;
    }

    private void buildToolbar() {
        toolbar.getChildren().clear();
        Long number = deco.number;
        if (number == null) {
            return;
        }
        Client client = deco.client;
        Button reply = barButton(FontIcon.of(BootstrapIcons.REPLY), "Reply");
        reply.setOnAction(event -> client.startReply(number, "hover bar"));
        toolbar.getChildren().add(reply);
        Map<Reaction, LinkedHashSet<ChatPerson>> here = Prototype.backend.reactionsOf(client.roomId(), number);
        if (Prototype.HOVER_BAR.get() == HoverBar.DIRECT) {
            for (Reaction reaction : Reaction.values()) {
                toolbar.getChildren().add(reactionButton(reaction, here, "hover bar"));
            }
        } else {
            Button smiley = barButton(FontIcon.of(BootstrapIcons.EMOJI_SMILE), "React");
            smiley.setOnAction(event -> {
                HBox three = new HBox(2);
                ContextMenu picker = new ContextMenu();
                for (Reaction reaction : Reaction.values()) {
                    Button button = reactionButton(reaction, here, "picker");
                    button.addEventHandler(javafx.event.ActionEvent.ACTION, done -> picker.hide());
                    three.getChildren().add(button);
                }
                CustomMenuItem item = new CustomMenuItem(three, false);
                picker.getItems().add(item);
                picker.getStyleClass().add("proto-picker");
                // The bar stays while the picker is open: the pointer leaves the card for the picker.
                deco.pickerOpen = true;
                picker.setOnHidden(hidden -> {
                    deco.pickerOpen = false;
                    showToolbar();
                });
                picker.show(smiley, javafx.geometry.Side.TOP, 0, -4);
                Prototype.record(client.name + " opened the reactions of #" + number);
            });
            toolbar.getChildren().add(smiley);
        }
    }

    private Button reactionButton(Reaction reaction, Map<Reaction, LinkedHashSet<ChatPerson>> here, String from) {
        Client client = deco.client;
        long number = deco.number;
        Button button = barButton(reaction.graphic(), reaction.title);
        if (here.getOrDefault(reaction, new LinkedHashSet<>()).contains(client.me)) {
            button.getStyleClass().add("proto-bar-mine");
        }
        button.setOnAction(event -> client.react(number, reaction, from));
        return button;
    }

    private static Button barButton(Node graphic, String tip) {
        Button button = new Button(null, graphic);
        button.getStyleClass().add("proto-bar-button");
        button.setFocusTraversable(false);
        button.setTooltip(new Tooltip(tip));
        return button;
    }

    void showToolbar() {
        boolean show = (deco.hovered || deco.pickerOpen) && deco.number != null && deco.replyable() && !toolbar.getChildren().isEmpty();
        toolbar.setVisible(show);
        if (show) {
            requestLayout();
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (!toolbar.isVisible() || !(getParent() instanceof Region bubble)
                || !(bubble.getParent() instanceof Region card)) {
            return;
        }
        toolbar.autosize();
        double width = toolbar.getWidth();
        double height = toolbar.getHeight();
        double bubbleX = bubble.getLayoutX();
        double bubbleY = bubble.getLayoutY();
        double bubbleWidth = bubble.getWidth();
        double bubbleHeight = bubble.getHeight();
        boolean own = card.getPseudoClassStates().stream().anyMatch(state -> state.getPseudoClassName().equals("own"));
        double x;
        double y = bubbleY + Math.max(0, (Math.min(bubbleHeight, 32) - height) / 2);
        if (!own) {
            x = bubbleX + bubbleWidth + GAP;
            if (x + width > card.getWidth() - 2) {
                // No room beside the bubble: above its top corner towards the middle.
                x = bubbleX + bubbleWidth - width - GAP;
                y = bubbleY - height + 4;
            }
        } else {
            double trash = 0;
            for (Node node : card.getChildrenUnmodifiable()) {
                if (node.getStyleClass().contains("chat-delete-button")) {
                    trash = node.prefWidth(-1) + 4;
                }
            }
            x = bubbleX - GAP - trash - width;
            if (x < 2) {
                x = bubbleX + GAP;
                y = bubbleY - height + 4;
            }
        }
        toolbar.relocate(x - bubbleX - getLayoutX(), y - bubbleY - getLayoutY());
    }
}

/** The quote of the message a reply answers: a bar in its author's colour, the name, up to two lines of it. */
final class Quote extends HBox {

    private static final double MOST_WIDTH = 340;

    final Region stripe = new Region();
    final Label name = new Label();
    final Label text = new Label();
    Long target;

    Quote() {
        getStyleClass().add("proto-quote");
        stripe.getStyleClass().add("proto-quote-stripe");
        stripe.setMinWidth(3);
        stripe.setPrefWidth(3);
        stripe.setMaxWidth(3);
        name.getStyleClass().add("proto-quote-name");
        text.getStyleClass().add("proto-quote-text");
        text.setWrapText(true);
        text.setTextOverrun(OverrunStyle.ELLIPSIS);
        text.setMaxHeight(34);
        VBox texts = new VBox(1, name, text);
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);
        getChildren().setAll(stripe, texts);
        setCursor(Cursor.HAND);
        Tooltip.install(this, new Tooltip("Show the message"));
    }

    void show(ChatMessage message, long number) {
        target = number;
        stripe.getStyleClass().removeIf(style -> style.startsWith("proto-avatar-"));
        name.getStyleClass().removeIf(style -> style.startsWith("proto-avatar-"));
        if (message == null) {
            name.setText("#" + number);
            text.setText("Message not loaded");
            return;
        }
        String colour = "proto-avatar-" + People.avatarColour(message.getAuthor());
        stripe.getStyleClass().add(colour);
        name.setText(message.getAuthor().getDisplayName());
        text.setText(Backend.quoteOf(message));
    }

    @Override
    protected double computePrefWidth(double height) {
        return Math.min(super.computePrefWidth(height), MOST_WIDTH);
    }
}

/** The bar above the input while a reply waits: what it answers, and ✕. */
final class ReplyBar extends HBox {

    private final Client client;
    private final Label title = new Label();
    private final Label text = new Label();

    ReplyBar(Client client) {
        super(8);
        this.client = client;
        getStyleClass().add("proto-reply-bar");
        setAlignment(Pos.CENTER_LEFT);
        FontIcon icon = FontIcon.of(BootstrapIcons.REPLY);
        icon.getStyleClass().add("proto-reply-bar-icon");
        title.getStyleClass().add("proto-reply-bar-title");
        text.getStyleClass().add("proto-reply-bar-text");
        text.setTextOverrun(OverrunStyle.ELLIPSIS);
        VBox texts = new VBox(1, title, text);
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);
        Button close = new Button(null, FontIcon.of(BootstrapIcons.X));
        close.getStyleClass().add("proto-bar-button");
        close.setFocusTraversable(false);
        close.setTooltip(new Tooltip("Cancel the reply (Escape)"));
        close.setOnAction(event -> client.cancelReply("✕"));
        getChildren().setAll(icon, texts, close);
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    void show() {
        String roomId = client.roomId();
        Long number = roomId == null ? null : client.replyTo.get(roomId);
        setVisible(number != null);
        if (number != null) {
            ChatMessage message = Prototype.backend.find(client.model, roomId, number);
            title.setText("Reply to " + (message == null ? "#" + number
                    : message.getAuthor() == client.me ? "yourself" : message.getAuthor().getDisplayName()));
            text.setText(Backend.quoteOf(message));
        }
    }
}

/** The panel on the right: the state, the switches, what the others do, and what happened. */
final class Panel {

    private Panel() {
    }

    static VBox make() {
        Label state = new Label();
        state.textProperty().bind(Prototype.STATE);
        state.setWrapText(true);
        state.getStyleClass().add("proto-state");
        state.setMinHeight(Region.USE_PREF_SIZE);

        ToggleGroup bars = new ToggleGroup();
        RadioButton direct = new RadioButton(HoverBar.DIRECT.title);
        RadioButton picker = new RadioButton(HoverBar.PICKER.title);
        direct.setToggleGroup(bars);
        picker.setToggleGroup(bars);
        direct.setSelected(true);
        direct.setOnAction(event -> Prototype.HOVER_BAR.set(HoverBar.DIRECT));
        picker.setOnAction(event -> Prototype.HOVER_BAR.set(HoverBar.PICKER));
        Prototype.HOVER_BAR.addListener((observable, before, now) -> (now == HoverBar.DIRECT ? direct : picker)
                .setSelected(true));
        CheckBox several = new CheckBox("Several reactions per person");
        several.selectedProperty().bindBidirectional(Prototype.SEVERAL);
        CheckBox emoji = new CheckBox("Emoji characters instead of icons");
        emoji.selectedProperty().bindBidirectional(Prototype.EMOJI);

        Button othersReact = new Button("Ben, Carl, Dora react to the last message");
        othersReact.setOnAction(event -> othersReact());
        Button doraReplies = new Button("A member replies to Lena's last message");
        doraReplies.setOnAction(event -> memberReplies());
        for (Button button : List.of(othersReact, doraReplies)) {
            button.setMaxWidth(Double.MAX_VALUE);
            button.setFocusTraversable(false);
        }
        for (Node node : List.of(direct, picker, several, emoji)) {
            node.setFocusTraversable(false);
        }

        ListView<String> events = new ListView<>(Prototype.EVENTS);
        events.setFocusTraversable(false);
        events.setCellFactory(list -> new ListCell<>() {
            {
                setWrapText(true);
                prefWidthProperty().bind(list.widthProperty().subtract(18));
                setMaxWidth(USE_PREF_SIZE);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
        VBox.setVgrow(events, Priority.ALWAYS);
        VBox panel = new VBox(8, heading("STATE (F12 hides)"), state, heading("VARIANTS"), direct, picker, several,
                emoji, heading("THE OTHERS (in Lena's open room)"), othersReact, doraReplies,
                heading("WHAT HAPPENED"), events);
        panel.setPadding(new Insets(12));
        panel.setPrefWidth(330);
        panel.setMinWidth(330);
        panel.getStyleClass().add("proto-panel");
        return panel;
    }

    private static Label heading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("proto-heading");
        return label;
    }

    /** The others in Lena's open room put reactions on its last message: Ben ❤, Carl 👍, Dora ❤. */
    private static void othersReact() {
        ChatRoom room = Prototype.CLIENTS.get(0).model.getOpenRoom();
        if (room == null || room.getMessages().isEmpty()) {
            return;
        }
        ChatMessage last = room.getMessages().get(room.getMessages().size() - 1);
        List<ChatPerson> others = room.getMembers().stream()
                .filter(person -> person == People.ben || person == People.carl || person == People.dora).toList();
        if (others.isEmpty()) {
            Prototype.record("Nobody but Lena and Anna is in " + room.getTitle());
            return;
        }
        Reaction[] reactions = {Reaction.HEART, Reaction.UP, Reaction.HEART};
        for (int index = 0; index < others.size(); index++) {
            ChatPerson person = others.get(index);
            Reaction reaction = reactions[index % reactions.length];
            if (!Prototype.backend.reactionsOf(room.getId(), last.getNumber())
                    .getOrDefault(reaction, new LinkedHashSet<>()).contains(person)) {
                Prototype.backend.react(person, room.getId(), last.getNumber(), reaction);
            }
        }
    }

    /** Dora (or Anna in a direct conversation) answers Lena's last message in Lena's open room. */
    private static void memberReplies() {
        ChatRoom room = Prototype.CLIENTS.get(0).model.getOpenRoom();
        if (room == null) {
            return;
        }
        ChatMessage lenas = null;
        for (ChatMessage message : room.getMessages()) {
            if (message.getAuthor() == People.lena && message.getContent() != null) {
                lenas = message;
            }
        }
        if (lenas == null) {
            Prototype.record("Lena has no message in " + room.getTitle());
            return;
        }
        ChatPerson author = room.getMembers().contains(People.dora) ? People.dora : People.anna;
        Prototype.backend.post(author, room.getId(), new ChatContent.Text("Good point. I'll bring it on Thursday."),
                lenas.getNumber());
    }
}
