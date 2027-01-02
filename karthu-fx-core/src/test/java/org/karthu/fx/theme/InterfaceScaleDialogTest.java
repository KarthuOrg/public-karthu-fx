package org.karthu.fx.theme;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.ShortcutsDialog;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.settings.SettingCategory;
import org.karthu.fx.settings.SettingsDialog;
import org.karthu.fx.settings.SettingsModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;

/**
 * The library's dialogs at the scale of the interface, on a display: a dialog's window is as large as at 100 % times
 * the scale, whether the dialog gives it a size or its content does, and opens in the middle of its owner.
 */
class InterfaceScaleDialogTest {

    private static final double ROUNDING = 2;
    private static final String LONG =
            "The quick brown fox jumps over the lazy dog, and then it does it again. ".repeat(4);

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
        assertEquals(0, fromMiddle(normal), ROUNDING, "also where its least width makes it wider than its content");
        close(normal);
        assertEquals(400, width, "the dialog's least width");

        for (double scale : new double[]{2, 0.5, 1}) {
            run(() -> InterfaceScale.setScale(scale));
            Stage scaled = openInfo();

            assertSize(width, height, scale, scaled);
            assertEquals(0, fromMiddle(scaled), ROUNDING, "at " + scale);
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
            assertSize(420, 260, scale, stage);
            assertEquals(scaled(300, frameWidth(stage), scale), onFxThread(stage::getMinWidth), "at " + scale);
            assertEquals(scaled(150, frameHeight(stage), scale), onFxThread(stage::getMinHeight), "at " + scale);
            close(stage);
        }
    }

    @Test
    @DisplayName("one dialog sized by its content takes its size from it each time it opens, whatever scale it had")
    void sizedByItsContentAgain() {
        CustomDialog dialog = onFxThread(() -> dialog("The file was saved.", 0, 0));
        reopen(dialog, 1);
        double width = onFxThread(dialog.getStage()::getWidth);
        double height = onFxThread(dialog.getStage()::getHeight);

        for (double scale : new double[]{2, 0.5, 1}) {
            reopen(dialog, scale);
            assertSize(width, height, scale, dialog.getStage());
            assertEquals(0, fromMiddle(dialog.getStage()), ROUNDING, "in the middle of its owner, at " + scale);
        }
        close(dialog.getStage());
    }

    @Test
    @DisplayName("a dialog of a fixed size has the same content at every scale, with a window manager's frame too")
    void sameContentInAFixedSize() {
        CustomDialog dialog = onFxThread(() -> dialog(LONG, 420, 270));
        reopen(dialog, 1);
        Region content = (Region) onFxThread(() -> InterfaceScale.getRoot(dialog.getStage().getScene()));
        double width = onFxThread(content::getWidth);
        double height = onFxThread(content::getHeight);

        for (double scale : new double[]{0.75, 0.5, 2}) {
            reopen(dialog, scale);
            assertEquals(width, onFxThread(content::getWidth), ROUNDING / scale, "at " + scale);
            assertEquals(height, onFxThread(content::getHeight), ROUNDING / scale, "at " + scale);
            assertWhole(textOf(dialog.getStage()), "at " + scale);
        }
        close(dialog.getStage());
    }

    @Test
    @DisplayName("a dialog with a text wider than the screen opens on the screen at every scale: its text wraps and its"
            + " buttons show")
    void neverLargerThanTheScreen() {
        for (Window of : new Window[]{owner.stage(), null}) {
            CustomDialog dialog = onFxThread(() -> dialog(of, LONG.repeat(8), 0, 0));
            for (double scale : new double[]{1, 3, 0.5}) {
                reopen(dialog, scale);

                assertOnTheScreen(dialog.getStage(), "at " + scale);
                Node buttons = dialog.getStage().getScene().lookup(".custom-dialog-button-bar");
                Bounds shown = onFxThread(() -> ShownWindow.onScreen(buttons));
                assertTrue(onFxThread(() -> Screen.getPrimary().getVisualBounds()).contains(shown.getMinX(),
                        shown.getMinY(), shown.getWidth(), shown.getHeight()), "the buttons, at " + scale);
                if (scale <= 1) {
                    assertWhole(textOf(dialog.getStage()), "at " + scale);
                }
            }
            close(dialog.getStage());
        }
    }

    @Test
    @DisplayName("a dialog opens wholly on the screen also where its owner hangs over the edge")
    void ownerOverTheEdge() {
        run(() -> owner.stage().setX(-900));
        letLayOut();
        CustomDialog dialog = onFxThread(() -> dialog("The file was saved.", 0, 0));

        reopen(dialog, 1);

        assertOnTheScreen(dialog.getStage(), "at 1.0");
        close(dialog.getStage());
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 0.5})
    @DisplayName("JavaFX's own alert, which the application applied the theme to, opens as at 100 %, again and again")
    void alertOfJavaFx(double scale) {
        run(() -> InterfaceScale.setScale(scale));
        Alert alert = onFxThread(() -> new Alert(Alert.AlertType.INFORMATION, "The file was saved."));
        run(() -> {
            alert.initOwner(owner.stage());
            ThemeManager.apply(alert.getDialogPane().getScene());
        });

        for (int time = 0; time < 2; time++) {
            run(alert::show);
            letLayOut();
            assertEquals(1, onFxThread(() -> alert.getDialogPane().getLocalToSceneTransform().getMxx()));
            assertSame(alert.getDialogPane(), onFxThread(() -> alert.getDialogPane().getScene().getRoot()));
            run(alert::close);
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

            assertEquals(Math.min(scaled(900, frameWidth(stage), scale), screenWidth), onFxThread(stage::getWidth),
                    "at " + scale);
            assertEquals(Math.min(scaled(600, frameHeight(stage), scale), screenHeight), onFxThread(stage::getHeight),
                    "at " + scale);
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

        assertSize(width, height, 1.5, scaled);
        close(scaled);
    }

    private CustomDialog dialog(String text, double width, double height) {
        return dialog(owner.stage(), text, width, height);
    }

    private static CustomDialog dialog(Window owner, String text, double width, double height) {
        return new CustomDialog.Builder(CustomDialog.DialogType.INFORMATION).owner(owner).title("Saved")
                .headerText("Saved").contentText(text).prefSize(width, height).modality(Modality.NONE).build();
    }

    /** Opens one and the same dialog at a scale, closed before. */
    private static void reopen(CustomDialog dialog, double scale) {
        close(dialog.getStage());
        run(() -> InterfaceScale.setScale(scale));
        run(dialog::show);
        letLayOut();
    }

    /** A dialog's window is as large as at 100 % times the scale, but for its frame, which stays as it is. */
    private static void assertSize(double width, double height, double scale, Stage stage) {
        assertEquals(scaled(width, frameWidth(stage), scale), onFxThread(stage::getWidth), ROUNDING, "at " + scale);
        assertEquals(scaled(height, frameHeight(stage), scale), onFxThread(stage::getHeight), ROUNDING,
                "at " + scale);
    }

    private static double scaled(double size, double frame, double scale) {
        return (size - frame) * scale + frame;
    }

    /** What the window manager's frame adds to a window's scene, 0 on a display without one. */
    private static double frameWidth(Stage stage) {
        return onFxThread(() -> stage.getWidth() - stage.getScene().getWidth());
    }

    private static double frameHeight(Stage stage) {
        return onFxThread(() -> stage.getHeight() - stage.getScene().getHeight());
    }

    private static void assertOnTheScreen(Stage stage, String when) {
        Rectangle2D screen = onFxThread(() -> Screen.getPrimary().getVisualBounds());
        Rectangle2D shown = onFxThread(() -> new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(),
                stage.getHeight()));
        assertTrue(screen.contains(shown), shown + " " + when);
    }

    /** Every line of a label shows. */
    private static void assertWhole(Label label, String when) {
        assertEquals(onFxThread(() -> label.prefHeight(label.getWidth())), onFxThread(label::getHeight), 1, when);
    }

    private Stage openInfo() {
        return open("The file was saved.", 0);
    }

    private Stage openLong() {
        return open(LONG, 420);
    }

    private Stage open(String text, double width) {
        Stage stage = onFxThread(() -> {
            CustomDialog dialog = dialog(text, width, 0);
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
