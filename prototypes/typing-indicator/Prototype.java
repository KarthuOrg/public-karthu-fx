// PROTOTYPE typing-indicator - throwaway code that answers one question about a user flow: see NOTES.md.
// Not part of the product: no tests, no JavaDoc, no polish. Started with `proto.py run typing-indicator`.

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.stream.Collectors;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatView;
import org.karthu.fx.showcase.viewmodel.ChatShowcaseViewModel;
import org.karthu.fx.theme.ThemeManager;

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

    static final ObjectProperty<Variant> VARIANT = new SimpleObjectProperty<>(Variant.CHOSEN);
    static final ObjectProperty<Receivers> RECEIVERS = new SimpleObjectProperty<>(Receivers.ROOM_OPEN);

    static final javafx.beans.property.BooleanProperty SHOW_KEEPALIVES =
            new javafx.beans.property.SimpleBooleanProperty(false);
    static int keepalives;

    static ChatShowcaseViewModel host;
    static Backend backend;

    @Override
    public void start(Stage stage) {
        // --- Lena's side: the showcase's chat with all her rooms, wired as ChatShowcaseController does. ---------
        host = new ChatShowcaseViewModel(Instant.now());
        ChatModel lenaModel = host.getModel();
        People.make(lenaModel, host.getOthers());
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
        lenaView.setOnDelete(host::delete);
        lenaView.setOnOpenLink(host::openLink);
        lenaList.getNewRoomPersons().setAll(host.getOthers());
        lenaList.setOnNewRoom(host::createRoom);
        Timeline clock = new Timeline(new KeyFrame(javafx.util.Duration.millis(100),
                event -> host.advance(Duration.ofMillis(100))));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();

        // --- Anna's side: her own client with three of the same rooms. -----------------------------------------
        backend = new Backend(lenaModel);
        ChatModel annaModel = backend.annaModel();
        ChatView annaView = new ChatView(annaModel);
        annaView.setOnOpenLink(address -> record("Anna clicked a link: " + address));

        Client lena = new Client("Lena", lenaModel, lenaView, lenaList);
        Client anna = new Client("Anna", annaModel, annaView, null);
        backend.clients.add(lena);
        backend.clients.add(anna);
        lenaView.setOnSend((room, markdown) -> {
            lena.sent(room);
            return host.send(room, markdown);
        });
        annaView.setOnSend((room, markdown) -> {
            anna.sent(room);
            CompletableFuture<Void> done = new CompletableFuture<>();
            PauseTransition sending = new PauseTransition(javafx.util.Duration.millis(500));
            sending.setOnFinished(event -> {
                backend.post(People.anna, room.getId(), new ChatContent.Text(markdown));
                done.complete(null);
            });
            sending.play();
            return (CompletionStage<Void>) done;
        });
        lenaModel.setOpenRoom(backend.lenaRoom("school"));
        annaModel.setOpenRoom(backend.annaRoom("school"));

        BorderPane lenaScreen = new BorderPane();
        SplitPane lenaSplit = new SplitPane(lenaList, lenaView);
        lenaSplit.setDividerPositions(0.36);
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
        // As big as the screen's free area allows, the window manager's title bar left room.
        javafx.geometry.Rectangle2D free = javafx.stage.Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(window, Math.min(1600, free.getWidth()), Math.min(780, free.getHeight() - 40));
        ThemeManager.apply(scene);
        scene.getStylesheets().add(Path.of("prototype.css").toUri().toString());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case F12 -> window.setRight(window.getRight() == null ? statePanel : null);
                case F1 -> VARIANT.set(Variant.LINE);
                case F2 -> VARIANT.set(Variant.HEADER);
                case F3 -> VARIANT.set(Variant.BUBBLE);
                case F4 -> VARIANT.set(Variant.CHOSEN);
                default -> {
                }
            }
        });
        stage.setTitle("PROTOTYPE - typing-indicator");
        stage.setScene(scene);
        stage.setX(free.getMinX());
        stage.setY(free.getMinY());
        stage.show();

        lena.install();
        anna.install();
        VARIANT.addListener((observable, before, now) -> {
            record("Variant " + now.title);
            backend.clients.forEach(Client::refresh);
        });
        RECEIVERS.addListener((observable, before, now) -> record("Receivers: " + now.title));
        Timeline tick = new Timeline(new KeyFrame(javafx.util.Duration.millis(200), event -> {
            backend.tick();
            backend.clients.forEach(Client::tick);
            updateState();
        }));
        tick.setCycleCount(Timeline.INDEFINITE);
        tick.play();
        record("Started: both in School parents, variant " + VARIANT.get().key + ", receivers "
                + RECEIVERS.get().title);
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

    static void updateState() {
        StringBuilder state = new StringBuilder();
        for (Client client : backend.clients) {
            state.append(client.name).append(": ").append(client.describeSending()).append('\n');
            state.append("   sees: ").append(client.describeSeeing()).append('\n');
        }
        state.append("Server: ").append(backend.describe()).append('\n');
        state.append("Keepalives sent (not in the log): ").append(keepalives);
        STATE.set(state.toString());
    }
}

