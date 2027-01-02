package org.karthu.fx.form;

import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.TraversalDirection;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where a form puts what it shows: the fields in lines of six columns, the sections below each other, and the footer
 * with what gives way in it while it is narrow.
 */
class FormLayoutTest {

    private static final String LONG_TEXT = "This address was not reachable the last time somebody tried it";

    private final Form form = new Form();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    // --- The grid ------------------------------------------------------------------------------------

    @Test
    @DisplayName("fields fill a line of six columns in the order of the code and go on to the next one without room")
    void lines() {
        FormSection section = form.addSection("Server");
        section.add("Host", 4, new TextInput());
        section.add("Port", 2, new NumberInput());
        section.add("Name", 3, new TextInput());
        section.add("Folder", 6, new PathInput());
        section.add("User", 1, new TextInput());
        FormReader reader = new FormReader(form);

        Bounds host = place(reader.row("Host"));
        Bounds port = place(reader.row("Port"));
        Bounds name = place(reader.row("Name"));
        Bounds folder = place(reader.row("Folder"));
        Bounds user = place(reader.row("User"));
        assertEquals(host.getMinY(), port.getMinY());
        assertEquals(12, port.getMinX() - host.getMaxX(), 0.5);
        assertEquals(name.getMinX(), host.getMinX());
        assertEquals(10, name.getMinY() - host.getMaxY(), 1);
        assertEquals(10, folder.getMinY() - name.getMaxY(), 1, "its six columns have no room beside Name");
        assertEquals(port.getMaxX(), folder.getMaxX(), "both end with the sixth column");
        assertEquals(10, user.getMinY() - folder.getMaxY(), 1);

        double column = (folder.getWidth() - 5 * 12) / 6;
        assertEquals(column, user.getWidth(), 1);
        assertEquals(4 * column + 3 * 12, host.getWidth(), 1);
        assertEquals(2 * column + 12, port.getWidth(), 1);
    }

    @Test
    @DisplayName("a field can begin a line of its own where there was room")
    void startRow() {
        FormSection section = form.addSection("Account");
        section.add("User", 2, new TextInput());
        section.add("From", 2, new TextInput()).startRow();
        section.add("Until", 2, new TextInput());
        FormReader reader = new FormReader(form);

        assertEquals(place(reader.row("User")).getMinX(), place(reader.row("From")).getMinX());
        assertTrue(place(reader.row("From")).getMinY() > place(reader.row("User")).getMaxY());
        assertEquals(place(reader.row("From")).getMinY(), place(reader.row("Until")).getMinY());
    }

