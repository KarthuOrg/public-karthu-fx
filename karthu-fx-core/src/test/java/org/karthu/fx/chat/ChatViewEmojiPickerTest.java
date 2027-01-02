package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Rectangle2D;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.robot.Robot;
import javafx.scene.text.Text;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.karthu.fx.chat.ChatViewTypingInputTest.Typings;
import org.karthu.fx.markdown.emoji.Emoji;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.karthu.fx.markdown.emoji.EmojiSet;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.InterfaceScale;
import org.karthu.fx.theme.ThemeManager;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatTestHost.shownText;
import static org.karthu.fx.chat.ChatViewInputTest.codeMode;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.sendButton;
import static org.karthu.fx.chat.ChatViewInputTest.textMode;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewReplyingTest.replyButton;
import static org.karthu.fx.chat.ChatViewReplyingTest.replyTitle;
import static org.karthu.fx.chat.ChatViewSecretInputTest.secretMode;

/**
 * The emoji picker of the chat view's input through its public interface, driven by a small test host in a themed
 * scene that is never shown: the smiley right of the paperclip, the list it opens with every emoji of the library's
 * set, the keys and the mouse in the list, and the emoji's character going into the text at the caret. No window
 * shows, so the list never shows as a popup: the tests operate its search field and its list through the picker's
 * seam for tests, as the reader's keys and clicks reach them.
 */
