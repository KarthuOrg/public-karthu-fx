package org.karthu.fx.form;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The typed values of a form's entries: each input's own type, a number, and any other through a converter; what
 * nothing is in each, and what becomes of a text that cannot be read.
 */
class FormEntryTest {

    private final Form form = new Form();
    private final FormSection section = form.addSection("Fields");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @Test
    @DisplayName("a text is a text, in every input that holds one, and nothing is the empty text")
    void text() {
        for (FormInput<String> input : new FormInput[] {new TextInput(), new PasswordInput(), new TextAreaInput(),
                new PathInput(), new EditableComboInput(), new CronInput()}) {
            FormEntry<String> entry = section.add("Text", 3, input);
            assertEquals("", entry.getValue());
            entry.setValue("some");
            assertEquals("some", input.valueProperty().getValue());
            assertEquals("some", entry.getTypedValue());
            entry.setValue(null);
            assertEquals("", input.valueProperty().getValue());
            input.valueProperty().setValue(null);
            assertEquals("", entry.getValue());
            assertSame(input, entry.getInput());
        }
    }

    @Test
    @DisplayName("a choice has the type of its items, a switch is true or false")
    void choiceAndSwitch() {
        ComboInput<Integer> combo = new ComboInput<>();
        combo.getItems().setAll(1, 2, 3);
        FormEntry<Integer> choice = section.add("Choice", 3, combo);
        assertNull(choice.getValue());
        choice.setValue(2);
        assertEquals(2, combo.getValue());
        choice.setValue(null);
        assertNull(combo.getValue());

        SwitchInput input = new SwitchInput();
        FormEntry<Boolean> active = section.add("Active", 3, input);
        assertFalse(active.getValue());
        active.setValue(true);
        assertTrue(input.getValue());
        active.setValue(null);
        assertFalse(active.getValue());
    }

    @Test
    @DisplayName("a number is a BigDecimal with its decimals, null for nothing and for a text that is none")
    void number() {
        NumberInput input = new NumberInput();
        FormEntry<BigDecimal> amount = section.add("Amount", 2, input);
        assertNull(amount.getValue());

        amount.setValue(new BigDecimal("1.50"));
        assertEquals("1.50", input.getValue());
        assertEquals(new BigDecimal("1.50"), amount.getValue());
        input.setValue("much");
        assertNull(amount.getValue());
        assertNull(amount.getTypedValue());
        amount.setValue(null);
        assertEquals("", input.getValue());
    }

    @Test
    @DisplayName("a field for whole numbers gets a whole number written without decimals or exponent")
    void wholeNumberInput() {
        NumberInput input = new NumberInput();
        input.setWholeNumbers(true);
        FormEntry<BigDecimal> amount = section.add("Amount", 2, input);

        amount.setValue(new BigDecimal("3E+3"));
        assertEquals("3000", input.getValue());
        amount.setValue(new BigDecimal("7.00"));
        assertEquals("7", input.getValue());
        amount.setValue(new BigDecimal("7.5"));
        assertEquals("7.5", input.getValue());
        assertNull(amount.getValue(), "the field takes none with decimals");
    }

    @Test
    @DisplayName("a date is a LocalDate, written and read in the field's format, null for nothing and for a text that"
            + " is none")
    void date() {
        DateInput input = new DateInput(Locale.forLanguageTag("de-CH"));
        FormEntry<LocalDate> until = section.add("Until", 3, input);
        assertNull(until.getValue());

        until.setValue(LocalDate.of(2026, 1, 3));
        assertEquals("03.01.2026", input.getValue());
        assertEquals(LocalDate.of(2026, 1, 3), until.getValue());
        input.setValue("2026-12-31");
        assertEquals(LocalDate.of(2026, 12, 31), until.getValue());
        for (String none : new String[] {"31.12.26", "30.2.2026", "tomorrow"}) {
            input.setValue(none);
            assertNull(until.getValue(), none);
            assertNull(until.getTypedValue(), none);
        }
        until.setValue(null);
        assertEquals("", input.getValue());

        input.setPattern("d MMM yyyy");
        until.setValue(LocalDate.of(2026, 5, 3));
        assertEquals("3 Mai 2026", input.getValue(), "the format the field has now");
        assertEquals(LocalDate.of(2026, 5, 3), until.getValue());
        assertThrows(IllegalArgumentException.class, () -> until.setValue(LocalDate.of(10_000, 1, 1)));
    }

