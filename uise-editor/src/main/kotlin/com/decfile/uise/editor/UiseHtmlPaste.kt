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

import com.decfile.uise.markdown.UiseDefaultLinkSchemes

/**
 * Formatted text from [html], as another app puts it on the clipboard. Kept: bold, italic, underline,
 * strikethrough, code (also set by CSS, as office suites do), links, headings, lists, quotes, blocks of code and rules.
 * Dropped: colours, fonts, sizes, images (their description stays) and table layout (a row becomes a line). Links to
 * `mentionScheme:target` become mentions.
 */
fun uiseRichTextFromHtml(html: String, mentionScheme: String? = null): UiseRichText =
    HtmlConverter(mentionScheme).convert(html)

private const val BOLD = 1
private const val ITALIC = 2
private const val UNDERLINE = 4
private const val STRIKE = 8

private val VoidTags = setOf("br", "hr", "img", "meta", "link", "input", "wbr", "col", "area", "base", "source", "embed")
private val SkippedTags = setOf("head", "style", "script", "title", "template", "noscript", "svg", "math")
private val BlockTags =
    setOf(
        "p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li", "ul", "ol", "blockquote", "pre", "table", "tr",
        "section", "article", "header", "footer", "nav", "aside", "main", "dl", "dt", "dd", "figure", "figcaption",
        "address", "details", "summary", "body", "html",
    )

private val TagRegex = Regex("<!--[\\s\\S]*?-->|<![^>]*>|<\\?[^>]*>|<(/?)([A-Za-z][A-Za-z0-9:-]*)((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>")
private val AttributeRegex =
    Regex("([A-Za-z_:][-A-Za-z0-9_:.]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?")
private val SpaceRun = Regex("[ \\t\\n\\r\\u000C]+")
private val SchemeRegex = Regex("^[A-Za-z][A-Za-z0-9+.\\-]*:")

private class Frame(
    val tag: String,
    val set: Int = 0,
    val clear: Int = 0,
    val code: Boolean? = null,
    val link: UiseRichStyle? = null,
) {
    /** A list item whose first line has been written. */
    var itemStarted = false
}

private class HtmlConverter(private val mentionScheme: String?) {
    private val frames = ArrayList<Frame>()
    private var skipped = 0

    // The lines written so far.
    private val text = StringBuilder()
    private val lines = ArrayList<UiseLineFormat>()
    private val emph = ArrayList<Int>()
    private val code = ArrayList<Boolean>()
    private val link = ArrayList<UiseRichStyle?>()
    private var lineOpen = false

    // A block of preformatted text, gathered until it ends.
    private var pre: StringBuilder? = null
    private var preDepth = 0

    fun convert(html: String): UiseRichText {
        var at = 0
        for (match in TagRegex.findAll(html)) {
            if (match.range.first > at) characters(html.substring(at, match.range.first))
            at = match.range.last + 1
            val name = match.groups[2]?.value?.lowercase() ?: continue
            if (match.groups[1]?.value == "/") close(name) else open(name, match.groups[3]?.value.orEmpty())
        }
        if (at < html.length) characters(html.substring(at))
        return build()
    }

    // --- Tags ---

    private fun open(tag: String, attributeText: String) {
        val attributes = attributes(attributeText)
        if (tag in SkippedTags) {
            if (!attributeText.trimEnd().endsWith("/")) {
                skipped++
                frames.add(Frame(tag))
            }
            return
        }
        if (skipped > 0) return
        if (pre != null) {
            if (tag == "br") pre!!.append('\n')
            if (tag == "pre") preDepth++
            if (tag !in VoidTags) frames.add(Frame(tag))
            return
        }
        when (tag) {
            "br" -> lineBreak()
            "hr" -> {
                endLine()
                addLine(UiseLineFormat(UiseLineKind.Divider, quoteDepth()))
                lineOpen = false
            }
            "img" -> attributes["alt"]?.let(::characters)
            "pre" -> {
                endLine()
                pre = StringBuilder()
                preDepth = 1
            }
            "li" -> {
                endLine()
                // An item that was not closed ends at the next one.
                val list = frames.indexOfLast { it.tag == "ul" || it.tag == "ol" }
                val item = frames.indexOfLast { it.tag == "li" }
                if (item > list && item >= 0) popTo(item)
            }
            else -> if (tag in BlockTags) endLine()
        }
        if (tag in VoidTags || tag == "pre") return
        frames.add(frame(tag, attributes))
    }

    private fun close(tag: String) {
        if (skipped > 0 && tag !in SkippedTags) return
        if (pre != null) {
            if (tag == "pre" && --preDepth == 0) {
                popTo(frames.indexOfLast { it.tag == "pre" })
                endPre()
            } else {
                val index = frames.indexOfLast { it.tag == tag }
                if (index >= 0) popTo(index)
            }
            return
        }
        val index = frames.indexOfLast { it.tag == tag }
        if (index < 0) return
        val wasSkipped = frames[index].tag in SkippedTags
        popTo(index)
        if (wasSkipped) skipped--
        if (skipped == 0 && tag in BlockTags) endLine()
    }

