package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.karthu.fx.form.SearchInput;
import org.karthu.fx.form.search.PhraseQuery;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletionStage;

/**
 * The search in the chat view's conversation: a bar above the list of messages with the search field, opened by the
 * view's command and closed by Escape or its close button.
 *
 * <p>It searches the loaded messages' texts as their cards show them, without the Markdown's marks
 * ({@link SearchTexts}), and the names of their files, by the rule of a Markdown view's search: the search as one
 * piece, case and accents ignored. A deleted message and one the device cannot read have nothing to find. The hits
 * are numbered from the newest: the last match of the newest message first, as a conversation is read from the
 * bottom; in a message its text's matches from the last, then its file name's. Enter goes to the next older hit,
 * Shift+Enter to the next newer one, and the counter says where the reader is, <i>3 of 12</i>. The card of the
 * current hit marks it, in its text with its Markdown view's search, in its file's name with the pseudo-class
 * {@code :search-current}; no other card marks anything. The hits follow the room's messages: older ones the host
 * puts in front add theirs at the end, a deleted message takes its own away.
 *
 * <p><b>Older messages.</b> At the oldest loaded hit, and when the loaded messages hold none, while the room has older
 * messages and the view a handler to load them, the button <i>Search older messages</i> (and Enter) searches on: it
 * loads older messages page by page through the view's {@link OlderMessages}, which keeps the message in view in
 * place, until a page brings a hit, which becomes the current one, or the room has nothing older. <i>Stop</i> ends it
 * at any time; a page that fails to load ends it too, and the line beside the field says so.
 */
final class ConversationSearch {

    /** On a file's name while it holds the current hit. */
    static final PseudoClass SEARCH_CURRENT = PseudoClass.getPseudoClass("search-current");
    private static final PseudoClass NO_MATCH = PseudoClass.getPseudoClass("no-match");
    /** The widest the search field gets: a search is a few words. */
    private static final double FIELD_WIDTH = 420;

    /**
     * A hit: a match in a message's text, or in the name of its file, by its number among the matches there, from 0
     * in the order of the text.
     */
    record Hit(ChatMessage message, boolean inName, int match) {
    }

    /** A message's texts as last read, with the Markdown they were read from. */
    private record Texts(String markdown, List<String> texts) {
    }

    /** What the line beside the field says after a search through older messages ended by itself. */
    private enum Outcome {
        /** Nothing: no such search ended, or it found a hit or was stopped. */
        NONE,
        /** <i>Could not load older messages</i>: a page failed to load. */
        FAILED,
        /** <i>Searched to the start of the conversation</i>: no older message brought a hit. */
        START
    }

    private final ChatView view;
    private final ChatTexts texts;
    private final Field field;
    private final Label status = new Label();
    private final Button searchOlder = new Button();
    private final Button stop = new Button();
    private final Button close = new Button();
    private final HBox bar = new HBox();
    /** The hits in the loaded messages, the newest first. */
    private final List<Hit> hits = new ArrayList<>();
    /** The messages' texts as last read: the Markdown is parsed again only when it changed. */
    private final Map<ChatMessage, Texts> textsRead = new WeakHashMap<>();
    /** Watches the room's messages and what of them the hits depend on, while there is a search. */
    private final Watch messagesWatch = new Watch(this::messagesChanged);
    /** Watches what decides whether older messages can be searched, and the texts of the counter. */
    private final Watch stateWatch = new Watch(this::showState);
    private PhraseQuery query = PhraseQuery.of(null);
    private ChatRoom room;
    /** The hit the reader is at; null while there is none. */
    private Hit current;
    /**
     * The search through older messages that runs, page by page, a token of its own: a page's answer that comes after
     * its search ended, or another began, finds another token and does nothing. Null while none runs.
     */
    private Object olderSearch;
    /** The number of the oldest loaded message when the search through older messages started. */
    private long searchedFrom;
    private Outcome outcome = Outcome.NONE;

