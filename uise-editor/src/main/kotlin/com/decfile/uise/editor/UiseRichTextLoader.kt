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
import com.decfile.uise.markdown.UiseInlineStyle
import com.decfile.uise.markdown.UiseInlineText
import com.decfile.uise.markdown.UiseMarkdownBlock
import com.decfile.uise.markdown.UiseMarkdownOptions
import com.decfile.uise.markdown.UiseTextFormat
import com.decfile.uise.markdown.uiseParseMarkdown

/**
 * Formatted text from [markdown], read by the parser of `:uise-markdown`. Links to `mentionScheme:target` become
 * mentions. What the editor has no format for is kept as close as it can be:
 * - a block of code becomes literal fences, as the editor writes one;
 * - a table becomes its markdown source on raw lines;
 * - an image becomes its description, linked to the image;
 * - inside a list item, a quote or a heading becomes text of the item, and code becomes inline code.
 *
 * Links with schemes other than those of a message (`http`, `https`, `mailto`, `ftp`, `ftps`, `tel`) and the mention
 * scheme stay their text, as a message shows them.
 */
fun uiseRichTextFromMarkdown(markdown: String, mentionScheme: String? = null): UiseRichText {
    val options =
        UiseMarkdownOptions(
            allowedLinkSchemes = UiseDefaultLinkSchemes + listOfNotNull(mentionScheme),
            findLinks = { emptyList() },
            maxSourceChars = Int.MAX_VALUE,
            maxLinks = Int.MAX_VALUE,
            maxBlocks = Int.MAX_VALUE,
        )
    val document = uiseParseMarkdown(markdown, UiseTextFormat.Markdown, options)
    val builder = RichTextBuilder(mentionScheme)
    document.blocks.forEach { builder.block(it, quote = 0) }
    return builder.build()
}

private val EmphasisStyles =
    setOf(UiseRichStyle.Bold, UiseRichStyle.Italic, UiseRichStyle.Underline, UiseRichStyle.Strikethrough)

private class RichTextBuilder(private val mentionScheme: String?) {
    private val text = StringBuilder()
    private val spans = ArrayList<UiseRichSpan>()
    private val lines = ArrayList<UiseLineFormat>()

    fun build(): UiseRichText {
        // Code is not emphasised in the editor: emphasis around it goes on either side.
        val code = spans.filter { it.style == UiseRichStyle.Code }
        val result =
            spans.flatMap { span ->
                if (span.style !in EmphasisStyles) return@flatMap listOf(span)
                var parts = listOf(span)
                for (c in code) {
                    parts =
                        parts.flatMap { part ->
                            if (c.end <= part.start || c.start >= part.end) {
                                listOf(part)
                            } else {
                                listOf(part.copy(end = c.start), part.copy(start = c.end)).filter { it.start < it.end }
                            }
                        }
                }
                parts
            }
        return UiseRichText(text.toString(), result, lines)
    }

    fun line(content: String, format: UiseLineFormat): Int {
        if (lines.isNotEmpty()) text.append('\n')
        lines.add(format)
        val start = text.length
        text.append(content)
        return start
    }

    /** The lines of [content]: the first with [first], the others with [rest]. */
    fun inline(content: UiseInlineText, first: UiseLineFormat, rest: UiseLineFormat = first) {
        var offset = 0
        content.text.split('\n').forEachIndexed { index, piece ->
            val shown = if (piece == BLANK_LINE_MARKER) "" else piece
            val start = line(shown, if (index == 0) first else rest)
            val pieceEnd = offset + shown.length
            for (range in content.styles) add(styleOf(range.style), range.start, range.end, offset, pieceEnd, start)
            for (link in content.links) add(linkStyle(link.url), link.start, link.end, offset, pieceEnd, start)
            offset += piece.length + 1
        }
    }

    private fun add(style: UiseRichStyle, from: Int, to: Int, pieceStart: Int, pieceEnd: Int, at: Int) {
        val start = maxOf(from, pieceStart)
        val end = minOf(to, pieceEnd)
        if (start < end) spans.add(UiseRichSpan(style, at + start - pieceStart, at + end - pieceStart))
    }

    private fun styleOf(style: UiseInlineStyle): UiseRichStyle =
        when (style) {
            UiseInlineStyle.Bold -> UiseRichStyle.Bold
            UiseInlineStyle.Italic -> UiseRichStyle.Italic
            UiseInlineStyle.Underline -> UiseRichStyle.Underline
            UiseInlineStyle.Strikethrough -> UiseRichStyle.Strikethrough
            UiseInlineStyle.Code -> UiseRichStyle.Code
        }