enum Variant {
    LINE("A", "A: a line under the input"),
    HEADER("B", "B: in the header, under the title"),
    BUBBLE("C", "C: a bubble at the end of the conversation"),
    CHOSEN("C+B", "Chosen: the bubble (C) in groups, the header (B) in direct conversations");

    final String key;
    final String title;

    Variant(String key, String title) {
        this.key = key;
        this.title = title;
    }
}

enum Receivers {
    ROOM_OPEN("only who has the room open"),
    ONLINE("every online member (list rows too)");

    final String title;

    Receivers(String title) {
        this.title = title;
    }
}

/** The people: the sample's, and more parents for the school's group, so that it is as big as a real one. */
final class People {

    static ChatPerson lena;
    static ChatPerson anna;
    static ChatPerson ben;
    static ChatPerson carl;
    static ChatPerson dora;
    static ChatPerson emil;
    static ChatPerson frida;
    static final List<ChatPerson> EXTRA = new ArrayList<>();
    /** The ones the panel lets type. */
    static final List<ChatPerson> SIMULATED = new ArrayList<>();

    private People() {
    }

    static void make(ChatModel model, List<ChatPerson> others) {
        lena = model.getMe();
        anna = find(others, "anna");
        ben = find(others, "ben");
        carl = find(others, "carl");
        dora = find(others, "dora");
        emil = find(others, "emil");
        frida = find(others, "frida");
        carl.setOnline(true);
        String[][] extra = {{"gregor", "Gregor", "on"}, {"hanna", "Hanna", "off"}, {"ivo", "Ivo", "on"},
            {"jana", "Jana", "on"}, {"karim", "Karim", "off"}};
        for (String[] each : extra) {
            ChatPerson person = new ChatPerson(each[0], each[1]);
            person.setOnline("on".equals(each[2]));
            EXTRA.add(person);
        }
        SIMULATED.addAll(List.of(dora, ben, carl, EXTRA.get(0), EXTRA.get(3)));
        ChatRoom school = model.getRooms().stream().filter(room -> room.getId().equals("school")).findFirst()
                .orElseThrow();
        school.getMembers().addAll(ben, carl, emil);
        school.getMembers().addAll(EXTRA);
    }

    private static ChatPerson find(List<ChatPerson> people, String id) {
        return people.stream().filter(person -> person.getId().equals(id)).findFirst().orElseThrow();
    }

    static Color colorOf(ChatPerson person) {
        if (person.getColor() != null) {
            return person.getColor();
        }
        Color[] palette = {Color.web("#5B8DEF"), Color.web("#E0795A"), Color.web("#4FB286"), Color.web("#B07CD8"),
            Color.web("#D9A441"), Color.web("#4AA3B5"), Color.web("#D46A8C")};
        return palette[Math.floorMod(person.getId().hashCode(), palette.length)];
    }

    static String initials(ChatPerson person) {
        String name = person.getDisplayName();
        return name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
    }
}

/**
 * The fake backend: the rooms of both clients, the messages that go from one to the other, and the broadcast of who
 * is typing. It keeps who types per room, as a server would, to tell a client that opens a room.
 */
final class Backend {

    static final long KEEPALIVE_MS = 3000;
    static final long IDLE_MS = 5000;
    static final long EXPIRE_MS = 6000;

    final List<Client> clients = new ArrayList<>();
    private final ChatModel lenaModel;
    private final ChatModel annaModel = new ChatModel();
    private final Map<String, ChatRoom> annaRooms = new LinkedHashMap<>();
    /** Who types where, as the server knows it, with the time it forgets them. */
    private final Map<String, LinkedHashMap<ChatPerson, Long>> typing = new HashMap<>();
    private boolean posting;

