package org.karthu.fx.chat;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.Instant;
import java.util.Objects;

/**
 * A line of a room's history between its messages: a text and a time, without an author, such as <i>Anna invited
 * Ben</i> or <i>Ben left the room</i>. The host creates it from what its backend tells about the room and puts it into
 * the room's {@linkplain ChatRoom#getLines() lines}; the chat view shows it centred in its place among the messages by
 * its time.
 *
 * <p>A line is no message: it never counts as unread by itself, has no context menu, and the search in the conversation
 * and the copying of a message leave it alone. Its {@linkplain #getTime() time} is fixed; its
 * {@linkplain #textProperty() text} is a property, which the view follows at once, as when the host translates it or a
 * person it names gets another name. A line cannot do without its text: {@link #setText(String)} refuses null, and a
 * binding of the property that gives null shows an empty line.
 *
 * <p>Like every model object of the chat, a line is changed by the host on the JavaFX Application Thread only.
 *
 * @since 1.1.0-RC3
 */
public class ChatLine {

    private final Instant time;
    private final StringProperty text = new SimpleStringProperty(this, "text");

    /**
     * Creates a line of a room's history.
     *
     * @param time when it happened, which places the line among the messages
     * @param text what happened, the host's words, such as <i>Anna invited Ben</i>
     * @throws NullPointerException when the time or the text is null
     * @since 1.1.0-RC3
     */
    public ChatLine(Instant time, String text) {
        this.time = Objects.requireNonNull(time, "time");
        this.text.set(Objects.requireNonNull(text, "text"));
    }

    /**
     * Returns when it happened, which never changes. The line stands after the room's messages sent at or before this
     * time and before the first sent after it, and shows the time in the time zone of the reader's computer, with the
     * date for another day, as a message's card does.
     *
     * @return the time
     * @since 1.1.0-RC3
     */
    public final Instant getTime() {
        return time;
    }

    /**
     * What happened, the host's words, shown in the middle of the line. A change shows at once.
     *
     * @return the text property
     * @since 1.1.0-RC3
     */
    public final StringProperty textProperty() {
        return text;
    }

    /**
     * Returns what happened.
     *
     * @return the text, the host's words
     * @since 1.1.0-RC3
     */
    public final String getText() {
        return text.get();
    }

    /**
     * Sets what happened.
     *
     * @param text the text, the host's words
     * @throws NullPointerException when the text is null
     * @since 1.1.0-RC3
     */
    public final void setText(String text) {
        this.text.set(Objects.requireNonNull(text, "text"));
    }

    /**
     * Returns a text that names the line by its time and text, for logs and tests.
     *
     * @return the line's time and text
     * @since 1.1.0-RC3
     */
    @Override
    public String toString() {
        return "ChatLine[" + time + ", " + getText() + "]";
    }
}
