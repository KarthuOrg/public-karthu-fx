package org.karthu.fx.chat;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * A folder of the chat list as the list edits it, and the value of its row: its name, whether it is unfolded, and its
 * entries, the ids of its rooms first, then its folders. Two folders are the same only when they are the same object,
 * so that two folders of the same name stay apart. A {@link ListLayout} makes, holds and changes them.
 */
final class ChatFolder {

    private final StringProperty name = new SimpleStringProperty(this, "name");
    /** The ids of the rooms ({@link String}s) first, then the folders ({@link ChatFolder}s), each in their order. */
    final List<Object> entries = new ArrayList<>();
    /** Whether the folder shows its entries below its row. */
    boolean unfolded;
    /** The folder that holds this one, null for the top level and for a folder taken out of its layout. */
    ChatFolder parent;

    ChatFolder(String name, boolean unfolded) {
        this.name.set(name);
        this.unfolded = unfolded;
    }

    /** The folder's name, which its row shows and follows. */
    StringProperty nameProperty() {
        return name;
    }

    String getName() {
        return name.get();
    }

    /** How many entries are rooms: they stand first. */
    int roomCount() {
        int rooms = 0;
        while (rooms < entries.size() && entries.get(rooms) instanceof String) {
            rooms++;
        }
        return rooms;
    }

    /** The folders inside, in their order. */
    List<ChatFolder> folders() {
        List<ChatFolder> folders = new ArrayList<>();
        for (Object entry : entries) {
            if (entry instanceof ChatFolder folder) {
                folders.add(folder);
            }
        }
        return folders;
    }
}
