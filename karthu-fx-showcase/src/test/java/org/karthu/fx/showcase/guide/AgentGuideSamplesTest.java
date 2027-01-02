package org.karthu.fx.showcase.guide;

import javafx.animation.PauseTransition;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatAction;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatFileGroup;
import org.karthu.fx.chat.ChatImportance;
import org.karthu.fx.chat.ChatFileSource;
import org.karthu.fx.chat.ChatLayout;
import org.karthu.fx.chat.ChatLine;
import org.karthu.fx.chat.ChatList;
import org.karthu.fx.chat.ChatMemberLine;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatModel;
import org.karthu.fx.chat.ChatNotice;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatReaction;
import org.karthu.fx.chat.ChatReplyTo;
import org.karthu.fx.chat.ChatRingAnswer;
import org.karthu.fx.chat.ChatRingBar;
import org.karthu.fx.chat.ChatRinging;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatSound;
import org.karthu.fx.chat.ChatSoundPlayer;
import org.karthu.fx.chat.ChatView;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.command.ShortcutsDialog;
import org.karthu.fx.command.ShortcutsEditor;
import org.karthu.fx.components.ColumnFit;
import org.karthu.fx.components.IconButtons;
import org.karthu.fx.components.KeyValueEditor;
import org.karthu.fx.components.KeyValueEntry;
import org.karthu.fx.components.ToggleSwitch;
import org.karthu.fx.components.TwinColumnSelector;
import org.karthu.fx.config.WindowState;
import org.karthu.fx.config.WindowStateTracker;
import org.karthu.fx.dialog.CustomDialog;
import org.karthu.fx.form.BindingCandidate;
import org.karthu.fx.form.ComboInput;
import org.karthu.fx.form.CronFormat;
import org.karthu.fx.form.CronInput;
import org.karthu.fx.form.DateInput;
import org.karthu.fx.form.EditableComboInput;
import org.karthu.fx.form.FieldMessage;
import org.karthu.fx.form.FieldState;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormAnswer;
import org.karthu.fx.form.FormConverter;
import org.karthu.fx.form.FormDialog;
import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.FormField;
import org.karthu.fx.form.FormSection;
import org.karthu.fx.form.FormTab;
import org.karthu.fx.form.FormVariable;
import org.karthu.fx.form.FormVariableType;
import org.karthu.fx.form.LeaveQuestion;
import org.karthu.fx.form.NodeInput;
import org.karthu.fx.form.NumberInput;
import org.karthu.fx.form.PasswordInput;
import org.karthu.fx.form.PathFilter;
import org.karthu.fx.form.PathInput;
import org.karthu.fx.form.PathMode;
import org.karthu.fx.form.SearchInput;
import org.karthu.fx.form.SuggestionInput;
import org.karthu.fx.form.SwitchInput;
import org.karthu.fx.form.TextAreaInput;
import org.karthu.fx.form.TextInput;
import org.karthu.fx.markdown.CodeCategory;
import org.karthu.fx.markdown.CodePiece;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.markdown.SearchDirection;
import org.karthu.fx.services.SystemFiles;
import org.karthu.fx.settings.SettingCategory;
import org.karthu.fx.settings.SettingEntry;
import org.karthu.fx.settings.SettingGroup;
import org.karthu.fx.settings.SettingsDialog;
import org.karthu.fx.settings.SettingsModel;
import org.karthu.fx.sidebar.NavigationTree;
import org.karthu.fx.sidebar.OpenMode;
import org.karthu.fx.sidebar.SideBar;
import org.karthu.fx.sidebar.SideBarAction;
import org.karthu.fx.sidebar.SideBarTab;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.InterfaceScale;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The code samples of {@code docs/agent-guide.md}, compiled and run against the library as an application sees it:
 * from another module, through the exported API alone. A sample that would show a window (a dialog) is compiled
 * only, and the guide's stylesheet sample is applied as the application's stylesheet. Whoever changes a sample
 * changes it in the guide too, and the other way round: the first test holds the guide to this class, line by line.
 */
class AgentGuideSamplesTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        // The start sample shows a window and closes it: the toolkit stays for the tests after it.
        Platform.setImplicitExit(false);
        // The first control has the toolkit set its default stylesheet on its own thread: wait for it.
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    /** The guide, from the module's directory, where the build runs the tests. */
    private static final Path GUIDE = Path.of("..", "docs", "agent-guide.md");

    /** This class's source. */
    private static final Path SAMPLES =
            Path.of("src", "test", "java", "org", "karthu", "fx", "showcase", "guide", "AgentGuideSamplesTest.java");

    @Test
    @DisplayName("every line of every Java and CSS sample in the guide's section Samples stands in this class")
    void guideShowsTheseSamples() throws IOException {
        List<String> here = new ArrayList<>();
        for (String line : Files.readAllLines(SAMPLES, StandardCharsets.UTF_8)) {
            here.add(line.strip());
        }
        boolean inSamples = false;
        boolean inCode = false;
        int checked = 0;
        for (String line : Files.readAllLines(GUIDE, StandardCharsets.UTF_8)) {
            if (line.startsWith("## ")) {
                inSamples = line.startsWith("## 4. Samples");
            } else if (inSamples && line.startsWith("```")) {
                inCode = !inCode && (line.startsWith("```java") || line.startsWith("```css"));
            } else if (inSamples && inCode && !line.isBlank()) {
                assertTrue(here.contains(line.strip()), "the guide shows a line this class does not hold: " + line);
                checked++;
            }
        }
        assertTrue(checked > 100, "the guide's samples were found: " + checked + " lines");
    }

    @Test
    @DisplayName("Theme: applied to a scene before it is shown")
    void theme() {
        VBox root = new VBox();
        Scene scene = new Scene(root, 800, 600);
        ThemeManager.apply(scene);

        assertEquals(2, scene.getStylesheets().size());
    }

    @Test
    @DisplayName("Colour scheme: Dark without a choice, the stored choice at start, a setting that changes it")
    void colorScheme() {
        assertEquals(Appearance.DARK, ThemeManager.getAppearance(), "without a choice the scheme is Dark");
        try {
            ThemeManager.setAppearance(Appearance.valueOf(storedAppearance()));
            Scene scene = new Scene(new VBox(), 1000, 700);
            ThemeManager.apply(scene);

            ComboInput<Appearance> theme = new ComboInput<>();
            theme.getItems().setAll(Appearance.values());
            theme.setDisplayText(appearance -> switch (appearance) {
                case LIGHT -> "Light";
                case DARK -> "Dark";
                case SYSTEM -> "System";
            });
            theme.setValue(ThemeManager.getAppearance());
            theme.valueProperty().addListener((observable, oldChoice, newChoice) -> {
                ThemeManager.setAppearance(newChoice);
                storeAppearance(newChoice.name());
            });

            assertEquals(Appearance.SYSTEM, ThemeManager.getAppearance(), "the stored choice");
            theme.setValue(Appearance.LIGHT);
            assertEquals(ColorScheme.LIGHT, ThemeManager.getColorScheme(), "the user's choice is in effect");
            assertTrue(scene.getStylesheets().get(1).endsWith("/light.css"),
                    "the scene follows: " + scene.getStylesheets());
            assertEquals("LIGHT", keptAppearance, "the application kept the choice");
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    /** Stands for the application's own storage of the scheme the user chose. */
    private static String storedAppearance() {
        return "SYSTEM";
    }

    /** What the application kept last, by {@link #storeAppearance(String)}. */
    private String keptAppearance;

    /** Stands for the application's own storage of the scheme the user chose. */
    private void storeAppearance(String appearance) {
        keptAppearance = appearance;
    }

    @Test
    @DisplayName("Scale: the stored one at start, a setting and the keys that change it, and the scene's own root")
    void interfaceScale() throws Exception {
        onFxThread(() -> {
            try {
                InterfaceScale.setScale(storedScale());
                VBox root = new VBox();
                Scene scene = new Scene(root, 1000, 700);
                ThemeManager.apply(scene);

                CommandRegistry registry = new CommandRegistry(scene);
                InterfaceScale.registerCommands(registry, registry.addGroup("view", "View"), "scale");

                ComboInput<Double> scale = new ComboInput<>();
                scale.getItems().setAll(InterfaceScale.getSteps());
                scale.setDisplayText(step -> Math.round(step * 100) + " %");
                scale.setValue(InterfaceScale.getScale());
                scale.valueProperty().addListener((observable, oldStep, newStep) -> InterfaceScale.setScale(newStep));
                ChangeListener<Number> follow = (observable, oldScale, newScale) -> {
                    scale.setValue(newScale.doubleValue());
                    storeScale(newScale.doubleValue());
                };
                InterfaceScale.scaleProperty().addListener(follow);

                assertSame(root, InterfaceScale.getRoot(scene));
                assertEquals(List.of("scale.larger", "scale.smaller", "scale.reset"),
                        registry.getCommands().stream().map(Command::getId).toList());
                assertEquals(1.5, scale.getValue(), "the stored scale");
                scale.setValue(2.0);
                assertEquals(2.0, InterfaceScale.getScale(), "the user's choice holds");
                InterfaceScale.larger();
                assertEquals(2.5, scale.getValue(), "the setting follows a change made elsewhere");
                assertEquals(2.5, keptScale, "the application kept the scale");
                InterfaceScale.scaleProperty().removeListener(follow);
            } finally {
                InterfaceScale.reset();
            }
        });
    }

    /** Stands for the application's own storage of the scale the user chose. */
    private static double storedScale() {
        return 1.5;
    }

    /** What the application kept last, by {@link #storeScale(double)}. */
    private double keptScale;

    /** Stands for the application's own storage of the scale the user chose. */
    private void storeScale(double scale) {
        keptScale = scale;
    }

    /** The guide's sample of an application's own stylesheet: a colour of its own with a value per scheme. */
    private static final String APP_CSS = """
            .root:dark {
                -app-tag-color: #3b3360;
            }

            .root:light {
                -app-tag-color: #e2dcf5;
            }

            .tag {
                -fx-background-color: -app-tag-color;
                -fx-background-radius: 3;
                -fx-padding: 0 6 0 6;
            }
            """;

    @Test
    @DisplayName("Own colours: a token of the application's own per scheme, and a colour drawn in code that follows")
    void ownColors() {
        Label draft = new Label("Draft");
        draft.getStyleClass().add("tag");
        Scene scene = new Scene(new VBox(draft));
        ThemeManager.apply(scene);
        scene.getStylesheets().add(appStylesheet());

        Canvas chart = new Canvas(200, 80);
        ChangeListener<ColorScheme> redraw = (observable, oldScheme, newScheme) -> drawChart(chart, newScheme);
        ThemeManager.colorSchemeProperty().addListener(redraw);
        try {
            drawChart(chart, ThemeManager.getColorScheme());

            scene.getRoot().applyCss();
            assertEquals(Color.web("#3b3360"), draft.getBackground().getFills().get(0).getFill(), "the tag in Dark");
            assertEquals(Color.web("#5fb3d9"), chart.getGraphicsContext2D().getFill(), "the chart in Dark");

            ThemeManager.setAppearance(Appearance.LIGHT);
            scene.getRoot().applyCss();
            assertEquals(Color.web("#e2dcf5"), draft.getBackground().getFills().get(0).getFill(), "the tag in Light");
            assertEquals(Color.web("#1d6a8c"), chart.getGraphicsContext2D().getFill(), "the chart in Light");
            assertTrue(scene.getStylesheets().get(2).startsWith("data:"), "the application's stylesheet stays last");
        } finally {
            // The window closes, as the guide says: its listener goes first, so that going back to Dark draws nothing.
            ThemeManager.colorSchemeProperty().removeListener(redraw);
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    /** Stands for the address of the application's own stylesheet: the guide's sample, as a data address. */
    private static String appStylesheet() {
        return "data:text/css;base64," + Base64.getEncoder().encodeToString(APP_CSS.getBytes(StandardCharsets.UTF_8));
    }

    /** The guide's sample of a colour set in code: a chart drawn on a canvas in a colour per scheme. */
    private static void drawChart(Canvas chart, ColorScheme scheme) {
        Color bars = scheme == ColorScheme.LIGHT ? Color.web("#1d6a8c") : Color.web("#5fb3d9");
        GraphicsContext pen = chart.getGraphicsContext2D();
        pen.clearRect(0, 0, chart.getWidth(), chart.getHeight());
        pen.setFill(bars);
        pen.fillRect(10, 20, 30, 60);
    }

    @Test
    @DisplayName("Form row: a text input in a row, the application validates and sets the messages")
    void formRow() {
        TextInput name = new TextInput();
        name.setPromptText("First and last name");

        FormField nameRow = new FormField("Name", name);
        nameRow.setRequired(true);
        nameRow.setDescription("The name printed on the invoice");
        nameRow.setHelp("First and last name, as the customer **signs**. See [the rules](rules.md).");
        nameRow.setOnHelpLinkAction(address -> openManual(address));

        name.valueProperty().addListener((observable, oldText, newText) -> {
            if (newText == null || newText.isBlank()) {
                nameRow.getMessages().setAll(FieldMessage.error("is required"));
            } else {
                nameRow.getMessages().clear();
            }
        });

        name.setValue("Anna Muster");
        name.setValue("");
        assertEquals(FieldState.ERROR, name.getState());
        name.setValue("Anna Muster");
        assertEquals(FieldState.NORMAL, name.getState());
        assertEquals("First and last name, as the customer signs. See the rules.",
                name.getFocusTarget().getAccessibleHelp());
    }

    /** Stands for the application's own manual, which opens at the address. */
    private static void openManual(String address) {
    }

    @Test
    @DisplayName("The other inputs: password, number, combo, editable combo, text area, switch")
    void inputs() {
        PasswordInput password = new PasswordInput();
        password.setRevealAllowed(true);

        NumberInput quantity = new NumberInput();
        quantity.setWholeNumbers(true);
        quantity.setMin(BigDecimal.ONE);
        quantity.setMax(BigDecimal.valueOf(99));
        quantity.setStep(BigDecimal.ONE);
        quantity.setArrowsVisible(true);
        quantity.setValue("12");
        Optional<BigDecimal> number = quantity.toNumber();

        ComboInput<CronFormat> format = new ComboInput<>();
        format.getItems().addAll(CronFormat.UNIX, CronFormat.QUARTZ);
        format.setDisplayText(CronFormat::displayName);
        format.setValue(CronFormat.UNIX);

        EditableComboInput encoding = new EditableComboInput();
        encoding.getSuggestions().addAll("UTF-8", "UTF-16", "ISO-8859-1");
        encoding.setValue("UTF-8");

        TextAreaInput notes = new TextAreaInput();
        notes.setPrefRowCount(6);

        SwitchInput active = new SwitchInput();
        active.setValue(true);

        VBox form = new VBox(8,
                new FormField("Password", password),
                new FormField("Quantity", quantity),
                new FormField("Format", format),
                new FormField("Encoding", encoding),
                new FormField("Notes", notes),
                new FormField("May sign in", active));

        assertEquals(new BigDecimal("12"), number.orElseThrow());
        assertEquals(6, form.getChildren().size());
    }

    /** The record of the form's sample. */
    private record MailServer(String host, Integer port, boolean signInNeeded, String user) {
    }

    /** What the form's sample stores its record in. */
    private interface MailServers {

        void store(MailServer server);
    }

    @Test
    @DisplayName("A form for a record: sections and typed fields, a record opened, changed and saved")
    void form() throws Exception {
        MailServer shown = new MailServer("smtp.example.org", 587, true, "noreply");
        BlockingQueue<MailServer> kept = new LinkedBlockingQueue<>();
        MailServers servers = kept::add;
        CompletableFuture<Runnable> saved = new CompletableFuture<>();
        onFxThread(() -> {
            Form form = new Form();
            FormSection server = form.addSection("Server", "The server that takes the mails.");
            FormEntry<String> host = server.add("Host", 4, new TextInput()).required()
                    .error(name -> name.contains("/") ? "takes the name only, without a folder" : null)
                    .help("Name or IP address, such as `smtp.example.org`.");
            FormEntry<Integer> port = server.add("Port", 2, new NumberInput(), FormConverter.wholeNumber())
                    .required()
                    .error(number -> number < 1 || number > 65535 ? "must be a whole number from 1 to 65535" : null)
                    .warning(number -> number != null && number == 25 ? "is open to everybody on most servers" : null);
            FormSection signIn = form.addSection("Sign-in");
            FormEntry<Boolean> needed = signIn.add("The server asks for a sign-in", 6, new SwitchInput());
            FormEntry<String> user = signIn.add("User name", 3, new TextInput()).required()
                    .showWhen(needed::getValue);
            signIn.foldable(() -> needed.getValue() ? user.getValue() : "without a sign-in");

            form.setOnSave(() -> {
                MailServer changed = new MailServer(host.getValue(), port.getValue(), needed.getValue(),
                        user.getValue());
                return CompletableFuture.runAsync(() -> servers.store(changed))
                        .thenApply(stored -> FormAnswer.done())
                        .orTimeout(30, TimeUnit.SECONDS);
            });

            form.open(() -> {
                host.setValue(shown.host());
                port.setValue(shown.port());
                needed.setValue(shown.signInNeeded());
                user.setValue(shown.user());
            });

            assertFalse(form.isChanged());
            port.setValue(465);
            assertTrue(form.isChanged());
            form.changedProperty().addListener((observable, before, changed) -> {
                if (!changed) {
                    saved.complete(() -> {
                        host.setValue("smtp.example.org/mail");
                        form.save();
                        assertEquals(List.of("Host"), form.lookupAll(".form-notice-link").stream()
                                .map(link -> ((Hyperlink) link).getText()).toList());
                        needed.setValue(false);
                        assertEquals("", user.getValue());
                        port.setValue(465);
                        port.note("Set to 465 for SSL/TLS.");
                    });
                }
            });
            form.save();
        });
        assertEquals(new MailServer("smtp.example.org", 465, true, "noreply"), kept.poll(10, TimeUnit.SECONDS));
        onFxThread(saved.get(10, TimeUnit.SECONDS));
    }

    /** The record of the sample of the form's answers. */
    private record Account(String address, String password) {
    }

    /** What the server makes of an account. */
    private enum Stored { STORED, ADDRESS_TAKEN, NO_CONNECTION }

    /** The server of the sample of the form's answers. */
    private interface Accounts {

        Stored store(Account account);

        boolean sendMail(String recipient);

        /** What is wrong with an account, by the server's names. */
        default Map<String, String> check(Account account) {
            return Map.of();
        }
    }

    @Test
    @DisplayName("What the server answers, and a button beside Save: at a field, as a whole, and done")
    void formAnswers() throws Exception {
        BlockingQueue<Object> asked = new LinkedBlockingQueue<>();
        Accounts accounts = new Accounts() {
            @Override
            public Stored store(Account account) {
                asked.add(account);
                return Stored.ADDRESS_TAKEN;
            }

            @Override
            public boolean sendMail(String recipient) {
                asked.add(recipient);
                return true;
            }
        };
        Form form = new Form();
        FormSection section = form.addSection("Account");
        FormEntry<String> address = section.add("Address", 3, new TextInput()).required();
        FormEntry<String> password = section.add("Password", 3, new PasswordInput()).required();

        form.setOnSave(() -> {
            Account changed = new Account(address.getValue(), password.getValue());
            return CompletableFuture.supplyAsync(() -> switch (accounts.store(changed)) {
                case STORED -> FormAnswer.done();
                case ADDRESS_TAKEN -> FormAnswer.failed(address, "belongs to another account");
                case NO_CONNECTION -> FormAnswer.failed("The server cannot be reached. Please try again later.");
            }).orTimeout(30, TimeUnit.SECONDS);
        });

        form.addAction("Send a test mail", () -> {
            String recipient = address.getValue();
            return CompletableFuture.supplyAsync(() -> accounts.sendMail(recipient)
                    ? FormAnswer.done("The mail is on its way to " + recipient + ".")
                    : FormAnswer.failed("The server did not take the mail."))
                    .orTimeout(30, TimeUnit.SECONDS);
        });

        // The answers come on the toolkit's thread, so the form is used there alone.
        onFxThread(() -> {
            form.openNew(() -> {
                address.setValue("anna@example.org");
                password.setValue("secret");
            });
            form.save();
        });
        assertEquals(new Account("anna@example.org", "secret"), asked.poll(10, TimeUnit.SECONDS));
        onFxThread(() -> {
            form.openNew(() -> {
                address.setValue("berta@example.org");
                password.setValue("secret");
            });
            ((Button) form.lookup(".form-action")).fire();
        });
        assertEquals("berta@example.org", asked.poll(10, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("A server that answers by its own names: at the fields of the form, and else about the whole")
    void formAnswersByName() throws Exception {
        Accounts accounts = new Accounts() {
            @Override
            public Stored store(Account account) {
                return Stored.STORED;
            }

            @Override
            public boolean sendMail(String recipient) {
                return true;
            }

            @Override
            public Map<String, String> check(Account account) {
                return Map.of("mail_address", "belongs to another account", "quota", "is used up");
            }
        };
        CompletableFuture<Runnable> answered = new CompletableFuture<>();
        onFxThread(() -> {
            Form form = new Form();
            FormSection section = form.addSection("Account");
            FormEntry<String> address = section.add("Address", 3, new TextInput()).required();
            FormEntry<String> password = section.add("Password", 3, new PasswordInput()).required();

            Map<String, FormEntry<?>> fields = Map.of("mail_address", address, "password", password);

            form.setOnSave(() -> {
                Account changed = new Account(address.getValue(), password.getValue());
                return CompletableFuture.supplyAsync(() -> {
                    Map<String, String> problems = accounts.check(changed);
                    if (problems.isEmpty()) {
                        return FormAnswer.done();
                    }
                    FormAnswer answer = FormAnswer.failed("");
                    for (Map.Entry<String, String> problem : problems.entrySet()) {
                        FormEntry<?> field = fields.get(problem.getKey());
                        answer = field == null ? answer.and(problem.getKey() + ": " + problem.getValue())
                                : answer.and(field, problem.getValue());
                    }
                    return answer;
                }).orTimeout(30, TimeUnit.SECONDS);
            });

            form.openNew(() -> {
                address.setValue("anna@example.org");
                password.setValue("secret");
            });
            form.applyCss();
            form.lookup(".form-progress").visibleProperty().addListener((observable, before, asks) -> {
                if (!asks) {
                    answered.complete(() -> {
                        assertEquals("Not saved: quota: is used up",
                                ((Label) form.lookup(".form-notice-text")).getText());
                        assertEquals(List.of("Address"), form.lookupAll(".form-notice-link").stream()
                                .map(link -> ((Hyperlink) link).getText()).toList());
                    });
                }
            });
            form.save();
        });
        onFxThread(answered.get(10, TimeUnit.SECONDS));
    }

    /** What the server of the sample of an answer's values stored. */
    private record StoredUser(String number) {
    }

    /** That server. */
    private interface UserServer {

        CompletableFuture<StoredUser> store(String name, String password);
    }

    @Test
    @DisplayName("A server that gives something back: the answer sets values that are saved already")
    void formAnswerWithValues() throws Exception {
        List<String> sent = new ArrayList<>();
        UserServer users = (name, password) -> {
            sent.add(name + "/" + password);
            return CompletableFuture.completedFuture(new StoredUser("4711"));
        };
        onFxThread(() -> {
            Form form = new Form();
            FormSection section = form.addSection("User");
            FormEntry<String> number = section.add("Number", 2, new TextInput());
            number.setReadOnly(true);
            FormEntry<String> name = section.add("Name", 4, new TextInput()).required();
            FormEntry<String> password = section.add("Password", 3, new PasswordInput())
                    .requiredWhen(form::isNewRecord);

            form.setOnSave(() -> users.store(name.getValue(), password.getValue())
                    .orTimeout(30, TimeUnit.SECONDS)
                    .thenApply(stored -> FormAnswer.done().withValues(() -> {
                        number.setValue(stored.number());
                        password.setValue("");
                    })));

            form.openNew(() -> { });
            name.setValue("Anna");
            password.setValue("secret");
            form.save();

            assertEquals(List.of("Anna/secret"), sent);
            assertEquals("4711", number.getValue());
            assertEquals("", password.getValue());
            assertFalse(form.isChanged(), "what the server gave back is no change");
            assertFalse(form.isNewRecord());
        });
    }

    @Test
    @DisplayName("Leaving a record: another one chosen in a list, a new one, and the window closed")
    void leavingARecord() throws Exception {
        CompletableFuture<Runnable> afterwards = new CompletableFuture<>();
        onFxThread(() -> {
            Stage stage = new Stage();
            Form form = new Form();
            FormEntry<String> name = form.addSection("Person").add("Name", 6, new TextInput());
            stage.setScene(new Scene(form));
            ListView<String> records = new ListView<>();
            records.getItems().setAll("Anna", "Berta");
            ObjectProperty<String> shown = new SimpleObjectProperty<>();
            Button newButton = new Button("New");
            List<String> asked = new ArrayList<>();
            form.setLeaveQuestion(request -> {
                asked.add(request.question());
                return LeaveQuestion.Choice.DISCARD;
            });

            records.getSelectionModel().selectedItemProperty().addListener((observable, before, chosen) -> {
                if (chosen != null && chosen != shown.get()) {
                    Platform.runLater(() -> {
                        records.getSelectionModel().select(shown.get());
                        form.leave(() -> {
                            form.open(() -> name.setValue(chosen));
                            shown.set(chosen);
                            records.getSelectionModel().select(chosen);
                        });
                    });
                }
            });

            newButton.setOnAction(event -> form.leave(() -> {
                form.openNew(() -> { });
                form.requestFocus();
            }));

            stage.setOnCloseRequest(event -> {
                event.consume();
                form.leave(stage::close);
            });

            records.getSelectionModel().select("Berta");
            afterwards.complete(() -> {
                assertEquals("Berta", name.getValue());
                name.setValue("Berta B.");
                newButton.fire();
                assertEquals("", name.getValue());
                assertSame(name.getInput().getFocusTarget(), stage.getScene().getFocusOwner());
                name.setValue("Carla");
                stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
                assertEquals(List.of("Save the changes?", "Save the changes?"), asked);
                assertFalse(form.isChanged());
            });
        });
        onFxThread(afterwards.get());
    }

    @Test
    @DisplayName("Settings that apply at once: each right value is stored by itself, and read again")
    void settingsThatApplyAtOnce() {
        Properties settings = new Properties();
        settings.setProperty("log.days", "7");

        Form form = new Form();
        form.setFooterVisible(false);
        FormSection general = form.addSection("General");
        FormEntry<Boolean> updates = general.add("Look for updates", 6, new SwitchInput());
        FormEntry<Integer> days = general.add("Days to keep the log", 3, new NumberInput(),
                        FormConverter.wholeNumber()).required()
                .error(number -> number < 1 ? "must be 1 or more" : null);

        Map<FormEntry<?>, String> keys = Map.of(updates, "updates", days, "log.days");
        form.setOnApplied(entry -> settings.setProperty(keys.get(entry), String.valueOf(entry.getValue())));
        form.open(() -> {
            updates.setValue(Boolean.valueOf(settings.getProperty("updates", "true")));
            days.setValue(Integer.valueOf(settings.getProperty("log.days", "30")));
        });

        assertTrue(updates.getValue());
        assertEquals(7, days.getValue());
        assertEquals(Map.of("log.days", "7"), settings);
        updates.setValue(false);
        days.setValue(0);
        assertEquals(Map.of("log.days", "7", "updates", "false"), settings);
        days.setValue(14);
        assertEquals(Map.of("log.days", "14", "updates", "false"), settings);
    }

    @Test
    @DisplayName("A form with tabs: one record over two tabs, whose errors are listed under their tabs")
    void formWithTabs() throws Exception {
        BlockingQueue<String> asked = new LinkedBlockingQueue<>();
        Predicate<String> reachable = asked::add;

        Form form = new Form();

        FormTab connection = form.addTab("Connection");
        FormSection server = connection.addSection("Server", "Where the files are.");
        FormEntry<String> host = server.add("Host", 4, new TextInput()).required();

        FormTab files = form.addTab("Files");
        FormSection folders = files.addSection("Folders");
        FormEntry<String> folder = folders.add("Remote folder", 6, new TextInput()).required()
                .error(path -> path.startsWith("/") ? null : "must start with /");

        form.addAction("Test connection", () -> {
            String address = host.getValue();
            return CompletableFuture.supplyAsync(() -> reachable.test(address)
                    ? FormAnswer.done("Connected to " + address + ".")
                    : FormAnswer.failed(host, "does not answer"))
                    .orTimeout(30, TimeUnit.SECONDS);
        }, connection);

        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        form.openNew(() -> folder.setValue("out"));
        form.save();
        assertEquals(List.of("Host", "Remote folder"), form.lookupAll(".form-notice-link").stream()
                .map(link -> ((Hyperlink) link).getText()).toList());
        host.setValue("files.example.org");
        folder.setValue("/out");
        form.save();
        assertFalse(form.isChanged());
        assertEquals("Files", files.getTitle());

        // Its answer comes on the toolkit's thread, so it is asked there.
        onFxThread(() -> {
            folder.setValue("out");
            ((Button) form.lookup(".form-action")).fire();
        });
        assertEquals("files.example.org", asked.poll(10, TimeUnit.SECONDS), "the folder is not its concern");
    }

    /** A setting of the sample with variables: typed, or the name of a variable. */
    private record Setting(String typed, String variable) {
    }

    /** The record of that sample. */
    private record Login(Setting host, Setting password) {
    }

    /** What that sample stores its record in. */
    private interface Logins {

        void store(Login login);
    }

    @Test
    @DisplayName("Values from variables in a form: the record holds the names, a secret has no value")
    void variablesInAForm() throws Exception {
        Login shown = new Login(new Setting("localhost", null), new Setting(null, "old.password"));
        BlockingQueue<Login> kept = new LinkedBlockingQueue<>();
        Logins logins = kept::add;

        Form form = new Form();
        form.getVariables().setAll(
                new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org"),
                new FormVariable("mail.port", FormVariableType.NUMBER, "587"),
                new FormVariable("mail.password", FormVariableType.SECRET));

        FormSection server = form.addSection("Server");
        FormEntry<String> host = server.add("Host", 6, new TextInput()).required().bindable()
                .error(name -> name.contains("/") ? "takes the name only, without a folder" : null);
        FormEntry<String> password = server.add("Password", 3, new PasswordInput()).required().bindable();

        Function<FormEntry<String>, Setting> settingOf = entry -> entry.getVariable() != null
                ? new Setting(null, entry.getVariable()) : new Setting(entry.getValue(), null);
        form.setOnSave(() -> {
            Login changed = new Login(settingOf.apply(host), settingOf.apply(password));
            return CompletableFuture.runAsync(() -> logins.store(changed))
                    .thenApply(stored -> FormAnswer.done())
                    .orTimeout(30, TimeUnit.SECONDS);
        });

        form.open(() -> {
            host.setValue(shown.host().typed());
            host.setVariable(shown.host().variable());
            password.setValue(shown.password().typed());
            password.setVariable(shown.password().variable());
        });

        assertFalse(form.isChanged());
        host.setVariable("mail.host");
        assertEquals("", host.getValue());
        form.save();
        assertEquals(List.of("Password"), form.lookupAll(".form-notice-link").stream()
                .map(link -> ((Hyperlink) link).getText()).toList(), "its variable is gone");
        password.setVariable("mail.password");
        onFxThread(form::save);
        assertEquals(new Login(new Setting(null, "mail.host"), new Setting(null, "mail.password")),
                kept.poll(10, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("A form in a dialog: shown by a button, closed by what the reader does, and asked what came of it")
    void formInADialog() throws Exception {
        onFxThread(() -> {
            Window owner = new Stage();
            Form form = new Form();
            FormEntry<String> name = form.addSection("Person").add("Name", 6, new TextInput());
            List<String> created = new ArrayList<>();
            form.setOnSave(() -> {
                created.add(name.getValue());
                return CompletableFuture.completedFuture(FormAnswer.done());
            });
            Button newUser = new Button("New user ...");
            ListView<String> users = new ListView<>();

            FormDialog dialog = new FormDialog(owner, "New user", form);
            dialog.setSaveText("Create user");

            newUser.setOnAction(event -> {
                form.openNew(() -> { });
                if (dialog.showAndWait()) {
                    users.getItems().add(name.getValue());
                }
            });

            // Not by the button, which would show the window.
            form.openNew(() -> { });
            name.setValue("Anna");
            Scene scene = dialog.getStage().getScene();
            assertEquals("Cancel", ((Button) scene.lookup(".form-cancel")).getText());
            Button save = (Button) scene.lookup(".form-save");
            assertEquals("Create user", save.getText());
            save.fire();
            assertEquals(List.of("Anna"), created);
            assertTrue(dialog.isSaved());
            assertEquals("Anna", name.getValue());
        });
    }

    @Test
    @DisplayName("Any other control in a form: its value in a property of its own, no label above it")
    void controlInAForm() {
        List<String> allGroups = List.of("Accounting", "Logistics", "Sales");
        Form form = new Form();

        TwinColumnSelector<String> selector = new TwinColumnSelector<>();
        selector.setAvailableHeader("Groups");
        selector.setSelectedHeader("Member of");
        selector.setItems(allGroups, List.of());
        ObjectProperty<List<String>> memberOf = new SimpleObjectProperty<>(List.of());
        selector.getSelectedItems().addListener((ListChangeListener<String>) change ->
                memberOf.set(List.copyOf(selector.getSelectedItems())));
        memberOf.addListener((observable, before, chosen) -> {
            if (!selector.getSelectedItems().equals(chosen)) {
                selector.setItems(allGroups, chosen);
            }
        });

        FormSection permissions = form.addSection("Permissions");
        FormEntry<List<String>> groups = permissions
                .add("Groups", 6, new NodeInput<>(selector, memberOf)).hideLabel();

        form.open(() -> groups.setValue(List.of("Sales")));
        assertEquals(List.of("Sales"), selector.getSelectedItems());
        assertEquals(List.of("Accounting", "Logistics"), selector.getAvailableItems());
        assertFalse(form.isChanged());
        selector.getSelectedItems().add("Logistics");
        assertEquals(List.of("Sales", "Logistics"), groups.getValue());
        assertTrue(form.isChanged());
    }

    @Test
    @DisplayName("A control with entries that change themselves: a list of values beside them, and read-only its way")
    void keyValueEditorInAForm() {
        Form form = new Form();
        FormSection request = form.addSection("Request");

        KeyValueEditor editor = new KeyValueEditor();
        editor.setTitle("Headers");
        ObjectProperty<List<KeyValueEntry.Snapshot>> pairs = new SimpleObjectProperty<>(List.of());
        ObservableList<KeyValueEntry> rows = FXCollections.observableArrayList(row -> new Observable[] {
                row.enabledProperty(), row.keyProperty(), row.valueProperty(), row.maskedProperty()});
        editor.getEntries().addListener((ListChangeListener<KeyValueEntry>) change ->
                rows.setAll(editor.getEntries()));
        rows.addListener((ListChangeListener<KeyValueEntry>) change -> pairs.set(editor.snapshot()));
        pairs.addListener((observable, before, shown) -> {
            if (!editor.snapshot().equals(shown)) {
                editor.getEntries().setAll(shown.stream().map(pair -> new KeyValueEntry(
                        pair.enabled(), pair.key(), pair.value(), pair.masked())).toList());
            }
        });

        NodeInput<List<KeyValueEntry.Snapshot>> input = new NodeInput<>(editor, pairs);
        input.setDisabledWhenReadOnly(false);
        editor.editableProperty().bind(input.readOnlyProperty().not());
        FormEntry<List<KeyValueEntry.Snapshot>> headers = request.add("Headers", 6, input).hideLabel();

        KeyValueEntry.Snapshot accept = new KeyValueEntry.Snapshot(true, "Accept", "text/csv", false);
        KeyValueEntry.Snapshot token = new KeyValueEntry.Snapshot(true, "Token", "1234", true);
        form.open(() -> headers.setValue(List.of(accept, token)));
        assertEquals(List.of(accept, token), editor.snapshot());
        assertFalse(form.isChanged());

        editor.getEntries().getFirst().setValue("text/plain");
        assertTrue(form.isChanged(), "an edit in a row");
        editor.getEntries().getFirst().setValue("text/csv");
        assertFalse(form.isChanged());
        editor.getEntries().getLast().setValue("5678");
        editor.getEntries().add(new KeyValueEntry("Host", "example.org"));
        assertEquals("5678", headers.getValue().get(1).value());
        ((Button) form.lookup(".form-discard")).fire();
        assertEquals(List.of(accept, token), editor.snapshot());
        assertFalse(form.isChanged());

        input.setReadOnly(true);
        assertFalse(editor.isEditable());
        assertFalse(editor.isDisabled());
    }

    @Test
    @DisplayName("Path input: mode, filters and base directory")
    void pathInput() {
        PathInput file = new PathInput();
        file.setMode(PathMode.OPEN);
        file.getFilters().add(new PathFilter("CSV files", List.of("*.csv")));
        file.setBaseDirectory(Path.of("data"));
        file.setValue("orders/2026.csv");
        Optional<Path> path = file.toPath();

        assertTrue(path.isPresent());
    }

    @Test
    @DisplayName("Date input: a bound, the date and the example in the field's format")
    void dateInput() {
        DateInput due = new DateInput();
        due.setMin(LocalDate.of(2026, 1, 1));
        due.setDate(LocalDate.of(2026, 12, 31));
        Optional<LocalDate> date = due.toDate();
        String example = due.getExampleText();

        assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), date);
        due.setValue(example);
        assertTrue(due.toDate().isPresent());
    }

    @Test
    @DisplayName("Cron input: the format, the problem and the description")
    void cronInput() {
        CronInput schedule = new CronInput();
        schedule.setFormat(CronFormat.UNIX);
        schedule.setValue("0 9 * * 1-5");
        String meaning = schedule.getDescription();
        String problem = schedule.getProblem();

        assertFalse(meaning.isEmpty());
        assertTrue(problem.isEmpty());
        schedule.setValue("0 24 * * *");
        assertFalse(schedule.getProblem().isEmpty());
    }

    @Test
    @DisplayName("Binding: the application offers variables and listens to the bound name")
    void binding() {
        TextInput customer = new TextInput();
        customer.getBinding().setBindable(true);
        customer.getBinding().getCandidates().setAll(
                new BindingCandidate("customer.name", "Text"),
                new BindingCandidate("customer.city", "Text"));
        List<String> boundNames = new ArrayList<>();
        customer.getBinding().boundNameProperty().addListener(
                (observable, oldName, newName) -> boundNames.add(newName));

        customer.getBinding().setBoundName("customer.name");
        assertTrue(customer.getBinding().isBound());
        assertEquals(List.of("customer.name"), boundNames);
    }

    @Test
    @DisplayName("Search: a field that filters a list, and a field with suggestions")
    void search() {
        ObservableList<String> cities = FXCollections.observableArrayList("Basel", "Bern", "Zürich");
        FilteredList<String> shown = new FilteredList<>(cities);
        ListView<String> list = new ListView<>(shown);
        SearchInput search = new SearchInput();
        search.filter(shown, city -> city);

        SuggestionInput<String> city = new SuggestionInput<>();
        city.getItems().setAll(cities);
        city.setItemText(item -> item);
        city.setSearchTexts(item -> List.of(item));
        List<String> chosen = new ArrayList<>();
        city.setOnItemChosen(chosen::add);
        city.setChevronVisible(true);
        city.setChevronText("Show all cities");

        search.setText("zurich");
        assertEquals(List.of("Zürich"), new ArrayList<>(list.getItems()));
        assertTrue(chosen.isEmpty());
        assertTrue(city.isChevronVisible());
    }

    @Test
    @DisplayName("Markdown view: the text, links, images, an own language, the zoom, the margins and the source"
            + " line")
    void markdownView() {
        MarkdownView view = new MarkdownView("# Release notes\n\nSee [the guide](https://example.com/guide).");
        List<String> opened = new ArrayList<>();
        view.setOnLinkAction(opened::add);
        view.setImageBase(Path.of("docs").toUri().toString());
        view.setRemoteImages(false);
        view.getCodeLanguages().put("todo", code -> {
            List<CodePiece> pieces = new ArrayList<>();
            int at = code.indexOf("TODO");
            while (at >= 0) {
                pieces.add(new CodePiece(at, at + 4, CodeCategory.KEYWORD));
                at = code.indexOf("TODO", at + 4);
            }
            return pieces;
        });
        view.setZoom(1.25);
        view.setLeftMargin(48);
        view.setRightMargin(48);
        view.updateMarkdown("# Release notes\n\nNow with search.\n\nSee [the guide](https://example.com/guide).");
        int editorLine = view.searchMatchSourceLine().orElse(view.topSourceLine().orElse(1));
        List<Integer> editorLines = new ArrayList<>();
        view.setContextMenuCallback((items, place) -> {
            MenuItem openInEditor = new MenuItem("Open in Editor");
            openInEditor.setOnAction(event -> editorLines.add(place.sourceLine().orElse(editorLine)));
            items.addAll(new SeparatorMenuItem(), openInEditor);
        });

        assertEquals(1, editorLine, "no search, the top block: the heading on line 1");
        assertNotNull(view.getContextMenuCallback());
        assertEquals(List.of(), editorLines, "nothing opened before a menu entry was chosen");
        assertTrue(view.getCodeLanguages().containsKey("java"));
        assertEquals(1.25, view.getZoom(), 0.001);
        assertEquals(48, view.getLeftMargin());
        assertEquals(48, view.getRightMargin());
        assertEquals("# Release notes\n\nNow with search.\n\nSee [the guide](https://example.com/guide).",
                view.getMarkdown());
        view.markdownProperty().bind(new SimpleStringProperty("# Bound"));
        assertThrows(RuntimeException.class, () -> view.updateMarkdown("# Another version"),
                "updateMarkdown throws while the text is bound");
    }

    @Test
    @DisplayName("Markdown view with typed emojis: a name shows as its emoji, a smiley stays as typed")
    void markdownViewTypedEmojis() {
        MarkdownView grammar = new MarkdownView("Released :rocket:\n\nA list ends with :) and a map with :|");
        grammar.setConvertSmileys(false);

        Scene scene = new Scene(grammar, 800, 600);
        ThemeManager.apply(scene);
        grammar.applyCss();
        grammar.layout();
        assertFalse(grammar.isConvertSmileys());
        assertTrue(grammar.isConvertEmojiNames());
        assertEquals(List.of("rocket"), grammar.lookupAll(".markdown-emoji").stream()
                .map(Node::getAccessibleText).toList());
    }

    @Test
    @DisplayName("Markdown view fitted to its content: a short message gives a narrow view as high as its text")
    void markdownViewFittedToItsContent() {
        MarkdownView message = new MarkdownView("A short **message** with `code`.\nTyped on two lines.");
        message.setFitToContent(true);
        message.setKeepLineBreaks(true);
        message.setZoomBarVisible(false);
        message.setMaxWidth(480);
        VBox card = new VBox(message);
        card.setFillWidth(false);

        Scene scene = new Scene(card, 800, 600);
        ThemeManager.apply(scene);
        card.applyCss();
        card.layout();
        assertTrue(message.isFitToContent());
        assertTrue(message.isKeepLineBreaks());
        assertTrue(message.getWidth() < 480, "narrower than the maximum: " + message.getWidth());
        assertEquals(message.prefHeight(message.getWidth()), message.getHeight(), "as high as its text");
        message.setMarkdown("word ".repeat(200));
        card.applyCss();
        card.layout();
        assertEquals(480, message.getWidth(), "a long text wraps at the maximum");
        assertEquals(message.prefHeight(480), message.getHeight(), "as high as its wrapped text");
    }

    @Test
    @DisplayName("Search in a Markdown view: a search field connected to the view, a menu item for F3 and the"
            + " direction")
    void markdownSearch() {
        MarkdownView document = new MarkdownView("# Offices\n\nZürich and Bern.\n\nThe office in Zurich opens at nine.");
        SearchInput searchField = new SearchInput();
        searchField.search(document);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        VBox reader = new VBox(8, new HBox(8, searchField), document);
        VBox.setVgrow(document, Priority.ALWAYS);

        MenuItem findNext = new MenuItem("Find next");
        findNext.setAccelerator(new KeyCodeCombination(KeyCode.F3));
        findNext.setOnAction(event -> document.nextSearchMatch());
        CheckMenuItem upwards = new CheckMenuItem("Search upwards");
        upwards.selectedProperty().addListener((observable, wasOn, isOn) ->
                document.setSearchDirection(isOn ? SearchDirection.BACKWARD : SearchDirection.FORWARD));

        searchField.setText("zurich");
        assertEquals("zurich", document.getSearchText());
        assertEquals(2, document.getSearchMatchCount(), "Zürich and Zurich");
        assertEquals(0, document.getSearchMatchIndex());
        findNext.fire();
        assertEquals(1, document.getSearchMatchIndex());
        upwards.setSelected(true);
        findNext.fire();
        assertEquals(0, document.getSearchMatchIndex(), "upwards, the match above");

        document.clearSearch();
        assertEquals("", searchField.getText(), "the field follows the view");
        assertEquals(-1, document.getSearchMatchIndex());
        assertEquals(2, reader.getChildren().size());
    }

    @Test
    @DisplayName("Commands: a registry for the window, groups, a context, bound controls, a tooltip, the kept keys")
    void commands() {
        MarkdownView documentView = new MarkdownView("# Notes");
        Button saveButton = new Button("Save");
        MenuItem saveItem = new MenuItem("Save");
        Scene scene = new Scene(new VBox(saveButton, documentView));
        List<String> saved = new ArrayList<>();

        CommandRegistry registry = new CommandRegistry(scene);
        CommandGroup file = registry.addGroup("file", "File");
        CommandGroup view = registry.addGroup("view", "View");
        CommandContext inDocument = registry.addContext("document", "Document", documentView);

        Command save = registry.addCommand(file, "file.save", "Save",
                Shortcut.of(KeyCode.S, Shortcut.Modifier.CTRL), () -> saved.add(documentView.getMarkdown()));
        registry.addCommand(view, "view.zoom-in", "Zoom in", Shortcut.of('+', Shortcut.Modifier.CTRL),
                () -> documentView.setZoom(documentView.getZoom() + 0.25));
        registry.addFixedCommand(view, inDocument, "document.copy", "Copy",
                Shortcut.of(KeyCode.C, Shortcut.Modifier.CTRL), null);
        save.bind(saveItem);
        save.bind(saveButton);
        Tooltip saveTip = new Tooltip();
        saveTip.textProperty().bind(Bindings.when(save.shortcutDisplayTextProperty().isEmpty())
                .then("Save")
                .otherwise(Bindings.concat("Save (", save.shortcutDisplayTextProperty(), ")")));
        saveButton.setTooltip(saveTip);

        registry.setChangedShortcuts(storedKeys());
        registry.changedShortcutsProperty().addListener(
                (observable, oldKeys, newKeys) -> storeKeys(newKeys));

        assertEquals("Save (Ctrl+Shift+S)", saveTip.getText(), "the stored key, handed back");
        assertEquals("Ctrl+Shift+S", saveItem.getAccelerator().getDisplayText());
        saveButton.requestFocus();
        saveButton.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.S, true, true, false, false));
        assertEquals(List.of("# Notes"), saved);
        registry.resetShortcuts();
        assertEquals("Save (Ctrl+S)", saveTip.getText());
        assertEquals(Map.of(), keptKeys, "the application heard the keys change and kept them");
    }

    @Test
    @DisplayName("Shortcuts editor: the dialog's content on a page of the application's own, with its own buttons")
    void shortcutsEditor() {
        CommandRegistry registry = new CommandRegistry(new Scene(new VBox()));
        CommandGroup file = registry.addGroup("file", "File");
        registry.addCommand(file, "file.open", "Open", Shortcut.of(KeyCode.O, Shortcut.Modifier.CTRL), () -> { });

        ShortcutsEditor editor = new ShortcutsEditor(registry);
        Button applyKeys = new Button("Apply");
        applyKeys.disableProperty().bind(editor.hasChangesProperty().not().or(editor.hasConflictsProperty()));
        applyKeys.setOnAction(event -> editor.apply());
        Button discardKeys = new Button("Discard");
        discardKeys.disableProperty().bind(editor.hasChangesProperty().not());
        discardKeys.setOnAction(event -> editor.discard());

        assertTrue(applyKeys.isDisabled(), "nothing changed yet");
        assertTrue(discardKeys.isDisabled());
    }

    /** Stands for the application's own storage of the keys the user changed. */
    private static Map<String, String> storedKeys() {
        return Map.of("file.save", "Ctrl+Shift+S");
    }

    /** What the application kept last, by {@link #storeKeys(Map)}. */
    private Map<String, String> keptKeys;

    /** Stands for the application's own storage of the keys the user changed. */
    private void storeKeys(Map<String, String> keys) {
        keptKeys = keys;
    }

    @Test
    @DisplayName("Navigation tree: the application's tree items, icons, a search by a hidden text, opening on"
            + " selection, a placeholder and a selection from code")
    void navigationTree() {
        TreeItem<String> pages = new TreeItem<>("Guide");
        TreeItem<String> start = new TreeItem<>("Getting Started");
        start.getChildren().addAll(new TreeItem<>("Installation"), new TreeItem<>("First Window"));
        pages.getChildren().addAll(start, new TreeItem<>("Release Notes"));

        NavigationTree<String> guide = new NavigationTree<>(pages);
        guide.setIconFunction(page -> page.equals("Getting Started") ? null : BootstrapIcons.FILE_TEXT);
        guide.setSearchTextFunction(page -> page + "\n" + summaryOf(page));
        guide.setOpenMode(OpenMode.SELECTION);
        List<String> openedPages = new ArrayList<>();
        guide.setOnOpen(page -> {
            if (!page.equals("Getting Started")) {
                openedPages.add(page);
            }
        });
        guide.setPlaceholder(new Label("No pages yet"));
        guide.select("Installation");

        assertEquals("Installation", guide.getSelectedValue());
        assertEquals(List.of(), openedPages, "a selection from code opens nothing");
        guide.getSearchInput().setText("maven");
        TreeItem<String> shown = guide.getTreeView().getRoot();
        assertEquals(1, shown.getChildren().size(), "only the chapter above the hit");
        assertEquals("Installation", shown.getChildren().get(0).getChildren().get(0).getValue(),
                "found by its summary, which the tree does not show");
        assertEquals("Installation", guide.getSelectedValue(), "the selection stays through the search");
        guide.getSearchInput().setText("");
        assertSame(pages, guide.getTreeView().getRoot(), "the application's own tree again");
    }

    /** Stands for the application's own text of a page, which the search finds and the tree does not show. */
    private static String summaryOf(String page) {
        return page.equals("Installation") ? "Maven coordinates and the module path" : "";
    }

    @Test
    @DisplayName("Side bar: tabs with a navigation tree and a list, the list's own button and menu item and its badge"
            + " of unread notes, the commands, and the layout kept by the application")
    void sideBar() {
        NavigationTree<String> guide = new NavigationTree<>(new TreeItem<>("Guide"));

        ListView<String> notes = new ListView<>(FXCollections.observableArrayList("Call the printer service"));
        Button newNote = new Button();
        newNote.getStyleClass().add("icon-button");
        newNote.setGraphic(new FontIcon(BootstrapIcons.PLUS));
        newNote.setTooltip(new Tooltip("New Note"));
        newNote.setOnAction(event -> notes.getItems().add("A new note"));
        MenuItem clearNotes = new MenuItem("Clear Notes");
        clearNotes.setOnAction(event -> notes.getItems().clear());
        IntegerProperty unreadNotes = new SimpleIntegerProperty(2);

        SideBarTab guideTab = new SideBarTab("guide", "Guide", BootstrapIcons.BOOK, guide);
        SideBarTab notesTab = new SideBarTab("notes", "Notes", BootstrapIcons.STICKY, notes);
        notesTab.getHeaderButtons().add(newNote);
        notesTab.getMenuItems().add(clearNotes);
        notesTab.badgeProperty().bind(unreadNotes);
        notesTab.setBadgeTextFormat("{0} unread");
        SideBar sideBar = new SideBar();
        sideBar.getTabs().addAll(guideTab, notesTab);

        BorderPane window = new BorderPane(new TextArea());
        window.setLeft(sideBar);
        Scene scene = new Scene(window, 1000, 700);
        ThemeManager.apply(scene);
        CommandRegistry registry = new CommandRegistry(scene);
        sideBar.registerCommands(registry, registry.addGroup("view", "View"), "sidebar");

        BooleanProperty canLock = new SimpleBooleanProperty(true);
        Command lockCommand = registry.addCommand(registry.addGroup("window", "Window"), "window.lock", "Lock Window",
                Shortcut.of(KeyCode.L, Shortcut.Modifier.CTRL), this::lockWindow);
        lockCommand.disabledProperty().bind(canLock.not());
        SideBarAction lockAction = new SideBarAction("Lock", BootstrapIcons.LOCK, lockCommand);
        lockAction.visibleProperty().bind(canLock);
        sideBar.getActions().add(lockAction);

        sideBar.setContentWidth(storedWidth());
        for (SideBarTab tab : sideBar.getTabs()) {
            if (tab.getId().equals(storedTabId())) {
                sideBar.setSelectedTab(tab);
            }
        }
        sideBar.setCollapsed(storedCollapsed());
        InvalidationListener keepLayout = observable -> storeLayout(sideBar.getContentWidth(),
                sideBar.getSelectedTab() == null ? "" : sideBar.getSelectedTab().getId(), sideBar.isCollapsed());
        sideBar.contentWidthProperty().addListener(keepLayout);
        sideBar.selectedTabProperty().addListener(keepLayout);
        sideBar.collapsedProperty().addListener(keepLayout);

        assertSame(notesTab, sideBar.getSelectedTab(), "the stored tab");
        assertEquals(300, sideBar.getContentWidth(), "the stored width");
        assertFalse(sideBar.isCollapsed());
        List<String> commandIds = new ArrayList<>();
        for (Command command : registry.getCommands()) {
            commandIds.add(command.getId());
        }
        assertEquals(List.of("sidebar.show.guide", "sidebar.show.notes", "sidebar.hide", "sidebar.search",
                "window.lock"), commandIds);
        newNote.fire();
        assertEquals(List.of("Call the printer service", "A new note"), notes.getItems());
        clearNotes.fire();
        assertEquals(List.of(), notes.getItems());
        ToggleButton notesButton = (ToggleButton) sideBar.lookupAll(".side-bar-tab").stream()
                .filter(button -> button.getAccessibleText().startsWith("Notes")).findFirst().orElseThrow();
        assertEquals("Notes, 2 unread", notesButton.getAccessibleText(), "the badge's count for a screen reader");
        assertEquals("Notes, 2 unread (Alt+2)", notesButton.getTooltip().getText());
        unreadNotes.set(0);
        assertEquals(0, notesTab.getBadge(), "the badge follows the application's count");
        assertEquals("Notes", notesButton.getAccessibleText());
        ButtonBase lockButton = (ButtonBase) sideBar.lookup(".side-bar-action");
        assertEquals("Lock", lockButton.getAccessibleText());
        assertEquals("Lock (Ctrl+L)", lockButton.getTooltip().getText(), "the tooltip names the command's key");
        lockButton.fire();
        assertTrue(windowLocked, "the button ran the command");
        assertSame(notesTab, sideBar.getSelectedTab(), "and opened no tab");
        canLock.set(false);
        assertNull(sideBar.lookup(".side-bar-action"), "no button while the window cannot lock");
        assertTrue(lockCommand.isDisabled(), "and no key");
        sideBar.setCollapsed(true);
        assertEquals("notes", keptTabId, "the application heard the change and kept the layout");
        assertTrue(keptCollapsed);
        assertEquals(300, keptWidth);
    }

    /** Whether the application's own action ran, by {@link #lockWindow()}. */
    private boolean windowLocked;

    /** Stands for the application's own action that the side bar's action button and its key run. */
    private void lockWindow() {
        windowLocked = true;
    }

    /** Stands for the application's own storage of the side bar's width. */
    private static double storedWidth() {
        return 300;
    }

    /** Stands for the application's own storage of the side bar's open tab. */
    private static String storedTabId() {
        return "notes";
    }

    /** Stands for the application's own storage of whether the side bar was collapsed. */
    private static boolean storedCollapsed() {
        return false;
    }

    /** What the application kept last, by {@link #storeLayout(double, String, boolean)}. */
    private double keptWidth;
    private String keptTabId;
    private boolean keptCollapsed;

    /** Stands for the application's own storage of the side bar's layout. */
    private void storeLayout(double width, String tabId, boolean collapsed) {
        keptWidth = width;
        keptTabId = tabId;
        keptCollapsed = collapsed;
    }

    @Test
    @DisplayName("Chat: the list in a side bar tab with the sum of the unread counts, the view with every handler on "
            + "the application's backend, the open room marked read, also when the window comes back, the view's "
            + "commands")
    void chat() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            anna.setOnline(true);
            anna.setColor(Color.web("#F2C94C"));
            ChatRoom withAnna = new ChatRoom("room-17", ChatRoomKind.DIRECT, "Anna");
            withAnna.getMembers().addAll(lena, anna);
            ChatMessage plan = new ChatMessage(41, anna, Instant.parse("2026-12-08T09:15:00Z"),
                    new ChatContent.Text("The **plan** is ready."));
            plan.setNote("Sent at 09:40 by Anna's clock, 25 minutes from the server's time.");
            withAnna.getMessages().add(plan);
            withAnna.getMessages().add(new ChatMessage(42, anna, Instant.parse("2026-12-08T09:16:00Z"),
                    new ChatContent.Secret("WLAN Zuhause", "correct horse battery staple")));
            withAnna.setHasOlder(true);
            withAnna.setUnreadCount(1);
            model.setMe(lena);
            model.getRooms().add(withAnna);
            model.setLayout(storedChatLayout());
            model.getSounds().setAll(ChatSound.standard(model.getTexts()));
            model.setSoundsOff(storedSoundsOff());
            withAnna.setNotificationSound(model.getSounds().getFirst());
            withAnna.setVolume(0.7);

            IntegerProperty unread = new SimpleIntegerProperty();
            InvalidationListener sumUnread = observable -> unread.set(
                    model.getRooms().stream().mapToInt(ChatRoom::getUnreadCount).sum());
            for (ChatRoom room : model.getRooms()) {
                room.unreadCountProperty().addListener(sumUnread);
            }
            sumUnread.invalidated(null);
            ChatList list = new ChatList(model);
            SideBarTab chats = new SideBarTab("chats", "Chats", BootstrapIcons.CHAT_DOTS, list);
            chats.badgeProperty().bind(unread);
            chats.badgeTextFormatProperty().bind(model.getTexts().unreadTextProperty());
            SideBar sideBar = new SideBar();
            sideBar.setMenuButtonVisible(false);
            sideBar.getTabs().add(chats);

            SystemFiles systemFiles = new SystemFiles(getHostServices()::showDocument);
            ChatView view = new ChatView(model);
            view.setOnSend((room, markdown) -> backend.send(room, markdown));
            view.setOnSendSecret((room, secret) -> backend.sendSecret(room, secret));
            view.setOnLoadOlder(room -> backend.loadOlder(room));
            view.setOnSendFiles((room, paths) -> paths.forEach(path -> backend.upload(room, path)));
            view.getFileSources().add(new ChatFileSource("From my files...", room -> openOwnFilesDialog(room)));
            view.setOnCancel(file -> backend.cancel(file));
            view.setOnRetry(file -> backend.retry(file));
            view.setOnDismiss(file -> model.getOpenRoom().getUploads().remove(file));
            view.setOnSave((file, path) -> backend.download(file, path));
            view.setOnOpenFile(file -> systemFiles.open(file.getSavedTo())
                    .whenComplete((done, failure) -> reportFailure(failure)));
            view.setOnShowInFolder(file -> systemFiles.showInFolder(file.getSavedTo())
                    .whenComplete((done, failure) -> reportFailure(failure)));
            view.setOnDelete(message -> backend.delete(message));
            view.setOnOpenLink(address -> openLink(address));
            view.setOnTyping((room, typing) -> backend.typing(room, typing));
            view.setSecretShowTime(Duration.ofSeconds(15));
            view.setSecretClipboardTime(Duration.ofSeconds(45));

            model.openRoomProperty().addListener((observable, before, room) -> {
                if (room != null && room.getUnreadCount() > 0) {
                    backend.markRead(room);
                    room.setUnreadCount(0);
                }
            });
            model.showMeOnlineProperty().addListener((observable, before, show) -> backend.showMeOnline(show));
            model.layoutProperty().addListener((observable, before, layout) -> storeChatLayout(layout));
            model.soundsOffProperty().addListener((observable, before, off) -> storeSoundsOff(off));
            withAnna.notificationSoundProperty().addListener(observable -> storeSound(withAnna));
            withAnna.volumeProperty().addListener(observable -> storeSound(withAnna));

            BorderPane window = new BorderPane(view);
            window.setLeft(sideBar);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            CommandRegistry registry = new CommandRegistry(scene);
            CommandGroup chat = registry.addGroup("chat", "Chat");
            view.registerCommands(registry, chat, "chat");
            list.registerCommands(registry, chat, "chats");
            scene.windowProperty().flatMap(Window::focusedProperty).addListener((observable, was, focused) -> {
                ChatRoom room = model.getOpenRoom();
                if (Boolean.TRUE.equals(focused) && room != null && room.getUnreadCount() > 0) {
                    model.readerReturns();
                    backend.markRead(room);
                    room.setUnreadCount(0);
                }
            });
            Command lockCommand = registry.addCommand(registry.addGroup("window", "Window"), "window.lock", "Lock Window",
                    Shortcut.of(KeyCode.L, Shortcut.Modifier.CTRL), () -> {
                        view.concealSecrets();
                        lockWindow();
                    });

            window.applyCss();
            window.layout();
            assertEquals(1, chats.getBadge(), "the sum of the rooms' unread counts");
            ToggleButton chatsButton = (ToggleButton) sideBar.lookup(".side-bar-tab");
            assertEquals("Chats, 1 unread", chatsButton.getAccessibleText(), "the badge's count for a screen reader");
            assertEquals(List.of("chat.search", "chat.show.chat", "chat.show.files", "chat.ring", "chat.emoji",
                    "chat.send", "chat.new.line", "chat.remove.all.attached", "chat.remove.attached",
                    "chat.paste.other", "chat.context.menu", "chat.search.older", "chat.search.newer",
                    "chat.search.close", "chats.context.menu", "window.lock"),
                    registry.getCommands().stream().map(Command::getId).toList(), "no New room without onNewRoom");
            model.setOpenRoom(withAnna);
            assertTrue(backend.calls.contains("read room-17"), "the application marked the opened room read");
            window.applyCss();
            window.layout();
            assertEquals("Sent at 09:40 by Anna's clock, 25 minutes from the server's time.",
                    ((Label) view.lookup(".chat-note-icon")).getTooltip().getText(), "the note beside the time");
            assertEquals("********", ((Label) view.lookup(".chat-secret-stars")).getText(), "the secret hidden");
            ((Button) view.lookup(".chat-secret-show")).fire();
            window.applyCss();
            window.layout();
            assertTrue(view.lookup(".chat-secret-value").isVisible(), "the reader revealed the secret");
            // With the side bar sample in the same window, its lock action takes this command.
            sideBar.getActions().add(new SideBarAction("Lock", BootstrapIcons.LOCK, lockCommand));
            ((ButtonBase) sideBar.lookup(".side-bar-action")).fire();
            window.applyCss();
            window.layout();
            assertTrue(windowLocked, "the application locked its window");
            assertFalse(view.lookup(".chat-secret-value").isVisible(), "and the view concealed the secret first");
            assertTrue(view.lookup(".chat-secret-stars").isVisible());
            assertEquals(0, chats.getBadge());
            view.getOnSend().apply(withAnna, "Thanks!");
            assertTrue(backend.calls.contains("send room-17 Thanks!"));
            view.getOnSendSecret().apply(withAnna, new ChatContent.Secret("WLAN", "correct horse"));
            assertTrue(backend.calls.contains("secret room-17 WLAN"));
            view.getFileSources().getFirst().action().accept(withAnna);
            assertTrue(backend.calls.contains("own files for room-17"), "the application's own dialog of files");
            model.setShowMeOnline(true);
            assertTrue(backend.calls.contains("online true"), "the application sent the reader's switch");
            ((TextArea) view.lookup(".chat-input-text")).appendText("On my way");
            assertTrue(backend.calls.contains("typing room-17 true"), "the application passed the reader's typing on");
            model.getTexts().setUnreadText("{0} ungelesen");
            withAnna.setUnreadCount(3);
            assertEquals("Chats, 3 ungelesen", chatsButton.getAccessibleText(), "the badge follows the texts");
            assertSame(ChatLayout.EMPTY, model.getLayout(), "the stored layout, empty the first time");
        });
    }

    @Test
    @DisplayName("Chat room's state: the mark on the room's row, the notice with the application's actions in the"
            + " input's place, a line between the messages, a group's members and actions behind the settings button,"
            + " New room and a left room's Remove from list in the chat list")
    void chatRoomState() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatList list = new ChatList(model);
            ChatView view = new ChatView(model);

            ChatRoom birthday = new ChatRoom("room-23", ChatRoomKind.GROUP, "Birthday");
            birthday.getMembers().addAll(lena, anna);
            birthday.setMark("Invitation");
            birthday.setNotice(new ChatNotice("Anna invites you to this room.", List.of(
                    new ChatAction.Run("Accept", () -> backend.accept(birthday)),
                    new ChatAction.Run("Decline", () -> backend.decline(birthday)))));
            ChatLine made = new ChatLine(Instant.parse("2026-12-08T09:00:00Z"), "Anna made the room");
            made.setNote("For Ben's birthday on 20 December.");
            birthday.getLines().add(made);
            birthday.setUnreadCount(1);
            birthday.setUnreadBesidesMessages(1);
            model.getRooms().add(birthday);

            ChatPerson ben = new ChatPerson("ben", "Ben");
            ChatRoom family = new ChatRoom("room-31", ChatRoomKind.GROUP, "Family");
            family.getMembers().addAll(lena, anna);
            family.getMemberLines().setAll(
                    new ChatMemberLine(lena, "Creator", List.of()),
                    new ChatMemberLine(anna, "Member", List.of(
                            new ChatAction.Confirm("Remove", "Remove Anna?", () -> backend.remove(family, anna)))));
            family.getRoomActions().setAll(
                    new ChatAction.AskPersons("Invite", List.of(ben), persons -> backend.invite(family, persons)),
                    new ChatAction.AskName("Rename", family.getTitle(), name -> backend.rename(family, name)),
                    new ChatAction.Confirm("Delete room", "Delete Family for everyone?", true,
                            () -> backend.deleteRoom(family)));
            model.getRooms().add(family);
            list.getNewRoomPersons().setAll(anna, ben);
            list.setOnNewRoom((name, persons) -> backend.createRoom(name, persons));

            ChatRoom climbing = new ChatRoom("room-40", ChatRoomKind.GROUP, "Climbing");
            climbing.setMark("Left");
            climbing.setNotice(new ChatNotice("You left this room."));
            climbing.getListActions().setAll(new ChatAction.Run("Remove from list", () -> {
                model.getRooms().remove(climbing);
                return backend.forget(climbing);
            }));
            model.getRooms().add(climbing);

            BorderPane window = new BorderPane(view);
            window.setLeft(list);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(birthday);
            window.applyCss();
            window.layout();
            assertEquals("Invitation", ((Label) list.lookup(".chat-list-mark")).getText());
            assertEquals(List.of("1"), list.lookupAll(".chat-unread").stream()
                    .filter(Node::isVisible)
                    .map(node -> ((Label) node).getText())
                    .toList(), "the list does not count the invitation");
            assertEquals("Anna invites you to this room.",
                    ((Label) view.lookup(".chat-room-notice-text")).getText());
            assertEquals("Anna made the room", ((Label) view.lookup(".chat-line-text")).getText());
            assertEquals("For Ben's birthday on 20 December.",
                    ((Label) view.lookup(".chat-line-text")).getTooltip().getText(), "the line's note");
            view.lookupAll(".chat-room-notice-action").stream()
                    .map(Button.class::cast)
                    .filter(button -> "Accept".equals(button.getText()))
                    .findFirst().orElseThrow().fire();
            assertEquals(List.of("accept room-23"), backend.calls);
            assertNull(birthday.getNotice(), "the backend gave the input back");
            window.layout();
            assertTrue(view.lookup(".chat-input").isVisible(), "the input is back");

            model.setOpenRoom(family);
            window.layout();
            assertTrue(view.lookup(".chat-settings-button").isVisible(), "no settings button for the members");
            assertTrue(list.getHeaderButtons().stream()
                    .filter(button -> button.getStyleClass().contains("chat-new-room"))
                    .anyMatch(Node::isVisible), "no New room");
            ((ChatAction.Run) climbing.getListActions().getFirst()).action().get();
            assertEquals(List.of(birthday, family), model.getRooms(), "the application took the left room out");
            assertTrue(backend.calls.contains("forget room-40"), "the application forgot the left room");
        });
    }

    @Test
    @DisplayName("Who is typing: the backend's reports fill a room's list of people typing, the writer's message takes"
            + " the writer out in the same step, and the view shows the open group's bubble meanwhile")
    void chatTyping() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom family = new ChatRoom("room-31", ChatRoomKind.GROUP, "Family");
            family.getMembers().addAll(lena, anna);
            model.getRooms().add(family);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(family);

            backend.setOnPersonTyping((room, person, typing) -> {
                if (!typing) {
                    room.getTyping().remove(person);
                } else if (!room.getTyping().contains(person)) {
                    room.getTyping().add(person);
                }
            });
            backend.setOnMessage((room, message) -> {
                room.getTyping().remove(message.getAuthor());
                room.getMessages().add(message);
            });

            backend.personTyping(family, anna, true);
            backend.personTyping(family, anna, true);
            window.applyCss();
            window.layout();
            assertEquals(List.of(anna), family.getTyping(), "a keepalive put the writer in twice");
            assertTrue(view.lookup(".chat-typing").isVisible(), "no bubble");
            assertEquals("Anna is typing", ((Label) view.lookup(".chat-typing-text")).getText());

            backend.message(family, new ChatMessage(43, anna, Instant.parse("2026-12-08T09:17:00Z"),
                    new ChatContent.Text("Cake at five.")));
            window.applyCss();
            window.layout();
            assertEquals(List.of(), family.getTyping(), "the writer of the message still typing");
            assertEquals(1, family.getMessages().size());
            assertFalse(view.lookup(".chat-typing").isVisible(), "the bubble stays beside the message");

            backend.personTyping(family, anna, true);
            backend.personTyping(family, anna, false);
            assertEquals(List.of(), family.getTyping(), "a writer who stopped still typing");
        });
    }

    @Test
    @DisplayName("Reactions: the backend's reports put a person's reaction into the message's map, replace it, and take"
            + " it out for none, and an id the library does not know changes nothing; the chips follow, the unread"
            + " count does not; the reader's reaction shows at once, goes to the backend by its id, and goes again when"
            + " it refuses")
    void chatReactions() throws Exception {
        ChatPerson[] reader = new ChatPerson[1];
        ChatMessage[] reacted = new ChatMessage[1];
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom direct = new ChatRoom("room-32", ChatRoomKind.DIRECT, "Anna");
            direct.getMembers().addAll(lena, anna);
            ChatMessage cake = new ChatMessage(44, anna, Instant.parse("2026-12-08T09:20:00Z"),
                    new ChatContent.Text("Cake at five."));
            direct.getMessages().add(cake);
            model.getRooms().add(direct);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(direct);

            backend.setOnReaction((message, person, id) -> {
                ChatReaction reaction = ChatReaction.byId(id);
                if (id == null || reaction != null) {
                    showReaction(message, person, reaction);
                }
            });
            view.setOnReact((message, reaction) -> {
                ChatPerson me = model.getMe();
                ChatReaction before = message.getReactions().get(me);
                showReaction(message, me, reaction);
                backend.react(message, reaction == null ? null : reaction.getId())
                        .whenComplete((done, failure) -> {
                            if (failure != null) {
                                Platform.runLater(() -> showReaction(message, me, before));
                            }
                        });
            });

            backend.reaction(cake, anna, "heart");
            backend.reaction(cake, lena, "thumbs-up");
            backend.reaction(cake, lena, "heart");
            window.applyCss();
            window.layout();
            assertEquals(Map.of(anna, ChatReaction.HEART, lena, ChatReaction.HEART), cake.getReactions());
            assertEquals("Heart, 2: you and Anna", view.lookup(".chat-reaction").getAccessibleText());
            assertEquals(0, direct.getUnreadCount(), "a reaction counted as unread");

            backend.reaction(cake, anna, "party-popper");
            assertEquals(Map.of(anna, ChatReaction.HEART, lena, ChatReaction.HEART), cake.getReactions(),
                    "a reaction of a newer client changed the map");
            backend.reaction(cake, anna, null);
            backend.reaction(cake, lena, null);
            window.applyCss();
            window.layout();
            assertEquals(Map.of(), cake.getReactions(), "a reaction taken back stays");
            assertNull(view.lookup(".chat-reaction"), "a chip stays");

            backend.reaction(cake, anna, "thumbs-up");
            window.applyCss();
            window.layout();
            ((Button) view.lookup(".chat-reaction")).fire();
            assertEquals(Map.of(anna, ChatReaction.THUMBS_UP, lena, ChatReaction.THUMBS_UP), cake.getReactions(),
                    "the reader's reaction not shown at once");
            window.applyCss();
            window.layout();
            ((Button) view.lookup(".chat-reaction")).fire();
            assertEquals(Map.of(anna, ChatReaction.THUMBS_UP), cake.getReactions(), "a second click kept it");
            backend.refuseReactions = true;
            window.applyCss();
            window.layout();
            ((Button) view.lookup(".chat-reaction")).fire();
            assertEquals(ChatReaction.THUMBS_UP, cake.getReactions().get(lena), "not shown while the backend answers");
            reader[0] = lena;
            reacted[0] = cake;
        });
        onFxThread(() -> {
            assertEquals(List.of("react 44 thumbs-up", "react 44 null", "react 44 thumbs-up"),
                    backend.calls.stream().filter(call -> call.startsWith("react")).toList());
            assertNull(reacted[0].getReactions().get(reader[0]), "the refused reaction stays");
        });
    }

    private static void showReaction(ChatMessage message, ChatPerson person, ChatReaction reaction) {
        if (reaction == null) {
            message.getReactions().remove(person);
        } else {
            message.getReactions().put(person, reaction);
        }
    }

    @Test
    @DisplayName("Replies: a delivered reply gets its replyTo when it is made, by the original's number, or with the"
            + " original the server sends along; the view quotes the loaded original, the copy, or an older message;"
            + " the reader's reply goes to the backend with the original's number and arrives with its replyTo")
    void chatReplies() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom direct = new ChatRoom("room-33", ChatRoomKind.DIRECT, "Anna");
            direct.getMembers().addAll(lena, anna);
            direct.setHasOlder(true);
            model.getRooms().add(direct);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(direct);

            backend.setOnTextMessage((room, delivered) -> room.getMessages().add(chatMessage(delivered)));
            view.setOnReply(reply -> backend.reply(reply.room(), reply.content(), reply.original().getNumber()));

            TextMessage question = new TextMessage(45, anna, Instant.parse("2026-12-08T09:30:00Z"),
                    "Do they need a **packed lunch**?", null, null);
            TextMessage trip = new TextMessage(12, anna, Instant.parse("2026-12-01T18:00:00Z"),
                    "The trip is on *Friday*.", null, null);
            backend.textMessage(direct, question);
            backend.textMessage(direct, new TextMessage(46, lena, Instant.parse("2026-12-08T09:31:00Z"),
                    "Yes, and a drink.", 45L, null));
            backend.textMessage(direct, new TextMessage(47, lena, Instant.parse("2026-12-08T09:32:00Z"),
                    "Which Friday?", 12L, trip));
            backend.textMessage(direct, new TextMessage(48, anna, Instant.parse("2026-12-08T09:33:00Z"),
                    "The one before.", 9L, null));
            window.applyCss();
            window.layout();
            List<String> quotes = view.lookupAll(".chat-quote").stream().map(Node::getAccessibleText).toList();
            assertEquals(List.of("Reply to Anna: Do they need a packed lunch?", "Reply to Anna: The trip is on Friday.",
                    "Reply to an older message"), quotes);
            assertEquals(new ChatReplyTo(45, null), direct.getMessages().get(1).getReplyTo(),
                    "the sample looked the original up");
            assertEquals("The trip is on *Friday*.", ((ChatContent.Text) direct.getMessages().get(2).getReplyTo()
                    .original().getContent()).markdown(), "the original the server sent along");

            // The reader points at Anna's question, clicks ↩ beside it and sends a text.
            Node card = view.lookupAll(".chat-card").stream()
                    .filter(node -> node.lookup(".chat-quote") == null && node.lookup(".chat-text") != null
                            && ((MarkdownView) node.lookup(".chat-text")).getMarkdown().contains("packed lunch"))
                    .findFirst().orElseThrow();
            card.fireEvent(new MouseEvent(MouseEvent.MOUSE_ENTERED, 0, 0, 0, 0, MouseButton.NONE, 0, false, false,
                    false, false, false, false, false, false, false, false, null));
            window.applyCss();
            window.layout();
            Button replyButton = (Button) card.lookupAll(".chat-message-bar-button").stream()
                    .filter(node -> "Reply".equals(node.getAccessibleText()))
                    .findFirst().orElseThrow();
            replyButton.fire();
            TextArea input = (TextArea) view.lookup(".chat-input-text");
            input.setText("And a drink.");
            input.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
            assertEquals(List.of("reply room-33 45 And a drink."),
                    backend.calls.stream().filter(call -> call.startsWith("reply")).toList());
            backend.textMessage(direct, new TextMessage(49, lena, Instant.parse("2026-12-08T09:34:00Z"),
                    "And a drink.", 45L, null));
            assertEquals(new ChatReplyTo(45, null), direct.getMessages().getLast().getReplyTo());
            assertEquals("", input.getText(), "the input kept the reply's text");
        });
    }

    @Test
    @DisplayName("Important messages: the reader's mark goes to the backend and shows once the backend reports who is"
            + " asked, the sign counts who read it as the backend reports it, and the mark taken off is gone with the"
            + " next report; no unread count changes; another's message that waits for the reader stands in the bar"
            + " until the backend reports the reader's Mark as read")
    void chatImportantMessages() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            ChatPerson ben = new ChatPerson("ben", "Ben");
            model.setMe(lena);
            ChatRoom family = new ChatRoom("room-35", ChatRoomKind.GROUP, "Family");
            family.getMembers().addAll(lena, anna, ben);
            ChatMessage train = new ChatMessage(48, lena, Instant.parse("2026-12-08T09:35:00Z"),
                    new ChatContent.Text("The train leaves at **nine**."));
            family.getMessages().add(train);
            model.getRooms().add(family);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(family);

            backend.setOnImportance((message, asked, readBy) ->
                    message.setImportance(asked == null ? null : new ChatImportance(asked, readBy)));
            view.setOnMarkImportant((message, important) -> backend.markImportant(message, important));
            view.setOnImportantRead(message -> backend.importantRead(message));

            window.applyCss();
            window.layout();
            Button mark = (Button) view.lookup(".chat-message-bar-button");
            assertEquals("Mark as important", mark.getAccessibleText());
            mark.fire();
            assertEquals(List.of("important 48 true"), backend.calls);
            assertNull(train.getImportance(), "the view marked the message by itself");

            backend.importance(train, List.of(anna, ben), List.of());
            window.applyCss();
            window.layout();
            assertEquals("Important · Read by 0 of 2", ((Label) view.lookup(".chat-important")).getText());
            backend.importance(train, List.of(anna, ben), List.of(ben));
            assertEquals("Important · Read by 1 of 2", ((Label) view.lookup(".chat-important")).getText());
            assertEquals(0, family.getUnreadCount(), "a mark counted as unread");

            assertEquals("Remove important mark", mark.getAccessibleText());
            mark.fire();
            assertEquals(List.of("important 48 true", "important 48 false"), backend.calls);
            backend.importance(train, null, null);
            window.applyCss();
            window.layout();
            assertNull(view.lookup(".chat-important"), "the sign stays");

            ChatMessage tickets = new ChatMessage(49, anna, Instant.parse("2026-12-08T09:40:00Z"),
                    new ChatContent.Text("Please bring your **ticket**."));
            family.getMessages().add(tickets);
            Node bar = view.lookup(".chat-important-bar");
            assertFalse(bar.isVisible(), "a bar with nothing to read");
            backend.importance(tickets, List.of(lena, ben), List.of(ben));
            window.applyCss();
            window.layout();
            assertTrue(bar.isVisible(), "no bar for the message that waits for the reader");
            assertEquals("Please bring your ticket.",
                    ((Label) bar.lookup(".chat-important-bar-text")).getText());
            // A press counts once the bar has shown its message for half a second.
            letRun(Duration.ofMillis(700));
            ((Button) bar.lookup(".chat-important-bar-read")).fire();
            assertEquals("importantRead 49", backend.calls.getLast());
            assertTrue(bar.isVisible(), "the view gave the message as read by itself");
            backend.importance(tickets, List.of(lena, ben), List.of(ben, lena));
            assertFalse(bar.isVisible(), "the bar stays");
        });
    }

    @Test
    @DisplayName("Ringing: the bell hands the room to the backend, the ring arrives as the reader's ring message and"
            + " runs as the room's outgoing ring, End ring goes to the backend and its end clears it; the answers the"
            + " backend reports show on the ring's line, an answer of a newer client does not; another's ring rings"
            + " in the bar above the window, turns missed when its time is up and is dropped by its close button, and"
            + " the reader's own from another device stops by Stop; Go to chat brings the chat back in place of"
            + " settings, also with the room open behind them")
    void chatRinging() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom direct = new ChatRoom("room-34", ChatRoomKind.DIRECT, "Anna");
            direct.getMembers().addAll(lena, anna);
            model.getRooms().add(direct);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(direct);
            List<String> tone = new ArrayList<>();
            model.setSoundPlayer(new ChatSoundPlayer() {
                @Override
                public void play(ChatSound sound, double volume) {
                    tone.add("play " + sound.id());
                }

                @Override
                public void repeat(ChatSound sound, double volume, Duration pause) {
                    tone.add("repeat " + sound.id() + " at " + volume + " every " + pause.toMillis() + " ms");
                }

                @Override
                public void stopRepeating() {
                    tone.add("stop");
                }
            });

            ChatRingBar bar = new ChatRingBar(view);
            window.setTop(bar);
            bar.setOnGoToChat(ringing -> window.setCenter(view));
            model.setRingVolume(storedRingVolume());
            model.setRingMuted(storedRingMuted());
            model.ringMutedProperty().addListener((observable, before, muted) -> storeRingMuted(muted));
            view.setOnRing(room -> backend.ring(room));
            view.setOnEndRing(room -> backend.endRing(room));
            view.setOnRingAnswer((ringing, answer) -> {
                model.getRingings().remove(ringing);
                if (answer != null) {
                    backend.answerRing(ringing.getRing(), answer.getId());
                }
            });
            backend.setOnRing((room, delivered) -> {
                ChatMessage ring = new ChatMessage(delivered.number(), delivered.caller(), delivered.sentAt(),
                        new ChatContent.Ring());
                room.getMessages().add(ring);
                if (!delivered.caller().getId().equals(model.getMe().getId())) {
                    model.getRingings().add(new ChatRinging(room, ring, delivered.caller(),
                            ChatRinging.Kind.INCOMING, null));
                    return;
                }
                room.setOutgoingRing(ring);
                if (delivered.device() != null) {
                    model.getRingings().add(new ChatRinging(room, ring, delivered.caller(), ChatRinging.Kind.OWN,
                            delivered.device()));
                }
            });
            backend.setOnRingAnswer((ring, person, id) -> {
                ChatRingAnswer answer = ChatRingAnswer.byId(id);
                if (answer != null) {
                    ring.getRingAnswers().put(person, answer);
                }
            });
            backend.setOnRingEnded((room, ring, timeUp) -> {
                if (room.getOutgoingRing() == ring) {
                    room.setOutgoingRing(null);
                }
                for (ChatRinging ringing : List.copyOf(model.getRingings())) {
                    if (ringing.getRing() == ring && timeUp && ringing.getKind() == ChatRinging.Kind.INCOMING) {
                        ringing.setMissed(true);
                    } else if (ringing.getRing() == ring) {
                        model.getRingings().remove(ringing);
                    }
                }
            });

            window.applyCss();
            window.layout();
            Button bell = (Button) view.lookup(".chat-ring-button");
            assertEquals("Ring", bell.getAccessibleText());
            bell.fire();
            assertEquals(List.of("ring room-34"), backend.calls);
            backend.rang(direct, new RingMessage(50, new ChatPerson("lena", "Lena"),
                    Instant.parse("2026-12-08T09:40:00Z"), null));
            ChatMessage ring = direct.getMessages().getLast();
            assertSame(ring, direct.getOutgoingRing(), "the reader's ring does not run");
            assertEquals(List.of(), model.getRingings(), "the reader's ring from this device rings here");
            backend.ringAnswer(ring, anna, "coming");
            backend.ringAnswer(ring, anna, "on-my-way");
            window.applyCss();
            window.layout();
            assertEquals(Map.of(anna, ChatRingAnswer.COMING), ring.getRingAnswers());
            assertEquals("You rang", ((Label) view.lookup(".chat-ring-line-text")).getText());
            assertEquals("· Anna is coming", ((Label) view.lookup(".chat-ring-line-answers")).getText());
            assertEquals("End ring", bell.getAccessibleText());

            bell.fire();
            assertEquals(List.of("ring room-34", "end ring room-34"), backend.calls);
            backend.ringEnded(direct, ring, false);
            assertNull(direct.getOutgoingRing(), "the ended ring runs");
            window.applyCss();
            window.layout();
            assertEquals("Ring", bell.getAccessibleText());
            assertTrue(bell.isDisabled(), "the bell rings again at once");

            backend.rang(direct, new RingMessage(51, anna, Instant.parse("2026-12-08T09:45:00Z"), null));
            assertNull(direct.getOutgoingRing(), "Anna's ring runs as the reader's");
            window.applyCss();
            window.layout();
            assertEquals("Anna is ringing", ((Label) bar.lookup(".chat-ring-bar-text")).getText());
            assertEquals(List.of("repeat ring at 0.6 every 1500 ms"), tone);
            backend.ringEnded(direct, direct.getMessages().getLast(), true);
            window.applyCss();
            window.layout();
            assertTrue(model.getRingings().getFirst().isMissed(), "Anna's ring is not missed when its time is up");
            assertEquals(List.of("repeat ring at 0.6 every 1500 ms", "stop"), tone);
            ((Button) bar.lookup(".chat-ring-bar-close")).fire();
            assertEquals(List.of(), model.getRingings());

            backend.rang(direct, new RingMessage(52, lena, Instant.parse("2026-12-08T09:50:00Z"), "PC"));
            window.applyCss();
            window.layout();
            assertEquals("You are ringing from PC", ((Label) bar.lookup(".chat-ring-bar-text")).getText());
            model.setRingMuted(true);
            assertEquals(List.of("repeat ring at 0.6 every 1500 ms", "stop", "repeat ring at 0.6 every 1500 ms",
                    "stop"), tone);
            assertTrue(bar.isVisible(), "no bar while ringing is muted");
            ((Button) bar.lookup(".chat-ring-bar-stop")).fire();
            assertEquals(List.of("ring room-34", "end ring room-34", "ring muted true", "answer ring 52 stopped"),
                    backend.calls);
            assertEquals(List.of(), model.getRingings());
            window.applyCss();
            window.layout();
            assertFalse(bar.isVisible(), "the bar shows while nothing rings");

            window.setCenter(new Label("Settings"));
            backend.rang(direct, new RingMessage(53, anna, Instant.parse("2026-12-08T09:55:00Z"), null));
            window.applyCss();
            window.layout();
            ((Button) bar.lookup(".chat-ring-bar-go")).fire();
            assertSame(view, window.getCenter(), "Go to chat left the settings in front");
            assertSame(direct, model.getOpenRoom());
            assertEquals("answer ring 53 coming", backend.calls.getLast());
            assertEquals(List.of(), model.getRingings());
        });
    }

    @Test
    @DisplayName("Emoji picker: on from the start, the smiley right of the paperclip; the switch takes it out of the"
            + " row")
    void chatEmojiPicker() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom direct = new ChatRoom("room-35", ChatRoomKind.DIRECT, "Anna");
            direct.getMembers().addAll(lena, anna);
            model.getRooms().add(direct);
            model.setOpenRoom(direct);
            ChatView view = new ChatView(model);
            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            window.applyCss();
            window.layout();
            Node smiley = view.lookup(".chat-emoji");
            assertTrue(view.isEmojiPicker(), "the picker off by default");
            assertTrue(smiley.isVisible(), "no smiley by default");
            assertEquals("Emoji", ((Button) smiley).getTooltip().getText());

            view.setEmojiPicker(false);
            window.applyCss();
            window.layout();

            assertFalse(smiley.isVisible(), "the smiley shows with the switch off");
            assertFalse(smiley.isManaged(), "the smiley takes room with the switch off");
        });
    }

    @Test
    @DisplayName("Emoji picker: the host fills the recently used emojis at start and stores every change the picker"
            + " makes")
    void chatRecentEmojis() throws Exception {
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom direct = new ChatRoom("room-36", ChatRoomKind.DIRECT, "Anna");
            direct.getMembers().addAll(lena, anna);
            model.getRooms().add(direct);
            model.setOpenRoom(direct);

            ObservableList<String> recentEmojis = model.getRecentEmojis();
            recentEmojis.setAll(storedRecentEmojis());
            InvalidationListener keepRecentEmojis = observable -> storeRecentEmojis(List.copyOf(recentEmojis));
            recentEmojis.addListener(keepRecentEmojis);
            ChatView view = new ChatView(model);

            assertEquals(List.of("\uD83D\uDE80", "\u2764\uFE0F"), model.getRecentEmojis(), "the stored emojis");
            assertTrue(view.isEmojiPicker(), "the picker off");
            assertEquals(List.of(), keptRecentEmojis, "the start stored the list");

            // As the picker does when the reader inserts the fire: at the front, in one change.
            recentEmojis.setAll("\uD83D\uDD25", "\uD83D\uDE80", "\u2764\uFE0F");

            assertEquals(List.of(List.of("\uD83D\uDD25", "\uD83D\uDE80", "\u2764\uFE0F")), keptRecentEmojis,
                    "the change not stored");
        });
    }

    /** Stands for the application's own storage of the recently used emojis: a rocket and a heart. */
    private static List<String> storedRecentEmojis() {
        return List.of("\uD83D\uDE80", "\u2764\uFE0F");
    }

    /** What the application stored of the recently used emojis, by {@link #storeRecentEmojis(List)}, in order. */
    private final List<List<String>> keptRecentEmojis = new ArrayList<>();

    /** Stands for the application's own storage of the recently used emojis, per device. */
    private void storeRecentEmojis(List<String> characters) {
        keptRecentEmojis.add(characters);
    }

    private static ChatMessage chatMessage(TextMessage delivered) {
        ChatMessage message = new ChatMessage(delivered.number(), delivered.author(), delivered.sentAt(),
                new ChatContent.Text(delivered.markdown()));
        if (delivered.original() != null) {
            message.setReplyTo(new ChatReplyTo(chatMessage(delivered.original())));
        } else if (delivered.replyTo() != null) {
            message.setReplyTo(new ChatReplyTo(delivered.replyTo(), null));
        }
        return message;
    }

    @Test
    @DisplayName("Files of one send: the uploads of one send of several paths with one group, the message of a sent"
            + " upload with the upload's ChatFile, another member's files with the group their messages carry, a"
            + " group counted once as unread, and the view's tile limit")
    void chatFilesOfOneSend(@TempDir Path folder) throws Exception {
        Path beachPhoto = Files.writeString(folder.resolve("Beach.jpg"), "beach");
        Path dunePhoto = Files.writeString(folder.resolve("Dune.jpg"), "dune");
        Path plan = Files.writeString(folder.resolve("Plan.pdf"), "plan");
        onFxThread(() -> {
            ChatModel model = new ChatModel();
            ChatPerson lena = new ChatPerson("lena", "Lena");
            ChatPerson anna = new ChatPerson("anna", "Anna");
            model.setMe(lena);
            ChatRoom withAnna = new ChatRoom("room-17", ChatRoomKind.DIRECT, "Anna");
            withAnna.getMembers().addAll(lena, anna);
            ChatRoom family = new ChatRoom("room-31", ChatRoomKind.GROUP, "Family");
            family.getMembers().addAll(lena, anna);
            model.getRooms().addAll(withAnna, family);
            ChatView view = new ChatView(model);

            view.setGroupTileLimit(8);
            view.setOnSendFiles((room, paths) -> {
                ChatFileGroup group = paths.size() < 2 ? null
                        : new ChatFileGroup(UUID.randomUUID().toString(), paths.size());
                for (Path path : paths) {
                    String name = path.getFileName().toString();
                    ChatFile upload = new ChatFile(name, path.toFile().length(),
                            URLConnection.guessContentTypeFromName(name), model.getMe(), Instant.now(), group);
                    room.getUploads().add(upload);
                    backend.upload(room, path, upload);
                }
            });
            backend.setOnSent((room, upload, sent) -> {
                room.getUploads().remove(upload);
                room.getMessages().add(new ChatMessage(sent.number(), model.getMe(), sent.sentAt(), null, upload));
                room.getFiles().add(upload);
            });
            Set<String> countedGroups = new HashSet<>();
            backend.setOnFileMessage((room, received) -> {
                ChatFileGroup group = received.groupId() == null ? null
                        : new ChatFileGroup(received.groupId(), received.groupCount());
                ChatFile file = new ChatFile(received.name(), received.size(), received.type(), received.sender(),
                        received.sentAt(), group);
                room.getMessages().add(
                        new ChatMessage(received.number(), received.sender(), received.sentAt(), null, file));
                room.getFiles().add(file);
                boolean firstOfItsGroup = group == null || countedGroups.add(group.id());
                if (firstOfItsGroup && received.sender() != model.getMe() && room != model.getOpenRoom()) {
                    room.setUnreadCount(room.getUnreadCount() + 1);
                }
            });

            BorderPane window = new BorderPane(view);
            Scene scene = new Scene(window, 1100, 700);
            ThemeManager.apply(scene);
            model.setOpenRoom(withAnna);
            view.getOnSendFiles().accept(withAnna, List.of(beachPhoto, dunePhoto));
            view.getOnSendFiles().accept(withAnna, List.of(plan));
            List<ChatFile> uploads = List.copyOf(withAnna.getUploads());
            assertEquals(3, uploads.size());
            ChatFileGroup drop = uploads.getFirst().getGroup();
            assertNotNull(drop, "the files of one send of two paths without a group");
            assertEquals(2, drop.count());
            assertEquals(drop, uploads.get(1).getGroup(), "the files of one send in different groups");
            assertNull(uploads.get(2).getGroup(), "a single file with a group");
            assertEquals("image/jpeg", uploads.getFirst().getType());
            assertEquals(5, uploads.getFirst().getSize());
            assertTrue(backend.calls.contains("upload room-17 Beach.jpg in " + drop.id() + " of 2"),
                    "the group's id and count not sent along: " + backend.calls);
            window.applyCss();
            window.layout();
            assertEquals(1, view.lookupAll(".chat-file-group").stream()
                    .filter(card -> card.getScene() != null && card.isVisible())
                    .count(), "the drop not one card");
            assertEquals(8, view.getGroupTileLimit());

            ChatFile beach = uploads.getFirst();
            backend.sent(withAnna, beach, 57, Instant.parse("2026-12-08T10:02:00Z"));
            assertFalse(withAnna.getUploads().contains(beach), "the sent file still an upload");
            assertSame(beach, withAnna.getMessages().getLast().getFile(), "the message got a copy of the upload");
            assertTrue(withAnna.getFiles().contains(beach));

            for (String name : List.of("Sea.jpg", "Sun.jpg", "Sand.jpg")) {
                backend.receive(family, new FileMessage(60 + family.getMessages().size(), anna,
                        Instant.parse("2026-12-08T10:05:00Z"), name, 1_000, "image/jpeg", "anna-drop-12", 3));
            }
            assertEquals(3, family.getMessages().size());
            assertEquals(new ChatFileGroup("anna-drop-12", 3), family.getMessages().getLast().getFile().getGroup());
            assertEquals(1, family.getUnreadCount(), "a drop of three files not counted once");
            backend.receive(family, new FileMessage(63, anna, Instant.parse("2026-12-08T10:06:00Z"), "Notes.txt",
                    200, "text/plain", null, 0));
            assertNull(family.getMessages().getLast().getFile().getGroup());
            assertEquals(2, family.getUnreadCount(), "a single file not counted");
            backend.receive(withAnna, new FileMessage(64, anna, Instant.parse("2026-12-08T10:07:00Z"), "Map.png",
                    300, "image/png", "anna-drop-13", 2));
            assertEquals(0, withAnna.getUnreadCount(), "a file counted in the open room");
            model.setOpenRoom(family);
            backend.receive(withAnna, new FileMessage(65, anna, Instant.parse("2026-12-08T10:08:00Z"), "Way.png",
                    300, "image/png", "anna-drop-13", 2));
            assertEquals(0, withAnna.getUnreadCount(), "the later file of a drop the reader saw counted");
        });
    }

    /** Stands for the application's connection to its chat server: it notes what the application asked of it. */
    private final ChatBackend backend = new ChatBackend();

    /** Stands for the application's own storage of the chat list's layout: empty the first time. */
    private static ChatLayout storedChatLayout() {
        return ChatLayout.EMPTY;
    }

    /** Stands for the application's own storage of the chat list's layout. */
    private void storeChatLayout(ChatLayout layout) {
        backend.calls.add("layout " + layout.entries().size());
    }

    /** Stands for the application's own storage of the ring tone's volume: the default the first time. */
    private static double storedRingVolume() {
        return 0.6;
    }

    /** Stands for the application's own storage of the switch that mutes ringing: off the first time. */
    private static boolean storedRingMuted() {
        return false;
    }

    /** Stands for the application's own storage of the switch that mutes ringing. */
    private void storeRingMuted(boolean muted) {
        backend.calls.add("ring muted " + muted);
    }

    /** Stands for the application's own storage of the switch over every sound: on the first time. */
    private static boolean storedSoundsOff() {
        return false;
    }

    /** Stands for the application's own storage of the switch over every sound. */
    private void storeSoundsOff(boolean off) {
        backend.calls.add("sounds off " + off);
    }

    /** Stands for the application's own storage of a room's sound and its volume. */
    private void storeSound(ChatRoom room) {
        backend.calls.add("sound " + room.getId() + " " + room.getNotificationSound().id() + " "
                + room.getVolume());
    }

    /**
     * Stands for the application's host services, which the system files helper takes for systems other than
     * Windows and Linux. The test never opens a file: it would start the system's programs.
     */
    private HostServicesStandIn getHostServices() {
        return new HostServicesStandIn();
    }

    /** Stands for JavaFX's host services, which only an application gets. */
    private final class HostServicesStandIn {
        void showDocument(String uri) {
            backend.calls.add("document " + uri);
        }
    }

    /** Stands for the application's usual way of reporting a failed action; null when the action worked. */
    private void reportFailure(Throwable failure) {
        if (failure != null) {
            backend.calls.add("failed " + failure);
        }
    }

    /** Stands for the desktop opening a link, after the application's own checks. */
    private void openLink(String address) {
        backend.calls.add("link " + address);
    }

    /**
     * Stands for the application's own dialog of the files its backend keeps already, which sends what the reader
     * chose into the room.
     */
    private void openOwnFilesDialog(ChatRoom room) {
        backend.calls.add("own files for " + room.getId());
    }

    /** A chat server's connection, as the sample calls it: each call is noted, the stages complete at once. */
    private static final class ChatBackend {

        private final List<String> calls = new ArrayList<>();
        private SentHandler onSent;
        private BiConsumer<ChatRoom, FileMessage> onFileMessage;
        private PersonTyping onPersonTyping;
        private BiConsumer<ChatRoom, ChatMessage> onMessage;
        private ReactionHandler onReaction;
        private BiConsumer<ChatRoom, TextMessage> onTextMessage;
        private ImportanceHandler onImportance;
        private BiConsumer<ChatRoom, RingMessage> onRing;
        private RingAnswerHandler onRingAnswer;
        private RingEndedHandler onRingEnded;
        /** Whether the server refuses the reader's reactions. */
        private boolean refuseReactions;

        CompletionStage<Void> send(ChatRoom room, String markdown) {
            calls.add("send " + room.getId() + " " + markdown);
            return CompletableFuture.completedFuture(null);
        }

        CompletionStage<Void> sendSecret(ChatRoom room, ChatContent.Secret secret) {
            calls.add("secret " + room.getId() + " " + secret.label());
            return CompletableFuture.completedFuture(null);
        }

        /** Sends a reply, a text or a secret, with the number of the message it answers. */
        CompletionStage<Void> reply(ChatRoom room, ChatContent content, long original) {
            calls.add("reply " + room.getId() + " " + original + " "
                    + (content instanceof ChatContent.Text text ? text.markdown() : "a secret"));
            return CompletableFuture.completedFuture(null);
        }

        CompletionStage<Void> loadOlder(ChatRoom room) {
            calls.add("older " + room.getId());
            room.setHasOlder(false);
            return CompletableFuture.completedFuture(null);
        }

        void upload(ChatRoom room, Path path) {
            calls.add("upload " + room.getId() + " " + path.getFileName());
        }

        /**
         * Sends a file the reader sends as a message of its own, with the id and count of its group, if any, and
         * reports the message once the server took it ({@link #sent}).
         */
        void upload(ChatRoom room, Path path, ChatFile upload) {
            ChatFileGroup group = upload.getGroup();
            calls.add("upload " + room.getId() + " " + path.getFileName()
                    + (group == null ? "" : " in " + group.id() + " of " + group.count()));
        }

        /** Takes the application's handler of an upload the server took, as its message. */
        void setOnSent(SentHandler handler) {
            onSent = handler;
        }

        /** Takes the application's handler of a file's message the server delivers. */
        void setOnFileMessage(BiConsumer<ChatRoom, FileMessage> handler) {
            onFileMessage = handler;
        }

        /** The server took an upload: its message, with the number and the time the server gave it. */
        void sent(ChatRoom room, ChatFile upload, long number, Instant sentAt) {
            ChatFileGroup group = upload.getGroup();
            onSent.sent(room, upload, new FileMessage(number, upload.getSender(), sentAt, upload.getName(),
                    upload.getSize(), upload.getType(), group == null ? null : group.id(),
                    group == null ? 0 : group.count()));
        }

        /** The server delivers a file's message into a room, on the JavaFX Application Thread. */
        void receive(ChatRoom room, FileMessage message) {
            onFileMessage.accept(room, message);
        }

        /** Takes the application's handler of the server's report that a person types in a room, or stopped. */
        void setOnPersonTyping(PersonTyping handler) {
            onPersonTyping = handler;
        }

        /** Takes the application's handler of a message the server delivers. */
        void setOnMessage(BiConsumer<ChatRoom, ChatMessage> handler) {
            onMessage = handler;
        }

        /** The server reports that a person types in a room, or stopped, on the JavaFX Application Thread. */
        void personTyping(ChatRoom room, ChatPerson person, boolean typing) {
            onPersonTyping.typing(room, person, typing);
        }

        /** The server delivers a message into a room, on the JavaFX Application Thread. */
        void message(ChatRoom room, ChatMessage message) {
            onMessage.accept(room, message);
        }

        /**
         * Sends the reader's reaction to a message by its id, null for none; the stage fails while the server refuses
         * reactions.
         */
        CompletionStage<Void> react(ChatMessage message, String id) {
            calls.add("react " + message.getNumber() + " " + id);
            return refuseReactions ? CompletableFuture.failedFuture(new IOException("refused"))
                    : CompletableFuture.completedFuture(null);
        }

        /** Takes the application's handler of the server's report that a person reacted to a message. */
        void setOnReaction(ReactionHandler handler) {
            onReaction = handler;
        }

        /**
         * The server reports a person's reaction to a message by its id, null when the person took it back, on the
         * JavaFX Application Thread.
         */
        void reaction(ChatMessage message, ChatPerson person, String id) {
            onReaction.reaction(message, person, id);
        }

        /**
         * Marks the reader's message as important, or takes the mark off; the server reports who is asked to read it
         * ({@link #importance}).
         */
        void markImportant(ChatMessage message, boolean important) {
            calls.add("important " + message.getNumber() + " " + important);
        }

        /** The reader read an important message; the server reports them among those who did ({@link #importance}). */
        void importantRead(ChatMessage message) {
            calls.add("importantRead " + message.getNumber());
        }

        /** Takes the application's handler of the server's report of who is asked to read a message and who did. */
        void setOnImportance(ImportanceHandler handler) {
            onImportance = handler;
        }

        /**
         * The server reports who is asked to read an important message and who of them read it, null for both when the
         * message is not important any more, on the JavaFX Application Thread.
         */
        void importance(ChatMessage message, List<ChatPerson> asked, List<ChatPerson> readBy) {
            onImportance.importance(message, asked, readBy);
        }

        /** Rings a room for the reader; the server delivers the ring back as a ring message ({@link #rang}). */
        CompletionStage<Void> ring(ChatRoom room) {
            calls.add("ring " + room.getId());
            return CompletableFuture.completedFuture(null);
        }

        /** Ends the reader's ring that runs in a room; the server reports the end ({@link #ringEnded}). */
        void endRing(ChatRoom room) {
            calls.add("end ring " + room.getId());
        }

        /** Takes the application's handler of a ring the server delivers. */
        void setOnRing(BiConsumer<ChatRoom, RingMessage> handler) {
            onRing = handler;
        }

        /** Takes the application's handler of the server's report that a person answered a ring. */
        void setOnRingAnswer(RingAnswerHandler handler) {
            onRingAnswer = handler;
        }

        /**
         * Answers a ring for the reader, by the answer's id; the server reports it to the others as the reader's answer
         * ({@link #ringAnswer}).
         */
        void answerRing(ChatMessage ring, String id) {
            calls.add("answer ring " + ring.getNumber() + " " + id);
        }

        /** Takes the application's handler of the server's report that a ring ended. */
        void setOnRingEnded(RingEndedHandler handler) {
            onRingEnded = handler;
        }

        /** The server delivers a ring into a room, on the JavaFX Application Thread. */
        void rang(ChatRoom room, RingMessage ring) {
            onRing.accept(room, ring);
        }

        /** The server reports a person's answer to a ring by its id, on the JavaFX Application Thread. */
        void ringAnswer(ChatMessage ring, ChatPerson person, String id) {
            onRingAnswer.answer(ring, person, id);
        }

        /**
         * The server reports that a ring ended, because its time is up or else because its caller ended or deleted it,
         * on the JavaFX Application Thread.
         */
        void ringEnded(ChatRoom room, ChatMessage ring, boolean timeUp) {
            onRingEnded.ended(room, ring, timeUp);
        }

        /** Takes the application's handler of a text message the server delivers. */
        void setOnTextMessage(BiConsumer<ChatRoom, TextMessage> handler) {
            onTextMessage = handler;
        }

        /** The server delivers a text message into a room, on the JavaFX Application Thread. */
        void textMessage(ChatRoom room, TextMessage message) {
            onTextMessage.accept(room, message);
        }

        void cancel(ChatFile file) {
            calls.add("cancel " + file.getName());
        }

        void retry(ChatFile file) {
            calls.add("retry " + file.getName());
        }

        void download(ChatFile file, Path path) {
            calls.add("save " + file.getName() + " " + path);
        }

        void delete(ChatMessage message) {
            calls.add("delete " + message.getNumber());
        }

        void markRead(ChatRoom room) {
            calls.add("read " + room.getId());
        }

        void showMeOnline(boolean show) {
            calls.add("online " + show);
        }

        void typing(ChatRoom room, boolean typing) {
            calls.add("typing " + room.getId() + " " + typing);
        }

        /** The server takes the reader into the room at once: the room has no mark and no notice any more. */
        CompletionStage<Void> accept(ChatRoom room) {
            room.setMark(null);
            room.setNotice(null);
            return answered("accept " + room.getId());
        }

        CompletionStage<Void> decline(ChatRoom room) {
            return answered("decline " + room.getId());
        }

        CompletionStage<Void> remove(ChatRoom room, ChatPerson person) {
            return answered("remove " + person.getId() + " from " + room.getId());
        }

        CompletionStage<Void> invite(ChatRoom room, List<ChatPerson> persons) {
            return answered("invite " + persons.size() + " into " + room.getId());
        }

        CompletionStage<Void> rename(ChatRoom room, String name) {
            return answered("rename " + room.getId() + " " + name);
        }

        CompletionStage<Void> deleteRoom(ChatRoom room) {
            return answered("delete room " + room.getId());
        }

        void createRoom(String name, List<ChatPerson> persons) {
            calls.add("create " + name + " with " + persons.size());
        }

        CompletionStage<Void> forget(ChatRoom room) {
            return answered("forget " + room.getId());
        }

        /** Notes a call that the server answers at once. */
        private CompletionStage<Void> answered(String call) {
            calls.add(call);
            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * What a chat server delivers of a file's message: its number, sender and time, the file's name, size and type,
     * and the id and count of the file's group that the sender's application sent along, null and 0 without.
     */
    private record FileMessage(long number, ChatPerson sender, Instant sentAt, String name, long size, String type,
            String groupId, int groupCount) {
    }

    /**
     * What a chat server delivers of a text message: its number, author, time and Markdown, the number of the message
     * it answers, null for none, and that original where the server sends it along, else null.
     */
    private record TextMessage(long number, ChatPerson author, Instant sentAt, String markdown, Long replyTo,
            TextMessage original) {
    }

    /**
     * What a chat server delivers of a ring: its number, its caller, its time, and for a ring of the reader's from
     * another device that device's name, else null.
     */
    private record RingMessage(long number, ChatPerson caller, Instant sentAt, String device) {
    }

    /** The application's handler of an upload the server took, given the room, the upload and its message. */
    @FunctionalInterface
    private interface SentHandler {
        void sent(ChatRoom room, ChatFile upload, FileMessage message);
    }

    /** The application's handler of the server's report that a person types in a room, true, or stopped, false. */
    @FunctionalInterface
    private interface PersonTyping {
        void typing(ChatRoom room, ChatPerson person, boolean typing);
    }

    /**
     * The application's handler of the server's report that a person gave a message a reaction, by its id, or took it
     * back, null.
     */
    @FunctionalInterface
    private interface ReactionHandler {
        void reaction(ChatMessage message, ChatPerson person, String id);
    }

    /**
     * The application's handler of the server's report of who is asked to read an important message and who of them read
     * it, null for both when the message is not important any more.
     */
    @FunctionalInterface
    private interface ImportanceHandler {
        void importance(ChatMessage message, List<ChatPerson> asked, List<ChatPerson> readBy);
    }

    /** The application's handler of the server's report that a person answered a ring, by the answer's id. */
    @FunctionalInterface
    private interface RingAnswerHandler {
        void answer(ChatMessage ring, ChatPerson person, String id);
    }

    /**
     * The application's handler of the server's report that a ring ended: its time is up, true, or its caller ended or
     * deleted it, false.
     */
    @FunctionalInterface
    private interface RingEndedHandler {
        void ended(ChatRoom room, ChatMessage ring, boolean timeUp);
    }

    /** Runs a sample on the JavaFX application thread, as an application builds its window there, and waits. */
    private static void onFxThread(Runnable sample) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                sample.run();
                done.complete(null);
            } catch (Throwable failure) {
                done.completeExceptionally(failure);
            }
        });
        try {
            done.get(1, TimeUnit.MINUTES);
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof Error error) {
                throw error;
            }
            throw failed;
        }
    }

    /** Lets the JavaFX application thread run for a time, from a sample on it, as the view's own times do. */
    private static void letRun(Duration time) {
        Object loop = new Object();
        PauseTransition pause = new PauseTransition(javafx.util.Duration.millis(time.toMillis()));
        pause.setOnFinished(event -> Platform.exitNestedEventLoop(loop, null));
        pause.play();
        Platform.enterNestedEventLoop(loop);
    }

    /** Compiled only: the dialog is a window. */
    @SuppressWarnings("unused")
    private static void shortcutsDialog(Window owner, CommandRegistry registry) {
        MenuItem keyboardShortcuts = new MenuItem("Keyboard shortcuts");
        keyboardShortcuts.setOnAction(event -> new ShortcutsDialog(owner, registry).showAndWait());
    }

    @Test
    @DisplayName("Controls: toggle switch, twin column selector, key-value editor, fitting columns, icon button")
    void controls() {
        ToggleSwitch darkMode = new ToggleSwitch(true);
        darkMode.setAccessibleText("Dark mode");
        List<Boolean> switched = new ArrayList<>();
        darkMode.selectedProperty().addListener((observable, wasOn, isOn) -> switched.add(isOn));

        TwinColumnSelector<String> columns = new TwinColumnSelector<>();
        columns.setAvailableHeader("Available");
        columns.setSelectedHeader("Shown");
        columns.setItems(List.of("Name", "City", "Phone"), List.of("Name"));
        List<String> shownColumns = columns.getSelectedItems();

        KeyValueEditor headers = new KeyValueEditor();
        headers.setTitle("Headers");
        headers.getEntries().add(new KeyValueEntry("Accept", "text/csv"));
        List<KeyValueEntry.Snapshot> pairs = headers.snapshot();

        TableColumn<String, String> fileName = new TableColumn<>("Name");
        TableColumn<String, String> fileSize = new TableColumn<>("Size");
        TableView<String> files = new TableView<>(FXCollections.observableArrayList("Plan.pdf"));
        files.getColumns().setAll(List.of(fileName, fileSize));
        ColumnFit.apply(files);

        SimpleStringProperty openText = new SimpleStringProperty("Open");
        Button open = IconButtons.decorate(new Button(), BootstrapIcons.BOX_ARROW_UP_RIGHT, openText);
        List<String> opened = new ArrayList<>();
        open.setOnAction(event -> opened.add(files.getSelectionModel().getSelectedItem()));

        darkMode.setSelected(false);
        assertEquals(List.of(false), switched);
        assertEquals("Dark mode", darkMode.queryAccessibleAttribute(AccessibleAttribute.TEXT));
        assertEquals(List.of("Name"), shownColumns);
        assertEquals("Accept", pairs.get(0).key());
        assertSame(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS, files.getColumnResizePolicy());
        assertTrue(fileName.isResizable() && fileSize.isResizable());
        openText.set("Öffnen");
        assertEquals("Öffnen", open.getTooltip().getText());
        assertEquals("Öffnen", open.getAccessibleText());
        files.getSelectionModel().select(0);
        open.fire();
        assertEquals(List.of("Plan.pdf"), opened);
    }

    @Test
    @DisplayName("Settings: the model an application builds, and its values")
    void settingsModel() {
        SettingsModel model = sampleSettings();
        Map<String, Object> values = model.snapshot();

        assertEquals(13, values.get("editor.font-size"));
        assertEquals(true, values.get("editor.line-numbers"));
    }

    /** The settings model of the guide's sample. */
    private static SettingsModel sampleSettings() {
        SettingEntry<Integer> fontSize = SettingEntry.ofInteger("editor.font-size", "Font size", 13, 8, 32, 1);
        SettingEntry<Boolean> lineNumbers = SettingEntry.ofBoolean("editor.line-numbers", "Line numbers", true);
        SettingEntry<String> density = SettingEntry.ofChoice("editor.density", "Density", "Compact",
                List.of("Compact", "Comfortable"));
        SettingGroup editorGroup = new SettingGroup("Editor", List.of(fontSize, lineNumbers, density));
        SettingCategory editor = new SettingCategory("editor", "Editor", List.of(editorGroup), List.of());
        // No resource bundle: the label keys are shown as they are.
        return new SettingsModel(List.of(editor), null);
    }

    /** Compiled only: a settings dialog is a window. */
    @SuppressWarnings("unused")
    private static void settingsDialog(Window owner) {
        SettingEntry<Integer> fontSize = SettingEntry.ofInteger("editor.font-size", "Font size", 13, 8, 32, 1);
        SettingEntry<Boolean> lineNumbers = SettingEntry.ofBoolean("editor.line-numbers", "Line numbers", true);
        SettingEntry<String> density = SettingEntry.ofChoice("editor.density", "Density", "Compact",
                List.of("Compact", "Comfortable"));
        SettingGroup editorGroup = new SettingGroup("Editor", List.of(fontSize, lineNumbers, density));
        SettingCategory editor = new SettingCategory("editor", "Editor", List.of(editorGroup), List.of());
        // No resource bundle: the title and the label keys are shown as they are.
        SettingsModel model = new SettingsModel(List.of(editor), null);

        new SettingsDialog.Builder()
                .owner(owner)
                .title("Editor settings")
                .model(model)
                .onApply(() -> store(model.snapshot()))
                .build()
                .showAndWait();
    }

    /** Stands for the application's own storage. */
    private static void store(Map<String, Object> values) {
    }

    /** Compiled only: dialogs are windows. */
    @SuppressWarnings("unused")
    private static void dialogs(Window owner) {
        CustomDialog.info(owner, "Export", "The export is finished.");
        CustomDialog.error(owner, "Export", "The export failed", "The file is in use by another program.");
        boolean delete = CustomDialog.confirm(owner, "Delete", "Delete the job \"Nightly export\"?");
        boolean deleteMessage = CustomDialog.confirm(owner, "Delete message", "Delete this message for everyone?",
                "Delete", "Cancel", CustomDialog.DefaultButton.CANCEL);
        Optional<String> name = CustomDialog.input(owner, "Rename", "New name", "Nightly export");

        CustomDialog.DialogResult answer = new CustomDialog.Builder(CustomDialog.DialogType.CONFIRMATION)
                .owner(owner)
                .title("Unsaved changes")
                .headerText("Save the changes before closing?")
                .contentText("Your changes are lost if you do not save them.")
                .yesButtonText("Save")
                .noButtonText("Discard")
                .cancelButtonText("Keep editing")
                .cancelButton(true)
                .defaultButton(CustomDialog.DefaultButton.CONFIRM)
                .build()
                .showAndWait();
    }

    @Test
    @DisplayName("Start of an application: the first start at the content's size, the window followed, its state kept"
            + " at the close")
    void applicationStart() throws Exception {
        onFxThread(() -> {
            Stage stage = new Stage();
            try {
                Scene scene = new Scene(new VBox());
                ThemeManager.apply(scene);
                WindowState stored = storedWindowState().orElseGet(() -> WindowState.forContent(1000, 700));
                WindowState state = stored.fittedToScreens();
                state.applyTo(stage);
                WindowStateTracker tracker = WindowStateTracker.follow(stage, state, this::storeWindowState);
                stage.setScene(scene);
                stage.setOnCloseRequest(event -> {
                    tracker.stop();
                    storeWindowState(tracker.getState());
                });
                stage.show();

                // On the tests' screen of 1600 x 1000 the content and the frame allowance fit.
                assertEquals(1016, stage.getWidth(), "the content's width and the frame's");
                assertEquals(740, stage.getHeight(), "the content's height and the frame's");
                assertFalse(stage.isMaximized(), "the window fits and is not maximized");

                stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
                assertEquals(WindowState.fromStage(stage), keptWindowState, "the close kept the window's state");
            } finally {
                stage.hide();
            }
        });
    }

    /** Stands for the application's own storage of the window's state, which holds nothing at the first start. */
    private static Optional<WindowState> storedWindowState() {
        return Optional.empty();
    }

    /** What the application kept last, by {@link #storeWindowState(WindowState)}. */
    private WindowState keptWindowState;

    /** Stands for the application's own storage of the window's state. */
    private void storeWindowState(WindowState state) {
        keptWindowState = state;
    }
}
