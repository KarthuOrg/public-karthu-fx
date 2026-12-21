package org.karthu.fx.chat;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

/**
 * The card of a group of files dropped together, in its row of the list where the group's earliest member stands: a
 * card on the sender's side ({@link BubbleCard}), the reader's on the right ({@code :own}), with the line of the
 * sender's display name and the earliest member's time, and in the bubble the group's header over its tiles.
 *
 * <p>The header holds the files icon, the title, the counter and the overall bar. For a group the reader sends from
 * this device the title says <i>Sending 22 files</i> while one of its uploads waits or moves, with the counter of the
 * files sent, <i>3/22</i>; then <i>22 files sent</i>, or <i>20 of 22 files sent</i> when fewer were sent. For a group
 * another member sent, or another device of the reader's, it says <i>3 of 22 files</i> while fewer of its files are
 * there, else <i>22 files</i>. The overall bar shows while files of the group move, uploads or saves: the files done
 * among those that move, wait or are done, the current file counting with the part it has done.
 *
 * <p>Below the header a tile per file ({@link FileTile}) in a flow of tiles of one width that wraps in the bubble, in
 * the order of the row's members. A group of more files than the view's {@linkplain ChatView#groupTileLimitProperty()
 * tile limit} shows its summary instead: for the reader's group, while one of its uploads waits or moves, the line of
 * the current file with its transfer's state as the upload's card states it, and the link <i>Show all N files</i>.
 * The link unfolds the tiles in a scroll area of at most three rows of tiles, and <i>Show fewer</i> folds them again;
 * the view remembers which groups are unfolded while it shows the room, so a card shows a group as the reader left it.
 *
 * <p>A card is reused for another group as the list scrolls: {@link #show} takes the new one. It follows the members'
 * transfers, the tile limit and the texts through weak listeners, so the room never holds on to it.
 */
final class GroupCard extends BubbleCard {

    /** How many tiles a row of the flow holds while the bubble has the room. */
    private static final int TILES_A_ROW = 5;
    /** The space between two tiles, across and down. */
    private static final double TILE_GAP = 6;
    /** The width of a tile, which the theme gives it too. */
    private static final double TILE_WIDTH = 84;
    /** How many rows of tiles the scroll area of an unfolded summary shows at most. */
    private static final int MOST_ROWS = 3;

    private final ChatView view;
    private final ChatTexts texts;
    private final Label title = new Label();
    private final Label counter = new Label();
    private final ProgressBar bar = new ProgressBar(0);
    private final FlowPane tiles = new FlowPane(TILE_GAP, TILE_GAP);
    /** The line of the current file of the reader's group in its summary. */
    private final Label current = new Label();
    /** The link that unfolds and folds the tiles of a group above the tile limit. */
    private final Hyperlink toggle = new Hyperlink();
    /** The tiles of an unfolded summary, at most three rows high. */
    private final ScrollPane scroll = new TileArea();
    private final VBox content = new VBox();
    /** The tiles made so far, reused for the files of every group the card shows. */
    private final List<FileTile> madeTiles = new ArrayList<>();
    private final Watch watch = new Watch(this::showState);
    private final HBox head;
    private ConversationRow.Group row;

    GroupCard(ChatView view) {
        super(view.texts());
        this.view = view;
        this.texts = view.texts();
        getStyleClass().add("chat-file-group");
        FontIcon icon = FontIcon.of(BootstrapIcons.FILES);
        icon.getStyleClass().add("chat-file-group-icon");
        title.getStyleClass().add("chat-file-group-title");
        title.setMinWidth(0);
        counter.getStyleClass().add("chat-file-group-counter");
        counter.setMinWidth(USE_PREF_SIZE);
        counter.managedProperty().bind(counter.visibleProperty());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox titleLine = new HBox(title, gap, counter);
        titleLine.getStyleClass().add("chat-file-group-title-line");
        titleLine.setAlignment(Pos.BASELINE_LEFT);
        bar.getStyleClass().add("chat-file-group-progress");
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.managedProperty().bind(bar.visibleProperty());
        VBox lines = new VBox(titleLine, bar);
        lines.getStyleClass().add("chat-file-group-lines");
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        HBox head = new HBox(icon, lines);
        head.getStyleClass().add("chat-file-group-header");
        head.setAlignment(Pos.CENTER_LEFT);
        tiles.getStyleClass().add("chat-file-group-tiles");
        tiles.setPrefWrapLength(TILES_A_ROW * TILE_WIDTH + (TILES_A_ROW - 1) * TILE_GAP);
        current.getStyleClass().add("chat-file-group-current");
        current.setMinWidth(0);
        toggle.getStyleClass().add("chat-file-group-toggle");
        toggle.setFocusTraversable(false);
        toggle.setOnAction(event -> {
            toggle.setVisited(false);
            if (row != null) {
                String id = row.group().id();
                view.setUnfolded(id, !view.isUnfolded(id));
                showState();
            }
        });
        scroll.getStyleClass().add("chat-file-group-scroll");
        scroll.setFocusTraversable(false);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        content.getStyleClass().add("chat-file-group-content");
        content.getChildren().setAll(head, tiles);
        this.head = head;
        bubble.getChildren().add(content);
    }

