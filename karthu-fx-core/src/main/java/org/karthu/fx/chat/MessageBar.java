package org.karthu.fx.chat;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The bar beside a message's bubble ({@code chat-message-bar}): what the reader does with the message in one click,
 * while the pointer is on its card or the card has the keyboard focus ({@link BubbleCard} shows and places it). It holds
 * an icon button ({@code chat-message-bar-button}, an {@code icon-button} out of the tab order, its tooltip and
 * accessible text the action's name) per action the message offers: ↩ while it offers replying
 * ({@link ChatView#canReply}), with the reply icon ({@code chat-message-bar-reply-icon}), which opens a reply to it
 * ({@link ChatView#reply}); then heart, thumbs up and thumbs down while it offers reacting
 * ({@link ChatView#canReact}), each with the reaction's icon in its colour, as on the chips, the reader's current
 * reaction {@code :mine}. A click on a reaction reacts by the chips' rule ({@link ChatView#react}): the reader's own
 * takes it back, another replaces it. The bar holds no button while the message offers nothing, and then does not
 * show.
 *
 * <p>The card gives the bar its message anew when the message's content, its deletion, whether it can be read or its
 * reactions change; the bar follows the view's handlers and whether the reader may send through weak listeners until
 * it shows another message.
 */
final class MessageBar extends HBox {

    private static final PseudoClass MINE = PseudoClass.getPseudoClass("mine");

    private final ChatView view;
    /** ↩, which opens a reply to the message. */
    private final Button reply = new Button();
    /** The button of each reaction, in the order of {@link ChatReaction#all()}. */
    private final Map<ChatReaction, Button> reactions = new LinkedHashMap<>();
    /** The message whose actions the bar holds, null for none. */
    private ChatMessage message;
    /** Watches what decides whether the message offers replying and reacting, and shows the bar's buttons anew. */
    private final Watch watch = new Watch(() -> show(message));

    MessageBar(ChatView view) {
        this.view = view;
        getStyleClass().add("chat-message-bar");
        ChatFx.iconButton(reply, "chat-message-bar-button", BootstrapIcons.REPLY, view.texts().replyTextProperty())
                .getStyleClass().add("chat-message-bar-reply-icon");
        reply.setOnAction(event -> view.reply(message));
        for (ChatReaction reaction : ChatReaction.all()) {
            Button button = new Button();
            FontIcon icon = ChatFx.iconButton(button, "chat-message-bar-button", ReactionChips.ikon(reaction),
                    ReactionChips.nameProperty(view.texts(), reaction));
            icon.getStyleClass().addAll("chat-reaction-icon", "chat-reaction-" + reaction.getId());
            button.setOnAction(event -> view.react(message, reaction));
            reactions.put(reaction, button);
        }
    }

    /** Holds the actions a message offers, or none for null. */
    void show(ChatMessage message) {
        watch.clear();
        this.message = message;
        List<Node> buttons = new ArrayList<>();
        if (message != null) {
            if (view.canReply(message)) {
                buttons.add(reply);
            }
            if (view.canReact(message)) {
                ChatReaction current = view.readersReaction(message);
                reactions.forEach((reaction, button) -> button.pseudoClassStateChanged(MINE, reaction == current));
                buttons.addAll(reactions.values());
            }
            watch.values(view.onReplyProperty(), view.onReactProperty(), view.maySend());
        }
        if (!getChildren().equals(buttons)) {
            getChildren().setAll(buttons);
        }
    }
}
