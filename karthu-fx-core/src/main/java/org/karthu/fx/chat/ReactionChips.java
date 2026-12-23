package org.karthu.fx.chat;

import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The reactions people gave a message, as its card shows them in the bubble below the content
 * ({@code chat-reactions}): a chip per reaction at least one person gave, in the order of {@link ChatReaction#all()}.
 * A chip ({@code chat-reaction}) is a button out of the tab order with the reaction's icon in its colour
 * ({@code chat-reaction-icon}, with {@code chat-reaction-heart}, {@code chat-reaction-thumbs-up} or
 * {@code chat-reaction-thumbs-down}) and the number of people who gave it ({@code chat-reaction-count}); the chip of the
 * reader's reaction is {@code :mine}. Its tooltip and its accessible text name the reaction and who gave it: the reader
 * first, as <i>you</i>, then the others in the map's order, at most ten names in all, then <i>and 3 more</i>.
 *
 * <p>While the message offers reacting ({@link ChatView#canReact}), the chips are {@code :offered}: a click on one
 * gives the reader its reaction, or takes back the reader's own ({@link ChatView#react}), and the tooltip says so in a
 * second line. Else a click does nothing.
 *
 * <p>The row follows the people's names, the texts, the view's handler and whether the reader may send through weak
 * listeners until it shows another message; the card gives it the message anew when the message's map changes, which
 * changes the card's height.
 */
final class ReactionChips extends HBox {

    /** The most names a chip's tooltip and accessible text name, the reader among them. */
    static final int MOST_NAMES = 10;
    /** The space between a chip's icon and its count. */
    private static final double ICON_GAP = 4;
    private static final PseudoClass MINE = PseudoClass.getPseudoClass("mine");
    private static final PseudoClass OFFERED = PseudoClass.getPseudoClass("offered");
    /** The look of each reaction, the one place that knows the three. */
    private static final Map<ChatReaction, Look> LOOKS = Map.of(
            ChatReaction.HEART, new Look(BootstrapIcons.HEART_FILL, ChatTexts::heartTextProperty),
            ChatReaction.THUMBS_UP, new Look(BootstrapIcons.HAND_THUMBS_UP_FILL, ChatTexts::thumbsUpTextProperty),
            ChatReaction.THUMBS_DOWN, new Look(BootstrapIcons.HAND_THUMBS_DOWN_FILL,
                    ChatTexts::thumbsDownTextProperty));

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    /** The message whose reactions the row shows, null for none. */
    private ChatMessage message;
    /** Watches the people's names and the texts the chips show, and shows the message's reactions anew. */
    private final Watch watch = new Watch(() -> show(message));

    ReactionChips(ChatView view) {
        this.view = view;
        this.model = view.getModel();
        this.texts = view.texts();
        getStyleClass().add("chat-reactions");
    }

    /** Shows the reactions of a message, or none for null. */
    void show(ChatMessage message) {
        watch.clear();
        this.message = message;
        List<Node> chips = new ArrayList<>();
        if (message != null) {
            boolean offered = view.canReact(message);
            for (ChatReaction reaction : ChatReaction.all()) {
                List<ChatPerson> people = peopleOf(message, reaction);
                if (!people.isEmpty()) {
                    chips.add(chip(message, reaction, people, offered));
                }
            }
            watch.values(texts.heartTextProperty(), texts.thumbsUpTextProperty(), texts.thumbsDownTextProperty(),
                    texts.reactionTooltipTextProperty(), texts.reactionYouTextProperty(),
                    texts.reactionNamesTextProperty(), texts.reactionMoreTextProperty(),
                    texts.reactionAccessibleTextProperty(), texts.reactionAddTextProperty(),
                    texts.reactionTakeBackTextProperty(), view.onReactProperty(), view.maySend());
            for (ChatPerson person : message.getReactions().keySet()) {
                watch.values(person.displayNameProperty());
            }
        }
        getChildren().setAll(chips);
    }

    /** Whether the row shows no chip. */
    boolean isEmpty() {
        return getChildren().isEmpty();
    }

    /** The people who gave the message the reaction, the reader first, then the others in the map's order. */
    private List<ChatPerson> peopleOf(ChatMessage message, ChatReaction reaction) {
        List<ChatPerson> people = new ArrayList<>();
        for (Map.Entry<ChatPerson, ChatReaction> entry : message.getReactions().entrySet()) {
            if (entry.getValue() == reaction) {
                if (model.isReader(entry.getKey())) {
                    people.addFirst(entry.getKey());
                } else {
                    people.add(entry.getKey());
                }
            }
        }
        return people;
    }

    /**
     * The chip of a reaction the people gave, the reader first among them; while the message offers reacting, a click
     * on it reacts.
     */
    private Button chip(ChatMessage message, ChatReaction reaction, List<ChatPerson> people, boolean offered) {
        boolean mine = model.isReader(people.getFirst());
        Label count = new Label(String.valueOf(people.size()));
        count.getStyleClass().add("chat-reaction-count");
        count.setMinWidth(USE_PREF_SIZE);
        HBox content = new HBox(ICON_GAP, icon(reaction), count);
        content.setAlignment(Pos.CENTER_LEFT);
        Button chip = new Button(null, content);
        chip.getStyleClass().add("chat-reaction");
        chip.pseudoClassStateChanged(MINE, mine);
        chip.pseudoClassStateChanged(OFFERED, offered);
        chip.setFocusTraversable(false);
        chip.setMinWidth(USE_PREF_SIZE);
        String name = nameProperty(texts, reaction).get();
        String names = names(people);
        String tooltip = ChatFormat.fill(texts.getReactionTooltipText(), name, names);
        if (offered) {
            tooltip += "\n" + (mine ? texts.getReactionTakeBackText() : texts.getReactionAddText());
            chip.setOnAction(event -> view.react(message, reaction));
        }
        chip.setTooltip(new Tooltip(tooltip));
        chip.setAccessibleText(ChatFormat.fill(texts.getReactionAccessibleText(), name, people.size(), names));
        return chip;
    }

    /**
     * Who gave a reaction, as its tooltip and accessible text name them: the reader as <i>you</i> and the others by
     * their display names, at most ten, then <i>and 3 more</i> for the rest; the last two joined by the texts' word,
     * the others by commas.
     */
    private String names(List<ChatPerson> people) {
        List<String> named = new ArrayList<>();
        for (ChatPerson person : people.subList(0, Math.min(people.size(), MOST_NAMES))) {
            named.add(model.isReader(person) ? texts.getReactionYouText() : person.getDisplayName());
        }
        if (people.size() > named.size()) {
            return String.join(", ", named) + " " + ChatFormat.fill(texts.getReactionMoreText(),
                    people.size() - named.size());
        }
        if (named.size() == 1) {
            return named.getFirst();
        }
        return ChatFormat.fill(texts.getReactionNamesText(), String.join(", ", named.subList(0, named.size() - 1)),
                named.getLast());
    }

    /** The icon of a reaction in its colour: {@code chat-reaction-icon} and {@code chat-reaction-} with its id. */
    static FontIcon icon(ChatReaction reaction) {
        FontIcon icon = FontIcon.of(ikon(reaction));
        icon.getStyleClass().addAll("chat-reaction-icon", "chat-reaction-" + reaction.getId());
        return icon;
    }

    /** The theme's icon of a reaction. */
    static Ikon ikon(ChatReaction reaction) {
        return LOOKS.get(reaction).ikon();
    }

    /** The text of a reaction's name. */
    static StringProperty nameProperty(ChatTexts texts, ChatReaction reaction) {
        return LOOKS.get(reaction).name().apply(texts);
    }

    /**
     * How the view shows a reaction: the theme's icon and the text of its name.
     *
     * @param ikon the icon
     * @param name the text of the name among the texts
     */
    private record Look(Ikon ikon, Function<ChatTexts, StringProperty> name) {
    }
}