    Backend(ChatModel lenaModel) {
        this.lenaModel = lenaModel;
        annaModel.setMe(People.anna);
        annaModel.setShowMeOnline(true);
        mirror("school", "School parents");
        mirror("family", "Family");
        mirror("anna", "Lena");
        annaModel.getRooms().setAll(annaRooms.values());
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

    /** Anna's copy of one of Lena's rooms: same id and members, the texts of its messages; files left out. */
    private void mirror(String id, String title) {
        ChatRoom source = lenaRoom(id);
        ChatRoom copy = new ChatRoom(id, source.getKind(), title);
        copy.getMembers().setAll(source.getMembers());
        for (ChatMessage message : source.getMessages()) {
            if (message.getContent() != null) {
                copy.getMessages().add(new ChatMessage(message.getNumber(), message.getAuthor(),
                        message.getSentAt(), message.getContent()));
            }
        }
        annaRooms.put(id, copy);
        // What arrives in Lena's room (her own sends through the showcase's host) arrives in Anna's copy too.
        source.getMessages().addListener((ListChangeListener<ChatMessage>) change -> {
            while (change.next()) {
                if (posting || !change.wasAdded() || change.getTo() != change.getList().size()) {
                    continue;
                }
                for (ChatMessage message : change.getAddedSubList()) {
                    if (message.getContent() != null) {
                        add(copy, annaModel, message.getAuthor(), message.getContent());
                        arrived(message.getAuthor(), id);
                    }
                }
            }
        });
    }

    /** A message from someone else than Lena's host: Anna's, or a simulated member's. */
    void post(ChatPerson author, String roomId, ChatContent content) {
        posting = true;
        try {
            ChatRoom lenaRoom = lenaRoom(roomId);
            if (lenaRoom != null) {
                add(lenaRoom, lenaModel, author, content);
            }
            ChatRoom annaRoom = annaRoom(roomId);
            if (annaRoom != null) {
                add(annaRoom, annaModel, author, content);
            }
        } finally {
            posting = false;
        }
        arrived(author, roomId);
    }

    private void add(ChatRoom room, ChatModel model, ChatPerson author, ChatContent content) {
        List<ChatMessage> messages = room.getMessages();
        long number = messages.isEmpty() ? 1 : messages.get(messages.size() - 1).getNumber() + 1;
        room.getMessages().add(new ChatMessage(number, author, Prototype.host.now(), content));
        if (model.getOpenRoom() != room && author != model.getMe()) {
            room.setUnreadCount(room.getUnreadCount() + 1);
        }
    }

    /** A message ends its author's typing in that room, on the server and at every client, at the same moment. */
    private void arrived(ChatPerson author, String roomId) {
        LinkedHashMap<ChatPerson, Long> here = typing.get(roomId);
        boolean was = here != null && here.remove(author) != null;
        for (Client client : clients) {
            ChatRoom room = roomOf(client.model, roomId);
            if (room != null && client.me != author) {
                client.receive(room, author, false, 0);
            }
        }
        if (was) {
            Prototype.record(author.getDisplayName() + "'s message arrived in " + title(roomId)
                    + ": it ends the hint");
        }
    }

    /** What a client (or a simulated member) sends: typing, again while typing, or stopped. */
    void typing(ChatPerson who, String roomId, boolean on, String why) {
        LinkedHashMap<ChatPerson, Long> here = typing.computeIfAbsent(roomId, id -> new LinkedHashMap<>());
        long until = System.currentTimeMillis() + Backend.EXPIRE_MS;
        if (on) {
            here.put(who, until);
        } else {
            here.remove(who);
        }
        List<String> reached = new ArrayList<>();
        List<String> passed = new ArrayList<>();
        for (Client client : clients) {
            if (client.me == who) {
                continue;
            }
            ChatRoom room = roomOf(client.model, roomId);
            if (room == null) {
                continue;
            }
            boolean open = client.model.getOpenRoom() == room;
            // A connected client receives also while its reader shows as offline: that switch is about sending.
            boolean gets = open || Prototype.RECEIVERS.get() == Receivers.ONLINE;
            if (gets || !on) {
                client.receive(room, who, on, until);
                if (gets) {
                    reached.add(client.name + (open ? "" : " (list)"));
                }
            } else {
                passed.add(client.name);
            }
        }
        ChatRoom room = lenaRoom(roomId);
        long othersOnline = room == null ? 0 : room.getMembers().stream()
                .filter(person -> person != who && person != People.lena && person != People.anna)
                .filter(ChatPerson::isOnline).count();
        String what = on ? why : "stopped (" + why + ")";
        if (on && why.startsWith("still") && !Prototype.SHOW_KEEPALIVES.get()) {
            Prototype.keepalives++;
            return;
        }
        Prototype.record(who.getDisplayName() + " " + what + " in " + title(roomId) + " → "
                + (reached.isEmpty() ? "none of the two screens" : String.join(", ", reached))
                + (passed.isEmpty() ? "" : "; not to " + String.join(", ", passed) + " (another room open)")
                + (othersOnline > 0 ? " + " + othersOnline + " other members online" : ""));
    }

    /** A client opened a room: the server tells it who types there now. */
    void opened(Client client, ChatRoom room) {
        if (room == null) {
            return;
        }
        LinkedHashMap<ChatPerson, Long> here = typing.get(room.getId());
        if (here == null || here.isEmpty()) {
            return;
        }
        List<String> names = new ArrayList<>();
        here.forEach((person, until) -> {
            if (person != client.me) {
                client.receive(room, person, true, until);
                names.add(person.getDisplayName());
            }
        });
        if (!names.isEmpty()) {
            Prototype.record(client.name + " opened " + room.getTitle() + ": the server tells who types there: "
                    + String.join(", ", names));
        }
    }

    void tick() {
        long now = System.currentTimeMillis();
        typing.values().forEach(here -> here.values().removeIf(until -> until < now));
    }

    String title(String roomId) {
        ChatRoom room = lenaRoom(roomId);
        return room == null ? roomId : room.getTitle();
    }

    String describe() {
        String text = typing.entrySet().stream().filter(entry -> !entry.getValue().isEmpty())
                .map(entry -> title(entry.getKey()) + ": " + entry.getValue().keySet().stream()
                        .map(ChatPerson::getDisplayName).collect(Collectors.joining(", ")))
                .collect(Collectors.joining(" | "));
        return text.isEmpty() ? "nobody types" : text;
    }
}

/** One reader's client: sends the reader's typing, and shows who else types, as the variant puts it. */
final class Client {

