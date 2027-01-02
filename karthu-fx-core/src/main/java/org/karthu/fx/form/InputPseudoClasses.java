package org.karthu.fx.form;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.scene.Node;

/**
 * The pseudo-classes by which an input shows its state and that it is read-only. They are the same for every input of
 * the library, so that the theme, and an application, style them in one way.
 */
final class InputPseudoClasses {

    private static final PseudoClass WARNING = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");
    private static final PseudoClass READ_ONLY = PseudoClass.getPseudoClass("readonly");

    private InputPseudoClasses() {
    }

    /**
     * Has an input's node follow the input from now on.
     *
     * @param node     the node, of an input that is neither in a state nor read-only yet
     * @param state    the input's state, null for a normal one
     * @param readOnly whether the input is read-only
     */
    static void follow(Node node, ObservableValue<FieldState> state, ObservableValue<Boolean> readOnly) {
        state.addListener((observable, before, now) -> {
            node.pseudoClassStateChanged(WARNING, now == FieldState.WARNING);
            node.pseudoClassStateChanged(ERROR, now == FieldState.ERROR);
        });
        readOnly.addListener((observable, before, now) -> node.pseudoClassStateChanged(READ_ONLY, now));
    }
}
