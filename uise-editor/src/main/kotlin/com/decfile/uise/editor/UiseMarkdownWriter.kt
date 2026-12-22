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

package com.decfile.uise.editor

import com.decfile.uise.markdown.UiseInlineStyle
import com.decfile.uise.markdown.UiseInlineText
import com.decfile.uise.markdown.UiseMarkdownBlock
import com.decfile.uise.markdown.UiseMarkdownOptions
import com.decfile.uise.markdown.UiseTextFormat
import com.decfile.uise.markdown.uiseParseMarkdown

/**
 * [rich] as markdown, as a chat reads it: every new line is a line break. Mentions are written as links to
 * `mentionScheme:target`, or as their text when [mentionScheme] is null.
 *
 * A style that markdown cannot express at its place is left out there: an underline inside a word, for example.
 * Leading spaces of a line are written as no-break spaces, trailing ones are dropped, and an empty line is written as
 * a zero-width space, so that the blank line survives. Inline code typed as backticks (`like this`) is written as code
 * and not escaped.
 */
fun uiseWriteMarkdown(rich: UiseRichText, mentionScheme: String? = null): String =
    // Inline code typed as backticks is written as the code it is, as a typed fence is kept (desktop
    // convertLiteralCodeSpansForExport); here and not in the writer, which writes exactly the model it is given.
    UiseMarkdownWriter(mentionScheme).write(withLiteralCodeSpans(rich), fences = true)

/** [text] as markdown that shows it as it is, line by line. */
fun uiseEscapeMarkdown(text: String): String = UiseMarkdownWriter(null).write(UiseRichText(text), fences = false)

/** Stands for an empty line, which markdown would drop. */
internal const val BLANK_LINE_MARKER = "\u200B"

private const val NBSP = '\u00A0'
private const val BOLD = 1
private const val ITALIC = 2
private const val UNDERLINE = 4
private const val STRIKE = 8
private val EmphasisBits = intArrayOf(BOLD, ITALIC, UNDERLINE, STRIKE)

/** How many times a line is written again with one more style left out before it is written more plainly. */
private const val MAX_REPAIRS = 24
private const val MAX_LIST_NUMBER = 999_999_999

private fun marker(bit: Int): String =
    when (bit) {
        BOLD -> "**"
        ITALIC -> "*"
        UNDERLINE -> "_"
        else -> "~~"
    }

internal fun emphasisBit(style: UiseRichStyle): Int =
    when (style) {
        UiseRichStyle.Bold -> BOLD
        UiseRichStyle.Italic -> ITALIC
        UiseRichStyle.Underline -> UNDERLINE
        UiseRichStyle.Strikethrough -> STRIKE
        else -> 0
    }

private fun emphasisBit(style: UiseInlineStyle): Int =
    when (style) {
        UiseInlineStyle.Bold -> BOLD
        UiseInlineStyle.Italic -> ITALIC
        UiseInlineStyle.Underline -> UNDERLINE
        UiseInlineStyle.Strikethrough -> STRIKE
        UiseInlineStyle.Code -> 0
    }

/** The text of one line and the formatting of each of its characters. */
internal class LineContent(
    val text: String,
    /** Bits of the emphasis styles. Always 0 on code. */
    val emph: IntArray,
    val code: BooleanArray,
    /** The address of the link or mention a character is part of. */
    val link: Array<String?>,
) {
    val length: Int get() = text.length

    fun hasFormatting(): Boolean = emph.any { it != 0 } || code.any { it } || link.any { it != null }

    fun copy(): LineContent = LineContent(text, emph.copyOf(), code.copyOf(), link.copyOf())

    /** The text with its code and links, without emphasis. */
    fun withoutEmphasis(): LineContent = LineContent(text, IntArray(length), code.copyOf(), link.copyOf())

    /** The text without any formatting. */
    fun plain(): LineContent = LineContent(text, IntArray(length), BooleanArray(length), arrayOfNulls(length))
}

/**
 * A line of [text] with formatting set by [style]. Spaces at the ends that are not code are changed as markdown needs:
 * trailing ones are dropped and leading ones become no-break spaces, as markdown would drop both.
 */
internal fun lineContentOf(text: String, style: (LineContentBuilder) -> Unit): LineContent {
    val builder = LineContentBuilder(text)
    style(builder)
    return builder.build()
}

internal class LineContentBuilder(private val text: String) {
    private val emph = IntArray(text.length)
    private val code = BooleanArray(text.length)
    private val link = arrayOfNulls<String>(text.length)

