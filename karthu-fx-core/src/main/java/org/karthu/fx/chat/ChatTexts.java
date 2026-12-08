package org.karthu.fx.chat;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Every text the chat's components show, each a property with an English default, so that a host translates the chat
 * in one place: {@code model.getTexts().setChooseConversationText("Unterhaltung wählen")}. The {@link ChatModel} holds
 * one, shared by its components; a change shows at once.
 *
 * <p>A text with a value holds {@code {0}}, and {@code {1}} where there is a second, which the component replaces
 * with the value, as the side bar does with its badge's text. The component formats the values itself, times in the
 * time zone of the reader's computer.
 *
 * @since 1.1.0-RC3
 */
public final class ChatTexts {

    private final StringProperty searchConversationsText =
            new SimpleStringProperty(this, "searchConversationsText", "Search conversations");
    private final StringProperty noConversationsFoundText =
            new SimpleStringProperty(this, "noConversationsFoundText", "No conversations found");
    private final StringProperty showMeOnlineText =
            new SimpleStringProperty(this, "showMeOnlineText", "Show me online");
    private final StringProperty unreadText =
            new SimpleStringProperty(this, "unreadText", "{0} unread");
    private final StringProperty chooseConversationText =
            new SimpleStringProperty(this, "chooseConversationText", "Choose a conversation");
    private final StringProperty loadingOlderText =
            new SimpleStringProperty(this, "loadingOlderText", "Loading older messages ...");
    private final StringProperty loadOlderFailedText =
            new SimpleStringProperty(this, "loadOlderFailedText", "Could not load older messages");
    private final StringProperty tryAgainText =
            new SimpleStringProperty(this, "tryAgainText", "Try again");
    private final StringProperty conversationStartText =
            new SimpleStringProperty(this, "conversationStartText", "This is the start of the conversation");
    private final StringProperty newMessagesText =
            new SimpleStringProperty(this, "newMessagesText", "New messages");
    private final StringProperty personTooltipText =
            new SimpleStringProperty(this, "personTooltipText", "{0}\nPerson name: {1}");
    private final StringProperty deletedText =
            new SimpleStringProperty(this, "deletedText", "Deleted at {0}");
    private final StringProperty unreadableText =
            new SimpleStringProperty(this, "unreadableText", "This device cannot read this message yet.");
    private final StringProperty notVerifiedText =
            new SimpleStringProperty(this, "notVerifiedText", "Not verified");
    private final StringProperty deleteMessageTooltipText =
            new SimpleStringProperty(this, "deleteMessageTooltipText", "Delete for everyone");
    private final StringProperty copyMessageText =
            new SimpleStringProperty(this, "copyMessageText", "Copy text");
    private final StringProperty deleteMessageText =
            new SimpleStringProperty(this, "deleteMessageText", "Delete");
    private final StringProperty keepMessageText =
            new SimpleStringProperty(this, "keepMessageText", "Cancel");
    private final StringProperty deleteMessageTitleText =
            new SimpleStringProperty(this, "deleteMessageTitleText", "Delete message");
    private final StringProperty deleteMessageQuestionText =
            new SimpleStringProperty(this, "deleteMessageQuestionText", "Delete this message for everyone?");
    private final StringProperty onlineText =
            new SimpleStringProperty(this, "onlineText", "Online");
    private final StringProperty offlineText =
            new SimpleStringProperty(this, "offlineText", "Offline");
    private final StringProperty onlyYouText =
            new SimpleStringProperty(this, "onlyYouText", "Only you");
    private final StringProperty moreMembersText =
            new SimpleStringProperty(this, "moreMembersText", "and {0} more");
    private final StringProperty textModeText =
            new SimpleStringProperty(this, "textModeText", "Text");
    private final StringProperty codeModeText =
            new SimpleStringProperty(this, "codeModeText", "Code");
    private final StringProperty codeLanguageText =
            new SimpleStringProperty(this, "codeLanguageText", "Language of the code");
    private final StringProperty textPromptText =
            new SimpleStringProperty(this, "textPromptText", "Write to {0}");
    private final StringProperty codePromptText =
            new SimpleStringProperty(this, "codePromptText", "Write {1} code for {0}");
    private final StringProperty sendHintText =
            new SimpleStringProperty(this, "sendHintText", "Enter sends, Shift+Enter makes a new line");
    private final StringProperty sendText =
            new SimpleStringProperty(this, "sendText", "Send");
    private final StringProperty sendingText =
            new SimpleStringProperty(this, "sendingText", "Sending ...");
    private final StringProperty notSentText =
            new SimpleStringProperty(this, "notSentText", "Not sent: {0}");
    private final StringProperty reconnectingText =
            new SimpleStringProperty(this, "reconnectingText", "Connection lost. Next try at {0}. {1}");
    private final StringProperty notConnectedText =
            new SimpleStringProperty(this, "notConnectedText", "Not connected.");
    private final StringProperty waitingForConfirmationText =
            new SimpleStringProperty(this, "waitingForConfirmationText",
                    "This device waits for the admin's confirmation.");
    private final StringProperty stoppedText =
            new SimpleStringProperty(this, "stoppedText", "The messages stopped coming: {0}");

