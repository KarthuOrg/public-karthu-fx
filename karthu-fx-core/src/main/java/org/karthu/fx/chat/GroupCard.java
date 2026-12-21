package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The card of a group of files dropped together, in its row of the list where the group's earliest member stands: a
 * card on the sender's side ({@link BubbleCard}), the reader's on the right ({@code :own}), with the line of the
 * sender's display name and the earliest member's time, and in the bubble the group's header over its tiles.
 *
 * <p>The header holds the files icon, the title, the counter, the overall bar and the line of the files not sent, and at
 * its end the actions. The title goes by the group's author, as the card's side does, so that a group reads the same
 * before and after the view showed another room. For a group of the reader's, sent from this device or another, it
 * says <i>Sending 22 files</i> while one of its uploads waits or moves, with the counter of the files sent, its
 * messages and its uploads that are done, <i>3/22</i>; then <i>22 files sent</i>, or <i>20 of 22 files sent</i> when
 * fewer were sent, and while uploads of it failed or were cancelled <i>2 not sent</i>. For a group of another member it
 * says <i>3 of 22 files</i> while fewer of its files are there, else <i>22 files</i>. The overall bar shows while files
 * of the group move, uploads or saves: the files done among those that move, wait or are done, the current file
 * counting with the part it has done.
 *
 * <p>The header's actions are icon buttons out of the tab order, each while the view has its handler: <i>Cancel
 * all</i> while a file of the group waits or moves, which hands each such file to {@link ChatView#getOnCancel()};
 * <i>Retry the files not sent</i> while an upload of it failed or was cancelled, each such upload to
 * {@link ChatView#getOnRetry()}, off while the connection is not there; <i>Save all...</i> while a file of the group
 * offers <i>Save</i>, which saves each such file into one folder ({@link FileSaving#saveAll(List)}); and the close
 * button while every file of the group is an upload that was not sent, a deleted file counting as sent, each upload
 * to {@link ChatView#getOnDismiss()}.
 * The list's context menu at the card holds them too ({@link #entries()}), after <i>Show all files</i> for a folded
 * summary, so the keyboard reaches them, and then <i>Delete all</i> while the reader may delete a message of the
 * group, which asks once and deletes each ({@link MessageActions#askDeleteAll(List)}).
 *
 * <p>A deleted member keeps the group's place among the rows, but shows no tile and counts for nothing in the header.
 * A group whose members are all deleted, no upload left, shows the placeholder of a deleted message in its bubble
 * ({@code :placeholder}), with the time of the last deletion.
 *
 * <p>Below the header a tile per file ({@link FileTile}) in a flow of tiles of one width that wraps in the bubble, in
 * the order of the row's members, each offering what a file's card offers for its file, and <i>Try again</i> also for
 * a cancelled upload. A group of more files than the view's {@linkplain ChatView#groupTileLimitProperty() tile limit}
 * shows its summary instead: for the reader's group, while one of its uploads waits or moves, the line of the current
 * file with its transfer's state as the upload's card states it, and the link <i>Show all N files</i>. The link unfolds the tiles in a scroll area of at most three rows of tiles, and <i>Show fewer</i> folds them again;
 * the view remembers which groups are unfolded while it shows the room, so a card shows a group as the reader left it.
 *
 * <p>A card is reused for another group as the list scrolls: {@link #show} takes the new one. It follows the members'
 * transfers, the tile limit, the view's handlers and the texts through weak listeners, so the room never holds on to
 * it.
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
    private static final PseudoClass PLACEHOLDER = PseudoClass.getPseudoClass("placeholder");

    private final ChatView view;
    private final ChatTexts texts;
    private final Label title = new Label();
    private final Label counter = new Label();
    private final ProgressBar bar = new ProgressBar(0);
    /** The line of the uploads not sent, once nothing waits or moves. */
    private final Label notSent = new Label();
    private final Button cancelAll = new Button();
    private final Button retryAll = new Button();
    private final Button saveAll = new Button();
    /** The card's close button, while every member is an upload not sent. */
    private final Button dismiss = new Button();
    private final FlowPane tiles = new FlowPane(TILE_GAP, TILE_GAP);
    /** The line of the current file of the reader's group in its summary. */
    private final Label current = new Label();
    /** The link that unfolds and folds the tiles of a group above the tile limit. */
    private final Hyperlink toggle = new Hyperlink();
    /** The tiles of an unfolded summary, at most three rows high. */
    private final ScrollPane scroll = new TileArea();
    private final VBox content = new VBox();
    /** The placeholder of a deleted message, for a group whose members are all deleted. */
    private final Label placeholder = new Label(null, FontIcon.of(BootstrapIcons.TRASH));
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
        notSent.getStyleClass().add("chat-file-group-not-sent");
        notSent.setMinWidth(0);
        notSent.managedProperty().bind(notSent.visibleProperty());
        VBox lines = new VBox(titleLine, bar, notSent);
        lines.getStyleClass().add("chat-file-group-lines");
        lines.setMinWidth(0);
        HBox.setHgrow(lines, Priority.ALWAYS);
        HBox head = new HBox(icon, lines, actions());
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
        placeholder.getStyleClass().add("chat-placeholder");
        placeholder.getGraphic().getStyleClass().add("chat-placeholder-icon");
        placeholder.setWrapText(true);
        content.getChildren().setAll(head, tiles);
        this.head = head;
        bubble.getChildren().add(content);
    }

    /**
     * The header's actions at its end, icon buttons out of the tab order, each with its text as tooltip and accessible
     * text: <i>Cancel all</i>, <i>Retry the files not sent</i>, <i>Save all...</i> and the close button.
     */
    private HBox actions() {
        action(cancelAll, "chat-file-group-cancel", BootstrapIcons.X_CIRCLE, texts.fileGroupCancelAllTextProperty(),
                () -> hand(view.getOnCancel(), files(file -> TransferStates.underWay(file.getTransfer()))));
        action(retryAll, "chat-file-group-retry", BootstrapIcons.ARROW_CLOCKWISE, texts.fileGroupRetryTextProperty(),
                () -> hand(view.getOnRetry(), uploads(file -> TransferStates.notSent(file.getTransfer()))));
        retryAll.disableProperty().bind(view.getModel().connectedProperty().not());
        action(saveAll, "chat-file-group-save", BootstrapIcons.DOWNLOAD, texts.fileGroupSaveAllTextProperty(),
                () -> view.fileSaving().saveAll(offering(FileOffer.SAVE)));
        action(dismiss, "chat-file-group-dismiss", BootstrapIcons.X, texts.dismissUploadTextProperty(),
                () -> hand(view.getOnDismiss(), uploads(file -> true)));
        HBox actions = new HBox(cancelAll, retryAll, saveAll, dismiss);
        actions.getStyleClass().add("chat-file-group-actions");
        actions.setAlignment(Pos.TOP_RIGHT);
        actions.setMinWidth(USE_PREF_SIZE);
        return actions;
    }

    /** Makes a button an action of the header, which runs while the card shows a group. */
    private void action(Button button, String styleClass, Ikon icon, ObservableValue<String> text, Runnable action) {
        ChatFx.iconButton(button, styleClass, icon, text);
        button.getStyleClass().add("chat-file-group-action");
        button.managedProperty().bind(button.visibleProperty());
        button.setOnAction(event -> {
            if (row != null) {
                action.run();
            }
        });
    }

    /** The files of the group's members present that pass the test, in the members' order. */
    private List<ChatFile> files(Predicate<ChatFile> test) {
        return present().stream().map(GroupCard::file).filter(test).toList();
    }

    /**
     * The group's members that are not deleted, in the members' order: a deleted member keeps the group's place among
     * the rows, but shows no tile and counts for nothing.
     */
    private List<ConversationRow> present() {
        return row.members().stream().filter(member -> !deleted(member)).toList();
    }

    /** Whether a member is a message that is deleted. */
    private static boolean deleted(ConversationRow member) {
        return member instanceof ConversationRow.Message(ChatMessage message) && message.getDeletedAt() != null;
    }

    /**
     * The entries of the list's context menu for the group the card shows, none while it shows none or its
     * placeholder: <i>Show all files</i> for a folded summary, then the header's actions that show, <i>Save all...</i>,
     * <i>Cancel all</i> and <i>Retry the files not sent</i>, each off while its button is and doing what it does, and
     * <i>Delete all</i> while the reader may delete a message of the group, set apart by a separator. Made anew for
     * every opening, with the texts of the moment.
     */
    List<MenuItem> entries() {
        List<MenuItem> entries = new ArrayList<>();
        if (row == null || present().isEmpty()) {
            return entries;
        }
        String id = row.group().id();
        if (row.group().count() > Math.max(0, view.getGroupTileLimit()) && !view.isUnfolded(id)) {
            MenuItem showAll = new MenuItem(texts.getFileGroupShowAllFilesText());
            showAll.setOnAction(event -> {
                view.setUnfolded(id, true);
                // The card may show another group by now; the group's own card reads the state when it shows.
                if (row != null && row.group().id().equals(id)) {
                    showState();
                }
            });
            entries.add(showAll);
        }
        addEntry(entries, saveAll, texts.getFileGroupSaveAllText());
        addEntry(entries, cancelAll, texts.getFileGroupCancelAllText());
        addEntry(entries, retryAll, texts.getFileGroupRetryText());
        List<ChatMessage> deletable = new ArrayList<>();
        for (ConversationRow member : row.members()) {
            if (member instanceof ConversationRow.Message(ChatMessage message) && view.canDelete(message)) {
                deletable.add(message);
            }
        }
        if (!deletable.isEmpty()) {
            MenuItem deleteAll = new MenuItem(texts.getFileGroupDeleteAllText());
            // Always with the question: a menu entry knows no Shift.
            deleteAll.setOnAction(event -> view.actions().askDeleteAll(deletable));
            if (!entries.isEmpty()) {
                entries.add(new SeparatorMenuItem());
            }
            entries.add(deleteAll);
        }
        return entries;
    }

    /** Adds the entry of a header's action while its button shows. */
    private static void addEntry(List<MenuItem> entries, Button button, String text) {
        if (button.isVisible()) {
            MenuItem entry = new MenuItem(text);
            entry.setDisable(button.isDisable());
            entry.setOnAction(event -> button.fire());
            entries.add(entry);
        }
    }

    /** The files of the group's members present for which the view offers an action now, in the members' order. */
    private List<ChatFile> offering(FileOffer offer) {
        List<ChatFile> files = new ArrayList<>();
        for (ConversationRow member : present()) {
            ChatFile file = file(member);
            if (FileOffer.offered(view, file, member instanceof ConversationRow.Upload).contains(offer)) {
                files.add(file);
            }
        }
        return files;
    }

    /** The group's uploads that pass the test, in the members' order. */
    private List<ChatFile> uploads(Predicate<ChatFile> test) {
        return row.members().stream()
                .<ChatFile>mapMulti((member, files) -> {
                    if (member instanceof ConversationRow.Upload(ChatFile file)) {
                        files.accept(file);
                    }
                })
                .filter(test).toList();
    }

    /** Hands each file to a handler, if there is one. */
    private static void hand(Consumer<ChatFile> handler, List<ChatFile> files) {
        if (handler != null) {
            files.forEach(handler);
        }
    }

    /**
     * Shows the search's current hit when it lies in the name of a member's file: the summary as the view keeps it,
     * which the search unfolded when it went to the hit, and the file's tile marked; else takes the mark off.
     */
    void showSearch() {
        if (row != null) {
            showState();
        }
    }

    /** The tile of the search's current hit while the card shows it, else null. */
    Node searchMark() {
        for (Node tile : tiles.getChildren()) {
            if (tile instanceof FileTile fileTile && fileTile.searchMarked() && tile.getScene() != null) {
                return tile;
            }
        }
        return null;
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
            if (member instanceof ConversationRow.Message(ChatMessage message)) {
                watch.values(message.deletedAtProperty());
            }
        }
        watch.values(view.groupTileLimitProperty(), texts.fileGroupSendingTextProperty(),
                texts.fileGroupSentTextProperty(), texts.fileGroupPartlySentTextProperty(),
                texts.fileGroupPartlyThereTextProperty(), texts.fileGroupTextProperty(),
                texts.fileGroupCounterTextProperty(), texts.fileGroupCurrentFileTextProperty(),
                texts.fileGroupShowAllTextProperty(), texts.fileGroupShowFewerTextProperty(),
                texts.fileGroupNotSentTextProperty(), view.onCancelProperty(), view.onRetryProperty(),
                view.onDismissProperty(), view.onSaveProperty(), view.onOpenFileProperty(),
                view.onShowInFolderProperty(), texts.deletedTextProperty());
        watch.values(ChatFormat.formatTexts(texts));
        watch.values(TransferStates.lineTexts(texts));
        showState();
    }

    /**
     * Shows the header and the tiles of the group's files as they are now. The header goes by the group's author, as
     * the card's side does, so that a group reads the same before and after the view showed another room: the reader's
     * group counts its messages and its uploads that are done as sent. Deleted members count for nothing; a group of
     * deleted members only shows the placeholder of a deleted message.
     */
    private void showState() {
        List<ConversationRow> members = present();
        if (members.isEmpty()) {
            showDeleted();
            return;
        }
        if (bubble.getChildren().size() != 1 || bubble.getChildren().getFirst() != content) {
            bubble.getChildren().setAll(content);
            bubble.pseudoClassStateChanged(PLACEHOLDER, false);
        }
        int count = row.group().count();
        boolean own = isOwn();
        int sent = 0;
        boolean sending = false;
        // The overall bar: the files done among those that move, wait or are done, the current one with its part.
        double done = 0;
        int counted = 0;
        boolean moving = false;
        // The uploads not sent, failed or cancelled.
        int unsent = 0;
        for (ConversationRow member : members) {
            ChatTransfer transfer = file(member).getTransfer();
            boolean upload = member instanceof ConversationRow.Upload;
            boolean underWay = TransferStates.underWay(transfer);
            sending |= upload && underWay;
            moving |= underWay;
            if (upload && TransferStates.notSent(transfer)) {
                unsent++;
            }
            boolean sentFile = !upload || transfer instanceof ChatTransfer.Done;
            if (sentFile) {
                sent++;
            }
            if (underWay) {
                done += Math.max(0, TransferStates.moved(transfer));
                counted++;
            } else if (own && sentFile || transfer instanceof ChatTransfer.Done) {
                done++;
                counted++;
            }
        }
        if (own) {
            title.setText(sending ? ChatFormat.fill(texts.getFileGroupSendingText(), count)
                    : sent >= count ? ChatFormat.fill(texts.getFileGroupSentText(), count)
                    : ChatFormat.fill(texts.getFileGroupPartlySentText(), sent, count));
        } else {
            title.setText(members.size() < count
                    ? ChatFormat.fill(texts.getFileGroupPartlyThereText(), members.size(), count)
                    : ChatFormat.fill(texts.getFileGroupText(), count));
        }
        counter.setVisible(own && sending);
        counter.setText(ChatFormat.fill(texts.getFileGroupCounterText(), sent, count));
        bar.setVisible(moving);
        bar.setProgress(counted == 0 ? 0 : done / counted);
        notSent.setVisible(!moving && unsent > 0);
        notSent.setText(ChatFormat.fill(texts.getFileGroupNotSentText(), unsent));
        cancelAll.setVisible(moving && view.getOnCancel() != null);
        retryAll.setVisible(unsent > 0 && view.getOnRetry() != null);
        saveAll.setVisible(!offering(FileOffer.SAVE).isEmpty());
        // Every member, the deleted ones too: a deleted message was sent.
        dismiss.setVisible(unsent == row.members().size() && view.getOnDismiss() != null);
        showSummary(members, own && sending);
    }

    /**
     * Shows the placeholder of a deleted message in the bubble, with the time of the last deletion, for a group whose
     * members are all deleted, no upload left; the header's actions with it go.
     */
    private void showDeleted() {
        Instant last = null;
        for (ConversationRow member : row.members()) {
            Instant deletedAt = ((ConversationRow.Message) member).message().getDeletedAt();
            last = last == null || deletedAt.isAfter(last) ? deletedAt : last;
        }
        placeholder.setText(ChatFormat.fill(texts.getDeletedText(), ChatFormat.time(texts, last)));
        for (Button action : List.of(cancelAll, retryAll, saveAll, dismiss)) {
            action.setVisible(false);
        }
        bubble.getChildren().setAll(placeholder);
        bubble.pseudoClassStateChanged(PLACEHOLDER, true);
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
            madeTiles.add(new FileTile(view));
        }
        List<FileTile> shown = madeTiles.subList(0, members.size());
        if (!tiles.getChildren().equals(shown)) {
            tiles.getChildren().setAll(shown);
        }
        for (int i = 0; i < members.size(); i++) {
            ConversationRow member = members.get(i);
            shown.get(i).show(file(member),
                    member instanceof ConversationRow.Message(ChatMessage message) ? message : null, isOwn());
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
