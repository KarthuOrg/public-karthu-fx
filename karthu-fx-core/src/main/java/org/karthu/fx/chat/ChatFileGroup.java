package org.karthu.fx.chat;

import java.util.Objects;

/**
 * The group a {@link ChatFile} belongs to: the files the reader dropped, pasted or chose together, which travel as a
 * message each and show as one entry of the conversation. The application makes one group for the files of one
 * {@linkplain ChatView#onSendFilesProperty() onSendFiles} call with two or more paths, gives it to the
 * {@link ChatFile} of every upload, and carries its id and count with each file's message to the other members, whose
 * applications give the file of each such message the same group:
 * <pre>{@code
 * view.setOnSendFiles((room, paths) -> {
 *     ChatFileGroup group = paths.size() < 2 ? null
 *             : new ChatFileGroup(UUID.randomUUID().toString(), paths.size());
 *     paths.forEach(path -> room.getUploads().add(backend.send(room, path, group)));
 * });
 * }</pre>
 *
 * <p>The {@link ChatView} folds every message and upload of a room whose files have a group of the same id into one
 * card, whatever their counts say: two files belong to the same group when their groups have the same id. A group is a
 * value, two groups of the same id and count are equal.
 *
 * @param id    the application's id of the group, the same for every file of it, such as a random UUID
 * @param count the number of files the reader dropped together, at least 2; the card's titles count to it, also while
 *              fewer of the files are there
 * @since 1.1.0-RC3
 */
public record ChatFileGroup(String id, int count) {

    /**
     * Creates the group of files dropped together.
     *
     * @param id    the application's id of the group, the same for every file of it, such as a random UUID
     * @param count the number of files the reader dropped together, at least 2
     * @throws NullPointerException     if the id is null
     * @throws IllegalArgumentException if the id is blank or the count is less than 2
     * @since 1.1.0-RC3
     */
    public ChatFileGroup {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("the id of a group of files is blank");
        }
        if (count < 2) {
            throw new IllegalArgumentException("a group of files holds at least 2 files, not " + count);
        }
    }
}
