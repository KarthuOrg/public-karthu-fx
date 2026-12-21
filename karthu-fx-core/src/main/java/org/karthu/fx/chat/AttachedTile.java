package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URLConnection;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The tile of a file the reader attached to the input, in the strip above the text ({@link AttachmentStrip}), in the
 * look of a group's tile ({@link FileTile}), so that the reader sees the file as it will show once sent: one width, the
 * icon of the file's type as a file's card chooses it ({@link FileCard#icon(String, String)}), the type guessed from
 * the file's name, or for an image, by its type or its ending, a thumbnail scaled from the file, which loads in the
 * background and takes the icon's place once it is there, the icon staying for a file that cannot be read as an image;
 * under it the name shortened in the middle with its extension kept, the full name in the tile's tooltip; and on the
 * tile's top right corner the × that takes the file back. It shows no bar and no mark and offers none of a file's
 * actions: the file is no message yet. Unlike a group's tile it is in the tab order, named by its file's name, and
 * Delete or Backspace takes its file back while it has the focus.
 */
final class AttachedTile extends VBox {

    /** The width of an image's thumbnail at most, its box's in the strip. */
    private static final double THUMBNAIL_WIDTH = 72;
    /** The height of an image's thumbnail at most, its box's in the strip. */
    private static final double THUMBNAIL_HEIGHT = 48;
    /** The endings of the images JavaFX reads, for a name whose type the platform does not know. */
    private static final List<String> IMAGE_ENDINGS = List.of(".png", ".jpg", ".jpeg", ".gif", ".bmp");

    private final Path file;
    private final Button remove = new Button();

    /**
     * Makes the tile of an attached file.
     *
     * @param file            the attached file
     * @param texts           the texts of the ×'s tooltip
     * @param takeBack        takes the file back, given the file: the ×
     * @param takeBackFocused takes the file back while its tile has the focus, given the file: Delete or Backspace
     */
    AttachedTile(Path file, ChatTexts texts, Consumer<Path> takeBack, Consumer<Path> takeBackFocused) {
        this.file = file;
        getStyleClass().add("chat-file-tile");
        setAlignment(Pos.TOP_CENTER);
        String fileName = name(file);
        setFocusTraversable(true);
        setAccessibleText(fileName);
        addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if ((event.getCode() == KeyCode.DELETE || event.getCode() == KeyCode.BACK_SPACE) && !event.isShiftDown()
                    && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown()) {
                event.consume();
                takeBackFocused.accept(file);
            }
        });
        String type = URLConnection.guessContentTypeFromName(fileName);
        FontIcon icon = FontIcon.of(FileCard.icon(type, fileName));
        icon.getStyleClass().add("chat-file-tile-icon");
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("chat-file-tile-icon-box");
        if (image(type, fileName)) {
            iconBox.getChildren().add(thumbnail(file, icon));
        }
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

    /** Whether a file is an image by its type, guessed from its name, or by its ending. */
    private static boolean image(String type, String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        return type != null && type.startsWith("image/") || IMAGE_ENDINGS.stream().anyMatch(name::endsWith);
    }

    /**
     * The thumbnail of an image file, scaled from the file in the background, which shows in the icon's place once it
     * is loaded; while it loads, and for a file that cannot be read as an image, the icon stays.
     */
    private static ImageView thumbnail(Path file, Node icon) {
        // Read at twice the size it shows, so that it stays sharp on a screen of double density.
        Image image = new Image(file.toUri().toString(), 2 * THUMBNAIL_WIDTH, 2 * THUMBNAIL_HEIGHT, true, true, true);
        ImageView thumbnail = new ImageView(image);
        thumbnail.getStyleClass().add("chat-file-tile-thumbnail");
        thumbnail.setFitWidth(THUMBNAIL_WIDTH);
        thumbnail.setFitHeight(THUMBNAIL_HEIGHT);
        thumbnail.setPreserveRatio(true);
        thumbnail.setSmooth(true);
        thumbnail.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> image.getProgress() >= 1 && !image.isError(), image.progressProperty(), image.errorProperty()));
        icon.visibleProperty().bind(thumbnail.visibleProperty().not());
        return thumbnail;
    }

    /** The last part of a path, the whole path for one without. */
    static String name(Path path) {
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }
}
