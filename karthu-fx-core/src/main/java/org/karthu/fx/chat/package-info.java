/**
 * A chat in which people talk to each other: the {@link org.karthu.fx.chat.ChatList} of the reader's conversations
 * with the reader's switch <i>Show me online</i>, made to lie in a side bar's tab; the
 * {@link org.karthu.fx.chat.ChatView}, which shows one conversation as cards, others' messages on the left and the
 * reader's own on the right, each rendered as Markdown; the {@link org.karthu.fx.chat.ChatRingBar} of what rings for
 * the reader, made for a view and placed by the host above its window; and the shared model the host feeds them: the
 * {@link org.karthu.fx.chat.ChatModel} with the reader, the rooms and the open room, its
 * {@linkplain org.karthu.fx.chat.ChatPerson persons}, {@linkplain org.karthu.fx.chat.ChatRoom rooms} of a
 * {@linkplain org.karthu.fx.chat.ChatRoomKind kind}, {@linkplain org.karthu.fx.chat.ChatMessage messages} with their
 * {@linkplain org.karthu.fx.chat.ChatContent content}, a text, a secret or a ring, the message a reply
 * {@linkplain org.karthu.fx.chat.ChatReplyTo answers}, the
 * {@linkplain org.karthu.fx.chat.ChatReaction reactions} people gave them and the
 * {@linkplain org.karthu.fx.chat.ChatRingAnswer answers} to a ring, the
 * {@linkplain org.karthu.fx.chat.ChatImportance importance} of a message its author marked, what
 * {@linkplain org.karthu.fx.chat.ChatRinging rings} for the reader now, their
 * {@linkplain org.karthu.fx.chat.ChatFile files} with the {@linkplain org.karthu.fx.chat.ChatTransfer state} of a
 * transfer and the {@linkplain org.karthu.fx.chat.ChatFileGroup group} of the files sent together, the
 * {@linkplain org.karthu.fx.chat.ChatArrivingFile files another device uploads}, a room's
 * {@linkplain org.karthu.fx.chat.ChatLine lines} between the messages, its
 * {@linkplain org.karthu.fx.chat.ChatNotice notice} in the input's place and its
 * {@linkplain org.karthu.fx.chat.ChatMemberLine member lines}, the {@linkplain org.karthu.fx.chat.ChatAction actions}
 * the host offers in them, the further {@linkplain org.karthu.fx.chat.ChatFileSource sources of files} the host offers
 * at the view's paperclip, the {@linkplain org.karthu.fx.chat.ChatConnection connection} to the host's backend, the
 * {@linkplain org.karthu.fx.chat.ChatLayout layout} of the list's folders, and
 * {@linkplain org.karthu.fx.chat.ChatTexts every text} the components show.
 *
 * <p>The host creates the model objects, sets their properties from its backend and hands the same model to each
 * component. The components read the model, show every change at once, and report what the reader does in two
 * ways: through their handlers, such as the view's {@code onSend}, for what they offer of their own; and through the
 * {@linkplain org.karthu.fx.chat.ChatAction actions} the host puts into the model, a room's notice, member lines and
 * actions, for what the host offers room by room. The list writes only the open room, the reader's switch and the
 * layout of its folders, the view only a room's save mode and save folder. They store nothing. Every building block
 * inside them, a card or an avatar, stays internal.
 *
 * <p>Every component takes its look from the theme: apply it to the scene with
 * {@link org.karthu.fx.theme.ThemeManager#apply(javafx.scene.Scene)}. Like all JavaFX controls, the components and the
 * model are used on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
package org.karthu.fx.chat;
