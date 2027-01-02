package org.karthu.fx.form;

import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The list of the fields that keep the record from being saved, each a link to its field. It decides which fields stand
 * in it, and in which order: a field that is right by now keeps its place, with a tick, so that the reader sees how far
 * they got, and one that gets an error meanwhile joins at the end.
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
    }

    /** Lists the fields that are wrong now. */
    void list() {
        problems.clear();
        check.wrong().forEach(entry -> problems.add(new Problem(entry)));
        show();
    }

    /** Takes the list away. */
    void forget() {
        problems.clear();
        notice.hide();
    }

    /** Follows the fields after a change. Without a list nothing shows. */
    void refresh() {
        if (problems.isEmpty()) {
            return;
        }
        problems.removeIf(problem -> !problem.entry.isShown());
        for (FormEntry<?> entry : check.wrong()) {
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
        if (problems.isEmpty()) {
            notice.hide();
            return;
        }
        boolean solved = problems.stream().noneMatch(problem -> problem.entry.getMessages().hasError());
        notice.show(solved ? FormNotice.Kind.SUCCESS : FormNotice.Kind.ERROR,
                FormTexts.filled(solved ? texts.getAllRightText() : texts.getPleaseCheckText()),
                problems.stream().map(Problem::node).toList());
    }
}
