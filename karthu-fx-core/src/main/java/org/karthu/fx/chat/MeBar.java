package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.karthu.fx.components.ToggleSwitch;

/**
 * The reader at the bottom of the chat list: a row of the reader's avatar with the presence dot, the display name,
 * and the switch <i>Show me online</i> with its label, bound to the model's
 * {@linkplain ChatModel#showMeOnlineProperty() switch}, and under it the switch <i>All sounds off</i> with its label,
 * bound to the model's {@linkplain ChatModel#soundsOffProperty() switch}, which is there only while the model has
 * {@linkplain ChatModel#getSounds() sounds} and the list lets it show. The switch of the presence is disabled while
 * the connection is not there or the reader is not known; while the reader is not known the avatar and the name do not
 * show. The switch of the sounds belongs to the reader's own computer, so nothing of the connection disables it. The
 * bar follows the reader, their name and presence and the texts through bindings and weak listeners, so the model
 * never holds on to it.
 */
final class MeBar extends VBox {

    /** The diameter of the reader's avatar. */
    static final double AVATAR_SIZE = 32;

    private final ChatModel model;
    private final Avatar avatar = new Avatar(AVATAR_SIZE);
    private final Region presence = RoomRow.presenceDot(RoomRow.DOT_SIZE);
    private final StackPane picture = RoomRow.picture(avatar, presence);
    private final Label name = new Label();
    private final ToggleSwitch onlineSwitch = new ToggleSwitch();
    private final ToggleSwitch soundsSwitch = new ToggleSwitch();
    /** Off while the connection is not there or the reader is not known; held here, as the model holds it weakly. */
    private final BooleanBinding off;
    /** Watches the model's reader: another reader is watched instead. */
    private final Watch meWatch = new Watch(this::rewatch);
    /** Watches the reader's presence. */
    private final Watch presenceWatch = new Watch(this::fill);

    /**
     * The reader's bar of a model.
     *
     * @param model         the chat's model
     * @param soundsVisible whether the list lets the row of <i>All sounds off</i> show, while the model has sounds
     */
    MeBar(ChatModel model, ObservableBooleanValue soundsVisible) {
        this.model = model;
        ChatTexts texts = model.getTexts();
        getStyleClass().add("chat-me");
        setAlignment(Pos.CENTER_LEFT);
        picture.managedProperty().bind(picture.visibleProperty());
        name.getStyleClass().add("chat-me-name");
        name.managedProperty().bind(name.visibleProperty());
        Label showMeOnline = new Label();
        showMeOnline.getStyleClass().add("chat-show-me-online");
        showMeOnline.textProperty().bind(texts.showMeOnlineTextProperty());
        showMeOnline.setLabelFor(onlineSwitch);
        VBox names = new VBox(name, showMeOnline);
        names.getStyleClass().add("chat-me-names");
        names.setAlignment(Pos.CENTER_LEFT);
        names.setMinWidth(0);
        HBox.setHgrow(names, Priority.ALWAYS);
        onlineSwitch.getStyleClass().add("chat-online-switch");
        onlineSwitch.accessibleTextProperty().bind(texts.showMeOnlineTextProperty());
        onlineSwitch.selectedProperty().bindBidirectional(model.showMeOnlineProperty());
        off = model.connectedProperty().not().or(model.meProperty().isNull());
        onlineSwitch.disableProperty().bind(off);
        showMeOnline.disableProperty().bind(off);
        HBox reader = new HBox(picture, names, onlineSwitch);
        reader.getStyleClass().add("chat-me-reader");
        reader.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(reader, soundsRow(texts, soundsVisible));
        meWatch.values(model.meProperty());
        rewatch();
    }

    /**
     * The switch <i>All sounds off</i> with its label, under the reader's row and there only while the model has
     * sounds, since a reader who hears nothing needs no switch for it, and the list lets it show.
     */
    private HBox soundsRow(ChatTexts texts, ObservableBooleanValue visible) {
        Label soundsOff = new Label();
        soundsOff.getStyleClass().add("chat-sounds-off");
        soundsOff.textProperty().bind(texts.allSoundsOffTextProperty());
        soundsOff.setLabelFor(soundsSwitch);
        soundsOff.setMinWidth(0);
        HBox.setHgrow(soundsOff, Priority.ALWAYS);
        soundsSwitch.getStyleClass().add("chat-sounds-switch");
        soundsSwitch.accessibleTextProperty().bind(texts.allSoundsOffTextProperty());
        soundsSwitch.selectedProperty().bindBidirectional(model.soundsOffProperty());
        HBox row = new HBox(soundsOff, soundsSwitch);
        row.getStyleClass().add("chat-me-sounds");
        row.setAlignment(Pos.CENTER_LEFT);
        row.visibleProperty().bind(Bindings.isEmpty(model.getSounds()).not().and(visible));
        row.managedProperty().bind(row.visibleProperty());
        return row;
    }

    /** Shows another reader, or none, and watches their presence. */
    private void rewatch() {
        presenceWatch.clear();
        name.textProperty().unbind();
        ChatPerson me = model.getMe();
        avatar.showPerson(me);
        if (me != null) {
            name.textProperty().bind(me.displayNameProperty());
            presenceWatch.values(me.onlineProperty());
        } else {
            name.setText("");
        }
        fill();
    }

    /** Shows whether the reader is known and online. */
    private void fill() {
        ChatPerson me = model.getMe();
        picture.setVisible(me != null);
        name.setVisible(me != null);
        presence.pseudoClassStateChanged(RoomRow.ONLINE, me != null && me.isOnline());
    }
}
