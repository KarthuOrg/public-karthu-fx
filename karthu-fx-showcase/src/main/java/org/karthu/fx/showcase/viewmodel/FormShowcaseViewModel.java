package org.karthu.fx.showcase.viewmodel;

import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Window;
import javafx.util.Duration;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormDialog;
import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.PasswordInput;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What stands behind an example of the form's page: the records of the list, the form that shows one of them, and a
 * pretended server that takes a moment to store it or to try it out, and answers as the reader chose. A new record
 * stands in the list from the start and leaves it when the reader gives it up. Nothing is stored outside the page, and
 * no server is asked.
 *
 * @param <R> the kind of the records
 */
public final class FormShowcaseViewModel<R extends NamedRecord> {

    /** How long the pretended server takes. */
    private static final Duration SERVER_TIME = Duration.millis(900);

    /**
     * A record of the list, which keeps its place there while what it holds is replaced.
     *
     * @param <R> the kind of the record
     */
    public static final class Entry<R extends NamedRecord> {

        private final ObjectProperty<R> record = new SimpleObjectProperty<>(this, "record");
        private final ObservableValue<String> name;

        /**
         * Creates an entry.
         *
         * @param stored  what is stored, null for a new record
         * @param newName what a new record is called
         */
        private Entry(R stored, String newName) {
            // A new record whose values apply by themselves may be there before it has a name.
            name = record.map(held -> held.name().isBlank() ? null : held.name()).orElse(newName);
            record.set(stored);
        }

        /**
         * What the list calls the record: its name as it is stored, and for a new one what it is.
         *
         * @return the name
         */
        public ObservableValue<String> nameProperty() {
            return name;
        }

        /**
         * Returns what is stored.
         *
         * @return the record, null for a new one
         */
        public R getRecord() {
            return record.get();
        }

        /**
         * What is stored, which a save replaces; null until a new record is stored.
         *
         * @return the record property
         */
        public ReadOnlyObjectProperty<R> recordProperty() {
            return record;
        }
    }

    /**
     * What an example calls a new record.
     *
     * @param newName      on the button that adds one beside the form, and in the list until it is stored
     * @param dialogTitle  the title of a dialog for one
     * @param dialogButton the main button there
     */
    private record Wording(String newName, String dialogTitle, String dialogButton) {
    }

    private final ObservableList<Entry<R>> entries = FXCollections.observableArrayList();
    /** The entry the form shows. */
    private final ReadOnlyObjectWrapper<Entry<R>> shown = new ReadOnlyObjectWrapper<>(this, "shown");
    private final ObjectProperty<ServerAnswer> serverAnswer =
            new SimpleObjectProperty<>(this, "serverAnswer", ServerAnswer.DONE);
    private final Wording wording;
    /** Describes the form, for the window and once more for each dialog. */
    private final Function<PretendedServer, RecordForm<R>> description;
    private final RecordForm<R> recordForm;
    private final Consumer<Runnable> server;
    private final ReadOnlyStringWrapper lastApplied =
            new ReadOnlyStringWrapper(this, "lastApplied", "Nothing applied yet");
    /** What the new record in the form began with, null before there was one. */
    private R started;

    /**
     * Creates an example and shows the first of its records.
     *
     * @param wording     what a new record is called
     * @param description describes the form for the server it gets
     * @param stored      the records
     * @param server      runs what the server does, once it is its time
     */
    private FormShowcaseViewModel(Wording wording, Function<PretendedServer, RecordForm<R>> description,
                                  List<R> stored, Consumer<Runnable> server) {
        this.wording = wording;
        this.description = description;
        this.server = server;
        recordForm = description.apply(new PretendedServer(shown::get));
        getForm().setOnApplied(this::apply);
        stored.forEach(held -> entries.add(new Entry<>(held, wording.newName())));
        show(entries.get(0));
    }

    /**
     * Creates the example of the mail servers: a form of one page. The server takes a moment.
     *
     * @return the example
     */
    public static FormShowcaseViewModel<MailConnection> mailServers() {
        return mailServers(FormShowcaseViewModel::afterAMoment);
    }

