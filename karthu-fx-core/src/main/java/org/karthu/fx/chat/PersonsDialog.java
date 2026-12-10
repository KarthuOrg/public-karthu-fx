package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A small dialog that asks for persons to choose from those the host gives, and with them for a name: the chat list's
 * <i>New room</i>, a name and the persons to invite, and an action {@link ChatAction.AskPersons}, the persons alone.
 * It looks like a {@link org.karthu.fx.dialog.CustomDialog}: the header with the icon and the title, the content, the
 * button bar of <i>Cancel</i> and the button that confirms, which is the default and enabled once there is a name, and
 * for the persons alone once one is chosen. The confirming button hands the name, without the whitespace around it,
 * and the persons chosen, in the host's order; <i>Cancel</i>, Escape and the window's close button hand nothing.
 *
 * <p>The owner of the dialog opens it with {@code show()}, so nothing waits for the answer, and only while a window
 * shows. Elsewhere, as in the tests, it is built without showing and answered through its controls, through
 * {@link #stage()}.
 */
final class PersonsDialog {

    /** The width of the dialog's content. */
    private static final double WIDTH = 400;
    /** The height the list of persons scrolls beyond. */
    private static final double PERSONS_HEIGHT = 240;

    private final Stage stage = new Stage();
    private final TextField name;
    private final List<CheckBox> choices = new ArrayList<>();
    /** Learns that the dialog ended, by either button or by its window's closing. */
    private final Runnable ended;
    private boolean over;

    /**
     * Builds the dialog.
     *
     * @param owner       the window the dialog belongs to, null for none
     * @param styleClass  the dialog's own style class beside {@code custom-dialog} and {@code chat-persons-dialog}
     * @param title       the dialog's title
     * @param nameLabel   the label of the name field; null to ask for persons alone
     * @param personsText the label of the persons
     * @param persons     the persons to choose from, in their order
     * @param texts       the chat's texts, for <i>Cancel</i>
     * @param confirmText the text of the confirming button
     * @param then        gets the name, null for persons alone, and the persons chosen, once the reader confirms
     * @param ended       learns that the dialog ended, once, before the confirmed answer goes to {@code then}
     */
    PersonsDialog(Window owner, String styleClass, String title, String nameLabel, String personsText,
                  List<ChatPerson> persons, ChatTexts texts, String confirmText,
                  BiConsumer<String, List<ChatPerson>> then, Runnable ended) {
        this.ended = ended;
        stage.initStyle(StageStyle.DECORATED);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
            if (owner instanceof Stage ownerStage) {
                stage.getIcons().addAll(ownerStage.getIcons());
            }
        }
        stage.setTitle(title);
        VBox content = new VBox(8);
        content.getStyleClass().add("custom-dialog-content");
        content.setPadding(new Insets(12, 15, 16, 15));
        VBox.setVgrow(content, Priority.ALWAYS);
        if (nameLabel != null) {
            name = new TextField();
            name.getStyleClass().add("chat-persons-name");
            content.getChildren().addAll(label(nameLabel), name);
        } else {
            name = null;
        }
        VBox list = new VBox(6);
        list.getStyleClass().add("chat-persons-list");
        for (ChatPerson person : persons) {
            CheckBox choice = new CheckBox(person.getDisplayName());
            choice.getStyleClass().add("chat-persons-choice");
            choice.setUserData(person);
            choices.add(choice);
            list.getChildren().add(choice);
        }
        if (!persons.isEmpty()) {
            ScrollPane scroll = new ScrollPane(list);
            scroll.getStyleClass().add("chat-persons-scroll");
            scroll.setFitToWidth(true);
            scroll.setMaxHeight(PERSONS_HEIGHT);
            Label personsLabel = label(personsText);
            if (name != null) {
                VBox.setMargin(personsLabel, new Insets(6, 0, 0, 0));
            }
            content.getChildren().addAll(personsLabel, scroll);
        }

        Button cancel = button("chat-persons-cancel", texts.cancelActionTextProperty());
        cancel.setCancelButton(true);
        cancel.setOnAction(event -> end());
        Button confirm = button("chat-persons-ok", null);
        confirm.setText(confirmText);
        confirm.getStyleClass().add("primary-button");
        confirm.setDefaultButton(true);
        confirm.disableProperty().bind(missing());
        confirm.setOnAction(event -> {
            if (confirm.isDisabled()) {
                return;
            }
            end();
            then.accept(name == null ? null : name.getText().strip(), chosen());
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, confirm);
        buttons.getStyleClass().add("custom-dialog-button-bar");
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(8, 15, 8, 15));

        VBox root = new VBox(header(title), content, buttons);
        root.getStyleClass().addAll("custom-dialog", "chat-persons-dialog", styleClass);
        root.setPrefWidth(WIDTH);
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        stage.setScene(scene);
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> end());
        if (owner != null) {
            stage.setOnShown(event -> {
                stage.setX(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2);
                stage.setY(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2);
            });
            if (name != null) {
                stage.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> name.requestFocus());
            }
        }
    }

    /** The dialog's window. */
    Stage stage() {
        return stage;
    }

    /** Ends the dialog, once: closes its window and says so. */
    private void end() {
        if (over) {
            return;
        }
        over = true;
        stage.close();
        ended.run();
    }

    /** Whether the dialog lacks what its confirming button needs: a name, or for the persons alone a person. */
    private BooleanBinding missing() {
        if (name != null) {
            return Bindings.createBooleanBinding(() -> name.getText() == null || name.getText().isBlank(),
                    name.textProperty());
        }
        return Bindings.createBooleanBinding(() -> choices.stream().noneMatch(CheckBox::isSelected),
                choices.stream().map(CheckBox::selectedProperty).toArray(javafx.beans.Observable[]::new));
    }

    /** The persons chosen, in the host's order. */
    private List<ChatPerson> chosen() {
        return choices.stream()
                .filter(CheckBox::isSelected)
                .map(choice -> (ChatPerson) choice.getUserData())
                .toList();
    }

    /** A label of the content. */
    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("chat-persons-label");
        return label;
    }

    /** The header of the dialog, as a custom dialog's: the people and the title. */
    private static HBox header(String title) {
        FontIcon icon = FontIcon.of(BootstrapIcons.PEOPLE, 24);
        icon.getStyleClass().addAll("custom-dialog-icon", "custom-dialog-icon-input");
        Label label = new Label(title);
        label.getStyleClass().add("custom-dialog-title");
        HBox header = new HBox(10, icon, label);
        header.getStyleClass().add("custom-dialog-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 15, 10, 15));
        return header;
    }

    /** A button of the button bar, with its text when it follows one. */
    private static Button button(String styleClass, ObservableValue<String> text) {
        Button button = new Button();
        button.getStyleClass().addAll("custom-dialog-button", styleClass);
        if (text != null) {
            button.textProperty().bind(text);
        }
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }
}
