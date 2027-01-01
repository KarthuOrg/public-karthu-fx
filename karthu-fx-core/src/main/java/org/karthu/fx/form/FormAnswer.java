package org.karthu.fx.form;

/**
 * What an application answers a {@link Form} that asked it to save: {@link #done()}, the record is stored.
 *
 * <p>An application gives it as the result of the stage its {@linkplain Form#onSaveProperty() save handler} returns. An
 * answer holds no node and can be made on any thread.
 *
 * @since 1.1.0-RC3
 */
public final class FormAnswer {

    private static final FormAnswer DONE = new FormAnswer();

    private FormAnswer() {
    }

    /**
     * Returns the answer that it is done: what the form handed over is stored, and counts as the saved state from now
     * on.
     *
     * @return the answer
     */
    public static FormAnswer done() {
        return DONE;
    }
}
