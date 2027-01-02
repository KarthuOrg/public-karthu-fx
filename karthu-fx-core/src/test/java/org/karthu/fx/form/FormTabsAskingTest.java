package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.LeaveQuestion.Choice;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A form with tabs that asks for something while what it is about may stand on a tab behind: the server's answers, the
 * actions, the question before the reader leaves, and the focus of the form.
 */
class FormTabsAskingTest {

    private final Form form = new Form();
    private final FormTab connection = form.addTab("Connection");
    private final FormTab files = form.addTab("Files");
    private final Button outside = new Button("Outside");
    private final List<String> asked = new ArrayList<>();
    /** What the question before leaving said, and what the reader answers. */
    private final List<String> questions = new ArrayList<>();
    private Choice choice;
    private FormEntry<String> host;
    private FormEntry<String> folder;
    private FormReader reader;
    private CompletableFuture<FormAnswer> server;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        FormSection section = connection.addSection("Server");
        host = section.add("Host", 6, new TextInput()).required();
        section.add("User", 6, new TextInput());
        FormSection folders = files.addSection("Folders");
        folder = folders.add("Folder", 6, new TextInput()).required()
                .error(path -> path.startsWith("/") ? null : "must start with /");
        folders.add("Pattern", 6, new TextInput());
        folders.add("Encoding", 6, new TextInput());
        form.setOnSave(() -> ask("save"));
        form.setLeaveQuestion(request -> {
            questions.add(request.text().lines().findFirst().orElse(""));
            return choice;
        });
        reader = new FormReader(form);
        ((Pane) form.getParent()).getChildren().add(outside);
        open();
    }

    /** Opens a record in which nothing is wrong. */
    private void open() {
        form.open(() -> {
            host.setValue("files.example.org");
            folder.setValue("/out");
        });
        reader.layOut();
    }

    private CompletableFuture<FormAnswer> ask(String what) {
        asked.add(what + " " + host.getValue() + " " + folder.getValue());
        server = new CompletableFuture<>();
        return server;
    }

    private void answer(FormAnswer answer) {
        server.complete(answer);
        reader.layOut();
    }

    private Node focusOwner() {
        return reader.scene().getFocusOwner();
    }

    // --- Answers -------------------------------------------------------------------------------------

    @Test
    @DisplayName("what the server says about a field on a tab behind brings that tab to the front, with its mark")
    void answerOnATabBehind() {
        reader.clickTab("Files");
        reader.type("Pattern", "*.csv");
        form.save();
        answer(FormAnswer.failed(host, "is not known"));

        assertEquals("Connection", reader.frontTab());
        assertEquals(List.of("[Connection] 1", "Files \u2022"), reader.tabs());
        assertSame(reader.field("Host"), focusOwner());
        assertEquals("files.example.org", ((TextInputControl) reader.field("Host")).getSelectedText());
        assertEquals(List.of("is not known"), reader.messages("Host"));
        assertEquals("Not saved: Connection: [Host]", reader.notice());

        reader.type("Host", "archive.example.org");
        assertEquals("Connection \u2022", reader.tabs().getFirst().replace("[", "").replace("]", ""));
    }

    @Test
    @DisplayName("of the fields in an answer the one on the tab in front goes first, and every tab has its mark")
    void answerOnSeveralTabs() {
        reader.clickTab("Files");
        reader.type("Pattern", "*.csv");
        form.save();
        answer(FormAnswer.failed(host, "is not known").and(folder, "is not there"));
        assertEquals(List.of("Connection 1", "[Files] 1"), reader.tabs());
        assertSame(reader.field("Folder"), focusOwner());
        assertEquals("Not saved: Connection: [Host] Files: [Folder]", reader.notice());
    }

    @Test
    @DisplayName("an answer about the whole, or that it is done, leaves the reader where they are")
    void answerAboutTheWhole() {
        reader.clickTab("Files");
        reader.type("Pattern", "*.csv");
        form.save();
        answer(FormAnswer.failed("The server is full."));
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Pattern"), focusOwner());

        form.save();
        answer(FormAnswer.done());
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Pattern"), focusOwner());
    }

    // --- Actions -------------------------------------------------------------------------------------

    @Test
    @DisplayName("an action asks for the fields of its tabs alone: what is wrong elsewhere neither stops it nor shows")
    void actionOfATab() {
        form.addAction("Test connection", () -> ask("test"), connection);
        reader.clickTab("Files");
        folder.setValue("out");
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of("test files.example.org out"), asked);
        assertEquals("", reader.notice());
        assertEquals(List.of("Connection", "[Files] \u2022"), reader.tabs());

        answer(FormAnswer.done("Connected."));
        assertEquals("Connected.", reader.notice());
        assertEquals("Files", reader.frontTab());
        assertEquals(List.of(), reader.messages("Folder"));

        form.save();
        assertEquals(1, asked.size(), "Save asks for every tab");
        assertEquals("Not saved yet, please check: Files: [Folder]", reader.notice());
    }

    @Test
    @DisplayName("with a field of its tabs wrong, an action lists those alone and goes to the first, on its tab")
    void actionWithAnErrorOnItsTab() {
        form.addAction("Test connection", () -> ask("test"), connection);
        reader.clickTab("Files");
        host.setValue("");
        folder.setValue("out");
        ((Button) reader.node("form-action")).fire();
        assertEquals(List.of(), asked);
        assertEquals("Fix this first, then press \"Test connection\" again: Connection: [Host]", reader.notice());
        assertSame(reader.field("Host"), focusOwner());
        assertEquals(List.of("[Connection] 1", "Files \u2022"), reader.tabs());

        reader.clickTab("Files");
        reader.typeAndLeave("Folder", "out/orders");
        assertEquals(List.of("must start with /"), reader.messages("Folder"));
        assertEquals("Fix this first, then press \"Test connection\" again: Connection: [Host]", reader.notice(),
                "no field of another tab joins");
    }

    @Test
    @DisplayName("an action may need several tabs, and needs all of them where none is named")
    void actionOfSeveralTabs() {
        FormTab schedule = form.addTab("Schedule");
        FormEntry<String> times = schedule.addSection("When").add("Times", 6, new TextInput()).required();
        FormAction some = form.addAction("Fetch now", () -> ask("fetch"), files, connection);
        FormAction all = form.addAction("Check", () -> ask("check"));
        reader.layOut();
        host.setValue("");
        folder.setValue("");

        some.run();
        assertEquals("Fix this first, then press \"Fetch now\" again: Connection: [Host] Files: [Folder]",
                reader.notice());
        all.run();
        assertEquals("Fix this first, then press \"Check\" again: Connection: [Host] Files: [Folder] "
                + "Schedule: [Times]", reader.notice());

        host.setValue("files.example.org");
        folder.setValue("/out");
        some.run();
        assertEquals(List.of("fetch files.example.org /out"), asked);
        assertEquals("", times.getValue());
    }

    @Test
    @DisplayName("an action takes the tabs of its own form")
    void tabsOfAnotherForm() {
        FormTab other = new Form().addTab("Connection");
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> form.addAction("Test connection", () -> ask("test"), connection, other));
        assertTrue(refused.getMessage().contains("\"Connection\""), refused::getMessage);
        assertThrows(NullPointerException.class,
                () -> form.addAction("Test connection", () -> ask("test"), (FormTab) null));
        assertThrows(NullPointerException.class,
                () -> form.addAction("Test connection", () -> ask("test"), (FormTab[]) null));
        assertEquals(0, reader.nodes("form-action").size());
    }

    // --- Leaving -------------------------------------------------------------------------------------

    @Test
    @DisplayName("changes on a tab behind are asked about, and Keep editing leaves the reader on theirs")
    void keepEditing() {
        reader.type("User", "anna");
        reader.clickTab("Files");
        reader.field("Pattern").requestFocus();
        outside.requestFocus();
        choice = Choice.KEEP_EDITING;
        form.leave(() -> asked.add("next"));
        assertEquals(List.of("Changed: User"), questions);
        assertEquals(List.of(), asked);
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Pattern"), focusOwner());

        host.setValue("archive.example.org");
        reader.type("Pattern", "*.csv");
        reader.type("Folder", "/new");
        form.leave(() -> asked.add("next"));
        assertEquals("Changed: 4 fields in Connection, Files", questions.getLast(), "as the footer says it");
    }

    @Test
    @DisplayName("Save with an error on a tab behind leads the reader there, and nothing else happens")
    void saveWithAnErrorBehind() {
        host.setValue("");
        reader.clickTab("Files");
        reader.type("Pattern", "*.csv");
        outside.requestFocus();
        choice = Choice.SAVE;
        form.leave(() -> asked.add("next"));
        assertEquals(List.of(), asked);
        assertEquals(List.of("[Connection] 1", "Files \u2022"), reader.tabs());
        assertSame(reader.field("Host"), focusOwner());
        assertEquals("Not saved yet, please check: Connection: [Host]", reader.notice());

        reader.type("Host", "archive.example.org");
        form.save();
        answer(FormAnswer.done());
        assertEquals(List.of("save archive.example.org /out"), asked, "the way out was given up");
    }

    @Test
    @DisplayName("Save and Discard of changes on a tab behind go on, and another record begins with the first tab")
    void goOn() {
        Runnable next = () -> {
            asked.add("next");
            open();
        };
        reader.type("User", "anna");
        reader.clickTab("Files");
        choice = Choice.DISCARD;
        form.leave(next);
        assertEquals(List.of("next"), asked);
        assertEquals("", reader.text("User"));
        assertEquals("Connection", reader.frontTab());

        reader.type("User", "ben");
        reader.clickTab("Files");
        choice = Choice.SAVE;
        form.leave(next);
        assertEquals("Files", reader.frontTab());
        answer(FormAnswer.done());
        assertEquals(List.of("next", "save files.example.org /out", "next"), asked);
        assertEquals("Connection", reader.frontTab());
        assertFalse(form.isChanged());
    }

    // --- The form's focus ----------------------------------------------------------------------------

    @Test
    @DisplayName("the focus of the form is the reader's field on the tab in front, or the first one of a new record")
    void focusOfTheForm() {
        reader.field("User").requestFocus();
        reader.clickTab("Files");
        reader.field("Pattern").requestFocus();
        outside.requestFocus();
        form.requestFocus();
        assertEquals("Files", reader.frontTab());
        assertSame(reader.field("Pattern"), focusOwner());

        outside.requestFocus();
        form.openNew(() -> { });
        assertSame(outside, focusOwner(), "opening alone leaves the focus where it is");
        form.requestFocus();
        assertEquals("Connection", reader.frontTab());
        assertSame(reader.field("Host"), focusOwner());

        reader.field("User").requestFocus();
        form.openNew(() -> { });
        form.requestFocus();
        assertSame(reader.field("Host"), focusOwner(), "a new record begins at its beginning");
        reader.clickTab("Files");
        assertSame(reader.field("Folder"), focusOwner());
    }

    @Test
    @DisplayName("on a tab without a field the focus of the form is its page, so that the keys of the tabs go on")
    void focusWithoutAField() {
        FormTab empty = form.addTab("Schedule");
        reader.layOut();
        reader.clickTab(empty.getTitle());
        outside.requestFocus();
        form.requestFocus();
        assertSame(reader.scroll(), focusOwner());
    }
}
