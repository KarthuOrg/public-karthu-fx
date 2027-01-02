package org.karthu.fx.showcase.viewmodel;

import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.karthu.fx.chat.ChatAction;
import org.karthu.fx.chat.ChatArrivingFile;
import org.karthu.fx.chat.ChatConnection;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatFileGroup;
import org.karthu.fx.chat.ChatImportance;
import org.karthu.fx.chat.ChatLine;
import org.karthu.fx.chat.ChatMemberLine;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatNotice;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatReaction;
import org.karthu.fx.chat.ChatReply;
import org.karthu.fx.chat.ChatReplyTo;
import org.karthu.fx.chat.ChatRingAnswer;
import org.karthu.fx.chat.ChatRinging;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatSaveMode;
import org.karthu.fx.chat.ChatSound;
import org.karthu.fx.chat.ChatTransfer;

import java.io.IOException;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * The chat page's simulated host: what an application does around a chat list and a chat view, with a backend made
 * up in memory.
 */
public class ChatShowcaseViewModel {

    /** The reader's storage at the start, and the limit. */
    private static final long STORAGE_USED = 9_800_000_000L;
    private static final long STORAGE_LIMIT = 50_000_000_000L;

    /** How long the backend takes to take a message. */
    private static final Duration SENDING = Duration.ofMillis(600);
    /** How long the backend takes for what the reader does in a room besides writing, such as accepting or leaving. */
    private static final Duration ANSWERING = Duration.ofMillis(500);
    /** How long another member types before the message arrives in the open room. */
    private static final Duration TYPING = Duration.ofSeconds(2);
    /** How long after the reader's message arrives in a group another member reacts to it. */
    private static final Duration REACTING = Duration.ofSeconds(3);
    /** How long a member takes to read a message the reader marked as important, after the member before. */
    private static final Duration READING = Duration.ofSeconds(3);
    /** How long after the reader's ring arrives another member answers it. */
    private static final Duration COMING = Duration.ofSeconds(3);
    /** How long a ring rings for the reader before the backend makes it missed: two minutes in a real application. */
    private static final Duration RING_TIME = Duration.ofSeconds(30);

    /** How long the backend waits between two tries to connect, and why it lost the connection. */
    private static final Duration RECONNECT_PAUSE = Duration.ofSeconds(30);
    private static final String SERVER_SILENT = "The server does not answer.";

    /** The largest file the backend takes. */
    private static final long MAX_FILE = 1_000_000_000L;

    /** How many older messages a load brings. */
    public static final int OLDER_PAGE = 25;

    /** How many lines the log keeps, the newest first. */
    private static final int LOG_LINES = 200;

    /** The day an invitation ends, as the members section says it. */
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final ChatModel model = new ChatModel();
    private final ChatSample sample;

    /** Who made each group, and the open invitations of each with the day they end, as a backend keeps them. */
    private final Map<ChatRoom, ChatPerson> creators = new IdentityHashMap<>();
    private final Map<ChatRoom, Map<ChatPerson, Instant>> invitations = new IdentityHashMap<>();
    /** The number of the next room the reader makes. */
    private int nextNewRoom = 1;

    private final ObservableList<String> log = FXCollections.observableArrayList();

    private final ObjectProperty<ChatConnection.State> connectionState =
            new SimpleObjectProperty<>(this, "connectionState", ChatConnection.State.CONNECTED);
    private final BooleanProperty failSending = new SimpleBooleanProperty(this, "failSending");
    private final ObjectProperty<LoadDelay> olderDelay = new SimpleObjectProperty<>(this, "olderDelay",
            LoadDelay.SHORT);
    private final BooleanProperty failOlder = new SimpleBooleanProperty(this, "failOlder");
    private final ReadOnlyIntegerWrapper unreadSum = new ReadOnlyIntegerWrapper(this, "unreadSum");
    private final ObjectProperty<TransferSpeed> transferSpeed = new SimpleObjectProperty<>(this, "transferSpeed",
            TransferSpeed.NORMAL);
    private final BooleanProperty refuseUploads = new SimpleBooleanProperty(this, "refuseUploads");
    private final BooleanProperty breakOff = new SimpleBooleanProperty(this, "breakOff");
    private final BooleanProperty storageKnown = new SimpleBooleanProperty(this, "storageKnown", true);
    private final BooleanProperty inBackground = new SimpleBooleanProperty(this, "inBackground");

    /** The files the reader sends and saves. */
    private final SimulatedTransfers transfers = new SimulatedTransfers(new TransferBackend());

    /** The files other devices send into the rooms, while their bytes arrive. */
    private final List<Arrival> arrivals = new ArrayList<>();

    /** The files other devices send, in turn. */
    private static final List<SampleFile> FROM_ANOTHER_DEVICE = List.of(
            new SampleFile("scan-2026-12-09.pdf", 3_000_000, "application/pdf"),
            new SampleFile("IMG_4711.jpg", 4_800_000, "image/jpeg"),
            new SampleFile("route-wildspitze.gpx", 180_000, "application/gpx+xml"));

    /** The next of {@link #FROM_ANOTHER_DEVICE}. */
    private int nextFromAnotherDevice;

    /**
     * The groups of files the reader saw a message of, or the host counted one as unread, by id: the host counts a
     * group as one unread message, for its first message the reader has not seen, and its later messages no more.
     */
    private final Set<String> groupsCounted = new HashSet<>();

    /** The reader's files the backend keeps already, which the page's own source of files offers, in turn. */
    private static final List<SampleFile> OWN_FILES = List.of(
            new SampleFile("packing-list-ski-trip.pdf", 240_000, "application/pdf"),
            new SampleFile("ben-birthday-invitation.jpg", 3_600_000, "image/jpeg"),
            new SampleFile("road-trip-2026.gpx", 120_000, "application/gpx+xml"));

    /** The next of {@link #OWN_FILES}. */
    private int nextOwnFile;

    /** How many bytes the reader's files take on the backend, shown while the storage is known. */
    private long storage = STORAGE_USED;

    /** Sums the rooms' unread counts again. */
    private final InvalidationListener sumUnread = observable -> sumUnread();

    /** What the others write while the page runs, in turn. */
    private static final List<String> ARRIVING = List.of(
            "Are you there?",
            "Short question: did you see my last message?",
            """
            Two more points:

            - the **progress** line reads well
            - can *Save* go into the context menu too?""",
            "Here is how I'd call it: `chat.open(room)`. Does that work?",
            "OK, let's do it that way.",
            "See [the plan](https://example.org/plan) for the dates.");

    /** How often the others drop files instead of writing: every fourth time. */
    private static final int DROP_EVERY = 4;

    /** The photos the others drop together now and then, a group of these, numbered on from drop to drop. */
    private static final List<SampleFile> DROPPED = List.of(
            new SampleFile("IMG_%d.jpg", 3_200_000, "image/jpeg"),
            new SampleFile("IMG_%d.jpg", 2_800_000, "image/jpeg"),
            new SampleFile("IMG_%d.jpg", 3_900_000, "image/jpeg"),
            new SampleFile("IMG_%d.jpg", 3_500_000, "image/jpeg"));

    /** How many times the others wrote or dropped files, which makes every fourth a drop. */
    private int fromOthers;

    /** The number of the next photo the others drop. */
    private int nextPhoto = 6001;

    /** The next of {@link #ARRIVING}, the next room and the next writer that a message arrives from. */
    private int nextText;
    private int nextRoom;
    private int nextWriter;

    /** The room the reader writes in, as the chat view last said; null while the reader does not write. */
    private ChatRoom readerTypingIn;

    /** The simulated time. */
    private Instant now;

