package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The strip of the files the reader attached to the open room's draft, inside the input above its text: they wait
 * there until the reader sends, and go out after the text ({@link ChatInput}). It shows while a file is attached and
 * takes no room otherwise: a head of the paperclip icon and the title, <i>1 file to send</i> or <i>3 files to send</i>,
 * over a tile per file ({@link AttachedTile}) in a flow that wraps, each with its × that takes the file back.
 *
 * <p>Every way of attaching adds its files through {@link #add(Collection)}, in the order attached, a file attached
 * already skipped without a note. The input puts a room's files in with {@link #setAll(Collection)} when it shows the
 * room's draft, and reads them for the draft and for the send through {@link #files()}.
 */
final class AttachmentStrip extends VBox {

    /** The space between two tiles, across and down, as in a group's card. */
    private static final double TILE_GAP = 6;

    private final ChatTexts texts;
    private final ObservableList<Path> files = FXCollections.observableArrayList();
    private final Label title = new Label();
    private final FlowPane tiles = new FlowPane(TILE_GAP, TILE_GAP);
    /** The tiles of the files the strip shows, each made once while its file stays. */
    private final Map<Path, AttachedTile> madeTiles = new HashMap<>();

    AttachmentStrip(ChatTexts texts) {
        this.texts = texts;
        getStyleClass().add("chat-attachments");
        FontIcon icon = FontIcon.of(BootstrapIcons.PAPERCLIP);
        icon.getStyleClass().add("chat-attachments-icon");
        title.getStyleClass().add("chat-attachments-title");
        title.setMinWidth(0);
        title.textProperty().bind(Bindings.createStringBinding(() -> files.size() == 1 ? texts.getAttachedFileText()
                        : ChatFormat.fill(texts.getAttachedFilesText(), files.size()),
                files, texts.attachedFileTextProperty(), texts.attachedFilesTextProperty()));
        HBox head = new HBox(icon, title);
        head.getStyleClass().add("chat-attachments-head");
        head.setAlignment(Pos.CENTER_LEFT);
        tiles.getStyleClass().add("chat-attachments-tiles");
        getChildren().addAll(head, tiles);
        visibleProperty().bind(Bindings.isNotEmpty(files));
        managedProperty().bind(visibleProperty());
        files.addListener((ListChangeListener<Path>) change -> showTiles());
    }

    /** The attached files, in the order attached: the list the strip shows, which the input reads and changes. */
    ObservableList<Path> files() {
        return files;
    }

    /** Attaches files after those attached already, in their order, each once: a file attached already is skipped. */
    void add(Collection<Path> added) {
        List<Path> fresh = new ArrayList<>();
        for (Path file : added) {
            if (!files.contains(file) && !fresh.contains(file)) {
                fresh.add(file);
            }
        }
        files.addAll(fresh);
    }

    /** Shows the attached files of a room's draft in place of those shown. */
    void setAll(Collection<Path> attached) {
        files.setAll(attached);
    }

    /** Shows a tile per attached file, in their order, reusing the tile of a file that stays. */
    private void showTiles() {
        madeTiles.keySet().retainAll(files);
        List<Node> shown = new ArrayList<>();
        for (Path file : files) {
            shown.add(madeTiles.computeIfAbsent(file, made -> new AttachedTile(made, texts, files::remove)));
        }
        tiles.getChildren().setAll(shown);
    }
}
