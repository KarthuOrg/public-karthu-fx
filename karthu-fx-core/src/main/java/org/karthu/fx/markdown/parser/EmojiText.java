package org.karthu.fx.markdown.parser;

import org.karthu.fx.markdown.emoji.Emoji;

/**
 * An emoji of the set the view draws.
 *
 * @param emoji which one it is
 * @param text  the text it counts as, for copying and searching: the character as written, with the variation
 *              selector and the skin tone it carries
 */
public record EmojiText(Emoji emoji, String text) implements Inline {
}