    /** What the backend does later, in the order it is due. */
    private final List<Due> scheduled = new ArrayList<>();

    /** How many actions were scheduled, which orders those due at once. */
    private long scheduledCount;

    /**
     * Creates the host with its sample, its simulated time starting at the given instant.
     *
     * @param start the simulated time's start
     */
    public ChatShowcaseViewModel(Instant start) {
        now = start;
        sample = new ChatSample(start);
        model.setMe(sample.lena);
        model.getRooms().setAll(sample.rooms());
        model.setLayout(sample.layout());
        invite(sample.invitation());
        sample.removed().setNotice(new ChatNotice("Carl removed you from this room. You can still read what was"
                + " written, but you cannot write here any more."));
        offerRemoveFromList(sample.removed());
        // The groups the reader is in show their members; the reader manages those the reader made.
        for (ChatRoom room : model.getRooms()) {
            if (room.getKind() == ChatRoomKind.GROUP && room.getNotice() == null) {
                manage(room, creatorOf(room));
            }
        }
        // The rest of the group another member drops arrives file after file; the sample counted the group once.
        ChatSample.ArrivingGroup dropped = sample.arrivingGroup();
        groupsCounted.add(dropped.group().id());
        announce(dropped.room(), dropped.sender(), dropped.group(), dropped.names().stream()
                .map(name -> new SampleFile(name, dropped.size(), dropped.type())).toList());
        invitationsOf(room("family")).put(sample.dora, start.plus(Duration.ofDays(5)));
        showMembers(room("family"));
        showStorage();
        storageKnown.addListener(observable -> showStorage());
        for (ChatRoom room : model.getRooms()) {
            room.unreadCountProperty().addListener(sumUnread);
            // What the reader sets in the room's settings, the host stores per device.
            room.saveModeProperty().addListener((observable, before, mode) -> log("Stored the save setting of "
                    + room.getTitle() + ": " + (mode == ChatSaveMode.ASK ? "ask each time" : "into a folder")));
            room.saveFolderProperty().addListener((observable, before, folder) -> log("Stored the save folder of "
                    + room.getTitle() + ": " + folder));
            room.notificationSoundProperty().addListener((observable, before, sound) -> log("Stored the sound of "
                    + room.getTitle() + ": " + (sound == null || sound.equals(ChatSound.NONE) ? "none" : sound.name())
                    + " at " + Math.round(room.getVolume() * 100) + "%"));
        }
        sumUnread();
        // The reader's one switch over every chat, which the host stores per device as it stores the save setting.
        model.soundsOffProperty().addListener((observable, before, off) ->
                log("Stored the switch of the sounds: " + (off ? "every sound off" : "sounds on")));
        // Ringing has a switch of its own, which the host stores per device too; the ring tone is the shipped Ring.
        model.ringMutedProperty().addListener((observable, before, muted) ->
                log("Stored the switch of ringing: " + (muted ? "muted" : "on")));
        // The folders the reader makes and moves, the host stores account-wide.
        model.layoutProperty().addListener(observable -> log("Stored the layout of the folders"));
        // The reader shows as online while the backend has a connection and the reader's switch is on.
        model.setShowMeOnline(true);
        model.showMeOnlineProperty().addListener((observable, before, show) -> {
            showMe();
            log("Show me online: " + (show ? "on" : "off"));
        });
        connectionState.addListener((observable, before, state) -> connect(state));
        inBackground.addListener((observable, before, behind) -> {
            if (behind) {
                log("The window went to the background");
            } else {
                readerReturns();
            }
        });
        // The backend marks the room the reader opens read; the view has taken its unread count before.
        model.openRoomProperty().addListener((observable, before, room) -> {
            if (room != null && room.getUnreadCount() > 0) {
                room.setUnreadCount(0);
                log("Marked " + room.getTitle() + " read");
            }
        });
    }

    /**
     * The sum of the rooms' unread counts, the badge of the chat list's side bar tab.
     *
     * @return the sum
     */
    public ReadOnlyIntegerProperty unreadSumProperty() {
        return unreadSum.getReadOnlyProperty();
    }

    /**
     * Someone else writes in the open room, which the reader reads there: the writer types for
     * {@linkplain #TYPING 2 seconds} first, in the room's list of people typing, and the message arrives and takes the
     * writer out of the list in one step, as a backend reports both. Its unread count stays, unless the window is
     * {@linkplain #inBackgroundProperty() in the background}, where nobody reads it, or the reader opened another room
     * meanwhile. Every fourth time the others drop four photos instead, at once and without typing, a group sent file
     * after file, which counts as one unread message in the background, for its first file. Nothing happens while no
     * room is open, or the personal one, where nobody else writes.
     */
    public void messageInOpenRoom() {
        ChatRoom room = model.getOpenRoom();
        if (room == null || room.getKind() == ChatRoomKind.PERSONAL) {
            return;
        }
        ChatPerson writer = writerOf(room);
        if (dropsFiles()) {
            dropFiles(room, writer);
            return;
        }
        String text = nextArriving();
        if (!room.getTyping().contains(writer)) {
            room.getTyping().add(writer);
        }
        later(TYPING, () -> {
            room.getTyping().remove(writer);
            arrive(room, writer, text);
            if (inBackground.get() || room != model.getOpenRoom()) {
                room.setUnreadCount(room.getUnreadCount() + 1);
                log(writer.getDisplayName() + " wrote in " + room.getTitle() + ", " + room.getUnreadCount()
                        + " unread");
            } else {
                log(writer.getDisplayName() + " wrote in " + room.getTitle());
            }
        });
    }

    /**
     * The window comes back to the front: the host tells the model that the reader returns to the open room, which
     * reads its unread count anew for the line <i>New messages</i>, and then marks the room read.
     */
    private void readerReturns() {
        ChatRoom room = model.getOpenRoom();
        if (room == null) {
            log("The window came back");
            return;
        }
        int unread = room.getUnreadCount();
        model.readerReturns();
        log(model.getMe().getDisplayName() + " returns to " + room.getTitle() + ": " + unread + " new");
        if (unread > 0) {
            room.setUnreadCount(0);
            log("Marked " + room.getTitle() + " read");
        }
    }

    /**
     * Someone writes in a room that is not open, the next one in turn, the personal one left out: its unread count and
     * the sum rise. Every fourth time the others drop four photos instead, a group sent file after file, which counts
     * as one unread message once its first file is there.
     *
     * @return the room the message arrived in, or the files go to
     */
    public ChatRoom messageInAnotherRoom() {
        List<ChatRoom> rooms = model.getRooms();
        for (int tried = 0; tried < rooms.size(); tried++) {
            ChatRoom room = rooms.get(nextRoom++ % rooms.size());
            // A room with a notice, an invitation or one the reader was removed from, gets nothing new.
            if (room != model.getOpenRoom() && room.getKind() != ChatRoomKind.PERSONAL && room.getNotice() == null) {
                ChatPerson writer = writerOf(room);
                if (dropsFiles()) {
                    dropFiles(room, writer);
                    return room;
                }
                arrive(room, writer, nextArriving());
                room.setUnreadCount(room.getUnreadCount() + 1);
                log(writer.getDisplayName() + " wrote in " + room.getTitle() + ", " + room.getUnreadCount()
                        + " unread");
                return room;
            }
        }
        return null;
    }

    /**
     * Gives the room the reader is invited to its notice: Ben's invitation with <i>Accept</i> and <i>Decline</i>, which
     * the backend answers after a moment, as a host's backend does, by changing the room.
     */
    private void invite(ChatRoom room) {
        room.setNotice(new ChatNotice("Ben invites you to this room. Accept to read and write here.", List.of(
                new ChatAction.Run("Accept", () -> answer(() -> accept(room))),
                new ChatAction.Run("Decline", () -> answer(() -> decline(room))))));
    }