    /** Removes the frame at [index] and all frames opened inside it. */
    private fun popTo(index: Int) {
        if (index < 0) return
        while (frames.size > index) {
            val removed = frames.removeAt(frames.size - 1)
            if (removed.tag in SkippedTags && frames.size > index) skipped--
        }
    }

    private fun attributes(text: String): Map<String, String> =
        AttributeRegex.findAll(text).associate { match ->
            val value = match.groups[2]?.value ?: match.groups[3]?.value ?: match.groups[4]?.value ?: ""
            match.groups[1]!!.value.lowercase() to decodeEntities(value)
        }

    private fun frame(tag: String, attributes: Map<String, String>): Frame {
        var set =
            when (tag) {
                "b", "strong" -> BOLD
                "i", "em", "cite", "dfn", "var" -> ITALIC
                "u", "ins" -> UNDERLINE
                "s", "strike", "del" -> STRIKE
                else -> 0
            }
        var clear = 0
        var code: Boolean? = if (tag in setOf("code", "kbd", "samp", "tt")) true else null
        attributes["style"]?.let { style ->
            for (declaration in style.split(';')) {
                val name = declaration.substringBefore(':').trim().lowercase()
                val value = declaration.substringAfter(':', "").trim().lowercase()
                when (name) {
                    "font-weight" ->
                        when {
                            value == "bold" || value == "bolder" || (value.toIntOrNull() ?: 0) >= 600 -> set = set or BOLD
                            value == "normal" || value == "lighter" || (value.toIntOrNull() ?: 1000) < 600 -> {
                                set = set and BOLD.inv()
                                clear = clear or BOLD
                            }
                        }
                    "font-style" ->
                        if (value.startsWith("italic") || value.startsWith("oblique")) {
                            set = set or ITALIC
                        } else if (value == "normal") {
                            set = set and ITALIC.inv()
                            clear = clear or ITALIC
                        }
                    "text-decoration", "text-decoration-line" -> {
                        if ("underline" in value) set = set or UNDERLINE
                        if ("line-through" in value) set = set or STRIKE
                        if (value.startsWith("none")) clear = clear or UNDERLINE or STRIKE
                    }
                    "font-family" ->
                        if (listOf("monospace", "courier", "consolas", "menlo", "monaco").any { it in value }) code = true
                }
            }
        }
        val href = if (tag == "a") attributes["href"]?.trim() else null
        return Frame(tag, set, clear, code, href?.let(::linkStyle))
    }

    private fun linkStyle(url: String): UiseRichStyle? {
        val scheme = mentionScheme
        if (scheme != null && url.startsWith("$scheme:", ignoreCase = true)) {
            val target = url.substring(scheme.length + 1)
            return if (target.isNotEmpty() && target.none(::isSpaceChar)) UiseRichStyle.Mention(target) else null
        }
        if (!SchemeRegex.containsMatchIn(url)) return null
        val allowed = UiseDefaultLinkSchemes.any { url.startsWith("$it:", ignoreCase = true) }
        return if (allowed) UiseRichStyle.Link(url.replace(" ", "%20")) else null
    }

    // --- Text ---

    private fun characters(raw: String) {
        if (skipped > 0) return
        val buffer = pre
        if (buffer != null) {
            // The first new line after the start of the block belongs to the markup.
            val decoded = decodeEntities(raw)
            buffer.append(if (buffer.isEmpty() && decoded.startsWith("\n")) decoded.substring(1) else decoded)
            return
        }
        val collapsed = SpaceRun.replace(decodeEntities(raw.replace("\r", "")), " ")
        for (c in collapsed) {
            if (c == ' ' && (!lineOpen || text.last() == ' ' || text.last() == '\n')) continue
            append(c)
        }
    }

    private fun append(c: Char) {
        if (!lineOpen) startLine()
        var bits = 0
        var isCode = false
        var linkStyle: UiseRichStyle? = null
        for (frame in frames) {
            bits = (bits and frame.clear.inv()) or frame.set
            frame.code?.let { isCode = it }
            frame.link?.let { linkStyle = it }
        }
        text.append(c)
        emph.add(if (isCode) 0 else bits)
        code.add(isCode)
        link.add(linkStyle)
    }

    private fun quoteDepth(): Int = frames.count { it.tag == "blockquote" }

    private fun startLine() {
        val quote = quoteDepth()
        val item = frames.lastOrNull { it.tag == "li" }
        val lists = frames.filter { it.tag == "ul" || it.tag == "ol" }
        val heading = frames.lastOrNull { it.tag.length == 2 && it.tag[0] == 'h' && it.tag[1] in '1'..'6' }
        val format =
            when {
                item != null && lists.isNotEmpty() -> {
                    val level = lists.size - 1
                    val kind =
                        if (lists.last().tag == "ol") UiseLineKind.Numbered(level) else UiseLineKind.Bullet(level)
                    UiseLineFormat(kind, quote, continues = item.itemStarted).also { item.itemStarted = true }
                }
                heading != null -> UiseLineFormat(UiseLineKind.Heading(heading.tag[1] - '0'), quote)
                else -> UiseLineFormat(UiseLineKind.Paragraph, quote)
            }
        addLine(format)
        lineOpen = true
    }

