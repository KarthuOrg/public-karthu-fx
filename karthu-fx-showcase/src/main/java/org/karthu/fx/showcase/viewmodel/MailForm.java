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
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The form of a mail server on the form's page, described the way an application describes one: three sections of
 * fields with their texts, helps and rules, the last of which folds to a line, a record opened in them and read from
 * them, a sign-in whose fields show only while the server asks for one, a port that follows the encryption while it
 * is a usual one, and a test mail that goes out before anything is stored.
 */
final class MailForm implements ConnectionForm<MailConnection> {

    /** The encryptions with the port that is usual for each. */
    private static final Map<String, Integer> USUAL_PORTS = Map.of("STARTTLS", 587, "SSL/TLS", 465, "None", 25);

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
    private final VariableFields variables;

    /**
     * Describes the form.
     *
     * @param mailServer stores a record, and sends a test mail with one
     */
    MailForm(ConnectionServer<MailConnection> mailServer) {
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
                .error(ConnectionRules::hostProblem)
                .help("Name or IP address, such as smtp.example.org.");
        port = server.add("Port", 2, portInput, FormConverter.wholeNumber()).required()
                .error(ConnectionRules::portProblem)
                .help("587, 465 or 25.");
        encryption = server.add("Encryption", 3, encryptionInput)
                .warning(chosen -> "None".equals(chosen) ? "sends passwords and mails readable for anyone" : null);

        FormSection signIn = form.addSection("Sign-in", "Most servers take mails of known senders only.");
        signInNeeded = signIn.add("The server asks for a sign-in", 6, signInInput);
        user = signIn.add("User name", 3, new TextInput()).required().showWhen(signInNeeded::getValue);
        password = signIn.add("Password", 3, passwordInput).required().showWhen(signInNeeded::getValue);

        FormSection sender = form.addSection("Sender", "What the recipients see.");
        senderName = sender.add("Sender's name", 3, new TextInput()).help("Such as the company's name.");
        senderMail = sender.add("Address", 3, new TextInput()).required().error(ConnectionRules::mailProblem);
        replyTo = sender.add("Answers go to", 3, new TextInput()).error(ConnectionRules::mailProblem)
                .help("Empty: to the address above.");
        sender.foldable(this::senderLine);
        variables = new VariableFields(form, host, port, user, password);

        encryptionInput.valueProperty().addListener((observable, before, chosen) -> encryptionChosen(chosen));
        form.setOnSave(() -> mailServer.store(read(FieldValues.ofAll())).thenApply(answer -> answer(answer, "")));
        form.addAction("Send a test mail", () -> {
            String recipient = senderMail.getValue();
            return mailServer.tryOut().thenApply(answer ->
                    answer(answer, "The test mail is on its way to " + recipient + "."));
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

    /**
     * A port the reader typed stays: only another encryption's usual port follows, and the field says so. One from a
     * variable stays too: the field has no value then.
     */
    private void encryptionChosen(String chosen) {
        Integer usual = chosen == null ? null : USUAL_PORTS.get(chosen);
        Integer present = port.getValue();
        if (usual != null && present != null && !usual.equals(present) && USUAL_PORTS.containsValue(present)) {
            port.setValue(usual);
            port.note("Set to " + usual + " for " + chosen + ".");
        }
    }

    @Override
    public Form getForm() {
        return form;
    }

    @Override
    public void open(MailConnection connection) {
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
            variables.open(connection.variables());
        });
    }

    @Override
    public void openNew() {
        form.openNew(() -> { });
    }

    @Override
    public MailConnection read(FieldValues<MailConnection> values) {
        return new MailConnection(
                values.of(name, MailConnection::name),
                values.of(host, MailConnection::host),
                values.of(port, MailConnection::port),
                values.of(encryption, MailConnection::encryption),
                values.of(signInNeeded, MailConnection::signInNeeded),
                values.of(user, MailConnection::user),
                values.of(password, MailConnection::password),
                values.of(senderName, MailConnection::senderName),
                values.of(senderMail, MailConnection::senderMail),
                values.of(replyTo, MailConnection::replyTo),
                variables.read(values, MailConnection::variables));
    }
}