    /**
     * Has the backend do what the reader chose in a room after a moment, as a server answers: the stage completes once
     * it is done, and the chat's buttons wait until then.
     */
    private CompletionStage<Void> answer(Runnable step) {
        CompletableFuture<Void> done = new CompletableFuture<>();
        later(ANSWERING, () -> {
            step.run();
            done.complete(null);
        });
        return done;
    }

    /** The reader accepted the invitation: the room loses its mark and notice and says that the reader joined. */
    private void accept(ChatRoom room) {
        room.setMark(null);
        room.setNotice(null);
        room.getLines().add(new ChatLine(now, model.getMe().getDisplayName() + " joined"));
        manage(room, sample.ben);
        log("Accepted the invitation to " + room.getTitle());
    }

    /** The reader declined the invitation: the room says so and offers nothing more. */
    private void decline(ChatRoom room) {
        room.setMark("Declined");
        room.setNotice(new ChatNotice("You declined Ben's invitation."));
        offerRemoveFromList(room);
        log("Declined the invitation to " + room.getTitle());
    }

    // --- Members, new rooms and ended rooms --------------------------------------------------------------------------

    /** Who made a group of the sample: the reader most of them. */
    private ChatPerson creatorOf(ChatRoom room) {
        return switch (room.getId()) {
            case "school" -> sample.dora;
            case "climbing" -> sample.ben;
            default -> model.getMe();
        };
    }

    /** The room of an id. */
    private ChatRoom room(String id) {
        return model.getRooms().stream().filter(room -> room.getId().equals(id)).findFirst().orElseThrow();
    }

    private Map<ChatPerson, Instant> invitationsOf(ChatRoom room) {
        return invitations.computeIfAbsent(room, key -> new LinkedHashMap<>());
    }

    /** The backend keeps the room's creator and shows its members and actions. */
    private void manage(ChatRoom room, ChatPerson creator) {
        creators.put(room, creator);
        showMembers(room);
    }

    /**
     * Shows the room's members, its open invitations and the actions the reader may take: in a room the reader made,
     * Remove for the others, Withdraw for an invitation, and Invite, Rename and Delete room for the room; in another,
     * Leave room.
     */
    private void showMembers(ChatRoom room) {
        ChatPerson me = model.getMe();
        ChatPerson creator = creators.get(room);
        boolean mine = creator == me;
        List<ChatMemberLine> lines = new ArrayList<>();
        for (ChatPerson member : room.getMembers()) {
            List<ChatAction> actions = mine && member != me
                    ? List.of(new ChatAction.Confirm("Remove", "Remove " + member.getDisplayName() + " from "
                            + room.getTitle() + "?", () -> answer(() -> removeMember(room, member))))
                    : List.of();
            lines.add(new ChatMemberLine(member, member == creator ? "Creator" : "Member", actions));
        }
        invitationsOf(room).forEach((person, until) -> lines.add(new ChatMemberLine(person,
                "Invited until " + DAY.format(until),
                mine ? List.of(new ChatAction.Run("Withdraw", () -> answer(() -> withdraw(room, person))))
                        : List.of())));
        room.getMemberLines().setAll(lines);
        List<ChatAction> actions = new ArrayList<>();
        if (mine) {
            List<ChatPerson> invitable = getOthers().stream()
                    .filter(person -> !room.getMembers().contains(person) && !invitationsOf(room).containsKey(person))
                    .toList();
            if (!invitable.isEmpty()) {
                actions.add(new ChatAction.AskPersons("Invite", invitable,
                        persons -> answer(() -> invite(room, persons))));
            }
            actions.add(new ChatAction.AskName("Rename", room.getTitle(), name -> answer(() -> rename(room, name))));
            actions.add(new ChatAction.Confirm("Delete room", "Delete " + room.getTitle()
                    + " for everyone? Nobody can write in it afterwards.", true,
                    () -> answer(() -> end(room, "Deleted", "You deleted this room."))));
        } else {
            actions.add(new ChatAction.Confirm("Leave room", "Leave " + room.getTitle()
                    + "? You will no longer get its messages.", true,
                    () -> answer(() -> end(room, "Left", "You left this room."))));
        }
        room.getRoomActions().setAll(actions);
    }

    private void removeMember(ChatRoom room, ChatPerson member) {
        room.getMembers().remove(member);
        room.getLines().add(new ChatLine(now, model.getMe().getDisplayName() + " removed " + member.getDisplayName()));
        showMembers(room);
        log("Removed " + member.getDisplayName() + " from " + room.getTitle());
    }

    private void withdraw(ChatRoom room, ChatPerson person) {
        invitationsOf(room).remove(person);
        showMembers(room);
        log("Withdrew the invitation of " + person.getDisplayName() + " to " + room.getTitle());
    }

    private void invite(ChatRoom room, List<ChatPerson> persons) {
        for (ChatPerson person : persons) {
            invitationsOf(room).put(person, now.plus(Duration.ofDays(7)));
        }
        room.getLines().add(new ChatLine(now, model.getMe().getDisplayName() + " invited " + names(persons)));
        showMembers(room);
        log("Invited " + names(persons) + " to " + room.getTitle());
    }

    private void rename(ChatRoom room, String name) {
        String before = room.getTitle();
        room.setTitle(name);
        room.getLines().add(new ChatLine(now, model.getMe().getDisplayName() + " renamed the room to " + name));
        showMembers(room);
        log("Renamed " + before + " to " + name);
    }

    /** The room ended for the reader: deleted or left. It keeps what was written and offers Remove from list. */
    private void end(ChatRoom room, String mark, String notice) {
        offerRemoveFromList(room);
        room.setMark(mark);
        room.setNotice(new ChatNotice(notice));
        room.getMemberLines().clear();
        room.getRoomActions().clear();
        log(mark + ": " + room.getTitle());
    }

    /**
     * Makes a room, as the chat list's New room asks: the reader its creator and only member, the persons chosen
     * invited for a week; the room opens.
     *
     * @param name    the room's name
     * @param persons the persons to invite
     */
    public void createRoom(String name, List<ChatPerson> persons) {
        ChatPerson me = model.getMe();
        ChatRoom room = new ChatRoom("new-" + nextNewRoom++, ChatRoomKind.GROUP, name);
        room.getMembers().add(me);
        room.getLines().add(new ChatLine(now, me.getDisplayName() + " made the room"));
        for (ChatPerson person : persons) {
            invitationsOf(room).put(person, now.plus(Duration.ofDays(7)));
        }
        if (!persons.isEmpty()) {
            room.getLines().add(new ChatLine(now, me.getDisplayName() + " invited " + names(persons)));
        }
        room.unreadCountProperty().addListener(sumUnread);
        model.getRooms().add(room);
        manage(room, me);
        model.setOpenRoom(room);
        log("Made the room " + name + (persons.isEmpty() ? "" : ", invited " + names(persons)));
    }

    /** A room that ended for the reader offers Remove from list in the chat list's context menu. */
    private void offerRemoveFromList(ChatRoom room) {
        room.getListActions().setAll(new ChatAction.Run("Remove from list", () -> {
            removeFromList(room);
            return CompletableFuture.completedFuture(null);
        }));
    }

    /**
     * Takes an ended room out of the list, as its Remove from list asks: the host forgets it on this device at once,
     * and closes it while it is open.
     */
    private void removeFromList(ChatRoom room) {
        if (model.getOpenRoom() == room) {
            model.setOpenRoom(null);
        }
        model.getRooms().remove(room);
        room.unreadCountProperty().removeListener(sumUnread);
        sumUnread();
        log("Removed " + room.getTitle() + " from the list");
    }

