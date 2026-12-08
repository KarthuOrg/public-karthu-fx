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
    private final StringProperty onlineText =
            new SimpleStringProperty(this, "onlineText", "Online");
    private final StringProperty offlineText =
            new SimpleStringProperty(this, "offlineText", "Offline");
    private final StringProperty onlyYouText =
            new SimpleStringProperty(this, "onlyYouText", "Only you");
    private final StringProperty moreMembersText =
            new SimpleStringProperty(this, "moreMembersText", "and {0} more");

    /**
     * Created by the {@link ChatModel}, which holds the texts of its components.
     */
    ChatTexts() {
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
}
