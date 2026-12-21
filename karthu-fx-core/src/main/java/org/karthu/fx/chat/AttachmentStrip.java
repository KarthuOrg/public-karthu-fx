package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ObservableIntegerValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The strip of the files the reader attached to the open room's draft, inside the input above its text: they wait
 * there until the reader sends, and go out after the text ({@link ChatInput}). It shows while a file is attached and
 * takes no room otherwise: a head of the paperclip icon, the title, <i>1 file to send</i> or <i>3 files to send</i>, and
 * <i>Remove all</i>, over a tile per file ({@link AttachedTile}) in a flow that wraps, each with its × that takes the
 * file back. The tiles are in the tab order: Delete or Backspace takes back the file whose tile has the focus, which
 * goes to the next tile, else to the one before, else to the input's text area.
 *
 * <p>Many files show by the rules of a group's card ({@link GroupCard}): up to the view's tile limit a tile per file,
 * above it, a limit below 0 counting as 0, the head and the link <i>Show all 22 files</i>, which unfolds the tiles in
 * a scroll area of at most three rows, and <i>Show fewer</i>, which folds them again. The strip folds again once its
 * files went or were all taken back.
 *
 * <p>Every way of attaching adds its files through {@link #add(Collection)}, in the order attached, a file attached
 * already skipped without a note. The input puts a room's files in with {@link #setAll(Collection, boolean)} when it
 * shows the room's draft, reads them for the draft and for the send through {@link #files()} and
 * {@link #isUnfolded()}, and lets the sent files go through {@link #sent(Collection)}. Every way of taking files back,
 * the ×, <i>Remove all</i>, Delete or Backspace and the input's Escape ({@link #takeBackAll()}), tells the input which
 * files the reader took back, so that it deletes the files of pasted images among them; a room's files put in their
 * place, or sent, are not taken back.
 */
final class AttachmentStrip extends VBox {

    /** The space between two tiles, across and down, as in a group's card. */
    private static final double TILE_GAP = 6;
    /** The rows of tiles an unfolded summary shows at most, as a group's card. */
    private static final int MOST_ROWS = 3;

    private final ChatTexts texts;
    /** Up to how many files the strip shows a tile per file, the view's tile limit of a group's card. */
    private final ObservableIntegerValue tileLimit;
    private final ObservableList<Path> files = FXCollections.observableArrayList();
    private final Label title = new Label();
    private final HBox head;
    private final FlowPane tiles = new FlowPane(TILE_GAP, TILE_GAP);
    /** <i>Remove all</i> at the head's end. */
    private final Hyperlink removeAll = new Hyperlink();
    /** Gives the input's text area the focus, where it goes once the strip has no tile for it. */
    private final Runnable focusText;
    /** Takes the files the reader took back, in their order, once they left the strip. */
    private final Consumer<List<Path>> takenBack;
    /** <i>Show all 7 files</i> above the tile limit, <i>Show fewer</i> while unfolded. */
    private final Hyperlink toggle = new Hyperlink();
    /** The tiles of an unfolded summary. */
    private final ScrollPane scroll = new TileArea();
    private final BooleanProperty unfolded = new SimpleBooleanProperty(this, "unfolded");
    /** The tiles of the files the strip shows, each made once while its file stays. */
    private final Map<Path, AttachedTile> madeTiles = new HashMap<>();

    /**
     * Makes the strip of the input's attached files.
     *
     * @param texts     the texts of the head, the tiles and the link
     * @param tileLimit the view's tile limit of a group's card
     * @param focusText gives the input's text area the focus
     * @param takenBack takes the files the reader took back, in their order, once they left the strip
     */
    AttachmentStrip(ChatTexts texts, ObservableIntegerValue tileLimit, Runnable focusText,
                    Consumer<List<Path>> takenBack) {
        this.texts = texts;
        this.tileLimit = tileLimit;
        this.focusText = focusText;
        this.takenBack = takenBack;
        getStyleClass().add("chat-attachments");
        FontIcon icon = FontIcon.of(BootstrapIcons.PAPERCLIP);
        icon.getStyleClass().add("chat-attachments-icon");
        title.getStyleClass().add("chat-attachments-title");
        title.setMinWidth(0);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.textProperty().bind(Bindings.createStringBinding(() -> files.size() == 1 ? texts.getAttachedFileText()
                        : ChatFormat.fill(texts.getAttachedFilesText(), files.size()),
                files, texts.attachedFileTextProperty(), texts.attachedFilesTextProperty()));
        removeAll.getStyleClass().add("chat-attachments-remove-all");
        removeAll.textProperty().bind(texts.removeAllAttachedTextProperty());
        // Out of the tab order: Escape in the text area does the same.
        removeAll.setFocusTraversable(false);
        removeAll.setOnAction(event -> {
            removeAll.setVisited(false);
            takeBackAll();
            focusText.run();
        });
        head = new HBox(icon, title, removeAll);
        head.getStyleClass().add("chat-attachments-head");
        head.setAlignment(Pos.CENTER_LEFT);
        tiles.getStyleClass().add("chat-attachments-tiles");
        toggle.getStyleClass().add("chat-attachments-toggle");
        toggle.textProperty().bind(Bindings.createStringBinding(() -> unfolded.get()
                        ? texts.getFileGroupShowFewerText()
                        : ChatFormat.fill(texts.getFileGroupShowAllText(), files.size()),
                unfolded, files, texts.fileGroupShowAllTextProperty(), texts.fileGroupShowFewerTextProperty()));
        toggle.setOnAction(event -> {
            toggle.setVisited(false);
            unfolded.set(!unfolded.get());
        });
        scroll.getStyleClass().add("chat-attachments-scroll");
        scroll.setFocusTraversable(false);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        getChildren().addAll(head, tiles);
        visibleProperty().bind(Bindings.isNotEmpty(files));
        managedProperty().bind(visibleProperty());
        files.addListener((ListChangeListener<Path>) change -> {
            if (files.isEmpty()) {
                unfolded.set(false);
            }
            showTiles();
            arrange();
        });
        tileLimit.addListener((limit, was, is) -> arrange());
        unfolded.addListener((property, was, is) -> arrange());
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

    /** Shows the attached files of a room's draft in place of those shown, unfolded or not as the draft was. */
    void setAll(Collection<Path> attached, boolean unfold) {
        files.setAll(attached);
        unfolded.set(unfold && !attached.isEmpty());
    }

    /** Lets the files that were sent go and folds the strip, as it is once its files went. */
    void sent(Collection<Path> sent) {
        files.removeAll(sent);
        unfolded.set(false);
    }

    /** Takes every attached file back: <i>Remove all</i>, and Escape in the input's text area. */
    void takeBackAll() {
        takeBack(List.copyOf(files));
    }

    /** Whether the reader unfolded the tiles of more files than the tile limit. */
    boolean isUnfolded() {
        return unfolded.get();
    }

    /**
     * Shows the head, and a tile per file up to the tile limit; above it the link, under the tiles in the scroll area
     * while unfolded. A limit below 0 counts as 0.
     */
    private void arrange() {
        boolean summary = files.size() > Math.max(0, tileLimit.get());
        boolean open = summary && unfolded.get();
        scroll.setContent(open ? tiles : null);
        List<Node> parts = !summary ? List.of(head, tiles)
                : open ? List.of(head, scroll, toggle)
                : List.of(head, toggle);
        if (!getChildren().equals(parts)) {
            getChildren().setAll(parts);
        }
    }

    /**
     * Takes back the file of the tile with the focus and gives the focus to the next tile, else to the one before, else
     * to the text area.
     */
    private void takeBackFocused(Path file) {
        int index = files.indexOf(file);
        if (index < 0) {
            return;
        }
        takeBack(List.of(file));
        AttachedTile next = files.isEmpty() ? null : madeTiles.get(files.get(Math.min(index, files.size() - 1)));
        if (next != null) {
            next.requestFocus();
        } else {
            focusText.run();
        }
    }

    /** Takes files back, which leave the strip, and tells the input which. */
    private void takeBack(List<Path> back) {
        files.removeAll(back);
        takenBack.accept(back);
    }

    /** Shows a tile per attached file, in their order, reusing the tile of a file that stays. */
    private void showTiles() {
        madeTiles.keySet().retainAll(files);
        List<Node> shown = new ArrayList<>();
        for (Path file : files) {
            shown.add(madeTiles.computeIfAbsent(file,
                    made -> new AttachedTile(made, texts, back -> takeBack(List.of(back)), this::takeBackFocused)));
        }
        tiles.getChildren().setAll(shown);
    }

    /**
     * The scroll area of an unfolded summary: as high as its tiles, at most three rows of them, given the width it has,
     * as the tiles wrap in it.
     */
    private final class TileArea extends ScrollPane {

        @Override
        public Orientation getContentBias() {
            return Orientation.HORIZONTAL;
        }

        @Override
        protected double computePrefHeight(double width) {
            Insets insets = getInsets();
            double inner = width < 0 ? -1 : Math.max(0, width - insets.getLeft() - insets.getRight());
            double tile = tiles.getChildren().isEmpty() ? 0 : tiles.getChildren().getFirst().prefHeight(-1);
            double most = MOST_ROWS * tile + (MOST_ROWS - 1) * TILE_GAP + tiles.snappedTopInset()
                    + tiles.snappedBottomInset();
            return insets.getTop() + Math.min(tiles.prefHeight(inner), most) + insets.getBottom();
        }

        @Override
        protected double computeMinHeight(double width) {
            return computePrefHeight(width);
        }

        @Override
        protected double computeMaxHeight(double width) {
            return computePrefHeight(width);
        }
    }
}
