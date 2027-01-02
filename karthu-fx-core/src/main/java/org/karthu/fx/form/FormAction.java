package org.karthu.fx.form;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.Button;

import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Something a {@link Form} asks of the application beside <i>Save</i>, such as <i>Send a test mail</i>: a button at the
 * left of the form's footer. An application gets it from
 * {@link Form#addAction(String, Supplier, FormTab...)}.
 *
 * <p>An action first has the fields be right, as <i>Save</i> does, and lists those that are not, but for a read-only
 * form, whose reader could not put them right. While the application is asked, the form's status names the action and
 * no button of the form does anything. What the application answers, a {@link FormAnswer}, shows above the buttons and
 * at the fields it is about. An action stores nothing: what was changed still counts as changed afterwards.
 *
 * <p>An action stays in its form for good, and is used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public final class FormAction {

    private final StringProperty text = new SimpleStringProperty(this, "text");
    private final Button button = new Button();

    /**
     * Creates an action with its button.
     *
     * @param text    the text of the button
     * @param texts   the form's texts
     * @param handler the application's handler
     * @param needs   the fields that have to be right first
     * @param ask     has the form ask for the action
     */
    FormAction(String text, FormTexts texts, Supplier<CompletionStage<FormAnswer>> handler,
               Predicate<FormEntry<?>> needs, Consumer<FormRequest> ask) {
        this.text.set(text);
        button.getStyleClass().add("form-action");
        button.textProperty().bind(this.text);
        FormRequest request = FormRequest.action(texts, this::getText, handler, needs);
        button.setOnAction(event -> ask.accept(request));
    }

    /**
     * The text of the button, which also names the action in what the form says about it.
     *
     * @return the text property
     */
    public StringProperty textProperty() {
        return text;
    }

    /**
     * Returns the text of the button.
     *
     * @return the text
     */
    public String getText() {
        return text.get();
    }

    /**
     * Sets the text of the button.
     *
     * @param text the text
     */
    public void setText(String text) {
        this.text.set(text);
    }

    /**
     * Runs the action, as its button does, so that an application can offer it in another place too, such as a command
     * of its window. Does nothing while the form waits for an answer.
     */
    public void run() {
        button.fire();
    }

    /** Returns the button that runs the action. */
    Button getButton() {
        return button;
    }
}