    /**
     * Created by the {@link ChatModel}, which holds the texts of its components.
     */
    ChatTexts() {
    }

    // --- The list ----------------------------------------------------------------------------------------------------

    /**
     * The placeholder of the chat list's search field, <i>Search conversations</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchConversationsTextProperty() {
        return searchConversationsText;
    }

    /**
     * Returns the placeholder of the chat list's search field.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchConversationsText() {
        return searchConversationsText.get();
    }

    /**
     * Sets the placeholder of the chat list's search field.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchConversationsText(String text) {
        searchConversationsText.set(text);
    }

    /**
     * What the chat list shows while its search finds no room, <i>No conversations found</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noConversationsFoundTextProperty() {
        return noConversationsFoundText;
    }

    /**
     * Returns what the chat list shows while its search finds no room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoConversationsFoundText() {
        return noConversationsFoundText.get();
    }

    /**
     * Sets what the chat list shows while its search finds no room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoConversationsFoundText(String text) {
        noConversationsFoundText.set(text);
    }

    /**
     * The label of the reader's switch at the bottom of the chat list, which a screen reader names the switch by too,
     * <i>Show me online</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showMeOnlineTextProperty() {
        return showMeOnlineText;
    }

    /**
     * Returns the label of the reader's switch.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowMeOnlineText() {
        return showMeOnlineText.get();
    }

    /**
     * Sets the label of the reader's switch.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowMeOnlineText(String text) {
        showMeOnlineText.set(text);
    }

    /**
     * How a screen reader names a room's unread count in the chat list, after the room's title: by default
     * <i>{0} unread</i>, with {@code {0}} the count. A host may give it to the side bar tab of the list as the format
     * of the tab's badge too.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty unreadTextProperty() {
        return unreadText;
    }

    /**
     * Returns how a screen reader names a room's unread count.
     *
     * @return the text, {@code {0}} the count
     * @since 1.1.0-RC3
     */
    public String getUnreadText() {
        return unreadText.get();
    }

    /**
     * Sets how a screen reader names a room's unread count.
     *
     * @param text the text, {@code {0}} the count
     * @since 1.1.0-RC3
     */
    public void setUnreadText(String text) {
        unreadText.set(text);
    }

    // --- The view ----------------------------------------------------------------------------------------------------

