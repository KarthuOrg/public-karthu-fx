package org.karthu.fx.form;

import javafx.scene.Node;
import javafx.scene.control.Label;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A tab of a {@link Form}: sections of fields that belong together, for a form with more of them than one page takes.
 * All tabs are one record with one <i>Save</i>.
 *
 * <pre>{@code
 * FormTab connection = form.addTab("Connection");
 * FormSection server = connection.addSection("Server", "Where the files are.");
 * }</pre>
 *
 * <p><b>Marks.</b> At the tab's title stands what is to do on it, so that a reader on another tab knows: the number of
 * fields with an error, or else a star while a required field is empty, or else the number of fields with a warning, or
 * else a dot while a record the application has is changed there. Only messages the reader has seen at the fields
 * count. The tooltip says it in words.
 *
 * <p><b>Order.</b> The tabs stand in the order of the code and stay. One none of whose fields
 * {@linkplain FormEntry#showWhen(java.util.function.BooleanSupplier) shows} says that there is nothing to fill in.
 *
 * <p><b>Places.</b> Each tab scrolls by itself. A reader who comes back to a tab finds it as they left it, with the
 * cursor in the same field.
 *
 * @since 1.1.0-RC3
 */
public final class FormTab {

    private final Form form;
    private final FormTabs tabs;
    private final String title;
    private final List<FormSection> sections = new ArrayList<>();
    private final FormScroll page = new FormScroll(this::landmarks);
    private final Label note = new Label();

    /**
     * Creates a tab without a section.
     *
     * @param form  the form it is a part of
     * @param tabs  the tabs of the form
     * @param title the title, empty for the one page of a form without tabs
     */
    FormTab(Form form, FormTabs tabs, String title) {
        this.form = form;
        this.tabs = tabs;
        this.title = title;
        note.getStyleClass().add("form-tab-note");
        note.textProperty().bind(form.getTexts().emptyTabTextProperty());
        page.add(note);
        updateShown();
    }

    /**
     * Returns the title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Adds a section without a text below the others.
     *
     * @param title the title, empty for none
     * @return the section, which takes the fields
     * @throws NullPointerException when the title is null
     */
    public FormSection addSection(String title) {
        return addSection(title, "");
    }

    /**
     * Adds a section below the others. Without a title and a text its fields take the whole width.
     *
     * @param title the title, empty for none
     * @param text  what the reader should know before filling in the fields, in Markdown, empty for none
     * @return the section, which takes the fields
     * @throws NullPointerException when the title or the text is null
     */
    public FormSection addSection(String title, String text) {
        FormSection section = new FormSection(form, this, Objects.requireNonNull(title, "title"),
                Objects.requireNonNull(text, "text"));
        sections.add(section);
        page.add(section.getPane());
        return section;
    }

    // --- For the form --------------------------------------------------------------------------------

    /** Returns what the sections scroll in. */
    FormScroll getPage() {
        return page;
    }

    /** Whether the reader has other tabs to choose from, so that a field is better named with its tab. */
    boolean isOneOfSeveral() {
        return tabs.areSeveral();
    }

    /** Returns the place among the tabs, from 0. */
    int getIndex() {
        return tabs.getTabs().indexOf(this);
    }

    /** Returns the entries of all sections, in the order of the screen. */
    List<FormEntry<?>> getEntries() {
        return sections.stream().<FormEntry<?>>flatMap(section -> section.getEntries().stream()).toList();
    }

    /**
     * Returns the field the reader goes to when one of this tab cannot be reached any more: the next one that can, or
     * else the nearest before it.
     *
     * @param gone the field, null for the first one of the tab that can be reached
     * @return the field, null where none can be reached
     */
    FormEntry<?> reachableAfter(FormEntry<?> gone) {
        List<FormEntry<?>> entries = getEntries();
        int place = entries.indexOf(gone);
        List<FormEntry<?>> inTurn = new ArrayList<>(entries.subList(place + 1, entries.size()));
        inTurn.addAll(entries.subList(0, Math.max(0, place)).reversed());
        return inTurn.stream().filter(FormEntry::isReachable).findFirst().orElse(null);
    }

    /** Says that there is nothing to fill in while no field shows. A page without tabs has nothing to be told from. */
    void updateShown() {
        boolean empty = !title.isEmpty() && getEntries().stream().noneMatch(FormEntry::isShown);
        note.setVisible(empty);
        note.setManaged(empty);
    }

    /** Follows the values of the fields and what is wrong with them. */
    void refresh() {
        sections.forEach(FormSection::refresh);
    }

    private List<Node> landmarks() {
        List<Node> landmarks = new ArrayList<>();
        sections.forEach(section -> landmarks.addAll(section.getPane().landmarks()));
        return landmarks;
    }
}
