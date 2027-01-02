package org.karthu.fx.form;

import org.karthu.fx.dialog.CustomDialog;

/**
 * The standard {@link LeaveQuestion}: a confirmation with a third button. Applications reach it through
 * {@link LeaveQuestion#standard()}.
 *
 * <p>The dialog is built apart from showing it, so that a test sees its words and its keys without a window.
 */
final class StandardLeaveQuestion implements LeaveQuestion {

    /** The one instance: it holds no state, each request builds a new dialog. */
    static final StandardLeaveQuestion INSTANCE = new StandardLeaveQuestion();

    private StandardLeaveQuestion() {
    }

    @Override
    public Choice ask(Request request) {
        return choice(dialog(request).showAndWait());
    }

    /** Builds the dialog of a request, which is not shown yet. */
    static CustomDialog dialog(Request request) {
        return new CustomDialog.Builder(CustomDialog.DialogType.CONFIRMATION)
                .owner(request.owner())
                .title(request.title())
                .headerText(request.question())
                .contentText(request.text())
                .yesButtonText(request.saveText())
                .noButtonText(request.discardText())
                .cancelButtonText(request.keepEditingText())
                .cancelButton(true)
                .defaultButton(CustomDialog.DefaultButton.CONFIRM)
                .build();
    }

    /** Returns what a button of the dialog means. */
    static Choice choice(CustomDialog.DialogResult result) {
        return switch (result) {
            case YES -> Choice.SAVE;
            case NO -> Choice.DISCARD;
            default -> Choice.KEEP_EDITING;
        };
    }
}
