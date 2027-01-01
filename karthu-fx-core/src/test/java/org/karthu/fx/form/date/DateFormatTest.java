package org.karthu.fx.form.date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.chrono.Chronology;
import java.time.chrono.HijrahChronology;
import java.time.chrono.IsoChronology;
import java.time.chrono.JapaneseChronology;
import java.time.chrono.ThaiBuddhistChronology;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The date rules without JavaFX: how a date is written, and which text is a date. Every format is made for a locale the
 * test names, so the results are the same on every machine, and the expected texts are written out, so that a test never
 * asks the JDK's locale data what it should find. The characters a reader cannot see stand as escapes: the narrow
 * no-break space U+202F and the right-to-left mark U+200F.
 */
class DateFormatTest {

    private static final LocalDate THIRD_OF_JANUARY = LocalDate.of(2026, 1, 3);

    /** One locale for each short form of the JDK's data that differs in order, separators, spaces or zeros. */
    private static final Map<String, String> THIRD_OF_JANUARY_IN = Map.ofEntries(
            Map.entry("de-CH", "03.01.2026"),
            Map.entry("de-DE", "03.01.2026"),
            Map.entry("en-US", "1/3/2026"),
            Map.entry("en-GB", "03/01/2026"),
            Map.entry("fr-FR", "03/01/2026"),
            Map.entry("fr-BE", "3/01/2026"),
            Map.entry("it-IT", "03/01/2026"),
            Map.entry("nl-NL", "03-01-2026"),
            Map.entry("fi-FI", "3.1.2026"),
            Map.entry("sl-SI", "3. 1. 2026"),
            Map.entry("hr-HR", "03. 01. 2026."),
            Map.entry("bg-BG", "3.01.2026\u202F\u0433."),
            Map.entry("sv-SE", "2026-01-03"),
            Map.entry("ja-JP", "2026/01/03"),
            Map.entry("hu-HU", "2026. 01. 03."),
            Map.entry("ko-KR", "2026. 1. 3."),
            Map.entry("fa-IR", "2026/1/3"),
            Map.entry("ar-EG", "3\u200F/1\u200F/2026"),
            Map.entry("th-TH", "3/1/2026"),
            Map.entry("kkj-CM", "03/01 2026"));

    // --- Writing -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a date is written in the locale's short form with the year in four digits")
    void writesTheShortFormWithFourDigitsOfTheYear() {
        THIRD_OF_JANUARY_IN.forEach((tag, text) -> assertEquals(text, in(tag).write(THIRD_OF_JANUARY), tag));
    }

    @Test
    @DisplayName("a year below 1000 is written in four digits too")
    void writesAnEarlyYearInFourDigits() {
        assertEquals("03.01.0800", in("de-CH").write(LocalDate.of(800, 1, 3)));
        assertEquals("1/3/0800", in("en-US").write(LocalDate.of(800, 1, 3)));
    }

