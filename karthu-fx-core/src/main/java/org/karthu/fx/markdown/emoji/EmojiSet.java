package org.karthu.fx.markdown.emoji;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The set of emojis the Markdown view shows as drawings, read from its list, a text resource with a line per emoji: the
 * only place that says which emojis there are, how they are named and how they are typed.
 */
public final class EmojiSet {

    /**
     * The list, beside the drawings.
     */
    static final String LIST = "emojis.txt";

    /** The variation selector after a character that asks for its form as text. */
    private static final char TEXT_SELECTOR = '\uFE0E';

    /** The variation selector after a character that asks for its coloured form. */
    private static final char EMOJI_SELECTOR = '\uFE0F';

    /** The zero width joiner, which makes one emoji of those around it. */
    private static final char JOINER = '\u200D';

    private static final Pattern COLUMN_GAP = Pattern.compile(" {2,}");
    private static final Pattern FILE = Pattern.compile("[0-9a-f]{2,6}(?:-[0-9a-f]{2,6})*\\.svg");

    /** The form of a name. No underscore at its ends, where the text may mean emphasis: {@code :_so_:}. */
    private static final String NAME_FORM = "[a-z0-9+-](?:[a-z0-9_+-]*[a-z0-9+-])?";
    private static final Pattern NAME = Pattern.compile(NAME_FORM);
    private static final Pattern NAME_IN_COLONS = Pattern.compile(":(?:" + NAME_FORM + "):");

    private static final Logger LOG = LoggerFactory.getLogger(EmojiSet.class);

    private final List<Emoji> emojis;

    /**
     * The first {@code char} of every emoji, so that a text's other characters cost one look each.
     */
    private final BitSet firstChars = new BitSet();

    /**
     * The emojis by their first code point, those of more code points first.
     */
    private final Map<Integer, List<Emoji>> byFirstCodePoint = new HashMap<>();

    private final Map<String, Emoji> byName = new HashMap<>();

    /**
     * The first {@code char} of every typed form.
     */
    private final BitSet firstTypedChars = new BitSet();

    /**
     * The typed forms with their emojis, the longer ones first.
     */
    private final List<TypedForm> typedForms = new ArrayList<>();

    private EmojiSet(List<Emoji> emojis) {
        this.emojis = List.copyOf(emojis);
        for (Emoji emoji : emojis) {
            firstChars.set(emoji.character().charAt(0));
            byFirstCodePoint.computeIfAbsent(emoji.character().codePointAt(0), first -> new ArrayList<>()).add(emoji);
            for (String name : emoji.names()) {
                byName.put(name, emoji);
            }
            for (String form : emoji.typedForms()) {
                firstTypedChars.set(form.charAt(0));
                typedForms.add(new TypedForm(form, emoji));
            }
        }
        typedForms.sort(Comparator.comparingInt((TypedForm typed) -> typed.form().length()).reversed());
        for (List<Emoji> sameStart : byFirstCodePoint.values()) {
            sameStart.sort(Comparator.comparingInt((Emoji emoji) -> emoji.character().length()).reversed());
        }
    }

    /**
     * The set that ships with the module, read once. If its list cannot be read, a warning is logged and the set is
     * empty: every emoji then shows as one outside the set does.
     *
     * @return the set
     */
    public static EmojiSet standard() {
        return Standard.SET;
    }

    /**
     * Reads the list that ships with the module.
     *
     * @return the set
     * @throws IOException if the list is missing or holds a mistake, which the message names with its line
     */
    static EmojiSet readList() throws IOException {
        try (InputStream list = EmojiSet.class.getResourceAsStream(LIST)) {
            if (list == null) {
                throw new FileNotFoundException(LIST + " is missing");
            }
            return read(list);
        }
    }

