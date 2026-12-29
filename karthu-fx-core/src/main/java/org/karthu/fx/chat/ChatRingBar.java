package org.karthu.fx.chat;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The bar of what rings for the reader now: a row for each of the model's {@linkplain ChatModel#getRingings()
 * ringings}, one under the other in the order they began, each with the caller's avatar. It is made for a
 * {@link ChatView}, whose model it shows and whose {@link ChatView#onRingAnswerProperty() onRingAnswer} it hands the
 * reader's answers to, and lies where the host places it, above the whole window rather than above the chat alone, so
 * that it stays in view while the window shows settings or another page in the chat's place:
 * <pre>{@code
 * ChatView view = new ChatView(model);
 * BorderPane window = new BorderPane(content);
 * ChatRingBar bar = new ChatRingBar(view);
 * window.setTop(bar);
 * view.setOnRingAnswer((ringing, answer) -> backend.answer(ringing, answer));
 * bar.setOnGoToChat(ringing -> pages.show(chatPage));
 * }</pre>
 *
 * <p>While nothing rings the bar is hidden and takes no room. A row says what rings:
 * <ul>
 *   <li>someone rings the reader, {@link ChatRinging.Kind#INCOMING INCOMING}: <i>Anna is ringing</i>, in a group
 *       <i>Anna is ringing in Family</i>, with <i>Go to chat</i> and <i>Not now</i>;</li>
 *   <li>the reader rang from another device, {@link ChatRinging.Kind#OWN OWN}: <i>You are ringing from PC</i>, the
 *       ringing's {@linkplain ChatRinging#getFrom() from}, with <i>Stop</i> alone;</li>
 *   <li>a {@linkplain ChatRinging#missedProperty() missed} ringing: <i>Missed: Anna rang at 14:03</i>, with <i>Go to
 *       chat</i> and a close button.</li>
 * </ul>
 * <i>Go to chat</i> opens the ringing's room in the view, on the tab <i>Chat</i>, and hands on
 * {@link ChatRingAnswer#COMING}, <i>Not now</i> {@link ChatRingAnswer#NOT_NOW}, <i>Stop</i>
 * {@link ChatRingAnswer#STOPPED}; for a missed ringing <i>Go to chat</i> and the close button hand on null, which
 * drops it. A host whose chat is one page of its window among others brings the chat to the front through
 * {@link #onGoToChatProperty() onGoToChat}, which hears every <i>Go to chat</i> of the bar after it. The bar changes
 * no list: a row goes once the host takes its ringing out of the model's ringings. A screen reader hears a row as what
 * it says, and each button with its row, <i>Not now, Anna is ringing</i>. The rows follow the ringings, the callers'
 * names, the rooms' titles and the {@linkplain ChatModel#getTexts() texts} at once, through weak listeners, so the
 * model never holds on to a bar the host let go.
 *
 * <p>The theme styles it, and an application may restyle it, through these style classes and pseudo-classes:
 * <ul>
 *   <li>{@code chat-ring-bar} the bar;</li>
 *   <li>{@code chat-ring-bar-row} a row, {@code :own} for the reader's own ringing from another device,
 *       {@code :missed} for a missed one, holding the caller's avatar, a {@code chat-avatar} as in the view, the label
 *       {@code chat-ring-bar-text}, the buttons {@code chat-ring-bar-go} (<i>Go to chat</i>, also
 *       {@code primary-button} while it answers), {@code chat-ring-bar-not-now} and {@code chat-ring-bar-stop}, and the
 *       close button {@code chat-ring-bar-close}, an {@code icon-button}.</li>
 * </ul>
 * A running ringing shows a stripe in the theme's accent colour and its text in the link colour, a missed one both in
 * the secondary text colour.
 *
 * @since 1.1.0-RC3
 */
public class ChatRingBar extends VBox {

    /** The diameter of a caller's avatar in a row. */
    private static final double AVATAR_SIZE = 28;
    private static final PseudoClass MISSED = PseudoClass.getPseudoClass("missed");
    private static final PseudoClass OWN = PseudoClass.getPseudoClass("own");
    /** The theme's class of the button that does what a row is for, <i>Go to chat</i> while it answers. */
    private static final String PRIMARY = "primary-button";

    private final ChatView view;
    private final ChatModel model;
    /** The row of each ringing shown, kept while the ringing stays, so that a change keeps the focus where it is. */
    private final Map<ChatRinging, Row> rows = new IdentityHashMap<>();
    /** Watches the model's ringings. */
    private final Watch watch = new Watch(this::fill);
    private final ObjectProperty<Consumer<ChatRinging>> onGoToChat = new SimpleObjectProperty<>(this, "onGoToChat");

    /**
     * Creates the bar of a view's ringings.
     *
     * @param view the chat view whose model's ringings the bar shows, which opens a room and hands on the answers
     * @throws NullPointerException when the view is null
     * @since 1.1.0-RC3
     */
    public ChatRingBar(ChatView view) {
        this.view = Objects.requireNonNull(view, "view");
        this.model = view.getModel();
        getStyleClass().add("chat-ring-bar");
        managedProperty().bind(visibleProperty());
        watch.list(model.getRingings());
        fill();
    }

    /**
     * The handler of the reader's <i>Go to chat</i> in the bar, given the ringing of its row, a running or a missed
     * one; called on the JavaFX Application Thread after the bar opened the ringing's room in the view and handed its
     * answer to the view's {@link ChatView#onRingAnswerProperty() onRingAnswer}, also when the room was open already.
     * A host whose window shows the chat as one page among others, settings for example, brings the chat's page to the
     * front here. It hears nothing of <i>Not now</i>, <i>Stop</i>, the close button or a room opened in any other way.
     * Null, the default, for none.
     *
     * @return the property of the handler of <i>Go to chat</i>
     * @since 1.1.0-RC3
     */
    public final ObjectProperty<Consumer<ChatRinging>> onGoToChatProperty() {
        return onGoToChat;
    }

    /**
     * Returns the handler of the reader's <i>Go to chat</i> in the bar.
     *
     * @return the handler, null for none
     * @since 1.1.0-RC3
     */
    public final Consumer<ChatRinging> getOnGoToChat() {
        return onGoToChat.get();
    }

    /**
     * Sets the handler of the reader's <i>Go to chat</i> in the bar.
     *
     * @param handler the handler, given the ringing whose <i>Go to chat</i> the reader chose; null for none
     * @since 1.1.0-RC3
     */
    public final void setOnGoToChat(Consumer<ChatRinging> handler) {
        onGoToChat.set(handler);
    }

    /** The reader chose <i>Go to chat</i> on a ringing: the view opens its room and answers, then the host hears it. */
    private void goToChat(ChatRinging ringing) {
        view.ringAnswers().goToChat(ringing);
        Consumer<ChatRinging> handler = onGoToChat.get();
        if (handler != null) {
            handler.accept(ringing);
        }
    }

    /** Shows a row per ringing, in the order of the model's list, and nothing while it is empty. */
    private void fill() {
        List<Row> shown = new ArrayList<>();
        for (ChatRinging ringing : model.getRingings()) {
            Row row = rows.computeIfAbsent(ringing, Row::new);
            // A ringing the host put in twice shows once.
            if (!shown.contains(row)) {
                shown.add(row);
            }
        }
        rows.keySet().retainAll(model.getRingings());
        getChildren().setAll(shown);
        setVisible(!shown.isEmpty());
    }

    /**
     * The row of one ringing: the caller's avatar, what rings, and the buttons the ringing offers, <i>Go to chat</i>
     * and <i>Not now</i> for an incoming one, <i>Stop</i> for an own one, <i>Go to chat</i> and the close button for a
     * missed one. It follows the ringing, the caller's name, the room's title and the texts through a weak watch.
     */
    private final class Row extends HBox {

        private final ChatRinging ringing;
        private final ChatTexts texts = model.getTexts();
        private final Avatar avatar = new Avatar(AVATAR_SIZE);
        private final Label text = new Label();
        private final Button goToChat = new Button();
        private final Button notNow = new Button();
        private final Button stop = new Button();
        private final Button close = new Button();
        private final Watch rowWatch = new Watch(this::fill);

        Row(ChatRinging ringing) {
            this.ringing = ringing;
            getStyleClass().add("chat-ring-bar-row");
            setAlignment(Pos.CENTER_LEFT);
            text.getStyleClass().add("chat-ring-bar-text");
            text.setMaxWidth(Double.MAX_VALUE);
            text.setMinWidth(0);
            HBox.setHgrow(text, Priority.ALWAYS);
            button(goToChat, "chat-ring-bar-go", texts.ringBarGoToChatTextProperty());
            button(notNow, "chat-ring-bar-not-now", texts.ringBarNotNowTextProperty());
            button(stop, "chat-ring-bar-stop", texts.ringBarStopTextProperty());
            ChatFx.iconButton(close, "chat-ring-bar-close", BootstrapIcons.X, texts.ringBarCloseTextProperty());
            close.managedProperty().bind(close.visibleProperty());
            goToChat.setOnAction(event -> ChatRingBar.this.goToChat(ringing));
            notNow.setOnAction(event -> view.ringAnswers().answer(ringing, ChatRingAnswer.NOT_NOW));
            stop.setOnAction(event -> view.ringAnswers().answer(ringing, ChatRingAnswer.STOPPED));
            close.setOnAction(event -> view.ringAnswers().answer(ringing, null));
            avatar.showPerson(ringing.getCaller());
            getChildren().addAll(avatar, text, goToChat, notNow, stop, close);
            rowWatch.values(ringing.missedProperty(), ringing.getCaller().displayNameProperty(),
                    ringing.getRoom().titleProperty());
            rowWatch.values(ChatFormat.formatTexts(texts));
            rowWatch.values(texts.ringBarTextProperty(), texts.ringBarGroupTextProperty(),
                    texts.ringBarOwnTextProperty(), texts.ringBarOwnUnnamedTextProperty(),
                    texts.ringBarMissedTextProperty(), texts.ringBarGoToChatTextProperty(),
                    texts.ringBarNotNowTextProperty(), texts.ringBarStopTextProperty(),
                    texts.ringBarCloseTextProperty(), texts.ringBarAccessibleTextProperty());
            fill();
        }

        /** A text button of the row, which takes no more room than its text while it shows, and none while not. */
        private static void button(Button button, String styleClass, ObservableValue<String> text) {
            button.getStyleClass().add(styleClass);
            button.textProperty().bind(text);
            button.setMinWidth(USE_PREF_SIZE);
            button.managedProperty().bind(button.visibleProperty());
        }

        /** Shows what rings as it is now, the buttons it offers, and says each to a screen reader. */
        private void fill() {
            boolean missed = ringing.isMissed();
            boolean own = !missed && ringing.getKind() == ChatRinging.Kind.OWN;
            text.setText(text());
            pseudoClassStateChanged(MISSED, missed);
            pseudoClassStateChanged(OWN, own);
            goToChat.setVisible(!own);
            goToChat.getStyleClass().remove(PRIMARY);
            if (!missed) {
                goToChat.getStyleClass().add(PRIMARY);
            }
            notNow.setVisible(!own && !missed);
            stop.setVisible(own);
            close.setVisible(missed);
            setAccessibleText(text.getText());
            for (Button button : List.of(goToChat, notNow, stop)) {
                button.setAccessibleText(ChatFormat.fill(texts.getRingBarAccessibleText(), button.getText(),
                        text.getText()));
            }
            close.accessibleTextProperty().unbind();
            close.setAccessibleText(ChatFormat.fill(texts.getRingBarAccessibleText(), texts.getRingBarCloseText(),
                    text.getText()));
        }

        /** What the row says: who rings where, the reader's other device, or whom the reader missed when. */
        private String text() {
            String caller = ringing.getCaller().getDisplayName();
            if (ringing.isMissed()) {
                return ChatFormat.fill(texts.getRingBarMissedText(), caller,
                        ChatFormat.time(texts, ringing.getRing().getSentAt()));
            }
            if (ringing.getKind() == ChatRinging.Kind.OWN) {
                return ChatFx.isBlank(ringing.getFrom()) ? texts.getRingBarOwnUnnamedText()
                        : ChatFormat.fill(texts.getRingBarOwnText(), ringing.getFrom());
            }
            return ringing.getRoom().getKind() == ChatRoomKind.GROUP
                    ? ChatFormat.fill(texts.getRingBarGroupText(), caller, ringing.getRoom().getTitle())
                    : ChatFormat.fill(texts.getRingBarText(), caller);
        }
    }
}
