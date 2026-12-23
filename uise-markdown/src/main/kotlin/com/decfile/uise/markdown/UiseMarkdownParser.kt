/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.markdown

import androidx.compose.runtime.Immutable
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser

/** The link schemes that are tappable unless [UiseMarkdownOptions.allowedLinkSchemes] says otherwise. */
val UiseDefaultLinkSchemes: Set<String> = setOf("http", "https", "mailto", "ftp", "ftps", "tel")

/**
 * What [uiseParseMarkdown] allows and limits. Keep one instance, or `remember` it: a new [findLinks] function
 * on every recomposition makes the composable parse again.
 */
@Immutable
data class UiseMarkdownOptions(
    /** A link with another scheme stays plain text. An app adds the schemes of its own links here. */
    val allowedLinkSchemes: Set<String> = UiseDefaultLinkSchemes,
    /**
     * Finds the links typed into a piece of text that is neither code nor already a link. The default is
     * [uiseFindLinks]. What it returns has to have an allowed scheme too.
     */
    val findLinks: (String) -> List<UiseTextLink> = ::uiseFindLinks,
    /** More than this of a markdown text is cut off; a longer plain text is shown without links. */
    val maxSourceChars: Int = 65_536,
    /** Links beyond this count stay plain text. */
    val maxLinks: Int = 128,
    /** A markdown text with more blocks than this is shown unformatted, as it would be slow to lay out. */
    val maxBlocks: Int = MAX_BLOCKS,
    /** A longer link that was typed as it is, not written as `[title](url)`, is shortened in the middle for display. */
    val maxDisplayedUrlChars: Int = 64,
    /**
     * A single new line of markdown is a new line, as a chat writes it. `false` reads it as CommonMark does, as a
     * space: for a document, such as a file.
     */
    val hardLineBreaks: Boolean = true,
)

/** Deeper quotes and lists are shown on the level of this one. */
internal const val MAX_BLOCK_DEPTH = 8

/** The default of [UiseMarkdownOptions.maxBlocks]. A table too large for the parser is shown unformatted too. */
internal const val MAX_BLOCKS = 500

private const val MAX_PARSER_DEPTH = 32
private const val MAX_TABLE_CELLS = 1000

private val parser: Parser by lazy {
    val extensions =
        listOf(
            TablesExtension.builder().maxCells(MAX_TABLE_CELLS).build(),
            StrikethroughExtension.create(),
        )
    Parser.builder()
        .extensions(extensions)
        // Without HtmlBlock: HTML is not interpreted, it stays the text the user typed.
        .enabledBlockTypes(
            setOf(
                Heading::class.java,
                ThematicBreak::class.java,
                FencedCodeBlock::class.java,
                IndentedCodeBlock::class.java,
                BlockQuote::class.java,
                ListBlock::class.java,
            ),
        )
        .maxOpenBlockParsers(MAX_PARSER_DEPTH)
        // For the task boxes: see markTasks.
        .includeSourceSpans(IncludeSourceSpans.BLOCKS)
        .build()
}

/**
 * Reads [text]. It does not use Android and can run on any thread; it does not throw on any input.
 *
 * Markdown is read as a chat writes it: a single new line is a new line ([UiseMarkdownOptions.hardLineBreaks]). `_text_` and `__text__` are
 * underlined, `*text*` is italic. HTML is not interpreted, and images are never loaded: their description is
 * shown instead.
 */
fun uiseParseMarkdown(
    text: String,
    format: UiseTextFormat = UiseTextFormat.Markdown,
    options: UiseMarkdownOptions = UiseMarkdownOptions(),
): UiseMarkdownDocument =
    when (format) {
        UiseTextFormat.Plain -> plainDocument(text, options)
        UiseTextFormat.Markdown -> markdownDocument(text, options)
    }

private fun plainDocument(text: String, options: UiseMarkdownOptions): UiseMarkdownDocument {
    if (text.isEmpty()) return UiseMarkdownDocument(emptyList())
    val content =
        if (text.length > options.maxSourceChars) {
            UiseInlineText(text)
        } else {
            InlineBuilder(options, LinkBudget(options.maxLinks), elide = true).run {
                plain(text)
                build()
            }
        }
    return UiseMarkdownDocument(listOf(UiseMarkdownBlock.Paragraph(content)), uiseLargeEmoji(text))
}

private fun markdownDocument(text: String, options: UiseMarkdownOptions): UiseMarkdownDocument {
    val source = text.cut(options.maxSourceChars)
    val unformatted = UiseMarkdownDocument(listOf(UiseMarkdownBlock.Paragraph(UiseInlineText(source))))
    val tree = parseOrNull(source) ?: return unformatted
    val walker = Walker(options)
    val blocks = mutableListOf<UiseMarkdownBlock>()
    walker.children(tree, blocks, depth = 0)
    // A text of link definitions only would vanish; one with too many blocks would be slow to lay out.
    if (walker.blockCount > options.maxBlocks || (blocks.isEmpty() && source.isNotBlank())) return unformatted
    return UiseMarkdownDocument(blocks, largeEmojiOf(blocks))
}

