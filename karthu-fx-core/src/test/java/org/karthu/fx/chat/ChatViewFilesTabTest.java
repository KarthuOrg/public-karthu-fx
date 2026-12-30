package org.karthu.fx.chat;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.form.SearchInput;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.at;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.command;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shown;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.today;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewSavingTest.save;
import static org.karthu.fx.chat.ChatViewUploadsTest.actions;
import static org.karthu.fx.chat.ChatViewUploadsTest.button;
import static org.karthu.fx.chat.ChatViewUploadsTest.decimalPoint;
import static org.karthu.fx.chat.ChatViewUploadsTest.info;
import static org.karthu.fx.command.Shortcut.Modifier.CTRL;
import static org.karthu.fx.command.Shortcut.Modifier.SHIFT;

/**
 * The chat view's tab <i>Files</i> through its public interface, driven by a small test host in a themed scene that is
 * never shown: the tabs in the header, the table of every file of the room with its columns, its order and the state
 * of each file as icon buttons, the columns' widths, sorting by every column, the search by name, sharing and saving
 * from the tab, and the reader's storage use. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFilesTabTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- The tabs ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the header holds the tabs Chat and Files after the room's names; Chat shows the conversation and the"
            + " input, Files the table of the room's files without the input")
    void tabsInTheHeader() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(List.of("Chat", "Files"), tabTexts(view));
        assertTrue(tab(view, "Chat").isSelected());
        assertTrue(conversationShown(view));
        assertTrue(shown(view.lookup(".chat-input"), view));
        assertFalse(filesShown(view));

        tab(view, "Files").fire();
        relayOut(view);
        assertTrue(tab(view, "Files").isSelected());
        assertTrue(filesShown(view));
        assertFalse(conversationShown(view));
        assertFalse(shown(view.lookup(".chat-input"), view), "the input belongs to the Chat tab");

        tab(view, "Files").fire();
        assertTrue(tab(view, "Files").isSelected(), "a click on the selected tab keeps it");
        tab(view, "Chat").fire();
        relayOut(view);
        assertTrue(conversationShown(view));
        assertTrue(shown(view.lookup(".chat-input"), view));
        assertFalse(filesShown(view));
    }

    @Test
    @DisplayName("registering adds Show Chat tab on Ctrl+Shift+1 and Show Files tab on Ctrl+Shift+2 in the view's"
            + " context; the keys switch the tabs with the focus in the input or the files' search, Ctrl+F on the tab"
            + " Files searches the files, and the tabs' tooltips name the keys")
    void tabCommands() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        CommandRegistry registry = new CommandRegistry(view.getScene());
        CommandGroup group = registry.addGroup("chat", "Chat");

        view.registerCommands(registry, group, "chat");

        assertEquals(List.of("chat.search", "chat.show.chat", "chat.show.files", "chat.ring", "chat.emoji"),
                registry.getCommands().stream().filter(command -> !command.isFixed()).map(Command::getId).toList(),
                "the commands that are not the view's fixed keys");
        Command showChat = command(registry, "chat.show.chat");
        Command showFiles = command(registry, "chat.show.files");
        assertEquals("Show Chat tab", showChat.getName());
        assertEquals("Show Files tab", showFiles.getName());
        assertEquals(Shortcut.of(KeyCode.DIGIT1, CTRL, SHIFT), showChat.getDefaultShortcut());
        assertEquals(Shortcut.of(KeyCode.DIGIT2, CTRL, SHIFT), showFiles.getDefaultShortcut());
        for (Command command : List.of(showChat, showFiles)) {
            assertSame(group, command.getGroup());
            assertSame(view, command.getContext().getNode(), "the keys hold while the focus is in the view");
        }
        assertEquals("Files (" + showFiles.getShortcutDisplayText() + ")", tab(view, "Files").getTooltip().getText());
        assertEquals("Chat (" + showChat.getShortcutDisplayText() + ")", tab(view, "Chat").getTooltip().getText());

        view.lookup(".chat-input-text").requestFocus();
        press(view, KeyCode.DIGIT2, CTRL, SHIFT);
        assertTrue(filesShown(view));
        assertSame(search(view).getFocusTarget(), view.getScene().getFocusOwner(), "the focus in the files' search");

        search(view).setText("plan");
        tab(view, "Files").requestFocus();
        press(view, KeyCode.F, CTRL);
        assertSame(search(view).getFocusTarget(), view.getScene().getFocusOwner(), "Ctrl+F searches the files");
        assertEquals("plan", search(view).getTextField().getSelectedText());
        assertFalse(shown(view.lookup(".chat-search"), view), "the conversation's search stays closed");

        press(view, KeyCode.DIGIT1, CTRL, SHIFT);
        assertTrue(conversationShown(view));
        assertSame(view.lookup(".chat-input-text"), view.getScene().getFocusOwner(), "the focus in the input");

        host.model.getTexts().setShowFilesCommandText("Dateien zeigen");
        host.model.getTexts().setFilesTabText("Dateien");
        assertEquals("Dateien zeigen", showFiles.getName());
        assertEquals("Dateien (" + showFiles.getShortcutDisplayText() + ")",
                tab(view, "Dateien").getTooltip().getText());
        host.model.setOpenRoom(null);
        assertTrue(showChat.isDisabled() && showFiles.isDisabled(), "without an open room");
    }

    // --- The table ---------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the table lists the room's files, not the loaded messages' files, newest first, with name, sender,"
            + " date, size and Save")
    void tableOfTheRoomsFiles() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = new ChatFile("Plan.pdf", 18_000_000, "application/pdf", host.anna, at(2025, 3, 4, 18, 30));
        ChatFile photo = new ChatFile("Beach.jpg", 2_400_000, "image/jpeg", host.me, today(9, 15));
        ChatFile notes = new ChatFile("notes.txt", 512, "text/plain", host.anna, at(2026, 1, 20, 8, 5));
        room.getFiles().addAll(plan, photo, notes);
        host.share(room, ChatTestHost.file("Loaded only.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());

        showFiles(view);

        assertEquals(List.of("Beach.jpg", "notes.txt", "Plan.pdf"), names(view));
        TableRow<?> beach = row(view, "Beach.jpg");
        assertEquals("Lena", text(beach, ".chat-files-sender"));
        assertEquals("09:15", text(beach, ".chat-files-date"));
        assertEquals("2.4 MB", decimalPoint(text(beach, ".chat-files-size")));
        assertEquals(List.of("Save"), actions(stateOf(beach)));
        TableRow<?> notesRow = row(view, "notes.txt");
        assertEquals("Anna", text(notesRow, ".chat-files-sender"));
        assertEquals("512 B", text(notesRow, ".chat-files-size"));
        String date = text(notesRow, ".chat-files-date");
        assertTrue(date.startsWith("20 ") && date.endsWith(" 2026, 08:05"), date);
    }

    @Test
    @DisplayName("the table follows the room's list, every file's transfer and saved path, and the sender's name and"
            + " its tooltip")
    void tableFollowsTheRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = fileAt("Plan.pdf", 18_000_000, host.anna, today(9, 0));
        ChatFile notes = fileAt("Notes.txt", 2_000, host.me, today(8, 0));
        room.getFiles().addAll(plan, notes);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);
        assertEquals(List.of("Plan.pdf", "Notes.txt"), names(view));

        room.getFiles().add(fileAt("Newest.zip", 1_000, host.anna, today(10, 0)));
        assertEquals(List.of("Newest.zip", "Plan.pdf", "Notes.txt"), names(view));
        room.getFiles().remove(plan);
        assertEquals(List.of("Newest.zip", "Notes.txt"), names(view));
        room.getFiles().set(0, plan);
        assertEquals(List.of("Newest.zip", "Plan.pdf"), names(view));

        plan.setTransfer(new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        Region state = stateOf(row(view, "Plan.pdf"));
        assertEquals("4.5 MB of 18 MB, 2.5 MB/s, 6 s left", decimalPoint(info(state).getText()));
        assertEquals(List.of("Cancel"), actions(state));
        plan.setTransfer(new ChatTransfer.Done());
        plan.setSavedTo(Path.of("/home/lena/Downloads/Plan.pdf"));
        state = stateOf(row(view, "Plan.pdf"));
        assertEquals("Saved to " + Path.of("/home/lena/Downloads"), info(state).getText());
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(state));

        host.anna.setDisplayName("Anna Maria");
        assertEquals("Anna Maria", text(row(view, "Plan.pdf"), ".chat-files-sender"));
        assertEquals("Anna Maria\nPerson name: anna", senderTooltip(row(view, "Plan.pdf")),
                "the display name and below it the person name");
    }

    @Test
    @DisplayName("a room without files says so, and another room shows its own files on the tab Chat")
    void anotherRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        ben.getFiles().add(fileAt("Ben.pdf", 1_000, host.ben, today(9, 0)));
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);

        assertEquals(List.of(), names(view));
        assertEquals("No files in this conversation yet", placeholder(view));

        host.model.setOpenRoom(ben);
        relayOut(view);
        assertTrue(tab(view, "Chat").isSelected(), "a room opens on its conversation");
        assertTrue(conversationShown(view));
        showFiles(view);
        assertEquals(List.of("Ben.pdf"), names(view));

        anna.getFiles().add(fileAt("Anna.pdf", 1_000, host.anna, today(9, 0)));
        assertEquals(List.of("Ben.pdf"), names(view), "the room shown before is no longer followed");
    }

    // --- Sorting -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a click on a column's heading sorts by it, a second the other way round; files of the same value"
            + " come newest first")
    void sortingByEveryColumn() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = sortingRoom(host);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);
        assertEquals(List.of("Plan.pdf", "Über uns.md", "Zeugnis.pdf", "agenda.txt"), names(view), "newest first");

        sortBy(view, "Name");
        assertEquals(List.of("agenda.txt", "Plan.pdf", "Über uns.md", "Zeugnis.pdf"), names(view),
                "as a dictionary orders them, case and accents aside");
        sortBy(view, "Name");
        assertEquals(List.of("Zeugnis.pdf", "Über uns.md", "Plan.pdf", "agenda.txt"), names(view));

        sortBy(view, "Sent by");
        assertEquals(List.of("Plan.pdf", "agenda.txt", "Zeugnis.pdf", "Über uns.md"), names(view));

        sortBy(view, "Shared on");
        assertEquals(List.of("agenda.txt", "Zeugnis.pdf", "Über uns.md", "Plan.pdf"), names(view));

        sortBy(view, "Size");
        assertEquals(List.of("agenda.txt", "Über uns.md", "Zeugnis.pdf", "Plan.pdf"), names(view));

        sortBy(view, "State");
        assertEquals(List.of("agenda.txt", "Über uns.md", "Plan.pdf", "Zeugnis.pdf"), names(view),
                "not saved, failed, under way, saved");
        room.getFiles().getFirst().setSavedTo(Path.of("/home/lena/agenda.txt"));
        assertEquals(List.of("Über uns.md", "Plan.pdf", "Zeugnis.pdf", "agenda.txt"), names(view),
                "a file whose state changes moves");
    }

    // --- The search --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the search narrows the table by the files' names, case and accents aside, marks the match, and"
            + " says when nothing matches; another room empties it")
    void searchByName() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = sortingRoom(host);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);
        SearchInput search = search(view);
        assertEquals("Search files", search.getPromptText());

        search.setText("UBER");
        assertEquals(List.of("Über uns.md"), names(view));
        assertEquals(List.of("Über"), marks(row(view, "Über uns.md")));
        search.setText(".pdf");
        assertEquals(List.of("Plan.pdf", "Zeugnis.pdf"), names(view));
        search.setText("Anna");
        assertEquals(List.of(), names(view), "the search finds names, not senders");
        assertEquals("No file matches the search", placeholder(view));

        room.getFiles().add(fileAt("Anna's photo.jpg", 1_000, host.ben, today(12, 0)));
        assertEquals(List.of("Anna's photo.jpg"), names(view), "a new file that matches shows");

        search.setText("");
        assertEquals(5, names(view).size());
        search.setText("plan");
        host.model.setOpenRoom(host.direct(host.carl));
        host.model.setOpenRoom(room);
        relayOut(view);
        showFiles(view);
        assertEquals("", search(view).getText(), "another room empties the search");
        assertEquals(5, names(view).size());
    }

    // --- Sharing and saving ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Share a file is an icon button that chooses files as the paperclip does and attaches them to the"
            + " input, calling no handler, with the tab Chat shown, where the reader sees them; it is off without"
            + " onSendFiles and while the connection is not there")
    void shareAFile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        showFiles(view);
        Button share = share(view);
        assertIcon(share, BootstrapIcons.UPLOAD, "Share a file");
        assertTrue(share.isFocusTraversable(), "Share a file is not in the tab order");
        assertTrue(share.isDisabled(), "without onSendFiles");

        view = laidOut(host.viewSendingFiles());
        showFiles(view);
        share = share(view);
        List<String> titles = new ArrayList<>();
        Path plan = Path.of("/home/lena/Plan.pdf");
        Path notes = Path.of("/home/lena/Notes.txt");
        view.fileAttaching().setChooser((title, owner) -> {
            titles.add(title);
            return List.of(plan, notes);
        });
        assertFalse(share.isDisabled());
        share.fire();
        relayOut(view);
        assertEquals(List.of("Attach files for Anna"), titles);
        assertEquals(List.of(), host.sentFiles, "Share a file sent the files");
        assertFalse(filesShown(view), "the tab Files stays over the attached files");
        assertEquals(List.of("Plan.pdf", "Notes.txt"), attachedNames(view));

        host.model.setConnection(ChatConnection.notConnected());
        assertTrue(share.isDisabled(), "while the connection is not there");
        host.model.setConnection(ChatConnection.connected());
        host.model.getTexts().setShareFileText("Datei teilen");
        assertIcon(share, BootstrapIcons.UPLOAD, "Datei teilen");
    }

    @Test
    @DisplayName("Save in a row saves through the same path as in the conversation, and the file's state shows in"
            + " both places")
    void saveInBothPlaces(@TempDir Path temp) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(temp);
        ChatFile plan = host.share(room, ChatTestHost.file("Plan.pdf", 18_000_000, "application/pdf", host.anna))
                .getFile();
        ChatFile olderPlan = fileAt("Plan.pdf", 2_000, host.ben, at(2025, 3, 4, 18, 30));
        room.getFiles().addAll(plan, olderPlan);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);
        List<TableRow<?>> rows = rows(view);
        assertEquals(List.of(plan, olderPlan), rows.stream().map(TableRow::getItem).toList());

        save(stateOf(rows.getLast())).fire();
        tab(view, "Chat").fire();
        relayOut(view);
        save(card(view, "Plan.pdf")).fire();
        assertEquals(List.of(new ChatTestHost.Saved(olderPlan, temp.resolve("Plan.pdf")),
                new ChatTestHost.Saved(plan, temp.resolve("Plan (2).pdf"))), host.saved,
                "one way of saving: the name the tab handed to the host stays taken in the conversation");

        plan.setTransfer(new ChatTransfer.Waiting(1));
        showFiles(view);
        Region state = stateOf(rows(view).getFirst());
        assertEquals("Waiting, place 1", info(state).getText());
        assertEquals(List.of("Cancel"), actions(state));
        button(state, ".chat-file-cancel").fire();
        assertEquals(List.of(plan), host.cancelled);

        plan.setTransfer(new ChatTransfer.Done());
        plan.setSavedTo(temp.resolve("Plan (2).pdf"));
        assertEquals("Saved to " + temp, info(stateOf(rows(view).getFirst())).getText());
        tab(view, "Chat").fire();
        relayOut(view);
        assertEquals("Saved to " + temp, info(card(view, "Plan.pdf")).getText());
    }

    // --- The state's icons -------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the state's actions in a row are icon buttons, Save download, Open box-arrow-up-right, Show in folder"
            + " folder2-open, Cancel x and Try again arrow-clockwise, each with its text as tooltip and accessible text"
            + " and no text of its own, beside the bar and the line, and the card in the conversation shows the same icons")
    void stateIconButtons() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = host.share(room, ChatTestHost.file("Plan.pdf", 18_000_000, "application/pdf", host.anna))
                .getFile();
        room.getFiles().add(plan);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);

        assertIcon(stateOf(row(view, "Plan.pdf")), ".chat-file-save", BootstrapIcons.DOWNLOAD, "Save");

        plan.setTransfer(new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        Region state = stateOf(row(view, "Plan.pdf"));
        assertEquals(List.of("Cancel"), actions(state));
        assertIcon(state, ".chat-file-cancel", BootstrapIcons.X, "Cancel");
        assertTrue(shownNode(state, ".chat-file-progress") != null, "the bar stays");
        assertEquals("4.5 MB of 18 MB, 2.5 MB/s, 6 s left", decimalPoint(info(state).getText()), "the line stays");

        plan.setTransfer(new ChatTransfer.Failed("The disk is full."));
        state = stateOf(row(view, "Plan.pdf"));
        assertEquals(List.of("Try again", "Save"), actions(state));
        assertIcon(state, ".chat-file-retry", BootstrapIcons.ARROW_CLOCKWISE, "Try again");

        plan.setTransfer(new ChatTransfer.Done());
        plan.setSavedTo(Path.of("/home/lena/Downloads/Plan.pdf"));
        state = stateOf(row(view, "Plan.pdf"));
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(state));
        assertIcon(state, ".chat-file-open", BootstrapIcons.BOX_ARROW_UP_RIGHT, "Open");
        assertIcon(state, ".chat-file-show", BootstrapIcons.FOLDER2_OPEN, "Show in folder");
        button(state, ".chat-file-open").fire();
        button(state, ".chat-file-show").fire();
        assertEquals(List.of(plan), host.opened);
        assertEquals(List.of(plan), host.shownInFolder);

        tab(view, "Chat").fire();
        relayOut(view);
        Region card = card(view, "Plan.pdf");
        assertEquals(List.of("Open", "Show in folder", "Save"), actions(card));
        assertIcon(card, ".chat-file-save", BootstrapIcons.DOWNLOAD, "Save");
        assertIcon(card, ".chat-file-open", BootstrapIcons.BOX_ARROW_UP_RIGHT, "Open");
        assertIcon(card, ".chat-file-show", BootstrapIcons.FOLDER2_OPEN, "Show in folder");

        plan.setTransfer(new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        relayOut(view);
        assertIcon(card, ".chat-file-cancel", BootstrapIcons.X, "Cancel");
    }

    @Test
    @DisplayName("the icons' tooltips and accessible texts follow the model's texts")
    void stateIconTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = fileAt("Plan.pdf", 2_000, host.anna, today(9, 0));
        room.getFiles().add(plan);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);

        host.model.getTexts().setSaveFileText("Speichern");

        Button save = button(stateOf(row(view, "Plan.pdf")), ".chat-file-save");
        assertEquals("Speichern", save.getTooltip().getText());
        assertEquals("Speichern", save.getAccessibleText());
    }

    // --- The columns -------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("every column can be dragged, none has a maximum short of JavaFX's default, and the policy shares the"
            + " width across all columns")
    void everyColumnResizable() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSavingFiles());
        showFiles(view);
        TableView<?> table = table(view);

        assertSame(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS, table.getColumnResizePolicy());
        assertEquals(5, table.getColumns().size());
        for (TableColumn<?, ?> column : table.getColumns()) {
            assertTrue(column.isResizable(), column.getText());
            assertTrue(column.getMaxWidth() >= 5000, () -> column.getText() + " has a maximum");
        }
    }

    @Test
    @DisplayName("the columns open as wide as their header and content, a long name's column wider than the size's,"
            + " each at least as wide as its header, and the rest of the width shared out so that the table fills it")
    void columnsFitTheirContent() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        String longName = "The photos of the long summer holiday at the lake, all of them.zip";
        room.getFiles().addAll(fileAt(longName, 2_000, host.anna, today(9, 0)),
                fileAt("Plan.pdf", 18_000_000, host.anna, today(8, 0)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles(), 1400, 600);
        showFiles(view);
        relayOut(view);
        TableView<?> table = table(view);

        TableColumn<?, ?> name = column(table, "Name");
        TableColumn<?, ?> size = column(table, "Size");
        double nameText = ((Region) shownNode(row(view, longName), ".table-cell.chat-files-name .search-highlight"))
                .prefWidth(-1);
        assertTrue(name.getPrefWidth() >= nameText,
                () -> "the name's column " + name.getPrefWidth() + " < " + nameText);
        assertTrue(size.getPrefWidth() < name.getPrefWidth() / 3, () -> "the size's column " + size.getPrefWidth());
        double widths = 0;
        for (TableColumn<?, ?> column : table.getColumns()) {
            assertTrue(column.getWidth() >= column.getPrefWidth() - 0.5,
                    () -> column.getText() + " got no share: " + column.getWidth() + " < " + column.getPrefWidth());
            assertTrue(column.getMinWidth() >= headerTextWidth(table, column),
                    () -> column.getText() + "'s minimum cuts its header");
            widths += column.getWidth();
        }
        assertEquals(contentWidth(table), widths, 2, "the table filled");
        assertFalse(horizontalBarShown(table), "no horizontal scroll bar");
    }

    @Test
    @DisplayName("the widths start fresh with every room: another room's long name widens the name's column, and the"
            + " first room's short names narrow it again, each as the tab shows; the table keeps filling its width")
    void columnsStartFreshPerRoom() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        anna.getFiles().add(fileAt("a.txt", 2_000, host.anna, today(9, 0)));
        ChatRoom ben = host.direct(host.ben);
        ben.getFiles().add(fileAt("The minutes of the parents' evening in the autumn of 2026.pdf", 2_000, host.ben,
                today(9, 0)));
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSavingFiles(), 1400, 600);
        showFiles(view);
        relayOut(view);
        TableView<?> table = table(view);
        double shortName = column(table, "Name").getPrefWidth();

        host.model.setOpenRoom(ben);
        showFiles(view);
        double longName = column(table, "Name").getPrefWidth();

        host.model.setOpenRoom(anna);
        showFiles(view);

        assertTrue(longName > shortName + 100, () -> shortName + " then " + longName);
        assertEquals(shortName, column(table, "Name").getPrefWidth(), 0.5);
        assertEquals(contentWidth(table), table.getColumns().stream().mapToDouble(TableColumn::getWidth).sum(), 2);
    }

    @Test
    @DisplayName("the columns fit when the tab first shows, not while the conversation hides it: a file saved from its"
            + " card before shows its whole line in the state's column")
    void columnsFitWhenTheTabFirstShows() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile letter = fileAt("Brief an Jörg, Kopie.txt", 6, host.anna, today(9, 0));
        room.getFiles().add(letter);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles(), 800, 600);

        letter.setTransfer(new ChatTransfer.Done());
        letter.setSavedTo(Path.of("/home/lena/Documents/Family/Letters/Brief an Jörg, Kopie.txt"));
        relayOut(view);
        showFiles(view);

        Label line = info(stateOf(row(view, "Brief an Jörg, Kopie.txt")));
        assertEquals("Saved to /home/lena/Documents/Family/Letters", line.getText());
        assertWhole(line);
    }

    @Test
    @DisplayName("a file saved from the tab widens the state's column to its whole line, while the reader dragged no"
            + " column")
    void stateWidensWithASave() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile letter = fileAt("Brief an Jörg, Kopie.txt", 6, host.anna, today(9, 0));
        room.getFiles().add(letter);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles(), 800, 600);
        showFiles(view);

        letter.setTransfer(new ChatTransfer.Moving(4_500_000, 18_000_000, 2_500_000, Duration.ofSeconds(6)));
        relayOut(view);
        assertWhole(info(stateOf(row(view, "Brief an Jörg, Kopie.txt"))));
        letter.setTransfer(new ChatTransfer.Done());
        letter.setSavedTo(Path.of("/home/lena/Documents/Family/Letters/Brief an Jörg, Kopie.txt"));
        relayOut(view);

        assertWhole(info(stateOf(row(view, "Brief an Jörg, Kopie.txt"))));
    }

    @Test
    @DisplayName("a cell narrower than its content stays one line: a name too long for its column ends in an ellipsis"
            + " and keeps its marks, and no cell of the row draws a text beyond the row")
    void cellsStayOneLine() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile letter = fileAt("Brief an Jörg, Kopie.txt", 6, host.anna, today(9, 0));
        letter.setTransfer(new ChatTransfer.Done());
        letter.setSavedTo(Path.of("/home/lena/Documents/Family/Letters/Brief an Jörg, Kopie.txt"));
        room.getFiles().add(letter);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles(), 560, 600);
        showFiles(view);
        search(view).setText("jörg");
        relayOut(view);

        TableRow<?> row = row(view, "Brief an Jörg, Kopie.txt");
        for (Node node : row.lookupAll(".table-cell")) {
            if (node instanceof Region cell && shown(cell, row)) {
                Bounds inside = ChatTestHost.sceneBounds(cell);
                for (Text text : texts(cell)) {
                    Bounds bounds = ChatTestHost.sceneBounds(text);
                    assertTrue(bounds.getMinY() >= inside.getMinY() - 0.5 && bounds.getMaxY() <= inside.getMaxY() + 0.5,
                            () -> cell.getStyleClass() + " cuts '" + text.getText() + "': " + bounds + " outside "
                                    + inside);
                }
            }
        }
        Region cell = (Region) shownNode(row, ".table-cell.chat-files-name");
        Region name = (Region) shownNode(cell, ".search-highlight");
        assertTrue(cell.getWidth() < name.prefWidth(-1), "the name fits: no case of a cut name");
        assertTrue(shownNode(cell, ".chat-files-name-ellipsis") != null, "no ellipsis after the cut name");
        assertEquals(List.of("Jörg"), marks(row));
    }

    @Test
    @DisplayName("in a narrow table a sorted column's header keeps its whole text: no column gets narrower than its"
            + " header with the sort arrow")
    void narrowTableKeepsTheHeaders() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.getFiles().add(fileAt("Plan.pdf", 2_000, host.anna, today(9, 0)));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSavingFiles(), 300, 600);
        showFiles(view);
        sortBy(view, "Size");
        relayOut(view);

        for (Node node : table(view).lookupAll(".column-header .label")) {
            if (node instanceof Labeled label && shown(label, view) && label.getText() != null
                    && !label.getText().isEmpty()) {
                assertTrue(label.getWidth() >= label.prefWidth(-1) - 0.5,
                        () -> label.getText() + " cut: " + label.getWidth() + " < " + label.prefWidth(-1));
            }
        }
    }

    // --- The storage line --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the line of the reader's storage use shows while the model knows both the use and the limit, and"
            + " follows both and its text")
    void storageLine() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        showFiles(view);
        assertEquals(-1, host.model.getStorageUsed(), "unknown by default");
        assertEquals(-1, host.model.getStorageLimit(), "unknown by default");
        assertEquals(null, storage(view));

        host.model.setStorageUsed(9_800_000_000L);
        relayOut(view);
        assertEquals(null, storage(view), "without the limit");
        host.model.setStorageLimit(50_000_000_000L);
        relayOut(view);
        assertEquals("9.8 GB of 50 GB used", decimalPoint(storage(view)));

        host.model.setStorageUsed(12_000_000L);
        host.model.getTexts().setStorageText("{0} von {1} belegt");
        relayOut(view);
        assertEquals("12 MB von 50 GB belegt", storage(view));

        host.model.setStorageUsed(-1);
        relayOut(view);
        assertEquals(null, storage(view), "without the use");
        host.model.setStorageUsed(0);
        tab(view, "Chat").fire();
        relayOut(view);
        assertEquals(null, storage(view), "the line belongs to the tab Files");
    }

    @Test
    @DisplayName("the table's sizes and times, the storage line and the search take the units, the patterns and the"
            + " search's texts of the model's texts, and follow their changes")
    void unitsAndSearchTexts() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        room.getFiles().add(fileAt("Plan.pdf", 18_000_000, host.anna, today(9, 5)));
        host.model.setOpenRoom(room);
        host.model.setStorageUsed(12_000_000L);
        host.model.setStorageLimit(50_000_000_000L);
        ChatView view = laidOut(host.view());
        showFiles(view);
        ChatTexts texts = host.model.getTexts();
        SearchInput search = search(view);
        assertEquals("18 MB", text(row(view, "Plan.pdf"), ".chat-files-size"));
        assertEquals("Clear", search.getClearText());
        assertEquals("{0} of {1}", search.getMatchCountFormat());

        texts.setMegabytesText("{0} Mo");
        texts.setGigabytesText("{0} Go");
        texts.setTimeFormatText("H.mm");
        texts.setClearSearchText("Effacer");
        texts.setSearchCountText("{0} sur {1}");
        relayOut(view);

        assertEquals("18 Mo", text(row(view, "Plan.pdf"), ".chat-files-size"));
        assertEquals("9.05", text(row(view, "Plan.pdf"), ".chat-files-date"));
        assertEquals("12 Mo of 50 Go used", storage(view));
        assertEquals("Effacer", search.getClearText());
        assertEquals("{0} sur {1}", search.getMatchCountFormat());
    }

    // --- The host's side ---------------------------------------------------------------------------------------------

    /**
     * An open room with four files of different names, senders, times, sizes and states: agenda.txt (Anna, 08:00,
     * 500 B, not saved), Zeugnis.pdf (Ben, 09:00, 3 MB, saved), Über uns.md (Lena, 10:00, 40 KB, its save failed) and
     * Plan.pdf (Anna, 11:00, 18 MB, its save moving).
     */
    private static ChatRoom sortingRoom(ChatTestHost host) {
        ChatRoom room = host.group("Family", host.anna, host.ben);
        ChatFile agenda = fileAt("agenda.txt", 500, host.anna, today(8, 0));
        ChatFile report = fileAt("Zeugnis.pdf", 3_000_000, host.ben, today(9, 0));
        report.setSavedTo(Path.of("/home/lena/Zeugnis.pdf"));
        ChatFile about = fileAt("Über uns.md", 40_000, host.me, today(10, 0));
        about.setTransfer(new ChatTransfer.Failed("The disk is full."));
        ChatFile plan = fileAt("Plan.pdf", 18_000_000, host.anna, today(11, 0));
        plan.setTransfer(new ChatTransfer.Moving(1_000_000, 18_000_000, 1_000_000, null));
        room.getFiles().addAll(agenda, report, about, plan);
        host.model.setOpenRoom(room);
        return room;
    }

    /** A file the sender shared at the given time. */
    private static ChatFile fileAt(String name, long size, ChatPerson sender, Instant sharedAt) {
        return new ChatFile(name, size, "application/octet-stream", sender, sharedAt);
    }

    /** Presses a key where the platform sends it, on the node with the focus; Ctrl is the platform's shortcut key. */
    private static void press(ChatView view, KeyCode code, Shortcut.Modifier... modifiers) {
        Node focusOwner = view.getScene().getFocusOwner();
        assertTrue(focusOwner != null, "nothing has the focus");
        Set<Shortcut.Modifier> down = Set.of(modifiers);
        boolean ctrl = down.contains(CTRL);
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        focusOwner.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, down.contains(SHIFT), ctrl && !mac,
                down.contains(Shortcut.Modifier.ALT), ctrl && mac));
        relayOut(view);
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** Shows the tab Files and lays the view out. */
    static void showFiles(ChatView view) {
        tab(view, "Files").fire();
        relayOut(view);
    }

    /**
     * Clicks the heading of the column with the title, as the reader does to sort by it: a press and a release of the
     * primary button without a move between.
     */
    static void sortBy(ChatView view, String title) {
        for (Node node : table(view).lookupAll(".column-header")) {
            if (shownNode((Parent) node, ".label") instanceof Labeled label && title.equals(label.getText())) {
                Bounds bounds = ChatTestHost.sceneBounds(node);
                double x = bounds.getCenterX();
                double y = bounds.getCenterY();
                Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_PRESSED, x, y, x, y, MouseButton.PRIMARY, 1,
                        false, false, false, false, true, false, false, false, false, true, null));
                Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_RELEASED, x, y, x, y, MouseButton.PRIMARY, 1,
                        false, false, false, false, false, false, false, false, false, true, null));
                relayOut(view);
                return;
            }
        }
        fail("no column " + title);
    }

    /** The texts of the tabs in the header, from left to right. */
    static List<String> tabTexts(ChatView view) {
        List<ToggleButton> tabs = new ArrayList<>();
        for (Node node : header(view).lookupAll(".chat-tab")) {
            if (node instanceof ToggleButton button && shown(button, view)) {
                tabs.add(button);
            }
        }
        tabs.sort(Comparator.comparingDouble(button -> ChatTestHost.sceneBounds(button).getMinX()));
        return tabs.stream().map(ToggleButton::getText).toList();
    }

    /** The shown tab with the text. */
    static ToggleButton tab(ChatView view, String text) {
        for (Node node : header(view).lookupAll(".chat-tab")) {
            if (node instanceof ToggleButton button && text.equals(button.getText()) && shown(button, view)) {
                return button;
            }
        }
        return fail("no tab " + text);
    }

    /** The header of the view. */
    static Parent header(ChatView view) {
        return (Parent) view.lookup(".chat-header");
    }

    /** Whether the view shows the list of the messages. */
    static boolean conversationShown(ChatView view) {
        return shown(view.lookup(".chat-messages"), view);
    }

    /** Whether the view shows the page of the tab Files. */
    static boolean filesShown(ChatView view) {
        Node page = view.lookup(".chat-files");
        return page != null && shown(page, view);
    }

    /** The table of the tab Files. */
    static TableView<?> table(ChatView view) {
        return view.lookup(".chat-files-table") instanceof TableView<?> table ? table : fail("no table of files");
    }

    /** The table's rows that show a file, from top to bottom. */
    static List<TableRow<?>> rows(ChatView view) {
        relayOut(view);
        List<TableRow<?>> rows = new ArrayList<>();
        for (Node node : table(view).lookupAll(".table-row-cell")) {
            if (node instanceof TableRow<?> row && row.getItem() != null && shown(row, view)) {
                rows.add(row);
            }
        }
        rows.sort(Comparator.comparingInt(TableRow::getIndex));
        return rows;
    }

    /** The names of the files the table shows, from top to bottom. */
    static List<String> names(ChatView view) {
        return rows(view).stream().map(row -> text(row, ".chat-files-name")).toList();
    }

    /** The row of the file with the name. */
    static TableRow<?> row(ChatView view, String name) {
        for (TableRow<?> row : rows(view)) {
            if (name.equals(text(row, ".chat-files-name"))) {
                return row;
            }
        }
        return fail("no row shows " + name + ", the rows: " + names(view));
    }

    /** The tooltip's text of a row's sender. */
    private static String senderTooltip(TableRow<?> row) {
        return ((Control) shownNode(row, ".table-cell.chat-files-sender")).getTooltip().getText();
    }

    /** The text of a row's cell of a column: its text, or the text of the highlight node it shows. */
    static String text(TableRow<?> row, String column) {
        Node cell = shownNode(row, ".table-cell" + column);
        if (cell instanceof Labeled labeled && labeled.getText() != null) {
            return labeled.getText();
        }
        if (cell instanceof Parent parent && shownNode(parent, ".search-highlight") instanceof TextFlow flow) {
            StringBuilder text = new StringBuilder();
            for (Node run : flow.getChildren()) {
                text.append(((Text) run).getText());
            }
            return text.toString();
        }
        return fail("no text in the cell " + column);
    }

    /** The search field of the tab Files. */
    static SearchInput search(ChatView view) {
        return view.lookup(".chat-files-search") instanceof SearchInput search ? search : fail("no search of files");
    }

    /** The marked runs of the name in a row. */
    static List<String> marks(TableRow<?> row) {
        List<String> marks = new ArrayList<>();
        for (Node node : row.lookupAll(".search-match")) {
            if (node instanceof Text run && shown(run, row)) {
                marks.add(run.getText());
            }
        }
        return marks;
    }

    /** The line of the reader's storage use the view shows, null while none. */
    static String storage(ChatView view) {
        return shownNode(view, ".chat-storage") instanceof Labeled line ? line.getText() : null;
    }

    /** The button Share a file of the tab Files. */
    static Button share(ChatView view) {
        return shownNode(view, ".chat-files-share") instanceof Button button ? button : fail("no Share a file");
    }

    /** What the table says while it shows no file. */
    static String placeholder(ChatView view) {
        Node placeholder = shownNode(table(view), ".chat-files-placeholder");
        return placeholder instanceof Labeled label ? label.getText() : fail("no placeholder shown");
    }

    /**
     * Checks that a file shows the icon button of the selector, in a row or on its card.
     */
    static void assertIcon(Region state, String selector, BootstrapIcons icon, String text) {
        Button button = button(state, selector);
        assertTrue(button != null, () -> "no " + selector + " shown");
        assertIcon(button, icon, text);
    }

    /**
     * Checks that a button is the theme's icon button with the icon, without a text of its own, its text as tooltip and
     * accessible text.
     */
    private static void assertIcon(Button button, BootstrapIcons icon, String text) {
        assertTrue(button.getStyleClass().contains("icon-button"), () -> text + " is no icon button");
        assertTrue(button.getText() == null || button.getText().isEmpty(), () -> text + " shows a text");
        assertTrue(button.getGraphic() instanceof FontIcon graphic && graphic.getIconCode() == icon,
                () -> text + " shows " + button.getGraphic());
        assertEquals(text, button.getTooltip().getText());
        assertEquals(text, button.getAccessibleText());
    }

    /** The texts a cell shows, its own and those of its graphic. */
    private static List<Text> texts(Parent parent) {
        List<Text> texts = new ArrayList<>();
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (!child.isVisible()) {
                continue;
            }
            if (child instanceof Text text && text.getText() != null && !text.getText().isEmpty()) {
                texts.add(text);
            } else if (child instanceof Parent inner) {
                texts.addAll(texts(inner));
            }
        }
        return texts;
    }

    /** Checks that a label shows its whole text, not cut to an ellipsis. */
    private static void assertWhole(Labeled label) {
        Node shown = label.lookup(".text");
        assertTrue(shown instanceof Text text && label.getText().equals(text.getText()),
                () -> "cut: " + (shown instanceof Text text ? text.getText() : null) + " at a width of "
                        + label.getWidth());
    }

    /** The column of the table with the title. */
    private static TableColumn<?, ?> column(TableView<?> table, String title) {
        return table.getColumns().stream()
                .filter(column -> title.equals(column.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no column " + title));
    }

    /** The width of a column's header text in its header's font. */
    private static double headerTextWidth(TableView<?> table, TableColumn<?, ?> column) {
        for (Node node : table.lookupAll(".column-header .label")) {
            if (node instanceof Labeled label && column.getText().equals(label.getText())) {
                Text probe = new Text(column.getText());
                probe.setFont(label.getFont());
                return probe.getLayoutBounds().getWidth();
            }
        }
        return fail("no header " + column.getText());
    }

    /** The width the table's columns have to fill: the table's inside, less a vertical scroll bar that shows. */
    private static double contentWidth(TableView<?> table) {
        double width = table.getWidth() - table.snappedLeftInset() - table.snappedRightInset();
        for (Node node : table.lookupAll(".scroll-bar")) {
            if (node instanceof ScrollBar bar && bar.getOrientation() == Orientation.VERTICAL && bar.isVisible()) {
                width -= bar.getWidth();
            }
        }
        return width;
    }

    /** Whether the table shows a horizontal scroll bar. */
    private static boolean horizontalBarShown(TableView<?> table) {
        for (Node node : table.lookupAll(".scroll-bar")) {
            if (node instanceof ScrollBar bar && bar.getOrientation() == Orientation.HORIZONTAL && bar.isVisible()) {
                return true;
            }
        }
        return false;
    }

    /** The file card in a row's cell of the state. */
    static Region stateOf(TableRow<?> row) {
        Node cell = shownNode(row, ".table-cell.chat-files-state");
        if (cell instanceof Parent parent && shownNode(parent, ".chat-file") instanceof Region card) {
            return card;
        }
        return fail("no state in the row");
    }
}
