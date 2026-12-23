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

/** The table in markdown, with its formatting and links. */
fun UiseMarkdownBlock.Table.toMarkdown(): String {
    fun row(cells: List<UiseInlineText>) = cells.joinToString(" | ", "| ", " |") { it.write(MarkdownMarks) }
    return (listOf(row(header), header.joinToString("|", "|", "|") { "---" }) + rows.map(::row)).joinToString("\n")
}

/** The table as an HTML `<table>`, for apps that paste one as a table. */
fun UiseMarkdownBlock.Table.toHtml(): String =
    buildString {
        fun row(cells: List<UiseInlineText>, tag: String) =
            cells.joinTo(this, "", "<tr>", "</tr>") { "<$tag>${it.write(HtmlMarks)}</$tag>" }
        append("<table><thead>")
        row(header, "th")
        append("</thead><tbody>")
        rows.forEach { row(it, "td") }
        append("</tbody></table>")
    }

/** The bare texts of the cells, tabs between them and a line for each row, as a spreadsheet takes them. */
fun UiseMarkdownBlock.Table.toTabSeparated(): String =
    (listOf(header) + rows).joinToString("\n") { cells ->
        cells.joinToString("\t") { it.text.replace(Regex("[\t\r\n]+"), " ") }
    }

/** How formatted text is written. */
private interface Marks {
    fun open(style: UiseInlineStyle, text: String): String

    fun close(style: UiseInlineStyle, text: String): String

    fun openLink(url: String): String

    fun closeLink(url: String): String

    fun escape(text: String, code: Boolean): String
}

private object MarkdownMarks : Marks {
    private fun fence(text: String): String {
        val longest = Regex("`+").findAll(text).maxOfOrNull { it.value.length } ?: 0
        return "`".repeat(longest + 1)
    }

    // A backtick at the edge of the code needs a space between it and the fence.
    private fun gap(text: String) = if (text.startsWith('`') || text.endsWith('`')) " " else ""

    private fun mark(style: UiseInlineStyle) =
        when (style) {
            UiseInlineStyle.Bold -> "**"
            UiseInlineStyle.Italic -> "*"
            UiseInlineStyle.Underline -> "_"
            UiseInlineStyle.Strikethrough -> "~~"
            UiseInlineStyle.Code -> ""
        }

    override fun open(style: UiseInlineStyle, text: String) =
        if (style == UiseInlineStyle.Code) fence(text) + gap(text) else mark(style)

    override fun close(style: UiseInlineStyle, text: String) =
        if (style == UiseInlineStyle.Code) gap(text) + fence(text) else mark(style)

    override fun openLink(url: String) = "["

    override fun closeLink(url: String) = "](<${url.replace("|", "%7C").replace("<", "%3C").replace(">", "%3E")}>)"

    override fun escape(text: String, code: Boolean): String {
        val line = text.replace(Regex("[\r\n]+"), " ")
        return if (code) line.replace("|", "\\|") else line.replace(Regex("[\\\\`*_~\\[\\]|<&]")) { "\\" + it.value }
    }
}

private object HtmlMarks : Marks {
    private fun tag(style: UiseInlineStyle) =
        when (style) {
            UiseInlineStyle.Bold -> "b"
            UiseInlineStyle.Italic -> "i"
            UiseInlineStyle.Underline -> "u"
            UiseInlineStyle.Strikethrough -> "s"
            UiseInlineStyle.Code -> "code"
        }

    override fun open(style: UiseInlineStyle, text: String) = "<${tag(style)}>"

    override fun close(style: UiseInlineStyle, text: String) = "</${tag(style)}>"

    override fun openLink(url: String) = "<a href=\"${escape(url, false)}\">"

    override fun closeLink(url: String) = "</a>"

    override fun escape(text: String, code: Boolean) =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", "<br>")
}

/** A style or a link ([url]) over a part of the text. */
private class Run(val start: Int, val end: Int, val style: UiseInlineStyle?, val url: String?)

/**
 * Writes the text with [marks]. The runs may overlap in any way: one that ends inside another closes the other first
 * and opens it again after.
 */
private fun UiseInlineText.write(marks: Marks): String {
    val runs =
        links
            // A bare address is a link without any marks.
            .filter { marks !is MarkdownMarks || text.substring(it.start, it.end) != it.url }
            .map { Run(it.start, it.end, null, it.url) } +
            styles.map { Run(it.start, it.end, it.style, null) }
    val bare = if (marks is MarkdownMarks) links.filter { text.substring(it.start, it.end) == it.url } else emptyList()
    // Code is always innermost: nothing is formatted inside it.
    val ordered =
        runs.filter { it.end > it.start }
            .sortedWith(compareBy({ it.style == UiseInlineStyle.Code }, { it.start }, { -it.end }))
    val edges = (ordered.flatMap { listOf(it.start, it.end) } + bare.flatMap { listOf(it.start, it.end) } + 0 + text.length).distinct().sorted()
    return buildString {
        val open = ArrayList<Run>()
        fun content(run: Run) = text.substring(run.start, run.end)
        fun close(run: Run) {
            append(if (run.style != null) marks.close(run.style, content(run)) else marks.closeLink(run.url.orEmpty()))
        }
        edges.forEachIndexed { index, at ->
            val wanted = ordered.filter { it.start <= at && it.end > at }
            val kept = open.zip(wanted).takeWhile { (a, b) -> a === b }.size
            while (open.size > kept) close(open.removeAt(open.lastIndex))
            wanted.drop(kept).forEach {
                open += it
                append(if (it.style != null) marks.open(it.style, content(it)) else marks.openLink(it.url.orEmpty()))
            }
            val next = edges.getOrNull(index + 1) ?: return@forEachIndexed
            val piece = text.substring(at, next)
            val verbatim = bare.any { it.start <= at && it.end >= next }
            append(if (verbatim) piece.replace("|", "%7C") else marks.escape(piece, open.any { it.style == UiseInlineStyle.Code }))
        }
    }
}
