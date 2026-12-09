package org.karthu.fx.chat;

import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewFilesTest.text;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.type;

/**
 * Sending files through the chat view's public interface, driven by a small test host in a themed scene that is never
 * shown: the paperclip, which chooses several files, and files dragged onto the conversation, with the frame that says
 * what a drop does and that folders are not sent. A test cannot answer a file dialog, so the tests answer the file
 * chooser through the view's seam. Nor can a test make a drag gesture: JavaFX gives no {@code DragEvent} whose
 * {@code Dragboard} holds files without a real drag, so the drop tests hand the dragged files to the view's
 * package-private drop handling ({@code fileSending().dragOver}, {@code dragExited} and {@code drop}), which the view's
 * drag handlers call with the dragboard's files; that is the one place these tests reach past the public interface.
 * The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSendingFilesTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- The paperclip -----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the paperclip chooses several files and hands the room and the files to onSendFiles; a text in the"
            + " input stays")
    void paperclipSendsTheChosenFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));
        List<String> titles = new ArrayList<>();
        view.fileSending().setChooser((title, owner) -> {
            titles.add(title);
            return List.of(plan, photo);
        });
        type(view, "See the *plan*");

        paperclip(view).fire();

        assertEquals(List.of("Send files to Anna"), titles);
        assertEquals(List.of(List.of(room, plan, photo)), host.sentFiles);
        assertEquals("See the *plan*", input(view).getText());
    }

    @Test
    @DisplayName("a chooser closed without files sends nothing")
    void paperclipCancelled() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());

        view.fileSending().setChooser((title, owner) -> null);
        paperclip(view).fire();
        view.fileSending().setChooser((title, owner) -> List.of());
        paperclip(view).fire();

        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("the paperclip is an icon button out of the tab order, its tooltip and accessible text the same text,"
            + " off without onSendFiles")
    void paperclipButton() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        Button paperclip = paperclip(view);

        assertFalse(paperclip.isFocusTraversable());
        assertEquals("Send files", paperclip.getTooltip().getText());
        assertEquals("Send files", paperclip.getAccessibleText());
        assertTrue(paperclip.isDisabled(), "the paperclip is on without onSendFiles");

        view.setOnSendFiles((room, paths) -> { });
        assertFalse(paperclip.isDisabled(), "the paperclip stays off with onSendFiles");

        host.model.getTexts().setSendFilesText("Dateien senden");
        assertEquals("Dateien senden", paperclip.getTooltip().getText());
        assertEquals("Dateien senden", paperclip.getAccessibleText());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("org.karthu.fx.chat.ChatViewConnectionTest#notConnected")
    @DisplayName("in every state but connected the paperclip is off and a drop is refused without a frame; once"
            + " connected both work again")
    void offWithoutTheConnection(ChatConnection connection) throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        view.fileSending().setChooser((title, owner) -> List.of(plan));

        host.model.setConnection(connection);
        relayOut(view);

        assertTrue(paperclip(view).isDisabled(), "the paperclip is on without the connection");
        assertFalse(view.fileSending().dragOver(List.of(plan)), "a drag is accepted without the connection");
        relayOut(view);
        assertNull(frame(view), "a frame shows without the connection");
        assertFalse(view.fileSending().drop(List.of(plan)), "a drop is taken without the connection");
        view.fileSending().choose();
        assertEquals(List.of(), host.sentFiles);

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);

        assertFalse(paperclip(view).isDisabled(), "the paperclip stays off once connected");
        paperclip(view).fire();
        assertTrue(view.fileSending().drop(List.of(plan)));
        assertEquals(List.of(List.of(room, plan), List.of(room, plan)), host.sentFiles);
    }

    // --- Dropping ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("files dragged onto the conversation show a frame over it that says what the drop does and names"
            + " them; the drop hands them to onSendFiles in one call, the frame goes, a text in the input stays")
    void dropSendsTheFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        type(view, "Two files for you");

        assertTrue(view.fileSending().dragOver(List.of(plan, notes)), "the drag is refused");
        relayOut(view);

        Region frame = frame(view);
        assertEquals("Drop to send 2 files to Anna, each as a message of its own", text(frame, ".chat-drop-title"));
        assertEquals("Plan.pdf\nNotes.txt", text(frame, ".chat-drop-names"));
        assertNull(shownNode(frame, ".chat-drop-folders"), "folders named without folders");
        assertEquals(sceneBounds(shownNode(view, ".chat-room")), sceneBounds(frame), "not over the conversation");

        assertTrue(view.fileSending().drop(List.of(plan, notes)), "the drop is not taken");
        relayOut(view);

        assertEquals(List.of(List.of(room, plan, notes)), host.sentFiles);
        assertNull(frame(view), "the frame stays after the drop");
        assertEquals("Two files for you", input(view).getText());
    }

    @Test
    @DisplayName("one file: the frame says it sends the file")
    void dropOneFile() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.group("Family", host.anna, host.ben));
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));

        view.fileSending().dragOver(List.of(plan));
        relayOut(view);

        assertEquals("Drop to send the file to Family", text(frame(view), ".chat-drop-title"));
        assertEquals("Plan.pdf", text(frame(view), ".chat-drop-names"));
    }

    @Test
    @DisplayName("folders are left out of a drop and named in the frame")
    void foldersLeftOut() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photos = Files.createDirectory(folder.resolve("Photos"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        Path school = Files.createDirectory(folder.resolve("School"));
        List<Path> dragged = List.of(plan, photos, notes, school);

        assertTrue(view.fileSending().dragOver(dragged));
        relayOut(view);

        assertEquals("Drop to send 2 files to Anna, each as a message of its own", text(frame(view), ".chat-drop-title"));
        assertEquals("Plan.pdf\nNotes.txt", text(frame(view), ".chat-drop-names"));
        assertEquals("Folders are not sent: Photos, School", text(frame(view), ".chat-drop-folders"));

        assertTrue(view.fileSending().drop(dragged));
        assertEquals(List.of(List.of(room, plan, notes)), host.sentFiles);
    }

    @Test
    @DisplayName("only folders: the frame says only files can be sent and names them; the drop is refused")
    void onlyFolders() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path photos = Files.createDirectory(folder.resolve("Photos"));

        assertFalse(view.fileSending().dragOver(List.of(photos)), "a drag of folders is accepted");
        relayOut(view);

        assertEquals("Only files can be sent.", text(frame(view), ".chat-drop-title"));
        assertNull(shownNode(frame(view), ".chat-drop-names"), "names without files");
        assertEquals("Folders are not sent: Photos", text(frame(view), ".chat-drop-folders"));

        assertFalse(view.fileSending().drop(List.of(photos)));
        relayOut(view);
        assertEquals(List.of(), host.sentFiles);
        assertNull(frame(view));
    }

    @Test
    @DisplayName("many files: the frame names the first five and says how many more")
    void manyFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        List<Path> photos = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            photos.add(Files.createFile(folder.resolve("Photo-" + i + ".jpg")));
        }

        view.fileSending().dragOver(photos);
        relayOut(view);

        assertEquals("Photo-1.jpg\nPhoto-2.jpg\nPhoto-3.jpg\nPhoto-4.jpg\nPhoto-5.jpg\nand 3 more",
                text(frame(view), ".chat-drop-names"));
    }

    @Test
    @DisplayName("the frame goes when the drag leaves the view")
    void dragLeaves() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));

        view.fileSending().dragOver(List.of(plan));
        relayOut(view);
        view.fileSending().dragExited();
        relayOut(view);

        assertNull(frame(view));
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("without onSendFiles, without an open room or without files a drag is refused and shows no frame")
    void dropRefused() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = laidOut(host.view());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        List<Path> dragged = List.of(plan);

        assertFalse(view.fileSending().dragOver(dragged), "accepted without an open room");
        host.model.setOpenRoom(room);
        assertFalse(view.fileSending().dragOver(dragged), "accepted without onSendFiles");
        assertFalse(view.fileSending().drop(dragged), "taken without onSendFiles");
        view.setOnSendFiles((r, paths) -> fail("sent " + paths));
        assertFalse(view.fileSending().dragOver(List.of()), "accepted without files");
        relayOut(view);

        assertNull(frame(view));
    }

    @Test
    @DisplayName("the frame's texts come from ChatTexts, with the room, the number and the names filled in")
    void frameTextsReplaced() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        texts.setDropFilesText("{1} Dateien an {0} senden");
        texts.setDropFileText("Die Datei an {0} senden");
        texts.setMoreFilesText("und {0} weitere");
        texts.setFoldersNotSentText("Ordner werden nicht gesendet: {0}");
        texts.setOnlyFilesText("Nur Dateien werden gesendet.");
        List<Path> files = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            files.add(Files.createFile(folder.resolve("File-" + i + ".txt")));
        }
        Path photos = Files.createDirectory(folder.resolve("Photos"));

        view.fileSending().dragOver(List.of(files.get(0), files.get(1), files.get(2), files.get(3), files.get(4),
                files.get(5), photos));
        relayOut(view);
        assertEquals("6 Dateien an Anna senden", text(frame(view), ".chat-drop-title"));
        assertTrue(text(frame(view), ".chat-drop-names").endsWith("\nund 1 weitere"));
        assertEquals("Ordner werden nicht gesendet: Photos", text(frame(view), ".chat-drop-folders"));

        view.fileSending().dragOver(List.of(files.getFirst()));
        relayOut(view);
        assertEquals("Die Datei an Anna senden", text(frame(view), ".chat-drop-title"));

        view.fileSending().dragOver(List.of(photos));
        relayOut(view);
        assertEquals("Nur Dateien werden gesendet.", text(frame(view), ".chat-drop-title"));
    }

    @Test
    @DisplayName("the paperclip asks for the files with the view's window as owner only while it shows, as the chat's"
            + " dialogs: in a window that does not show, or in none, without an owner, and the platform's dialog then"
            + " opens nothing")
    void chooserOnlyOverAShowingWindow() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        List<Window> owners = new ArrayList<>();
        view.fileSending().setChooser((title, owner) -> {
            owners.add(owner);
            return null;
        });

        paperclip(view).fire();
        new Stage().setScene(view.getScene());
        paperclip(view).fire();

        assertEquals(Arrays.asList(null, null), owners);
    }

    @Test
    @DisplayName("the chooser's title comes from ChatTexts with the room's title")
    void chooserTitleReplaced() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.group("Family", host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        List<String> titles = new ArrayList<>();
        view.fileSending().setChooser((title, owner) -> {
            titles.add(title);
            return null;
        });

        host.model.getTexts().setSendFilesTitleText("Dateien an {0} senden");
        paperclip(view).fire();

        assertEquals(List.of("Dateien an Family senden"), titles);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The paperclip beside the input. */
    static Button paperclip(ChatView view) {
        return shownNode(view, ".chat-attach") instanceof Button button ? button : fail("no paperclip shown");
    }

    /** The frame over the conversation while files are dragged onto it, null while none shows. */
    static Region frame(ChatView view) {
        return shownNode(view, ".chat-drop-frame") instanceof Region frame ? frame : null;
    }
}