    private fun range(start: Int, end: Int) = start.coerceAtLeast(0) until end.coerceAtMost(text.length)

    fun emphasis(bit: Int, start: Int, end: Int) {
        for (i in range(start, end)) emph[i] = emph[i] or bit
    }

    fun code(start: Int, end: Int) {
        for (i in range(start, end)) code[i] = true
    }

    /** A link to [url]. The first one given for a character counts, unless [over] is set. */
    fun link(url: String, start: Int, end: Int, over: Boolean = false) {
        for (i in range(start, end)) if (over || link[i] == null) link[i] = url
    }

    private fun isLooseSpace(i: Int) = (text[i] == ' ' || text[i] == '\t') && !code[i]

    fun build(): LineContent {
        var end = text.length
        while (end > 0 && isLooseSpace(end - 1)) end--
        val chars = text.substring(0, end).toCharArray()
        var lead = 0
        while (lead < end && isLooseSpace(lead)) chars[lead++] = NBSP
        for (i in 0 until end) if (code[i]) emph[i] = 0
        return LineContent(String(chars), emph.copyOf(end), code.copyOf(end), link.copyOf(end))
    }
}

internal class UiseMarkdownWriter(private val mentionScheme: String?) {
    /** How many runs of a style were left out, for the tests. */
    var dropped: Int = 0
        private set

    fun write(rich: UiseRichText, fences: Boolean): String {
        val lines = rich.text.split('\n')
        val roles = if (fences) uiseFenceRoles(rich) else List(lines.size) { UiseFenceRole.None }
        val numbers = listNumbers(rich.lines)
        val starts = IntArray(lines.size)
        for (i in 1 until lines.size) starts[i] = starts[i - 1] + lines[i - 1].length + 1

        // Empty lines at the end are not part of a message.
        var count = lines.size
        while (
            count > 0 &&
            roles[count - 1] == UiseFenceRole.None &&
            rich.lines[count - 1].kind == UiseLineKind.Paragraph &&
            lines[count - 1].isSpacesOnly()
        ) {
            count--
        }

        val out = StringBuilder()
        var previousQuote = -1
        var i = 0
        while (i < count) {
            val format = rich.lines[i]
            val quote = format.quote
            val prefix = quotePrefix(quote)
            if (previousQuote >= 0) {
                out.append('\n').append(quotePrefix(minOf(previousQuote, quote)).trimEnd()).append('\n')
            }
            previousQuote = quote
            fun content(line: Int, heading: Boolean = false) =
                inline(lineContent(rich, starts[line], lines[line]), heading)
            when {
                roles[i] == UiseFenceRole.Open -> {
                    val opener = uiseFenceDelimiter(lines[i]) ?: "```"
                    var j = i
                    var closed = false
                    while (j < count && (j == i || roles[j] == UiseFenceRole.Inside || roles[j] == UiseFenceRole.Close)) {
                        if (j > i) out.append('\n')
                        out.append(prefix).append(lines[j])
                        closed = roles[j] == UiseFenceRole.Close
                        j++
                        if (closed) break
                    }
                    if (!closed) out.append('\n').append(prefix).append(opener)
                    i = j
                }
                format.kind == UiseLineKind.Raw -> {
                    var j = i
                    while (j < count && rich.lines[j].kind == UiseLineKind.Raw && rich.lines[j].quote == quote) {
                        if (j > i) out.append('\n')
                        out.append(prefix).append(lines[j])
                        j++
                    }
                    i = j
                }
                format.kind is UiseLineKind.Heading -> {
                    val level = (format.kind as UiseLineKind.Heading).level.coerceIn(1, 6)
                    out.append(prefix).append("#".repeat(level)).append(' ').append(content(i, heading = true))
                    i++
                }
                format.kind == UiseLineKind.Divider -> {
                    out.append(prefix).append("- - -")
                    i++
                }
                listLevel(format.kind) != null -> {
                    var j = i
                    while (
                        j < count &&
                        roles[j] == UiseFenceRole.None &&
                        listLevel(rich.lines[j].kind) != null &&
                        rich.lines[j].quote == quote
                    ) {
                        j++
                    }
                    writeList(out, rich, i until j, numbers) { content(it) }
                    i = j
                }
                else -> {
                    var j = i
                    while (
                        j < count &&
                        roles[j] == UiseFenceRole.None &&
                        rich.lines[j].kind == UiseLineKind.Paragraph &&
                        rich.lines[j].quote == quote
                    ) {
                        if (j > i) out.append('\n')
                        out.append(prefix).append(content(j))
                        j++
                    }
                    i = j
                }
            }
        }
        return out.toString()
    }