    final String name;
    final ChatModel model;
    final ChatView view;
    final ChatList list;
    final ChatPerson me;

    // Sending
    private ChatRoom typingIn;
    private long lastSent;
    private final PauseTransition idle = new PauseTransition(javafx.util.Duration.millis(Backend.IDLE_MS));
    private String blockedWhy;
    /** The room the input's text belongs to. */
    private ChatRoom textRoom;

    // Receiving: who types in which room, with the time this client forgets them.
    private final Map<ChatRoom, LinkedHashMap<ChatPerson, Long>> typers = new HashMap<>();

    // The indicator's three places.
    private final HBox line = new HBox(6);
    private final Label lineText = new Label();
    private final Dots lineDots = new Dots();
    private final HBox headerBox = new HBox(6);
    private final Label headerText = new Label();
    private final Dots headerDots = new Dots();
    private final HBox bubbleRow = new HBox(8);
    private final HBox bubbleAvatars = new HBox(-6);
    private final Label bubbleText = new Label();
    private Node subtitle;
    private Node members;
    private boolean headerTaken;
    private boolean subtitleWas;
    private boolean membersWas;
    private String shown = "";

    Client(String name, ChatModel model, ChatView view, ChatList list) {
        this.name = name;
        this.model = model;
        this.view = view;
        this.list = list;
        this.me = model.getMe();
    }

    void install() {
        TextArea area = (TextArea) view.lookup(".chat-input-text");
        textRoom = model.getOpenRoom();
        area.textProperty().addListener((observable, before, now) -> {
            // A room's draft the input puts back (the view swaps it before this client hears of the new room), or the
            // text it clears after a send, is no typing.
            if (area.isFocused() && model.getOpenRoom() == textRoom) {
                textChanged(now);
            }
        });
        idle.setOnFinished(event -> stop("5 s without a key"));
        model.openRoomProperty().addListener((observable, before, now) -> {
            textRoom = now;
            if (typingIn != null && typingIn != now) {
                stop("opened another room");
            }
            if (before != null && Prototype.RECEIVERS.get() == Receivers.ROOM_OPEN) {
                typers.remove(before);
            }
            Prototype.backend.opened(this, now);
            refresh();
        });
        model.showMeOnlineProperty().addListener((observable, before, show) -> {
            if (!show && typingIn != null) {
                stop("Show me online switched off");
            }
            if (show) {
                blockedWhy = null;
            }
        });

        // A: a line under the input, its height always reserved.
        Node input = view.lookup(".chat-input");
        VBox bottom = (VBox) input.getParent();
        lineText.getStyleClass().add("typing-text");
        line.getChildren().setAll(lineText, lineDots);
        line.getStyleClass().add("typing-line");
        bottom.getChildren().add(line);
        // C: a bubble between the last message and the input, there only while someone types.
        Label bubble = new Label(null, new Dots());
        bubble.getStyleClass().add("typing-bubble");
        bubbleText.getStyleClass().add("typing-text");
        bubbleRow.getChildren().setAll(bubbleAvatars, bubble, bubbleText);
        bubbleRow.getStyleClass().add("typing-bubble-row");
        bottom.getChildren().add(0, bubbleRow);
        // B: a line in the header, in place of the members or the presence.
        VBox names = (VBox) view.lookup(".chat-header-names");
        subtitle = names.lookup(".chat-subtitle");
        members = names.lookup(".chat-members");
        headerText.getStyleClass().add("typing-text");
        headerBox.getChildren().setAll(headerText, headerDots);
        headerBox.getStyleClass().add("typing-header");
        headerBox.setAlignment(Pos.CENTER_LEFT);
        names.getChildren().add(headerBox);
        refresh();
    }

