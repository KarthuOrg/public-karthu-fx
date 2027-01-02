package org.karthu.fx.form;

import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.HPos;
import javafx.geometry.Orientation;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.form.LeaveQuestion.Choice;
import org.karthu.fx.theme.scale.SceneScale;
import org.slf4j.Logger;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A form for one record: sections of fields, what of them was changed, and a footer with <i>Discard</i> and
 * <i>Save</i>. An application describes the fields once, opens a record in them, and gets the values back when the
 * reader saves. It writes no code for what counts as changed, for the way back, or for the state of the buttons.
 *
 * <pre>{@code
 * Form form = new Form();
 * FormSection server = form.addSection("Server", "The server that takes the mails.");
 * FormEntry<String> host = server.add("Host", 4, new TextInput());
 * FormEntry<BigDecimal> port = server.add("Port", 2, new NumberInput());
 *
 * form.setOnSave(() -> backend.store(new Server(host.getValue(), port.getValue()))
 *         .orTimeout(30, TimeUnit.SECONDS)
 *         .thenApply(stored -> FormAnswer.done()));
 * form.open(() -> {
 *     host.setValue(record.host());
 *     port.setValue(record.port());
 * });
 * }</pre>
 *
 * <p><b>Building.</b> Sections are added with {@link #addSection(String, String)}, fields with the {@code add} methods
 * of a {@link FormSection}, which give a {@link FormEntry} with the field's typed value. The order of the code is the
 * order on the screen and of the Tab key. A form is built once, before it is shown; nothing is taken out of it.
 *
 * <p><b>Tabs.</b> A form with more fields than one page takes has tabs, {@link #addTab(String)}, each a
 * {@link FormTab} with sections of its own. They are one record with one <i>Save</i>. At the title of each stands what
 * is to do on it. The reader chooses one in the strip at the top or goes round with Ctrl+Page Down, Ctrl+Page Up,
 * Ctrl+Tab and Ctrl+Shift+Tab, and comes back to the field they were in on that tab. Another record shows from the
 * first tab on. <i>Save</i> and <i>Discard</i> leave the reader on theirs, unless what has to be fixed is on another.
 *
 * <p><b>Explaining.</b> A section's text stands beside its fields, in Markdown with lists, tables, code and links: what
 * holds for all of them. What a single field means stands behind an icon at its label
 * ({@link FormEntry#help(String)}). The links of both go to one {@linkplain #onLinkActionProperty() handler}.
 *
 * <p><b>Places.</b> The fields scroll, the footer stays in view. In a narrow place the texts go above the fields and
 * the fields below each other. The focus, what was typed and the place the reader scrolled to stay as they are. A field
 * that gets the focus by the Tab key comes into view. A press on an empty place of the form takes the focus from
 * nobody: the reader goes on typing in the field they were in.
 *
 * <p><b>Faults.</b> What is wrong is the application's to say, entry by entry: {@link FormEntry#required()},
 * {@link FormEntry#error(java.util.function.Function)} and
 * {@link FormEntry#warning(java.util.function.Function)}. The form decides when the reader hears of it: never in a
 * field they only came through, but once they changed it and went on to another control, and from then on with every
 * change. Once the record is saved that begins anew, but for a field whose warning shows and for one changed
 * meanwhile. <i>Save</i> shows everything there is, lists the fields with an error above the buttons, each a link to
 * its field, and takes the reader to the first, in a form with tabs to the first on the tab in front if there is one.
 * A field that is right by then keeps its place in the list with a tick. A warning keeps nobody from saving. A field
 * can show only {@linkplain FormEntry#showWhen(java.util.function.BooleanSupplier) while a condition holds}. Should one
 * of these functions throw, that is logged and the form goes on without its answer, so that nobody loses what they
 * typed by it: a rule says nothing then, and a condition keeps to its last answer.
 *
 * <p><b>Passwords and the log.</b> Every function an application gives the form may read every field, and say in its
 * exception what stood there. So a form with a {@link PasswordInput} logs of a function that fails, also of the save
 * handler, of an action and of a stage, only the class of the exception and of its causes and where each was thrown,
 * never a message.
 *
 * <p><b>Variables.</b> A {@linkplain FormEntry#bindable() bindable} field can take its value from one of the
 * {@linkplain #getVariables() application's variables}, which the record then holds by its name. One the application
 * does not have any more is an error, which the reader sees as the record opens and which goes as soon as the variable
 * is there.
 *
 * <p><b>Records.</b> {@link #open(Runnable)} shows a record the application has, {@link #openNew(Runnable)} one it does
 * not have yet. Both first set every field back to the value its input had when it was added, then run the
 * application's function, which sets the record's values. How the fields stand then is the saved state. A field is
 * changed while it differs from it, where nothing and the empty text are the same, and {@link #changedProperty()} tells
 * whether one is. <i>Discard</i> brings the saved state back. {@link #newRecordProperty()} tells whether the record is
 * one the application does not have yet.
 *
 * <p><b>Saving.</b> The button, Ctrl+S in any field and {@link #save()} ask the application's {@linkplain
 * #onSaveProperty() save handler}, unless there is nothing to save: a new record can be saved as it is, one the
 * application has only with a change. The handler gives a stage, so that it can store the record on another thread, and
 * the stage's {@link FormAnswer} may come on any thread. Until then a progress sign shows, and the buttons do nothing
 * but are not grey, so the focus stays where it is. The fields can be changed meanwhile: what they held when the form
 * asked is the saved state after the answer, and what changed since counts as changed. Opening another record lets the
 * answer come to nothing. Without an answer, from a handler that throws or a stage that fails, which is logged, the
 * changes stay changes.
 *
 * <p><b>Actions and answers.</b> {@link #addAction(String, Supplier, FormTab...)} puts a button of the application's
 * own at the left of the footer, such as <i>Send a test mail</i>. It asks for the same fields as <i>Save</i>, or for
 * those of some tabs alone, and is answered in the same way, but never changes what counts as saved. Whatever the
 * application was asked for, a {@link FormAnswer} that failed shows above the buttons, as a text about the whole record
 * or as the list of the fields it names, each with its message, and the reader is taken to the first of them, in a form
 * with tabs to the first on the tab in front if there is one. A message stays at its field until the field changes or
 * the form asks again. What stands above the buttons can be closed, and the next thing the form says takes its place.
 *
 * <p><b>Leaving.</b> {@link #leave(Runnable)} is the one call before the application shows another record or closes the
 * window. With changes it asks the reader what becomes of them, in a dialog that an application can
 * {@linkplain #leaveQuestionProperty() replace}, and goes on once nothing is lost by it. {@link #requestFocus()} puts
 * the cursor into the first field of a record just opened, and later into the field the reader was in last, where they
 * were in it.
 *
 * <p><b>Read-only.</b> For a reader who may look at a record and not change it, {@link #readOnlyProperty()} keeps every
 * field from a change and takes <i>Save</i> and <i>Discard</i> away, while the actions stay.
 * {@link FormEntry#readOnlyProperty()} does so for a single field.
 *
 * <p><b>Without Save.</b> Settings that take effect at once need no footer: {@link #footerVisibleProperty()} takes it
 * away, and {@link #onAppliedProperty()} hears of each entry whose value the application should take, a text once the
 * reader left the field, a switch or a choice at once. A wrong value stays in the field with its message, and the
 * application keeps the last right one. Nobody is asked before they leave.
 *
 * <p><b>In a dialog.</b> A {@link FormDialog} shows a form in a window of its own, such as <i>New user</i>. There
 * <i>Cancel</i> ({@code form-cancel}) stands in place of <i>Discard</i>, the main button has a text of the dialog's,
 * and the window closes once the record is saved.
 *
 * <p><b>Footer.</b> The status says <i>No changes</i>, names the changed fields, or says <i>Not saved yet</i> for a new
 * record and <i>Saved 14:02</i> after saving. More than three changed fields of a form with tabs are told by their
 * number and the titles of their tabs. <i>Save</i> and <i>Discard</i> are grey only while there is nothing to save or
 * to discard. While it is narrow, the legend goes first, then the actions take a line of their own, then the end of the
 * status goes, which the status's tooltip shows whole.
 *
 * <p><b>Keys.</b> Ctrl+S saves from every field. {@link #registerCommands(CommandRegistry, CommandGroup, String)} hands
 * the key to the window's registry of commands, where the reader can change it, and {@link #saveKeyEnabledProperty()}
 * switches the form's own off. Enter does nothing, so nobody saves half a form by mistake: no button is a default
 * button, and the key does not reach the one of a window around the form. A {@link TextAreaInput} and an open list keep
 * their Enter.
 *
 * <p><b>Style classes</b>, a public contract: renaming one is a breaking change (they are also listed in
 * <a href="https://github.com/KarthuOrg/public-karthu-fx/blob/main/STYLEGUIDE.md">STYLEGUIDE.md</a>, <i>Form</i>).
 * <ul>
 *   <li>{@code form}: the form</li>
 *   <li>{@code form-tabs}: the strip of the tabs, a {@link javafx.scene.control.TabPane} without content, shown from
 *       the second tab on</li>
 *   <li>{@code form-tab-title}: the title of a tab, a {@link javafx.scene.control.Label}</li>
 *   <li>{@code form-tab-room}: the title once more, a {@code Label} that never shows and keeps the room the title takes
 *       in front</li>
 *   <li>{@code form-tab-mark}: what is to do on a tab, a {@code Label} after the title, with the pseudo-class
 *       {@code :error}, {@code :missing} (an empty required field) or {@code :warning}, and none of them for
 *       changes</li>
 *   <li>{@code form-tab-mark-room}: a number of two digits, a {@code Label} that never shows and keeps the room of a
 *       mark</li>
 *   <li>{@code form-tab-note}: the line of a tab with nothing to fill in, a {@code Label}</li>
 *   <li>{@code form-scroll}: the view on the sections, one for each tab, a
 *       {@link javafx.scene.control.ScrollPane}</li>
 *   <li>{@code form-content}: the sections, one below the other</li>
 *   <li>{@code form-section}: a section, with its title, its text and its fields, and the pseudo-class
 *       {@code :foldable} for one that can fold</li>
 *   <li>{@code form-section-head}: the line of the title</li>
 *   <li>{@code form-section-title}: the title, a {@link javafx.scene.control.Label}</li>
 *   <li>{@code form-section-fold}: the icon that folds a section, a {@link javafx.scene.control.Button} (also with the
 *       class {@code icon-button})</li>
 *   <li>{@code form-section-text}: the text, a {@link org.karthu.fx.markdown.MarkdownView}</li>
 *   <li>{@code form-section-summary}: the line of a folded section, a {@code Label}</li>
 *   <li>{@code form-section-state}: how many errors or warnings a section has, a {@code Label} at the end of the
 *       title's line, with the pseudo-class {@code :error} or {@code :warning}</li>
 *   <li>{@code form-notice}: the place above the footer where the form speaks about the whole record, shown while there
 *       is something to say</li>
 *   <li>{@code form-notice-box}: what stands there, with the pseudo-class {@code :error} or {@code :success}</li>
 *   <li>{@code form-notice-text}: its words, a {@code Label}</li>
 *   <li>{@code form-notice-link}: a field of the list that is wrong, a {@link javafx.scene.control.Hyperlink}</li>
 *   <li>{@code form-notice-solved}: a field of the list that is right by now, a {@code Label} with a tick</li>
 *   <li>{@code form-notice-tab}: the title of a tab before its fields in the list, a {@code Label}</li>
 *   <li>{@code form-notice-close}: the icon that closes what stands there, a {@link javafx.scene.control.Button}
 *       (also with the class {@code icon-button})</li>
 *   <li>{@code form-grid}: the fields of a section; each is a {@link FormField}</li>
 *   <li>{@code form-footer}: the line below the sections</li>
 *   <li>{@code form-action}: the button of an action, at the left of the footer</li>
 *   <li>{@code form-legend}: the legend, a {@code Label}</li>
 *   <li>{@code form-progress}: the sign that the application is asked, a
 *       {@link javafx.scene.control.ProgressIndicator}</li>
 *   <li>{@code form-status}: the status, a {@code Label}, with the pseudo-class {@code :changed} while fields are
 *       changed</li>
 *   <li>{@code form-discard} and {@code form-save}: the buttons; <i>Save</i> has {@code primary-button} too</li>
 * </ul>
 *
 * <p>Like every karthu-fx control, a form is used on the JavaFX Application Thread only, but for the answers of its
 * handlers.
 *
 * @since 1.1.0-RC3
 */
public class Form extends Region {

    private final FormTexts texts;
    private final ObservableList<FormVariable> variables = FXCollections.observableArrayList();
    private final FormLog log = new FormLog();
    private final FormMode mode = new FormMode(this);
    private final FormRecord record = new FormRecord(this::refresh);
    private final ApplicationCall call = new ApplicationCall(log);
    private final FormPress press = new FormPress(this);
    private final FormFocus focus = new FormFocus(this, this::front, this::entered, this::left);
    private final FormTabs tabs = new FormTabs(this, this::enter);
    private final FormCheck check;
    private final FormProblems problems;
    private final FormRequestFlow requests;
    private final FormLeave leaving;
    private final FormApply apply;
    private final SavedStateUpdate savedState;
    private final FormKeys keys = new FormKeys(this, record, mode, tabs);
    private final FormFooter footer;
    /** The content before the footer, which is the order of the Tab key. */
    private final VBox body;
    private final ReadOnlyBooleanWrapper changed = new ReadOnlyBooleanWrapper(this, "changed", false);
    private final ReadOnlyBooleanWrapper newRecord = new ReadOnlyBooleanWrapper(this, "newRecord", false);
    private final ObjectProperty<Supplier<CompletionStage<FormAnswer>>> onSave =
            new SimpleObjectProperty<>(this, "onSave");
    private final ObjectProperty<Consumer<FormEntry<?>>> onApplied = new SimpleObjectProperty<>(this, "onApplied");
    private final ObjectProperty<LeaveQuestion> leaveQuestion =
            new SimpleObjectProperty<>(this, "leaveQuestion", LeaveQuestion.standard());
    private final ObjectProperty<Consumer<String>> onLinkAction = new SimpleObjectProperty<>(this, "onLinkAction");
    private Clock clock = Clock.systemDefaultZone();
    /** The dialog the form stands in, null in a window of the application's own. */
    private FormDialog dialog;
    /**
     * Whether the form is built: it has a scene, or a record was opened in it. Before, nothing asks the application's
     * functions, which may read fields that are not there yet.
     */
    private boolean built;
    /** Kept here, since the texts hold it weakly: they live as long as the application, a form does not. */
    private final InvalidationListener textsListener = observable -> refresh();

    /**
     * Creates an empty form with the English texts.
     */
    public Form() {
        this(new FormTexts());
    }

    /**
     * Creates an empty form with the application's texts.
     *
     * @param texts the texts, which several forms can share
     * @throws NullPointerException when the texts are null
     */
    public Form(FormTexts texts) {
        this.texts = Objects.requireNonNull(texts, "texts");
        getStyleClass().add("form");
        VBox.setVgrow(tabs, Priority.ALWAYS);
        check = new FormCheck(texts, variables, this::hiding);
        FormNotice notice = new FormNotice(texts.closeNoticeTextProperty(), focus::giveBack);
        problems = new FormProblems(texts, check, notice, this::goTo);
        apply = new FormApply(texts, mode, record, focus, check, this::refresh, onApplied, this::applied, log);
        savedState = new SavedStateUpdate(record, check, apply, focus, log, () -> clock);
        leaving = new FormLeave(mode, record, call, focus, this::askBeforeLeaving, this::save, this::discard);
        requests = new FormRequestFlow(texts, record, check, problems, call, focus, this::refresh, this::goToFirst,
                leaving::answered);
        footer = new FormFooter(texts, mode, record, call, focus, check, this::discard, this::save);
        body = new VBox(tabs, notice, footer);
        getChildren().add(body);
        // A press no part of the form took ends here: a tab pane or a scroll pane around the form would take the focus
        // out of the field. So does its drag, which such a parent would measure from another press.
        addEventHandler(MouseEvent.MOUSE_PRESSED, MouseEvent::consume);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, MouseEvent::consume);
        record.stateProperty().addListener((observable, before, state) -> stateChanged());
        variables.addListener((InvalidationListener) observable -> variablesChanged());
        mode.onChange(this::modeChanged);
        texts.addListener(new WeakInvalidationListener(textsListener));
        sceneProperty().addListener((observable, before, scene) -> {
            if (scene != null) {
                begin();
            } else if (!SceneScale.isMoving(before)) {
                // As with a page of settings that gives way to another one: the focus went with the form.
                apply.left();
            }
        });
    }

    // --- Building ------------------------------------------------------------------------------------

    /**
     * Adds a tab after the others, for a form with more fields than one page takes. A form with one tab looks like one
     * without: the strip of the tabs shows from the second on.
     *
     * @param title the title
     * @return the tab, which takes the sections
     * @throws NullPointerException     when the title is null
     * @throws IllegalArgumentException when the title is blank
     * @throws IllegalStateException    when the form has sections of its own
     */
    public FormTab addTab(String title) {
        if (Objects.requireNonNull(title, "title").isBlank()) {
            throw new IllegalArgumentException("a tab has a title");
        }
        return tabs.add(title);
    }

    /**
     * Adds a section without a text below the others.
     *
     * @param title the title, empty for none
     * @return the section, which takes the fields
     * @throws NullPointerException  when the title is null
     * @throws IllegalStateException when the form has tabs, which take the sections then
     */
    public FormSection addSection(String title) {
        return addSection(title, "");
    }

    /**
     * Adds a section below the others. Without a title and a text its fields take the whole width.
     *
     * @param title the title, empty for none
     * @param text  what the reader should know before filling in the fields, in Markdown, empty for none
     * @return the section, which takes the fields
     * @throws NullPointerException  when the title or the text is null
     * @throws IllegalStateException when the form has tabs, which take the sections then
     */
    public FormSection addSection(String title, String text) {
        return tabs.only().addSection(title, text);
    }

    /** Takes an entry a section made into the form. */
    void add(FormEntry<?> entry) {
        log.add(entry.getKind());
        record.add(entry);
        focus.add(entry);
        check.add(entry);
        apply.add(entry);
        entry.setFormReadOnly(mode.isReadOnly());
        entry.getRow().onHelpLinkActionProperty().bind(onLinkAction);
        entry.getRow().helpIconTextProperty().bind(texts.helpTextProperty());
    }

    /**
     * Returns the variables of the application, from which the fields that are {@linkplain FormEntry#bindable()
     * bindable} can take their values. The application fills the list and changes it at any time, as when one is added
     * in another window: what the fields offer, the current values at them and the errors of those whose variable is
     * gone follow at once. A name should be there once; of several the first counts.
     *
     * @return the list, empty at first
     */
    public ObservableList<FormVariable> getVariables() {
        return variables;
    }

    /**
     * What a click on a link does, in the text of a section and in the help of a field: a handler that gets the link's
     * address (default null: nothing). The form opens no browser by itself.
     *
     * @return the link handler property
     */
    public ObjectProperty<Consumer<String>> onLinkActionProperty() {
        return onLinkAction;
    }

    /**
     * Returns the handler of the links.
     *
     * @return the handler, or null
     */
    public Consumer<String> getOnLinkAction() {
        return onLinkAction.get();
    }

    /**
     * Sets the handler of the links.
     *
     * @param handler the handler, which gets the link's address, or null
     */
    public void setOnLinkAction(Consumer<String> handler) {
        onLinkAction.set(handler);
    }

    /**
     * Returns the texts the form shows of its own.
     *
     * @return the texts
     */
    public FormTexts getTexts() {
        return texts;
    }

    // --- Records -------------------------------------------------------------------------------------

    /**
     * Opens a record the application has. Every field goes back to its initial value, then the function sets the
     * record's values, and nothing counts as changed. What the fields held before is gone, changed or not:
     * {@link #leave(Runnable)} asks the reader first. What the application was asked about the record before, and has
     * not answered yet, comes to nothing, unless it is the {@linkplain #onSaveProperty() handler} itself that opens the
     * record, or the {@linkplain FormAnswer#withValues(Runnable) step} of its answer.
     *
     * <p>What the function throws reaches the caller. The form then stands as before a record was opened, with the
     * initial value in every field and nothing to save: half a record could be saved over the whole one.
     *
     * @param fill sets the values of the record
     * @throws NullPointerException when the function is null
     */
    public void open(Runnable fill) {
        open(true, fill);
    }

    /**
     * Opens a record the application does not have yet. As {@link #open(Runnable)}, but the status says <i>Not saved
     * yet</i>, and the record can be saved as it is.
     *
     * @param fill sets the values the record starts with, if they are others than the inputs' own
     * @throws NullPointerException when the function is null
     */
    public void openNew(Runnable fill) {
        open(false, fill);
    }

    private void open(boolean stored, Runnable fill) {
        Objects.requireNonNull(fill, "fill");
        apply.left();
        begin();
        if (!call.isWithin()) {
            // Whoever asked about the record before, or wanted to leave it, has left it.
            call.forget();
            leaving.forget();
        }
        try {
            record.open(stored, fill);
        } finally {
            forgetFaults();
            apply.opened();
            showFromTheStart();
        }
    }

    /** From the first tab on, each tab from its top. */
    private void showFromTheStart() {
        tabs.getTabs().forEach(tab -> tab.getPage().toTop());
        if (!tabs.getTabs().isEmpty()) {
            // The focus may be elsewhere in the window, where the reader chose the record. There it stays.
            tabs.show(tabs.getTabs().getFirst(), focus::forget);
        }
    }

    /**
     * Whether a field differs from the saved state (read-only).
     *
     * @return the changed property
     */
    public ReadOnlyBooleanProperty changedProperty() {
        return changed.getReadOnlyProperty();
    }

    /**
     * Returns whether a field differs from the saved state.
     *
     * @return true while there is a change
     */
    public boolean isChanged() {
        return changed.get();
    }

    /**
     * Whether the record is a new one, opened with {@link #openNew(Runnable)} and not saved yet (read-only). A field
     * that only a new record needs asks for it, and the form asks the field again once the record is saved.
     *
     * <pre>{@code
     * password.requiredWhen(form::isNewRecord);
     * }</pre>
     *
     * @return the newRecord property
     */
    public ReadOnlyBooleanProperty newRecordProperty() {
        return newRecord.getReadOnlyProperty();
    }

    /**
     * Returns whether the record is a new one that is not saved yet.
     *
     * @return true from {@link #openNew(Runnable)} on until the record is saved or another one is opened; false before
     *         a record is opened
     */
    public boolean isNewRecord() {
        return newRecord.get();
    }

    // --- Read-only -----------------------------------------------------------------------------------

    /**
     * Whether nobody can change the record (default false), as for a reader without the right to. Every input is
     * read-only then, whatever holds for a {@linkplain FormEntry#readOnlyProperty() single entry}: its value can be
     * selected and copied. <i>Save</i>, <i>Discard</i> and the legend go, the
     * {@linkplain #addAction(String, Supplier, FormTab...) actions} stay. Nobody is told to fill in a field or to put
     * one right, so an action runs whatever is wrong with the fields, which its handler has to expect. Of a variable
     * that is gone the field still says so, since the record does not work without it.
     *
     * <p>Meant to be set as a record opens. What the reader changed before stays in the fields, unsaved, and can be
     * saved once the form is no longer read-only; until then {@link #leave(Runnable)} goes on without asking.
     *
     * <p>The save handler is no place for it: the form stays read-only after an answer that failed too, where the
     * reader has neither <i>Save</i> nor <i>Discard</i>, and Escape in a {@link FormDialog} gives up what they typed
     * without a question. That nobody changes a record once it is stored belongs to the answer's
     * {@linkplain FormAnswer#withValues(Runnable) step}.
     *
     * @return the read-only property
     */
    public BooleanProperty readOnlyProperty() {
        return mode.readOnlyProperty();
    }

    /**
     * Returns whether nobody can change the record.
     *
     * @return true while the whole form is read-only
     */
    public boolean isReadOnly() {
        return mode.isReadOnly();
    }

    /**
     * Sets whether nobody can change the record.
     *
     * @param value true to make the whole form read-only
     */
    public void setReadOnly(boolean value) {
        mode.readOnlyProperty().set(value);
    }

    /** The application has other variables. One that is there again can make right what did not apply so far. */
    private void variablesChanged() {
        record.refresh();
        apply.run();
    }

    /** What the form said about saving is of no use in another mode. */
    private void modeChanged() {
        record.forEach(entry -> entry.setFormReadOnly(mode.isReadOnly()));
        problems.forget();
        refresh();
        apply.run();
    }

    // --- Saving --------------------------------------------------------------------------------------

    /**
     * What stores the record (default null: nothing, and the form cannot be saved). The form runs it on its own thread;
     * it reads the values of the entries, starts the work and gives a stage that completes with the answer, on any
     * thread. What it sets itself before that, such as the name of a host without the blanks around it, belongs to what
     * it stores: once the record is saved, the saved state is what the fields held as the handler returned.
     *
     * <p>What the server says about the values it stored goes into the {@linkplain FormAnswer#withValues(Runnable)
     * answer}. To go on with another record, such as the next new one, the handler or the answer's step
     * {@linkplain #open(Runnable) opens} it. That one shows then, and the answer still counts for who asked: a
     * {@link FormDialog} is saved and closes, and a reader who wanted to {@linkplain #leave(Runnable) leave} goes on.
     *
     * <p>The stage needs a limit, such as {@link java.util.concurrent.CompletableFuture#orTimeout orTimeout}. The form
     * has none of its own, since it cannot know how long the work may take: after a stage that never completes it waits
     * for ever, asks for nothing else, and a reader who wants to {@linkplain #leave(Runnable) leave} waits with it.
     *
     * @return the save handler property
     */
    public ObjectProperty<Supplier<CompletionStage<FormAnswer>>> onSaveProperty() {
        return onSave;
    }

    /**
     * Returns what stores the record.
     *
     * @return the save handler, or null
     */
    public Supplier<CompletionStage<FormAnswer>> getOnSave() {
        return onSave.get();
    }

    /**
     * Sets what stores the record.
     *
     * @param handler the save handler, or null
     */
    public void setOnSave(Supplier<CompletionStage<FormAnswer>> handler) {
        onSave.set(handler);
    }

    /**
     * Saves, as the button does: asks the {@linkplain #onSaveProperty() save handler} to store the record. With an
     * error in a field it asks nobody, but shows what is wrong, lists the fields above the buttons and takes the reader
     * to the first one. Does nothing while the form waits for an answer, of an action too, while nothing changed in a
     * record the application has, while the form is {@linkplain #readOnlyProperty() read-only} or has
     * {@linkplain #footerVisibleProperty() no footer}, and without a handler.
     */
    public void save() {
        Supplier<CompletionStage<FormAnswer>> handler = getOnSave();
        if (handler != null && mode.offersSave() && record.getState().isSavable()) {
            requests.ask(FormRequest.save(texts, handler), this::saved);
        }
    }

    /** The application stored what the fields held as it was asked. */
    private void saved(RequestSnapshot asked, FormAnswer answer) {
        savedState.afterSave(asked, answer);
        if (dialog != null) {
            dialog.saved();
            leaving.saved(dialog::close);
        }
    }

    /** Brings the saved state back, unless it is about to become another one. */
    private void discard() {
        if (!call.isRunning()) {
            record.discard();
            forgetFaults();
        }
    }

    /** The fields hold something else altogether: what the reader was told about them before is gone. */
    private void forgetFaults() {
        check.forget();
        problems.forget();
        refresh();
    }

    /** Sets the clock that gives the time of the status, for a test. */
    void setClock(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Sets where the form logs to, for a test. */
    void setLogger(Logger logger) {
        log.setLogger(logger);
    }

    // --- Without Save --------------------------------------------------------------------------------

    /**
     * Whether the form has its footer (default true), with <i>Save</i>, <i>Discard</i> and the actions. Without it, as
     * for an application's settings, there is nothing to save and nothing to take back: each change applies by itself,
     * and the application hears of it by {@link #onAppliedProperty()}. Meant to be set as the form is built; what is
     * changed and not saved yet as the footer goes applies then.
     *
     * @return the footer visible property
     */
    public BooleanProperty footerVisibleProperty() {
        return mode.footerVisibleProperty();
    }

    /**
     * Returns whether the form has its footer.
     *
     * @return true while it has
     */
    public boolean isFooterVisible() {
        return mode.isFooterVisible();
    }

    /**
     * Sets whether the form has its footer.
     *
     * @param value false for a form whose changes apply at once
     */
    public void setFooterVisible(boolean value) {
        mode.footerVisibleProperty().set(value);
    }

    /**
     * What takes the values of a form {@linkplain #footerVisibleProperty() without its footer} (default null: nobody).
     * It gets the entry whose {@linkplain FormEntry#getValue() value}, or {@linkplain FormEntry#getVariable() variable}
     * in place of it, the application should take now, one at a time:
     *
     * <ul>
     *   <li>a text once the reader left the field, and a switch, a choice, a day of the calendar, a chosen file or a
     *       variable at once. Who takes a variable away is about to type, so that applies once they left;</li>
     *   <li>only a value that is right and another one than the application has. A wrong one stays in the field with
     *       its message, and applies once it is right, also by a change of another field;</li>
     *   <li>a field that {@linkplain FormEntry#showWhen(java.util.function.BooleanSupplier) hides} with the empty
     *       value, and with its own again as it shows: the application has what <i>Save</i> would have given it;</li>
     *   <li>a value the application set after the record was opened, as the reader's.</li>
     * </ul>
     *
     * <p>A value that applied is the saved one, whether there is a handler or not. A handler that throws did not take
     * it: that is logged, and the field says so until it changes again. The handler runs on the form's thread, also
     * from within {@link #leave(Runnable)} and {@link #open(Runnable)}, which apply the field the reader is in first.
     * So an application that stores values by record turns to the next one inside the function it gives these two.
     *
     * @return the applied handler property
     */
    public ObjectProperty<Consumer<FormEntry<?>>> onAppliedProperty() {
        return onApplied;
    }

    /**
     * Returns what takes the values of a form without its footer.
     *
     * @return the handler, or null
     */
    public Consumer<FormEntry<?>> getOnApplied() {
        return onApplied.get();
    }

    /**
     * Sets what takes the values of a form without its footer.
     *
     * @param handler the handler, which gets the entry whose value applies, or null
     */
    public void setOnApplied(Consumer<FormEntry<?>> handler) {
        onApplied.set(handler);
    }

    // --- Leaving -------------------------------------------------------------------------------------

    /**
     * Goes on to something that takes the record away, such as another record or closing the window, without losing
     * what the reader typed. An application calls it wherever it would do so itself:
     *
     * <pre>{@code
     * form.leave(() -> show(other));
     *
     * stage.setOnCloseRequest(event -> {
     *     event.consume();
     *     form.leave(stage::close);
     * });
     * }</pre>
     *
     * <p>Without a change, also in a new record nobody typed in, the next step runs at once. So it does in a form that
     * is {@linkplain #readOnlyProperty() read-only}, and in one {@linkplain #footerVisibleProperty() without a footer},
     * which applies the field the reader is in first, if it is right. With changes the
     * {@linkplain #leaveQuestionProperty() question} asks the reader. <i>Save</i> saves, and the next step runs once
     * the application took the record. With an error in a field, or when the application says that it failed, the
     * reader stays and sees why. <i>Discard</i> brings the saved state back and runs the next step. <i>Keep editing</i>
     * puts the cursor back into the reader's field. Nothing tells the application that the reader stays: whatever marks
     * the other record, such as the selection of a list, belongs into the next step.
     *
     * <p>While the form is being saved nobody is asked yet: the next step runs once the record is stored. If it is not,
     * or if the reader typed on meanwhile, the question comes then. Of several calls until the answer the last one
     * counts. A call while the question shows does nothing.
     *
     * @param next what to do then
     * @throws NullPointerException when the next step is null
     */
    public void leave(Runnable next) {
        Objects.requireNonNull(next, "next");
        apply.left();
        leaving.leave(next);
    }

    /**
     * What asks the reader before they {@linkplain #leave(Runnable) leave} changes (default
     * {@link LeaveQuestion#standard()}, a dialog). Null counts as the standard question. Replace it to ask in another
     * way, or in a test, so that no dialog opens.
     *
     * @return the leave question property
     */
    public ObjectProperty<LeaveQuestion> leaveQuestionProperty() {
        return leaveQuestion;
    }

    /**
     * Returns what asks the reader before they leave changes.
     *
     * @return the question, or null for the standard one
     */
    public LeaveQuestion getLeaveQuestion() {
        return leaveQuestion.get();
    }

    /**
     * Sets what asks the reader before they leave changes.
     *
     * @param question the question; null counts as the standard one
     */
    public void setLeaveQuestion(LeaveQuestion question) {
        leaveQuestion.set(question);
    }

    /** Returns whether the form is one of a dialog. */
    boolean isInDialog() {
        return dialog != null;
    }

    /**
     * Makes the form one of a dialog, which closes once the record is saved, and by <i>Cancel</i> in place of
     * <i>Discard</i>.
     */
    void standIn(FormDialog dialog) {
        this.dialog = dialog;
        footer.standInDialog(dialog.saveTextProperty(), () -> leaving.giveUp(dialog::close));
    }

    /** The application took a value by itself: a dialog has something to tell, and stays open. */
    private void applied() {
        if (dialog != null) {
            dialog.saved();
        }
    }

    // --- Focus ---------------------------------------------------------------------------------------

    /**
     * Puts the focus into a field: the one the reader was in last, with the caret and what was marked as they left
     * them, or the first one of a record just opened. In a form with tabs that is a field on the tab in front, which
     * for a record just opened is the first tab. An application calls it after it opened a new record, so that the
     * reader can begin to type, and to bring them back from another part of the window. A field that nobody can reach,
     * such as one in a folded section, gives way to the next.
     *
     * <p>{@link #open(Runnable)} and {@link #openNew(Runnable)} alone leave the focus where it is, since a reader who
     * goes through a list by the arrow keys wants to stay there. Without a scene this does nothing.
     *
     * @since 1.1.0-RC3
     */
    @Override
    public void requestFocus() {
        if (getScene() != null) {
            // The fields come into the scene with the styles, which a window that is not shown yet has not applied.
            applyCss();
        }
        focus.request();
    }

    // --- Actions -------------------------------------------------------------------------------------

    /**
     * Adds a button at the left of the footer that asks the application for something else than to save, such as
     * <i>Send a test mail</i>. As <i>Save</i> does, it first has every field that shows be right, and what the
     * application answers shows in the same places. It works with what stands in the fields, saved or not, and its
     * answer never changes what counts as saved.
     *
     * <p>In a form with tabs an action may need some of them only, as <i>Test connection</i> needs the tab with the
     * connection. What is wrong on the others neither stops it nor shows because of it.
     *
     * <p>In a {@linkplain #readOnlyProperty() read-only} form nothing stops an action, since its reader cannot put a
     * field right. There the handler has to expect whatever a record can hold: an empty required field, a value one of
     * the form's rules finds wrong, and null where an input has none.
     *
     * @param text    the text of the button, which also names the action in what the form says about it
     * @param handler does it; like the {@linkplain #onSaveProperty() save handler} it runs on the form's thread and
     *                gives a stage that completes with the answer, on any thread, and that needs a limit, such as
     *                {@link java.util.concurrent.CompletableFuture#orTimeout orTimeout}. It reads nothing but the
     *                fields of the tabs named here: those of another may hold anything
     * @param needed  the tabs whose fields have to be right first, none for all there are
     * @return the action
     * @throws NullPointerException     when the text, the handler or a tab is null
     * @throws IllegalArgumentException when a tab belongs to another form
     */
    public FormAction addAction(String text, Supplier<CompletionStage<FormAnswer>> handler, FormTab... needed) {
        List<FormTab> needs = List.of(needed);
        for (FormTab tab : needs) {
            if (!tabs.getTabs().contains(tab)) {
                throw new IllegalArgumentException("the tab \"" + tab.getTitle() + "\" belongs to another form");
            }
        }
        // Which fields an action needs is decided here alone. In a read-only form that is none: whoever is told to put
        // one right could not.
        FormAction action = new FormAction(Objects.requireNonNull(text, "text"), texts,
                Objects.requireNonNull(handler, "handler"),
                entry -> !isReadOnly() && (needs.isEmpty() || needs.contains(entry.getTab())),
                request -> requests.ask(request, savedState::afterAction));
        footer.add(action.getButton());
        return action;
    }

    // --- Keys ----------------------------------------------------------------------------------------

    /**
     * Whether the form itself hears Ctrl+S in its fields (default true). An application with several forms in one
     * window can switch it off and have one command of its own that calls {@link #save()} of the form in front. Once
     * the {@linkplain #registerCommands(CommandRegistry, CommandGroup, String) commands are registered}, the key is the
     * registry's, whatever this property says.
     *
     * @return the save key enabled property
     */
    public BooleanProperty saveKeyEnabledProperty() {
        return keys.saveKeyEnabledProperty();
    }

    /**
     * Returns whether the form itself hears Ctrl+S in its fields.
     *
     * @return true while it does, unless the commands are registered
     */
    public boolean isSaveKeyEnabled() {
        return keys.saveKeyEnabledProperty().get();
    }

    /**
     * Sets whether the form itself hears Ctrl+S in its fields.
     *
     * @param enabled true when it does
     */
    public void setSaveKeyEnabled(boolean enabled) {
        keys.saveKeyEnabledProperty().set(enabled);
    }

    /**
     * Registers <i>Save</i>, {@code <prefix>.save}, on Ctrl+S with the window's registry, in a context of the form's
     * own node with the id of the prefix, so that the key holds while the focus is in the form, shows in the window's
     * list of keys and can be changed there. The command is disabled while there is nothing to save. Its name and the
     * context's follow the form's {@linkplain FormTexts texts}. The form gives its own key up. One registry per window,
     * as for any command; a form registers its commands once.
     *
     * <p>A form with tabs, which are added before, registers the keys that change the tab as well, so that they show in
     * the list of keys: {@code <prefix>.tab.next} on Ctrl+Page Down, {@code <prefix>.tab.previous} on Ctrl+Page Up,
     * {@code <prefix>.tab.next.2} on Ctrl+Tab and {@code <prefix>.tab.previous.2} on Ctrl+Shift+Tab. They are fixed:
     * the form itself hears them in every field, registered or not.
     *
     * @param registry the command registry of the form's window
     * @param group    the group the commands are shown in, one of the registry's
     * @param idPrefix the start of the commands' ids and the id of its context, such as {@code server.form}
     * @throws NullPointerException     when the registry, the group or the prefix is null
     * @throws IllegalArgumentException when the prefix is blank, the group is not one of the registry's, or the
     *                                  registry has a context or a command with one of the ids already, or a context
     *                                  of the form's node; nothing is registered then
     * @throws IllegalStateException    when the form's commands are registered already
     */
    public void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        keys.register(registry, group, idPrefix);
    }

    // --- What follows the fields ---------------------------------------------------------------------

    private void begin() {
        if (!built) {
            built = true;
            refresh();
            apply.opened();
        }
    }

    /** The application asks something more of a field, which holds at once. */
    void rulesChanged() {
        record.refresh();
    }

    /** Returns what logs the application's functions that fail. */
    FormLog getLog() {
        return log;
    }

    /** Asks the application's functions again, which may read any field. */
    void refresh() {
        if (built) {
            check.run();
            tabs.getTabs().forEach(FormTab::refresh);
            refreshMarks();
            problems.refresh();
        }
    }

    /**
     * Passes on where the record stands. Whoever hears of the one may open another record right there, so for the other
     * it is asked again and not what it was before.
     */
    private void stateChanged() {
        changed.set(record.getState().isChanged());
        newRecord.set(!record.getState().stored());
        refreshMarks();
    }

    private void refreshMarks() {
        tabs.refreshMarks(record.getState(), mode.offersSave());
    }

    /** The focus came into a field: a reader who came by a key has to see it. Under the mouse it is in view. */
    private void entered(FormEntry<?> entry) {
        if (!press.isDown()) {
            bringIntoView(entry);
        }
    }

    /**
     * Scrolls to a field. What changed a moment ago, such as the message of the field the reader left, gets its place
     * first and not with the next frame, which would move the field away again.
     */
    private void bringIntoView(FormEntry<?> entry) {
        if (getWidth() > 0) {
            applyCss();
            layout();
        }
        entry.getTab().getPage().show(entry.getRow());
    }

    /**
     * The reader went on to another control, and sees from now on what is wrong with the field. Not under a button of
     * the mouse that is down: the message would move what the reader is pressing.
     */
    private void left(FormEntry<?> entry) {
        press.whenUp(() -> {
            if (entry.getMessages().left()) {
                refresh();
            }
            apply.left();
        });
    }

    /** A field hides. The reader who is in it goes on to the next one, and not to where JavaFX puts the focus. */
    private void hiding(FormEntry<?> entry) {
        if (focus.getCurrent() == entry) {
            FormEntry<?> next = entry.getTab().reachableAfter(entry);
            if (next == null) {
                entry.getTab().getPage().requestFocus();
            } else {
                next.getFocusTarget().requestFocus();
            }
        }
    }

    /** Asks what becomes of the changes, in the words of the footer. */
    private Choice askBeforeLeaving() {
        LeaveQuestion question = getLeaveQuestion() == null ? LeaveQuestion.standard() : getLeaveQuestion();
        String note = texts.getLeaveNoteText();
        String text = footer.changedText() + (note == null || note.isBlank() ? "" : "\n" + note);
        List<String> changedFields = record.getState().changed().stream().map(FormEntry::getLabel).toList();
        return question.ask(new LeaveQuestion.Request(texts.getLeaveTitleText(), texts.getLeaveQuestionText(), text,
                changedFields, footer.getSaveText(), texts.getDiscardText(), texts.getKeepEditingText(),
                getScene() == null ? null : getScene().getWindow()));
    }

    private FormTab front() {
        return tabs.getFront();
    }

    /** Puts the focus into a tab that came to the front, whose place stays unless the reader's field is gone. */
    private void enter(FormTab tab) {
        FormEntry<?> instead = focus.enter(tab);
        if (instead != null) {
            bringIntoView(instead);
        }
    }

    /** Takes the reader to the first of some fields: on the tab in front if one is there, or else by the tabs. */
    private void goToFirst(List<FormEntry<?>> entries) {
        goTo(entries.stream().filter(entry -> entry.getTab() == front()).findFirst()
                .orElseGet(() -> entries.stream().min(FormTabs.BY_TAB).orElseThrow()));
    }

    /** Takes the reader to a field, on whichever tab it is, with its text marked so that typing replaces it. */
    private void goTo(FormEntry<?> entry) {
        entry.getSection().fold(false);
        tabs.show(entry.getTab(), () -> {
            bringIntoView(entry);
            Node target = entry.getFocusTarget();
            target.requestFocus();
            TextInputControl text = FormCaret.textOf(target);
            if (text != null) {
                text.selectAll();
            }
        });
    }

    // --- Region --------------------------------------------------------------------------------------

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + body.minWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + body.prefWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return snappedTopInset() + body.minHeight(innerWidth(width)) + snappedBottomInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + body.prefHeight(innerWidth(width)) + snappedBottomInset();
    }

    private double innerWidth(double width) {
        return width < 0 ? -1 : Math.max(0, width - snappedLeftInset() - snappedRightInset());
    }

    @Override
    protected void layoutChildren() {
        layoutInArea(body, snappedLeftInset(), snappedTopInset(), innerWidth(getWidth()),
                getHeight() - snappedTopInset() - snappedBottomInset(), 0, HPos.LEFT, VPos.TOP);
    }
}
