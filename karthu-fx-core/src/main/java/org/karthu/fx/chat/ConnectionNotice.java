package org.karthu.fx.chat;

import javafx.beans.binding.Bindings;
import javafx.scene.control.Label;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The notice above the input while the model's {@linkplain ChatModel#connectionProperty() connection} is not there: the
 * state's text of {@link ChatTexts}, filled with the next try and the reason, behind the state's icon. It follows the
 * connection and the texts through bindings, which the model holds weakly, and takes no room while connected.
 */
final class ConnectionNotice extends Label {

    ConnectionNotice(ChatModel model) {
        ChatTexts texts = model.getTexts();
        getStyleClass().add("chat-notice");
        setWrapText(true);
        setMaxWidth(Double.MAX_VALUE);
        FontIcon icon = new FontIcon();
        icon.getStyleClass().add("chat-notice-icon");
        icon.iconCodeProperty().bind(Bindings.createObjectBinding(() -> icon(model.getConnection()),
                model.connectionProperty()));
        setGraphic(icon);
        textProperty().bind(Bindings.createStringBinding(() -> text(model.getConnection(), texts),
                ChatFormat.formatTextsAnd(texts, model.connectionProperty(), texts.reconnectingTextProperty(),
                        texts.notConnectedTextProperty(), texts.waitingForConfirmationTextProperty(),
                        texts.stoppedTextProperty())));
        visibleProperty().bind(Bindings.createBooleanBinding(() -> !model.getConnection().isConnected(),
                model.connectionProperty()));
        managedProperty().bind(visibleProperty());
    }

    /** What the notice says of a connection: its state's text, filled with the next try and the reason. */
    private static String text(ChatConnection connection, ChatTexts texts) {
        return switch (connection.getState()) {
            case CONNECTED -> "";
            case RECONNECTING -> ChatFormat.fill(texts.getReconnectingText(),
                    ChatFormat.time(texts, connection.getNextTry()),
                    connection.getReason()).strip();
            case NOT_CONNECTED -> texts.getNotConnectedText();
            case WAITING_FOR_CONFIRMATION -> texts.getWaitingForConfirmationText();
            case STOPPED -> ChatFormat.fill(texts.getStoppedText(), connection.getReason()).strip();
        };
    }

    /** The icon of a connection's state. */
    private static Ikon icon(ChatConnection connection) {
        return switch (connection.getState()) {
            case CONNECTED, NOT_CONNECTED -> BootstrapIcons.CLOUD_SLASH;
            case RECONNECTING -> BootstrapIcons.WIFI_OFF;
            case WAITING_FOR_CONFIRMATION -> BootstrapIcons.HOURGLASS_SPLIT;
            case STOPPED -> BootstrapIcons.SLASH_CIRCLE;
        };
    }
}
