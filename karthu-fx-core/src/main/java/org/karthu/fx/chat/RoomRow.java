package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.text.TextFlow;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a room's row of the chat list shows: the room's avatar, for a direct conversation with the other person's
 * presence dot, the room's title, marked where it matches the list's search, the room's mark, the host's word for its
 * state, and the unread count as a badge at the row's right end; and, as its accessible text, what a screen reader
 * says of the room. A cell keeps one and gives it the next room as the tree reuses the cell. It follows the room, its
 * mark, its members, their names and presence, the model's reader and the texts through weak listeners, so the model
 * never holds on to it.
 */
final class RoomRow extends HBox {

    /** The diameter of a row's avatar. */
    static final double AVATAR_SIZE = 28;
    /** The diameter of the presence dot on a row's avatar. */
    static final double DOT_SIZE = 10;
    static final PseudoClass ONLINE = PseudoClass.getPseudoClass("online");

    private final ChatList list;
    private final ChatModel model;
    private final Avatar avatar = new Avatar(AVATAR_SIZE);
    private final Region presence = presenceDot(DOT_SIZE);
    /** Pushes the unread badge to the row's right end. */
    private final Region gap = new Region();
    private final Label unread = new Label();
    /** The room's mark, the host's word for its state, after the title. */
    private final Label mark = new Label();
    /** Watches the room and the model's reader: a change of the members watches other people. */
    private final Watch roomWatch = new Watch(this::rewatch);
    /** Watches what the row shows of the room and its people. */
    private final Watch watch = new Watch(this::fill);
    private ChatRoom room;
    /** The title's highlight node, null while the row shows no room. */
    private TextFlow title;
    /** The text the title's highlight node shows. */
    private String titleText;

    RoomRow(ChatList list) {
        this.list = list;
        this.model = list.getModel();
        getStyleClass().add("chat-list-row");
        setAlignment(Pos.CENTER_LEFT);
        // A press lands on the cell, never on a node of the row, which a change of the room may replace: a gesture
        // that starts on the row, such as a drag, stays with the cell.
        setMouseTransparent(true);
        unread.getStyleClass().add("chat-unread");
        unread.setMinWidth(USE_PREF_SIZE);
        unread.managedProperty().bind(unread.visibleProperty());
        mark.getStyleClass().add("chat-list-mark");
        mark.setMinWidth(USE_PREF_SIZE);
        mark.managedProperty().bind(mark.visibleProperty());
        mark.setVisible(false);
        HBox.setHgrow(gap, Priority.ALWAYS);
        getChildren().addAll(picture(avatar, presence), mark, gap, unread);
    }

    /** Shows a room, or nothing for null. */
    void show(ChatRoom room) {
        roomWatch.clear();
        this.room = room;
        if (room != null) {
            roomWatch.list(room.getMembers());
            roomWatch.values(model.meProperty());
        }
        rewatch();
    }

    /** Watches what the row shows, after the room, its members or the reader changed, and shows it. */
    private void rewatch() {
        watch.clear();
        if (room != null) {
            watch.values(room.titleProperty(), room.unreadCountProperty(), room.markProperty());
            for (ChatPerson member : room.getMembers()) {
                watch.values(member.displayNameProperty(), member.onlineProperty());
            }
            if (model.getMe() != null) {
                watch.values(model.getMe().displayNameProperty());
            }
            ChatTexts texts = model.getTexts();
            watch.values(texts.onlineTextProperty(), texts.offlineTextProperty(), texts.unreadTextProperty(),
                    texts.accessibleSeparatorTextProperty());
        }
        fill();
    }

    /** Shows the room as its kind tells: the avatar, the presence, the title and the unread count. */
    private void fill() {
        presence.setVisible(false);
        unread.setVisible(false);
        mark.setVisible(false);
        if (room == null) {
            showTitle(null);
            avatar.showPerson(null);
            setAccessibleText(null);
            return;
        }
        switch (room.getKind()) {
            case DIRECT -> {
                ChatPerson other = other(room, model);
                avatar.showPerson(other);
                if (other != null) {
                    presence.setVisible(true);
                    presence.pseudoClassStateChanged(ONLINE, other.isOnline());
                }
            }
            case GROUP -> avatar.showGroup();
            case PERSONAL -> avatar.showPerson(model.getMe());
        }
        showTitle(room.getTitle() == null ? "" : room.getTitle());
        String marked = room.getMark();
        mark.setText(marked);
        mark.setVisible(marked != null && !marked.isBlank());
        int count = room.getUnreadCount();
        unread.setText(String.valueOf(count));
        unread.setVisible(count > 0);
        setAccessibleText(spoken());
    }

    /**
     * Shows a title, or none for null: a new highlight node of the list's search field for a new text, which follows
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

    /**
     * What a screen reader says of the room: its title, its mark while it has one, for a direct conversation whether
     * the other person is online, and the unread count while there is one.
     */
    private String spoken() {
        ChatTexts texts = model.getTexts();
        List<String> parts = new ArrayList<>();
        parts.add(room.getTitle() == null ? "" : room.getTitle());
        if (mark.isVisible()) {
            parts.add(mark.getText());
        }
        if (presence.isVisible()) {
            ChatPerson other = other(room, model);
            parts.add(other != null && other.isOnline() ? texts.getOnlineText() : texts.getOfflineText());
        }
        if (room.getUnreadCount() > 0) {
            parts.add(ChatFormat.fill(texts.getUnreadText(), room.getUnreadCount()));
        }
        return String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""), parts);
    }

    /**
     * The other person of a direct conversation: its first member who is not the reader, null for none. Without a
     * reader every member is another.
     */
    static ChatPerson other(ChatRoom room, ChatModel model) {
        for (ChatPerson member : room.getMembers()) {
            if (!model.isReader(member)) {
                return member;
            }
        }
        return null;
    }

    /** An avatar with its presence dot at the bottom right, the dot taking no room while it is hidden. */
    static StackPane picture(Avatar avatar, Region presence) {
        StackPane picture = new StackPane(avatar, presence);
        picture.getStyleClass().add("chat-list-picture");
        picture.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        picture.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StackPane.setAlignment(presence, Pos.BOTTOM_RIGHT);
        presence.managedProperty().bind(presence.visibleProperty());
        return picture;
    }

    /** A presence dot of the given diameter, {@code :online} while its person is online. */
    static Region presenceDot(double size) {
        Region dot = new Region();
        dot.getStyleClass().add("chat-presence");
        dot.setMinSize(size, size);
        dot.setPrefSize(size, size);
        dot.setMaxSize(size, size);
        return dot;
    }
}