    private class OpenItem(val contentIndent: Int)

    private fun writeList(
        out: StringBuilder,
        rich: UiseRichText,
        range: IntRange,
        numbers: IntArray,
        content: (Int) -> String,
    ) {
        val prefix = quotePrefix(rich.lines[range.first].quote)
        val open = ArrayList<OpenItem>()
        for (line in range) {
            if (line > range.first) out.append('\n')
            val format = rich.lines[line]
            val level = listLevel(format.kind)!!
            if (format.continues && open.isNotEmpty()) {
                val item = minOf(level, open.size - 1)
                if (open.size > item + 1) {
                    // After deeper items a line would go on with their text; a blank line ends them first.
                    while (open.size > item + 1) open.removeAt(open.size - 1)
                    out.append(prefix.trimEnd()).append('\n')
                }
                out.append(prefix).append(" ".repeat(open[item].contentIndent)).append(content(line))
                continue
            }
            // A level is never deeper than one below the item above.
            val effective = minOf(level, open.size)
            while (open.size > effective) open.removeAt(open.size - 1)
            val indent = open.lastOrNull()?.contentIndent ?: 0
            val kind = format.kind
            if (kind is UiseLineKind.Numbered && open.isNotEmpty() && effective == open.size && numbers[line] != 1) {
                // A numbered list that does not start at 1 cannot interrupt the text of the item above
                // (CommonMark 5.2): a blank line ends that text first.
                out.append(prefix.trimEnd()).append('\n')
            }
            val marker =
                if (kind is UiseLineKind.Numbered) {
                    "${numbers[line].coerceIn(0, MAX_LIST_NUMBER)}. "
                } else {
                    "- "
                }
            val task =
                when ((kind as? UiseLineKind.Bullet)?.checked) {
                    true -> "[x] "
                    false -> "[ ] "
                    null -> ""
                }
            open.add(OpenItem(indent + marker.length))
            out.append(prefix).append(" ".repeat(indent)).append(marker).append(task).append(content(line))
        }
    }

    private fun lineContent(rich: UiseRichText, start: Int, line: String): LineContent =
        lineContentOf(line) { content ->
            for (span in rich.spans) {
                if (span.end <= start || span.start >= start + line.length) continue
                val from = span.start - start
                val to = span.end - start
                when (val style = span.style) {
                    UiseRichStyle.Code -> content.code(from, to)
                    is UiseRichStyle.Link -> content.link(style.url, from, to)
                    is UiseRichStyle.Mention ->
                        if (mentionScheme != null) content.link("$mentionScheme:${style.target}", from, to, over = true)
                    else -> content.emphasis(emphasisBit(style), from, to)
                }
            }
        }

    /** Inline markdown of a table cell, as the loader keeps a table. */
    fun cell(cell: UiseInlineText): String {
        val content =
            lineContentOf(cell.text.replace('\n', ' ')) { builder ->
                for (range in cell.styles) {
                    if (range.style == UiseInlineStyle.Code) {
                        builder.code(range.start, range.end)
                    } else {
                        builder.emphasis(emphasisBit(range.style), range.start, range.end)
                    }
                }
                for (link in cell.links) builder.link(link.url, link.start, link.end)
            }
        return if (content.length == 0) "" else inline(content, heading = false)
    }

    // --- One line ---

    /**
     * The markdown of one line. It is read back with the parser of `:uise-markdown`: where the parser reads a style
     * differently, that style is left out for its run and the line is written again. If that does not help, every
     * punctuation character is escaped; as a last resort the line is written without formatting.
     */
    fun inline(content: LineContent, heading: Boolean): String {
        if (content.length == 0) return BLANK_LINE_MARKER
        if (!content.hasFormatting()) return render(content, heading, escapeAll = false)
        // Where the text itself reads differently, no single run can be blamed: emphasis goes as a whole, then all.
        val candidates = listOf(content, content.withoutEmphasis())
        for ((index, candidate) in candidates.withIndex()) {
            if (index > 0 && !candidate.hasFormatting()) break
            for (escapeAll in listOf(false, true)) {
                var current = candidate
                var left = index
                for (attempt in 0 until MAX_REPAIRS) {
                    val markdown = render(current, heading, escapeAll)
                    val mismatch = check(markdown, current)
                    if (mismatch == null) {
                        dropped += left
                        // The styles that needed every mark escaped may be gone by now.
                        if (escapeAll) {
                            val plainer = render(current, heading, escapeAll = false)
                            if (check(plainer, current) == null) return plainer
                        }
                        return markdown
                    }
                    current = leaveOut(current, mismatch) ?: break
                    left++
                }
            }
        }
        dropped++
        val plain = content.plain()
        val markdown = render(plain, heading, escapeAll = false)
        return if (check(markdown, plain) == null) markdown else render(plain, heading, escapeAll = true)
    }

