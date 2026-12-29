package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A ring in a room's history in the chat view's list: a bell, who rang, <i>Anna rang</i> or <i>You rang</i>, its time
 * and the answers to it, each after a dot, <i>· Ben is coming · Carl: not now</i>, in the order of its message's
 * {@linkplain ChatMessage#getRingAnswers() ring answers}, centred, as a {@link HistoryLine} looks, without an avatar
 * or a bubble. A cell keeps one and gives it the next ring as the list reuses the cell. It follows the answers, the
 * names of the people, the reader and the texts through weak listeners, so the model never holds on to it.
 */
final class RingLine extends HBox {

    private final ChatModel model;
    private final ChatTexts texts;
    private final FontIcon icon = new FontIcon(BootstrapIcons.BELL);
    private final Label text = new Label();
    private final Label time = new Label();
    private final Label answers = new Label();
    private final Watch watch = new Watch(this::fill);
    /** Watches the names of the people who answered, which change as the answers do. */
    private final Watch nameWatch = new Watch(this::fill);
    private ChatMessage ring;

    RingLine(ChatModel model) {
        this.model = model;
        this.texts = model.getTexts();
        getStyleClass().add("chat-ring-line");
        setAlignment(Pos.CENTER);
        icon.getStyleClass().add("chat-ring-line-icon");
        text.getStyleClass().add("chat-ring-line-text");
        time.getStyleClass().add("chat-ring-line-time");
        time.setMinWidth(USE_PREF_SIZE);
        answers.getStyleClass().add("chat-ring-line-answers");
        answers.setWrapText(true);
        answers.managedProperty().bind(answers.visibleProperty());
        getChildren().addAll(icon, text, time, answers);
    }

    /** Shows a ring, or nothing for null. */
    void show(ChatMessage ring) {
        watch.clear();
        this.ring = ring;
        if (ring != null) {
            watch.values(ring.getAuthor().displayNameProperty(), model.meProperty());
            watch.map(ring.getRingAnswers());
            watch.values(ChatFormat.formatTexts(texts));
            watch.values(texts.ringLineTextProperty(), texts.ringLineYouTextProperty(),
                    texts.ringLineAccessibleTextProperty(), texts.ringAnswerComingTextProperty(),
                    texts.ringAnswerNotNowTextProperty(), texts.ringAnswerYouComingTextProperty(),
                    texts.ringAnswerYouNotNowTextProperty(), texts.accessibleSeparatorTextProperty());
        }
        fill();
    }

    /** Shows who rang, the time and the answers, and says them to a screen reader. */
    private void fill() {
        nameWatch.clear();
        if (ring == null) {
            text.setText(null);
            time.setText(null);
            answers.setText(null);
            answers.setVisible(false);
            setAccessibleText(null);
            return;
        }
        ChatPerson author = ring.getAuthor();
        text.setText(model.isReader(author) ? texts.getRingLineYouText()
                : ChatFormat.fill(texts.getRingLineText(), author.getDisplayName()));
        time.setText(ChatFormat.time(texts, ring.getSentAt()));
        List<String> shown = shownAnswers();
        String separator = Objects.toString(texts.getAccessibleSeparatorText(), "");
        answers.setText(shown.stream().map(answer -> ANSWER_MARK + answer).collect(Collectors.joining(" ")));
        answers.setVisible(!shown.isEmpty());
        List<String> spoken = new ArrayList<>();
        spoken.add(ChatFormat.fill(texts.getRingLineAccessibleText(), text.getText(), time.getText()));
        spoken.addAll(shown);
        setAccessibleText(String.join(separator, spoken));
    }

    /** Before each answer on the line, the first too, which parts it from the time. */
    private static final String ANSWER_MARK = "· ";

    /**
     * The answers the line shows, in the map's order: <i>Ben is coming</i>, <i>Carl: not now</i>, the reader's own as
     * <i>You are coming</i> and <i>You: not now</i>; none for {@link ChatRingAnswer#STOPPED}, nor for an answer the
     * library does not show.
     */
    private List<String> shownAnswers() {
        List<String> shown = new ArrayList<>();
        for (Map.Entry<ChatPerson, ChatRingAnswer> entry : ring.getRingAnswers().entrySet()) {
            ChatPerson person = entry.getKey();
            nameWatch.values(person.displayNameProperty());
            boolean reader = model.isReader(person);
            ChatRingAnswer answer = entry.getValue();
            if (answer == ChatRingAnswer.COMING) {
                shown.add(reader ? texts.getRingAnswerYouComingText()
                        : ChatFormat.fill(texts.getRingAnswerComingText(), person.getDisplayName()));
            } else if (answer == ChatRingAnswer.NOT_NOW) {
                shown.add(reader ? texts.getRingAnswerYouNotNowText()
                        : ChatFormat.fill(texts.getRingAnswerNotNowText(), person.getDisplayName()));
            }
        }
        return shown;
    }
}
