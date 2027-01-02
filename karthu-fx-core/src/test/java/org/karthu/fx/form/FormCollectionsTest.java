package org.karthu.fx.form;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleListProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.ObservableSet;
import javafx.scene.control.ListView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A field whose value is a list, a set or a map, from the record an application opens to the way back: for a control
 * that sets another collection with each change, and for one that keeps an observable collection and changes what is in
 * it. What counts is what is in the collection, never which object it is.
 */
class FormCollectionsTest {

    private Form form;
    private FormSection section;
    private FormReader reader;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @BeforeEach
    void createForm() {
        form = new Form();
        section = form.addSection("Permissions");
        reader = new FormReader(form);
    }

    // --- A control that sets another collection ------------------------------------------------------

    @Test
    @DisplayName("a list the control replaces: another one is a change, an equal one is none, and the way back shows"
            + " the list from before")
    void replacedList() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(List.of());
        List<List<String>> shown = showing(groups);
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(List.of("Sales", "Support")));
        assertFalse(form.isChanged());
        assertEquals(List.of("Sales", "Support"), shown.getLast());

        groups.set(List.of("Sales"));
        assertEquals("Changed: Groups", reader.status());
        groups.set(new ArrayList<>(List.of("Sales", "Support")));
        assertFalse(form.isChanged(), "the same groups again");
        groups.set(List.of("Support", "Sales"));
        assertTrue(form.isChanged(), "the order of a list counts");

        reader.discardButton().fire();
        assertFalse(form.isChanged());
        assertEquals(List.of("Sales", "Support"), entry.getValue());
        assertEquals(List.of("Sales", "Support"), shown.getLast());
    }

    @Test
    @DisplayName("the order of a set does not count")
    void orderOfASet() {
        ObjectProperty<Set<String>> rights = new SimpleObjectProperty<>(Set.of());
        FormEntry<Set<String>> entry = section.add("Rights", 3, new NodeInput<>(new ListView<>(), rights));
        form.open(() -> entry.setValue(new LinkedHashSet<>(List.of("Read", "Write"))));

        rights.set(Set.of("Read"));
        assertTrue(form.isChanged());
        rights.set(new LinkedHashSet<>(List.of("Write", "Read")));
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("an empty collection is nothing, as no collection at all is")
    void emptyIsNothing() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>();
        ObjectProperty<Map<String, String>> options = new SimpleObjectProperty<>(Map.of());
        FormEntry<List<String>> entry = add(groups);
        section.add("Options", 3, new NodeInput<>(new ListView<>(), options));
        form.open(() -> {
        });
        assertNull(entry.getValue());

        groups.set(List.of());
        options.set(null);
        assertFalse(form.isChanged());
        groups.set(List.of("Sales"));
        assertTrue(form.isChanged());
    }

    @Test
    @DisplayName("the control gets back a collection of the class it works with, in its order, also where it was"
            + " changed in place, which a set that tells nobody shows with the next change of any field")
    void classOfTheCollection() {
        ObjectProperty<TreeSet<String>> rights = new SimpleObjectProperty<>(new TreeSet<>());
        List<TreeSet<String>> shown = new ArrayList<>();
        rights.addListener((observable, before, now) -> shown.add(now));
        FormEntry<TreeSet<String>> entry = section.add("Rights", 3, new NodeInput<>(new ListView<>(), rights));
        section.add("Name", 3, new TextInput());
        reader.layOut();
        TreeSet<String> stored = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        stored.addAll(List.of("write", "Read"));
        form.open(() -> entry.setValue(stored));

        rights.get().add("Delete");
        reader.type("Name", "Anna");
        assertEquals("Changed: Rights, Name", reader.status());
        reader.discardButton().fire();

        assertEquals(List.of("Read", "write"), List.copyOf(shown.getLast()));
        TreeSet<String> own = entry.getValue();
        assertTrue(own.contains("WRITE"), "ordered as the application's set");
    }

    // --- A control that keeps its collection ---------------------------------------------------------

    @Test
    @DisplayName("a list the control keeps: a change in it is a change of the field, and the form fills the same list"
            + " for every record and on the way back")
    void keptList() {
        ObservableList<String> items = FXCollections.observableArrayList("Everyone");
        Property<List<String>> property = new SimpleObjectProperty<>(items);
        keepsItsList(items, property, add(property));
    }

    @Test
    @DisplayName("a list property around the control's list works as the list does")
    void listProperty() {
        ObservableList<String> items = FXCollections.observableArrayList("Everyone");
        SimpleListProperty<String> property = new SimpleListProperty<>(items);
        FormEntry<ObservableList<String>> entry =
                section.add("Groups", 3, new NodeInput<>(new ListView<>(items), property));
        form.open(() -> entry.setValue(FXCollections.observableArrayList("Sales")));
        assertEquals(List.of("Sales"), items);

        items.add("Support");
        assertEquals("Changed: Groups", reader.status());
        reader.discardButton().fire();
        assertEquals(List.of("Sales"), items);
        assertSame(items, property.get());
    }

    private void keepsItsList(ObservableList<String> items, Property<List<String>> property,
                              FormEntry<List<String>> entry) {
        form.open(() -> entry.setValue(List.of("Sales", "Support")));
        assertEquals(List.of("Sales", "Support"), items);

        items.remove("Sales");
        assertEquals("Changed: Groups", reader.status());
        items.addFirst("Sales");
        assertEquals("No changes", reader.status());
        items.add("Logistics");
        reader.discardButton().fire();
        assertEquals(List.of("Sales", "Support"), items);
        assertFalse(form.isChanged());

        form.setOnSave(() -> CompletableFuture.completedFuture(FormAnswer.done()));
        items.clear();
        reader.saveButton().fire();
        assertFalse(form.isChanged(), "what is in the list now is saved");
        items.add("Sales");
        assertTrue(form.isChanged());
        reader.discardButton().fire();
        assertEquals(List.of(), items);

        form.openNew(() -> {
        });
        assertEquals(List.of("Everyone"), items, "the initial groups");
        entry.setValue(null);
        assertEquals(List.of(), items, "nothing is the empty list");
        assertSame(items, property.getValue(), "the control's own list all the time");
    }

    @Test
    @DisplayName("a set and a map the control keeps work as a list does")
    void keptSetAndMap() {
        ObservableSet<String> ticks = FXCollections.observableSet(new LinkedHashSet<>(List.of("Read")));
        ObservableMap<String, String> options = FXCollections.observableHashMap();
        FormEntry<Set<String>> rights = section.add("Rights", 3,
                new NodeInput<>(new ListView<>(), new SimpleObjectProperty<Set<String>>(ticks)));
        FormEntry<Map<String, String>> more = section.add("Options", 3,
                new NodeInput<>(new ListView<>(), new SimpleObjectProperty<Map<String, String>>(options)));
        form.open(() -> {
            rights.setValue(Set.of("Read", "Write"));
            more.setValue(Map.of("colour", "red", "size", "5"));
        });
        assertEquals(Set.of("Read", "Write"), ticks);
        assertEquals(Map.of("colour", "red", "size", "5"), options);

        ticks.remove("Read");
        options.put("colour", "blue");
        assertEquals("Changed: Rights, Options", reader.status());
        options.put("weight", "1");
        options.remove("size");

        reader.discardButton().fire();
        assertEquals(Set.of("Read", "Write"), ticks);
        assertEquals(Map.of("colour", "red", "size", "5"), options);
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("a collection set at once is one change, whatever it takes to change the control's")
    void oneChange() {
        ObservableSet<String> ticks = FXCollections.observableSet(new LinkedHashSet<>());
        FormEntry<Set<String>> rights = section.add("Rights", 3,
                new NodeInput<>(new ListView<>(), new SimpleObjectProperty<Set<String>>(ticks)));
        form.open(() -> rights.setValue(Set.of("Read")));
        ticks.add("Write");
        List<Boolean> heard = new ArrayList<>();
        form.changedProperty().addListener((observable, before, changed) -> heard.add(changed));

        // On the way from Read and Write to Read and Delete the set is as it was saved for a moment.
        rights.setValue(Set.of("Read", "Delete"));
        assertEquals(List.of(), heard);

        rights.setValue(Set.of("Read"));
        assertEquals(List.of(false), heard);
    }

    @Test
    @DisplayName("a control that keeps another list from now on: a change in that one counts, one in the list before"
            + " no more, and the way back leads to the list before")
    void anotherList() {
        ObservableList<String> first = FXCollections.observableArrayList("Sales");
        ObservableList<String> second = FXCollections.observableArrayList("Sales");
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(first);
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(List.of("Sales")));

        groups.set(second);
        assertFalse(form.isChanged(), "the same groups");
        second.add("Support");
        assertEquals("Changed: Groups", reader.status());
        second.remove("Support");
        assertFalse(form.isChanged());
        first.add("Logistics");
        assertFalse(form.isChanged(), "nobody shows this list any more");

        second.add("Support");
        reader.discardButton().fire();
        assertSame(first, groups.get());
        assertEquals(List.of("Sales"), first);
    }

    @Test
    @DisplayName("an observable list nobody can change is replaced")
    void unmodifiableObservableList() {
        ObservableList<String> items = FXCollections.observableArrayList("Sales");
        ObjectProperty<List<String>> groups =
                new SimpleObjectProperty<>(FXCollections.unmodifiableObservableList(items));
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(List.of("Support")));
        assertEquals(List.of("Support"), groups.get());

        groups.set(FXCollections.unmodifiableObservableList(items));
        items.add("Logistics");
        assertEquals("Changed: Groups", reader.status());
        reader.discardButton().fire();
        assertEquals(List.of("Support"), groups.get());
    }

    // --- What belongs to whom ------------------------------------------------------------------------

    @Test
    @DisplayName("what the application gives and gets is its own: to change it changes nothing in the form")
    void applicationsOwn() {
        ObservableList<String> items = FXCollections.observableArrayList();
        FormEntry<List<String>> kept = add(new SimpleObjectProperty<>(items));
        ObjectProperty<Set<String>> rights = new SimpleObjectProperty<>(Set.of());
        FormEntry<Set<String>> replaced = section.add("Rights", 3, new NodeInput<>(new ListView<>(), rights));
        List<String> groups = new ArrayList<>(List.of("Sales"));
        Set<String> ticks = new LinkedHashSet<>(List.of("Read"));
        form.open(() -> {
            kept.setValue(groups);
            replaced.setValue(ticks);
        });

        groups.clear();
        ticks.clear();
        kept.getValue().add("Logistics");
        replaced.getValue().add("Write");

        assertEquals(List.of("Sales"), kept.getValue());
        assertEquals(Set.of("Read"), replaced.getValue());
        List<String> before = kept.getValue();
        items.add("Support");
        assertEquals(List.of("Sales"), before, "no list that changes under a record in another thread");
    }

    @Test
    @DisplayName("an observable list from the application, set into a control without one of its own, is no list the"
            + " control keeps: each one is shown")
    void observableListOfTheApplication() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(List.of());
        List<List<String>> shown = showing(groups);
        FormEntry<List<String>> entry = add(groups);

        form.open(() -> entry.setValue(FXCollections.observableArrayList("Sales")));
        assertEquals(List.of("Sales"), shown.getLast());
        entry.setValue(FXCollections.observableArrayList("Support"));
        assertEquals(List.of("Support"), shown.getLast());
        assertTrue(form.isChanged());
        reader.discardButton().fire();
        assertEquals(List.of("Sales"), shown.getLast());
    }

    // --- Support -------------------------------------------------------------------------------------

    private FormEntry<List<String>> add(Property<List<String>> value) {
        return section.add("Groups", 3, new NodeInput<>(new ListView<>(), value));
    }

    /** What a control that looks at its property alone shows, one after the other. */
    private static List<List<String>> showing(ObjectProperty<List<String>> value) {
        List<List<String>> shown = new ArrayList<>();
        value.addListener((observable, before, now) -> shown.add(now == null ? null : List.copyOf(now)));
        return shown;
    }
}
