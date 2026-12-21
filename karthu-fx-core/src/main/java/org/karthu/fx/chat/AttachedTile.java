package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URLConnection;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * The tile of a file the reader attached to the input, in the strip above the text ({@link AttachmentStrip}), in the
 * look of a group's tile ({@link FileTile}), so that the reader sees the file as it will show once sent: one width, the
 * icon of the file's type as a file's card chooses it ({@link FileCard#icon(String, String)}), the type guessed from
 * the file's name; under it the name shortened in the middle with its extension kept, the full name in the tile's
 * tooltip; and on the tile's top right corner the × that takes the file back. It shows no bar and no mark and offers
 * none of a file's actions: the file is no message yet.
 */
final class AttachedTile extends VBox {

    private final Path file;
    private final Button remove = new Button();

    /**
     * Makes the tile of an attached file.
     *
     * @param file     the attached file
     * @param texts    the texts of the ×'s tooltip
     * @param takeBack takes the file back, given the file: the ×
     */
    AttachedTile(Path file, ChatTexts texts, Consumer<Path> takeBack) {
        this.file = file;
        getStyleClass().add("chat-file-tile");
        setAlignment(Pos.TOP_CENTER);
        String fileName = name(file);
        FontIcon icon = FontIcon.of(FileCard.icon(URLConnection.guessContentTypeFromName(fileName), fileName));
        icon.getStyleClass().add("chat-file-tile-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("chat-file-tile-icon-box");
        Label name = new Label(FileTile.shortName(fileName));
        name.getStyleClass().add("chat-file-tile-name");
        name.setMinWidth(0);
        name.setMaxWidth(Double.MAX_VALUE);
        name.setAlignment(Pos.CENTER);
        name.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        Tooltip tooltip = new Tooltip(fileName);
        name.setTooltip(tooltip);
        Tooltip.install(this, tooltip);
        ChatFx.iconButton(remove, "chat-file-tile-remove", BootstrapIcons.X, texts.removeAttachedTextProperty());
        remove.setOnAction(event -> takeBack.accept(file));
        // On the tile's corner, over its icon's row: laid out by the tile, not in its column.
        remove.setManaged(false);
        getChildren().addAll(iconBox, name, remove);
    }

    /** The attached file the tile shows. */
    Path file() {
        return file;
    }

    /** Lays out the column, and the × on the tile's top right corner. */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        double width = snapSizeX(remove.prefWidth(-1));
        double height = snapSizeY(remove.prefHeight(-1));
        remove.resizeRelocate(getWidth() - snappedRightInset() - width, snappedTopInset(), width, height);
    }

    /** The last part of a path, the whole path for one without. */
    static String name(Path path) {
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }
}
