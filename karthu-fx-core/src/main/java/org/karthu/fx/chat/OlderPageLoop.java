package org.karthu.fx.chat;

import javafx.application.Platform;

import java.util.concurrent.CompletionStage;
import java.util.function.BooleanSupplier;

/**
 * Older pages loaded one by one for whoever looks for something in them, the search through older messages or the
 * jump to a reply's original, through the view's {@link OlderMessages}, which loads one page at a time. After each
 * page, once what the host handed to the JavaFX thread with its answer has run, such as the page's messages, the
 * looker's step says whether to load the next. A loop that stops, or starts anew, lets a page that still loads arrive
 * without going on: each run is a token of its own, which a late answer no longer finds.
 */
final class OlderPageLoop {

    private final ChatView view;
    /** The run that loads, a token of its own; null while none does. */
    private Object running;

    OlderPageLoop(ChatView view) {
        this.view = view;
    }

    /**
     * Starts loading older pages, in place of a run before.
     *
     * @param afterPage what the looker does after each page: whether to load the next
     * @param noPage    what it does when no page can load: the room has nothing older, or the view no handler
     * @param failed    what it does when a page failed, which the row about older messages says too
     */
    void start(BooleanSupplier afterPage, Runnable noPage, Runnable failed) {
        Object run = new Object();
        running = run;
        load(run, afterPage, noPage, failed);
    }

    /** Stops the run that loads, if one does; a page the view loads already still arrives. */
    void stop() {
        running = null;
    }

    /** Whether a run loads. */
    boolean isRunning() {
        return running != null;
    }

    /** Has the view load the next page of older messages, or takes the one it loads already. */
    private void load(Object run, BooleanSupplier afterPage, Runnable noPage, Runnable failed) {
        CompletionStage<Void> page = view.olderMessages().load();
        if (page == null) {
            running = null;
            noPage.run();
            return;
        }
        page.whenComplete((done, failure) -> {
            if (run != running) {
                return;
            }
            if (failure != null) {
                running = null;
                failed.run();
                return;
            }
            Platform.runLater(() -> {
                if (run != running) {
                    return;
                }
                if (afterPage.getAsBoolean() && run == running) {
                    load(run, afterPage, noPage, failed);
                } else if (run == running) {
                    running = null;
                }
            });
        });
    }
}