    private sealed interface Mismatch {
        /** The text itself reads differently: no style can be left out to repair that. */
        data object Text : Mismatch

        data class Code(val index: Int) : Mismatch

        data class Link(val index: Int) : Mismatch

        data class Emphasis(val index: Int, val missing: Int, val extra: Int) : Mismatch
    }

    /** Where [markdown] does not read as [content], or null. Emphasis on spaces and code does not count. */
    private fun check(markdown: String, content: LineContent): Mismatch? {
        val schemes =
            content.link.filterNotNull().mapNotNullTo(HashSet()) { url -> url.substringBefore(':', "").ifEmpty { null } }
        val options =
            UiseMarkdownOptions(
                allowedLinkSchemes = schemes,
                findLinks = { emptyList() },
                maxSourceChars = Int.MAX_VALUE,
                maxLinks = Int.MAX_VALUE,
                maxBlocks = Int.MAX_VALUE,
            )
        val block = uiseParseMarkdown(markdown, UiseTextFormat.Markdown, options).blocks.singleOrNull()
        val parsed = (block as? UiseMarkdownBlock.Paragraph)?.content ?: return Mismatch.Text
        if (parsed.text != content.text) return Mismatch.Text
        val emph = IntArray(content.length)
        val code = BooleanArray(content.length)
        val link = arrayOfNulls<String>(content.length)
        for (range in parsed.styles) {
            for (i in range.start until range.end) {
                if (range.style == UiseInlineStyle.Code) code[i] = true else emph[i] = emph[i] or emphasisBit(range.style)
            }
        }
        for (range in parsed.links) for (i in range.start until range.end) link[i] = range.url
        for (i in 0 until content.length) {
            if (link[i] != content.link[i]) return Mismatch.Link(i)
            if (code[i] != content.code[i]) return Mismatch.Code(i)
        }
        for (i in 0 until content.length) {
            if (content.code[i] || isSpaceChar(content.text[i])) continue
            val wanted = content.emph[i]
            if (emph[i] != wanted) return Mismatch.Emphasis(i, wanted and emph[i].inv(), emph[i] and wanted.inv())
        }
        return null
    }

    /** [content] with the formatting that [mismatch] points at left out on its run, or null for nothing to leave out. */
    private fun leaveOut(content: LineContent, mismatch: Mismatch): LineContent? {
        val result = content.copy()
        when (mismatch) {
            Mismatch.Text -> return null
            is Mismatch.Link -> {
                val url = result.link[mismatch.index]
                if (url == null) return null
                var i = mismatch.index
                while (i > 0 && result.link[i - 1] == url) i--
                while (i < result.length && result.link[i] == url) result.link[i++] = null
            }
            is Mismatch.Code -> {
                if (!result.code[mismatch.index]) return null
                var i = mismatch.index
                while (i > 0 && result.code[i - 1]) i--
                while (i < result.length && result.code[i]) result.code[i++] = false
            }
            is Mismatch.Emphasis -> {
                val emph = result.emph
                val bit = Integer.lowestOneBit(if (mismatch.missing != 0) mismatch.missing else mismatch.extra)
                // A style the parser added: leave out the run nearest to it that the line means to have.
                val at =
                    if (emph[mismatch.index] and bit != 0) {
                        mismatch.index
                    } else {
                        emph.indices.filter { emph[it] and bit != 0 }.minByOrNull { kotlin.math.abs(it - mismatch.index) }
                    }
                if (at == null) {
                    if (emph.none { it != 0 }) return null
                    emph.fill(0)
                    return result
                }
                var from = at
                var to = at
                while (from > 0 && (emph[from - 1] and bit != 0 || result.code[from - 1])) from--
                while (to < emph.size - 1 && (emph[to + 1] and bit != 0 || result.code[to + 1])) to++
                for (i in from..to) emph[i] = emph[i] and bit.inv()
            }
        }
        return result
    }

    // --- Rendering ---

    private sealed class Item {
        var emph = 0

        class Chr(val index: Int, val c: Char) : Item()

