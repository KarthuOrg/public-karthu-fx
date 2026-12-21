package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The tile of one file in a group's card ({@link GroupCard}), all tiles of one width: the icon of the file's type, as
 * the file card chooses it ({@link FileCard#icon(ChatFile)}), with a mark on its corner once the file is done, failed
 * or cancelled; under it the file's name shortened in the middle with its extension kept, the full name in the tile's
 * tooltip; and under the name a small bar while the file moves or waits for the connection.
 *
 * <p>A file is {@code :done} once its transfer is {@linkplain ChatTransfer.Done done}, once a file the reader sent from
 * this device is a message, and once this device saved it, while nothing moves; {@code :failed} after a failed
 * transfer; and {@code :cancelled} after the reader cancelled its upload. A tile is reused for another file as the
 * card shows another group: {@link #show(ChatFile, boolean, boolean)} takes the new one.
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

    FileTile() {
        getStyleClass().add("chat-file-tile");
        setAlignment(Pos.TOP_CENTER);
        icon.getStyleClass().add("chat-file-tile-icon");
        mark.getStyleClass().add("chat-file-tile-mark");
        mark.managedProperty().bind(mark.visibleProperty());
        StackPane iconBox = new StackPane(icon, mark);
        iconBox.getStyleClass().add("chat-file-tile-icon-box");
        StackPane.setAlignment(mark, Pos.BOTTOM_RIGHT);
        name.getStyleClass().add("chat-file-tile-name");
        name.setMinWidth(0);
        name.setMaxWidth(Double.MAX_VALUE);
        name.setAlignment(Pos.CENTER);
        name.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        name.setTooltip(tooltip);
        bar.getStyleClass().add("chat-file-tile-progress");
        bar.setVisible(false);
        getChildren().addAll(iconBox, name, bar);
        Tooltip.install(this, tooltip);
    }

    /**
     * Shows a file's tile.
     *
     * @param file   the file
     * @param upload whether the file is an upload, whose cancelled transfer leaves it not sent
     * @param sent   whether the file is a message of a group the reader sent from this device
     */
    void show(ChatFile file, boolean upload, boolean sent) {
        icon.setIconCode(FileCard.icon(file));
        name.setText(shortName(file.getName()));
        tooltip.setText(file.getName());
        ChatTransfer transfer = file.getTransfer();
        double progress = TransferStates.moved(transfer);
        bar.setVisible(progress >= 0);
        bar.setProgress(Math.max(0, progress));
        boolean failed = transfer instanceof ChatTransfer.Failed;
        boolean cancelled = upload && transfer instanceof ChatTransfer.Cancelled;
        boolean done = transfer instanceof ChatTransfer.Done
                || !TransferStates.underWay(transfer) && !failed && !cancelled
                && (sent || file.getSavedTo() != null);
        pseudoClassStateChanged(DONE, done);
        pseudoClassStateChanged(FAILED, failed);
        pseudoClassStateChanged(CANCELLED, cancelled);
        mark.setVisible(done || failed || cancelled);
        mark.setIconCode(done ? BootstrapIcons.CHECK_CIRCLE_FILL
                : failed ? BootstrapIcons.EXCLAMATION_CIRCLE_FILL : BootstrapIcons.SLASH_CIRCLE_FILL);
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
