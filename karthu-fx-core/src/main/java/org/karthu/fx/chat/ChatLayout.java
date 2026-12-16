package org.karthu.fx.chat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The reader's folders of the {@link ChatList}: which rooms lie in which folder, in which order, and which folders are
 * unfolded. An immutable value of {@linkplain Entry entries}, each either a {@linkplain Room room} by its
 * {@linkplain ChatRoom#getId() id} or a {@linkplain Folder folder} with a name, whether it is unfolded, and entries of
 * its own, so that folders lie in folders at any depth.
 *
 * <p>The host keeps it in the {@link ChatModel}: it sets the saved layout at the start, and the list writes a new one
 * into the model on every change the reader makes, which the host listens to and stores as it likes, such as JSON in
 * its backend's settings, so that the reader's folders follow them to every device:
 * <pre>{@code
 * model.setLayout(saved);   // the host's stored layout, ChatLayout.EMPTY the first time
 * model.layoutProperty().addListener((observable, before, layout) -> backend.storeLayout(layout));
 * }</pre>
 *
 * <p>How the list reads a layout:
 * <ul>
 *   <li>On every level the conversations come first, in the layout's order, then the folders, in theirs.</li>
 *   <li>A room of the model that the layout does not name shows at the top level, after the conversations there, in
 *       the order of the model's rooms.</li>
 *   <li>An id that no room of the model has shows nothing and stays in the layout untouched, at its place: a room
 *       keeps its place while the host has not loaded it yet.</li>
 *   <li>An id the layout names twice shows at its first place.</li>
 * </ul>
 * A layout the list writes keeps these rules: the conversations before the folders on every level, every room it
 * shows named, at the place it shows. A host that files rooms of a kind into a folder of their own places them with
 * {@link #withUnplacedRoomsIn(String, Collection)}.
 *
 * @param entries the entries of the top level, in their order; an immutable copy
 * @since 1.1.0-RC3
 */
public record ChatLayout(List<Entry> entries) {

    /**
     * The layout without entries, the {@link ChatModel}'s until the host sets another: every room shows at the top
     * level, in the order of the model's rooms.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatLayout EMPTY = new ChatLayout(List.of());

    /**
     * Creates a layout of the given entries.
     *
     * @param entries the entries of the top level, in their order; copied
     * @throws NullPointerException if the entries or one of them is null
     * @since 1.1.0-RC3
     */
    public ChatLayout {
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }

    /**
     * Returns this layout with every given room id that it does not name, at any depth, in the top-level folder of the
     * given name: a host that keeps a kind of rooms together, such as every direct conversation in a folder
     * <i>Users</i>, places the rooms the reader has not placed anywhere, also one that appears later, and leaves every
     * room the reader placed where it is.
     * <ul>
     *   <li>The ids go into the first folder of the top level whose name is the given one, exactly as written, after
     *       the rooms already in it and before its folders, in the order given; an id given twice goes in once. A
     *       folder of the name inside another folder does not count.</li>
     *   <li>Without such a folder a new one, unfolded, holds them, after the entries of the top level.</li>
     *   <li>When the layout names every given id, or none is given, it comes back as it is, the same object, so that
     *       a host writes a layout only when it changed.</li>
     * </ul>
     * The layout is a value: this one stays as it is, and the host sets the result into the {@link ChatModel} and
     * stores it as a change of the reader's. A folder the reader renamed no longer has the name, and one the reader
     * deleted left its rooms behind, named at its parent: the next room to place makes a new folder.
     *
     * @param folderName the name of the top-level folder that takes the rooms
     * @param roomIds    the ids of the rooms to place, in their order
     * @return the layout with the rooms placed, or this layout when there is nothing to place
     * @throws NullPointerException     if the name, the ids or one of them is null
     * @throws IllegalArgumentException if the name is blank
     * @since 1.1.0-RC3
     */
    public ChatLayout withUnplacedRoomsIn(String folderName, Collection<String> roomIds) {
        Objects.requireNonNull(folderName, "folderName");
        if (folderName.isBlank()) {
            throw new IllegalArgumentException("the name of the folder is blank");
        }
        Objects.requireNonNull(roomIds, "roomIds");
        Set<String> named = new HashSet<>();
        collectIds(entries, named);
        Set<String> unplaced = new LinkedHashSet<>();
        for (String id : roomIds) {
            Objects.requireNonNull(id, "a room id");
            if (!named.contains(id)) {
                unplaced.add(id);
            }
        }
        if (unplaced.isEmpty()) {
            return this;
        }
        List<Entry> placed = unplaced.stream().<Entry>map(Room::new).toList();
        List<Entry> top = new ArrayList<>(entries);
        for (int index = 0; index < top.size(); index++) {
            if (top.get(index) instanceof Folder folder && folder.name().equals(folderName)) {
                top.set(index, new Folder(folder.name(), folder.unfolded(), afterTheRooms(folder.entries(), placed)));
                return new ChatLayout(top);
            }
        }
        top.add(new Folder(folderName, true, placed));
        return new ChatLayout(top);
    }

    /** Collects the ids of the rooms the entries name, at any depth. */
    private static void collectIds(List<Entry> entries, Set<String> ids) {
        for (Entry entry : entries) {
            switch (entry) {
                case Room room -> ids.add(room.id());
                case Folder folder -> collectIds(folder.entries(), ids);
            }
        }
    }

    /** The entries with the rooms added after their last room, before the folders that follow it. */
    private static List<Entry> afterTheRooms(List<Entry> entries, List<Entry> rooms) {
        int at = 0;
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index) instanceof Room) {
                at = index + 1;
            }
        }
        List<Entry> result = new ArrayList<>(entries);
        result.addAll(at, rooms);
        return result;
    }

    /**
     * An entry of a layout: a {@link Room} or a {@link Folder}.
     *
     * @since 1.1.0-RC3
     */
    public sealed interface Entry permits Room, Folder {
    }

    /**
     * A room's place in a layout, by the room's {@linkplain ChatRoom#getId() id}.
     *
     * @param id the room's id
     * @since 1.1.0-RC3
     */
    public record Room(String id) implements Entry {

        /**
         * Creates a room's entry.
         *
         * @param id the room's id
         * @throws NullPointerException if the id is null
         * @since 1.1.0-RC3
         */
        public Room {
            Objects.requireNonNull(id, "id");
        }
    }

    /**
     * A folder of the reader's own, with the rooms and folders that lie in it.
     *
     * @param name     the folder's name, which its row shows
     * @param unfolded whether the folder is unfolded, showing its entries below its row
     * @param entries  the folder's entries, in their order; an immutable copy
     * @since 1.1.0-RC3
     */
    public record Folder(String name, boolean unfolded, List<Entry> entries) implements Entry {

        /**
         * Creates a folder's entry.
         *
         * @param name     the folder's name
         * @param unfolded whether the folder is unfolded
         * @param entries  the folder's entries, in their order; copied
         * @throws NullPointerException if the name, the entries or one of them is null
         * @since 1.1.0-RC3
         */
        public Folder {
            Objects.requireNonNull(name, "name");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }
}
