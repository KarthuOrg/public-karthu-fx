package org.karthu.fx.showcase.controller.showcase;

import javafx.fxml.FXML;
import org.karthu.fx.markdown.MarkdownView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Showcase page for the emojis of the MarkdownView: a view on a text of its own, <i>emojis-sample.md</i>, with a table
 * of the faces and one of the symbols, each emoji with its names and typed forms, and below them the emojis in
 * sentences, a heading, a link, a table and code. An emoji that joins the library's set gets its row there.
 */
public class EmojisShowcaseController {

    private static final Logger log = LoggerFactory.getLogger(EmojisShowcaseController.class);

    private static final String SAMPLE = "/org/karthu/fx/showcase/showcase/emojis-sample.md";

    @FXML
    private MarkdownView view;

    @FXML
    private void initialize() {
        view.setMarkdown(loadSample());
    }

    private static String loadSample() {
        try (InputStream in = EmojisShowcaseController.class.getResourceAsStream(SAMPLE)) {
            if (in == null) {
                log.warn("Emoji sample not found: {}", SAMPLE);
                return "";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Failed to read the emoji sample: {}", SAMPLE, e);
            return "";
        }
    }
}
