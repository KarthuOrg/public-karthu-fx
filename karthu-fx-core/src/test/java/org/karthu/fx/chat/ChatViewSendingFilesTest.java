package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.strip;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.stripTitle;
import static org.karthu.fx.chat.ChatViewDeletingTest.entries;
import static org.karthu.fx.chat.ChatViewFilesTabTest.filesShown;
import static org.karthu.fx.chat.ChatViewFilesTabTest.share;
import static org.karthu.fx.chat.ChatViewFilesTabTest.showFiles;
import static org.karthu.fx.chat.ChatViewFilesTest.text;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewSecretInputTest.labelField;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;

/**
 * Attaching files through the chat view's public interface, driven by a small test host in a themed scene that only
 * the test of the menu's place shows: the paperclip, which chooses several files, or with the host's further sources opens a menu of them
 * after <i>From this computer...</i>, and files dragged onto the conversation, with the frame that says what a drop
 * does and that folders are not attached. Both attach the files to the input, which sends them when the reader sends
 * ({@link ChatViewAttachedFilesTest}). A test cannot answer a file dialog, so the tests answer the file chooser
 * through the view's seam. The view shows the paperclip's menu only in a shown window, so the tests read the menu the
 * paperclip filled through the seam {@code fileAttaching().menu()}. Nor can a test make a drag gesture: JavaFX gives no
 * {@code DragEvent} whose {@code Dragboard} holds files without a real drag, so the drop tests hand the dragged files
 * to the view's package-private drop handling ({@code fileAttaching().dragOver}, {@code dragExited} and {@code drop}),
 * which the view's drag handlers call with the dragboard's files. Besides these seams the tests stay on the public
 * interface. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewSendingFilesTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // Some tests show a window and close it again: the toolkit must not end with it, as the tests after need it.
        Platform.setImplicitExit(false);
    }

    // --- The paperclip -----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the paperclip chooses several files and attaches them to the input, calling no handler; a text in"
            + " the input stays, and Enter sends the text, then the files to onSendFiles in one call")
    void paperclipAttachesTheChosenFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));
        List<String> titles = new ArrayList<>();
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return List.of(plan, photo);
        });
        Sends sends = new Sends(view);
        type(view, "See the *plan*");

        paperclip(view).fire();
        relayOut(view);

        assertEquals(List.of("Attach files for Anna"), titles);
        assertEquals(List.of(), host.sentFiles, "the paperclip sent the files");
        assertEquals(List.of("Plan.pdf", "Photo.jpg"), attachedNames(view));
        assertEquals("See the *plan*", input(view).getText());

        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);

        assertEquals("See the *plan*", sends.last().markdown());
        assertEquals(List.of(List.of(room, plan, photo)), host.sentFiles);
    }

    @Test
    @DisplayName("a chooser closed without files attaches nothing")
    void paperclipCancelled() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());

        view.fileAttaching().setChooser((title, owner) -> null);
        paperclip(view).fire();
        view.fileAttaching().setChooser((title, owner) -> List.of());
        paperclip(view).fire();
        relayOut(view);

        assertNull(strip(view), "files attached");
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
        assertEquals("Attach files", paperclip.getTooltip().getText());
        assertEquals("Attach files", paperclip.getAccessibleText());
        assertTrue(paperclip.isDisabled(), "the paperclip is on without onSendFiles");

        view.setOnSendFiles((room, paths) -> { });
        assertFalse(paperclip.isDisabled(), "the paperclip stays off with onSendFiles");

        host.model.getTexts().setAttachFilesText("Dateien anhängen");
        assertEquals("Dateien anhängen", paperclip.getTooltip().getText());
        assertEquals("Dateien anhängen", paperclip.getAccessibleText());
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
        view.fileAttaching().setChooser((title, owner) -> List.of(plan));

        host.model.setConnection(connection);
        relayOut(view);

        assertTrue(paperclip(view).isDisabled(), "the paperclip is on without the connection");
        assertFalse(view.fileAttaching().dragOver(List.of(plan)), "a drag is accepted without the connection");
        relayOut(view);
        assertNull(frame(view), "a frame shows without the connection");
        assertFalse(view.fileAttaching().drop(List.of(plan)), "a drop is taken without the connection");
        view.fileAttaching().choose();
        relayOut(view);
        assertNull(strip(view), "files attached without the connection");

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);

        assertFalse(paperclip(view).isDisabled(), "the paperclip stays off once connected");
        paperclip(view).fire();
        relayOut(view);
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        ((Button) shownNode(strip(view), ".chat-file-tile-remove")).fire();
        assertTrue(view.fileAttaching().drop(List.of(plan)));
        relayOut(view);
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        press(view, KeyCode.ENTER);
        assertEquals(List.of(List.of(room, plan)), host.sentFiles);
    }

    // --- Further sources of files ------------------------------------------------------------------------------------

    @Test
    @DisplayName("with further sources the paperclip opens a menu: From this computer... first, which chooses files to"
            + " attach as the paperclip does without, then the host's items in their order, each handing the open room"
            + " to its handler, which sends what it likes; a text in the input stays")
    void paperclipMenu() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        List<String> titles = new ArrayList<>();
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return List.of(plan);
        });
        List<Object> handed = new ArrayList<>();
        view.getFileSources().addAll(
                new ChatFileSource("From my files...", chosen -> handed.add("files " + chosen.getTitle())),
                new ChatFileSource("From the scanner...", chosen -> handed.add("scanner " + chosen.getTitle())));
        type(view, "See the *plan*");

        paperclip(view).fire();

        ContextMenu menu = paperclipMenu(view);
        assertEquals(List.of("From this computer...", "From my files...", "From the scanner..."), entries(menu));
        assertTrue(menu.getStyleClass().contains("chat-attach-menu"));
        assertTrue(menu.getItems().getFirst().getStyleClass().contains("chat-attach-computer"));
        assertTrue(menu.getItems().get(1).getStyleClass().contains("chat-attach-source"));
        assertEquals(List.of(), titles, "the paperclip chose files before the reader chose the menu's entry");

        entry(menu, "From this computer...").fire();
        relayOut(view);
        assertEquals(List.of("Attach files for Anna"), titles);
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertEquals(List.of(), host.sentFiles, "From this computer... sent the files");

        entry(menu, "From the scanner...").fire();
        entry(menu, "From my files...").fire();
        relayOut(view);
        assertEquals(List.of("scanner Anna", "files Anna"), handed);
        assertEquals(List.of(), host.sentFiles, "a host's source sent through onSendFiles");
        assertEquals(List.of("Plan.pdf"), attachedNames(view), "a host's source attached files");
        assertEquals(List.of("Attach files for Anna"), titles, "a host's source asked the computer's chooser");
        assertEquals("See the *plan*", input(view).getText());
    }

    @Test
    @DisplayName("the menu holds the sources as they are when it opens; once the host takes them all away the paperclip"
            + " chooses files at once again")
    void sourcesWhenTheMenuOpens() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.group("Family", host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        List<String> titles = new ArrayList<>();
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return null;
        });
        List<ChatRoom> handed = new ArrayList<>();
        view.getFileSources().add(new ChatFileSource("From my files...", handed::add));

        paperclip(view).fire();
        assertEquals(List.of("From this computer...", "From my files..."), entries(paperclipMenu(view)));

        view.getFileSources().add(new ChatFileSource("From the scanner...", handed::add));
        paperclip(view).fire();
        assertEquals(List.of("From this computer...", "From my files...", "From the scanner..."),
                entries(paperclipMenu(view)));

        view.getFileSources().clear();
        paperclip(view).fire();
        assertEquals(List.of("Attach files for Family"), titles);
        assertEquals(List.of(), handed);
    }

    @Test
    @DisplayName("in a shown window the menu opens above the paperclip each time, its entries filled anew, and never"
            + " over it")
    void menuAboveThePaperclipEachTime() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        view.getFileSources().add(new ChatFileSource("From my files...", room -> { }));
        Stage window = new Stage();
        window.setScene(view.getScene());
        window.show();
        try {
            for (int opening = 1; opening <= 3; opening++) {
                paperclip(view).fire();

                Bounds button = paperclip(view).localToScreen(paperclip(view).getLayoutBounds());
                Node entries = paperclipMenu(view).getSkin().getNode();
                Bounds menu = entries.localToScreen(entries.getLayoutBounds());
                assertEquals(button.getMinY(), menu.getMaxY(), 1, "opening " + opening);
                assertEquals(button.getMinX(), menu.getMinX(), 1, "opening " + opening);
                paperclipMenu(view).hide();
            }
        } finally {
            window.hide();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("paperclipOff")
    @DisplayName("the menu is off while the paperclip is: the paperclip is disabled or gone, an open menu's entries"
            + " are disabled and call neither the chooser nor a source, the paperclip opens no menu, and all works"
            + " again once the reader may send")
    void menuOffWithThePaperclip(String why) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        BiConsumer<ChatRoom, List<Path>> onSendFiles = view.getOnSendFiles();
        List<String> titles = new ArrayList<>();
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return null;
        });
        List<ChatRoom> handed = new ArrayList<>();
        view.getFileSources().add(new ChatFileSource("From my files...", handed::add));
        paperclip(view).fire();
        ContextMenu menu = paperclipMenu(view);
        assertTrue(menu.getItems().stream().noneMatch(MenuItem::isDisable), "an entry is off while the reader sends");

        Runnable back = switch (why) {
            case "no open room" -> {
                host.model.setOpenRoom(null);
                yield () -> host.model.setOpenRoom(room);
            }
            case "no onSendFiles" -> {
                view.setOnSendFiles(null);
                yield () -> view.setOnSendFiles(onSendFiles);
            }
            case "a notice" -> {
                room.setNotice(new ChatNotice("You left this room."));
                yield () -> room.setNotice(null);
            }
            case "no connection" -> {
                host.model.setConnection(ChatConnection.notConnected());
                yield () -> host.model.setConnection(ChatConnection.connected());
            }
            default -> fail("no case " + why);
        };
        relayOut(view);

        Node shownPaperclip = shownNode(view, ".chat-attach");
        assertTrue(shownPaperclip == null || shownPaperclip.isDisabled(), "the paperclip is on: " + why);
        assertTrue(menu.getItems().stream().allMatch(MenuItem::isDisable), "an entry stays on: " + why);
        menu.getItems().forEach(MenuItem::fire);
        view.fileAttaching().paperclip(view.lookup(".chat-attach"));
        assertEquals(List.of(), titles, "the chooser was asked: " + why);
        assertEquals(List.of(), handed, "a source was called: " + why);

        back.run();
        relayOut(view);

        assertTrue(menu.getItems().stream().noneMatch(MenuItem::isDisable), "an entry stays off");
        paperclip(view).fire();
        entry(paperclipMenu(view), "From my files...").fire();
        entry(paperclipMenu(view), "From this computer...").fire();
        assertEquals(List.of(room), handed);
        assertEquals(List.of("Attach files for Anna"), titles);
    }

    /** Why the reader may not send files, each a case of {@link #menuOffWithThePaperclip(String)}. */
    static Stream<String> paperclipOff() {
        return Stream.of("no open room", "no onSendFiles", "a notice", "no connection");
    }

    @Test
    @DisplayName("the menu's first entry comes from ChatTexts, the host's entries from their sources")
    void menuTextReplaced() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        view.getFileSources().add(new ChatFileSource("Aus meinen Dateien...", chosen -> { }));
        paperclip(view).fire();

        host.model.getTexts().setFromThisComputerText("Von diesem Computer...");

        assertEquals(List.of("Von diesem Computer...", "Aus meinen Dateien..."), entries(paperclipMenu(view)));
        assertEquals("Von diesem Computer...", host.model.getTexts().getFromThisComputerText());
    }

    @Test
    @DisplayName("a source refuses a null text or handler, and the view's list refuses a null source")
    void sourceRefusesNull() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = host.view();

        assertThrows(NullPointerException.class, () -> new ChatFileSource(null, room -> { }));
        assertThrows(NullPointerException.class, () -> new ChatFileSource("From my files...", null));
        assertThrows(NullPointerException.class, () -> view.getFileSources().add(null));
        assertEquals(List.of(), view.getFileSources());
    }

    // --- Dropping ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("files dragged onto the conversation show a frame over it that says what the drop does and names"
            + " them; the drop attaches them in the strip above the input's text and calls no handler, the frame goes,"
            + " a text in the input stays")
    void dropAttachesTheFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        type(view, "Two files for you");

        assertTrue(view.fileAttaching().dragOver(List.of(plan, notes)), "the drag is refused");
        relayOut(view);

        Region frame = frame(view);
        assertEquals("Drop to attach 2 files for Anna", text(frame, ".chat-drop-title"));
        assertEquals("Plan.pdf\nNotes.txt", text(frame, ".chat-drop-names"));
        assertNull(shownNode(frame, ".chat-drop-folders"), "folders named without folders");
        assertEquals(sceneBounds(shownNode(view, ".chat-room")), sceneBounds(frame), "not over the conversation");

        assertTrue(view.fileAttaching().drop(List.of(plan, notes)), "the drop is not taken");
        relayOut(view);

        assertEquals(List.of(), host.sentFiles, "the drop sent the files");
        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));
        assertEquals("2 files to send", stripTitle(view));
        assertTrue(sceneBounds(strip(view)).getMaxY() <= sceneBounds(input(view)).getMinY(),
                "the strip not above the text");
        assertNull(frame(view), "the frame stays after the drop");
        assertEquals("Two files for you", input(view).getText());
    }

    @Test
    @DisplayName("one file: the frame says it attaches the file")
    void dropOneFile() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.group("Family", host.anna, host.ben));
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));

        view.fileAttaching().dragOver(List.of(plan));
        relayOut(view);

        assertEquals("Drop to attach the file for Family", text(frame(view), ".chat-drop-title"));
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

        assertTrue(view.fileAttaching().dragOver(dragged));
        relayOut(view);

        assertEquals("Drop to attach 2 files for Anna", text(frame(view), ".chat-drop-title"));
        assertEquals("Plan.pdf\nNotes.txt", text(frame(view), ".chat-drop-names"));
        assertEquals("Folders are not attached: Photos, School", text(frame(view), ".chat-drop-folders"));

        assertTrue(view.fileAttaching().drop(dragged));
        relayOut(view);
        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));
        press(view, KeyCode.ENTER);
        assertEquals(List.of(List.of(room, plan, notes)), host.sentFiles);
    }

    @Test
    @DisplayName("only folders: the frame says only files can be sent and names them; the drop is refused")
    void onlyFolders() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path photos = Files.createDirectory(folder.resolve("Photos"));

        assertFalse(view.fileAttaching().dragOver(List.of(photos)), "a drag of folders is accepted");
        relayOut(view);

        assertEquals("Only files can be sent.", text(frame(view), ".chat-drop-title"));
        assertNull(shownNode(frame(view), ".chat-drop-names"), "names without files");
        assertEquals("Folders are not attached: Photos", text(frame(view), ".chat-drop-folders"));

        assertFalse(view.fileAttaching().drop(List.of(photos)));
        relayOut(view);
        assertNull(strip(view), "folders attached");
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

        view.fileAttaching().dragOver(photos);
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

        view.fileAttaching().dragOver(List.of(plan));
        relayOut(view);
        view.fileAttaching().dragExited();
        relayOut(view);

        assertNull(frame(view));
        assertNull(strip(view), "a drag that left attached its files");
    }

    @Test
    @DisplayName("without onSendFiles, without an open room or without files a drag is refused and shows no frame")
    void dropRefused() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatView view = laidOut(host.view());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        List<Path> dragged = List.of(plan);

        assertFalse(view.fileAttaching().dragOver(dragged), "accepted without an open room");
        host.model.setOpenRoom(room);
        assertFalse(view.fileAttaching().dragOver(dragged), "accepted without onSendFiles");
        assertFalse(view.fileAttaching().drop(dragged), "taken without onSendFiles");
        view.setOnSendFiles((r, paths) -> fail("sent " + paths));
        assertFalse(view.fileAttaching().dragOver(List.of()), "accepted without files");
        relayOut(view);

        assertNull(frame(view));
    }

    @Test
    @DisplayName("in Secret a drag is refused with a frame that says files cannot be sent as a secret, without names"
            + " and folders, and a drop attaches nothing, since nothing attached goes beside a secret")
    void refusedInSecret() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = inSecret(host);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photos = Files.createDirectory(folder.resolve("Photos"));

        assertFalse(view.fileAttaching().dragOver(List.of(plan, photos)), "a drag is accepted in Secret");
        relayOut(view);

        assertEquals("Files cannot be sent as a secret.", text(frame(view), ".chat-drop-title"));
        assertNull(shownNode(frame(view), ".chat-drop-names"), "names in Secret");
        assertNull(shownNode(frame(view), ".chat-drop-folders"), "folders in Secret");

        assertFalse(view.fileAttaching().drop(List.of(plan)), "a drop is taken in Secret");
        relayOut(view);

        assertNull(frame(view));
        assertNull(strip(view), "files attached in Secret");
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("in Secret the paperclip, its menu's From this computer... and a host's source, and Share a file open"
            + " no dialog and call no source: the paperclip and its menu stay as they are, the view shows the tab"
            + " Chat, and the line under the input says that files cannot be sent as a secret")
    void choosingRefusedInSecret() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = inSecret(host);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        List<String> titles = new ArrayList<>();
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return List.of(plan);
        });
        assertFalse(paperclip(view).isDisabled(), "the paperclip is off in Secret");

        paperclip(view).fire();
        relayOut(view);

        assertEquals(List.of(), titles, "the paperclip asked for files in Secret");
        assertEquals("Files cannot be sent as a secret.", status(view));

        List<ChatRoom> handed = new ArrayList<>();
        view.getFileSources().add(new ChatFileSource("From my files...", handed::add));
        paperclip(view).fire();
        ContextMenu menu = paperclipMenu(view);

        assertEquals(List.of("From this computer...", "From my files..."), entries(menu));
        assertTrue(menu.getItems().stream().noneMatch(MenuItem::isDisable), "an entry is off in Secret");

        for (String source : List.of("From this computer...", "From my files...")) {
            labelField(view).setText("Wi-Fi " + source);
            relayOut(view);
            assertNull(status(view), "the line stays after the label changed");

            entry(menu, source).fire();
            relayOut(view);

            assertEquals("Files cannot be sent as a secret.", status(view), source);
        }
        assertEquals(List.of(), titles, "From this computer... asked for files in Secret");
        assertEquals(List.of(), handed, "a host's source was called in Secret");

        labelField(view).setText("Wi-Fi");
        showFiles(view);
        share(view).fire();
        relayOut(view);

        assertFalse(filesShown(view), "the tab Files stays after Share a file in Secret");
        assertEquals("Files cannot be sent as a secret.", status(view));
        assertEquals(List.of(), titles, "Share a file asked for files in Secret");
        assertNull(strip(view), "files attached in Secret");
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("the frame's texts come from ChatTexts, with the room, the number and the names filled in")
    void frameTextsReplaced() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        texts.setDropFilesText("{1} Dateien für {0} anhängen");
        texts.setDropFileText("Die Datei für {0} anhängen");
        texts.setMoreFilesText("und {0} weitere");
        texts.setFoldersNotAttachedText("Ordner werden nicht angehängt: {0}");
        texts.setOnlyFilesText("Nur Dateien werden gesendet.");
        List<Path> files = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            files.add(Files.createFile(folder.resolve("File-" + i + ".txt")));
        }
        Path photos = Files.createDirectory(folder.resolve("Photos"));

        view.fileAttaching().dragOver(List.of(files.get(0), files.get(1), files.get(2), files.get(3), files.get(4),
                files.get(5), photos));
        relayOut(view);
        assertEquals("6 Dateien für Anna anhängen", text(frame(view), ".chat-drop-title"));
        assertTrue(text(frame(view), ".chat-drop-names").endsWith("\nund 1 weitere"));
        assertEquals("Ordner werden nicht angehängt: Photos", text(frame(view), ".chat-drop-folders"));

        view.fileAttaching().dragOver(List.of(files.getFirst()));
        relayOut(view);
        assertEquals("Die Datei für Anna anhängen", text(frame(view), ".chat-drop-title"));

        view.fileAttaching().dragOver(List.of(photos));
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
        view.fileAttaching().setChooser((title, owner) -> {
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
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return null;
        });

        host.model.getTexts().setAttachFilesTitleText("Dateien für {0} anhängen");
        paperclip(view).fire();

        assertEquals(List.of("Dateien für Family anhängen"), titles);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** A view that sends files and secrets, laid out, its input on <i>Secret</i>. */
    private static ChatView inSecret(ChatTestHost host) {
        ChatView view = laidOut(host.viewSendingFiles());
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);
        secretMode(view).setSelected(true);
        relayOut(view);
        return view;
    }

    /** The paperclip beside the input. */
    static Button paperclip(ChatView view) {
        return shownNode(view, ".chat-attach") instanceof Button button ? button : fail("no paperclip shown");
    }

    /**
     * The paperclip's menu of the further sources as the paperclip filled it the last time it opened it; the view shows
     * it only in a shown window, so a test reads its entries here.
     */
    static ContextMenu paperclipMenu(ChatView view) {
        return view.fileAttaching().menu();
    }

    /** The menu's entry of the given text. */
    private static MenuItem entry(ContextMenu menu, String text) {
        return menu.getItems().stream()
                .filter(item -> text.equals(item.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no entry " + text + " in " + entries(menu)));
    }

    /** The frame over the conversation while files are dragged onto it, null while none shows. */
    static Region frame(ChatView view) {
        return shownNode(view, ".chat-drop-frame") instanceof Region frame ? frame : null;
    }
}