    ConversationSearch(ChatView view) {
        this.view = view;
        this.texts = view.getModel().getTexts();
        field = new Field();
        field.promptTextProperty().bind(texts.searchPromptTextProperty());
        field.clearTextProperty().bind(texts.clearSearchTextProperty());
        field.setMaxWidth(FIELD_WIDTH);
        field.textProperty().addListener((observable, before, now) -> searchAgain());
        HBox.setHgrow(field, Priority.ALWAYS);
        status.getStyleClass().add("chat-search-status");
        status.managedProperty().bind(status.visibleProperty());
        button(searchOlder, "chat-search-older", texts.searchOlderTextProperty());
        searchOlder.setOnAction(event -> startSearchingOlder());
        button(stop, "chat-search-stop", texts.stopSearchTextProperty());
        stop.setOnAction(event -> endSearchingOlder(Outcome.NONE));
        iconButton(close, "chat-search-close", BootstrapIcons.X, texts.closeSearchTextProperty());
        close.setOnAction(event -> close());
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        bar.getStyleClass().add("chat-search");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getChildren().addAll(field, status, searchOlder, stop, space, close);
        bar.managedProperty().bind(bar.visibleProperty());
        bar.setVisible(false);
        // A filter, ahead of the field's own Escape, which only empties the field, and its own Enter.
        bar.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        watchState();
        showState();
    }

    /** The bar above the list of messages, shown while the search is open. */
    HBox bar() {
        return bar;
    }

    /** Another room opens, or none: the search of the room before closes. */
    void show(ChatRoom room) {
        close();
        this.room = room;
        watchState();
        showState();
    }

    /** Opens the search, or goes back into its field, with the field's text selected so that typing replaces it. */
    void open() {
        if (room == null) {
            return;
        }
        bar.setVisible(true);
        field.requestFocus();
        field.getTextField().selectAll();
    }

    /** Closes the search: the bar goes with the marks, and the focus goes to the input. */
    void close() {
        if (!bar.isVisible()) {
            return;
        }
        boolean focusInside = bar.getScene() != null && isInBar(bar.getScene().getFocusOwner());
        field.setText("");
        bar.setVisible(false);
        if (focusInside) {
            view.focusInput();
        }
    }

    // --- What the cards mark -----------------------------------------------------------------------------------------

    /** The search's text, as the cards' Markdown views take it. */
    String searchText() {
        return field.getText();
    }

    /**
     * The number of the current hit among the matches in a message's text, from 0 in the order of the text, which the
     * message's card marks; -1 when the current hit is not in its text.
     */
    int textMatch(ChatMessage message) {
        return current != null && current.message() == message && !current.inName() ? current.match() : -1;
    }

    /** Whether the current hit is in the name of a message's file, which the card then marks. */
    boolean marksName(ChatMessage message) {
        return current != null && current.message() == message && current.inName();
    }

    // --- Hits --------------------------------------------------------------------------------------------------------

    /** The text changed: the search starts anew, at the newest hit. */
    private void searchAgain() {
        query = PhraseQuery.of(field.getText());
        olderSearch = null;
        outcome = Outcome.NONE;
        watchMessages();
        findHits();
        current = hits.isEmpty() ? null : hits.getFirst();
        showCurrent(true);
    }

    /**
     * The room's messages changed, or a message's text, whether it can be read or its deletion: the hits follow. The
     * reader stays at the current hit while it is there, else at the hit that took its number; a search through
     * older messages that finds a hit goes there.
     */
    private void messagesChanged() {
        Hit before = current;
        int at = hits.indexOf(before);
        watchMessages();
        findHits();
        if (olderSearch != null && goToOlderHit()) {
            return;
        }
        current = hits.contains(before) ? before : hits.isEmpty() ? null : hits.get(Math.clamp(at, 0, hits.size() - 1));
        showCurrent(false);
    }

    /** Watches the room's loaded messages while there is a search, and nothing without. */
    private void watchMessages() {
        messagesWatch.clear();
        if (room == null || query.isEmpty()) {
            return;
        }
        messagesWatch.list(room.getMessages());
        for (ChatMessage message : room.getMessages()) {
            messagesWatch.values(message.textProperty(), message.readableProperty(), message.deletedAtProperty());
        }
    }

    /** Finds the hits in the room's loaded messages, the newest first. */
    private void findHits() {
        hits.clear();
        if (room == null || query.isEmpty()) {
            return;
        }
        List<ChatMessage> messages = room.getMessages();
        for (int i = messages.size() - 1; i >= 0; i--) {
            addHits(messages.get(i));
        }
    }

    /** Adds a message's hits, from its last: those in its text, then those in its file's name. */
    private void addHits(ChatMessage message) {
        if (message.getDeletedAt() != null || !message.isReadable()) {
            return;
        }
        int inText = 0;
        for (String text : textsOf(message)) {
            inText += query.find(text).size();
        }
        for (int match = inText - 1; match >= 0; match--) {
            hits.add(new Hit(message, false, match));
        }
        ChatFile file = message.getFile();
        if (file != null) {
            for (int match = query.find(file.getName()).size() - 1; match >= 0; match--) {
                hits.add(new Hit(message, true, match));
            }
        }
    }