    /**
     * What the chat view shows while no room is open, <i>Choose a conversation</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty chooseConversationTextProperty() {
        return chooseConversationText;
    }

    /**
     * Returns what the chat view shows while no room is open.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getChooseConversationText() {
        return chooseConversationText.get();
    }

    /**
     * Sets what the chat view shows while no room is open.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setChooseConversationText(String text) {
        chooseConversationText.set(text);
    }

    // --- Older messages and the unread line --------------------------------------------------------------------------

    /**
     * The row at the top of the list while the view loads older messages, <i>Loading older messages ...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty loadingOlderTextProperty() {
        return loadingOlderText;
    }

    /**
     * Returns the row at the top of the list while older messages load.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getLoadingOlderText() {
        return loadingOlderText.get();
    }

    /**
     * Sets the row at the top of the list while older messages load.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setLoadingOlderText(String text) {
        loadingOlderText.set(text);
    }

    /**
     * The row at the top of the list after older messages failed to load, <i>Could not load older messages</i> by
     * default, followed by the button {@linkplain #tryAgainTextProperty() Try again}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty loadOlderFailedTextProperty() {
        return loadOlderFailedText;
    }

    /**
     * Returns the row at the top of the list after older messages failed to load.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getLoadOlderFailedText() {
        return loadOlderFailedText.get();
    }

    /**
     * Sets the row at the top of the list after older messages failed to load.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setLoadOlderFailedText(String text) {
        loadOlderFailedText.set(text);
    }

    /**
     * The button that tries again what failed, such as loading older messages, <i>Try again</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty tryAgainTextProperty() {
        return tryAgainText;
    }

    /**
     * Returns the button that tries again what failed.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTryAgainText() {
        return tryAgainText.get();
    }

    /**
     * Sets the button that tries again what failed.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTryAgainText(String text) {
        tryAgainText.set(text);
    }

    /**
     * The row at the top of the list when no older messages exist than the loaded ones, <i>This is the start of the
     * conversation</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty conversationStartTextProperty() {
        return conversationStartText;
    }

    /**
     * Returns the row at the top of the list at the start of the conversation.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getConversationStartText() {
        return conversationStartText.get();
    }

    /**
     * Sets the row at the top of the list at the start of the conversation.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setConversationStartText(String text) {
        conversationStartText.set(text);
    }

    /**
     * The line above the first message the reader has not read when the room opened, <i>New messages</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newMessagesTextProperty() {
        return newMessagesText;
    }

    /**
     * Returns the line above the first unread message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewMessagesText() {
        return newMessagesText.get();
    }

    /**
     * Sets the line above the first unread message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewMessagesText(String text) {
        newMessagesText.set(text);
    }

    // --- The cards ---------------------------------------------------------------------------------------------------

    /**
     * The tooltip of an author's display name on a card: by default {@code {0}}, then on a second line <i>Person name:
     * {1}</i>, with {@code {0}} the person's full name and {@code {1}} the person's id, so that two people with similar
     * display names stay apart.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty personTooltipTextProperty() {
        return personTooltipText;
    }

    /**
     * Returns the tooltip of an author's display name.
     *
     * @return the text, {@code {0}} the full name and {@code {1}} the id
     * @since 1.1.0-RC3
     */
    public String getPersonTooltipText() {
        return personTooltipText.get();
    }

    /**
     * Sets the tooltip of an author's display name.
     *
     * @param text the text, {@code {0}} the full name and {@code {1}} the id
     * @since 1.1.0-RC3
     */
    public void setPersonTooltipText(String text) {
        personTooltipText.set(text);
    }

    /**
     * The placeholder of a deleted message, shown instead of its text, <i>Deleted at {0}</i> by default: {@code {0}}
     * the time of the deletion, such as <i>14:32</i>, or with its date for another day than today.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deletedTextProperty() {
        return deletedText;
    }

    /**
     * Returns the placeholder of a deleted message.
     *
     * @return the text, {@code {0}} the time of the deletion
     * @since 1.1.0-RC3
     */
    public String getDeletedText() {
        return deletedText.get();
    }

    /**
     * Sets the placeholder of a deleted message.
     *
     * @param text the text, {@code {0}} the time of the deletion
     * @since 1.1.0-RC3
     */
    public void setDeletedText(String text) {
        deletedText.set(text);
    }

