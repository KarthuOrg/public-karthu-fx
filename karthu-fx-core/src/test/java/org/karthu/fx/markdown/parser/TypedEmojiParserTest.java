package org.karthu.fx.markdown.parser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.markdown.emoji.Emoji;
import org.karthu.fx.markdown.emoji.EmojiSet;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Emojis typed with letters and marks: a name between colons such as {@code :rocket:} and a smiley such as
 * {@code :-)}, where each becomes the emoji and where the text stays as typed.
 *
 * <p>As in {@link EmojiParserTest}, the expectations are HTML written by {@link HtmlFixture}, an emoji as
 * {@code <emoji name="rocket">} around the text it counts as, which is the emoji's character here.
 */
class TypedEmojiParserTest {

    private static final String ROCKET = emoji("rocket");
    private static final String SMILE = emoji("slightly_smiling_face");
    private static final String HEART = emoji("heart");
    private static final String KISS = emoji("kissing_heart");

    // --- Names -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a name between colons becomes its emoji, which counts as the emoji's character")
    void name() {
        assertHtml("<p>Go <emoji name=\"rocket\">\uD83D\uDE80</emoji> now</p>", "Go :rocket: now");
    }

    @Test
    @DisplayName("every name of the list is read, alone and with nothing but letters around it")
    void everyName() {
        for (Emoji emoji : EmojiSet.standard().emojis()) {
            String shown = emoji(emoji.names().getFirst());
            for (String name : emoji.names()) {
                assertHtml("<p>" + shown + "</p>", ":" + name + ":");
                assertHtml("<p>a" + shown + "b</p>", "a:" + name + ":b");
            }
        }
    }

    @Test
    @DisplayName("text of the form of a name that is none of the list stays as typed as a whole")
    void unknownName() {
        assertHtml("<p>A :fox_face: and :o:</p>", "A :fox_face: and :o:");
        assertHtml("<p>:p: " + ROCKET + "</p>", ":p: :rocket:");
        assertHtml("<p>:fox_face:" + ROCKET + "</p>", ":fox_face::rocket:");
        assertHtml("<p>:a:rocket:</p>", ":a:rocket:");
        assertHtml("<p>:Rocket: and :ROCKET:</p>", ":Rocket: and :ROCKET:");
        assertHtml("<p>12:30:45</p>", "12:30:45");
    }

    @Test
    @DisplayName("a name needs both colons, white space is no part of one, and emphasis between colons stays emphasis")
    void noName() {
        assertHtml("<p>:rocket and rocket: and :rocket :</p>", ":rocket and rocket: and :rocket :");
        assertHtml("<p>:" + ROCKET + ": ::</p>", "::rocket:: ::");
        assertHtml("<p>Note:<em>rocket</em>: and :<em>so</em>:</p>", "Note:_rocket_: and :_so_:");
        assertHtml("<p>:\nrocket:</p>", ":\nrocket:");
    }

    @Test
    @DisplayName("an escaped colon belongs to no name")
    void escapedName() {
        assertHtml("<p>:rocket: and :rocket:</p>", "\\:rocket: and :rocket\\:");
        assertHtml("<p>\\" + ROCKET + "</p>", "\\\\:rocket:");
    }

    @Test
    @DisplayName("both are read inside emphasis, links, headings, lists and quotes, and a name keeps its underscores")
    void everyPlace() {
        assertHtml("<h1>" + ROCKET + " Start " + SMILE + "</h1>", "# :rocket: Start :-)");
        assertHtml("<p><strong>" + ROCKET + "</strong> <em>" + ROCKET + "</em></p>", "**:rocket:** _:rocket:_");
        assertHtml("<p>_" + emoji("stuck_out_tongue") + "_x</p>", "_:stuck_out_tongue:_x");
        assertHtml("<p><a href=\"/a\">" + ROCKET + " " + SMILE + "</a></p>", "[:rocket: :-)](/a)");
        assertHtml("<ul>\n<li><input checked=\"\" disabled=\"\" type=\"checkbox\"> done " + SMILE + "</li>\n</ul>",
                "- [x] done :-)");
        assertHtml("<ul>\n<li>" + SMILE + "</li>\n</ul>", "- :-)");
        assertHtml("<blockquote>\n<p>" + ROCKET + " " + SMILE + "</p>\n</blockquote>", "> :rocket: :-)");
    }

