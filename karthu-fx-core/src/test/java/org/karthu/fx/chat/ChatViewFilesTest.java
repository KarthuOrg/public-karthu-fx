package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.cardTexts;
import static org.karthu.fx.chat.ChatTestHost.file;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.markdown;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewUploadsTest.decimalPoint;

/**
 * Files in the chat view through its public interface, driven by a small test host in a themed scene that is never
 * shown: the file cards of messages that carry a file, the paperclip, and files dropped onto the conversation. The
 * tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewFilesTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("a message with a file shows a file card in its bubble: the type's icon, the name, the size and the"
            + " type")
    void messageWithAFile() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.share(room, file("Projektplan-v3.pdf", 18_000_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region card = card(view, "Projektplan-v3.pdf");

        assertNotNull(shownNode(card, ".chat-file-icon"), "no icon");
        assertEquals("Projektplan-v3.pdf", text(card, ".chat-file-name"));
        assertEquals("18 MB, application/pdf", text(card, ".chat-file-info"));
    }

    @ParameterizedTest(name = "{0} bytes: {1}")
    @CsvSource({
            "0, 0 B",
            "512, 512 B",
            "999, 999 B",
            "1000, 1 KB",
            "1500, 1.5 KB",
            "18000, 18 KB",
            "999600, 1 MB",
            "4800000, 4.8 MB",
            "18000000, 18 MB",
            "1400000000, 1.4 GB",
            "9800000000, 9.8 GB",
            "50000000000, 50 GB",
            "2500000000000, 2.5 TB"
    })
    @DisplayName("the card shows a file's size in steps of a thousand, below 10 of a unit with one decimal; a file"
            + " without a type shows its size alone")
    void sizes(long bytes, String expected) {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.share(room, file("data.bin", bytes, null, host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        assertEquals(expected, decimalPoint(text(card(view, "data.bin"), ".chat-file-info")));
    }

    @Test
    @DisplayName("a message with a file and a text shows the file's card and the text under it")
    void fileWithAText() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = file("Projektplan-v3.pdf", 18_000_000, "application/pdf", host.anna);
        room.getMessages().add(new ChatMessage(1, host.anna, plan.getSharedAt(), ChatTestHost.text("The **new** plan"),
                plan));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Region card = card(view, "The **new** plan");

        assertEquals("Projektplan-v3.pdf", text(card, ".chat-file-name"));
        Bounds file = sceneBounds(shownNode(card, ".chat-file"));
        Bounds text = sceneBounds(markdown(card));
        assertTrue(text.getMinY() >= file.getMaxY() - 0.5, "the text is not under the file");
        assertTrue(sceneBounds(shownNode(card, ".chat-bubble")).getMaxY() >= text.getMaxY() - 0.5,
                "the bubble does not hold the text");
    }

    @Test
    @DisplayName("a deleted message with a file shows its placeholder without the file; an unreadable one says so")
    void deletedAndUnreadableFiles() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatMessage deleted = host.share(room, file("Old.pdf", 1_000, "application/pdf", host.anna));
        ChatMessage locked = host.share(room, file("Locked.pdf", 1_000, "application/pdf", host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        deleted.setDeletedAt(ChatTestHost.today(9, 30));
        locked.setReadable(false);
        relayOut(view);

        assertEquals(List.of("Deleted at 09:30", "This device cannot read this message yet."), cardTexts(view));
        assertNull(shownNode(view, ".chat-file"), "a file shows");
    }

    @Test
    @DisplayName("the icon tells the type: a picture, a PDF and a file of no known type look different")
    void iconsByType() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.share(room, file("Whiteboard.jpg", 4_800_000, "image/jpeg", host.anna));
        host.share(room, file("Plan.pdf", 18_000_000, "application/pdf", host.anna));
        host.share(room, file("data.bin", 1_000, null, host.anna));
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.view());

        Set<Ikon> icons = Set.of(icon(card(view, "Whiteboard.jpg")).getIconCode(),
                icon(card(view, "Plan.pdf")).getIconCode(), icon(card(view, "data.bin")).getIconCode());

        assertEquals(3, icons.size(), "two types share an icon");
    }

    @Test
    @DisplayName("a file of a message shows its transfer while it waits or moves, as an upload does, with Cancel")
    void fileOfAMessageMoves() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        ChatFile plan = file("Plan.pdf", 18_000_000, "application/pdf", host.anna);
        host.share(room, plan);
        host.model.setOpenRoom(room);
        ChatView view = laidOut(host.viewSendingFiles());

        plan.setTransfer(new ChatTransfer.Moving(9_000_000, 18_000_000, 3_000_000, Duration.ofSeconds(3)));
        relayOut(view);
        Region card = card(view, "Plan.pdf");

        assertEquals("9 MB of 18 MB, 3 MB/s, 3 s left", text(card, ".chat-file-info"));
        Button cancel = (Button) shownNode(card, ".chat-file-cancel");
        cancel.fire();
        assertEquals(List.of(plan), host.cancelled);

        plan.setTransfer(new ChatTransfer.Done());
        relayOut(view);
        assertEquals("18 MB, application/pdf", text(card, ".chat-file-info"));
        assertNull(shownNode(card, ".chat-file-cancel"));
    }

    // --- What the view shows -----------------------------------------------------------------------------------------

    /** The text of the shown label of a style class inside a parent. */
    static String text(Parent parent, String selector) {
        Node node = shownNode(parent, selector);
        return node instanceof Label label ? label.getText() : fail("no label shown of " + selector);
    }

    /** The icon of a file card. */
    static FontIcon icon(Region card) {
        Node node = shownNode(card, ".chat-file-icon");
        return node instanceof FontIcon icon ? icon : fail("no file icon shown");
    }
}
