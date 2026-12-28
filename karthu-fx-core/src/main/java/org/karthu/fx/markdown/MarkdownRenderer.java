package org.karthu.fx.markdown;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.karthu.fx.font.MonospaceFont;
import org.karthu.fx.markdown.emoji.EmojiDrawings;
import org.karthu.fx.markdown.emoji.EmojiNode;
import org.karthu.fx.markdown.emoji.EmojiSet;
import org.karthu.fx.markdown.emoji.SvgDrawing;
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
import org.karthu.fx.markdown.parser.MarkdownDocument;
import org.karthu.fx.markdown.parser.OrderedList;
import org.karthu.fx.markdown.parser.Paragraph;
import org.karthu.fx.markdown.parser.PlainText;
import org.karthu.fx.markdown.parser.SoftBreak;
import org.karthu.fx.markdown.parser.SourceBlock;
import org.karthu.fx.markdown.parser.Strong;
import org.karthu.fx.markdown.parser.Table;
import org.karthu.fx.markdown.parser.ThematicBreak;
import org.kordamp.ikonli.bootstrapicons.BootstrapIcons;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Turns a parsed document into JavaFX nodes: one node per block, styled through the view's style classes.
 *
 * <p><b>A new version of the text.</b> Rendered for a new version of the text the last render rendered, the document
 * keeps the nodes of what did not change: a node built and styled again would show the same, and the time it takes
 * grows with the document, not with the change. The renderer compares the new blocks with those it rendered last,
 * level by level ({@link MovedBlocks#same}): the document's blocks, a list's items, a quote's and an item's blocks.
 * <ul>
 *   <li>A block or an item that is the same, its lines moved alike, keeps its nodes whole. They take the new lines
 *       and go to the document selection again.</li>
 *   <li>A list, a quote or an item that changed inside keeps its box, and its container for copied text, and the
 *       comparison goes on inside: the same parts keep their nodes, the others are rendered anew in their place. An
 *       item keeps its box only with the same marker, check box and tightness, which its nodes show.</li>
 *   <li>Everything else is rendered anew: a block that changed, and a table and an image whatever changed, since a
 *       new text starts a table unsorted and loads an image again.</li>
 * </ul>
 * The blocks are compared in order: those at the start and at the end that are the same are paired, and between
 * them a block with the one at its index. So a change, or blocks added or removed in one place, keep everything
 * around them.
 */
final class MarkdownRenderer {

    /**
     * The marker of a bullet list item.
     */
    private static final String BULLET = "\u2022";

    /**
     * The space between a table cell's image icon and its alt text.
     */
    private static final String NO_BREAK_SPACE = "\u00a0";

    /**
     * The pseudo-class of a loose list.
     */
    private static final PseudoClass LOOSE = PseudoClass.getPseudoClass("loose");

    /**
     * The space between a code block's edges and its copy button. A margin in a {@code StackPane} is no CSS
     * property, so it is set here.
     */
    private static final Insets COPY_BUTTON_MARGIN = new Insets(4);

    /**
     * What a click on a link does: it gets the link's address.
     */
    private final Consumer<String> linkAction;

    /**
     * What copying in a block does: it gets a code block's code from its copy button, or the text of a table's
     * selected cells.
     */
    private final Consumer<String> copyAction;

    /**
     * The tooltip and accessible text of the copy buttons, which follow its changes.
     */
    private final ObservableValue<String> copyCodeText;

    /**
     * What a table does when cells become selected: it is the block with the view's one selection now.
     */
    private final Consumer<SelectionHolder> selectionAction;

    /**
     * Which pieces of a code block the view colours.
     */
    private final CodeColoring coloring;

    /**
     * The view's selection across the document, which gets every leaf block with text as its segments: the text
     * flows of headings and paragraphs, code and source blocks, the blocks of tables.
     */
    private final DocumentSelection documentSelection;

    /**
     * The view's images, which create the block of an image alone in its paragraph and load it.
     */
    private final DocumentImages images;

    /**
     * The texts that name an open and a done task's check box, bound so that a change applies to the boxes shown.
     */
    private final ObservableValue<String> taskOpenText;
    private final ObservableValue<String> taskDoneText;

    /**
     * Whether the view is fitted to its content: its code blocks then keep their copy buttons' room beside their
     * code, bound so that a change applies to the blocks shown.
     */
    private final ObservableValue<Boolean> fitted;

    /**
     * Whether a soft line break of a heading or a paragraph breaks the line, as a hard one does, instead of showing as
     * a space; read as each document renders.
     */
    private final ObservableValue<Boolean> keepLineBreaks;

    /**
     * The drawings of the emojis.
     */
    private EmojiDrawings emojiDrawings = EmojiDrawings.standard();

    /**
     * Whether the system draws the emojis of a text in colour: macOS does, and needs the variation selectors for it.
     */
    private boolean systemEmojisInColour =
            System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac");

    /**
     * The quotes and list items around the block being rendered, the outermost first.
     */
    private final List<BlockContainer> containers = new ArrayList<>();

    /**
     * Creates a renderer, which renders every document of a view.
     *
     * @param linkAction        called with a link's address when the link is clicked
     * @param copyAction        called with a code block's code when its copy button is pressed, and with the text of
     *                          a table's selected cells when the reader copies them
     * @param copyCodeText      the copy buttons' tooltip, bound so that a change applies to the buttons shown
     * @param selectionAction   called with a table when cells become selected in it
     * @param documentSelection the selection across the document, given the segments in document order
     * @param coloring          which pieces of a code block the view colours
     * @param images            the view's images, which create and load the blocks of images
     * @param taskOpenText      the tooltip and accessible text of an open task's check box
     * @param taskDoneText      the tooltip and accessible text of a done task's check box
     * @param fitted            whether the view is fitted to its content, so that its code blocks keep their copy
     *                          buttons' room beside their code
     * @param keepLineBreaks    whether a soft line break of a heading or a paragraph breaks the line instead of
     *                          showing as a space, read as each document renders
     */
    MarkdownRenderer(Consumer<String> linkAction, Consumer<String> copyAction, ObservableValue<String> copyCodeText,
                     Consumer<SelectionHolder> selectionAction, DocumentSelection documentSelection,
                     CodeColoring coloring, DocumentImages images, ObservableValue<String> taskOpenText,
                     ObservableValue<String> taskDoneText, ObservableValue<Boolean> fitted,
                     ObservableValue<Boolean> keepLineBreaks) {
        this.linkAction = linkAction;
        this.copyAction = copyAction;
        this.copyCodeText = copyCodeText;
        this.selectionAction = selectionAction;
        this.documentSelection = documentSelection;
        this.coloring = coloring;
        this.images = images;
        this.taskOpenText = taskOpenText;
        this.taskDoneText = taskDoneText;
        this.fitted = fitted;
        this.keepLineBreaks = keepLineBreaks;
    }

    /**
     * Replaces the drawings of the emojis, for the documents rendered from now on.
     *
     * @param drawings the drawings
     */
    void setEmojiDrawings(EmojiDrawings drawings) {
        emojiDrawings = drawings;
    }

    /**
     * Replaces whether the system draws emojis in colour, for every render from now on.
     *
     * @param inColour whether it does
     */
    void setSystemEmojisInColour(boolean inColour) {
        systemEmojisInColour = inColour;
    }

    /**
     * What the last render made of the document's blocks, for the next render of a new version of the text.
     */
    private List<Shown> shown = List.of();

    /**
     * Renders the document's blocks and hands their segments to the document selection, which the view has
     * reset for them, in document order.
     *
     * @param document   the parsed document
     * @param newVersion whether the document is a new version of the text the last render rendered, with the view's
     *                   settings as they were then: the nodes of what did not change are kept (see <em>A new version
     *                   of the text</em> above), and their selection and search marks are the view's to clear
     * @return one node per top-level block, in source order
     */
    List<Node> render(MarkdownDocument document, boolean newVersion) {
        containers.clear();
        List<Shown> rendered = new ArrayList<>();
        List<Node> nodes = renderBlocks(document.blocks(), newVersion ? shown : List.of(), rendered);
        shown = rendered;
        return nodes;
    }

    /**
     * Renders blocks, of the document or of a container block, one node per block.
     *
     * @param before what the last render made of the blocks of this place, to compare them with; empty for none
     * @param after  gets what this render makes of each block
     */
    private List<Node> renderBlocks(List<Block> blocks, List<Shown> before, List<Shown> after) {
        List<Node> nodes = new ArrayList<>(blocks.size());
        Counterparts counterparts = new Counterparts(before, blocks);
        for (int i = 0; i < blocks.size(); i++) {
            Shown block = renderBlock(blocks.get(i), counterparts.of(i), counterparts.same(i));
            after.add(block);
            nodes.add(block.node());
        }
        return nodes;
    }

    /**
     * Renders a block, or keeps its nodes.
     *
     * @param old  what the last render made of the block in its place, {@code null} for nothing
     * @param same whether that is known to be the same block, its lines moved alike
     */
    private Shown renderBlock(Block block, Shown old, boolean same) {
        if (old != null && old.reusable() && (same || MovedBlocks.same(old.source(), block))) {
            return reuse(old, block);
        }
        Shown rendered = switch (block) {
            case Heading heading -> new Shown(heading, textSegment(heading.content(), true, heading.line(),
                    "markdown-heading", "markdown-heading-" + heading.level()), noImage(heading.content()));
            case Paragraph paragraph -> paragraph(paragraph);
            case BulletList list -> list(list, old, "markdown-bullet-list", list.tight(), list.items(),
                    number -> BULLET, number -> "-", true);
            case OrderedList list -> list(list, old, "markdown-ordered-list", list.tight(), list.items(),
                    number -> orderedMarker(list, number), number -> orderedMarker(list, number), false);
            case BlockQuote quote -> quote(quote, old);
            case ThematicBreak thematicBreak -> new Shown(thematicBreak, separator(), true);
            case CodeBlock code -> new Shown(code, codeBlock(code), true);
            case Table table -> new Shown(table, tableBlock(table), false);
            case SourceBlock source -> new Shown(source, sourceBlock(source), true);
        };
        if (!(block instanceof BulletList || block instanceof OrderedList || block instanceof BlockQuote)) {
            // A leaf block: the first one in a list item takes the item's marker in copied text.
            leafRendered(rendered.node());
        }
        return rendered;
    }

    /**
     * Tells the quotes and list items around a leaf block of it, as the block is rendered or kept.
     */
    private void leafRendered(Node leaf) {
        for (BlockContainer container : containers) {
            container.leafRendered(leaf);
        }
    }

    /**
     * Keeps the nodes of a block or a list item of the last render for the same one of the new text: their source
     * lines move to the new text's, the segments among them go to the document selection in document order, and the
     * quotes and items around them are told of their leaf blocks. Their own quotes and items stay as they are.
     *
     * @param old what the last render made of the block or the item
     * @param now the same block or item of the new text
     * @return what this render makes of it
     */
    private Shown reuse(Shown old, Object now) {
        return reuse(old, now, MovedBlocks.line(now) - MovedBlocks.line(old.source()));
    }

    private Shown reuse(Shown old, Object now, int by) {
        switch (old.node()) {
            case TextSegment segment -> {
                segment.moveLines(by);
                documentSelection.add(segment);
                leafRendered(segment);
            }
            case MonospaceBlock block -> {
                block.moveLines(by);
                block.scrollToLineStarts();
                documentSelection.add(block);
                leafRendered(block);
            }
            case Separator separator -> leafRendered(separator);
            case ListItemBox item -> item.moveLines(by);
            default -> {
                // The box of a list or a quote, which holds no line of its own.
            }
        }
        List<?> nowParts = partsOf(now);
        List<Shown> parts = by == 0 ? old.parts() : new ArrayList<>(nowParts.size());
        for (int i = 0; i < nowParts.size(); i++) {
            Shown part = reuse(old.parts().get(i), nowParts.get(i), by);
            if (by != 0) {
                parts.add(part);
            }
        }
        return by == 0 ? old : new Shown(now, old.node(), old.container(), old.marker(), parts, true);
    }

    /**
     * The parts of a block or a list item, as {@link Shown#parts()} holds what was made of them.
     */
    private static List<?> partsOf(Object source) {
        return switch (source) {
            case BulletList list -> list.items();
            case OrderedList list -> list.items();
            case BlockQuote quote -> quote.blocks();
            case ListItem item -> item.blocks();
            default -> List.of();
        };
    }

    /**
     * Whether inlines hold no image, inside links and emphasis too: an image's node is never kept for a new text.
     */
    private static boolean noImage(List<Inline> content) {
        for (Inline inline : content) {
            boolean image = switch (inline) {
                case Image found -> true;
                case Emphasis emphasis -> !noImage(emphasis.content());
                case Strong strong -> !noImage(strong.content());
                case Link link -> !noImage(link.content());
                default -> false;
            };
            if (image) {
                return false;
            }
        }
        return true;
    }

    private static boolean allReusable(List<Shown> parts) {
        for (Shown part : parts) {
            if (!part.reusable()) {
                return false;
            }
        }
        return true;
    }

    /**
     * A paragraph: an image block if its only content is one image, or one link whose only content is one image,
     * apart from white space around it, the block following the link and a segment of the document selection as the
     * paragraph would be; else a text segment.
     */
    private Shown paragraph(Paragraph paragraph) {
        Inline only = onlyInline(paragraph.content());
        Link link = null;
        if (only instanceof Link onlyLink) {
            link = onlyLink;
            only = onlyInline(onlyLink.content());
        }
        if (only instanceof Image image) {
            ImageBlock block = images.block(image.destination(), image.title(), image.alt(), containers,
                    !inTightItem(), paragraph.line());
            if (link != null) {
                block.linkTo(link.destination(), linkAction);
            }
            documentSelection.add(block);
            return new Shown(paragraph, block, false);
        }
        return new Shown(paragraph, textSegment(paragraph.content(), !inTightItem(), paragraph.line(),
                "markdown-paragraph"), noImage(paragraph.content()));
    }

    /**
     * The one inline among white space: text of blanks only and line breaks.
     *
     * @return the inline, {@code null} if there is none or more than one
     */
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

    /**
     * Whether the block being rendered lies directly in a tight list's item, where a paragraph is no paragraph of
     * its own in copied text (HTML writes no {@code <p>} there).
     */
    private boolean inTightItem() {
        return !containers.isEmpty() && containers.getLast() instanceof BlockContainer.Item item && item.tight();
    }

    /**
     * A table in its block, which scrolls it sideways when it is wider than the document and is the table's segment
     * of the document selection.
     */
    private Node tableBlock(Table table) {
        MarkdownTable tableView = new MarkdownTable(table, (flow, content) -> addCellRuns(flow, content), copyAction,
                selectionAction);
        TableBlock block = new TableBlock(tableView, containers);
        documentSelection.add(block);
        return block;
    }

    /**
     * A block the view does not render, an HTML block or indented code: its source lines as written, in a monospace
     * block that keeps them whole and scrolls sideways like a code block, in the text colour and without a copy
     * button.
     */
    private Node sourceBlock(SourceBlock source) {
        MonospaceBlock block = new MonospaceBlock(String.join("\n", source.lines()), List.of(), documentSelection,
                containers, new MonospaceBlock.Lines(source.line(), source.sourceLine(0)), "markdown-source-block");
        documentSelection.add(block);
        return block;
    }

    /**
     * A fenced code block: its code in a monospace block, a text flow of {@code markdown-code} runs, which keeps its
     * lines whole and scrolls sideways, and a copy button in its top right corner, over the code, or beside it in a
     * view fitted to its content. The code ends without the line feed of its last line, which would show as an empty
     * line at the bottom. A block the view colours (see {@link CodeColoring}) is a run per piece its lexer finds and
     * per plain stretch between them; any other block is one run.
     */
    private Node codeBlock(CodeBlock code) {
        String literal = code.literal();
        String text = literal.endsWith("\n") ? literal.substring(0, literal.length() - 1) : literal;
        MonospaceBlock block = new MonospaceBlock(text, coloring.pieces(code.info(), text), documentSelection,
                containers, new MonospaceBlock.Lines(code.line(), code.codeLine(0)), "markdown-code-block",
                RunStyle.CODE.styleClass());
        String language = coloring.styleClass(code.info());
        if (language != null) {
            block.getStyleClass().add(language);
        }
        block.overlayTopRight(copyButton(text), fitted);
        documentSelection.add(block);
        return block;
    }

    /**
     * A code block's copy button, which copies the code as the block shows it: the theme's icon button with the
     * clipboard icon, for the block's top right corner. It is the block's child after the block's scroll pane, not part
     * of what the pane scrolls, so it stays in place when the code scrolls sideways.
     */
    private Button copyButton(String code) {
        Button button = new Button();
        button.getStyleClass().addAll("icon-button", "markdown-code-copy");
        button.setGraphic(FontIcon.of(BootstrapIcons.CLIPBOARD));
        // Bound, not copied: a new label applies to the buttons already shown. A binding's listener refers to its
        // target weakly, so the view's property does not keep the buttons of a replaced document alive.
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(copyCodeText);
        button.setTooltip(tooltip);
        button.accessibleTextProperty().bind(copyCodeText);
        button.setOnAction(event -> copyAction.accept(code));
        StackPane.setMargin(button, COPY_BUTTON_MARGIN);
        return button;
    }

    /**
     * A block quote: a box of the quote's blocks, which the theme indents and marks with a bar on its left. A quote of
     * the last render in its place keeps its box and its container, and the blocks inside it are compared.
     *
     * @param old what the last render made of the block in the quote's place, {@code null} for nothing
     */
    private Shown quote(BlockQuote quote, Shown old) {
        boolean kept = old != null && old.source() instanceof BlockQuote;
        VBox box;
        BlockContainer container;
        if (kept) {
            box = (VBox) old.node();
            container = old.container();
            container.renderAgain();
        } else {
            box = new VBox();
            box.getStyleClass().add("markdown-quote");
            container = new BlockContainer.Quote();
        }
        containers.add(container);
        List<Shown> parts = new ArrayList<>();
        List<Node> blocks = renderBlocks(quote.blocks(), kept ? old.parts() : List.of(), parts);
        containers.removeLast();
        ChildNodes.replace(box.getChildren(), 0, blocks);
        return new Shown(quote, box, container, null, parts, allReusable(parts));
    }

    private static Node separator() {
        Separator separator = new Separator();
        separator.getStyleClass().add("markdown-separator");
        return separator;
    }

    /**
     * A list: a box of item rows. A bullet list's items show the bullet and copy as {@code -}; an ordered list's items
     * count on from the list's start number, each marker the number and the delimiter. A list of the same kind of
     * the last render in its place keeps its box, and its items are compared.
     *
     * @param old            what the last render made of the block in the list's place, {@code null} for nothing
     * @param styleClass     the box's style class, which tells the kind of list
     * @param shownMarker    the marker an item shows, by its number in the list from 0
     * @param copiedMarker   the marker an item's copied text starts with, by its number in the list from 0
     * @param boxTakesMarker whether a task's check box takes the marker's place, as it takes a bullet's
     */
    private Shown list(Block list, Shown old, String styleClass, boolean tight, List<ListItem> items,
                       IntFunction<String> shownMarker, IntFunction<String> copiedMarker, boolean boxTakesMarker) {
        Shown kept = old != null && old.source().getClass() == list.getClass() ? old : null;
        VBox box = listBox(kept == null ? null : (VBox) kept.node(), styleClass, tight, items);
        List<Shown> before = kept == null ? List.of() : kept.parts();
        Counterparts counterparts = new Counterparts(before, items);
        List<Shown> parts = new ArrayList<>(items.size());
        List<Node> rows = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            Shown item = listItem(shownMarker.apply(i), copiedMarker.apply(i), boxTakesMarker, tight, items.get(i),
                    counterparts.of(i), counterparts.same(i));
            parts.add(item);
            rows.add(item.node());
        }
        ChildNodes.replace(box.getChildren(), 0, rows);
        return new Shown(list, box, null, null, parts, allReusable(parts));
    }

    /**
     * The marker of an ordered list's item: the list's start number counted on, and the delimiter.
     *
     * @param number the item's number in the list, from 0
     */
    private static String orderedMarker(OrderedList list, int number) {
        return ((long) list.start() + number) + String.valueOf(list.delimiter());
    }

    /**
     * The box of a list's item rows. A loose list (CommonMark: blank lines between its items or their blocks) gets
     * the {@code loose} pseudo-class, so the theme spaces its items and their blocks like paragraphs. A list with a
     * task item gets {@code markdown-task-list}, so the theme can make room for the check boxes.
     *
     * @param kept  the box of the list of the last render in its place, of the same kind, to keep; {@code null} for a
     *              new box
     * @param items the items whose tasks show check boxes
     */
    private static VBox listBox(VBox kept, String styleClass, boolean tight, List<ListItem> items) {
        VBox box = kept;
        if (box == null) {
            box = new VBox();
            box.getStyleClass().add(styleClass);
        }
        box.pseudoClassStateChanged(LOOSE, !tight);
        boolean tasks = false;
        for (ListItem item : items) {
            if (item.isTask()) {
                tasks = true;
                break;
            }
        }
        if (tasks != box.getStyleClass().contains("markdown-task-list")) {
            if (tasks) {
                box.getStyleClass().add("markdown-task-list");
            } else {
                box.getStyleClass().remove("markdown-task-list");
            }
        }
        return box;
    }

    /**
     * An item row: the marker as shown, and the item's blocks, rendered inside the item as their container, whose
     * copied text starts with the marker as written for copying ({@code -} for a bullet).
     *
     * <p>A task item shows its check box in place of a bullet, or beside its number. Its copied marker carries the
     * task marker as GFM writes it ({@code - [ ]}, {@code 1. [x]}), so the copy keeps the state.
     *
     * <p>An item of the last render in its place that is the same keeps its nodes; one with the same marker, check box
     * and tightness keeps its row and its container, and its blocks are compared.
     *
     * @param markerText      the marker as shown: the bullet, or an ordered item's number and delimiter
     * @param boxTakesMarker  whether a task's check box takes the marker's place, as it takes a bullet's; else the
     *                        marker stays beside the box
     * @param old             what the last render made of the item in this place, {@code null} for nothing
     * @param same            whether that is known to be the same item, its lines moved alike
     */
    private Shown listItem(String markerText, String copiedMarker, boolean boxTakesMarker, boolean tight,
                           ListItem item, Shown old, boolean same) {
        String copied = copiedMarker;
        if (item.isTask()) {
            copied = copiedMarker + (item.task() == ListItem.Task.DONE ? " [x]" : " [ ]");
        }
        // What the row and the container show of the item beside its blocks.
        String shownMarker = markerText + '\n' + copied + '\n' + boxTakesMarker + '\n' + tight;
        if (old != null && shownMarker.equals(old.marker())) {
            if (old.reusable() && (same || MovedBlocks.same(old.source(), item))) {
                return reuse(old, item);
            }
            ListItemBox row = (ListItemBox) old.node();
            BlockContainer container = old.container();
            container.renderAgain();
            containers.add(container);
            List<Shown> parts = new ArrayList<>();
            List<Node> blocks = renderBlocks(item.blocks(), old.parts(), parts);
            containers.removeLast();
            row.moveLines(item.line() - MovedBlocks.line(old.source()));
            row.setBlocks(blocks);
            return new Shown(item, row, container, shownMarker, parts, allReusable(parts));
        }
        TaskBox taskBox = null;
        if (item.isTask()) {
            boolean done = item.task() == ListItem.Task.DONE;
            taskBox = new TaskBox(done, done ? taskDoneText : taskOpenText);
        }
        Label marker = null;
        if (taskBox == null || !boxTakesMarker) {
            marker = new Label(markerText);
            marker.getStyleClass().add("markdown-list-marker");
        }
        BlockContainer container = new BlockContainer.Item(copied, tight);
        containers.add(container);
        List<Shown> parts = new ArrayList<>();
        List<Node> blocks = renderBlocks(item.blocks(), List.of(), parts);
        containers.removeLast();
        return new Shown(item, new ListItemBox(marker, taskBox, blocks, item.line()), container, shownMarker, parts,
                allReusable(parts));
    }

    /**
     * The text flow of a heading or a paragraph, with one {@link Text} per style run (see
     * {@link #addRuns(TextFlow, List)}), and a segment of the document selection.
     *
     * @param spaced     whether copied text sets it apart from its neighbours by a blank line
     * @param sourceLine the 1-based source line of the heading or the paragraph
     */
    private TextSegment textSegment(List<Inline> content, boolean spaced, int sourceLine, String... styleClasses) {
        TextSegment flow = new TextSegment(containers, spaced, sourceLine);
        flow.getStyleClass().addAll(styleClasses);
        addRuns(flow, content);
        documentSelection.add(flow);
        return flow;
    }

    /**
     * Adds the inlines of a heading or a paragraph to its text flow, one {@link Text} per style run: the inline tree
     * is flattened into runs of equal format (styles and link address), each run carrying a style class per style it
     * has. An emoji ({@link EmojiNode}) and an image ({@link InlineImage}) are each a node of their own between the
     * runs, which follows the link around it.
     * A soft line break is a space, or a line feed while the view keeps line breaks.
     */
    private void addRuns(TextFlow flow, List<Inline> content) {
        String softBreak = Boolean.TRUE.equals(keepLineBreaks.getValue()) ? "\n" : " ";
        for (StyledRun run : styledRuns(content, softBreak)) {
            switch (run) {
                case TextRun text -> flow.getChildren().add(textRun(text.text().toString(), text.format()));
                case EmojiRun emoji -> flow.getChildren().add(emojiNode(emoji.emoji(), emoji.format()));
                case ImageRun imageRun -> {
                    Image image = imageRun.image();
                    InlineImage inline = images.inline(image.destination(), image.title(), image.alt());
                    if (imageRun.format().address() != null) {
                        inline.linkTo(imageRun.format().address(), linkAction);
                    }
                    flow.getChildren().add(inline);
                }
            }
        }
    }

    /**
     * An emoji between the runs of a text flow: its drawing, which follows the link around it as the link's text does
     * and looks the same whatever the styles around it. An emoji whose drawing cannot be read stays a run of text.
     */
    private Node emojiNode(EmojiText emoji, Format format) {
        SvgDrawing drawing = emojiDrawings.of(emoji.emoji());
        if (drawing == null) {
            return textRun(emoji.text(), format);
        }
        EmojiNode node = new EmojiNode(emoji.emoji(), emoji.text(), drawing);
        if (format.address() != null) {
            makeLink(node, format.address());
        }
        return node;
    }

    /**
     * Adds the inlines of a table's cell, header or body, to its text flow, as {@link #addRuns} does a paragraph's,
     * but an image as text: an image icon followed by the image's alt text, both {@code markdown-image-cell}, which
     * the theme styles like a link, so the table stays compact and its column widths measure the image as the text it
     * is. The image is never loaded to show it. Its title is the tooltip of both, and a click on either opens the
     * image at full size; inside a link both are the link's runs. Both carry the image ({@link CellImage}), so the
     * context menu opens it too.
     */
    private void addCellRuns(TextFlow flow, List<Inline> content) {
        for (StyledRun run : styledRuns(content)) {
            switch (run) {
                case TextRun text -> flow.getChildren().add(textRun(text.text().toString(), text.format()));
                case EmojiRun emoji -> flow.getChildren().add(emojiNode(emoji.emoji(), emoji.format()));
                case ImageRun image -> addCellImage(flow, image.image(), image.format());
            }
        }
    }

    /**
     * Adds an image of a table's cell to its text flow as an image icon and its alt text, see {@link #addCellRuns}.
     *
     * @param format the format of the inlines around the image, a link's address among them
     */
    private void addCellImage(TextFlow flow, Image image, Format format) {
        FontIcon icon = FontIcon.of(BootstrapIcons.IMAGE);
        icon.getStyleClass().add("markdown-image-cell");
        if (format.address() != null) {
            icon.getStyleClass().add(RunStyle.LINK.styleClass());
        }
        List<Text> parts = new ArrayList<>(List.of(icon));
        String altText = cellAltText(image);
        if (altText != null) {
            Text alt = textRun(altText, format);
            alt.getStyleClass().add("markdown-image-cell");
            parts.add(alt);
        }
        CellImage cellImage = new CellImage(image.destination(), image.alt());
        for (Text part : parts) {
            cellImage.markShownBy(part);
            if (format.address() != null) {
                makeLink(part, format.address());
            } else {
                opensOnClick(part, cellImage);
                if (!image.title().isEmpty()) {
                    Tooltip.install(part, new Tooltip(image.title()));
                }
            }
            flow.getChildren().add(part);
        }
    }

    /**
     * The run of text an image of a table's cell shows after its icon: a no-break space and the alt text, so the alt
     * text never wraps away from its icon, and the column's longest word, which ends at white space, is the icon and
     * the alt text's first word together.
     *
     * @return the run's text, {@code null} for an image without alt text, which shows its icon alone
     */
    private static String cellAltText(Image image) {
        return image.alt().isEmpty() ? null : NO_BREAK_SPACE + image.alt();
    }

    /**
     * The texts the view's search runs through in a table's cell, header or body: the text the cell's flow shows,
     * derived from its inlines as {@link #addCellRuns} builds the flow's runs, without building them, so a cell never
     * drawn is searched too. An image's icon is a part of the flow no match takes, so the cell's text is split there:
     * a cell without images is one text, and each image starts a new one with the text the flow shows after the icon,
     * the no-break space and the alt text first. An emoji is in them as the text it counts as, though it is one
     * position of the flow, see {@link FlowText}.
     *
     * @param content the cell's inlines
     * @return the texts, one more than the cell has images, empty ones included
     */
    static List<String> cellSearchTexts(List<Inline> content) {
        List<String> texts = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        for (StyledRun run : styledRuns(content)) {
            switch (run) {
                case TextRun textRun -> text.append(textRun.text());
                case EmojiRun emojiRun -> text.append(emojiRun.emoji().text());
                case ImageRun imageRun -> {
                    texts.add(text.toString());
                    text.setLength(0);
                    String altText = cellAltText(imageRun.image());
                    if (altText != null) {
                        text.append(altText);
                    }
                }
            }
        }
        texts.add(text.toString());
        return texts;
    }

    /**
     * Makes the icon or the alt text of an image in a table's body cell open the image at full size, as a link's run
     * follows the link: a hand cursor, and a single click with the primary button without moving since the press
     * opens it. In a column header, which the same runs fill, a click sorts the column and opens nothing; the context
     * menu still opens the image there.
     */
    private void opensOnClick(Text part, CellImage image) {
        part.setCursor(Cursor.HAND);
        part.setOnMouseClicked(event -> {
            if (StillClick.matches(event) && Ancestors.nearest(part, TableColumnHeader.class, null) == null) {
                event.consume();
                images.open(image);
            }
        });
    }

    /**
     * The runs of inlines, see {@link #addRuns}, a soft line break as a space.
     */
    private static List<StyledRun> styledRuns(List<Inline> content) {
        return styledRuns(content, " ");
    }

    /**
     * The runs of inlines, see {@link #addRuns}, a soft line break as the text given.
     */
    private static List<StyledRun> styledRuns(List<Inline> content, String softBreak) {
        List<StyledRun> runs = new ArrayList<>();
        collectRuns(content, new Format(EnumSet.noneOf(RunStyle.class), null), softBreak, runs);
        return runs;
    }

    /**
     * A {@link Text} of one format: the classes of its styles, the monospace font for code, a link's behaviour. An
     * emoji without a drawing is a part of it, drawn without its variation selector ({@link OutlineText}) but where the
     * system draws it in colour.
     */
    private Text textRun(String content, Format format) {
        Text text = systemEmojisInColour || content.indexOf(OutlineText.SELECTOR) < 0 ? new Text(content)
                : new OutlineText(content);
        text.getStyleClass().add("markdown-text");
        for (RunStyle style : format.styles()) {
            text.getStyleClass().add(style.styleClass());
        }
        if (format.styles().contains(RunStyle.CODE)) {
            text.setStyle(MonospaceFont.style());
        }
        if (format.address() != null) {
            makeLink(text, format.address());
        }
        return text;
    }

    /**
     * The text inlines show, without their Markdown: code without its backticks, emphasis without its asterisks, a
     * link as its text, an image as its alt text, a soft break as a space.
     *
     * @param content the inlines
     * @return the visible text
     */
    static String visibleText(List<Inline> content) {
        StringBuilder visible = new StringBuilder();
        for (StyledRun run : styledRuns(content)) {
            switch (run) {
                case TextRun text -> visible.append(text.text());
                case EmojiRun emoji -> visible.append(emoji.emoji().text());
                case ImageRun image -> visible.append(image.image().alt());
            }
        }
        return visible.toString();
    }

    /**
     * Makes a run, or an emoji between the runs, a link: a hand cursor, the address as its tooltip, and a single click
     * with the primary button that hands the address to the link action. Being a run of the paragraph's text flow, a
     * long link wraps with it. The second click of a double click is ignored, so a double click follows a link once. A
     * click after the pointer moved since the press (JavaFX sends one when the release is on the pressed node) ends a
     * drag that selects text, so it follows nothing.
     */
    private void makeLink(Node part, String address) {
        part.setCursor(Cursor.HAND);
        Tooltip.install(part, new Tooltip(address));
        part.setOnMouseClicked(event -> {
            if (StillClick.matches(event)) {
                event.consume();
                linkAction.accept(address);
            }
        });
    }

    /**
     * Flattens inlines into runs. The parser limits how deep inlines nest, so the recursion stays shallow.
     *
     * @param format    the format of the inlines around the content
     * @param softBreak the text of a soft line break
     */
    private static void collectRuns(List<Inline> content, Format format, String softBreak, List<StyledRun> runs) {
        for (Inline inline : content) {
            switch (inline) {
                case PlainText plainText -> appendRun(plainText.text(), format, runs);
                case EmojiText emoji -> runs.add(new EmojiRun(emoji, format));
                case CodeSpan codeSpan -> appendCode(codeSpan.code(), format.with(RunStyle.CODE), runs);
                case Emphasis emphasis ->
                        collectRuns(emphasis.content(), format.with(RunStyle.EMPHASIS), softBreak, runs);
                case Strong strong -> collectRuns(strong.content(), format.with(RunStyle.STRONG), softBreak, runs);
                case Link link -> collectRuns(link.content(), format.link(link.destination()), softBreak, runs);
                case Image image -> runs.add(new ImageRun(image, format));
                case SoftBreak lineBreak -> appendRun(softBreak, format, runs);
                case HardBreak hardBreak -> appendRun("\n", format, runs);
            }
        }
    }

    /**
     * Appends the code of a code span, cut at its emojis: the document has them as characters of the code, since code
     * is literal, and only here do they become runs of their own.
     */
    private static void appendCode(String code, Format format, List<StyledRun> runs) {
        EmojiSet emojis = EmojiSet.standard();
        int from = 0;
        int position = 0;
        while (position < code.length()) {
            EmojiSet.Found found = emojis.at(code, position);
            if (found == null) {
                position++;
                continue;
            }
            if (from < position) {
                appendRun(code.substring(from, position), format, runs);
            }
            runs.add(new EmojiRun(new EmojiText(found.emoji(), found.text()), format));
            position = found.end();
            from = position;
        }
        if (from < code.length()) {
            appendRun(code.substring(from), format, runs);
        }
    }

    /**
     * Appends text to the last run if it is text of the same format, else starts a new run.
     */
    private static void appendRun(String text, Format format, List<StyledRun> runs) {
        if (!runs.isEmpty() && runs.getLast() instanceof TextRun last && last.format().equals(format)) {
            last.text().append(text);
        } else {
            runs.add(new TextRun(new StringBuilder(text), format));
        }
    }

    /**
     * A style a run of text can have, with the style class that shows it.
     */
    private enum RunStyle {
        STRONG("markdown-strong"),
        EMPHASIS("markdown-emphasis"),
        CODE("markdown-code"),
        LINK("markdown-link");

        private final String styleClass;

        RunStyle(String styleClass) {
            this.styleClass = styleClass;
        }

        private String styleClass() {
            return styleClass;
        }
    }

    /**
     * The format of a run: its styles and the link it belongs to. Adjacent text of equal format is one run.
     *
     * @param styles  the run's styles
     * @param address the address of the link around the run, {@code null} outside a link
     */
    private record Format(Set<RunStyle> styles, String address) {

        /**
         * This format with one more style.
         */
        private Format with(RunStyle style) {
            Set<RunStyle> combined = EnumSet.noneOf(RunStyle.class);
            combined.addAll(styles);
            combined.add(style);
            return new Format(combined, address);
        }

        /**
         * This format inside a link to an address: with the link style and the link's address.
         */
        private Format link(String linkAddress) {
            return new Format(with(RunStyle.LINK).styles(), linkAddress);
        }
    }

    /**
     * A run of inlines: text of one format, or an emoji or an image, each a run of its own.
     */
    private sealed interface StyledRun permits TextRun, EmojiRun, ImageRun {
    }

    /**
     * Text of one format, collected until the format changes.
     *
     * @param text   the text
     * @param format the format of the text
     */
    private record TextRun(StringBuilder text, Format format) implements StyledRun {
    }

    /**
     * An emoji of the set, a run of its own.
     *
     * @param emoji  the emoji and the text it counts as
     * @param format the format of the inlines around the emoji, a link's address among them
     */
    private record EmojiRun(EmojiText emoji, Format format) implements StyledRun {
    }

    /**
     * An image, a run of its own.
     *
     * @param image  the image
     * @param format the format of the inlines around the image, a link's address among them
     */
    private record ImageRun(Image image, Format format) implements StyledRun {
    }

    /**
     * What a render made of a block or a list item, for the next render of a new version of the text.
     *
     * @param source    the block or the list item, with the lines its nodes now carry
     * @param node      its node: a leaf block's, the box of a list or a quote, an item's row
     * @param container the quote or the list item it is, for copied text; {@code null} for any other block
     * @param marker    what a list item's row and container show of it beside its blocks: its marker as shown and as
     *                  copied, and its list's tightness; {@code null} for a block
     * @param parts     what was made of its parts: a list's items, a quote's or an item's blocks; empty for a leaf
     *                  block
     * @param reusable  whether its nodes can show it in a new version of the text: they hold no table and no image
     */
    private record Shown(Object source, Node node, BlockContainer container, String marker, List<Shown> parts,
                         boolean reusable) {

        /**
         * What a render made of a leaf block.
         */
        Shown(Block source, Node node, boolean reusable) {
            this(source, node, null, null, List.of(), reusable);
        }
    }

    /**
     * The counterparts in the last render of the blocks of one place or the items of one list: the blocks at the
     * start and at the end that are the same as the last render's there are paired with them, and each block between
     * them with the last render's at its index, if there is one between them too.
     */
    private static final class Counterparts {

        private final List<Shown> before;
        private final int count;

        /**
         * How many of the first blocks are the same as the first ones of the last render.
         */
        private final int start;

        /**
         * How many of the last blocks are the same as the last ones of the last render.
         */
        private final int end;

        /**
         * Pairs blocks or items with those of the last render.
         *
         * @param before what the last render made of the blocks or items of this place
         * @param now    the blocks or items of the new text
         */
        Counterparts(List<Shown> before, List<?> now) {
            this.before = before;
            this.count = now.size();
            int common = Math.min(before.size(), count);
            int same = 0;
            while (same < common && MovedBlocks.same(before.get(same).source(), now.get(same))) {
                same++;
            }
            start = same;
            same = 0;
            while (same < common - start && MovedBlocks.same(before.get(before.size() - 1 - same).source(),
                    now.get(count - 1 - same))) {
                same++;
            }
            end = same;
        }

        /**
         * The counterpart of a block or item.
         *
         * @param index its index among the new ones
         * @return what the last render made of its counterpart; {@code null} for none
         */
        Shown of(int index) {
            if (index < start) {
                return before.get(index);
            }
            if (index >= count - end) {
                return before.get(before.size() - (count - index));
            }
            return index < before.size() - end ? before.get(index) : null;
        }

        /**
         * Whether a block or item is known to be the same as its counterpart, its lines moved alike.
         *
         * @param index its index among the new ones
         * @return {@code true} for one of the same blocks at the start or the end
         */
        boolean same(int index) {
            return index < start || index >= count - end;
        }
    }
}
