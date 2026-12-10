package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;

/**
 * Loads the older messages of the chat view's open room. It asks the host through the view's
 * {@link ChatView#onLoadOlderProperty() onLoadOlder} when the reader comes within a screen of the oldest loaded message
 * and the room {@linkplain ChatRoom#hasOlderProperty() has older ones}, once, and not again while the host's stage runs.
 * It makes the rows at the top of the list that tell how it goes: <i>Loading older messages ...</i>, <i>Could not load
 * older messages</i> with <i>Try again</i>, or <i>This is the start of the conversation</i>.
 *
 * <p>The view asks again only after something moved: the reader scrolled, pressed a key or a mouse button in the list,
 * or the room's messages changed, as when the host put a page of older ones in front. A host whose load brings nothing
 * new is not asked again and again while the reader stays where they are.
 */
final class OlderMessages {

    /** What the row at the top of the list shows. */
    enum Show {
        /** Nothing: the room has older messages, and none load. */
        NOTHING,
        /** <i>Loading older messages ...</i> while the host's stage runs. */
        LOADING,
        /** <i>Could not load older messages</i> and <i>Try again</i> after the stage failed. */
        FAILED,
        /** <i>This is the start of the conversation</i> when the room has nothing older. */
        START
    }

    private static final PseudoClass LOADING_STATE = PseudoClass.getPseudoClass("loading");
    private static final PseudoClass FAILED_STATE = PseudoClass.getPseudoClass("failed");
    private static final PseudoClass START_STATE = PseudoClass.getPseudoClass("start");

    private final ChatView view;
    private final ChatTexts texts;
    private final ReadOnlyObjectWrapper<Show> show = new ReadOnlyObjectWrapper<>(this, "show", Show.NOTHING);
    private final Watch watch = new Watch(this::hasOlderChanged);
    private ChatRoom room;
    /** The running load, completed once the view handled the host's answer; null while none runs. */
    private CompletableFuture<Void> running;
    private boolean failed;
    /** Whether the view may ask the host by itself: something moved since it last asked. */
    private boolean armed;

    OlderMessages(ChatView view) {
        this.view = view;
        this.texts = view.texts();
    }

    /** Starts over with another room, or none: nothing loads, nothing failed. */
    void open(ChatRoom room) {
        watch.clear();
        this.room = room;
        running = null;
        failed = false;
        armed = true;
        if (room != null) {
            watch.values(room.hasOlderProperty());
        }
        update();
    }

    /** Lets the view ask the host again by itself: something moved. */
    void arm() {
        armed = true;
    }

    /**
     * Asks the host for older messages when the list, as it lies now, shows a part within a screen of the oldest
     * loaded message, the room has older ones, the view may ask by itself, and no load runs or failed. It asks after
     * the layout that called it, not in it, since the host may change the room at once.
     */
    void check(VirtualFlow<?> flow) {
        if (armed && running == null && !failed && room != null && room.hasOlder() && view.getOnLoadOlder() != null
                && nearTheTop(flow)) {
            armed = false;
            ChatRoom asked = room;
            Platform.runLater(() -> {
                if (room == asked) {
                    load();
                }
            });
        }
    }

    /**
     * Asks the host for older messages now, unless a load runs, which it then returns. The stage it returns completes
     * on the JavaFX thread once the view handled the host's answer, exceptionally when the host's stage failed.
     *
     * @return the stage of the running load; null when nothing can load: no room is open, the room has nothing older,
     * or the view has no handler
     */
    CompletionStage<Void> load() {
        if (running != null) {
            return running;
        }
        Function<ChatRoom, CompletionStage<?>> handler = view.getOnLoadOlder();
        if (room == null || !room.hasOlder() || handler == null) {
            return null;
        }
        CompletableFuture<Void> load = new CompletableFuture<>();
        running = load;
        failed = false;
        armed = false;
        update();
        CompletionStage<?> stage;
        try {
            stage = handler.apply(room);
        } catch (RuntimeException failure) {
            stage = CompletableFuture.failedStage(failure);
        }
        if (stage == null) {
            stage = CompletableFuture.failedStage(new NullPointerException("onLoadOlder returned no stage"));
        }
        stage.whenComplete((result, failure) -> ChatFx.onFxThread(() -> end(load, failure)));
        return load;
    }

