package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The open room's notice in the place of the input: the host's text and a button per action the host offers, such as
 * <i>Accept</i> and <i>Decline</i>, each calling the host. The view shows it while the open room has a notice on the
 * tab <i>Chat</i>, and hides the input meanwhile. The buttons are disabled while the connection is not there, as the
 * input is, and while the stage of one of them runs, also those of a notice the host sets meanwhile; the model holds
 * their bindings weakly.
 */
final class RoomNotice extends VBox {

    private final ChatView view;
    private final Label text = new Label();
    private final HBox actions = new HBox();
    private ChatRoom room;

    RoomNotice(ChatView view) {
        this.view = view;
        getStyleClass().add("chat-room-notice");
        setAlignment(Pos.CENTER);
        text.getStyleClass().add("chat-room-notice-text");
        text.setWrapText(true);
        actions.getStyleClass().add("chat-room-notice-actions");
        actions.setAlignment(Pos.CENTER);
        actions.managedProperty().bind(actions.visibleProperty());
        getChildren().addAll(text, actions);
        setVisible(false);
        managedProperty().bind(visibleProperty());
    }

    /** Shows another room's notice, or none. */
    void show(ChatRoom room) {
        this.room = room;
        fill();
    }

    /** Whether the room shown has a notice. */
    boolean hasNotice() {
        return room != null && room.getNotice() != null;
    }

    /** Shows the room's notice as it is now: its text and a button per action. */
    void fill() {
        ChatNotice notice = room == null ? null : room.getNotice();
        text.setText(notice == null ? null : notice.text());
        List<Button> buttons = new ArrayList<>();
        if (notice != null) {
            ActionDialogs.Buttons set = new ActionDialogs.Buttons(room, "notice");
            for (ChatAction action : notice.actions()) {
                Button button = new Button(action.text());
                button.getStyleClass().add("chat-room-notice-action");
                button.disableProperty().bind(view.getModel().connectedProperty().not().or(view.waiting(set)));
                button.setOnAction(event -> view.run(action, set));
                buttons.add(button);
            }
        }
        actions.getChildren().setAll(buttons);
        actions.setVisible(!buttons.isEmpty());
    }
}