    // --- Sending ----------------------------------------------------------------------------------------------

    private void textChanged(String text) {
        ChatRoom room = model.getOpenRoom();
        if (room == null) {
            return;
        }
        if (text.isBlank()) {
            if (typingIn != null) {
                stop("text emptied");
            }
            return;
        }
        String blocked = room.getKind() == ChatRoomKind.PERSONAL ? "the personal room: nobody else is in it"
                : !model.isShowMeOnline() ? name + " shows as offline (Show me online is off)" : null;
        if (blocked != null) {
            if (!blocked.equals(blockedWhy)) {
                Prototype.record(name + " types, nothing goes out: " + blocked);
            }
            blockedWhy = blocked;
            return;
        }
        blockedWhy = null;
        idle.playFromStart();
        long now = System.currentTimeMillis();
        if (typingIn != room) {
            typingIn = room;
            lastSent = now;
            Prototype.backend.typing(me, room.getId(), true, "is typing");
        } else if (now - lastSent >= Backend.KEEPALIVE_MS) {
            lastSent = now;
            Prototype.backend.typing(me, room.getId(), true, "still typing");
        }
    }

    private void stop(String why) {
        idle.stop();
        if (typingIn != null) {
            ChatRoom room = typingIn;
            typingIn = null;
            Prototype.backend.typing(me, room.getId(), false, why);
        }
    }

    /** The reader sent: no stopped goes out, the message itself ends the hint where it arrives. */
    void sent(ChatRoom room) {
        idle.stop();
        if (typingIn != null) {
            Prototype.record(name + " sent in " + room.getTitle() + ": no stopped goes out, the message ends the "
                    + "hint where it arrives");
        }
        typingIn = null;
        blockedWhy = null;
    }

    String describeSending() {
        if (typingIn == null) {
            return blockedWhy != null ? "types, nothing goes out" : "not typing";
        }
        return String.format("typing in %s, sent %.1f s ago", typingIn.getTitle(),
                (System.currentTimeMillis() - lastSent) / 1000.0);
    }

    // --- Receiving --------------------------------------------------------------------------------------------

    void receive(ChatRoom room, ChatPerson who, boolean on, long until) {
        LinkedHashMap<ChatPerson, Long> here = typers.computeIfAbsent(room, key -> new LinkedHashMap<>());
        if (on) {
            here.put(who, until);
        } else {
            here.remove(who);
        }
        refresh();
    }

    void tick() {
        long now = System.currentTimeMillis();
        typers.forEach((room, here) -> here.entrySet().removeIf(entry -> {
            if (entry.getValue() < now) {
                Prototype.record(name + " forgot " + entry.getKey().getDisplayName() + " in " + room.getTitle()
                        + ": nothing for 6 s");
                return true;
            }
            return false;
        }));
        refresh();
    }

    private List<ChatPerson> typersIn(ChatRoom room) {
        LinkedHashMap<ChatPerson, Long> here = typers.get(room);
        return here == null ? List.of() : List.copyOf(here.keySet());
    }

    static String phrase(List<ChatPerson> who) {
        List<String> names = who.stream().map(ChatPerson::getDisplayName).toList();
        return switch (names.size()) {
            case 0 -> "";
            case 1 -> names.get(0) + " is typing";
            case 2 -> names.get(0) + " and " + names.get(1) + " are typing";
            case 3 -> names.get(0) + ", " + names.get(1) + " and " + names.get(2) + " are typing";
            default -> "Several people are typing";
        };
    }

    String describeSeeing() {
        ChatRoom open = model.getOpenRoom();
        String here = open == null ? "" : phrase(typersIn(open));
        String elsewhere = typers.entrySet().stream()
                .filter(entry -> entry.getKey() != open && !entry.getValue().isEmpty())
                .map(entry -> entry.getKey().getTitle() + " (" + entry.getValue().size() + ")")
                .collect(Collectors.joining(", "));
        return (here.isEmpty() ? "nobody types here" : here) + (elsewhere.isEmpty() ? "" : "; elsewhere: " + elsewhere);
    }

