package org.karthu.fx.dialog;

import java.util.Objects;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;
import org.karthu.fx.theme.ThemeManager;

/**
 * Custom dialog system with theme and stage icon support.
 * Replaces the default JavaFX Alert dialogs with a customizable alternative.
 *
 * <p>Use the {@link Builder} for full control, or the static convenience methods
 * ({@link #info}, {@link #warning}, {@link #error}, {@link #confirm}, {@link #input})
 * for common patterns.</p>
 */
public class CustomDialog {

    /**
     * The type of dialog, which determines the icon and default button layout.
     */
    public enum DialogType {
        /** A question with Yes and No buttons, and a Cancel button where the builder asks for one. */
        CONFIRMATION,
        /** A message with an OK button. */
        INFORMATION,
        /** A warning with an OK button. */
        WARNING,
        /** An error with an OK button. */
        ERROR,
        /** A text input field with OK and Cancel buttons. */
        INPUT
    }

    /**
     * The result of the dialog interaction.
     */
    public enum DialogResult {
        /** The user clicked Yes. */
        YES,
        /** The user clicked No. */
        NO,
        /** The user clicked OK, or pressed Enter in the input field. */
        OK,
        /** The user clicked Cancel, pressed Escape where it presses Cancel, or closed the dialog without choosing. */
        CANCEL
    }

    /**
     * The button of a {@link DialogType#CONFIRMATION} dialog that Enter fires, that has the focus when the dialog
     * opens and that shows in the accent colour ({@code primary-button}).
     *
     * @since 1.1.0-RC3
     */
    public enum DefaultButton {
        /** The button that confirms, the Yes button: Enter confirms. */
        CONFIRM,
        /**
         * The button that cancels, the No button, or the Cancel button of a dialog with one
         * ({@link Builder#cancelButton(boolean)}): Enter cancels, so it never confirms by mistake.
         */
        CANCEL
    }

    private final Stage dialogStage;
    private final TextField inputField;

    private DialogResult result = DialogResult.CANCEL;
    private String inputValue = null;

    private CustomDialog(Builder builder) {
        dialogStage = new Stage();
        dialogStage.initStyle(StageStyle.DECORATED);
        dialogStage.initModality(builder.modality);
        dialogStage.setResizable(true);
        dialogStage.setTitle(builder.title);
        // The window's close button chooses nothing: it cancels, also in a dialog shown again
        dialogStage.addEventHandler(WindowEvent.WINDOW_CLOSE_REQUEST, e -> result = DialogResult.CANCEL);

        if (builder.owner != null) {
            dialogStage.initOwner(builder.owner);
            // Inherit stage icons from owner
            if (builder.owner instanceof Stage ownerStage) {
                dialogStage.getIcons().addAll(ownerStage.getIcons());
            }
        }

        // Root container
        VBox root = new VBox();
        root.getStyleClass().add("custom-dialog");
        root.setSpacing(0);

        // Header section
        HBox header = new HBox(10);
        header.getStyleClass().add("custom-dialog-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 15, 10, 15));

        Node icon = createIcon(builder.type);
        Label titleLabel = new Label(builder.title);
        titleLabel.getStyleClass().add("custom-dialog-title");

        header.getChildren().addAll(icon, titleLabel);

        // Content section
        VBox content = new VBox(10);
        content.getStyleClass().add("custom-dialog-content");
        content.setPadding(new Insets(12, 15, 12, 15));

        Label headerLabel = new Label(builder.headerText);
        headerLabel.getStyleClass().add("custom-dialog-header-text");
        headerLabel.setWrapText(true);
        content.getChildren().add(headerLabel);

        if (builder.contentText != null && !builder.contentText.isEmpty()) {
            if (builder.selectableContent) {
                TextArea selectableTextArea = new TextArea(builder.contentText);
                selectableTextArea.setEditable(false);
                selectableTextArea.setWrapText(true);
                selectableTextArea.getStyleClass().add("custom-dialog-selectable-content");
                selectableTextArea.setPrefRowCount(Math.max(countLines(builder.contentText), 10));
                VBox.setVgrow(selectableTextArea, Priority.ALWAYS);
                content.getChildren().add(selectableTextArea);
            } else {
                Label contentLabel = new Label(builder.contentText);
                contentLabel.getStyleClass().add("custom-dialog-content-text");
                contentLabel.setWrapText(true);
                content.getChildren().add(contentLabel);
            }
        }

        VBox.setVgrow(content, Priority.ALWAYS);

        // Input field for INPUT type
        inputField = new TextField();
        inputField.getStyleClass().add("custom-dialog-input");
        inputField.setPromptText(builder.inputPrompt);
        if (builder.inputDefaultValue != null) {
            inputField.setText(builder.inputDefaultValue);
        }

        if (builder.type == DialogType.INPUT) {
            content.getChildren().add(inputField);
        }

        // Button bar
        HBox buttonBar = new HBox(10);
        buttonBar.getStyleClass().add("custom-dialog-button-bar");
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(8, 15, 8, 15));

        Button defaultButton = createButtons(builder, buttonBar);

        // Assemble dialog
        root.getChildren().addAll(header, content, buttonBar);

        // Create scene and apply theme
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);

