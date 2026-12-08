package org.karthu.fx.chat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How the chat writes what it shows: the texts of {@link ChatTexts} filled with their values, times, initials, the
 * colour of a person, and whether a message holds a code block.
 */
final class ChatFormat {

    /** The number of avatar colours of the theme, {@code -fx-chat-avatar-1-color} and onward. */
    static final int AVATAR_COLOURS = 8;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
    /** The opening line of a fenced code block: up to three spaces, then three backticks or tildes. */
    private static final Pattern FENCE = Pattern.compile("(?m)^ {0,3}(```|~~~)");

    private ChatFormat() {
    }

    /**
     * Fills a text of {@link ChatTexts}: {@code {0}} with the first value, {@code {1}} with the second. Null fills in
     * as nothing, and a null text gives an empty one.
     */
    static String fill(String text, Object... values) {
        if (text == null) {
            return "";
        }
        String filled = text;
        for (int i = 0; i < values.length; i++) {
            filled = filled.replace("{" + i + "}", values[i] == null ? "" : values[i].toString());
        }
        return filled;
    }

    /**
     * A time in the computer's time zone: the hour and minute for one of today, such as <i>14:32</i>, otherwise with
     * its date, such as <i>4 Mar 2025, 18:30</i>.
     */
    static String time(Instant instant) {
        ZonedDateTime time = instant.atZone(ZoneId.systemDefault());
        return time.toLocalDate().equals(LocalDate.now()) ? TIME.format(time) : DATE_TIME.format(time);
    }

    /**
     * The initials of a name: the first letter of its first word and of its last, in capitals; one letter for a name of
     * one word, none for none.
     */
    static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        String[] words = name.strip().split("\\s+");
        String initials = firstLetter(words[0]);
        if (words.length > 1) {
            initials += firstLetter(words[words.length - 1]);
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    private static String firstLetter(String word) {
        return word.substring(0, Character.charCount(word.codePointAt(0)));
    }

    /**
     * The avatar colour of a person, 1 to {@link #AVATAR_COLOURS}, from the id alone: the same in every place, on
     * every computer and in every session, since a string's hash code is fixed by the Java language.
     */
    static int avatarColour(String id) {
        return Math.floorMod(id.hashCode(), AVATAR_COLOURS) + 1;
    }

    /** Whether a Markdown text holds a fenced code block. */
    static boolean holdsCodeBlock(String markdown) {
        return markdown != null && FENCE.matcher(markdown).find();
    }
}
