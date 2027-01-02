package org.karthu.fx.showcase.viewmodel;

import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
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
 * that takes a moment to store it or to send a test mail, and answers as the reader chose. Nothing is stored outside
 * the page, and no mail is sent.
 */
public final class FormShowcaseViewModel {

    /** How long the pretended server takes. */
    private static final Duration SERVER_TIME = Duration.millis(900);

    /** A record of the list, which keeps its place there while what it holds is replaced. */
    public static final class Entry {

        private final ObjectProperty<MailConnection> connection = new SimpleObjectProperty<>(this, "connection");

        private Entry(MailConnection stored) {
            connection.set(stored);
        }

        /**
         * Returns what is stored.
         *
         * @return the record
         */
        public MailConnection getConnection() {
            return connection.get();
        }

        /**
         * What is stored, which a save replaces.
         *
         * @return the record property
         */
        public ReadOnlyObjectProperty<MailConnection> connectionProperty() {
            return connection;
        }
    }

    private final ObservableList<Entry> entries = FXCollections.observableArrayList();
    /** The entry the form shows, null for a new record. */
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
     * Returns the stored records.
     *
     * @return the records, in the order of the list
     */
    public ObservableList<Entry> getEntries() {
        return FXCollections.unmodifiableObservableList(entries);
    }

    /**
     * The record the form shows, null for a new one that is not stored yet.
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
     * Shows a record of the list in the form, unless it is there already.
     *
     * @param entry the record
     */
    public void show(Entry entry) {
        Objects.requireNonNull(entry, "entry");
        if (shown.get() != entry) {
            mailForm.open(entry.getConnection());
            shown.set(entry);
        }
    }

    /**
     * Shows a new record, which joins the list once it is saved.
     */
    public void showNew() {
        mailForm.openNew();
        shown.set(null);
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

    /** Stores a record the form hands over. The server stores it also when the form shows another one by then. */
    private CompletionStage<ServerAnswer> store(MailConnection connection) {
        Entry target = shown.get();
        return ask(() -> {
            if (target == null) {
                Entry added = new Entry(connection);
                entries.add(added);
                if (shown.get() == null) {
                    shown.set(added);
                }
            } else {
                target.connection.set(connection);
            }
        });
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
