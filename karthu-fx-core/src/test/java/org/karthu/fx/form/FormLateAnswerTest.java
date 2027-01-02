package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * An answer that took its time, while the reader went on: it tells them what is wrong, but takes them to the field only
 * if they are still waiting where they were when they asked. Whoever typed on or went elsewhere keeps their place, and
 * their next key replaces nothing.
 */
class FormLateAnswerTest {

    private final Form form = new Form();
    private final TextField search = new TextField();
    private final Scene scene = new Scene(new VBox(search, form));
    private final List<String> went = new ArrayList<>();
    private FormEntry<String> user;
    private FormEntry<String> notes;
    private CompletableFuture<FormAnswer> server;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = form.addSection("Account");
        user = section.add("User", 6, new TextInput());
        notes = section.add("Notes", 6, new TextInput());
        form.setOnSave(this::ask);
        form.addAction("Test", this::ask);
        form.setLeaveQuestion(request -> Choice.SAVE);
        ThemeManager.apply(scene);
        form.open(() -> user.setValue("anna"));
        scene.getRoot().applyCss();
        scene.getRoot().resize(860, 700);
        scene.getRoot().layout();
    }

    private CompletableFuture<FormAnswer> ask() {
        server = new CompletableFuture<>();
        return server;
    }

    private static TextInputControl text(FormEntry<String> entry) {
        return (TextInputControl) entry.getInput().getFocusTarget();
    }

    /** The reader goes to the end of a text and types. */
    private static void type(TextInputControl text, String typed) {
        text.requestFocus();
        text.end();
        text.replaceSelection(typed);
    }

    private Button button(String styleClass) {
        return (Button) form.lookup("." + styleClass);
    }

    /** Presses a button, which takes the focus to it first, as the mouse does. */
    private void press(Button button) {
        button.requestFocus();
        button.fire();
    }

    /** Whether <i>Save</i> and <i>Discard</i> can be pressed. */
    private List<Boolean> offered() {
        return List.of(!button("form-save").isDisabled(), !button("form-discard").isDisabled());
    }

    @Test
    @DisplayName("a change taken back while the server is asked greys no button under the reader until it answered")
    void takenBack() {
        type(text(user), "b");
        text(user).selectRange(1, 2);
        press(button("form-save"));
        user.setValue("anna");
        assertEquals(List.of(true, true), offered());
        assertSame(button("form-save"), scene.getFocusOwner());
        server.complete(FormAnswer.done());
        assertEquals(List.of(true, true), offered(), "the server has what was taken back");
        assertSame(button("form-save"), scene.getFocusOwner());

        press(button("form-save"));
        user.setValue("annab");
        assertEquals(List.of(true, true), offered());
        server.complete(FormAnswer.cancelled());
        assertEquals(List.of(false, false), offered(), "nothing is left to save");
        assertSame(text(user), scene.getFocusOwner());
    }

    @Test
    @DisplayName("nor do they while an action runs, and a button that was grey stays so until it is over")
    void takenBackDuringAnAction() {
        type(text(user), "b");
        press(button("form-action"));
        button("form-discard").requestFocus();
        user.setValue("anna");
        assertEquals(List.of(true, true), offered());
        assertSame(button("form-discard"), scene.getFocusOwner());
        server.complete(FormAnswer.done());
        assertEquals(List.of(false, false), offered());
        assertSame(text(user), scene.getFocusOwner());

        press(button("form-action"));
        type(text(user), "b");
        assertEquals(List.of(false, false), offered());
        server.complete(FormAnswer.failed("The server is full."));
        assertEquals(List.of(true, true), offered());
    }

    @Test
    @DisplayName("another record does not wait for the answer about the one before")
    void otherRecord() {
        type(text(user), "b");
        press(button("form-save"));
        form.open(() -> user.setValue("carla"));
        assertEquals(List.of(false, false), offered());
    }

    private void refuseUser() {
        server.complete(FormAnswer.failed(user, "is taken already"));
    }

    private List<String> messagesOfUser() {
        return user.getRow().getMessages().stream().map(FieldMessage::text).toList();
    }

    private void assertAt(Node place) {
        assertSame(place, scene.getFocusOwner());
    }

    private void assertToldAndTaken() {
        assertEquals(List.of("is taken already"), messagesOfUser());
        assertAt(text(user));
        assertEquals(user.getValue(), text(user).getSelectedText(), "marked, to be typed anew");
    }

    @Test
    @DisplayName("the reader who types on in their field stays there, and the next key goes on")
    void typedOn() {
        type(text(notes), "one");
        form.save();
        type(text(notes), " two");
        refuseUser();
        assertEquals(List.of("is taken already"), messagesOfUser());
        assertEquals("User", ((Labeled) form.lookup(".form-notice-link")).getText());
        assertAt(text(notes));
        text(notes).replaceSelection("!");
        assertEquals("one two!", notes.getValue());
        assertEquals("anna", user.getValue());
    }

    @Test
    @DisplayName("the reader who went to another field stays there, also without a key typed")
    void wentOn() {
        type(text(user), "2");
        form.save();
        text(notes).requestFocus();
        refuseUser();
        assertEquals(List.of("is taken already"), messagesOfUser());
        assertAt(text(notes));

        press(button("form-save"));
        text(notes).requestFocus();
        refuseUser();
        assertAt(text(notes));
    }

    @Test
    @DisplayName("the reader who waits is taken to the field, from where they saved and from the button they pressed")
    void waits() {
        type(text(notes), "one");
        form.save();
        refuseUser();
        assertToldAndTaken();

        press(button("form-save"));
        refuseUser();
        assertToldAndTaken();

        press(button("form-action"));
        refuseUser();
        assertToldAndTaken();
    }

    @Test
    @DisplayName("nobody was anywhere yet, as with a save the application asked for: the answer leads to the field")
    void nowhere() {
        Form alone = new Form();
        FormEntry<String> name = alone.addSection("Account").add("Name", 6, new TextInput());
        alone.addAction("Test", this::ask);
        Scene window = new Scene(alone);
        ThemeManager.apply(window);
        alone.open(() -> name.setValue("anna"));
        alone.applyCss();
        ((Button) alone.lookup(".form-action")).fire();
        server.complete(FormAnswer.failed(name, "is taken already"));
        assertSame(text(name), window.getFocusOwner());
    }

    @Test
    @DisplayName("typed somewhere else and back on the button: the reader is in the middle of something")
    void typedAndBack() {
        press(button("form-action"));
        type(text(notes), "one");
        button("form-action").requestFocus();
        refuseUser();
        assertAt(button("form-action"));
    }

    @Test
    @DisplayName("a slow action takes nobody away either, nor out of another part of the window")
    void slowAction() {
        press(button("form-action"));
        type(search, "ber");
        refuseUser();
        assertAt(search);
        search.replaceSelection("t");
        assertEquals("bert", search.getText());
    }

    @Test
    @DisplayName("the reader who went to another tab stays there, typing or only looking, and its mark leads back")
    void anotherTab() {
        Form tabs = new Form();
        FormTab connection = tabs.addTab("Connection");
        FormEntry<String> name = connection.addSection("Server").add("User", 6, new TextInput());
        FormTab files = tabs.addTab("Files");
        FormEntry<String> folder = files.addSection("Folders").add("Folder", 6, new TextInput());
        tabs.addAction("Test connection", this::ask, connection);
        FormReader reader = new FormReader(tabs);
        tabs.open(() -> name.setValue("anna"));
        reader.layOut();
        Button test = (Button) reader.node("form-action");

        press(test);
        reader.clickTab("Files");
        type(text(folder), "/ou");
        server.complete(FormAnswer.failed(name, "is taken already"));
        assertEquals("Files", reader.frontTab());
        assertSame(text(folder), reader.scene().getFocusOwner());
        text(folder).replaceSelection("t");
        assertEquals("/out", folder.getValue());
        assertEquals(List.of("is taken already"), reader.messages("User"));

        reader.clickTab("Connection");
        press(test);
        reader.clickTab("Files");
        // Back on the button, with the tab they want to look at in front.
        test.requestFocus();
        server.complete(FormAnswer.failed(name, "is taken already"));
        assertEquals("Files", reader.frontTab());
        assertSame(test, reader.scene().getFocusOwner());

        reader.clickTab("Connection");
        press(test);
        server.complete(FormAnswer.failed(name, "is taken already"));
        assertSame(text(name), reader.scene().getFocusOwner());
    }

    @Test
    @DisplayName("a save before leaving that fails takes the reader back if they wait, and lets them be if they do not")
    void leaving() {
        type(text(notes), "one");
        search.requestFocus();
        form.leave(() -> went.add("next"));
        server.complete(FormAnswer.failed("No server answers."));
        assertAt(text(notes));
        assertEquals("", text(notes).getSelectedText());

        search.requestFocus();
        form.leave(() -> went.add("next"));
        refuseUser();
        assertToldAndTaken();

        text(notes).requestFocus();
        form.leave(() -> went.add("next"));
        type(search, "ber");
        server.complete(FormAnswer.failed("No server answers."));
        assertAt(search);
        form.leave(() -> went.add("next"));
        text(notes).requestFocus();
        type(search, "t");
        refuseUser();
        assertAt(search);
        assertEquals(List.of(), went);
    }
}
