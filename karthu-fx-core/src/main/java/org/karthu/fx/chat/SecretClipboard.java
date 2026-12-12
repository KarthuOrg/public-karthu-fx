package org.karthu.fx.chat;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.DataFormat;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The one place of the chat view that puts a secret's value on the clipboard: the copy button of a secret's card and
 * the context menu's <i>Copy secret</i> go through it. It puts the value as plain text, and beside it the marks that
 * keep it out of the clipboard histories, as password managers set them: for Windows
 * {@code ExcludeClipboardContentFromMonitorProcessing}, {@code CanIncludeInClipboardHistory} and
 * {@code CanUploadToCloudClipboard}, each four zero bytes, which keep it out of the clipboard history (Win+V) and the
 * cloud clipboard; for KDE {@code x-kde-passwordManagerHint} with {@code secret}, which keeps it out of Klipper's
 * history. JavaFX hands a custom format's bytes to the platform unchanged only from a heap {@link ByteBuffer}, so each
 * mark is one. macOS gets no mark: JavaFX cannot write the marks its clipboard managers read.
 *
 * <p>It remembers the value it put, and after the view's {@linkplain ChatView#secretClipboardTimeProperty() clipboard
 * time}, on the view's clock, and when the window it was copied in is hidden, also after the view left that window, it
 * clears the clipboard, only while the clipboard still holds that value, whatever line breaks the platform gives it
 * back with: what the reader copied meanwhile stays. Until then the copied message's card counts down the seconds. A
 * second copy starts the time anew, and follows the window it is made in. It writes nothing about a secret anywhere
 * else.
 */
final class SecretClipboard {

    /** The Windows mark that keeps the content from clipboard monitors, its history among them. */
    static final DataFormat EXCLUDE_FROM_MONITORS = format("ExcludeClipboardContentFromMonitorProcessing");
    /** The Windows mark that keeps the content out of the clipboard history, given as zero. */
    static final DataFormat NOT_IN_HISTORY = format("CanIncludeInClipboardHistory");
    /** The Windows mark that keeps the content out of the cloud clipboard, given as zero. */
    static final DataFormat NOT_TO_CLOUD = format("CanUploadToCloudClipboard");
    /** KDE's mark of a password manager's content, given as {@code secret}, which Klipper leaves out of its history. */
    static final DataFormat PASSWORD_MANAGER_HINT = format("x-kde-passwordManagerHint");

    private static final byte[] ZERO = {0, 0, 0, 0};
    private static final byte[] SECRET = "secret".getBytes(StandardCharsets.US_ASCII);
    private static final Duration SECOND = Duration.ofSeconds(1);

    private final ChatView view;
    /** The message whose secret the clipboard holds until it is cleared; null while none. */
    private final ObjectProperty<ChatMessage> copied = new SimpleObjectProperty<>(this, "copied");
    /** The whole seconds until the clipboard is cleared, while a secret is on it. */
    private final IntegerProperty secondsLeft = new SimpleIntegerProperty(this, "secondsLeft");
    /** The value put on the clipboard, null while none waits for its clearing. */
    private String value;
    private Runnable cancelClearing = () -> { };
    private Runnable cancelTick = () -> { };
    /** Clears the clipboard when the window the secret was copied in is hidden. */
    private final EventHandler<WindowEvent> windowHidden = event -> clearIfHeld();
    /**
     * The window the secret was copied in, whose hiding clears the clipboard, null while none waits: kept until the
     * clearing, also when the view leaves it, since a program that shows another page in the chat's place still
     * closes that window.
     */
    private Window copiedIn;

    SecretClipboard(ChatView view) {
        this.view = view;
    }

    /**
     * The format of an identifier the clipboard knows: JavaFX's own when it knows the identifier already, since a
     * format exists once per run, else a new one.
     */
    static DataFormat format(String identifier) {
        DataFormat known = DataFormat.lookupMimeType(identifier);
        return known != null ? known : new DataFormat(identifier);
    }

    /** The message whose secret waits on the clipboard for its clearing, null while none. */
    ReadOnlyObjectProperty<ChatMessage> copiedProperty() {
        return copied;
    }

    /** The whole seconds until the clipboard is cleared, while a secret waits on it. */
    ReadOnlyIntegerProperty secondsLeftProperty() {
        return secondsLeft;
    }

    /** The whole seconds a countdown of a time starts with: the time rounded up, at least one. */
    static int seconds(Duration time) {
        return (int) Math.max(1, (time.toMillis() + 999) / 1000);
    }

    /**
     * The whole seconds until the clipboard is cleared of a message's secret, which its card counts down: at least one
     * while the secret waits on the clipboard, else none.
     */
    int secondsLeft(ChatMessage message) {
        return message != null && copied.get() == message ? secondsLeft.get() : 0;
    }

    /**
     * Puts the secret of a message on the clipboard with its marks and starts the time until the clearing anew; nothing
     * for a message that is no secret or is deleted.
     */
    void copy(ChatMessage message) {
        if (message.getDeletedAt() != null || !(message.getContent() instanceof ChatContent.Secret secret)) {
            return;
        }
        Map<DataFormat, Object> content = new LinkedHashMap<>();
        content.put(DataFormat.PLAIN_TEXT, secret.value());
        content.put(EXCLUDE_FROM_MONITORS, ByteBuffer.wrap(ZERO.clone()));
        content.put(NOT_IN_HISTORY, ByteBuffer.wrap(ZERO.clone()));
        content.put(NOT_TO_CLOUD, ByteBuffer.wrap(ZERO.clone()));
        content.put(PASSWORD_MANAGER_HINT, ByteBuffer.wrap(SECRET.clone()));
        stopTimers();
        view.clipboard().setContent(content);
        value = secret.value();
        Duration time = view.effectiveSecretClipboardTime();
        secondsLeft.set(seconds(time));
        copied.set(message);
        cancelClearing = view.clock().after(time, this::clearIfHeld);
        scheduleTick();
        Scene scene = view.getScene();
        clearWhenHidden(scene == null ? null : scene.getWindow());
    }

    /** Clears the clipboard now if it still holds the secret, as when the window it was copied in is hidden. */
    void clearIfHeld() {
        stopTimers();
        clearWhenHidden(null);
        if (value != null && sameText(value, view.clipboard().getString())) {
            view.clipboard().clear();
        }
        value = null;
        copied.set(null);
        secondsLeft.set(0);
    }

    /**
     * Whether the clipboard's text is the value put: the same text, whatever line breaks the platform gave it back
     * with, as Windows gives {@code \r\n}.
     */
    private static boolean sameText(String value, String held) {
        return held != null
                && ChatFormat.replaceLineBreaks(value, "\n").equals(ChatFormat.replaceLineBreaks(held, "\n"));
    }

    /** Moves the clearing at a window's hiding to another window, or to none. */
    private void clearWhenHidden(Window window) {
        if (copiedIn != null) {
            copiedIn.removeEventHandler(WindowEvent.WINDOW_HIDDEN, windowHidden);
        }
        copiedIn = window;
        if (window != null) {
            window.addEventHandler(WindowEvent.WINDOW_HIDDEN, windowHidden);
        }
    }

    /** Counts a second down, until the last one, which the clearing ends. */
    private void scheduleTick() {
        if (secondsLeft.get() > 1) {
            cancelTick = view.clock().after(SECOND, () -> {
                secondsLeft.set(secondsLeft.get() - 1);
                scheduleTick();
            });
        }
    }

    private void stopTimers() {
        cancelClearing.run();
        cancelTick.run();
        cancelClearing = () -> { };
        cancelTick = () -> { };
    }
}
