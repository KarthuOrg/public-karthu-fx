package org.karthu.fx.form;

import javafx.application.Platform;
import javafx.event.EventTarget;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.TraversalDirection;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import org.karthu.fx.theme.ThemeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A form as its reader has it, in a themed scene that is never shown: what stands in its footer and under its labels,
 * typing into a field, pressing a button or a key. It finds everything by the documented style classes, so a test says
 * what the reader does and sees and nothing of how the form is made.
 */
final class FormReader {

    private final Form form;
    private final StackPane place;

    /**
     * Puts a form into a place of an ordinary width, 860 pixels.
     *
     * @param form the form
     */
    FormReader(Form form) {
        this(form, 860);
    }

    /**
     * Puts a form into a place.
     *
     * @param form  the form
     * @param width the place's width
     */
    FormReader(Form form, double width) {
        this.form = form;
        place = new StackPane(form);
        ThemeManager.apply(new Scene(place));
        resize(width);
    }

    /**
     * Reads the form of a dialog, in the dialog's own scene.
     *
     * @param dialog the dialog, which is not shown
     */
    FormReader(FormDialog dialog) {
        this.form = dialog.getForm();
        place = (StackPane) dialog.getStage().getScene().getRoot();
        resize(860);
    }

    /** Gives the place another width, as the reader does with a window. */
    void resize(double width) {
        place.applyCss();
        place.resize(width, 700);
        layOut();
    }

    /** What the window's next pulse does: the styles and the layout. */
    void layOut() {
        place.applyCss();
        place.layout();
    }

    Scene scene() {
        return place.getScene();
    }

    // --- What the reader sees ------------------------------------------------------------------------

    /** The status in the footer. */
    String status() {
        return ((Labeled) node("form-status")).getText();
    }

    Button saveButton() {
        return (Button) node("form-save");
    }

    Button discardButton() {
        return (Button) node("form-discard");
    }

    /** The one node of the form with a style class. */
    Node node(String styleClass) {
        Node found = form.lookup("." + styleClass);
        assertNotNull(found, styleClass);
        return found;
    }

    /** The form's nodes with a style class, in the order of the form. */
    List<Node> nodes(String styleClass) {
        List<Node> found = new ArrayList<>();
        collect(form, styleClass, found);
        return found;
    }