/** `null` if the parser gave up, as it does for a table with more than [MAX_TABLE_CELLS] cells. */
private fun parseOrNull(source: String): Node? =
    try {
        parser.parse(source).also { markTasks(it, source) }
    } catch (_: RuntimeException) {
        null
    } catch (_: StackOverflowError) {
        null
    }

/** The box of a task item, as GitHub writes it, and the text after it. */
private val TaskBox = Regex("""^\[([xX\s])]\s+(.*)""")

/**
 * Marks the task items as commonmark's task list extension does, but only where the box is written as it is. The
 * extension reads the text after escapes, so `- \[x\] text` would get a box too.
 */
private fun markTasks(node: Node, source: String) {
    var child = node.firstChild
    while (child != null) {
        if (child is ListItem) markTask(child, source)
        markTasks(child, source)
        child = child.next
    }
}

private fun markTask(item: ListItem, source: String) {
    val paragraph = item.firstChild as? Paragraph ?: return
    val text = paragraph.firstChild as? Text ?: return
    val match = TaskBox.matchEntire(text.literal) ?: return
    val start = paragraph.sourceSpans.firstOrNull()?.inputIndex ?: return
    if (source.getOrNull(start) != '[') return
    item.prependChild(TaskListItemMarker(match.groupValues[1].equals("x", ignoreCase = true)))
    text.literal = match.groupValues[2]
}

private fun largeEmojiOf(blocks: List<UiseMarkdownBlock>): List<String> {
    val content = (blocks.singleOrNull() as? UiseMarkdownBlock.Paragraph)?.content ?: return emptyList()
    // A link has to stay tappable, and code is shown as code.
    if (content.links.isNotEmpty() || content.styles.any { it.style == UiseInlineStyle.Code }) return emptyList()
    return uiseLargeEmoji(content.text)
}

private fun String.cut(length: Int): String =
    when {
        this.length <= length -> this
        length > 0 && this[length - 1].isHighSurrogate() -> substring(0, length - 1)
        else -> substring(0, length.coerceAtLeast(0))
    }

private fun Node.childNodes(): Sequence<Node> = generateSequence(firstChild) { it.next }

/** Turns the parser's tree into blocks. The parser limits how deep that tree can be. */
private class Walker(private val options: UiseMarkdownOptions) {
    private val links = LinkBudget(options.maxLinks)

    var blockCount = 0
        private set

    fun children(parent: Node, into: MutableList<UiseMarkdownBlock>, depth: Int) {
        parent.childNodes().forEach { block(it, into, depth) }
    }

    private fun block(node: Node, into: MutableList<UiseMarkdownBlock>, depth: Int) {
        if (blockCount > options.maxBlocks) return
        blockCount++
        when (node) {
            is Paragraph -> into.add(UiseMarkdownBlock.Paragraph(inline(node)))
            is Heading -> into.add(UiseMarkdownBlock.Heading(node.level, inline(node)))
            is FencedCodeBlock -> into.add(code(node.literal, node.info))
            is IndentedCodeBlock -> into.add(code(node.literal, null))
            is ThematicBreak -> into.add(UiseMarkdownBlock.Divider)
            is TableBlock -> into.add(table(node))
            is BlockQuote ->
                if (depth < MAX_BLOCK_DEPTH) {
                    val inner = mutableListOf<UiseMarkdownBlock>()
                    children(node, inner, depth + 1)
                    into.add(UiseMarkdownBlock.Quote(inner))
                } else {
                    children(node, into, depth)
                }
            is ListBlock ->
                if (depth < MAX_BLOCK_DEPTH) {
                    into.add(list(node, depth))
                } else {
                    node.childNodes().forEach { children(it, into, depth) }
                }
            // What an unknown block holds is not lost.
            else -> children(node, into, depth)
        }
    }

