package org.karthu.fx.showcase.controller.showcase;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import org.karthu.fx.chat.ChatConnection;
import org.karthu.fx.chat.ChatFileSource;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatRingBar;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatSound;
import org.karthu.fx.chat.ChatView;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.showcase.viewmodel.ChatShowcaseViewModel;
import org.karthu.fx.showcase.viewmodel.ChatShowcaseViewModel.LoadDelay;
import org.karthu.fx.showcase.viewmodel.ChatShowcaseViewModel.TransferSpeed;
import org.karthu.fx.sidebar.SideBar;
import org.karthu.fx.sidebar.SideBarTab;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.time.Duration;
import java.time.Instant;

/**
 * Showcase page of the chat: an example window with the chat list in a side bar tab and the chat view beside it, on
 * the model of a {@link ChatShowcaseViewModel simulated host}, which stands for the application and its backend, and
 * the ring bar above them. The page wires the components as an application does: every handler of the view to the
 * host, the tab's badge to the sum of the rooms' unread counts, the view's commands to the window's registry.
 * Switches drive the host, a log shows what it did, and its simulated time runs while the page shows.
 */
public class ChatShowcaseController {

    /** How often the simulated time moves on, and by how much. */
    private static final Duration TICK = Duration.ofMillis(100);

    /** The room open at the start, the long conversation with code, files and older messages. */
    private static final String FIRST_ROOM = "release";

    @FXML private VBox page;
    @FXML private BorderPane exampleWindow;
    @FXML private ComboBox<ChatConnection.State> connectionChoice;
    @FXML private CheckBox storageSwitch;
    @FXML private CheckBox backgroundSwitch;
    @FXML private HBox presenceBox;
    @FXML private CheckBox failSendingSwitch;
    @FXML private ComboBox<LoadDelay> olderDelayChoice;
    @FXML private CheckBox failOlderSwitch;
    @FXML private ComboBox<TransferSpeed> speedChoice;
    @FXML private CheckBox refuseUploadsSwitch;
    @FXML private CheckBox breakOffSwitch;
    @FXML private Button sampleFilesButton;
    @FXML private Button messageElsewhereButton;
    @FXML private Button messageHereButton;
    @FXML private Button fileFromAnotherDeviceButton;
    @FXML private Button annaMarksButton;
    @FXML private Button annaRingsButton;
    @FXML private CheckBox ringMutedSwitch;
    @FXML private ListView<String> logList;

    private final ChatShowcaseViewModel host = new ChatShowcaseViewModel(Instant.now());
    private final ChatView view = new ChatView(host.getModel());
    private final ChatList list = new ChatList(host.getModel());
    private final Timeline clock = new Timeline(
            new KeyFrame(javafx.util.Duration.millis(TICK.toMillis()), event -> host.advance(TICK)));

