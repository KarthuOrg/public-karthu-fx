package org.karthu.fx.form;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a form writes into the log of the application's functions that fail. Each of them may read every field, so in a
 * form with a password none of their words gets there, and in every other form all of them do.
 */
class FormLogTest {

    private static final String PASSWORD = "hunter2";

    /** What was logged, each message with the whole stack trace after it. */
    private final List<String> lines = new ArrayList<>();
    private final Logger logger = (Logger) Proxy.newProxyInstance(Logger.class.getClassLoader(),
            new Class<?>[] {Logger.class}, (proxy, method, arguments) -> {
                StringWriter written = new StringWriter();
                written.append((String) arguments[0]).append('\n');
                if (arguments[1] != null) {
                    ((Throwable) arguments[1]).printStackTrace(new PrintWriter(written, true));
                }
                lines.add(written.toString());
                return null;
            });

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @Test
    @DisplayName("in a form without a password everything a function says when it fails is in the log")
    void withoutPassword() {
        List<String> named = failEverywhere(new TextInput());
        assertEquals(13, named.size(), named::toString);
        for (String line : lines) {
            assertTrue(line.contains("IllegalStateException: no answer for hunter2"), line);
            assertTrue(line.contains("Caused by: java.lang.IllegalArgumentException: hunter2"), line);
        }
    }

    @Test
    @DisplayName("in a form with a password the log has what failed and where, the causes too, but no word of it")
    void withPassword() {
        List<String> named = failEverywhere(new TextInput());
        lines.clear();
        assertEquals(named, failEverywhere(new PasswordInput()));
        for (String line : lines) {
            assertFalse(line.contains(PASSWORD), line);
            assertTrue(line.contains("java.lang.IllegalStateException, whose message is left out"), line);
            assertTrue(line.contains("FormLogTest.failure("), line);
            assertTrue(line.contains("java.lang.IllegalArgumentException, whose message is left out"), line);
            assertTrue(line.contains("FormLogTest.cause("), line);
        }
    }

    @Test
    @DisplayName("causes that go round in a circle come to an end")
    void circle() {
        IllegalStateException first = new IllegalStateException(PASSWORD);
        IllegalStateException second = new IllegalStateException(PASSWORD, first);
        first.initCause(second);
        Form form = new Form();
        form.setLogger(logger);
        form.addSection("").add("Password", 2, new PasswordInput()).error(password -> {
            throw first;
        });
        FormReader reader = new FormReader(form);
        reader.type("Password", PASSWORD);
        assertEquals(1, lines.size());
        assertFalse(lines.getFirst().contains(PASSWORD), lines.getFirst());
    }

    /**
     * Has every function an application can give a form fail with the password in its words.
     *
     * @param input what the password is typed into
     * @return what the log names, in the order it was logged
     */
    private List<String> failEverywhere(FormInput<String> input) {
        Form form = new Form();
        form.setLogger(logger);
        form.getVariables().add(new FormVariable("host", FormVariableType.TEXT, "example.org"));
        FormSection section = form.addSection("Server");
        FormEntry<String> shown = section.add("Shown", 2, new TextInput());
        FormEntry<String> needed = section.add("Needed", 2, new TextInput());
        FormEntry<String> bound = section.add("Bound", 2, new TextInput());
        FormEntry<String> wrong = section.add("Wrong", 2, new TextInput());
        FormEntry<String> doubtful = section.add("Doubtful", 2, new TextInput());
        // The password comes last: what is said of a form holds for the fields before it too.
        FormEntry<String> password = section.add("Password", 2, input);
        FormSection folded = form.addSection("More");
        folded.add("Port", 2, new TextInput(), new FormConverter<String, Integer>() {
            @Override
            public Integer read(String text) {
                throw failure(password);
            }

            @Override
            public String write(Integer number) {
                return number.toString();
            }
        });
        FormReader reader = new FormReader(form);
        form.open(() -> password.setValue(PASSWORD));

        shown.showWhen(() -> {
            throw failure(password);
        });
        needed.requiredWhen(() -> {
            throw failure(password);
        });
        bound.bindable(variable -> {
            throw failure(password);
        });
        wrong.setValue("x");
        wrong.error(value -> {
            throw failure(password);
        });
        doubtful.warning(value -> {
            throw failure(password);
        });
        folded.foldable(() -> {
            throw failure(password);
        }).setFolded(true);
        form.setOnSave(() -> {
            throw failure(password);
        });
        form.save();
        form.setOnSave(() -> CompletableFuture.failedFuture(failure(password)));
        form.save();
        form.setOnSave(() -> CompletableFuture.failedFuture(new CompletionException(failure(password))));
        form.save();
        form.addAction("Test", () -> {
            throw failure(password);
        }).run();
        form.addAction("Fetch", () -> CompletableFuture.completedFuture(FormAnswer.done().withValues(() -> {
            throw failure(password);
        }))).run();
        form.setOnApplied(entry -> {
            throw failure(password);
        });
        form.setFooterVisible(false);
        form.setFooterVisible(true);
        reader.type("Port", "x");
        return lines.stream().map(line -> line.lines().findFirst().orElseThrow()).toList();
    }

    private static IllegalStateException failure(FormEntry<String> password) {
        return new IllegalStateException("no answer for " + password.getValue(), cause(password));
    }

    private static IllegalArgumentException cause(FormEntry<String> password) {
        return new IllegalArgumentException(password.getValue());
    }
}
