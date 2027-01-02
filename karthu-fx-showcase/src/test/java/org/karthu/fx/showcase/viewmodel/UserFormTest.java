package org.karthu.fx.showcase.viewmodel;

import javafx.application.Platform;
import javafx.event.EventType;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.components.TwinColumnSelector;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.DateInput;
import org.karthu.fx.form.FieldMessage;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormDialog;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.showcase.viewmodel.FormShowcaseViewModel.Entry;
import org.karthu.fx.showcase.viewmodel.Permission.Area;
import org.karthu.fx.showcase.viewmodel.Permission.Right;
import org.karthu.fx.showcase.viewmodel.User.Role;
import org.karthu.fx.theme.ThemeManager;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The form of a user as somebody fills it in, beside the list and in the dialog of a new one: a role that sets the
 * ticks of a table, groups chosen in two columns, two days that go together and a user name only the server can judge.
 */
class UserFormTest {

    /** What the server has not done yet. */
    private final Deque<Runnable> server = new ArrayDeque<>();
    private FormShowcaseViewModel<User> viewModel;
    private Form form;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    @BeforeEach
    void createPage() {
        viewModel = FormShowcaseViewModel.users(server::add);
        form = viewModel.getForm();
        ThemeManager.apply(new Scene(form));
        form.resize(900, 700);
        layOut();
    }

    @Test
    @DisplayName("a role sets the ticks, a changed tick makes the role Custom, and changed back it is the role again")
    void roleAndTicks() {
        assertEquals(List.of("Person", "Permissions", "Notifications"), tabs());
        click(tab("Permissions"));
        assertEquals(Role.VIEWER, role().getValue());
        assertEquals(Role.VIEWER.getPermissions(), ticked());

        role().setValue(Role.EDITOR);
        assertEquals(Role.EDITOR.getPermissions(), ticked());
        assertEquals("Changed: Role, Per area", status());

        tick(Area.USERS, Right.READ).fire();
        assertEquals(Role.CUSTOM, role().getValue());
        Set<Permission> more = new HashSet<>(Role.EDITOR.getPermissions());
        more.add(new Permission(Area.USERS, Right.READ));
        assertEquals(more, ticked(), "the other ticks stay");
        tick(Area.USERS, Right.READ).fire();
        assertEquals(Role.EDITOR, role().getValue());

        role().setValue(Role.CUSTOM);
        assertEquals(Role.EDITOR.getPermissions(), ticked(), "Custom says nothing about the ticks");

        button("form-discard").fire();
        assertEquals(Role.VIEWER, role().getValue());
        assertEquals(Role.VIEWER.getPermissions(), ticked());
        assertEquals("No changes", status());
    }

    @Test
    @DisplayName("an administrator is said to be one, and nobody gets a right in an area they cannot see")
    void permissionRules() {
        click(tab("Permissions"));
        goTo("Role");
        role().setValue(Role.ADMINISTRATOR);
        tick(Area.CONNECTIONS, Right.READ).requestFocus();
        assertEquals(List.of("may change everybody's permissions"), messages("Role"));

        // The table is one field: on its way through the ticks the reader is still in it.
        tick(Area.REPORTS, Right.READ).fire();
        tick(Area.REPORTS, Right.WRITE).requestFocus();
        assertEquals(List.of(), messages("Per area"));
        part("Groups", TextInputControl.class).requestFocus();
        assertEquals(List.of("needs Read for Reports, too"), messages("Per area"));
        tick(Area.MAIL_TEMPLATES, Right.READ).fire();
        assertEquals(List.of("needs Read for Mail templates, Reports, too"), messages("Per area"));
    }

    @Test
    @DisplayName("a link to the ticks goes to the first of them, wherever the reader is")
    void linkToTheTicks() {
        for (Right right : Right.values()) {
            for (Area area : Area.values()) {
                if (tick(area, right).isSelected()) {
                    tick(area, right).fire();
                }
            }
        }
        assertEquals(Set.of(), ticked());
        type("First name", "");
        form.save();
        assertNull(server.poll());
        assertEquals("Not saved yet, please check: Person: First name, Permissions: Per area", notice());
        assertEquals("Person", front());

        link("Per area").fire();
        layOut();
        assertEquals("Permissions", front());
        assertSame(tick(Area.CONNECTIONS, Right.READ), form.getScene().getFocusOwner());
        assertEquals(List.of("is required"), messages("Per area"));
        assertEquals("Connections, Read", tick(Area.CONNECTIONS, Right.READ).getAccessibleText());
        tick(Area.CONNECTIONS, Right.READ).fire();
        assertEquals(List.of(), messages("Per area"));
    }

