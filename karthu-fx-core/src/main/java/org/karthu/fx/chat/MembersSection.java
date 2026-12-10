package org.karthu.fx.chat;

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
 * The members section of a room's settings dialog: a row per {@linkplain ChatRoom#getMemberLines() member line}, the
 * person's name, the host's state and a button per action the host offers for the person, and under them a button per
 * {@linkplain ChatRoom#getRoomActions() room action}. It shows while the room has either, and follows the room's lists
 * and the texts through weak listeners while the dialog shows; the dialog holds it, the room never does. Every button
 * calls the host through the view, which asks first for an action that asks, and is disabled while the connection is
 * not there and while the stage of one of the section's actions runs, also in a dialog opened anew meanwhile.
 */
final class MembersSection extends VBox {

    private final ChatView view;
    private final ChatRoom room;
    private final Label label = new Label();
    private final VBox lines = new VBox(4);
    private final FlowPane actions = new FlowPane(8, 8);
    private final Watch watch = new Watch(this::fill);
    /** The section's buttons, which wait together while the stage of one of their actions runs. */
    private final ActionDialogs.Buttons buttons;

    MembersSection(ChatView view, ChatRoom room) {
        super(8);
        this.view = view;
        this.room = room;
        buttons = new ActionDialogs.Buttons(room, "settings");
        getStyleClass().add("chat-settings-members");
        label.getStyleClass().addAll("custom-dialog-header-text", "chat-settings-members-label");
        lines.getStyleClass().add("chat-settings-member-list");
        actions.getStyleClass().add("chat-settings-room-actions");
        actions.managedProperty().bind(actions.visibleProperty());
        managedProperty().bind(visibleProperty());
        getChildren().addAll(label, lines, actions);
        watch.list(room.getMemberLines());
        watch.list(room.getRoomActions());
        watch.values(view.texts().membersTextProperty());
        fill();
    }

    /** Shows the room's member lines and actions as they are now, and the dialog's window takes their size. */
    private void fill() {
        label.setText(view.texts().getMembersText());
        List<HBox> rows = new ArrayList<>();
        for (ChatMemberLine line : room.getMemberLines()) {
            rows.add(row(line));
        }
        lines.getChildren().setAll(rows);
        lines.setVisible(!rows.isEmpty());
        lines.setManaged(!rows.isEmpty());
        List<Button> buttons = new ArrayList<>();
        for (ChatAction action : room.getRoomActions()) {
            buttons.add(button(action, "chat-settings-room-action"));
        }
        actions.getChildren().setAll(buttons);
        actions.setVisible(!buttons.isEmpty());
        setVisible(!rows.isEmpty() || !buttons.isEmpty());
        Window window = getScene() == null ? null : getScene().getWindow();
        if (window != null && window.isShowing()) {
            window.sizeToScene();
        }
    }

    /** A member line's row: the person's name, the host's state, and a button per action at its end. */
    private HBox row(ChatMemberLine line) {
        Label name = new Label();
        name.getStyleClass().add("chat-settings-member-name");
        name.textProperty().bind(line.person().displayNameProperty());
        name.setMinWidth(USE_PREF_SIZE);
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
     * A button of an action, disabled while the connection is not there and while the stage of one of the section's
     * actions runs.
     */
    private Button button(ChatAction action, String styleClass) {
        Button button = new Button(action.text());
        button.getStyleClass().add(styleClass);
        button.setMinWidth(USE_PREF_SIZE);
        button.disableProperty().bind(view.getModel().connectedProperty().not().or(view.waiting(buttons)));
        button.setOnAction(event -> view.run(action, buttons));
        return button;
    }
}