        class CodeRun(val text: String) : Item()

        class LinkUnit(val url: String, val items: List<Item>, val text: String) : Item()
    }

    private fun Item.isSpace(): Boolean = this is Item.Chr && isSpaceChar(c)

    private fun render(content: LineContent, heading: Boolean, escapeAll: Boolean): String {
        val items = items(content, 0, content.length, inLink = false)
        val out = StringBuilder()
        writeLevel(items, content, heading, escapeAll, out)
        return out.toString()
    }

    private fun items(content: LineContent, from: Int, to: Int, inLink: Boolean): List<Item> {
        val result = ArrayList<Item>()
        var i = from
        while (i < to) {
            val url = content.link[i]
            when {
                !inLink && url != null -> {
                    var j = i
                    while (j < to && content.link[j] == url) j++
                    result.add(Item.LinkUnit(url, items(content, i, j, inLink = true), content.text.substring(i, j)))
                    i = j
                }
                content.code[i] -> {
                    var j = i
                    while (j < to && content.code[j] && (inLink || content.link[j] == null)) j++
                    result.add(Item.CodeRun(content.text.substring(i, j)))
                    i = j
                }
                else -> {
                    result.add(Item.Chr(i, content.text[i]).also { it.emph = content.emph[i] })
                    i++
                }
            }
        }
        return result
    }

    /** Gives code and links the emphasis around them, and takes emphasis off spaces at the edges of its runs. */
    private fun shape(items: List<Item>) {
        val own = BooleanArray(items.size)
        for ((index, item) in items.withIndex()) {
            when (item) {
                is Item.Chr -> own[index] = true
                is Item.CodeRun -> Unit
                is Item.LinkUnit -> {
                    val chars = item.items.filterIsInstance<Item.Chr>().filterNot { it.isSpace() }
                    if (chars.isNotEmpty()) {
                        item.emph = chars.fold(chars.first().emph) { acc, c -> acc and c.emph }
                        own[index] = true
                    }
                }
            }
        }
        for ((index, item) in items.withIndex()) {
            if (own[index]) continue
            val before = (index - 1 downTo 0).firstOrNull { own[it] }?.let { items[it].emph } ?: 0
            val after = (index + 1 until items.size).firstOrNull { own[it] }?.let { items[it].emph } ?: 0
            item.emph = before and after
        }
        for (bit in EmphasisBits) {
            var i = 0
            while (i < items.size) {
                if (items[i].emph and bit == 0) {
                    i++
                    continue
                }
                var j = i
                while (j < items.size && items[j].emph and bit != 0) j++
                var a = i
                while (a < j && items[a].isSpace()) {
                    items[a].emph = items[a].emph and bit.inv()
                    a++
                }
                var b = j - 1
                while (b >= a && items[b].isSpace()) {
                    items[b].emph = items[b].emph and bit.inv()
                    b--
                }
                i = j
            }
        }
        for (item in items) {
            if (item is Item.LinkUnit) item.items.forEach { it.emph = it.emph and item.emph.inv() }
        }
    }

    private fun writeLevel(
        items: List<Item>,
        content: LineContent,
        heading: Boolean,
        escapeAll: Boolean,
        out: StringBuilder,
    ) {
        shape(items)
        val stack = ArrayList<Int>()
        // Opened before the next character that is not a space, so that no marker stands before a space.
        val pending = ArrayList<Int>()
        for ((index, item) in items.withIndex()) {
            val target = item.emph
            val logical = stack + pending
            val keep = logical.indexOfFirst { it and target == 0 }.let { if (it < 0) logical.size else it }
            for (k in logical.size - 1 downTo keep) {
                if (k >= stack.size) {
                    pending.removeAt(k - stack.size)
                } else {
                    out.append(marker(stack.removeAt(k)))
                }
            }
            val opened = (stack + pending).fold(0) { acc, bit -> acc or bit }
            val toOpen = EmphasisBits.filter { target and it != 0 && opened and it == 0 }
            // The style that goes on longest opens first, outside the others.
            toOpen.sortedByDescending { bit ->
                var end = index
                while (end < items.size && items[end].emph and bit != 0) end++
                end
            }.forEach(pending::add)
            if (!item.isSpace()) {
                pending.forEach { out.append(marker(it)) }
                stack.addAll(pending)
                pending.clear()
            }
            when (item) {
                is Item.Chr -> writeChar(item, items.getOrNull(index + 1), content, heading, escapeAll, out)
                is Item.CodeRun -> out.append(codeSpan(item.text))
                is Item.LinkUnit -> writeLink(item, content, heading, escapeAll, out)
            }
        }
        for (k in stack.size - 1 downTo 0) out.append(marker(stack[k]))
    }

