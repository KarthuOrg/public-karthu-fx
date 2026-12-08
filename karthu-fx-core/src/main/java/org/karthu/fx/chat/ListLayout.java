package org.karthu.fx.chat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The reader's layout of the chat list as the list edits it: a tree of {@link ChatFolder}s under the top level, made
 * from a {@link ChatLayout} and turned back into one after every change. An entry is a room's id, a {@link String}, or
 * a folder.
 *
 * <p>It keeps the rules of the layout on every change: on every level the rooms first, then the folders; a room
 * lands among the rooms of its level, a folder among the folders, as near to the place asked for as that allows; no
 * folder goes into itself or a folder inside it; a deleted folder hands its rooms and folders to its parent, at its
 * place. Ids no room of the model has are entries like any other, so they keep their places.
 */
final class ListLayout {

    /** The top level: holds the layout's entries, is never shown and never moves. */
    final ChatFolder top = new ChatFolder("", true);

    /**
     * The layout of a {@link ChatLayout}: on every level its rooms first, then its folders, each in their order; an id
     * named a second time, after its first place in the order of the rows, is left out.
     */
    ListLayout(ChatLayout layout) {
        fill(top, layout.entries(), new HashSet<>());
    }

    private static void fill(ChatFolder folder, List<ChatLayout.Entry> entries, Set<String> named) {
        for (ChatLayout.Entry entry : entries) {
            if (entry instanceof ChatLayout.Room room && named.add(room.id())) {
                folder.entries.add(room.id());
            }
        }
        for (ChatLayout.Entry entry : entries) {
            if (entry instanceof ChatLayout.Folder layoutFolder) {
                ChatFolder child = new ChatFolder(layoutFolder.name(), layoutFolder.unfolded());
                child.parent = folder;
                folder.entries.add(child);
                fill(child, layoutFolder.entries(), named);
            }
        }
    }

    /** The layout as the model holds it. */
    ChatLayout toLayout() {
        return new ChatLayout(entriesOf(top));
    }

    private static List<ChatLayout.Entry> entriesOf(ChatFolder folder) {
        List<ChatLayout.Entry> entries = new ArrayList<>();
        for (Object entry : folder.entries) {
            if (entry instanceof ChatFolder child) {
                entries.add(new ChatLayout.Folder(child.getName(), child.unfolded, entriesOf(child)));
            } else {
                entries.add(new ChatLayout.Room((String) entry));
            }
        }
        return entries;
    }

    // --- Reading -----------------------------------------------------------------------------------------------------

    /** Every room id the layout names, in the order of the rows. */
    List<String> roomIds() {
        return roomIds(top);
    }

    /** The room ids in a folder and in the folders inside it, in the order of the rows. */
    static List<String> roomIds(ChatFolder folder) {
        List<String> ids = new ArrayList<>();
        for (Object entry : folder.entries) {
            if (entry instanceof ChatFolder child) {
                ids.addAll(roomIds(child));
            } else {
                ids.add((String) entry);
            }
        }
        return ids;
    }

    /** Every folder, in the order of the rows: a folder, then the folders inside it. */
    List<ChatFolder> folders() {
        List<ChatFolder> folders = new ArrayList<>();
        collectFolders(top, folders);
        return folders;
    }

    private static void collectFolders(ChatFolder folder, List<ChatFolder> folders) {
        for (ChatFolder child : folder.folders()) {
            folders.add(child);
            collectFolders(child, folders);
        }
    }

    /** The folder that holds an entry, a room's id or a folder; null when the layout does not hold it. */
    ChatFolder parentOf(Object entry) {
        if (entry instanceof ChatFolder folder) {
            return holds(folder) ? folder.parent : null;
        }
        return folderOfRoom(top, entry);
    }

    private static ChatFolder folderOfRoom(ChatFolder folder, Object id) {
        for (Object entry : folder.entries) {
            if (entry instanceof ChatFolder child) {
                ChatFolder found = folderOfRoom(child, id);
                if (found != null) {
                    return found;
                }
            } else if (entry.equals(id)) {
                return folder;
            }
        }
        return null;
    }

    /** Whether a folder lies in this layout, at any depth; the top level counts. */
    boolean holds(ChatFolder folder) {
        ChatFolder up = folder;
        while (up != null && up != top) {
            up = up.parent;
        }
        return up == top;
    }

    /** Whether a folder is the other one or lies inside it, at any depth. */
    static boolean isWithin(ChatFolder folder, ChatFolder other) {
        for (ChatFolder up = folder; up != null; up = up.parent) {
            if (up == other) {
                return true;
            }
        }
        return false;
    }