    /** Shows another group, or none. */
    void show(ConversationRow.Group group) {
        watch.clear();
        row = group;
        if (group == null) {
            showPerson(null, null);
            tiles.getChildren().clear();
            return;
        }
        setOwn(view.getModel().isReader(group.sender()));
        showPerson(group.sender(), group.time());
        header.getChildren().setAll(isOwn() ? List.of(time, name) : List.of(name, time));
        header.setAlignment(isOwn() ? Pos.BASELINE_RIGHT : Pos.BASELINE_LEFT);
        for (ConversationRow member : group.members()) {
            ChatFile file = file(member);
            watch.values(file.transferProperty(), file.savedToProperty());
        }
        watch.values(view.groupTileLimitProperty(), texts.fileGroupSendingTextProperty(),
                texts.fileGroupSentTextProperty(), texts.fileGroupPartlySentTextProperty(),
                texts.fileGroupPartlyThereTextProperty(), texts.fileGroupTextProperty(),
                texts.fileGroupCounterTextProperty(), texts.fileGroupCurrentFileTextProperty(),
                texts.fileGroupShowAllTextProperty(), texts.fileGroupShowFewerTextProperty());
        watch.values(TransferStates.lineTexts(texts));
        showState();
    }

    /** Shows the header and the tiles of the group's files as they are now. */
    private void showState() {
        List<ConversationRow> members = row.members();
        int count = row.group().count();
        int sent = 0;
        boolean sending = false;
        // The overall bar: the files done among those that move, wait or are done, the current one with its part.
        double done = 0;
        int counted = 0;
        boolean moving = false;
        for (ConversationRow member : members) {
            ChatTransfer transfer = file(member).getTransfer();
            boolean upload = member instanceof ConversationRow.Upload;
            boolean underWay = TransferStates.underWay(transfer);
            sending |= upload && underWay;
            moving |= underWay;
            boolean sentHere = row.fromHere() && !upload;
            if (sentHere || upload && transfer instanceof ChatTransfer.Done) {
                sent++;
            }
            if (underWay) {
                done += Math.max(0, TransferStates.moved(transfer));
                counted++;
            } else if (sentHere || transfer instanceof ChatTransfer.Done) {
                done++;
                counted++;
            }
        }
        if (row.fromHere()) {
            title.setText(sending ? ChatFormat.fill(texts.getFileGroupSendingText(), count)
                    : sent >= count ? ChatFormat.fill(texts.getFileGroupSentText(), count)
                    : ChatFormat.fill(texts.getFileGroupPartlySentText(), sent, count));
        } else {
            title.setText(members.size() < count
                    ? ChatFormat.fill(texts.getFileGroupPartlyThereText(), members.size(), count)
                    : ChatFormat.fill(texts.getFileGroupText(), count));
        }
        counter.setVisible(row.fromHere() && sending);
        counter.setText(ChatFormat.fill(texts.getFileGroupCounterText(), sent, count));
        bar.setVisible(moving);
        bar.setProgress(counted == 0 ? 0 : done / counted);
        showSummary(members, row.fromHere() && sending);
    }

    /**
     * Shows the tiles of a group up to the tile limit; above it the summary, folded with the line of the current file
     * while the reader's group sends, or unfolded with the tiles in the scroll area.
     */
    private void showSummary(List<ConversationRow> members, boolean sending) {
        int count = row.group().count();
        boolean summary = count > Math.max(0, view.getGroupTileLimit());
        boolean unfolded = summary && view.isUnfolded(row.group().id());
        ChatFile now = summary && !unfolded && sending ? currentUpload(members) : null;
        if (now != null) {
            current.setText(ChatFormat.fill(texts.getFileGroupCurrentFileText(), now.getName(),
                    TransferStates.line(now.getTransfer(), texts)));
        }
        toggle.setText(unfolded ? texts.getFileGroupShowFewerText()
                : ChatFormat.fill(texts.getFileGroupShowAllText(), count));
        scroll.setContent(unfolded ? tiles : null);
        List<Node> parts = new ArrayList<>(List.of(head));
        if (now != null) {
            parts.add(current);
        }
        if (!summary) {
            parts.add(tiles);
        } else if (unfolded) {
            parts.add(scroll);
        }
        if (summary) {
            parts.add(toggle);
        }
        if (!content.getChildren().equals(parts)) {
            content.getChildren().setAll(parts);
        }
        if (!summary || unfolded) {
            showTiles(members);
        }
    }

    /**
     * The upload of a group the reader sends that goes now: the one that moves or waits for the connection, else the
     * one first in the queue; null while none waits or moves.
     */
    private static ChatFile currentUpload(List<ConversationRow> members) {
        ChatFile next = null;
        int place = Integer.MAX_VALUE;
        for (ConversationRow member : members) {
            if (member instanceof ConversationRow.Upload(ChatFile file)) {
                ChatTransfer transfer = file.getTransfer();
                if (transfer instanceof ChatTransfer.Moving || transfer instanceof ChatTransfer.WaitingForConnection) {
                    return file;
                }
                if (transfer instanceof ChatTransfer.Waiting waiting && waiting.place() < place) {
                    next = file;
                    place = waiting.place();
                }
            }
        }
        return next;
    }

    /** Shows a tile per member, in the members' order. */
    private void showTiles(List<ConversationRow> members) {
        while (madeTiles.size() < members.size()) {
            madeTiles.add(new FileTile());
        }
        List<FileTile> shown = madeTiles.subList(0, members.size());
        if (!tiles.getChildren().equals(shown)) {
            tiles.getChildren().setAll(shown);
        }
        for (int i = 0; i < members.size(); i++) {
            ConversationRow member = members.get(i);
            shown.get(i).show(file(member), member instanceof ConversationRow.Upload,
                    row.fromHere() && member instanceof ConversationRow.Message);
        }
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
            double tile = madeTiles.isEmpty() ? 0 : madeTiles.getFirst().prefHeight(TILE_WIDTH);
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

    /** The file of a member of a group: its message's, or the upload. */
    private static ChatFile file(ConversationRow member) {
        return member instanceof ConversationRow.Message(ChatMessage message) ? message.getFile()
                : ((ConversationRow.Upload) member).file();
    }
}
