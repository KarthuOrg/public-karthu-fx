package org.karthu.fx.chat;

import javafx.beans.Observable;
import javafx.beans.value.ObservableValue;
import javafx.scene.paint.Color;

import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How the chat writes what it shows: the texts of {@link ChatTexts} filled with their values, times, initials, the
 * colour of a person, whether a message holds a code block, and the sizes, speeds and durations of files and their
 * transfers. Every part of the chat that shows a size, a speed or a time formats it here, in the units and the patterns
 * of the model's {@link ChatTexts}, and follows the {@linkplain #formatTexts(ChatTexts) texts} it reads.
 */
final class ChatFormat {

    /** The number of avatar colours of the theme, {@code -fx-chat-avatar-1-color} and onward. */
    static final int AVATAR_COLOURS = 8;

    /** The pattern of a time of today when the host's is none the formatter takes. */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    /** The pattern of a time of another day when the host's is none the formatter takes. */
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
    /** The opening line of a fenced code block: up to three spaces, then three backticks or tildes. */
    private static final Pattern FENCE = Pattern.compile("(?m)^ {0,3}(```|~~~)");
    /** A line break of any kind, as Unicode counts them: CR LF, LF, CR, VT, FF, NEL, U+2028 and U+2029. */
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");
    /** The ASCII punctuation marks, each of which Markdown takes literally after a backslash. */
    private static final String PUNCTUATION = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";
    /** The number of units of a size, bytes to petabytes, each a thousand of the one before. */
    private static final int SIZE_UNITS = 6;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 3600;
    /** Below this value of its unit a size shows one decimal. */
    private static final double ONE_DECIMAL_BELOW = 9.95;
    /**
     * The relative luminance of the initials' near-black on a light colour, {@code #050309}, the value of the theme's
     * {@code -fx-chat-avatar-on-light-text-color} in both schemes.
     */
    private static final double INITIALS_ON_LIGHT_LUMINANCE = luminance(Color.web("#050309"));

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
     * The names of people where a text lists them: the reader first, by the texts' word for the reader, then the others
     * by their display names in the order given.
     *
     * @param model  the model, which knows the reader
     * @param reader what the text calls the reader, such as <i>You</i>
     */
    static List<String> names(ChatModel model, List<ChatPerson> people, String reader) {
        List<String> names = new ArrayList<>();
        for (ChatPerson person : people) {
            if (model.isReader(person)) {
                names.addFirst(reader);
            } else {
                names.add(person.getDisplayName());
            }
        }
        return names;
    }

    /** Names in one text, joined by commas. */
    static String joined(List<String> names) {
        return String.join(", ", names);
    }

    /**
     * The tooltip of a person's display name: the texts' {@linkplain ChatTexts#personTooltipTextProperty() person
     * tooltip} filled with the person's display name and id. While the person has no display name, or a blank one, a
     * line of the text that the display name alone would fill is left out, so the tooltip never starts with an empty
     * line.
     */
    static String personTooltip(ChatTexts texts, ChatPerson person) {
        String text = texts.getPersonTooltipText();
        String displayName = person.getDisplayName();
        if (text == null || displayName != null && !displayName.isBlank()) {
            return fill(text, displayName, person.getId());
        }
        StringJoiner lines = new StringJoiner("\n");
        for (String line : text.split("\n", -1)) {
            String filled = fill(line, null, person.getId());
            if (!line.contains("{0}") || !filled.isBlank()) {
                lines.add(filled);
            }
        }
        return lines.toString();
    }

    /**
     * The texts of {@link ChatTexts} that the sizes, speeds, durations and times below are written in: the units and
     * the patterns, for a binding or a watch that follows them.
     */
    static ObservableValue<?>[] formatTexts(ChatTexts texts) {
        return new ObservableValue<?>[] {texts.bytesTextProperty(), texts.kilobytesTextProperty(),
                texts.megabytesTextProperty(), texts.gigabytesTextProperty(), texts.terabytesTextProperty(),
                texts.petabytesTextProperty(), texts.speedTextProperty(), texts.secondsTextProperty(),
                texts.minutesTextProperty(), texts.minutesSecondsTextProperty(), texts.hoursTextProperty(),
                texts.hoursMinutesTextProperty(), texts.timeFormatTextProperty(), texts.dateTimeFormatTextProperty()};
    }