    // --- Smileys ---------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("every typed form of the list becomes its emoji: alone, between words and between brackets")
    void everyTypedForm() {
        for (Emoji emoji : EmojiSet.standard().emojis()) {
            String shown = emoji(emoji.names().getFirst());
            for (String typed : emoji.typedForms()) {
                assertHtml("<p>" + shown + "</p>", typed);
                assertHtml("<p>so " + shown + " it is</p>", "so " + typed + " it is");
                assertHtml("<p>so (" + shown + ")</p>", "so (" + typed + ")");
            }
        }
    }

    @Test
    @DisplayName("a smiley counts between white space, punctuation and the ends of the text only")
    void boundaries() {
        assertHtml("<p>x&lt;3, 1&lt;3, C:D, a:) and Hello:-)</p>", "x<3, 1<3, C:D, a:) and Hello:-)");
        assertHtml("<p>:-)a, :Part, &lt;3x and 18-)</p>", ":-)a, :Part, <3x and 18-)");
        assertHtml("<p>\u00FC:-) :-)\u00FC</p>", "\u00FC:-) :-)\u00FC");
        assertHtml("<p>Great " + SMILE + ".</p>", "Great :-).");
        assertHtml("<p>(finally " + SMILE + ")</p>", "(finally :-))");
        assertHtml("<p>" + SMILE + ", " + SMILE + "! " + SMILE + "))</p>", ":-), :-)! :-)))");
        assertHtml("<p>\u201E" + SMILE + "\u201C &quot;" + SMILE + "&quot; \u00A0" + SMILE + "</p>",
                "\u201E:-)\u201C \":-)\" \u00A0:-)");
        assertHtml("<p>one " + SMILE + "\n" + SMILE + " two<br />\n" + SMILE + "</p>", "one :-)\n:-) two  \n:-)");
        assertHtml("<p>a " + HEART + " b &lt;4</p>", "a <3 b <4");
    }

    @Test
    @DisplayName("code, a link and an image directly before a smiley count as a word, whatever mark they end with")
    void afterCodeAndLinks() {
        assertHtml("<p><code>a</code>:-) <code>a</code> " + SMILE + "</p>", "`a`:-) `a` :-)");
        assertHtml("<p><a href=\"/a\">a</a>:-) <a href=\"/a\">a</a> " + SMILE + "</p>", "[a](/a):-) [a](/a) :-)");
        assertHtml("<p><img src=\"/a\" alt=\"a\" />:-)</p>", "![a](/a):-)");
        assertHtml("<p><a href=\"https://a.ch\">https://a.ch</a>:-)</p>", "<https://a.ch>:-)");
        assertHtml("<p><a href=\"https://a.ch\">https://a.ch</a>:)</p>", "https://a.ch:)");
        assertHtml("<p>" + SMILE + "<code>a</code>" + ", " + SMILE + "<a href=\"/a\">a</a></p>",
                ":-)`a`, :-)[a](/a)");
    }

    @Test
    @DisplayName("an emoji beside a smiley is no word: smileys side by side, a name, a character")
    void besideAnEmoji() {
        assertHtml("<p>" + SMILE + SMILE + " " + SMILE + " " + SMILE + "</p>", ":-):-) :-) :-)");
        assertHtml("<p>" + HEART + HEART + HEART + "</p>", "<3<3<3");
        assertHtml("<p>" + emoji("grinning") + emoji("grinning") + "</p>", ":D:D");
        assertHtml("<p>" + ROCKET + SMILE + ROCKET + "</p>", ":rocket::-):rocket:");
        assertHtml("<p>" + ROCKET + SMILE + ROCKET + "</p>", "\uD83D\uDE80:-)\uD83D\uDE80");
        // Outside the set, the second with the variation selector that asks for the coloured form.
        assertHtml("<p>\uD83E\uDD8A" + SMILE + "\uD83E\uDD8A \u263A\uFE0F" + SMILE + "</p>",
                "\uD83E\uDD8A:-)\uD83E\uDD8A \u263A\uFE0F:-)");
    }

