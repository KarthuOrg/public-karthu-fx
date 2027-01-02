package org.karthu.fx.form;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * A function of the application that a form asks at every change, such as a rule. Should it throw, the form goes on
 * without its answer, since a reader must not lose what they typed by it. It decides what is logged of that: the first
 * failure, and again one after the function has worked, but not one for every key the reader presses.
 */
final class GuardedCall {

    private static final Logger LOGGER = LoggerFactory.getLogger(GuardedCall.class);

    private final String name;
    private final Logger logger;
    /** Whether the function is given a secret, which its exceptions may hold. */
    private final boolean secret;
    /** Whether the function failed when it was asked last. */
    private boolean failing;

    /**
     * Creates the guard of one function.
     *
     * @param name what the function is, for the log, such as {@code the condition of the field "Port"}
     */
    GuardedCall(String name) {
        this(name, LOGGER, false);
    }

    /** Creates the guard of one function with a logger of a test's own. */
    GuardedCall(String name, Logger logger) {
        this(name, logger, false);
    }

    private GuardedCall(String name, Logger logger, boolean secret) {
        this.name = name;
        this.logger = logger;
        this.secret = secret;
    }

    /**
     * Creates the guard of a function that is given what an input holds.
     *
     * @param name  what the function is, for the log
     * @param input the input; what one for passwords holds does not get into the log
     */
    static GuardedCall ofValue(String name, FormInput<?> input) {
        return ofValue(name, input, LOGGER);
    }

    /** As {@link #ofValue(String, FormInput)}, with a logger of a test's own. */
    static GuardedCall ofValue(String name, FormInput<?> input, Logger logger) {
        return new GuardedCall(name, logger, input instanceof PasswordInput);
    }

    /**
     * Asks the function.
     *
     * @param function  the function
     * @param otherwise what counts as its answer when it throws, be it an exception or an error, such as of a class
     *                  that is missing
     * @param <R>       the type of the answer
     * @return the answer
     */
    <R> R ask(Supplier<R> function, R otherwise) {
        try {
            R answer = function.get();
            failing = false;
            return answer;
        } catch (RuntimeException | Error failure) {
            if (!failing) {
                failing = true;
                logger.warn("A form goes on without {}, which failed", name, secret ? withoutWords(failure) : failure);
            }
            return otherwise;
        }
    }

    /** Returns what failed and where, but none of the words, in which a secret may stand. */
    private static Throwable withoutWords(Throwable failure) {
        Throwable told = new IllegalStateException(
                failure.getClass().getName() + ", whose message is left out, since it may hold the password");
        told.setStackTrace(failure.getStackTrace());
        return told;
    }
}
