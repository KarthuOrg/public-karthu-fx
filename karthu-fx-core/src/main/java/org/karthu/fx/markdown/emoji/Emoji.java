package org.karthu.fx.markdown.emoji;

import java.util.List;

/**
 * An emoji of the set, one line of its list.
 *
 * @param file       the name of the SVG file with its drawing: the code points of the emoji in lower case hex, joined
 *                   by {@code -}, and {@code .svg}
 * @param names      the names it has between colons, at least one, the first the one a screen reader hears
 * @param typedForms the smileys typed in its place, possibly none
 */
public record Emoji(String file, List<String> names, List<String> typedForms) {

    static final String SUFFIX = ".svg";

    /**
     * Creates the emoji of a line.
     */
    public Emoji {
        names = List.copyOf(names);
        typedForms = List.copyOf(typedForms);
    }

    /**
     * The emoji as text, the code points its file is named after: what a name or a typed form of it counts as.
     *
     * @return the character, more than one {@code char} long
     */
    public String character() {
        StringBuilder character = new StringBuilder();
        for (String codePoint : file.substring(0, file.length() - SUFFIX.length()).split("-")) {
            character.appendCodePoint(Integer.parseInt(codePoint, 16));
        }
        return character.toString();
    }

    /**
     * What a screen reader hears: the first name, its underscores read as spaces.
     *
     * @return the text
     */
    public String accessibleText() {
        return names.getFirst().replace('_', ' ');
    }
}
