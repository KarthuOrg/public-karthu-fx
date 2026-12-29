package org.karthu.fx.markdown.emoji;

import java.io.IOException;

/**
 * An SVG file the reader does not turn into a drawing. The message names the file, and where one is at fault the line,
 * the element and what is wrong with it.
 */
final class SvgException extends IOException {

    private static final long serialVersionUID = 1L;

    SvgException(String message) {
        super(message);
    }

    SvgException(String message, Throwable cause) {
        super(message, cause);
    }
}
