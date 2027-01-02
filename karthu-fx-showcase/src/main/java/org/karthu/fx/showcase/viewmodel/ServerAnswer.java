package org.karthu.fx.showcase.viewmodel;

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

    /** The name of the answer in the page's choice. */
    @Override
    public String toString() {
        return label;
    }
}
