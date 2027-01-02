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

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;

/**
 * What stands behind the form's page: the records of the list, the form that shows one of them, and a pretended server
 * that takes a moment to store it or to send a test mail, and answers as the reader chose. A new record stands in the
 * list from the start and leaves it when the reader gives it up. Nothing is stored outside the page, and no mail is
 * sent.
 */
public final class FormShowcaseViewModel {

    /** How long the pretended server takes. */
    private static final Duration SERVER_TIME = Duration.millis(900);

    /** A record of the list, which keeps its place there while what it holds is replaced. */
    public static final class Entry {

        private final ObjectProperty<MailConnection> connection = new SimpleObjectProperty<>(this, "connection");

        private final ObservableValue<String> name =
                connection.map(MailConnection::name).orElse("New mail server");

        private Entry(MailConnection stored) {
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
        public MailConnection getConnection() {
            return connection.get();
        }

        /**
         * What is stored, which a save replaces; null until a new record is stored.
         *
         * @return the record property
         */
        public ReadOnlyObjectProperty<MailConnection> connectionProperty() {
            return connection;
        }
    }

    private final ObservableList<Entry> entries = FXCollections.observableArrayList();
    /** The entry the form shows. */
    private final ReadOnlyObjectWrapper<Entry> shown = new ReadOnlyObjectWrapper<>(this, "shown");
    private final ObjectProperty<ServerAnswer> serverAnswer =
            new SimpleObjectProperty<>(this, "serverAnswer", ServerAnswer.DONE);
    private final MailForm mailForm = new MailForm(this::store, connection -> ask(() -> { }));
    private final Consumer<Runnable> server;

    /**
     * Creates the page's records and shows the first of them. The server takes a moment.
     */
    public FormShowcaseViewModel() {
        this(FormShowcaseViewModel::afterAMoment);
    }

    /**
     * Creates the page's records with a server of its own time.
     *
     * @param server runs what the server does, once it is its time
     */
    FormShowcaseViewModel(Consumer<Runnable> server) {
        this.server = server;
        entries.add(new Entry(new MailConnection("Mail dispatch", "smtp.example.org", 587, "STARTTLS", true,
                "noreply@example.org", "sample-456", "Example Ltd", "noreply@example.org", "")));
        entries.add(new Entry(new MailConnection("Newsletter", "mail.example.net", 2525, "SSL/TLS", true,
                "news", "sample-789", "Example News", "news@example.net", "office@example.org")));
        entries.add(new Entry(new MailConnection("Printers in the office", "10.0.0.25", 25, "None", false,
                "", "", "Printer", "printer@example.org", "")));
        show(entries.get(0));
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
    public ObservableList<Entry> getEntries() {
        return FXCollections.unmodifiableObservableList(entries);
    }

    /**
     * The record the form shows.
     *
     * @return the shown property
     */
    public ReadOnlyObjectProperty<Entry> shownProperty() {
        return shown.getReadOnlyProperty();
    }

    /**
     * Returns the form.
     *
     * @return the form, the same on every call
     */
    public Form getForm() {
        return mailForm.getForm();
    }

    /**
     * Shows a record of the list in the form, unless it is there already. With changes the reader is asked first, and
     * may stay.
     *
     * @param entry the record
     */
    public void show(Entry entry) {
        Objects.requireNonNull(entry, "entry");
        if (shown.get() != entry) {
            getForm().leave(() -> {
                mailForm.open(entry.getConnection());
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
            Entry added = new Entry(null);
            entries.add(added);
            mailForm.openNew();
            change(added);
            getForm().requestFocus();
        });
    }

    /** The form shows another record. A new one the reader left without saving it was given up. */
    private void change(Entry entry) {
        Entry before = shown.get();
        shown.set(entry);
        if (before != null && before.getConnection() == null) {
            entries.remove(before);
        }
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

    /** Stores what the form hands over as the record it shows. */
    private CompletionStage<ServerAnswer> store(MailConnection connection) {
        Entry target = shown.get();
        return ask(() -> target.connection.set(connection));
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
