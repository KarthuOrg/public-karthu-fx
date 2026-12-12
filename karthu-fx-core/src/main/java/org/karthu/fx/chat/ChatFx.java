package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.PickResult;
import javafx.scene.text.Text;
import javafx.stage.Window;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * What the chat's components share in dealing with JavaFX: the window a node shows in, which the chat's dialogs and the
 * platform's file dialogs open over, and nothing while there is none; running a stage's outcome on the JavaFX thread;
 * the theme's icon button; the room a text takes beside a labeled's graphic; the tooltip of a sentence or two, such as
 * a note of the host's, and when such a text is none; and the menu key, which requests a context menu from the
 * keyboard.
 */
final class ChatFx {

    /** The widest a tooltip of a sentence or two gets before it wraps. */
    private static final double TOOLTIP_WIDTH = 380;

    private ChatFx() {
    }

    /** The window the node is in while it shows; null while the node is in no window or its window does not show. */
    static Window showingWindow(Node node) {
        Scene scene = node.getScene();
        Window window = scene == null ? null : scene.getWindow();
        return window != null && window.isShowing() ? window : null;
    }

    /** Runs an action on the JavaFX application thread: at once when it is the current one, else later. */
    static void onFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    /**
     * Makes a button the theme's icon button: the icon as its graphic, out of the tab order, so that a click leaves the
     * focus where it is, its tooltip and accessible text bound to the same text.
     *
     * @return the icon, for a style class of its own
     */
    static FontIcon iconButton(Button button, String styleClass, Ikon icon, ObservableValue<String> text) {
        button.getStyleClass().addAll("icon-button", styleClass);
        FontIcon graphic = FontIcon.of(icon);
        button.setGraphic(graphic);
        button.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(text);
        button.setTooltip(tooltip);
        button.accessibleTextProperty().bind(text);
        return graphic;
    }

    /**
     * The room a text takes in a labeled beside its graphic: the text in the labeled's font, the gap and the label's
     * padding; none for no text, which leaves the labeled its graphic only. A labeled that shows another text, or
     * none, is as much narrower or wider as the two texts' rooms differ.
     */
    static double textRoom(Labeled labeled, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        Text probe = new Text(text);
        probe.setFont(labeled.getFont());
        return probe.getLayoutBounds().getWidth() + labeled.getGraphicTextGap() + labeled.getLabelPadding().getLeft()
                + labeled.getLabelPadding().getRight();
    }

    /** A tooltip for a sentence or two, such as a note of the host's: it wraps its text rather than grow wide. */
    static Tooltip wrappingTooltip() {
        Tooltip tooltip = new Tooltip();
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(TOOLTIP_WIDTH);
        return tooltip;
    }

    /**
     * Whether a text of the host's that the chat can do without, such as a note, is none: null or blank, which shows
     * nothing.
     */
    static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /**
     * A text with a key's text after it in brackets, <i>Files (Ctrl+Shift+2)</i>, or the text alone while the key's
     * text is empty: how a tooltip names the key of what it does. It follows both.
     */
    static ObservableValue<String> withKey(ObservableValue<String> text, ObservableValue<String> key) {
        return Bindings.createStringBinding(() -> {
            String keyText = key.getValue();
            return keyText == null || keyText.isEmpty() ? text.getValue() : text.getValue() + " (" + keyText + ")";
        }, text, key);
    }

    /**
     * Whether a key is the menu key, or Shift+F10, which request a context menu from the keyboard as the platform does
     * on Windows; JavaFX on Linux turns neither into a request.
     */
    static boolean isMenuKey(KeyEvent event) {
        return event.getCode() == KeyCode.CONTEXT_MENU
                || (event.getCode() == KeyCode.F10 && event.isShiftDown() && !event.isShortcutDown()
                && !event.isAltDown());
    }

    /** Requests the context menu of a node from the keyboard: a request a quarter into the node, half down. */
    static void requestMenu(Node node) {
        Bounds bounds = node.localToScene(node.getLayoutBounds());
        double x = bounds.getMinX() + bounds.getWidth() / 4;
        double y = bounds.getCenterY();
        Point2D screen = node.localToScreen(node.sceneToLocal(x, y));
        Event.fireEvent(node, new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y,
                screen == null ? x : screen.getX(), screen == null ? y : screen.getY(), true,
                new PickResult(node, x, y)));
    }
}
