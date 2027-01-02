package org.karthu.fx.chat;

import javafx.animation.PauseTransition;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The clock the chat view's timers run on: how long a secret stays revealed, the countdown of a copied secret and the
 * clearing of the clipboard, the reader's typing (its keepalive every 3 seconds and its stop after 5 idle seconds) and
 * the pulse of the dots of who is typing, and the half second until <i>Mark as read</i> counts for a message in the bar
 * of the important ones; and the local time a pasted image is named after. Every action runs on the JavaFX application
 * thread. The view has one, which a test replaces with a clock it advances itself, so that no test waits.
 */
interface ChatClock {

    /** The clock of the JavaFX application thread's animations, which the view runs on unless a test replaces it. */
    ChatClock FX = (delay, action) -> {
        PauseTransition pause = new PauseTransition(javafx.util.Duration.millis(delay.toMillis()));
        pause.setOnFinished(event -> action.run());
        pause.play();
        return pause::stop;
    };

    /**
     * Runs an action once after a delay, on the JavaFX application thread, unless it is cancelled first.
     *
     * @param delay  how long to wait
     * @param action what to run then
     * @return what cancels the action; nothing once it ran
     */
    Runnable after(Duration delay, Runnable action);

    /**
     * Returns the date and time now, in local time.
     *
     * @return the local time now
     */
    default LocalDateTime now() {
        return LocalDateTime.now();
    }
}
