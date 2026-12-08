package org.karthu.fx.chat;

import java.util.List;
import java.util.Objects;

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
 * shows named, at the place it shows.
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
