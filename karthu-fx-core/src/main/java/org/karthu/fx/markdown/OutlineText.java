package org.karthu.fx.markdown;

import javafx.scene.text.Text;
import org.karthu.fx.markdown.emoji.SystemEmojis;

/**
 * A run that draws less than its text holds: what belongs to an emoji without a drawing and would show as an empty box
 * beside its outline, by the rule of {@link SystemEmojis#leftOutAt(String, int)}. It still counts as the text it was
 * written as, which {@link #written(Text)} gives for a run of any kind.
 *
 * <p>So the flow has fewer positions than the written text has characters: what the run leaves out belongs to the
 * position before it.
 */
final class OutlineText extends Text {

    private final String written;

    private OutlineText(String written, String drawn) {
        super(drawn);
        this.written = written;
    }

    /**
     * A run of a text where the system's fonts have outlines for the emojis without a drawing.
     *
     * @param written the text as written
     * @return the run, a plain one for a text that is drawn as written
     */
    static Text of(String written) {
        String drawn = SystemEmojis.outlines(written);
        return drawn.length() == written.length() ? new Text(written) : new OutlineText(written, drawn);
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
     * A part of a run's text as it was written, with what the run leaves out after its characters.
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
     * Where a position of the shown text is in the written one: after what is left out behind the character before it.
     */
    private int writtenIndex(int position) {
        if (position == 0) {
            return 0;
        }
        int shown = 0;
        int index = 0;
        while (index < written.length()) {
            int leftOut = SystemEmojis.leftOutAt(written, index);
            if (leftOut == 0 && shown++ == position) {
                break;
            }
            index += Math.max(leftOut, 1);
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
