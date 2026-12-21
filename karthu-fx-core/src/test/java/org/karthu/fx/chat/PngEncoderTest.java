package org.karthu.fx.chat;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The chat's own PNG encoder, on its own: an image it writes, read back with JavaFX's {@link Image}, has the size and
 * the pixels it was written from. The tests run on JUnit's thread, not on JavaFX's, as the view encodes a pasted
 * image away from the reader's typing.
 */
class PngEncoderTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        ChatTestHost.startToolkit();
    }

    @Test
    @DisplayName("an opaque image of odd size reads back with its size and its pixels")
    void opaque() throws IOException {
        Image image = image(7, 5, (x, y) -> 0xFF000000 | x * 0x240000 | y * 0x003300 | (x + y) * 0x11);

        assertSamePixels(image, readBack(image));
    }

    @Test
    @DisplayName("transparent and half transparent pixels read back with their alpha and their colour")
    void transparent() throws IOException {
        int[] alphas = {0x00, 0x01, 0x40, 0x80, 0xC3, 0xFE, 0xFF};
        Image image = image(alphas.length, 4,
                (x, y) -> alphas[x] << 24 | (0x1F + y * 0x40) << 16 | (0xE0 - y * 0x30) << 8 | 0x7F);

        assertSamePixels(image, readBack(image));
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"1, 1", "1, 9", "9, 1", "37, 19", "250, 3"})
    @DisplayName("an image of one pixel, of one row or column and of odd sizes reads back with its size and its"
            + " pixels")
    void sizes(int width, int height) throws IOException {
        Image image = image(width, height, (x, y) -> 0xFF000000 | (x * 7 + y * 131) * 0x010203 & 0xFFFFFF);

        assertSamePixels(image, readBack(image));
    }

    @Test
    @DisplayName("a screenshot of a large screen, 2560 x 1440 with transparent parts, reads back with its size and its"
            + " pixels")
    void screenshot() throws IOException {
        Image image = image(2560, 1440, (x, y) -> (x < 2400 ? 0xFF000000 : (x - 2400) << 24)
                | (x / 40 * 0x1F3D5B + y / 30 * 0x0B0907) & 0xFFFFFF);

        assertSamePixels(image, readBack(image));
    }

    @Test
    @DisplayName("an image whose rows each differ a little from the one above, as in a photo, writes a file of a"
            + " fraction of its pixels' bytes and reads back with its pixels")
    void smoothRows() throws IOException {
        int[] columns = new Random(7).ints(300, 0, 256).toArray();
        Image image = image(300, 200, (x, y) -> 0xFF000000 | (columns[x] + y & 0xFF) << 16
                | (columns[x] * 3 + y & 0xFF) << 8 | columns[x] * 7 + 2 * y & 0xFF);
        ByteArrayOutputStream png = new ByteArrayOutputStream();

        PngEncoder.write(image, png);

        assertTrue(png.size() < 300 * 200 * 4 / 4, () -> png.size() + " bytes");
        assertSamePixels(image, readBack(image));
    }

    @Test
    @DisplayName("an image written to a path makes a PNG file there, and one already there is replaced")
    void toPath(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("Image 2026-12-21 15.36.38.png");
        Files.writeString(file, "an older file, longer than the image's PNG file is going to be. ".repeat(20));
        Image image = image(5, 3, (x, y) -> 0x80000000 | x * 0x330000 | y * 0x5500 | 0x99);

        PngEncoder.write(image, file);

        try (InputStream in = Files.newInputStream(file)) {
            Image read = new Image(in);
            assertFalse(read.isError(), () -> "JavaFX could not read the PNG: " + read.getException());
            assertSamePixels(image, read);
        }
    }

    @Test
    @DisplayName("an image without pixels, as one JavaFX could not decode, is refused with an"
            + " IllegalArgumentException, and nothing is written: no bytes to a stream, no file to a path")
    void noPixels(@TempDir Path folder) {
        Image broken = new Image(new ByteArrayInputStream("no image".getBytes(StandardCharsets.US_ASCII)));
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        Path file = folder.resolve("broken.png");

        assertThrows(IllegalArgumentException.class, () -> PngEncoder.write(broken, png));
        assertThrows(IllegalArgumentException.class, () -> PngEncoder.write(broken, file));
        assertEquals(0, png.size());
        assertFalse(Files.exists(file), "a file was made");
    }

    /** An image of the given size whose pixels take their ARGB values from their x and y. */
    private static Image image(int width, int height, IntBinaryOperator argb) {
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = argb.applyAsInt(x, y);
            }
        }
        WritableImage image = new WritableImage(width, height);
        image.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return image;
    }

    /** The image the encoder writes, read back by JavaFX. */
    private static Image readBack(Image image) throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        PngEncoder.write(image, png);
        Image read = new Image(new ByteArrayInputStream(png.toByteArray()));
        assertFalse(read.isError(), () -> "JavaFX could not read the PNG: " + read.getException());
        return read;
    }

    private static void assertSamePixels(Image expected, Image actual) {
        assertEquals(expected.getWidth(), actual.getWidth(), "width");
        assertEquals(expected.getHeight(), actual.getHeight(), "height");
        int[] want = argb(expected);
        int[] got = argb(actual);
        int width = (int) expected.getWidth();
        for (int i = 0; i < want.length; i++) {
            if (want[i] != got[i]) {
                assertEquals(Integer.toHexString(want[i]), Integer.toHexString(got[i]),
                        "the pixel at " + i % width + ", " + i / width);
            }
        }
    }

    /** The ARGB values of an image's pixels, row by row. */
    private static int[] argb(Image image) {
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return pixels;
    }
}