    private fun linkStyle(url: String): UiseRichStyle {
        val scheme = mentionScheme
        if (scheme != null && url.startsWith("$scheme:", ignoreCase = true)) {
            val target = url.substring(scheme.length + 1)
            if (target.isNotEmpty() && target.none(::isSpaceChar)) return UiseRichStyle.Mention(target)
        }
        return UiseRichStyle.Link(url)
    }

    fun block(block: UiseMarkdownBlock, quote: Int) {
        when (block) {
            is UiseMarkdownBlock.Paragraph -> inline(block.content, UiseLineFormat(UiseLineKind.Paragraph, quote))
            is UiseMarkdownBlock.Heading -> inline(block.content, UiseLineFormat(UiseLineKind.Heading(block.level), quote))
            is UiseMarkdownBlock.Code -> code(block, quote)
            is UiseMarkdownBlock.Quote -> block.blocks.forEach { block(it, quote + 1) }
            is UiseMarkdownBlock.ListBlock -> list(block, quote, level = 0)
            is UiseMarkdownBlock.Table -> table(block).forEach { line(it, UiseLineFormat(UiseLineKind.Raw, quote)) }
            UiseMarkdownBlock.Divider -> line("", UiseLineFormat(UiseLineKind.Divider, quote))
        }
    }

    private fun code(block: UiseMarkdownBlock.Code, quote: Int) {
        val codeLines = block.code.split('\n')
        val language = block.language.orEmpty()
        // A fence longer than any run that starts a line of the code; tildes when the language has a backtick.
        val char = if ('`' in language) '~' else '`'
        val longest = codeLines.maxOfOrNull { it.trimStart(' ').takeWhile { c -> c == char }.length } ?: 0
        val fence = char.toString().repeat(maxOf(3, longest + 1))
        val format = UiseLineFormat(UiseLineKind.Paragraph, quote)
        line(fence + language, format)
        if (block.code.isNotEmpty()) codeLines.forEach { line(it, format) }
        line(fence, format)
    }

    private fun list(block: UiseMarkdownBlock.ListBlock, quote: Int, level: Int) {
        block.items.forEachIndexed { index, item ->
            val kind =
                if (block.ordered) {
                    UiseLineKind.Numbered(level, start = if (index == 0) block.start.coerceIn(0, 999_999_999) else 1)
                } else {
                    UiseLineKind.Bullet(level, item.checked)
                }
            val itemFormat = UiseLineFormat(kind, quote)
            val continued = itemFormat.copy(continues = true)
            var first = true
            for (child in item.blocks) {
                if (child is UiseMarkdownBlock.ListBlock) {
                    if (first) line("", itemFormat)
                    first = false
                    list(child, quote, level + 1)
                } else {
                    itemBlock(child, if (first) itemFormat else continued, continued, level, quote)
                    first = false
                }
            }
            if (first) line("", itemFormat)
        }
    }

    /** A block inside a list item, as lines of the item. */
    private fun itemBlock(
        block: UiseMarkdownBlock,
        first: UiseLineFormat,
        rest: UiseLineFormat,
        level: Int,
        quote: Int,
    ) {
        when (block) {
            is UiseMarkdownBlock.Paragraph -> inline(block.content, first, rest)
            is UiseMarkdownBlock.Heading -> inline(block.content, first, rest)
            is UiseMarkdownBlock.Code ->
                block.code.split('\n').forEachIndexed { index, codeLine ->
                    val start = line(codeLine, if (index == 0) first else rest)
                    if (codeLine.isNotEmpty()) spans.add(UiseRichSpan(UiseRichStyle.Code, start, start + codeLine.length))
                }
            is UiseMarkdownBlock.Quote -> {
                var format = first
                for (inner in block.blocks) {
                    if (inner is UiseMarkdownBlock.ListBlock) {
                        list(inner, quote, level + 1)
                    } else {
                        itemBlock(inner, format, rest, level, quote)
                    }
                    format = rest
                }
            }
            is UiseMarkdownBlock.ListBlock -> list(block, quote, level + 1)
            is UiseMarkdownBlock.Table ->
                table(block).forEachIndexed { index, row -> line(row, if (index == 0) first else rest) }
            UiseMarkdownBlock.Divider -> line("", first)
        }
    }

    private fun table(block: UiseMarkdownBlock.Table): List<String> {
        val writer = UiseMarkdownWriter(mentionScheme)
        fun row(cells: List<UiseInlineText>) = cells.joinToString(" | ", "| ", " |") { writer.cell(it) }
        val delimiter = block.header.joinToString(" | ", "| ", " |") { "---" }
        return listOf(row(block.header), delimiter) + block.rows.map(::row)
    }
}