    @Test
    @DisplayName("an escaped smiley and one with an escape inside show what was typed without the backslash")
    void escapedSmiley() {
        assertHtml("<p>:-) and :-) and &lt;3 and :-|</p>", "\\:-) and :-\\) and \\<3 and :-\\|");
        assertHtml("<p>\\" + SMILE + " \\ " + SMILE + "</p>", "\\\\:-) \\ :-)");
        assertHtml("<p>:" + SMILE + "</p>", "\\::-)");
    }

    @Test
    @DisplayName("a backslash keeps a smiley that starts with a digit or a letter as typed too, and only that: before"
            + " any other digit or letter it stays, as in CommonMark")
    void escapedSmileyWithoutPunctuation() {
        assertHtml("<p>8-) and (8-)), 8-)" + SMILE + "</p>", "\\8-) and (\\8-)), \\8-):-)");
        assertHtml("<p>\\" + emoji("sunglasses") + " <code>a</code>8-)</p>", "\\\\8-) `a`\\8-)");
        assertHtml("<p><strong>8-)</strong> <a href=\"/a\">8-)</a></p>", "**\\8-)** [\\8-)](/a)");
        assertHtml("<p><img src=\"/a\" alt=\"8-) :-)\" /></p>", "![\\8-) \\:-)](/a)");

        assertHtml("<p>\\8-)x \\8) \\8 \\so C:\\8-)x</p>", "\\8-)x \\8) \\8 \\so C:\\8-)x");
        assertHtml("<p><code>\\8-)</code> <a href=\"/a\" title=\"\\8-)\">a</a></p>", "`\\8-)` [a](/a \"\\8-)\")");
        assertHtml("<p>[https://a.ch/\\8-)/b]</p>", "[https://a.ch/\\8-)/b]");
        assertEquals("<p>\\8-)</p>", HtmlFixture.html("\\8-)", new TypedEmojis(false, true)));
    }

    @Test
    @DisplayName("an asterisk that closes an emphasis opened before is that mark, not the end of a smiley")
    void asteriskCloses() {
        assertHtml("<p><strong>Attention :</strong> hot</p>", "**Attention :** hot");
        assertHtml("<p><em>Attention :</em> hot</p>", "*Attention :* hot");
        assertHtml("<p><strong>so :-</strong> <em>so :-</em></p>", "**so :-** *so :-*");
        assertHtml("<p><em><strong>so :</strong></em></p>", "***so :***");
        assertHtml("<p><strong>a</strong> <strong>b :</strong></p>", "**a** **b :**");
        assertHtml("<p><strong>a <em>b</em> c :</strong></p>", "**a *b* c :**");
        assertHtml("<p><strong>a _b :</strong> c_</p>", "**a _b :** c_");
        assertHtml("<p><strong>[a :</strong></p>", "**[a :**");
        assertHtml("<p><a href=\"/a\"><em>a :</em></a></p>", "[*a :*](/a)");
        assertHtml("<p><strong>a <a href=\"/a\">b</a> :</strong></p>", "**a [b](/a) :**");
    }

    @Test
    @DisplayName("an asterisk that closes nothing ends the smiley, which opens no emphasis either")
    void asteriskEndsSmiley() {
        assertHtml("<p>" + KISS + " and <em>this</em></p>", ":-* and *this*");
        assertHtml("<p><em>this</em> and " + KISS + "</p>", "*this* and :-*");
        assertHtml("<p>" + KISS + KISS + " " + KISS + ", " + KISS + "</p>", ":-*:-* :*, :*");
        assertHtml("<p>* " + KISS + "</p>", "\\* :*");
        assertHtml("<p>2 * 3 " + KISS + "</p>", "2 * 3 :*");
        assertHtml("<p><strong>love " + KISS + " you</strong></p>", "**love :* you**");
        assertHtml("<p><strong>a _b " + KISS + " c</strong></p>", "**a _b :* c**");
        assertHtml("<p>**a <em>b " + KISS + "</em></p>", "**a *b :-**");
        assertHtml("<p><strong>a <a href=\"/a\">b " + KISS + "</a> c</strong></p>", "**a [b :-*](/a) c**");
        assertHtml("<p><a href=\"/a\">b*</a> " + KISS + "</p>", "[b*](/a) :*");
    }

