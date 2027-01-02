package org.karthu.fx.form;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.List;

/**
 * A tab as it stands in the strip: its title and one mark for what is to do on it. It decides which mark is the most
 * urgent and what it is in words, and keeps the mark's place free, so that no tab moves as it comes and goes.
 */
final class FormTabHeader extends Tab {

    private static final PseudoClass ERROR_PSEUDO_CLASS = PseudoClass.getPseudoClass("error");
    private static final PseudoClass MISSING_PSEUDO_CLASS = PseudoClass.getPseudoClass("missing");
    private static final PseudoClass WARNING_PSEUDO_CLASS = PseudoClass.getPseudoClass("warning");
    private static final String STAR = "*";
    private static final String DOT = "\u2022";
    /** The least room of a mark; a font whose two digits are wider gets theirs. */
    private static final double MARK_WIDTH = 20;
    private static final String TWO_DIGITS = "88";
    private static final double MARK_GAP = 3;

    private final FormTab tab;
    private final Label mark = new Label();
    private final Tooltip tooltip = new Tooltip();

    /**
     * Creates the header of a tab, without a mark.
     *
     * @param tab the tab
     */
    FormTabHeader(FormTab tab) {
        this.tab = tab;
        setClosable(false);
        Label title = new Label(tab.getTitle());
        title.getStyleClass().add("form-tab-title");
        mark.getStyleClass().add("form-tab-mark");
        StackPane place = placeOf(mark);
        HBox line = new HBox(MARK_GAP, new StackPane(roomOf(title), title), place);
        line.setAlignment(Pos.CENTER);
        // The strip shows this line alone. The tab's own text is what a screen reader says and what stands in the menu
        // of the tabs that find no room, where the mark is in words.
        setGraphic(line);
        show("", null, "");
    }

    /** The room the title takes once its tab is in front, where it is bold: the tabs after it stay where they are. */
    private static Label roomOf(Label title) {
        Label room = new Label(title.getText());
        room.getStyleClass().add("form-tab-room");
        room.setVisible(false);
        return room;
    }

    /** The place of the mark: as wide as a number of two digits, whatever the mark shows. */
    private static StackPane placeOf(Label mark) {
        Label room = new Label(TWO_DIGITS);
        room.getStyleClass().add("form-tab-mark-room");
        room.setVisible(false);
        StackPane place = new StackPane(room, mark) {
            @Override
            protected double computePrefWidth(double height) {
                return Math.max(MARK_WIDTH, snapSizeX(room.prefWidth(-1)));
            }
        };
        place.setMinWidth(Region.USE_PREF_SIZE);
        place.setMaxWidth(Region.USE_PREF_SIZE);
        return place;
    }

    FormTab getTab() {
        return tab;
    }

    /**
     * Shows what is to do on the tab.
     *
     * @param state  where the record stands
     * @param toSave whether the reader saves what they changed, or else a change is nothing to do
     * @param texts  the form's texts
     */
    void refresh(FormRecord.State state, boolean toSave, FormTexts texts) {
        List<FormEntry<?>> entries = tab.getEntries();
        int errors = FormCheck.count(entries, MessageSeverity.ERROR);
        int warnings = FormCheck.count(entries, MessageSeverity.WARNING);
        if (errors > 0) {
            show(String.valueOf(errors), ERROR_PSEUDO_CLASS, texts.countOfErrors(errors));
        } else if (entries.stream().anyMatch(FormEntry::isMissing)) {
            show(STAR, MISSING_PSEUDO_CLASS, texts.getRequiredEmptyText());
        } else if (warnings > 0) {
            show(String.valueOf(warnings), WARNING_PSEUDO_CLASS, texts.countOfWarnings(warnings));
        } else if (toSave && state.stored() && state.changed().stream().anyMatch(entry -> entry.getTab() == tab)) {
            show(DOT, null, texts.getTabChangedText());
        } else {
            show("", null, "");
        }
    }

    private void show(String sign, PseudoClass kind, String words) {
        mark.setText(sign);
        for (PseudoClass each : List.of(ERROR_PSEUDO_CLASS, MISSING_PSEUDO_CLASS, WARNING_PSEUDO_CLASS)) {
            mark.pseudoClassStateChanged(each, each == kind);
        }
        boolean told = words != null && !words.isEmpty();
        setText(told ? tab.getTitle() + ", " + words : tab.getTitle());
        tooltip.setText(words);
        setTooltip(told ? tooltip : null);
    }
}
