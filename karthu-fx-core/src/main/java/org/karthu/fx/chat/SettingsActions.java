package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

/**
 * The actions of a room's settings dialog, in two groups after the save setting: the members
 * ({@code chat-settings-members}), a row per {@linkplain ChatRoom#getMemberLines() member line} under the heading
 * <i>Members</i>, the person's name, the host's state and a button per action the host offers for the person; and the
 * room ({@code chat-settings-room}), a button per {@linkplain ChatRoom#getRoomActions() room action} under the heading
 * <i>Room</i>. Each group shows while it has something, and both follow the room's lists and the texts through weak
 * listeners while the dialog shows; the settings hold the groups while it shows, the room never does.
 *
 * <p>Every button calls the host through the view, which asks first for an action that asks. It is disabled while the
 * connection is not there, and every button of both groups while the stage of one of their actions runs, also in a
 * dialog opened anew meanwhile. The actions apply at once: the dialog's <i>Cancel</i> takes none of them back.
 */
final class SettingsActions {

    /** The space between a group and what stands above it. */
    private static final double GAP = 10;

    private final ChatView view;
    private final ChatRoom room;
    /** Whether the save setting stands above the groups. */
    private final boolean afterSaveSetting;
    /** Learns each time the groups showed the room's lists anew. */
    private final Runnable refilled;
    private final VBox members = new VBox(8);
    private final VBox memberList = new VBox(4);
    private final VBox roomGroup = new VBox(8);
    private final FlowPane roomActions = new FlowPane(8, 8);
    private final Watch watch = new Watch(this::fill);
    /** The place of the buttons of both groups, which wait together while the stage of one of their actions runs. */
    private final ActionDialogs.ActionPlace place;

    /**
     * The groups of a room's actions, showing them as they are now and following them.
     *
     * @param view             the view whose dialog shows them
     * @param room             the room
     * @param afterSaveSetting whether the save setting stands above the groups
     * @param refilled         learns each time the groups showed the room's lists anew
     */
    SettingsActions(ChatView view, ChatRoom room, boolean afterSaveSetting, Runnable refilled) {
        this.view = view;
        this.room = room;
        this.afterSaveSetting = afterSaveSetting;
        this.refilled = refilled;
        place = new ActionDialogs.ActionPlace(room, ActionDialogs.Place.SETTINGS);
        ChatTexts texts = view.texts();
        members.getStyleClass().add("chat-settings-members");
        members.managedProperty().bind(members.visibleProperty());
        memberList.getStyleClass().add("chat-settings-member-list");
        members.getChildren().addAll(heading("chat-settings-members-label", texts.membersTextProperty()), memberList);
        roomGroup.getStyleClass().add("chat-settings-room");
        roomGroup.managedProperty().bind(roomGroup.visibleProperty());
        roomActions.getStyleClass().add("chat-settings-room-actions");
        roomGroup.getChildren().addAll(heading("chat-settings-room-label", texts.roomActionsTextProperty()),
                roomActions);
        watch.list(room.getMemberLines());
        watch.list(room.getRoomActions());
        fill();
    }

    /** The group of the members. */
    VBox members() {
        return members;
    }

    /** The group of the room's actions. */
    VBox roomGroup() {
        return roomGroup;
    }

    /** Shows the room's member lines and actions as they are now, and the dialog's window takes their size. */
    private void fill() {
        List<HBox> rows = new ArrayList<>();
        for (ChatMemberLine line : room.getMemberLines()) {
            rows.add(row(line));
        }
        memberList.getChildren().setAll(rows);
        members.setVisible(!rows.isEmpty());
        VBox.setMargin(members, new Insets(afterSaveSetting ? GAP : 0, 0, 0, 0));
        List<Button> actionButtons = new ArrayList<>();
        for (ChatAction action : room.getRoomActions()) {
            actionButtons.add(button(action, "chat-settings-room-action"));
        }
        roomActions.getChildren().setAll(actionButtons);
        roomGroup.setVisible(!actionButtons.isEmpty());
        VBox.setMargin(roomGroup, new Insets(afterSaveSetting || !rows.isEmpty() ? GAP : 0, 0, 0, 0));
        Window window = members.getScene() == null ? null : members.getScene().getWindow();
        if (window != null && window.isShowing()) {
            window.sizeToScene();
        }
        refilled.run();
    }

    /** A member line's row: the person's name, the host's state, and a button per action at its end. */
    private HBox row(ChatMemberLine line) {
        Label name = new Label();
        name.getStyleClass().add("chat-settings-member-name");
        name.textProperty().bind(line.person().displayNameProperty());
        name.setMinWidth(Region.USE_PREF_SIZE);
        Label state = new Label(line.state());
        state.getStyleClass().add("chat-settings-member-state");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox row = new HBox(8, name, state, gap);
        row.getStyleClass().add("chat-settings-member");
        row.setAlignment(Pos.CENTER_LEFT);
        for (ChatAction action : line.actions()) {
            row.getChildren().add(button(action, "chat-settings-member-action"));
        }
        return row;
    }

    /**
     * A button of an action, disabled while the connection is not there and while the stage of one of the groups'
     * actions runs.
     */
    private Button button(ChatAction action, String styleClass) {
        Button button = view.actionButton(action, place);
        button.getStyleClass().add(styleClass);
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    /** A group's heading, in the look of a custom dialog's header text, following its text. */
    private static Label heading(String styleClass, ObservableValue<String> text) {
        Label heading = new Label();
        heading.getStyleClass().addAll("custom-dialog-header-text", styleClass);
        heading.textProperty().bind(text);
        return heading;
    }
}