    void refresh() {
        ChatRoom open = model.getOpenRoom();
        List<ChatPerson> who = open == null ? List.of() : typersIn(open);
        Variant variant = Prototype.VARIANT.get();
        if (variant == Variant.CHOSEN) {
            variant = open != null && open.getKind() == ChatRoomKind.DIRECT ? Variant.HEADER : Variant.BUBBLE;
        }
        String text = phrase(who);
        String state = variant + "|" + text + "|" + (open == null ? "" : open.getId());
        if (!state.equals(shown)) {
            shown = state;
            // A
            boolean lineOn = variant == Variant.LINE && open != null;
            line.setVisible(lineOn);
            line.setManaged(lineOn);
            lineText.setText(text);
            lineDots.setVisible(!who.isEmpty());
            // C
            boolean bubbleOn = variant == Variant.BUBBLE && !who.isEmpty();
            bubbleRow.setVisible(bubbleOn);
            bubbleRow.setManaged(bubbleOn);
            bubbleAvatars.getChildren().setAll(who.stream().limit(3).map(Client::avatar).toList());
            bubbleText.setText(text);
            // B
            boolean headerOn = variant == Variant.HEADER && !who.isEmpty();
            headerText.setText(open != null && open.getKind() == ChatRoomKind.DIRECT ? "typing" : text);
            headerBox.setVisible(headerOn);
            headerBox.setManaged(headerOn);
            if (headerOn && !headerTaken) {
                subtitleWas = subtitle.isVisible();
                membersWas = members.isVisible();
                headerTaken = true;
            } else if (!headerOn && headerTaken) {
                subtitle.setVisible(subtitleWas);
                members.setVisible(membersWas);
                headerTaken = false;
            }
        }
        if (headerTaken) {
            // The header shows its line again when a member's presence changes: take it back.
            subtitle.setVisible(false);
            members.setVisible(false);
        }
        if (list != null) {
            markRows(open);
        }
    }

    /**
     * An avatar as the library's (package-private) Avatar draws it: its style classes, so that the theme colours it as
     * the cards; the colour rule copied from ChatFormat.avatarColour.
     */
    private static Node avatar(ChatPerson person) {
        Circle circle = new Circle(11);
        circle.getStyleClass().add("chat-avatar-circle");
        Label initials = new Label(People.initials(person));
        initials.getStyleClass().add("chat-initials");
        StackPane avatar = new StackPane(circle, initials);
        avatar.getStyleClass().addAll("chat-avatar", "typing-avatar");
        Color chosen = person.getColor();
        if (chosen == null) {
            avatar.getStyleClass().add("chat-avatar-" + (Math.floorMod(person.getId().hashCode(), 8) + 1));
        } else {
            circle.setFill(chosen);
            avatar.getStyleClass().add("chat-avatar-chosen");
            double luminance = 0.2126 * chosen.getRed() + 0.7152 * chosen.getGreen() + 0.0722 * chosen.getBlue();
            avatar.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("light"), luminance > 0.55);
        }
        avatar.setMinSize(22, 22);
        avatar.setMaxSize(22, 22);
        Tooltip.install(avatar, new Tooltip(person.getDisplayName()));
        return avatar;
    }

    /** The list's rows of rooms where someone types, but the open room: a marker beside the title. */
    private void markRows(ChatRoom open) {
        Map<String, Integer> typingRooms = new HashMap<>();
        typers.forEach((room, here) -> {
            if (room != open && !here.isEmpty()) {
                typingRooms.put(room.getTitle(), here.size());
            }
        });
        for (Node node : list.lookupAll(".chat-list-row")) {
            if (!(node instanceof Pane row)) {
                continue;
            }
            Node titleNode = row.lookup(".chat-list-title");
            String title = titleNode == null ? null : textOf(titleNode);
            Node marker = row.getChildren().stream().filter(child -> child.getStyleClass().contains("typing-marker"))
                    .findFirst().orElse(null);
            boolean wanted = title != null && typingRooms.containsKey(title);
            if (wanted && marker == null) {
                Label label = new Label("typing", new Dots());
                label.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
                label.getStyleClass().add("typing-marker");
                label.setMinWidth(Region.USE_PREF_SIZE);
                int at = row.getChildren().indexOf(titleNode) + 1;
                row.getChildren().add(at, label);
            } else if (!wanted && marker != null) {
                row.getChildren().remove(marker);
            }
        }
    }

    private static String textOf(Node node) {
        if (node instanceof Label label) {
            return label.getText();
        }
        if (node instanceof Text text) {
            return text.getText();
        }
        if (node instanceof Parent parent) {
            StringBuilder all = new StringBuilder();
            for (Node child : parent.getChildrenUnmodifiable()) {
                String part = textOf(child);
                if (part != null) {
                    all.append(part);
                }
            }
            return all.toString();
        }
        return null;
    }
}

/** Three dots that pulse one after the other, all instances in step. */
final class Dots extends HBox {

    private static final List<Dots> ALL = new ArrayList<>();
    private static int phase;

    static {
        Timeline pulse = new Timeline(new KeyFrame(javafx.util.Duration.millis(180), event -> {
            phase = (phase + 1) % 6;
            ALL.forEach(Dots::show);
        }));
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.play();
    }