    @FXML
    private void initialize() {
        ChatModel model = host.getModel();
        // The notification sounds an arriving message plays: the library's eight, which also put the setting into the
        // gear's dialog and the switch into the list. An application that adds none hears none.
        model.getSounds().setAll(ChatSound.standard(model.getTexts()));
        exampleWindow.setLeft(sideBar(model));
        exampleWindow.setCenter(view);
        // The bar of what rings for the reader lies above the whole window, as an application places it, so that it
        // stays in view whatever the window shows.
        exampleWindow.setTop(new ChatRingBar(view));
        setHandlers();
        model.getRooms().stream().filter(room -> room.getId().equals(FIRST_ROOM)).findFirst()
                .ifPresent(model::setOpenRoom);
        // The registry belongs to the window's scene, which the page Shortcuts shares: the view registers its commands
        // once the page is in the window.
        page.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene != null) {
                registerCommands(scene);
            }
        });
        // The simulated time runs while the page shows in a window, and stands still on the other pages.
        clock.setCycleCount(Animation.INDEFINITE);
        ObservableValue<Boolean> shown = page.sceneProperty().flatMap(Scene::windowProperty)
                .flatMap(Window::showingProperty).orElse(false);
        shown.subscribe(showing -> {
            if (showing) {
                clock.play();
            } else {
                clock.stop();
            }
        });
        fillSwitches();
        logList.setItems(host.getLog());
    }

    /**
     * The side bar with its one tab, the chat list: its badge the sum of the rooms' unread counts in the model's text,
     * and no menu button, as the list's tab has no menu items.
     */
    private SideBar sideBar(ChatModel model) {
        SideBarTab chats = new SideBarTab("chats", "Chats", BootstrapIcons.CHAT_DOTS, list);
        chats.badgeProperty().bind(host.unreadSumProperty());
        chats.badgeTextFormatProperty().bind(model.getTexts().unreadTextProperty());
        SideBar sideBar = new SideBar();
        sideBar.setMenuButtonVisible(false);
        sideBar.getTabs().add(chats);
        sideBar.setSelectedTab(chats);
        return sideBar;
    }

    /**
     * Every handler of the view and of the list, each the host's answer to what the reader does, and a source of files
     * of the page's own at the paperclip; the list offers the others as the persons of a new room.
     */
    private void setHandlers() {
        view.setOnSend(host::send);
        view.setOnSendSecret(host::sendSecret);
        view.setOnTyping(host::typing);
        view.setOnLoadOlder(host::loadOlder);
        view.setOnSendFiles(host::sendFiles);
        view.setOnCancel(host::cancel);
        view.setOnRetry(host::retry);
        view.setOnDismiss(host::dismiss);
        view.setOnSave(host::save);
        view.setOnOpenFile(host::openFile);
        view.setOnShowInFolder(host::showInFolder);
        view.setOnDelete(host::delete);
        view.setOnReact(host::react);
        view.setOnReply(host::reply);
        view.setOnMarkImportant(host::markImportant);
        view.setOnImportantRead(host::importantRead);
        view.setOnRing(host::ring);
        view.setOnEndRing(host::endRing);
        view.setOnRingAnswer(host::answerRing);
        view.setOnOpenLink(host::openLink);
        view.getFileSources().add(new ChatFileSource("From my files...", this::fromMyFiles));
        list.getNewRoomPersons().setAll(host.getOthers());
        list.setOnNewRoom(host::createRoom);
    }

    /**
     * The page's own source of files, as an application offers the files its backend keeps already: it asks in a
     * dialog of its own, here whether to send the file the host offers, and has the host share what the reader chose.
     * The chat view only hands it the open room.
     */
    private void fromMyFiles(ChatRoom room) {
        Window owner = page.getScene() == null ? null : page.getScene().getWindow();
        if (owner == null || !owner.isShowing()) {
            return;
        }
        boolean send = CustomDialog.confirm(owner, "From my files", "Send " + host.getOwnFile() + " from your files"
                + " to " + room.getTitle() + "? It lies on the server already, so nothing is uploaded.", "Send",
                "Cancel", DefaultButton.CONFIRM);
        if (send) {
            host.shareOwnFile(room);
        }
    }

    /** Registers the view's and the list's commands in the window's registry, the first time the page enters it. */
    private void registerCommands(Scene scene) {
        CommandRegistry registry = WindowRegistry.of(scene);
        boolean registered = registry.getGroups().stream().anyMatch(group -> group.getId().equals("chat"));
        if (!registered) {
            CommandGroup chat = registry.addGroup("chat", "Chat");
            view.registerCommands(registry, chat, "chat");
            list.registerCommands(registry, chat, "chats");
        }
    }

    /** The switches, each bound to the host's state of the same name, and the buttons that make others write. */
    private void fillSwitches() {
        connectionChoice.setItems(FXCollections.observableArrayList(ChatConnection.State.values()));
        connectionChoice.setConverter(new StringConverter<>() {
            @Override
            public String toString(ChatConnection.State state) {
                return state == null ? "" : switch (state) {
                    case CONNECTED -> "Connected";
                    case RECONNECTING -> "Reconnecting";
                    case NOT_CONNECTED -> "Not connected";
                    case WAITING_FOR_CONFIRMATION -> "Waiting for confirmation";
                    case STOPPED -> "Stopped";
                };
            }

            @Override
            public ChatConnection.State fromString(String text) {
                return null;
            }
        });
        connectionChoice.valueProperty().bindBidirectional(host.connectionStateProperty());
        storageSwitch.selectedProperty().bindBidirectional(host.storageKnownProperty());
        backgroundSwitch.selectedProperty().bindBidirectional(host.inBackgroundProperty());
        for (ChatPerson person : host.getOthers()) {
            CheckBox online = new CheckBox(person.getDisplayName());
            online.selectedProperty().bindBidirectional(person.onlineProperty());
            presenceBox.getChildren().add(online);
        }
        failSendingSwitch.selectedProperty().bindBidirectional(host.failSendingProperty());
        olderDelayChoice.setItems(FXCollections.observableArrayList(LoadDelay.values()));
        olderDelayChoice.valueProperty().bindBidirectional(host.olderDelayProperty());
        failOlderSwitch.selectedProperty().bindBidirectional(host.failOlderProperty());
        speedChoice.setItems(FXCollections.observableArrayList(TransferSpeed.values()));
        speedChoice.valueProperty().bindBidirectional(host.transferSpeedProperty());
        refuseUploadsSwitch.selectedProperty().bindBidirectional(host.refuseUploadsProperty());
        breakOffSwitch.selectedProperty().bindBidirectional(host.breakOffProperty());
        sampleFilesButton.setOnAction(event -> host.sendSampleFiles());
        messageElsewhereButton.setOnAction(event -> host.messageInAnotherRoom());
        messageHereButton.setOnAction(event -> host.messageInOpenRoom());
        fileFromAnotherDeviceButton.setOnAction(event -> host.fileFromAnotherDevice());
        annaMarksButton.setOnAction(event -> host.annaMarksAMessage());
        annaRingsButton.setOnAction(event -> host.annaRings());
        ringMutedSwitch.selectedProperty().bindBidirectional(host.getModel().ringMutedProperty());
    }
}
