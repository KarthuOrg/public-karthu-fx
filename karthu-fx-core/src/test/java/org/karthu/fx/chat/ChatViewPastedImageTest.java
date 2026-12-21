package org.karthu.fx.chat;

import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.karthu.fx.chat.ChatTestHost.fxEvents;
import static org.karthu.fx.chat.ChatTestHost.laidOut;
import static org.karthu.fx.chat.ChatTestHost.relayOut;
import static org.karthu.fx.chat.ChatTestHost.shownNode;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedNames;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.attachedTiles;
import static org.karthu.fx.chat.ChatViewAttachedFilesTest.strip;
import static org.karthu.fx.chat.ChatViewInputTest.input;
import static org.karthu.fx.chat.ChatViewInputTest.press;
import static org.karthu.fx.chat.ChatViewInputTest.status;
import static org.karthu.fx.chat.ChatViewInputTest.type;
import static org.karthu.fx.chat.ChatViewPasteTest.disabledEntries;
import static org.karthu.fx.chat.ChatViewPasteTest.pressOn;
import static org.karthu.fx.chat.ChatViewPasteTest.shortcut;

/**
 * An image pasted into the chat view's input, through its public interface, driven by a small test host in a themed
 * scene that is never shown, with a clipboard and a clock the test holds and the folder of pasted images in the test's
 * own: the image is written as a PNG file named after the moment of the paste and attached once written. The tests run
 * on the JavaFX thread, as the host drives the view there.
 */