    /** The persons' display names, joined. */
    private static String names(List<ChatPerson> persons) {
        return String.join(", ", persons.stream().map(ChatPerson::getDisplayName).toList());
    }

    /** One of the room's members besides the reader, the next in turn. */
    private ChatPerson writerOf(ChatRoom room) {
        List<ChatPerson> others = new ArrayList<>(room.getMembers());
        others.remove(model.getMe());
        return others.get(nextWriter++ % others.size());
    }

    /** Whether the others drop files this time instead of writing, every fourth time. */
    private boolean dropsFiles() {
        return ++fromOthers % DROP_EVERY == 0;
    }

    /**
     * Another member drops photos into a room, as a device sends a group: the first arrives at once, and each of the
     * others once the one before is the sender's message, every message with the group. The room counts it as one
     * unread message, for its first file.
     */
    private void dropFiles(ChatRoom room, ChatPerson sender) {
        List<SampleFile> photos = new ArrayList<>();
        for (SampleFile photo : DROPPED) {
            photos.add(new SampleFile(photo.name().formatted(nextPhoto++), photo.size(), photo.type()));
        }
        announce(room, sender, new ChatFileGroup(UUID.randomUUID().toString(), photos.size()), photos);
        log("A device of " + sender.getDisplayName() + " sends " + photos.size() + " files to " + room.getTitle());
    }

    /** The next text the others write. */
    private String nextArriving() {
        return ARRIVING.get(nextText++ % ARRIVING.size());
    }

    /** Sets the sum of the rooms' unread counts. */
    private void sumUnread() {
        int sum = 0;
        for (ChatRoom room : model.getRooms()) {
            sum += room.getUnreadCount();
        }
        unreadSum.set(sum);
    }

    /**
     * The model the page's chat list and chat view share.
     *
     * @return the model
     */
    public ChatModel getModel() {
        return model;
    }

    /**
     * The people besides the reader, whose presence the page switches.
     *
     * @return the others, by id
     */
    public List<ChatPerson> getOthers() {
        return sample.others();
    }

    /**
     * What the host did, newest first, each line with its time: what it sent, stored, saved, opened.
     *
     * @return the log
     */
    public ObservableList<String> getLog() {
        return log;
    }

    /**
     * The simulated time.
     *
     * @return the time now
     */
    public Instant now() {
        return now;
    }

    /**
     * Moves the simulated time on and does what is due: what the backend answers.
     *
     * @param elapsed how long
     */
    public void advance(Duration elapsed) {
        now = now.plus(elapsed);
        ChatConnection connection = model.getConnection();
        if (connection.getState() == ChatConnection.State.RECONNECTING && !now.isBefore(connection.getNextTry())) {
            // The try failed: the next one comes later.
            model.setConnection(ChatConnection.reconnecting(now.plus(RECONNECT_PAUSE), SERVER_SILENT));
        }
        runDue();
        transfers.tick(elapsed);
        moveArrivals(elapsed);
    }

    /**
     * Another device sends a file into the open room: a device of one of the room's others, or in the personal room
     * another device of the reader's own. The backend announces it at once, without its name and type, and its bytes
     * arrive on the simulated clock at the transfers' speed while the connection is there; once all are there it
     * becomes the sender's message with the file, and with {@link #breakOffProperty() breakOff} on the upload is
     * dropped halfway. Either way the host takes the arriving file out of the room.
     *
     * @return the arriving file, null while no room is open
     */
    public ChatArrivingFile fileFromAnotherDevice() {
        ChatRoom room = model.getOpenRoom();
        if (room == null) {
            return null;
        }
        ChatPerson sender = room.getKind() == ChatRoomKind.PERSONAL ? model.getMe() : writerOf(room);
        SampleFile sample = FROM_ANOTHER_DEVICE.get(nextFromAnotherDevice++ % FROM_ANOTHER_DEVICE.size());
        ChatArrivingFile file = announce(room, sender, null, List.of(sample));
        log("A device of " + sender.getDisplayName() + " sends a file of " + size(sample.size()) + " to "
                + room.getTitle());
        return file;
    }

    /**
     * A device of the sender announces the first of the files in the room, as the backend tells it, without its name
     * and type: its bytes arrive from now on, and the files after it follow one at a time, each once the one before
     * is the sender's message, all with the group, or none.
     *
     * @return the arriving file
     */
    private ChatArrivingFile announce(ChatRoom room, ChatPerson sender, ChatFileGroup group, List<SampleFile> files) {
        ChatArrivingFile file = new ChatArrivingFile(sender, files.getFirst().size(), now);
        room.getArrivingFiles().add(file);
        arrivals.add(new Arrival(file, room, group, files));
        return file;
    }

    /**
     * The bytes of the files other devices send arrive, while the connection is there: a file all of whose bytes are
     * there becomes its sender's message, one that breaks off is dropped.
     */
    private void moveArrivals(Duration elapsed) {
        if (!model.getConnection().isConnected()) {
            return;
        }
        double bytes = transferSpeed.get().bytesPerSecond() * elapsed.toNanos() / 1e9;
        for (Arrival arrival : List.copyOf(arrivals)) {
            ChatArrivingFile file = arrival.file();
            long size = file.getSize();
            long arrived = Math.min(size, file.getBytesArrived() + Math.round(bytes));
            if (breakOff.get() && arrived >= size / 2) {
                arrivals.remove(arrival);
                arrival.room().getArrivingFiles().remove(file);
                log("The upload of a file from a device of " + file.getSender().getDisplayName() + " broke off");
            } else {
                file.setBytesArrived(arrived);
                if (arrived >= size) {
                    arrivals.remove(arrival);
                    attach(arrival);
                }
            }
        }
    }

    /**
     * All of a file another device sends is there: it arrives as its sender's message with the file and its group,
     * read in the open room, unread in another, and the host takes the arriving file out of the room. A group counts
     * as one unread message, for its first message the reader has not seen. The next file of the group, if any, is
     * announced then.
     */
    private void attach(Arrival arrival) {
        ChatRoom room = arrival.room();
        ChatPerson sender = arrival.file().getSender();
        SampleFile sample = arrival.files().getFirst();
        ChatFileGroup group = arrival.group();
        ChatFile file = new ChatFile(sample.name(), sample.size(), sample.type(), sender, now, group);
        room.getMessages().add(new ChatMessage(nextNumber(room), sender, now, null, file));
        room.getFiles().add(file);
        room.getArrivingFiles().remove(arrival.file());
        // A file of a group counts only as the group's first message that the reader has not seen.
        boolean counts = group == null || groupsCounted.add(group.id());
        if ((room != model.getOpenRoom() || inBackground.get()) && sender != model.getMe() && counts) {
            room.setUnreadCount(room.getUnreadCount() + 1);
        }
        log(sender.getDisplayName() + " sent " + sample.name() + " to " + room.getTitle());
        if (arrival.files().size() > 1) {
            announce(room, sender, group, arrival.files().subList(1, arrival.files().size()));
        }
    }

    // --- The view's handlers ---------------------------------------------------------------------------------------

