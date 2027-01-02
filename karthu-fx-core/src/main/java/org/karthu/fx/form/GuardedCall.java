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
    /** Whether the function failed when it was asked last. */
    private boolean failing;

    /**
     * Creates the guard of one function.
     *
     * @param name what the function is, for the log, such as {@code the condition of the field "Port"}
     */
    GuardedCall(String name) {
        this(name, LOGGER);
    }

    /** Creates the guard of one function with a logger of a test's own. */
    GuardedCall(String name, Logger logger) {
        this.name = name;
        this.logger = logger;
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
                logger.warn("A form goes on without {}, which failed", name, failure);
            }
            return otherwise;
        }
    }
}
