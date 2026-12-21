package org.karthu.fx.chat;

import javafx.application.Platform;
import javafx.scene.image.Image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * The files of the images the reader pastes into the chat view's input. Each image is written as a PNG file
 * ({@link PngEncoder}) into a temp folder the view creates on first use, named after the moment of the paste on the
 * view's clock, <i>Image 2026-12-21 15.36.38.png</i> by the view's texts, a name taken in the folder numbered by the
 * rule of saving ({@link FileSaving#numbered}). The images are written one after the other on a thread of their own,
 * so that a large screenshot does not hold up the reader's typing, and each file is handed on, on the JavaFX
 * application thread, once written, in the order pasted. An image that cannot be written, as when the temp folder is
 * full or cannot be made, or one JavaFX could not decode, is not handed on, its file gone; the failure is told on the
 * JavaFX application thread instead, so that the input can say why the paste attached nothing.
 *
 * <p>The file of a pasted image the reader takes back before sending is deleted at once; a sent one stays, so that its
 * upload, a late one or a retry too, finds the file. The files of the folder, and the folder the view created, go when
 * the JVM ends. Used on the JavaFX application thread.
 */
final class PastedImages {

    /** The moment in a pasted image's name, its time with dots, since Windows allows no colon in a file's name. */
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss");
    /** How long the writing thread waits for another image before it ends. */
    private static final long IDLE_SECONDS = 10;

    private final ChatView view;
    /** The folder of the pasted images' files; null until the first image, or a test, sets it. */
    private Path folder;
    /** The files being written, whose names are taken meanwhile. */
    private final Set<Path> writing = new HashSet<>();
    /** The files of pasted images handed on and not sent yet, which are deleted when the reader takes them back. */
    private final Set<Path> unsent = new HashSet<>();
    /** Writes the images one after the other; made on first use. */
    private ExecutorService writer;

    /**
     * Makes the pasted images of a view.
     *
     * @param view the view, whose texts name an image and whose clock tells the moment of the paste
     */
    PastedImages(ChatView view) {
        this.view = view;
    }

    /** Puts the pasted images into a folder in place of the temp folder the view creates on first use. */
    void setFolder(Path folder) {
        this.folder = Objects.requireNonNull(folder, "folder");
    }

    /**
     * Writes a pasted image as a PNG file named after the moment of the paste, in the background, and hands the file
     * on, on the JavaFX application thread, once it is written. An image that cannot be written, whose folder cannot
     * be made, or that has no pixels to read, as one JavaFX could not decode, is not handed on: the failure is told
     * instead, on the JavaFX application thread, and the reader can paste the image again.
     *
     * @param image   the image, which nothing may write to meanwhile
     * @param written takes the written file
     * @param failed  runs when the image cannot be written
     */
    void write(Image image, Consumer<Path> written, Runnable failed) {
        String name = FileSaving.safeName(
                ChatFormat.fill(view.texts().getPastedImageText(), MOMENT.format(view.clock().now())) + ".png");
        Path file;
        try {
            file = FileSaving.numbered(folder(), name,
                    path -> writing.contains(path) || Files.exists(path, LinkOption.NOFOLLOW_LINKS));
        } catch (IOException notMade) {
            failed.run();
            return;
        }
        writing.add(file);
        file.toFile().deleteOnExit();
        writer().execute(() -> {
            boolean done = false;
            try {
                PngEncoder.write(image, file);
                done = true;
            } catch (IOException | IllegalArgumentException notWritten) {
                // Told below, on the JavaFX application thread.
            } finally {
                if (!done) {
                    delete(file);
                }
                boolean attach = done;
                Platform.runLater(() -> {
                    writing.remove(file);
                    if (attach) {
                        unsent.add(file);
                        written.accept(file);
                    } else {
                        failed.run();
                    }
                });
            }
        });
    }

    /** Deletes the files of pasted images among the files the reader took back before sending. */
    void takenBack(Collection<Path> files) {
        for (Path file : files) {
            if (unsent.remove(file)) {
                delete(file);
            }
        }
    }

    /** Lets the files of pasted images among the sent files stay until the JVM ends. */
    void sent(Collection<Path> files) {
        unsent.removeAll(files);
    }

    /** The folder of the pasted images, a temp folder made on first use, which goes when the JVM ends. */
    private Path folder() throws IOException {
        if (folder == null) {
            folder = Files.createTempDirectory("karthu-fx-chat-images-");
            folder.toFile().deleteOnExit();
        }
        return folder;
    }

    /** The thread that writes the images, made on first use, which ends while no image waits. */
    private ExecutorService writer() {
        if (writer == null) {
            ThreadPoolExecutor pool = new ThreadPoolExecutor(0, 1, IDLE_SECONDS, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(), work -> {
                        Thread thread = new Thread(work, "karthu-fx-chat-pasted-images");
                        thread.setDaemon(true);
                        return thread;
                    });
            writer = pool;
        }
        return writer;
    }

    /** Deletes a file, if it is there; a file that cannot be deleted goes when the JVM ends. */
    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException failed) {
            // Registered to go when the JVM ends.
        }
    }
}
