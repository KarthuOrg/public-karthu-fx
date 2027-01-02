package org.karthu.fx.form;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What stands under a field that takes its value from a variable: its current value, what the rules say about it, which
 * keeps nobody from saving, and nothing at all of a secret's value.
 */
class FormVariableMessagesTest {

    private final Form form = new Form();
    private FormSection section;
    private FormEntry<String> name;
    private FormReader reader;
    private final List<String> stored = new ArrayList<>();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        section = form.addSection("Server");
        name = section.add("Name", 6, new TextInput());
        form.setOnSave(() -> {
            stored.add(name.getValue());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        reader = new FormReader(form);
    }

    private FormVariable add(String name, FormVariableType type, String value) {
        FormVariable variable = new FormVariable(name, type, value);
        form.getVariables().add(variable);
        return variable;
    }

    // --- The current value ---------------------------------------------------------------------------

    @Test
    @DisplayName("under the field stands the current value: a date as the field writes it, a schedule also in words")
    void currentValue() {
        DateInput date = new DateInput();
        date.setPattern("dd.MM.yyyy");
        CronInput cron = new CronInput();
        cron.setFormat(CronFormat.UNIX);
        FormEntry<String> host = section.add("Host", 3, new TextInput()).bindable();
        FormEntry<BigDecimal> port = section.add("Port", 3, new NumberInput()).bindable();
        FormEntry<LocalDate> until = section.add("Until", 3, date).bindable();
        FormEntry<String> times = section.add("Times", 3, cron).bindable();
        FormEntry<String> footer = section.add("Footer", 3, new TextAreaInput()).bindable();
        FormEntry<String> run = section.add("Run", 3, new TextInput()).bindable();
        add("north.host", FormVariableType.TEXT, "files.example.org");
        add("sftp.port", FormVariableType.NUMBER, "22");
        add("contract.end", FormVariableType.DATE, "2026-12-31");
        add("every.night", FormVariableType.SCHEDULE, "0 2 * * *");
        add("mail.footer", FormVariableType.TEXT, "");
        add("run.id", FormVariableType.TEXT, null);
        form.open(() -> {
            host.setVariable("north.host");
            port.setVariable("sftp.port");
            until.setVariable("contract.end");
            times.setVariable("every.night");
            footer.setVariable("mail.footer");
            run.setVariable("run.id");
        });

        assertEquals(List.of("now files.example.org"), reader.messages("Host"));
        assertEquals(List.of("now 22"), reader.messages("Port"));
        assertEquals(List.of("now 31.12.2026"), reader.messages("Until"));
        assertEquals(List.of("now 0 2 * * * (At 02:00, every day)"), reader.messages("Times"));
        assertEquals(List.of("now empty"), reader.messages("Footer"));
        assertEquals(List.of(), reader.messages("Run"), "nobody knows it");
        assertEquals(FieldState.NORMAL, host.getInput().stateProperty().get());

        date.setPattern("yyyy/MM/dd");
        assertEquals(List.of("now 2026/12/31"), reader.messages("Until"));
        assertEquals(List.of("contract.end (2026/12/31)"), reader.offered("Until"));
        cron.setFormat(CronFormat.QUARTZ);
        assertEquals(List.of("now 0 2 * * *"), reader.messages("Times"), "in no format of the field any more");
        form.getTexts().setVariableNowText("zurzeit {0}");
        assertEquals(List.of("zurzeit files.example.org"), reader.messages("Host"));
        form.getTexts().setVariableEmptyText("leer");
        assertEquals(List.of("zurzeit leer"), reader.messages("Footer"));
        assertEquals(List.of("north.host (files.example.org)", "mail.footer (leer)", "run.id"),
                reader.offered("Footer"));
    }

    @Test
    @DisplayName("a value is shown as it is, also one that looks like a place of a text, and a long one shortened")
    void odd() {
        FormEntry<String> folder = section.add("Folder", 6, new TextInput()).bindable()
                .warning(text -> text.contains("{") ? "has braces" : null);
        add("folder", FormVariableType.TEXT, "/out/{1}");
        form.open(() -> folder.setVariable("folder"));
        assertEquals(List.of("now /out/{1}"), reader.messages("Folder"));
        form.save();
        name.setValue("other");
        form.save();
        assertEquals(List.of("now /out/{1}, has braces"), reader.messages("Folder"));
        form.getVariables().setAll(new FormVariable("folder", FormVariableType.TEXT, "C:\\out\\$1"));
        assertEquals(List.of("now C:\\out\\$1"), reader.messages("Folder"));

        form.getVariables().setAll(new FormVariable("folder", FormVariableType.TEXT, "one\ntwo " + "x".repeat(900)));
        String shown = reader.messages("Folder").getFirst();
        assertTrue(shown.startsWith("now one two xxx"), shown);
        assertTrue(shown.endsWith("x\u2026"), shown);
        assertTrue(shown.length() < 250, shown);

        // Where it is cut lies a blank, or a character of two parts.
        String start = "x".repeat(199);
        form.getVariables().setAll(new FormVariable("folder", FormVariableType.TEXT, start + " and more"));
        assertEquals(List.of("now " + start + "\u2026"), reader.messages("Folder"));
        form.getVariables().setAll(new FormVariable("folder", FormVariableType.TEXT, start + "\uD83D\uDE80 and more"));
        assertEquals(List.of("now " + start + "\u2026"), reader.messages("Folder"));
    }

    @Test
    @DisplayName("a note gives way to the current value, and shows where there is none to say")
    void note() {
        FormEntry<String> host = section.add("Host", 3, new TextInput()).bindable();
        add("north.host", FormVariableType.TEXT, "files.example.org");
        add("run.host", FormVariableType.TEXT, null);
        form.open(() -> host.setVariable("north.host"));
        host.note("Set for the north.");
        assertEquals(List.of("now files.example.org"), reader.messages("Host"));
        reader.choose("Host", "run.host");
        host.note("Set for the run.");
        assertEquals(List.of("Set for the run."), reader.messages("Host"));
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"), "it goes with the variable");
    }

    // --- What the rules say about it -----------------------------------------------------------------

    @Test
    @DisplayName("what a rule says about the current value is a warning that names it, and keeps nobody from saving")
    void warning() {
        FormEntry<String> host = section.add("Host", 3, new TextInput()).required().bindable()
                .error(text -> text.contains("://") ? "is an address" : null)
                .error(text -> text.length() > 20 ? "is too long" : null)
                .warning(text -> text.startsWith("test.") ? "is for tests" : null);
        add("north.host", FormVariableType.TEXT, "files.example.org");
        add("old.host", FormVariableType.TEXT, "sftp://old.example.org");
        add("test.host", FormVariableType.TEXT, "test.example.org");
        form.open(() -> { });

        reader.choose("Host", "old.host");
        assertEquals(List.of("now sftp://old.example.org, is an address", "now sftp://old.example.org, is too long"),
                reader.messages("Host"), "choosing is done with the choice");
        assertEquals(FieldState.WARNING, host.getInput().stateProperty().get());
        form.save();
        assertEquals(1, stored.size());
        assertTrue(reader.status().endsWith(", 1 warning"), reader.status());

        reader.choose("Host", "test.host");
        assertEquals(List.of("now test.example.org, is for tests"), reader.messages("Host"));
        reader.choose("Host", "north.host");
        assertEquals(List.of("now files.example.org"), reader.messages("Host"));
    }

    @Test
    @DisplayName("as a record opens the current value alone shows, and what is wrong with it once the reader saves")
    void heldBack() {
        FormEntry<String> host = section.add("Host", 3, new TextInput()).bindable()
                .error(text -> text.contains("://") ? "is an address" : null);
        add("old.host", FormVariableType.TEXT, "sftp://old.example.org");
        form.open(() -> host.setVariable("old.host"));
        assertEquals(List.of("now sftp://old.example.org"), reader.messages("Host"));
        assertEquals(List.of(""), reader.marks());
        host.setVariable(null);
        host.setVariable("old.host");
        assertEquals(List.of("now sftp://old.example.org"), reader.messages("Host"), "the reader did nothing yet");
        name.setValue("other");
        form.save();
        assertEquals(List.of("now sftp://old.example.org, is an address"), reader.messages("Host"));
        assertEquals(List.of("1 warning"), reader.marks());
    }

    @Test
    @DisplayName("a rule gets the current value in the field's own type, and a value that cannot be read says so")
    void typed() {
        DateInput date = new DateInput();
        date.setPattern("dd.MM.yyyy");
        List<Object> asked = new ArrayList<>();
        section.add("Port", 3, new NumberInput()).bindable().error(number -> {
            asked.add(number);
            return number.signum() < 0 ? "is below zero" : null;
        });
        section.add("Tries", 3, new NumberInput(), FormConverter.wholeNumber()).bindable().error(number -> {
            asked.add(number);
            return null;
        });
        section.add("Until", 3, date).bindable().error(day -> {
            asked.add(day);
            return day.getYear() < 2026 ? "is over" : null;
        });
        section.add("Times", 3, new CronInput()).bindable();
        add("below", FormVariableType.NUMBER, "-1");
        add("half", FormVariableType.NUMBER, "0.5");
        add("word", FormVariableType.NUMBER, "many");
        add("past", FormVariableType.DATE, "2020-12-31");
        add("never", FormVariableType.DATE, "31.02.2026");
        add("far", FormVariableType.DATE, "+12026-01-01");
        add("day", FormVariableType.DATE, "2026-05-12");
        add("unix", FormVariableType.SCHEDULE, "61 * * * *");
        add("blank", FormVariableType.SCHEDULE, " ");
        form.open(() -> { });

        reader.choose("Port", "below");
        assertEquals(List.of("now -1, is below zero"), reader.messages("Port"));
        reader.choose("Port", "word");
        assertEquals(List.of("now many, is no number"), reader.messages("Port"));
        reader.choose("Tries", "half");
        assertEquals(List.of("now 0.5, is no whole number"), reader.messages("Tries"));
        reader.choose("Until", "past");
        assertEquals(List.of("now 31.12.2020, is over"), reader.messages("Until"));
        reader.choose("Until", "never");
        assertEquals(List.of("now 31.02.2026, is no date such as 31.12.2026"), reader.messages("Until"));
        reader.choose("Until", "far");
        assertTrue(reader.messages("Until").getFirst().startsWith("now +12026-01-01, is no date"),
                reader.messages("Until").toString());
        assertEquals(List.of(new BigDecimal("-1"), LocalDate.of(2020, 12, 31)),
                asked.stream().distinct().toList());

        CronInput typed = new CronInput();
        typed.setValue("61 * * * *");
        reader.choose("Times", "unix");
        assertEquals(List.of("now 61 * * * *, " + typed.getProblem()), reader.messages("Times"));
        reader.choose("Times", "blank");
        assertEquals(List.of("now empty"), reader.messages("Times"), "nothing is no wrong schedule");
        // A format in which the ISO form would be another day.
        date.setPattern("yyyy-dd-MM");
        asked.clear();
        reader.choose("Until", "day");
        assertEquals(List.of("now 2026-12-05"), reader.messages("Until"));
        assertEquals(LocalDate.of(2026, 5, 12), asked.getLast());
        form.save();
        assertEquals(1, stored.size());
    }

    /** How a server is asked, as an application has it. */
    private enum Encryption { NONE, START_TLS }

    @Test
    @DisplayName("a choice takes the item of the value's name, or the one that is shown so; another cannot be read")
    void choice() {
        ComboInput<Encryption> encryption = new ComboInput<>();
        encryption.getItems().setAll(Encryption.values());
        encryption.setDisplayText(item -> item == Encryption.NONE ? "None" : "STARTTLS");
        ComboInput<String> language = new ComboInput<>();
        language.getItems().setAll("de", "en");
        List<Object> asked = new ArrayList<>();
        section.add("Encryption", 3, encryption).bindable().error(item -> {
            asked.add(item);
            return item == Encryption.NONE ? "is readable for anyone" : null;
        });
        section.add("Language", 3, language).bindable().error(text -> text.length() == 2 ? null : "is no language");
        add("by.name", FormVariableType.TEXT, "START_TLS");
        add("by.text", FormVariableType.TEXT, "None");
        add("other", FormVariableType.TEXT, "TLS 1.3");
        form.open(() -> { });

        reader.choose("Encryption", "by.name");
        assertEquals(List.of("now STARTTLS"), reader.messages("Encryption"), "as the list of the field shows it");
        reader.choose("Encryption", "by.text");
        assertEquals(List.of("now None, is readable for anyone"), reader.messages("Encryption"));
        reader.choose("Encryption", "other");
        assertEquals(List.of("now TLS 1.3, cannot be read"), reader.messages("Encryption"));
        assertEquals(List.of(Encryption.START_TLS, Encryption.NONE), asked.stream().distinct().toList());
        encryption.getItems().remove(Encryption.START_TLS);
        reader.choose("Encryption", "by.name");
        assertEquals(List.of("now START_TLS, cannot be read"), reader.messages("Encryption"));
        encryption.getItems().add(Encryption.START_TLS);
        assertEquals(List.of("now STARTTLS"), reader.messages("Encryption"), "the items came later");
        reader.choose("Language", "other");
        assertEquals(List.of("now TLS 1.3, is no language"), reader.messages("Language"));
        language.setValue("de");
        language.getItems().setAll((String) null);
        reader.choose("Language", "by.text");
        assertEquals(List.of("now None, is no language"), reader.messages("Language"), "it holds a text");
    }

    @Test
    @DisplayName("a required field whose variable is empty now says so as a warning")
    void emptyNow() {
        section.add("Host", 3, new TextInput()).required().bindable().error(text -> "is asked about nothing");
        add("empty.host", FormVariableType.TEXT, "");
        form.open(() -> { });
        reader.choose("Host", "empty.host");
        assertEquals(List.of("now empty, is required"), reader.messages("Host"));
        form.save();
        assertEquals(1, stored.size());
    }

    @Test
    @DisplayName("what is wrong with the typed text under a variable is nobody's concern until it shows again")
    void typedUnder() {
        FormEntry<String> times = section.add("Times", 6, new CronInput()).bindable()
                .error(text -> text.startsWith("x") ? "is no schedule" : null);
        add("every.night", FormVariableType.SCHEDULE, "0 0 2 * * ?");
        form.openNew(() -> { });
        reader.typeAndLeave("Times", "x y");
        List<String> wrong = reader.messages("Times");
        assertTrue(wrong.contains("is no schedule"), wrong.toString());
        reader.choose("Times", "every.night");
        assertEquals(List.of("now 0 0 2 * * ? (At 02:00:00, every day)"), reader.messages("Times"));
        reader.removeVariable("Times");
        assertEquals(List.of(), reader.messages("Times"), "not before the reader leaves it");
        reader.field("Name").requestFocus();
        reader.layOut();
        assertEquals(wrong, reader.messages("Times"));
    }

    @Test
    @DisplayName("what Save or an action asked for stays shown as the reader takes the variable away, as in its list")
    void askedFor() {
        FormEntry<String> host = section.add("Host", 3, new TextInput()).required().bindable();
        FormAction test = form.addAction("Test connection", () -> CompletableFuture.completedFuture(FormAnswer.done()));
        for (Runnable asks : List.<Runnable>of(form::save, test::run)) {
            form.openNew(() -> host.setVariable("old.host"));
            asks.run();
            String listed = reader.notice();
            assertTrue(listed.endsWith("[Host]"), listed);
            assertEquals(List.of("1 error"), reader.marks());

            reader.removeVariable("Host");
            assertEquals(List.of("is required"), reader.messages("Host"));
            assertEquals(List.of("1 error"), reader.marks());
            assertEquals(listed, reader.notice());
        }
        form.open(() -> host.setVariable("old.host"));
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"), "nobody asked about this record");
    }

    @Test
    @DisplayName("without that, and again after a save, a field whose variable is gone waits until it is left")
    void notAskedFor() {
        add("north.host", FormVariableType.TEXT, "files.example.org");
        FormEntry<String> host = section.add("Host", 3, new TextInput()).required().bindable()
                .warning(text -> text.startsWith("files.") ? "is slow" : null);
        form.open(() -> host.setVariable("old.host"));
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"));
        assertEquals(List.of(""), reader.marks());
        reader.field("Name").requestFocus();
        assertEquals(List.of("is required"), reader.messages("Host"));

        reader.choose("Host", "north.host");
        form.save();
        assertEquals(1, stored.size());
        assertEquals(List.of("now files.example.org, is slow"), reader.messages("Host"), "a warning goes on showing");
        reader.removeVariable("Host");
        assertEquals(List.of(), reader.messages("Host"));
        reader.field("Name").requestFocus();
        assertEquals(List.of("is required"), reader.messages("Host"));
    }

    // --- The application's answer --------------------------------------------------------------------

    @Test
    @DisplayName("what the application answers about a bound field stands at it until the field takes another value")
    void answer() {
        FormEntry<String> password = section.add("Password", 3, new PasswordInput()).required().bindable();
        add("north.password", FormVariableType.SECRET, null);
        add("south.password", FormVariableType.SECRET, null);
        FormAction test = form.addAction("Test connection", () -> CompletableFuture.completedFuture(
                FormAnswer.failed(password, "was not accepted by the server")));
        form.open(() -> password.setVariable("north.password"));
        test.run();
        assertEquals(List.of("was not accepted by the server"), reader.messages("Password"));
        assertEquals("Test connection failed: [Password]", reader.notice());
        assertEquals("north.password", reader.variable("Password"));
        reader.choose("Password", "south.password");
        assertEquals(List.of("a secret, read when it is used"), reader.messages("Password"));
    }

    // --- Secrets -------------------------------------------------------------------------------------

    @Test
    @DisplayName("of a secret a field says only that it is one, and asks no rule")
    void secret() {
        List<String> asked = new ArrayList<>();
        FormEntry<String> password = section.add("Password", 3, new PasswordInput()).required().bindable()
                .error(text -> {
                    asked.add(text);
                    return "is too short";
                }).warning(text -> {
                    asked.add(text);
                    return "is unusual";
                });
        FormEntry<String> host = section.add("Host", 3, new TextInput()).bindable();
        add("north.password", FormVariableType.SECRET, null);
        add("north.token", FormVariableType.TEXT, "hunter2");
        asked.clear();
        form.open(() -> {
            password.setVariable("north.password");
            host.setVariable("north.password");
        });
        asked.clear();
        name.setValue("other");
        form.save();
        assertEquals(List.of("a secret, read when it is used"), reader.messages("Password"));
        assertEquals(List.of("a secret, read when it is used"), reader.messages("Host"), "whatever field it is at");

        // Nobody is offered this one here, but an older record may have it.
        password.setVariable("north.token");
        assertEquals(List.of("a secret, read when it is used"), reader.messages("Password"));
        assertEquals(List.of(), asked);
        assertFalse(reader.row("Password").getMessages().toString().contains("hunter2"));
    }
}
