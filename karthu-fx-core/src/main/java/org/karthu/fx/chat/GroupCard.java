package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.chat.ConversationRow.Member;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The card of a group of files sent together, in its row of the list where the group's earliest member stands: a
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
 * to {@link ChatView#getOnDismiss()}. The list's context menu at the card holds them too
 * ({@link #entries(ChatView, ConversationRow.Group)}), after <i>Show all files</i> for a folded summary, so the
 * keyboard reaches them, also while the card is out of view, and then <i>Delete all</i> while the reader may delete a
 * message of the group, which asks once and deletes each ({@link MessageActions#askDeleteAll(List)}). The trash beside
 * the bubble does the same, as a message's trash shows: while the pointer is on the card or it has the keyboard focus
 * ({@link BubbleCard}).
 *
 * <p>While one message of the group that is not deleted is important, the bubble ends with the sign of who read it
 * ({@link ImportanceSign}), as a message's does. The list's context menu marks the reader's group as important, or takes
 * the mark off, and names it by its first message that is not deleted.
 *
 * <p>A deleted member keeps the group's place among the rows, but shows no tile and counts for nothing in the header.
 * A group whose members are all deleted, no upload left, shows the placeholder of a deleted message in its bubble
 * ({@code :placeholder}), with the time of the last deletion.
 *
 * <p>Below the header a tile per file ({@link FileTile}) in a flow of tiles of one width that wraps in the bubble, in
 * the order of the row's members, each offering what a file's card offers for its file, and <i>Try again</i> also for
 * a cancelled upload. A group of more files than the view's {@linkplain ChatView#groupTileLimitProperty() tile limit}
 * shows its summary instead: for the reader's group, while one of its uploads waits or moves, the line of the current
 * file with its transfer's state as the upload's card states it, and the link <i>Show all N files</i>. The link
 * unfolds the tiles in a scroll area of at most three rows of tiles, and <i>Show fewer</i> folds them again; the view
 * remembers which groups are unfolded while it shows the room, so a card shows a group as the reader left it. The
 * bubble keeps one width, folded or unfolded, a row of five tiles wide while the row has the room, and at least 380
 * pixels where a text's share of the row would be narrower.
 *
 * <p>A card is reused for another group as the list scrolls: {@link #show} takes the new one. It follows the members'
 * transfers, the tile limit, the view's handlers and the texts through weak listeners, so the room never holds on to
 * it. A member's transfer or save shows the header again and the member's tile, which follows its own file; the other
 * tiles stay as they are.
 */
final class GroupCard extends BubbleCard {

    /** How many tiles a row of the flow holds while the bubble has the room. */
    private static final int TILES_A_ROW = 5;
    /** The width of a tile, which the theme gives it too. */
    private static final double TILE_WIDTH = 84;
    /**
     * The width of a group's bubble while the row has the room, folded or unfolded, with or without tiles: a row of
     * five tiles and the header's actions.
     */
    private static final double BUBBLE_WIDTH = 480;
    /** The width a group's bubble keeps while the row has the room, also where a text's share would be narrower. */
    private static final double LEAST_BUBBLE_WIDTH = 380;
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
    private final FlowPane tiles = TileArea.flow();
    /** The line of the current file of the reader's group in its summary. */
    private final Label current = new Label();
    /** The link that unfolds and folds the tiles of a group above the tile limit. */
    private final Hyperlink toggle = new Hyperlink();
    /** The tiles of an unfolded summary, at most three rows high. */
    private final TileArea scroll = new TileArea(tiles, "chat-file-group-scroll");
    private final VBox content = new VBox();
    /** The placeholder of a deleted message, for a group whose members are all deleted. */
    private final Label placeholder = new Label(null, FontIcon.of(BootstrapIcons.TRASH));
    /** The tiles made so far, reused for the files of every group the card shows. */
    private final List<FileTile> madeTiles = new ArrayList<>();
    /** How many of the tiles made, from the first, may hold a file: those shown last, the others hold nothing. */
    private int filledTiles;
    /** Follows what changes the header and the tiles: deletions, the tile limit, the view's handlers and the texts. */
    private final Watch watch = new Watch(() -> {
        showSign();
        showState(true);
    });
    /** Follows the members' transfers and saves, which change the header; each tile follows its own file. */
    private final Watch ticks = new Watch(() -> showState(false));
    /**
     * Follows the importance of the members, and whether and what the device reads of them, which bring the sign or
     * take it away.
     */
    private final Watch importanceWatch = new Watch(this::importanceChanges);
    /** The sign of an important group with who read it, below its tiles. */
    private final ImportanceSign sign;
    private final HBox head;
    private ConversationRow.Group row;

    GroupCard(ChatView view) {
        super(view.texts());
        this.view = view;
        this.texts = view.texts();
        sign = new ImportanceSign(view);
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
        tiles.setPrefWrapLength(TILES_A_ROW * TILE_WIDTH + (TILES_A_ROW - 1) * TileArea.TILE_GAP);
        current.getStyleClass().add("chat-file-group-current");
        current.setMinWidth(0);
        toggle.getStyleClass().add("chat-file-group-toggle");
        toggle.setFocusTraversable(false);
        toggle.setOnAction(event -> {
            toggle.setVisited(false);
            if (row != null) {
                String id = row.group().id();
                view.setUnfolded(id, !view.isUnfolded(id));
            }
        });
        content.getStyleClass().add("chat-file-group-content");
        // One width, folded or not, so the card does not widen as it unfolds.
        content.setPrefWidth(BUBBLE_WIDTH);
        placeholder.getStyleClass().add("chat-placeholder");
        placeholder.getGraphic().getStyleClass().add("chat-placeholder-icon");
        placeholder.setWrapText(true);
        content.getChildren().setAll(head, tiles);
        this.head = head;
        bubble.getChildren().add(content);
        setUpTrash();
    }

    /**
     * The trash beside the bubble: the theme's icon button, out of the tab order, <i>Delete all</i> its tooltip and
     * accessible text. A click asks once for the reader's messages of the group, as the menu's <i>Delete all</i> does,
     * and so does a click with Shift held: a whole group never goes without the question. A button does not arm for a
     * press with Shift, so the click itself asks then.
     */
    private void setUpTrash() {
        ChatFx.iconButton(trash, "chat-delete-button", BootstrapIcons.TRASH, texts.fileGroupDeleteAllTextProperty());
        trash.setOnAction(event -> askDeleteAll());
        trash.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (MessageActions.isShiftClick(event)) {
                event.consume();
                askDeleteAll();
            }
        });
    }

    /** Asks once whether to delete the reader's messages of the group shown, and deletes them on <i>Delete</i>. */
    private void askDeleteAll() {
        if (row != null) {
            view.actions().askDeleteAll(deletable(view, row));
        }
    }

    /** The reader may delete a message of the group shown, which is not deleted, while the view has its handler. */
    @Override
    boolean deletable() {
        return row != null && !deletable(view, row).isEmpty();
    }

    /** The messages of a group the reader may delete, in the group's order (see {@link ChatView#canDelete}). */
    private static List<ChatMessage> deletable(ChatView view, ConversationRow.Group row) {
        List<ChatMessage> deletable = new ArrayList<>();
        for (Member member : row.members()) {
            if (member instanceof ConversationRow.Message(ChatMessage message) && view.canDelete(message)) {
                deletable.add(message);
            }
        }
        return deletable;
    }

    /**
     * The header's actions at its end, icon buttons out of the tab order, each with its text as tooltip and accessible
     * text: <i>Cancel all</i>, <i>Retry the files not sent</i>, <i>Save all...</i> and the close button.
     */
    private HBox actions() {
        action(cancelAll, "chat-file-group-cancel", BootstrapIcons.X_CIRCLE, texts.fileGroupCancelAllTextProperty(),
                () -> cancelAll(view, row));
        action(retryAll, "chat-file-group-retry", BootstrapIcons.ARROW_CLOCKWISE, texts.fileGroupRetryTextProperty(),
                () -> retryAll(view, row));
        FileOffer.offWithoutConnection(retryAll, view);
        action(saveAll, "chat-file-group-save", BootstrapIcons.DOWNLOAD, texts.fileGroupSaveAllTextProperty(),
                () -> saveAll(view, row));
        action(dismiss, "chat-file-group-dismiss", BootstrapIcons.X, texts.dismissUploadTextProperty(),
                () -> dismissAll(view, row));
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

    /**
     * The entries of the list's context menu for a group, whether its card is in view or not, none for a group whose
     * members are all deleted: <i>Show all files</i> for a folded summary, then the header's actions that apply,
     * <i>Save all...</i>, <i>Cancel all</i> and <i>Retry the files not sent</i>, each off while its button is and doing
     * what it does, <i>Mark as important</i> or <i>Remove important mark</i> while its first message that is not deleted
     * offers the mark ({@link ChatView#canMarkImportant}), and <i>Delete all</i> while the reader may delete a message
     * of the group, set apart by a separator. Made anew for every opening, with the texts of the moment.
     */
    static List<MenuItem> entries(ChatView view, ConversationRow.Group row) {
        ChatTexts texts = view.texts();
        ConversationRow.Group.Totals totals = row.totals(view.getModel().isReader(row.sender()));
        List<MenuItem> entries = new ArrayList<>();
        if (totals.present().isEmpty()) {
            return entries;
        }
        String id = row.group().id();
        if (summary(view, row) && !view.isUnfolded(id)) {
            entries.add(entry(texts.getFileGroupShowAllFilesText(), false, () -> view.setUnfolded(id, true)));
        }
        Offered offered = Offered.of(view, totals);
        if (offered.saveAll()) {
            entries.add(entry(texts.getFileGroupSaveAllText(), false, () -> saveAll(view, row)));
        }
        if (offered.cancelAll()) {
            entries.add(entry(texts.getFileGroupCancelAllText(), false, () -> cancelAll(view, row)));
        }
        if (offered.retryAll()) {
            entries.add(entry(texts.getFileGroupRetryText(), FileOffer.offNow(view), () -> retryAll(view, row)));
        }
        entries.addAll(markEntries(view, row));
        List<ChatMessage> deletable = deletable(view, row);
        if (!deletable.isEmpty()) {
            // Always with the question: a menu entry knows no Shift.
            MessageActions.addDelete(entries, texts.getFileGroupDeleteAllText(),
                    () -> view.actions().askDeleteAll(deletable));
        }
        return entries;
    }

    /**
     * The entry that marks the whole group as important or takes the mark off, for the menu of the group's card and for
     * that of each of its tiles; none while the group's first message that is not deleted does not offer the mark.
     */
    static List<MenuItem> markEntries(ChatView view, ConversationRow.Group row) {
        List<ChatMessage> messages = row.messages();
        return messages.isEmpty() || !view.canMarkImportant(messages.getFirst()) ? List.of()
                : List.of(MessageActions.markEntry(view, messages.getFirst(), importanceOf(view, row) != null));
    }

    /** A menu entry with a text, on or off, that runs an action. */
    private static MenuItem entry(String text, boolean off, Runnable action) {
        MenuItem entry = new MenuItem(text);
        entry.setDisable(off);
        entry.setOnAction(event -> action.run());
        return entry;
    }

    /**
     * Which of the header's actions a group offers now, each while the view has its handler: <i>Cancel all</i> while
     * a file of it waits or moves, <i>Retry the files not sent</i> while an upload of it failed or was cancelled,
     * <i>Save all...</i> while a file of it offers <i>Save</i>, and the close button while nothing of it was sent.
     */
    private record Offered(boolean cancelAll, boolean retryAll, boolean saveAll, boolean dismiss) {

        static Offered of(ChatView view, ConversationRow.Group.Totals totals) {
            return new Offered(totals.moving() && view.getOnCancel() != null,
                    totals.unsent() > 0 && view.getOnRetry() != null,
                    !offering(view, totals.present(), FileOffer.SAVE).isEmpty(),
                    totals.nothingSent() && view.getOnDismiss() != null);
        }
    }

    /** <i>Cancel all</i>: hands each file of the group's members present that waits or moves to onCancel. */
    private static void cancelAll(ChatView view, ConversationRow.Group row) {
        row.present().stream().map(Member::file).filter(file -> TransferStates.underWay(file.getTransfer()))
                .forEach(file -> FileOffer.CANCEL.run(view, file));
    }

    /** <i>Retry the files not sent</i>: hands each upload of the group that failed or was cancelled to onRetry. */
    private static void retryAll(ChatView view, ConversationRow.Group row) {
        uploads(row).stream().filter(file -> TransferStates.notSent(file.getTransfer()))
                .forEach(file -> FileOffer.RETRY.run(view, file));
    }

    /** <i>Save all...</i>: saves each file of the group's members present that offers <i>Save</i> into one folder. */
    private static void saveAll(ChatView view, ConversationRow.Group row) {
        view.fileSaving().saveAll(offering(view, row.present(), FileOffer.SAVE));
    }

    /** The card's close button: hands each upload of the group to onDismiss. */
    private static void dismissAll(ChatView view, ConversationRow.Group row) {
        uploads(row).forEach(file -> FileOffer.DISMISS.run(view, file));
    }

    /** The files of members present for which the view offers an action now, in the members' order. */
    private static List<ChatFile> offering(ChatView view, List<Member> present, FileOffer offer) {
        List<ChatFile> files = new ArrayList<>();
        for (Member member : present) {
            ChatFile file = member.file();
            if (FileOffer.offered(view, file, member instanceof ConversationRow.Upload).contains(offer)) {
                files.add(file);
            }
        }
        return files;
    }

    /** The group's uploads, in the members' order. */
    private static List<ChatFile> uploads(ConversationRow.Group row) {
        return row.members().stream()
                .filter(member -> member instanceof ConversationRow.Upload)
                .map(Member::file)
                .toList();
    }

    /** Whether a group shows its summary: it has more files than the view's tile limit, below 0 counting as 0. */
    private static boolean summary(ChatView view, ConversationRow.Group row) {
        return TileArea.folds(row.group().count(), view.getGroupTileLimit());
    }

    /** A group's bubble keeps its width where a text's share of the row would be narrower. */
    @Override
    double leastBubbleWidth() {
        return LEAST_BUBBLE_WIDTH;
    }

    /**
     * Shows the search's current hit when it lies in the name of a member's file: the summary as the view keeps it,
     * which the search unfolded when it went to the hit, and the file's tile marked; else takes the mark off.
     */
    void showSearch() {
        if (row != null) {
            showState(true);
        }
    }

    /** Shows the group of an id unfolded or folded as the view keeps it now, while the card shows that group. */
    void showUnfolded(String id) {
        if (row != null && row.group().id().equals(id)) {
            showState(true);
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
        ticks.clear();
        importanceWatch.clear();
        row = group;
        if (group == null) {
            showPerson(null, null);
            sign.show(null);
            emptyTiles(0);
            tiles.getChildren().clear();
            showTrash();
            return;
        }
        setOwn(view.getModel().isReader(group.sender()));
        showPerson(group.sender(), group.time());
        header.getChildren().setAll(isOwn() ? List.of(time, name) : List.of(name, time));
        header.setAlignment(isOwn() ? Pos.BASELINE_RIGHT : Pos.BASELINE_LEFT);
        for (Member member : group.members()) {
            ChatFile file = member.file();
            ticks.values(file.transferProperty(), file.savedToProperty());
            if (member instanceof ConversationRow.Message(ChatMessage message)) {
                watch.values(message.deletedAtProperty());
                importanceWatch.values(message.importanceProperty(), message.readableProperty(),
                        message.contentProperty());
            }
        }
        watch.values(view.groupTileLimitProperty(), texts.fileGroupSendingTextProperty(),
                texts.fileGroupSentTextProperty(), texts.fileGroupPartlySentTextProperty(),
                texts.fileGroupPartlyThereTextProperty(), texts.fileGroupTextProperty(),
                texts.fileGroupCounterTextProperty(), texts.fileGroupCurrentFileTextProperty(),
                texts.fileGroupShowAllTextProperty(), texts.fileGroupShowFewerTextProperty(),
                texts.fileGroupNotSentTextProperty(), view.onCancelProperty(), view.onRetryProperty(),
                view.onDismissProperty(), view.onSaveProperty(), view.onOpenFileProperty(),
                view.onShowInFolderProperty(), view.onDeleteProperty(), texts.deletedTextProperty());
        watch.values(TransferStates.lineTexts(texts));
        showSign();
        showState(true);
    }

    /**
     * The importance of a group, which one message of it carries for the whole: that of the first of its messages that
     * take answers ({@link ChatView#takesAnswers}), as a message's card shows the sign, and have one; null for none.
     */
    private static ChatImportance importanceOf(ChatView view, ConversationRow.Group row) {
        return row.messages().stream().filter(view::takesAnswers).map(ChatMessage::getImportance)
                .filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** The group gets the sign or loses it, or the sign another width: the list keeps what the reader sees. */
    private void importanceChanges() {
        view.cardChanges();
        showSign();
        showState(false);
        requestLayout();
    }

    /** Gives the sign the group's importance: not with every step of a transfer, which changes nothing of it. */
    private void showSign() {
        sign.show(importanceOf(view, row));
    }

    @Override
    ImportanceSign importanceSign() {
        return sign;
    }

    /**
     * Shows the header and the tiles of the group's files as they are now. The header goes by the group's author, as
     * the card's side does, so that a group reads the same before and after the view showed another room: the reader's
     * group counts its messages and its uploads that are done as sent. Deleted members count for nothing; a group of
     * deleted members only shows the placeholder of a deleted message.
     *
     * @param tilesToo whether to show the tiles again too, not only on a member's transfer or save, which its own tile
     *                 follows
     */
    private void showState(boolean tilesToo) {
        showTrash();
        boolean own = isOwn();
        ConversationRow.Group.Totals totals = row.totals(own);
        List<Member> present = totals.present();
        if (present.isEmpty()) {
            showDeleted();
            return;
        }
        if (bubble.getChildren().size() != 1 || bubble.getChildren().getFirst() != content) {
            bubble.getChildren().setAll(content);
            bubble.pseudoClassStateChanged(PLACEHOLDER, false);
        }
        int count = row.group().count();
        int sent = totals.sent();
        if (own) {
            title.setText(totals.sending() ? ChatFormat.fill(texts.getFileGroupSendingText(), count)
                    : sent >= count ? ChatFormat.fill(texts.getFileGroupSentText(), count)
                    : ChatFormat.fill(texts.getFileGroupPartlySentText(), sent, count));
        } else {
            title.setText(filesText(texts, present.size(), count));
        }
        counter.setVisible(own && totals.sending());
        counter.setText(ChatFormat.fill(texts.getFileGroupCounterText(), sent, count));
        bar.setVisible(totals.moving());
        bar.setProgress(totals.progress());
        notSent.setVisible(!totals.moving() && totals.unsent() > 0);
        notSent.setText(ChatFormat.fill(texts.getFileGroupNotSentText(), totals.unsent()));
        Offered offered = Offered.of(view, totals);
        cancelAll.setVisible(offered.cancelAll());
        retryAll.setVisible(offered.retryAll());
        saveAll.setVisible(offered.saveAll());
        dismiss.setVisible(offered.dismiss());
        showSummary(present, own && totals.sending(), tilesToo);
    }

    /**
     * The title of a group of files another member sent, which the bar of the important messages shows too: how many
     * files it has, <i>3 of 22 files</i> while fewer are there.
     *
     * @param there how many of its files are there, the deleted ones left out
     * @param count how many files the group has
     */
    static String filesText(ChatTexts texts, int there, int count) {
        return there < count ? ChatFormat.fill(texts.getFileGroupPartlyThereText(), there, count)
                : ChatFormat.fill(texts.getFileGroupText(), count);
    }

    /**
     * Shows the placeholder of a deleted message in the bubble, with the time of the last deletion, for a group whose
     * members are all deleted, no upload left; the header's actions with it go.
     */
    private void showDeleted() {
        placeholder.setText(ChatFormat.fill(texts.getDeletedText(), ChatFormat.time(texts, row.lastDeletion())));
        emptyTiles(0);
        for (Button action : List.of(cancelAll, retryAll, saveAll, dismiss)) {
            action.setVisible(false);
        }
        bubble.getChildren().setAll(placeholder);
        bubble.pseudoClassStateChanged(PLACEHOLDER, true);
    }

    /**
     * Shows the tiles of a group up to the tile limit; above it the summary, folded with the line of the current file
     * while the reader's group sends, or unfolded with the tiles in the scroll area; the tiles themselves only when
     * asked to. An important group's sign stands below them.
     */
    private void showSummary(List<Member> present, boolean sending, boolean tilesToo) {
        int count = row.group().count();
        boolean summary = summary(view, row);
        boolean unfolded = summary && view.isUnfolded(row.group().id());
        ChatFile now = summary && !unfolded && sending ? row.currentUpload() : null;
        if (now != null) {
            current.setText(ChatFormat.fill(texts.getFileGroupCurrentFileText(), now.getName(),
                    TransferStates.line(now.getTransfer(), texts)));
        }
        toggle.setText(unfolded ? texts.getFileGroupShowFewerText()
                : ChatFormat.fill(texts.getFileGroupShowAllText(), count));
        scroll.unfold(unfolded);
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
        if (!sign.isEmpty()) {
            parts.add(sign);
        }
        if (!content.getChildren().equals(parts)) {
            content.getChildren().setAll(parts);
        }
        if (!summary || unfolded) {
            if (tilesToo) {
                showTiles(present);
            }
        } else {
            emptyTiles(0);
        }
    }

    /** Shows a tile per member present, in the members' order. */
    private void showTiles(List<Member> present) {
        while (madeTiles.size() < present.size()) {
            madeTiles.add(new FileTile(view));
        }
        List<FileTile> shown = madeTiles.subList(0, present.size());
        if (!tiles.getChildren().equals(shown)) {
            tiles.getChildren().setAll(shown);
        }
        for (int i = 0; i < present.size(); i++) {
            Member member = present.get(i);
            shown.get(i).show(member.file(),
                    member instanceof ConversationRow.Message(ChatMessage message) ? message : null, isOwn());
        }
        emptyTiles(present.size());
        filledTiles = present.size();
    }

    /**
     * Lets the tiles from an index on hold nothing of a file or a message, since the card does not show them, so that
     * it holds on to no file of a group it showed before or a file the group no longer holds.
     */
    private void emptyTiles(int from) {
        for (int i = from; i < filledTiles; i++) {
            madeTiles.get(i).show(null, null, false);
        }
        filledTiles = Math.min(filledTiles, from);
    }
}
