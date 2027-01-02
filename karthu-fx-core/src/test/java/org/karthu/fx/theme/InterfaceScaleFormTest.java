package org.karthu.fx.theme;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.control.PopupControl;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.karthu.fx.form.DateInput;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormDialog;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.FormInput;
import org.karthu.fx.form.FormSection;
import org.karthu.fx.form.SuggestionInput;
import org.karthu.fx.form.TextInput;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.theme.OnFxThread.run;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;
import static org.karthu.fx.theme.ShownWindow.onScreen;

/**
 * A form at the scale of the interface, on a display: what opens at a field, its help, its calendar and its
 * suggestions, stands beside the field and on the screen, and the form's dialog is as large as at 100 % times the scale.
 */
class InterfaceScaleFormTest {

    private static final double ROUNDING = 2;

    private ShownWindow window;

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
        // The display's own pointer, in the middle of the screen at first, would enter a popup that opens there.
        run(() -> new Robot().mouseMove(1, 1));
    }

    @AfterEach
    void closeWindow() {
        if (window != null) {
            window.close();
        }
        run(InterfaceScale::reset);
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 1.5, 2, 3, 0.5})
    @DisplayName("the help opens under its field, its text under the icon, and above the field where the screen ends")
    void help(double scale) {
        for (boolean low : new boolean[]{false, true}) {
            TextInput input = onFxThread(TextInput::new);
            FormField field = open(scale, input, low ? screen().getMaxY() - 70 * scale : 100);
            run(() -> field.setHelp("The name of the server, without `sftp://`."));
            letLayOut();

            Bounds help = openHelp(input);
            Bounds row = onFxThread(() -> onScreen(field));
            assertOnScreen(help);
            assertEquals(low ? row.getMinY() - 2 * scale : row.getMaxY() + 2 * scale,
                    low ? help.getMaxY() : help.getMinY(), ROUNDING, low ? "above" : "below");
            Node icon = onFxThread(() -> field.lookup(".form-field-help .ikonli-font-icon"));
            assertEquals(onFxThread(() -> onScreen(icon)).getMinX() - 8 * scale, help.getMinX(), ROUNDING);

            press(input, KeyCode.ESCAPE);
            assertTrue(popups().isEmpty(), "Escape closes the help");
            window.close();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3})
    @DisplayName("a help longer than the room beside its field ends with the screen, never covers the field and scrolls")
    void longHelp(double scale) {
        TextInput input = onFxThread(TextInput::new);
        FormField field = open(scale, input, 300);
        run(() -> field.setHelp("Another line of the help.\n\n".repeat(120)));
        letLayOut();

        Bounds help = openHelp(input);
        Bounds row = onFxThread(() -> onScreen(field));
        assertOnScreen(help);
        assertTrue(help.getMinY() >= row.getMaxY(), help + " beside " + row);
        assertTrue(screen().getMaxY() - help.getMaxY() <= ROUNDING + scale, "as high as there is room");
        ScrollPane text = onFxThread(() -> (ScrollPane) popups().getFirst().getSkin().getNode()
                .lookup(".form-help-scroll"));
        press(input, KeyCode.PAGE_DOWN);
        assertTrue(onFxThread(text::getVvalue) > 0, "Page Down scrolls it");
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 1.5, 2, 3})
    @DisplayName("the calendar lies on the screen with every day, beside its field where one side has the room")
    void calendar(double scale) {
        for (double place : new double[]{0.05, 0.45, 0.9}) {
            DateInput input = onFxThread(DateInput::new);
            run(() -> input.setDate(LocalDate.of(2027, 1, 31)));
            open(scale, input, screen().getMinY() + screen().getHeight() * place);

            run(input::requestFocus);
            run(() -> Event.fireEvent(input.getScene().getFocusOwner(),
                    new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, true, false)));
            letLayOut();

            Bounds calendar = shown();
            Bounds frame = onFxThread(() -> onScreen(input));
            assertOnScreen(calendar);
            double room = Math.max(screen().getMaxY() - frame.getMaxY(), frame.getMinY() - screen().getMinY());
            if (calendar.getHeight() <= room) {
                assertTrue(calendar.getMinY() >= frame.getMaxY() - ROUNDING
                        || calendar.getMaxY() <= frame.getMinY() + ROUNDING, calendar + " beside " + frame);
            }
            press(input, KeyCode.ESCAPE);
            window.close();
        }
    }

    @Test
    @DisplayName("suggestions of more rows than either side has room for end with the screen, scroll and leave the field"
            + " in sight")
    void suggestions() {
        for (double scale : new double[]{1, 2}) {
            SuggestionInput<String> input = onFxThread(SuggestionInput::new);
            run(() -> {
                input.getItems().setAll(IntStream.rangeClosed(1, 100).mapToObj(row -> "Row " + row).toList());
                input.setVisibleRowCount(80);
            });
            run(() -> InterfaceScale.setScale(scale));
            show(scale, input, screen().getHeight() * 0.4);

            run(input::requestFocus);
            press(input, KeyCode.DOWN);

            Bounds list = shown();
            Bounds frame = onFxThread(() -> onScreen(input));
            assertOnScreen(list);
            assertTrue(list.getMinY() >= frame.getMaxY() - ROUNDING, list + " under " + frame);
            press(input, KeyCode.ESCAPE);
            window.close();
        }
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(doubles = {1, 2, 3})
    @DisplayName("Page Down moves the suggestions by no more rows than show, so none is passed unseen")
    void pageOfSuggestions(double scale) {
        SuggestionInput<String> input = onFxThread(SuggestionInput::new);
        run(() -> {
            input.getItems().setAll(IntStream.rangeClosed(1, 100).mapToObj(row -> "Row " + row).toList());
            input.setVisibleRowCount(80);
        });
        run(() -> InterfaceScale.setScale(scale));
        show(scale, input, screen().getHeight() * 0.4);
        run(input::requestFocus);
        press(input, KeyCode.DOWN);
        press(input, KeyCode.HOME);

        ListView<?> list = onFxThread(() -> (ListView<?>) popups().getFirst().getSkin().getNode()
                .lookup(".list-view"));
        double row = onFxThread(() -> ((Region) list.lookup(".list-cell")).getHeight());
        press(input, KeyCode.PAGE_DOWN);

        int moved = onFxThread(() -> list.getSelectionModel().getSelectedIndex());
        assertTrue(moved > 1 && moved <= list.getHeight() / row, moved + " rows of " + list.getHeight() / row);
    }

    @Test
    @DisplayName("over a JavaFX dialog, which stays at 100 %, the calendar stands beside its field too")
    void overAWindowWithoutAScale() {
        run(() -> InterfaceScale.setScale(2));
        window = new ShownWindow(VBox::new, 300, 150, 600, 400);
        DateInput input = onFxThread(DateInput::new);
        Dialog<Void> dialog = onFxThread(() -> {
            Dialog<Void> created = new Dialog<>();
            created.initOwner(window.stage());
            created.initModality(Modality.NONE);
            created.getDialogPane().setContent(new VBox(input));
            created.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            ThemeManager.apply(created.getDialogPane().getScene());
            created.show();
            return created;
        });
        try {
            for (double place : new double[]{0.05, 0.85}) {
                run(() -> dialog.setY(screen().getMinY() + screen().getHeight() * place));
                letLayOut();
                run(input::requestFocus);
                run(() -> Event.fireEvent(input.getScene().getFocusOwner(),
                        new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, true, false)));
                letLayOut();

                Bounds calendar = shown();
                Bounds frame = onFxThread(() -> onScreen(input));
                assertOnScreen(calendar);
                assertTrue(calendar.getMinY() >= frame.getMaxY() - ROUNDING
                        || calendar.getMaxY() <= frame.getMinY() + ROUNDING, calendar + " beside " + frame);
                press(input, KeyCode.ESCAPE);
            }
        } finally {
            run(dialog::close);
        }
    }

    @Test
    @DisplayName("a change of the scale is no leaving: what the reader is typing applies once they leave the field, and"
            + " not before")
    void typingWhileTheScaleChanges() {
        TextInput port = onFxThread(TextInput::new);
        TextInput name = onFxThread(TextInput::new);
        List<String> applied = new ArrayList<>();
        run(() -> port.setValue("22"));
        window = new ShownWindow(() -> {
            Form form = new Form();
            form.setFooterVisible(false);
            form.setOnApplied(field -> applied.add(port.getValue()));
            FormSection section = form.addSection("Server");
            section.add("Port", 3, port);
            section.add("Name", 3, name);
            form.open(() -> port.setValue("22"));
            return form;
        }, 100, 100, 700, 400);
        run(port::requestFocus);
        run(() -> ((TextField) port.getScene().getFocusOwner()).setText("80"));

        for (double scale : new double[]{1.5, 2, 1, 0.5, 1}) {
            run(() -> InterfaceScale.setScale(scale));
            letLayOut();
            assertEquals(List.of(), applied, "at " + scale);
        }
        run(name::requestFocus);
        assertEquals(List.of("80"), applied);
    }

    @Test
    @DisplayName("a change of the scale leaves the form where the reader scrolled it")
    void placeWhileTheScaleChanges() {
        TextInput first = onFxThread(TextInput::new);
        window = new ShownWindow(() -> {
            Form form = new Form();
            FormSection section = form.addSection("Fields");
            section.add("Field 0", 6, first);
            for (int field = 1; field < 40; field++) {
                section.add("Field " + field, 6, new TextInput());
            }
            form.open(() -> { });
            return form;
        }, 100, 100, 700, 400);
        run(first::requestFocus);
        ScrollPane view = onFxThread(() -> (ScrollPane) first.getScene().getRoot().lookup(".form-scroll"));
        run(() -> view.setVvalue(1));
        letLayOut();

        for (double scale : new double[]{1.5, 1}) {
            run(() -> InterfaceScale.setScale(scale));
            letLayOut();
            assertTrue(onFxThread(view::getVvalue) > 0.5, view.getVvalue() + " at " + scale);
        }
    }

    @Test
    @DisplayName("a dialog the application or the user made larger than the screen opens no larger than that")
    void dialogLargerThanTheScreen() {
        window = new ShownWindow(VBox::new, 300, 150, 800, 500);
        for (boolean shownBefore : new boolean[]{false, true}) {
            FormDialog dialog = onFxThread(() -> {
                Form form = new Form();
                form.addSection("User").add("Name", 6, new TextInput());
                form.openNew(() -> { });
                FormDialog created = new FormDialog(window.stage(), "New user", form);
                created.setPrefSize(500, 320);
                return created;
            });
            if (shownBefore) {
                show(dialog);
            }
            run(() -> {
                dialog.getStage().setWidth(screen().getWidth() + 400);
                dialog.getStage().setHeight(screen().getHeight() + 300);
            });
            Rectangle2D shown = show(dialog);
            assertTrue(screen().contains(shown), shown + " on " + screen());
        }
    }

    @Test
    @DisplayName("the form's dialog opens at its size times the scale, in the middle of its owner, or at the size it is"
            + " given times the scale, and always on the screen")
    void dialog() {
        window = new ShownWindow(VBox::new, 300, 150, 1200, 700);
        for (boolean sized : new boolean[]{false, true}) {
            FormDialog dialog = onFxThread(() -> {
                Form form = new Form();
                FormSection section = form.addSection("User");
                section.add("Name", 6, new TextInput()).required();
                section.add("Mail", 6, new TextInput());
                form.openNew(() -> { });
                FormDialog created = new FormDialog(window.stage(), "New user", form);
                if (sized) {
                    created.setPrefSize(500, 320);
                }
                return created;
            });
            Rectangle2D normal = show(dialog);
            if (sized) {
                assertEquals(500, normal.getWidth());
                assertEquals(320, normal.getHeight());
            }
            for (double scale : new double[]{1.5, 2, 0.5, 1}) {
                run(() -> InterfaceScale.setScale(scale));
                Rectangle2D scaled = show(dialog);
                Stage stage = dialog.getStage();
                double frameWidth = onFxThread(() -> stage.getWidth() - stage.getScene().getWidth());
                double frameHeight = onFxThread(() -> stage.getHeight() - stage.getScene().getHeight());
                assertEquals((normal.getWidth() - frameWidth) * scale + frameWidth, scaled.getWidth(), ROUNDING,
                        "at " + scale);
                assertEquals((normal.getHeight() - frameHeight) * scale + frameHeight, scaled.getHeight(), ROUNDING,
                        "at " + scale);
                assertEquals(300 + 600, scaled.getMinX() + scaled.getWidth() / 2, ROUNDING + frameWidth, "at " + scale);
            }
            run(() -> InterfaceScale.setScale(3));
            assertTrue(screen().contains(show(dialog)), "larger than the screen it is as large as that");
            run(InterfaceScale::reset);
        }
    }

    // --- The steps of the tests --------------------------------------------------------------------------------------

    /** Shows a themed window at a scale with one field in it, whose row starts at a height of the screen. */
    private FormField open(double scale, FormInput<?> input, double y) {
        run(() -> InterfaceScale.setScale(scale));
        FormField field = onFxThread(() -> new FormField("Server", input));
        show(scale, field, y);
        return field;
    }

    private void show(double scale, Region content, double y) {
        window = new ShownWindow(() -> new VBox(content), 200, y, 260 * scale, 60 * scale);
    }

    /** Opens the help of a field by its key, and gives its place on the screen. */
    private static Bounds openHelp(Node input) {
        run(input::requestFocus);
        press(input, KeyCode.F1);
        return shown();
    }

    /** Shows a dialog, gives its place on the screen and hides it again. */
    private static Rectangle2D show(FormDialog dialog) {
        run(dialog::show);
        letLayOut();
        Stage stage = dialog.getStage();
        Rectangle2D shown = onFxThread(() ->
                new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight()));
        run(stage::hide);
        letLayOut();
        return shown;
    }

    private static List<PopupControl> popups() {
        return Window.getWindows().stream().filter(PopupControl.class::isInstance).map(PopupControl.class::cast)
                .toList();
    }

    /** Where the one open popup shows. */
    private static Bounds shown() {
        return onFxThread(() -> onScreen(popups().getFirst().getSkin().getNode()));
    }

    /** Presses a key in an input, where the focus is. */
    private static void press(Node input, KeyCode key) {
        run(() -> Event.fireEvent(input.getScene().getFocusOwner(),
                new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false)));
        letLayOut();
    }

    private static void assertOnScreen(Bounds shown) {
        Rectangle2D screen = screen();
        String at = shown + " on " + screen;
        assertTrue(shown.getMinX() >= screen.getMinX() - ROUNDING, at);
        assertTrue(shown.getMinY() >= screen.getMinY() - ROUNDING, at);
        assertTrue(shown.getMaxX() <= screen.getMaxX() + ROUNDING, at);
        assertTrue(shown.getMaxY() <= screen.getMaxY() + ROUNDING, at);
    }

    private static Rectangle2D screen() {
        return Screen.getPrimary().getVisualBounds();
    }
}