    /** A message's texts as its card's Markdown view searches them, read again only when its Markdown changed. */
    private List<String> textsOf(ChatMessage message) {
        String markdown = message.getText();
        Texts read = textsRead.get(message);
        if (read == null || !Objects.equals(read.markdown(), markdown)) {
            read = new Texts(markdown, SearchTexts.of(markdown));
            textsRead.put(message, read);
        }
        return read.texts();
    }

    /**
     * Goes to the next older hit: at the oldest loaded one it searches older messages when it can, else it goes to the
     * newest again.
     */
    private void older() {
        if (canSearchOlder()) {
            startSearchingOlder();
        } else if (!hits.isEmpty()) {
            current = hits.get((hits.indexOf(current) + 1) % hits.size());
            showCurrent(true);
        }
    }

    /** Goes to the next newer hit, at the newest to the oldest loaded one. */
    private void newer() {
        if (!hits.isEmpty()) {
            int at = hits.indexOf(current);
            current = hits.get((at <= 0 ? hits.size() : at) - 1);
            showCurrent(true);
        }
    }

    /** Shows where the reader is: the counter, the mark in the current hit's card, and maybe that card in view. */
    private void showCurrent(boolean reveal) {
        showState();
        view.showSearchMarks();
        if (reveal && current != null) {
            view.reveal(current.message());
        }
    }

    // --- Older messages ----------------------------------------------------------------------------------------------

    /**
     * Whether the search can go on in older messages: there is a search, the reader is at its oldest loaded hit or it
     * has none, the room has older messages and the view a handler to load them, and no such search runs.
     */
    private boolean canSearchOlder() {
        return room != null && !query.isEmpty() && olderSearch == null && room.hasOlder()
                && view.getOnLoadOlder() != null && (hits.isEmpty() || hits.getLast().equals(current));
    }

    /** Starts searching older messages, page by page, from the oldest loaded one. */
    private void startSearchingOlder() {
        if (!canSearchOlder()) {
            return;
        }
        Object search = new Object();
        olderSearch = search;
        outcome = Outcome.NONE;
        List<ChatMessage> messages = room.getMessages();
        searchedFrom = messages.isEmpty() ? Long.MAX_VALUE : messages.getFirst().getNumber();
        showState();
        loadPage(search);
    }

    /** Has the view load the next page of older messages for a search, or takes the one it loads already. */
    private void loadPage(Object search) {
        if (search != olderSearch) {
            return;
        }
        CompletionStage<Void> load = view.olderMessages().load();
        if (load == null) {
            endSearchingOlder(room.hasOlder() ? Outcome.NONE : Outcome.START);
            return;
        }
        load.whenComplete((done, failure) -> pageLoaded(search, failure));
    }

    /**
     * A page loaded, or failed to. A hit it brought has ended the search already. Otherwise the search goes on with the
     * next page while the room has older messages, after what the host handed to the JavaFX thread with its answer,
     * such as the page's messages; a failure ends it.
     */
    private void pageLoaded(Object search, Throwable failure) {
        if (search != olderSearch) {
            return;
        }
        if (failure != null) {
            endSearchingOlder(Outcome.FAILED);
            return;
        }
        Platform.runLater(() -> {
            if (search != olderSearch) {
                return;
            }
            if (room.hasOlder()) {
                loadPage(search);
            } else {
                endSearchingOlder(Outcome.START);
            }
        });
    }

    /**
     * Ends the search through older messages at the newest hit in a message older than those loaded when it started,
     * which becomes the current one.
     *
     * @return whether there is such a hit
     */
    private boolean goToOlderHit() {
        for (Hit hit : hits) {
            if (hit.message().getNumber() < searchedFrom) {
                olderSearch = null;
                current = hit;
                showCurrent(true);
                return true;
            }
        }
        return false;
    }

    /** Ends the search through older messages, with what the line beside the field says then. */
    private void endSearchingOlder(Outcome how) {
        olderSearch = null;
        outcome = how;
        showState();
    }

    // --- What the bar shows ------------------------------------------------------------------------------------------

    /** Watches whether the room has older messages, the view's handler that loads them, and the counter's texts. */
    private void watchState() {
        stateWatch.clear();
        stateWatch.values(view.onLoadOlderProperty(), texts.searchCountTextProperty(), texts.noMatchesTextProperty());
        if (room != null) {
            stateWatch.values(room.hasOlderProperty());
        }
    }

