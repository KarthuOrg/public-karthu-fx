package org.karthu.fx.components;

import javafx.beans.value.ObservableValue;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Objects;

/**
 * The theme's icon button: a {@link Button} that shows an icon in place of a text, for an action that recurs in a
 * place too narrow for its words, such as the actions in a row of a table. The action's text stays the button's
 * tooltip, which tells the pointer what the icon does, and its accessible text, which a screen reader reads.
 * <pre>{@code
 * Button open = IconButtons.decorate(new Button(), BootstrapIcons.BOX_ARROW_UP_RIGHT, openText);
 * open.setOnAction(event -> openFile(file));
 * }</pre>
 *
 * <p>The button carries the style class {@code icon-button}: transparent, the hover colour under the pointer, half
 * opaque while disabled. Its icon is a Bootstrap icon of the application's choice, an {@code ikonli-font-icon} that a
 * style class of the application's own on the button sizes and colours.
 *
 * @since 1.1.0-RC3
 */
public final class IconButtons {

    private IconButtons() {
    }

    /**
     * Makes a button the theme's icon button: the style class {@code icon-button}, the icon as its graphic, and a
     * tooltip and an accessible text bound to the action's text, so that both follow a change of it. The button keeps
     * its own style classes, its action, its place in the tab order and a text of its own, which most icon buttons
     * leave empty and a few show beside the icon for a moment, such as a countdown.
     *
     * @param button the button to make an icon button
     * @param icon   the icon, such as {@code BootstrapIcons.DOWNLOAD}
     * @param text   the action's text, such as <i>Save</i>, which the tooltip and the accessible text follow
     * @return the button given
     * @throws NullPointerException if the button, the icon or the text is null
     * @since 1.1.0-RC3
     */
    public static Button decorate(Button button, Ikon icon, ObservableValue<String> text) {
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(text, "text");
        button.getStyleClass().add("icon-button");
        button.setGraphic(FontIcon.of(icon));
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(text);
        button.setTooltip(tooltip);
        button.accessibleTextProperty().bind(text);
        return button;
    }
}