    @Test
    @DisplayName("a date stays the same date in another format: nothing changed, and Discard writes it in the format of"
            + " now")
    void dateInAnotherFormat() {
        DateInput input = new DateInput(Locale.forLanguageTag("de-CH"));
        FormEntry<LocalDate> until = section.add("Until", 3, input);
        FormReader reader = new FormReader(form);
        form.open(() -> until.setValue(LocalDate.of(2026, 1, 3)));

        input.setPattern("MM/dd/uuuu");
        assertEquals("01/03/2026", reader.text("Until"));
        assertEquals("No changes", reader.status());
        reader.type("Until", "1/3/2026");
        assertFalse(form.isChanged(), "the same date, written in another way");
        reader.type("Until", "soon");
        assertEquals("Changed: Until", reader.status());
        reader.discardButton().fire();
        assertEquals("01/03/2026", reader.text("Until"));
        assertFalse(form.isChanged());

        form.open(() -> input.setValue("soon"));
        reader.type("Until", "sooner");
        assertTrue(form.isChanged(), "what is no date goes by its text");
        reader.discardButton().fire();
        assertEquals("soon", reader.text("Until"));
    }

    @Test
    @DisplayName("the ready converter of a whole number reads what an int holds, and nothing else")
    void wholeNumber() {
        NumberInput input = new NumberInput();
        FormEntry<Integer> port = section.add("Port", 2, input, FormConverter.wholeNumber());
        assertNull(port.getValue());
        port.setValue(587);
        assertEquals("587", input.getValue());
        input.setValue(" 465 ");
        assertEquals(465, port.getValue());
        for (String none : new String[] {"1.5", "1e3", "many", "2147483648", "-2147483649"}) {
            input.setValue(none);
            assertNull(port.getValue(), none);
        }

        FormConverter<String, Integer> converter = FormConverter.wholeNumber();
        assertEquals("is no whole number", refusal(converter, "1.5"));
        assertEquals("is too large", refusal(converter, "2147483648"));
        assertEquals("is too small", refusal(converter, "-2147483649"));
    }

    @Test
    @DisplayName("the ready converter of a path reads a path as it is typed")
    void path() {
        PathInput input = new PathInput();
        FormEntry<Path> folder = section.add("Folder", 6, input, FormConverter.path());
        assertNull(folder.getValue());
        folder.setValue(Path.of("data", "in"));
        assertEquals(Path.of("data", "in").toString(), input.getValue());
        assertEquals(Path.of("data", "in"), folder.getValue());
        input.setValue("no\0path");
        assertNull(folder.getValue());
        assertEquals("is no path", refusal(FormConverter.path(), "no\0path"));
    }

    @Test
    @DisplayName("an application's converter is asked about values only, and a text it cannot read still is a change")
    void ownConverter() {
        FormConverter<String, Character> letter = new FormConverter<>() {
            @Override
            public Character read(String text) {
                if (text.length() != 1) {
                    throw new IllegalArgumentException("is no letter");
                }
                return text.charAt(0);
            }

            @Override
            public String write(Character value) {
                return value.toString();
            }
        };
        TextInput input = new TextInput();
        FormEntry<Character> entry = section.add("Letter", 1, input, letter);
        form.open(() -> entry.setValue(null));
        assertNull(entry.getValue());

        input.setValue("ab");
        assertNull(entry.getValue());
        assertTrue(form.isChanged());
        input.setValue("b");
        assertEquals('b', entry.getValue());
    }

    @Test
    @DisplayName("an input has one place, and a refused field leaves the form as it was")
    void refused() {
        TextInput input = new TextInput();
        FormEntry<String> entry = section.add("Host", 4, input);
        assertThrows(IllegalArgumentException.class, () -> section.add("Again", 2, input));
        assertThrows(IllegalArgumentException.class, () -> new Form().addSection("Other").add("Again", 2, input));
        assertThrows(NullPointerException.class, () -> section.add(null, 2, new TextInput()));
        assertThrows(NullPointerException.class, () -> section.add("None", 2, (TextInput) null));
        assertThrows(NullPointerException.class, () -> section.add("None", 2, (NumberInput) null));
        assertThrows(NullPointerException.class, () -> section.add("None", 2, (DateInput) null));
        assertThrows(NullPointerException.class, () -> section.add("None", 2, new TextInput(), null));
        assertThrows(NullPointerException.class, () -> form.addSection(null));

        FormReader reader = new FormReader(form);
        assertEquals(1, reader.nodes("form-field").size());
        assertSame(input, reader.row("Host").getInput());
        assertEquals("Host", entry.getLabel());
    }

    private static <T> String refusal(FormConverter<String, T> converter, String text) {
        return assertThrows(IllegalArgumentException.class, () -> converter.read(text)).getMessage();
    }
}
