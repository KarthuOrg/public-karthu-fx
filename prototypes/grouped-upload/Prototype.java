// PROTOTYPE grouped-upload - throwaway code that answers one question about a user flow: see NOTES.md.
// Not part of the product: no tests, no JavaDoc, no polish. Started with `proto.py run grouped-upload`.

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Callback;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatTransfer;
import org.karthu.fx.chat.ChatView;
import org.kordamp.ikonli.Ikon;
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
    }

    // --- switches of the prototype (state panel) ---
    /** Up to this many files a group shows tiles, above it only the summary. */
    static final IntegerProperty TILE_LIMIT = new SimpleIntegerProperty(6);
    /** Whether the others write while files go, so the chat runs on below the group's entry. */
    static final BooleanProperty OTHERS_WRITE = new SimpleBooleanProperty(true);
    /** Speed of the fake transfer in bytes per second. */
    static double speed = 250_000;

    static ChatModel model;
    static ChatRoom room;
    static ChatPerson me;
    static ChatPerson anna;
    static ChatPerson marco;
    static ChatView view;
    static long nextNumber = 200;

    @Override
    public void start(Stage stage) {
        model = new ChatModel();
        me = new ChatPerson("lena", "Lena Hofer");
        anna = new ChatPerson("anna", "Anna Keller");
        marco = new ChatPerson("marco", "Marco Brunner");
        anna.setOnline(true);
        anna.setColor(Color.web("#F2C94C"));
        marco.setColor(Color.web("#56CCF2"));
        model.setMe(me);
        room = new ChatRoom("atlas", ChatRoomKind.GROUP, "Projekt Atlas");
        room.getMembers().addAll(me, anna, marco);
        Instant t = Instant.now().minus(Duration.ofMinutes(40));
        String[][] lines = {
                {"anna", "Morgen zusammen! Habt ihr die **Unterlagen** für den Workshop schon?"},
                {"marco", "Ich habe die Pläne, aber die Fotos vom Standort fehlen noch."},
                {"lena", "Ich habe alles auf dem Laptop, schicke es gleich rüber."},
                {"anna", "Super, danke. Bitte auch die Kalkulation und das Protokoll vom letzten Mal."},
                {"marco", "Und falls du die Skizzen als PDF hast, gerne auch die."},
                {"lena", "Mache ich. Sind ein paar mehr Dateien, ich ziehe sie einfach rein."},
        };
        for (String[] line : lines) {
            ChatPerson author = switch (line[0]) {
                case "anna" -> anna;
                case "marco" -> marco;
                default -> me;
            };
            t = t.plus(Duration.ofMinutes(4));
            room.getMessages().add(new ChatMessage(nextNumber++, author, t, new ChatContent.Text(line[1])));
        }
        ChatRoom direct = new ChatRoom("anna", ChatRoomKind.DIRECT, "Anna Keller");
        direct.getMembers().addAll(me, anna);
        direct.getMessages().add(new ChatMessage(1, anna, t, new ChatContent.Text("Kurze Frage zum Budget...")));
        model.getRooms().addAll(room, direct);

        view = new ChatView(model);
        view.setOnSend((r, markdown) -> {
            r.getMessages().add(new ChatMessage(nextNumber++, me, Instant.now(), new ChatContent.Text(markdown)));
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        });
        view.setOnSendFiles((r, paths) -> Uploader.sendPaths(r, paths));
        view.setOnCancel(file -> Uploader.cancel(file));
        view.setOnRetry(file -> Uploader.retry(file));
        view.setOnDismiss(file -> {
            room.getUploads().remove(file);
            record("dismiss " + file.getName());
        });
        GroupCells.install(view);
        UploadHint.install(view);
        ChatList list = new ChatList(model);
        SplitPane split = new SplitPane(list, view);
        split.setDividerPositions(0.26);
        model.setOpenRoom(room);

        BorderPane window = new BorderPane(split);
        VBox statePanel = statePanel();
        window.setRight(statePanel);
        Scene scene = new Scene(window, 1400, 860);
        scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F12) {
                window.setRight(window.getRight() == null ? statePanel : null);
            }
        });
        org.karthu.fx.theme.ThemeManager.apply(scene);
        scene.getStylesheets().add(Path.of("prototype.css").toUri().toString());
        stage.setTitle("PROTOTYPE - grouped-upload");
        stage.setScene(scene);
        stage.show();
        Uploader.start();
        Others.start();
    }

    private static VBox statePanel() {
        Label state = new Label();
        state.textProperty().bind(STATE);
        state.setWrapText(true);
        state.setMinHeight(Region.USE_PREF_SIZE);
        ListView<String> events = new ListView<>(EVENTS);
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

        Button paste1 = fakeDrop("Paste 1 file", 1);
        Button paste3 = fakeDrop("Paste 3 files", 3);
        Button paste6 = fakeDrop("Paste 6 files", 6);
        Button paste22 = fakeDrop("Paste 22 files", 22);
        FlowPane drops = new FlowPane(6, 6, paste1, paste3, paste6, paste22);
        Button fail = new Button("Fail current file");
        fail.setOnAction(e -> Uploader.failCurrent());
        Button lose = new Button("Lose connection 5 s");
        lose.setOnAction(e -> Uploader.loseConnection());
        FlowPane troubles = new FlowPane(6, 6, fail, lose);
        CheckBox othersWrite = new CheckBox("Others write every 4 s while files go");
        othersWrite.setWrapText(true);
        othersWrite.selectedProperty().bindBidirectional(OTHERS_WRITE);
        othersWrite.selectedProperty().addListener((o, a, b) -> record("others write: " + (b ? "on" : "off")));
        Button annaWrites = new Button("Anna writes now");
        annaWrites.setOnAction(e -> Others.write());
        Spinner<Integer> limit = new Spinner<>(1, 40, TILE_LIMIT.get());
        limit.setPrefWidth(80);
        limit.valueProperty().addListener((o, a, b) -> {
            TILE_LIMIT.set(b);
            record("tile limit " + b);
        });
        ComboBox<String> speeds = new ComboBox<>(FXCollections.observableArrayList(
                "slow 0.25 MB/s", "normal 6 MB/s", "fast 40 MB/s"));
        speeds.getSelectionModel().select(0);
        speeds.valueProperty().addListener((o, a, b) -> {
            speed = b.startsWith("slow") ? 250_000 : b.startsWith("fast") ? 40_000_000 : 6_000_000;
            record("speed " + b);
        });
        ComboBox<String> hintPlace = new ComboBox<>(FXCollections.observableArrayList(UploadHint.PLACES));
        hintPlace.getSelectionModel().select(UploadHint.STRIP);
        hintPlace.valueProperty().addListener((o, a, b) -> {
            UploadHint.INSTANCE.setPlace(b);
            record("hint: " + b);
        });
        HBox limitRow = new HBox(8, new Label("Tiles up to"), limit, new Label("files"));
        limitRow.setAlignment(Pos.CENTER_LEFT);
        HBox speedRow = new HBox(8, new Label("Speed"), speeds);
        speedRow.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(8,
                new Label("FAKE DROP / PASTE (or real files: Ctrl+V, drag & drop)"), drops,
                new Label("TROUBLE"), troubles,
                new Label("THE CHAT RUNS ON"), othersWrite, annaWrites,
                new Label("HINT WHILE THE ENTRY IS OUT OF VIEW"), hintPlace,
                new Label("SETTINGS"), limitRow, speedRow,
                new Separator(),
                new Label("STATE (F12 hides)"), state, new Label("WHAT HAPPENED"), events);
        panel.setPadding(new Insets(12));
        panel.setPrefWidth(330);
        panel.setMinWidth(330);
        return panel;
    }

    private static Button fakeDrop(String text, int count) {
        Button button = new Button(text);
        button.setOnAction(e -> {
            record(text);
            Uploader.sendFake(room, count);
        });
        return button;
    }
}

