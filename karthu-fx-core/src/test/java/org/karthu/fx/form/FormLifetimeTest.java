package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.theme.ThemeManager;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.form.FormTestSupport.isCollected;
import static org.karthu.fx.form.FormTestSupport.onFxThread;

/**
 * How long a form lives: as long as the application has it, and not as long as what it shares with others. A form that
 * stayed would stay with everything typed into it, the passwords too.
 */
class FormLifetimeTest {

    /** What an application has once for all of its forms. */
    private final FormTexts texts = new FormTexts();
    private final ObservableList<FormVariable> variables = FXCollections.observableArrayList(
            new FormVariable("mail.host", FormVariableType.TEXT, "mail.example.org"));
    private final Property<List<String>> groups = new SimpleObjectProperty<>(FXCollections.observableArrayList());
    private final ObservableList<String> roles = FXCollections.observableArrayList("Reader", "Author");
    private final SimpleBooleanProperty locked = new SimpleBooleanProperty();
    private final StringProperty createText = new SimpleStringProperty("Create user");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    private Form small() {
        Form form = new Form(texts);
        form.addSection("User").add("Name", 6, new TextInput()).required();
        return form;
    }

    /** A form with one of everything, which shares with others all that an application can share. */
    private Form large() {
        Form form = new Form(texts);
        FormSection server = form.addTab("Server").addSection("Server", "What the [manual](manual) says.");
        server.add("Host", 4, new TextInput()).help("The name.").required().bindable();
        server.add("Password", 4, new PasswordInput()).warning(text -> text.length() < 8 ? "is short" : null);
        server.add("Until", 4, new DateInput());
        server.foldable(() -> "a line");
        FormSection more = form.addTab("More").addSection("More");
        more.add("Groups", 4, new NodeInput<>(new ListView<>(), groups));
        ComboInput<String> role = new ComboInput<>();
        Bindings.bindContent(role.getItems(), roles);
        more.add("Role", 2, role).readOnlyProperty().bind(locked);
        form.addAction("Test", () -> CompletableFuture.completedFuture(FormAnswer.done("All is well.")));
        Bindings.bindContent(form.getVariables(), variables);
        return form;
    }

    /** Makes a form, has somebody use it, and forgets it. */
    private static WeakReference<Form> used(Supplier<Form> maker) {
        Form form = maker.get();
        FormReader reader = new FormReader(form);
        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        form.openNew(() -> { });
        form.save();
        reader.layOut();
        return new WeakReference<>(form);
    }

    @Test
    @DisplayName("a form nobody has any more is gone, although its texts, its variables and a property of it stay")
    void form() {
        WeakReference<Form> small = used(this::small);
        WeakReference<Form> large = used(this::large);
        assertTrue(isCollected(small), "the small one");
        assertTrue(isCollected(large), "the large one");
        assertEquals("Save", texts.getSaveText());
        assertEquals(1, variables.size());
    }

    @Test
    @DisplayName("a form that is taken out of a window that stays is gone")
    void page() throws InterruptedException {
        StackPane page = new StackPane();
        Button elsewhere = new Button("Elsewhere");
        Scene window = new Scene(new VBox(elsewhere, page));
        ThemeManager.apply(window);
        WeakReference<Form> form = shownIn(page);
        elsewhere.requestFocus();
        // The scene has the nodes that changed in hand until it is drawn, which a picture of it does without a window.
        onFxThread(() -> window.snapshot(null));
        FormReader.awaitFxThread();
        assertTrue(isCollected(form));
        assertSame(elsewhere, window.getFocusOwner());
    }

    /** Shows a form in a page, has somebody type into it, and takes it away again. */
    private WeakReference<Form> shownIn(StackPane page) {
        Form form = large();
        page.getChildren().add(form);
        form.openNew(() -> { });
        page.applyCss();
        page.layout();
        form.requestFocus();
        ((TextInputControl) page.getScene().getFocusOwner()).setText("mail.example.org");
        page.getChildren().clear();
        return new WeakReference<>(form);
    }

    @Test
    @DisplayName("a dialog that is closed is gone with its form")
    void dialog() throws InterruptedException {
        WeakReference<?>[] references = new WeakReference<?>[2];
        onFxThread(() -> {
            Form form = large();
            FormDialog dialog = new FormDialog(null, "New user", form);
            dialog.saveTextProperty().bind(createText);
            form.openNew(() -> { });
            dialog.getStage().fireEvent(new WindowEvent(dialog.getStage(), WindowEvent.WINDOW_SHOWING));
            new FormReader(dialog).layOut();
            references[0] = new WeakReference<>(form);
            references[1] = new WeakReference<>(dialog);
        });
        // What the toolkit had in hand of it until then.
        FormReader.awaitFxThread();
        assertTrue(isCollected(references[0]), "the form");
        assertTrue(isCollected(references[1]), "the dialog");
        assertEquals("Create user", createText.get());
    }

    @Test
    @DisplayName("the texts of a form that is there follow the application's, also after the collector ran")
    void texts() throws InterruptedException {
        onFxThread(() -> {
            Form form = large();
            form.setReadOnly(true);
            FormReader reader = new FormReader(new FormDialog(null, "User", form));
            assertTrue(isCollected(new WeakReference<>(new Object())), "the collector ran");
            texts.setCloseText("Schliessen");
            texts.setShowFieldsText("Felder zeigen");
            texts.setHideFieldsText("Felder verbergen");
            Button fold = (Button) reader.node("form-section-fold");
            assertEquals("Schliessen", ((Button) reader.node("form-cancel")).getText());
            assertEquals("Felder verbergen", fold.getTooltip().getText());
            fold.fire();
            assertEquals("Felder zeigen", fold.getTooltip().getText());
        });
    }
}