    /**
     * Sends a text, the chat view's {@code onSend}: after a moment it arrives as the reader's message, and the stage
     * completes; it fails with a reason while {@link #failSendingProperty() failSending} is on. In a group, another
     * member gives the message a heart {@linkplain #REACTING a few seconds} after it arrived.
     *
     * @param room     the room
     * @param markdown the text
     * @return the stage of the sending
     */
    public CompletionStage<Void> send(ChatRoom room, String markdown) {
        typingEnds(room);
        CompletableFuture<Void> sent = new CompletableFuture<>();
        later(SENDING, () -> {
            if (failSending.get()) {
                sent.completeExceptionally(new IOException("the server did not answer in time."));
                log("Could not send a message to " + room.getTitle());
                return;
            }
            ChatMessage message = arrive(room, model.getMe(), markdown);
            log("Sent a message to " + room.getTitle());
            sent.complete(null);
            if (room.getKind() == ChatRoomKind.GROUP) {
                later(REACTING, () -> memberReacts(room, message));
            }
        });
        return sent;
    }

    /**
     * Sends a secret, the chat view's {@code onSendSecret}: after a moment it arrives as the reader's secret, and the
     * stage completes; it fails with a reason while {@link #failSendingProperty() failSending} is on. The log names the
     * room, never the value.
     *
     * @param room   the room
     * @param secret the secret, its label and its value
     * @return the stage of the sending
     */
    public CompletionStage<Void> sendSecret(ChatRoom room, ChatContent.Secret secret) {
        typingEnds(room);
        CompletableFuture<Void> sent = new CompletableFuture<>();
        later(SENDING, () -> {
            if (failSending.get()) {
                sent.completeExceptionally(new IOException("the server did not answer in time."));
                log("Could not send a secret to " + room.getTitle());
                return;
            }
            room.getMessages().add(new ChatMessage(nextNumber(room), model.getMe(), now, secret));
            log("Sent a secret to " + room.getTitle());
            sent.complete(null);
        });
        return sent;
    }

    /**
     * Sends a reply, the chat view's {@code onReply}, as a backend does, with the original's number: after a moment it
     * arrives as the reader's message, a text or a secret, with its {@link ChatReplyTo} of that number, as the server
     * delivers it, and the stage completes; it fails with a reason while {@link #failSendingProperty() failSending} is
     * on. The log names the room and the original's number, never a secret's value. In a group, another member gives
     * the reply a heart {@linkplain #REACTING a few seconds} after it arrived, as a text's.
     *
     * @param reply the room, the content and the original
     * @return the stage of the sending
     */
    public CompletionStage<Void> reply(ChatReply reply) {
        ChatRoom room = reply.room();
        long original = reply.original().getNumber();
        typingEnds(room);
        CompletableFuture<Void> sent = new CompletableFuture<>();
        later(SENDING, () -> {
            if (failSending.get()) {
                sent.completeExceptionally(new IOException("the server did not answer in time."));
                log("Could not send a reply to " + room.getTitle());
                return;
            }
            ChatMessage message = new ChatMessage(nextNumber(room), model.getMe(), now, reply.content());
            message.setReplyTo(new ChatReplyTo(original, null));
            room.getMessages().add(message);
            log("Replied to message " + original + " in " + room.getTitle());
            sent.complete(null);
            if (room.getKind() == ChatRoomKind.GROUP) {
                later(REACTING, () -> memberReacts(room, message));
            }
        });
        return sent;
    }

    /**
     * Rings a room, the chat view's {@code onRing}: after a moment the ring arrives as the reader's ring message, runs
     * as the room's outgoing ring, and the stage completes; it fails with a reason while
     * {@link #failSendingProperty() failSending} is on. A few seconds later the room's first other member answers that
     * they are coming, while the ring still runs; in the personal conversation nobody does. The ring runs until the
     * reader ends it or deletes it.
     *
     * @param room the room
     * @return the stage of the ring's sending
     */
    public CompletionStage<Void> ring(ChatRoom room) {
        CompletableFuture<Void> sent = new CompletableFuture<>();
        later(SENDING, () -> {
            if (failSending.get()) {
                sent.completeExceptionally(new IOException("the server did not answer in time."));
                log("Could not ring " + room.getTitle());
                return;
            }
            ChatMessage ring = new ChatMessage(nextNumber(room), model.getMe(), now, new ChatContent.Ring());
            room.getMessages().add(ring);
            room.setOutgoingRing(ring);
            log("Rang " + room.getTitle());
            sent.complete(null);
            later(COMING, () -> memberComes(room, ring));
        });
        return sent;
    }

    /** The first other member of a room answers the reader's ring that still runs: they are coming. */
    private void memberComes(ChatRoom room, ChatMessage ring) {
        ChatPerson member = room.getMembers().stream()
                .filter(person -> person != model.getMe())
                .findFirst()
                .orElse(null);
        if (member != null && room.getOutgoingRing() == ring) {
            ring.getRingAnswers().put(member, ChatRingAnswer.COMING);
            log(member.getDisplayName() + " is coming to " + room.getTitle());
        }
    }

    /**
     * Ends the reader's ring that runs in a room, the chat view's {@code onEndRing}: the backend ends it at once.
     *
     * @param room the room
     */
    public void endRing(ChatRoom room) {
        if (room.getOutgoingRing() != null) {
            room.setOutgoingRing(null);
            log("Ended the ring in " + room.getTitle());
        }
    }

    /**
     * Anna rings the reader, the page's button <i>Anna rings</i>: in the open room while she is one of its members and
     * it has no notice, else in her direct conversation. Her ring arrives as her ring message, which counts as unread
     * unless the reader sees the room, and rings for the reader as an incoming ringing of the model, until the reader
     * answers it or after {@linkplain #RING_TIME 30 seconds} the backend makes it missed.
     *
     * @return the ringing
     */
    public ChatRinging annaRings() {
        ChatPerson anna = sample.anna;
        ChatRoom room = annasRoom();
        ChatMessage ring = new ChatMessage(nextNumber(room), anna, now, new ChatContent.Ring());
        room.getMessages().add(ring);
        if (inBackground.get() || room != model.getOpenRoom()) {
            room.setUnreadCount(room.getUnreadCount() + 1);
        }
        ChatRinging ringing = new ChatRinging(room, ring, anna, ChatRinging.Kind.INCOMING, null);
        model.getRingings().add(ringing);
        log("Anna rings " + room.getTitle());
        later(RING_TIME, () -> {
            if (model.getRingings().contains(ringing) && !ringing.isMissed()) {
                ringing.setMissed(true);
                log("Nobody answered Anna's ring in " + room.getTitle());
            }
        });
        return ringing;
    }

    /** Where Anna does something: the open room while she is in it and it has no notice, else her direct one. */
    private ChatRoom annasRoom() {
        ChatRoom open = model.getOpenRoom();
        return open != null && open.getMembers().contains(sample.anna) && open.getNotice() == null ? open
                : room("anna");
    }

    /**
     * Takes the reader's answer to what rings, the chat view's {@code onRingAnswer}: the ringing leaves the model, and
     * the backend puts the reader's answer to the ring under the reader, as the others' devices show it; null drops a
     * missed ringing, and stopped, the answer of the reader's own other device, shows nothing.
     *
     * @param ringing the ringing
     * @param answer  the reader's answer, null for a missed ringing the reader drops
     */
    public void answerRing(ChatRinging ringing, ChatRingAnswer answer) {
        model.getRingings().remove(ringing);
        String whose = ringing.getCaller().getDisplayName() + "'s";
        String where = " ring in " + ringing.getRoom().getTitle();
        String me = model.getMe().getDisplayName();
        if (answer == null) {
            log("Dropped " + whose + " missed" + where);
        } else if (answer == ChatRingAnswer.STOPPED) {
            log("Stopped " + whose + where + " on this device");
        } else {
            ringing.getRing().getRingAnswers().put(model.getMe(), answer);
            log(me + (answer == ChatRingAnswer.COMING ? " is coming to " : ": not now to ") + whose + where);
        }
    }

