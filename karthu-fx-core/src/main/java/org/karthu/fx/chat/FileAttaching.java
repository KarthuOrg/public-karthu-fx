package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.karthu.fx.theme.scale.Menus;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * How the reader attaches files to the open room's draft: by the paperclip, which chooses several files in the
 * platform's dialog, and by dragging files onto the view, which shows a frame over the conversation that says what the
 * drop does and names the folders a drop leaves out. Both attach the files to the input ({@link ChatInput#attach}),
 * where they wait in the strip above the text until the reader sends, call no handler of the host's and leave the
 * input's text as it is; the view shows the tab <i>Chat</i> with the focus in the input, where the reader sees them.
 * While the view has further {@linkplain ChatView#getFileSources() sources of files}, the paperclip opens a menu
 * instead: <i>From this computer...</i>, which chooses as the paperclip does without, then the host's sources, each of
 * which gets the open room and sends what it likes. All of it is off while no room is open, without the view's
 * {@code onSendFiles}, while the connection is not there and while the room has a notice. While the input is on
 * <i>Secret</i>, beside which nothing attached goes, a drag shows the frame saying that files cannot be sent as a
 * secret and is refused, and the paperclip, the entries of its menu and <i>Share a file</i> open no dialog and call no
 * source: the view shows the tab <i>Chat</i>, where the line under the input says so. The third way of attaching,
 * pasting files or an image into the input, is the input's own ({@link ChatInput}); a drop and a paste attach alike,
 * and dropped or chosen files are never deleted, unlike a pasted image's file the reader takes back.
 *
 * <p>The drag event handlers on the view only unpack the dragged files and call {@link #dragOver(List)},
 * {@link #dragExited()} and {@link #drop(List)}, which hold the drop's behaviour; the paperclip calls
 * {@link #paperclip(Node)}, which opens the menu or calls {@link #choose()}, which asks the chooser of
 * {@link #setChooser(BiFunction)}. They are package-private, and so is the {@link #menu()}: the tests' seam, since a
 * test can neither make a drag gesture nor answer a file dialog, and sees no menu of a window that does not show.
 */
final class FileAttaching {

    /** How many names of dragged files the frame shows at most. */
    private static final int NAMES_SHOWN = 5;

    private final ChatView view;
    private final ChatTexts texts;
    private final StackPane frame = new StackPane();
    private final Label title = new Label();
    private final Label names = new Label();
    private final Label folders = new Label();
    /**
     * Asks the reader for the files to attach, given the dialog's title and the showing window it is modal to, null for
     * none; null or empty when they chose none.
     */
    private BiFunction<String, Window, List<Path>> chooser = FileAttaching::showChooser;
    /** The paperclip's menu while the view has further sources of files, filled each time it opens. */
    private final ContextMenu menu = new ContextMenu();
    /**
     * Whether the paperclip's menu is off: without an open room, without the handler, and while the reader may not
     * send; its entries are disabled meanwhile, and a menu that shows closes.
     */
    private final BooleanBinding menuOff;

    FileAttaching(ChatView view) {
        this.view = view;
        this.texts = view.texts();
        FontIcon icon = FontIcon.of(BootstrapIcons.UPLOAD);
        icon.getStyleClass().add("chat-drop-icon");
        title.getStyleClass().add("chat-drop-title");
        title.setWrapText(true);
        names.getStyleClass().add("chat-drop-names");
        names.managedProperty().bind(names.visibleProperty());
        folders.getStyleClass().add("chat-drop-folders");
        folders.setWrapText(true);
        folders.managedProperty().bind(folders.visibleProperty());
        VBox content = new VBox(icon, title, names, folders);
        content.getStyleClass().add("chat-drop-content");
        content.setAlignment(Pos.CENTER);
        content.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        frame.getStyleClass().add("chat-drop-frame");
        frame.getChildren().add(content);
        frame.setMouseTransparent(true);
        frame.setVisible(false);
        frame.setMinSize(0, 0);
        Rectangle edges = new Rectangle();
        edges.widthProperty().bind(frame.widthProperty());
        edges.heightProperty().bind(frame.heightProperty());
        frame.setClip(edges);
        view.addEventHandler(DragEvent.DRAG_OVER, this::onDragOver);
        view.addEventHandler(DragEvent.DRAG_EXITED, event -> dragExited());
        view.addEventHandler(DragEvent.DRAG_DROPPED, this::onDragDropped);
        menu.getStyleClass().add("chat-attach-menu");
        menuOff = Bindings.createBooleanBinding(() -> !canAttach(), view.getModel().openRoomProperty(),
                view.onSendFilesProperty(), view.maySend());
        menuOff.addListener((observable, before, off) -> {
            if (off && menu.isShowing()) {
                menu.hide();
            }
        });
    }

    /**
     * The frame over the conversation while files are dragged onto it. It shows over the room for a moment and needs no
     * room of its own: it takes the place the room has and cuts what does not fit there at its edges, as in a low
     * window, so that a drag never makes the view need more room.
     */
    Region frame() {
        return frame;
    }

    /**
     * Whether the reader may attach files: a room is open, the view has the handler of the files the reader sends, and
     * the reader {@linkplain ChatView#maySend() may send} into the room.
     */
    private boolean canAttach() {
        return view.getModel().getOpenRoom() != null && view.getOnSendFiles() != null && view.maySend().get();
    }

    // --- The paperclip -----------------------------------------------------------------------------------------------

    /**
     * The paperclip: without further sources of files it asks the reader for files of the computer at once; with
     * them it opens its menu above the anchor, when the view is in a shown window, and elsewhere fills it without
     * showing. Nothing while the reader may not send files.
     *
     * @param anchor the paperclip, above which the menu opens
     */
    void paperclip(Node anchor) {
        if (!canAttach()) {
            return;
        }
        if (view.getFileSources().isEmpty()) {
            choose();
            return;
        }
        fillMenu();
        if (ChatFx.showingWindow(view) != null) {
            Menus.showBeside(menu, anchor, Side.TOP);
        }
    }

    /** The paperclip's menu, as it was filled the last time it opened: the tests' seam. */
    ContextMenu menu() {
        return menu;
    }

    /**
     * Fills the paperclip's menu: <i>From this computer...</i> in the text of the view's texts, then an entry per
     * source of the view with the source's text, every entry disabled while the menu is off.
     */
    private void fillMenu() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem computer = new MenuItem();
        computer.getStyleClass().add("chat-attach-computer");
        computer.textProperty().bind(texts.fromThisComputerTextProperty());
        computer.setOnAction(event -> choose());
        items.add(computer);
        for (ChatFileSource source : view.getFileSources()) {
            MenuItem item = new MenuItem(source.text());
            item.getStyleClass().add("chat-attach-source");
            item.setOnAction(event -> chooseFrom(source));
            items.add(item);
        }
        for (MenuItem item : items) {
            item.disableProperty().bind(menuOff);
        }
        menu.getItems().setAll(items);
    }

    /**
     * A source's entry of the menu: hands the open room to the source's handler, which opens the host's own dialog and
     * sends what the reader chose; nothing while the reader may not send files.
     */
    private void chooseFrom(ChatFileSource source) {
        if (canAttach() && !refusedInSecret()) {
            source.action().accept(view.getModel().getOpenRoom());
        }
    }

    /**
     * The paperclip, its menu's first entry and <i>Share a file</i> of the tab <i>Files</i>: asks the reader for files
     * and attaches those they chose; in <i>Secret</i> it asks for none.
     */
    void choose() {
        if (!canAttach() || refusedInSecret()) {
            return;
        }
        ChatRoom room = view.getModel().getOpenRoom();
        List<Path> chosen = chooser.apply(ChatFormat.fill(texts.getAttachFilesTitleText(), room.getTitle()),
                ChatFx.showingWindow(view));
        if (chosen != null && !chosen.isEmpty()) {
            attach(chosen);
        }
    }

    /**
     * Refuses to choose files while the input is on <i>Secret</i>, since nothing attached goes beside a secret, so that
     * the reader does not pick files that could not go: shows the tab <i>Chat</i>, where the line under the input says
     * that files cannot be sent as a secret.
     *
     * @return true when the input is on <i>Secret</i>
     */
    private boolean refusedInSecret() {
        ChatInput input = view.input();
        if (!input.inSecret()) {
            return false;
        }
        input.note(ChatTexts::filesNotInSecretTextProperty, null);
        view.showChatTab();
        return true;
    }

    /** Replaces the dialog that asks for the files: the tests' seam, since a test cannot answer a file dialog. */
    void setChooser(BiFunction<String, Window, List<Path>> chooser) {
        this.chooser = chooser;
    }

    /**
     * The platform's dialog for several files, modal to the window; none without a window, as the chat's dialogs open
     * only over a showing one.
     */
    private static List<Path> showChooser(String dialogTitle, Window window) {
        if (window == null) {
            return null;
        }
        FileChooser dialog = new FileChooser();
        dialog.setTitle(dialogTitle);
        List<File> files = dialog.showOpenMultipleDialog(window);
        return files == null ? null : files.stream().map(File::toPath).toList();
    }

    // --- Dropping ----------------------------------------------------------------------------------------------------

    /**
     * Files dragged over the view: shows the frame, which says what a drop does, names the files and the folders a drop
     * leaves out, or says that only files can be sent; while the input is on <i>Secret</i>, that files cannot be sent
     * as a secret, without names, and the drop is refused.
     *
     * @return true when a drop attaches files
     */
    boolean dragOver(List<Path> entries) {
        if (!canAttach() || entries.isEmpty()) {
            dragExited();
            return false;
        }
        if (view.input().inSecret()) {
            title.setText(texts.getFilesNotInSecretText());
            names.setVisible(false);
            folders.setVisible(false);
            frame.setVisible(true);
            return false;
        }
        Entries dragged = Entries.of(entries);
        List<Path> files = dragged.files();
        String room = view.getModel().getOpenRoom().getTitle();
        if (files.isEmpty()) {
            title.setText(texts.getOnlyFilesText());
        } else if (files.size() == 1) {
            title.setText(ChatFormat.fill(texts.getDropFileText(), room));
        } else {
            title.setText(ChatFormat.fill(texts.getDropFilesText(), room, files.size()));
        }
        names.setVisible(!files.isEmpty());
        names.setText(names(files));
        folders.setVisible(!dragged.folders().isEmpty());
        folders.setText(ChatFormat.fill(texts.getFoldersNotAttachedText(), String.join(", ", dragged.folders())));
        frame.setVisible(true);
        return !files.isEmpty();
    }

    /** The drag left the view: the frame goes. */
    void dragExited() {
        frame.setVisible(false);
    }

    /**
     * Files dropped on the view: attaches the files, the folders left out, and lets the frame go; none while the input
     * is on <i>Secret</i>.
     *
     * @return true when files were attached
     */
    boolean drop(List<Path> entries) {
        dragExited();
        List<Path> files = Entries.of(entries).files();
        if (!canAttach() || view.input().inSecret() || files.isEmpty()) {
            return false;
        }
        attach(files);
        return true;
    }

    /**
     * Attaches the files to the open room's draft, where they wait in the input's strip until the reader sends, and
     * shows the tab <i>Chat</i> with the focus in the input, so that the reader sees them, also after a drop or
     * <i>Share a file</i> on the tab <i>Files</i>.
     */
    private void attach(List<Path> files) {
        view.input().attach(files);
        view.showChatTab();
    }

    /** The names of the first files, one per line, and how many more there are. */
    private String names(List<Path> files) {
        String shown = files.stream().limit(NAMES_SHOWN).map(FileAttaching::name).collect(Collectors.joining("\n"));
        return files.size() <= NAMES_SHOWN ? shown
                : shown + "\n" + ChatFormat.fill(texts.getMoreFilesText(), files.size() - NAMES_SHOWN);
    }

    /** The last part of a path, the name a tile, the frame or a note shows for it; the whole path for one without. */
    static String name(Path path) {
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }

    /** Accepts a drag that brings files to attach, as a copy: the files stay where they are. */
    private void onDragOver(DragEvent event) {
        if (dragOver(draggedEntries(event.getDragboard()))) {
            event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        }
    }

    /** A drop that attached files is completed and consumed; a refused one passes on. */
    private void onDragDropped(DragEvent event) {
        if (drop(draggedEntries(event.getDragboard()))) {
            event.setDropCompleted(true);
            event.consume();
        }
    }

    /**
     * The dragged files as paths, empty when the gesture brings no files or a file that is no path on this platform.
     */
    private static List<Path> draggedEntries(Dragboard dragboard) {
        return ChatClipboard.files(dragboard);
    }

    /**
     * Entries dropped or pasted, split as every way of attaching splits them: the files, which are attached, and the
     * names of the folders, which are left out and named, each in the entries' order.
     *
     * @param files   the entries that are no folders
     * @param folders the names of the entries that are folders
     */
    record Entries(List<Path> files, List<String> folders) {

        /** Splits entries into the files and the names of the folders. */
        static Entries of(List<Path> entries) {
            List<Path> files = new ArrayList<>();
            List<String> folders = new ArrayList<>();
            for (Path entry : entries) {
                if (Files.isDirectory(entry)) {
                    folders.add(name(entry));
                } else {
                    files.add(entry);
                }
            }
            return new Entries(List.copyOf(files), List.copyOf(folders));
        }
    }
}
