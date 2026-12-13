package org.karthu.fx.markdown;

import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.markdown.MarkdownTestSupport.assertCodeRuns;
import static org.karthu.fx.markdown.MarkdownTestSupport.codeRunsByText;
import static org.karthu.fx.markdown.MarkdownTestSupport.layOut;

/**
 * Pascal code blocks, coloured by their lexer and in colours of their own, seen from outside the view: Markdown with a
 * fenced block in, the block's runs out, read by their text and their style classes (through
 * {@link MarkdownTestSupport#assertCodeRuns}) and by their fill.
 */
class MarkdownViewPascalColorsTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    /**
     * The cases of the Pascal lexer: what a case shows, the code, and the runs of its block.
     */
    static Stream<Arguments> pascalCases() {
        return Stream.of(
                // Reserved words and names.
                Arguments.of("reserved words in any case, names plain", "Begin x := y END",
                        List.of("keyword:Begin", "plain: x ", "operator::=", "plain: y ", "keyword:END")),
                Arguments.of("a procedure with its modifiers", "procedure Run; override;",
                        List.of("keyword:procedure", "plain: Run", "punctuation:;", "plain: ", "keyword:override",
                                "punctuation:;")),
                Arguments.of("an escaped reserved word is a name", "&begin := 1",
                        List.of("plain:&begin ", "operator::=", "plain: ", "number:1")),
                Arguments.of("routines named like modifiers stay plain", "Read(x); WriteLn",
                        List.of("plain:Read", "punctuation:(", "plain:x", "punctuation:);", "plain: WriteLn")),
                // Comments and directives.
                Arguments.of("the three comments", "// a\n{ b } (* c *)",
                        List.of("comment:// a", "plain:\n", "comment:{ b }", "plain: ", "comment:(* c *)")),
                Arguments.of("a reserved word inside a comment stays inside it", "{ begin end }",
                        List.of("comment:{ begin end }")),
                Arguments.of("compiler directives in braces and brackets", "{$mode objfpc}(*$H+*) {$I-}",
                        List.of("annotation:{$mode objfpc}(*$H+*)", "plain: ", "annotation:{$I-}")),
                Arguments.of("an unterminated comment runs to the end of the block", "x { open\nbegin",
                        List.of("plain:x ", "comment:{ open\nbegin")),
                // Strings and character codes.
                Arguments.of("a string with a doubled quote", "s := 'it''s';",
                        List.of("plain:s ", "operator::=", "plain: ", "string:'it''s'", "punctuation:;")),
                Arguments.of("character codes beside a string", "'a'#13#$0A",
                        List.of("string:'a'#13#$0A")),
                Arguments.of("an unterminated string ends at its line's end", "'open\nend",
                        List.of("string:'open", "plain:\n", "keyword:end")),
                // Numbers.
                Arguments.of("decimal, hex, octal and binary numbers", "1 2.5 1e-3 $FF &17 %101",
                        List.of("number:1", "plain: ", "number:2.5", "plain: ", "number:1e-3", "plain: ",
                                "number:$FF", "plain: ", "number:&17", "plain: ", "number:%101")),
                Arguments.of("a range is two numbers", "1..9",
                        List.of("number:1", "punctuation:..", "number:9")),
                Arguments.of("a number that runs into letters is no number", "12ab",
                        List.of("plain:12ab")),
                // Symbols.
                Arguments.of("operators and punctuation", "p^ := @a[i] <> b;",
                        List.of("plain:p", "operator:^", "plain: ", "operator::=", "plain: ", "operator:@",
                                "plain:a", "punctuation:[", "plain:i", "punctuation:]", "plain: ", "operator:<>",
                                "plain: b", "punctuation:;")),
                Arguments.of("an empty block is one empty run", "",
                        List.of("plain:")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pascalCases")
    @DisplayName("the Pascal lexer")
    void pascalRuns(String what, String code, List<String> expected) {
        assertCodeRuns("pascal", code, expected);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"pascal", "Delphi", "objectpascal", "lazarus", "pas"})
    @DisplayName("Pascal is known by each of its names, its block carrying code-language-pascal")
    void namesAndLanguageClass(String name) {
        MarkdownView view = layOut(new MarkdownView("```" + name + "\nbegin\n```"));
        Node block = view.lookup(".markdown-code-block");

        assertTrue(block.getStyleClass().contains("code-language-pascal"), name + ": " + block.getStyleClass());
        assertCodeRuns(name, "begin", List.of("keyword:begin"));
    }

    @Test
    @DisplayName("a block of another language carries its own class, a block without a language none")
    void otherLanguageClasses() {
        MarkdownView view = layOut(new MarkdownView("```yml\na: 1\n```\n\n```\nplain\n```"));
        List<Node> blocks = new ArrayList<>(view.lookupAll(".markdown-code-block"));

        assertTrue(blocks.get(0).getStyleClass().contains("code-language-yaml"), blocks.get(0).getStyleClass()
                .toString());
        assertFalse(blocks.get(1).getStyleClass().stream().anyMatch(styleClass -> styleClass.startsWith(
                "code-language-")), blocks.get(1).getStyleClass().toString());
    }

    @Test
    @DisplayName("in Nebula Dark Pascal takes the colours of Lazarus' Twilight while Java keeps its own")
    void darkColors() {
        MarkdownView view = layOut(new MarkdownView(blocks()));
        List<Node> blocks = new ArrayList<>(view.lookupAll(".markdown-code-block"));
        Map<String, Text> pascal = codeRunsByText(blocks.get(0));
        Map<String, Text> java = codeRunsByText(blocks.get(1));

        assertEquals(Color.web("#00FFFF"), pascal.get("begin").getFill(), "reserved word");
        assertEquals(Color.web("#FFFFFF"), pascal.get(" x ").getFill(), "plain code");
        assertEquals(Color.web("#00FFFF"), pascal.get(":=").getFill(), "symbol");
        assertEquals(Color.web("#FFFF00"), pascal.get("'a'").getFill(), "string");
        assertEquals(Color.web("#FF00FF"), pascal.get("$FF").getFill(), "number");
        assertEquals(Color.web("#808080"), pascal.get("{ c }").getFill(), "comment");
        assertEquals(Color.web("#FF0000"), pascal.get("{$H+}").getFill(), "directive");
        assertEquals(Color.web("#c88bff"), java.get("int").getFill(), "Java's keyword stays as it is");
        assertEquals(Color.web("#e0a84c"), java.get("\"a\"").getFill(), "Java's string stays as it is");
        assertEquals(Color.web("#1d1f33"), ((Region) blocks.get(0)).getBackground().getFills()
                .getFirst().getFill(), "the code background, as every block's");
    }

    @Test
    @DisplayName("in Nebula Light Pascal takes the colours of Lazarus' default scheme")
    void lightColors() {
        ThemeManager.setAppearance(Appearance.LIGHT);
        try {
            MarkdownView view = layOut(new MarkdownView(blocks()));
            Map<String, Text> pascal = codeRunsByText(view.lookup(".markdown-code-block"));

            assertEquals(Color.web("#000000"), pascal.get("begin").getFill(), "reserved word");
            assertEquals(Color.web("#000000"), pascal.get(" x ").getFill(), "plain code");
            assertEquals(Color.web("#FF0000"), pascal.get(":=").getFill(), "symbol");
            assertEquals(Color.web("#0000FF"), pascal.get("'a'").getFill(), "string");
            assertEquals(Color.web("#000080"), pascal.get("$FF").getFill(), "number");
            assertEquals(Color.web("#0000FF"), pascal.get("{ c }").getFill(), "comment");
            assertEquals(Color.web("#FF0000"), pascal.get("{$H+}").getFill(), "directive");
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    @Test
    @DisplayName("Pascal's reserved words are bold, its other pieces and Java's keywords not")
    void boldReservedWords() {
        MarkdownView view = layOut(new MarkdownView(blocks()));
        List<Node> blocks = new ArrayList<>(view.lookupAll(".markdown-code-block"));
        Map<String, Text> pascal = codeRunsByText(blocks.get(0));
        Map<String, Text> java = codeRunsByText(blocks.get(1));

        assertBold(pascal.get("begin"), true, "reserved word");
        assertBold(pascal.get("{$H+}"), false, "directive");
        assertBold(pascal.get("'a'"), false, "string");
        assertBold(pascal.get(" x "), false, "plain code");
        assertBold(java.get("int"), false, "Java's keyword");
    }

    @Test
    @DisplayName("a Pascal token set on one view changes that view's Pascal blocks")
    void pascalTokenOnTheView() {
        MarkdownView view = layOut(new MarkdownView(blocks()));
        Map<String, Text> pascal = codeRunsByText(view.lookup(".markdown-code-block"));

        view.setStyle("-fx-code-pascal-keyword-color: #ff8000;");
        MarkdownTestSupport.relayOut(view);

        assertEquals(Color.web("#ff8000"), pascal.get("begin").getFill());
    }

    /**
     * Asserts that a run is bold or not, where the code's family has a bold face: JavaFX finds none of a variable font
     * such as "Cascadia Mono", the code's family on a Windows machine without "JetBrains Mono NL".
     */
    private static void assertBold(Text run, boolean expected, String what) {
        Font font = run.getFont();
        if (isBold(Font.font(font.getFamily(), FontWeight.BOLD, font.getSize()))) {
            assertEquals(expected, isBold(font), what + " bold: " + font);
        }
    }

    private static boolean isBold(Font font) {
        return font.getStyle().toLowerCase(Locale.ROOT).contains("bold");
    }

    /**
     * A Pascal block with a piece of each colour and a Java block after it.
     */
    private static String blocks() {
        return "```pascal\nbegin x := 'a' + $FF; { c } {$H+}\n```\n\n```java\nint s = \"a\";\n```";
    }
}