    /**
     * Shows the state of the search: the counter, the line beside the field, <i>Search older messages</i> while the
     * search can go on there, and <i>Stop</i> while it does.
     */
    private void showState() {
        boolean searching = !query.isEmpty();
        String count = !searching ? "" : hits.isEmpty() ? texts.getNoMatchesText()
                : ChatFormat.fill(texts.getSearchCountText(), hits.indexOf(current) + 1, hits.size());
        field.showCount(searching, count, searching && hits.isEmpty());
        ObservableValue<String> line = olderSearch != null ? texts.searchingOlderTextProperty()
                : outcome == Outcome.FAILED ? texts.loadOlderFailedTextProperty()
                : outcome == Outcome.START ? texts.searchedToStartTextProperty()
                : null;
        if (line == null) {
            status.textProperty().unbind();
            status.setText(null);
        } else {
            status.textProperty().bind(line);
        }
        status.setVisible(line != null);
        searchOlder.setVisible(canSearchOlder());
        stop.setVisible(olderSearch != null);
    }

    // --- Keys and buttons --------------------------------------------------------------------------------------------

    /**
     * Escape closes the search, Enter goes to the next older hit and Shift+Enter to the next newer one, wherever the
     * focus is in its bar.
     */
    private void keyPressed(KeyEvent event) {
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
            return;
        }
        if (event.getCode() == KeyCode.ESCAPE && !event.isShiftDown()) {
            close();
            event.consume();
        } else if (event.getCode() == KeyCode.ENTER && !query.isEmpty()) {
            if (event.isShiftDown()) {
                newer();
            } else {
                older();
            }
            event.consume();
        }
    }

    /** Makes a button of the bar with its text, which shows only while it has something to do. */
    private static void button(Button button, String styleClass, ObservableValue<String> text) {
        button.getStyleClass().add(styleClass);
        button.textProperty().bind(text);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.managedProperty().bind(button.visibleProperty());
    }

    /**
     * Makes an icon button of the bar: the theme's icon button, out of the tab order, with its tooltip and accessible
     * text bound to the same text.
     */
    private static void iconButton(Button button, String styleClass, BootstrapIcons icon,
                                   ObservableValue<String> text) {
        button.getStyleClass().addAll("icon-button", styleClass);
        button.setGraphic(FontIcon.of(icon));
        button.setFocusTraversable(false);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(text);
        button.setTooltip(tooltip);
        button.accessibleTextProperty().bind(text);
    }

    /** Whether a node lies in the search's bar. */
    private boolean isInBar(Node node) {
        for (Node at = node; at != null; at = at.getParent()) {
            if (at == bar) {
                return true;
            }
        }
        return false;
    }

    /**
     * The search field with the conversation's counter and arrows, in the look of a search field's own: the counter
     * ({@code form-search-count}) and the arrows (trailing icons) before the clear button, which stays last.
     */
    private final class Field extends SearchInput {

        private final Label counter = new Label();
        private final Button olderArrow = new Button();
        private final Button newerArrow = new Button();

        Field() {
            getStyleClass().add("chat-search-field");
            counter.getStyleClass().addAll("form-search-count", "chat-search-count");
            arrow(olderArrow, "chat-search-older-match", BootstrapIcons.CHEVRON_UP, texts.olderMatchTextProperty());
            olderArrow.setOnAction(event -> older());
            arrow(newerArrow, "chat-search-newer-match", BootstrapIcons.CHEVRON_DOWN, texts.newerMatchTextProperty());
            newerArrow.setOnAction(event -> newer());
            getOwnControls().addAll(getOwnControls().size() - 1, List.of(counter, olderArrow, newerArrow));
        }

        /** An arrow: a trailing icon of the field, its tooltip and accessible text bound to the same text. */
        private static void arrow(Button arrow, String styleClass, BootstrapIcons icon, ObservableValue<String> text) {
            arrow.getStyleClass().add(styleClass);
            styleAsIcon(arrow);
            arrow.setGraphic(FontIcon.of(icon));
            Tooltip tooltip = new Tooltip();
            tooltip.textProperty().bind(text);
            arrow.setTooltip(tooltip);
            arrow.accessibleTextProperty().bind(text);
        }

        /** Shows the counter and the arrows while there is a search, the arrows disabled without hits. */
        void showCount(boolean searching, String count, boolean noMatch) {
            counter.setText(count);
            counter.pseudoClassStateChanged(NO_MATCH, noMatch);
            updateOwnControl(counter, searching);
            updateOwnControl(olderArrow, searching);
            updateOwnControl(newerArrow, searching);
            olderArrow.setDisable(noMatch);
            newerArrow.setDisable(noMatch);
        }
    }
}