    /**
     * Creates the example of the mail servers with a server of its own time.
     *
     * @param server runs what the server does, once it is its time
     */
    static FormShowcaseViewModel<MailConnection> mailServers(Consumer<Runnable> server) {
        Wording wording = new Wording("New mail server", "New mail connection", "Create connection");
        return new FormShowcaseViewModel<>(wording, MailForm::new, List.of(
                new MailConnection("Mail dispatch", "smtp.example.org", 587, "STARTTLS", true,
                        "noreply@example.org", "sample-456", "Example Ltd", "noreply@example.org", "", Map.of()),
                new MailConnection("Newsletter", "mail.example.net", 2525, "SSL/TLS", true,
                        "news", "sample-789", "Example News", "news@example.net", "office@example.org", Map.of()),
                new MailConnection("Printers in the office", "10.0.0.25", 25, "None", false,
                        "", "", "Printer", "printer@example.org", "", Map.of())), server);
    }

    /**
     * Creates the example of the SFTP connections: a form with tabs. The server takes a moment.
     *
     * @return the example
     */
    public static FormShowcaseViewModel<SftpConnection> sftpConnections() {
        return sftpConnections(FormShowcaseViewModel::afterAMoment);
    }

    /**
     * Creates the example of the SFTP connections with a server of its own time.
     *
     * @param server runs what the server does, once it is its time
     */
    static FormShowcaseViewModel<SftpConnection> sftpConnections(Consumer<Runnable> server) {
        Wording wording = new Wording("New connection", "New SFTP connection", "Create connection");
        return new FormShowcaseViewModel<>(wording, SftpForm::new, List.of(
                new SftpConnection("Supplier North",
                        new SftpConnection.Server("sftp.supplier-north.example", 22),
                        new SftpConnection.SignIn("import", SftpForm.PASSWORD, "sample-123", "", "",
                                "SHA256:9Yc3xJ2b0mQvTnE7rWkq5uD1hZpLs8aGfXoV4iRt6NM"),
                        new SftpConnection.Advanced(30, 3, "UTF-8", false, "", null),
                        new SftpConnection.Files("/out/orders", "data/in/north", SftpForm.MOVE, "/out/done", "*.csv", 0,
                                false),
                        new SftpConnection.Schedule(true, "0 6 * * 1-5", 10, true, "it@example.org"), Map.of()),
                new SftpConnection("Archive",
                        new SftpConnection.Server("archive.example.org", 22),
                        new SftpConnection.SignIn("backup", SftpForm.PRIVATE_KEY, "", "keys/id_ed25519", "", ""),
                        new SftpConnection.Advanced(120, 3, "ISO-8859-1", true, "proxy.example.org", 3128),
                        new SftpConnection.Files("/archive", "data/archive", SftpForm.LEAVE, "", "*", 15, true),
                        new SftpConnection.Schedule(false, "", 10, false, ""), Map.of()),
                // Most of it comes from variables, and the one of its folder is gone.
                new SftpConnection("Warehouse",
                        new SftpConnection.Server("", null),
                        new SftpConnection.SignIn("warehouse", SftpForm.PASSWORD, "", "", "",
                                "SHA256:4Tn8wB1kLz7vQeR2yHs6uXcJ9pMd3aGfKoV5iNt0WqE"),
                        new SftpConnection.Advanced(30, 3, "UTF-8", false, "", null),
                        new SftpConnection.Files("", "data/warehouse", SftpForm.LEAVE, "", "*", 0, false),
                        new SftpConnection.Schedule(true, "", 10, false, ""),
                        Map.of("Host", "archive.host", "Port", "sftp.port", "Password", "archive.password",
                                "Remote folder", "warehouse.folder", "Times", "every.night"))), server);
    }

    /**
     * Creates the example of the users: a form with tabs, a table of ticks and a choice in two columns, whose server
     * knows which user names are taken. The server takes a moment.
     *
     * @return the example
     */
    public static FormShowcaseViewModel<User> users() {
        return users(FormShowcaseViewModel::afterAMoment);
    }

