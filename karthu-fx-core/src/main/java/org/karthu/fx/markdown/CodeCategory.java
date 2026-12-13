package org.karthu.fx.markdown;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The category of a piece of code in a coloured code block of the {@link MarkdownView}: keyword, string, comment and
 * so on. A {@link CodeLexer} cuts a block's code into {@link CodePiece pieces}, each of one category, and the view
 * colours each piece by its category. Text between pieces is plain code, in the block's code colour
 * {@code -fx-code-block-text-color} (white in Nebula Dark, black in Nebula Light).
 *
 * <p><b>Base and fine categories.</b> Nine categories are <em>base</em> categories with a colour of their own, so that
 * nine colours colour every language completely. The fourteen others are <em>fine</em> categories: each falls back
 * to another category ({@link #fallback()}), whose style class its runs carry too, three of them (operator,
 * punctuation, emphasis) to the plain code, and the theme gives it a colour of its own or another category's.
 *
 * <p><b>CSS.</b> Every category is a CSS variable of karthu-fx's theme, named like {@code -fx-code-text-color}
 * ({@link #colorVariable()}): {@code -fx-code-keyword-color}, {@code -fx-code-annotation-color} and so on, defined at
 * the theme's root. A base variable holds its colour, a fine one a colour of its own or a reference to another variable
 * ({@code -fx-code-doc-color: -fx-code-comment-color}), so a base colour set on one view with {@code setStyle} also
 * changes the fine categories of that view that refer to it. Each piece's text node carries the style class of its
 * category ({@link #styleClass()}, {@code code-keyword}) and the classes of every category its fallback chain passes:
 * an annotation carries {@code code-annotation} and {@code code-keyword}, a constant {@code code-constant},
 * {@code code-literal} and {@code code-number}. So an own rule for {@code code-keyword} (an underline, say) also
 * reaches annotations, and one for {@code code-annotation} only them. The colours follow the editor of Lazarus: Nebula
 * Dark its colour scheme Twilight on a black code block, Nebula Light its default scheme on a white one, each with the
 * plain code of a block in {@code -fx-code-block-text-color} on {@code -fx-code-block-background-color}. Both schemes
 * make some classes bold as Lazarus does: {@code code-keyword}, {@code code-tag} and {@code code-heading}, and in
 * Nebula Light {@code code-comment} too. Bold shows only when the code font has a bold face: JavaFX finds none of a
 * variable font such as "Cascadia Mono".
 *
 * <p>Categories are never removed; new fine categories with a fallback may be added.
 */
public enum CodeCategory {

    /**
     * Comments. Style class {@code code-comment}, variable {@code -fx-code-comment-color}, default {@code #808080} in
     * Nebula Dark, {@code #0000FF} in Nebula Light.
     */
    COMMENT(true, null),

    /**
     * Keywords of a language. Style class {@code code-keyword}, variable {@code -fx-code-keyword-color}, default
     * {@code #00FFFF} in Nebula Dark, {@code #000000} in Nebula Light.
     */
    KEYWORD(true, null),

    /**
     * Text in quotes. Style class {@code code-string}, variable {@code -fx-code-string-color}, default {@code #FFFF00}
     * in Nebula Dark, {@code #0000FF} in Nebula Light.
     */
    STRING(true, null),

    /**
     * Numbers. Style class {@code code-number}, variable {@code -fx-code-number-color}, default {@code #FF00FF} in
     * Nebula Dark, {@code #000080} in Nebula Light.
     */
    NUMBER(true, null),

    /**
     * Type names. Style class {@code code-type}, variable {@code -fx-code-type-color}, default {@code #FFFFFF} in
     * Nebula Dark, {@code #000000} in Nebula Light.
     */
    TYPE(true, null),

    /**
     * A name followed by {@code (}, PowerShell commands such as {@code Get-ChildItem}. Style class
     * {@code code-function}, variable {@code -fx-code-function-color}, default {@code #FFFFFF} in Nebula Dark,
     * {@code #000000} in Nebula Light.
     */
    FUNCTION(true, null),

    /**
     * Variables: Bash and PowerShell variables, SQL parameters, YAML anchors. Style class {@code code-variable},
     * variable {@code -fx-code-variable-color}, default {@code #FFFFFF} in Nebula Dark, {@code #000000} in Nebula
     * Light.
     */
    VARIABLE(true, null),

    /**
     * Keys in JSON and YAML. Style class {@code code-property}, variable {@code -fx-code-property-color}, default
     * {@code #FFFFFF} in Nebula Dark, {@code #000000} in Nebula Light.
     */
    PROPERTY(true, null),

    /**
     * XML and HTML tags. Style class {@code code-tag}, variable {@code -fx-code-tag-color}, default {@code #00FFFF} in
     * Nebula Dark, {@code #000000} in Nebula Light.
     */
    TAG(true, null),

    /**
     * Documentation comments such as Javadoc. Falls back to {@link #COMMENT}. Style classes {@code code-doc} and
     * {@code code-comment}, variable {@code -fx-code-doc-color}, default {@code -fx-code-comment-color} in both
     * schemes.
     */
    DOC(false, COMMENT),

    /**
     * Java annotations, PowerShell attributes. Falls back to {@link #KEYWORD}. Style classes {@code code-annotation}
     * and {@code code-keyword}, variable {@code -fx-code-annotation-color}, default {@code #FF0000} in both schemes.
     */
    ANNOTATION(false, KEYWORD),

    /**
     * {@code true}, {@code false}, {@code null}, SQL {@code NULL}, PowerShell {@code $true}, {@code $false} and
     * {@code $null}. Falls back to {@link #NUMBER}. Style classes {@code code-literal} and {@code code-number},
     * variable {@code -fx-code-literal-color}, default {@code -fx-code-keyword-color} in both schemes.
     */
    LITERAL(false, NUMBER),

    /**
     * Java names in capitals only, at least two characters. Falls back to {@link #LITERAL}. Style classes
     * {@code code-constant}, {@code code-literal} and {@code code-number}, variable {@code -fx-code-constant-color},
     * default {@code -fx-code-block-text-color} in both schemes.
     */
    CONSTANT(false, LITERAL),

    /**
     * Escapes in strings, XML entities. Falls back to {@link #STRING}. Style classes {@code code-escape} and
     * {@code code-string}, variable {@code -fx-code-escape-color}, default {@code -fx-code-string-color} in both
     * schemes.
     */
    ESCAPE(false, STRING),

    /**
     * XML and HTML attribute names, PowerShell parameters. Falls back to {@link #NUMBER}. Style classes
     * {@code code-attribute} and {@code code-number}, variable {@code -fx-code-attribute-color}, default
     * {@code -fx-code-number-color} in both schemes.
     */
    ATTRIBUTE(false, NUMBER),

    /**
     * Operators. Falls back to the code text. Style class {@code code-operator}, variable
     * {@code -fx-code-operator-color}, default {@code #00FFFF} in Nebula Dark, {@code #FF0000} in Nebula Light.
     */
    OPERATOR(false, null),

    /**
     * Brackets and separators. Falls back to the code text. Style class {@code code-punctuation}, variable
     * {@code -fx-code-punctuation-color}, default {@code #00FFFF} in Nebula Dark, {@code #FF0000} in Nebula Light.
     */
    PUNCTUATION(false, null),

    /**
     * Markdown headings. Falls back to {@link #FUNCTION}. Style classes {@code code-heading} and {@code code-function},
     * variable {@code -fx-code-heading-color}, default {@code -fx-code-keyword-color} in both schemes.
     */
    HEADING(false, FUNCTION),

    /**
     * Markdown links and addresses. Falls back to {@link #PROPERTY}. Style classes {@code code-link} and
     * {@code code-property}, variable {@code -fx-code-link-color}, default {@code -fx-code-string-color} in both
     * schemes.
     */
    LINK(false, PROPERTY),

    /**
     * Markdown inline code and fences. Falls back to {@link #STRING}. Style classes {@code code-code} and
     * {@code code-string}, variable {@code -fx-code-code-color}, default {@code #00FF00} in Nebula Dark,
     * {@code #008000} in Nebula Light.
     */
    CODE(false, STRING),

    /**
     * Markdown list markers. Falls back to {@link #KEYWORD}. Style classes {@code code-list} and {@code code-keyword},
     * variable {@code -fx-code-list-color}, default {@code -fx-code-keyword-color} in both schemes.
     */
    LIST(false, KEYWORD),

    /**
     * Markdown quote lines. Falls back to {@link #COMMENT}. Style classes {@code code-quote} and {@code code-comment},
     * variable {@code -fx-code-quote-color}, default {@code -fx-code-comment-color} in both schemes.
     */
    QUOTE(false, COMMENT),

    /**
     * Markdown emphasis and strong emphasis. Falls back to the code text. Style class {@code code-emphasis}, variable
     * {@code -fx-code-emphasis-color}, default {@code -fx-code-block-text-color} in both schemes.
     */
    EMPHASIS(false, null);

    private final boolean base;
    private final CodeCategory fallback;
    private final String styleClass;
    private final String colorVariable;

    CodeCategory(boolean base, CodeCategory fallback) {
        this.base = base;
        this.fallback = fallback;
        String name = name().toLowerCase(Locale.ROOT);
        this.styleClass = "code-" + name;
        this.colorVariable = "-fx-code-" + name + "-color";
    }

    /**
     * Returns whether this is a base category, with a colour of its own.
     *
     * @return true for the nine base categories, false for the fine ones
     */
    public boolean isBase() {
        return base;
    }

    /**
     * Returns the category this one falls back to, whose style class its runs carry too.
     *
     * @return the category it falls back to; empty for a base category and for a fine one that falls back to the
     *         plain code ({@code -fx-code-block-text-color}): operator, punctuation and emphasis
     */
    public Optional<CodeCategory> fallback() {
        return Optional.ofNullable(fallback);
    }

    /**
     * Returns the style class of this category, carried by the text node of each of its pieces.
     *
     * @return the category's name in lower case with the prefix {@code code-}, such as {@code code-keyword}
     */
    public String styleClass() {
        return styleClass;
    }

    /**
     * Returns the theme's CSS variable that holds the colour of this category.
     *
     * @return the variable, such as {@code -fx-code-keyword-color}
     */
    public String colorVariable() {
        return colorVariable;
    }

    /**
     * The style classes a piece of this category carries: its own and those of every category its fallback chain
     * passes, the finest first.
     *
     * @return the style classes, the finest first
     */
    List<String> styleClasses() {
        List<String> classes = new ArrayList<>();
        CodeCategory category = this;
        while (category != null) {
            classes.add(category.styleClass);
            category = category.fallback;
        }
        return classes;
    }
}