@ExtendWith(OnFxThread.class)
class ChatViewPastedImageTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("an image on the clipboard without files and text is written as a PNG named after the moment of the"
            + " paste in local time, into the view's folder of pasted images, and attached once written")
    void anImageAlone() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = pasting(host);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        written(view, 1);

        assertEquals(List.of("Image 2026-12-21 15.36.38.png"), attachedNames(view));
        assertEquals("", input(view).getText());
        assertSamePixels(picture(), folder.resolve("Image 2026-12-21 15.36.38.png"));
    }

    @Test
    @DisplayName("text wins over an image, as an office program adds a picture of copied text: Ctrl+V pastes the text,"
            + " Ctrl+Shift+V attaches the image; files win over both")
    void textWinsOverAnImage() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = pasting(host);
        TestClipboard clipboard = TestClipboard.on(view);
        Map<DataFormat, Object> copied = new LinkedHashMap<>();
        copied.put(DataFormat.PLAIN_TEXT, "Sales up 4%");
        copied.put(DataFormat.IMAGE, picture());
        clipboard.copyElsewhere(copied);

        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals("Sales up 4%", input(view).getText());
        assertEquals(List.of(), attachedNames(view));

        pressOn(input(view), KeyCode.V, true, true);
        written(view, 1);

        assertEquals("Sales up 4%", input(view).getText());
        assertEquals(List.of("Image 2026-12-21 15.36.38.png"), attachedNames(view));

        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        copied.put(DataFormat.FILES, List.of(plan.toFile()));
        clipboard.copyElsewhere(copied);
        shortcut(view, KeyCode.V);
        relayOut(view);

        assertEquals(List.of("Image 2026-12-21 15.36.38.png", "Plan.pdf"), attachedNames(view));
        assertEquals("Sales up 4%", input(view).getText());
    }

    @Test
    @DisplayName("a paste decodes the clipboard's image only when it takes it: a text pasted beside the picture an"
            + " office program adds, and the context menu as it opens, decode nothing")
    void imageDecodedOnlyWhenTaken() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = pasting(host);
        TestClipboard clipboard = TestClipboard.on(view);
        Map<DataFormat, Object> copied = new LinkedHashMap<>();
        copied.put(DataFormat.PLAIN_TEXT, "Sales up 4%");
        copied.put(DataFormat.IMAGE, picture());
        clipboard.copyElsewhere(copied);

        shortcut(view, KeyCode.V);
        pressOn(input(view), KeyCode.INSERT, true, false);
        relayOut(view);

        assertFalse(disabledEntries(view).contains("chat-input-paste"), "Paste not offered");
        assertEquals("Sales up 4%Sales up 4%", input(view).getText());
        assertEquals(0, clipboard.imageReads, "the image decoded");

        pressOn(input(view), KeyCode.V, true, true);
        written(view, 1);

        assertEquals(1, clipboard.imageReads);
        assertEquals(List.of("Image 2026-12-21 15.36.38.png"), attachedNames(view));
    }

    @Test
    @DisplayName("two images pasted in the same second get different names by the rule of saving into a folder, in"
            + " the order pasted; the word Image is the view's text")
    void twoImagesInOneSecond() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = pasting(host);
        TestClock clock = TestClock.on(view);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        clock.advance(Duration.ofMillis(999));
        shortcut(view, KeyCode.V);
        clock.advance(Duration.ofMillis(1));
        host.model.getTexts().setPastedImageText("Bild {0}");
        shortcut(view, KeyCode.V);
        written(view, 3);

        assertEquals(List.of("Image 2026-12-21 15.36.38.png", "Image 2026-12-21 15.36.38 (2).png",
                "Bild 2026-12-21 15.36.39.png"), attachedNames(view));
        assertTrue(Files.isRegularFile(folder.resolve("Image 2026-12-21 15.36.38 (2).png")), "the second file");
    }

    @Test
    @DisplayName("a pasted image taken back before sending is deleted at once, by the ×, Remove all, Escape and"
            + " Delete alike; a dropped file taken back stays where it is")
    void takenBackDeleted() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = pasting(host);
        TestClock clock = TestClock.on(view);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));
        Path plan = Files.createFile(folder.resolve("Plan.pdf"));
        List<Path> pasted = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            shortcut(view, KeyCode.V);
            clock.advanceSeconds(1);
        }
        written(view, 4);
        for (int second = 38; second < 42; second++) {
            pasted.add(folder.resolve("Image 2026-12-21 15.36." + second + ".png"));
        }
        view.fileAttaching().drop(List.of(plan));
        relayOut(view);

        ((Button) shownNode(attachedTiles(view).getFirst(), ".chat-file-tile-remove")).fire();
        relayOut(view);

        assertFalse(Files.exists(pasted.getFirst()), "the × left the file");
        assertTrue(Files.exists(pasted.get(1)), "the × deleted another file");

        attachedTiles(view).getFirst().requestFocus();
        pressOn(attachedTiles(view).getFirst(), KeyCode.DELETE, false, false);
        relayOut(view);

        assertFalse(Files.exists(pasted.get(1)), "Delete left the file");

        press(view, KeyCode.ESCAPE);
        relayOut(view);

        assertEquals(List.of(), attachedNames(view));
        assertFalse(Files.exists(pasted.get(2)), "Escape left the file");
        assertFalse(Files.exists(pasted.get(3)), "Escape left the file");
        assertTrue(Files.exists(plan), "the dropped file deleted");

        shortcut(view, KeyCode.V);
        written(view, 1);
        view.fileAttaching().drop(List.of(plan));
        relayOut(view);
        Path last = folder.resolve("Image 2026-12-21 15.36.42.png");
        assertTrue(Files.exists(last), "not written");

        ((Hyperlink) shownNode(strip(view), ".chat-attachments-remove-all")).fire();
        relayOut(view);

        assertFalse(Files.exists(last), "Remove all left the file");
        assertTrue(Files.exists(plan), "the dropped file deleted");
        assertEquals(List.of(), host.sentFiles);
    }

    @Test
    @DisplayName("a pasted image sent keeps its file, for its upload, and taking another file back later leaves it")
    void sentKept() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom room = host.direct(host.anna);
        host.model.setOpenRoom(room);
        ChatView view = pasting(host);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));
        shortcut(view, KeyCode.V);
        written(view, 1);
        Path file = folder.resolve("Image 2026-12-21 15.36.38.png");

        press(view, KeyCode.ENTER);
        relayOut(view);

        assertEquals(List.of(List.of(room, file)), host.sentFiles);
        assertTrue(Files.exists(file), "the sent file deleted");

        view.fileAttaching().drop(List.of(file));
        relayOut(view);
        press(view, KeyCode.ESCAPE);

        assertTrue(Files.exists(file), "the sent file deleted when it was dropped again and taken back");
    }

    @Test
    @DisplayName("an image goes to the room it was pasted in, also when the reader opened another room before it was"
            + " written")
    void toTheRoomPastedIn() {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = pasting(host);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        host.model.setOpenRoom(ben);
        relayOut(view);
        writtenAway(folder.resolve("Image 2026-12-21 15.36.38.png"));
        relayOut(view);

        assertEquals(List.of(), attachedNames(view));

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals(List.of("Image 2026-12-21 15.36.38.png"), attachedNames(view));
    }

    @Test
    @DisplayName("an image that cannot be written, as into a folder that is a file, or one without pixels, which JavaFX"
            + " could not decode, is not attached, and the line under the input says so, in the application's text")
    void notWritten() throws IOException {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.viewSendingFiles());
        TestClock.on(view);
        view.setPastedImagesFolder(Files.createFile(folder.resolve("Images")));
        TestClipboard clipboard = TestClipboard.on(view);
        clipboard.copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        noted(view);

        assertEquals("The image could not be pasted.", status(view));
        assertNull(strip(view), "an image attached");

        host.model.getTexts().setImageNotPastedText("Das Bild ließ sich nicht einfügen.");
        view.setPastedImagesFolder(folder);
        type(view, "See");
        clipboard.copyElsewhere(Map.of(DataFormat.IMAGE, new Image(folder.resolve("Missing.png").toUri().toString())));
        shortcut(view, KeyCode.V);
        noted(view);

        assertEquals("Das Bild ließ sich nicht einfügen.", status(view));
        assertNull(strip(view), "an image without pixels attached");
        assertEquals(List.of("Images"), folderEntries());
        assertEquals("See", input(view).getText());
    }

    @Test
    @DisplayName("the note of an image that cannot be written goes to the room it was pasted in, also when the reader"
            + " opened another room meanwhile")
    void notWrittenToTheRoomPastedIn() throws IOException {
        ChatTestHost host = new ChatTestHost();
        ChatRoom anna = host.direct(host.anna);
        ChatRoom ben = host.direct(host.ben);
        host.model.setOpenRoom(anna);
        ChatView view = laidOut(host.viewSendingFiles());
        TestClock.on(view);
        view.setPastedImagesFolder(Files.createFile(folder.resolve("Images")));
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        host.model.setOpenRoom(ben);
        relayOut(view);
        fxEventsFor(Duration.ofMillis(300));
        relayOut(view);

        assertNull(status(view), "the note in another room");

        host.model.setOpenRoom(anna);
        relayOut(view);

        assertEquals("The image could not be pasted.", status(view));
        assertNull(strip(view), "an image attached");
    }

    @Test
    @DisplayName("without onSendFiles an image counts for nothing: Ctrl+V attaches nothing and the context menu offers"
            + " no Paste")
    void withoutTheHandlerNoImage() {
        ChatTestHost host = new ChatTestHost();
        host.model.setOpenRoom(host.direct(host.anna));
        ChatView view = laidOut(host.view());
        TestClock.on(view);
        view.setPastedImagesFolder(folder);
        TestClipboard.on(view).copyElsewhere(Map.of(DataFormat.IMAGE, picture()));

        shortcut(view, KeyCode.V);
        fxEventsFor(Duration.ofMillis(200));
        relayOut(view);

        assertEquals(List.of(), attachedNames(view));
        assertEquals(List.of(), folderEntries());
        assertTrue(disabledEntries(view).contains("chat-input-paste"), "Paste offered");
    }

    // --- The view, the image and the file ----------------------------------------------------------------------------

    /**
     * A view that sends files, laid out, on a clock the test holds, which stands at 21 December 2026, 15:36:38 local
     * time, writing pasted images into the test's folder.
     */
    private ChatView pasting(ChatTestHost host) {
        ChatView view = laidOut(host.viewSendingFiles());
        TestClock.on(view);
        view.setPastedImagesFolder(folder);
        return view;
    }

    /** A picture of 3 by 2 pixels, opaque and transparent ones among them. */
    static Image picture() {
        WritableImage image = new WritableImage(3, 2);
        int[] colours = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0x00000000, 0x80FFFFFF, 0xFF123456};
        for (int i = 0; i < colours.length; i++) {
            image.getPixelWriter().setArgb(i % 3, i / 3, colours[i]);
        }
        return image;
    }

    /** Asserts that a PNG file, read back by JavaFX, has the pixels of an image. */
    private static void assertSamePixels(Image expected, Path file) {
        Image read = new Image(file.toUri().toString());
        assertEquals(expected.getWidth(), read.getWidth(), "width");
        assertEquals(expected.getHeight(), read.getHeight(), "height");
        PixelReader want = expected.getPixelReader();
        PixelReader got = read.getPixelReader();
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                assertEquals(want.getArgb(x, y), got.getArgb(x, y), "pixel " + x + "," + y);
            }
        }
    }

    /**
     * Runs the JavaFX thread's events until a pasted image's file is written, and then a while longer, so that the view
     * took it while the strip shows another room's files.
     */
    private static void writtenAway(Path file) {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!Files.exists(file)) {
            assertTrue(System.nanoTime() < until, "the pasted image was not written");
            fxEventsFor(Duration.ofMillis(10));
        }
        fxEventsFor(Duration.ofMillis(300));
    }

    /** Runs the JavaFX thread's events for a while, as the images are written in the background. */
    private static void fxEventsFor(Duration time) {
        long until = System.nanoTime() + time.toNanos();
        do {
            fxEvents();
            try {
                Thread.sleep(5);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                fail("interrupted");
            }
        } while (System.nanoTime() < until);
    }

    /** The names of the entries of the test's folder, sorted. */
    private List<String> folderEntries() {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.map(entry -> entry.getFileName().toString()).sorted().toList();
        } catch (IOException failed) {
            return fail(failed);
        }
    }

    /**
     * Runs the JavaFX thread's events until the line under the input says something, as a pasted image fails to be
     * written in the background, and lays the view out.
     */
    private static void noted(ChatView view) {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        relayOut(view);
        while (status(view) == null) {
            assertTrue(System.nanoTime() < until, "the line says nothing");
            fxEventsFor(Duration.ofMillis(10));
            relayOut(view);
        }
    }

    /**
     * Runs the JavaFX thread's events until the strip shows as many files as asked, as the pasted images are written in
     * the background, and lays the view out.
     */
    static void written(ChatView view, int files) {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        relayOut(view);
        while (attachedNames(view).size() < files) {
            assertTrue(System.nanoTime() < until, "the pasted images were not written");
            fxEvents();
            try {
                Thread.sleep(10);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                fail("interrupted");
            }
            relayOut(view);
        }
    }
}
