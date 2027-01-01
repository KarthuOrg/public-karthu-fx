package org.karthu.fx.form;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.HPos;
import javafx.geometry.Orientation;
import javafx.geometry.VPos;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/**
 * A form for one record: sections of fields, what of them was changed, and a footer with <i>Discard</i> and
 * <i>Save</i>. An application describes the fields once, opens a record in them, and gets the values back when the
 * reader saves. It writes no code for what counts as changed, for the way back, or for the state of the buttons.
 *
 * <pre>{@code
 * Form form = new Form();
 * FormSection server = form.addSection("Server");
 * FormEntry<String> host = server.add("Host", 4, new TextInput());
 * FormEntry<BigDecimal> port = server.add("Port", 2, new NumberInput());
 *
 * form.setOnSave(() -> backend.store(new Server(host.getValue(), port.getValue()))
 *         .thenApply(stored -> FormAnswer.done()));
 * form.open(() -> {
 *     host.setValue(record.host());
 *     port.setValue(record.port());
 * });
 * }</pre>
 *
 * <p><b>Building.</b> Sections are added with {@link #addSection(String)}, fields with the {@code add} methods of a
 * {@link FormSection}, which give a {@link FormEntry} with the field's typed value. The order of the code is the order
 * on the screen and of the Tab key. A form is built once, before it is shown; nothing is taken out of it.
 *
 * <p><b>Records.</b> {@link #open(Runnable)} shows a record the application has, {@link #openNew(Runnable)} one it does
 * not have yet. Both first set every field back to the value its input had when it was added, then run the
 * application's function, which sets the record's values. How the fields stand then is the saved state. A field is
 * changed while it differs from it, where nothing and the empty text are the same, and {@link #changedProperty()} tells
 * whether one is. <i>Discard</i> brings the saved state back.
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
 * <p><b>Footer.</b> The status says <i>No changes</i>, names the changed fields, or says <i>Not saved yet</i> for a new
 * record and <i>Saved 14:02</i> after saving. <i>Save</i> and <i>Discard</i> are grey only while there is nothing to
 * save or to discard. While it is narrow, the legend goes first, then the end of the status, which the status's tooltip
 * shows whole.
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
 *   <li>{@code form-content}: the sections, one below the other</li>
 *   <li>{@code form-section}: a section, with its title and its fields</li>
 *   <li>{@code form-section-title}: the title, a {@link javafx.scene.control.Label}</li>
 *   <li>{@code form-grid}: the fields of a section; each is a {@link FormField}</li>
 *   <li>{@code form-footer}: the line below the sections</li>
 *   <li>{@code form-legend}: the legend, a {@code Label}</li>
 *   <li>{@code form-progress}: the sign that the application is asked, a
 *       {@link javafx.scene.control.ProgressIndicator}</li>
 *   <li>{@code form-status}: the status, a {@code Label}, with the pseudo-class {@code :changed} while fields are
 *       changed</li>
 *   <li>{@code form-discard} and {@code form-save}: the buttons; <i>Save</i> has {@code primary-button} too</li>
 * </ul>
 *
 * <p>Like every karthu-fx control, a form is used on the JavaFX Application Thread only, but for the answer of the save
 * handler.
 *
 * @since 1.1.0-RC3
 */
public class Form extends Region {

    private final FormTexts texts;
    private final FormRecord record = new FormRecord();
    private final FormCall call = new FormCall();
    private final FormFocus focus = new FormFocus(this);
    private final FormKeys keys = new FormKeys(this, record);
    private final VBox content = new VBox();
    /** The content before the footer, which is the order of the Tab key. */
    private final VBox body;
    private final ReadOnlyBooleanWrapper changed = new ReadOnlyBooleanWrapper(this, "changed", false);
    private final ObjectProperty<Supplier<CompletionStage<FormAnswer>>> onSave =
            new SimpleObjectProperty<>(this, "onSave");
    private Clock clock = Clock.systemDefaultZone();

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
        content.getStyleClass().add("form-content");
        VBox.setVgrow(content, Priority.ALWAYS);
        body = new VBox(content, new FormFooter(texts, record, call, focus, this::discard, this::save));
        getChildren().add(body);
        record.stateProperty().addListener((observable, before, state) -> changed.set(state.isChanged()));
    }

    // --- Building ------------------------------------------------------------------------------------

    /**
     * Adds a section below the others.
     *
     * @param title the title, empty for none
     * @return the section, which takes the fields
     * @throws NullPointerException when the title is null
     */
    public FormSection addSection(String title) {
        FormSection section = new FormSection(Objects.requireNonNull(title, "title"), this::add);
        content.getChildren().add(section.getNode());
        return section;
    }

    /** Takes an entry a section made into the form. */
    private void add(FormEntry<?> entry) {
        record.add(entry);
        focus.add(entry);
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
     * record's values, and nothing counts as changed. What the fields held before is gone, changed or not.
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
        call.forget();
        record.open(stored, fill);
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

    // --- Saving --------------------------------------------------------------------------------------

    /**
     * What stores the record (default null: nothing, and the form cannot be saved). The form runs it on its own thread;
     * it reads the values of the entries, starts the work and gives a stage that completes with the answer, on any
     * thread.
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
     * Saves, as the button does: asks the {@linkplain #onSaveProperty() save handler} to store the record. Does nothing
     * while the form waits for an answer, while nothing changed in a record the application has, and without a handler.
     */
    public void save() {
        Supplier<CompletionStage<FormAnswer>> handler = getOnSave();
        if (handler == null || call.isRunning() || !record.getState().isSavable()) {
            return;
        }
        Map<FormEntry<?>, Object> asked = record.snapshot();
        call.ask(handler, () -> record.saved(asked, LocalDateTime.now(clock)));
    }

    /** Brings the saved state back, unless it is about to become another one. */
    private void discard() {
        if (!call.isRunning()) {
            record.discard();
        }
    }

    /** Sets the clock that gives the time of the status, for a test. */
    void setClock(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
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
     * @param registry the command registry of the form's window
     * @param group    the group the command is shown in, one of the registry's
     * @param idPrefix the start of the command's id and the id of its context, such as {@code server.form}
     * @throws NullPointerException     when the registry, the group or the prefix is null
     * @throws IllegalArgumentException when the prefix is blank, the group is not one of the registry's, or the
     *                                  registry has a context or a command with one of the ids already, or a context
     *                                  of the form's node; nothing is registered then
     * @throws IllegalStateException    when the form's commands are registered already
     */
    public void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        keys.register(registry, group, idPrefix);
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
