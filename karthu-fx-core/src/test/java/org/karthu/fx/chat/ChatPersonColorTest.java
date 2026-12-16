package org.karthu.fx.chat;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.TreeCell;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.theme.Appearance;
import org.karthu.fx.theme.ThemeManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.karthu.fx.chat.ChatTestHost.avatar;
import static org.karthu.fx.chat.ChatTestHost.avatarFill;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;

/**
 * A person's own colour on her circle, through the public interface of the chat list and the chat view on one model,
 * in themed scenes that are never shown: the circle in the chosen colour on every avatar of the person, the list's
 * rows, the reader's bar, the cards and the header; the initials black on a light colour and white on a dark one; a
 * change or a clearing of the colour redrawing every circle at once; the same colour in both appearances; and the
 * automatic colour of a person without a chosen one.
 */
@ExtendWith(OnFxThread.class)
class ChatPersonColorTest {

    /** A light yellow, on which black initials read better than white ones. */
    private static final Color LIGHT = Color.web("#F4D03F");
    /** A dark blue, on which white initials read better than black ones. */
    private static final Color DARK = Color.web("#1B2A4A");

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a person's chosen colour fills every circle of hers, in the list's row, beside her messages and in"
            + " the header, and the reader's in the reader's bar, her own cards and the personal room's row; a person"
            + " without one keeps the automatic colour")
    void chosenColourOnEveryCircle() {
        Scenes scenes = new Scenes(new ChatTestHost());
        scenes.host.anna.setColor(LIGHT);
        scenes.host.me.setColor(DARK);
        relayOut(scenes.list);
        relayOut(scenes.view);

        assertEquals(LIGHT, fill(scenes.row("Anna")), "Anna's row");
        assertEquals(LIGHT, avatarFill(avatar(card(scenes.view, "Hello Lena"))), "Anna's card");
        assertEquals(LIGHT, avatarFill(avatar(header(scenes.view))), "the header");
        assertEquals(DARK, fill(scenes.list.lookup(".chat-me")), "the reader's bar");
        assertEquals(DARK, avatarFill(avatar(card(scenes.view, "Hi Anna"))), "the reader's card");
        assertEquals(DARK, fill(scenes.row("Notes")), "the personal room's row");

        Paint bens = fill(scenes.row("Ben"));
        assertNotEquals(LIGHT, bens);
        assertNotEquals(DARK, bens);
        assertTrue(automatic(avatarOf(scenes.row("Ben"))), "Ben keeps his automatic colour");
        assertFalse(automatic(avatarOf(scenes.row("Anna"))), "no automatic colour class beside the chosen colour");
    }

    @Test
    @DisplayName("the initials are black on a light chosen colour and white on a dark one, in the list and in the view")
    void initialsFollowTheBrightness() {
        Scenes scenes = new Scenes(new ChatTestHost());
        scenes.host.anna.setColor(LIGHT);
        scenes.host.me.setColor(DARK);
        relayOut(scenes.list);
        relayOut(scenes.view);

        assertEquals(Color.BLACK, initialsFill(scenes.row("Anna")), "Anna's row");
        assertEquals(Color.BLACK, initialsFill(avatar(card(scenes.view, "Hello Lena"))), "Anna's card");
        assertEquals(Color.BLACK, initialsFill(avatar(header(scenes.view))), "the header");
        assertEquals(Color.WHITE, initialsFill(scenes.list.lookup(".chat-me")), "the reader's bar");
        assertEquals(Color.WHITE, initialsFill(avatar(card(scenes.view, "Hi Anna"))), "the reader's card");
        assertEquals(Color.WHITE, initialsFill(scenes.row("Ben")), "Ben's automatic colour");
    }

    @Test
    @DisplayName("choosing, changing and clearing the colour while the chat shows redraws every circle of the person at"
            + " once, and clearing brings back the automatic colour with white initials")
    void changeRedrawsEveryCircle() {
        Scenes scenes = new Scenes(new ChatTestHost());
        Paint automatic = fill(scenes.row("Anna"));
        assertNull(scenes.host.anna.getColor(), "automatic by default");

        scenes.host.anna.setColor(DARK);
        relayOut(scenes.list);
        relayOut(scenes.view);
        assertEquals(List.of(DARK, DARK, DARK), annasFills(scenes));

        scenes.host.anna.setColor(LIGHT);
        relayOut(scenes.list);
        relayOut(scenes.view);
        assertEquals(List.of(LIGHT, LIGHT, LIGHT), annasFills(scenes));
        assertEquals(Color.BLACK, initialsFill(avatar(card(scenes.view, "Hello Lena"))));

        scenes.host.anna.setColor(null);
        relayOut(scenes.list);
        relayOut(scenes.view);
        assertEquals(List.of(automatic, automatic, automatic), annasFills(scenes));
        assertEquals(Color.WHITE, initialsFill(avatar(card(scenes.view, "Hello Lena"))));
        assertEquals(Color.WHITE, initialsFill(scenes.row("Anna")));
    }

    @Test
    @DisplayName("a chosen colour and its initials are the same in Light as in Dark")
    void sameInBothAppearances() {
        try {
            for (Appearance appearance : List.of(Appearance.DARK, Appearance.LIGHT)) {
                ThemeManager.setAppearance(appearance);
                Scenes scenes = new Scenes(new ChatTestHost());
                scenes.host.anna.setColor(LIGHT);
                scenes.host.me.setColor(DARK);
                relayOut(scenes.list);
                relayOut(scenes.view);

                assertEquals(List.of(LIGHT, LIGHT, LIGHT), annasFills(scenes), appearance.toString());
                assertEquals(Color.BLACK, initialsFill(avatar(card(scenes.view, "Hello Lena"))), appearance.toString());
                assertEquals(Color.WHITE, initialsFill(scenes.list.lookup(".chat-me")), appearance.toString());
            }
        } finally {
            ThemeManager.setAppearance(Appearance.DARK);
        }
    }

    @Test
    @DisplayName("the colour shows without its opacity: a translucent colour fills the circle opaque")
    void opaqueCircle() {
        Scenes scenes = new Scenes(new ChatTestHost());
        scenes.host.anna.setColor(Color.color(0.2, 0.4, 0.6, 0.3));
        relayOut(scenes.view);

        assertEquals(Color.web("#336699"), avatarFill(avatar(card(scenes.view, "Hello Lena"))));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /**
     * A chat list and a chat view on one model: Anna's direct room, open, with a message of hers and one of the
     * reader's, Ben's direct room and the reader's personal room <i>Notes</i>.
     */
    private static final class Scenes {

        final ChatTestHost host;
        final ChatList list;
        final ChatView view;

        Scenes(ChatTestHost host) {
            this.host = host;
            ChatRoom anna = host.direct(host.anna);
            host.write(anna, host.anna, "Hello Lena");
            host.write(anna, host.me, "Hi Anna");
            host.direct(host.ben);
            host.personal();
            host.model.setOpenRoom(anna);
            list = ChatListTest.laidOut(new ChatList(host.model));
            view = laidOut(host.view());
        }

        TreeCell<?> row(String title) {
            return ChatListTest.row(list, title);
        }
    }

    /** The fills of Anna's circles: in her row, beside her message and in the header. */
    private static List<Paint> annasFills(Scenes scenes) {
        return List.of(fill(scenes.row("Anna")), avatarFill(avatar(card(scenes.view, "Hello Lena"))),
                avatarFill(avatar(header(scenes.view))));
    }

    private static Parent header(ChatView view) {
        return (Parent) view.lookup(".chat-header");
    }

    private static Region avatarOf(Node parent) {
        return (Region) parent.lookup(".chat-avatar");
    }

    /** The fill of the circle of the avatar inside a row or a bar. */
    private static Paint fill(Node parent) {
        return avatarFill(avatarOf(parent));
    }

    /** The colour the initials of the avatar inside a node are drawn in. */
    private static Paint initialsFill(Node parent) {
        return ((Text) parent.lookup(".chat-initials .text")).getFill();
    }

    /** Whether an avatar carries one of the automatic colour classes. */
    private static boolean automatic(Region avatar) {
        return avatar.getStyleClass().stream().anyMatch(styleClass -> styleClass.matches("chat-avatar-[1-8]"));
    }
}
