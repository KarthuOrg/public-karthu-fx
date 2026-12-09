package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.Window;

/**
 * What the chat's components share in dealing with JavaFX: the window a node shows in, which the chat's dialogs and the
 * platform's file dialogs open over, and nothing while there is none.
 */
final class ChatFx {

    private ChatFx() {
    }

    /** The window the node is in while it shows; null while the node is in no window or its window does not show. */
    static Window showingWindow(Node node) {
        Scene scene = node.getScene();
        Window window = scene == null ? null : scene.getWindow();
        return window != null && window.isShowing() ? window : null;
    }
}
