package org.karthu.fx.dialog;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.dialog.CustomDialog.DefaultButton;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.dialog.CustomDialog.DialogType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The confirmation of {@link CustomDialog} through its builder and the window it builds: made on the JavaFX
 * Application Thread, as a window has to be, its buttons fired and keys pressed as the platform sends them, never
 * shown.
 */
class CustomDialogTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @Test
    @DisplayName("with Cancel the default, Cancel has the focus and the accent, and Enter cancels: Enter never"
            + " deletes")
    void cancelDefault() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog dialog = deleteConfirmation(DefaultButton.CANCEL);
            Scene scene = scene(dialog);

            assertEquals(List.of("Cancel", "Delete"), texts(buttons(scene)));
            Button cancel = button(scene, "Cancel");
            assertSame(cancel, scene.getFocusOwner(), "the default button has the focus");
            assertTrue(cancel.isDefaultButton());
            assertFalse(button(scene, "Delete").isDefaultButton());
            assertTrue(cancel.getStyleClass().contains("primary-button"), "the default button looks it");
            assertFalse(button(scene, "Delete").getStyleClass().contains("primary-button"),
                    "Delete looks like the default");

            pressAndRelease(scene, KeyCode.ENTER);

            assertEquals(DialogResult.NO, dialog.getResult(), "Enter cancelled");
        });
    }

    @Test
    @DisplayName("with Confirm the default, Delete has the focus and the accent, and Enter confirms")
    void confirmDefault() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog dialog = deleteConfirmation(DefaultButton.CONFIRM);
            Scene scene = scene(dialog);

            Button delete = button(scene, "Delete");
            assertSame(delete, scene.getFocusOwner(), "the default button has the focus");
            assertTrue(delete.isDefaultButton());
            assertFalse(button(scene, "Cancel").isDefaultButton());
            assertTrue(delete.getStyleClass().contains("primary-button"), "the default button looks it");
            assertFalse(button(scene, "Cancel").getStyleClass().contains("primary-button"));

            pressAndRelease(scene, KeyCode.ENTER);

            assertEquals(DialogResult.YES, dialog.getResult(), "Enter confirmed");
        });
    }

    @Test
    @DisplayName("Escape cancels, even with Confirm the default")
    void escapeCancels() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog dialog = deleteConfirmation(DefaultButton.CONFIRM);
            Scene scene = scene(dialog);

            assertTrue(button(scene, "Cancel").isCancelButton());

            pressAndRelease(scene, KeyCode.ESCAPE);

            assertEquals(DialogResult.NO, dialog.getResult(), "Escape pressed Cancel");
        });
    }

    @Test
    @DisplayName("the window's close button cancels, also in a dialog opened again after a confirmation")
    void closeButtonCancels() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog dialog = deleteConfirmation(DefaultButton.CONFIRM);
            Scene scene = scene(dialog);
            assertEquals(DialogResult.CANCEL, dialog.getResult(), "nothing chosen yet");

            button(scene, "Delete").fire();
            assertEquals(DialogResult.YES, dialog.getResult(), "the first time the user confirmed");

            Stage window = dialog.getStage();
            window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST));

            assertEquals(DialogResult.CANCEL, dialog.getResult(), "the second time they closed the window");
        });
    }

    /**
     * Run off the JavaFX Application Thread, where a window cannot be made: the arguments are checked before.
     */
    @Test
    @DisplayName("the confirmation with own buttons needs both texts and the default button, before it opens")
    void confirmNeedsTextsAndDefault() {
        assertThrows(NullPointerException.class, () -> CustomDialog.confirm(
                null, "Delete message", "Delete this message for everyone?", null, "Cancel", DefaultButton.CANCEL));
        assertThrows(NullPointerException.class, () -> CustomDialog.confirm(
                null, "Delete message", "Delete this message for everyone?", "Delete", null, DefaultButton.CANCEL));
        assertThrows(NullPointerException.class, () -> CustomDialog.confirm(
                null, "Delete message", "Delete this message for everyone?", "Delete", "Cancel", null));
        assertThrows(NullPointerException.class,
                () -> new CustomDialog.Builder(DialogType.CONFIRMATION).defaultButton(null));
    }

    @Test
    @DisplayName("a confirmation without a chosen default keeps Yes and No, no default button and no Escape")
    void existingConfirmationUnchanged() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog dialog = new CustomDialog.Builder(DialogType.CONFIRMATION)
                    .title("Delete")
                    .headerText("Delete the job?")
                    .build();
            Scene scene = scene(dialog);

            assertEquals(List.of("No", "Yes"), texts(buttons(scene)));
            for (Button button : buttons(scene)) {
                assertFalse(button.isDefaultButton(), button.getText());
                assertFalse(button.isCancelButton(), button.getText());
            }
        });
    }

    @Test
    @DisplayName("with a Cancel button beside the two, a question has three answers: Save, Discard and Keep editing")
    void threeAnswers() throws InterruptedException {
        onFxThread(() -> {
            assertEquals(List.of("Keep editing", "Discard", "Save"),
                    texts(buttons(scene(saveQuestion().build()))));

            for (Map.Entry<String, DialogResult> answer : Map.of("Keep editing", DialogResult.CANCEL,
                    "Discard", DialogResult.NO, "Save", DialogResult.YES).entrySet()) {
                CustomDialog dialog = saveQuestion().build();
                button(scene(dialog), answer.getKey()).fire();
                assertEquals(answer.getValue(), dialog.getResult(), answer.getKey());
            }
        });
    }

    @Test
    @DisplayName("with a Cancel button Escape and the window's close button cancel, whatever the default: no key"
            + " presses No")
    void escapeKeepsEditing() throws InterruptedException {
        onFxThread(() -> {
            List<CustomDialog.Builder> questions = List.of(saveQuestion(),
                    saveQuestion().defaultButton(DefaultButton.CONFIRM),
                    saveQuestion().defaultButton(DefaultButton.CANCEL));
            for (CustomDialog.Builder question : questions) {
                CustomDialog dialog = question.build();
                Scene scene = scene(dialog);
                // An answer before, to see that Escape and the close button give their own.
                button(scene, "Discard").fire();
                pressAndRelease(scene, KeyCode.ESCAPE);
                assertEquals(DialogResult.CANCEL, dialog.getResult(), "Escape");

                button(scene, "Discard").fire();
                dialog.getStage().fireEvent(new WindowEvent(dialog.getStage(), WindowEvent.WINDOW_CLOSE_REQUEST));
                assertEquals(DialogResult.CANCEL, dialog.getResult(), "the close button");
            }
        });
    }

    @Test
    @DisplayName("with a Cancel button Enter presses the default button, Save or Cancel, which alone has the accent")
    void enterPressesTheDefaultOfThree() throws InterruptedException {
        onFxThread(() -> {
            for (Map.Entry<DefaultButton, String> entry : Map.of(DefaultButton.CONFIRM, "Save",
                    DefaultButton.CANCEL, "Keep editing").entrySet()) {
                CustomDialog dialog = saveQuestion().defaultButton(entry.getKey()).build();
                Scene scene = scene(dialog);
                Button expected = button(scene, entry.getValue());

                assertSame(expected, scene.getFocusOwner(), "the default button has the focus");
                for (Button button : buttons(scene)) {
                    assertEquals(button == expected, button.isDefaultButton(), button.getText());
                    assertEquals(button == expected, button.getStyleClass().contains("primary-button"),
                            button.getText());
                }

                button(scene, "Discard").fire();
                pressAndRelease(scene, KeyCode.ENTER);
                assertEquals(entry.getKey() == DefaultButton.CONFIRM ? DialogResult.YES : DialogResult.CANCEL,
                        dialog.getResult());
            }
        });
    }

    @Test
    @DisplayName("the Cancel button says Cancel by default, and the other types of dialog take none")
    void cancelButtonOfAConfirmationAlone() throws InterruptedException {
        onFxThread(() -> {
            assertEquals(List.of("Cancel", "No", "Yes"), texts(buttons(scene(
                    new CustomDialog.Builder(DialogType.CONFIRMATION).cancelButton(true).build()))));
            assertEquals(List.of("OK"), texts(buttons(scene(
                    new CustomDialog.Builder(DialogType.INFORMATION).cancelButton(true).build()))));
            assertEquals(List.of("Cancel", "OK"), texts(buttons(scene(
                    new CustomDialog.Builder(DialogType.INPUT).cancelButton(true).build()))));
        });
    }

    @Test
    @DisplayName("an input dialog opened with show tells the text the user confirmed with OK or Enter, none after"
            + " Cancel")
    void inputValueAfterShow() throws InterruptedException {
        onFxThread(() -> {
            CustomDialog ok = nameInput();
            assertNull(ok.getInputValue(), "nothing confirmed yet");
            Scene okScene = scene(ok);
            inputField(okScene).setText("School");
            button(okScene, "OK").fire();
            assertEquals(DialogResult.OK, ok.getResult());
            assertEquals("School", ok.getInputValue());

            CustomDialog enter = nameInput();
            TextField field = inputField(scene(enter));
            field.setText("Family");
            field.fireEvent(new ActionEvent());
            assertEquals("Family", enter.getInputValue());

            CustomDialog cancel = nameInput();
            Scene cancelScene = scene(cancel);
            inputField(cancelScene).setText("Hobbies");
            button(cancelScene, "Cancel").fire();
            assertEquals(DialogResult.CANCEL, cancel.getResult());
            assertNull(cancel.getInputValue());
        });
    }

    @Test
    @DisplayName("it is a modal window of its owner, with its icons, over its middle as it opens")
    void window() throws InterruptedException {
        onFxThread(() -> {
            Stage owner = new Stage();
            owner.getIcons().add(new WritableImage(16, 16));
            owner.setX(100);
            owner.setY(50);
            owner.setWidth(800);
            owner.setHeight(600);
            Stage window = new CustomDialog.Builder(DialogType.INFORMATION).title("Stored").owner(owner)
                    .prefSize(400, 300).build().getStage();
            assertEquals("Stored", window.getTitle());
            assertSame(owner, window.getOwner());
            assertEquals(Modality.APPLICATION_MODAL, window.getModality());
            assertEquals(StageStyle.DECORATED, window.getStyle());
            assertTrue(window.isResizable());
            assertEquals(owner.getIcons(), window.getIcons());

            window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_SHOWN));
            assertEquals(300, window.getX());
            assertEquals(200, window.getY());

            assertNull(new CustomDialog.Builder(DialogType.INFORMATION).build().getStage().getOwner());
        });
    }

    /** What an application asks before a record with changes closes: to go on editing, or one of the two ways out. */
    private static CustomDialog.Builder saveQuestion() {
        return new CustomDialog.Builder(DialogType.CONFIRMATION)
                .title("Unsaved changes")
                .headerText("Save the changes?")
                .yesButtonText("Save")
                .noButtonText("Discard")
                .cancelButtonText("Keep editing")
                .cancelButton(true);
    }

    /** An input dialog that asks for a folder's name, opened with show, as a component opens it. */
    private static CustomDialog nameInput() {
        return new CustomDialog.Builder(DialogType.INPUT)
                .title("New folder")
                .headerText("Name of the folder")
                .build();
    }

    private static TextField inputField(Scene scene) {
        return (TextField) scene.getRoot().lookup(".custom-dialog-input");
    }

    /**
     * The confirmation the chat asks before it deletes a message, with the given default button.
     */
    private static CustomDialog deleteConfirmation(DefaultButton defaultButton) {
        return new CustomDialog.Builder(DialogType.CONFIRMATION)
                .title("Delete message")
                .headerText("Delete this message for everyone?")
                .yesButtonText("Delete")
                .noButtonText("Cancel")
                .defaultButton(defaultButton)
                .build();
    }

    /**
     * The dialog's scene, styled and laid out as it would be when shown, which gives its buttons their skins.
     */
    private static Scene scene(CustomDialog dialog) {
        Scene scene = dialog.getStage().getScene();
        Parent root = scene.getRoot();
        root.applyCss();
        root.autosize();
        root.layout();
        return scene;
    }

    /**
     * The dialog's buttons, from left to right.
     */
    private static List<Button> buttons(Scene scene) {
        return scene.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(Button.class::cast)
                .toList();
    }

    private static List<String> texts(List<Button> buttons) {
        return buttons.stream().map(Button::getText).toList();
    }

    private static Button button(Scene scene, String text) {
        return buttons(scene).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button " + text));
    }

    /**
     * A key pressed and released as the platform sends it: to the scene's focus owner, or to the scene's root when
     * nothing has the focus.
     */
    private static void pressAndRelease(Scene scene, KeyCode code) {
        Node target = scene.getFocusOwner() != null ? scene.getFocusOwner() : scene.getRoot();
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }

    /**
     * Runs an action on the JavaFX Application Thread, where a window has to be made even when it is never shown, and
     * waits for it.
     */
    private static void onFxThread(Runnable action) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable thrown) {
                failure.set(thrown);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run the action");
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
