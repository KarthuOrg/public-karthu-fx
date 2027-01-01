package org.karthu.fx.form.date;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.time.format.ResolverStyle;
import java.time.format.SignStyle;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * One way to write a date, and the rules of which text is a date in it, independent of JavaFX and of the machine: a
 * format knows its locale and always counts in the ISO calendar.
 *
 * <p><b>Writing.</b> {@link #ofLocale(Locale)} takes the order, the separators and the zeros of the locale's short
 * form from the JDK's locale data, but the year always in four digits: many locales write two there, which leave the
 * century open. {@link #ofPattern(String, Locale)} takes them from a pattern.
 *
 * <p><b>Reading.</b> A text is a date when it is written in the format or in the ISO form ({@code 2026-01-03}). What
 * a person leaves out or cannot type makes no difference, as long as nothing has to be guessed:
 * <ul>
 *   <li>a leading zero of the day and the month may stand or not, unless another number follows or goes before without
 *       anything between them;</li>
 *   <li>whitespace around the date is ignored, and any kind and number of spaces stands for the format's space, which
 *       the locale data often give as a no-break space; beside a separator the space may be left out;</li>
 *   <li>what follows the last number (the dot of {@code 31. 12. 2026.}) separates nothing and may be left out;</li>
 *   <li>marks of the writing direction, which some locales put at the separators and nobody sees, are ignored;</li>
 *   <li>the name of a month or a weekday, where a pattern has one, is read in upper and lower case.</li>
 * </ul>
 * Every other text is no date: a year of any number of digits but four, a day that does not exist such as 30 February,
 * another separator, digits other than ASCII's. Nothing is corrected or completed.
 *
 * <p>This package is not exported: the rules are pinned down by their own tests, and the date input is their only
 * caller.
 */
public final class DateFormat {

    /** The ISO form, read beside every format: always ten characters, so neither signs nor longer years. */
    private static final DateTimeFormatter ISO = formatter(new DateTimeFormatterBuilder()
            .appendValue(ChronoField.YEAR, 4).appendLiteral('-')
            .appendValue(ChronoField.MONTH_OF_YEAR, 2).appendLiteral('-')
            .appendValue(ChronoField.DAY_OF_MONTH, 2), Locale.ROOT);

    /** The date of every example: its day is no month, so the example shows which of the two stands first. */
    private static final LocalDate EXAMPLE = LocalDate.of(2026, 12, 31);

    /** The characters the JDK keeps in a pattern for optional parts and for itself; as text they stand in quotes. */
    private static final String RESERVED_CHARACTERS = "[]{}#";

    /**
     * The marks of the writing direction: those of a single place and those around a text. Not every invisible
     * character: a joiner inside the name of a month belongs to the name.
     */
    private static final String DIRECTION_MARKS =
            "\u200E\u200F\u061C\u202A\u202B\u202C\u202D\u202E\u2066\u2067\u2068\u2069";

    private final DateTimeFormatter writing;
    private final DateTimeFormatter reading;
    /** Whether the ISO form is read too: not where this format reads an ISO text as another date. */
    private final boolean isoRead;

    private DateFormat(DateTimeFormatter writing, DateTimeFormatter reading) {
        this.writing = writing;
        this.reading = reading;
        // The third of February, or the second of March where the day stands before the month.
        LocalDate date = LocalDate.of(2001, 2, 3);
        isoRead = read(ISO.format(date), reading).orElse(date).equals(date);
    }

    /**
     * Returns the short form of a locale, with the year in four digits.
     *
     * @param locale the locale whose order, separators and zeros the format takes
     * @return the locale's format
     */
    public static DateFormat ofLocale(Locale locale) {
        return compile(DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale), locale);
    }

    /**
     * Returns the format of a pattern, in the letters of {@link DateTimeFormatter}: {@code d} the day, {@code M} the
     * month, two of a letter for two digits, more for the month's name, {@code u} or {@code y} the year, any number of
     * them for four digits. Text stands in single quotes, two quotes are one; optional parts ({@code [ ]}) there are
     * none.
     *
     * @param pattern the pattern, such as {@code dd.MM.uuuu}
     * @param locale  the locale of the names of months and weekdays, where the pattern has some
     * @return the pattern's format
     * @throws IllegalArgumentException if the text is no such pattern, or if the dates written in it could not be read
     *                                  again: without a day, a month or a year, with a time, or with numbers that
     *                                  follow each other without a separator and without leading zeros
     */
    public static DateFormat ofPattern(String pattern, Locale locale) {
        try {
            DateFormat format = compile(pattern.strip(), locale);
            format.checkTellsDatesApart();
            return format;
        } catch (IllegalArgumentException | DateTimeException refused) {
            throw new IllegalArgumentException(
                    "\"" + pattern + "\" is no pattern of a date: " + refused.getMessage(), refused);
        }
    }

    /**
     * Returns whether a format can write a date: its year has four digits, 0 to 9999.
     *
     * @param date the date, never null
     * @return true when {@link #write(LocalDate)} writes it
     */
    public static boolean canWrite(LocalDate date) {
        return date.getYear() >= 0 && date.getYear() <= 9999;
    }

    /**
     * Writes a date in this format.
     *
     * @param date the date, never null
     * @return the date's text, which {@link #read(String)} reads
     * @throws IllegalArgumentException if the year has no four digits: before the year 0 or after 9999
     */
    public String write(LocalDate date) {
        if (!canWrite(date)) {
            throw new IllegalArgumentException("a date needs a year of four digits: " + date);
        }
        return writing.format(date);
    }

    /**
     * Returns the date a text is, in this format or in the ISO form, or empty when it is none.
     *
     * <p>A pattern with the year first and the day before the month reads no ISO form: {@code 2026-03-01} would be
     * the third of January in the one and the first of March in the other.
     *
     * @param text the text in the field, may be null
     * @return the date, or empty when the text is no date
     */
    public Optional<LocalDate> read(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String typed = plainSpaces(text).strip();
        Optional<LocalDate> date = read(typed, reading);
        return date.isPresent() || !isoRead ? date : read(typed, ISO);
    }

    /**
     * Returns a date written in this format, to show a person what the format looks like: always the same one, whose
     * day is greater than twelve, so that day and month cannot be confused.
     *
     * @return the example, such as {@code 31.12.2026}
     */
    public String example() {
        return write(EXAMPLE);
    }

    private static Optional<LocalDate> read(String text, DateTimeFormatter formatter) {
        try {
            return Optional.of(formatter.parse(text, LocalDate::from));
        } catch (DateTimeException noDate) {
            return Optional.empty();
        }
    }

    /**
     * Refuses a format that does not read a date it wrote: the first and the last day of every month show a part that
     * is missing, a narrow name that several months share, and numbers that run into each other.
     */
    private void checkTellsDatesApart() {
        for (Month month : Month.values()) {
            LocalDate first = LocalDate.of(EXAMPLE.getYear(), month, 1);
            LocalDate last = first.withDayOfMonth(month.length(Year.isLeap(first.getYear())));
            for (LocalDate date : List.of(first, last)) {
                String written = write(date);
                if (!read(written).equals(Optional.of(date))) {
                    throw new IllegalArgumentException(date + " is written " + written + " and not read again");
                }
            }
        }
    }

    // --- From the pattern to the formatters ------------------------------------------------------------

    /**
     * A part of a pattern: a field, as a run of one letter, or the text between two fields, without its quotes.
     *
     * @param field whether the part is a field
     * @param text  the field's letters, or the text
     */
    private record Part(boolean field, String text) {

        /** Whether the part is the day, the month or the year in digits. */
        private boolean isNumber() {
            return field && (isYear() || text.equals("d") || text.equals("dd") || text.equals("M")
                    || text.equals("MM"));
        }

        /** Whether the part is the year: the proleptic one or the year of the era, which are the same from 1 on. */
        private boolean isYear() {
            return field && (text.charAt(0) == 'u' || text.charAt(0) == 'y');
        }
    }

    /** Builds from the parts of a pattern the formatter that writes and the more patient one that reads. */
    private static DateFormat compile(String pattern, Locale locale) {
        List<Part> parts = split(pattern);
        DateTimeFormatterBuilder writing = new DateTimeFormatterBuilder();
        DateTimeFormatterBuilder reading = new DateTimeFormatterBuilder().parseCaseInsensitive();
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (part.isYear()) {
                // The proleptic year, which needs no era to be read.
                writing.appendValue(ChronoField.YEAR, 4);
                reading.appendValue(ChronoField.YEAR, 4);
            } else if (part.isNumber()) {
                ChronoField field = part.text().startsWith("d") ? ChronoField.DAY_OF_MONTH : ChronoField.MONTH_OF_YEAR;
                int digits = part.text().length();
                writing.appendValue(field, digits, 2, SignStyle.NOT_NEGATIVE);
                boolean touchesNumber = (i > 0 && parts.get(i - 1).isNumber())
                        || (i + 1 < parts.size() && parts.get(i + 1).isNumber());
                if (touchesNumber) {
                    reading.appendValue(field, digits);
                } else {
                    reading.appendValue(field, 1, 2, SignStyle.NOT_NEGATIVE);
                }
            } else if (part.field()) {
                writing.appendPattern(part.text());
                reading.appendPattern(part.text());
            } else {
                writing.appendLiteral(part.text());
                appendAsTyped(part.text(), i == parts.size() - 1, reading);
            }
        }
        return new DateFormat(formatter(writing, locale), formatter(reading, locale));
    }

    /** Takes a pattern apart into its fields and the text between them. */
    private static List<Part> split(String pattern) {
        List<Part> parts = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        boolean quoted = false;
        int i = 0;
        while (i < pattern.length()) {
            char character = pattern.charAt(i);
            int end = i + 1;
            if (character == '\'') {
                if (end < pattern.length() && pattern.charAt(end) == '\'') {
                    text.append(character);
                    end++;
                } else {
                    quoted = !quoted;
                }
            } else if (quoted || !isPatternLetter(character)) {
                if (!quoted && RESERVED_CHARACTERS.indexOf(character) >= 0) {
                    throw new IllegalArgumentException(character + " stands outside quotes");
                }
                text.append(character);
            } else {
                while (end < pattern.length() && pattern.charAt(end) == character) {
                    end++;
                }
                if (!text.isEmpty()) {
                    parts.add(new Part(false, text.toString()));
                    text.setLength(0);
                }
                parts.add(new Part(true, pattern.substring(i, end)));
            }
            i = end;
        }
        if (quoted) {
            throw new IllegalArgumentException("a quote is not closed");
        }
        if (!text.isEmpty()) {
            parts.add(new Part(false, text.toString()));
        }
        return parts;
    }

    /**
     * Lets the text of a pattern be read as a person types it: a space beside a separator may be missing, and so may
     * all of the text that ends the pattern.
     */
    private static void appendAsTyped(String text, boolean last, DateTimeFormatterBuilder reading) {
        String typed = plainSpaces(text);
        if (last) {
            reading.optionalStart();
        }
        for (int i = 0; i < typed.length(); i++) {
            boolean besideSeparator = (i > 0 && isSeparator(typed.charAt(i - 1)))
                    || (i + 1 < typed.length() && isSeparator(typed.charAt(i + 1)));
            if (typed.charAt(i) == ' ' && besideSeparator) {
                reading.optionalStart().appendLiteral(' ').optionalEnd();
            } else {
                reading.appendLiteral(typed.charAt(i));
            }
        }
        if (last) {
            reading.optionalEnd();
        }
    }

    private static DateTimeFormatter formatter(DateTimeFormatterBuilder builder, Locale locale) {
        // Strict, so that 30 February is no date instead of the 28th.
        return builder.toFormatter(locale).withResolverStyle(ResolverStyle.STRICT)
                .withChronology(IsoChronology.INSTANCE);
    }

    private static boolean isPatternLetter(char character) {
        return (character >= 'a' && character <= 'z') || (character >= 'A' && character <= 'Z');
    }

    /** Whether the character separates two numbers by itself, so that a space beside it is for the eye only. */
    private static boolean isSeparator(char character) {
        return character != ' ' && !Character.isLetterOrDigit(character);
    }

    /** The text without marks of the writing direction, every run of whitespace as one plain space. */
    private static String plainSpaces(String text) {
        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (DIRECTION_MARKS.indexOf(character) >= 0) {
                continue;
            }
            if (!Character.isWhitespace(character) && !Character.isSpaceChar(character)) {
                plain.append(character);
            } else if (plain.isEmpty() || plain.charAt(plain.length() - 1) != ' ') {
                plain.append(' ');
            }
        }
        return plain.toString();
    }
}
