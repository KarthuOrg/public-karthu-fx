package org.karthu.fx.settings;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.ListResourceBundle;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The settings dialog's window title and buttons, and when its buttons apply the values. The dialog's scene is built,
 * its window never shown.
 */
class SettingsDialogTest {

    private static final ResourceBundle GERMAN = new ListResourceBundle() {
        @Override
        protected Object[][] getContents() {
            return new Object[][] {
                    {"settings.dialog.title", "Einstellungen"},
                    {"settings.button.ok", "Übernehmen und schließen"},
                    {"settings.button.cancel", "Abbrechen"},
                    {"settings.button.apply", "Anwenden"}};
        }
    };

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
    }

    // --- Title ---

    @Test
    @DisplayName("without a resource bundle the title is shown as it is given")
    void titleWithoutBundleShownAsGiven() throws Exception {
        assertEquals("Chat settings", onFxThread(() -> title(dialog(null, "Chat settings"))));
    }

    @Test
    @DisplayName("with a resource bundle a title key is resolved, and a text the bundle does not hold is shown as it is")
    void titleThroughBundle() throws Exception {
        assertEquals("Einstellungen", onFxThread(() -> title(dialog(GERMAN, "settings.dialog.title"))));
        assertEquals("Chat settings", onFxThread(() -> title(dialog(GERMAN, "Chat settings"))));
    }

    @Test
    @DisplayName("without a title, or with a null or blank one, the window says Settings")
    void defaultTitle() throws Exception {
        List<String> titles = onFxThread(() -> {
            SettingsModel model = model(null, SettingEntry.ofString("name", "Name", "Ada"));
            List<String> shown = new ArrayList<>();
            shown.add(title(new SettingsDialog.Builder().model(model).build()));
            shown.add(title(new SettingsDialog.Builder().model(model).title(null).build()));
            shown.add(title(new SettingsDialog.Builder().model(model).title("  ").build()));
            return shown;
        });
        assertEquals(List.of("Settings", "Settings", "Settings"), titles);
    }

    // --- Buttons ---

    @Test
    @DisplayName("the buttons say OK, Cancel and Apply, or what the resource bundle holds for their keys")
    void buttonTexts() throws Exception {
        assertEquals(List.of("OK", "Cancel", "Apply"), onFxThread(() -> buttonTexts(dialog(null, "Settings"))));
        assertEquals(List.of("OK", "Cancel", "Apply"),
                onFxThread(() -> buttonTexts(dialog(new ListResourceBundle() {
                    @Override
                    protected Object[][] getContents() {
                        return new Object[0][];
                    }
                }, "Settings"))));
        assertEquals(List.of("Übernehmen und schließen", "Abbrechen", "Anwenden"),
                onFxThread(() -> buttonTexts(dialog(GERMAN, "settings.dialog.title"))));
    }

    // --- Applying ---

    @Test
    @DisplayName("OK after a change applies the values exactly once, and the model holds them")
    void okWithChangeAppliesOnce() throws Exception {
        onFxThread(() -> {
            SettingEntry<String> name = SettingEntry.ofString("name", "Name", "Ada");
            SettingsModel model = model(null, name);
            List<Map<String, Object>> stored = new ArrayList<>();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model)
                    .onApply(() -> stored.add(model.snapshot()))
                    .build();

            textField(dialog).setText("Grace");
            button(dialog, "OK").fire();

            assertEquals(List.of(Map.of("name", "Grace")), stored, "OK applies the changed value once");
            assertEquals("Grace", name.getValue());
            return null;
        });
    }

    @Test
    @DisplayName("OK without a change does not apply")
    void okWithoutChangeDoesNotApply() throws Exception {
        assertEquals(0, onFxThread(() -> {
            AtomicInteger applied = new AtomicInteger();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model(null, SettingEntry.ofString("name", "Name", "Ada")))
                    .onApply(applied::incrementAndGet)
                    .build();

            button(dialog, "OK").fire();
            return applied.get();
        }));
    }

    @Test
    @DisplayName("Cancel after a change does not apply and puts the value back")
    void cancelDoesNotApply() throws Exception {
        onFxThread(() -> {
            SettingEntry<String> name = SettingEntry.ofString("name", "Name", "Ada");
            AtomicInteger applied = new AtomicInteger();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model(null, name))
                    .onApply(applied::incrementAndGet)
                    .build();

            textField(dialog).setText("Grace");
            button(dialog, "Cancel").fire();

            assertEquals(0, applied.get(), "Cancel does not apply");
            assertEquals("Ada", name.getValue(), "Cancel puts back the value the dialog opened with");
            return null;
        });
    }

    // --- Helpers ---

    private static SettingsDialog dialog(ResourceBundle bundle, String title) {
        return new SettingsDialog.Builder()
                .model(model(bundle, SettingEntry.ofString("name", "Name", "Ada")))
                .title(title)
                .build();
    }

    private static SettingsModel model(ResourceBundle bundle, SettingEntry<?> entry) {
        SettingCategory general = new SettingCategory("general", "General",
                List.of(new SettingGroup("Person", List.of(entry))), List.of());
        return new SettingsModel(List.of(general), bundle);
    }

    private static String title(SettingsDialog dialog) {
        return ((Stage) dialog.scene().getWindow()).getTitle();
    }

    /** The texts of OK, Cancel and Apply, in that order, as the button bar holds them. */
    private static List<String> buttonTexts(SettingsDialog dialog) {
        List<String> texts = new ArrayList<>();
        for (Node node : dialog.scene().getRoot().lookupAll(".settings-button")) {
            texts.add(((Button) node).getText());
        }
        return texts;
    }

    private static Button button(SettingsDialog dialog, String text) {
        for (Node node : dialog.scene().getRoot().lookupAll(".settings-button")) {
            Button button = (Button) node;
            if (button.getText().equals(text)) {
                return button;
            }
        }
        throw new AssertionError("no button " + text);
    }

    private static TextField textField(SettingsDialog dialog) {
        dialog.scene().getRoot().applyCss();
        for (Node node : dialog.scene().getRoot().lookupAll(".text-field")) {
            if (node.getClass() == TextField.class) {
                return (TextField) node;
            }
        }
        throw new AssertionError("no text field of a string entry");
    }

    /**
     * Runs the code on the JavaFX Application Thread, where a window has to be made even when it is never shown, and
     * waits for its result.
     */
    private static <T> T onFxThread(Callable<T> code) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(code.call());
            } catch (Exception | AssertionError failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.get(30, TimeUnit.SECONDS);
    }
}
