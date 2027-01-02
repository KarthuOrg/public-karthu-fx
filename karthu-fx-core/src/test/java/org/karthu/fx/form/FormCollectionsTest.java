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

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentSkipListSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A field whose value is a list, a set or a map, from the record an application opens to the way back: for a control
 * that gets another collection with each value, and for one that keeps an observable collection and has what is in it
 * changed. What the property holds as the field is added decides which of the two it is. What counts is what is in a
 * collection, never which object it is.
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

    // --- Filled in -----------------------------------------------------------------------------------

    @Test
    @DisplayName("a required field with a collection asks for a filled one, replaced by its control or kept")
    void required() {
        ObjectProperty<List<String>> replaced = new SimpleObjectProperty<>(List.of());
        ObservableList<String> kept = FXCollections.observableArrayList();
        section.add("Groups", 3, new NodeInput<>(new ListView<>(), replaced)).required();
        section.add("Areas", 3, new NodeInput<>(new ListView<>(), new SimpleListProperty<>(kept))).required();
        form.setOnSave(CompletableFuture::new);
        form.openNew(() -> { });
        form.save();
        assertEquals(List.of("is required"), reader.messages("Groups"));
        assertEquals(List.of("is required"), reader.messages("Areas"));
        assertEquals("Not saved yet, please check: [Groups] [Areas]", reader.notice());

        replaced.set(List.of("Sales"));
        kept.add("Reports");
        assertEquals(List.of(), reader.messages("Groups"));
        assertEquals(List.of(), reader.messages("Areas"));
        replaced.set(List.of());
        kept.clear();
        assertEquals(List.of("is required"), reader.messages("Groups"));
        assertEquals(List.of("is required"), reader.messages("Areas"));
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
    @DisplayName("a list changed in place and then replaced by an equal one is a change")
    void changedInPlaceAndReplaced() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(List.of());
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(List.of("Sales")));

        List<String> now = groups.get();
        now.add("Support");
        groups.set(new ArrayList<>(now));
        assertTrue(form.isChanged());
    }

    @Test
    @DisplayName("an observable list that comes into such a property later is no list the control keeps: a change in it"
            + " counts, and each value of the application is shown")
    void observableListLater() {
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
        form.open(() -> entry.setValue(FXCollections.observableArrayList("Logistics")));
        assertEquals(List.of("Logistics"), shown.getLast());

        ObservableList<String> ofTheControl = FXCollections.observableArrayList("Logistics");
        groups.set(ofTheControl);
        assertFalse(form.isChanged());
        ofTheControl.add("Support");
        assertTrue(form.isChanged());
        entry.setValue(List.of("Everyone"));
        assertEquals(List.of("Everyone"), shown.getLast());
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

    @Test
    @DisplayName("a queue changed in place, which equals no other queue, is a change too and comes back as a queue")
    void queue() {
        ObjectProperty<Deque<String>> steps = new SimpleObjectProperty<>(new ArrayDeque<>());
        List<Deque<String>> shown = new ArrayList<>();
        steps.addListener((observable, before, now) -> shown.add(now));
        FormEntry<Deque<String>> entry = section.add("Steps", 3, new NodeInput<>(new ListView<>(), steps));
        section.add("Name", 3, new TextInput());
        reader.layOut();
        form.open(() -> entry.setValue(new ArrayDeque<>(List.of("Build"))));

        steps.get().add("Test");
        reader.type("Name", "Anna");
        assertEquals("Changed: Steps, Name", reader.status());
        reader.discardButton().fire();
        assertEquals(List.of("Build"), List.copyOf(shown.getLast()));
        assertFalse(form.isChanged());
    }

    // --- Nothing -------------------------------------------------------------------------------------

    @Test
    @DisplayName("nothing is an empty collection for a property that began with one, of its kind")
    void nothingIsEmpty() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(List.of());
        ObjectProperty<SortedSet<String>> rights = new SimpleObjectProperty<>(new TreeSet<>(Comparator.reverseOrder()));
        ObjectProperty<Map<String, String>> options = new SimpleObjectProperty<>(Map.of());
        FormEntry<List<String>> list = add(groups);
        FormEntry<SortedSet<String>> set = section.add("Rights", 3, new NodeInput<>(new ListView<>(), rights));
        FormEntry<Map<String, String>> map = section.add("Options", 3, new NodeInput<>(new ListView<>(), options));
        form.open(() -> {
            list.setValue(null);
            set.setValue(null);
            map.setValue(null);
        });
        assertEquals(List.of(), groups.get());
        assertEquals(Map.of(), options.get());
        rights.get().addAll(List.of("Read", "Write"));
        assertEquals("Write", rights.get().first(), "in the order it began with");
        rights.set(null);

        groups.set(null);
        options.set(null);
        assertEquals(List.of(), list.getValue());
        assertEquals(Set.of(), set.getValue());
        assertEquals(Map.of(), map.getValue());
        assertFalse(form.isChanged());
        groups.set(List.of("Sales"));
        assertTrue(form.isChanged());
    }

    @Test
    @DisplayName("nothing stays null for a property that began with null, and an empty collection in it is no change")
    void nothingIsNull() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>();
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(null));
        assertNull(groups.get());
        assertNull(entry.getValue());

        groups.set(List.of());
        assertFalse(form.isChanged());
        assertEquals(List.of(), entry.getValue());
        groups.set(List.of("Sales"));
        assertTrue(form.isChanged());
    }

    @Test
    @DisplayName("a converter reads an empty collection as any other, so nothing is an empty one on its side too")
    void nothingConverted() {
        ObservableList<String> items = FXCollections.observableArrayList();
        FormEntry<List<Integer>> entry = section.add("Ports", 3,
                new NodeInput<>(new ListView<>(items), new SimpleObjectProperty<List<String>>(items)),
                new FormConverter<List<String>, List<Integer>>() {
                    @Override
                    public List<Integer> read(List<String> value) {
                        return value.stream().map(Integer::valueOf).toList();
                    }

                    @Override
                    public List<String> write(List<Integer> value) {
                        return value.stream().map(String::valueOf).toList();
                    }
                });
        form.open(() -> entry.setValue(List.of(25, 587)));
        assertEquals(List.of("25", "587"), items);
        assertEquals(List.of(25, 587), entry.getValue());

        entry.setValue(null);
        assertEquals(List.of(), items);
        assertEquals(List.of(), entry.getValue());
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
            + " no more, and the way back changes the list the control has now")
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
        first.add("Logistics");

        reader.discardButton().fire();
        assertSame(second, groups.get());
        assertEquals(List.of("Sales"), second);
        assertEquals(List.of("Sales", "Logistics"), first, "nobody shows this list any more");
        assertFalse(form.isChanged());
        first.clear();
        assertFalse(form.isChanged());
    }

    @Test
    @DisplayName("the property of a control's own list may be bound to where the control has it: nobody sets it")
    void boundProperty() {
        ListView<String> list = new ListView<>();
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>();
        groups.bind(list.itemsProperty());
        FormEntry<List<String>> entry = section.add("Groups", 3, new NodeInput<>(list, groups));
        form.open(() -> entry.setValue(List.of("Sales")));
        assertEquals(List.of("Sales"), list.getItems());

        list.setItems(FXCollections.observableArrayList("Support"));
        assertTrue(form.isChanged());
        reader.discardButton().fire();
        assertEquals(List.of("Sales"), list.getItems());
    }

    @Test
    @DisplayName("a property that lost its observable list gets another one")
    void lostList() {
        ObjectProperty<List<String>> groups = new SimpleObjectProperty<>(FXCollections.observableArrayList());
        FormEntry<List<String>> entry = add(groups);
        form.open(() -> entry.setValue(List.of("Sales")));

        groups.set(null);
        assertTrue(form.isChanged());
        assertEquals(List.of(), entry.getValue());
        reader.discardButton().fire();
        assertEquals(List.of("Sales"), groups.get());
        groups.get().add("Support");
        assertTrue(form.isChanged(), "one that tells of a change in it");
    }

    @Test
    @DisplayName("a value that is a view of the control's own list is read before the list changes")
    void viewOfTheKeptList() {
        ObservableList<String> items = FXCollections.observableArrayList();
        FormEntry<List<String>> entry = add(new SimpleObjectProperty<>(items));
        form.open(() -> entry.setValue(List.of("Sales", "Support", "Logistics")));

        entry.setValue(items.filtered(item -> item.startsWith("S")));
        assertEquals(List.of("Sales", "Support"), items);
        entry.setValue(items.subList(0, 1));
        assertEquals(List.of("Sales"), items);
    }

    @Test
    @DisplayName("what is equal decides what is taken out of a kept set or map, not the order of the one that comes in,"
            + " and null is an entry like any other")
    void entriesTakenOut() {
        ObservableMap<String, String> headers = FXCollections.observableMap(new LinkedHashMap<>(Map.of("accept", "x")));
        ObservableSet<String> ticks = FXCollections.observableSet(new LinkedHashSet<>());
        ticks.add(null);
        FormEntry<Map<String, String>> map = section.add("Headers", 3,
                new NodeInput<>(new ListView<>(), new SimpleObjectProperty<Map<String, String>>(headers)));
        FormEntry<Set<String>> set = section.add("Rights", 3,
                new NodeInput<>(new ListView<>(), new SimpleObjectProperty<Set<String>>(ticks)));
        Map<String, String> ignoringCase = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        ignoringCase.put("Accept", "y");

        map.setValue(ignoringCase);
        assertEquals(Map.of("Accept", "y"), headers);
        set.setValue(Set.of("Read"));
        assertEquals(Set.of("Read"), ticks);
    }

    @Test
    @DisplayName("an observable list nobody can change is no list for a control to keep, and says so at once")
    void unmodifiableObservableList() {
        ObservableList<String> items = FXCollections.observableArrayList("Sales");
        FormEntry<List<String>> entry =
                add(new SimpleObjectProperty<>(FXCollections.unmodifiableObservableList(items)));

        assertThrows(UnsupportedOperationException.class, () -> entry.setValue(List.of("Support")));
        assertEquals(List.of("Sales"), items);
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
    @DisplayName("a copy is of the class of the collection, where the JDK or JavaFX has one for everybody, and a usual"
            + " list, set or map else")
    void classesOfCopies() {
        ObjectProperty<Object> value = new SimpleObjectProperty<>();
        FormEntry<Object> entry = section.add("Any", 3, new NodeInput<>(new ListView<>(), value));
        EnumMap<FieldState, String> colours = new EnumMap<>(Map.of(FieldState.ERROR, "red"));
        for (Object each : List.of(new ArrayList<>(List.of(1)), new LinkedList<>(List.of(1)),
                new ArrayDeque<>(List.of(1)), new LinkedHashSet<>(List.of(1)), new TreeSet<>(List.of(1)),
                EnumSet.of(FieldState.ERROR), new LinkedHashMap<>(Map.of(1, 2)), new TreeMap<>(Map.of(1, 2)), colours,
                FXCollections.observableArrayList(1), FXCollections.observableSet(1),
                FXCollections.observableMap(new LinkedHashMap<>(Map.of(1, 2))))) {
            entry.setValue(each);
            assertSame(each.getClass(), value.get().getClass());
            assertNotSame(each, value.get());
            assertEquals(each.toString(), value.get().toString());
            assertNotSame(value.get(), entry.getValue());
        }
        entry.setValue(List.of(1));
        assertSame(ArrayList.class, value.get().getClass());
        entry.setValue(Map.of(1, 2));
        assertSame(LinkedHashMap.class, value.get().getClass());
        entry.setValue(new ConcurrentSkipListSet<>(List.of(1)));
        assertSame(TreeSet.class, value.get().getClass());
    }

    @Test
    @DisplayName("a view of the application's list is copied as any other, in and out")
    void views() {
        String[] array = {"Read"};
        List<String> groups = new ArrayList<>(List.of("Sales"));
        ObjectProperty<List<String>> property = new SimpleObjectProperty<>(List.of());
        FormEntry<List<String>> entry = add(property);
        FormEntry<List<String>> rights =
                section.add("Rights", 3, new NodeInput<>(new ListView<>(), new SimpleObjectProperty<>(List.of())));
        form.open(() -> {
            entry.setValue(Collections.unmodifiableList(groups));
            rights.setValue(Arrays.asList(array));
        });

        // As an application does that stores into the list its record has.
        List<String> value = entry.getValue();
        groups.clear();
        groups.addAll(value);
        assertEquals(List.of("Sales"), groups);
        array[0] = "Write";
        assertEquals(List.of("Read"), rights.getValue());

        property.set(Collections.unmodifiableList(groups));
        List<String> shown = entry.getValue();
        groups.add("Support");
        assertEquals(List.of("Sales"), shown);
    }

    @Test
    @DisplayName("the collections in a collection are copied with it, each in its own order")
    void nested() {
        ObjectProperty<Map<String, Set<String>>> permissions = new SimpleObjectProperty<>(Map.of());
        FormEntry<Map<String, Set<String>>> entry =
                section.add("Permissions", 3, new NodeInput<>(new ListView<>(), permissions));
        section.add("Name", 3, new TextInput());
        reader.layOut();
        Set<String> sales = new TreeSet<>(Comparator.reverseOrder());
        sales.addAll(List.of("Read", "Write"));
        Map<String, Set<String>> stored = new LinkedHashMap<>(Map.of("Sales", sales));
        form.open(() -> entry.setValue(stored));

        sales.clear();
        entry.getValue().get("Sales").clear();
        assertEquals(Map.of("Sales", Set.of("Read", "Write")), entry.getValue());
        assertEquals(List.of("Write", "Read"), List.copyOf(permissions.get().get("Sales")));

        permissions.get().get("Sales").remove("Write");
        reader.type("Name", "Anna");
        assertEquals("Changed: Permissions, Name", reader.status());
        reader.discardButton().fire();
        assertEquals(Map.of("Sales", Set.of("Read", "Write")), permissions.get());
    }

    @Test
    @DisplayName("a property that outlives the form does not keep it, and a form that is there goes on to hear it")
    void formIsGone() {
        ObservableList<String> items = FXCollections.observableArrayList();
        Property<List<String>> groups = new SimpleObjectProperty<>(items);
        Form stays = formOn(groups);
        WeakReference<Form> goes = new WeakReference<>(formOn(groups));

        assertTrue(isCollected(goes));
        assertFalse(stays.isChanged());
        items.add("Sales");
        assertTrue(stays.isChanged());
    }

    private static Form formOn(Property<List<String>> groups) {
        Form form = new Form();
        form.addSection("Permissions").add("Groups", 3, new NodeInput<>(new ListView<>(), groups));
        return form;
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

    /**
     * Whether the referenced object is collected: the garbage collector is asked a few times, with some allocation in
     * between, since one request is a hint only.
     */
    private static boolean isCollected(WeakReference<?> reference) {
        for (int attempt = 0; attempt < 20 && reference.get() != null; attempt++) {
            System.gc();
            byte[][] garbage = new byte[64][];
            for (int index = 0; index < garbage.length; index++) {
                garbage[index] = new byte[16 * 1024];
            }
        }
        return reference.get() == null;
    }
}
