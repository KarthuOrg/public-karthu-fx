package org.karthu.fx.markdown;

import javafx.scene.Node;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.karthu.fx.markdown.emoji.EmojiNode;

import java.util.ArrayList;
import java.util.List;

/**
 * The text of a text flow as the search reads it, beside the positions the flow counts. The two differ where the flow
 * holds a node: an emoji ({@link EmojiNode}) is one position of the flow and as many characters of the text as the text
 * it counts as has; an image is a position no match takes, so the text ends before it and a new one starts after it.
 *
 * <p>It is a picture of the flow at one moment, made anew for each question.
 */
final class FlowText {

    private final List<Stretch> stretches = new ArrayList<>();

    /**
     * Reads a flow.
     *
     * @param flow the flow with its runs, its nodes and any layers over them, which are unmanaged and no part of its
     *             text
     */
    FlowText(TextFlow flow) {
        int position = 0;
        Stretch stretch = new Stretch(position);
        stretches.add(stretch);
        for (Node child : flow.getChildren()) {
            if (!child.isManaged()) {
                continue;
            }
            if (child instanceof Text run) {
                String text = run.getText();
                stretch.text.append(text);
                position += text.length();
            } else if (child instanceof EmojiNode emoji) {
                stretch.addEmoji(emoji.text(), position);
                position++;
            } else {
                position++;
                stretch = new Stretch(position);
                stretches.add(stretch);
            }
        }
    }

    /**
     * The texts the search runs through, one for each stretch of the flow between its images.
     *
     * @return the texts, empty ones included: a flow with n images has n + 1
     */
    List<String> searchTexts() {
        List<String> texts = new ArrayList<>(stretches.size());
        for (Stretch stretch : stretches) {
            texts.add(stretch.text.toString());
        }
        return texts;
    }

    /**
     * A range of one of the {@link #searchTexts()} among the flow's positions. A range that starts or ends within an
     * emoji's text takes the emoji whole.
     *
     * @param text  the number of the text
     * @param start the range's first character
     * @param end   the position after the range's last character
     * @return the range in the flow
     */
    Segment.Range rangeOf(int text, int start, int end) {
        Stretch stretch = stretches.get(text);
        return new Segment.Range(stretch.position(start, false), stretch.position(end, true));
    }

    /**
     * An emoji of a stretch.
     *
     * @param start    where its text starts in the stretch's text
     * @param end      where its text ends there
     * @param position its position in the flow
     */
    private record Emoji(int start, int end, int position) {
    }

    /**
     * The text between two images.
     */
    private static final class Stretch {

        private final int start;
        private final StringBuilder text = new StringBuilder();
        private final List<Emoji> emojis = new ArrayList<>();

        /**
         * Starts an empty stretch.
         *
         * @param start its position in the flow
         */
        Stretch(int start) {
            this.start = start;
        }

        void addEmoji(String written, int position) {
            emojis.add(new Emoji(text.length(), text.length() + written.length(), position));
            text.append(written);
        }

        /**
         * The flow's position of a place between two characters of the text.
         *
         * @param index the place in the text
         * @param after whether a place within an emoji's text stands for the position after the emoji, else for the
         *              one before it
         */
        int position(int index, boolean after) {
            int textBefore = 0;
            int positionBefore = start;
            for (Emoji emoji : emojis) {
                if (index <= emoji.start()) {
                    break;
                }
                if (index < emoji.end()) {
                    return after ? emoji.position() + 1 : emoji.position();
                }
                textBefore = emoji.end();
                positionBefore = emoji.position() + 1;
            }
            return positionBefore + index - textBefore;
        }
    }
}
