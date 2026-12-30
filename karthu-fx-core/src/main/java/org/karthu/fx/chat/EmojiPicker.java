package org.karthu.fx.chat;

import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PopupControl;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.Skin;
import javafx.scene.control.Skinnable;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.PopupWindow;
import javafx.stage.Window;
import org.karthu.fx.markdown.emoji.Emoji;
import org.karthu.fx.markdown.emoji.EmojiDrawings;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.karthu.fx.markdown.emoji.EmojiSet;
import org.karthu.fx.markdown.emoji.SvgDrawing;
import org.karthu.fx.markdown.emoji.SystemEmojis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The list of the emojis above the input's smiley: a search field on top and below it a row per emoji of the library's
 * set, each with the emoji's drawing, its names in colons and its smileys, as the view converts them typed: without
 * the smileys while the view's {@code convertSmileys} is false, the names without colons while its
 * {@code convertEmojiNames} is; a change of either shows at once, also while the list is open. It lies in a popup in
 * the theme's popup list look (the popup carries {@code combo-box-popup}, the style class of a combo box's popup, so
 * the theme's rules for {@code .combo-box-popup .list-view} draw the rows) and the picker's own
 * {@code chat-emoji-picker}.
 *
 * <p><b>Open.</b> The list is open from {@link #open(Node)} to {@link #close()}, or until the popup hides by itself
 * (a click outside it, the window losing the focus); moving the window closes it too. It opens with the search field
 * empty, the caret in it and the first row marked. The popup itself shows only in a shown window: elsewhere, as in
 * the view's tests, the list is open without a popup, and the keys and clicks reach the search field and the list
 * where the tests fire them.
 *
 * <p><b>The order.</b> The emojis of the model's recently used that the set holds stand first, in the model's order,
 * each once, at most {@value #RECENT}, with a thin line under the last while other rows follow (the row's
 * {@code :last-recent}, no row of its own, so the mark never stops at it), then the set's others in the set's order.
 * The order is taken when the list opens: a change of the model's list shows the next time. Choosing an emoji puts
 * it at the front of the model's list, out of its place further back, and keeps at most {@value #RECENT} there.
 *
 * <p><b>The search.</b> The list keeps the emojis the field's trimmed text finds, in their order: those one of whose
 * names, or one of whose smileys, contains it, case ignored, whatever the rows show. A name counts with its colons, so
 * that {@code :roc} and {@code rocket:} find <i>rocket</i>. An empty search keeps all. After every change of the
 * search the first hit is marked; without a hit the list says so, and Enter does nothing.
 *
 * <p><b>Keys and mouse.</b> The caret stays in the search field: Up and Down move the mark, Enter chooses the marked
 * emoji, Escape closes the list. A click on a row marks it, a double click chooses its emoji. Choosing closes the list
 * and hands the emoji to the input. Since the focus never leaves the search field, the field's accessible help is the
 * marked row's accessible text, the emoji's name, and a change of the mark tells a screen reader so.
 *
 * <p><b>Size.</b> The list is as wide as the widest row of every emoji beside its scroll bar, so that no row is cut
 * off and no horizontal scroll bar shows, and as tall as {@value #ROWS} rows, scrolling beyond, the row with the line
 * under it among them while the recently used stand on top: its skin measures the rows as the theme draws them. The
 * size is taken when the list opens and holds while the search narrows it; a change of the view's convert switches
 * measures the rows again as they show then.
 */
final class EmojiPicker {

    /** How many rows the list shows; more scroll. */
    private static final int ROWS = 8;
    /** How many recently used emojis stand on top of the list at most. */
    private static final int RECENT = 8;
    /** The last row of the recently used emojis on top while other rows follow, with the thin line under it. */
    private static final PseudoClass LAST_RECENT = PseudoClass.getPseudoClass("last-recent");
    /** The room between a row's drawing, its names and its smileys. */
    private static final double ROW_SPACING = 8;

    private final TextField search = new TextField();
    private final ListView<Emoji> list = new ListView<>();
    private final RowsSkin rows = new RowsSkin(list);
    private final PopupControl popup = new PopupControl();
    private final Consumer<Emoji> chooser;
    /** The view whose input the picker serves, whose convert switches say how the rows show an emoji. */
    private final ChatView view;
    /** The model's recently used emojis, the characters of the latest first, which the host fills. */
    private final ObservableList<String> recent;
    /** Closes the list when the window it opened in moves. */
    private final InvalidationListener moved = observable -> close();
    /** The window the popup shows over while it shows, which it watches; null while it does not show. */
    private Window watched;
    /** Whether the list is open, see the class comment. */
    private boolean opened;
    /**
     * The emojis the list offers while it is open, in its order, the recently used first: what the search narrows.
     * Taken when the list opens, so that a change of the model's list shows the next time.
     */
    private List<Emoji> offered = List.of();
    /** How many of the offered emojis are recently used ones, on top. */
    private int recentOffered;
    /** The index of the row with the line under it, the last recently used one while other rows follow; -1 for none. */
    private int lineUnder = -1;

    /**
     * Makes the picker, closed.
     *
     * @param view    the view whose input the picker serves: its texts, its convert switches and its model's recently
     *                used emojis, which stand on top of the list
     * @param chooser what choosing an emoji does, once the list closed: the input inserts its character
     */
    EmojiPicker(ChatView view, Consumer<Emoji> chooser) {
        this.chooser = chooser;
        this.view = view;
        this.recent = view.getModel().getRecentEmojis();
        ChatTexts texts = view.texts();
        search.getStyleClass().add("chat-emoji-search");
        search.promptTextProperty().bind(texts.emojiSearchPromptTextProperty());
        search.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        search.textProperty().addListener((observable, before, now) -> showHits());
        list.getStyleClass().add("chat-emoji-list");
        list.setSkin(rows);
        list.setCellFactory(cells -> new Row());
        // The rows show an emoji's smileys and names as the view converts them typed, also while the list is open.
        ChangeListener<Boolean> converted = (observable, before, now) -> {
            list.refresh();
            // The width is measured with a row of its own, outside the list's layout.
            list.requestLayout();
        };
        view.convertSmileysProperty().addListener(converted);
        view.convertEmojiNamesProperty().addListener(converted);
        Label noneFound = new Label();
        noneFound.getStyleClass().add("chat-emoji-none-found");
        noneFound.textProperty().bind(texts.noEmojiFoundTextProperty());
        list.setPlaceholder(noneFound);
        // A click marks a row and leaves the caret in the search field.
        list.setFocusTraversable(false);
        // The caret stays in the search field, so the field tells a screen reader the marked row's emoji.
        list.getSelectionModel().selectedItemProperty().addListener((observable, before, now) -> {
            search.setAccessibleHelp(now == null ? null : now.accessibleText());
            search.notifyAccessibleAttributeChanged(AccessibleAttribute.HELP);
        });
        VBox pane = new VBox(search, list);
        pane.getStyleClass().add("chat-emoji-picker-pane");
        popup.getStyleClass().addAll("combo-box-popup", "chat-emoji-picker");
        popup.setAutoHide(true);
        popup.setAutoFix(true);
        popup.setHideOnEscape(true);
        // Above the anchor: the point the popup shows at is its content's bottom left corner.
        popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_BOTTOM_LEFT);
        popup.setSkin(new Skin<Skinnable>() {
            @Override
            public Skinnable getSkinnable() {
                return popup;
            }

            @Override
            public Node getNode() {
                return pane;
            }

            @Override
            public void dispose() {
                // Nothing to release: the pane stays the popup's content.
            }
        });
        popup.setOnHidden(event -> {
            opened = false;
            unwatch();
        });
    }

    /**
     * Returns whether the list is open, see the class comment.
     *
     * @return true while it is open
     */
    boolean isOpen() {
        return opened;
    }

    /**
     * The search field on top of the list: what the view's tests type into and press keys in, since the popup shows
     * only in a shown window.
     *
     * @return the field
     */
    TextField search() {
        return search;
    }

    /**
     * The list of the rows, one per emoji: what the view's tests click.
     *
     * @return the list
     */
    ListView<Emoji> list() {
        return list;
    }

    /**
     * Opens the list if it is closed, or closes it: what a click on the smiley does.
     *
     * @param anchor the node the list opens above: the smiley
     */
    void toggle(Node anchor) {
        if (opened) {
            close();
        } else {
            open(anchor);
        }
    }

    /**
     * Opens the list above a node, its left edge at the node's, the search field empty with the caret in it and the
     * first row marked.
     *
     * @param anchor the node the list opens above: the smiley
     */
    void open(Node anchor) {
        offer();
        search.clear();
        showHits();
        opened = true;
        if (isInShownWindow(anchor)) {
            Bounds bounds = anchor.localToScreen(anchor.getLayoutBounds());
            popup.show(anchor, bounds.getMinX(), bounds.getMinY());
            // The popup takes the keys of its owner's window and hands them to its own focus owner.
            search.requestFocus();
            watch(anchor.getScene().getWindow());
        }
    }

    /**
     * Closes the list if it is open, without inserting.
     */
    void close() {
        opened = false;
        unwatch();
        if (popup.isShowing()) {
            popup.hide();
        }
    }

    /**
     * Watches the window the popup shows over: moving it closes the list, which would otherwise stay where the window
     * was. A click outside the popup and the window losing the focus hide the popup by itself.
     */
    private void watch(Window window) {
        unwatch();
        watched = window;
        window.xProperty().addListener(moved);
        window.yProperty().addListener(moved);
    }

    /** Lets go of the window the popup showed over. */
    private void unwatch() {
        if (watched != null) {
            watched.xProperty().removeListener(moved);
            watched.yProperty().removeListener(moved);
            watched = null;
        }
    }

    /**
     * Takes the emojis the list offers: those of the model's recently used that the set holds, in the model's order,
     * each once, at most {@value #RECENT}, then the set's others in the set's order.
     */
    private void offer() {
        List<Emoji> set = EmojiSet.standard().emojis();
        Map<String, Emoji> byCharacter = new HashMap<>();
        for (Emoji emoji : set) {
            byCharacter.put(emoji.character(), emoji);
        }
        List<Emoji> order = new ArrayList<>(set.size());
        for (String character : recent) {
            Emoji emoji = byCharacter.get(character);
            if (emoji != null && !order.contains(emoji)) {
                order.add(emoji);
                if (order.size() == RECENT) {
                    break;
                }
            }
        }
        recentOffered = order.size();
        for (Emoji emoji : set) {
            if (!order.subList(0, recentOffered).contains(emoji)) {
                order.add(emoji);
            }
        }
        offered = List.copyOf(order);
    }

    /**
     * Shows the offered emojis the search finds, in their order, the line under the recently used ones while others
     * follow, the first marked.
     */
    private void showHits() {
        String searched = search.getText().strip().toLowerCase(Locale.ROOT);
        List<Emoji> hits = new ArrayList<>();
        int recentHits = 0;
        for (int i = 0; i < offered.size(); i++) {
            if (matches(offered.get(i), searched)) {
                hits.add(offered.get(i));
                if (i < recentOffered) {
                    recentHits++;
                }
            }
        }
        // Before the rows change: they draw the line as they show their emoji.
        lineUnder = recentHits > 0 && recentHits < hits.size() ? recentHits - 1 : -1;
        list.getItems().setAll(hits);
        if (!hits.isEmpty()) {
            mark(0);
        }
    }

    /**
     * Whether one of an emoji's names, or one of its smileys, contains the search, in lower case. A name counts with
     * its colons, so that a search with a colon at its start or its end finds the name it starts or ends, as
     * {@code :roc} and {@code rocket:} find <i>rocket</i>.
     */
    private static boolean matches(Emoji emoji, String searched) {
        for (String name : emoji.names()) {
            if ((":" + name + ":").toLowerCase(Locale.ROOT).contains(searched)) {
                return true;
            }
        }
        for (String smiley : emoji.typedForms()) {
            if (smiley.toLowerCase(Locale.ROOT).contains(searched)) {
                return true;
            }
        }
        return false;
    }

    /** Marks a row and scrolls the list as far as it takes to show the row whole. */
    private void mark(int index) {
        list.getSelectionModel().clearAndSelect(index);
        list.getFocusModel().focus(index);
        rows.show(index);
    }

    /**
     * Up and Down move the mark, Enter chooses the marked emoji, Escape closes the list; all four are consumed in the
     * search field, which keeps the caret, so neither the field's own keys nor the window's see them.
     */
    private void keyPressed(KeyEvent event) {
        if (event.isAltDown() || event.isControlDown() || event.isMetaDown() || event.isShiftDown()) {
            return;
        }
        KeyCode code = event.getCode();
        if (code == KeyCode.UP || code == KeyCode.DOWN) {
            event.consume();
            move(code == KeyCode.DOWN ? 1 : -1);
        } else if (code == KeyCode.ENTER) {
            event.consume();
            Emoji marked = list.getSelectionModel().getSelectedItem();
            if (marked != null) {
                choose(marked);
            }
        } else if (code == KeyCode.ESCAPE) {
            event.consume();
            close();
        }
    }

    /** Moves the mark a row down or up, never beyond the first or the last row. */
    private void move(int step) {
        int last = list.getItems().size() - 1;
        if (last >= 0) {
            mark(Math.clamp(list.getSelectionModel().getSelectedIndex() + step, 0, last));
        }
    }

    /** Closes the list, hands the emoji to the chooser and then puts it in front of the recently used. */
    private void choose(Emoji emoji) {
        close();
        chooser.accept(emoji);
        remember(emoji.character());
    }

    /**
     * Puts an emoji's character at the front of the model's recently used, out of its places further back, and keeps
     * at most {@value #RECENT} of them, in one change of the list for the host to store. The one in front already
     * changes nothing in a list of at most {@value #RECENT}, but cuts a longer one the host filled to its first
     * {@value #RECENT}. A character the set does not hold keeps its place among the others.
     */
    private void remember(String character) {
        List<String> remembered = new ArrayList<>(RECENT);
        remembered.add(character);
        for (String used : recent) {
            if (remembered.size() == RECENT) {
                break;
            }
            if (!used.equals(character)) {
                remembered.add(used);
            }
        }
        if (!remembered.equals(recent)) {
            recent.setAll(remembered);
        }
    }

    /**
     * Whether a node lies in a window that shows: only there can the popup show.
     */
    private static boolean isInShownWindow(Node node) {
        Scene scene = node.getScene();
        if (scene == null) {
            return false;
        }
        Window window = scene.getWindow();
        return window != null && window.isShowing();
    }

    /**
     * A row of the list: the emoji's drawing, its names in colons and, at the row's end, its smileys; a screen reader
     * hears the emoji's name. A click marks it, as the list does, and a double click chooses its emoji.
     */
    private final class Row extends ListCell<Emoji> {

        private final Label names = new Label();
        private final Label smileys = new Label();
        private final Region room = new Region();
        private final HBox line = new HBox(ROW_SPACING);

        private Row() {
            getStyleClass().add("chat-emoji-row");
            names.getStyleClass().add("chat-emoji-names");
            smileys.getStyleClass().add("chat-emoji-smileys");
            HBox.setHgrow(room, Priority.ALWAYS);
            line.setAlignment(Pos.CENTER_LEFT);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !isEmpty()
                        && getItem() != null) {
                    event.consume();
                    choose(getItem());
                }
            });
        }

        @Override
        protected void updateItem(Emoji emoji, boolean empty) {
            super.updateItem(emoji, empty);
            pseudoClassStateChanged(LAST_RECENT, !empty && emoji != null && lineUnder >= 0 && getIndex() == lineUnder);
            if (empty || emoji == null) {
                setGraphic(null);
                setAccessibleText(null);
                return;
            }
            names.setText(view.isConvertEmojiNames() ? ":" + String.join(": :", emoji.names()) + ":"
                    : String.join(" ", emoji.names()));
            if (view.isConvertSmileys()) {
                smileys.setText(String.join(" ", emoji.typedForms()));
                line.getChildren().setAll(drawing(emoji), names, room, smileys);
            } else {
                line.getChildren().setAll(drawing(emoji), names);
            }
            setGraphic(line);
            setAccessibleText(emoji.accessibleText());
        }

        /** The emoji's drawing, or its character as the system's fonts draw it should its drawing not be read. */
        private static Node drawing(Emoji emoji) {
            String character = emoji.character();
            SvgDrawing drawing = EmojiDrawings.standard().of(emoji);
            return drawing == null ? new Label(SystemEmojis.drawable(character))
                    : new EmojiNode(emoji, character, drawing);
        }
    }

    /**
     * The list's skin: as wide as the widest row of every emoji beside the scroll bar, so that every row shows whole,
     * and as tall as {@value #ROWS} rows, one of them with the line under it while the list opened with recently used
     * emojis on top, where a list view would ask for 400 pixels and a width of its height. The sizes hold while the
     * search narrows the list, also without a hit, so that the popup keeps the size it opened with. They are the rows'
     * own, measured with a row of the list's kind that the theme styles as the list's rows, so they follow the theme's
     * padding, font and line.
     */
    private final class RowsSkin extends ListViewSkin<Emoji> {

        /**
         * The row every emoji's row is measured with: hidden beside the flow, where the theme's rules for the list's
         * rows reach it, and out of the layout and of what a screen reader hears, as the flow's own measuring row.
         */
        private final Row measuring = new Row();

        private RowsSkin(ListView<Emoji> list) {
            super(list);
            // A row's skin measures it as wide as its content only in a list: outside one it would say 0 pixels.
            measuring.updateListView(list);
            measuring.setVisible(false);
            measuring.setManaged(false);
            measuring.setAccessibleRole(AccessibleRole.NODE);
            getChildren().add(measuring);
        }

        @Override
        protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset,
                                          double leftInset) {
            double widest = 0;
            for (Emoji emoji : EmojiSet.standard().emojis()) {
                widest = Math.max(widest, measured(emoji, false).prefWidth(-1));
            }
            return leftInset + Math.ceil(widest) + scrollBarWidth() + rightInset;
        }

        @Override
        protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset,
                                           double leftInset) {
            Emoji first = EmojiSet.standard().emojis().getFirst();
            double row = measured(first, false).prefHeight(-1);
            // The row with the line under it is as much taller as the line is thick; it is among the first rows.
            double line = recentOffered > 0 && recentOffered < offered.size()
                    ? measured(first, true).prefHeight(-1) - row : 0;
            return topInset + ROWS * row + line + bottomInset;
        }

        /** The measuring row, showing an emoji, with or without the line under it, and styled. */
        private Row measured(Emoji emoji, boolean withLine) {
            measuring.updateItem(emoji, false);
            measuring.pseudoClassStateChanged(LAST_RECENT, withLine);
            measuring.applyCss();
            return measuring;
        }

        /** Scrolls the list as far as it takes to show a row whole, where the list's own scrollTo puts it on top. */
        private void show(int index) {
            getVirtualFlow().scrollTo(index);
        }

        /** The width of the vertical scroll bar, which takes its room from the rows while it shows. */
        private double scrollBarWidth() {
            for (Node part : getVirtualFlow().getChildrenUnmodifiable()) {
                if (part instanceof ScrollBar bar && bar.getOrientation() == Orientation.VERTICAL) {
                    return bar.prefWidth(-1);
                }
            }
            return 0;
        }
    }
}
