package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.form.PathInput;
import org.karthu.fx.form.PathMode;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.util.Optional;

/**
 * The small dialog of a room's settings, which the settings button in the chat view's header opens. While the view
 * saves files, it holds the setting <i>Save files</i>, and while the room has member lines or room actions, the
 * {@linkplain MembersSection members section} after it, whose buttons call the host at once. The setting
 * <i>Save files</i>: <i>Ask each time</i> or <i>Into this folder</i>, with a folder field below them that is
 * enabled only for the folder. It starts from the room's {@linkplain ChatRoom#saveModeProperty() save mode} and
 * {@linkplain ChatRoom#saveFolderProperty() save folder}; <i>OK</i>, its default button, writes the mode, and for
 * <i>Into this folder</i> the field's folder, which must be an absolute path for <i>OK</i> to be enabled. <i>Ask each
 * time</i> keeps the room's folder, where the save dialog then starts. <i>Cancel</i>, Escape and the window's close
 * button leave the room as it was.
 *
 * <p>It looks like a {@link org.karthu.fx.dialog.CustomDialog}: the header with the icon and the title, the content,
 * the button bar. The view opens it with {@code show()}, so nothing waits for the answer, and only while the view lies
 * in a shown window. Elsewhere, as in the tests, it is built without showing and answered through its controls,
 * through the window {@link #stage()} returns.
 */
final class ChatSettings {

    /** The width of the dialog's content. */
    private static final double WIDTH = 440;
    /** How far the folder field lies in from the choices, under the text of <i>Into this folder</i>. */
    private static final double FIELD_INDENT = 26;

    private final ChatView view;
    /** The dialog shown at the moment, null while none. */
    private Stage stage;

    ChatSettings(ChatView view) {
        this.view = view;
    }

    /** The window of the dialog shown at the moment, null while none: the tests' seam, since they show no window. */
    Stage stage() {
        return stage;
    }

