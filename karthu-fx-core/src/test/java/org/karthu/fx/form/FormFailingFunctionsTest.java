package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Functions of the application that throw where they should answer. The form goes on without the answer: what the
 * reader typed stays a change that can be saved and that nobody leaves without being asked.
 */
class FormFailingFunctionsTest {

    private final Form form = new Form();
    private final FormSection section = form.addSection("Absence");
    private final List<String> asked = new ArrayList<>();
    /** What no listener caught, which JavaFX hands to the thread. */
    private final List<Throwable> uncaught = new ArrayList<>();
    private Thread.UncaughtExceptionHandler handler;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void listen() {
        handler = Thread.currentThread().getUncaughtExceptionHandler();
        Thread.currentThread().setUncaughtExceptionHandler((thread, failure) -> uncaught.add(failure));
        form.setOnSave(() -> {
            asked.add("save");
            return new CompletableFuture<>();
        });
        form.setLeaveQuestion(request -> {
            asked.add(request.text().lines().findFirst().orElse(""));
            return LeaveQuestion.Choice.KEEP_EDITING;
        });
    }

    @AfterEach
    void listenNoMore() {
        Thread.currentThread().setUncaughtExceptionHandler(handler);
    }

    @Test
    @DisplayName("a rule that throws says nothing: the field is changed, can be saved, and is asked about when leaving")
    void rule() {
        FormEntry<LocalDate> from = section.add("From", 3, new DateInput());
        section.add("Until", 3, new DateInput())
                .error(end -> end.isBefore(from.getValue()) ? "lies before the first day" : null);
        FormReader reader = new FormReader(form);
        form.open(() -> { });

        reader.type("Until", "2026-07-31");
        assertEquals("Changed: Until", reader.status());
        assertTrue(form.isChanged());
        assertFalse(reader.saveButton().isDisabled());
        form.leave(() -> asked.add("next"));
        assertEquals(List.of("Changed: Until"), asked);
        form.save();
        assertEquals(List.of("Changed: Until", "save"), asked);
        assertEquals(List.of(), uncaught);

        reader.type("From", "2026-08-01");
        assertEquals(List.of("lies before the first day"), reader.messages("Until"), "it is asked again");
    }

    @Test
    @DisplayName("the other rules are asked all the same, of the same field and of those after it, errors and warnings")
    void otherRules() {
        section.add("Name", 3, new TextInput())
                .error(name -> {
                    throw new IllegalStateException("not ready");
                })
                .error(name -> name.length() > 3 ? "is too long" : null)
                .warning(name -> {
                    // No exception but an error, such as of a class that is missing.
                    throw new NoClassDefFoundError("Names");
                })
                .warning(name -> name.isBlank() ? "is better filled in" : null);
        section.add("Place", 3, new TextInput()).warning(place -> "is never checked");
        FormReader reader = new FormReader(form);
        form.openNew(() -> { });
        form.save();

        assertEquals(List.of("is better filled in"), reader.messages("Name"));
        assertEquals(List.of("is never checked"), reader.messages("Place"));
        reader.type("Name", "anna");
        assertEquals(List.of("is too long"), reader.messages("Name"));
        assertTrue(form.isChanged());
        assertEquals(List.of(), uncaught);
    }

    @Test
    @DisplayName("a condition that throws keeps to its last answer, at first that the field shows")
    void condition() {
        FormEntry<String> kind = section.add("Kind", 2, new TextInput());
        section.add("Reason", 2, new TextInput()).showWhen(() -> switch (kind.getValue()) {
            case "ill" -> true;
            case "holiday" -> false;
            default -> throw new IllegalStateException(kind.getValue());
        });
        section.add("Place", 2, new TextInput());
        FormReader reader = new FormReader(form);
        form.open(() -> { });
        assertTrue(FormReader.isShown(reader.row("Reason")));

        reader.type("Kind", "holiday");
        assertFalse(FormReader.isShown(reader.row("Reason")));
        reader.type("Kind", "h");
        assertFalse(FormReader.isShown(reader.row("Reason")));
        reader.type("Kind", "ill");
        assertTrue(FormReader.isShown(reader.row("Reason")));
        reader.type("Kind", "i");
        assertTrue(FormReader.isShown(reader.row("Reason")));
        assertEquals("Changed: Kind", reader.status());
        assertEquals(List.of(), uncaught);
    }

    @Test
    @DisplayName("the line of a folded section is empty while its function throws")
    void summary() {
        FormSection more = form.addSection("More");
        FormEntry<Integer> retries = more.add("Retries", 6, new NumberInput(), FormConverter.wholeNumber());
        more.foldable(() -> retries.getValue().intValue() + " retries").setFolded(true);
        FormReader reader = new FormReader(form);
        form.open(() -> retries.setValue(3));
        Label line = (Label) reader.nodes("form-section-summary").getLast();
        assertEquals("3 retries", line.getText());

        retries.setValue(null);
        assertEquals("", line.getText());
        assertEquals("Changed: Retries", reader.status());
        retries.setValue(5);
        assertEquals("5 retries", line.getText());
        assertEquals(List.of(), uncaught);
    }

