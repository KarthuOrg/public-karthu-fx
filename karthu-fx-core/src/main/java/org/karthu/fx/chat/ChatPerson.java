package org.karthu.fx.chat;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.paint.Color;

import java.util.Objects;

/**
 * A person of the chat: the reader ({@link ChatModel#meProperty()}), a member of a room
 * ({@link ChatRoom#getMembers()}) or the author of a message ({@link ChatMessage#getAuthor()}). The host creates one
 * object per person and hands the same object to every place the person appears, so that a change of a name or of the
 * presence shows everywhere at once.
 *
 * <p>A person has a fixed {@linkplain #getId() id}, a {@linkplain #displayNameProperty() display name}, the short name
 * the chat shows on cards and in headers, a {@linkplain #fullNameProperty() full name}, shown with the id in the
 * tooltip of the display name so that two people with similar display names stay apart, and whether the person is
 * {@linkplain #onlineProperty() online}. The components show a person as an avatar: the initials of the display name in
 * a circle of the person's {@linkplain #colorProperty() chosen colour}, or, without one, of a colour they derive from
 * the id, so that a person keeps their colour everywhere and in every session.
 *
 * <p>Like every model object of the chat, a person is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class ChatPerson {

    private final String id;
    private final StringProperty displayName = new SimpleStringProperty(this, "displayName");
    private final StringProperty fullName = new SimpleStringProperty(this, "fullName");
    private final BooleanProperty online = new SimpleBooleanProperty(this, "online", false);
    private final ObjectProperty<Color> color = new SimpleObjectProperty<>(this, "color");

    /**
     * Creates a person who is offline.
     *
     * @param id          the person's id, fixed, such as the person name of the host's backend; shown in the tooltip
     *                    of the display name and the source of the avatar's colour
     * @param displayName the short name the chat shows, such as <i>Anna</i>; null for none
     * @param fullName    the full name, such as <i>Anna Keller</i>; null for none
     * @throws NullPointerException     when the id is null
     * @throws IllegalArgumentException when the id is blank
     * @since 1.1.0-RC3
     */
    public ChatPerson(String id, String displayName, String fullName) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("the id of a chat person is blank");
        }
        this.id = id;
        setDisplayName(displayName);
        setFullName(fullName);
    }

    /**
     * Returns the person's id, which never changes. The components tell the reader's own messages by it, and derive
     * the colour of the person's avatar from it.
     *
     * @return the id
     * @since 1.1.0-RC3
     */
    public final String getId() {
        return id;
    }

    /**
     * The short name the chat shows on the person's cards, in headers and in the list, such as <i>Anna</i>. The
     * avatar shows its initials. A change shows at once.
     *
     * @return the display name property
     * @since 1.1.0-RC3
     */
    public final StringProperty displayNameProperty() {
        return displayName;
    }

    /**
     * Returns the display name.
     *
     * @return the display name, null for none
     * @since 1.1.0-RC3
     */
    public final String getDisplayName() {
        return displayName.get();
    }

    /**
     * Sets the display name.
     *
     * @param displayName the display name, null for none
     * @since 1.1.0-RC3
     */
    public final void setDisplayName(String displayName) {
        this.displayName.set(displayName);
    }

    /**
     * The person's full name, such as <i>Anna Keller</i>, shown with the id in the tooltip of the display name; without
     * one, null or blank, the tooltip shows the id alone. A change shows at once.
     *
     * @return the full name property
     * @since 1.1.0-RC3
     */
    public final StringProperty fullNameProperty() {
        return fullName;
    }

    /**
     * Returns the full name.
     *
     * @return the full name, null for none
     * @since 1.1.0-RC3
     */
    public final String getFullName() {
        return fullName.get();
    }

    /**
     * Sets the full name.
     *
     * @param fullName the full name, null for none
     * @since 1.1.0-RC3
     */
    public final void setFullName(String fullName) {
        this.fullName.set(fullName);
    }

    /**
     * Whether the person is online, false by default, as the host's backend reports it: a person who hides is
     * offline. A direct conversation's header and the avatars that carry a presence dot follow it at once.
     *
     * @return the online property
     * @since 1.1.0-RC3
     */
    public final BooleanProperty onlineProperty() {
        return online;
    }

    /**
     * Returns whether the person is online.
     *
     * @return true while the person is online
     * @since 1.1.0-RC3
     */
    public final boolean isOnline() {
        return online.get();
    }

    /**
     * Sets whether the person is online.
     *
     * @param online true while the person is online
     * @since 1.1.0-RC3
     */
    public final void setOnline(boolean online) {
        this.online.set(online);
    }

    /**
     * The colour the person chose for her circle, null by default for the automatic colour, one of the theme's avatar
     * colours that the components derive from the id. A chosen colour fills every circle of the person, in the list's
     * rows, beside her messages, in a conversation's header and in the reader's bar, the same in the light and the dark
     * appearance; it shows opaque, without its opacity. The initials on it are black on a light colour and white on a
     * dark one, whichever reads better by the colour's relative luminance. A change, or null for the automatic colour
     * again, shows at once in every circle of the person.
     *
     * @return the colour property
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Color> colorProperty() {
        return color;
    }

    /**
     * Returns the colour the person chose for her circle.
     *
     * @return the colour, null for the automatic colour
     * @since 1.1.0-RC3
     */
    public final Color getColor() {
        return color.get();
    }

    /**
     * Sets the colour the person chose for her circle.
     *
     * @param color the colour, null for the automatic colour
     * @since 1.1.0-RC3
     */
    public final void setColor(Color color) {
        this.color.set(color);
    }

    /**
     * Returns a text that names the person by id and display name, for logs and tests.
     *
     * @return the person's id and display name
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatPerson[" + id + ", " + getDisplayName() + "]";
    }
}
