package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * How the reader sends files to the open room: by the paperclip, which chooses several files in the platform's dialog,
 * and by dragging files onto the view, which shows a frame over the conversation that says what the drop does and
 * names the folders a drop leaves out. Both hand the room and the files to the view's {@code onSendFiles} in one call,
 * and leave the input's text as it is. Both are off while no room is open, without the handler, and while the
 * connection is not there.
 *
 * <p>The drag event handlers on the view only unpack the dragged files and call {@link #dragOver(List)},
 * {@link #dragExited()} and {@link #drop(List)}, which hold the drop's behaviour; the paperclip calls
 * {@link #choose()}, which asks the chooser of {@link #setChooser(BiFunction)}. They are package-private: the tests'
 * seam, since a test can neither make a drag gesture nor answer a file dialog.
 */
final class FileSending {

    /** How many names of dragged files the frame shows at most. */
    private static final int NAMES_SHOWN = 5;

    private final ChatView view;
    private final ChatTexts texts;
    private final StackPane frame = new StackPane();
    private final Label title = new Label();
    private final Label names = new Label();
    private final Label folders = new Label();
    /**
     * Asks the reader for the files to send, given the dialog's title and the showing window it is modal to, null for
     * none; null or empty when they chose none.
     */
    private BiFunction<String, Window, List<Path>> chooser = FileSending::showChooser;

    FileSending(ChatView view) {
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
        view.addEventHandler(DragEvent.DRAG_OVER, this::onDragOver);
        view.addEventHandler(DragEvent.DRAG_EXITED, event -> dragExited());
        view.addEventHandler(DragEvent.DRAG_DROPPED, this::onDragDropped);
    }

    /** The frame over the conversation while files are dragged onto it. */
    Region frame() {
        return frame;
    }

    /**
     * Whether the reader may send files: a room is open without a notice, the view has the handler, and the connection
     * is there.
     */
    private boolean canSend() {
        return view.getModel().getOpenRoom() != null && view.getOnSendFiles() != null && view.getModel().isConnected()
                && !view.noticedProperty().get();
    }

    // --- The paperclip -----------------------------------------------------------------------------------------------

    /** The paperclip: asks the reader for files and sends those they chose. */
    void choose() {
        if (!canSend()) {
            return;
        }
        ChatRoom room = view.getModel().getOpenRoom();
        List<Path> chosen = chooser.apply(ChatFormat.fill(texts.getSendFilesTitleText(), room.getTitle()),
                ChatFx.showingWindow(view));
        if (chosen != null && !chosen.isEmpty()) {
            send(chosen);
        }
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
     * leaves out, or says that only files can be sent.
     *
     * @return true when a drop sends files
     */
    boolean dragOver(List<Path> entries) {
        if (!canSend() || entries.isEmpty()) {
            dragExited();
            return false;
        }
        List<Path> files = files(entries);
        List<String> folderNames = entries.stream().filter(Files::isDirectory).map(FileSending::name).toList();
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
        folders.setVisible(!folderNames.isEmpty());
        folders.setText(ChatFormat.fill(texts.getFoldersNotSentText(), String.join(", ", folderNames)));
        frame.setVisible(true);
        return !files.isEmpty();
    }

    /** The drag left the view: the frame goes. */
    void dragExited() {
        frame.setVisible(false);
    }

    /**
     * Files dropped on the view: sends the files, the folders left out, and lets the frame go.
     *
     * @return true when files were sent
     */
    boolean drop(List<Path> entries) {
        dragExited();
        List<Path> files = files(entries);
        if (!canSend() || files.isEmpty()) {
            return false;
        }
        send(files);
        return true;
    }

    /**
     * Hands the open room and the files to the view's handler, and has the list show its newest row again, so that the
     * reader sees the cards of the files they send at its bottom.
     */
    private void send(List<Path> files) {
        BiConsumer<ChatRoom, List<Path>> handler = view.getOnSendFiles();
        handler.accept(view.getModel().getOpenRoom(), List.copyOf(files));
        view.followNewestAgain();
    }

    /** The entries that are no folders, in their order. */
    private static List<Path> files(List<Path> entries) {
        return entries.stream().filter(entry -> !Files.isDirectory(entry)).toList();
    }

    /** The names of the first files, one per line, and how many more there are. */
    private String names(List<Path> files) {
        String shown = files.stream().limit(NAMES_SHOWN).map(FileSending::name).collect(Collectors.joining("\n"));
        return files.size() <= NAMES_SHOWN ? shown
                : shown + "\n" + ChatFormat.fill(texts.getMoreFilesText(), files.size() - NAMES_SHOWN);
    }

    /** The last part of a path, the whole path for one without. */
    private static String name(Path path) {
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }

    /** Accepts a drag that brings files to send, as a copy: the files stay where they are. */
    private void onDragOver(DragEvent event) {
        if (dragOver(draggedEntries(event.getDragboard()))) {
            event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        }
    }

    /** A drop that sent files is completed and consumed; a refused one passes on. */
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
        if (dragboard == null || !dragboard.hasFiles()) {
            return List.of();
        }
        List<Path> entries = new ArrayList<>();
        try {
            for (File file : dragboard.getFiles()) {
                entries.add(file.toPath());
            }
        } catch (InvalidPathException invalid) {
            return List.of();
        }
        return entries;
    }
}
