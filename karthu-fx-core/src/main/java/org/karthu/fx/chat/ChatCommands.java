package org.karthu.fx.chat;

import javafx.beans.property.StringProperty;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandContext;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * The commands of a chat view in an application's registry, in a context of the view's own node, so that their keys
 * hold while the focus is in the view and a command of the whole window on the same key holds elsewhere: <i>Search in
 * conversation</i> on Ctrl+F, which searches the files on the tab <i>Files</i>, the tabs <i>Chat</i> and <i>Files</i>
 * on Ctrl+Shift+1 and Ctrl+Shift+2, <i>Ring</i>, without a key, which rings the open room, and <i>Insert emoji</i> on
 * Ctrl+Shift+E, which opens the list of the emojis above the input's smiley. The keys the view handles itself follow
 * as fixed commands without an action, so that the window's list of keys shows them and finds a clash with them. Their
 * names and the contexts' follow the model's {@link ChatTexts}.
 */
final class ChatCommands {

    private final ChatView view;
    private final CommandRegistry registry;
    private final CommandGroup group;
    private final String idPrefix;
    private final ChatTexts texts;
    private final CommandContext context;
    /** The fixed commands of the keys the view handles itself. */
    private final Map<OwnKey, Command> ownKeys = new EnumMap<>(OwnKey.class);

    /**
     * Registers a view's commands. Every id is checked before the first is added, so a refused registration leaves the
     * registry as it was.
     */
    ChatCommands(ChatView view, CommandRegistry registry, CommandGroup group, String idPrefix) {
        checkArguments(registry, group, idPrefix);
        this.view = view;
        this.registry = registry;
        this.group = group;
        this.idPrefix = idPrefix;
        this.texts = view.texts();
        checkFree(registry, group, List.of(idPrefix, idPrefix + ".input", idPrefix + ".searchbar"),
                List.of(view, view.input(), view.conversationSearch().bar()),
                Stream.concat(Stream.of(".search", ".show.chat", ".show.files", ".ring", ".emoji"),
                        Arrays.stream(OwnKey.values()).map(OwnKey::idEnd)).map(idEnd -> idPrefix + idEnd).toList());
        context = registry.addContext(idPrefix, texts.getCommandContextText(), view);
        context.nameProperty().bind(texts.commandContextTextProperty());
        addSearchCommand();
        addTabCommands();
        addRingCommand();
        addEmojiCommand();
        addOwnKeys();
    }

    /**
     * Refuses a registration of a chat component's commands without a registry, a group or an id prefix, or with a
     * blank prefix.
     */
    static void checkArguments(CommandRegistry registry, CommandGroup group, String idPrefix) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(idPrefix, "idPrefix");
        if (idPrefix.isBlank()) {
            throw new IllegalArgumentException("the id prefix of a chat component's commands is blank");
        }
    }

    /**
     * Refuses a registration of a chat component's commands whose group is not the registry's, whose context ids or
     * command ids the registry has already, or one of whose nodes, such as the view's, its input's and its search
     * bar's, is a context's node already, before anything is added.
     */
    static void checkFree(CommandRegistry registry, CommandGroup group, List<String> contextIds, List<Node> nodes,
                          List<String> commandIds) {
        if (!registry.getGroups().contains(group)) {
            throw new IllegalArgumentException("the group " + group.getId() + " is not one of the registry's");
        }
        for (CommandContext taken : registry.getContexts()) {
            if (contextIds.contains(taken.getId())) {
                throw new IllegalArgumentException("the registry has a context with the id " + taken.getId()
                        + " already");
            }
            if (nodes.stream().anyMatch(node -> node == taken.getNode())) {
                throw new IllegalArgumentException("a node of the chat view is the context " + taken.getId()
                        + "'s node");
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

    /**
     * <i>Ring</i>, without a key, which rings the open room as its bell does, and is enabled while the bell would ring
     * the room: not while no room is open, nor while the reader's ring runs there and the bell reads <i>End ring</i>.
     */
    private void addRingCommand() {
        OutgoingRings rings = view.rings();
        Command ring = registry.addCommand(group, context, idPrefix + ".ring", texts.getRingText(), null,
                () -> rings.ring(view.getModel().getOpenRoom()));
        ring.nameProperty().bind(texts.ringTextProperty());
        ring.disabledProperty().bind(rings.ringableProperty().not());
    }

    /**
     * <i>Insert emoji</i> on Ctrl+Shift+E, which opens the list of the emojis above the smiley, and closes an open one,
     * as a click on the smiley does.
     */
    private void addEmojiCommand() {
        Command emoji = registry.addCommand(group, context, idPrefix + ".emoji", texts.getInsertEmojiCommandText(),
                Shortcut.of(KeyCode.E, Shortcut.Modifier.CTRL, Shortcut.Modifier.SHIFT),
                view.input()::toggleEmojiPicker);
        emoji.nameProperty().bind(texts.insertEmojiCommandTextProperty());
        emoji.disabledProperty().bind(view.input().emojiPickerOffered().not());
        view.input().nameEmojiKey(emoji);
    }

    /**
     * The keys the view handles itself, as fixed commands without an action: Enter, which sends, Shift+Enter, which
     * makes a new line, Escape, which takes every attached file back, Delete, which takes back the file whose tile has
     * the focus, and Ctrl+Shift+V, which pastes what Ctrl+V passes over, in a context of the input; Shift+F10, which
     * opens the context menu of the card with the keyboard focus, in the view's; Enter, Shift+Enter and Escape, which
     * go to the next older and the next newer hit and close the search, in a context of the search's bar. The view
     * handles them before the registry hears them.
     */
    private void addOwnKeys() {
        CommandContext input = registry.addContext(idPrefix + ".input", texts.getInputContextText(), view.input());
        input.nameProperty().bind(texts.inputContextTextProperty());
        addFixed(input, OwnKey.SEND, texts.sendTextProperty());
        addFixed(input, OwnKey.NEW_LINE, texts.newLineCommandTextProperty());
        addFixed(input, OwnKey.REMOVE_ALL_ATTACHED, texts.removeAllAttachedTextProperty());
        addFixed(input, OwnKey.REMOVE_ATTACHED, texts.removeAttachedTextProperty());
        addFixed(input, OwnKey.PASTE_OTHER, texts.pasteOtherCommandTextProperty());
        addFixed(context, OwnKey.CONTEXT_MENU, texts.contextMenuCommandTextProperty());
        CommandContext bar = registry.addContext(idPrefix + ".searchbar", texts.getSearchBarContextText(),
                view.conversationSearch().bar());
        bar.nameProperty().bind(texts.searchBarContextTextProperty());
        addFixed(bar, OwnKey.SEARCH_OLDER, texts.olderMatchTextProperty());
        addFixed(bar, OwnKey.SEARCH_NEWER, texts.newerMatchTextProperty());
        addFixed(bar, OwnKey.SEARCH_CLOSE, texts.closeSearchTextProperty());
    }

    /** Adds the fixed command without an action of a key the view handles itself, its name following a text. */
    private void addFixed(CommandContext in, OwnKey key, StringProperty name) {
        Command command = registry.addFixedCommand(group, in, idPrefix + key.idEnd(), name.get(), key.shortcut(),
                null);
        command.nameProperty().bind(name);
        ownKeys.put(key, command);
    }

    /** The fixed command of a key the view handles itself. */
    Command command(OwnKey key) {
        return ownKeys.get(key);
    }
}