    /**
     * Reads a list: a line per emoji with the columns file, names and typed forms, separated by two or more spaces, the
     * names and the typed forms among themselves by one. Blank lines and lines that start with {@code #} say nothing.
     *
     * @param list the list in UTF-8
     * @return the set, in the order of the list
     * @throws IOException if the list cannot be read or holds a mistake, which the message names with its line: a file
     *                     name that is not made of code points, an emoji without a name, a name that is none, a file, a
     *                     name or a typed form that stands there twice
     */
    static EmojiSet read(InputStream list) throws IOException {
        List<Emoji> emojis = new ArrayList<>();
        Map<String, Integer> known = new HashMap<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(list, StandardCharsets.UTF_8));
        int number = 0;
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            number++;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] columns = COLUMN_GAP.split(line.strip());
            String mistake = mistake(columns, number, known);
            if (mistake != null) {
                throw new IOException(LIST + ", line " + number + ": " + mistake);
            }
            emojis.add(new Emoji(columns[0], List.of(columns[1].split(" ")), typedForms(columns)));
        }
        return new EmojiSet(emojis);
    }

    /**
     * What is wrong with a line, {@code null} if nothing is.
     *
     * @param columns the line's columns
     * @param number  the line's number
     * @param known   the files, names and typed forms of the lines before with their lines, to which the line's are
     *                added
     */
    private static String mistake(String[] columns, int number, Map<String, Integer> known) {
        String file = columns[0];
        if (!isFileName(file)) {
            return file + " is no file name made of code points in small letters, such as 1f680.svg, with two or more"
                    + " spaces after it";
        }
        if (columns.length < 2) {
            return file + " has no name";
        }
        if (columns.length > 3) {
            return "more than the three columns file, names and typed forms: only one space stands between two names"
                    + " or two typed forms";
        }
        // The same emoji with and without the variation selector is one emoji.
        Integer before = known.putIfAbsent(file.replace("-fe0f", ""), number);
        if (before != null) {
            return file + " stands in line " + before + " already";
        }
        for (String name : columns[1].split(" ")) {
            if (!NAME.matcher(name).matches()) {
                return name + " is no name: a name has small letters, digits, _, + and - only, and no _ at its ends;"
                        + " typed forms follow after two or more spaces";
            }
            before = known.putIfAbsent(":" + name + ":", number);
            if (before != null) {
                return "the name " + name + " stands in line " + before + " already, and a name belongs to one emoji";
            }
        }
        for (String typedForm : typedForms(columns)) {
            before = known.putIfAbsent(typedForm, number);
            if (before != null) {
                return "the typed form " + typedForm + " stands in line " + before
                        + " already, and a typed form belongs to one emoji";
            }
        }
        return null;
    }

    private static List<String> typedForms(String[] columns) {
        return columns.length > 2 ? List.of(columns[2].split(" ")) : List.of();
    }

    private static boolean isFileName(String file) {
        if (!FILE.matcher(file).matches()) {
            return false;
        }
        for (String codePoint : file.substring(0, file.length() - Emoji.SUFFIX.length()).split("-")) {
            if (!Character.isValidCodePoint(Integer.parseInt(codePoint, 16))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The emojis of the set.
     *
     * @return the emojis, in the order of the list
     */
    public List<Emoji> emojis() {
        return emojis;
    }

    /**
     * The emoji of the set whose character starts at a place of a text, with or without the variation selector that asks
     * for the coloured form, and with the skin tone after it. None if the text asks for its form as text, or if a joiner
     * stands before or after it, which makes it a part of another emoji: no sequence ever shows in halves.
     *
     * @param text  the text
     * @param start the place, a position in the text
     * @return the emoji, which counts as what stands in the text; {@code null} if none of the set starts there
     */
    public Found at(String text, int start) {
        if (!firstChars.get(text.charAt(start)) || start > 0 && text.charAt(start - 1) == JOINER) {
            return null;
        }
        for (Emoji emoji : byFirstCodePoint.getOrDefault(text.codePointAt(start), List.of())) {
            int end = end(emoji.character(), text, start);
            if (end < 0) {
                continue;
            }
            if (end < text.length() && Character.isEmojiModifier(text.codePointAt(end))) {
                end += Character.charCount(text.codePointAt(end));
            }
            if (end == text.length() || text.charAt(end) != JOINER && text.charAt(end) != TEXT_SELECTOR) {
                return new Found(emoji, text.substring(start, end), end);
            }
        }
        return null;
    }

    /**
     * Where a character ends that starts at a place of a text, the variation selector for the coloured form optional
     * after each of its code points.
     *
     * @return the position after it, -1 if it does not start there
     */
    private static int end(String character, String text, int start) {
        int end = start;
        for (int i = 0; i < character.length(); i++) {
            char c = character.charAt(i);
            if (c == EMOJI_SELECTOR) {
                continue;
            }
            if (end == text.length() || text.charAt(end) != c) {
                return -1;
            }
            end++;
            if (end < text.length() && text.charAt(end) == EMOJI_SELECTOR) {
                end++;
            }
        }
        return end;
    }

    /**
     * Whether a character is a variation selector, which chooses the form of the character before it, as text or in
     * colour, and never shows by itself.
     */
    static boolean isVariationSelector(char character) {
        return character == TEXT_SELECTOR || character == EMOJI_SELECTOR;
    }

    /**
     * Where a text of the form of a name in colons ends that starts at a place of a text, whether or not an emoji of the
     * set has the name.
     *
     * @param text  the text
     * @param start the place, a position in the text
     * @return the position after the second colon, -1 if no such text starts there
     */
    public static int nameEnd(String text, int start) {
        if (text.charAt(start) != ':') {
            return -1;
        }
        Matcher name = NAME_IN_COLONS.matcher(text).region(start, text.length());
        return name.lookingAt() ? name.end() : -1;
    }

    /**
     * The emoji of a name.
     *
     * @param name the name, without the colons around it
     * @return the emoji, {@code null} if none of the set has the name
     */
    public Emoji named(String name) {
        return byName.get(name);
    }

    /**
     * The longest typed form of the set at a place of a text, whatever stands around it.
     *
     * @param text  the text
     * @param start the place, a position in the text
     * @return the emoji, which counts as its character; {@code null} if no typed form starts there
     */
    public Found typedAt(String text, int start) {
        if (!firstTypedChars.get(text.charAt(start))) {
            return null;
        }
        for (TypedForm typed : typedForms) {
            if (text.startsWith(typed.form(), start)) {
                return new Found(typed.emoji(), typed.emoji().character(), start + typed.form().length());
            }
        }
        return null;
    }

    /**
     * A smiley typed in place of an emoji.
     */
    private record TypedForm(String form, Emoji emoji) {
    }

    /**
     * An emoji found in a text.
     *
     * @param emoji the emoji
     * @param text  the text it counts as
     * @param end   the position after it in the text it was found in
     */
    public record Found(Emoji emoji, String text, int end) {
    }

    /**
     * Holds the module's set, read when it is first asked for.
     */
    private static final class Standard {

        private static final EmojiSet SET = readOrEmpty();

        private static EmojiSet readOrEmpty() {
            try {
                return readList();
            } catch (IOException failure) {
                LOG.warn("The list of emojis cannot be read, so the Markdown view draws none", failure);
                return new EmojiSet(List.of());
            }
        }
    }
}
