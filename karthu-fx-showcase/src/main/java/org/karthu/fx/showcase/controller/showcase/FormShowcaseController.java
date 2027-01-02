package org.karthu.fx.showcase.controller.showcase;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.form.Form;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel.Entry;
import org.karthu.fx.showcase.viewmodel.ServerAnswer;

/**
 * Showcase page of the form: an example window with a list of records on the left and the form of the selected one
 * beside it, as an application places the two. What the page does is its view model's, the page only connects it.
 */
public class FormShowcaseController {

    /** As wide as a side panel or a small window. */
    private static final double NARROW = 420;

    @FXML private ComboBox<ServerAnswer> serverAnswer;
    @FXML private ToggleSwitch narrowPlace;
    @FXML private BorderPane exampleWindow;
    @FXML private ListView<Entry> recordList;

    private final FormShowcaseViewModel viewModel = new FormShowcaseViewModel();

    @FXML
    private void initialize() {
        Form form = viewModel.getForm();
        exampleWindow.setCenter(form);
        BorderPane.setAlignment(form, Pos.TOP_LEFT);
        form.maxWidthProperty().bind(Bindings.when(narrowPlace.selectedProperty())
                .then(NARROW).otherwise(Double.MAX_VALUE));
        serverAnswer.getItems().setAll(ServerAnswer.values());
        serverAnswer.valueProperty().bindBidirectional(viewModel.serverAnswerProperty());
        recordList.setItems(viewModel.getEntries());
        recordList.setCellFactory(list -> new RecordCell());
        recordList.getSelectionModel().selectedItemProperty().addListener((observable, before, entry) -> {
            if (entry != null && entry != viewModel.shownProperty().get()) {
                // Not within the change of the selection, which the list has to finish first.
                Platform.runLater(() -> leaveFor(entry));
            }
        });
        viewModel.shownProperty().addListener((observable, before, entry) -> select(entry));
        select(viewModel.shownProperty().get());
    }

    /** The list goes on to mark the record the form shows until the reader left it: they may stay. */
    private void leaveFor(Entry entry) {
        select(viewModel.shownProperty().get());
        viewModel.show(entry);
    }

    /** Marks the record the form shows. */
    private void select(Entry entry) {
        recordList.getSelectionModel().select(entry);
    }

    @FXML
    private void showNew() {
        viewModel.showNew();
    }

    /** Names a record, also after a save gave it another name. */
    private static final class RecordCell extends ListCell<Entry> {

        @Override
        protected void updateItem(Entry entry, boolean empty) {
            super.updateItem(entry, empty);
            textProperty().unbind();
            if (empty || entry == null) {
                setText(null);
            } else {
                textProperty().bind(entry.nameProperty());
            }
        }
    }
}