    @Test
    @DisplayName("groups go from one column to the other and back, and the first is the one the person starts with")
    void groups() {
        click(tab("Permissions"));
        TwinColumnSelector<String> selector = groupSelector();
        assertEquals(List.of("Sales", "Support"), List.copyOf(selector.getSelectedItems()));
        assertEquals(List.of("Accounting", "Logistics", "Management", "Purchasing"),
                List.copyOf(selector.getAvailableItems()));
        assertFalse(label("Groups").isVisible(), "the columns have headings");

        ListView<?> available = part("Groups", ListView.class);
        available.getSelectionModel().select(1);
        Button add = part("Groups", Button.class);
        add.requestFocus();
        add.fire();
        assertEquals("Changed: Groups", status());
        form.save();
        server.remove().run();
        assertEquals(List.of("Sales", "Support", "Logistics"), viewModel.getEntries().getFirst().getRecord().groups());

        viewModel.show(viewModel.getEntries().get(1));
        assertEquals(List.of("Logistics"), List.copyOf(selector.getSelectedItems()));
        assertEquals("No changes", status());
        viewModel.show(viewModel.getEntries().get(2));
        assertEquals(List.of(), List.copyOf(selector.getSelectedItems()));
    }

    @Test
    @DisplayName("an end before the first day is an error at Until, which either of the two days puts right")
    void untilBeforeFrom() {
        day("From").setDate(LocalDate.of(2026, 5, 1));
        goTo("Until");
        day("Until").setDate(LocalDate.of(2026, 4, 30));
        goTo("User name");
        assertEquals(List.of("lies before the first day"), messages("Until"));
        assertEquals(List.of(), messages("From"));
        form.save();
        assertEquals("Not saved yet, please check: Person: Until", notice());

        day("From").setDate(LocalDate.of(2026, 4, 30));
        assertEquals(List.of(), messages("Until"));
        day("From").setDate(null);
        assertEquals(List.of(), messages("Until"), "from the start on");
    }

    @Test
    @DisplayName("every user comes out of the form as they went in, and so does one with ticks of their own")
    void recordsPassUnchanged() {
        Entry<User> anna = viewModel.getEntries().getFirst();
        click(tab("Permissions"));
        tick(Area.USERS, Right.READ).fire();
        form.save();
        server.remove().run();
        assertEquals(Role.CUSTOM, anna.getRecord().role());
        assertEquals(4, anna.getRecord().permissions().size());
        click(tab("Person"));

        for (Entry<User> entry : viewModel.getEntries()) {
            User before = entry.getRecord();
            viewModel.show(entry);
            assertFalse(form.isChanged(), before.name());
            type("First name", "Somebody");
            form.save();
            server.remove().run();
            assertEquals("Somebody " + before.person().lastName(), entry.nameProperty().getValue());
            type("First name", before.person().firstName());
            form.save();
            server.remove().run();
            assertEquals(before, entry.getRecord());
        }
    }

    @Test
    @DisplayName("a role that says Custom stays one, also with just the ticks of another role")
    void customWithTheTicksOfARole() {
        Entry<User> anna = viewModel.getEntries().getFirst();
        role().setValue(Role.EDITOR);
        role().setValue(Role.CUSTOM);
        form.save();
        server.remove().run();
        viewModel.show(viewModel.getEntries().get(2));
        viewModel.show(anna);
        assertEquals(Role.CUSTOM, role().getValue());
        assertEquals(Role.EDITOR.getPermissions(), ticked());

        role().setValue(Role.VIEWER);
        button("form-discard").fire();
        assertEquals(Role.CUSTOM, role().getValue());
        assertEquals(Role.EDITOR.getPermissions(), ticked());
    }

    @Test
    @DisplayName("a stored user needs no password: one that is typed goes to the server and is not in the form again")
    void passwordOfAStoredUser() {
        assertFalse(row("Password").isRequired());
        type("Password", "short");
        goTo("User name");
        assertEquals(List.of("needs at least 8 characters"), messages("Password"));
        type("Password", "sample-654");
        viewModel.setServerAnswer(ServerAnswer.WRONG_PASSWORD);
        form.save();
        server.remove().run();
        assertEquals("Not saved: Person: Password", notice());
        assertEquals(List.of("was not accepted by the server"), messages("Password"));
        assertFocus("Password");

        viewModel.setServerAnswer(ServerAnswer.NOBODY);
        form.save();
        server.remove().run();
        assertEquals("Not saved: No server answers.", notice());

        viewModel.setServerAnswer(ServerAnswer.DONE);
        form.save();
        server.remove().run();
        assertFalse(form.isChanged());
        viewModel.show(viewModel.getEntries().get(1));
        viewModel.show(viewModel.getEntries().get(0));
        assertEquals("", ((TextInputControl) row("Password").getInput().getFocusTarget()).getText());
    }

