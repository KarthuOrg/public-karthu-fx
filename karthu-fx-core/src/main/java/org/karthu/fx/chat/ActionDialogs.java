package org.karthu.fx.chat;

import javafx.event.ActionEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;

/**
 * Runs the host's {@linkplain ChatAction actions} that the reader chooses in the chat view, in the room's notice or in
 * the members section of its settings, and asks first for those that ask: {@link ChatAction.Confirm} with a
 * {@link CustomDialog} confirmation, <i>Cancel</i> the default, {@link ChatAction.AskName} with a custom dialog's name
 * field, and {@link ChatAction.AskPersons} with a {@link PersonsDialog}. The view keeps one; a new question replaces
 * one still open.
 *
 * <p>A dialog opens with {@code show()}, so nothing waits for the answer, and only over a shown window. Elsewhere, as
 * in the tests, it is built without showing and answered through its controls, through {@link #dialog()}. A
 * dialog's buttons set its answer and close its window; a shown window hides before the button's action reaches it,
 * one never shown only hears the action, so whichever comes first answers the question, once.
 */
final class ActionDialogs {

    private final ChatView view;
    /** The window of the question asked at the moment; null while none. */
    private Stage asked;

    ActionDialogs(ChatView view) {
        this.view = view;
    }

    /** Runs an action, or asks first, in a dialog over the window, for an action that asks; no dialog shows without. */
    void run(ChatAction action, Window owner) {
        switch (action) {
            case ChatAction.Run run -> run.action().run();
            case ChatAction.Confirm confirm -> confirm(confirm, owner);
            case ChatAction.AskName askName -> askName(askName, owner);
            case ChatAction.AskPersons askPersons -> askPersons(askPersons, owner);
        }
    }

    /** The window of the question asked at the moment, null while none: the tests' seam, since they show no window. */
    Stage dialog() {
        return asked;
    }

    private void confirm(ChatAction.Confirm action, Window owner) {
        ChatTexts texts = view.texts();
        CustomDialog dialog = new CustomDialog.Builder(DialogType.CONFIRMATION)
                .owner(owner)
                .title(action.text())
                .headerText(action.question())
                .yesButtonText(action.text())
                .noButtonText(texts.getCancelActionText())
                .defaultButton(DefaultButton.CANCEL)
                .build();
        ask(dialog.getStage(), owner, () -> {
            if (dialog.getResult() == DialogResult.YES) {
                action.action().run();
            }
        });
    }

    private void askName(ChatAction.AskName action, Window owner) {
        ChatTexts texts = view.texts();
        CustomDialog dialog = new CustomDialog.Builder(DialogType.INPUT)
                .owner(owner)
                .title(action.text())
                .headerText(texts.getNameText())
                .inputDefaultValue(action.name())
                .okButtonText(action.text())
                .cancelButtonText(texts.getCancelActionText())
                .build();
        ask(dialog.getStage(), owner, () -> {
            String name = dialog.getInputValue();
            if (dialog.getResult() == DialogResult.OK && name != null && !name.isBlank()) {
                action.action().accept(name.strip());
            }
        });
    }

    private void askPersons(ChatAction.AskPersons action, Window owner) {
        ChatTexts texts = view.texts();
        // The dialog ends before it hands the persons on: the stage is there by then.
        Stage[] stage = new Stage[1];
        PersonsDialog dialog = new PersonsDialog(owner, "chat-ask-persons", action.text(), null,
                texts.getChoosePersonsText(), action.persons(), texts, action.text(),
                (name, persons) -> action.action().accept(persons), () -> forget(stage[0]));
        stage[0] = dialog.stage();
        replace(stage[0]);
        if (owner != null) {
            stage[0].show();
        }
    }

    /**
     * Asks a custom dialog's question: the answer comes from whichever of the button's action and the window's hiding
     * reaches the window first, once.
     */
    private void ask(Stage stage, Window owner, Runnable answered) {
        Runnable once = () -> {
            if (asked == stage) {
                asked = null;
                answered.run();
            }
        };
        stage.addEventHandler(ActionEvent.ACTION, event -> once.run());
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> once.run());
        replace(stage);
        if (owner != null) {
            stage.show();
        }
    }

    /** Makes a dialog the question asked, closing one still open. */
    private void replace(Stage stage) {
        Stage before = asked;
        asked = stage;
        if (before != null) {
            before.close();
        }
    }

    private void forget(Stage stage) {
        if (asked == stage) {
            asked = null;
        }
    }
}
