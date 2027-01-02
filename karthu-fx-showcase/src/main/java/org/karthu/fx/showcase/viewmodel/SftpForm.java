package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.CronFormat;
import org.karthu.fx.form.CronInput;
import org.karthu.fx.form.EditableComboInput;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormAnswer;
import org.karthu.fx.form.FormConverter;
import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.FormSection;
import org.karthu.fx.form.FormTab;
import org.karthu.fx.form.NumberInput;
import org.karthu.fx.form.PasswordInput;
import org.karthu.fx.form.PathInput;
import org.karthu.fx.form.PathMode;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.form.TextInput;

import java.math.BigDecimal;

/**
 * The form of an SFTP connection on the form's page: more fields than one page takes, so they stand on three tabs,
 * <i>Connection</i>, <i>Files</i> and <i>Schedule</i>, each described by a method of its own. Together they are one
 * record with one <i>Save</i>.
 */
final class SftpForm implements ConnectionForm<SftpConnection> {

    /** The choices of what the job signs in with. */
    static final String PASSWORD = "Password";
    static final String PRIVATE_KEY = "Private key";
    /** The choices of what becomes of a file that was fetched. */
    static final String LEAVE = "Leave them there";
    static final String MOVE = "Move them";
    static final String DELETE = "Delete them";

    private final Form form = new Form();
    private final VariableFields variables;

    private FormEntry<String> name;
    private FormEntry<String> host;
    private FormEntry<Integer> port;
    private FormEntry<String> user;
    private FormEntry<String> method;
    private FormEntry<String> password;
    private FormEntry<String> key;
    private FormEntry<String> passphrase;
    private FormEntry<String> fingerprint;
    private FormEntry<Integer> timeout;
    private FormEntry<Integer> retries;
    private FormEntry<String> encoding;
    private FormEntry<Boolean> throughProxy;
    private FormEntry<String> proxyHost;
    private FormEntry<Integer> proxyPort;

    private FormEntry<String> remoteFolder;
    private FormEntry<String> localFolder;
    private FormEntry<String> afterwards;
    private FormEntry<String> moveTo;
    private FormEntry<String> names;
    private FormEntry<Integer> olderThan;
    private FormEntry<Boolean> withFoldersBelow;

    private FormEntry<Boolean> automatic;
    private FormEntry<String> times;
    private FormEntry<Integer> nextTry;
    private FormEntry<Boolean> sendMail;
    private FormEntry<String> mailTo;

    /**
     * Describes the form.
     *
     * @param sftpServer stores a record, and takes a connection to try it out
     */
    SftpForm(ConnectionServer<SftpConnection> sftpServer) {
        FormTab connection = form.addTab("Connection");
        describeConnection(connection);
        describeFiles(form.addTab("Files"));
        describeSchedule(form.addTab("Schedule"));
        // Not the fields that decide about others, such as what to sign in with.
        variables = new VariableFields(form, host, port, user, password, key, passphrase, timeout, proxyHost,
                remoteFolder, localFolder, moveTo, times);
        form.setOnSave(() -> sftpServer.store(read(FieldValues.ofAll())).thenApply(answer -> answer(answer, "")));
        form.addAction("Test connection", () -> {
            String address = SampleVariables.valueOfNow(host);
            return sftpServer.tryOut().thenApply(answer -> answer(answer, "Connected to " + address + "."));
        }, connection);
    }

    /** Says what the server answered: about the password or the key at its field, or else above the buttons. */
    private FormAnswer answer(ServerAnswer answer, String done) {
        return switch (answer) {
            case DONE -> FormAnswer.done(done);
            case WRONG_PASSWORD -> FormAnswer.failed(isByKey() ? key : password, "was not accepted by the server");
            case NOBODY -> FormAnswer.failed("No server answers at this host and port.");
        };
    }

    // --- Connection ----------------------------------------------------------------------------------

