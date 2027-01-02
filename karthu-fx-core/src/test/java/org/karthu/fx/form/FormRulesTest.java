package org.karthu.fx.form;

import javafx.css.PseudoClass;
import javafx.scene.control.CheckBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a form says about a value: a field that has to be filled in, the application's rules, a text that cannot be read
 * as the entry's type and what an input reports itself. Each test saves, which shows everything there is to say.
 */
class FormRulesTest {

    private final Form form = new Form();
    private final FormSection section = form.addSection("Server");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    /** Shows everything that is wrong, as Save does. */
    private FormReader checked() {
        FormReader reader = new FormReader(form);
        form.setOnSave(CompletableFuture::new);
        form.openNew(() -> { });
        form.save();
        reader.layOut();
        return reader;
    }

    @Test
    @DisplayName("an empty required field says so and nothing else, and has an asterisk; its rules are not asked")
    void required() {
        List<Object> asked = new ArrayList<>();
        section.add("Host", 3, new TextInput()).required().error(host -> {
            asked.add(host);
            return "is no host";
        }).warning(host -> "is unusual");
        section.add("Port", 3, new NumberInput()).required();
        section.add("Terms", 3, new SwitchInput()).required();
        section.add("Folder", 3, new TextInput(), FormConverter.path()).required();
        FormReader reader = checked();

        for (String label : List.of("Host", "Port", "Terms", "Folder")) {
            assertEquals(List.of("is required"), reader.messages(label), label);
            assertTrue(reader.row(label).isRequired(), label);
        }
        assertEquals(List.of(), asked);

        reader.type("Host", "   ");
        assertEquals(List.of("is required"), reader.messages("Host"), "blanks fill in nothing");
        reader.type("Host", "one");
        assertEquals(List.of("is no host"), reader.messages("Host"));
        reader.type("Port", "25");
        assertEquals(List.of(), reader.messages("Port"));
        ((SwitchInput) reader.row("Terms").getInput()).setValue(true);
        assertEquals(List.of(), reader.messages("Terms"));
        reader.type("Folder", "mails");
        assertEquals(List.of(), reader.messages("Folder"));
    }

    @Test
    @DisplayName("one of two fields has to be filled in: asterisk, legend and message follow the other at every change")
    void requiredWhen() {
        FormEntry<String> phone = section.add("Phone", 3, new TextInput());
        FormEntry<String> mail = section.add("Mail", 3, new TextInput()).requiredWhen(() -> phone.getValue().isEmpty());
        phone.requiredWhen(() -> mail.getValue().isEmpty());
        List<String> saved = new ArrayList<>();
        FormReader reader = new FormReader(form);
        form.setOnSave(() -> {
            saved.add(phone.getValue() + mail.getValue());
            return CompletableFuture.completedFuture(FormAnswer.done());
        });
        form.openNew(() -> { });
        assertTrue(reader.row("Phone").isRequired());
        assertTrue(reader.row("Mail").isRequired());
        reader.layOut();
        assertTrue(reader.node("form-legend").isVisible());

        form.save();
        assertEquals(List.of(), saved);
        assertEquals(List.of("is required"), reader.messages("Phone"));
        assertEquals(List.of("is required"), reader.messages("Mail"));
        assertEquals("Not saved yet, please check: [Phone] [Mail]", reader.notice());

        reader.type("Mail", "anna@example.org");
        assertEquals(List.of(), reader.messages("Phone"));
        assertFalse(reader.row("Phone").isRequired());
        assertTrue(reader.row("Mail").isRequired(), "the only one that is left");
        form.save();
        assertEquals(List.of("anna@example.org"), saved);

        reader.type("Phone", "123");
        reader.layOut();
        assertFalse(reader.row("Mail").isRequired());
        assertFalse(reader.node("form-legend").isVisible(), "both are filled in, and one is enough");
    }

    @Test
    @DisplayName("a condition of required that throws keeps to its last answer, at first that it is not")
    void requiredWhenThrows() {
        ComboInput<String> kinds = new ComboInput<>();
        kinds.getItems().addAll("new", "stored");
        FormEntry<String> kind = section.add("Kind", 3, kinds);
        section.add("Password", 3, new TextInput()).requiredWhen(() -> kind.getValue().equals("new"));
        FormReader reader = new FormReader(form);
        form.openNew(() -> { });
        assertFalse(reader.row("Password").isRequired());
        kind.setValue("new");
        assertTrue(reader.row("Password").isRequired());
        kind.setValue(null);
        assertTrue(reader.row("Password").isRequired());
        kind.setValue("stored");
        assertFalse(reader.row("Password").isRequired());
    }