    private fun code(literal: String, info: String?) =
        UiseMarkdownBlock.Code(
            code = literal.removeSuffix("\n"),
            language = info?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() },
        )

    private fun list(node: ListBlock, depth: Int): UiseMarkdownBlock.ListBlock {
        val items =
            node.childNodes().filterIsInstance<ListItem>().map { item ->
                blockCount++
                val blocks = mutableListOf<UiseMarkdownBlock>()
                var checked: Boolean? = null
                item.childNodes().forEach { child ->
                    if (child is TaskListItemMarker) checked = child.isChecked else block(child, blocks, depth + 1)
                }
                UiseListItem(blocks, checked)
            }.toList()
        val start = (node as? OrderedList)?.markerStartNumber
        return UiseMarkdownBlock.ListBlock(items, ordered = node !is BulletList, start = start ?: 1)
    }

    private fun table(node: TableBlock): UiseMarkdownBlock.Table {
        // TableHead and TableBody hold the rows.
        val rows =
            node.childNodes()
                .flatMap { it.childNodes() }
                .filterIsInstance<TableRow>()
                .map { row -> row.childNodes().filterIsInstance<TableCell>().map(::inline).toList() }
                .toList()
        val header = rows.firstOrNull().orEmpty()
        val body =
            rows.drop(1).map { row -> List(header.size) { row.getOrNull(it) ?: UiseInlineText("") } }
        return UiseMarkdownBlock.Table(header, body)
    }

    private fun inline(node: Node): UiseInlineText {
        val builder = InlineBuilder(options, links, elide = true)
        builder.children(node)
        return builder.build()
    }
}

private class LinkBudget(private var left: Int) {
    fun take(): Boolean = (left > 0).also { if (it) left-- }
}

/**
 * Collects the text of one paragraph. Plain runs are gathered first, so that a link is found in one piece even
 * where the parser split the text, at an `_` for example.
 */
private class InlineBuilder(
    private val options: UiseMarkdownOptions,
    private val budget: LinkBudget,
    private val elide: Boolean,
) {
    private val text = StringBuilder()
    private val styles = mutableListOf<UiseStyleRange>()
    private val links = mutableListOf<UiseTextLink>()
    private val pending = StringBuilder()
    private var inLink = false

    fun build(): UiseInlineText {
        flush()
        return UiseInlineText(text.toString(), styles.toList(), links.toList())
    }

    fun plain(piece: String) {
        pending.append(piece)
    }

    /** The parser limits how deep inline nodes nest. */
    fun children(node: Node) {
        node.childNodes().forEach(::append)
    }

    private fun append(node: Node) {
        when (node) {
            is Text -> plain(node.literal)
            is SoftLineBreak -> plain(if (options.hardLineBreaks) "\n" else " ")
            is HardLineBreak -> plain("\n")
            is HtmlInline -> plain(node.literal)
            is Code -> styled(UiseInlineStyle.Code) { text.append(node.literal) }
            is Emphasis -> styled(emphasis(node.openingDelimiter, UiseInlineStyle.Italic)) { children(node) }
            is StrongEmphasis -> styled(emphasis(node.openingDelimiter, UiseInlineStyle.Bold)) { children(node) }
            is Strikethrough -> styled(UiseInlineStyle.Strikethrough) { children(node) }
            is Link -> linked(node.destination) { children(node) }
            is Image -> image(node)
            else -> children(node)
        }
    }

    private fun emphasis(delimiter: String, ofAsterisk: UiseInlineStyle) =
        if (delimiter.startsWith('_')) UiseInlineStyle.Underline else ofAsterisk

    private fun styled(style: UiseInlineStyle, content: () -> Unit) {
        flush()
        val start = text.length
        content()
        flush()
        if (text.length > start) styles.add(UiseStyleRange(style, start, text.length))
    }

    private fun linked(url: String, content: () -> Unit) {
        flush()
        val start = text.length
        val outer = inLink
        inLink = true
        content()
        flush()
        inLink = outer
        if (!inLink && text.length > start && uiseIsLinkAllowed(url, options.allowedLinkSchemes) && budget.take()) {
            links.add(UiseTextLink(start, text.length, url))
        }
    }

    private fun image(node: Image) {
        linked(node.destination) {
            val before = text.length
            children(node)
            flush()
            if (text.length == before) text.append(node.destination)
        }
    }

    /** Appends the gathered plain text, with the links in it. */
    private fun flush() {
        if (pending.isEmpty()) return
        val run = pending.toString()
        pending.setLength(0)
        var done = 0
        if (!inLink) {
            for (link in options.findLinks(run).sortedBy { it.start }) {
                val inside = link.start >= done && link.end <= run.length && link.start < link.end
                if (!inside || !uiseIsLinkAllowed(link.url, options.allowedLinkSchemes) || !budget.take()) continue
                text.append(run, done, link.start)
                val start = text.length
                val shown = run.substring(link.start, link.end)
                text.append(if (elide) elideMiddle(shown, options.maxDisplayedUrlChars) else shown)
                links.add(UiseTextLink(start, text.length, link.url))
                done = link.end
            }
        }
        text.append(run, done, run.length)
    }
}

private fun elideMiddle(text: String, maxChars: Int): String {
    if (text.length <= maxChars || maxChars <= 3) return text
    var head = (maxChars - 1) / 2
    var tail = maxChars - 1 - head
    if (text[head - 1].isHighSurrogate()) head--
    if (text[text.length - tail].isLowSurrogate()) tail--
    return text.substring(0, head) + '\u2026' + text.substring(text.length - tail)
}
