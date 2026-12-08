package org.karthu.fx.settings;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    @DisplayName("a resource bundle resolves a title key, and a text it does not hold is shown as it is")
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

    @Test
    @DisplayName("Apply applies, and OK without a further change does not apply again")
    void applyThenOkAppliesOnce() throws Exception {
        assertEquals(1, onFxThread(() -> {
            AtomicInteger applied = new AtomicInteger();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model(null, SettingEntry.ofString("name", "Name", "Ada")))
                    .onApply(applied::incrementAndGet)
                    .build();

            textField(dialog).setText("Grace");
            button(dialog, "Apply").fire();
            assertEquals(1, applied.get(), "Apply applies the change");
            assertTrue(button(dialog, "Apply").isDisabled(), "nothing left to apply");
            button(dialog, "OK").fire();
            return applied.get();
        }));
    }

    @Test
    @DisplayName("Cancel after Apply puts back the applied value, not the one the dialog opened with")
    void cancelAfterApplyKeepsApplied() throws Exception {
        onFxThread(() -> {
            SettingEntry<String> name = SettingEntry.ofString("name", "Name", "Ada");
            AtomicInteger applied = new AtomicInteger();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model(null, name))
                    .onApply(applied::incrementAndGet)
                    .build();
            TextField field = textField(dialog);

            field.setText("Grace");
            button(dialog, "Apply").fire();
            field.setText("Hedy");
            button(dialog, "Cancel").fire();

            assertEquals(1, applied.get(), "only Apply applied");
            assertEquals("Grace", name.getValue(), "Cancel puts back the applied value");
            assertEquals("Grace", field.getText());
            return null;
        });
    }

    @Test
    @DisplayName("closing the window does not apply and puts the values back, as Cancel does")
    void closingTheWindowDiscards() throws Exception {
        onFxThread(() -> {
            SettingEntry<String> name = SettingEntry.ofString("name", "Name", "Ada");
            AtomicInteger applied = new AtomicInteger();
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(model(null, name))
                    .onApply(applied::incrementAndGet)
                    .build();

            textField(dialog).setText("Grace");
            Stage window = (Stage) dialog.scene().getWindow();
            window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST));

            assertEquals(0, applied.get(), "closing does not apply");
            assertEquals("Ada", name.getValue(), "closing puts back the value the dialog opened with");
            return null;
        });
    }

    /**
     * One change of a control turns Apply on, and changing it back turns Apply off, for every kind of setting: the
     * dialog compares the entry's new value, not the one before the change.
     */
    @Test
    @DisplayName("the first change of any control turns Apply on, and changing it back turns Apply off")
    void everyControlTurnsApplyOnAndOff() throws Exception {
        onFxThread(() -> {
            LocalDate day = LocalDate.of(2026, 12, 8);
            List<SettingEntry<?>> entries = List.of(
                    SettingEntry.ofString("name", "Name", "Ada"),
                    SettingEntry.ofBoolean("compact", "Compact", false),
                    SettingEntry.ofInteger("size", "Size", 13, 8, 32, 1),
                    SettingEntry.ofChoice("density", "Density", "Compact", List.of("Compact", "Comfortable")),
                    SettingEntry.ofSecret("token", "Token", ""),
                    SettingEntry.ofDateTime("expiry", "Expiry", day));
            SettingsDialog dialog = new SettingsDialog.Builder()
                    .model(new SettingsModel(List.of(new SettingCategory("general", "General",
                            List.of(new SettingGroup("All", entries)), List.of())), null))
                    .build();
            Button apply = button(dialog, "Apply");

            TextField text = control(dialog, TextField.class);
            CheckBox check = control(dialog, CheckBox.class);
            @SuppressWarnings("unchecked")
            Spinner<Integer> spinner = control(dialog, Spinner.class);
            @SuppressWarnings("unchecked")
            ComboBox<String> combo = control(dialog, ComboBox.class);
            PasswordField secret = control(dialog, PasswordField.class);
            DatePicker date = control(dialog, DatePicker.class);

            List<Runnable[]> changes = List.of(
                    new Runnable[] {() -> text.setText("Grace"), () -> text.setText("Ada")},
                    new Runnable[] {() -> check.setSelected(true), () -> check.setSelected(false)},
                    new Runnable[] {() -> spinner.getValueFactory().setValue(14),
                            () -> spinner.getValueFactory().setValue(13)},
                    new Runnable[] {() -> combo.setValue("Comfortable"), () -> combo.setValue("Compact")},
                    new Runnable[] {() -> secret.setText("s3cret"), () -> secret.setText("")},
                    new Runnable[] {() -> date.setValue(day.plusDays(1)), () -> date.setValue(day)});
            List<String> kinds = List.of("text", "check box", "spinner", "combo box", "secret", "date");
            for (int i = 0; i < changes.size(); i++) {
                assertTrue(apply.isDisabled(), kinds.get(i) + ": nothing changed yet");
                changes.get(i)[0].run();
                assertFalse(apply.isDisabled(), kinds.get(i) + ": one change turns Apply on");
                changes.get(i)[1].run();
                assertTrue(apply.isDisabled(), kinds.get(i) + ": the value back turns Apply off");
            }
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

    /** The setting's control of exactly this class, from the grids of the category the dialog shows. */
    private static <T extends Node> T control(SettingsDialog dialog, Class<? super T> type) {
        // The split pane takes its items in as children through its skin, which applying the CSS makes.
        dialog.scene().getRoot().applyCss();
        ScrollPane scroll = (ScrollPane) dialog.scene().getRoot().lookup(".settings-scroll-pane");
        for (Node group : ((Parent) scroll.getContent()).getChildrenUnmodifiable()) {
            if (group instanceof GridPane grid) {
                for (Node node : grid.getChildren()) {
                    if (node.getClass() == type) {
                        @SuppressWarnings("unchecked")
                        T control = (T) node;
                        return control;
                    }
                }
            }
        }
        throw new AssertionError("no " + type.getSimpleName() + " among the settings");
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
