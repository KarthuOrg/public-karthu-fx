package org.karthu.fx.markdown.parser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.emoji.Emoji;
import org.karthu.fx.markdown.emoji.EmojiSet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Emojis in a text: which characters the parser reads as an emoji of the set, what it counts as, and where the text is
 * left alone.
 *
 * <p>As in {@link MarkdownParserTest}, the expectations are HTML written by {@link HtmlFixture}, an emoji as
 * {@code <emoji name="rocket">} around the text it counts as.
 */
class EmojiParserTest {

    private static final String ROCKET = "\uD83D\uDE80";
    private static final String FIRE = "\uD83D\uDD25";
    private static final String THUMB = "\uD83D\uDC4D";
    private static final String FOX = "\uD83E\uDD8A";
    private static final String HEART = "\u2764";

    /** The variation selectors that ask for the text's and for the coloured form of the character before them. */
    private static final String AS_TEXT = "\uFE0E";
    private static final String AS_EMOJI = "\uFE0F";

    /** Joins the emojis around it to one. */
    private static final String JOINER = "\u200D";
    private static final String MEDIUM_SKIN = "\uD83C\uDFFD";

    @Test
    @DisplayName("an emoji of the set becomes an inline of its own between the text around it")
    void emojiInText() {
        assertHtml("<p>Go " + emoji("rocket", ROCKET) + " now</p>", "Go " + ROCKET + " now");
        assertHtml("<p>" + emoji("rocket", ROCKET) + emoji("rocket", ROCKET) + "x</p>", ROCKET + ROCKET + "x");
    }

    @Test
    @DisplayName("every emoji of the list is read, alone in a line")
    void everyEmojiOfTheList() {
        for (Emoji emoji : EmojiSet.standard().emojis()) {
            assertHtml("<p>" + emoji(emoji.names().getFirst(), emoji.character()) + "</p>", emoji.character());
        }
    }

    @Test
    @DisplayName("an emoji with and without the variation selector is the same one, and counts as it was written")
    void variationSelector() {
        assertHtml("<p>" + emoji("heart", HEART) + " " + emoji("heart", HEART + AS_EMOJI) + "</p>",
                HEART + " " + HEART + AS_EMOJI);
        assertHtml("<p>" + emoji("rocket", ROCKET + AS_EMOJI) + "!</p>", ROCKET + AS_EMOJI + "!");
    }

    @Test
    @DisplayName("a skin tone belongs to the emoji before it and to the text it counts as")
    void skinTone() {
        assertHtml("<p>" + emoji("+1", THUMB + MEDIUM_SKIN) + "!</p>", THUMB + MEDIUM_SKIN + "!");
        assertHtml("<p>" + MEDIUM_SKIN + "</p>", MEDIUM_SKIN);
    }

    @Test
    @DisplayName("a character the text asks to show as text stays text")
    void askedForAsText() {
        assertHtml("<p>I " + HEART + AS_TEXT + " it</p>", "I " + HEART + AS_TEXT + " it");
    }

    @Test
    @DisplayName("no part of a joined sequence is read, neither its start nor its end")
    void joinedSequence() {
        String heartOnFire = HEART + AS_EMOJI + JOINER + FIRE;
        assertHtml("<p>" + heartOnFire + "</p>", heartOnFire);
        assertHtml("<p>" + HEART + JOINER + FIRE + "</p>", HEART + JOINER + FIRE);
        assertHtml("<p>" + THUMB + MEDIUM_SKIN + JOINER + FOX + "</p>", THUMB + MEDIUM_SKIN + JOINER + FOX);
        assertHtml("<p>" + heartOnFire + emoji("fire", FIRE) + "</p>", heartOnFire + FIRE);
    }

    @Test
    @DisplayName("an emoji the set does not have stays text")
    void outsideTheSet() {
        assertHtml("<p>A " + FOX + " and \u263A" + AS_EMOJI + "</p>", "A " + FOX + " and \u263A" + AS_EMOJI);
    }

    @Test
    @DisplayName("an emoji is read in every kind of text: heading, emphasis, link, list, task, quote and table")
    void everyPlace() {
        String rocket = emoji("rocket", ROCKET);
        assertHtml("<h2>" + rocket + " Start</h2>", "## " + ROCKET + " Start");
        assertHtml("<p><strong>" + rocket + "</strong> <em>a" + rocket + "</em></p>",
                "**" + ROCKET + "** *a" + ROCKET + "*");
        assertHtml("<p><a href=\"/start\">to " + rocket + "</a></p>", "[to " + ROCKET + "](/start)");
        assertHtml("<ul>\n<li><input checked=\"\" disabled=\"\" type=\"checkbox\"> " + rocket + "</li>\n</ul>",
                "- [x] " + ROCKET);
        assertHtml("<blockquote>\n<p>" + rocket + "</p>\n</blockquote>", "> " + ROCKET);
        assertHtml("<table>\n<thead>\n<tr>\n<th>" + rocket + "</th>\n</tr>\n</thead>\n<tbody>\n<tr>\n<td>"
                + rocket + "</td>\n</tr>\n</tbody>\n</table>", "| " + ROCKET + " |\n|---|\n| " + ROCKET + " |");
        // A backslash escapes ASCII punctuation only.
        assertHtml("<p>\\" + rocket + "</p>", "\\" + ROCKET);
    }

    @Test
    @DisplayName("code keeps its characters: spans, fenced and indented blocks, HTML blocks")
    void codeLeftAlone() {
        assertHtml("<p><code>" + ROCKET + "</code></p>", "`" + ROCKET + "`");
        assertHtml("<pre><code>" + ROCKET + "\n</code></pre>", "```\n" + ROCKET + "\n```");
        assertHtml("<pre><code>" + ROCKET + "\n</code></pre>", "    " + ROCKET);
        assertHtml("<div>" + ROCKET + "</div>", "<div>" + ROCKET + "</div>");
    }

    @Test
    @DisplayName("addresses, titles and an image's alt text keep their characters")
    void addressesAndAltTextLeftAlone() {
        List<Inline> inlines = InlineParser.parseInlines("[a](/" + ROCKET + " \"" + ROCKET + "\") https://a.ch/"
                + ROCKET + " <https://b.ch/" + ROCKET + "> ![an " + ROCKET + "](/" + ROCKET + " \"" + ROCKET + "\")",
                TypedEmojis.ALL);

        assertEquals(List.of(
                new Link("/" + ROCKET, ROCKET, List.of(new PlainText("a"))),
                new PlainText(" "),
                Link.autolink("https://a.ch/" + ROCKET),
                new PlainText(" "),
                Link.autolink("https://b.ch/" + ROCKET),
                new PlainText(" "),
                new Image("/" + ROCKET, ROCKET, "an " + ROCKET)), inlines);
    }

    private static String emoji(String name, String text) {
        return "<emoji name=\"" + name + "\">" + text + "</emoji>";
    }

    private static void assertHtml(String expected, String markdown) {
        assertEquals(expected, HtmlFixture.html(markdown));
    }
}
