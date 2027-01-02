package org.karthu.fx.form;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.karthu.fx.theme.ThemeManager;
import org.karthu.fx.theme.scale.DialogWindow;

import java.util.Objects;

/**
 * A {@link Form} in a themed window of its own, such as <i>New user</i>: the same form an application would put into
 * its window, with <i>Cancel</i> in place of <i>Discard</i> and a main button that says what the dialog makes.
 *
 * <pre>{@code
 * form.openNew(() -> { });
 * FormDialog dialog = new FormDialog(window, "New user", form);
 * dialog.setSaveText("Create user");
 * if (dialog.showAndWait()) {
 *     showUsers();
 * }
 * }</pre>
 *
 * <p><b>Window.</b> It belongs to its owner, which waits until the dialog is closed, takes the owner's icons and opens
 * over its middle, with the cursor in the first field. By itself it is as large as the fields need, and never larger
 * than the screen; {@link #setPrefSize(double, double)} gives it another size, and the reader can resize it. The fields
 * scroll where they have not enough room.
 *
 * <p><b>Saving.</b> The main button asks the form's {@linkplain Form#onSaveProperty() save handler}, as Ctrl+S does in
 * any field. Once the record is saved the dialog closes. An error in a field or an answer that failed keeps it open,
 * with the reason at the field or above the buttons. For a {@linkplain Form#openNew(Runnable) new record} the button is
 * never grey: pressed too early it says what is missing. Enter does nothing, as in every form.
 *
 * <p><b>Closing.</b> <i>Cancel</i> closes the dialog at once and gives up what was typed. Escape and the window's close
 * button ask first when something was typed, with the form's {@linkplain Form#leaveQuestionProperty() question}, in
 * which <i>Save</i> has the text of the main button. Escape first closes an open help, list or calendar. While the
 * record is being saved each of them waits for the answer, so that the application and the reader know whether it was
 * stored: a save handler has to come to an end.
 *
 * <p><b>Without saving.</b> While the form is {@linkplain Form#readOnlyProperty() read-only}, one button stands in
 * place of the two, <i>Close</i>, and every way to close does so at once. A form
 * {@linkplain Form#footerVisibleProperty() without its footer}, whose changes apply as the reader makes them, has no
 * button in the dialog either: Escape and the window's close button close it, and the field the reader is in applies
 * first. It stays open while values apply, and {@link #isSaved()} says whether one did.
 *
 * <p><b>In tests.</b> The window is built, themed and not shown. {@link #getStage()} gives its scene, where a test can
 * type and press the buttons, and {@link #isSaved()} what came of it.
 *
 * <p>The dialog takes the form out of the place it stood in, and its footer stays one of a dialog: an application that
 * shows a form in its window too builds a second one, by the same method. A form has one dialog, which can be shown
 * again and again, after another record was opened in the form.
 *
 * <p>The content of the window has the style class {@code form-dialog}, its <i>Cancel</i> or <i>Close</i> button
 * {@code form-cancel} in place of {@code form-discard}; everything else is the {@link Form}'s.
 *
 * <p>The dialog is created and used on the JavaFX Application Thread.
 *
 * @since 1.1.0-RC3
 */
public final class FormDialog {

    private static final KeyCombination CLOSE = new KeyCodeCombination(KeyCode.ESCAPE);
    /** Room for a field and the buttons below it. */
    private static final double MIN_WIDTH = 400;
    private static final double MIN_HEIGHT = 240;

    private final Form form;
    private final Stage stage;
    private final DialogWindow sizes;
    private final StringProperty title = new SimpleStringProperty(this, "title");
    private final StringProperty saveText = new SimpleStringProperty(this, "saveText");
    private Runnable closer;
    /** Whether the record was saved since the dialog was shown. */
    private boolean saved;

