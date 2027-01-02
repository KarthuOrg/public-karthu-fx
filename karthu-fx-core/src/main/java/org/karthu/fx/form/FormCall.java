package org.karthu.fx.form;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * What a form asks of the application and waits for, one call at a time. It decides whose answer still counts, and
 * brings the answer, which may come on any thread, back to the thread the form is used on. Every call comes to an
 * answer, also when the application gives none.
 */
final class FormCall {

    private final FormLog log;
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running", false);
    /** The call whose answer counts, null while none runs. */
    private Call current;

    /** One call. The reader may ask for the same twice, so a call is told from another by itself. */
    private static final class Call {

        private final FormRequest request;

        private Call(FormRequest request) {
            this.request = request;
        }
    }

    /**
     * Creates the calls of a form, none at first.
     *
     * @param log takes note of each that stays without an answer
     */
    FormCall(FormLog log) {
        this.log = log;
    }

    /** Returns whether the application is being asked. */
    boolean isRunning() {
        return running.get();
    }

    ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    /** Returns what the application is being asked for, null while it is not. */
    FormRequest getRequest() {
        return current == null ? null : current.request;
    }

    /**
     * Asks the application.
     *
     * @param request what to ask for; a handler that throws, gives null or whose stage fails is logged
     * @param then    gets the answer, unless it came too late: a failure without words where the application gave none
     */
    void ask(FormRequest request, Consumer<FormAnswer> then) {
        Call call = new Call(request);
        current = call;
        running.set(true);
        Thread formThread = Thread.currentThread();
        CompletionStage<FormAnswer> stage;
        try {
            stage = request.handler().get();
        } catch (Throwable failure) {
            // An error too, such as a class that is missing: nobody else would end the call.
            answered(call, null, failure, then);
            return;
        }
        if (stage == null) {
            answered(call, null, null, then);
            return;
        }
        stage.whenComplete((answer, failure) -> {
            if (Thread.currentThread() == formThread) {
                try {
                    answered(call, answer, failure, then);
                } catch (RuntimeException | Error lost) {
                    // The stage would keep it to itself. From another thread it is the toolkit that reports it.
                    formThread.getUncaughtExceptionHandler().uncaughtException(formThread, lost);
                }
            } else {
                Platform.runLater(() -> answered(call, answer, failure, then));
            }
        });
    }

    /** Lets the answer of the call that runs come to nothing, as when the form shows another record. */
    void forget() {
        current = null;
        running.set(false);
    }

    private void answered(Call call, FormAnswer answer, Throwable failure, Consumer<FormAnswer> then) {
        if (answer == null) {
            log.warn("The application did not answer the form that asked it", failure);
        }
        if (call != current) {
            return;
        }
        forget();
        then.accept(answer == null ? FormAnswer.failed("") : answer);
    }
}
