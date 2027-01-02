package org.karthu.fx.form;

import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What a form says above its buttons: the list of the fields that keep the record from being saved, each a link to its
 * field, or a text about the whole, which may come with such fields. It decides which fields stand in it, and in which
 * order: a field that is right by now keeps its place, with a tick, so that the reader sees how far they got, and one
 * that gets an error meanwhile joins at the end, in a form with tabs at the end of its tab's.
 */
final class FormProblems {

    /** A field of the list, with what shows it while it is wrong and once it is right. */
    private final class Problem {

        private final FormEntry<?> entry;
        private final Hyperlink link = new Hyperlink();
        private final Tooltip fault = new Tooltip();
        private final Label solved = new Label();

        private Problem(FormEntry<?> entry) {
            this.entry = entry;
            link.getStyleClass().add("form-notice-link");
            link.textProperty().bind(entry.getRow().labelProperty());
            link.setTooltip(fault);
            link.setOnAction(event -> {
                // A link the reader followed leads to the same place as before.
                link.setVisited(false);
                goTo.accept(entry);
            });
            solved.getStyleClass().add("form-notice-solved");
            solved.textProperty().bind(entry.getRow().labelProperty());
            solved.setGraphic(new FontIcon(BootstrapIcons.CHECK));
        }

        private Labeled node() {
            if (!entry.getMessages().hasError()) {
                return solved;
            }
            fault.setText(entry.getLabel() + " " + entry.getMessages().firstFault());
            return link;
        }
    }

    private final FormTexts texts;
    private final FormCheck check;
    private final FormNotice notice;
    private final Consumer<FormEntry<?>> goTo;
    /** The fields of the list in their places, empty while there is none. */
    private final List<Problem> problems = new ArrayList<>();
    /** The titles of the tabs in the list, each the same label as long as it stands there, as the fields are. */
    private final Map<FormTab, Label> tabNames = new IdentityHashMap<>();
    /** What stands before the fields, asked again as the texts change; null while nothing shows. */
    private Supplier<String> words;
    /** What a text about the whole is, null for a list: that is an error until the last of its fields is right. */
    private FormNotice.Kind kind;
    /** Which fields join once they get an error. */
    private Predicate<FormEntry<?>> joining;

    /**
     * Creates an empty list, which does not show.
     *
     * @param texts  the form's texts
     * @param check  what is wrong with the fields
     * @param notice shows the list
     * @param goTo   takes the reader to a field
     */
    FormProblems(FormTexts texts, FormCheck check, FormNotice notice, Consumer<FormEntry<?>> goTo) {
        this.texts = texts;
        this.check = check;
        this.notice = notice;
        this.goTo = goTo;
        notice.setOnClose(this::forget);
    }

    /**
     * Lists fields that are wrong.
     *
     * @param words   what stands before them
     * @param wrong   the fields
     * @param joining which fields join the list once they get an error
     */
    void list(Supplier<String> words, List<FormEntry<?>> wrong, Predicate<FormEntry<?>> joining) {
        begin(null, words, wrong, joining);
    }

    /**
     * Says something about the whole record. It stays until it is closed or something else is said: only whoever said
     * it knows when it no longer holds.
     *
     * @param kind  what it is about
     * @param words what there is to say
     * @param about the fields it is also about
     */
    void say(FormNotice.Kind kind, Supplier<String> words, List<FormEntry<?>> about) {
        begin(kind, words, about, entry -> false);
    }

    private void begin(FormNotice.Kind kind, Supplier<String> words, List<FormEntry<?>> about,
                       Predicate<FormEntry<?>> joining) {
        this.kind = kind;
        this.words = words;
        this.joining = joining;
        problems.clear();
        about.forEach(entry -> problems.add(new Problem(entry)));
        show();
    }

    /** Takes away what was said. */
    void forget() {
        words = null;
        problems.clear();
        notice.hide();
    }

    /** Follows the fields after a change. Without a list nothing shows. */
    void refresh() {
        if (words == null) {
            return;
        }
        problems.removeIf(problem -> !problem.entry.isShown());
        for (FormEntry<?> entry : check.wrong(joining)) {
            if (entry.getMessages().shows(MessageSeverity.ERROR) && !isListed(entry)) {
                problems.add(new Problem(entry));
            }
        }
        show();
    }

    private boolean isListed(FormEntry<?> entry) {
        return problems.stream().anyMatch(problem -> problem.entry == entry);
    }

    private void show() {
        if (kind == null && problems.isEmpty()) {
            forget();
            return;
        }
        boolean solved = kind == null
                && problems.stream().noneMatch(problem -> problem.entry.getMessages().hasError());
        FormNotice.Kind unsolved = kind == null ? FormNotice.Kind.ERROR : kind;
        notice.show(solved ? FormNotice.Kind.SUCCESS : unsolved,
                solved ? FormTexts.filled(texts.getAllRightText()) : words.get(), parts());
    }

    /** The fields in their places, where the form has several tabs those of each after its title. */
    private List<Labeled> parts() {
        List<Labeled> parts = new ArrayList<>();
        FormTab named = null;
        for (Problem problem : problems.stream().sorted(Comparator.comparing(each -> each.entry, FormTabs.BY_TAB))
                .toList()) {
            FormTab tab = problem.entry.getTab();
            if (tab.isOneOfSeveral() && tab != named) {
                named = tab;
                parts.add(tabNames.computeIfAbsent(tab, FormProblems::nameOf));
            }
            parts.add(problem.node());
        }
        return parts;
    }

    private static Label nameOf(FormTab tab) {
        Label name = new Label(tab.getTitle() + ":");
        name.getStyleClass().add("form-notice-tab");
        return name;
    }
}
