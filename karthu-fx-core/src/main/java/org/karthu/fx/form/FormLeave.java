package org.karthu.fx.form;

import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.function.Supplier;

/**
 * The way out of a record: what the application wants to do next, and what becomes of the changes first. It decides
 * when the reader is asked, and whether their answer still counts once it is there.
 */
final class FormLeave {

    /** One wish to leave. The application may want the same twice, so a wish is told from another by itself. */
    private static final class Wish {

        private final Runnable next;
        /** What the reader said about their changes, null while nobody asked them. */
        private Choice choice;

        private Wish(Runnable next, Choice choice) {
            this.next = next;
            this.choice = choice;
        }
    }

    private final FormMode mode;
    private final FormRecord record;
    private final ApplicationCall call;
    private final FormFocus focus;
    private final Supplier<Choice> question;
    private final Runnable save;
    private final Runnable discard;
    /** The wish that counts, null while nobody wants to leave. */
    private Wish current;
    /** Whether the question shows. */
    private boolean asking;

    /**
     * Creates the way out of a form's records.
     *
     * @param mode     whether the reader saves what they changed
     * @param record   the record the form shows
     * @param call     what the application is asked for meanwhile
     * @param focus    knows the field the reader was in
     * @param question asks the reader
     * @param save     saves the record
     * @param discard  brings the saved state back
     */
    FormLeave(FormMode mode, FormRecord record, ApplicationCall call, FormFocus focus, Supplier<Choice> question,
              Runnable save, Runnable discard) {
        this.mode = mode;
        this.record = record;
        this.call = call;
        this.focus = focus;
        this.question = question;
        this.save = save;
        this.discard = discard;
    }

    /**
     * The application wants to leave the record. While the question shows that is not heard: the reader is about to say
     * what becomes of their changes, and where that leads is settled. While the record is being saved the last wish
     * counts, since the reader chose it after the others.
     *
     * @param next what the application does once nothing is lost by it
     */
    void leave(Runnable next) {
        want(new Wish(next, null));
    }

    /**
     * The reader gives their changes up and wants to go, as with the button that cancels a dialog: nobody asks them.
     * While the record is being saved this waits as well. What becomes of the record is the application's to say by
     * then, and the reader learns it.
     *
     * @param next what to do once the record is as it was saved last
     */
    void giveUp(Runnable next) {
        want(new Wish(next, Choice.DISCARD));
    }

    /**
     * The record was saved, and the reader is about to see the answer. Then this is next, unless they are on their way
     * elsewhere already, and with the changes they made meanwhile they are asked first.
     *
     * @param next what follows a save
     */
    void saved(Runnable next) {
        if (current == null) {
            current = new Wish(next, null);
        }
    }

    private void want(Wish wish) {
        if (asking) {
            return;
        }
        current = wish;
        if (!isSaving()) {
            decide(wish);
        }
    }

    /** Another record shows: whoever wanted to leave the one before has left it. */
    void forget() {
        current = null;
    }

    /**
     * The application answered, and the form shows what.
     *
     * @param asked  how the form was as it was asked, which tells whether the reader waited or went on where they are
     * @param answer what it answered
     */
    void answered(RequestSnapshot asked, FormAnswer answer) {
        Wish wish = current;
        if (wish == null || asking) {
            // While the question shows it is an action that answered: what becomes of the changes the reader is saying.
            return;
        }
        // Who cancels the save thought better of leaving, too, unless they give their changes up anyway.
        boolean cancelled = answer.isCancelled() && wish.choice != Choice.DISCARD;
        if (cancelled || wish.choice == Choice.SAVE && !answer.isDone()) {
            current = null;
            if (asked.isReaderWaiting()) {
                focus.giveBack();
            }
        } else {
            // Nothing is left to ask about, unless the reader typed on or the save they pressed themselves failed.
            decide(wish);
        }
    }

    private void decide(Wish wish) {
        if (!record.getState().isChanged() || !mode.offersSave()) {
            // Or there is a change, but nothing a reader could answer: they can neither save it nor take it back.
            go(wish);
            return;
        }
        Choice choice = wish.choice == Choice.DISCARD ? Choice.DISCARD : ask();
        if (current != wish) {
            // The application opened another record while the question showed: the answer is not about that one.
            return;
        }
        if (choice == Choice.SAVE) {
            save(wish);
        } else if (choice == Choice.DISCARD) {
            call.forget();
            discard.run();
            go(wish);
        } else {
            stay();
        }
    }

    private Choice ask() {
        asking = true;
        try {
            return question.get();
        } catch (RuntimeException | Error failure) {
            forget();
            throw failure;
        } finally {
            asking = false;
        }
    }

    private void save(Wish wish) {
        wish.choice = Choice.SAVE;
        if (!isSaving()) {
            // An action that still runs would keep the form from asking for anything else.
            call.forget();
            save.run();
        }
        if (current == wish && !isSaving()) {
            // Nobody was asked: a field is wrong, or the application saves nothing.
            stay();
        }
    }

    private void go(Wish wish) {
        current = null;
        wish.next.run();
    }

    private void stay() {
        current = null;
        focus.giveBack();
    }

    /** An action that runs holds nobody: what it answers is about a record the reader wants to leave. */
    private boolean isSaving() {
        return call.isRunning() && call.getRequest().stores();
    }
}
