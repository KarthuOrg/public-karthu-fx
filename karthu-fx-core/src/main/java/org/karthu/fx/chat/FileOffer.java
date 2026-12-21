package org.karthu.fx.chat;

import javafx.beans.property.StringProperty;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An action the chat view offers for a file, in the order a file's card shows them: <i>Cancel</i>, <i>Try again</i>,
 * <i>Open</i>, <i>Show in folder</i>, <i>Save</i> and the close button. A file's card, in the conversation and in the tab
 * <i>Files</i>, offers what {@link #offered} gives for the file's state, and a file's tile in a group's card what
 * {@link #offeredOnTile} gives, the same and <i>Try again</i> also for a cancelled upload, so that a file offers the
 * same wherever it shows, and a file of a group that the reader cancelled can still go. Each hands the file to the
 * view's handler of the moment, <i>Save</i> through the view's {@link FileSaving}, and shows only while the view has
 * that handler.
 */
enum FileOffer {

    /** <i>Cancel</i> a transfer that waits or moves, {@link ChatView#getOnCancel()}. */
    CANCEL(ChatFileAction.CANCEL, ChatView::getOnCancel),
    /**
     * <i>Try again</i> after a failed transfer, and on a tile after a cancelled upload, {@link ChatView#getOnRetry()},
     * off while the connection is not there.
     */
    RETRY(ChatFileAction.RETRY, ChatView::getOnRetry),
    /** <i>Open</i> a saved file, {@link ChatView#getOnOpenFile()}. */
    OPEN(ChatFileAction.OPEN, ChatView::getOnOpenFile),
    /** <i>Show in folder</i> a saved file, {@link ChatView#getOnShowInFolder()}. */
    SHOW_IN_FOLDER(ChatFileAction.SHOW_IN_FOLDER, ChatView::getOnShowInFolder),
    /** <i>Save</i> a file of a message while its save neither waits nor moves, through the view's saving. */
    SAVE(ChatFileAction.SAVE, view -> view.getOnSave() == null ? null : view.fileSaving()::save),
    /** The close button of an upload that was not sent, {@link ChatView#getOnDismiss()}. */
    DISMISS(null, ChatView::getOnDismiss);

    /** The public action whose icon and text the offer shows; null for the close button. */
    private final ChatFileAction action;
    /** The handler the offer hands the file to, null while the view has none. */
    private final Function<ChatView, Consumer<ChatFile>> handler;

    FileOffer(ChatFileAction action, Function<ChatView, Consumer<ChatFile>> handler) {
        this.action = action;
        this.handler = handler;
    }

    /**
     * What the view offers for a file in its state now, in the card's order, each while the view has its handler:
     * <i>Cancel</i> while its transfer waits or moves; <i>Try again</i> after it failed; for a file of a message
     * <i>Open</i> and <i>Show in folder</i> once it is saved or its save is done, unless a save failed, and <i>Save</i>
     * while its save neither waits nor moves; for an upload the close button once it was not sent, cancelled or failed.
     *
     * @param upload whether the file is an upload, which is not saved and closes once it was not sent
     */
    static List<FileOffer> offered(ChatView view, ChatFile file, boolean upload) {
        return offered(view, file, upload, false);
    }

    /**
     * What the view offers for a file on its tile in a group's card: what {@link #offered} gives, and <i>Try again</i>
     * also for an upload that was cancelled, which stays in the group in red until the host takes it out.
     *
     * @param upload whether the file is an upload, which is not saved and closes once it was not sent
     */
    static List<FileOffer> offeredOnTile(ChatView view, ChatFile file, boolean upload) {
        return offered(view, file, upload, true);
    }

    private static List<FileOffer> offered(ChatView view, ChatFile file, boolean upload, boolean retryCancelled) {
        ChatTransfer transfer = file.getTransfer();
        boolean underWay = TransferStates.underWay(transfer);
        boolean failed = TransferStates.failed(transfer);
        boolean canOpen = !upload && !underWay && !failed && TransferStates.saved(file);
        List<FileOffer> offers = new ArrayList<>();
        add(offers, CANCEL, underWay, view);
        add(offers, RETRY, failed || retryCancelled && upload && TransferStates.cancelled(transfer), view);
        add(offers, OPEN, canOpen, view);
        add(offers, SHOW_IN_FOLDER, canOpen, view);
        add(offers, SAVE, !upload && !underWay, view);
        add(offers, DISMISS, upload && TransferStates.notSent(transfer), view);
        return offers;
    }

    private static void add(List<FileOffer> offers, FileOffer offer, boolean applies, ChatView view) {
        if (applies && offer.handler.apply(view) != null) {
            offers.add(offer);
        }
    }

    /** Keeps a button of <i>Try again</i>, a file's or a group's, off while the connection is not there. */
    static void offWithoutConnection(Button button, ChatView view) {
        button.disableProperty().bind(view.getModel().connectedProperty().not());
    }

    /** Whether an entry of <i>Try again</i>, a file's or a group's, is off now: while the connection is not there. */
    static boolean offNow(ChatView view) {
        return !view.getModel().isConnected();
    }

    /** Hands the file to the offer's handler of the moment, if the view has one. */
    void run(ChatView view, ChatFile file) {
        Consumer<ChatFile> to = handler.apply(view);
        if (to != null && file != null) {
            to.accept(file);
        }
    }

    /** The offer's text, from the view's texts. */
    StringProperty text(ChatTexts texts) {
        return action == null ? texts.dismissUploadTextProperty() : action.textProperty(texts);
    }

    /**
     * Makes the offer's icon button: the icon button of its {@link ChatFileAction}, or the close button
     * {@code chat-file-dismiss}, which stays out of the tab order; <i>Try again</i> off while the connection is not
     * there. It takes the room it needs and none while it is hidden, and hands the file the supplier gives to the
     * handler.
     */
    Button button(ChatView view, Supplier<ChatFile> file) {
        Button button = new Button();
        if (action == null) {
            ChatFx.iconButton(button, "chat-file-dismiss", BootstrapIcons.X, text(view.texts()));
        } else {
            action.makeIconButton(button, view.texts());
        }
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.managedProperty().bind(button.visibleProperty());
        if (this == RETRY) {
            offWithoutConnection(button, view);
        }
        button.setOnAction(event -> run(view, file.get()));
        return button;
    }

    /**
     * A menu entry of the offer for a file, with the text of the moment, off as the offer's button would be, which
     * hands the file to the handler.
     */
    MenuItem entry(ChatView view, ChatFile file) {
        MenuItem entry = new MenuItem(text(view.texts()).get());
        entry.setDisable(this == RETRY && offNow(view));
        entry.setOnAction(event -> run(view, file));
        return entry;
    }
}