    @Test
    @DisplayName("a number of columns outside 1 to 6 is refused")
    void columnsOutside() {
        FormSection section = form.addSection("Server");
        for (int columns : new int[] {0, -1, 7}) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                    () -> section.add("Host", columns, new TextInput()));
            assertTrue(refused.getMessage().contains("Host"), refused.getMessage());
        }
        assertEquals(0, new FormReader(form).nodes("form-field").size());
    }

    @Test
    @DisplayName("Tab goes through the fields in the order of the code, over the sections, then to the buttons")
    void tabOrder() {
        FormSection server = form.addSection("Server");
        server.add("Name", 6, new TextInput());
        server.add("Host", 4, new TextInput());
        server.add("Port", 2, new NumberInput());
        FormSection account = form.addSection("Account");
        account.add("Active", 3, new SwitchInput());
        account.add("User", 3, new TextInput());
        FormReader reader = new FormReader(form);
        reader.type("Name", "changed");

        List<Node> visited = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            Node owner = reader.scene().getFocusOwner();
            visited.add(owner);
            owner.requestFocusTraversal(TraversalDirection.NEXT);
        }
        assertEquals(List.of(reader.field("Name"), reader.field("Host"), reader.field("Port"), reader.field("Active"),
                reader.field("User"), reader.discardButton(), reader.saveButton()), visited);
    }

    @Test
    @DisplayName("a message that fits the width of its field takes one line, and nothing below it stays empty")
    void messageAtTheFieldsWidth() {
        FormSection section = form.addSection("Server");
        section.add("Host", 6, new TextInput());
        section.add("Name", 6, new TextInput());
        FormReader reader = new FormReader(form);
        double before = reader.row("Host").getHeight();

        reader.row("Host").getMessages().add(FieldMessage.warning(LONG_TEXT));
        reader.layOut();
        double oneLine = reader.row("Host").getHeight() - before;
        assertTrue(oneLine > 10 && oneLine < 26, "one line of a message: " + oneLine);
        assertEquals(10, place(reader.row("Name")).getMinY() - place(reader.row("Host")).getMaxY(), 1);

        reader.row("Host").getMessages().setAll(FieldMessage.warning((LONG_TEXT + ". ").repeat(6)));
        reader.layOut();
        assertTrue(reader.row("Host").getHeight() - before > 2 * oneLine, "a longer one wraps");
        assertEquals(10, place(reader.row("Name")).getMinY() - place(reader.row("Host")).getMaxY(), 1);
        Node message = reader.node("form-field-message");
        assertEquals(place(reader.row("Host")).getMaxY(), place(message).getMaxY(), 1, "the row ends with its message");
    }

    @Test
    @DisplayName("a switch stands on the line of the inputs beside it, and at the top of a line of its own")
    void switchOnTheLineOfTheInputs() {
        FormSection section = form.addSection("Account");
        section.add("User", 3, new TextInput());
        section.add("Active", 3, new SwitchInput());
        section.add("Tell", 6, new SwitchInput());
        FormReader reader = new FormReader(form);

        Bounds user = place(reader.row("User").getInput().getNode());
        Bounds active = place(reader.field("Active"));
        assertEquals(user.getCenterY(), active.getCenterY(), 1);
        assertEquals(10, place(reader.row("Tell")).getMinY() - place(reader.row("User")).getMaxY(), 1);
    }

    @Test
    @DisplayName("a section shows its title beside its fields, one without a title its fields alone, and they follow "
            + "each other")
    void sections() {
        form.addSection("Server").add("Host", 6, new TextInput());
        form.addSection("").add("Name", 6, new TextInput());
        FormReader reader = new FormReader(form);

        List<Node> titles = reader.nodes("form-section-title");
        assertEquals(1, titles.size());
        assertEquals("Server", ((Label) titles.get(0)).getText());
        assertTrue(place(titles.get(0)).getMaxX() <= place(reader.row("Host")).getMinX());
        List<Node> sections = reader.nodes("form-section");
        assertEquals(place(titles.get(0)).getMinX(), place(reader.row("Name")).getMinX(), 0.5);
        assertTrue(place(sections.get(0)).getMaxY() < place(sections.get(1)).getMinY());
    }

    // --- Scrolling -----------------------------------------------------------------------------------

    @Test
    @DisplayName("a form with more fields than room scrolls them, its footer stays, another record starts at the top")
    void footerStays() {
        manyFields();
        FormReader reader = new FormReader(form);
        Bounds footer = place(reader.node("form-footer"));
        assertEquals(700, footer.getMaxY(), 0.5, "the place's lower edge");
        assertEquals(footer.getMinY(), place(reader.scroll()).getMaxY(), 0.5);

        reader.scrollTo("Field 20", 0);
        assertEquals(footer, place(reader.node("form-footer")));
        assertEquals(place(reader.scroll()).getMinY(), place(reader.row("Field 20")).getMinY(), 1);
        form.open(() -> { });
        reader.layOut();
        assertEquals(0, reader.scroll().getVvalue());
    }

    @Test
    @DisplayName("a field that gets the focus by Tab comes into view whole, with its label and its message")
    void tabScrolls() {
        manyFields();
        FormReader reader = new FormReader(form);
        reader.row("Field 30").getMessages().add(FieldMessage.error("is wrong"));
        reader.layOut();
        reader.field("Field 1").requestFocus();
        for (int i = 2; i <= 40; i++) {
            reader.scene().getFocusOwner().requestFocusTraversal(TraversalDirection.NEXT);
            reader.layOut();
            assertInView(reader, "Field " + i);
        }
        for (int i = 39; i >= 1; i--) {
            reader.scene().getFocusOwner().requestFocusTraversal(TraversalDirection.PREVIOUS);
            reader.layOut();
            assertInView(reader, "Field " + i);
        }
    }

    @Test
    @DisplayName("a field the reader presses with the mouse does not move under it")
    void pressDoesNotScroll() {
        manyFields();
        FormReader reader = new FormReader(form);
        reader.scrollTo("Field 20", -10);
        double before = reader.scroll().getVvalue();

        reader.pressMouse(reader.row("Field 20").getInput().getNode());
        assertSame(reader.field("Field 20"), reader.scene().getFocusOwner());
        assertEquals(before, reader.scroll().getVvalue());
        reader.releaseMouse(reader.row("Field 20").getInput().getNode());
        assertEquals(before, reader.scroll().getVvalue());
    }

    @Test
    @DisplayName("what the reader looks at stays where it is when a field above it gets a message")
    void messageAboveTheView() {
        manyFields();
        FormReader reader = new FormReader(form);
        reader.scrollTo("Field 20", 5);
        double before = place(reader.row("Field 20")).getMinY();

        reader.row("Field 3").getMessages().add(FieldMessage.error(LONG_TEXT.repeat(4)));
        reader.layOut();
        assertEquals(before, place(reader.row("Field 20")).getMinY(), 1);
    }

    @Test
    @DisplayName("the scroll bar takes no room from the fields: they stand as they stood when it comes, and beside it")
    void scrollBarMovesNothing() {
        FormSection section = form.addSection("");
        for (int i = 1; i <= 10; i++) {
            section.add("Field " + i, 3, new TextInput());
        }
        FormReader reader = new FormReader(form);
        for (double width : new double[] {500, 1000}) {
            reader.row("Field 1").getMessages().clear();
            reader.resize(width);
            ScrollBar bar = (ScrollBar) reader.scroll().lookupAll(".scroll-bar").stream()
                    .filter(each -> each.getParent() == reader.scroll()
                            && ((ScrollBar) each).getOrientation() == Orientation.VERTICAL)
                    .findFirst().orElseThrow();
            assertFalse(bar.isVisible());
            Bounds before = place(reader.row("Field 2"));

            reader.row("Field 1").getMessages().add(FieldMessage.error(LONG_TEXT.repeat(40)));
            reader.layOut();
            assertTrue(bar.isVisible());
            assertEquals(before.getMinX(), place(reader.row("Field 2")).getMinX());
            assertEquals(before.getWidth(), place(reader.row("Field 2")).getWidth());
            assertTrue(place(reader.node("form-section")).getMaxX() <= place(bar).getMinX(), "beside the bar");
        }
    }

    private void manyFields() {
        FormSection section = form.addSection("Many");
        for (int i = 1; i <= 40; i++) {
            section.add("Field " + i, 6, new TextInput());
        }
    }

    private static void assertInView(FormReader reader, String label) {
        Bounds view = place(reader.scroll());
        Bounds row = place(reader.row(label));
        assertTrue(row.getMinY() >= view.getMinY() && row.getMaxY() <= view.getMaxY(),
                label + " at " + row.getMinY() + " to " + row.getMaxY() + " of " + view);
    }

    // --- The footer ----------------------------------------------------------------------------------

    @Test
    @DisplayName("the footer stands at the bottom: the legend left, then progress, status, Discard and Save")
    void footer() {
        FormEntry<String> host = form.addSection("Server").add("Host", 6, new TextInput()).required();
        FormReader reader = new FormReader(form);
        host.setValue("one");
        reader.layOut();

        assertEquals(700, place(reader.node("form-footer")).getMaxY(), 0.5);
        List<String> order = List.of("form-legend", "form-progress", "form-status", "form-discard", "form-save");
        for (int i = 1; i < order.size(); i++) {
            assertTrue(place(reader.node(order.get(i - 1))).getMaxX() <= place(reader.node(order.get(i))).getMinX(),
                    order.get(i));
        }
        assertEquals("* required", ((Label) reader.node("form-legend")).getText());
        assertEquals("Discard", reader.discardButton().getText());
        assertEquals("Save", reader.saveButton().getText());
    }

    @Test
    @DisplayName("while it is narrow the legend goes first, then the end of the status, whose tooltip shows it whole; "
            + "the buttons never do")
    void narrowFooter() {
        FormEntry<String> host = form.addSection("Server").add("Name of the server", 6, new TextInput()).required();
        FormReader reader = new FormReader(form, 600);
        host.setValue("one");
        reader.layOut();
        Label status = (Label) reader.node("form-status");
        assertTrue(reader.node("form-legend").isVisible());
        assertNull(status.getTooltip());
        double save = reader.saveButton().getWidth();
        assertTrue(save >= 80, "a short word still gives a button to aim at: " + save);

        // The widths at which each of them goes depend on the font.
        double width = 600;
        while (reader.node("form-legend").isVisible()) {
            assertTrue(width > 300, "the legend never goes");
            assertFalse(status.isTextTruncated(), "the legend goes first, not at " + width);
            width -= 10;
            reader.resize(width);
        }
        double withoutLegend = width;
        assertFalse(status.isTextTruncated(), "without the legend the status has room again, at " + width);

        while (!status.isTextTruncated()) {
            assertTrue(width > 250, "the status is never cut");
            assertNull(status.getTooltip());
            width -= 10;
            reader.resize(width);
            assertFalse(reader.node("form-legend").isVisible());
        }
        assertTrue(withoutLegend - width >= 30, "the status has the legend's room before it is cut: from "
                + withoutLegend + " to " + width);
        assertEquals("Changed: Name of the server", status.getTooltip().getText());
        assertEquals(save, reader.saveButton().getWidth());
        assertTrue(place(status).getMaxX() <= place(reader.discardButton()).getMinX());
        assertTrue(place(reader.node("form-progress")).getMinX() >= 0);

        reader.resize(600);
        assertTrue(reader.node("form-legend").isVisible());
        assertNull(status.getTooltip());
    }

    // --- The look ------------------------------------------------------------------------------------

    @Test
    @DisplayName("the form's parts take the theme's tokens, and the status stands out while fields are changed")
    void look() {
        FormEntry<String> host = form.addSection("Server").add("Host", 6, new TextInput());
        FormReader reader = new FormReader(form);
        Region canvas = FormTestSupport.tokenSwatch("-fx-canvas-color");
        Region surface = FormTestSupport.tokenSwatch("-fx-surface-color");
        Region secondary = FormTestSupport.tokenSwatch("-fx-text-secondary-color");
        Region paused = FormTestSupport.tokenSwatch("-fx-status-paused");
        FormTestSupport.layOut(canvas, surface, secondary, paused);

        assertEquals(FormTestSupport.fill(canvas), FormTestSupport.fill(form));
        assertEquals(FormTestSupport.fill(surface), FormTestSupport.fill((Region) reader.node("form-section"), 1));
        assertEquals(FormTestSupport.fill(surface), FormTestSupport.fill((Region) reader.node("form-footer")));
        Label status = (Label) reader.node("form-status");
        assertEquals(FormTestSupport.fill(secondary), status.getTextFill());

        host.setValue("one");
        reader.layOut();
        assertEquals(FormTestSupport.fill(paused), status.getTextFill());
        assertTrue(reader.saveButton().getStyleClass().contains("primary-button"));
    }

    /** Where a node stands in the scene. */
    private static Bounds place(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }
}
