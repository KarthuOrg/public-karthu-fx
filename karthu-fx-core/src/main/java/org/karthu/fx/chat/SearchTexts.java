package org.karthu.fx.chat;

import org.karthu.fx.markdown.parser.Block;
import org.karthu.fx.markdown.parser.BlockQuote;
import org.karthu.fx.markdown.parser.BulletList;
import org.karthu.fx.markdown.parser.CodeBlock;
import org.karthu.fx.markdown.parser.CodeSpan;
import org.karthu.fx.markdown.parser.EmojiText;
import org.karthu.fx.markdown.parser.Emphasis;
import org.karthu.fx.markdown.parser.HardBreak;
import org.karthu.fx.markdown.parser.Heading;
import org.karthu.fx.markdown.parser.Image;
import org.karthu.fx.markdown.parser.Inline;
import org.karthu.fx.markdown.parser.Link;
import org.karthu.fx.markdown.parser.ListItem;
import org.karthu.fx.markdown.parser.MarkdownParser;
import org.karthu.fx.markdown.parser.OrderedList;
import org.karthu.fx.markdown.parser.Paragraph;
import org.karthu.fx.markdown.parser.PlainText;
import org.karthu.fx.markdown.parser.SoftBreak;
import org.karthu.fx.markdown.parser.SourceBlock;
import org.karthu.fx.markdown.parser.Strong;
import org.karthu.fx.markdown.parser.Table;
import org.karthu.fx.markdown.parser.ThematicBreak;
import org.karthu.fx.markdown.parser.TypedEmojis;

import java.util.ArrayList;
import java.util.List;

/**
 * The texts of a message that a {@link org.karthu.fx.markdown.MarkdownView} searches, in the order of the document,
 * without the Markdown's marks: the text a heading, a paragraph, a list item or a quote shows, split where an inline
 * image stands, which no match spans; a code block's code without its last line feed and a source block's lines; a
 * table's header and body cells, each on its own, an image in a cell as its alt text. Not searched, as the view does
 * not: block images, link addresses, list markers. So the search counts in a message the matches its card's view marks,
 * without a view for each of the thousands of messages a room may have loaded.
 */
final class SearchTexts {

    private SearchTexts() {
    }

    /**
     * Returns the texts of a Markdown text that its view searches, a match never running from one into the next.
     *
     * @param markdown the Markdown text; null for none
     * @param typed    which typed emojis the text has, as its view converts them
     * @return the texts in the order of the document, none for no text
     */
    static List<String> of(String markdown, TypedEmojis typed) {
        if (markdown == null || markdown.isBlank()) {
            return new ArrayList<>();
        }
        return of(MarkdownParser.parse(markdown, typed).blocks());
    }

    /**
     * Returns the texts of a parsed Markdown text that its view searches, for a caller that parsed it already.
     *
     * @param blocks the text's blocks
     * @return the texts in the order of the document, none for no blocks
     */
    static List<String> of(List<Block> blocks) {
        List<String> texts = new ArrayList<>();
        addBlocks(blocks, false, texts);
        return texts;
    }

    /**
     * Returns the texts of a parsed Markdown text as {@link #of(List)}, and every image's alt text too, which its view
     * does not search: for what shows of a message that holds images alone.
     *
     * @param blocks the text's blocks
     * @return the texts in the order of the document, none for no blocks
     */
    static List<String> withImages(List<Block> blocks) {
        List<String> texts = new ArrayList<>();
        addBlocks(blocks, true, texts);
        return texts;
    }

    private static void addBlocks(List<Block> blocks, boolean images, List<String> texts) {
        for (Block block : blocks) {
            switch (block) {
                case Heading heading -> addFlow(heading.content(), images, texts);
                case Paragraph paragraph -> addParagraph(paragraph.content(), images, texts);
                case BulletList list -> addItems(list.items(), images, texts);
                case OrderedList list -> addItems(list.items(), images, texts);
                case BlockQuote quote -> addBlocks(quote.blocks(), images, texts);
                case CodeBlock code -> {
                    String literal = code.literal();
                    texts.add(literal.endsWith("\n") ? literal.substring(0, literal.length() - 1) : literal);
                }
                case SourceBlock source -> texts.add(String.join("\n", source.lines()));
                case Table table -> addTable(table, texts);
                case ThematicBreak thematicBreak -> {
                    // A line: no text.
                }
            }
        }
    }

    private static void addItems(List<ListItem> items, boolean images, List<String> texts) {
        for (ListItem item : items) {
            addBlocks(item.blocks(), images, texts);
        }
    }

    /** A paragraph: a block image when its only content is an image, alone or in a link, which has no text. */
    private static void addParagraph(List<Inline> content, boolean images, List<String> texts) {
        Inline only = onlyInline(content);
        if (only instanceof Link link) {
            only = onlyInline(link.content());
        }
        if (images || !(only instanceof Image)) {
            addFlow(content, images, texts);
        }
    }

    /** The one inline among white space, null when there is none or more than one. */
    private static Inline onlyInline(List<Inline> content) {
        Inline only = null;
        for (Inline inline : content) {
            boolean whiteSpace = inline instanceof SoftBreak || inline instanceof HardBreak
                    || (inline instanceof PlainText plainText && plainText.text().isBlank());
            if (!whiteSpace) {
                if (only != null) {
                    return null;
                }
                only = inline;
            }
        }
        return only;
    }

    /** A flow of text: a text for each stretch between its inline images, which with images start with their alt text. */
    private static void addFlow(List<Inline> content, boolean images, List<String> texts) {
        List<StringBuilder> stretches = new ArrayList<>();
        stretches.add(new StringBuilder());
        addInlines(content, stretches, images);
        for (StringBuilder stretch : stretches) {
            texts.add(stretch.toString());
        }
    }

    /** A table: each header and body cell on its own, an image in it as its alt text after a break. */
    private static void addTable(Table table, List<String> texts) {
        List<Table.Cell> cells = new ArrayList<>(table.header());
        for (List<Table.Cell> row : table.rows()) {
            cells.addAll(row);
        }
        for (Table.Cell cell : cells) {
            List<StringBuilder> stretches = new ArrayList<>();
            stretches.add(new StringBuilder());
            addInlines(cell.content(), stretches, true);
            for (StringBuilder stretch : stretches) {
                texts.add(stretch.toString());
            }
        }
    }

    /**
     * Appends the text of inlines to the last stretch; an image starts a new one, holding its alt text in a cell, or
     * where images count.
     */
    private static void addInlines(List<Inline> content, List<StringBuilder> stretches, boolean images) {
        for (Inline inline : content) {
            switch (inline) {
                case PlainText plainText -> stretches.getLast().append(plainText.text());
                case EmojiText emoji -> stretches.getLast().append(emoji.text());
                case CodeSpan codeSpan -> stretches.getLast().append(codeSpan.code());
                case Emphasis emphasis -> addInlines(emphasis.content(), stretches, images);
                case Strong strong -> addInlines(strong.content(), stretches, images);
                case Link link -> addInlines(link.content(), stretches, images);
                case Image image -> stretches.add(new StringBuilder(images ? image.alt() : ""));
                case SoftBreak softBreak -> stretches.getLast().append('\n');
                case HardBreak hardBreak -> stretches.getLast().append('\n');
            }
        }
    }
}