    @Test
    @DisplayName("a year four digits cannot hold is refused, never cut")
    void refusesAYearOfMoreThanFourDigits() {
        assertThrows(IllegalArgumentException.class, () -> in("de-CH").write(LocalDate.of(10_000, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> in("de-CH").write(LocalDate.of(-1, 1, 1)));
        assertEquals("31.12.9999", in("de-CH").write(LocalDate.of(9999, 12, 31)));
    }

    // --- Reading -------------------------------------------------------------------------------------

    @Test
    @DisplayName("what a format writes it reads, for every locale the JDK knows")
    void readsWhatItWritesInEveryLocale() {
        for (Locale locale : Locale.getAvailableLocales()) {
            DateFormat format = DateFormat.ofLocale(locale);
            for (LocalDate date : List.of(THIRD_OF_JANUARY, LocalDate.of(2026, 12, 31), LocalDate.of(2028, 2, 29))) {
                String text = format.write(date);
                assertEquals(Optional.of(date), format.read(text), locale.toLanguageTag() + ": " + text);
                assertTrue(text.contains(Integer.toString(date.getYear())), locale.toLanguageTag() + ": " + text);
            }
        }
    }

    @Test
    @DisplayName("day and month are read with and without a leading zero, whichever the locale writes")
    void readsWithAndWithoutLeadingZeros() {
        for (String text : List.of("03.01.2026", "3.1.2026", "03.1.2026", "3.01.2026")) {
            assertDate("de-CH", text);
            assertDate("de-DE", text);
            assertDate("fi-FI", text);
        }
        for (String text : List.of("1/3/2026", "01/03/2026", "01/3/2026", "1/03/2026")) {
            assertDate("en-US", text);
        }
        for (String text : List.of("3/1/2026", "03/01/2026")) {
            assertDate("en-GB", text);
        }
        for (String text : List.of("2026-01-03", "2026-1-3")) {
            assertDate("sv-SE", text);
        }
        for (String text : List.of("2026/01/03", "2026/1/3")) {
            assertDate("ja-JP", text);
        }
    }

    @Test
    @DisplayName("the ISO form is read in every locale")
    void readsTheIsoForm() {
        for (String tag : THIRD_OF_JANUARY_IN.keySet()) {
            assertDate(tag, "2026-01-03");
        }
    }

    @Test
    @DisplayName("the same digits are another date where the month stands first")
    void readsTheOrderOfTheLocale() {
        assertEquals(Optional.of(LocalDate.of(2026, 4, 3)), in("en-GB").read("3/4/2026"));
        assertEquals(Optional.of(LocalDate.of(2026, 3, 4)), in("en-US").read("3/4/2026"));
    }

    @Test
    @DisplayName("whitespace around the date is ignored, no-break spaces too")
    void ignoresWhitespaceAround() {
        for (String text : List.of(" 03.01.2026", "03.01.2026 ", "\t03.01.2026\n", "\u00A003.01.2026\u202F")) {
            assertDate("de-CH", text);
        }
    }

    @Test
    @DisplayName("any space a keyboard has stands for the locale's, and beside a separator none is needed")
    void readsAnySpaceOfTheLocale() {
        for (String text : List.of("3.01.2026 \u0433.", "3.01.2026\u00A0\u0433.", "3.1.2026\u202F\u0433.")) {
            assertDate("bg-BG", text);
        }
        for (String text : List.of("2026. 1. 3.", "2026.1.3.", "2026.\u00A01.\u202F3.", "2026.  1.  3.")) {
            assertDate("ko-KR", text);
        }
        for (String text : List.of("3. 1. 2026", "3.1.2026", "03.01.2026")) {
            assertDate("sl-SI", text);
        }
        assertDate("kkj-CM", "3/1 2026");
        assertNoDate("kkj-CM", "3/12026");
    }

    @Test
    @DisplayName("what ends the locale's form without separating anything may be left out")
    void readsWithoutTheEnding() {
        assertDate("bg-BG", "3.01.2026");
        assertDate("hr-HR", "3.1.2026");
        assertDate("hu-HU", "2026. 01. 03");
        assertDate("ko-KR", "2026. 1. 3");
    }

    @Test
    @DisplayName("marks of the writing direction, which nobody sees or types, are not needed and do no harm")
    void ignoresDirectionMarks() {
        assertDate("ar-EG", "3/1/2026");
        assertDate("ar-EG", "3\u200F/1\u200F/2026");
        assertDate("de-CH", "\u200E03.01.2026\u200F");
    }

    @Test
    @DisplayName("a year of two digits, or of any number but four, is no date: nothing is guessed")
    void noDateWithoutFourDigitsOfTheYear() {
        for (String text : List.of("03.01.26", "3.1.26", "03.01.026", "03.01.12026", "03.01.02026", "03.01.")) {
            assertNoDate("de-CH", text);
        }
        assertNoDate("en-US", "1/3/26");
        assertNoDate("sv-SE", "26-01-03");
        assertNoDate("ko-KR", "26. 1. 3.");
    }

    @Test
    @DisplayName("a day or a month that does not exist is no date, never the nearest one")
    void noDateForADayThatDoesNotExist() {
        for (String text : List.of("30.02.2026", "29.02.2026", "31.04.2026", "32.01.2026", "00.01.2026", "01.13.2026",
                "01.00.2026", "2026-02-30")) {
            assertNoDate("de-CH", text);
        }
        assertEquals(Optional.of(LocalDate.of(2028, 2, 29)), in("de-CH").read("29.02.2028"));
        assertNoDate("en-US", "13/1/2026");
    }

    @Test
    @DisplayName("every other text is no date: empty, a part, another separator, a sign, a time, words")
    void noDateForOtherTexts() {
        assertEquals(Optional.empty(), in("de-CH").read(null));
        for (String text : List.of("", "   ", "3", "03.01", "03/01/2026", "03-01-2026", "03 01 2026", "3.1.2026.",
                "+3.1.2026", "-3.1.2026", "3.1.-2026", "3.1.+2026", "003.01.2026", "3.001.2026", "03012026",
                "20260103", "2026-1-3", "2026-003", "03.01.2026 10:00", "2026-01-03T10:00", "3. Januar 2026", "today",
                "03.01.2026x", "x03.01.2026", "0 3.01.2026")) {
            assertNoDate("de-CH", text);
        }
    }

    @Test
    @DisplayName("only ASCII digits are read: digits of other scripts are no date")
    void readsAsciiDigitsOnly() {
        assertNoDate("ar-EG", "\u0663/\u0661/\u0662\u0660\u0662\u0666");
        assertNoDate("de-CH", "\uFF10\uFF13.01.2026");
    }

    // --- A pattern of the application's own ------------------------------------------------------------

    @Test
    @DisplayName("a pattern decides order, separators and zeros, its year always in four digits")
    void writesAndReadsAPattern() {
        for (String pattern : List.of("dd.MM.uuuu", "dd.MM.yyyy", "dd.MM.yy", "dd.MM.y")) {
            DateFormat format = DateFormat.ofPattern(pattern, Locale.US);
            assertEquals("03.01.2026", format.write(THIRD_OF_JANUARY), pattern);
            assertEquals(Optional.of(THIRD_OF_JANUARY), format.read("3.1.2026"), pattern);
            assertEquals(Optional.of(THIRD_OF_JANUARY), format.read("2026-01-03"), pattern);
            assertEquals(Optional.empty(), format.read("1/3/2026"), pattern);
            assertEquals(Optional.empty(), format.read("3.1.26"), pattern);
        }
    }

    @Test
    @DisplayName("a pattern without separators needs every digit: with one fewer the numbers could be split two ways")
    void readsAPatternWithoutSeparators() {
        DateFormat format = DateFormat.ofPattern("ddMMuuuu", Locale.US);
        assertEquals("03012026", format.write(THIRD_OF_JANUARY));
        assertEquals(Optional.of(THIRD_OF_JANUARY), format.read("03012026"));
        assertEquals(Optional.of(LocalDate.of(2026, 11, 2)), format.read("02112026"));
        assertEquals(Optional.empty(), format.read("2112026"));
        assertEquals(Optional.of(THIRD_OF_JANUARY), DateFormat.ofPattern("uuuuMMdd", Locale.US).read("20260103"));
    }

    @Test
    @DisplayName("a pattern may name the month and the weekday, in the language of its locale and in any case")
    void readsNames() {
        DateFormat english = DateFormat.ofPattern("d MMMM uuuu", Locale.UK);
        assertEquals("3 January 2026", english.write(THIRD_OF_JANUARY));
        assertEquals(Optional.of(THIRD_OF_JANUARY), english.read("3 january 2026"));
        assertEquals(Optional.of(THIRD_OF_JANUARY), english.read("03  January 2026"));
        assertEquals(Optional.empty(), english.read("3January2026"));
        DateFormat german = DateFormat.ofPattern("EEEE, d. MMMM uuuu", Locale.GERMANY);
        assertEquals("Samstag, 3. Januar 2026", german.write(THIRD_OF_JANUARY));
        assertEquals(Optional.of(THIRD_OF_JANUARY), german.read("Samstag, 3.Januar 2026"));
        assertEquals(Optional.empty(), german.read("Sonntag, 3. Januar 2026"));
    }

    @Test
    @DisplayName("text in a pattern stands in quotes, two of them for a quote itself")
    void readsQuotedText() {
        DateFormat format = DateFormat.ofPattern("d 'de' M 'de' uuuu", Locale.US);
        assertEquals("3 de 1 de 2026", format.write(THIRD_OF_JANUARY));
        assertEquals(Optional.of(THIRD_OF_JANUARY), format.read("3 de 1 de 2026"));
        DateFormat quote = DateFormat.ofPattern("d''M''uuuu", Locale.US);
        assertEquals("3'1'2026", quote.write(THIRD_OF_JANUARY));
        assertEquals(Optional.of(THIRD_OF_JANUARY), quote.read("3'1'2026"));
        assertEquals("3'd'1.2026", DateFormat.ofPattern("d'''d'''M.uuuu", Locale.US).write(THIRD_OF_JANUARY));
    }

    @Test
    @DisplayName("a date with the name of its month is read as it was written, in every locale")
    void readsTheNamesItWritesInEveryLocale() {
        for (Locale locale : Locale.getAvailableLocales()) {
            DateFormat format = DateFormat.ofPattern("d MMMM uuuu", locale);
            for (int month = 1; month <= 12; month++) {
                LocalDate date = LocalDate.of(2026, month, 3);
                assertEquals(Optional.of(date), format.read(format.write(date)), locale.toLanguageTag());
            }
        }
    }

    @Test
    @DisplayName("a pattern with the year first and the day before the month keeps the ISO form out")
    void neverReadsOneFormAsTheOther() {
        DateFormat format = DateFormat.ofPattern("uuuu-dd-MM", Locale.US);
        assertEquals(Optional.of(THIRD_OF_JANUARY), format.read("2026-03-01"));
        assertEquals(Optional.empty(), format.read("2026-12-31"));
    }

    @Test
    @DisplayName("a pattern that does not tell one date from every other is refused, with the pattern in the message")
    void refusesAPatternThatIsNoDate() {
        for (String pattern : List.of("", "   ", "MM.uuuu", "dd.MM", "dd.MM.YYYY", "hh.mm.uuuu", "dd.MM.uuuu HH:mm",
                "dd.MM.uuuu 'at", "dd.MM[.uuuu]", "d{M}uuuu", "dMuuuu", "d MMMMM uuuu", "ddd.MM.uuuu", "dd.MM.uuuu f",
                "EEEE uuuu", "dd.mm.uuuu")) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                    () -> DateFormat.ofPattern(pattern, Locale.US), pattern);
            assertTrue(refused.getMessage().contains('"' + pattern + '"'), refused.getMessage());
        }
    }

