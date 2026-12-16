package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * A person's picture in the chat: the initials of the display name in a circle of the person's chosen colour, or,
 * without one, of one of the theme's avatar colours, chosen by the person's id; or, for a group, the group symbol in a
 * circle of the accent's tint. A chosen colour fills the circle through its inline style, which no rule of a
 * stylesheet overrides, and the avatar carries {@code chat-avatar-chosen} for it, with {@code :light} while the colour
 * is light, which the stylesheet turns into black initials, white ones else. It follows a new display name and a new
 * colour at once and can show another person later, as a reused card does.
 */
final class Avatar extends StackPane {

    private static final String COLOUR_CLASS = "chat-avatar-";
    private static final String GROUP_CLASS = "chat-avatar-group";
    private static final String CHOSEN_CLASS = "chat-avatar-chosen";
    private static final PseudoClass LIGHT = PseudoClass.getPseudoClass("light");

    private final Circle circle = new Circle();
    private final Label initials = new Label();
    private final FontIcon group = FontIcon.of(BootstrapIcons.PEOPLE_FILL);
    /** Watches the colour of the person shown. */
    private final Watch colourWatch = new Watch(this::showColour);
    /** The person shown, null for none or a group. */
    private ChatPerson person;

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
        this.person = person;
        initials.textProperty().bind(Bindings.createStringBinding(
                () -> ChatFormat.initials(person.getDisplayName()), person.displayNameProperty()));
        colourWatch.values(person.colorProperty());
        showColour();
    }

    /** Fills the circle with the person's chosen colour, or with the automatic one of her id while she chose none. */
    private void showColour() {
        removeColour();
        if (person == null) {
            return;
        }
        Color chosen = person.getColor();
        if (chosen == null) {
            getStyleClass().add(COLOUR_CLASS + ChatFormat.avatarColour(person.getId()));
        } else {
            circle.setStyle("-fx-fill: " + ChatFormat.webColour(chosen) + ";");
            pseudoClassStateChanged(LIGHT, ChatFormat.isLight(chosen));
            getStyleClass().add(CHOSEN_CLASS);
        }
    }

    /** Shows the group symbol. */
    void showGroup() {
        reset();
        getStyleClass().add(GROUP_CLASS);
        group.setVisible(true);
    }

    private void reset() {
        colourWatch.clear();
        person = null;
        initials.textProperty().unbind();
        initials.setText("");
        group.setVisible(false);
        getStyleClass().remove(GROUP_CLASS);
        removeColour();
    }

    /** Takes away the colour of a person: the automatic colour's class, or the chosen colour and its marks. */
    private void removeColour() {
        getStyleClass().removeIf(styleClass -> styleClass.equals(CHOSEN_CLASS)
                || styleClass.startsWith(COLOUR_CLASS) && Character.isDigit(styleClass.charAt(styleClass.length() - 1)));
        circle.setStyle("");
        pseudoClassStateChanged(LIGHT, false);
    }
}