    @Test
    @DisplayName("the mails go to another address only while somebody asks for one")
    void otherAddress() {
        click(tab("Notifications"));
        assertFalse(row("Address").isVisible());
        ((SwitchInput) row("To another address than the person's").getInput()).setValue(true);
        layOut();
        type("Address", "office");
        goTo("Failed transfers");
        assertEquals(List.of("is no e-mail address"), messages("Address"));
        type("Address", "office@example.org");
        form.save();
        server.remove().run();
        assertEquals(new User.Notifications(true, false, "office@example.org"),
                viewModel.getEntries().getFirst().getRecord().notifications());
    }

    @Test
    @DisplayName("New user in a dialog: what is missing, a name that is taken, and the user in the list")
    void newUser() throws Exception {
        onFxThread(() -> {
            FormDialog dialog = viewModel.newDialog(null);
            form = dialog.getForm();
            layOut();
            assertEquals("New user", dialog.getTitle());
            assertEquals("Create user", button("form-save").getText());
            assertTrue(row("Password").isRequired());
            assertEquals(Role.VIEWER, role().getValue());
            assertEquals(Role.VIEWER.getPermissions(), ticked());

            button("form-save").fire();
            assertEquals("Not saved yet, please check: Person: First name, Last name, E-mail, User name, Password",
                    notice());
            assertFocus("First name");

            type("First name", "Dora");
            type("Last name", "Lind");
            type("E-mail", "dora.lind@example.org");
            type("User name", "Anna.Keller");
            assertEquals(List.of("takes small letters, digits and dots only"), messages("User name"));
            type("User name", "anna.keller");
            type("Password", "sample-987");
            click(tab("Notifications"));
            button("form-save").fire();
            assertEquals("Saving ...", status());
            server.remove().run();

            assertFalse(dialog.isSaved());
            assertEquals("Not saved: Person: User name", notice());
            assertEquals("Person", front());
            assertFocus("User name");
            assertEquals(List.of("belongs to somebody else already"), messages("User name"));
            assertEquals(3, viewModel.getEntries().size());

            type("User name", "dora.lind");
            assertEquals(List.of(), messages("User name"));
            button("form-save").fire();
            server.remove().run();
            assertTrue(dialog.isSaved());
            assertEquals(new User(new User.Person("Dora", "Lind", "dora.lind@example.org", "English"),
                            new User.Account("dora.lind", "", true, null, null), Role.VIEWER,
                            Role.VIEWER.getPermissions(), List.of(), new User.Notifications(true, false, "")),
                    viewModel.getEntries().getLast().getRecord());
            assertEquals(4, viewModel.getEntries().size());
        });
    }

    @Test
    @DisplayName("in a read-only form the ticks and the groups are read as they are, and nothing changes them")
    void readOnly() {
        form.setReadOnly(true);
        click(tab("Permissions"));
        assertEquals(Role.VIEWER.getPermissions(), ticked());
        CheckBox tick = tick(Area.USERS, Right.READ);
        assertFalse(tick.isDisabled(), "greyed out it is hard to read");
        tick.requestFocus();
        assertSame(tick, form.getScene().getFocusOwner(), "the keys still go through the ticks");
        tick.fire();
        assertEquals(Role.VIEWER.getPermissions(), ticked());

        assertFalse(groupSelector().isVisible(), "there is nothing to choose");
        ListView<?> groups = (ListView<?>) row("Groups").lookup(".user-groups");
        assertTrue(groups.isVisible() && !groups.isDisabled());
        assertEquals(List.of("Sales", "Support"), List.copyOf(groups.getItems()));
        viewModel.show(viewModel.getEntries().get(2));
        assertEquals(List.of(), List.copyOf(groups.getItems()));
        assertEquals("None", ((Label) groups.getPlaceholder()).getText());

        form.setReadOnly(false);
        viewModel.show(viewModel.getEntries().getFirst());
        layOut();
        assertTrue(groupSelector().isVisible());
        assertFalse(groups.isVisible());
        tick.fire();
        assertEquals("Changed: Role, Per area", status());
    }

    @Test
    @DisplayName("without the footer a role applies and then the ticks that follow it, and a password is not told")
    void appliedAtOnce() {
        form.setFooterVisible(false);
        role().setValue(Role.EDITOR);
        User user = viewModel.getEntries().getFirst().getRecord();
        assertEquals(Role.EDITOR, user.role());
        assertEquals(Role.EDITOR.getPermissions(), user.permissions());
        assertEquals("Applied last: Per area, 9 chosen", viewModel.lastAppliedProperty().get());

        type("Password", "correct horse battery staple");
        goTo("User name");
        assertEquals("Applied last: Password", viewModel.lastAppliedProperty().get());
        assertEquals("", viewModel.getEntries().getFirst().getRecord().account().password());
        assertNull(server.poll(), "settings of the program itself need no server");
    }

