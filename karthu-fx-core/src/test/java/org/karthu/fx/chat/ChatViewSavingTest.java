package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.Saved;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.file;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewFilesTest.text;
import static org.karthu.fx.chat.ChatViewUploadsTest.actions;
import static org.karthu.fx.chat.ChatViewUploadsTest.button;
import static org.karthu.fx.chat.ChatViewUploadsTest.decimalPoint;
import static org.karthu.fx.chat.ChatViewUploadsTest.info;

/**
 * Saving the files of a conversation through the chat view's public interface, driven by a small test host in a themed
 * scene that is never shown: <i>Save</i> on a file's card in a room that asks where to save and in one that saves into
 * its folder under a free name, the line of each state of a save, and <i>Open</i> and <i>Show in folder</i> on a saved
 * file. The tests answer the save dialog through the view's seam, since a test cannot answer a platform dialog. They
 * run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSavingTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("in a room that saves into its folder, Save hands the host's file and its name in the folder to"
            + " onSave, without a dialog")
    void folderModeSavesIntoTheFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatFile plan = file("Plan.pdf", 18_000_000, "application/pdf", host.anna);
        host.share(room, plan);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        view.fileSaving().setChooser(request -> fail("a dialog asked"));

        save(card(view, "Plan.pdf")).fire();

        assertEquals(List.of(new Saved(plan, temp.resolve("Plan.pdf"))), host.saved);
    }

    @Test
    @DisplayName("a name the folder holds is made free with \" (2)\" and onward before the ending, or at the end of a"
            + " name without one")
    void freeNames() throws IOException {
        Files.createFile(temp.resolve("Plan.pdf"));
        Files.createFile(temp.resolve("Plan (2).pdf"));
        Files.createFile(temp.resolve("README"));
        Files.createDirectory(temp.resolve("Photos"));
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = savingIntoTheFolder(host);
        ChatFile plan = file("Plan.pdf", 1_000, "application/pdf", host.anna);
        ChatFile readme = file("README", 1_000, "text/plain", host.anna);
        ChatFile photos = file("Photos", 1_000, null, host.anna);
        ChatFile notes = file("Notes.txt", 1_000, "text/plain", host.anna);
        for (ChatFile file : List.of(plan, readme, photos, notes)) {
            host.share(room, file);
        }
        ChatView view = laidOut(host.viewSavingFiles());

        for (String name : List.of("Plan.pdf", "README", "Photos", "Notes.txt")) {
            save(card(view, name)).fire();
        }

        assertEquals(List.of(temp.resolve("Plan (3).pdf"), temp.resolve("README (2)"), temp.resolve("Photos (2)"),
                temp.resolve("Notes.txt")), targets(host));
    }

    @Test
    @DisplayName("a name handed to the host stays taken while its save waits or moves, also before the host wrote a"
            + " byte, and is free again once that save failed or was cancelled")
    void namesOfSavesUnderWay() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = savingIntoTheFolder(host);
        ChatFile first = host.share(room, file("image.jpg", 1_000, "image/jpeg", host.anna)).getFile();
        ChatFile second = host.share(room, file("image.jpg", 2_000, "image/jpeg", host.ben)).getFile();
        ChatFile third = host.share(room, file("image.jpg", 3_000, "image/jpeg", host.dora)).getFile();
        ChatView view = laidOut(host.viewSavingFiles());
        List<Region> cards = ChatTestHost.cards(view);

        save(cards.get(0)).fire();
        save(cards.get(1)).fire();
        second.setTransfer(new ChatTransfer.Waiting(1));
        first.setTransfer(new ChatTransfer.Failed("The disk is full."));
        save(cards.get(2)).fire();

        assertEquals(List.of(temp.resolve("image.jpg"), temp.resolve("image (2).jpg"), temp.resolve("image.jpg")),
                targets(host));
        assertEquals(List.of(first, second, third), host.saved.stream().map(Saved::file).toList());
    }

    @Test
    @DisplayName("a file's name never leads out of the folder: folders in it and characters no file name may hold"
            + " become an underscore")
    void namesStayInTheFolder() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = savingIntoTheFolder(host);
        host.share(room, file("../../.bashrc", 1_000, null, host.anna));
        host.share(room, file("..", 1_000, null, host.anna));
        host.share(room, file("a\\b:c*?.txt", 1_000, null, host.anna));
        ChatView view = laidOut(host.viewSavingFiles());

        for (Region card : ChatTestHost.cards(view)) {
            save(card).fire();
        }

        assertEquals(List.of(temp.resolve(".._.._.bashrc"), temp.resolve("_"), temp.resolve("a_b_c__.txt")),
                targets(host));
    }

    @Test
    @DisplayName("in a room that asks, Save asks with the save dialog in the room's folder, suggests the file's name,"
            + " hands the chosen path to onSave and makes its folder the room's")
    void askModeAsksAndKeepsTheFolder() throws IOException {
        Path last = Files.createDirectory(temp.resolve("School"));
        Path chosen = Files.createDirectory(temp.resolve("Maths")).resolve("Homework.pdf");
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(last);
        ChatFile plan = host.share(room, file("Plan.pdf", 1_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.of(chosen));

        save(card(view, "Plan.pdf")).fire();

        assertEquals(ChatSaveMode.ASK, room.getSaveMode(), "the default");
        assertEquals(1, asked.size());
        PathChooser.Request request = asked.getFirst();
        assertEquals(PathMode.SAVE, request.mode());
        assertEquals("Save Plan.pdf", request.title());
        assertEquals(last, request.startDirectory());
        assertEquals("Plan.pdf", request.initialFileName());
        assertEquals(List.of(new Saved(plan, chosen)), host.saved);
        assertEquals(chosen.getParent(), room.getSaveFolder());
    }

    @Test
    @DisplayName("the save dialog is asked with the view's window as owner only while it shows, as the chat's dialogs:"
            + " in a window that does not show, or in none, without an owner, and the platform's dialog then opens"
            + " nothing")
    void saveDialogOnlyOverAShowingWindow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(temp);
        host.share(room, file("Plan.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.empty());

        save(card(view, "Plan.pdf")).fire();
        new Stage().setScene(view.getScene());
        save(card(view, "Plan.pdf")).fire();

        assertEquals(Arrays.asList(null, null), asked.stream().map(PathChooser.Request::owner).toList());
    }

    @Test
    @DisplayName("a save dialog closed without a choice saves nothing and keeps the room's folder")
    void askModeCancelled() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveFolder(temp);
        host.share(room, file("Plan.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.empty());

        save(card(view, "Plan.pdf")).fire();

        assertEquals(1, asked.size());
        assertEquals(List.of(), host.saved);
        assertEquals(temp, room.getSaveFolder());
    }

    @Test
    @DisplayName("without a folder, or with one that is gone, the save dialog starts in the reader's Downloads, else"
            + " in their home; a room that saves into its folder without one asks the same way")
    void askStartsInDownloads() throws IOException {
        Path home = Files.createDirectory(temp.resolve("home"));
        Path downloads = Files.createDirectory(home.resolve("Downloads"));
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.share(room, file("Plan.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        List<PathChooser.Request> asked = answering(view, Optional.empty());
        String userHome = System.getProperty("user.home");
        try {
            System.setProperty("user.home", home.toString());
            save(card(view, "Plan.pdf")).fire();
            room.setSaveFolder(temp.resolve("gone"));
            save(card(view, "Plan.pdf")).fire();
            room.setSaveMode(ChatSaveMode.FOLDER);
            room.setSaveFolder(null);
            save(card(view, "Plan.pdf")).fire();
            Files.delete(downloads);
            save(card(view, "Plan.pdf")).fire();
        } finally {
            System.setProperty("user.home", userHome);
        }

        assertEquals(List.of(downloads, downloads, downloads, home),
                asked.stream().map(PathChooser.Request::startDirectory).toList());
    }

    @Test
    @DisplayName("a room that saves into its folder keeps its folder when the dialog asked for want of one")
    void folderModeWithoutAFolderKeepsItsMode() throws IOException {
        Path chosen = Files.createDirectory(temp.resolve("Maths")).resolve("Plan.pdf");
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        ChatFile plan = host.share(room, file("Plan.pdf", 1_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        answering(view, Optional.of(chosen));

        save(card(view, "Plan.pdf")).fire();

        assertEquals(List.of(new Saved(plan, chosen)), host.saved);
        assertEquals(ChatSaveMode.FOLDER, room.getSaveMode());
        assertNull(room.getSaveFolder());
    }

    // --- The save lines ----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a file of a message offers Save while nothing moves, and Cancel instead while its save waits in the"
            + " queue, moves or waits for the connection")
    void saveLinesWhileASaveMoves() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");

        assertEquals("18 MB, application/pdf", decimalPoint(text(card, ".chat-file-info")));
        assertEquals(List.of("Save"), actions(card));

        plan.setTransfer(new ChatTransfer.Waiting(2));
        relayOut(view);
        assertEquals("Waiting, place 2", text(card, ".chat-file-info"));
        assertEquals(List.of("Cancel"), actions(card));

        plan.setTransfer(new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        relayOut(view);
        assertEquals("4.5 MB of 18 MB, 2.5 MB/s, 6 s left", decimalPoint(text(card, ".chat-file-info")));
        assertEquals(List.of("Cancel"), actions(card));

        plan.setTransfer(new ChatTransfer.WaitingForConnection(today(14, 32), "The server does not answer.",
                4_500_000, 18_000_000));
        relayOut(view);
        assertEquals("Waiting for the connection, next try at 14:32", text(card, ".chat-file-info"));
        assertEquals(List.of("Cancel"), actions(card));
        button(card, ".chat-file-cancel").fire();
        assertEquals(List.of(plan), host.cancelled);
    }

    @Test
    @DisplayName("a saved file says where it lies, its path in the tooltip, and offers Open and Show in folder, which"
            + " hand the host's file to their handlers, and Save for another copy")
    void savedFile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");
        Path saved = temp.resolve("Maths").resolve("Plan.pdf");

        plan.setTransfer(new ChatTransfer.Done());
        plan.setSavedTo(saved);
        relayOut(view);

        assertEquals("Saved to " + saved.getParent(), text(card, ".chat-file-info"));
        assertEquals(saved.toString(), info(card).getTooltip().getText());
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));
        button(card, ".chat-file-open").fire();
        button(card, ".chat-file-show").fire();
        assertEquals(List.of(plan), host.opened);
        assertEquals(List.of(plan), host.shownInFolder);
    }

    @Test
    @DisplayName("a save that is done offers Open and Show in folder, also before the host set where it lies, and says"
            + " where once it has")
    void doneSave() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");

        plan.setTransfer(new ChatTransfer.Done());
        relayOut(view);
        assertEquals("18 MB, application/pdf", decimalPoint(text(card, ".chat-file-info")));
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));
        button(card, ".chat-file-open").fire();
        assertEquals(List.of(plan), host.opened);

        Path saved = temp.resolve("Plan.pdf");
        plan.setSavedTo(saved);
        relayOut(view);
        assertEquals("Saved to " + temp, text(card, ".chat-file-info"));
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));
    }

    @Test
    @DisplayName("a file the host saved before the view showed it, with nothing moving, shows as saved")
    void savedBefore() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        Path saved = temp.resolve("Plan.pdf");
        plan.setSavedTo(saved);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");

        assertEquals("Saved to " + temp, text(card, ".chat-file-info"));
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));

        plan.setSavedTo(null);
        relayOut(view);
        assertEquals("18 MB, application/pdf", decimalPoint(text(card, ".chat-file-info")));
        assertNull(info(card).getTooltip());
        assertEquals(List.of("Save"), actions(card));
    }

    @Test
    @DisplayName("a failed save says Not saved and why, with Try again, which hands the host's file to onRetry, and"
            + " Save; a cancelled save leaves the file as it was")
    void failedAndCancelledSaves() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");

        plan.setTransfer(new ChatTransfer.Failed("The disk is full."));
        relayOut(view);
        assertEquals("Not saved: The disk is full.", text(card, ".chat-file-info"));
        assertTrue(fileCard(card).getPseudoClassStates().contains(PseudoClass.getPseudoClass("not-saved")));
        assertEquals(List.of("Try again", "Save"), actions(card));
        button(card, ".chat-file-retry").fire();
        assertEquals(List.of(plan), host.retried);

        plan.setTransfer(new ChatTransfer.Cancelled());
        relayOut(view);
        assertEquals("18 MB, application/pdf", decimalPoint(text(card, ".chat-file-info")));
        assertFalse(fileCard(card).getPseudoClassStates().contains(PseudoClass.getPseudoClass("not-saved")));
        assertEquals(List.of("Save"), actions(card));
    }

    @Test
    @DisplayName("an action shows only while the view has its handler; a file the reader sends shows none of saving")
    void actionsNeedTheirHandlers() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        plan.setSavedTo(temp.resolve("Plan.pdf"));
        host.upload(room, "Notes.pdf", 1_000, new ChatTransfer.Done());
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Region card = card(view, "Plan.pdf");

        assertEquals(List.of(), actions(card));

        view.setOnShowInFolder(host.shownInFolder::add);
        view.setOnSave((file, target) -> host.saved.add(new Saved(file, target)));
        relayOut(view);
        assertEquals(List.of("Show in folder", "Save"), actions(card));
        view.setOnOpenFile(host.opened::add);
        relayOut(view);
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));
        assertEquals(List.of(), actions(ChatViewUploadsTest.upload(view, "Notes.pdf")));
    }

    @Test
    @DisplayName("the save lines take their texts from the model's texts, following their changes")
    void saveLineTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna)).getFile();
        plan.setSavedTo(temp.resolve("Plan.pdf"));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        Region card = card(view, "Plan.pdf");
        ChatTexts texts = host.model.getTexts();

        texts.setSavedToText("Gespeichert in {0}");
        texts.setOpenFileText("Öffnen");
        texts.setShowInFolderText("Im Ordner zeigen");
        texts.setSaveFileText("Speichern");
        relayOut(view);
        assertEquals("Gespeichert in " + temp, text(card, ".chat-file-info"));
        assertEquals(List.of("Öffnen", "Im Ordner zeigen", "Speichern"), actions(card));

        texts.setSaveFailedText("Nicht gespeichert: {0}");
        plan.setTransfer(new ChatTransfer.Failed("Platte voll."));
        relayOut(view);
        assertEquals("Nicht gespeichert: Platte voll.", text(card, ".chat-file-info"));
    }

    // --- The host ----------------------------------------------------------------------------------------------------

    /** Answers the view's save dialog with the given choice, and returns the list the requests go to. */
    private static List<PathChooser.Request> answering(ChatView view, Optional<Path> choice) {
        List<PathChooser.Request> asked = new ArrayList<>();
        view.fileSaving().setChooser(request -> {
            asked.add(request);
            return choice;
        });
        return asked;
    }

    /** A direct conversation with Anna that saves into the test's folder, open. */
    private ChatRoom savingIntoTheFolder(ChatTestHost host) {
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        host.model.setOpenRoom(room);
        return room;
    }

    /** The paths the view handed to onSave, in order. */
    private static List<Path> targets(ChatTestHost host) {
        return host.saved.stream().map(Saved::target).toList();
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The file's card in a message's card. */
    static Region fileCard(Region card) {
        return shownNode(card, ".chat-file") instanceof Region file ? file : fail("no file card shown");
    }

    /** The shown Save of a file's card. */
    static Button save(Region card) {
        return shownNode(card, ".chat-file-save") instanceof Button button ? button : fail("no Save shown");
    }
}