    /**
     * The placeholder of a message the reader's device cannot read yet, shown instead of its text, <i>This device
     * cannot read this message yet.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty unreadableTextProperty() {
        return unreadableText;
    }

    /**
     * Returns the placeholder of a message the device cannot read.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getUnreadableText() {
        return unreadableText.get();
    }

    /**
     * Sets the placeholder of a message the device cannot read.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setUnreadableText(String text) {
        unreadableText.set(text);
    }

    /**
     * The mark beside the author's name of a message the reader's devices could not verify, <i>Not verified</i> by
     * default. Its tooltip is the message's verification note.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty notVerifiedTextProperty() {
        return notVerifiedText;
    }

    /**
     * Returns the mark of a message that is not verified.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNotVerifiedText() {
        return notVerifiedText.get();
    }

    /**
     * Sets the mark of a message that is not verified.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNotVerifiedText(String text) {
        notVerifiedText.set(text);
    }

    // --- Deleting and copying a message ------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the trash on the reader's own messages, <i>Delete for everyone</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteMessageTooltipTextProperty() {
        return deleteMessageTooltipText;
    }

    /**
     * Returns the tooltip and accessible text of the trash.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteMessageTooltipText() {
        return deleteMessageTooltipText.get();
    }

    /**
     * Sets the tooltip and accessible text of the trash.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDeleteMessageTooltipText(String text) {
        deleteMessageTooltipText.set(text);
    }

    /**
     * The entry of a card's context menu that copies the message's Markdown text, <i>Copy text</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copyMessageTextProperty() {
        return copyMessageText;
    }

    /**
     * Returns the entry that copies a message's text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopyMessageText() {
        return copyMessageText.get();
    }

    /**
     * Sets the entry that copies a message's text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopyMessageText(String text) {
        copyMessageText.set(text);
    }

    /**
     * The entry of a card's context menu that deletes the reader's own message, and the confirmation's button that
     * deletes it, <i>Delete</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteMessageTextProperty() {
        return deleteMessageText;
    }

    /**
     * Returns the entry and the button that delete a message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteMessageText() {
        return deleteMessageText.get();
    }

    /**
     * Sets the entry and the button that delete a message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDeleteMessageText(String text) {
        deleteMessageText.set(text);
    }

    /**
     * The confirmation's button that keeps the message, the default button, which Enter and Escape choose,
     * <i>Cancel</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty keepMessageTextProperty() {
        return keepMessageText;
    }

    /**
     * Returns the confirmation's button that keeps the message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getKeepMessageText() {
        return keepMessageText.get();
    }

    /**
     * Sets the confirmation's button that keeps the message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setKeepMessageText(String text) {
        keepMessageText.set(text);
    }

    /**
     * The title of the confirmation's window, <i>Delete message</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteMessageTitleTextProperty() {
        return deleteMessageTitleText;
    }

    /**
     * Returns the title of the confirmation's window.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteMessageTitleText() {
        return deleteMessageTitleText.get();
    }

    /**
     * Sets the title of the confirmation's window.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDeleteMessageTitleText(String text) {
        deleteMessageTitleText.set(text);
    }

    /**
     * The question of the confirmation before the reader's own message is deleted, <i>Delete this message for
     * everyone?</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteMessageQuestionTextProperty() {
        return deleteMessageQuestionText;
    }

    /**
     * Returns the question of the confirmation.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteMessageQuestionText() {
        return deleteMessageQuestionText.get();
    }

    /**
     * Sets the question of the confirmation.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDeleteMessageQuestionText(String text) {
        deleteMessageQuestionText.set(text);
    }

    // --- The header --------------------------------------------------------------------------------------------------

    /**
     * What the header of a direct conversation says while the other person is online, <i>Online</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty onlineTextProperty() {
        return onlineText;
    }

    /**
     * Returns what the header of a direct conversation says while the other person is online.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOnlineText() {
        return onlineText.get();
    }

    /**
     * Sets what the header of a direct conversation says while the other person is online.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOnlineText(String text) {
        onlineText.set(text);
    }

    /**
     * What the header of a direct conversation says while the other person is offline, <i>Offline</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty offlineTextProperty() {
        return offlineText;
    }

    /**
     * Returns what the header of a direct conversation says while the other person is offline.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOfflineText() {
        return offlineText.get();
    }

    /**
     * Sets what the header of a direct conversation says while the other person is offline.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOfflineText(String text) {
        offlineText.set(text);
    }

    /**
     * What the header of the personal conversation, and of a group without other members, says instead of members,
     * <i>Only you</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty onlyYouTextProperty() {
        return onlyYouText;
    }

    /**
     * Returns what the header of the personal conversation says.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOnlyYouText() {
        return onlyYouText.get();
    }

    /**
     * Sets what the header of the personal conversation says.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOnlyYouText(String text) {
        onlyYouText.set(text);
    }

    /**
     * The end of a group's members line when it names only the first members, <i>and {0} more</i> by default: {@code
     * {0}} the number of the members it leaves out. All names stand in the line's tooltip.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty moreMembersTextProperty() {
        return moreMembersText;
    }

    /**
     * Returns the end of a group's shortened members line.
     *
     * @return the text, {@code {0}} the number of the members left out
     * @since 1.1.0-RC3
     */
    public String getMoreMembersText() {
        return moreMembersText.get();
    }

