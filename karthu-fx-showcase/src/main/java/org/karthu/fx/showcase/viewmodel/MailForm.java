package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormAnswer;
import org.karthu.fx.form.FormConverter;
import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.FormSection;
import org.karthu.fx.form.NumberInput;
import org.karthu.fx.form.PasswordInput;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.form.TextInput;

import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The form of a mail server on the form's page, described the way an application describes one: three sections of
 * fields with their texts, helps and rules, the last of which folds to a line, a record opened in them and read from
 * them, a sign-in whose fields show only while the server asks for one, a port that follows the encryption while it
 * is a usual one, and a test mail that goes out before anything is stored.
 */
public final class MailForm {

    /** The encryptions with the port that is usual for each. */
    private static final Map<String, Integer> USUAL_PORTS = Map.of("STARTTLS", 587, "SSL/TLS", 465, "None", 25);

    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.:-]+");
    private static final Pattern MAIL_ADDRESS = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private final Form form = new Form();
    private final FormEntry<String> name;
    private final FormEntry<String> host;
    private final FormEntry<Integer> port;
    private final FormEntry<String> encryption;
    private final FormEntry<Boolean> signInNeeded;
    private final FormEntry<String> user;
    private final FormEntry<String> password;
    private final FormEntry<String> senderName;
    private final FormEntry<String> senderMail;
    private final FormEntry<String> replyTo;

    /**
     * Describes the form.
     *
     * @param store    has the server store a record
     * @param testMail has the server send a mail with a record
     */
    MailForm(Function<MailConnection, CompletionStage<ServerAnswer>> store,
             Function<MailConnection, CompletionStage<ServerAnswer>> testMail) {
        NumberInput portInput = new NumberInput();
        portInput.setValue("587");
        ComboInput<String> encryptionInput = new ComboInput<>();
        encryptionInput.getItems().setAll("STARTTLS", "SSL/TLS", "None");
        encryptionInput.setValue("STARTTLS");
        SwitchInput signInInput = new SwitchInput();
        signInInput.setValue(true);
        PasswordInput passwordInput = new PasswordInput();
        passwordInput.setRevealAllowed(true);

        FormSection server = form.addSection("Server", "The server that takes the mails.");
        name = server.add("Name", 6, new TextInput()).required()
                .help("How the connection is called in lists and logs.");
        host = server.add("Host", 4, new TextInput()).required()
                .error(MailForm::hostProblem)
                .help("Name or IP address, such as smtp.example.org.");
        port = server.add("Port", 2, portInput, FormConverter.wholeNumber()).required()
                .error(number -> number < 1 || number > 65535 ? "must be a whole number from 1 to 65535" : null)
                .help("587, 465 or 25.");
        encryption = server.add("Encryption", 3, encryptionInput)
                .warning(chosen -> "None".equals(chosen) ? "sends passwords and mails readable for anyone" : null);

        FormSection signIn = form.addSection("Sign-in", "Most servers take mails of known senders only.");
        signInNeeded = signIn.add("The server asks for a sign-in", 6, signInInput);
        user = signIn.add("User name", 3, new TextInput()).required().showWhen(signInNeeded::getValue);
        password = signIn.add("Password", 3, passwordInput).required().showWhen(signInNeeded::getValue);

        FormSection sender = form.addSection("Sender", "What the recipients see.");
        senderName = sender.add("Sender's name", 3, new TextInput()).help("Such as the company's name.");
        senderMail = sender.add("Address", 3, new TextInput()).required().error(MailForm::mailProblem);
        replyTo = sender.add("Answers go to", 3, new TextInput()).error(MailForm::mailProblem)
                .help("Empty: to the address above.");
        sender.foldable(this::senderLine);

        encryptionInput.valueProperty().addListener((observable, before, chosen) -> encryptionChosen(chosen));
        form.setOnSave(() -> store.apply(read()).thenApply(answer -> answer(answer, "")));
        form.addAction("Send a test mail", () -> {
            MailConnection connection = read();
            return testMail.apply(connection).thenApply(answer ->
                    answer(answer, "The test mail is on its way to " + connection.senderMail() + "."));
        });
    }

    /** Says what the server answered: about a field at that field, and about everything else above the buttons. */
    private FormAnswer answer(ServerAnswer answer, String done) {
        return switch (answer) {
            case DONE -> FormAnswer.done(done);
            case WRONG_PASSWORD -> FormAnswer.failed(password, "was not accepted by the server");
            case NOBODY -> FormAnswer.failed("No server answers at this host and port.");
        };
    }

    /** What the folded section of the sender says. */
    private String senderLine() {
        return Stream.of(senderName.getValue(), senderMail.getValue())
                .filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
    }

    /** A port the reader typed stays: only another encryption's usual port follows, and the field says so. */
    private void encryptionChosen(String chosen) {
        Integer usual = chosen == null ? null : USUAL_PORTS.get(chosen);
        if (usual != null && !usual.equals(port.getValue()) && USUAL_PORTS.containsValue(port.getValue())) {
            port.setValue(usual);
            port.note("Set to " + usual + " for " + chosen + ".");
        }
    }

    /** What is wrong with a host, in words that say what to type instead, or null. */
    private static String hostProblem(String host) {
        if (host.contains("://")) {
            return "takes the name only: " + host.substring(host.indexOf("://") + 3).replaceFirst("/.*", "");
        }
        if (host.contains("/")) {
            return "takes no folder: " + host.substring(0, host.indexOf('/'));
        }
        return HOST.matcher(host).matches() ? null : "holds a character no host name has";
    }

    private static String mailProblem(String address) {
        return MAIL_ADDRESS.matcher(address).matches() ? null : "is no e-mail address";
    }

    /**
     * Returns the form.
     *
     * @return the form, the same on every call
     */
    public Form getForm() {
        return form;
    }

    /** Opens a stored record. */
    void open(MailConnection connection) {
        form.open(() -> {
            name.setValue(connection.name());
            host.setValue(connection.host());
            // Before the port, which follows the encryption.
            encryption.setValue(connection.encryption());
            port.setValue(connection.port());
            signInNeeded.setValue(connection.signInNeeded());
            user.setValue(connection.user());
            password.setValue(connection.password());
            senderName.setValue(connection.senderName());
            senderMail.setValue(connection.senderMail());
            replyTo.setValue(connection.replyTo());
        });
    }

    /** Opens a new record with the values the fields start with. */
    void openNew() {
        form.openNew(() -> { });
    }

    /** Reads the record as the fields hold it. */
    private MailConnection read() {
        return new MailConnection(name.getValue(), host.getValue(), port.getValue(), encryption.getValue(),
                signInNeeded.getValue(), user.getValue(), password.getValue(), senderName.getValue(),
                senderMail.getValue(), replyTo.getValue());
    }
}