    @Test
    @DisplayName("No is an answer to a required choice, while a switch has to be on, whatever its value is read as")
    void requiredNo() {
        ComboInput<Boolean> choice = new ComboInput<>();
        choice.getItems().addAll(true, false);
        FormEntry<Boolean> smoker = section.add("Smoker", 3, choice).required();
        FormEntry<Boolean> driver = section.add("Driver", 3, new TextInput(), new FormConverter<String, Boolean>() {
            @Override
            public Boolean read(String text) {
                return text.equals("yes");
            }

            @Override
            public String write(Boolean yes) {
                return yes ? "yes" : "no";
            }
        }).required();
        FormEntry<String> terms = section.add("Terms", 3, new SwitchInput(), new FormConverter<Boolean, String>() {
            @Override
            public String read(Boolean on) {
                return on ? "accepted" : "refused";
            }

            @Override
            public Boolean write(String terms) {
                return terms.equals("accepted");
            }
        }).required();
        CheckBox own = new CheckBox();
        section.add("Privacy", 3, new NodeInput<>(own, own.selectedProperty())).required();
        FormReader reader = checked();
        for (String label : List.of("Smoker", "Driver", "Terms", "Privacy")) {
            assertEquals(List.of("is required"), reader.messages(label), label);
        }

        smoker.setValue(false);
        driver.setValue(false);
        assertEquals(List.of(), reader.messages("Smoker"));
        assertEquals(List.of(), reader.messages("Driver"));
        smoker.setValue(null);
        assertEquals(List.of("is required"), reader.messages("Smoker"));

        terms.setValue("accepted");
        assertEquals(List.of(), reader.messages("Terms"));
        own.setSelected(true);
        assertEquals(List.of(), reader.messages("Privacy"));
    }

    @Test
    @DisplayName("an error rule is not asked about nothing, a warning rule is, and a switch that is off is a value")
    void emptyValues() {
        List<Object> errors = new ArrayList<>();
        List<Object> warnings = new ArrayList<>();
        section.add("Port", 3, new NumberInput()).error(port -> {
            errors.add(port);
            return null;
        }).warning(port -> {
            warnings.add(port);
            return port == null ? "is the usual one" : null;
        });
        section.add("Active", 3, new SwitchInput()).error(active -> active ? null : "has to be on for this server")
                .warning(active -> active ? "sends mails" : null);
        section.add("Comment", 3, new TextInput()).error(text -> {
            errors.add(text);
            return null;
        }).warning(text -> text.isEmpty() ? "is helpful later" : null);
        FormReader reader = checked();

        assertEquals(List.of(), errors);
        assertEquals(List.of("is helpful later"), reader.messages("Comment"), "the empty text, and not null");
        assertTrue(warnings.contains(null));
        assertEquals(List.of("is the usual one"), reader.messages("Port"));
        assertEquals(List.of("has to be on for this server"), reader.messages("Active"));
        reader.type("Port", "25");
        assertEquals(List.of(), reader.messages("Port"));
        assertEquals(new BigDecimal(25), errors.getLast());
    }

    @Test
    @DisplayName("all errors of a value show, each once, and its warnings only once it has none")
    void severalRules() {
        section.add("Host", 6, new TextInput())
                .error(host -> host.contains("/") ? "takes no folder" : null)
                .error(host -> host.contains(" ") ? "has a blank" : null)
                .error(host -> host.contains(" ") ? "has a blank" : "  ")
                .warning(host -> host.contains(".") ? null : "has no domain")
                .warning(host -> "");
        FormReader reader = checked();

        reader.type("Host", "a /b");
        assertEquals(List.of("takes no folder", "has a blank"), reader.messages("Host"));
        assertState(reader, "Host", "error");
        reader.type("Host", "a/b");
        assertEquals(List.of("takes no folder"), reader.messages("Host"));
        reader.type("Host", "ab");
        assertEquals(List.of("has no domain"), reader.messages("Host"));
        assertState(reader, "Host", "warning");
        reader.type("Host", "a.b");
        assertEquals(List.of(), reader.messages("Host"));
        assertState(reader, "Host", "");
    }