/** A drop of several files: one entry in the chat. */
class UploadGroup {
    final ChatFile marker;
    /** The group's entry among the messages: stays where it was dropped, the chat runs on below it. */
    final ChatMessage message;
    final List<ChatFile> files = new ArrayList<>();
    final Instant startedAt = Instant.now();
    boolean expanded;
    boolean finishedRecorded;
    /** When the last file ended, null while files go. */
    Instant endedAt;
    /** Whether the reader saw the entry after its end: the hint then has nothing more to tell. */
    boolean endSeen;
    /** Whether the entry was in view once: only then can it scroll away (no hint before its first layout). */
    boolean everInView;

    UploadGroup(ChatPerson sender) {
        marker = new ChatFile("group", 0, "application/x-group", sender, Instant.now());
        message = new ChatMessage(Prototype.nextNumber++, sender, marker.getSharedAt(), null, marker);
    }

    int count(Class<? extends ChatTransfer> kind) {
        return (int) files.stream().filter(f -> kind.isInstance(f.getTransfer())).count();
    }

    boolean active(ChatFile f) {
        return f.getTransfer() instanceof ChatTransfer.Waiting || f.getTransfer() instanceof ChatTransfer.Moving
                || f.getTransfer() instanceof ChatTransfer.WaitingForConnection;
    }

    boolean running() {
        return files.stream().anyMatch(this::active);
    }
}

/** The fake backend: one queue over all uploads, one file at a time. */
class Uploader {
    static final Map<ChatFile, UploadGroup> GROUP_OF_MARKER = new IdentityHashMap<>();
    static final Map<ChatFile, UploadGroup> GROUP_OF_FILE = new IdentityHashMap<>();
    /** The files in the order they were handed over; the next waiting one goes next. */
    static final List<ChatFile> QUEUE = new ArrayList<>();
    static ChatFile current;
    static long currentDone;
    static Instant pausedUntil;
    static final Random RANDOM = new Random(7);

    static final String[][] SAMPLES = {
            {"Workshop_Agenda_Oktober.pdf", "application/pdf"},
            {"Standort_Foto_Nordseite.jpg", "image/jpeg"},
            {"Kalkulation_Projekt_Atlas_v3.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"},
            {"Protokoll_2026-12-14.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"},
            {"Skizze_Grundriss_EG.pdf", "application/pdf"},
            {"Standort_Foto_Eingang.jpg", "image/jpeg"},
            {"Praesentation_Kickoff.pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"},
            {"Begehung_Video_01.mp4", "video/mp4"},
            {"Pläne_alle_Geschosse.zip", "application/zip"},
            {"Standort_Foto_Dach.jpg", "image/jpeg"},
            {"Messwerte_Lüftung.csv", "text/csv"},
            {"Notizen.txt", "text/plain"},
            {"Skizze_Grundriss_OG.pdf", "application/pdf"},
            {"Standort_Foto_Innenhof_Sued.jpg", "image/jpeg"},
            {"config.json", "application/json"},
            {"Offerte_Elektro_Mueller_AG.pdf", "application/pdf"},
            {"Standort_Foto_Keller.jpg", "image/jpeg"},
            {"Sprachmemo_Bauherr.m4a", "audio/mp4"},
            {"Terminplan_2027.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"},
            {"Skizze_Schnitt_A-A.pdf", "application/pdf"},
            {"Standort_Foto_Westfassade.jpg", "image/jpeg"},
            {"Mängelliste_Stand_Dezember.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"},
    };

