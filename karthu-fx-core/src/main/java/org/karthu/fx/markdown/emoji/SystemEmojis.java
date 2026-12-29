package org.karthu.fx.markdown.emoji;

import java.util.Locale;

/**
 * How the system's fonts show an emoji without a drawing. macOS draws it in colour and needs everything that belongs to
 * it for that. Everywhere else the fonts show an outline in the text's colour, and JavaFX draws what belongs to the
 * emoji beside it, as an empty box: a variation selector, a keycap's frame and a skin tone. So a run leaves them out
 * there, by the one rule of {@link #leftOutAt(String, int)}.
 */
public final class SystemEmojis {

    /** The frame of a keycap, a combining character after its digit. */
    private static final char KEYCAP = '\u20E3';

    private static final boolean IN_COLOUR =
            System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac");

    private SystemEmojis() {
    }

    /**
     * Whether the system draws the emojis of a text in colour.
     *
     * @return true on macOS
     */
    public static boolean inColour() {
        return IN_COLOUR;
    }

    /**
     * A text as a run draws it on this system: {@link #outlines(String)} but where the system draws emojis in colour.
     *
     * @param text the text
     * @return the text to draw
     */
    public static String drawable(String text) {
        return IN_COLOUR ? text : outlines(text);
    }

    /**
     * A text as a run draws it where the fonts have outlines only: without what {@link #leftOutAt(String, int)} leaves
     * out.
     *
     * @param text the text
     * @return the text to draw
     */
    public static String outlines(String text) {
        StringBuilder drawn = new StringBuilder(text.length());
        int position = 0;
        while (position < text.length()) {
            int leftOut = leftOutAt(text, position);
            if (leftOut == 0) {
                drawn.append(text.charAt(position));
                position++;
            } else {
                position += leftOut;
            }
        }
        return drawn.toString();
    }

    /**
     * How much of a text a run leaves out at a place where the fonts have outlines only: a variation selector, which
     * never shows by itself, a keycap's frame after a character, and a skin tone after an emoji that takes one. On
     * their own the last two are what the text shows, as in a row of the skin tones, and stay.
     *
     * @param text  the run's text
     * @param index the place, a position in the text
     * @return the number of {@code char}s left out from there on, 0 for none
     */
    public static int leftOutAt(String text, int index) {
        if (EmojiSet.isVariationSelector(text.charAt(index))) {
            return 1;
        }
        int codePoint = text.codePointAt(index);
        boolean skinTone = Character.isEmojiModifier(codePoint);
        if (codePoint != KEYCAP && !skinTone) {
            return 0;
        }
        int end = index;
        while (end > 0 && EmojiSet.isVariationSelector(text.charAt(end - 1))) {
            end--;
        }
        if (end == 0) {
            return 0;
        }
        int before = text.codePointBefore(end);
        boolean belongs = skinTone ? Character.isEmojiModifierBase(before)
                : !Character.isWhitespace(before) && !Character.isSpaceChar(before);
        return belongs ? Character.charCount(codePoint) : 0;
    }
}
