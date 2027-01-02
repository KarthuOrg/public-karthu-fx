package org.karthu.fx.theme;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.ListChangeListener;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.stage.PopupWindow;
import javafx.stage.Window;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.theme.scale.SceneScale;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The scale of the whole interface: one factor for the application, 1.0 being 100 %, at which every window the theme
 * was applied to ({@link ThemeManager#apply(Scene)}) shows, with its menus, submenus, context menus, tooltips and
 * drop-down lists, and the library's dialogs. Texts, icons, lines and spacing grow or shrink together, as a page does
 * in a web browser.
 *
 * <p>The application sets it with {@link #setScale(double)}, to any factor from 0.5 to 3.0, and offers its user the
 * {@linkplain #getSteps() steps}, in a list of its settings or with the commands <i>Larger</i>, <i>Smaller</i> and
 * <i>100 %</i> ({@link #registerCommands(CommandRegistry, CommandGroup, String) registerCommands}). It keeps the value
 * where it keeps its other settings: the scale stores nothing. Set before the first window shows, that window opens at
 * it. Sizes in an application's code and stylesheets stay written at 100 %.
 *
 * <p><b>A change takes effect at once</b>, in every themed scene, shown or not, and in every scene themed later. A
 * window keeps its size and lays its content out anew in the space there is: at 2.0 as a window of half the width
 * would. What no longer fits is cut off at the right and the bottom, unless the application makes the window larger.
 * An open menu, list or tooltip closes, since what opened it moves; a popup that stands at a place of the screen of
 * its own, without closing by itself, follows the scale there. The focus and the selection stay.
 *
 * <p><b>Menus and other popups stay on the screen</b> at any scale other than 1.0, at which they are as JavaFX shows
 * them. A menu or a list with more entries than the screen has room for ends inside it and scrolls to its last entry,
 * by pointer and by keyboard. A menu, submenu, list or tooltip that has no room on its side of what opened it opens on
 * the other side, or moves onto the screen, by the size it shows at, and a tooltip wider than the screen wraps its
 * text. A {@link javafx.stage.Popup} of the application is moved onto the screen by that size too, but never made
 * smaller. At a scale above 1.0 a control's tooltip opens farther from the pointer, by 10 pixels to the right and 7
 * down times what the scale is above 1.0, and one the application shows over a window instead of a node, at a place of
 * its own, moves by as much.
 *
 * <p><b>The scene's root.</b> At 1.0 nothing stands between a scene and the application's root, and an application
 * that never sets a scale looks and measures as it did without one. At any other scale {@link Scene#getRoot()} is a
 * region of the library around the application's root, which lays that root out at the scene's size divided by the
 * scale and shows it scaled. For the application that means:
 * <ul>
 *   <li>The region's least and preferred sizes are the root's times the scale. So a least size of a window taken from
 *       {@code scene.getRoot()}, {@link javafx.stage.Window#sizeToScene()} and a dialog sized by its content are
 *       right at every scale.</li>
 *   <li>{@link #getRoot(Scene)} gives the application's own root at every scale: for code that casts the root, sets
 *       its preferred size, disables it or listens to its events. What is set on the region is lost when the scale
 *       returns to 1.0.</li>
 *   <li>{@link Scene#setRoot(Parent)} takes a new root of the application at run time, as for a lock screen, and the
 *       new one is scaled too. The one before is free again, to be set again later, by itself or as what
 *       {@code scene.getRoot()} gave before. Setting the root that is in place already, which JavaFX passes over at
 *       1.0, throws JavaFX's {@link IllegalArgumentException} while a scale is on, since that root has a parent then:
 *       compare it with {@link #getRoot(Scene)} first. A scene whose root property is bound stays at 1.0.</li>
 *   <li>The application's root keeps the style class {@code root} and the pseudo-class of the colour scheme, so its
 *       stylesheets' rules hold as before.</li>
 *   <li>The root leaves the scene for a moment when the scale leaves 1.0 or returns to it, so a listener of a node's
 *       scene hears both changes.</li>
 * </ul>
 * <p>Coordinates of a node are its own, unscaled; those of the scene and the screen are scaled. Code that sets a size
 * or a place of a node from a mouse event converts the event's place with {@link javafx.scene.Node#sceneToLocal(double,
 * double)}, as for any other transform. A size set on a {@link javafx.stage.Stage} itself is in the pixels of the
 * screen, so an application multiplies it by {@link #getScale()}. The library's dialogs do so with the sizes they are
 * given, except for the window's frame, which does not scale.
 *
 * <p><b>JavaFX's own dialogs stay at 100 %</b>, an {@link javafx.scene.control.Alert}, also one the theme was applied
 * to, and the dialog a colour picker opens for a colour of the user's own. An application does not scale them itself:
 * it shows a {@link org.karthu.fx.dialog.CustomDialog} in place of an alert.
 *
 * <p>Threads: as for the theme manager. Once a themed scene is shown, the scale is set on the JavaFX Application
 * Thread only; before, one other thread may set it. The listeners of {@link #scaleProperty()} run after every themed
 * scene took the scale.
 *
 * @since 1.1.0-RC3
 */
public final class InterfaceScale {

    private static final List<Double> STEPS = List.of(0.5, 0.75, SceneScale.NORMAL, 1.25, 1.5, 1.75, 2.0, 2.5, 3.0);

    private static final DoubleProperty SCALE = new SimpleDoubleProperty(InterfaceScale.class, "scale",
            SceneScale.NORMAL) {

        @Override
        public void set(double scale) {
            if (Double.isNaN(scale)) {
                throw new IllegalArgumentException("the scale must be a number");
            }
            super.set(limited(scale));
        }

        @Override
        public void setValue(Number scale) {
            set(Objects.requireNonNull(scale, "scale must not be null").doubleValue());
        }

        @Override
        public double get() {
            // The value of a bound property comes past set.
            double scale = super.get();
            return Double.isNaN(scale) ? SceneScale.NORMAL : limited(scale);
        }

        @Override
        protected void invalidated() {
            rescale(get());
        }
    };

    /**
     * Whether the windows that open are watched for popups: from the first scale other than 1.0 on, so that an
     * application that never sets one has nothing of it.
     */
    private static boolean watchingWindows;

    private InterfaceScale() {
    }

    /**
     * The scale of the interface, 1.0 until the application sets another. A value below 0.5 or above 3.0 is limited
     * to the range, one that is no number throws an {@link IllegalArgumentException}, and null, through
     * {@link DoubleProperty#setValue(Number)}, a {@link NullPointerException}. While the property is bound, a value
     * out of the range is limited as well, and one that is no number counts as 1.0.
     *
     * @return the property of the scale
     * @since 1.1.0-RC3
     */
    public static DoubleProperty scaleProperty() {
        return SCALE;
    }

    /**
     * Returns the scale of the interface.
     *
     * @return the factor, 0.5 to 3.0, 1.0 for 100 %
     * @see #scaleProperty()
     * @since 1.1.0-RC3
     */
    public static double getScale() {
        return SCALE.get();
    }

    /**
     * Sets the scale of the interface for the whole application. Every themed window takes it at once. Called on the
     * JavaFX Application Thread, or on another thread while no themed scene is shown, as the class description says.
     *
     * @param scale the factor, 1.0 for 100 %; limited to 0.5 to 3.0
     * @throws IllegalArgumentException if the scale is not a number ({@link Double#NaN})
     * @see #scaleProperty()
     * @since 1.1.0-RC3
     */
    public static void setScale(double scale) {
        SCALE.set(scale);
    }

    /**
     * Returns the steps an application offers its user: 0.5, 0.75, 1, 1.25, 1.5, 1.75, 2, 2.5 and 3, those
     * {@link #larger()} and {@link #smaller()} go to.
     *
     * @return the factors, the smallest first, an unmodifiable list
     * @since 1.1.0-RC3
     */
    public static List<Double> getSteps() {
        return STEPS;
    }

    /**
     * Makes the interface one step larger: goes to the next larger of the {@linkplain #getSteps() steps}, also from a
     * scale between two of them. At the largest nothing changes.
     *
     * @since 1.1.0-RC3
     */
    public static void larger() {
        double scale = getScale();
        setScale(STEPS.stream().filter(step -> step > scale).findFirst().orElse(scale));
    }

    /**
     * Makes the interface one step smaller: goes to the next smaller of the {@linkplain #getSteps() steps}, also from
     * a scale between two of them. At the smallest nothing changes.
     *
     * @since 1.1.0-RC3
     */
    public static void smaller() {
        double scale = getScale();
        setScale(STEPS.reversed().stream().filter(step -> step < scale).findFirst().orElse(scale));
    }

    /**
     * Brings the interface back to 1.0, 100 %.
     *
     * @since 1.1.0-RC3
     */
    public static void reset() {
        setScale(SceneScale.NORMAL);
    }

    /**
     * Returns the root the application gave a scene: {@link Scene#getRoot()} at 1.0, and the root inside the
     * library's region at any other scale.
     *
     * <p>What the application does to this root, a translation, a rotation, a scale or a transform of its own, means
     * the same at every scale as at 1.0, in the root's own unscaled pixels.
     *
     * <p>A popup's scene has a root of JavaFX, a pane around the popup's content. At any other scale than 1.0 a pane
     * of the library holds the content in its place, and this method gives that one. The content moves from one to
     * the other and keeps all that is set on it. What is set on the pane itself, such as a padding, a style class or a
     * translation, stays with that pane and does not show while the other is in place, so an application sets it on
     * the popup's content. A root the application gave a popup's scene itself is treated as a window's.
     *
     * @param scene the scene, themed or not
     * @return the application's root
     * @throws NullPointerException if the scene is null
     * @since 1.1.0-RC3
     */
    public static Parent getRoot(Scene scene) {
        return SceneScale.contentOf(scene.getRoot());
    }

    /**
     * Adds the scale's commands to an application's registry, so that the user scales the interface with keys, finds
     * the commands in the application's list of shortcuts and changes their keys there. They hold in the whole window:
     * <ul>
     *   <li><i>Larger</i>, {@code <prefix>.larger}, on Ctrl with plus: {@link #larger()}</li>
     *   <li><i>Smaller</i>, {@code <prefix>.smaller}, on Ctrl with minus: {@link #smaller()}</li>
     *   <li><i>100 %</i>, {@code <prefix>.reset}, on Ctrl with 0: {@link #reset()}</li>
     * </ul>
     * <p>Plus and minus are read by the character the user types, whatever key the keyboard's layout has it on, and
     * all three also on the numeric keypad. A Markdown view with its zoom bar keeps these keys for its document while
     * it has the focus. An application that translates its commands sets their names
     * ({@link Command#setName(String)}). One registry belongs to one window: an application registers the commands
     * with the registry of every window whose keys are to scale the interface.
     *
     * @param registry the command registry of a window
     * @param group    the group the commands are shown in, one of the registry's, such as <i>View</i>
     * @param idPrefix the start of the commands' ids, such as {@code scale}
     * @throws NullPointerException     when the registry, the group or the prefix is null
     * @throws IllegalArgumentException when the prefix is blank, the group is not one of the registry's, or the
     *                                  registry has a command with one of the ids already; nothing is registered then
     * @since 1.1.0-RC3
     */
    public static void registerCommands(CommandRegistry registry, CommandGroup group, String idPrefix) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(idPrefix, "idPrefix");
        if (idPrefix.isBlank()) {
            throw new IllegalArgumentException("the id prefix of the scale's commands is blank");
        }
        if (!registry.getGroups().contains(group)) {
            throw new IllegalArgumentException("the group " + group.getId() + " is not one of the registry's");
        }
        String larger = idPrefix + ".larger";
        String smaller = idPrefix + ".smaller";
        String reset = idPrefix + ".reset";
        // All or none: a registry removes no command.
        for (Command command : registry.getCommands()) {
            if (List.of(larger, smaller, reset).contains(command.getId())) {
                throw new IllegalArgumentException("the registry has a command with the id " + command.getId()
                        + " already");
            }
        }
        registry.addCommand(group, larger, "Larger", Shortcut.of('+', Shortcut.Modifier.CTRL),
                InterfaceScale::larger);
        registry.addCommand(group, smaller, "Smaller", Shortcut.of('-', Shortcut.Modifier.CTRL),
                InterfaceScale::smaller);
        registry.addCommand(group, reset, "100 %", Shortcut.of(KeyCode.DIGIT0, Shortcut.Modifier.CTRL),
                InterfaceScale::reset);
    }

    /**
     * Gives a themed scene the scale there is: called when the theme is applied and when the application replaced the
     * scene's root.
     *
     * @param scene a themed scene
     */
    static void applyTo(Scene scene) {
        // A popup the application applied the theme to takes the scale as it opens, as every popup of a themed window.
        if (!(scene.getWindow() instanceof PopupWindow)) {
            SceneScale.set(scene, getScale());
        }
    }

    /**
     * Gives every themed scene and the open popups of themed windows a scale.
     */
    private static void rescale(double scale) {
        List<PopupWindow> open = openPopups();
        for (PopupWindow popup : open) {
            if (popup.isShowing() && isPlacedByItsOpener(popup)) {
                close(popup);
            }
        }
        for (Scene scene : ThemeManager.themedScenes()) {
            applyTo(scene);
        }
        for (PopupWindow popup : open) {
            if (popup.isShowing()) {
                SceneScale.set(popup, scale);
            }
        }
        if (scale != SceneScale.NORMAL && !watchingWindows) {
            watchingWindows = true;
            Window.getWindows().addListener(InterfaceScale::windowsChanged);
        }
    }

    /**
     * The open popups of the themed windows, each before those that opened from it.
     */
    private static List<PopupWindow> openPopups() {
        List<PopupWindow> open = new ArrayList<>();
        for (Window window : Window.getWindows()) {
            if (window instanceof PopupWindow popup && isThemed(popup)) {
                open.add(popup);
            }
        }
        return open;
    }

    /**
     * Gives a popup that opens its scale, or none again when it opens at 1.0 after it had one.
     */
    private static void windowsChanged(ListChangeListener.Change<? extends Window> change) {
        while (change.next()) {
            for (Window window : change.getAddedSubList()) {
                if (window instanceof PopupWindow popup) {
                    SceneScale.set(popup, isThemed(popup) ? getScale() : SceneScale.NORMAL);
                }
            }
        }
    }

    /**
     * Whether the theme was applied to a popup itself or to the window it opened over, directly or from other popups.
     */
    private static boolean isThemed(PopupWindow popup) {
        Window window = popup;
        while (window instanceof PopupWindow over && !ThemeManager.isThemed(over.getScene())) {
            window = over.getOwnerWindow();
        }
        return window != null && ThemeManager.isThemed(window.getScene());
    }

    /**
     * Whether a popup stands beside or under what opened it, as a menu, a list and a tooltip do, and would stay
     * behind when a change of the scale moves that. Such a popup closes by itself, belongs to a node or is a tooltip.
     */
    private static boolean isPlacedByItsOpener(PopupWindow popup) {
        return popup.isAutoHide() || popup.getOwnerNode() != null || popup instanceof Tooltip;
    }

    /**
     * Closes a popup as a click outside it does: the control that opened it hears of it and knows its list is closed.
     */
    private static void close(PopupWindow popup) {
        popup.hide();
        EventHandler<Event> onAutoHide = popup.getOnAutoHide();
        if (onAutoHide != null) {
            onAutoHide.handle(new Event(popup, popup, Event.ANY));
        }
    }

    private static double limited(double scale) {
        return Math.clamp(scale, STEPS.getFirst(), STEPS.getLast());
    }
}
