package org.karthu.fx.chat;

import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.karthu.fx.form.PathChooser;
import org.karthu.fx.form.PathMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.Saved;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewFileGroupActionsTest.headerButton;
import static org.karthu.fx.chat.ChatViewFileGroupsTest.group;

/**
 * Saving a group of files dropped together at once, <i>Save all...</i>, through the chat view's public interface,
 * driven by a small test host in a themed scene that is never shown: into the room's folder without a question, or
 * into a folder the reader chooses once, each file under a free name. The tests answer the folder dialog through the
 * view's seam, since a test cannot answer a platform dialog. They run on the JavaFX thread, as the host drives the view
 * there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFileGroupSavingTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("in a room that saves into its folder, Save all... hands each file that offers Save to onSave"
            + " without a question, under its name made free in the folder, the names of the same Save all taken too")
    void saveAllIntoTheFolder() throws IOException {
        Files.createFile(temp.resolve("Photo.jpg"));
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna, host.ben);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatFileGroup group = new ChatFileGroup("anna-1", 4);
        ChatFile first = host.share(room, host.anna, "Photo.jpg", today(9, 0), group).getFile();
        ChatFile second = host.share(room, host.anna, "Photo.jpg", today(9, 1), group).getFile();
        ChatFile saving = host.share(room, host.anna, "Saving.jpg", today(9, 2), group).getFile();
        saving.setTransfer(new ChatTransfer.Moving(500, 1_000, 100, null));
        ChatFile notes = host.share(room, host.anna, "Notes.txt", today(9, 3), group).getFile();
        notes.setTransfer(new ChatTransfer.Done());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        view.fileSaving().setChooser(request -> fail("a dialog asked"));

        saveAll(group(view, "4 files")).fire();

        assertEquals(List.of(new Saved(first, temp.resolve("Photo (2).jpg")),
                new Saved(second, temp.resolve("Photo (3).jpg")), new Saved(notes, temp.resolve("Notes.txt"))),
                host.saved);
    }

    @Test
    @DisplayName("in a room that asks, Save all... asks once for a folder, in the directory mode, starting in the room's"
            + " folder, without an owner while the window does not show; each file goes there under a free name and"
            + " the folder becomes the room's")
    void askModeAsksForAFolderOnce() throws IOException {
        Path last = Files.createDirectory(temp.resolve("School"));
        Path chosen = Files.createDirectory(temp.resolve("Trip"));
        Files.createFile(chosen.resolve("Beach.jpg"));
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(last);
        ChatFileGroup group = new ChatFileGroup("anna-1", 3);
        ChatFile beach = host.share(room, host.anna, "Beach.jpg", today(9, 0), group).getFile();
        ChatFile dunes = host.share(room, host.anna, "Dunes.jpg", today(9, 1), group).getFile();
        ChatFile sea = host.share(room, host.anna, "Sea.jpg", today(9, 2), group).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.of(chosen));

        saveAll(group(view, "3 files")).fire();

        assertEquals(1, asked.size());
        PathChooser.Request request = asked.getFirst();
        assertEquals(PathMode.DIRECTORY, request.mode());
        assertEquals("Save 3 files", request.title());
        assertEquals(last, request.startDirectory());
        assertNull(request.owner(), "an owner that does not show");
        assertEquals(List.of(new Saved(beach, chosen.resolve("Beach (2).jpg")),
                new Saved(dunes, chosen.resolve("Dunes.jpg")), new Saved(sea, chosen.resolve("Sea.jpg"))),
                host.saved);
        assertEquals(chosen, room.getSaveFolder());
    }

    @Test
    @DisplayName("a folder dialog closed without a choice saves nothing and keeps the room's folder; a room that saves"
            + " into its folder asks for want of one and keeps having none")
    void folderDialogCancelledOrForWantOfAFolder() throws IOException {
        Path chosen = Files.createDirectory(temp.resolve("Trip"));
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(temp);
        ChatFileGroup group = new ChatFileGroup("anna-1", 2);
        ChatFile beach = host.share(room, host.anna, "Beach.jpg", today(9, 0), group).getFile();
        ChatFile dunes = host.share(room, host.anna, "Dunes.jpg", today(9, 1), group).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.empty());

        saveAll(group(view, "2 files")).fire();

        assertEquals(1, asked.size());
        assertEquals(List.of(), host.saved);
        assertEquals(temp, room.getSaveFolder());

        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(null);
        answering(view, Optional.of(chosen));
        saveAll(group(view, "2 files")).fire();

        assertEquals(List.of(new Saved(beach, chosen.resolve("Beach.jpg")),
                new Saved(dunes, chosen.resolve("Dunes.jpg"))), host.saved);
        assertEquals(ChatSaveMode.FOLDER, room.getSaveMode());
        assertNull(room.getSaveFolder());
    }

    @Test
    @DisplayName("Save all... shows while a file of the group offers Save: not for the reader's own uploads, nor while"
            + " every file is saving, nor without onSave")
    void saveAllOnlyWhileAFileOffersSave() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFileGroup received = new ChatFileGroup("anna-1", 2);
        ChatFile beach = host.share(room, host.anna, "Beach.jpg", today(9, 0), received).getFile();
        ChatFile dunes = host.share(room, host.anna, "Dunes.jpg", today(9, 1), received).getFile();
        ChatFileGroup sending = new ChatFileGroup("drop-1", 2);
        host.upload(room, "A.pdf", 1_000, new ChatTransfer.Waiting(1), today(10, 0), sending);
        host.upload(room, "B.pdf", 1_000, new ChatTransfer.Failed("Refused"), today(10, 0), sending);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        view.setOnSave((file, path) -> { });

        saveAll(group(view, "2 files"));
        assertNull(headerButton(group(view, "Sending 2 files"), ".chat-file-group-save"), "Save all of uploads");

        beach.setTransfer(new ChatTransfer.Waiting(1));
        dunes.setTransfer(new ChatTransfer.Moving(10, 1_000, 10, null));
        relayOut(view);
        assertNull(headerButton(group(view, "2 files"), ".chat-file-group-save"), "Save all while every file saves");

        dunes.setTransfer(new ChatTransfer.Failed("Disk full"));
        relayOut(view);
        saveAll(group(view, "2 files"));

        view.setOnSave(null);
        relayOut(view);
        assertNull(headerButton(group(view, "2 files"), ".chat-file-group-save"), "Save all without onSave");
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The shown <i>Save all...</i> in a group's header. */
    static Button saveAll(Region card) {
        Button button = headerButton(card, ".chat-file-group-save");
        return button != null ? button : fail("no Save all shown");
    }

    // --- The host ----------------------------------------------------------------------------------------------------

    /** Answers the view's folder dialog with the given choice, and returns the list the requests go to. */
    private static List<PathChooser.Request> answering(ChatView view, Optional<Path> choice) {
        List<PathChooser.Request> asked = new ArrayList<>();
        view.fileSaving().setChooser(request -> {
            asked.add(request);
            return choice;
        });
        return asked;
    }
}
