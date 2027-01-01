package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.Objects;

/**
 * The keys of a form, which hold in every field of it. It decides who hears Ctrl+S: the form itself, until the window's
 * {@link CommandRegistry} has <i>Save</i> as a command. While there is nothing to save, neither takes the key, so that
 * the window may have a use for it.
 */
final class FormKeys {

    private static final KeyCombination SAVE = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination ENTER = new KeyCodeCombination(KeyCode.ENTER);

    private final Form form;
    private final FormRecord record;
    private final BooleanProperty saveKeyEnabled;
    private boolean registered;

    /**
     * Hears the keys the form's fields leave.
     *
     * @param form   the form
     * @param record the record it shows
     */
    FormKeys(Form form, FormRecord record) {
        this.form = form;
        this.record = record;
        saveKeyEnabled = new SimpleBooleanProperty(form, "saveKeyEnabled", true);
        form.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
    }

    /** Whether the form itself hears Ctrl+S. */
    BooleanProperty saveKeyEnabledProperty() {
        return saveKeyEnabled;
    }

    private void keyPressed(KeyEvent event) {
        if (ENTER.match(event)) {
            // It ends here, or it would press the default button of the window the form stands in.
            event.consume();
        } else if (SAVE.match(event) && saveKeyEnabled.get() && !registered && record.getState().isSavable()) {
            event.consume();
            form.save();
        }
    }

    /**
     * Hands the key over to the window's registry. Everything that could refuse the registration is checked before the
     * first thing is added, so a refused one leaves the registry as it was.
     */
    void register(CommandRegistry registry, CommandGroup group, String idPrefix) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(idPrefix, "idPrefix");
        if (registered) {
            throw new IllegalStateException("the form's commands are registered already");
        }
        String saveId = idPrefix + ".save";
        if (!registry.getGroups().contains(group)) {
            throw new IllegalArgumentException("the group " + group.getId() + " is not one of the registry's");
        }
        for (Command command : registry.getCommands()) {
            if (command.getId().equals(saveId)) {
                throw new IllegalArgumentException("the registry has a command with the id " + saveId + " already");
            }
        }
        FormTexts texts = form.getTexts();
        CommandContext context = registry.addContext(idPrefix, texts.getCommandContextText(), form);
        context.nameProperty().bind(texts.commandContextTextProperty());
        Command save = registry.addCommand(group, context, saveId, texts.getSaveText(),
                Shortcut.of(KeyCode.S, Shortcut.Modifier.CTRL), form::save);
        save.nameProperty().bind(texts.saveTextProperty());
        save.disabledProperty().bind(Bindings.createBooleanBinding(() -> !record.getState().isSavable(),
                record.stateProperty()));
        registered = true;
    }
}