    /** The {@linkplain #formatTexts(ChatTexts) format texts} and the other values a binding follows. */
    static Observable[] formatTextsAnd(ChatTexts texts, Observable... more) {
        ObservableValue<?>[] formats = formatTexts(texts);
        Observable[] all = Arrays.copyOf(formats, formats.length + more.length, Observable[].class);
        System.arraycopy(more, 0, all, formats.length, more.length);
        return all;
    }

    /**
     * A time in the computer's time zone, in the patterns of the texts: the hour and minute for one of today, such as
     * <i>14:32</i>, otherwise with its date, such as <i>4 Mar 2025, 18:30</i>. A pattern the formatter does not take
     * writes the time in the default one.
     */
    static String time(ChatTexts texts, Instant instant) {
        ZonedDateTime time = instant.atZone(ZoneId.systemDefault());
        return time.toLocalDate().equals(LocalDate.now())
                ? format(time, texts.getTimeFormatText(), TIME)
                : format(time, texts.getDateTimeFormatText(), DATE_TIME);
    }

    /** A time in the pattern, or in the default one when the formatter does not take the pattern or the time. */
    private static String format(ZonedDateTime time, String pattern, DateTimeFormatter fallback) {
        if (pattern != null) {
            try {
                return DateTimeFormatter.ofPattern(pattern).format(time);
            } catch (IllegalArgumentException | DateTimeException refused) {
                // The host's pattern is none the formatter takes: the default stands in.
            }
        }
        return fallback.format(time);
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

    /** A colour as the web writes it, {@code #RRGGBB}, without its opacity. */
    static String webColour(Color colour) {
        return String.format("#%02X%02X%02X", channel(colour.getRed()), channel(colour.getGreen()),
                channel(colour.getBlue()));
    }

    private static int channel(double value) {
        return (int) Math.round(value * 255);
    }

    /**
     * Whether a colour is light: the initials' near-black, the theme's {@code -fx-chat-avatar-on-light-text-color},
     * has a higher contrast on it than white, by its relative luminance as the WCAG define it, which is the case above
     * a luminance of about 0.18. Where the two turn, both have about 4.53:1: the theme uses no pure black, which would
     * keep 4.58:1, and a near-black much lighter would leave colours near the turn below 4.5:1.
     */
    static boolean isLight(Color colour) {
        double luminance = luminance(colour);
        // The contrast with the near-black, (L + 0.05) / (Ln + 0.05), against white's, 1.05 / (L + 0.05).
        return (luminance + 0.05) * (luminance + 0.05) > 1.05 * (INITIALS_ON_LIGHT_LUMINANCE + 0.05);
    }

    /** A colour's relative luminance as the WCAG define it, from 0 for black to 1 for white. */
    private static double luminance(Color colour) {
        return 0.2126 * linear(colour.getRed()) + 0.7152 * linear(colour.getGreen())
                + 0.0722 * linear(colour.getBlue());
    }

    /** An sRGB channel's share of the light, as the relative luminance counts it. */
    private static double linear(double channel) {
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    /** Whether a Markdown text holds a fenced code block. */
    static boolean holdsCodeBlock(String markdown) {
        return markdown != null && FENCE.matcher(markdown).find();
    }

    /**
     * The Markdown a message's card renders and its search reads for a content: a text's own, a secret's label as
     * plain text, never its value; null for a secret without a label, for a ring, which the search passes over, and
     * for no content.
     */
    static String shownMarkdown(ChatContent content) {
        return switch (content) {
            case ChatContent.Text text -> text.markdown();
            case ChatContent.Secret secret -> secret.label().isBlank() ? null : plainMarkdown(secret.label());
            case ChatContent.Ring ring -> null;
            case null -> null;
        };
    }

    /**
     * A plain text as Markdown that shows it as it is, on one line: every line break, of any kind, a space, the spaces
     * at its ends gone, which would make an indented line code, and every ASCII punctuation mark escaped, so that none
     * starts a heading, a list, a quote or a code span, nor marks emphasis or a link.
     */
    static String plainMarkdown(String text) {
        String line = replaceLineBreaks(text, " ").strip();
        StringBuilder markdown = new StringBuilder(line.length() + 8);
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c < 128 && PUNCTUATION.indexOf(c) >= 0) {
                markdown.append('\\');
            }
            markdown.append(c);
        }
        return markdown.toString();
    }