    /**
     * Sets the end of a group's shortened members line.
     *
     * @param text the text, {@code {0}} the number of the members left out
     * @since 1.1.0-RC3
     */
    public void setMoreMembersText(String text) {
        moreMembersText.set(text);
    }

    // --- The input ---------------------------------------------------------------------------------------------------

    /**
     * The side of the input's switch that sends the text as Markdown, <i>Text</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty textModeTextProperty() {
        return textModeText;
    }

    /**
     * Returns the side of the input's switch that sends the text as Markdown.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTextModeText() {
        return textModeText.get();
    }

    /**
     * Sets the side of the input's switch that sends the text as Markdown.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTextModeText(String text) {
        textModeText.set(text);
    }

    /**
     * The side of the input's switch that sends the text as a code block, <i>Code</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty codeModeTextProperty() {
        return codeModeText;
    }

    /**
     * Returns the side of the input's switch that sends the text as a code block.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCodeModeText() {
        return codeModeText.get();
    }

    /**
     * Sets the side of the input's switch that sends the text as a code block.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCodeModeText(String text) {
        codeModeText.set(text);
    }

    /**
     * The tooltip and the accessible text of the input's choice of the code's language, <i>Language of the code</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty codeLanguageTextProperty() {
        return codeLanguageText;
    }

    /**
     * Returns the tooltip and the accessible text of the choice of the code's language.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCodeLanguageText() {
        return codeLanguageText.get();
    }

    /**
     * Sets the tooltip and the accessible text of the choice of the code's language.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCodeLanguageText(String text) {
        codeLanguageText.set(text);
    }

    /**
     * What the empty input says on <i>Text</i>, <i>Write to {0}</i> by default: {@code {0}} the open room's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty textPromptTextProperty() {
        return textPromptText;
    }

    /**
     * Returns what the empty input says on <i>Text</i>.
     *
     * @return the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public String getTextPromptText() {
        return textPromptText.get();
    }

    /**
     * Sets what the empty input says on <i>Text</i>.
     *
     * @param text the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public void setTextPromptText(String text) {
        textPromptText.set(text);
    }

    /**
     * What the empty input says on <i>Code</i>, <i>Write {1} code for {0}</i> by default: {@code {0}} the open room's
     * title, {@code {1}} the chosen language, such as <i>Java</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty codePromptTextProperty() {
        return codePromptText;
    }

    /**
     * Returns what the empty input says on <i>Code</i>.
     *
     * @return the text, {@code {0}} the room's title and {@code {1}} the language
     * @since 1.1.0-RC3
     */
    public String getCodePromptText() {
        return codePromptText.get();
    }

    /**
     * Sets what the empty input says on <i>Code</i>.
     *
     * @param text the text, {@code {0}} the room's title and {@code {1}} the language
     * @since 1.1.0-RC3
     */
    public void setCodePromptText(String text) {
        codePromptText.set(text);
    }

