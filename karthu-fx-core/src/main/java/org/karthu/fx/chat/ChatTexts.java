package org.karthu.fx.chat;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Every text the chat's components show, each a property with an English default, so that a host translates the chat
 * in one place: {@code model.getTexts().setChooseConversationText("Unterhaltung wählen")}. The {@link ChatModel} holds
 * one, shared by its components; a change shows at once.
 *
 * <p>A text with a value holds {@code {0}}, and {@code {1}} where there is a second, which the component replaces
 * with the value, as the side bar does with its badge's text. The component formats the values itself, in the units
 * and patterns of these texts (sizes, speeds, durations, times), times in the time zone of the reader's computer. The
 * texts of the Markdown view in a message's card, its menu entries, the copy button of a code block, the tasks and
 * the images, are here too, and so are the clear button and the counter of the chat's search fields.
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
    private final StringProperty newFolderTooltipText =
            new SimpleStringProperty(this, "newFolderTooltipText", "New folder at the top level");
    private final StringProperty expandAllText =
            new SimpleStringProperty(this, "expandAllText", "Expand all");
    private final StringProperty collapseAllText =
            new SimpleStringProperty(this, "collapseAllText", "Collapse all");
    private final StringProperty moveToFolderText =
            new SimpleStringProperty(this, "moveToFolderText", "Move to folder");
    private final StringProperty newFolderText =
            new SimpleStringProperty(this, "newFolderText", "New folder...");
    private final StringProperty removeFromFolderText =
            new SimpleStringProperty(this, "removeFromFolderText", "Remove from folder");
    private final StringProperty moveFolderToText =
            new SimpleStringProperty(this, "moveFolderToText", "Move folder to");
    private final StringProperty topLevelText =
            new SimpleStringProperty(this, "topLevelText", "Top level");
    private final StringProperty renameFolderText =
            new SimpleStringProperty(this, "renameFolderText", "Rename...");
    private final StringProperty deleteFolderText =
            new SimpleStringProperty(this, "deleteFolderText", "Delete");
    private final StringProperty newFolderInsideText =
            new SimpleStringProperty(this, "newFolderInsideText", "New folder inside...");
    private final StringProperty newTopLevelFolderText =
            new SimpleStringProperty(this, "newTopLevelFolderText", "New folder at the top level...");
    private final StringProperty newFolderTitleText =
            new SimpleStringProperty(this, "newFolderTitleText", "New folder");
    private final StringProperty renameFolderTitleText =
            new SimpleStringProperty(this, "renameFolderTitleText", "Rename folder");
    private final StringProperty folderNameText =
            new SimpleStringProperty(this, "folderNameText", "Name of the folder");
    private final StringProperty folderOkText =
            new SimpleStringProperty(this, "folderOkText", "OK");
    private final StringProperty folderCancelText =
            new SimpleStringProperty(this, "folderCancelText", "Cancel");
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
    private final StringProperty searchCommandText =
            new SimpleStringProperty(this, "searchCommandText", "Search in conversation");
    private final StringProperty commandContextText =
            new SimpleStringProperty(this, "commandContextText", "Chat");
    private final StringProperty newLineCommandText = new SimpleStringProperty(this, "newLineCommandText", "New line");
    private final StringProperty pasteOtherCommandText =
            new SimpleStringProperty(this, "pasteOtherCommandText", "Paste the other content");
    private final StringProperty contextMenuCommandText =
            new SimpleStringProperty(this, "contextMenuCommandText", "Open context menu");
    private final StringProperty inputContextText = new SimpleStringProperty(this, "inputContextText", "Message input");
    private final StringProperty searchBarContextText =
            new SimpleStringProperty(this, "searchBarContextText", "Conversation search");
    private final StringProperty listContextText =
            new SimpleStringProperty(this, "listContextText", "Conversation list");
    private final StringProperty searchPromptText =
            new SimpleStringProperty(this, "searchPromptText", "Search in this conversation");
    private final StringProperty searchCountText =
            new SimpleStringProperty(this, "searchCountText", "{0} of {1}");
    private final StringProperty noMatchesText =
            new SimpleStringProperty(this, "noMatchesText", "No matches");
    private final StringProperty olderMatchText =
            new SimpleStringProperty(this, "olderMatchText", "Older match");
    private final StringProperty newerMatchText =
            new SimpleStringProperty(this, "newerMatchText", "Newer match");
    private final StringProperty searchOlderText =
            new SimpleStringProperty(this, "searchOlderText", "Search older messages");
    private final StringProperty searchingOlderText =
            new SimpleStringProperty(this, "searchingOlderText", "Searching older messages ...");
    private final StringProperty stopSearchText =
            new SimpleStringProperty(this, "stopSearchText", "Stop");
    private final StringProperty searchedToStartText =
            new SimpleStringProperty(this, "searchedToStartText", "Searched to the start of the conversation");
    private final StringProperty closeSearchText =
            new SimpleStringProperty(this, "closeSearchText", "Close the search");
    private final StringProperty personTooltipText =
            new SimpleStringProperty(this, "personTooltipText", "{0}\nPerson name: {1}");
    private final StringProperty deletedText =
            new SimpleStringProperty(this, "deletedText", "Deleted at {0}");
    private final StringProperty unreadableText =
            new SimpleStringProperty(this, "unreadableText", "This device cannot read this message yet.");
    private final StringProperty quoteDeletedText =
            new SimpleStringProperty(this, "quoteDeletedText", "Message deleted");
    private final StringProperty quoteOlderText =
            new SimpleStringProperty(this, "quoteOlderText", "Reply to an older message");
    private final StringProperty quoteNotFoundText =
            new SimpleStringProperty(this, "quoteNotFoundText", "Message not found");
    private final StringProperty quoteAccessibleText =
            new SimpleStringProperty(this, "quoteAccessibleText", "Reply to {0}: {1}");
    private final StringProperty notVerifiedText =
            new SimpleStringProperty(this, "notVerifiedText", "Not verified");
    private final StringProperty deleteMessageTooltipText =
            new SimpleStringProperty(this, "deleteMessageTooltipText", "Delete for everyone");
    private final StringProperty deleteAtOnceHintText =
            new SimpleStringProperty(this, "deleteAtOnceHintText", "Shift+click deletes without asking.");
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
    private final StringProperty typingOneText =
            new SimpleStringProperty(this, "typingOneText", "{0} is typing");
    private final StringProperty typingTwoText =
            new SimpleStringProperty(this, "typingTwoText", "{0} and {1} are typing");
    private final StringProperty typingThreeText =
            new SimpleStringProperty(this, "typingThreeText", "{0}, {1} and {2} are typing");
    private final StringProperty typingSeveralText =
            new SimpleStringProperty(this, "typingSeveralText", "Several people are typing");
    private final StringProperty heartText = new SimpleStringProperty(this, "heartText", "Heart");
    private final StringProperty thumbsUpText = new SimpleStringProperty(this, "thumbsUpText", "Thumbs up");
    private final StringProperty thumbsDownText = new SimpleStringProperty(this, "thumbsDownText", "Thumbs down");
    private final StringProperty reactionTooltipText =
            new SimpleStringProperty(this, "reactionTooltipText", "{0}: {1}");
    private final StringProperty reactionYouText = new SimpleStringProperty(this, "reactionYouText", "you");
    private final StringProperty reactionNamesText = new SimpleStringProperty(this, "reactionNamesText", "{0} and {1}");
    private final StringProperty reactionMoreText = new SimpleStringProperty(this, "reactionMoreText", "and {0} more");
    private final StringProperty reactionAccessibleText =
            new SimpleStringProperty(this, "reactionAccessibleText", "{0}, {1}: {2}");
    private final StringProperty reactionAddText =
            new SimpleStringProperty(this, "reactionAddText", "Click to add yours");
    private final StringProperty reactionTakeBackText =
            new SimpleStringProperty(this, "reactionTakeBackText", "Click to take yours back");
    private final StringProperty replyText = new SimpleStringProperty(this, "replyText", "Reply");
    private final StringProperty replyToText = new SimpleStringProperty(this, "replyToText", "Reply to {0}");
    private final StringProperty cancelReplyText =
            new SimpleStringProperty(this, "cancelReplyText", "Cancel reply");
    private final StringProperty importantText =
            new SimpleStringProperty(this, "importantText", "Important");
    private final StringProperty importantReadText =
            new SimpleStringProperty(this, "importantReadText", "Important · Read");
    private final StringProperty importantReadByText =
            new SimpleStringProperty(this, "importantReadByText", "Important · Read by {0} of {1}");
    private final StringProperty importantReadByNamesText =
            new SimpleStringProperty(this, "importantReadByNamesText", "Read by: {0}");
    private final StringProperty importantNotYetNamesText =
            new SimpleStringProperty(this, "importantNotYetNamesText", "Not yet: {0}");
    private final StringProperty importantYouText =
            new SimpleStringProperty(this, "importantYouText", "You");
    private final StringProperty markImportantText =
            new SimpleStringProperty(this, "markImportantText", "Mark as important");
    private final StringProperty removeImportantMarkText =
            new SimpleStringProperty(this, "removeImportantMarkText", "Remove important mark");
    private final StringProperty markImportantReadText =
            new SimpleStringProperty(this, "markImportantReadText", "Mark as read");
    private final StringProperty importantCountText =
            new SimpleStringProperty(this, "importantCountText", "{0} of {1}");
    private final StringProperty importantBarAccessibleText =
            new SimpleStringProperty(this, "importantBarAccessibleText", "Important message from {0} at {1}: {2}");
    private final StringProperty importantMessagesText =
            new SimpleStringProperty(this, "importantMessagesText", "Important messages");
    private final StringProperty ringText = new SimpleStringProperty(this, "ringText", "Ring");
    private final StringProperty endRingText = new SimpleStringProperty(this, "endRingText", "End ring");
    private final StringProperty ringLineText = new SimpleStringProperty(this, "ringLineText", "{0} rang");
    private final StringProperty ringLineYouText = new SimpleStringProperty(this, "ringLineYouText", "You rang");
    private final StringProperty ringLineAccessibleText =
            new SimpleStringProperty(this, "ringLineAccessibleText", "{0} at {1}");
    private final StringProperty ringQuoteText = new SimpleStringProperty(this, "ringQuoteText", "Ring");
    private final StringProperty ringAnswerComingText =
            new SimpleStringProperty(this, "ringAnswerComingText", "{0} is coming");
    private final StringProperty ringAnswerNotNowText =
            new SimpleStringProperty(this, "ringAnswerNotNowText", "{0}: not now");
    private final StringProperty ringAnswerYouComingText =
            new SimpleStringProperty(this, "ringAnswerYouComingText", "You are coming");
    private final StringProperty ringAnswerYouNotNowText =
            new SimpleStringProperty(this, "ringAnswerYouNotNowText", "You: not now");
    private final StringProperty ringBarText =
            new SimpleStringProperty(this, "ringBarText", "{0} is ringing");
    private final StringProperty ringBarGroupText =
            new SimpleStringProperty(this, "ringBarGroupText", "{0} is ringing in {1}");
    private final StringProperty ringBarOwnText =
            new SimpleStringProperty(this, "ringBarOwnText", "You are ringing from {0}");
    private final StringProperty ringBarOwnUnnamedText =
            new SimpleStringProperty(this, "ringBarOwnUnnamedText", "You are ringing from another device");
    private final StringProperty ringBarMissedText =
            new SimpleStringProperty(this, "ringBarMissedText", "Missed: {0} rang at {1}");
    private final StringProperty ringBarGoToChatText =
            new SimpleStringProperty(this, "ringBarGoToChatText", "Go to chat");
    private final StringProperty ringBarNotNowText =
            new SimpleStringProperty(this, "ringBarNotNowText", "Not now");
    private final StringProperty ringBarStopText =
            new SimpleStringProperty(this, "ringBarStopText", "Stop");
    private final StringProperty ringBarCloseText =
            new SimpleStringProperty(this, "ringBarCloseText", "Close");
    private final StringProperty ringBarAccessibleText =
            new SimpleStringProperty(this, "ringBarAccessibleText", "{0}, {1}");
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
            new SimpleStringProperty(this, "sendHintText", "{0} sends, {1} makes a new line");
    private final StringProperty inputUndoText = new SimpleStringProperty(this, "inputUndoText", "Undo");
    private final StringProperty inputRedoText = new SimpleStringProperty(this, "inputRedoText", "Redo");
    private final StringProperty inputCutText = new SimpleStringProperty(this, "inputCutText", "Cut");
    private final StringProperty inputCopyText = new SimpleStringProperty(this, "inputCopyText", "Copy");
    private final StringProperty inputPasteText = new SimpleStringProperty(this, "inputPasteText", "Paste");
    private final StringProperty inputDeleteText = new SimpleStringProperty(this, "inputDeleteText", "Delete");
    private final StringProperty inputSelectAllText =
            new SimpleStringProperty(this, "inputSelectAllText", "Select all");
    private final StringProperty sendText =
            new SimpleStringProperty(this, "sendText", "Send");
    private final StringProperty sendingText =
            new SimpleStringProperty(this, "sendingText", "Sending ...");
    private final StringProperty notSentText =
            new SimpleStringProperty(this, "notSentText", "Not sent: {0}");
    private final StringProperty emojiText = new SimpleStringProperty(this, "emojiText", "Emoji");
    private final StringProperty insertEmojiCommandText =
            new SimpleStringProperty(this, "insertEmojiCommandText", "Insert emoji");
    private final StringProperty emojiSearchPromptText =
            new SimpleStringProperty(this, "emojiSearchPromptText", "Search emojis");
    private final StringProperty noEmojiFoundText =
            new SimpleStringProperty(this, "noEmojiFoundText", "No emoji found");
    private final StringProperty attachFilesText =
            new SimpleStringProperty(this, "attachFilesText", "Attach files");
    private final StringProperty attachFilesTitleText =
            new SimpleStringProperty(this, "attachFilesTitleText", "Attach files for {0}");
    private final StringProperty fromThisComputerText =
            new SimpleStringProperty(this, "fromThisComputerText", "From this computer...");
    private final StringProperty dropFileText =
            new SimpleStringProperty(this, "dropFileText", "Drop to attach the file for {0}");
    private final StringProperty dropFilesText =
            new SimpleStringProperty(this, "dropFilesText", "Drop to attach {1} files for {0}");
    private final StringProperty moreFilesText =
            new SimpleStringProperty(this, "moreFilesText", "and {0} more");
    private final StringProperty foldersNotAttachedText =
            new SimpleStringProperty(this, "foldersNotAttachedText", "Folders are not attached: {0}");
    private final StringProperty onlyFilesText =
            new SimpleStringProperty(this, "onlyFilesText", "Only files can be sent.");
    private final StringProperty pastedImageText =
            new SimpleStringProperty(this, "pastedImageText", "Image {0}");
    private final StringProperty imageNotPastedText =
            new SimpleStringProperty(this, "imageNotPastedText", "The image could not be pasted.");
    private final StringProperty filesNotInSecretText =
            new SimpleStringProperty(this, "filesNotInSecretText", "Files cannot be sent as a secret.");
    private final StringProperty nothingToThisRoomText =
            new SimpleStringProperty(this, "nothingToThisRoomText", "Nothing can be sent to this room.");
    private final StringProperty attachedFileText =
            new SimpleStringProperty(this, "attachedFileText", "1 file to send");
    private final StringProperty attachedFilesText =
            new SimpleStringProperty(this, "attachedFilesText", "{0} files to send");
    private final StringProperty removeAttachedText =
            new SimpleStringProperty(this, "removeAttachedText", "Remove");
    private final StringProperty removeAllAttachedText =
            new SimpleStringProperty(this, "removeAllAttachedText", "Remove all");
    private final StringProperty fileDetailsText =
            new SimpleStringProperty(this, "fileDetailsText", "{0}, {1}");
    private final StringProperty transferWaitingText =
            new SimpleStringProperty(this, "transferWaitingText", "Waiting, place {0}");
    private final StringProperty transferMovingText =
            new SimpleStringProperty(this, "transferMovingText", "{0} of {1}, {2}, {3} left");
    private final StringProperty transferMovingWithoutTimeText =
            new SimpleStringProperty(this, "transferMovingWithoutTimeText", "{0} of {1}, {2}");
    private final StringProperty transferWaitingForConnectionText =
            new SimpleStringProperty(this, "transferWaitingForConnectionText",
                    "Waiting for the connection, next try at {0}");
    private final StringProperty uploadCancelledText =
            new SimpleStringProperty(this, "uploadCancelledText", "Not sent: cancelled. Nobody sees the file.");
    private final StringProperty uploadFailedText =
            new SimpleStringProperty(this, "uploadFailedText", "Not sent: {0}");
    private final StringProperty cancelTransferText =
            new SimpleStringProperty(this, "cancelTransferText", "Cancel");
    private final StringProperty retryTransferText =
            new SimpleStringProperty(this, "retryTransferText", "Try again");
    private final StringProperty dismissUploadText =
            new SimpleStringProperty(this, "dismissUploadText", "Close");
    private final StringProperty arrivingFileText =
            new SimpleStringProperty(this, "arrivingFileText", "Sends a file of {0}");
    private final StringProperty arrivingProgressText =
            new SimpleStringProperty(this, "arrivingProgressText", "{0} of {1} arrived");
    private final StringProperty fileGroupSendingText =
            new SimpleStringProperty(this, "fileGroupSendingText", "Sending {0} files");
    private final StringProperty fileGroupSentText =
            new SimpleStringProperty(this, "fileGroupSentText", "{0} files sent");
    private final StringProperty fileGroupPartlySentText =
            new SimpleStringProperty(this, "fileGroupPartlySentText", "{0} of {1} files sent");
    private final StringProperty fileGroupPartlyThereText =
            new SimpleStringProperty(this, "fileGroupPartlyThereText", "{0} of {1} files");
    private final StringProperty fileGroupText =
            new SimpleStringProperty(this, "fileGroupText", "{0} files");
    private final StringProperty fileGroupCounterText =
            new SimpleStringProperty(this, "fileGroupCounterText", "{0}/{1}");
    private final StringProperty fileGroupCurrentFileText =
            new SimpleStringProperty(this, "fileGroupCurrentFileText", "Now: {0} ({1})");
    private final StringProperty fileGroupShowAllText =
            new SimpleStringProperty(this, "fileGroupShowAllText", "Show all {0} files");
    private final StringProperty fileGroupShowFewerText =
            new SimpleStringProperty(this, "fileGroupShowFewerText", "Show fewer");
    private final StringProperty fileGroupCancelAllText =
            new SimpleStringProperty(this, "fileGroupCancelAllText", "Cancel all");
    private final StringProperty fileGroupRetryText =
            new SimpleStringProperty(this, "fileGroupRetryText", "Retry the files not sent");
    private final StringProperty fileGroupNotSentText =
            new SimpleStringProperty(this, "fileGroupNotSentText", "{0} not sent");
    private final StringProperty fileGroupSaveAllText =
            new SimpleStringProperty(this, "fileGroupSaveAllText", "Save all...");
    private final StringProperty fileGroupSaveAllTitleText =
            new SimpleStringProperty(this, "fileGroupSaveAllTitleText", "Save {0} files");
    private final StringProperty fileGroupShowAllFilesText =
            new SimpleStringProperty(this, "fileGroupShowAllFilesText", "Show all files");
    private final StringProperty fileGroupDeleteAllText =
            new SimpleStringProperty(this, "fileGroupDeleteAllText", "Delete all");
    private final StringProperty fileGroupDeleteAllTitleText =
            new SimpleStringProperty(this, "fileGroupDeleteAllTitleText", "Delete files");
    private final StringProperty fileGroupDeleteAllQuestionText =
            new SimpleStringProperty(this, "fileGroupDeleteAllQuestionText", "Delete these {0} files for everyone?");
    // Saving files and the chat settings
    private final StringProperty saveFileText =
            new SimpleStringProperty(this, "saveFileText", "Save");
    private final StringProperty saveFileTitleText =
            new SimpleStringProperty(this, "saveFileTitleText", "Save {0}");
    private final StringProperty savedToText =
            new SimpleStringProperty(this, "savedToText", "Saved to {0}");
    private final StringProperty saveFailedText =
            new SimpleStringProperty(this, "saveFailedText", "Not saved: {0}");
    private final StringProperty openFileText =
            new SimpleStringProperty(this, "openFileText", "Open");
    private final StringProperty showInFolderText =
            new SimpleStringProperty(this, "showInFolderText", "Show in folder");
    private final StringProperty chatTabText =
            new SimpleStringProperty(this, "chatTabText", "Chat");
    private final StringProperty filesTabText =
            new SimpleStringProperty(this, "filesTabText", "Files");
    private final StringProperty showChatCommandText =
            new SimpleStringProperty(this, "showChatCommandText", "Show Chat tab");
    private final StringProperty showFilesCommandText =
            new SimpleStringProperty(this, "showFilesCommandText", "Show Files tab");
    private final StringProperty searchFilesText =
            new SimpleStringProperty(this, "searchFilesText", "Search files");
    private final StringProperty shareFileText =
            new SimpleStringProperty(this, "shareFileText", "Share a file");
    private final StringProperty fileNameColumnText =
            new SimpleStringProperty(this, "fileNameColumnText", "Name");
    private final StringProperty fileSenderColumnText =
            new SimpleStringProperty(this, "fileSenderColumnText", "Sent by");
    private final StringProperty fileDateColumnText =
            new SimpleStringProperty(this, "fileDateColumnText", "Shared on");
    private final StringProperty fileSizeColumnText =
            new SimpleStringProperty(this, "fileSizeColumnText", "Size");
    private final StringProperty fileStateColumnText =
            new SimpleStringProperty(this, "fileStateColumnText", "State");
    private final StringProperty noFilesText =
            new SimpleStringProperty(this, "noFilesText", "No files in this conversation yet");
    private final StringProperty noFileFoundText =
            new SimpleStringProperty(this, "noFileFoundText", "No file matches the search");
    private final StringProperty storageText =
            new SimpleStringProperty(this, "storageText", "{0} of {1} used");
    private final StringProperty chatSettingsText =
            new SimpleStringProperty(this, "chatSettingsText", "Chat settings");
    private final StringProperty chatSettingsTitleText =
            new SimpleStringProperty(this, "chatSettingsTitleText", "Chat settings: {0}");
    private final StringProperty saveFilesText =
            new SimpleStringProperty(this, "saveFilesText", "Save files");
    private final StringProperty askEachTimeText =
            new SimpleStringProperty(this, "askEachTimeText", "Ask each time");
    private final StringProperty intoFolderText =
            new SimpleStringProperty(this, "intoFolderText", "Into this folder");
    private final StringProperty pingSoundText =
            new SimpleStringProperty(this, "pingSoundText", "Ping");
    private final StringProperty bellSoundText =
            new SimpleStringProperty(this, "bellSoundText", "Bell");
    private final StringProperty knockSoundText =
            new SimpleStringProperty(this, "knockSoundText", "Knock");
    private final StringProperty dropSoundText =
            new SimpleStringProperty(this, "dropSoundText", "Drop");
    private final StringProperty pingLongSoundText =
            new SimpleStringProperty(this, "pingLongSoundText", "Ping (long)");
    private final StringProperty bellLongSoundText =
            new SimpleStringProperty(this, "bellLongSoundText", "Bell (long)");
    private final StringProperty knockLongSoundText =
            new SimpleStringProperty(this, "knockLongSoundText", "Knock (long)");
    private final StringProperty dropLongSoundText =
            new SimpleStringProperty(this, "dropLongSoundText", "Drop (long)");
    private final StringProperty ringSoundText = new SimpleStringProperty(this, "ringSoundText", "Ring");
    private final StringProperty notificationSoundText =
            new SimpleStringProperty(this, "notificationSoundText", "Notification sound");
    private final StringProperty noSoundText =
            new SimpleStringProperty(this, "noSoundText", "No sound");
    private final StringProperty volumeText =
            new SimpleStringProperty(this, "volumeText", "Volume");
    private final StringProperty soundsOffText =
            new SimpleStringProperty(this, "soundsOffText", "Every sound is off at the moment.");
    private final StringProperty allSoundsOffText =
            new SimpleStringProperty(this, "allSoundsOffText", "All sounds off");
    private final StringProperty saveFolderPromptText =
            new SimpleStringProperty(this, "saveFolderPromptText", "Choose a folder");
    private final StringProperty browseFolderText =
            new SimpleStringProperty(this, "browseFolderText", "Browse\u2026 (Alt+Down)");
    private final StringProperty saveFolderTitleText =
            new SimpleStringProperty(this, "saveFolderTitleText", "Folder for the files of {0}");
    private final StringProperty applySettingsText =
            new SimpleStringProperty(this, "applySettingsText", "OK");
    private final StringProperty cancelSettingsText =
            new SimpleStringProperty(this, "cancelSettingsText", "Cancel");
    private final StringProperty closeSettingsText = new SimpleStringProperty(this, "closeSettingsText", "Close");
    private final StringProperty reconnectingText =
            new SimpleStringProperty(this, "reconnectingText", "Connection lost. Next try at {0}. {1}");
    private final StringProperty notConnectedText =
            new SimpleStringProperty(this, "notConnectedText", "Not connected.");
    private final StringProperty waitingForConfirmationText =
            new SimpleStringProperty(this, "waitingForConfirmationText",
                    "This device waits for the admin's confirmation.");
    private final StringProperty stoppedText =
            new SimpleStringProperty(this, "stoppedText", "The messages stopped coming: {0}");
    private final StringProperty accessibleSeparatorText =
            new SimpleStringProperty(this, "accessibleSeparatorText", ", ");
    private final StringProperty clearSearchText = new SimpleStringProperty(this, "clearSearchText", "Clear");
    private final StringProperty copyText = new SimpleStringProperty(this, "copyText", "Copy");
    private final StringProperty copyWithHeaderText =
            new SimpleStringProperty(this, "copyWithHeaderText", "Copy with header");
    private final StringProperty selectColumnText = new SimpleStringProperty(this, "selectColumnText", "Select column");
    private final StringProperty copyCodeText = new SimpleStringProperty(this, "copyCodeText", "Copy code");
    private final StringProperty taskOpenText = new SimpleStringProperty(this, "taskOpenText", "Open");
    private final StringProperty taskDoneText = new SimpleStringProperty(this, "taskDoneText", "Done");
    private final StringProperty imageMissingText =
            new SimpleStringProperty(this, "imageMissingText", "Image not found");
    private final StringProperty imageUnsupportedText =
            new SimpleStringProperty(this, "imageUnsupportedText", "Image format not supported");
    private final StringProperty imageTooLargeText =
            new SimpleStringProperty(this, "imageTooLargeText", "Image too large");
    private final StringProperty openImageText = new SimpleStringProperty(this, "openImageText", "Open image");
    private final StringProperty fitImageText = new SimpleStringProperty(this, "fitImageText", "Fit");
    private final StringProperty actualImageSizeText = new SimpleStringProperty(this, "actualImageSizeText", "100%");
    private final StringProperty copyImageText = new SimpleStringProperty(this, "copyImageText", "Copy image");
    private final StringProperty saveImageText = new SimpleStringProperty(this, "saveImageText", "Save as...");
    private final StringProperty bytesText = new SimpleStringProperty(this, "bytesText", "{0} B");
    private final StringProperty kilobytesText = new SimpleStringProperty(this, "kilobytesText", "{0} KB");
    private final StringProperty megabytesText = new SimpleStringProperty(this, "megabytesText", "{0} MB");
    private final StringProperty gigabytesText = new SimpleStringProperty(this, "gigabytesText", "{0} GB");
    private final StringProperty terabytesText = new SimpleStringProperty(this, "terabytesText", "{0} TB");
    private final StringProperty petabytesText = new SimpleStringProperty(this, "petabytesText", "{0} PB");
    private final StringProperty speedText = new SimpleStringProperty(this, "speedText", "{0}/s");
    private final StringProperty secondsText = new SimpleStringProperty(this, "secondsText", "{0} s");
    private final StringProperty minutesText = new SimpleStringProperty(this, "minutesText", "{0} min");
    private final StringProperty minutesSecondsText =
            new SimpleStringProperty(this, "minutesSecondsText", "{0} min {1} s");
    private final StringProperty hoursText = new SimpleStringProperty(this, "hoursText", "{0} h");
    private final StringProperty hoursMinutesText = new SimpleStringProperty(this, "hoursMinutesText", "{0} h {1} min");
    private final StringProperty timeFormatText = new SimpleStringProperty(this, "timeFormatText", "HH:mm");
    private final StringProperty dateTimeFormatText =
            new SimpleStringProperty(this, "dateTimeFormatText", "d MMM yyyy, HH:mm");
    private final StringProperty membersText = new SimpleStringProperty(this, "membersText", "Members");
    private final StringProperty roomActionsText = new SimpleStringProperty(this, "roomActionsText", "Room");
    private final StringProperty nameText = new SimpleStringProperty(this, "nameText", "Name");
    private final StringProperty choosePersonsText =
            new SimpleStringProperty(this, "choosePersonsText", "Choose the persons");
    private final StringProperty cancelActionText = new SimpleStringProperty(this, "cancelActionText", "Cancel");
    private final StringProperty newRoomTooltipText = new SimpleStringProperty(this, "newRoomTooltipText", "New room");
    private final StringProperty newRoomText = new SimpleStringProperty(this, "newRoomText", "New room...");
    private final StringProperty newRoomTitleText = new SimpleStringProperty(this, "newRoomTitleText", "New room");
    private final StringProperty invitePersonsText = new SimpleStringProperty(this, "invitePersonsText", "Invite");
    private final StringProperty createRoomText = new SimpleStringProperty(this, "createRoomText", "Create");
    private final StringProperty showSecretButtonText = new SimpleStringProperty(this, "showSecretButtonText", "Show");
    private final StringProperty hideSecretButtonText = new SimpleStringProperty(this, "hideSecretButtonText", "Hide");
    private final StringProperty hiddenSecretText =
            new SimpleStringProperty(this, "hiddenSecretText", "Secret, hidden");
    private final StringProperty hiddenLabelledSecretText =
            new SimpleStringProperty(this, "hiddenLabelledSecretText", "Secret {0}, hidden");
    private final StringProperty copySecretText = new SimpleStringProperty(this, "copySecretText", "Copy secret");
    private final StringProperty secretClearedInText =
            new SimpleStringProperty(this, "secretClearedInText", "Cleared in {0} s");
    private final StringProperty secretModeText = new SimpleStringProperty(this, "secretModeText", "Secret");
    private final StringProperty secretLabelPromptText =
            new SimpleStringProperty(this, "secretLabelPromptText", "Label (optional)");
    private final StringProperty secretPromptText =
            new SimpleStringProperty(this, "secretPromptText", "Write a secret for {0}");
    private final StringProperty showSecretEyeText =
            new SimpleStringProperty(this, "showSecretEyeText", "Show the secret");
    private final StringProperty hideSecretEyeText =
            new SimpleStringProperty(this, "hideSecretEyeText", "Hide the secret");
    private final StringProperty trimSecretText = new SimpleStringProperty(this, "trimSecretText", "Trim spaces");
    private final StringProperty trimSecretHintText =
            new SimpleStringProperty(this, "trimSecretHintText",
                    "Remove spaces and line breaks at the start and the end when sending");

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

    /**
     * What a screen reader hears between the parts of a row of the list, such as a room's title, <i>Online</i> and <i>3
     * unread</i>, or a folder's name and its unread sum: a comma and a space by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty accessibleSeparatorTextProperty() {
        return accessibleSeparatorText;
    }

    /**
     * Returns what a screen reader hears between the parts of a row.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getAccessibleSeparatorText() {
        return accessibleSeparatorText.get();
    }

    /**
     * Sets what a screen reader hears between the parts of a row.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setAccessibleSeparatorText(String text) {
        accessibleSeparatorText.set(text);
    }

    // --- The list's folders ------------------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the chat list's folder button, which makes a folder at the top level, <i>New
     * folder at the top level</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newFolderTooltipTextProperty() {
        return newFolderTooltipText;
    }

    /**
     * Returns the tooltip of the chat list's folder button.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewFolderTooltipText() {
        return newFolderTooltipText.get();
    }

    /**
     * Sets the tooltip of the chat list's folder button.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewFolderTooltipText(String text) {
        newFolderTooltipText.set(text);
    }

    /**
     * The tooltip and accessible text of the chat list's button that unfolds every folder, <i>Expand all</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty expandAllTextProperty() {
        return expandAllText;
    }

    /**
     * Returns the tooltip of the chat list's button that unfolds every folder.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getExpandAllText() {
        return expandAllText.get();
    }

    /**
     * Sets the tooltip of the chat list's button that unfolds every folder.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setExpandAllText(String text) {
        expandAllText.set(text);
    }

    /**
     * The tooltip and accessible text of the chat list's button that folds every folder, <i>Collapse all</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty collapseAllTextProperty() {
        return collapseAllText;
    }

    /**
     * Returns the tooltip of the chat list's button that folds every folder.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCollapseAllText() {
        return collapseAllText.get();
    }

    /**
     * Sets the tooltip of the chat list's button that folds every folder.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCollapseAllText(String text) {
        collapseAllText.set(text);
    }

    /**
     * The entry of a room's context menu in the chat list that lists the folders the room may move into, <i>Move to
     * folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty moveToFolderTextProperty() {
        return moveToFolderText;
    }

    /**
     * Returns the entry of a room's context menu that lists the folders.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getMoveToFolderText() {
        return moveToFolderText.get();
    }

    /**
     * Sets the entry of a room's context menu that lists the folders.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setMoveToFolderText(String text) {
        moveToFolderText.set(text);
    }

    /**
     * The entry of a room's context menu in the chat list that makes a folder at the top level and moves the room into
     * it, <i>New folder...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newFolderTextProperty() {
        return newFolderText;
    }

    /**
     * Returns the entry of a room's context menu that makes a folder for it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewFolderText() {
        return newFolderText.get();
    }

    /**
     * Sets the entry of a room's context menu that makes a folder for it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewFolderText(String text) {
        newFolderText.set(text);
    }

    /**
     * The entry of a room's context menu in the chat list that moves the room out of its folder to the top level,
     * <i>Remove from folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty removeFromFolderTextProperty() {
        return removeFromFolderText;
    }

    /**
     * Returns the entry of a room's context menu that moves it to the top level.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRemoveFromFolderText() {
        return removeFromFolderText.get();
    }

    /**
     * Sets the entry of a room's context menu that moves it to the top level.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRemoveFromFolderText(String text) {
        removeFromFolderText.set(text);
    }

    /**
     * The entry of a folder's context menu in the chat list that lists where the folder may move, <i>Move folder to</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty moveFolderToTextProperty() {
        return moveFolderToText;
    }

    /**
     * Returns the entry of a folder's context menu that lists where it may move.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getMoveFolderToText() {
        return moveFolderToText.get();
    }

    /**
     * Sets the entry of a folder's context menu that lists where it may move.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setMoveFolderToText(String text) {
        moveFolderToText.set(text);
    }

    /**
     * The entry of a folder's menu <i>Move folder to</i> in the chat list that moves the folder to the top level,
     * <i>Top level</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty topLevelTextProperty() {
        return topLevelText;
    }

    /**
     * Returns the entry that moves a folder to the top level.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTopLevelText() {
        return topLevelText.get();
    }

    /**
     * Sets the entry that moves a folder to the top level.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTopLevelText(String text) {
        topLevelText.set(text);
    }

    /**
     * The entry of a folder's context menu in the chat list that renames the folder, <i>Rename...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty renameFolderTextProperty() {
        return renameFolderText;
    }

    /**
     * Returns the entry of a folder's context menu that renames it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRenameFolderText() {
        return renameFolderText.get();
    }

    /**
     * Sets the entry of a folder's context menu that renames it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRenameFolderText(String text) {
        renameFolderText.set(text);
    }

    /**
     * The entry of a folder's context menu in the chat list that deletes the folder, handing what it holds to the
     * folder it lies in, <i>Delete</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteFolderTextProperty() {
        return deleteFolderText;
    }

    /**
     * Returns the entry of a folder's context menu that deletes it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteFolderText() {
        return deleteFolderText.get();
    }

    /**
     * Sets the entry of a folder's context menu that deletes it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDeleteFolderText(String text) {
        deleteFolderText.set(text);
    }

    /**
     * The entry of a folder's context menu in the chat list that makes a folder inside it, <i>New folder inside...</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newFolderInsideTextProperty() {
        return newFolderInsideText;
    }

    /**
     * Returns the entry of a folder's context menu that makes a folder inside it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewFolderInsideText() {
        return newFolderInsideText.get();
    }

    /**
     * Sets the entry of a folder's context menu that makes a folder inside it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewFolderInsideText(String text) {
        newFolderInsideText.set(text);
    }

    /**
     * The entry of a folder's context menu in the chat list that makes a folder at the top level, <i>New folder at the
     * top level...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newTopLevelFolderTextProperty() {
        return newTopLevelFolderText;
    }

    /**
     * Returns the entry of a folder's context menu that makes a folder at the top level.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewTopLevelFolderText() {
        return newTopLevelFolderText.get();
    }

    /**
     * Sets the entry of a folder's context menu that makes a folder at the top level.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewTopLevelFolderText(String text) {
        newTopLevelFolderText.set(text);
    }

    /**
     * The title of the chat list's dialog that asks for a new folder's name, <i>New folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newFolderTitleTextProperty() {
        return newFolderTitleText;
    }

    /**
     * Returns the title of the dialog that asks for a new folder's name.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewFolderTitleText() {
        return newFolderTitleText.get();
    }

    /**
     * Sets the title of the dialog that asks for a new folder's name.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewFolderTitleText(String text) {
        newFolderTitleText.set(text);
    }

    /**
     * The title of the chat list's dialog that asks for a folder's new name, <i>Rename folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty renameFolderTitleTextProperty() {
        return renameFolderTitleText;
    }

    /**
     * Returns the title of the dialog that asks for a folder's new name.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRenameFolderTitleText() {
        return renameFolderTitleText.get();
    }

    /**
     * Sets the title of the dialog that asks for a folder's new name.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRenameFolderTitleText(String text) {
        renameFolderTitleText.set(text);
    }

    /**
     * What the chat list's folder dialogs ask above the field for the name, <i>Name of the folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty folderNameTextProperty() {
        return folderNameText;
    }

    /**
     * Returns what the folder dialogs ask above the field for the name.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFolderNameText() {
        return folderNameText.get();
    }

    /**
     * Sets what the folder dialogs ask above the field for the name.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFolderNameText(String text) {
        folderNameText.set(text);
    }

    /**
     * The button of the chat list's folder dialogs that takes the name, <i>OK</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty folderOkTextProperty() {
        return folderOkText;
    }

    /**
     * Returns the button of the folder dialogs that takes the name.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFolderOkText() {
        return folderOkText.get();
    }

    /**
     * Sets the button of the folder dialogs that takes the name.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFolderOkText(String text) {
        folderOkText.set(text);
    }

    /**
     * The button of the chat list's folder dialogs that changes nothing, <i>Cancel</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty folderCancelTextProperty() {
        return folderCancelText;
    }

    /**
     * Returns the button of the folder dialogs that changes nothing.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFolderCancelText() {
        return folderCancelText.get();
    }

    /**
     * Sets the button of the folder dialogs that changes nothing.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFolderCancelText(String text) {
        folderCancelText.set(text);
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

    // --- The search --------------------------------------------------------------------------------------------------

    /**
     * The name of the view's command that opens the search in the conversation, <i>Search in conversation</i> by
     * default, as the window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchCommandTextProperty() {
        return searchCommandText;
    }

    /**
     * Returns the name of the command that opens the search.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchCommandText() {
        return searchCommandText.get();
    }

    /**
     * Sets the name of the command that opens the search.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchCommandText(String text) {
        searchCommandText.set(text);
    }

    /**
     * The name of the part of the window where the view's keys hold, the view itself, <i>Chat</i> by default, as the
     * window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty commandContextTextProperty() {
        return commandContextText;
    }

    /**
     * Returns the name of the part of the window where the view's keys hold.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCommandContextText() {
        return commandContextText.get();
    }

    /**
     * Sets the name of the part of the window where the view's keys hold.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCommandContextText(String text) {
        commandContextText.set(text);
    }

    /**
     * The name of the view's fixed command on Shift+Enter in the input, which makes a new line, <i>New line</i> by
     * default, as the window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newLineCommandTextProperty() {
        return newLineCommandText;
    }

    /**
     * Returns the name of the fixed command on Shift+Enter in the input.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewLineCommandText() {
        return newLineCommandText.get();
    }

    /**
     * Sets the name of the fixed command on Shift+Enter in the input.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewLineCommandText(String text) {
        newLineCommandText.set(text);
    }

    /**
     * The name of the view's fixed command on Ctrl+Shift+V in the input, which pastes what Ctrl+V passes over: the text
     * beside copied files, the paths a file manager adds, or the image beside a text, the picture an office program
     * adds, <i>Paste the other content</i> by default, as the window's list of keys shows it (see
     * {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty pasteOtherCommandTextProperty() {
        return pasteOtherCommandText;
    }

    /**
     * Returns the name of the fixed command on Ctrl+Shift+V in the input.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getPasteOtherCommandText() {
        return pasteOtherCommandText.get();
    }

    /**
     * Sets the name of the fixed command on Ctrl+Shift+V in the input.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setPasteOtherCommandText(String text) {
        pasteOtherCommandText.set(text);
    }

    /**
     * The name of the fixed command on Shift+F10 of the view and of the list, which opens the context menu of the card
     * or the row with the keyboard focus, <i>Open context menu</i> by default, as the window's list of keys shows it
     * (see {@link ChatView#registerCommands} and {@link ChatList#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty contextMenuCommandTextProperty() {
        return contextMenuCommandText;
    }

    /**
     * Returns the name of the fixed command on Shift+F10.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getContextMenuCommandText() {
        return contextMenuCommandText.get();
    }

    /**
     * Sets the name of the fixed command on Shift+F10.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setContextMenuCommandText(String text) {
        contextMenuCommandText.set(text);
    }

    /**
     * The name of the context of the view's fixed commands in the input, <i>Message input</i> by default, as the
     * window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputContextTextProperty() {
        return inputContextText;
    }

    /**
     * Returns the name of the input's context of commands.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputContextText() {
        return inputContextText.get();
    }

    /**
     * Sets the name of the input's context of commands.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputContextText(String text) {
        inputContextText.set(text);
    }

    /**
     * The name of the context of the view's fixed commands in the search's bar, <i>Conversation search</i> by default,
     * as the window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchBarContextTextProperty() {
        return searchBarContextText;
    }

    /**
     * Returns the name of the search bar's context of commands.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchBarContextText() {
        return searchBarContextText.get();
    }

    /**
     * Sets the name of the search bar's context of commands.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchBarContextText(String text) {
        searchBarContextText.set(text);
    }

    /**
     * The name of the context of the chat list's fixed command, <i>Conversation list</i> by default, as the window's
     * list of keys shows it (see {@link ChatList#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty listContextTextProperty() {
        return listContextText;
    }

    /**
     * Returns the name of the context of the list's fixed command.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getListContextText() {
        return listContextText.get();
    }

    /**
     * Sets the name of the context of the list's fixed command.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setListContextText(String text) {
        listContextText.set(text);
    }

    /**
     * The placeholder of the search field, <i>Search in this conversation</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchPromptTextProperty() {
        return searchPromptText;
    }

    /**
     * Returns the placeholder of the search field.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchPromptText() {
        return searchPromptText.get();
    }

    /**
     * Sets the placeholder of the search field.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchPromptText(String text) {
        searchPromptText.set(text);
    }

    /**
     * The counter of the searches, <i>{0} of {1}</i> by default: in the conversation's search {@code {0}} the number
     * of the current match, counted from the newest, {@code {1}} the number of matches in the loaded messages; in the
     * list's search and the search of the tab <i>Files</i> {@code {0}} the rows that match, {@code {1}} all rows.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchCountTextProperty() {
        return searchCountText;
    }

    /**
     * Returns the counter of the searches.
     *
     * @return the text, {@code {0}} the current match or the matching rows, {@code {1}} the number of matches or all
     *         rows
     * @since 1.1.0-RC3
     */
    public String getSearchCountText() {
        return searchCountText.get();
    }

    /**
     * Sets the counter of the searches.
     *
     * @param text the text, {@code {0}} the current match or the matching rows, {@code {1}} the number of matches or
     *             all rows
     * @since 1.1.0-RC3
     */
    public void setSearchCountText(String text) {
        searchCountText.set(text);
    }

    /**
     * The tooltip and accessible text of the clear button in the list's search, the conversation's search and the
     * search of the tab <i>Files</i>, <i>Clear</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty clearSearchTextProperty() {
        return clearSearchText;
    }

    /**
     * Returns the tooltip of a search field's clear button.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getClearSearchText() {
        return clearSearchText.get();
    }

    /**
     * Sets the tooltip of a search field's clear button.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setClearSearchText(String text) {
        clearSearchText.set(text);
    }

    /**
     * The counter of a search that finds nothing in the loaded messages, <i>No matches</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noMatchesTextProperty() {
        return noMatchesText;
    }

    /**
     * Returns the counter of a search that finds nothing.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoMatchesText() {
        return noMatchesText.get();
    }

    /**
     * Sets the counter of a search that finds nothing.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoMatchesText(String text) {
        noMatchesText.set(text);
    }

    /**
     * What goes to the next older match in the search, <i>Older match</i> by default: the name of the view's fixed
     * command on Enter in the search's bar, as the window's list of keys shows it (see
     * {@link ChatView#registerCommands}), and the tooltip and accessible text of the search's arrow, with the key
     * added as that list shows it, <i>Older match (&crarr;)</i>. The view adds the key itself, so the text names
     * none.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty olderMatchTextProperty() {
        return olderMatchText;
    }

    /**
     * Returns what goes to the next older match in the search.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOlderMatchText() {
        return olderMatchText.get();
    }

    /**
     * Sets what goes to the next older match in the search.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOlderMatchText(String text) {
        olderMatchText.set(text);
    }

    /**
     * What goes to the next newer match in the search, <i>Newer match</i> by default: the name of the view's fixed
     * command on Shift+Enter in the search's bar, as the window's list of keys shows it (see
     * {@link ChatView#registerCommands}), and the tooltip and accessible text of the search's arrow, with the key
     * added as that list shows it, <i>Newer match (Shift+&crarr;)</i>. The view adds the key itself, so the text
     * names none.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newerMatchTextProperty() {
        return newerMatchText;
    }

    /**
     * Returns what goes to the next newer match in the search.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewerMatchText() {
        return newerMatchText.get();
    }

    /**
     * Sets what goes to the next newer match in the search.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewerMatchText(String text) {
        newerMatchText.set(text);
    }

    /**
     * The button that searches on in older messages, loading them page by page, <i>Search older messages</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchOlderTextProperty() {
        return searchOlderText;
    }

    /**
     * Returns the button that searches on in older messages.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchOlderText() {
        return searchOlderText.get();
    }

    /**
     * Sets the button that searches on in older messages.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchOlderText(String text) {
        searchOlderText.set(text);
    }

    /**
     * The line beside the search field while it searches on in older messages, <i>Searching older messages ...</i> by
     * default, followed by the button {@linkplain #stopSearchTextProperty() Stop}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchingOlderTextProperty() {
        return searchingOlderText;
    }

    /**
     * Returns the line while the search searches older messages.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchingOlderText() {
        return searchingOlderText.get();
    }

    /**
     * Sets the line while the search searches older messages.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchingOlderText(String text) {
        searchingOlderText.set(text);
    }

    /**
     * The button that stops searching older messages, <i>Stop</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty stopSearchTextProperty() {
        return stopSearchText;
    }

    /**
     * Returns the button that stops searching older messages.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getStopSearchText() {
        return stopSearchText.get();
    }

    /**
     * Sets the button that stops searching older messages.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setStopSearchText(String text) {
        stopSearchText.set(text);
    }

    /**
     * The line beside the search field when searching older messages reached the start of the conversation without a
     * new match, <i>Searched to the start of the conversation</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchedToStartTextProperty() {
        return searchedToStartText;
    }

    /**
     * Returns the line when searching older messages reached the start.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchedToStartText() {
        return searchedToStartText.get();
    }

    /**
     * Sets the line when searching older messages reached the start.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchedToStartText(String text) {
        searchedToStartText.set(text);
    }

    /**
     * The tooltip and accessible text of the button that closes the search, and the name of the view's fixed command
     * on Escape in the search's bar (see {@link ChatView#registerCommands}), <i>Close the search</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty closeSearchTextProperty() {
        return closeSearchText;
    }

    /**
     * Returns the tooltip of the button that closes the search.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCloseSearchText() {
        return closeSearchText.get();
    }

    /**
     * Sets the tooltip of the button that closes the search.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCloseSearchText(String text) {
        closeSearchText.set(text);
    }

    // --- The cards ---------------------------------------------------------------------------------------------------

    /**
     * The tooltip of a person's display name on a card and in the tab <i>Files</i>: by default {@code {0}}, then on a
     * second line <i>Person name: {1}</i>, with {@code {0}} the person's display name and {@code {1}} the person's id,
     * so that two people of the same display name stay apart. For a person without a display name, a line that would
     * hold nothing but it is left out.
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
     * @return the text, {@code {0}} the display name and {@code {1}} the id
     * @since 1.1.0-RC3
     */
    public String getPersonTooltipText() {
        return personTooltipText.get();
    }

    /**
     * Sets the tooltip of an author's display name.
     *
     * @param text the text, {@code {0}} the display name and {@code {1}} the id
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

    // --- Quotes ------------------------------------------------------------------------------------------------------

    /**
     * What the quote at the top of a reply's bubble says of an original that is deleted, <i>Message deleted</i> by
     * default, under the original's author.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty quoteDeletedTextProperty() {
        return quoteDeletedText;
    }

    /**
     * Returns what a reply's quote says of a deleted original.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getQuoteDeletedText() {
        return quoteDeletedText.get();
    }

    /**
     * Sets what a reply's quote says of a deleted original.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setQuoteDeletedText(String text) {
        quoteDeletedText.set(text);
    }

    /**
     * What the quote at the top of a reply's bubble says while the view has no original, neither among the room's
     * loaded messages nor from the host, and the room has older messages, <i>Reply to an older message</i> by default,
     * without a name.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty quoteOlderTextProperty() {
        return quoteOlderText;
    }

    /**
     * Returns what a reply's quote says without its original.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getQuoteOlderText() {
        return quoteOlderText.get();
    }

    /**
     * Sets what a reply's quote says without its original.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setQuoteOlderText(String text) {
        quoteOlderText.set(text);
    }

    /**
     * What the quote at the top of a reply's bubble says when the view has no original, neither among the room's
     * loaded messages nor from the host, and the room has nothing older to load it from, <i>Message not found</i> by
     * default, without a name. The view decides it by the room's state, not the model: a room loaded to its start
     * says it at once, and a quote turns to it when the room's first page arrives, by a jump to the original or by the
     * reader's own scrolling.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty quoteNotFoundTextProperty() {
        return quoteNotFoundText;
    }

    /**
     * Returns what a reply's quote says when its original is not found.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getQuoteNotFoundText() {
        return quoteNotFoundText.get();
    }

    /**
     * Sets what a reply's quote says when its original is not found.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setQuoteNotFoundText(String text) {
        quoteNotFoundText.set(text);
    }

    /**
     * What a screen reader hears for the quote at the top of a reply's bubble, and for the reply bar above the input
     * while the reader writes a reply, <i>Reply to {0}: {1}</i> by default: {@code {0}} the original's author,
     * {@code {1}} what the quote or the bar shows of the original, as in <i>Reply to Anna: Does anyone know whether
     * they need a packed lunch?</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty quoteAccessibleTextProperty() {
        return quoteAccessibleText;
    }

    /**
     * Returns what a screen reader hears for a reply's quote and the reply bar.
     *
     * @return the text, {@code {0}} the original's author, {@code {1}} what the quote shows of the original
     * @since 1.1.0-RC3
     */
    public String getQuoteAccessibleText() {
        return quoteAccessibleText.get();
    }

    /**
     * Sets what a screen reader hears for a reply's quote and the reply bar.
     *
     * @param text the text, {@code {0}} the original's author, {@code {1}} what the quote shows of the original
     * @since 1.1.0-RC3
     */
    public void setQuoteAccessibleText(String text) {
        quoteAccessibleText.set(text);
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

    // --- A message's text --------------------------------------------------------------------------------------------

    /**
     * The entry of a message's context menu that copies the selected part of its text, or of a table in it the selected
     * cells, <i>Copy</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copyTextProperty() {
        return copyText;
    }

    /**
     * Returns the entry <i>Copy</i> of a message's context menu.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopyText() {
        return copyText.get();
    }

    /**
     * Sets the entry <i>Copy</i> of a message's context menu.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopyText(String text) {
        copyText.set(text);
    }

    /**
     * The entry of the context menu of a table in a message's text that copies the selected cells with a first line of
     * the columns' titles, <i>Copy with header</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copyWithHeaderTextProperty() {
        return copyWithHeaderText;
    }

    /**
     * Returns the entry <i>Copy with header</i> of a table's context menu.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopyWithHeaderText() {
        return copyWithHeaderText.get();
    }

    /**
     * Sets the entry <i>Copy with header</i> of a table's context menu.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopyWithHeaderText(String text) {
        copyWithHeaderText.set(text);
    }

    /**
     * The entry of the context menu of a table in a message's text that selects the column the menu was opened on,
     * <i>Select column</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty selectColumnTextProperty() {
        return selectColumnText;
    }

    /**
     * Returns the entry <i>Select column</i> of a table's context menu.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSelectColumnText() {
        return selectColumnText.get();
    }

    /**
     * Sets the entry <i>Select column</i> of a table's context menu.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSelectColumnText(String text) {
        selectColumnText.set(text);
    }

    /**
     * The tooltip and accessible text of the copy button of a code block in a message's text, <i>Copy code</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copyCodeTextProperty() {
        return copyCodeText;
    }

    /**
     * Returns the tooltip of a code block's copy button.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopyCodeText() {
        return copyCodeText.get();
    }

    /**
     * Sets the tooltip of a code block's copy button.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopyCodeText(String text) {
        copyCodeText.set(text);
    }

    /**
     * How the check box of an open task in a message's text names its state, as its tooltip and accessible text,
     * <i>Open</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty taskOpenTextProperty() {
        return taskOpenText;
    }

    /**
     * Returns how an open task names its state.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTaskOpenText() {
        return taskOpenText.get();
    }

    /**
     * Sets how an open task names its state.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTaskOpenText(String text) {
        taskOpenText.set(text);
    }

    /**
     * How the check box of a done task in a message's text names its state, as its tooltip and accessible text,
     * <i>Done</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty taskDoneTextProperty() {
        return taskDoneText;
    }

    /**
     * Returns how a done task names its state.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTaskDoneText() {
        return taskDoneText.get();
    }

    /**
     * Sets how a done task names its state.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTaskDoneText(String text) {
        taskDoneText.set(text);
    }

    /**
     * The note of the box of an image in a message's text that is not found, and of its window, <i>Image not found</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty imageMissingTextProperty() {
        return imageMissingText;
    }

    /**
     * Returns the note of an image that is not found.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImageMissingText() {
        return imageMissingText.get();
    }

    /**
     * Sets the note of an image that is not found.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImageMissingText(String text) {
        imageMissingText.set(text);
    }

    /**
     * The note of the box of an image in a message's text that the view cannot decode, and of its window, <i>Image
     * format not supported</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty imageUnsupportedTextProperty() {
        return imageUnsupportedText;
    }

    /**
     * Returns the note of an image the view cannot decode.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImageUnsupportedText() {
        return imageUnsupportedText.get();
    }

    /**
     * Sets the note of an image the view cannot decode.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImageUnsupportedText(String text) {
        imageUnsupportedText.set(text);
    }

    /**
     * The note of the box of an image in a message's text above the size limit, and of its window, <i>Image too
     * large</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty imageTooLargeTextProperty() {
        return imageTooLargeText;
    }

    /**
     * Returns the note of an image above the size limit.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImageTooLargeText() {
        return imageTooLargeText.get();
    }

    /**
     * Sets the note of an image above the size limit.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImageTooLargeText(String text) {
        imageTooLargeText.set(text);
    }

    /**
     * The tooltip and accessible text of the open button of an image in a message's text and the entry of its context
     * menu, which open the image at full size in a window, <i>Open image</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty openImageTextProperty() {
        return openImageText;
    }

    /**
     * Returns the text that opens an image in its window.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOpenImageText() {
        return openImageText.get();
    }

    /**
     * Sets the text that opens an image in its window.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOpenImageText(String text) {
        openImageText.set(text);
    }

    /**
     * The button of the window of an image in a message's text that fits the image into the window, <i>Fit</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fitImageTextProperty() {
        return fitImageText;
    }

    /**
     * Returns the button of the image window that fits the image.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFitImageText() {
        return fitImageText.get();
    }

    /**
     * Sets the button of the image window that fits the image.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFitImageText(String text) {
        fitImageText.set(text);
    }

    /**
     * The button of the window of an image in a message's text that shows the image at its actual size, <i>100%</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty actualImageSizeTextProperty() {
        return actualImageSizeText;
    }

    /**
     * Returns the button of the image window that shows the actual size.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getActualImageSizeText() {
        return actualImageSizeText.get();
    }

    /**
     * Sets the button of the image window that shows the actual size.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setActualImageSizeText(String text) {
        actualImageSizeText.set(text);
    }

    /**
     * The button of the window of an image in a message's text that copies the image, <i>Copy image</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copyImageTextProperty() {
        return copyImageText;
    }

    /**
     * Returns the button of the image window that copies the image.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopyImageText() {
        return copyImageText.get();
    }

    /**
     * Sets the button of the image window that copies the image.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopyImageText(String text) {
        copyImageText.set(text);
    }

    /**
     * The button of the window of an image in a message's text that saves the image to a file, also the title of the
     * file chooser and of the dialog of an error, <i>Save as...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveImageTextProperty() {
        return saveImageText;
    }

    /**
     * Returns the button of the image window that saves the image.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSaveImageText() {
        return saveImageText.get();
    }

    /**
     * Sets the button of the image window that saves the image.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSaveImageText(String text) {
        saveImageText.set(text);
    }

    // --- Deleting and copying a message ------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the trash on the reader's own messages, <i>Delete for everyone</i> by
     * default. The tooltip adds the {@linkplain #deleteAtOnceHintTextProperty() hint about the Shift click} below.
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
     * The second line of the trash's tooltip, which tells the reader that Shift and a click on the trash deletes at
     * once, without the question: <i>Shift+click deletes without asking.</i> by default. Empty leaves the tooltip its
     * first line. The trash's accessible text is its tooltip text alone, without this line.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty deleteAtOnceHintTextProperty() {
        return deleteAtOnceHintText;
    }

    /**
     * Returns the second line of the trash's tooltip, about the Shift click.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDeleteAtOnceHintText() {
        return deleteAtOnceHintText.get();
    }

    /**
     * Sets the second line of the trash's tooltip, about the Shift click.
     *
     * @param text the text, empty for none
     * @since 1.1.0-RC3
     */
    public void setDeleteAtOnceHintText(String text) {
        deleteAtOnceHintText.set(text);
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

    // --- Who is typing -----------------------------------------------------------------------------------------------

    /**
     * What the bubble at the end of a group's conversation says while one person writes, <i>{0} is typing</i> by
     * default: {@code {0}} the writer's display name.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty typingOneTextProperty() {
        return typingOneText;
    }

    /**
     * Returns what the bubble says while one person writes.
     *
     * @return the text, {@code {0}} the writer's display name
     * @since 1.1.0-RC3
     */
    public String getTypingOneText() {
        return typingOneText.get();
    }

    /**
     * Sets what the bubble says while one person writes.
     *
     * @param text the text, {@code {0}} the writer's display name
     * @since 1.1.0-RC3
     */
    public void setTypingOneText(String text) {
        typingOneText.set(text);
    }

    /**
     * What the bubble at the end of a group's conversation says while two people write, <i>{0} and {1} are typing</i>
     * by default: {@code {0}} and {@code {1}} the writers' display names, in the order of the room's list.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty typingTwoTextProperty() {
        return typingTwoText;
    }

    /**
     * Returns what the bubble says while two people write.
     *
     * @return the text, {@code {0}} and {@code {1}} the writers' display names
     * @since 1.1.0-RC3
     */
    public String getTypingTwoText() {
        return typingTwoText.get();
    }

    /**
     * Sets what the bubble says while two people write.
     *
     * @param text the text, {@code {0}} and {@code {1}} the writers' display names
     * @since 1.1.0-RC3
     */
    public void setTypingTwoText(String text) {
        typingTwoText.set(text);
    }

    /**
     * What the bubble at the end of a group's conversation says while three people write, <i>{0}, {1} and {2} are
     * typing</i> by default: {@code {0}}, {@code {1}} and {@code {2}} the writers' display names, in the order of the
     * room's list.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty typingThreeTextProperty() {
        return typingThreeText;
    }

    /**
     * Returns what the bubble says while three people write.
     *
     * @return the text, {@code {0}} to {@code {2}} the writers' display names
     * @since 1.1.0-RC3
     */
    public String getTypingThreeText() {
        return typingThreeText.get();
    }

    /**
     * Sets what the bubble says while three people write.
     *
     * @param text the text, {@code {0}} to {@code {2}} the writers' display names
     * @since 1.1.0-RC3
     */
    public void setTypingThreeText(String text) {
        typingThreeText.set(text);
    }

    /**
     * What the bubble at the end of a group's conversation says while four or more people write, <i>Several people are
     * typing</i> by default, without names: the avatars of the first three show who.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty typingSeveralTextProperty() {
        return typingSeveralText;
    }

    /**
     * Returns what the bubble says while four or more people write.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTypingSeveralText() {
        return typingSeveralText.get();
    }

    /**
     * Sets what the bubble says while four or more people write.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTypingSeveralText(String text) {
        typingSeveralText.set(text);
    }

    // --- Reactions ---------------------------------------------------------------------------------------------------

    /**
     * The name of the reaction {@link ChatReaction#HEART}, <i>Heart</i> by default, in the tooltip and the accessible
     * text of its chip and of its button in the bar beside the bubble, and as its entry in the context menus.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty heartTextProperty() {
        return heartText;
    }

    /**
     * Returns the name of the reaction heart.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getHeartText() {
        return heartText.get();
    }

    /**
     * Sets the name of the reaction heart.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setHeartText(String text) {
        heartText.set(text);
    }

    /**
     * The name of the reaction {@link ChatReaction#THUMBS_UP}, <i>Thumbs up</i> by default, in the tooltip and the
     * accessible text of its chip and of its button in the bar beside the bubble, and as its entry in the context
     * menus.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty thumbsUpTextProperty() {
        return thumbsUpText;
    }

    /**
     * Returns the name of the reaction thumbs up.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getThumbsUpText() {
        return thumbsUpText.get();
    }

    /**
     * Sets the name of the reaction thumbs up.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setThumbsUpText(String text) {
        thumbsUpText.set(text);
    }

    /**
     * The name of the reaction {@link ChatReaction#THUMBS_DOWN}, <i>Thumbs down</i> by default, in the tooltip and the
     * accessible text of its chip and of its button in the bar beside the bubble, and as its entry in the context
     * menus.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty thumbsDownTextProperty() {
        return thumbsDownText;
    }

    /**
     * Returns the name of the reaction thumbs down.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getThumbsDownText() {
        return thumbsDownText.get();
    }

    /**
     * Sets the name of the reaction thumbs down.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setThumbsDownText(String text) {
        thumbsDownText.set(text);
    }

    /**
     * The first line of the tooltip of a reaction's chip, <i>{0}: {1}</i> by default: {@code {0}} the reaction's name,
     * {@code {1}} who gave it, the reader first, as in <i>Heart: you, Anna and Ben</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionTooltipTextProperty() {
        return reactionTooltipText;
    }

    /**
     * Returns the first line of a reaction chip's tooltip.
     *
     * @return the text, {@code {0}} the reaction's name, {@code {1}} who gave it
     * @since 1.1.0-RC3
     */
    public String getReactionTooltipText() {
        return reactionTooltipText.get();
    }

    /**
     * Sets the first line of a reaction chip's tooltip.
     *
     * @param text the text, {@code {0}} the reaction's name, {@code {1}} who gave it
     * @since 1.1.0-RC3
     */
    public void setReactionTooltipText(String text) {
        reactionTooltipText.set(text);
    }

    /**
     * The reader among the people who gave a reaction, <i>you</i> by default, named first in the tooltip and the
     * accessible text of its chip.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionYouTextProperty() {
        return reactionYouText;
    }

    /**
     * Returns the reader among the people who gave a reaction.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getReactionYouText() {
        return reactionYouText.get();
    }

    /**
     * Sets the reader among the people who gave a reaction.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setReactionYouText(String text) {
        reactionYouText.set(text);
    }

    /**
     * How the names of the people who gave a reaction end, <i>{0} and {1}</i> by default: {@code {0}} the names before
     * the last, joined by commas, {@code {1}} the last, as in <i>you, Anna and Ben</i>. One name stands alone.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionNamesTextProperty() {
        return reactionNamesText;
    }

    /**
     * Returns how the names of who gave a reaction end.
     *
     * @return the text, {@code {0}} the names before the last, {@code {1}} the last
     * @since 1.1.0-RC3
     */
    public String getReactionNamesText() {
        return reactionNamesText.get();
    }

    /**
     * Sets how the names of who gave a reaction end.
     *
     * @param text the text, {@code {0}} the names before the last, {@code {1}} the last
     * @since 1.1.0-RC3
     */
    public void setReactionNamesText(String text) {
        reactionNamesText.set(text);
    }

    /**
     * What follows the first ten names of the people who gave a reaction, when more gave it, <i>and {0} more</i> by
     * default: {@code {0}} the number of the others, as in <i>you, Anna, ... and 3 more</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionMoreTextProperty() {
        return reactionMoreText;
    }

    /**
     * Returns what follows the first ten names of who gave a reaction.
     *
     * @return the text, {@code {0}} the number of the others
     * @since 1.1.0-RC3
     */
    public String getReactionMoreText() {
        return reactionMoreText.get();
    }

    /**
     * Sets what follows the first ten names of who gave a reaction.
     *
     * @param text the text, {@code {0}} the number of the others
     * @since 1.1.0-RC3
     */
    public void setReactionMoreText(String text) {
        reactionMoreText.set(text);
    }

    /**
     * What a screen reader hears for the chip of a reaction, <i>{0}, {1}: {2}</i> by default: {@code {0}} the
     * reaction's name, {@code {1}} how many people gave it, {@code {2}} who, the reader first, as in <i>Heart, 2: you
     * and Anna</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionAccessibleTextProperty() {
        return reactionAccessibleText;
    }

    /**
     * Returns what a screen reader hears for a reaction's chip.
     *
     * @return the text, {@code {0}} the reaction's name, {@code {1}} the count, {@code {2}} who gave it
     * @since 1.1.0-RC3
     */
    public String getReactionAccessibleText() {
        return reactionAccessibleText.get();
    }

    /**
     * Sets what a screen reader hears for a reaction's chip.
     *
     * @param text the text, {@code {0}} the reaction's name, {@code {1}} the count, {@code {2}} who gave it
     * @since 1.1.0-RC3
     */
    public void setReactionAccessibleText(String text) {
        reactionAccessibleText.set(text);
    }

    // --- Reacting ----------------------------------------------------------------------------------------------------

    /**
     * The second line of the tooltip of a reaction's chip that is not the reader's, <i>Click to add yours</i> by
     * default, while the message offers reacting: a click gives the reader that reaction, in place of their own.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionAddTextProperty() {
        return reactionAddText;
    }

    /**
     * Returns the second line of the tooltip of a chip of another reaction than the reader's.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getReactionAddText() {
        return reactionAddText.get();
    }

    /**
     * Sets the second line of the tooltip of a chip of another reaction than the reader's.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setReactionAddText(String text) {
        reactionAddText.set(text);
    }

    /**
     * The second line of the tooltip of the reader's reaction chip, <i>Click to take yours back</i> by default, while
     * the message offers reacting: a click takes the reader's reaction back.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty reactionTakeBackTextProperty() {
        return reactionTakeBackText;
    }

    /**
     * Returns the second line of the tooltip of the reader's reaction chip.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getReactionTakeBackText() {
        return reactionTakeBackText.get();
    }

    /**
     * Sets the second line of the tooltip of the reader's reaction chip.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setReactionTakeBackText(String text) {
        reactionTakeBackText.set(text);
    }

    // --- Replies -----------------------------------------------------------------------------------------------------

    /**
     * The name of replying to a message, <i>Reply</i> by default: the tooltip and the accessible text of ↩ in the bar
     * beside the bubble, and the entry at the top of the context menus.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty replyTextProperty() {
        return replyText;
    }

    /**
     * Returns the name of replying to a message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getReplyText() {
        return replyText.get();
    }

    /**
     * Sets the name of replying to a message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setReplyText(String text) {
        replyText.set(text);
    }

    /**
     * The title of the reply bar above the input while the reader writes a reply, <i>Reply to {0}</i> by default:
     * {@code {0}} the original's author, as in <i>Reply to Anna</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty replyToTextProperty() {
        return replyToText;
    }

    /**
     * Returns the title of the reply bar above the input.
     *
     * @return the text, {@code {0}} the original's author
     * @since 1.1.0-RC3
     */
    public String getReplyToText() {
        return replyToText.get();
    }

    /**
     * Sets the title of the reply bar above the input.
     *
     * @param text the text, {@code {0}} the original's author
     * @since 1.1.0-RC3
     */
    public void setReplyToText(String text) {
        replyToText.set(text);
    }

    /**
     * The tooltip and the accessible text of the reply bar's ✕, <i>Cancel reply</i> by default, which cancels the reply
     * and keeps the text, as Escape in the input does.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty cancelReplyTextProperty() {
        return cancelReplyText;
    }

    /**
     * Returns the tooltip and the accessible text of the reply bar's ✕.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCancelReplyText() {
        return cancelReplyText.get();
    }

    /**
     * Sets the tooltip and the accessible text of the reply bar's ✕.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCancelReplyText(String text) {
        cancelReplyText.set(text);
    }

    // --- Important messages ------------------------------------------------------------------------------------------

    /**
     * What the sign at an important message says with nobody left to ask, and with one person asked until they read it,
     * <i>Important</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantTextProperty() {
        return importantText;
    }

    /**
     * Returns what the sign at an important message says without a count.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImportantText() {
        return importantText.get();
    }

    /**
     * Sets what the sign at an important message says without a count.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImportantText(String text) {
        importantText.set(text);
    }

    /**
     * What the sign at an important message says once the one person asked read it, <i>Important · Read</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantReadTextProperty() {
        return importantReadText;
    }

    /**
     * Returns what the sign at an important message says once the one person asked read it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImportantReadText() {
        return importantReadText.get();
    }

    /**
     * Sets what the sign at an important message says once the one person asked read it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImportantReadText(String text) {
        importantReadText.set(text);
    }

    /**
     * What the sign at an important message says with several people asked, <i>Important · Read by {0} of {1}</i> by
     * default: {@code {0}} how many of them read it, {@code {1}} how many were asked.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantReadByTextProperty() {
        return importantReadByText;
    }

    /**
     * Returns what the sign at an important message says with several people asked.
     *
     * @return the text, {@code {0}} how many read the message, {@code {1}} how many were asked
     * @since 1.1.0-RC3
     */
    public String getImportantReadByText() {
        return importantReadByText.get();
    }

    /**
     * Sets what the sign at an important message says with several people asked.
     *
     * @param text the text, {@code {0}} how many read the message, {@code {1}} how many were asked
     * @since 1.1.0-RC3
     */
    public void setImportantReadByText(String text) {
        importantReadByText.set(text);
    }

    /**
     * The line of the sign's tooltip that names who read the important message, <i>Read by: {0}</i> by default:
     * {@code {0}} their names, joined by commas, the reader first.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantReadByNamesTextProperty() {
        return importantReadByNamesText;
    }

    /**
     * Returns the line that names who read an important message.
     *
     * @return the text, {@code {0}} the names
     * @since 1.1.0-RC3
     */
    public String getImportantReadByNamesText() {
        return importantReadByNamesText.get();
    }

    /**
     * Sets the line that names who read an important message.
     *
     * @param text the text, {@code {0}} the names
     * @since 1.1.0-RC3
     */
    public void setImportantReadByNamesText(String text) {
        importantReadByNamesText.set(text);
    }

    /**
     * The line of the sign's tooltip that names who was asked and did not read the important message yet, <i>Not yet:
     * {0}</i> by default: {@code {0}} their names, joined by commas, the reader first.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantNotYetNamesTextProperty() {
        return importantNotYetNamesText;
    }

    /**
     * Returns the line that names who did not read an important message yet.
     *
     * @return the text, {@code {0}} the names
     * @since 1.1.0-RC3
     */
    public String getImportantNotYetNamesText() {
        return importantNotYetNamesText.get();
    }

    /**
     * Sets the line that names who did not read an important message yet.
     *
     * @param text the text, {@code {0}} the names
     * @since 1.1.0-RC3
     */
    public void setImportantNotYetNamesText(String text) {
        importantNotYetNamesText.set(text);
    }

    /**
     * The reader among the names of the sign's tooltip, <i>You</i> by default, named first.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantYouTextProperty() {
        return importantYouText;
    }

    /**
     * Returns the reader among the names of an important message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImportantYouText() {
        return importantYouText.get();
    }

    /**
     * Sets the reader among the names of an important message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImportantYouText(String text) {
        importantYouText.set(text);
    }

    /**
     * The action that marks the reader's own message as important, <i>Mark as important</i> by default: an entry of the
     * context menus, and the tooltip and the accessible text of the button in the bar beside the bubble.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty markImportantTextProperty() {
        return markImportantText;
    }

    /**
     * Returns the action that marks a message as important.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getMarkImportantText() {
        return markImportantText.get();
    }

    /**
     * Sets the action that marks a message as important.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setMarkImportantText(String text) {
        markImportantText.set(text);
    }

    /**
     * The action that takes the mark off the reader's own important message, <i>Remove important mark</i> by default, in
     * the place of {@link #markImportantTextProperty() Mark as important}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty removeImportantMarkTextProperty() {
        return removeImportantMarkText;
    }

    /**
     * Returns the action that takes the mark off an important message.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRemoveImportantMarkText() {
        return removeImportantMarkText.get();
    }

    /**
     * Sets the action that takes the mark off an important message.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRemoveImportantMarkText(String text) {
        removeImportantMarkText.set(text);
    }

    /**
     * The button of the bar above the input that gives the important message it shows as read, <i>Mark as read</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty markImportantReadTextProperty() {
        return markImportantReadText;
    }

    /**
     * Returns the button that gives an important message as read.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getMarkImportantReadText() {
        return markImportantReadText.get();
    }

    /**
     * Sets the button that gives an important message as read.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setMarkImportantReadText(String text) {
        markImportantReadText.set(text);
    }

    /**
     * Which of the important messages that wait for the reader the bar above the input shows, while there are several,
     * <i>{0} of {1}</i> by default: {@code {0}} its place, always 1, {@code {1}} how many there are.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantCountTextProperty() {
        return importantCountText;
    }

    /**
     * Returns which of the waiting important messages the bar shows.
     *
     * @return the text, {@code {0}} the place, {@code {1}} how many there are
     * @since 1.1.0-RC3
     */
    public String getImportantCountText() {
        return importantCountText.get();
    }

    /**
     * Sets which of the waiting important messages the bar shows.
     *
     * @param text the text, {@code {0}} the place, {@code {1}} how many there are
     * @since 1.1.0-RC3
     */
    public void setImportantCountText(String text) {
        importantCountText.set(text);
    }

    /**
     * What a screen reader says of the important message in the bar above the input, <i>Important message from {0} at
     * {1}: {2}</i> by default: {@code {0}} its author, {@code {1}} its time, {@code {2}} the first line of what the bar
     * shows of it, never a secret's value. At the button a screen reader hears the button's text and the author.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantBarAccessibleTextProperty() {
        return importantBarAccessibleText;
    }

    /**
     * Returns what a screen reader says of the important message in the bar.
     *
     * @return the text, {@code {0}} the author, {@code {1}} the time, {@code {2}} the first line
     * @since 1.1.0-RC3
     */
    public String getImportantBarAccessibleText() {
        return importantBarAccessibleText.get();
    }

    /**
     * Sets what a screen reader says of the important message in the bar.
     *
     * @param text the text, {@code {0}} the author, {@code {1}} the time, {@code {2}} the first line
     * @since 1.1.0-RC3
     */
    public void setImportantBarAccessibleText(String text) {
        importantBarAccessibleText.set(text);
    }

    /**
     * What the sign of a conversation with important messages that wait for the reader means, in the tooltip of its row
     * in the chat list and for a screen reader, <i>Important messages</i> by default; also of a folded folder with such
     * a conversation.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty importantMessagesTextProperty() {
        return importantMessagesText;
    }

    /**
     * Returns what the sign of a conversation with important messages means.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImportantMessagesText() {
        return importantMessagesText.get();
    }

    /**
     * Sets what the sign of a conversation with important messages means.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImportantMessagesText(String text) {
        importantMessagesText.set(text);
    }

    // --- Ringing -----------------------------------------------------------------------------------------------------

    /**
     * The tooltip and the accessible text of the bell in the header, <i>Ring</i> by default, which rings the open room,
     * and the name of the view's command that does the same.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringTextProperty() {
        return ringText;
    }

    /**
     * Returns the tooltip and the accessible text of the bell in the header.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingText() {
        return ringText.get();
    }

    /**
     * Sets the tooltip and the accessible text of the bell in the header.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingText(String text) {
        ringText.set(text);
    }

    /**
     * The tooltip and the accessible text of the bell while the reader's ring runs in the open room, <i>End ring</i> by
     * default, which ends it.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty endRingTextProperty() {
        return endRingText;
    }

    /**
     * Returns the tooltip and the accessible text of the bell while the reader's ring runs in the open room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getEndRingText() {
        return endRingText.get();
    }

    /**
     * Sets the tooltip and the accessible text of the bell while the reader's ring runs in the open room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setEndRingText(String text) {
        endRingText.set(text);
    }

    /**
     * The text of another person's ring on its line in the history, <i>{@code {0}} rang</i> by default: {@code {0}} the
     * person's display name, as in <i>Anna rang</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringLineTextProperty() {
        return ringLineText;
    }

    /**
     * Returns the text of another person's ring on its line in the history.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingLineText() {
        return ringLineText.get();
    }

    /**
     * Sets the text of another person's ring on its line in the history.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingLineText(String text) {
        ringLineText.set(text);
    }

    /**
     * The text of the reader's own ring on its line in the history, <i>You rang</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringLineYouTextProperty() {
        return ringLineYouText;
    }

    /**
     * Returns the text of the reader's own ring on its line in the history.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingLineYouText() {
        return ringLineYouText.get();
    }

    /**
     * Sets the text of the reader's own ring on its line in the history.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingLineYouText(String text) {
        ringLineYouText.set(text);
    }

    /**
     * What a screen reader hears for a ring's line before its answers, <i>{@code {0}} at {@code {1}}</i> by default:
     * {@code {0}} the line's text, {@code {1}} its time, as in <i>Anna rang at 14:03</i>; the answers follow, each
     * after the accessible separator, as in <i>Anna rang at 14:03, Ben is coming</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringLineAccessibleTextProperty() {
        return ringLineAccessibleText;
    }

    /**
     * Returns what a screen reader hears for a ring's line before its answers.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingLineAccessibleText() {
        return ringLineAccessibleText.get();
    }

    /**
     * Sets what a screen reader hears for a ring's line before its answers.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingLineAccessibleText(String text) {
        ringLineAccessibleText.set(text);
    }

    /**
     * What a reply's quote of a ring shows beside the bell, and the reply bar above the input when the reader answers
     * one, <i>Ring</i> by default: a noun that names the ring, apart from the bell's {@link #ringTextProperty() verb}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringQuoteTextProperty() {
        return ringQuoteText;
    }

    /**
     * Returns what a reply's quote of a ring shows beside the bell.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingQuoteText() {
        return ringQuoteText.get();
    }

    /**
     * Sets what a reply's quote of a ring shows beside the bell.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingQuoteText(String text) {
        ringQuoteText.set(text);
    }

    /**
     * The answer <i>coming</i> of another person on a ring's line, <i>{@code {0}} is coming</i> by default: {@code {0}}
     * the person's display name, as in <i>Ben is coming</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringAnswerComingTextProperty() {
        return ringAnswerComingText;
    }

    /**
     * Returns the answer <i>coming</i> of another person on a ring's line.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingAnswerComingText() {
        return ringAnswerComingText.get();
    }

    /**
     * Sets the answer <i>coming</i> of another person on a ring's line.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingAnswerComingText(String text) {
        ringAnswerComingText.set(text);
    }

    /**
     * The answer <i>not now</i> of another person on a ring's line, <i>{@code {0}}: not now</i> by default: {@code {0}}
     * the person's display name, as in <i>Carl: not now</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringAnswerNotNowTextProperty() {
        return ringAnswerNotNowText;
    }

    /**
     * Returns the answer <i>not now</i> of another person on a ring's line.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingAnswerNotNowText() {
        return ringAnswerNotNowText.get();
    }

    /**
     * Sets the answer <i>not now</i> of another person on a ring's line.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingAnswerNotNowText(String text) {
        ringAnswerNotNowText.set(text);
    }

    /**
     * The reader's own answer <i>coming</i> on a ring's line, <i>You are coming</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringAnswerYouComingTextProperty() {
        return ringAnswerYouComingText;
    }

    /**
     * Returns the reader's own answer <i>coming</i> on a ring's line.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingAnswerYouComingText() {
        return ringAnswerYouComingText.get();
    }

    /**
     * Sets the reader's own answer <i>coming</i> on a ring's line.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingAnswerYouComingText(String text) {
        ringAnswerYouComingText.set(text);
    }

    /**
     * The reader's own answer <i>not now</i> on a ring's line, <i>You: not now</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringAnswerYouNotNowTextProperty() {
        return ringAnswerYouNotNowText;
    }

    /**
     * Returns the reader's own answer <i>not now</i> on a ring's line.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingAnswerYouNotNowText() {
        return ringAnswerYouNotNowText.get();
    }

    /**
     * Sets the reader's own answer <i>not now</i> on a ring's line.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingAnswerYouNotNowText(String text) {
        ringAnswerYouNotNowText.set(text);
    }

    /**
     * The row of the ring bar while someone rings the reader in a direct conversation, <i>{0} is ringing</i> by
     * default, {@code {0}} the caller's name.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarTextProperty() {
        return ringBarText;
    }

    /**
     * Returns the row of the ring bar while someone rings the reader in a direct conversation.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarText() {
        return ringBarText.get();
    }

    /**
     * Sets the row of the ring bar while someone rings the reader in a direct conversation.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarText(String text) {
        ringBarText.set(text);
    }

    /**
     * The row of the ring bar while someone rings the reader in a group, <i>{0} is ringing in {1}</i> by default,
     * {@code {0}} the caller's name and {@code {1}} the group's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarGroupTextProperty() {
        return ringBarGroupText;
    }

    /**
     * Returns the row of the ring bar while someone rings the reader in a group.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarGroupText() {
        return ringBarGroupText.get();
    }

    /**
     * Sets the row of the ring bar while someone rings the reader in a group.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarGroupText(String text) {
        ringBarGroupText.set(text);
    }

    /**
     * The row of the ring bar while the reader rang from another device, <i>You are ringing from {0}</i> by default,
     * {@code {0}} the device's name, the ringing's {@linkplain ChatRinging#getFrom() from}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarOwnTextProperty() {
        return ringBarOwnText;
    }

    /**
     * Returns the row of the ring bar while the reader rang from another device.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarOwnText() {
        return ringBarOwnText.get();
    }

    /**
     * Sets the row of the ring bar while the reader rang from another device.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarOwnText(String text) {
        ringBarOwnText.set(text);
    }

    /**
     * The row of the ring bar while the reader rang from another device the ringing names none of, <i>You are ringing
     * from another device</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarOwnUnnamedTextProperty() {
        return ringBarOwnUnnamedText;
    }

    /**
     * Returns the row of the ring bar while the reader rang from another device the ringing names none of.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarOwnUnnamedText() {
        return ringBarOwnUnnamedText.get();
    }

    /**
     * Sets the row of the ring bar while the reader rang from another device the ringing names none of.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarOwnUnnamedText(String text) {
        ringBarOwnUnnamedText.set(text);
    }

    /**
     * The row of the ring bar for a missed ringing, <i>Missed: {0} rang at {1}</i> by default, {@code {0}} the caller's
     * name and {@code {1}} the ring's time.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarMissedTextProperty() {
        return ringBarMissedText;
    }

    /**
     * Returns the row of the ring bar for a missed ringing.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarMissedText() {
        return ringBarMissedText.get();
    }

    /**
     * Sets the row of the ring bar for a missed ringing.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarMissedText(String text) {
        ringBarMissedText.set(text);
    }

    /**
     * The button of the ring bar that opens the rung room, <i>Go to chat</i> by default, which answers that the reader
     * is coming.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarGoToChatTextProperty() {
        return ringBarGoToChatText;
    }

    /**
     * Returns the button of the ring bar that opens the rung room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarGoToChatText() {
        return ringBarGoToChatText.get();
    }

    /**
     * Sets the button of the ring bar that opens the rung room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarGoToChatText(String text) {
        ringBarGoToChatText.set(text);
    }

    /**
     * The button of the ring bar that answers that the reader cannot come now, <i>Not now</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarNotNowTextProperty() {
        return ringBarNotNowText;
    }

    /**
     * Returns the button of the ring bar that answers that the reader cannot come now.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarNotNowText() {
        return ringBarNotNowText.get();
    }

    /**
     * Sets the button of the ring bar that answers that the reader cannot come now.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarNotNowText(String text) {
        ringBarNotNowText.set(text);
    }

    /**
     * The button of the ring bar that stops the ringing of the reader's own ring from another device, <i>Stop</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarStopTextProperty() {
        return ringBarStopText;
    }

    /**
     * Returns the button of the ring bar that stops the ringing of the reader's own ring.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarStopText() {
        return ringBarStopText.get();
    }

    /**
     * Sets the button of the ring bar that stops the ringing of the reader's own ring.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarStopText(String text) {
        ringBarStopText.set(text);
    }

    /**
     * The tooltip of the close button of a missed ringing in the ring bar, <i>Close</i> by default, which drops it.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarCloseTextProperty() {
        return ringBarCloseText;
    }

    /**
     * Returns the tooltip of the close button of a missed ringing in the ring bar.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarCloseText() {
        return ringBarCloseText.get();
    }

    /**
     * Sets the tooltip of the close button of a missed ringing in the ring bar.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarCloseText(String text) {
        ringBarCloseText.set(text);
    }

    /**
     * The accessible text of a button of the ring bar, <i>{0}, {1}</i> by default, {@code {0}} the button's text and
     * {@code {1}} its row's, such as <i>Not now, Anna is ringing</i>, so that a screen reader tells the buttons of two
     * rows apart.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringBarAccessibleTextProperty() {
        return ringBarAccessibleText;
    }

    /**
     * Returns the accessible text of a button of the ring bar.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingBarAccessibleText() {
        return ringBarAccessibleText.get();
    }

    /**
     * Sets the accessible text of a button of the ring bar.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingBarAccessibleText(String text) {
        ringBarAccessibleText.set(text);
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
     * The hint beside the input's switch that tells its keys, <i>{0} sends, {1} makes a new line</i> by default, which
     * shows as <i>&crarr; sends, Shift+&crarr; makes a new line</i>: {0} stands for the key that sends, Enter, {1} for
     * the one that makes a new line, Shift+Enter, as the window's list of keys shows them (see
     * {@link ChatView#registerCommands}). The view puts the keys in, so the text writes none out.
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

    /**
     * The entry of the input's context menu that undoes the last change of the text, <i>Undo</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputUndoTextProperty() {
        return inputUndoText;
    }

    /**
     * Returns the entry of the input's context menu that undoes the last change.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputUndoText() {
        return inputUndoText.get();
    }

    /**
     * Sets the entry of the input's context menu that undoes the last change.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputUndoText(String text) {
        inputUndoText.set(text);
    }

    /**
     * The entry of the input's context menu that does again the change undone last, <i>Redo</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputRedoTextProperty() {
        return inputRedoText;
    }

    /**
     * Returns the entry of the input's context menu that does again the change undone last.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputRedoText() {
        return inputRedoText.get();
    }

    /**
     * Sets the entry of the input's context menu that does again the change undone last.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputRedoText(String text) {
        inputRedoText.set(text);
    }

    /**
     * The entry of the input's context menu that cuts the selected text to the clipboard, <i>Cut</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputCutTextProperty() {
        return inputCutText;
    }

    /**
     * Returns the entry of the input's context menu that cuts the selected text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputCutText() {
        return inputCutText.get();
    }

    /**
     * Sets the entry of the input's context menu that cuts the selected text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputCutText(String text) {
        inputCutText.set(text);
    }

    /**
     * The entry of the input's context menu that copies the selected text to the clipboard, <i>Copy</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputCopyTextProperty() {
        return inputCopyText;
    }

    /**
     * Returns the entry of the input's context menu that copies the selected text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputCopyText() {
        return inputCopyText.get();
    }

    /**
     * Sets the entry of the input's context menu that copies the selected text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputCopyText(String text) {
        inputCopyText.set(text);
    }

    /**
     * The entry of the input's context menu that pastes from the clipboard as Ctrl+V does, copied files attached,
     * text in place of the selection, else an image attached, <i>Paste</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputPasteTextProperty() {
        return inputPasteText;
    }

    /**
     * Returns the entry of the input's context menu that pastes from the clipboard.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputPasteText() {
        return inputPasteText.get();
    }

    /**
     * Sets the entry of the input's context menu that pastes from the clipboard.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputPasteText(String text) {
        inputPasteText.set(text);
    }

    /**
     * The entry of the input's context menu that deletes the selected text, <i>Delete</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputDeleteTextProperty() {
        return inputDeleteText;
    }

    /**
     * Returns the entry of the input's context menu that deletes the selected text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputDeleteText() {
        return inputDeleteText.get();
    }

    /**
     * Sets the entry of the input's context menu that deletes the selected text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputDeleteText(String text) {
        inputDeleteText.set(text);
    }

    /**
     * The entry of the input's context menu that selects the whole text, <i>Select all</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty inputSelectAllTextProperty() {
        return inputSelectAllText;
    }

    /**
     * Returns the entry of the input's context menu that selects the whole text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInputSelectAllText() {
        return inputSelectAllText.get();
    }

    /**
     * Sets the entry of the input's context menu that selects the whole text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInputSelectAllText(String text) {
        inputSelectAllText.set(text);
    }

    // --- Sending -----------------------------------------------------------------------------------------------------

    /**
     * The tooltip and the accessible text of the input's send button, and the name of the view's fixed command on
     * Enter in the input (see {@link ChatView#registerCommands}), <i>Send</i> by default.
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

    // --- The emoji picker --------------------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the smiley beside the paperclip, which opens the list of the emojis,
     * <i>Emoji</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty emojiTextProperty() {
        return emojiText;
    }

    /**
     * Returns the tooltip and accessible text of the smiley beside the paperclip.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getEmojiText() {
        return emojiText.get();
    }

    /**
     * Sets the tooltip and accessible text of the smiley beside the paperclip.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setEmojiText(String text) {
        emojiText.set(text);
    }

    /**
     * The name of the view's command that opens the list of the emojis, and closes an open one, <i>Insert emoji</i> by
     * default, as the window's list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty insertEmojiCommandTextProperty() {
        return insertEmojiCommandText;
    }

    /**
     * Returns the name of the command that opens the list of the emojis.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInsertEmojiCommandText() {
        return insertEmojiCommandText.get();
    }

    /**
     * Sets the name of the command that opens the list of the emojis.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInsertEmojiCommandText(String text) {
        insertEmojiCommandText.set(text);
    }

    /**
     * The prompt of the search field on top of the list of the emojis, also what a screen reader hears of the empty
     * field, <i>Search emojis</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty emojiSearchPromptTextProperty() {
        return emojiSearchPromptText;
    }

    /**
     * Returns the prompt of the search field on top of the list of the emojis.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getEmojiSearchPromptText() {
        return emojiSearchPromptText.get();
    }

    /**
     * Sets the prompt of the search field on top of the list of the emojis.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setEmojiSearchPromptText(String text) {
        emojiSearchPromptText.set(text);
    }

    /**
     * What the list of the emojis says while its search finds none, <i>No emoji found</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noEmojiFoundTextProperty() {
        return noEmojiFoundText;
    }

    /**
     * Returns what the list of the emojis says while its search finds none.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoEmojiFoundText() {
        return noEmojiFoundText.get();
    }

    /**
     * Sets what the list of the emojis says while its search finds none.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoEmojiFoundText(String text) {
        noEmojiFoundText.set(text);
    }

    // --- Files -------------------------------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the paperclip beside the input, which chooses files to attach, or opens the
     * menu of the view's further {@linkplain ChatView#getFileSources() sources of files}, <i>Attach files</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty attachFilesTextProperty() {
        return attachFilesText;
    }

    /**
     * Returns the tooltip and accessible text of the paperclip.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getAttachFilesText() {
        return attachFilesText.get();
    }

    /**
     * Sets the tooltip and accessible text of the paperclip.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setAttachFilesText(String text) {
        attachFilesText.set(text);
    }

    /**
     * The title of the dialog the paperclip opens to choose the files to attach, <i>Attach files for {0}</i> by
     * default: {@code {0}} the room's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty attachFilesTitleTextProperty() {
        return attachFilesTitleText;
    }

    /**
     * Returns the title of the dialog that chooses the files to attach.
     *
     * @return the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public String getAttachFilesTitleText() {
        return attachFilesTitleText.get();
    }

    /**
     * Sets the title of the dialog that chooses the files to attach.
     *
     * @param text the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public void setAttachFilesTitleText(String text) {
        attachFilesTitleText.set(text);
    }

    /**
     * The first entry of the paperclip's menu, which chooses files of the computer to attach, <i>From this
     * computer...</i> by default. The paperclip opens the menu while the view has further
     * {@linkplain ChatView#getFileSources() sources of files}, whose entries follow with the host's texts.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fromThisComputerTextProperty() {
        return fromThisComputerText;
    }

    /**
     * Returns the entry of the paperclip's menu that chooses files of the computer.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFromThisComputerText() {
        return fromThisComputerText.get();
    }

    /**
     * Sets the entry of the paperclip's menu that chooses files of the computer.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFromThisComputerText(String text) {
        fromThisComputerText.set(text);
    }

    /**
     * What the frame over the conversation says while the reader drags one file onto it, <i>Drop to attach the file for
     * {0}</i> by default: {@code {0}} the room's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dropFileTextProperty() {
        return dropFileText;
    }

    /**
     * Returns what the frame over the conversation says while one file is dragged onto it.
     *
     * @return the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public String getDropFileText() {
        return dropFileText.get();
    }

    /**
     * Sets what the frame over the conversation says while one file is dragged onto it.
     *
     * @param text the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public void setDropFileText(String text) {
        dropFileText.set(text);
    }

    /**
     * What the frame over the conversation says while the reader drags several files onto it, <i>Drop to attach {1}
     * files for {0}</i> by default: {@code {0}} the room's title and {@code {1}} the number of files.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dropFilesTextProperty() {
        return dropFilesText;
    }

    /**
     * Returns what the frame over the conversation says while several files are dragged onto it.
     *
     * @return the text, {@code {0}} the room's title and {@code {1}} the number of files
     * @since 1.1.0-RC3
     */
    public String getDropFilesText() {
        return dropFilesText.get();
    }

    /**
     * Sets what the frame over the conversation says while several files are dragged onto it.
     *
     * @param text the text, {@code {0}} the room's title and {@code {1}} the number of files
     * @since 1.1.0-RC3
     */
    public void setDropFilesText(String text) {
        dropFilesText.set(text);
    }

    /**
     * The line under the names of the dragged files in the frame over the conversation, when there are more than it
     * names, <i>and {0} more</i> by default: {@code {0}} the number of files not named.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty moreFilesTextProperty() {
        return moreFilesText;
    }

    /**
     * Returns the line under the names of the dragged files when there are more.
     *
     * @return the text, {@code {0}} the number of files not named
     * @since 1.1.0-RC3
     */
    public String getMoreFilesText() {
        return moreFilesText.get();
    }

    /**
     * Sets the line under the names of the dragged files when there are more.
     *
     * @param text the text, {@code {0}} the number of files not named
     * @since 1.1.0-RC3
     */
    public void setMoreFilesText(String text) {
        moreFilesText.set(text);
    }

    /**
     * The line of the frame over the conversation that names the dragged folders, which a drop leaves out, and of the
     * line under the input that names the folders a paste left out, <i>Folders are not attached: {0}</i> by default:
     * {@code {0}} the folders' names, separated by commas.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty foldersNotAttachedTextProperty() {
        return foldersNotAttachedText;
    }

    /**
     * Returns the line that names the folders a drop or a paste leaves out.
     *
     * @return the text, {@code {0}} the folders' names, separated by commas
     * @since 1.1.0-RC3
     */
    public String getFoldersNotAttachedText() {
        return foldersNotAttachedText.get();
    }

    /**
     * Sets the line that names the folders a drop or a paste leaves out.
     *
     * @param text the text, {@code {0}} the folders' names, separated by commas
     * @since 1.1.0-RC3
     */
    public void setFoldersNotAttachedText(String text) {
        foldersNotAttachedText.set(text);
    }

    /**
     * What the frame over the conversation says while the reader drags only folders onto it, which a drop does not
     * attach, <i>Only files can be sent.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty onlyFilesTextProperty() {
        return onlyFilesText;
    }

    /**
     * Returns what the frame over the conversation says while only folders are dragged onto it.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOnlyFilesText() {
        return onlyFilesText.get();
    }

    /**
     * Sets what the frame over the conversation says while only folders are dragged onto it.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOnlyFilesText(String text) {
        onlyFilesText.set(text);
    }

    /**
     * The name of an image pasted into the input, without its ending {@code .png}, <i>Image {0}</i> by default: {0}
     * the date and time of the paste in local time, {@code 2026-12-21 15.36.38}, its time with dots, since Windows
     * allows no colon in a file's name. A character no file's name may hold becomes an underscore, and a name taken in
     * the folder of pasted images gets a number, <i>Image 2026-12-21 15.36.38 (2).png</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty pastedImageTextProperty() {
        return pastedImageText;
    }

    /**
     * Returns the name of an image pasted into the input.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getPastedImageText() {
        return pastedImageText.get();
    }

    /**
     * Sets the name of an image pasted into the input.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setPastedImageText(String text) {
        pastedImageText.set(text);
    }

    /**
     * What the line under the input says when an image pasted into it cannot be written as a file, as when the temp
     * folder is full or cannot be made, or JavaFX could not decode the image, which then is not attached, <i>The image
     * could not be pasted.</i> by default. It names no reason: the reason the system gives is in no language of the
     * application's.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty imageNotPastedTextProperty() {
        return imageNotPastedText;
    }

    /**
     * Returns what the line under the input says when a pasted image cannot be written as a file.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getImageNotPastedText() {
        return imageNotPastedText.get();
    }

    /**
     * Sets what the line under the input says when a pasted image cannot be written as a file.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setImageNotPastedText(String text) {
        imageNotPastedText.set(text);
    }

    /**
     * What the line under the input says when the reader pastes files or an image, or chooses files through the
     * paperclip or <i>Share a file</i>, while writing a secret, which attaches nothing, <i>Files cannot be sent as a
     * secret.</i> by default; the frame of files dragged onto the view says it too, and refuses the drop.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty filesNotInSecretTextProperty() {
        return filesNotInSecretText;
    }

    /**
     * Returns what the line under the input and the frame of a drag say when files would be attached while the reader
     * writes a secret.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFilesNotInSecretText() {
        return filesNotInSecretText.get();
    }

    /**
     * Sets what the line under the input and the frame of a drag say when files would be attached while the reader
     * writes a secret.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFilesNotInSecretText(String text) {
        filesNotInSecretText.set(text);
    }

    /**
     * What the line under the input says when the reader pastes files or an image into a room they may not send to,
     * one with a {@linkplain ChatRoom#noticeProperty() notice}, which attaches nothing, <i>Nothing can be sent to this
     * room.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty nothingToThisRoomTextProperty() {
        return nothingToThisRoomText;
    }

    /**
     * Returns what the line under the input says when files or an image are pasted into a room the reader may not send
     * to.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNothingToThisRoomText() {
        return nothingToThisRoomText.get();
    }

    /**
     * Sets what the line under the input says when files or an image are pasted into a room the reader may not send
     * to.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNothingToThisRoomText(String text) {
        nothingToThisRoomText.set(text);
    }

    /**
     * The title of the strip above the input's text while one file is attached, which goes out when the reader sends,
     * <i>1 file to send</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty attachedFileTextProperty() {
        return attachedFileText;
    }

    /**
     * Returns the title of the strip of the attached files while one file is attached.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getAttachedFileText() {
        return attachedFileText.get();
    }

    /**
     * Sets the title of the strip of the attached files while one file is attached.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setAttachedFileText(String text) {
        attachedFileText.set(text);
    }

    /**
     * The title of the strip above the input's text while several files are attached, which go out when the reader
     * sends, <i>{0} files to send</i> by default: {@code {0}} the number of files.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty attachedFilesTextProperty() {
        return attachedFilesText;
    }

    /**
     * Returns the title of the strip of the attached files while several files are attached.
     *
     * @return the text, {@code {0}} the number of files
     * @since 1.1.0-RC3
     */
    public String getAttachedFilesText() {
        return attachedFilesText.get();
    }

    /**
     * Sets the title of the strip of the attached files while several files are attached.
     *
     * @param text the text, {@code {0}} the number of files
     * @since 1.1.0-RC3
     */
    public void setAttachedFilesText(String text) {
        attachedFilesText.set(text);
    }

    /**
     * The tooltip and accessible text of the × on the tile of an attached file, which takes the file back before it is
     * sent, <i>Remove</i> by default; also the name of the key that takes back the file whose tile has the focus,
     * Delete, in the window's list of keys.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty removeAttachedTextProperty() {
        return removeAttachedText;
    }

    /**
     * Returns the tooltip and accessible text of the × on an attached file's tile.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRemoveAttachedText() {
        return removeAttachedText.get();
    }

    /**
     * Sets the tooltip and accessible text of the × on an attached file's tile.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRemoveAttachedText(String text) {
        removeAttachedText.set(text);
    }

    /**
     * The link in the head of the strip of the attached files that takes every attached file back before they are
     * sent, the text kept, <i>Remove all</i> by default; also the name of the key that does the same in the input,
     * Escape, in the window's list of keys.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty removeAllAttachedTextProperty() {
        return removeAllAttachedText;
    }

    /**
     * Returns the link that takes every attached file back.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRemoveAllAttachedText() {
        return removeAllAttachedText.get();
    }

    /**
     * Sets the link that takes every attached file back.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRemoveAllAttachedText(String text) {
        removeAllAttachedText.set(text);
    }

    /**
     * The line under a file's name on its card while nothing moves, <i>{0}, {1}</i> by default: {@code {0}} the file's
     * size, such as <i>18 MB</i>, and {@code {1}} its type, such as <i>application/pdf</i>; a file without a type shows
     * its size alone.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileDetailsTextProperty() {
        return fileDetailsText;
    }

    /**
     * Returns the line under a file's name while nothing moves.
     *
     * @return the text, {@code {0}} the file's size, such as <i>18 MB</i>, and {@code {1}} its type, such as
     *     <i>application/pdf</i>
     * @since 1.1.0-RC3
     */
    public String getFileDetailsText() {
        return fileDetailsText.get();
    }

    /**
     * Sets the line under a file's name while nothing moves.
     *
     * @param text the text, {@code {0}} the file's size, such as <i>18 MB</i>, and {@code {1}} its type, such as
     *     <i>application/pdf</i>
     * @since 1.1.0-RC3
     */
    public void setFileDetailsText(String text) {
        fileDetailsText.set(text);
    }

    /**
     * The line of a file that waits in the host's queue, <i>Waiting, place {0}</i> by default: {@code {0}} its place in
     * the queue.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty transferWaitingTextProperty() {
        return transferWaitingText;
    }

    /**
     * Returns the line of a file that waits in the host's queue.
     *
     * @return the text, {@code {0}} its place in the queue
     * @since 1.1.0-RC3
     */
    public String getTransferWaitingText() {
        return transferWaitingText.get();
    }

    /**
     * Sets the line of a file that waits in the host's queue.
     *
     * @param text the text, {@code {0}} its place in the queue
     * @since 1.1.0-RC3
     */
    public void setTransferWaitingText(String text) {
        transferWaitingText.set(text);
    }

    /**
     * The line under the bar of a file whose bytes move, <i>{0} of {1}, {2}, {3} left</i> by default: {@code {0}} the
     * size moved, {@code {1}} the whole size, {@code {2}} the speed, such as <i>2.5 MB/s</i>, and {@code {3}} the time
     * left, such as <i>2 min 5 s</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty transferMovingTextProperty() {
        return transferMovingText;
    }

    /**
     * Returns the line under the bar of a file whose bytes move.
     *
     * @return the text, {@code {0}} the size moved, {@code {1}} the whole size, {@code {2}} the speed, such as <i>2.5
     *     MB/s</i>, and {@code {3}} the time left, such as <i>2 min 5 s</i>
     * @since 1.1.0-RC3
     */
    public String getTransferMovingText() {
        return transferMovingText.get();
    }

    /**
     * Sets the line under the bar of a file whose bytes move.
     *
     * @param text the text, {@code {0}} the size moved, {@code {1}} the whole size, {@code {2}} the speed, such as
     *     <i>2.5 MB/s</i>, and {@code {3}} the time left, such as <i>2 min 5 s</i>
     * @since 1.1.0-RC3
     */
    public void setTransferMovingText(String text) {
        transferMovingText.set(text);
    }

    /**
     * The line under the bar of a file whose bytes move while the host cannot tell the time left, <i>{0} of {1},
     * {2}</i> by default: {@code {0}} the size moved, {@code {1}} the whole size and {@code {2}} the speed.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty transferMovingWithoutTimeTextProperty() {
        return transferMovingWithoutTimeText;
    }

    /**
     * Returns the line under the bar of a file whose bytes move, without the time left.
     *
     * @return the text, {@code {0}} the size moved, {@code {1}} the whole size and {@code {2}} the speed
     * @since 1.1.0-RC3
     */
    public String getTransferMovingWithoutTimeText() {
        return transferMovingWithoutTimeText.get();
    }

    /**
     * Sets the line under the bar of a file whose bytes move, without the time left.
     *
     * @param text the text, {@code {0}} the size moved, {@code {1}} the whole size and {@code {2}} the speed
     * @since 1.1.0-RC3
     */
    public void setTransferMovingWithoutTimeText(String text) {
        transferMovingWithoutTimeText.set(text);
    }

    /**
     * The line under the kept bar of a file that waits for the connection; the reason shows in its tooltip, <i>Waiting
     * for the connection, next try at {0}</i> by default: {@code {0}} the time of the host's next try, such as
     * <i>14:32</i>, or with its date for another day than today.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty transferWaitingForConnectionTextProperty() {
        return transferWaitingForConnectionText;
    }

    /**
     * Returns the line of a file that waits for the connection.
     *
     * @return the text, {@code {0}} the time of the host's next try, such as <i>14:32</i>, or with its date for another
     *     day than today
     * @since 1.1.0-RC3
     */
    public String getTransferWaitingForConnectionText() {
        return transferWaitingForConnectionText.get();
    }

    /**
     * Sets the line of a file that waits for the connection.
     *
     * @param text the text, {@code {0}} the time of the host's next try, such as <i>14:32</i>, or with its date for
     *     another day than today
     * @since 1.1.0-RC3
     */
    public void setTransferWaitingForConnectionText(String text) {
        transferWaitingForConnectionText.set(text);
    }

    /**
     * The line of a file the reader sent and then cancelled, <i>Not sent: cancelled. Nobody sees the file.</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty uploadCancelledTextProperty() {
        return uploadCancelledText;
    }

    /**
     * Returns the line of a file the reader sent and then cancelled.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getUploadCancelledText() {
        return uploadCancelledText.get();
    }

    /**
     * Sets the line of a file the reader sent and then cancelled.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setUploadCancelledText(String text) {
        uploadCancelledText.set(text);
    }

    /**
     * The line of a file the reader sent that the host could not send, <i>Not sent: {0}</i> by default: {@code {0}} the
     * reason, the host's text.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty uploadFailedTextProperty() {
        return uploadFailedText;
    }

    /**
     * Returns the line of a file the reader sent that the host could not send.
     *
     * @return the text, {@code {0}} the reason, the host's text
     * @since 1.1.0-RC3
     */
    public String getUploadFailedText() {
        return uploadFailedText.get();
    }

    /**
     * Sets the line of a file the reader sent that the host could not send.
     *
     * @param text the text, {@code {0}} the reason, the host's text
     * @since 1.1.0-RC3
     */
    public void setUploadFailedText(String text) {
        uploadFailedText.set(text);
    }

    /**
     * The button that cancels a file's transfer while it waits or moves, <i>Cancel</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty cancelTransferTextProperty() {
        return cancelTransferText;
    }

    /**
     * Returns the button that cancels a file's transfer.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCancelTransferText() {
        return cancelTransferText.get();
    }

    /**
     * Sets the button that cancels a file's transfer.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCancelTransferText(String text) {
        cancelTransferText.set(text);
    }

    /**
     * The button that starts a failed transfer of a file again, <i>Try again</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty retryTransferTextProperty() {
        return retryTransferText;
    }

    /**
     * Returns the button that starts a failed transfer again.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRetryTransferText() {
        return retryTransferText.get();
    }

    /**
     * Sets the button that starts a failed transfer again.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRetryTransferText(String text) {
        retryTransferText.set(text);
    }

    /**
     * The tooltip and accessible text of the button that closes the card of a file the reader sent that was not sent,
     * <i>Close</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dismissUploadTextProperty() {
        return dismissUploadText;
    }

    /**
     * Returns the tooltip and accessible text of the button that closes the card of a file that was not sent.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDismissUploadText() {
        return dismissUploadText.get();
    }

    /**
     * Sets the tooltip and accessible text of the button that closes the card of a file that was not sent.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDismissUploadText(String text) {
        dismissUploadText.set(text);
    }

    /**
     * The line on the card of a file another device uploads into the room, in place of the name it does not tell yet,
     * <i>Sends a file of {0}</i> by default: {@code {0}} the file's size, such as <i>3 MB</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty arrivingFileTextProperty() {
        return arrivingFileText;
    }

    /**
     * Returns the line on the card of a file another device uploads into the room.
     *
     * @return the text, {@code {0}} the file's size, such as <i>3 MB</i>
     * @since 1.1.0-RC3
     */
    public String getArrivingFileText() {
        return arrivingFileText.get();
    }

    /**
     * Sets the line on the card of a file another device uploads into the room.
     *
     * @param text the text, {@code {0}} the file's size, such as <i>3 MB</i>
     * @since 1.1.0-RC3
     */
    public void setArrivingFileText(String text) {
        arrivingFileText.set(text);
    }

    /**
     * The line under the bar of a file another device uploads into the room, <i>{0} of {1} arrived</i> by default:
     * {@code {0}} the size arrived so far, such as <i>1.2 MB</i>, and {@code {1}} the whole size, such as <i>3 MB</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty arrivingProgressTextProperty() {
        return arrivingProgressText;
    }

    /**
     * Returns the line under the bar of a file another device uploads into the room.
     *
     * @return the text, {@code {0}} the size arrived so far and {@code {1}} the whole size
     * @since 1.1.0-RC3
     */
    public String getArrivingProgressText() {
        return arrivingProgressText.get();
    }

    /**
     * Sets the line under the bar of a file another device uploads into the room.
     *
     * @param text the text, {@code {0}} the size arrived so far, such as <i>1.2 MB</i>, and {@code {1}} the whole size,
     *     such as <i>3 MB</i>
     * @since 1.1.0-RC3
     */
    public void setArrivingProgressText(String text) {
        arrivingProgressText.set(text);
    }

    /**
     * The title of a group of files the reader sends from this device while one of them waits or moves, <i>Sending {0}
     * files</i> by default: {@code {0}} the number of files the reader sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupSendingTextProperty() {
        return fileGroupSendingText;
    }

    /**
     * Returns the title of a group of files the reader sends while one of them waits or moves.
     *
     * @return the text, {@code {0}} the number of files the reader sent together
     * @since 1.1.0-RC3
     */
    public String getFileGroupSendingText() {
        return fileGroupSendingText.get();
    }

    /**
     * Sets the title of a group of files the reader sends while one of them waits or moves.
     *
     * @param text the text, {@code {0}} the number of files the reader sent together
     * @since 1.1.0-RC3
     */
    public void setFileGroupSendingText(String text) {
        fileGroupSendingText.set(text);
    }

    /**
     * The title of a group of files the reader sent, from this device or another, once every file of it was sent,
     * <i>{0} files sent</i> by default: {@code {0}} the number of files the reader sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupSentTextProperty() {
        return fileGroupSentText;
    }

    /**
     * Returns the title of a group of files the reader sent once every file of it was sent.
     *
     * @return the text, {@code {0}} the number of files the reader sent together
     * @since 1.1.0-RC3
     */
    public String getFileGroupSentText() {
        return fileGroupSentText.get();
    }

    /**
     * Sets the title of a group of files the reader sent once every file of it was sent.
     *
     * @param text the text, {@code {0}} the number of files the reader sent together
     * @since 1.1.0-RC3
     */
    public void setFileGroupSentText(String text) {
        fileGroupSentText.set(text);
    }

    /**
     * The title of a group of files the reader sent, from this device or another, once nothing of it waits or moves
     * here and not every file of it was sent, <i>{0} of {1} files sent</i> by default: {@code {0}} the number of files
     * sent and {@code {1}} the number of files the reader sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupPartlySentTextProperty() {
        return fileGroupPartlySentText;
    }

    /**
     * Returns the title of a group of files the reader sent of which not every file was sent.
     *
     * @return the text, {@code {0}} the number of files sent and {@code {1}} the number of files the reader sent
     *     together
     * @since 1.1.0-RC3
     */
    public String getFileGroupPartlySentText() {
        return fileGroupPartlySentText.get();
    }

    /**
     * Sets the title of a group of files the reader sent of which not every file was sent.
     *
     * @param text the text, {@code {0}} the number of files sent and {@code {1}} the number of files the reader sent
     *     together
     * @since 1.1.0-RC3
     */
    public void setFileGroupPartlySentText(String text) {
        fileGroupPartlySentText.set(text);
    }

    /**
     * The title of a group of files another member sent while fewer of its files are there than were sent together,
     * <i>{0} of {1} files</i> by default: {@code {0}} the number of files there and {@code {1}} the number of files
     * sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupPartlyThereTextProperty() {
        return fileGroupPartlyThereText;
    }

    /**
     * Returns the title of a group of files another member sent while fewer of its files are there.
     *
     * @return the text, {@code {0}} the number of files there and {@code {1}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public String getFileGroupPartlyThereText() {
        return fileGroupPartlyThereText.get();
    }

    /**
     * Sets the title of a group of files another member sent while fewer of its files are there.
     *
     * @param text the text, {@code {0}} the number of files there and {@code {1}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public void setFileGroupPartlyThereText(String text) {
        fileGroupPartlyThereText.set(text);
    }

    /**
     * The title of a group of files another member sent once every file of it is there, <i>{0} files</i> by default:
     * {@code {0}} the number of files sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupTextProperty() {
        return fileGroupText;
    }

    /**
     * Returns the title of a group of files another member sent once every file of it is there.
     *
     * @return the text, {@code {0}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public String getFileGroupText() {
        return fileGroupText.get();
    }

    /**
     * Sets the title of a group of files another member sent once every file of it is there.
     *
     * @param text the text, {@code {0}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public void setFileGroupText(String text) {
        fileGroupText.set(text);
    }

    /**
     * The counter in the header of a group of files the reader sends while one of them waits or moves, <i>{0}/{1}</i>
     * by default: {@code {0}} the number of files sent and {@code {1}} the number of files the reader sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupCounterTextProperty() {
        return fileGroupCounterText;
    }

    /**
     * Returns the counter in the header of a group of files the reader sends.
     *
     * @return the text, {@code {0}} the number of files sent and {@code {1}} the number of files the reader sent
     *     together
     * @since 1.1.0-RC3
     */
    public String getFileGroupCounterText() {
        return fileGroupCounterText.get();
    }

    /**
     * Sets the counter in the header of a group of files the reader sends.
     *
     * @param text the text, {@code {0}} the number of files sent and {@code {1}} the number of files the reader sent
     *     together
     * @since 1.1.0-RC3
     */
    public void setFileGroupCounterText(String text) {
        fileGroupCounterText.set(text);
    }

    /**
     * The line of the current file of a group of files the reader sends from this device, shown while the group shows
     * its summary and one of its uploads waits or moves, <i>Now: {0} ({1})</i> by default: {@code {0}} the file's name
     * and {@code {1}} its transfer's state as an upload's card states it.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupCurrentFileTextProperty() {
        return fileGroupCurrentFileText;
    }

    /**
     * Returns the line of the current file of a group of files the reader sends.
     *
     * @return the text, {@code {0}} the file's name and {@code {1}} its transfer's state as an upload's card states it
     * @since 1.1.0-RC3
     */
    public String getFileGroupCurrentFileText() {
        return fileGroupCurrentFileText.get();
    }

    /**
     * Sets the line of the current file of a group of files the reader sends.
     *
     * @param text the text, {@code {0}} the file's name and {@code {1}} its transfer's state as an upload's card states
     *     it
     * @since 1.1.0-RC3
     */
    public void setFileGroupCurrentFileText(String text) {
        fileGroupCurrentFileText.set(text);
    }

    /**
     * The link that unfolds the tiles of a group of more files than the chat view's tile limit, <i>Show all {0}
     * files</i> by default: {@code {0}} the number of files sent together.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupShowAllTextProperty() {
        return fileGroupShowAllText;
    }

    /**
     * Returns the link that unfolds the tiles of a group of files.
     *
     * @return the text, {@code {0}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public String getFileGroupShowAllText() {
        return fileGroupShowAllText.get();
    }

    /**
     * Sets the link that unfolds the tiles of a group of files.
     *
     * @param text the text, {@code {0}} the number of files sent together
     * @since 1.1.0-RC3
     */
    public void setFileGroupShowAllText(String text) {
        fileGroupShowAllText.set(text);
    }

    /**
     * The link that folds the unfolded tiles of a group of files again, <i>Show fewer</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupShowFewerTextProperty() {
        return fileGroupShowFewerText;
    }

    /**
     * Returns the link that folds the tiles of a group of files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupShowFewerText() {
        return fileGroupShowFewerText.get();
    }

    /**
     * Sets the link that folds the tiles of a group of files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupShowFewerText(String text) {
        fileGroupShowFewerText.set(text);
    }

    /**
     * The action in the header and the context menu of a group of files that cancels the transfer of each of its files
     * that waits or moves, <i>Cancel all</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupCancelAllTextProperty() {
        return fileGroupCancelAllText;
    }

    /**
     * Returns the action that cancels the transfers of a group of files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupCancelAllText() {
        return fileGroupCancelAllText.get();
    }

    /**
     * Sets the action that cancels the transfers of a group of files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupCancelAllText(String text) {
        fileGroupCancelAllText.set(text);
    }

    /**
     * The action in the header and the context menu of a group of files the reader sends that sends again each of its
     * files that failed or was cancelled, <i>Retry the files not sent</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupRetryTextProperty() {
        return fileGroupRetryText;
    }

    /**
     * Returns the action that sends the files of a group again that were not sent.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupRetryText() {
        return fileGroupRetryText.get();
    }

    /**
     * Sets the action that sends the files of a group again that were not sent.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupRetryText(String text) {
        fileGroupRetryText.set(text);
    }

    /**
     * The line in the header of a group of files the reader sends that tells how many of its files were not sent, once
     * none of them waits or moves, <i>{0} not sent</i> by default: {@code {0}} the number of its uploads that failed or
     * were cancelled.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupNotSentTextProperty() {
        return fileGroupNotSentText;
    }

    /**
     * Returns the line of the files of a group that were not sent.
     *
     * @return the text, {@code {0}} the number of the group's uploads that failed or were cancelled
     * @since 1.1.0-RC3
     */
    public String getFileGroupNotSentText() {
        return fileGroupNotSentText.get();
    }

    /**
     * Sets the line of the files of a group that were not sent.
     *
     * @param text the text, {@code {0}} the number of the group's uploads that failed or were cancelled
     * @since 1.1.0-RC3
     */
    public void setFileGroupNotSentText(String text) {
        fileGroupNotSentText.set(text);
    }

    /**
     * The action in the header and the context menu of a group of files that saves each of its files that offers
     * <i>Save</i> into one folder, <i>Save all...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupSaveAllTextProperty() {
        return fileGroupSaveAllText;
    }

    /**
     * Returns the action that saves the files of a group into one folder.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupSaveAllText() {
        return fileGroupSaveAllText.get();
    }

    /**
     * Sets the action that saves the files of a group into one folder.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupSaveAllText(String text) {
        fileGroupSaveAllText.set(text);
    }

    /**
     * The title of the folder dialog of <i>Save all...</i>, which asks for the folder the files of a group go to,
     * <i>Save {0} files</i> by default: {@code {0}} the number of files it saves.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupSaveAllTitleTextProperty() {
        return fileGroupSaveAllTitleText;
    }

    /**
     * Returns the title of the folder dialog of <i>Save all...</i>.
     *
     * @return the text, {@code {0}} the number of files it saves
     * @since 1.1.0-RC3
     */
    public String getFileGroupSaveAllTitleText() {
        return fileGroupSaveAllTitleText.get();
    }

    /**
     * Sets the title of the folder dialog of <i>Save all...</i>.
     *
     * @param text the text, {@code {0}} the number of files it saves
     * @since 1.1.0-RC3
     */
    public void setFileGroupSaveAllTitleText(String text) {
        fileGroupSaveAllTitleText.set(text);
    }

    /**
     * The entry of the context menu of a group of more files than the chat view's tile limit that unfolds its tiles,
     * <i>Show all files</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupShowAllFilesTextProperty() {
        return fileGroupShowAllFilesText;
    }

    /**
     * Returns the menu entry that unfolds the tiles of a group of files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupShowAllFilesText() {
        return fileGroupShowAllFilesText.get();
    }

    /**
     * Sets the menu entry that unfolds the tiles of a group of files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupShowAllFilesText(String text) {
        fileGroupShowAllFilesText.set(text);
    }

    /**
     * The entry of the context menu of a group of files that deletes the reader's messages of it for everyone, after a
     * confirmation, <i>Delete all</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupDeleteAllTextProperty() {
        return fileGroupDeleteAllText;
    }

    /**
     * Returns the menu entry that deletes the reader's messages of a group of files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupDeleteAllText() {
        return fileGroupDeleteAllText.get();
    }

    /**
     * Sets the menu entry that deletes the reader's messages of a group of files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupDeleteAllText(String text) {
        fileGroupDeleteAllText.set(text);
    }

    /**
     * The title of the confirmation of <i>Delete all</i> on a group of files, <i>Delete files</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupDeleteAllTitleTextProperty() {
        return fileGroupDeleteAllTitleText;
    }

    /**
     * Returns the title of the confirmation of <i>Delete all</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileGroupDeleteAllTitleText() {
        return fileGroupDeleteAllTitleText.get();
    }

    /**
     * Sets the title of the confirmation of <i>Delete all</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileGroupDeleteAllTitleText(String text) {
        fileGroupDeleteAllTitleText.set(text);
    }

    /**
     * The question of the confirmation of <i>Delete all</i> on a group of files, <i>Delete these {0} files for
     * everyone?</i> by default: {@code {0}} the number of the reader's messages of the group it deletes, two or more;
     * for one message the confirmation asks the question of deleting a message,
     * {@link #deleteMessageQuestionTextProperty()}.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileGroupDeleteAllQuestionTextProperty() {
        return fileGroupDeleteAllQuestionText;
    }

    /**
     * Returns the question of the confirmation of <i>Delete all</i>.
     *
     * @return the text, {@code {0}} the number of files it deletes
     * @since 1.1.0-RC3
     */
    public String getFileGroupDeleteAllQuestionText() {
        return fileGroupDeleteAllQuestionText.get();
    }

    /**
     * Sets the question of the confirmation of <i>Delete all</i>.
     *
     * @param text the text, {@code {0}} the number of files it deletes
     * @since 1.1.0-RC3
     */
    public void setFileGroupDeleteAllQuestionText(String text) {
        fileGroupDeleteAllQuestionText.set(text);
    }

    // --- Saving files ------------------------------------------------------------------------------------------------

    /**
     * The button on a file's card that saves the file, <i>Save</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFileTextProperty() {
        return saveFileText;
    }

    /**
     * Returns the button that saves a file.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSaveFileText() {
        return saveFileText.get();
    }

    /**
     * Sets the button that saves a file.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSaveFileText(String text) {
        saveFileText.set(text);
    }

    /**
     * The title of the save dialog that asks where to save a file, <i>Save {0}</i> by default: {@code {0}} the file's
     * name.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFileTitleTextProperty() {
        return saveFileTitleText;
    }

    /**
     * Returns the title of the save dialog.
     *
     * @return the text, {@code {0}} the file's name
     * @since 1.1.0-RC3
     */
    public String getSaveFileTitleText() {
        return saveFileTitleText.get();
    }

    /**
     * Sets the title of the save dialog.
     *
     * @param text the text, {@code {0}} the file's name
     * @since 1.1.0-RC3
     */
    public void setSaveFileTitleText(String text) {
        saveFileTitleText.set(text);
    }

    /**
     * The line of a saved file, one whose {@linkplain ChatFile#savedToProperty() savedTo} is set, while nothing moves,
     * <i>Saved to {0}</i> by default: {@code {0}} the folder the file lies in. Its tooltip holds the saved file's path.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty savedToTextProperty() {
        return savedToText;
    }

    /**
     * Returns the line of a saved file.
     *
     * @return the text, {@code {0}} the folder of the saved file
     * @since 1.1.0-RC3
     */
    public String getSavedToText() {
        return savedToText.get();
    }

    /**
     * Sets the line of a saved file.
     *
     * @param text the text, {@code {0}} the folder of the saved file
     * @since 1.1.0-RC3
     */
    public void setSavedToText(String text) {
        savedToText.set(text);
    }

    /**
     * The line of a file of a message whose save {@linkplain ChatTransfer.Failed failed}, <i>Not saved: {0}</i> by
     * default: {@code {0}} the reason, the host's text, nothing when there is none.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFailedTextProperty() {
        return saveFailedText;
    }

    /**
     * Returns the line of a file whose save failed.
     *
     * @return the text, {@code {0}} the reason, the host's text
     * @since 1.1.0-RC3
     */
    public String getSaveFailedText() {
        return saveFailedText.get();
    }

    /**
     * Sets the line of a file whose save failed.
     *
     * @param text the text, {@code {0}} the reason, the host's text
     * @since 1.1.0-RC3
     */
    public void setSaveFailedText(String text) {
        saveFailedText.set(text);
    }

    /**
     * The button on a saved file's card that opens the saved file, <i>Open</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty openFileTextProperty() {
        return openFileText;
    }

    /**
     * Returns the button that opens a saved file.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getOpenFileText() {
        return openFileText.get();
    }

    /**
     * Sets the button that opens a saved file.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setOpenFileText(String text) {
        openFileText.set(text);
    }

    /**
     * The button on a saved file's card that shows the folder the file lies in, <i>Show in folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showInFolderTextProperty() {
        return showInFolderText;
    }

    /**
     * Returns the button that shows a saved file's folder.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowInFolderText() {
        return showInFolderText.get();
    }

    /**
     * Sets the button that shows a saved file's folder.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowInFolderText(String text) {
        showInFolderText.set(text);
    }

    // --- The Files tab -----------------------------------------------------------------------------------------------

    /**
     * The tab in the header that shows the conversation, <i>Chat</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty chatTabTextProperty() {
        return chatTabText;
    }

    /**
     * Returns the tab that shows the conversation.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getChatTabText() {
        return chatTabText.get();
    }

    /**
     * Sets the tab that shows the conversation.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setChatTabText(String text) {
        chatTabText.set(text);
    }

    /**
     * The tab in the header that shows every file of the conversation, <i>Files</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty filesTabTextProperty() {
        return filesTabText;
    }

    /**
     * Returns the tab that shows the conversation's files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFilesTabText() {
        return filesTabText.get();
    }

    /**
     * Sets the tab that shows the conversation's files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFilesTabText(String text) {
        filesTabText.set(text);
    }

    /**
     * The name of the view's command that shows the tab <i>Chat</i>, <i>Show Chat tab</i> by default, as the window's
     * list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showChatCommandTextProperty() {
        return showChatCommandText;
    }

    /**
     * Returns the name of the command that shows the tab <i>Chat</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowChatCommandText() {
        return showChatCommandText.get();
    }

    /**
     * Sets the name of the command that shows the tab <i>Chat</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowChatCommandText(String text) {
        showChatCommandText.set(text);
    }

    /**
     * The name of the view's command that shows the tab <i>Files</i>, <i>Show Files tab</i> by default, as the window's
     * list of keys shows it (see {@link ChatView#registerCommands}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showFilesCommandTextProperty() {
        return showFilesCommandText;
    }

    /**
     * Returns the name of the command that shows the tab <i>Files</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowFilesCommandText() {
        return showFilesCommandText.get();
    }

    /**
     * Sets the name of the command that shows the tab <i>Files</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowFilesCommandText(String text) {
        showFilesCommandText.set(text);
    }

    /**
     * What the empty search field of the tab <i>Files</i> says, <i>Search files</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty searchFilesTextProperty() {
        return searchFilesText;
    }

    /**
     * Returns what the empty search field of the files says.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSearchFilesText() {
        return searchFilesText.get();
    }

    /**
     * Sets what the empty search field of the files says.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSearchFilesText(String text) {
        searchFilesText.set(text);
    }

    /**
     * The button of the tab <i>Files</i> that chooses files to attach to the input, which go into the conversation
     * when the reader sends, <i>Share a file</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty shareFileTextProperty() {
        return shareFileText;
    }

    /**
     * Returns the button that shares a file.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShareFileText() {
        return shareFileText.get();
    }

    /**
     * Sets the button that shares a file.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShareFileText(String text) {
        shareFileText.set(text);
    }

    /**
     * The heading of the column of the files' names in the tab <i>Files</i>, <i>Name</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileNameColumnTextProperty() {
        return fileNameColumnText;
    }

    /**
     * Returns the heading of the column of the names.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileNameColumnText() {
        return fileNameColumnText.get();
    }

    /**
     * Sets the heading of the column of the names.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileNameColumnText(String text) {
        fileNameColumnText.set(text);
    }

    /**
     * The heading of the column of the persons who shared the files in the tab <i>Files</i>, <i>Sent by</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileSenderColumnTextProperty() {
        return fileSenderColumnText;
    }

    /**
     * Returns the heading of the column of the senders.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileSenderColumnText() {
        return fileSenderColumnText.get();
    }

    /**
     * Sets the heading of the column of the senders.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileSenderColumnText(String text) {
        fileSenderColumnText.set(text);
    }

    /**
     * The heading of the column of the times the files were shared in the tab <i>Files</i>, <i>Shared on</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileDateColumnTextProperty() {
        return fileDateColumnText;
    }

    /**
     * Returns the heading of the column of the times.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileDateColumnText() {
        return fileDateColumnText.get();
    }

    /**
     * Sets the heading of the column of the times.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileDateColumnText(String text) {
        fileDateColumnText.set(text);
    }

    /**
     * The heading of the column of the files' sizes in the tab <i>Files</i>, <i>Size</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileSizeColumnTextProperty() {
        return fileSizeColumnText;
    }

    /**
     * Returns the heading of the column of the sizes.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileSizeColumnText() {
        return fileSizeColumnText.get();
    }

    /**
     * Sets the heading of the column of the sizes.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileSizeColumnText(String text) {
        fileSizeColumnText.set(text);
    }

    /**
     * The heading of the column of the files' states and actions in the tab <i>Files</i>, <i>State</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty fileStateColumnTextProperty() {
        return fileStateColumnText;
    }

    /**
     * Returns the heading of the column of the states.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getFileStateColumnText() {
        return fileStateColumnText.get();
    }

    /**
     * Sets the heading of the column of the states.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setFileStateColumnText(String text) {
        fileStateColumnText.set(text);
    }

    /**
     * What the table of the tab <i>Files</i> says while the conversation has no file, <i>No files in this conversation
     * yet</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noFilesTextProperty() {
        return noFilesText;
    }

    /**
     * Returns what the table says without files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoFilesText() {
        return noFilesText.get();
    }

    /**
     * Sets what the table says without files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoFilesText(String text) {
        noFilesText.set(text);
    }

    /**
     * What the table of the tab <i>Files</i> says while no file matches the search, <i>No file matches the search</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noFileFoundTextProperty() {
        return noFileFoundText;
    }

    /**
     * Returns what the table says when no file matches.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoFileFoundText() {
        return noFileFoundText.get();
    }

    /**
     * Sets what the table says when no file matches.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoFileFoundText(String text) {
        noFileFoundText.set(text);
    }

    /**
     * The line of the tab <i>Files</i> that tells the reader's storage use, <i>{0} of {1} used</i> by default: {@code
     * {0}} what the reader uses, {@code {1}} the limit, as in <i>9.8 GB of 50 GB used</i>. The view shows it while the
     * model knows both (see {@link ChatModel#storageUsedProperty()}).
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty storageTextProperty() {
        return storageText;
    }

    /**
     * Returns the line of the reader's storage use.
     *
     * @return the text, {@code {0}} what the reader uses, {@code {1}} the limit
     * @since 1.1.0-RC3
     */
    public String getStorageText() {
        return storageText.get();
    }

    /**
     * Sets the line of the reader's storage use.
     *
     * @param text the text, {@code {0}} what the reader uses, {@code {1}} the limit
     * @since 1.1.0-RC3
     */
    public void setStorageText(String text) {
        storageText.set(text);
    }

    // --- The chat settings -------------------------------------------------------------------------------------------

    /**
     * The tooltip and accessible text of the settings button at the end of the chat view's header, which opens the
     * settings of the room, <i>Chat settings</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty chatSettingsTextProperty() {
        return chatSettingsText;
    }

    /**
     * Returns the tooltip and accessible text of the settings button.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getChatSettingsText() {
        return chatSettingsText.get();
    }

    /**
     * Sets the tooltip and accessible text of the settings button.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setChatSettingsText(String text) {
        chatSettingsText.set(text);
    }

    /**
     * The title of the dialog of a room's settings, <i>Chat settings: {0}</i> by default: {@code {0}} the room's
     * title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty chatSettingsTitleTextProperty() {
        return chatSettingsTitleText;
    }

    /**
     * Returns the title of the dialog of a room's settings.
     *
     * @return the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public String getChatSettingsTitleText() {
        return chatSettingsTitleText.get();
    }

    /**
     * Sets the title of the dialog of a room's settings.
     *
     * @param text the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public void setChatSettingsTitleText(String text) {
        chatSettingsTitleText.set(text);
    }

    /**
     * The name of the setting in the dialog of a room's settings that says how the room saves its files, <i>Save
     * files</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFilesTextProperty() {
        return saveFilesText;
    }

    /**
     * Returns the name of the setting how a room saves its files.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSaveFilesText() {
        return saveFilesText.get();
    }

    /**
     * Sets the name of the setting how a room saves its files.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSaveFilesText(String text) {
        saveFilesText.set(text);
    }

    /**
     * The choice in the dialog of a room's settings to ask where to save each file ({@link ChatSaveMode#ASK}), <i>Ask
     * each time</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty askEachTimeTextProperty() {
        return askEachTimeText;
    }

    /**
     * Returns the choice to ask where to save each file.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getAskEachTimeText() {
        return askEachTimeText.get();
    }

    /**
     * Sets the choice to ask where to save each file.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setAskEachTimeText(String text) {
        askEachTimeText.set(text);
    }

    /**
     * The choice in the dialog of a room's settings to save the files into the folder below it
     * ({@link ChatSaveMode#FOLDER}), <i>Into this folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty intoFolderTextProperty() {
        return intoFolderText;
    }

    /**
     * Returns the choice to save the files into a folder.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getIntoFolderText() {
        return intoFolderText.get();
    }

    /**
     * Sets the choice to save the files into a folder.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setIntoFolderText(String text) {
        intoFolderText.set(text);
    }

    /**
     * The name of the sound <i>Ping</i>, which the reader chooses in the dialog of a room's settings, <i>Ping</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty pingSoundTextProperty() {
        return pingSoundText;
    }

    /**
     * Returns the name of the sound <i>Ping</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getPingSoundText() {
        return pingSoundText.get();
    }

    /**
     * Sets the name of the sound <i>Ping</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setPingSoundText(String text) {
        pingSoundText.set(text);
    }

    /**
     * The name of the sound <i>Bell</i>, which the reader chooses in the dialog of a room's settings, <i>Bell</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty bellSoundTextProperty() {
        return bellSoundText;
    }

    /**
     * Returns the name of the sound <i>Bell</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getBellSoundText() {
        return bellSoundText.get();
    }

    /**
     * Sets the name of the sound <i>Bell</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setBellSoundText(String text) {
        bellSoundText.set(text);
    }

    /**
     * The name of the sound <i>Knock</i>, which the reader chooses in the dialog of a room's settings, <i>Knock</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty knockSoundTextProperty() {
        return knockSoundText;
    }

    /**
     * Returns the name of the sound <i>Knock</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getKnockSoundText() {
        return knockSoundText.get();
    }

    /**
     * Sets the name of the sound <i>Knock</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setKnockSoundText(String text) {
        knockSoundText.set(text);
    }

    /**
     * The name of the sound <i>Drop</i>, which the reader chooses in the dialog of a room's settings, <i>Drop</i>
     * by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dropSoundTextProperty() {
        return dropSoundText;
    }

    /**
     * Returns the name of the sound <i>Drop</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDropSoundText() {
        return dropSoundText.get();
    }

    /**
     * Sets the name of the sound <i>Drop</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDropSoundText(String text) {
        dropSoundText.set(text);
    }

    /**
     * The name of the long version of the sound <i>Ping</i>, which plays it twice in a row, three times, and which
     * the reader chooses in the dialog of a room's settings, <i>Ping (long)</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty pingLongSoundTextProperty() {
        return pingLongSoundText;
    }

    /**
     * Returns the name of the long version of the sound <i>Ping</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getPingLongSoundText() {
        return pingLongSoundText.get();
    }

    /**
     * Sets the name of the long version of the sound <i>Ping</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setPingLongSoundText(String text) {
        pingLongSoundText.set(text);
    }

    /**
     * The name of the long version of the sound <i>Bell</i>, which plays it twice in a row, three times, and which
     * the reader chooses in the dialog of a room's settings, <i>Bell (long)</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty bellLongSoundTextProperty() {
        return bellLongSoundText;
    }

    /**
     * Returns the name of the long version of the sound <i>Bell</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getBellLongSoundText() {
        return bellLongSoundText.get();
    }

    /**
     * Sets the name of the long version of the sound <i>Bell</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setBellLongSoundText(String text) {
        bellLongSoundText.set(text);
    }

    /**
     * The name of the long version of the sound <i>Knock</i>, which plays it twice in a row, three times, and which
     * the reader chooses in the dialog of a room's settings, <i>Knock (long)</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty knockLongSoundTextProperty() {
        return knockLongSoundText;
    }

    /**
     * Returns the name of the long version of the sound <i>Knock</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getKnockLongSoundText() {
        return knockLongSoundText.get();
    }

    /**
     * Sets the name of the long version of the sound <i>Knock</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setKnockLongSoundText(String text) {
        knockLongSoundText.set(text);
    }

    /**
     * The name of the long version of the sound <i>Drop</i>, which plays it twice in a row, three times, and which
     * the reader chooses in the dialog of a room's settings, <i>Drop (long)</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dropLongSoundTextProperty() {
        return dropLongSoundText;
    }

    /**
     * Returns the name of the long version of the sound <i>Drop</i>.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDropLongSoundText() {
        return dropLongSoundText.get();
    }

    /**
     * Sets the name of the long version of the sound <i>Drop</i>.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDropLongSoundText(String text) {
        dropLongSoundText.set(text);
    }

    /**
     * The name of the shipped ring tone, a telephone's ring that repeats while something rings for the reader
     * ({@link ChatSound#ring(ChatTexts)}), <i>Ring</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty ringSoundTextProperty() {
        return ringSoundText;
    }

    /**
     * Returns the name of the shipped ring tone.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRingSoundText() {
        return ringSoundText.get();
    }

    /**
     * Sets the name of the shipped ring tone.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRingSoundText(String text) {
        ringSoundText.set(text);
    }

    /**
     * The text of the heading of the block in the dialog of a room's settings that holds the room's sound and its
     * volume, <i>Notification sound</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty notificationSoundTextProperty() {
        return notificationSoundText;
    }

    /**
     * Returns the text of the heading of the block in the dialog of a room's settings that holds the room's sound and
     * its volume.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNotificationSoundText() {
        return notificationSoundText.get();
    }

    /**
     * Sets the text of the heading of the block in the dialog of a room's settings that holds the room's sound and its
     * volume.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNotificationSoundText(String text) {
        notificationSoundText.set(text);
    }

    /**
     * The text of the entry of the dropdown in the dialog of a room's settings that keeps the room silent ({@link
     * ChatSound#NONE}), <i>No sound</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty noSoundTextProperty() {
        return noSoundText;
    }

    /**
     * Returns the text of the entry of the dropdown in the dialog of a room's settings that keeps the room silent
     * ({@link ChatSound#NONE}).
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNoSoundText() {
        return noSoundText.get();
    }

    /**
     * Sets the text of the entry of the dropdown in the dialog of a room's settings that keeps the room silent ({@link
     * ChatSound#NONE}).
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNoSoundText(String text) {
        noSoundText.set(text);
    }

    /**
     * The text of the label of the volume in the dialog of a room's settings, <i>Volume</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty volumeTextProperty() {
        return volumeText;
    }

    /**
     * Returns the text of the label of the volume in the dialog of a room's settings.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getVolumeText() {
        return volumeText.get();
    }

    /**
     * Sets the text of the label of the volume in the dialog of a room's settings.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setVolumeText(String text) {
        volumeText.set(text);
    }

    /**
     * The text of the line in the dialog of a room's settings that says that the reader has turned every sound off
     * ({@link ChatModel#soundsOffProperty()}), <i>Every sound is off at the moment.</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty soundsOffTextProperty() {
        return soundsOffText;
    }

    /**
     * Returns the text of the line in the dialog of a room's settings that says that the reader has turned every sound
     * off ({@link ChatModel#soundsOffProperty()}).
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSoundsOffText() {
        return soundsOffText.get();
    }

    /**
     * Sets the text of the line in the dialog of a room's settings that says that the reader has turned every sound off
     * ({@link ChatModel#soundsOffProperty()}).
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSoundsOffText(String text) {
        soundsOffText.set(text);
    }

    /**
     * The text of the switch in the chat list that turns every sound off ({@link ChatModel#soundsOffProperty()}),
     * <i>All sounds off</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty allSoundsOffTextProperty() {
        return allSoundsOffText;
    }

    /**
     * Returns the text of the switch that turns every sound off.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getAllSoundsOffText() {
        return allSoundsOffText.get();
    }

    /**
     * Sets the text of the switch that turns every sound off.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setAllSoundsOffText(String text) {
        allSoundsOffText.set(text);
    }

    /**
     * What the empty folder field in the dialog of a room's settings says, <i>Choose a folder</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFolderPromptTextProperty() {
        return saveFolderPromptText;
    }

    /**
     * Returns what the empty folder field says.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSaveFolderPromptText() {
        return saveFolderPromptText.get();
    }

    /**
     * Sets what the empty folder field says.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSaveFolderPromptText(String text) {
        saveFolderPromptText.set(text);
    }

    /**
     * The tooltip and accessible text of the browse icon in the folder field of the dialog of a room's settings, which
     * opens the platform's dialog for a folder, also by Alt+Down in the field, <i>Browse&hellip; (Alt+Down)</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty browseFolderTextProperty() {
        return browseFolderText;
    }

    /**
     * Returns the tooltip of the folder field's browse icon.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getBrowseFolderText() {
        return browseFolderText.get();
    }

    /**
     * Sets the tooltip of the folder field's browse icon.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setBrowseFolderText(String text) {
        browseFolderText.set(text);
    }

    /**
     * The title of the platform's dialog for a folder that the folder field in the dialog of a room's settings opens,
     * <i>Folder for the files of {0}</i> by default: {@code {0}} the room's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty saveFolderTitleTextProperty() {
        return saveFolderTitleText;
    }

    /**
     * Returns the title of the dialog for the room's folder.
     *
     * @return the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public String getSaveFolderTitleText() {
        return saveFolderTitleText.get();
    }

    /**
     * Sets the title of the dialog for the room's folder.
     *
     * @param text the text, {@code {0}} the room's title
     * @since 1.1.0-RC3
     */
    public void setSaveFolderTitleText(String text) {
        saveFolderTitleText.set(text);
    }

    /**
     * The button of the dialog of a room's settings that writes the setting to the room, its default button,
     * <i>OK</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty applySettingsTextProperty() {
        return applySettingsText;
    }

    /**
     * Returns the button that writes a room's settings.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getApplySettingsText() {
        return applySettingsText.get();
    }

    /**
     * Sets the button that writes a room's settings.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setApplySettingsText(String text) {
        applySettingsText.set(text);
    }

    /**
     * The button of the dialog of a room's settings that closes it and leaves the room's save setting as it was, also
     * by Escape, <i>Cancel</i> by default. It shows while the dialog holds the save setting; the members' and the
     * room's actions apply at once and stay applied.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty cancelSettingsTextProperty() {
        return cancelSettingsText;
    }

    /**
     * Returns the button that closes the dialog of a room's settings unchanged.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCancelSettingsText() {
        return cancelSettingsText.get();
    }

    /**
     * Sets the button that closes the dialog of a room's settings unchanged.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCancelSettingsText(String text) {
        cancelSettingsText.set(text);
    }

    /**
     * The one button of the dialog of a room's settings while it holds no save setting, only the members and the
     * room's actions, which apply at once: it closes the dialog, also by Enter and Escape, <i>Close</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty closeSettingsTextProperty() {
        return closeSettingsText;
    }

    /**
     * Returns the button that closes the dialog of a room's settings without a save setting.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCloseSettingsText() {
        return closeSettingsText.get();
    }

    /**
     * Sets the button that closes the dialog of a room's settings without a save setting.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCloseSettingsText(String text) {
        closeSettingsText.set(text);
    }

    // --- Sizes, speeds, durations and times --------------------------------------------------------------------------

    /**
     * A size below a kilobyte, <i>{0} B</i> by default: {@code {0}} the number of bytes, such as <i>512</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty bytesTextProperty() {
        return bytesText;
    }

    /**
     * Returns a size below a kilobyte.
     *
     * @return the text, {@code {0}} the number of bytes
     * @since 1.1.0-RC3
     */
    public String getBytesText() {
        return bytesText.get();
    }

    /**
     * Sets a size below a kilobyte.
     *
     * @param text the text, {@code {0}} the number of bytes
     * @since 1.1.0-RC3
     */
    public void setBytesText(String text) {
        bytesText.set(text);
    }

    /**
     * A size in kilobytes, a thousand bytes each, <i>{0} KB</i> by default: {@code {0}} the number, with one decimal
     * below 10, such as <i>4.8</i> or <i>18</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty kilobytesTextProperty() {
        return kilobytesText;
    }

    /**
     * Returns a size in kilobytes.
     *
     * @return the text, {@code {0}} the number of kilobytes
     * @since 1.1.0-RC3
     */
    public String getKilobytesText() {
        return kilobytesText.get();
    }

    /**
     * Sets a size in kilobytes.
     *
     * @param text the text, {@code {0}} the number of kilobytes
     * @since 1.1.0-RC3
     */
    public void setKilobytesText(String text) {
        kilobytesText.set(text);
    }

    /**
     * A size in megabytes, a thousand kilobytes each, <i>{0} MB</i> by default: {@code {0}} the number, with one
     * decimal below 10.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty megabytesTextProperty() {
        return megabytesText;
    }

    /**
     * Returns a size in megabytes.
     *
     * @return the text, {@code {0}} the number of megabytes
     * @since 1.1.0-RC3
     */
    public String getMegabytesText() {
        return megabytesText.get();
    }

    /**
     * Sets a size in megabytes.
     *
     * @param text the text, {@code {0}} the number of megabytes
     * @since 1.1.0-RC3
     */
    public void setMegabytesText(String text) {
        megabytesText.set(text);
    }

    /**
     * A size in gigabytes, a thousand megabytes each, <i>{0} GB</i> by default: {@code {0}} the number, with one
     * decimal below 10.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty gigabytesTextProperty() {
        return gigabytesText;
    }

    /**
     * Returns a size in gigabytes.
     *
     * @return the text, {@code {0}} the number of gigabytes
     * @since 1.1.0-RC3
     */
    public String getGigabytesText() {
        return gigabytesText.get();
    }

    /**
     * Sets a size in gigabytes.
     *
     * @param text the text, {@code {0}} the number of gigabytes
     * @since 1.1.0-RC3
     */
    public void setGigabytesText(String text) {
        gigabytesText.set(text);
    }

    /**
     * A size in terabytes, a thousand gigabytes each, <i>{0} TB</i> by default: {@code {0}} the number, with one
     * decimal below 10.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty terabytesTextProperty() {
        return terabytesText;
    }

    /**
     * Returns a size in terabytes.
     *
     * @return the text, {@code {0}} the number of terabytes
     * @since 1.1.0-RC3
     */
    public String getTerabytesText() {
        return terabytesText.get();
    }

    /**
     * Sets a size in terabytes.
     *
     * @param text the text, {@code {0}} the number of terabytes
     * @since 1.1.0-RC3
     */
    public void setTerabytesText(String text) {
        terabytesText.set(text);
    }

    /**
     * A size in petabytes, a thousand terabytes each, <i>{0} PB</i> by default: {@code {0}} the number, with one
     * decimal below 10.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty petabytesTextProperty() {
        return petabytesText;
    }

    /**
     * Returns a size in petabytes.
     *
     * @return the text, {@code {0}} the number of petabytes
     * @since 1.1.0-RC3
     */
    public String getPetabytesText() {
        return petabytesText.get();
    }

    /**
     * Sets a size in petabytes.
     *
     * @param text the text, {@code {0}} the number of petabytes
     * @since 1.1.0-RC3
     */
    public void setPetabytesText(String text) {
        petabytesText.set(text);
    }

    /**
     * A transfer's speed, <i>{0}/s</i> by default: {@code {0}} the size moved in a second, written as a size, such as
     * <i>2.5 MB</i>.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty speedTextProperty() {
        return speedText;
    }

    /**
     * Returns a transfer's speed.
     *
     * @return the text, {@code {0}} the size moved in a second
     * @since 1.1.0-RC3
     */
    public String getSpeedText() {
        return speedText.get();
    }

    /**
     * Sets a transfer's speed.
     *
     * @param text the text, {@code {0}} the size moved in a second
     * @since 1.1.0-RC3
     */
    public void setSpeedText(String text) {
        speedText.set(text);
    }

    /**
     * A duration below a minute, <i>{0} s</i> by default: {@code {0}} the seconds, rounded up.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty secondsTextProperty() {
        return secondsText;
    }

    /**
     * Returns a duration below a minute.
     *
     * @return the text, {@code {0}} the seconds
     * @since 1.1.0-RC3
     */
    public String getSecondsText() {
        return secondsText.get();
    }

    /**
     * Sets a duration below a minute.
     *
     * @param text the text, {@code {0}} the seconds
     * @since 1.1.0-RC3
     */
    public void setSecondsText(String text) {
        secondsText.set(text);
    }

    /**
     * A duration of whole minutes below an hour, <i>{0} min</i> by default: {@code {0}} the minutes.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty minutesTextProperty() {
        return minutesText;
    }

    /**
     * Returns a duration of whole minutes below an hour.
     *
     * @return the text, {@code {0}} the minutes
     * @since 1.1.0-RC3
     */
    public String getMinutesText() {
        return minutesText.get();
    }

    /**
     * Sets a duration of whole minutes below an hour.
     *
     * @param text the text, {@code {0}} the minutes
     * @since 1.1.0-RC3
     */
    public void setMinutesText(String text) {
        minutesText.set(text);
    }

    /**
     * A duration of minutes and seconds below an hour, <i>{0} min {1} s</i> by default: {@code {0}} the minutes, {@code
     * {1}} the seconds.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty minutesSecondsTextProperty() {
        return minutesSecondsText;
    }

    /**
     * Returns a duration of minutes and seconds below an hour.
     *
     * @return the text, {@code {0}} the minutes, {@code {1}} the seconds
     * @since 1.1.0-RC3
     */
    public String getMinutesSecondsText() {
        return minutesSecondsText.get();
    }

    /**
     * Sets a duration of minutes and seconds below an hour.
     *
     * @param text the text, {@code {0}} the minutes, {@code {1}} the seconds
     * @since 1.1.0-RC3
     */
    public void setMinutesSecondsText(String text) {
        minutesSecondsText.set(text);
    }

    /**
     * A duration of whole hours, <i>{0} h</i> by default: {@code {0}} the hours.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hoursTextProperty() {
        return hoursText;
    }

    /**
     * Returns a duration of whole hours.
     *
     * @return the text, {@code {0}} the hours
     * @since 1.1.0-RC3
     */
    public String getHoursText() {
        return hoursText.get();
    }

    /**
     * Sets a duration of whole hours.
     *
     * @param text the text, {@code {0}} the hours
     * @since 1.1.0-RC3
     */
    public void setHoursText(String text) {
        hoursText.set(text);
    }

    /**
     * A duration of hours and minutes, <i>{0} h {1} min</i> by default: {@code {0}} the hours, {@code {1}} the minutes.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hoursMinutesTextProperty() {
        return hoursMinutesText;
    }

    /**
     * Returns a duration of hours and minutes.
     *
     * @return the text, {@code {0}} the hours, {@code {1}} the minutes
     * @since 1.1.0-RC3
     */
    public String getHoursMinutesText() {
        return hoursMinutesText.get();
    }

    /**
     * Sets a duration of hours and minutes.
     *
     * @param text the text, {@code {0}} the hours, {@code {1}} the minutes
     * @since 1.1.0-RC3
     */
    public void setHoursMinutesText(String text) {
        hoursMinutesText.set(text);
    }

    /**
     * The pattern of a time of today, <i>HH:mm</i> by default, such as <i>14:32</i>: a pattern of {@link
     * java.time.format.DateTimeFormatter#ofPattern(String)}, in the computer's format locale. A pattern it does not
     * take shows the default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty timeFormatTextProperty() {
        return timeFormatText;
    }

    /**
     * Returns the pattern of a time of today.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTimeFormatText() {
        return timeFormatText.get();
    }

    /**
     * Sets the pattern of a time of today.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTimeFormatText(String text) {
        timeFormatText.set(text);
    }

    /**
     * The pattern of a time of another day than today, <i>d MMM yyyy, HH:mm</i> by default, such as <i>4 Mar 2025,
     * 18:30</i>: a pattern of {@link java.time.format.DateTimeFormatter#ofPattern(String)}, in the computer's format
     * locale. A pattern it does not take shows the default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty dateTimeFormatTextProperty() {
        return dateTimeFormatText;
    }

    /**
     * Returns the pattern of a time of another day.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getDateTimeFormatText() {
        return dateTimeFormatText.get();
    }

    /**
     * Sets the pattern of a time of another day.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setDateTimeFormatText(String text) {
        dateTimeFormatText.set(text);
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

    // --- Members and rooms -------------------------------------------------------------------------------------------

    /**
     * The heading of the members in a room's settings dialog, over the members and invitations the host gives,
     * <i>Members</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty membersTextProperty() {
        return membersText;
    }

    /**
     * Returns the heading of the members.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getMembersText() {
        return membersText.get();
    }

    /**
     * Sets the heading of the members.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setMembersText(String text) {
        membersText.set(text);
    }

    /**
     * The heading of the room's actions in a room's settings dialog, over the actions the host offers for the room as
     * a whole, such as <i>Rename</i> or <i>Leave room</i>, <i>Room</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty roomActionsTextProperty() {
        return roomActionsText;
    }

    /**
     * Returns the heading of the room's actions.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getRoomActionsText() {
        return roomActionsText.get();
    }

    /**
     * Sets the heading of the room's actions.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setRoomActionsText(String text) {
        roomActionsText.set(text);
    }

    /**
     * The label of the name field in the dialog of the chat list's <i>New room</i> and in the dialog of an action that
     * asks a name ({@link ChatAction.AskName}), <i>Name</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty nameTextProperty() {
        return nameText;
    }

    /**
     * Returns the label of a name field.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNameText() {
        return nameText.get();
    }

    /**
     * Sets the label of a name field.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNameText(String text) {
        nameText.set(text);
    }

    /**
     * The label over the persons in the dialog of an action that asks for persons ({@link ChatAction.AskPersons}),
     * <i>Choose the persons</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty choosePersonsTextProperty() {
        return choosePersonsText;
    }

    /**
     * Returns the label over the persons to choose.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getChoosePersonsText() {
        return choosePersonsText.get();
    }

    /**
     * Sets the label over the persons to choose.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setChoosePersonsText(String text) {
        choosePersonsText.set(text);
    }

    /**
     * The button that cancels the dialog of an action that asks first ({@link ChatAction.Confirm}, {@link
     * ChatAction.AskName}, {@link ChatAction.AskPersons}) and the dialog of the chat list's <i>New room</i>,
     * <i>Cancel</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty cancelActionTextProperty() {
        return cancelActionText;
    }

    /**
     * Returns the cancel button of the action dialogs.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCancelActionText() {
        return cancelActionText.get();
    }

    /**
     * Sets the cancel button of the action dialogs.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCancelActionText(String text) {
        cancelActionText.set(text);
    }

    /**
     * The tooltip and accessible text of the chat list's button <i>New room</i>, and the name of the list's command
     * that opens the same dialog, <i>New room</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newRoomTooltipTextProperty() {
        return newRoomTooltipText;
    }

    /**
     * Returns the tooltip of the button New room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewRoomTooltipText() {
        return newRoomTooltipText.get();
    }

    /**
     * Sets the tooltip of the button New room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewRoomTooltipText(String text) {
        newRoomTooltipText.set(text);
    }

    /**
     * The entry <i>New room...</i> of the chat list's context menu, which asks for a new room's name and the persons to
     * invite, <i>New room...</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newRoomTextProperty() {
        return newRoomText;
    }

    /**
     * Returns the context menu entry New room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewRoomText() {
        return newRoomText.get();
    }

    /**
     * Sets the context menu entry New room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewRoomText(String text) {
        newRoomText.set(text);
    }

    /**
     * The title of the dialog that asks for a new room's name and the persons to invite, <i>New room</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty newRoomTitleTextProperty() {
        return newRoomTitleText;
    }

    /**
     * Returns the title of the dialog of a new room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getNewRoomTitleText() {
        return newRoomTitleText.get();
    }

    /**
     * Sets the title of the dialog of a new room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setNewRoomTitleText(String text) {
        newRoomTitleText.set(text);
    }

    /**
     * The label over the persons in the dialog of a new room, those the host offers to invite, <i>Invite</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty invitePersonsTextProperty() {
        return invitePersonsText;
    }

    /**
     * Returns the label over the persons to invite.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getInvitePersonsText() {
        return invitePersonsText.get();
    }

    /**
     * Sets the label over the persons to invite.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setInvitePersonsText(String text) {
        invitePersonsText.set(text);
    }

    /**
     * The button of the dialog of a new room that hands the name and the persons chosen to the host, <i>Create</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty createRoomTextProperty() {
        return createRoomText;
    }

    /**
     * Returns the button that creates a new room.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCreateRoomText() {
        return createRoomText.get();
    }

    /**
     * Sets the button that creates a new room.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCreateRoomText(String text) {
        createRoomText.set(text);
    }

    // --- Secrets ----------------------------------------------------------------------------------------------------

    /**
     * The button beside a hidden secret's stars that shows its value for a while, <i>Show</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showSecretButtonTextProperty() {
        return showSecretButtonText;
    }

    /**
     * Returns the button that shows a secret's value.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowSecretButtonText() {
        return showSecretButtonText.get();
    }

    /**
     * Sets the button that shows a secret's value.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowSecretButtonText(String text) {
        showSecretButtonText.set(text);
    }

    /**
     * The button beside a revealed secret's value that hides it again at once, <i>Hide</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hideSecretButtonTextProperty() {
        return hideSecretButtonText;
    }

    /**
     * Returns the button that hides a secret's value.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getHideSecretButtonText() {
        return hideSecretButtonText.get();
    }

    /**
     * Sets the button that hides a secret's value.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setHideSecretButtonText(String text) {
        hideSecretButtonText.set(text);
    }

    /**
     * What a screen reader says of a hidden secret without a label, in place of its stars, <i>Secret, hidden</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hiddenSecretTextProperty() {
        return hiddenSecretText;
    }

    /**
     * Returns what a screen reader says of a hidden secret without a label.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getHiddenSecretText() {
        return hiddenSecretText.get();
    }

    /**
     * Sets what a screen reader says of a hidden secret without a label.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setHiddenSecretText(String text) {
        hiddenSecretText.set(text);
    }

    /**
     * What a screen reader says of a hidden secret with a label, in place of its stars, <i>Secret {0}, hidden</i> by
     * default, the label for {@code {0}}. It never says the value.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hiddenLabelledSecretTextProperty() {
        return hiddenLabelledSecretText;
    }

    /**
     * Returns what a screen reader says of a hidden secret with a label.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getHiddenLabelledSecretText() {
        return hiddenLabelledSecretText.get();
    }

    /**
     * Sets what a screen reader says of a hidden secret with a label.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setHiddenLabelledSecretText(String text) {
        hiddenLabelledSecretText.set(text);
    }

    /**
     * The entry of a secret's context menu, and the tooltip and accessible text of its copy button, that put the
     * secret's value on the clipboard until it is cleared, <i>Copy secret</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty copySecretTextProperty() {
        return copySecretText;
    }

    /**
     * Returns the entry and the button that copy a secret.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getCopySecretText() {
        return copySecretText.get();
    }

    /**
     * Sets the entry and the button that copy a secret.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setCopySecretText(String text) {
        copySecretText.set(text);
    }

    /**
     * What a secret's copy button says while the clipboard holds the secret: <i>Cleared in {0} s</i> by default, with
     * {@code {0}} the whole seconds until the clipboard is cleared.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty secretClearedInTextProperty() {
        return secretClearedInText;
    }

    /**
     * Returns what a secret's copy button says until the clipboard is cleared.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSecretClearedInText() {
        return secretClearedInText.get();
    }

    /**
     * Sets what a secret's copy button says until the clipboard is cleared.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSecretClearedInText(String text) {
        secretClearedInText.set(text);
    }

    /**
     * The input's mode for a secret, such as a password, beside <i>Text</i> and <i>Code</i>, shown while the view's
     * {@code onSendSecret} is set: <i>Secret</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty secretModeTextProperty() {
        return secretModeText;
    }

    /**
     * Returns the input's mode for a secret.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSecretModeText() {
        return secretModeText.get();
    }

    /**
     * Sets the input's mode for a secret.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSecretModeText(String text) {
        secretModeText.set(text);
    }

    /**
     * What the empty field of a secret's label says, also its accessible text: <i>Label (optional)</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty secretLabelPromptTextProperty() {
        return secretLabelPromptText;
    }

    /**
     * Returns what the empty field of a secret's label says.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSecretLabelPromptText() {
        return secretLabelPromptText.get();
    }

    /**
     * Sets what the empty field of a secret's label says.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSecretLabelPromptText(String text) {
        secretLabelPromptText.set(text);
    }

    /**
     * What the empty field of a secret's value says, also its accessible text: <i>Write a secret for {0}</i> by
     * default, with {@code {0}} the open room's title.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty secretPromptTextProperty() {
        return secretPromptText;
    }

    /**
     * Returns what the empty field of a secret's value says.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getSecretPromptText() {
        return secretPromptText.get();
    }

    /**
     * Sets what the empty field of a secret's value says.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setSecretPromptText(String text) {
        secretPromptText.set(text);
    }

    /**
     * The tooltip and accessible text of the eye beside a secret's field while the field shows dots: <i>Show the
     * secret</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty showSecretEyeTextProperty() {
        return showSecretEyeText;
    }

    /**
     * Returns the eye's text while the field shows dots.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getShowSecretEyeText() {
        return showSecretEyeText.get();
    }

    /**
     * Sets the eye's text while the field shows dots.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setShowSecretEyeText(String text) {
        showSecretEyeText.set(text);
    }

    /**
     * The tooltip and accessible text of the eye beside a secret's field while the field shows the plain text: <i>Hide
     * the secret</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty hideSecretEyeTextProperty() {
        return hideSecretEyeText;
    }

    /**
     * Returns the eye's text while the field shows the plain text.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getHideSecretEyeText() {
        return hideSecretEyeText.get();
    }

    /**
     * Sets the eye's text while the field shows the plain text.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setHideSecretEyeText(String text) {
        hideSecretEyeText.set(text);
    }

    /**
     * The label of the switch that takes the spaces and line breaks at the start and the end of a secret's value away
     * on sending, also the switch's accessible text: <i>Trim spaces</i> by default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty trimSecretTextProperty() {
        return trimSecretText;
    }

    /**
     * Returns the label of the trim switch.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTrimSecretText() {
        return trimSecretText.get();
    }

    /**
     * Sets the label of the trim switch.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTrimSecretText(String text) {
        trimSecretText.set(text);
    }

    /**
     * The tooltip of the trim switch: <i>Remove spaces and line breaks at the start and the end when sending</i> by
     * default.
     *
     * @return the property of the text
     * @since 1.1.0-RC3
     */
    public StringProperty trimSecretHintTextProperty() {
        return trimSecretHintText;
    }

    /**
     * Returns the tooltip of the trim switch.
     *
     * @return the text
     * @since 1.1.0-RC3
     */
    public String getTrimSecretHintText() {
        return trimSecretHintText.get();
    }

    /**
     * Sets the tooltip of the trim switch.
     *
     * @param text the text
     * @since 1.1.0-RC3
     */
    public void setTrimSecretHintText(String text) {
        trimSecretHintText.set(text);
    }
}
