package org.karthu.fx.form;

import java.util.function.Supplier;

/**
 * A function of the application that a form asks at every change, such as a rule. Should it throw, the form goes on
 * without its answer, since a reader must not lose what they typed by it. It decides what is logged of that: the first
 * failure, and again one after the function has worked, but not one for every key the reader presses.
 */
final class GuardedCall {

    private final String name;
    private final FormLog log;
    /** Whether the function failed when it was asked last. */
    private boolean failing;

    /**
     * Creates the guard of one function.
     *
     * @param name what the function is, for the log, such as {@code the condition of the field "Port"}
     * @param log  takes note of its failures
     */
    GuardedCall(String name, FormLog log) {
        this.name = name;
        this.log = log;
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
                log.warn("A form goes on without " + name + ", which failed", failure);
            }
            return otherwise;
        }
    }
}
