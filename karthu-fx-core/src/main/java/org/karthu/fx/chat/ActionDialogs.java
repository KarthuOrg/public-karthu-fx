package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableSet;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;

import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Runs the host's {@linkplain ChatAction actions} that the reader chooses in a chat component, in a room's notice, its
 * settings or the list's context menu, and asks first for those that ask: {@link ChatAction.Confirm} with a
 * {@link CustomDialog} confirmation, <i>Cancel</i> the default and the confirming button a {@code danger-button} for a
 * destructive one, {@link ChatAction.AskName} with a custom dialog's name field, and {@link ChatAction.AskPersons} with
 * a {@link PersonsDialog}. The chat view keeps one, and the chat list one for the rooms' actions and one for <i>New
 * room</i>, whose dialog asks through {@link #askPersons(Window, Function)} too; a new question replaces one still
 * open.
 *
 * <p>An action is offered in an {@link ActionPlace}, as a {@linkplain #button button} or a {@linkplain #entry menu
 * entry}, and those of a place wait while the stage of one of their actions runs: the host is called once the reader
 * has answered, and not while the place waits, so a second click never calls it twice. The place comes back once the
 * stage completes, normally or failed, on whatever thread; at once when the host returns no stage or throws, whose
 * exception goes on to the caller.
 *
 * <p>A dialog opens with {@code show()}, so nothing waits for the answer, and only over a shown window. Elsewhere, as
 * in the tests, it is built without showing and answered through its controls, through {@link #dialog()}. A
 * dialog's buttons set its answer and close its window; a shown window hides before the button's action reaches it,
 * one never shown only hears the action, so whichever comes first answers the question, once.
 */
final class ActionDialogs {

    /** Where a room's actions are offered: its notice, its settings dialog, or its row's context menu in the list. */
    enum Place {
        NOTICE, SETTINGS, LIST
    }

    /**
     * A room's actions offered in one place, which wait together while the stage of one of them runs: the buttons of
     * its notice, the action buttons of its settings, both groups, or its entries in the list's context menu. It names
     * them and holds none: two are the same when they name the same room and place, so a notice or a dialog built anew
     * meanwhile waits too.
     *
     * @param room  the room the actions are offered for
     * @param place where they are offered
     */
    record ActionPlace(ChatRoom room, Place place) {
    }

    private final ChatModel model;
    /** The places with an action whose stage runs. */
    private final ObservableSet<ActionPlace> running = FXCollections.observableSet();
    /** The window of the question asked at the moment; null while none. */
    private Stage asked;

    ActionDialogs(ChatModel model) {
        this.model = model;
    }

    /**
     * A button of an action offered in a place of the chat view, with the action's text: it runs the action, asking
     * first over the window the owner gives at that moment, and is disabled while the connection is not there and
     * while the place waits. Its binding is weak: neither the model nor this holds on to the button.
     */
    Button button(ChatAction action, ActionPlace place, Supplier<Window> owner) {
        Button button = new Button(action.text());
        button.disableProperty().bind(model.connectedProperty().not().or(waiting(place)));
        button.setOnAction(event -> run(action, owner.get(), place));
        return button;
    }

    /**
     * A menu entry of an action offered in the chat list, with the action's text: it runs the action as a
     * {@linkplain #button button} does, and is disabled while the place waits, but not for the connection, since an
     * action in the list may be the reader's own.
     */
    MenuItem entry(ChatAction action, ActionPlace place, Supplier<Window> owner) {
        MenuItem entry = new MenuItem(action.text());
        entry.disableProperty().bind(waiting(place));
        entry.setOnAction(event -> run(action, owner.get(), place));
        return entry;
    }

    /**
     * Whether a place waits for the stage of one of its actions: true from the host's call until the stage completes.
     * The binding follows the places weakly: a control bound to it lives no longer for it.
     */
    private BooleanBinding waiting(ActionPlace place) {
        return Bindings.createBooleanBinding(() -> running.contains(place), running);
    }

    /**
     * Runs an action offered in a place, or asks first, in a dialog over the window, for an action that asks; no
     * dialog shows without a window. Nothing runs while the place waits.
     */
    private void run(ChatAction action, Window owner, ActionPlace place) {
        if (running.contains(place)) {
            return;
        }
        switch (action) {
            case ChatAction.Run run -> call(place, run.action());
            case ChatAction.Confirm confirm -> confirm(confirm, owner, place);
            case ChatAction.AskName askName -> askName(askName, owner, place);
            case ChatAction.AskPersons askPersons -> askPersons(askPersons, owner, place);
        }
    }

    /** The window of the question asked at the moment, null while none: the tests' seam, since they show no window. */
    Stage dialog() {
        return asked;
    }

    /**
     * Asks in a dialog of persons, in place of a question still open, and shows it only over a window: the question of
     * an {@link ChatAction.AskPersons}, and the chat list's <i>New room</i>. The dialog is built with what learns that
     * it ended, which forgets the question.
     */
    void askPersons(Window owner, Function<Runnable, PersonsDialog> dialog) {
        // The dialog ends before it hands the persons on: the stage is there by then.
        Stage[] stage = new Stage[1];
        stage[0] = dialog.apply(() -> forget(stage[0])).stage();
        replace(stage[0]);
        if (owner != null) {
            stage[0].show();
        }
    }

    /**
     * Calls the host for an action offered in a place, which waits until the stage completes; not while it waits
     * already.
     */
    private void call(ActionPlace place, Supplier<CompletionStage<?>> host) {
        if (!running.add(place)) {
            return;
        }
        CompletionStage<?> stage;
        try {
            stage = host.get();
        } catch (RuntimeException | Error thrown) {
            running.remove(place);
            throw thrown;
        }
        if (stage == null) {
            running.remove(place);
            return;
        }
        stage.whenComplete((result, thrown) -> ChatFx.onFxThread(() -> running.remove(place)));
    }

    private void confirm(ChatAction.Confirm action, Window owner, ActionPlace place) {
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
                call(place, action.action());
            }
        });
    }

    private void askName(ChatAction.AskName action, Window owner, ActionPlace place) {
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
                call(place, () -> action.action().apply(name.strip()));
            }
        });
    }

    private void askPersons(ChatAction.AskPersons action, Window owner, ActionPlace place) {
        ChatTexts texts = model.getTexts();
        askPersons(owner, ended -> new PersonsDialog(owner, "chat-ask-persons", action.text(), null,
                texts.getChoosePersonsText(), action.persons(), texts, action.text(),
                (name, persons) -> call(place, () -> action.action().apply(persons)), ended));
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