    // --- The example ---------------------------------------------------------------------------------

    @Test
    @DisplayName("the example shows the order of day and month, as its day is no month, and is a date itself")
    void givesAnExample() {
        assertEquals("31.12.2026", in("de-CH").example());
        assertEquals("12/31/2026", in("en-US").example());
        assertEquals("2026-12-31", in("sv-SE").example());
        assertEquals("31 December 2026", DateFormat.ofPattern("d MMMM uuuu", Locale.UK).example());
    }

    // --- Independence of the machine -----------------------------------------------------------------

    @Test
    @DisplayName("the year is the ISO calendar's, also for a locale whose own calendar counts differently")
    void writesTheYearOfTheIsoCalendar() {
        for (Chronology chronology : List.of(ThaiBuddhistChronology.INSTANCE, JapaneseChronology.INSTANCE,
                HijrahChronology.INSTANCE, IsoChronology.INSTANCE)) {
            Locale locale = new Locale.Builder().setLanguageTag("de-CH")
                    .setUnicodeLocaleKeyword("ca", chronology.getCalendarType()).build();
            assertEquals("03.01.2026", DateFormat.ofLocale(locale).write(THIRD_OF_JANUARY), chronology.getId());
            assertEquals(Optional.of(THIRD_OF_JANUARY), DateFormat.ofLocale(locale).read("3.1.2026"),
                    chronology.getId());
        }
        assertEquals("3/1/2026", in("th-TH-u-ca-buddhist-nu-thai").write(THIRD_OF_JANUARY));
    }

    // --- Helpers -------------------------------------------------------------------------------------

    private static DateFormat in(String languageTag) {
        return DateFormat.ofLocale(Locale.forLanguageTag(languageTag));
    }

    private static void assertDate(String languageTag, String text) {
        assertEquals(Optional.of(THIRD_OF_JANUARY), in(languageTag).read(text), languageTag + ": " + text);
    }

    private static void assertNoDate(String languageTag, String text) {
        assertEquals(Optional.empty(), in(languageTag).read(text), languageTag + ": " + text);
    }
}
