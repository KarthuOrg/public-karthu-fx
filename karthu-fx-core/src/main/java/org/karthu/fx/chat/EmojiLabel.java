package org.karthu.fx.chat;

import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.text.TextFlow;
import org.karthu.fx.markdown.emoji.Emoji;
import org.karthu.fx.markdown.emoji.EmojiDrawings;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.karthu.fx.markdown.emoji.EmojiSet;
import org.karthu.fx.markdown.emoji.SvgDrawing;
import org.karthu.fx.markdown.emoji.SystemEmojis;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * A label whose text shows its emojis as drawings, on at most a given number of lines: a text that needs more at the
 * label's width is cut off with the label's ellipsis, after a whole character and never within an emoji, and
 * shows more again once the label is wider. The label's text stays whole, for a screen reader too. The quote of a
 * reply, the reply bar and the bar of the important messages show a message's text through it.
 *
 * <p>In everything else it is a label: it takes the graphic, the gap and the font of one, is as high as one of the same
 * lines and passes the pointer on to what it lies on. Its text's colour is that of its runs, the style class
 * {@code text} inside its own, since a text with emojis is several runs with {@code markdown-emoji} nodes between them.
 */
final class EmojiLabel extends Label {

    /** How many lines the label shows at most. */
    private final int lines;
    /** Whether the emojis in the text show as drawings. */
    private boolean drawsEmojis;

    /**
     * Makes an empty label.
     *
     * @param styleClass the label's style class
     * @param lines      how many lines it shows at most
     */
    EmojiLabel(String styleClass, int lines) {
        this.lines = lines;
        getStyleClass().add(styleClass);
        // The height of more than one line depends on the width.
        setWrapText(lines > 1);
    }

    /**
     * Shows a text.
     *
     * @param shown       the text, null for none
     * @param drawsEmojis whether its emojis show as drawings; false for a text that shows exactly as typed, such as a
     *                    file's name
     * @param icon        the icon in front of it, null for none
     */
    void show(String shown, boolean drawsEmojis, Node icon) {
        if (this.drawsEmojis != drawsEmojis) {
            // The skin reads the text as it changes.
            this.drawsEmojis = drawsEmojis;
            setText(null);
        }
        setText(shown);
        setGraphic(icon);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new Lines(this);
    }

    /**
     * An emoji of the text with a drawing.
     *
     * @param emoji   the emoji
     * @param drawing its drawing
     * @param start   where it starts in the text
     * @param end     where it ends there
     */
    private record Drawn(Emoji emoji, SvgDrawing drawing, int start, int end) {
    }

    /**
     * The label's look: the icon and a text flow of the runs and the emojis, beside flows out of the scene that measure
     * the text, so that measuring changes nothing of what shows.
     */
    private static final class Lines extends SkinBase<EmojiLabel> {

        /**
         * How much of a text is read for a line, more characters than any screen shows on one: a longer text is cut
         * there, so that the quote of a very long message costs no more than that of a long one.
         */
        private static final int MOST_OF_A_LINE = 2000;

        private final EmojiLabel label;
        /** What shows: the whole text or the part before the cut, and the ellipsis. */
        private final TextFlow flow = new TextFlow();
        /** Measures the text as far as it is read. */
        private final TextFlow measured = new TextFlow();

        /** The text as far as it is read. */
        private String text = "";
        private final List<Drawn> emojis = new ArrayList<>();
        /** Where the text may be cut: after each of its characters and emojis. */
        private final List<Integer> ends = new ArrayList<>();
        /** Whether the label's text goes on after what is read. */
        private boolean longer;
        /** The height of a line. */
        private double lineHeight;
        /** The width the flow shows its text for, negative when it has to be made anew. */
        private double shownWidth = -1;
        /** How much of the text the flow shows, negative for nothing yet. */
        private int shownEnd = -1;

        Lines(EmojiLabel label) {
            super(label);
            this.label = label;
            // As a label: what it lies on gets the mouse too.
            consumeMouseEvents(false);
            registerChangeListener(label.textProperty(), text -> read());
            registerChangeListener(label.fontProperty(), font -> measure());
            registerChangeListener(label.graphicProperty(), graphic -> showGraphic());
            registerChangeListener(label.graphicTextGapProperty(), gap -> label.requestLayout());
            showGraphic();
            read();
        }

        private void showGraphic() {
            Node graphic = label.getGraphic();
            getChildren().setAll(graphic == null ? List.of(flow) : List.of(graphic, flow));
            label.requestLayout();
        }

        /** Reads the label's text: its emojis and where it may be cut. */
        private void read() {
            String whole = label.getText() == null ? "" : label.getText();
            emojis.clear();
            ends.clear();
            BreakIterator characters = BreakIterator.getCharacterInstance();
            characters.setText(whole);
            int at = 0;
            while (at < whole.length() && at < label.lines * MOST_OF_A_LINE) {
                EmojiSet.Found found = label.drawsEmojis ? EmojiSet.standard().at(whole, at) : null;
                SvgDrawing drawing = found == null ? null : EmojiDrawings.standard().of(found.emoji());
                int start = at;
                at = drawing == null ? characters.following(at) : found.end();
                if (drawing != null) {
                    emojis.add(new Drawn(found.emoji(), drawing, start, at));
                }
                ends.add(at);
            }
            text = whole.substring(0, at);
            longer = at < whole.length();
            measure();
        }

