package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.TabPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * The tabs of a form: the strip, and below it the page of the one in front. It decides which tab is in front and how
 * one gives way to another: the next page shows, the focus goes there, and only then the page before hides. A field
 * that hid with the focus in it would have JavaFX hand the focus on to any other, which is no choice of the reader.
 *
 * <p>The strip is JavaFX's tab pane, for its look, for the menu of the tabs that find no room and for what it tells a
 * screen reader. The pages do not lie in it. A tab pane around the fields would change the tab with every arrow key a
 * field leaves, and take the focus with every press that reaches it.
 */
final class FormTabs extends VBox {

    /** Brings entries into the order of their tabs, those of one tab as they are. */
    static final Comparator<FormEntry<?>> BY_TAB = Comparator.comparingInt(entry -> entry.getTab().getIndex());

    private final Form form;
    private final Consumer<FormTab> enter;
    private final List<FormTab> tabs = new ArrayList<>();
    private final Strip strip = new Strip();
    /** The pages, all of them laid out, so that the form is as large as its largest and none moves as it shows. */
    private final StackPane pages = new StackPane();
    private FormTab front;

    /**
     * Creates the place of the tabs, without one.
     *
     * @param form  the form
     * @param enter puts the focus into a tab
     */
    FormTabs(Form form, Consumer<FormTab> enter) {
        this.form = form;
        this.enter = enter;
        VBox.setVgrow(pages, Priority.ALWAYS);
        getChildren().add(pages);
        strip.getSelectionModel().selectedItemProperty().addListener((observable, before, chosen) -> {
            if (chosen instanceof FormTabHeader header && header.getTab() != front) {
                goTo(header.getTab());
            }
        });
    }

    // --- Building ------------------------------------------------------------------------------------

    /**
     * Adds a tab after the others.
     *
     * @throws IllegalStateException when the form has sections of its own
     */
    FormTab add(String title) {
        if (!tabs.isEmpty() && tabs.getFirst().getTitle().isEmpty()) {
            throw new IllegalStateException("the form has sections of its own, so it takes no tab \"" + title + "\"");
        }
        return take(new FormTab(form, this, title));
    }

    /**
     * Returns the one page of a form without tabs, which takes its sections.
     *
     * @throws IllegalStateException when the form has tabs
     */
    FormTab only() {
        if (tabs.isEmpty()) {
            return take(new FormTab(form, this, ""));
        }
        if (!tabs.getFirst().getTitle().isEmpty()) {
            throw new IllegalStateException("the form has tabs, so a section belongs to one of them");
        }
        return tabs.getFirst();
    }

    private FormTab take(FormTab tab) {
        tabs.add(tab);
        if (front == null) {
            front = tab;
        }
        tab.getPage().setVisible(tab == front);
        pages.getChildren().add(tab.getPage());
        strip.getTabs().add(new FormTabHeader(tab));
        if (tabs.size() == 2) {
            getChildren().addFirst(strip);
        }
        return tab;
    }

    // --- What there is -------------------------------------------------------------------------------

    /** Returns the tabs in the order of the strip. */
    List<FormTab> getTabs() {
        return Collections.unmodifiableList(tabs);
    }

    /** Whether there is a strip to choose from. */
    boolean areSeveral() {
        return tabs.size() > 1;
    }

    /** Returns the tab in front, null for a form without any. */
    FormTab getFront() {
        return front;
    }

    /**
     * Shows what is to do on each tab.
     *
     * @param state  where the record stands
     * @param toSave whether the reader saves what they changed
     */
    void refreshMarks(FormRecord.State state, boolean toSave) {
        strip.getTabs().forEach(header -> ((FormTabHeader) header).refresh(state, toSave, form.getTexts()));
    }

    // --- From tab to tab -----------------------------------------------------------------------------

    /** The reader goes to a tab, back to where they were there. */
    void goTo(FormTab tab) {
        show(tab, () -> enter.accept(tab));
    }

    /** The reader goes on by some tabs, or back, round at the ends. */
    void goOn(int steps) {
        goTo(tabs.get(Math.floorMod(tabs.indexOf(front) + steps, tabs.size())));
    }

    /**
     * Brings a tab to the front.
     *
     * @param tab  the tab
     * @param then runs once the tab shows, and may put the focus into it; a focus it leaves on the tab before goes to
     *             where the reader was on this one
     */
    void show(FormTab tab, Runnable then) {
        FormTab before = front;
        if (tab == before) {
            then.run();
            return;
        }
        front = tab;
        strip.getSelectionModel().select(tab.getIndex());
        tab.getPage().setVisible(true);
        then.run();
        if (front == before) {
            // What applied as the reader left a field opened another record, which shows from this tab on.
            return;
        }
        if (hasFocus(before.getPage())) {
            enter.accept(front);
        }
        before.getPage().setVisible(false);
    }

    private boolean hasFocus(Node page) {
        Node owner = getScene() == null ? null : getScene().getFocusOwner();
        while (owner != null && owner != page) {
            owner = owner.getParent();
        }
        return owner != null;
    }

    /**
     * The strip. It never has the focus: a reader who chooses a tab goes on in its fields, and one who presses the tab
     * they are on stays where they are.
     */
    private static final class Strip extends TabPane {

        private Strip() {
            getStyleClass().add("form-tabs");
            setFocusTraversable(false);
            setMinHeight(USE_PREF_SIZE);
            setMaxHeight(USE_PREF_SIZE);
        }

        @Override
        public void requestFocus() {
            // JavaFX asks with each press on a tab.
        }
    }
}
