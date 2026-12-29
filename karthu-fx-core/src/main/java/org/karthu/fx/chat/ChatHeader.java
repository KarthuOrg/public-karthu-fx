package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;

import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The header of the open room: its avatar and title, and under the title what the room's kind tells about its people.
 * A direct conversation shows the other person's initials with a presence dot and says whether they are online; a
 * group shows the group symbol and its members
 * besides the reader, each with a presence dot, shortened to the first names and the number of the others, with all
 * names in the tooltip; the personal conversation shows the reader's initials and says <i>Only you</i>. The tabs
 * <i>Chat</i> and <i>Files</i> sit at a fixed place at the header's end, beside the settings button, which opens the
 * dialog of the room's settings: the names take the room between the picture and the tabs, and a title too long for
 * it is cut.
 *
 * <p>It follows the room's title and members, every member's display name and presence, the model's reader and the
 * texts, through bindings and weak listeners, so the model never holds on to it.
 */
final class ChatHeader extends HBox {

    /** The diameter of the header's avatar. */
    static final double AVATAR_SIZE = 36;
    /** The most members the header names; a group of more names only the first {@value #SHORT_NAMES}. */
    private static final int MOST_NAMES = 3;
    /** How many members the header names in a group of more than {@value #MOST_NAMES}. */
    private static final int SHORT_NAMES = 2;
    /** The diameter of the presence dot on the avatar. */
    private static final double AVATAR_DOT_SIZE = 12;
    /** The diameter of a member's presence dot. */
    private static final double MEMBER_DOT_SIZE = 8;
    private static final PseudoClass ONLINE = PseudoClass.getPseudoClass("online");
    private static final PseudoClass RINGING = PseudoClass.getPseudoClass("ringing");
    /** The width and height of the stroke across the bell while the reader's ring runs. */
    private static final double CROSS_SIZE = 14;

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    private final Avatar avatar = new Avatar(AVATAR_SIZE);
    private final Region presence = presenceDot(AVATAR_DOT_SIZE);
    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final HBox memberLine = new HBox();
    private final Label members = new Label(null, memberLine);
    private final Tooltip membersTooltip = new Tooltip();
    private final Watch roomWatch = new Watch(this::rewatch);
    private final Watch peopleWatch = new Watch(this::fill);
    /** Watches what the settings button shows for: the view's saving and the room's member lines and actions. */
    private final Watch settingsWatch = new Watch(this::showSettingsButton);
    private Button settings;
    private ChatRoom room;

    /**
     * Makes the header of the view's open room.
     *
     * @param view the view the header belongs to
     */
    ChatHeader(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        this.texts = model.getTexts();
        getStyleClass().add("chat-header");
        setAlignment(Pos.CENTER_LEFT);
        StackPane picture = new StackPane(avatar, presence);
        picture.getStyleClass().add("chat-header-picture");
        picture.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        picture.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StackPane.setAlignment(presence, Pos.BOTTOM_RIGHT);
        presence.managedProperty().bind(presence.visibleProperty());
        title.getStyleClass().add("chat-title");
        subtitle.getStyleClass().add("chat-subtitle");
        subtitle.managedProperty().bind(subtitle.visibleProperty());
        memberLine.getStyleClass().add("chat-member-line");
        memberLine.setAlignment(Pos.BASELINE_LEFT);
        members.getStyleClass().add("chat-members");
        members.setTooltip(membersTooltip);
        members.managedProperty().bind(members.visibleProperty());
        VBox names = new VBox(title, subtitle, members);
        names.getStyleClass().add("chat-header-names");
        names.setAlignment(Pos.CENTER_LEFT);
        names.setMinWidth(0);
        names.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(names, Priority.ALWAYS);
        getChildren().addAll(picture, names, view.tabs(), ringButton(), settingsButton());
        show(null);
    }

    /**
     * The bell before the settings button, which rings the open room: an icon button out of the tab order, its tooltip
     * and accessible text bound to the same text, <i>Ring</i>, shown while the view has a ring handler and a room is
     * open. While the reader's ring runs in the room it is {@code :ringing}, shows a stroke across the bell and reads
     * <i>End ring</i>, which ends the ring.
     */
    private Button ringButton() {
        OutgoingRings rings = view.rings();
        Button ring = new Button();
        // Not Bindings.when: its listener on the texts holds the condition, and with it the view, strongly.
        FontIcon bell = ChatFx.iconButton(ring, "chat-ring-button", BootstrapIcons.BELL,
                Bindings.createStringBinding(() -> rings.runningProperty().get() ? texts.getEndRingText()
                        : texts.getRingText(), rings.runningProperty(), texts.endRingTextProperty(),
                        texts.ringTextProperty()));
        bell.getStyleClass().add("chat-ring-icon");
        // The icons have no crossed bell: a stroke across the bell while the reader's ring runs.
        Line cross = new Line(0, 0, CROSS_SIZE, CROSS_SIZE);
        cross.getStyleClass().add("chat-ring-cross");
        cross.setManaged(false);
        cross.visibleProperty().bind(rings.runningProperty());
        StackPane graphic = new StackPane(bell, cross);
        graphic.getStyleClass().add("chat-ring-graphic");
        cross.layoutXProperty().bind(graphic.widthProperty().subtract(CROSS_SIZE).divide(2));
        cross.layoutYProperty().bind(graphic.heightProperty().subtract(CROSS_SIZE).divide(2));
        ring.setGraphic(graphic);
        ring.pseudoClassStateChanged(RINGING, rings.runningProperty().get());
        rings.runningProperty().addListener((observable, was, now) -> ring.pseudoClassStateChanged(RINGING, now));
        ring.visibleProperty().bind(rings.shownProperty());
        ring.managedProperty().bind(ring.visibleProperty());
        ring.disableProperty().bind(rings.enabledProperty().not());
        ring.setOnAction(event -> rings.press(room));
        return ring;
    }

