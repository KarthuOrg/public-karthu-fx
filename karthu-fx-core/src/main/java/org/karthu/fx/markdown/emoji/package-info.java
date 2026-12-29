/**
 * The emojis of the Markdown view and of the chat: the set with the list it is read from
 * ({@link org.karthu.fx.markdown.emoji.EmojiSet}, the resource {@code emojis.txt}), the drawings, an SVG file per emoji
 * beside the list, with the reader that turns a file into JavaFX shapes, and what a text shows of an emoji without a
 * drawing ({@link org.karthu.fx.markdown.emoji.SystemEmojis}). An emoji joins the set with a file and a line of the
 * list, never with code. Internal: the package is not exported, and an application reaches the emojis only through the
 * two views.
 */
package org.karthu.fx.markdown.emoji;
