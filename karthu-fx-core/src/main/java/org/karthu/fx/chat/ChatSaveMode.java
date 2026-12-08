package org.karthu.fx.chat;

/**
 * How a conversation saves its files when the reader clicks <i>Save</i> on a file's card: the room's
 * {@linkplain ChatRoom#saveModeProperty() save mode}, which the reader chooses in the chat view's settings of the room,
 * together with its {@linkplain ChatRoom#saveFolderProperty() save folder}.
 *
 * @since 1.1.0-RC3
 */
public enum ChatSaveMode {

    /**
     * Asks where to save each file, in the platform's save dialog, which starts in the room's save folder, else in the
     * reader's <i>Downloads</i> folder. The folder the reader chooses becomes the room's save folder.
     *
     * @since 1.1.0-RC3
     */
    ASK,

    /**
     * Saves each file into the room's save folder at once, under the file's name, made free with " (2)" and onward
     * when the folder holds a file of that name.
     *
     * @since 1.1.0-RC3
     */
    FOLDER
}
