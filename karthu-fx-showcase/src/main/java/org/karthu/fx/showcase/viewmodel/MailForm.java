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
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The form of a mail server on the form's page, described the way an application describes one: three sections of
 * fields with their texts and helps, the last of which folds to a line, a record opened in them and read from them, and
 * a port that follows the encryption while it is a usual one.
 */
public final class MailForm {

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

    /**
     * Describes the form.
     *
     * @param store stores a record and answers
     */
    MailForm(Function<MailConnection, CompletionStage<FormAnswer>> store) {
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
        name = server.add("Name", 6, new TextInput()).help("How the connection is called in lists and logs.");
        host = server.add("Host", 4, new TextInput()).help("Name or IP address, such as smtp.example.org.");
        port = server.add("Port", 2, portInput, FormConverter.wholeNumber()).help("587, 465 or 25.");
        encryption = server.add("Encryption", 3, encryptionInput);

        FormSection signIn = form.addSection("Sign-in", "Most servers take mails of known senders only.");
        signInNeeded = signIn.add("The server asks for a sign-in", 6, signInInput);
        user = signIn.add("User name", 3, new TextInput());
        password = signIn.add("Password", 3, passwordInput);

        FormSection sender = form.addSection("Sender", "What the recipients see.");
        senderName = sender.add("Sender's name", 3, new TextInput()).help("Such as the company's name.");
        senderMail = sender.add("Address", 3, new TextInput());
        replyTo = sender.add("Answers go to", 3, new TextInput()).help("Empty: to the address above.");
        sender.foldable(this::senderLine);

        encryptionInput.valueProperty().addListener((observable, before, chosen) -> encryptionChosen(chosen));
        form.setOnSave(() -> store.apply(read()));
    }

    /** What the folded section of the sender says. */
    private String senderLine() {
        return Stream.of(senderName.getValue(), senderMail.getValue())
                .filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
    }

    /** A port the reader typed stays: only another encryption's usual port follows. */
    private void encryptionChosen(String chosen) {
        if (chosen != null && USUAL_PORTS.containsValue(port.getValue())) {
            port.setValue(USUAL_PORTS.get(chosen));
        }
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