        /** Measures the text anew, as in another font. */
        private void measure() {
            Text line = run("X");
            // As the theme has the text of a label, and so that of the flow in it.
            line.setBoundsType(TextBoundsType.LOGICAL_VERTICAL_CENTER);
            lineHeight = Math.ceil(line.getLayoutBounds().getHeight());
            measured.getChildren().setAll(parts(text.length(), "", false));
            shownWidth = -1;
            shownEnd = -1;
            label.requestLayout();
        }

        /**
         * The runs and the emojis of the start of the text.
         *
         * @param end      where the start ends
         * @param ellipsis what follows it, empty for nothing
         * @param drawn    whether the emojis are drawn, else spaces of their width stand for them, to measure
         */
        private List<Node> parts(int end, String ellipsis, boolean drawn) {
            List<Node> parts = new ArrayList<>();
            int at = 0;
            for (Drawn emoji : emojis) {
                if (emoji.start() >= end) {
                    break;
                }
                if (emoji.start() > at) {
                    parts.add(run(text.substring(at, emoji.start())));
                }
                parts.add(drawn ? new EmojiNode(emoji.emoji(), text.substring(emoji.start(), emoji.end()),
                        emoji.drawing()) : space());
                at = emoji.end();
            }
            String rest = text.substring(at, end) + ellipsis;
            if (!rest.isEmpty()) {
                parts.add(run(rest));
            }
            return parts;
        }

        private Text run(String shown) {
            // An emoji without a drawing shows as in a message.
            Text run = new Text(label.drawsEmojis ? SystemEmojis.drawable(shown) : shown);
            run.setFont(label.getFont());
            run.getStyleClass().add("text");
            return run;
        }

        /** Stands for an emoji where the text is measured. */
        private Region space() {
            Region space = new Region();
            space.setPrefSize(EmojiNode.width(label.getFont()), 0);
            return space;
        }

        /** Shows the text as far as it fits a width. */
        private void showFor(double width) {
            if (width == shownWidth) {
                return;
            }
            shownWidth = width;
            boolean whole = !longer && lines(measured, width) <= label.lines;
            int end = whole ? text.length() : cut(width);
            if (end == shownEnd) {
                return;
            }
            shownEnd = end;
            flow.getChildren().setAll(parts(end, whole ? "" : label.getEllipsisString(), true));
            // The new parts take their font and colour now, not one pulse later.
            flow.applyCss();
        }

        /** Where the text is cut so that it fits a width with the ellipsis after it: the last such place. */
        private int cut(double width) {
            int fits = 0;
            int low = 0;
            int high = ends.size() - 1;
            while (low <= high) {
                int middle = (low + high) / 2;
                int end = withoutSpaces(ends.get(middle));
                TextFlow trial = new TextFlow();
                trial.getChildren().setAll(parts(end, label.getEllipsisString(), false));
                if (lines(trial, width) <= label.lines) {
                    fits = end;
                    low = middle + 1;
                } else {
                    high = middle - 1;
                }
            }
            return fits;
        }

        /** The end of the text before a place without the white space there: none stands before the ellipsis. */
        private int withoutSpaces(int end) {
            int last = end;
            while (last > 0 && Character.isWhitespace(text.charAt(last - 1))) {
                last--;
            }
            return last;
        }

        /** The room the icon takes in front of the text. */
        private double iconWidth() {
            Node graphic = label.getGraphic();
            return graphic == null ? 0 : snapSizeX(graphic.prefWidth(-1)) + label.getGraphicTextGap();
        }

        /** How many lines a measuring flow takes at a width. */
        private static int lines(TextFlow measuring, double width) {
            measuring.resize(width, 0);
            return measuring.getLayoutInfo().getTextLineCount();
        }

        /** The height of the lines that show at a width, of one line at least. */
        private double textHeight(double width) {
            return Math.clamp(lines(measured, width), 1, label.lines) * lineHeight;
        }

        @Override
        protected double computeMinWidth(double height, double top, double right, double bottom, double left) {
            return left + iconWidth() + right;
        }

        @Override
        protected double computePrefWidth(double height, double top, double right, double bottom, double left) {
            return left + iconWidth() + measured.prefWidth(-1) + right;
        }

        @Override
        protected double computeMaxWidth(double height, double top, double right, double bottom, double left) {
            return label.prefWidth(height);
        }

        @Override
        protected double computeMinHeight(double width, double top, double right, double bottom, double left) {
            return computePrefHeight(-1, top, right, bottom, left);
        }

        @Override
        protected double computePrefHeight(double width, double top, double right, double bottom, double left) {
            double room = width < 0 ? Double.MAX_VALUE : Math.max(0, width - left - iconWidth() - right);
            Node graphic = label.getGraphic();
            double iconHeight = graphic == null ? 0 : graphic.prefHeight(-1);
            return top + Math.max(iconHeight, textHeight(room)) + bottom;
        }

        @Override
        protected double computeMaxHeight(double width, double top, double right, double bottom, double left) {
            return label.prefHeight(width);
        }

        @Override
        protected void layoutChildren(double x, double y, double width, double height) {
            Node graphic = label.getGraphic();
            if (graphic != null) {
                positionInArea(graphic, x, y, graphic.prefWidth(-1), height, 0, HPos.LEFT, VPos.CENTER);
            }
            double icon = iconWidth();
            double room = Math.max(0, width - icon);
            showFor(room);
            double textHeight = textHeight(room);
            flow.resizeRelocate(x + icon, y + snapPositionY((height - textHeight) / 2), room, textHeight);
        }
    }
}
