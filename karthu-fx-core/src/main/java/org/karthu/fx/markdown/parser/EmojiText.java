package org.karthu.fx.markdown.parser;

import org.karthu.fx.markdown.emoji.Emoji;

/**
 * An emoji of the set the view draws.
 *
 * @param emoji which one it is
 * @param text  the text it counts as, for copying and searching: the character as written, with the variation
 *              selector and the skin tone it carries, or the emoji's character for a name or a smiley
 * @param typed the source it was read from: the character as written, a name in colons or a smiley
 */
public record EmojiText(Emoji emoji, String text, String typed) implements Inline {

    /**
     * An emoji written as its character.
     *
     * @param emoji which one it is
     * @param text  the character as written
     */
    public EmojiText(Emoji emoji, String text) {
        this(emoji, text, text);
    }
}