    private fun addLine(format: UiseLineFormat) {
        if (lines.isNotEmpty()) {
            text.append('\n')
            emph.add(0)
            code.add(false)
            link.add(null)
        }
        lines.add(format)
    }

    private fun endLine() {
        lineOpen = false
    }

    private fun lineBreak() {
        if (lineOpen) {
            lineOpen = false
        } else {
            startLine()
            lineOpen = false
        }
    }

    private fun endPre() {
        val content = pre.toString().removeSuffix("\n")
        pre = null
        val codeLines = content.split('\n').map { it.replace('\u00A0', ' ') }
        val longest = codeLines.maxOfOrNull { it.trimStart(' ').takeWhile { c -> c == '`' }.length } ?: 0
        val fence = "`".repeat(maxOf(3, longest + 1))
        for (line in listOf(fence) + codeLines + fence) {
            addLine(UiseLineFormat(UiseLineKind.Paragraph, quoteDepth()))
            for (c in line) {
                text.append(c)
                emph.add(0)
                code.add(false)
                link.add(null)
            }
        }
        lineOpen = false
    }

    // --- Result ---

    private fun build(): UiseRichText {
        val all = text.toString()
        val spans = ArrayList<UiseRichSpan>()
        fun runs(has: (Int) -> Boolean, style: UiseRichStyle) {
            var i = 0
            while (i < all.length) {
                if (!has(i)) {
                    i++
                    continue
                }
                var j = i
                while (j < all.length && has(j)) j++
                spans.add(UiseRichSpan(style, i, j))
                i = j
            }
        }
        runs({ emph[it] and BOLD != 0 }, UiseRichStyle.Bold)
        runs({ emph[it] and ITALIC != 0 }, UiseRichStyle.Italic)
        runs({ emph[it] and UNDERLINE != 0 }, UiseRichStyle.Underline)
        runs({ emph[it] and STRIKE != 0 }, UiseRichStyle.Strikethrough)
        runs({ code[it] }, UiseRichStyle.Code)
        for (style in link.filterNotNull().toSet()) {
            if (style is UiseRichStyle.Mention) {
                // Each mention is a whole of its own, even where two touch.
                var i = 0
                while (i < all.length) {
                    if (link[i] != style) {
                        i++
                        continue
                    }
                    var j = i
                    while (j < all.length && link[j] == style && all[j] != '\n') j++
                    spans.add(UiseRichSpan(style, i, j))
                    i = j
                }
            } else {
                runs({ link[it] == style && all[it] != '\n' }, style)
            }
        }
        return trimmed(UiseRichText(all, spans, lines))
    }

    /** Without spaces at the ends of lines and without empty lines at the start and the end. */
    private fun trimmed(rich: UiseRichText): UiseRichText {
        var result = rich
        for (line in result.lines.indices.reversed()) {
            val start = result.lineStart(line)
            val end = result.lineEnd(line)
            var to = end
            while (to > start && result.text[to - 1] == ' ') to--
            if (to < end) result = replaceText(result, to, end, "", emptySet())
        }
        while (result.lines.size > 1 && result.lineEnd(0) == 0 && result.lines[0].kind == UiseLineKind.Paragraph) {
            result = UiseRichText(result.text.substring(1), result.spans.map { it.copy(start = it.start - 1, end = it.end - 1) }, result.lines.drop(1))
        }
        while (
            result.lines.size > 1 &&
            result.lines.last().kind == UiseLineKind.Paragraph &&
            result.lineStart(result.lines.size - 1) == result.text.length
        ) {
            result = UiseRichText(result.text.dropLast(1), result.spans, result.lines.dropLast(1))
        }
        return result
    }
}

private val NamedEntities =
    mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to "\u00A0",
        "ndash" to "\u2013", "mdash" to "\u2014", "hellip" to "\u2026", "laquo" to "\u00AB", "raquo" to "\u00BB",
        "lsquo" to "\u2018", "rsquo" to "\u2019", "ldquo" to "\u201C", "rdquo" to "\u201D", "bull" to "\u2022",
        "middot" to "\u00B7", "copy" to "\u00A9", "reg" to "\u00AE", "trade" to "\u2122", "deg" to "\u00B0",
        "times" to "\u00D7", "euro" to "\u20AC", "shy" to "", "zwj" to "\u200D", "zwnj" to "\u200C",
    )
private val EntityRegex = Regex("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[A-Za-z][A-Za-z0-9]{1,31});")

private fun decodeEntities(text: String): String =
    if ('&' !in text) {
        text
    } else {
        EntityRegex.replace(text) { match ->
            val name = match.groupValues[1]
            when {
                name.startsWith("#x") || name.startsWith("#X") -> codePoint(name.substring(2).toIntOrNull(16))
                name.startsWith("#") -> codePoint(name.substring(1).toIntOrNull())
                else -> NamedEntities[name]
            } ?: match.value
        }
    }

private fun codePoint(value: Int?): String? =
    if (value == null || value == 0 || value > 0x10FFFF || value in 0xD800..0xDFFF) "\uFFFD" else String(Character.toChars(value))
