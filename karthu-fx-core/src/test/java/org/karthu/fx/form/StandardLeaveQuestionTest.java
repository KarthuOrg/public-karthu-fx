package org.karthu.fx.form;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.dialog.CustomDialog.DialogResult;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javafx.application.Platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The dialog a form asks with before the reader leaves changes: its words and its keys, built and never shown.
 */
class StandardLeaveQuestionTest {

    private static final LeaveQuestion.Request REQUEST = new LeaveQuestion.Request("Unsaved changes",
            "Save the changes?", "Changed: Host", List.of("Host"), "Save", "Discard", "Keep editing", null);

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @Test
    @DisplayName("Enter saves, Escape keeps the reader editing, and no single key throws their work away")
    void keys() throws Exception {
        Scene scene = scene();
        List<Button> buttons = scene.getRoot().lookupAll(".custom-dialog-button").stream()
                .map(Button.class::cast).toList();
        assertEquals(List.of("Keep editing", "Discard", "Save"), buttons.stream().map(Button::getText).toList());
        assertEquals(List.of(false, false, true), buttons.stream().map(Button::isDefaultButton).toList());
        assertEquals(List.of(true, false, false), buttons.stream().map(Button::isCancelButton).toList());
    }

    @Test
    @DisplayName("it says what the form asked it to")
    void words() throws Exception {
        List<String> said = scene().getRoot().lookupAll(".label").stream()
                .map(label -> ((Label) label).getText()).toList();
        assertTrue(said.containsAll(List.of("Unsaved changes", "Save the changes?", "Changed: Host")), said::toString);
    }

    @Test
    @DisplayName("Yes saves, No discards, and a closed dialog keeps the reader editing")
    void choices() {
        assertEquals(Choice.SAVE, StandardLeaveQuestion.choice(DialogResult.YES));
        assertEquals(Choice.DISCARD, StandardLeaveQuestion.choice(DialogResult.NO));
        assertEquals(Choice.KEEP_EDITING, StandardLeaveQuestion.choice(DialogResult.CANCEL));
    }

    @Test
    @DisplayName("the changed fields of a request are its own, whatever becomes of the list it was made with")
    void changedFields() {
        List<String> labels = new ArrayList<>(List.of("Host"));
        LeaveQuestion.Request request = new LeaveQuestion.Request("", "", "", labels, "", "", "", null);
        labels.clear();
        assertEquals(List.of("Host"), request.changedFields());
        assertThrows(UnsupportedOperationException.class, () -> request.changedFields().clear());
    }

    /** The dialog's scene; a dialog is built on the JavaFX Application Thread, since it has a window. */
    private static Scene scene() throws ExecutionException, InterruptedException {
        CompletableFuture<Scene> scene = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                CustomDialog dialog = StandardLeaveQuestion.dialog(REQUEST);
                dialog.getStage().getScene().getRoot().applyCss();
                scene.complete(dialog.getStage().getScene());
            } catch (RuntimeException failure) {
                scene.completeExceptionally(failure);
            }
        });
        return scene.get();
    }
}
