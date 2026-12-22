package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.List;

/**
 * The bubble of who is typing in a group or a direct conversation, at the end of the conversation between the list and the input, laid out like
 * an arriving message on the others' side: the avatars of the first three writers, overlapping, in the library's look
 * and the people's colours, a bubble of three pulsing dots, and the text, <i>Anna is typing</i>, which is also what a
 * screen reader hears. It shows while it has writers and takes no room while it has none.
 */
final class TypingBubble extends HBox {

    /** The diameter of a writer's avatar. */
    static final double AVATAR_SIZE = 22;
    /** The most writers whose avatars show. */
    static final int MOST_AVATARS = 3;

    private final List<Avatar> avatars = new ArrayList<>();
    private final Label text = new Label();

    TypingBubble(TypingDots dots) {
        getStyleClass().add("chat-typing");
        setAlignment(Pos.CENTER_LEFT);
        HBox avatarRow = new HBox();
        avatarRow.getStyleClass().add("chat-typing-avatars");
        avatarRow.setAlignment(Pos.CENTER_LEFT);
        avatarRow.setMinWidth(USE_PREF_SIZE);
        for (int i = 0; i < MOST_AVATARS; i++) {
            Avatar avatar = new Avatar(AVATAR_SIZE);
            avatar.getStyleClass().add("chat-typing-avatar");
            avatar.managedProperty().bind(avatar.visibleProperty());
            avatars.add(avatar);
        }
        avatarRow.getChildren().setAll(avatars);
        StackPane bubble = new StackPane(dots);
        bubble.getStyleClass().add("chat-typing-bubble");
        bubble.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        text.getStyleClass().add("chat-typing-text");
        getChildren().addAll(avatarRow, bubble, text);
        setAccessibleRole(AccessibleRole.TEXT);
        managedProperty().bind(visibleProperty());
        show(List.of(), null);
    }

    /** Shows the writers' avatars, the first three, and what the bubble says; hides it for no writers. */
    void show(List<ChatPerson> writers, String said) {
        for (int i = 0; i < MOST_AVATARS; i++) {
            Avatar avatar = avatars.get(i);
            avatar.showPerson(i < writers.size() ? writers.get(i) : null);
            avatar.setVisible(i < writers.size());
        }
        text.setText(said);
        setAccessibleText(writers.isEmpty() ? null : said);
        setVisible(!writers.isEmpty());
    }
}
