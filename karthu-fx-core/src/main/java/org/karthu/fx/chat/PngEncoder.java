package org.karthu.fx.chat;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Writes a JavaFX image as a PNG file, so that the chat view can send an image pasted from the clipboard as a file.
 * JavaFX reads images but writes none, and the module keeps away from {@code java.desktop}, whose {@code ImageIO}
 * would write them: the encoder writes the few parts of a PNG file itself and deflates the pixels with
 * {@code java.util.zip}. Every pixel goes out as it is, with 8 bits each for red, green, blue and alpha, so an image
 * read back from the file has the pixels it was written from.
 *
 * <p>The encoder reads the image's pixels on the thread it runs on, which need not be JavaFX's, so that the view can
 * write a large screenshot away from the reader's typing; nothing may write to the image meanwhile.
 */
final class PngEncoder {

    /** The first bytes of every PNG file. */
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    /** The filter type of a line that goes out as its difference to the line above. */
    private static final int UP = 2;

    private PngEncoder() {
    }

    /**
     * Writes an image as a PNG file to a stream, which stays open.
     *
     * @param image the image
     * @param out   the stream
     * @throws IllegalArgumentException if the image has no pixels to read, as one JavaFX could not decode; nothing is
     *                                  written then
     * @throws IOException              if the stream cannot be written
     */
    static void write(Image image, OutputStream out) throws IOException {
        PixelReader reader = pixelsOf(image);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        out.write(SIGNATURE);
        ByteArrayOutputStream header = new ByteArrayOutputStream();
        writeInt(header, width);
        writeInt(header, height);
        // Bit depth 8, colour type 6 (red, green, blue and alpha), deflate, filter method 0, no interlace.
        header.write(new byte[] {8, 6, 0, 0, 0});
        chunk(out, "IHDR", header.toByteArray());
        chunk(out, "IDAT", pixels(reader, width, height));
        chunk(out, "IEND", new byte[0]);
    }

    /**
     * Writes an image as a PNG file to a path, in place of a file already there.
     *
     * @param image the image
     * @param file  the path of the file
     * @throws IllegalArgumentException if the image has no pixels to read, as one JavaFX could not decode; no file is
     *                                  made then
     * @throws IOException              if the file cannot be written; what was written of it until then stays
     */
    static void write(Image image, Path file) throws IOException {
        pixelsOf(image);
        try (OutputStream out = Files.newOutputStream(file)) {
            write(image, out);
        }
    }

    /** The reader of an image's pixels, checked to have pixels to read. */
    private static PixelReader pixelsOf(Image image) {
        PixelReader reader = image.getPixelReader();
        if (reader == null || image.getWidth() < 1 || image.getHeight() < 1) {
            throw new IllegalArgumentException("the image has no pixels to read", image.getException());
        }
        return reader;
    }

    /**
     * The scan lines of the pixels, filtered and deflated. Each line goes out as its difference to the line above
     * (filter type 2, up), the first one as it is. A line of a screenshot that repeats the one above becomes zeros,
     * a line of a photo, whose colours change little from line to line, small numbers: the file of a photo is much
     * smaller than without a filter, and a screenshot's flat areas deflate about as well either way. One filter for
     * every line keeps the encoder small: no other of PNG's filters made the file of a screenshot or a photo more than
     * a tenth smaller.
     */
    private static byte[] pixels(PixelReader reader, int width, int height) throws IOException {
        ByteArrayOutputStream deflated = new ByteArrayOutputStream();
        Deflater deflater = new Deflater();
        try (DeflaterOutputStream zlib = new DeflaterOutputStream(deflated, deflater)) {
            byte[] line = new byte[width * 4];
            byte[] above = new byte[line.length];
            byte[] filtered = new byte[line.length];
            for (int y = 0; y < height; y++) {
                reader.getPixels(0, y, width, 1, PixelFormat.getByteBgraInstance(), line, 0, line.length);
                for (int i = 0; i < line.length; i += 4) {
                    byte blue = line[i];
                    line[i] = line[i + 2];
                    line[i + 2] = blue;
                }
                for (int i = 0; i < line.length; i++) {
                    filtered[i] = (byte) (line[i] - above[i]);
                }
                zlib.write(UP);
                zlib.write(filtered);
                byte[] done = above;
                above = line;
                line = done;
            }
        } finally {
            deflater.end();
        }
        return deflated.toByteArray();
    }

    /** A chunk: the length of its data, its type, the data and the checksum of type and data. */
    private static void chunk(OutputStream out, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        writeInt(out, data.length);
        out.write(name);
        out.write(data);
        writeInt(out, (int) crc.getValue());
    }

    private static void writeInt(OutputStream out, int value) throws IOException {
        out.write(new byte[] {(byte) (value >>> 24), (byte) (value >>> 16), (byte) (value >>> 8), (byte) value});
    }
}
