package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableSet;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;

import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/**
 * Runs the host's {@linkplain ChatAction actions} that the reader chooses in a chat component, in a room's notice, its
 * settings or the list's context menu, and asks first for those that ask: {@link ChatAction.Confirm} with a
 * {@link CustomDialog} confirmation, <i>Cancel</i> the default and the confirming button a {@code danger-button} for a
 * destructive one, {@link ChatAction.AskName} with a custom dialog's name field, and {@link ChatAction.AskPersons} with
 * a {@link PersonsDialog}. The chat view keeps one, and so does the chat list; a new question replaces one still open.
 *
 * <p>An action is chosen from a set of {@link Buttons}, which wait while the stage of one of their actions runs: the
 * host is called once the reader has answered, and not while the set waits, so a second click never calls it twice.
 * The set comes back once the stage completes, normally or failed, on whatever thread; at once when the host returns
 * no stage or throws, whose exception goes on to the caller.
 *
 * <p>A dialog opens with {@code show()}, so nothing waits for the answer, and only over a shown window. Elsewhere, as
 * in the tests, it is built without showing and answered through its controls, through {@link #dialog()}. A
 * dialog's buttons set its answer and close its window; a shown window hides before the button's action reaches it,
 * one never shown only hears the action, so whichever comes first answers the question, once.
 */
final class ActionDialogs {

    /**
     * A set of buttons an action is chosen from, which wait together while one of their actions runs: a room's notice,
     * the action buttons of its settings, or its actions in the list's context menu. Two sets are the same when they
     * name the same room and place.
     *
     * @param room  the room the actions are offered for
     * @param place where the buttons are, such as {@code notice}
     */
    record Buttons(ChatRoom room, String place) {
    }

    private final ChatModel model;
    /** The sets of buttons with an action whose stage runs. */
    private final ObservableSet<Buttons> running = FXCollections.observableSet();
    /** The window of the question asked at the moment; null while none. */
    private Stage asked;

    ActionDialogs(ChatModel model) {
        this.model = model;
    }

    /**
     * Whether a set of buttons waits for the stage of one of its actions: true from the host's call until the stage
     * completes. The binding follows the sets weakly: a button bound to it lives no longer for it.
     */
    BooleanBinding waiting(Buttons buttons) {
        return Bindings.createBooleanBinding(() -> running.contains(buttons), running);
    }

    /**
     * Runs an action chosen from a set of buttons, or asks first, in a dialog over the window, for an action that
     * asks; no dialog shows without a window. Nothing runs while the set waits.
     */
    void run(ChatAction action, Window owner, Buttons buttons) {
        if (running.contains(buttons)) {
            return;
        }
        switch (action) {
            case ChatAction.Run run -> call(buttons, run.action());
            case ChatAction.Confirm confirm -> confirm(confirm, owner, buttons);
            case ChatAction.AskName askName -> askName(askName, owner, buttons);
            case ChatAction.AskPersons askPersons -> askPersons(askPersons, owner, buttons);
        }
    }

    /** The window of the question asked at the moment, null while none: the tests' seam, since they show no window. */
    Stage dialog() {
        return asked;
    }

    /**
     * Calls the host for an action chosen from a set of buttons, which wait until the stage completes; not while they
     * wait already.
     */
    private void call(Buttons buttons, Supplier<CompletionStage<?>> host) {
        if (!running.add(buttons)) {
            return;
        }
        CompletionStage<?> stage;
        try {
            stage = host.get();
        } catch (RuntimeException | Error thrown) {
            running.remove(buttons);
            throw thrown;
        }
        if (stage == null) {
            running.remove(buttons);
            return;
        }
        stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> running.remove(buttons)));
    }

    private void confirm(ChatAction.Confirm action, Window owner, Buttons buttons) {
        ChatTexts texts = model.getTexts();
        CustomDialog dialog = new CustomDialog.Builder(DialogType.CONFIRMATION)
                .owner(owner)
                .title(action.text())
                .headerText(action.question())
                .yesButtonText(action.text())
                .noButtonText(texts.getCancelActionText())
                .defaultButton(DefaultButton.CANCEL)
                .build();
        if (action.destructive()) {
            // The confirming button is the one that does not cancel; Cancel stays the default, in the accent.
            for (Node node : dialog.getStage().getScene().getRoot().lookupAll(".custom-dialog-button")) {
                if (node instanceof Button button && !button.isCancelButton()) {
                    button.getStyleClass().add("danger-button");
                }
            }
        }
        ask(dialog.getStage(), owner, () -> {
            if (dialog.getResult() == DialogResult.YES) {
                call(buttons, action.action());
            }
        });
    }

    private void askName(ChatAction.AskName action, Window owner, Buttons buttons) {
        ChatTexts texts = model.getTexts();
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
                call(buttons, () -> action.action().apply(name.strip()));
            }
        });
    }

    private void askPersons(ChatAction.AskPersons action, Window owner, Buttons buttons) {
        ChatTexts texts = model.getTexts();
        // The dialog ends before it hands the persons on: the stage is there by then.
        Stage[] stage = new Stage[1];
        PersonsDialog dialog = new PersonsDialog(owner, "chat-ask-persons", action.text(), null,
                texts.getChoosePersonsText(), action.persons(), texts, action.text(),
                (name, persons) -> call(buttons, () -> action.action().apply(persons)), () -> forget(stage[0]));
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
