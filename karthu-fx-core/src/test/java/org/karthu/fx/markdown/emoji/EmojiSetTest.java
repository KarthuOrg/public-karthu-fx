package org.karthu.fx.markdown.emoji;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The set of emojis as it ships: the list and the drawings beside it. A mistake in a line or a file fails here with the
 * file's name, before an application meets it.
 */
class EmojiSetTest {

    @Test
    @DisplayName("every line of the list has a drawing that reads, and every drawing a line")
    void linesAndFilesMatch() throws Exception {
        List<String> mistakes = new ArrayList<>();
        TreeSet<String> withoutLine = new TreeSet<>(drawings());
        for (Emoji emoji : EmojiSet.readList().emojis()) {
            String file = emoji.file();
            if (!withoutLine.remove(file)) {
                mistakes.add("emojis.txt names " + file + ", but no such file lies beside the list: add the drawing or"
                        + " take the line out");
                continue;
            }
            try (InputStream svg = EmojiSet.class.getResourceAsStream(file)) {
                if (SvgReader.read(file, svg).newShapes().isEmpty()) {
                    mistakes.add(file + " draws nothing");
                }
            } catch (SvgException refusal) {
                mistakes.add(refusal.getMessage());
            }
        }
        for (String file : withoutLine) {
            mistakes.add(file + " has no line in emojis.txt: add one with the file and its names, or delete the file");
        }

        if (!mistakes.isEmpty()) {
            fail("the set of emojis has mistakes:\n" + String.join("\n", mistakes));
        }
    }

    @Test
    @DisplayName("a line gives an emoji its character, its names and its typed forms; comments say nothing")
    void lines() throws IOException {
        List<Emoji> emojis = read("""
                # A comment

                2764-fe0f.svg   heart love_it    <3 :3
                1f680.svg    rocket
                """).emojis();

        assertEquals(List.of("\u2764\uFE0F", "\uD83D\uDE80"), emojis.stream().map(Emoji::character).toList());
        assertEquals(List.of(List.of("heart", "love_it"), List.of("rocket")),
                emojis.stream().map(Emoji::names).toList());
        assertEquals(List.of(List.of("<3", ":3"), List.of()), emojis.stream().map(Emoji::typedForms).toList());
        assertEquals(List.of("heart", "rocket"), emojis.stream().map(Emoji::accessibleText).toList());
        assertEquals("slightly smiling face", new Emoji("1f642.svg", List.of("slightly_smiling_face"), List.of())
                .accessibleText());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("a mistake in the list is refused with its line and what is wrong")
    @CsvSource(delimiter = '|', textBlock = """
            1f642.svg                       | 1f642.svg has no name
            1f642.png  smile                | 1f642.png
            1F642.svg  smile                | 1F642.svg
            smile.svg  smile                | smile.svg
            110000.svg  smile               | 110000.svg
            1f642.svg  Smile                | Smile
            1f642.svg  smile_               | smile_
            1f642.svg  smile  :)  :-)       | columns
            1f680.svg  smile                | 1f680.svg stands in line 1 already
            1f680-fe0f.svg  smile           | 1f680-fe0f.svg stands in line 1 already
            1f642.svg  rocket               | the name rocket stands in line 1 already
            1f642.svg  smile  8-) :) 8-)    | the typed form 8-) stands in line 2 already
            1f642.svg  smile  (^)           | the typed form (^) stands in line 1 already
            """)
    void mistakes(String line, String reason) {
        IOException refusal = assertThrows(IOException.class, () -> read("1f680.svg  rocket  (^)\n" + line));

        assertTrue(refusal.getMessage().startsWith("emojis.txt, line 2: "), refusal.getMessage());
        assertTrue(refusal.getMessage().contains(reason), refusal.getMessage());
    }

    @Test
    @DisplayName("the metadata for native images names the list and every drawing as a resource, for the module and for"
            + " the class path")
    void nativeImageMetadata() throws Exception {
        String metadata;
        try (InputStream in = EmojiSet.class.getResourceAsStream(
                "/META-INF/native-image/org.karthu/karthu-fx-core/reachability-metadata.json")) {
            metadata = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<PathMatcher> ofModule = globs(metadata, "\"module\"\\s*:\\s*\"org\\.karthu\\.fx\"\\s*,\\s*");
        List<PathMatcher> ofClassPath = globs(metadata, "\\{\\s*");
        List<String> resources = new ArrayList<>(drawings());
        resources.add("emojis.txt");
        for (String resource : resources) {
            Path path = Path.of("org", "karthu", "fx", "markdown", "emoji", resource);
            assertTrue(ofModule.stream().anyMatch(glob -> glob.matches(path)), resource + " in the module");
            assertTrue(ofClassPath.stream().anyMatch(glob -> glob.matches(path)), resource + " on the class path");
        }
    }

    /**
     * The globs of the resources in the metadata, a small JSON file of fixed shape, which so needs no JSON library.
     *
     * @param before what stands before a glob in its entry, as a regular expression
     */
    private static List<PathMatcher> globs(String metadata, String before) {
        return Pattern.compile(before + "\"glob\"\\s*:\\s*\"([^\"]+)\"").matcher(metadata).results()
                .map(glob -> FileSystems.getDefault().getPathMatcher("glob:" + glob.group(1))).toList();
    }

    private static EmojiSet read(String list) throws IOException {
        return EmojiSet.read(new ByteArrayInputStream(list.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * The names of the SVG files that lie beside the list.
     */
    private static List<String> drawings() throws Exception {
        URI list = EmojiSet.class.getResource("emojis.txt").toURI();
        try (Stream<Path> files = Files.list(Path.of(list).getParent())) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".svg")).toList();
        }
    }
}
