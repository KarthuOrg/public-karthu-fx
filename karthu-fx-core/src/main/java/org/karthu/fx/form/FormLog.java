package org.karthu.fx.form;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * What a form writes into the log of functions of the application that fail. It decides how much that is: in a form
 * with a field for a password only what failed and where. Every function may read every field, so the password may
 * stand in the words of each of them.
 */
final class FormLog {

    private Logger logger = LoggerFactory.getLogger(Form.class);
    /** Whether a field of the form holds a password. */
    private boolean secret;

    /** Takes an input of the form into account. */
    void add(FormInput<?> input) {
        secret |= input instanceof PasswordInput;
    }

    /** Sets where the lines go, for a test. */
    void setLogger(Logger logger) {
        this.logger = logger;
    }

    /**
     * Logs a failure.
     *
     * @param what    what it means for the form
     * @param failure what was thrown, null where nothing was
     */
    void warn(String what, Throwable failure) {
        logger.warn(what, secret ? withoutWords(failure) : failure);
    }

    /** Returns what failed and where, with all its causes, but none of the words. */
    private static Throwable withoutWords(Throwable failure) {
        List<Throwable> chain = new ArrayList<>();
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable each = failure; each != null && seen.add(each); each = each.getCause()) {
            chain.add(each);
        }
        Throwable told = null;
        for (Throwable each : chain.reversed()) {
            told = new IllegalStateException(
                    each.getClass().getName() + ", whose message is left out, since it may hold the password", told);
            told.setStackTrace(each.getStackTrace());
        }
        return told;
    }
}
