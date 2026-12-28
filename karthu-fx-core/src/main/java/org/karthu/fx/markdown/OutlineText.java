package org.karthu.fx.markdown;

import javafx.scene.text.Text;

/**
 * A run whose text holds the variation selector U+FE0F, which asks for the coloured form of the character before it, as
 * in an emoji without a drawing. The run draws its text without the selector: the fonts show the character as an
 * outline, and JavaFX draws the selector beside it as an empty box. It still counts as the text it was written as,
 * which {@link #written(Text)} gives for a run of any kind.
 *
 * <p>So the flow has fewer positions than the written text has characters: a selector belongs to the position before
 * it.
 */
final class OutlineText extends Text {

    /**
     * The variation selector for a character's coloured form.
     */
    static final char SELECTOR = '\uFE0F';

    private final String written;

    /**
     * Creates the run.
     *
     * @param written its text as written
     */
    OutlineText(String written) {
        super(written.replace(String.valueOf(SELECTOR), ""));
        this.written = written;
    }

    /**
     * A run's text as it was written.
     *
     * @param run a run of a text flow
     * @return the written text, for any other run the text it shows
     */
    static String written(Text run) {
        return run instanceof OutlineText outline ? outline.written : run.getText();
    }

    /**
     * A part of a run's text as it was written, the selectors that belong to its characters among it.
     *
     * @param run   a run of a text flow
     * @param start the part's first position in the text the run shows
     * @param end   the position after its last
     * @return the written text of the part
     */
    static String written(Text run, int start, int end) {
        if (run instanceof OutlineText outline) {
            return outline.written.substring(outline.writtenIndex(start), outline.writtenIndex(end));
        }
        return run.getText().substring(start, end);
    }

    /**
     * Where a position of the shown text is in the written one: after the selectors of the character before it.
     */
    private int writtenIndex(int position) {
        if (position == 0) {
            return 0;
        }
        int shown = 0;
        int index = 0;
        while (index < written.length() && (shown < position || written.charAt(index) == SELECTOR)) {
            if (written.charAt(index) != SELECTOR) {
                shown++;
            }
            index++;
        }
        return index;
    }

    /**
     * A plain text for the theme, whose rule for the smoothing of the letters goes by this name.
     */
    @Override
    public String getTypeSelector() {
        return Text.class.getSimpleName();
    }
}