        dialogStage.setScene(scene);
        // The default button has the focus, which the scene keeps when the window shows: Enter on a focused button
        // fires that button, so a focus elsewhere would let Enter bypass the default
        if (defaultButton != null) {
            defaultButton.requestFocus();
        }
        dialogStage.setMinWidth(builder.minWidth);
        dialogStage.setMinHeight(builder.minHeight);
        if (builder.prefWidth > 0) {
            dialogStage.setWidth(builder.prefWidth);
        }
        if (builder.prefHeight > 0) {
            dialogStage.setHeight(builder.prefHeight);
        }

        // Center on owner
        if (builder.owner != null) {
            Window owner = builder.owner;
            dialogStage.setOnShown(e -> {
                dialogStage.setX(owner.getX() + (owner.getWidth() - dialogStage.getWidth()) / 2);
                dialogStage.setY(owner.getY() + (owner.getHeight() - dialogStage.getHeight()) / 2);
            });
        }

        // Handle input field enter key
        if (builder.type == DialogType.INPUT) {
            inputField.setOnAction(e -> {
                result = DialogResult.OK;
                inputValue = inputField.getText();
                dialogStage.close();
            });
        }
    }

    private FontIcon createIcon(DialogType type) {
        BootstrapIcons iconCode = switch (type) {
            case INFORMATION -> BootstrapIcons.INFO_CIRCLE;
            case WARNING -> BootstrapIcons.EXCLAMATION_TRIANGLE;
            case ERROR -> BootstrapIcons.X_CIRCLE;
            case CONFIRMATION -> BootstrapIcons.QUESTION_CIRCLE;
            case INPUT -> BootstrapIcons.PENCIL;
        };
        FontIcon icon = FontIcon.of(iconCode, 24);
        icon.getStyleClass().add("custom-dialog-icon");
        icon.getStyleClass().add(getIconStyleClass(type));
        return icon;
    }

    private String getIconStyleClass(DialogType type) {
        return switch (type) {
            case INFORMATION -> "custom-dialog-icon-information";
            case WARNING -> "custom-dialog-icon-warning";
            case ERROR -> "custom-dialog-icon-error";
            case CONFIRMATION -> "custom-dialog-icon-confirmation";
            case INPUT -> "custom-dialog-icon-input";
        };
    }

    /**
     * Puts the dialog type's buttons into the bar and returns the default button, or null when there is none.
     */
    private Button createButtons(Builder builder, HBox buttonBar) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button defaultButton = null;
        if (builder.type == DialogType.CONFIRMATION) {
            Button noButton = createButton(builder.noButtonText, null, () -> {
                result = DialogResult.NO;
                dialogStage.close();
            });
            Button yesButton = createButton(builder.yesButtonText, "primary-button", () -> {
                result = DialogResult.YES;
                dialogStage.close();
            });
            buttonBar.getChildren().addAll(spacer, noButton, yesButton);
            // The button that leaves everything as it is: No, unless the question has a Cancel button for it
            Button cancelButton = noButton;
            if (builder.cancelButton) {
                cancelButton = createButton(builder.cancelButtonText, null, () -> {
                    result = DialogResult.CANCEL;
                    dialogStage.close();
                });
                cancelButton.setCancelButton(true);
                buttonBar.getChildren().add(1, cancelButton);
            }
            if (builder.defaultButton != null) {
                defaultButton = builder.defaultButton == DefaultButton.CONFIRM ? yesButton : cancelButton;
                defaultButton.setDefaultButton(true);
                cancelButton.setCancelButton(true);
                // The accent marks the button Enter fires: with Cancel the default, a Delete in the accent would look
                // like it.
                yesButton.getStyleClass().remove("primary-button");
                defaultButton.getStyleClass().add("primary-button");
            }
        } else if (builder.type == DialogType.INPUT) {
            Button cancelButton = createButton(builder.cancelButtonText, null, () -> {
                result = DialogResult.CANCEL;
                dialogStage.close();
            });
            Button okButton = createButton(builder.okButtonText, "primary-button", () -> {
                result = DialogResult.OK;
                inputValue = inputField.getText();
                dialogStage.close();
            });
            buttonBar.getChildren().addAll(spacer, cancelButton, okButton);
        } else {
            Button okButton = createButton(builder.okButtonText, "primary-button", () -> {
                result = DialogResult.OK;
                dialogStage.close();
            });
            buttonBar.getChildren().addAll(spacer, okButton);
        }
        return defaultButton;
    }

    private Button createButton(String text, String styleClass, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("custom-dialog-button");
        if (styleClass != null) {
            button.getStyleClass().add(styleClass);
        }
        button.setMinWidth(80);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static int countLines(String text) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int lines = 1;
        for (char c : text.toCharArray()) {
            if (c == '\n') {
                lines++;
            }
        }
        return Math.min(lines + 1, 15);
    }

    /**
     * Shows the dialog without blocking (non-modal behavior).
     */
    public void show() {
        dialogStage.show();
    }

    /**
     * Shows the dialog and waits for user response.
     *
     * @return the dialog result
     */
    public DialogResult showAndWait() {
        dialogStage.showAndWait();
        return result;
    }

    /**
     * Shows the dialog and waits for user response.
     *
     * @return true if user clicked Yes or OK, false otherwise
     */
    public boolean showAndWaitForConfirmation() {
        dialogStage.showAndWait();
        return result == DialogResult.YES || result == DialogResult.OK;
    }

    /**
     * Shows the dialog and returns the input value.
     *
     * @return optional containing the input value if OK was clicked
     */
    public Optional<String> showAndWaitForInput() {
        dialogStage.showAndWait();
        if (result == DialogResult.OK && inputValue != null) {
            return Optional.of(inputValue);
        }
        return Optional.empty();
    }

    /**
     * Returns the dialog's result: the button the user chose, or {@link DialogResult#CANCEL} while they chose none and
     * when they closed the window without choosing. After {@link #show()} it is read once the window has closed.
     *
     * @return the dialog result
     * @since 1.1.0-RC3
     */
    public DialogResult getResult() {
        return result;
    }

    /**
     * Returns the text the user confirmed in an {@link DialogType#INPUT} dialog, with OK or Enter in its field, as
     * {@link #showAndWaitForInput()} returns it; after {@link #show()} it is read once the window has closed, as
     * {@link #getResult()} is.
     *
     * @return the confirmed text; null while the user confirmed none, after Cancel, and in a dialog of another type
     * @since 1.1.0-RC3
     */
    public String getInputValue() {
        return result == DialogResult.OK ? inputValue : null;
    }

    /**
     * Returns the dialog's window, built and themed by the builder before it shows, for what the builder does not
     * offer, such as a handler that reads {@link #getResult()} when a dialog opened with {@link #show()} closes.
     *
     * @return the dialog's window
     * @since 1.1.0-RC3
     */
    public Stage getStage() {
        return dialogStage;
    }

    // --- Static convenience methods ---

    /**
     * Shows a confirmation dialog with Yes/No buttons.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param message the question shown
     * @return true if the user clicked Yes
     */
    public static boolean confirm(Window owner, String title, String message) {
        return new Builder(DialogType.CONFIRMATION)
                .owner(owner)
                .title(title)
                .headerText(message)
                .build()
                .showAndWaitForConfirmation();
    }

    /**
     * Shows a confirmation dialog with header and content text.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param header  the header text, the question
     * @param content the content text below it
     * @return true if the user clicked Yes
     */
    public static boolean confirm(Window owner, String title, String header, String content) {
        return new Builder(DialogType.CONFIRMATION)
                .owner(owner)
                .title(title)
                .headerText(header)
                .contentText(content)
                .build()
                .showAndWaitForConfirmation();
    }

    /**
     * Shows a confirmation dialog with the application's own button texts and default button, such as
     * <em>Delete</em> and <em>Cancel</em> with <em>Cancel</em> the default, so that Enter never confirms a
     * destructive action by mistake. The default button shows in the accent colour. Escape and the window's close
     * button cancel.
     *
     * @param owner         the owner window, or null for none
     * @param title         the dialog title
     * @param message       the question shown
     * @param confirmText   the text of the button that confirms
     * @param cancelText    the text of the button that cancels
     * @param defaultButton the button that Enter fires and that has the focus when the dialog opens
     * @return true if the user confirmed
     * @throws NullPointerException if {@code confirmText}, {@code cancelText} or {@code defaultButton} is null
     * @since 1.1.0-RC3
     */
    public static boolean confirm(Window owner, String title, String message,
                                  String confirmText, String cancelText, DefaultButton defaultButton) {
        Objects.requireNonNull(confirmText, "confirmText");
        Objects.requireNonNull(cancelText, "cancelText");
        return new Builder(DialogType.CONFIRMATION)
                .owner(owner)
                .title(title)
                .headerText(message)
                .yesButtonText(confirmText)
                .noButtonText(cancelText)
                .defaultButton(defaultButton)
                .build()
                .showAndWaitForConfirmation();
    }

    /**
     * Shows an information dialog with an OK button.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param message the message shown
     */
    public static void info(Window owner, String title, String message) {
        new Builder(DialogType.INFORMATION)
                .owner(owner)
                .title(title)
                .headerText(message)
                .build()
                .showAndWait();
    }

    /**
     * Shows an information dialog with header and content text.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param header  the header text
     * @param content the content text below it
     */
    public static void info(Window owner, String title, String header, String content) {
        new Builder(DialogType.INFORMATION)
                .owner(owner)
                .title(title)
                .headerText(header)
                .contentText(content)
                .build()
                .showAndWait();
    }

    /**
     * Shows a warning dialog with an OK button.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param message the message shown
     */
    public static void warning(Window owner, String title, String message) {
        new Builder(DialogType.WARNING)
                .owner(owner)
                .title(title)
                .headerText(message)
                .build()
                .showAndWait();
    }

    /**
     * Shows an error dialog with an OK button.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param message the message shown
     */
    public static void error(Window owner, String title, String message) {
        new Builder(DialogType.ERROR)
                .owner(owner)
                .title(title)
                .headerText(message)
                .build()
                .showAndWait();
    }

    /**
     * Shows an error dialog with header and content text.
     *
     * @param owner   the owner window, or null for none
     * @param title   the dialog title
     * @param header  the header text
     * @param content the content text below it
     */
    public static void error(Window owner, String title, String header, String content) {
        new Builder(DialogType.ERROR)
                .owner(owner)
                .title(title)
                .headerText(header)
                .contentText(content)
                .build()
                .showAndWait();
    }

    /**
     * Shows an input dialog and returns the entered value.
     *
     * @param owner        the owner window, or null for none
     * @param title        the dialog title
     * @param message      the message shown above the input field
     * @param defaultValue the input field's initial text
     * @return optional containing the input value if OK was clicked
     */
    public static Optional<String> input(Window owner, String title, String message, String defaultValue) {
        return new Builder(DialogType.INPUT)
                .owner(owner)
                .title(title)
                .headerText(message)
                .inputDefaultValue(defaultValue)
                .build()
                .showAndWaitForInput();
    }

    /**
     * Builder for creating customized dialogs.
     */
    public static class Builder {

        private final DialogType type;
        private Window owner;
        private String title = "Dialog";
        private String headerText = "";
        private String contentText = "";
        private String yesButtonText = "Yes";
        private String noButtonText = "No";
        private String okButtonText = "OK";
        private String cancelButtonText = "Cancel";
        private String inputPrompt = "";
        private String inputDefaultValue = "";
        private boolean selectableContent = false;
        private double minWidth = 400;
        private double minHeight = 200;
        private double prefWidth = 0;
        private double prefHeight = 0;
        private Modality modality = Modality.APPLICATION_MODAL;
        private DefaultButton defaultButton;
        private boolean cancelButton = false;

        /**
         * Creates a builder for a dialog of the given type.
         *
         * @param type the dialog type, which determines the icon and the buttons
         */
        public Builder(DialogType type) {
            this.type = type;
        }

        /**
         * Sets the owner window. The dialog is centered on it and inherits its stage icons.
         *
         * @param owner the owner window, or null for none (the default)
         * @return this builder
         */
        public Builder owner(Window owner) {
            this.owner = owner;
            return this;
        }

        /**
         * Sets the dialog title, shown in the window frame and the dialog header.
         *
         * @param title the title (default "Dialog")
         * @return this builder
         */
        public Builder title(String title) {
            this.title = title;
            return this;
        }

        /**
         * Sets the header text, the dialog's main message.
         *
         * @param headerText the header text (default empty)
         * @return this builder
         */
        public Builder headerText(String headerText) {
            this.headerText = headerText;
            return this;
        }

        /**
         * Sets the content text shown below the header text. A null or empty text shows none.
         *
         * @param contentText the content text (default empty)
         * @return this builder
         */
        public Builder contentText(String contentText) {
            this.contentText = contentText;
            return this;
        }

        /**
         * Sets the text of the Yes button of a {@link DialogType#CONFIRMATION} dialog.
         *
         * @param text the button text (default "Yes")
         * @return this builder
         */
        public Builder yesButtonText(String text) {
            this.yesButtonText = text;
            return this;
        }

        /**
         * Sets the text of the No button of a {@link DialogType#CONFIRMATION} dialog.
         *
         * @param text the button text (default "No")
         * @return this builder
         */
        public Builder noButtonText(String text) {
            this.noButtonText = text;
            return this;
        }

        /**
         * Sets the text of the OK button of every dialog type except {@link DialogType#CONFIRMATION}.
         *
         * @param text the button text (default "OK")
         * @return this builder
         */
        public Builder okButtonText(String text) {
            this.okButtonText = text;
            return this;
        }

        /**
         * Sets the text of the Cancel button of an {@link DialogType#INPUT} dialog, and of a
         * {@link DialogType#CONFIRMATION} dialog with one ({@link #cancelButton(boolean)}).
         *
         * @param text the button text (default "Cancel")
         * @return this builder
         */
        public Builder cancelButtonText(String text) {
            this.cancelButtonText = text;
            return this;
        }

        /**
         * Adds a Cancel button to a {@link DialogType#CONFIRMATION} dialog, left of its two, for a question with two
         * ways on and one back, such as <em>Save the changes?</em> with <em>Keep editing</em>, <em>Discard</em> and
         * <em>Save</em>. It gives {@link DialogResult#CANCEL}, and so do Escape, with and without a
         * {@linkplain #defaultButton(DefaultButton) default button}, and the window's close button; the No button then
         * gives its {@link DialogResult#NO} by a click or as the focused button alone. Ask such a question with
         * {@link CustomDialog#showAndWait()}: {@link CustomDialog#showAndWaitForConfirmation()} does not tell No from
         * Cancel. Its text is {@link #cancelButtonText(String)}. Other dialog types ignore it.
         *
         * @param cancelButton true for a Cancel button, false for none (the default)
         * @return this builder
         * @since 1.1.0-RC3
         */
        public Builder cancelButton(boolean cancelButton) {
            this.cancelButton = cancelButton;
            return this;
        }

        /**
         * Chooses the default button of a {@link DialogType#CONFIRMATION} dialog: the button that Enter fires, that
         * has the focus when the dialog opens and that shows in the accent colour, the other one plain, so that the
         * user sees what Enter does. With it Escape presses the button that cancels: the No button, or the Cancel button
         * of a dialog with one ({@link #cancelButton(boolean)}). Without it the dialog has no default button, the Yes
         * button shows in the accent colour and Escape does nothing, unless there is a Cancel button. Other dialog
         * types ignore it.
         *
         * @param defaultButton the default button
         * @return this builder
         * @throws NullPointerException if {@code defaultButton} is null
         * @since 1.1.0-RC3
         */
        public Builder defaultButton(DefaultButton defaultButton) {
            this.defaultButton = Objects.requireNonNull(defaultButton, "defaultButton");
            return this;
        }

        /**
         * Sets the prompt text of the input field of an {@link DialogType#INPUT} dialog.
         *
         * @param prompt the prompt text (default empty)
         * @return this builder
         */
        public Builder inputPrompt(String prompt) {
            this.inputPrompt = prompt;
            return this;
        }

        /**
         * Sets the initial text of the input field of an {@link DialogType#INPUT} dialog.
         *
         * @param defaultValue the initial text (default empty)
         * @return this builder
         */
        public Builder inputDefaultValue(String defaultValue) {
            this.inputDefaultValue = defaultValue;
            return this;
        }

        /**
         * Shows the content text in a read-only text area, so that the user can select and copy it.
         *
         * @param selectable true for a selectable text area, false for a label (the default)
         * @return this builder
         */
        public Builder selectableContent(boolean selectable) {
            this.selectableContent = selectable;
            return this;
        }

        /**
         * Sets the minimum dialog size.
         *
         * @param width  the minimum width (default 400)
         * @param height the minimum height (default 200)
         * @return this builder
         */
        public Builder minSize(double width, double height) {
            this.minWidth = width;
            this.minHeight = height;
            return this;
        }

        /**
         * Sets the initial dialog size. A value of 0 or less keeps the size the content needs.
         *
         * @param width  the initial width (default 0)
         * @param height the initial height (default 0)
         * @return this builder
         */
        public Builder prefSize(double width, double height) {
            this.prefWidth = width;
            this.prefHeight = height;
            return this;
        }

        /**
         * Sets the dialog's modality.
         *
         * @param modality the modality (default {@link Modality#APPLICATION_MODAL})
         * @return this builder
         */
        public Builder modality(Modality modality) {
            this.modality = modality;
            return this;
        }

        /**
         * Builds the dialog. It is shown by one of its {@code show} methods.
         *
         * @return the configured dialog
         */
        public CustomDialog build() {
            return new CustomDialog(this);
        }
    }
}