    private fun writeLink(
        link: Item.LinkUnit,
        content: LineContent,
        heading: Boolean,
        escapeAll: Boolean,
        out: StringBuilder,
    ) {
        val plain = link.items.all { it is Item.Chr && it.emph == 0 }
        if (plain && link.text == link.url && AutolinkRegex.matches(link.url)) {
            out.append('<').append(link.url).append('>')
            return
        }
        out.append('[')
        writeLevel(link.items, content, heading, escapeAll, out)
        out.append("](").append(destination(link.url)).append(')')
    }

    private fun writeChar(
        item: Item.Chr,
        next: Item?,
        content: LineContent,
        heading: Boolean,
        escapeAll: Boolean,
        out: StringBuilder,
    ) {
        if (needsEscape(item.index, content, next, heading, escapeAll)) out.append('\\')
        out.append(item.c)
    }

    private fun needsEscape(
        index: Int,
        content: LineContent,
        next: Item?,
        heading: Boolean,
        escapeAll: Boolean,
    ): Boolean {
        val text = content.text
        val c = text[index]
        if (escapeAll && c.code < 128 && !c.isLetterOrDigit() && !c.isWhitespace() && c.code > 32) return true
        return when (c) {
            '\\', '`', '*', '~', '[', ']', '<', '|' -> true
            '_' -> !intraword(index, content)
            '!' -> next is Item.LinkUnit
            '&' -> EntityRegex.matchesAt(text, index)
            '#' -> index == 0 || (heading && text.substring(index).all { it == '#' })
            '+', '-', '=', '>' -> index == 0
            '.', ')' ->
                index in 1..9 &&
                    (0 until index).all { text[it] in '0'..'9' } &&
                    (index + 1 == text.length || isSpaceChar(text[index + 1]))
            else -> false
        }
    }

    /** An `_` between two letters or digits, with no change of format around it, cannot be read as a marker. */
    private fun intraword(index: Int, content: LineContent): Boolean {
        if (index == 0 || index + 1 >= content.length) return false
        val text = content.text
        if (!text[index - 1].isLetterOrDigit() || !text[index + 1].isLetterOrDigit()) return false
        return (index - 1..index + 1).all {
            content.emph[it] == content.emph[index] && !content.code[it] && content.link[it] == content.link[index]
        }
    }

    private companion object {
        val AutolinkRegex = Regex("[A-Za-z][A-Za-z0-9+.\\-]{1,31}:[^\\s<>\\x00-\\x1F]*")
        val EntityRegex = Regex("&(#[0-9]{1,7};|#[xX][0-9a-fA-F]{1,6};|[A-Za-z][A-Za-z0-9]{1,31};)")
    }
}

private fun String.isSpacesOnly(): Boolean = all { it == ' ' || it == '\t' }

private fun quotePrefix(level: Int): String = "> ".repeat(level)

/** Inline code: a fence one backtick longer than the longest run inside, padded where markdown would strip. */
internal fun codeSpan(text: String): String {
    var longest = 0
    var run = 0
    for (c in text) {
        run = if (c == '`') run + 1 else 0
        longest = maxOf(longest, run)
    }
    val fence = "`".repeat(longest + 1)
    val pad =
        text.startsWith('`') || text.endsWith('`') ||
            (text.length > 1 && text.first() == ' ' && text.last() == ' ' && text.any { it != ' ' })
    val space = if (pad) " " else ""
    return fence + space + text + space + fence
}

private val EntityInUrl = Regex("&(#[0-9]{1,7};|#[xX][0-9a-fA-F]{1,6};|[A-Za-z][A-Za-z0-9]{1,31};)")

/** A link address as markdown writes it: bare, or in angle brackets when it has characters a bare one cannot. */
internal fun destination(url: String): String {
    val angle = url.any { it.isWhitespace() || it.isISOControl() || it in "<>()\\" }
    val out = StringBuilder(url.length + 2)
    if (angle) out.append('<')
    for ((i, c) in url.withIndex()) {
        val escape =
            when (c) {
                '&' -> EntityInUrl.matchesAt(url, i)
                '\\', '<', '>' -> angle
                else -> false
            }
        if (escape) out.append('\\')
        out.append(c)
    }
    if (angle) out.append('>')
    return out.toString()
}
