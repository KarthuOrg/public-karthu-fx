package org.karthu.fx.showcase.controller.showcase;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.util.Duration;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.form.Form;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel.Entry;
import org.karthu.fx.showcase.viewmodel.NamedRecord;
import org.karthu.fx.showcase.viewmodel.ServerAnswer;

import java.util.function.Consumer;

/**
 * Showcase page of the form: an example window with a list of records on the left and the form of the selected one
 * beside it, as an application places the two. The user chooses between three examples: a form of one page, one with
 * tabs, and one with controls that are no form inputs. What an example does is its view model's, the page only connects
 * it.
 */
public class FormShowcaseController {

    /** As wide as a side panel or a small window. */
    private static final double NARROW = 420;
    /** How long the pretended server takes. */
    private static final Duration SERVER_TIME = Duration.millis(900);
    /** What there is to try in every example while it is read-only. */
    private static final String READ_ONLY_HINT = "Every value can be read and copied, and none changed: Save, Discard"
            + " and the marks of required fields are gone, and nobody asks who leaves. Switch it off, and what was"
            + " changed before is still there.";
    /** What there is to try in every example while it has no footer. */
    private static final String WITHOUT_FOOTER_HINT = "Each right value applies by itself, as in a program's settings:"
            + " a text as you leave its field, a switch or a choice at once. A wrong one stays in its field with its"
            + " message until you put it right.";

    /**
     * An example as the page shows it. Each keeps its list and its form while the user looks at the other.
     *
     * @param name        what the choice calls it
     * @param newName     what the button for a new record says
     * @param hint        what there is to try
     * @param records     the list on the left
     * @param newRecord   what that button does
     * @param newInDialog makes a new record in a dialog, null where the button for a new record does
     * @param form        the form beside the list
     * @param lastApplied says what was applied last while the form has no footer
     */
    private record Example(String name, String newName, String hint, ListView<?> records, Runnable newRecord,
                           Runnable newInDialog, Form form, ReadOnlyStringProperty lastApplied) {

        @Override
        public String toString() {
            return name;
        }
    }

    @FXML private ComboBox<Example> example;
    @FXML private Label hint;
    @FXML private ComboBox<ServerAnswer> serverAnswer;
    @FXML private ToggleSwitch narrowPlace;
    @FXML private ToggleSwitch readOnly;
    @FXML private ToggleSwitch withoutFooter;
    @FXML private Label lastApplied;
    @FXML private BorderPane exampleWindow;
    @FXML private BorderPane recordSide;
    @FXML private Button newRecord;
    @FXML private Button newRecordInDialog;

    private final Consumer<Runnable> server;

    /**
     * Creates the controller of the page, whose pretended server takes a moment.
     */
    public FormShowcaseController() {
        this(FormShowcaseController::afterAMoment);
    }

    /**
     * Creates the controller of a page whose pretended server has a time of its own, for a test.
     *
     * @param server runs what the server does, once it is its time
     */
    FormShowcaseController(Consumer<Runnable> server) {
        this.server = server;
    }

    private static void afterAMoment(Runnable work) {
        PauseTransition pause = new PauseTransition(SERVER_TIME);
        pause.setOnFinished(event -> work.run());
        pause.play();
    }

    @FXML
    private void initialize() {
        serverAnswer.getItems().setAll(ServerAnswer.values());
        example.getItems().addAll(
                exampleOf("Mail server", "Change a field and save with Ctrl+S, or choose another record, and the form"
                        + " asks. Empty the host and save, and it says what to fix. Another encryption brings its"
                        + " usual port. Send a test mail before you save, and choose above what the server answers; no"
                        + " mail is sent. The same form makes a new record in a dialog, too.",
                        FormShowcaseViewModel.mailServers(server), true),
                exampleOf("SFTP connection", "Save a new connection at once: the list names what is missing, tab by"
                        + " tab, and a link leads to it. Ctrl+Page Down goes to the next tab, back to the field you"
                        + " were in there. Test connection asks for the tab Connection alone; choose above what the"
                        + " server answers. Warehouse takes most of its values from variables, which the icon in a"
                        + " field offers, and one of them is gone.",
                        FormShowcaseViewModel.sftpConnections(server), true),
                // A user has more to it than one begins by the way beside the list.
                exampleOf("User", "Choose a role on the tab Permissions and change a tick: the role is"
                        + " Custom then. Let the account end before it begins. Give a new user a name that somebody"
                        + " has, such as anna.keller, and create them from another tab: the server's answer leads back"
                        + " to the field.",
                        FormShowcaseViewModel.users(server), false));
        // For the example that shows: the changes of another one would apply where nobody sees it.
        readOnly.selectedProperty().addListener((observable, before, on) ->
                example.getValue().form().setReadOnly(on));
        withoutFooter.selectedProperty().addListener((observable, before, on) ->
                example.getValue().form().setFooterVisible(!on));
        lastApplied.visibleProperty().bind(withoutFooter.selectedProperty());
        // Who cannot change a record makes no new one either.
        newRecord.disableProperty().bind(readOnly.selectedProperty());
        newRecordInDialog.disableProperty().bind(readOnly.selectedProperty());
        example.valueProperty().addListener((observable, before, chosen) -> show(chosen));
        example.getSelectionModel().selectFirst();
        // Last: it asks the example that is chosen, and before this there was none.
        hint.textProperty().bind(Bindings.createStringBinding(this::whatToTry,
                example.valueProperty(), readOnly.selectedProperty(), withoutFooter.selectedProperty()));
    }

