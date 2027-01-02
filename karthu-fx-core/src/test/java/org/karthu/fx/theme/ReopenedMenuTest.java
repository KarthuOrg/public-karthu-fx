package org.karthu.fx.theme;

import javafx.geometry.Bounds;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.karthu.fx.form.BindingCandidate;
import org.karthu.fx.form.TextInput;
import org.karthu.fx.sidebar.SideBar;
import org.karthu.fx.sidebar.SideBarTab;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.karthu.fx.theme.ShownWindow.letLayOut;
import static org.karthu.fx.theme.ShownWindow.onFxThread;

/**
 * The menus the library fills anew each time a button opens them below itself, in a shown window without a scale: each
 * opening puts them where the first one did. The chat's paperclip, whose menu opens above it, is tested with the chat.
 */
class ReopenedMenuTest {

    /** A component with a button that opens a menu, as a test drives it. */
    private record Opened(Parent root, String button, Supplier<ContextMenu> menu) {
    }

    /** The components whose button fills its menu and opens it below itself. */
    private enum Component {

        SIDE_BAR {
            @Override
            Opened make() {
                SideBarTab files = new SideBarTab("files", "Files", BootstrapIcons.FOLDER, new StackPane());
                files.getMenuItems().addAll(List.of(new MenuItem("New File"), new MenuItem("New Folder")));
                SideBar sideBar = new SideBar();
                sideBar.getTabs().add(files);
                sideBar.setSelectedTab(files);
                return new Opened(new StackPane(sideBar), ".side-bar-menu-button", sideBar::getMenu);
            }
        },

        BINDING_LIST {
            @Override
            Opened make() {
                TextInput input = new TextInput();
                input.getBinding().setBindable(true);
                input.getBinding().getCandidates().addAll(List.of(new BindingCandidate("customerName", null),
                        new BindingCandidate("orderNumber", null)));
                StackPane root = new StackPane(input);
                root.setAlignment(Pos.TOP_LEFT);
                return new Opened(root, ".form-frame-bind", input::getBindingMenu);
            }
        };

        abstract Opened make();
    }

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @ParameterizedTest
    @EnumSource(Component.class)
    @DisplayName("near the screen's lower edge the menu opens above its button each time, never over it")
    void aboveTheButtonAtTheLowerEdge(Component component) {
        Opened opened = onFxThread(component::make);
        try (ShownWindow window = new ShownWindow(opened::root, 400, 1030, 400, 300)) {
            for (int opening = 1; opening <= 3; opening++) {
                Bounds menu = open(opened);

                assertEquals(button(opened).getMinY(), menu.getMaxY(), 1, "opening " + opening);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Component.class)
    @DisplayName("from right to left the menu ends at its button's right edge each time")
    void alignedFromRightToLeft(Component component) {
        Opened opened = onFxThread(component::make);
        onFxThread(() -> {
            opened.root().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
            return null;
        });
        try (ShownWindow window = new ShownWindow(opened::root, 400, 300, 400, 300)) {
            for (int opening = 1; opening <= 3; opening++) {
                Bounds menu = open(opened);

                assertEquals(button(opened).getMaxX(), menu.getMaxX(), 1, "opening " + opening);
                assertEquals(button(opened).getMaxY(), menu.getMinY(), 1, "opening " + opening);
            }
        }
    }

    /** Opens the menu with its button, and closes it once its place on the screen is known. */
    private static Bounds open(Opened opened) {
        onFxThread(() -> {
            ((Button) opened.root().lookup(opened.button())).fire();
            return null;
        });
        letLayOut();
        Bounds menu = onFxThread(() -> ShownWindow.onScreen(opened.menu().get().getSkin().getNode()));
        onFxThread(() -> {
            opened.menu().get().hide();
            return null;
        });
        letLayOut();
        return menu;
    }

    private static Bounds button(Opened opened) {
        Node button = opened.root().lookup(opened.button());
        return onFxThread(() -> ShownWindow.onScreen(button));
    }
}