    /**
     * Passes the reader's typing on, the chat view's {@code onTyping}, as a backend sends it to the others in the
     * room: the log says when the reader starts writing in a room and when the reader stops, but not every keepalive,
     * which would bury the rest.
     *
     * @param room   the room the reader writes in
     * @param typing whether the reader writes
     */
    public void typing(ChatRoom room, boolean typing) {
        String reader = model.getMe().getDisplayName();
        if (!typing) {
            typingEnds(room);
            log(reader + " stopped typing in " + room.getTitle());
        } else if (readerTypingIn != room) {
            readerTypingIn = room;
            log(reader + " is typing in " + room.getTitle());
        }
    }

    /** The reader's typing in the room ends, as a message the reader sends there ends it, without a call. */
    private void typingEnds(ChatRoom room) {
        if (readerTypingIn == room) {
            readerTypingIn = null;
        }
    }

    /**
     * Loads older messages, the chat view's {@code onLoadOlder}: after the {@link #olderDelayProperty() delay} the
     * next {@value #OLDER_PAGE} older messages arrive in front of the loaded ones, and the stage completes; it fails
     * with a reason while {@link #failOlderProperty() failOlder} is on.
     *
     * @param room the room
     * @return the stage of the load
     */
    public CompletionStage<Void> loadOlder(ChatRoom room) {
        CompletableFuture<Void> loaded = new CompletableFuture<>();
        later(olderDelay.get().duration(), () -> {
            if (failOlder.get()) {
                loaded.completeExceptionally(new IOException(SERVER_SILENT));
                log("Could not load older messages of " + room.getTitle());
                return;
            }
            List<ChatMessage> older = sample.older().getOrDefault(room, new ArrayList<>());
            List<ChatMessage> page = new ArrayList<>(older.subList(Math.max(0, older.size() - OLDER_PAGE),
                    older.size()));
            older.removeAll(page);
            room.getMessages().addAll(0, page);
            room.setHasOlder(!older.isEmpty());
            log("Loaded " + page.size() + " older messages of " + room.getTitle());
            loaded.complete(null);
        });
        return loaded;
    }

    /**
     * Sends files, the chat view's {@code onSendFiles}: each becomes an upload of the room, the reader's, with its
     * name, size and type from the disk, and goes into the backend's queue; a folder is left out. Two or more files
     * sent together get one group, a fresh id and their number, which their messages carry, so that the view shows
     * them as one entry. Nothing is read.
     *
     * @param room  the room
     * @param paths the files
     */
    public void sendFiles(ChatRoom room, List<Path> paths) {
        List<Path> files = paths.stream()
                .filter(path -> !Files.isDirectory(path) && path.getFileName() != null)
                .toList();
        ChatFileGroup group = files.size() < 2 ? null
                : new ChatFileGroup(UUID.randomUUID().toString(), files.size());
        for (Path path : files) {
            long size;
            try {
                size = Files.size(path);
            } catch (IOException unreadable) {
                size = 0;
            }
            upload(room, path.getFileName().toString(), size, typeOf(path), group);
        }
    }

    /**
     * Sends three sample files into the open room, without choosing files on the disk: a video larger than the
     * backend takes, a document and an archive, which waits for the document.
     */
    public void sendSampleFiles() {
        ChatRoom room = model.getOpenRoom();
        if (room == null) {
            return;
        }
        upload(room, "holiday-video-4k.mp4", 1_400_000_000L, "video/mp4", null);
        upload(room, "minutes-2026-12-08.pdf", 2_300_000, "application/pdf", null);
        upload(room, "climbing-photos.zip", 64_000_000, "application/zip", null);
    }

    /**
     * Returns the name of the reader's file the backend keeps already that the page's own source of files offers next,
     * as an application's dialog of the reader's files would list it.
     *
     * @return the file's name
     */
    public String getOwnFile() {
        return OWN_FILES.get(nextOwnFile % OWN_FILES.size()).name();
    }

    /**
     * Shares the reader's file of {@link #getOwnFile()} into the room, as an application does with a file the reader
     * chose in the dialog of its own source of files: after a moment it arrives as the reader's message with the file,
     * without an upload, since the backend keeps its bytes already, and without counting for the storage again. The
     * next file is offered then. While {@link #failSendingProperty() failSending} is on it is not shared.
     *
     * @param room the room
     */
    public void shareOwnFile(ChatRoom room) {
        SampleFile own = OWN_FILES.get(nextOwnFile++ % OWN_FILES.size());
        later(SENDING, () -> {
            if (failSending.get()) {
                log("Could not share a file to " + room.getTitle());
                return;
            }
            ChatFile file = new ChatFile(own.name(), own.size(), own.type(), model.getMe(), now);
            room.getMessages().add(new ChatMessage(nextNumber(room), model.getMe(), now, null, file));
            room.getFiles().add(file);
            log("Shared " + own.name() + " from the reader's files to " + room.getTitle());
        });
    }

    /**
     * Cancels a file's transfer, the chat view's {@code onCancel}: a file sent is not sent, a save leaves nothing.
     *
     * @param file the file
     */
    public void cancel(ChatFile file) {
        transfers.cancel(file);
    }

    /**
     * Starts a file's transfer again from the start, the chat view's {@code onRetry}.
     *
     * @param file the file
     */
    public void retry(ChatFile file) {
        transfers.retry(file);
    }

    /**
     * Takes the card of a file that was not sent away, the chat view's {@code onDismiss}.
     *
     * @param file the file
     */
    public void dismiss(ChatFile file) {
        for (ChatRoom room : model.getRooms()) {
            if (room.getUploads().remove(file)) {
                transfers.forget(file);
                log("Closed the card of " + file.getName());
            }
        }
    }

    /**
     * Saves a file to a path, the chat view's {@code onSave}: it goes into the backend's queue of saves and ends saved
     * to the path. Nothing is written.
     *
     * @param file   the file
     * @param target where to
     */
    public void save(ChatFile file, Path target) {
        log("Saving " + file.getName() + " to " + target);
        transfers.save(file, target);
    }

    /**
     * Opens a saved file, the chat view's {@code onOpenFile}: only logged, as the simulated save wrote nothing.
     *
     * @param file the file
     */
    public void openFile(ChatFile file) {
        log("Open " + file.getSavedTo() + " (not run: nothing was written)");
    }

    /**
     * Shows a saved file's folder, the chat view's {@code onShowInFolder}: only logged.
     *
     * @param file the file
     */
    public void showInFolder(ChatFile file) {
        Path saved = file.getSavedTo();
        log("Show " + (saved == null || saved.getParent() == null ? saved : saved.getParent()) + " (not run)");
    }

    /**
     * Opens a link of a message, the chat view's {@code onOpenLink}: only logged, the showcase opens no browser.
     *
     * @param address the link's address
     */
    public void openLink(String address) {
        log("Open the link " + address + " (not run)");
    }

    /**
     * Gives the reader's reaction to a message, the chat view's {@code onReact}, as an application does: it writes the
     * reaction into the message's map at once, or takes the reader out for none, and tells the backend, here the log.
     *
     * @param message  the message
     * @param reaction the reader's new reaction, null when the reader took theirs back
     */
    public void react(ChatMessage message, ChatReaction reaction) {
        ChatPerson reader = model.getMe();
        if (reaction == null) {
            message.getReactions().remove(reader);
        } else {
            message.getReactions().put(reader, reaction);
        }
        for (ChatRoom room : model.getRooms()) {
            if (room.getMessages().contains(message)) {
                log(reaction == null ? "Took a reaction back in " + room.getTitle()
                        : "Reacted with " + reaction.getId() + " in " + room.getTitle());
            }
        }
    }