    @Test
    @DisplayName("a text with which a converter fails in any way cannot be read, which the form says in its own words")
    void converter() {
        FormEntry<LocalTime> at = section.add("At", 3, new TextInput(), new FormConverter<String, LocalTime>() {
            @Override
            public LocalTime read(String text) {
                // Throws a DateTimeParseException, whose words are for a programmer.
                return LocalTime.parse(text);
            }

            @Override
            public String write(LocalTime time) {
                return time.toString();
            }
        });
        section.add("Code", 3, new TextInput(), new FormConverter<String, Integer>() {
            @Override
            public Integer read(String text) {
                throw new IllegalArgumentException();
            }

            @Override
            public String write(Integer code) {
                return code.toString();
            }
        });
        FormReader reader = new FormReader(form);
        form.open(() -> at.setValue(LocalTime.of(8, 30)));

        reader.type("At", "half past eight");
        assertNull(at.getValue());
        assertEquals("Changed: At", reader.status());
        form.save();
        assertEquals(List.of(), asked);
        assertEquals(List.of("cannot be read"), reader.messages("At"));
        reader.type("At", "09:00");
        assertEquals(List.of(), reader.messages("At"));
        assertEquals(LocalTime.of(9, 0), at.getValue());

        reader.type("Code", "x");
        reader.field("At").requestFocus();
        assertEquals(List.of("cannot be read"), reader.messages("Code"), "a refusal without words");
        form.getTexts().setUnreadableText("ist nicht lesbar");
        assertEquals(List.of("ist nicht lesbar"), reader.messages("Code"));
        assertEquals(List.of(), uncaught);
    }

    @Test
    @DisplayName("a converter's own words stand under the field, those of the JDK, which repeat the text, do not")
    void convertersWords() {
        section.add("Code", 2, new TextInput(), number(text -> {
            throw new IllegalArgumentException("is no code");
        }));
        section.add("Port", 2, new TextInput(), number(Integer::valueOf));
        FormReader reader = new FormReader(form);
        form.open(() -> { });

        reader.typeAndLeave("Code", "12x");
        reader.typeAndLeave("Port", "12x");
        assertEquals(List.of("is no code"), reader.messages("Code"));
        assertEquals(List.of("cannot be read"), reader.messages("Port"));
    }

    @Test
    @DisplayName("what a converter says of a password is not shown, since the password may stand in it")
    void convertersWordsOfPassword() {
        section.add("PIN", 2, new PasswordInput(), number(Integer::valueOf));
        section.add("Code", 2, new PasswordInput(), number(text -> {
            throw new IllegalArgumentException(text + " is no code");
        }));
        section.add("Key", 2, new PasswordInput(), FormConverter.wholeNumber());
        FormReader reader = new FormReader(form);
        form.open(() -> { });

        for (String label : List.of("PIN", "Code", "Key")) {
            reader.typeAndLeave(label, "12secret34");
            assertEquals(List.of("cannot be read"), reader.messages(label), label);
        }
        form.save();
        for (String label : List.of("PIN", "Code", "Key")) {
            assertEquals(label + " cannot be read", reader.link(label).getTooltip().getText());
        }
    }

    /** Between a text and a number, by a function that may throw. */
    private static FormConverter<String, Integer> number(Function<String, Integer> read) {
        return new FormConverter<>() {
            @Override
            public Integer read(String text) {
                return read.apply(text);
            }

            @Override
            public String write(Integer number) {
                return number.toString();
            }
        };
    }

    @Test
    @DisplayName("whatever else fails at a change, as an input of the application's own, the change counts")
    void anythingElse() {
        IllegalStateException failure = new IllegalStateException("no messages");
        boolean[] fails = {false};
        TextInput name = new TextInput();
        section.add("Name", 6, new FormInput<String>() {
            @Override
            public Node getNode() {
                return name;
            }

            @Override
            public Node getFocusTarget() {
                return name.getFocusTarget();
            }

            @Override
            public Property<String> valueProperty() {
                return name.valueProperty();
            }

            @Override
            public FieldBinding getBinding() {
                return name.getBinding();
            }

            @Override
            public BooleanProperty readOnlyProperty() {
                return name.readOnlyProperty();
            }

            @Override
            public ObjectProperty<FieldState> stateProperty() {
                return name.stateProperty();
            }

            @Override
            public ObservableList<FieldMessage> getInputMessages() {
                if (fails[0]) {
                    throw failure;
                }
                return name.getInputMessages();
            }
        });
        FormReader reader = new FormReader(form);
        form.open(() -> { });
        fails[0] = true;
        reader.type("Name", "anna");
        assertEquals("Changed: Name", reader.status());
        assertSame(failure, uncaught.getFirst(), "nobody hides it");
    }

    @Test
    @DisplayName("a choice counts as changed also where the function of its items' texts throws")
    void itemText() {
        ComboInput<String> kind = new ComboInput<>();
        kind.getItems().add("ill");
        kind.setDisplayText(item -> {
            if (item.equals("holiday")) {
                throw new IllegalStateException(item);
            }
            return item;
        });
        FormEntry<String> entry = section.add("Kind", 6, kind);
        FormReader reader = new FormReader(form);
        form.open(() -> { });
        entry.setValue("holiday");
        assertEquals("Changed: Kind", reader.status());
    }
}
