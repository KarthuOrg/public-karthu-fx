package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

import java.time.Duration;

/**
 * The jump from a reply's quote to the original, and from the bar of the important messages to the message it shows,
 * which goes the same way: a click on the quote brings the original's card into view, in the
 * middle of the list unless it is wholly in view, and makes its bubble flash for a moment ({@code :flash}, timed on the
 * view's clock). The list takes the focus with the original's row as the row the keyboard goes on from, but no row shows
 * the focus until the reader's next key in the list, which then starts from the original.
 *
 * <p>An original that is not loaded, while the room has older messages and the view a handler to load them, makes the
 * jump load older pages one by one, as the search does, until the original is among the room's messages, and then jump.
 * Escape, the reader's scrolling, any key or mouse press in the list, another room or a new jump end the loading, as
 * they end the search's through older pages; a page that fails ends it too, and the row about older messages says
 * so. Without the handler, or with nothing older to load, a click on the quote of an original that is not there does
 * nothing.
 */
final class ReplyJump {

    /** How long the original's bubble flashes after the jump. */
    private static final Duration FLASH_TIME = Duration.ofMillis(1500);

    private final ChatView view;
    private final ListView<ConversationRow> messages;
    private final ConversationScroll scroll;
    /** The message whose bubble flashes, null while none does. */
    private final ReadOnlyObjectWrapper<ChatMessage> flashing = new ReadOnlyObjectWrapper<>(this, "flashing");
    /** Ends the flash before its time, null while nothing flashes. */
    private Runnable flashEnd;
    /** The loading of older pages for a jump, while it runs. */
    private final OlderPageLoop loading;
    /** The number of the original the loading looks for. */
    private long wanted;
    /** The row the list's focus moved to by a jump, which waits for the reader's next key to show; null for none. */
    private ConversationRow waitingFocus;

    ReplyJump(ChatView view, ListView<ConversationRow> messages, ConversationScroll scroll) {
        this.view = view;
        this.messages = messages;
        this.scroll = scroll;
        loading = new OlderPageLoop(view);
        messages.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            stopLoading();
            showWaitingFocus();
        });
        messages.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            stopLoading();
            waitingFocus = null;
        });
        messages.addEventFilter(ScrollEvent.SCROLL, event -> stopLoading());
        messages.focusedProperty().addListener(observable -> {
            if (!messages.isFocused()) {
                showWaitingFocus();
            }
        });
        view.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && loading.isRunning()) {
                stopLoading();
                event.consume();
            }
        });
    }

    /** The message whose bubble flashes after a jump, null while none does. */
    ReadOnlyObjectProperty<ChatMessage> flashingProperty() {
        return flashing.getReadOnlyProperty();
    }

    /** Another room opens, or none: a loading ends, and nothing flashes or waits there. */
    void open() {
        stopLoading();
        endFlash();
        waitingFocus = null;
    }

    /**
     * Jumps to the message of a number, a reply's original or an important message: to its card when it is loaded, else
     * after the older pages that bring it, while the room has older messages and the view a handler to load them; else
     * does nothing. A loading that runs ends.
     */
    void jump(long number) {
        stopLoading();
        ChatRoom room = view.getModel().getOpenRoom();
        if (room == null) {
            return;
        }
        ChatMessage original = ReplyQuote.loaded(room, number);
        if (original != null) {
            show(original);
        } else if (room.hasOlder() && view.getOnLoadOlder() != null) {
            wanted = number;
            loading.start(this::pageLoaded, () -> { }, () -> { });
        }
    }

    /**
     * A page loaded: the jump goes to the original when the page brought it, else on with the next page while the room
     * has older messages. A page that fails ends the jump, as the row about older messages says.
     */
    private boolean pageLoaded() {
        ChatRoom room = view.getModel().getOpenRoom();
        ChatMessage original = room == null ? null : ReplyQuote.loaded(room, wanted);
        if (original != null) {
            loading.stop();
            show(original);
            return false;
        }
        return room != null && room.hasOlder();
    }

    /** Ends a loading of older pages for a jump, if one runs; a page the view loads already still arrives. */
    private void stopLoading() {
        loading.stop();
    }

    /**
     * Brings the original's card into view, lets its bubble flash, and moves the list's focus to its row, which shows
     * it only at the reader's next key in the list.
     */
    private void show(ChatMessage original) {
        ConversationRow row = scroll.revealCard(original);
        endFlash();
        flashing.set(original);
        flashEnd = view.clock().after(FLASH_TIME, () -> {
            flashEnd = null;
            flashing.set(null);
        });
        if (row != null) {
            messages.requestFocus();
            messages.getFocusModel().focus(-1);
            waitingFocus = row;
        }
    }

    /** Ends the flash at once. */
    private void endFlash() {
        if (flashEnd != null) {
            flashEnd.run();
            flashEnd = null;
        }
        flashing.set(null);
    }

    /** The reader's next key in the list, or the list's focus going elsewhere: the focus shows on the jump's row. */
    private void showWaitingFocus() {
        if (waitingFocus != null) {
            int index = messages.getItems().indexOf(waitingFocus);
            waitingFocus = null;
            if (index >= 0) {
                messages.getFocusModel().focus(index);
            }
        }
    }
}
