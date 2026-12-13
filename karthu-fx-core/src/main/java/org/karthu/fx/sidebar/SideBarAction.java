package org.karthu.fx.sidebar;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.MenuItem;
import org.karthu.fx.command.Command;
import org.kordamp.ikonli.Ikon;

import java.util.Objects;

/**
 * An action of a {@link SideBar}: a button in the side bar's stripe below its tabs that runs an action of the
 * application and never becomes the selected tab, such as <i>Lock</i>. Like a {@link SideBarTab}, it is no node
 * itself; the side bar draws it.
 *
 * <p>An action has a {@linkplain #textProperty() text}, the tooltip and accessible text of its button, so that a
 * screen reader names the icon, and an {@linkplain #iconProperty() icon}, an Ikonli icon drawn on the stripe. A click
 * on its button runs what the action was made with: a {@link Runnable}, or a {@link Command} of the application's
 * {@link org.karthu.fx.command.CommandRegistry}. An action made from a command runs it as a bound button does, is
 * disabled while the command is, and its button's tooltip names the command's key after the text, such as <i>Lock
 * (Ctrl+L)</i>, following every change of the key; the command's key is how the keyboard reaches the action, as a
 * tab's key reaches the tab, since the stripe is no stop of the Tab key. An application whose action has a key makes
 * it from that key's command, so that the key and the button run the same.
 *
 * <p>An {@linkplain #visibleProperty() invisible} action has no button and takes no room on the stripe, so that an
 * application offers an action only while it applies; hiding an action leaves its command as it is, which the
 * application disables itself when its key should not run either. Every change of an action shows at once.
 *
 * <p>Like every karthu-fx control, an action is used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class SideBarAction {

    private final StringProperty text = new SimpleStringProperty(this, "text", "");
    private final ObjectProperty<Ikon> icon = new SimpleObjectProperty<>(this, "icon");
    private final BooleanProperty visible = new SimpleBooleanProperty(this, "visible", true);
    /** What a click does; null for an action of a command. */
    private final Runnable action;
    /** The command a click runs; null for an action of a runnable. */
    private final Command command;
    /**
     * A menu item bound to the command and never shown: firing it runs the command unless the command is disabled.
     * The command offers no other public way to run it. Null for an action of a runnable.
     */
    private final MenuItem commandItem;

    /**
     * Creates a visible action that runs a {@link Runnable}: its button has no key and is never disabled.
     *
     * @param text   the tooltip and accessible text of its button; null for none
     * @param icon   the icon of its button, such as one of the Bootstrap icons; null for none
     * @param action what a click on its button does
     * @throws NullPointerException when the action is null
     * @since 1.1.0-RC3
     */
    public SideBarAction(String text, Ikon icon, Runnable action) {
        this.action = Objects.requireNonNull(action, "action");
        this.command = null;
        this.commandItem = null;
        setText(text);
        setIcon(icon);
    }

    /**
     * Creates a visible action that runs a command of the application's registry, as a button bound to the command
     * does: a click runs it unless it is disabled, the button is disabled while the command is, and its tooltip names
     * the command's key.
     *
     * @param text    the tooltip and accessible text of its button; null for none
     * @param icon    the icon of its button, such as one of the Bootstrap icons; null for none
     * @param command the command a click on its button runs
     * @throws NullPointerException  when the command is null
     * @throws IllegalStateException when the command is a fixed one without an action
     * @since 1.1.0-RC3
     */
    public SideBarAction(String text, Ikon icon, Command command) {
        this.command = Objects.requireNonNull(command, "command");
        this.action = null;
        this.commandItem = new MenuItem();
        // Refuses a command without an action, which a click could not run.
        command.bind(commandItem);
        setText(text);
        setIcon(icon);
    }

    /**
     * Returns the command the action runs, whose key its tooltip names.
     *
     * @return the command, null for an action that runs a {@link Runnable}
     * @since 1.1.0-RC3
     */
    public final Command getCommand() {
        return command;
    }

    /**
     * The tooltip and accessible text of the action's button: a short name, such as <i>Lock</i>, in title case. The
     * tooltip of an action made from a command adds the command's key in brackets while it has one, such as <i>Lock
     * (Ctrl+L)</i>; the accessible text stays the text. A change shows at once.
     *
     * @return the text property
     * @since 1.1.0-RC3
     */
    public final StringProperty textProperty() {
        return text;
    }

    /**
     * Returns the tooltip and accessible text of the action's button.
     *
     * @return the text, null for none
     * @since 1.1.0-RC3
     */
    public final String getText() {
        return text.get();
    }

    /**
     * Sets the tooltip and accessible text of the action's button.
     *
     * @param text the text, null for none
     * @since 1.1.0-RC3
     */
    public final void setText(String text) {
        this.text.set(text);
    }

    /**
     * The icon of the action's button: an Ikonli icon, such as one of the Bootstrap icons, drawn and coloured by the
     * theme as a tab's at rest. Null shows a button without an icon, which only its tooltip tells apart.
     *
     * @return the icon property
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Ikon> iconProperty() {
        return icon;
    }

    /**
     * Returns the icon of the action's button.
     *
     * @return the icon, null for none
     * @since 1.1.0-RC3
     */
    public final Ikon getIcon() {
        return icon.get();
    }

    /**
     * Sets the icon of the action's button.
     *
     * @param icon the icon, null for none
     * @since 1.1.0-RC3
     */
    public final void setIcon(Ikon icon) {
        this.icon.set(icon);
    }

    /**
     * Whether the action has a button on the stripe (default true). A hidden action's button leaves the stripe and
     * takes no room; showing it again puts it back in its place among the actions.
     *
     * @return the visible property
     * @since 1.1.0-RC3
     */
    public final BooleanProperty visibleProperty() {
        return visible;
    }

    /**
     * Returns whether the action has a button on the stripe.
     *
     * @return true when the action is visible
     * @since 1.1.0-RC3
     */
    public final boolean isVisible() {
        return visible.get();
    }

    /**
     * Sets whether the action has a button on the stripe.
     *
     * @param visible true to show the action's button
     * @since 1.1.0-RC3
     */
    public final void setVisible(boolean visible) {
        this.visible.set(visible);
    }

    /**
     * Returns a text that names the action by its text, for logs and tests.
     *
     * @return the action's text
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "SideBarAction[" + getText() + "]";
    }

    /** Runs the action, as a click on its button does: the runnable, or the command unless it is disabled. */
    void run() {
        if (commandItem != null) {
            commandItem.fire();
        } else {
            action.run();
        }
    }
}