    /** The first other member of a group gives the reader's message a heart, as the backend reports it. */
    private void memberReacts(ChatRoom room, ChatMessage message) {
        ChatPerson member = room.getMembers().stream()
                .filter(person -> person != model.getMe())
                .findFirst()
                .orElse(null);
        if (member != null) {
            message.getReactions().put(member, ChatReaction.HEART);
            log(member.getDisplayName() + " reacted with " + ChatReaction.HEART.getId() + " in " + room.getTitle());
        }
    }

    /**
     * Marks the reader's message as important or takes the mark off, the chat view's {@code onMarkImportant}, as an
     * application does: it gives the message its importance at once, which asks the room's others to read it, and tells
     * the backend, here the log. The others read it one after the other, each {@linkplain #READING a few seconds}
     * after the one before, until the reader takes the mark off or deletes the message.
     *
     * @param message   the message, of a group of files the one that stands for it
     * @param important whether it is to be important
     */
    public void markImportant(ChatMessage message, boolean important) {
        ChatRoom room = roomOf(message);
        if (!important) {
            message.setImportance(null);
            log("Took the important mark off a message in " + room.getTitle());
            return;
        }
        List<ChatPerson> asked = new ArrayList<>(room.getMembers());
        asked.remove(model.getMe());
        log("Marked a message in " + room.getTitle() + " as important");
        readOn(room, message, new ChatImportance(asked, List.of()));
    }

    /**
     * Gives a message its importance, which the next of the people asked reads after a while, unless the message has
     * another one by then.
     */
    private void readOn(ChatRoom room, ChatMessage message, ChatImportance importance) {
        message.setImportance(importance);
        int read = importance.readBy().size();
        if (read == importance.asked().size()) {
            return;
        }
        later(READING, () -> {
            // The same object, not an equal one: a mark taken off and set again starts anew.
            if (message.getImportance() == importance && message.getDeletedAt() == null) {
                log(importance.asked().get(read).getDisplayName() + " read the important message in "
                        + room.getTitle());
                readOn(room, message, new ChatImportance(importance.asked(), importance.asked().subList(0, read + 1)));
            }
        });
    }

    /**
     * Gives the importance a deleted message carried for its group of files to the group's first message that is left;
     * without one, or outside a group, it stays with the deleted message, where it counts no more.
     */
    private void passImportanceOn(ChatRoom room, ChatMessage deleted) {
        ChatImportance importance = deleted.getImportance();
        ChatFileGroup group = deleted.getFile() == null ? null : deleted.getFile().getGroup();
        if (importance == null || group == null) {
            return;
        }
        room.getMessages().stream()
                .filter(other -> other.getDeletedAt() == null && other.getFile() != null
                        && group.equals(other.getFile().getGroup()))
                .findFirst()
                .ifPresent(left -> {
                    deleted.setImportance(null);
                    readOn(room, left, importance);
                });
    }

    /**
     * Anna marks one of her messages as important, the page's button <i>Anna marks a message</i>: in the open room while
     * she is one of its members and it has no notice, else in her direct conversation, as with
     * {@linkplain #annaRings() her ring}. It is her newest loaded message that is not important yet, so the next press
     * marks an older one; of a group of files its first message stands for the group. The others are asked to read it,
     * and of them only the reader does, by the bar above the input.
     *
     * @return the message, null when all of hers are important already
     */
    public ChatMessage annaMarksAMessage() {
        ChatRoom room = annasRoom();
        ChatMessage marked = room.getMessages().reversed().stream()
                .filter(message -> message.getAuthor() == sample.anna && message.getImportance() == null
                        && message.getDeletedAt() == null && !(message.getContent() instanceof ChatContent.Ring)
                        && standsForItself(room, message))
                .findFirst()
                .orElse(null);
        if (marked == null) {
            log("Anna has no other message to mark in " + room.getTitle());
            return null;
        }
        List<ChatPerson> asked = new ArrayList<>(room.getMembers());
        asked.remove(sample.anna);
        marked.setImportance(new ChatImportance(asked, List.of()));
        log("Anna marked a message in " + room.getTitle() + " as important");
        return marked;
    }

    /** Whether a message is in no group of files, or the first of its group, which stands for the group. */
    private static boolean standsForItself(ChatRoom room, ChatMessage message) {
        ChatFileGroup group = message.getFile() == null ? null : message.getFile().getGroup();
        return group == null || room.getMessages().stream()
                .filter(other -> other.getFile() != null && group.equals(other.getFile().getGroup()))
                .findFirst().orElseThrow() == message;
    }

    /**
     * Takes that the reader read an important message, the chat view's {@code onImportantRead}: after
     * {@linkplain #ANSWERING a moment} the backend gives it as read by the reader, and the bar above the input shows the
     * next one.
     *
     * @param message the message
     */
    public void importantRead(ChatMessage message) {
        later(ANSWERING, () -> {
            ChatImportance importance = message.getImportance();
            ChatPerson me = model.getMe();
            // Anna may have taken the mark off meanwhile, or the reader's other press came first.
            if (importance == null || importance.readBy().contains(me)) {
                return;
            }
            List<ChatPerson> readBy = new ArrayList<>(importance.readBy());
            readBy.add(me);
            message.setImportance(new ChatImportance(importance.asked(), readBy));
            log(me.getDisplayName() + " read the important message in " + roomOf(message).getTitle());
        });
    }

