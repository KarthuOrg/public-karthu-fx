package org.karthu.fx.showcase.viewmodel;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import org.karthu.fx.components.TwinColumnSelector;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.DateInput;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormAnswer;
import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.FormSection;
import org.karthu.fx.form.FormTab;
import org.karthu.fx.form.NodeInput;
import org.karthu.fx.form.PasswordInput;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.form.TextInput;
import org.karthu.fx.showcase.viewmodel.Permission.Area;
import org.karthu.fx.showcase.viewmodel.Permission.Right;
import org.karthu.fx.showcase.viewmodel.User.Role;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The form of a user on the form's page, described the way an application describes one: three tabs, two controls that
 * are no form inputs, a table of ticks and a choice in two columns, a role that sets the ticks and follows them, a
 * last day that goes by the first one, a password that only a new user has to have, and a user name that the server
 * may refuse.
 */
final class UserForm implements RecordForm<User> {

    private static final List<String> GROUPS =
            List.of("Accounting", "Logistics", "Management", "Purchasing", "Sales", "Support");
    private static final Pattern USER_NAME = Pattern.compile("[a-z0-9.]+");
    private static final int SHORTEST_PASSWORD = 8;

    private final Form form = new Form();
    private final FormEntry<String> firstName;
    private final FormEntry<String> lastName;
    private final FormEntry<String> mail;
    private final FormEntry<String> language;
    private final FormEntry<String> userName;
    private final FormEntry<String> password;
    private final FormEntry<Boolean> maySignIn;
    private final FormEntry<LocalDate> from;
    private final FormEntry<LocalDate> until;
    private final FormEntry<Role> role;
    private final FormEntry<Set<Permission>> permissions;
    private final FormEntry<List<String>> groups;
    private final FormEntry<Boolean> failedTransfers;
    private final FormEntry<Boolean> weeklyReport;
    private final FormEntry<Boolean> toOtherMail;
    private final FormEntry<String> otherMail;

    /**
     * Describes the form.
     *
     * @param server stores a user
     */
    UserForm(UserServer server) {
        FormTab who = form.addTab("Person");
        ComboInput<String> languageInput = new ComboInput<>();
        languageInput.getItems().setAll("English", "German", "French");
        languageInput.setValue("English");
        FormSection person = who.addSection("Person", "As it stands in lists and mails.");
        firstName = person.add("First name", 3, new TextInput()).required();
        lastName = person.add("Last name", 3, new TextInput()).required();
        mail = person.add("E-mail", 4, new TextInput()).required().error(ConnectionRules::mailProblem)
                .help("The invitation and a forgotten password go there.");
        language = person.add("Language", 2, languageInput);

        PasswordInput passwordInput = new PasswordInput();
        passwordInput.setRevealAllowed(true);
        SwitchInput maySignInInput = new SwitchInput();
        maySignInInput.setValue(true);
        FormSection account = who.addSection("Account", "How and how long the person signs in.");
        userName = account.add("User name", 3, new TextInput()).required()
                .error(name -> USER_NAME.matcher(name).matches() ? null
                        : "takes small letters, digits and dots only")
                .help("Small letters, digits and dots, such as `anna.keller`.");
        password = account.add("Password", 3, passwordInput).requiredWhen(form::isNewRecord)
                .error(typed -> typed.length() < SHORTEST_PASSWORD
                        ? "needs at least " + SHORTEST_PASSWORD + " characters" : null)
                .help("A new user needs one. Later: empty to leave it as it is.");
        maySignIn = account.add("May sign in", 6, maySignInInput);
        from = account.add("From", 3, new DateInput());
        until = account.add("Until", 3, new DateInput())
                .error(end -> from.getValue() != null && end.isBefore(from.getValue())
                        ? "lies before the first day" : null)
                .help("Empty: without an end.");

        FormTab what = form.addTab("Permissions");
        ComboInput<Role> roleInput = new ComboInput<>();
        roleInput.getItems().setAll(Role.values());
        roleInput.setValue(Role.VIEWER);
        PermissionTable table = new PermissionTable();
        table.permissionsProperty().set(Role.VIEWER.getPermissions());
        FormSection rights = what.addSection("Role", """
                A role sets the ticks. Each tick can be changed, and the role is *Custom* then.

                > *Administer* of the users includes the right to change these permissions.""");
        role = rights.add("Role", 3, roleInput).required()
                .warning(chosen -> chosen == Role.ADMINISTRATOR ? "may change everybody's permissions" : null);
        NodeInput<Set<Permission>> tableInput = new NodeInput<>(table, table.permissionsProperty());
        tableInput.setDisabledWhenReadOnly(false);
        table.readOnlyProperty().bind(tableInput.readOnlyProperty());
        permissions = rights.add("Per area", 6, tableInput).required()
                .error(UserForm::permissionProblem);
        groups = what.addSection("Groups", """
                The person sees the records of these groups, at the start those of the first.""")
                .add("Groups", 6, groupInput()).hideLabel();

        SwitchInput failedInput = new SwitchInput();
        failedInput.setValue(true);
        FormSection mails = form.addTab("Notifications")
                .addSection("Mails", "What the person hears without asking.");
        failedTransfers = mails.add("Failed transfers", 6, failedInput);
        weeklyReport = mails.add("A report every Monday", 6, new SwitchInput());
        toOtherMail = mails.add("To another address than the person's", 6, new SwitchInput());
        otherMail = mails.add("Address", 6, new TextInput()).required().showWhen(toOtherMail::getValue)
                .error(ConnectionRules::mailProblem);

        // The two follow each other, and come to rest at once: a role sets its own ticks, and those are the role's.
        roleInput.valueProperty().addListener((observable, before, chosen) -> roleChosen(chosen));
        table.permissionsProperty().addListener((observable, before, ticked) -> role.setValue(Role.of(ticked)));
        form.setOnSave(() -> server.store(read(FieldValues.ofAll())).thenApply(this::answer));
    }

