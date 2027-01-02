package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.FormAnswer;
import org.karthu.fx.form.FormEntry;

/**
 * What the pretended server of the form's page answers, so that a reader of the page sees each way an answer can go.
 */
public enum ServerAnswer {

    /** It does what it is asked for. */
    DONE("Done"),
    /** It does not take the password. */
    WRONG_PASSWORD("Wrong password"),
    /** There is no server. */
    NOBODY("Nobody answers");

    private final String label;

    ServerAnswer(String label) {
        this.label = label;
    }

    /**
     * Returns what the form of a connection shows of the answer: about the password at its field, and about everything
     * else above the buttons.
     *
     * @param secret the field with the password, or whatever stands for one
     * @param done   what there is to say once the server did it, empty for nothing
     */
    FormAnswer toForm(FormEntry<String> secret, String done) {
        return switch (this) {
            case DONE -> FormAnswer.done(done);
            case WRONG_PASSWORD -> FormAnswer.failed(secret, "was not accepted by the server");
            case NOBODY -> FormAnswer.failed("No server answers at this host and port.");
        };
    }

    /** The name of the answer in the page's choice. */
    @Override
    public String toString() {
        return label;
    }
}
