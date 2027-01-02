package org.karthu.fx.form;

import java.util.ArrayList;
import java.util.List;

/**
 * The messages under one field. It decides which of them the reader sees: what is wrong only once the reader left the
 * field after a change or asked to save, and only one kind at a time, the errors before the warnings before the value
 * of its variable before everything else that is no fault.
 */
final class EntryMessages {

    private final FormField row;
    private final InputKind kind;
    /** What is wrong with what the field holds, whether the reader sees it or not: errors, or else warnings. */
    private List<FieldMessage> faults = List.of();
    /** Whether the reader sees that at once, as what is no mistake of theirs. */
    private boolean atOnce;
    /** What there is to say about the value the field takes from a variable, null for nothing. */
    private String now;
    /** What the application answered about what the field holds, null for nothing. */
    private FieldMessage answer;
    /** Whether the reader was told what is wrong, by leaving the field or by asking for it. */
    private boolean revealed;
    /** Whether they asked for it, by what needs the field to be right, since the record was opened or saved. */
    private boolean asked;
    /** Whether the reader changed the field since its faults were last held back. */
    private boolean edited;
    /** What the application did to the field, null for nothing. */
    private String note;

    /**
     * Creates the messages of a field.
     *
     * @param row  the row that shows them
     * @param kind the kind of its input, for what that says by itself
     */
    EntryMessages(FormField row, InputKind kind) {
        this.row = row;
        this.kind = kind;
        row.leaveInputMessagesToForm();
    }

    // --- What happened -------------------------------------------------------------------------------

    /** What the field holds changed, by the reader or by the application. */
    void changed(boolean byReader) {
        note = null;
        answer = null;
        edited |= byReader;
    }

    /**
     * The field takes its value from another variable, or from none any more. Who chose one is done with the field, and
     * sees at once what is unusual about it. Who took it away is in a field they have yet to fill in, unless they asked
     * what is wrong: then the field says so as long as the list above the buttons does.
     */
    void variableChanged(boolean byReader, boolean bound) {
        changed(byReader);
        if (byReader) {
            revealed = bound || asked;
        }
    }

    /**
     * The reader went on to another control.
     *
     * @return whether that shows them more than before
     */
    boolean left() {
        return edited && reveal();
    }

    /** The reader wants to save, or something else that needs the field to be right. */
    void ask() {
        asked = true;
        reveal();
    }

    /**
     * The reader sees what is wrong from now on.
     *
     * @return whether that shows them more than before
     */
    boolean reveal() {
        boolean more = !revealed;
        revealed = true;
        return more;
    }

    /**
     * The application stored what the field holds. The reader who empties it to type something else is as far from
     * done as in a field they come into first, so its faults are held back again. One that it has now goes on showing.
     */
    void stored() {
        asked = false;
        if (faults.isEmpty()) {
            given();
        }
    }

    /** The application gave the field its value: what is wrong with it is held back until the reader is at it. */
    void given() {
        revealed = false;
        asked = false;
        edited = false;
    }

    /** Another record shows: nothing is left of what happened to the one before. */
    void forget() {
        revealed = false;
        asked = false;
        edited = false;
        note = null;
        answer = null;
    }

    /**
     * The application answered that something is wrong with what the field holds, which the reader sees at once.
     *
     * @param message what is wrong, in words that follow the label
     */
    void setAnswer(String message) {
        answer = FieldMessage.error(message);
        revealed = true;
    }

    /** What the application answered is no longer of use, as when it is asked again. */
    void forgetAnswer() {
        answer = null;
    }

    void setNote(String text) {
        note = text == null || text.isBlank() ? null : text;
        show();
    }

    /**
     * Takes what is wrong now, and shows it if the reader may see it.
     *
     * @param judged what is wrong by the rules
     * @param atOnce whether the reader sees it whatever they did, as what is no mistake of theirs
     * @param now    what there is to say about the value the field takes from a variable, null for nothing
     */
    void setFaults(List<FieldMessage> judged, boolean atOnce, String now) {
        faults = answer == null ? judged : withAnswer(judged);
        this.atOnce = atOnce;
        this.now = now;
        show();
    }

    /** What the application answered is an error beside those of the rules, and hides a warning as they do. */
    private List<FieldMessage> withAnswer(List<FieldMessage> judged) {
        List<FieldMessage> errors = new ArrayList<>();
        judged.stream().filter(fault -> fault.severity() == MessageSeverity.ERROR).forEach(errors::add);
        errors.add(answer);
        return errors;
    }

    // --- What there is -------------------------------------------------------------------------------

    /** Whether there is an error, seen or not. */
    boolean hasError() {
        return has(MessageSeverity.ERROR);
    }

    /** Whether the reader sees messages of a severity that are faults. */
    boolean shows(MessageSeverity severity) {
        return isSeen() && has(severity);
    }

    /** Whether the reader sees what is wrong. */
    private boolean isSeen() {
        return revealed || atOnce;
    }

    private boolean has(MessageSeverity severity) {
        return faults.stream().anyMatch(fault -> fault.severity() == severity);
    }

    /** The first thing that is wrong, in words that follow the label; empty for nothing. */
    String firstFault() {
        return faults.isEmpty() ? "" : faults.getFirst().text();
    }

    private void show() {
        List<FieldMessage> shown = new ArrayList<>();
        if (isSeen() && !faults.isEmpty()) {
            shown.addAll(faults);
        } else if (now != null) {
            shown.add(FieldMessage.info(now));
        } else {
            kind.texts(MessageSeverity.INFO).forEach(text -> shown.add(FieldMessage.info(text)));
            if (note != null) {
                shown.add(FieldMessage.info(note));
            }
        }
        // The same messages stay the same nodes, with what the reader selected in them.
        if (!row.getMessages().equals(shown)) {
            row.getMessages().setAll(shown);
        }
    }
}
