package org.karthu.fx.sidebar;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.command.Command;
import org.karthu.fx.command.CommandGroup;
import org.karthu.fx.command.CommandRegistry;
import org.karthu.fx.command.Shortcut;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The side bar's action buttons through its public interface, in a themed scene that is never shown: where the
 * stripe shows them, what a click does, hiding and showing them, their keys and their look.
 */
class SideBarActionTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // toolkit already running from another test class
        }
        new Label();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "the toolkit's thread did not run");
    }

    // --- Place ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("an action shows as a button with its icon in the stripe below the tabs, at the stripe's foot, its "
            + "text as tooltip and accessible text")
    void actionBelowTheTabs() {
        SideBar sideBar = new SideBar();
        sideBar.getTabs().addAll(tab("files", "Files"), tab("search", "Search"));
        List<String> ran = new ArrayList<>();
        SideBarAction lock = new SideBarAction("Lock", BootstrapIcons.LOCK, () -> ran.add("lock"));
        sideBar.getActions().add(lock);
        laidOut(sideBar);

        List<ButtonBase> buttons = actionButtons(sideBar);
        assertEquals(1, buttons.size());
        ButtonBase button = buttons.get(0);
        assertTrue(button instanceof Button, "a button that runs an action, no toggle button as a tab's");
        assertEquals("Lock", button.getAccessibleText());
        assertEquals("Lock", button.getTooltip().getText());
        assertEquals(BootstrapIcons.LOCK, ((FontIcon) button.getGraphic()).getIconCode());
        List<ToggleButton> tabs = tabButtons(sideBar);
        assertEquals(2, tabs.size(), "the action is no tab");
        assertTrue(sceneBounds(button).getMinY() > sceneBounds(tabs.get(1)).getMaxY(), "below the tabs");
        Region stripe = stripe(sideBar);
        assertEquals(sceneBounds(stripe).getMaxY() - stripe.getPadding().getBottom(), sceneBounds(button).getMaxY(),
                0.5, "at the stripe's foot");

        lock.setText("Lock Now");
        lock.setIcon(BootstrapIcons.LOCK_FILL);
        button = actionButtons(sideBar).get(0);
        assertEquals("Lock Now", button.getAccessibleText(), "the accessible text follows the text");
        assertEquals("Lock Now", button.getTooltip().getText(), "and so does the tooltip");
        assertEquals(BootstrapIcons.LOCK_FILL, ((FontIcon) button.getGraphic()).getIconCode());
        assertEquals(List.of(), ran, "showing runs nothing");
    }

    @Test
    @DisplayName("an action keeps its place when the side bar collapses and on the right side")
    void placeWhenCollapsedAndOnTheRight() {
        SideBarTab files = tab("files", "Files");
        SideBar sideBar = new SideBar();
        sideBar.getTabs().add(files);
        sideBar.getActions().add(new SideBarAction("Lock", BootstrapIcons.LOCK, () -> {}));
        sideBar.setSelectedTab(files);
        laidOut(sideBar);
        Bounds expanded = sceneBounds(actionButtons(sideBar).get(0));

        sideBar.setCollapsed(true);
        assertEquals(expanded, sceneBounds(actionButtons(sideBar).get(0)), "collapsed, the button stays where it was");

        sideBar.setSide(Side.RIGHT);
        Scene scene = laidOut(sideBar);
        Bounds right = sceneBounds(actionButtons(sideBar).get(0));
        Region stripe = stripe(sideBar);
        assertEquals(scene.getWidth() - stripe.getPadding().getRight(), right.getMaxX(), 0.5,
                "on the right, in the stripe at the window's right edge");
        assertEquals(expanded.getMaxY(), right.getMaxY(), 0.5, "at its foot too");
    }

    // --- Hiding -------------------------------------------------------------------------------------

    @Test
    @DisplayName("a hidden action has no button and takes no space, shown again it is back in its place, and the "
            + "actions follow their list")
    void hiddenActionTakesNoSpace() {
        SideBar sideBar = new SideBar();
        sideBar.getTabs().add(tab("files", "Files"));
        SideBarAction help = new SideBarAction("Help", BootstrapIcons.QUESTION_CIRCLE, () -> {});
        SideBarAction lock = new SideBarAction("Lock", BootstrapIcons.LOCK, () -> {});
        sideBar.getActions().addAll(help, lock);
        laidOut(sideBar);
        assertTrue(help.isVisible(), "visible by default");
        assertEquals(List.of("Help", "Lock"), actionTexts(sideBar), "in the order of the actions");
        Bounds foot = sceneBounds(actionButtons(sideBar).get(1));

        lock.setVisible(false);
        assertEquals(List.of("Help"), actionTexts(sideBar), "a hidden action has no button");
        assertEquals(foot, sceneBounds(actionButtons(sideBar).get(0)), "the other takes its room: none is left");
        assertEquals(1, sideBar.lookupAll(".side-bar-action").size(), "nothing of the hidden one stays in the stripe");

        lock.setVisible(true);
        assertEquals(List.of("Help", "Lock"), actionTexts(sideBar), "shown again, in its place");
        assertEquals(foot, sceneBounds(actionButtons(sideBar).get(1)));

        help.setVisible(false);
        lock.setVisible(false);
        assertEquals(List.of(), actionTexts(sideBar));
        assertEquals(List.of("Files"), stripeTexts(sideBar),
                "without a visible action the stripe holds the tabs alone");

        help.setVisible(true);
        sideBar.getActions().remove(help);
        assertEquals(List.of(), actionTexts(sideBar), "a removed action has no button");
        help.setVisible(false);
        help.setVisible(true);
        assertEquals(List.of(), actionTexts(sideBar), "and its visible flag no longer counts");
        sideBar.getActions().add(0, help);
        lock.setVisible(true);
        assertEquals(List.of("Help", "Lock"), actionTexts(sideBar), "added again");
    }

    // --- Click ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("a click on an action runs it and selects no tab: the selected tab stays, open or collapsed")
    void clickRunsTheActionAndSelectsNoTab() {
        SideBarTab files = tab("files", "Files");
        SideBarTab search = tab("search", "Search");
        SideBar sideBar = new SideBar();
        sideBar.getTabs().addAll(files, search);
        List<String> ran = new ArrayList<>();
        sideBar.getActions().add(new SideBarAction("Lock", BootstrapIcons.LOCK, () -> ran.add("lock")));
        sideBar.setSelectedTab(search);
        Scene scene = laidOut(sideBar);
        Node content = ((BorderPane) scene.getRoot()).getCenter();
        content.requestFocus();

        click(actionButtons(sideBar).get(0));
        assertEquals(List.of("lock"), ran, "the click ran the action");
        assertSame(search, sideBar.getSelectedTab(), "the selected tab stays");
        assertFalse(sideBar.isCollapsed(), "the open tab stays open");
        assertEquals(List.of(false, true), tabMarks(sideBar), "and its button marked");
        assertSame(content, scene.getFocusOwner(), "the focus stays where it was");

        sideBar.setCollapsed(true);
        click(actionButtons(sideBar).get(0));
        assertEquals(List.of("lock", "lock"), ran, "collapsed, the click runs it too");
        assertSame(search, sideBar.getSelectedTab());
        assertTrue(sideBar.isCollapsed(), "and expands nothing");
        assertEquals(List.of(false, false), tabMarks(sideBar));
    }

    // --- Command ------------------------------------------------------------------------------------

    @Test
    @DisplayName("an action made from a command runs on the command's key and by a click, names the key in its "
            + "tooltip, following it, is disabled while the command is, and like a tab's button is no stop of the Tab "
            + "key")
    void actionOfACommand() {
        SideBar sideBar = new SideBar();
        sideBar.getTabs().add(tab("files", "Files"));
        Scene scene = laidOut(sideBar);
        CommandRegistry registry = new CommandRegistry(scene);
        List<String> ran = new ArrayList<>();
        Command lockWindow = registry.addCommand(registry.addGroup("window", "Window"), "window.lock", "Lock Window",
                Shortcut.of(KeyCode.L, Shortcut.Modifier.CTRL), () -> ran.add("lock"));
        SideBarAction lock = new SideBarAction("Lock", BootstrapIcons.LOCK, lockWindow);
        sideBar.getActions().add(lock);

        ButtonBase button = actionButtons(sideBar).get(0);
        assertSame(lockWindow, lock.getCommand());
        assertEquals("Lock (Ctrl+L)", button.getTooltip().getText(), "the tooltip names the command's key");
        assertEquals("Lock", button.getAccessibleText(), "the accessible text stays the text");
        assertFalse(button.isFocusTraversable(), "as a tab's button, no stop of the Tab key");

        ((BorderPane) scene.getRoot()).getCenter().requestFocus();
        pressOnFocusOwner(scene, KeyCode.L);
        assertEquals(List.of("lock"), ran, "the command's key runs it with the focus anywhere in the window");
        click(button);
        assertEquals(List.of("lock", "lock"), ran, "and so does a click");

        registry.setChangedShortcuts(Map.of("window.lock", "Ctrl+K"));
        assertEquals("Lock (Ctrl+K)", button.getTooltip().getText(), "the key the user chose");
        lock.setText("Lock Now");
        assertEquals("Lock Now (Ctrl+K)", button.getTooltip().getText());
        registry.setChangedShortcuts(Map.of("window.lock", ""));
        assertEquals("Lock Now", button.getTooltip().getText(), "a removed key");

        lockWindow.setDisabled(true);
        assertTrue(button.isDisabled(), "disabled while the command is");
        click(button);
        assertEquals(2, ran.size(), "a disabled command does not run");
        lockWindow.setDisabled(false);
        assertFalse(button.isDisabled());
        click(button);
        assertEquals(3, ran.size());
    }

    @Test
    @DisplayName("an action needs something to run: no action, no command and a command without an action are "
            + "refused")
    void actionRefused() {
        Scene scene = new Scene(new BorderPane());
        CommandRegistry registry = new CommandRegistry(scene);
        CommandGroup group = registry.addGroup("edit", "Edit");
        Command copy = registry.addFixedCommand(group, registry.getWindowContext(), "edit.copy", "Copy",
                Shortcut.of(KeyCode.C, Shortcut.Modifier.CTRL), null);

        assertThrows(NullPointerException.class, () -> new SideBarAction("Lock", BootstrapIcons.LOCK, (Runnable) null));
        assertThrows(NullPointerException.class, () -> new SideBarAction("Lock", BootstrapIcons.LOCK, (Command) null));
        assertThrows(IllegalStateException.class, () -> new SideBarAction("Copy", BootstrapIcons.CLIPBOARD, copy));
        SideBarAction untitled = new SideBarAction(null, null, () -> {});
        assertNull(untitled.getText(), "text and icon may be left out");
        assertNull(untitled.getIcon());
        assertNull(untitled.getCommand(), "an action of a Runnable has no command");
    }

    // --- Look ----------------------------------------------------------------------------------------

    @Test
    @DisplayName("the theme draws an action's button as a tab's at rest, in both schemes: flat and square, of the "
            + "tabs' size and in their column, the icon 16 px in the secondary text colour, a hand cursor; disabled "
            + "faded as every disabled button")
    void look() {
        for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
            ThemeManager.setAppearance(appearance);
            try {
                SideBarTab files = tab("files", "Files");
                SideBar sideBar = new SideBar();
                sideBar.getTabs().add(files);
                sideBar.setSelectedTab(files);
                Region secondary = swatch("-fx-text-secondary-color");
                Scene scene = laidOut(sideBar, secondary);
                CommandRegistry registry = new CommandRegistry(scene);
                Command lockWindow = registry.addCommand(registry.addGroup("window", "Window"), "window.lock",
                        "Lock Window", null, () -> {});
                sideBar.getActions().add(new SideBarAction("Lock", BootstrapIcons.LOCK, lockWindow));

                ButtonBase button = actionButtons(sideBar).get(0);
                ToggleButton tabButton = tabButtons(sideBar).get(0);
                assertEquals(28, button.getWidth(), appearance + ": the tabs' size");
                assertEquals(28, button.getHeight());
                assertEquals(sceneBounds(tabButton).getMinX(), sceneBounds(button).getMinX(), 0.5, "in their column");
                FontIcon icon = (FontIcon) button.getGraphic();
                assertEquals(16, icon.getIconSize());
                assertEquals(fill(secondary), icon.getIconColor(), appearance + ": in the secondary text colour");
                assertNoBackground(button.getBackground());
                assertNoBorder(button.getBorder());
                assertEquals(Cursor.HAND, button.getCursor());
                assertEquals(1, button.getOpacity());

                lockWindow.setDisabled(true);
                relayOut(sideBar);
                assertEquals(0.5, button.getOpacity(), appearance + ": disabled, faded");
            } finally {
                ThemeManager.setAppearance(Appearance.DARK);
            }
        }
    }

    // --- Helpers -------------------------------------------------------------------------------------

    /** A tab whose content is a plain text field. */
    private static SideBarTab tab(String id, String title) {
        return tab(id, title, BootstrapIcons.FOLDER);
    }

    /** A tab with an icon whose content is a plain text field. */
    private static SideBarTab tab(String id, String title, Ikon icon) {
        return new SideBarTab(id, title, icon, new TextField(title));
    }

    /**
     * Puts the side bar into a themed scene that is never shown, at the left or right of a border pane as its side
     * says, beside a text field as the application's content, other nodes above, and lays it out.
     */
    private static Scene laidOut(SideBar sideBar, Node... others) {
        if (sideBar.getParent() instanceof BorderPane previous) {
            previous.getChildren().remove(sideBar);
        }
        BorderPane root = new BorderPane(new TextField("the application's content"));
        root.setTop(new HBox(others));
        if (sideBar.getSide() == Side.RIGHT) {
            root.setRight(sideBar);
        } else {
            root.setLeft(sideBar);
        }
        Scene scene = new Scene(root, 900, 600);
        ThemeManager.apply(scene);
        root.applyCss();
        root.resize(900, 600);
        root.layout();
        return scene;
    }

    /** Lays the side bar's scene out again, after a change. */
    private static void relayOut(SideBar sideBar) {
        Parent root = sideBar.getScene().getRoot();
        root.applyCss();
        root.layout();
    }

    /** The stripe: the column of the tabs' and the actions' buttons. */
    private static Region stripe(SideBar sideBar) {
        return (Region) sideBar.lookup(".side-bar-stripe");
    }

    /** The action buttons the stripe shows, top to bottom. */
    private static List<ButtonBase> actionButtons(SideBar sideBar) {
        relayOut(sideBar);
        List<ButtonBase> buttons = new ArrayList<>();
        for (Node node : sideBar.lookupAll(".side-bar-action")) {
            if (node instanceof ButtonBase button && shown(button, sideBar)) {
                buttons.add(button);
            }
        }
        buttons.sort((first, second) -> Double.compare(
                first.localToScene(0, 0).getY(), second.localToScene(0, 0).getY()));
        return buttons;
    }

    /** The tabs' buttons the stripe shows, top to bottom. */
    private static List<ToggleButton> tabButtons(SideBar sideBar) {
        relayOut(sideBar);
        List<ToggleButton> buttons = new ArrayList<>();
        for (Node node : sideBar.lookupAll(".side-bar-tab")) {
            if (node instanceof ToggleButton button && shown(button, sideBar)) {
                buttons.add(button);
            }
        }
        buttons.sort((first, second) -> Double.compare(
                first.localToScene(0, 0).getY(), second.localToScene(0, 0).getY()));
        return buttons;
    }

    /** The accessible texts of the action buttons the stripe shows, top to bottom. */
    private static List<String> actionTexts(SideBar sideBar) {
        List<String> texts = new ArrayList<>();
        for (ButtonBase button : actionButtons(sideBar)) {
            texts.add(button.getAccessibleText());
        }
        return texts;
    }

    /** The accessible texts of every node in the stripe, top to bottom, those without one left out. */
    private static List<String> stripeTexts(SideBar sideBar) {
        relayOut(sideBar);
        List<String> texts = new ArrayList<>();
        for (Node node : stripe(sideBar).getChildrenUnmodifiable()) {
            if (shown(node, sideBar) && node.getAccessibleText() != null) {
                texts.add(node.getAccessibleText());
            }
        }
        return texts;
    }

    /** Whether each tab's button is marked as the open tab's, top to bottom. */
    private static List<Boolean> tabMarks(SideBar sideBar) {
        List<Boolean> marks = new ArrayList<>();
        for (ToggleButton button : tabButtons(sideBar)) {
            marks.add(button.isSelected());
        }
        return marks;
    }

    /** A node's bounds in the scene. */
    private static Bounds sceneBounds(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    /** A click of the primary button on a node as the platform sends it: pressed, released, clicked. */
    private static void click(Node target) {
        Bounds bounds = sceneBounds(target);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        fireMouse(target, MouseEvent.MOUSE_PRESSED, x, y);
        fireMouse(target, MouseEvent.MOUSE_RELEASED, x, y);
        fireMouse(target, MouseEvent.MOUSE_CLICKED, x, y);
    }

    /**
     * Presses a key with Ctrl where the platform sends it: on the node with the focus. Ctrl is the platform's shortcut
     * key.
     */
    private static void pressOnFocusOwner(Scene scene, KeyCode code) {
        Node focusOwner = scene.getFocusOwner();
        assertTrue(focusOwner != null, "nothing has the focus");
        boolean mac = System.getProperty("os.name", "").startsWith("Mac");
        focusOwner.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, !mac, false, mac));
    }

    private static void fireMouse(Node target, EventType<MouseEvent> type, double x, double y) {
        boolean primaryDown = type == MouseEvent.MOUSE_PRESSED;
        Event.fireEvent(target, new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false,
                false, primaryDown, false, false, false, false, true, null));
    }

    /** A region filled with a theme token, so that a test compares against the token, not against its value. */
    private static Region swatch(String token) {
        Region swatch = new Region();
        swatch.setStyle("-fx-background-color: " + token + ";");
        return swatch;
    }

    /** The colour of a swatch, after a CSS pass with the theme. */
    private static Paint fill(Region swatch) {
        return swatch.getBackground().getFills().get(0).getFill();
    }

    /** No background, or only transparent fills. */
    private static void assertNoBackground(Background background) {
        if (background == null) {
            return;
        }
        for (BackgroundFill fill : background.getFills()) {
            assertEquals(Color.TRANSPARENT, fill.getFill(), "a fill of the background");
        }
    }

    /** No border, or only borders without width or colour. */
    private static void assertNoBorder(Border border) {
        if (border == null) {
            return;
        }
        for (BorderStroke stroke : border.getStrokes()) {
            boolean transparent = Color.TRANSPARENT.equals(stroke.getTopStroke())
                    && Color.TRANSPARENT.equals(stroke.getRightStroke())
                    && Color.TRANSPARENT.equals(stroke.getBottomStroke())
                    && Color.TRANSPARENT.equals(stroke.getLeftStroke());
            BorderWidths widths = stroke.getWidths();
            boolean noWidth = widths.getTop() == 0 && widths.getRight() == 0 && widths.getBottom() == 0
                    && widths.getLeft() == 0;
            assertTrue(transparent || noWidth, "a stroke of the border");
        }
    }

    /** Whether the node and every parent up to another node are visible and managed. */
    private static boolean shown(Node node, Node upTo) {
        for (Node at = node; at != null && at != upTo; at = at.getParent()) {
            if (!at.isVisible() || !at.isManaged()) {
                return false;
            }
        }
        return true;
    }
}
