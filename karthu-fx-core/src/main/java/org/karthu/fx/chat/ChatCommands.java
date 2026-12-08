package org.karthu.fx.chat;

import javafx.scene.input.KeyCode;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.List;
import java.util.Objects;

/**
 * The commands of a chat view in an application's registry, in a context of the view's own node, so that their keys
 * hold while the focus is in the view and a command of the whole window on the same key holds elsewhere: <i>Search in
 * conversation</i> on Ctrl+F, which searches the files on the tab <i>Files</i>, and the tabs <i>Chat</i> and
 * <i>Files</i> on Ctrl+Shift+1 and Ctrl+Shift+2. Their names and the context's follow the model's {@link ChatTexts}.
 */
final class ChatCommands {

    private final ChatView view;
    private final CommandRegistry registry;
    private final CommandGroup group;
    private final String idPrefix;
    private final ChatTexts texts;
    private final CommandContext context;

    /**
     * Registers a view's commands. Every id is checked before the first is added, so a refused registration leaves the
     * registry as it was.
     */
    ChatCommands(ChatView view, CommandRegistry registry, CommandGroup group, String idPrefix) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(idPrefix, "idPrefix");
        if (idPrefix.isBlank()) {
            throw new IllegalArgumentException("the id prefix of a chat view's commands is blank");
        }
        this.view = view;
        this.registry = registry;
        this.group = group;
        this.idPrefix = idPrefix;
        this.texts = view.getModel().getTexts();
        checkFree(List.of(idPrefix + ".search", idPrefix + ".show.chat", idPrefix + ".show.files"));
        context = registry.addContext(idPrefix, texts.getCommandContextText(), view);
        context.nameProperty().bind(texts.commandContextTextProperty());
        addSearchCommand();
        addTabCommands();
    }

    /**
     * Refuses a registration whose group is not the registry's, whose context id or command ids the registry has
     * already, or whose view is a context's node already, before anything is added.
     */
    private void checkFree(List<String> commandIds) {
        if (!registry.getGroups().contains(group)) {
            throw new IllegalArgumentException("the group " + group.getId() + " is not one of the registry's");
        }
        for (CommandContext taken : registry.getContexts()) {
            if (taken.getId().equals(idPrefix)) {
                throw new IllegalArgumentException("the registry has a context with the id " + idPrefix + " already");
            }
            if (taken.getNode() == view) {
                throw new IllegalArgumentException("the chat view is the context " + taken.getId() + "'s node");
            }
        }
        for (Command command : registry.getCommands()) {
            if (commandIds.contains(command.getId())) {
                throw new IllegalArgumentException("the registry has a command with the id " + command.getId()
                        + " already");
            }
        }
    }

    /**
     * <i>Search in conversation</i> on Ctrl+F, disabled while no room is open. On the tab <i>Files</i> it puts the focus
     * into the search field of the files instead.
     */
    private void addSearchCommand() {
        Command search = registry.addCommand(group, context, idPrefix + ".search", texts.getSearchCommandText(),
                Shortcut.of(KeyCode.F, Shortcut.Modifier.CTRL), this::search);
        search.nameProperty().bind(texts.searchCommandTextProperty());
        search.disabledProperty().bind(view.getModel().openRoomProperty().isNull());
    }

    /** Searches the tab that is shown: the conversation, or the files. */
    private void search() {
        if (view.filesShown()) {
            view.focusFilesSearch();
        } else {
            view.conversationSearch().open();
        }
    }

    /**
     * The tabs <i>Chat</i> on Ctrl+Shift+1 and <i>Files</i> on Ctrl+Shift+2, each putting the focus into its tab, both
     * disabled while no room is open. The tabs' tooltips name their keys.
     */
    private void addTabCommands() {
        Command chat = registry.addCommand(group, context, idPrefix + ".show.chat", texts.getShowChatCommandText(),
                Shortcut.of(KeyCode.DIGIT1, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT), view::showChatTab);
        chat.nameProperty().bind(texts.showChatCommandTextProperty());
        chat.disabledProperty().bind(view.getModel().openRoomProperty().isNull());
        Command files = registry.addCommand(group, context, idPrefix + ".show.files", texts.getShowFilesCommandText(),
                Shortcut.of(KeyCode.DIGIT2, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT), view::showFilesTab);
        files.nameProperty().bind(texts.showFilesCommandTextProperty());
        files.disabledProperty().bind(view.getModel().openRoomProperty().isNull());
        view.tabs().nameKeys(chat, files);
    }
}
