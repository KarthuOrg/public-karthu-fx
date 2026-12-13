package org.karthu.fx.chat;

import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The frame of a dialog the chat builds by hand, in the look of a {@link org.karthu.fx.dialog.CustomDialog}: a modal,
 * decorated window of its own that takes its owner's icons and opens centred on it, themed; the header with the
 * dialog's icon and title ({@code custom-dialog-header}, {@code custom-dialog-icon}, {@code custom-dialog-title}), the
 * content ({@code custom-dialog-content}) that the dialog fills, and the button bar ({@code custom-dialog-button-bar})
 * with its buttons at the right. The window's title and the header's follow the same text. The room's settings and
 * the dialogs of persons share it, so they look and behave alike.
 *
 * <p>Enter presses the default button of the button bar also while a choice has the focus, a check box or a radio
 * button: on Windows and Linux JavaFX gives such a control the Enter, which ticks or picks it, so a reader who clicked
 * a choice and pressed Enter to confirm, or to cancel where <i>Cancel</i> is the default, would change the choice
 * instead. Space stays the choices' key, and a disabled default button does nothing, as its own Enter does.
 */
final class DialogFrame {

    private final Stage stage = new Stage();
    private final VBox content;
    private final HBox buttons;

    /**
     * Builds the frame, its window not shown.
     *
     * @param owner        the window the dialog belongs to, null for none
     * @param icon         the header's icon
     * @param title        the dialog's title, in the window's frame and the header
     * @param width        the width the dialog's content prefers
     * @param spacing      the space between the content's nodes
     * @param styleClasses the dialog's own style classes beside {@code custom-dialog}
     */
    DialogFrame(Window owner, Ikon icon, ObservableValue<String> title, double width, double spacing,
                String... styleClasses) {
        stage.initStyle(StageStyle.DECORATED);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
            if (owner instanceof Stage ownerStage) {
                stage.getIcons().addAll(ownerStage.getIcons());
            }
            stage.setOnShown(event -> {
                stage.setX(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2);
                stage.setY(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2);
            });
        }
        stage.titleProperty().bind(title);
        content = new VBox(spacing);
        content.getStyleClass().add("custom-dialog-content");
        content.setPadding(new Insets(12, 15, 16, 15));
        VBox.setVgrow(content, Priority.ALWAYS);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        buttons = new HBox(10, spacer);
        buttons.getStyleClass().add("custom-dialog-button-bar");
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(8, 15, 8, 15));
        VBox root = new VBox(header(icon, title), content, buttons);
        root.getStyleClass().add("custom-dialog");
        root.getStyleClass().addAll(styleClasses);
        root.setPrefWidth(width);
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::enterOnAChoice);
        stage.setScene(scene);
    }

    /** The dialog's window. */
    Stage stage() {
        return stage;
    }

    /** The content between the header and the button bar, which the dialog fills. */
    VBox content() {
        return content;
    }

    /** Puts buttons at the right of the button bar, after those there. */
    void addButtons(Button... added) {
        buttons.getChildren().addAll(added);
    }

    /**
     * Presses the default button of the button bar for Enter without a modifier on a check box or a radio button,
     * which would otherwise tick or pick itself. A focused button and a text field keep their own Enter.
     */
    private void enterOnAChoice(KeyEvent event) {
        boolean onAChoice = event.getTarget() instanceof CheckBox || event.getTarget() instanceof ToggleButton;
        if (event.getCode() != KeyCode.ENTER || !onAChoice || event.isShiftDown() || event.isControlDown()
                || event.isAltDown() || event.isMetaDown()) {
            return;
        }
        event.consume();
        buttons.getChildren().stream()
                .filter(node -> node instanceof Button button && button.isDefaultButton())
                .map(Button.class::cast)
                .findFirst()
                // A disabled button does not fire.
                .ifPresent(Button::fire);
    }

    /** A button of the button bar, also {@code custom-dialog-button}, with its text when it follows one. */
    static Button button(String styleClass, ObservableValue<String> text) {
        Button button = new Button();
        button.getStyleClass().addAll("custom-dialog-button", styleClass);
        if (text != null) {
            button.textProperty().bind(text);
        }
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    /** The header of the dialog, as a custom dialog's: the icon and the title. */
    private static HBox header(Ikon icon, ObservableValue<String> title) {
        FontIcon graphic = FontIcon.of(icon, 24);
        graphic.getStyleClass().addAll("custom-dialog-icon", "custom-dialog-icon-input");
        Label label = new Label();
        label.getStyleClass().add("custom-dialog-title");
        label.textProperty().bind(title);
        HBox header = new HBox(10, graphic, label);
        header.getStyleClass().add("custom-dialog-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 15, 10, 15));
        return header;
    }
}
