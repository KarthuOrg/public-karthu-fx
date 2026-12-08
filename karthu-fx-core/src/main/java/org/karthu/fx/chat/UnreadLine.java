package org.karthu.fx.chat;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * The line <i>New messages</i> above the first message the reader had not read when the room opened: a rule across the
 * list with the text in its middle.
 */
final class UnreadLine extends HBox {

    UnreadLine(ChatTexts texts) {
        getStyleClass().add("chat-unread-line");
        setAlignment(Pos.CENTER);
        Label text = new Label();
        text.getStyleClass().add("chat-unread-text");
        text.setMinWidth(USE_PREF_SIZE);
        text.textProperty().bind(texts.newMessagesTextProperty());
        getChildren().addAll(rule(), text, rule());
    }

    private static Region rule() {
        Region rule = new Region();
        rule.getStyleClass().add("chat-unread-rule");
        HBox.setHgrow(rule, Priority.ALWAYS);
        return rule;
    }
}
