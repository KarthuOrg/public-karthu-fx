package org.karthu.fx.form;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/**
 * What a form asks of the application and waits for, one call at a time. It decides whose answer still counts, and
 * brings the answer, which may come on any thread, back to the thread the form is used on.
 */
final class FormCall {

    private static final Logger LOGGER = LoggerFactory.getLogger(FormCall.class);

    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running", false);
    /** The call whose answer counts, null while none runs. */
    private Object current;

    /** Returns whether the application is being asked. */
    boolean isRunning() {
        return running.get();
    }

    ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    /**
     * Asks the application.
     *
     * @param handler the application's handler; one that throws, gives null or whose stage fails is logged
     * @param done    what to do once the application answered that it is done
     */
    void ask(Supplier<CompletionStage<FormAnswer>> handler, Runnable done) {
        Object call = new Object();
        current = call;
        running.set(true);
        Thread formThread = Thread.currentThread();
        CompletionStage<FormAnswer> stage;
        try {
            stage = handler.get();
        } catch (RuntimeException failure) {
            answered(call, null, failure, done);
            return;
        }
        if (stage == null) {
            answered(call, null, null, done);
            return;
        }
        stage.whenComplete((answer, failure) -> {
            if (Thread.currentThread() == formThread) {
                answered(call, answer, failure, done);
            } else {
                Platform.runLater(() -> answered(call, answer, failure, done));
            }
        });
    }

    /** Lets the answer of the call that runs come to nothing, as when the form shows another record. */
    void forget() {
        current = null;
        running.set(false);
    }

    private void answered(Object call, FormAnswer answer, Throwable failure, Runnable done) {
        if (answer == null) {
            LOGGER.warn("The application did not answer the form that asked it to save", failure);
        }
        if (call != current) {
            return;
        }
        forget();
        if (answer != null) {
            done.run();
        }
    }
}
