package org.karthu.fx.form;

import javafx.stage.Window;

import java.util.List;

/**
 * Asks the reader of a {@link Form} what becomes of their changes before they leave them: the form hands it a
 * {@link Request} in {@link Form#leave(Runnable)} and does what the reader chose.
 *
 * <p>The {@linkplain #standard() standard question} is a dialog. An application replaces it to ask in its own way, and
 * a test replaces it with one that shows nothing and returns a prepared choice.
 *
 * @since 1.1.0-RC3
 */
@FunctionalInterface
public interface LeaveQuestion {

    /**
     * Asks the reader, usually in a modal dialog, and returns what they chose. Runs on the JavaFX Application Thread.
     *
     * @param request what to ask, in the form's words
     * @return the choice; null counts as {@link Choice#KEEP_EDITING}
     */
    Choice ask(Request request);

    /**
     * Returns the standard question: a {@link org.karthu.fx.dialog.CustomDialog} that is modal to the request's owner.
     * Enter saves. Escape and the window's close button keep the reader editing, so no single key throws their work
     * away.
     *
     * @return the standard question
     */
    static LeaveQuestion standard() {
        return StandardLeaveQuestion.INSTANCE;
    }

    /**
     * What becomes of the changes.
     *
     * @since 1.1.0-RC3
     */
    enum Choice {
        /** Save them and go on once the application took them. */
        SAVE,
        /** Take them back and go on. */
        DISCARD,
        /** Stay with them. */
        KEEP_EDITING
    }

    /**
     * What a form asks, in the words of its {@link FormTexts}.
     *
     * @param title           the title, such as <i>Unsaved changes</i>
     * @param question        the question, such as <i>Save the changes?</i>
     * @param text            what is changed and what becomes of it, in one line or more
     * @param changedFields   the labels of the changed fields in the order of the form, which the text names too: for a
     *                        question that words them itself or shows them one below the other
     * @param saveText        the text of the button that saves, the same as the form's own
     * @param discardText     the text of the button that takes the changes back, the same as the form's own
     * @param keepEditingText the text of the button that stays with them
     * @param owner           the window the form is in, or null when it is in none
     * @since 1.1.0-RC3
     */
    record Request(String title, String question, String text, List<String> changedFields, String saveText,
                   String discardText, String keepEditingText, Window owner) {

        /**
         * Creates what a form asks.
         *
         * @throws NullPointerException when the list of the changed fields or a label in it is null
         */
        public Request {
            changedFields = List.copyOf(changedFields);
        }
    }
}