    @Test
    @DisplayName("a rule over two fields shows at its own one, and goes when either is put right")
    void ruleOverTwoFields() {
        FormEntry<BigDecimal> from = section.add("From", 3, new NumberInput());
        section.add("To", 3, new NumberInput()).error(to ->
                from.getValue() != null && to.compareTo(from.getValue()) < 0 ? "lies before the first" : null);
        FormReader reader = checked();

        reader.type("To", "5");
        assertEquals(List.of(), reader.messages("To"));
        reader.type("From", "7");
        assertEquals(List.of("lies before the first"), reader.messages("To"));
        assertEquals(List.of(), reader.messages("From"));
        reader.type("From", "4");
        assertEquals(List.of(), reader.messages("To"));
        reader.type("From", "7");
        reader.type("To", "8");
        assertEquals(List.of(), reader.messages("To"));
    }

    @Test
    @DisplayName("a text that cannot be read as the type is an error in the converter's words, and no rule is asked")
    void unreadable() {
        List<Object> asked = new ArrayList<>();
        section.add("Count", 2, new NumberInput()).error(count -> {
            asked.add(count);
            return null;
        });
        section.add("Port", 2, new TextInput(), FormConverter.wholeNumber()).required();
        section.add("Folder", 2, new TextInput(), FormConverter.path());
        section.add("Level", 2, new TextInput(), new FormConverter<String, Integer>() {
            @Override
            public Integer read(String text) {
                if (!text.equals("low")) {
                    throw new IllegalArgumentException("is none of the levels");
                }
                return 1;
            }

            @Override
            public String write(Integer level) {
                return "low";
            }
        });
        FormReader reader = checked();

        reader.type("Count", "many");
        assertEquals(List.of("is no number"), reader.messages("Count"));
        assertEquals(List.of(), asked);
        assertEquals(List.of("is required"), reader.messages("Port"));
        reader.type("Port", "2.5");
        assertEquals(List.of("is no whole number"), reader.messages("Port"));
        reader.type("Port", "99999999999");
        assertEquals(List.of("is too large"), reader.messages("Port"));
        reader.type("Port", "-99999999999");
        assertEquals(List.of("is too small"), reader.messages("Port"));
        // The one text that is a path on no system. Typing it is not possible, pasting it into a value is.
        ((TextInput) reader.row("Folder").getInput()).setValue("a\0b");
        assertEquals(List.of("is no path"), reader.messages("Folder"));
        reader.type("Level", "high");
        assertEquals(List.of("is none of the levels"), reader.messages("Level"));

        form.getTexts().setTooSmallText("ist zu klein");
        form.getTexts().setNoNumberText("ist keine Zahl");
        assertEquals(List.of("ist zu klein"), reader.messages("Port"));
        assertEquals(List.of("ist keine Zahl"), reader.messages("Count"));
    }

    @Test
    @DisplayName("a text that is no date says so with an example in the field's own format, also once it has another")
    void noDate() {
        DateInput input = new DateInput(Locale.forLanguageTag("de-CH"));
        section.add("Until", 3, input);
        section.add("Host", 3, new TextInput()).required();
        FormReader reader = checked();
        assertEquals("Not saved yet, please check: [Host]", reader.notice());

        input.setDate(LocalDate.of(2026, 5, 3));
        input.setPattern("MM/dd/uuuu");
        assertEquals(List.of(), reader.messages("Until"));
        assertEquals("Not saved yet, please check: [Host]", reader.notice(), "the date was never wrong");
        input.setPattern(null);

        reader.type("Until", "31.12.26");
        assertEquals(List.of("is no date such as 31.12.2026"), reader.messages("Until"));
        input.setPattern("MM/dd/uuuu");
        assertEquals(List.of("is no date such as 12/31/2026"), reader.messages("Until"));
        form.getTexts().setNoDateText("ist kein Datum wie {0}");
        assertEquals(List.of("ist kein Datum wie 12/31/2026"), reader.messages("Until"));
        reader.type("Until", "5/3/2026");
        assertEquals(List.of(), reader.messages("Until"));
    }

