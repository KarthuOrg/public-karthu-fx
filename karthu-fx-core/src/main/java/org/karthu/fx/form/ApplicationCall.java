package org.karthu.fx.form;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * What a form asks of the application and waits for, one call at a time. It decides whose answer still counts, and
 * brings the answer, which may come on any thread, back to the thread the form is used on. Every call comes to an
 * answer, also when the application gives none.
 */
final class ApplicationCall {

    private final FormLog log;
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running", false);
    /** The call whose answer counts, null while none runs. */
    private Call current;
    /** What looks again once an answer was taken in, or nobody waits for it any more. */
    private Runnable onEnd = () -> { };
    /** Whether the application is at work for a call right now, in its handler or as its answer is taken in. */
    private boolean within;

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
    ApplicationCall(FormLog log) {
        this.log = log;
    }

    /** Returns whether the application is being asked. */
    boolean isRunning() {
        return running.get();
    }

    ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    /**
     * Sets what runs once a call came to its end and the form has taken the answer in. The call is over before that, so
     * that the application can have the form ask for something else as soon as it hears of the answer: the next call
     * may run by then.
     */
    void setOnEnd(Runnable reaction) {
        onEnd = reaction;
    }

    /** Returns what the application is being asked for, null while it is not. */
    FormRequest getRequest() {
        return current == null ? null : current.request;
    }

    /**
     * Asks the application.
     *
     * @param request what to ask for; a handler that throws, gives null or whose stage fails is logged
     * @param asked   notes how the form was as the application was asked. Called once the handler is through, which may
     *                set fields itself: what it read of them afterwards is what it sends
     * @param then    gets that and the answer, unless it came too late: a failure without words where the application
     *                gave none
     */
    void ask(FormRequest request, Supplier<RequestSnapshot> asked, BiConsumer<RequestSnapshot, FormAnswer> then) {
        Call call = new Call(request);
        current = call;
        running.set(true);
        Thread formThread = Thread.currentThread();
        CompletionStage<FormAnswer> stage;
        try {
            stage = within(request.handler());
        } catch (Throwable failure) {
            // An error too, such as a class that is missing: nobody else would end the call.
            stage = CompletableFuture.failedStage(failure);
        }
        if (stage == null) {
            stage = CompletableFuture.completedStage(null);
        }
        RequestSnapshot snapshot = asked.get();
        Consumer<FormAnswer> heard = answer -> then.accept(snapshot, answer);
        stage.whenComplete((answer, failure) -> {
            if (Thread.currentThread() == formThread) {
                try {
                    answered(call, answer, failure, heard);
                } catch (RuntimeException | Error lost) {
                    // The stage would keep it to itself. From another thread it is the toolkit that reports it.
                    formThread.getUncaughtExceptionHandler().uncaughtException(formThread, lost);
                }
            } else {
                Platform.runLater(() -> answered(call, answer, failure, heard));
            }
        });
    }

    /**
     * Runs something of the application's that belongs to a call. Another record it opens there is its way to take the
     * call in, and no reason to forget it.
     *
     * @param part what to run
     * @param <R>  the type of what it gives
     * @return what it gives
     */
    <R> R within(Supplier<R> part) {
        boolean before = within;
        within = true;
        try {
            return part.get();
        } finally {
            within = before;
        }
    }

    /** Returns whether something of the application's runs that belongs to a call. */
    boolean isWithin() {
        return within;
    }

    /** Lets the answer of the call that runs come to nothing, as when the form shows another record. */
    void forget() {
        end();
        onEnd.run();
    }

    private void end() {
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
        end();
        try {
            then.accept(answer == null ? FormAnswer.failed("") : answer);
        } finally {
            onEnd.run();
        }
    }
}
