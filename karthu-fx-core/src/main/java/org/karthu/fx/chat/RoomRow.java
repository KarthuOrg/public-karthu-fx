package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a room's row of the chat list shows: the room's avatar, for a direct conversation with the other person's
 * presence dot, the room's title, marked where it matches the list's search, the sign of its important messages that
 * wait for the reader, the room's mark, the host's word for its state, and the unread count as a badge at the row's
 * right end; and, as its accessible text, what a screen reader says of the room. A cell keeps one and gives it the next
 * room as the tree reuses the cell. It follows the room, its mark, its important messages, its members, their names and
 * presence, the model's reader and the texts through weak listeners, so the model never holds on to it.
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
    /** The sign of the room's important messages that wait for the reader, beside the title. */
    private final ListImportantSign important;
    /** Watches the room and the model's reader: a change of the members watches other people. */
    private final Watch roomWatch = new Watch(this::rewatch);
    /** Watches what the row shows of the room and its people. */
    private final Watch watch = new Watch(this::fill);
    private ChatRoom room;
    /** The room's title, after the avatar. */
    private final RowTitle title;

    RoomRow(ChatList list) {
        this.list = list;
        this.model = list.getModel();
        important = new ListImportantSign(model.getTexts());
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
        getChildren().addAll(picture(avatar, presence), important, mark, gap, unread);
        title = new RowTitle(list, this, 1);
    }

    /** The row's title, whose whole text the cell's tooltip shows while the row cuts it. */
    RowTitle title() {
        return title;
    }

    /** The sign of the room's important messages, whose meaning the cell's tooltip shows while it shows. */
    ListImportantSign important() {
        return important;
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
            watch.values(room.titleProperty(), room.unreadCountProperty(), room.markProperty(),
                    room.importantMessages().allProperty());
            for (ChatPerson member : room.getMembers()) {
                watch.values(member.displayNameProperty(), member.onlineProperty());
            }
            if (model.getMe() != null) {
                watch.values(model.getMe().displayNameProperty());
            }
            ChatTexts texts = model.getTexts();
            watch.values(texts.onlineTextProperty(), texts.offlineTextProperty(), texts.unreadTextProperty(),
                    texts.accessibleSeparatorTextProperty(), texts.importantMessagesTextProperty());
        }
        fill();
    }

    /** Shows the room as its kind tells: the avatar, the presence, the title, the sign and the unread count. */
    private void fill() {
        presence.setVisible(false);
        unread.setVisible(false);
        mark.setVisible(false);
        important.show(room != null && room.importantMessages().anyWaitsForReader(model));
        if (room == null) {
            title.show(null);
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
        title.show(room.getTitle() == null ? "" : room.getTitle());
        String marked = room.getMark();
        mark.setText(marked);
        mark.setVisible(marked != null && !marked.isBlank());
        int count = room.getUnreadCount();
        unread.setText(String.valueOf(count));
        unread.setVisible(count > 0);
        setAccessibleText(spoken());
    }

    /**
     * What a screen reader says of the room: its title, that it has important messages while the sign shows, its mark
     * while it has one, for a direct conversation whether the other person is online, and the unread count while there
     * is one.
     */
    private String spoken() {
        ChatTexts texts = model.getTexts();
        List<String> parts = new ArrayList<>();
        parts.add(room.getTitle() == null ? "" : room.getTitle());
        if (important.getMeaning() != null) {
            parts.add(important.getMeaning());
        }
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
