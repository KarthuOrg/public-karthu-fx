package org.karthu.fx.chat;

import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The cards of the files the reader sends into the open room, its {@linkplain ChatRoom#getUploads() uploads}, after
 * the messages: one {@link UploadCard} per upload, in the room's order. It takes no room while the room has none, and
 * scrolls when they need more than the room the view gives it.
 *
 * <p>It follows the room's list of uploads through a weak listener and keeps the card of an upload while the upload
 * stays in the list; a card whose upload leaves lets go of it.
 */
final class UploadList extends ScrollPane {

    private final ChatView view;
    private final VBox cards = new VBox();
    private final ListChangeListener<ChatFile> uploadsListener = change -> showUploads();
    private final WeakListChangeListener<ChatFile> weakUploadsListener = new WeakListChangeListener<>(uploadsListener);
    /** The cards shown, by their uploads. */
    private Map<ChatFile, UploadCard> shown = new IdentityHashMap<>();
    /** The uploads of the room shown; null while no room is open. */
    private ObservableList<ChatFile> uploads;

    UploadList(ChatView view) {
        this.view = view;
        getStyleClass().add("chat-uploads");
        cards.getStyleClass().add("chat-upload-cards");
        setContent(cards);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
        setFocusTraversable(false);
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    /** Shows the uploads of another room, or none. */
    void show(ChatRoom room) {
        if (uploads != null) {
            uploads.removeListener(weakUploadsListener);
        }
        uploads = room == null ? null : room.getUploads();
        if (uploads != null) {
            uploads.addListener(weakUploadsListener);
        }
        showUploads();
    }

    /** Shows a card per upload, the card it had kept, and lets the cards of the uploads gone go. */
    private void showUploads() {
        List<ChatFile> files = uploads == null ? List.of() : List.copyOf(uploads);
        Map<ChatFile, UploadCard> kept = new IdentityHashMap<>();
        List<UploadCard> children = new ArrayList<>();
        for (ChatFile file : files) {
            UploadCard card = shown.remove(file);
            if (card == null) {
                card = new UploadCard(view, file);
            }
            kept.put(file, card);
            children.add(card);
        }
        shown.values().forEach(UploadCard::release);
        shown = kept;
        cards.getChildren().setAll(children);
        setVisible(!children.isEmpty());
    }
}