    private void describeConnection(FormTab tab) {
        FormSection server = tab.addSection("Server", """
                Where the files are. The server's operator gives you **host** and **port**.

                Files are fetched from here every time the job runs.""");
        name = server.add("Name", 6, new TextInput()).required()
                .help("How the connection is called in lists and logs.");
        host = server.add("Host", 4, new TextInput()).required()
                .error(ConnectionRules::hostProblem)
                .help("""
                        The address the server's operator gave you, such as `files.example.org` or `192.0.2.14`.

                        A folder on the server belongs into *Remote folder*, on the tab *Files*.""");
        port = server.add("Port", 2, number("22"), FormConverter.wholeNumber()).required()
                .error(ConnectionRules::portProblem)
                .warning(number -> number == 21 ? "is the port of FTP, SFTP usually listens on 22" : null)
                .help("Usually 22.");

        FormSection signIn = tab.addSection("Sign-in", """
                Who the job is on the server.

                - **Password**: quick to set up
                - **Private key**: safer, and it never travels""");
        user = signIn.add("User name", 3, new TextInput()).required();
        method = signIn.add("Sign in with", 3, choice(PASSWORD, PRIVATE_KEY)).required()
                .help("A private key is safer than a password.");
        password = signIn.add("Password", 6, password()).required().showWhen(() -> !isByKey());
        PathInput keyFile = new PathInput();
        keyFile.setMode(PathMode.OPEN);
        key = signIn.add("Private key", 3, keyFile).required().showWhen(this::isByKey)
                .error(file -> file.endsWith(".pub") ? "is the public key, choose the file without .pub" : null)
                .help("""
                        The file without `.pub` at its end, in the format of OpenSSH or PEM.

                        The file with `.pub` is the public part: the server's operator needs that one.""");
        passphrase = signIn.add("Passphrase", 3, password()).showWhen(this::isByKey)
                .help("Empty for a key without one.");
        fingerprint = signIn.add("Server fingerprint", 6, new TextInput())
                .error(text -> text.startsWith("SHA256:") ? null : "must start with SHA256:")
                .warning(text -> text.isBlank() ? "is empty: nobody notices when another server answers" : null)
                .help("""
                        The job stops when another server answers under this address. Ask the server's operator for the
                        fingerprint, or read it with

                        ```
                        ssh-keyscan files.example.org | ssh-keygen -lf -
                        ```""");

        FormSection advanced = tab.addSection("Advanced", "Right for most servers as it is.");
        timeout = advanced.add("Timeout (seconds)", 2, counter("30"), FormConverter.wholeNumber()).required()
                .error(number -> ConnectionRules.rangeProblem(number, 1, 600));
        retries = advanced.add("Retries", 2, counter("3"), FormConverter.wholeNumber()).required()
                .error(number -> ConnectionRules.rangeProblem(number, 0, 10));
        EditableComboInput encodings = new EditableComboInput();
        encodings.getSuggestions().addAll("UTF-8", "ISO-8859-1", "windows-1252");
        encodings.setValue("UTF-8");
        encoding = advanced.add("File names in", 2, encodings);
        throughProxy = advanced.add("Through a proxy", 6, new SwitchInput());
        proxyHost = advanced.add("Proxy host", 4, new TextInput()).required().showWhen(throughProxy::getValue)
                .error(ConnectionRules::hostProblem);
        proxyPort = advanced.add("Proxy port", 2, number(""), FormConverter.wholeNumber()).required()
                .showWhen(throughProxy::getValue).error(ConnectionRules::portProblem);
        advanced.foldable(this::advancedLine);
        advanced.setFolded(true);
    }

    private boolean isByKey() {
        return PRIVATE_KEY.equals(method.getValue());
    }

    /** What the folded section says. */
    private String advancedLine() {
        String wait = timeout.getVariable() != null ? timeout.getVariable() : timeout.getValue() + " s";
        return "Timeout " + wait + ", " + retries.getValue() + " retries, " + encoding.getValue() + ", "
                + (throughProxy.getValue() ? "through a proxy" : "no proxy");
    }

