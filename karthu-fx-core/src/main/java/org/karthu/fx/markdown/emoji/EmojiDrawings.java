package org.karthu.fx.markdown.emoji;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The drawings of the emojis: each file is read once, when its emoji is first asked for, and its drawing kept. A file
 * that cannot be read is reported once as a warning, and its emoji has no drawing from then on.
 */
public final class EmojiDrawings {

    private static final EmojiDrawings STANDARD = new EmojiDrawings(file ->
            EmojiDrawings.class.getResourceAsStream(file), LoggerFactory.getLogger(EmojiDrawings.class));

    private final Function<String, InputStream> files;
    private final Logger logger;

    /**
     * What was read so far by the file's name, empty for a file that cannot be read.
     */
    private final Map<String, Optional<SvgDrawing>> drawings = new HashMap<>();

    /**
     * Creates drawings that are read from files of the caller's.
     *
     * @param files  opens a file by its name, {@code null} for one it does not have
     * @param logger where a file that cannot be read is reported
     */
    public EmojiDrawings(Function<String, InputStream> files, Logger logger) {
        this.files = files;
        this.logger = logger;
    }

    /**
     * The drawings that ship with the module, shared by every view.
     *
     * @return the drawings
     */
    public static EmojiDrawings standard() {
        return STANDARD;
    }

    /**
     * The drawing of an emoji. Callable from any thread, since a view may be filled away from the JavaFX thread before
     * it is shown.
     *
     * @param emoji the emoji
     * @return its drawing, {@code null} if its file cannot be read
     */
    public synchronized SvgDrawing of(Emoji emoji) {
        return drawings.computeIfAbsent(emoji.file(), file -> read(file)).orElse(null);
    }

    private Optional<SvgDrawing> read(String file) {
        try (InputStream svg = files.apply(file)) {
            if (svg == null) {
                throw new FileNotFoundException(file + " is missing");
            }
            return Optional.of(SvgReader.read(file, svg));
        } catch (IOException failure) {
            logger.warn("The drawing of an emoji cannot be read, so its character shows instead: "
                    + failure.getMessage(), failure);
            return Optional.empty();
        }
    }
}
