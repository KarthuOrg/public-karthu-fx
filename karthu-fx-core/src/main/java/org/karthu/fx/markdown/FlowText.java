package org.karthu.fx.markdown;

import javafx.scene.Node;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.karthu.fx.markdown.emoji.SystemEmojis;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

/**
 * The text of a text flow as the search reads it, beside the positions the flow counts. The two differ where a run
 * shows less than was written ({@link OutlineText}) and where the flow holds a node: an emoji ({@link EmojiNode}) is
 * one position of the flow and as many characters of the text as the text it counts as has; an image is a position no
 * match takes, so the text ends before it and a new one starts after it. An image in a table's cell is a run of its
 * own, its icon ({@link FontIcon}), and ends the text the same way.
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
            if (child instanceof Text run && !(run instanceof FontIcon)) {
                addRun(stretch, run, position);
                position += run.getText().length();
            } else if (child instanceof EmojiNode emoji) {
                stretch.add(emoji.text(), position, 1);
                position++;
            } else {
                position += child instanceof Text icon ? icon.getText().length() : 1;
                stretch = new Stretch(position);
                stretches.add(stretch);
            }
        }
    }

    /**
     * Adds a run's text as written; what the run leaves out takes no position.
     */
    private static void addRun(Stretch stretch, Text run, int position) {
        if (!(run instanceof OutlineText)) {
            stretch.text.append(run.getText());
            return;
        }
        String written = OutlineText.written(run);
        int next = position;
        int index = 0;
        while (index < written.length()) {
            int leftOut = SystemEmojis.leftOutAt(written, index);
            if (leftOut > 0) {
                stretch.add(written.substring(index, index + leftOut), next, 0);
                index += leftOut;
            } else {
                stretch.text.append(written.charAt(index));
                next++;
                index++;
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
     * How many {@link #searchTexts()} the flow has.
     *
     * @return the number, at least one
     */
    int textCount() {
        return stretches.size();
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
     * A part of a stretch that takes another number of positions in the flow than its text has characters: an emoji or
     * what a run leaves out after one.
     *
     * @param start    where its text starts in the stretch's text
     * @param end      where its text ends there
     * @param position its first position in the flow
     * @param length   how many positions it takes there
     */
    private record Part(int start, int end, int position, int length) {
    }

    /**
     * The text between two images.
     */
    private static final class Stretch {

        private final int start;
        private final StringBuilder text = new StringBuilder();
        private final List<Part> parts = new ArrayList<>();

        /**
         * Starts an empty stretch.
         *
         * @param start its position in the flow
         */
        Stretch(int start) {
            this.start = start;
        }

        void add(String written, int position, int length) {
            parts.add(new Part(text.length(), text.length() + written.length(), position, length));
            text.append(written);
        }

        /**
         * The flow's position of a place between two characters of the text.
         *
         * @param index the place in the text
         * @param after whether a place within a part's text stands for the position after the part, else for the one
         *              before it
         */
        int position(int index, boolean after) {
            int textBefore = 0;
            int positionBefore = start;
            for (Part part : parts) {
                if (index <= part.start()) {
                    break;
                }
                if (index < part.end()) {
                    return after ? part.position() + part.length() : part.position();
                }
                textBefore = part.end();
                positionBefore = part.position() + part.length();
            }
            return positionBefore + index - textBefore;
        }
    }
}