    private static void collect(Node node, String styleClass, List<Node> found) {
        if (node.getStyleClass().contains(styleClass)) {
            found.add(node);
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collect(child, styleClass, found));
        }
    }

    /** The row with a label. */
    FormField row(String label) {
        for (Node row : nodes("form-field")) {
            if (((FormField) row).getLabel().equals(label)) {
                return (FormField) row;
            }
        }
        throw new AssertionError("no field " + label);
    }

    /** The node in which the reader works in a field: its text field, its switch, its list. */
    Node field(String label) {
        return row(label).getInput().getFocusTarget();
    }

    /** What stands in a field with a text. */
    String text(String label) {
        return ((TextInputControl) field(label)).getText();
    }

    /** What stands under a field. */
    List<String> messages(String label) {
        List<Node> found = new ArrayList<>();
        collect(row(label), "form-field-message", found);
        return found.stream().map(message -> ((TextInputControl) message).getText()).toList();
    }

    /** The name of the variable a field shows in place of its value, null while it shows none. */
    String variable(String label) {
        Node chip = row(label).lookup(".form-chip");
        return isShown(chip) ? ((Labeled) chip).getText() : null;
    }

    /** The variables the list of a field offers, each with what stands after its name in round brackets. */
    List<String> offered(String label) {
        return openVariables(label).stream().filter(item -> item.getStyleClass().contains("form-binding-candidate"))
                .map(item -> nameOf(item) + detailOf(item)).toList();
    }

    private static String nameOf(MenuItem item) {
        return ((Labeled) item.getGraphic().lookup(".form-binding-name")).getText();
    }

    private static String detailOf(MenuItem item) {
        Node detail = item.getGraphic().lookup(".form-binding-detail");
        return detail == null ? "" : " (" + ((Labeled) detail).getText() + ")";
    }

    /** Whether the reader has a node before them, as far as the nodes around it show. */
    static boolean isShown(Node node) {
        for (Node each = node; each != null; each = each.getParent()) {
            if (!each.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /** The labels of the fields the reader has before them, in the order of the form. */
    List<String> shownLabels() {
        return nodes("form-field").stream().filter(FormReader::isShown).map(row -> ((FormField) row).getLabel())
                .toList();
    }

    /** The tabs of the strip, each with its mark if it has one, the one in front in brackets; none without a strip. */
    List<String> tabs() {
        List<String> tabs = new ArrayList<>();
        for (Node tab : nodes("tab")) {
            String title = ((Labeled) tab.lookup(".form-tab-title")).getText();
            Labeled mark = (Labeled) tab.lookup(".form-tab-mark");
            String shown = tab.getPseudoClassStates().stream().anyMatch(each -> each.toString().equals("selected"))
                    ? "[" + title + "]" : title;
            tabs.add((shown + " " + mark.getText()).strip());
        }
        return tabs;
    }

    /** The title of the tab in front. */
    String frontTab() {
        String front = tabs().stream().filter(tab -> tab.startsWith("[")).findFirst().orElseThrow();
        return front.substring(1, front.indexOf(']'));
    }

    /** A tab in the strip, where the reader clicks on it. */
    Node tabNode(String title) {
        for (Node tab : nodes("tab")) {
            if (((Labeled) tab.lookup(".form-tab-title")).getText().equals(title)) {
                return tab;
            }
        }
        throw new AssertionError("no tab " + title);
    }

    /** A tab as the strip's control has it, in the order of the strip. */
    Tab tabOf(String title) {
        return ((TabPane) node("form-tabs")).getTabs().get(nodes("tab").indexOf(tabNode(title)));
    }

    /** What the form says above its footer, each field of a list in square brackets, or after a tick if it is right. */
    String notice() {
        if (!isShown(node("form-notice"))) {
            return "";
        }
        StringBuilder said = new StringBuilder(((Labeled) node("form-notice-text")).getText());
        for (Node part : node("form-notice-text").getParent().getChildrenUnmodifiable()) {
            if (part.getStyleClass().contains("form-notice-link")) {
                said.append(" [").append(((Labeled) part).getText()).append("]");
            } else if (part.getStyleClass().contains("form-notice-solved")) {
                said.append(" \u2713").append(((Labeled) part).getText());
            } else if (part.getStyleClass().contains("form-notice-tab")) {
                said.append(" ").append(((Labeled) part).getText());
            }
        }
        return said.toString();
    }

    /** The link of a field in the list above the footer. */
    Hyperlink link(String label) {
        for (Node link : nodes("form-notice-link")) {
            if (((Hyperlink) link).getText().equals(label)) {
                return (Hyperlink) link;
            }
        }
        throw new AssertionError("no link " + label);
    }

    /** What stands at the right end of each section's title, empty for nothing, in the order of the form. */
    List<String> marks() {
        return nodes("form-section-state").stream()
                .map(mark -> isShown(mark) ? ((Labeled) mark).getText() : "").toList();
    }

    // --- What the reader does ------------------------------------------------------------------------

    /** Goes on to the next control by the Tab key. */
    void tab() {
        scene().getFocusOwner().requestFocusTraversal(TraversalDirection.NEXT);
        layOut();
    }

    /** Types into a field and leaves it for another control. */
    void typeAndLeave(String label, String text) {
        type(label, text);
        field(label).requestFocusTraversal(TraversalDirection.NEXT);
        layOut();
    }

    /** Goes into a field and types a text in place of the one that is there. */
    void type(String label, String text) {
        TextInputControl field = (TextInputControl) field(label);
        field.requestFocus();
        field.selectAll();
        field.replaceSelection(text);
    }

    /** Presses a key in a field. */
    void press(String label, KeyEvent key) {
        field(label).requestFocus();
        press(field(label), key);
    }

    /** Presses a key on a node. */
    void press(EventTarget target, KeyEvent key) {
        ((Node) target).fireEvent(key);
    }

    /** Opens the list of variables by the icon of a field, which takes the focus as a click on it does. */
    private List<MenuItem> openVariables(String label) {
        Button icon = (Button) row(label).lookup(".form-frame-bind");
        assertTrue(isShown(icon), "the field " + label + " offers no variables");
        icon.requestFocus();
        icon.fire();
        return ((FieldShell) row(label).getInput().getNode()).getBindingMenu().getItems();
    }

    /** Has a field take its value from a variable of its list. */
    void choose(String label, String variable) {
        openVariables(label).stream().filter(item -> item.getStyleClass().contains("form-binding-candidate"))
                .filter(item -> nameOf(item).equals(variable)).findFirst()
                .orElseThrow(() -> new AssertionError("no variable " + variable)).fire();
        layOut();
    }

    /** Takes the variable of a field away by the sign at its name. */
    void removeVariable(String label) {
        ((Button) ((Labeled) row(label).lookup(".form-chip")).getGraphic()).fire();
        layOut();
    }

    /** Clicks on a tab. */
    void clickTab(String title) {
        click(tabNode(title));
        layOut();
    }

    /** Presses the primary mouse button on a node and holds it. */
    void pressMouse(Node node) {
        node.fireEvent(mouse(MouseEvent.MOUSE_PRESSED, true));
    }

    /** Lets the primary mouse button go over a node, which ends a click on it. */
    void releaseMouse(Node node) {
        node.fireEvent(mouse(MouseEvent.MOUSE_RELEASED, false));
        node.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, false));
    }

    /** Clicks on a node. */
    void click(Node node) {
        pressMouse(node);
        releaseMouse(node);
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, boolean down) {
        return new MouseEvent(type, 2, 2, 2, 2, MouseButton.PRIMARY, 1, false, false, false, false, down, false, false,
                true, false, true, null);
    }

    /** Scrolls until the top of a field stands a number of pixels below the top edge of the view. */
    void scrollTo(String label, double below) {
        ScrollPane scroll = scroll();
        Node row = row(label);
        double content = scroll.getContent().getLayoutBounds().getHeight();
        double top = scroll.getContent().sceneToLocal(row.localToScene(row.getLayoutBounds())).getMinY();
        scroll.setVvalue((top - below) / (content - scroll.getViewportBounds().getHeight()));
        layOut();
    }

    /** What the fields the reader has before them scroll in. */
    ScrollPane scroll() {
        return (ScrollPane) nodes("form-scroll").stream().filter(FormReader::isShown).findFirst().orElseThrow();
    }

    /** Waits until the JavaFX Application Thread has done what was handed to it so far. */
    static void awaitFxThread() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(done::countDown);
        assertTrue(done.await(10, TimeUnit.SECONDS), "the JavaFX Application Thread did not run");
    }
}
