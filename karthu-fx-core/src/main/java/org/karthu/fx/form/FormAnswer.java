package org.karthu.fx.form;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What an application answers a {@link Form} that asked it to save the record or to run a {@link FormAction}: that it
 * is done, that it failed and why, or that the reader thought better of it. An application gives it as the result of
 * the stage its handler returns.
 *
 * <pre>{@code
 * FormAnswer.done();
 * FormAnswer.done("The mail is on its way to anna@example.org.");
 * FormAnswer.done().withValues(() -> number.setValue("4711"));
 * FormAnswer.failed("No server answers at this host and port.");
 * FormAnswer.failed(password, "was not accepted by the server");
 * FormAnswer.failed("The account was not created.").and(user, "is taken already").and(mail, "is unknown");
 * FormAnswer.cancelled();
 * }</pre>
 *
 * <p>A text about the whole record stands above the form's buttons. A message for an entry stands at its field, in
 * words that follow the label as those of a {@linkplain FormEntry#error(java.util.function.Function) rule} do, until
 * the field changes or the form asks again. Above the buttons the form lists the fields of such an answer, and it takes
 * the reader to the first one if they waited for the answer. Who went to another place meanwhile, or typed or chose
 * something, stays there. A message that cannot stand at its field, since the field does not show or was changed
 * while the application was asked, joins the text about the whole.
 *
 * <p>The texts may come from a server as they are. Where one is blank or null the form has words of its own,
 * {@linkplain FormTexts#notAcceptedTextProperty() at the field} or {@linkplain FormTexts#unexpectedTextProperty() about
 * the whole}, and everything else the answer says stands beside them.
 *
 * <p>An answer never changes and only names the entries, so it can be made on any thread.
 *
 * @since 1.1.0-RC3
 */
public final class FormAnswer {

    private enum Outcome { DONE, FAILED, CANCELLED }

    private static final FormAnswer DONE = new FormAnswer(Outcome.DONE, List.of(), Map.of(), null);
    private static final FormAnswer CANCELLED = new FormAnswer(Outcome.CANCELLED, List.of(), Map.of(), null);

    private final Outcome outcome;
    /** What there is to say about the whole, one thing to a line, blank for one without words. */
    private final List<String> texts;
    /** What is wrong with single entries, in the order the application named them, blank for one without words. */
    private final Map<FormEntry<?>, String> messages;
    /** Sets what is saved besides what the form handed over, null for nothing. */
    private final Runnable values;

    private FormAnswer(Outcome outcome, List<String> texts, Map<FormEntry<?>, String> messages, Runnable values) {
        this.outcome = outcome;
        this.texts = texts;
        this.messages = messages;
        this.values = values;
    }

    /**
     * Returns the answer that it is done. After <i>Save</i>, what the form handed over is stored and counts as the
     * saved state from now on, which the form's status says.
     *
     * @return the answer
     */
    public static FormAnswer done() {
        return DONE;
    }

    /**
     * Returns the answer that it is done, with something to tell the reader. After <i>Save</i> in a {@link FormDialog}
     * nobody sees it, since the dialog closes: the window behind it has to say so.
     *
     * @param text a sentence, such as <i>The mail is on its way to anna@example.org.</i>; blank or null for nothing to
     *             tell
     * @return the answer
     */
    public static FormAnswer done(String text) {
        return new FormAnswer(Outcome.DONE, lines(text), Map.of(), null);
    }

    private static List<String> lines(String text) {
        return isBlank(text) ? List.of() : List.of(text);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /**
     * Returns this answer with values that are saved already, for what the application learnt as it stored the record:
     * the number a server gave it, a name in the server's spelling, a password that does not stay in the field once it
     * is stored. This answer stays as it is.
     *
     * <pre>{@code
     * return users.store(name.getValue(), password.getValue())
     *         .orTimeout(30, TimeUnit.SECONDS)
     *         .thenApply(stored -> FormAnswer.done().withValues(() -> {
     *             number.setValue(stored.number());
     *             password.setValue("");
     *         }));
     * }</pre>
     *
     * <p>The step runs on the form's thread, before the form takes what it holds as the saved state. What it sets is
     * no change of the reader's: the field counts as unchanged, shows no message because of it and, in a form without
     * a footer, does not apply. A field the reader changed since the form asked keeps what they typed, and that is a
     * change of the value set here. So take the values from what was stored and not from the fields. A step that throws
     * is logged, and the record is saved all the same. It does not run when the answer comes too late, since the form
     * shows another record by then.
     *
     * <p>The step is for the record that was saved. To show another one from here on, such as the next new one or the
     * same with everything the server has of it, it calls {@link Form#openNew(Runnable)} or
     * {@link Form#open(Runnable)}. Then that record shows as it was opened, and what the reader typed since the form
     * asked is gone.
     *
     * <p>An {@linkplain Form#addAction(String, java.util.function.Supplier, FormTab...) action} can set values this
     * way too, such as a key the server just renewed: they are saved, and everything else the reader changed stays a
     * change. What an action only proposes, and the reader still has to save, it sets on the form's thread by
     * {@link FormEntry#setValue(Object)} instead.
     *
     * @param values sets values of entries; it runs after what this answer sets already
     * @return an answer that sets them
     * @throws NullPointerException  when the step is null
     * @throws IllegalStateException when this answer does not say that it is done
     */
    public FormAnswer withValues(Runnable values) {
        Objects.requireNonNull(values, "values");
        if (outcome != Outcome.DONE) {
            throw new IllegalStateException("only what is done has values that are saved");
        }
        Runnable before = this.values;
        return new FormAnswer(outcome, texts, messages, before == null ? values : () -> {
            before.run();
            values.run();
        });
    }

    /**
     * Returns the answer that nothing happened, since the reader thought better of it, as when the handler asks for a
     * file or for a password and they close the dialog. They know, so the form says nothing. Changes stay changes, and
     * a reader who wanted to {@linkplain Form#leave(Runnable) leave} stays with the record.
     *
     * @return the answer
     */
    public static FormAnswer cancelled() {
        return CANCELLED;
    }

    /**
     * Returns the answer that it failed. After <i>Save</i>, the changes stay changes.
     *
     * @param text a sentence that says why, such as <i>No server answers at this host and port.</i>; blank or null
     *             where {@linkplain #and(FormEntry, String) messages for entries} say it all. Without either the form
     *             says that something went wrong
     * @return the answer
     */
    public static FormAnswer failed(String text) {
        return new FormAnswer(Outcome.FAILED, lines(text), Map.of(), null);
    }

    /**
     * Returns the answer that it failed for what an entry holds.
     *
     * @param entry   the entry
     * @param message what is wrong with it, in words that follow the label, such as <i>is taken already</i>; blank or
     *                null where nobody says, for which the form has words of its own
     * @return the answer
     * @throws NullPointerException when the entry is null
     */
    public static FormAnswer failed(FormEntry<?> entry, String message) {
        return failed("").and(entry, message);
    }

    /**
     * Returns this answer with what is wrong with one more entry. This answer stays as it is.
     *
     * @param entry   the entry; a message it has already is replaced
     * @param message what is wrong with it, in words that follow the label, such as <i>is taken already</i>; blank or
     *                null where nobody says, for which the form has words of its own
     * @return an answer that says both
     * @throws NullPointerException  when the entry is null
     * @throws IllegalStateException when this answer does not say that it failed
     */
    public FormAnswer and(FormEntry<?> entry, String message) {
        Objects.requireNonNull(entry, "entry");
        requireFailure();
        Map<FormEntry<?>, String> more = new LinkedHashMap<>(messages);
        more.put(entry, isBlank(message) ? "" : message);
        return new FormAnswer(Outcome.FAILED, texts, Collections.unmodifiableMap(more), null);
    }

    /**
     * Returns this answer with one more thing to say about the whole, on a line of its own. This answer stays as it is.
     * It is the place for what a server says about something the form has no field for:
     *
     * <pre>{@code
     * FormEntry<?> entry = entries.get(name);
     * answer = entry == null ? answer.and(name + ": " + message) : answer.and(entry, message);
     * }</pre>
     *
     * @param text what there is to say; blank or null where nobody says, for which the form has words of its own
     * @return an answer that says both
     * @throws IllegalStateException when this answer does not say that it failed
     */
    public FormAnswer and(String text) {
        requireFailure();
        List<String> more = new ArrayList<>(texts);
        more.add(isBlank(text) ? "" : text);
        return new FormAnswer(Outcome.FAILED, List.copyOf(more), messages, null);
    }

    private void requireFailure() {
        if (outcome != Outcome.FAILED) {
            throw new IllegalStateException("only what failed has something wrong");
        }
    }

    /** Returns whether it is done. */
    boolean isDone() {
        return outcome == Outcome.DONE;
    }

    /** Returns whether the reader thought better of it. */
    boolean isCancelled() {
        return outcome == Outcome.CANCELLED;
    }

    /** Returns what there is to say about the whole, each to stand on a line, an empty text for one without words. */
    List<String> getTexts() {
        return texts;
    }

    /** Returns what is wrong with single entries, in the order they were named, an empty text for one without words. */
    Map<FormEntry<?>, String> getMessages() {
        return messages;
    }

    /** Returns what sets values that are saved already, null for nothing. */
    Runnable getValues() {
        return values;
    }
}