    // --- Support -------------------------------------------------------------------------------------

    private void layOut() {
        form.applyCss();
        form.layout();
    }

    @SuppressWarnings("unchecked")
    private ComboInput<Role> role() {
        return (ComboInput<Role>) row("Role").getInput();
    }

    private DateInput day(String label) {
        return (DateInput) row(label).getInput();
    }

    private CheckBox tick(Area area, Right right) {
        return row("Per area").lookupAll(".check-box").stream().map(CheckBox.class::cast)
                .filter(box -> box.getAccessibleText().equals(area + ", " + right)).findFirst().orElseThrow();
    }

    private Set<Permission> ticked() {
        Set<Permission> ticked = new HashSet<>();
        for (Area area : Area.values()) {
            for (Right right : Right.values()) {
                if (tick(area, right).isSelected()) {
                    ticked.add(new Permission(area, right));
                }
            }
        }
        return ticked;
    }

    @SuppressWarnings("unchecked")
    private TwinColumnSelector<String> groupSelector() {
        return (TwinColumnSelector<String>) row("Groups").lookup(".twin-column");
    }

    /** The first part of a kind in a field. */
    private <T extends Node> T part(String label, Class<T> kind) {
        T part = firstPart(row(label).getInput().getNode(), kind);
        assertNotNull(part);
        return part;
    }

    private static <T extends Node> T firstPart(Node node, Class<T> kind) {
        if (kind.isInstance(node)) {
            return kind.cast(node);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                T part = firstPart(child, kind);
                if (part != null) {
                    return part;
                }
            }
        }
        return null;
    }

    private void goTo(String label) {
        row(label).getInput().getFocusTarget().requestFocus();
    }

    /** Goes into a field and types a text in place of the one that is there. */
    private void type(String label, String text) {
        TextInputControl field = (TextInputControl) row(label).getInput().getFocusTarget();
        field.requestFocus();
        assertSame(field, form.getScene().getFocusOwner(), label + " takes the focus");
        field.selectAll();
        field.replaceSelection(text);
        layOut();
    }

    private void click(Node node) {
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED)) {
            node.fireEvent(new MouseEvent(type, 2, 2, 2, 2, MouseButton.PRIMARY, 1, false, false, false, false,
                    type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null));
        }
        layOut();
    }

    private void assertFocus(String label) {
        assertSame(row(label).getInput().getFocusTarget(), form.getScene().getFocusOwner(), label);
    }

    /** What a screen reader says of each tab. */
    private List<String> tabs() {
        return form.lookupAll(".form-tabs .tab").stream()
                .map(tab -> (String) tab.queryAccessibleAttribute(AccessibleAttribute.TEXT)).toList();
    }

    private Node tab(String title) {
        return form.lookupAll(".form-tabs .tab").stream()
                .filter(tab -> ((Labeled) tab.lookup(".form-tab-title")).getText().equals(title))
                .findFirst().orElseThrow();
    }

    /** The title of the tab in front. */
    private String front() {
        return ((Labeled) form.lookup(".form-tabs .tab:selected .form-tab-title")).getText();
    }

    private String notice() {
        String said = form.lookup(".form-notice-box").getAccessibleText();
        return form.lookup(".form-notice").isVisible() ? said : "";
    }

    private Hyperlink link(String label) {
        return form.lookupAll(".form-notice-link").stream().map(Hyperlink.class::cast)
                .filter(link -> link.getText().equals(label)).findFirst().orElseThrow();
    }

    private Button button(String styleClass) {
        return (Button) form.lookup("." + styleClass);
    }

    private String status() {
        return ((Label) form.lookup(".form-status")).getText();
    }

    private List<String> messages(String label) {
        return row(label).getMessages().stream().map(FieldMessage::text).toList();
    }

    private Node label(String label) {
        return row(label).lookup(".form-field-label");
    }

    private FormField row(String label) {
        return form.lookupAll(".form-field").stream().map(FormField.class::cast)
                .filter(row -> row.getLabel().equals(label)).findFirst().orElseThrow();
    }

    /** A dialog's window is made on the toolkit's thread. */
    private static void onFxThread(Runnable test) throws Exception {
        FutureTask<Void> task = new FutureTask<>(test, null);
        Platform.runLater(task);
        task.get(30, TimeUnit.SECONDS);
    }
}
