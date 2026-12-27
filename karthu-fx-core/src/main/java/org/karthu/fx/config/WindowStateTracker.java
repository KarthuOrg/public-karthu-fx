package org.karthu.fx.config;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Follows a stage after {@link WindowState#applyTo(Stage)} and keeps its {@link WindowState}: the window's normal
 * bounds, the place and size <em>Restore</em> returns to, and whether it is maximized. While the stage is maximized or
 * minimized JavaFX reports the bounds of the maximized window, or -32000 on Windows, and the tracker keeps the normal
 * bounds of before, so that a window kept as maximized restores to them after the next start too.
 *
 * <p>On Windows <em>Restore</em> returns to these normal bounds. On Linux the window manager decides where a stage
 * maximized before its first show restores to (xfwm4 places it at the screen's corner, openbox gives it the screen's
 * size), and the tracker then keeps those bounds.
 *
 * <p>The tracker reports the state once the window has rested for half a second after a move, a change of its size or
 * of maximized, not during a drag, and only a state that changed; {@link #getState()} gives it at any time, for the
 * close. {@link #stop()} ends the following.
 * <pre>{@code
 * WindowState state = kept.fittedToScreens();
 * state.applyTo(stage);
 * WindowStateTracker tracker = WindowStateTracker.follow(stage, state, settled -> store(settled));
 * stage.setOnCloseRequest(event -> {
 *     tracker.stop();
 *     store(tracker.getState());
 * });
 * }</pre>
 * Start it, use it and stop it on the JavaFX application thread, which also takes the reports.
 *
 * @since 1.1.0-RC3
 */
public final class WindowStateTracker {

    /** How long a window rests before its state is reported. */
    static final Duration REST = Duration.millis(500);

    private final Stage stage;
    private final Consumer<WindowState> onSettled;
    private final PauseTransition rest;
    private final List<ObservableValue<?>> followed;
    private final ChangeListener<Object> onChange = (observable, before, now) -> changed();

    /** The window's normal bounds, as of its last change while it was neither maximized nor minimized. */
    private WindowState normal;

    /** The state reported last, or applied: a rest that leaves it as it was reports nothing. */
    private WindowState reported;

    /** Whether a capture of the normal bounds waits for the change to be through. */
    private boolean captureDue;

    private WindowStateTracker(Stage stage, WindowState applied, Consumer<WindowState> onSettled, Duration restTime) {
        this.stage = stage;
        this.onSettled = onSettled;
        this.normal = applied;
        this.reported = applied;
        this.rest = new PauseTransition(restTime);
        this.rest.setOnFinished(event -> settle());
        this.followed = List.of(stage.xProperty(), stage.yProperty(), stage.widthProperty(), stage.heightProperty(),
                stage.maximizedProperty(), stage.iconifiedProperty());
    }

    /**
     * Starts following a stage, to which a state was just applied: the state {@link WindowState#fittedToScreens()}
     * gives, which {@link WindowState#applyTo(Stage)} applied, so that the tracker knows the normal bounds of a window
     * it maximized.
     *
     * @param stage     the stage to follow
     * @param applied   the state just applied to the stage, with its normal bounds
     * @param onSettled takes the state each time the window has rested after a change, on the JavaFX application thread
     * @return the tracker, which follows the stage until it is stopped
     * @throws NullPointerException if an argument is {@code null}
     * @since 1.1.0-RC3
     */
    public static WindowStateTracker follow(Stage stage, WindowState applied, Consumer<WindowState> onSettled) {
        return follow(stage, applied, onSettled, REST);
    }

    /** Starts following a stage, its state reported once it has rested for the given time. */
    static WindowStateTracker follow(Stage stage, WindowState applied, Consumer<WindowState> onSettled,
            Duration restTime) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(applied, "applied");
        Objects.requireNonNull(onSettled, "onSettled");
        WindowStateTracker tracker = new WindowStateTracker(stage, applied, onSettled, restTime);
        for (ObservableValue<?> property : tracker.followed) {
            property.addListener(tracker.onChange);
        }
        return tracker;
    }

    /**
     * The window's state now, for the close: the stage's bounds while it is neither maximized nor minimized, else the
     * normal bounds it had before, with whether it is maximized.
     *
     * @return the window's state
     * @since 1.1.0-RC3
     */
    public WindowState getState() {
        if (stage.isMaximized() || stage.isIconified()) {
            return new WindowState(normal.x(), normal.y(), normal.width(), normal.height(), stage.isMaximized());
        }
        return WindowState.fromStage(stage);
    }

    /**
     * Stops following the stage: no state is reported after this, not even of a change before it. {@link #getState()}
     * still gives the state.
     *
     * @since 1.1.0-RC3
     */
    public void stop() {
        rest.stop();
        for (ObservableValue<?> property : followed) {
            property.removeListener(onChange);
        }
    }

    /**
     * The stage moved, changed its size or was maximized, minimized or restored: the rest starts anew, and the bounds
     * become the normal ones once the change is through, unless the stage is maximized or minimized by then. Windows
     * reports the move of a window it maximizes or minimizes before the window is maximized or minimized.
     */
    private void changed() {
        rest.playFromStart();
        if (!captureDue) {
            captureDue = true;
            Platform.runLater(this::captureNormalBounds);
        }
    }

    /** Takes the stage's bounds as its normal ones, unless it is maximized or minimized. */
    private void captureNormalBounds() {
        captureDue = false;
        if (!stage.isMaximized() && !stage.isIconified()) {
            normal = WindowState.fromStage(stage);
        }
    }

    /** The window has rested: its state is reported if it changed. */
    private void settle() {
        WindowState state = getState();
        if (!state.equals(reported)) {
            reported = state;
            onSettled.accept(state);
        }
    }
}
