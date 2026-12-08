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
}
