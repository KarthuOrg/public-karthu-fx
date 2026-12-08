package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * A person's picture in the chat: the initials of the display name in a circle of one of the theme's avatar colours,
 * chosen by the person's id; or, for a group, the group symbol in a circle of the accent's tint. It follows a new
 * display name at once and can show another person later, as a reused card does.
 */
final class Avatar extends StackPane {

    private static final String COLOUR_CLASS = "chat-avatar-";
    private static final String GROUP_CLASS = "chat-avatar-group";

    private final Circle circle = new Circle();
    private final Label initials = new Label();
    private final FontIcon group = FontIcon.of(BootstrapIcons.PEOPLE_FILL);

    /**
     * An avatar of a fixed size.
     *
     * @param size the circle's diameter in pixels
     */
    Avatar(double size) {
        getStyleClass().add("chat-avatar");
        circle.getStyleClass().add("chat-avatar-circle");
        circle.setRadius(size / 2);
        initials.getStyleClass().add("chat-initials");
        initials.setMinWidth(USE_PREF_SIZE);
        group.getStyleClass().add("chat-avatar-icon");
        group.setVisible(false);
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        getChildren().addAll(circle, initials, group);
    }

    /** Shows a person's initials in the person's colour, or nothing for null. */
    void showPerson(ChatPerson person) {
        reset();
        if (person == null) {
            return;
        }
        initials.textProperty().bind(Bindings.createStringBinding(
                () -> ChatFormat.initials(person.getDisplayName()), person.displayNameProperty()));
        getStyleClass().add(COLOUR_CLASS + ChatFormat.avatarColour(person.getId()));
    }

    /** Shows the group symbol. */
    void showGroup() {
        reset();
        getStyleClass().add(GROUP_CLASS);
        group.setVisible(true);
    }

    private void reset() {
        initials.textProperty().unbind();
        initials.setText("");
        group.setVisible(false);
        getStyleClass().removeIf(styleClass -> styleClass.equals(GROUP_CLASS)
                || styleClass.startsWith(COLOUR_CLASS) && Character.isDigit(styleClass.charAt(styleClass.length() - 1)));
    }
}
