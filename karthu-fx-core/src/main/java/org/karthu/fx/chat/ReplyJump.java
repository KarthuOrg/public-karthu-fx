package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * The jump from a reply's quote to the original: a click on the quote brings the original's card into view, in the
 * middle of the list unless it is wholly in view, and makes its bubble flash for a moment ({@code :flash}, timed on the
 * view's clock). The list takes the focus with the original's row as the row the keyboard goes on from, but no row shows
 * the focus until the reader's next key in the list, which then starts from the original.
 *
 * <p>An original that is not loaded, while the room has older messages and the view a handler to load them, makes the
 * jump load older pages one by one, as the search does, until the original is among the room's messages, and then jump.
 * Escape, the reader's scrolling, any key or mouse press in the list, another room or a new jump end the loading, as
 * they end the search's through older pages; a page that fails ends it too, and the row about older messages says so. Without the handler, or with nothing older to load, a
 * click on the quote of an original that is not there does nothing.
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
    /** The loading of older pages for a jump that runs, a token of its own; null while none runs. */
    private Object loading;
    /** The number of the original the loading looks for. */
    private long wanted;
    /** The row the list's focus moved to by a jump, which waits for the reader's next key to show; null for none. */
    private ConversationRow waitingFocus;

    ReplyJump(ChatView view, ListView<ConversationRow> messages, ConversationScroll scroll) {
        this.view = view;
        this.messages = messages;
        this.scroll = scroll;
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
            if (event.getCode() == KeyCode.ESCAPE && loading != null) {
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
     * Jumps from a reply's quote to the original: to its card when it is loaded, else after the older pages that bring
     * it, while the room has older messages and the view a handler to load them; else does nothing. A loading that runs
     * ends.
     */
    void jump(ChatMessage reply) {
        stopLoading();
        ChatRoom room = view.getModel().getOpenRoom();
        ChatReplyTo replyTo = reply.getReplyTo();
        if (room == null || replyTo == null) {
            return;
        }
        ChatMessage original = loaded(room, replyTo.number());
        if (original != null) {
            show(original);
        } else if (room.hasOlder() && view.getOnLoadOlder() != null) {
            Object load = new Object();
            loading = load;
            wanted = replyTo.number();
            loadPage(load);
        }
    }

    /** The message of a number among a room's loaded messages, null for none. */
    private static ChatMessage loaded(ChatRoom room, long number) {
        List<ChatMessage> loaded = room.getMessages();
        for (int i = loaded.size() - 1; i >= 0; i--) {
            if (loaded.get(i).getNumber() == number) {
                return loaded.get(i);
            }
        }
        return null;
    }

    /** Has the view load the next page of older messages for a jump, or takes the one it loads already. */
    private void loadPage(Object load) {
        CompletionStage<Void> page = view.olderMessages().load();
        if (page == null) {
            loading = null;
            return;
        }
        page.whenComplete((done, failure) -> pageLoaded(load, failure));
    }

    /**
     * A page loaded, or failed to, which ends the jump. After what the host handed to the JavaFX thread with its answer,
     * such as the page's messages, the jump goes to the original when it is there, else on with the next page while the
     * room has older messages.
     */
    private void pageLoaded(Object load, Throwable failure) {
        if (load != loading) {
            return;
        }
        if (failure != null) {
            loading = null;
            return;
        }
        Platform.runLater(() -> {
            ChatRoom room = view.getModel().getOpenRoom();
            if (load != loading || room == null) {
                return;
            }
            ChatMessage original = loaded(room, wanted);
            if (original != null) {
                loading = null;
                show(original);
            } else if (room.hasOlder()) {
                loadPage(load);
            } else {
                loading = null;
            }
        });
    }

    /** Ends a loading of older pages for a jump, if one runs; a page the view loads already still arrives. */
    private void stopLoading() {
        loading = null;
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