    /** Opens the dialog of a room's settings, in place of one open before. */
    void open(ChatRoom room) {
        if (stage != null) {
            close(stage);
        }
        if (room == null) {
            return;
        }
        ChatTexts texts = view.texts();
        Window owner = ChatFx.showingWindow(view);
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.DECORATED);
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            dialog.initOwner(owner);
            if (owner instanceof Stage ownerStage) {
                dialog.getIcons().addAll(ownerStage.getIcons());
            }
        }
        StringBinding title = filled(texts.chatSettingsTitleTextProperty(), room);
        dialog.titleProperty().bind(title);

        ToggleGroup choice = new ToggleGroup();
        RadioButton ask = choice(choice, "chat-settings-ask", texts.askEachTimeTextProperty());
        RadioButton intoFolder = choice(choice, "chat-settings-folder", texts.intoFolderTextProperty());
        choice.selectToggle(room.getSaveMode() == ChatSaveMode.FOLDER ? intoFolder : ask);
        PathInput folder = new PathInput();
        folder.getStyleClass().add("chat-settings-path");
        folder.setMode(PathMode.DIRECTORY);
        folder.promptTextProperty().bind(texts.saveFolderPromptTextProperty());
        folder.browseTooltipTextProperty().bind(texts.browseFolderTextProperty());
        folder.titleProperty().bind(filled(texts.saveFolderTitleTextProperty(), room));
        folder.setValue(room.getSaveFolder() == null ? "" : room.getSaveFolder().toString());
        folder.disableProperty().bind(intoFolder.selectedProperty().not());
        VBox.setMargin(folder, new Insets(0, 0, 0, FIELD_INDENT));
        Label setting = new Label();
        setting.getStyleClass().addAll("custom-dialog-header-text", "chat-settings-label");
        setting.textProperty().bind(texts.saveFilesTextProperty());
        boolean saving = view.getOnSave() != null;
        MembersSection members = new MembersSection(view, room);
        VBox content = new VBox(10);
        if (saving) {
            content.getChildren().addAll(setting, ask, intoFolder, folder);
            VBox.setMargin(members, new Insets(10, 0, 0, 0));
        }
        content.getChildren().add(members);
        content.getStyleClass().add("custom-dialog-content");
        content.setPadding(new Insets(12, 15, 16, 15));
        VBox.setVgrow(content, Priority.ALWAYS);

        Button cancel = button("chat-settings-cancel", texts.cancelSettingsTextProperty());
        cancel.setCancelButton(true);
        cancel.setOnAction(event -> close(dialog));
        Button ok = button("chat-settings-ok", texts.applySettingsTextProperty());
        ok.getStyleClass().add("primary-button");
        ok.setDefaultButton(true);
        ok.disableProperty().bind(Bindings.createBooleanBinding(
                () -> saving && intoFolder.isSelected() && absolute(folder).isEmpty(),
                intoFolder.selectedProperty(), folder.valueProperty()));
        ok.setOnAction(event -> {
            if (!saving) {
                close(dialog);
                return;
            }
            if (intoFolder.isSelected()) {
                room.setSaveFolder(absolute(folder).orElseThrow());
                room.setSaveMode(ChatSaveMode.FOLDER);
            } else {
                room.setSaveMode(ChatSaveMode.ASK);
            }
            close(dialog);
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, ok);
        buttons.getStyleClass().add("custom-dialog-button-bar");
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(8, 15, 8, 15));

        VBox root = new VBox(header(title), content, buttons);
        root.getStyleClass().addAll("custom-dialog", "chat-settings");
        root.setPrefWidth(WIDTH);
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        dialog.setScene(scene);
        dialog.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> forget(dialog));
        if (owner != null) {
            dialog.setOnShown(event -> {
                dialog.setX(owner.getX() + (owner.getWidth() - dialog.getWidth()) / 2);
                dialog.setY(owner.getY() + (owner.getHeight() - dialog.getHeight()) / 2);
            });
        }
        stage = dialog;
        if (owner != null) {
            dialog.show();
        }
    }

    /** The header of the dialog, as a custom dialog's: the gear and the title. */
    private static HBox header(StringBinding title) {
        FontIcon icon = FontIcon.of(BootstrapIcons.GEAR, 24);
        icon.getStyleClass().addAll("custom-dialog-icon", "custom-dialog-icon-input");
        Label label = new Label();
        label.getStyleClass().add("custom-dialog-title");
        label.textProperty().bind(title);
        HBox header = new HBox(10, icon, label);
        header.getStyleClass().add("custom-dialog-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 15, 10, 15));
        return header;
    }

    /** A choice of the setting, with its text. */
    private static RadioButton choice(ToggleGroup group, String styleClass,
                                      ObservableValue<String> text) {
        RadioButton choice = new RadioButton();
        choice.getStyleClass().add(styleClass);
        choice.textProperty().bind(text);
        choice.setToggleGroup(group);
        return choice;
    }

    /** A button of the button bar, with its text. */
    private static Button button(String styleClass, ObservableValue<String> text) {
        Button button = new Button();
        button.getStyleClass().addAll("custom-dialog-button", styleClass);
        button.textProperty().bind(text);
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    /** A text of the texts, {@code {0}} filled with the room's title, following both. */
    private static StringBinding filled(ObservableValue<String> text, ChatRoom room) {
        return Bindings.createStringBinding(() -> ChatFormat.fill(text.getValue(), room.getTitle()), text,
                room.titleProperty());
    }

    /** The folder in the field when it holds an absolute path. */
    private static Optional<Path> absolute(PathInput folder) {
        return folder.toPath().filter(Path::isAbsolute);
    }

    /** Closes a dialog, which the view no longer shows. */
    private void close(Stage dialog) {
        dialog.close();
        forget(dialog);
    }

    private void forget(Stage dialog) {
        if (stage == dialog) {
            stage = null;
        }
    }
}
