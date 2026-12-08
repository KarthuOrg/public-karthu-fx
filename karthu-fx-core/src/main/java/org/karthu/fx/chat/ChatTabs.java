package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import org.karthu.fx.command.Command;

/**
 * The tabs <i>Chat</i> and <i>Files</i> in the header of the open room: two toggle buttons of which one is always
 * selected, <i>Chat</i> at the start and whenever another room opens. The view shows the conversation and the input
 * while <i>Chat</i> is selected, the room's files while <i>Files</i> is. Once the view's commands are registered, each
 * tab's tooltip names the key of its command, such as <i>Files (Ctrl+Shift+2)</i>.
 */
final class ChatTabs extends HBox {

    private final ToggleGroup group = new ToggleGroup();
    private final ToggleButton chat = new ToggleButton();
    private final ToggleButton files = new ToggleButton();
    private final ReadOnlyBooleanWrapper filesShown = new ReadOnlyBooleanWrapper(this, "filesShown");

    ChatTabs(ChatTexts texts) {
        getStyleClass().add("chat-tabs");
        setAlignment(Pos.CENTER_LEFT);
        setMinWidth(Region.USE_PREF_SIZE);
        tab(chat, "chat-tab-chat", texts.chatTabTextProperty());
        tab(files, "chat-tab-files", texts.filesTabTextProperty());
        chat.setSelected(true);
        group.selectedToggleProperty().addListener((observable, before, now) -> {
            if (now == null) {
                // A click on the selected tab keeps it selected.
                before.setSelected(true);
            } else {
                filesShown.set(now == files);
            }
        });
        getChildren().addAll(chat, files);
    }

    private void tab(ToggleButton tab, String styleClass, ObservableValue<String> text) {
        tab.getStyleClass().addAll("chat-tab", styleClass);
        tab.textProperty().bind(text);
        tab.setToggleGroup(group);
        tab.setMinWidth(Region.USE_PREF_SIZE);
    }

    /** Whether the tab <i>Files</i> is selected. */
    ReadOnlyBooleanProperty filesShownProperty() {
        return filesShown.getReadOnlyProperty();
    }

    /** Whether the tab <i>Files</i> is selected. */
    boolean filesShown() {
        return filesShown.get();
    }

    /** Selects the tab <i>Chat</i>. */
    void showChat() {
        chat.setSelected(true);
    }

    /** Selects the tab <i>Files</i>. */
    void showFiles() {
        files.setSelected(true);
    }

    /** Names the keys of the tabs' commands in their tooltips, following every change of the keys and the texts. */
    void nameKeys(Command chatCommand, Command filesCommand) {
        nameKey(chat, chatCommand);
        nameKey(files, filesCommand);
    }

    /** A tooltip of the tab's text and its command's key, <i>Files (Ctrl+Shift+2)</i>, the text alone without key. */
    private static void nameKey(ToggleButton tab, Command command) {
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(Bindings.createStringBinding(() -> {
            String key = command.getShortcutDisplayText();
            return key == null || key.isEmpty() ? tab.getText() : tab.getText() + " (" + key + ")";
        }, tab.textProperty(), command.shortcutDisplayTextProperty()));
        tab.setTooltip(tooltip);
    }
}