    /** The room that holds a message. */
    private ChatRoom roomOf(ChatMessage message) {
        return model.getRooms().stream()
                .filter(room -> room.getMessages().contains(message))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Deletes the reader's message for everyone, the chat view's {@code onDelete}: it stays as a placeholder with the
     * time of its deletion, its file leaves the room's files, a file of the reader's frees its storage, and a ring of
     * the reader's that runs ends. An importance it carried for its group of files goes to the group's first message
     * that is left, and the others read on.
     *
     * @param message the message
     */
    public void delete(ChatMessage message) {
        message.setDeletedAt(now);
        ChatFile file = message.getFile();
        for (ChatRoom room : model.getRooms()) {
            if (room.getMessages().contains(message)) {
                if (file != null) {
                    room.getFiles().remove(file);
                }
                if (room.getOutgoingRing() == message) {
                    room.setOutgoingRing(null);
                }
                passImportanceOn(room, message);
                log("Deleted a message in " + room.getTitle());
            }
        }
        if (file != null) {
            transfers.forget(file);
            if (file.getSender() == model.getMe()) {
                storage -= file.getSize();
                showStorage();
            }
        }
    }

    // --- The page's switches ---------------------------------------------------------------------------------------

    /**
     * Whether the window is in the background, where the reader reads nothing: what others write in the open room
     * stays unread until the window comes back, when the host tells the model that the reader returns.
     *
     * @return the switch
     */
    public BooleanProperty inBackgroundProperty() {
        return inBackground;
    }

    /**
     * Whether the host knows the reader's storage use and limit, which the tab <i>Files</i> shows.
     *
     * @return the switch
     */
    public BooleanProperty storageKnownProperty() {
        return storageKnown;
    }

    /**
     * How fast files move.
     *
     * @return the switch
     */
    public ObjectProperty<TransferSpeed> transferSpeedProperty() {
        return transferSpeed;
    }

    /**
     * Whether the backend refuses every file sent for the reader's full storage.
     *
     * @return the switch
     */
    public BooleanProperty refuseUploadsProperty() {
        return refuseUploads;
    }

    /**
     * Whether every transfer, sent or saved, breaks off halfway.
     *
     * @return the switch
     */
    public BooleanProperty breakOffProperty() {
        return breakOff;
    }

    /**
     * The state of the backend's connection, which the host sets as the model's connection, with a reason and a next
     * try where the state has them.
     *
     * @return the switch
     */
    public ObjectProperty<ChatConnection.State> connectionStateProperty() {
        return connectionState;
    }

    /**
     * How long the backend takes to load older messages.
     *
     * @return the delay
     */
    public ObjectProperty<LoadDelay> olderDelayProperty() {
        return olderDelay;
    }

    /**
     * Whether loading older messages fails, so that the view offers <i>Try again</i>.
     *
     * @return the switch
     */
    public BooleanProperty failOlderProperty() {
        return failOlder;
    }

    /**
     * Whether the backend refuses every text sent, so that the view shows why it was not sent.
     *
     * @return the switch
     */
    public BooleanProperty failSendingProperty() {
        return failSending;
    }

    // --- The backend -----------------------------------------------------------------------------------------------

    /** The backend's connection changes: the model's connection, and whether the reader shows as online. */
    private void connect(ChatConnection.State state) {
        model.setConnection(switch (state) {
            case CONNECTED -> ChatConnection.connected();
            case RECONNECTING -> ChatConnection.reconnecting(now.plus(RECONNECT_PAUSE), SERVER_SILENT);
            case NOT_CONNECTED -> ChatConnection.notConnected();
            case WAITING_FOR_CONFIRMATION -> ChatConnection.waitingForConfirmation();
            case STOPPED -> ChatConnection.stopped("the server refused this device's key.");
        });
        showMe();
        log("Connection: " + state.name().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    /** A file of the reader's, of a group or none, becomes an upload of a room and goes into the queue. */
    private void upload(ChatRoom room, String name, long size, String type, ChatFileGroup group) {
        ChatFile file = new ChatFile(name, size, type, model.getMe(), now, group);
        room.getUploads().add(file);
        log("Sending " + name + " to " + room.getTitle());
        transfers.send(file, room);
    }

    /** A file's type by the end of its name, else as the system knows it. */
    private static String typeOf(Path path) {
        String type = URLConnection.guessContentTypeFromName(path.getFileName().toString());
        if (type == null) {
            try {
                type = Files.probeContentType(path);
            } catch (IOException unknown) {
                type = null;
            }
        }
        return type == null ? "application/octet-stream" : type;
    }

    /** A size as people read it: 18 KB, 2.3 MB, 1.4 GB. */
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
        return String.format(Locale.ROOT, "%.1f GB", bytes / 1_000_000_000.0);
    }

    /** The storage the model shows, while it is known. */
    private void showStorage() {
        model.setStorageUsed(storageKnown.get() ? storage : -1);
        model.setStorageLimit(storageKnown.get() ? STORAGE_LIMIT : -1);
    }

    /** What the transfers ask of the backend, and what it does when a file is there. */
    private final class TransferBackend implements SimulatedTransfers.Backend {

        @Override
        public Instant now() {
            return now;
        }

        @Override
        public boolean connected() {
            return model.getConnection().isConnected();
        }

        @Override
        public String connectionLost() {
            String reason = model.getConnection().getReason();
            return reason == null ? "not connected." : reason;
        }

        @Override
        public double bytesPerSecond() {
            return transferSpeed.get().bytesPerSecond();
        }

        @Override
        public String refusal(ChatFile file) {
            if (file.getSize() > MAX_FILE) {
                return "the file has " + size(file.getSize()) + ", more than the 1 GB"
                        + " the server takes.";
            }
            return refuseUploads.get() ? "your storage is full." : null;
        }

        @Override
        public boolean breaksOff() {
            return breakOff.get();
        }

        @Override
        public void sent(ChatFile file, ChatRoom room) {
            room.getUploads().remove(file);
            file.setTransfer(null);
            ChatMessage message = new ChatMessage(nextNumber(room), file.getSender(), now, null, file);
            room.getMessages().add(message);
            room.getFiles().add(file);
            storage += file.getSize();
            showStorage();
            log("Sent " + file.getName() + " to " + room.getTitle());
        }

        @Override
        public void saved(ChatFile file, Path target) {
            file.setSavedTo(target);
            file.setTransfer(new ChatTransfer.Done());
            log("Saved " + file.getName() + " to " + target + " (simulated: nothing written)");
        }

        @Override
        public void log(String line) {
            ChatShowcaseViewModel.this.log(line);
        }
    }

    /** The others see the reader online while connected and the reader's switch is on. */
    private void showMe() {
        model.getMe().setOnline(model.getConnection().isConnected() && model.isShowMeOnline());
    }

    /** A message arrives in a room, the newest. */
    private ChatMessage arrive(ChatRoom room, ChatPerson author, String markdown) {
        ChatMessage message = new ChatMessage(nextNumber(room), author, now, new ChatContent.Text(markdown));
        room.getMessages().add(message);
        return message;
    }

    /** The number of the next message of a room. */
    private long nextNumber(ChatRoom room) {
        List<ChatMessage> messages = room.getMessages();
        return messages.isEmpty() ? 1 : messages.get(messages.size() - 1).getNumber() + 1;
    }

    /** Has the backend do something after a while. */
    private void later(Duration delay, Runnable action) {
        scheduled.add(new Due(now.plus(delay), scheduledCount++, action));
    }

    /** Runs what is due, the earliest first, also what it schedules and is due already. */
    private void runDue() {
        while (true) {
            Due next = scheduled.stream()
                    .filter(due -> !due.at().isAfter(now))
                    .min(Comparator.comparing(Due::at).thenComparing(Due::order))
                    .orElse(null);
            if (next == null) {
                return;
            }
            scheduled.remove(next);
            next.action().run();
        }
    }

    /** Puts a line at the top of the log. */
    private void log(String line) {
        log.add(0, CLOCK.format(now) + "  " + line);
        if (log.size() > LOG_LINES) {
            log.remove(LOG_LINES, log.size());
        }
    }

    /** How fast files move, a choice of the page. */
    public enum TransferSpeed {

        /** A slow line, to watch a file move. */
        SLOW(300_000, "Slow, 300 KB/s"),

        /** A fair line. */
        NORMAL(2_500_000, "Normal, 2.5 MB/s"),

        /** A fast line. */
        FAST(40_000_000, "Fast, 40 MB/s");

        private final double bytesPerSecond;
        private final String text;

        TransferSpeed(double bytesPerSecond, String text) {
            this.bytesPerSecond = bytesPerSecond;
            this.text = text;
        }

        /**
         * How many bytes move in a second.
         *
         * @return the speed
         */
        public double bytesPerSecond() {
            return bytesPerSecond;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /** How long the backend takes to load older messages, a choice of the page. */
    public enum LoadDelay {

        /** A fast backend. */
        SHORT(Duration.ofMillis(300), "0.3 s"),

        /** A slow one. */
        SECOND(Duration.ofSeconds(1), "1 s"),

        /** A very slow one, to watch the row <i>Loading older messages ...</i>. */
        LONG(Duration.ofSeconds(3), "3 s");

        private final Duration duration;
        private final String text;

        LoadDelay(Duration duration, String text) {
            this.duration = duration;
            this.text = text;
        }

        /**
         * How long a load takes.
         *
         * @return the duration
         */
        public Duration duration() {
            return duration;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /** An action of the backend and when it is due; the order keeps actions due at once in their order. */
    private record Due(Instant at, long order, Runnable action) {
    }

    /** A file another device sends: its name, size and type, which the backend tells only with its message. */
    private record SampleFile(String name, long size, String type) {
    }

    /**
     * A file another device sends into a room, while its bytes arrive: the first of the files, which follow it one at
     * a time, all of the group, or of none.
     */
    private record Arrival(ChatArrivingFile file, ChatRoom room, ChatFileGroup group, List<SampleFile> files) {
    }
}
