package org.karthu.fx.markdown;

import org.karthu.fx.markdown.parser.Block;
import org.karthu.fx.markdown.parser.BlockQuote;
import org.karthu.fx.markdown.parser.BulletList;
import org.karthu.fx.markdown.parser.CodeBlock;
import org.karthu.fx.markdown.parser.Heading;
import org.karthu.fx.markdown.parser.ListItem;
import org.karthu.fx.markdown.parser.OrderedList;
import org.karthu.fx.markdown.parser.Paragraph;
import org.karthu.fx.markdown.parser.SourceBlock;
import org.karthu.fx.markdown.parser.Table;
import org.karthu.fx.markdown.parser.ThematicBreak;

import java.util.ArrayList;
import java.util.List;

/**
 * Blocks and list items compared across two versions of a text: the same content written somewhere else in the text.
 *
 * <p>The parser's blocks are records that hold their source lines, so two equal blocks also lie at the same place.
 * A block is the same as another when it equals it once its lines, and those of every block and item in it, are moved
 * by the difference of their first lines: the same text, a few lines further down or up, such as a paragraph below a
 * line that was added.
 */
final class MovedBlocks {

    private MovedBlocks() {
    }

    /**
     * Whether a block or a list item of one version of the text is the same as one of another: the same content, its
     * lines moved alike.
     *
     * @param old the block or the list item of the one version
     * @param now the block or the list item of the other version
     * @return {@code true} if both are blocks or both are items and the one equals the other with its lines moved
     */
    static boolean same(Object old, Object now) {
        if (old instanceof Block oldBlock && now instanceof Block nowBlock) {
            return oldBlock.getClass() == nowBlock.getClass()
                    && moved(oldBlock, nowBlock.line() - oldBlock.line()).equals(nowBlock);
        }
        if (old instanceof ListItem oldItem && now instanceof ListItem nowItem) {
            return moved(oldItem, nowItem.line() - oldItem.line()).equals(nowItem);
        }
        return false;
    }

    /**
     * The first source line of a block or a list item.
     *
     * @param source the block or the list item
     * @return its 1-based line
     */
    static int line(Object source) {
        return source instanceof ListItem item ? item.line() : ((Block) source).line();
    }

    /**
     * A block with its lines moved, and those of every block and item in it.
     *
     * @param block the block
     * @param by    how many lines further down it lies, negative for up
     * @return the moved block, the block itself for 0
     */
    static Block moved(Block block, int by) {
        if (by == 0) {
            return block;
        }
        return switch (block) {
            case Heading heading -> new Heading(heading.level(), heading.content(), heading.line() + by);
            case Paragraph paragraph -> new Paragraph(paragraph.content(), paragraph.line() + by);
            case BulletList list -> new BulletList(list.tight(), movedItems(list.items(), by), list.line() + by);
            case OrderedList list -> new OrderedList(list.start(), list.delimiter(), list.tight(),
                    movedItems(list.items(), by), list.line() + by);
            case BlockQuote quote -> new BlockQuote(movedBlocks(quote.blocks(), by), quote.line() + by);
            case ThematicBreak thematicBreak -> new ThematicBreak(thematicBreak.line() + by);
            case CodeBlock code -> new CodeBlock(code.info(), code.literal(), code.line() + by);
            case Table table -> new Table(table.header(), table.alignments(), table.rows(), table.line() + by);
            case SourceBlock source -> new SourceBlock(source.kind(), source.lines(), source.line() + by);
        };
    }

    /**
     * A list item with its lines moved, and those of every block in it.
     *
     * @param item the item
     * @param by   how many lines further down it lies, negative for up
     * @return the moved item, the item itself for 0
     */
    static ListItem moved(ListItem item, int by) {
        return by == 0 ? item : new ListItem(movedBlocks(item.blocks(), by), item.task(), item.line() + by);
    }

    private static List<Block> movedBlocks(List<Block> blocks, int by) {
        List<Block> moved = new ArrayList<>(blocks.size());
        for (Block block : blocks) {
            moved.add(moved(block, by));
        }
        return moved;
    }

    private static List<ListItem> movedItems(List<ListItem> items, int by) {
        List<ListItem> moved = new ArrayList<>(items.size());
        for (ListItem item : items) {
            moved.add(moved(item, by));
        }
        return moved;
    }
}