    static void start() {
        Timeline timeline = new Timeline(new KeyFrame(javafx.util.Duration.millis(80), e -> tick(0.08)));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    static void sendFake(ChatRoom room, int count) {
        List<ChatFile> files = new ArrayList<>();
        int offset = RANDOM.nextInt(SAMPLES.length);
        for (int i = 0; i < count; i++) {
            String[] sample = SAMPLES[(offset + i) % SAMPLES.length];
            long size = sample[1].startsWith("video") ? 40_000_000 + RANDOM.nextInt(60_000_000)
                    : sample[1].startsWith("image") ? 2_000_000 + RANDOM.nextInt(6_000_000)
                    : 80_000 + RANDOM.nextInt(4_000_000);
            files.add(new ChatFile(sample[0], size, sample[1], Prototype.me, Instant.now()));
        }
        send(room, files);
    }

    static void sendPaths(ChatRoom room, List<Path> paths) {
        Prototype.record("onSendFiles: " + paths.size() + " real file(s)");
        List<ChatFile> files = new ArrayList<>();
        for (Path path : paths) {
            long size;
            String type;
            try {
                size = Files.size(path);
                type = Files.probeContentType(path);
            } catch (Exception e) {
                size = 1_000_000;
                type = null;
            }
            files.add(new ChatFile(path.getFileName().toString(), Math.max(size, 1), type, Prototype.me,
                    Instant.now()));
        }
        send(room, files);
    }

    static void send(ChatRoom room, List<ChatFile> files) {
        for (ChatFile file : files) {
            QUEUE.add(file);
            file.setTransfer(new ChatTransfer.Waiting(1));
        }
        if (files.size() == 1) {
            // One file: as today, a card of its own.
            room.getUploads().add(files.getFirst());
        } else {
            UploadGroup group = new UploadGroup(Prototype.me);
            group.files.addAll(files);
            files.forEach(f -> GROUP_OF_FILE.put(f, group));
            GROUP_OF_MARKER.put(group.marker, group);
            room.getMessages().add(group.message);
            Prototype.record("group of " + files.size() + " files: one entry in the conversation");
        }
        renumber();
        GroupCells.refreshAll();
        // The reader's own send: the view shows the newest row again, as FileSending does for a real drop.
        GroupCells.followNewestAgain(Prototype.view);
    }

    /** Places in the queue as the backend would report them. */
    static void renumber() {
        int place = 1;
        for (ChatFile f : QUEUE) {
            if (f.getTransfer() instanceof ChatTransfer.Waiting w) {
                if (w.place() != place) {
                    f.setTransfer(new ChatTransfer.Waiting(place));
                }
                place++;
            }
        }
    }

    static void tick(double seconds) {
        if (current == null) {
            if (pausedUntil != null && Instant.now().isBefore(pausedUntil)) {
                updateState();
                GroupCells.refreshAll();
                return;
            }
            current = QUEUE.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Waiting
                    || f.getTransfer() instanceof ChatTransfer.WaitingForConnection).findFirst().orElse(null);
            if (current != null) {
                currentDone = current.getTransfer() instanceof ChatTransfer.WaitingForConnection w ? w.done() : 0;
                pausedUntil = null;
            }
        }
        if (current != null) {
            if (!(current.getTransfer() instanceof ChatTransfer.Moving)
                    && !(current.getTransfer() instanceof ChatTransfer.Waiting)
                    && !(current.getTransfer() instanceof ChatTransfer.WaitingForConnection)) {
                current = null; // cancelled or failed from outside
            } else {
                currentDone = Math.min(current.getSize(), currentDone + (long) (Prototype.speed * seconds));
                if (currentDone >= current.getSize()) {
                    finish(current);
                    current = null;
                } else {
                    long left = current.getSize() - currentDone;
                    current.setTransfer(new ChatTransfer.Moving(currentDone, current.getSize(), Prototype.speed,
                            Duration.ofMillis((long) (left / Prototype.speed * 1000))));
                }
            }
            renumber();
        }
        updateState();
        GroupCells.refreshAll();
    }

    static void finish(ChatFile file) {
        file.setTransfer(new ChatTransfer.Done());
        UploadGroup group = GROUP_OF_FILE.get(file);
        if (group == null) {
            // Single upload: the message arrives, the upload goes, as today.
            Prototype.room.getUploads().remove(file);
            arrive(file);
            return;
        }
        // Variant B: the file stays in the group's entry; the tab Files lists it.
        Prototype.room.getFiles().add(file);
        if (!group.running() && !group.finishedRecorded) {
            group.finishedRecorded = true;
            group.endedAt = Instant.now();
            Prototype.record("group done: " + group.count(ChatTransfer.Done.class) + "/" + group.files.size()
                    + " sent");
        }
    }

    static void arrive(ChatFile file) {
        Prototype.room.getMessages().add(new ChatMessage(Prototype.nextNumber++, Prototype.me, Instant.now(), null,
                file));
        Prototype.room.getFiles().add(file);
    }

    static void cancel(ChatFile file) {
        if (file.getTransfer() instanceof ChatTransfer.Done) {
            return;
        }
        file.setTransfer(new ChatTransfer.Cancelled());
        if (file == current) {
            current = null;
        }
        Prototype.record("cancel " + file.getName());
        renumber();
        checkGroupEnd(file);
    }

    static void cancelAll(UploadGroup group) {
        int n = 0;
        for (ChatFile f : group.files) {
            if (group.active(f)) {
                f.setTransfer(new ChatTransfer.Cancelled());
                if (f == current) {
                    current = null;
                }
                n++;
            }
        }
        Prototype.record("cancel all: " + n + " files not sent");
        renumber();
        checkGroupEnd(group.files.getFirst());
    }

    static void retry(ChatFile file) {
        QUEUE.remove(file);
        QUEUE.add(file);
        file.setTransfer(new ChatTransfer.Waiting(1));
        UploadGroup group = GROUP_OF_FILE.get(file);
        if (group != null) {
            group.finishedRecorded = false;
            group.endedAt = null;
            group.endSeen = false;
        }
        Prototype.record("retry " + file.getName());
        renumber();
    }

    static void retryFailed(UploadGroup group) {
        group.files.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Failed
                || f.getTransfer() instanceof ChatTransfer.Cancelled).toList().forEach(Uploader::retry);
    }

    static void dismiss(UploadGroup group) {
        Prototype.room.getMessages().remove(group.message);
        Prototype.record("close group entry (" + group.files.size() + " files)");
    }

    static void failCurrent() {
        if (current == null) {
            Prototype.record("fail: nothing moves");
            return;
        }
        Prototype.record("fail " + current.getName());
        current.setTransfer(new ChatTransfer.Failed("The server refused the file: storage full."));
        ChatFile failed = current;
        current = null;
        renumber();
        checkGroupEnd(failed);
    }

    static void loseConnection() {
        if (current == null) {
            Prototype.record("lose connection: nothing moves");
            return;
        }
        pausedUntil = Instant.now().plusSeconds(5);
        current.setTransfer(new ChatTransfer.WaitingForConnection(pausedUntil, "Connection reset by peer",
                currentDone, current.getSize()));
        Prototype.record("connection lost at " + current.getName());
        current = null;
    }

    static void checkGroupEnd(ChatFile file) {
        UploadGroup group = GROUP_OF_FILE.get(file);
        if (group != null && !group.running() && !group.finishedRecorded) {
            group.finishedRecorded = true;
            group.endedAt = Instant.now();
            Prototype.record("group ended: " + group.count(ChatTransfer.Done.class) + " sent, "
                    + group.count(ChatTransfer.Failed.class) + " failed, "
                    + group.count(ChatTransfer.Cancelled.class) + " cancelled");
        }
        GroupCells.refreshAll();
    }

    static void updateState() {
        long waiting = QUEUE.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Waiting).count();
        StringBuilder s = new StringBuilder();
        s.append("moving: ").append(current == null ? "-" : current.getName()).append('\n');
        s.append("waiting in queue: ").append(waiting).append('\n');
        if (pausedUntil != null && Instant.now().isBefore(pausedUntil)) {
            s.append("connection lost, next try in ")
                    .append(Duration.between(Instant.now(), pausedUntil).toSeconds() + 1).append(" s\n");
        }
        for (UploadGroup g : GROUP_OF_MARKER.values()) {
            if (Prototype.room.getMessages().contains(g.message)) {
                s.append("  group ").append(g.count(ChatTransfer.Done.class)).append('/').append(g.files.size())
                        .append(" done, ").append(g.count(ChatTransfer.Failed.class)).append(" failed\n");
            }
        }
        s.append("messages in room: ").append(Prototype.room.getMessages().size());
        String text = s.toString();
        if (!text.equals(Prototype.STATE.get())) {
            Prototype.STATE.set(text);
        }
    }
}