    // --- Files ---------------------------------------------------------------------------------------

    private void describeFiles(FormTab tab) {
        FormSection folders = tab.addSection("Folders", """
                What is fetched, and what becomes of it on the server.

                *Move them* keeps the files for a second try, *Delete them* does not.""");
        remoteFolder = folders.add("Remote folder", 3, new TextInput()).required()
                .error(ConnectionRules::remoteFolderProblem)
                .help("Starts with /, such as `/out`.");
        PathInput folder = new PathInput();
        folder.setMode(PathMode.DIRECTORY);
        localFolder = folders.add("Local folder", 3, folder).required()
                .help("Made when it is missing.");
        afterwards = folders.add("Files fetched already", 3, choice(LEAVE, MOVE, DELETE))
                .warning(chosen -> DELETE.equals(chosen) ? "cannot be fetched again after a failed import" : null);
        moveTo = folders.add("Move to", 3, new TextInput()).required()
                .showWhen(() -> MOVE.equals(afterwards.getValue()))
                .error(ConnectionRules::remoteFolderProblem)
                .help("Starts with /, such as `/done`.");

        FormSection selection = tab.addSection("Selection", """
                Which of the files there.

                | Pattern | Takes |
                |---|---|
                | `*.csv` | all CSV files |
                | `order*` | all orders |""");
        TextInput pattern = new TextInput();
        pattern.setValue("*");
        names = selection.add("File names", 3, pattern).required()
                .help("`*` stands for any characters, such as `*.csv`.");
        olderThan = selection.add("Older than (minutes)", 3, counter("0"), FormConverter.wholeNumber()).required()
                .error(number -> ConnectionRules.rangeProblem(number, 0, 10_000))
                .help("0: also files that are still being written.");
        withFoldersBelow = selection.add("Also in the folders below", 6, new SwitchInput());
    }

    // --- Schedule ------------------------------------------------------------------------------------

    private void describeSchedule(FormTab tab) {
        FormSection when = tab.addSection("When", """
                The job can also be started by hand at any time.

                1. Minute
                2. Hour
                3. Day of the month
                4. Month
                5. Weekday, 1 is Monday

                `0 6 * * 1-5` is every working day at six.""");
        SwitchInput byItself = new SwitchInput();
        byItself.setValue(true);
        automatic = when.add("Fetch by itself", 6, byItself);
        CronInput cron = new CronInput();
        cron.setFormat(CronFormat.UNIX);
        times = when.add("Times", 6, cron).required().showWhen(automatic::getValue);

        FormSection failure = tab.addSection("After a failure", "What happens when the files cannot be fetched.");
        nextTry = failure.add("Next try after (minutes)", 3, counter("10"), FormConverter.wholeNumber()).required()
                .error(number -> ConnectionRules.rangeProblem(number, 1, 1440));
        sendMail = failure.add("Send a mail", 6, new SwitchInput()).startRow();
        mailTo = failure.add("To", 6, new TextInput()).required().showWhen(sendMail::getValue)
                .error(ConnectionRules::mailProblem);
    }

    // --- Inputs --------------------------------------------------------------------------------------

    private static ComboInput<String> choice(String... choices) {
        ComboInput<String> input = new ComboInput<>();
        input.getItems().setAll(choices);
        input.setValue(choices[0]);
        return input;
    }

    private static PasswordInput password() {
        PasswordInput input = new PasswordInput();
        input.setRevealAllowed(true);
        return input;
    }

    private static NumberInput number(String value) {
        NumberInput input = new NumberInput();
        input.setWholeNumbers(true);
        input.setValue(value);
        return input;
    }

    /** A number the reader also sets by arrows. */
    private static NumberInput counter(String value) {
        NumberInput input = number(value);
        input.setMin(BigDecimal.ZERO);
        input.setStep(BigDecimal.ONE);
        input.setArrowsVisible(true);
        return input;
    }

