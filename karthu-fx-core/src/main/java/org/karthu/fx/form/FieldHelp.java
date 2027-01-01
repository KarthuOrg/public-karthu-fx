package org.karthu.fx.form;

import javafx.animation.PauseTransition;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.event.EventDispatcher;
import javafx.event.EventHandler;
import javafx.event.EventTarget;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Skin;
import javafx.scene.control.Skinnable;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Window;
import javafx.util.Duration;
import org.karthu.fx.markdown.MarkdownView;
import org.karthu.fx.markdown.parser.DocumentTexts;
import org.karthu.fx.markdown.parser.TypedEmojis;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

/**
 * The help of a form row: the icon at the label, the popup with the Markdown, the rules by which it opens and closes
 * and the input's accessible help. The row holds the public properties and places the icon; everything else is here.
 *
 * <p><b>Open.</b> The help is open while the mouse rests on the icon, or kept open by a click on the icon or F1 in the
 * row. Open is a state of its own, apart from the popup's window, which shows only in a shown window: elsewhere, as in
 * the package's tests, the help is open without one. While it is open, and only then, it listens around the row: to
 * Escape and to presses in the whole window, ahead of everything in it, so that Escape closes the help and not the
 * dialog around the row, also while the focus is in another field; and to what takes the row out of sight.
 *
 * <p><b>The keys stay the field's.</b> The reader types on while the help is open. JavaFX hands the keys of a window
 * to the content of its popups first, and a Markdown view uses some of them (the shortcut key plus C and A, and its
 * scroll pane Space and the arrows), so no key event enters the popup's content at all.
 *
 * <p><b>No auto-hide of JavaFX's</b>, as for the suggestion input's popup: what closes the help is decided here, where
 * a test reaches it without a window. The popup hides with the window around it, which closes the help too.
 *
 * <p>Not exported: the row's implementation.
 */
final class FieldHelp {

    /** The room between the field and the popup. */
    private static final double GAP = 2;
    /** How far the popup starts left of the icon, so that its text, behind border and padding, starts under it. */
    private static final double TEXT_INSET = 8;
    /** How long the mouse rests on the icon before the help shows: a mouse on its way elsewhere opens none. */
    private static final Duration REST = Duration.millis(150);

    private static final KeyCombination OPEN = new KeyCodeCombination(KeyCode.F1);
    private static final KeyCombination CLOSE = new KeyCodeCombination(KeyCode.ESCAPE);
    private static final PseudoClass SHOWING_PSEUDO_CLASS = PseudoClass.getPseudoClass("showing");

    private final FormField row;
    private final HelpIcon icon = new HelpIcon();
    private final PauseTransition resting = new PauseTransition(REST);

    /** The popup's content and its window, made for the first help that opens: most rows never show theirs. */
    private VBox content;
    private PopupControl popup;

    private boolean open;
    /** Whether the open help stays when the mouse leaves the icon. */
    private boolean kept;
    /** Takes back everything the open help listens to; null while it is closed. */
    private Runnable stopListening;

    /** The node the help describes, and the accessible help it got from here (both null when it got none). */
    private Node describedNode;
    private String description;
    /** The input's focus target, null without an input. */
    private Node target;

