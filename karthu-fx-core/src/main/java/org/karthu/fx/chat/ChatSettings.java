package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.PathInput;
import org.karthu.fx.form.PathMode;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The small dialog of a room's settings, which the settings button in the chat view's header opens, in the chat's
 * {@link DialogFrame}. While the view saves files, it holds the setting <i>Save files</i>; while the model has
 * {@linkplain ChatModel#getSounds() sounds}, the setting of the room's sound after it; and after both the
 * {@linkplain SettingsActions room's actions}: the members while the room has member lines, and the room's own actions
 * in a group of their own while it has room actions.
 *
 * <p>The setting <i>Save files</i>: <i>Ask each time</i> or <i>Into this folder</i>, with a folder field below them
 * that is enabled only for the folder. It starts from the room's {@linkplain ChatRoom#saveModeProperty() save mode} and
 * {@linkplain ChatRoom#saveFolderProperty() save folder}; <i>OK</i>, its default button, writes the mode, and for
 * <i>Into this folder</i> the field's folder, which must be an absolute path for <i>OK</i> to be enabled. <i>Ask each
 * time</i> keeps the room's folder, where the save dialog then starts. <i>Cancel</i>, Escape and the window's close
 * button leave the save setting as it was. The members' and the room's actions apply at once, as the reader chooses
 * them: <i>Cancel</i> takes none of them back. Without the save setting the dialog has one button, <i>Close</i>, the
 * default, which Escape presses too.
 *
 * <p>The setting of the sound: the dropdown of the model's sounds, whose empty entry <i>No sound</i> keeps the room
 * silent, and the volume. Choosing a sound or letting go of the volume plays it, through the model's
 * {@linkplain ChatModel#getSoundPlayer() player} and also while every sound is
 * {@linkplain ChatModel#soundsOffProperty() off}, which the block says in a line of its own. <i>OK</i> writes both
 * into the room, the empty entry as {@link ChatSound#NONE}; <i>Cancel</i>, Escape and the window's close button leave
 * both as they were, as they leave the save setting.
 *
 * <p>The dialog belongs to its room: it closes when the room is no longer the open room, when it leaves the model's
 * rooms, and when it has nothing left to show, no save setting and neither member lines nor room actions, such as
 * after <i>Leave room</i> or <i>Delete room</i>.
 *
 * <p>The view opens it with {@code show()}, so nothing waits for the answer, and only while the view lies in a shown
 * window. Elsewhere, as in the tests, it is built without showing and answered through its controls, through the
 * window {@link #stage()} returns.
 */
final class ChatSettings {

    /** The width of the dialog's content. */
    private static final double WIDTH = 440;
    /** How far the folder field lies in from the choices, under the text of <i>Into this folder</i>. */
    private static final double FIELD_INDENT = 26;

    private final ChatView view;
    /** The dialog shown at the moment, null while none. */
    private Stage stage;
    /** The room of the dialog shown at the moment, null while none. */
    private ChatRoom room;
    /** Whether the room of the dialog was among the model's rooms when it opened. */
    private boolean listed;
    /** Whether the dialog shown holds the save setting. */
    private boolean saving;
    /** Whether the dialog shown holds the setting of the room's sound. */
    private boolean sounding;
    /**
     * The room's actions in the dialog shown, null while none: held here while the dialog shows, since their listeners
     * on the room's lists live only as long as they do.
     */
    private SettingsActions actions;
    /** Watches the open room and the model's rooms while a dialog shows, through weak listeners. */
    private final Watch roomWatch = new Watch(this::closeWhenGone);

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
        DialogFrame frame = new DialogFrame(owner, BootstrapIcons.GEAR,
                filled(texts.chatSettingsTitleTextProperty(), room), WIDTH, 10, "chat-settings");
        Stage dialog = frame.stage();
        VBox content = frame.content();
        boolean withSaveSetting = view.getOnSave() != null;
        boolean withSoundSetting = !view.getModel().getSounds().isEmpty();
        SettingsActions groups =
                new SettingsActions(view, room, withSaveSetting || withSoundSetting, this::closeWhenGone);
        List<Runnable> writes = new ArrayList<>();
        ObservableValue<Boolean> incomplete = withSaveSetting ? saveSetting(frame, room, writes) : null;
        if (withSoundSetting) {
            soundSetting(frame, room, writes);
        }
        if (writes.isEmpty()) {
            Button close = DialogFrame.button("chat-settings-close", texts.closeSettingsTextProperty());
            close.setDefaultButton(true);
            close.setCancelButton(true);
            close.setOnAction(event -> close(dialog));
            frame.addButtons(close);
        } else {
            writeButtons(frame, dialog, writes, incomplete);
        }
        content.getChildren().addAll(groups.members(), groups.roomGroup());
        dialog.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> forget(dialog));
        stage = dialog;
        this.room = room;
        listed = view.getModel().getRooms().contains(room);
        saving = withSaveSetting;
        sounding = withSoundSetting;
        actions = groups;
        roomWatch.values(view.getModel().openRoomProperty());
        roomWatch.list(view.getModel().getRooms());
        if (owner != null) {
            dialog.show();
        }
    }

    /**
     * Puts the setting <i>Save files</i> into the dialog and adds what writes it into the room.
     *
     * @return whether the setting is unfinished, which keeps <i>OK</i> disabled
     */
    private ObservableValue<Boolean> saveSetting(DialogFrame frame, ChatRoom room, List<Runnable> writes) {
        ChatTexts texts = view.texts();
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
        frame.content().getChildren().addAll(setting, ask, intoFolder, folder);

        writes.add(() -> {
            if (intoFolder.isSelected()) {
                room.setSaveFolder(absolute(folder).orElseThrow());
                room.setSaveMode(ChatSaveMode.FOLDER);
            } else {
                room.setSaveMode(ChatSaveMode.ASK);
            }
        });
        return Bindings.createBooleanBinding(() -> intoFolder.isSelected() && absolute(folder).isEmpty(),
                intoFolder.selectedProperty(), folder.valueProperty());
    }

    /**
     * Puts the setting of the room's sound into the dialog and adds what writes it into the room: the dropdown of the
     * model's sounds with its empty entry for silence, the volume, and the line that says that every sound is off.
     * The sound is written only for a room that has one or once the reader picked one.
     */
    private void soundSetting(DialogFrame frame, ChatRoom room, List<Runnable> writes) {
        ChatTexts texts = view.texts();
        ChatModel model = view.getModel();
        Label setting = new Label();
        setting.getStyleClass().addAll("custom-dialog-header-text", "chat-settings-label", "chat-settings-sound-label");
        setting.textProperty().bind(texts.notificationSoundTextProperty());

        ComboInput<ChatSound> sound = new ComboInput<>();
        sound.getStyleClass().add("chat-settings-sound");
        sound.getItems().setAll(model.getSounds());
        sound.setDisplayText(ChatSound::name);
        sound.setEmptyAllowed(true);
        sound.emptyTextProperty().bind(texts.noSoundTextProperty());
        sound.setValue(shown(room, model));

        Slider volume = new Slider(0, 100, room.getVolume() * 100);
        volume.getStyleClass().add("chat-settings-volume");
        volume.disableProperty().bind(sound.valueProperty().isNull());
        HBox.setHgrow(volume, Priority.ALWAYS);
        Label volumeName = new Label();
        volumeName.getStyleClass().add("chat-settings-volume-label");
        volumeName.textProperty().bind(texts.volumeTextProperty());
        HBox row = new HBox(volumeName, volume);
        row.getStyleClass().add("chat-settings-volume-row");
        row.setAlignment(Pos.CENTER_LEFT);

        Label off = new Label();
        off.getStyleClass().add("chat-settings-sounds-off");
        off.textProperty().bind(texts.soundsOffTextProperty());
        off.visibleProperty().bind(model.soundsOffProperty());
        off.managedProperty().bind(off.visibleProperty());

        // A room whose reader chose no sound keeps none while the dropdown is untouched: it rings with the first of
        // the model's sounds, also one the application puts first later, rather than with the one shown now.
        boolean[] picked = {room.getNotificationSound() != null};
        sound.valueProperty().addListener((observable, was, now) -> {
            picked[0] = true;
            preview(now, volume);
        });
        previewVolume(volume, sound);
        frame.content().getChildren().addAll(setting, sound, row, off);
        writes.add(() -> {
            if (picked[0]) {
                ChatSound chosen = sound.getValue();
                room.setNotificationSound(chosen == null ? ChatSound.NONE : chosen);
            }
            room.setVolume(volume.getValue() / 100);
        });
    }

    /**
     * The sound the dropdown shows for a room: none for a room set to silence, and the first of the model's sounds,
     * the one that rings for it, for a room whose reader has chosen none or one the model no longer offers.
     */
    private static ChatSound shown(ChatRoom room, ChatModel model) {
        ChatSound chosen = room.getNotificationSound();
        if (ChatSound.NONE.equals(chosen)) {
            return null;
        }
        return model.getSounds().contains(chosen) ? chosen : model.getSounds().getFirst();
    }

    /**
     * Plays the sound once the reader lets go of the volume and it changed: at the end of a drag, after a click on the
     * track, which the slider reports as no change under way, and after a key. The end of a drag arrives twice, from
     * the thumb and as the mouse's release, so the volume last let go of tells whether there is something new to hear.
     * A key released while a drag runs waits for its end.
     */
    private void previewVolume(Slider volume, ComboInput<ChatSound> sound) {
        DoubleProperty settled = new SimpleDoubleProperty(volume.getValue());
        Runnable letGo = () -> {
            if (!volume.isValueChanging() && volume.getValue() != settled.get()) {
                settled.set(volume.getValue());
                preview(sound.getValue(), volume);
            }
        };
        volume.valueChangingProperty().addListener((observable, was, changing) -> {
            if (!changing) {
                letGo.run();
            }
        });
        volume.setOnMouseReleased(event -> letGo.run());
        volume.setOnKeyReleased(event -> letGo.run());
    }

    /** Plays a sound at the volume shown, as a trial run that writes nothing, also while every sound is off. */
    private void preview(ChatSound sound, Slider volume) {
        if (sound != null) {
            view.getModel().getSoundPlayer().play(sound, volume.getValue() / 100);
        }
    }

    /** Puts <i>Cancel</i> and <i>OK</i> under the dialog, where <i>OK</i> writes every setting it holds. */
    private void writeButtons(DialogFrame frame, Stage dialog, List<Runnable> writes,
            ObservableValue<Boolean> incomplete) {
        ChatTexts texts = view.texts();
        Button cancel = DialogFrame.button("chat-settings-cancel", texts.cancelSettingsTextProperty());
        cancel.setCancelButton(true);
        cancel.setOnAction(event -> close(dialog));
        Button ok = DialogFrame.button("chat-settings-ok", texts.applySettingsTextProperty());
        ok.getStyleClass().add("primary-button");
        ok.setDefaultButton(true);
        if (incomplete != null) {
            ok.disableProperty().bind(incomplete);
        }
        ok.setOnAction(event -> {
            writes.forEach(Runnable::run);
            close(dialog);
        });
        frame.addButtons(cancel, ok);
    }

    /**
     * Whether the dialog of a room's settings has something to show: the save setting, the setting of the room's
     * sound, or the room's member lines or room actions. The header shows the settings button for it, and the dialog
     * closes without it.
     *
     * @param saveSetting  whether the dialog holds the save setting
     * @param soundSetting whether the dialog holds the setting of the room's sound
     * @param room         the room, null for none
     */
    static boolean hasSomethingToShow(boolean saveSetting, boolean soundSetting, ChatRoom room) {
        return saveSetting || soundSetting
                || room != null && (!room.getMemberLines().isEmpty() || !room.getRoomActions().isEmpty());
    }

    /**
     * Closes the dialog shown once it no longer belongs to its room: the room is no longer the open room, it left the
     * model's rooms, or the dialog has nothing left to show.
     */
    private void closeWhenGone() {
        if (stage == null || actions == null) {
            return;
        }
        ChatModel model = view.getModel();
        boolean gone = model.getOpenRoom() != room || listed && !model.getRooms().contains(room);
        if (gone || !hasSomethingToShow(saving, sounding, room)) {
            close(stage);
        }
    }

    /** A choice of the setting, with its text. */
    private static RadioButton choice(ToggleGroup group, String styleClass, ObservableValue<String> text) {
        RadioButton choice = new RadioButton();
        choice.getStyleClass().add(styleClass);
        choice.textProperty().bind(text);
        choice.setToggleGroup(group);
        return choice;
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
            room = null;
            actions = null;
            roomWatch.clear();
        }
    }
}
