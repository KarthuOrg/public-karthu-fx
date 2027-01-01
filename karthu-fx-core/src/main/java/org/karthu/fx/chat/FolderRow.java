package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a folder's row of the chat list shows: the folder's icon, open while the row's item is unfolded, its name,
 * marked where it matches the list's search, the sign of important messages that wait for the reader in the rooms in it
 * and in the folders inside it, while it is folded, and the unread sum of these rooms as a badge at the row's right end;
 * and, as its accessible text, what a screen reader says of the folder. A cell keeps one and gives it the next folder as
 * the tree reuses the cell. It follows the folder's name, what lies in it, the rooms' unread counts and important
 * messages, the model's reader and the texts through weak listeners, so the model never holds on to it.
 */
final class FolderRow extends HBox {

    private final ChatList list;
    private final ChatModel model;
    private final FontIcon icon = FontIcon.of(BootstrapIcons.FOLDER);
    /** Pushes the unread badge to the row's right end. */
    private final Region gap = new Region();
    private final Label unread = new Label();
    /** The sign of the important messages in the folder while it is folded, beside its name. */
    private final ListImportantSign important;
    /** Watches the folder's name, the row's folding and the list's arrangements: what lies in the folder may change. */
    private final Watch folderWatch = new Watch(this::rewatch);
    /** Watches the unread counts and the important messages of the rooms in the folder, the reader and the texts. */
    private final Watch countWatch = new Watch(this::fill);
    private ChatFolder folder;
    private TreeItem<Object> item;
    /** The rooms in the folder, as the row counts them now. */
    private List<ChatRoom> rooms = List.of();
    /** The folder's name, after the icon. */
    private final RowTitle title;

    FolderRow(ChatList list) {
        this.list = list;
        this.model = list.getModel();
        important = new ListImportantSign(model.getTexts());
        getStyleClass().add("chat-list-folder");
        setAlignment(Pos.CENTER_LEFT);
        // A press lands on the cell, never on a node of the row: a drag that starts on the row stays with the cell.
        setMouseTransparent(true);
        icon.getStyleClass().addAll("navigation-tree-icon", "chat-list-folder-icon");
        unread.getStyleClass().add("chat-unread");
        unread.setMinWidth(USE_PREF_SIZE);
        unread.managedProperty().bind(unread.visibleProperty());
        HBox.setHgrow(gap, Priority.ALWAYS);
        getChildren().addAll(icon, important, gap, unread);
        title = new RowTitle(list, this, 1);
    }

    /** The row's title, whose whole text the cell's tooltip shows while the row cuts it. */
    RowTitle title() {
        return title;
    }

    /** The sign of the important messages in the folder, whose meaning the cell's tooltip shows while it shows. */
    ListImportantSign important() {
        return important;
    }

    /** Shows a folder in the row of a tree item, or nothing for null. */
    void show(ChatFolder folder, TreeItem<Object> item) {
        folderWatch.clear();
        this.folder = folder;
        this.item = item;
        if (folder != null) {
            folderWatch.values(folder.nameProperty(), list.arrangementsProperty());
            if (item != null) {
                folderWatch.values(item.expandedProperty());
            }
        }
        rewatch();
    }

    /** Watches the rooms that lie in the folder now, and shows the folder. */
    private void rewatch() {
        countWatch.clear();
        rooms = folder == null ? List.of() : list.roomsIn(folder);
        for (ChatRoom room : rooms) {
            countWatch.values(room.unreadCountProperty(), room.importantMessages().allProperty());
        }
        ChatTexts texts = model.getTexts();
        countWatch.values(model.meProperty(), texts.unreadTextProperty(), texts.accessibleSeparatorTextProperty(),
                texts.importantMessagesTextProperty());
        fill();
    }

    /** Shows the folder: its icon, its name, the sign while it is folded, and the unread sum. */
    private void fill() {
        boolean unfolded = item != null && item.isExpanded();
        important.show(!unfolded && rooms.stream().anyMatch(room -> room.importantMessages().anyWaitsForReader(model)));
        if (folder == null) {
            title.show(null);
            unread.setVisible(false);
            setAccessibleText(null);
            return;
        }
        icon.setIconCode(unfolded ? BootstrapIcons.FOLDER2_OPEN : BootstrapIcons.FOLDER);
        String name = folder.getName() == null ? "" : folder.getName();
        title.show(name);
        int sum = 0;
        for (ChatRoom room : rooms) {
            sum += room.getUnreadCount();
        }
        unread.setText(String.valueOf(sum));
        unread.setVisible(sum > 0);
        ChatTexts texts = model.getTexts();
        List<String> spoken = new ArrayList<>(List.of(name));
        if (important.getMeaning() != null) {
            spoken.add(important.getMeaning());
        }
        if (sum > 0) {
            spoken.add(ChatFormat.fill(texts.getUnreadText(), sum));
        }
        setAccessibleText(String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""), spoken));
    }

}