    /**
     * Creates the help of a row, closed.
     *
     * @param row the row, whose properties of the help exist already
     */
    FieldHelp(FormField row) {
        this.row = row;
        icon.accessibleTextProperty().bind(row.helpIconTextProperty());
        icon.visibleProperty().bind(Bindings.createBooleanBinding(this::hasText, row.helpProperty()));
        icon.managedProperty().bind(icon.visibleProperty());
        row.helpProperty().addListener((observable, oldHelp, newHelp) -> {
            if (!hasText()) {
                close();
            }
            describe();
        });

        icon.addEventHandler(MouseEvent.MOUSE_ENTERED, event -> rest());
        icon.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            resting.stop();
            if (!kept) {
                close();
            }
        });
        resting.setOnFinished(event -> open(false));
        icon.setOnAction(event -> {
            if (kept) {
                close();
            } else {
                open(true);
            }
        });
        // An input that is disabled takes no help either: the icon is disabled with it, by itself or by a parent.
        icon.disabledProperty().addListener((observable, wasDisabled, disabled) -> {
            if (disabled) {
                close();
            }
        });
        // A handler, not a filter: an input that uses F1 itself keeps it.
        row.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (OPEN.match(event) && open(true)) {
                event.consume();
            }
        });
    }

    /**
     * The icon, which the row places after its label: shown and managed while there is a help.
     *
     * @return the icon
     */
    Button getIcon() {
        return icon;
    }

    /**
     * Whether the help is open, with its popup on the screen only in a shown window.
     *
     * @return true while it is open
     */
    boolean isOpen() {
        return open;
    }

    /**
     * Sets how long the mouse rests on the icon before the help shows, zero for at once: the package's tests wait for
     * no clock.
     *
     * @param duration the time
     */
    void setRest(Duration duration) {
        resting.setDuration(duration);
    }

    /**
     * What the popup's window shows, for the package's tests, which have no such window.
     *
     * @return the popup's content
     */
    Region popupContent() {
        if (content == null) {
            MarkdownView text = new MarkdownView();
            text.setFitToContent(true);
            text.setZoomBarVisible(false);
            text.markdownProperty().bind(row.helpProperty());
            text.onLinkActionProperty().bind(row.onHelpLinkActionProperty());
            content = new VBox(text);
            content.getStyleClass().add("form-help-popup");
            EventDispatcher dispatcher = content.getEventDispatcher();
            content.setEventDispatcher((event, tail) ->
                    event instanceof KeyEvent ? event : dispatcher.dispatchEvent(event, tail));
        }
        return content;
    }

    // --- Opening and closing -------------------------------------------------------------------------

    private boolean hasText() {
        String help = row.getHelp();
        return help != null && !help.isBlank();
    }

    /** The mouse came to rest on the icon. */
    private void rest() {
        if (open) {
            return;
        }
        if (resting.getDuration().lessThanOrEqualTo(Duration.ZERO)) {
            open(false);
        } else {
            resting.playFromStart();
        }
    }

    /**
     * Opens the help, or keeps the open one open.
     *
     * @param keep whether it stays open when the mouse leaves the icon
     * @return whether the help is open now: not without a text, for a disabled input or outside a scene
     */
    private boolean open(boolean keep) {
        Scene scene = row.getScene();
        if (!hasText() || icon.isDisabled() || scene == null) {
            return false;
        }
        resting.stop();
        if (keep) {
            kept = true;
            // One help to read at a time. The mouse alone takes none away that was to stay.
            if (scene.getProperties().put(FieldHelp.class, this) instanceof FieldHelp other && other != this) {
                other.close();
            }
        }
        if (!open) {
            open = true;
            icon.pseudoClassStateChanged(SHOWING_PSEUDO_CLASS, true);
            listen(scene);
            showPopup(scene.getWindow());
        }
        return true;
    }

    /** Closes the help if it is open. */
    private void close() {
        resting.stop();
        if (!open) {
            return;
        }
        open = false;
        kept = false;
        icon.pseudoClassStateChanged(SHOWING_PSEUDO_CLASS, false);
        stopListening.run();
        stopListening = null;
        if (popup != null) {
            popup.hide();
        }
    }

    /**
     * Listens to what closes the open help: Escape and a press outside the row, anywhere in the window, and the row
     * leaving its scene or going out of sight with a parent, as behind another tab.
     */
    private void listen(Scene scene) {
        EventHandler<KeyEvent> keys = event -> {
            if (CLOSE.match(event)) {
                event.consume();
                close();
            }
        };
        // In the row the reader goes on: a press in the input leaves the help open, and the icon has its own click.
        EventHandler<MouseEvent> presses = event -> {
            if (!isInRow(event.getTarget())) {
                close();
            }
        };
        InvalidationListener gone = observable -> close();
        ChangeListener<Boolean> hidden = (observable, wasVisible, visible) -> {
            if (!visible) {
                close();
            }
        };
        List<Node> above = new ArrayList<>();
        for (Node node = row; node != null; node = node.getParent()) {
            above.add(node);
        }
        Window window = scene.getWindow();
        // The window's filters run before the scene's, such as those of a dialog that closes on Escape.
        if (window != null) {
            window.addEventFilter(KeyEvent.KEY_PRESSED, keys);
            window.addEventFilter(MouseEvent.MOUSE_PRESSED, presses);
        } else {
            scene.addEventFilter(KeyEvent.KEY_PRESSED, keys);
            scene.addEventFilter(MouseEvent.MOUSE_PRESSED, presses);
        }
        scene.windowProperty().addListener(gone);
        row.sceneProperty().addListener(gone);
        above.forEach(node -> node.visibleProperty().addListener(hidden));
        stopListening = () -> {
            if (window != null) {
                window.removeEventFilter(KeyEvent.KEY_PRESSED, keys);
                window.removeEventFilter(MouseEvent.MOUSE_PRESSED, presses);
            } else {
                scene.removeEventFilter(KeyEvent.KEY_PRESSED, keys);
                scene.removeEventFilter(MouseEvent.MOUSE_PRESSED, presses);
            }
            scene.windowProperty().removeListener(gone);
            row.sceneProperty().removeListener(gone);
            above.forEach(node -> node.visibleProperty().removeListener(hidden));
            scene.getProperties().remove(FieldHelp.class, this);
        };
    }

    private boolean isInRow(EventTarget target) {
        for (Node node = target instanceof Node hit ? hit : null; node != null; node = node.getParent()) {
            if (node == row) {
                return true;
            }
        }
        return false;
    }

    // --- The popup's window --------------------------------------------------------------------------

    /**
     * Shows the popup's window, in a shown window only, and keeps it at the field: after every layout around the row,
     * as when a message comes or the view scrolls, and when the window moves or the help changes its size.
     */
    private void showPopup(Window window) {
        if (window == null || !window.isShowing()) {
            return;
        }
        if (popup == null) {
            popup = createPopup();
        }
        Scene scene = row.getScene();
        Runnable position = this::position;
        InvalidationListener moved = observable -> position();
        window.xProperty().addListener(moved);
        window.yProperty().addListener(moved);
        scene.addPostLayoutPulseListener(position);
        Runnable others = stopListening;
        stopListening = () -> {
            others.run();
            window.xProperty().removeListener(moved);
            window.yProperty().removeListener(moved);
            scene.removePostLayoutPulseListener(position);
        };
        // Its size is known once it shows, and it moves to its place before anything of it is drawn.
        Bounds field = fieldOnScreen();
        popup.show(row, field.getMinX(), field.getMaxY() + GAP);
        // A popup gives its first focusable node the focus, which a screen reader would follow away from the field.
        content.requestFocus();
        position();
    }

    private PopupControl createPopup() {
        PopupControl created = new PopupControl();
        Region shown = popupContent();
        created.setAutoHide(false);
        created.setHideOnEscape(false);
        // The place is decided here: JavaFX would push a popup that does not fit over the field.
        created.setAutoFix(false);
        created.setSkin(new Skin<Skinnable>() {
            @Override
            public Skinnable getSkinnable() {
                return created;
            }

            @Override
            public Node getNode() {
                return shown;
            }

            @Override
            public void dispose() {
                // Nothing to release: the content stays the popup's.
            }
        });
        created.widthProperty().addListener(observable -> position());
        created.heightProperty().addListener(observable -> position());
        created.setOnHidden(event -> close());
        return created;
    }

    private void position() {
        if (!popup.isShowing()) {
            return;
        }
        Bounds field = fieldOnScreen();
        // The drawn icon, without the room the button keeps before it.
        Bounds iconBounds = icon.getGraphic().localToScreen(icon.getGraphic().getBoundsInLocal());
        if (field == null || iconBounds == null) {
            return;
        }
        List<Screen> screens = Screen.getScreensForRectangle(field.getMinX(), field.getMinY(), field.getWidth(),
                field.getHeight());
        Screen screen = screens.isEmpty() ? Screen.getPrimary() : screens.getFirst();
        Point2D place = place(field, iconBounds.getMinX(), new BoundingBox(0, 0, popup.getWidth(), popup.getHeight()),
                screen.getVisualBounds());
        popup.setAnchorX(place.getX());
        popup.setAnchorY(place.getY());
    }

    /**
     * The field on the screen: the label line, the input and its messages. Not the row's own bounds: a row that is
     * given more height than it needs, as beside a higher one, has empty room below.
     */
    private Bounds fieldOnScreen() {
        double bottom = 0;
        for (Node child : row.getChildrenUnmodifiable()) {
            if (child.isManaged()) {
                bottom = Math.max(bottom, child.getBoundsInParent().getMaxY());
            }
        }
        return row.localToScreen(new BoundingBox(0, 0, row.getWidth(), bottom));
    }

    /**
     * Where the popup goes: under the field; above it where the screen has no room below; and where neither side has
     * enough, on the side with more. Never over the field, even if the help then reaches beyond the screen: whoever
     * reads what a field means wants to see the field. Its text starts under the icon, as far as the screen's width
     * allows, and where the help is wider than the screen, its beginning shows.
     *
     * @param field  the field on the screen: the label line, the input and the messages
     * @param iconX  where the icon starts on the screen
     * @param help   the popup's size
     * @param screen the part of the screen a window may cover
     * @return the popup's top left corner on the screen
     */
    static Point2D place(Bounds field, double iconX, Bounds help, Rectangle2D screen) {
        double below = field.getMaxY() + GAP;
        double above = field.getMinY() - GAP - help.getHeight();
        boolean fitsBelow = below + help.getHeight() <= screen.getMaxY();
        boolean fitsAbove = above >= screen.getMinY();
        boolean moreRoomBelow = screen.getMaxY() - field.getMaxY() >= field.getMinY() - screen.getMinY();
        double y = fitsBelow || (!fitsAbove && moreRoomBelow) ? below : above;
        double x = Math.max(screen.getMinX(), Math.min(iconX - TEXT_INSET, screen.getMaxX() - help.getWidth()));
        return new Point2D(x, y);
    }

    // --- What a screen reader says -------------------------------------------------------------------

    /**
     * Describes another input.
     *
     * @param newTarget the input's focus target, null for none
     */
    void setTarget(Node newTarget) {
        target = newTarget;
        describe();
    }

    /**
     * Gives the input's focus target the help as plain text, as the row gives it the label: only an accessible help
     * that came from here is replaced or removed, so an application's own stays.
     */
    private void describe() {
        if (describedNode != null && description.equals(describedNode.getAccessibleHelp())
                && !describedNode.accessibleHelpProperty().isBound()) {
            describedNode.setAccessibleHelp(null);
        }
        describedNode = null;
        description = null;
        if (target == null || !hasText() || target.accessibleHelpProperty().isBound()) {
            return;
        }
        String existing = target.getAccessibleHelp();
        if (existing != null && !existing.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        for (String text : DocumentTexts.of(row.getHelp(), TypedEmojis.ALL)) {
            if (!text.isBlank()) {
                lines.add(text.strip());
            }
        }
        if (!lines.isEmpty()) {
            describedNode = target;
            description = String.join("\n", lines);
            describedNode.setAccessibleHelp(description);
        }
    }

    /**
     * The icon: a button with a graphic alone, which has no text to stand on the label's base line.
     */
    private static final class HelpIcon extends Button {

        /** How far the middle of a capital letter lies above the base line, in font sizes. */
        private static final double MIDDLE_OF_CAPITALS = 0.35;

        HelpIcon() {
            getStyleClass().addAll("icon-button", "form-field-help");
            setGraphic(FontIcon.of(BootstrapIcons.INFO_CIRCLE));
            setFocusTraversable(false);
            // As high as its graphic: by itself a button is never lower than a line of text, also without one.
            setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
            setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        }

        /**
         * Puts the icon's middle at the middle of the label's capitals, in any line that aligns base lines. By the
         * preferred height, which the icon always gets: a line asks before it has given the icon any.
         */
        @Override
        public double getBaselineOffset() {
            return prefHeight(-1) / 2 + getFont().getSize() * MIDDLE_OF_CAPITALS;
        }
    }
}
