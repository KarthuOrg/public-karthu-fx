package org.karthu.fx.chat;

import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.form.SearchInput;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The page of the tab <i>Files</i>: every {@linkplain ChatRoom#getFiles() file of the open room} in a table, a search
 * field above it that narrows the table by the files' names, <i>Share a file</i> beside the field, and under the table
 * the line of the reader's storage use while the model knows it.
 *
 * <p>The table has a column per name, sender, time shared, size and state, sorted by the time, newest first, until the
 * reader sorts by another column; every column sorts, a file of the same value as another after the newer one. The
 * state is a {@link FileCard} {@linkplain FileCard#inRow(ChatView) in the row}, with the same lines and actions as the
 * file's card in the conversation. The table follows the room's list, and every file's transfer, saved path and
 * sender's display name, also in its order.
 *
 * <p>It follows the room's list through a weak listener; its own copy of the list, which watches the files, is emptied
 * when another room opens, so the host's files hold on to nothing of the view's beyond that copy.
 */
final class FilesTab extends VBox {

    /** The widest a tooltip of the name and the details gets before it wraps. */
    private static final double TOOLTIP_WIDTH = 380;
    /** The preferred widths of the columns, the state's taking the rest of the table's width. */
    private static final double NAME_WIDTH = 260;
    private static final double SENDER_WIDTH = 120;
    private static final double DATE_WIDTH = 140;
    private static final double SIZE_WIDTH = 80;
    private static final double STATE_WIDTH = 280;

    private final ChatView view;
    private final ChatTexts texts;
    private final SearchInput search = new SearchInput();
    private final TableView<ChatFile> table = new TableView<>();
    private final Label placeholder = new Label();
    /**
     * The files of the open room, kept equal to the room's list: a list of the view's own, whose extractor reports a
     * change of a file's transfer, saved path or sender's display name, so that the table sorts and shows it anew.
     */
    private final ObservableList<ChatFile> files = FXCollections.observableArrayList(
            file -> new Observable[]{file.transferProperty(), file.savedToProperty(),
                    file.getSender().displayNameProperty()});
    private final FilteredList<ChatFile> found = new FilteredList<>(files);
    private final ListChangeListener<ChatFile> roomFilesListener = this::roomFilesChanged;
    private final WeakListChangeListener<ChatFile> weakRoomFilesListener =
            new WeakListChangeListener<>(roomFilesListener);
    /** The files of the room shown, the host's list; null while no room is open. */
    private ObservableList<ChatFile> roomFiles;
    /** Writes the table's sizes and times anew when their units or patterns change. */
    private final Watch formatsWatch = new Watch(table::refresh);

    FilesTab(ChatView view) {
        this.view = view;
        this.texts = view.getModel().getTexts();
        getStyleClass().add("chat-files");
        HBox toolbar = new HBox(searchField(), spacer(), shareButton());
        toolbar.getStyleClass().add("chat-files-toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().addAll(toolbar, table(), storageLine());
        formatsWatch.values(ChatFormat.formatTexts(texts));
    }

    /** Shows the files of another room, or none, with the search emptied. */
    void show(ChatRoom room) {
        if (roomFiles != null) {
            roomFiles.removeListener(weakRoomFilesListener);
        }
        roomFiles = room == null ? null : room.getFiles();
        search.setText("");
        if (roomFiles == null) {
            files.clear();
        } else {
            files.setAll(roomFiles);
            roomFiles.addListener(weakRoomFilesListener);
        }
    }

    /** Puts the keyboard focus into the search field and selects its text. */
    void focusSearch() {
        search.requestFocus();
        search.getTextField().selectAll();
    }

    /** Brings a change of the room's list into the view's copy, part by part, so the table keeps its selection. */
    private void roomFilesChanged(ListChangeListener.Change<? extends ChatFile> change) {
        while (change.next()) {
            if (change.wasPermutated()) {
                files.setAll(roomFiles);
                return;
            }
            if (change.wasRemoved()) {
                files.remove(change.getFrom(), change.getFrom() + change.getRemovedSize());
            }
            if (change.wasAdded()) {
                files.addAll(change.getFrom(), change.getAddedSubList());
            }
        }
    }

    // --- Above the table ---------------------------------------------------------------------------------------------

    /** The search field, which narrows the table by the files' names. */
    private SearchInput searchField() {
        search.getStyleClass().add("chat-files-search");
        search.promptTextProperty().bind(texts.searchFilesTextProperty());
        search.clearTextProperty().bind(texts.clearSearchTextProperty());
        search.matchCountFormatProperty().bind(texts.searchCountTextProperty());
        search.filter(found, ChatFile::getName);
        HBox.setHgrow(search, Priority.ALWAYS);
        return search;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.SOMETIMES);
        return spacer;
    }

    /**
     * <i>Share a file</i>, which chooses files to send into the room as the paperclip does, off without the view's
     * {@code onSendFiles} and while the connection is not there.
     */
    private Button shareButton() {
        Button share = new Button();
        share.getStyleClass().add("chat-files-share");
        FontIcon icon = FontIcon.of(BootstrapIcons.UPLOAD);
        icon.getStyleClass().add("chat-files-share-icon");
        share.setGraphic(icon);
        share.textProperty().bind(texts.shareFileTextProperty());
        share.setMinWidth(Region.USE_PREF_SIZE);
        share.disableProperty().bind(view.onSendFilesProperty().isNull()
                .or(view.getModel().connectedProperty().not()));
        share.setOnAction(event -> view.fileSending().choose());
        return share;
    }

    // --- The table ---------------------------------------------------------------------------------------------------

    /** The table of the files, newest first until the reader sorts by another column. */
    private TableView<ChatFile> table() {
        table.getStyleClass().add("chat-files-table");
        TableColumn<ChatFile, ChatFile> name = column("chat-files-name", texts.fileNameColumnTextProperty(),
                NAME_WIDTH, Comparator.comparing(ChatFile::getName, Collator.getInstance()), NameCell::new);
        TableColumn<ChatFile, ChatFile> sender = column("chat-files-sender", texts.fileSenderColumnTextProperty(),
                SENDER_WIDTH, Comparator.comparing(file -> file.getSender().getDisplayName(), nullsFirstCollator()),
                SenderCell::new);
        TableColumn<ChatFile, ChatFile> date = column("chat-files-date", texts.fileDateColumnTextProperty(),
                DATE_WIDTH, Comparator.comparing(ChatFile::getSharedAt),
                () -> new TextCell(file -> ChatFormat.time(texts, file.getSharedAt())));
        TableColumn<ChatFile, ChatFile> size = column("chat-files-size", texts.fileSizeColumnTextProperty(),
                SIZE_WIDTH, Comparator.comparingLong(ChatFile::getSize),
                () -> new TextCell(file -> ChatFormat.size(texts, file.getSize())));
        TableColumn<ChatFile, ChatFile> state = column("chat-files-state", texts.fileStateColumnTextProperty(),
                STATE_WIDTH, Comparator.comparingInt(FilesTab::stateRank), StateCell::new);
        table.getColumns().setAll(List.of(name, sender, date, size, state));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        SortedList<ChatFile> sorted = new SortedList<>(found);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        date.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().setAll(List.of(date));
        placeholder.getStyleClass().add("chat-files-placeholder");
        placeholder.textProperty().bind(Bindings.createStringBinding(
                () -> files.isEmpty() ? texts.getNoFilesText() : texts.getNoFileFoundText(),
                files, texts.noFilesTextProperty(), texts.noFileFoundTextProperty()));
        table.setPlaceholder(placeholder);
        return table;
    }

    /**
     * A column whose cells show a file, sorted by the comparator and, between files of the same value, newest first.
     */
    private static TableColumn<ChatFile, ChatFile> column(String styleClass, ObservableValue<String> title,
                                                          double width, Comparator<ChatFile> order,
                                                          Supplier<TableCell<ChatFile, ChatFile>> cells) {
        TableColumn<ChatFile, ChatFile> column = new TableColumn<>();
        column.getStyleClass().add(styleClass);
        column.textProperty().bind(title);
        column.setPrefWidth(width);
        column.setReorderable(false);
        column.setCellValueFactory(features -> new ReadOnlyObjectWrapper<>(features.getValue()));
        column.setComparator(order.thenComparing(ChatFile::getSharedAt, Comparator.reverseOrder()));
        column.setCellFactory(table -> cells.get());
        return column;
    }

    /** Names in the order of the reader's language, case and accents as a dictionary orders them; none first. */
    private static Comparator<String> nullsFirstCollator() {
        return Comparator.nullsFirst(Collator.getInstance());
    }

    /**
     * The order of the states: files not saved first, then those whose save failed, those whose save waits or moves,
     * and last the saved ones.
     */
    private static int stateRank(ChatFile file) {
        ChatTransfer transfer = file.getTransfer();
        if (transfer instanceof ChatTransfer.Waiting || transfer instanceof ChatTransfer.Moving
                || transfer instanceof ChatTransfer.WaitingForConnection) {
            return 2;
        }
        if (transfer instanceof ChatTransfer.Failed) {
            return 1;
        }
        return file.getSavedTo() == null ? 0 : 3;
    }

    // --- Under the table ---------------------------------------------------------------------------------------------

    /** The line of the reader's storage use, shown while the model knows both the use and the limit. */
    private Label storageLine() {
        ChatModel model = view.getModel();
        Label storage = new Label();
        storage.getStyleClass().add("chat-storage");
        storage.textProperty().bind(Bindings.createStringBinding(
                () -> ChatFormat.fill(texts.getStorageText(),
                        ChatFormat.size(texts, Math.max(0, model.getStorageUsed())),
                        ChatFormat.size(texts, Math.max(0, model.getStorageLimit()))),
                ChatFormat.formatTextsAnd(texts, model.storageUsedProperty(), model.storageLimitProperty(),
                        texts.storageTextProperty())));
        storage.visibleProperty().bind(model.storageUsedProperty().greaterThanOrEqualTo(0)
                .and(model.storageLimitProperty().greaterThanOrEqualTo(0)));
        storage.managedProperty().bind(storage.visibleProperty());
        return storage;
    }

    // --- The cells ---------------------------------------------------------------------------------------------------

    /** A cell of a text of the file. */
    private static final class TextCell extends TableCell<ChatFile, ChatFile> {

        private final Function<ChatFile, String> text;

        TextCell(Function<ChatFile, String> text) {
            this.text = text;
        }

        @Override
        protected void updateItem(ChatFile file, boolean empty) {
            super.updateItem(file, empty);
            setText(empty || file == null ? null : text.apply(file));
        }
    }

    /**
     * The cell of a file's name: the icon of its type and the name with the search's marks; its tooltip the name with
     * the size and the type.
     */
    private final class NameCell extends TableCell<ChatFile, ChatFile> {

        private final FontIcon icon = new FontIcon();
        private final HBox box = new HBox(icon);
        private final Tooltip tooltip = new Tooltip();

        NameCell() {
            icon.getStyleClass().add("chat-files-icon");
            box.getStyleClass().add("chat-files-name-box");
            box.setAlignment(Pos.CENTER_LEFT);
            // A text flow stretched to the row's height would draw its text at the top, above the other columns.
            box.setFillHeight(false);
            tooltip.setWrapText(true);
            tooltip.setMaxWidth(TOOLTIP_WIDTH);
        }

        @Override
        protected void updateItem(ChatFile file, boolean empty) {
            super.updateItem(file, empty);
            if (empty || file == null) {
                setGraphic(null);
                setTooltip(null);
                return;
            }
            icon.setIconCode(FileCard.icon(file));
            Node name = search.highlight(file.getName());
            box.getChildren().setAll(icon, name);
            setGraphic(box);
            tooltip.setText(file.getName() + "\n" + FileCard.details(file, texts));
            setTooltip(tooltip);
        }
    }

    /**
     * The cell of a file's sender: the display name, the full name and the person name in its tooltip, following the
     * person through weak listeners.
     */
    private final class SenderCell extends TableCell<ChatFile, ChatFile> {

        private final Tooltip tooltip = new Tooltip();
        private final Watch watch = new Watch(this::showSender);
        private ChatPerson sender;

        @Override
        protected void updateItem(ChatFile file, boolean empty) {
            super.updateItem(file, empty);
            watch.clear();
            sender = empty || file == null ? null : file.getSender();
            if (sender != null) {
                watch.values(sender.displayNameProperty(), sender.fullNameProperty(), texts.personTooltipTextProperty());
            }
            showSender();
        }

        private void showSender() {
            setText(sender == null ? null : sender.getDisplayName());
            tooltip.setText(sender == null ? null
                    : ChatFormat.fill(texts.getPersonTooltipText(), sender.getFullName(), sender.getId()));
            setTooltip(sender == null ? null : tooltip);
        }
    }

    /** The cell of a file's state: the file's card in the row, with its line and its actions. */
    private final class StateCell extends TableCell<ChatFile, ChatFile> {

        private final FileCard card = FileCard.inRow(view);

        @Override
        protected void updateItem(ChatFile file, boolean empty) {
            super.updateItem(file, empty);
            card.show(empty ? null : file);
            setGraphic(empty || file == null ? null : card);
        }
    }
}