    @Test
    @DisplayName("what an input reports itself counts as a rule and shows once; what is no fault shows at any time")
    void inputReports() {
        List<String> stored = new ArrayList<>();
        CronInput cronInput = new CronInput();
        cronInput.setFormat(CronFormat.UNIX);
        FormEntry<String> schedule = section.add("Schedule", 6, cronInput);
        schedule.error(cron -> cron.equals("0 0 * * *") ? "is when everybody does" : null);
        FormReader reader = new FormReader(form);
        form.setOnSave(() -> {
            stored.add(schedule.getValue());
            return new CompletableFuture<>();
        });
        form.open(() -> schedule.setValue("0 5 * * *"));
        List<String> described = reader.messages("Schedule");
        assertEquals(1, described.size());
        assertState(reader, "Schedule", "");

        reader.type("Schedule", "0 99 * * *");
        assertEquals(List.of(), reader.messages("Schedule"), "the reader is still in it");
        form.save();
        assertEquals(List.of(), stored);
        String problem = cronInput.getProblem();
        assertFalse(problem.isEmpty());
        assertEquals(List.of(problem), reader.messages("Schedule"));
        assertState(reader, "Schedule", "error");
        cronInput.setFormat(CronFormat.QUARTZ);
        assertNotEquals(problem, cronInput.getProblem());
        assertEquals(List.of(cronInput.getProblem()), reader.messages("Schedule"), "another format, another problem");
        cronInput.setFormat(CronFormat.UNIX);

        reader.type("Schedule", "0 0 * * *");
        assertEquals(List.of("is when everybody does"), reader.messages("Schedule"));
        reader.type("Schedule", "0 5 * * *");
        assertEquals(described, reader.messages("Schedule"));
    }

    @Test
    @DisplayName("what is asked of a field while the form shows holds at once, and before that nothing is asked")
    void addedLate() {
        List<String> asked = new ArrayList<>();
        FormEntry<String> host = section.add("Host", 3, new TextInput());
        FormEntry<String> user = section.add("User", 3, new TextInput()).error(name -> {
            asked.add(name);
            return null;
        });
        user.setValue("anna");
        host.showWhen(() -> asked.add("condition"));
        assertEquals(List.of(), asked, "the fields of a form that is being built may not all be there");
        FormReader reader = new FormReader(form);
        form.open(() -> user.setValue(""));
        reader.type("User", "anna");
        reader.field("Host").requestFocus();

        user.warning(name -> "is rarely used");
        assertEquals(List.of("is rarely used"), reader.messages("User"));
        user.error(name -> "is not known");
        assertEquals(List.of("is not known"), reader.messages("User"));
        reader.type("User", "");
        assertEquals(List.of("is rarely used"), reader.messages("User"));
        user.required();
        assertEquals(List.of("is required"), reader.messages("User"));
        reader.layOut();
        assertTrue(FormReader.isShown(reader.node("form-legend")));

        reader.type("User", "berta");
        assertEquals("Changed: User", reader.status());
        user.showWhen(() -> false);
        assertFalse(FormReader.isShown(reader.row("User")));
        assertEquals("No changes", reader.status());
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("a rule that is null and a second condition are refused")
    void refused() {
        FormEntry<String> host = section.add("Host", 6, new TextInput());
        assertThrows(NullPointerException.class, () -> host.error(null));
        assertThrows(NullPointerException.class, () -> host.warning(null));
        assertThrows(NullPointerException.class, () -> host.showWhen(null));
        assertThrows(NullPointerException.class, () -> host.requiredWhen(null));
        host.showWhen(() -> true);
        assertThrows(IllegalStateException.class, () -> host.showWhen(() -> false));
        host.requiredWhen(() -> false);
        assertThrows(IllegalStateException.class, () -> host.requiredWhen(() -> true));
        assertThrows(IllegalStateException.class, host::required);
        FormEntry<String> user = section.add("User", 6, new TextInput()).required();
        assertThrows(IllegalStateException.class, () -> user.requiredWhen(() -> false));
    }

    private static void assertState(FormReader reader, String label, String expected) {
        for (String state : List.of("error", "warning")) {
            assertEquals(state.equals(expected), reader.row(label).getInput().getNode().getPseudoClassStates()
                    .contains(PseudoClass.getPseudoClass(state)), label + " " + state);
        }
    }
}
