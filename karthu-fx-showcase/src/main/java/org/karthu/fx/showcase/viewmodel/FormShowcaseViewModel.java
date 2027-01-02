package org.karthu.fx.showcase.viewmodel;

import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.util.Duration;
import org.karthu.fx.form.Form;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What stands behind an example of the form's page: the records of the list, the form that shows one of them, and a
 * pretended server that takes a moment to store it or to try it out, and answers as the reader chose. A new record
 * stands in the list from the start and leaves it when the reader gives it up. Nothing is stored outside the page, and
 * no server is asked.
 *
 * @param <C> the kind of the records
 */
public final class FormShowcaseViewModel<C extends Connection> {

    /** How long the pretended server takes. */
    private static final Duration SERVER_TIME = Duration.millis(900);

    /**
     * A record of the list, which keeps its place there while what it holds is replaced.
     *
     * @param <C> the kind of the record
     */
    public static final class Entry<C extends Connection> {

        private final ObjectProperty<C> connection = new SimpleObjectProperty<>(this, "connection");
        private final ObservableValue<String> name;

        /**
         * Creates an entry.
         *
         * @param stored  what is stored, null for a new record
         * @param newName what a new record is called
         */
        private Entry(C stored, String newName) {
            name = connection.map(Connection::name).orElse(newName);
            connection.set(stored);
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
        public C getConnection() {
            return connection.get();
        }

        /**
         * What is stored, which a save replaces; null until a new record is stored.
         *
         * @return the record property
         */
        public ReadOnlyObjectProperty<C> connectionProperty() {
            return connection;
        }
    }

    private final ObservableList<Entry<C>> entries = FXCollections.observableArrayList();
    /** The entry the form shows. */
    private final ReadOnlyObjectWrapper<Entry<C>> shown = new ReadOnlyObjectWrapper<>(this, "shown");
    private final ObjectProperty<ServerAnswer> serverAnswer =
            new SimpleObjectProperty<>(this, "serverAnswer", ServerAnswer.DONE);
    private final String newName;
    private final ConnectionForm<C> connectionForm;
    private final Consumer<Runnable> server;

    /**
     * Creates an example and shows the first of its records.
     *
     * @param newName what a new record is called
     * @param form    describes the form for the server it gets
     * @param stored  the records
     * @param server  runs what the server does, once it is its time
     */
    private FormShowcaseViewModel(String newName, Function<ConnectionServer<C>, ConnectionForm<C>> form,
                                  List<C> stored, Consumer<Runnable> server) {
        this.newName = newName;
        this.server = server;
        connectionForm = form.apply(new PretendedServer());
        stored.forEach(connection -> entries.add(new Entry<>(connection, newName)));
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
        return new FormShowcaseViewModel<>("New mail server", MailForm::new, List.of(
                new MailConnection("Mail dispatch", "smtp.example.org", 587, "STARTTLS", true,
                        "noreply@example.org", "sample-456", "Example Ltd", "noreply@example.org", ""),
                new MailConnection("Newsletter", "mail.example.net", 2525, "SSL/TLS", true,
                        "news", "sample-789", "Example News", "news@example.net", "office@example.org"),
                new MailConnection("Printers in the office", "10.0.0.25", 25, "None", false,
                        "", "", "Printer", "printer@example.org", "")), server);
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
        return new FormShowcaseViewModel<>("New connection", SftpForm::new, List.of(
                new SftpConnection("Supplier North",
                        new SftpConnection.Server("sftp.supplier-north.example", 22),
                        new SftpConnection.SignIn("import", SftpForm.PASSWORD, "sample-123", "", "",
                                "SHA256:9Yc3xJ2b0mQvTnE7rWkq5uD1hZpLs8aGfXoV4iRt6NM"),
                        new SftpConnection.Advanced(30, 3, "UTF-8", false, "", null),
                        new SftpConnection.Files("/out/orders", "data/in/north", SftpForm.MOVE, "/out/done", "*.csv", 0,
                                false),
                        new SftpConnection.Schedule(true, "0 6 * * 1-5", 10, true, "it@example.org")),
                new SftpConnection("Archive",
                        new SftpConnection.Server("archive.example.org", 22),
                        new SftpConnection.SignIn("backup", SftpForm.PRIVATE_KEY, "", "keys/id_ed25519", "", ""),
                        new SftpConnection.Advanced(120, 3, "ISO-8859-1", true, "proxy.example.org", 3128),
                        new SftpConnection.Files("/archive", "data/archive", SftpForm.LEAVE, "", "*", 15, true),
                        new SftpConnection.Schedule(false, "", 10, false, ""))), server);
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
    public ObservableList<Entry<C>> getEntries() {
        return FXCollections.unmodifiableObservableList(entries);
    }

    /**
     * The record the form shows.
     *
     * @return the shown property
     */
    public ReadOnlyObjectProperty<Entry<C>> shownProperty() {
        return shown.getReadOnlyProperty();
    }

    /**
     * Returns the form.
     *
     * @return the form, the same on every call
     */
    public Form getForm() {
        return connectionForm.getForm();
    }

    /**
     * Shows a record of the list in the form, unless it is there already. With changes the reader is asked first, and
     * may stay.
     *
     * @param entry the record
     */
    public void show(Entry<C> entry) {
        Objects.requireNonNull(entry, "entry");
        if (shown.get() != entry) {
            getForm().leave(() -> {
                connectionForm.open(entry.getConnection());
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
            Entry<C> added = new Entry<>(null, newName);
            entries.add(added);
            connectionForm.openNew();
            change(added);
            getForm().requestFocus();
        });
    }

    /** The form shows another record. A new one the reader left without saving it was given up. */
    private void change(Entry<C> entry) {
        Entry<C> before = shown.get();
        shown.set(entry);
        if (before != null && before.getConnection() == null) {
            entries.remove(before);
        }
    }

    /**
     * Returns what a new record is called, on the button that adds one and in the list until it is stored.
     *
     * @return the name
     */
    public String getNewName() {
        return newName;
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

    /** The server as the form sees it: what it stores becomes the record the form shows. */
    private final class PretendedServer implements ConnectionServer<C> {

        @Override
        public CompletionStage<ServerAnswer> store(C connection) {
            Entry<C> target = shown.get();
            return ask(() -> target.connection.set(connection));
        }

        @Override
        public CompletionStage<ServerAnswer> tryOut(C connection) {
            return ask(() -> { });
        }
    }

    /** Has the server do something, unless it is to answer that it cannot. */
    private CompletionStage<ServerAnswer> ask(Runnable work) {
        CompletableFuture<ServerAnswer> answer = new CompletableFuture<>();
        server.accept(() -> {
            if (getServerAnswer() == ServerAnswer.DONE) {
                work.run();
            }
            answer.complete(getServerAnswer());
        });
        return answer;
    }
}
