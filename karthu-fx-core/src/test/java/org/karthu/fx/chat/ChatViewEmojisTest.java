package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.markdown.MarkdownView;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.cards;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;

/**
 * Emojis in the cards of the chat view, typed with letters and marks too, driven by a small test host in a themed scene
 * that is never shown: what a message shows, the switches of the view, and what stays as typed.
 */
@ExtendWith(OnFxThread.class)
class ChatViewEmojisTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a message shows a typed smiley, an emoji's name and an emoji's character as emojis")
    void inAMessage() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.write(room, host.anna, "Hello :-) :rocket: \uD83D\uDE80");
        host.model.setOpenRoom(room);

        ChatView view = laidOut(host.view());

        assertEquals(List.of("slightly smiling face", "rocket", "rocket"), emojis(cards(view).getFirst()));
    }

    @Test
    @DisplayName("smileys and names each show as typed while the view does not convert them, also in the cards shown"
            + " as it changes, and the newest message stays at the bottom")
    void switches() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        for (int i = 0; i < 20; i++) {
            host.write(room, host.anna, "Message " + i + " :-)");
        }
        host.write(room, host.me, "Hello :-) :rocket: \uD83D\uDE80");
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());
        settle(view);
        assertTrue(view.isConvertSmileys(), "smileys by default");
        assertTrue(view.isConvertEmojiNames(), "names by default");

        view.setConvertSmileys(false);
        settle(view);
        assertEquals(List.of("rocket", "rocket"), emojis(cards(view).getLast()));
        assertEquals(List.of(), emojis(cards(view).get(cards(view).size() - 2)));
        view.setConvertEmojiNames(false);
        settle(view);
        assertEquals(List.of("rocket"), emojis(cards(view).getLast()));
        double bottom = sceneBounds(cards(view).getLast()).getMaxY();

        view.convertSmileysProperty().set(true);
        view.convertEmojiNamesProperty().set(true);
        settle(view);
        assertEquals(List.of("slightly smiling face", "rocket", "rocket"), emojis(cards(view).getLast()));
        assertEquals(bottom, sceneBounds(cards(view).getLast()).getMaxY(), 1, "the newest message moved");
    }

    @Test
    @DisplayName("a secret's label, a file's name, a person's name and a room's title keep a smiley and a name as typed")
    void namesStayAsTyped() {
        ChatTestHost host = new ChatTestHost();
        host.anna.setDisplayName("Anna :-) :x:");
        ChatRoom room = host.group("Team :-) :rocket:", host.anna);
        host.secret(room, host.anna, "WLAN :-) :rocket:", ":-)");
        host.share(room, ChatTestHost.file("Plan :-) :rocket:.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);

        ChatView view = laidOut(host.view());

        assertEquals("WLAN :-) :rocket:", ChatViewSecretsTest.label(cards(view).getFirst()));
        assertEquals(0, view.lookupAll(".markdown-emoji").size(), "an emoji in a name");
        assertEquals("Anna :-) :x:", ChatTestHost.shownText(cards(view).getFirst(), ".chat-name"));
        assertEquals("Team :-) :rocket:", ChatTestHost.shownText(view, ".chat-title"));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The names of the emojis a card's text shows, from left to right, as a screen reader hears them. */
    private static List<String> emojis(Region card) {
        MarkdownView text = markdown(card);
        return text.lookupAll(".markdown-emoji").stream()
                .sorted((one, other) -> Double.compare(sceneBounds(one).getMinX(), sceneBounds(other).getMinX()))
                .map(Node::getAccessibleText).toList();
    }
}
