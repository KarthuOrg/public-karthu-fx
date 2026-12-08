package org.karthu.fx.chat;

import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How the chat writes what it shows: the texts of {@link ChatTexts} filled with their values, times, initials, the
 * colour of a person, whether a message holds a code block, and the sizes, speeds and durations of files and their
 * transfers. Every part of the chat that shows a size, a speed or a time formats it here.
 */
final class ChatFormat {

    /** The number of avatar colours of the theme, {@code -fx-chat-avatar-1-color} and onward. */
    static final int AVATAR_COLOURS = 8;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
    /** The opening line of a fenced code block: up to three spaces, then three backticks or tildes. */
    private static final Pattern FENCE = Pattern.compile("(?m)^ {0,3}(```|~~~)");
    /** The units of a size, each a thousand of the one before. */
    private static final String[] SIZE_UNITS = {"B", "KB", "MB", "GB", "TB", "PB"};
    /** Below this value of its unit a size shows one decimal. */
    private static final double ONE_DECIMAL_BELOW = 9.95;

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

    // --- Sizes, speeds and durations ---------------------------------------------------------------------------------

    /**
     * A size in bytes as a reader reads it, in steps of a thousand: <i>512 B</i>, <i>18 KB</i>, <i>4.8 MB</i>,
     * <i>50 GB</i>. Below 10 of its unit with one decimal, which a whole number leaves out (<i>1 MB</i>), from 10 on
     * whole; a size that would round to 1000 of its unit takes the next one. The decimal sign is the one of the
     * computer's format locale.
     */
    static String size(long bytes) {
        if (bytes < 1000) {
            return bytes + " " + SIZE_UNITS[0];
        }
        double value = bytes;
        int unit = 0;
        while (unit < SIZE_UNITS.length - 1 && rounded(value) >= 1000) {
            value /= 1000;
            unit++;
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.getDefault(Locale.Category.FORMAT));
        format.setGroupingUsed(false);
        format.setRoundingMode(RoundingMode.HALF_UP);
        format.setMaximumFractionDigits(value < ONE_DECIMAL_BELOW ? 1 : 0);
        return format.format(value) + " " + SIZE_UNITS[unit];
    }

    /** A value as {@link #size(long)} shows it, rounded to one decimal below 10, else whole. */
    private static double rounded(double value) {
        return value < ONE_DECIMAL_BELOW ? Math.round(value * 10) / 10.0 : Math.round(value);
    }

    /** A speed in bytes per second, as {@link #size(long)} shows a size, per second: <i>2.5 MB/s</i>. */
    static String speed(double bytesPerSecond) {
        return size(Math.round(bytesPerSecond)) + "/s";
    }

    /**
     * A duration as a reader reads it, in whole seconds rounded up: <i>6 s</i> below a minute, <i>2 min 5 s</i> below an
     * hour, else <i>1 h 4 min</i>; a part of none is left out, as in <i>2 min</i> and <i>1 h</i>. Nothing left or less
     * is <i>0 s</i>.
     */
    static String duration(Duration duration) {
        long millis = duration.isNegative() ? 0 : duration.toMillis();
        long seconds = (millis + 999) / 1000;
        if (seconds < 60) {
            return seconds + " s";
        }
        if (seconds < 3600) {
            long minutes = seconds / 60;
            long rest = seconds % 60;
            return minutes + " min" + (rest == 0 ? "" : " " + rest + " s");
        }
        long hours = seconds / 3600;
        long minutes = seconds % 3600 / 60;
        return hours + " h" + (minutes == 0 ? "" : " " + minutes + " min");
    }
}
