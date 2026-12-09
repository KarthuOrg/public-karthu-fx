package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.text.TextFlow;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.Objects;

/**
 * What a folder's row of the chat list shows: the folder's icon, open while the row's item is unfolded, its name,
 * marked where it matches the list's search, and the unread sum of the rooms in it and in the folders inside it as a
 * badge at the row's right end; and, as its accessible text, what a screen reader says of the folder. A cell keeps one
 * and gives it the next folder as the tree reuses the cell. It follows the folder's name, what lies in it, the rooms'
 * unread counts and the texts through weak listeners, so the model never holds on to it.
 */
final class FolderRow extends HBox {

    private final ChatList list;
    private final ChatModel model;
    private final FontIcon icon = FontIcon.of(BootstrapIcons.FOLDER);
    /** Pushes the unread badge to the row's right end. */
    private final Region gap = new Region();
    private final Label unread = new Label();
    /** Watches the folder's name, the row's folding and the list's arrangements: what lies in the folder may change. */
    private final Watch folderWatch = new Watch(this::rewatch);
    /** Watches the unread counts of the rooms in the folder and the texts. */
    private final Watch countWatch = new Watch(this::fill);
    private ChatFolder folder;
    private TreeItem<Object> item;
    /** The rooms in the folder, as the row counts them now. */
    private List<ChatRoom> rooms = List.of();
    /** The name's highlight node, null while the row shows no folder. */
    private TextFlow title;
    /** The text the name's highlight node shows. */
    private String titleText;

    FolderRow(ChatList list) {
        this.list = list;
        this.model = list.getModel();
        getStyleClass().add("chat-list-folder");
        setAlignment(Pos.CENTER_LEFT);
        // A press lands on the cell, never on a node of the row: a drag that starts on the row stays with the cell.
        setMouseTransparent(true);
        icon.getStyleClass().addAll("navigation-tree-icon", "chat-list-folder-icon");
        unread.getStyleClass().add("chat-unread");
        unread.setMinWidth(USE_PREF_SIZE);
        unread.managedProperty().bind(unread.visibleProperty());
        HBox.setHgrow(gap, Priority.ALWAYS);
        getChildren().addAll(icon, gap, unread);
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

    /** Watches the unread counts of the rooms that lie in the folder now, and shows the folder. */
    private void rewatch() {
        countWatch.clear();
        rooms = folder == null ? List.of() : list.roomsIn(folder);
        for (ChatRoom room : rooms) {
            countWatch.values(room.unreadCountProperty());
        }
        countWatch.values(model.getTexts().unreadTextProperty(), model.getTexts().accessibleSeparatorTextProperty());
        fill();
    }

    /** Shows the folder: its icon, its name and the unread sum. */
    private void fill() {
        if (folder == null) {
            showTitle(null);
            unread.setVisible(false);
            setAccessibleText(null);
            return;
        }
        icon.setIconCode(item != null && item.isExpanded() ? BootstrapIcons.FOLDER2_OPEN : BootstrapIcons.FOLDER);
        String name = folder.getName() == null ? "" : folder.getName();
        showTitle(name);
        int sum = 0;
        for (ChatRoom room : rooms) {
            sum += room.getUnreadCount();
        }
        unread.setText(String.valueOf(sum));
        unread.setVisible(sum > 0);
        ChatTexts texts = model.getTexts();
        setAccessibleText(sum > 0 ? String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""), name,
                ChatFormat.fill(texts.getUnreadText(), sum)) : name);
    }

    /**
     * Shows a name, or none for null: a new highlight node of the list's search field for a new text, which follows
     * the search by itself.
     */
    private void showTitle(String text) {
        if (text != null && text.equals(titleText)) {
            return;
        }
        getChildren().remove(title);
        title = null;
        titleText = text;
        if (text != null) {
            title = list.tree().getSearchInput().highlight(text);
            title.getStyleClass().addAll("navigation-tree-text", "chat-list-title");
            getChildren().add(1, title);
        }
    }
}
