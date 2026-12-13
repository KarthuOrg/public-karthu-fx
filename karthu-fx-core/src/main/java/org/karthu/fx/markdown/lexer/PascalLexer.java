package org.karthu.fx.markdown.lexer;

import org.karthu.fx.markdown.CodeCategory;
import org.karthu.fx.markdown.CodeLexer;
import org.karthu.fx.markdown.CodePiece;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The lexer of Pascal code, as Free Pascal, Lazarus and Delphi write it: a scanner over the characters, without
 * parsing, so code that does not compile is coloured too. It marks what the editor of Lazarus marks:
 * <ul>
 *   <li>comments: {@code //} to the line's end, <code>&#123; &#125;</code> and {@code (* *)} (comment); a comment
 *       does not nest, and an unterminated one runs to the end of the code;</li>
 *   <li>compiler directives, a brace or bracket comment whose first character is {@code $}, such as
 *       <code>&#123;$mode objfpc&#125;</code> (annotation);</li>
 *   <li>strings in single quotes, a doubled quote inside them, and the character codes {@code #13} and
 *       {@code #$0D} (string); a string ends at its line's end, as Pascal ends it;</li>
 *   <li>numbers as whole words: decimal with a fraction and an exponent, hex after {@code $}, octal after
 *       {@code &} and binary after {@code %}, with underscores;</li>
 *   <li>reserved words and the modifiers Lazarus colours as such ({@code override}, {@code private}), in any case
 *       (keyword); {@code &} before a reserved word makes it a name, which stays plain;</li>
 *   <li>symbols: operators, brackets, {@code ;}, {@code :}, {@code ,}, {@code .}, {@code @} and {@code ^}
 *       (operator and punctuation).</li>
 * </ul>
 * Adjacent pieces of one category are one piece. Everything else, names and white space, is plain, as in Lazarus.
 */
final class PascalLexer implements CodeLexer {

    /**
     * The reserved words of Free Pascal's modes and Delphi's, and the modifiers of methods, members and calls that
     * Lazarus colours as reserved words. Words that name ordinary routines too ({@code read}, {@code write},
     * {@code index}, {@code name}, {@code message}, {@code default}) are left out.
     */
    private static final Set<String> KEYWORDS = Set.of("absolute", "abstract", "and", "array", "as", "asm",
            "assembler", "begin", "case", "cdecl", "class", "const", "constructor", "deprecated", "destructor",
            "dispinterface", "div", "do", "downto", "else", "end", "except", "exports", "external", "file",
            "finalization", "finally", "for", "forward", "function", "generic", "goto", "if", "implementation", "in",
            "inherited", "initialization", "inline", "interface", "is", "label", "library", "mod", "nil", "not",
            "object", "of", "on", "operator", "or", "out", "overload", "override", "packed", "private", "procedure",
            "program", "property", "protected", "public", "published", "raise", "record", "reintroduce", "repeat",
            "resourcestring", "safecall", "sealed", "self", "set", "shl", "shr", "specialize", "stdcall", "strict",
            "string", "then", "threadvar", "to", "try", "type", "unit", "until", "uses", "var", "virtual", "while",
            "with", "xor");

    private static final String OPERATORS = "+-*/=<>:@^";
    private static final String PUNCTUATION = "()[];,.";

    @Override
    public List<CodePiece> lex(String code) {
        Pieces pieces = new Pieces();
        int length = code.length();
        int position = 0;
        while (position < length) {
            char character = code.charAt(position);
            if (code.startsWith("//", position)) {
                int end = Scanning.lineEnd(code, position);
                pieces.add(position, end, CodeCategory.COMMENT);
                position = end;
            } else if (character == '{') {
                position = comment(code, position, "{", "}", pieces);
            } else if (code.startsWith("(*", position)) {
                position = comment(code, position, "(*", "*)", pieces);
            } else if (character == '\'') {
                position = string(code, position, pieces);
            } else if (character == '#') {
                position = characterCode(code, position, pieces);
            } else if (character == '&' && position + 1 < length && isNameStart(code.charAt(position + 1))) {
                // An escaped name such as &begin: a name, whatever word it is.
                position = nameEnd(code, position + 1);
            } else if (isNameStart(character)) {
                position = name(code, position, pieces);
            } else if (Scanning.isDigit(character)) {
                position = number(code, position, position, Scanning::isDigit, pieces);
            } else if (character == '$' && position + 1 < length && isHexDigit(code.charAt(position + 1))) {
                position = number(code, position, position + 1, PascalLexer::isHexDigit, pieces);
            } else if (character == '&' && position + 1 < length && isOctalDigit(code.charAt(position + 1))) {
                position = number(code, position, position + 1, PascalLexer::isOctalDigit, pieces);
            } else if (character == '%' && position + 1 < length && isBinaryDigit(code.charAt(position + 1))) {
                position = number(code, position, position + 1, PascalLexer::isBinaryDigit, pieces);
            } else if (OPERATORS.indexOf(character) >= 0) {
                pieces.add(position, position + 1, CodeCategory.OPERATOR);
                position++;
            } else if (PUNCTUATION.indexOf(character) >= 0) {
                pieces.add(position, position + 1, CodeCategory.PUNCTUATION);
                position++;
            } else {
                position++;
            }
        }
        return pieces.toList();
    }

    /**
     * A comment from its opening to its closing delimiter, a compiler directive if {@code $} follows the opening one;
     * unterminated, it runs to the end of the code.
     *
     * @return the position after the comment
     */
    private static int comment(String code, int start, String open, String close, Pieces pieces) {
        int closing = code.indexOf(close, start + open.length());
        int end = closing < 0 ? code.length() : closing + close.length();
        boolean directive = code.startsWith("$", start + open.length());
        pieces.add(start, end, directive ? CodeCategory.ANNOTATION : CodeCategory.COMMENT);
        return end;
    }

    /**
     * A string in single quotes, a doubled quote staying inside it; it ends at its closing quote or, unterminated, at
     * its line's end.
     *
     * @return the position after the string
     */
    private static int string(String code, int start, Pieces pieces) {
        int lineEnd = Scanning.lineEnd(code, start);
        int position = start + 1;
        while (position < lineEnd) {
            if (code.charAt(position) == '\'') {
                if (position + 1 < lineEnd && code.charAt(position + 1) == '\'') {
                    position += 2;
                    continue;
                }
                position++;
                pieces.add(start, position, CodeCategory.STRING);
                return position;
            }
            position++;
        }
        pieces.add(start, lineEnd, CodeCategory.STRING);
        return lineEnd;
    }

    /**
     * A character code: {@code #} and a decimal number ({@code #13}) or {@code $} and a hex one ({@code #$0D}), a
     * string; a lone {@code #} is plain.
     *
     * @return the position after it
     */
    private static int characterCode(String code, int hash, Pieces pieces) {
        int position = hash + 1;
        if (position < code.length() && code.charAt(position) == '$') {
            int end = digitsEnd(code, position + 1, PascalLexer::isHexDigit);
            if (end > position + 1) {
                pieces.add(hash, end, CodeCategory.STRING);
                return end;
            }
            return position;
        }
        int end = digitsEnd(code, position, Scanning::isDigit);
        if (end > position) {
            pieces.add(hash, end, CodeCategory.STRING);
        }
        return Math.max(end, position);
    }

    /**
     * A name: a reserved word in any case, else plain.
     *
     * @return the position after the name
     */
    private static int name(String code, int start, Pieces pieces) {
        int end = nameEnd(code, start);
        if (KEYWORDS.contains(code.substring(start, end).toLowerCase(Locale.ROOT))) {
            pieces.add(start, end, CodeCategory.KEYWORD);
        }
        return end;
    }

    /**
     * A number, if it is a whole word: its prefix ({@code $}, {@code &}, {@code %} or none), its digits with
     * underscores, and for a decimal one a fraction and an exponent. A number that runs into letters or digits
     * ({@code 12ab}) is no number: the whole word stays plain.
     *
     * @param start  the number's first character, its prefix if it has one
     * @param digits the first digit
     * @param digit  which characters are its digits
     * @return the position after the number or the word
     */
    private static int number(String code, int start, int digits, DigitTest digit, Pieces pieces) {
        int length = code.length();
        int end = digitsEnd(code, digits, digit);
        if (start == digits) {
            // A fraction needs a digit after the dot: 1..9 is a range, 1.Foo a qualified name.
            if (end + 1 < length && code.charAt(end) == '.' && Scanning.isDigit(code.charAt(end + 1))) {
                end = digitsEnd(code, end + 1, Scanning::isDigit);
            }
            if (end < length && (code.charAt(end) == 'e' || code.charAt(end) == 'E')) {
                int exponent = end + 1;
                if (exponent < length && (code.charAt(exponent) == '+' || code.charAt(exponent) == '-')) {
                    exponent++;
                }
                if (exponent < length && Scanning.isDigit(code.charAt(exponent))) {
                    end = digitsEnd(code, exponent, Scanning::isDigit);
                }
            }
        }
        if (end < length && isNamePart(code.charAt(end))) {
            return nameEnd(code, end);
        }
        pieces.add(start, end, CodeCategory.NUMBER);
        return end;
    }

    /**
     * The end of a run of digits and underscores from a position on.
     */
    private static int digitsEnd(String code, int start, DigitTest digit) {
        int position = start;
        while (position < code.length() && (digit.test(code.charAt(position)) || code.charAt(position) == '_')) {
            position++;
        }
        return position;
    }

    /**
     * The end of the name characters from a position on.
     */
    private static int nameEnd(String code, int start) {
        int position = start;
        while (position < code.length() && isNamePart(code.charAt(position))) {
            position++;
        }
        return position;
    }

    private static boolean isNameStart(char character) {
        return character == '_' || Character.isLetter(character);
    }

    private static boolean isNamePart(char character) {
        return character == '_' || Character.isLetterOrDigit(character);
    }

    private static boolean isHexDigit(char character) {
        return Character.digit(character, 16) >= 0 && character < 128;
    }

    private static boolean isOctalDigit(char character) {
        return character >= '0' && character <= '7';
    }

    private static boolean isBinaryDigit(char character) {
        return character == '0' || character == '1';
    }

    /**
     * Which characters are a number's digits.
     */
    @FunctionalInterface
    private interface DigitTest {

        /**
         * Whether a character is a digit.
         *
         * @param character the character
         * @return whether it is one
         */
        boolean test(char character);
    }
}