/**
 * Puts the group card into the chat's conversation list. The chat has no public way for that: the prototype wraps the
 * list's cell factory and swaps a cell's graphic, for an upload row of a group's marker, for an UploadCard (the real
 * own bubble with avatar, name and time) whose bubble holds the group pane.
 */
class GroupCells {
    static final List<GroupPane> PANES = new ArrayList<>();
    static Constructor<?> uploadCardNew;
    static Method uploadCardShow;
    static Field bubbleField;

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void install(ChatView view) {
        try {
            Field messages = ChatView.class.getDeclaredField("messages");
            messages.setAccessible(true);
            ListView list = (ListView) messages.get(view);
            Class<?> uploadCard = Class.forName("org.karthu.fx.chat.UploadCard");
            uploadCardNew = uploadCard.getDeclaredConstructor(ChatView.class);
            uploadCardNew.setAccessible(true);
            uploadCardShow = uploadCard.getDeclaredMethod("show", ChatFile.class);
            uploadCardShow.setAccessible(true);
            bubbleField = uploadCard.getSuperclass().getDeclaredField("bubble");
            bubbleField.setAccessible(true);
            Callback original = list.getCellFactory();
            list.setCellFactory(l -> {
                ListCell cell = (ListCell) original.call(l);
                Node[] card = {null};
                GroupPane[] pane = {null};
                cell.graphicProperty().addListener((o, before, graphic) -> {
                    if (graphic != null && graphic == card[0]) {
                        return;
                    }
                    UploadGroup group = cell.isEmpty() ? null : groupOf(cell.getItem());
                    if (group == null) {
                        if (pane[0] != null) {
                            pane[0].show(null);
                        }
                        return;
                    }
                    if (card[0] == null) {
                        card[0] = newCard(view);
                        pane[0] = new GroupPane();
                        ((StackPane) bubble(card[0])).getChildren().setAll(pane[0]);
                    }
                    showCard(card[0], group.marker);
                    pane[0].show(group);
                    cell.setGraphic(card[0]);
                });
                return cell;
            });
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static UploadGroup groupOf(Object row) {
        if (row == null || !row.getClass().isRecord()) {
            return null;
        }
        try {
            Method accessor = row.getClass().getRecordComponents()[0].getAccessor();
            accessor.setAccessible(true);
            Object value = accessor.invoke(row);
            if (value instanceof ChatMessage message) {
                value = message.getFile();
            }
            return value == null ? null : Uploader.GROUP_OF_MARKER.get(value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static Node newCard(ChatView view) {
        try {
            return (Node) uploadCardNew.newInstance(view);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void showCard(Node card, ChatFile marker) {
        try {
            uploadCardShow.invoke(card, marker);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static Object bubble(Node card) {
        try {
            return bubbleField.get(card);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void followNewestAgain(ChatView view) {
        try {
            Method follow = ChatView.class.getDeclaredMethod("followNewestAgain");
            follow.setAccessible(true);
            follow.invoke(view);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void refreshAll() {
        for (GroupPane pane : PANES) {
            pane.refresh();
        }
        if (UploadHint.INSTANCE != null) {
            UploadHint.INSTANCE.refresh();
        }
    }
}

/** The bubble's content of a group: header with overall progress, then tiles or the summary. */
class GroupPane extends VBox {
    final FontIcon icon = new FontIcon(BootstrapIcons.FILES);
    final Label title = new Label();
    final Label counter = new Label();
    final ProgressBar overall = new ProgressBar(0);
    final Label info = new Label();
    final Label problems = new Label();
    final Button cancelAll = iconButton(BootstrapIcons.X_CIRCLE, "Cancel all files not sent yet");
    final Button retryFailed = iconButton(BootstrapIcons.ARROW_CLOCKWISE, "Retry the files not sent");
    final Button dismiss = iconButton(BootstrapIcons.X, "Close");
    final FlowPane tiles = new FlowPane(6, 6);
    final Label currentLine = new Label();
    final Hyperlink toggle = new Hyperlink();
    final List<Tile> tilePool = new ArrayList<>();
    UploadGroup group;

    GroupPane() {
        getStyleClass().add("chat-file");
        setSpacing(8);
        setPadding(new Insets(10, 12, 10, 12));
        setMinWidth(380);
        setPrefWidth(480);
        icon.getStyleClass().add("chat-file-icon");
        title.getStyleClass().add("chat-file-name");
        overall.getStyleClass().add("chat-file-progress");
        overall.setMaxWidth(Double.MAX_VALUE);
        info.getStyleClass().add("chat-file-info");
        problems.setStyle("-fx-text-fill: -fx-status-error; -fx-font-size: 11.5px;");
        problems.managedProperty().bind(problems.visibleProperty());
        counter.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox titleRow = new HBox(8, title, gap, counter);
        titleRow.setAlignment(Pos.BASELINE_LEFT);
        VBox lines = new VBox(4, titleRow, overall, info, problems);
        HBox.setHgrow(lines, Priority.ALWAYS);
        for (Button b : List.of(cancelAll, retryFailed, dismiss)) {
            b.managedProperty().bind(b.visibleProperty());
        }
        HBox actions = new HBox(2, retryFailed, cancelAll, dismiss);
        actions.setAlignment(Pos.TOP_RIGHT);
        HBox header = new HBox(12, icon, lines, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        currentLine.getStyleClass().add("chat-file-info");
        currentLine.setStyle("-fx-font-size: 11.5px; -fx-text-fill: -fx-text-secondary-color;");
        currentLine.managedProperty().bind(currentLine.visibleProperty());
        tiles.managedProperty().bind(tiles.visibleProperty());
        toggle.managedProperty().bind(toggle.visibleProperty());
        toggle.setOnAction(e -> {
            group.expanded = !group.expanded;
            Prototype.record((group.expanded ? "show" : "hide") + " all " + group.files.size() + " files");
            refresh();
        });
        cancelAll.setOnAction(e -> Uploader.cancelAll(group));
        retryFailed.setOnAction(e -> Uploader.retryFailed(group));
        dismiss.setOnAction(e -> Uploader.dismiss(group));
        getChildren().addAll(header, currentLine, tiles, toggle);
        GroupCells.PANES.add(this);
    }

    static Button iconButton(Ikon ikon, String tooltip) {
        FontIcon i = new FontIcon(ikon);
        i.setIconSize(16);
        Button b = new Button(null, i);
        b.getStyleClass().addAll("chat-file-icon-action", "flat");
        b.setTooltip(new Tooltip(tooltip));
        b.setFocusTraversable(false);
        return b;
    }

    void show(UploadGroup group) {
        this.group = group;
        refresh();
    }

    void refresh() {
        if (group == null || getScene() == null) {
            return;
        }
        List<ChatFile> files = group.files;
        int n = files.size();
        int done = group.count(ChatTransfer.Done.class);
        int failed = group.count(ChatTransfer.Failed.class);
        int cancelled = group.count(ChatTransfer.Cancelled.class);
        boolean running = group.running();
        long totalBytes = 0;
        long doneBytes = 0;
        double bytesPerSecond = 0;
        ChatFile moving = null;
        for (ChatFile f : files) {
            if (f.getTransfer() instanceof ChatTransfer.Cancelled || f.getTransfer() instanceof ChatTransfer.Failed) {
                continue;
            }
            totalBytes += f.getSize();
            switch (f.getTransfer()) {
                case ChatTransfer.Done d -> doneBytes += f.getSize();
                case ChatTransfer.Moving m -> {
                    doneBytes += m.done();
                    bytesPerSecond = m.bytesPerSecond();
                    moving = f;
                }
                case ChatTransfer.WaitingForConnection w -> {
                    doneBytes += w.done();
                    moving = f;
                }
                default -> {
                }
            }
        }
        ChatFile waitingConn = files.stream()
                .filter(f -> f.getTransfer() instanceof ChatTransfer.WaitingForConnection).findFirst().orElse(null);
        boolean otherFirst = running && moving == null;

        if (running) {
            title.setText("Sending " + n + " files");
        } else if (done == n) {
            title.setText(n + " files sent");
        } else if (done == 0) {
            title.setText(n + " files not sent");
        } else {
            title.setText(done + " of " + n + " files sent");
        }
        overall.setVisible(running);
        overall.managedProperty().bind(overall.visibleProperty());
        overall.setProgress(totalBytes == 0 ? 0 : (double) doneBytes / totalBytes);
        overall.setStyle(waitingConn != null ? "-fx-accent: -fx-status-paused;" : "");

        counter.setText(done + "/" + n);
        counter.setVisible(running);
        StringBuilder line = new StringBuilder();
        if (running) {
            line.append("").append(Fmt.size(doneBytes)).append(" of ").append(Fmt.size(totalBytes));
            if (waitingConn != null && waitingConn.getTransfer() instanceof ChatTransfer.WaitingForConnection w) {
                line.append("  ·  waiting for the connection, next try at ")
                        .append(LocalTime.ofInstant(w.nextTry(), java.time.ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            } else if (bytesPerSecond > 0) {
                line.append("  ·  ").append(Fmt.size((long) bytesPerSecond)).append("/s  ·  ")
                        .append(Fmt.left((totalBytes - doneBytes) / bytesPerSecond)).append(" left");
            } else if (otherFirst) {
                int place = files.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Waiting)
                        .mapToInt(f -> ((ChatTransfer.Waiting) f.getTransfer()).place()).min().orElse(1);
                line.append("  ·  waiting, place ").append(place);
            }
        } else {
            long sentBytes = files.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Done)
                    .mapToLong(ChatFile::getSize).sum();
            line.append(done).append('/').append(n).append(" sent  ·  ").append(Fmt.size(sentBytes));
        }
        info.setText(line.toString());
        info.setStyle(waitingConn != null ? "-fx-text-fill: -fx-status-paused; -fx-font-size: 11.5px;"
                : "-fx-font-size: 11.5px;");

        List<String> trouble = new ArrayList<>();
        if (failed > 0) {
            trouble.add(failed + " failed");
        }
        if (cancelled > 0) {
            trouble.add(cancelled + " cancelled");
        }
        problems.setVisible(!trouble.isEmpty());
        problems.setText("Not sent: " + String.join(", ", trouble)
                + (failed > 0 ? "  -  " + firstReason(files) : ""));
        cancelAll.setVisible(running);
        retryFailed.setVisible(failed + cancelled > 0);
        dismiss.setVisible(!running && done == 0);

        boolean fewFiles = n <= Prototype.TILE_LIMIT.get();
        boolean showTiles = fewFiles || group.expanded;
        tiles.setVisible(showTiles);
        toggle.setVisible(!fewFiles);
        toggle.setText(group.expanded ? "Hide the files" : "Show all " + n + " files");
        ChatFile now = moving != null ? moving : null;
        currentLine.setVisible(!fewFiles && !group.expanded && now != null);
        if (now != null) {
            currentLine.setText("Now: " + now.getName() + "  (" + Fmt.state(now) + ")");
        }
        if (showTiles) {
            while (tilePool.size() < n) {
                tilePool.add(new Tile());
            }
            if (tiles.getChildren().size() != n) {
                tiles.getChildren().setAll(tilePool.subList(0, n));
            }
            for (int i = 0; i < n; i++) {
                tilePool.get(i).show(files.get(i));
            }
        }
        // Without a single file going, the bubble's dashed "not sent" frame: through the marker's transfer.
        ChatTransfer markerState = !running && done == 0 ? new ChatTransfer.Cancelled() : null;
        if (!java.util.Objects.equals(group.marker.getTransfer(), markerState)) {
            group.marker.setTransfer(markerState);
        }
    }

    static String firstReason(List<ChatFile> files) {
        return files.stream().filter(f -> f.getTransfer() instanceof ChatTransfer.Failed)
                .map(f -> ((ChatTransfer.Failed) f.getTransfer()).reason()).findFirst().orElse("");
    }
}

/** One file of a group: icon, shortened name, small bar; cancel or retry on hover. */
class Tile extends StackPane {
    final FontIcon icon = new FontIcon();
    final FontIcon badge = new FontIcon();
    final Label name = new Label();
    final ProgressBar bar = new ProgressBar(0);
    final Button action = GroupPane.iconButton(BootstrapIcons.X, "Cancel");
    final Tooltip tooltip = new Tooltip();
    ChatFile file;

    Tile() {
        setPrefWidth(84);
        setMinWidth(84);
        setMaxWidth(84);
        icon.getStyleClass().add("proto-tile-icon");
        badge.getStyleClass().add("proto-badge");
        StackPane iconBox = new StackPane(icon, badge);
        StackPane.setAlignment(badge, Pos.BOTTOM_RIGHT);
        iconBox.setPrefSize(34, 32);
        iconBox.setMaxSize(34, 32);
        name.setStyle("-fx-font-size: 11px;");
        name.setMaxWidth(80);
        bar.setPrefWidth(64);
        bar.setMaxWidth(64);
        bar.setPrefHeight(5);
        bar.setMaxHeight(5);
        bar.getStyleClass().add("chat-file-progress");
        VBox box = new VBox(3, iconBox, name, bar);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(6, 2, 6, 2));
        setStyle("-fx-background-color: -fx-raised-color; -fx-background-radius: 6;");
        StackPane.setAlignment(action, Pos.TOP_RIGHT);
        action.setVisible(false);
        action.setOnAction(e -> {
            if (file.getTransfer() instanceof ChatTransfer.Failed
                    || file.getTransfer() instanceof ChatTransfer.Cancelled) {
                Uploader.retry(file);
            } else {
                Uploader.cancel(file);
            }
        });
        getChildren().addAll(box, action);
        Tooltip.install(this, tooltip);
        setOnMouseEntered(e -> updateAction(true));
        setOnMouseExited(e -> updateAction(false));
    }

    void show(ChatFile file) {
        this.file = file;
        icon.setIconCode(Fmt.icon(file));
        name.setText(Fmt.shorten(file.getName(), 12));
        ChatTransfer t = file.getTransfer();
        tooltip.setText(file.getName() + "\n" + Fmt.size(file.getSize()) + "  ·  " + Fmt.state(file));
        double progress = switch (t) {
            case ChatTransfer.Moving m -> m.total() == 0 ? 0 : (double) m.done() / m.total();
            case ChatTransfer.WaitingForConnection w -> w.total() == 0 ? 0 : (double) w.done() / w.total();
            case ChatTransfer.Done d -> 1;
            case null, default -> 0;
        };
        bar.setProgress(progress);
        bar.setVisible(!(t instanceof ChatTransfer.Done) && !(t instanceof ChatTransfer.Failed)
                && !(t instanceof ChatTransfer.Cancelled));
        boolean paused = t instanceof ChatTransfer.WaitingForConnection;
        bar.setStyle(paused ? "-fx-accent: -fx-status-paused;" : "");
        boolean waiting = t instanceof ChatTransfer.Waiting;
        boolean bad = t instanceof ChatTransfer.Failed || t instanceof ChatTransfer.Cancelled;
        icon.setOpacity(waiting ? 0.45 : 1);
        name.setOpacity(waiting ? 0.6 : 1);
        icon.getStyleClass().remove("bad");
        if (bad) {
            icon.getStyleClass().add("bad");
        }
        badge.getStyleClass().removeAll("ok", "bad");
        name.setStyle("-fx-font-size: 11px;" + (bad ? " -fx-text-fill: -fx-status-error;" : ""));
        if (t instanceof ChatTransfer.Done) {
            badge.setIconCode(BootstrapIcons.CHECK_CIRCLE_FILL);
            badge.getStyleClass().add("ok");
            badge.setVisible(true);
        } else if (t instanceof ChatTransfer.Failed) {
            badge.setIconCode(BootstrapIcons.EXCLAMATION_CIRCLE_FILL);
            badge.getStyleClass().add("bad");
            badge.setVisible(true);
        } else if (t instanceof ChatTransfer.Cancelled) {
            badge.setIconCode(BootstrapIcons.SLASH_CIRCLE_FILL);
            badge.getStyleClass().add("bad");
            badge.setVisible(true);
        } else {
            badge.setVisible(false);
        }
        updateAction(isHover());
    }

    void updateAction(boolean hover) {
        if (file == null) {
            return;
        }
        ChatTransfer t = file.getTransfer();
        boolean retry = t instanceof ChatTransfer.Failed || t instanceof ChatTransfer.Cancelled;
        boolean cancel = t instanceof ChatTransfer.Waiting || t instanceof ChatTransfer.Moving
                || t instanceof ChatTransfer.WaitingForConnection;
        ((FontIcon) action.getGraphic()).setIconCode(retry ? BootstrapIcons.ARROW_CLOCKWISE : BootstrapIcons.X);
        action.getTooltip().setText(retry ? "Try again" : "Cancel");
        // A failed file shows its retry button always, a cancel only under the pointer.
        action.setVisible(t instanceof ChatTransfer.Failed || (hover && (retry || cancel)));
    }
}

class Fmt {
    static String size(long bytes) {
        if (bytes < 1000) {
            return bytes + " B";
        }
        if (bytes < 1_000_000) {
            return String.format(Locale.ROOT, "%.0f KB", bytes / 1000.0);
        }
        if (bytes < 1_000_000_000) {
            return String.format(Locale.ROOT, "%.1f MB", bytes / 1_000_000.0);
        }
        return String.format(Locale.ROOT, "%.2f GB", bytes / 1_000_000_000.0);
    }

    static String left(double seconds) {
        if (seconds < 60) {
            return Math.max(1, Math.round(seconds)) + " s";
        }
        return Math.round(seconds / 60) + " min";
    }

    static String state(ChatFile f) {
        return switch (f.getTransfer()) {
            case ChatTransfer.Waiting w -> "waiting, place " + w.place();
            case ChatTransfer.Moving m -> size(m.done()) + " of " + size(m.total());
            case ChatTransfer.WaitingForConnection w -> "waiting for the connection";
            case ChatTransfer.Done d -> "sent";
            case ChatTransfer.Cancelled c -> "not sent: cancelled";
            case ChatTransfer.Failed x -> "not sent: " + x.reason();
            case null -> "";
        };
    }

    /** Shortens in the middle and keeps the extension: Kalkulat…v3.xlsx */
    static String shorten(String name, int max) {
        if (name.length() <= max) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        String ext = dot > 0 && name.length() - dot <= 6 ? name.substring(dot) : "";
        int keepEnd = Math.min(3, Math.max(0, dot - 0)) ;
        String base = ext.isEmpty() ? name : name.substring(0, dot);
        int room = max - ext.length() - 1 - keepEnd;
        if (room < 3) {
            return name.substring(0, max - 1) + "…";
        }
        return base.substring(0, room) + "…" + base.substring(base.length() - keepEnd) + ext;
    }

    /** The mapping of FileCard.icon (package-private), copied. */
    static Ikon icon(ChatFile file) {
        String type = file.getType() == null ? "" : file.getType().toLowerCase(Locale.ROOT);
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (type.startsWith("image/")) {
            return BootstrapIcons.FILE_EARMARK_IMAGE;
        } else if (type.startsWith("audio/")) {
            return BootstrapIcons.FILE_EARMARK_MUSIC;
        } else if (type.startsWith("video/")) {
            return BootstrapIcons.FILE_EARMARK_PLAY;
        } else if (type.equals("application/pdf") || name.endsWith(".pdf")) {
            return BootstrapIcons.FILE_EARMARK_RICHTEXT;
        } else if (type.contains("zip") || name.endsWith(".zip") || name.endsWith(".7z") || name.endsWith(".gz")) {
            return BootstrapIcons.FILE_EARMARK_ZIP;
        } else if (type.contains("spreadsheet") || type.contains("excel") || type.equals("text/csv")) {
            return BootstrapIcons.FILE_EARMARK_SPREADSHEET;
        } else if (type.contains("presentation") || type.contains("powerpoint")) {
            return BootstrapIcons.FILE_EARMARK_SLIDES;
        } else if (type.contains("word")) {
            return BootstrapIcons.FILE_EARMARK_WORD;
        } else if (type.contains("json") || type.contains("xml") || type.contains("javascript")) {
            return BootstrapIcons.FILE_EARMARK_CODE;
        } else if (type.startsWith("text/")) {
            return BootstrapIcons.FILE_EARMARK_TEXT;
        }
        return BootstrapIcons.FILE_EARMARK;
    }
}

/** The others in the room write on while the files go: the chat runs on below the group's entry. */
class Others {
    static final String[][] LINES = {
            {"anna", "Danke Lena! Ich schaue sie mir gleich an."},
            {"marco", "Weiss jemand, ob der Raum im Erdgeschoss schon reserviert ist?"},
            {"anna", "Ja, ist reserviert, 9 bis 12 Uhr."},
            {"marco", "Perfekt. Ich bringe den Beamer mit."},
            {"anna", "Sollen wir Kaffee organisieren?"},
            {"marco", "Gute Idee, ich frage beim Empfang."},
            {"anna", "Die Agenda sieht gut aus, nur Punkt 3 würde ich kürzen."},
            {"marco", "Einverstanden. Und die Fotos vom Dach sind super!"},
            {"anna", "Wer übernimmt das Protokoll diesmal?"},
            {"marco", "Ich kann das machen."},
    };
    static int next;

    static void start() {
        Timeline timeline = new Timeline(new KeyFrame(javafx.util.Duration.seconds(4), e -> {
            boolean filesGo = Uploader.GROUP_OF_MARKER.values().stream().anyMatch(UploadGroup::running);
            if (Prototype.OTHERS_WRITE.get() && filesGo) {
                write();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    static void write() {
        String[] line = LINES[next++ % LINES.length];
        ChatPerson author = line[0].equals("anna") ? Prototype.anna : Prototype.marco;
        Prototype.room.getMessages().add(new ChatMessage(Prototype.nextNumber++, author, Instant.now(),
                new ChatContent.Text(line[1])));
        Prototype.record(author.getDisplayName() + " writes");
    }
}

/**
 * The hint of an upload whose entry is out of view, as the chat ran on below it: what goes and how far, a click jumps
 * to the entry. A strip right above the input, or a pill over the bottom of the conversation; after the last file it
 * says how it ended for a few seconds, unless the reader sees the entry.
 */
class UploadHint extends HBox {
    static final List<String> PLACES = List.of("Off", "Strip above the input", "Pill over the conversation");
    static final String STRIP = PLACES.get(1);
    static final String PILL = PLACES.get(2);
    static final Duration END_SHOWN = Duration.ofSeconds(8);
    static UploadHint INSTANCE;

    final FontIcon icon = new FontIcon(BootstrapIcons.FILES);
    final Label text = new Label();
    final Label count = new Label();
    final ProgressBar bar = new ProgressBar(0);
    final Label trouble = new Label();
    final Label show = new Label("Show");
    final FontIcon showIcon = new FontIcon(BootstrapIcons.ARROW_UP);
    ChatView view;
    ListView<?> list;
    Node input;
    VBox inputBox;
    StackPane overlay;
    String place = "Off";
    UploadGroup group;

    static void install(ChatView view) {
        try {
            INSTANCE = new UploadHint();
            INSTANCE.view = view;
            INSTANCE.list = (ListView<?>) field(view, "messages");
            INSTANCE.input = (Node) field(view, "input");
            INSTANCE.inputBox = (VBox) INSTANCE.input.getParent();
            INSTANCE.overlay = (StackPane) ((Node) field(view, "roomPane")).getParent();
            INSTANCE.setPlace(STRIP);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static Object field(ChatView view, String name) throws ReflectiveOperationException {
        Field field = ChatView.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(view);
    }

    UploadHint() {
        super(10);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("proto-hint");
        icon.getStyleClass().add("proto-hint-icon");
        showIcon.getStyleClass().add("proto-hint-icon");
        text.setStyle("-fx-font-weight: bold;");
        count.setStyle("-fx-font-weight: bold;");
        bar.getStyleClass().add("chat-file-progress");
        bar.setPrefWidth(140);
        bar.setMaxHeight(6);
        trouble.setStyle("-fx-text-fill: -fx-status-error;");
        show.setStyle("-fx-text-fill: -fx-accent-color;");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        gap.setMinWidth(4);
        for (Node n : List.of(count, bar, trouble)) {
            n.managedProperty().bind(n.visibleProperty());
        }
        getChildren().addAll(icon, text, count, bar, trouble, gap, show, showIcon);
        managedProperty().bind(visibleProperty());
        setVisible(false);
        setCursor(javafx.scene.Cursor.HAND);
        setOnMouseClicked(e -> jump());
        Tooltip.install(this, new Tooltip("Show the files' entry in the conversation"));
    }

    void setPlace(String newPlace) {
        if (getParent() instanceof javafx.scene.layout.Pane parent) {
            parent.getChildren().remove(this);
        }
        place = newPlace;
        if (STRIP.equals(place)) {
            setMaxWidth(Double.MAX_VALUE);
            setStyle("-fx-background-color: -fx-raised-color; -fx-border-color: -fx-control-border;"
                    + " -fx-border-width: 1 0 1 0; -fx-padding: 6 16 6 16;");
            inputBox.getChildren().add(inputBox.getChildren().indexOf(input), this);
        } else if (PILL.equals(place)) {
            setMaxWidth(USE_PREF_SIZE);
            setMaxHeight(USE_PREF_SIZE);
            setStyle("-fx-background-color: -fx-raised-color; -fx-background-radius: 18;"
                    + " -fx-border-color: -fx-control-border; -fx-border-radius: 18; -fx-padding: 7 16 7 14;"
                    + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 12, 0, 0, 3);");
            StackPane.setAlignment(this, Pos.BOTTOM_CENTER);
            StackPane.setMargin(this, new Insets(0, 0, 14, 0));
            overlay.getChildren().add(this);
        }
        refresh();
    }

    void jump() {
        if (group == null) {
            return;
        }
        // ChatView.reveal() is the search's: it aims at a search mark the swapped card lacks. So: let go of following
        // the newest, as the reader's own scroll does, and put the entry at the top of the list.
        try {
            Object scroll = field(view, "scroll");
            Method readerMoves = scroll.getClass().getDeclaredMethod("readerMoves");
            readerMoves.setAccessible(true);
            readerMoves.invoke(scroll);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        for (int i = 0; i < list.getItems().size(); i++) {
            if (GroupCells.groupOf(list.getItems().get(i)) == group) {
                list.scrollTo(i);
                break;
            }
        }
        Prototype.record("hint clicked: jump to the entry of " + group.files.size() + " files");
    }

    /** The group to tell about: the one whose file moves, else one still going, else one that just ended. */
    UploadGroup pick() {
        List<ChatMessage> messages = Prototype.room.getMessages();
        UploadGroup moving = Uploader.current == null ? null : Uploader.GROUP_OF_FILE.get(Uploader.current);
        if (moving != null && messages.contains(moving.message)) {
            return moving;
        }
        UploadGroup ended = null;
        for (UploadGroup g : Uploader.GROUP_OF_MARKER.values()) {
            if (!messages.contains(g.message)) {
                continue;
            }
            if (g.running()) {
                return g;
            }
            if (g.endedAt != null && !g.endSeen && Instant.now().isBefore(g.endedAt.plus(END_SHOWN))
                    && (ended == null || g.endedAt.isAfter(ended.endedAt))) {
                ended = g;
            }
        }
        return ended;
    }

    /** Whether the reader sees the entry's header in the conversation. */
    boolean entryInView(UploadGroup g) {
        javafx.geometry.Bounds view = list.localToScene(list.getLayoutBounds());
        for (GroupPane pane : GroupCells.PANES) {
            if (pane.group != g || pane.getScene() == null || !treeVisible(pane)) {
                continue;
            }
            javafx.geometry.Bounds bounds = pane.localToScene(pane.getLayoutBounds());
            double seen = Math.min(bounds.getMaxY(), view.getMaxY()) - Math.max(bounds.getMinY(), view.getMinY());
            if (seen > 50) {
                return true;
            }
        }
        return false;
    }

    static boolean treeVisible(Node node) {
        for (Node n = node; n != null; n = n.getParent()) {
            if (!n.isVisible()) {
                return false;
            }
        }
        return true;
    }

    void refresh() {
        for (UploadGroup g : Uploader.GROUP_OF_MARKER.values()) {
            boolean inView = entryInView(g);
            g.everInView |= inView;
            if (g.endedAt != null && !g.endSeen && inView) {
                g.endSeen = true;
            }
        }
        UploadGroup g = "Off".equals(place) ? null : pick();
        boolean wanted = g != null && g.everInView && !entryInView(g);
        if (wanted != isVisible()) {
            setVisible(wanted);
            Prototype.record(wanted ? "hint shows (entry out of view)" : "hint hides");
        }
        group = wanted ? g : null;
        if (!wanted) {
            return;
        }
        int n = g.files.size();
        int done = g.count(ChatTransfer.Done.class);
        int notSent = g.count(ChatTransfer.Failed.class) + g.count(ChatTransfer.Cancelled.class);
        boolean running = g.running();
        boolean waitingForConnection = g.files.stream()
                .anyMatch(f -> f.getTransfer() instanceof ChatTransfer.WaitingForConnection);
        if (running) {
            icon.setIconCode(BootstrapIcons.FILES);
            text.setText("Sending " + n + " files");
            count.setText(done + "/" + n);
            bar.setProgress(progress(g));
            bar.setStyle(waitingForConnection ? "-fx-accent: -fx-status-paused;" : "");
        } else {
            icon.setIconCode(notSent == 0 ? BootstrapIcons.CHECK_CIRCLE : BootstrapIcons.EXCLAMATION_CIRCLE);
            text.setText(notSent == 0 ? n + " files sent" : done + " of " + n + " files sent");
        }
        count.setVisible(running);
        bar.setVisible(running);
        if (waitingForConnection) {
            trouble.setText("waiting for the connection");
            trouble.setStyle("-fx-text-fill: -fx-status-paused;");
        } else {
            trouble.setText(notSent + " not sent");
            trouble.setStyle("-fx-text-fill: -fx-status-error;");
        }
        trouble.setVisible(waitingForConnection || notSent > 0);
    }

    static double progress(UploadGroup g) {
        long total = 0;
        long done = 0;
        for (ChatFile f : g.files) {
            switch (f.getTransfer()) {
                case ChatTransfer.Cancelled c -> {
                }
                case ChatTransfer.Failed x -> {
                }
                case ChatTransfer.Done d -> {
                    total += f.getSize();
                    done += f.getSize();
                }
                case ChatTransfer.Moving m -> {
                    total += f.getSize();
                    done += m.done();
                }
                case ChatTransfer.WaitingForConnection w -> {
                    total += f.getSize();
                    done += w.done();
                }
                case null, default -> total += f.getSize();
            }
        }
        return total == 0 ? 0 : (double) done / total;
    }
}