    private String whatToTry() {
        if (readOnly.isSelected()) {
            return READ_ONLY_HINT;
        }
        return withoutFooter.isSelected() ? WITHOUT_FOOTER_HINT : example.getValue().hint();
    }

    private void show(Example chosen) {
        newRecord.setText(chosen.newName());
        newRecord.setOnAction(event -> chosen.newRecord().run());
        newRecordInDialog.setOnAction(event -> chosen.newInDialog().run());
        newRecordInDialog.setVisible(chosen.newInDialog() != null);
        newRecordInDialog.setManaged(chosen.newInDialog() != null);
        readOnly.setSelected(chosen.form().isReadOnly());
        withoutFooter.setSelected(!chosen.form().isFooterVisible());
        lastApplied.textProperty().bind(chosen.lastApplied());
        recordSide.setCenter(chosen.records());
        exampleWindow.setCenter(chosen.form());
    }

    /** Connects an example, whose new records stand in the form beside the list too or in a dialog alone. */
    private <R extends NamedRecord> Example exampleOf(String name, String hint, FormShowcaseViewModel<R> viewModel,
                                                      boolean newBesideTheList) {
        Form form = viewModel.getForm();
        BorderPane.setAlignment(form, Pos.TOP_LEFT);
        form.maxWidthProperty().bind(Bindings.when(narrowPlace.selectedProperty())
                .then(NARROW).otherwise(Double.MAX_VALUE));
        // One choice for all examples.
        serverAnswer.valueProperty().bindBidirectional(viewModel.serverAnswerProperty());

        ListView<Entry<R>> records = new ListView<>(viewModel.getEntries());
        records.setId("recordList");
        records.setStyle("-fx-border-width: 1 0 0 0;");
        records.setCellFactory(list -> new RecordCell<>());
        records.getSelectionModel().selectedItemProperty().addListener((observable, before, entry) -> {
            if (entry != null && entry != viewModel.shownProperty().get()) {
                // Not within the change of the selection, which the list has to finish first.
                Platform.runLater(() -> leaveFor(viewModel, records, entry));
            }
        });
        viewModel.shownProperty().addListener((observable, before, entry) ->
                records.getSelectionModel().select(entry));
        records.getSelectionModel().select(viewModel.shownProperty().get());
        Runnable inDialog = () -> makeNew(viewModel);
        return new Example(name, viewModel.getNewName(), hint, records,
                newBesideTheList ? viewModel::showNew : inDialog, newBesideTheList ? inDialog : null, form,
                viewModel.lastAppliedProperty());
    }

    /** Makes a record in a dialog, and goes on to the one that was made. */
    private <R extends NamedRecord> void makeNew(FormShowcaseViewModel<R> viewModel) {
        if (viewModel.newDialog(exampleWindow.getScene().getWindow()).showAndWait()) {
            viewModel.show(viewModel.getEntries().getLast());
        }
    }

    /** The list goes on to mark the record the form shows until the reader left it: they may stay. */
    private static <R extends NamedRecord> void leaveFor(FormShowcaseViewModel<R> viewModel, ListView<Entry<R>> records,
                                                        Entry<R> entry) {
        records.getSelectionModel().select(viewModel.shownProperty().get());
        viewModel.show(entry);
    }

    /** Names a record, also after a save gave it another name. */
    private static final class RecordCell<R extends NamedRecord> extends ListCell<Entry<R>> {

        @Override
        protected void updateItem(Entry<R> entry, boolean empty) {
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