@ExtendWith(OnFxThread.class)
class ChatViewEmojiPickerTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
        // Some tests show a window and close it again: the toolkit must not end with it, as the tests after need it.
        Platform.setImplicitExit(false);
    }

    // --- The button --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the smiley stands right of the paperclip, before the room up to the send button: an icon button out"
            + " of the tab order, Bootstrap's smiley, Emoji its tooltip and its accessible text")
    void buttonRightOfThePaperclip() {
        ChatView view = openView(new ChatTestHost());
        Button smiley = emojiButton(view);
        Node paperclip = shownNode(view, ".chat-attach");
        List<Node> row = ((HBox) shownNode(view, ".chat-input-tools")).getChildren();

        assertEquals(row.indexOf(paperclip) + 1, row.indexOf(smiley), "right of the paperclip");
        assertSame(sendButton(view), row.getLast());
        assertEquals(row.size() - 3, row.indexOf(smiley), "the room up to the send button after it");
        assertTrue(sceneBounds(smiley).getMinX() >= sceneBounds(paperclip).getMaxX(), "left of the paperclip");
        assertTrue(smiley.getStyleClass().contains("icon-button"));
        assertFalse(smiley.isFocusTraversable(), "in the tab order");
        assertEquals(BootstrapIcons.EMOJI_SMILE, ((FontIcon) smiley.getGraphic()).getIconCode());
        assertTrue(smiley.getGraphic().getStyleClass().contains("chat-emoji-icon"));
        assertEquals("Emoji", smiley.getTooltip().getText());
        assertEquals("Emoji", smiley.getAccessibleText());
    }

    @Test
    @DisplayName("the smiley is on in Text and in Code, and off in Secret, where no emoji goes into a password")
    void onInTextAndCodeOffInSecret() {
        ChatView view = openView(new ChatTestHost());
        view.setOnSendSecret((room, secret) -> new CompletableFuture<>());
        relayOut(view);

        assertFalse(emojiButton(view).isDisabled(), "off in Text");
        codeMode(view).setSelected(true);
        assertFalse(emojiButton(view).isDisabled(), "off in Code");
        secretMode(view).setSelected(true);
        assertTrue(emojiButton(view).isDisabled(), "on in Secret");
        textMode(view).setSelected(true);
        assertFalse(emojiButton(view).isDisabled(), "off in Text again");
    }

    @Test
    @DisplayName("the smiley is off with the rest of the row while the input is, without the connection and while a"
            + " text is sent, and not there while the room has a notice in the input's place or no room is open")
    void offWithTheRow() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        Sends sends = new Sends(view);

        host.model.setConnection(ChatConnection.notConnected());
        relayOut(view);
        assertTrue(emojiButton(view).isDisabled(), "on without the connection");
        host.model.setConnection(ChatConnection.connected());
        relayOut(view);
        assertFalse(emojiButton(view).isDisabled(), "off with the connection back");

        type(view, "Hello");
        press(view, KeyCode.ENTER);
        assertTrue(emojiButton(view).isDisabled(), "on while the text is sent");
        sends.last().stage().complete(null);
        settle(view);
        assertFalse(emojiButton(view).isDisabled(), "off once the text is sent");

        room.setNotice(new ChatNotice("You left this conversation."));
        relayOut(view);
        assertNull(shownNode(view, ".chat-emoji"), "a smiley beside the notice");
        room.setNotice(null);
        host.model.setOpenRoom(null);
        relayOut(view);
        assertNull(shownNode(view, ".chat-emoji"), "a smiley without an open room");
    }

    @Test
    @DisplayName("the smiley's tooltip and accessible text, the search field's prompt and the list's text without a"
            + " hit are the model's texts, and follow a change")
    void texts() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = openView(host);
        ChatTexts texts = host.model.getTexts();
        assertEquals("Emoji", texts.getEmojiText());
        assertEquals("Search emojis", texts.getEmojiSearchPromptText());
        assertEquals("No emoji found", texts.getNoEmojiFoundText());

        texts.setEmojiText("Emoji einfügen");
        texts.emojiSearchPromptTextProperty().set("Emojis suchen");
        texts.setNoEmojiFoundText("Kein Emoji gefunden");
        emojiButton(view).fire();
        searchFor(view, "zebra");
        layOutPicker(view);

        assertEquals("Emoji einfügen", emojiButton(view).getTooltip().getText());
        assertEquals("Emoji einfügen", emojiButton(view).getAccessibleText());
        assertEquals("Emojis suchen", search(view).getPromptText());
        assertEquals("Kein Emoji gefunden", shownText(list(view), ".placeholder .label"));
    }

    // --- The switch --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the view's emojiPicker is on by default; off, the smiley is gone and takes no room in the row, and on"
            + " again it is back")
    void switchHidesTheButton() {
        ChatView view = openView(new ChatTestHost());
        HBox tools = (HBox) shownNode(view, ".chat-input-tools");
        double withSmiley = tools.prefWidth(-1);
        double smiley = emojiButton(view).getWidth();
        assertTrue(view.isEmojiPicker(), "off by default");

        view.setEmojiPicker(false);
        relayOut(view);

        assertNull(shownNode(view, ".chat-emoji"), "a smiley with the switch off");
        assertEquals(withSmiley - smiley - tools.getSpacing(), tools.prefWidth(-1), 0.5, "room for the smiley");

        view.emojiPickerProperty().set(true);
        relayOut(view);

        assertNotNull(emojiButton(view));
        assertEquals(withSmiley, tools.prefWidth(-1), 0.5);
    }

    // --- The list ----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a click on the smiley opens the list, a search field on top with the prompt Search emojis and below"
            + " a row per emoji of the library's set, in the set's order; a second click closes it")
    void clickOpensTheList() {
        ChatView view = openView(new ChatTestHost());
        assertFalse(picker(view).isOpen(), "open at the start");

        emojiButton(view).fire();

        assertTrue(picker(view).isOpen(), "closed after a click");
        assertEquals("Search emojis", search(view).getPromptText());
        assertEquals(EmojiSet.standard().emojis(), list(view).getItems());
        assertEquals(List.of("slightly_smiling_face"), list(view).getItems().getFirst().names(), "the first row");

        emojiButton(view).fire();

        assertFalse(picker(view).isOpen(), "open after a second click");
    }

    @Test
    @DisplayName("the list opens with the first row marked, also when it opens again after another row was marked")
    void opensWithTheFirstRowMarked() {
        ChatView view = openView(new ChatTestHost());

        emojiButton(view).fire();

        assertEquals(0, list(view).getSelectionModel().getSelectedIndex());

        list(view).getSelectionModel().select(3);
        emojiButton(view).fire();
        emojiButton(view).fire();

        assertEquals(0, list(view).getSelectionModel().getSelectedIndex(), "the mark stayed where it was");
    }

    @Test
    @DisplayName("a row shows the emoji's drawing, its names in colons and its smileys; a screen reader hears the"
            + " emoji's name")
    void rowShowsTheDrawingTheNamesAndTheSmileys() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        layOutPicker(view);

        ListCell<Emoji> smiling = row(view, 0);
        EmojiNode drawing = (EmojiNode) shownNode(smiling, ".markdown-emoji");
        assertEquals("🙂", drawing.text());
        assertEquals(":slightly_smiling_face:", shownText(smiling, ".chat-emoji-names"));
        assertEquals(":-) :)", shownText(smiling, ".chat-emoji-smileys"));
        assertEquals("slightly smiling face", smiling.getAccessibleText());

        ListCell<Emoji> laughing = row(view, 4);
        assertEquals("😆", ((EmojiNode) shownNode(laughing, ".markdown-emoji")).text());
        assertEquals(":laughing: :satisfied:", shownText(laughing, ".chat-emoji-names"));
        assertEquals("", shownText(laughing, ".chat-emoji-smileys"), "smileys of an emoji without any");
        assertEquals("laughing", laughing.getAccessibleText());
    }

    @Test
    @DisplayName("the list has the theme's popup list look and a style class of its own, the smileys in the muted text"
            + " colour; it is as wide as its widest row, which shows whole, and as tall as 8 rows, scrolling beyond")
    void listLook() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        layOutPicker(view);
        ListView<Emoji> list = list(view);

        assertTrue(styleClassesUpFrom(list).containsAll(List.of("combo-box-popup", "chat-emoji-picker")),
                () -> "the popup's look: " + styleClassesUpFrom(list));
        Paint muted = textFill(shownNode(view, ".chat-input-hint"));
        assertEquals(muted, textFill(shownNode(row(view, 1), ".chat-emoji-smileys")), "the smileys");
        assertNotEquals(muted, textFill(shownNode(row(view, 1), ".chat-emoji-names")), "the names");
        assertNotEquals(muted, textFill(shownNode(row(view, 0), ".chat-emoji-smileys")), "the marked row's smileys");
        double rowHeight = row(view, 0).getHeight();
        assertEquals(8 * rowHeight, list.getHeight(), 1.5, "8 rows tall");
        ScrollBar bar = (ScrollBar) list.lookupAll(".scroll-bar").stream()
                .filter(node -> ((ScrollBar) node).getOrientation() == Orientation.VERTICAL)
                .findFirst().orElseGet(() -> fail("no scroll bar"));
        assertTrue(bar.isVisible(), "the list does not scroll");
        List<String> cut = new ArrayList<>();
        for (int index = 0; index < list.getItems().size(); index++) {
            list.scrollTo(index);
            layOutPicker(view);
            for (String part : List.of(".chat-emoji-names", ".chat-emoji-smileys")) {
                Label label = (Label) shownNode(row(view, index), part);
                if (label.isTextTruncated() || label.getWidth() < label.prefWidth(-1) - 0.5) {
                    cut.add(label.getText());
                }
            }
        }
        assertEquals(List.of(), cut, () -> "cut off at " + list.getWidth() + " px");
        assertTrue(list.getWidth() < 400, () -> "wider than its rows: " + list.getWidth());
    }

    // --- The search --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the search keeps the emojis one of whose names contains it, upper and lower case ignored, in the"
            + " list's order")
    void searchFindsAPartOfAName() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();

        searchFor(view, "sm");
        assertEquals(List.of("slightly_smiling_face", "smiley", "smile"), shownNames(view), "sm");

        clearSearch(view);
        searchFor(view, "Rocket");
        assertEquals(List.of("rocket"), shownNames(view), "Rocket");

        clearSearch(view);
        searchFor(view, "FACE");
        assertEquals(List.of("slightly_smiling_face", "neutral_face", "slightly_frowning_face"), shownNames(view),
                "FACE");

        clearSearch(view);
        searchFor(view, "thumbs");
        assertEquals(List.of("+1", "-1"), shownNames(view), "a second name");
    }

    @Test
    @DisplayName("the search finds an emoji by a part of one of its smileys, case ignored")
    void searchFindsASmiley() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();

        searchFor(view, ":-)");
        assertEquals(List.of("slightly_smiling_face"), shownNames(view), ":-)");

        clearSearch(view);
        searchFor(view, "<3");
        assertEquals(List.of("heart"), shownNames(view), "<3");

        clearSearch(view);
        searchFor(view, "-d");
        assertEquals(List.of("grinning"), shownNames(view), "-d of :-D");
    }

    @Test
    @DisplayName("colons at the start and the end of the search count for a name as part of it: :roc and rocket: find"
            + " the rocket, :smile: the smile and not the smiley, and :p the tongue's smiley and the name pout")
    void searchWithColons() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();

        for (String searched : List.of(":roc", "rocket:", ":rocket:", "  :ROC  ")) {
            clearSearch(view);
            searchFor(view, searched);
            assertEquals(List.of("rocket"), shownNames(view), searched);
        }

        clearSearch(view);
        searchFor(view, ":smile:");
        assertEquals(List.of("smile"), shownNames(view), ":smile:");

        clearSearch(view);
        searchFor(view, ":p");
        assertEquals(List.of("stuck_out_tongue", "rage"), shownNames(view), ":p");

        clearSearch(view);
        searchFor(view, "ing:");
        assertEquals(List.of("grinning", "laughing", "thinking", "warning"), shownNames(view), "ing:");
    }

    @Test
    @DisplayName("an empty or blank search shows every emoji again, and the list opens again with an empty search")
    void emptySearchShowsAll() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        searchFor(view, "roc");

        clearSearch(view);
        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "after the search is deleted");

        searchFor(view, "   ");
        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "a blank search");

        clearSearch(view);
        searchFor(view, "fire");
        key(view, KeyCode.ESCAPE);
        emojiButton(view).fire();

        assertEquals("", search(view).getText(), "the search when the list opens again");
        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "the rows when the list opens again");
        assertEquals(0, marked(view));
    }

    @Test
    @DisplayName("after every change of the search the first hit is marked, so Enter takes the best hit at once")
    void firstHitMarkedAfterEveryChange() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        key(view, KeyCode.DOWN);
        key(view, KeyCode.DOWN);

        searchFor(view, "s");
        assertEquals(0, marked(view), "after s");
        key(view, KeyCode.DOWN);
        assertEquals(1, marked(view));
        searchFor(view, "m");
        assertEquals(0, marked(view), "after sm");
        key(view, KeyCode.DOWN);
        clearSearch(view);
        assertEquals(0, marked(view), "after the search is deleted");

        searchFor(view, ":roc");
        key(view, KeyCode.ENTER);

        assertEquals("🚀", input(view).getText(), "the rocket not inserted");
        assertFalse(picker(view).isOpen());
    }

    @Test
    @DisplayName("without a hit the list shows No emoji found, and Enter inserts nothing and leaves the list open")
    void noHit() {
        ChatView view = openView(new ChatTestHost());
        type(view, "Hi");
        emojiButton(view).fire();

        searchFor(view, "zebra");
        layOutPicker(view);

        assertEquals(List.of(), shownNames(view));
        assertEquals("No emoji found", shownText(list(view), ".placeholder .label"));
        assertEquals(textFill(shownNode(view, ".chat-input-hint")),
                textFill(shownNode(list(view), ".chat-emoji-none-found")), "not in the muted text colour");
        key(view, KeyCode.ENTER);
        key(view, KeyCode.DOWN);
        key(view, KeyCode.ENTER);
        assertEquals("Hi", input(view).getText(), "Enter inserted");
        assertTrue(picker(view).isOpen(), "Enter closed the list");

        clearSearch(view);
        layOutPicker(view);

        assertNull(shownNode(list(view), ".placeholder"), "No emoji found with every emoji shown");
        assertEquals(0, marked(view));
    }

    @Test
    @DisplayName("the list keeps its width and its height while the search narrows it, also without a hit, so that"
            + " the popup stays as it opened")
    void sizeStaysWhileSearching() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        layOutPicker(view);
        ListView<Emoji> list = list(view);
        double width = list.getWidth();
        double height = list.getHeight();

        for (String searched : List.of("x", "rocket", "zebra")) {
            clearSearch(view);
            searchFor(view, searched);
            layOutPicker(view);

            assertEquals(width, list.getWidth(), 0.5, () -> "the width with " + searched);
            assertEquals(height, list.getHeight(), 0.5, () -> "the height with " + searched);
        }
    }

    // --- The view's convert switches ---------------------------------------------------------------------------------

    @Test
    @DisplayName("while the view's convertSmileys is off a row leaves out its smileys, as a typed one would stay as"
            + " typed; the drawing, the names and what a screen reader hears stay, and every row shows whole")
    void rowsWithoutSmileysWhileTheyStayAsTyped() {
        ChatView view = openView(new ChatTestHost());
        view.setConvertSmileys(false);
        emojiButton(view).fire();
        layOutPicker(view);

        ListCell<Emoji> smiling = row(view, 0);
        assertEquals("🙂", ((EmojiNode) shownNode(smiling, ".markdown-emoji")).text());
        assertEquals(":slightly_smiling_face:", shownText(smiling, ".chat-emoji-names"));
        assertNull(shownNode(smiling, ".chat-emoji-smileys"), "the smileys shown");
        assertEquals("slightly smiling face", smiling.getAccessibleText());
        assertFitsItsRows(view, "without the smileys");
    }

    @Test
    @DisplayName("while the view's convertEmojiNames is off a row shows the emoji's names without colons, as a typed"
            + " name would stay as typed; the drawing, the smileys and what a screen reader hears stay, and every row"
            + " shows whole")
    void rowsWithNamesWithoutColonsWhileTheyStayAsTyped() {
        ChatView view = openView(new ChatTestHost());
        view.setConvertEmojiNames(false);
        emojiButton(view).fire();
        layOutPicker(view);

        ListCell<Emoji> smiling = row(view, 0);
        assertEquals("🙂", ((EmojiNode) shownNode(smiling, ".markdown-emoji")).text());
        assertEquals("slightly_smiling_face", shownText(smiling, ".chat-emoji-names"));
        assertEquals(":-) :)", shownText(smiling, ".chat-emoji-smileys"));
        assertEquals("slightly smiling face", smiling.getAccessibleText());
        assertEquals("laughing satisfied", shownText(row(view, 4), ".chat-emoji-names"), "two names");
        assertEquals("laughing", row(view, 4).getAccessibleText());
        assertFitsItsRows(view, "without the colons");
    }

    @Test
    @DisplayName("a change of a convert switch shows in the rows at once, also while the list is open, which then takes"
            + " the width of its widest row as the rows show; the search and the mark stay")
    void switchChangedWhileTheListIsOpen() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        searchFor(view, "s");
        key(view, KeyCode.DOWN);
        clearSearch(view);
        key(view, KeyCode.DOWN);
        layOutPicker(view);
        ListView<Emoji> list = list(view);
        double width = list.getWidth();

        view.setConvertSmileys(false);
        layOutPicker(view);

        assertNull(shownNode(row(view, 0), ".chat-emoji-smileys"), "the smileys after convertSmileys went off");
        assertTrue(list.getWidth() < width - 10, () -> "as wide as with the smileys: " + list.getWidth());
        assertFitsItsRows(view, "after convertSmileys went off");
        double withoutSmileys = list.getWidth();

        view.setConvertEmojiNames(false);
        list.scrollTo(0);
        layOutPicker(view);

        assertEquals("slightly_smiling_face", shownText(row(view, 0), ".chat-emoji-names"),
                "the names after convertEmojiNames went off");
        assertTrue(list.getWidth() < withoutSmileys - 5, () -> "as wide as with the colons: " + list.getWidth());
        assertFitsItsRows(view, "after convertEmojiNames went off");

        view.setConvertSmileys(true);
        view.convertEmojiNamesProperty().set(true);
        list.scrollTo(0);
        layOutPicker(view);

        assertEquals(":slightly_smiling_face:", shownText(row(view, 0), ".chat-emoji-names"));
        assertEquals(":-) :)", shownText(row(view, 0), ".chat-emoji-smileys"));
        assertEquals(width, list.getWidth(), 0.5, "the width with both on again");
        assertTrue(picker(view).isOpen(), "the list closed");
        assertEquals(1, marked(view), "the mark moved");
        assertEquals(EmojiSet.standard().emojis(), list.getItems());
    }

    @Test
    @DisplayName("with both convert switches off the search still finds an emoji by a part of its smileys and by its"
            + " name with colons")
    void searchWithTheSwitchesOff() {
        ChatView view = openView(new ChatTestHost());
        view.setConvertSmileys(false);
        view.setConvertEmojiNames(false);
        emojiButton(view).fire();

        searchFor(view, ":-)");
        assertEquals(List.of("slightly_smiling_face"), shownNames(view), ":-)");
        clearSearch(view);
        searchFor(view, "<3");
        assertEquals(List.of("heart"), shownNames(view), "<3");
        for (String searched : List.of(":roc", "rocket:", "roc")) {
            clearSearch(view);
            searchFor(view, searched);
            assertEquals(List.of("rocket"), shownNames(view), searched);
        }
    }

    // --- The recently used -------------------------------------------------------------------------------------------

    private static final String ROCKET = "🚀";
    private static final String HEART = "❤️";
    private static final String FIRE = "🔥";
    private static final String SMILE = "😄";
    private static final String STAR = "⭐";
    private static final String TADA = "🎉";
    private static final String BULB = "💡";
    private static final String LOCK = "🔒";
    private static final String X = "❌";
    private static final String WARNING = "⚠️";
    /** A fox, which the library's emoji set does not hold. */
    private static final String FOX = "🦊";

    @Test
    @DisplayName("the emojis of the model's recently used stand first, in its order, a thin line under the last, then"
            + " the others in the list's order, none twice; the line is no row, Down goes from the last on top to the"
            + " first below it")
    void recentlyUsedOnTop() {
        ChatTestHost host = new ChatTestHost();
        host.model.getRecentEmojis().setAll(ROCKET, HEART);
        ChatView view = openView(host);

        emojiButton(view).fire();
        layOutPicker(view);

        List<String> names = shownNames(view);
        assertEquals(List.of("rocket", "heart", "slightly_smiling_face", "grinning"), names.subList(0, 4));
        assertEquals(setNamesWithout("rocket", "heart"), names.subList(2, names.size()), "the others");
        assertEquals(List.of(1), linesUnder(view), "the line under the heart");

        key(view, KeyCode.DOWN);
        key(view, KeyCode.DOWN);
        key(view, KeyCode.ENTER);

        assertEquals("🙂", input(view).getText(), "the slightly smiling face after the line");
    }

    @Test
    @DisplayName("without recently used emojis the list has no line; a character the set does not hold stays in the"
            + " model's list and shows no row")
    void noLineWithoutRecentlyUsed() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = openView(host);
        emojiButton(view).fire();
        layOutPicker(view);

        assertEquals(EmojiSet.standard().emojis(), list(view).getItems());
        assertEquals(List.of(), linesUnder(view), "a line without recently used emojis");

        key(view, KeyCode.ESCAPE);
        host.model.getRecentEmojis().setAll(FOX);
        emojiButton(view).fire();
        layOutPicker(view);

        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "a row for the fox");
        assertEquals(List.of(), linesUnder(view), "a line for the fox");

        key(view, KeyCode.ESCAPE);
        host.model.getRecentEmojis().setAll(FOX, ROCKET);
        emojiButton(view).fire();
        layOutPicker(view);

        assertEquals("rocket", shownNames(view).getFirst());
        assertEquals(setNamesWithout("rocket"), shownNames(view).subList(1, list(view).getItems().size()));
        assertEquals(List.of(0), linesUnder(view));
        assertEquals(List.of(FOX, ROCKET), host.model.getRecentEmojis(), "the model's list changed");
    }

    @Test
    @DisplayName("at most 8 recently used emojis stand on top, the first 8 of the model's list that the set holds, each"
            + " once; one further back stands at its place among the others")
    void atMostEightOnTop() {
        ChatTestHost host = new ChatTestHost();
        host.model.getRecentEmojis().setAll(ROCKET, FIRE, ROCKET, FOX, HEART, STAR, TADA, BULB, LOCK, X, WARNING);
        ChatView view = openView(host);

        emojiButton(view).fire();
        layOutPicker(view);

        List<String> names = shownNames(view);
        List<String> onTop = List.of("rocket", "fire", "heart", "star", "tada", "bulb", "lock", "x");
        assertEquals(onTop, names.subList(0, 8));
        assertEquals(setNamesWithout(onTop.toArray(String[]::new)), names.subList(8, names.size()), "the others");
        assertTrue(names.subList(8, names.size()).contains("warning"), "the ninth not among the others");
        assertEquals(List.of(7), linesUnder(view));
    }

    @Test
    @DisplayName("among the search's hits the recently used stand first, with the line while other hits follow, so"
            + " Enter takes the reader's usual one")
    void searchKeepsTheRecentlyUsedFirst() {
        ChatTestHost host = new ChatTestHost();
        host.model.getRecentEmojis().setAll(ROCKET, SMILE);
        ChatView view = openView(host);
        emojiButton(view).fire();

        searchFor(view, "sm");
        layOutPicker(view);
        assertEquals(List.of("smile", "slightly_smiling_face", "smiley"), shownNames(view), "sm");
        assertEquals(List.of(0), linesUnder(view), "the line with sm");

        clearSearch(view);
        searchFor(view, "ro");
        layOutPicker(view);
        assertEquals(List.of("rocket", "slightly_frowning_face"), shownNames(view), "ro");
        assertEquals(List.of(0), linesUnder(view), "the line with ro");
        searchFor(view, "c");
        layOutPicker(view);
        assertEquals(List.of("rocket"), shownNames(view), "roc");
        assertEquals(List.of(), linesUnder(view), "a line under the only hit");

        clearSearch(view);
        searchFor(view, "smiley");
        layOutPicker(view);
        assertEquals(List.of("smiley"), shownNames(view), "smiley");
        assertEquals(List.of(), linesUnder(view), "a line without a recently used hit");

        clearSearch(view);
        searchFor(view, "e");
        layOutPicker(view);
        assertEquals(List.of("rocket", "smile", "slightly_smiling_face"), shownNames(view).subList(0, 3), "e");
        assertEquals(List.of(1), linesUnder(view), "the line with e");

        clearSearch(view);
        searchFor(view, "sm");
        key(view, KeyCode.ENTER);
        assertEquals(SMILE, input(view).getText(), "the usual smile not inserted");
    }

    @Test
    @DisplayName("an inserted emoji goes to the front of the model's recently used, out of its place further back, a"
            + " character the set does not hold staying, in one change the host hears; one in front already changes"
            + " nothing")
    void insertingPutsTheEmojiInFront() {
        ChatTestHost host = new ChatTestHost();
        ObservableList<String> recent = host.model.getRecentEmojis();
        recent.setAll(ROCKET, FOX, HEART);
        List<List<String>> told = new ArrayList<>();
        recent.addListener((ListChangeListener<String>) change -> told.add(List.copyOf(change.getList())));
        ChatView view = openView(host);

        emojiButton(view).fire();
        searchFor(view, "fire");
        key(view, KeyCode.ENTER);
        assertEquals(List.of(FIRE, ROCKET, FOX, HEART), recent, "after the fire");

        emojiButton(view).fire();
        assertEquals(List.of("fire", "rocket", "heart"), shownNames(view).subList(0, 3));
        key(view, KeyCode.DOWN);
        key(view, KeyCode.DOWN);
        key(view, KeyCode.ENTER);
        assertEquals(List.of(HEART, FIRE, ROCKET, FOX), recent, "after the heart");

        emojiButton(view).fire();
        key(view, KeyCode.ENTER);
        assertEquals(List.of(HEART, FIRE, ROCKET, FOX), recent, "after the heart in front");

        assertEquals(FIRE + HEART + HEART, input(view).getText());
        assertEquals(List.of(List.of(FIRE, ROCKET, FOX, HEART), List.of(HEART, FIRE, ROCKET, FOX)), told,
                "what the host heard");
    }

    @Test
    @DisplayName("the picker keeps at most 8 recently used emojis in the model's list: a new one in front takes the"
            + " last one's place, also of a list the host filled longer, which even the one in front already cuts to"
            + " 8, in one change the host hears")
    void insertingKeepsAtMostEight() {
        ChatTestHost host = new ChatTestHost();
        ObservableList<String> recent = host.model.getRecentEmojis();
        recent.setAll(ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK, X);
        ChatView view = openView(host);

        emojiButton(view).fire();
        searchFor(view, ":smile:");
        key(view, KeyCode.ENTER);
        assertEquals(List.of(SMILE, ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK), recent, "after the smile");

        recent.setAll(ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK, X, WARNING, FOX);
        emojiButton(view).fire();
        searchFor(view, "x");
        key(view, KeyCode.ENTER);
        assertEquals(List.of(X, ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK), recent, "after the x");

        recent.setAll(ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK, X, WARNING, FOX);
        List<List<String>> told = new ArrayList<>();
        recent.addListener((ListChangeListener<String>) change -> told.add(List.copyOf(change.getList())));
        emojiButton(view).fire();
        key(view, KeyCode.ENTER);
        assertEquals(List.of(ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK, X), recent, "after the rocket in front");
        assertEquals(List.of(List.of(ROCKET, FIRE, HEART, STAR, TADA, BULB, LOCK, X)), told, "what the host heard");
    }

    @Test
    @DisplayName("a change of the model's recently used shows the next time the list opens, and leaves the open list"
            + " as it is")
    void changeShowsWhenTheListOpensNext() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = openView(host);
        emojiButton(view).fire();

        host.model.getRecentEmojis().setAll(FIRE);

        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "the open list changed");

        key(view, KeyCode.ESCAPE);
        emojiButton(view).fire();
        layOutPicker(view);

        assertEquals("fire", shownNames(view).getFirst());
        assertEquals(List.of(0), linesUnder(view));

        key(view, KeyCode.ESCAPE);
        host.model.getRecentEmojis().clear();
        emojiButton(view).fire();
        layOutPicker(view);

        assertEquals(EmojiSet.standard().emojis(), list(view).getItems(), "after the host emptied the list");
        assertEquals(List.of(), linesUnder(view));
    }

    @Test
    @DisplayName("with the recently used on top the list is as tall as its first 8 rows, the one with the line under"
            + " it among them, which show whole, and keeps that height while the search narrows it, also to hits"
            + " without the line; without them it is 8 rows tall again")
    void eightRowsWholeWithTheLine() {
        ChatTestHost host = new ChatTestHost();
        ChatView view = openView(host);
        emojiButton(view).fire();
        layOutPicker(view);
        ListView<Emoji> list = list(view);
        double withoutLine = list.getHeight();
        assertEquals(8 * row(view, 0).getHeight(), withoutLine, 0.5, "without the recently used");
        key(view, KeyCode.ESCAPE);

        host.model.getRecentEmojis().setAll(ROCKET, HEART);
        emojiButton(view).fire();
        layOutPicker(view);
        assertEquals(List.of(1), linesUnder(view));

        double rows = 0;
        for (int index = 0; index < 8; index++) {
            assertInSight(view, index);
            rows += row(view, index).getHeight();
        }
        assertEquals(row(view, 0).getHeight() + 1, row(view, 1).getHeight(), 0.5, "the row with the line");
        assertEquals(rows, list.getHeight(), 0.5, "not as tall as the first 8 rows");
        double height = list.getHeight();

        for (String searched : List.of("roc", "smile", "zebra")) {
            clearSearch(view);
            searchFor(view, searched);
            layOutPicker(view);

            assertEquals(height, list.getHeight(), 0.5, () -> "the height with " + searched);
        }

        key(view, KeyCode.ESCAPE);
        host.model.getRecentEmojis().clear();
        emojiButton(view).fire();
        layOutPicker(view);
        assertEquals(withoutLine, list.getHeight(), 0.5, "without the recently used again");
    }

    // --- Keys and mouse ----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Down and Up in the search field move the mark, from the first row to the last and no further, and"
            + " the marked row stays in sight")
    void arrowsMoveTheMark() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        layOutPicker(view);
        int last = list(view).getItems().size() - 1;

        key(view, KeyCode.UP);
        assertEquals(0, marked(view), "above the first row");
        key(view, KeyCode.DOWN);
        key(view, KeyCode.DOWN);
        key(view, KeyCode.UP);
        assertEquals(1, marked(view));

        for (int step = 0; step < last + 3; step++) {
            key(view, KeyCode.DOWN);
        }
        layOutPicker(view);
        assertEquals(last, marked(view), "below the last row");
        assertInSight(view, last);

        for (int step = 0; step < 10; step++) {
            key(view, KeyCode.UP);
        }
        layOutPicker(view);
        assertEquals(last - 10, marked(view));
        assertInSight(view, last - 10);
    }

    @Test
    @DisplayName("Enter inserts the marked emoji's character at the caret, the caret behind it; the list closes and"
            + " the text area has the focus")
    void enterInsertsAtTheCaret() {
        ChatView view = openView(new ChatTestHost());
        TextArea input = input(view);
        input.setText("Good morning");
        input.positionCaret(4);
        view.lookup(".chat-messages").requestFocus();
        emojiButton(view).fire();

        key(view, KeyCode.DOWN);
        key(view, KeyCode.ENTER);

        assertEquals("Good\uD83D\uDE00 morning", input.getText(), "the grinning face at the caret");
        assertEquals(6, input.getCaretPosition(), "the caret not behind the emoji");
        assertFalse(picker(view).isOpen(), "the list stayed open");
        assertSame(input, view.getScene().getFocusOwner(), "the focus not in the text area");
    }

    @Test
    @DisplayName("the emoji replaces the text the reader selected, the caret behind it")
    void replacesTheSelection() {
        ChatView view = openView(new ChatTestHost());
        TextArea input = input(view);
        input.setText("I like it");
        input.selectRange(6, 2);
        emojiButton(view).fire();

        key(view, KeyCode.ENTER);

        assertEquals("I \uD83D\uDE42 it", input.getText(), "the slightly smiling face over like");
        assertEquals(4, input.getCaretPosition());
        assertEquals(0, input.getSelection().getLength(), "a selection left");
    }

    @Test
    @DisplayName("Escape closes the list without inserting")
    void escapeClosesWithoutInserting() {
        ChatView view = openView(new ChatTestHost());
        type(view, "Hi");
        emojiButton(view).fire();
        key(view, KeyCode.DOWN);

        key(view, KeyCode.ESCAPE);

        assertFalse(picker(view).isOpen(), "the list stayed open");
        assertEquals("Hi", input(view).getText());
    }

    @Test
    @DisplayName("a single click on a row only marks it; a double click inserts its emoji and closes the list, the"
            + " focus in the text area")
    void clickMarksDoubleClickInserts() {
        ChatView view = openView(new ChatTestHost());
        TextArea input = input(view);
        emojiButton(view).fire();
        layOutPicker(view);

        clickRow(view, 3, 1);

        assertEquals(3, marked(view), "the smile not marked");
        assertTrue(picker(view).isOpen(), "a single click closed the list");
        assertEquals("", input.getText(), "a single click inserted");

        clickRow(view, 5, 2);

        assertEquals("\uD83D\uDE0A", input.getText(), "the blushing face not inserted");
        assertFalse(picker(view).isOpen(), "the list stayed open");
        assertSame(input, view.getScene().getFocusOwner(), "the focus not in the text area");
    }

    @Test
    @DisplayName("a screen reader hears the marked emoji's name while the caret stays in the search field: the field's"
            + " accessible help is the marked row's accessible text, following the keys, a click and the search, and"
            + " none without a hit")
    void screenReaderHearsTheMarkedEmoji() {
        ChatView view = openView(new ChatTestHost());
        emojiButton(view).fire();
        layOutPicker(view);
        TextField search = search(view);

        assertEquals("slightly smiling face", search.queryAccessibleAttribute(AccessibleAttribute.HELP), "opened");
        assertEquals(row(view, 0).getAccessibleText(), search.getAccessibleHelp());
        key(view, KeyCode.DOWN);
        assertEquals("grinning", search.queryAccessibleAttribute(AccessibleAttribute.HELP), "after Down");
        clickRow(view, 4, 1);
        assertEquals("laughing", search.queryAccessibleAttribute(AccessibleAttribute.HELP), "after a click");
        assertEquals(row(view, 4).getAccessibleText(), search.getAccessibleHelp());
        searchFor(view, ":roc");
        assertEquals("rocket", search.queryAccessibleAttribute(AccessibleAttribute.HELP), "after :roc");
        searchFor(view, "zebra");
        assertNull(search.getAccessibleHelp(), "without a hit");
        assertEquals("", search.queryAccessibleAttribute(AccessibleAttribute.HELP), "heard without a hit");
        clearSearch(view);
        assertEquals("slightly smiling face", search.queryAccessibleAttribute(AccessibleAttribute.HELP),
                "with every emoji again");
    }

    // --- Inserting ---------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("an inserted emoji counts as typed: the send button is on, onTyping hears the reader write, and the"
            + " room's draft keeps it while another room is open")
    void insertedAsTyped() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setShowMeOnline(true);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.view());
        new Sends(view);
        TestClock.on(view);
        Typings typings = new Typings(view);
        assertTrue(sendButton(view).isDisabled(), "the send button on for an empty input");

        emojiButton(view).fire();
        key(view, KeyCode.ENTER);

        assertFalse(sendButton(view).isDisabled(), "the send button off with an emoji");
        assertEquals(List.of(ChatViewTypingInputTest.typing(anna)), typings.calls());
        host.model.setOpenRoom(ben);
        relayOut(view);
        assertEquals("", input(view).getText(), "the emoji in Ben's room");
        host.model.setOpenRoom(anna);
        relayOut(view);
        assertEquals("\uD83D\uDE42", input(view).getText(), "the draft lost the emoji");
    }

    @Test
    @DisplayName("in Code and with a reply open the emoji goes into the text as in Text; Escape in the list leaves the"
            + " reply open")
    void inCodeAndInAReply() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "How was the trip?");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        new Sends(view);
        view.setOnReply(reply -> new CompletableFuture<>());
        relayOut(view);

        codeMode(view).setSelected(true);
        type(view, "// done ");
        emojiButton(view).fire();
        key(view, KeyCode.ENTER);
        assertEquals("// done \uD83D\uDE42", input(view).getText(), "in Code");

        textMode(view).setSelected(true);
        replyButton(view, "How was the trip?").fire();
        relayOut(view);
        input(view).setText("Great ");
        input(view).end();
        emojiButton(view).fire();
        key(view, KeyCode.ESCAPE);
        emojiButton(view).fire();
        key(view, KeyCode.DOWN);
        key(view, KeyCode.ENTER);

        assertEquals("Great \uD83D\uDE00", input(view).getText(), "in a reply");
        assertEquals("Reply to Anna", replyTitle(view), "the reply closed");
    }

    // --- Closing -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the list closes without inserting when the view's switch goes off, and when the smiley goes off with"
            + " the row, as without the connection")
    void closesWhenTheSmileyGoes() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        new Sends(view);

        emojiButton(view).fire();
        view.setEmojiPicker(false);

        assertFalse(picker(view).isOpen(), "open with the switch off");

        view.setEmojiPicker(true);
        relayOut(view);
        emojiButton(view).fire();
        host.model.setConnection(ChatConnection.notConnected());

        assertFalse(picker(view).isOpen(), "open without the connection");
        assertEquals("", input(view).getText());
    }

    // --- In a shown window -------------------------------------------------------------------------------------------

    @Test
    @DisplayName("in a shown window the list is a popup above the smiley, its left edge at the smiley's, the caret in"
            + " its search field, which keeps it while Down and a click mark a row; the window moving closes it")
    void popupAboveTheSmiley() {
        ChatView view = openView(new ChatTestHost());
        Stage window = new Stage();
        window.setScene(view.getScene());
        window.show();
        try {
            Button smiley = emojiButton(view);
            smiley.fire();
            Window popup = search(view).getScene().getWindow();

            assertTrue(popup.isShowing(), "no popup");
            Bounds button = smiley.localToScreen(smiley.getLayoutBounds());
            assertEquals(button.getMinY(), popup.getY() + popup.getHeight(), 1, "not above the smiley");
            assertEquals(button.getMinX(), popup.getX(), 1, "not at the smiley's left edge");
            assertSame(search(view), search(view).getScene().getFocusOwner(), "the caret not in the search field");
            key(view, KeyCode.DOWN);
            clickRow(view, 4, 1);
            assertEquals(4, marked(view));
            assertSame(search(view), search(view).getScene().getFocusOwner(), "the caret left the search field");

            window.setX(window.getX() + 40);

            assertFalse(picker(view).isOpen(), "open after the window moved");
            assertFalse(popup.isShowing(), "the popup stayed");
            assertEquals("", input(view).getText());
        } finally {
            window.hide();
        }
    }

    @Test
    @DisplayName("in a shown window the list closes without inserting when the window loses the focus")
    void closesWhenTheWindowLosesTheFocus() {
        ChatView view = openView(new ChatTestHost());
        Stage window = new Stage();
        window.setScene(view.getScene());
        Stage other = new Stage();
        other.setScene(new Scene(new StackPane(), 200, 100));
        window.show();
        try {
            waitUntil(window::isFocused, "the window never had the focus");
            emojiButton(view).fire();
            assertTrue(picker(view).isOpen());

            other.show();
            other.requestFocus();
            waitUntil(() -> !picker(view).isOpen(), "open after the window lost the focus");

            assertEquals("", input(view).getText());
        } finally {
            other.hide();
            window.hide();
        }
    }

    @Test
    @DisplayName("in a shown window a click outside the list closes it without inserting")
    void clickOutsideCloses() {
        ChatView view = openView(new ChatTestHost());
        Stage window = new Stage();
        window.setScene(view.getScene());
        window.show();
        try {
            waitUntil(window::isFocused, "the window never had the focus");
            emojiButton(view).fire();
            Bounds conversation = view.lookup(".chat-messages").localToScreen(
                    view.lookup(".chat-messages").getLayoutBounds());
            Robot robot = new Robot();

            robot.mouseMove(conversation.getMaxX() - 20, conversation.getMinY() + 20);
            robot.mouseClick(MouseButton.PRIMARY);
            waitUntil(() -> !picker(view).isOpen(), "open after a click outside");

            assertEquals("", input(view).getText());
        } finally {
            window.hide();
        }
    }

    @Test
    @DisplayName("in a shown window the list is as wide as its widest row, in Dark and in Light: every row's names and"
            + " smileys show whole beside the scroll bar, and no horizontal scroll bar shows; the popup narrows with"
            + " the rows when a convert switch changes while it is open")
    void fitsItsRowsInAShownWindow() {
        for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
            ThemeManager.setAppearance(appearance);
            ChatView view = openView(new ChatTestHost());
            Stage window = new Stage();
            window.setScene(view.getScene());
            window.show();
            try {
                // The window placed: its first moves would close the list again.
                waitUntil(window::isFocused, "the window never had the focus");
                pulses();
                emojiButton(view).fire();
                pulses();
                Window popup = search(view).getScene().getWindow();
                assertTrue(popup.isShowing(), "no popup");

                assertFitsItsRows(view, appearance + "");

                double popupWidth = popup.getWidth();
                view.setConvertSmileys(false);
                pulses();

                assertTrue(popup.isShowing(), "the popup closed");
                assertFitsItsRows(view, appearance + " without the smileys");
                assertTrue(popup.getWidth() < popupWidth - 10, () -> "the popup as wide as with the smileys: "
                        + popup.getWidth());
                assertEquals(search(view).getScene().getRoot().prefWidth(-1), popup.getWidth(), 1,
                        "the popup not as wide as the list");
            } finally {
                window.hide();
                ThemeManager.setAppearance(Appearance.DARK);
            }
        }
    }

    @Test
    @DisplayName("at a scale of the interface, near the right and the bottom edge of the screen, the list stays on it"
            + " above the smiley, and one taller than the screen scrolls to its last emoji")
    void staysOnTheScreenAtAScale() {
        for (double scale : new double[]{2, 3, 0.5}) {
            for (double listHeight : new double[]{Region.USE_COMPUTED_SIZE, 1200}) {
                InterfaceScale.setScale(scale);
                ChatView view = openView(new ChatTestHost());
                Stage window = new Stage();
                window.setScene(view.getScene());
                Rectangle2D screen = Screen.getPrimary().getVisualBounds();
                window.setWidth(300 * scale);
                window.setHeight(400 * Math.min(scale, 2));
                window.setX(screen.getMaxX() - window.getWidth());
                window.setY(screen.getMaxY() - window.getHeight());
                window.show();
                try {
                    waitUntil(window::isFocused, "the window never had the focus");
                    pulses();
                    list(view).setPrefHeight(listHeight);
                    emojiButton(view).fire();
                    pulses();

                    Node pane = list(view).getParent();
                    Bounds shown = pane.localToScreen(pane.getLayoutBounds());
                    String where = "at " + scale + ", a list " + listHeight + " high: " + shown;
                    assertTrue(picker(view).isOpen(), where);
                    assertTrue(new BoundingBox(-1, -1, screen.getWidth() + 2, screen.getHeight() + 2).contains(shown),
                            where);
                    Bounds smiley = emojiButton(view).localToScreen(emojiButton(view).getLayoutBounds());
                    if (listHeight < 0) {
                        assertEquals(smiley.getMinY(), shown.getMaxY(), 2, where);
                    } else if (scale > 1) {
                        assertEquals(screen.getHeight(), shown.getHeight(), 2, where);
                    }
                    Bounds searchField = search(view).localToScreen(search(view).getLayoutBounds());
                    assertTrue(shown.contains(searchField), where + " without its search field " + searchField);

                    for (int i = 1; i < list(view).getItems().size(); i++) {
                        key(view, KeyCode.DOWN);
                    }
                    pulses();
                    Node last = row(view, list(view).getItems().size() - 1);
                    Bounds lastRow = last.localToScreen(last.getLayoutBounds());
                    assertTrue(lastRow.getMaxY() <= shown.getMaxY() + 1, where + " cuts the last row " + lastRow);
                } finally {
                    window.hide();
                    InterfaceScale.reset();
                }
            }
        }
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /**
     * Lets the toolkit run its pulses for a moment, in which a shown window and its popups take their styles and their
     * layout as on the screen.
     */
    static void pulses() {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(150);
        while (System.nanoTime() < end) {
            ChatTestHost.fxEvents();
        }
    }

    /**
     * Asserts that the open list shows each of its rows whole: every row's names and smileys, as far as it shows them,
     * scrolled into sight, end left of the vertical scroll bar and are not cut off, no horizontal scroll bar shows, and
     * the list is as wide as its widest row beside the scroll bar.
     */
    static void assertFitsItsRows(ChatView view, String where) {
        ListView<Emoji> list = list(view);
        assertFalse(scrollBar(list, Orientation.HORIZONTAL).isVisible(),
                () -> where + ": a horizontal scroll bar at " + list.getWidth() + " px");
        ScrollBar vertical = scrollBar(list, Orientation.VERTICAL);
        assertTrue(vertical.isVisible(), where + ": the list does not scroll");
        List<String> cut = new ArrayList<>();
        double widest = 0;
        for (int index = 0; index < list.getItems().size(); index++) {
            list.scrollTo(index);
            relayOut(list);
            widest = Math.max(widest, row(view, index).prefWidth(-1));
            double right = list.sceneToLocal(vertical.localToScene(vertical.getLayoutBounds())).getMinX();
            for (String part : List.of(".chat-emoji-names", ".chat-emoji-smileys")) {
                Label label = (Label) shownNode(row(view, index), part);
                if (label == null) {
                    // A row leaves out its smileys while the view does not convert them.
                    continue;
                }
                double end = list.sceneToLocal(label.localToScene(label.getLayoutBounds())).getMaxX();
                if (label.isTextTruncated() || label.getWidth() < label.prefWidth(-1) - 0.5 || end > right + 0.5) {
                    cut.add(label.getText());
                }
            }
        }
        assertEquals(List.of(), cut, () -> where + ": cut off at " + list.getWidth() + " px");
        assertEquals(list.snappedLeftInset() + Math.ceil(widest) + vertical.getWidth() + list.snappedRightInset(),
                list.getWidth(), 1, where + ": not as wide as the widest row beside the scroll bar");
    }

    /** The list's scroll bar of an orientation. */
    static ScrollBar scrollBar(ListView<Emoji> list, Orientation orientation) {
        return (ScrollBar) list.lookupAll(".scroll-bar").stream()
                .filter(node -> ((ScrollBar) node).getOrientation() == orientation)
                .findFirst().orElseGet(() -> fail("no scroll bar " + orientation));
    }

    /** A view of a direct conversation with Anna, open and laid out, that sends through {@code onSend}. */
    private static ChatView openView(ChatTestHost host) {
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        new Sends(view);
        relayOut(view);
        return view;
    }

    /** The smiley in the input's row, as it shows. */
    static Button emojiButton(ChatView view) {
        return shownNode(view, ".chat-emoji") instanceof Button smiley ? smiley : fail("no smiley shown");
    }

    /** The list of the emojis, through the input's seam for tests: it shows as a popup only in a shown window. */
    static EmojiPicker picker(ChatView view) {
        return view.input().emojiPicker();
    }

    /** The search field on top of the list. */
    static TextField search(ChatView view) {
        return picker(view).search();
    }

    /** The list's rows. */
    static ListView<Emoji> list(ChatView view) {
        return picker(view).list();
    }

    /**
     * Styles and lays out the open list as its popup would: a shown popup takes its owner's stylesheets, so without a
     * window the test gives them to it.
     */
    static void layOutPicker(ChatView view) {
        Scene scene = list(view).getScene();
        ThemeManager.apply(scene);
        relayOut(scene.getRoot());
    }

    /** The style classes of a node and of every parent up to its scene's root, a popup's among them. */
    static List<String> styleClassesUpFrom(Node node) {
        List<String> classes = new ArrayList<>();
        for (Node at = node; at != null; at = at.getParent()) {
            classes.addAll(at.getStyleClass());
        }
        return classes;
    }

    /** Types a text into the search field behind what it holds, a character at a time, as the reader's keys do. */
    static void searchFor(ChatView view, String text) {
        TextField field = search(view);
        text.codePoints().forEach(character -> {
            field.end();
            field.replaceSelection(Character.toString(character));
        });
    }

    /** Deletes the search field's text, as the reader does with Ctrl+A and Backspace. */
    static void clearSearch(ChatView view) {
        TextField field = search(view);
        field.selectAll();
        field.deleteText(field.getSelection());
    }

    /** The first names of the emojis the list shows, in its order. */
    static List<String> shownNames(ChatView view) {
        return list(view).getItems().stream().map(emoji -> emoji.names().getFirst()).toList();
    }

    /** The first names of the library's set, in its order, but for the ones given. */
    static List<String> setNamesWithout(String... names) {
        List<String> left = List.of(names);
        return EmojiSet.standard().emojis().stream().map(emoji -> emoji.names().getFirst())
                .filter(name -> !left.contains(name)).toList();
    }

    /**
     * The indexes of the rows the list shows with a thin line under them, in order, once laid out: a stroke at the
     * bottom of the row's border, and none at its other sides.
     */
    @SuppressWarnings("unchecked")
    static List<Integer> linesUnder(ChatView view) {
        List<Integer> lines = new ArrayList<>();
        for (Node node : list(view).lookupAll(".chat-emoji-row")) {
            ListCell<Emoji> row = (ListCell<Emoji>) node;
            if (ChatTestHost.shown(row, list(view)) && !row.isEmpty() && row.getBorder() != null) {
                for (BorderStroke stroke : row.getBorder().getStrokes()) {
                    BorderWidths widths = stroke.getWidths();
                    if (widths.getBottom() > 0 && stroke.getBottomStroke() != Color.TRANSPARENT) {
                        assertEquals(List.of(0.0, 0.0, 1.0, 0.0), List.of(widths.getTop(), widths.getRight(),
                                widths.getBottom(), widths.getLeft()), "not a thin line under the row");
                        lines.add(row.getIndex());
                    }
                }
            }
        }
        lines.sort(null);
        return lines;
    }

    /** Presses a key without modifiers in the search field, where the caret is while the list is open. */
    static void key(ChatView view, KeyCode code) {
        Event.fireEvent(search(view), new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    /**
     * Clicks the row of an index in its middle as JavaFX delivers it, a press, a release and a click, once, or twice
     * for a double click, the second time with the click count 2.
     */
    static void clickRow(ChatView view, int index, int clicks) {
        ListCell<Emoji> row = row(view, index);
        Bounds bounds = sceneBounds(row);
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        for (int count = 1; count <= clicks; count++) {
            for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED,
                    MouseEvent.MOUSE_CLICKED)) {
                Event.fireEvent(row, new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, count, false, false,
                        false, false, type == MouseEvent.MOUSE_PRESSED, false, false, false, false, true, null));
            }
        }
    }

    /**
     * Lets the toolkit run, its events from the window system too, until a condition holds, for up to 5 seconds, as
     * a change of the focus between windows comes in later.
     */
    static void waitUntil(BooleanSupplier condition, String failure) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) {
                fail(failure);
            }
            ChatTestHost.fxEvents();
        }
    }

    /** The index of the marked row. */
    static int marked(ChatView view) {
        return list(view).getSelectionModel().getSelectedIndex();
    }

    /** Asserts that the row of an index lies whole inside the list, once laid out. */
    static void assertInSight(ChatView view, int index) {
        Bounds list = sceneBounds(list(view));
        Bounds row = sceneBounds(row(view, index));
        assertTrue(row.getMinY() >= list.getMinY() - 0.5 && row.getMaxY() <= list.getMaxY() + 0.5,
                () -> "row " + index + " at " + row + " out of the list at " + list);
    }

    /** The colour a label's text shows in: its text's fill, which the theme sets inside a list's cell. */
    static Paint textFill(Node label) {
        return ((Text) label.lookup(".text")).getFill();
    }

    /** The row of the list that shows the item of an index, once the list is laid out. */
    @SuppressWarnings("unchecked")
    static ListCell<Emoji> row(ChatView view, int index) {
        for (Node node : list(view).lookupAll(".chat-emoji-row")) {
            ListCell<Emoji> cell = (ListCell<Emoji>) node;
            if (cell.isVisible() && cell.getIndex() == index) {
                return cell;
            }
        }
        return fail("no row of " + index + " shown");
    }
}
