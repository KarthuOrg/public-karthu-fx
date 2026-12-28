package org.karthu.fx.markdown.emoji;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The grammar of an SVG path's data, checked before JavaFX gets it: JavaFX draws the part of a broken path it
 * understands, or nothing, without a word.
 */
final class SvgPathData {

    private static final Pattern BETWEEN = Pattern.compile("\\s*,?\\s*");
    private static final Pattern BLANK = Pattern.compile("\\s*");

    /** An arc's flag, one digit, which the next number may follow at once. */
    private static final Pattern FLAG = Pattern.compile("[01]");

    /** The commands and, in the same order, how many numbers each takes; a close takes none. */
    private static final String COMMANDS = "MLHVCSQTAZ";
    private static final int[] ARGUMENTS = {2, 2, 1, 1, 6, 4, 4, 2, 7, 0};

    private final String data;
    private final Matcher matcher;
    private int position;

    private SvgPathData(String data) {
        this.data = data;
        this.matcher = SvgReader.NUMBER.matcher(data);
    }

    /**
     * Whether a path's data is well formed: it starts with a move, and every command has its numbers.
     *
     * @param data the value of the attribute {@code d}
     * @return {@code true} if it is
     */
    static boolean isValid(String data) {
        return new SvgPathData(data).check();
    }

    private boolean check() {
        skip(BLANK);
        if (position == data.length() || Character.toUpperCase(data.charAt(position)) != 'M') {
            return false;
        }
        while (position < data.length()) {
            int command = COMMANDS.indexOf(Character.toUpperCase(data.charAt(position)));
            if (command < 0) {
                return false;
            }
            position++;
            skip(BLANK);
            int arguments = ARGUMENTS[command];
            boolean arc = COMMANDS.charAt(command) == 'A';
            // The first set of numbers is the command's; more of them repeat it.
            boolean more = arguments > 0;
            while (more) {
                for (int i = 0; i < arguments; i++) {
                    if (!skip(arc && (i == 3 || i == 4) ? FLAG : SvgReader.NUMBER)) {
                        return false;
                    }
                    skip(i < arguments - 1 ? BETWEEN : BLANK);
                }
                int end = position;
                skip(BETWEEN);
                more = matcher.usePattern(SvgReader.NUMBER).region(position, data.length()).lookingAt();
                if (!more) {
                    position = end;
                }
            }
        }
        return true;
    }

    private boolean skip(Pattern pattern) {
        if (!matcher.usePattern(pattern).region(position, data.length()).lookingAt()) {
            return false;
        }
        position = matcher.end();
        return true;
    }
}
