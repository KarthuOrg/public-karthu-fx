package org.karthu.fx.theme.scale;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.Pane;
import javafx.stage.PopupWindow;

/**
 * The scale of one scene, a window's or a popup's. The parts of the library that need it ask here; the theme package
 * sets it, for the scenes it knows.
 *
 * <p>The scale is the scene's, not the application's: a scene without the theme stays at 1.0 whatever the
 * application chose, and so does a popup that opened over it.
 */
public final class SceneScale {

    /** The scale without a region: 100 %. */
    public static final double NORMAL = 1.0;

    /** What a scene holds among its properties while its content moves into a region or out of it. */
    private static final Object MOVING = new Object();

    private SceneScale() {
    }

    /**
     * The scale a scene shows at.
     *
     * @param scene the scene, null for none
     * @return the factor, 1.0 for 100 %
     */
    public static double of(Scene scene) {
        Parent root = scene == null ? null : scene.getRoot();
        if (root instanceof ScaledRoot scaled) {
            return scaled.scale();
        }
        return root instanceof ScaledPopupRoot scaled ? scaled.scale() : NORMAL;
    }

    /**
     * The scale a node shows at, before any transform of its own or of a node around it, such as a document's zoom.
     *
     * @param node the node
     * @return the scale of its scene, 1.0 while it is in none
     */
    public static double of(Node node) {
        return of(node.getScene());
    }

    /**
     * Whether the content of a scene moves into the region of its scale right now, or out of it. Every node of it has
     * no scene for that moment, and is in the same one again before anything else happens: a node that takes the loss of
     * its scene for the user's leaving asks here.
     *
     * @param scene the scene
     * @return true while a change of the scale moves the content
     */
    public static boolean isMoving(Scene scene) {
        return scene.hasProperties() && scene.getProperties().containsKey(MOVING);
    }

    private static void move(Scene scene, Runnable change) {
        scene.getProperties().put(MOVING, Boolean.TRUE);
        try {
            change.run();
        } finally {
            scene.getProperties().remove(MOVING);
        }
    }

    /**
     * The root the application gave a scene.
     *
     * @param root what the scene says its root is, null for none
     * @return the application's root, the same one for a scene at 1.0
     */
    public static Parent contentOf(Parent root) {
        return root instanceof ScaledRoot scaled ? scaled.content() : root;
    }

    /**
     * Gives a window's scene its scale: puts a region between the scene and the application's root, or takes it out at
     * 1.0. A scene whose root is a region already, also one the application noted and set again, keeps that one. A
     * scene whose root property the application bound cannot take a region and stays at 1.0. So does a dialog of
     * JavaFX, which makes its pane the scene's root again each time it opens.
     *
     * @param scene the scene
     * @param scale the factor
     */
    public static void set(Scene scene, double scale) {
        Parent root = scene.getRoot();
        if (root instanceof ScaledRoot scaled) {
            if (scale == NORMAL && !scene.rootProperty().isBound()) {
                move(scene, () -> {
                    scaled.letGo();
                    scene.setRoot(scaled.content());
                });
            } else {
                scaled.setScale(scale);
                scaled.hold();
            }
        } else if (scale != NORMAL && !scene.rootProperty().isBound() && !(root instanceof DialogPane)) {
            ScaledRoot scaled = new ScaledRoot(root, scale);
            move(scene, () -> {
                // The region first: the content leaves the scene as its root before it gets a parent.
                scene.setRoot(scaled);
                scaled.hold();
            });
        }
    }

    /**
     * Gives a popup its scale. JavaFX asks a popup for its size after it is among the open windows, so a popup that
     * takes its scale as it joins them opens in the right size.
     *
     * @param popup the popup
     * @param scale the factor
     */
    public static void set(PopupWindow popup, double scale) {
        Scene scene = popup.getScene();
        Parent root = scene.getRoot();
        if (root instanceof ScaledPopupRoot scaled) {
            if (scale == NORMAL) {
                scaled.letGo();
                scene.setRoot(scaled.original());
            } else {
                scaled.setScale(scale);
                scaled.fitToScreen();
            }
        } else if (root.getClass() != Pane.class) {
            // An application that gave the popup's scene a root of its own.
            set(scene, scale);
        } else if (scale != NORMAL) {
            ScaledPopupRoot scaled = new ScaledPopupRoot(popup, (Pane) root, scale);
            scaled.hold();
            scene.setRoot(scaled);
            scaled.fitToScreen();
        }
    }

    /**
     * Lets a region go of the application's root after the application gave the scene another one, so that the root is
     * as it was before and may become a scene's root again. A region the application put into a pane of its own keeps
     * the root, which shows there.
     *
     * @param oldRoot the root the scene had before
     */
    public static void replaced(Parent oldRoot) {
        if (oldRoot instanceof ScaledRoot scaled && scaled.getParent() == null) {
            scaled.letGo();
        }
    }
}
