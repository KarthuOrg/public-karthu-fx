package org.karthu.fx.chat;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.chat.ChatViewInputTest.Sends;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.sceneBounds;
import static org.karthu.fx.chat.ChatTestHost.settle;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedTiles;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.strip;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.stripTitle;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.type;

/**
 * The strip of the attached files by the group card's rules, through the chat view's public interface, driven by a
 * small test host in a themed scene that is never shown: a tile per file up to the view's tile limit, above it the
 * head with <i>Show all 7 files</i>, which unfolds the tiles in a scroll area, and a thumbnail on the tile of an image.
 * The files come through the drop, the seam of {@link ChatViewSendingFilesTest}. The tests run on the JavaFX thread, as
 * the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewAttachmentStripTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    // --- Many files --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("up to the tile limit, 6 unless set, the strip shows a tile per file; above it the head and Show all"
            + " 7 files, the group card's link, and no tile")
    void tilesUpToTheLimit() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());

        view.fileAttaching().drop(files(6));
        relayOut(view);

        assertEquals(6, attachedTiles(view).size());
        assertNull(toggle(view), "a link up to the limit");

        view.fileAttaching().drop(files(7));
        relayOut(view);

        assertEquals(List.of(), attachedTiles(view), "tiles above the limit");
        assertEquals("7 files to send", stripTitle(view));
        assertEquals("Show all 7 files", toggle(view).getText());
    }

    @Test
    @DisplayName("Show all 20 files unfolds the tiles in a scroll area of at most three rows, which scrolls to the"
            + " others; Show fewer folds them again")
    void showAllAndFewer() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        view.fileAttaching().drop(files(20));
        relayOut(view);

        toggle(view).fire();
        relayOut(view);

        assertEquals("Show fewer", toggle(view).getText());
        ScrollPane scroll = (ScrollPane) shownNode(strip(view), ".chat-attachments-scroll");
        List<Region> tiles = attachedTiles(view);
        assertEquals(20, tiles.size());
        double tile = tiles.getFirst().getHeight();
        double rows = (scroll.getViewportBounds().getHeight() + 6) / (tile + 6);
        assertEquals(3, rows, 0.2, "the rows the scroll area shows");
        assertTrue(sceneBounds(scroll).getMaxY() <= sceneBounds(toggle(view)).getMinY(), "the link above the tiles");
        assertTrue(sceneBounds(strip(view)).getMaxY() <= sceneBounds(input(view)).getMinY(),
                "the strip covers the text");

        toggle(view).fire();
        relayOut(view);

        assertEquals(List.of(), attachedTiles(view), "the tiles stay unfolded");
        assertNull(shownNode(strip(view), ".chat-attachments-scroll"));
        assertEquals("Show all 20 files", toggle(view).getText());
    }

    @Test
    @DisplayName("a tile limit below 0 counts as 0, a new limit applies at once, and the texts of the link are the"
            + " group card's")
    void limitAndTexts() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        ChatTexts texts = host.model.getTexts();
        texts.setFileGroupShowAllText("Alle {0} Dateien zeigen");
        texts.setFileGroupShowFewerText("Weniger zeigen");
        view.fileAttaching().drop(files(3));

        view.setGroupTileLimit(-2);
        relayOut(view);

        assertEquals(List.of(), attachedTiles(view));
        assertEquals("Alle 3 Dateien zeigen", toggle(view).getText());
        toggle(view).fire();
        assertEquals("Weniger zeigen", toggle(view).getText());

        view.setGroupTileLimit(3);
        relayOut(view);

        assertEquals(3, attachedTiles(view).size());
        assertNull(toggle(view), "a link up to the limit");
        assertNull(shownNode(strip(view), ".chat-attachments-scroll"), "a scroll area up to the limit");
    }

    @Test
    @DisplayName("whether the strip is unfolded belongs to the room's draft: another room's strip shows folded, and the"
            + " unfolded strip is back when the reader returns")
    void unfoldedPerRoom() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSendingFiles());
        view.fileAttaching().drop(files(8));
        relayOut(view);
        toggle(view).fire();

        host.model.setOpenRoom(ben);
        view.fileAttaching().drop(files(7));
        relayOut(view);

        assertEquals("Show all 7 files", toggle(view).getText(), "Ben's strip unfolded with Anna's");

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals("Show fewer", toggle(view).getText(), "Anna's strip folded");
        assertEquals(8, attachedTiles(view).size());
    }

    @Test
    @DisplayName("the strip folds again once its files are sent, also in a room the reader left meanwhile, and once"
            + " they are all taken back")
    void foldsWhenSentOrTakenBack() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSendingFiles());
        Sends sends = new Sends(view);
        view.fileAttaching().drop(files(7));
        relayOut(view);
        toggle(view).fire();

        press(view, KeyCode.ENTER);
        view.fileAttaching().drop(files(7));
        relayOut(view);

        assertEquals("Show all 7 files", toggle(view).getText(), "the strip stays unfolded after sending");

        toggle(view).fire();
        type(view, "For Anna");
        press(view, KeyCode.ENTER);
        host.model.setOpenRoom(ben);
        sends.last().stage().complete(null);
        settle(view);
        host.model.setOpenRoom(anna);
        view.fileAttaching().drop(files(7));
        relayOut(view);

        assertEquals(2, host.sentFiles.size());
        assertEquals("Show all 7 files", toggle(view).getText(), "the strip stays unfolded after sending meanwhile");

        toggle(view).fire();
        relayOut(view);
        for (Region tile : attachedTiles(view)) {
            ((Button) shownNode(tile, ".chat-file-tile-remove")).fire();
        }
        view.fileAttaching().drop(files(7));
        relayOut(view);

        assertEquals("Show all 7 files", toggle(view).getText(), "the strip stays unfolded after taking all back");
    }

    // --- Thumbnails --------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("an image shows a thumbnail scaled from its file in place of the type's icon, loaded in the"
            + " background, inside the tile; a file that cannot be read as an image keeps the icon, as does a file"
            + " of another type")
    void thumbnails() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        Path beach = Files.write(folder.resolve("Beach.PNG"), Base64.getDecoder().decode(PNG_8_BY_4));
        Path broken = Files.writeString(folder.resolve("Broken.jpg"), "no image");
        Path notes = Files.createFile(folder.resolve("Notes.txt"));

        view.fileAttaching().drop(List.of(beach, broken, notes));
        loaded(view);

        List<Region> tiles = attachedTiles(view);
        ImageView thumbnail = (ImageView) shownNode(tiles.getFirst(), ".chat-file-tile-thumbnail");
        assertNotNull(thumbnail, "no thumbnail on the image's tile");
        assertEquals(2, thumbnail.getImage().getWidth() / thumbnail.getImage().getHeight(), 0.05,
                "the thumbnail's sides");
        assertNull(shownNode(tiles.getFirst(), ".chat-file-tile-icon"), "the type's icon beside the thumbnail");
        Bounds box = sceneBounds(shownNode(tiles.getFirst(), ".chat-file-tile-icon-box"));
        assertTrue(box.contains(sceneBounds(thumbnail)), "the thumbnail outside its box");
        assertTrue(sceneBounds(thumbnail).getWidth() >= 40, "the thumbnail too small to see what it shows");
        assertTrue(sceneBounds(tiles.getFirst()).contains(box), "the box outside the tile");

        assertNull(shownNode(tiles.get(1), ".chat-file-tile-thumbnail"), "a thumbnail of a broken image");
        assertEquals(BootstrapIcons.FILE_EARMARK_IMAGE,
                ((FontIcon) shownNode(tiles.get(1), ".chat-file-tile-icon")).getIconCode());
        assertNull(shownNode(tiles.get(2), ".chat-file-tile-thumbnail"), "a thumbnail of a text");
        assertEquals(BootstrapIcons.FILE_EARMARK_TEXT,
                ((FontIcon) shownNode(tiles.get(2), ".chat-file-tile-icon")).getIconCode());
        assertEquals(tiles.get(2).getHeight(), tiles.getFirst().getHeight(), 0.5, "the tiles of one row differ");
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** A PNG of 8 × 4 red pixels. */
    private static final String PNG_8_BY_4 = "iVBORw0KGgoAAAANSUhEUgAAAAgAAAAECAIAAAA8r+mnAAAAFUlEQVQI12O8YGDAgA0wMeAA"
            + "pEsAAHb0ATgj7myXAAAAAElFTkSuQmCC";

    /**
     * Runs the JavaFX thread's events until every thumbnail of the strip finished loading in the background, or failed
     * to, and lays the view out.
     */
    private static void loaded(ChatView view) {
        relayOut(view);
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (loading(view)) {
            assertTrue(System.nanoTime() < until, "the thumbnails did not load");
            fxEvents();
            try {
                Thread.sleep(10);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                fail("interrupted");
            }
        }
        settle(view);
    }

    /** Whether a thumbnail of the strip, shown or not yet, still loads. */
    private static boolean loading(ChatView view) {
        for (Node node : view.lookupAll(".chat-file-tile-thumbnail")) {
            Image image = ((ImageView) node).getImage();
            if (image != null && image.getProgress() < 1 && !image.isError()) {
                return true;
            }
        }
        return false;
    }

    /** Files File 1.txt and onward in the test's folder, as many as asked, made where missing. */
    private List<Path> files(int count) throws IOException {
        List<Path> files = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Path file = folder.resolve("File " + i + ".txt");
            if (Files.notExists(file)) {
                Files.createFile(file);
            }
            files.add(file);
        }
        return files;
    }

    /** The strip's <i>Show all 7 files</i> or <i>Show fewer</i>, null while none shows. */
    static Hyperlink toggle(ChatView view) {
        Region strip = strip(view);
        return strip != null && shownNode(strip, ".chat-attachments-toggle") instanceof Hyperlink toggle ? toggle
                : null;
    }
}