    /** Ends a load: unless another room opened meanwhile, the row shows the outcome and the view looks again. */
    private void end(CompletableFuture<Void> load, Throwable failure) {
        if (running == load) {
            running = null;
            failed = failure != null;
            update();
            view.requestLayout();
        }
        if (failure == null) {
            load.complete(null);
        } else {
            load.completeExceptionally(failure);
        }
    }

    /** The room has older messages now, or no longer: the row says so, and the view looks again. */
    private void hasOlderChanged() {
        update();
        view.requestLayout();
    }

    private void update() {
        show.set(running != null ? Show.LOADING
                : failed ? Show.FAILED
                : room != null && !room.hasOlder() ? Show.START
                : Show.NOTHING);
    }

    /**
     * Whether the list shows a part within a screen of its top: always while the room has no messages, never before the
     * list laid out its cards. The distance to the top is the first card's part above the list and the heights of the
     * cards above it. Every card is at least as high as its avatar, so when that many of the smallest cards already
     * reach further than a screen, the list is far from its top; else it measures the cards above, from the nearest
     * on, as it measures its own, until they reach a screen. The lines of the history between the messages are lower
     * than a card and do not count among them.
     */
    private boolean nearTheTop(VirtualFlow<?> flow) {
        if (room.getMessages().isEmpty()) {
            return true;
        }
        IndexedCell<?> first = flow.getFirstVisibleCell();
        double screen = flow.getHeight();
        if (first == null || first.getIndex() < 0 || screen <= 0) {
            return false;
        }
        double above = -flow.sceneToLocal(first.localToScene(0, 0)).getY();
        if (above + cardsBefore(first.getIndex()) * BubbleCard.AVATAR_SIZE >= screen) {
            return false;
        }
        for (int index = first.getIndex() - 1; index >= 0 && above < screen; index--) {
            above += flow.getCell(index).getHeight();
        }
        return above < screen;
    }

    /** How many of the list's rows before an index are cards, not the lines of the history, which are lower. */
    private int cardsBefore(int index) {
        List<ConversationRow> rows = view.rows();
        int cards = 0;
        for (int i = 0; i < index && i < rows.size(); i++) {
            if (!(rows.get(i) instanceof ConversationRow.Line)) {
                cards++;
            }
        }
        return cards;
    }

    /** A new row for the top of the list, showing what the view shows there now and later. */
    HBox row() {
        return new Row();
    }

    /** The row at the top of the list: a text and, after a failure, the button <i>Try again</i>. */
    private final class Row extends HBox {

        private final Label text = new Label();
        private final Button retry = new Button();
        private final InvalidationListener showListener = observable -> showState();

        Row() {
            getStyleClass().add("chat-older");
            setAlignment(Pos.CENTER);
            text.getStyleClass().add("chat-older-text");
            retry.getStyleClass().add("chat-older-retry");
            retry.textProperty().bind(texts.tryAgainTextProperty());
            retry.setOnAction(event -> load());
            retry.managedProperty().bind(retry.visibleProperty());
            managedProperty().bind(visibleProperty());
            getChildren().addAll(text, retry);
            show.getReadOnlyProperty().addListener(new WeakInvalidationListener(showListener));
            showState();
        }

        private void showState() {
            Show now = show.get();
            setVisible(now != Show.NOTHING);
            retry.setVisible(now == Show.FAILED);
            text.textProperty().bind(switch (now) {
                case NOTHING, LOADING -> texts.loadingOlderTextProperty();
                case FAILED -> texts.loadOlderFailedTextProperty();
                case START -> texts.conversationStartTextProperty();
            });
            pseudoClassStateChanged(LOADING_STATE, now == Show.LOADING);
            pseudoClassStateChanged(FAILED_STATE, now == Show.FAILED);
            pseudoClassStateChanged(START_STATE, now == Show.START);
        }
    }
}
