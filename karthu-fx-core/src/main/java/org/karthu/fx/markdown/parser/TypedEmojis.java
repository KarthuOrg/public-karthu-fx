package org.karthu.fx.markdown.parser;

/**
 * Which emojis typed with letters and marks the parser reads as emojis. An emoji's own character always is one.
 *
 * @param smileys whether a typed smiley such as {@code :-)} becomes its emoji
 * @param names   whether a name in colons such as {@code :rocket:} becomes its emoji; else it stays as typed as a whole,
 *                so no smiley is read in it either
 */
public record TypedEmojis(boolean smileys, boolean names) {

    /**
     * Smileys and names both.
     */
    public static final TypedEmojis ALL = new TypedEmojis(true, true);
}
