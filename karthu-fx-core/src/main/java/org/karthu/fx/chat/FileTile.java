package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The tile of one file in a group's card ({@link GroupCard}), all tiles of one width: the icon of the file's type, as
 * the file card chooses it ({@link FileCard#icon(ChatFile)}), with a mark on its corner once the file is done, failed
 * or cancelled; under it the file's name shortened in the middle with its extension kept, the full name in the tile's
 * tooltip; and under the name a small bar while the file moves or waits for the connection.
 *
 * <p>A file is {@code :done} once its transfer is {@linkplain ChatTransfer.Done done}, once a file of the reader's group
 * is a message, and once this device saved it, while nothing moves; {@code :failed} after a failed transfer; and
 * {@code :cancelled} after the reader cancelled its upload. The tile is {@code :search-current} while the search's
 * current hit lies in the name of its message's file ({@link ConversationSearch}).
 *
 * <p>The tile offers what a file's card offers for its file, and <i>Try again</i> also for a cancelled upload
 * ({@link FileOffer#offeredOnTile}): the first of the actions as an icon button on its top right corner while the
 * pointer is on the tile ({@code chat-file-tile-actions}), all of them in the list's context menu at the tile
 * ({@link #entries(List)}), where the reader's own sent file also offers <i>Delete</i>, which asks as a message's does.
 * That file's tile shows its trash on its top left corner while the pointer is on it ({@code chat-file-tile-delete}),
 * which deletes as a message's trash does: a click asks, Shift and a click deletes at once. Corner and corner, the
 * buttons leave the icon free. They stay out of the tab order: the tab <i>Files</i> holds every file for the keyboard.
 *
 * <p>A tile is reused for another file as the card shows another group: {@link #show(ChatFile, ChatMessage, boolean)}
 * takes the new one, or none for a tile the card does not show, which then holds nothing of a file or a message. It
 * follows its file's transfer and save itself, through weak listeners, so that a file's progress shows its own tile
 * again and no other.
 */
final class FileTile extends VBox {

    /** How many characters of a file's name a tile shows at most. */
    static final int NAME_LENGTH = 12;
    /** How many characters of a name's end, before its extension, a shortened name keeps. */
    private static final int KEPT_END = 3;
    /** How long an extension a shortened name keeps at most, its dot with it. */
    private static final int EXTENSION_LENGTH = 6;
    private static final String ELLIPSIS = "…";
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    private static final PseudoClass CANCELLED = PseudoClass.getPseudoClass("cancelled");

    private final FontIcon icon = new FontIcon();
    private final FontIcon mark = new FontIcon();
    private final Label name = new Label();
    private final ProgressBar bar = new ProgressBar(0);
    private final Tooltip tooltip = new Tooltip();
    private final ChatView view;
    /** The buttons of the actions on the tile's corner, one per action a file may offer. */
    private final HBox actions = new HBox();
    private final Map<FileOffer, Button> buttons = new EnumMap<>(FileOffer.class);
    /** The trash of the reader's sent file, on the tile's top left corner. */
    private final Button trash = new Button();
    /** Follows the file's transfer and save, which the tile shows. */
    private final Watch watch = new Watch(this::showFile);
    private ChatFile file;
    private boolean upload;
    /** Whether the tile's group is the reader's. */
    private boolean own;
    /** The message of the file, null for an upload. */
    private ChatMessage message;
    /** Whether the pointer is on the tile, which shows the first action as a button. */
    private boolean pointerOn;

    FileTile(ChatView view) {
        this.view = view;
        getStyleClass().add("chat-file-tile");
        setAlignment(Pos.TOP_CENTER);
        icon.getStyleClass().add("chat-file-tile-icon");
        mark.getStyleClass().add("chat-file-tile-mark");
        mark.managedProperty().bind(mark.visibleProperty());
        StackPane iconBox = new StackPane(icon, mark);
        iconBox.getStyleClass().add("chat-file-tile-icon-box");
        StackPane.setAlignment(mark, Pos.BOTTOM_RIGHT);
        makeName(name);
        name.setTooltip(tooltip);
        bar.getStyleClass().add("chat-file-tile-progress");
        bar.setVisible(false);
        for (FileOffer offer : FileOffer.values()) {
            Button button = offer.button(view, () -> file);
            button.setFocusTraversable(false);
            buttons.put(offer, button);
            actions.getChildren().add(button);
        }
        actions.getStyleClass().add("chat-file-tile-actions");
        // On the tile's corners, over its icon's row: laid out by the tile, not in its column.
        actions.setManaged(false);
        MessageActions.makeTrash(trash, "chat-file-tile-delete", view.texts(), () -> view.actions().askDelete(message),
                () -> view.actions().delete(message));
        trash.setManaged(false);
        trash.setVisible(false);
        getChildren().addAll(iconBox, name, bar, actions, trash);
        Tooltip.install(this, tooltip);
        addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            pointerOn = true;
            showActions();
        });
        addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pointerOn = false;
            showActions();
        });
    }

    /**
     * Shows a file's tile, or none.
     *
     * @param file    the file, null for none
     * @param message the message of the file, null for an upload, whose cancelled transfer leaves it not sent
     * @param own     whether the group is the reader's
     */
    void show(ChatFile file, ChatMessage message, boolean own) {
        this.file = file;
        this.message = message;
        this.upload = message == null;
        this.own = own;
        watch.clear();
        if (file == null) {
            name.setText(null);
            tooltip.setText(null);
            showActions();
            return;
        }
        watch.values(file.transferProperty(), file.savedToProperty());
        showFile();
    }

    /** Shows the tile's file as it is now: its icon, name, bar, mark and the button of its first action. */
    private void showFile() {
        boolean sent = own && message != null;
        icon.setIconCode(FileCard.icon(file));
        name.setText(shortName(file.getName()));
        tooltip.setText(file.getName());
        ChatTransfer transfer = file.getTransfer();
        double progress = TransferStates.moved(transfer);
        bar.setVisible(progress >= 0);
        bar.setProgress(Math.max(0, progress));
        boolean failed = TransferStates.failed(transfer);
        boolean cancelled = upload && TransferStates.cancelled(transfer);
        boolean done = TransferStates.done(transfer)
                || !TransferStates.underWay(transfer) && !failed && !cancelled
                && (sent || file.getSavedTo() != null);
        pseudoClassStateChanged(ConversationSearch.SEARCH_CURRENT,
                message != null && view.conversationSearch().marksName(message));
        pseudoClassStateChanged(DONE, done);
        pseudoClassStateChanged(FAILED, failed);
        pseudoClassStateChanged(CANCELLED, cancelled);
        mark.setVisible(done || failed || cancelled);
        mark.setIconCode(done ? BootstrapIcons.CHECK_CIRCLE_FILL
                : failed ? BootstrapIcons.EXCLAMATION_CIRCLE_FILL : BootstrapIcons.SLASH_CIRCLE_FILL);
        showActions();
    }

    /** Whether the tile is marked as the search's current hit, which lies in its file's name. */
    boolean searchMarked() {
        return getPseudoClassStates().contains(ConversationSearch.SEARCH_CURRENT);
    }

    /**
     * Shows the button of the first action the tile offers while the pointer is on it, else none, and the trash while
     * the pointer is on it and the reader may delete the file's message.
     */
    private void showActions() {
        List<FileOffer> offered = file == null ? List.of() : FileOffer.offeredOnTile(view, file, upload);
        FileOffer first = pointerOn && !offered.isEmpty() ? offered.getFirst() : null;
        buttons.forEach((offer, button) -> button.setVisible(offer == first));
        trash.setVisible(pointerOn && file != null && view.canDelete(message));
        // The corners are not managed: a button that comes or goes asks the tile, not the column, to size them anew,
        // or the action would show in the room of none, past the tile's edge and under the next tile.
        requestLayout();
    }

    /**
     * The entries of the list's context menu at the tile: one per action the tile offers for its file now, in the
     * order of a file's card, then those of its group, and <i>Delete</i> while the reader may delete the file's
     * message, set apart by a separator, which asks as a message's <i>Delete</i> does; with the texts of the moment,
     * none for none.
     *
     * @param ofTheGroup what the tile's menu offers for the whole group, in place of the group's own menu
     */
    List<MenuItem> entries(List<MenuItem> ofTheGroup) {
        if (file == null) {
            return List.of();
        }
        List<MenuItem> entries = new ArrayList<>(FileOffer.offeredOnTile(view, file, upload).stream()
                .map(offer -> offer.entry(view, file)).toList());
        entries.addAll(ofTheGroup);
        if (view.canDelete(message)) {
            ChatMessage shown = message;
            MessageActions.addDelete(entries, view.texts().getDeleteMessageText(),
                    () -> view.actions().askDelete(shown));
        }
        return entries;
    }

    /** Lays out the column, the action's button on the tile's top right corner and the trash on its top left. */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        layOutOnCorner(this, actions);
        double width = snapSizeX(trash.prefWidth(-1));
        double height = snapSizeY(trash.prefHeight(-1));
        trash.resizeRelocate(snappedLeftInset(), snappedTopInset(), width, height);
    }

    /**
     * Makes a label the line of a file's name under a tile's icon, as every tile of a file shows it, a group's and an
     * attached file's: centred, as wide as the tile and never wider, a name the tile cannot hold shortened in the
     * middle.
     */
    static void makeName(Label name) {
        name.getStyleClass().add("chat-file-tile-name");
        name.setMinWidth(0);
        name.setMaxWidth(Double.MAX_VALUE);
        name.setAlignment(Pos.CENTER);
        name.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
    }

    /**
     * Lays out a node of a tile that is not in its column, the actions of a group's tile or the × of an attached
     * file's, on the tile's top right corner, over its icon's row, at its preferred size.
     *
     * @param tile   the tile, which lays out its column first
     * @param corner the node, unmanaged
     */
    static void layOutOnCorner(Region tile, Node corner) {
        double width = tile.snapSizeX(corner.prefWidth(-1));
        double height = tile.snapSizeY(corner.prefHeight(-1));
        corner.resizeRelocate(tile.getWidth() - tile.snappedRightInset() - width, tile.snappedTopInset(), width,
                height);
    }

    /**
     * A file's name as a tile shows it: whole when it has at most {@link #NAME_LENGTH} characters, else shortened in
     * the middle to that length, with its start, an ellipsis, the last characters before its extension and the
     * extension, such as <i>Proj…-v3.pdf</i>.
     */
    static String shortName(String name) {
        int[] points = name.codePoints().toArray();
        if (points.length <= NAME_LENGTH) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        int extension = dot > 0 ? name.codePointCount(dot, name.length()) : 0;
        if (extension > EXTENSION_LENGTH || extension == points.length) {
            extension = 0;
        }
        int base = points.length - extension;
        int end = Math.min(KEPT_END, base);
        int start = NAME_LENGTH - ELLIPSIS.length() - end - extension;
        if (start < 1) {
            end = 0;
            extension = 0;
            start = NAME_LENGTH - ELLIPSIS.length();
        }
        return new String(points, 0, start) + ELLIPSIS + new String(points, points.length - extension - end,
                end + extension);
    }
}