    /**
     * Creates the dialog of a form, its window built and not shown.
     *
     * @param owner the window the dialog belongs to, null for none
     * @param title the window's title, which says what the record is
     * @param form  the form, in which the application opens a record before it shows the dialog
     * @throws NullPointerException  when the title or the form is null
     * @throws IllegalStateException when the form stands in a dialog already, which a second one would leave empty. The
     *                               first can be shown again after another record was opened
     */
    public FormDialog(Window owner, String title, Form form) {
        this.title.set(Objects.requireNonNull(title, "title"));
        this.form = Objects.requireNonNull(form, "form");
        if (form.isInDialog()) {
            throw new IllegalStateException(
                    "the form stands in a dialog already, which can be shown again after another record was opened");
        }
        stage = DialogWindow.create(owner, Modality.WINDOW_MODAL);
        closer = stage::close;
        stage.titleProperty().bind(this.title);

        StackPane root = new StackPane(form);
        root.getStyleClass().add("form-dialog");
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        stage.setScene(scene);
        sizes = DialogWindow.manage(stage, MIN_WIDTH, MIN_HEIGHT, 0, 0);
        form.standIn(this);

        stage.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> {
            saved = false;
            form.requestFocus();
        });
        stage.addEventHandler(WindowEvent.WINDOW_CLOSE_REQUEST, event -> {
            event.consume();
            form.leave(this::close);
        });
        // A handler of the scene, so that whatever is open in the form has used the key up by then.
        scene.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (CLOSE.match(event)) {
                event.consume();
                form.leave(this::close);
            }
        });
    }

    /**
     * Shows the dialog and waits until it is closed.
     *
     * @return whether the record was saved, as {@link #isSaved()} says
     */
    public boolean showAndWait() {
        stage.showAndWait();
        return saved;
    }

    /**
     * Shows the dialog without waiting. {@link #isSaved()} says what came of it once the window is hidden, as in
     * {@code dialog.getStage().setOnHidden(event -> ...)}.
     */
    public void show() {
        stage.show();
    }

    /** Closes the window, whatever stands in the form. */
    void close() {
        closer.run();
    }

    /** The form's record was saved. */
    void saved() {
        saved = true;
    }

    /**
     * Returns whether the record was saved since the dialog was shown last. Once saved it stays so, also when the
     * reader typed on meanwhile and then gave that up. In a form whose changes apply at once it says whether any value
     * did.
     *
     * @return true when the application took the record, or a value of it
     */
    public boolean isSaved() {
        return saved;
    }

    /**
     * Returns the form.
     *
     * @return the form of the dialog
     */
    public Form getForm() {
        return form;
    }

    /**
     * Returns the dialog's window, built and themed before it shows.
     *
     * @return the window
     */
    public Stage getStage() {
        return stage;
    }

    /**
     * Sets the size the window opens with, its frame included, in place of the one the fields need. At another
     * {@linkplain org.karthu.fx.theme.InterfaceScale scale of the interface} it opens as much larger or smaller, and
     * never larger than the screen.
     *
     * @param width  the width at 100 %
     * @param height the height at 100 %
     */
    public void setPrefSize(double width, double height) {
        sizes.setPrefSize(width, height);
    }

    /**
     * The window's title.
     *
     * @return the title property
     */
    public StringProperty titleProperty() {
        return title;
    }

    /**
     * Returns the window's title.
     *
     * @return the title
     */
    public String getTitle() {
        return title.get();
    }

    /**
     * Sets the window's title.
     *
     * @param title the title
     */
    public void setTitle(String title) {
        this.title.set(title);
    }

    /**
     * The text of the main button, such as <i>Create user</i>, which the question before closing uses too (default
     * null: the {@linkplain FormTexts#saveTextProperty() text} the form has in a window).
     *
     * @return the save text property
     */
    public StringProperty saveTextProperty() {
        return saveText;
    }

    /**
     * Returns the text of the main button.
     *
     * @return the text, or null for the form's own
     */
    public String getSaveText() {
        return saveText.get();
    }

    /**
     * Sets the text of the main button.
     *
     * @param text the text, or null for the form's own
     */
    public void setSaveText(String text) {
        saveText.set(text);
    }

    /** Sets what closes the window, for a test, whose window never shows. */
    void setCloser(Runnable closer) {
        this.closer = closer;
    }
}
