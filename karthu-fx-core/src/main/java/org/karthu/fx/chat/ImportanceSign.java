package org.karthu.fx.chat;

import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The sign of an important message in its bubble ({@code chat-important}), a message's or a group's, below the content
 * and the chips of the reactions: the exclamation sign ({@code chat-important-icon}) and how many of the people asked
 * read it, <i>Important · Read by 2 of 4</i>; with one person asked <i>Important</i>, then <i>Important · Read</i>,
 * with nobody asked <i>Important</i> alone. Its tooltip names them, <i>Read by</i> and <i>Not yet</i>, each on a line
 * that is left out while it names nobody, the reader first as <i>You</i>, then the others in the order of the host's
 * list. Its accessible text is its text, its help the tooltip's, and the row of the message says both, for a reader
 * without a mouse ({@link #spokenProperty()}). The bar of the important messages and the list's rows show the same
 * exclamation sign ({@link #IKON}) without the rest.
 *
 * <p>The sign follows the people's names and the texts through weak listeners until it shows another importance; the
 * card gives it the importance anew when that changes, which changes the card's height.
 */
final class ImportanceSign extends Label {

    /** The exclamation sign that stands for what is important, wherever the chat shows it. */
    static final Ikon IKON = BootstrapIcons.EXCLAMATION_CIRCLE_FILL;

    private final ChatModel model;
    private final ChatTexts texts;
    private final Tooltip tooltip = ChatFx.wrappingTooltip();
    /** Watches the people's names and the texts the sign shows. */
    private final Watch watch = new Watch(this::fill);
    /** What a screen reader says of the sign at the message's row, null while the sign shows nothing. */
    private final ReadOnlyStringWrapper spoken = new ReadOnlyStringWrapper(this, "spoken");
    /** The importance the sign shows, null for none. */
    private ChatImportance importance;

    ImportanceSign(ChatView view) {
        this.model = view.getModel();
        this.texts = view.texts();
        getStyleClass().add("chat-important");
        setGraphic(icon("chat-important-icon"));
    }

    /** The exclamation sign with a style class of its place: here and in the bar of the important messages. */
    static FontIcon icon(String styleClass) {
        FontIcon icon = FontIcon.of(IKON);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    /** Shows an importance, or nothing for null. */
    void show(ChatImportance importance) {
        if (importance == this.importance) {
            return;
        }
        watch.clear();
        this.importance = importance;
        if (importance != null) {
            watch.values(texts.importantTextProperty(), texts.importantReadTextProperty(),
                    texts.importantReadByTextProperty(), texts.importantReadByNamesTextProperty(),
                    texts.importantNotYetNamesTextProperty(), texts.importantYouTextProperty(),
                    texts.accessibleSeparatorTextProperty());
            importance.asked().forEach(person -> watch.values(person.displayNameProperty()));
        }
        fill();
    }

    /** Whether the sign shows nothing: its message is not important. */
    boolean isEmpty() {
        return importance == null;
    }

    /**
     * What a screen reader says of the sign at the message's row: its text and the lines of its tooltip; null while the
     * sign shows nothing.
     */
    ReadOnlyStringProperty spokenProperty() {
        return spoken.getReadOnlyProperty();
    }

    private void fill() {
        String text = importance == null ? null : text();
        List<String> lines = importance == null ? List.of() : people();
        String people = lines.isEmpty() ? null : String.join("\n", lines);
        setText(text);
        setAccessibleText(text);
        tooltip.setText(people);
        setTooltip(people == null ? null : tooltip);
        setAccessibleHelp(people);
        List<String> parts = new ArrayList<>(lines);
        parts.addFirst(Objects.toString(text, ""));
        spoken.set(importance == null ? null
                : String.join(Objects.toString(texts.getAccessibleSeparatorText(), ""), parts));
    }

    /** What the sign says: a count with several people asked, whether the one read it, or that it is important. */
    private String text() {
        int asked = importance.asked().size();
        int read = importance.readBy().size();
        if (asked > 1) {
            return ChatFormat.fill(texts.getImportantReadByText(), read, asked);
        }
        return read == 1 ? texts.getImportantReadText() : texts.getImportantText();
    }

    /** Who read the message and who did not yet, a line each, without the line that names nobody. */
    private List<String> people() {
        List<String> lines = new ArrayList<>();
        List<ChatPerson> waiting = importance.asked().stream().filter(person -> !importance.isReadBy(person)).toList();
        if (!importance.readBy().isEmpty()) {
            lines.add(ChatFormat.fill(texts.getImportantReadByNamesText(), names(importance.readBy())));
        }
        if (!waiting.isEmpty()) {
            lines.add(ChatFormat.fill(texts.getImportantNotYetNamesText(), names(waiting)));
        }
        return lines;
    }

    /** The names of people, all of them: the reader first as <i>You</i>, then the others in their order. */
    private String names(List<ChatPerson> people) {
        return ChatFormat.joined(ChatFormat.names(model, people, texts.getImportantYouText()));
    }
}
