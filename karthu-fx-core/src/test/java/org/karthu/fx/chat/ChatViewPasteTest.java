package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.command;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.type;

/**
 * Pasting into the chat view's input through its public interface, driven by a small test host in a themed scene that
 * is never shown, with a clipboard the test holds: files copied in a file manager are attached as a drop attaches
 * them, text pastes as text, and Ctrl+Shift+V pastes what the plain paste passed over. The keys go to the input's text
 * area as the scene hands them to the focus owner. The tests run on the JavaFX thread, as the host drives the view
 * there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewPasteTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Files -------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Ctrl+V with files copied in a file manager, which adds their paths as text, attaches the files to the"
            + " open room's draft, in their order, and pastes no text")
    void ctrlVAttachesCopiedFiles() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        type(view, "Here: ");
        clipboard.copyElsewhere(copiedFiles(plan, notes));

        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));
        assertEquals("Here: ", input(view).getText());
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("Ctrl+Shift+V with copied files pastes their paths as text, the text the file manager added, and"
            + " attaches nothing")
    void ctrlShiftVPastesThePaths() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        clipboard.copyElsewhere(copiedFiles(plan, notes));

        pressOn(input(view), KeyCode.V, true, true);
        relayOut(view);

        assertEquals(plan + "\n" + notes, input(view).getText());
        assertEquals(List.of(), attachedNames(view));
    }

    @Test
    @DisplayName("folders among copied files are left out and named in the line under the input, which goes as the"
            + " line of a text not sent goes; a clipboard with only folders says that only files can be sent")
    void foldersAreLeftOut() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path photos = Files.createDirectory(folder.resolve("Photos"));
        Path old = Files.createDirectory(folder.resolve("Old"));
        clipboard.copyElsewhere(copiedFiles(photos, plan, old));

        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertEquals("Folders are not attached: Photos, Old", status(view));

        type(view, "x");
        relayOut(view);

        assertNull(status(view), "the line stays after the text changed");

        clipboard.copyElsewhere(copiedFiles(photos));
        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals("Only files can be sent.", status(view));
        assertEquals(List.of("Plan.pdf"), attachedNames(view));
        assertEquals("x", input(view).getText(), "the folder's path pasted");
    }

    @Test
    @DisplayName("a file attached already is skipped without a note, and a paste that leaves nothing out takes the"
            + " note of the paste before away")
    void aFileOnce() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        Path photos = Files.createDirectory(folder.resolve("Photos"));
        clipboard.copyElsewhere(copiedFiles(photos));
        shortcut(view, KeyCode.V);
        clipboard.copyElsewhere(copiedFiles(plan));

        shortcut(view, KeyCode.V);
        relayOut(view);

        assertNull(status(view), "the note of the paste before stays");

        clipboard.copyElsewhere(copiedFiles(notes, plan));
        shortcut(view, KeyCode.V);
        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));
        assertNull(status(view), "a note on a file attached already");
    }

    @Test
    @DisplayName("without onSendFiles the clipboard counts as text only: Ctrl+V with copied files pastes their paths,"
            + " and files without text paste nothing")
    void withoutTheHandlerOnlyText() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        clipboard.copyElsewhere(copiedFiles(plan));

        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(plan.toString(), input(view).getText());
        assertEquals(List.of(), attachedNames(view));

        clipboard.copyElsewhere(Map.of(DataFormat.FILES, asFiles(List.of(plan))));
        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(plan.toString(), input(view).getText());
        assertNull(status(view));
    }

    @Test
    @DisplayName("Shift+Insert and the context menu's Paste follow the rule of Ctrl+V: copied files are attached")
    void everyWayOfPasting() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        Path notes = Files.createFile(folder.resolve("Notes.txt"));
        clipboard.copyElsewhere(copiedFiles(plan));

        pressOn(input(view), KeyCode.INSERT, true, false);
        relayOut(view);

        assertEquals(List.of("Plan.pdf"), attachedNames(view));

        clipboard.copyElsewhere(copiedFiles(notes));
        menuEntry(view, "chat-input-paste").fire();
        relayOut(view);

        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));
        assertEquals("", input(view).getText());
    }

    @Test
    @DisplayName("the text area's context menu has JavaFX's entries in the view's texts, each enabled as it applies"
            + " when the menu opens; Paste also for files without text, which JavaFX's own menu offers no Paste for")
    void contextMenu() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));

        assertEquals(List.of("Undo", "Redo", "Cut", "Copy", "Paste", "Delete", "", "Select all"),
                menu(view).getItems().stream().map(item -> item.getText() == null ? "" : item.getText()).toList());
        assertEquals(List.of("chat-input-undo", "chat-input-redo", "chat-input-cut", "chat-input-copy",
                "chat-input-paste", "chat-input-delete"), disabledEntries(view), "with nothing to act on");

        type(view, "Plan for Monday");
        input(view).selectRange(0, 5);
        clipboard.copyElsewhere(Map.of(DataFormat.FILES, asFiles(List.of(plan))));

        assertEquals(List.of("chat-input-redo"), disabledEntries(view), "with a selection, an undo and files");

        menuEntry(view, "chat-input-delete").fire();
        assertEquals("for Monday", input(view).getText());
        menuEntry(view, "chat-input-select-all").fire();
        assertEquals("for Monday", input(view).getSelectedText());
        menuEntry(view, "chat-input-undo").fire();
        assertEquals("Plan for Monday", input(view).getText());

        host.model.getTexts().setInputPasteText("Einfügen");
        assertEquals("Einfügen", menuEntry(view, "chat-input-paste").getText());
    }

    @Test
    @DisplayName("Ctrl+V attaches nothing outside the input's text area: not in the conversation, not in the search")
    void onlyInTheInput() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "The plan");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        clipboard.copyElsewhere(copiedFiles(plan));

        pressOn(shownNode(view, ".chat-messages"), KeyCode.V, false, true);
        view.conversationSearch().open();
        relayOut(view);
        pressOn(shownNode(view, ".chat-search-field"), KeyCode.V, false, true);
        relayOut(view);

        assertEquals(List.of(), attachedNames(view));
    }

    @Test
    @DisplayName("with the view's commands registered, Ctrl+Shift+V is a fixed command without an action in the"
            + " input's context, named after its text, and the view still handles the key")
    void pasteOtherAsFixedCommand() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        CommandRegistry registry = new CommandRegistry(view.getScene());

        view.registerCommands(registry, registry.addGroup("chat", "Chat"), "chat");

        Command pasteOther = command(registry, "chat.paste.other");
        assertTrue(pasteOther.isFixed(), "not fixed");
        assertSame(command(registry, "chat.send").getContext(), pasteOther.getContext());
        assertEquals(Shortcut.of(KeyCode.V, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT), pasteOther.getShortcut());
        assertEquals("Paste the other content", pasteOther.getName());
        host.model.getTexts().setPasteOtherCommandText("Anderes einfügen");
        assertEquals("Anderes einfügen", pasteOther.getName());

        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        clipboard.copyElsewhere(copiedFiles(plan));
        input(view).requestFocus();
        pressOn(input(view), KeyCode.V, true, true);

        assertEquals(plan.toString(), input(view).getText());
    }

    // --- Text --------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("with only text on the clipboard Ctrl+V and Ctrl+Shift+V paste it in place of the selection, as"
            + " before, and attach nothing")
    void textPastesAsText() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClipboard clipboard = TestClipboard.on(view);
        type(view, "See you at noon");
        input(view).selectRange(11, 15);
        clipboard.copyElsewhere("three");

        shortcut(view, KeyCode.V);

        assertEquals("See you at three", input(view).getText());

        pressOn(input(view), KeyCode.V, true, true);
        relayOut(view);

        assertEquals("See you at threethree", input(view).getText());
        assertEquals(List.of(), attachedNames(view));
    }

    // --- The clipboard and the keys ----------------------------------------------------------------------------------

    /** What a file manager puts on the clipboard for copied files: the files, and their paths as text, a line each. */
    static Map<DataFormat, Object> copiedFiles(Path... files) {
        Map<DataFormat, Object> content = new LinkedHashMap<>();
        content.put(DataFormat.FILES, Arrays.stream(files).map(Path::toFile).toList());
        content.put(DataFormat.PLAIN_TEXT, Arrays.stream(files).map(Path::toString).collect(Collectors.joining("\n")));
        return content;
    }

    /** Presses the key with the shortcut key, Ctrl where the tests run, in the input's text area. */
    static void shortcut(ChatView view, KeyCode key) {
        pressOn(input(view), key, false, true);
    }

    /** Presses a key with Shift or Ctrl or both at a node, as at the node with the focus. */
    static void pressOn(Node node, KeyCode key, boolean shift, boolean control) {
        Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, shift, control, false, false));
    }

    /** The input's context menu, as it is about to show. */
    static ContextMenu menu(ChatView view) {
        ContextMenu menu = input(view).getContextMenu();
        assertNotNull(menu, "the input has no context menu of its own");
        Event.fireEvent(menu, new WindowEvent(menu, WindowEvent.WINDOW_SHOWING));
        return menu;
    }

    /** The entry of the input's context menu with a style class, as the menu is about to show. */
    static MenuItem menuEntry(ChatView view, String styleClass) {
        return menu(view).getItems().stream().filter(item -> item.getStyleClass().contains(styleClass)).findFirst()
                .orElseGet(() -> fail("no entry " + styleClass));
    }

    /** The style classes of the input's context menu's disabled entries, as the menu is about to show. */
    static List<String> disabledEntries(ChatView view) {
        return menu(view).getItems().stream().filter(MenuItem::isDisable)
                .map(item -> item.getStyleClass().getLast()).toList();
    }

    /** The files of a list of files as the clipboard holds it. */
    static List<File> asFiles(List<Path> paths) {
        return paths.stream().map(Path::toFile).toList();
    }
}
