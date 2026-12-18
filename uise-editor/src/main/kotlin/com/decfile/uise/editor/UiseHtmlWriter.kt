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

/**
 * [rich] as an HTML fragment, for the clipboard: what [uiseRichTextFromHtml] reads and what other apps show. Each line
 * is a `div`, a heading, a list item or a rule; quotes are `blockquote`s, lists nest as `ul` and `ol`, a block of code is
 * a `pre`. A mention is a link to `mentionScheme:target`, or its text when [mentionScheme] is null. The state of a task
 * is the ballot box that the editor shows, in the text of the item.
 *
 * Runs of spaces and spaces at the ends of lines are no-break spaces, so that they are shown.
 */
fun uiseWriteHtml(
    rich: UiseRichText,
    mentionScheme: String? = null,
): String = HtmlWriter(rich, mentionScheme).write()

private const val NBSP = "&nbsp;"

private class OpenList(val numbered: Boolean) {
    /** Whether the last item of the list is still open: a nested list or a continued line goes into it. */
    var itemOpen = false
}

private class HtmlWriter(
    private val rich: UiseRichText,
    private val mentionScheme: String?,
) {
    private val out = StringBuilder()
    private val starts = lineStarts()
    private var quote = 0
    private val lists = ArrayList<OpenList>()

    fun write(): String {
        val roles = uiseFenceRoles(rich)
        var line = 0
        while (line < rich.lines.size) {
            line = if (roles[line] == UiseFenceRole.None) writeLine(line) else writeBlock(line, roles)
        }
        closeLists(0)
        setQuote(0)
        return out.toString()
    }

    private fun lineStarts(): IntArray {
        val result = IntArray(rich.lines.size)
        var at = 0
        for (line in result.indices) {
            result[line] = at
            at = rich.text.indexOf('\n', at).let { if (it < 0) rich.text.length else it + 1 }
        }
        return result
    }

    private fun lineEnd(line: Int): Int = if (line + 1 < starts.size) starts[line + 1] - 1 else rich.text.length

    /** Writes the ordinary line [line]; returns the next line. */
    private fun writeLine(line: Int): Int {
        val format = rich.lines[line]
        setQuote(format.quote)
        val content = inline(line)
        when (val kind = format.kind) {
            is UiseLineKind.Bullet, is UiseLineKind.Numbered -> writeItem(format, kind, content)
            is UiseLineKind.Heading -> {
                closeLists(0)
                val tag = "h${kind.level.coerceIn(1, 6)}"
                out.append('<').append(tag).append('>').append(content.ifEmpty { "<br>" }).append("</").append(tag).append('>')
            }
            UiseLineKind.Divider -> {
                closeLists(0)
                out.append("<hr>")
            }
            else -> {
                closeLists(0)
                out.append("<div>").append(content.ifEmpty { "<br>" }).append("</div>")
            }
        }
        return line + 1
    }

    private fun writeItem(
        format: UiseLineFormat,
        kind: UiseLineKind,
        content: String,
    ) {
        val level = listLevel(kind) ?: 0
        val numbered = kind is UiseLineKind.Numbered
        closeLists(level + 1)
        val own = lists.getOrNull(level)
        if (format.continues && own != null && own.itemOpen) {
            // Another line of the item: a line break in it.
            out.append("<br>").append(content.ifEmpty { "<br>" })
            return
        }
        if (own != null) {
            if (own.numbered != numbered) {
                closeLists(level)
            } else if (own.itemOpen) {
                out.append("</li>")
                own.itemOpen = false
            }
        }
        while (lists.size < level + 1) {
            // A level that has no item above it, which normalised lines do not have: the item gets one.
            lists.lastOrNull()?.let { parent ->
                if (!parent.itemOpen) {
                    out.append("<li>")
                    parent.itemOpen = true
                }
            }
            val start = (kind as? UiseLineKind.Numbered)?.start ?: 1
            out.append(if (!numbered) "<ul>" else if (start != 1) "<ol start=\"$start\">" else "<ol>")
            lists.add(OpenList(numbered))
        }
        out.append("<li>")
        lists.last().itemOpen = true
        val task = (kind as? UiseLineKind.Bullet)?.checked
        if (task != null) out.append(if (task) "☑ " else "☐ ")
        out.append(content.ifEmpty { if (task == null) "<br>" else "" })
    }

    /** Writes the block of code that opens at [line]; returns the line after it. */
    private fun writeBlock(
        line: Int,
        roles: List<UiseFenceRole>,
    ): Int {
        setQuote(rich.lines[line].quote)
        closeLists(0)
        var next = line + 1
        val code = ArrayList<String>()
        while (next < roles.size && roles[next] == UiseFenceRole.Inside) {
            code.add(rich.text.substring(starts[next], lineEnd(next)))
            next++
        }
        if (next < roles.size && roles[next] == UiseFenceRole.Close) next++
        out.append("<pre><code>").append(escape(code.joinToString("\n"))).append("</code></pre>")
        return next
    }

    private fun closeLists(keep: Int) {
        while (lists.size > keep) {
            val list = lists.removeAt(lists.size - 1)
            if (list.itemOpen) out.append("</li>")
            out.append(if (list.numbered) "</ol>" else "</ul>")
        }
    }

    private fun setQuote(depth: Int) {
        if (depth == quote) return
        closeLists(0)
        while (quote > depth) {
            out.append("</blockquote>")
            quote--
        }
        while (quote < depth) {
            out.append("<blockquote>")
            quote++
        }
    }

    // --- Text ---

    /** The text of [line] with its styles. */
    private fun inline(line: Int): String {
        val start = starts[line]
        val end = lineEnd(line)
        if (start == end) return ""
        val spans = rich.spans.filter { it.start < end && it.end > start }
        val cuts = sortedSetOf(start, end)
        for (span in spans) {
            cuts += span.start.coerceIn(start, end)
            cuts += span.end.coerceIn(start, end)
        }
        val result = StringBuilder()
        cuts.toList().zipWithNext { from, to ->
            val active = spans.filter { it.start <= from && it.end >= to }.map { it.style }
            result.append(styled(text(from, to, start, end), active))
        }
        return result.toString()
    }

    /** The text from [from] to [to] of the line from [lineStart] to [lineEnd], escaped. */
    private fun text(
        from: Int,
        to: Int,
        lineStart: Int,
        lineEnd: Int,
    ): String {
        val result = StringBuilder()
        for (i in from until to) {
            val c = rich.text[i]
            when {
                // The first space of a run is shown by HTML; the others, and those at the ends of the line, are not.
                c == ' ' && (i == lineStart || i == lineEnd - 1 || rich.text[i - 1] == ' ') -> result.append(NBSP)
                else -> result.append(escape(c))
            }
        }
        return result.toString()
    }

    private fun styled(
        text: String,
        styles: List<UiseRichStyle>,
    ): String {
        var result = text
        // From the innermost out: code, strikethrough, underline, italic, bold, then the link.
        if (UiseRichStyle.Code in styles) result = "<code>$result</code>"
        if (UiseRichStyle.Strikethrough in styles) result = "<s>$result</s>"
        if (UiseRichStyle.Underline in styles) result = "<u>$result</u>"
        if (UiseRichStyle.Italic in styles) result = "<i>$result</i>"
        if (UiseRichStyle.Bold in styles) result = "<b>$result</b>"
        val address =
            styles.firstNotNullOfOrNull { style ->
                when (style) {
                    is UiseRichStyle.Link -> style.url
                    is UiseRichStyle.Mention -> mentionScheme?.let { "$it:${style.target}" }
                    else -> null
                }
            }
        return if (address == null) result else "<a href=\"${escape(address)}\">$result</a>"
    }

    private fun escape(text: String): String {
        val result = StringBuilder(text.length)
        for (c in text) result.append(escape(c))
        return result.toString()
    }

    private fun escape(c: Char): String =
        when (c) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "&quot;"
            else -> c.toString()
        }
}