    /** A folder's names from the top level down, such as <i>Family / School</i>. */
    static String path(ChatFolder folder) {
        List<String> names = new ArrayList<>();
        for (ChatFolder up = folder; up != null && up.parent != null; up = up.parent) {
            names.add(0, up.getName());
        }
        return String.join(" / ", names);
    }

    // --- Changing ----------------------------------------------------------------------------------------------------

    /**
     * Names the ids the layout does not name yet at the top level, after the rooms there, in the given order: where
     * the list shows such rooms. Returns the ids it named.
     */
    List<String> place(Collection<String> ids) {
        Set<String> named = new HashSet<>(roomIds());
        List<String> placed = new ArrayList<>();
        for (String id : ids) {
            if (named.add(id)) {
                top.entries.add(top.roomCount(), id);
                placed.add(id);
            }
        }
        return placed;
    }

    /** Takes back what {@link #place} named. */
    void unplace(List<String> ids) {
        top.entries.removeAll(ids);
    }

    /**
     * Moves an entry, a room's id or a folder, to the level of the target, before the target as far as the order of
     * that level allows: a room before a room, at the end of the rooms before a folder; a folder before a folder, as
     * the first folder before a room. A folder never goes into itself or a folder inside it, and the target never
     * moves before itself.
     *
     * @return whether the entry moved
     */
    boolean moveBefore(Object entry, Object target) {
        ChatFolder to = parentOf(target);
        if (to == null || entry.equals(target) || !mayGoInto(entry, to)) {
            return false;
        }
        take(entry);
        insert(to, entry, to.entries.indexOf(target));
        return true;
    }

    /**
     * Moves an entry, a room's id or a folder, into a folder or the top level: a room after the rooms there, a folder
     * after the folders. A folder never goes into itself or a folder inside it.
     *
     * @return whether the entry moved
     */
    boolean moveInto(Object entry, ChatFolder to) {
        if (!holds(to) || !mayGoInto(entry, to)) {
            return false;
        }
        take(entry);
        insert(to, entry, to.entries.size());
        return true;
    }

    /** Whether an entry may go into a folder: anything but a folder into itself or a folder inside it. */
    boolean mayGoInto(Object entry, ChatFolder to) {
        if (entry instanceof ChatFolder folder) {
            return holds(folder) && !isWithin(to, folder);
        }
        return true;
    }

    /** Makes a folder, unfolded, after the folders of a folder or the top level. */
    ChatFolder newFolder(ChatFolder parent, String name) {
        ChatFolder folder = new ChatFolder(name, true);
        if (holds(parent)) {
            insert(parent, folder, parent.entries.size());
        }
        return folder;
    }

    /**
     * Deletes a folder: its folders take its place in its parent, keeping their own entries and whether they are
     * unfolded, and its rooms go after the rooms of its parent.
     */
    void delete(ChatFolder folder) {
        if (folder == top || !holds(folder)) {
            return;
        }
        ChatFolder parent = folder.parent;
        int at = parent.entries.indexOf(folder);
        parent.entries.remove(at);
        folder.parent = null;
        List<ChatFolder> folders = folder.folders();
        List<Object> rooms = new ArrayList<>(folder.entries.subList(0, folder.roomCount()));
        folder.entries.clear();
        for (ChatFolder child : folders) {
            child.parent = parent;
        }
        parent.entries.addAll(at, folders);
        parent.entries.addAll(parent.roomCount(), rooms);
    }

    /** Unfolds a folder and the folders above it, so that what lies in it shows. */
    static void reveal(ChatFolder folder) {
        for (ChatFolder up = folder; up != null && up.parent != null; up = up.parent) {
            up.unfolded = true;
        }
    }

    /** Takes an entry out of the folder that holds it, if any. */
    private void take(Object entry) {
        ChatFolder from = parentOf(entry);
        if (from != null) {
            from.entries.remove(entry);
        }
    }

    /**
     * Puts an entry into a folder at an index, moved into the part of its kind: a room among the rooms, a folder among
     * the folders.
     */
    private static void insert(ChatFolder to, Object entry, int index) {
        int rooms = to.roomCount();
        int at = entry instanceof ChatFolder ? Math.max(rooms, Math.min(index, to.entries.size()))
                : Math.max(0, Math.min(index, rooms));
        to.entries.add(at, entry);
        if (entry instanceof ChatFolder folder) {
            folder.parent = to;
        }
    }
}
