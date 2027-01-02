package org.karthu.fx.form;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The keys of a form, which hold in every field of it. It decides who hears Ctrl+S: the form itself, until the window's
 * {@link CommandRegistry} has <i>Save</i> as a command. While there is nothing to save, neither takes the key, so that
 * the window may have a use for it.
 */
final class FormKeys {

    /** A key that changes the tab, and the end of its command's id. */
    private enum TabKey {
        NEXT(".tab.next", 1, KeyCode.PAGE_DOWN),
        PREVIOUS(".tab.previous", -1, KeyCode.PAGE_UP),
        NEXT_BY_TAB(".tab.next.2", 1, KeyCode.TAB),
        PREVIOUS_BY_TAB(".tab.previous.2", -1, KeyCode.TAB, KeyCombination.SHIFT_DOWN);

        private final String idEnd;
        private final int steps;
        private final KeyCombination combination;
        private final Shortcut shortcut;

        TabKey(String idEnd, int steps, KeyCode key) {
            this.idEnd = idEnd;
            this.steps = steps;
            combination = new KeyCodeCombination(key, KeyCombination.SHORTCUT_DOWN);
            shortcut = Shortcut.of(key, Shortcut.Modifier.CTRL);
        }

        TabKey(String idEnd, int steps, KeyCode key, KeyCombination.Modifier shift) {
            this.idEnd = idEnd;
            this.steps = steps;
            combination = new KeyCodeCombination(key, KeyCombination.SHORTCUT_DOWN, shift);
            shortcut = Shortcut.of(key, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT);
        }
    }

    private static final KeyCombination SAVE = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination ENTER = new KeyCodeCombination(KeyCode.ENTER);

    private final Form form;
    private final FormRecord record;
    private final FormMode mode;
    private final FormTabs tabs;
    private final BooleanProperty saveKeyEnabled;
    private boolean registered;

    /**
     * Hears the keys the form's fields leave.
     *
     * @param form   the form
     * @param record the record it shows
     * @param mode   whether the reader saves it
     * @param tabs   its tabs
     */
    FormKeys(Form form, FormRecord record, FormMode mode, FormTabs tabs) {
        this.form = form;
        this.record = record;
        this.mode = mode;
        this.tabs = tabs;
        saveKeyEnabled = new SimpleBooleanProperty(form, "saveKeyEnabled", true);
        form.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
        // Before the field hears them: a text area has a use of its own for Ctrl+Tab.
        form.addEventFilter(KeyEvent.KEY_PRESSED, this::tabKeyPressed);
    }

    /** Whether the form itself hears Ctrl+S. */
    BooleanProperty saveKeyEnabledProperty() {
        return saveKeyEnabled;
    }

    private void keyPressed(KeyEvent event) {
        if (ENTER.match(event)) {
            // It ends here, or it would press the default button of the window the form stands in.
            event.consume();
        } else if (SAVE.match(event) && saveKeyEnabled.get() && !registered && isSavable()) {
            event.consume();
            form.save();
        }
    }

    private void tabKeyPressed(KeyEvent event) {
        if (!tabs.areSeveral()) {
            return;
        }
        for (TabKey key : TabKey.values()) {
            if (key.combination.match(event)) {
                event.consume();
                tabs.goOn(key.steps);
                return;
            }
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
        List<TabKey> tabKeys = tabs.areSeveral() ? List.of(TabKey.values()) : List.of();
        String saveId = idPrefix + ".save";
        Set<String> ids = tabKeys.stream().map(key -> idPrefix + key.idEnd).collect(Collectors.toSet());
        ids.add(saveId);
        if (!registry.getGroups().contains(group)) {
            throw new IllegalArgumentException("the group " + group.getId() + " is not one of the registry's");
        }
        for (Command command : registry.getCommands()) {
            if (ids.contains(command.getId())) {
                throw new IllegalArgumentException("the registry has a command with the id " + command.getId()
                        + " already");
            }
        }
        FormTexts texts = form.getTexts();
        CommandContext context = registry.addContext(idPrefix, texts.getCommandContextText(), form);
        context.nameProperty().bind(texts.commandContextTextProperty());
        Command save = registry.addCommand(group, context, saveId, texts.getSaveText(),
                Shortcut.of(KeyCode.S, Shortcut.Modifier.CTRL), form::save);
        save.nameProperty().bind(texts.saveTextProperty());
        BooleanBinding recordSavable = Bindings.createBooleanBinding(() -> record.getState().isSavable(),
                record.stateProperty());
        BooleanBinding saveOffered = Bindings.createBooleanBinding(mode::offersSave, mode.dependencies());
        save.disabledProperty().bind(recordSavable.and(saveOffered).not());
        // The form goes on hearing them. In the registry they stand for the reader, and for a clash to be seen.
        tabKeys.forEach(key -> {
            StringProperty name = key.steps > 0 ? texts.nextTabTextProperty() : texts.previousTabTextProperty();
            registry.addFixedCommand(group, context, idPrefix + key.idEnd, name.get(), key.shortcut, null)
                    .nameProperty().bind(name);
        });
        registered = true;
    }

    private boolean isSavable() {
        return mode.offersSave() && record.getState().isSavable();
    }
}
