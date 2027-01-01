package org.karthu.fx.theme;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.ShortcutsDialog;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.settings.SettingCategory;
import org.karthu.fx.settings.SettingsDialog;
import org.karthu.fx.settings.SettingsModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;

/**
 * The library's dialogs at the scale of the interface, on a display: a dialog's window is as large as at 100 % times
 * the scale, whether the dialog gives it a size or its content does, and opens in the middle of its owner.
 */
class InterfaceScaleDialogTest {

    private static final double ROUNDING = 2;

    private ShownWindow owner;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @BeforeEach
    void showOwner() {
        owner = new ShownWindow(() -> new VBox(new Label("The window")), 400, 200, 1000, 600);
    }

    @AfterEach
    void closeOwner() {
        owner.close();
        run(InterfaceScale::reset);
    }

    @Test
    @DisplayName("a dialog sized by its content opens at the scale, whole and in the middle of its owner")
    void sizedByItsContent() {
        Stage normal = openInfo();
        double width = onFxThread(normal::getWidth);
        double height = onFxThread(normal::getHeight);
        double fromMiddle = fromMiddle(normal);
        close(normal);
        assertEquals(400, width, "the dialog's least width");

        for (double scale : new double[]{2, 0.5, 1}) {
            run(() -> InterfaceScale.setScale(scale));
            Stage scaled = openInfo();

            assertEquals(width * scale, onFxThread(scaled::getWidth), ROUNDING, "at " + scale);
            assertEquals(height * scale, onFxThread(scaled::getHeight), ROUNDING, "at " + scale);
            assertEquals(fromMiddle * scale, fromMiddle(scaled), ROUNDING, "at " + scale);
            close(scaled);
        }
    }

    @Test
    @DisplayName("at every step a text that wraps at 100 % has the same lines, and no label is cut")
    void sameLinesAtEveryStep() {
        Stage normal = openLong();
        double height = onFxThread(() -> textOf(normal).getHeight());
        double width = onFxThread(() -> textOf(normal).getWidth());
        close(normal);

        for (double scale : InterfaceScale.getSteps()) {
            run(() -> InterfaceScale.setScale(scale));
            Stage scaled = openLong();

            assertEquals(width, onFxThread(() -> textOf(scaled).getWidth()), ROUNDING, "at " + scale);
            assertEquals(0, fromMiddle(scaled), ROUNDING, "at " + scale);
            assertEquals(height, onFxThread(() -> textOf(scaled).getHeight()), "at " + scale);
            close(scaled);
        }
    }

    @Test
    @DisplayName("a dialog with sizes of its own opens at them times the scale, also one opened again after a change")
    void ownSizes() {
        CustomDialog dialog = onFxThread(() -> new CustomDialog.Builder(CustomDialog.DialogType.INFORMATION)
                .owner(owner.stage()).title("Sizes").headerText("Sizes")
                .minSize(300, 150).prefSize(420, 260).modality(Modality.NONE).build());

        for (double scale : new double[]{1, 2, 0.5, 1}) {
            run(() -> InterfaceScale.setScale(scale));
            run(dialog::show);
            letLayOut();

            Stage stage = dialog.getStage();
            assertEquals(420 * scale, onFxThread(stage::getWidth), "at " + scale);
            assertEquals(260 * scale, onFxThread(stage::getHeight), "at " + scale);
            assertEquals(300 * scale, onFxThread(stage::getMinWidth), "at " + scale);
            assertEquals(150 * scale, onFxThread(stage::getMinHeight), "at " + scale);
            close(stage);
        }
    }

    @Test
    @DisplayName("the settings dialog opens at its sizes times the scale, at most as large as the screen and on it")
    void settingsDialogOnTheScreen() {
        SettingsModel model = new SettingsModel(
                List.of(new SettingCategory("general", "General", List.of(), List.of())), null);
        double screenWidth = onFxThread(() -> Screen.getPrimary().getVisualBounds().getWidth());
        double screenHeight = onFxThread(() -> Screen.getPrimary().getVisualBounds().getHeight());

        for (double scale : new double[]{1.5, 3}) {
            run(() -> InterfaceScale.setScale(scale));
            Stage stage = openWaiting(() -> new SettingsDialog.Builder().owner(owner.stage()).model(model).build()
                    .showAndWait());

            assertEquals(Math.min(900 * scale, screenWidth), onFxThread(stage::getWidth), "at " + scale);
            assertEquals(Math.min(600 * scale, screenHeight), onFxThread(stage::getHeight), "at " + scale);
            assertTrue(onFxThread(stage::getX) >= 0 && onFxThread(stage::getY) >= 0, "its title bar is on the screen");
            assertTrue(onFxThread(() -> stage.getX() + stage.getWidth()) <= screenWidth
                    && onFxThread(() -> stage.getY() + stage.getHeight()) <= screenHeight, "and its buttons");
            close(stage);
        }
    }

    @Test
    @DisplayName("the shortcuts dialog opens at its sizes times the scale")
    void shortcutsDialog() {
        CommandRegistry registry = onFxThread(() -> new CommandRegistry(new Scene(new VBox())));
        Stage normal = openWaiting(() -> new ShortcutsDialog(owner.stage(), registry).showAndWait());
        double width = onFxThread(normal::getWidth);
        double height = onFxThread(normal::getHeight);
        close(normal);

        run(() -> InterfaceScale.setScale(1.5));
        Stage scaled = openWaiting(() -> new ShortcutsDialog(owner.stage(), registry).showAndWait());

        assertEquals(width * 1.5, onFxThread(scaled::getWidth));
        assertEquals(height * 1.5, onFxThread(scaled::getHeight));
        close(scaled);
    }

    private Stage openInfo() {
        return open("The file was saved.", 0);
    }

    private Stage openLong() {
        return open("The quick brown fox jumps over the lazy dog, and then it does it again. ".repeat(4).strip(), 420);
    }

    private Stage open(String text, double width) {
        Stage stage = onFxThread(() -> {
            CustomDialog dialog = new CustomDialog.Builder(CustomDialog.DialogType.INFORMATION)
                    .owner(owner.stage()).title("Saved").headerText("Saved").contentText(text).prefSize(width, 0)
                    .modality(Modality.NONE).build();
            dialog.show();
            return dialog.getStage();
        });
        letLayOut();
        return stage;
    }

    /** Opens a dialog that waits for its answer, and gives its window. */
    private static Stage openWaiting(Runnable dialog) {
        List<Window> before = onFxThread(() -> List.copyOf(Window.getWindows()));
        Platform.runLater(dialog);
        letLayOut();
        return onFxThread(() -> (Stage) Window.getWindows().filtered(window -> !before.contains(window)).getFirst());
    }

    private static Label textOf(Stage stage) {
        return (Label) stage.getScene().getRoot().lookup(".custom-dialog-content-text");
    }

    /** How far a dialog's middle is right of its owner's, which it is when its least width widens it as it opens. */
    private double fromMiddle(Stage dialog) {
        return onFxThread(() -> dialog.getX() + dialog.getWidth() / 2
                - owner.stage().getX() - owner.stage().getWidth() / 2);
    }

    private static void close(Stage stage) {
        run(stage::close);
        letLayOut();
    }

    private static void run(Runnable step) {
        onFxThread(() -> {
            step.run();
            return null;
        });
    }
}
