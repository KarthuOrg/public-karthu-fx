package org.karthu.fx.markdown.emoji;

import java.util.Locale;

/**
 * How the system's fonts show an emoji without a drawing. macOS draws it in colour and needs the variation selector
 * U+FE0F after it for that. Everywhere else the fonts show an outline in the text's colour, and JavaFX draws the
 * selector beside it as an empty box.
 */
public final class SystemEmojis {

    /**
     * The variation selector, which asks for the coloured form of the character before it.
     */
    private static final String SELECTOR = "\uFE0F";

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
     * A text as a run draws it: without its variation selectors where they would show as empty boxes.
     *
     * @param text the text
     * @return the text to draw
     */
    public static String drawable(String text) {
        return IN_COLOUR ? text : text.replace(SELECTOR, "");
    }
}
