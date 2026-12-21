package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.command;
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
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;
import static org.karthu.fx.chat.ChatViewSecretInputTest.valueField;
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
        view.fileAttaching().drop(List.of(plan, notes));
        view.fileAttaching().drop(List.of(photo));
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
        view.fileAttaching().drop(List.of(plan));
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

        view.fileAttaching().drop(List.of(plan, notes));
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

        view.fileAttaching().drop(List.of(notes));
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
        view.fileAttaching().drop(List.of(plan));
        type(view, "For Anna");
        press(view, KeyCode.ENTER);

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(strip(view), "Anna's files in Ben's room");
        view.fileAttaching().drop(List.of(notes));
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
        view.fileAttaching().drop(List.of(plan));

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertNull(strip(view), "Anna's files in Ben's room");
        view.fileAttaching().drop(List.of(notes));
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
        view.fileAttaching().setChooser((title, owner) -> List.of(photo, plan));

        view.fileAttaching().drop(List.of(plan, notes, plan));
        view.fileAttaching().drop(List.of(notes));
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
        view.fileAttaching().drop(List.of(plan, notes));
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

        view.fileAttaching().drop(List.of(plan, notes));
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
        view.fileAttaching().drop(List.of(log));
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
        view.fileAttaching().drop(List.of(plan));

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

    @Test
    @DisplayName("in Secret the attached files stay in sight, their strip disabled, and Enter sends only the secret;"
            + " back on Text or Code the strip is enabled and the files go with the next send")
    void filesWaitInSecret() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        List<ChatContent.Secret> secrets = new ArrayList<>();
        view.setOnSendSecret((to, secret) -> {
            secrets.add(secret);
            return CompletableFuture.completedFuture(null);
        });
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        view.fileAttaching().drop(List.of(plan));
        relayOut(view);
        secretMode(view).setSelected(true);
        relayOut(view);

        assertTrue(strip(view).isDisabled(), "the strip is on in Secret");
        assertTrue(strip(view).getPseudoClassStates().contains(PseudoClass.getPseudoClass("disabled")), "no :disabled");
        assertEquals(List.of("Plan.pdf"), attachedNames(view));

        codeMode(view).setSelected(true);
        relayOut(view);

        assertFalse(strip(view).isDisabled(), "the strip stays off on Code");

        secretMode(view).setSelected(true);
        relayOut(view);
        ChatViewSecretInputTest.type(view, "s3cr3t");
        ChatViewSecretInputTest.press(valueField(view), KeyCode.ENTER, false);
        relayOut(view);

        assertEquals(List.of(new ChatContent.Secret("", "s3cr3t")), secrets);
        assertEquals(List.of(), host.sentFiles, "files sent with the secret");
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertFalse(strip(view).isDisabled(), "the strip stays off on Text after the secret");

        press(view, KeyCode.ENTER);

        assertEquals(List.of(List.of(room, plan)), host.sentFiles);
    }

    // --- Taking files back ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Remove all in the strip's head, a link out of the tab order, takes every attached file back and keeps"
            + " the text, the focus in the text area; its text comes from ChatTexts")
    void removeAll() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileAttaching().drop(List.of(plan, notes));
        type(view, "The plan");
        relayOut(view);

        Hyperlink removeAll = (Hyperlink) shownNode(strip(view), ".chat-attachments-remove-all");
        assertEquals("Remove all", removeAll.getText());
        assertFalse(removeAll.isFocusTraversable(), "Remove all in the tab order");
        Node head = shownNode(strip(view), ".chat-attachments-head");
        assertTrue(sceneBounds(removeAll).getMaxX() >= sceneBounds(head).getMaxX() - 0.5,
                "Remove all not at the head's end");
        host.model.getTexts().setRemoveAllAttachedText("Alle entfernen");
        assertEquals("Alle entfernen", removeAll.getText());

        removeAll.fire();
        relayOut(view);

        assertNull(strip(view), "files left after Remove all");
        assertEquals("The plan", input(view).getText());
        assertSame(input(view), view.getScene().getFocusOwner());
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("Escape in the text area takes every attached file back and keeps the text; without attached files it"
            + " goes on as before, the input taking nothing of it")
    void escapeTakesAllBack() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        List<KeyCode> passedOn = new ArrayList<>();
        view.addEventHandler(KeyEvent.KEY_PRESSED, event -> passedOn.add(event.getCode()));
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileAttaching().drop(List.of(plan, notes));
        type(view, "The plan");

        press(view, KeyCode.ESCAPE);
        relayOut(view);

        assertNull(strip(view), "files left after Escape");
        assertEquals("The plan", input(view).getText());
        assertEquals(List.of(), passedOn, "Escape went on after taking the files back");
        assertEquals(List.of(), host.sentFiles);

        press(view, KeyCode.ESCAPE);

        assertEquals(List.of(KeyCode.ESCAPE), passedOn, "the input took Escape without attached files");
        assertEquals("The plan", input(view).getText());
    }

    @Test
    @DisplayName("the tiles are in the tab order, before the text area, each named by its file; Delete or Backspace on"
            + " the focused tile takes its file back, the focus going to the next tile, else to the one before, else"
            + " to the text area, which keeps its text")
    void deleteTakesTheFocusedTileBack() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        Path photo = Files.createFile(folder.resolve("Photo.jpg"));
        view.fileAttaching().drop(List.of(plan, notes, photo));
        type(view, "The plan");
        relayOut(view);
        List<Region> tiles = attachedTiles(view);
        for (Region tile : tiles) {
            assertTrue(tile.isFocusTraversable(), "a tile out of the tab order");
        }
        assertEquals("Plan.pdf", tiles.getFirst().getAccessibleText());

        tiles.get(1).requestFocus();
        pressOn(tiles.get(1), KeyCode.DELETE);
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Photo.jpg"), attachedNames(view));
        assertSame(attachedTiles(view).get(1), view.getScene().getFocusOwner(), "the focus not on the next tile");

        pressOn(attachedTiles(view).get(1), KeyCode.BACK_SPACE);
        relayOut(view);

        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertSame(attachedTiles(view).getFirst(), view.getScene().getFocusOwner(), "the focus not on the tile before");

        pressOn(attachedTiles(view).getFirst(), KeyCode.DELETE);
        relayOut(view);

        assertNull(strip(view));
        assertSame(input(view), view.getScene().getFocusOwner(), "the focus not in the text area");
        assertEquals("The plan", input(view).getText());
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("above the tile limit Show all 7 files is in the tab order, unlike a group card's, so that the"
            + " keyboard reaches the folded tiles")
    void showAllInTheTabOrder() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        view.setGroupTileLimit(1);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileAttaching().drop(List.of(plan, notes));
        relayOut(view);

        assertTrue(shownNode(strip(view), ".chat-attachments-toggle").isFocusTraversable());
    }

    @Test
    @DisplayName("with the view's commands registered, Escape and Delete are fixed commands without an action in the"
            + " input's context, Remove all and Remove after the texts, and the view still handles the keys")
    void keysAsFixedCommands() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        CommandRegistry registry = new CommandRegistry(view.getScene());

        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");

        Command removeAll = command(registry, "chat.remove.all.attached");
        Command remove = command(registry, "chat.remove.attached");
        for (Command command : List.of(removeAll, remove)) {
            assertTrue(command.isFixed(), command.getId() + " not fixed");
            assertSame(command(registry, "chat.send").getContext(), command.getContext(), command.getId());
        }
        assertEquals(Shortcut.of(KeyCode.ESCAPE), removeAll.getShortcut());
        assertEquals(Shortcut.of(KeyCode.DELETE), remove.getShortcut());
        assertEquals("Remove all", removeAll.getName());
        assertEquals("Remove", remove.getName());
        host.model.getTexts().setRemoveAllAttachedText("Alle entfernen");
        host.model.getTexts().setRemoveAttachedText("Entfernen");
        assertEquals("Alle entfernen", removeAll.getName());
        assertEquals("Entfernen", remove.getName());

        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        view.fileAttaching().drop(List.of(plan, notes));
        relayOut(view);
        attachedTiles(view).getFirst().requestFocus();
        pressOn(view.getScene().getFocusOwner(), KeyCode.DELETE);
        relayOut(view);
        assertEquals(List.of("Notes.txt"), attachedNames(view));

        input(view).requestFocus();
        press(view, KeyCode.ESCAPE);
        relayOut(view);
        assertNull(strip(view), "files left after Escape");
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

    /** Presses a key at a node, as at the node with the focus. */
    static void pressOn(Node node, KeyCode key) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }

    /** The title in the strip's head, such as <i>2 files to send</i>. */
    static String stripTitle(ChatView view) {
        Region strip = strip(view);
        return strip != null ? shownText(strip, ".chat-attachments-title") : fail("no strip shown");
    }
}
