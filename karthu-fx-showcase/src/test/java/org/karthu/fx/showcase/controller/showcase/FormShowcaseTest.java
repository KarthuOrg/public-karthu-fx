package org.karthu.fx.showcase.controller.showcase;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.karthu.fx.form.Form;
import org.karthu.fx.form.FormField;
import org.karthu.fx.theme.ThemeManager;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The page of the form in the group <i>Form Inputs</i>, loaded from its FXML and laid out with the theme in a scene that
 * is never shown: the list of records, the form beside it, and what choosing another record does to it.
 */
class FormShowcaseTest {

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

    @Test
    @DisplayName("the form shows the record marked in the list, with its sections and its footer whole")
    void listAndForm() throws IOException {
        Parent root = layOut();
        Form form = form(root);

        ListView<?> records = records(root);
        assertEquals(3, records.getItems().size());
        assertEquals(0, records.getSelectionModel().getSelectedIndex());
        assertEquals("Mail dispatch", text(form, "Name"));
        assertEquals(List.of("Server", "Sign-in", "Sender"), form.lookupAll(".form-section-title").stream()
                .map(title -> ((Label) title).getText()).toList());

        Node footer = form.lookup(".form-footer");
        double bottom = footer.localToScene(footer.getBoundsInLocal()).getMaxY();
        assertTrue(bottom <= form.localToScene(form.getBoundsInLocal()).getMaxY() + 0.5, "the footer is cut off");
    }

    @Test
    @DisplayName("choosing another record opens it, New mail server opens an empty one and marks none in the list")
    void chooseAndNew() throws IOException {
        Parent root = layOut();
        Form form = form(root);

        records(root).getSelectionModel().select(1);
        assertEquals("Newsletter", text(form, "Name"));
        assertFalse(form.isChanged());

        newButton(root).fire();
        assertEquals("", text(form, "Name"));
        assertEquals("Not saved yet", ((Label) form.lookup(".form-status")).getText());
        assertEquals(-1, records(root).getSelectionModel().getSelectedIndex());
    }

    // --- Support -------------------------------------------------------------------------------------

    private static Parent layOut() throws IOException {
        URL page = FormShowcaseTest.class.getResource("/org/karthu/fx/showcase/showcase/form-showcase.fxml");
        assertNotNull(page);
        Parent root = FXMLLoader.load(page);
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);
        root.applyCss();
        root.resize(1100, 900);
        root.layout();
        return root;
    }

    private static Form form(Parent root) {
        return (Form) root.lookup(".form");
    }

    private static ListView<?> records(Parent root) {
        return (ListView<?>) root.lookup(".list-view");
    }

    private static Button newButton(Parent root) {
        for (Node button : root.lookupAll(".button")) {
            if (button instanceof Button found && "New mail server".equals(found.getText())) {
                return found;
            }
        }
        throw new AssertionError("no button for a new record");
    }

    private static String text(Form form, String label) {
        for (Node row : form.lookupAll(".form-field")) {
            if (((FormField) row).getLabel().equals(label)) {
                return ((TextInputControl) ((FormField) row).getInput().getFocusTarget()).getText();
            }
        }
        throw new AssertionError("no field " + label);
    }
}