    /**
     * The settings button at the header's end, which opens the dialog of the room's settings: an icon button out of the
     * tab order, its tooltip and accessible text bound to the same text, shown while the view saves files, since one
     * setting is how the room saves them, while the model has sounds, since another is the room's sound, and while
     * the room has member lines or room actions.
     */
    private Button settingsButton() {
        settings = new Button();
        ChatFx.iconButton(settings, "chat-settings-button", BootstrapIcons.GEAR, texts.chatSettingsTextProperty())
                .getStyleClass().add("chat-settings-icon");
        settings.managedProperty().bind(settings.visibleProperty());
        settings.setOnAction(event -> view.openSettings());
        return settings;
    }

    /**
     * Shows the settings button while the dialog has something to show: the save setting, the room's sound or the
     * room's actions.
     */
    private void showSettingsButton() {
        settings.setVisible(ChatSettings.hasSomethingToShow(view.getOnSave() != null,
                !model.getSounds().isEmpty(), room));
    }

    /** Shows another room, or none. */
    void show(ChatRoom room) {
        roomWatch.clear();
        settingsWatch.clear();
        title.textProperty().unbind();
        this.room = room;
        settingsWatch.values(view.onSaveProperty());
        settingsWatch.list(model.getSounds());
        if (room != null) {
            title.textProperty().bind(room.titleProperty());
            roomWatch.list(room.getMembers());
            roomWatch.values(model.meProperty());
            settingsWatch.list(room.getMemberLines());
            settingsWatch.list(room.getRoomActions());
        }
        rewatch();
        showSettingsButton();
    }

    /** Watches the people the header shows, after the room's members or the reader changed, and shows them. */
    private void rewatch() {
        peopleWatch.clear();
        if (room != null) {
            for (ChatPerson member : room.getMembers()) {
                peopleWatch.values(member.displayNameProperty(), member.onlineProperty());
            }
            peopleWatch.values(texts.onlineTextProperty(), texts.offlineTextProperty(), texts.onlyYouTextProperty(),
                    texts.moreMembersTextProperty());
        }
        fill();
    }

    /** Shows the room's people as its kind tells. */
    private void fill() {
        presence.setVisible(false);
        subtitle.setVisible(false);
        members.setVisible(false);
        if (room == null) {
            avatar.showPerson(null);
            return;
        }
        List<ChatPerson> others = room.getMembers().stream()
                .filter(member -> !view.getModel().isReader(member)).toList();
        switch (room.getKind()) {
            case DIRECT -> showOther(others.isEmpty() ? null : others.getFirst());
            case GROUP -> {
                avatar.showGroup();
                if (others.isEmpty()) {
                    say(texts.getOnlyYouText());
                } else {
                    showMembers(others);
                }
            }
            case PERSONAL -> {
                avatar.showPerson(model.getMe());
                say(texts.getOnlyYouText());
            }
        }
    }

    /** Shows the other person of a direct conversation and whether they are online. */
    private void showOther(ChatPerson other) {
        avatar.showPerson(other);
        if (other == null) {
            return;
        }
        presence.setVisible(true);
        presence.pseudoClassStateChanged(ONLINE, other.isOnline());
        say(other.isOnline() ? texts.getOnlineText() : texts.getOfflineText());
    }

    /** Shows a group's members, each with a presence dot, the first names only of a long list, all in the tooltip. */
    private void showMembers(List<ChatPerson> others) {
        int named = others.size() <= MOST_NAMES ? others.size() : SHORT_NAMES;
        List<Node> parts = new ArrayList<>();
        for (int i = 0; i < named; i++) {
            ChatPerson member = others.get(i);
            Region dot = presenceDot(MEMBER_DOT_SIZE);
            dot.pseudoClassStateChanged(ONLINE, member.isOnline());
            Label name = new Label(member.getDisplayName() + (i < named - 1 ? "," : ""), dot);
            name.getStyleClass().add("chat-member");
            parts.add(name);
        }
        if (named < others.size()) {
            Label more = new Label(ChatFormat.fill(texts.getMoreMembersText(), others.size() - named));
            more.getStyleClass().add("chat-more-members");
            parts.add(more);
        }
        memberLine.getChildren().setAll(parts);
        membersTooltip.setText(others.stream().map(ChatPerson::getDisplayName).collect(Collectors.joining("\n")));
        members.setVisible(true);
    }

    private void say(String text) {
        subtitle.setText(text);
        subtitle.setVisible(true);
    }

    /** A presence dot of the given diameter, {@code :online} while its person is online. */
    private static Region presenceDot(double size) {
        Region dot = new Region();
        dot.getStyleClass().add("chat-presence");
        dot.setMinSize(size, size);
        dot.setPrefSize(size, size);
        dot.setMaxSize(size, size);
        return dot;
    }
}
