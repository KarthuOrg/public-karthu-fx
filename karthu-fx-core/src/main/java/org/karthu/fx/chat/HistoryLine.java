package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Objects;

/**
 * A line of a room's history in the chat view's list: its text and its time, centred, without an avatar or an author,
 * as the reader's and the others' messages around it have, and the line's note as the tooltip of both and a screen
 * reader's help. A cell keeps one and gives it the next line as the list reuses the cell. It follows the line's text,
 * its note and the texts of the time's patterns through weak listeners, so the model never holds on to it, and has no
 * context menu.
 */
final class HistoryLine extends HBox {

    /** The widest a tooltip of a sentence or two gets before it wraps. */
    private static final double TOOLTIP_WIDTH = 380;

    private final ChatTexts texts;
    private final Label text = new Label();
    private final Label time = new Label();
    private final Tooltip noteTooltip = new Tooltip();
    private final Watch watch = new Watch(this::fill);
    private ChatLine line;

    HistoryLine(ChatTexts texts) {
        this.texts = texts;
        getStyleClass().add("chat-line");
        setAlignment(Pos.CENTER);
        text.getStyleClass().add("chat-line-text");
        text.setWrapText(true);
        time.getStyleClass().add("chat-line-time");
        time.setMinWidth(USE_PREF_SIZE);
        noteTooltip.setWrapText(true);
        noteTooltip.setMaxWidth(TOOLTIP_WIDTH);
        getChildren().addAll(text, time);
    }

    /** Shows a line, or nothing for null. */
    void show(ChatLine line) {
        watch.clear();
        this.line = line;
        if (line != null) {
            watch.values(line.textProperty(), line.noteProperty());
            watch.values(ChatFormat.formatTexts(texts));
            watch.values(texts.accessibleSeparatorTextProperty());
        }
        fill();
    }

    /**
     * Shows the line's text and time, and says both to a screen reader; its note, unless it is blank, as the tooltip of
     * both and the screen reader's help.
     */
    private void fill() {
        showNote(line == null ? null : line.getNote());
        if (line == null) {
            text.setText(null);
            time.setText(null);
            setAccessibleText(null);
            return;
        }
        text.setText(line.getText());
        time.setText(ChatFormat.time(texts, line.getTime()));
        setAccessibleText(String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""),
                List.of(Objects.toString(line.getText(), ""), time.getText())));
    }

    /** Shows a note as the tooltip of the text and the time and as the help, or none for a blank note or null. */
    private void showNote(String note) {
        boolean noted = note != null && !note.isBlank();
        noteTooltip.setText(noted ? note : null);
        Tooltip tooltip = noted ? noteTooltip : null;
        text.setTooltip(tooltip);
        time.setTooltip(tooltip);
        setAccessibleHelp(noted ? note : null);
    }
}
