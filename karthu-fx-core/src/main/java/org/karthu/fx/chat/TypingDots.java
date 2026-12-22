package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;

import java.util.ArrayList;
import java.util.List;

/**
 * The three dots of who is typing, which pulse one after the other while the hint shows: in each phase of the pulse one
 * dot is lifted and bright, the next bright too, the third faint. Several dots of a view show the same phase, so that
 * they pulse in step.
 */
final class TypingDots extends HBox {

    /** How many phases a round of the pulse has: each dot lifted once, then a pause as long. */
    static final int PHASES = 6;
    private static final int DOTS = 3;
    private static final double RADIUS = 2.6;
    private static final double SPACING = 3;
    private static final double LIFT = 2;
    private static final double FAINT = 0.35;

    private final List<Circle> dots = new ArrayList<>();

    TypingDots() {
        super(SPACING);
        getStyleClass().add("chat-typing-dots");
        setAlignment(Pos.CENTER);
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        for (int i = 0; i < DOTS; i++) {
            Circle dot = new Circle(RADIUS);
            dot.getStyleClass().add("chat-typing-dot");
            dots.add(dot);
        }
        getChildren().setAll(dots);
        pulse(0);
    }

    /** Shows a phase of the pulse, 0 to {@link #PHASES} less one. */
    void pulse(int phase) {
        for (int i = 0; i < DOTS; i++) {
            Circle dot = dots.get(i);
            dot.setOpacity(phase == i || phase == i + 1 ? 1.0 : FAINT);
            dot.setTranslateY(phase == i ? -LIFT : 0);
        }
    }
}
