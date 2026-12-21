package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatViewInputTest.codeMode;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.sendButton;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewSendingFilesTest.paperclip;

/**
 * The files the reader attached to the input through the chat view's public interface, driven by a small test host in
 * a themed scene that is never shown: they wait as tiles in the strip above the text until the reader sends, and
 * Enter or the paper plane sends the text first and then the files in one call of {@code onSendFiles}. The files come
 * through the drop and the paperclip's chooser, the seams of {@link ChatViewSendingFilesTest}; the keys go to the
 * input as in {@link ChatViewInputTest}. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewAttachedFilesTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Sending -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Enter sends the text through onSend while the attached files wait, the input and the strip disabled;"
            + " once the text's stage completes the input clears, then onSendFiles gets every attached file in one"
            + " call, in the order attached, and the strip goes")
    void enterSendsTheTextThenTheFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);
        List<String> textWhenFilesWent = new ArrayList<>();
        List<List<Object>> sentFiles = new ArrayList<>();
        view.setOnSendFiles((to, paths) -> {
            textWhenFilesWent.add(input(view).getText());
            List<Object> call = new ArrayList<>(List.of(to));
            call.addAll(paths);
            sentFiles.add(call);
        });
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));
        view.fileSending().drop(List.of(plan, notes));
        view.fileSending().drop(List.of(photo));
        type(view, "Here are the files:");

        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals(List.of("Here are the files:"), List.of(sends.last().markdown()));
        assertEquals(List.of(), sentFiles, "the files went before the text's stage completed");
        assertTrue(input(view).isDisabled(), "the input takes text while it sends");
        assertTrue(strip(view).isDisabled(), "the strip takes changes while the text is sent");
        assertEquals(List.of("Plan.pdf", "Notes.txt", "Photo.jpg"), attachedNames(view));

        sends.last().stage().complete(null);
        settle(view);

        assertEquals(List.of(List.of(room, plan, notes, photo)), sentFiles);
        assertEquals(List.of(""), textWhenFilesWent, "the files went before the input cleared");
        assertNull(strip(view), "the strip stays after sending");
        assertEquals("", input(view).getText());
    }

    @Test
    @DisplayName("when the text's stage fails, the text and the files stay and the line says why; the next Enter"
            + " sends both again")
    void failedTextKeepsTheFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Sends sends = new Sends(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        view.fileSending().drop(List.of(plan));
        type(view, "The plan");

        press(view, KeyCode.ENTER);
        sends.last().stage().completeExceptionally(new IllegalStateException("the server is busy"));
        settle(view);

        assertEquals(List.of(), host.sentFiles, "the files went after a failed text");
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertFalse(strip(view).isDisabled(), "the strip stays disabled after the failure");
        assertEquals("The plan", input(view).getText());
        assertEquals("Not sent: the server is busy", status(view));

        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);

        assertEquals(2, sends.size());
        assertEquals(List.of(List.of(room, plan)), host.sentFiles);
        assertNull(strip(view));
    }

    @Test
    @DisplayName("with a blank text Enter and the paper plane send the attached files at once; the paper plane is on"
            + " while files wait, also with a blank text, and the strip takes no room once they went")
    void blankTextSendsTheFilesAtOnce() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Sends sends = new Sends(view);
        double height = shownNode(view, ".chat-input").getLayoutBounds().getHeight();
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));

        assertTrue(sendButton(view).isDisabled(), "the paper plane is on without text and files");

        view.fileSending().drop(List.of(plan, notes));
        type(view, " \n ");
        relayOut(view);

        assertFalse(sendButton(view).isDisabled(), "the paper plane is off while files wait");
        assertTrue(shownNode(view, ".chat-input").getLayoutBounds().getHeight() > height, "the strip takes no room");

        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals(0, sends.size(), "the blank text was sent");
        assertEquals(List.of(List.of(room, plan, notes)), host.sentFiles);
        assertNull(strip(view));
        assertEquals(height, shownNode(view, ".chat-input").getLayoutBounds().getHeight(), 0.5,
                "the strip still takes room");
        assertTrue(sendButton(view).isDisabled(), "the paper plane stays on without files");

        view.fileSending().drop(List.of(notes));
        sendButton(view).fire();

        assertEquals(List.of(List.of(room, plan, notes), List.of(room, notes)), host.sentFiles);
    }

    @Test
    @DisplayName("the files of a text go to the room it was sent in, also when the reader opened another room while"
            + " it was sent; the other room keeps its own strip")
    void filesGoToTheirRoom() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSendingFiles());
        Sends sends = new Sends(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileSending().drop(List.of(plan));
        type(view, "For Anna");
        press(view, KeyCode.ENTER);

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(strip(view), "Anna's files in Ben's room");
        view.fileSending().drop(List.of(notes));
        sends.last().stage().complete(null);
        settle(view);

        assertEquals(List.of(List.of(anna, plan)), host.sentFiles);
        assertEquals(List.of("Notes.txt"), attachedNames(view), "Anna's send took Ben's files");

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertNull(strip(view), "Anna's sent files still attached");
        assertEquals("", input(view).getText());
    }

    @Test
    @DisplayName("the attached files belong to the room's draft: another room shows its own strip, and the files are"
            + " back when the reader returns; Enter sends a room's files to that room only")
    void filesPerRoom() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSendingFiles());
        new Sends(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileSending().drop(List.of(plan));

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(strip(view), "Anna's files in Ben's room");
        view.fileSending().drop(List.of(notes));
        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals(List.of("Plan.pdf"), attachedNames(view));

        press(view, KeyCode.ENTER);
        host.model.setOpenRoom(ben);
        relayOut(view);

        assertEquals(List.of(List.of(anna, plan)), host.sentFiles);
        assertEquals(List.of("Notes.txt"), attachedNames(view));
    }

    @Test
    @DisplayName("a file attached already is skipped without a note, by a drop and by the paperclip; the order is the"
            + " order attached")
    void aFileOnce() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));
        view.fileSending().setChooser((title, owner) -> List.of(photo, plan));

        view.fileSending().drop(List.of(plan, notes, plan));
        view.fileSending().drop(List.of(notes));
        paperclip(view).fire();
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Notes.txt", "Photo.jpg"), attachedNames(view));
        assertNull(status(view), "a note under the input");

        press(view, KeyCode.ENTER);

        assertEquals(List.of(List.of(room, plan, notes, photo)), host.sentFiles);
    }

    @Test
    @DisplayName("a tile shows the icon of the file's type, the name shortened in the middle with its extension kept"
            + " and the full name in its tooltip, no bar and no mark; its × takes the file back")
    void tiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Projektplan-v3.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileSending().drop(List.of(plan, notes));
        relayOut(view);

        Region tile = attachedTiles(view).getFirst();
        assertEquals("Proj…-v3.pdf", ((Label) shownNode(tile, ".chat-file-tile-name")).getText());
        assertEquals(BootstrapIcons.FILE_EARMARK_RICHTEXT,
                ((FontIcon) shownNode(tile, ".chat-file-tile-icon")).getIconCode());
        assertEquals(BootstrapIcons.FILE_EARMARK_TEXT,
                ((FontIcon) shownNode(attachedTiles(view).get(1), ".chat-file-tile-icon")).getIconCode());
        assertNull(shownNode(tile, ".chat-file-tile-progress"), "a bar on an attached file");
        assertNull(shownNode(tile, ".chat-file-tile-mark"), "a mark on an attached file");
        assertNull(shownNode(tile, ".chat-file-tile-actions"), "a file's actions on an attached file");
        Button remove = (Button) shownNode(tile, ".chat-file-tile-remove");
        assertEquals("Remove", remove.getTooltip().getText());
        assertEquals("Remove", remove.getAccessibleText());
        assertFalse(remove.isFocusTraversable(), "the × in the tab order");
        assertTrue(sceneBounds(remove).getMaxX() <= sceneBounds(tile).getMaxX() + 0.5
                && sceneBounds(remove).getMinY() <= sceneBounds(shownNode(tile, ".chat-file-tile-name")).getMinY(),
                "the × not on the tile's top right corner");

        remove.fire();
        relayOut(view);

        assertEquals(List.of("Notes.txt"), attachedNames(view));
        assertEquals("1 file to send", stripTitle(view));
        assertEquals(List.of(), host.sentFiles);

        ((Button) shownNode(attachedTiles(view).getFirst(), ".chat-file-tile-remove")).fire();
        relayOut(view);

        assertNull(strip(view), "the strip stays without files");
    }

    @Test
    @DisplayName("the strip's texts come from ChatTexts, with the number filled in")
    void textsReplaced() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        texts.setAttachedFileText("1 Datei zum Senden");
        texts.setAttachedFilesText("{0} Dateien zum Senden");
        texts.setRemoveAttachedText("Entfernen");
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));

        view.fileSending().drop(List.of(plan, notes));
        relayOut(view);

        assertEquals("2 Dateien zum Senden", stripTitle(view));
        assertEquals("Entfernen",
                ((Button) shownNode(attachedTiles(view).getFirst(), ".chat-file-tile-remove")).getTooltip().getText());

        texts.setAttachedFilesText("{0} Dateien warten");
        assertEquals("2 Dateien warten", stripTitle(view));
        ((Button) shownNode(attachedTiles(view).getFirst(), ".chat-file-tile-remove")).fire();
        relayOut(view);

        assertEquals("1 Datei zum Senden", stripTitle(view));
    }

    @Test
    @DisplayName("a text in Code goes as a fenced block, as today, and the files after it")
    void codeThenFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Sends sends = new Sends(view);
        Path log = Files.createFile(folder.resolve("Server.log"));
        view.fileSending().drop(List.of(log));
        codeMode(view).fire();
        type(view, "int answer = 42;");

        press(view, KeyCode.ENTER);
        sends.last().stage().complete(null);
        settle(view);

        assertEquals("```java\nint answer = 42;\n```", sends.last().markdown());
        assertEquals(List.of(List.of(room, log)), host.sentFiles);
    }

    @Test
    @DisplayName("without the connection the input and the strip are disabled and keep the files; once connected"
            + " they are enabled again with the files still there")
    void filesWaitForTheConnection() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        view.fileSending().drop(List.of(plan));

        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);

        assertTrue(strip(view).isDisabled(), "the strip is on without the connection");
        press(view, KeyCode.ENTER);
        assertEquals(List.of(), host.sentFiles, "files sent without the connection");

        host.model.setConnection(ChatConnection.connected());
        relayOut(view);

        assertFalse(strip(view).isDisabled(), "the strip stays off once connected");
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        press(view, KeyCode.ENTER);
        assertEquals(List.of(List.of(room, plan)), host.sentFiles);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The strip of the attached files above the input's text, null while none shows. */
    static Region strip(ChatView view) {
        return shownNode(view, ".chat-attachments") instanceof Region strip ? strip : null;
    }

    /** The tiles the strip shows, in their order; none while no strip shows. */
    static List<Region> attachedTiles(ChatView view) {
        Region strip = strip(view);
        List<Region> tiles = new ArrayList<>();
        if (strip != null) {
            for (Node tile : strip.lookupAll(".chat-file-tile")) {
                if (shown(tile, strip)) {
                    tiles.add((Region) tile);
                }
            }
        }
        return tiles;
    }

    /** The full names of the files whose tiles the strip shows, in their order, as their tooltips say them. */
    static List<String> attachedNames(ChatView view) {
        List<String> names = new ArrayList<>();
        for (Region tile : attachedTiles(view)) {
            names.add(((Label) shownNode(tile, ".chat-file-tile-name")).getTooltip().getText());
        }
        return names;
    }

    /** The title in the strip's head, such as <i>2 files to send</i>. */
    static String stripTitle(ChatView view) {
        Region strip = strip(view);
        return strip != null ? shownText(strip, ".chat-attachments-title") : fail("no strip shown");
    }
}
