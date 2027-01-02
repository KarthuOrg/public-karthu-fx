package org.karthu.fx.form;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a form makes of a function of the application that throws, and what of it is logged. */
class GuardedCallTest {

    /** What was logged: the method, then its arguments. */
    private final List<List<Object>> logged = new ArrayList<>();
    private final Logger logger = (Logger) Proxy.newProxyInstance(Logger.class.getClassLoader(),
            new Class<?>[] {Logger.class}, (proxy, method, arguments) -> {
                List<Object> call = new ArrayList<>(List.of(method.getName()));
                call.addAll(List.of(arguments));
                logged.add(call);
                return null;
            });
    private final GuardedCall guard = new GuardedCall("the rule", logger);

    @Test
    @DisplayName("the answer counts, null too, and another one where the function throws an exception or an error")
    void answers() {
        assertEquals("right", guard.ask(() -> "right", "otherwise"));
        assertNull(guard.<String>ask(() -> null, "otherwise"));
        assertEquals("otherwise", guard.<String>ask(() -> {
            throw new IllegalStateException();
        }, "otherwise"));
        assertEquals("otherwise", guard.<String>ask(() -> {
            throw new NoClassDefFoundError();
        }, "otherwise"));
    }

    @Test
    @DisplayName("a function that fails at every key is logged once, and again after it has worked")
    void logged() {
        IllegalStateException first = new IllegalStateException("first");
        IllegalStateException later = new IllegalStateException("later");
        for (RuntimeException failure : new RuntimeException[] {first, later, null, later}) {
            guard.ask(() -> {
                if (failure != null) {
                    throw failure;
                }
                return true;
            }, false);
        }
        String message = "A form goes on without {}, which failed";
        assertEquals(List.of(List.of("warn", message, "the rule", first), List.of("warn", message, "the rule", later)),
                logged);
    }

    @Test
    @DisplayName("what a field of a password holds is in no line, nor in a cause, but what failed and where is")
    void secret() throws InterruptedException {
        FormTestSupport.initToolkit();
        for (FormInput<String> input : List.of(new PasswordInput(), new TextInput())) {
            GuardedCall.ofValue("the rule", input, logger).ask(() -> {
                throw new IllegalStateException("no answer for hunter2", new IllegalStateException("hunter2"));
            }, null);
        }
        Throwable told = (Throwable) logged.getFirst().getLast();
        StringWriter written = new StringWriter();
        told.printStackTrace(new PrintWriter(written, true));
        assertFalse(written.toString().contains("hunter2"), written.toString());
        assertTrue(told.getMessage().startsWith("java.lang.IllegalStateException"), told.getMessage());
        assertEquals("GuardedCallTest.java", told.getStackTrace()[0].getFileName(), "where it failed");
        Throwable usual = (Throwable) logged.getLast().getLast();
        assertEquals("no answer for hunter2", usual.getMessage(), "as it is, in every other field");
    }
}