    @Test
    @DisplayName("a smiley inside emphasis: with its own asterisk before those that close, and with other marks")
    void insideEmphasis() {
        assertHtml("<p><em>" + SMILE + "</em> <strong>" + SMILE + "</strong> <em>" + HEART + "</em></p>",
                "*:-)* **:-)** _<3_");
        assertHtml("<p><strong>Great " + SMILE + "</strong>, " + SMILE + " <strong>so</strong></p>",
                "**Great :-)**, :-) **so**");
        assertHtml("<p><em>so " + KISS + "</em></p>", "*so :-**");
        assertHtml("<p><em>so " + KISS + "</em>, you</p>", "*so :-**, you");
        assertHtml("<p><strong>so " + KISS + "</strong></p>", "**so :-***");
        assertHtml("<p><em>so " + KISS + "</em></p>", "_so :*_");
    }

    @Test
    @DisplayName("asterisks after a colon that open an emphasis are its marks")
    void asterisksOpen() {
        assertHtml("<p>Note :<strong>hot</strong> and :<strong>&quot;hot&quot;</strong></p>",
                "Note :**hot** and :**\"hot\"**");
        assertHtml("<p>Note :<em>hot</em></p>", "Note :*hot*");
    }

    @Test
    @DisplayName("the asterisks after a colon at the end of a text are marks if all of them close an emphasis and none"
            + " halves the two of a strong one, else the first is the smiley's: as the parser reads every short text"
            + " without smileys")
    void asterisksAsTheParserReadsThem() {
        for (String before : texts(List.of("*", "_", "a", " ", ":* "), 6)) {
            if (before.endsWith("a")) {
                // After a word no smiley starts.
                continue;
            }
            for (int asterisks = 1; asterisks <= 3; asterisks++) {
                String text = "a " + before + ":" + "*".repeat(asterisks);
                List<Boolean> kisses = new ArrayList<>();
                addKisses(inlines(text, TypedEmojis.ALL), kisses);
                boolean kiss = kisses.removeLast();
                // The kisses before, which the parser would read as marks without smileys, get another mark's shape.
                StringBuilder plain = new StringBuilder(text);
                int colon = -1;
                for (boolean kissBefore : kisses) {
                    colon = plain.indexOf(":", colon + 1);
                    if (kissBefore) {
                        plain.setCharAt(colon + 1, ';');
                    }
                }

                List<Inline> marks = inlines(plain.toString(), new TypedEmojis(false, false));
                boolean allClose = asterisksAtEnd(marks.getLast()) == 0;
                boolean halved = allClose && marks.getLast() instanceof Emphasis && marks.size() > 1
                        && asterisksAtEnd(marks.get(marks.size() - 2)) == 1;
                assertEquals(!allClose || halved, kiss, text);
            }
        }
    }