    // --- Records -------------------------------------------------------------------------------------

    @Override
    public Form getForm() {
        return form;
    }

    @Override
    public void open(SftpConnection connection) {
        form.open(() -> {
            name.setValue(connection.name());
            host.setValue(connection.server().host());
            port.setValue(connection.server().port());

            SftpConnection.SignIn signIn = connection.signIn();
            user.setValue(signIn.user());
            method.setValue(signIn.method());
            password.setValue(signIn.password());
            key.setValue(signIn.key());
            passphrase.setValue(signIn.passphrase());
            fingerprint.setValue(signIn.fingerprint());

            SftpConnection.Advanced advanced = connection.advanced();
            timeout.setValue(advanced.timeout());
            retries.setValue(advanced.retries());
            encoding.setValue(advanced.encoding());
            throughProxy.setValue(advanced.throughProxy());
            proxyHost.setValue(advanced.proxyHost());
            proxyPort.setValue(advanced.proxyPort());

            SftpConnection.Files files = connection.files();
            remoteFolder.setValue(files.remoteFolder());
            localFolder.setValue(files.localFolder());
            afterwards.setValue(files.afterwards());
            moveTo.setValue(files.moveTo());
            names.setValue(files.names());
            olderThan.setValue(files.olderThan());
            withFoldersBelow.setValue(files.withFoldersBelow());

            SftpConnection.Schedule schedule = connection.schedule();
            automatic.setValue(schedule.automatic());
            times.setValue(schedule.times());
            nextTry.setValue(schedule.nextTry());
            sendMail.setValue(schedule.sendMail());
            mailTo.setValue(schedule.mailTo());

            variables.open(connection.variables());
        });
    }

    @Override
    public void openNew() {
        form.openNew(() -> { });
    }

    @Override
    public SftpConnection read(FieldValues<SftpConnection> values) {
        return new SftpConnection(
                values.of(name, SftpConnection::name),
                new SftpConnection.Server(
                        values.of(host, stored -> stored.server().host()),
                        values.of(port, stored -> stored.server().port())),
                new SftpConnection.SignIn(
                        values.of(user, stored -> stored.signIn().user()),
                        values.of(method, stored -> stored.signIn().method()),
                        values.of(password, stored -> stored.signIn().password()),
                        values.of(key, stored -> stored.signIn().key()),
                        values.of(passphrase, stored -> stored.signIn().passphrase()),
                        values.of(fingerprint, stored -> stored.signIn().fingerprint())),
                new SftpConnection.Advanced(
                        values.of(timeout, stored -> stored.advanced().timeout()),
                        values.of(retries, stored -> stored.advanced().retries()),
                        values.of(encoding, stored -> stored.advanced().encoding()),
                        values.of(throughProxy, stored -> stored.advanced().throughProxy()),
                        values.of(proxyHost, stored -> stored.advanced().proxyHost()),
                        values.of(proxyPort, stored -> stored.advanced().proxyPort())),
                new SftpConnection.Files(
                        values.of(remoteFolder, stored -> stored.files().remoteFolder()),
                        values.of(localFolder, stored -> stored.files().localFolder()),
                        values.of(afterwards, stored -> stored.files().afterwards()),
                        values.of(moveTo, stored -> stored.files().moveTo()),
                        values.of(names, stored -> stored.files().names()),
                        values.of(olderThan, stored -> stored.files().olderThan()),
                        values.of(withFoldersBelow, stored -> stored.files().withFoldersBelow())),
                new SftpConnection.Schedule(
                        values.of(automatic, stored -> stored.schedule().automatic()),
                        values.of(times, stored -> stored.schedule().times()),
                        values.of(nextTry, stored -> stored.schedule().nextTry()),
                        values.of(sendMail, stored -> stored.schedule().sendMail()),
                        values.of(mailTo, stored -> stored.schedule().mailTo())),
                variables.read(values, SftpConnection::variables));
    }
}