    private final List<Circle> dots = new ArrayList<>();

    Dots() {
        super(3);
        setAlignment(Pos.CENTER);
        for (int i = 0; i < 3; i++) {
            Circle dot = new Circle(2.6);
            dot.getStyleClass().add("typing-dot");
            dots.add(dot);
        }
        getChildren().setAll(dots);
        getStyleClass().add("typing-dots");
        ALL.add(this);
        show();
    }

    private void show() {
        for (int i = 0; i < 3; i++) {
            dots.get(i).setOpacity(phase == i || phase == i + 1 ? 1.0 : 0.35);
            dots.get(i).setTranslateY(phase == i ? -2 : 0);
        }
    }
}

/** A simulated member who types in a room: sends typing at once, and again every 3 s until it sends or stops. */
final class Bot {

    private static final Map<String, Bot> ACTIVE = new HashMap<>();
    private static final List<String> TEXTS = List.of(
            "I have the list, I'll bring it on Friday.",
            "Does anyone know if the bus leaves at 8 or at 8:15?",
            "Sorry, we can't make it on Friday. Max has a cold.",
            "I can bring a cake and two thermos flasks of tea.",
            "Who collects the money for the teacher's present?",
            "Thanks Lena! 🙏",
            "We could also meet at the playground after school, if the weather holds.");
    private static int nextText;

    final ChatPerson who;
    final String roomId;
    private final Timeline keepalive;

    private Bot(ChatPerson who, String roomId) {
        this.who = who;
        this.roomId = roomId;
        keepalive = new Timeline(new KeyFrame(javafx.util.Duration.millis(Backend.KEEPALIVE_MS),
                event -> Prototype.backend.typing(who, roomId, true, "still typing")));
        keepalive.setCycleCount(Timeline.INDEFINITE);
    }

    private static boolean member(ChatPerson who, String roomId) {
        ChatRoom room = Prototype.backend.lenaRoom(roomId);
        if (room == null || !room.getMembers().contains(who)) {
            Prototype.record(who.getDisplayName() + " is not in " + Prototype.backend.title(roomId));
            return false;
        }
        return true;
    }

    static void types(ChatPerson who, String roomId) {
        if (!member(who, roomId) || ACTIVE.containsKey(who.getId() + roomId)) {
            return;
        }
        Bot bot = new Bot(who, roomId);
        ACTIVE.put(who.getId() + roomId, bot);
        Prototype.backend.typing(who, roomId, true, "is typing");
        bot.keepalive.play();
    }

    static void sends(ChatPerson who, String roomId) {
        if (!member(who, roomId)) {
            return;
        }
        Bot bot = ACTIVE.remove(who.getId() + roomId);
        if (bot != null) {
            bot.keepalive.stop();
        }
        String text = TEXTS.get(nextText++ % TEXTS.size());
        Prototype.backend.post(who, roomId, new ChatContent.Text(text));
        Prototype.record(who.getDisplayName() + " sent in " + Prototype.backend.title(roomId));
    }

    static void stops(ChatPerson who, String roomId) {
        Bot bot = ACTIVE.remove(who.getId() + roomId);
        if (bot == null) {
            Prototype.record(who.getDisplayName() + " does not type in " + Prototype.backend.title(roomId));
            return;
        }
        bot.keepalive.stop();
        Prototype.backend.typing(who, roomId, false, "text emptied");
    }

    static void vanishes(ChatPerson who, String roomId) {
        Bot bot = ACTIVE.remove(who.getId() + roomId);
        if (bot == null) {
            Prototype.record(who.getDisplayName() + " does not type in " + Prototype.backend.title(roomId));
            return;
        }
        bot.keepalive.stop();
        Prototype.record(who.getDisplayName() + "'s client vanished (closed, no network): no stopped goes out");
    }
}

/** The panel on the right: the variant, the receivers' rule, the simulated members, the state and the log. */
final class Panel {

    private Panel() {
    }

