package org.karthu.fx.chat;

import javafx.beans.property.StringProperty;
import javafx.scene.control.Button;
import org.karthu.fx.components.IconButtons;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.Objects;
import java.util.function.Function;

/**
 * An action on a file of the chat, with the icon and the text it shows as an icon button: the chat view's tab
 * <i>Files</i> shows a file's actions so, and an application's own table of files shows the same icons with the same
 * texts through {@link #iconButton(ChatTexts)}, so that both tables look and read alike. The file's card in the
 * conversation shows the actions as buttons with their texts.
 * <pre>{@code
 * Button save = ChatFileAction.SAVE.iconButton(model.getTexts());
 * save.setOnAction(event -> saveFile(row));
 * }</pre>
 *
 * @since 1.1.0-RC3
 */
public enum ChatFileAction {

    /**
     * <i>Save</i> a file that is not saved yet, the icon {@code download}.
     *
     * @since 1.1.0-RC3
     */
    SAVE(BootstrapIcons.DOWNLOAD, "chat-file-save", ChatTexts::saveFileTextProperty),
    /**
     * <i>Open</i> a saved file with the program the system assigns to it, the icon {@code box-arrow-up-right}.
     *
     * @since 1.1.0-RC3
     */
    OPEN(BootstrapIcons.BOX_ARROW_UP_RIGHT, "chat-file-open", ChatTexts::openFileTextProperty),
    /**
     * <i>Show in folder</i>, the saved file selected in the system's file manager, the icon {@code folder2-open}.
     *
     * @since 1.1.0-RC3
     */
    SHOW_IN_FOLDER(BootstrapIcons.FOLDER2_OPEN, "chat-file-show", ChatTexts::showInFolderTextProperty),
    /**
     * <i>Cancel</i> a transfer that waits or moves, the icon {@code x}.
     *
     * @since 1.1.0-RC3
     */
    CANCEL(BootstrapIcons.X, "chat-file-cancel", ChatTexts::cancelTransferTextProperty),
    /**
     * <i>Try again</i> after a transfer failed, the icon {@code arrow-clockwise}.
     *
     * @since 1.1.0-RC3
     */
    RETRY(BootstrapIcons.ARROW_CLOCKWISE, "chat-file-retry", ChatTexts::retryTransferTextProperty);

    private final Ikon icon;
    private final String styleClass;
    private final Function<ChatTexts, StringProperty> text;

    ChatFileAction(Ikon icon, String styleClass, Function<ChatTexts, StringProperty> text) {
        this.icon = icon;
        this.styleClass = styleClass;
        this.text = text;
    }

    /**
     * Returns the action's icon, a Bootstrap icon.
     *
     * @return the icon
     * @since 1.1.0-RC3
     */
    public Ikon getIcon() {
        return icon;
    }

    /**
     * Returns the action's text among the chat's texts, such as {@link ChatTexts#saveFileTextProperty()} for
     * {@link #SAVE}.
     *
     * @param texts the chat's texts, such as the model's
     * @return the property of the action's text
     * @throws NullPointerException if the texts are null
     * @since 1.1.0-RC3
     */
    public StringProperty textProperty(ChatTexts texts) {
        return text.apply(Objects.requireNonNull(texts, "texts"));
    }

    /**
     * Makes a button of the action as the tab <i>Files</i> shows it: the theme's
     * {@linkplain IconButtons#decorate icon button} with the action's icon, its text from the texts as tooltip and
     * accessible text, following them, and the style classes {@code chat-file-icon-action} and the action's own, such
     * as {@code chat-file-save}, which give the icon its size and colour, also in a table of the application's own.
     * The application sets the button's action.
     *
     * @param texts the chat's texts, such as the model's
     * @return a new button
     * @throws NullPointerException if the texts are null
     * @since 1.1.0-RC3
     */
    public Button iconButton(ChatTexts texts) {
        Button button = new Button();
        makeIconButton(button, texts);
        return button;
    }

    /** Makes a button the action's icon button, as {@link #iconButton(ChatTexts)} does. */
    void makeIconButton(Button button, ChatTexts texts) {
        IconButtons.decorate(button, icon, textProperty(texts));
        button.getStyleClass().addAll("chat-file-icon-action", styleClass);
    }

    /** The style class of the action's buttons, with a text and as an icon. */
    String styleClass() {
        return styleClass;
    }
}