    private void roleChosen(Role chosen) {
        if (chosen != null && chosen != Role.CUSTOM) {
            permissions.setValue(chosen.getPermissions());
        }
    }

    /** Who changes something somewhere has to see it. */
    private static String permissionProblem(Set<Permission> ticked) {
        String unseen = ticked.stream().map(Permission::area).distinct()
                .filter(area -> !ticked.contains(new Permission(area, Right.READ)))
                .sorted().map(Area::toString).collect(Collectors.joining(", "));
        return unseen.isEmpty() ? null : "needs Read for " + unseen + ", too";
    }

    /** The choice in two columns tells of its value in a list of its own, so a property goes between the two. */
    private static NodeInput<List<String>> groupInput() {
        TwinColumnSelector<String> selector = new TwinColumnSelector<>();
        selector.setAvailableHeader("Groups");
        selector.setSelectedHeader("Member of");
        selector.setReorderable(true);
        selector.setPrefHeight(280);
        selector.setItems(GROUPS, List.of());
        ObjectProperty<List<String>> chosen = new SimpleObjectProperty<>(List.of());
        selector.getSelectedItems().addListener((ListChangeListener<String>) change ->
                chosen.set(List.copyOf(selector.getSelectedItems())));
        chosen.addListener((observable, before, now) -> {
            if (!selector.getSelectedItems().equals(now)) {
                selector.setItems(GROUPS, now);
            }
        });
        // The selector has no way to be read-only, and who cannot choose needs no list to choose from.
        ListView<String> groups = new ListView<>();
        groups.getStyleClass().add("user-groups");
        groups.setAccessibleText("Member of");
        groups.setPlaceholder(new Label("None"));
        groups.setPrefHeight(120);
        groups.setStyle("-fx-border-color: -fx-control-border; -fx-border-width: 1; -fx-border-radius: 3;");
        chosen.addListener((observable, before, now) -> groups.getItems().setAll(now));
        NodeInput<List<String>> input = new NodeInput<>(new StackPane(selector, groups), chosen);
        input.setDisabledWhenReadOnly(false);
        showWhile(input.readOnlyProperty(), groups);
        showWhile(input.readOnlyProperty().not(), selector);
        return input;
    }

    private static void showWhile(ObservableValue<Boolean> shown, Node node) {
        node.visibleProperty().bind(shown);
        node.managedProperty().bind(shown);
    }

    /** Says what the server answered: about a field at that field, and about everything else above the buttons. */
    private FormAnswer answer(UserServer.Answer answer) {
        return switch (answer) {
            case DONE -> FormAnswer.done();
            case NAME_TAKEN -> FormAnswer.failed(userName, "belongs to somebody else already");
            case PASSWORD_REFUSED -> FormAnswer.failed(password, "was not accepted by the server");
            case NOBODY -> FormAnswer.failed("No server answers.");
        };
    }

    @Override
    public Form getForm() {
        return form;
    }

    @Override
    public void open(User user) {
        form.open(() -> {
            firstName.setValue(user.person().firstName());
            lastName.setValue(user.person().lastName());
            mail.setValue(user.person().mail());
            language.setValue(user.person().language());
            userName.setValue(user.account().userName());
            password.setValue(user.account().password());
            maySignIn.setValue(user.account().maySignIn());
            from.setValue(user.account().from());
            until.setValue(user.account().until());
            // Before the role, which follows the ticks: one that says Custom would not stay it.
            permissions.setValue(user.permissions());
            role.setValue(user.role());
            groups.setValue(user.groups());
            failedTransfers.setValue(user.notifications().failedTransfers());
            weeklyReport.setValue(user.notifications().weeklyReport());
            toOtherMail.setValue(!user.notifications().otherMail().isEmpty());
            otherMail.setValue(user.notifications().otherMail());
        });
    }

    @Override
    public void openNew() {
        form.openNew(() -> { });
    }

    @Override
    public User asGivenOut(User user) {
        return user.withoutPassword();
    }

    @Override
    public User read(FieldValues<User> values) {
        return new User(
                new User.Person(
                        values.of(firstName, stored -> stored.person().firstName()),
                        values.of(lastName, stored -> stored.person().lastName()),
                        values.of(mail, stored -> stored.person().mail()),
                        values.of(language, stored -> stored.person().language())),
                new User.Account(
                        values.of(userName, stored -> stored.account().userName()),
                        values.of(password, stored -> stored.account().password()),
                        values.of(maySignIn, stored -> stored.account().maySignIn()),
                        values.of(from, stored -> stored.account().from()),
                        values.of(until, stored -> stored.account().until())),
                values.of(role, User::role),
                values.of(permissions, User::permissions),
                values.of(groups, User::groups),
                new User.Notifications(
                        values.of(failedTransfers, stored -> stored.notifications().failedTransfers()),
                        values.of(weeklyReport, stored -> stored.notifications().weeklyReport()),
                        values.of(otherMail, stored -> stored.notifications().otherMail())));
    }
}
