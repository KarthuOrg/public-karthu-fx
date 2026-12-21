package org.karthu.fx.chat;

import org.karthu.fx.form.PathChooser;
import org.karthu.fx.form.PathMode;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * How the reader saves a file of the open room: <i>Save</i> on a file's card calls {@link #save(ChatFile)}, which
 * finds the path by the room's {@linkplain ChatRoom#saveModeProperty() save mode} and hands the host's file and the
 * path to the view's {@code onSave}.
 *
 * <p>In {@link ChatSaveMode#ASK} mode, and in {@code FOLDER} mode while the room has no folder, the view asks with the
 * save dialog, which starts in the room's folder while it is a folder on the computer, else in the reader's
 * <i>Downloads</i> folder, else in their home, and suggests the file's name. In {@code ASK} mode the folder of the
 * chosen path becomes the room's folder; a {@code FOLDER} room keeps its own.
 *
 * <p>In {@link ChatSaveMode#FOLDER} mode the path is the file's name in the room's folder, made free with " (2)" and
 * onward: a name is taken while the folder holds a file or folder of it, and while a save the view handed to the host
 * under it waits or moves, so that two files of one name saved at once do not meet. A file's name comes from the
 * person who shared it: the view saves it under a name that stays in the folder, every character no file name may
 * hold, the separators of folders among them, made an underscore.
 *
 * <p><i>Save all...</i> on a group of files calls {@link #saveAll(List)}, which saves several files into one folder: in
 * {@code FOLDER} mode into the room's folder without a question, else into a folder the reader chooses once in the
 * folder dialog, which starts where the save dialog starts and becomes the room's folder by the same rule as the folder
 * of a chosen path. Each file goes under its name made free there as in {@code FOLDER} mode, the names the same
 * <i>Save all...</i> gave before it taken too, and is handed to {@code onSave} on its own.
 *
 * <p>The save dialog and the folder dialog are asked through a {@link PathChooser}, the platform's dialogs by default,
 * which open only over the view's window while it shows, as the chat's dialogs do: the request names it as owner then,
 * else none. {@link #setChooser(PathChooser)} replaces the dialogs. It is package-private: the tests' seam, since a
 * test cannot answer a file dialog.
 */
final class FileSaving {

    /** The characters no file name may hold on one of the platforms, and the separators of folders. */
    private static final String NOT_IN_A_NAME = "/\\:*?\"<>|";

    private final ChatView view;
    /** The paths handed to the host, with the file saved to each, until the save under way there has ended. */
    private final Map<Path, ChatFile> underWay = new HashMap<>();
    /** Asks the reader where to save a file. */
    private PathChooser chooser = FileSaving::platformDialog;

    FileSaving(ChatView view) {
        this.view = view;
    }

    /**
     * Saves a file of the open room: in {@link ChatSaveMode#FOLDER} mode into the room's folder, else where the reader
     * chooses; nothing without an open room or without the view's handler.
     */
    void save(ChatFile file) {
        ChatRoom room = view.getModel().getOpenRoom();
        BiConsumer<ChatFile, Path> handler = view.getOnSave();
        if (room == null || handler == null || file == null) {
            return;
        }
        Path folder = room.getSaveFolder();
        Path target;
        if (room.getSaveMode() == ChatSaveMode.FOLDER && folder != null) {
            target = freePath(folder, safeName(file.getName()), Set.of());
        } else {
            target = ask(room, file);
            if (target == null) {
                return;
            }
            if (room.getSaveMode() == ChatSaveMode.ASK && target.getParent() != null) {
                room.setSaveFolder(target.getParent());
            }
        }
        underWay.put(target, file);
        handler.accept(file, target);
    }

    /**
     * Saves files of the open room into one folder, as <i>Save all...</i> does: in {@link ChatSaveMode#FOLDER} mode
     * into the room's folder, else into a folder the reader chooses once; each under its name made free in the folder,
     * the names this call gave the files before it taken too. Nothing without an open room, without the view's handler
     * or without files, and nothing when the reader chose no folder.
     */
    void saveAll(List<ChatFile> files) {
        ChatRoom room = view.getModel().getOpenRoom();
        BiConsumer<ChatFile, Path> handler = view.getOnSave();
        if (room == null || handler == null || files.isEmpty()) {
            return;
        }
        Path folder = room.getSaveFolder();
        if (room.getSaveMode() != ChatSaveMode.FOLDER || folder == null) {
            folder = askFolder(room, files.size());
            if (folder == null) {
                return;
            }
            if (room.getSaveMode() == ChatSaveMode.ASK) {
                room.setSaveFolder(folder);
            }
        }
        Set<Path> given = new HashSet<>();
        for (ChatFile file : files) {
            Path target = freePath(folder, safeName(file.getName()), given);
            given.add(target);
            underWay.put(target, file);
            handler.accept(file, target);
        }
    }

    /**
     * Asks the reader for the folder to save a number of files into, in the folder dialog over the view's window while
     * it shows, starting where the save dialog starts; null when they chose none.
     */
    private Path askFolder(ChatRoom room, int count) {
        String title = ChatFormat.fill(view.texts().getFileGroupSaveAllTitleText(), count);
        Optional<Path> chosen = chooser.choose(new PathChooser.Request(PathMode.DIRECTORY, title,
                startFolder(room.getSaveFolder()), null, List.of(), ChatFx.showingWindow(view)));
        return chosen == null ? null : chosen.orElse(null);
    }

    /**
     * Asks the reader where to save the file, in the save dialog over the view's window while it shows; null when they
     * chose none.
     */
    private Path ask(ChatRoom room, ChatFile file) {
        String title = ChatFormat.fill(view.texts().getSaveFileTitleText(), file.getName());
        Optional<Path> chosen = chooser.choose(new PathChooser.Request(PathMode.SAVE, title,
                startFolder(room.getSaveFolder()), safeName(file.getName()), List.of(), ChatFx.showingWindow(view)));
        return chosen == null ? null : chosen.orElse(null);
    }

    /** The platform's dialog, modal to the request's owner; none without an owner, a window that shows. */
    private static Optional<Path> platformDialog(PathChooser.Request request) {
        return request.owner() == null ? Optional.empty() : PathChooser.standard().choose(request);
    }

    /** Where the save dialog starts: the room's folder while it is one, else the reader's Downloads, else their home. */
    private static Path startFolder(Path folder) {
        if (folder != null && Files.isDirectory(folder)) {
            return folder;
        }
        Path home = Path.of(System.getProperty("user.home"));
        Path downloads = home.resolve("Downloads");
        return Files.isDirectory(downloads) ? downloads : home;
    }

    /** Replaces the dialogs that ask where to save: the tests' seam, since a test cannot answer a file dialog. */
    void setChooser(PathChooser chooser) {
        this.chooser = chooser;
    }

    /** The name in the folder by {@link #numbered}, neither taken nor one of the paths given. */
    private Path freePath(Path folder, String name, Set<Path> given) {
        return numbered(folder, name, path -> given.contains(path) || taken(path));
    }

    /**
     * The name in the folder, or the first of <i>name (2).ending</i>, <i>name (3).ending</i> and onward that is not
     * taken; a name without an ending, or whose only dot is its first character, gets the number at its end. The rule
     * by which the view numbers a file's name in a folder, also a pasted image's.
     *
     * @param folder the folder
     * @param name   the name, a file's name as it may stand in a folder
     * @param taken  whether a path is taken
     * @return the first path of the name not taken
     */
    static Path numbered(Path folder, String name, Predicate<Path> taken) {
        Path path = folder.resolve(name);
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ending = dot > 0 ? name.substring(dot) : "";
        for (int number = 2; taken.test(path); number++) {
            path = folder.resolve(stem + " (" + number + ")" + ending);
        }
        return path;
    }

    /** Whether a path is taken: the folder holds an entry of it, or a save handed to the host under it is under way. */
    private boolean taken(Path path) {
        return Files.exists(path, LinkOption.NOFOLLOW_LINKS) || underWay(path);
    }

    /**
     * Whether a save the view handed to the host under the path has not ended yet: its file's transfer is not done,
     * failed or cancelled. A save that ended is forgotten.
     */
    private boolean underWay(Path path) {
        ChatFile file = underWay.get(path);
        if (file == null) {
            return false;
        }
        ChatTransfer transfer = file.getTransfer();
        boolean ended = TransferStates.ended(transfer);
        if (ended) {
            underWay.remove(path);
        }
        return !ended;
    }

    /**
     * A file's name as a name inside a folder: every character no file name may hold, and every control character,
     * made an underscore, so that the name never leads into another folder; a name of dots only becomes an underscore.
     */
    static String safeName(String name) {
        StringBuilder safe = new StringBuilder(name.length());
        for (char character : name.toCharArray()) {
            safe.append(character < ' ' || NOT_IN_A_NAME.indexOf(character) >= 0 ? '_' : character);
        }
        String result = safe.toString();
        return result.isBlank() || result.equals(".") || result.equals("..") ? "_" : result;
    }
}
