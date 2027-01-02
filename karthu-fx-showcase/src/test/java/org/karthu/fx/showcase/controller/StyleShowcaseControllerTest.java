package org.karthu.fx.showcase.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.showcase.viewmodel.StyleShowcaseViewModel;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.InterfaceScale;
import org.karthu.fx.theme.ThemeManager;

import java.io.IOException;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The showcase window's scheme switch and its scale, loaded from the window's FXML in a scene that is never shown:
 * Light, Dark and System and the list of the interface's steps in the toolbar, bound to the theme's choice and the
 * interface's scale in both directions.
 */
class StyleShowcaseControllerTest {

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

    @AfterEach
    void backToTheDefault() {
        ThemeManager.setAppearance(Appearance.DARK);
        InterfaceScale.reset();
    }

    @Test
    @DisplayName("the switch starts in Dark, the library's default, with its three choices in the toolbar")
    void startsInDark() throws IOException {
        Parent root = load();

        assertEquals(Appearance.DARK, ThemeManager.getAppearance());
        assertTrue(choice(root, "darkScheme").isSelected());
        assertTrue(!choice(root, "lightScheme").isSelected() && !choice(root, "systemScheme").isSelected());
        assertNotNull(root.lookup(".showcase-toolbar #lightScheme"), "the switch sits in the toolbar");
    }

    @Test
    @DisplayName("choosing on the switch changes the theme's choice; choosing the chosen one again keeps it")
    void switchChangesTheChoice() throws IOException {
        Parent root = load();

        choice(root, "lightScheme").fire();
        assertEquals(Appearance.LIGHT, ThemeManager.getAppearance());

        choice(root, "systemScheme").fire();
        assertEquals(Appearance.SYSTEM, ThemeManager.getAppearance());

        choice(root, "darkScheme").fire();
        assertEquals(Appearance.DARK, ThemeManager.getAppearance());

        choice(root, "darkScheme").fire();
        assertEquals(Appearance.DARK, ThemeManager.getAppearance());
        assertTrue(choice(root, "darkScheme").isSelected(), "the chosen one stays chosen");
    }

    @Test
    @DisplayName("a choice made elsewhere shows on the switch")
    void switchFollowsTheChoice() throws IOException {
        Parent root = load();

        ThemeManager.setAppearance(Appearance.LIGHT);

        assertTrue(choice(root, "lightScheme").isSelected());
        assertTrue(!choice(root, "darkScheme").isSelected());
    }

    @Test
    @DisplayName("choosing in the list scales the interface, and a scale set elsewhere shows in the list")
    void listAndScale() throws IOException {
        Parent root = load();
        ComboBox<Double> scale = scale(root);
        assertEquals(1.0, scale.getValue());
        assertEquals(InterfaceScale.getSteps(), scale.getItems());

        scale.setValue(1.5);
        assertEquals(1.5, InterfaceScale.getScale());

        InterfaceScale.smaller();
        assertEquals(1.25, scale.getValue());

        InterfaceScale.setScale(1.1);
        assertEquals(1.1, scale.getValue());
        assertEquals("110 %", scale.getConverter().toString(scale.getValue()));
        assertEquals(1.1, InterfaceScale.getScale(), "a scale between two steps stays as set");
    }

    private static Parent load() throws IOException {
        URL fxml = StyleShowcaseControllerTest.class.getResource("/org/karthu/fx/showcase/style-showcase.fxml");
        FXMLLoader loader = new FXMLLoader(fxml);
        Parent root = loader.load();
        loader.<StyleShowcaseController>getController().initViewModel(new StyleShowcaseViewModel());
        return root;
    }

    private static ToggleButton choice(Parent root, String id) {
        ToggleButton choice = (ToggleButton) root.lookup("#" + id);
        assertNotNull(choice, id);
        return choice;
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Double> scale(Parent root) {
        ComboBox<Double> scale = (ComboBox<Double>) root.lookup(".showcase-toolbar #interfaceScale");
        assertNotNull(scale, "the scale sits in the toolbar");
        return scale;
    }
}
