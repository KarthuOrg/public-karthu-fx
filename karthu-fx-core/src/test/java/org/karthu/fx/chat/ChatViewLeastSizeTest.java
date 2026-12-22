package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.card;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewFilesTabTest.tab;

/**
 * The chat view's least size through its public interface, driven by a small test host in a themed scene that is never
 * shown: the view needs the room of what it shows, the header with the page of the selected tab, or the text that asks
 * for a room, and below them the input with its notices. Neither the hidden page nor the frame of dragged files keeps
 * room for itself, so a window around the view can become as low as what shows needs, and a drag never makes the view
 * need more. The tests run on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewLeastSizeTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("at its least height on the tab Chat the conversation gets its own least, a message of one line in"
            + " sight, none kept for the hidden files")
    void chatTabNeedsTheConversation() {
        ChatView view = laidOut(openRoom(new ChatTestHost()).view());

        lowest(view);

        Region messages = shown(view, ".chat-messages");
        assertEquals(messages.minHeight(-1), messages.getHeight(), 0.5, "the conversation's height");
        Bounds list = sceneBounds(messages);
        Bounds newest = sceneBounds(card(view, "Dinner at seven?"));
        assertTrue(newest.getMinY() >= list.getMinY() - 0.5 && newest.getMaxY() <= list.getMaxY() + 0.5,
                "the newest message at " + newest + " out of sight in the list at " + list);
        assertWhole(view, ".chat-header");
        assertWhole(view, ".chat-input");
    }

    @Test
    @DisplayName("at its least height on the tab Files the files get their own least, none kept for the conversation")
    void filesTabNeedsTheFiles() {
        ChatView view = laidOut(openRoom(new ChatTestHost()).view());
        tab(view, "Files").fire();
        relayOut(view);

        lowest(view);

        Region files = shown(view, ".chat-files");
        assertEquals(files.minHeight(-1), files.getHeight(), 0.5, "the files' height");
        assertWhole(view, ".chat-header");
        assertWhole(view, ".chat-files");
    }

    @Test
    @DisplayName("the least height follows the tab, in an empty room too: back on Chat the files no longer count,"
            + " back on Files the input")
    void leastHeightFollowsTheTab() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.group("Family", host.anna, host.ben));
        ChatView view = laidOut(host.view());
        double onChat = view.minHeight(ChatTestHost.WIDTH);
        tab(view, "Files").fire();
        relayOut(view);
        double onFiles = view.minHeight(ChatTestHost.WIDTH);

        tab(view, "Chat").fire();
        relayOut(view);
        assertEquals(onChat, view.minHeight(ChatTestHost.WIDTH), 0.5, "the least height back on Chat");

        tab(view, "Files").fire();
        relayOut(view);
        assertEquals(onFiles, view.minHeight(ChatTestHost.WIDTH), 0.5, "the least height back on Files");
    }

    @Test
    @DisplayName("the least size follows the open room: none open needs the text, a room its header and input")
    void leastSizeFollowsTheRoom() {
        ChatTestHost host = openRoom(new ChatTestHost());
        ChatRoom room = host.model.getOpenRoom();
        ChatView view = laidOut(host.view());
        double withRoom = view.minHeight(ChatTestHost.WIDTH);

        host.model.setOpenRoom(null);
        relayOut(view);
        assertEquals(shown(view, ".chat-no-room").minHeight(-1), view.minHeight(ChatTestHost.WIDTH), 0.5,
                "the least height without a room");

        host.model.setOpenRoom(room);
        relayOut(view);
        assertEquals(withRoom, view.minHeight(ChatTestHost.WIDTH), 0.5, "the least height with the room again");
    }

    @Test
    @DisplayName("without an open room the view needs only the text that asks for one")
    void noRoomNeedsItsText() {
        ChatView view = laidOut(new ChatTestHost().view());

        Region noRoom = shown(view, ".chat-no-room");
        assertEquals(noRoom.minHeight(-1), view.minHeight(-1), 0.5, "the least height");
        assertTrue(view.minWidth(-1) <= Math.ceil(noRoom.minWidth(-1)),
                "the least width " + view.minWidth(-1) + " needs more than the text's " + noRoom.minWidth(-1));
    }

    @Test
    @DisplayName("a drag of files leaves the least size as it was; the frame takes the room's place, cut at its edges")
    void dragNeedsNoRoom() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatView view = laidOut(openRoom(host).view());
        view.setOnSendFiles((room, paths) -> { });
        double leastWidth = view.minWidth(-1);
        double leastHeight = view.minHeight(-1);
        lowest(view);
        List<Path> files = new ArrayList<>();
        for (String name : List.of("Plan.pdf", "Notes.txt", "Photo.jpg", "Song.mp3", "Map.png", "Menu.pdf")) {
            files.add(Files.createFile(folder.resolve(name)));
        }

        assertTrue(view.fileAttaching().dragOver(files), "the drop would attach");
        relayOut(view);

        assertEquals(leastWidth, view.minWidth(-1), 0.5, "the least width during the drag");
        assertEquals(leastHeight, view.minHeight(-1), 0.5, "the least height during the drag");
        Region frame = shown(view, ".chat-drop-frame");
        Region content = shown(view, ".chat-drop-content");
        Region room = shown(view, ".chat-room");
        assertEquals(sceneBounds(room), sceneBounds(frame), "the frame lies over the room");
        assertTrue(content.getHeight() > frame.getHeight(), "the names need more than the low view has");
        Node edges = frame.getClip();
        assertNotNull(edges, "the frame cuts at its edges");
        assertEquals(frame.getLayoutBounds(), edges.getLayoutBounds(), "where the frame cuts");
        assertWhole(view, ".chat-input");
    }

    /** Opens a group of the reader, Anna and Ben with a few messages. */
    private static ChatTestHost openRoom(ChatTestHost host) {
        ChatRoom room = host.group("Family", host.anna, host.ben);
        host.write(room, host.anna, "Hello");
        host.write(room, host.ben, "Hi Anna");
        host.write(room, host.me, "Dinner at seven?");
        host.model.setOpenRoom(room);
        return host;
    }

    /** Lays the view out again, at the host's width and its least height at that width. */
    private static void lowest(ChatView view) {
        laidOut(view, ChatTestHost.WIDTH, view.minHeight(ChatTestHost.WIDTH));
        assertEquals(view.minHeight(ChatTestHost.WIDTH), view.getHeight(), 0.5, "the view's height");
    }

    /** The shown region of a style class in the view. */
    private static Region shown(ChatView view, String selector) {
        if (shownNode(view, selector) instanceof Region region) {
            return region;
        }
        return fail("nothing shown of " + selector);
    }

    /** Checks that the view shows the region of a style class whole, at no less than its least height. */
    private static void assertWhole(ChatView view, String selector) {
        Region region = shown(view, selector);
        Bounds inView = sceneBounds(view);
        Bounds bounds = sceneBounds(region);
        assertTrue(bounds.getMinY() >= inView.getMinY() - 0.5 && bounds.getMaxY() <= inView.getMaxY() + 0.5,
                selector + " at " + bounds + " outside the view at " + inView);
        assertTrue(region.getHeight() >= region.minHeight(region.getWidth()) - 0.5,
                selector + " lower than its least: " + region.getHeight());
    }
}