    static VBox make() {
        ToggleGroup variants = new ToggleGroup();
        HBox variantBox = new HBox(4);
        for (Variant variant : Variant.values()) {
            ToggleButton button = new ToggleButton(variant.key);
            button.setTooltip(new Tooltip(variant.title));
            button.setToggleGroup(variants);
            button.setUserData(variant);
            button.setFocusTraversable(false);
            button.setSelected(Prototype.VARIANT.get() == variant);
            variantBox.getChildren().add(button);
        }
        Label variantTitle = new Label();
        variantTitle.textProperty().bind(Bindings.createStringBinding(() -> Prototype.VARIANT.get().title,
                Prototype.VARIANT));
        variantTitle.setWrapText(true);
        variantTitle.setMinHeight(Region.USE_PREF_SIZE);
        variants.selectedToggleProperty().addListener((observable, before, now) -> {
            if (now == null) {
                variants.selectToggle(before);
            } else if (Prototype.VARIANT.get() != now.getUserData()) {
                Prototype.VARIANT.set((Variant) now.getUserData());
            }
        });
        Prototype.VARIANT.addListener((observable, before, now) -> variants.getToggles().stream()
                .filter(toggle -> toggle.getUserData() == now).findFirst().ifPresent(variants::selectToggle));

        ToggleGroup receivers = new ToggleGroup();
        HBox receiverBox = new HBox(4);
        for (Receivers rule : Receivers.values()) {
            ToggleButton button = new ToggleButton(rule == Receivers.ROOM_OPEN ? "Room open" : "Online members");
            button.setTooltip(new Tooltip(rule.title));
            button.setToggleGroup(receivers);
            button.setUserData(rule);
            button.setFocusTraversable(false);
            button.setSelected(Prototype.RECEIVERS.get() == rule);
            receiverBox.getChildren().add(button);
        }
        receivers.selectedToggleProperty().addListener((observable, before, now) -> {
            if (now == null) {
                receivers.selectToggle(before);
            } else {
                Prototype.RECEIVERS.set((Receivers) now.getUserData());
            }
        });

        ComboBox<ChatPerson> person = new ComboBox<>(FXCollections.observableArrayList(People.SIMULATED));
        person.setConverter(new StringConverter<>() {
            @Override
            public String toString(ChatPerson value) {
                return value == null ? "" : value.getDisplayName();
            }

            @Override
            public ChatPerson fromString(String string) {
                return null;
            }
        });
        person.setValue(People.dora);
        person.setFocusTraversable(false);
        Map<String, String> roomIds = new LinkedHashMap<>();
        roomIds.put("School parents", "school");
        roomIds.put("Release 1.1", "release");
        roomIds.put("Family", "family");
        ComboBox<String> room = new ComboBox<>(FXCollections.observableArrayList(roomIds.keySet()));
        room.setValue("School parents");
        room.setFocusTraversable(false);
        person.setMaxWidth(Double.MAX_VALUE);
        room.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(person, Priority.ALWAYS);
        HBox.setHgrow(room, Priority.ALWAYS);
        HBox who = new HBox(4, person, new Label("in"), room);
        who.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(4,
                button("Types", () -> Bot.types(person.getValue(), roomIds.get(room.getValue()))),
                button("Sends", () -> Bot.sends(person.getValue(), roomIds.get(room.getValue()))),
                button("Stops", () -> Bot.stops(person.getValue(), roomIds.get(room.getValue()))),
                button("Vanishes", () -> Bot.vanishes(person.getValue(), roomIds.get(room.getValue()))));
        Button three = button("Dora, Ben and Carl type in School parents", () -> {
            Bot.types(People.dora, "school");
            Bot.types(People.ben, "school");
            Bot.types(People.carl, "school");
        });
        three.setMaxWidth(Double.MAX_VALUE);

        Label state = new Label();
        state.textProperty().bind(Prototype.STATE);
        state.setWrapText(true);
        state.getStyleClass().add("state-text");
        state.setMinHeight(Region.USE_PREF_SIZE);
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
        events.getStyleClass().add("events");
        VBox.setVgrow(events, Priority.ALWAYS);
        Label timing = new Label("Typing goes out at once and every 3 s while keys come; stopped after 5 s "
                + "without a key, an emptied text or another room; a receiver forgets a writer after 6 s.");
        timing.setWrapText(true);
        timing.getStyleClass().add("panel-note");
        timing.setMinHeight(Region.USE_PREF_SIZE);

        javafx.scene.control.CheckBox showKeepalives = new javafx.scene.control.CheckBox("Log every keepalive");
        showKeepalives.selectedProperty().bindBidirectional(Prototype.SHOW_KEEPALIVES);
        showKeepalives.setFocusTraversable(false);
        showKeepalives.getStyleClass().add("panel-note");

        VBox panel = new VBox(6,
                heading("VARIANT (F1 / F2 / F3 / F4)"), variantBox, variantTitle,
                heading("WHO RECEIVES"), receiverBox,
                heading("THE OTHERS"), who, actions, three, timing,
                heading("STATE (F12 hides)"), state,
                heading("WHAT HAPPENED"), showKeepalives, events);
        panel.setPadding(new Insets(10));
        panel.setPrefWidth(310);
        panel.setMinWidth(310);
        panel.getStyleClass().add("state-panel");
        return panel;
    }

    private static Label heading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("panel-heading");
        return label;
    }

    private static Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setOnAction(event -> action.run());
        return button;
    }
}
