package org.karthu.fx.form;

import java.util.Collections;
import java.util.LinkedHashMap;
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
 * <p>An answer never changes and only names the entries, so it can be made on any thread.
 *
 * @since 1.1.0-RC3
 */
public final class FormAnswer {

    private enum Outcome { DONE, FAILED, CANCELLED }

    private static final FormAnswer DONE = new FormAnswer(Outcome.DONE, "", Map.of());
    private static final FormAnswer CANCELLED = new FormAnswer(Outcome.CANCELLED, "", Map.of());

    private final Outcome outcome;
    private final String text;
    /** What is wrong with single entries, in the order the application named them. */
    private final Map<FormEntry<?>, String> messages;

    private FormAnswer(Outcome outcome, String text, Map<FormEntry<?>, String> messages) {
        this.outcome = outcome;
        this.text = text;
        this.messages = messages;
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
     * Returns the answer that it is done, with something to tell the reader.
     *
     * @param text a sentence, such as <i>The mail is on its way to anna@example.org.</i>; empty for nothing to tell
     * @return the answer
     * @throws NullPointerException when the text is null
     */
    public static FormAnswer done(String text) {
        return new FormAnswer(Outcome.DONE, Objects.requireNonNull(text, "text"), Map.of());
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
     * @param text a sentence that says why, such as <i>No server answers at this host and port.</i>; empty where
     *             {@linkplain #and(FormEntry, String) messages for entries} say it all. Without either the form says
     *             that something went wrong
     * @return the answer
     * @throws NullPointerException when the text is null
     */
    public static FormAnswer failed(String text) {
        return new FormAnswer(Outcome.FAILED, Objects.requireNonNull(text, "text"), Map.of());
    }

    /**
     * Returns the answer that it failed for what an entry holds.
     *
     * @param entry   the entry
     * @param message what is wrong with it, in words that follow the label, such as <i>is taken already</i>
     * @return the answer
     * @throws NullPointerException     when the entry or the message is null
     * @throws IllegalArgumentException when the message is blank
     */
    public static FormAnswer failed(FormEntry<?> entry, String message) {
        return failed("").and(entry, message);
    }

    /**
     * Returns this answer with what is wrong with one more entry. This answer stays as it is.
     *
     * @param entry   the entry; a message it has already is replaced
     * @param message what is wrong with it, in words that follow the label, such as <i>is taken already</i>
     * @return an answer that says both
     * @throws NullPointerException     when the entry or the message is null
     * @throws IllegalArgumentException when the message is blank
     * @throws IllegalStateException    when this answer does not say that it failed
     */
    public FormAnswer and(FormEntry<?> entry, String message) {
        Objects.requireNonNull(entry, "entry");
        requireFailure(Objects.requireNonNull(message, "message"));
        Map<FormEntry<?>, String> more = new LinkedHashMap<>(messages);
        more.put(entry, message);
        return new FormAnswer(Outcome.FAILED, text, Collections.unmodifiableMap(more));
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
     * @param text what there is to say
     * @return an answer that says both
     * @throws NullPointerException     when the text is null
     * @throws IllegalArgumentException when the text is blank
     * @throws IllegalStateException    when this answer does not say that it failed
     */
    public FormAnswer and(String text) {
        requireFailure(Objects.requireNonNull(text, "text"));
        return new FormAnswer(Outcome.FAILED, this.text.isBlank() ? text : this.text + "\n" + text, messages);
    }

    private void requireFailure(String words) {
        if (words.isBlank()) {
            throw new IllegalArgumentException("a message needs words");
        }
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

    /** Returns what there is to say about the whole, empty for nothing. */
    String getText() {
        return text;
    }

    /** Returns what is wrong with single entries, in the order the application named them. */
    Map<FormEntry<?>, String> getMessages() {
        return messages;
    }
}