    /**
     * The hint beside the input's switch that tells its keys, <i>Enter sends, Shift+Enter makes a new line</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty sendHintTextProperty() {
        return sendHintText;
    }

    /**
     * Returns the hint that tells the input's keys.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSendHintText() {
        return sendHintText.get();
    }

    /**
     * Sets the hint that tells the input's keys.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSendHintText(String text) {
        sendHintText.set(text);
    }

    // --- Sending -----------------------------------------------------------------------------------------------------

    /**
     * The tooltip and the accessible text of the input's send button, <i>Send</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty sendTextProperty() {
        return sendText;
    }

    /**
     * Returns the tooltip and the accessible text of the send button.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSendText() {
        return sendText.get();
    }

    /**
     * Sets the tooltip and the accessible text of the send button.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSendText(String text) {
        sendText.set(text);
    }

    /**
     * What the line under the input says while the host sends the reader's text, <i>Sending ...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty sendingTextProperty() {
        return sendingText;
    }

    /**
     * Returns what the line under the input says while the host sends the reader's text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSendingText() {
        return sendingText.get();
    }

    /**
     * Sets what the line under the input says while the host sends the reader's text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSendingText(String text) {
        sendingText.set(text);
    }

    /**
     * What the line under the input says when the host could not send the reader's text, <i>Not sent: {0}</i> by
     * default: {@code {0}} the reason, the message of the exception the host's stage failed with. The text stays in
     * the input, and the line until the reader changes it.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty notSentTextProperty() {
        return notSentText;
    }

    /**
     * Returns what the line under the input says when the host could not send the reader's text.
     *
     * @return the text, {@code {0}} the reason
     * @since 1.1.0-RC3
     */
    public String getNotSentText() {
        return notSentText.get();
    }

    /**
     * Sets what the line under the input says when the host could not send the reader's text.
     *
     * @param text the text, {@code {0}} the reason
     * @since 1.1.0-RC3
     */
    public void setNotSentText(String text) {
        notSentText.set(text);
    }

    // --- The notices -------------------------------------------------------------------------------------------------

    /**
     * The notice above the input while the connection is lost and the host's backend tries again, <i>Connection lost.
     * Next try at {0}. {1}</i> by default: {@code {0}} the time of the next try, such as <i>14:32</i>, or with its date
     * for another day than today, and {@code {1}} the reason, nothing when there is none.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reconnectingTextProperty() {
        return reconnectingText;
    }

    /**
     * Returns the notice while the connection is lost.
     *
     * @return the text, {@code {0}} the time of the next try and {@code {1}} the reason
     * @since 1.1.0-RC3
     */
    public String getReconnectingText() {
        return reconnectingText.get();
    }

    /**
     * Sets the notice while the connection is lost.
     *
     * @param text the text, {@code {0}} the time of the next try and {@code {1}} the reason
     * @since 1.1.0-RC3
     */
    public void setReconnectingText(String text) {
        reconnectingText.set(text);
    }

    /**
     * The notice above the input while the device is not connected at all, <i>Not connected.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty notConnectedTextProperty() {
        return notConnectedText;
    }

    /**
     * Returns the notice while the device is not connected.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNotConnectedText() {
        return notConnectedText.get();
    }

    /**
     * Sets the notice while the device is not connected.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNotConnectedText(String text) {
        notConnectedText.set(text);
    }

    /**
     * The notice above the input while the device waits for the admin's confirmation, <i>This device waits for the
     * admin's confirmation.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty waitingForConfirmationTextProperty() {
        return waitingForConfirmationText;
    }

    /**
     * Returns the notice while the device waits for the admin's confirmation.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getWaitingForConfirmationText() {
        return waitingForConfirmationText.get();
    }

    /**
     * Sets the notice while the device waits for the admin's confirmation.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setWaitingForConfirmationText(String text) {
        waitingForConfirmationText.set(text);
    }

    /**
     * The notice above the input when the messages stopped coming, <i>The messages stopped coming: {0}</i> by
     * default: {@code {0}} the reason, nothing when there is none.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty stoppedTextProperty() {
        return stoppedText;
    }

    /**
     * Returns the notice when the messages stopped coming.
     *
     * @return the text, {@code {0}} the reason
     * @since 1.1.0-RC3
     */
    public String getStoppedText() {
        return stoppedText.get();
    }

    /**
     * Sets the notice when the messages stopped coming.
     *
     * @param text the text, {@code {0}} the reason
     * @since 1.1.0-RC3
     */
    public void setStoppedText(String text) {
        stoppedText.set(text);
    }
}