    /**
     * A text with each of its line breaks replaced, such as by a space or by {@code \n}: a line break of any kind, as
     * Unicode counts them (CR LF, LF, CR, VT, FF, NEL, U+2028 and U+2029), CR LF as one.
     */
    static String replaceLineBreaks(String text, String replacement) {
        return LINE_BREAK.matcher(text).replaceAll(Matcher.quoteReplacement(replacement));
    }

    // --- Sizes, speeds and durations ---------------------------------------------------------------------------------

    /**
     * A size in bytes as a reader reads it, in steps of a thousand, in the units of the texts: <i>512 B</i>,
     * <i>18 KB</i>, <i>4.8 MB</i>, <i>50 GB</i>. Below 10 of its unit with one decimal, which a whole number leaves out
     * (<i>1 MB</i>), from 10 on whole; a size that would round to 1000 of its unit takes the next one. The decimal sign
     * is the one of the computer's format locale.
     */
    static String size(ChatTexts texts, long bytes) {
        if (bytes < 1000) {
            return fill(texts.getBytesText(), bytes);
        }
        double value = bytes;
        int unit = 0;
        while (unit < SIZE_UNITS - 1 && rounded(value) >= 1000) {
            value /= 1000;
            unit++;
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.getDefault(Locale.Category.FORMAT));
        format.setGroupingUsed(false);
        format.setRoundingMode(RoundingMode.HALF_UP);
        format.setMaximumFractionDigits(value < ONE_DECIMAL_BELOW ? 1 : 0);
        return fill(unit(texts, unit), format.format(value));
    }

    /** The text of a size's unit, 0 bytes to 5 petabytes. */
    private static String unit(ChatTexts texts, int unit) {
        return switch (unit) {
            case 0 -> texts.getBytesText();
            case 1 -> texts.getKilobytesText();
            case 2 -> texts.getMegabytesText();
            case 3 -> texts.getGigabytesText();
            case 4 -> texts.getTerabytesText();
            default -> texts.getPetabytesText();
        };
    }

    /** A value as {@link #size(long)} shows it, rounded to one decimal below 10, else whole. */
    private static double rounded(double value) {
        return value < ONE_DECIMAL_BELOW ? Math.round(value * 10) / 10.0 : Math.round(value);
    }

    /**
     * A speed in bytes per second, as {@link #size(ChatTexts, long)} shows a size, per second in the text of a speed:
     * <i>2.5 MB/s</i>.
     */
    static String speed(ChatTexts texts, double bytesPerSecond) {
        return fill(texts.getSpeedText(), size(texts, Math.round(bytesPerSecond)));
    }

    /**
     * A duration as a reader reads it, in whole seconds rounded up, in the texts of a duration: <i>6 s</i> below a
     * minute, <i>2 min 5 s</i> below an hour, else <i>1 h 4 min</i>; a part of none is left out, as in <i>2 min</i>
     * and <i>1 h</i>. Nothing left or less is <i>0 s</i>.
     */
    static String duration(ChatTexts texts, Duration duration) {
        long millis = duration.isNegative() ? 0 : duration.toMillis();
        long seconds = (millis + 999) / 1000;
        if (seconds < SECONDS_PER_MINUTE) {
            return fill(texts.getSecondsText(), seconds);
        }
        if (seconds < SECONDS_PER_HOUR) {
            long minutes = seconds / SECONDS_PER_MINUTE;
            long rest = seconds % SECONDS_PER_MINUTE;
            return rest == 0 ? fill(texts.getMinutesText(), minutes)
                    : fill(texts.getMinutesSecondsText(), minutes, rest);
        }
        long hours = seconds / SECONDS_PER_HOUR;
        long minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE;
        return minutes == 0 ? fill(texts.getHoursText(), hours) : fill(texts.getHoursMinutesText(), hours, minutes);
    }
}
