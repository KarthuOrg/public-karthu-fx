package org.karthu.fx.form;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What an application answers a {@link Form} that asked it to save the record or to run a {@link FormAction}: that it
 * is done, or that it failed and why. An application gives it as the result of the stage its handler returns.
 *
 * <pre>{@code
 * FormAnswer.done();
 * FormAnswer.done("The mail is on its way to anna@example.org.");
 * FormAnswer.failed("No server answers at this host and port.");
 * FormAnswer.failed(password, "was not accepted by the server");
 * FormAnswer.failed("The account was not created.").and(user, "is taken already").and(mail, "is unknown");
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

    private static final FormAnswer DONE = new FormAnswer(true, "", Map.of());

    private final boolean done;
    private final String text;
    /** What is wrong with single entries, in the order the application named them. */
    private final Map<FormEntry<?>, String> messages;

    private FormAnswer(boolean done, String text, Map<FormEntry<?>, String> messages) {
        this.done = done;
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
        return new FormAnswer(true, Objects.requireNonNull(text, "text"), Map.of());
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
        return new FormAnswer(false, Objects.requireNonNull(text, "text"), Map.of());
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
     * @throws IllegalStateException    when this answer says that it is done
     */
    public FormAnswer and(FormEntry<?> entry, String message) {
        Objects.requireNonNull(entry, "entry");
        if (Objects.requireNonNull(message, "message").isBlank()) {
            throw new IllegalArgumentException("a message needs words");
        }
        if (done) {
            throw new IllegalStateException("what is done has nothing wrong with an entry");
        }
        Map<FormEntry<?>, String> more = new LinkedHashMap<>(messages);
        more.put(entry, message);
        return new FormAnswer(false, text, Collections.unmodifiableMap(more));
    }

    /** Returns whether it is done. */
    boolean isDone() {
        return done;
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