    @Test
    @DisplayName("long texts full of smileys, colons, brackets and open emphasis parse in a moment")
    void longTexts() {
        List<String> texts = List.of("_a __a ___a :* ".repeat(10_000), "*a :*, [".repeat(10_000) + "](",
                "**a :* ".repeat(10_000), ":a".repeat(50_000), ":" + "_".repeat(100_000), ":" + "a".repeat(100_000),
                ":*".repeat(50_000), "\\8-) ".repeat(50_000));

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> texts.forEach(MarkdownParser::parse));
    }

    @Test
    @DisplayName("long texts of addresses and what starts like one after a bracket that never closes, or closes at the"
            + " end only, parse in a moment")
    void longTextsAfterABracket() {
        List<String> texts = List.of("[" + "h".repeat(3_000_000), "[" + "http ".repeat(1_000_000),
                "[http://".repeat(500_000), "[http:// ".repeat(500_000), "[http://a ".repeat(500_000),
                "[" + "http://a ".repeat(500_000) + "]");

        for (String text : texts) {
            assertTimeoutPreemptively(Duration.ofSeconds(5), () -> MarkdownParser.parse(text),
                    () -> text.substring(0, 20) + "...");
        }
    }

    // --- What stays as typed ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("code keeps smileys and names: spans, fenced and indented blocks, HTML blocks")
    void codeLeftAlone() {
        assertHtml("<p><code>:-) :rocket:</code></p>", "`:-) :rocket:`");
        assertHtml("<pre><code>:-) :rocket:\n</code></pre>", "```\n:-) :rocket:\n```");
        assertHtml("<pre><code>:-) :rocket:\n</code></pre>", "    :-) :rocket:");
        assertHtml("<div>:-) :rocket:</div>", "<div>:-) :rocket:</div>");
    }

    @Test
    @DisplayName("an address and a title keep smileys and names: of links, images, in angle brackets, bare ones")
    void addressesLeftAlone() {
        assertHtml("<p><a href=\"/:-*:rocket:\" title=\":-) :rocket:\">a</a></p>", "[a](/:-*:rocket: \":-) :rocket:\")");
        assertHtml("<p><img src=\"/:-/:rocket:\" alt=\"a\" title=\":-) :rocket:\" /></p>",
                "![a](/:-/:rocket: \":-) :rocket:\")");
        assertHtml("<p><a href=\"https://a.ch/:-)/:rocket:\">https://a.ch/:-)/:rocket:</a></p>",
                "<https://a.ch/:-)/:rocket:>");
        assertHtml("<p><a href=\"https://a.ch/(:-)/:rocket:/x\">https://a.ch/(:-)/:rocket:/x</a></p>",
                "https://a.ch/(:-)/:rocket:/x");
    }

    @Test
    @DisplayName("an image's alt text keeps what was typed, also inside emphasis")
    void altTextLeftAlone() {
        assertHtml("<p><img src=\"/a\" alt=\"a :-) and :rocket:\" /></p>", "![a :-) and *:rocket:*](/a)");
        assertHtml("<p><a href=\"/b\"><img src=\"/a\" alt=\":-*\" /></a></p>", "[![:-*](/a)](/b)");
    }

    @Test
    @DisplayName("an address that becomes no link, in square brackets or quotation marks, keeps smileys and names too")
    void addressAsTextLeftAlone() {
        assertHtml("<p><a href=\"/a\">at https://a.ch/:x:/:-)/b " + SMILE + "</a></p>",
                "[at https://a.ch/:x:/:-)/b :-)](/a)");
        assertHtml("<p>[https://a.ch/:x:/] " + SMILE + "</p>", "[https://a.ch/:x:/] :-)");
        assertHtml("<p>&quot;https://a.ch/:x:/:-)&quot; " + SMILE + "</p>", "\"https://a.ch/:x:/:-)\" :-)");
        assertHtml("<p>[https://a.ch/:x: and " + ROCKET + "</p>", "[https://a.ch/:x: and :rocket:");
    }

    @Test
    @DisplayName("times, ratios, ports, paths and a number before a bracket hold no smiley")
    void everydayText() {
        for (String text : List.of("8:00-12:30", "1:1:1", "localhost:8080", "C:\\Users\\Dora", "D:/P", "file:///D:/a",
                "(8)", "1), 8)", "a:/b", "key:value", "List::of", "Note: (so)", ":-", ":", "::", "so:)")) {
            assertHtml("<p>" + text + "</p>", text);
        }
        assertHtml("<p>:-p:-p and " + emoji("stuck_out_tongue") + emoji("stuck_out_tongue") + "</p>",
                ":-p:-p and :-P:-P");
    }

    @Test
    @DisplayName("a table is cut into cells first, so a smiley with a | needs it escaped")
    void tables() {
        String table = """
                <table>
                <thead>
                <tr>
                <th>%s</th>
                <th>%s</th>
                </tr>
                </thead>
                <tbody>
                <tr>
                <td>%s</td>
                <td>%s</td>
                </tr>
                </tbody>
                </table>""";
        String neutral = emoji("neutral_face");
        assertHtml(table.formatted(SMILE, ROCKET, "so " + neutral, neutral),
                "| :-) | :rocket: |\n|---|---|\n| so :-\\| | :\\| |");
        assertHtml(table.formatted("a", "b", ":-", "c"), "| a | b |\n|---|---|\n| :-| c |");
    }

    // --- Switched off ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("each kind can be left as typed, everywhere in a text, while an emoji's character still shows as one")
    void switches() {
        String markdown = "# :-) :rocket: \uD83D\uDE80\n\n> - :-) :rocket: :o:\n\n| :-) | :rocket: |\n|---|---|";
        String html = """
                <h1>%1$s %2$s %3$s</h1>
                <blockquote>
                <ul>
                <li>%1$s %2$s :o:</li>
                </ul>
                </blockquote>
                <table>
                <thead>
                <tr>
                <th>%1$s</th>
                <th>%2$s</th>
                </tr>
                </thead>
                </table>""";

        assertEquals(html.formatted(SMILE, ROCKET, ROCKET), HtmlFixture.html(markdown));
        assertEquals(html.formatted(":-)", ROCKET, ROCKET),
                HtmlFixture.html(markdown, new TypedEmojis(false, true)));
        assertEquals(html.formatted(SMILE, ":rocket:", ROCKET),
                HtmlFixture.html(markdown, new TypedEmojis(true, false)));
        assertEquals(html.formatted(":-)", ":rocket:", ROCKET),
                HtmlFixture.html(markdown, new TypedEmojis(false, false)));
    }

    // --- Helpers ---------------------------------------------------------------------------------------------------

    /**
     * An emoji of the list as the fixture writes it, by its first name.
     */
    private static String emoji(String name) {
        for (Emoji emoji : EmojiSet.standard().emojis()) {
            if (emoji.names().getFirst().equals(name)) {
                return "<emoji name=\"" + name + "\">" + emoji.character() + "</emoji>";
            }
        }
        throw new AssertionError("no emoji " + name);
    }

    /**
     * Every text made of up to a number of the parts, the empty one too.
     */
    private static List<String> texts(List<String> parts, int most) {
        List<String> texts = new ArrayList<>(List.of(""));
        int shorter = 0;
        for (int length = 1; length <= most; length++) {
            int end = texts.size();
            for (; shorter < end; shorter++) {
                for (String part : parts) {
                    texts.add(texts.get(shorter) + part);
                }
            }
        }
        return texts;
    }

    /**
     * The inlines of a text of one paragraph.
     */
    private static List<Inline> inlines(String text, TypedEmojis typed) {
        return ((Paragraph) MarkdownParser.parse(text, typed).blocks().getFirst()).content();
    }

    /**
     * Adds for each colon of a text whether it became a smiley or stayed a colon, in the order of the text.
     */
    private static void addKisses(List<Inline> inlines, List<Boolean> kisses) {
        for (Inline inline : inlines) {
            switch (inline) {
                case PlainText plain -> plain.text().chars().filter(c -> c == ':').forEach(colon -> kisses.add(false));
                case EmojiText emoji -> kisses.add(true);
                case Emphasis emphasis -> addKisses(emphasis.content(), kisses);
                case Strong strong -> addKisses(strong.content(), kisses);
                default -> throw new AssertionError(inline);
            }
        }
    }

    /**
     * How many asterisks an inline ends with as text.
     */
    private static int asterisksAtEnd(Inline inline) {
        String text = inline instanceof PlainText plain ? plain.text() : "";
        return text.length() - text.replaceFirst("\\*+$", "").length();
    }

    private static void assertHtml(String expected, String markdown) {
        assertEquals(expected, HtmlFixture.html(markdown));
    }
}