    /**
     * Creates the example of the users with a server of its own time.
     *
     * @param server runs what the server does, once it is its time
     */
    static FormShowcaseViewModel<User> users(Consumer<Runnable> server) {
        Wording wording = new Wording("New user", "New user", "Create user");
        return new FormShowcaseViewModel<>(wording, pretended -> new UserForm(user -> store(pretended, user)), List.of(
                new User(new User.Person("Anna", "Keller", "anna.keller@example.org", "English"),
                        new User.Account("anna.keller", "", true, LocalDate.of(2026, 3, 1), null),
                        User.Role.VIEWER, User.Role.VIEWER.getPermissions(), List.of("Sales", "Support"),
                        new User.Notifications(true, false, "")),
                new User(new User.Person("Ben", "Arnold", "ben.arnold@example.org", "German"),
                        new User.Account("ben.arnold", "", true, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 8, 31)),
                        User.Role.EDITOR, User.Role.EDITOR.getPermissions(), List.of("Logistics"),
                        new User.Notifications(true, true, "logistics@example.org")),
                new User(new User.Person("Carla", "Diaz", "carla.diaz@example.org", "English"),
                        new User.Account("carla.diaz", "", true, null, null),
                        User.Role.ADMINISTRATOR, User.Role.ADMINISTRATOR.getPermissions(), List.of(),
                        new User.Notifications(false, false, ""))), server);
    }

    /** Stores a user unless another one has the user name, which the server alone can tell for certain. */
    private static CompletionStage<UserServer.Answer> store(FormShowcaseViewModel<User>.PretendedServer server,
                                                            User user) {
        Entry<User> target = server.getTarget();
        return server.ask(answer -> switch (answer) {
            case DONE -> {
                if (server.isAnother(target, other ->
                        other.account().userName().equals(user.account().userName()))) {
                    yield UserServer.Answer.NAME_TAKEN;
                }
                server.keep(target, user.withoutPassword());
                yield UserServer.Answer.DONE;
            }
            case WRONG_PASSWORD -> UserServer.Answer.PASSWORD_REFUSED;
            case NOBODY -> UserServer.Answer.NOBODY;
        });
    }

    private static void afterAMoment(Runnable work) {
        PauseTransition pause = new PauseTransition(SERVER_TIME);
        pause.setOnFinished(event -> work.run());
        pause.play();
    }

    /**
     * Returns the records, among them a new one as long as the form shows it.
     *
     * @return the records, in the order of the list
     */
    public ObservableList<Entry<R>> getEntries() {
        return FXCollections.unmodifiableObservableList(entries);
    }

    /**
     * The record the form shows.
     *
     * @return the shown property
     */
    public ReadOnlyObjectProperty<Entry<R>> shownProperty() {
        return shown.getReadOnlyProperty();
    }

    /**
     * Returns the form.
     *
     * @return the form, the same on every call
     */
    public Form getForm() {
        return recordForm.getForm();
    }

    /**
     * Shows a record of the list in the form, unless it is there already. With changes the reader is asked first, and
     * may stay.
     *
     * @param entry the record
     */
    public void show(Entry<R> entry) {
        Objects.requireNonNull(entry, "entry");
        if (shown.get() != entry) {
            getForm().leave(() -> {
                recordForm.open(entry.getRecord());
                change(entry);
            });
        }
    }

    /**
     * Shows a new record, with the cursor in its first field. With changes in the record before the reader is asked
     * first, and may stay.
     */
    public void showNew() {
        getForm().leave(() -> {
            Entry<R> added = new Entry<>(null, wording.newName());
            entries.add(added);
            recordForm.openNew();
            started = recordForm.read(FieldValues.ofAll());
            change(added);
            getForm().requestFocus();
        });
    }

    /**
     * Makes a dialog for a new record: the same form once more, by itself in a window. The record stands at the end of
     * the list once it is stored, whatever the form beside the list shows meanwhile.
     *
     * @param owner the window the dialog belongs to, null for none
     * @return the dialog, which is not shown
     */
    public FormDialog newDialog(Window owner) {
        Entry<R> added = new Entry<>(null, wording.newName());
        RecordForm<R> made = description.apply(new PretendedServer(() -> added));
        made.openNew();
        FormDialog dialog = new FormDialog(owner, wording.dialogTitle(), made.getForm());
        dialog.setSaveText(wording.dialogButton());
        return dialog;
    }

    /** The form shows another record. A new one the reader left without saving it was given up. */
    private void change(Entry<R> entry) {
        Entry<R> before = shown.get();
        shown.set(entry);
        if (before != null && before.getRecord() == null) {
            entries.remove(before);
        }
    }

    /**
     * Returns what a new record is called, on the button that adds one and in the list until it is stored.
     *
     * @return the name
     */
    public String getNewName() {
        return wording.newName();
    }

    /**
     * What the pretended server answers from now on.
     *
     * @return the server answer property
     */
    public ObjectProperty<ServerAnswer> serverAnswerProperty() {
        return serverAnswer;
    }

    /**
     * Returns what the pretended server answers.
     *
     * @return the answer
     */
    public ServerAnswer getServerAnswer() {
        return serverAnswer.get();
    }

    /**
     * Sets what the pretended server answers from now on.
     *
     * @param answer the answer
     */
    public void setServerAnswer(ServerAnswer answer) {
        serverAnswer.set(Objects.requireNonNull(answer, "answer"));
    }

    /**
     * Says what was applied last while the form has no footer.
     *
     * @return the last applied property
     */
    public ReadOnlyStringProperty lastAppliedProperty() {
        return lastApplied.getReadOnlyProperty();
    }

    /** Takes one value into the record the form shows, without the server: as with settings of the program itself. */
    private void apply(FormEntry<?> entry) {
        Entry<R> target = shown.get();
        R before = target.getRecord() == null ? started : target.getRecord();
        target.record.set(recordForm.asGivenOut(recordForm.read(FieldValues.ofOne(entry, before))));
        lastApplied.set("Applied last: " + entry.getLabel() + describe(entry));
    }

    /** Says what an entry holds, and of a password only that there is one. */
    private static String describe(FormEntry<?> entry) {
        if (entry.getVariable() != null) {
            return ", the variable " + entry.getVariable();
        }
        String value = switch (entry.getValue()) {
            case null -> "";
            case Boolean on -> on ? "on" : "off";
            case Collection<?> many -> many.isEmpty() ? "" : many.size() + " chosen";
            case Object one -> one.toString();
        };
        if (value.isEmpty()) {
            return ", empty";
        }
        return entry.getInput() instanceof PasswordInput ? "" : ", " + value;
    }

    /** The server as a form sees it: what it stores becomes the record the form shows. */
    private final class PretendedServer implements ConnectionServer<R> {

        private final Supplier<Entry<R>> shownThere;

        private PretendedServer(Supplier<Entry<R>> shownThere) {
            this.shownThere = shownThere;
        }

        @Override
        public CompletionStage<ServerAnswer> store(R record) {
            Entry<R> target = getTarget();
            return ask(answer -> {
                if (answer == ServerAnswer.DONE) {
                    keep(target, record);
                }
                return answer;
            });
        }

        @Override
        public CompletionStage<ServerAnswer> tryOut() {
            return ask(Function.identity());
        }

        /** Returns the entry that what the form hands over now belongs to. */
        private Entry<R> getTarget() {
            return shownThere.get();
        }

        /** Has the server do something once it is its time, by what the reader chose that it answers. */
        private <A> CompletionStage<A> ask(Function<ServerAnswer, A> work) {
            CompletableFuture<A> answer = new CompletableFuture<>();
            server.accept(() -> answer.complete(work.apply(getServerAnswer())));
            return answer;
        }

        private void keep(Entry<R> target, R record) {
            target.record.set(record);
            // A dialog's joins the list now, and only once: the reader may save again what they typed meanwhile.
            if (!entries.contains(target)) {
                entries.add(target);
            }
        }

        /** Whether one of the other stored records is such a one. */
        private boolean isAnother(Entry<R> target, Predicate<R> such) {
            return entries.stream().filter(entry -> entry != target).map(Entry::getRecord)
                    .filter(Objects::nonNull).anyMatch(such);
        }
    }
}
